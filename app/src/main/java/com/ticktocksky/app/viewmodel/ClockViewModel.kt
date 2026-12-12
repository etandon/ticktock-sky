package com.ticktocksky.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ticktocksky.app.audio.SoundEngine
import com.ticktocksky.app.data.AndroidProgressRepositoryFactory
import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.domain.ClockTimeProvider
import com.ticktocksky.app.domain.ProgressRepository
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.domain.SoundPort
import com.ticktocksky.app.domain.SystemClockTimeProvider
import com.ticktocksky.app.model.AppMode
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.DiagnosticFeedback
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest
import com.ticktocksky.app.model.TimeOfDayPeriod
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class UnlockToastTarget {
    TOYBOX,
    STAGE
}

data class UnlockToast(
    val message: String,
    val target: UnlockToastTarget
)

data class ClockUiState(
    val totalMinutes: Float = 8f * 60f, // Cold-start directly on cheerful 8:00 AM sunrise!
    val mode: AppMode = AppMode.EXPLORE,
    val activeStage: SkillStage = SkillStage.STAGE_1_HOURS,
    val pendingStagePromotion: SkillStage? = null,
    val isDragging: Boolean = false,
    val magicPeekEnabled: Boolean = true,
    val showDigitalBridge: Boolean = true,
    val voiceEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val stageLockedByParent: Boolean = false,
    val totalStars: Int = 0,
    val completedQuestIds: Set<String> = emptySet(),
    val firstTrySolvedByStage: Map<Int, Int> = emptyMap(),
    val selectedHat: PipHat = PipHat.NIGHTCAP,
    val selectedTheme: ClockTheme = ClockTheme.CLASSIC_WOOD,
    val selectedChimePack: ChimePack = ChimePack.MARIMBA,
    val currentQuest: StoryQuest? = null,
    val questAttemptCount: Int = 0,
    val readGuessHour12: Int = 12,
    val readGuessMinute: Int = 0,
    val feedback: DiagnosticFeedback? = null,
    val isCelebrating: Boolean = false,
    val lastTappedNumber: Int? = null,
    val numberTapCounter: Int = 0,
    val pipWiggleCounter: Int = 0,
    val showToyboxSheet: Boolean = false,
    val showParentCornerSheet: Boolean = false,
    val unlockQueue: List<UnlockToast> = emptyList(),
    val lockedItemNotice: String? = null
) {
    val activeHighlightHourZone: Int?
        get() = feedback?.highlightHourZone

    val activeHighlightMinuteArcTo: Int?
        get() = feedback?.highlightMinuteArcTo

    val activeHighlightDestinationHour: Int?
        get() = feedback?.highlightDestinationHour

    val activeUnlockToast: UnlockToast?
        get() = unlockQueue.firstOrNull()

    val isReadQuestUnsolved: Boolean
        get() = mode == AppMode.STORY_QUEST &&
            currentQuest?.type == QuestType.READ_CLOCK &&
            feedback?.isCorrect != true

    fun stageCompletedCount(stage: SkillStage): Int {
        val stageIds = QuestRepository.questsForStage(stage).map { it.id }.toSet()
        return completedQuestIds.count { it in stageIds }
    }

    fun stageTotalCount(stage: SkillStage): Int = QuestRepository.questsForStage(stage).size
}

class ClockViewModel(
    private val progressRepository: ProgressRepository,
    val soundPort: SoundPort,
    private val timeProvider: ClockTimeProvider = SystemClockTimeProvider
) : ViewModel() {

    private var schema: ProgressSchemaV2 = progressRepository.load()

    private val _uiState = MutableStateFlow(buildUiStateFromSchema(schema))
    val uiState: StateFlow<ClockUiState> = _uiState.asStateFlow()

    private var lastSnapBucket: Int = -1
    private var celebrationJob: Job? = null
    private var noticeJob: Job? = null

    init {
        syncSoundEngineSettings(_uiState.value)
    }

    private fun buildUiStateFromSchema(source: ProgressSchemaV2): ClockUiState {
        val profile = source.activeProfile()
        val settings = source.settings
        return ClockUiState(
            totalMinutes = 8f * 60f,
            mode = AppMode.EXPLORE,
            activeStage = profile.activeStage,
            magicPeekEnabled = settings.showMagicPeekDefault,
            showDigitalBridge = settings.showDigitalBridge,
            voiceEnabled = settings.voiceEnabled,
            soundEffectsEnabled = settings.soundEffectsEnabled,
            stageLockedByParent = settings.stageLockedByParent,
            totalStars = profile.totalStars,
            completedQuestIds = profile.completedQuestIds,
            firstTrySolvedByStage = profile.firstTrySolvedByStage,
            selectedHat = profile.selectedHat,
            selectedTheme = profile.selectedTheme,
            selectedChimePack = profile.selectedChimePack
        )
    }

    private fun syncSoundEngineSettings(state: ClockUiState) {
        soundPort.voiceEnabled = state.voiceEnabled
        soundPort.soundEffectsEnabled = state.soundEffectsEnabled
        soundPort.chimePack = state.selectedChimePack
    }

    private fun persist(state: ClockUiState) {
        val today = timeProvider.currentEpochDay()
        schema = schema.updateActiveProfile { profile ->
            profile.copy(
                activeStageNumber = state.activeStage.number,
                totalStars = state.totalStars,
                completedQuestIds = state.completedQuestIds,
                firstTrySolvedByStage = state.firstTrySolvedByStage,
                selectedHatId = state.selectedHat.id,
                selectedThemeId = state.selectedTheme.id,
                selectedChimePackId = state.selectedChimePack.id,
                practicedEpochDays = profile.practicedEpochDays + today
            )
        }.copy(
            settings = schema.settings.copy(
                showMagicPeekDefault = state.magicPeekEnabled,
                showDigitalBridge = state.showDigitalBridge,
                voiceEnabled = state.voiceEnabled,
                soundEffectsEnabled = state.soundEffectsEnabled,
                stageLockedByParent = state.stageLockedByParent
            )
        )
        progressRepository.save(schema)
    }

    fun onAppBackgrounded() {
        soundPort.stopSpeaking()
    }

    /**
     * Continuous 60fps geared drag update. Returns true when a mark-aligned snap boundary is crossed
     * so the UI fires synchronized CLOCK_TICK haptics + coalesced wooden click sound.
     */
    fun onClockDragDelta(deltaDegrees: Float, draggingHourHand: Boolean): Boolean {
        val current = _uiState.value
        if (current.mode == AppMode.STORY_QUEST && current.currentQuest?.type == QuestType.READ_CLOCK) {
            return false
        }

        val prevMinutes = current.totalMinutes
        val updatedMinutes = if (draggingHourHand || !current.activeStage.showMinuteHand) {
            ClockMath.applyHourHandDelta(prevMinutes, deltaDegrees)
        } else {
            ClockMath.applyMinuteHandDelta(prevMinutes, deltaDegrees)
        }

        val step = current.activeStage.snapMinutes
        val bucket = ClockMath.snapBucketIndex(updatedMinutes, step)
        val crossedBoundary = lastSnapBucket != -1 && bucket != lastSnapBucket
        lastSnapBucket = bucket

        if (crossedBoundary) {
            val isHourAccent = ClockMath.crossedHourMark(prevMinutes, updatedMinutes)
            soundPort.playWoodenTick(accent = isHourAccent)
        }

        _uiState.update {
            it.copy(
                totalMinutes = updatedMinutes,
                isDragging = true,
                feedback = if (it.feedback?.isCorrect == false) null else it.feedback
            )
        }
        return crossedBoundary
    }

    fun onClockDragStart() {
        soundPort.stopSpeaking()
        val state = _uiState.value
        lastSnapBucket = ClockMath.snapBucketIndex(state.totalMinutes, state.activeStage.snapMinutes)
        _uiState.update { it.copy(isDragging = true) }
    }

    fun onClockDragEnd() {
        val current = _uiState.value
        if (current.mode == AppMode.STORY_QUEST && current.currentQuest?.type == QuestType.READ_CLOCK) {
            _uiState.update { it.copy(isDragging = false) }
            return
        }
        val snapped = ClockMath.snapMinutesForStage(current.totalMinutes, current.activeStage)
        lastSnapBucket = ClockMath.snapBucketIndex(snapped, current.activeStage.snapMinutes)
        _uiState.update {
            it.copy(
                totalMinutes = snapped,
                isDragging = false
            )
        }
        soundPort.playWoodenTick(accent = true)
        if (current.mode == AppMode.EXPLORE) {
            val spoken = ClockMath.bilingualSpokenTime(
                snapped,
                hourOnlyMode = !current.activeStage.showMinuteHand
            )
            soundPort.speak("It's $spoken!")
        }
    }

    /**
     * Stationary-tap only marimba numeral interaction (strictly suppressed during drag).
     */
    fun onNumberTapped(hourNumber: Int) {
        val state = _uiState.value
        if (state.isDragging) return
        soundPort.playNumberChime(hourNumber)

        val spoken = when {
            state.activeStage.showMinuteBadges -> {
                val mins = if (hourNumber == 12) 60 else hourNumber * 5
                if (mins == 60) "12 — o'clock!" else "$mins minutes!"
            }
            !state.activeStage.showMinuteHand -> "$hourNumber o'clock!"
            else -> "$hourNumber!"
        }
        soundPort.speak(spoken)

        _uiState.update {
            it.copy(
                lastTappedNumber = hourNumber,
                numberTapCounter = it.numberTapCounter + 1
            )
        }
    }

    fun onPipTapped() {
        soundPort.playOwlHoot()
        val state = _uiState.value
        val period = ClockMath.timeOfDayPeriod(state.totalMinutes)
        val greeting = if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
            state.currentQuest.spokenPrompt
        } else {
            when (period) {
                TimeOfDayPeriod.NIGHT ->
                    "Hoo-hoo! It's starry night! Spin the clock to bring up the sun!"
                TimeOfDayPeriod.DAWN ->
                    "Good morning! Turn the clock hands to play through my day!"
                else ->
                    "Hoo-hoo! It's ${ClockMath.bilingualSpokenTime(state.totalMinutes, !state.activeStage.showMinuteHand)}!"
            }
        }
        soundPort.speak(greeting)
        _uiState.update { it.copy(pipWiggleCounter = it.pipWiggleCounter + 1) }
    }

    fun speakCurrentTimeOrPrompt() {
        val state = _uiState.value
        if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
            soundPort.speak(state.currentQuest.spokenPrompt)
        } else {
            val spoken = ClockMath.bilingualSpokenTime(
                state.totalMinutes,
                hourOnlyMode = !state.activeStage.showMinuteHand
            )
            val period = ClockMath.timeOfDayPeriod(state.totalMinutes)
            soundPort.speak("It's $spoken ${period.spokenPhrase}!")
        }
    }

    fun setMode(mode: AppMode) {
        if (mode == _uiState.value.mode) return
        cancelCelebrationJob()
        if (mode == AppMode.STORY_QUEST) {
            val targetStage = _uiState.value.pendingStagePromotion ?: _uiState.value.activeStage
            startNextQuestForStage(targetStage)
        } else {
            soundPort.stopSpeaking()
            val promoted = _uiState.value.pendingStagePromotion
            _uiState.update {
                it.copy(
                    mode = AppMode.EXPLORE,
                    activeStage = promoted ?: it.activeStage,
                    pendingStagePromotion = null,
                    feedback = null,
                    isCelebrating = false,
                    unlockQueue = emptyList()
                )
            }
            if (promoted != null) {
                persist(_uiState.value)
            }
        }
    }

    fun startNextQuestForStage(stage: SkillStage) {
        cancelCelebrationJob()
        val effectiveStage = _uiState.value.pendingStagePromotion ?: stage
        val quests = QuestRepository.questsForStage(effectiveStage)
        val completed = _uiState.value.completedQuestIds
        val currentId = _uiState.value.currentQuest?.id
        val next = quests.firstOrNull { it.id !in completed && it.id != currentId }
            ?: quests.firstOrNull { it.id != currentId }
            ?: quests.first()

        val initialGuessHour = ((ClockMath.hour12(next.targetTotalMinutes) + 2) % 12).let {
            if (it == 0) 12 else it
        }
        val initialGuessMinute = if (effectiveStage == SkillStage.STAGE_5_EXACT_MINUTES) {
            // Start near a round 5-min anchor so Stage 5 kids never face 48 taps
            ((ClockMath.minute(next.targetTotalMinutes) / 5) * 5 + 15) % 60
        } else {
            0
        }

        val stagePromotedNow = _uiState.value.pendingStagePromotion != null
        _uiState.update {
            it.copy(
                mode = AppMode.STORY_QUEST,
                activeStage = effectiveStage,
                pendingStagePromotion = null,
                currentQuest = next,
                questAttemptCount = 0,
                totalMinutes = next.startTotalMinutes,
                readGuessHour12 = initialGuessHour,
                readGuessMinute = initialGuessMinute,
                feedback = null,
                isCelebrating = false,
                unlockQueue = emptyList()
            )
        }
        if (stagePromotedNow) {
            persist(_uiState.value)
        }
        soundPort.speak(next.spokenPrompt)
    }

    fun adjustReadGuessHour(delta: Int) {
        soundPort.playWoodenTick(accent = true)
        _uiState.update { state ->
            val next = ((state.readGuessHour12 - 1 + delta) % 12 + 12) % 12 + 1
            state.copy(readGuessHour12 = next, feedback = null)
        }
    }

    fun adjustReadGuessMinute(deltaStep: Int) {
        val state = _uiState.value
        val step = state.activeStage.snapMinutes.coerceAtMost(30)
        adjustReadGuessMinuteByDelta(deltaStep * step)
    }

    /**
     * Adjusts minute guess by an exact signed minute delta (enables ±5 and ±1 steppers in Stage 5).
     */
    fun adjustReadGuessMinuteByDelta(deltaMinutes: Int) {
        soundPort.playWoodenTick(accent = deltaMinutes % 5 == 0)
        _uiState.update { state ->
            val next = ((state.readGuessMinute + deltaMinutes) % 60 + 60) % 60
            state.copy(readGuessMinute = next, feedback = null)
        }
    }

    fun checkQuestAnswer() {
        val state = _uiState.value
        val quest = state.currentQuest ?: return
        if (state.feedback?.isCorrect == true) return

        val snappedMinutes = ClockMath.snapMinutesForStage(state.totalMinutes, quest.stage)
        val feedback = when (quest.type) {
            QuestType.SET_CLOCK -> ClockMath.evaluateSetClockQuest(snappedMinutes, quest)
            QuestType.READ_CLOCK -> ClockMath.evaluateReadClockQuest(
                guessedHour12 = state.readGuessHour12,
                guessedMinute = state.readGuessMinute,
                quest = quest
            )
        }

        if (feedback.isCorrect) {
            soundPort.playCelebration()

            val wasAlreadyCompleted = quest.id in state.completedQuestIds
            val isFirstTry = state.questAttemptCount == 0
            // Anti-star-farming: replays celebrate warmly with 0 extra stars!
            val earnedStars = if (wasAlreadyCompleted) 0 else 1
            val newStars = state.totalStars + earnedStars
            val newCompleted = state.completedQuestIds + quest.id

            // Count first-try solves across curated, clean retries, and (in Sprint 2) procedural quests
            val currentStageFirstTry = state.firstTrySolvedByStage[state.activeStage.number] ?: 0
            val updatedFirstTryMap = if (isFirstTry) {
                state.firstTrySolvedByStage + (state.activeStage.number to (currentStageFirstTry + 1))
            } else {
                state.firstTrySolvedByStage
            }

            val finalFeedback = if (wasAlreadyCompleted) {
                feedback.copy(
                    headline = "${quest.celebrationText} (Replay Pro!)",
                    spokenHint = "Awesome replay! ${feedback.spokenHint}"
                )
            } else {
                feedback
            }
            soundPort.speak(finalFeedback.spokenHint)

            val unlockToasts = mutableListOf<UnlockToast>()
            if (earnedStars > 0) {
                unlockToasts += detectAllNewUnlocks(oldStars = state.totalStars, newStars = newStars)
            }

            // Defer stage promotion until child taps "Next Adventure!" (never mutate activeStage mid-celebration!)
            val stageQuests = QuestRepository.questsForStage(state.activeStage)
            val allCuratedSolved = stageQuests.all { it.id in newCompleted }
            val enoughCleanSolves = (updatedFirstTryMap[state.activeStage.number] ?: 0) >= 3
            val candidateNextStage = if (
                allCuratedSolved &&
                enoughCleanSolves &&
                !state.stageLockedByParent &&
                state.activeStage.number < 5
            ) {
                SkillStage.fromNumber(state.activeStage.number + 1)
            } else {
                null
            }
            if (candidateNextStage != null) {
                unlockToasts += UnlockToast(
                    message = "Unlocked ${candidateNextStage.title}!",
                    target = UnlockToastTarget.STAGE
                )
            }

            _uiState.update {
                it.copy(
                    totalMinutes = quest.targetTotalMinutes,
                    totalStars = newStars,
                    completedQuestIds = newCompleted,
                    firstTrySolvedByStage = updatedFirstTryMap,
                    pendingStagePromotion = candidateNextStage,
                    feedback = finalFeedback,
                    isCelebrating = true,
                    unlockQueue = unlockToasts
                )
            }
            persist(_uiState.value)

            cancelCelebrationJob()
            celebrationJob = viewModelScope.launch {
                delay(2400L)
                _uiState.update { it.copy(isCelebrating = false) }
            }
        } else {
            soundPort.playGentleNudge()
            soundPort.speak(feedback.spokenHint)
            _uiState.update {
                it.copy(
                    totalMinutes = if (quest.type == QuestType.SET_CLOCK) snappedMinutes else it.totalMinutes,
                    questAttemptCount = it.questAttemptCount + 1,
                    feedback = feedback,
                    // Automatically show Magic Peek X-Ray scaffold on Control-of-Error nudge!
                    magicPeekEnabled = true
                )
            }
        }
    }

    fun onUnlockToastTapped() {
        val currentToast = _uiState.value.activeUnlockToast ?: return
        val remaining = _uiState.value.unlockQueue.drop(1)
        when (currentToast.target) {
            UnlockToastTarget.TOYBOX -> {
                _uiState.update { it.copy(unlockQueue = remaining, showToyboxSheet = true) }
            }
            UnlockToastTarget.STAGE -> {
                _uiState.update { it.copy(unlockQueue = remaining) }
                val promoted = _uiState.value.pendingStagePromotion
                if (promoted != null) {
                    startNextQuestForStage(promoted)
                }
            }
        }
    }

    fun dismissCurrentUnlockToast() {
        _uiState.update { it.copy(unlockQueue = it.unlockQueue.drop(1)) }
    }

    fun onLockedToyboxItemTapped(itemName: String, starsRequired: Int) {
        val needed = (starsRequired - _uiState.value.totalStars).coerceAtLeast(1)
        val starWord = if (needed == 1) "star" else "stars"
        val message = "Earn $needed more $starWord to unlock $itemName!"
        soundPort.playGentleNudge()
        soundPort.speak(message)
        _uiState.update { it.copy(lockedItemNotice = message) }
        noticeJob?.cancel()
        noticeJob = viewModelScope.launch {
            delay(2600L)
            _uiState.update { it.copy(lockedItemNotice = null) }
        }
    }

    internal fun detectAllNewUnlocks(oldStars: Int, newStars: Int): List<UnlockToast> {
        if (newStars <= oldStars) return emptyList()
        val unlocks = mutableListOf<UnlockToast>()
        PipHat.entries.filter { it.starsRequired in (oldStars + 1)..newStars }.forEach {
            unlocks += UnlockToast("New Pip Hat: ${it.displayName}!", UnlockToastTarget.TOYBOX)
        }
        ClockTheme.entries.filter { it.starsRequired in (oldStars + 1)..newStars }.forEach {
            unlocks += UnlockToast("New Clock Dial: ${it.displayName}!", UnlockToastTarget.TOYBOX)
        }
        ChimePack.entries.filter { it.starsRequired in (oldStars + 1)..newStars }.forEach {
            unlocks += UnlockToast("New Sound: ${it.displayName}!", UnlockToastTarget.TOYBOX)
        }
        return unlocks
    }

    fun toggleMagicPeek() {
        soundPort.playWoodenTick(accent = false)
        _uiState.update { it.copy(magicPeekEnabled = !it.magicPeekEnabled) }
        persist(_uiState.value)
    }

    fun toggleDigitalBridge() {
        soundPort.playWoodenTick(accent = false)
        _uiState.update { it.copy(showDigitalBridge = !it.showDigitalBridge) }
        persist(_uiState.value)
    }

    fun toggleMuteAll() {
        val nextEnabled = !(_uiState.value.voiceEnabled || _uiState.value.soundEffectsEnabled)
        _uiState.update {
            it.copy(voiceEnabled = nextEnabled, soundEffectsEnabled = nextEnabled)
        }
        syncSoundEngineSettings(_uiState.value)
        if (!nextEnabled) soundPort.stopSpeaking()
        persist(_uiState.value)
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _uiState.update { it.copy(voiceEnabled = enabled) }
        syncSoundEngineSettings(_uiState.value)
        if (!enabled) soundPort.stopSpeaking()
        persist(_uiState.value)
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(soundEffectsEnabled = enabled) }
        syncSoundEngineSettings(_uiState.value)
        persist(_uiState.value)
    }

    fun selectStageFromParent(stage: SkillStage, lockStage: Boolean = _uiState.value.stageLockedByParent) {
        cancelCelebrationJob()
        val snapped = ClockMath.snapMinutesForStage(_uiState.value.totalMinutes, stage)
        lastSnapBucket = ClockMath.snapBucketIndex(snapped, stage.snapMinutes)
        _uiState.update {
            it.copy(
                activeStage = stage,
                pendingStagePromotion = null,
                stageLockedByParent = lockStage,
                totalMinutes = snapped,
                feedback = null,
                isCelebrating = false
            )
        }
        persist(_uiState.value)
        if (_uiState.value.mode == AppMode.STORY_QUEST) {
            startNextQuestForStage(stage)
        }
    }

    fun setStageLockedByParent(locked: Boolean) {
        _uiState.update { it.copy(stageLockedByParent = locked) }
        persist(_uiState.value)
    }

    fun selectHat(hat: PipHat) {
        if (_uiState.value.totalStars < hat.starsRequired) {
            onLockedToyboxItemTapped(hat.displayName, hat.starsRequired)
            return
        }
        soundPort.playOwlHoot()
        _uiState.update {
            it.copy(
                selectedHat = hat,
                pipWiggleCounter = it.pipWiggleCounter + 1,
                lockedItemNotice = null
            )
        }
        persist(_uiState.value)
    }

    fun selectTheme(theme: ClockTheme) {
        if (_uiState.value.totalStars < theme.starsRequired) {
            onLockedToyboxItemTapped(theme.displayName, theme.starsRequired)
            return
        }
        soundPort.playWoodenTick(accent = true)
        _uiState.update { it.copy(selectedTheme = theme, lockedItemNotice = null) }
        persist(_uiState.value)
    }

    fun selectChimePack(pack: ChimePack) {
        if (_uiState.value.totalStars < pack.starsRequired) {
            onLockedToyboxItemTapped(pack.displayName, pack.starsRequired)
            return
        }
        _uiState.update { it.copy(selectedChimePack = pack, lockedItemNotice = null) }
        syncSoundEngineSettings(_uiState.value)
        soundPort.playNumberChime(8)
        persist(_uiState.value)
    }

    fun openToybox(open: Boolean) {
        _uiState.update {
            it.copy(
                showToyboxSheet = open,
                lockedItemNotice = if (open) it.lockedItemNotice else null
            )
        }
    }

    fun openParentCorner(open: Boolean) {
        _uiState.update { it.copy(showParentCornerSheet = open) }
    }

    fun resetProgress() {
        cancelCelebrationJob()
        soundPort.stopSpeaking()
        lastSnapBucket = -1
        schema = progressRepository.resetActiveProfilePreservingSettings()
        val fresh = buildUiStateFromSchema(schema)
        _uiState.value = fresh
        syncSoundEngineSettings(fresh)
    }

    private fun cancelCelebrationJob() {
        celebrationJob?.cancel()
        celebrationJob = null
    }

    override fun onCleared() {
        super.onCleared()
        cancelCelebrationJob()
        noticeJob?.cancel()
        soundPort.release()
    }
}

class ClockViewModelFactory(private val context: Context) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ClockViewModel::class.java)) {
            return ClockViewModel(
                progressRepository = AndroidProgressRepositoryFactory.create(context),
                soundPort = SoundEngine(context),
                timeProvider = SystemClockTimeProvider
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}

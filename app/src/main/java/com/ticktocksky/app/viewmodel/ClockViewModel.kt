package com.ticktocksky.app.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.ticktocksky.app.audio.SoundEngine
import com.ticktocksky.app.data.AndroidProgressRepositoryFactory
import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.domain.ChildProfile
import com.ticktocksky.app.domain.ClockTimeProvider
import com.ticktocksky.app.domain.CustomRoutine
import com.ticktocksky.app.domain.ParentInsightsSummary
import com.ticktocksky.app.domain.PipSpeech
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProfileManager
import com.ticktocksky.app.domain.ProgressRepository
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.domain.QuestEngine
import com.ticktocksky.app.domain.RoutineManager
import com.ticktocksky.app.domain.SoundPort
import com.ticktocksky.app.domain.SpeechKind
import com.ticktocksky.app.domain.SystemClockTimeProvider
import com.ticktocksky.app.model.AppMode
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.DiagnosticFeedback
import com.ticktocksky.app.model.DialStyle
import com.ticktocksky.app.model.MisconceptionTag
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.QuestSource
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
import kotlinx.coroutines.isActive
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
    val totalMinutes: Float = 8f * 60f,
    val mode: AppMode = AppMode.EXPLORE,
    val isLiveNowMode: Boolean = false,
    val activeStage: SkillStage = SkillStage.STAGE_1_HOURS,
    val pendingStagePromotion: SkillStage? = null,
    val isDragging: Boolean = false,
    val hasDraggedOnce: Boolean = false,
    val magicPeekEnabled: Boolean = true,
    val showDigitalBridge: Boolean = true,
    val use24HourFormat: Boolean = false,
    val pipVoice: PipVoice = PipVoice.ESHAN,
    val voiceEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val stageLockedByParent: Boolean = false,
    val activeProfileId: String = ProgressSchemaV2.DEFAULT_PROFILE_ID,
    val activeProfileName: String = ProgressSchemaV2.DEFAULT_PROFILE_NAME,
    val profiles: List<ChildProfile> = listOf(ChildProfile()),
    val totalStars: Int = 0,
    val completedQuestIds: Set<String> = emptySet(),
    val firstTrySolvedByStage: Map<Int, Int> = emptyMap(),
    val noPeekStages: Set<Int> = emptySet(),
    val practicedDaysCount: Int = 0,
    val customRoutines: List<CustomRoutine> = emptyList(),
    val insights: ParentInsightsSummary = ParentInsightsSummary(emptyList(), emptyList(), 0),
    val selectedHat: PipHat = PipHat.NIGHTCAP,
    val selectedTheme: ClockTheme = ClockTheme.CLASSIC_WOOD,
    val selectedDialStyle: DialStyle = DialStyle.ARABIC,
    val selectedChimePack: ChimePack = ChimePack.MARIMBA,
    val currentQuest: StoryQuest? = null,
    val elapsedAccumulatedMinutes: Float = 0f,
    val questAttemptCount: Int = 0,
    val readGuessHour12: Int = 12,
    val readGuessHour24: Int = 12,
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

    val activeStageHasNoPeekStar: Boolean
        get() = activeStage.number in noPeekStages

    val matchingExploreRoutine: CustomRoutine?
        get() = if (mode == AppMode.EXPLORE) {
            RoutineManager.matchingRoutineForExplore(customRoutines, totalMinutes, activeStage)
        } else null

    val isElapsedTimeQuestActive: Boolean
        get() = mode == AppMode.STORY_QUEST && currentQuest?.type == QuestType.ADJUST_CLOCK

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
    private var liveClockJob: Job? = null
    private var isAppInForeground: Boolean = true

    private var proceduralSeedCounter: Long = 100L
    private var questsSinceLastReview: Int = 2
    private var noPeekCleanCountByStage: MutableMap<Int, Int> = mutableMapOf()

    init {
        syncSoundEngineSettings(_uiState.value)
        recordTodayPracticedIfNeeded()
    }

    private fun buildUiStateFromSchema(source: ProgressSchemaV2): ClockUiState {
        val profile = source.activeProfile()
        val settings = source.settings
        return ClockUiState(
            totalMinutes = 8f * 60f,
            mode = AppMode.EXPLORE,
            isLiveNowMode = false,
            activeStage = profile.activeStage,
            magicPeekEnabled = settings.showMagicPeekDefault,
            showDigitalBridge = settings.showDigitalBridge,
            use24HourFormat = settings.use24HourFormat,
            pipVoice = settings.pipVoice,
            voiceEnabled = settings.voiceEnabled,
            soundEffectsEnabled = settings.soundEffectsEnabled,
            stageLockedByParent = settings.stageLockedByParent,
            activeProfileId = profile.id,
            activeProfileName = profile.name,
            profiles = source.profiles,
            totalStars = profile.totalStars,
            completedQuestIds = profile.completedQuestIds,
            firstTrySolvedByStage = profile.firstTrySolvedByStage,
            noPeekStages = profile.noPeekStages,
            practicedDaysCount = profile.practicedEpochDays.size,
            customRoutines = profile.customRoutines,
            insights = ProfileManager.computeInsights(profile),
            selectedHat = profile.selectedHat,
            selectedTheme = profile.selectedTheme,
            selectedDialStyle = DialStyle.fromId(profile.selectedDialStyleId),
            selectedChimePack = profile.selectedChimePack
        )
    }

    private fun recordTodayPracticedIfNeeded() {
        val today = timeProvider.currentEpochDay()
        if (today <= 0L) return
        val active = schema.activeProfile()
        if (today !in active.practicedEpochDays) {
            schema = schema.updateActiveProfile {
                it.copy(practicedEpochDays = it.practicedEpochDays + today)
            }
            progressRepository.save(schema)
            _uiState.update {
                it.copy(
                    practicedDaysCount = schema.activeProfile().practicedEpochDays.size,
                    insights = ProfileManager.computeInsights(schema.activeProfile()),
                    profiles = schema.profiles
                )
            }
        }
    }

    private fun syncSoundEngineSettings(state: ClockUiState) {
        soundPort.pipVoice = state.pipVoice
        soundPort.voiceEnabled = state.voiceEnabled
        soundPort.soundEffectsEnabled = state.soundEffectsEnabled
        soundPort.chimePack = state.selectedChimePack
    }

    private fun persistFromUiAndSchema(
        state: ClockUiState,
        profileTransform: (ChildProfile) -> ChildProfile = { it }
    ) {
        val today = timeProvider.currentEpochDay()
        schema = schema.updateActiveProfile { existing ->
            val days = if (today > 0L) existing.practicedEpochDays + today else existing.practicedEpochDays
            profileTransform(
                existing.copy(
                    activeStageNumber = state.activeStage.number,
                    totalStars = state.totalStars,
                    completedQuestIds = state.completedQuestIds,
                    firstTrySolvedByStage = state.firstTrySolvedByStage,
                    noPeekStages = state.noPeekStages,
                    selectedHatId = state.selectedHat.id,
                    selectedThemeId = state.selectedTheme.id,
                    selectedDialStyleId = state.selectedDialStyle.id,
                    selectedChimePackId = state.selectedChimePack.id,
                    practicedEpochDays = days
                )
            )
        }.copy(
            settings = schema.settings.copy(
                showMagicPeekDefault = state.magicPeekEnabled,
                showDigitalBridge = state.showDigitalBridge,
                use24HourFormat = state.use24HourFormat,
                pipVoice = state.pipVoice,
                voiceEnabled = state.voiceEnabled,
                soundEffectsEnabled = state.soundEffectsEnabled,
                stageLockedByParent = state.stageLockedByParent
            )
        )
        progressRepository.save(schema)
        val updatedActive = schema.activeProfile()
        _uiState.update {
            it.copy(
                profiles = schema.profiles,
                customRoutines = updatedActive.customRoutines,
                practicedDaysCount = updatedActive.practicedEpochDays.size,
                insights = ProfileManager.computeInsights(updatedActive)
            )
        }
    }

    fun onAppBackgrounded() {
        isAppInForeground = false
        soundPort.stopSpeaking()
        stopLiveTickerOnly()
    }

    fun onAppForegrounded() {
        isAppInForeground = true
        if (_uiState.value.isLiveNowMode && _uiState.value.mode == AppMode.EXPLORE) {
            syncToLiveClockNow()
            startLiveTicker()
        }
    }

    /**
     * E3: 1-tap "Right Now!" live real-time sync in Explore mode.
     */
    fun toggleLiveNowMode() {
        val current = _uiState.value
        if (current.mode != AppMode.EXPLORE) return
        if (current.isLiveNowMode) {
            exitLiveNowMode()
            return
        }
        soundPort.playWoodenTick(accent = true)
        val liveMins = ClockMath.normalizeMinutes(timeProvider.currentMinutesOfDay())
        _uiState.update {
            it.copy(
                isLiveNowMode = true,
                totalMinutes = liveMins,
                feedback = null
            )
        }
        speakExploreTime(liveMins, isLive = true)
        if (isAppInForeground) {
            startLiveTicker()
        }
    }

    private fun exitLiveNowMode() {
        soundPort.stopSpeaking()
        stopLiveTickerOnly()
        _uiState.update { it.copy(isLiveNowMode = false) }
    }

    private fun syncToLiveClockNow() {
        val liveMins = ClockMath.normalizeMinutes(timeProvider.currentMinutesOfDay())
        _uiState.update { it.copy(totalMinutes = liveMins) }
    }

    private fun startLiveTicker() {
        stopLiveTickerOnly()
        liveClockJob = viewModelScope.launch {
            while (isActive && _uiState.value.isLiveNowMode && isAppInForeground) {
                delay(15_000L)
                if (_uiState.value.isLiveNowMode && isAppInForeground) {
                    syncToLiveClockNow()
                }
            }
        }
    }

    private fun stopLiveTickerOnly() {
        liveClockJob?.cancel()
        liveClockJob = null
    }

    fun onClockDragDelta(deltaDegrees: Float, draggingHourHand: Boolean): Boolean {
        val current = _uiState.value
        if (current.mode == AppMode.STORY_QUEST && current.currentQuest?.type == QuestType.READ_CLOCK) {
            return false
        }

        val prevMinutes = current.totalMinutes
        val minuteDelta = if (draggingHourHand || !current.activeStage.showMinuteHand) {
            deltaDegrees * 2f
        } else {
            deltaDegrees / 6f
        }
        val updatedMinutes = ClockMath.normalizeMinutes(prevMinutes + minuteDelta)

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
                elapsedAccumulatedMinutes = if (it.isElapsedTimeQuestActive) {
                    it.elapsedAccumulatedMinutes + minuteDelta
                } else it.elapsedAccumulatedMinutes,
                isDragging = true,
                isLiveNowMode = false,
                feedback = if (it.feedback?.isCorrect == false) null else it.feedback
            )
        }
        return crossedBoundary
    }

    fun onClockDragStart() {
        if (_uiState.value.mode == AppMode.EXPLORE || _uiState.value.feedback != null) {
            soundPort.stopSpeaking()
        }
        // Touching any hand exits Live Sync immediately without fighting the child's finger!
        if (_uiState.value.isLiveNowMode) {
            stopLiveTickerOnly()
        }
        val state = _uiState.value
        lastSnapBucket = ClockMath.snapBucketIndex(state.totalMinutes, state.activeStage.snapMinutes)
        _uiState.update { it.copy(isDragging = true, hasDraggedOnce = true, isLiveNowMode = false) }
    }

    fun onClockDragEnd() {
        val current = _uiState.value
        if (current.mode == AppMode.STORY_QUEST && current.currentQuest?.type == QuestType.READ_CLOCK) {
            _uiState.update { it.copy(isDragging = false) }
            return
        }
        val snapped = ClockMath.snapMinutesForStage(current.totalMinutes, current.activeStage)
        val snapCorrection = ClockMath.shortestMinuteDelta(current.totalMinutes, snapped)
        lastSnapBucket = ClockMath.snapBucketIndex(snapped, current.activeStage.snapMinutes)
        _uiState.update {
            it.copy(
                totalMinutes = snapped,
                elapsedAccumulatedMinutes = if (it.isElapsedTimeQuestActive) {
                    it.elapsedAccumulatedMinutes + snapCorrection
                } else it.elapsedAccumulatedMinutes,
                isDragging = false
            )
        }
        soundPort.playWoodenTick(accent = true)
        if (current.mode == AppMode.EXPLORE) {
            speakExploreTime(snapped, isLive = false)
        }
    }

    fun onNumberTapped(hourNumber: Int) {
        val state = _uiState.value
        if (state.isDragging) return
        soundPort.playNumberChime(hourNumber)

        val spoken = when {
            state.activeStage.showMinuteBadges -> {
                val mins = if (hourNumber == 12) 60 else hourNumber * 5
                if (mins == 60) "12 o'clock." else "$mins minutes."
            }
            !state.activeStage.showMinuteHand -> "$hourNumber o'clock."
            else -> "$hourNumber."
        }
        soundPort.speak(spoken, SpeechKind.TAP)

        _uiState.update {
            it.copy(
                lastTappedNumber = hourNumber,
                numberTapCounter = it.numberTapCounter + 1
            )
        }
    }

    fun onPipTapped() {
        val state = _uiState.value
        if (state.mode == AppMode.STORY_QUEST || state.isLiveNowMode) {
            speakCurrentTimeOrPrompt()
        } else {
            soundPort.playOwlHoot()
            val greeting = when (ClockMath.timeOfDayPeriod(state.totalMinutes)) {
                TimeOfDayPeriod.NIGHT -> "It's starry tonight. Let's find the sun!"
                TimeOfDayPeriod.DAWN -> "Good morning! Let's turn the clock."
                else -> "Hello! Let's turn the clock together."
            }
            soundPort.speak(greeting, SpeechKind.GREETING)
        }
        _uiState.update { it.copy(pipWiggleCounter = it.pipWiggleCounter + 1) }
    }

    fun speakCurrentTimeOrPrompt() {
        val state = _uiState.value
        if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
            soundPort.speak(state.currentQuest.spokenPrompt, SpeechKind.PROMPT)
        } else {
            speakExploreTime(state.totalMinutes, isLive = state.isLiveNowMode)
        }
    }

    private fun speakExploreTime(minutes: Float, isLive: Boolean) {
        val state = _uiState.value
        if (isLive && !state.activeStage.showMinuteHand) {
            soundPort.speak(ClockMath.stage1LivePhrasing(minutes, forSpeech = true), SpeechKind.TIME)
            return
        }
        val spoken = ClockMath.bilingualSpokenTime(
            minutes,
            hourOnlyMode = !state.activeStage.showMinuteHand,
            use24Hour = state.use24HourFormat
        )
        val period = if (state.use24HourFormat) "" else " ${ClockMath.timeOfDayPeriod(minutes).spokenPhrase}"
        soundPort.speak("It's $spoken$period.", SpeechKind.TIME)
    }

    fun setMode(mode: AppMode) {
        if (mode == _uiState.value.mode) return
        cancelCelebrationJob()
        stopLiveTickerOnly()
        if (mode == AppMode.STORY_QUEST) {
            val targetStage = _uiState.value.pendingStagePromotion ?: _uiState.value.activeStage
            startNextQuestForStage(targetStage)
        } else {
            soundPort.stopSpeaking()
            val promoted = _uiState.value.pendingStagePromotion
            _uiState.update {
                it.copy(
                    mode = AppMode.EXPLORE,
                    isLiveNowMode = false,
                    activeStage = promoted ?: it.activeStage,
                    pendingStagePromotion = null,
                    feedback = null,
                    isCelebrating = false,
                    unlockQueue = emptyList()
                )
            }
            if (promoted != null) {
                persistFromUiAndSchema(_uiState.value)
            }
        }
    }

    /**
     * E1: Smart Quest Selection:
     * 1. Surfaces a due Mistake Review quest (respecting >=2 cooldown & <=1-in-3 cap).
     * 2. Serves uncompleted curated quests for the stage.
     * 3. Generates fresh infinite procedural quests once curated quests are complete!
     */
    fun startNextQuestForStage(stage: SkillStage) {
        cancelCelebrationJob()
        stopLiveTickerOnly()
        val effectiveStage = _uiState.value.pendingStagePromotion ?: stage
        val profile = schema.activeProfile()
        val completed = _uiState.value.completedQuestIds
        val currentQuest = _uiState.value.currentQuest
        val use24 = _uiState.value.use24HourFormat

        val dueMistake = QuestEngine.nextDueMistake(
            queue = profile.mistakeQueue,
            stage = effectiveStage,
            questsSinceLastReview = questsSinceLastReview
        )

        val next = when {
            dueMistake != null -> {
                questsSinceLastReview = 0
                QuestEngine.buildMistakeReviewQuest(dueMistake, use24Hour = use24)
            }
            else -> {
                questsSinceLastReview++
                val uncompletedCustom = profile.customRoutines
                    .map { RoutineManager.toStageQuest(it, effectiveStage, use24) }
                    .firstOrNull { it.id !in completed && it.id != currentQuest?.id }
                val curated = QuestRepository.questsForStage(effectiveStage)
                val nextCurated = curated.firstOrNull { it.id !in completed && it.id != currentQuest?.id }
                    ?.withClockFormat(use24)
                uncompletedCustom ?: nextCurated ?: QuestEngine.generateProceduralQuest(
                    stage = effectiveStage,
                    seed = ++proceduralSeedCounter * 7919L + effectiveStage.number * 37L + profile.totalStars * 13L,
                    previousTargetMinutes = currentQuest?.targetTotalMinutes,
                    use24Hour = use24
                )
            }
        }

        launchQuest(next, effectiveStage, applyPendingPromotion = _uiState.value.pendingStagePromotion != null)
    }

    /**
     * E6: 1-tap "Practice Trap" launched directly from Parent Corner Insights!
     */
    fun startTrapPractice(tag: MisconceptionTag) {
        cancelCelebrationJob()
        stopLiveTickerOnly()
        val state = _uiState.value
        val trapQuest = QuestEngine.buildTargetedTrapQuest(
            tag = tag,
            activeStage = state.activeStage,
            seed = ++proceduralSeedCounter * 4099L + tag.ordinal * 17L,
            use24Hour = state.use24HourFormat
        )
        _uiState.update { it.copy(showParentCornerSheet = false) }
        launchQuest(trapQuest, trapQuest.stage, applyPendingPromotion = false)
    }

    private fun launchQuest(
        next: StoryQuest,
        effectiveStage: SkillStage,
        applyPendingPromotion: Boolean
    ) {
        val initialGuessHour12 = ((ClockMath.hour12(next.targetTotalMinutes) + 2) % 12).let {
            if (it == 0) 12 else it
        }
        val initialGuessHour24 = (ClockMath.hour24(next.targetTotalMinutes) + 2) % 24
        val initialGuessMinute = if (effectiveStage == SkillStage.STAGE_5_EXACT_MINUTES) {
            ((ClockMath.minute(next.targetTotalMinutes) / 5) * 5 + 15) % 60
        } else {
            0
        }

        _uiState.update {
            it.copy(
                mode = AppMode.STORY_QUEST,
                isLiveNowMode = false,
                activeStage = effectiveStage,
                pendingStagePromotion = null,
                currentQuest = next,
                elapsedAccumulatedMinutes = 0f,
                questAttemptCount = 0,
                totalMinutes = next.startTotalMinutes,
                readGuessHour12 = initialGuessHour12,
                readGuessHour24 = initialGuessHour24,
                readGuessMinute = initialGuessMinute,
                feedback = null,
                isCelebrating = false,
                unlockQueue = emptyList()
            )
        }
        if (applyPendingPromotion) {
            persistFromUiAndSchema(_uiState.value)
        }
        soundPort.speak(next.spokenPrompt, SpeechKind.PROMPT)
    }

    fun adjustReadGuessHour(delta: Int) {
        if (_uiState.value.feedback != null) soundPort.stopSpeaking()
        soundPort.playWoodenTick(accent = true)
        _uiState.update { state ->
            if (state.use24HourFormat) {
                val next24 = ((state.readGuessHour24 + delta) % 24 + 24) % 24
                val next12 = (next24 % 12).let { if (it == 0) 12 else it }
                state.copy(readGuessHour24 = next24, readGuessHour12 = next12, feedback = null)
            } else {
                val next12 = ((state.readGuessHour12 - 1 + delta) % 12 + 12) % 12 + 1
                state.copy(readGuessHour12 = next12, readGuessHour24 = next12 % 12, feedback = null)
            }
        }
    }

    fun adjustReadGuessMinute(deltaStep: Int) {
        val state = _uiState.value
        val step = state.activeStage.snapMinutes.coerceAtMost(30)
        adjustReadGuessMinuteByDelta(deltaStep * step)
    }

    fun adjustReadGuessMinuteByDelta(deltaMinutes: Int) {
        if (_uiState.value.feedback != null) soundPort.stopSpeaking()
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
            QuestType.SET_CLOCK -> ClockMath.evaluateSetClockQuest(
                currentTotalMinutes = snappedMinutes,
                quest = quest,
                use24Hour = state.use24HourFormat
            )
            QuestType.READ_CLOCK -> ClockMath.evaluateReadClockQuest(
                guessedHour12 = state.readGuessHour12,
                guessedMinute = state.readGuessMinute,
                quest = quest,
                use24Hour = state.use24HourFormat,
                guessedHour24 = if (state.use24HourFormat) state.readGuessHour24 else null
            )
            QuestType.ADJUST_CLOCK -> ClockMath.evaluateAdjustClockQuest(
                accumulatedDeltaMinutes = state.elapsedAccumulatedMinutes,
                quest = quest,
                use24Hour = state.use24HourFormat
            )
        }

        val activeProfile = schema.activeProfile()
        val isFirstTry = state.questAttemptCount == 0

        if (feedback.isCorrect) {
            soundPort.playCelebration()

            val wasAlreadyCompleted = quest.source == QuestSource.CURATED && quest.id in state.completedQuestIds
            var nextProceduralCounter = activeProfile.proceduralSolvedSinceStar
            val earnedStars = when (quest.source) {
                QuestSource.CURATED -> if (wasAlreadyCompleted) 0 else 1
                QuestSource.MISTAKE_REVIEW -> 1
                QuestSource.CUSTOM_ROUTINE -> if (quest.id in state.completedQuestIds) 0 else 1
                QuestSource.PROCEDURAL -> {
                    nextProceduralCounter += 1
                    if (nextProceduralCounter >= 2) {
                        nextProceduralCounter = 0
                        1
                    } else {
                        0
                    }
                }
            }

            val newStars = state.totalStars + earnedStars
            val newCompleted = if (quest.source == QuestSource.CURATED || quest.source == QuestSource.CUSTOM_ROUTINE) {
                state.completedQuestIds + quest.id
            } else {
                state.completedQuestIds
            }

            val currentStageFirstTry = state.firstTrySolvedByStage[state.activeStage.number] ?: 0
            val updatedFirstTryMap = if (isFirstTry) {
                state.firstTrySolvedByStage + (state.activeStage.number to (currentStageFirstTry + 1))
            } else {
                state.firstTrySolvedByStage
            }

            // Silent No-Peek Star: awarded when child gets 3 first-try solves in a stage with X-Ray OFF
            var updatedNoPeekStages = state.noPeekStages
            if (isFirstTry && !state.magicPeekEnabled) {
                val count = (noPeekCleanCountByStage[state.activeStage.number] ?: 0) + 1
                noPeekCleanCountByStage[state.activeStage.number] = count
                if (count >= 3) {
                    updatedNoPeekStages = updatedNoPeekStages + state.activeStage.number
                }
            }

            val finalFeedback = if (wasAlreadyCompleted) {
                feedback.copy(
                    headline = "${quest.celebrationText} (Replay Pro!)"
                )
            } else {
                feedback
            }
            soundPort.speak(finalFeedback.spokenHint, SpeechKind.PRAISE)

            val unlockToasts = mutableListOf<UnlockToast>()
            if (earnedStars > 0) {
                unlockToasts += detectAllNewUnlocks(oldStars = state.totalStars, newStars = newStars)
            }

            // Defer stage promotion until child taps "Next Adventure!"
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

            val updatedQueue = QuestEngine.onQuestSolved(activeProfile.mistakeQueue, quest)
            val updatedStats = ProfileManager.recordAttemptResult(
                stats = activeProfile.misconceptionStats,
                stage = quest.stage,
                isCorrect = true,
                isFirstTry = isFirstTry,
                misconceptionTag = null
            )

            _uiState.update {
                it.copy(
                    totalMinutes = quest.targetTotalMinutes,
                    totalStars = newStars,
                    completedQuestIds = newCompleted,
                    firstTrySolvedByStage = updatedFirstTryMap,
                    noPeekStages = updatedNoPeekStages,
                    pendingStagePromotion = candidateNextStage,
                    feedback = finalFeedback,
                    isCelebrating = true,
                    unlockQueue = unlockToasts
                )
            }
            persistFromUiAndSchema(_uiState.value) { profile ->
                profile.copy(
                    mistakeQueue = updatedQueue,
                    misconceptionStats = updatedStats,
                    proceduralSolvedSinceStar = nextProceduralCounter
                )
            }

            cancelCelebrationJob()
            celebrationJob = viewModelScope.launch {
                delay(2400L)
                _uiState.update { it.copy(isCelebrating = false) }
            }
        } else {
            soundPort.playGentleNudge()
            soundPort.speak(feedback.spokenHint, SpeechKind.HINT)
            val tag = feedback.misconceptionTag ?: MisconceptionTag.HOUR_OFF
            val updatedQueue = QuestEngine.recordMistake(activeProfile.mistakeQueue, quest, tag)
            val updatedStats = ProfileManager.recordAttemptResult(
                stats = activeProfile.misconceptionStats,
                stage = quest.stage,
                isCorrect = false,
                isFirstTry = false,
                misconceptionTag = tag
            )
            val nextAttemptCount = state.questAttemptCount + 1
            // Auto-enable X-Ray on gentle coaching nudge (especially after 2 misses)
            val autoShowPeek = state.magicPeekEnabled || nextAttemptCount >= 1

            _uiState.update {
                it.copy(
                    totalMinutes = if (quest.type == QuestType.SET_CLOCK) snappedMinutes else it.totalMinutes,
                    questAttemptCount = nextAttemptCount,
                    feedback = feedback,
                    magicPeekEnabled = autoShowPeek
                )
            }
            persistFromUiAndSchema(_uiState.value) { profile ->
                profile.copy(
                    mistakeQueue = updatedQueue,
                    misconceptionStats = updatedStats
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

    fun onLockedToyboxItemTapped(itemName: String, starsRequired: Int) {
        val needed = (starsRequired - _uiState.value.totalStars).coerceAtLeast(1)
        val starWord = if (needed == 1) "star" else "stars"
        val message = "Earn $needed more $starWord to unlock $itemName!"
        soundPort.playGentleNudge()
        soundPort.speak(PipSpeech.LOCKED_TOYBOX_SPEECH, SpeechKind.HINT)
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
            unlocks += UnlockToast("New Clock Theme: ${it.displayName}!", UnlockToastTarget.TOYBOX)
        }
        DialStyle.entries.filter { it.starsRequired in (oldStars + 1)..newStars }.forEach {
            unlocks += UnlockToast("New Wall Clock: ${it.displayName}!", UnlockToastTarget.TOYBOX)
        }
        ChimePack.entries.filter { it.starsRequired in (oldStars + 1)..newStars }.forEach {
            unlocks += UnlockToast("New Sound: ${it.displayName}!", UnlockToastTarget.TOYBOX)
        }
        return unlocks
    }

    // ==================== E5: Offline Custom Family Routines ("My Day with Pip") ====================

    fun addCustomRoutine(label: String, emoji: String, hour24: Int, minute: Int) {
        schema = schema.updateActiveProfile { profile ->
            RoutineManager.addRoutine(profile, label, emoji, hour24, minute)
        }
        progressRepository.save(schema)
        val active = schema.activeProfile()
        _uiState.update {
            it.copy(
                customRoutines = active.customRoutines,
                profiles = schema.profiles
            )
        }
    }

    fun deleteCustomRoutine(routineId: String) {
        schema = schema.updateActiveProfile { profile ->
            RoutineManager.deleteRoutine(profile, routineId)
        }
        progressRepository.save(schema)
        val active = schema.activeProfile()
        _uiState.update {
            it.copy(
                customRoutines = active.customRoutines,
                completedQuestIds = active.completedQuestIds,
                profiles = schema.profiles
            )
        }
    }

    fun startRoutineQuest(routine: CustomRoutine) {
        cancelCelebrationJob()
        stopLiveTickerOnly()
        val state = _uiState.value
        val quest = RoutineManager.toStageQuest(routine, state.activeStage, use24Hour = state.use24HourFormat)
        _uiState.update { it.copy(showParentCornerSheet = false) }
        launchQuest(quest, state.activeStage, applyPendingPromotion = false)
    }

    /**
     * TalkBack custom accessibility action to step clock hands forward/backward cleanly.
     */
    fun stepClockForAccessibility(forward: Boolean) {
        val current = _uiState.value
        if (current.isReadQuestUnsolved) return
        if (current.feedback?.isCorrect == false) soundPort.stopSpeaking()
        val step = current.activeStage.snapMinutes.toFloat() * if (forward) 1f else -1f
        val next = ClockMath.snapMinutesForStage(current.totalMinutes + step, current.activeStage)
        soundPort.playWoodenTick(accent = true)
        _uiState.update {
            it.copy(
                totalMinutes = next,
                isLiveNowMode = false,
                elapsedAccumulatedMinutes = if (it.isElapsedTimeQuestActive) {
                    it.elapsedAccumulatedMinutes + step
                } else it.elapsedAccumulatedMinutes,
                feedback = if (it.feedback?.isCorrect == false) null else it.feedback
            )
        }
        if (current.mode == AppMode.EXPLORE) {
            speakExploreTime(next, isLive = false)
        }
    }

    // ==================== E6: Offline Multi-Child Profiles ====================

    fun addProfile(name: String, avatarId: String = ProfileManager.AVATARS[schema.profiles.size % ProfileManager.AVATARS.size].first) {
        if (schema.profiles.size >= ProgressSchemaV2.MAX_PROFILES) return
        cancelCelebrationJob()
        stopLiveTickerOnly()
        soundPort.stopSpeaking()
        schema = ProfileManager.addProfile(schema, name, avatarId)
        progressRepository.save(schema)
        noPeekCleanCountByStage.clear()
        val nextState = buildUiStateFromSchema(schema).copy(showParentCornerSheet = _uiState.value.showParentCornerSheet)
        _uiState.value = nextState
        syncSoundEngineSettings(nextState)
    }

    fun switchProfile(profileId: String) {
        if (profileId == schema.activeProfileId) return
        cancelCelebrationJob()
        stopLiveTickerOnly()
        soundPort.stopSpeaking()
        lastSnapBucket = -1
        noPeekCleanCountByStage.clear()
        schema = ProfileManager.switchProfile(schema, profileId)
        progressRepository.save(schema)
        val nextState = buildUiStateFromSchema(schema).copy(showParentCornerSheet = _uiState.value.showParentCornerSheet)
        _uiState.value = nextState
        syncSoundEngineSettings(nextState)
        recordTodayPracticedIfNeeded()
    }

    fun deleteProfile(profileId: String) {
        if (schema.profiles.size <= 1) return
        cancelCelebrationJob()
        stopLiveTickerOnly()
        soundPort.stopSpeaking()
        schema = ProfileManager.deleteProfile(schema, profileId)
        progressRepository.save(schema)
        val nextState = buildUiStateFromSchema(schema).copy(showParentCornerSheet = _uiState.value.showParentCornerSheet)
        _uiState.value = nextState
        syncSoundEngineSettings(nextState)
    }

    // ==================== Scaffolds, Audio & Settings ====================

    fun toggleMagicPeek() {
        soundPort.playWoodenTick(accent = false)
        _uiState.update { it.copy(magicPeekEnabled = !it.magicPeekEnabled) }
        persistFromUiAndSchema(_uiState.value)
    }

    fun toggleDigitalBridge() {
        soundPort.playWoodenTick(accent = false)
        _uiState.update { it.copy(showDigitalBridge = !it.showDigitalBridge) }
        persistFromUiAndSchema(_uiState.value)
    }

    // Reformat only the instruction. Restarting the quest would reset the hands and attempts.
    private fun StoryQuest.withClockFormat(use24: Boolean): StoryQuest {
        if (type == QuestType.READ_CLOCK) return this
        val speech = when {
            source == QuestSource.CURATED && !use24 ->
                QuestRepository.allQuests.first { it.id == id }.spokenPrompt
            source == QuestSource.CURATED -> "Set the clock to ${ClockMath.spokenTime24(targetTotalMinutes)}."
            source == QuestSource.CUSTOM_ROUTINE ->
                RoutineManager.spokenPrompt(title, targetTotalMinutes, stage, use24)
            type == QuestType.ADJUST_CLOCK && source == QuestSource.PROCEDURAL ->
                QuestEngine.elapsedPrompt(startTotalMinutes, targetDeltaMinutes, use24)
            else -> QuestEngine.setClockPrompt(targetTotalMinutes, stage, use24, source)
        }
        return copy(spokenPrompt = speech)
    }

    fun setUse24HourFormat(enabled: Boolean) {
        soundPort.playWoodenTick(accent = false)
        _uiState.update {
            it.copy(use24HourFormat = enabled, currentQuest = it.currentQuest?.withClockFormat(enabled))
        }
        persistFromUiAndSchema(_uiState.value)
    }

    fun toggleMuteAll() {
        val nextEnabled = !(_uiState.value.voiceEnabled || _uiState.value.soundEffectsEnabled)
        _uiState.update {
            it.copy(voiceEnabled = nextEnabled, soundEffectsEnabled = nextEnabled)
        }
        syncSoundEngineSettings(_uiState.value)
        if (!nextEnabled) soundPort.stopSpeaking()
        persistFromUiAndSchema(_uiState.value)
    }

    fun selectPipVoice(voice: PipVoice) {
        if (_uiState.value.pipVoice == voice) return
        soundPort.stopSpeaking()
        _uiState.update { it.copy(pipVoice = voice) }
        soundPort.pipVoice = voice
        persistFromUiAndSchema(_uiState.value)
        previewVoice()
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _uiState.update { it.copy(voiceEnabled = enabled) }
        syncSoundEngineSettings(_uiState.value)
        if (!enabled) soundPort.stopSpeaking()
        persistFromUiAndSchema(_uiState.value)
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(soundEffectsEnabled = enabled) }
        syncSoundEngineSettings(_uiState.value)
        persistFromUiAndSchema(_uiState.value)
    }

    fun selectStageFromParent(stage: SkillStage, lockStage: Boolean = _uiState.value.stageLockedByParent) {
        cancelCelebrationJob()
        val snapped = if (_uiState.value.isLiveNowMode) {
            _uiState.value.totalMinutes
        } else {
            ClockMath.snapMinutesForStage(_uiState.value.totalMinutes, stage)
        }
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
        persistFromUiAndSchema(_uiState.value)
        if (_uiState.value.mode == AppMode.STORY_QUEST) {
            startNextQuestForStage(stage)
        }
    }

    fun setStageLockedByParent(locked: Boolean) {
        _uiState.update { it.copy(stageLockedByParent = locked) }
        persistFromUiAndSchema(_uiState.value)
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
        persistFromUiAndSchema(_uiState.value)
    }

    fun selectTheme(theme: ClockTheme) {
        if (_uiState.value.totalStars < theme.starsRequired) {
            onLockedToyboxItemTapped(theme.displayName, theme.starsRequired)
            return
        }
        soundPort.playWoodenTick(accent = true)
        _uiState.update { it.copy(selectedTheme = theme, lockedItemNotice = null) }
        persistFromUiAndSchema(_uiState.value)
    }

    fun selectDialStyle(style: DialStyle) {
        if (_uiState.value.totalStars < style.starsRequired) {
            onLockedToyboxItemTapped(style.displayName, style.starsRequired)
            return
        }
        soundPort.playWoodenTick(accent = true)
        _uiState.update { it.copy(selectedDialStyle = style, lockedItemNotice = null) }
        persistFromUiAndSchema(_uiState.value)
    }

    fun selectChimePack(pack: ChimePack) {
        if (_uiState.value.totalStars < pack.starsRequired) {
            onLockedToyboxItemTapped(pack.displayName, pack.starsRequired)
            return
        }
        _uiState.update { it.copy(selectedChimePack = pack, lockedItemNotice = null) }
        syncSoundEngineSettings(_uiState.value)
        soundPort.playNumberChime(8)
        persistFromUiAndSchema(_uiState.value)
    }

    fun openToybox(open: Boolean) {
        _uiState.update {
            it.copy(
                showToyboxSheet = open,
                lockedItemNotice = if (open) it.lockedItemNotice else null
            )
        }
    }

    fun previewVoice() {
        val state = _uiState.value
        if (state.showParentCornerSheet && state.voiceEnabled && soundPort.canPreviewVoice) {
            soundPort.speak(PipSpeech.PREVIEW, SpeechKind.PROMPT)
        }
    }

    fun openParentCorner(open: Boolean) {
        soundPort.stopSpeaking()
        _uiState.update { it.copy(showParentCornerSheet = open) }
    }

    fun resetProgress() {
        cancelCelebrationJob()
        stopLiveTickerOnly()
        soundPort.stopSpeaking()
        lastSnapBucket = -1
        noPeekCleanCountByStage.clear()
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
        stopLiveTickerOnly()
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

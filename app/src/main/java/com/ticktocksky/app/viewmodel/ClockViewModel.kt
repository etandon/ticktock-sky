package com.ticktocksky.app.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ticktocksky.app.audio.SoundEngine
import com.ticktocksky.app.data.PersistedProgress
import com.ticktocksky.app.data.ProgressStore
import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.model.AppMode
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.DiagnosticFeedback
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ClockUiState(
    val totalMinutes: Float = 8f * 60f, // Cold-start directly on cheerful 8:00 AM sunrise!
    val mode: AppMode = AppMode.EXPLORE,
    val activeStage: SkillStage = SkillStage.STAGE_1_HOURS,
    val isDragging: Boolean = false,
    val magicPeekEnabled: Boolean = true,
    val showDigitalBridge: Boolean = true,
    val voiceEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val stageLockedByParent: Boolean = false,
    val totalStars: Int = 0,
    val completedQuestIds: Set<String> = emptySet(),
    val selectedHat: PipHat = PipHat.NIGHTCAP,
    val selectedTheme: ClockTheme = ClockTheme.CLASSIC_WOOD,
    val selectedChimePack: ChimePack = ChimePack.MARIMBA,
    val currentQuest: StoryQuest? = null,
    val readGuessHour12: Int = 12,
    val readGuessMinute: Int = 0,
    val feedback: DiagnosticFeedback? = null,
    val isCelebrating: Boolean = false,
    val lastTappedNumber: Int? = null,
    val numberTapCounter: Int = 0,
    val pipWiggleCounter: Int = 0,
    val showToyboxSheet: Boolean = false,
    val showParentCornerSheet: Boolean = false,
    val newlyUnlockedMessage: String? = null
) {
    val activeHighlightHourZone: Int?
        get() = feedback?.highlightHourZone

    val activeHighlightMinuteArcTo: Int?
        get() = feedback?.highlightMinuteArcTo

    fun stageCompletedCount(stage: SkillStage): Int {
        val stageIds = QuestRepository.questsForStage(stage).map { it.id }.toSet()
        return completedQuestIds.count { it in stageIds }
    }

    fun stageTotalCount(stage: SkillStage): Int = QuestRepository.questsForStage(stage).size
}

class ClockViewModel(application: Application) : AndroidViewModel(application) {

    private val progressStore = ProgressStore(application)
    val soundEngine = SoundEngine(application)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<ClockUiState> = _uiState.asStateFlow()

    private var lastSnapBucket: Int = -1

    init {
        syncSoundEngineSettings(_uiState.value)
    }

    private fun loadInitialState(): ClockUiState {
        val saved = progressStore.load()
        return ClockUiState(
            totalMinutes = 8f * 60f, // 8:00 AM cheerful treehouse morning
            mode = AppMode.EXPLORE,
            activeStage = saved.activeStage,
            magicPeekEnabled = saved.showMagicPeekDefault,
            showDigitalBridge = saved.showDigitalBridge,
            voiceEnabled = saved.voiceEnabled,
            soundEffectsEnabled = saved.soundEffectsEnabled,
            stageLockedByParent = saved.stageLockedByParent,
            totalStars = saved.totalStars,
            completedQuestIds = saved.completedQuestIds,
            selectedHat = saved.selectedHat,
            selectedTheme = saved.selectedTheme,
            selectedChimePack = saved.selectedChimePack
        )
    }

    private fun syncSoundEngineSettings(state: ClockUiState) {
        soundEngine.voiceEnabled = state.voiceEnabled
        soundEngine.soundEffectsEnabled = state.soundEffectsEnabled
        soundEngine.chimePack = state.selectedChimePack
    }

    private fun persist(state: ClockUiState) {
        progressStore.save(
            PersistedProgress(
                activeStage = state.activeStage,
                totalStars = state.totalStars,
                completedQuestIds = state.completedQuestIds,
                selectedHat = state.selectedHat,
                selectedTheme = state.selectedTheme,
                selectedChimePack = state.selectedChimePack,
                showMagicPeekDefault = state.magicPeekEnabled,
                showDigitalBridge = state.showDigitalBridge,
                voiceEnabled = state.voiceEnabled,
                soundEffectsEnabled = state.soundEffectsEnabled,
                stageLockedByParent = state.stageLockedByParent
            )
        )
    }

    /**
     * Continuous 60fps geared drag update. Returns true when a magnetic snap boundary is crossed
     * so the UI fires synchronized CLOCK_TICK haptics + wooden click sound.
     */
    fun onClockDragDelta(deltaDegrees: Float, draggingHourHand: Boolean): Boolean {
        val current = _uiState.value
        if (current.mode == AppMode.STORY_QUEST && current.currentQuest?.type == QuestType.READ_CLOCK) {
            return false
        }

        val updatedMinutes = if (draggingHourHand || !current.activeStage.showMinuteHand) {
            ClockMath.applyHourHandDelta(current.totalMinutes, deltaDegrees)
        } else {
            ClockMath.applyMinuteHandDelta(current.totalMinutes, deltaDegrees)
        }

        val step = current.activeStage.snapMinutes
        val bucket = ClockMath.snapBucketIndex(updatedMinutes, step)
        val crossedBoundary = lastSnapBucket != -1 && bucket != lastSnapBucket
        lastSnapBucket = bucket

        if (crossedBoundary) {
            val isHourAccent = (ClockMath.discreteTotalMinutes(updatedMinutes) % 60) == 0
            soundEngine.playWoodenTick(accent = isHourAccent)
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
        soundEngine.stopSpeaking()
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
        _uiState.update {
            it.copy(
                totalMinutes = snapped,
                isDragging = false
            )
        }
        soundEngine.playWoodenTick(accent = true)
        if (current.mode == AppMode.EXPLORE) {
            val spoken = ClockMath.spokenTime(
                snapped,
                hourOnlyMode = !current.activeStage.showMinuteHand
            )
            soundEngine.speak("It's $spoken!")
        }
    }

    /**
     * Stationary-tap only marimba numeral interaction (strictly suppressed during drag).
     */
    fun onNumberTapped(hourNumber: Int) {
        val state = _uiState.value
        if (state.isDragging) return
        soundEngine.playNumberChime(hourNumber)

        val spoken = when {
            state.activeStage.showMinuteBadges -> {
                val mins = if (hourNumber == 12) 60 else hourNumber * 5
                if (mins == 60) "12 — o'clock!" else "$mins minutes!"
            }
            !state.activeStage.showMinuteHand -> "$hourNumber o'clock!"
            else -> "$hourNumber!"
        }
        soundEngine.speak(spoken)

        _uiState.update {
            it.copy(
                lastTappedNumber = hourNumber,
                numberTapCounter = it.numberTapCounter + 1
            )
        }
    }

    fun onPipTapped() {
        soundEngine.playOwlHoot()
        val state = _uiState.value
        val period = ClockMath.timeOfDayPeriod(state.totalMinutes)
        val greeting = if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
            state.currentQuest.spokenPrompt
        } else {
            when (period) {
                com.ticktocksky.app.model.TimeOfDayPeriod.NIGHT ->
                    "Hoo-hoo! It's starry night! Spin the clock to bring up the sun!"
                com.ticktocksky.app.model.TimeOfDayPeriod.DAWN ->
                    "Good morning! Turn the clock hands to play through my day!"
                else ->
                    "Hoo-hoo! It's ${ClockMath.spokenTime(state.totalMinutes, !state.activeStage.showMinuteHand)}!"
            }
        }
        soundEngine.speak(greeting)
        _uiState.update { it.copy(pipWiggleCounter = it.pipWiggleCounter + 1) }
    }

    fun speakCurrentTimeOrPrompt() {
        val state = _uiState.value
        if (state.mode == AppMode.STORY_QUEST && state.currentQuest != null) {
            soundEngine.speak(state.currentQuest.spokenPrompt)
        } else {
            val spoken = ClockMath.spokenTime(
                state.totalMinutes,
                hourOnlyMode = !state.activeStage.showMinuteHand
            )
            val period = ClockMath.timeOfDayPeriod(state.totalMinutes).label.lowercase()
            soundEngine.speak("It's $spoken in the $period!")
        }
    }

    fun setMode(mode: AppMode) {
        if (mode == _uiState.value.mode) return
        if (mode == AppMode.STORY_QUEST) {
            startNextQuestForStage(_uiState.value.activeStage)
        } else {
            soundEngine.stopSpeaking()
            _uiState.update {
                it.copy(
                    mode = AppMode.EXPLORE,
                    feedback = null,
                    isCelebrating = false,
                    newlyUnlockedMessage = null
                )
            }
        }
    }

    fun startNextQuestForStage(stage: SkillStage) {
        val quests = QuestRepository.questsForStage(stage)
        val completed = _uiState.value.completedQuestIds
        val currentId = _uiState.value.currentQuest?.id
        val next = quests.firstOrNull { it.id !in completed && it.id != currentId }
            ?: quests.firstOrNull { it.id != currentId }
            ?: quests.first()

        val initialGuessHour = ((ClockMath.hour12(next.targetTotalMinutes) + 2) % 12).let {
            if (it == 0) 12 else it
        }

        _uiState.update {
            it.copy(
                mode = AppMode.STORY_QUEST,
                activeStage = stage,
                currentQuest = next,
                totalMinutes = next.startTotalMinutes,
                readGuessHour12 = initialGuessHour,
                readGuessMinute = 0,
                feedback = null,
                isCelebrating = false,
                newlyUnlockedMessage = null
            )
        }
        soundEngine.speak(next.spokenPrompt)
    }

    fun adjustReadGuessHour(delta: Int) {
        soundEngine.playWoodenTick(accent = true)
        _uiState.update { state ->
            val next = ((state.readGuessHour12 - 1 + delta) % 12 + 12) % 12 + 1
            state.copy(readGuessHour12 = next, feedback = null)
        }
    }

    fun adjustReadGuessMinute(deltaStep: Int) {
        soundEngine.playWoodenTick(accent = false)
        _uiState.update { state ->
            val step = state.activeStage.snapMinutes.coerceAtMost(30)
            val next = ((state.readGuessMinute + deltaStep * step) % 60 + 60) % 60
            state.copy(readGuessMinute = next, feedback = null)
        }
    }

    fun checkQuestAnswer() {
        val state = _uiState.value
        val quest = state.currentQuest ?: return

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
            soundEngine.playCelebration()
            soundEngine.speak(feedback.spokenHint)

            val wasAlreadyCompleted = quest.id in state.completedQuestIds
            val newStars = state.totalStars + 1
            val newCompleted = state.completedQuestIds + quest.id
            val unlockMessage = detectNewUnlock(oldStars = state.totalStars, newStars = newStars)

            // Auto-advance stage if child completed all quests in stage and parent hasn't locked stage
            val stageQuests = QuestRepository.questsForStage(state.activeStage)
            val stageMastered = stageQuests.all { it.id in newCompleted }
            val promotedStage = if (stageMastered && !state.stageLockedByParent && !wasAlreadyCompleted) {
                SkillStage.fromNumber((state.activeStage.number + 1).coerceAtMost(5))
            } else {
                state.activeStage
            }

            _uiState.update {
                it.copy(
                    totalMinutes = quest.targetTotalMinutes,
                    totalStars = newStars,
                    completedQuestIds = newCompleted,
                    activeStage = promotedStage,
                    feedback = feedback,
                    isCelebrating = true,
                    newlyUnlockedMessage = unlockMessage ?: if (promotedStage != state.activeStage) {
                        "Unlocked ${promotedStage.title}!"
                    } else null
                )
            }
            persist(_uiState.value)

            viewModelScope.launch {
                delay(2400L)
                _uiState.update { it.copy(isCelebrating = false) }
            }
        } else {
            soundEngine.playGentleNudge()
            soundEngine.speak(feedback.spokenHint)
            _uiState.update {
                it.copy(
                    totalMinutes = if (quest.type == QuestType.SET_CLOCK) snappedMinutes else it.totalMinutes,
                    feedback = feedback,
                    // Automatically show Magic Peek X-Ray scaffold on Control-of-Error nudge!
                    magicPeekEnabled = true
                )
            }
        }
    }

    private fun detectNewUnlock(oldStars: Int, newStars: Int): String? {
        PipHat.entries.firstOrNull { it.starsRequired in (oldStars + 1)..newStars }?.let {
            return "New Pip Hat: ${it.displayName}!"
        }
        ClockTheme.entries.firstOrNull { it.starsRequired in (oldStars + 1)..newStars }?.let {
            return "New Clock Dial: ${it.displayName}!"
        }
        ChimePack.entries.firstOrNull { it.starsRequired in (oldStars + 1)..newStars }?.let {
            return "New Sound: ${it.displayName}!"
        }
        return null
    }

    fun toggleMagicPeek() {
        soundEngine.playWoodenTick(accent = false)
        _uiState.update { it.copy(magicPeekEnabled = !it.magicPeekEnabled) }
        persist(_uiState.value)
    }

    fun toggleDigitalBridge() {
        soundEngine.playWoodenTick(accent = false)
        _uiState.update { it.copy(showDigitalBridge = !it.showDigitalBridge) }
        persist(_uiState.value)
    }

    fun toggleMuteAll() {
        val nextEnabled = !(_uiState.value.voiceEnabled || _uiState.value.soundEffectsEnabled)
        _uiState.update {
            it.copy(voiceEnabled = nextEnabled, soundEffectsEnabled = nextEnabled)
        }
        syncSoundEngineSettings(_uiState.value)
        if (!nextEnabled) soundEngine.stopSpeaking()
        persist(_uiState.value)
    }

    fun setVoiceEnabled(enabled: Boolean) {
        _uiState.update { it.copy(voiceEnabled = enabled) }
        syncSoundEngineSettings(_uiState.value)
        if (!enabled) soundEngine.stopSpeaking()
        persist(_uiState.value)
    }

    fun setSoundEffectsEnabled(enabled: Boolean) {
        _uiState.update { it.copy(soundEffectsEnabled = enabled) }
        syncSoundEngineSettings(_uiState.value)
        persist(_uiState.value)
    }

    fun selectStageFromParent(stage: SkillStage, lockStage: Boolean = _uiState.value.stageLockedByParent) {
        val snapped = ClockMath.snapMinutesForStage(_uiState.value.totalMinutes, stage)
        _uiState.update {
            it.copy(
                activeStage = stage,
                stageLockedByParent = lockStage,
                totalMinutes = snapped,
                feedback = null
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
        if (_uiState.value.totalStars < hat.starsRequired) return
        soundEngine.playOwlHoot()
        _uiState.update { it.copy(selectedHat = hat, pipWiggleCounter = it.pipWiggleCounter + 1) }
        persist(_uiState.value)
    }

    fun selectTheme(theme: ClockTheme) {
        if (_uiState.value.totalStars < theme.starsRequired) return
        soundEngine.playWoodenTick(accent = true)
        _uiState.update { it.copy(selectedTheme = theme) }
        persist(_uiState.value)
    }

    fun selectChimePack(pack: ChimePack) {
        if (_uiState.value.totalStars < pack.starsRequired) return
        _uiState.update { it.copy(selectedChimePack = pack) }
        syncSoundEngineSettings(_uiState.value)
        soundEngine.playNumberChime(8)
        persist(_uiState.value)
    }

    fun openToybox(open: Boolean) {
        _uiState.update { it.copy(showToyboxSheet = open) }
    }

    fun openParentCorner(open: Boolean) {
        _uiState.update { it.copy(showParentCornerSheet = open) }
    }

    fun resetProgress() {
        progressStore.reset()
        soundEngine.stopSpeaking()
        val fresh = ClockUiState()
        _uiState.value = fresh
        syncSoundEngineSettings(fresh)
    }

    override fun onCleared() {
        super.onCleared()
        soundEngine.release()
    }
}

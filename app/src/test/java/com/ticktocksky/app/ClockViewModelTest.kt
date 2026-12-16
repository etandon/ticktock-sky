package com.ticktocksky.app

import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.domain.ClockTimeProvider
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProgressRepository
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.domain.SoundPort
import com.ticktocksky.app.model.AppMode
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.viewmodel.ClockViewModel
import com.ticktocksky.app.viewmodel.UnlockToastTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ClockViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private class FakeProgressRepository(
        private var current: ProgressSchemaV2 = ProgressSchemaV2()
    ) : ProgressRepository {
        var saveCount = 0
        override fun load(): ProgressSchemaV2 = current
        override fun save(schema: ProgressSchemaV2) {
            saveCount++
            current = schema
        }

        override fun resetActiveProfilePreservingSettings(): ProgressSchemaV2 {
            val active = current.activeProfile()
            current = current.updateActiveProfile {
                it.copy(
                    activeStageNumber = 1,
                    totalStars = 0,
                    completedQuestIds = emptySet(),
                    firstTrySolvedByStage = emptyMap()
                )
            }
            return current
        }
    }

    private class FakeSoundPort : SoundPort {
        override var pipVoice = PipVoice.ESHAN
        override var voiceEnabled: Boolean = true
        override var soundEffectsEnabled: Boolean = true
        override var chimePack: ChimePack = ChimePack.MARIMBA
        override var isTtsAvailable: Boolean = true

        val spoken = mutableListOf<String>()
        var stopSpeakingCalls = 0
        var tickAccents = mutableListOf<Boolean>()
        var celebrations = 0
        var nudges = 0
        var released = false

        override fun speak(text: String) {
            if (voiceEnabled) spoken += text
        }

        override fun stopSpeaking() {
            stopSpeakingCalls++
        }

        override fun playWoodenTick(accent: Boolean) {
            if (soundEffectsEnabled) tickAccents += accent
        }

        override fun playNumberChime(hourNumber: Int) {}
        override fun playCelebration() { celebrations++ }
        override fun playGentleNudge() { nudges++ }
        override fun playOwlHoot() {}
        override fun release() { released = true }
    }

    private class FakeTimeProvider(
        var minutes: Float = 8f * 60f,
        var epochDay: Long = 20000L
    ) : ClockTimeProvider {
        override fun currentMinutesOfDay(): Float = minutes
        override fun currentEpochDay(): Long = epochDay
    }

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun afterCuratedQuestsCompleted_launchesInfiniteProceduralPracticeAndPacesStarsEveryTwoSolves() = runTest {
        val allStage1Ids = QuestRepository.questsForStage(SkillStage.STAGE_1_HOURS).map { it.id }.toSet()
        val repoAllDone = FakeProgressRepository(
            ProgressSchemaV2().updateActiveProfile {
                it.copy(totalStars = 6, completedQuestIds = allStage1Ids)
            }
        )
        val sound = FakeSoundPort()
        val vm = ClockViewModel(repoAllDone, sound, FakeTimeProvider())

        // Turn X-Ray off to also test silent No-Peek Star award across 3 clean solves!
        vm.toggleMagicPeek()
        assertFalse(vm.uiState.value.magicPeekEnabled)

        // Solve 1st procedural quest -> warm celebration, +0 stars (1 of 2 procedural solves)
        vm.setMode(AppMode.STORY_QUEST)
        val q1 = vm.uiState.value.currentQuest!!
        assertEquals(com.ticktocksky.app.model.QuestSource.PROCEDURAL, q1.source)
        solveActiveQuest(vm)
        assertEquals(6, vm.uiState.value.totalStars)
        assertTrue(vm.uiState.value.feedback?.isCorrect == true)

        // Solve 2nd procedural quest -> awards +1 star!
        vm.startNextQuestForStage(SkillStage.STAGE_1_HOURS)
        solveActiveQuest(vm)
        assertEquals(7, vm.uiState.value.totalStars)

        // Solve 3rd procedural quest with X-Ray off -> silently awards Stage 1 No-Peek Star!
        vm.startNextQuestForStage(SkillStage.STAGE_1_HOURS)
        solveActiveQuest(vm)
        assertTrue(vm.uiState.value.activeStageHasNoPeekStar)
    }

    private fun solveActiveQuest(vm: ClockViewModel) {
        val q = vm.uiState.value.currentQuest!!
        if (q.type == QuestType.READ_CLOCK) {
            val targetH = ClockMath.hour12(q.targetTotalMinutes)
            val currentH = vm.uiState.value.readGuessHour12
            val diffH = ((targetH - currentH) % 12 + 12) % 12
            repeat(diffH) { vm.adjustReadGuessHour(1) }
        } else {
            val deltaMin = ClockMath.shortestMinuteDelta(q.startTotalMinutes, q.targetTotalMinutes)
            vm.onClockDragStart()
            vm.onClockDragDelta(deltaMin / 2f, draggingHourHand = true)
            vm.onClockDragEnd()
        }
        vm.checkQuestAnswer()
    }

    @Test
    fun completingStage1_defersPromotionUntilNextAdventureSoMinuteHandDoesNotPopDuringCelebration() = runTest {
        val stage1Quests = QuestRepository.questsForStage(SkillStage.STAGE_1_HOURS)
        val allExceptLast = stage1Quests.dropLast(1).map { it.id }.toSet()
        val repo = FakeProgressRepository(
            ProgressSchemaV2().updateActiveProfile {
                it.copy(
                    activeStageNumber = 1,
                    totalStars = 5,
                    completedQuestIds = allExceptLast,
                    firstTrySolvedByStage = mapOf(1 to 2) // 3rd clean solve triggers promotion!
                )
            }
        )
        val sound = FakeSoundPort()
        val vm = ClockViewModel(repo, sound, FakeTimeProvider())

        vm.setMode(AppMode.STORY_QUEST)
        val lastQuest = vm.uiState.value.currentQuest!!
        assertEquals(stage1Quests.last().id, lastQuest.id)

        val deltaDeg = (lastQuest.targetTotalMinutes - lastQuest.startTotalMinutes) / 2f
        vm.onClockDragStart()
        vm.onClockDragDelta(deltaDeg, draggingHourHand = true)
        vm.onClockDragEnd()
        vm.checkQuestAnswer()

        // During celebration, activeStage MUST remain Stage 1 (minute hand stays omitted!)
        assertEquals(SkillStage.STAGE_1_HOURS, vm.uiState.value.activeStage)
        assertEquals(SkillStage.STAGE_2_HALF_HOURS, vm.uiState.value.pendingStagePromotion)
        assertTrue(vm.uiState.value.unlockQueue.any { it.target == UnlockToastTarget.STAGE })

        // Tapping "Next Adventure!" promotes to Stage 2 cleanly
        vm.startNextQuestForStage(vm.uiState.value.activeStage)
        assertEquals(SkillStage.STAGE_2_HALF_HOURS, vm.uiState.value.activeStage)
        assertNull(vm.uiState.value.pendingStagePromotion)
    }

    @Test
    fun hittingThreeStars_queuesBothStarlightThemeAndCelestaChimeWithoutDroppingEither() {
        val vm = ClockViewModel(FakeProgressRepository(), FakeSoundPort(), FakeTimeProvider())
        val unlocks = vm.detectAllNewUnlocks(oldStars = 2, newStars = 3)
        assertEquals(2, unlocks.size)
        assertTrue(unlocks.any { it.message.contains("Starlight Night") })
        assertTrue(unlocks.any { it.message.contains("Twinkle Bell") })
    }

    @Test
    fun stage5ReadStepper_reaches48MinutesInJustThreeTapsUsingDelta5AndDelta1() {
        val repo = FakeProgressRepository(
            ProgressSchemaV2().updateActiveProfile { it.copy(activeStageNumber = 5) }
        )
        val vm = ClockViewModel(repo, FakeSoundPort(), FakeTimeProvider())
        // Start from :00 using adjustReadGuessMinuteByDelta
        vm.adjustReadGuessMinuteByDelta(-5) // 55
        vm.adjustReadGuessMinuteByDelta(-5) // 50
        vm.adjustReadGuessMinuteByDelta(-1) // 49
        vm.adjustReadGuessMinuteByDelta(-1) // 48
        assertEquals(48, vm.uiState.value.readGuessMinute)
    }

    @Test
    fun onAppBackgrounded_stopsTtsAndResetPreservesParentMutePrefs() = runTest {
        val repo = FakeProgressRepository()
        val sound = FakeSoundPort()
        val vm = ClockViewModel(repo, sound, FakeTimeProvider())

        vm.setVoiceEnabled(false)
        vm.setSoundEffectsEnabled(false)
        vm.onAppBackgrounded()
        assertTrue(sound.stopSpeakingCalls >= 1)

        vm.resetProgress()
        assertFalse(vm.uiState.value.voiceEnabled)
        assertFalse(vm.uiState.value.soundEffectsEnabled)

        // Tapping locked hat gives gentle spoken/visual feedback instead of silent dead tap
        vm.setVoiceEnabled(true)
        vm.selectHat(PipHat.CROWN)
        assertNotNull(vm.uiState.value.lockedItemNotice)
        advanceTimeBy(3000L)
        assertNull(vm.uiState.value.lockedItemNotice)
    }

    @Test
    fun speakCurrentTime_usesNaturalNoonAndNightPhrasing() {
        val sound = FakeSoundPort()
        val vm = ClockViewModel(FakeProgressRepository(), sound, FakeTimeProvider())

        // Drag from 8:00 AM to 12:00 PM (+120 deg on hour hand)
        vm.onClockDragStart()
        vm.onClockDragDelta(120f, draggingHourHand = true)
        vm.onClockDragEnd()
        sound.spoken.clear()
        vm.speakCurrentTimeOrPrompt()

        assertEquals(1, sound.spoken.size)
        assertTrue(sound.spoken.first().contains("in the afternoon"))
    }

    @Test
    fun firstClockDrag_flipsHasDraggedOnceTrueSoDragCueUnmountsPermanently() {
        val vm = ClockViewModel(FakeProgressRepository(), FakeSoundPort(), FakeTimeProvider())
        assertFalse(vm.uiState.value.hasDraggedOnce)

        vm.onClockDragStart()
        assertTrue(vm.uiState.value.hasDraggedOnce)

        vm.onClockDragDelta(15f, draggingHourHand = true)
        vm.onClockDragEnd()
        assertTrue(vm.uiState.value.hasDraggedOnce)
    }

    @Test
    fun changingPipVoiceUpdatesPlaybackAndRestoresChoiceEvenWhenMuted() {
        val repo = FakeProgressRepository()
        val sound = FakeSoundPort()
        val vm = ClockViewModel(repo, sound, FakeTimeProvider())
        assertEquals(PipVoice.ESHAN, vm.uiState.value.pipVoice)
        vm.openParentCorner(true)
        vm.previewVoice()
        val stopsBeforeSwitch = sound.stopSpeakingCalls
        val spokenBeforeJade = sound.spoken.size
        vm.selectPipVoice(PipVoice.JADE)
        assertTrue(sound.stopSpeakingCalls > stopsBeforeSwitch)
        assertEquals(PipVoice.JADE, vm.uiState.value.pipVoice)
        assertEquals(PipVoice.JADE, sound.pipVoice)
        assertEquals(PipVoice.JADE, repo.load().settings.pipVoice)
        assertEquals(spokenBeforeJade + 1, sound.spoken.size)
        assertEquals("It's four fifteen. That's quarter past four.", sound.spoken.last())

        vm.setVoiceEnabled(false)
        val spokenBeforeSwitch = sound.spoken.size
        vm.selectPipVoice(PipVoice.DARIAN)
        vm.previewVoice()
        assertEquals(spokenBeforeSwitch, sound.spoken.size)
        val restoredSound = FakeSoundPort()
        val restored = ClockViewModel(repo, restoredSound, FakeTimeProvider())
        assertEquals(PipVoice.DARIAN, restored.uiState.value.pipVoice)
        assertEquals(PipVoice.DARIAN, restoredSound.pipVoice)
        assertFalse(restoredSound.voiceEnabled)
    }

    @Test
    fun previewRequiresAnOpenParentSheetAndAvailableEnabledVoice() {
        val sound = FakeSoundPort()
        val vm = ClockViewModel(FakeProgressRepository(), sound, FakeTimeProvider())
        vm.previewVoice()
        vm.openParentCorner(true)
        vm.setSoundEffectsEnabled(false)
        assertTrue(sound.spoken.isEmpty())
        vm.previewVoice()
        assertEquals("It's four fifteen. That's quarter past four.", sound.spoken.single())
        vm.setVoiceEnabled(false)
        vm.previewVoice()
        vm.setVoiceEnabled(true)
        sound.isTtsAvailable = false
        vm.previewVoice()
        assertEquals(1, sound.spoken.size)
        val stops = sound.stopSpeakingCalls
        vm.openParentCorner(false)
        assertTrue(sound.stopSpeakingCalls > stops)
    }

    @Test
    fun dragKeepsQuestPromptAndPipRepeatsItWithoutChangingTimeFormat() {
        val sound = FakeSoundPort()
        val vm = ClockViewModel(FakeProgressRepository(), sound, FakeTimeProvider())
        vm.setUse24HourFormat(true)
        vm.setMode(AppMode.STORY_QUEST)
        val prompt = sound.spoken.last()
        assertEquals("Set the clock to 7 hundred hours.", prompt)
        val stops = sound.stopSpeakingCalls
        vm.onClockDragStart()
        assertEquals(stops, sound.stopSpeakingCalls)
        vm.onClockDragEnd()
        vm.onPipTapped()
        assertEquals(prompt, sound.spoken.last())
        vm.setMode(AppMode.EXPLORE)
        assertTrue(sound.stopSpeakingCalls > stops)
    }

    @Test
    fun changedFormatReplayRestoresTheOriginalQuestWithoutAdvancing() {
        val sound = FakeSoundPort()
        val vm = ClockViewModel(FakeProgressRepository(), sound, FakeTimeProvider())
        vm.setUse24HourFormat(true)
        vm.setMode(AppMode.STORY_QUEST)
        val before = vm.uiState.value
        assertEquals("Set the clock to 7 hundred hours.", sound.spoken.last())

        vm.openParentCorner(true)
        vm.setUse24HourFormat(false)
        vm.openParentCorner(false)
        vm.onPipTapped()

        assertEquals("Good morning! Move the short arrow to 7 o'clock.", sound.spoken.last())
        assertEquals(before.currentQuest?.id, vm.uiState.value.currentQuest?.id)
        assertEquals(before.totalMinutes, vm.uiState.value.totalMinutes)
    }

    @Test
    fun afternoonSpeakerReplayUsesTheSameTargetInBothFormats() {
        val completed = QuestRepository.questsForStage(SkillStage.STAGE_1_HOURS)
            .takeWhile { it.id != "s1_story" }.map { it.id }.toSet()
        val repo = FakeProgressRepository(ProgressSchemaV2().updateActiveProfile {
            it.copy(completedQuestIds = completed)
        })
        val sound = FakeSoundPort()
        val vm = ClockViewModel(repo, sound, FakeTimeProvider())
        vm.setMode(AppMode.STORY_QUEST)
        val original = vm.uiState.value.currentQuest!!
        assertEquals(18 * 60f, original.targetTotalMinutes)
        vm.setUse24HourFormat(true)
        vm.speakCurrentTimeOrPrompt()
        assertEquals("Set the clock to 18 hundred hours.", sound.spoken.last())
        vm.setUse24HourFormat(false)
        vm.speakCurrentTimeOrPrompt()
        assertEquals("For dinner, move the short arrow to 6 o'clock.", sound.spoken.last())
        assertEquals(original, vm.uiState.value.currentQuest)
    }

    @Test
    fun independentMuteSurvivesProfileResetAndRestart() {
        val repo = FakeProgressRepository()
        val vm = ClockViewModel(repo, FakeSoundPort(), FakeTimeProvider())
        vm.setVoiceEnabled(false)
        vm.addProfile("Test")
        vm.resetProgress()
        val sound = FakeSoundPort()
        val restarted = ClockViewModel(repo, sound, FakeTimeProvider())
        assertFalse(sound.voiceEnabled)
        assertTrue(sound.soundEffectsEnabled)
        restarted.toggleMuteAll()
        assertFalse(sound.voiceEnabled || sound.soundEffectsEnabled)
        restarted.toggleMuteAll()
        assertTrue(sound.voiceEnabled && sound.soundEffectsEnabled)
    }
}

package com.ticktocksky.app

import com.ticktocksky.app.domain.ChildProfile
import com.ticktocksky.app.domain.ClockTimeProvider
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProgressRepository
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.domain.QuestEngine
import com.ticktocksky.app.domain.RoutineManager
import com.ticktocksky.app.domain.SoundPort
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestSource
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest
import com.ticktocksky.app.viewmodel.ClockViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Sprint3FeaturesTest {

    private val dispatcher = StandardTestDispatcher()

    private class MemoryRepo(var schema: ProgressSchemaV2 = ProgressSchemaV2()) : ProgressRepository {
        override fun load(): ProgressSchemaV2 = schema
        override fun save(schema: ProgressSchemaV2) { this.schema = schema }
        override fun resetActiveProfilePreservingSettings(): ProgressSchemaV2 {
            schema = schema.updateActiveProfile { it.copy(totalStars = 0, completedQuestIds = emptySet()) }
            return schema
        }
    }

    private class NoopSound : SoundPort {
        override var pipVoice = PipVoice.ESHAN
        override var voiceEnabled = true
        override var soundEffectsEnabled = true
        override var chimePack = ChimePack.MARIMBA
        override val isTtsAvailable = true
        override fun speak(text: String) {}
        override fun stopSpeaking() {}
        override fun playWoodenTick(accent: Boolean) {}
        override fun playNumberChime(hourNumber: Int) {}
        override fun playCelebration() {}
        override fun playGentleNudge() {}
        override fun playOwlHoot() {}
        override fun release() {}
    }

    private class FixedTime : ClockTimeProvider {
        override fun currentMinutesOfDay(): Float = 8f * 60f
        override fun currentEpochDay(): Long = 20510L
    }

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun elapsedTime_evaluatesNetClockwiseDisplacementAcrossNoonMidnightAndRejectsBackwardCheats() {
        val midnightWrapQuest = StoryQuest(
            id = "jump_midnight",
            stage = SkillStage.STAGE_3_QUARTERS,
            type = QuestType.ADJUST_CLOCK,
            startTotalMinutes = 23f * 60f + 45f, // 11:45 PM
            targetTotalMinutes = 15f,            // 12:15 AM
            title = "Midnight Jump",
            prompt = "Move forward +30 min!",
            spokenPrompt = "Move forward 30 min!",
            celebrationText = "Time-Jump nailed!",
            emoji = "⏩",
            source = QuestSource.PROCEDURAL,
            targetDeltaMinutes = 30
        )

        // Exact +30m clockwise passes across 11:45 PM -> 12:15 AM
        val pass = ClockMath.evaluateAdjustClockQuest(30f, midnightWrapQuest)
        assertTrue(pass.isCorrect)

        // Backward -11h30m (-690m) lands on 12:15 face visually, MUST be rejected!
        val cheat = ClockMath.evaluateAdjustClockQuest(-690f, midnightWrapQuest)
        assertFalse(cheat.isCorrect)
        assertTrue(cheat.headline.contains("forward", ignoreCase = true))

        // Stopped short (+15m) gives gentle nudge
        val shortMove = ClockMath.evaluateAdjustClockQuest(15f, midnightWrapQuest)
        assertFalse(shortMove.isCorrect)
        assertTrue(shortMove.headline.contains("15 more min"))

        // Overshot (+45m) gives slide-back coaching
        val overMove = ClockMath.evaluateAdjustClockQuest(45f, midnightWrapQuest)
        assertFalse(overMove.isCorrect)
        assertTrue(overMove.headline.contains("Slide back 15 min"))
    }

    @Test
    fun elapsedTimeGenerator_neverRunsInStage1AndAlwaysProducesValidStage2To5Jumps() {
        for (seed in 1L..200L) {
            val s1 = QuestEngine.generateProceduralQuest(SkillStage.STAGE_1_HOURS, seed = seed)
            assertFalse("Stage 1 must NEVER receive ADJUST_CLOCK", s1.type == QuestType.ADJUST_CLOCK)
        }
        for (stage in listOf(
            SkillStage.STAGE_2_HALF_HOURS,
            SkillStage.STAGE_3_QUARTERS,
            SkillStage.STAGE_4_FIVE_MINUTES,
            SkillStage.STAGE_5_EXACT_MINUTES
        )) {
            val jump = QuestEngine.generateElapsedTimeQuest(stage, seed = 42L)
            assertEquals(QuestType.ADJUST_CLOCK, jump.type)
            assertTrue(jump.targetDeltaMinutes in listOf(15, 30, 45, 60))
            val expectedEnd = ClockMath.normalizeMinutes(jump.startTotalMinutes + jump.targetDeltaMinutes)
            assertEquals(expectedEnd, jump.targetTotalMinutes, 0.001f)
        }
    }

    @Test
    fun customRoutines_enforces24CharLimitBlankRejectionEmojiTtsStripStageSnappingAnd6Cap() = runTest {
        var profile = ChildProfile()

        // Blank rejected
        profile = RoutineManager.addRoutine(profile, "   ", "🚌", 8, 15)
        assertTrue(profile.customRoutines.isEmpty())

        // Long label truncated cleanly to 24 chars & emoji stripped in TTS
        profile = RoutineManager.addRoutine(profile, "🚌 Super Long School Bus Pickup Time", "🚌", 7, 35)
        assertEquals(1, profile.customRoutines.size)
        val r1 = profile.customRoutines.first()
        assertTrue(r1.label.length <= 24)

        val ttsText = RoutineManager.sanitizeForTts("🚌 School Bus 🌟")
        assertEquals("School Bus", ttsText)

        // Stage snapping: 7:35 -> 8:00 in Stage 1, 7:30 in Stage 2, 7:35 in Stage 4
        val qS1 = RoutineManager.toStageQuest(r1, SkillStage.STAGE_1_HOURS)
        assertEquals(8f * 60f, qS1.targetTotalMinutes, 0.001f)
        assertFalse(qS1.spokenPrompt.contains("🚌"))

        val qS2 = RoutineManager.toStageQuest(r1, SkillStage.STAGE_2_HALF_HOURS)
        assertEquals(7f * 60f + 30f, qS2.targetTotalMinutes, 0.001f)

        val qS4 = RoutineManager.toStageQuest(r1, SkillStage.STAGE_4_FIVE_MINUTES)
        assertEquals(7f * 60f + 35f, qS4.targetTotalMinutes, 0.001f)

        // Max 6 cap enforced
        for (i in 2..8) {
            profile = RoutineManager.addRoutine(profile, "Routine $i", "⭐", 8 + i, 0)
        }
        assertEquals(RoutineManager.MAX_ROUTINES, profile.customRoutines.size)

        // Explore matching routine chip
        val matched = RoutineManager.matchingRoutineForExplore(profile.customRoutines, 7f * 60f + 35f, SkillStage.STAGE_4_FIVE_MINUTES)
        assertNotNull(matched)
        assertEquals(r1.id, matched?.id)

        // ViewModel first-solve grants +1 star, replay grants 0 stars, delete cleans up
        val vm = ClockViewModel(MemoryRepo(), NoopSound(), FixedTime())
        vm.addCustomRoutine("Bedtime Story", "📖", 20, 0)
        assertEquals(1, vm.uiState.value.customRoutines.size)
        val routine = vm.uiState.value.customRoutines.first()
        vm.startRoutineQuest(routine)
        assertEquals(QuestSource.CUSTOM_ROUTINE, vm.uiState.value.currentQuest?.source)
        val q = vm.uiState.value.currentQuest!!
        val delta = ClockMath.shortestMinuteDelta(q.startTotalMinutes, q.targetTotalMinutes)
        vm.onClockDragStart()
        vm.onClockDragDelta(delta / 2f, draggingHourHand = true)
        vm.onClockDragEnd()
        vm.checkQuestAnswer()
        assertEquals(1, vm.uiState.value.totalStars)

        // Replay same custom routine -> 0 extra stars
        vm.startRoutineQuest(routine)
        val q2 = vm.uiState.value.currentQuest!!
        val delta2 = ClockMath.shortestMinuteDelta(q2.startTotalMinutes, q2.targetTotalMinutes)
        vm.onClockDragStart()
        vm.onClockDragDelta(delta2 / 2f, draggingHourHand = true)
        vm.onClockDragEnd()
        vm.checkQuestAnswer()
        assertEquals(1, vm.uiState.value.totalStars)

        // Delete routine cleans up
        vm.deleteCustomRoutine(routine.id)
        assertTrue(vm.uiState.value.customRoutines.isEmpty())
    }

    @Test
    fun accessibilityStep_advancesAndRewindsClockCleanly() {
        val vm = ClockViewModel(MemoryRepo(), NoopSound(), FixedTime())
        val initial = vm.uiState.value.totalMinutes // 8:00 (480)
        vm.stepClockForAccessibility(forward = true)
        assertEquals(initial + 60f, vm.uiState.value.totalMinutes, 0.001f)
        vm.stepClockForAccessibility(forward = false)
        assertEquals(initial, vm.uiState.value.totalMinutes, 0.001f)
    }
}

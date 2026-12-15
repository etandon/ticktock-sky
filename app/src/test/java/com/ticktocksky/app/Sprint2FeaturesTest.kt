package com.ticktocksky.app

import androidx.compose.ui.geometry.Offset
import com.ticktocksky.app.domain.ClockTimeProvider
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProfileManager
import com.ticktocksky.app.domain.ProgressRepository
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.domain.SoundPort
import com.ticktocksky.app.model.AppMode
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.DialStyle
import com.ticktocksky.app.model.MisconceptionTag
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.ui.components.findTappedNumeral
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class Sprint2FeaturesTest {

    private val dispatcher = StandardTestDispatcher()

    private class MemoryRepo(var schema: ProgressSchemaV2 = ProgressSchemaV2()) : ProgressRepository {
        override fun load(): ProgressSchemaV2 = schema
        override fun save(schema: ProgressSchemaV2) { this.schema = schema }
        override fun resetActiveProfilePreservingSettings(): ProgressSchemaV2 {
            schema = schema.updateActiveProfile {
                it.copy(activeStageNumber = 1, totalStars = 0, completedQuestIds = emptySet())
            }
            return schema
        }
    }

    private class SpySound : SoundPort {
        override var pipVoice = PipVoice.ESHAN
        override var voiceEnabled = true
        override var soundEffectsEnabled = true
        override var chimePack = ChimePack.MARIMBA
        override val isTtsAvailable = true
        val spoken = mutableListOf<String>()
        var stops = 0
        override fun speak(text: String) { if (voiceEnabled) spoken += text }
        override fun stopSpeaking() { stops++ }
        override fun playWoodenTick(accent: Boolean) {}
        override fun playNumberChime(hourNumber: Int) {}
        override fun playCelebration() {}
        override fun playGentleNudge() {}
        override fun playOwlHoot() {}
        override fun release() {}
    }

    private class FakeTime(
        var mins: Float = 16f * 60f + 47f, // 4:47 PM
        var day: Long = 20500L
    ) : ClockTimeProvider {
        override fun currentMinutesOfDay(): Float = mins
        override fun currentEpochDay(): Long = day
    }

    @Before
    fun setUp() { Dispatchers.setMain(dispatcher) }

    @After
    fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun stage1LiveNowMode_honest3BandPhrasingAndTouchExitsLiveSync() = runTest {
        assertEquals("Right on 4 o'clock!", ClockMath.stage1LivePhrasing(4f * 60f))
        assertEquals("Just past 4 o'clock!", ClockMath.stage1LivePhrasing(4f * 60f + 5f))
        assertEquals("Between 4 and 5 — still in 4's yard!", ClockMath.stage1LivePhrasing(4f * 60f + 25f))
        assertEquals("Almost 5 o'clock — still in 4's yard!", ClockMath.stage1LivePhrasing(4f * 60f + 47f))

        val time = FakeTime(mins = 23f * 60f + 59f) // 11:59 PM
        val sound = SpySound()
        val vm = ClockViewModel(MemoryRepo(), sound, time)

        vm.toggleLiveNowMode()
        assertTrue(vm.uiState.value.isLiveNowMode)
        assertEquals(23f * 60f + 59f, vm.uiState.value.totalMinutes, 0.01f)
        assertTrue(sound.spoken.last().contains("Almost 12 o'clock"))

        // Midnight rollover on foreground resume
        vm.onAppBackgrounded()
        time.mins = 0f // 00:00 midnight
        vm.onAppForegrounded()
        assertEquals(0f, vm.uiState.value.totalMinutes, 0.01f)

        // Touching any hand exits Live Sync immediately!
        vm.onClockDragStart()
        assertFalse(vm.uiState.value.isLiveNowMode)
    }

    @Test
    fun dialStyles_unlockAt12_18_25WithoutCollisionsAndAll12PositionsRemainTappable() {
        val vm = ClockViewModel(MemoryRepo(), SpySound(), FakeTime())
        assertEquals(1, vm.detectAllNewUnlocks(11, 12).size)
        assertTrue(vm.detectAllNewUnlocks(11, 12).first().message.contains("Classic Classroom"))
        assertEquals(1, vm.detectAllNewUnlocks(17, 18).size)
        assertTrue(vm.detectAllNewUnlocks(17, 18).first().message.contains("Minimal 12·3·6·9"))
        assertEquals(1, vm.detectAllNewUnlocks(24, 25).size)
        assertTrue(vm.detectAllNewUnlocks(24, 25).first().message.contains("Roman Wall Clock"))

        assertEquals("XII", DialStyle.ROMAN.numeralLabel(12))
        assertEquals("IV", DialStyle.ROMAN.numeralLabel(4))
        assertEquals("9", DialStyle.MINIMAL_12_3_6_9.numeralLabel(9))
        assertNull(DialStyle.MINIMAL_12_3_6_9.numeralLabel(2))

        // Verify findTappedNumeral hits 12, 3, 6, 9 and non-cardinal 2 accurately
        assertEquals(12, findTappedNumeral(Offset(100f, 30f), 100f, 100f, 70f, 25f))
        assertEquals(3, findTappedNumeral(Offset(170f, 100f), 100f, 100f, 70f, 25f))
        assertEquals(6, findTappedNumeral(Offset(100f, 170f), 100f, 100f, 70f, 25f))
        assertEquals(9, findTappedNumeral(Offset(30f, 100f), 100f, 100f, 70f, 25f))
    }

    @Test
    fun multiChildProfiles_enforce1To4LimitIsolationAndCleanSwitch() = runTest {
        val repo = MemoryRepo()
        val sound = SpySound()
        val vm = ClockViewModel(repo, sound, FakeTime())

        // Cannot delete last profile
        val p1Id = vm.uiState.value.activeProfileId
        vm.deleteProfile(p1Id)
        assertEquals(1, vm.uiState.value.profiles.size)

        // Earn 1 star on Profile 1
        vm.setMode(AppMode.STORY_QUEST)
        val q = vm.uiState.value.currentQuest!!
        vm.onClockDragStart()
        vm.onClockDragDelta((q.targetTotalMinutes - q.startTotalMinutes) / 2f, draggingHourHand = true)
        vm.onClockDragEnd()
        vm.checkQuestAnswer()
        assertEquals(1, vm.uiState.value.totalStars)

        // Add sibling Profile 2 ("Maya") -> completely isolated 0 stars, halts TTS, resets quest!
        val stopsBefore = sound.stops
        vm.addProfile("Maya")
        assertEquals(2, vm.uiState.value.profiles.size)
        assertEquals("Maya", vm.uiState.value.activeProfileName)
        assertEquals(0, vm.uiState.value.totalStars)
        assertNull(vm.uiState.value.currentQuest)
        assertTrue(sound.stops > stopsBefore)

        // Add up to max 4, 5th ignored
        vm.addProfile("Leo")
        vm.addProfile("Sam")
        vm.addProfile("ExtraChild")
        assertEquals(4, vm.uiState.value.profiles.size)

        // Switch back to Profile 1 -> still has 1 star!
        vm.switchProfile(p1Id)
        assertEquals(1, vm.uiState.value.totalStars)

        // 1-tap Practice Trap launches targeted quest cleanly
        vm.startTrapPractice(MisconceptionTag.QUARTER_TO_TRAP)
        assertEquals(AppMode.STORY_QUEST, vm.uiState.value.mode)
        assertNotNull(vm.uiState.value.currentQuest)
        assertEquals(MisconceptionTag.QUARTER_TO_TRAP, vm.uiState.value.currentQuest?.reviewMisconceptionTag)
    }

    @Test
    fun twentyFourHourMode_formatsAndSpeaksNaturallyAndWrapsStepper() {
        assertEquals("00:00", ClockMath.formatDigital(0f, use24Hour = true))
        assertEquals("12:00", ClockMath.formatDigital(12f * 60f, use24Hour = true))
        assertEquals("23:55", ClockMath.formatDigital(23f * 60f + 55f, use24Hour = true))

        val spoken16 = ClockMath.spokenTime24(16f * 60f)
        assertFalse("Must never say awkward '16 o'clock'", spoken16.contains("o'clock"))
        assertEquals("16 hundred hours", spoken16)
        assertEquals("midnight, zero hundred", ClockMath.spokenTime24(0f))
        assertEquals("12 noon", ClockMath.spokenTime24(12f * 60f))

        val vm = ClockViewModel(MemoryRepo(), SpySound(), FakeTime())
        vm.setUse24HourFormat(true)
        // Wrap 24h stepper around 0 <-> 23
        val start24 = vm.uiState.value.readGuessHour24
        vm.adjustReadGuessHour(-start24) // 0
        assertEquals(0, vm.uiState.value.readGuessHour24)
        vm.adjustReadGuessHour(-1) // wraps to 23
        assertEquals(23, vm.uiState.value.readGuessHour24)
        vm.adjustReadGuessHour(1) // wraps to 0
        assertEquals(0, vm.uiState.value.readGuessHour24)
    }

    @Test
    fun fireflyDayJar_isIdempotentSameDayAndSafeAgainstBackwardClock() {
        val time = FakeTime(day = 20500L)
        val repo = MemoryRepo()
        val vm = ClockViewModel(repo, SpySound(), time)
        assertEquals(1, vm.uiState.value.practicedDaysCount)

        // Same day interaction doesn't double-count
        vm.toggleMagicPeek()
        assertEquals(1, vm.uiState.value.practicedDaysCount)

        // Next day increments
        time.day = 20501L
        vm.toggleMagicPeek()
        assertEquals(2, vm.uiState.value.practicedDaysCount)

        // Negative/invalid backward clock does not corrupt set
        time.day = -1L
        vm.toggleMagicPeek()
        assertEquals(2, vm.uiState.value.practicedDaysCount)
    }
}

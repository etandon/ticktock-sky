package com.ticktocksky.app

import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.domain.ChildProfile
import com.ticktocksky.app.domain.PipSpeech
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.QuestEngine
import com.ticktocksky.app.domain.RoutineManager
import com.ticktocksky.app.domain.SpeechKind
import com.ticktocksky.app.domain.SpeechMailbox
import com.ticktocksky.app.domain.SpeechRequest
import com.ticktocksky.app.domain.SpeechStatus
import com.ticktocksky.app.domain.SpeechVoice
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test

class PipSpeechTest {
    private val basic = SpeechVoice("basic", Locale.US, 300, 200, requiresNetwork = false, installed = true)
    private val uk = basic.copy(name = "uk", locale = Locale.UK)
    private val network = basic.copy(name = "network", quality = 500, requiresNetwork = true)

    private fun select(vararg options: SpeechVoice) =
        PipSpeech.selectVoice(options.toList(), Locale.UK, { null }, { it })

    @Test fun recordingsUseTheExactUtf8RequestBeforeSpeechRendering() {
        // Known SHA-256 values computed independently of the Android lookup.
        val previewFile = "8579cdf8b7a864940e5263a8db10e64c68653cf98eade2c2b698d7ef24e08c32.mp3"
        assertEquals("pip/eshan/$previewFile", PipSpeech.clipPath(PipSpeech.PREVIEW))
        assertEquals("pip/jade/$previewFile", PipSpeech.clipPath(PipSpeech.PREVIEW, PipVoice.JADE))
        assertEquals("pip/akshara/$previewFile", PipSpeech.clipPath(PipSpeech.PREVIEW, PipVoice.AKSHARA))
        assertEquals("pip/darian/$previewFile", PipSpeech.clipPath(PipSpeech.PREVIEW, PipVoice.DARIAN))
        val prompt = "Let’s try — 4!"
        assertEquals(
            "pip/eshan/5d685ef851c8add4b5406a6f9d23a20699364c3db0764a2bcdcbdb6bf2575bf9.mp3",
            PipSpeech.clipPath(prompt)
        )
        assertNotEquals(PipSpeech.clipPath(prompt), PipSpeech.clipPath(PipSpeech.render(prompt)))
    }

    @Test fun previewAvailabilityIsSpecificToTheSelectedVoice() {
        val clips = setOf(
            PipSpeech.clipPath(PipSpeech.PREVIEW, PipVoice.JADE),
            PipSpeech.clipPath("7 o'clock.", PipVoice.DARIAN)
        )
        assertEquals(SpeechStatus.RECORDINGS_ONLY, PipSpeech.status(clips, false, PipVoice.JADE))
        assertEquals(SpeechStatus.RECORDINGS_NO_PREVIEW, PipSpeech.status(clips, false, PipVoice.DARIAN))
        assertEquals(SpeechStatus.UNAVAILABLE, PipSpeech.status(clips, false, PipVoice.ESHAN))
        assertEquals(SpeechStatus.READY, PipSpeech.status(clips, true, PipVoice.ESHAN))
    }

    @Test fun previewTracksAvailableSourcesDuringStartupAndWithPartialRecordings() {
        val preview = setOf(PipSpeech.clipPath(PipSpeech.PREVIEW))
        val partial = setOf(PipSpeech.clipPath("7 o'clock."))
        assertEquals(SpeechStatus.STARTING, PipSpeech.status(null, false))
        assertEquals(SpeechStatus.STARTING, PipSpeech.status(emptySet(), null))
        assertEquals(SpeechStatus.UNAVAILABLE, PipSpeech.status(emptySet(), false))
        assertEquals(SpeechStatus.READY, PipSpeech.status(emptySet(), true))
        assertEquals(SpeechStatus.RECORDINGS_NO_PREVIEW, PipSpeech.status(partial, false))
        assertFalse(PipSpeech.status(partial, false).canPreview)
        assertTrue(PipSpeech.status(partial, true).canPreview)
        assertTrue(PipSpeech.status(preview, null).canPreview)
        assertEquals(SpeechStatus.RECORDINGS_ONLY, PipSpeech.status(preview, false))
        assertTrue(PipSpeech.status(preview, false).canPreview)
    }

    @Test fun qualityThenRegionThenLatencyThenStableName() {
        val high = uk.copy(quality = 400)
        val slow = basic.copy(name = "a", latency = 400)
        val equal = basic.copy(name = "z")
        val other = uk.copy(name = "au", locale = Locale.forLanguageTag("en-AU"))
        assertEquals(high, select(basic, high, network))
        assertEquals(uk, select(other, uk))
        val options = listOf(slow, equal, basic, uk, other)
        repeat(25) { assertEquals(basic, select(*options.shuffled().toTypedArray())) }
    }

    @Test fun noUnverifiedLanguageOrNetworkFallback() {
        val unsafe = listOf(network, basic.copy(installed = false), basic.copy(locale = Locale.JAPAN))
        for (current in unsafe) {
            assertNull(PipSpeech.selectVoice(unsafe, Locale.JAPAN, { current }) { error("ineligible") })
        }
        assertNull(select(network))
        assertNull(select())
        assertNull(PipSpeech.selectVoice(emptyList(), Locale.US, { error("no engine") }, { it }))
        assertEquals(uk, PipSpeech.selectVoice(emptyList(), Locale.JAPAN, { uk }, { null }))
    }

    @Test fun failuresAndActiveVoiceMismatchesTryTheNextLocalVoice() {
        val voices = (1..5).map { basic.copy(name = it.toString()) }
        val attempts = mutableListOf<String>()
        val selected = PipSpeech.selectVoice(voices.reversed(), Locale.US, { null }) {
            attempts += it.name
            when (it.name) {
                "1" -> null
                "2" -> error("engine failure")
                "3" -> it.copy(requiresNetwork = true)
                "4" -> uk
                else -> it
            }
        }
        assertEquals(voices.map { it.name }, attempts)
        assertEquals(voices.last(), selected)
    }

    @Test fun tuningAndReplacementKeepRapidTapsBounded() {
        assertEquals(1f, PipSpeech.PITCH)
        assertEquals(0.94f, SpeechKind.PROMPT.rate)
        assertTrue(SpeechKind.HINT.rate < SpeechKind.PROMPT.rate)
        assertEquals(300L, SpeechKind.TAP.delayBeforeSpeech(false))
        assertEquals(0L, SpeechKind.HINT.delayBeforeSpeech(false))
        assertEquals(600L, SpeechKind.PRAISE.delayBeforeSpeech(true))
        val mailbox = SpeechMailbox()
        assertFalse(mailbox.replace(SpeechRequest("old quest", SpeechKind.PROMPT)))
        for (n in 1..10) assertTrue(mailbox.replace(SpeechRequest("$n", SpeechKind.TAP)))
        assertEquals(SpeechRequest("10", SpeechKind.TAP), mailbox.take())
        assertNull(mailbox.take())
        mailbox.replace(SpeechRequest("stale hint", SpeechKind.HINT))
        mailbox.clear()
        assertNull(mailbox.take())
    }

    @Test fun spellOutTimesAndKeepTeachingBeatsTogether() {
        fun time(hour: Int, minute: Int, full: Boolean = false) =
            PipSpeech.render(ClockMath.bilingualSpokenTime(hour * 60f + minute, use24Hour = full))
        assertEquals("four oh five", time(4, 5))
        assertEquals("four fifteen. That's quarter past four", time(4, 15))
        assertEquals("four thirty. That's half past four", time(4, 30))
        assertEquals("eleven forty-five. That's quarter to twelve", time(11, 45))
        assertEquals("twelve forty-five. That's quarter to one", time(12, 45))
        assertEquals("four fifty", time(4, 50))
        assertEquals("midnight", time(0, 0, true))
        assertEquals("noon", time(12, 0, true))
        assertEquals("sixteen hundred hours", time(16, 0, true))
        assertEquals("sixteen oh five", time(16, 5, true))
    }

    @Test fun readQuestionNeverGivesAwayTime() {
        for (stage in SkillStage.entries) {
            val quest = QuestEngine.generateProceduralQuest(stage, 5, preferReadClock = true)
            assertFalse(quest.spokenPrompt.any { it.isDigit() })
            assertTrue(quest.spokenPrompt.endsWith("?"))
        }
    }

    @Test fun routineSuccessNeverReadsTheUnsanitizedCelebration() {
        val routine = RoutineManager.addRoutine(ChildProfile(), "🚌 Bus", "🚌", 7, 5).customRoutines.single()
        val quest = RoutineManager.toStageQuest(routine, SkillStage.STAGE_4_FIVE_MINUTES)
        assertEquals("Bus! Set the clock to seven oh five.", PipSpeech.render(quest.spokenPrompt))
        val success = ClockMath.evaluateSetClockQuest(quest.targetTotalMinutes, quest)
        assertTrue(success.headline.contains("🚌"))
        assertEquals("You set seven oh five!", PipSpeech.render(success.spokenHint))
    }

    @Test fun liveStageOneUsesHonestApproximationAndWraps() {
        fun live(minutes: Int) = PipSpeech.render(ClockMath.stage1LivePhrasing(minutes.toFloat(), forSpeech = true))
        assertEquals("It's four o'clock.", live(240))
        assertEquals("Just past four o'clock.", live(245))
        assertEquals("Between four and five.", live(284))
        assertEquals("Almost five o'clock.", live(287))
        assertEquals("Almost one o'clock.", live(12 * 60 + 59))
    }

    @Test fun curatedQuestionsConcealAnswersAndSetPromptsAvoidDigitalPunctuation() {
        for (quest in QuestRepository.allQuests) {
            val prompt = quest.spokenPrompt
            if (quest.type == QuestType.READ_CLOCK) {
                assertFalse(prompt.any { it.isDigit() })
                assertTrue(prompt.endsWith("?"))
            }
            assertFalse(prompt.contains(':'))
            assertTrue(prompt.count { it == '!' } <= 1)
            assertTrue(PipSpeech.render(prompt).split(' ').size <= 12)
        }
    }
}

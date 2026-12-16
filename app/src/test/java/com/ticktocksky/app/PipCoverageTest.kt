package com.ticktocksky.app

import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.domain.PipSpeech
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.QuestEngine
import com.ticktocksky.app.domain.SpeechPlan
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exhaustive offline voice-coverage and anti-splicing regression guardrails.
 */
class PipCoverageTest {

    private fun fullInventoryClips(voice: PipVoice = PipVoice.ESHAN): Set<String> =
        PipInventoryTest.collectInventoryLines().mapTo(HashSet()) { PipSpeech.clipPath(it, voice) }

    private fun assertAllResolveToPip(label: String, phrases: Collection<String>, clips: Set<String>) {
        val misses = phrases.filter { PipSpeech.resolvePlan(it, clips) !is SpeechPlan.ClipSequence }
        assertTrue(
            "$label had ${misses.size}/${phrases.size} TTS fallbacks. First 5: ${misses.take(5)}",
            misses.isEmpty()
        )
    }

    @Test
    fun fullInventoryCoversAll1440MinutesIn12HourAnd24HourExplore() {
        val clips = fullInventoryClips()
        val explore12h = (0 until 1440).map { m ->
            val spoken = ClockMath.bilingualSpokenTime(m.toFloat(), hourOnlyMode = false, use24Hour = false)
            val period = " ${ClockMath.timeOfDayPeriod(m.toFloat()).spokenPhrase}"
            "It's $spoken$period."
        }
        val explore24h = (0 until 1440).map { m ->
            val spoken = ClockMath.bilingualSpokenTime(m.toFloat(), hourOnlyMode = false, use24Hour = true)
            "It's $spoken."
        }
        assertAllResolveToPip("Explore 12h (all 1,440 minutes)", explore12h, clips)
        assertAllResolveToPip("Explore 24h (all 1,440 minutes)", explore24h, clips)
    }

    @Test
    fun fullInventoryCoversStage1LiveModeAndAllNumberTaps() {
        val clips = fullInventoryClips()
        val liveStage1 = (0 until 1440).mapTo(linkedSetOf()) { m ->
            ClockMath.stage1LivePhrasing(m.toFloat(), forSpeech = true)
        }
        assertEquals(48, liveStage1.size)
        assertAllResolveToPip("Stage 1 Live Mode", liveStage1, clips)

        val taps = buildList {
            for (h in 1..12) {
                add("$h o'clock.")
                add("$h.")
                add(if (h == 12) "12 o'clock." else "${h * 5} minutes.")
            }
        }
        assertAllResolveToPip("Stage 1-5 Number Taps", taps, clips)
    }

    @Test
    fun fullInventoryCoversCuratedProceduralElapsedPraiseHintsAndLockedToybox() {
        val clips = fullInventoryClips()

        // Curated quests (12h & 24h) + praises
        val curatedLines = mutableListOf<String>()
        for (quest in QuestRepository.allQuests) {
            curatedLines += quest.spokenPrompt
            if (quest.type != QuestType.READ_CLOCK) {
                curatedLines += "Set the clock to ${ClockMath.spokenTime24(quest.targetTotalMinutes)}."
            }
            for (use24 in listOf(false, true)) {
                val target = quest.targetTotalMinutes
                val success = when (quest.type) {
                    QuestType.SET_CLOCK -> ClockMath.evaluateSetClockQuest(target, quest, use24)
                    QuestType.READ_CLOCK -> ClockMath.evaluateReadClockQuest(
                        ClockMath.hour12(target), ClockMath.minute(target), quest, use24,
                        if (use24) ClockMath.hour24(target) else null
                    )
                    QuestType.ADJUST_CLOCK -> ClockMath.evaluateAdjustClockQuest(
                        quest.targetDeltaMinutes.toFloat(), quest, use24
                    )
                }
                assertTrue(success.isCorrect)
                curatedLines += success.spokenHint
            }
        }
        assertAllResolveToPip("Curated quests & praises (12h + 24h)", curatedLines, clips)

        // Procedural & Elapsed-Time quests across all 5 stages (12h & 24h)
        val proceduralLines = mutableListOf<String>()
        for (stage in SkillStage.entries) {
            for (use24 in listOf(false, true)) {
                for (seed in 1L..25L) {
                    val q = QuestEngine.generateProceduralQuest(stage, seed, use24Hour = use24)
                    proceduralLines += q.spokenPrompt
                    val target = q.targetTotalMinutes
                    val success = when (q.type) {
                        QuestType.SET_CLOCK -> ClockMath.evaluateSetClockQuest(target, q, use24)
                        QuestType.READ_CLOCK -> ClockMath.evaluateReadClockQuest(
                            ClockMath.hour12(target), ClockMath.minute(target), q, use24,
                            if (use24) ClockMath.hour24(target) else null
                        )
                        QuestType.ADJUST_CLOCK -> ClockMath.evaluateAdjustClockQuest(
                            q.targetDeltaMinutes.toFloat(), q, use24
                        )
                    }
                    proceduralLines += success.spokenHint
                }
                if (stage != SkillStage.STAGE_1_HOURS) {
                    for (seed in 1L..15L) {
                        val eq = QuestEngine.generateElapsedTimeQuest(stage, seed, use24Hour = use24)
                        proceduralLines += eq.spokenPrompt
                        val success = ClockMath.evaluateAdjustClockQuest(
                            eq.targetDeltaMinutes.toFloat(), eq, use24
                        )
                        proceduralLines += success.spokenHint
                    }
                }
            }
        }
        assertAllResolveToPip("Procedural & Elapsed quests + praises", proceduralLines, clips)

        // Exhaustive wrong-answer coaching hints
        val hints = linkedSetOf<String>()
        for (h in 1..12) {
            val nh = if (h == 12) 1 else h + 1
            hints += "Slide the short arrow to $h."
            hints += "It's quarter to $nh. Keep the short arrow in $h's yard."
            hints += "Slide the short arrow back into $h's yard."
            hints += "The short arrow shows the hour. Move it to $h."
            hints += "Point the star hand up to 12."
            hints += "For quarter past $h, move the star hand to 3."
            hints += "For half past $h, move the star hand to 6."
            hints += "For quarter to $nh, move the star hand to 9."
            hints += "Guide the short arrow into $h's yard."
            hints += "Start with the short arrow in $h's yard."
            hints += "It's quarter to $nh. The short arrow is in $h's yard."
            hints += "Has the short arrow passed $nh yet?"
            hints += "Count by fives up to the star hand."
            hints += "Read the short arrow first. What hour does it show?"
            hints += "Look at the short arrow. It points to $h."
            hints += "The star hand points to 3. That's quarter past $h."
            hints += "The star hand points to 6. That's half past $h."
            hints += "The star hand points to 9. That's quarter to $nh."
            hints += "The star hand points to 12. That's $h o'clock."
            hints += "Count by fives, then add the tiny ticks."
            hints += "Look at the short arrow. It's in $h's yard."
        }
        for (m in 1..59) {
            if (m !in setOf(15, 30, 45)) {
                if (m % 5 == 0) hints += "Count by fives to $m minutes."
                hints += "Count by fives, then tiny ticks to $m."
            }
            val unit = if (m == 1) "minute" else "minutes"
            hints += "Move forward $m more $unit."
        }
        hints += "Follow the glow clockwise with the star hand."
        hints += "Slide back to the end of the glowing slice."
        assertAllResolveToPip("All wrong-answer coaching hints", hints, clips)

        // Locked Toybox line
        assertAllResolveToPip("Locked Toybox speech", listOf(PipSpeech.LOCKED_TOYBOX_SPEECH), clips)
    }

    @Test
    fun antiSplicingFallsBackCleanlyIfAnySingleAtomIsMissing() {
        val full = fullInventoryClips()
        val halfPastPhrase = "It's 8 30, also called half past 8 in the morning."
        val plan = PipSpeech.resolvePlan(halfPastPhrase, full)
        assertTrue(plan is SpeechPlan.ClipSequence)
        val requiredPaths = (plan as SpeechPlan.ClipSequence).paths
        assertTrue(requiredPaths.size > 1)

        // Removing any single atom must force TtsFallback (never a partial ClipSequence).
        for (missingPath in requiredPaths) {
            val incomplete = full - missingPath
            val degraded = PipSpeech.resolvePlan(halfPastPhrase, incomplete)
            assertEquals(SpeechPlan.TtsFallback(halfPastPhrase), degraded)
        }
    }

    @Test
    fun renderNormalizesMiddleDotInMinimalDialStyleName() {
        val rendered = PipSpeech.render("Minimal 12·3·6·9")
        assertFalse("Rendered text must not contain middle dot: $rendered", rendered.contains('·'))
        assertEquals("Minimal twelve, three, six, nine", rendered)
    }

    @Test
    fun bundledPipAssetsMaintainCrossVoiceParity() {
        val pipRoot = File("src/main/assets/pip")
        assertTrue("Expected assets/pip directory at ${pipRoot.absolutePath}", pipRoot.isDirectory)
        val byVoice = PipVoice.entries.associateWith { voice ->
            File(pipRoot, voice.folder).listFiles { f -> f.extension == "mp3" }
                ?.map { it.name }
                ?.toSet()
                .orEmpty()
        }
        val baseline = byVoice.getValue(PipVoice.ESHAN)
        assertTrue("Expected non-empty bundled clips for eshan", baseline.isNotEmpty())
        for (voice in PipVoice.entries) {
            assertEquals(
                "Bundled MP3 filenames for ${voice.folder} must match eshan",
                baseline,
                byVoice.getValue(voice)
            )
        }
    }
}

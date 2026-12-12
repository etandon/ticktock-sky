package com.ticktocksky.app

import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.MisconceptionTag
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest
import com.ticktocksky.app.model.TimeOfDayPeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockMathAndCoachingTest {

    @Test
    fun gearedMath_at455_matchesExactMontessoriInvariant() {
        val totalMinutes = 4f * 60f + 55f
        assertEquals(147.5f, ClockMath.hourAngleDegrees(totalMinutes), 0.001f)
        assertEquals(330.0f, ClockMath.minuteAngleDegrees(totalMinutes), 0.001f)
        assertEquals(4, ClockMath.continuousHourZone(totalMinutes))
        assertEquals(4, ClockMath.hour12(totalMinutes))
        assertEquals(55, ClockMath.minute(totalMinutes))
        assertEquals("4:55", ClockMath.formatDigital(totalMinutes))
    }

    @Test
    fun continuousHourZone_andDigitalReadout_strictlyAgreeAt459Point6() {
        val almostFive = 4f * 60f + 59.6f
        assertEquals(4, ClockMath.continuousHourZone(almostFive))
        assertEquals(4, ClockMath.hour12(almostFive))
        assertEquals(59, ClockMath.minute(almostFive))
        assertEquals("4:59", ClockMath.formatDigital(almostFive))

        assertEquals(5, ClockMath.continuousHourZone(5f * 60f))
        assertEquals(5, ClockMath.hour12(5f * 60f))
        assertEquals("5:00", ClockMath.formatDigital(5f * 60f))
    }

    @Test
    fun gearedCoupling_minuteAndHourHandDeltas_stayCoupled() {
        val start = 3f * 60f
        val afterMinuteTurn = ClockMath.applyMinuteHandDelta(start, 360f)
        assertEquals(4f * 60f, afterMinuteTurn, 0.001f)
        assertEquals(120f, ClockMath.hourAngleDegrees(afterMinuteTurn), 0.001f)

        val afterHour30Deg = ClockMath.applyHourHandDelta(start, 30f)
        assertEquals(4f * 60f, afterHour30Deg, 0.001f)
    }

    @Test
    fun shortestAngularAndMinuteDeltas_wrapCleanly() {
        assertEquals(20f, ClockMath.shortestAngularDelta(350f, 10f), 0.001f)
        assertEquals(-20f, ClockMath.shortestAngularDelta(10f, 350f), 0.001f)
        assertEquals(10f, ClockMath.shortestMinuteDelta(23f * 60f + 55f, 5f), 0.001f)
        assertEquals(-10f, ClockMath.shortestMinuteDelta(5f, 23f * 60f + 55f), 0.001f)
    }

    @Test
    fun midnightWrapAround_isSmoothInBothDirections() {
        val beforeMidnight = 23f * 60f + 55f
        val crossedForward = ClockMath.applyMinuteHandDelta(beforeMidnight, 60f)
        assertEquals(5f, crossedForward, 0.001f)
        assertEquals(12, ClockMath.hour12(crossedForward))
        assertTrue(ClockMath.isAm(crossedForward))

        val crossedBackward = ClockMath.applyMinuteHandDelta(crossedForward, -60f)
        assertEquals(beforeMidnight, crossedBackward, 0.001f)
        assertEquals(11, ClockMath.hour12(crossedBackward))
        assertFalse(ClockMath.isAm(crossedBackward))
    }

    @Test
    fun snapBucketIndex_firesRightOnMarksNotHalfwayBetween() {
        // Stage 1 (step=60): 2:59 and 2:31 are still in bucket 2; crossing 3:00 enters bucket 3!
        assertEquals(2, ClockMath.snapBucketIndex(2f * 60f + 31f, 60))
        assertEquals(2, ClockMath.snapBucketIndex(2f * 60f + 59f, 60))
        assertEquals(3, ClockMath.snapBucketIndex(3f * 60f, 60))
        assertTrue(ClockMath.crossedHourMark(2f * 60f + 59f, 3f * 60f + 1f))
        assertFalse(ClockMath.crossedHourMark(2f * 60f + 29f, 2f * 60f + 31f))

        // Stage 2 (step=30): crossing :30 changes bucket, crossing :15 does not
        assertEquals(ClockMath.snapBucketIndex(8f * 60f + 14f, 30), ClockMath.snapBucketIndex(8f * 60f + 16f, 30))
        assertNotEquals(ClockMath.snapBucketIndex(8f * 60f + 29f, 30), ClockMath.snapBucketIndex(8f * 60f + 30f, 30))
    }

    @Test
    fun timeOfDayPeriod_noonIsAfternoonAndPhrasesAreNatural() {
        assertEquals(TimeOfDayPeriod.MORNING, ClockMath.timeOfDayPeriod(11f * 60f + 59f))
        assertEquals(TimeOfDayPeriod.AFTERNOON, ClockMath.timeOfDayPeriod(12f * 60f))
        assertEquals("at night", TimeOfDayPeriod.NIGHT.spokenPhrase)
        assertEquals("at sunrise", TimeOfDayPeriod.DAWN.spokenPhrase)
        assertEquals("at sunset", TimeOfDayPeriod.EVENING.spokenPhrase)
    }

    @Test
    fun stage1_hourExplorers_omitsMinuteHandAndMinuteBadges() {
        val stage1 = SkillStage.STAGE_1_HOURS
        assertFalse(stage1.showMinuteHand)
        assertFalse(stage1.showMinuteBadges)
        assertEquals(60, stage1.snapMinutes)
        assertEquals(300f, ClockMath.snapMinutesForStage(295f, stage1), 0.001f)
        assertEquals("4 o'clock", ClockMath.spokenTime(4f * 60f + 45f, hourOnlyMode = true))
    }

    @Test
    fun spokenAndBilingualTime_formatsKidFriendlyPhrasing() {
        assertEquals("4 o'clock", ClockMath.spokenTime(4f * 60f))
        assertEquals("quarter past 8", ClockMath.spokenTime(8f * 60f + 15f))
        assertEquals("half past 3", ClockMath.spokenTime(15f * 60f + 30f))
        assertEquals("quarter to 11", ClockMath.spokenTime(10f * 60f + 45f))
        assertEquals("9 oh 5", ClockMath.spokenTime(9f * 60f + 5f))
        assertEquals("4 55", ClockMath.spokenTime(16f * 60f + 55f))

        assertEquals("4 45, also called quarter to 5", ClockMath.bilingualSpokenTime(16f * 60f + 45f))
        assertEquals("8 15, also called quarter past 8", ClockMath.bilingualSpokenTime(8f * 60f + 15f))
        assertEquals("3 30, also called half past 3", ClockMath.bilingualSpokenTime(15f * 60f + 30f))
        assertEquals("4:45 • Quarter to 5", ClockMath.bilingualChipLabel(16f * 60f + 45f))
    }

    @Test
    fun controlOfError_detectsQuarterToDestinationTrapAndNeverHardcodesOrange() {
        val quarterTo5 = QuestRepository.allQuests.first { it.id == "s3_read_pie" } // 4:45
        val readTrap = ClockMath.evaluateReadClockQuest(5, 45, quarterTo5)
        assertFalse(readTrap.isCorrect)
        assertEquals(4, readTrap.highlightHourZone)
        assertEquals(5, readTrap.highlightDestinationHour)
        assertEquals(MisconceptionTag.QUARTER_TO_TRAP, readTrap.misconceptionTag)

        val setQuarterTo11 = QuestRepository.allQuests.first { it.id == "s3_music" } // 10:45
        val setTrap = ClockMath.evaluateSetClockQuest(11f * 60f + 45f, setQuarterTo11)
        assertFalse(setTrap.isCorrect)
        assertEquals(10, setTrap.highlightHourZone)
        assertEquals(11, setTrap.highlightDestinationHour)
        assertEquals(MisconceptionTag.QUARTER_TO_TRAP, setTrap.misconceptionTag)

        // Swapped hands check must NOT mention hardcoded "orange" (palette-agnostic!)
        val swapped = ClockMath.evaluateSetClockQuest(3f * 60f + 40f, QuestRepository.allQuests.first { it.id == "s3_bus" }) // target 8:15
        assertFalse(swapped.isCorrect)
        assertEquals(MisconceptionTag.HAND_SWAP, swapped.misconceptionTag)
        assertFalse(swapped.spokenHint.contains("orange", ignoreCase = true))
    }

    @Test
    fun controlOfError_detectsClassic455Vs555Overshoot() {
        val quest = StoryQuest(
            id = "test_455",
            stage = SkillStage.STAGE_4_FIVE_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 16f * 60f + 55f,
            startTotalMinutes = 16f * 60f,
            title = "Test",
            prompt = "Set 4:55",
            spokenPrompt = "Set 4:55",
            celebrationText = "Yay!",
            emoji = "☀️"
        )
        val overshoot = ClockMath.evaluateSetClockQuest(17f * 60f + 55f, quest)
        assertFalse(overshoot.isCorrect)
        assertEquals(4, overshoot.highlightHourZone)
        assertEquals(MisconceptionTag.HOUR_ZONE_OVERSHOOT, overshoot.misconceptionTag)
        assertTrue(overshoot.spokenHint.contains("4's yard"))
    }

    @Test
    fun controlOfError_readClockDetectsLiteralMinutesHandSwapAndStageAppropriateHints() {
        // Stage 2 READ_CLOCK (6:30): guessing 6:00 must NOT say "count by fives"
        val stage2Read = QuestRepository.allQuests.first { it.id == "s2_read_bath" }
        val stage2Hint = ClockMath.evaluateReadClockQuest(6, 0, stage2Read)
        assertFalse(stage2Hint.isCorrect)
        assertFalse(stage2Hint.spokenHint.contains("count by fives", ignoreCase = true))
        assertTrue(stage2Hint.spokenHint.contains("half past", ignoreCase = true))

        // Literal numeral matching: reading 4:15 as 4:03
        val literalQuest = StoryQuest(
            id = "test_read_415",
            stage = SkillStage.STAGE_5_EXACT_MINUTES,
            type = QuestType.READ_CLOCK,
            targetTotalMinutes = 4f * 60f + 15f,
            startTotalMinutes = 4f * 60f + 15f,
            title = "Test",
            prompt = "Read",
            spokenPrompt = "Read",
            celebrationText = "Nice!",
            emoji = "✨"
        )
        val literalErr = ClockMath.evaluateReadClockQuest(4, 3, literalQuest)
        assertFalse(literalErr.isCorrect)
        assertEquals(MisconceptionTag.LITERAL_MINUTE_NUMERAL, literalErr.misconceptionTag)

        // Swapped hands in READ_CLOCK: reading 4:15 as 3:20
        val swapErr = ClockMath.evaluateReadClockQuest(3, 20, literalQuest)
        assertFalse(swapErr.isCorrect)
        assertEquals(MisconceptionTag.HAND_SWAP, swapErr.misconceptionTag)
    }

    @Test
    fun controlOfError_acceptsAnalog12HourEquivalence() {
        val afternoonQuest = QuestRepository.allQuests.first { it.id == "s2_train" } // 3:30 PM
        val result = ClockMath.evaluateSetClockQuest(3f * 60f + 30f, afternoonQuest)
        assertTrue(result.isCorrect)
    }

    @Test
    fun questRepository_allFiveStagesMeetStrictInvariants() {
        val allIds = QuestRepository.allQuests.map { it.id }
        assertEquals("All quest IDs must be unique", allIds.size, allIds.toSet().size)

        for (stage in SkillStage.entries) {
            val quests = QuestRepository.questsForStage(stage)
            assertTrue("Stage ${stage.number} needs >= 5 curated quests", quests.size >= 5)
            assertTrue("Stage ${stage.number} needs SET_CLOCK quests", quests.any { it.type == QuestType.SET_CLOCK })
            assertTrue("Stage ${stage.number} needs READ_CLOCK quest", quests.any { it.type == QuestType.READ_CLOCK })
            for (q in quests) {
                val snapped = ClockMath.snapMinutesForStage(q.targetTotalMinutes, stage)
                assertEquals(
                    "Quest ${q.id} target time must align to stage snap increment",
                    snapped,
                    q.targetTotalMinutes,
                    0.001f
                )
                if (q.type == QuestType.SET_CLOCK) {
                    assertNotEquals("SET_CLOCK ${q.id} must have start != target", q.startTotalMinutes, q.targetTotalMinutes)
                } else {
                    assertEquals("READ_CLOCK ${q.id} must have start == target", q.startTotalMinutes, q.targetTotalMinutes, 0.001f)
                }
            }
        }
    }
}

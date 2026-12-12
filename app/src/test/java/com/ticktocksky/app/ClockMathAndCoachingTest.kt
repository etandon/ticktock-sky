package com.ticktocksky.app

import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockMathAndCoachingTest {

    @Test
    fun gearedMath_at455_matchesExactMontessoriInvariant() {
        val totalMinutes = 4f * 60f + 55f // 295f
        assertEquals(147.5f, ClockMath.hourAngleDegrees(totalMinutes), 0.001f)
        assertEquals(330.0f, ClockMath.minuteAngleDegrees(totalMinutes), 0.001f)
        assertEquals(4, ClockMath.continuousHourZone(totalMinutes))
        assertEquals(4, ClockMath.hour12(totalMinutes))
        assertEquals(55, ClockMath.minute(totalMinutes))
        assertEquals("4:55", ClockMath.formatDigital(totalMinutes))
    }

    @Test
    fun continuousHourZone_at459Point4_stillStrictlyOwnsZone4() {
        val almostFive = 4f * 60f + 59.4f
        assertEquals(4, ClockMath.continuousHourZone(almostFive))
        assertEquals(5, ClockMath.continuousHourZone(5f * 60f))
    }

    @Test
    fun gearedCoupling_fullMinuteRotation_advancesHourBy30Degrees() {
        val start = 3f * 60f // 3:00 (90 deg)
        val afterOneFullTurn = ClockMath.applyMinuteHandDelta(start, 360f)
        assertEquals(4f * 60f, afterOneFullTurn, 0.001f)
        assertEquals(120f, ClockMath.hourAngleDegrees(afterOneFullTurn), 0.001f)
    }

    @Test
    fun midnightWrapAround_isSmoothInBothDirections() {
        val beforeMidnight = 23f * 60f + 55f
        val crossedForward = ClockMath.applyMinuteHandDelta(beforeMidnight, 60f) // +10 min
        assertEquals(5f, crossedForward, 0.001f)
        assertEquals(12, ClockMath.hour12(crossedForward))
        assertTrue(ClockMath.isAm(crossedForward))

        val crossedBackward = ClockMath.applyMinuteHandDelta(crossedForward, -60f) // -10 min
        assertEquals(beforeMidnight, crossedBackward, 0.001f)
        assertEquals(11, ClockMath.hour12(crossedBackward))
        assertFalse(ClockMath.isAm(crossedBackward))
    }

    @Test
    fun stage1_hourExplorers_omitsMinuteHandAndMinuteBadges() {
        val stage1 = SkillStage.STAGE_1_HOURS
        assertFalse(stage1.showMinuteHand)
        assertFalse(stage1.showMinuteBadges)
        assertEquals(60, stage1.snapMinutes)
        assertEquals(300f, ClockMath.snapMinutesForStage(295f, stage1), 0.001f)
    }

    @Test
    fun spokenTime_formatsKidFriendlyPhrasing() {
        assertEquals("4 o'clock", ClockMath.spokenTime(4f * 60f))
        assertEquals("quarter past 8", ClockMath.spokenTime(8f * 60f + 15f))
        assertEquals("half past 3", ClockMath.spokenTime(15f * 60f + 30f))
        assertEquals("quarter to 11", ClockMath.spokenTime(10f * 60f + 45f))
        assertEquals("9 oh 5", ClockMath.spokenTime(9f * 60f + 5f))
        assertEquals("4 55", ClockMath.spokenTime(16f * 60f + 55f))
    }

    @Test
    fun controlOfError_detectsClassic455Vs555Overshoot() {
        val quest = StoryQuest(
            id = "test_455",
            stage = SkillStage.STAGE_4_FIVE_MINUTES,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 16f * 60f + 55f, // 4:55 PM
            startTotalMinutes = 16f * 60f,
            title = "Test",
            prompt = "Set 4:55",
            spokenPrompt = "Set 4:55",
            celebrationText = "Yay!",
            emoji = "☀️"
        )
        val overshoot = ClockMath.evaluateSetClockQuest(17f * 60f + 55f, quest) // child set 5:55
        assertFalse(overshoot.isCorrect)
        assertEquals(4, overshoot.highlightHourZone)
        assertTrue(overshoot.spokenHint.contains("4's yard"))
    }

    @Test
    fun controlOfError_acceptsAnalog12HourEquivalence() {
        val afternoonQuest = StoryQuest(
            id = "test_330",
            stage = SkillStage.STAGE_2_HALF_HOURS,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = 15f * 60f + 30f, // 3:30 PM
            startTotalMinutes = 14f * 60f,
            title = "Train",
            prompt = "Set 3:30",
            spokenPrompt = "Set 3:30",
            celebrationText = "Choo-choo!",
            emoji = "🚂"
        )
        // Setting 3:30 AM looks identical on a 12-hour analog clock face -> must celebrate!
        val result = ClockMath.evaluateSetClockQuest(3f * 60f + 30f, afternoonQuest)
        assertTrue(result.isCorrect)
    }

    @Test
    fun controlOfError_readClockDetects455Overshoot() {
        val read455 = QuestRepository.allQuests.first { it.id == "s4_read_sunset" }
        val wrong = ClockMath.evaluateReadClockQuest(5, 55, read455)
        assertFalse(wrong.isCorrect)
        assertEquals(4, wrong.highlightHourZone)

        val right = ClockMath.evaluateReadClockQuest(4, 55, read455)
        assertTrue(right.isCorrect)
    }

    @Test
    fun questRepository_allFiveStagesHaveValidAlignedQuests() {
        for (stage in SkillStage.entries) {
            val quests = QuestRepository.questsForStage(stage)
            assertTrue("Stage ${stage.number} needs >= 4 quests", quests.size >= 4)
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
            }
        }
    }
}

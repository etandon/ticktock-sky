package com.ticktocksky.app

import com.ticktocksky.app.domain.MistakeEntry
import com.ticktocksky.app.domain.QuestEngine
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.MisconceptionTag
import com.ticktocksky.app.model.QuestSource
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuestEngineTest {

    @Test
    fun proceduralQuestGenerator_2000SeedsAcrossAllStages_obeysAllInvariants() {
        for (stage in SkillStage.entries) {
            var prevTarget: Float? = null
            var setCount = 0
            var readCount = 0

            for (seed in 1L..400L) { // 400 x 5 stages = 2,000 seeds!
                val q = QuestEngine.generateProceduralQuest(
                    stage = stage,
                    seed = seed * 31L + stage.number,
                    previousTargetMinutes = prevTarget
                )

                assertEquals(QuestSource.PROCEDURAL, q.source)
                assertEquals(stage, q.stage)
                val snapped = ClockMath.snapMinutesForStage(q.targetTotalMinutes, stage)
                assertEquals("Target must align to stage snap", snapped, q.targetTotalMinutes, 0.001f)

                if (stage == SkillStage.STAGE_1_HOURS) {
                    assertEquals("Stage 1 must strictly have minute == 0", 0, ClockMath.minute(q.targetTotalMinutes))
                }

                when (q.type) {
                    QuestType.SET_CLOCK -> {
                        setCount++
                        assertNotEquals(
                            "SET_CLOCK must not start already solved on 12h face",
                            ClockMath.discreteTotalMinutes(q.startTotalMinutes) % 720,
                            ClockMath.discreteTotalMinutes(q.targetTotalMinutes) % 720
                        )
                    }
                    QuestType.READ_CLOCK -> {
                        readCount++
                        assertEquals(q.targetTotalMinutes, q.startTotalMinutes, 0.001f)
                    }
                    QuestType.ADJUST_CLOCK -> {
                        assertNotEquals("ADJUST_CLOCK must never appear in Stage 1", SkillStage.STAGE_1_HOURS, stage)
                        assertTrue("ADJUST_CLOCK must have positive targetDeltaMinutes", q.targetDeltaMinutes > 0)
                        assertEquals(
                            ClockMath.normalizeMinutes(q.startTotalMinutes + q.targetDeltaMinutes),
                            q.targetTotalMinutes,
                            0.001f
                        )
                    }
                }

                if (prevTarget != null) {
                    assertNotEquals(
                        "Must never repeat consecutive target times",
                        ClockMath.discreteTotalMinutes(prevTarget) % 720,
                        ClockMath.discreteTotalMinutes(q.targetTotalMinutes) % 720
                    )
                }
                prevTarget = q.targetTotalMinutes
            }

            assertTrue("Stage ${stage.number} must generate SET_CLOCK quests", setCount > 100)
            assertTrue("Stage ${stage.number} must generate READ_CLOCK quests", readCount > 40)
        }
    }

    @Test
    fun smartMistakeReview_enforcesCooldownCapAndAntiDoomLoop() {
        val sampleQuest = QuestEngine.generateProceduralQuest(SkillStage.STAGE_4_FIVE_MINUTES, seed = 42L)

        // 1. Record mistake -> cooldown = 2
        var queue = QuestEngine.recordMistake(emptyList(), sampleQuest, MisconceptionTag.HOUR_ZONE_OVERSHOOT)
        assertEquals(1, queue.size)
        assertEquals(2, queue.first().cooldownRemaining)

        // Not due yet during cooldown
        assertNull(QuestEngine.nextDueMistake(queue, SkillStage.STAGE_4_FIVE_MINUTES, questsSinceLastReview = 5))

        // Solve 2 other quests -> cooldown drops 2 -> 1 -> 0
        val other1 = QuestEngine.generateProceduralQuest(SkillStage.STAGE_4_FIVE_MINUTES, seed = 99L, previousTargetMinutes = sampleQuest.targetTotalMinutes)
        val other2 = QuestEngine.generateProceduralQuest(SkillStage.STAGE_4_FIVE_MINUTES, seed = 100L, previousTargetMinutes = sampleQuest.targetTotalMinutes)
        queue = QuestEngine.onQuestSolved(queue, other1)
        assertNull(QuestEngine.nextDueMistake(queue, SkillStage.STAGE_4_FIVE_MINUTES, questsSinceLastReview = 5))
        queue = QuestEngine.onQuestSolved(queue, other2)

        // Strict <= 1-in-3 cap blocks if questsSinceLastReview < 2
        assertNull(QuestEngine.nextDueMistake(queue, SkillStage.STAGE_4_FIVE_MINUTES, questsSinceLastReview = 1))
        val due = QuestEngine.nextDueMistake(queue, SkillStage.STAGE_4_FIVE_MINUTES, questsSinceLastReview = 2)
        assertNotNull(due)

        // Anti-doom-loop: failing review quest 3 times retires it cleanly
        val reviewQuest = QuestEngine.buildMistakeReviewQuest(due!!)
        queue = QuestEngine.recordMistake(queue, reviewQuest, MisconceptionTag.HOUR_ZONE_OVERSHOOT) // retry 1
        assertEquals(1, queue.size)
        queue = QuestEngine.recordMistake(queue, reviewQuest, MisconceptionTag.HOUR_ZONE_OVERSHOOT) // retry 2
        assertEquals(1, queue.size)
        queue = QuestEngine.recordMistake(queue, reviewQuest, MisconceptionTag.HOUR_ZONE_OVERSHOOT) // retry 3 -> retired!
        assertTrue("Item must retire after 3 failed review retries (anti-doom-loop)", queue.isEmpty())

        // Solving a review quest clears it on 1 solve
        val q2 = listOf(
            MistakeEntry(
                targetTotalMinutes = sampleQuest.targetTotalMinutes,
                stageNumber = sampleQuest.stage.number,
                questTypeName = sampleQuest.type.name,
                misconceptionTag = MisconceptionTag.HOUR_ZONE_OVERSHOOT.name,
                cooldownRemaining = 0
            )
        )
        assertTrue(QuestEngine.onQuestSolved(q2, reviewQuest).isEmpty())
    }

    @Test
    fun targetedTrapPractice_generatesValidStageAppropriateQuestForEveryTag() {
        for (tag in MisconceptionTag.entries) {
            val q = QuestEngine.buildTargetedTrapQuest(tag, SkillStage.STAGE_2_HALF_HOURS, seed = 77L)
            assertEquals(QuestSource.MISTAKE_REVIEW, q.source)
            assertEquals(tag, q.reviewMisconceptionTag)
            assertEquals(
                ClockMath.snapMinutesForStage(q.targetTotalMinutes, q.stage),
                q.targetTotalMinutes,
                0.001f
            )
        }
    }
}

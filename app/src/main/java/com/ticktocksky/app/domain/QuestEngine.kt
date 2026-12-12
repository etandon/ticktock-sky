package com.ticktocksky.app.domain

import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.MisconceptionTag
import com.ticktocksky.app.model.QuestSource
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest
import kotlin.random.Random

/**
 * Pure-Kotlin Infinite Procedural Quest Generator & Smart Mistake Review Scheduler (E1).
 *
 * Guarantees:
 * - Strict stage snap alignment (Stage 1 strictly minute == 0).
 * - SET_CLOCK always has startTotalMinutes != targetTotalMinutes (modulo 720).
 * - READ_CLOCK always has startTotalMinutes == targetTotalMinutes.
 * - Never repeats the immediately preceding target time.
 * - Smart Mistake Review enforces >= 2 quest cooldown, <= 1-in-3 quest cap,
 *   and anti-doom-loop clearance after 1 clean solve OR 3 retry misses.
 */
object QuestEngine {

    private data class StoryFlavor(
        val emoji: String,
        val title: String,
        val activity: String,
        val celebration: String
    )

    private val MORNING_FLAVORS = listOf(
        StoryFlavor("☀️", "Treehouse Sunrise", "sunrise stretch", "Sunny wings up!"),
        StoryFlavor("🥞", "Berry Pancakes", "pancake time", "Yummy pancakes!"),
        StoryFlavor("🎒", "Forest Glider", "glider takeoff", "Ready to soar!"),
        StoryFlavor("🎨", "Acorn Painting", "painting time", "Masterpiece ready!"),
        StoryFlavor("🎵", "Birdsong Jam", "morning music", "Sweet forest tune!")
    )

    private val AFTERNOON_FLAVORS = listOf(
        StoryFlavor("🥪", "Meadow Picnic", "picnic lunch", "Picnic blanket out!"),
        StoryFlavor("🪁", "Windy Kite Hill", "kite flying", "High in the clouds!"),
        StoryFlavor("⚽", "Acorn Kickoff", "meadow soccer", "Goal for Pip!"),
        StoryFlavor("🍦", "Berry Sorbet", "cool treat time", "Double scoop yay!"),
        StoryFlavor("🚂", "Treehouse Express", "train departure", "All aboard!")
    )

    private val EVENING_FLAVORS = listOf(
        StoryFlavor("🍲", "Cozy Soup Pot", "warm dinner", "Cozy soup served!"),
        StoryFlavor("🫧", "Bubble Splash", "bubble bath", "Squeaky clean owl!"),
        StoryFlavor("📖", "Moonlight Story", "story time", "Once upon a time!"),
        StoryFlavor("🔭", "Starry Telescope", "stargazing", "Shooting star spotted!"),
        StoryFlavor("✨", "Firefly Lullaby", "firefly glow", "Twinkle sweet dreams!")
    )

    /**
     * Generates a fresh procedural quest for [stage], avoiding [previousTargetMinutes].
     */
    fun generateProceduralQuest(
        stage: SkillStage,
        seed: Long,
        previousTargetMinutes: Float? = null,
        preferReadClock: Boolean? = null,
        use24Hour: Boolean = false
    ): StoryQuest {
        val rng = Random(seed)
        // E4: Inject ~25% concrete Elapsed Time ("Time-Jump") quests in Stages 2–5 when enabled!
        if (FeatureFlags.ELAPSED_TIME_ENABLED &&
            preferReadClock == null &&
            stage != SkillStage.STAGE_1_HOURS &&
            rng.nextInt(100) < 25
        ) {
            return generateElapsedTimeQuest(
                stage = stage,
                seed = seed,
                previousTargetMinutes = previousTargetMinutes,
                use24Hour = use24Hour
            )
        }

        val type = when (preferReadClock) {
            true -> QuestType.READ_CLOCK
            false -> QuestType.SET_CLOCK
            null -> if (rng.nextInt(10) < 3) QuestType.READ_CLOCK else QuestType.SET_CLOCK
        }

        val prevNorm12 = previousTargetMinutes?.let { ClockMath.discreteTotalMinutes(it) % 720 }
        var targetTotal = pickAlignedTarget(stage, rng)
        var guard = 0
        while (prevNorm12 != null && (ClockMath.discreteTotalMinutes(targetTotal) % 720) == prevNorm12 && guard < 12) {
            targetTotal = pickAlignedTarget(stage, rng)
            guard++
        }

        val startTotal = if (type == QuestType.READ_CLOCK) {
            targetTotal
        } else {
            pickDistinctStart(stage, targetTotal, rng)
        }

        val flavor = pickFlavorForTime(targetTotal, rng)
        val digital = ClockMath.formatDigital(targetTotal, stage, use24Hour = use24Hour)
        val spoken = ClockMath.bilingualSpokenTime(targetTotal, hourOnlyMode = !stage.showMinuteHand, use24Hour = use24Hour)

        val prompt = if (type == QuestType.READ_CLOCK) {
            if (!stage.showMinuteHand) "What o'clock is ${flavor.activity}?" else "What time is ${flavor.activity}?"
        } else {
            if (!stage.showMinuteHand) "Set ${ClockMath.hour12(targetTotal)} o'clock for ${flavor.activity}!"
            else "Set $digital for ${flavor.activity}!"
        }

        val spokenPrompt = if (type == QuestType.READ_CLOCK) {
            if (!stage.showMinuteHand) {
                "Look at the short arrow! What o'clock is Pip's ${flavor.activity}?"
            } else {
                "Look closely at Pip's clock! What time is it for ${flavor.activity}?"
            }
        } else {
            "It's time for ${flavor.activity}! Set Pip's clock to $spoken!"
        }

        return StoryQuest(
            id = "proc_s${stage.number}_${seed.toString(16)}",
            stage = stage,
            type = type,
            targetTotalMinutes = targetTotal,
            startTotalMinutes = startTotal,
            title = flavor.title,
            prompt = prompt,
            spokenPrompt = spokenPrompt,
            celebrationText = flavor.celebration,
            emoji = flavor.emoji,
            source = QuestSource.PROCEDURAL
        )
    }

    /**
     * E4 Concrete Elapsed Time ("Time-Jump") generator — strictly Stages 2–5 (never Stage 1).
     * Creates concrete fractional/duration jumps (+15, +30, +45, +60 min), including noon/midnight wraps.
     */
    fun generateElapsedTimeQuest(
        stage: SkillStage,
        seed: Long,
        previousTargetMinutes: Float? = null,
        use24Hour: Boolean = false
    ): StoryQuest {
        val effectiveStage = if (stage == SkillStage.STAGE_1_HOURS) SkillStage.STAGE_2_HALF_HOURS else stage
        val rng = Random(seed)
        val deltaOptions = when (effectiveStage) {
            SkillStage.STAGE_1_HOURS -> listOf(60)
            SkillStage.STAGE_2_HALF_HOURS -> listOf(30, 60)
            SkillStage.STAGE_3_QUARTERS -> listOf(15, 30, 45, 60)
            SkillStage.STAGE_4_FIVE_MINUTES, SkillStage.STAGE_5_EXACT_MINUTES -> listOf(15, 30, 45, 60)
        }
        val deltaMinutes = deltaOptions.random(rng)
        val prevNorm12 = previousTargetMinutes?.let { ClockMath.discreteTotalMinutes(it) % 720 }

        var startTotal = pickAlignedTarget(effectiveStage, rng)
        var targetTotal = ClockMath.normalizeMinutes(startTotal + deltaMinutes)
        var guard = 0
        while (prevNorm12 != null && (ClockMath.discreteTotalMinutes(targetTotal) % 720) == prevNorm12 && guard < 10) {
            startTotal = pickAlignedTarget(effectiveStage, rng)
            targetTotal = ClockMath.normalizeMinutes(startTotal + deltaMinutes)
            guard++
        }

        val flavor = pickFlavorForTime(targetTotal, rng)
        val slicePhrase = when (deltaMinutes) {
            15 -> "a quarter slice (15 min)"
            30 -> "half the clock (30 min)"
            45 -> "three quarters (45 min)"
            else -> "one whole hour (60 min)"
        }
        val startSpoken = ClockMath.bilingualSpokenTime(startTotal, use24Hour = use24Hour)

        return StoryQuest(
            id = "jump_s${effectiveStage.number}_${seed.toString(16)}",
            stage = effectiveStage,
            type = QuestType.ADJUST_CLOCK,
            targetTotalMinutes = targetTotal,
            startTotalMinutes = startTotal,
            title = "Time-Jump: ${flavor.title}",
            prompt = "Move forward +$deltaMinutes min for ${flavor.activity}!",
            spokenPrompt = "Time-Jump! It's $startSpoken now. Sweep the star hand forward $slicePhrase for ${flavor.activity}!",
            celebrationText = "Time-Jump nailed!",
            emoji = "⏩",
            source = QuestSource.PROCEDURAL,
            targetDeltaMinutes = deltaMinutes
        )
    }

    /**
     * Builds a warm, non-punitive Mistake Review quest from a stored [MistakeEntry].
     */
    fun buildMistakeReviewQuest(entry: MistakeEntry, use24Hour: Boolean = false): StoryQuest {
        val stage = SkillStage.fromNumber(entry.stageNumber)
        val type = runCatching { QuestType.valueOf(entry.questTypeName) }.getOrDefault(QuestType.SET_CLOCK)
        val targetTotal = ClockMath.snapMinutesForStage(entry.targetTotalMinutes, stage)
        val startTotal = if (type == QuestType.READ_CLOCK) {
            targetTotal
        } else {
            pickDistinctStart(stage, targetTotal, Random(targetTotal.toLong() + stage.number * 31L))
        }
        val digital = ClockMath.formatDigital(targetTotal, stage, use24Hour = use24Hour)
        val spoken = ClockMath.bilingualSpokenTime(targetTotal, hourOnlyMode = !stage.showMinuteHand, use24Hour = use24Hour)
        val tag = MisconceptionTag.fromNameOrNull(entry.misconceptionTag)

        val prompt = if (type == QuestType.READ_CLOCK) {
            "Tricky clock check! What time is shown?"
        } else {
            if (!stage.showMinuteHand) "Practice! Set ${ClockMath.hour12(targetTotal)} o'clock!"
            else "Practice! Set $digital on Pip's clock!"
        }

        val spokenPrompt = if (type == QuestType.READ_CLOCK) {
            "Let's try a detective clock together! What time does Pip's clock show?"
        } else {
            "Let's practice this fun time together! Set Pip's clock to $spoken!"
        }

        return StoryQuest(
            id = "review_s${stage.number}_${targetTotal.toInt()}_${type.name}",
            stage = stage,
            type = type,
            targetTotalMinutes = targetTotal,
            startTotalMinutes = startTotal,
            title = "Pip's Practice Check",
            prompt = prompt,
            spokenPrompt = spokenPrompt,
            celebrationText = "Trap conquered!",
            emoji = "🌟",
            source = QuestSource.MISTAKE_REVIEW,
            reviewMisconceptionTag = tag
        )
    }

    /**
     * Builds an immediate 1-tap "Practice Trap" quest from Parent Corner Insights for a given [tag].
     */
    fun buildTargetedTrapQuest(
        tag: MisconceptionTag,
        activeStage: SkillStage,
        seed: Long,
        use24Hour: Boolean = false
    ): StoryQuest {
        val rng = Random(seed)
        val hour24 = rng.nextInt(7, 20)
        val (effectiveStage, targetMinute, questType) = when (tag) {
            MisconceptionTag.QUARTER_TO_TRAP ->
                Triple(SkillStage.fromNumber(maxOf(activeStage.number, 3)), 45, QuestType.SET_CLOCK)
            MisconceptionTag.HOUR_ZONE_OVERSHOOT ->
                Triple(SkillStage.fromNumber(maxOf(activeStage.number, 4)), listOf(45, 50, 55).random(rng), QuestType.READ_CLOCK)
            MisconceptionTag.LITERAL_MINUTE_NUMERAL ->
                Triple(SkillStage.fromNumber(maxOf(activeStage.number, 4)), listOf(10, 15, 20, 25, 35).random(rng), QuestType.READ_CLOCK)
            MisconceptionTag.HAND_SWAP ->
                Triple(SkillStage.fromNumber(maxOf(activeStage.number, 2)), if (activeStage.number <= 2) 30 else 15, QuestType.SET_CLOCK)
            MisconceptionTag.MINUTE_OFF ->
                Triple(SkillStage.fromNumber(maxOf(activeStage.number, 2)), pickMinuteForStage(SkillStage.fromNumber(maxOf(activeStage.number, 2)), rng), QuestType.SET_CLOCK)
            MisconceptionTag.HOUR_OFF ->
                Triple(activeStage, pickMinuteForStage(activeStage, rng), QuestType.SET_CLOCK)
        }
        val entry = MistakeEntry(
            targetTotalMinutes = hour24 * 60f + targetMinute,
            stageNumber = effectiveStage.number,
            questTypeName = questType.name,
            misconceptionTag = tag.name,
            cooldownRemaining = 0,
            retryAttempts = 0
        )
        return buildMistakeReviewQuest(entry, use24Hour = use24Hour)
    }

    /**
     * Records a miss into [queue] with >= 2 quest cooldown and deduplication.
     * Anti-doom-loop: if an item already hit 3 retry misses, removes it cleanly so a 6yo is never stuck.
     */
    fun recordMistake(
        queue: List<MistakeEntry>,
        quest: StoryQuest,
        tag: MisconceptionTag
    ): List<MistakeEntry> {
        val targetInt = ClockMath.discreteTotalMinutes(quest.targetTotalMinutes)
        val existingIdx = queue.indexOfFirst {
            it.stageNumber == quest.stage.number &&
                ClockMath.discreteTotalMinutes(it.targetTotalMinutes) == targetInt &&
                it.questTypeName == quest.type.name
        }
        if (existingIdx >= 0) {
            val existing = queue[existingIdx]
            val nextRetries = if (quest.source == QuestSource.MISTAKE_REVIEW) existing.retryAttempts + 1 else existing.retryAttempts
            // Anti-doom-loop: retire after 3 failed review retries
            if (nextRetries >= 3) {
                return queue.filterIndexed { i, _ -> i != existingIdx }
            }
            return queue.mapIndexed { i, item ->
                if (i == existingIdx) item.copy(
                    cooldownRemaining = 2,
                    retryAttempts = nextRetries,
                    misconceptionTag = tag.name
                ) else item
            }
        }
        // Cap queue length at 8 items to stay lean and relevant
        val newEntry = MistakeEntry(
            targetTotalMinutes = ClockMath.snapMinutesForStage(quest.targetTotalMinutes, quest.stage),
            stageNumber = quest.stage.number,
            questTypeName = quest.type.name,
            misconceptionTag = tag.name,
            cooldownRemaining = 2,
            retryAttempts = 0
        )
        return (queue + newEntry).takeLast(8)
    }

    /**
     * Updates [queue] after a quest solve: clears the solved review entry and decrements cooldowns.
     */
    fun onQuestSolved(queue: List<MistakeEntry>, solvedQuest: StoryQuest): List<MistakeEntry> {
        val targetInt = ClockMath.discreteTotalMinutes(solvedQuest.targetTotalMinutes)
        return queue.mapNotNull { entry ->
            val matchesSolved = entry.stageNumber == solvedQuest.stage.number &&
                ClockMath.discreteTotalMinutes(entry.targetTotalMinutes) == targetInt &&
                entry.questTypeName == solvedQuest.type.name
            if (matchesSolved) {
                null // Cleared!
            } else {
                entry.copy(cooldownRemaining = (entry.cooldownRemaining - 1).coerceAtLeast(0))
            }
        }
    }

    /**
     * Picks the next due Mistake Review item for [stage] if cooldown == 0 and the <= 1-in-3 cap allows.
     */
    fun nextDueMistake(
        queue: List<MistakeEntry>,
        stage: SkillStage,
        questsSinceLastReview: Int
    ): MistakeEntry? {
        if (questsSinceLastReview < 2) return null // Strict <= 1-in-3 cap!
        return queue.firstOrNull { it.stageNumber == stage.number && it.cooldownRemaining <= 0 }
    }

    private fun pickAlignedTarget(stage: SkillStage, rng: Random): Float {
        // Kid-friendly awake hours (7 AM .. 8 PM) plus occasional evening 9 PM
        val hour24 = rng.nextInt(7, 22)
        val minute = pickMinuteForStage(stage, rng)
        return ClockMath.normalizeMinutes(hour24 * 60f + minute)
    }

    private fun pickMinuteForStage(stage: SkillStage, rng: Random): Int = when (stage) {
        SkillStage.STAGE_1_HOURS -> 0
        SkillStage.STAGE_2_HALF_HOURS -> if (rng.nextInt(4) == 0) 0 else 30
        SkillStage.STAGE_3_QUARTERS -> listOf(15, 30, 45, 45).random(rng) // Slight bias to practice tricky :45
        SkillStage.STAGE_4_FIVE_MINUTES -> listOf(5, 10, 15, 20, 25, 35, 40, 45, 50, 55, 55).random(rng)
        SkillStage.STAGE_5_EXACT_MINUTES -> {
            // Favor non-multiple-of-5 minutes so Stage 5 truly practices exact ticks
            var m = rng.nextInt(1, 60)
            if (m % 5 == 0) m = (m + rng.nextInt(1, 5)) % 60
            if (m == 0) 1 else m
        }
    }

    private fun pickDistinctStart(stage: SkillStage, targetTotal: Float, rng: Random): Float {
        val offset = when (stage) {
            SkillStage.STAGE_1_HOURS -> listOf(-180f, -120f, 120f, 180f).random(rng)
            SkillStage.STAGE_2_HALF_HOURS -> listOf(-90f, -60f, -30f, 60f).random(rng)
            SkillStage.STAGE_3_QUARTERS -> listOf(-45f, -30f, -15f, 30f).random(rng)
            SkillStage.STAGE_4_FIVE_MINUTES -> listOf(-25f, -15f, -10f, 20f).random(rng)
            SkillStage.STAGE_5_EXACT_MINUTES -> listOf(-12f, -7f, 8f, 14f).random(rng)
        }
        val candidate = ClockMath.snapMinutesForStage(targetTotal + offset, stage)
        val same12h = (ClockMath.discreteTotalMinutes(candidate) % 720) == (ClockMath.discreteTotalMinutes(targetTotal) % 720)
        return if (same12h) ClockMath.normalizeMinutes(targetTotal + 120f) else candidate
    }

    private fun pickFlavorForTime(totalMinutes: Float, rng: Random): StoryFlavor {
        val hour = ClockMath.hour24(totalMinutes)
        return when {
            hour < 12 -> MORNING_FLAVORS.random(rng)
            hour < 17 -> AFTERNOON_FLAVORS.random(rng)
            else -> EVENING_FLAVORS.random(rng)
        }
    }
}

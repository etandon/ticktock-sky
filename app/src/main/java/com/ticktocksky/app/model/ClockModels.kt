package com.ticktocksky.app.model

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.roundToInt

const val MINUTES_PER_DAY = 1440f
const val MINUTES_PER_HALF_DAY = 720f

enum class TimeOfDayPeriod(val label: String) {
    DAWN("Sunrise"),
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Sunset"),
    NIGHT("Starry Night")
}

enum class SkillStage(
    val number: Int,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val snapMinutes: Int,
    val showMinuteHand: Boolean,
    val showHalfShading: Boolean,
    val showQuarterGuides: Boolean,
    val showMinuteBadges: Boolean
) {
    STAGE_1_HOURS(
        number = 1,
        title = "Stage 1: Hour Explorers",
        shortTitle = "Hours",
        subtitle = "Short arrow only — learn every hour's yard!",
        snapMinutes = 60,
        showMinuteHand = false,
        showHalfShading = false,
        showQuarterGuides = false,
        showMinuteBadges = false
    ),
    STAGE_2_HALF_HOURS(
        number = 2,
        title = "Stage 2: Half-Past Heroes",
        shortTitle = "Half-Past",
        subtitle = "Meet the Star hand for o'clock & half-past!",
        snapMinutes = 30,
        showMinuteHand = true,
        showHalfShading = true,
        showQuarterGuides = false,
        showMinuteBadges = false
    ),
    STAGE_3_QUARTERS(
        number = 3,
        title = "Stage 3: Quarter Crew",
        shortTitle = "Quarters",
        subtitle = "Quarter past (:15) and quarter to (:45)",
        snapMinutes = 15,
        showMinuteHand = true,
        showHalfShading = false,
        showQuarterGuides = true,
        showMinuteBadges = false
    ),
    STAGE_4_FIVE_MINUTES(
        number = 4,
        title = "Stage 4: Five-Minute Flyers",
        shortTitle = "By Fives",
        subtitle = "Skip-count by 5s around the dial!",
        snapMinutes = 5,
        showMinuteHand = true,
        showHalfShading = false,
        showQuarterGuides = false,
        showMinuteBadges = true
    ),
    STAGE_5_EXACT_MINUTES(
        number = 5,
        title = "Stage 5: Minute Masters",
        shortTitle = "Minutes",
        subtitle = "Pinpoint every exact minute on the clock!",
        snapMinutes = 1,
        showMinuteHand = true,
        showHalfShading = false,
        showQuarterGuides = false,
        showMinuteBadges = true
    );

    companion object {
        fun fromNumber(num: Int): SkillStage = entries.firstOrNull { it.number == num } ?: STAGE_1_HOURS
    }
}

enum class AppMode {
    EXPLORE,
    STORY_QUEST
}

enum class QuestType {
    SET_CLOCK,
    READ_CLOCK
}

enum class PipMood {
    SLEEPY,
    WAKING,
    CHEERFUL,
    PLAYFUL,
    CELEBRATING
}

enum class PipHat(
    val id: String,
    val displayName: String,
    val starsRequired: Int
) {
    NONE("none", "Cozy Feathers", 0),
    NIGHTCAP("nightcap", "Sleepy Cap", 0),
    CHEF("chef", "Chef Hat", 2),
    CONDUCTOR("conductor", "Train Cap", 4),
    WIZARD("wizard", "Star Wizard", 7),
    ASTRONAUT("astronaut", "Space Helmet", 10),
    CROWN("crown", "Time Crown", 14);

    companion object {
        fun fromId(id: String?): PipHat = entries.firstOrNull { it.id == id } ?: NIGHTCAP
    }
}

enum class ClockTheme(
    val id: String,
    val displayName: String,
    val starsRequired: Int
) {
    CLASSIC_WOOD("classic_wood", "Treehouse Wood", 0),
    MEADOW("meadow", "Meadow Morning", 0),
    STARLIGHT("starlight", "Starlight Night", 3),
    CORAL_COVE("coral_cove", "Coral Cove", 6);

    companion object {
        fun fromId(id: String?): ClockTheme = entries.firstOrNull { it.id == id } ?: CLASSIC_WOOD
    }
}

enum class ChimePack(
    val id: String,
    val displayName: String,
    val starsRequired: Int
) {
    MARIMBA("marimba", "Warm Marimba", 0),
    CUCKOO("cuckoo", "Cozy Cuckoo", 0),
    CELESTA("celesta", "Twinkle Bell", 3),
    KALIMBA("kalimba", "Soft Kalimba", 5);

    companion object {
        fun fromId(id: String?): ChimePack = entries.firstOrNull { it.id == id } ?: MARIMBA
    }
}

data class StoryQuest(
    val id: String,
    val stage: SkillStage,
    val type: QuestType,
    val targetTotalMinutes: Float,
    val startTotalMinutes: Float,
    val title: String,
    val prompt: String,
    val spokenPrompt: String,
    val celebrationText: String,
    val emoji: String
)

data class DiagnosticFeedback(
    val isCorrect: Boolean,
    val headline: String,
    val spokenHint: String,
    val highlightHourZone: Int? = null,
    val highlightMinuteArcTo: Int? = null
)

/**
 * Single-source geared clock math driven purely from one continuous totalMinutes value in [0f, 1440f).
 *
 * Non-negotiable invariant:
 *   hourAngleDegrees   = (normalized % 720f) * 0.5f
 *   minuteAngleDegrees = (normalized % 60f) * 6f
 * Hands are never decoupled.
 */
object ClockMath {

    fun normalizeMinutes(totalMinutes: Float): Float {
        val mod = totalMinutes % MINUTES_PER_DAY
        return if (mod < 0f) mod + MINUTES_PER_DAY else mod
    }

    fun hourAngleDegrees(totalMinutes: Float): Float {
        val norm = normalizeMinutes(totalMinutes)
        return (norm % MINUTES_PER_HALF_DAY) * 0.5f
    }

    fun minuteAngleDegrees(totalMinutes: Float): Float {
        val norm = normalizeMinutes(totalMinutes)
        return (norm % 60f) * 6f
    }

    /**
     * Exact continuous Hour-Zone ownership [1..12].
     * At 4:55 (totalMinutes = 295f), floor(295 / 60) = 4, strictly owning Hour-Zone 4 (4:00..4:59).
     */
    fun continuousHourZone(totalMinutes: Float): Int {
        val norm = normalizeMinutes(totalMinutes)
        val h = floor(norm / 60f).toInt() % 12
        return if (h == 0) 12 else h
    }

    fun discreteTotalMinutes(totalMinutes: Float): Int {
        val norm = normalizeMinutes(totalMinutes)
        return norm.roundToInt() % 1440
    }

    fun hour24(totalMinutes: Float): Int = discreteTotalMinutes(totalMinutes) / 60

    fun hour12(totalMinutes: Float): Int {
        val h = hour24(totalMinutes) % 12
        return if (h == 0) 12 else h
    }

    fun minute(totalMinutes: Float): Int = discreteTotalMinutes(totalMinutes) % 60

    fun isAm(totalMinutes: Float): Boolean = hour24(totalMinutes) < 12

    fun timeOfDayPeriod(totalMinutes: Float): TimeOfDayPeriod {
        val hourFloat = normalizeMinutes(totalMinutes) / 60f
        return when {
            hourFloat in 5.25f..7.5f -> TimeOfDayPeriod.DAWN
            hourFloat in 7.5f..12.0f -> TimeOfDayPeriod.MORNING
            hourFloat in 12.0f..17.0f -> TimeOfDayPeriod.AFTERNOON
            hourFloat in 17.0f..19.75f -> TimeOfDayPeriod.EVENING
            else -> TimeOfDayPeriod.NIGHT
        }
    }

    fun pipMoodForTime(totalMinutes: Float, isCelebrating: Boolean = false): PipMood {
        if (isCelebrating) return PipMood.CELEBRATING
        val hourFloat = normalizeMinutes(totalMinutes) / 60f
        return when {
            hourFloat >= 20.5f || hourFloat < 5.5f -> PipMood.SLEEPY
            hourFloat in 5.5f..7.5f -> PipMood.WAKING
            hourFloat in 13.0f..17.5f -> PipMood.PLAYFUL
            else -> PipMood.CHEERFUL
        }
    }

    fun formatDigital(totalMinutes: Float, stage: SkillStage? = null): String {
        val h = hour12(totalMinutes)
        val m = if (stage == SkillStage.STAGE_1_HOURS) 0 else minute(totalMinutes)
        return "$h:${m.toString().padStart(2, '0')}"
    }

    fun formatAmPm(totalMinutes: Float): String = if (isAm(totalMinutes)) "AM" else "PM"

    fun spokenTime(totalMinutes: Float, hourOnlyMode: Boolean = false): String {
        val h = hour12(totalMinutes)
        val m = if (hourOnlyMode) 0 else minute(totalMinutes)
        val nextH = if (h == 12) 1 else h + 1
        return when (m) {
            0 -> "$h o'clock"
            15 -> "quarter past $h"
            30 -> "half past $h"
            45 -> "quarter to $nextH"
            in 1..9 -> "$h oh $m"
            else -> "$h $m"
        }
    }

    /**
     * Shortest signed angular delta in [-180f, 180f] from [fromDeg] to [toDeg].
     */
    fun shortestAngularDelta(fromDeg: Float, toDeg: Float): Float {
        var delta = (toDeg - fromDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    /**
     * Applies a minute-hand angular movement (360 deg = 60 min) to continuous geared totalMinutes.
     */
    fun applyMinuteHandDelta(currentTotalMinutes: Float, deltaDegrees: Float): Float {
        return normalizeMinutes(currentTotalMinutes + deltaDegrees / 6f)
    }

    /**
     * Applies an hour-hand angular movement (360 deg = 720 min) to continuous geared totalMinutes.
     */
    fun applyHourHandDelta(currentTotalMinutes: Float, deltaDegrees: Float): Float {
        return normalizeMinutes(currentTotalMinutes + deltaDegrees * 2f)
    }

    /**
     * Snaps continuous minutes to the active Montessori stage increment.
     */
    fun snapMinutesForStage(totalMinutes: Float, stage: SkillStage): Float {
        val step = stage.snapMinutes.toFloat()
        val snapped = (totalMinutes / step).roundToInt() * step
        return normalizeMinutes(snapped)
    }

    /**
     * Returns which snap bucket index totalMinutes is currently closest to (for haptic detents during drag).
     */
    fun snapBucketIndex(totalMinutes: Float, stepMinutes: Int): Int {
        val norm = normalizeMinutes(totalMinutes)
        return ((norm / stepMinutes.toFloat()).roundToInt()) % (1440 / stepMinutes)
    }

    /**
     * Montessori "Control of Error" evaluator for SET_CLOCK quests.
     * Matches modulo 12 hours (analog face equivalence) and provides specific, encouraging coaching.
     */
    fun evaluateSetClockQuest(
        currentTotalMinutes: Float,
        quest: StoryQuest
    ): DiagnosticFeedback {
        val targetH = hour12(quest.targetTotalMinutes)
        val targetM = if (quest.stage == SkillStage.STAGE_1_HOURS) 0 else minute(quest.targetTotalMinutes)
        val currentH = hour12(currentTotalMinutes)
        val currentM = if (quest.stage == SkillStage.STAGE_1_HOURS) 0 else minute(currentTotalMinutes)

        val isExactMatch = if (quest.stage == SkillStage.STAGE_1_HOURS) {
            currentH == targetH
        } else {
            currentH == targetH && currentM == targetM
        }

        if (isExactMatch) {
            return DiagnosticFeedback(
                isCorrect = true,
                headline = quest.celebrationText,
                spokenHint = "Hoo-hoo! ${quest.celebrationText} You set ${spokenTime(quest.targetTotalMinutes, quest.stage == SkillStage.STAGE_1_HOURS)}!"
            )
        }

        val nextTargetH = if (targetH == 12) 1 else targetH + 1

        // Stage 1: Hour-hand only gentle guidance
        if (quest.stage == SkillStage.STAGE_1_HOURS) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Slide the short arrow to $targetH!",
                spokenHint = "So close! Slide the short arrow right to $targetH for $targetH o'clock.",
                highlightHourZone = targetH
            )
        }

        // Classic 1st-grade bug: setting 5:55 instead of 4:55 (hour-zone overshoot)
        if (currentM == targetM && currentH == nextTargetH && targetM >= 40) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Peek at $targetH's yard!",
                spokenHint = "Ooh, almost! Look closely at the short arrow—has it crossed $nextTargetH yet? Slide it back into $targetH's yard!",
                highlightHourZone = targetH
            )
        }

        // Swapped hands detection (e.g. pointing hour hand at minute mark and vice versa)
        val currentHourAsMin = (currentH % 12) * 5
        val targetHourAsMin = (targetH % 12) * 5
        if (abs(currentHourAsMin - targetM) <= 5 && abs(currentM - targetHourAsMin) <= 5 && currentH != targetH) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Short arrow = Hour, Star = Minutes!",
                spokenHint = "Good try! Remember, the short orange arrow shows the hour $targetH, and the long star hand counts the minutes.",
                highlightHourZone = targetH,
                highlightMinuteArcTo = targetM
            )
        }

        // Right hour, off on minutes
        if (currentH == targetH) {
            val minuteTip = when (targetM) {
                0 -> "Great hour! Point the long star straight up to 12 for $targetH o'clock."
                15 -> "Great hour! For quarter past $targetH, glide the star hand to 3."
                30 -> "Great hour! For half past $targetH, glide the star hand halfway down to 6."
                45 -> "Great hour! For quarter to $nextTargetH, glide the star hand to 9."
                else -> "The short arrow is right in $targetH's yard! Now let's count by fives to $targetM minutes."
            }
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Hour is spot on! Check the Star hand.",
                spokenHint = minuteTip,
                highlightHourZone = targetH,
                highlightMinuteArcTo = targetM
            )
        }

        // Right minutes, off on hour
        if (currentM == targetM) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Star hand is right! Check the short arrow.",
                spokenHint = "Your star hand is spot on! Now guide the short arrow into $targetH's yard.",
                highlightHourZone = targetH
            )
        }

        // General gentle nudge
        return DiagnosticFeedback(
            isCorrect = false,
            headline = "Let's check $targetH's yard together!",
            spokenHint = "Nice try! Put the short arrow in $targetH's yard and point the star hand for ${spokenTime(quest.targetTotalMinutes)}.",
            highlightHourZone = targetH,
            highlightMinuteArcTo = if (targetM > 0) targetM else null
        )
    }

    /**
     * Montessori evaluator for tactile READ_CLOCK quests (where child sets hour & minute dials
     * to tell Pip what time the analog clock shows).
     */
    fun evaluateReadClockQuest(
        guessedHour12: Int,
        guessedMinute: Int,
        quest: StoryQuest
    ): DiagnosticFeedback {
        val targetH = hour12(quest.targetTotalMinutes)
        val targetM = if (quest.stage == SkillStage.STAGE_1_HOURS) 0 else minute(quest.targetTotalMinutes)
        val effectiveGuessedM = if (quest.stage == SkillStage.STAGE_1_HOURS) 0 else guessedMinute
        val nextTargetH = if (targetH == 12) 1 else targetH + 1

        if (guessedHour12 == targetH && effectiveGuessedM == targetM) {
            return DiagnosticFeedback(
                isCorrect = true,
                headline = quest.celebrationText,
                spokenHint = "Yay! ${quest.celebrationText} The clock says ${spokenTime(quest.targetTotalMinutes, quest.stage == SkillStage.STAGE_1_HOURS)}!"
            )
        }

        if (quest.stage != SkillStage.STAGE_1_HOURS && effectiveGuessedM == targetM && guessedHour12 == nextTargetH && targetM >= 40) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Check $targetH's yard!",
                spokenHint = "Tricky one! Look at the short arrow—it hasn't crossed $nextTargetH yet, so it's still $targetH!",
                highlightHourZone = targetH
            )
        }

        if (guessedHour12 == targetH) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Right hour! Count the Star hand.",
                spokenHint = "You got the hour $targetH! Now count by fives to where the long star hand points.",
                highlightHourZone = targetH,
                highlightMinuteArcTo = targetM
            )
        }

        return DiagnosticFeedback(
            isCorrect = false,
            headline = "Look at the glowing hour yard!",
            spokenHint = "Look closely at the short arrow—it's resting inside $targetH's yard!",
            highlightHourZone = targetH
        )
    }
}

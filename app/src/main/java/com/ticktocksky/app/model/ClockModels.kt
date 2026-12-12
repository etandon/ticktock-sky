package com.ticktocksky.app.model

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.roundToInt

const val MINUTES_PER_DAY = 1440f
const val MINUTES_PER_HALF_DAY = 720f

enum class TimeOfDayPeriod(
    val label: String,
    val spokenPhrase: String
) {
    DAWN("Sunrise", "at sunrise"),
    MORNING("Morning", "in the morning"),
    AFTERNOON("Afternoon", "in the afternoon"),
    EVENING("Sunset", "at sunset"),
    NIGHT("Starry Night", "at night")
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
    READ_CLOCK,
    ADJUST_CLOCK
}

enum class QuestSource {
    CURATED,
    PROCEDURAL,
    MISTAKE_REVIEW,
    CUSTOM_ROUTINE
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

/**
 * Orthogonal real-world wall-clock face styles (E3 Real-World Transfer).
 * Star thresholds (0, 12, 18, 25) have zero collisions with v1 unlocks (0..14).
 */
enum class DialStyle(
    val id: String,
    val displayName: String,
    val starsRequired: Int,
    val monochromeHands: Boolean = false
) {
    ARABIC("arabic", "Storybook 1–12", 0, monochromeHands = false),
    CLASSIC_MONOCHROME("classic_monochrome", "Classic Classroom", 12, monochromeHands = true),
    MINIMAL_12_3_6_9("minimal_12_3_6_9", "Minimal 12·3·6·9", 18, monochromeHands = false),
    ROMAN("roman", "Roman Wall Clock", 25, monochromeHands = false);

    fun numeralLabel(hour: Int): String? = when (this) {
        ARABIC, CLASSIC_MONOCHROME -> hour.toString()
        MINIMAL_12_3_6_9 -> if (hour in setOf(12, 3, 6, 9)) hour.toString() else null
        ROMAN -> ROMAN_NUMERALS[(hour - 1).coerceIn(0, 11)]
    }

    companion object {
        private val ROMAN_NUMERALS = listOf(
            "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI", "XII"
        )

        fun fromId(id: String?): DialStyle = entries.firstOrNull { it.id == id } ?: ARABIC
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

enum class MisconceptionTag(val label: String) {
    HOUR_ZONE_OVERSHOOT("Hour-yard overshoot (:40–:59)"),
    QUARTER_TO_TRAP("Quarter-to destination hour"),
    HAND_SWAP("Swapping hour & minute hands"),
    LITERAL_MINUTE_NUMERAL("Reading 1–12 literally as minutes"),
    MINUTE_OFF("Minute hand placement"),
    HOUR_OFF("Hour hand placement");

    companion object {
        fun fromNameOrNull(name: String?): MisconceptionTag? =
            entries.firstOrNull { it.name == name }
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
    val emoji: String,
    val source: QuestSource = QuestSource.CURATED,
    val reviewMisconceptionTag: MisconceptionTag? = null,
    val targetDeltaMinutes: Int = 0
)

data class DiagnosticFeedback(
    val isCorrect: Boolean,
    val headline: String,
    val spokenHint: String,
    val highlightHourZone: Int? = null,
    val highlightMinuteArcTo: Int? = null,
    val highlightDestinationHour: Int? = null,
    val misconceptionTag: MisconceptionTag? = null
)

/**
 * Single-source geared clock math driven purely from one continuous totalMinutes value in [0f, 1440f).
 */
object ClockMath {

    private const val FLOOR_EPSILON = 1e-3f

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

    fun continuousHourZone(totalMinutes: Float): Int {
        val h = (discreteTotalMinutes(totalMinutes) / 60) % 12
        return if (h == 0) 12 else h
    }

    fun discreteTotalMinutes(totalMinutes: Float): Int {
        val norm = normalizeMinutes(totalMinutes)
        return floor(norm + FLOOR_EPSILON).toInt() % 1440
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
            hourFloat >= 5.25f && hourFloat < 7.5f -> TimeOfDayPeriod.DAWN
            hourFloat >= 7.5f && hourFloat < 12.0f -> TimeOfDayPeriod.MORNING
            hourFloat >= 12.0f && hourFloat < 17.0f -> TimeOfDayPeriod.AFTERNOON
            hourFloat >= 17.0f && hourFloat < 19.75f -> TimeOfDayPeriod.EVENING
            else -> TimeOfDayPeriod.NIGHT
        }
    }

    fun pipMoodForTime(totalMinutes: Float, isCelebrating: Boolean = false): PipMood {
        if (isCelebrating) return PipMood.CELEBRATING
        val hourFloat = normalizeMinutes(totalMinutes) / 60f
        return when {
            hourFloat >= 20.5f || hourFloat < 5.5f -> PipMood.SLEEPY
            hourFloat >= 5.5f && hourFloat < 7.5f -> PipMood.WAKING
            hourFloat >= 13.0f && hourFloat < 17.5f -> PipMood.PLAYFUL
            else -> PipMood.CHEERFUL
        }
    }

    fun formatDigital(
        totalMinutes: Float,
        stage: SkillStage? = null,
        use24Hour: Boolean = false,
        preserveExactMinutes: Boolean = false
    ): String {
        val h = if (use24Hour) hour24(totalMinutes) else hour12(totalMinutes)
        val m = if (stage == SkillStage.STAGE_1_HOURS && !preserveExactMinutes) 0 else minute(totalMinutes)
        val hStr = if (use24Hour) h.toString().padStart(2, '0') else h.toString()
        return "$hStr:${m.toString().padStart(2, '0')}"
    }

    fun formatAmPm(totalMinutes: Float): String = if (isAm(totalMinutes)) "AM" else "PM"

    fun spokenTime(
        totalMinutes: Float,
        hourOnlyMode: Boolean = false,
        use24Hour: Boolean = false
    ): String {
        if (use24Hour) return spokenTime24(totalMinutes, hourOnlyMode)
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
     * Natural 24-hour spoken time (never awkward "16 o'clock").
     */
    fun spokenTime24(totalMinutes: Float, hourOnlyMode: Boolean = false): String {
        val h24 = hour24(totalMinutes)
        val m = if (hourOnlyMode) 0 else minute(totalMinutes)
        return when {
            h24 == 0 && m == 0 -> "midnight, zero hundred"
            h24 == 12 && m == 0 -> "12 noon"
            m == 0 -> "$h24 hundred hours"
            h24 == 0 && m < 10 -> "zero oh $m"
            h24 == 0 -> "zero $m"
            m < 10 -> "$h24 oh $m"
            else -> "$h24 $m"
        }
    }

    fun bilingualSpokenTime(
        totalMinutes: Float,
        hourOnlyMode: Boolean = false,
        use24Hour: Boolean = false
    ): String {
        if (use24Hour) return spokenTime24(totalMinutes, hourOnlyMode)
        val h = hour12(totalMinutes)
        val m = if (hourOnlyMode) 0 else minute(totalMinutes)
        val nextH = if (h == 12) 1 else h + 1
        return when (m) {
            15 -> "$h 15, also called quarter past $h"
            30 -> "$h 30, also called half past $h"
            45 -> "$h 45, also called quarter to $nextH"
            else -> spokenTime(totalMinutes, hourOnlyMode, use24Hour = false)
        }
    }

    fun bilingualChipLabel(
        totalMinutes: Float,
        hourOnlyMode: Boolean = false,
        use24Hour: Boolean = false
    ): String {
        if (use24Hour) {
            val digital = formatDigital(totalMinutes, if (hourOnlyMode) SkillStage.STAGE_1_HOURS else null, use24Hour = true)
            return "$digital (24h)"
        }
        val h = hour12(totalMinutes)
        val m = if (hourOnlyMode) 0 else minute(totalMinutes)
        val nextH = if (h == 12) 1 else h + 1
        return when (m) {
            15 -> "$h:15 • Quarter past $h"
            30 -> "$h:30 • Half past $h"
            45 -> "$h:45 • Quarter to $nextH"
            else -> spokenTime(totalMinutes, hourOnlyMode).replaceFirstChar { it.uppercase() }
        }
    }

    /**
     * Honest Stage 1 "Right Now!" live-mode 3-band phrasing (never fakes 4:47 as 4:00).
     */
    fun stage1LivePhrasing(totalMinutes: Float): String {
        val h = hour12(totalMinutes)
        val m = minute(totalMinutes)
        val nextH = if (h == 12) 1 else h + 1
        return when (m) {
            0 -> "Right on $h o'clock!"
            in 1..9 -> "Just past $h o'clock!"
            in 10..44 -> "Between $h and $nextH — still in $h's yard!"
            else -> "Almost $nextH o'clock — still in $h's yard!"
        }
    }

    fun shortestAngularDelta(fromDeg: Float, toDeg: Float): Float {
        var delta = (toDeg - fromDeg) % 360f
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        return delta
    }

    fun shortestMinuteDelta(fromMinutes: Float, toMinutes: Float): Float {
        var delta = (normalizeMinutes(toMinutes) - normalizeMinutes(fromMinutes)) % MINUTES_PER_DAY
        if (delta > MINUTES_PER_HALF_DAY) delta -= MINUTES_PER_DAY
        if (delta < -MINUTES_PER_HALF_DAY) delta += MINUTES_PER_DAY
        return delta
    }

    fun applyMinuteHandDelta(currentTotalMinutes: Float, deltaDegrees: Float): Float {
        return normalizeMinutes(currentTotalMinutes + deltaDegrees / 6f)
    }

    fun applyHourHandDelta(currentTotalMinutes: Float, deltaDegrees: Float): Float {
        return normalizeMinutes(currentTotalMinutes + deltaDegrees * 2f)
    }

    fun snapMinutesForStage(totalMinutes: Float, stage: SkillStage): Float {
        val step = stage.snapMinutes.toFloat()
        val snapped = (totalMinutes / step).roundToInt() * step
        return normalizeMinutes(snapped)
    }

    fun snapBucketIndex(totalMinutes: Float, stepMinutes: Int): Int {
        val norm = normalizeMinutes(totalMinutes)
        val totalBuckets = 1440 / stepMinutes
        return floor((norm + FLOOR_EPSILON) / stepMinutes.toFloat()).toInt() % totalBuckets
    }

    fun crossedHourMark(prevMinutes: Float, nextMinutes: Float): Boolean {
        return snapBucketIndex(prevMinutes, 60) != snapBucketIndex(nextMinutes, 60)
    }

    fun circularMinuteDistance(a: Int, b: Int): Int {
        val diff = abs(((a % 60) + 60) % 60 - ((b % 60) + 60) % 60)
        return min(diff, 60 - diff)
    }

    fun evaluateSetClockQuest(
        currentTotalMinutes: Float,
        quest: StoryQuest,
        use24Hour: Boolean = false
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
            val spoken = bilingualSpokenTime(
                quest.targetTotalMinutes,
                hourOnlyMode = quest.stage == SkillStage.STAGE_1_HOURS,
                use24Hour = use24Hour
            )
            // E7: Gentle AM/PM sky-awareness tip in Stages 3–5 (never fails a 12-hour analog match!)
            val amPmMismatch = quest.stage.number >= 3 && isAm(currentTotalMinutes) != isAm(quest.targetTotalMinutes)
            val skyNote = if (amPmMismatch) {
                val targetPeriod = timeOfDayPeriod(quest.targetTotalMinutes).spokenPhrase
                " Watch the sky shift to $targetPeriod!"
            } else {
                ""
            }
            return DiagnosticFeedback(
                isCorrect = true,
                headline = quest.celebrationText,
                spokenHint = "Hoo-hoo! ${quest.celebrationText} You set $spoken!$skyNote"
            )
        }

        val nextTargetH = if (targetH == 12) 1 else targetH + 1

        if (quest.stage == SkillStage.STAGE_1_HOURS) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Slide the short arrow to $targetH!",
                spokenHint = "So close! Slide the short arrow right to $targetH for $targetH o'clock.",
                highlightHourZone = targetH,
                misconceptionTag = MisconceptionTag.HOUR_OFF
            )
        }

        if (targetM == 45 && currentM == 45 && currentH == nextTargetH) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "$targetH:45 = Quarter to $nextTargetH!",
                spokenHint = "Ooh, tricky one! $targetH 45 is also called quarter to $nextTargetH. The short arrow stays in $targetH's yard while the star hand drives up toward $nextTargetH's house!",
                highlightHourZone = targetH,
                highlightDestinationHour = nextTargetH,
                misconceptionTag = MisconceptionTag.QUARTER_TO_TRAP
            )
        }

        if (currentM == targetM && currentH == nextTargetH && targetM >= 40) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Peek at $targetH's yard!",
                spokenHint = "Ooh, almost! Look closely at the short arrow—has it crossed $nextTargetH yet? Slide it back into $targetH's yard!",
                highlightHourZone = targetH,
                misconceptionTag = MisconceptionTag.HOUR_ZONE_OVERSHOOT
            )
        }

        val currentHourAsMin = (currentH % 12) * 5
        val targetHourAsMin = (targetH % 12) * 5
        if (circularMinuteDistance(currentHourAsMin, targetM) <= 5 &&
            circularMinuteDistance(currentM, targetHourAsMin) <= 5 &&
            currentH != targetH
        ) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Short arrow = Hour, Star = Minutes!",
                spokenHint = "Good try! Remember, the short arrow shows the hour $targetH, and the long star hand counts the minutes.",
                highlightHourZone = targetH,
                highlightMinuteArcTo = targetM,
                misconceptionTag = MisconceptionTag.HAND_SWAP
            )
        }

        if (currentH == targetH) {
            val minuteTip = when {
                targetM == 0 -> "Great hour! Point the long star straight up to 12 for $targetH o'clock."
                targetM == 15 -> "Great hour! For $targetH 15, also called quarter past $targetH, glide the star hand to 3."
                targetM == 30 -> "Great hour! For $targetH 30, also called half past $targetH, glide the star hand halfway down to 6."
                targetM == 45 -> "Great hour! For $targetH 45, also called quarter to $nextTargetH, glide the star hand to 9 as it heads toward $nextTargetH."
                quest.stage == SkillStage.STAGE_5_EXACT_MINUTES ->
                    "The short arrow is right in $targetH's yard! Count by fives, then tiny minute ticks to $targetM."
                else -> "The short arrow is right in $targetH's yard! Now let's count by fives to $targetM minutes."
            }
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Hour is spot on! Check the Star hand.",
                spokenHint = minuteTip,
                highlightHourZone = targetH,
                highlightMinuteArcTo = if (targetM > 0) targetM else null,
                highlightDestinationHour = if (targetM == 45) nextTargetH else null,
                misconceptionTag = MisconceptionTag.MINUTE_OFF
            )
        }

        if (currentM == targetM) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Star hand is right! Check the short arrow.",
                spokenHint = "Your star hand is spot on! Now guide the short arrow into $targetH's yard.",
                highlightHourZone = targetH,
                misconceptionTag = MisconceptionTag.HOUR_OFF
            )
        }

        return DiagnosticFeedback(
            isCorrect = false,
            headline = "Let's check $targetH's yard together!",
            spokenHint = "Nice try! Put the short arrow in $targetH's yard and point the star hand for ${bilingualSpokenTime(quest.targetTotalMinutes, use24Hour = use24Hour)}.",
            highlightHourZone = targetH,
            highlightMinuteArcTo = if (targetM > 0) targetM else null,
            highlightDestinationHour = if (targetM == 45) nextTargetH else null,
            misconceptionTag = MisconceptionTag.HOUR_OFF
        )
    }

    fun evaluateReadClockQuest(
        guessedHour12: Int,
        guessedMinute: Int,
        quest: StoryQuest,
        use24Hour: Boolean = false,
        guessedHour24: Int? = null
    ): DiagnosticFeedback {
        val targetH = hour12(quest.targetTotalMinutes)
        val targetH24 = hour24(quest.targetTotalMinutes)
        val targetM = if (quest.stage == SkillStage.STAGE_1_HOURS) 0 else minute(quest.targetTotalMinutes)
        val effectiveGuessedM = if (quest.stage == SkillStage.STAGE_1_HOURS) 0 else guessedMinute
        val effectiveGuessedH12 = if (use24Hour && guessedHour24 != null) {
            val h = guessedHour24 % 12
            if (h == 0) 12 else h
        } else {
            guessedHour12
        }
        val nextTargetH = if (targetH == 12) 1 else targetH + 1

        val hourMatches = if (use24Hour && guessedHour24 != null) {
            guessedHour24 == targetH24 || effectiveGuessedH12 == targetH
        } else {
            effectiveGuessedH12 == targetH
        }

        if (hourMatches && effectiveGuessedM == targetM) {
            val spoken = bilingualSpokenTime(
                quest.targetTotalMinutes,
                hourOnlyMode = quest.stage == SkillStage.STAGE_1_HOURS,
                use24Hour = use24Hour
            )
            return DiagnosticFeedback(
                isCorrect = true,
                headline = quest.celebrationText,
                spokenHint = "Yay! ${quest.celebrationText} The clock says $spoken!"
            )
        }

        if (quest.stage != SkillStage.STAGE_1_HOURS && targetM == 45 && effectiveGuessedM == 45 && effectiveGuessedH12 == nextTargetH) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "$targetH:45 = Quarter to $nextTargetH!",
                spokenHint = "So close! The star hand at 9 is driving up to $nextTargetH, so it's quarter to $nextTargetH—but the short arrow is still inside $targetH's yard, so it's $targetH 45!",
                highlightHourZone = targetH,
                highlightDestinationHour = nextTargetH,
                misconceptionTag = MisconceptionTag.QUARTER_TO_TRAP
            )
        }

        if (quest.stage != SkillStage.STAGE_1_HOURS && effectiveGuessedM == targetM && effectiveGuessedH12 == nextTargetH && targetM >= 40) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Check $targetH's yard!",
                spokenHint = "Tricky one! Look at the short arrow—it hasn't crossed $nextTargetH yet, so it's still $targetH!",
                highlightHourZone = targetH,
                misconceptionTag = MisconceptionTag.HOUR_ZONE_OVERSHOOT
            )
        }

        if (quest.stage != SkillStage.STAGE_1_HOURS &&
            effectiveGuessedH12 == targetH &&
            effectiveGuessedM in 1..11 &&
            effectiveGuessedM * 5 == targetM
        ) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Numbers count by 5s for minutes!",
                spokenHint = "Great eye spotting the $effectiveGuessedM! Each big number means 5 minutes for the long star hand—count by fives to $targetM!",
                highlightHourZone = targetH,
                highlightMinuteArcTo = targetM,
                misconceptionTag = MisconceptionTag.LITERAL_MINUTE_NUMERAL
            )
        }

        if (quest.stage != SkillStage.STAGE_1_HOURS) {
            val guessedHourAsMin = (effectiveGuessedH12 % 12) * 5
            val targetHourAsMin = (targetH % 12) * 5
            if (circularMinuteDistance(guessedHourAsMin, targetM) <= 5 &&
                circularMinuteDistance(effectiveGuessedM, targetHourAsMin) <= 5 &&
                effectiveGuessedH12 != targetH
            ) {
                return DiagnosticFeedback(
                    isCorrect = false,
                    headline = "Short arrow = Hour, Star = Minutes!",
                    spokenHint = "Good try! Read the short arrow first for the hour $targetH, then the long star hand for the minutes.",
                    highlightHourZone = targetH,
                    highlightMinuteArcTo = if (targetM > 0) targetM else null,
                    misconceptionTag = MisconceptionTag.HAND_SWAP
                )
            }
        }

        if (effectiveGuessedH12 == targetH) {
            val minuteCoach = when (quest.stage) {
                SkillStage.STAGE_1_HOURS -> "Check the short arrow—it points right at $targetH o'clock!"
                SkillStage.STAGE_2_HALF_HOURS -> when (targetM) {
                    30 -> "You got hour $targetH! The star hand points straight down to 6—that's $targetH 30, half past $targetH."
                    else -> "You got hour $targetH! The star hand points straight up to 12—that's $targetH o'clock."
                }
                SkillStage.STAGE_3_QUARTERS -> when (targetM) {
                    15 -> "You got hour $targetH! The star hand is on 3—that's $targetH 15, quarter past $targetH."
                    30 -> "You got hour $targetH! The star hand is on 6—that's $targetH 30, half past $targetH."
                    45 -> "You got hour $targetH! The star hand is on 9—that's $targetH 45, quarter to $nextTargetH."
                    else -> "You got hour $targetH! The star hand is on 12—that's $targetH o'clock."
                }
                SkillStage.STAGE_4_FIVE_MINUTES ->
                    "You got the hour $targetH! Now count by fives around to where the long star hand points."
                SkillStage.STAGE_5_EXACT_MINUTES ->
                    "You got the hour $targetH! Count by fives, then add the tiny minute ticks to the long star hand."
            }
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Right hour! Check the Star hand.",
                spokenHint = minuteCoach,
                highlightHourZone = targetH,
                highlightMinuteArcTo = if (targetM > 0) targetM else null,
                highlightDestinationHour = if (targetM == 45) nextTargetH else null,
                misconceptionTag = MisconceptionTag.MINUTE_OFF
            )
        }

        return DiagnosticFeedback(
            isCorrect = false,
            headline = "Look at the glowing hour yard!",
            spokenHint = "Look closely at the short arrow—it's resting inside $targetH's yard!",
            highlightHourZone = targetH,
            misconceptionTag = MisconceptionTag.HOUR_OFF
        )
    }

    /**
     * E4 Concrete Elapsed Time ("Time-Jump") evaluator.
     * Evaluates signed NET clockwise displacement across 12:00 noon & midnight wraps—
     * rejecting backward "-11h30m" cheats while celebrating overshoot-then-correct fixes.
     */
    fun evaluateAdjustClockQuest(
        accumulatedDeltaMinutes: Float,
        quest: StoryQuest,
        use24Hour: Boolean = false
    ): DiagnosticFeedback {
        val targetDelta = quest.targetDeltaMinutes
        val netMoved = accumulatedDeltaMinutes.roundToInt()
        val tolerance = if (quest.stage.snapMinutes <= 5) 0 else 2

        if (abs(netMoved - targetDelta) <= tolerance && netMoved > 0) {
            val endSpoken = bilingualSpokenTime(quest.targetTotalMinutes, use24Hour = use24Hour)
            return DiagnosticFeedback(
                isCorrect = true,
                headline = quest.celebrationText,
                spokenHint = "Hoo-hoo! ${quest.celebrationText} $targetDelta minutes forward brings us to $endSpoken!"
            )
        }

        val targetH = hour12(quest.targetTotalMinutes)
        val targetM = minute(quest.targetTotalMinutes)

        if (netMoved <= 0) {
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Spin forward clockwise +$targetDelta min!",
                spokenHint = "Oops, the clock went backward! Spin the star hand forward clockwise along the glowing slice for $targetDelta minutes!",
                highlightHourZone = targetH,
                highlightMinuteArcTo = if (targetM > 0) targetM else null,
                misconceptionTag = MisconceptionTag.MINUTE_OFF
            )
        }

        if (netMoved < targetDelta) {
            val remaining = targetDelta - netMoved
            return DiagnosticFeedback(
                isCorrect = false,
                headline = "Keep going! $remaining more min forward.",
                spokenHint = "Great start! Keep gliding forward $remaining more minutes to fill the glowing time slice!",
                highlightHourZone = targetH,
                highlightMinuteArcTo = if (targetM > 0) targetM else null,
                misconceptionTag = MisconceptionTag.MINUTE_OFF
            )
        }

        val extra = netMoved - targetDelta
        return DiagnosticFeedback(
            isCorrect = false,
            headline = "A tiny bit past! Slide back $extra min.",
            spokenHint = "So close! You went $extra minutes past the glowing time slice—gently slide back to the end of the slice!",
            highlightHourZone = targetH,
            highlightMinuteArcTo = if (targetM > 0) targetM else null,
            misconceptionTag = MisconceptionTag.MINUTE_OFF
        )
    }
}

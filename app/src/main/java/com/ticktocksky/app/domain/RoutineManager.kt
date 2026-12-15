package com.ticktocksky.app.domain

import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestSource
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.model.StoryQuest
import kotlin.math.abs

/**
 * Pure-Kotlin Offline Family Routines ("My Day with Pip") Manager (E5).
 *
 * Enforces QA & PO guardrails:
 * - Up to 6 custom household anchors per child profile.
 * - <= 24-char trimmed labels (rejects blank labels).
 * - Unicode emoji sanitizer for clean offline TTS pronunciation.
 * - Stage-aligned time snapping so e.g. 7:35 works smoothly in Stages 1–5.
 */
object RoutineManager {

    const val MAX_ROUTINES = 6
    const val MAX_LABEL_LENGTH = 24

    val PRESET_EMOJIS = listOf("🚌", "🥞", "📖", "🌙", "⚽", "🎵", "🍲", "🛁")

    fun sanitizeLabel(raw: String): String =
        raw.trim().replace(Regex("\\s+"), " ").take(MAX_LABEL_LENGTH)

    /**
     * Strips Unicode emoji, symbols, variation selectors & ZWJ so offline TTS reads clean words.
     */
    fun sanitizeForTts(raw: String): String {
        val sb = StringBuilder(raw.length)
        var i = 0
        while (i < raw.length) {
            val cp = raw.codePointAt(i)
            val charCount = Character.charCount(cp)
            val type = Character.getType(cp)
            val isEmojiOrSymbol = type == Character.OTHER_SYMBOL.toInt() ||
                type == Character.MODIFIER_SYMBOL.toInt() ||
                cp == 0xFE0F || cp == 0xFE0E || cp == 0x200D ||
                cp in 0x1F000..0x1FAFF ||
                cp in 0x2600..0x27BF
            if (!isEmojiOrSymbol) {
                sb.appendCodePoint(cp)
            }
            i += charCount
        }
        return sb.toString().replace(Regex("\\s+"), " ").trim()
    }

    fun addRoutine(
        profile: ChildProfile,
        rawLabel: String,
        emoji: String,
        hour24: Int,
        minute: Int
    ): ChildProfile {
        if (profile.customRoutines.size >= MAX_ROUTINES) return profile
        val cleanLabel = sanitizeLabel(rawLabel)
        if (cleanLabel.isBlank()) return profile
        val safeEmoji = emoji.ifBlank { "⭐" }
        val totalMinutes = ((hour24.coerceIn(0, 23) * 60) + minute.coerceIn(0, 59)) % 1440
        val existingIds = profile.customRoutines.map { it.id }.toSet()
        var idx = profile.customRoutines.size + 1
        while ("routine_$idx" in existingIds) idx++
        val routine = CustomRoutine(
            id = "routine_$idx",
            label = cleanLabel,
            emoji = safeEmoji,
            totalMinutes = totalMinutes
        )
        return profile.copy(customRoutines = profile.customRoutines + routine)
    }

    fun deleteRoutine(profile: ChildProfile, routineId: String): ChildProfile {
        return profile.copy(
            customRoutines = profile.customRoutines.filterNot { it.id == routineId },
            completedQuestIds = profile.completedQuestIds - questIdFor(routineId)
        )
    }

    fun questIdFor(routineId: String): String = "custom_$routineId"

    /**
     * Converts a parent-created [CustomRoutine] into a stage-aligned Pip StoryQuest.
     */
    fun toStageQuest(
        routine: CustomRoutine,
        stage: SkillStage,
        use24Hour: Boolean = false
    ): StoryQuest {
        val target = ClockMath.snapMinutesForStage(routine.totalMinutes.toFloat(), stage)
        val offset = when (stage) {
            SkillStage.STAGE_1_HOURS -> -120f
            SkillStage.STAGE_2_HALF_HOURS -> -60f
            SkillStage.STAGE_3_QUARTERS -> -30f
            SkillStage.STAGE_4_FIVE_MINUTES -> -20f
            SkillStage.STAGE_5_EXACT_MINUTES -> -10f
        }
        var start = ClockMath.snapMinutesForStage(target + offset, stage)
        if ((ClockMath.discreteTotalMinutes(start) % 720) == (ClockMath.discreteTotalMinutes(target) % 720)) {
            start = ClockMath.normalizeMinutes(target + 120f)
        }
        val digital = ClockMath.formatDigital(target, stage, use24Hour = use24Hour)

        val prompt = if (!stage.showMinuteHand) {
            "Set ${ClockMath.hour12(target)} o'clock for ${routine.label}!"
        } else {
            "Set $digital for ${routine.label}!"
        }
        return StoryQuest(
            id = questIdFor(routine.id),
            stage = stage,
            type = QuestType.SET_CLOCK,
            targetTotalMinutes = target,
            startTotalMinutes = start,
            title = routine.label,
            prompt = prompt,
            spokenPrompt = spokenPrompt(routine.label, target, stage, use24Hour),
            celebrationText = "${routine.label} ready!",
            emoji = routine.emoji,
            source = QuestSource.CUSTOM_ROUTINE
        )
    }

    internal fun spokenPrompt(label: String, target: Float, stage: SkillStage, use24Hour: Boolean): String {
        val ttsLabel = sanitizeForTts(label).ifBlank { "family time" }
        val spoken = ClockMath.spokenTime(target, hourOnlyMode = !stage.showMinuteHand, use24Hour = use24Hour)
        return if (ttsLabel.split(' ').size <= 3 && ttsLabel.all { it.isLetterOrDigit() || it in " '-" }) {
            "$ttsLabel! Set the clock to $spoken."
        } else {
            "Set the clock to $spoken."
        }
    }

    /**
     * Finds a matching household routine when a child spins near it in Explore mode.
     */
    fun matchingRoutineForExplore(
        routines: List<CustomRoutine>,
        totalMinutes: Float,
        stage: SkillStage
    ): CustomRoutine? {
        val currentDiscrete = ClockMath.discreteTotalMinutes(totalMinutes)
        val tolerance = if (stage == SkillStage.STAGE_1_HOURS) 29 else 4
        return routines.firstOrNull { r ->
            val snapped = ClockMath.discreteTotalMinutes(
                ClockMath.snapMinutesForStage(r.totalMinutes.toFloat(), stage)
            )
            val diff = abs(ClockMath.shortestMinuteDelta(currentDiscrete.toFloat(), snapped.toFloat()))
            diff <= tolerance
        }
    }
}

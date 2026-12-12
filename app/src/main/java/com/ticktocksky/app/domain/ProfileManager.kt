package com.ticktocksky.app.domain

import com.ticktocksky.app.model.MisconceptionTag
import com.ticktocksky.app.model.SkillStage

data class StageInsight(
    val stage: SkillStage,
    val attempts: Int,
    val firstTryPercent: Int?,
    val hasNoPeekStar: Boolean
)

data class TrapInsight(
    val tag: MisconceptionTag,
    val missCount: Int
)

data class ParentInsightsSummary(
    val stageInsights: List<StageInsight>,
    val topTraps: List<TrapInsight>,
    val totalPracticedDays: Int
)

/**
 * Pure-Kotlin Offline Multi-Child Profile Manager & Parent Insights Aggregator (E6).
 * Enforces 1..4 profiles, last-profile deletion guard, and clean per-child isolation.
 */
object ProfileManager {

    val AVATARS = listOf(
        "owl" to "🦉",
        "fox" to "🦊",
        "bear" to "🐻",
        "bunny" to "🐰"
    )

    fun avatarEmoji(avatarId: String): String =
        AVATARS.firstOrNull { it.first == avatarId }?.second ?: "🦉"

    fun addProfile(
        schema: ProgressSchemaV2,
        rawName: String,
        avatarId: String = AVATARS[schema.profiles.size % AVATARS.size].first
    ): ProgressSchemaV2 {
        if (schema.profiles.size >= ProgressSchemaV2.MAX_PROFILES) return schema
        val trimmed = rawName.trim().take(18).ifBlank { "Child ${schema.profiles.size + 1}" }
        val existingIds = schema.profiles.map { it.id }.toSet()
        var idx = schema.profiles.size + 1
        while ("profile_$idx" in existingIds) idx++
        val newProfile = ChildProfile(
            id = "profile_$idx",
            name = trimmed,
            avatarId = avatarId
        )
        return schema.copy(
            activeProfileId = newProfile.id,
            profiles = schema.profiles + newProfile
        )
    }

    fun switchProfile(schema: ProgressSchemaV2, profileId: String): ProgressSchemaV2 {
        if (schema.profiles.none { it.id == profileId }) return schema
        return schema.copy(activeProfileId = profileId)
    }

    fun deleteProfile(schema: ProgressSchemaV2, profileId: String): ProgressSchemaV2 {
        // Strict guard: NEVER delete the last remaining profile!
        if (schema.profiles.size <= 1) return schema
        val remaining = schema.profiles.filterNot { it.id == profileId }
        if (remaining.isEmpty()) return schema
        val nextActiveId = if (schema.activeProfileId == profileId) remaining.first().id else schema.activeProfileId
        return schema.copy(activeProfileId = nextActiveId, profiles = remaining)
    }

    fun stageStatsKey(stage: SkillStage): String = "stage_${stage.number}"
    fun trapStatsKey(tag: MisconceptionTag): String = "trap_${tag.name}"

    fun recordAttemptResult(
        stats: Map<String, AttemptStats>,
        stage: SkillStage,
        isCorrect: Boolean,
        isFirstTry: Boolean,
        misconceptionTag: MisconceptionTag?
    ): Map<String, AttemptStats> {
        val mutable = stats.toMutableMap()
        if (isCorrect) {
            val sKey = stageStatsKey(stage)
            val prev = mutable[sKey] ?: AttemptStats()
            mutable[sKey] = prev.copy(
                attempts = prev.attempts + 1,
                firstTryCorrect = prev.firstTryCorrect + if (isFirstTry) 1 else 0
            )
        } else if (misconceptionTag != null) {
            val tKey = trapStatsKey(misconceptionTag)
            val prev = mutable[tKey] ?: AttemptStats()
            mutable[tKey] = prev.copy(
                attempts = prev.attempts + 1,
                misses = prev.misses + 1
            )
        }
        return mutable.toMap()
    }

    fun computeInsights(profile: ChildProfile): ParentInsightsSummary {
        val stageInsights = SkillStage.entries.map { stage ->
            val s = profile.misconceptionStats[stageStatsKey(stage)]
            val pct = if (s != null && s.attempts > 0) {
                ((s.firstTryCorrect * 100f) / s.attempts).toInt().coerceIn(0, 100)
            } else null
            StageInsight(
                stage = stage,
                attempts = s?.attempts ?: 0,
                firstTryPercent = pct,
                hasNoPeekStar = stage.number in profile.noPeekStages
            )
        }

        val topTraps = MisconceptionTag.entries.mapNotNull { tag ->
            val misses = profile.misconceptionStats[trapStatsKey(tag)]?.misses ?: 0
            if (misses > 0) TrapInsight(tag, misses) else null
        }.sortedByDescending { it.missCount }.take(3)

        return ParentInsightsSummary(
            stageInsights = stageInsights,
            topTraps = topTraps,
            totalPracticedDays = profile.practicedEpochDays.size
        )
    }
}

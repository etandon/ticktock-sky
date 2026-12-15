package com.ticktocksky.app.domain

import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.SkillStage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * Pure-Kotlin v2 offline persistence schema (zero android.* imports, zero reflection, R8-immune).
 * Designed once in Sprint 1 so Sprint 2 (procedural quests, mistake review, multi-profiles,
 * real-world dials, 24h mode, firefly jar) and Sprint 3 (custom routines, elapsed time)
 * plug in with zero further storage migrations.
 */
data class ProgressSchemaV2(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val activeProfileId: String = DEFAULT_PROFILE_ID,
    val profiles: List<ChildProfile> = listOf(ChildProfile()),
    val settings: AppSettings = AppSettings()
) {
    fun activeProfile(): ChildProfile =
        profiles.firstOrNull { it.id == activeProfileId } ?: profiles.firstOrNull() ?: ChildProfile()

    fun updateActiveProfile(transform: (ChildProfile) -> ChildProfile): ProgressSchemaV2 {
        val current = activeProfile()
        val updated = transform(current)
        val newList = if (profiles.any { it.id == current.id }) {
            profiles.map { if (it.id == current.id) updated else it }
        } else {
            listOf(updated)
        }
        return copy(activeProfileId = updated.id, profiles = newList)
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 2
        const val DEFAULT_PROFILE_ID = "profile_1"
        const val DEFAULT_PROFILE_NAME = "Profile 1"
        const val MAX_PROFILES = 4
    }
}

data class ChildProfile(
    val id: String = ProgressSchemaV2.DEFAULT_PROFILE_ID,
    val name: String = ProgressSchemaV2.DEFAULT_PROFILE_NAME,
    val avatarId: String = "owl",
    val activeStageNumber: Int = SkillStage.STAGE_1_HOURS.number,
    val totalStars: Int = 0,
    val completedQuestIds: Set<String> = emptySet(),
    val firstTrySolvedByStage: Map<Int, Int> = emptyMap(),
    val noPeekStages: Set<Int> = emptySet(),
    val selectedHatId: String = PipHat.NIGHTCAP.id,
    val selectedThemeId: String = ClockTheme.CLASSIC_WOOD.id,
    val selectedDialStyleId: String = "arabic",
    val selectedChimePackId: String = ChimePack.MARIMBA.id,
    val misconceptionStats: Map<String, AttemptStats> = emptyMap(),
    val mistakeQueue: List<MistakeEntry> = emptyList(),
    val proceduralSolvedSinceStar: Int = 0,
    val customRoutines: List<CustomRoutine> = emptyList(),
    val practicedEpochDays: Set<Long> = emptySet()
) {
    val activeStage: SkillStage get() = SkillStage.fromNumber(activeStageNumber)
    val selectedHat: PipHat get() = PipHat.fromId(selectedHatId)
    val selectedTheme: ClockTheme get() = ClockTheme.fromId(selectedThemeId)
    val selectedChimePack: ChimePack get() = ChimePack.fromId(selectedChimePackId)
}

data class AttemptStats(
    val attempts: Int = 0,
    val firstTryCorrect: Int = 0,
    val misses: Int = 0
)

data class MistakeEntry(
    val targetTotalMinutes: Float,
    val stageNumber: Int,
    val questTypeName: String,
    val misconceptionTag: String,
    val cooldownRemaining: Int = 2,
    val retryAttempts: Int = 0
)

data class CustomRoutine(
    val id: String,
    val label: String,
    val emoji: String = "⭐",
    val totalMinutes: Int
)

data class AppSettings(
    val showMagicPeekDefault: Boolean = true,
    val showDigitalBridge: Boolean = true,
    val voiceEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val stageLockedByParent: Boolean = false,
    val use24HourFormat: Boolean = false,
    val pipVoice: PipVoice = PipVoice.ESHAN
)

/**
 * Pure-Kotlin persistence port enabling fast JVM unit tests and zero-loss v1 -> v2 migration.
 */
interface ProgressRepository {
    fun load(): ProgressSchemaV2
    fun save(schema: ProgressSchemaV2)
    fun resetActiveProfilePreservingSettings(): ProgressSchemaV2
}

/**
 * Pure-Kotlin audio/TTS port enabling deterministic JVM unit testing of ViewModel flows.
 */
interface SoundPort {
    var pipVoice: PipVoice
    var voiceEnabled: Boolean
    var soundEffectsEnabled: Boolean
    var chimePack: ChimePack
    val isTtsAvailable: Boolean
    val canPreviewVoice: Boolean
        get() = isTtsAvailable
    val speechStatus: Flow<SpeechStatus>
        get() = flowOf(if (isTtsAvailable) SpeechStatus.READY else SpeechStatus.UNAVAILABLE)

    fun speak(text: String)
    fun speak(text: String, kind: SpeechKind) = speak(text)
    fun stopSpeaking()
    fun playWoodenTick(accent: Boolean = false)
    fun playNumberChime(hourNumber: Int)
    fun playCelebration()
    fun playGentleNudge()
    fun playOwlHoot()
    fun release()
}

/**
 * Pure-Kotlin time provider port (injectable for deterministic midnight/DST/epochDay testing).
 */
interface ClockTimeProvider {
    fun currentMinutesOfDay(): Float
    fun currentEpochDay(): Long
}

object SystemClockTimeProvider : ClockTimeProvider {
    override fun currentMinutesOfDay(): Float {
        val now = java.time.LocalTime.now()
        return now.hour * 60f + now.minute + now.second / 60f
    }

    override fun currentEpochDay(): Long = java.time.LocalDate.now().toEpochDay()
}

package com.ticktocksky.app.data

import android.content.Context
import android.content.SharedPreferences
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.SkillStage

data class PersistedProgress(
    val activeStage: SkillStage = SkillStage.STAGE_1_HOURS,
    val totalStars: Int = 0,
    val completedQuestIds: Set<String> = emptySet(),
    val selectedHat: PipHat = PipHat.NIGHTCAP,
    val selectedTheme: ClockTheme = ClockTheme.CLASSIC_WOOD,
    val selectedChimePack: ChimePack = ChimePack.MARIMBA,
    val showMagicPeekDefault: Boolean = true,
    val showDigitalBridge: Boolean = true,
    val voiceEnabled: Boolean = true,
    val soundEffectsEnabled: Boolean = true,
    val stageLockedByParent: Boolean = false
)

/**
 * 100% offline SharedPreferences storage. Zero accounts, zero cloud, zero tracking.
 */
class ProgressStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): PersistedProgress {
        val completed = prefs.getStringSet(KEY_COMPLETED_QUESTS, emptySet())?.toSet() ?: emptySet()
        return PersistedProgress(
            activeStage = SkillStage.fromNumber(prefs.getInt(KEY_ACTIVE_STAGE, 1)),
            totalStars = prefs.getInt(KEY_TOTAL_STARS, 0),
            completedQuestIds = completed,
            selectedHat = PipHat.fromId(prefs.getString(KEY_HAT, PipHat.NIGHTCAP.id)),
            selectedTheme = ClockTheme.fromId(prefs.getString(KEY_THEME, ClockTheme.CLASSIC_WOOD.id)),
            selectedChimePack = ChimePack.fromId(prefs.getString(KEY_CHIME, ChimePack.MARIMBA.id)),
            showMagicPeekDefault = prefs.getBoolean(KEY_MAGIC_PEEK, true),
            showDigitalBridge = prefs.getBoolean(KEY_DIGITAL_BRIDGE, true),
            voiceEnabled = prefs.getBoolean(KEY_VOICE_ENABLED, true),
            soundEffectsEnabled = prefs.getBoolean(KEY_SFX_ENABLED, true),
            stageLockedByParent = prefs.getBoolean(KEY_STAGE_LOCKED, false)
        )
    }

    fun save(progress: PersistedProgress) {
        prefs.edit()
            .putInt(KEY_ACTIVE_STAGE, progress.activeStage.number)
            .putInt(KEY_TOTAL_STARS, progress.totalStars)
            .putStringSet(KEY_COMPLETED_QUESTS, progress.completedQuestIds)
            .putString(KEY_HAT, progress.selectedHat.id)
            .putString(KEY_THEME, progress.selectedTheme.id)
            .putString(KEY_CHIME, progress.selectedChimePack.id)
            .putBoolean(KEY_MAGIC_PEEK, progress.showMagicPeekDefault)
            .putBoolean(KEY_DIGITAL_BRIDGE, progress.showDigitalBridge)
            .putBoolean(KEY_VOICE_ENABLED, progress.voiceEnabled)
            .putBoolean(KEY_SFX_ENABLED, progress.soundEffectsEnabled)
            .putBoolean(KEY_STAGE_LOCKED, progress.stageLockedByParent)
            .apply()
    }

    fun reset() {
        prefs.edit().clear().apply()
    }

    companion object {
        private const val PREFS_NAME = "ticktock_sky_progress_v1"
        private const val KEY_ACTIVE_STAGE = "active_stage"
        private const val KEY_TOTAL_STARS = "total_stars"
        private const val KEY_COMPLETED_QUESTS = "completed_quests"
        private const val KEY_HAT = "selected_hat"
        private const val KEY_THEME = "selected_theme"
        private const val KEY_CHIME = "selected_chime"
        private const val KEY_MAGIC_PEEK = "magic_peek"
        private const val KEY_DIGITAL_BRIDGE = "digital_bridge"
        private const val KEY_VOICE_ENABLED = "voice_enabled"
        private const val KEY_SFX_ENABLED = "sfx_enabled"
        private const val KEY_STAGE_LOCKED = "stage_locked"
    }
}

package com.ticktocksky.app.data

import android.content.Context
import android.content.SharedPreferences
import com.ticktocksky.app.domain.AppSettings
import com.ticktocksky.app.domain.AttemptStats
import com.ticktocksky.app.domain.ChildProfile
import com.ticktocksky.app.domain.CustomRoutine
import com.ticktocksky.app.domain.MistakeEntry
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProgressRepository
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.SkillStage
import java.io.File

/**
 * Zero-dependency, R8-immune, pure-Kotlin RFC-8259 JSON codec for [ProgressSchemaV2].
 * Ignores unknown future keys cleanly for forward compatibility and adds 0 KB external deps.
 */
object ProgressJsonCodec {

    fun encode(schema: ProgressSchemaV2): String = buildString {
        append("{")
        append("\"schemaVersion\":").append(schema.schemaVersion).append(",")
        append("\"activeProfileId\":").append(jsonString(schema.activeProfileId)).append(",")
        append("\"profiles\":[")
        schema.profiles.forEachIndexed { idx, p ->
            if (idx > 0) append(",")
            appendProfile(p)
        }
        append("],\"settings\":")
        appendSettings(schema.settings)
        append("}")
    }

    private fun StringBuilder.appendProfile(p: ChildProfile) {
        append("{")
        append("\"id\":").append(jsonString(p.id)).append(",")
        append("\"name\":").append(jsonString(p.name)).append(",")
        append("\"avatarId\":").append(jsonString(p.avatarId)).append(",")
        append("\"activeStageNumber\":").append(p.activeStageNumber).append(",")
        append("\"totalStars\":").append(p.totalStars).append(",")
        append("\"completedQuestIds\":[")
        p.completedQuestIds.forEachIndexed { i, id ->
            if (i > 0) append(",")
            append(jsonString(id))
        }
        append("],\"firstTrySolvedByStage\":{")
        p.firstTrySolvedByStage.entries.forEachIndexed { i, (k, v) ->
            if (i > 0) append(",")
            append(jsonString(k.toString())).append(":").append(v)
        }
        append("},\"noPeekStages\":[")
        p.noPeekStages.forEachIndexed { i, s ->
            if (i > 0) append(",")
            append(s)
        }
        append("],\"selectedHatId\":").append(jsonString(p.selectedHatId)).append(",")
        append("\"selectedThemeId\":").append(jsonString(p.selectedThemeId)).append(",")
        append("\"selectedDialStyleId\":").append(jsonString(p.selectedDialStyleId)).append(",")
        append("\"selectedChimePackId\":").append(jsonString(p.selectedChimePackId)).append(",")
        append("\"misconceptionStats\":{")
        p.misconceptionStats.entries.forEachIndexed { i, (k, v) ->
            if (i > 0) append(",")
            append(jsonString(k)).append(":{\"attempts\":").append(v.attempts)
                .append(",\"firstTryCorrect\":").append(v.firstTryCorrect)
                .append(",\"misses\":").append(v.misses).append("}")
        }
        append("},\"mistakeQueue\":[")
        p.mistakeQueue.forEachIndexed { i, m ->
            if (i > 0) append(",")
            append("{\"targetTotalMinutes\":").append(m.targetTotalMinutes)
                .append(",\"stageNumber\":").append(m.stageNumber)
                .append(",\"questTypeName\":").append(jsonString(m.questTypeName))
                .append(",\"misconceptionTag\":").append(jsonString(m.misconceptionTag))
                .append(",\"cooldownRemaining\":").append(m.cooldownRemaining)
                .append(",\"retryAttempts\":").append(m.retryAttempts).append("}")
        }
        append("],\"proceduralSolvedSinceStar\":").append(p.proceduralSolvedSinceStar).append(",")
        append("\"customRoutines\":[")
        p.customRoutines.forEachIndexed { i, r ->
            if (i > 0) append(",")
            append("{\"id\":").append(jsonString(r.id))
                .append(",\"label\":").append(jsonString(r.label))
                .append(",\"emoji\":").append(jsonString(r.emoji))
                .append(",\"totalMinutes\":").append(r.totalMinutes).append("}")
        }
        append("],\"practicedEpochDays\":[")
        p.practicedEpochDays.forEachIndexed { i, d ->
            if (i > 0) append(",")
            append(d)
        }
        append("]}")
    }

    private fun StringBuilder.appendSettings(s: AppSettings) {
        append("{")
        append("\"showMagicPeekDefault\":").append(s.showMagicPeekDefault).append(",")
        append("\"showDigitalBridge\":").append(s.showDigitalBridge).append(",")
        append("\"pipVoice\":").append(jsonString(s.pipVoice.folder)).append(",")
        append("\"voiceEnabled\":").append(s.voiceEnabled).append(",")
        append("\"soundEffectsEnabled\":").append(s.soundEffectsEnabled).append(",")
        append("\"stageLockedByParent\":").append(s.stageLockedByParent).append(",")
        append("\"use24HourFormat\":").append(s.use24HourFormat)
        append("}")
    }

    private fun jsonString(value: String): String = buildString {
        append('"')
        for (ch in value) {
            when (ch) {
                '\\' -> append("\\\\")
                '"' -> append("\\\"")
                '\b' -> append("\\b")
                '\u000C' -> append("\\f")
                '\n' -> append("\\n")
                '\r' -> append("\\r")
                '\t' -> append("\\t")
                else -> if (ch.code < 0x20) {
                    append("\\u").append(ch.code.toString(16).padStart(4, '0'))
                } else {
                    append(ch)
                }
            }
        }
        append('"')
    }

    @Suppress("UNCHECKED_CAST")
    fun decode(raw: String): ProgressSchemaV2 {
        val root = MiniJsonParser(raw).parseValue() as? Map<String, Any?>
            ?: throw IllegalArgumentException("Expected JSON object")

        val schemaVersion = (root["schemaVersion"] as? Number)?.toInt()
            ?: ProgressSchemaV2.CURRENT_SCHEMA_VERSION
        val activeProfileId = root["activeProfileId"] as? String
            ?: ProgressSchemaV2.DEFAULT_PROFILE_ID

        val rawProfiles = (root["profiles"] as? List<Any?>).orEmpty()
        val profiles = rawProfiles.mapNotNull { item ->
            (item as? Map<String, Any?>)?.let { decodeProfile(it) }
        }.ifEmpty { listOf(ChildProfile()) }

        val settingsObj = root["settings"] as? Map<String, Any?>
        val settings = if (settingsObj != null) decodeSettings(settingsObj) else AppSettings()

        return ProgressSchemaV2(
            schemaVersion = schemaVersion,
            activeProfileId = activeProfileId,
            profiles = profiles,
            settings = settings
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun decodeProfile(obj: Map<String, Any?>): ChildProfile {
        val completed = (obj["completedQuestIds"] as? List<Any?>)
            ?.mapNotNull { it as? String }?.toSet() ?: emptySet()

        val firstTryMap = (obj["firstTrySolvedByStage"] as? Map<String, Any?>)
            ?.mapNotNull { (k, v) ->
                val stageNum = k.toIntOrNull()
                val count = (v as? Number)?.toInt()
                if (stageNum != null && count != null) stageNum to count else null
            }?.toMap() ?: emptyMap()

        val noPeek = (obj["noPeekStages"] as? List<Any?>)
            ?.mapNotNull { (it as? Number)?.toInt() }?.toSet() ?: emptySet()

        val misconceptionMap = (obj["misconceptionStats"] as? Map<String, Any?>)
            ?.mapNotNull { (k, v) ->
                val m = v as? Map<String, Any?> ?: return@mapNotNull null
                k to AttemptStats(
                    attempts = (m["attempts"] as? Number)?.toInt() ?: 0,
                    firstTryCorrect = (m["firstTryCorrect"] as? Number)?.toInt() ?: 0,
                    misses = (m["misses"] as? Number)?.toInt() ?: 0
                )
            }?.toMap() ?: emptyMap()

        val mistakeQueue = (obj["mistakeQueue"] as? List<Any?>)?.mapNotNull { item ->
            val m = item as? Map<String, Any?> ?: return@mapNotNull null
            MistakeEntry(
                targetTotalMinutes = (m["targetTotalMinutes"] as? Number)?.toFloat() ?: return@mapNotNull null,
                stageNumber = (m["stageNumber"] as? Number)?.toInt() ?: 1,
                questTypeName = m["questTypeName"] as? String ?: "SET_CLOCK",
                misconceptionTag = m["misconceptionTag"] as? String ?: "HOUR_OFF",
                cooldownRemaining = (m["cooldownRemaining"] as? Number)?.toInt() ?: 2,
                retryAttempts = (m["retryAttempts"] as? Number)?.toInt() ?: 0
            )
        } ?: emptyList()

        val routines = (obj["customRoutines"] as? List<Any?>)?.mapNotNull { item ->
            val r = item as? Map<String, Any?> ?: return@mapNotNull null
            val id = r["id"] as? String ?: return@mapNotNull null
            val label = r["label"] as? String ?: return@mapNotNull null
            val mins = (r["totalMinutes"] as? Number)?.toInt() ?: return@mapNotNull null
            CustomRoutine(
                id = id,
                label = label,
                emoji = r["emoji"] as? String ?: "⭐",
                totalMinutes = mins
            )
        } ?: emptyList()

        val practicedDays = (obj["practicedEpochDays"] as? List<Any?>)
            ?.mapNotNull { (it as? Number)?.toLong() }?.toSet() ?: emptySet()

        return ChildProfile(
            id = obj["id"] as? String ?: ProgressSchemaV2.DEFAULT_PROFILE_ID,
            name = obj["name"] as? String ?: ProgressSchemaV2.DEFAULT_PROFILE_NAME,
            avatarId = obj["avatarId"] as? String ?: "owl",
            activeStageNumber = SkillStage.fromNumber((obj["activeStageNumber"] as? Number)?.toInt() ?: 1).number,
            totalStars = ((obj["totalStars"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            completedQuestIds = completed,
            firstTrySolvedByStage = firstTryMap,
            noPeekStages = noPeek,
            selectedHatId = PipHat.fromId(obj["selectedHatId"] as? String).id,
            selectedThemeId = ClockTheme.fromId(obj["selectedThemeId"] as? String).id,
            selectedDialStyleId = obj["selectedDialStyleId"] as? String ?: "arabic",
            selectedChimePackId = ChimePack.fromId(obj["selectedChimePackId"] as? String).id,
            misconceptionStats = misconceptionMap,
            mistakeQueue = mistakeQueue,
            proceduralSolvedSinceStar = ((obj["proceduralSolvedSinceStar"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            customRoutines = routines,
            practicedEpochDays = practicedDays
        )
    }

    private fun decodeSettings(obj: Map<String, Any?>): AppSettings = AppSettings(
        showMagicPeekDefault = obj["showMagicPeekDefault"] as? Boolean ?: true,
        showDigitalBridge = obj["showDigitalBridge"] as? Boolean ?: true,
        pipVoice = PipVoice.entries.firstOrNull { it.folder == obj["pipVoice"] } ?: PipVoice.ESHAN,
        voiceEnabled = obj["voiceEnabled"] as? Boolean ?: true,
        soundEffectsEnabled = obj["soundEffectsEnabled"] as? Boolean ?: true,
        stageLockedByParent = obj["stageLockedByParent"] as? Boolean ?: false,
        use24HourFormat = obj["use24HourFormat"] as? Boolean ?: false
    )
}

/**
 * Compact RFC-8259 recursive-descent JSON parser.
 */
private class MiniJsonParser(private val src: String) {
    private var idx = 0

    fun parseValue(): Any? {
        skipWs()
        if (idx >= src.length) throw IllegalArgumentException("Unexpected end of JSON")
        return when (src[idx]) {
            '{' -> parseObject()
            '[' -> parseArray()
            '"' -> parseString()
            't' -> { expect("true"); true }
            'f' -> { expect("false"); false }
            'n' -> { expect("null"); null }
            else -> parseNumber()
        }
    }

    private fun parseObject(): Map<String, Any?> {
        idx++ // '{'
        skipWs()
        val map = LinkedHashMap<String, Any?>()
        if (idx < src.length && src[idx] == '}') {
            idx++
            return map
        }
        while (idx < src.length) {
            skipWs()
            val key = parseString()
            skipWs()
            if (idx >= src.length || src[idx] != ':') throw IllegalArgumentException("Expected ':'")
            idx++
            map[key] = parseValue()
            skipWs()
            when {
                idx < src.length && src[idx] == ',' -> idx++
                idx < src.length && src[idx] == '}' -> { idx++; return map }
                else -> throw IllegalArgumentException("Expected ',' or '}'")
            }
        }
        throw IllegalArgumentException("Unterminated object")
    }

    private fun parseArray(): List<Any?> {
        idx++ // '['
        skipWs()
        val list = ArrayList<Any?>()
        if (idx < src.length && src[idx] == ']') {
            idx++
            return list
        }
        while (idx < src.length) {
            list.add(parseValue())
            skipWs()
            when {
                idx < src.length && src[idx] == ',' -> idx++
                idx < src.length && src[idx] == ']' -> { idx++; return list }
                else -> throw IllegalArgumentException("Expected ',' or ']'")
            }
        }
        throw IllegalArgumentException("Unterminated array")
    }

    private fun parseString(): String {
        if (src[idx] != '"') throw IllegalArgumentException("Expected '\"'")
        idx++
        val sb = StringBuilder()
        while (idx < src.length) {
            val ch = src[idx++]
            when (ch) {
                '"' -> return sb.toString()
                '\\' -> {
                    if (idx >= src.length) throw IllegalArgumentException("Unterminated escape")
                    when (val esc = src[idx++]) {
                        '"', '\\', '/' -> sb.append(esc)
                        'b' -> sb.append('\b')
                        'f' -> sb.append('\u000C')
                        'n' -> sb.append('\n')
                        'r' -> sb.append('\r')
                        't' -> sb.append('\t')
                        'u' -> {
                            val hex = src.substring(idx, idx + 4)
                            idx += 4
                            sb.append(hex.toInt(16).toChar())
                        }
                        else -> throw IllegalArgumentException("Invalid escape \\$esc")
                    }
                }
                else -> sb.append(ch)
            }
        }
        throw IllegalArgumentException("Unterminated string")
    }

    private fun parseNumber(): Number {
        val start = idx
        if (idx < src.length && src[idx] == '-') idx++
        while (idx < src.length && src[idx].isDigit()) idx++
        var isFloat = false
        if (idx < src.length && src[idx] == '.') {
            isFloat = true
            idx++
            while (idx < src.length && src[idx].isDigit()) idx++
        }
        if (idx < src.length && (src[idx] == 'e' || src[idx] == 'E')) {
            isFloat = true
            idx++
            if (idx < src.length && (src[idx] == '+' || src[idx] == '-')) idx++
            while (idx < src.length && src[idx].isDigit()) idx++
        }
        val token = src.substring(start, idx)
        return if (isFloat) token.toDouble() else token.toLong()
    }

    private fun expect(literal: String) {
        if (!src.startsWith(literal, idx)) throw IllegalArgumentException("Expected $literal")
        idx += literal.length
    }

    private fun skipWs() {
        while (idx < src.length && src[idx] in " \t\n\r") idx++
    }
}

/**
 * Pure-Kotlin legacy v1 snapshot representation for crash-safe atomic v1 -> v2 migration.
 */
data class LegacyV1Snapshot(
    val activeStageNumber: Int,
    val totalStars: Int,
    val completedQuestIds: Set<String>,
    val selectedHatId: String?,
    val selectedThemeId: String?,
    val selectedChimePackId: String?,
    val showMagicPeekDefault: Boolean,
    val showDigitalBridge: Boolean,
    val voiceEnabled: Boolean,
    val soundEffectsEnabled: Boolean,
    val stageLockedByParent: Boolean
)

/**
 * Atomic file-backed JSON ProgressRepository with crash-safe one-time v1 SharedPreferences migration.
 */
class AtomicFileProgressRepository(
    private val storageFile: File,
    private val readLegacyV1: () -> LegacyV1Snapshot? = { null },
    private val onLegacyMigrated: () -> Unit = {}
) : ProgressRepository {

    private val lock = Any()

    override fun load(): ProgressSchemaV2 = synchronized(lock) {
        if (storageFile.exists()) {
            val decoded = runCatching {
                ProgressJsonCodec.decode(storageFile.readText())
            }.getOrNull()
            if (decoded != null && decoded.profiles.isNotEmpty()) {
                return@synchronized decoded
            }
        }

        val legacy = runCatching { readLegacyV1() }.getOrNull()
        if (legacy != null) {
            val migrated = migrateFromLegacy(legacy)
            saveLocked(migrated)
            runCatching { onLegacyMigrated() }
            return@synchronized migrated
        }

        return@synchronized ProgressSchemaV2()
    }

    override fun save(schema: ProgressSchemaV2) = synchronized(lock) {
        val safeSchema = if (schema.profiles.isEmpty()) {
            schema.copy(
                activeProfileId = ProgressSchemaV2.DEFAULT_PROFILE_ID,
                profiles = listOf(ChildProfile())
            )
        } else {
            schema
        }
        saveLocked(safeSchema)
    }

    override fun resetActiveProfilePreservingSettings(): ProgressSchemaV2 = synchronized(lock) {
        val current = load()
        val active = current.activeProfile()
        val resetProfile = ChildProfile(
            id = active.id,
            name = active.name,
            avatarId = active.avatarId
        )
        val updated = current.updateActiveProfile { resetProfile }
        saveLocked(updated)
        updated
    }

    private fun saveLocked(schema: ProgressSchemaV2) {
        storageFile.parentFile?.mkdirs()
        val payload = ProgressJsonCodec.encode(schema)
        val tmpFile = File(storageFile.parentFile, "${storageFile.name}.tmp")
        tmpFile.writeText(payload)
        if (!tmpFile.renameTo(storageFile)) {
            storageFile.writeText(payload)
            tmpFile.delete()
        }
    }

    companion object {
        fun migrateFromLegacy(legacy: LegacyV1Snapshot): ProgressSchemaV2 {
            val stage = SkillStage.fromNumber(legacy.activeStageNumber)
            val hat = PipHat.fromId(legacy.selectedHatId)
            val theme = ClockTheme.fromId(legacy.selectedThemeId)
            val chime = ChimePack.fromId(legacy.selectedChimePackId)

            return ProgressSchemaV2(
                schemaVersion = ProgressSchemaV2.CURRENT_SCHEMA_VERSION,
                activeProfileId = ProgressSchemaV2.DEFAULT_PROFILE_ID,
                profiles = listOf(
                    ChildProfile(
                        id = ProgressSchemaV2.DEFAULT_PROFILE_ID,
                        name = ProgressSchemaV2.DEFAULT_PROFILE_NAME,
                        activeStageNumber = stage.number,
                        totalStars = legacy.totalStars.coerceAtLeast(0),
                        completedQuestIds = legacy.completedQuestIds,
                        selectedHatId = hat.id,
                        selectedThemeId = theme.id,
                        selectedChimePackId = chime.id
                    )
                ),
                settings = AppSettings(
                    showMagicPeekDefault = legacy.showMagicPeekDefault,
                    showDigitalBridge = legacy.showDigitalBridge,
                    voiceEnabled = legacy.voiceEnabled,
                    soundEffectsEnabled = legacy.soundEffectsEnabled,
                    stageLockedByParent = legacy.stageLockedByParent
                )
            )
        }
    }
}

/**
 * Android factory wiring [AtomicFileProgressRepository] to app-private files + v1 SharedPreferences.
 */
object AndroidProgressRepositoryFactory {
    private const val STORAGE_FILE_NAME = "ticktock_sky_progress_v2.json"
    private const val LEGACY_PREFS_NAME = "ticktock_sky_progress_v1"
    private const val KEY_MIGRATED_TO_V2 = "migrated_to_v2"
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

    fun create(context: Context): ProgressRepository {
        val appContext = context.applicationContext
        val storageFile = File(appContext.filesDir, STORAGE_FILE_NAME)
        val prefs: SharedPreferences =
            appContext.getSharedPreferences(LEGACY_PREFS_NAME, Context.MODE_PRIVATE)

        return AtomicFileProgressRepository(
            storageFile = storageFile,
            readLegacyV1 = { readLegacyFromPrefs(prefs) },
            onLegacyMigrated = {
                prefs.edit().putBoolean(KEY_MIGRATED_TO_V2, true).apply()
            }
        )
    }

    internal fun readLegacyFromPrefs(prefs: SharedPreferences): LegacyV1Snapshot? {
        if (prefs.getBoolean(KEY_MIGRATED_TO_V2, false)) return null
        val hasAnyV1Key = prefs.contains(KEY_ACTIVE_STAGE) ||
            prefs.contains(KEY_TOTAL_STARS) ||
            prefs.contains(KEY_COMPLETED_QUESTS) ||
            prefs.contains(KEY_HAT) ||
            prefs.contains(KEY_THEME) ||
            prefs.contains(KEY_CHIME) ||
            prefs.contains(KEY_MAGIC_PEEK) ||
            prefs.contains(KEY_DIGITAL_BRIDGE) ||
            prefs.contains(KEY_VOICE_ENABLED) ||
            prefs.contains(KEY_SFX_ENABLED) ||
            prefs.contains(KEY_STAGE_LOCKED)
        if (!hasAnyV1Key) return null

        return LegacyV1Snapshot(
            activeStageNumber = prefs.getInt(KEY_ACTIVE_STAGE, 1),
            totalStars = prefs.getInt(KEY_TOTAL_STARS, 0),
            completedQuestIds = prefs.getStringSet(KEY_COMPLETED_QUESTS, emptySet())?.toSet() ?: emptySet(),
            selectedHatId = prefs.getString(KEY_HAT, PipHat.NIGHTCAP.id),
            selectedThemeId = prefs.getString(KEY_THEME, ClockTheme.CLASSIC_WOOD.id),
            selectedChimePackId = prefs.getString(KEY_CHIME, ChimePack.MARIMBA.id),
            showMagicPeekDefault = prefs.getBoolean(KEY_MAGIC_PEEK, true),
            showDigitalBridge = prefs.getBoolean(KEY_DIGITAL_BRIDGE, true),
            voiceEnabled = prefs.getBoolean(KEY_VOICE_ENABLED, true),
            soundEffectsEnabled = prefs.getBoolean(KEY_SFX_ENABLED, true),
            stageLockedByParent = prefs.getBoolean(KEY_STAGE_LOCKED, false)
        )
    }
}

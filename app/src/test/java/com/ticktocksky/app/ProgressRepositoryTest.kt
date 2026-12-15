package com.ticktocksky.app

import com.ticktocksky.app.data.AtomicFileProgressRepository
import com.ticktocksky.app.data.LegacyV1Snapshot
import com.ticktocksky.app.data.ProgressJsonCodec
import com.ticktocksky.app.domain.AppSettings
import com.ticktocksky.app.domain.ChildProfile
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockTheme
import com.ticktocksky.app.model.PipHat
import com.ticktocksky.app.model.SkillStage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class ProgressRepositoryTest {

    @Rule
    @JvmField
    val tempFolder = TemporaryFolder()

    @Test
    fun atomicV1ToV2Migration_preservesAllDataAndMarksMigratedOnlyAfterFileWritten() {
        val file = File(tempFolder.root, "progress_v2.json")
        var migratedFlag = false
        var fileExistedWhenMarked = false

        val legacy = LegacyV1Snapshot(
            activeStageNumber = 3,
            totalStars = 11,
            completedQuestIds = setOf("s1_wake", "s2_train", "s3_bus"),
            selectedHatId = PipHat.ASTRONAUT.id,
            selectedThemeId = ClockTheme.STARLIGHT.id,
            selectedChimePackId = ChimePack.KALIMBA.id,
            showMagicPeekDefault = false,
            showDigitalBridge = false,
            voiceEnabled = true,
            soundEffectsEnabled = false,
            stageLockedByParent = true
        )

        val repo = AtomicFileProgressRepository(
            storageFile = file,
            readLegacyV1 = { if (migratedFlag) null else legacy },
            onLegacyMigrated = {
                fileExistedWhenMarked = file.exists()
                migratedFlag = true
            }
        )

        val loaded = repo.load()
        assertTrue("v2 JSON file must exist on disk before legacy is marked migrated", fileExistedWhenMarked)
        assertTrue(migratedFlag)
        assertEquals(2, loaded.schemaVersion)
        assertEquals(1, loaded.profiles.size)

        val p1 = loaded.activeProfile()
        assertEquals("Profile 1", p1.name)
        assertEquals(SkillStage.STAGE_3_QUARTERS, p1.activeStage)
        assertEquals(11, p1.totalStars)
        assertEquals(setOf("s1_wake", "s2_train", "s3_bus"), p1.completedQuestIds)
        assertEquals(PipHat.ASTRONAUT, p1.selectedHat)
        assertEquals(ClockTheme.STARLIGHT, p1.selectedTheme)
        assertEquals(ChimePack.KALIMBA, p1.selectedChimePack)
        assertEquals(PipVoice.ESHAN, loaded.settings.pipVoice)
        assertFalse(loaded.settings.showMagicPeekDefault)
        assertFalse(loaded.settings.showDigitalBridge)
        assertFalse(loaded.settings.soundEffectsEnabled)
        assertTrue(loaded.settings.stageLockedByParent)

        // Reloading reads persisted v2 JSON directly
        val reloaded = repo.load()
        assertEquals(loaded, reloaded)
    }

    @Test
    fun corruptEnumIdsInLegacyV1_fallbackSafelyWithoutCrashing() {
        val file = File(tempFolder.root, "progress_corrupt_v1.json")
        val legacy = LegacyV1Snapshot(
            activeStageNumber = 99,
            totalStars = -5,
            completedQuestIds = emptySet(),
            selectedHatId = "nonexistent_hat",
            selectedThemeId = "nonexistent_theme",
            selectedChimePackId = "nonexistent_chime",
            showMagicPeekDefault = true,
            showDigitalBridge = true,
            voiceEnabled = true,
            soundEffectsEnabled = true,
            stageLockedByParent = false
        )
        val repo = AtomicFileProgressRepository(file, readLegacyV1 = { legacy })
        val loaded = repo.load()
        val p1 = loaded.activeProfile()
        assertEquals(SkillStage.STAGE_1_HOURS, p1.activeStage)
        assertEquals(0, p1.totalStars)
        assertEquals(PipHat.NIGHTCAP, p1.selectedHat)
        assertEquals(ClockTheme.CLASSIC_WOOD, p1.selectedTheme)
        assertEquals(ChimePack.MARIMBA, p1.selectedChimePack)
    }

    @Test
    fun forwardCompatibleJsonDecoder_ignoresUnknownFutureFields() {
        val futureJson = """
            {
              "schemaVersion": 2,
              "activeProfileId": "profile_1",
              "futureExperimentalFlag": true,
              "profiles": [
                {
                  "id": "profile_1",
                  "name": "Maya",
                  "totalStars": 7,
                  "unknownFutureField": "hello"
                }
              ],
              "settings": {
                "voiceEnabled": false,
                "futureSetting": 42
              }
            }
        """.trimIndent()

        val decoded = ProgressJsonCodec.decode(futureJson)
        assertEquals("Maya", decoded.activeProfile().name)
        assertEquals(7, decoded.activeProfile().totalStars)
        assertFalse(decoded.settings.voiceEnabled)
        assertEquals(PipVoice.ESHAN, decoded.settings.pipVoice)
    }

    @Test
    fun voiceIdsRoundTripAndUnknownIdsPreserveOtherSettings() {
        for (voice in PipVoice.entries) {
            val schema = ProgressSchemaV2(settings = AppSettings(pipVoice = voice, voiceEnabled = false))
            val saved = ProgressJsonCodec.encode(schema)
            assertEquals(schema.settings, ProgressJsonCodec.decode(saved).settings)
        }
        val unknown = """{"schemaVersion":2,"settings":{"pipVoice":"future","voiceEnabled":false}}"""
        val settings = ProgressJsonCodec.decode(unknown).settings
        assertEquals(PipVoice.ESHAN, settings.pipVoice)
        assertFalse(settings.voiceEnabled)
    }

    @Test
    fun resetActiveProfile_preservesParentAudioAndScaffoldSettings() {
        val file = File(tempFolder.root, "progress_reset.json")
        val repo = AtomicFileProgressRepository(file)
        val initial = ProgressSchemaV2(
            activeProfileId = "profile_1",
            profiles = listOf(
                ChildProfile(
                    id = "profile_1",
                    name = "Leo",
                    activeStageNumber = 4,
                    totalStars = 12,
                    completedQuestIds = setOf("s1_wake", "s2_train")
                )
            ),
            settings = AppSettings(
                pipVoice = PipVoice.JADE,
                voiceEnabled = false,
                soundEffectsEnabled = false,
                showDigitalBridge = false,
                stageLockedByParent = true
            )
        )
        repo.save(initial)

        val afterReset = repo.resetActiveProfilePreservingSettings()
        assertEquals(0, afterReset.activeProfile().totalStars)
        assertEquals(1, afterReset.activeProfile().activeStageNumber)
        assertTrue(afterReset.activeProfile().completedQuestIds.isEmpty())
        assertEquals("Leo", afterReset.activeProfile().name)
        // Parent settings MUST remain untouched!
        assertFalse(afterReset.settings.voiceEnabled)
        assertEquals(PipVoice.JADE, afterReset.settings.pipVoice)
        assertFalse(afterReset.settings.soundEffectsEnabled)
        assertFalse(afterReset.settings.showDigitalBridge)
        assertTrue(afterReset.settings.stageLockedByParent)
    }
}

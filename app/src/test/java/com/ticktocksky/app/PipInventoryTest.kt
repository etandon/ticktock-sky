package com.ticktocksky.app

import com.ticktocksky.app.data.QuestRepository
import com.ticktocksky.app.domain.PipSpeech
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.ProgressRepository
import com.ticktocksky.app.domain.ProgressSchemaV2
import com.ticktocksky.app.domain.QuestEngine
import com.ticktocksky.app.domain.SoundPort
import com.ticktocksky.app.model.ChimePack
import com.ticktocksky.app.model.ClockMath
import com.ticktocksky.app.model.QuestType
import com.ticktocksky.app.model.SkillStage
import com.ticktocksky.app.viewmodel.ClockViewModel
import org.junit.Test
import java.io.File

/** Export only bundled curriculum and synthetic interactions. Never load real profiles or routines. */
class PipInventoryTest {
    @Test
    fun exportPipDialogue() {
        val lines = collectInventoryLines()
        val json = lines.joinToString(",\n", "[\n", "\n]\n") { text ->
            """  {"text":${quote(text)},"spoken":${quote(PipSpeech.render(text))}}"""
        }
        val file = File("../build/pip.json")
        file.parentFile?.mkdirs()
        file.writeText(json)
    }

    private fun quote(line: String): String {
        require(line.isNotBlank() && line.none { it < ' ' })
        return "\"" + line.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
    }

    companion object {
        fun collectInventoryLines(): LinkedHashSet<String> {
            val lines = linkedSetOf<String>()
            val sound = object : SoundPort {
                override var pipVoice = PipVoice.ESHAN
                override var voiceEnabled = true
                override var soundEffectsEnabled = true
                override var chimePack = ChimePack.MARIMBA
                override val isTtsAvailable = true
                override fun speak(text: String) { lines.add(text) }
                override fun stopSpeaking() {}
                override fun playWoodenTick(accent: Boolean) {}
                override fun playNumberChime(hourNumber: Int) {}
                override fun playCelebration() {}
                override fun playGentleNudge() {}
                override fun playOwlHoot() {}
                override fun release() {}
            }
            val progress = object : ProgressRepository {
                override fun load() = ProgressSchemaV2()
                override fun save(schema: ProgressSchemaV2) {}
                override fun resetActiveProfilePreservingSettings() = load()
            }
            val clock = ClockViewModel(progress, sound)
            clock.openParentCorner(true)
            clock.previewVoice()
            clock.openParentCorner(false)
            clock.onPipTapped()
            clock.onNumberTapped(7)
            check(lines.size == 3)

            // Walk an entire day to capture every greeting and default Explore :00 announcement.
            repeat(24) {
                clock.stepClockForAccessibility(forward = true)
                clock.onPipTapped()
            }
            for (stage in SkillStage.entries) {
                clock.selectStageFromParent(stage)
                (1..12).forEach(clock::onNumberTapped)
                lines += QuestEngine.generateProceduralQuest(stage, 1L, preferReadClock = true).spokenPrompt
                for (quest in QuestRepository.questsForStage(stage)) {
                    lines += quest.spokenPrompt
                    val target = quest.targetTotalMinutes
                    val success = when (quest.type) {
                        QuestType.SET_CLOCK -> ClockMath.evaluateSetClockQuest(target, quest)
                        QuestType.READ_CLOCK -> ClockMath.evaluateReadClockQuest(
                            ClockMath.hour12(target), ClockMath.minute(target), quest
                        )
                        QuestType.ADJUST_CLOCK -> ClockMath.evaluateAdjustClockQuest(
                            quest.targetDeltaMinutes.toFloat(), quest
                        )
                    }
                    check(success.isCorrect)
                    lines += success.spokenHint
                }
            }
            // Add all compositional atoms & static phrases for 100% offline coverage.
            lines += PipSpeech.compositionalAtoms()
            return lines
        }
    }
}

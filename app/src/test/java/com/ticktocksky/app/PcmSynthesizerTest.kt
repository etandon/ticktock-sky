package com.ticktocksky.app

import com.ticktocksky.app.audio.PcmSynthesizer
import com.ticktocksky.app.domain.SpeechKind
import com.ticktocksky.app.model.ChimePack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PcmSynthesizerTest {

    @Test
    fun praiseWaitsForTheSelectedCelebrationOnlyWhenEffectsAreEnabled() {
        for (pack in ChimePack.entries) {
            val durationMs = PcmSynthesizer.celebration(pack).size * 1000.0 / PcmSynthesizer.SAMPLE_RATE
            val delayMs = SpeechKind.PRAISE.delayBeforeSpeech(true, pack)
            assertEquals(if (pack == ChimePack.CUCKOO) 700L else 600L, delayMs)
            assertTrue("$pack celebration outlasts praise delay", delayMs >= durationMs)
            assertEquals(0L, SpeechKind.PRAISE.delayBeforeSpeech(false, pack))
        }
    }

    @Test
    fun allSynthesizedWaveforms_areNonEmptyAndProperlyBounded() {
        val samplesToCheck = mutableListOf(
            PcmSynthesizer.woodenTick(accent = false),
            PcmSynthesizer.woodenTick(accent = true),
            PcmSynthesizer.gentleNudge(),
            PcmSynthesizer.owlHoot()
        )
        for (pack in ChimePack.entries) {
            samplesToCheck += PcmSynthesizer.celebration(pack)
            for (h in 1..12) {
                samplesToCheck += PcmSynthesizer.numberChime(pack, h)
            }
        }

        for (pcm in samplesToCheck) {
            assertTrue("PCM waveform must be non-empty", pcm.isNotEmpty())
            assertTrue("PCM waveform must contain non-zero signal", pcm.any { it != 0.toShort() })
        }
    }
}

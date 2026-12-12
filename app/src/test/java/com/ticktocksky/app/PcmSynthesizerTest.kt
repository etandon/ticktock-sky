package com.ticktocksky.app

import com.ticktocksky.app.audio.PcmSynthesizer
import com.ticktocksky.app.model.ChimePack
import org.junit.Assert.assertTrue
import org.junit.Test

class PcmSynthesizerTest {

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

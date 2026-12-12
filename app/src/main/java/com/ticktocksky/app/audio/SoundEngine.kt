package com.ticktocksky.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.ticktocksky.app.model.ChimePack
import java.util.Locale
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Zero-asset synthesized sound & offline Android TextToSpeech engine.
 * Synthesizes warm marimba/cuckoo/celesta/kalimba notes, soft wooden ticks,
 * owl celebration chimes, and gentle coaching tones without any external audio files.
 */
class SoundEngine(context: Context) {

    private val audioExecutor = Executors.newSingleThreadExecutor()
    private var tts: TextToSpeech? = null
    @Volatile
    private var ttsReady = false
    @Volatile
    var voiceEnabled: Boolean = true
    @Volatile
    var soundEffectsEnabled: Boolean = true
    @Volatile
    var chimePack: ChimePack = ChimePack.MARIMBA

    // Cozy 12-note musical scale spanning C4..G5 so tapping 1..12 feels like a real marimba!
    private val clockScaleHz = doubleArrayOf(
        261.63, // 1: C4
        293.66, // 2: D4
        329.63, // 3: E4
        349.23, // 4: F4
        392.00, // 5: G4
        440.00, // 6: A4
        493.88, // 7: B4
        523.25, // 8: C5
        587.33, // 9: D5
        659.25, // 10: E5
        698.46, // 11: F5
        783.99  // 12: G5
    )

    init {
        runCatching {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val result = tts?.setLanguage(Locale.US)
                    tts?.setSpeechRate(0.92f)
                    tts?.setPitch(1.08f)
                    ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                        result != TextToSpeech.LANG_NOT_SUPPORTED
                }
            }
        }
    }

    fun speak(text: String) {
        if (!voiceEnabled || !ttsReady || text.isBlank()) return
        runCatching {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_${System.nanoTime()}")
        }
    }

    fun stopSpeaking() {
        runCatching { tts?.stop() }
    }

    /**
     * Soft wooden mechanical click played on magnetic snap detents during hand dragging.
     */
    fun playWoodenTick(accent: Boolean = false) {
        if (!soundEffectsEnabled) return
        val freq = if (accent) 920.0 else 680.0
        val durationMs = if (accent) 34 else 24
        val pcm = synthesizePercussiveWood(freq, durationMs, amplitude = if (accent) 0.38 else 0.25)
        playPcmAsync(pcm)
    }

    /**
     * Musical marimba/celesta/kalimba/cuckoo tone when a child taps a numeral (1..12).
     */
    fun playNumberChime(hourNumber: Int) {
        if (!soundEffectsEnabled) return
        val idx = (hourNumber - 1).coerceIn(0, 11)
        val freq = clockScaleHz[idx]
        val pcm = when (chimePack) {
            ChimePack.MARIMBA -> synthesizeMarimba(freq, 220, 0.42)
            ChimePack.CELESTA -> synthesizeCelesta(freq * 1.5, 280, 0.34)
            ChimePack.KALIMBA -> synthesizeKalimba(freq, 240, 0.40)
            ChimePack.CUCKOO -> synthesizeCuckooTwoTone(freq, 260, 0.38)
        }
        playPcmAsync(pcm)
    }

    /**
     * Cute owl "hoo-hoo" + ascending celebratory arpeggio on quest mastery!
     */
    fun playCelebration() {
        if (!soundEffectsEnabled) return
        val notes = listOf(523.25 to 110, 659.25 to 110, 783.99 to 120, 1046.50 to 260)
        val chunks = notes.map { (f, ms) ->
            when (chimePack) {
                ChimePack.CELESTA -> synthesizeCelesta(f, ms, 0.36)
                ChimePack.CUCKOO -> synthesizeCuckooTwoTone(f * 0.75, ms + 30, 0.36)
                ChimePack.KALIMBA -> synthesizeKalimba(f, ms, 0.38)
                ChimePack.MARIMBA -> synthesizeMarimba(f, ms, 0.40)
            }
        }
        playPcmAsync(concatPcm(chunks))
    }

    /**
     * Warm, non-punishing soft wooden nudge tone on Control-of-Error retry.
     */
    fun playGentleNudge() {
        if (!soundEffectsEnabled) return
        val a = synthesizeMarimba(392.0, 110, 0.28)
        val b = synthesizeMarimba(349.23, 150, 0.24)
        playPcmAsync(concatPcm(listOf(a, b)))
    }

    /**
     * Playful "hoo-hoo!" when tapping Pip the Owl.
     */
    fun playOwlHoot() {
        if (!soundEffectsEnabled) return
        val hoot1 = synthesizeSoftFlute(660.0, 110, 0.32)
        val gap = ShortArray((SAMPLE_RATE * 0.045).toInt())
        val hoot2 = synthesizeSoftFlute(520.0, 180, 0.34)
        playPcmAsync(concatPcm(listOf(hoot1, gap, hoot2)))
    }

    private fun playPcmAsync(samples: ShortArray) {
        audioExecutor.execute {
            var track: AudioTrack? = null
            runCatching {
                val byteCount = samples.size * 2
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferSize = maxOf(byteCount, minBuf)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSize)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track?.write(samples, 0, samples.size)
                track?.play()
                val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 35L
                Thread.sleep(sleepMs)
            }
            runCatching {
                track?.stop()
                track?.release()
            }
        }
    }

    private fun synthesizePercussiveWood(freq: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = exp(-t * 140.0)
            val s = sin(2.0 * PI * freq * t) * 0.7 + sin(2.0 * PI * freq * 2.75 * t) * 0.3
            out[i] = (s * env * amplitude * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeMarimba(freq: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.006).coerceAtMost(1.0)
            val env = attack * exp(-t * 14.0)
            val fundamental = sin(2.0 * PI * freq * t)
            val overtone = sin(2.0 * PI * freq * 4.0 * t) * 0.18 * exp(-t * 40.0)
            out[i] = ((fundamental + overtone) * env * amplitude * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeCelesta(freq: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.004).coerceAtMost(1.0)
            val env = attack * exp(-t * 9.5)
            val s = sin(2.0 * PI * freq * t) * 0.72 +
                sin(2.0 * PI * freq * 2.0 * t) * 0.22 +
                sin(2.0 * PI * freq * 3.0 * t) * 0.08 * exp(-t * 25.0)
            out[i] = (s * env * amplitude * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeKalimba(freq: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.005).coerceAtMost(1.0)
            val env = attack * exp(-t * 11.0)
            val s = sin(2.0 * PI * freq * t) * 0.8 +
                sin(2.0 * PI * freq * 2.92 * t) * 0.25 * exp(-t * 32.0)
            out[i] = (s * env * amplitude * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeCuckooTwoTone(freq: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt()
        val out = ShortArray(count)
        val half = count / 2
        for (i in 0 until count) {
            val localI = if (i < half) i else i - half
            val localLen = if (i < half) half else count - half
            val t = localI.toDouble() / SAMPLE_RATE
            val f = if (i < half) freq * 1.18 else freq * 0.94
            val normPos = localI.toDouble() / localLen.coerceAtLeast(1)
            val env = sin(PI * normPos).coerceAtLeast(0.0)
            val s = sin(2.0 * PI * f * t)
            out[i] = (s * env * amplitude * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun synthesizeSoftFlute(freq: Double, durationMs: Int, amplitude: Double): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val pos = i.toDouble() / count
            val env = sin(PI * pos)
            val s = sin(2.0 * PI * freq * t) * 0.85 + sin(2.0 * PI * freq * 2.0 * t) * 0.15
            out[i] = (s * env * amplitude * Short.MAX_VALUE)
                .toInt().coerceIn(-32767, 32767).toShort()
        }
        return out
    }

    private fun concatPcm(chunks: List<ShortArray>): ShortArray {
        val total = chunks.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (chunk in chunks) {
            chunk.copyInto(result, offset)
            offset += chunk.size
        }
        return result
    }

    fun release() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        audioExecutor.shutdownNow()
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}

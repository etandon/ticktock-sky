package com.ticktocksky.app.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.Voice
import com.ticktocksky.app.domain.PipSpeech
import com.ticktocksky.app.domain.PipVoice
import com.ticktocksky.app.domain.SoundPort
import com.ticktocksky.app.domain.SpeechKind
import com.ticktocksky.app.domain.SpeechMailbox
import com.ticktocksky.app.domain.SpeechPlan
import com.ticktocksky.app.domain.SpeechRequest
import com.ticktocksky.app.domain.SpeechStatus
import com.ticktocksky.app.domain.SpeechVoice
import com.ticktocksky.app.model.ChimePack
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Pure-Kotlin PCM synthesizer extracted for off-main caching and fast JVM unit testing.
 */
object PcmSynthesizer {
    const val SAMPLE_RATE = 22050

    val clockScaleHz = doubleArrayOf(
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

    fun woodenTick(accent: Boolean): ShortArray {
        val freq = if (accent) 920.0 else 680.0
        val durationMs = if (accent) 32 else 22
        return synthesizePercussiveWood(freq, durationMs, amplitude = if (accent) 0.38 else 0.25)
    }

    fun numberChime(pack: ChimePack, hourNumber: Int): ShortArray {
        val idx = (hourNumber - 1).coerceIn(0, 11)
        val freq = clockScaleHz[idx]
        return when (pack) {
            ChimePack.MARIMBA -> synthesizeMarimba(freq, 210, 0.42)
            ChimePack.CELESTA -> synthesizeCelesta(freq * 1.5, 260, 0.34)
            ChimePack.KALIMBA -> synthesizeKalimba(freq, 230, 0.40)
            ChimePack.CUCKOO -> synthesizeCuckooTwoTone(freq, 250, 0.38)
        }
    }

    fun celebration(pack: ChimePack): ShortArray {
        val notes = listOf(523.25 to 105, 659.25 to 105, 783.99 to 115, 1046.50 to 240)
        val chunks = notes.map { (f, ms) ->
            when (pack) {
                ChimePack.CELESTA -> synthesizeCelesta(f, ms, 0.36)
                ChimePack.CUCKOO -> synthesizeCuckooTwoTone(f * 0.75, ms + 25, 0.36)
                ChimePack.KALIMBA -> synthesizeKalimba(f, ms, 0.38)
                ChimePack.MARIMBA -> synthesizeMarimba(f, ms, 0.40)
            }
        }
        return concatPcm(chunks)
    }

    fun gentleNudge(): ShortArray {
        val a = synthesizeMarimba(392.0, 105, 0.28)
        val b = synthesizeMarimba(349.23, 145, 0.24)
        return concatPcm(listOf(a, b))
    }

    fun owlHoot(): ShortArray {
        val hoot1 = synthesizeSoftFlute(660.0, 105, 0.32)
        val gap = ShortArray((SAMPLE_RATE * 0.045).toInt())
        val hoot2 = synthesizeSoftFlute(520.0, 175, 0.34)
        return concatPcm(listOf(hoot1, gap, hoot2))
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
}

/**
 * Coalescing sound effects, bundled Pip recordings and offline Android TextToSpeech fallback.
 *
 * Sprint 1 F-A1 hardening:
 * - Zero PCM synthesis on Main thread (lazy background cache).
 * - Single-slot coalescing pending request + single reusable MODE_STREAM AudioTrack so rapid
 *   60fps Stage 5 spins NEVER queue 50 delayed clicks or exhaust AudioFlinger tracks.
 * - Re-checks soundEffectsEnabled & released state before playback; guarded against post-release crashes.
 * - Installed English voice selection and a single pending cold-start request.
 */
class SoundEngine(context: Context) : SoundPort {

    private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "ticktock-audio").apply { isDaemon = true }
    }
    private val pcmCache = ConcurrentHashMap<String, ShortArray>()
    private val pendingSound = AtomicReference<SoundRequest?>(null)
    private val drainScheduled = AtomicBoolean(false)
    private val released = AtomicBoolean(false)

    @Volatile
    private var streamTrack: AudioTrack? = null

    private val main = Handler(Looper.getMainLooper())
    private val assets = context.applicationContext.assets
    private val speechAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    // Speech state is confined to the main looper. Both sources initialize independently.
    private var clipPaths: Set<String>? = null
    private var player: MediaPlayer? = null
    private var nextPlayer: MediaPlayer? = null
    private var nextPlayerReady: Boolean = false
    private var waitingForNextPlayer: Boolean = false
    private var remainingClips: ArrayDeque<String> = ArrayDeque()
    private var playbackGeneration: Long = 0L
    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean? = null
    private var waitingForSource = false
    private val status = MutableStateFlow(SpeechStatus.STARTING)
    override val speechStatus = status.asStateFlow()
    private val pendingSpeech = SpeechMailbox()
    private val deliverSpeech = Runnable {
        if (!released.get() && voiceEnabled) pendingSpeech.take()?.let(::speakInternal)
    }

    override val isTtsAvailable: Boolean
        get() = status.value == SpeechStatus.READY
    override val canPreviewVoice: Boolean
        get() = status.value.canPreview

    override var pipVoice: PipVoice = PipVoice.ESHAN
        set(value) {
            if (field == value || released.get()) return
            field = value
            refreshSpeech()
        }

    @Volatile
    override var voiceEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                stopSpeaking()
            }
        }

    @Volatile
    override var soundEffectsEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                pendingSound.set(null)
                runCatching { streamTrack?.pause(); streamTrack?.flush() }
            }
        }

    @Volatile
    override var chimePack: ChimePack = ChimePack.MARIMBA

    private data class SoundRequest(
        val cacheKey: String,
        val synthesizer: () -> ShortArray,
        val interruptCurrent: Boolean
    )

    init {
        runSafeAudioTask {
            val paths = mutableSetOf<String>()
            for (voice in PipVoice.entries) {
                val files = runCatching { assets.list(voice.directory) }.getOrNull().orEmpty()
                files.filter { it.endsWith(".mp3") }.mapTo(paths) { "${voice.directory}/$it" }
            }
            main.post {
                if (!released.get()) {
                    clipPaths = paths
                    refreshSpeech()
                }
            }
        }
        // Warm core wooden ticks & nudge off main thread right at startup
        runSafeAudioTask {
            pcmCache.computeIfAbsent("tick_soft") { PcmSynthesizer.woodenTick(accent = false) }
            pcmCache.computeIfAbsent("tick_accent") { PcmSynthesizer.woodenTick(accent = true) }
            pcmCache.computeIfAbsent("nudge") { PcmSynthesizer.gentleNudge() }
            pcmCache.computeIfAbsent("hoot") { PcmSynthesizer.owlHoot() }
        }

        runCatching {
            tts = TextToSpeech(context.applicationContext) { result ->
                // Post even a synchronous init callback so the constructor has returned.
                main.post { initializeSpeech(result) }
            }
        }.onFailure { finishSpeechInit(false) }
    }

    private fun initializeSpeech(result: Int) {
        if (released.get()) return
        val engine = tts
        if (engine == null || result != TextToSpeech.SUCCESS) return finishSpeechInit(false)
        runSafeAudioTask {
            val ready = runCatching { configureSpeech(engine) }.getOrDefault(false)
            main.post { finishSpeechInit(ready) }
        }
    }

    private fun finishSpeechInit(ready: Boolean) {
        if (released.get()) return
        ttsReady = ready
        refreshSpeech()
    }

    private fun refreshSpeech() {
        status.value = PipSpeech.status(clipPaths, ttsReady, pipVoice)
        // A chime delay must run exactly once, even when either source initializes mid-delay.
        if (waitingForSource) {
            waitingForSource = false
            deliverSpeech.run()
        }
    }

    private fun Voice.metadata() = SpeechVoice(
        name, locale, quality, latency, isNetworkConnectionRequired,
        installed = features?.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) == false
    )

    private fun configureSpeech(engine: TextToSpeech): Boolean {
        val voices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
            .mapNotNull { voice -> runCatching { voice.metadata() to voice }.getOrNull() }
            .toMap()
        PipSpeech.selectVoice(
            voices.keys, Locale.getDefault(),
            fallback = { engine.voice?.metadata() },
            activate = {
                if (engine.setVoice(voices.getValue(it)) == TextToSpeech.SUCCESS) engine.voice?.metadata()
                else null
            }
        ) ?: return false
        runCatching { engine.setAudioAttributes(speechAttributes) }
        runCatching { engine.setPitch(PipSpeech.PITCH) }
        return true
    }

    override fun speak(text: String) = speak(text, SpeechKind.PROMPT)

    override fun speak(text: String, kind: SpeechKind) {
        if (released.get() || !voiceEnabled || text.isBlank() || status.value == SpeechStatus.UNAVAILABLE) return
        main.removeCallbacks(deliverSpeech)
        val replaced = pendingSpeech.replace(SpeechRequest(text, kind))
        waitingForSource = false
        releaseClip()
        if (!replaced && ttsReady == true) runCatching { tts?.stop() }
        val delay = kind.delayBeforeSpeech(soundEffectsEnabled, chimePack)
        if (delay > 0) {
            main.postDelayed(deliverSpeech, delay)
        } else {
            deliverSpeech.run()
        }
    }

    private fun speakInternal(request: SpeechRequest) {
        val paths = clipPaths
        when (val plan = PipSpeech.resolvePlan(request.text, paths, pipVoice)) {
            is SpeechPlan.ClipSequence -> {
                playClipSequence(plan.paths, request)
                return
            }
            is SpeechPlan.TtsFallback -> {
                if (paths == null || ttsReady == null) {
                    waitingForSource = true
                    pendingSpeech.replace(request)
                    return
                }
                speakWithTts(request)
            }
        }
    }

    private fun speakWithTts(request: SpeechRequest) {
        if (ttsReady != true) return
        val engine = tts ?: return
        runCatching { engine.setSpeechRate(request.kind.rate) }
        // Keep each turn atomic. Punctuation gives the engine context on both sides of a pause.
        val result = runCatching {
            engine.speak(PipSpeech.render(request.text), TextToSpeech.QUEUE_FLUSH, null, "tts_${System.nanoTime()}")
        }.getOrNull()
        if (result != TextToSpeech.SUCCESS) finishSpeechInit(false)
    }

    private fun playClipSequence(paths: List<String>, request: SpeechRequest) {
        releaseClip()
        if (paths.isEmpty()) {
            speakWithTts(request)
            return
        }
        val gen = ++playbackGeneration
        val queue = ArrayDeque(paths)
        val firstPath = queue.removeFirst()
        remainingClips = queue

        // Transient playback errors fall back for this utterance only without blacklisting the clip.
        fun fallbackToTtsIfCurrent() {
            if (gen != playbackGeneration) return
            releaseClip()
            if (released.get() || !voiceEnabled) return
            speakWithTts(request)
        }

        fun prepareMediaPlayer(
            path: String,
            onPrepared: (MediaPlayer) -> Unit,
            onError: () -> Unit
        ): MediaPlayer? {
            var mp: MediaPlayer? = null
            return runCatching {
                val created = MediaPlayer()
                mp = created
                created.setAudioAttributes(speechAttributes)
                created.setOnPreparedListener { prepared ->
                    if (gen != playbackGeneration || released.get() || !voiceEnabled) {
                        runCatching { prepared.release() }
                        return@setOnPreparedListener
                    }
                    onPrepared(prepared)
                }
                created.setOnErrorListener { failed, _, _ ->
                    if (gen == playbackGeneration) {
                        onError()
                    } else {
                        runCatching { failed.release() }
                    }
                    true
                }
                assets.openFd(path).use { created.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                created.prepareAsync()
                created
            }.getOrElse {
                runCatching { mp?.release() }
                onError()
                null
            }
        }

        lateinit var preloadNextIfNeeded: () -> Unit

        fun attachCompletion(current: MediaPlayer) {
            current.setOnCompletionListener { finished ->
                if (gen != playbackGeneration || player !== finished) {
                    runCatching { finished.release() }
                    return@setOnCompletionListener
                }
                runCatching { finished.release() }
                val promoted = nextPlayer
                if (promoted != null && nextPlayerReady) {
                    player = promoted
                    nextPlayer = null
                    nextPlayerReady = false
                    waitingForNextPlayer = false
                    attachCompletion(promoted)
                    // If promoted wasn't auto-started via setNextMediaPlayer, ensure playback continues.
                    if (!promoted.isPlaying && !released.get() && voiceEnabled) {
                        runCatching { promoted.start() }.onFailure { releaseClip() }
                    }
                    preloadNextIfNeeded()
                } else if (promoted != null) {
                    // Still preparing asynchronously; onPrepared will start it immediately.
                    player = null
                    waitingForNextPlayer = true
                } else if (remainingClips.isNotEmpty()) {
                    val nextPath = remainingClips.removeFirst()
                    player = null
                    val created = prepareMediaPlayer(
                        path = nextPath,
                        onPrepared = { prepared ->
                            player = prepared
                            attachCompletion(prepared)
                            runCatching { prepared.start() }.onFailure { releaseClip() }
                            preloadNextIfNeeded()
                        },
                        onError = { releaseClip() }
                    )
                    if (created != null) player = created
                } else {
                    player = null
                }
            }
        }

        preloadNextIfNeeded = preload@{
            if (gen != playbackGeneration || nextPlayer != null || remainingClips.isEmpty()) return@preload
            val upcomingPath = remainingClips.removeFirst()
            nextPlayerReady = false
            val preparedNext = prepareMediaPlayer(
                path = upcomingPath,
                onPrepared = { readyNext ->
                    if (gen != playbackGeneration) {
                        runCatching { readyNext.release() }
                        return@prepareMediaPlayer
                    }
                    if (waitingForNextPlayer) {
                        waitingForNextPlayer = false
                        nextPlayer = null
                        nextPlayerReady = false
                        player = readyNext
                        attachCompletion(readyNext)
                        runCatching { readyNext.start() }.onFailure { releaseClip() }
                        preloadNextIfNeeded()
                    } else {
                        nextPlayer = readyNext
                        nextPlayerReady = true
                        val active = player
                        if (active != null && active.isPlaying) {
                            runCatching { active.setNextMediaPlayer(readyNext) }
                        }
                    }
                },
                onError = {
                    if (gen == playbackGeneration) {
                        nextPlayer?.let { runCatching { it.release() } }
                        nextPlayer = null
                        nextPlayerReady = false
                        waitingForNextPlayer = false
                    }
                }
            )
            if (preparedNext != null) {
                nextPlayer = preparedNext
            }
        }

        val firstPlayer = prepareMediaPlayer(
            path = firstPath,
            onPrepared = { readyFirst ->
                player = readyFirst
                attachCompletion(readyFirst)
                runCatching { readyFirst.start() }.onFailure { fallbackToTtsIfCurrent() }
                preloadNextIfNeeded()
            },
            onError = { fallbackToTtsIfCurrent() }
        )
        if (firstPlayer != null) {
            player = firstPlayer
        }
    }

    private fun releaseClip() {
        playbackGeneration++
        remainingClips.clear()
        nextPlayerReady = false
        waitingForNextPlayer = false
        val current = player
        player = null
        val upcoming = nextPlayer
        nextPlayer = null
        if (current != null) runCatching { current.release() }
        if (upcoming != null) runCatching { upcoming.release() }
    }

    override fun stopSpeaking() {
        main.removeCallbacks(deliverSpeech)
        pendingSpeech.clear()
        waitingForSource = false
        releaseClip()
        if (released.get()) return
        runCatching { tts?.stop() }
    }

    override fun playWoodenTick(accent: Boolean) {
        if (released.get() || !soundEffectsEnabled) return
        val key = if (accent) "tick_accent" else "tick_soft"
        enqueueCoalesced(
            SoundRequest(
                cacheKey = key,
                synthesizer = { PcmSynthesizer.woodenTick(accent) },
                interruptCurrent = false
            )
        )
    }

    override fun playNumberChime(hourNumber: Int) {
        if (released.get() || !soundEffectsEnabled) return
        val pack = chimePack
        val clamped = hourNumber.coerceIn(1, 12)
        enqueueCoalesced(
            SoundRequest(
                cacheKey = "chime_${pack.id}_$clamped",
                synthesizer = { PcmSynthesizer.numberChime(pack, clamped) },
                interruptCurrent = true
            )
        )
    }

    override fun playCelebration() {
        if (released.get() || !soundEffectsEnabled) return
        val pack = chimePack
        enqueueCoalesced(
            SoundRequest(
                cacheKey = "celebrate_${pack.id}",
                synthesizer = { PcmSynthesizer.celebration(pack) },
                interruptCurrent = true
            )
        )
    }

    override fun playGentleNudge() {
        if (released.get() || !soundEffectsEnabled) return
        enqueueCoalesced(
            SoundRequest(
                cacheKey = "nudge",
                synthesizer = { PcmSynthesizer.gentleNudge() },
                interruptCurrent = true
            )
        )
    }

    override fun playOwlHoot() {
        if (released.get() || !soundEffectsEnabled) return
        enqueueCoalesced(
            SoundRequest(
                cacheKey = "hoot",
                synthesizer = { PcmSynthesizer.owlHoot() },
                interruptCurrent = true
            )
        )
    }

    private fun enqueueCoalesced(request: SoundRequest) {
        if (released.get() || !soundEffectsEnabled) return
        // Single-slot overwrite guarantees zero unbounded backlog during fast drags!
        pendingSound.set(request)
        if (drainScheduled.compareAndSet(false, true)) {
            runSafeAudioTask { drainLoop() }
        }
    }

    private fun drainLoop() {
        try {
            while (!released.get()) {
                val next = pendingSound.getAndSet(null) ?: break
                if (!soundEffectsEnabled || released.get()) break
                val samples = pcmCache.computeIfAbsent(next.cacheKey) { next.synthesizer() }
                if (!soundEffectsEnabled || released.get()) break
                writeToStreamTrack(samples, interruptCurrent = next.interruptCurrent)
            }
        } finally {
            drainScheduled.set(false)
            // Re-check race if a request arrived just as we exited
            if (pendingSound.get() != null && !released.get() && soundEffectsEnabled) {
                if (drainScheduled.compareAndSet(false, true)) {
                    runSafeAudioTask { drainLoop() }
                }
            }
        }
    }

    private fun writeToStreamTrack(samples: ShortArray, interruptCurrent: Boolean) {
        runCatching {
            val track = getOrCreateStreamTrack() ?: return
            if (interruptCurrent) {
                track.pause()
                track.flush()
            }
            if (track.playState != AudioTrack.PLAYSTATE_PLAYING) {
                track.play()
            }
            // Write in small chunks so mute or newer coalesced ticks take effect promptly
            val chunkSize = 1024
            var offset = 0
            while (offset < samples.size && !released.get() && soundEffectsEnabled) {
                if (pendingSound.get()?.interruptCurrent == true) {
                    track.pause()
                    track.flush()
                    break
                }
                val count = minOf(chunkSize, samples.size - offset)
                track.write(samples, offset, count, AudioTrack.WRITE_BLOCKING)
                offset += count
            }
        }
    }

    private fun getOrCreateStreamTrack(): AudioTrack? {
        val existing = streamTrack
        if (existing != null && existing.state == AudioTrack.STATE_INITIALIZED) {
            return existing
        }
        val minBuf = AudioTrack.getMinBufferSize(
            PcmSynthesizer.SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val created = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(PcmSynthesizer.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(minBuf * 2)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        streamTrack = created
        return created
    }

    private fun runSafeAudioTask(block: () -> Unit) {
        if (released.get()) return
        runCatching {
            audioExecutor.execute {
                if (!released.get()) {
                    runCatching(block)
                }
            }
        }
    }

    override fun release() {
        if (!released.compareAndSet(false, true)) return
        pendingSound.set(null)
        main.removeCallbacks(deliverSpeech)
        pendingSpeech.clear()
        waitingForSource = false
        releaseClip()
        status.value = SpeechStatus.UNAVAILABLE
        runCatching { tts?.stop() }
        runCatching {
            tts?.shutdown()
            tts = null
        }
        runCatching {
            streamTrack?.pause()
            streamTrack?.flush()
            streamTrack?.stop()
            streamTrack?.release()
            streamTrack = null
        }
        runCatching { audioExecutor.shutdownNow() }
    }
}

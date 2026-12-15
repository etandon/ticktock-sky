package com.ticktocksky.app.domain

import com.ticktocksky.app.model.ChimePack
import java.security.MessageDigest
import java.util.Locale

/** Engine metadata only. Voice names are opaque identifiers, never quality signals. */
internal data class SpeechVoice(
    val name: String,
    val locale: Locale,
    val quality: Int,
    val latency: Int,
    val requiresNetwork: Boolean,
    val installed: Boolean
) {
    val usable: Boolean
        get() = installed && !requiresNetwork && locale.language == "en" && name.isNotBlank()
}

enum class PipVoice(val label: String, val folder: String) {
    ESHAN("Eshan", "eshan"),
    AKSHARA("Akshara", "akshara"),
    JADE("Jade", "jade"),
    DARIAN("Darian", "darian");

    val directory: String get() = "pip/$folder"
}

enum class SpeechStatus(val canPreview: Boolean = false) {
    STARTING, READY(true), RECORDINGS_ONLY(true), RECORDINGS_NO_PREVIEW, UNAVAILABLE
}

enum class SpeechKind(val rate: Float, val delayMs: Long = 0) {
    TIME(0.94f, 300),
    PROMPT(0.94f),
    GREETING(0.94f, 350),
    HINT(0.90f, 270),
    PRAISE(0.94f, 600),
    TAP(0.94f, 300);

    fun delayBeforeSpeech(effectsEnabled: Boolean, pack: ChimePack = ChimePack.MARIMBA): Long = when {
        !effectsEnabled && this != TAP && this != TIME -> 0
        // Cuckoo adds 25 ms to each of the four celebration notes.
        this == PRAISE && pack == ChimePack.CUCKOO -> delayMs + 100
        else -> delayMs
    }
}

internal data class SpeechRequest(val text: String, val kind: SpeechKind)

/** Main-thread mailbox shared by cold start and rapid input. A stopped request cannot resume. */
internal class SpeechMailbox {
    private var pending: SpeechRequest? = null

    /** A delayed turn already stopped the engine. Replacements can skip another binder call. */
    fun replace(request: SpeechRequest): Boolean {
        val replaced = pending != null
        pending = request
        return replaced
    }

    fun take(): SpeechRequest? = pending.also { clear() }

    fun clear() {
        pending = null
    }
}

internal object PipSpeech {
    const val PITCH = 1.0f
    const val PREVIEW = "It's four fifteen. That's quarter past four."

    // Hash the exact request before Android-specific pronunciation rewrites.
    fun clipPath(text: String, voice: PipVoice = PipVoice.ESHAN): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(text.toByteArray(Charsets.UTF_8))
        val hex = "0123456789abcdef"
        return buildString {
            append(voice.directory).append('/')
            for (byte in digest) {
                append(hex[(byte.toInt() ushr 4) and 15])
                append(hex[byte.toInt() and 15])
            }
            append(".mp3")
        }
    }

    private val dash = Regex("""\s*[—–]\s*""")
    private val whitespace = Regex("""\s+""")
    private val number = Regex("""\b[0-9]{1,2}\b""")
    private val small = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"
    )
    private val tens = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

    /** Null means that source is still loading. Recordings work independently of TTS. */
    fun status(
        clipPaths: Set<String>?,
        ttsReady: Boolean?,
        voice: PipVoice = PipVoice.ESHAN
    ): SpeechStatus = when {
        clipPaths == null -> SpeechStatus.STARTING
        ttsReady == true -> SpeechStatus.READY
        clipPath(PREVIEW, voice) in clipPaths -> SpeechStatus.RECORDINGS_ONLY
        clipPaths.any { it.startsWith("${voice.directory}/") } -> SpeechStatus.RECORDINGS_NO_PREVIEW
        ttsReady == null -> SpeechStatus.STARTING
        else -> SpeechStatus.UNAVAILABLE
    }

    // Keep adjacent clock numbers unambiguous without changing displayed math or stored labels.
    fun render(text: String): String {
        val clean = text.trim().replace(dash, ", ").replace(whitespace, " ")
            .replace(", also called ", ". That's ")
            .replace("midnight, zero hundred", "midnight")
            .replace("12 noon", "noon")
        return number.replace(clean) {
            val n = it.value.toInt()
            when {
                n < 20 -> small[n]
                n % 10 == 0 -> tens[n / 10]
                else -> "${tens[n / 10]}-${small[n % 10]}"
            }
        }
    }

    // Only accept a fallback when the engine can also identify it as local.
    fun selectVoice(
        voices: Collection<SpeechVoice>,
        device: Locale,
        fallback: () -> SpeechVoice?,
        activate: (SpeechVoice) -> SpeechVoice?
    ): SpeechVoice? {
        val ranked = voices.filter { it.usable }.sortedWith(
            compareByDescending<SpeechVoice> { it.quality }
                .thenByDescending { it.locale == Locale.US }
                .thenByDescending { it.locale == device }
                .thenBy { it.latency }
                .thenBy { it.name }
        )
        for (candidate in ranked) {
            val active = runCatching { activate(candidate) }.getOrNull()
            if (active?.name == candidate.name && active.usable) return active
        }
        return runCatching { fallback() }.getOrNull()?.takeIf { it.usable }
    }
}

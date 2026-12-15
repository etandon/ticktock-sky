package com.ticktocksky.app.domain

import com.ticktocksky.app.model.ChimePack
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

enum class SpeechStatus { STARTING, READY, UNAVAILABLE }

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
    private val dash = Regex("""\s*[—–]\s*""")
    private val whitespace = Regex("""\s+""")
    private val number = Regex("""\b[0-9]{1,2}\b""")
    private val small = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine",
        "ten", "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"
    )
    private val tens = listOf("", "", "twenty", "thirty", "forty", "fifty", "sixty", "seventy", "eighty", "ninety")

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

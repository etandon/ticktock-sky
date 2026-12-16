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

/** Resolved playback plan for a single utterance. Never mixes Pip clips with system TTS. */
internal sealed interface SpeechPlan {
    data class ClipSequence(val paths: List<String>) : SpeechPlan
    data class TtsFallback(val text: String) : SpeechPlan
}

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
    const val LOCKED_TOYBOX_SPEECH = "Keep earning stars to unlock this!"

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

    /**
     * Resolves [text] into either an atomic Pip [SpeechPlan.ClipSequence] (exact single clip first,
     * then structured compositional sequence only if every atom is present) or [SpeechPlan.TtsFallback].
     */
    fun resolvePlan(
        text: String,
        clipPaths: Set<String>?,
        voice: PipVoice = PipVoice.ESHAN
    ): SpeechPlan {
        if (clipPaths == null) return SpeechPlan.TtsFallback(text)
        val exact = clipPath(text, voice)
        if (exact in clipPaths) return SpeechPlan.ClipSequence(listOf(exact))
        val atoms = decompose(text) ?: return SpeechPlan.TtsFallback(text)
        val paths = atoms.map { clipPath(it, voice) }
        return if (paths.isNotEmpty() && paths.all { it in clipPaths }) {
            SpeechPlan.ClipSequence(paths)
        } else {
            SpeechPlan.TtsFallback(text)
        }
    }

    private val timeOfDaySuffixes = listOf(
        " at sunrise",
        " in the morning",
        " in the afternoon",
        " at sunset",
        " at night"
    )

    private val exploreRegex = Regex("""^It's ([^.]+)\.$""")
    private val elapsedRegex = Regex("""^It's (.+)\. (Move the star hand forward (?:15|30|45|60) minutes\.)$""")
    private val setClockRegex = Regex("""^Set the clock to (.+)\.$""")
    private val moveShortArrowRegex = Regex("""^Move the short arrow to (.+)\.$""")
    private val praiseRegex = Regex("""^(You set|You spotted|You reached) (.+)!$""")
    private val stage1LiveJustPastRegex = Regex("""^Just past ([1-9]|1[0-2]) o'clock\.$""")
    private val stage1LiveAlmostRegex = Regex("""^Almost ([1-9]|1[0-2]) o'clock\.$""")

    // Coaching hint patterns from ClockMath
    private val slideShortArrowToRegex = Regex("""^Slide the short arrow to ([1-9]|1[0-2])\.$""")
    private val quarterToKeepYardRegex = Regex("""^It's quarter to ([1-9]|1[0-2])\. Keep the short arrow in ([1-9]|1[0-2])'s yard\.$""")
    private val quarterToIsYardRegex = Regex("""^It's quarter to ([1-9]|1[0-2])\. The short arrow is in ([1-9]|1[0-2])'s yard\.$""")
    private val slideBackYardRegex = Regex("""^Slide the short arrow back into ([1-9]|1[0-2])'s yard\.$""")
    private val handSwapSetRegex = Regex("""^The short arrow shows the hour\. Move it to ([1-9]|1[0-2])\.$""")
    private val forQuarterPastRegex = Regex("""^For quarter past ([1-9]|1[0-2]), move the star hand to 3\.$""")
    private val forHalfPastRegex = Regex("""^For half past ([1-9]|1[0-2]), move the star hand to 6\.$""")
    private val forQuarterToRegex = Regex("""^For quarter to ([1-9]|1[0-2]), move the star hand to 9\.$""")
    private val countByFivesExactRegex = Regex("""^Count by fives, then tiny ticks to ([1-9]|[1-5][0-9])\.$""")
    private val countByFivesMinRegex = Regex("""^Count by fives to (5|10|15|20|25|30|35|40|45|50|55) minutes\.$""")
    private val guideYardRegex = Regex("""^Guide the short arrow into ([1-9]|1[0-2])'s yard\.$""")
    private val startYardRegex = Regex("""^Start with the short arrow in ([1-9]|1[0-2])'s yard\.$""")
    private val lookPointsToRegex = Regex("""^Look at the short arrow\. It points to ([1-9]|1[0-2])\.$""")
    private val lookInYardRegex = Regex("""^Look at the short arrow\. It's in ([1-9]|1[0-2])'s yard\.$""")
    private val starPoints3Regex = Regex("""^The star hand points to 3\. That's quarter past ([1-9]|1[0-2])\.$""")
    private val starPoints6Regex = Regex("""^The star hand points to 6\. That's half past ([1-9]|1[0-2])\.$""")
    private val starPoints9Regex = Regex("""^The star hand points to 9\. That's quarter to ([1-9]|1[0-2])\.$""")
    private val starPoints12Regex = Regex("""^The star hand points to 12\. That's ([1-9]|1[0-2]) o'clock\.$""")
    private val moveForwardMoreRegex = Regex("""^Move forward ([1-9]|[1-5][0-9]) more (minute|minutes)\.$""")

    // Time expression patterns
    private val oClockExprRegex = Regex("""^([1-9]|1[0-2]) o'clock$""")
    private val quarterPastExprRegex = Regex("""^quarter past ([1-9]|1[0-2])$""")
    private val halfPastExprRegex = Regex("""^half past ([1-9]|1[0-2])$""")
    private val quarterToExprRegex = Regex("""^quarter to ([1-9]|1[0-2])$""")
    private val bilingualQuarterPastRegex = Regex("""^([1-9]|1[0-2]) 15, also called quarter past ([1-9]|1[0-2])$""")
    private val bilingualHalfPastRegex = Regex("""^([1-9]|1[0-2]) 30, also called half past ([1-9]|1[0-2])$""")
    private val bilingualQuarterToRegex = Regex("""^([1-9]|1[0-2]) 45, also called quarter to ([1-9]|1[0-2])$""")
    private val hundredHoursRegex = Regex("""^([1-9]|1[0-9]|2[0-3]) hundred hours$""")
    private val zeroOhMinRegex = Regex("""^zero oh ([1-9])$""")
    private val zeroMinRegex = Regex("""^zero ([1-5][0-9])$""")
    private val hourOhMinRegex = Regex("""^([1-9]|1[0-9]|2[0-3]) oh ([1-9])$""")
    private val hourMinRegex = Regex("""^([1-9]|1[0-9]|2[0-3]) ([1-5][0-9])$""")

    /**
     * Decomposes dynamic clock announcements, prompts, praises, and coaching hints into
     * atomic Pip phrase keys. Returns null when no structured decomposition applies.
     */
    internal fun decompose(text: String): List<String>? {
        elapsedRegex.matchEntire(text)?.let { m ->
            val timeAtoms = decomposeTime(m.groupValues[1]) ?: return null
            return listOf("It's") + timeAtoms + m.groupValues[2]
        }
        exploreRegex.matchEntire(text)?.let { m ->
            val body = m.groupValues[1]
            val suffix = timeOfDaySuffixes.firstOrNull { body.endsWith(it) }
            val timePart = if (suffix != null) body.removeSuffix(suffix) else body
            val timeAtoms = decomposeTime(timePart) ?: return null
            return buildList {
                add("It's")
                addAll(timeAtoms)
                if (suffix != null) add("${suffix.trim()}.")
            }
        }
        setClockRegex.matchEntire(text)?.let { m ->
            val timeAtoms = decomposeTime(m.groupValues[1]) ?: return null
            return listOf("Set the clock to") + timeAtoms
        }
        moveShortArrowRegex.matchEntire(text)?.let { m ->
            val timeAtoms = decomposeTime(m.groupValues[1]) ?: return null
            return listOf("Move the short arrow to") + timeAtoms
        }
        praiseRegex.matchEntire(text)?.let { m ->
            val timeAtoms = decomposeTime(m.groupValues[2]) ?: return null
            return listOf(m.groupValues[1]) + timeAtoms
        }
        stage1LiveJustPastRegex.matchEntire(text)?.let { m ->
            return listOf("Just past", "${m.groupValues[1]} o'clock.")
        }
        stage1LiveAlmostRegex.matchEntire(text)?.let { m ->
            return listOf("Almost", "${m.groupValues[1]} o'clock.")
        }
        slideShortArrowToRegex.matchEntire(text)?.let { m ->
            return listOf("Slide the short arrow to", "${m.groupValues[1]}.")
        }
        quarterToKeepYardRegex.matchEntire(text)?.let { m ->
            return listOf("It's", "quarter to ${m.groupValues[1]}.", "Keep the short arrow in", "${m.groupValues[2]}'s yard.")
        }
        quarterToIsYardRegex.matchEntire(text)?.let { m ->
            return listOf("It's", "quarter to ${m.groupValues[1]}.", "The short arrow is in", "${m.groupValues[2]}'s yard.")
        }
        slideBackYardRegex.matchEntire(text)?.let { m ->
            return listOf("Slide the short arrow back into", "${m.groupValues[1]}'s yard.")
        }
        handSwapSetRegex.matchEntire(text)?.let { m ->
            return listOf("The short arrow shows the hour.", "Move it to", "${m.groupValues[1]}.")
        }
        forQuarterPastRegex.matchEntire(text)?.let { m ->
            return listOf("For", "quarter past ${m.groupValues[1]}.", "Move the star hand to 3.")
        }
        forHalfPastRegex.matchEntire(text)?.let { m ->
            return listOf("For", "half past ${m.groupValues[1]}.", "Move the star hand to 6.")
        }
        forQuarterToRegex.matchEntire(text)?.let { m ->
            return listOf("For", "quarter to ${m.groupValues[1]}.", "Move the star hand to 9.")
        }
        countByFivesExactRegex.matchEntire(text)?.let { m ->
            return listOf("Count by fives, then tiny ticks to", "${m.groupValues[1]}.")
        }
        countByFivesMinRegex.matchEntire(text)?.let { m ->
            return listOf("Count by fives to", "${m.groupValues[1]} minutes.")
        }
        guideYardRegex.matchEntire(text)?.let { m ->
            return listOf("Guide the short arrow into", "${m.groupValues[1]}'s yard.")
        }
        startYardRegex.matchEntire(text)?.let { m ->
            return listOf("Start with the short arrow in", "${m.groupValues[1]}'s yard.")
        }
        lookPointsToRegex.matchEntire(text)?.let { m ->
            return listOf("Look at the short arrow.", "It points to", "${m.groupValues[1]}.")
        }
        lookInYardRegex.matchEntire(text)?.let { m ->
            return listOf("Look at the short arrow.", "It's in", "${m.groupValues[1]}'s yard.")
        }
        starPoints3Regex.matchEntire(text)?.let { m ->
            return listOf("The star hand points to 3.", "That's quarter past ${m.groupValues[1]}.")
        }
        starPoints6Regex.matchEntire(text)?.let { m ->
            return listOf("The star hand points to 6.", "That's half past ${m.groupValues[1]}.")
        }
        starPoints9Regex.matchEntire(text)?.let { m ->
            return listOf("The star hand points to 9.", "That's quarter to ${m.groupValues[1]}.")
        }
        starPoints12Regex.matchEntire(text)?.let { m ->
            return listOf("The star hand points to 12.", "That's", "${m.groupValues[1]} o'clock.")
        }
        moveForwardMoreRegex.matchEntire(text)?.let { m ->
            return listOf("Move forward", "${m.groupValues[1]}.", "more ${m.groupValues[2]}.")
        }
        return null
    }

    private fun decomposeTime(expr: String): List<String>? {
        if (expr == "midnight, zero hundred") return listOf("midnight, zero hundred.")
        if (expr == "12 noon") return listOf("12 noon.")
        oClockExprRegex.matchEntire(expr)?.let { return listOf("${it.groupValues[1]} o'clock.") }
        quarterPastExprRegex.matchEntire(expr)?.let { return listOf("quarter past ${it.groupValues[1]}.") }
        halfPastExprRegex.matchEntire(expr)?.let { return listOf("half past ${it.groupValues[1]}.") }
        quarterToExprRegex.matchEntire(expr)?.let { return listOf("quarter to ${it.groupValues[1]}.") }
        bilingualQuarterPastRegex.matchEntire(expr)?.let { m ->
            return listOf("${m.groupValues[1]}.", "15.", "That's quarter past ${m.groupValues[2]}.")
        }
        bilingualHalfPastRegex.matchEntire(expr)?.let { m ->
            return listOf("${m.groupValues[1]}.", "30.", "That's half past ${m.groupValues[2]}.")
        }
        bilingualQuarterToRegex.matchEntire(expr)?.let { m ->
            return listOf("${m.groupValues[1]}.", "45.", "That's quarter to ${m.groupValues[2]}.")
        }
        hundredHoursRegex.matchEntire(expr)?.let { m ->
            return listOf("${m.groupValues[1]}.", "hundred hours.")
        }
        zeroOhMinRegex.matchEntire(expr)?.let { m ->
            return listOf("zero.", "oh ${m.groupValues[1]}.")
        }
        zeroMinRegex.matchEntire(expr)?.let { m ->
            return listOf("zero.", "${m.groupValues[1]}.")
        }
        hourOhMinRegex.matchEntire(expr)?.let { m ->
            return listOf("${m.groupValues[1]}.", "oh ${m.groupValues[2]}.")
        }
        hourMinRegex.matchEntire(expr)?.let { m ->
            return listOf("${m.groupValues[1]}.", "${m.groupValues[2]}.")
        }
        return null
    }

    /** Complete set of compositional atoms + static phrases required for 100% Pip coverage. */
    internal fun compositionalAtoms(): Set<String> = buildSet {
        // Core lead & 24h atoms
        add("It's")
        add("zero.")
        add("hundred hours.")
        add("midnight, zero hundred.")
        add("12 noon.")
        // Time-of-day period suffixes
        add("at sunrise.")
        add("in the morning.")
        add("in the afternoon.")
        add("at sunset.")
        add("at night.")
        // Numbers 1..59 and oh 1..oh 9
        for (n in 1..59) add("$n.")
        for (n in 1..9) add("oh $n.")
        // Hours, quarters, half-past, hour yards, live mode, and read-clock question
        for (h in 1..12) {
            val nextH = if (h == 12) 1 else h + 1
            add("$h o'clock.")
            add("quarter past $h.")
            add("half past $h.")
            add("quarter to $h.")
            add("That's quarter past $h.")
            add("That's half past $h.")
            add("That's quarter to $h.")
            add("$h's yard.")
            add("Between $h and $nextH.")
            add("Has the short arrow passed $h yet?")
        }
        // Stage 1 Live Mode leads
        add("Just past")
        add("Almost")
        // Quest & praise frames
        add("Set the clock to")
        add("Move the short arrow to")
        add("You set")
        add("You spotted")
        add("You reached")
        for (delta in listOf(15, 30, 45, 60)) {
            add("Move the star hand forward $delta minutes.")
        }
        // Coaching hint frames & static hints
        add("Slide the short arrow to")
        add("Keep the short arrow in")
        add("The short arrow is in")
        add("Slide the short arrow back into")
        add("The short arrow shows the hour.")
        add("Move it to")
        add("Point the star hand up to 12.")
        add("For")
        add("Move the star hand to 3.")
        add("Move the star hand to 6.")
        add("Move the star hand to 9.")
        add("Count by fives, then tiny ticks to")
        add("Count by fives to")
        add("Guide the short arrow into")
        add("Start with the short arrow in")
        add("Count by fives up to the star hand.")
        add("Read the short arrow first. What hour does it show?")
        add("Look at the short arrow.")
        add("It points to")
        add("It's in")
        add("The star hand points to 3.")
        add("The star hand points to 6.")
        add("The star hand points to 9.")
        add("The star hand points to 12.")
        add("That's")
        add("Count by fives, then add the tiny ticks.")
        add("Follow the glow clockwise with the star hand.")
        add("Move forward")
        add("more minute.")
        add("more minutes.")
        add("Slide back to the end of the glowing slice.")
        // Locked Toybox spoken line
        add(LOCKED_TOYBOX_SPEECH)
    }

    private val dash = Regex("""\s*[—–]\s*""")
    private val middleDot = Regex("""\s*·\s*""")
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
        val clean = text.trim()
            .replace(dash, ", ")
            .replace(middleDot, ", ")
            .replace(whitespace, " ")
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

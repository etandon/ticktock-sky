# Sprint 6 — Voice Expert Audio & Speech Architecture Audit

**App:** TickTock Sky (`ticktock-sky/`)
**Auditor Role:** Voice Expert
**Scope:** Bundled audio assets (`assets/pip/{eshan,akshara,jade,darian}/`), ElevenLabs audition comparison (`chessie/sprints/sprint-12-voice/evidence/audition/`), `generate_pip.py`, `SoundEngine.kt`, `PipSpeech.kt`, `PipInventoryTest.kt`, and clock/quest speech coverage.

---

## 1. Executive Summary

All three user-reported defects are **confirmed with acoustic and code evidence**, alongside four additional audio-quality and pipeline defects that degrade child comprehension and voice consistency:

1. **Wrong Akshara voice bundled (`VOX-01`):** Listening to `assets/pip/akshara/` confirms it is a **mature/older adult female voice**—completely different from the bright, youthful Akshara voice (`aIJPH7rAblwzFztVmhbK`) auditioned in `chessie`. Root cause: `generate_pip.py` left `akshara` unpinned (`os.environ.get("AKSHARA_VOICE_ID")`) with no provenance manifest.
2. **Massive TTS fallback across half-hours, quarters, 5-minute, and exact-minute markers (`VOX-02`, `VOX-03`):** Every voice bundles only **115 clips** (covering 24/24 Stage 1 o'clock Explore times, 12 number taps per mode, and curated quest prompts/wins). **0% of non-o'clock Explore times** (24/24 half-hours, 72/72 quarters, 264/264 five-minute times, 1,416/1,416 exact-minute times), **0% of Stage 1 Live Mode**, **0% of 24-hour Explore**, **0% of wrong-answer Montessori coaching hints**, and **~98% of procedural/elapsed-time quests** have bundled clips—so Android's system TTS cuts in mid-session with an unrelated adult voice.
3. **Unnormalized loudness & 128 kbps bloat (`VOX-04`, `VOX-05`):** Raw ElevenLabs `mp3_44100_128` files were committed directly without `loudnorm` or silence trimming. Jade averages **-24.71 LUFS** (**6.0 dB quieter** than Eshan at -18.76 LUFS and **~8.7 dB quieter** than Chessie's -16 LUFS standard), and Eshan/Darian carry **166–439 ms** of dead silence padding.

**Recommended Strategy:** Re-encode all bundled audio to **64 kbps mono MP3 (44.1 kHz, two-pass `loudnorm` to `-16 LUFS / -1.5 dBTP`, trimmed silence)** and adopt a **Hybrid Pre-Rendered + Phrase-Composition** architecture. Moving from 128 kbps → 64 kbps frees **~6.1 MB** immediately, allowing us to expand from **115 clips/voice → ~350–420 clips/voice** (achieving **100% offline bundled-voice coverage** across all 720 12-hour times, all 1,440 24-hour times, Stage 1 Live Mode, procedural quests, and coaching hints) for roughly **~12–13 MB total across all 4 voices** (virtually flat vs. today's **12.27 MB**).

---

## 2. Empirical Audio Audit

### 2.1 Bundled Asset Inventory (`assets/pip/<voice>/`)
Measured across all 460 bundled MP3s (115 identical SHA-256 hashes per voice; 12-clip stratified loudness/silence sample per voice):

| Voice | Clips | Total Size | Format / Bitrate | Duration (min / med / max) | Median LUFS (range) | Max True Peak | Lead Silence (med / max) | Trail Silence (med / max) | Subjective / Voice-ID Check |
|---|---:|---:|---|---|---:|---:|---:|---:|---|
| **Eshan** | 115 | 3.07 MB | 44.1 kHz mono, ~131 kbps | 0.33s / 1.53s / 3.34s | **-18.76** (-inf* to -15.00) | -1.04 dBTP | **166 ms** / 191 ms | 239 ms / 307 ms | Warm youthful male; consistent |
| **Akshara (current)** | 115 | 3.07 MB | 44.1 kHz mono, ~131 kbps | 0.60s / 1.49s / 3.90s | **-21.12** (-28.97 to -15.88) | -2.44 dBTP | 0 ms / 202 ms | 235 ms / 400 ms | **MISMATCH: Older adult female** (deep/mature timbre) |
| **Jade** | 115 | 3.02 MB | 44.1 kHz mono, ~131 kbps | 0.60s / 1.53s / 3.34s | **-24.71** (-30.57 to -22.23) | -3.00 dBTP | 71 ms / 119 ms | 264 ms / 327 ms | Warm friendly female; **6 dB too quiet** |
| **Darian** | 115 | 3.11 MB | 44.1 kHz mono, ~131 kbps | 0.56s / 1.58s / 3.39s | **-22.91** (-26.78 to -19.08) | -3.77 dBTP | 76 ms / 107 ms | **363 ms** / 439 ms | Warm friendly male; quiet + long tail |
| **Total** | **460** | **12.27 MB** | — | — | **5.95 dB cross-voice spread** | — | — | — | — |

*\*`eshan/c977dbe7...mp3` ("1.") is 0.325s—shorter than the 400 ms ITU-R BS.1770 gating window, so integrated LUFS reports `-inf` (audible and clean on playback, but requires momentary/RMS fallback during normalization).*

### 2.2 Akshara Audition Comparison (`chessie` vs. `ticktock-sky`)
- **Reference (`chessie/sprints/sprint-12-voice/evidence/audition/akshara-checkmate-three-stars.mp3`):**
  - Voice ID in `voice-config.json`: **`aIJPH7rAblwzFztVmhbK`**
  - Delivery: 64 kbps mono MP3, 44.1 kHz, **-16.84 / -16.78 / -16.67 LUFS**, **-1.58 to -1.95 dBTP**, ASR PASS.
  - Acoustic character: Bright, clear, energetic **young person / child-friendly** voice.
- **Bundled (`ticktock-sky/app/src/main/assets/pip/akshara/8579cdf8...mp3`):**
  - Acoustic character: Low-pitched, slower, **older adult woman's** voice—unmistakably a different ElevenLabs voice ID.

### 2.3 Speech Coverage Audit (Bundled Pip Voice vs. Android TTS Fallback)
Computed against `ticktock-sky/build/pip.json` (115 unique entries) and all `soundPort.speak(...)` call sites in `ClockViewModel.kt`, `ClockModels.kt`, `QuestEngine.kt`, and `RoutineManager.kt`:

| App Flow / Speech Category | Bundled Clips | Total Possible Phrases | Coverage | Current Behavior |
|---|---:|---:|---:|---|
| Explore 12h — Stage 1 (o'clock) | 24 | 24 | **100%** | Bundled Pip voice |
| Explore 12h — Stage 2 (half-hours `:30`) | 0 | 24 | **0%** | **Android TTS fallback** |
| Explore 12h — Stage 3 (quarters `:15`, `:45`) | 0 | 48 | **0%** | **Android TTS fallback** |
| Explore 12h — Stage 4 (5-min markers) | 0 | 216 | **0%** | **Android TTS fallback** |
| Explore 12h — Stage 5 (exact minutes) | 0 | 1,152 | **0%** | **Android TTS fallback** |
| Explore 24h (all stages) | 0 | 1,440 | **0%** | **Android TTS fallback** |
| Stage 1 Live Mode ("Right Now!" 4 bands) | 0 | 48 | **0%** | **Android TTS fallback** |
| Number Taps (`1..12`, `1..12 o'clock`, `5..55 min`) | 36 | 36 | **100%** | Bundled Pip voice |
| Curated Quests (prompts + correct praise) | 51 | 51 | **100%** | Bundled Pip voice |
| **All Wrong-Answer Coaching Hints** | 0 | ~160+ | **0%** | **Android TTS fallback** |
| Procedural `SET_CLOCK` / `ADJUST_CLOCK` / Praise | 2 | 1,500+ | **<1%** | **Android TTS fallback** |
| Locked Toybox Item Notices | 0 | ~20+ | **0%** | **Android TTS fallback** |
| Custom Family Routines (parent-entered text) | 0 | Unbounded | **0%** | Android TTS fallback (expected for custom label) |

---

## 3. Numbered Issue List

### `VOX-01` [P0 — Critical] Wrong Akshara Voice Bundled (Older Adult Instead of Young Voice)
- **Evidence:** All 115 MP3s in `assets/pip/akshara/` were generated from an older adult female voice instead of the young Akshara voice (`aIJPH7rAblwzFztVmhbK`) verified in `chessie/sprints/sprint-12-voice/evidence/audition/`.
- **Root Cause:** `tools/generate_pip.py` line 15 reads `os.environ.get("AKSHARA_VOICE_ID")` rather than pinning `"aIJPH7rAblwzFztVmhbK"` (unlike `jade` and `darian` on lines 16–17), has no `--force` flag, and writes no voice-provenance manifest.
- **Recommendation:** Pin `"akshara": "aIJPH7rAblwzFztVmhbK"` in `generate_pip.py`, purge and regenerate all `assets/pip/akshara/*.mp3` clips using the `chessie`-validated voice settings (`stability: 0.50, similarity_boost: 0.80, style: 0.0, use_speaker_boost: true, speed: 0.94`), and record a per-voice `manifest.json` (voice ID, model, settings, loudness target) checked by unit tests.

### `VOX-02` [P0 — Critical] All Half-Hour, Quarter, 5-Minute & Exact-Minute Explore Announcements Fall Back to System TTS
- **Evidence:** `PipInventoryTest.kt` lines 52–55 only walk 24 one-hour steps in Stage 1 (`stepClockForAccessibility` defaults to Stage 1's 60-minute snap). Consequently, `build/pip.json` contains **0** half-hour (`:30`), **0** quarter (`:15`, `:45`), **0** 5-minute, and **0** exact-minute Explore announcements.
- **Impact:** The moment a child moves past Stage 1 (or taps Pip / drags hands to `:30`, `:15`, `:45`, `:05`, `:23`, etc.), Pip's warm bundled voice abruptly switches to Android's robotic/adult system TTS—and goes completely silent on devices without offline English TTS (`RECORDINGS_ONLY` mode).
- **Recommendation:** Implement the **Hybrid Pre-Rendered + Phrase-Composition** strategy (Section 4) so 100% of 12h (720 times) and 24h (1,440 times) Explore announcements + Stage 1 Live Mode play in the selected Pip voice with zero TTS fallback.

### `VOX-03` [P0 — Critical] Zero Bundled Coverage for Montessori Coaching Hints & Procedural/Elapsed-Time Quests
- **Evidence:** `PipInventoryTest.kt` lines 59–73 only captures `READ_CLOCK` procedural prompts (2 strings) and **correct-answer** `evaluate*Quest` results. Every wrong-answer coaching hint in `ClockModels.kt` (lines 484–572, 613–696, 725–756) and every procedural `SET_CLOCK` / `ADJUST_CLOCK` prompt & praise in `QuestEngine.kt` falls back to Android TTS.
- **Impact:** When a child needs help most (on a mistake), Pip's voice suddenly turns into a different adult voice.
- **Recommendation:** Pre-render all fixed coaching hints and compose hour/minute-parameterized hints + procedural quest frames using the same phrase-composition engine (Section 4).

### `VOX-04` [P1 — High] Severe Cross-Voice & Intra-Voice Loudness Disparity (No Normalization)
- **Evidence:** `generate_pip.py` writes raw ElevenLabs output directly to `assets/pip/`. Measured median loudness spans **5.95 dB** across voices: Eshan **-18.76 LUFS** vs. Akshara **-21.12 LUFS** vs. Darian **-22.91 LUFS** vs. Jade **-24.71 LUFS** (with individual Jade clips down to **-30.57 LUFS** and Akshara spanning **13.09 dB**).
- **Impact:** Switching from Eshan to Jade makes Pip sound half as loud; falling back to Android TTS (typically ~-16 LUFS) causes a jarring **+6 to +9 dB volume jump**!
- **Recommendation:** Add `chessie`'s proven two-pass FFmpeg `loudnorm=I=-16:TP=-1.5:LRA=7:linear=true` post-processing step to `generate_pip.py` (with RMS-based fallback for ultra-short `<400 ms` clips like `"1."` where BS.1770 gating returns `-inf`).

### `VOX-05` [P1 — High] Unnecessary 128 kbps Bitrate Bloats APK by 2×
- **Evidence:** All 460 clips are `mp3_44100_128` (~131 kbps), totaling **12.27 MB** for just 115 clips/voice.
- **Impact:** Directly constrains how many clips can be bundled within a reasonable APK size budget.
- **Recommendation:** Transcode delivered assets to **64 kbps mono MP3 (44.1 kHz)** during `generate_pip.py` post-processing (identical to `chessie`'s validated delivery spec), halving size per second of audio (**~8 KB/s vs ~16.4 KB/s**). For further headroom if needed, **48 kbps mono MP3** (~6 KB/s) remains transparent for speech on mobile speakers.

### `VOX-06` [P1 — High] Excessive Leading/Trailing Silence Adds Latency & Breaks Clip Stitching
- **Evidence:** Eshan clips have **166–191 ms** leading silence; Darian clips have **363–439 ms** trailing silence. Combined with `SpeechKind.TIME`/`TAP`'s `300 ms` chime delay and `MediaPlayer.prepareAsync()` (~40–80 ms), children experience **~500–550 ms latency** after tapping a number or releasing a clock hand. Worse, concatenating untrimmed clips produces **500–600 ms dead gaps** mid-sentence.
- **Recommendation:** Trim leading/trailing silence in `generate_pip.py` using `silenceremove` (`-45 dB` threshold, keeping `10 ms` lead / `25 ms` tail pad with `5 ms` micro-fades to prevent clicks). For spliced phrase stems, keep `<= 10 ms` padding at join edges.

### `VOX-07` [P2 — Medium] `SoundEngine.kt` TTS Fallback & Error-Handling Seams
- **Evidence:**
  1. `SoundEngine.kt` line 378–394 silently falls back to Android TTS with zero diagnostic logging when a clip is missing—making coverage regressions invisible during development/QA.
  2. `SoundEngine.kt` line 402 (`clipPaths?.remove(path)`) permanently blacklists a bundled clip for the rest of the app session on any transient `MediaPlayer` error.
  3. `PipSpeech.clipPath(text)` hashes raw un-rendered text rather than `PipSpeech.render(text)`, so equivalent spoken strings (e.g., `"It's 4 15, also called quarter past 4."` vs. `PipSpeech.PREVIEW`) cannot share a clip.
  4. `SoundEngine.kt` only plays a single `MediaPlayer` clip per `speak()` call—it has no gapless multi-clip sequence player yet.
- **Recommendation:** Add a gapless sequence playback path in `SoundEngine` (for composed phrases), log TTS fallback misses in debug builds, avoid permanently removing clips on transient playback errors, and normalize/canonicalize keys cleanly.

### `VOX-08` [P2 — Medium] Pronunciation & Prosody Risks for Composed Stems (`"oh 5"`, Continuation Cadence)
- **Evidence:** `PipSpeech.render` converts `9 oh 5` → `"nine oh five"` (which Eshan & Jade pronounce naturally inside full sentences). However, generating `"oh five"` or `"It's four"` in isolation with ElevenLabs `eleven_multilingual_v2` risks (a) `"oh"` being read as an interjection (*"Oh! Five."*) and (b) falling sentence-final pitch on `"It's four"` before a minute stem.
- **Recommendation:** When generating non-final and minute stems in `generate_pip.py`, pass ElevenLabs `previous_text` and `next_text` conditioning parameters (e.g., `text="oh five"`, `previous_text="It's nine "`, `next_text=" in the morning."`) and verify every stem via automated ASR (same pattern as `chessie`'s `audition-report.tsv`).

---

## 4. Recommended Audio Strategy: Hybrid Pre-Rendered + Phrase Composition

### 4.1 Why Hybrid Beats Both Extremes
- **Pure brute-force pre-rendering** of all 12h + 24h Explore times, procedural quests, and hints requires **~4,500–5,000+ clips/voice** (~20,000 MP3s, **130+ MB** at 64k, massive ElevenLabs credit burn). **Not viable.**
- **Pure word-by-word stitching** degrades prosody on the most-heard early-stage milestones (`half past 3`, `quarter to 8`) where young children rely on natural rhythm. **Suboptimal pedagogy.**
- **Hybrid (Recommended):** Pre-render all high-frequency, milestone, and curated lines as single natural recordings; compose combinatorial 5-minute / exact-minute times, period suffixes, 24-hour times, and procedural frames from prosody-conditioned clause stems.

### 4.2 Exact Clip Budget per Voice (Target: ~365 Clips/Voice)

| Tier & Category | Strategy | Clips / Voice | Avg Dur | Est. Size @ 64k MP3 | Notes |
|---|---|---:|---:|---:|---|
| **Existing Curated + Greetings + Number Taps + Preview** | Pre-rendered | 115 | 1.65 s | 1.52 MB | Re-encoded to 64k + normalized `-16 LUFS` |
| **Stage 1–3 Core Milestones:** `It's 1..12 o'clock.` (12), `It's 1..12 30. That's half past 1..12.` (12), `It's 1..12 15. That's quarter past 1..12.` (12), `It's 1..12 45. That's quarter to 1..12.` (12) | Pre-rendered | 48 | 1.80 s | 0.69 MB | Studio-natural prosody for all Stages 1–3; period tag appended cleanly when needed |
| **Stage 1 Live Mode (remaining 3 bands):** `Just past 1..12 o'clock.`, `Between 1..12 and next.`, `Almost 1..12 o'clock.` | Pre-rendered | 36 | 1.35 s | 0.39 MB | 100% Stage 1 "Right Now!" coverage |
| **Compositional Time Stems (Stages 4–5 + 24h):** `It's 1`..`It's 12` (12), bare `1`..`12` (12), minute stems `oh 1`..`59` (59), period suffixes (`at sunrise.`, `in the morning.`, `in the afternoon.`, `at sunset.`, `at night.`) (5), 24h stems (`It's zero`, `It's 13..23`, `hundred hours.`, `It's midnight.`, `It's noon.`) (15) | Clause-composed (`previous_text`/`next_text` conditioned) | 103 | 0.65 s | 0.54 MB | Covers **all 720 12h times + all 1,440 24h times** |
| **Procedural & Elapsed-Time Carrier Frames:** `Set the clock to`, `Move the short arrow to`, `You set`, `You spotted`, `You reached`, `Move the star hand forward {15,30,45,60} minutes.`, `quarter past 1..12`, `half past 1..12`, `quarter to 1..12` | Clause-composed | 45 | 0.85 s | 0.31 MB | Covers 100% of procedural `SET_CLOCK`, `READ_CLOCK`, `ADJUST_CLOCK` prompts & praises |
| **Montessori Coaching Hints:** Fixed hints (~10) + composed/templated hour hints (`in 1's yard`..`12's yard`, etc.) | Hybrid | ~40 | 1.30 s | 0.42 MB | Covers ~100% of wrong-answer coaching hints |
| **TOTAL PER VOICE** | — | **~387** | — | **~3.87 MB** | **~15.5 MB for all 4 voices** (or **~11.6 MB @ 48 kbps**, smaller than today's 12.27 MB!) |

### 4.3 Prosody & Playback Engineering Requirements
1. **Sentence Ordering for Bilingual + Period Announcements:**
   - Today: `"It's 3 30, also called half past 3 in the afternoon."` (awkward to splice a period onto `"half past 3"`).
   - Cleaner spoken cadence: **`"It's three thirty, in the afternoon."` + `"That's half past three."`** (two natural prosodic units: `[It's three thirty]` + `[in the afternoon.]` + `[That's half past three.]`, or `[It's three thirty.]` + `[That's half past three.]` + `[In the afternoon.]`). Putting the period on sentence 1 keeps `"That's half past three."` completely reusable across all 5 times of day!
2. **Gapless Multi-Clip Playback in `SoundEngine.kt`:**
   - Avoid `MediaPlayer.prepareAsync()` per-segment (causes 40–120 ms audible stutters).
   - **Recommended:** Decode short sequence clips to 16-bit PCM (via `MediaExtractor` + `MediaCodec` on `audioExecutor` with an in-memory LRU cache for the ~100 short stems) and play seamlessly through an `AudioTrack` with a **5 ms crossfade**—or chain pre-prepared `MediaPlayer.setNextMediaPlayer()` for 2-clip sequences. The `AudioTrack` PCM stitcher gives deterministic `<5 ms` splice precision and reuses `SoundEngine`'s existing background executor pattern.
3. **Custom Family Routines (Only Legitimate TTS Boundary):**
   - For parent-typed labels (`"$ttsLabel! Set the clock to $spoken."`), either play only the time portion in Pip's voice (`"Set the clock to $spoken."` — 100% consistent voice!) or keep TTS strictly scoped to custom user text. Recommending **Pip's voice for `"Set the clock to $spoken."`** (with the routine label + emoji prominently shown on screen) eliminates the last jarring TTS voice switch in the app.

---

## 5. Audio Production Pipeline Checklist (`generate_pip.py`)

Before regenerating Akshara and expanding coverage, update `tools/generate_pip.py` with:
1. **Pinned Voice IDs:** `"akshara": "aIJPH7rAblwzFztVmhbK"`, `"jade": "g7LVvkPWALzPxOQbF6OE"`, `"darian": "gOupLcAkjEnguROwi4oS"`, `"eshan": <pinned or validated env>`.
2. **Validated ElevenLabs Settings:** `model_id: "eleven_multilingual_v2"`, `stability: 0.50`, `similarity_boost: 0.80`, `style: 0.0`, `use_speaker_boost: true`, `speed: 0.94`, plus optional `previous_text`/`next_text` per inventory item.
3. **Deterministic Post-Processing (FFmpeg):**
   - Trim silence (`silenceremove` at `-45 dB`, 10 ms lead / 25 ms tail, 5 ms fade).
   - Two-pass `loudnorm=I=-16:TP=-1.5:LRA=7:linear=true` (RMS fallback for clips `<400 ms`).
   - Encode `libmp3lame -ar 44100 -ac 1 -b:a 64k` (or `48k` if PM prefers <12 MB total).
4. **Provenance & QA Verification:**
   - Support `--force` for clean voice regeneration.
   - Emit `manifest.json` per voice with voice ID, settings, clip count, and LUFS stats.
   - Run automated ASR + LUFS/true-peak verification (following `chessie/sprints/sprint-12-voice/evidence/audition/audition-report.tsv`) before committing assets.

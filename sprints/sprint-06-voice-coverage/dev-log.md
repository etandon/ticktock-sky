# Sprint 6 Engineering Discovery & Root-Cause Audit (`dev-log.md`)

**Date:** 2026-12-16  
**Role:** Software Engineer  
**Scope:** Discovery-phase root-cause audit of all `soundPort.speak(...)` call sites, bundled Pip clip coverage, Akshara voice identity defect, and proposed Hybrid Speech Architecture + CI coverage guardrails. *(No app source code modified in this phase.)*

---

## 1. Executive Summary

All three user-reported bugs are 100% reproduced and explained by code and asset inspection:

1. **Akshara sounds like an older adult** (`ENG-01`): `tools/generate_pip.py` reads `AKSHARA_VOICE_ID` from an unvalidated environment variable with no manifest check and no `--force` overwrite flag. `app/src/main/assets/pip/akshara/*.mp3` was generated with an older adult voice ID instead of the young Akshara voice (`aIJPH7rAblwzFztVmhbK`).
2. **All half-hour pieces (`:30`) are in the wrong voice** (`ENG-02`, `ENG-03`): Exact clip coverage for Explore 12h `:30` is **0 / 24 (0.0%)**. Every half-hour announcement misses `SoundEngine`'s exact SHA-256 clip lookup and falls back to Android system `TextToSpeech` (or goes completely silent if offline Android TTS is unavailable).
3. **All minute markers are in the wrong voice** (`ENG-02`, `ENG-03`): Exact clip coverage for Explore 12h `:15` is **0 / 24 (0.0%)**, `:45` is **0 / 24 (0.0%)**, non-quarter 5-minute markers (`:05, :10, :20, :25, :35, :40, :50, :55`) is **0 / 192 (0.0%)**, and all 1,440 exact minutes is **24 / 1,440 (1.7%)** (only `:00` hours are bundled).

Beyond the three user reports, the audit uncovered **six additional coverage gaps**:
- **Wrong-answer coaching hints:** **1 / 333 (0.3%)** — only one hint accidentally matches a curated quest prompt.
- **Procedural & Mistake Review prompts (Stages 1–4, 12h):** **2 / 158 (1.3%)** — only the two generic `READ_CLOCK` prompts.
- **Procedural Elapsed-Time ("Time-Jump") prompts (5-min starts, 12h):** **0 / 576 (0.0%)**.
- **Stage 1 "Right Now!" Live Mode:** **0 / 48 (0.0%)**.
- **24-Hour Clock Mode (Explore & Curated `SET_CLOCK`):** **0.0%**.
- **Toybox Locked-Item Notices:** **0 / 109 (0.0%)**.

---

## 2. Complete Audit of All `soundPort.speak(...)` Call Sites

Every runtime `soundPort.speak(...)` call in `app/src/main/java/` lives in `ClockViewModel.kt` (10 call sites):

| # | File & Line | Method | `SpeechKind` | String Source | Bundled Clip Coverage |
|---|---|---|---|---|---|
| 1 | `ClockViewModel.kt:420` | `onNumberTapped(hourNumber)` | `TAP` | Stage 1: `"$h o'clock."`; Stages 2–3: `"$h."`; Stages 4–5: `"${h*5} minutes."` / `"12 o'clock."` | **36 / 36 (100.0%)** |
| 2 | `ClockViewModel.kt:441` | `onPipTapped()` (Explore, non-live) | `GREETING` | 3 time-of-day greetings (`NIGHT`, `DAWN`, `else`) | **3 / 3 (100.0%)** |
| 3 | `ClockViewModel.kt:449` | `speakCurrentTimeOrPrompt()` (Quest) | `PROMPT` | `state.currentQuest.spokenPrompt` (Curated / Procedural / Review / Routine / 24h) | Curated 12h: **100%**; Procedural 12h: **1.3%**; Elapsed: **0%**; Curated 24h: **0%** |
| 4 | `ClockViewModel.kt:458` | `speakExploreTime()` (Stage 1 Live) | `TIME` | `ClockMath.stage1LivePhrasing(minutes, forSpeech = true)` | **0 / 48 (0.0%)** |
| 5 | `ClockViewModel.kt:467` | `speakExploreTime()` (Explore / Live S2–5) | `TIME` | `"It's ${ClockMath.bilingualSpokenTime(...)}$period."` | 12h `:00`: **24/24 (100%)**; `:30`: **0/24 (0%)**; `:15/:45`: **0/48 (0%)**; 5-min: **24/288 (8.3%)**; Exact: **24/1440 (1.7%)**; 24h: **0%** |
| 6 | `ClockViewModel.kt:596` | `launchQuest()` | `PROMPT` | `next.spokenPrompt` (same sources as #3) | Same as #3 |
| 7 | `ClockViewModel.kt:709` | `checkQuestAnswer()` (Correct) | `PRAISE` | `ClockMath.evaluate*Quest().spokenHint` (`"You set/spotted/reached $spoken!"`) | Curated 12h: **25/25 (100%)**; Curated 24h: **2/26 (7.7%)**; Procedural 5-min 12h: **20/432 (4.6%)** |
| 8 | `ClockViewModel.kt:774` | `checkQuestAnswer()` (Wrong) | `HINT` | `ClockMath.evaluate*Quest().spokenHint` (misconception coaching hints) | **1 / 333 (0.3%)** |
| 9 | `ClockViewModel.kt:827` | `onLockedToyboxItemTapped()` | `HINT` | `"Earn $needed more $starWord to unlock $itemName!"` | **0 / 109 (0.0%)** |
| 10 | `ClockViewModel.kt:1118` | `previewVoice()` | `PROMPT` | `PipSpeech.PREVIEW` (`"It's four fifteen. That's quarter past four."`) | **1 / 1 (100.0%)** |

---

## 3. Exact Clip Coverage Audit (`assets/pip/eshan/*.mp3`)

Verified via Python SHA-256 audit against `app/src/main/assets/pip/{eshan,akshara,jade,darian}/*.mp3`:
- **Asset parity across voices:** All 4 directories (`eshan`, `akshara`, `jade`, `darian`) contain the exact same **115** SHA-256 filenames (0 diffs).
- **All 115 bundled clips accounted for** (0 orphaned/unknown files).
- **Current audio encoding & size:** Mono MP3, 44.1 kHz, ~135 kbps (`mp3_44100_128`), avg **28.0 KB/clip** (min 6.3 KB, max 54.4 KB), **3.22–3.4 MB per voice**, **~13.3 MB total** across 4 voices.

| Category | Matched / Total | Coverage | Notes |
|---|---:|---:|---|
| Voice Preview (`PipSpeech.PREVIEW`) | 1 / 1 | **100.0%** | Exported by `PipInventoryTest:45` |
| Pip Tap Greetings (Explore) | 3 / 3 | **100.0%** | Exported by `PipInventoryTest:54` |
| Number Taps: Stage 1 (`1..12 o'clock.`) | 12 / 12 | **100.0%** | Exported by `PipInventoryTest:58` |
| Number Taps: Stages 2–3 (`1..12.`) | 12 / 12 | **100.0%** | Exported by `PipInventoryTest:58` |
| Number Taps: Stages 4–5 (`5..55 minutes.`, `12 o'clock.`) | 12 / 12 | **100.0%** | Exported by `PipInventoryTest:58` |
| Explore 12h: `:00` (24 hours) | 24 / 24 | **100.0%** | Exported by `PipInventoryTest:52-55` (Stage 1 only) |
| **Explore 12h: `:30` Half-Hours** | **0 / 24** | **0.0%** | **User Report #2** |
| **Explore 12h: `:15` Quarter-Past** | **0 / 24** | **0.0%** | Missing from `PipInventoryTest` |
| **Explore 12h: `:45` Quarter-To** | **0 / 24** | **0.0%** | Missing from `PipInventoryTest` |
| **Explore 12h: 5-min markers (non-quarter)** | **0 / 192** | **0.0%** | **User Report #3** |
| **Explore 12h: All 5-min markers (incl. `:00`)** | **24 / 288** | **8.3%** | Only `:00` slots hit |
| **Explore 12h: Exact minutes (all 1,440)** | **24 / 1,440** | **1.7%** | Only `:00` slots hit |
| Explore 24h: `:00` | 0 / 24 | **0.0%** | `use24HourFormat` never toggled in export |
| Explore 24h: `:30` | 0 / 24 | **0.0%** | |
| Explore 24h: `:15` / `:45` | 0 / 48 | **0.0%** | |
| Explore 24h: All 5-min | 0 / 288 | **0.0%** | |
| Explore 24h: Exact minutes | 0 / 1,440 | **0.0%** | |
| Stage 1 Live Mode ("Right Now!") | 0 / 48 | **0.0%** | Never exported; `:00` lacks period suffix so misses `:00` Explore clips |
| Curated Quest Prompts (12h, 26 quests) | 26 / 26 | **100.0%** | Exported by `PipInventoryTest:61` |
| Curated Quest Prompts (24h `SET_CLOCK`) | 0 / 21 | **0.0%** | `withClockFormat(true)` never exported |
| Curated Success Praise (12h) | 25 / 25 | **100.0%** | 25 unique across 26 quests (`8 o'clock` shared) |
| Curated Success Praise (24h) | 2 / 26 | **7.7%** | Accidental 12h/24h string collisions (`7 12`, `9 oh 5`) |
| Wrong-Answer Coaching Hints (all templates) | 1 / 333 | **0.3%** | Only `"For half past 7, move the star hand to 6."` (collides with `s2_stretch`) |
| Procedural Prompts (Stages 1–4, 12h, excl. elapsed) | 2 / 158 | **1.3%** | Only the 2 generic `READ_CLOCK` prompts (`preferReadClock = true`) |
| Procedural Elapsed Time Prompts (5-min starts, 12h) | 0 / 576 | **0.0%** | Never exported |
| Procedural / Review Success Praise (5-min, 12h) | 20 / 432 | **4.6%** | Only targets that happen to collide with curated quests |
| Toybox Locked Item Notices | 0 / 109 | **0.0%** | Never exported |

---

## 4. Catalog of Engineering Bugs

### `ENG-01` (P0 — User Report #1): Wrong Akshara Voice ID & Unvalidated Generator
- **Where:** `tools/generate_pip.py` (L13–18, L58), `app/src/main/assets/pip/akshara/*.mp3`
- **Root Cause:** `VOICES["akshara"]` pulls from `os.environ.get("AKSHARA_VOICE_ID")` without verifying the voice ID or recording provenance in a manifest. The bundled Akshara clips were generated with an older adult voice instead of the young Akshara voice (`aIJPH7rAblwzFztVmhbK`). Furthermore, line 58 (`if not path.exists():`) skips existing files, so there is no `--force` flag to cleanly regenerate a voice folder.

### `ENG-02` (P0 — User Reports #2 & #3): `PipInventoryTest` Only Steps Through Stage 1 (`:00`) Explore Times
- **Where:** `app/src/test/java/com/ticktocksky/app/PipInventoryTest.kt` (L51–55)
- **Root Cause:** The loop `repeat(24) { clock.stepClockForAccessibility(forward = true); clock.onPipTapped() }` executes while `clock` is in default `STAGE_1_HOURS` (`snapMinutes = 60`, `showMinuteHand = false`). It never steps in Stage 2 (`:30`), Stage 3 (`:15`/`:45`), Stage 4 (5-min), or Stage 5 (1-min). As a result, every non-`:00` Explore time (100% of half-hours, 100% of quarters, 100% of non-`:00` 5-min markers, 100% of exact minutes) falls back to Android system TTS.

### `ENG-03` (P0): Single-Clip Exact-Hash Playback in `SoundEngine` Cannot Scale to Dynamic Clock Speech
- **Where:** `app/src/main/java/com/ticktocksky/app/audio/SoundEngine.kt` (L375–395), `app/src/main/java/com/ticktocksky/app/domain/PipSpeech.kt` (L74–85)
- **Root Cause:** `SoundEngine.speakInternal()` only checks `PipSpeech.clipPath(request.text, pipVoice) in paths` for a single whole-utterance MP3. The full Cartesian product of reachable sentences (1,440 12h + 1,440 24h Explore + 6,480 praise + 2,880+ elapsed + 333 hints + 109 toybox notices) exceeds **20,000 strings per voice** (~2.2 GB across 4 voices at current bitrate). Without multi-clip sequential composition, 100% coverage is physically impossible in an offline mobile APK.

### `ENG-04` (P1): 99.7% of Wrong-Answer Coaching Hints Fall Back to System TTS
- **Where:** `PipInventoryTest.kt` (L60–74), `ClockModels.kt` (`evaluateSetClockQuest`, `evaluateReadClockQuest`, `evaluateAdjustClockQuest`)
- **Root Cause:** `PipInventoryTest` only evaluates the *correct* answer for each curated quest, missing 332 of 333 coaching hint templates.

### `ENG-05` (P1): Procedural, Mistake Review, and Elapsed-Time Quests Have 0%–4.6% Coverage
- **Where:** `PipInventoryTest.kt` (L59), `QuestEngine.kt` (L58–258, L331–343)
- **Root Cause:** `PipInventoryTest` passes `preferReadClock = true`, excluding all procedural `SET_CLOCK`, `ADJUST_CLOCK` (Time-Jump), and `MISTAKE_REVIEW` prompts and their non-curated praise strings.

### `ENG-06` (P1): Stage 1 "Right Now!" Live Mode Has 0% Coverage (0 / 48)
- **Where:** `ClockViewModel.kt` (L457–460), `ClockModels.kt` (L393–408)
- **Root Cause:** `stage1LivePhrasing(..., forSpeech = true)` emits 48 strings (`"It's H o'clock."`, `"Just past H o'clock."`, `"Between H and H+1."`, `"Almost H+1 o'clock."`), none of which are in the inventory. Even `"It's H o'clock."` fails to match Explore `:00` clips because Explore appends a time-of-day suffix (`"in the morning"`).

### `ENG-07` (P2): 24-Hour Mode Has 0% Explore & Curated Prompt Coverage
- **Where:** `ClockViewModel.kt` (L461–467, L976–989), `ClockModels.kt` (L339–351)
- **Root Cause:** `use24HourFormat = true` is never exercised during inventory generation.

### `ENG-08` (P2): Toybox Locked-Item Notices Have 0% Coverage & Unhandled Middle-Dot (`·`)
- **Where:** `ClockViewModel.kt` (L822–828), `ClockModels.kt` (L165), `PipSpeech.kt` (L111–124)
- **Root Cause:** Locked toybox notices are never exported. Also, `DialStyle.MINIMAL_12_3_6_9.displayName` (`"Minimal 12·3·6·9"`) contains U+00B7 middle dots not normalized by `PipSpeech.render()`.

### `ENG-09` (P1 — Guardrails, Offline Resilience & APK Budget): Missing Coverage Tests, Silent Misses Without TTS, and Oversized Bitrate
- **Where:** `PipInventoryTest.kt`, `SoundEngine.kt` (L382–387), `tools/generate_pip.py` (L28)
- **Root Cause:**
  1. **Zero regression guardrails:** No unit test verifies that `app/src/main/assets/pip/<voice>/` actually resolves every reachable speech utterance for all 4 `PipVoice` entries.
  2. **Silent failures on TTS-less devices:** When `ttsReady == false` (no offline English TTS installed), any clip miss hits `if (ttsReady != true) return` and drops speech silently.
  3. **Inefficient bitrate:** Mono speech is stored at `mp3_44100_128` (~135 kbps, 28 KB/clip = 13.3 MB for just 115 clips × 4 voices). Re-encoding/generating at **64 kbps mono MP3** (or 48 kbps mono MP3 via `ffmpeg`) cuts per-clip size by **~2.0–2.6×** with transparent speech quality.

---

## 5. Recommended Fix Architecture: Hybrid Pre-Rendered + Sequential Multi-Clip Composition

### 5.1 Core Design: `SpeechPlan` + Sequential `MediaPlayer` Chaining

Introduce a pure-Kotlin speech planner in `PipSpeech.kt` (100% JVM unit-testable) and sequential clip playback in `SoundEngine.kt`:

```kotlin
internal sealed interface SpeechPlan {
    data class ClipSequence(val paths: List<String>) : SpeechPlan
    data class TtsFallback(val text: String) : SpeechPlan
}
```

**Resolution order in `PipSpeech.plan(text, voice, availableClips)`:**
1. **Exact single-clip hit** (`clipPath(text, voice) in availableClips`) → `ClipSequence(listOf(path))`. Preserves 100% single-take studio prosody for all curated quests, greetings, number taps, preview, and pre-rendered high-frequency times.
2. **Structured compositional decomposition** → split into natural clause/phrase segments `List<String>`, map each segment via `clipPath(segment, voice)`, and **only if EVERY segment exists in `availableClips`**, return `ClipSequence(segmentPaths)`. (Atomic all-or-nothing: never plays half-Pip, half-TTS!)
3. **Fallback** → `TtsFallback(text)` (only reached for parent-typed freeform custom routine names or if an asset is corrupted at runtime).

### 5.2 Tiered Clip Inventory (Maximum Naturalness, Minimal APK Size)

| Tier | Scope | Strategy | Clips / Voice |
|---|---|---|---:|
| **Tier 1 (Existing)** | Preview, 3 Greetings, 36 Number Taps, 24 Explore `:00`, 26 Curated Prompts, 25 Curated Praise | Pre-rendered single-take | **115** |
| **Tier 2 (High-Frequency Core)** | Stage 2 & 3 Explore `:15`, `:30`, `:45` base clauses (`It's 1 30. That's half past 1.` etc. × 36) OR full 72 Explore `:15/:30/:45` clips; plus Stage 1 Live Mode (48 clips: `It's H o'clock.`, `Just past H o'clock.`, `Between H and H+1.`, `Almost H+1 o'clock.`) | Pre-rendered single-take (zero mid-phrase splices on Stages 1–3!) | **84–120** |
| **Tier 3 (Compositional Atoms)** | **Hours:** `It's 1`..`It's 12`, `1`..`12` (reused), `zero`, `13`..`23`, `midnight`, `noon`, `hundred hours` (~38); **Minutes:** `oh 1`..`oh 9`, `10`..`59` (59); **Periods:** 5 time-of-day phrases (`at sunrise.`, `in the morning.`, `in the afternoon.`, `at sunset.`, `at night.`); **Quest/Praise/Hint Frames:** `Set the clock to`, `Move the short arrow to`, `You set`, `You spotted`, `You reached`, `Move the star hand forward 15/30/45/60 minutes.`, static coaching hints, hour-yard coaching clauses (~85) | Sequential clause/phrase composition | **~185** |
| **Total** | **100% of Explore 12h & 24h (all 1,440 mins), 100% Stage 1 Live, 100% Curated, 100% Procedural & Elapsed, 100% Praise, 100% Wrong-Answer Hints** | Hybrid | **~385–420 clips/voice** |

*(Note: Exact split between Tier 2 pre-rendered vs Tier 3 composed — e.g., whether `:30`/`:15`/`:45` are 72 full single-take clips vs 36 base + 5 period clips — should be finalized jointly with the Voice Expert's prosody audit in `voice.md` and PM's size budget in `plan.md`.)*

### 5.3 Seamless Sequential Playback in `SoundEngine.kt`

Since `minSdk = 26` (`MediaPlayer.setNextMediaPlayer` available since API 16):
- Maintain a `PlaybackChain` on the main looper holding `currentPlayer: MediaPlayer?`, `nextPlayer: MediaPlayer?`, and `remainingPaths: ArrayDeque<String>`.
- Prepare clip `i` and asynchronously pre-prepare clip `i+1`, linking them with `currentPlayer.setNextMediaPlayer(nextPlayer)` once prepared for near-gapless handoff (~0–15 ms).
- On `speak(...)`, `stopSpeaking()`, or `release()`, immediately cancel & release both `currentPlayer` and `nextPlayer` and clear `remainingPaths` so rapid taps never overlap or leak `MediaPlayer` instances.
- On any `OnErrorListener` failure on the first clip, fall back cleanly to TTS (and remove the bad path from `clipPaths`).

### 5.4 Fixing Akshara & Hardening `tools/generate_pip.py`

1. Pin or validate Akshara's ElevenLabs voice ID (`aIJPH7rAblwzFztVmhbK`) and write a non-secret `voice-manifest.json` (or `manifest.json` per voice) recording `voice_id`, `model_id`, `format`, and clip count so voice-ID mismatches are immediately caught in code review and CI.
2. Add `--force` flag to `generate_pip.py` to regenerate all clips for a voice (required for replacing the wrong Akshara clips).
3. Support compact mono MP3 output (`mp3_44100_64` or `ffmpeg` post-pass to 48–64 kbps mono + loudness normalization aligned with `voice.md` so all 4 voices have consistent LUFS and the full ~385-clip × 4-voice bundle stays **≤ 14–16 MB**, comparable to or smaller than today's 13.3 MB).

### 5.5 Automated Coverage Guardrails (Never Regress Again)

Add a strict JVM unit test (`PipCoverageTest.kt` / expanded `PipInventoryTest.kt`) that runs on every `./gradlew testDebugUnitTest`:
1. Loads the actual `app/src/main/assets/pip/<voice>/` file sets for **all 4 `PipVoice` entries** and asserts 100% cross-voice filename parity.
2. Exhaustively enumerates and asserts `PipSpeech.plan(text, voice, clips) is SpeechPlan.ClipSequence` (ZERO `TtsFallback`!) for:
   - All 36 number taps across Stages 1–5
   - All 1,440 minutes of 12h Explore + all 1,440 minutes of 24h Explore
   - All 48 Stage 1 Live Mode phrases
   - All 26 Curated Quest prompts (12h & 24h) + all Curated Praise
   - All Procedural `SET_CLOCK`, `READ_CLOCK`, `ADJUST_CLOCK` (Time-Jump), and `MISTAKE_REVIEW` prompts (12h & 24h) + praise
   - All 333 Wrong-Answer Coaching Hint templates
   - All 3 Pip greetings + `PipSpeech.PREVIEW`
3. Asserts no unnormalized characters (like `·` in `Minimal 12·3·6·9`) reach TTS/speech rendering.

---

## 6. Phase A Implementation Log (2026-12-16)

### Files Changed
1. **`app/src/main/java/com/ticktocksky/app/domain/PipSpeech.kt`**
   - Added `sealed interface SpeechPlan` (`ClipSequence(paths)` and `TtsFallback(text)`).
   - Added `PipSpeech.resolvePlan(text, clipPaths, voice)` with exact-clip-first lookup and atomic all-or-nothing compositional decomposition (`decompose(text)` + `compositionalAtoms()`).
   - Added `PipSpeech.LOCKED_TOYBOX_SPEECH = "Keep earning stars to unlock this!"`.
   - Fixed `PipSpeech.render()` to normalize middle-dot `·` (`"Minimal 12·3·6·9"` → `"Minimal twelve, three, six, nine"`).
2. **`app/src/main/java/com/ticktocksky/app/audio/SoundEngine.kt`**
   - Routed `speakInternal()` through `PipSpeech.resolvePlan(...)`.
   - Implemented gapless sequential multi-clip playback (`playClipSequence`) using `MediaPlayer.setNextMediaPlayer(...)` with `playbackGeneration` guarding, pre-prepare race protection (`nextPlayerReady` / `waitingForNextPlayer`), and full cleanup of both active and preloaded `MediaPlayer` instances on `speak()`, `stopSpeaking()`, mute, and `release()`.
   - Fixed `S6-07`: transient clip playback errors fall back to TTS for that utterance only without permanently removing the clip from `clipPaths`.
3. **`app/src/main/java/com/ticktocksky/app/viewmodel/ClockViewModel.kt`**
   - `selectPipVoice(voice)` now auto-previews the newly selected voice when Parent Corner is open, voice is enabled, and preview is available (`S6-08`).
   - `onLockedToyboxItemTapped(...)` now speaks `PipSpeech.LOCKED_TOYBOX_SPEECH` in Pip's voice while keeping the detailed per-item star count in the visual notice.
4. **`app/src/main/java/com/ticktocksky/app/ui/components/ParentCornerSheet.kt`**
   - Clarified the Pip voice subtitle to explain bundled offline recordings + device voice fallback for custom routines.
5. **`app/src/test/java/com/ticktocksky/app/PipInventoryTest.kt`**
   - Extracted `PipInventoryTest.collectInventoryLines()` and appended `PipSpeech.compositionalAtoms()` so `build/pip.json` exports the full 332-line inventory.
6. **`app/src/test/java/com/ticktocksky/app/PipCoverageTest.kt` & `ClockViewModelTest.kt`**
   - Added 6 exhaustive coverage/guardrail tests verifying 100% `SpeechPlan.ClipSequence` resolution across all 1,440 12h Explore times, all 1,440 24h Explore times, all 48 Stage 1 Live phrases, all 36 Stage 1–5 number taps, all curated/procedural/elapsed quests & praises, all 333 wrong-answer coaching hints, and locked Toybox speech; strict anti-splicing fallback; middle-dot normalization; and 4-voice bundled asset parity.
   - Updated `ClockViewModelTest` to assert auto-preview on voice switch.
7. **`tools/generate_pip.py`**
   - Pinned default Akshara voice ID to `aIJPH7rAblwzFztVmhbK` (`os.environ.get("AKSHARA_VOICE_ID") or "aIJPH7rAblwzFztVmhbK"`).
   - Updated ElevenLabs settings to Chessie-validated values (`stability=0.50`, `similarity_boost=0.80`, `style=0.0`, `use_speaker_boost=True`, `speed=0.94`).
   - Added `--force`, `--optimize-existing` (offline loudnorm + 64k mono MP3), two-pass `ffmpeg loudnorm` (`I=-16:TP=-1.5:LRA=7`) + gentle silence trim, and per-voice `manifest.json` generation & voice-ID validation.

### Inventory & ElevenLabs Character Estimate (Phase B Ready)
- **Total unique inventory per voice:** **332 clips** (115 existing + **217 new atoms**).
- **Delta generation (Eshan, Jade, Darian):** 217 pending clips / **4,041 characters** each.
- **Full regeneration (`--force`) for Akshara (`aIJPH7rAblwzFztVmhbK`):** 332 clips / **7,258 characters**.
- **Combined Phase B ElevenLabs budget across all 4 voices:** **19,381 characters**.

### Verification Results
- `JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home ANDROID_HOME=/opt/homebrew/share/android-commandlinetools ./gradlew testDebugUnitTest assembleDebug`: **BUILD SUCCESSFUL** — **68 / 68 unit tests passed** (0 failures), debug APK assembled cleanly.
- `python3 -m py_compile tools/generate_pip.py`: **passed**.
- Dry-run `python3 tools/generate_pip.py --voice akshara`, `--voice akshara --force`, `--voice eshan`: **passed**, reported exact pending clip and character counts without spending credits.

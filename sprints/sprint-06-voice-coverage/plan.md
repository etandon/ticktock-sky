# Sprint 6 · Voice Identity & Full Clock Speech Coverage

**Status:** Discovery Complete — Ready for Implementation
**Decision:** Fix voice identity and achieve ~100% offline Pip-voice coverage across all 5 Montessori stages via a **Hybrid Composable Clip Sequencer + Targeted Audio Regeneration**, delivered in two explicit phases:
- **Phase A (Code & Tooling — ships immediately, no API key):** Composable multi-clip playback in `SoundEngine`/`PipSpeech`, expanded curriculum + atom export in `PipInventoryTest`, pinned Akshara voice ID (`aIJPH7rAblwzFztVmhbK`) & manifest verification in `generate_pip.py`, local `ffmpeg` bitrate/loudness normalization for existing clips, and zero-regression JVM coverage tests.
- **Phase B (Audio Generation — requires `ELEVENLABS_API_KEY`, gates Play Store release):** Full regeneration of `akshara` with the young voice ID (`aIJPH7rAblwzFztVmhbK`) and delta generation of the ~175–205 new reusable speech atoms across all 4 voices (`eshan`, `akshara`, `jade`, `darian`).

---

## 1. Triggering User Reports & Root Causes

| # | User Report | Verified Root Cause | Fix Phase |
|---|---|---|---|
| 1 | **Akshara voice sounds like an old person** instead of a young person | `tools/generate_pip.py` left `akshara` unpinned (`os.environ.get("AKSHARA_VOICE_ID")`) with no voice-ID manifest or verification. `assets/pip/akshara/*.mp3` was generated with an older adult voice instead of the young Akshara voice (`aIJPH7rAblwzFztVmhbK` from `chessie`). | Phase A (pin + manifest) + Phase B (regenerate `akshara`) |
| 2 | **All half-hour pieces are not in the correct voice** | `PipInventoryTest.kt` walks 24 steps while `ClockViewModel` is in `STAGE_1_HOURS` (`snapMinutes = 60`), exporting only `:00` lines. **0 of 24** half-hour (`:30`) Explore lines exist in `assets/pip/`, so `SoundEngine` falls back to Android system TTS. | Phase A (composer + inventory) + Phase B (generate atoms) |
| 3 | **All minute markers are not in the correct voice** | Same inventory gap: while numeral taps (`5 minutes.`..`55 minutes.`) were exported, **0 of 48** quarter-hour, **0 of 192** five-minute, and **0 of 1,152** exact-minute Explore lines exist. Dragging to any minute marker falls back to Android system TTS. | Phase A (composer + inventory) + Phase B (generate atoms) |

---

## 2. Quantified Coverage Audit (Current Baseline)

### Current Bundled Assets (`app/src/main/assets/pip/`)
- **Clips per voice:** **115** MP3 files (460 files total across `akshara`, `darian`, `eshan`, `jade`).
- **Audio format:** Mono 44.1 kHz MP3 at **128 kbps** (~27.3 KiB/clip avg, ~1.7 s avg).
- **Current total asset footprint:** **12.28 MiB** (`12,871,834` bytes: Akshara 3.07 MiB, Darian 3.12 MiB, Eshan 3.07 MiB, Jade 3.02 MiB).

### Exact Spoken-Line Coverage Gaps Across the App

| Speech Surface | Unique Lines | Covered Today | Missing Today | Notes |
|---|---:|---:|---:|---|
| Preview + Pip Greetings (Explore) | 4 | 4 | **0** | 100% covered |
| Number Taps (Stages 1–5: `1 o'clock.`, `1.`, `5 minutes.`..`55 minutes.`) | 35 | 35 | **0** | 100% covered |
| Curated Story Quests — Prompts + Success Praise (26 quests, 12h) | 52 | 52 | **0** | 100% covered (24h curated prompts = 0 covered) |
| Explore 12h `:00` (Stage 1–5) | 24 | 24 | **0** | Covered by 24-step Stage 1 walk |
| **Explore 12h `:30` Half-Hours (Stages 2–5)** | **24** | **0** | **24** | **User Report #2 — 0% covered** |
| **Explore 12h `:15` & `:45` Quarters (Stages 3–5)** | **48** | **0** | **48** | **User Report #3 — 0% covered** |
| **Explore 12h Other 5-Min Markers (`:05,:10,:20,:25,:35,:40,:50,:55`)** | **192** | **0** | **192** | **User Report #3 — 0% covered** |
| **Explore 12h Exact Non-5 Minutes (Stage 5)** | **1,152** | **0** | **1,152** | **User Report #3 — 0% covered** |
| **Explore 24h Mode (all 1,440 minutes)** | **1,440** | **0** | **1,440** | 0% covered (`:00` = 24, `:30` = 24, quarters = 48, 5s = 192, exact = 1,152) |
| **Stage 1 "Right Now!" Live Mode** | **48** | **0** | **48** | `It's H o'clock.` / `Just past...` / `Between...` / `Almost...` |
| **Diagnostic Coaching Hints (Wrong Answers, Stages 1–5)** | **333** | **1** | **332** | 99.7% fall back to Android TTS! |
| **Procedural & Mistake-Review `SET_CLOCK` Prompts (12h)** | **732** | **0** | **732** | S1: 24, S2: 12, S3: 24, S4: 96, S5: 576 |
| **Quest Success Praise (`You set/spotted/reached ...!`, 12h)** | **2,160** | **25** | **2,135** | Only curated quest targets covered |
| **Elapsed-Time ("Time-Jump") Prompts (Stages 2–5, 12h)** | **2,880** | **0** | **2,880** | 720 start times × 4 deltas (`+15, +30, +45, +60`) |
| Dynamic Locked Toybox Notices (`Earn N more star(s)...`) | ~100+ | 0 | ~100+ | Low-frequency; can simplify to generic or compose |
| Custom Family Routines (parent-typed labels) | Unbounded | 0 | Unbounded | Inherently dynamic; stays on offline Android TTS |

**Key takeaway:** Today's 115 clips cover **100% of Stage 1 Explore and Curated Quest happy-paths**, but **0% of Stage 2–5 Explore dragging**, **0% of Live Mode**, **0% of 24h Mode**, **0% of Procedural/Elapsed quests**, and **0.3% of Diagnostic Hints**.

---

## 3. Product / Architecture / Size / Cost Trade-Off

| Strategy | Coverage Achieved | Clips / Voice | Total Asset Size (4 voices) | ElevenLabs Cost (All 4 Voices) | Verdict |
|---|---|---:|---:|---:|---|
| **Option 1: Whole-sentence expansion (Explore S2–S4 only)** | Fixes `:30`, `:15/:45`, `:05s` in 12h Explore. Still misses Stage 5 exact mins, 24h, Live, Hints, Procedural, Elapsed. | 379 | ~40.5 MiB @ 128k / ~15.2 MiB @ 48k | ~46,000 chars | **Reject** — leaves Stage 5, Hints, and Quests broken while bloating APK. |
| **Option 2: Naive full-sentence coverage (all surfaces)** | 100% of deterministic lines. | ~9,000+ | ~960 MiB @ 128k / ~360 MiB @ 48k | ~1,500,000+ chars | **Reject** — impossible APK size and API cost. |
| **Option 3: Hybrid Composable Clip Sequencer + Bitrate Optimization (Recommended)** | **100%** of 12h & 24h Explore (all 1,440 mins: `:00`, `:30`, `:15/:45`, `:05s`, exact `:01–:59`), Stage 1 Live, Curated/Procedural/Review/Elapsed Quests, Praise, and Diagnostic Hints. | **~290–320** (115 core + ~175–205 atoms) | **~8.5–10.5 MiB @ 48 kbps mono** (~11.5–13.5 MiB @ 64 kbps mono) | **~17,000–20,000 chars** (~8k Akshara full regen + ~10k delta for Eshan/Jade/Darian) | **SELECT** — Solves all 3 user reports + eliminates hint/quest/24h/live TTS seams while keeping APK **smaller than or equal to today**. |

### Why Hybrid Composition Works for Clock Speech
- **Keep pre-rendered whole sentences** for the highest-frequency & expressive lines: all 115 existing curated quests, greetings, preview, `:00` Explore lines, and numeral taps, plus natural prosody cores for half-hours (`half past 1`..`12`) and quarters (`quarter past 1`..`12`, `quarter to 1`..`12`).
- **Compose dynamic times & templates** from clean phrase atoms (`SoundEngine` plays an ordered `List<String>` back-to-back with gapless/short-pause transitions):
  - **12h Explore (`It's <time> <period>.`):** 12 hour leads (`It's 1`..`It's 12`) + 56 minute tails (`oh 1`..`59`) + 12 half-hour cores + 24 quarter cores + 5 period tails (`at sunrise.`, `in the morning.`, `in the afternoon.`, `at sunset.`, `at night.`) = **~109 atoms** cover all **1,440 minutes** of 12h Explore!
  - **24h Explore:** Add 24 whole-hour 24h clips + 12 extra hour leads (`It's zero`, `It's 13`..`It's 23`) = **~36 atoms** cover all **1,440 minutes** of 24h Explore!
  - **Stage 1 Live Mode:** 36 new clips (`Just past H o'clock.`, `Between H and nextH.`, `Almost H o'clock.`) + reuse `It's H o'clock.`.
  - **Procedural / Review / Elapsed Quests & Praise:** ~10 lead-in/tail atoms (`Set the clock to`, `Move the short arrow to`, `You set`, `You spotted`, `You reached`, `Move the star hand forward 15/30/45/60 minutes.`) + shared time atoms.
  - **Diagnostic Hints:** ~8 static hints + ~15 template lead-ins + shared hour/yard/minute atoms (~35 atoms total replace 332 missing hint sentences!).
- **Strict Anti-Splicing Rule (carried from Sprint 05):** Never splice a recorded Pip clip with Android system TTS in the same utterance. If *any* atom in a planned sequence is missing from assets, the entire utterance falls back cleanly to offline Android TTS.

---

## 4. APK / AAB Size Budget

| Metric | Current Baseline (v2.2.15 / code 10) | Sprint 6 Target | Hard Ceiling |
|---|---:|---:|---:|
| Audio bitrate & channels | 128 kbps, 44.1 kHz, mono MP3 | **48–64 kbps, 44.1 kHz (or 24 kHz), mono MP3** (Voice Expert to confirm 48k vs 64k) | 64 kbps mono |
| Bundled Pip assets (`assets/pip/`) | **12.28 MiB** (460 files) | **≤ 11.0 MiB** @ 48 kbps (≤ 13.5 MiB @ 64 kbps) for ~1,200 files | **15.0 MiB** |
| Net APK/AAB delta vs. baseline | 0 MiB | **-1.3 MiB to +1.2 MiB** | **+3.0 MiB max** |
| Network permissions / cloud runtime | Zero | Zero (100% offline) | Zero |

*Cost-free optimization:* Existing Eshan, Jade, and Darian MP3s (345 files) can be transcoded and loudness-normalized (`loudnorm`) locally with `ffmpeg` at **$0 ElevenLabs API cost**, immediately freeing ~5.5–6.5 MiB to absorb all new speech atoms.

---

## 5. Prioritized Sprint 6 Backlog

### MUST (Release Blockers — All 3 User Reports + Zero-Regression Guardrails)

| ID | Title | Phase | Owner | Acceptance Criteria |
|---|---|---|---|---|
| **PM-01** | **Pin Akshara Voice ID & Add Voice Manifest Verification** | Phase A (Code) + Phase B (Audio) | Engineer + Voice Expert | 1. `tools/generate_pip.py` defaults `akshara` to `aIJPH7rAblwzFztVmhbK` and writes/validates a per-voice `manifest.json` (`voice_id`, `model_id`, `voice_settings`, `bitrate`, `clip_count`).<br>2. `--force` / `--voice-changed` mode cleanly replaces stale clips when a voice ID changes.<br>3. *(Phase B)* All `assets/pip/akshara/*.mp3` regenerated with `aIJPH7rAblwzFztVmhbK` and verified by listening check to sound young and age-appropriate. |
| **PM-02** | **Composable Multi-Clip Sequencer in `SoundEngine` & `PipSpeech`** | Phase A (Code) | Engineer | 1. `PipSpeech.resolveClipSequence(text, voice, availablePaths)` is pure-Kotlin and JVM-testable.<br>2. Prefers exact full-sentence MP3 when present; otherwise resolves a deterministic sequence of atomic clips.<br>3. All-or-nothing guarantee: if *any* clip in the sequence is missing, returns `null` and falls back to offline Android TTS for the entire utterance (zero Pip+TTS splicing).<br>4. `SoundEngine` plays clip sequences cleanly with immediate cancellation on `stopSpeaking()`, mute, rapid drags/taps (10 rapid taps end cleanly on last clip), and app backgrounding. |
| **PM-03** | **Full Clock Explore Coverage (Half-Hours, Quarters, 5-Min & Exact Minutes, 12h + 24h)** | Phase A (Code) + Phase B (Audio) | Engineer + Voice Expert | 1. `PipInventoryTest.kt` exports all required core lines + reusable time/period atoms.<br>2. 100% of all **1,440 minutes** in 12h Explore (including all 24 `:30` half-hours, 48 `:15/:45` quarters, 192 5-min markers, 1,152 exact minutes) and all **1,440 minutes** in 24h Explore resolve to Pip clip sequences.<br>3. *(Phase B)* All delta atoms generated for all 4 voices; zero Android TTS fallback on any Explore drag or tap. |
| **PM-04** | **Stage 1 Live Mode, Story Quest (Procedural/Review/Elapsed), Praise & Diagnostic Hint Coverage** | Phase A (Code) + Phase B (Audio) | Engineer | 1. 100% of Stage 1 Live Mode phrases (48 lines), Procedural/Review `SET_CLOCK` prompts, Elapsed-Time prompts, Success Praise (`You set/spotted/reached ...!`), and all 333 Diagnostic Hints resolve to Pip clips or clip sequences.<br>2. Only parent-typed Custom Family Routines (unbounded user text) remain on offline Android TTS. |
| **PM-05** | **Automated Zero-Regression Coverage & Asset Parity Test Suite** | Phase A (Code) | Engineer + QA | 1. New JVM unit tests verify 100% clip-plan resolution across all 1,440 12h & 24h Explore minutes, all 48 Live Mode phrases, all 26 curated quests, sampled procedural/elapsed/review quests, and all 6 `MisconceptionTag` hint branches.<br>2. Asset parity test verifies all 4 voice folders have identical filenames, non-empty valid MP3s, and valid manifest metadata.<br>3. `./gradlew testDebugUnitTest assembleDebug` passes green with zero regressions. |
| **PM-06** | **Audio Bitrate & Loudness Normalization Within APK Size Budget** | Phase A (Tooling) + Phase B (Assets) | Voice Expert + Engineer | 1. `generate_pip.py` outputs/transcodes to agreed mono bitrate (48 or 64 kbps) and consistent loudness target (e.g. -16 LUFS) via `ffmpeg` so stitched atoms and full sentences match seamlessly in volume.<br>2. Total `assets/pip/` size stays **≤ 15.0 MiB** hard ceiling (target **≤ 11.0 MiB @ 48k**). |

### SHOULD (High-Value Polish — Ship If Time Permits Without Risking MUST)

| ID | Title | Phase | Owner | Acceptance Criteria |
|---|---|---|---|---|
| **PM-07** | **Locked Toybox Generic Pip-Voice Line** | Phase A (Code) + Phase B (Audio) | UX + Engineer | Replace dynamic `"Earn $needed more $starWord to unlock $itemName!"` TTS fallback with a warm generic recorded Pip line (e.g., `"Keep earning stars to unlock this surprise!"`) while keeping the exact star count visible in the on-screen toast, eliminating another jarring TTS seam. |
| **PM-08** | **Parent Corner Voice Preview Clarity & Switching Feedback** | Phase A (Code) | UX + Engineer | Tapping a voice chip (`Eshan`, `Akshara`, `Jade`, `Darian`) in Parent Corner clearly indicates the active voice and makes auditioning effortless (e.g., auto-preview or immediate "Try Pip's voice" with zero overlap/glitches). |
| **PM-09** | **Pin `PIP_VOICE_ID` (Eshan) Validation in Manifest** | Phase A (Code) | Engineer | Record Eshan's voice ID/fingerprint in `manifest.json` alongside Akshara, Jade, and Darian so future regenerations can never accidentally drift Eshan's voice either. |

### WON'T (Explicitly Out of Scope for Sprint 6)

| ID | Out-of-Scope Item | Rationale |
|---|---|---|
| **PM-10** | **Cloud/runtime TTS or downloadable voice packs** | Violates 100% offline, zero-network-permission Play Store & privacy commitments. |
| **PM-11** | **Recording parent-typed Custom Family Routine labels** | Unbounded user-entered text cannot be pre-rendered offline; stays on local Android TTS (with existing `sanitizeForTts`). |
| **PM-12** | **Adding a 5th Pip voice or changing curriculum/stage progression rules** | Scope creep; Sprint 6 is strictly about fixing voice identity and closing coverage gaps for the 4 existing voices. |

---

## 6. Release Gate & Rollout Plan

1. **Phase A Sign-Off (Code Complete — Ready Now):**
   - All Phase A items (`PM-01` tooling, `PM-02`, `PM-03` code, `PM-04` code, `PM-05`, `PM-06` tooling) merged and passing:
     ```bash
     JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home \
     ANDROID_HOME=/opt/homebrew/share/android-commandlinetools \
     ./gradlew testDebugUnitTest assembleDebug
     ```
   - `build/pip.json` reviewed and exact ElevenLabs character count printed by `python3 tools/generate_pip.py --voice <v>` (dry-run without `--generate`).
2. **Phase B Execution (User-Run with `ELEVENLABS_API_KEY`):**
   - Run `generate_pip.py --voice akshara --force --generate --limit 3` → listen to Akshara preview/greeting to confirm young voice before full batch.
   - Run full `--generate` for `akshara`, and delta `--generate` for `eshan`, `jade`, `darian` (~17k–20k chars total).
   - Run local `ffmpeg` normalization/bitrate pass on legacy clips and verify `assets/pip/` ≤ 15.0 MiB.
3. **Post-Phase-B Listening & QA Sign-Off (Required Before Play Upload):**
   - QA verifies on device/emulator in **airplane mode**:
     - Akshara sounds young across Preview, Explore, and Quests.
     - Half-hours (`:30`), quarters (`:15`, `:45`), 5-min markers, and exact minutes in Explore (12h & 24h) all play in the selected Pip voice with natural pacing and zero audible volume jumps or TTS fallback.
     - Wrong-answer diagnostic hints, Stage 1 Live Mode, and Procedural/Elapsed quests all play in the selected Pip voice.
   - Proposed Play release bump after Phase B sign-off: **2.2.16 (versionCode 11)** via `play-store/build-play-release.sh`.

# Sprint 6 — Voice Identity & Full Clock Speech Coverage

**Status:** COMPLETE — Phase A & Phase B QA PASS (All 4 Voices Regenerated/Expanded, 100% Coverage Verified)
**App:** TickTock Sky (`ticktock-sky/`) — Android analog-clock learning app for ages ~5–8
**Triggering User Reports:**
1. **Akshara voice sounds like an old person** instead of a young person (confirmed: `assets/pip/akshara/*.mp3` contains an older adult voice, whereas the young Akshara voice in `chessie` is `aIJPH7rAblwzFztVmhbK`).
2. **All half-hour pieces are not in the correct voice** (fall back to system Android TTS instead of the selected Pip voice).
3. **All minute markers are not in the correct voice** (fall back to system Android TTS instead of the selected Pip voice).

## Consolidated Issue Backlog (from UX, Voice, PM, Engineer)
| ID | Priority | Category | Issue | Root Cause |
|---|---|---|---|---|
| **S6-01** | **P0** | Voice / Tooling | Akshara voice sounds like an older adult instead of a young child | `tools/generate_pip.py` left `akshara` unpinned (`AKSHARA_VOICE_ID` env var) with no voice-ID manifest or `--force` regenerate; `assets/pip/akshara/` was generated with the wrong voice ID instead of `aIJPH7rAblwzFztVmhbK`. |
| **S6-02** | **P0** | Coverage / UX | All half-hour Explore times (`:30`, 0/24) drop to robotic Android TTS | `PipInventoryTest.kt` only walked 24 steps in `STAGE_1_HOURS` (`snapMinutes = 60`), exporting only `:00` lines; `SoundEngine` only checks exact single-clip SHA-256 matches. |
| **S6-03** | **P0** | Coverage / UX | All quarter (`:15/:45`, 0/48), 5-minute (`0/192`), and exact-minute (`0/1,152`) Explore times drop to Android TTS | Same root cause: `PipInventoryTest` never exported non-`:00` Explore times, and `SoundEngine` lacks multi-clip composition. |
| **S6-04** | **P0** | Coverage / UX | 99.7% of wrong-answer coaching hints (332/333) and ~99% of procedural/elapsed/review quest prompts & praise drop to Android TTS | `PipInventoryTest` only exported curated success feedback and 2 procedural `READ_CLOCK` prompts. |
| **S6-05** | **P1** | Coverage / UX | 100% of Stage 1 Live Mode (`0/48`) and 100% of 24-Hour Mode (`0/1,440`) drop to Android TTS | Never included in `PipInventoryTest` or clip composition. |
| **S6-06** | **P1** | Audio Quality | 5.95 dB cross-voice loudness spread (`-18.8` to `-24.7 LUFS`), 128 kbps bitrate bloat (12.28 MiB for 115 clips × 4), and 166–439 ms silence padding | `generate_pip.py` writes raw ElevenLabs 128 kbps MP3s without two-pass `loudnorm`, silence trimming, or 48–64 kbps mono re-encoding. |
| **S6-07** | **P1** | Engineering / QA | Zero automated voice-coverage tests; `Minimal 12·3·6·9` middle-dot `·` not normalized in `PipSpeech.render()`; transient `MediaPlayer` errors permanently blacklist clips | Missing CI guardrails in `app/src/test/` and minor bugs in `PipSpeech.kt` / `SoundEngine.kt`. |
| **S6-08** | **P2** | UX | Parent Corner voice selection does not auto-preview, and subtitle understates fallback; Toybox locked-item notices fall back to TTS | `ParentCornerSheet.kt` / `ClockViewModel.kt` UX polish. |

## Agreed Architecture (Two-Phase Delivery)
- **Phase A (Immediate Code, Tooling & Local Audio Optimization — ships without `ELEVENLABS_API_KEY`):**
  1. **Hybrid Pre-Rendered + Composable Clip Engine (`PipSpeech.kt` + `SoundEngine.kt`)**:
     - Pure-Kotlin `SpeechPlan` (`ClipSequence(paths)` vs `TtsFallback(text)`) with strict **all-or-nothing** resolution (never splice Pip MP3 + Android TTS in one utterance).
     - Exact-clip lookup first (preserving all 115 curated single-take clips), followed by structured clause/atom decomposition for all 1,440 12h & 24h Explore times (hours, half-hours, quarters, 5-min markers, exact minutes), Stage 1 Live Mode, Procedural/Elapsed/Review quests, Praise, and Diagnostic Hints.
     - Gapless sequential multi-clip playback in `SoundEngine.kt` (`MediaPlayer.setNextMediaPlayer`) with clean cancellation on rapid taps / mute / stop / release, and no permanent blacklisting on transient error.
     - Normalize middle-dot `·` in `PipSpeech.render()`.
  2. **Expanded Inventory & Hardened Generator (`PipInventoryTest.kt` + `tools/generate_pip.py`)**:
     - Export all required full clips + compositional atoms to `build/pip.json` (with `previous_text`/`next_text` prosody hints for stems).
     - Pin Akshara's default ElevenLabs voice ID to `aIJPH7rAblwzFztVmhbK` (overridable via `AKSHARA_VOICE_ID`), use Chessie-validated voice settings, add `--force`, per-voice `manifest.json` voice-ID verification, two-pass `ffmpeg loudnorm` (`I=-16:TP=-1.5:LRA=7`), silence trimming, and 64 kbps mono MP3 encoding.
     - Local offline `--optimize-existing` pass (optional/free) to normalize & shrink existing Eshan/Jade/Darian clips.
  3. **UX Polish (`ClockViewModel.kt` / `ParentCornerSheet.kt`)**:
     - Auto-preview when switching Pip voice in Parent Corner (when voice enabled & previewable), clearer subtitle copy, and generic Pip-voice friendly locked-item notice.
  4. **Zero-Regression Coverage & Parity Tests (`PipCoverageTest.kt` + `PipSpeechTest.kt`)**:
     - Verify `PipSpeech.resolvePlan(...)` resolves 100% of reachable 12h/24h Explore times, half-hours, quarters, 5-min markers, exact minutes, Stage 1 Live, quests, praise, and wrong-answer hints into `ClipSequence` when the inventory atoms are present, and cleanly falls back to `TtsFallback` (never partial splice) when any clip is missing.
- **Phase B (ElevenLabs Audio Generation — requires `ELEVENLABS_API_KEY`):**
  - Run `python3 tools/generate_pip.py --voice akshara --force --generate` (using `aIJPH7rAblwzFztVmhbK`) and `--generate` for `eshan`, `jade`, `darian` delta atoms, then run final listening + APK size + QA gate.

## Team & Deliverables
| Role | Deliverable | Status |
|---|---|---|
| User Experience Person | [ux.md](ux.md) | Done |
| Voice Expert | [voice.md](voice.md) | Done |
| Product Manager | [plan.md](plan.md) | Done |
| Software Engineer | [dev-log.md](dev-log.md) | Done (Phase A) |
| QA Engineer | [qa-report.md](qa-report.md) | Done (Phase A PASS) |

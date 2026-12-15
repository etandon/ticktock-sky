# Sprint 05 verification

**Engineering candidate only. Listening sign-off remains open.** Tested the working tree against commit `30db3d4`, version 2.1.2 (7), min API 26, target 36. The candidate retains the same version. No upload or production signing check.

## Build and privacy

Ran from `ticktock-sky/` with Homebrew JDK 17 and the existing Android command-line SDK.

| Check | Result |
|---|---|
| Baseline JVM suite | 41 passed |
| `./gradlew testDebugUnitTest` | 53 passed, 0 failures, errors or skipped |
| `./gradlew assembleDebug` | Passed |
| `./gradlew bundleRelease` | Passed with shrinking and R8, local signing fallback |
| Debug and release merged manifests, packaged debug APK via aapt | Only the app-scoped dynamic receiver permission. TTS service query retained. No INTERNET or RECORD_AUDIO. |
| `git diff --check` | Clean |

Existing warnings include AGP 8.7.3 tested through compile SDK 35 and packaging libandroidx.graphics.path.so without stripping. No new dependency, permission, audio asset or model.

### Size in bytes

| Artifact | Baseline | Candidate | Change |
|---|---:|---:|---:|
| Debug APK | 9,832,652 | 9,849,036 | +16,384 |
| Release AAB | 2,947,905 | 2,956,843 | +8,938 |

The first incremental debug package grew by 211,456 bytes. ZIP inspection showed roughly 12 kB of additional compressed DEX entries and no new assets. Rebuilding from fresh inputs removed the large packaging difference. Both comparable builds are under the 100 KiB investigation threshold.

## Functional checks

- **JVM** — Shuffled inventories, ties, rejected or throwing activation, mismatched active voice, empty inventories, missing data, network-only and non-English defaults, rate and pitch, ten replacements ending on number ten, cancellation, gated preview, mute, reset, profile changes, restart and quest drag/replay. Script checks cover all 26 curated prompts and generated read questions. Time fixtures include 4:05, 4:15, 4:30, 4:50, 11:45, 12:45, live Stage 1 at 4:47, midnight, noon, 16:00 and 16:05. Emoji routine test keeps the label visual and out of praise.
- **Android 15 / API 35** — Used disposable read-only Pixel emulator sessions with airplane mode confirmed, audio output disabled and Google TTS `googletts.google-speech-apk_20240319.00_p0.617183227`. A temporary instrumentation probe observed nine eligible US English choices at quality 400. The active voice was `en-US-language`, latency 200, no network requirement. The other eight were `en-us-x-{tpf,sfg,iob,iom,tpd,iog,tpc,iol}-local`. The stable name tie-break selected the generic entry. No evidence of a higher-quality timbre on this image. The service reported speaking during a fixed sample.
- **Missing service** — Temporarily disabled the TTS package in the disposable emulator, then restored it. Expected silent fallback. Observed UNAVAILABLE, empty inventory, no speech and a successful cold launch that remained foreground after taps.
- **Upgrade** — Installed the baseline, muted both channels, installed the same-code candidate over it and cold-launched offline. Both saved values remained false. Unmuted and opened Parent Corner via the three-second gate. The UI hierarchy showed offline readiness and the enabled preview button.
- **Rapid input** — An initial probe missed a 1.4-second start deadline once during emulator startup and passed on retry. Removed redundant stop calls when replacing an already delayed request. The final API 35 probe passed three consecutive runs. Ten taps before readiness produced one start and completion. Ten more immediately muted and unmuted produced no new start. A fresh ten-tap burst produced one additional start. Explicit stop suppressed a final delayed tap. The JVM test verifies the surviving value. The device probe counts callbacks, without judging the spoken words.
- **Scope** — The inventory and upgrade probes ran during development. A later install on that emulator encountered a newer code 8 already present. Left it intact and used a separate API 35 instance for final rapid input. Temporary probes are excluded from the app and test sources.

## Release gate

Only API 35 was installed. API 26 and 36, a physical device, a basic-only engine, audible timing, media mute, chime masking, TalkBack and the real preview sound remain unverified. No child recordings or telemetry. A separate engine process owns synthesis. The airplane-mode check demonstrates local operation on this image, without auditing every engine's behavior when connected.

Follow [plan.md](plan.md) and [ux.md](ux.md) for the matched listening pass. Two adults should compare greeting, 4:05, 11:45, a set task, correction and praise in randomized order offline on each configuration. Require at least 9 of 12 preference votes per configuration, every target and action understood on first listen and zero clipped uninterrupted endings. No votes collected. Hold distribution pending those checks and PM/UX review.

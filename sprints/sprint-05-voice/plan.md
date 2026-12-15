# Sprint 05 · A warmer, clearer Pip

**Decision** — Improve the first listen automatically. Select an installed English voice on the current Android engine, tune delivery and rewrite the busiest spoken lines. Gate the closed-test update on a listening comparison with **2.1.2 (7)**. If tuning still sounds mechanical, hold the update and prototype recorded phrases.

## Why now

For pre-readers, Pip is the primary way to understand what to do. Flat delivery can bury the target time or the next move. A synthetic greeting also shapes parents’ first impression of the teaching. Play closed testing is the opportunity to check both before wider release to families with children aged 5–8.

Today `SoundEngine` tries US, device locale, then English, sets rate 0.92 and pitch 1.08, and flushes on every call. A non-English default can win. `ClockViewModel` mixes greetings, number taps and live times with quest replay and feedback. Even a better voice has to navigate strings like “Right now! Right on…” and a quarter-to hint with two metaphors in one breath.

## Options and sequence

All options must work from first launch in airplane mode on Android API 26–36 (min 26, target 36). Keep the small APK/AAB, existing TTS service query, no network or microphone permissions, no accounts, ads, paywall, tracking or recordings. Preserve the [store listing](../../play-store/STORE_LISTING.md) and [privacy promises](../../play-store/PRIVACY_POLICY.md).

| Option | Audible result and consistency | Added size and effort | Main risk and decision |
|---|---|---|---|
| A. Select and tune Android TTS | Better local voice where available, clearer phrasing everywhere speech works. Timbre varies by engine. | Code only, medium | Voice metadata can mislead. No redistributed voice assets. **Ship first** with offline filtering and listening gate. |
| B. Parent voice or engine picker with “Try it” | Can rescue an unpopular automatic choice. No gain on single-voice devices. | Small UI, medium for voices, high for engine switching | Stale IDs, engine initialization and different privacy behavior. Defer choice until testers demonstrate need. Preview alone is optional. |
| C. Bundle human or pre-rendered neural clips for fixed lines | Consistent warmth for greetings, praise and common nudges. Keep entire dynamic lines in TTS. | 60 seconds at 48 kbps ≈ 360 kB before packaging. Medium–high production and testing effort. | Voice mismatch, rights and stale scripts. **Next experiment if A fails.** |
| D. Ship an embedded offline synthesizer | Could unify dynamic and fixed speech across devices. Quality depends on model and phone. | Engine plus model, largest footprint and highest effort | Model and runtime licenses, memory, startup and latency on older hardware. Reject this sprint. |

**Sequence** — First compare A with the baseline on a device with alternatives and one with only a basic voice. Finish the core flow before optional UI. If only preference varies, revisit B inside Parent Corner with Auto, a few verified local voices, preview and recovery when a voice disappears. If basic voices remain robotic, audition six complete fixed clips alongside dynamic times before funding C. Require documented performer consent or provider redistribution rights, approved generic scripts only, measured bundle impact, matching volume and cadence, and local TTS fallback for missing clips. Never splice a recorded greeting into a synthesized time. Recheck in-app and public voice disclosures before shipping assets.

## MUST · release criteria

1. **Choose safely.** On initialization rank only English [voices](https://developer.android.com/reference/android/speech/tts/Voice) reporting no network requirement and no [missing data flag](https://developer.android.com/reference/android/speech/tts/TextToSpeech.Engine#KEY_FEATURE_NOT_INSTALLED). Prefer higher quality, then US English, device English, other English, lower latency and stable name for ties. A high-quality local voice may be neural. Never infer that from a name. Check selection success and active voice, try the next eligible voice on rejection. If enumeration fails, accept the current voice only under the same checks. Avoid blind language fallback that could trigger a download or reset the choice. With no verified voice or failed initialization, keep visual prompts, play and effects usable. No online retry, install flow or crash.
2. **Make speech easier to follow.** Audition near-neutral pitch (start 1.00) and calm rate (start 0.95) against baseline. Record winning values. Use short plain-text sentences and punctuation for breath breaks. No raw SSML or dependence on engine markup support. Keep a time together. Give the numeric and familiar quarter/half terms distinct beats. Request speech content on normal game/media volume via [TTS audio attributes](https://developer.android.com/reference/android/speech/tts/TextToSpeech#setAudioAttributes(android.media.AudioAttributes)). Verify media mute and that chimes never obscure the instruction.
3. **Fix high-frequency copy.** Demonstrate before/after for at least one each of Pip greeting, live time, set-clock quest, corrective hint and success/replay. One actionable move per coaching beat. Remove stacked cheers and duplicate lead-ins. Preserve short arrow/star hand vocabulary, Stage 1 live approximation, quarter-to rollover, 12/24-hour meanings and read-clock answer concealment. Keep displayed math, scoring and progression intact. Check both routine prompt and success paths for unsanitized labels via `celebrationText`. Use sanitized or generic wording, never profile names. No logging family text.
4. **Keep control immediate.** Only the newest valid request plays after cold start. A new tap or replay replaces the previous message as a whole. Prefer one utterance. If an explicit pause is needed, flush once, then append silence and continuation within that message only. Verify ten rapid taps end on the last number with no backlog. Mute, stop, profile switch, reset and release cancel pending speech including tails. Parent Corner’s Voice Guide and effects remain independent, persist across restart, profile change and progress reset, and the combined sound control still works. No setup required.
5. **Pass both engineering and listening checks below.** A higher reported quality score alone cannot pass.

### SHOULD · only after core checks pass

Behind the existing three-second Parent Gate, add a labeled “Try Pip’s voice” button beside Voice Guide. Play one fixed sample through the real path on tap only. Disable when muted or unavailable, explain missing offline speech plainly, and stop preview on dismissal. No saved preference. Verify with TalkBack and with effects off.

### WON’T

No engine switching, voice catalog, pitch sliders, downloads, bundled audio/model, cloud synthesis, new SDK, progress migration, full curriculum rewrite or changes to chime synthesis this sprint.

## Handoffs and evidence

- **UX → [ux.md](ux.md)** supplies persona, exact before/after lines, pacing and pause examples, pronunciation edge cases, accessibility guidance, parent wording and listening anchors. `ux.md` was absent at planning time. Assume calm English with natural pitch and punctuation-first pauses. Tune by ear within the gates above.
- **Developer → [dev-log.md](dev-log.md)** records selection order, fallback, final settings, line changes and deviations. Keep ranking and phrasing JVM-testable. Trace `SoundEngine` through `SoundPort`, `ClockViewModel`, `QuestEngine`, `RoutineManager` and `ClockMath` in `model/ClockModels.kt`. Preserve shared `ProgressSchemaV2` settings and `ParentCornerSheet` controls.
- **Developer/QA → [qa-report.md](qa-report.md)** records build identifiers, command results and test counts. From `ticktock-sky/`, require green `./gradlew testDebugUnitTest` and `./gradlew assembleDebug`. Add fixtures for shuffled ties, network-only, missing data, empty list, non-English locale, rejected choice, speech shaping and cancellation. Cover 4:05, 4:15, 4:30, 11:45, Stage 1 live 4:47, midnight, noon, 16:00 and a synthetic routine with emoji. Check merged permissions and compare like-for-like APK and release AAB bytes against code 7. Investigate growth over 100 KiB before sign-off.
- **QA functional pass** — Exercise API 26 and 36 across devices/emulators, including cold launch in airplane mode, missing TTS, replay, interruption, independent toggles and upgrade with saved settings. Record OS, engine, available local choices, selected voice, expected versus actual and any simulated cases. The engine runs separately, so app permissions alone cannot establish offline behavior. Treat a download prompt or network dependency as a blocker.
- **PM + UX listening gate** — Two adult listeners independently compare matched scenarios in randomized unlabeled order at equal volume offline. Use two different engine or voice inventories, including a basic one and at least one physical device. Test greeting, 4:05, 11:45, set-clock task, correction and praise with effects on. Per configuration require **at least 9 of 12 votes** for the new version as warmer and less robotic (ties count against), and both listeners must repeat every target time and requested action correctly on first listen without seeing the screen. Zero clipped endings on uninterrupted lines. Log votes, mishearings and masking by scenario. No child recordings or telemetry. Missing hardware or listeners means pending sign-off.

## Done and rollout

Done when all MUST checks pass, the sprint’s UX, development and QA files contain the agreed evidence, and PM and UX sign off. Separate build success from listening approval. For the next closed-test upload propose **2.1.3 (8)** if 8 is unused, otherwise use the next available higher code. Verify the upload-signed release via [the release script](../../play-store/build-play-release.sh). Keep the existing track and cohort. Ask adult testers whether Pip sounds warmer and which words need replay. Avoid promises of a universal neural voice.

Hold expansion for wrong times, lost speech on previously working offline devices, privacy regressions or repeated robotic feedback. Retune and repeat the comparison. If already distributed, issue a higher-code corrective build restoring the last good delivery settings while retaining offline filters. No production rollout in this sprint.

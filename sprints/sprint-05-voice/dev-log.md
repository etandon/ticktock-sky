# Sprint 05 development log

## Diagnosis and decision

The previous code selected a language, never compared installed speakers, and could land on a non-English device default. Every line got the same raised pitch (1.08) and rate (0.92). Long introductions, adjacent digits, repeated cheers, and abrupt restarts on taps or drags made delivery harder to follow. These are code findings. Audible improvement still needs the listening comparison in [plan.md](plan.md).

Keep Android's configured engine. The app targets API 36 with minimum 26 and already declares the TTS service query. [Android Voice](https://developer.android.com/reference/android/speech/tts/Voice) provides engine-reported quality, latency, locale and network requirements. Quality is a ranking hint within an engine. It cannot identify a neural speaker or predict warmth. Neither forced engine switching nor blind locale fallback guarantees local speech. [Android's missing-data flag](https://developer.android.com/reference/android/speech/tts/TextToSpeech.Engine#KEY_FEATURE_NOT_INSTALLED) matters because an advertised voice may require installation.

A small licensed pack of complete fixed lines could fit. One minute at 48 kbps is about 360 kB before packaging. There are no existing Pip recordings or approved redistribution rights in the repo. Recording, direction, rights clearance, level matching and fallback testing would still leave arbitrary times, hints and routines needing synthesis. Mixing fragments risks an audible speaker change. Defer a six-line pilot until the listening gate, and require explicit performer or provider rights. No assets, embedded runtime, SDK or downloads added.

## Implementation

- `domain/PipSpeech.kt` and the `SoundPort` in `domain/ProgressSchemaV2.kt` add JVM-testable voice metadata, ranking, speech types, timing, a single pending request and text rendering. The persisted schema is unchanged.
- `audio/SoundEngine.kt` enumerates voices off the UI thread after initialization. Filter for installed, non-network English. Sort by higher quality, US English, matching device English, lower latency, then name. Check [setVoice](https://developer.android.com/reference/android/speech/tts/TextToSpeech#setVoice(android.speech.tts.Voice)) and the actual active name and eligibility. Retry the next candidate on rejection or exception. Accept only a verified current voice as fallback. Never call setLanguage afterward. If initialization fails or no safe speaker exists, visual play and effects continue.
- Use speech content on media volume, pitch 1.00, rate 0.94 and slower hints at 0.90. These are audition settings from [ux.md](ux.md). Expand small numbers into English words and use punctuation for breathing. One plain utterance per message retains context. A new message replaces it with QUEUE_FLUSH. No SSML, split digits or QUEUE_ADD tails.
- `viewmodel/ClockViewModel.kt` differentiates speech intents. Taps and Explore readouts settle for 300 ms. Replacements reuse the pending slot without another engine stop call. With effects enabled, give the hoot 350 ms, nudge 270 ms and celebration 600 ms (700 ms for Cuckoo) before speech. Mute, stop, navigation, profile changes, reset and release clear pending speech. Starting a quest drag preserves the prompt. Changing an answer dismisses obsolete corrective speech. Quest replay skips the hoot.
- `data/QuestRepository.kt`, `domain/QuestEngine.kt`, `domain/RoutineManager.kt` and `model/ClockModels.kt` shorten scripted and generated prompts, hints and praise. Read questions hide the answer. Short sanitized routine labels may introduce the action. Long or punctuation-heavy labels stay visual. Success never speaks the raw celebration label. Displayed time math, targets, scoring and progression are unchanged.
- `ui/components/ParentCornerSheet.kt` and `ui/screens/TickTockSkyScreen.kt` show availability and a gated, tap-only sample. Preview uses the same engine, respects voice mute independently of effects and stops on dismissal. No additional saved preference.

## Examples heard by the engine

| Situation | Before | Candidate |
|---|---|---|
| Morning | Good morning! Turn the clock hands to play through my day! | Good morning! Let's turn the clock. |
| Stage 1 live | Right now! Almost 5 o'clock — still in 4's yard! | Almost five o'clock. |
| Train | All aboard! Pip's Firefly Train arrives at half past 3. Wind the clock to 3:30! | Set the clock to three thirty. That's half past three. |
| Hour correction | So close! Slide the short arrow right to 7 for 7 o'clock. | Slide the short arrow to seven. |
| Replay success | Awesome replay! Hoo-hoo! [story cheer] You set 8 o'clock! | You set eight o'clock! |

## Evidence and limits

`PipSpeechTest.kt` and `ClockViewModelTest.kt` initially extended the suite to 53 passing JVM tests. Debug assembly and the minified release bundle passed on that initial build. See [qa-report.md](qa-report.md) for build sizes, permissions and offline emulator evidence. The emulator had no audio output for listening. Engine claims and playback callbacks cannot establish pronunciation or rule out every third-party service's network behavior. Missing voice data requires a usable engine on a later initialization. Synchronous speech failure disables speech for this session. Later asynchronous synthesis failures are not retried.

The PM's immediate replacement contract takes precedence over UX suggestions to queue replay or wait for sentence completion. Effect spacing is based on clip durations, without completion-driven mixing. A separate feedback replay control and changes to master mute restoration remain outside this pass. No version bump, publishing or approval claim.

## Independent QA follow-up

- **VQ-01** — Changing the clock format now updates the active spoken prompt in the same ViewModel state change. Pip and the speaker replay it without restarting the quest or moving the hands. Curated quests recover their original 12-hour script by ID. Generated, review, elapsed-time and routine prompts reuse their launch formatters. Read questions keep the answer hidden. Two ClockViewModel tests cover fresh progress at 7 a.m. and a round trip between 6 p.m. and 18 hundred hours.
- **VQ-02** — SoundEngine passes the selected chime pack to the speech delay calculation. Cuckoo gets 700 ms to allow for four longer notes. Other celebrations retain 600 ms. With effects off, praise starts without a delay. A new PcmSynthesizer test checks all four packs against actual PCM sample counts. The scheduled margin is about 35 ms per pack. Audible masking still needs a listening check.

After these changes, `./gradlew testDebugUnitTest` passed all 56 tests across 9 suites with no skips, failures or errors. `./gradlew assembleDebug` passed. A separate developer rerun of QA's three scratch ExtraQA tests also passed, including changedFormatReplay. The packaged debug APK still requests neither INTERNET nor RECORD_AUDIO. Independent QA re-verification remains pending.

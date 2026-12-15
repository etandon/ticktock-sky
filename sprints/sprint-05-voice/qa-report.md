# Sprint 5 independent QA · TickTock Sky

**FAIL — hold closed-test distribution.** Candidate `ae72aa5` on `830d253` (origin/main), 2.1.3 (8), min API 26, target 36. The committed suite and builds pass. One additional regression test fails on replay after a time-format change. Listening approval remains blocked. No audible assessment, upload or app source edits.

## Findings

### VQ-01 · Medium · Quest replay keeps the previous clock format (MUST 3)

1. With fresh progress, enable 24-Hour Clock Format in Parent Corner and enter Quests. Leave the first Stage 1 quest open.
2. In Parent Corner turn 24-hour format off, dismiss the sheet and tap Pip or the quest speaker.
3. Expect the same target and quest in the current format, e.g. “Move the short arrow to seven o’clock.” The ViewModel sent `Set the clock to 7 hundred hours.` both times. Rendering spells out “seven” but preserves “hundred hours.” Scoring is unaffected.

Reproduced with `ExtraQA.changedFormatReplay` using the real ViewModel and a capturing SoundPort. In `app/src/main/java/com/ticktocksky/app/viewmodel/ClockViewModel.kt:524–529, 595` the curated prompt is formatted at launch. Lines 974–978 persist the switch without refreshing the active prompt. Lines 424–427 and 440–443 replay the cached text. The new curated 24-hour override exposes this case. Retest both directions, including an afternoon target, without advancing the quest.

### VQ-02 · Low · Cuckoo celebration outlasts the praise delay (MUST 2 risk)

With effects and voice on, select Cuckoo and solve a quest. Expect the chime to leave the words clear. `ExtraQA.timings` measured generated PCM length at 22,050 Hz. Cuckoo lasts 664.94 ms versus 564.94 ms for Marimba, Kalimba and Celesta. Praise is scheduled after 600 ms for every pack, leaving about 65 ms of potential overlap before accounting for playback and synthesis latency. The scheduling gap is confirmed. Audible masking is **unverified**.

See `audio/SoundEngine.kt:68–79, 329–334` (Cuckoo adds 25 ms per note), `domain/PipSpeech.kt:25–29` and `viewmodel/ClockViewModel.kt:657–659, 708` under the same source root. Compare these packs on a physical speaker, including a fast-start engine.

## Acceptance matrix

| Requirement | Result | Independent evidence |
|---|---|---|
| MUST 1 · Local English selection | PASS | `PipSpeech.kt:6–15, 80–99` and `SoundEngine.kt:293–310`. Nonblank name, English, no network requirement, features present and no missing-data flag. Quality descending, US, device locale, other English, latency ascending, name ascending. JVM shuffled ties and Japanese default, device tie confirmed below. |
| MUST 1 · Rejection, unavailable service and enumeration failure | PASS | Failed set, thrown activation, unsafe active voice or wrong name moves to the next candidate. Enumeration exception maps to empty inventory. Only an eligible current voice can rescue it. JVM covers empty, throwing fallback, unsafe and valid current voices. No setLanguage, download or network retry. Actual enumeration exception and rejected activation simulated at the policy boundary only. |
| MUST 2 · Tuning and format | PASS | Pitch 1.00, rate 0.94, hints 0.90 vs 1.08/0.92. Speech content with USAGE_MEDIA. Single plain-text QUEUE_FLUSH, punctuation and word expansion, no SSML. These are audition settings. |
| MUST 2 · Winning values, media mute, pacing, chime clarity | BLOCKED | No listening output or listeners. See VQ-02. Attribute requests and callbacks cannot verify the mix. |
| MUST 3 · Greeting, live bands, questions, hints, praise, routines | PASS | Examples and fixtures below. No scoring, target, progression or display-math regression found. Initial read questions and replay conceal the solution. Diagnostic hints after Check can teach the answer. |
| MUST 3 · 12/24-hour meaning on active quest replay | FAIL | VQ-01. Freshly generated 24-hour prompts and standalone formatter cases pass. |
| MUST 4 · Cold start, replacement, rapid taps and cancellation | PASS | Single mailbox, callback removal and flush. JVM validates the surviving value. API 35 probe checks starts, completions, stops and delayed work. Quest drag preserves prompt, Explore drag cancels, answer edits stop stale hints. |
| MUST 4 · Independent and combined controls | PASS | JVM and API 35 checks below. Shared schema unchanged. Combined unmute enables both as before. Restoring the previous mix is a UX suggestion. |
| MUST 5 · Required JVM and debug builds | PASS | 53/53 and debug assembly green. Separate scratch regression tracked above. |
| MUST 5 · API endpoints and listening | BLOCKED | Only API 35 available. No API 26/36 images, physical device, basic-only inventory or adult panel. |
| SHOULD · Parent preview | PASS | Implemented behind existing gate. Fixed tap-only sample, readiness and voice checks, independent effects, no new preference. Dismissal stops speech. |
| SHOULD · TalkBack and audible preview | BLOCKED | Accessibility action tested. No live screen reader or audible verification. |
| DoD · Rebase, sprint docs, build, privacy and size evidence | PASS | Brief, plan, UX and dev log reviewed. Engineering results below. No new SDK, assets, accounts, advertising, recording, payment or progress migration. |
| DoD · All MUSTs, PM/UX approval and upload-signed release | BLOCKED | Resolve VQ-01 and complete device and listening gates. Only local signing verified. |

## Speech and copy evidence

These are source and test strings after rendering where applicable. They are not transcripts.

| Path | Before | Candidate |
|---|---|---|
| Dawn greeting | Good morning! Turn the clock hands to play through my day! | Good morning! Let's turn the clock. |
| Stage 1 live 4:47 | Right now! Almost 5 o'clock — still in 4's yard! | Almost five o'clock. |
| Firefly Train | All aboard! Pip's Firefly Train arrives at half past 3. Wind the clock to 3:30! | Set the clock to three thirty. That's half past three. |
| Hour miss | So close! Slide the short arrow right to 7 for 7 o'clock. | Slide the short arrow to seven. |
| Repeated curated success | Awesome replay! Hoo-hoo! Good morning, Pip! You set 7 o'clock! | You set seven o'clock! |

- `PipSpeechTest` covers 4:05 “four oh five”, 4:15 “four fifteen. That's quarter past four”, 4:30 “four thirty. That's half past four”, 11:45 “eleven forty-five. That's quarter to twelve”, 12:45 rollover to one and 4:50 “four fifty”. In 24-hour mode 00:00, 12:00, 16:00 and 16:05 yield “midnight”, “noon”, “sixteen hundred hours” and “sixteen oh five”. Quick praise uses the short form. Some curated lessons use familiar terms alone.
- Additional Stage 1 checks at 4:00, :01, :09, :10, :44, :45, :47 and :59 matched exact, just past, between and almost bands. Display retains yard context. Reviewed all 26 curated prompts, procedural and review paths, short arrow and star hand vocabulary, and the read mask.
- Synthetic 🚌 Bus at 7:05 yields “Bus! Set the clock to seven oh five.” and “You set seven oh five!” The raw celebration stays visual. Emoji alone yields “family time”, markup-like and four-word labels lose the introduction. No profile field feeds speech and no family-text logging was found. The extra fixture checked a synthetic profile, correction, success and tap ten.

## Build, rebase and privacy

From `ticktock-sky/`, with Homebrew OpenJDK 17.0.21.1 and the command-line SDK, I ran the following commands.

```sh
export JAVA_HOME=/opt/homebrew/opt/openjdk@17
export ANDROID_HOME=/opt/homebrew/share/android-commandlinetools
export PATH="$JAVA_HOME/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator:$PATH"
git log --oneline -3
git show --stat ae72aa5
git rev-parse origin/main ae72aa5^
git diff --check 830d253 ae72aa5
./gradlew testDebugUnitTest
./gradlew assembleDebug
./gradlew bundleRelease
"$ANDROID_HOME/build-tools/35.0.0/aapt" dump permissions app/build/outputs/apk/debug/app-debug.apk
jarsigner -verify -certs -verbose app/build/outputs/bundle/release/*.aab
```

History is `ae72aa5 → 830d253 → 5f33ae7` in log order. Parent equals origin/main. Reviewed all 17 changed files (828 insertions, 191 deletions), including the new domain code and tests. Whitespace check clean. The [Parent Corner integration](https://github.com/etandon-coatue/experimental/pull/35) remains intact. BuildConfig generation, version fields and the UI test are unchanged from main. `ParentCornerSheet.kt:128–154, 726` retains the badge, accessible label and dynamic footer. No additional version bump or source conflict. Play availability of code 8 was not checked. If already uploaded, use a higher unused code.

| Command | Result in workspace |
|---|---|
| `./gradlew testDebugUnitTest` | Exit 0, 8 s. XML totals 53 passed, 0 failed, 0 errors, 0 skipped across 9 suites. Includes 9 PipSpeech and 10 ClockViewModel cases. |
| `./gradlew assembleDebug` | Exit 0, 4 s. APK 9,849,036 bytes. |
| `./gradlew bundleRelease` | Exit 0, 57 s. Minified, resource-shrunk AAB 2,957,935 bytes. Android Debug certificate. AGP 8.7.3 warns it was tested through SDK 35. |

No local keystore.properties. The Play script would generate credentials outside the permitted deliverable, so I skipped it. No production signing claim.

**Comparable fresh builds.** From the app directory, for each revision I used `git archive "$rev" . | tar -xf - -C "$Q/$rev"` in an empty directory, then `./gradlew testDebugUnitTest assembleDebug bundleRelease` there. Q is the workspace's `.context/tmp/voice-qa`. All three succeeded. Counts from Gradle XML, sizes in bytes from the files. Use the fresh outputs for deltas. The workspace AAB differs by 25 bytes from the fresh candidate.

| Revision | JVM passed | Debug APK | Release AAB |
|---|---:|---:|---:|
| 30db3d4 · 2.1.2 (7) | 41 | 9,832,652 | 2,947,905 |
| 830d253 · 2.1.3 (8) | 41 | 9,832,652 | 2,949,001 |
| ae72aa5 · 2.1.3 (8) | 53 | 9,849,036 | 2,957,910 |
| Change vs code 7 | +12 | +16,384 | +10,005 |
| Change vs main | +12 | +16,384 | +8,909 |

Both below the 102,400-byte investigation threshold. No new bundled clips, models or dependencies.

Inspected both `app/build/intermediates/merged_manifests/{debug,release}/process*Manifest/AndroidManifest.xml` files. Both retain `android.intent.action.TTS_SERVICE`. Only `com.ticktocksky.app.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` is requested. No INTERNET or RECORD_AUDIO. DUMP protects a receiver. Packaged debug permissions agree. No tracking, microphone use, cloud synthesis or logging path found in the app. OS backup remains enabled as disclosed. This checks the sprint's technical privacy constraints, without certifying COPPA compliance or auditing third-party engines when online.

## Functional evidence

`adb devices` showed emulator-5580 (API 35), no physical phone. `emulator -list-avds` returned only `akshara_pixel_api35`. Only android-35 installed. I left the existing emulator untouched and used an isolated Android 15 session with audio output disabled.

```sh
emulator -avd akshara_pixel_api35 -port 5586 -read-only -no-window -no-snapshot -no-audio -no-boot-anim
# In a separate shell after boot
export ANDROID_SERIAL=emulator-5586
P=com.ticktocksky.app
adb shell cmd connectivity airplane-mode enable
adb shell svc wifi disable
adb shell settings get global airplane_mode_on
adb shell dumpsys connectivity | grep "Active default"
adb install -r "$Q/30db3d4/app/build/outputs/apk/debug/app-debug.apk"
adb shell am start -W -S -n "$P/.MainActivity"
adb shell input tap 850 220
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -W -S -n "$P/.MainActivity"
```

The code 7 launch initially timed out with an Android System UI warning under build load. Choosing Wait yielded interactive controls. The candidate upgrade cold launch returned OK. Airplane mode was 1 and active default network none. No install or download prompt observed.

**Independent fixtures.** I loaded extra test sources via Gradle init scripts in a separate `ae72aa5` export under `$Q/check`. Ran `./gradlew --max-workers=2 -I ../add.gradle -I ../test.gradle assembleDebugAndroidTest testDebugUnitTest --tests '*ExtraQA' --continue`. The test APK built. The combined command failed on VQ-01 only (3 scratch JVM cases, 2 passed, 1 failed, 0 skipped or errors). Standalone `./gradlew -I ../add.gradle assembleDebugAndroidTest` in the fresh candidate export also passed. Scratch sources and results are outside the app.

Installed the test APK with `adb install -r "$Q/check/app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk"`. Ran `adb shell am instrument -w -e class "$P.$case" "$P.test/androidx.test.runner.AndroidJUnitRunner"` separately for `VoiceQA`, `PreviewQA#buttons`, `TickTockSkyUiTest` and `PreviewQA#missing`. **8 distinct Android tests passed** (5 existing, 3 additional). Used `adb logcat -d -s VoiceQA:I` for engine metadata and callbacks. No audio recording.

| Scenario | Expected | Observed |
|---|---|---|
| Offline code 7 → 8 upgrade | Both muted channels survive | Saved JSON false/false before and after. UI said “Unmute sound”. Combined tap restored true/true. |
| Parent Gate and version | Short tap blocked, 3 s hold opens, correct build | Existing UI suite passed including accessibility action. Physical input simulation `adb shell input swipe 990 220 990 220 3650` opened Parent Corner. UI hierarchy exposed “App version 2.1.3, build 8”. |
| Automatic selection | Best eligible local English, deterministic tie | Google TTS `com.google.android.tts`, version `googletts.google-speech-apk_20240319.00_p0.617183227`. All nine eligible US voices reported quality 400, latency 200. Active `en-US-language` matched name ordering, network false and no missing flag. Others were `en-us-x-{tpf,sfg,iob,iom,tpd,iog,tpc,iol}-local`. No timbre inference. |
| Burst and interruption | Latest request only, no backlog | Ten ViewModel taps before readiness produced one start and completion. Muted burst produced none after re-enable. Fresh ten produced one more start and completion. JVM captured “ten o'clock.” Device callbacks count utterances only. Quest start was interrupted by Pip replay, which started once. |
| Stop and persistence | No stale work after transitions | Stop plus profile add, switch to original, reset, background/foreground and release suppressed pending bursts. Saved true/false after reset, confirmed on next activity launch. JVM also covers false/true. |
| Preview | Enabled with effects off, muted disables, dismiss cancels | Compose clicked “Try Pip’s voice” and toggled channels independently. Probe observed start then stop on close. JVM verified “It's four fifteen. That's quarter past four.” No automatic sample or saved selection. |
| Missing service | Visual quest usable, clear unavailable message, disabled preview | `adb shell pm disable-user --user 0 com.google.android.tts` on disposable instance. Cold launch OK, offline, foreground. Entered Quests, tapped Check, opened Parent Corner, asserted “Pip’s voice is unavailable offline. You can still play.” and disabled button. Restored with `adb shell pm enable com.google.android.tts`. |
| Fresh candidate after TTS restoration | No network dependency or stale failure | Cleared only disposable test data with `adb shell pm clear "$P"`. Cold start OK, no default network. Repeated VoiceQA passed with the same active voice and callback sequence (9 successful instrumentation executions in total). Shut down the disposable instance. |

## Remaining sign-off

- **PM and UX listening gate — BLOCKED.** Zero votes collected. Compare code 7 with the candidate offline at equal volume in randomized unlabeled order. Two adult listeners independently judge greeting, 4:05, 11:45, set task, correction and praise with effects on. Use two inventories including a basic one and at least one physical device. Each needs ≥9/12 warmer and less robotic votes, ties against, both listeners correct on every time and action on first listen without seeing the screen, zero clipped uninterrupted endings. Record mishearings, masking and votes by scenario.
- **Device matrix — BLOCKED.** Repeat on API 26 and 36. Check actual media mute, TalkBack, a removed selected voice, mid-session synthesis errors, effects audibility with TTS absent and chime masking. Synchronous speak failure disables the session. There is no asynchronous error recovery. Airplane mode proves operation only on the tested image.
- **Additional UX rubric — unrun.** No five-family study, two-physical-device comparison, pace measurements, ten-cycle interruption trials, room-noise replay or complete silent set/read/jump walkthrough. The plan prioritizes immediate replacement over sentence completion or queued replay. Separate hint replay, crossed-speaker indicators and completion-based mixing remain outside the implementation. No child recordings or telemetry.

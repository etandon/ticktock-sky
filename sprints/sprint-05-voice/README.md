# Sprint 5 — Voice Quality ("Not Robotic")

**Status:** QA COMPLETE — PASS WITH OPEN ITEMS (implementation + QA defects fixed on `befc078`; listening/device gates remain)
**App:** TickTock Sky (`ticktock-sky/`) — Android analog-clock learning app for ages ~5–8
**Problem:** In the shipped app, Pip's spoken guidance sounds robotic and flat. It is the
primary instruction channel for pre-readers, so voice quality is a core learning feature,
not polish.

## Current state (baseline, v2.1.2)
- All speech goes through `SoundEngine.speak()` in
  `app/src/main/java/com/ticktocksky/app/audio/SoundEngine.kt`.
- Uses Android `TextToSpeech` with the **system default engine** and default voice:
  locale fallback `Locale.US → Locale.getDefault() → Locale.ENGLISH`, `speechRate = 0.92f`,
  `pitch = 1.08f`, every utterance `QUEUE_FLUSH`, no voice selection, no pauses/prosody,
  no SSML, no audio assets, no speech tuning UI.
- Voice lines are short, warm, Montessori-style coaching strings produced in
  `ClockViewModel.kt` and `domain/` (quests, hints, praise, live time readouts).
- Hard product constraints: **100% offline, zero ads, zero paywall, no INTERNET
  permission**, no microphone access, COPPA/Families-policy friendly, small APK/AAB,
  testable on JVM + emulator, device-agnostic (many Android TTS engines are mediocre).

## Sprint goal
Make Pip's voice sound noticeably more natural, warm and human — or, where the device's
TTS engine cannot deliver that, choose and ship the best feasible alternative — while
keeping the app offline, private, lightweight, and accessible for kids.

## Workstreams & file ownership (avoid collisions)
| Agent | Role | Owns (writes only these) |
|---|---|---|
| UX voice expert | Voice & learning-experience design: voice persona, prosody, pacing, utterance copy/markup, accessibility, parent trust | `ticktock-sky/sprints/sprint-05-voice/ux.md` |
| Product manager | Scope, options trade-off (system TTS tuning vs. selecting better on-device voices vs. bundled pre-rendered human/neural clips + hybrid), requirements, acceptance criteria, rollout/versioning, risk | `ticktock-sky/sprints/sprint-05-voice/plan.md` |
| Developer | Technical spike + implementation + tests + build verification | `ticktock-sky/app/**`, `ticktock-sky/sprints/sprint-05-voice/dev-log.md` |
| QA engineer | Independent verification of the rebased changes against the sprint brief, `plan.md` MUST criteria and `ux.md` rubric; final QA sign-off report | `ticktock-sky/sprints/sprint-05-voice/qa-report.md` |

Do not edit files outside your ownership. Shared findings go in your own doc; reference
the others' docs by path. Final integration/QA summary is written by the developer.

## Deliverable checklist (definition of done)
- [ ] `ux.md` — voice persona + concrete sound/script guidelines + acceptance rubric.
- [ ] `plan.md` — prioritized MUST/SHOULD/WON'T scope with measurable acceptance criteria.
- [ ] Implementation in `ticktock-sky/app` building and passing all unit tests.
- [ ] `dev-log.md` — what changed, why, evidence, known limitations.
- [ ] `qa-report.md` — independent QA verification results (tests, build, manifest,
  acceptance criteria, edge cases, audio strategy checks); PASS/FAIL/BLOCKED per item.
- [ ] Changes committed and rebased on `origin/main` (commit `ae72aa5` on top of `830d253`).

## Ground rules
- Offline only; no new network permission, no cloud TTS, no mic.
- No accounts; parent settings stay simple and survive reset/profile switches.
- Changes must degrade gracefully when TTS or a chosen voice is unavailable.
- Keep app size reasonable (APK/AAB); justify any bundled audio assets.
- Verify with `cd ticktock-sky && ./gradlew testDebugUnitTest` and
  `./gradlew assembleDebug` (use the existing toolchain in this workspace).

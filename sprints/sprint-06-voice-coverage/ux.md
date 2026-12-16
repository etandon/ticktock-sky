# Sprint 6 — UX Audit: Voice Identity & Full Clock Speech Coverage

**Author:** User Experience Person  
**Target Audience:** Children ages 5–8 (pre-readers & early readers) and their parents  
**Scope:** Every user-facing spoken interaction across all 5 `SkillStage`s (`Hours`, `Half-Past`, `Quarters`, `By Fives`, `Minutes`) in Explore mode, Story Quest mode, Live Now mode, 24-Hour mode, Toybox, and Parent Corner.

---

## 1. Executive Summary

TickTock Sky currently ships **115 bundled MP3 clips per voice** (`assets/pip/{eshan,akshara,jade,darian}/`), generated from `PipInventoryTest.kt`. Because `PipInventoryTest` only walked a 24-hour day in **Stage 1 (Hours)** and captured only curated quest prompts/praises, **the vast majority of real play outside Stage 1 falls back to Android's robotic system TTS** (or goes **completely silent** on devices without an offline English TTS pack).

All three triggering user reports are confirmed and trace to systemic UX failures:
1. **Broken Voice Identity (`UX-01`):** Selecting **Akshara** plays an older adult voice instead of a young peer-like voice, breaking Pip the Owl's playful character immediately in Parent Corner and throughout play.
2. **Half-Hour Voice Whiplash (`UX-02`):** In Stage 2 (`Half-Past`), every whole hour (`:00`) plays in Pip's warm bundled voice, while every half-hour (`:30`) abruptly switches to robotic Android TTS — alternating voices on every single drag stop.
3. **Minute Marker & Exact Minute Voice Collapse (`UX-03`):** In Stages 3–5 (`Quarters`, `By Fives`, `Minutes`), **75% to 98.3%** of all Explore clock stops (`:15`, `:30`, `:45`, all 5-minute markers `:05`–`:55`, and all exact minutes `:01`–`:59`) fall back to Android TTS.

Beyond the three reported issues, this audit uncovered **7 additional high-impact UX defects** — most critically that **100% of wrong-answer coaching hints**, **100% of Stage 1 "Right Now!" live announcements**, **100% of procedural `SET_CLOCK` / `ADJUST_CLOCK` prompts**, and **100% of 24-hour mode announcements** fall back to robotic TTS (or silence), and that **Parent Corner's preview creates a false promise** by playing a bundled `4:15` preview clip that actually falls back to TTS when the child sets `4:15` on the clock.

---

## 2. Complete Spoken Interaction Audit Matrix

Every `soundPort.speak(...)` call site in `ClockViewModel.kt` audited against the 115 bundled clips (`build/pip.json`):

| Mode / Surface | User Action | Spoken Pattern | Bundled Coverage | Runtime Voice (w/ TTS) | Runtime Voice (No Offline TTS) |
|---|---|---|---|---|---|
| **Explore — Stage 1 (Hours)** | Drag hand / "Say It!" / tap chip | `"It's {h} o'clock {period}."` | **24 / 24 (100%)** | Chosen Pip voice (Akshara = wrong older voice) | Chosen Pip voice |
| **Explore — Stage 2 (Half-Past)** | Drag hand / "Say It!" | `:00` vs `"It's {h} 30, also called half past {h} {period}."` | **24 / 48 (50%)** (`:30` = 0/24) | **Alternates Pip ↔ Android TTS** every 30 min | **Alternates Pip ↔ Silence** |
| **Explore — Stage 3 (Quarters)** | Drag hand / "Say It!" | `:00` vs `:15`, `:30`, `:45` bilingual + period | **24 / 96 (25%)** (`:15/:30/:45` = 0/72) | **75% Android TTS** | **75% Silent** |
| **Explore — Stage 4 (By Fives)** | Drag hand / "Say It!" | `:00` vs `:05..:55` + period | **24 / 288 (8.3%)** (all 5m markers = 0/264) | **91.7% Android TTS** | **91.7% Silent** |
| **Explore — Stage 5 (Minutes)** | Drag hand / "Say It!" | `:00` vs `:01..:59` + period | **24 / 1440 (1.7%)** (`:01..:59` = 0/1416) | **98.3% Android TTS** | **98.3% Silent** |
| **Explore — Dial Numeral Tap** | Tap numerals 1–12 | S1: `"{h} o'clock."`; S2–3: `"{h}."`; S4–5: `"{5..55} minutes."` / `"12 o'clock."` | **36 / 36 (100%)** | Chosen Pip voice | Chosen Pip voice |
| **Explore — Tap Pip Owl** | Tap Pip (`onPipTapped`) | 3 time-of-day greetings | **3 / 3 (100%)** | Chosen Pip voice | Chosen Pip voice |
| **Live Now — Stage 1** | Tap "Now" pill / tap chip | `"It's {h} o'clock."` / `"Just past..."` / `"Between..."` / `"Almost..."` | **0 / 48 (0%)** | **100% Android TTS** | **100% Silent** |
| **Live Now — Stages 2–5** | Tap "Now" pill / tap chip | Exact current minute + period | **24 / 1440 (1.7%)** | **98.3% Android TTS** | **98.3% Silent** |
| **Explore & Quests — 24-Hour Mode** | Any time speech with 24h ON | `spokenTime24(...)` (`"16 hundred hours"`, `"14 30"`, etc.) | **0% (0 clips)** | **100% Android TTS** | **100% Silent** |
| **Story Quest — Curated Prompts (12h)** | Quest start / replay banner | 26 curated prompts (`QuestRepository`) | **26 / 26 (100%)** | Chosen Pip voice | Chosen Pip voice |
| **Story Quest — Curated Praise (12h)** | Correct answer | 26 curated `"You set/spotted ...!"` | **26 / 26 (100%)** | Chosen Pip voice | Chosen Pip voice |
| **Story Quest — Wrong-Answer Hints** | Incorrect answer (all 5 stages, all 3 quest types) | `DiagnosticFeedback.spokenHint` (`ClockModels.kt`) | **0% (0 clips)** | **100% Android TTS** | **100% Silent** |
| **Story Quest — Procedural Prompts** | After curated quests finish | `READ_CLOCK`: 2 bundled; `SET_CLOCK` & `ADJUST_CLOCK`: dynamic | **READ: 100%; SET/ADJUST: 0%** | **SET/ADJUST: 100% TTS** | **SET/ADJUST: Silent** |
| **Story Quest — Procedural Praise** | Correct procedural answer | `"You set..."` / `"You spotted..."` / `"You reached..."` | **~2%–15%** (accidental curated overlap only) | **~85%–98% Android TTS** | **~85%–98% Silent** |
| **Story Quest — Mistake Review / Practice Trap** | Due review or Parent Corner "Practice Trap" | `SET_CLOCK` prompt + hints + praises | **Prompts: 0%; Hints: 0%** | **~95%+ Android TTS** | **~95%+ Silent** |
| **Story Quest — Custom Family Routines** | Parent-created routine quest | `"{label}! Set the clock to {spoken}."` | **0%** (user-entered text) | **100% Android TTS** | **100% Silent** |
| **Toybox — Locked Item Tap** | Tap locked hat/theme/dial/chime | `"Earn {n} more star(s) to unlock {name}!"` | **0%** | **100% Android TTS** | **100% Silent** |
| **Parent Corner — Voice Preview** | Tap "Try Pip's voice" | `"It's four fifteen. That's quarter past four."` | **1 / 1 (100%)** | Chosen Pip voice (false promise vs Explore `4:15`) | Chosen Pip voice |

---

## 3. Numbered UX Issue List

### UX-01 — Akshara Voice Sounds Like an Older Adult Instead of a Young Person
- **Severity:** **P0 — Critical** (User Report #1)
- **Affected Flows:** All bundled speech when `PipVoice.AKSHARA` is selected (`assets/pip/akshara/*.mp3`), including Parent Corner preview, Explore mode, and Story Quests.
- **Child/Parent UX Impact (Ages 5–8):** Pip the Owl is a warm, playful peer-like companion. Parents choosing "Akshara" expect a bright, young voice consistent with the other child/youth personas. Hearing an older adult voice immediately feels wrong on the first preview tap and breaks character immersion for kids who picked Akshara.
- **UX Acceptance Criteria:**
  - All Akshara clips are regenerated with the intended young voice (`aIJPH7rAblwzFztVmhbK`).
  - Previewing Akshara in Parent Corner sounds unmistakably youthful, warm, and natural — matching Pip's playful tone and consistent in loudness/pacing with Eshan, Jade, and Darian.

---

### UX-02 — Abrupt Voice Whiplash on Every Half-Hour (`:30`) in Stage 2 Explore
- **Severity:** **P0 — Critical** (User Report #2)
- **Affected Flows:** `ClockViewModel.speakExploreTime()` in `STAGE_2_HALF_HOURS` (and Stages 3–5 when landing on `:30`); dragging the Star hand, tapping "Say It!", tapping the Explore status chip, or tapping the Digital Bridge.
- **Child/Parent UX Impact (Ages 5–8):** Stage 2 is specifically designed to teach `:00` vs `:30` ("Half-Past Heroes"). As a 5–6 year old spins the Star hand around the clock, `8:00` speaks in Pip's warm voice, `8:30` abruptly switches to a robotic Android TTS voice, `9:00` switches back to Pip, and `9:30` switches back to the robot. This auditory whiplash distracts the child from the mathematical pattern (`o'clock` vs `half past`) and makes the app feel broken.
- **UX Acceptance Criteria:**
  - Every half-hour stop (`12:30` through `11:30`, across all 5 time-of-day periods) speaks in the **exact same selected Pip voice** as whole hours, with zero mid-session switch to Android TTS.
  - Transitioning continuously from `:00` → `:30` → next `:00` sounds like one continuous speaker with consistent timbre, volume, and pacing.

---

### UX-03 — All Quarter, 5-Minute, and Exact-Minute Clock Stops Drop to Android TTS (Stages 3–5)
- **Severity:** **P0 — Critical** (User Report #3)
- **Affected Flows:** `ClockViewModel.speakExploreTime()` across `STAGE_3_QUARTERS` (`:15`, `:30`, `:45`), `STAGE_4_FIVE_MINUTES` (`:05`–`:55`), and `STAGE_5_EXACT_MINUTES` (`:01`–`:59`), plus `GearedAnalogClock` drag-end and "Say It!" taps.
- **Child/Parent UX Impact (Ages 5–8):** As soon as a child graduates past Stage 1, their chosen Pip voice effectively disappears during clock exploration (75% TTS in Stage 3, 91.7% TTS in Stage 4, 98.3% TTS in Stage 5). Worse, tapping a dial numeral in Stage 4 says `"25 minutes."` in Pip's voice, then dragging the Star hand to that exact same `5` (`:25`) speaks `"It's 8 25 in the morning."` in a completely different robotic voice — creating a jarring disconnect between tapping a marker and landing on it.
- **UX Acceptance Criteria:**
  - **100% of clock times** across all 5 stages — every whole hour (`:00`), half-hour (`:30`), quarter (`:15`, `:45`), 5-minute marker (`:05`..`:55`), and exact minute (`:01`..`:59`) — speak in the **selected Pip voice** with zero Android TTS fallback.
  - If clip composition/stitching is used for `:01`–`:59`, seams between hour, minute, and period segments must sound natural and rhythmic (no awkward pauses, clipped syllables, or volume jumps).

---

### UX-04 — 100% of Wrong-Answer Coaching Hints Fall Back to Robotic Android TTS
- **Severity:** **P0 — Critical**
- **Affected Flows:** `ClockViewModel.checkQuestAnswer()` → `soundPort.speak(feedback.spokenHint, SpeechKind.HINT)` (`ClockViewModel.kt:774`) for all `SET_CLOCK`, `READ_CLOCK`, and `ADJUST_CLOCK` misses (`ClockModels.kt:484–572, 613–696, 725–756`).
- **Child/Parent UX Impact (Ages 5–8):** During a Story Quest, Pip asks the question in Pip's warm voice. The moment a child makes a mistake (e.g., the classic `10:45` "Quarter-to Trap" or `4:55` "Hour-Yard Overshoot"), a **cold, robotic stranger's voice** delivers the correction — then Pip's warm voice returns when they get it right. For a 5–8 year old, switching to a mechanical voice *only when they are wrong* feels punitive and breaks the supportive Montessori coaching relationship at the exact moment the child needs reassurance.
- **UX Acceptance Criteria:**
  - All diagnostic wrong-answer hints across Stages 1–5 (`SET_CLOCK`, `READ_CLOCK`, and `ADJUST_CLOCK`) speak in the **selected Pip voice** (either bundled or composed from bundled voice segments), with zero fallback to Android TTS.

---

### UX-05 — Procedural, Mistake Review, "Practice Trap", and Elapsed-Time Quests Drop to Android TTS
- **Severity:** **P1 — High**
- **Affected Flows:** `QuestEngine.generateProceduralQuest()`, `generateElapsedTimeQuest()`, `buildMistakeReviewQuest()`, `buildTargetedTrapQuest()`, and their correct-answer praises (`"You set..."`, `"You spotted..."`, `"You reached..."`).
- **Child/Parent UX Impact (Ages 5–8):** Each stage only has 5–6 curated quests — an engaged 6-year-old finishes them in ~5 minutes and enters infinite procedural quests and Time-Jump (`ADJUST_CLOCK`) quests. Immediately after finishing the curated set, Pip's voice vanishes on every `SET_CLOCK` prompt, every `ADJUST_CLOCK` prompt, and nearly every celebration praise. Likewise, tapping **"Practice Trap"** in Parent Corner drops the child straight into a robotic TTS prompt.
- **UX Acceptance Criteria:**
  - All procedural `SET_CLOCK`, `READ_CLOCK`, and `ADJUST_CLOCK` prompts and praises speak in the **selected Pip voice**.
  - Mistake Review quests and Parent Corner "Practice Trap" quests speak in the **selected Pip voice**.

---

### UX-06 — Stage 1 "Right Now!" Live Mode Is 100% Android TTS (and Stages 2–5 Are 98.3% TTS)
- **Severity:** **P1 — High**
- **Affected Flows:** `ClockViewModel.toggleLiveNowMode()` → `ClockMath.stage1LivePhrasing(minutes, forSpeech = true)` (`ClockModels.kt:393–408`) and `speakExploreTime(liveMins, isLive = true)`.
- **Child/Parent UX Impact (Ages 5–8):** The "Now" pill is a hero real-world bridge ("What time is it right now?"). In Stage 1, all 4 honest bands (`"It's {h} o'clock."`, `"Just past {h} o'clock."`, `"Between {h} and {nextH}."`, `"Almost {nextH} o'clock."`) are missing from `build/pip.json` — so tapping "Now" in Stage 1 **always** speaks in robotic TTS, even though Stage 1 Explore otherwise has 100% Pip voice coverage! In Stages 2–5, real-world minutes (`:01`–`:59`) hit TTS 98.3% of the time.
- **UX Acceptance Criteria:**
  - All 4 Stage 1 Live Now phrasing bands (for all 12 hours) and all Stages 2–5 Live Now exact times speak in the **selected Pip voice**.

---

### UX-07 — Silent Dead Zones on Devices Without Offline Android TTS (`SpeechStatus.RECORDINGS_ONLY`)
- **Severity:** **P1 — High**
- **Affected Flows:** `SoundEngine.speakInternal()` (`SoundEngine.kt:387`: `if (ttsReady != true) return`) whenever a line is not covered by bundled Pip clips.
- **Child/Parent UX Impact (Ages 5–8):** On offline kids' tablets (e.g., Fire tablets, Android Go, or devices without Google Speech offline packs), every unbundled line produces **complete silence**. A 5-year-old pre-reader who cannot read `"Set 8:30"` or `"Slide the short arrow back into 4's yard"` gets zero spoken guidance on half-hours, minute markers, wrong-answer hints, and procedural quests.
- **UX Acceptance Criteria:**
  - Because core Explore times, Live Now, Quests, Hints, and Praises are 100% covered by bundled/composed Pip voice audio, the entire core learning experience works with **full voice audio even when Android TTS is completely unavailable (`RECORDINGS_ONLY`)**.

---

### UX-08 — 24-Hour Mode Loses Pip's Voice on 100% of Time Announcements & Quests
- **Severity:** **P1 — High**
- **Affected Flows:** `ClockMath.spokenTime24()` (`ClockModels.kt:339–351`), `ClockViewModel.withClockFormat(true)` (`ClockViewModel.kt:976–989`), Explore mode, and Story Quests when Parent Corner's "24-Hour Clock Format" toggle is enabled.
- **Child/Parent UX Impact (Ages 5–8):** Families in Europe/international regions who enable 24-hour mode immediately lose their chosen Pip voice on every single clock drag, "Say It!" tap, quest prompt, and celebration praise — dropping to 100% Android TTS (or silence without offline TTS).
- **UX Acceptance Criteria:**
  - 24-hour Explore times, quest prompts, and praises speak in the **selected Pip voice** (via bundled/composed segments for hours `00`–`23`, minutes `01`–`59`, `"hundred hours"`, `"midnight"`, `"noon"`, `"oh"`).

---

### UX-09 — Parent Corner Voice Picker: Misleading Copy, False Preview Promise, and Two-Step Selection Friction
- **Severity:** **P2 — Medium**
- **Affected Flows:** `ParentCornerSheet.kt:625–674`, `ClockViewModel.selectPipVoice()` (`ClockViewModel.kt:1009–1015`), `PipSpeech.PREVIEW`.
- **Child/Parent UX Impact:**
  1. **False preview promise:** Tapping "Try Pip's voice" plays `"It's four fifteen. That's quarter past four."` in the warm bundled voice — leading parents to assume quarter/minute times use that voice, when `4:15` in Explore mode currently plays in Android TTS. (Resolved automatically once `UX-03` is fixed.)
  2. **Misleading subtitle:** `"Pip uses your chosen recordings and the device voice for other lines."` implies only rare edge cases use the device voice, whereas today >90% of Stages 2–5 use it. Once full clock & coaching coverage ships, the subtitle should accurately reflect that **all clock times and coaching use the chosen Pip voice**, and device TTS is only used for parent-typed Custom Routine labels (if applicable).
  3. **No auto-preview on voice selection:** Tapping `Eshan`, `Akshara`, `Jade`, or `Darian` silently changes the radio pill without playing a sample, forcing parents to tap "Try Pip's voice" after every single switch to compare voices.
- **UX Acceptance Criteria:**
  - Tapping a voice option (`Eshan`, `Akshara`, `Jade`, `Darian`) immediately plays a short preview in that voice (when `voiceEnabled` is true and preview is available), while keeping the "Try Pip's voice" button for replay.
  - Parent Corner subtitle accurately sets expectations: chosen Pip voice covers all clock reading, quests, and coaching offline; device voice is only needed (if at all) for custom parent-typed routine names.

---

### UX-10 — Toybox Locked-Item Notice & Custom Family Routine Prompts Fall Back to Android TTS
- **Severity:** **P2 — Medium**
- **Affected Flows:** `ClockViewModel.onLockedToyboxItemTapped()` (`ClockViewModel.kt:822–828`) and `RoutineManager.spokenPrompt()` (`RoutineManager.kt:127–135`).
- **Child/Parent UX Impact (Ages 5–8):**
  - **Toybox:** Tapping a locked hat/theme/chime plays Pip's gentle nudge chime, then a robotic voice says `"Earn 2 more stars to unlock Chef Hat!"` — jarring during reward browsing. (A short bundled Pip line such as `"Keep earning stars to unlock this!"` or composed count avoids TTS completely.)
  - **Custom Routines:** Because parents type free-text routine names (e.g., `"Piano Lesson"`), the custom label cannot be pre-recorded. However, if the routine prompt falls back to TTS on a `RECORDINGS_ONLY` device, the child hears **nothing** — not even `"Set the clock to 7:30."` Falling back gracefully to the bundled Pip voice `"Set the clock to {time}."` when TTS is unavailable (or even optionally speaking the time in Pip's voice) ensures pre-readers never hit a silent quest.
- **UX Acceptance Criteria:**
  - Toybox locked-item speech uses the **selected Pip voice** (zero Android TTS).
  - Custom Routine quests never go silent when offline TTS is unavailable; at minimum, Pip's chosen voice speaks `"Set the clock to {time}."` cleanly.

---

## 4. UX Sign-Off Checklist for Sprint 6

Before Sprint 6 ships, verify from a 5–8 year old's perspective across all 4 voices (especially **Akshara**):
- [ ] **Voice identity:** Akshara sounds warm, youthful, and age-appropriate across every screen (never older-adult).
- [ ] **Zero mid-session voice switching in Explore (12h & 24h):** Dragging continuously through `:00`, `:30`, `:15`, `:45`, `:05`–`:55`, and `:01`–`:59` stays 100% in the selected Pip voice with smooth, natural pacing.
- [ ] **Zero voice switching in Story Quests:** Curated, Procedural, Mistake Review, Practice Trap, and Time-Jump quests keep the same Pip voice across **Prompt → Wrong-Answer Hint → Correct Praise**.
- [ ] **Live Now consistency:** Stage 1's 4 honest phrasing bands and Stages 2–5 exact times speak in the selected Pip voice.
- [ ] **Offline-first resilience:** With Android TTS disabled/unavailable, every core Explore, Live Now, Quest, Hint, and Toybox interaction still speaks clearly in the chosen Pip voice.
- [ ] **Parent Corner clarity:** Switching between Eshan / Akshara / Jade / Darian immediately previews the voice, and the status subtitle honestly matches runtime behavior.

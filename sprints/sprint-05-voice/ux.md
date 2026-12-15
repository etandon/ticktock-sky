# Pip’s voice • Sprint 5

**The listening test** — A five-year-old starts dragging as soon as Pip says “short arrow.” Can they still hear “eight o’clock”? Can they get the same instruction again without an adult? Fix that interaction first. Then judge how much the voice sounds like a friendly guide.

These are proposed targets for the English experience, measured against v2.1.2. They are not listening-test results.

## Direct the voice

Cast Pip as a warm young adult, roughly 20–30, reading beside one child. A small smile, mid-register, clear consonants, a little curiosity. Keep the same speaker even when the child needs help three times. Let the two-note hoot carry the owl character. Avoid falsetto, a baby voice, whispered hints and game-show cheers.

To a child, “robotic” can mean every word gets the same beat, the voice stresses “also called” and swallows “fifteen,” or Pip stops talking before the answer. To a parent it can mean hearing the same excited “Good try!” ten times or meeting a different Pip on the family tablet. Listen for flat pitch, identical upward endings, mechanical gaps between digits, and sudden changes in speaker or volume.

Start auditions at **1.00× pitch and 0.94× rate** versus today’s 1.08 and 0.92 in `audio/SoundEngine.kt`. Try 0.98–1.03 pitch and 0.90–1.00 rate per voice. Judge actual playback on a small speaker. Target 125–145 words/minute across a set of instructions, 110–125 for hints. Keep pitch stable across intents. Get expression from phrasing and performance. A multiplier cannot guarantee cadence across engines.

| Moment | Direction | Example and focus |
|---|---|---|
| Greeting on Pip tap | Bright lift on the invitation, then settle. One hoot if effects are on. | “Good morning! Let’s turn the clock.” |
| Set or read | Calm, purposeful. Land on the hand and target. Leave space to act. | “Move the **short arrow** to **eight o’clock**.” |
| Hint after Check | Slower, same audibility, curious. One clue, then silence. | “Has the short arrow passed **five** yet?” |
| Praise | Brief smile and gentle falling finish. Name what worked. | “You found **half past three**!” |
| Right Now | Matter-of-fact, connected time phrase. No cheer. | “It’s **nine oh five** in the morning.” |
| Transition | Light anticipation, only after the child advances. Let the new prompt carry it. | “Train time! Set the clock to **three thirty**.” |

Bold marks acting direction only. Never send markup to speech.

## Write for one listen

- Aim for 5–10 spoken words. Cap a turn at **12 words, two short sentences and six seconds**. Praise gets six words or three seconds, whichever comes first. Count expanded numbers. Move extra teaching to the next requested hint. Keep the story beat only if the action still fits.
- Use a period for a thought boundary (aim for 250–400 ms), a comma for a light breath, a question mark for a real question. At most one exclamation point. Avoid ellipses, slash alternatives, parentheses, abbreviations and repeated punctuation. Audition plain text. Do not depend on SSML or insert silence between hour and minutes.
- Format speech from time values separately from screen digits. Say “four oh five,” “four fifteen,” “four fifty,” “four fifty-eight.” Keep the final **n** in fifteen audible. At :15, :30 and :45, pair both forms once when teaching (“Four forty-five. That’s quarter to five.”). Use the full pair on replay of that lesson. In quick feedback use just the target form. Never disclose the solution in a read-clock question.
- Preserve Stage 1 Right Now bands at :00, :01–09, :10–44 and :45–59. Say “It’s four o’clock,” “It’s just past four,” “It’s between four and five,” or “It’s almost five.” Wrap twelve to one. Keep the yard metaphor in coaching when the matching region is visible. In later stages respect 24-hour mode (“sixteen oh five,” “sixteen hundred hours,” “midnight”), without an extra day period.
- Stick to “short arrow” and “star hand.” On a miss describe the next move or ask what the child sees. Skip “wrong,” “easy,” “again?”, false “so close,” countdowns and praise for speed or intelligence. After repeated misses offer a visual demonstration on request. Never escalate volume, urgency or unsolicited hints.

### Copy pass

Before lines are literal source strings or templates. After lines use example values. The last three rows are visible Parent Corner copy, never spoken to the child.

| Source and situation | Before | Proposed |
|---|---|---|
| ClockViewModel · night tap | Hoo-hoo! It's starry night! Spin the clock to bring up the sun! | It’s nighttime. Turn the clock to bring up the sun. |
| QuestRepository · pancakes | Yum! Pip smells berry pancakes. Slide the short arrow to 8 o'clock! | Pancake time! Slide the short arrow to eight o’clock. |
| QuestRepository · train | All aboard! Pip's Firefly Train arrives at half past 3. Wind the clock to 3:30! | Set the clock to three thirty. That’s half past three. |
| QuestEngine · read hours | Look at the short arrow! What o'clock is Pip's ${flavor.activity}? | Look at the short arrow. What hour does it show? |
| QuestEngine · elapsed | Time-Jump! It's $startSpoken now. Sweep the star hand forward $slicePhrase for ${flavor.activity}! | It’s three o’clock. Move the star hand forward fifteen minutes. |
| RoutineManager · My Day | My Day time! Set Pip's clock to $spoken for $ttsLabel! | Bus time! Set the clock to seven oh five. |
| ClockModels · hour hint | So close! Slide the short arrow right to $targetH for $targetH o'clock. | Slide the short arrow to seven. |
| ClockModels · quarter-to hint | Ooh, tricky one! $targetH 45 is also called quarter to $nextTargetH. The short arrow stays in $targetH's yard while the star hand drives up toward $nextTargetH's house! | It’s quarter to five. Keep the short arrow in four’s yard. |
| ClockModels · backward jump | Oops, the clock went backward! Spin the star hand forward clockwise along the glowing slice for $targetDelta minutes! | Follow the glow clockwise with the star hand. |
| ClockModels · set success | Hoo-hoo! ${quest.celebrationText} You set $spoken!$skyNote | You set eight o’clock! |
| ClockModels · read success | Yay! ${quest.celebrationText} The clock says $spoken! | You spotted quarter past two! |
| ClockViewModel + ClockMath · live 4:47, expanded | Right now! Almost 5 o'clock — still in 4's yard! | It’s almost five. |
| ParentCornerSheet · switch | Offline Voice Guide (TTS) | Pip’s voice |
| ParentCornerSheet · detail | Reads prompts, times & gentle coaching hints aloud | Pip reads times, questions and hints aloud offline. |
| ParentCornerSheet · effects detail | Synthesized tactile sounds for numbers and snaps | Play ticks, chimes and Pip’s hoot. |

Keep the existing routine label sanitization and “family time” fallback. If a label makes the line too long, leave it on screen and speak the action in full. Keep optional sky observations visual after a correct analog match. Drop the extra “Awesome replay!” prefix.

## Take turns with the child

Today `ClockViewModel.onClockDragStart` stops all speech, each ready call uses `QUEUE_FLUSH`, and only one string survives initialization. A chime or celebration can start alongside the words. Use intent and screen state to decide what deserves to finish.

| Event | Playback contract |
|---|---|
| Quest starts, including cold launch | Keep only the current quest’s prompt while loading. Speak once if still relevant. Starting a drag must let the instruction finish. |
| Explore spin or rapid number taps | Cancel obsolete Explore readouts on a new drag. Wait 300 ms after release or the last rapid tap, then read only the final value. No speech on each tick or automatic live refresh. |
| Check during a prompt | Show the result immediately. Finish the current short sentence, then give only the latest relevant feedback. Discard a pending hint if the child has already changed the answer. Never stack praise, unlock announcements and the next quest. |
| Replay | Keep the quest card speaker and Pip tap for the prompt. Keep Explore’s Hear time for the displayed value. Add a separate speaker on visible feedback for the hint. One tap repeats the same wording once. During that line, merge repeated requests into one repeat after completion. No hoot on repeat. |
| Next, mode/profile change, background, mute | Stop obsolete speech and clear pending work immediately. Never resume an old quest on return. Explicit cancellation takes precedence over finishing a sentence. |

Use completion callbacks for sequencing, with a bounded recovery if playback fails. Keep at most one pending turn. A current explicit request outranks ambient feedback. Recheck screen, quest, mute and relevance before starting it.

**Mix.** Keep the wooden tick for movement. While Pip speaks, suppress number chimes and soften ticks by about 12 dB or omit them. Use the 250 ms nudge before a hint only if it sounds encouraging. Drop it on repeated misses. Place the roughly 565 ms celebration after praise, skipping it if Next wins. Never layer a synthesized hoot with spoken “hoo-hoo.” Effects and speech must work independently.

**Access.** Keep the prompt, time or matching hint visible until the child acts. Pair hand names with a shape or outline and show direction with an arrow, independent of color and audio. Avoid highlighting the answer on read quests. Make replay targets at least 48 dp with distinct TalkBack labels (“Hear question,” “Hear hint,” “Hear time”). Avoid duplicate automatic narration when a screen reader speaks the same text. In a noisy room, offer effects-off plus replay without raising system volume. With speech unavailable or muted, show a crossed speaker and retain visual guidance. Never make a child wait for audio to advance.

## Choose a voice families can trust

**Ship a tested offline English default with tuned copy and turn-taking first.** Offer a parent preview before adding choices. If devices still miss the listening bar, audition a small pack of complete recorded lines against the same tests.

| Approach | Family benefit | Cost and decision |
|---|---|---|
| Tune installed system speech | Tiny app, one speaker for arbitrary times and family routines. | Default quality varies. Prefer a verified local English voice. Skip network-dependent voices and unrelated device languages. Tuning alone cannot repair flat delivery. |
| Parent picks installed voice or engine | Can rescue an unpleasant default or keep a familiar accent. | Put “Automatic” and a short list of eligible voices behind Parent Corner. Preview the same “It’s four fifteen. That’s quarter past four.” Avoid an engine setup wizard or download links. |
| Bundled human or offline pre-rendered neural lines plus dynamic speech | A directed performance makes fixed greetings, recurring hints and transitions predictable across devices. | Adds size, licensing and rerecording work. Test the jump into dynamic times and routines. Match tone and loudness, use whole sentences only, never splice a recorded lead-in to synthetic digits. Reject the pack if children hear two Pips. |

Keep the chosen voice stable through a session, restart, progress reset and profile switch. Across devices require the same wording, warmth, pacing and pronunciation. Identical timbre is realistic only for bundled audio. If the selection disappears, fall back to another eligible local English voice and explain in Parent Corner. If none exists, show “Pip’s voice is unavailable offline. You can still play.” Keep the saved preference for later. The child’s master mute should restore the previous voice/effects combination on unmute. Today it enables both.

Treat offline operation as a family promise. For COPPA/Families review, require no microphone, internet permission, account, ads, paywall, tracking or remote synthesis. Never log family labels or send them to a network service. Check the selected engine’s offline behavior separately from app permissions. Keep preview text generic and all setup in Parent Corner. Make no certification claim.

## Release listening rubric

Run a short, supervised comparison with at least five parent–child pairs spanning ages 5–8. Use the same speaker, comfortable volume and lines for baseline and candidate, alternating order. Include greeting, quest, miss, praise, live time and Next. Have adults rate naturalness independently from 1 (mechanical) through 3 (understandable but stiff) to 5 (warm and conversational). Children point to one of five faces for “How much did you like listening to Pip?” Ask “What did Pip ask you to do?” before offering help. Allow breaks or stopping. Tally anonymous results by hand, no recordings.

| Check | Proposed pass bar |
|---|---|
| Naturalness and comfort | Candidate parent mean ≥4/5 and ≥0.5 above baseline. At least 4 of 5 children choose 4 or 5. Investigate any report that Pip sounds angry or rushed. |
| Numbers on first listen | Each child echoes ten audio-only times, without reading a clock. Include 4:15 vs 4:50, 9:05, 3:30, 4:45, 12:45, 7:12, 2:37, 4:58 and 8:00. ≥48/50 correct overall, ≥9/10 per child, no repeated confusion on one item. Accept equivalent phrasing. |
| Action and replay | At least 4 of 5 children choose the intended hand on the first prompt and independently find replay. Repeat in ordinary room chatter with effects off. Require the same bar. |
| Cutoffs and collisions | On each device run ten cycles of cold prompt → immediate drag → Check → rapid replay → Next, plus fast Explore spins. Zero unintended clipped words, masked targets, overlapping voices, stale prompts or replay backlogs. Verify deliberate mute and navigation cancellation separately. |
| Consistency | Use two physical Android devices with different offline engines or voice packs. On each, two adult reviewers must each score ≥4/5 for warmth and clarity, hear no speaker switch within play, and agree on every time. Check :00, :09/:10, :44/:45, noon, midnight and 16:05 in 24-hour mode. |
| Offline and accessible | In airplane mode test fresh launch, missing selected voice and no eligible voice. Verify no download request, no blocked quest, correct fallback and retained settings after restart, reset and profile change. With both channels off, complete set, read and jump tasks using visible cues. Test TalkBack replay and each mute combination. |

Use JVM tests for formatting and event order, emulator checks for unavailable speech and settings, and physical speakers for sound judgments. Record device, engine, voice, settings, counts and failures in the sprint QA report. Mark unrun listening checks pending. A passing build alone cannot establish that Pip sounds better.

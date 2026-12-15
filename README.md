# TickTock Sky — Analog Clock Learning App for 6-Year-Olds (Android)

**TickTock Sky** is a 100% offline, zero-ad, zero-paywall native Android app (Kotlin + Jetpack Compose) designed specifically to teach 6-year-olds how to read analog clocks through playful Montessori pedagogy and tactile toy physics.

## Top 5 Features (Selected via 4-Agent Panel Debate)

1. **Living Sky-Clock & Big-Finger Geared Sandbox**
   - Cold-starts directly onto an interactive Jetpack Compose `Canvas` clock driven by a single continuous `totalMinutes` (`0f..1440f`) time model—strictly coupling the hour and minute hands (`hourAngle = (totalMinutes % 720f) * 0.5f`, `minuteAngle = (totalMinutes % 60f) * 6f`).
   - Ergonomic `56.dp+` offset outer grab-pucks (with a translucent rim-tether in Stage 1 so little fingers never cover numerals), colorblind-safe dual-coded hands (chunky coral arrow Hour Hand vs. sleek teal star-tipped Minute Hand), synchronized `CLOCK_TICK` haptics, a procedural dawn-to-night living sky, and **Pip the Owl** perched cleanly above the dial.
2. **"Magic Peek" X-Ray, Musical Marimba & Voice-First Scaffolding**
   - One-tap X-Ray overlay exposing radial **Hour-Zone pizza slices** (solving the classic `4:55 -> 5:55` first-grade misconception), rotating translucent 12:1 hub gears, half/quarter guides, outer `:05–:55` skip-count badges, and a toggleable synced digital bridge.
   - Stationary-tap-only (`<= 12.dp` gesture isolation) marimba numerals playing zero-asset synthesized tones (`AudioTrack`) + bundled Pip recordings with offline Android `TextToSpeech` fallback.
3. **Pip's Voice-Guided "Run the Day" Story Quests & Control-of-Error Coaching**
   - 26 curated daily routine story quests across all 5 stages (~75% constructive hand-setting + ~25% tactile clock-reading checks) with zero countdown timers and zero punishing red X's.
   - Off-target answers trigger warm spoken Montessori coaching and glow the target Hour-Zone slice or 5-minute jump arc; successes trigger Pip's roost confetti celebration.
4. **5-Stage Montessori Skill Ladder & Zero-Trap Parent Corner**
   - **Stage 1: Hour Explorers** (minute hand & minute badges completely omitted!) → **Stage 2: Half-Past Heroes** → **Stage 3: Quarter Crew** → **Stage 4: Five-Minute Flyers** → **Stage 5: Minute Masters**.
   - Local `SharedPreferences` progress persistence and a **3-second press-and-hold Parent Corner** to view mastery, switch/lock stages, and toggle scaffolds.
5. **High-Contrast Clocksmith & Pip's Hat Toybox**
   - Story stars unlock 7 procedural vector hats for Pip (kept above the dial), 4 WCAG ≥ 4.5:1 high-contrast dial palettes, and 4 synthesized chime instruments (Marimba, Cuckoo, Celesta, Kalimba).

## Build & Run

```bash
cd ticktock-sky
./gradlew testDebugUnitTest assembleDebug
```

The debug APK outputs to `app/build/outputs/apk/debug/app-debug.apk`.

## Pip recordings

Choose Eshan (default), Akshara, Jade or Darian in Parent Corner and tap **Try Pip’s voice**. The choice applies across profiles. Android plays a matching MP3 from `app/src/main/assets/pip/<voice>/` and uses installed offline English speech for other lines, including custom routines. Each filename is the lowercase SHA-256 of the exact UTF-8 request text, followed by `.mp3`. Only the spoken version expands numbers for pronunciation. No Android build or runtime step needs ElevenLabs access.

To refresh the inventory from the built-in curriculum and check missing audio, run these commands from `ticktock-sky`.

```bash
./gradlew :app:testDebugUnitTest --tests '*PipInventoryTest' --rerun
python3 tools/generate_pip.py --voice eshan
```

Review `build/pip.json` before generating. Substitute `akshara`, `jade` or `darian` for the other voices. Set `PIP_VOICE_ID` for Eshan or `AKSHARA_VOICE_ID` for Akshara. Use Python 3, FFmpeg on PATH, and a local process environment with a capped, text-to-speech-only `ELEVENLABS_API_KEY`. Keep credentials outside the repository. Only the commands with `--generate` send dialogue to ElevenLabs and use credits.

```bash
python3 tools/generate_pip.py --voice eshan --generate --limit 3
# Listen to the preview, greeting and seven o'clock before continuing.
python3 tools/generate_pip.py --voice eshan --generate
./gradlew testDebugUnitTest assembleDebug
```

The generator skips existing files. To change voice, settings or pronunciation for an existing line, move its MP3 out of the assets folder first. Review the resulting audio before distribution. The Parent Corner preview plays “It's four fifteen. That's quarter past four.”

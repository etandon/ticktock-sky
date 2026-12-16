"""Generate, normalize, and verify Pip recordings from the offline curriculum export."""
import argparse
import concurrent.futures
import hashlib
import json
import math
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "app/src/main/assets/pip"
DEFAULT_MODEL_ID = "eleven_multilingual_v2"
BITRATE_KBPS = 64
VOICES = {
    "eshan": os.environ.get("PIP_VOICE_ID") or "2Bek80a333rtbAznaDaC",
    "akshara": os.environ.get("AKSHARA_VOICE_ID") or "aIJPH7rAblwzFztVmhbK",
    "jade": "g7LVvkPWALzPxOQbF6OE",
    "darian": "gOupLcAkjEnguROwi4oS",
}
# Akshara is a cloned child voice: eleven_v4 preserves her true young vocal timbre,
# whereas eleven_multilingual_v2 aged the clone into an adult voice.
VOICE_MODELS = {
    "eshan": DEFAULT_MODEL_ID,
    "akshara": "eleven_v4",
    "jade": DEFAULT_MODEL_ID,
    "darian": DEFAULT_MODEL_ID,
}
DEFAULT_VOICE_SETTINGS = {
    "speed": 0.94,
    "stability": 0.50,
    "similarity_boost": 0.80,
    "style": 0.0,
    "use_speaker_boost": True,
}
VOICE_SETTINGS_BY_VOICE = {
    "akshara": {
        "speed": 1.0,
        "stability": 0.50,
        "similarity_boost": 0.90,
        "style": 0.0,
        "use_speaker_boost": True,
    },
}
LOUDNORM_TARGET = "I=-16:TP=-1.5:LRA=7"
SILENCE_TRIM = (
    "silenceremove=start_periods=1:start_duration=0.02:start_threshold=-45dB,"
    "areverse,"
    "silenceremove=start_periods=1:start_duration=0.02:start_threshold=-45dB,"
    "areverse"
)


def _is_finite_number(value) -> bool:
    try:
        return math.isfinite(float(value))
    except (TypeError, ValueError):
        return False


def normalize_and_encode(audio: bytes) -> bytes:
    """Apply gentle silence trimming, two-pass EBU R128 loudnorm, and 64 kbps mono MP3 encoding."""
    measure = subprocess.run(
        [
            "ffmpeg", "-v", "info", "-i", "pipe:0",
            "-af", f"{SILENCE_TRIM},loudnorm={LOUDNORM_TARGET}:print_format=json",
            "-f", "null", "-",
        ],
        input=audio,
        capture_output=True,
        check=True,
    )
    stderr = measure.stderr.decode("utf-8", errors="replace")
    loudnorm_filter = f"loudnorm={LOUDNORM_TARGET}"
    match = re.search(r"\{[^{}]*\"input_i\"[^{}]*\}", stderr, re.DOTALL)
    if match:
        stats = json.loads(match.group(0))
        keys = ("input_i", "input_tp", "input_lra", "input_thresh", "target_offset")
        if all(k in stats and _is_finite_number(stats[k]) for k in keys):
            loudnorm_filter = (
                f"loudnorm={LOUDNORM_TARGET}:linear=true:"
                f"measured_I={stats['input_i']}:"
                f"measured_TP={stats['input_tp']}:"
                f"measured_LRA={stats['input_lra']}:"
                f"measured_thresh={stats['input_thresh']}:"
                f"offset={stats['target_offset']}"
            )

    encoded = subprocess.run(
        [
            "ffmpeg", "-v", "error", "-xerror", "-i", "pipe:0",
            "-af", f"{SILENCE_TRIM},{loudnorm_filter}",
            "-ac", "1", "-ar", "44100", "-b:a", f"{BITRATE_KBPS}k",
            "-f", "mp3", "pipe:1",
        ],
        input=audio,
        capture_output=True,
        check=True,
    )
    return encoded.stdout


def record_via_http(key: str, voice_id: str, model_id: str, settings: dict, spoken: str) -> bytes:
    payload = {
        "text": spoken,
        "model_id": model_id,
        "voice_settings": settings,
    }
    request = urllib.request.Request(
        f"https://api.elevenlabs.io/v1/text-to-speech/{voice_id}?output_format=mp3_44100_128",
        data=json.dumps(payload).encode(),
        headers={"xi-api-key": key, "Content-Type": "application/json"},
    )
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            if response.headers.get_content_type() != "audio/mpeg":
                raise SystemExit("Unexpected audio format")
            return response.read()
    except urllib.error.HTTPError as error:
        detail = json.loads(error.read()).get("detail", {})
        status = detail.get("status") if isinstance(detail, dict) else "unknown"
        raise RuntimeError(f"ElevenLabs HTTP {error.code} ({status})") from None


def record_via_cli(cli_path: str, voice_id: str, model_id: str, settings: dict, spoken: str) -> bytes:
    with tempfile.NamedTemporaryFile(suffix=".mp3", delete=False) as tmp:
        tmp_path = Path(tmp.name)
    try:
        cmd = [
            cli_path, "text-to-speech", "convert",
            "--voice-id", voice_id,
            "--model-id", model_id,
            "--output-format", "mp3_44100_128",
            "--voice-settings.stability", str(settings["stability"]),
            "--voice-settings.similarity-boost", str(settings["similarity_boost"]),
            "--voice-settings.speed", str(settings["speed"]),
            "--text", spoken,
            "-o", str(tmp_path),
        ]
        if model_id != "eleven_v4":
            cmd.extend([
                "--voice-settings.style", str(settings["style"]),
                "--voice-settings.use-speaker-boost",
                "true" if settings["use_speaker_boost"] else "false",
            ])
        result = subprocess.run(cmd, capture_output=True, text=True, timeout=90)
        if result.returncode != 0:
            raise RuntimeError(f"elevenlabs CLI failed ({result.returncode}): {result.stderr.strip()}")
        audio = tmp_path.read_bytes()
        if len(audio) < 200:
            raise RuntimeError(f"elevenlabs CLI produced unexpectedly small audio ({len(audio)} bytes)")
        return audio
    finally:
        tmp_path.unlink(missing_ok=True)


def record(key: str | None, cli_path: str | None, voice_id: str, model_id: str, settings: dict, spoken: str) -> bytes:
    last_err = None
    for attempt in range(1, 5):
        try:
            if key:
                raw = record_via_http(key, voice_id, model_id, settings, spoken)
            elif cli_path:
                raw = record_via_cli(cli_path, voice_id, model_id, settings, spoken)
            else:
                raise SystemExit("Set ELEVENLABS_API_KEY or install & authenticate the elevenlabs CLI")
            return normalize_and_encode(raw)
        except Exception as err:
            last_err = err
            if attempt < 4:
                time.sleep(1.5 * attempt)
    raise SystemExit(f"Failed to generate {spoken!r} after retries: {last_err}")


def write_manifest(destination: Path, voice_name: str, voice_id: str, model_id: str) -> None:
    clips = sorted(p.name for p in destination.glob("*.mp3"))
    manifest = {
        "voice": voice_name,
        "voice_id": voice_id,
        "model_id": model_id,
        "bitrate_kbps": BITRATE_KBPS,
        "clip_count": len(clips),
    }
    (destination / "manifest.json").write_text(
        json.dumps(manifest, indent=2) + "\n", encoding="utf-8"
    )


def validate_existing_manifest(destination: Path, voice_id: str, force: bool) -> None:
    manifest_path = destination / "manifest.json"
    if not manifest_path.exists() or force:
        return
    existing = json.loads(manifest_path.read_text(encoding="utf-8"))
    recorded_id = existing.get("voice_id")
    if recorded_id and voice_id and recorded_id != voice_id:
        raise SystemExit(
            f"Voice ID mismatch in {manifest_path}: manifest has {recorded_id!r}, "
            f"requested {voice_id!r}. Re-run with --force to regenerate all clips."
        )


def optimize_existing(destination: Path, voice_name: str, voice_id: str | None, model_id: str, workers: int) -> None:
    clips = sorted(destination.glob("*.mp3"))
    if not clips:
        print(f"No existing clips found in {destination}")
        return
    before_bytes = sum(p.stat().st_size for p in clips)
    (ROOT / "build").mkdir(parents=True, exist_ok=True)

    def _opt_one(clip: Path) -> None:
        optimized = normalize_and_encode(clip.read_bytes())
        tmp = ROOT / "build" / f"opt-{voice_name}-{clip.name}.part"
        tmp.write_bytes(optimized)
        tmp.replace(clip)

    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
        for idx, _ in enumerate(pool.map(_opt_one, clips), 1):
            if idx % 50 == 0 or idx == len(clips):
                print(f"Optimized {idx}/{len(clips)} clips for {voice_name}", flush=True)

    after_bytes = sum(p.stat().st_size for p in clips)
    print(
        f"{voice_name}: {before_bytes / 1e6:.2f} MB -> {after_bytes / 1e6:.2f} MB "
        f"({len(clips)} clips)"
    )
    if voice_id:
        write_manifest(destination, voice_name, voice_id, model_id)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--generate", action="store_true", help="Spend ElevenLabs credits")
    parser.add_argument("--force", action="store_true", help="Regenerate existing clips")
    parser.add_argument(
        "--optimize-existing",
        action="store_true",
        help="Offline loudnorm + 64k mono re-encode of existing clips (no API key needed)",
    )
    parser.add_argument("--limit", type=int, help="Only consider the first N inventory entries")
    parser.add_argument("--workers", type=int, default=4, help="Parallel workers for generation/optimization")
    parser.add_argument("--voice", choices=VOICES, required=True)
    args = parser.parse_args()

    voice_id = VOICES[args.voice]
    model_id = VOICE_MODELS[args.voice]
    settings = VOICE_SETTINGS_BY_VOICE.get(args.voice, DEFAULT_VOICE_SETTINGS)
    destination = DEST / args.voice

    if args.optimize_existing:
        optimize_existing(destination, args.voice, voice_id, model_id, args.workers)
        return

    inventory = json.loads((ROOT / "build/pip.json").read_text(encoding="utf-8"))
    pending = []
    for line in inventory[: args.limit]:
        path = destination / (hashlib.sha256(line["text"].encode()).hexdigest() + ".mp3")
        if args.force or not path.exists():
            pending.append((path, line["spoken"]))
    print(
        f"[{args.voice}] {len(pending)} pending clips (of {len(inventory)} total), "
        f"{sum(len(s) for _, s in pending)} characters (model={model_id})"
    )
    if not pending or not args.generate:
        return
    if not voice_id or not voice_id.isalnum():
        raise SystemExit("Set the custom ElevenLabs voice ID as described in README.md")
    validate_existing_manifest(destination, voice_id, args.force)
    key = os.environ.pop("ELEVENLABS_API_KEY", None)
    cli_path = None if key else shutil.which("elevenlabs")
    if not key and not cli_path:
        raise SystemExit("Set ELEVENLABS_API_KEY or install & authenticate the elevenlabs CLI")
    destination.mkdir(parents=True, exist_ok=True)
    (ROOT / "build").mkdir(parents=True, exist_ok=True)

    def _gen_one(item: tuple[Path, str]) -> str:
        path, spoken = item
        audio = record(key, cli_path, voice_id, model_id, settings, spoken)
        temporary = ROOT / "build" / (args.voice + "-" + path.name + ".part")
        temporary.write_bytes(audio)
        temporary.replace(path)
        return spoken

    completed = 0
    pool = concurrent.futures.ThreadPoolExecutor(max_workers=args.workers)
    try:
        futures = [pool.submit(_gen_one, item) for item in pending]
        for fut in concurrent.futures.as_completed(futures):
            spoken = fut.result()
            completed += 1
            if completed <= 5 or completed % 25 == 0 or completed == len(pending):
                print(f"[{args.voice}] {completed}/{len(pending)} {spoken}", flush=True)
    except BaseException:
        pool.shutdown(wait=False, cancel_futures=True)
        raise
    else:
        pool.shutdown(wait=True)
    write_manifest(destination, args.voice, voice_id, model_id)


if __name__ == "__main__":
    main()

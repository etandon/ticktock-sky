"""Generate missing Pip recordings from the offline curriculum export."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import subprocess
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[1]
DEST = ROOT / "app/src/main/assets/pip"
VOICES = {
    "eshan": os.environ.get("PIP_VOICE_ID"),
    "akshara": os.environ.get("AKSHARA_VOICE_ID"),
    "jade": "g7LVvkPWALzPxOQbF6OE",
    "darian": "gOupLcAkjEnguROwi4oS",
}


def record(key, voice, spoken):
    payload = {
        "text": spoken,
        "model_id": "eleven_multilingual_v2",
        "voice_settings": {"speed": 0.94, "stability": 0.55, "similarity_boost": 0.75},
    }
    request = urllib.request.Request(
        f"https://api.elevenlabs.io/v1/text-to-speech/{voice}?output_format=mp3_44100_128",
        data=json.dumps(payload).encode(),
        headers={"xi-api-key": key, "Content-Type": "application/json"},
    )
    try:
        with urllib.request.urlopen(request, timeout=60) as response:
            if response.headers.get_content_type() != "audio/mpeg":
                raise SystemExit("Unexpected audio format")
            audio = response.read()
    except urllib.error.HTTPError as error:
        detail = json.loads(error.read()).get("detail", {})
        status = detail.get("status") if isinstance(detail, dict) else "unknown"
        raise SystemExit(f"ElevenLabs HTTP {error.code} ({status})") from None
    subprocess.run(["ffmpeg", "-v", "error", "-xerror", "-i", "pipe:0", "-f", "null", "-"],
                   input=audio, check=True)
    return audio


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--generate", action="store_true", help="Spend ElevenLabs credits")
    parser.add_argument("--limit", type=int, help="Only consider the first N inventory entries")
    parser.add_argument("--voice", choices=VOICES, required=True)
    args = parser.parse_args()
    voice = VOICES[args.voice]
    destination = DEST / args.voice
    inventory = json.loads((ROOT / "build/pip.json").read_text(encoding="utf-8"))
    pending = {}
    for line in inventory[:args.limit]:
        path = destination / (hashlib.sha256(line["text"].encode()).hexdigest() + ".mp3")
        if not path.exists():
            pending[path] = line["spoken"]
    print(f"{len(pending)} missing clips, {sum(map(len, pending.values()))} characters")
    if not pending or not args.generate:
        return
    key = os.environ.pop("ELEVENLABS_API_KEY", None)
    if not voice or not voice.isalnum():
        raise SystemExit("Set the custom ElevenLabs voice ID as described in README.md")
    if not key:
        raise SystemExit("Set ELEVENLABS_API_KEY for generation only")
    destination.mkdir(parents=True, exist_ok=True)
    for index, (path, spoken) in enumerate(pending.items(), 1):
        audio = record(key, voice, spoken)
        temporary = ROOT / "build" / (args.voice + "-" + path.name + ".part")
        temporary.write_bytes(audio)
        temporary.replace(path)
        print(f"{index}/{len(pending)} {spoken}", flush=True)


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
import argparse
import struct
import sys
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
OUT = REPO / "core/audio/src/main/assets/durations"
HOST = "https://mirrors.quranicaudio.com/everyayah"
FOLDERS = ["Alafasy_128kbps"]
VERSES = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118,
    64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18,
    45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40,
    31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3,
    9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]
BITRATES = [0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320]
SAMPLE_RATES = [44100, 48000, 32000]
SAMPLES_PER_FRAME = 1152


def after_id3(data):
    if data[:3] != b"ID3":
        return 0
    return 10 + (data[6] << 21 | data[7] << 14 | data[8] << 7 | data[9])


def encoder_padding(frame):
    header = max(frame.find(b"Xing"), frame.find(b"Info"))
    if header < 0:
        return None
    flags = struct.unpack(">I", frame[header + 4:header + 8])[0]
    lame = header + 8 + 4 * (flags & 1) + 4 * (flags >> 1 & 1) + 100 * (flags >> 2 & 1) + 4 * (flags >> 3 & 1)
    packed = int.from_bytes(frame[lame + 21:lame + 24], "big")
    return (packed >> 12) + (packed & 0xFFF)


def milliseconds(data):
    at = after_id3(data)
    frames = padding = rate = 0
    first = True
    while at + 4 <= len(data):
        bitrate, sampling = data[at + 2] >> 4, data[at + 2] >> 2 & 3
        if data[at] != 0xFF or data[at + 1] & 0xFE != 0xFA or bitrate in (0, 15) or sampling == 3:
            at += 1
            continue
        rate = SAMPLE_RATES[sampling]
        size = 144000 * BITRATES[bitrate] // rate + (data[at + 2] >> 1 & 1)
        found = encoder_padding(data[at:at + min(size, 200)]) if first else None
        if found is None:
            frames += 1
        else:
            padding = found
        first = False
        at += size
    if not frames:
        raise ValueError("no MP3 frames")
    return round((frames * SAMPLES_PER_FRAME - padding) * 1000 / rate)


def measure(folder, surah, ayah, cache):
    name = f"{surah:03}{ayah:03}.mp3"
    kept = cache / folder / name if cache else None
    if kept and kept.exists():
        return milliseconds(kept.read_bytes())
    with urllib.request.urlopen(f"{HOST}/{folder}/{name}", timeout=60) as response:
        data = response.read()
        if len(data) != int(response.headers["Content-Length"]):
            raise ValueError(f"{name} is cut off")
    if kept:
        kept.parent.mkdir(parents=True, exist_ok=True)
        kept.write_bytes(data)
    return milliseconds(data)


def table(folder, cache):
    verses = [(surah, ayah) for surah, count in enumerate(VERSES, 1) for ayah in range(1, count + 1)]
    with ThreadPoolExecutor(16) as pool:
        lengths = iter(list(pool.map(lambda verse: measure(folder, *verse, cache), verses)))
    return "".join(" ".join(str(next(lengths)) for _ in range(count)) + "\n" for count in VERSES)


def main():
    parser = argparse.ArgumentParser(description="Measure every verse file of the recitations the app ships.")
    parser.add_argument("--check", action="store_true", help="compare with the shipped lengths instead of writing")
    parser.add_argument("--cache", type=Path, help="folder to keep the audio in between runs")
    options = parser.parse_args()
    changed = []
    for folder in FOLDERS:
        out = OUT / f"{folder}.txt"
        measured = table(folder, options.cache)
        if not options.check:
            out.write_text(measured)
        elif out.read_text() != measured:
            changed.append(folder)
    if changed:
        sys.exit(f"Audio has changed: {', '.join(changed)}")


if __name__ == "__main__":
    main()

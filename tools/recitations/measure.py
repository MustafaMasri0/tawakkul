#!/usr/bin/env python3
import argparse
import statistics
import struct
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
ASSETS = REPO / "core/audio/src/main/assets"
HOST = "https://mirrors.quranicaudio.com/everyayah"
FOLDERS = [
    "Alafasy_128kbps",
    "Abdul_Basit_Murattal_192kbps",
    "Abdul_Basit_Mujawwad_128kbps",
    "Husary_128kbps",
    "Husary_Muallim_128kbps",
    "Minshawy_Murattal_128kbps",
    "Abu_Bakr_Ash-Shaatree_128kbps",
    "Saood_ash-Shuraym_128kbps",
    "Hani_Rifai_192kbps",
    "Maher_AlMuaiqly_64kbps",
]
VERSES = [
    7, 286, 200, 176, 120, 165, 206, 75, 129, 109, 123, 111, 43, 52, 99, 128, 111, 110, 98, 135, 112, 78, 118,
    64, 77, 227, 93, 88, 69, 60, 34, 30, 73, 54, 45, 83, 182, 88, 75, 85, 54, 53, 89, 59, 37, 35, 38, 29, 18,
    45, 60, 49, 62, 55, 78, 96, 29, 22, 24, 13, 14, 11, 11, 18, 12, 12, 30, 52, 52, 44, 28, 28, 20, 56, 40,
    31, 50, 40, 46, 42, 29, 19, 36, 25, 22, 17, 19, 26, 30, 20, 15, 21, 11, 8, 8, 19, 5, 8, 8, 11, 11, 8, 3,
    9, 5, 4, 7, 3, 6, 3, 5, 4, 5, 6,
]
MPEG_1 = (
    [0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320],
    [44100, 48000, 32000],
    1152,
)
MPEG_2 = (
    [0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160],
    [22050, 24000, 16000],
    576,
)
MPEG_2_5 = (MPEG_2[0], [11025, 12000, 8000], 576)
LAYER_3 = {0xFA: MPEG_1, 0xF2: MPEG_2, 0xE2: MPEG_2_5}
ATTEMPTS = 5
SHORTEST = 0.3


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
    samples = padding = rate = 0
    first = True
    while at + 4 <= len(data):
        bitrate, sampling = data[at + 2] >> 4, data[at + 2] >> 2 & 3
        layer = LAYER_3.get(data[at + 1] & 0xFE) if data[at] == 0xFF else None
        if not layer or bitrate in (0, 15) or sampling == 3:
            at += 1
            continue
        bitrates, rates, frame = layer
        rate = rates[sampling]
        size = frame * 125 * bitrates[bitrate] // rate + (data[at + 2] >> 1 & 1)
        found = encoder_padding(data[at:at + min(size, 200)]) if first else None
        if found is None:
            samples += frame
        else:
            padding = found
        first = False
        at += size
    if not samples:
        raise ValueError("no MP3 frames")
    return round((samples - padding) * 1000 / rate)


def download(address):
    request = urllib.request.Request(address, headers={"User-Agent": "verse-files/1"})
    for attempt in range(ATTEMPTS):
        try:
            with urllib.request.urlopen(request, timeout=60) as response:
                data = response.read()
                if len(data) == int(response.headers.get("Content-Length", len(data))):
                    return data
        except urllib.error.HTTPError as error:
            if error.code == 404:
                raise ValueError("missing") from error
        except OSError:
            pass
        time.sleep(2**attempt)
    raise ValueError("could not be downloaded")


def measure(folder, surah, ayah, cache):
    name = f"{surah:03}{ayah:03}.mp3"
    kept = cache / folder / name if cache else None
    if kept and kept.exists():
        data = kept.read_bytes()
    else:
        data = download(f"{HOST}/{folder}/{name}")
        if kept:
            kept.parent.mkdir(parents=True, exist_ok=True)
            kept.write_bytes(data)
    return milliseconds(data), len(data)


def attempt(folder, verse, cache):
    try:
        return measure(folder, *verse, cache)
    except ValueError as error:
        return f"{folder} {verse[0]}:{verse[1]} {error}"


def measure_all(folder, cache):
    with ThreadPoolExecutor(16) as pool:
        return list(pool.map(lambda verse: attempt(folder, verse, cache), verses()))


def verses():
    return [(surah, ayah) for surah, count in enumerate(VERSES, 1) for ayah in range(1, count + 1)]


def too_short(folder, lengths, usual):
    pace = statistics.median(length / other for length, other in zip(lengths, usual))
    return [
        f"{folder} {surah}:{ayah} is only {length} ms long"
        for (surah, ayah), length, other in zip(verses(), lengths, usual)
        if length < SHORTEST * pace * other
    ]


def lengths_table(values):
    values = iter(values)
    return "".join(" ".join(str(next(values)) for _ in range(count)) + "\n" for count in VERSES)


def sizes_table(values):
    values = iter(values)
    return "".join(f"{sum(next(values) for _ in range(count))}\n" for count in VERSES)


def main():
    parser = argparse.ArgumentParser(description="Measure every verse file of the recitations the app ships.")
    parser.add_argument("--check", action="store_true", help="compare with the shipped tables instead of writing")
    parser.add_argument("--cache", type=Path, help="folder to keep the audio in between runs")
    options = parser.parse_args()
    problems = []
    usual = None
    for folder in FOLDERS:
        measured = measure_all(folder, options.cache)
        broken = [verse for verse in measured if isinstance(verse, str)]
        if not broken:
            lengths, sizes = zip(*measured)
            usual = usual or lengths
            broken = too_short(folder, lengths, usual)
        problems += broken
        if broken:
            continue
        for kind, table in (("durations", lengths_table(lengths)), ("sizes", sizes_table(sizes))):
            out = ASSETS / kind / f"{folder}.txt"
            if not options.check:
                out.parent.mkdir(parents=True, exist_ok=True)
                out.write_text(table)
            elif not out.exists() or out.read_text() != table:
                problems.append(f"{folder} {kind} have changed")
    if problems:
        sys.exit("\n".join(problems))


if __name__ == "__main__":
    main()

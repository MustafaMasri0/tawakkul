#!/usr/bin/env python3
import argparse
import json
import math
import re
import sqlite3
import statistics
import subprocess
import sys
from array import array
from collections import defaultdict
from concurrent.futures import ProcessPoolExecutor, ThreadPoolExecutor
from pathlib import Path

from measure import ASSETS, HOST, REPO, VERSES, download, verses

API = "https://api.quran.com/api"
DATABASE = REPO / "core/database/src/main/assets/databases/quran.db"
RECITATIONS = {
    "Alafasy_128kbps": 7,
    "Abdul_Basit_Murattal_192kbps": 2,
    "Abdul_Basit_Mujawwad_128kbps": 1,
    "Husary_128kbps": 6,
    "Husary_Muallim_128kbps": 12,
    "Minshawy_Murattal_128kbps": 9,
    "Abu_Bakr_Ash-Shaatree_128kbps": 4,
    "Saood_ash-Shuraym_128kbps": 10,
    "Hani_Rifai_192kbps": 5,
}
SPLIT_IN_DATABASE = {(2, 181): 3, (8, 6): 4, (13, 37): 8}
JOINED_IN_DATABASE = {(37, 130): 4}
SHORTEST_WORD = 60
LONG_GAP = 1500
LARGEST_GROUP = 3
CLOSE = 250
ENOUGH_CLOSE = 0.6
SAME_LENGTH = 200
UNEXPLAINED = 3000
SAMPLE_RATE = 8000
BLOCK = 80
SPOKEN = 0.12


def fetch(path, cache):
    kept = cache / (re.sub(r"\W+", "_", path) + ".json") if cache else None
    if kept and kept.exists():
        return json.loads(kept.read_text())
    data = download(f"{API}/{path}")
    if kept:
        kept.parent.mkdir(parents=True, exist_ok=True)
        kept.write_bytes(data)
    return json.loads(data)


def verse_file_words(recitation, surah, cache):
    path = f"v4/recitations/{recitation}/by_chapter/{surah}?fields=segments&per_page=300"
    found = {}
    for file in fetch(path, cache)["audio_files"]:
        rows = [[int(value) for value in row] for row in file["segments"] or [] if len(row) == 4]
        found[int(file["verse_key"].split(":")[1])] = [(a + 1, b, start, end) for a, b, start, end in rows]
    return found


def surah_file_words(recitation, surah, cache):
    path = f"qdc/audio/reciters/{recitation}/audio_files?chapter={surah}&segments=true"
    found = {}
    for verse in fetch(path, cache)["audio_files"][0]["verse_timings"]:
        opens, closes = verse["timestamp_from"], verse["timestamp_to"]
        rows = [[round(value) for value in row] for row in verse["segments"] if len(row) == 3]
        words = [(word, word, start - opens, end - opens) for word, start, end in rows]
        found[int(verse["verse_key"].split(":")[1])] = (words, closes - opens)
    return found


def word_counts():
    query = (
        "select surah, ayah, count(*) from word join verse on verse.id = verse_id "
        "where not is_verse_end group by verse_id"
    )
    with sqlite3.connect(f"file:{DATABASE}?mode=ro", uri=True) as database:
        return {(surah, ayah): count for surah, ayah, count in database.execute(query)}


def renumbered(verse, rows, count):
    if verse in SPLIT_IN_DATABASE:
        split = SPLIT_IN_DATABASE[verse]
        return [(a + (a > split), b + (b >= split), start, end) for a, b, start, end in rows]
    if verse in JOINED_IN_DATABASE:
        joined = JOINED_IN_DATABASE[verse]
        return [(a - (a >= joined), b - (b >= joined), start, end) for a, b, start, end in rows]
    extra = max((b for _, b, _, _ in rows), default=0) - count
    if extra > 0 and rows[0][0] == 1 and not any(1 < a <= 1 + extra for a, _, _, _ in rows):
        return [(a - extra * (a > 1), b - extra * (a > 1), start, end) for a, b, start, end in rows]
    return rows


def usable(rows, count, length):
    kept = []
    for index, row in enumerate(rows):
        after = rows[index + 1][2] if index + 1 < len(rows) else length
        if min(after, row[3]) - row[2] >= SHORTEST_WORD:
            kept.append(row)
    if not kept or any(not 1 <= a <= b <= count for a, b, _, _ in kept):
        return None
    kept = without_strays(kept, count)
    if any(later[2] <= row[2] for row, later in zip(kept, kept[1:])) or kept[-1][2] >= length:
        return None
    return with_every_word(kept, count)


def without_strays(rows, count):
    kept = []
    for index, row in enumerate(rows):
        expected = kept[-1][1] + 1 if kept else 1
        after = rows[index + 1][0] if index + 1 < len(rows) else count + 1
        if row[0] == expected or after != expected:
            kept.append(row)
    return kept


def in_order(rows, count):
    return rows[-1][1] == count and all(later[0] <= row[1] + 1 for row, later in zip(rows, rows[1:]))


def with_every_word(rows, count):
    rows = list(rows)
    for word in range(1, count + 1):
        if any(a <= word <= b for a, b, _, _ in rows):
            continue
        place = next((index for index, row in enumerate(rows) if row[1] == word - 1), None)
        if place is None:
            place = next((index for index, row in enumerate(rows) if row[0] > word), None)
        if place is None:
            return None
        a, b, start, end = rows[place]
        if word > b and place + 1 < len(rows):
            end = max(end, rows[place + 1][2])
        rows[place] = (min(a, word), max(b, word), start, end)
    return rows if all(b - a < LARGEST_GROUP for a, b, _, _ in rows) else None


def steps_back(rows):
    return any(later[0] < row[0] for row, later in zip(rows, rows[1:]))


def shifted_to(rows, reference):
    starts = defaultdict(list)
    for a, _, start, _ in rows:
        starts[a].append(start)
    gaps = [min((other - start for start in starts[a]), key=abs) for a, _, other, _ in reference if a in starts]
    if not gaps:
        return None
    shift = round(statistics.median(gaps))
    if sum(abs(gap - shift) <= CLOSE for gap in gaps) < ENOUGH_CLOSE * len(reference):
        return None
    if any(start + shift < SHORTEST_WORD for _, _, start, _ in rows[1:]):
        return None
    return [(a, b, max(0, start + shift), end + shift) for a, b, start, end in rows]


def timed_words(verse, own, whole, count, length):
    if count == 1:
        return [(1, 1, 0, length)]
    own = usable(renumbered(verse, own, count), count, length)
    rows, span = whole
    rows = usable(renumbered(verse, rows, count), count, span)
    if rows and not in_order(rows, count):
        rows = None
    if own and rows and steps_back(rows):
        with_repeats = shifted_to(rows, own)
        if with_repeats and with_repeats[-1][2] < length:
            return with_repeats
    if own:
        return own
    return rows if rows and abs(span - length) <= SAME_LENGTH and rows[-1][2] < length else None


def spoken_outside(folder, verse, begins, ends):
    audio = download(f"{HOST}/{folder}/{verse[0]:03}{verse[1]:03}.mp3")
    decode = ["ffmpeg", "-v", "error", "-i", "-", "-ac", "1", "-ar", str(SAMPLE_RATE), "-f", "s16le", "-"]
    samples = array("h", subprocess.run(decode, input=audio, capture_output=True, check=True).stdout)
    blocks = [samples[at:at + BLOCK] for at in range(0, len(samples) - BLOCK, BLOCK)]
    loudness = [math.sqrt(sum(value * value for value in block) / BLOCK) for block in blocks]
    threshold = SPOKEN * sorted(loudness)[int(len(loudness) * 0.95)]
    millis = BLOCK * 1000 // SAMPLE_RATE
    spoken = [level > threshold for level in loudness]
    return max(sum(spoken[:begins // millis]), sum(spoken[ends // millis:])) * millis


def misplaced(folder, timed, lengths):
    doubtful = [
        (folder, verse, rows[0][2], rows[-1][3])
        for verse, rows in timed.items()
        if rows and (rows[0][2] > UNEXPLAINED or lengths[verse] - rows[-1][3] > UNEXPLAINED)
    ]
    with ProcessPoolExecutor() as pool:
        outside = list(pool.map(spoken_outside, *zip(*doubtful), chunksize=8)) if doubtful else []
    return {verse for (_, verse, _, _), spoken in zip(doubtful, outside) if spoken > UNEXPLAINED}


def encoded(rows, length):
    tokens = []
    before, reached = 0, 0
    rows = rows or []
    for index, (a, b, start, end) in enumerate(rows):
        at = start // 10
        words = "" if a == b == reached + 1 else f"@{a}" if a == b else f"@{a}-{b}"
        tokens.append(f"{at - before}{words}")
        before, reached = at, b
        after = rows[index + 1][2] if index + 1 < len(rows) else length
        if after - end > LONG_GAP:
            tokens.append(f"{end // 10 - before}@")
            before = end // 10
    return " ".join(tokens)


def table(timed, lengths):
    return "".join(
        "|".join(encoded(timed[surah, ayah], lengths[surah, ayah]) for ayah in range(1, count + 1)) + "\n"
        for surah, count in enumerate(VERSES, 1)
    )


def time_words(folder, counts, cache):
    recitation = RECITATIONS[folder]
    surahs = range(1, len(VERSES) + 1)
    with ThreadPoolExecutor(8) as pool:
        own = list(pool.map(lambda surah: verse_file_words(recitation, surah, cache), surahs))
        whole = list(pool.map(lambda surah: surah_file_words(recitation, surah, cache), surahs))
    shipped = (ASSETS / "durations" / f"{folder}.txt").read_text().split()
    lengths = dict(zip(verses(), map(int, shipped)))
    timed = {
        (surah, ayah): timed_words(
            (surah, ayah),
            own[surah - 1].get(ayah, []),
            whole[surah - 1].get(ayah, ([], 0)),
            counts[surah, ayah],
            lengths[surah, ayah],
        )
        for surah, ayah in verses()
    }
    wrong = misplaced(folder, timed, lengths)
    timed = {verse: None if verse in wrong else rows for verse, rows in timed.items()}
    untimed = [f"{surah}:{ayah}" for (surah, ayah), rows in timed.items() if not rows]
    repeats = sum(steps_back(rows) for rows in timed.values() if rows)
    print(f"{folder}: {repeats} verses with repeated words, {len(untimed)} without word timings: {' '.join(untimed)}")
    return table(timed, lengths)


def main():
    parser = argparse.ArgumentParser(description="Write when each word is recited in the verse files the app plays.")
    parser.add_argument("--check", action="store_true", help="compare with the shipped tables instead of writing")
    parser.add_argument("--cache", type=Path, help="folder to keep Quran.com's timings in between runs")
    options = parser.parse_args()
    counts = word_counts()
    changed = []
    for folder in RECITATIONS:
        words = time_words(folder, counts, options.cache)
        out = ASSETS / "words" / f"{folder}.txt"
        if not options.check:
            out.parent.mkdir(parents=True, exist_ok=True)
            out.write_text(words)
        elif not out.exists() or out.read_text() != words:
            changed.append(f"{folder} words have changed")
    if changed:
        sys.exit("\n".join(changed))


if __name__ == "__main__":
    main()

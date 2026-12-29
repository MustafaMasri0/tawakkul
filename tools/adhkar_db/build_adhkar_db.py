#!/usr/bin/env python3
import argparse
import hashlib
import json
import re
import sqlite3
import sys
import tempfile
from collections.abc import Iterator
from pathlib import Path

from book_sources import Book, Chapter, note_references, read_arabic, read_english, without_references

HERE = Path(__file__).parent
REPO = HERE.parents[1]
sys.path.insert(0, str(REPO / "tools/quran_db"))

from build_quran_db import (  # noqa: E402
    SEARCH_FOLDING,
    ArabicSearchText,
    TranslationSearchText,
    create_schema,
    finish_db,
    fresh_db,
    sha256,
)

SOURCES = json.loads((HERE / "sources.json").read_text())
BOOK = HERE / "book.json"
SHIPPED_IDS = HERE / "ids.txt"
LEFT_OUT = HERE / "left_out.json"
SCHEMA = REPO / "core/database/schemas/com.tawakkul.core.database.AdhkarDatabase/1.json"
DB_OUT = REPO / "core/database/src/main/assets/databases/adhkar.db"
QURAN_DB = REPO / "core/database/src/main/assets/databases/quran.db"

CHAPTER_COUNT = 132
UNNUMBERED = 10000
PRAYERS = {"Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"}
SETS = {"Morning", "Evening", "AfterPrayer", "Sleep"}
LANGUAGES = ("ar", "en")
SHARED_CHAPTERS = [(119, 120, 121)]
LOOSE = re.compile(r"[\s\"“”'«»{}()*.,،؛:;﴿﴾\u200f]|\[Surat[^\]]*\]")
QUOTES = re.compile(r"[\s\"“”«»{}*﴿﴾]|\(\(|\)\)")
VERSE_MARK = "§"
VERSE_NAMES = {"2:255": ["آية الكرسي", "Ayat al-Kursi"]}
NEVER_STRIPPED = {"اللهم"}
WRITTEN_COUNTS = {
    "ثلاثا وثلاثين": 33,
    "اربعا وثلاثين": 34,
    "ثلاث مرات": 3,
    "اربع مرات": 4,
    "سبع مرات": 7,
    "عشر مرات": 10,
    "مائه مره": 100,
}
EVENING_WORDS = {
    775: {"امسينا وامسي": "اصبحنا واصبح", "هذه الليله": "هذا اليوم", "بعدها": "بعده"},
    785: {"امسينا وبك اصبحنا": "اصبحنا وبك امسينا", "المصير": "النشور"},
    805: {"امسيت": "اصبحت"},
    815: {"امسي": "اصبح"},
    895: {
        "امسينا وامسي": "اصبحنا واصبح",
        "هذه الليله فتحها ونصرها ونورها وبركتها وهداها": "هذا اليوم فتحه ونصره ونوره وبركته وهداه",
        "ما فيها": "ما فيه",
        "ما بعدها": "ما بعده",
    },
    905: {"امسينا": "اصبحنا"},
}


class CheckError(Exception):
    pass


def require(condition: object, message: str) -> None:
    if not condition:
        raise CheckError(message)


def loose(text: str) -> str:
    return LOOSE.sub("", without_references(text))


def exact(text: str) -> str:
    return QUOTES.sub("", without_references(text))


def all_dhikr(book: dict) -> Iterator[tuple[dict, dict]]:
    for chapter in book["chapters"]:
        for dhikr in chapter["dhikr"]:
            yield chapter, dhikr


def verse_range(verses: str) -> tuple[int, int, int]:
    surah, ayahs = verses.split(":")
    first, _, last = ayahs.partition("-")
    return int(surah), int(first), int(last or first)


class AdhkarFolding(ArabicSearchText):
    def search_forms(self, word: str) -> list[str]:
        return [word] if word in NEVER_STRIPPED else super().search_forms(word)


class Quran:
    def __init__(self, path: Path):
        self.db = sqlite3.connect(f"file:{path}?mode=ro", uri=True)

    def surah_names(self, part: dict) -> tuple[str, str]:
        surah, _, _ = verse_range(part["verses"])
        return self.db.execute("SELECT name_ar, name_en FROM surah WHERE number = ?", (surah,)).fetchone()

    def text(self, part: dict) -> str:
        surah, first, last = verse_range(part["verses"])
        count = self.db.execute(
            "SELECT COUNT(*) FROM verse WHERE surah = ? AND ayah BETWEEN ? AND ?", (surah, first, last)
        ).fetchone()[0]
        require(first <= last and count == last - first + 1, f"{part['verses']} is not in the Quran")
        rows = self.db.execute(
            """SELECT ayah, position, text_simple FROM word JOIN verse ON verse.id = verse_id
            WHERE surah = ? AND ayah BETWEEN ? AND ? AND NOT is_verse_end ORDER BY word.id""",
            (surah, first, last),
        ).fetchall()
        start, end = part.get("word_range", (rows[0][1], rows[-1][1]))
        bounds = (first, start), (last, end)
        require(all(bound in {row[:2] for row in rows} for bound in bounds), f"{part} names words that aren't there")
        return " ".join(row[2] for row in rows if bounds[0] <= row[:2] <= bounds[1])


def check_shape(book: dict) -> None:
    chapters = book["chapters"]
    require([c["id"] for c in chapters] == list(range(1, CHAPTER_COUNT + 1)), "the chapters aren't 1 to 132")
    ids = [dhikr["id"] for _, dhikr in all_dhikr(book)]
    require(len(ids) == len(set(ids)), "an id is used twice")
    lost = set(map(int, SHIPPED_IDS.read_text().split())) - set(ids)
    require(not lost, f"personal records may point to {sorted(lost)}, so these ids must stay")
    numbered = [dhikr_id for dhikr_id in ids if dhikr_id < UNNUMBERED]
    require(numbered == sorted(numbered), "the ids don't follow the book's order")
    for chapter, dhikr in all_dhikr(book):
        name = f"dhikr {dhikr['id']}"
        require("count" in dhikr, f"{name} has no count tag")
        count = dhikr["count"]
        is_said = any("words" in part for part in dhikr["parts"])
        require(count is None or count > 0, f"{name} has a wrong count")
        require(count is not None or not is_said, f"{name} has words to say but no count")
        require("enough" not in dhikr or 0 < dhikr["enough"] < count, f"{name} has a wrong smaller count")
        require(dhikr["parts"], f"{name} is empty")
        require(all(chapter["title"][language] for language in LANGUAGES), f"chapter {chapter['id']} has no title")
        for part in dhikr["parts"]:
            texts = part["note"].values() if "note" in part else [part.get("words", part.get("verses"))]
            require(all(texts), f"{name} has an empty text")
    require(set(book["sets"]) == SETS, "the daily sets are wrong")
    counts = {dhikr["id"]: dhikr["count"] for _, dhikr in all_dhikr(book)}
    for name, entries in book["sets"].items():
        require(len({entry["dhikr"] for entry in entries}) == len(entries), f"{name} repeats a dhikr")
        for entry in entries:
            require(counts.get(entry["dhikr"]), f"{name} holds {entry['dhikr']}, which has no count")
            require(set(entry.get("prayers", [])) <= PRAYERS, f"{name} names an unknown prayer")


def check_written_counts(book: dict, arabic: ArabicSearchText) -> None:
    for _, dhikr in all_dhikr(book):
        notes = " ".join(arabic.normalize(part["note"]["ar"]) for part in dhikr["parts"] if "note" in part)
        written = next((count for words, count in WRITTEN_COUNTS.items() if words in notes), None)
        if dhikr["count"] is not None and written is not None:
            require(dhikr["count"] == written, f"dhikr {dhikr['id']} is tagged {dhikr['count']}, the book says {written}")


def is_evening_wording(dhikr: dict) -> bool:
    return dhikr["id"] in EVENING_WORDS


def part_texts(part: dict, language: str) -> list[str]:
    if "verses" in part:
        return [VERSE_MARK] if language == "ar" else []
    if "note" in part:
        return part["note"][language].split("\n")
    if language == "ar":
        return [part["words"]]
    spoken = part.get("transliteration", "").split("\n")
    meaning = part.get("translation", "").split("\n")
    if len(spoken) == len(meaning):
        return [text for pair in zip(spoken, meaning) for text in pair]
    return spoken + meaning


def chapter_texts(dhikr_list: list[dict], language: str) -> list[str]:
    texts = []
    for index, dhikr in enumerate(dhikr_list):
        parts = dhikr["parts"]
        following = dhikr_list[index + 1] if index + 1 < len(dhikr_list) else None
        closes_together = (
            following
            and following["id"] // 10 == dhikr["id"] // 10
            and not is_evening_wording(following)
            and "note" in parts[-1]
            and parts[-1] == following["parts"][-1]
        )
        for part in parts[:-1] if closes_together else parts:
            texts += part_texts(part, language)
    return [text for text in texts if text]


def published_verses(dhikr_list: list[dict]) -> list[str]:
    return [text for dhikr in dhikr_list for part in dhikr["parts"] for text in part.get("published_en", [])]


def without(text: str, left_out: list[str], name: str) -> str:
    for piece in map(loose, left_out):
        require(piece in text, f"{name} no longer holds a text that is left out: {piece[:40]}")
        text = text.replace(piece, "", 1)
    return text


def first_difference(source: str, book: str) -> str:
    at = next((i for i, (a, b) in enumerate(zip(source, book)) if a != b), min(len(source), len(book)))
    return f"the source has …{source[max(at - 20, 0) : at + 40]}…, the book …{book[max(at - 20, 0) : at + 40]}…"


def without_item_number(paragraph: str) -> str:
    return re.sub(r"^(\d+-\s*)?(\(\d+\))?", "", paragraph)


def check_chapter(source: list[Chapter], dhikr_list: list[dict], language: str, left_out: list[str], name: str) -> None:
    paragraphs = [text for chapter in source for text in chapter.paragraphs]
    if language == "ar":
        paragraphs = [without_item_number(text) for text in paragraphs]
        dhikr_list = [dhikr for dhikr in dhikr_list if not is_evening_wording(dhikr)]
        paragraphs = [re.sub(r"﴿[^﴾]{12,}﴾", VERSE_MARK, text) for text in paragraphs]
    texts = chapter_texts(dhikr_list, language)
    expected = without(loose("".join(paragraphs)), left_out, name)
    actual = loose("".join(texts))
    require(expected == actual, f"{name} differs: {first_difference(expected, actual)}")
    whole = exact("".join(paragraphs))
    for text in texts:
        require(exact(text).strip(".,،") in whole, f"{name} changes the punctuation of: {text[:80]}")


def check_verses(source: Chapter, dhikr_list: list[dict], quran: Quran, arabic: ArabicSearchText) -> None:
    def letters(text: str) -> str:
        return re.sub("[اء ]", "", arabic.normalize(text)).replace("يوود", "ييود")

    printed = re.findall(r"﴿([^﴾]{12,})﴾", " ".join(source.paragraphs))
    tagged = [part for dhikr in dhikr_list for part in dhikr["parts"] if "verses" in part]
    require(len(printed) == len(tagged), "a verse has no verse key")
    for text, part in zip(printed, tagged):
        require(letters(text) == letters(quran.text(part)), f"{part['verses']} isn't the verse printed: {text[:40]}")


def dhikr_notes(dhikr: dict, language: str) -> list[str]:
    def lines(field: str) -> list[str]:
        return [line for line in dhikr.get(field, {}).get(language, "").split("\n") if line]

    virtue, source = "".join(lines("virtue")), lines("source")
    if virtue:
        source = [virtue + (source[0] if source else ""), *source[1:]]
    return [loose(note) for note in lines("explanation") + source]


def check_notes(source: list[Chapter], book: Book, dhikr_list: list[dict], language: str, left_out: list[str]) -> None:
    references = [n for chapter in source for text in chapter.paragraphs for n in note_references(text)]
    skipped = [loose(text) for text in left_out]
    expected = [note for note in (loose(book.notes[n]) for n in references) if note not in skipped]
    actual, previous = [], []
    for dhikr in dhikr_list:
        notes = dhikr_notes(dhikr, language)
        at = len(actual)
        if notes != previous or expected[at : at + len(notes)] == notes:
            actual += notes
        previous = notes
    for ours, theirs in zip(actual, expected):
        require(ours == theirs, f"a footnote differs: {first_difference(theirs, ours)}")
    require(len(actual) == len(expected), f"{len(expected)} footnotes became {len(actual)} in {source[0].title}")


def check_evening_wording(book: dict, notes: list[str], arabic: ArabicSearchText) -> None:
    said = {
        dhikr["id"]: " ".join(arabic.normalize(part["words"]) for part in dhikr["parts"] if "words" in part)
        for _, dhikr in all_dhikr(book)
    }
    honorific = arabic.normalize("- صلى الله عليه وسلم -")
    for evening_id, swaps in EVENING_WORDS.items():
        evening = said[evening_id]
        for ours, morning in swaps.items():
            require(ours in evening, f"dhikr {evening_id} lost its evening words")
            evening = evening.replace(ours, morning)
        morning = said[evening_id // 10 * 10].replace(f" {honorific} ", " ")
        require(evening.split() == morning.split(), f"dhikr {evening_id} differs from the morning one in more than it should")
    printed = "\n".join(
        part["words"] for _, dhikr in all_dhikr(book) if is_evening_wording(dhikr) for part in dhikr["parts"] if "words" in part
    )
    pinned = SOURCES["en"]["evening_arabic_sha256"]
    require(hashlib.sha256(printed.encode()).hexdigest() == pinned, "the evening wording, read from the PDF by eye, has changed")
    evenings = [said[evening_id] for evening_id in EVENING_WORDS]
    for note in notes:
        fragment = arabic.normalize(note.split(":", 1)[1])
        require(any(fragment in evening for evening in evenings), f"no evening dhikr says: {note}")


def check(book: dict) -> None:
    for source in SOURCES.values():
        require(sha256(HERE / "sources" / source["file"]) == source["sha256"], f"{source['file']} has changed")
    arabic_text, quran = ArabicSearchText(SEARCH_FOLDING), Quran(QURAN_DB)
    left_out = json.loads(LEFT_OUT.read_text())
    check_shape(book)
    check_written_counts(book, arabic_text)
    check_evening_wording(book, left_out["ar"]["evening_notes"], arabic_text)
    sources = {
        "ar": read_arabic(HERE / "sources" / SOURCES["ar"]["file"]),
        "en": read_english(HERE / "sources" / SOURCES["en"]["file"]),
    }
    ours = {chapter["id"]: chapter for chapter in book["chapters"]}
    grouped = {number for group in SHARED_CHAPTERS for number in group}
    groups = [(number,) for number in ours if number not in grouped] + SHARED_CHAPTERS
    for language, source in sources.items():
        require(len(source.chapters) == CHAPTER_COUNT, f"the {language} source has {len(source.chapters)} chapters")
        for number, chapter in source.chapters.items():
            require(
                loose(chapter.title) == loose(ours[number]["title"][language]), f"the {language} title of {number} differs"
            )
        for group in groups:
            chapters = [source.chapters[number] for number in group]
            dhikr_list = [dhikr for number in group for dhikr in ours[number]["dhikr"]]
            skipped = left_out[language]["texts"].get(str(group[0]), [])
            if language == "en":
                skipped = skipped + published_verses(dhikr_list)
            check_chapter(chapters, dhikr_list, language, skipped, f"chapter {group[0]} ({language})")
            if language == "ar":
                dhikr_list = [dhikr for dhikr in dhikr_list if not is_evening_wording(dhikr)]
            check_notes(chapters, source, dhikr_list, language, left_out[language]["evening_notes"])
    for number, chapter in sources["ar"].chapters.items():
        check_verses(chapter, ours[number]["dhikr"], quran, arabic_text)


def search_text(chapter: dict, dhikr: dict, quran: Quran, folding: TranslationSearchText) -> str:
    texts = list(chapter["title"].values())
    for part in dhikr["parts"]:
        if "verses" in part:
            texts += [quran.text(part), *quran.surah_names(part), *VERSE_NAMES.get(part["verses"], [])]
            texts += part["published_en"]
        elif "note" in part:
            texts += part["note"].values()
        else:
            texts += [part[key] for key in ("words", "transliteration", "translation") if key in part]
    return folding.index_text(" ".join(texts))


def part_row(dhikr_id: int, position: int, part: dict) -> tuple:
    if "verses" in part:
        surah, first, last = verse_range(part["verses"])
        return (dhikr_id, position, None, None, None, None, None, surah, first, last, *part.get("word_range", (None, None)))
    note = part.get("note", {})
    texts = (part.get("words"), part.get("transliteration"), part.get("translation"), note.get("ar"), note.get("en"))
    return (dhikr_id, position, *texts, None, None, None, None, None)


def insert(db: sqlite3.Connection, table: str, rows: list[tuple]) -> None:
    db.executemany(f"INSERT INTO {table} VALUES ({', '.join('?' * len(rows[0]))})", rows)


def build(book: dict, path: Path) -> None:
    quran, folding = Quran(QURAN_DB), TranslationSearchText(AdhkarFolding(SEARCH_FOLDING))
    db = fresh_db(path)
    create_schema(db, SCHEMA)
    insert(db, "chapter", [(c["id"], c["title"]["ar"], c["title"]["en"]) for c in book["chapters"]])
    dhikr_rows, part_rows, search_rows = [], [], []
    for chapter in book["chapters"]:
        for position, dhikr in enumerate(chapter["dhikr"], start=1):
            texts = [
                dhikr.get(field, {}).get(language) or None
                for field in ("source", "virtue", "explanation")
                for language in LANGUAGES
            ]
            counting = (dhikr["count"], dhikr.get("enough"), int(dhikr.get("daily", False)))
            dhikr_rows.append((dhikr["id"], chapter["id"], position, *counting, *texts))
            part_rows += [part_row(dhikr["id"], index, part) for index, part in enumerate(dhikr["parts"], start=1)]
            search_rows.append((dhikr["id"], search_text(chapter, dhikr, quran, folding)))
    insert(db, "dhikr", dhikr_rows)
    insert(db, "dhikr_part", part_rows)
    insert(
        db,
        "adhkar_set_dhikr",
        [
            (name, position, entry["dhikr"], ",".join(entry.get("prayers", [])) or None)
            for name, entries in book["sets"].items()
            for position, entry in enumerate(entries, start=1)
        ],
    )
    db.executemany("INSERT INTO dhikr_search (rowid, text) VALUES (?, ?)", search_rows)
    db.execute("INSERT INTO dhikr_search (dhikr_search) VALUES ('optimize')")
    finish_db(db)


def contents(path: Path) -> dict[str, list[tuple]]:
    db = sqlite3.connect(f"file:{path}?mode=ro", uri=True)
    tables = [row[0] for row in db.execute("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name")]
    readable = [table for table in tables if not table.startswith("dhikr_search_")]
    result = {table: sorted(db.execute(f"SELECT rowid, * FROM {table}").fetchall(), key=str) for table in readable}
    result["version"] = db.execute("PRAGMA user_version").fetchall()
    db.close()
    return result


def check_shipped(book: dict) -> None:
    with tempfile.TemporaryDirectory() as folder:
        fresh = Path(folder) / "adhkar.db"
        build(book, fresh)
        shipped, expected = contents(DB_OUT), contents(fresh)
        stale = [table for table in expected if shipped.get(table) != expected[table]]
        require(not stale and shipped.keys() == expected.keys(), f"adhkar.db is out of date in {stale}: run {__file__}")


def main() -> int:
    parser = argparse.ArgumentParser(description="Build the read-only adhkar database, or check it against the book.")
    parser.add_argument("--check", action="store_true", help="only compare the texts and the shipped database")
    only_check = parser.parse_args().check
    book = json.loads(BOOK.read_text())
    try:
        check(book)
        if only_check:
            check_shipped(book)
        else:
            build(book, DB_OUT)
    except CheckError as error:
        print(error, file=sys.stderr)
        return 1
    said = sum(1 for _, dhikr in all_dhikr(book) if dhikr["count"])
    print(f"{len(book['chapters'])} chapters, {said} dhikr to say, {len(list(all_dhikr(book))) - said} to read: all as published")
    return 0


if __name__ == "__main__":
    sys.exit(main())

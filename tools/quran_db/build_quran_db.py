#!/usr/bin/env python3
import argparse
import hashlib
import json
import re
import shutil
import sqlite3
import statistics
import subprocess
import sys
import unicodedata
import urllib.request
import zipfile
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
SOURCES = json.loads((Path(__file__).parent / "sources.json").read_text())
SCHEMAS = REPO / "core/database/schemas"
QURAN_SCHEMA = SCHEMAS / "com.tawakkul.core.database.QuranDatabase/2.json"
TRANSLATION_SCHEMA = SCHEMAS / "com.tawakkul.core.database.TranslationDatabase/2.json"
DB_OUT = REPO / "core/database/src/main/assets/databases/quran.db"
RESOURCES_OUT = REPO / "core/database/src/main/assets/resources"
FONTS_OUT = REPO / "core/quran/src/main/assets/fonts/madani_v1"
SEARCH_FOLDING = REPO / "core/model/src/main/resources/com/tawakkul/core/model/arabic-search-folding.txt"

EDITION_ID = 1
PAGE_COUNT = 604
VERSE_COUNT = 6236
LINES_PER_PAGE = 15
OPENING_PAGES = {1: 8, 2: 8}
SHORT_LINE = 0.9
LINE_TYPES = {"ayah": "verse", "surah_name": "surah_name", "basmallah": "basmala"}
REVELATION = {"makkah": "Meccan", "madinah": "Medinan"}

BUILT_IN_RESOURCES = [
    {
        "id": "en-saheeh",
        "name": "Saheeh International",
        "language": "en",
        "author": "Saheeh International",
        "type": "translation",
        "version": 2,
        "source": "saheeh",
        "field": "t",
    },
    {
        "id": "ar-muyassar",
        "name": "التفسير الميسر",
        "language": "ar",
        "author": "مجمع الملك فهد لطباعة المصحف الشريف",
        "type": "tafsir",
        "version": 2,
        "source": "muyassar",
        "field": "text",
    },
]


class Sources:
    def __init__(self, cache: Path):
        self.cache = cache

    def qul(self, name: str) -> Path:
        source = SOURCES["qul"]["files"][name]
        target = self.cache / "qul" / name
        archive = target.with_suffix(".zip")
        if not archive.exists() or sha256(archive) != source["sha256"]:
            archive.parent.mkdir(parents=True, exist_ok=True)
            request = urllib.request.Request(SOURCES["qul"]["base_url"] + source["path"], headers={"User-Agent": "curl/8"})
            with urllib.request.urlopen(request) as response:
                archive.write_bytes(response.read())
            if sha256(archive) != source["sha256"]:
                raise ValueError(f"{name} download does not match its pinned checksum")
            shutil.rmtree(target, ignore_errors=True)
        if not target.exists():
            with zipfile.ZipFile(archive) as files:
                files.extractall(target)
        entries = [p for p in target.iterdir() if not p.name.startswith(".")]
        return entries[0] if len(entries) == 1 and entries[0].is_file() else target

    def git(self, name: str) -> Path:
        source = SOURCES["git"][name]
        target = self.cache / "git" / name
        marker = target / ".tawakkul-commit"
        if marker.exists() and marker.read_text() == source["commit"]:
            return target
        shutil.rmtree(target, ignore_errors=True)
        target.mkdir(parents=True)

        def git(*args: str) -> None:
            subprocess.run(["git", "-C", str(target), *args], check=True)

        git("init", "-q")
        git("remote", "add", "origin", source["repo"])
        git("sparse-checkout", "set", "--no-cone", *source["paths"])
        git("fetch", "-q", "--depth", "1", "--filter=blob:none", "origin", source["commit"])
        git("checkout", "-q", "FETCH_HEAD")
        marker.write_text(source["commit"])
        return target


class ArabicSearchText:
    def __init__(self, rules: Path):
        self.remove: list[range] = []
        self.fold: dict[int, str] = {}
        self.letters: list[range] = []
        self.strip: list[str] = []
        for parts in (line.split() for line in rules.read_text().splitlines() if line.strip()):
            kind, values = parts[0], parts[1:]
            if kind == "remove":
                self.remove += [self.range(value) for value in values]
            elif kind == "fold":
                self.fold[int(values[0], 16)] = chr(int(values[1], 16)) if len(values) > 1 else ""
            elif kind == "letters":
                self.letters += [self.range(value) for value in values]
            elif kind == "strip":
                self.strip += ["".join(chr(int(code, 16)) for code in value.split(",")) for value in values]
            else:
                raise ValueError(f"unknown rule {kind}")

    @staticmethod
    def range(value: str) -> range:
        bounds = [int(bound, 16) for bound in value.split("-")]
        return range(bounds[0], bounds[-1] + 1)

    def fold_char(self, char: str) -> str | None:
        code = ord(char)
        if any(code in r for r in self.remove):
            return ""
        if code in self.fold:
            return self.fold[code]
        return char if any(code in r for r in self.letters) else None

    def normalize(self, text: str) -> str:
        folded = [self.fold_char(char) for char in text]
        return " ".join("".join(" " if char is None else char for char in folded).split())

    def search_forms(self, word: str) -> list[str]:
        stripped = [word[len(prefix) :] for prefix in self.strip if word.startswith(prefix)]
        return [word] + [form for form in stripped if len(form) >= 3]


class TranslationSearchText:
    APOSTROPHES = "'’‘ʼʿʾ`"

    def __init__(self, arabic: ArabicSearchText):
        self.arabic = arabic

    def fold_char(self, char: str) -> str:
        category = unicodedata.category(char)
        if char in self.APOSTROPHES or category == "Mn":
            return ""
        if category == "Nd":
            return str(unicodedata.digit(char))
        arabic = self.arabic.fold_char(char)
        if arabic is not None:
            return arabic
        base = "".join(c for c in unicodedata.normalize("NFD", char) if unicodedata.category(c) != "Mn").lower()
        return base if base.isalpha() else " "

    def index_text(self, text: str) -> str:
        words = "".join(self.fold_char(char) for char in text).split()
        return " ".join(form for word in words for form in self.arabic.search_forms(word))


def sha256(path: Path) -> str:
    return hashlib.sha256(path.read_bytes()).hexdigest()


def load_json(path: Path) -> dict:
    return json.loads(path.read_text(encoding="utf-8"))


def read_words(glyphs: dict) -> list[dict]:
    words = sorted(glyphs.values(), key=lambda word: word["id"])
    if [word["id"] for word in words] != list(range(1, len(words) + 1)):
        raise ValueError("word ids are not contiguous")
    last_position: dict[tuple[int, int], int] = {}
    for word in words:
        key = (int(word["surah"]), int(word["ayah"]))
        last_position[key] = max(last_position.get(key, 0), int(word["word"]))
    for word in words:
        key = (int(word["surah"]), int(word["ayah"]))
        word["key"] = key
        word["position"] = int(word["word"])
        word["is_verse_end"] = word["position"] == last_position[key]
    return words


def read_page_lines(layout: Path, words: list[dict]) -> list[tuple]:
    db = sqlite3.connect(layout)
    rows = db.execute(
        "SELECT page_number, line_number, line_type, is_centered, first_word_id, last_word_id, surah_number "
        "FROM pages ORDER BY page_number, line_number",
    ).fetchall()
    db.close()
    lines = []
    covered = 0
    named_surah = None
    for page, line, kind, centered, first, last, surah in rows:
        kind = LINE_TYPES[kind]
        if kind == "verse":
            first, last = int(first), int(last)
            surahs = {words[i - 1]["key"][0] for i in range(first, last + 1)}
            if len(surahs) != 1:
                raise ValueError(f"page {page} line {line} mixes surahs")
            surah = surahs.pop()
            if first != covered + 1:
                raise ValueError(f"page {page} line {line} skips or repeats words")
            covered = last
        elif kind == "surah_name":
            first = last = None
            surah = named_surah = int(surah)
        else:
            first = last = None
            surah = named_surah
        lines.append((EDITION_ID, page, line, kind, int(centered), first, last, surah))
    if covered != len(words):
        raise ValueError(f"layout places {covered} of {len(words)} words")
    for page in range(1, PAGE_COUNT + 1):
        expected = list(range(1, OPENING_PAGES.get(page, LINES_PER_PAGE) + 1))
        if [line[2] for line in lines if line[1] == page] != expected:
            raise ValueError(f"page {page} does not have lines {expected}")
    return lines


def check_fonts(words: list[dict], lines: list[tuple], fonts: Path) -> None:
    from fontTools.ttLib import TTFont

    for page in range(1, PAGE_COUNT + 1):
        font = TTFont(fonts / f"p{page}.ttf")
        cmap, metrics = font.getBestCmap(), font["hmtx"]
        widths = {}
        for _, _, line, kind, centered, first, last, _ in (row for row in lines if row[1] == page):
            if kind != "verse":
                continue
            glyphs = "".join(words[i - 1]["text"] for i in range(first, last + 1))
            missing = {g for g in glyphs if ord(g) not in cmap}
            if missing:
                raise ValueError(f"page {page} font lacks {sorted(hex(ord(g)) for g in missing)}")
            widths[line] = (sum(metrics[cmap[ord(g)]][0] for g in glyphs), centered)
        if page in OPENING_PAGES:
            continue
        typical = statistics.median(width for width, _ in widths.values())
        for line, (width, centered) in widths.items():
            if bool(centered) != (width < SHORT_LINE * typical):
                raise ValueError(f"page {page} line {line} centring disagrees with its measured width")


def read_simple_words(data: dict, words: list[dict], search_text: ArabicSearchText) -> dict[int, str]:
    simple = {}
    for word in words:
        location = (*word["key"], word["position"])
        source = data.get(":".join(str(part) for part in location), {}).get("text", "")
        text = "" if word["is_verse_end"] else search_text.normalize(source)
        if not text and not word["is_verse_end"]:
            raise ValueError(f"word {location} has no simple spelling")
        simple[word["id"]] = text
    return simple


def create_schema(db: sqlite3.Connection, path: Path) -> None:
    schema = json.loads(path.read_text())["database"]
    for entity in schema["entities"]:
        db.execute(entity["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
        for index in entity.get("indices", []):
            db.execute(index["createSql"].replace("${TABLE_NAME}", entity["tableName"]))
    for query in schema["setupQueries"]:
        db.execute(query)
    db.execute(f"PRAGMA user_version = {schema['version']}")


def fresh_db(path: Path) -> sqlite3.Connection:
    path.parent.mkdir(parents=True, exist_ok=True)
    path.unlink(missing_ok=True)
    return sqlite3.connect(path)


def finish_db(db: sqlite3.Connection) -> None:
    db.commit()
    db.execute("VACUUM")
    db.close()


def starts(metadata: dict, verse_ids: dict) -> list[int]:
    keys = [entry["first_verse_key"] for entry in metadata.values()]
    return sorted(verse_ids[tuple(int(part) for part in key.split(":"))] for key in keys)


def build_quran_db(sources: Sources) -> None:
    words = read_words(load_json(sources.qul("glyphs")))
    lines = read_page_lines(sources.qul("layout"), words)
    check_fonts(words, lines, sources.qul("page_fonts"))

    verse_keys = list(dict.fromkeys(word["key"] for word in words))
    if len(verse_keys) != VERSE_COUNT:
        raise ValueError(f"layout has {len(verse_keys)} verses")
    verse_ids = {key: index for index, key in enumerate(verse_keys, start=1)}
    page_of_word = {}
    for _, page, _, kind, _, first, last, _ in lines:
        if kind == "verse":
            page_of_word.update({i: page for i in range(first, last + 1)})
    first_page = {}
    for word in words:
        first_page.setdefault(word["key"], page_of_word[word["id"]])
    header_page = {}
    for _, page, _, kind, _, _, _, surah in lines:
        if kind == "surah_name":
            header_page.setdefault(surah, page)
    if sorted(header_page) != list(range(1, 115)):
        raise ValueError("layout does not name every surah")

    juz_starts = starts(load_json(sources.qul("juz")), verse_ids)
    quarter_starts = starts(load_json(sources.qul("rub")), verse_ids)
    uthmani = load_json(sources.qul("uthmani"))
    search_text = ArabicSearchText(SEARCH_FOLDING)
    simple_words = read_simple_words(load_json(sources.qul("imlaei")), words, search_text)
    names = load_json(sources.qul("surah_names"))
    meanings = load_json(sources.git("surah_meanings") / "metadata/surah-info.json")

    def ordinal(starts_at: list[int], verse_id: int) -> int:
        return sum(1 for start in starts_at if start <= verse_id)

    db = fresh_db(DB_OUT)
    create_schema(db, QURAN_SCHEMA)
    db.execute("INSERT INTO edition VALUES (?, ?, ?)", (EDITION_ID, "Madani 604 pages, KFGQPC V1", PAGE_COUNT))
    for number in range(1, 115):
        name = names[str(number)]
        verse_count = sum(1 for surah, _ in verse_keys if surah == number)
        if verse_count != name["verses_count"]:
            raise ValueError(f"surah {number} verse count disagrees")
        db.execute(
            "INSERT INTO surah VALUES (?, ?, ?, ?, ?, ?, ?)",
            (
                number,
                name["name_arabic"],
                name["name_simple"],
                meanings[str(number)]["nameEnTrans"],
                verse_count,
                REVELATION[name["revelation_place"]],
                header_page[number],
            ),
        )
    for (surah, ayah), verse_id in verse_ids.items():
        db.execute(
            "INSERT INTO verse VALUES (?, ?, ?, ?, ?, ?, ?)",
            (
                verse_id,
                surah,
                ayah,
                first_page[(surah, ayah)],
                ordinal(juz_starts, verse_id),
                ordinal(quarter_starts, verse_id),
                uthmani[f"{surah}:{ayah}"]["text"],
            ),
        )
    db.executemany(
        "INSERT INTO word VALUES (?, ?, ?, ?, ?, ?)",
        [
            (w["id"], verse_ids[w["key"]], w["position"], w["text"], int(w["is_verse_end"]), simple_words[w["id"]])
            for w in words
        ],
    )
    verse_text: dict[int, list[str]] = {}
    for word in words:
        forms = [form for token in simple_words[word["id"]].split() for form in search_text.search_forms(token)]
        verse_text.setdefault(verse_ids[word["key"]], []).extend(forms)
    db.executemany(
        "INSERT INTO verse_search (rowid, text_simple) VALUES (?, ?)",
        [(verse_id, " ".join(text for text in texts if text)) for verse_id, texts in verse_text.items()],
    )
    db.executemany("INSERT INTO page_line VALUES (?, ?, ?, ?, ?, ?, ?, ?)", lines)
    finish_db(db)


def resource_entries(data: dict, field: str) -> list[tuple[int, int, str]]:
    keys = [(s, a) for s in range(1, 115) for a in range(1, 300) if f"{s}:{a}" in data]
    if len(keys) != VERSE_COUNT:
        raise ValueError(f"resource covers {len(keys)} verses")
    entries: dict[str, list] = {}
    for verse_id, (surah, ayah) in enumerate(keys, start=1):
        value = data[f"{surah}:{ayah}"]
        owner = value if isinstance(value, str) else f"{surah}:{ayah}"
        if owner not in entries:
            entries[owner] = [verse_id, verse_id, data[owner][field].strip()]
        entries[owner][1] = verse_id
    return [tuple(entry) for entry in entries.values()]


def plain_text(text: str) -> str:
    paragraphs = re.findall(r"<p>(.*?)</p>", text, re.DOTALL)
    if not paragraphs:
        return text
    return "\n\n".join(re.sub(r"<[^>]+>", "", p).strip() for p in paragraphs if not p.startswith("•"))


def build_resources(sources: Sources) -> None:
    RESOURCES_OUT.mkdir(parents=True, exist_ok=True)
    search_text = TranslationSearchText(ArabicSearchText(SEARCH_FOLDING))
    installed = []
    for resource in BUILT_IN_RESOURCES:
        entries = resource_entries(load_json(sources.qul(resource["source"])), resource["field"])
        file_name = f"{resource['id']}.db"
        db = fresh_db(RESOURCES_OUT / file_name)
        create_schema(db, TRANSLATION_SCHEMA)
        fields = ("id", "name", "language", "author", "type", "version")
        db.execute("INSERT INTO info VALUES (?, ?, ?, ?, ?, ?)", tuple(resource[f] for f in fields))
        db.executemany("INSERT INTO entry VALUES (?, ?, ?)", entries)
        db.executemany(
            "INSERT INTO entry_search (rowid, text) VALUES (?, ?)",
            [(first, search_text.index_text(plain_text(text))) for first, _, text in entries],
        )
        db.execute("INSERT INTO entry_search (entry_search) VALUES ('optimize')")
        finish_db(db)
        installed.append({f: resource[f] for f in ("id", "type", "language", "version")} | {"file": file_name})
    (RESOURCES_OUT / "installed.json").write_text(json.dumps({"resources": installed}, ensure_ascii=False, indent=2) + "\n")


def copy_fonts(sources: Sources) -> None:
    shutil.rmtree(FONTS_OUT, ignore_errors=True)
    FONTS_OUT.mkdir(parents=True)
    pages = sources.qul("page_fonts")
    for page in range(1, PAGE_COUNT + 1):
        shutil.copyfile(pages / f"p{page}.ttf", FONTS_OUT / f"p{page:03}.ttf")
    shutil.copyfile(sources.qul("surah_name_font"), FONTS_OUT / "surah_names.ttf")
    shutil.copyfile(sources.git("basmala_font") / "mushaf/QCF_BSML.TTF", FONTS_OUT / "basmala.ttf")


def main() -> int:
    parser = argparse.ArgumentParser(description="Build the read-only Quran database, resource files and fonts.")
    parser.add_argument("--cache", type=Path, default=Path.home() / ".cache/tawakkul-quran-sources")
    sources = Sources(parser.parse_args().cache)
    build_quran_db(sources)
    build_resources(sources)
    copy_fonts(sources)
    return 0


if __name__ == "__main__":
    sys.exit(main())

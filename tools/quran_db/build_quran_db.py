#!/usr/bin/env python3
import argparse
import json
import re
import shutil
import sqlite3
import statistics
import subprocess
import sys
from dataclasses import dataclass
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
SOURCES = json.loads((Path(__file__).parent / "sources.json").read_text())
SCHEMA = REPO / "core/database/schemas/com.tawakkul.core.database.QuranDatabase/1.json"
DB_OUT = REPO / "core/database/src/main/assets/databases/quran.db"
RESOURCES_OUT = REPO / "core/database/src/main/assets/resources"
FONTS_OUT = REPO / "core/quran/src/main/assets/fonts/madani_v1"

EDITION_ID = 1
PAGE_COUNT = 604
VERSE_COUNT = 6236
LINES_PER_PAGE = 15
OPENING_PAGES = {1: 8, 2: 8}
NO_BASMALA_LINE = {1, 9}
SHORT_LINE = 0.9

BUILT_IN_RESOURCES = [
    {
        "id": "en-saheeh",
        "name": "Saheeh International",
        "language": "en",
        "author": "Saheeh International",
        "type": "translation",
        "version": 1,
        "source": "translations/tanzil/en-sahih.json",
    },
    {
        "id": "ar-muyassar",
        "name": "التفسير الميسر",
        "language": "ar",
        "author": "مجمع الملك فهد لطباعة المصحف الشريف",
        "type": "tafsir",
        "version": 1,
        "source": "translations/tanzil/ar-muyassar.json",
    },
]


@dataclass
class WordRow:
    id: int
    surah: int
    ayah: int
    position: int
    glyph: str
    is_verse_end: bool
    page: int
    line: int


def fetch(name: str, cache: Path) -> Path:
    source = SOURCES[name]
    target = cache / name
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


def parse_tanzil_metadata(path: Path) -> dict[str, list[list]]:
    text = path.read_text(encoding="utf-8")
    tables = {}
    for name in ("Sura", "Juz", "HizbQaurter", "Page"):
        body = re.search(rf"QuranData\.{name} = \[(.*?)\n\];", text, re.S).group(1)
        rows = []
        for raw in re.findall(r"\[([^\[\]]*)\]", body):
            cells = re.findall(r"'[^']*'|\"[^\"]*\"|[^,\s]+", raw)
            sentinel = len(cells) < 8 if name == "Sura" else cells[:1] == ["115"]
            if cells and cells[0].isdigit() and not sentinel:
                rows.append([cell.strip().strip("'\"") for cell in cells])
        tables[name] = rows
    return tables


def read_layout(assets: Path) -> list[WordRow]:
    words: list[WordRow] = []
    for page in range(1, PAGE_COUNT + 1):
        data = json.loads((assets / f"pages/{page}.json").read_text(encoding="utf-8"))
        for surah in data["surahs"]:
            for ayah in surah["ayahs"]:
                for position, word in enumerate(ayah["words"], start=1):
                    words.append(
                        WordRow(
                            id=len(words) + 1,
                            surah=surah["surahNum"],
                            ayah=ayah["ayahNum"],
                            position=position,
                            glyph=word["code"],
                            is_verse_end=position == len(ayah["words"]),
                            page=page,
                            line=word["lineNumber"],
                        ),
                    )
    return words


def short_lines(words: list[WordRow], fonts: Path) -> set[tuple[int, int]]:
    from fontTools.ttLib import TTFont

    glyphs_by_line: dict[tuple[int, int], str] = {}
    for word in words:
        glyphs_by_line[(word.page, word.line)] = glyphs_by_line.get((word.page, word.line), "") + word.glyph
    short = set()
    for page in range(1, PAGE_COUNT + 1):
        font = TTFont(fonts / f"p{page}.ttf")
        cmap, metrics = font.getBestCmap(), font["hmtx"]
        widths = {
            line: sum(metrics[cmap[ord(g)]][0] for g in glyphs)
            for (p, line), glyphs in glyphs_by_line.items()
            if p == page
        }
        typical = statistics.median(widths.values())
        short.update((page, line) for line, width in widths.items() if width < SHORT_LINE * typical)
    return short


def build_page_lines(words: list[WordRow], short: set[tuple[int, int]]) -> list[tuple]:
    lines: dict[tuple[int, int], dict] = {}
    for word in words:
        key = (word.page, word.line)
        line = lines.setdefault(key, {"type": "verse", "first": word.id, "last": word.id, "surah": word.surah})
        if line["surah"] != word.surah:
            raise ValueError(f"line {key} mixes surahs")
        line["last"] = word.id

    def place(page: int, line: int, kind: str, surah: int) -> None:
        while line < 1:
            page -= 1
            line += LINES_PER_PAGE
        if (page, line) in lines:
            raise ValueError(f"surah {surah} {kind} collides with page {page} line {line}")
        lines[(page, line)] = {"type": kind, "first": None, "last": None, "surah": surah}

    for word in words:
        if word.ayah == 1 and word.position == 1:
            if word.surah in NO_BASMALA_LINE:
                place(word.page, word.line - 1, "surah_name", word.surah)
            else:
                place(word.page, word.line - 2, "surah_name", word.surah)
                place(word.page, word.line - 1, "basmala", word.surah)

    for page in range(1, PAGE_COUNT + 1):
        expected = set(range(1, OPENING_PAGES.get(page, LINES_PER_PAGE) + 1))
        present = {line for (p, line) in lines if p == page}
        if present != expected:
            raise ValueError(f"page {page} has lines {sorted(present)}, expected {sorted(expected)}")

    rows = []
    for (page, line), value in sorted(lines.items()):
        is_centered = value["type"] == "verse" and (page in OPENING_PAGES or (page, line) in short)
        rows.append((EDITION_ID, page, line, value["type"], int(is_centered), value["first"], value["last"], value["surah"]))
    return rows


def check_fonts(words: list[WordRow], fonts: Path) -> None:
    from fontTools.ttLib import TTFont

    by_page: dict[int, set[str]] = {}
    for word in words:
        by_page.setdefault(word.page, set()).update(word.glyph)
    for page, glyphs in by_page.items():
        cmap = TTFont(fonts / f"p{page}.ttf").getBestCmap()
        missing = [g for g in glyphs if ord(g) not in cmap]
        if missing:
            raise ValueError(f"page {page} font lacks {[hex(ord(g)) for g in missing]}")


def create_schema(db: sqlite3.Connection) -> None:
    schema = json.loads(SCHEMA.read_text())["database"]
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


def build_quran_db(assets: Path, fonts_repo: Path) -> None:
    meta = parse_tanzil_metadata(assets / "metadata/quran-data.js")
    surah_info = json.loads((assets / "metadata/surah-info.json").read_text(encoding="utf-8"))
    uthmani = json.loads((assets / "text/quran-uthmani.json").read_text(encoding="utf-8"))
    words = read_layout(assets)
    check_fonts(words, fonts_repo / "public/fonts/quran/hafs/v1/ttf")
    page_lines = build_page_lines(words, short_lines(words, fonts_repo / "public/fonts/quran/hafs/v1/ttf"))

    verse_keys = list(dict.fromkeys((w.surah, w.ayah) for w in words))
    if len(verse_keys) != VERSE_COUNT:
        raise ValueError(f"layout has {len(verse_keys)} verses")
    verse_ids = {key: index for index, key in enumerate(verse_keys, start=1)}
    first_page = {}
    for word in words:
        first_page.setdefault((word.surah, word.ayah), word.page)

    def starts(table: str) -> list[int]:
        return [verse_ids[(int(row[0]), int(row[1]))] for row in meta[table]]

    juz_starts, quarter_starts = starts("Juz"), starts("HizbQaurter")
    tanzil_pages = starts("Page")
    for page, start in enumerate(tanzil_pages, start=1):
        if first_page[verse_keys[start - 1]] != page:
            raise ValueError(f"page {page} start disagrees with Tanzil page data")

    def ordinal(starts_at: list[int], verse_id: int) -> int:
        return sum(1 for s in starts_at if s <= verse_id)

    db = fresh_db(DB_OUT)
    create_schema(db)
    db.execute("INSERT INTO edition VALUES (?, ?, ?)", (EDITION_ID, "Madani 604 pages, KFGQPC V1", PAGE_COUNT))
    for number, row in enumerate(meta["Sura"], start=1):
        info = surah_info[str(number)]
        if int(row[1]) != info["numAyahs"]:
            raise ValueError(f"surah {number} verse count disagrees")
        db.execute(
            "INSERT INTO surah VALUES (?, ?, ?, ?, ?, ?, ?)",
            (number, row[4], info["nameEn"], info["nameEnTrans"], info["numAyahs"], row[7], first_page[(number, 1)]),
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
                uthmani[str(surah)][str(ayah)],
            ),
        )
    db.executemany(
        "INSERT INTO word VALUES (?, ?, ?, ?, ?)",
        [(w.id, verse_ids[(w.surah, w.ayah)], w.position, w.glyph, int(w.is_verse_end)) for w in words],
    )
    db.executemany("INSERT INTO page_line VALUES (?, ?, ?, ?, ?, ?, ?, ?)", page_lines)
    finish_db(db)


def build_resources(assets: Path) -> None:
    RESOURCES_OUT.mkdir(parents=True, exist_ok=True)
    installed = []
    for resource in BUILT_IN_RESOURCES:
        surahs = json.loads((assets / resource["source"]).read_text(encoding="utf-8"))
        texts = [text for surah in surahs for text in surah]
        if len(texts) != VERSE_COUNT:
            raise ValueError(f"{resource['id']} has {len(texts)} entries")
        file_name = f"{resource['id']}.db"
        db = fresh_db(RESOURCES_OUT / file_name)
        db.execute(
            "CREATE TABLE info (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, language TEXT NOT NULL, "
            "author TEXT NOT NULL, type TEXT NOT NULL, version INTEGER NOT NULL)",
        )
        db.execute(
            "CREATE TABLE entry (from_verse INTEGER NOT NULL PRIMARY KEY, to_verse INTEGER NOT NULL, text TEXT NOT NULL)",
        )
        fields = ("id", "name", "language", "author", "type", "version")
        db.execute("INSERT INTO info VALUES (?, ?, ?, ?, ?, ?)", tuple(resource[f] for f in fields))
        db.executemany(
            "INSERT INTO entry VALUES (?, ?, ?)",
            [(verse, verse, text.strip()) for verse, text in enumerate(texts, start=1)],
        )
        finish_db(db)
        installed.append({f: resource[f] for f in ("id", "type", "language", "version")} | {"file": file_name})
    (RESOURCES_OUT / "installed.json").write_text(json.dumps({"resources": installed}, ensure_ascii=False, indent=2) + "\n")


def copy_fonts(fonts_repo: Path, basmala_repo: Path) -> None:
    shutil.rmtree(FONTS_OUT, ignore_errors=True)
    FONTS_OUT.mkdir(parents=True)
    pages = fonts_repo / "public/fonts/quran/hafs/v1/ttf"
    for page in range(1, PAGE_COUNT + 1):
        shutil.copyfile(pages / f"p{page}.ttf", FONTS_OUT / f"p{page:03}.ttf")
    shutil.copyfile(fonts_repo / "public/fonts/quran/surah-names/v1/sura_names.ttf", FONTS_OUT / "surah_names.ttf")
    shutil.copyfile(basmala_repo / "mushaf/QCF_BSML.TTF", FONTS_OUT / "basmala.ttf")


def main() -> int:
    parser = argparse.ArgumentParser(description="Build the read-only Quran database, resource files and fonts.")
    parser.add_argument("--cache", type=Path, default=Path.home() / ".cache/tawakkul-quran-sources")
    args = parser.parse_args()
    assets = fetch("layout_text_metadata", args.cache)
    fonts_repo = fetch("page_fonts", args.cache)
    basmala_repo = fetch("basmala_font", args.cache)
    build_quran_db(assets, fonts_repo)
    build_resources(assets)
    copy_fonts(fonts_repo, basmala_repo)
    return 0


if __name__ == "__main__":
    sys.exit(main())

#!/usr/bin/env python3
import argparse
import re
import unicodedata
import urllib.request
import zipfile
from collections import Counter, defaultdict
from pathlib import Path

REPO = Path(__file__).resolve().parents[2]
OUT = REPO / "core/data/src/main/assets/cities.tsv"
SEARCH_FOLDING = REPO / "core/model/src/main/resources/com/tawakkul/core/model/arabic-search-folding.txt"
GEONAMES = "https://download.geonames.org/export/dump/"
FILES = ["cities15000.zip", "cities5000.zip", "alternateNamesV2.zip", "admin1CodesASCII.txt"]

SMALL_TOWNS_TOO = set(
    "AE AF AL AZ BA BD BF BH BJ BN CI CM DJ DZ EG EH GA GM GN GW GY ID IQ IR JO KG KM KW KZ LB LY MA ML MR MV MY "
    "MZ NE NG OM PK PS QA SA SD SL SN SO SR SY TD TG TJ TM TN TR UG UZ XK YE".split()
)
NOT_A_CITY = {"PPLX", "PPLH", "PPLW", "PPLQ", "PPLCH"}
ARABIC_SPEAKING = set("AE BH DJ DZ EG EH IQ JO KM KW LB LY MA MR OM PS QA SA SD SO SY TD TN YE".split())
NOT_ONLY_THE_NAME = re.compile(r"[،,(/]|^(محافظة|بلدية|ولاية|منطقة|قضاء|مقاطعة|إمارة) ")
ZONES_OLD_PHONES_KNOW = {"Europe/Kyiv": "Europe/Kiev", "America/Nuuk": "America/Godthab"}
NO_COUNTRY_SHOWN = {"281184"}
FULL_ARABIC_NAMES = {"109223": "المدينة المنورة"}
SHADDA = "\u0651"
APOSTROPHES = set("'’‘ʼʿʾ`")


class ArabicFolding:
    def __init__(self, path: Path):
        self.removed, self.fold, self.letters = [], {}, []
        for line in path.read_text(encoding="utf-8").splitlines():
            parts = line.split()
            if not parts:
                continue
            if parts[0] == "remove":
                self.removed += [self.span(part) for part in parts[1:]]
            elif parts[0] == "letters":
                self.letters += [self.span(part) for part in parts[1:]]
            elif parts[0] == "fold":
                self.fold[int(parts[1], 16)] = chr(int(parts[2], 16)) if len(parts) > 2 else ""

    @staticmethod
    def span(value: str) -> range:
        bounds = [int(part, 16) for part in value.split("-")]
        return range(bounds[0], bounds[-1] + 1)

    def __call__(self, char: str) -> str | None:
        code = ord(char)
        if any(code in span for span in self.removed):
            return ""
        if code in self.fold:
            return self.fold[code]
        return char if any(code in span for span in self.letters) else None


def searchable(text: str, arabic: ArabicFolding) -> str:
    folded = []
    for char in text:
        if char in APOSTROPHES or unicodedata.category(char) == "Mn":
            continue
        if char.isdigit():
            folded.append(str(unicodedata.digit(char)))
            continue
        letters = arabic(char)
        if letters is None:
            plain = unicodedata.normalize("NFD", char)
            letters = "".join(part for part in plain if unicodedata.category(part) != "Mn").lower()
            if not letters or not letters.isalpha():
                letters = " "
        folded.append(letters)
    return " ".join("".join(folded).split())


def download(cache: Path) -> None:
    cache.mkdir(parents=True, exist_ok=True)
    for name in FILES:
        if not (cache / name).exists():
            urllib.request.urlretrieve(GEONAMES + name, cache / name)


def read_cities(cache: Path) -> dict[str, list[str]]:
    cities = {}
    for name in ("cities5000", "cities15000"):
        with zipfile.ZipFile(cache / f"{name}.zip") as archive:
            for line in archive.read(f"{name}.txt").decode("utf-8").splitlines():
                fields = line.split("\t")
                cities[fields[0]] = fields
    return {
        key: fields
        for key, fields in cities.items()
        if fields[7] not in NOT_A_CITY
        and (int(fields[14]) >= 15000 or fields[8] in SMALL_TOWNS_TOO or fields[7] in ("PPLC", "PPLA"))
    }


def read_names(cache: Path, cities: dict[str, list[str]]) -> dict[str, dict[str, list[tuple[bool, str]]]]:
    names = defaultdict(lambda: {"ar": [], "en": []})
    with zipfile.ZipFile(cache / "alternateNamesV2.zip") as archive:
        with archive.open("alternateNamesV2.txt") as lines:
            for line in lines:
                fields = line.rstrip(b"\n").split(b"\t")
                if fields[2] not in (b"ar", b"en") or fields[1].decode() not in cities:
                    continue
                preferred, colloquial, historic = fields[4] == b"1", fields[6] == b"1", fields[7] == b"1"
                if colloquial or historic:
                    continue
                name = re.sub(r"\s+", " ", unicodedata.normalize("NFC", fields[3].decode("utf-8"))).strip()
                name = "".join(char for char in name if unicodedata.category(char) != "Cf")
                names[fields[1].decode()][fields[2].decode()].append((preferred, name))
    return names


def marks(name: str) -> int:
    return sum(unicodedata.category(char) == "Mn" for char in name)


def best(names: list[tuple[bool, str]]) -> str:
    if not names:
        return ""
    return min(names, key=lambda entry: (bool(NOT_ONLY_THE_NAME.search(entry[1])), not entry[0], marks(entry[1]) > 1))[1]


def unvocalized(name: str) -> str:
    name = name.replace("\u0671", "\u0627")
    return "".join(char for char in name if char == SHADDA or unicodedata.category(char) != "Mn")


def shown_name(fields: list[str], names: list[tuple[bool, str]]) -> str:
    if fields[1].isascii():
        return fields[1]
    if fields[8] in ARABIC_SPEAKING:
        return fields[2].replace("`", "'")
    return best(names) or fields[1]


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--cache", type=Path, default=Path.home() / ".cache/tawakkul/geonames")
    cache = parser.parse_args().cache
    download(cache)
    arabic = ArabicFolding(SEARCH_FOLDING)
    cities = read_cities(cache)
    names = read_names(cache, cities)
    regions = dict(
        line.split("\t")[:2] for line in (cache / "admin1CodesASCII.txt").read_text(encoding="utf-8").splitlines()
    )
    shown = {key: shown_name(fields, names[key]["en"]) for key, fields in cities.items()}
    repeated = Counter((shown[key], fields[8]) for key, fields in cities.items())
    rows = []
    for key, fields in sorted(cities.items(), key=lambda city: (-int(city[1][14]), int(city[0]))):
        name, country = shown[key], fields[8]
        arabic_name = FULL_ARABIC_NAMES.get(key) or unvocalized(
            best([entry for entry in names[key]["ar"] if arabic(entry[1][0]) is not None])
        )
        spellings = [name, arabic_name, fields[1], fields[2]]
        spellings += [spelling for language in ("en", "ar") for _, spelling in names[key][language]]
        keys = list(dict.fromkeys(filter(None, (searchable(spelling, arabic) for spelling in spellings))))
        region = regions.get(f"{country}.{fields[10]}", "") if repeated[(name, country)] > 1 else ""
        rows.append(
            [
                name,
                arabic_name,
                "" if key in NO_COUNTRY_SHOWN else country,
                region,
                ZONES_OLD_PHONES_KNOW.get(fields[17], fields[17]),
                f"{float(fields[4]):.2f}",
                f"{float(fields[5]):.2f}",
                "|".join(keys),
            ]
        )
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text("".join("\t".join(row) + "\n" for row in rows), encoding="utf-8")
    print(f"{len(rows)} cities, {sum(bool(row[1]) for row in rows)} with an Arabic name, {OUT.stat().st_size} bytes")


if __name__ == "__main__":
    main()

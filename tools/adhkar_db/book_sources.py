import html
import json
import re
from dataclasses import dataclass, field
from pathlib import Path

ARABIC_HONORIFICS = {"×": "ﷺ", " t": " رضي الله عنه", "^": "رضي الله عنهما"}
FEMALE_COMPANION_NOTES = {"41", "211", "242"}
WRONG_HONORIFIC = ("صلى الله عليه وسلم -: ﴿و", "سبحانه وتعالى -: ﴿و")
MADDAH_LETTERS = ("ال%م%", "الٓمٓ")
ENGLISH_PAGES = range(9, 152)
FOOTER_TOP = 440
NOTE_SIZE = 8
NOTE_REFERENCE_SIZE = 5
NOTES_TOP = 150
INDENT = 50


@dataclass
class Chapter:
    title: str
    paragraphs: list[str] = field(default_factory=list)


@dataclass
class Book:
    chapters: dict[int, Chapter]
    notes: dict[str, str]


def note_references(text: str) -> list[str]:
    return re.findall(r"⟦([\d.]+)⟧", text)


def without_references(text: str) -> str:
    return re.sub(r"⟦[\d.]+⟧", "", text)


def arabic_text(markup: str) -> str:
    text = re.sub(r'\(\s*<span dir="ltr"><a id="ref_(\d+)".*?</a></span>\s*\)', r"⟦\1⟧", markup, flags=re.DOTALL)
    text = html.unescape(re.sub(r"<[^>]+>", "", text)).replace("ـ", "").replace("\u202c", "")
    return re.sub(r" ([.،\u064b-\u0652])", r"\1", re.sub(r"\s+", " ", text)).strip()


def arabic_note(number: str, text: str) -> str:
    for symbol, honorific in ARABIC_HONORIFICS.items():
        text = text.replace(symbol, honorific)
    text = text.replace(" '", " رضي الله عنها" if number in FEMALE_COMPANION_NOTES else " رحمه الله")
    text = re.sub(r"(رضي الله \w+|رحمه الله):", r"\1: ", text)
    return re.sub(r"\s+", " ", text)


def read_arabic(path: Path) -> Book:
    markup = json.loads(path.read_text())["full_description"]
    book = Book({}, {})
    chapter = None
    for tag, inner in re.findall(r"<(h2|p)\b[^>]*>(.*?)</\1>", markup[markup.find("</table>") :], re.DOTALL):
        note = re.match(r'\s*\(<span dir="ltr"><a id="note_(\d+)".*?</a></span>\)(.*)', inner, re.DOTALL)
        if note:
            book.notes[note[1]] = arabic_note(note[1], arabic_text(note[2]))
            continue
        text = arabic_text(inner).replace(*WRONG_HONORIFIC).replace(*MADDAH_LETTERS)
        heading = re.match(r"(\d+)\s*-?\s*(.*)", text) if tag == "h2" else None
        if heading:
            chapter = book.chapters[int(heading[1])] = Chapter(heading[2])
        elif chapter and text:
            chapter.paragraphs.append(text)
    return book


def joined(text: str, line: str) -> str:
    return text + ("" if text.endswith(("-", "—")) or not text else " ") + line.strip()


def pdf_lines(path: Path):
    import pymupdf

    document = pymupdf.open(path)
    for number in ENGLISH_PAGES:
        for block in document[number - 1].get_text("dict")["blocks"]:
            for line in block.get("lines", []):
                spans = [span for span in line["spans"] if span["text"].strip()]
                if spans and line["bbox"][1] <= FOOTER_TOP:
                    yield number, line, spans


def with_references(page: int, line: dict) -> str:
    def text(span: dict) -> str:
        value = span["text"]
        is_reference = round(span["size"], 1) == NOTE_REFERENCE_SIZE and value.strip()
        return f"⟦{page}.{value.strip()}⟧" if is_reference else value

    return "".join(text(span) for span in line["spans"])


def read_english(path: Path) -> Book:
    book = Book({}, {})
    paragraphs = [["heading", ""]]
    note = None
    for page, line, spans in pdf_lines(path):
        left, top = line["bbox"][:2]
        text = with_references(page, line)
        if any("KFGQPC" in span["font"] for span in spans):
            if paragraphs[-1][0] != "arabic":
                paragraphs.append(["arabic", ""])
            continue
        if max(round(span["size"], 1) for span in spans) <= NOTE_SIZE and top > NOTES_TOP:
            start = re.match(r"\s*⟦(\d+\.\d+)⟧(.*)", text, re.DOTALL)
            if start:
                note = start[1]
                book.notes[note] = start[2].strip()
            else:
                book.notes[note] = joined(book.notes[note], text)
            continue
        numbered = re.match(r"\s*\d+\.", text)
        kind = "heading" if "Bold" in spans[0]["font"] else "text"
        continues = kind == paragraphs[-1][0] and not (numbered if kind == "heading" else left > INDENT)
        if continues:
            paragraphs[-1][1] = joined(paragraphs[-1][1], text)
        else:
            paragraphs.append([kind, text.strip()])
    chapter = None
    for kind, text in paragraphs:
        heading = re.match(r"(\d+)\.\s*(.*)", text) if kind == "heading" else None
        if heading:
            chapter = book.chapters[int(heading[1])] = Chapter(heading[2])
        elif chapter and kind != "heading":
            chapter.paragraphs.append(text)
    return book

# The adhkar texts

`book.json` holds Hisn al-Muslim as the app shows it. `build_adhkar_db.py` compares it with the two official editions in `sources/` and builds `adhkar.db`.
Run it after any change: `pip install -r requirements.txt`, then `python3 build_adhkar_db.py`. CI runs it with `--check`.

## The sources

*Hisn al-Muslim* by Dr. Saʿid ibn Ali ibn Wahf al-Qahtani, وقف لله تعالى, published by IslamHouse.com:

- Arabic: [item 2522](https://islamhouse.com/ar/books/2522/), file of 5 February 2019.
- English: [item 2846907](https://islamhouse.com/en/books/2846907/), version 5.0 of 4 October 2026.

IslamHouse lets anyone republish them, in apps too, if the text stays unchanged and is credited with its version ([its policy](https://github.com/IslamHouse-API/multilingual-quran-hadith-islamic-content-database-api-hub)). `author-rights-notice-1436.png` is the author's own notice.

## What is tagged by hand

- **Ids** are the book's item number × 10, plus 1, 2, 3 where one item takes several pages, or 5 for the evening wording. The two texts the book doesn't number are 10026 and 10027. An id in `ids.txt` never changes or goes away.
- **`count`** is how often a dhikr is said, `enough` the smaller number the book also accepts, and `daily` one count for the whole day. `null` is a text to read, not to say.
- **`verses`** are verse keys, with `word_range` (first and last word) where the book quotes part of a verse. `published_en` is the book's English and transliteration of it, which search finds but the app never shows: it shows the person's own translation.
- **`virtue`** and **`explanation`** are split off a footnote only where it says so apart from the source.
- **`sets`** are the four daily sets, and the prayers a dhikr belongs to if not all.

## What differs from the files

- The Arabic file has stray symbols where the print has honorifics. `book_sources.py` puts them back. One is wrong in the file: chapter 26 has "صلى الله عليه وسلم" after Allah's name, where the Word file has "سبحانه وتعالى".
- The Arabic edition only sketches the evening wording in footnotes. The full wording is the English edition's, read from its pages by eye, because the PDF's Arabic can't be extracted.
- Quote marks are «» throughout, and those around a whole dhikr are gone.
- `left_out.json` lists what isn't in the app: "In the evening he says" and the closing prayer. The introduction and "The Merit of Dhikr" come before chapter 1 and are left out too.
- The two footnotes of item 199 are the other way round in the English edition. They stay as published.

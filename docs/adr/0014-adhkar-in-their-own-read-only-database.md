# The adhkar ship in their own read-only database, from the official Hisn al-Muslim

The adhkar text is the official IslamHouse edition of Hisn al-Muslim, in Arabic and English. A script turns it into a small read-only database that ships in the app, apart from the Quran database and from personal records (ADR 0002). Every dhikr has an id that never changes, and favorites and progress point to it. Verses are stored as verse keys only, so the Quran text has one source. The search index is built into the file with the folding rules of ADR 0009.

IslamHouse allows its texts in apps and public copies if they stay unchanged, are credited and name their version. So the source files sit in this repo beside the script, and CI compares every text with them. What the book writes in words, such as "three times", we tag as numbers by hand and never edit in the text.

## Considered Options

- Datasets made from hisnmuslim.com: ready to use, but no permission found, garbled transliteration and no hadith sources.
- Inside the Quran database: one file fewer, but a corrected dhikr would mean replacing the Quran's file.
- Downloaded after install: a smaller app, but adhkar would need internet the first time.

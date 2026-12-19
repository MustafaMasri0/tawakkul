# Quran content from QUL, with all 604 V1 page fonts bundled

The Madani mushaf is drawn from the KFGQPC V1 page fonts: each of the 604 pages has its own font whose glyphs are the words of that page, so the printed layout is reproduced exactly. The layout (lines and glyph codes per page), the fonts, the surah-name font, the Unicode Hafs text and the surah and juz metadata come from QUL (Tarteel's Quranic Universal Library, the source Quran.com uses). A script in `tools/` builds the read-only Quran database from the QUL exports, and its output is committed so anyone can rebuild and compare it. All 604 fonts ship inside the app, so the mushaf works offline from the first launch, at the cost of a larger download. The fonts are redistributed unmodified and not for sale, as the KFGQPC license requires, with credit in Settings › About.

Size impact, measured on the release APK in December 2026: the app grew from 2.2 MB to 59.5 MB. The 604 page fonts are 94.9 MB on disk and 54.4 MB compressed in the APK; the Quran database adds 1.5 MB, the built-in translation and tafsir 1.0 MB, the surah-name and basmala fonts 0.3 MB. The fonts cannot be slimmed by stripping their hinting and layout tables, because the licence requires them unmodified.

The QUL site was not reachable from the build environment, so `tools/quran_db/build_quran_db.py` takes the same files from pinned public copies kept by QUL's maintainers (`tools/quran_db/sources.json`): Tarteel's quran-assets for the V1 layout, Tanzil text and metadata, Quran.com's V1 page fonts and surah-name font, and KFGQPC's own QCF_BSML basmala font. The script checks every word's glyph against its page font, that every page has its 15 lines (8 on the opening pages) once surah names and basmalas are placed, and that page starts agree with Tanzil's page data. Centred lines are found by measuring each line in its page font rather than copied from a list, because the V1 layout centres different lines than V2.

## Considered Options

- Unicode Uthmani text in one font, laid out by the app: small and searchable, but line breaks would not match the printed page, which readers who memorise by page rely on.
- Downloading page fonts on demand: a smaller install, but the reader would need the network on first launch, against ADR 0004.
- V2 fonts: newer, but the V1 fonts match the familiar printed Madani mushaf the design was drawn with.

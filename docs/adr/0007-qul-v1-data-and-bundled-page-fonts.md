# Quran content from QUL, with all 604 V1 page fonts bundled

The Madani mushaf is drawn from the KFGQPC V1 page fonts: each of the 604 pages has its own font whose glyphs are the words of that page, so the printed layout is reproduced exactly. The layout (lines and glyph codes per page), the fonts, the surah-name font, the Unicode Hafs text and the surah and juz metadata come from QUL (Tarteel's Quranic Universal Library, the source Quran.com uses). A script in `tools/` builds the read-only Quran database from the QUL exports, and its output is committed so anyone can rebuild and compare it. All 604 fonts ship inside the app, so the mushaf works offline from the first launch, at the cost of a larger download. The fonts are redistributed unmodified and not for sale, as the KFGQPC license requires, with credit in Settings › About.

Size impact: to be measured and recorded here before the first reader slice merges.

## Considered Options

- Unicode Uthmani text in one font, laid out by the app: small and searchable, but line breaks would not match the printed page, which readers who memorise by page rely on.
- Downloading page fonts on demand: a smaller install, but the reader would need the network on first launch, against ADR 0004.
- V2 fonts: newer, but the V1 fonts match the familiar printed Madani mushaf the design was drawn with.

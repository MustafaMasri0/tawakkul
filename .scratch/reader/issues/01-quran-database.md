# Build the Quran database and bundle the V1 fonts

Status: ready-for-agent
Spec: ../spec.md

Write the `tools/` script that turns the QUL Madani V1 layout, Unicode Hafs text, surah and juz/hizb metadata into the tables in the spec's Quran database shape, as the read-only prebuilt Quran database, commit its output, and bundle the 604 V1 page fonts, the surah-name font and the basmala glyphs. Package Saheeh International and Muyassar as pre-installed resource files in the ADR 0008 format, with the installed-resources list. Add the Quran content repository in `core:quran` that serves a page (lines, glyphs, verse ranges) and a verse (Unicode text, page) by verse key and edition.

Done when: the DB test matches the QUL counts, the APK size impact is measured and written into ADR 0007, and KFGQPC is credited in Settings › About.

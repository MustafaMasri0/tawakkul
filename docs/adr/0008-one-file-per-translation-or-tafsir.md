# Each translation or tafsir is its own database file

Translations and tafsirs live outside the Quran database, which stays read-only (ADR 0002). Each one is a small SQLite file with the same two tables: `info` (id, name, language, author, type, version) and `entry` (from_verse, to_verse, text), where a translation has one entry per verse and a tafsir entry may explain a group of verses. A short installed-resources list records which files are present and their versions. Installing is adding a file, updating is replacing it, removing is deleting it, and neither the Quran database nor user data is touched. The built-in translations ship as pre-installed files in the same format, so there is one code path. Downloaded files are left out of Auto Backup because they can be downloaded again.

**Open before release:** we have found no license that lets the app bundle Saheeh International. Either get the publisher's permission or replace the file with a translation whose terms allow it, such as one from QuranEnc. The format makes that a file swap.

## Considered Options

- Insert downloads into the Quran database: breaks its read-only, replace-on-update model and mixes shipped and downloaded content.
- One shared downloads database with all resources in one table: one file to manage, but removal and updates need row-level deletes and vacuuming, and a bad download can damage the others.

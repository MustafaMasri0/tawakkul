# Tawakkul verification map

What a user can do in the app, and how to prove each part works. Read this first, then the file for the feature.
`verify` stands for `python .claude/skills/verify-tawakkul/scripts/verify.py`, run from the repo root.

## Baseline

- `verify launch` gave seven `ok` lines. It starts in English, light, portrait, on page 1, with no saved data.
- Each file starts from a fresh launch unless its preconditions say otherwise. To reset without relaunching: `verify adb shell pm clear com.tawakkul.tawakkul`, then `verify restart`.
- Coordinates are for the phone. On the tablet use labels, or read bounds from `verify see`.

## Reporting

- Cover every entry point the file lists. Name any you skipped, with the command you tried and what blocked it.
- A journey that cannot finish is a failure. Write the reason under that file's Gotchas; do not weaken the journey.

## Entry contract

One H1, one paragraph, then four H2s in this order: `Sub-features`, `How to get to it (user POV)`, `Driving it with verify`, `Gotchas`. User paths and visible results only, no implementation details.

## Features

- [Read the mushaf](read-mushaf.md): turning pages, hiding the bars, reopening where you stopped.
- [Verse actions and bookmarks](verse-actions.md): the verse sheet, bookmark, copy, share, select more.
- [Contents](contents.md): jumping by surah, juz, page or bookmark, and going back.
- [Search](search.md): go-to, Arabic and translation search, recents.
- [Reading views](reading-views.md): Flowing, Verse by verse, text size, page colour.
- [Hub and settings](hub-settings.md): the Tawakkul page, volume keys, keep screen on.

Prayer times, Adhkar, Qibla, Names of Allah, Hijri calendar and onboarding are placeholders, so they have no file yet.

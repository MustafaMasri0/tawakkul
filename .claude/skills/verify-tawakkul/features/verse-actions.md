# Verse actions and bookmarks

Holding a verse opens a sheet to bookmark, copy or share it, or to select more verses. The toolbar bookmarks the whole page.

## Sub-features

- `verse-sheet` opens the actions for one verse.
- `verse-bookmark` saves and removes a verse.
- `page-bookmark` saves and removes a page.
- `verse-copy` copies the verse and its reference; Verse by verse adds the translation.
- `verse-share` opens the Android share sheet.
- `verse-select` adds more verses before copying or sharing.

## How to get to it (user POV)

- Hold a verse, or tap its number marker, in any reading view.
- Tap the bookmark in the reader's toolbar.
- In Verse by verse, tap the bookmark or More beside a verse.

## Driving it with verify

Preconditions: baseline, then `verify swipe 200 1200 900 1200` to page 2.

- **Page bookmark.** Run `verify tap "Bookmark this page"`. `verify see` marks it `selected`, and `verify db user.db "select surah, ayah, kind from bookmark"` shows `2, 1, Page`.
- **Open the sheet.** Run `verify hold "verse 3"`, then `verify wait "Al-Baqarah 3"`.
- **Verse bookmark.** Run `verify tap "Bookmark"`, then `verify wait "Bookmarked"`. The database adds `2, 3, Verse`.
- **Remove it.** Run `verify tap "Bookmarked"`, then query again. Only the page row is left.
- **Copy.** Run `verify tap "Copy"`; the sheet closes. To see what was copied, run `verify tap "Search"`, `verify tap "Search the Quran"`, `verify key KEYCODE_PASTE` and `verify wait "[Al-Baqarah 2:3]"`. Go back with `verify tap "Back"`.
- **Select more.** Run `verify hold "verse 3"`, `verify tap "Select more"` and `verify tap "verse 4"`, then `verify wait "2 verses selected"`. Leave with `verify tap "Stop selecting"`.
- **Share.** Run `verify hold "verse 3"`, `verify tap "Share"` and `verify proof verse-share`. Close with `verify key KEYCODE_BACK`.
- **Verse by verse.** Switch as in [reading views](reading-views.md), run `verify tap "More for Al-Baqarah 1"` and `verify tap "Copy"`, then paste as above. The text now ends with the translation.
- **Persistence.** Run `verify restart`. `Bookmark this page` is still `selected`, and Contents, Saved lists `Page 2`.

## Gotchas

- `hold` presses the middle of the verse's box. A verse that starts or ends mid-line shares that box with its neighbours, so always check the sheet's title before acting.
- `"verse 1"` also matches `verse 10`. Use `--nth`, or a page without the longer number.
- Copy closes the sheet, bookmarking does not.

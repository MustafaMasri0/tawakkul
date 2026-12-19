# Quran reader

The reader is the app: the Madani 604-page mushaf in its KFGQPC V1 page fonts, turned like a printed mushaf, reopening where you left off, with Flowing and Verse by verse views, bookmarks and verse actions.
Built in four slices (Mushaf view, verse actions and bookmarks, other views, tablet); audio, the player and word-by-word highlighting get their own grill and spec later.

Status: ready-for-agent

Design reference: hi-fi board https://claude.ai/artifact/QNeLzoGNk1nr1XxDaABKmM (reader boards, bar-en/bar-ar, contents, verse sheet, reader-flow, reader-verse, tablet, page states). Decisions come from the reader grill with Mustafa on 2026-12-19.

## Problem Statement

A Muslim who opens Tawakkul wants to read the Quran exactly as it looks in the printed Madani mushaf they know, page for page and line for line, without waiting for downloads, without the app getting in the way, and with the confidence that it reopens on the page they were reading. Generic reader apps either reflow the text so the page they memorised no longer looks right, or wrap the mushaf in tab bars and menus that eat the page.

## Solution

The reader opens straight onto the **page** the person was last reading. Every page is drawn from the KFGQPC V1 page fonts with the exact 15-line Madani layout, including the King Fahd surah headers, surah names and basmala. Pages turn sideways in mushaf direction. A tap hides everything except the page. A slim top bar names the surah (tap it for Contents), shows juz and page, the Aa reading sheet and search, and a flat line with how many pages are left in the surah. A floating toolbar holds Bookmark and the Tawakkul button, and later Play and the **live pill**. Long-pressing a verse, or tapping its verse-number marker, opens the verse actions sheet. Two more reading views, Flowing (reflowing V1 text with free size) and Verse by verse (each verse with its translation), share one set of reading settings. Tablets show a two-page spread with a dynamic side panel. Everything works offline from the first launch.

## User Stories

### Slice 1: Mushaf view on phone

1. As a reader, I want the app to open on the page I was last reading, so that I can continue without searching.
2. As a reader, I want every page to look exactly like the printed Madani mushaf (same lines, same words per line), so that the page I memorised looks familiar.
3. As a reader, I want surah headers, surah names and the basmala drawn in the King Fahd fonts, so that they match the printed mushaf.
4. As a reader, I want to turn pages by dragging from left to right to go forward, like a printed mushaf, even when the app is in English, so that turning feels natural.
5. As a reader, I want page turns to be smooth on a cheap phone, so that reading never stutters.
6. As a reader, I want to tap the page to hide the top bar, the toolbar and the system bars, so that I can read with nothing else on screen.
7. As a reader, I want the page not to move when the bars hide or show, so that I don't lose my line.
8. As a reader, I want the page to sit below the top bar so the bar never covers text, so that nothing is hidden.
9. As a reader, I want book page-edge strokes on the outer side of the page, so that I know whether I'm on a right or left page.
10. As a reader, I want juz and hizb-quarter markers in the outer margin where they begin, so that I can track my portion like in a printed mushaf.
11. As a reader, I want to see the surah name with the juz and page beside it in the top bar, so that I always know where I am.
12. As a reader, I want a line under the surah name that says how many pages are left in the surah, filling as I read, so that I can see my progress.
13. As a reader, I want "Last page of the surah" on a surah's final page, so that the progress text stays meaningful.
14. As a reader, I want to tap the surah name to open Contents, so that I can jump elsewhere.
15. As a reader, I want a search button in the top bar, so that I can find a verse quickly.
16. As a reader, I want the page colour to follow my phone's dark mode by default, so that night reading is comfortable without setup.
17. As a reader, I want to choose Light, Sepia or Night page colour, so that I can read the way I prefer.
18. As a reader in landscape on a phone, I want to scroll pages vertically in one continuous column, so that I can read a full-width page.
19. As a reader, I want the screen to stay awake while the reader is open, so that it doesn't dim mid-page.
20. As a reader, I want to turn the stay-awake behaviour off in Settings, so that I can save battery.
21. As a reader, I want the reader to rotate with my phone's auto-rotate setting, so that it behaves like every other app.
22. As a reader, I want a floating toolbar with only the actions that work today, so that nothing on screen is a placeholder.
23. As a reader, I want the Tawakkul button at the end of the toolbar to open the **hub**, so that I can reach prayer times, adhkar and settings.
24. As a reader, I want the app to reach my page within two seconds of a cold start on a low-end phone, so that opening the Quran feels instant.
25. As a reader with no internet, I want the full mushaf to work from the very first launch, so that I never wait for a download to read.
26. As an Arabic UI user, I want the bar and toolbar mirrored and Arabic-script digits, so that the app reads naturally.
27. As a TalkBack user, I want the page read verse by verse, the Arabic text followed by its verse number, so that I can follow along.
28. As a user with a large system font, I want the bar, toolbar and sheets to grow while the mushaf page keeps its printed proportions, so that the page stays intact.
29. As a reader, I want an optional setting to turn pages with the volume buttons, off by default, so that I can turn pages one-handed if I like.
30. As a reader arriving from search, a Name's verse or adhkar, I want the reader to open on that verse and highlight it briefly, so that I find it immediately.
31. As a reader who jumped in from elsewhere, I want a "Back to page N" chip, so that I can return to where I was reading.
32. As a reader who jumped in from elsewhere, I want my saved place to stay where it was until I actually read on, so that a quick lookup doesn't lose my position.

### Slice 2: verse actions and bookmarks

33. As a reader, I want to long-press a verse to highlight it and open the verse actions sheet, so that I can act on that verse.
34. As a reader, I want tapping a verse-number marker to open the same sheet, so that there's a quick way in.
35. As a reader, I want to bookmark a verse from the sheet, so that I can come back to it.
36. As a reader, I want to copy a verse as ﴿Arabic text﴾ [Surah s:a], so that I can paste it correctly referenced.
37. As a reader, I want to share a verse as text in the same format, so that I can send it to others.
38. As a reader, I want several selected verses to copy and share as one block, so that I can quote a passage.
39. As a reader in Verse by verse, I want the translation included when I copy or share, so that the recipient understands it.
40. As a reader, I want the toolbar Bookmark to save the current page, filled while the page is saved, so that I can mark my place with one tap.
41. As a reader, I want to tap the filled Bookmark again to remove it, so that I can undo it.
42. As a reader, I want all my bookmarks, page and verse, in Contents › Saved, newest first, so that I can get back to any of them.
43. As a reader, I want to keep as many bookmarks as I like, so that I'm never forced to delete one.
44. As a reader with no bookmarks, I want Saved to explain plainly how to add one, so that the empty list isn't confusing.
45. As a reader, I want verse actions that aren't built yet (Play from here, Tafsir, Translation, Notes) to be absent rather than disabled, so that everything I see works.
46. As a TalkBack user, I want Bookmark, Copy and Share as actions on each verse, so that I don't need a long-press gesture.
47. As a reader who changes phones, I want bookmarks and my reading position restored by Android backup, so that I don't lose them.

### Slice 3: Flowing and Verse by verse

48. As a reader, I want an Aa button in the top bar that opens a reading sheet, so that reading settings are one tap away.
49. As a reader, I want to switch between Mushaf, Flowing and Verse by verse in that sheet, so that I can read the way that suits me.
50. As a reader, I want switching view to keep me on the same verse, so that I never lose my place.
51. As a reader in Flowing, I want the V1 text to reflow at any size from 24 to 48, with pinch to zoom, so that I can read large text.
52. As a reader in Flowing, I want line spacing control and optional "Page N" rules, so that I can tune the layout and still know my page.
53. As a reader, I want the size controls disabled in Mushaf view, so that it's clear the mushaf page is fixed.
54. As a reader in Verse by verse, I want each verse as a block with its reference, bookmark and more button, the V1 text and the translation, so that I can study verse by verse.
55. As an English UI reader, I want Saheeh International as the built-in translation, so that Verse by verse works offline.
56. As an Arabic UI reader, I want Tafsir Al-Muyassar built in, so that Verse by verse works offline in Arabic.
57. As a reader, I want Flowing and Verse by verse to scroll vertically, so that long text reads naturally.
58. As a reader, I want the "pages left" line to count mushaf pages in every view, so that the number means the same everywhere.
59. As a reader, I want one shared set of reading settings for all views that survives restarts, so that I set things once.

### Slice 4: tablet and foldables

60. As a tablet reader in landscape, I want a full-height two-page spread, so that it looks like an open mushaf.
61. As a tablet reader, I want the phone's top bar and floating toolbar over the spread, hiding on tap, so that the pages stay full height.
62. As a tablet reader, I want a 360dp side panel that shows one feature at a time, opened by context, so that the mushaf shares the screen with at most one thing.
63. As a tablet reader on a narrower landscape screen, I want a single page beside the panel, so that the text stays large enough.
64. As a tablet reader in portrait, I want one large page with features in a bottom sheet, so that the page uses the whole screen.
65. As a foldable owner, I want the unfolded screen to behave like a tablet of the same size, so that the extra space is used.
66. As a tablet reader, I want verse actions to open in the side panel, so that the sheet doesn't cover the spread.

## Implementation Decisions

- Modules: `feature:reader` (screen, view models, Aa sheet, verse sheet), `core:quran` (Quran content repository, V1 page model, font loading, page rendering composables), `core:database` (prebuilt read-only Quran DB plus the user DB), `core:datastore` (reading settings), `core:model` (verse key, mushaf edition, page and line types), `feature:contents-search` (Saved tab in slice 2). `app` wires the adaptive scenes for slice 4. No feature depends on another feature; cross-feature jumps go through route keys in `core:navigation`.
- Quran content source: QUL (qul.tarteel.ai): the Madani 604-page V1 layout (lines with type ayah / surah name / basmala and the word glyph codes on each line), the 604 V1 page fonts, the surah-name font and the basmala glyphs, the Unicode Uthmani Hafs text per verse, surah and juz/hizb metadata. KFGQPC is credited in Settings › About; fonts ship unmodified (see ADR 0007).
- Quran database shape (agreed with Mustafa; read-only, opened by Room from assets):

  ```
  edition    id, name, page_count
  surah      number, name_ar, name_en, meaning, verse_count, revelation, first_page
  verse      id 1–6236, surah, ayah, page, juz, hizb_quarter, text_uthmani
  word       id, verse_id, position, glyph, is_verse_end
  page_line  edition, page, line 1–15, type (verse | surah_name | basmala), centered, first_word, last_word, surah
  ```

  `glyph` is the word's V1 code, shown only in its page font; the verse-number marker is its own word so it can be tapped. `page_line` mirrors QUL's layout rows. A page is drawn by loading its 15 lines with their words (each word knows its verse key), loading that page's font, and drawing each line as one glyph run fitted to the page width or centred; surah-name lines use the KFGQPC surah-name font and basmala lines its basmala glyph. Word positions on screen drive long-press hit testing and verse tinting.
- Translations and tafsirs are never stored in the Quran database (ADR 0008). Each is its own small read-only SQLite file with one shape, `info(id, name, language, author, type translation|tafsir, version)` and `entry(from_verse, to_verse, text)`; translations have one entry per verse, tafsir entries may span verses. An installed-resources list records what is present and its version. The built-in Saheeh International and Muyassar ship as pre-installed files in the same format. Downloaded files are not in Auto Backup.
- A script in `tools/` turns the QUL exports into the read-only Quran database. Its output is committed and its build is reproducible; a test checks it against the source counts (6,236 verses, 604 pages, 15 lines per page except the opening pages).
- All 604 page fonts are bundled. Measure the size impact before slice 1 merges and record it in ADR 0007.
- Every stored and saved location is a verse key plus mushaf edition id, never a page (ADR 0002). Only the Madani V1 edition ships; other editions later arrive as downloads without touching user data.
- Visible verses always render in their page's V1 font; the Unicode text is used only for copy, share, search and TalkBack.
- Page rendering: each page is drawn line by line in that page's font, fitted to the page width; the phone page sits below the top bar and never moves when bars toggle. Neighbouring pages and their fonts are prepared ahead so page turns don't stutter. The pager is always mushaf direction (right to left) regardless of UI language. Landscape phone switches to a vertical continuous column.
- Reading position: the first verse of the settled page (Mushaf) or the top visible verse (other views), written to the user DB when the page settles. A jump from a route carrying a verse key highlights the verse, shows a "Back to page N" chip, and does not move the saved position until the reader turns a page.
- Progress text counts mushaf pages to the end of the current surah in every view.
- Bookmarks: one table in the user DB; a bookmark is a verse key with a kind (page or verse) and a created time. The toolbar Bookmark toggles a page bookmark keyed to the page's first verse. Unlimited, no folders. Saved lists them newest first.
- Verse actions in slice 2: Bookmark, Copy, Share as text. Format: ﴿text﴾ [Surah name s:a], translation appended in Verse by verse, multiple verses joined into one block. Other actions are added by their features.
- The live pill frame is built in slice 1: the split button beside the Tawakkul button, driven by a single live-state input that later features (prayer times, audio, adhkar) supply. With no live state only the Tawakkul button shows.
- Toolbar shows only working actions: Bookmark and the Tawakkul button until audio and prayer times exist; Play and the live pill states arrive with those features.
- Reading settings (view, page colour Automatic/Light/Sepia/Night, text size 24–48, line spacing, page numbers, keep screen on, volume keys turn pages) are one global set in DataStore. Sepia uses its own warm highlight colours from the generated theme.
- Built-in translations for Verse by verse: Saheeh International (English) and Tafsir Al-Muyassar (Arabic), as pre-installed resource files. The Saheeh International license must be confirmed before release.
- Tablet and foldables pick layouts by window size class, not device type; tabletop posture gets nothing special. The side panel is a Navigation 3 scene showing one feature at a time.
- Accessibility: each verse is one semantics node with its Unicode text and verse number, and Bookmark/Copy/Share as custom actions. The mushaf page ignores font scale; chrome follows it.

- Technical outline (shared with Mustafa): Room for both databases; Proto DataStore for reading settings; `QuranRepository`, `PageFontCache` (about five pages warm) and `ResourceRepository` in `core:quran`; one `ReaderUiState` from `ReaderViewModel` combining repository and settings flows. Pages use a right-to-left `HorizontalPager` (a `LazyColumn` in landscape phone); each line is measured once with `TextMeasurer` in its page font and drawn on a `Canvas`, which also yields word rectangles for hit testing and tints. Task 2 starts with a spike proving smooth page turns on a low-end emulator profile. No new libraries.

## Testing Decisions

- Test external behaviour only: what the reader shows and saves, not how it computes it.
- Quran database test: the generated DB matches the QUL source (verse, page and line counts, every verse key present once, every word on the right line).
- Screenshot tests: pages 1, 2, a mid-surah page and 604 in light, sepia and night, in Arabic and English UI; Flowing and Verse by verse at min and max size; tablet spread.
- View model tests with fakes from `core:testing`: reopening on the saved position, jump-in not moving the saved position until a page turn, bookmark toggle, view switch keeping the verse, progress text including the last page.
- User DB migration tests as required by ADR 0002.
- Page-turn macrobenchmark and the existing cold-start benchmark (2s budget) in CI.

## Out of Scope

- Audio, the player, the live pill's audio state, Play from here and word-by-word highlighting (own grill and spec).
- Next-prayer and adhkar states of the live pill (come with those features).
- Tafsir, extra translations, notes, highlights, reading plans and khatmah tracking.
- Other mushaf editions (IndoPak, Warsh, V2).
- Search results and Contents beyond the Saved tab (feature:contents-search has its own spec).
- Share as image.
- Tabletop posture on foldables.

## Further Notes

- Glossary terms added with this spec: page font, reading view, reading position, bookmark.
- Each implementation issue ends by running the no-comments skill and uses the material-3 skill for all Material work.

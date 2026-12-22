# Contents and Search

Contents is how you move around the mushaf: a full page (side panel on tablets) with Surahs, Juz, Page and Saved tabs. Search finds a verse by its words, or jumps straight to a surah, page, juz or verse from whatever you type.
Built in three slices (Contents, Search and go to, translation search and recents); tablet placement comes with the reader's tablet slice.

Status: ready-for-agent

Design reference: hi-fi board https://claude.ai/artifact/QNeLzoGNk1nr1XxDaABKmM (contents, contents-ar, search, state-search-ar, state-saved-en). Decisions come from the Contents and Search grill with Mustafa on 2026-12-19. The Saved tab is specified in the reader spec (slice 2) and is not repeated here.

## Problem Statement

A reader who wants to go somewhere else in the Quran has to know how to get there: by surah, by juz or hizb as they memorise or recite, by the page number they remember from their printed mushaf, or only by a few words they recall. Most apps make them pick the right tool first, expect exact Uthmani spelling, and lose their place when they only wanted to look something up.

## Solution

Tapping the surah name in the reader opens **Contents**, scrolled to the surah being read, marked "Reading now" with its pages left. Chips switch between Surahs, Juz (each juz expands into its quarter-hizb markers), Page (pick a page with −/+ or a slider and see what's on it) and Saved. A search bar at the top, and the search button in the reader, open one **Search** page. Typing a reference such as `2:255`, `page 42`, `juz 3` or a surah name offers go-to rows; typing words searches the Arabic text in the spelling people actually use, ignoring diacritics and letter variants, and shows each verse in its own page font with the matches tinted. Every **jump** lands in the reader with a "Back to page N" chip and leaves the **reading position** alone until the reader turns a page. A later slice adds translation search, recent searches and **recent places**. Everything works offline.

## User Stories

### Slice 1: Contents

1. As a reader, I want to tap the surah name in the reader to open Contents, so that I can go elsewhere in one tap.
2. As a reader on a phone, I want Contents as a full page that back closes, so that it has room and leaves the reader as it was.
3. As a reader, I want Contents to open on the Surahs tab scrolled to the surah I'm reading, so that I see where I am.
4. As a reader, I want the current surah marked "Reading now" with the pages left and the reader's progress line, so that Contents agrees with the reader.
5. As an English UI reader, I want each surah row to show its number in the cookie shape, its English name and meaning, verse count, Meccan or Medinan, and start page, so that I can pick the right surah.
6. As an Arabic UI reader, I want surah names drawn with the King Fahd surah-name glyphs and Arabic-script digits, so that the list looks like the mushaf.
7. As a reader, I want to tap a surah to open the reader at its start, so that I can begin reading it.
8. As a reader, I want a Juz tab listing all 30 juz with where each starts and its page, so that I can navigate by juz.
9. As a reader, I want to expand a juz to see its eight quarter-hizb markers, so that I can go to a hizb or quarter without a separate tab.
10. As a reader, I want tapping a juz row to open its start and tapping a quarter to open its first verse, so that each tap goes where it says.
11. As a reader, I want a Page tab that starts on my current page, with −/+ and a slider from 1 to 604, so that I can pick the page I remember from my printed mushaf.
12. As a reader, I want the Page tab to show what's on the chosen page (surah, verses, juz) before I go, so that I know I picked the right one.
13. As a reader, I want a Go button on the Page tab, so that I only move when I've decided.
14. As a reader who jumped away from my reading position, I want a Continue card at the top of Contents, so that I can get back to where I was reading.
15. As a reader at my reading position, I want no Continue card, so that Contents doesn't repeat where I already am.
16. As a reader, I want every jump from Contents to show a "Back to page N" chip in the reader, so that a look elsewhere is easy to undo.
17. As a reader, I want my reading position to stay put after a jump until I turn a page, so that browsing doesn't lose my place.
18. As a reader, I want a jump to a quarter-hizb verse to highlight that verse briefly, while a surah or page jump just lands there, so that the highlight only appears when it helps.
19. As a TalkBack user, I want surah rows read as name, meaning and verse count, juz rows to offer expand and collapse actions, and the Page tab controls to be fully usable, so that Contents works without sight.
20. As a user with a large system font, I want the lists to grow with it, so that I can read them.

### Slice 2: Search and go to

21. As a reader, I want the reader's search button and the Contents search bar to open the same Search page, so that there's one place to find things.
22. As a reader, I want Search to open with the box focused and the keyboard up, so that I can type at once.
23. As a reader, I want to type `2:255`, `2 255` or `٢:٢٥٥` and get a row that goes to that verse, so that I can jump to a reference.
24. As a reader, I want to type a surah name in English with loose spelling (baqara, al-baqarah) or in Arabic without diacritics, so that I find the surah however I write it.
25. As a reader, I want to type `page 42` or `صفحة ٤٢`, and `juz 3` or `جزء ٣`, so that I can jump by page or juz from search.
26. As a reader, I want a bare number to offer Surah N, Page N and, up to 30, Juz N, so that I choose what I meant.
27. As a reader who types a verse that doesn't exist, I want to be told how many verses the surah has with useful suggestions, so that I can correct myself.
28. As a reader, I want go-to rows above the text results, so that a reference is one tap away.
29. As a reader, I want to search the Arabic text in modern spelling (الصلاة, الرحمن) and still find verses written in Uthmani spelling, so that I don't need to know the mushaf's orthography.
30. As a reader, I want search to ignore diacritics, hamza forms, alif maqsura versus ya, ta marbuta versus ha, and tatweel, so that small spelling differences don't hide results.
31. As a reader, I want each word I type to match words that start with it, so that رحم finds الرحمن and رحيم.
32. As a reader, I want a verse to match only if it contains all my words, in any order, so that adding words narrows the results.
33. As a reader, I want results to update as I type from two letters, so that I see matches without pressing anything.
34. As a reader, I want each result to show its reference and page and the verse in its own page font with the matched words tinted, so that I recognise it the way it looks in the mushaf.
35. As a reader, I want results in mushaf order with a count ("46 verses"), so that I know how many there are.
36. As a reader, I want tapping a result to open the reader on that verse, highlighted, with a "Back to page N" chip, so that I find it immediately and can return.
37. As a reader, I want the keyboard's search key to open the first result, so that a quick lookup is type and go.
38. As a reader with a hardware keyboard, I want Ctrl+F to open Search from the reader, so that it works like other apps.
39. As a reader, I want to type Arabic in the English UI and English in the Arabic UI without switching anything, so that search follows what I type.
40. As a reader whose search finds nothing, I want a plain "No verses match" with a hint to check the spelling, so that I'm never left on a blank page.
41. As a reader with no internet, I want search to work fully from the first launch, so that it's always available.
42. As a reader on a low-end phone, I want results within about a tenth of a second, so that typing never feels slow.
43. As a TalkBack user, I want a result read as "Al-Baqarah 255, page 42" followed by the verse text, so that I can choose by ear.

### Slice 3: translation search and recents

44. As a reader, I want All, Arabic and Translation chips on Search, so that I can narrow where to look.
45. As a reader, I want to search the translation my Verse by verse view uses, built-in or downloaded, so that I can find a verse by its meaning.
46. As a reader, I want translation search to ignore case and accents, so that "Ibrahim" finds "Ibrāhīm".
47. As a reader, I want a translation result to show the Arabic verse with the matching translation line under it and the match tinted, so that I see why it matched.
48. As a reader whose Arabic search finds nothing that the translation would, I want an offer to search the translation, so that one tap fixes it.
49. As a reader, I want my last 10 searches where I opened a result to show when the search box is empty, so that I can repeat a lookup.
50. As a reader, I want to remove one recent search or clear them all, so that I control what's kept.
51. As a reader, I want recent searches to stay on this phone only, so that they aren't copied anywhere.
52. As a reader, I want the last 5 places I was reading before I jumped elsewhere at the top of Contents and in an empty Search, so that I can return to any of them.
53. As a reader who changes phones, I want recent places restored by Android backup with my bookmarks, so that I don't lose them.

### Tablet

54. As a tablet reader, I want Contents to open in the side panel, so that the page stays visible beside it.
55. As a tablet reader, I want Search in the side panel, with each result I tap moving the page beside it while the panel stays open, so that I can go through results one by one.

## Implementation Decisions

- Everything lives in `feature:contents-search`, which already owns the Saved tab from the reader's slice 2. It reads surah, juz, page and verse data through `core:quran` and opens the reader only through route keys in `core:navigation`; it never depends on `feature:reader`.
- Routes: Contents and Search are their own keys. Every jump into the reader is one route carrying a verse key and whether that verse should be highlighted. Surah and page jumps don't highlight; verse, quarter-hizb, Saved and search jumps do. All of them get the reader's existing jump-in behaviour (Back chip, reading position unchanged until a page turn).
- Contents opens on the Surahs tab scrolled to the current surah. The Continue card shows only while the reader is away from the saved reading position; in slice 3 it becomes the recent places list.
- Juz rows expand inline to their eight quarter-hizb markers, using the juz and hizb-quarter metadata already in the Quran database. There is no Hizb tab.
- The Page tab starts on the current page and shows the chosen page's surah(s), verse range and juz before Go.
- Go to understands, in both languages and both digit styles: `s:a`, `s a`, surah names (English names matched loosely across common transliterations, Arabic names matched without diacritics or the article), `page N` / `صفحة N`, `juz N` / `جزء N`, and a bare number (Surah N, Page N, and Juz N up to 30). A verse past the end of a surah gives the board's "has 286 verses" state with suggestions (last verse of the surah, the page with that number, the verse counted from the start of the mushaf).
- Arabic search runs on a simple (imla'i) spelling of each verse taken from QUL, stored in the Quran database for search only and never shown (ADR 0009). Both the stored text and the query are normalised the same way: diacritics and Quranic marks removed, hamza forms (أ إ آ ؤ ئ ء) folded, alif maqsura folded with ya, ta marbuta with ha, tatweel removed.
- Matching: every query word is a prefix, and a verse matches when it contains all query words in any order. No root or stem search.
- The search index is built by the Quran database script and ships inside the read-only database, so the first search needs no setup. Measure the size it adds and record it in ADR 0009.
- Results come in mushaf order with a total count. Each result shows the verse in its page's V1 font (glyphs from the word table) with matched words tinted, which needs each normalised word to map back to its word id.
- Search updates as you type from two characters, with only the latest query's results kept.
- Translation search (slice 3) searches the translation used by Verse by verse. Each translation file carries its own search index next to its entries, folded for case and accents; built-in files are built with it, downloads arrive with it. This adds a table to the ADR 0008 file shape and does not change the one-file-per-resource rule.
- Recent searches: the last 10 queries where a result was opened, in a separate device database that Android backup leaves out (ADR 0002), removable one by one or all at once.
- Recent places: the last 5 reading positions the reader had when a jump took them elsewhere, in the user database and included in Android backup like bookmarks. Stored as verse keys plus edition (ADR 0002).
- No in-app voice input; the keyboard's own dictation covers it. Reciting a verse to find it is a separate later feature.
- Tablet: Contents and Search are side-panel features in the reader's tablet scene. A result tapped in the panel moves the page and keeps the panel open.
- Accessibility: results are one semantics node each with reference, page and the verse's Unicode text; juz rows expose expand and collapse; lists follow font scale while verses keep their fixed V1 rendering.
- Strings for every row, state and chip exist in English and Arabic; the Arabic UI shows Arabic-script digits.

## Testing Decisions

- Test external behaviour only: what Contents and Search show and where they send the reader.
- Go-to table tests covering every accepted form in English and Arabic, Western and Arabic-script digits, bare numbers, out-of-range verses, pages and juz.
- Normalisation tests for each folding rule, run on both stored text and queries.
- Reference queries against the real Quran database with known verse counts (for example الصلاة, رحم, and a two-word query), so changes to normalisation or the index show up.
- View model tests with fakes from `core:testing`: Contents scrolled to the current surah, Continue card only after a jump, Page tab range and preview, search debouncing keeping only the latest query, recents limits and clearing.
- Screenshot tests of Contents (each tab, juz expanded) and Search (go-to rows, results, out-of-range state, no results) in English and Arabic, light and dark.
- User DB migration tests for the recents tables, as required by ADR 0002.
- A search speed benchmark on the low-end benchmark device in CI.

## Out of Scope

- The Saved tab (reader spec, slice 2).
- Voice input and recite-to-find.
- Root, stem or meaning-based Arabic search.
- Searching tafsirs, notes or the Names of Allah.
- Reading history beyond the last 5 recent places, and reading plans.
- Search inside other mushaf editions.

## Further Notes

- Glossary terms added with this spec: jump, recent place.
- New ADR: 0009, search runs on a simple Arabic spelling indexed inside the Quran database.
- Each implementation issue ends by running the no-comments skill and uses the material-3 skill for all Material work.

# Search

Search goes straight to a surah, page or verse, and finds words in the Arabic text or the translation. It works offline.

## Sub-features

- `search-goto` offers a place for input such as `2:255`.
- `search-arabic` finds words in the Arabic text, with or without diacritics.
- `search-translation` finds words in the translation.
- `search-scope` narrows to Arabic or Translation.
- `search-missing` suggests places when a verse does not exist.
- `search-empty` says when nothing matches.
- `search-recents` keeps recent searches and places.

## How to get to it (user POV)

- Tap Search in the reader's top bar.
- Tap the search box in Contents.
- Press Ctrl+F on a keyboard.

## Driving it with verify

Preconditions: baseline.

- **Go to a verse.** Run `verify tap "Search"`, `verify type "2:255"`, then `verify wait "Al-Baqarah 255"`. Tap it and wait for `Al-Baqarah, page 42`.
- **Back.** Run `verify key KEYCODE_BACK` for the results with the query kept, then again for page 1.
- **Arabic.** Open Search, run `verify type "رحمة"`, then `verify wait "Arabic text"`. The header counts the verses.
- **Translation.** Run `verify tap "Clear"`, `verify type "mercy"`, then `verify wait "Saheeh International"`.
- **Scope.** Run `verify tap "Arabic"`, then `verify wait "Your words appear in Saheeh International"`. Run `verify tap "Search the translation"`; the count returns and `Translation` is `selected`.
- **Missing verse.** Clear, run `verify type "2:300"`, then `verify wait "There is no verse 300"` and `verify wait "Al-Baqarah 286"`.
- **No match.** Clear, run `verify type "xqzt"`, then `verify wait "No verses match"`.
- **Recents.** Clear, type `mercy`, open the first result, go back and clear. `mercy` is listed under `Recent searches`, and `verify db device.db "select query from recent_search"` has it. `Remove mercy from recent searches` takes it away.
- **Keyboard.** Run `verify restart` and `verify adb shell input keycombination 113 34`. Search opens.
- **From Contents.** Run `verify restart`, `verify tap "Open contents"` and `verify tap "Search the Quran"`. The same screen opens.
- **Proof.** Run `verify proof` on the results and after opening one. Check the highlighted words in the PNG.

## Gotchas

- Latin text is typed as key presses. Arabic is set on the field in one step, because Android's `input text` cannot type it, so it does not test a keyboard.
- A search is only remembered once a result is opened.
- Search has no roots or stems: رحم does not find رحيم.
- `Recent places` needs a saved reading position, so on fresh data turn a page before jumping.
- The keyboard covers the lower results. `verify key KEYCODE_BACK` closes it first, so Back may need a second press.

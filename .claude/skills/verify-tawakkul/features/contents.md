# Contents

Contents lists surahs, juz, pages and bookmarks. Choosing one jumps the reader there without losing the reading position.

## Sub-features

- `contents-surahs` jumps to a surah.
- `contents-juz` jumps to a juz or one of its quarters.
- `contents-page` picks a page number.
- `contents-saved` lists bookmarks, or explains how to add one.
- `contents-return` goes back to the reading position.

## How to get to it (user POV)

- Tap the surah title at the top of the reader.
- On a landscape tablet it opens as a side panel beside the page.

## Driving it with verify

Preconditions: baseline, then `verify swipe 200 1200 900 1200` to page 2.

- **Open.** Run `verify tap "Open contents"`, then `verify wait "Reading now"`. Al-Baqarah carries that line.
- **Surah.** Run `verify tap "Ali 'Imran"`, then `verify wait "Ali 'Imran, page 50"`.
- **Position kept.** `verify db user.db "select surah, ayah from reading_position"` still shows `2, 1`.
- **Back chip.** Run `verify tap "Back to page 2"`, then `verify wait "Al-Baqarah, page 2"`.
- **System Back.** Jump again, then run `verify key KEYCODE_BACK`. The reader returns to page 2, not to Contents.
- **Juz.** Run `verify tap "Open contents"`, `verify tap "Juz"` and `verify tap "Juz 2"`, then `verify wait "Al-Baqarah, page 22,"`. `Show the quarters of juz 2` opens its quarters.
- **Page.** Open Contents again, run `verify tap "Page"` and `verify tap "Next page"`. The button changes to `Go to page 23`; tap it, then run `verify wait "Al-Baqarah, page 23,"`.
- **Saved, empty.** In Contents run `verify tap "Saved"`, then `verify wait "Nothing saved yet"`. With a bookmark the row reads `Page 2`.
- **Proof.** Run `verify proof` on the open list and again after the jump.

## Gotchas

- The list opens at the surah being read, so earlier surahs may need a scroll.
- Turning a page after a jump makes that page the reading position and removes the chip.
- On the tablet the panel stays open after a jump, and `Close the panel` replaces `Back`.

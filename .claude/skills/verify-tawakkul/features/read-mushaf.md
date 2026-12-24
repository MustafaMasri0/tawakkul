# Read the mushaf

The app opens on a printed mushaf page. The reader turns pages like a book that opens from the right, and reopens where the person stopped.

## Sub-features

- `read-turn` turns to the next or previous page.
- `read-bars` hides and shows the controls.
- `read-resume` reopens on the last page read.
- `read-spread` shows two pages on a landscape tablet.

## How to get to it (user POV)

- Open the app.
- Swipe the page. The volume buttons also turn pages once enabled in [settings](hub-settings.md).

## Driving it with verify

Preconditions: baseline.

- **Next page.** Run `verify swipe 200 1200 900 1200`, then `verify wait "Al-Baqarah, page 2"`.
- **Saved position.** Run `verify db user.db "select surah, ayah from reading_position"`. It shows surah 2, ayah 1.
- **Previous page.** Run `verify swipe 900 1200 200 1200`, then `verify wait "Al-Fatihah, page 1"`. Swipe forward again.
- **Hide the bars.** Run `verify at 540 1700`, then `verify gone "Open contents"`. Run the tap again, then `verify wait "Open contents"`.
- **Resume.** Run `verify restart`. It prints `Al-Baqarah, page 2, ...`.
- **Tablet.** After `verify launch --device tablet`, `verify wait "pages 1–2"` finds the title of the spread.
- **Proof.** Run `verify proof read-page-2` and look at the glyphs, frame and margin markers.

## Gotchas

- Swiping left to right goes forward, in both languages.
- The reading position is the first verse of the page, and has no row until a page is turned.
- System bars hide with the controls, so a tap near the edge can bring them back.

# Reading views

The reading sheet switches between the printed Mushaf, Flowing text and Verse by verse with translation, and sets text size, line spacing and page colour.

## Sub-features

- `view-switch` changes the reading view and keeps the place.
- `view-size` changes the text size with buttons, slider or pinch.
- `view-spacing` changes the line spacing.
- `view-colour` sets Automatic, Light, Sepia or Night.
- `view-page-numbers` shows page rules in Flowing.

## How to get to it (user POV)

- Tap the text icon in the reader's top bar.
- Pinch the text in Flowing or Verse by verse.

## Driving it with verify

Preconditions: baseline, then `verify swipe 200 1200 900 1200` to page 2.

- **Mushaf limits.** Run `verify tap "Reading view and text size"` and `verify see`. `Larger text` is `disabled`, and a hint points to Flowing.
- **Flowing.** Run `verify tap "Flowing"`. `Larger text` is no longer `disabled`, and the size reads `32`.
- **Size and colour.** Run `verify tap "Larger text"`, then `verify wait "36"`. Run `verify tap "Night"` and `verify tap "Close"`, then `verify proof view-flowing-night`.
- **Persistence.** Run `verify restart`, then `verify proof view-restarted`. Text is still flowing, larger and dark, on page 2.
- **Verse by verse.** Open the sheet, run `verify tap "Verse by verse"` and `verify tap "Close"`, then `verify wait "More for Al-Baqarah"`. Each verse has its translation.
- **Pinch.** Run `verify pinch 540 1200 150 400`, then open the sheet. The size is above `36`.
- **Back to Mushaf.** Run `verify tap "Mushaf"` and `verify tap "Close"`, then `verify proof view-mushaf`.

## Gotchas

- Colours only show in the PNG, never in `see`.
- Text size ignores the system font size; the translation follows it.
- Settings survive `restart`, so a later journey inherits them. Reset as the README says.

# Hub and settings

The Tawakkul page, called the hub, leads to prayer times, adhkar and settings. Settings holds the reading options and the credits.

## Sub-features

- `hub-open` opens the hub and its six entries.
- `settings-volume` turns pages with the volume buttons.
- `settings-awake` keeps the screen on while reading.
- `settings-credits` shows the sources of fonts, text and translations.

## How to get to it (user POV)

- Tap the grid icon at the end of the reader's toolbar, then Settings.

## Driving it with verify

Preconditions: baseline.

- **Volume keys off.** Run `verify key KEYCODE_VOLUME_DOWN`, then `verify wait "Al-Fatihah, page 1"`. The page does not turn.
- **Open the hub.** Run `verify tap "Open the Tawakkul page"`, then `verify wait "Hijri calendar"`.
- **Turn on volume keys.** Run `verify tap "Settings"` and `verify tap "Turn pages with volume buttons"`. `verify see` marks it `selected`.
- **Use them.** Run `verify key KEYCODE_BACK` twice and `verify key KEYCODE_VOLUME_DOWN`, then `verify wait "Al-Baqarah, page 2"`. `KEYCODE_VOLUME_UP` goes back.
- **Persistence.** Run `verify restart` and turn a page with the volume key again.
- **Proof.** Run `verify proof settings` with the switch on.

## Gotchas

- The other five entries open "Coming soon" screens. Reaching one proves navigation only.
- Volume keys act on the reader only, not while the hub or a sheet is open.

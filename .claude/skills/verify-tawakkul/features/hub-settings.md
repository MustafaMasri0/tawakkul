# Hub and settings

The Tawakkul page, called the hub, shows prayer times, Continue reading and the way to settings. Settings holds the reading options and the credits.

## Sub-features

- `hub-open` opens the hub, with the city card until a city is set.
- `prayer-city` finds a city and shows its times on the page and in the pill.
- `prayer-calculation` changes the method, minutes and Hijri date.
- `prayer-iqama` sets the mosque's iqama and khutbah times.
- `settings-volume` turns pages with the volume buttons.
- `settings-awake` keeps the screen on while reading.
- `settings-credits` shows the sources of fonts, text and translations.

## How to get to it (user POV)

- Tap the grid icon at the end of the reader's toolbar, then Settings.

## Driving it with verify

Preconditions: baseline.

- **Volume keys off.** Run `verify key KEYCODE_VOLUME_DOWN`, then `verify wait "Al-Fatihah, page 1"`. The page does not turn.
- **Open the hub.** Run `verify tap "Open the Tawakkul page"`, then `verify wait "Prayer times need your city"`.
- **Choose a city.** Run `verify tap "Choose city"`, type `riyadh` and tap "Riyadh". `verify wait "Riyadh. Change city"`; the list has an Iqama column, which Amman's does not.
- **Adjust an adhan.** Run `verify tap "Settings"`, `verify tap "Location and calculation"` and `verify tap "Asr one minute later"`. The row says `+1 min`, and Asr moves on the hub.
- **Use the mosque's iqama.** In Settings, tap "Iqama times", then "Asr". A slider opens under it, and the hub's Asr iqama follows it. Go back to the hub.
- **Turn on volume keys.** Run `verify tap "Settings"` and `verify tap "Turn pages with volume buttons"`. `verify see` marks it `selected`.
- **Use them.** Run `verify key KEYCODE_BACK` twice and `verify key KEYCODE_VOLUME_DOWN`, then `verify wait "Al-Baqarah, page 2"`. `KEYCODE_VOLUME_UP` goes back.
- **Persistence.** Run `verify restart` and turn a page with the volume key again.
- **Proof.** Run `verify proof settings` with the switch on.

## Gotchas

- Prayer rows open nothing until the alerts are built.
- Volume keys act on the reader only, not while the hub or a sheet is open.

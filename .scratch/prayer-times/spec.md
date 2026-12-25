# Prayer times and the Tawakkul page

Prayer times with iqama and the adhan, on the Tawakkul page that opens from the reader, plus Qibla, the month and two home screen widgets.
Built in six slices: times and the page, calculation and iqama settings, adhan and alerts, month and Qibla, reliability and silent mode, widgets.

Status: ready-for-agent

Design reference: hi-fi board https://claude.ai/artifact/QNeLzoGNk1nr1XxDaABKmM (Tawakkul page, prayer alerts, month, Qibla, no location, blocked alerts, settings, tablet), the widgets board https://claude.ai/artifact/AVME7G9hkXmdVjt7ZJCvdC (page "B in every size"), the daily rhythm board https://claude.ai/artifact/6cX1L3M5i6gARcmE9T2fMx, and the Prayer times section of `docs/design.md`, which wins where they differ. Decisions come from the grill with Mustafa on 2026-12-25.

## Problem Statement

A person who reads in Tawakkul has to open another app to know when to pray, when the congregation stands, and to hear the adhan. Those apps often guess the iqama, ring late or not at all, and lead away from the Quran.

## Solution

The **live pill** shows the next prayer, and its end opens the **hub**, the Tawakkul page, with today's adhan and **iqama** times. The person chooses once whether to hear the adhan, and can then tune every prayer. Times are worked out on the phone and need no internet. The app still opens on the reader, and tapping a prayer notification leads there too.

## User Stories

### Slice 1: times and the Tawakkul page

1. As a new person, I want the pill to say "Set prayer times", so that I find them without being interrupted.
2. As a new person, I want the page to offer "Use my location" or "Choose city", so that I decide what to share.
3. As someone who refuses location, I want to search for my city in Arabic or English without internet, so that I still get times.
4. As a person praying, I want the method, Asr rule and far-north rule picked from my country, so that the times are right without setup.
5. As a person praying, I want today's adhan times with the next one marked and a countdown, so that I know where I am in the day.
6. As a mosque-goer, I want the iqama beside each adhan where my country publishes it, so that I know when to be there.
7. As a person in a country without published iqama times, I want no iqama column, so that I'm never shown a guess.
8. As a person praying on Friday, I want Jumu'ah in place of Dhuhr with the khutbah time, so that I arrive before it starts.
9. As a person praying at night, I want Imsak, Duha, midnight and the last third under "More times", so that the main list stays short.
10. As a reader, I want the pill to show the next prayer, and to count down in its last 30 minutes, so that I see it while reading.
11. As a reader, I want Continue reading on the page, so that it leads back to the Quran.
12. As a traveller, I want times to follow me when I open the app, so that they're right without asking.
13. As a person, I want features that aren't built yet to be absent, so that nothing is a dead end.
14. As a tablet reader, I want all of this in the side panel or bottom sheet, so that the pages stay visible.

### Slice 2: calculation and iqama settings

15. As a person, I want to change the method, Asr rule and far-north rule, so that the times match my mosque.
16. As a person, I want to adjust each prayer by minutes, so that small differences are fixed.
17. As a mosque-goer, I want to set my mosque's iqama for each prayer and its khutbah time, so that they're right for me.
18. As a mosque-goer, I want country iqama times to stay current, including Ramadan changes, so that I don't have to update the app.
19. As a person, I want to move the Hijri date by a day or two, so that it matches my country.

### Slice 3: adhan and alerts

20. As a person who has set a city, I want to be asked once whether to hear the adhan, so that nothing rings by surprise.
21. As a person praying, I want Off, Silent, Short or Adhan for each prayer, so that each one suits my day.
22. As a listener, I want to choose a famous muezzin, hear a sample, and have a separate Fajr adhan, so that it sounds right.
23. As a listener, I want to stop the adhan from the notification or a volume key, so that I can quiet it at once.
24. As a person with the phone on silent, I want the adhan to stay quiet unless I turned on "Play on silent" for that prayer, so that it never embarrasses me.
25. As a listener, I want to set the adhan's volume, so that it isn't too loud.
26. As a person praying, I want an optional reminder before a prayer and at the iqama, so that I can get ready.
27. As a listener to the Quran, I want the adhan to pause the recitation until I resume it, so that I can answer it.
28. As a person, I want tapping the notification to open the reader, so that I return to the Quran.
29. As a person who restarts the phone or changes its clock, I want the alerts to keep working, so that I miss nothing.
30. As a traveller, I want one "Update your prayer times?" notification when the time zone changes, so that old times don't ring.

### Slice 4: month and Qibla

31. As a planner, I want a month with Gregorian and Hijri dates and the tapped day's times, so that I can look ahead.
32. As a traveller, I want a compass that points to the Qibla and says how accurate it is, so that I can trust it.
33. As someone whose phone has no compass, I want the direction in degrees from north, so that I can still find it.

### Slice 5: reliability and silent mode

34. As a person, I want to be told what would stop the adhan and how to fix it, so that I can rely on it.
35. As a mosque-goer, I want the phone to go silent at the iqama and come back by itself, so that it never rings in prayer.
36. As a person, I want an optional ongoing countdown notification, so that I see the next prayer without opening the app.

### Slice 6: widgets

37. As a person, I want a widget with the next prayer, its time and a countdown, so that I see it on my home screen.
38. As a person, I want a widget with today's five prayers and the next one marked, so that I see the whole day.
39. As a person, I want seconds only in the last minute, so that the widget stays calm.
40. As a person, I want the widgets to handle no city, the time after Isha, Friday, large text and the 12-hour clock, so that they're always right.

## Implementation Decisions

- `core:prayertimes` stays pure Kotlin and works out a day's times from a place, settings and date. It uses adhan-kotlin (MIT), which has presets for 11 of the scope's 15 methods; Tehran, Jafari, France and Russia are ours. Tehran and Jafari also need a Maghrib angle, so check that the library supports one.
- A country table picks the method and Asr rule. Countries without a method of their own get Muslim World League; Asr is Hanafi where that is the norm, such as Pakistan. Umm al-Qura's Isha moves 30 minutes later in Ramadan.
- Approximate location only, asked for by the person's tap, never in the background. A bundled city list gives the name, country and time zone offline, and needs its credit in About. Opening the app refreshes the place, unless the city was chosen by hand.
- Iqama and khutbah times live in one small data file in this repo. A copy ships in the app, and the app checks for a newer one about once a week (ADR 0013). Entries have a country, minutes after each adhan, optional date ranges and a source link. A country goes in only with a published rule.
- First entries, to be confirmed against the ministries before shipping: Saudi Arabia 25/20/20/10/20, Qatar 20/20/20/10/20 (Fajr, Dhuhr, Asr, Maghrib, Isha), and the UAE's Friday khutbah and prayer at 12:45. Jordan's Ramadan change is known, but not its usual times.
- The person's own mosque times win over the file, prayer by prayer.
- The Hijri date uses Android's Umm al-Qura calendar with the person's adjustment, and changes at midnight. Clock times follow the phone's 12 or 24 hour setting.
- `core:alarms` owns one scheduler for every prayer alert and later features. It reschedules after a restart, an app update, and a clock, time zone, place or settings change.
- The adhan plays from a foreground service started by an exact alarm, on the alarm stream (ADR 0012). The app itself checks silent, vibrate and Do Not Disturb before playing. "Play on silent" covers all three and is off for every prayer, Fajr included.
- Alerts start off. "Hear the adhan at prayer times?" is asked once, after the city is set; yes turns on Adhan for all five and asks for notifications and exact alarms. Without exact alarms the notification still comes, possibly late, and the page says so.
- Voices: Mishari al-Afasy is the default, with his own Fajr adhan. Ali Mulla (Makkah) is the second voice, for all five prayers. One voice serves the four prayers and one serves Fajr. Short plays only the opening takbir.
- Voices download from their source after the person says yes or picks one. Until a download finishes, the phone's own notification sound is used. No adhan audio is committed to this public repo.
- The reminder before a prayer is off and starts at 15 minutes when turned on. The iqama reminder is off.
- Automatic silent mode is off. When on, it silences the phone at the iqama, or after the adhan where there is no iqama, and at the khutbah on Friday. It lasts 20 minutes unless changed, asks for Android's permission when turned on, and leaves the phone alone if it was already silent or the person changed it meanwhile.
- The hub shows only features that exist: prayer times, Qibla, This month, Continue reading and Settings. The alerts page leaves out "After this prayer" until adhkar are built.
- The pill uses the existing prioritised live state: the recitation first, then a prayer under 30 minutes away, then the next prayer. Adhkar offers join later.

- Widgets follow direction B, "Arches", approved by Mustafa on 2026-12-25. Next prayer comes in 2x1, 2x2 and 4x1; Today in 4x1, 4x2 and 4x3. The iqama shows only where times exist, and at 4x2 only for the next prayer.
- Tapping a widget opens the Tawakkul page, or its city card when no city is set. On Friday the 4x3 list shows the khutbah time in its Iqama column; smaller sizes leave it out.
- Widget text uses the phone's font. The countdown needs a refresh every minute, because Android's own timer always shows seconds. If the phone won't allow that, the widget shows the time without a countdown.

## Testing Decisions

- Test what the person sees and hears: which times, what rings, when, and what stays quiet.
- The main seam is the scheduler and the day's times, driven by a fake clock, place, ringer and alarm sink from `core:testing`.
- Times are checked against published timetables for several cities and every method, including a far-north city, a daylight saving change and Ramadan.
- The iqama file is checked in CI for shape, sources and sensible minutes. A broken or missing download keeps the last good copy.
- Whole-app tests: set a city by search, see the times and pill, say yes to the adhan, let the clock reach a prayer, stop it, and return to the reader.
- Emulator script (`feature-check`): the adhan with the screen off, after a restart, in airplane mode and on silent.
- Screenshots in English and Arabic, light and dark, phone and tablet.

## Out of Scope

- Adhkar reminders and offers, Friday sunnah, Ramadan mode, Hijri occasions and the full onboarding: each comes with its own feature.
- The Qibla map view, which Mustafa wants later.
- Background location and a full-screen adhan page.
- The person's own audio file as an adhan.
- Time-of-day art on the page.

## Further Notes

- **Credits, not permission.** Mustafa decided on 2026-12-25 not to ask for permission for the adhan recordings. Settings › About credits the muezzins and where the recordings came from. IslamWeb has al-Afasy's [regular adhan](https://audio.islamweb.net/audio/index.php?page=audioinfo&audioid=206930) and the [Fajr one](https://audio.islamweb.net/audio/index.php?page=audioinfo&audioid=206932) we use; he approved both by ear. It allows [non-commercial use with credit](https://islamweb.net/en/printfatwa.php?id=379009); al-Afasy's [own terms](https://www.alafasy.co/terms-of-use) ask for permission.
- al-Afasy's files are about 66 kbps and end in silence. IslamWeb's Ali Mulla files are only 16 kbps, so they are left out.
- Some networks block IslamWeb (Etisalat in the UAE does), so the app then takes the same two al-Afasy recordings from [a copy on archive.org](https://archive.org/details/90---azan---90---azan--many----sound----mp3---alazan).
- Ali Mulla's two files were heard and approved by Mustafa on 2026-12-25. Both come from [his Fajr adhan of 20 November 2009](https://archive.org/details/FajrAzan); the regular one is that recording without its two "as-salatu khayrun min an-nawm" lines, cut in the pauses. They are in the project's files, `prayer-times/adhan-samples/`, numbers 6 (regular) and 7 (Fajr).
- Nothing is hosted by us. The app downloads the original recording from archive.org and plays only the parts in those two samples: 2.05 to 249.05 seconds for Fajr, and the same without 181.05 to 220.75 for the others.

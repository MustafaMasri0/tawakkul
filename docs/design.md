# Design

The design lives on claude.ai boards, linked below. This page lists them and the design decisions that are not written on a board. Technical decisions are ADRs in `docs/adr/`; design stays here and on the boards.

## Boards

| What | Link | Status |
| --- | --- | --- |
| Feature scope | `docs/scope.pdf` | Approved |
| Brand direction (Courtyard) | https://claude.ai/artifact/HDXs7PXoguGmJSKg9jAFcZ | Chosen |
| UI and UX principles | https://claude.ai/artifact/Kbirg2WJ9BdSf8B7zyj2qr | Approved |
| Color and type | https://claude.ai/artifact/HxMBVRXLF44W3w9Gc6zECa | Approved; tokens in `design/tokens/` |
| Design system | https://claude.ai/artifact/QsPmwnYAKTmY8syggCG72M | Approved |
| Navigation | https://claude.ai/artifact/NVaeh6KwgoWF7MmVPbjSHj | Final (Option B) |
| Hi-fi screens | https://claude.ai/artifact/QNeLzoGNk1nr1XxDaABKmM | Approved; every screen follows it |
| Prayer widgets | https://claude.ai/artifact/AVME7G9hkXmdVjt7ZJCvdC | Approved: direction B, "Arches" |
| Daily rhythm (notifications) | https://claude.ai/artifact/6cX1L3M5i6gARcmE9T2fMx | Approved |
| Architecture | https://claude.ai/artifact/6QECRpfKo6UAY8bxGR8jZK | Agreed; summarised in ADRs |
| App icon | https://claude.ai/artifact/KVSq1bHSWUok73XbRXFSRx | Placeholder "Open" icon; to be redone |

## Decisions not on the boards

### Components and surfaces

- Stock Material 3 Expressive components. Custom ones only where Material has nothing: StarMark, DhikrCounter, VerseActionSheet, ReaderPage.
- Elevation is tonal. No shadows on cards, bars, sheets or dialogs; only a soft one on a dragged item (level 1) and menus (level 2).
- Every chip is fully rounded, borderless and flat: unselected `surfaceContainerHigh`, selected `secondaryContainer`.
- Switches between options use the borderless connected button group, never the outlined segmented button.
- The 8-point star means completion only. Surah and juz numbers sit in the 9-sided cookie shape, not a circle.

### Text

- Every verse anywhere in the app is drawn in its page's KFGQPC V1 font: reader, search, Names, adhkar links. Unicode Hafs text is only for copy, share, search and TalkBack.
- Rubik for the UI in both scripts, headings in Rubik SemiBold. Amiri for adhkar, du'a and hadith, never the Quran.
- The Arabic UI uses Arabic-Indic digits (٠١٢).
- Voice: calm and plain, no emoji, exclamation marks or streak language. "Allah", not "God", and ﷺ after the Prophet's name. Arabic is written natively in MSA with gender-neutral phrasing, not translated.

### Reading views

- Flowing and Verse by verse share one text size (24 to 48 in steps of 4) that ignores the system font scale; the translation follows it.
- The page numbers switch only works in Flowing, the one view that draws page rules.
- A Muyassar entry that explains several verses shows once, under the first of them; every verse in the group is labelled with the range. The surah introduction in a surah's first entry is left out.
- Page colour offers Automatic beside Light, Sepia and Night.

### Listening

- Play starts at the first verse that begins on the page and stops at the end of the surah. On phones it stays on the page; the live pill opens the player.
- The player's verse slider is a smooth progress bar with elapsed and remaining time and the current verse above it. Releasing it starts the nearest verse; previous and next move by verse.
- Turning the page by hand stops the following, not the sound, and shows a "Back to the recitation" chip. The reading position moves only while the page follows on screen.
- With the bars showing during a recitation, tapping a word moves the recitation there and tapping an empty area hides the bars. With them hidden, any tap brings them back.
- The word being recited is filled with the primary colour inside the highlighted verse. The switch in Settings › Reciters turns off only the highlight; tapping words still works.
- Listening on mobile data asks once: "You're on mobile data." with Listen and Wait for Wi-Fi. Downloads wait for Wi-Fi unless the person says otherwise.
- Only downloads the person asks for are kept, so the board's line reads "Download a surah to listen offline."
- The player's chips open one sheet for repeat, range, pause, speed and sleep timer. The range is always inside one surah, and choosing one around the current verse keeps reciting.
- A pause between verses lasts the same at any speed. The verse stays highlighted, and the progress bar waits.
- When the sleep timer ends, the current verse finishes and the recitation pauses at the next one, so Play continues from there. The last timer choice stops at the end of the surah, or of the range if it ends sooner.
- Speed and pause are remembered. Starting something new clears the rest; playing the same passage again keeps the repeats.
- Other sounds pause the recitation; it never plays quietly under them. After the adhan or unplugged headphones it waits for the person.
- Reciter circles stay blank until the images are provided. Al-Afasy is the default.
- A new reciter starts the current verse again and stays the reciter everywhere. A sample is the first four verses of al-Fatihah; it pauses the recitation and gives it back.
- Every download shows its size first. The player downloads the current surah; Settings › Reciters and downloads holds surahs, the whole Quran, the space used and deleting.
- The first download asks for permission to show notifications. It runs either way.
- Offline, a snackbar offers a downloaded reciter for that surah, or else to download the surah. The reciter never changes by itself.
- The app is free, with no ads or purchases.

### Prayer times

- With no city, the pill says "Set prayer times" and the Tawakkul page shows the city card. The app never asks by itself.
- The Tawakkul page shows only features that exist, with no "coming soon".
- Imsak, Duha, midnight and the last third sit behind "More times" under the prayer list.
- Times follow the person when the app opens. A time zone change sends one "Update your prayer times?" notification. No background location, unlike the scope.
- The iqama column is hidden in countries with no published rule until the person enters their mosque's times.
- On Friday, Jumu'ah replaces Dhuhr and shows the khutbah time in place of the iqama.
- Alerts are off until the person answers "Hear the adhan at prayer times?", asked once after the city is set.
- The adhan stays quiet when the phone is on silent, Fajr included, unless "Play on silent" is on for that prayer.
- The adhan shows a notification with Stop, and a volume key stops it. No full-screen page. Tapping it opens the reader.
- One muezzin serves the four prayers and one serves Fajr. al-Afasy is the default and Ali Mulla the second voice.
- The adhan pauses a recitation, which stays paused until the person resumes it. During a phone call only a silent notification comes.
- If the phone's clock differs from the city's, alerts are silent until the times are updated, so old times never ring.
- Automatic silent mode is off by default: silent at the iqama for 20 minutes (10 to 60), then back. Without an iqama it starts 5 minutes after the adhan. Alarms still ring, and turning it on never silences a prayer already under way.
- The Tawakkul page shows one problem at a time: notifications, battery, exact alarms, time zone, alarm volume, an alert that never arrived. "Not now" hides it until it is solved and happens again; Settings › Notification health check always lists everything.
- The health check names the prayers with alerts, says when there are none or no city, and says which alert didn't arrive. An alert counts as missed 10 minutes after its time, unless the phone was off. It stays reported until that prayer's alert arrives or is turned off.
- With notifications blocked, every bell on the Tawakkul page shows off. With only one kind blocked, such as reminders, the card says some alerts are off and only the bells it silences go off.
- Advice for a phone's maker appears only on Samsung, Xiaomi, Huawei, Honor, Oppo, realme, OnePlus and vivo phones. A silent phone or a voice still downloading is a note, not a problem.
- The next prayer in notifications is off by default. Swiped away, it returns after the next adhan. Tapping it opens the reader.
- The Qibla has no map view for now. A phone without a compass shows degrees from north.
- The Qibla is measured from true north, and "You're facing the Qibla" appears within 3°. Within 15 km of the Kaaba there is no arrow, because the location is only approximate.
- The month's weeks start on Saturday. The current month opens on today, any other month on its first day.
- After Isha the list keeps today's times and shows tomorrow's Fajr as next. Without an iqama column, the khutbah time sits under Jumu'ah.
- Duha starts 15 minutes after sunrise and Imsak 10 minutes before Fajr. Where the sun doesn't rise or set, times come from the nearest latitude where it does.
- The page's title has no app icon while the icon is a placeholder.
- Countdowns show hours and minutes, and seconds only in the last minute.
- Calculation settings are Automatic until chosen, following the country. A chosen method stays when travelling.
- Each adhan moves by up to 30 minutes and takes its iqama with it. The Hijri date moves by up to 2 days, which also moves Umm al-Qura's Ramadan Isha.
- "Use my mosque's time" starts at the country's iqama, or 10 minutes where none is published, and goes up to 60.
- The month shows both dates and each day's times. Occasions come with the Hijri calendar feature.

### Adhkar

- Quran verses stay inside the set, in their page font with the same counter, a Play button and "Open in the Mushaf". This replaces the board's "Opens in the Mushaf and plays".
- A tap anywhere except on buttons counts. Long text scrolls while the counter stays at the bottom. Each tap vibrates lightly and the last one more strongly.
- At the count, the counter becomes the star for a moment and the next dhikr slides in. Swiping works at any time; a skipped dhikr stays uncounted, and the end of the set offers to go back to it.
- Plain reading shows the whole set on one page with "3 times" beside each dhikr and Done at the end. The choice is remembered.
- "Mark as done" is in the set's menu, for a set said from memory.
- After-prayer, morning and evening are separate, complete sets as in Hisn al-Muslim, even where verses repeat. Finishing the after-prayer set offers "Continue to morning adhkar" or evening.
- A set keeps its exact place until its time comes round again: morning at Fajr, evening at Asr, sleep at Maghrib, after-prayer at each adhan.
- The app shows the book's own source and grading and adds no judgement. A dhikr without a grading or virtue shows neither.
- Where the book quotes part of a verse, only those words show, and the translation says it is the whole verse, such as "Al-Mu'minun 23:14 in full".
- Long counts use the book's full number. "Ten times, or once" aims for ten and accepts one.
- "All occasions" lists the book's 132 chapters by number. Search lives there and finds occasions first, then dhikr, with the matching words tinted. The search button on the Adhkar page opens it ready to type.
- A chapter opens with the counter, but its counts are not kept. Chapters without a counter are plain pages. So are the daily chapters, because their counting belongs to the sets; a single dhikr opened from Search or Favorites still gets its counter.
- The heart sits in the top bar while counting, with Copy and Share in the menu. Plain reading has all three under each dhikr. Shared text ends with the book's source and its name.
- An own dhikr has a text and an optional target; without one it is a free counter.
- An own dhikr at its target shows the star, and the next tap starts a new round. Reset asks nothing and offers Undo; deleting asks first.
- What was done today shows only as a star beside each finished set. No history, totals or streaks.
- People who allowed notifications get the morning and evening reminders without a question. Others are asked once, after finishing their first morning or evening set. A finished set sends no reminder.
- The sleep reminder is offered once, when the sleep adhkar are first opened, at 22:30 unless changed.
- The pill offers adhkar once the prayer stands, not at its adhan. It names the set, with "14 of 22" once started; a long press puts it aside with "Not now" until its next time.
- Reminders due within 15 minutes come as one, at the later time. Without a city, only the sleep reminder can come.
- Until notifications are allowed, the morning and evening switches show off, because nothing would arrive.
- The du'as of the Prophet ﷺ come from Hisn al-Muslim; the Quran's du'as open their verse.
- Each passage has its own Play and "Open in the Mushaf". Back returns to the same dhikr. Moving to another dhikr stops its verse, except when reading on one page.
- A du'a inside a longer verse shows only its own words; Play recites the whole verse, and the translation is labelled as the verse in full.
- The sleep set ends with Surah Al-Mulk, played with the sleep timer at the end of the surah.

### Tablets and foldables

- The window decides, not the device: landscape from 840dp wide gets the two-page spread and side panel, other windows from 600dp wide and 480dp tall get one large page and a bottom sheet, and the rest get the phone layout.
- The side panel and the sheet show one feature at a time, never tabs. Verse actions cover an open feature, and closing them brings it back.
- With the panel open, the spread stays from 1280dp wide; below that one page remains.
- A place opened from Contents or Search in the side panel moves the page beside it and keeps the panel open; the Back chip still leads to the reading position. In the bottom sheet the page would be covered, so the sheet closes and Back works as on a phone.
- Play opens the player in the panel or sheet, without the page crop, since the page is beside it. Pausing opens nothing. Its repeat and timing options open there too, with a way back.
- While a feature is open in the bottom sheet, the page moves up so the verse being recited stays in view.
- The spread turns only after its second page has been recited.
- Contents in the panel follows the page: the surah and juz being read stay marked, but the list never scrolls by itself.
- The odd page is always on the right, in both languages.
- Pages shrink slightly while the bars show, so the bars never cover the text.
- In the spread, the bookmark button is filled when either page is saved.
- Flowing and Verse by verse text is at most 720dp wide.

### Experience

- The app always opens on the reader, even right after a prayer; adhkar are offered beside it in the live pill.
- No tab bar. The reader's floating toolbar holds Play, Bookmark and the live pill, a split button whose end opens the Tawakkul hub.
- Back from a result opened in Search returns to the results, then to the reading position. Back from a place opened in Contents goes straight to the reading position.
- An offer the person dismisses without answering may come back once, then counts as a no.
- Prayer times show the iqama beside each adhan. Default offsets come from the country, and each prayer can be set to the person's own mosque.
- Prayer and adhkar follow the standard behaviour of apps in that category. Quran benchmarks are Tarteel and Quran.com.
- Recent places are one sideways row of cards, newest first, at the top of Contents and of an empty Search. The current reading position keeps the Continue card look; the others are plain.
- Search shows matches in the Arabic text first, then in the translation, each under its own count. The Arabic UI calls the two chips القرآن and التفسير, because its built-in text is a tafsir.
- A long tafsir shows up to four lines around its first match.
- Cold start onto the reader page in under 2 s on a low-end phone.

# Adhkar and du'a

Hisn al-Muslim in Arabic and English, said with a counter in sets that follow the prayers, with quiet reminders and links to the Quran.
Built in five slices: the texts, saying a set, Quran verses and du'a, finding and keeping dhikr, reminders and the pill.

Status: ready-for-agent

Design reference: hi-fi board https://claude.ai/artifact/QNeLzoGNk1nr1XxDaABKmM (adhkar list, adhkar set, prayer alerts, settings), the daily rhythm board https://claude.ai/artifact/6cX1L3M5i6gARcmE9T2fMx, and the Adhkar section of `docs/design.md`, which wins where they differ. Decisions come from the grill with Mustafa on 2026-12-28 and 2026-12-29.

## Problem Statement

A person who prays and reads in Tawakkul has to open another app for the morning, evening and after-prayer adhkar. Those apps often leave out where a dhikr comes from, remind at fixed clock times that ignore the prayers, and have nothing to do with the Quran.

## Solution

The **hub** opens an Adhkar page with the **adhkar set** that fits the **moment**, the daily sets, every chapter of Hisn al-Muslim, du'a collections and the person's own dhikr. A set shows one **dhikr** at a time with a counter that works by tapping anywhere. Verses stay in the set, in their **page font**. The **live pill** offers the right set after each prayer, and two reminders a day follow the prayer times. Everything works offline.

## User Stories

### Slice 1: the texts

1. As a person, I want all 132 chapters of Hisn al-Muslim in Arabic and English, so that I need no other book.
2. As a careful person, I want each dhikr's source and grading as the book gives them, so that I can trust it.
3. As a person, I want the text exactly as published and its source credited, so that nothing was altered on the way.

### Slice 2: saying a set

4. As a person, I want the Adhkar page to open with the set for this moment, so that I start in one tap.
5. As a person, I want to tap anywhere to count, so that I don't have to look for a button.
6. As a person, I want a light vibration for each tap and a stronger one at the end, so that I can count without looking.
7. As a person, I want the next dhikr to come by itself when the count is reached, so that I keep my focus.
8. As a person, I want to swipe back or ahead at any time, and to be offered what I skipped at the end, so that I stay in control.
9. As a person, I want to see how far I am in the set, so that I know what remains.
10. As a person, I want the translation, transliteration, source and virtue when I choose, so that I understand what I say.
11. As a person who doesn't count, I want the whole set on one page with a Done button, so that I can just read.
12. As a person who knows the adhkar by heart, I want to mark a set as done, so that the app stops offering it.
13. As a person who is interrupted, I want the set to keep my exact place, so that I can continue later.
14. As a person, I want each set to start fresh when its time comes round again, so that every day is new.
15. As a person, I want a star beside each set I finished, and no streaks or totals, so that it stays between me and Allah.
16. As a person who has little time, I want "ten times, or once" to accept one, so that the set counts as done.
17. As a person using TalkBack or large text, I want to count, move and read every dhikr, so that nothing is closed to me.

### Slice 3: Quran verses and du'a

18. As a person, I want Ayat al-Kursi and the other verses inside the set with the same counter, so that I don't leave it.
19. As a listener, I want to hear those verses from my reciter, so that I can recite along.
20. As a reader, I want to open a verse in the Mushaf and come back to the same dhikr, so that adhkar lead to the Quran.
21. As a person going to sleep, I want the sleep set to end by offering Surah al-Mulk, so that I sleep on the Quran.
22. As a person making du'a, I want the Quran's du'as, those of the Prophets, and those of the Prophet ﷺ, so that I ask in the best words.

### Slice 4: finding and keeping

23. As a traveller, I want to find the du'a for my situation by browsing or searching, so that I have it when I need it.
24. As a person, I want to search in Arabic without vowel marks, in English or in transliteration, so that I find what I half remember.
25. As a person, I want to save a dhikr with a heart, so that I return to it quickly.
26. As a person, I want to copy or share a dhikr with its source, so that others can rely on it too.
27. As a person, I want to add my own dhikr with an optional target, so that I can count what I choose.
28. As a person, I want a free counter without a target, so that I don't need a separate tasbih app.

### Slice 5: reminders and the pill

29. As a person who prayed, I want the pill to offer the after-prayer adhkar, so that I see them without being interrupted.
30. As a person, I want finishing them after Fajr or Asr to lead to the morning or evening adhkar in one tap, so that I can go on.
31. As a person, I want one reminder after Fajr and one after Asr that follow the seasons, so that I don't forget.
32. As a person who has done the set, I want no reminder for it, so that the app isn't noise.
33. As a person who never allowed notifications, I want to be asked once, after finishing my first morning or evening set, so that I know what I'm agreeing to.
34. As a person, I want to turn on a reminder after Dhuhr, Maghrib or Isha, for sleep, or for unfinished evening adhkar, so that each fits my day.
35. As a person, I want tapping a reminder to open the reader with the offer in the pill, so that the Quran stays first.

## Implementation Decisions

- **Texts.** The official IslamHouse editions, Arabic item 2522 and English item 2846907. They become one read-only adhkar database that ships in the app, made by a script in `tools` (ADR 0014). Each dhikr has a stable id that personal records point to, so a new edition never breaks favorites or progress.
- **As published.** Wording, source and grading are the book's own. We add no grading and never call a dhikr weak. A dhikr may have no virtue, or a source without a grading, and the page shows only what exists. Settings › About credits the book, its author, IslamHouse and the edition, and carries "وقف لله تعالى".
- **Verses** are stored as **verse keys** and drawn from the Quran database in their page font. Their translation is the one the person reads with.
- **Counts** are tagged by hand, because the book writes them in words. A count can have a smaller number that is enough, as in "ten times, or once".
- **Sets.** The book's morning and evening chapter becomes two sets, each with its own wording and its own morning-only or evening-only dhikr. After-prayer and sleep are the other daily sets. Repeated verses stay in every set the book puts them in. The after-prayer set includes "ten times after Fajr and Maghrib" and the dhikr after Fajr only at those prayers. "100 times a day" appears in both morning and evening and shares one count for the day.
- The three Quls are a page each, counted three times where the book says so. Before sleep they are one page said three times, with the book's instruction, because they are recited together.
- **Chapters that only instruct or narrate**, such as "Spreading Salam", are plain reading pages without a counter.
- **Saying a set.** The counter counts up. DhikrCounter and StarMark are built in `core:designsystem` from the design system. Moving to another dhikr stops a verse that is playing. Playing never counts by itself.
- **When a set resets:** morning at Fajr, evening at Asr, sleep at Maghrib, after-prayer at each adhan. Without a city, morning, evening and sleep reset at midnight, and after-prayer three hours after it was last touched.
- **Personal records** (progress, favorites, own dhikr) go in the user database with a tested migration, and are backed up. Only the current round of each set is kept, never a history.
- **Own dhikr** keep their count until finished or reset by hand. Without a target they are a free counter.
- **Text size** is one setting for all adhkar, on top of the phone's font size. The Arabic interface hides translation and transliteration; the English one starts with translation on and transliteration off.
- **Search** has its own index in the adhkar database, folded by the rules of ADR 0009. The reader's search stays Quran only.
- **Reminders** join the scheduler in `core:alarms`. They come 10 minutes after the iqama, or 30 after the adhan where there is none, and never within 10 minutes of an adhan. On Friday the prayer counts as standing 30 minutes after the khutbah starts. Follow-ups due within 15 minutes merge. Notifications are normal ones, not alarms, and follow the phone's silent and Do Not Disturb settings.
- **Defaults.** Morning and evening on; after Dhuhr, Maghrib and Isha off; sleep off, offered once when the sleep set is first opened, at 22:30 unless changed; "evening adhkar unfinished" off, 30 minutes before Maghrib. No city means no reminders tied to prayers. Each prayer's alerts page has its own switch, and Settings › Adhkar holds all of them with vibration and text size.
- **Asking.** Anyone who already allowed notifications gets the defaults with no question. Others are asked once, "Remind you after Fajr and after Asr?", after finishing their first morning or evening set.
- **The pill** orders what it shows: the recitation, a set started and not finished, the moment's offer, a prayer under 30 minutes away, the next prayer. The after-prayer offer lasts 30 minutes from the iqama, then morning until Dhuhr or evening until Maghrib. Sleep is offered from 21:00, or an hour after Isha if later. An unfinished set leaves the pill when it is finished, closed, or another daily set's time begins.
- **Tablets.** Everything opens in the side panel or bottom sheet, like the other features.

## Testing Decisions

- Test what the person sees, feels and is reminded of, with fakes from `core:testing`.
- Two existing seams carry most of it: the whole app driven by a fake clock, and the alarm plan. The one new seam is the adhkar database, checked in CI.
- The database check compares every text with the source files, so an accidental change fails the build. It also checks 132 chapters in both languages, valid verse keys, and that every count was tagged.
- Resets and reminders are tested across a daylight saving change, a travel day, Ramadan, Friday, no iqama and no city.
- Whole-app tests: say a set to its star, leave halfway and return, read a set and press Done, play a verse and come back from the Mushaf, find and save a dhikr, count an own dhikr, and go from the pill's offer after Asr to a finished evening set.
- Emulator script (`feature-check`): the after-Asr reminder with the screen off and after a restart, and none when the set is done.
- Screenshots in English and Arabic, light and dark, phone and tablet, and at the largest text size.

## Out of Scope

- Audio for dhikr that aren't Quran.
- Friday's adhkar offers, the hour of du'a and the sunnah checklist, which come with the Friday feature.
- Today's portion in the after-Fajr reminder, which comes with reading plans.
- Reminders for the person's own dhikr, streaks, history and statistics.
- Du'as of the Prophet ﷺ from outside Hisn al-Muslim, an adhkar widget, and counting with the volume keys.

## Further Notes

- Research on the texts and their terms: https://claude.ai/artifact/3R6NudqfqidveJUZcmatsc. IslamHouse allows republishing and use in apps if the text is unchanged and credited, so the files can be in this public repo.
- The Arabic edition's file has stray symbols where honorifics belong, and the English one is a PDF. Issue 01 ends with a full read-through against the book.
- The board shows "Next: Ayat al-Kursi, opens in the Mushaf and plays". Mustafa replaced that on 2026-12-29: verses stay in the set. The board's counts, such as 22, are samples.
- These are Claude's calls, not discussed with Mustafa: the Friday timing, the sleep offer's hour, the evening nudge's time, the reset without a city, a page for each Qul, and stopping a verse when moving on.

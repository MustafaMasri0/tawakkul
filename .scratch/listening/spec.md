# Listening

Press Play on the page and hear it recited: the verse is highlighted, the page follows, and the recitation carries on with the screen off.
Built in five slices: playing in the reader, reciters and downloads, repeat and timing, word by word, tablet.

Status: ready-for-agent

Design reference: hi-fi board https://claude.ai/artifact/QNeLzoGNk1nr1XxDaABKmM (player, reciter list, offline state, settings, tablet) and the Listening section of `docs/design.md`, which wins where the two differ. Decisions come from the Listening grill with Mustafa on 2026-12-24.

## Problem Statement

A reader who wants to listen while reading, memorise by repetition, or keep listening with the phone in a pocket has to leave Tawakkul for another app and find their place again there. Other apps often lose the listener: the page doesn't follow, moving back a verse cuts words, or the sound stops when the screen goes off.

## Solution

Play in the reader's toolbar starts the first verse that begins on the page and continues to the end of the surah as one recitation. The verse is highlighted and the page turns with it. The **live pill** shows the recitation with a progress ring and opens the full-page player. The person picks a **reciter**, downloads surahs for offline use, repeats a verse or a range, changes speed, sets pauses and a sleep timer, and follows word by word. The app is free, with no ads or purchases.

## User Stories

### Slice 1: playing in the reader

1. As a reader, I want Play to start from the first verse that begins on my page, so that I hear what I'm looking at.
2. As a reader, I want Play to continue a paused recitation while I'm still on its page, so that I don't start over.
3. As a listener, I want the recitation to stop at the end of the surah, so that it has a natural end.
4. As a listener, I want verses to follow each other with only the reciter's own pauses, so that it sounds like one recitation.
5. As a listener, I want the basmala before verse 1 of every surah except al-Fatihah and at-Tawbah, so that a surah begins as it should.
6. As a new listener, I want Mishari al-Afasy to play without being asked to choose, so that the first tap gives sound.
7. As a phone reader, I want to stay on my page after Play, so that I can keep reading.
8. As a listener, I want the verse being recited highlighted in all three reading views, so that I can follow.
9. As a listener, I want the page to turn with the recitation, so that I don't have to touch the phone.
10. As a listener, I want turning the page myself to stop the following but not the sound, so that I can look something up.
11. As a listener who turned away, I want a "Back to the recitation" chip, so that I can return and follow again.
12. As a reader, I want my reading position to move with the recitation only while the page follows on screen, so that listening in my pocket doesn't lose my place.
13. As a listener, I want the live pill to show the recitation with a smoothly filling ring, so that I see it at a glance.
14. As a listener, I want tapping the pill to open the full-page player, so that every control is one tap away.
15. As a listener, I want a smooth progress bar with elapsed and remaining time and the current verse above it, so that I know where I am.
16. As a listener, I want releasing a drag to start from the nearest verse, so that I never land in the middle of one.
17. As a listener, I want previous and next to move by verse, so that I can hear one again.
18. As a listener, I want "Play from here" on a verse, playing to the end of the surah, so that I can start anywhere.
19. As a reader with several verses selected, I want Play to play only those, so that I hear just the passage.
20. As a Verse by verse reader, I want a play button on each verse, so that I can start from it.
21. As a listener, I want the sound to continue with the screen off or in another app, so that I can listen anywhere.
22. As a listener, I want the notification and lock screen to show surah, verse and reciter with previous verse, pause and next verse, so that I don't need to open the app.
23. As a headphone or car user, I want its buttons to do the same, so that I can control it by hand.
24. As a listener, I want tapping the notification to open the reader at the verse being recited, so that I can start following.
25. As a listener, I want calls and short sounds to pause the recitation and let it continue afterwards, so that no verse is talked over.
26. As a listener, I want it to pause when headphones disconnect and wait for me, so that it never plays aloud by surprise.
27. As a listener, I want the adhan to pause it until I resume, so that I can answer the adhan and pray.
28. As a listener on mobile data, I want one warning the first time, so that I know, without being asked every time.
29. As a listener who loses the connection, I want "Waiting for internet" and an automatic return, so that I understand the silence.
30. As a TalkBack user, I want every control labelled and "Play from here" as a verse action, so that I can use it all.

### Slice 2: reciters and downloads

31. As a listener, I want to choose a reciter from the player or Settings, with Murattal, Mujawwad, Teaching and Downloaded filters, so that I find one quickly.
32. As a listener, I want a new reciter to continue from the start of the current verse and stay my reciter everywhere, so that I choose once.
33. As a listener, I want to download the current surah from the player, so that I can listen offline.
34. As a listener, I want to download any surah or the whole Quran for a reciter in Settings, so that I can prepare for a trip.
35. As a listener, I want to see the size first, so that I know what it takes.
36. As a listener, I want downloads to run in the background and resume after an interruption, so that I don't watch them.
37. As a listener, I want downloads to wait for Wi-Fi, with "Download now" and a setting to allow mobile data, so that my data is safe.
38. As a listener, I want to delete downloads by surah or reciter and see the space used, so that I can free storage.
39. As an offline listener, I want to be offered a reciter I have downloaded, never switched silently, so that I stay in control.

### Slice 3: repeat and timing

40. As someone memorising, I want to repeat each verse 1 to 10 times or without end, so that it settles.
41. As someone memorising, I want to pick a range within a surah and repeat it the same way, alone or with verse repeat, so that I can join verses.
42. As someone memorising, I want a pause after each verse of 2, 5 or 10 seconds or as long as the verse, so that I can say it back.
43. As a listener, I want speeds from 0.5× to 2× in steps of 0.25 at the reciter's own pitch, so that it suits me.
44. As a listener at night, I want a sleep timer of 15, 30, 45 or 60 minutes or the end of the surah that finishes the current verse, so that no verse is cut.
45. As a listener, I want speed and pause remembered, and repeat, range and sleep timer cleared when I start something new, so that nothing surprises me.

### Slice 4: word by word

46. As a listener, I want the word being recited highlighted, so that I can follow each word.
47. As a listener, I want to turn that off in Settings › Reciters, so that only the verse is highlighted.
48. As a listener, I want to tap a word to move the recitation there while the bars are showing, so that I can hear it again.
49. As a reader with the bars hidden, I want a tap to only bring them back, so that I never move the recitation by accident.

### Slice 5: tablet

50. As a tablet listener, I want the player in the side panel or bottom sheet, so that the pages stay visible.
51. As a tablet listener, I want the spread to turn only after its second page is recited, so that it doesn't turn early.

## Implementation Decisions

- Audio: one file per verse from quranicaudio.com, played back to back, with every verse's length shipped in the app (ADR 0011). Mustafa chose this on 2026-12-24, after seeking inside whole-surah files missed by up to 35 seconds in ExoPlayer. The address of the audio lives in one place so the host can change.
- Launch recitations: al-Afasy, Abdul Basit (Murattal and Mujawwad), al-Husary (Murattal and Teaching), al-Minshawi, ash-Shatri, ash-Shuraim, ar-Rifai and al-Muaiqly. al-Jalil and Toure wait, as they have no verse files. al-Ghamdi waits too: his files for 51:60, 60:13 and 102:8 stop 0.3 to 0.9 seconds before the voice does. A recitation with any missing or cut-off verse is left out until fixed.
- The playback service, queue, verse lengths and downloads live in `core:audio`, since adhkar will play verses too. The player screen gets its own feature module. The reader and player observe one playback state and send commands to it; neither owns it.
- Playback runs in a Media3 `MediaSessionService`, always started by the person.
- The current verse is the file being played. The current word comes from the position in it and the word timings of slice 4. Moving to a verse starts its file; only tapping a word seeks inside one, and verse files are short and constant bitrate.
- The progress bar and the ring add up the verse lengths, so they are right before anything has loaded.
- Basmala: verse files start directly at verse 1, so play the reciter's own al-Fatihah 1:1 first, except in al-Fatihah and at-Tawbah. It plays only when starting from verse 1, is not repeated with verse 1, and highlights the basmala line where the page has one.
- Streamed audio may be kept for at most a week; slice 1 keeps none. Downloads the person asked for stay in private storage, outside backup, until deleted. Downloading a surah also fetches that reciter's al-Fatihah when the basmala needs it.
- Mobile data: before the first streaming on mobile data, ask "You're on mobile data." with Listen and Wait for Wi-Fi. Listen is remembered for good; Wait for Wi-Fi starts nothing and asks again next time. If Wi-Fi drops before the person has answered, playback pauses until they do. Downloaded surahs never ask.
- Word taps apply only while a recitation is active, the bars are showing and the reciter has word timings. Empty areas still hide the bars, and verse-number markers still open the verse actions.
- Pausing for other sounds means pausing, never lowering the volume. The adhan is part of the prayer feature, so slice 1 provides the pause and that feature calls it.
- Reciter circles stay blank until Mustafa provides the images.
- Credit each reciter, Quran Foundation and QUL in Settings › About.

## Testing Decisions

- Test what the person hears and sees: which verse plays, what is highlighted, what is saved.
- The main seam is the playback state in `core:audio`, driven by a fake player and clock from `core:testing`: Play from a page, selection, repeat and range, pauses, sleep timer, reciter change, interruptions.
- The playback service is also tested with the real ExoPlayer: lost connection, missing file, other sounds and unplugged headphones.
- Verse files: `tools/recitations/measure.py` downloads every verse of a recitation, fails if one is missing, and writes the lengths. Run it for each recitation before shipping it.
- Word timings (slice 4): word numbers match the Quran database and the last timing falls within the verse's file.
- View model tests for following, the Back chip and the reading position. Screenshot tests for the pill, player, reciter list and downloads in English and Arabic, light and dark.

## Out of Scope

- Hosting the audio ourselves, which needs the rights holders' permission. ad-Dussary, as-Salimi and as-Sudais wait for a source that passes the checks.
- Reciting to the app, voice search and recording.
- Translation audio, playlists across surahs and playing on into the next surah.
- The adhan sound itself.

## Further Notes

- Glossary terms added with this spec: reciter, recitation, follow.
- Before release, check whether quranicaudio.com's files have changed since the lengths were measured: `tools/recitations/measure.py --check` and `tools/recitations/word_timings.py --check`.

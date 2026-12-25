# One audio file per verse from quranicaudio.com

Recitations play as a list of verse files, streamed from the everyayah folders on quranicaudio.com, and the app ships the length of every verse. This replaces the whole-surah files of ADR 0010; the terms, the host and having no server of ours stay the same.

ADR 0010 relied on jumping to a verse inside a surah file. In the real ExoPlayer that failed: some files are variable bitrate, and jumps missed by 6 seconds in al-Afasy's surah 37 and by 35 in Abdul Basit's surah 2. With one file per verse a jump always lands on the first word. ExoPlayer plays the files back to back, and al-Afasy's joins in al-Mulk match the pauses of the full recording within about 0.08 seconds.

## Consequences

- 6,236 files per reciter, so a surah download is many small files.
- al-Jalil and Toure have no verse files and wait. al-Ghamdi waits because three of his verses are cut off. Ten launch recitations remain.
- The lengths come from `tools/recitations/measure.py`, which downloads every verse and fails if one is missing or far too short. Run it with `--check` before each release, since the files could change under us.
- Word timings come from Quran.com through `tools/recitations/word_timings.py`, which numbers the words as our database does; it has the same `--check`. al-Muaiqly has none. Tapping a word jumps inside one verse file, which is short and constant bitrate, so ADR 0010's problem doesn't return.

## Considered Options

- Whole-surah files with a corrected position for every verse: unbroken sound, but the correction depends on the exact files and the player's seeking.
- Whole-surah files, constant bitrate only: precise jumps, but it drops al-Afasy, our default.

# Whole-surah audio from quranicaudio.com with timings shipped in the app

Superseded by [ADR 0011](0011-one-audio-file-per-verse.md).

Recitations play from one MP3 per surah on quranicaudio.com, streamed or downloaded, and the app ships the start and end of every verse and word. Playback is unbroken, and moving to a verse is a jump inside the file. This adds streaming to the on-demand downloads of ADR 0004; there is still no server of ours.

Quran Foundation's developer terms cover this audio: apps may stream it and keep downloads the person asked for, must credit the reciter and the foundation, may cache anything else for a week at most, and may not rehost it. The timings come from QUL, or from Quran.com where QUL's don't fit the file. A script checks them against the audio, and a recitation ships only when all 114 surahs pass. The files could change under us, so the audio address is kept in one place and the check runs again before each release.

The files are constant bitrate, so jumps are calculated from it. By calculation they land within 0.04 seconds of every verse of al-Baqarah in the ten recitations tried; the first Listening issue confirms this in ExoPlayer.

## Considered Options

- One clip per verse: simple jumps, but audible gaps between verses and 6,236 files per reciter.
- Our own server: full control and more reciters, but the recordings belong to reciters and publishers, and rehosting needs their permission. About 24 GB for the launch recitations.
- Tarteel's audio server: QUL's documentation says not to depend on it in production.

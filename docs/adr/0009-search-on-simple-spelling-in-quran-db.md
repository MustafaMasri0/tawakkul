# Search runs on a simple Arabic spelling indexed inside the Quran database

Arabic search can't run on the Uthmani text alone: people type modern spelling (الصلاة, الرحمن), and the Uthmani script writes many common words differently (الصلوة, الرحمٰن), so they would miss obvious verses. The Quran database stores a simple (imla'i) spelling of each verse from QUL next to the Unicode Uthmani text, used only for search and never shown. Stored text and queries pass through the same normalisation (diacritics and Quranic marks removed; hamza forms, alif maqsura and ta marbuta folded; tatweel removed). The full-text index is built by the Quran database script and ships inside the read-only database, so search works from the first launch with no setup on the phone.

## Considered Options

- Normalise the Uthmani text only: no extra data, but folding letters cannot recover words whose spelling differs, such as the dropped or added alifs.
- Build the index on the phone at first launch: a smaller download, but a slow first run on low-end phones and one more thing that can fail.

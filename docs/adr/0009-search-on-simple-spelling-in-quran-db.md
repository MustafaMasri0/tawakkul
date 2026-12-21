# Search runs on a simple Arabic spelling indexed inside the Quran database

Arabic search can't run on the Uthmani text alone: people type modern spelling (الصلاة, الرحمن), and the Uthmani script writes many common words differently (الصلوة, الرحمٰن), so they would miss obvious verses. The Quran database stores a simple (imla'i) spelling of each verse from QUL next to the Unicode Uthmani text, used only for search and never shown. Stored text and queries pass through the same normalisation (diacritics and Quranic marks removed; hamza forms, alif maqsura and ta marbuta folded; tatweel removed). The full-text index is built by the Quran database script and ships inside the read-only database, so search works from the first launch with no setup on the phone.

The spelling comes from QUL's Imlaei script (word by word), which writes the short alif as a superscript mark that normalisation drops, so ذَٰلِكَ is stored as ذلك and الرَّحْمَٰنِ as الرحمن. QUL's "Imlaei simple" export writes it as a full alif (ذالك, الرحمان) and would miss those words. Each word keeps its normalised spelling next to its glyph in the word table, so the matched words can be tinted. The index holds every word plus its form without the article (ال, وال, فال, بال, كال) when at least three letters remain, so رحم finds الرحمن while له does not find every الله. The normalisation rules live in one file, `core/model/src/main/resources/com/tawakkul/core/model/arabic-search-folding.txt`, read by both the database script and the app.

Size: the database grows from 4.5 MB to 6.7 MB on the phone, and the APK by 0.9 MB compressed.

## Considered Options

- Normalise the Uthmani text only: no extra data, but folding letters cannot recover words whose spelling differs, such as the dropped or added alifs.
- Build the index on the phone at first launch: a smaller download, but a slow first run on low-end phones and one more thing that can fail.

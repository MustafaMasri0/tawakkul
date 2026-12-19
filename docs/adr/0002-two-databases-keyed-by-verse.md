# Two databases: shipped Quran content and user data, linked by verse key

Quran content ships as a read-only prebuilt Room database; everything personal (bookmarks, highlights, notes, reading position, plans, adhkar progress) lives in a separate writable Room database. Every personal record points to a verse key (`surah:ayah`), never to a page, so content updates never touch user data and records stay correct in every mushaf edition. Only the user database and settings are in Android Auto Backup; user database migrations are hand-written and tested, with no destructive fallback.

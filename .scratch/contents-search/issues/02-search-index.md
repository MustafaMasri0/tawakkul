# Search text and index in the Quran database

Status: ready-for-agent
Spec: ../spec.md (slice 2; ADR 0009)
Blocked by: reader 01 (Quran database)

Extend the Quran database script to store QUL's simple (imla'i) spelling per verse, normalise it (diacritics and Quranic marks, hamza forms, alif maqsura, ta marbuta, tatweel), build the full-text index into the shipped database, and keep a mapping from each normalised word to its word id so matches can be tinted. Put the normaliser where both the script's output and runtime queries use the same rules.

Done when: normalisation tests and the reference queries (الصلاة, رحم, a two-word query) give their known counts, the size added is recorded in ADR 0009, and the no-comments skill has run.

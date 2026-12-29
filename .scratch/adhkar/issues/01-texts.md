# The texts

Status: ready-for-agent
Spec: ../spec.md (slice 1, stories 1–3; ADR 0014)
Blocked by: nothing

The script in `tools` that turns the two IslamHouse editions into the adhkar database, with stable ids, verse keys, hand-tagged counts, the four daily sets, chapters without a counter, and the search index. The source files, their terms and versions are kept beside the script. The reading side goes in `core:database` and `core:data`, and the credit in Settings › About. No screens. The source copies are in the project's files, `adhkar/sources/`.

Done when: the CI check matches every text to its source, a full read-through against the book is written down in the PR, and the no-comments skill has run.

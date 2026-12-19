# Search page: go to and Arabic search

Status: ready-for-agent
Spec: ../spec.md (slice 2, stories 21–43)
Blocked by: 01, 02

One Search page opened from the reader's search button and the Contents search bar, focused with the keyboard up. Go-to rows for `s:a`, `s a`, surah names (loose English, Arabic without diacritics), page, juz and bare numbers in both languages and digit styles, with the out-of-range state from the board. Arabic results from two letters: prefix match on every word, all words required, mushaf order, count, V1 page-font verse with matches tinted. Tapping opens the reader with highlight and Back chip. Keyboard search key opens the first result; Ctrl+F opens Search from the reader. "No verses match" state. TalkBack result labels.

Done when: go-to table tests, view model tests, screenshot tests and the search speed benchmark (about 100 ms on the low-end device) pass and the no-comments skill has run.

# Contents: Surahs, Juz and Page

Status: ready-for-agent
Spec: ../spec.md (slice 1, stories 1–20)
Blocked by: reader 01 (Quran database), reader 02 (reader top bar)

Contents as a full page opened from the reader's surah name: Surahs tab scrolled to the current surah with "Reading now · N pages left" and the progress line, Juz tab with rows that expand to their eight quarter-hizb markers, Page tab (−/+, slider 1–604, what's on the page, Go), Continue card only after a jump. Add the jump route (verse key + highlight flag) to `core:navigation`; surah and page jumps don't highlight, quarter-hizb jumps do. Leave room for the Saved chip (reader 03 fills it, whichever lands first builds the shell). English and Arabic, light and dark, TalkBack labels and juz expand/collapse actions.

Done when: view model and screenshot tests from the spec's slice 1 pass and the no-comments skill has run.

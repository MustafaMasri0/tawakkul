# Mushaf view on phone

Status: ready-for-agent
Spec: ../spec.md (slice 1, stories 1–32)
Blocked by: 01

Render V1 pages with surah headers, basmala, juz/hizb margin markers and page edges; mushaf-direction pager with prefetching; landscape vertical column; tap to toggle bars (immersive); slim top bar with surah name, juz/page, Aa (opens a sheet with page colour only for now), search, and the pages-left line; floating toolbar with the Tawakkul button and the live pill frame (split button beside the Tawakkul button taking one "what's live now" state; hidden while nothing is live, so later features only plug in a state); reopen on the saved reading position; jump-in highlight with the "Back to page N" chip; keep screen on and volume-key settings; TalkBack per verse.

Done when: screenshot tests for pages 1, 2, mid, 604 × light/sepia/night × AR/EN pass, view model tests pass with fakes, the page-turn benchmark runs in CI, and the no-comments skill has run.

# Adhan and alerts

Status: ready-for-agent
Spec: ../spec.md (slice 3, stories 20–30; ADR 0012)
Blocked by: 01

First, have Mustafa listen to al-Afasy's regular adhan and choose one of his two Fajr adhans, checking for the Fajr line and a complete ending, and settle where the app gets Ali Mulla's two edited files, which can't be in this repo. Then the scheduler, the one-time adhan question, each prayer's alerts page, voices with samples and downloads, Stop and the volume key, silent and Do Not Disturb, reminders, pausing the recitation, and the time zone notification. No adhan audio is committed.

Done when: scheduler and alert tests pass with the fake clock and ringer, the adhan rings in the emulator script, and the no-comments skill has run.

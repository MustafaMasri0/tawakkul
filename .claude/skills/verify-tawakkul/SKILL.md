---
name: verify-tawakkul
description: Launch the Tawakkul Android app on its own throwaway emulator, drive it by visible labels like a user, and capture proof. Use to check a change in the real app (reader, verse actions, Contents, Search, reading views, settings, tablet layout, Arabic), to reproduce a bug, or to take screenshots.
---

# Verify Tawakkul

One script builds the debug app, runs it on a headless emulator that belongs to this checkout, and drives it through the accessibility tree.
Read the matching file in [features/](features/README.md) before driving. Run everything from the repo root:

```bash
python .claude/skills/verify-tawakkul/scripts/verify.py <command>
```

Below, `verify` stands for that line. Every command exits 1 and prints `FAILED ...` when it does not work.

## Launch

```bash
verify launch                    # phone, 411 x 914 dp
verify launch --device tablet    # landscape, 1280 x 800 dp
```

It takes about a minute: build and emulator boot side by side, then install, open the app from its launcher intent, wait for the reader, run the doctor. Ready means seven `ok` lines and an `evidence:` path. The app starts with empty data on Al-Fatihah, page 1; the Quran and both translations ship in the APK, so nothing needs seeding, signing in or a network.

It needs the Android SDK (`ANDROID_HOME` or `local.properties`) with `platform-tools`, `emulator`, any `build-tools`, the platforms the app builds with, and `system-images/android-34/google_apis/x86_64`; also JDK 21, Python 3 and hardware acceleration.

If launch fails, read the log it names, run `verify stop`, then launch again. After changing app code, stop and launch again: the doctor fails on stale sources.

**Isolation:** one instance per checkout; a second launch is refused. Other worktrees can run their own at the same time, each on its own port from 5560 to 5584. The script never touches the AVDs in `~/.android/avd`. Do not drive an instance you did not launch.

## Doctor

`verify doctor` only reads. Run it first whenever something looks off. It checks that the emulator on our port is ours, it has booted, the installed app is the APK launch built, the sources have not changed since, the app is running and focused, and no crash was logged.

## Drive

| Command | Does |
| --- | --- |
| `see` | Lists every visible label with its bounds, `clickable`, `selected`, `disabled` |
| `tap LABEL`, `hold LABEL` | Taps or long-presses the middle of the node with that text, description or state |
| `wait LABEL`, `gone LABEL` | Waits up to 15 s (`--seconds N`) |
| `type TEXT` | Types into the focused field |
| `key KEYCODE_BACK` | Presses any Android key |
| `swipe X1 Y1 X2 Y2`, `pinch X Y FROM TO`, `at X Y` | Gestures in pixels, for what has no label |
| `restart` | Force-stops and reopens the app, then prints where the reader opened |
| `db user.db SQL` | Queries a copy of `user.db` (`bookmark`, `reading_position`, `recent_place`) or `device.db` (`recent_search`) |
| `adb ARGS...` | Runs adb against our emulator only |
| `proof NAME` | Saves `NAME.png` and `NAME.txt` (the `see` output) as evidence |

- A label matches exactly first, then as part of a longer one, in the front window first. If several match, the command fails and lists them: use a longer label or `--nth N`.
- Labels come from `res/values/strings.xml`. The app has no test tags.
- Commands wait for the screen to settle. Do not add sleeps.
- Arabic UI: `verify adb shell cmd locale set-app-locales com.tawakkul.tawakkul --locales ar`, then use the strings from `values-ar`. Dark: `verify adb shell cmd uimode night yes`. Large text: `verify adb shell settings put system font_scale 2.0`.

## Evidence

Everything goes to `captures/verify/<time>/`, which git ignores: the proofs, and `transcript.txt` with every driving command and its result. Never commit screenshots; share them in the conversation.

A proof needs:

- The real path: taps, keys and gestures. `db` and `adb` are for looking, or for system settings such as language, never for changing app data.
- The action and its result: `proof` before and after, not only the last screen.
- The side effect too: the row in `db`, or the same state after `restart`.
- Your own look at the PNG. The tree cannot show overlap, clipping, wrong glyphs or colours.

The debug build is not for judging speed; use the benchmarks. This emulator does not prove TalkBack itself or real-phone behaviour.

## Cleanup

`verify stop` kills the emulator it started, by process id after checking the command line, and deletes `captures/.verify/`. Evidence stays. Run it after failed runs too. It leaves the shared adb server and Gradle daemon running.

## Helpers

- `scripts/verify.py` is the command above; `verify.py --help` lists everything.
- `scripts/Driver.java` runs on the emulator. `launch` compiles and installs it; never call it directly.

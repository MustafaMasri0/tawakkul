# Tawakkul

Quran-first companion app for Android. Kotlin, Jetpack Compose, Material 3 Expressive, Arabic and English (RTL).

## Build

- `./gradlew assembleDebug`
- `./gradlew ktlintCheck detekt lint test assembleDebug` runs everything CI runs. `./gradlew ktlintFormat` fixes formatting.
- CI runs on every PR that changes more than docs, and after each merge, which refreshes the build cache PRs start from. The repo is public, so its minutes are free.
- The release build and the emulator script run weekly and on a feature's last PR: add the `feature-check` label (remove and re-add to repeat).
- Benchmarks run weekly, not on every PR. To run them on a PR, add the `benchmark` label (remove and re-add to repeat).
- Theme colors and type scales are generated from `design/tokens/color-type-tokens.json` by `python3 tools/generate_theme.py`. Edit the tokens, not the generated files.
- The adhkar database is built from `tools/adhkar_db/book.json` by `python3 tools/adhkar_db/build_adhkar_db.py`, which CI also runs to compare every text with the book. Never edit a text; see `tools/adhkar_db/README.md`.

## Structure

- `app`: activity, Navigation 3 host, wiring only.
- `feature:*`: one module per feature, depends only on `core:*`. Each exposes an `EntryProviderScope<NavKey>.xEntry(...)` function.
- `core:navigation`: every route key. `core:designsystem`: theme, fonts, the 4 custom components. `core:model`: pure Kotlin types such as `VerseKey`.
- `build-logic`: convention plugins (`tawakkul.android.application`, `.library`, `.compose`, `.feature`, `tawakkul.hilt`, `tawakkul.jvm.library`). Versions only in `gradle/libs.versions.toml`.

## Rules

- No hard-coded strings, colors, dimensions or text styles. Every string has English and Arabic.
- start/end, never left/right.
- Stock Material 3 components; custom ones only where the design system defines them. Use the material-3 skill for any Material work, design or code (if it isn't installed, follow https://github.com/hamen/material-3-skill).
- Screens follow the hi-fi board and the design decisions in `docs/design.md`. Ask before deviating.
- Stateless composables with `Modifier` as first optional parameter. One immutable `UiState` `StateFlow` per ViewModel.
- Fakes from `core:testing`, not mocking libraries.
- Almost no code comments. Run the no-comments skill after every implementation; where it isn't available, run the `comment-sicko` agent on the diff.

## Workflow

- Each feature is grilled with Mustafa from every angle it needs (UX/UI, data, logic, platform, quality), then written up with the to-spec skill under `.scratch/<feature>/`.
- One session and one PR per issue; independent issues can run in parallel. Set the issue's `Status:` as it moves.
- Code review: once per PR, and only if the PR changes app code. It runs in a separate session with the code-review skill, never in the session that wrote the code.
- Fix the reproduced findings that are crashes, lost data or bugs people would realistically meet, in the same PR, then merge once CI and any needed PC check pass. Open a GitHub issue for each of the rest. Never review the fixes or start a second review.
- A bug that was there before the PR also becomes a GitHub issue. Don't fix it in that PR or hold up the merge for it. Only crashes and lost data must be fixed before the feature's last PR.
- Every feature adds a few whole-app tests: open the app as a person would and go through its main flows, without an emulator. Change an old one only when its behaviour changes on purpose.
- What those tests can't prove, such as real audio, the notification or airplane mode, goes in a short emulator script in `benchmarks/.../checks/`. It runs on GitHub weekly and on a feature's last PR, with the `feature-check` label.
- `/verify-tawakkul` on Mustafa's PC is only for what neither can prove, such as how something looks or feels: once per feature, on its last PR, or for a small app fix. Never wait out real timers. If it finds a bug, fix it and recheck only that bug.
- Screenshots are for checking work only. Never commit them; share them in the conversation instead.
- Docs stay short and open with a two-line summary. Mustafa prefers brief over thorough.

## Agent skills

### Issue tracker

Specs and planned issues are local markdown files under `.scratch/<feature>/`. Bugs left for later are GitHub issues. See `docs/agents/issue-tracker.md`.

### Design

Board links and design decisions: `docs/design.md`. Feature scope: `docs/scope.pdf`.

### Domain docs

Single-context: `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

# Tawakkul

Quran-first companion app for Android. Kotlin, Jetpack Compose, Material 3 Expressive, Arabic and English (RTL).

## Build

- `./gradlew assembleDebug`
- `./gradlew ktlintCheck detekt lint test` runs everything CI runs except the release build. `./gradlew ktlintFormat` fixes formatting.
- CI runs on every PR that changes more than docs, and weekly on `main`. It doesn't run after a merge.
- Benchmarks run weekly, not on every PR. To run them on a PR, add the `benchmark` label (remove and re-add to repeat).
- Theme colors and type scales are generated from `design/tokens/color-type-tokens.json` by `python3 tools/generate_theme.py`. Edit the tokens, not the generated files.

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
- Fix the findings that were reproduced, in the same PR, then merge once CI and any needed PC check pass. Never review the fixes or start a second review.
- If a review finds a bug that was there before the PR, write it down as its own issue. Don't fix it in that PR or hold up the merge for it. Only crashes and lost data must be fixed before the feature's last PR; other old bugs wait in the issue list and don't hold up a feature.
- `/verify-tawakkul` on Mustafa's PC: only for a feature's last PR, once for the whole feature; a small app fix that tests can't prove; or a PR that later PRs build on and tests can't prove. If it finds a bug, fix it and recheck only that bug.
- Screenshots are for checking work only. Never commit them; share them in the conversation instead.
- Docs stay short and open with a two-line summary. Mustafa prefers brief over thorough.

## Agent skills

### Issue tracker

Specs and issues are local markdown files under `.scratch/<feature>/`. See `docs/agents/issue-tracker.md`.

### Design

Board links and design decisions: `docs/design.md`. Feature scope: `docs/scope.pdf`.

### Domain docs

Single-context: `GLOSSARY.md` and `docs/adr/` at the repo root. See `docs/agents/domain.md`.

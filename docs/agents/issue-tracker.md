# Issue tracker: Local Markdown

Issues and specs for this repo live as markdown files in `.scratch/`. There is no GitHub Issues tracker: this is a one-developer project.

## Conventions

- One feature per directory: `.scratch/<feature-slug>/`
- The spec is `.scratch/<feature-slug>/spec.md`. It starts with a two-line summary, before the template sections.
- Implementation issues are one file per ticket at `.scratch/<feature-slug>/issues/<NN>-<slug>.md`, numbered from `01`, never a single combined tickets file
- State is recorded as a `Status:` line near the top of each issue file
- Comments and conversation history append to the bottom of the file under a `## Comments` heading

## Status values

| Status            | Meaning                                         |
| ----------------- | ----------------------------------------------- |
| `needs-triage`    | Needs evaluating before work starts             |
| `needs-info`      | Waiting on Mustafa for more information         |
| `ready-for-agent` | Fully specified, ready for an implementation thread |
| `ready-for-human` | Needs Mustafa to do it                          |
| `in-progress`     | Being worked on                                 |
| `done`            | Merged                                          |
| `wontfix`         | Will not be actioned                            |

When a skill says to apply a triage label, set the `Status:` line to the matching value.

## When a skill says "publish to the issue tracker"

Create a new file under `.scratch/<feature-slug>/` (creating the directory if needed).

## When a skill says "fetch the relevant ticket"

Read the file at the referenced path. The user will normally pass the path or the issue number directly.

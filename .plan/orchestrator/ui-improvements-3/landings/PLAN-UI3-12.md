# Landing Analysis: PLAN-UI3-12 — System, cleanup, the list of reports, and the process designer

epic: ui-improvements-3
workstream: WS-05
pr: #1075 (`106ca256c`, 49 files), #1080 (`86a261336`, 59 files), #1083 (`556f0a2a7`, 90 files), #1085 (`0ef3852b4`, 24 files), 2026-12-31

> Landing record, analysed 2026-12-31 from the landing message and two read-only leaves (deliverables 1 to 3 and 8; 4 to 6, 9 and 10; each with its part of 7). Nothing was built or run. Read at `a32afaee2`, core at `1716a14e9`. Points marked CHECKED were re-read by the orchestrator.

## Verdict

All ten deliverables are shipped as the plan describes them. **Eleven majors remain**, and most have one cause: the mock takes forms of the web app's own, so tests are green on what the contract does not have. Against today's screens nothing got worse; most of these places are older than the plan.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — System | shipped, holds |
| D2 — stop, restart, withdraw | shipped; "now" never reaches the runtime, on a route the contract does not have |
| D3 — cleanup | shipped; the paged kept list, the job's states and another client's decision are not honoured |
| D4 — reports | shipped, holds |
| D5, D6 — designer | placing holds against the mock; removing does not; the frontmatter is not core's |
| D7 — code audit | the ones read hold; WC-170 is not repaired and not named |
| D8 — a short disk, a refused kit item | shipped against the mock, on members only it serves |
| D9 — a marking taken back | shipped, holds |
| D10 — consents to updates | shipped, holds |

## State of the pull requests

- Provider, read 2026-12-31: 45 review threads, 0 unresolved. The five workflows on `main` at `0ef3852b4` are green.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`. Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major:** the designer neither reads nor writes core's frontmatter; _Add_ damages a valid unit (CHECKED in both parsers) | `frontmatter.ts:178`, `UnitFrontmatterReader.java:323` | PLAN-UI3-37, 1 |
| **Major:** a failed removal reads "Removed" (CHECKED); offered without a copy (CHECKED); without a digest (CHECKED) | `ProcessDesigner.svelte:2688, 2045`, `client.ts:4277` | PLAN-UI3-37, 2 |
| **Major:** renaming an entry loses its description (CHECKED); the retry of _Mark all shown read_ marks another set (CHECKED) | `ProcessDesigner.svelte:1491`, `ReportsView.svelte:1305` | PLAN-UI3-37, 3 |
| **Major:** stop and restart on a route and in a form the contract does not have, "now" is a drain (CHECKED); _Stop now_ on a restart's drain is refused (CHECKED in the client) | `client.ts:4546`, `+layout.svelte:219` | PLAN-UI3-37, 4 |
| **Major:** the kept list is read without its pages (CHECKED), the job's state is dropped (CHECKED), "Deleted" also where another client ignored the job (CHECKED) | `CleanupView.svelte:960, 786`, `client.ts:2723` | PLAN-UI3-37, 5 |
| Minors beside them | see the spec | PLAN-UI3-37, 2 to 5 |
| A unit of more than twelve steps does not open as _Outline_ | `storage.ts:70` | PLAN-UI3-24, 2 (stood there) |

Without a plan: `designer.blocks.reloaded` is never shown; WC-170 (own `.card` and `.metrics-list` in `SystemView`) goes with PLAN-UI3-23.

## What the message says that is not so

- "D2 met", "D3 met", "D1 to D6 met": against the mock only; the twelve steps are missing without a word.
- "The designer's stamp makes a unit invalid": it does nothing on a unit of core's form; units of the designer's own form are invalid before it.
- "WC-023 not true at today's code": it was, and #1080 repaired it.
- The asks leave out the stop's route and body, the pages of the kept list, `{all: true}` and the job's states. They need no ask: the contract has them.

## Decided here

- `ATTENTION_KINDS`, a list kept by hand, stays (80): the operator decided a like case that way in PLAN-UI3-27, and the reviewer names no mismatch.

## What the message leaves to others

- Asks to core and the daemon, not filed: its section, in the watch on asks.
- A test failed once each without a cause: `reports.spec.js:362`, `ProjectCommandTest.projectSetupWorkingStateEndsAtClosedInput`. Trigger: again.

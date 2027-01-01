# Landing Analysis: PLAN-UI3-7 — The page of a plan: its state, its process, its holds and its acts

epic: ui-improvements-3
workstream: WS-05
pr: #1091 (`21236bb06`, 73 files), 2027-01-01

> Landing record, analysed 2027-01-01 from the landing message and two read-only leaves (deliverables 1 to 3; 4 to 6 and the mock). Nothing was built or run. Points marked CHECKED were read again by the orchestrator at `21236bb06`.

## Verdict

The message says that all six deliverables are met. **None is met whole.** The small findings are mostly repaired, but **the route, which gives deliverable 2 its name, is not built** and the head still gives a wrong time. **Six majors** are open, one of them new with this pull request. What is left is PLAN-UI3-37, deliverable 6, and PLAN-UI3-39.

| Deliverable (spec) | Met | Partly or not met |
|---|---|---|
| D1 — every step has an address | WR2-305, ids with a slash | _Jump to now_ opens a level, and stands on an ended plan |
| D2 — the route | WR2-081 (by CSS only), 303, 304, 367, 306, 088 | **the route itself (major)**, where the page opens, WR2-307 |
| D3 — the head and the words | WR2-076, 101, 129, 315, 074, 085, 377, 320 (rows), 089 (as far as served) | **the time of the state (major)**, WR2-008, 084, 320 (head of a task) |
| D4 — waits and holds | WR2-121, 122, 141, 378, 321 | WR2-123, 142 |
| D5 — pause, end, settings | WR2-082, 130, 277 | WR2-124 to 128, 133, 134, 266, 323, 381 |
| D6 — the list beside the plan | WR2-080 | WR2-086 (an epic outside the list) |

## State of the pull request

- Read 2027-01-01: 36 review threads, 0 unresolved. The runs on `main` at `21236bb06` and `ef42d9679` are green.
- `inbox landing-check`: `complete: false`, `total_tokens` and `plugin_version` are unknown. Sonar: 0 open new findings by the message; not read again.
- The spec asks for `test-first` and a test for each finding; the run reports `mutation-after` and one test for each deliverable.

## Findings

| Finding | File | Goes to |
|---|---|---|
| **Major:** no part of `plan-route.adoc` is built in the web app (CHECKED: no code or key for it) | `PlanView.svelte:2630-2690` | PLAN-UI3-39, 1 |
| **Major, older:** the time of the state is the plan's whole duration (CHECKED) | `PlanView.svelte:834-848` | PLAN-UI3-39, 2 |
| **Major, older, now lasting:** ending a plan from its hold is announced as "goes on" (CHECKED) | `WorkControlPanel.svelte:1063` | PLAN-UI3-37, 6 |
| **Major, new:** after an act the focus can land on _Next plan_ of the epic beside it (CHECKED) | `WorkControlPanel.svelte:457` | PLAN-UI3-37, 6 |
| **Major, older:** a refused act on a hold loses the typed reason (CHECKED) | `HoldResolutionModal.svelte:136` | PLAN-UI3-37, 6 |
| **Major, against the contract:** the title of a hold is the raw code of its cause (CHECKED, also in core's text) | `HoldResolutionModal.svelte:164` | PLAN-UI3-37, 6 |
| The unit of a step (WR2-084) | `pm-api`, `client.ts`, mock | PLAN-UI3-24, 7 |
| Minors and the findings not met | see the specs | PLAN-UI3-37, 6 and PLAN-UI3-39 |

## What the message says that is not so

- "All six deliverables are met", and "every finding is repaired except the two" in the pull request.
- "`ProcessNode` has no unit/level member; ask API/engine": the contract (`02-local-api-resources.adoc:81`) and core's `ProcessNode` have both; they are missing in our own `pm-api`, client and mock.
- "Ask daemon for `as_of`" on holds: `since` and `last_change` are instants, the page has a clock.

## Asks that are true, not filed

- `started_plan` and `time.now.waits` are in our mock only (`started_plan` is in neither sibling repository); a recommended answer of the builder check was not found in the contract.

## What later plans must know

- A landing that lists findings can hide that the _What_ of a deliverable was not built: the specs say since today that the _What_ counts.

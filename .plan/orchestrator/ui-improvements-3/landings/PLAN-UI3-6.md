# Landing Analysis: PLAN-UI3-6 — Narrow windows and the controls every page uses

epic: ui-improvements-3
workstream: WS-05
pr: #1016 (merge commit `516f0cba5`, 73 files) and #1017 (merge commit `09e6b7ab8`, 75 files), both 2026-12-28; afterwards the repair #1019 (merge commit `649f464e9`, 1 file, the same day)

> Landing record, analysed 2026-12-28 from the descriptions of both pull requests and two read-only leaves, one for each. Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `09e6b7ab8`.

## Verdict

The blocker WR2-001 is repaired on the pages of a plan, a task, an epic and Running work. No new blocker. **One major is left of it:** an object opened in place beside a plan still squeezes the plan.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — shared columns | shipped; WR2-077 in part (the phone's bottom bar), the in-place object left out |
| D2 — rows and paths | shipped; WR2-337 and WR2-347 in part |
| D3 — buttons, menus, tabs | shipped; WR2-265 in part; "no ring on a heading the app focuses" not built |
| D4 — a grey act says why | shipped |
| D5 — search and filters | shipped |
| D6 — one table of tones | shipped; settles WC-009 of the code audit too |

## The repair #1019 and the message

- After #1017 the Theme Readability Audit on `main` was cancelled at its time limit: three tests expected plans on the bare `/overview` at 375 and 320 px, where the list now stands alone. They choose a project first, and the list alone is audited too. Read by the orchestrator (tests only, one file): correct. All five runs on `649f464e9` are green (CHECKED). The audit runs on `main` only; the staged web specs now ask for a local run.
- The message arrived after this record. It counts 4 of 6 deliverables as met and names the same two gaps: the object in place (PLAN-UI3-7) and the ring on a focused heading (PLAN-UI3-5). It corrects the sentence of #1017 on 480 px itself.
- It knows no open part of WR2-077, 337 and 347. The parts named below were read in the code and stay with their plans, which look again.
- `inbox landing-check`: `complete: false`, `total_tokens` is `unknown`.
- Asks to core, not filed: a title for the epic's resource (WR2-051), and a key for the reason of a refused act.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| Major, older, not named in the PR: the object in place takes `min(560px, 45vw)` and does not shrink; the plan keeps about 330 px at 1024 (rule CHECKED, widths calculated) | `PlanView.svelte:3736-3745` | PLAN-UI3-7 |
| Minor: two nested scrollbars on a long project page (rule CHECKED) | `ProjectExplorerView.svelte:2355-2361` | PLAN-UI3-11 |
| Minor: a notice of a row's act stands at the bottom edge of the window | `OverviewView.svelte:1878` | PLAN-UI3-8 |
| Minor: the phone's _Running work_ opens the remembered project, Back leaves the lens; the document contradicts itself | `rememberedPlace.ts:235`, `navigation.adoc:225` | PLAN-UI3-8 |
| Minor: printing gives the visible part only | `AppShell.svelte:140-143` | PLAN-UI3-5 |
| Minor: bracket keys never fire on a German Mac (older; WC-002, major there) | `shortcuts.ts` `modifiersMatch` | PLAN-UI3-5 |
| Minor: archive dialog says one thing twice; English reasons of the runtime now visible at rest; a reason that flickers while an epic is read | `WorkControlPanel.svelte:253,1296`, `byState.ts` | PLAN-UI3-7 |
| Polish and sentences of the documents | listed in the deliverable of the audit | PLAN-UI3-5, -7, -8, -10, -11 |

## What later plans must know

- `main#main-content` scrolls, not the document; no `100vh` inside a view; `--view-band-block-size` is gone.
- `Button` prints its `disabledReason` beside itself; `showReason={false}` where the sentence already stands.
- New shared parts: `PathText`, `scrollEdges`, `stateTone`, `openedHeading.ts`, `ActMenu align`, `TriagePage` with `onMeasure`, `side` and `ownUp`.
- Copied by `cui-workflow` and changed: `Button` (WR2-116, 348, 111, 112), `StatusLabel` (WR2-288), the tokens (WR2-264, 087).

## Claims of the descriptions

- Not true: "the object never below 480 px" for an object in place; "each finding has a test that failed before" for WR2-347 and WR2-348, which only match the style sheet (the text of #1016 says so itself).
- Not provable by reading: the numbers of the test runs.
- Confirmed: 5 and 10 review threads, none open; no reviewer saw `d7772f7f9` and `33074779e` as a whole, the leaf read both and found one minor in the second.

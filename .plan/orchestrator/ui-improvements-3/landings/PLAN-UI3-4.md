# Landing Analysis: PLAN-UI3-4 — The time of a plan on the wire, its words, and a mock that tells the truth

epic: ui-improvements-3
workstream: WS-04
pr: #1046 (`5ca9a2e22`, 67 files), #1065 (`154afbec9`, 66 files), #1070 (`556863a07`, 38 files), 2026-12-30

> Landing record, analysed 2026-12-30 from the landing message and two read-only leaves (parts 1 and 3; part 2). Nothing was built or run. Points marked CHECKED were re-read by the orchestrator at `0488d4c84`.

## Verdict

All seven deliverables are shipped, with the addition the mailbox brought (`unmeasured`). No blocker. **Two majors remain**, both in what the clients make of an answer: the notice of what gave way in a task's activity counts too few, and the web app takes an undecided item without `disposition` for a decided one. No screen shows the new time yet: that is PLAN-UI3-8 and -17, as planned.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — the records of the time | shipped; unknown values stay text, each with a test |
| D2 — the words, once for both clients | shipped; one table of 44 cases drives Java and TypeScript; "angehalten" is left to PLAN-UI3-22 |
| D3 — why a step was left out | shipped, all thirteen |
| D4 — a title, and the disposition of an item | shipped; the web app does not read an absent disposition as open |
| D5 — a task's activity page by page | shipped; no lost or doubled entry was found; the count of the gap is wrong |
| D6 — the mock and the test helper | shipped; an incomplete event is refused in part of the ways only |
| D7 — usage limit and changes by commit | shipped: records, routes, words |

## State of the pull requests

- Provider, read 2026-12-30: 16 review threads, 0 unresolved. Commits after CodeRabbit's last review are named in the message; by the standing rule that is enough.
- The runs on `main` at all three merge commits are green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`.
- Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major:** `plan.activity.gap` counts the positions before the first entry only; core drops the oldest texts and keeps the server's entries, so the holes lie between entries (CHECKED) | `ActivityPages.java:109-113`, `PlanView.svelte:2268-2272`, `plan-view.adoc:217` | PLAN-UI3-28, 3 |
| **Major:** an item without `disposition`, or with `null`, is open in Java and not in the web app: no open item, a raw key as its label (CHECKED; whether a runtime leaves it out is not known) | `FindingsReviewModal.svelte:143,286`, `reviewProposal.ts:49` | PLAN-UI3-29, 1 |
| Minor: an incomplete event is refused at the load of kinds with a reader only, not in a broadcast | `ScenarioLoader.java:1391`, `MockRuntimeEngine.java:10452-10491` | PLAN-UI3-36, 2 |
| Minor: last page without a cursor dropped; the mock's reconnect answers `reset`; an old head beside new commits; stale sentences; missing tests | see the spec | PLAN-UI3-28, 3 |
| Minor: a refused further page says nothing in the full screen; the stream reconnects at the first position | `OverviewFullScreenApp.java:2319,3797,3965` | PLAN-UI3-32 |
| Minor: an unknown activity with an unknown group gives a raw key; untyped `wait` in the event; `time-places.adoc` without `unmeasured`; the reasons of `unrecorded.hold` | `StateSentence.java:97`, `stateSentence.ts:143` | PLAN-UI3-8 |

One leaf rated the order of the sentence a major: a recorded wait speaks although the row says `unmeasured` (CHECKED). It is no defect: `time.adoc` (_A wait nobody recorded_) says an open wait speaks before it, and the sentence shown is true. The rule _Which wait speaks_ gets the exception (PLAN-UI3-8). An unknown prune reason reads "unknown" in the web app and the runtime's own text in the terminal: left as it is.

## What the message says that is not so

- `time-places.adoc:281` does not say "waiting on runtime emission" any more; part 1 removed it.
- "The gap in an activity is derived from `seq`": only the one at the start is.
- Its premise check holds against our spec: the branch coverage of `pm-api` was 0.8248, not 0.72 (from the message; not measured again).

## What the message leaves to others

- Asks to core and the daemon, not filed: the six of its section, in the watch on asks. Added by the analysis: the wire form of a review item's `disposition` (words, or the object with `kind` of core's record).
- Remarks on the runbook (a formatter that reindents a module, a browser suite that fails elsewhere on each run under load, the count of files after review rounds): its session has a branch of its own for them, `chore/land-spec-lessons-ui3-4`.

## Residue

The worktree and branch of the plan are gone; `land-spec-lessons-ui3-4` is the one for the runbook's lessons.

## What later plans must know

- Nothing calls `StateSentence.of` or `stateSentenceOf` yet; `client.ts` reads neither `wait` nor `state_entered_at` nor `unmeasured` of a row.
- No bundled scenario serves a condition hold, and none was seen to serve `unmeasured.nodes[]`.
- `StateSentence.of` stands at the limit of Sonar's complexity (15): one more branch needs a method of its own.
- A record's second constructor with a wrapped parameter list made the formatter reindent some 250 files: one parameter a line, `) {` on its own.

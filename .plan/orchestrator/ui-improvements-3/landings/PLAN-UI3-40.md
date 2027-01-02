# Landing Analysis: PLAN-UI3-40 — No way out of a form loses typed text

epic: ui-improvements-3
workstream: WS-05
pr: #1101 (`65bc43d16`, 65 files, 2027-01-02)

> Landing record, analysed 2027-01-02 from the landing message and a read-only leaf. Nothing was built or run. Points marked CHECKED were read again by the orchestrator at `65bc43d16`.

## Verdict

All three deliverables are built, and the six majors of PLAN-UI3-31 are gone. No major. The minors are PLAN-UI3-35, deliverable 6.

| Deliverable (spec) | Met | Left |
|---|---|---|
| D1 — every way out asks | the entry a load opened on, text at ② after _Back_, _Agree_ with a typed instruction | – |
| D2 — the identity | stale values, the false question, what another client recorded is shown | a run that is finished drops the typed words |
| D3 — _Reassign them_ | opens the roles; the step bar follows the run's lines | – |

## State of the pull request

- Read 2027-01-02: no unresolved thread, 1 finding in a review body, handled. The five runs on `main` at `65bc43d16` are green. Sonar: 0 open new findings by the message; not read again.
- `inbox landing-check`: `complete: false`, `total_tokens` is unknown.

## Findings

| Finding | File | Goes to |
|---|---|---|
| A finished run drops a typed, overtaken identity (CHECKED) | `ProjectOnboardingView.svelte:673` | PLAN-UI3-35, 6 |
| The card's row of the mark is always there and never has the recorded one (CHECKED) | `ProjectOnboardingView.svelte:697` | PLAN-UI3-35, 6 |
| A router navigation may misnumber an entry (not shown by reading); `RoleAnswers` says `changed` | `history.ts:147`, `RoleAnswers.java:231` | PLAN-UI3-35, 6 |
| `waitsWithoutALimit` races its own server (CHECKED) | `UnixSocketHttpClientTest.java:240` | PLAN-UI3-32, 4 |

## What later plans must know

- A runtime takes the id it proposed (core, `01-planning-phases-1-2.adoc:272,313,315`): the question open since PLAN-UI3-31 is answered.
- History is written through `writeAddress` and `markCurrentEntry(url, base?)` only, and keeps `pmPosition`; `APP_INDEX`, `indexOfState` and `currentHistoryIndex` are gone. `canLeave('step')` asks over the whole `dirty`.
- After an enrolment there is no way back: core serves none (Watch).

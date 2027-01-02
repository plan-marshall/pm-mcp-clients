# Landing Analysis: PLAN-UI3-16 — The overview, and the page of a plan

epic: ui-improvements-3
workstream: WS-06
pr: #1094 (`ef42d9679`, 88 files, 2027-01-01) and #1100 (`842d80d1e`, 90 files, 2027-01-02)

> Landing record, analysed 2027-01-02 from the landing message and two read-only leaves, one for each pull request. Nothing was built or run. Points marked CHECKED were read again by the orchestrator at `65bc43d16`.

## Verdict

The overview and the page of a plan are built as designed, the route with its fold table among it. **Two majors**, both new, both small; they and the minors are PLAN-UI3-32, deliverable 5.

| Deliverable (spec) | Met | Left |
|---|---|---|
| D1 — looking starts no runtime | `readingRuntime()` for every repeated read, with ten seconds as its limit | the mock's loader accepts a malformed time of a plan or an epic |
| D2 — rows, bands and the filter | headings and messages are no rows to select, one order of the needs in overview and console | the explorer's empty message; held or waiting plans no need names |
| D3 — what needs you is read and acted on | each row runs the command it prints | the prompt after a view (major); cause and way out of a refusal |
| D4 — head and route | `PlanHead`, `PlanRoute`, `RouteNode`, the table `route-folds.json` | the head cuts the time (major); the passes of a round (CR2-112) |
| D5 — an ended plan | how it ended, by words that CR2-053 asked | – |
| D6 — task and change details | `WorkerActivityLevel`, `ChangesLevel` with path and answer | – |

## State of the pull requests

- Read 2027-01-02: no unresolved thread; the runs on `main` at `842d80d1e` are green. Sonar: 0 open new findings by the message; not read again.
- `inbox landing-check`: `complete: false`, `total_tokens` is unknown.

## Findings

| Finding | File | Goes to |
|---|---|---|
| **Major, new:** sentence and time give way to the command on the right, against `time.adoc:174,306` (CHECKED) | `TuiLayout.java:626` | PLAN-UI3-32, 5 |
| **Major, new:** `q` in a view opened from a need ends on "Press any key" with nothing printed (CHECKED) | `OverviewFullScreenApp.java:1870` | PLAN-UI3-32, 5 |
| The timeline is served, and the rounds are not drawn from it (CHECKED) | `plan-route.adoc#rounds` | PLAN-UI3-32, 5; web app: PLAN-UI3-39 |
| The epic's head shows its id; the key `w`, `plan --time` | `EpicViewLevel` | PLAN-UI3-17 |
| Unstable: `needsCommandCarriesRoles` (real clock), `ctrlCStillInterrupts` (Java 27) | tests | PLAN-UI3-32, 4 |
| Minors | see the spec | PLAN-UI3-32, 5 |

## What the message says that is not so

- "Nothing serves" the entries of CR2-112: `GET /plans/{id}/timeline` does, and the mock has them. It is ours to build, no ask.
- CR2-068 was "already repaired": #1094 has code and a test for it.
- "A hold's time is never a decision's": `time.adoc` and `PlanHead.java:197` say otherwise.
- `process.ended` with `outcome`, `reason` and `ended_at` stands in no resource of the contract; the message does not name it as an ask. It is in the Watch.

## What later plans must know

- `TuiRow` has a kind: `TuiRow.message` for an empty or failed list, `TuiRow.heading` for headings; the selection skips both.
- `suspendFor` takes a supplier that says whether something was printed. A verb that opens a view must not use the printing way.
- The route holds rules the table does not have; PLAN-UI3-39 lists them.
- Line numbers in `PlanCommand` before #1100 are worthless: the page lives in `planview/`.

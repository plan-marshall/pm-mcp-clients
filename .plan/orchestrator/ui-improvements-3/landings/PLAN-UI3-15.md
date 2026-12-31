# Landing Analysis: PLAN-UI3-15 — Printed output holds together, and a refusal says what to do

epic: ui-improvements-3
workstream: WS-06
pr: #1053 (`065765cab`), #1056 (`d0d991e57`), #1058 (`bd937c394`), #1069 (`3666a402b`), #1076 (`f57dc9971`), #1078 (`6322fe201`), #1082 (`127662c3f`), #1084 (`1886a0b19`), #1087 (`a32afaee2`), 2026-12-29 to 2026-12-31; 280 files, each part below 90

> Landing record, analysed 2026-12-31 from the landing message and two read-only leaves (deliverables 1, 3, 6, 8; 2, 4, 5; each with its part of 7). Nothing was built or run. Read at `a32afaee2`, the daemon at `96abd43`. Points marked CHECKED were re-read by the orchestrator.

## Verdict

All eight deliverables are shipped, and the nine squash merges lost no key and no test. No text was found cut or lost. **Six majors remain**; three of them are older than the plan.

| Deliverable (spec) | Verdict |
|---|---|
| D1 — one writer | shipped; console commands without an option are still torn at 80 columns |
| D2 — pairing, addresses, web verbs | shipped; opening one listener also speaks for the other |
| D3 — status, system, reports, trees | shipped; the watch prints without news, an unknown count reads 0 |
| D4 — refusals and exit codes | shipped; some suggested commands lack `pm-operator` |
| D5 — runtime verbs | shipped, holds against the mock |
| D6 — help, results, weight | shipped; the help names lists that show no id |
| D7 — code audit | the ones read hold; not repaired as the message says, and half of CC-073 |
| D8 — leftovers of PLAN-UI3-14 | shipped, all six |

## State of the pull requests

- Provider, read 2026-12-31: 97 review threads, 0 unresolved. The five workflows on `main` at `a32afaee2` are green.
- `inbox landing-check`: `complete: false`, only `total_tokens` is `unknown`. Sonar: 0 open new findings by the message; not read again.

## Findings

| Finding | File:line | Goes to |
|---|---|---|
| **Major:** `web enable`, `web open` and a start of the console send `lan: false` (CHECKED; the daemon answers 409, the mock closes) | `WebCommand.java:160`, `EntryFlow.java:810` | PLAN-UI3-34, 4 |
| **Major:** the start of the console prints "Web access on" after a refusal (CHECKED) | `EntryFlow.java:786` | PLAN-UI3-34, 2 (CC-035, stood there) |
| **Major, against the contract:** routes of the listeners and the devices (CHECKED) | `WebCommand.java:542, 577` | PLAN-UI3-35, 4 (listeners stood there; the devices added) |
| **Major:** commands torn, in the recorded transcript (CHECKED) | `PrintedLines.java:231`, `status.transcript:5` | PLAN-UI3-34, 5 |
| **Major:** `status --watch` prints an unchanged tree (CHECKED) | `PrintedWatch.java:142` | PLAN-UI3-34, 5 |
| **Major:** the help sends to lists without ids (CHECKED in the texts) | `operator.en.properties:1244` | PLAN-UI3-34, 6 |
| Minors beside them | see the spec | PLAN-UI3-34, 4 and 5 |
| German help: 48 sub-verbs without a German description, and a guard that does not look | `GermanHelpTest` | PLAN-UI3-22, 1 |
| `plan --time` and `plan --watch` are promised and not built | `16-plan-view.adoc` | PLAN-UI3-17, 2 and PLAN-UI3-32, 2 (stood there) |

## The message's open questions, decided by the orchestrator

- `plan --watch` is built as the design says (80; CC-005 in PLAN-UI3-32). Cleanup durations: one retry stays (75). A consent's kind: 1 for unknown or ambiguous, 2 for blank stays (80).
- `plan settings --set` with `--remove` is refused already, and `runtime start` names the day already: nothing to do.
- `credentials migrate` gets `--consent` (75); a missing `web.open` is unknown (80); `web disable` without an answer is no success (85); a count of 0 revoked devices is printed (85). All in PLAN-UI3-34, 4.

## What the message says that is not so

- "One writer … done" and "Refusals … done": see the majors and the suggested commands.
- The members of the answer to `PUT /api/v1/web` need no ask: the daemon serves `enabled`, `lan`, `port` and `open`. The route is what differs.
- The residue on German help counts options only.

## What the message leaves to others

- Asks to core and the daemon, not filed: its section, in the watch on asks.
- The job `integration-tests / test` ends after 20 minutes and takes 12 to 18; the merge queue dropped a green part for it. Told to the operator, no plan.
- Remarks on the runbook belong to plan-marshall: its section _What the runbook missed_.

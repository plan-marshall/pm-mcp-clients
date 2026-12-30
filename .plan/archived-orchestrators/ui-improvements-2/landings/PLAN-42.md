# Landing Analysis: PLAN-42 — Second full visual review of the terminal client

epic: ui-improvements-2
workstream: WS-08
pr: #994 (merge commit `6801f0507`, 7 files, +11268 −0), merged through the merge queue 2026-12-27

> Landing record, analysed 2026-12-27 (the operator: "analyze, cleanup, condense, land") from the pull request, the report, its pictures, the message `rb-42-second-cli-review-001` and one read-only leaf that recounted the report and compared a sample with pictures and code at `1545b9b91`. Points marked CHECKED were re-read by the orchestrator.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence (leaf) |
|--------------------|---------|----------|
| D1 — the walk list | shipped-as-specified | 640 rows, commit `3487d41c4` |
| D2 — the screenshots | shipped-as-specified | 29,474 files, manifest and folder equal both ways |
| D3 — six dimensions | shipped-as-specified | 640 rows with six scores and evidence |
| D4 — the client used | shipped, gaps named | not tried: `Ctrl+Z`, the runtime coming back, a resize in the epic, the reports and the system view |
| D5 — old findings, second look | shipped-as-specified | 293 of 293 TE ids; 42 of 42 majors "reproduced twice" |
| D6 — the report | shipped-as-specified | 403 ids, 399 in clusters, 4 without a plan |

**Verdict:** the report can be planned from. 403 findings: 0 blocker, 42 major, 290 minor, 71 polish. On `main` today 39 majors are open, one in part (CR2-042); CR2-013 and CR2-034 are settled by #979 and CR2-040 by #980. For the majors outside the sample this rests on diffs and commit texts.

## What the planning must know

1. **Repair first** (CHECKED in the code): acts run or are recorded without the operator having chosen them. `epic cancel` ends the epic and its plans at once, with the reason "Cancelled by operator" where none was given (CR2-017, `EpicCommand.java:1064`); an option number that does not exist is sent as the answer (CR2-011, `AnswerCommand.java:654`); values that do not exist are printed with a check mark (CR2-024, `ConfigAspectRun.java:264`); CR2-005 and CR2-021 belong here.
2. **Settled by PLAN-39 and not marked in the report:** CR2-155 and CR2-141; CR2-138 and CR2-154 perhaps in part. Read the minors on decisions and reviews again before a spec is written.
3. **CR2-021 and CR2-022 have one cause:** the client reads counts from the answer for a single project, where the mock serves lists. The contract says which is right; settle that first. CR2-010 is the same kind.
4. **PLAN-43 comes before the plan and epic views** (cluster 3): it replaces the head and the route, so today's head is not repaired first.
5. **Clusters follow the old cap of six deliverables.** Join them by files: 2, 3 and 4 share the overview, plan and epic views; 1 and 5 `AnswerCommand`; 1 and 6 the settings run; 8 and 11 cut across everything and run alone or last.
6. The review names no code, and its line numbers of the design are those of `3487d41c4`. The mock takes any value, so what a real runtime would refuse is unknown.
7. Not in the report: PLAN-27's major, the overview that can start a stopped runtime.

## The eight questions of the report

| # | Question | State |
|---|----------|-------|
| 1 | does "hold" also mean the operator's pause | open |
| 2 | "release" for lifting a hold and for giving up a project | open |
| 3 | "waits" for paused plans and for what needs the operator | open; PLAN-43 keeps `! what waits`, so look at it first |
| 4 | "phase init" or "init" | answered: `init` (`texts-and-languages.adoc:162`, CHECKED) |
| 5 | which open verbs the terminal gets | the timeline is answered (PLAN-43 G), waivers go through `answer` by the design; open: `kit` and the export of the log of decisions |
| 6 | `Enter` at a proposal of the chat | answered: it accepts a proposal that was seen (`19-actions.adoc:495`, CHECKED); the leaf finds line 491 in conflict with it |
| 7 | an open view when the window gets too small | open |
| 8 | who writes the words the runtime serves | the same as question 2 of the web review |

## Metrics and Anomalies

- Tokens: `unknown`. Model `claude-opus-5-6`. The permission check refused eight shell calls; the message lists them and what the operator allowed instead.

## Routing and Merge Behavior

- Label `skip-bot-review`, as specified; no thread. Every workflow of the merge commit is green (CHECKED). Sonar does not run for documents.

## Follow-Ups

- Everything goes to `ui-improvements-3`; nothing is staged here (the operator, 2026-12-26).

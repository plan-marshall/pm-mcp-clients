# Landing Analysis: PLAN-41 — Second full visual review of the web app

epic: ui-improvements-2
workstream: WS-08
pr: #988 (merge commit `cb0ce7ce8`, 7 files, +6922 −0), merged through the merge queue 2026-12-26

> Landing record, analysed 2026-12-26 (the operator: "analyze") from the pull request, the report, its pictures and one read-only leaf that recounted the report and compared a sample with pictures and code. The landing message `rb-41-second-web-ui-review-001` came afterwards (drained 2026-12-27) and agrees with the draft that was read. Points marked CHECKED were re-read by the orchestrator.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence (leaf) |
|--------------------|---------|----------|
| D1 — the walk list | shipped-as-specified | 525 rows = 27 + 216 + 192 + 90 |
| D2 — the screenshots | shipped-as-specified | 8,519 files, manifest and folder equal both ways |
| D3 — six dimensions | shipped-as-specified | 441 rows scored, 84 show the same screen as a scored row |
| D4 — the hand walk | shipped in part | most keyboard runs and runs at 390 px were scripted, and say so; dictation and steps 3 to 10 of a project's setup are limits of the mock |
| D5 — old findings, second look | shipped; six old ids name no picture | VA: 25 fixed, 29 partly, 1 open, 1 overtaken; 35 of 35 blocker and major findings "reproduced twice" |
| D6 — the report | shipped-as-specified | 389 ids, each in one cluster or in the list of 12 without a plan |

**Verdict:** the report can be planned from. 389 findings: 1 blocker, 34 major, 253 minor, 101 polish. Of 16 findings compared with their picture and with `main`, 15 are still true and one only in part.

## What the planning must know

1. **WR2-029 is not a major** (CHECKED): after "Ask me again" and "Ignore" the page leaves for _System_ after 1.5 s (`CleanupView.svelte:95`). A still picture shows a passing moment. Look at other findings of the kind "nothing happens after the act" live first, for example WR2-030 and WR2-266.
2. **The four defects the operator saw** are covered: the step bar WR2-181, the missing field WR2-018, "31 roles assigned" WR2-179. The overlapping titles are WR2-039 only in part: it names two places, the epic counts 20 rules in 15 files; the repair is the general one.
3. **Overlap with PLAN-43**: its proposals replace WR2-040, 049, 067, 090 and 228; WR2-073 (the timeline) belongs to its plan G.
4. **PLAN-39 is still open** and rewrites much of the decision, epic, start and report views: read the findings of clusters 6, 7 and 10 again after it.
5. Line numbers of the design are those of `0403999c8`; #981 moved them. One repair can stand behind several ids, and one id behind many places, because the review names no code.

## The seven questions of the report

| # | Question | State |
|---|----------|-------|
| 1 | the form of German acts | open: `README.adoc:336` asks for "Speichere", `texts-and-languages.adoc:93,99` for "Speichern" (CHECKED) |
| 2 | who writes the words the runtime serves | settled for subjects, phases and roles; open for evidence labels, reasons and the summaries of the setup |
| 3 | the page of an ended pairing | open: `entry.adoc#revoked` draws a code field; `paired-devices.adoc#revoked-page` is another drawing |
| 4 | five kinds in Retention | answered: `machine-settings.adoc#cleanup` draws and names all five (CHECKED); WR2-216 is a plain finding |
| 5 | the cleanup page | rows are answered by `cleanup.adoc#details` (leaf); the button is open: `view-layouts.adoc:95` puts it in the menu, `cleanup.adoc:123` on the page (CHECKED); WR2-232 and the report's own recommendation contradict each other |
| 6 | the log of decisions and the diagram of changes | open; the log is one of the five missing designs |
| 7 | the timeline before the engine records it | answered: the operator agreed to PLAN-43's plan G, which builds it against the mock |

## Metrics and Anomalies

- Tokens: `unknown` (draft). Model `claude-opus-5-6`.
- Sonar does not run for documents; merged without a result, on the operator's word as the lane reports it. The spec had wrongly asked for the measurement "as always".

## Routing and Merge Behavior

- Label `skip-bot-review`, as specified; no thread. Exactly the seven files (CHECKED). Workflows at `cb0ce7ce8`: green, one run of _Native Image_ was still going at the reading (CHECKED).

## Follow-Ups

- Everything goes to `ui-improvements-3`; nothing is staged here (the operator, 2026-12-26).
- The rules the run found missing for a pull request that holds documents only are in the lane since #993.

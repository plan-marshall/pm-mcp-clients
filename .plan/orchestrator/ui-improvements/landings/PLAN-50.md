# Landing Analysis: PLAN-50 — one column grid, say it once, roles on every view

epic: ui-improvements
workstream: WS-05
pr: #763 (merge commit `2a139b345d42a88a407cd1231a4e2aaad29951ec`, merged 2026-12-07T21:53:44Z, branch `feat/50-cli-column-grid`)

> Landing record for one shipped plan. Runbook lane (sender `rb-50-cli-column-grid`, message `-001.md`, created 2026-12-07T21:54:56Z, drained in the round "analyze landed"). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged tree through `git show 2a139b34:` (the PR is 33 files, +1735 −364 against `6ae19160`: `tui/RowLayout.java` +560 new, `TuiRowText.java` deleted, the row paths of seven levels, `PlanCommand`, two message bundles in en and de, three design documents, `RowLayoutTest` and `RowLayoutRolesTest` new). The lane's facts are leads: its progress file, `guard.log`, build logs and capture files were not opened. Points marked **(re-read)** were read by the orchestrator at `2a139b34`; the others are the leaf's reading and stay leads.

> **Correction 2026-12-08 (the repair plan PLAN-246 was staged on the operator's word; its spec binds over this record where they differ).** Three statements below were wrong because the analysis did not read the archived spec's "Operator decision 2026-12-03" (DS-B, `plans/archive/PLAN-50-cli-column-grid.md`): the operator had already settled that the need column is 12 cells (the kind cut at 10 plus an ellipsis, German words chosen to fit), the state column 12, and that BELOW 100 COLUMNS THE GRID IS NOT APPLIED ("80 columns is defined as no grid"). So: **L1-2 is not "a design decision the operator has not seen"**; **L3-1 is not an open question** (the 80×24 ragged layout and the system view's lost label alignment below 100 columns are the decision, not a defect, and the D1 verdict's "deviation" for the 100-column rule is none); and **L2-2 is no major**: a cut need word is allowed by the decision, what remains is only that the German and English words the catalogue chose for the commonest kinds could fit (a small item inside PLAN-246 deliverable 1). That leaves **five majors** (L2-1, L2-3, L2-4, L2-5, L2-6), one spec sentence (L1-1) and one open question for the operator (L3-2, the explorer noun).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 RowLayout | shipped with deviations | `RowLayout` stands in `tui/` (not `layout/`), five columns (`NEED_COLUMNS` 12, `STATE_COLUMNS` 12, `LABEL_COLUMNS` 9, `SUB_LABEL_COLUMNS` 12, `RowLayout.java:41-50`), facts cut first, the title last, the id cell only when it alone exceeds the line; `TuiRowText` has no caller left in code or design documents **(re-read)**. Deviations: the ended-work rows are still `String.format("%s  %-36s %-12s %s")` (`EndedWorkLevel.java:164`) **(re-read)**, `EpicViewLevel` untouched and the system jobs and models sub-lines still `%-22s` (leaf); the grid applies only from 100 columns (`TuiLayout.java:554-555`, `columns >= DETAIL_COLUMNS`) **(re-read)**, so 80×24 is the old ragged layout; the worker row draws in the fixed order need, state, label, sub-label (L2-1) |
| D2 say it once | shipped, one repeat recreated | the three named repeats are gone: `plan.leaf.task` is `{role} · {harness} {model} · attempt {attempt}` and `taskLine` drops status and outcome (`plan_view.en.properties:45`, `PlanViewFormatting.java:141-148`) **(re-read)**; "tasks done" is off the node row (leaf); the report age is on the row only (leaf). But the printed process tree now appends the task outcome (`PlanCommand`, `task.outcome()` into `taskInfoParts`), and `plan-view.transcript` gains `· success` on both task rows beside `✓ done` **(re-read)**: the `done · success` repeat of CLI-VD-F-04 is back in that row (L2-3) |
| D3 roles on every view | partial | roles come from the layout in the plan view, overview, reports, system and explorer (leaf); the printed tree (`PlanCommand.renderNode`) still paints `OperatorStyle.stateRole` through `paintState`, not through `RowLayout` (leaf); the per-view role tests do not cover a done and a failed row in reports, system and explorer (leaf); the lane's D3.1 is "not met as written" (see Layer 1) |
| Constraints | one broken | no new dependency (jline `WCWidth` already used); `RowLayoutTest` has no `@EnableGeneratorController` and no `Generators` (0 hits) **(re-read)**, `RowLayoutRolesTest` carries it but takes JSON literals (leaf); texts in both bundles |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (33 files, a 560-line new class and seven call paths); the orchestrator re-read the points marked above.
- **Verdict:** layer 1 one spec text to amend; layer 2 **six majors**, several minors; layer 3 two questions for the operator. The code is safe on `main` (nothing crashes, no data path changes); the grid is less than the plan promised and one view got worse.

### Layer 1 — Specified

- **L1-1 (the D3 sentence is partly unsatisfiable):** the spec asks for a state cell and a need cell of one done, one failed and one attention row in every one of five views. Reports, system and the explorer have no such cells; inventing columns would be wrong. The lane's reading is right in part, overstated in one point (leaf): `ReportsCommand.subjectRole(item)` already maps a report's kind to DONE, ATTENTION or the ended outcome, so a role on the subject cell needs no new column. Spec text to amend: the PLAN-50 D3 Done-when ("restate per view, as the cells each view actually has") and `15-overview.adoc:61` ("every row follows one shared column grid" names no cells per view). The plan is shipped, so the amendment travels with the repair plan, not as an edit of the archived spec.
- **L1-2 (the settled width conflict):** the spec's OPEN DESIGN CONFLICT was settled in `15-overview.adoc:61-100` by the lane: need 12 (the design said 14), long state words move to the facts, no grid below 100 columns. The settlement is a design decision the operator has not seen; see L3-1.
- Stale design text left by the PR (leaf): `16-plan-view.adoc` wireframes indent the state with depth where the code keeps it at column 0, the leaf wireframe keeps `running · run 3`, `17-projects.adoc:367,370` shows `needs you: 2 · decision` where the explorer now prints `! 2`, `25-system.adoc` has no label column.

### Layer 2 — Implemented

- **L2-1 (major, re-read): the worker row draws in the wrong order.** `compose` fixes the cell order as `select(Kind.NEED, Kind.STATE, Kind.LABEL, Kind.SUB_LABEL)` (`RowLayout.java:177`) whatever order the builder was called in, and `SystemView.workerLayout` builds label, sub-label, state (`SystemView.java` ~:190-209). The row therefore draws state first (`busy  planner  claude  opus  plan`); the base order was role, harness, model, state, plan and the method's own Javadoc says "state and model after them". The test asserts the role of "busy", not the order.
- **L2-2 (major): the need cell is 12 wide including the `! ` prefix, leaving 10 characters.** The width is re-read (`NEED_COLUMNS = 12`, the design said 14). The leaf lists the words that now cut: `! Entscheidung` (14), `! 2 · decision` (14), `! integrity pause`, `! waits for you`, `! needs a fix`, `! neue Findings`, `! braucht eine Korrektur` (leaf, by arithmetic; only `landing_failed` got a short key). No German need test exists. Keeping 14 would have held the two commonest.
- **L2-3 (major, re-read): the printed tree's plain text changed and the repeat is back.** `PlanCommand` appends `task.outcome()` to the task info and the transcript gains `· success` on `✓ done` rows. D3 required the plain text byte-identical and D2 the repeat gone. The lane's D3.2 claim "the printed-tree `.txt` identical before/after" is not what the transcript shows (the capture files themselves were not read).
- **L2-4 (major, re-read): D1 left private grids.** `EndedWorkLevel.java:164` (the overview's ended-work rows, which carry outcome words), `EpicViewLevel` and the system sub-lines (leaf) keep their own `%`-formats; the spec's surface listed `EndedWorkLevel` and `EpicViewLevel` as omissions to edit.
- **L2-5 (major, a test that cannot fail in part, re-read):** `PlanViewLevelTest.noRowRepeatsAFact` (`:157`) asserts `occurrences(doneTask.line(), "done") == 1` on a row whose state is `done` and whose outcome is `success`: the base line `✓ TASK-001 … · done · success` also holds "done" once, so the first assertion passes before and after. Only the "tasks done" absence on the node row and the `1 of 2 tasks done` on the child row can fail; nothing pins `success` or `failure` against the state. Same family (leaf): `assertPlainTextUnchanged` compares coloured and `NO_COLOR` output of the same segments, not the pre-change text; `printedTreeCarriesStateRoles` only looks for `ESC[32m` and `ESC[36m` anywhere; the tests compose at the fixed 97 columns of `TuiRow.laidOut`, and the D1 `*FullScreenTest` runs at 160×40 only, so nothing exercises 120, 100 or 80.
- **L2-6 (major, re-read): the test-input rule.** `RowLayoutTest` has no `@EnableGeneratorController` and no `Generators`; its project ids, widths and texts are input data. The lane's message does not mention it.
- Minors (leaf): `plainLine` is off by one (head + 1 + fitted + 1 + factsRoom = columns + 1, `RowLayout.java:261-270`), `TuiLayout` then cuts it again, double suffix; in grid mode the facts follow the title, so the facts column is not aligned once a title passes 40, and a title wider than room − 1 drops the facts, long states included; `WCWidth` fully qualified (`:423`) and `headToWidth` duplicates the cut loop of `TuiLayout.truncate`; no CJK, emoji or `LANG=C` test of `RowLayout`; `TuiRow` holds both `segments` (composed at 97) and `layout`, two sources; `RowLayout` has no `equals`; a hand-written builder where the repo uses `@Builder`; dead catalogue keys (`operator.projects.list.needs_you`, `plan.node.state.done_times`, `plan.node.state.running_run`, `plan.job.status.*`), `PlanViewFormatting.taskStatus` and `phaseState` without a main caller, `OverviewFormatting.stateRole` and `PlanViewLevel.taskRole` duplicating `OperatorStyle.stateRole`; the system worker role cell cuts `module-tester`, `implementer` (label 9, the old width 14); the explorer's non-favourites lose the two-column indent of `★ name`.
- Not shown by reading: the red runs at `4ef04193`, the green runs (5889 to 6011 tests), the three self-review rounds and the operator choice at the review limit ("Fix the low items first"), the 11 CodeRabbit findings (all handled), the Sonar read (12 → 9 → 0), the captures (`PLAN-50.txt` in the tree is a 45-line manifest of capture commands only; the before/after sets are in the lane's temp directory).

### Layer 3 — Correct

- **L3-1 (a question for the operator):** at 80×24 the grid is off and states are not aligned, the system view lost its label alignment below 100 columns (`SystemFullScreenTest.java:483` was edited from `"Runtime   running since"` to `"Runtime running since"`); D1's Done-when named 80×24 and the lane settled that as "no grid". Is "no grid below 100" the right answer for the classic terminal width?
- **L3-2:** the explorer text `needs you: 2` (German `braucht dich: 2`) became `! 2`: the noun is gone. The reports row shows the plan name in the id cell and again in the subject (`report.subject.plan_ended={plan} ended: {outcome}`), the lane did not address it, and the ended outcome is not coloured (leaf).
- German short state words mostly fit 12; `wartet auf Slot` (15 + glyph) cuts, unknown raw phase states overflow (leaf).

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| test input from `Generators` with `@EnableGeneratorController` | **does not conform** | L2-6 |
| JUnit 5 only, no Mockito | conforms | by reading |
| no generic `Exception` in main | conforms | tests use `throws Exception` |
| new operator text through the catalogue, en + de | conforms | new keys in `overview.*` and `plan_view.*` (the existing bundle split, not `operator.*`) |
| `@NullMarked` | conforms | |
| ZERO Sonar | PR-level confirmed by the lane (0 open new-code issues), not shown by reading; `main` gate: see Anomalies | |

## Minors kept here (no deliverable)

The minors of Layer 2, L1-2's stale documents and L3-2. The six majors (L2-1 to L2-6) are listed below as the repair candidate; none is a deliverable until the operator's word (no open staged spec carries them).

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`, `plugin_version=unknown`, `model=deepseek-v4.1-flash/high`, `effort=high`, `harness=opencode`): `inbox landing-check` reports `complete: false`, missing `total_tokens` and `plugin_version` (the opencode gap of decision 8, 2026-11-23); `surface_delta` unmeasured.
- `deliverables_done=2` of 3 in the message (D3 "not met as written"); `steps` carry `self-review:budget-exhausted` (three rounds, then the operator's choice); `guard: none on this harness`.
- The lane's own rule breaks, stated by it: shell `grep`/`ls`/`wc` during exploration, one redirect restore of a base test file, `cp`/`rm` in the detached base tree; two base worktrees removed without force; `cleanup_owed=false`.
- One transient CI failure (`quarkus-alignment`, Maven Central HTTP 429), re-run green.
- **The Sonar gate of `main` stays red** (the Open Defect of the PLAN-72 landing; PLAN-245 is running for it).

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `887fad5d` with the marker, eleven findings, all fixed or answered; later heads not re-reviewed (done exemption); Sourcery silent (optional). `runbook_lane review-gate --pr-number 763`: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`.
- CI at the merge commit `2a139b34`: `Scorecard` success; the push-run jobs `Maven Build`, `Integration Tests`, `Theme Readability Audit` were still running at analysis time.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 763
- [x] row `landing` stamped `landings/PLAN-50.md`
- [x] row `plan_marshall_plan_id` stamped `rb-50-cli-column-grid`
- [x] epic.md narrative reconciled
- [x] resume anchor updated
- [x] `queue-view.md` regenerated
- [x] inbox message archived, the pair archived

## Follow-Ups

- **A repair plan for L2-1 to L2-6 (plus the L1-1 spec amendment of D3 and `15-overview.adoc:61`) is the open question to the operator.** Nothing is staged.
- L3-1 (80×24 without a grid) and L3-2 (the explorer noun, the plan name twice in a report row) are questions for the operator's word, not defects to fix inline.
- PLAN-63 (`verify-cli-presentation`) carries a note naming this record, so its verification reads the grid against the six majors.
- PLAN-48's D4 and D5 shape: `PmConsole`, `AsciiOutput` unchanged by this PR (PLAN-48's emit re-reads them anyway).

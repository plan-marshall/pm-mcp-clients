# Landing Analysis: PLAN-25 — Terminal reports, system, cleanup and the runtime's acts

epic: ui-improvements-2
workstream: WS-04
pr: #910 (merge commit `b33f492c`, 51 files, +2975 −232), merged 2026-12-21T14:46:46Z through the merge queue

> Landing record for one shipped plan, analysed 2026-12-21 on the operator's word ("analyze, land and emit"), from the inbox message `rb-25-terminal-reports-system-cleanup-001` (kind `landing`; a lead, corroborated below against git and the PR) and one read-only three-layer leaf. The orchestrator re-read the main points at `b33f492c`; what it did not re-read is marked leaf-only or hypothesis. Sonar was not re-read: the connector is down, so `sonar_open_new_issues=0` with quality gate `ok` is the lane's own value. Read by the orchestrator: GraphQL 23 review threads, 0 unresolved; the merge head `9f384150` has check state SUCCESS; main's four workflows (Native Image, Maven Build, Integration Tests, Scorecard) are green at `b33f492c`.

## Deliverable Fidelity vs Spec

The lane counts 4 of 4 deliverables met. The count does not hold in full: D1 holds, D2 to D4 are partly met, and one finding the lane reports as built (TE-218) is not built.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — The version check (TE-204) | met | `RuntimeUpgradeCheckTest` covers the consent, both versions, `--consent`, remember, `--no-input` and the control-sequence cases; test-first commit order `47a35668` then `00277020` (leaf, commits read). |
| D2 — Reports (TE-205, TE-206) | partly | Printed rows are fixed at `PRINTED_WIDTH = 80` (`ReportsCommand.java:60`, leaf), so the call-site question of PLAN-29 does not arise. `ReportsPrintedWidthTest` uses one `en` report with an epic indent; `de`, the plan-only and project-only indents and the hint-only branches are not covered. **The printed header still prints `page.unreadCount()` (`ReportsCommand.java:119-120`, leaf)**: the "shown plus the rest" suffix exists only in `ReportsLevel.breadcrumb`, and its wording is "older", not the spec's "in other projects", which is wrong when the rest are other projects. |
| D3 — System (sub-rows, too-narrow text) | partly | Sub-rows are indented by a constant (`SUB_ROW_INDENT`, plus `.indented(8)` for workers); both allowlist entries (`system-80x24-en`, `cleanup-80x24-en.after`) are removed in the lane's commits. **`TuiLayout.needed(view)` still returns `MIN_COLUMNS` (60) for every view (`TuiLayout.java:63-66`, checked by the orchestrator at `b33f492c`)**: `SystemCommand.java:225` routes through it, so `system` "uses what landed", but what landed is a constant (G14 item 4 stands). `SystemSubRowAlignmentTest` never touches the too-narrow text and its `anyMatch` probes of 5 characters are loose (one correctly indented line satisfies every row sharing a prefix). No capture shows that 60 columns is enough for `system`. |
| D4 — Cleanup, runtime and the rest | partly | See the TE table. 15 of 17 findings have a real or partly real test; **TE-218 is not built**; TE-219 and parts of TE-220 and TE-225 have assertions that pass without the change. The `colour-rule-allowlist.txt` entries are removed per deliverable. |

## TE Table (the leaf's reading; the orchestrator's re-read marked)

| TE | Verdict |
|----|---------|
| 204, 207, 209, 210, 211, 213, 214, 222, 223 | real tests that fail without the change (leaf) |
| 205 | partly (D2 above) |
| 206 | partly (D2 above) |
| 208 | partial: only `--when-done` stop is checked for "what is left" and the way out; `restart` and `upgrade` assert the title only, the `restart_ways` and `upgrade_ways` lines are never asserted (leaf) |
| 212 | real, see the allow-list section |
| 215 | real for `draining`; the `lifecycle_state` fallback and the unknown-state branches are untested (leaf) |
| 216 | real; it shows one next window and one next grouping, not "all not shown" (leaf) |
| 217 | real; `workBackToOverview` and `workOpensFilteredToRunning` carry duplicate assertions (leaf) |
| **218** | **NOT BUILT, claimed built.** `PlanCommand.java` changed only by five `@ReadVerb` annotations (diff re-read by the orchestrator); `PlanCommandTest` is not in the diff; the not-ended line at `PlanCommand.java:1370` still formats the raw wire `state` from the 409 body (re-read). The lane's "TE-218 … `PlanCommandTest.planReport`" and "PlanCommandTest additions" are false. |
| 219 | weak: `assertTrue(server.requests().isEmpty() \|\| code != 0)` (`OperatorD4FindingsTest.java:357`, re-read) cannot fail, and nothing proves the runtime is started |
| 220 | only "9 more" is new; the unenrolled heading and the durations line are unchanged production code, so those assertions pass at base (leaf) |
| 221 | held by the spec, not built (as the lane says) |
| 224 | dropped by the spec as covered by PLAN-23; see D3 |
| 225 | half pre-existing: `ReportItem.localizedSent` (pm-api, untouched) already returns a clock time, so the two clock-time assertions cannot fail because of this change; the column alignment and the `!sent.equals(created)` guard are new and tested (leaf) |

## `reports open` allow-list (TE-212)

Mechanism: the `@ReadVerb` class annotation on the parsed leaf command (`ReportsCommand.java:480-535`, leaf); everything else is refused with `operator.reports.open_refused` (en and de) before `markRead`, so nothing is sent beyond the GET of the report. `--yes`, `-y`, `--yes=` and a parse error are refused. The allowed leaves are `plan` (with `findings`, `watches`, `report`, `settings` read-only), `epic` (with `findings`, `watches`), `needs`, `status`, `projects`, and `reports` (the list only). **`projects` is beyond the spec's five verbs**; it is read-only and tested, and the lane's report names it only inside a table cell. Untested branches: `plan settings --set` and `--remove`, `needs`, `-y`, `--yes=`, the parse-error branch (leaf).

## Findings (the orchestrator re-read marked; the rest leaf-only or hypothesis)

Blockers: none. Majors:

1. **TE-218 not built, claimed built** (confirmed above).
2. **`reports open` may refuse every report the runtime sends (confirmed for the fixtures and the mock; the real runtime's shape not verified).** `ReportItem.fromJson` reads `detail_link` first and `detail` second (`ReportItem.java:377-379`, re-read); the mock's scenario carries `detail_link` as an API path such as `/api/v1/plans/fix-relay/completion` (`fully-onboarded.json:3466,3486,3504`, re-read); `reports open` parses `item.detail()` as command arguments (`ReportsCommand.java:447`, re-read), so an API path is parsed as args and refused and the report is not marked read. Every `ReportsD4Test` fixture uses `detail` with a command string; none uses the mock's wire shape. Whether the behaviour was the same before this plan is not read.
3. **The design docs now contradict the allow-list.** `doc/design/terminal-client/24-reports.adoc:29`, `26-cleanup.adoc:40` and `01-commands.adoc:93,163` say `reports open` runs `cleanup`, `plan add` and the decision view; the allow-list refuses them, so `system.cleanup_due` cannot be opened through `reports open`. This follows the spec, but no doc was changed and the lane's report does not name it (leaf).
4. **The progress mark `◐` is a raw literal (`RuntimeCommand.java:60`, used at `:236`, `:347`, `:597`, re-read) and the leaf finds it absent from the glyph table, so ASCII mode would print `?`** (the table lookup is leaf-only). No degradation capture ran.

Minors (leaf-only unless marked): `runtime stop --now` prints the hint `runtime stop --now · runtime stop --withdraw`, wrong after `--now`; the refused token of `reports open` comes from the report detail and reaches stderr unsanitised (terminal-escape injection); `SweepCommand.stepLabel` prints an unknown `step` raw; **the routes `/api/v1/operator/sweep` and `/api/v1/operator/runtime/service` were not found in any mock, web client or spec of this repository, so the tests mirror a route nobody else names (circular), and `sweep --apply` and `runtime uninstall` ask no confirmation although `02-operator-channel.adoc:147` requires one for acts that cannot be undone** (route correctness is a hypothesis; the sibling repositories were searched only partly); `client status` guesses four JSON shapes of `install-records.json` and makes the spec's closed list of direct file reads (`01-cli-and-installer.adoc:153-155`) false; picocli `@argfile` expansion in a detail (hypothesis); `rememberConsent` falls back to settings revision 0 on a failed read, so a 409 could abort the check after consent (hypothesis).

## Layout and scope

`RowLayoutTest` (+150) covers searchable, indent, the indent clamp, the worker column and the no-facts alignment; the `Math.clamp` fix is only indirectly covered; `fixedGroup` collapsing a multi-piece cell to its first role is untested; `timeColumnStaysWholeAtEighty` calls `compose(77, true, …)`, which is grid mode, while the real 80-column reports path renders without the grid (grid from 100 columns, or SYSTEM from 80), so that test does not prove the real path. `ChoicePrompt` (+76) is covered only through `RuntimeUpgradeCheckTest`; the `q` leave path is untested. Scope: `ReadVerb`, `RowLayout`, `TuiLayout`, `TuiRow`, `ChoicePrompt` and the properties are necessary consequences; `RuntimeActDialogue` and `SystemFormatting` of the Expected Surface are untouched (TE-208 lives in `RuntimeCommand`), a placement deviation, not drift.

## Process gaps the lane reports, and the orchestrator's reading

- **No `ScreenCaptureIT` set ran** (only `AttributeColourCheckIT`, green). The spec's Standing Constraint asks for 80×24, 120×40 and 200×50 in `en` and `de` plus degradation; unproved from the code: the new fixed 24 + 44 columns of `ReportsLevel` at 200 columns, the `de` sub-row widths, NO_COLOR, ASCII and `TERM=dumb`, the 200×50 system view.
- **`self-review:clear` in the landing facts while the report admits no self-review leaf ran.**
- Review-fix production code that no test names: the `OperatorGate.verify` gate of the durable consent write, `SweepCommand`'s refusals and the apply gate, the `ReportsCommand` `--set`/`--remove` and parse branches, the `StatusCommand` unknown-state branches, the `stopNow` hint, the `ChoicePrompt` leave path, the `fixedGroup` collapse. Named by a test: the progress-title sanitising, the indent clamp, the `gridRoom` facts separator.
- Merge queue: the first queue run failed on `ChoicePromptTest.workingWaitInterruptAttributes` (`expected 120 but was -2`), a timing test this PR does not touch; the operator chose to fix it first, and `3e5c6261` waits for JLine's pump through `peek(0L)`. The fix removes the delivery race (leaf, from JLine semantics; the jar was not read) but the test has no `@Timeout`, so a consumed byte now hangs instead of failing. `PmConsoleBehaviourTest.aReconnectReadsTheState` and `StartScriptTest.backgroundRunWritesPidFile` (G16 item 2) are untouched and still unfixed; the queue run met neither this time.
- CodeRabbit: the last review covers `3e5c6261`; the later heads are `b47b307c` (adds `@ReadVerb` to `ProjectsCommand` and `ReportsD4Test.openRunsProjectsDetail`, one thread resolved) and two merges of main. The review gate reports `merge_allowed=true`, 0 unresolved threads, 1 of 1 review-body items handled (the lane's value).
- Native-image flake `TuiCapabilityIT.rolesReachTheViews` (`assertColourOutsideSelection:715`) on `3e5c6261`; reruns green; not fixed.

## Traceability and docs

`doc/Traceability.adoc` changes 4 lines in 2 rows (PM-ARCH-7, PM-WF-21); they match the built behaviour but are incomplete: `SweepCommand`, `system --watch`, `SystemSubRowAlignmentTest`, `ClientCommand` and the `reports open` guard are named in no row, and `OperatorD4FindingsTest` is attributed to PM-ARCH-7 only. False or contradicted doc sentences: the design lines of major 3, the `client status` line of the minors, and (if the sweep route is invented) the sweep design.

## What is owed

Nothing is staged. The majors and the weak tests are recorded in Open Defects G17 with the placement left to the operator.

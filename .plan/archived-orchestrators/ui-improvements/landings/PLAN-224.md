# Landing Analysis: PLAN-224 — The Parked Verb-Modes Branch, Its Residue and Help as the Design Says

epic: ui-improvements
workstream: WS-05
pr: #676 (merge commit `6a00f65a`, parent `f3f83a8d`)

> Landing record for PLAN-224 `cli-verb-modes-42a`, a runbook-lane plan (sender `rb-224-cli-verb-modes-42a`, message
> `…-001.md`, created 2026-12-02T16:30:56Z). Written after the message was checked against git and the merged tree (the
> message is a lead, never a fact). 30 files, +1403/−180. The spec's `Re-Scoped 2026-11-30` section voids its
> deliverables 3 and 4 (moved to PLAN-228), so the lane kept D1, D2 and D5. A level-3 read-only leaf read the diff in
> three layers; the orchestrator re-read two contested points (the `(j)` Generators claim in `PlanCommandTest`, the
> removal of `quit` in `PmConsole`) and they hold.
> **The headline: the lane's own grade is right: `deliverables_done=2` of 3. D1 and D2 are met and their tests fail on
> a revert. D5's terminal Done-when "no English on the German screen" is NOT MET: the German `help plan` still lists the
> nested verbs' English one-line descriptions. No MAJOR defect. The lane's claim that every added test draws its input
> from `Generators` is overstated.**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 — the parked branch merged and re-proven | met | `PlanCommand.nodeInfo`, `printLeafTasks`, `printLeafJob` call the catalogue (`operator.plan.tree.run`, `tasks`, `waits`, `off_track`, `waits_slot`); `treeIsGerman` asserts "Lauf 2", "Aufgaben: 1 von 2 fertig", "wartet: drain", "abseits: repeating", "wartet auf einen Slot" (reverting any call fails it); `printedPathFeedsTheFile` uses a path of at least four segments (`abbreviatedPath` fails it); `runningNowSingularAndZero` needs the new `what.strip()` in `SystemView`; the four traceability searches find nothing in `pm-operator`, `pm-exec` or `doc/Traceability.adoc` |
| D2 (b)-(j) — what the checkpoint left open | met in substance | (b) `aCaptureOvertakesTheFileRead`; (c) `refusesConflictingModes`; (d) `ExitCodesTest` `NO_ARGUMENT_ROWS`; (e) the `--no-input` test pins both lines and their order; (f), (g) `KindWords` en/de; (h) `printedPathKeepsASpacedPathWhole`; (i) four `ReportsCommandTest` cases; design lines match the code |
| D5 — help as the design says | **NOT MET AS WRITTEN** (the lane's own grade, confirmed) | (a)/(b) `PmConsoleTest.helpFollowsTheDesign` en and de; (c) `quit` out of `CONSOLE_ONLY`; (d) `foldedVerbIsUnknown("help")`; the terminal clause fails: `help plan` in German shows German options and parameter but the `Befehle:` list keeps English descriptions (picocli has no `descriptionKey` on `@Command`; closing it needs a help factory or a picocli bump over every verb) |

Test count (the lane's 3001 → 3012): not confirmable; the leaf counts 24 added `@Test` methods (Config 1, PlanCommand 10, PmConsole 2, Reports 5, RuntimeAct 1, OverviewChangesKeys 3, ChangesLevel 2), plus `help` added to a `@ValueSource`, none removed; 3012 is the count at the D1 merge head `ca2d32c0`, not the final head (about 3026, INFER). The 12-row capture set `PLAN-224.txt` is eyeball evidence; nothing compares it.

## Three-Layer Analysis

### Layer 1 — Specified
As in the table: D5's terminal Done-when is the one unmet item; the lane reported it, and no other item it graded met is unmet apart from the `(j)` overstatement below.

### Layer 2 — Implemented
- Files match the Expected Surface (`PmOperator.java` a declared HYPOTHESIS; `PmOperatorTest` unlisted but justified). No pom changed, so no dependency. No test removed; the `(j)` claim "every added test draws input from `Generators`" is overstated: `printsPipedHunksWithTabsAndOneMarker`, `printsTheEmptyList`, `refusesABlankFile` and `refusesConflictingModes` hard-code the plan id `fix-relay` (re-read), others hard-code "TASK-1" and "src/A.java" (minor against CLAUDE.md "a hand-written literal is not input").
- Orphans: `operator.plan.tree.sub_workflow` (orphaned on `main`, kept alive by `PlanViewCatalogueTest`); the old `pm-operator.--tui.description` and `--tui.description` keys remain next to the new `pm-operator.option.tui` (INFER: dead duplicates).
- `doc/Traceability.adoc`: PM-WF-19 and PM-SKILL-4 now say "Implementation: none in this repository" but keep "Verified by: the tests of `pm-operator`"; other none-rows say "Verified by: none" (minor, `:119-124`, `:175-180`).
- Reachability: the new printable-row methods are reachable from `PlanCommand`; `OverviewFullScreenApp.changesLevel(String)` and `conflictingChangesFlag()` are test-only or return a value only null-checked (nits).

### Layer 3 — Correct
No MAJOR defect.
- L3-1 (minor, test gap): `changesOpenSelected` is sound (snapshot under the monitor, read outside it, identity comparison in `showFile`, bounded by `CHANGES_READ_ATTEMPTS = 2`, then `plan.changes.overtaken`), but the capture hook in `OverviewChangesKeysTest` (`:149`) runs on the fake server thread without taking the monitor, so putting the read back under the monitor passes every test: the "read outside the monitor" fix CodeRabbit asked for is unpinned. `AtomicReference` adds nothing beyond identity comparison.
- L3-2 (minor): the removal of `quit` at the console loop (`PmConsole.java`, `"quit".equalsIgnoreCase(line)` deleted; re-read) is not pinned; `OperatorVerbsTest` checks only the completer, so restoring `quit` in the loop fails no test.
- L3-3 (minor): `help exit`, `help tui` and `help help` answer "not a command" (only registered verbs count); `usage(out)` uses picocli's `Ansi.AUTO`, which may bypass the client's colour roles (INFER).
- L3-4 (minor): `common.conflict.changed` goes to stdout under `--no-input` but to stderr on the other paths; the success line is now suppressed when nothing was marked (a behaviour change); `read` renders through `RefusalRenderer` and `open` through `PlanCommand.refuseRead` (two renderers for one rule).
- L3-5 (minor): a printed path with two spaces cannot be told from the counts separator (also two spaces); the count uses U+2212 for removed lines where hunk lines use ASCII `-`; the empty capture prints "No files changed", which the design does not describe.
- L3-6 (minor): German `plan.option.depth` reads "Prozesbaums" (should be "Prozessbaums").
- Nits: `appendHunkRows` and `appendPrintableHunkRows` duplicate about 15 lines (drift risk); a stale "so they feed patch" in the `printsPipedHunksWithTabsAndOneMarker` DisplayName (`PlanCommandTest.java:1285`); the `{@code plan settings}… in German` javadoc sits above `KindWords` instead of `InGerman`; `plan.changes.overtaken` lives in the `operator.*` pack while its siblings are in `plan_view`.

### Conformance to the Project's Own Rules
- The declared skills are claimed "loaded" for D1, D2 and D5; the leaf can verify only the artefacts (javadoc present on new methods, `@Nullable` used). Unverified.
- The lane's mailbox read was refused (`invalid_target_plan`, a digit-leading id): the fourth lane to report it; no delivered item was seen, and none was owed (no `inbox/to/` directory for it).
- Shell file listings (`ls` four times, one `head` pipe) against the file-tool rule; the base-tree rule: a detached base tree reported `executor_in_worktree: absent`, so the baseline count was measured in a plan worktree at `ae80c281` instead (same defect as PLAN-206's lane).
- Builds: all routed through the daemon except one full `verify` at `159641b4` (in-process, `reason=unreachable`); one gate job hit the daemon bound at 2747 s after a 1566 s queue wait.

## Declaration Currency

Staged specs naming a file changed by `6a00f65a` (informational; each re-grounded at emission):
- PLAN-225 (RUNNING): its Overlaps line still lists PLAN-224 as touching `WorkActionsClient.java`; stale (those deliverables moved to PLAN-228); PLAN-224 changed only `operator.{en,de}.properties`. Conflict risk low.
- PLAN-228: "pm-operator, pm-api and doc/ unchanged since ae80c281" is stale; `PlanCommand.java:595` is now `:623`; `refuseRead` is `:188`; `operator.en.properties:748,755` is about `:749,:756`; the `ConfigCommand`/`AcceptEditCommand` stderr moves it expects have landed; `ReportsCommand` already has a body-worded 404 (overlaps its 404 deliverable). Re-ground before emit.
- PLAN-140: `key.chat` now at `operator.{en,de}.properties:529`; "PLAN-42 parked, superseded by PLAN-224" is landed; `PmOperator.java` changed.
- PLAN-214: `ChangesLevel.java:49` → `:51`, `:412-413` → `:500-502` plus a second renderer at `:517-520`; its terminal half must touch `rows()` and `printableRows()`.
- PLAN-219: `PlanCommand.java:797` shifted by about 30 lines or more. PLAN-44: `PmConsole` anchors stale; the new `16-plan-view.adoc` sentence "no line of the full-screen view carries a colour or style of its own" will conflict with its colour roles. PLAN-48: `PmConsole.java:543/545` shifted, `01-commands.adoc` changed at `:66`, `:117-123`. PLAN-50: `printableFileRow` is deliberately unpadded. PLAN-229 (RUNNING): `CONSOLE_ONLY` lost `quit`; `ExitCodesTest` gained `NO_ARGUMENT_ROWS`. PLAN-208: `plan_view.en.properties:121-124` → `:122-125`.

## Metrics and Anomalies

`complete: false` on `total_tokens` and `plugin_version` (`opencode`, `deepseek-v4.1-flash/high`, a harness fact). `sonar_open_new_issues=0` after three Sonar rounds (S1612 ×2, S8491, S3077, S1192 ×2, S1117, S2637, S4449, S1117), quality gate passed, 92-93% new-code coverage. CodeRabbit refused on quota eight times, then reviewed `159641b4` (5 findings) and `2ae08ae3` (3 findings), all handled; Sourcery refused (optional). CI: `WorkChatDialogueTest.unreadableOlderPageKeepsTheChat` failed once under load and passed on re-run; `pm-web-app` timed out twice in local verifies under a load average of 39-47.

## Routing and Merge Behavior

Merged through the queue as #676 at `6a00f65a`; the PR body was last edited before the final commits and still names the `volatile` field and the wider German gap.

## Reconciliation Actions

- [x] queue `PLAN-224` → shipped, row stamped (`pr` 676, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the German help gap (D5), the unpinned fixes and the minors
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged):
1. D5's German help: a help factory (or a picocli bump) so the nested verbs' descriptions come from the catalogue; a plan of its own, or folded into PLAN-228.
2. Pin the two unpinned fixes (L3-1 the read outside the monitor; L3-2 `quit` in the console loop) and the `(j)` literals: tests only, foldable into PLAN-228.
3. PLAN-228 re-grounds first at its emission (line numbers, an overlapped 404 deliverable).

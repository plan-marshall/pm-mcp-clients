# Landing Analysis: PLAN-233 — German CLI Screen Residue and the PLAN-224 Fixes Pinned

epic: ui-improvements
workstream: WS-05
pr: #714 (merge commit `9a0b4478`, parent `f01a805b`)

> Landing record for PLAN-233 `cli-german-screen-residue`, a runbook-lane plan (sender `rb-233-cli-german-screen-residue`, message `…-001.md`, created 2026-12-04T11:15:59Z, `deliverables_done=4` of 4, harness `antigravity`, model unknown). Written after the message was checked against git, the PR commit list and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; no build was run.
> **The headline: 4 of 4 spec deliverables are met in the merged tree, plus a scope extension the lane asked about and took (the `zurückgehalten` keys now read `aufgehalten`). No blocker, no major, no false claim, no test that cannot fail. By rule R22 nothing becomes a deliverable; the minors stay here. The test-first order of D1 and D4 is not provable in git (test, fix and captures share one commit each).**

## Deliverable Fidelity vs Spec

| Deliverable (lane name) | Behaviour | Evidence order | Evidence |
|-------------------------|-----------|----------------|----------|
| D1 — cleanup screens at 80 columns (DW1, DW2) | met | claimed test-first, unproven: test, fix and captures in one commit `16619b63`; the failing run is cited from the merge-base job log | `CleanupCommandTest.germanCleanupRowsSummaryAndPreviewFitEightyColumns` (`:2106-2144`) asserts every line of the job output and the preview is at most 80 characters; `CleanupCommand.wrapToWidth` (`:1349-1359`, reusing `StateDialogue.wrap`) on `previewText`, `summary`, `summary_frees`; the LOGS note column `%-32s`→`%-30s` and the plan outcome `%-17s`→`%-15s`; the regenerated `PLAN-174-cleanup-delete-80x24-de.after.txt` has no mid-word cut ("11 Protokolle" whole, breaks at "nicht / mehr registriertes Projekt"); all 8 PLAN-174 captures peak at 79 columns (counted in characters, not bytes); "✓ Runtime läuft" is line 1 again |
| D2 — the two PLAN-224 fixes pinned (DW3) | met | mutation-after, consistent with git (`bb5d2cf2`, `56e31636` are test-only commits); the mutation runs are uncommitted `+mut` and unverifiable by reading | `OverviewChangesKeysTest$Live.fileReadDoesNotHoldApplicationMonitor` (`:430-466`) probes `synchronized (app)`, the monitor of `OverviewFullScreenApp.this`, while the read blocks, and fails if the read moves inside the monitor; `PmConsoleTest.quitIsUnknownVerbAndExitEndsConsole` (`:225-243`, en and de) fails if `quit` joins the exit condition (the `between` command stops running) or if `exit` stops ending the console (`after` runs) |
| D3 — small residue (DW4) | met | none (as specified) | `Prozessbaums` (`operator.de.properties:879`); `doc/Traceability.adoc` PM-WF-19 and PM-SKILL-4 "none in this repository" were already on `main` from #698; the four `PlanCommandTest` tests take plan id, head, path, text and task id from `Generators` (`@EnableGeneratorController` at `:56`) |
| D4 — German `help plan` | met | claimed test-first, unproven: keys and test in one commit `287df124`; the failing job is cited at `d25eafd3` | 11 keys `pm-operator.plan.<sub>.usage.description` in `operator.de|en.properties` covering all 11 subcommands of `PlanCommand.java:85-96`; `PmConsoleTest.helpPlanHeaderAndSubcommandsAreGerman` (`:245-266`) |
| Done-when: build green, Sonar listed (DW5, DW6) | claimed only | n/a | CI green, `sonar_open_new_issues=0`, `gate_status: ok`; not re-verified by reading |

## Three-Layer Analysis

### Layer 1 — Specified
4 of 4 on behaviour; the build and Sonar Done-when items are the message's word. The lane's own 4/4 stands.

### Layer 2 — Implemented
- Surface: everything expected is present; `MockRuntimeEngine.java`, `PlanCommand.java` and `PmOperator.java` were correctly left untouched, and no `pm-mock-runtime` file is in the diff. Extras all come from the `aufgehalten` extension: `pm-api` messages (`control.de`, `epic_view.de`, `overview.de`), tests (`EpicViewCatalogueTest:195`, `EpicViewFormattingTest:104`, `ReasonBadge.test.ts:39`), docs (`epic-view.adoc` in 5 places, `work-actions-review-texts.adoc:123,143`); four English captures changed because the outcome column narrowed.
- Nothing weakened: no test deleted or skipped; `previewNamesOneInTheSingular` went from `startsWith` to an equality check plus a width check (stricter); the `aufgehalten` edits are expectation updates.
- Rules: no Mockito or Hamcrest, no `System.out`, no generic exception, no new logging, no new package; `\u` escapes kept in `operator.*.properties`. The squash commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (after the author's line); no generator footer.
- Reviews: two CodeRabbit threads (`Planungs-Role`→`Planungsrolle`; recognisable commands between and after `quit` and `exit`) fixed in `64114a40` and resolved; Sourcery refused twice for its exhausted budget (non-gating). One whole-reactor `verify` hit its 967 s timeout and continued through the split sequence, all green.

### Layer 3 — Correct
- (a) The `zurückgehalten`→`aufgehalten` extension is complete and broke nothing: keys `control.hold.title` (held branch), `control.hold.kind.held`, `overview.epic.event.ended_held`, `operator.console.badge.held`, `operator.actions.epic.reason.held`, `overview.needs.held`, `overview.epic.state`, `overview.epic.counts.held`, `overview.epic.status`, `overview.epic.waits.held`; a grep of the whole tree (`ü` and escape forms, `zurückhalt`, `zurueckgehalt`) finds 0 hits; en and de key sets are identical; `StateWordsCompletenessTest` is unaffected. The lane put the scope question to the operator (`ask_question`) and took the "align" option; this closes the open item "the remaining `zurückgehalten` keys".
- L3-1 (minor, `CleanupCommand.java:1098-1102`): the item rows are narrowed (`%-15s`, `%-30s`), not wrapped, and never go through `wrapToWidth`: today's longest row is 79 characters, but a runtime outcome over 15 characters, a LOGS note over 30 or a four-digit log count pushes a row past 80; the test pins only the generated fixture.
- L3-2 (minor): the D1 and D4 evidence order is unproven in git (one commit each); D2's mutation runs cannot be read.
- L3-3 (nit): the continuation line of "Übersicht" starts at column 0 (capture line 8); the "gibt 779 MB frei" line is indented 10. L3-4 (nit): `helpPlanHeaderAndSubcommandsAreGerman`'s header assertion was already true before the change (`pm-operator.plan.usage.description` existed); only the 11 subcommand assertions discriminate. L3-5 (info): option and parameter descriptions inside each plan subcommand (`PlanCommand.java:889-1712`) have no `descriptionKey`, so `plan <sub> --help` is still English (outside the spec: "headers and subcommands"). L3-6 (nit): `work-actions-review-texts.adoc:123` documents select keys `overdue` and `integrity_hold` that the properties do not have (`integrity_pause`); drift older than the PR. L3-7 (nit): the squash body keeps CodeRabbit HTML markers and a stale "DW6 pending" line; the landing message cites capture lines 6-7, 13-14 and 19-20 where the wraps are at 7-8 and 19-20. L3-8 (nit): the new `CleanupCommandTest` fixtures hand-write ids, outcomes and notes ("fix-relay", "merged (#214)"), runtime free-text needed to reproduce the capture, close to the `Generators` rule.
- Residue the lane names, confirmed allowed: `CleanupItemEntry.outcome` and `CleanupSummary.lastSweepAt` stay English free text (a coded contract is an engine change outside this repository; the PR body says so).

### Conformance to the Project's Own Rules
- No rule break found in the diff; process self-reported (`guard: none` on this harness).

## Declaration Currency

- PLAN-44, PLAN-50: re-read the cleanup-row anchors (`CleanupCommand.java`: the row formats changed to `%-15s` and `%-30s` and the German summary and preview wrap at 80; PLAN-50's `CleanupCommand:707-709` anchor was already stale). PLAN-48 and PLAN-44 declare `PlanCommand.java` and `operator.*.properties`: the catalogues gained 11 description lines after `:887`, so expect a line-level conflict at the end of both files. PLAN-63, 140, 219, 234, 236: not stale.
- PLAN-214 (`:19`) and PLAN-235 (`:10`) say they share `MockRuntimeEngine.java` with PLAN-233; PLAN-233 landed without touching it, so the overlap is moot. Both are RUNNING, so their specs are not edited (rule); the lanes read the corpus, not this line.
- `epic.md`: the open item "the remaining `zurückgehalten` German keys" is closed by #714.

## Metrics and Anomalies

- 5723 tests green on the final heads; `sonar_open_new_issues=0`; `total_tokens` unknown.

## Routing and Merge Behavior

Merged through the queue as #714 at `9a0b4478` (merge_group run `47320742382`).

## Reconciliation Actions

- [x] queue `PLAN-233` → shipped, row stamped (`pr` 714, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: one entry (L3-1 to L3-8), no plan staged (R22)
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

None staged (R22: only minors and infos). Operator's word, optional: wrap the cleanup item rows instead of narrowing them (L3-1); German option descriptions of the plan subcommands (L3-5).

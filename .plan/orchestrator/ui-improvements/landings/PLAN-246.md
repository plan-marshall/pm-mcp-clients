# Landing Analysis: PLAN-246 — the PLAN-50 column grid repaired

epic: ui-improvements
workstream: WS-05
pr: #773 (merge commit `accbba4c5ab20fb00c9951c8cfd8f02542ea3fcb`, merged 2026-12-08T19:09:37Z, 29 files, +1125 −312, no label; parent `59ff0449` = PLAN-247, #774)

> Landing record for one shipped plan. Runbook lane (sender `rb-246-cli-column-grid-repair`, message `-001.md`, created 2026-12-08T19:11:16Z, drained in the round "analyze landed" of 2026-12-08). Verified against the PR through `gh pr view`, the review gate through `runbook_lane review-gate` (`merge_allowed: true`, `all_handled`, 0 threads), `gh run list` on `main` (Maven Build green at `0ccce1ba`), the Sonar gate of `main`, and the merged tree through `git show accbba4c:` against the parent. One read-only leaf read the whole diff against the spec and the five majors of `landings/PLAN-50.md`; the orchestrator re-read the load-bearing test (`RowLayoutRolesTest.java:158-172, 336-345`) and the stale wireframe (`15-overview.adoc:111-133`). The lane's logs, red logs, screen captures and build logs were not opened.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 worker row order, need column | met | `RowLayout.Builder.order` (`RowLayout.java:562-565`), `DEFAULT_ORDER` (`:60-62`), `emit` walks the order (`:270-290`); `SystemView.workerLayout` declares label, sub-label, model, state, facts (`SystemView.java:208`); `overview.needs.short.*` (13 kinds, en and de, 27 keys each, identical sets) read by `OverviewFormatting.needText` (`:330-348`); `NEED_COLUMNS` stays 12 |
| D2 printed tree | met | `PlanViewLevel.outcomeImpliedByState` applied for tasks (`PlanCommand.java:807-808`) and jobs (`:834-835`, beyond the spec, consistent); `plan-view.transcript` lines 5-16 identical to the pre-PLAN-50 version at `6ae19160` |
| D3 ended and epic plan rows on the grid | met except one sub-assertion | `EndedWorkLevel.java:161-170`, `EpicViewLevel.planRowLayout` (`:470-`); `git grep 'String.format("%s  %-36s'` in `pm-operator/src/main` finds nothing; "title cut last at 80" is asserted for the ended row only (L2-3) |
| D4 tests fail on the old code, generators | mostly met | the five named tests fail on the parent (L2-2 table); `RowLayoutTest` and `RowLayoutRolesTest` carry `@EnableGeneratorController` and draw from `Generators`; **one test is still a tautology (L2-1)** and `EndedWorkLevelTest` still takes hand-written input (L2-4) |
| D5 documents | **partly met** | the three documents say per view which cells a row carries; `verify-links` fails only for the pre-existing four-levels-up cross-repository links, which resolve from the main checkout (an environment limit, not a gap); **the wireframes still hold stale text (L2-5)**; `17-projects.adoc` untouched as required |
| Constraints | met | no new `@SuppressWarnings`/NOSONAR, no Mockito, Hamcrest, `System.out` or generic catch in production; catalogue keys paired en and de; `ReportRoles` (new public type, moved verbatim out of `ReportsCommand`) is correct |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (38 tool uses) over the whole diff; the orchestrator re-read the tautological test and the stale wireframe.
- **Verdict:** layers 1 and 3 sound. Layer 2: **no blocker**; **one major by rule R22** (a test that cannot fail, L2-1, re-read, confidence 85); a stale-wireframe gap of D5 (L2-5, leaf's reading, at the threshold) and two test-quality items (L2-3, L2-4); minors kept here. CI of the PR green on every head; Maven Build on `main` at `0ccce1ba` green; Sonar gate of `main` `OK`, 0 new issues.

### Layer 1 — Specified

- **L1-1 (info):** the five majors of the PLAN-50 landing are fixed in code: the worker row order (L2-1 there), the need column (L3-1), the printed tree (L2-3), the private grids of the ended and epic rows (L2-4), and the test input rule (L2-6); the PLAN-50 L2-5 (a test that cannot fail) is fixed for `noRowRepeatsAFact` and left in one other test here (L2-1). L3-2 of PLAN-50 (the explorer noun, decided 2026-12-08) is not part of this plan's spec and stays without an owner.
- **L1-2 (info):** the spec's Expected Surface misses `EpicViewFormatting`, `OverviewFormatting`, `PlanViewLevel`, `ReportRoles` (new), `ReportsLevel`, `NeedColumnsTest`, `SystemWorkerRowTest`, `OverviewFullScreenTest`, `PlanCommandTest`; the two listed catalogue files `system.{en,de}.properties` needed no change.

### Layer 2 — Implemented

- **L2-1 (major, rule R22: a test that cannot fail; re-read by the orchestrator, confidence 85):** `RowLayoutRolesTest.Explorer.plainTextUnchanged` (`:341-345`) derives `need` from the first cell of the row under test and then asserts that cell equals itself; the other four `plainTextUnchanged` methods pass a literal, but `assertPlainCell` (`:162-170`) selects the segment whose text already equals the literal and only checks that `Style` with `NO_COLOR` returns the text unchanged. No view is exercised, and all five pass on the parent. This is the "role-test tautology" PLAN-50 L2-5 named; the lane's message says round 2 fixed it. Owner: none yet (see Residue).
- **L2-2 (info, per-test verdict by reading):** fail on the parent: `SystemWorkerRowTest.drawsTheDesignsOrder`, `NeedColumnsTest` (both, per row), `PlanCommandTest.printedTaskRowsDropTheImpliedOutcome`, `EndedWorkLevelTest.endedRowsUseTheGrid`, `EpicViewLevelTest.planRowsUseTheGrid`, `PlanViewLevelTest.noRowRepeatsAFact`, `RowLayoutRolesTest.Reports.idAndSubjectRoles`, `SystemFullScreenTest.workerRowUsesTheGridOrder` (all four widths), `OverviewFullScreenTest.endedWorkRowUsesTheGrid` (160, 120, 100; at 80 it only asserts the title is present). Pass on the parent: `PlanViewFullScreenTest.printedTreeCarriesStateRoles`, `statesStartInOneColumn` at the added widths, `PlanViewLevelTest.leafJob`, `RowLayoutTest` (an input refactor): guards and coverage expansions, not evidence of the change.
- **L2-3 (minor, leaf's reading, confidence 65):** the "one line at 80" assertions (`assertFalse(at80.contains("\n"))` in `EpicViewLevelTest.planRowsUseTheGrid` and `endedRowsUseTheGrid`) cannot fail (`compose` returns segments, no newline); "the title is cut last at 80" is proven for the ended row only.
- **L2-4 (minor, rule breach, leaf's reading, confidence 55):** `EndedWorkLevelTest` has no `@EnableGeneratorController` and the new test takes hand-written ids and titles (`"Plan Completed"`, `"pln-1"`); the project rule is that input data comes from `Generators`. The build does not catch it.
- **L2-5 (D5 gap, leaf's reading, confidence 60; the wireframe lines re-read by the orchestrator):** `15-overview.adoc:111-133` (the project screen "By plan") has no state column and shows `! landing failed` where the code draws `! landing` (the second half is the leaf's reading); `25-system.adoc:87-105` (the full-screen wireframe) carries no worker row and no label column although the spec names exactly this. The lane's "docs review clean" does not compare wireframes with the code.
- **L2-6 (minor):** claims in the lane message that the diff does not support: "`! 2 · decision` still cuts in English (14), the German short word now fits" holds for `waits_for_you` only (`! 2 · wartet` is 12 cells; `! 2 · Entscheid` is 15 and still cuts); the PR says it names every row kept on a private format but names only the system model and job sub-lines (the printed `SystemView.workerLine` at `:400-412` and the epic view's workstream header, landing lines and register rows stay unnamed).
- **L2-7 (minor):** German `overview.ended.short.no_change=gleich` reads "same", `unverändert` (11 cells) would fit; `overview.needs.short.other=Grund` loses the "other" meaning; `ReportRoles` covers only the DONE branch in tests; the 16-plan-view wireframe has ragged title offsets; the red-commit-before-fix order is not checkable after the squash.
- Not shown by reading: every unit test, the screen captures, the red logs, `-Pcoverage`, `verify-links` from the main checkout.

### Layer 3 — Correct

- The width arithmetic (separators `chunks−1`, the title cut last, the facts give way first), the truncation (`Glyphs.ELLIPSIS`, ASCII `...`, `WCWidth`), the German short words (11 or 12 cells, state words within 12), the empty and narrow paths (`columns <= 0`, below 100 columns the plain path) hold by reading (confidence 70).
- `main`: Maven Build green at `0ccce1ba`; Sonar gate `OK` (new coverage 89.5 %); project `violations` 3 (see `landings/PLAN-247.md`).

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| ZERO Sonar | conforms | `sonar_open_new_issues=0` (the lane); gate of `main` `OK` |
| merge rule | conforms | CodeRabbit reviewed `74a6d1a1` (three minors, all fixed and resolved); `review-gate` 0 threads, `merge_allowed: true` |
| tests fail on the old code | violated by one test, two weak assertions | L2-1, L2-3 |
| input data from Generators | violated in one new test | L2-4 |
| catalogue text in en and de | conforms | 27 keys each, identical sets |
| persona and domain skills loaded | conforms | named per deliverable |

## Metrics and Anomalies

- Lane: harness `opencode`, model `deepseek-v4.1-flash/high`, effort high, executor 0.1.2248 (match), `total_tokens` and `plugin_version` unknown; `deliverables_done` 4 of 5 (the lane's count; D5 is the document half).
- Self-review: three rounds (round 1 17 findings, one HIGH fixed: the German state words cut); CodeRabbit one review, three findings handled; Sourcery refused on quota until 2026-12-21 (optional). Sonar 5 → 3 → 2 → 0 new issues across the refactors.
- Lane notes: two flaky 1742 s daemon-bound timeouts on `pm-mock-runtime` `ChatReplyEvents` (untouched module), `cp` and `rm` in the base-evidence recipe, no guard on this harness.
- **Owed by the lane (`cleanup_owed=true`):** the base worktree `.plan/local/worktrees/246-cli-column-grid-repair-base` (detached at `2a139b34`, holds nine copied test files, the two new tests and the owner marker) is left; `git worktree remove` refuses without force. Not removed by the orchestrator (it is outside the epic tree and holds evidence the lane copied).

## Residue (carried)

- **Open Defect (major, a test that cannot fail), owner none:** L2-1. With the weaker L2-3, the generator-input breach L2-4 and the stale wireframes L2-5 it makes one CLI residue set with the explorer noun of PLAN-50 L3-2 (decided 2026-12-08, owner none). A staging decision for the operator.
- Minors L2-6, L2-7 stay in this record (rule R22).

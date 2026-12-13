# PLAN-50: Terminal: One Column Grid, Say It Once

epic: ui-improvements
workstream: WS-05

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE; waits for PLAN-44b (the styled-segment row model) and for the operator's design amendment of `15-overview.adoc#full-screen-grid` (need 14 cut to 12, state 12; closed state words are longer, German `Landen fehlgeschlagen` is 21; 80 columns undefined: DS-B, not on the design-session agenda yet).
> - D1 `RowLayout` is open and belongs in `tui/` (the spec's `layout/` package was refuted); it is built on 44b's model for overview, plan view, epic, projects, reports and system. D2 shrinks to three open repeats: `plan.leaf.task` `{status} · {outcome}` (`plan_view.en.properties:33`), "{done} of {total} tasks done" twice, and the report age twice (`ReportsLevel:190-206`); the system-jobs line and "ended ended" are fixed (PLAN-26 #299, PLAN-23 #381). `printableFileRow` is deliberately unpadded: leave it out of the grid.
> - No file shared with a running plan. Chain: 44a, 44b, then 50.

> **Operator decision 2026-12-03** (handle-open walk, design choice 2 of 5, the operator: "1"; binds over the body and the cleanup note): DS-B is settled and the grid amendment is the first deliverable of this plan (a design deliverable before the code): at 100 columns or more the state column is 12 cells and holds only the short closed word with its glyph (`running`, `done`, `planned`, `paused`, `failed`, `waiting`); longer wording ("waiting for you", "pausing after the task", "run 3") moves to the facts area, as the wireframes of `15-overview.adoc:98-127` already show; the need column is 12 (the kind cut at 10 plus an ellipsis); German words are chosen to fit 12 cells (for example `fehlgeschlagen` in the state and `Landung` in the need); BELOW 100 columns the grid is not applied: down to 80 columns a row stays one line, the title is cut last and the facts first, as today, so 80 columns is defined as "no grid". `15-overview.adoc#full-screen-grid` is amended accordingly. Still after PLAN-44b.

> **Landing note 2026-12-04:** PLAN-233 (#714 `9a0b4478`) landed: the cleanup row formats changed (`%-17s`→`%-15s`, `%-32s`→`%-30s`) and the German summary and preview wrap at 80 columns; the `CleanupCommand:707-709` anchor was already stale: re-read at start.

> **Operator decision 2026-12-06** (handle-open, decision (g), the operator: "1"): deliverable 3 is folded in: the roles of the reports, system and explorer views, the printed process tree and the plan-view task rows (PLAN-240 L1-1). The design-amendment deliverable named below is still to be added at emit as the first deliverable (decision of 2026-12-03).

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped. No deliverable is done. Facts that bind over the body once it is emitted:
>
> - **PLAN-240 shipped (#745), PLAN-44a (#733):** "TuiRow is one plain string", "needs PLAN-44's styled-segment row model", "state glyphs come from NodeState" and "`‖` belongs in PLAN-44's glyph table" are all stale. `TuiRow` is `(id, List<TuiSegment> segments, details, needsOperator, openable)` (`TuiRow.java:36`); `Glyphs.stateGlyph(NodeState[, ascii])` (`Glyphs.java:117,136`), `Glyphs.PAUSED` `:83`; `TuiLayout.rowLine` `:541-548`, `styledLine` `:566-580`, `fitRuns` `:591-627`.
> - RowLayout fits the segment model with three requirements the spec does not state: (1) pad with `TuiLayout.pad`/`displayWidth` (`:184,200`), never `String.format("%-Ns")` (current grids: `ProjectWorkLevel:325,351,367`, `ProjectsOverviewLevel:146,160-161,243`, `ReportsLevel:196`, `EndedWorkLevel:164`, `SystemView:362,494`); (2) `fitRuns` is a plain left-to-right cut, so "ids never cut" and per-cell priority are RowLayout's own job; (3) the grid applies at 100 columns or more (`TuiLayout.DETAIL_COLUMNS = 100`), but levels build rows without the width (only `TuiLayout.rowLines(screen, width, columns)` `:450` has it): decide at outline.
> - **Add the design-amendment deliverable FIRST** (`15-overview.adoc#full-screen-grid` `:58-95`: state 12 with the short closed word, need 12, German words fitted, below 100 columns no grid; the operator decision of 2026-12-03 calls it "the first deliverable of this plan").
> - Surface omissions: `TuiSegment.java`, `TuiRowText.java`, `SystemView.java`, `ProjectWorkLevel`, `EndedWorkLevel`, `OverviewFullScreenApp`, `EpicViewLevel`, `Glyphs.java`, `16-plan-view.adoc`, `25-system.adoc#full-screen`, `screen-captures/PLAN-50.txt` (new), the `*FullScreenTest` classes. Anchors moved: `PlanViewLevel` tasks-done `:603,675`; `plan_view.en.properties` task `:35` / tasks_done `:34`; report age `ReportsLevel:190-197` and `:208`. Drop the PLAN-77 clause.
> - Open decision (g): PLAN-240's landing follow-up L1-1 (the roles of the reports, system and explorer views, `PlanCommand.renderNode`, plan-view task rows `PlanViewLevel:606`) names this plan as the natural fold. It is not in the spec until the operator decides.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). NOT emit-ready: the design-amendment deliverable (the `15-overview.adoc` full-screen-grid rule, 'below 100 columns no grid') must be added first, and `RowLayout` needs the level-width question settled (the levels build rows without the width). `RowLayout` is to be created in `tui/`; the old `layout/` entry is void. The surface additions below are certain. It overlaps the running PLAN-241 on `tui/Glyphs` and the console (declared).

## Objective

Lay every row of the overview, plan view, reports and system view on one grid (marker, need, state, kind and title, facts) and remove the repeats (CLI-VD-S-04; CLI-VD-P-03, CLI-VD-P-04).

Source of this plan (read before scoping):

- `doc/claude_review/cli/visual-design/plan.adoc#CLI-VD-S-04`
- `doc/claude_review/cli/visual-design/proposals.adoc#CLI-VD-P-03`
- `doc/claude_review/cli/visual-design/proposals.adoc#CLI-VD-P-04`
- `doc/claude_review/cli/visual-design/findings.adoc`

## Deliverables

1. **RowLayout**
   - What: `RowLayout` with the five columns; task rows get the state column; the system view a label and a sub-label column; truncation cuts facts first, the title last, never ids.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - `*FullScreenTest`: task and phase states start in one column (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work` at 120 × 30, 100 × 30 and 80 × 24: plan view (task and phase state columns), overview, system, reports; before and after captures recorded (evidence order: `none`)
2. **Say it once**
   - What: Remove the repeats of CLI-VD-F-04; transcripts updated.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - No row repeats a fact of its own row or its details line (transcripts) (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work` at 120 × 30, 100 × 30 and 80 × 24: plan view (task and phase state columns), overview, system, reports; before and after captures recorded (evidence order: `none`)
3. **The remaining views carry the colour roles** (PLAN-240 L1-1, major; folded in by the operator on 2026-12-06, handle-open decision (g)). PLAN-240 applied the roles in the overview, the plan view, the epic view and the headers only: the reports, system and projects explorer views draw plain segments and get only the header's bold and the details' dim, the printed process tree (`PlanCommand.renderNode`) uses `Glyphs.stateGlyph` without a role, and the plan-view task rows (`PlanViewLevel.java:606`) are plain `leaf` rows, so a task's `✓` is not green. The RowLayout of deliverable 1 returns `List<TuiSegment>` with a role per cell (the state glyph by its state, the need, the id, the facts dim), so these views take their roles from the layout and not from a second pass. Done-when: a test per view (reports, system, projects explorer, printed process tree, plan-view task row) asserts the role of the state cell and of the need cell of one `done`, one `failed` and one `attention` row (evidence order: `test-first`); under `NO_COLOR` the plain text of each is byte-identical to before (the PLAN-240 capture set is the reference); a terminal check shows each of the five views before and after.
   - What: Roles from the layout on every row path.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing

## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- Build and test through Maven only (CLAUDE.md). Beside the lane's build gate, these module builds pass at the head: `./mvnw -pl pm-operator verify -Pintegration-tests`.
- No new dependency or plugin unless this spec names it as approved by the operator.
- CUI standards (`CLAUDE.md`, `PLAN-77`): a test that takes input data draws it from `Generators` with `@EnableGeneratorController` (the expected value of a contract stays literal); a log call at INFO or above goes through a `LogRecord` of the module's own `LogMessages` class (one per module that logs, never one for the repository) with a `LogAsserts` test; `@NullMarked` applies in a module that declares JSpecify (`pm-operator`, `pm-mock-runtime`); until `PLAN-77` has landed the test-scope CUI dependencies are missing in `pm-api`, `pm-exec`, `pm-relay` and `pm-mock-runtime`, and a test there follows plain JUnit and reports the departure, never adds the dependency itself.
- Java 25, Lombok, records; no generic `Exception`/`RuntimeException`; JUnit 5 only, no Mockito (CLAUDE.md).
- Every new operator text goes through `MessageCatalogue` into `operator.en.properties` and `operator.de.properties`.
- Terminal check of the rendered output through the screen capture harness of `cli-pty-dialogue-harness` (`ScreenCaptureIT`, command line in `doc/design/terminal-client/27-tui-testing.adoc`): write this plan's captures to `pm-operator/src/test/resources/screen-captures/{plan}.txt`, run the set BEFORE the change and copy `pm-operator/target/screens/{plan}/` to `.plan/temp/terminal/{plan}/before/`, then run it AFTER and copy to `.../after/`. Capture at 120 × 30 and 80 × 24 in `en_US.UTF-8` and `de_DE.UTF-8` unless the target names other sizes or environments. Read every `.txt` and `.attrs.txt` with the file tools and compare them with the deliverable; the screen text shows no raw id, link name, state id, `-` placeholder, ISO time or HTTP status, and no text of a previous level. Never run `pm-operator` in the agent's own shell: the operator gate refuses a coding agent by design (`PM-SEC-3`) and is never worked around; only the harness, which clears the environment like every PTY test, runs it. If the harness is not available, the terminal Done-when clauses are NOT met — a blocker, never skipped.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks.

## Claim Labels

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/cli/visual-design/plan.adoc#CLI-VD-S-04`, `doc/claude_review/cli/visual-design/proposals.adoc#CLI-VD-P-03` — read at `doc/claude_review/cli/visual-design/plan.adoc`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: visual-design/plan.adoc:40-41 CLI-VD-S-04; proposals.adoc:76-77,112-113; findings.adoc:72-73
- Re-grounded note at HEAD 94bbefe1 (cleanup 2026-11-02): RowLayout still not created: operator/layout/ holds only OperatorLayout.java and package-info; system/ now has SystemView, SystemLevel, SystemFormatting from PLAN-26 (spec's system view grid work must start from those); transcript/ resources now include console-settings, plan-view, status etc. already updated by PLAN-26/PLAN-91.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: no RowLayout anywhere; operator/layout holds OperatorLayout only
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiRow.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/test/resources/transcript/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `doc/design/terminal-client/15-overview.adoc` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java` — absent at `dc811fb3`; created by this plan (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiSegment.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiRowText.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `doc/design/terminal-client/25-system.adoc` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OverviewFullScreenTest.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ProjectsFullScreenTest.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/EpicViewFullScreenTest.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/SystemFullScreenTest.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ReportsFullScreenTest.java` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ActionsFullScreenTest.java` — present at `616e64c6` (cleanup 2026-12-07)


## Dependencies and Sequencing

- Depends on: PLAN-240, PLAN-241
- Dependency notes (cleanup 2026-12-07): PLAN-241 joins the declaration because it edits `tui/Glyphs` and the console roles of the printed commands that this plan's grid builds on (the operator's order of 2026-12-06).
- Dependency notes (2026-12-05, PLAN-44 landed as 44a only, #733; the second half is PLAN-240): the column grid builds on the styled-segment row model, which PLAN-240 delivers, so the dependency moved from PLAN-44 (shipped) to PLAN-240.
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-44` (`cli-colour-roles-and-brand`)
- Overlaps with: none known at staging
- Adjacent to: none

## Re-grounding 2026-11-07 (cleanup)

Checked at `aa3a9be3`. `RowLayout` appears nowhere (`operator/layout/` holds `OperatorLayout` and `package-info` only). The epic and projects rows (`epicview/`, `projects/`) also use the grid beyond the four views the Objective lists; the `*FullScreenTest` classes exist.

## Re-grounding 2026-11-10 (cleanup, at `cc0d62af`)

This section supersedes the spec text and earlier notes where they differ.

- **Wrong package:** `layout/` is the INSTALLATION layout (`layout/package-info.java`: resolving `<PM_MCP_HOME>`); put
  `RowLayout` in `tui/` beside `TuiLayout`/`TuiRow`.
- **D2 narrower:** fixed already — the system jobs line and the double "not measured" (PLAN-26 #299, `SystemView.java:
  369-370,473,508-515`), "ended ended" (PLAN-23 #381, `CleanupCommand:707-709`). Left: `done · success`
  (`plan.leaf.task`, `PlanViewFormatting.taskLine`), "2 of 3 tasks done" twice (`PlanViewLevel:575,625`), the report age
  twice (`ReportsLevel:198` and its details line).
- **OPEN DESIGN CONFLICT:** `15-overview.adoc:61-90` fixes need 14 (cut to 12) and state 12, but closed state words are
  longer (`waiting for you` 15+2, `pausing after the task` 22, `running · run 3`, German `Landen fehlgeschlagen` 21), and
  the design's own wireframes (`:98-127`) put the state in the facts area; 80-column behaviour is undefined. Settle by a
  `15-overview.adoc` amendment (design deliverable) before implementing.
- `‖` (paused) belongs in PLAN-44's glyph table; state glyphs come from `NodeState`. Existing grids to unify:
  `ProjectWorkLevel:331`, `ProjectsOverviewLevel:182` (PLAN-36 needs rows), `ReportsLevel:198`, `SystemView:360,492`.
- Needs PLAN-44's styled-segment row model. Stale: the PLAN-77 clause, the verify-first clause.
- Sequencing: after PLAN-123 (multi-file) and PLAN-44.
- Disposition: AMEND (design amendment of the grid); HOLD for PLAN-44.

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Already done: the system view's double "not measured" (#299). `RowLayout` belongs in `tui/` (absent).

## Re-Grounding 2026-11-22 (cleanup, at `7b60cec0`)

Verdicts persisted per claim by `ui-improvements/cleanup` (`corpus set-verdict`, origin/main `7b60cec0`; sibling repos read at their local refs only). Contradicted claims are stamped `rescoped: yes` with the corrections below; read before the outline:

- Stale: the Expected Surface names `layout/` (installation layout); `RowLayout` belongs in `tui/`. Repeats still present: `plan.leaf.task` `{status} · {outcome}` (`plan_view.en.properties:33`) and "{done} of {total} tasks done" (`:32`); the system view's double "not measured" is fixed (#299). Design conflict on the need/state column widths (`15-overview`) unresolved. Earlier dependency note (superseded by the declaration above; PLAN-44 shipped as 44a and PLAN-240): PLAN-44 (staged).


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted.
- **Design amendment first**: the width conflict (need 14, cut to 12, state 12, state words longer, the wireframes put the state in the facts area; 80 columns undefined, `15-overview.adoc:61-90`). Needs PLAN-44's styled-segment row model (`TuiRow` is one plain string).
- **Surface**: `RowLayout` belongs in `tui/` (`layout/` is the installation layout): struck from the surface; the epic and project rows (`EpicViewFormatting`, `ProjectsExplorerLevel`) use the grid. PLAN-191 (running) renames the `stale` wait reason in `EpicViewFormatting`: sequence after it.
- D2 partly done (PLAN-26 #299: one "not measured" in the system view); still open: `plan.leaf.task`, the doubled "tasks done" (`PlanViewLevel.java:576,625`), the doubled report age (`ReportsLevel.java:190-206`).
- Removed from the Expected Surface (void or replaced, see above): pm-operator/src/main/java/de/planmarshall/operator/layout/.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-50-cli-column-grid.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

## Merge Rule (Amendment 2026-11-12)

Added by the orchestrator after PLAN-32 (#415) merged without an operator question because its spec had no merge clause. It supersedes
any text here that differs.

- The pull request is merged only after at least one CodeRabbit review of some head with its findings handled. A lane's "standing review
  authorization" does not replace it. If CodeRabbit refuses on quota, stop and ask the operator.
- The run merges only when every review thread has a reply and is resolved, and every review body item (outside-diff,
  nitpick, "additional comments") has a reply on the PR, not only a fix.
- The pull request body states the thread count, the resolved count and the review-body items with their count
  (`unresolved_review_threads=`, `review_body_findings_total=`, `review_body_findings_handled=`), read through `ci pr comments`.
- The run merges the pull request itself once these gates hold, without a further word of the operator (`CLAUDE.md`, Git Workflow, #423). Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`. The pull
  request body carries no generator footer.

## PLAN-127 Landing Residue (Amendment 2026-11-13)

- Re-ground at `98cea294`: the overview next-page row is this plan's (#416 reply: "PLAN-50 owns the rows"); `rowIdOf` identity is now
  kind, link, place and `since`; `OverviewFullScreenApp` +242 and `ProjectsOverviewLevel` changed. The startup-notice baseline seeds from the
  first needs page only (`OverviewFullScreenApp.java:526-535`, mock page size 20): with paging, seed from every page.

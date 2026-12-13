# PLAN-246: CLI: repair the column grid of PLAN-50 (worker row, printed tree, private grids, tests, design text)

epic: ui-improvements
workstream: WS-05

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-12-08 on the operator's word: asked whether to stage one repair plan for the majors of the PLAN-50 landing, the operator answered "Stage the repair plan" (proposal 1). Source: `landings/PLAN-50.md` (PR #763, merge `2a139b34`, read by a read-only leaf, the load-bearing points re-read by the orchestrator) and the shipped plan's archived spec `plans/archive/PLAN-50-cli-column-grid.md`.
> - Grounded at `origin/main` `26d4f522`. Line numbers were re-read there for the points marked OBSERVED; every other anchor is the leaf's reading and is a lead: re-read it at outline.
> - **What is NOT in this plan, by the operator's earlier decisions (do not reopen):** the grid stays 12 cells for the need and 12 for the state, and below 100 columns the grid is not applied (80 columns is "no grid": one line, the title cut last, the facts first). Both are the operator's decision DS-B of 2026-12-03 (`plans/archive/PLAN-50-cli-column-grid.md`, "Operator decision 2026-12-03"); the landing analysis first listed them as open and was corrected. A need kind cut at 10 characters plus an ellipsis is by that decision too.
> - **Held on the operator's open question, not in this plan:** the explorer's `needs you: 2` (German `braucht dich: 2`) became `! 2` (`landings/PLAN-50.md` L3-2), and `17-projects.adoc:367,370` still shows the old text. Deliverable 5 does not touch `17-projects.adoc`; the report row's plan name shown twice is the same question.
> This spec is SELF-SUFFICIENT.

## Objective

PLAN-50 laid the rows of the overview, the plan view, the reports and the system view on one column grid (`tui/RowLayout`) and removed three repeats. It shipped with five majors and one spec sentence that cannot be satisfied: the system view's worker row draws its cells in another order than the design shows, the printed process tree's plain text gained a repeat the plan was to remove, the ended-work rows and the epic view still use private formats, and the tests that were to prove the repeats and the roles can pass before and after the change or take their input as literals. This plan repairs those, amends the design text whose sentence cannot be met as written, and changes nothing the operator settled (see the banner).

## Deliverables

1. **The system view's worker row draws in the design's order**
   - What:
     - `RowLayout.compose` fixes the cell order as need, state, label, sub-label (`pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java:178`, `select(Kind.NEED, Kind.STATE, Kind.LABEL, Kind.SUB_LABEL)`) whatever order the builder was called in. `SystemView.workerLayout` (`system/SystemView.java:197-211`) builds label (role), sub-label (harness), state, then the model as the title and the plan as the facts; its own Javadoc says "its role in the label column, its harness in the sub-label column, its state and model after them". The row therefore draws the state first (`busy  planner  claude  opus  plan`), while `25-system.adoc:59-61` shows role, harness, model, state, plan, and the row drew that order before PLAN-50.
     - Give the system view's rows the order its design shows: the label column and the sub-label column first, then the state, the model and the plan, with the state cell still in its role colour (`busy` is RUNNING) and the widths unchanged (label 9, sub-label 12). How the layout carries a per-view cell order (a declared order on the row, or a layout kind for the system view) is the outline's choice; the grid of the other views does not change.
     - If the outline finds that no order change is possible without breaking the column rule of `15-overview.adoc` ("a phase's and its task's state start in one column"), stop and report: the choice between the wireframe of `25-system.adoc` and the grid is the operator's, never made in the code.
     - The commonest need kinds are checked against the 12-cell need column in English and German; where the catalogue has a word that fits and does not mislead (the decision's own rule: "German words are chosen to fit the column, for example `Landung`"), the key takes it; where none exists the cut by the decision of 2026-12-03 stands. `! Entscheidung` and `! 2 · decision` (14 cells) are the two the landing named; the rest of its list is the leaf's arithmetic, re-measure it.
   - Done when:
     - A test builds a worker row and asserts the plain text of its cells in order (role, harness, model, state, plan) at 100 and at 160 columns, and that the state cell carries its role; it fails against the head of the plan's branch base, where the state comes first (evidence order: `test-first`).
     - A catalogue test asserts the width of each need word in `en` and `de` against `NEED_COLUMNS` for the kinds the outline settled, with the expected words literal (evidence order: `none`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
2. **The printed process tree says it once, in the text it had**
   - What:
     - `PlanCommand` appends `task.outcome()` to each task's info (`PlanCommand.java:795-808`, `taskInfoParts`), so the printed tree and `plan-view.transcript` gain `· success` beside `✓ done`: the `done · success` repeat of CLI-VD-F-04 is back in that row, and the plain text of the printed tree is no longer what it was before PLAN-50 (the shipped plan required it byte-identical, "the PLAN-240 capture set is the reference").
     - Take the outcome out of the printed task row again; restore `plan-view.transcript` (`pm-operator/src/test/resources/transcript/plan-view.transcript`) to the lines that carry no `· success`. A task whose outcome is NOT implied by its state (an outcome of `failure` beside a state `done`, if the model allows it) keeps its word: the outline reads the task model and states the rule in the pull request.
     - The printed tree's state colour still comes through `paintState` (`OperatorStyle.stateRole`), not through `RowLayout`: that is by the shipped decision for the printed tree, which is not a full-screen row; leave it, and say so in the pull request.
   - Done when:
     - A test over the printed tree of a done task with the outcome `success` and of a failed task asserts the exact plain text, compared against a literal expectation taken from the pre-PLAN-50 capture, not against the same segments with colour off (evidence order: `test-first`).
     - `plan-view.transcript` holds no `· success` on a `✓ done` row (evidence order: `none`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
3. **The ended-work rows, the epic view and the system sub-lines use the grid**
   - What:
     - `EndedWorkLevel.java:164` formats the overview's ended-work rows as `String.format("%s  %-36s %-12s %s", kindText, title, outcomeText, right)` with a single plain segment; build them through `RowLayout` (the outcome word in the state cell with its role, the kind and title, the ended time and the pull request number as the facts), as the shipped plan's Expected Surface named it.
     - `EpicViewLevel` (`pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`) and the system view's models and jobs sub-lines (`system/SystemView.java:536`, `%-22s`) keep private formats according to the landing leaf (HYPOTHESIS, verify at outline: read each row builder before deciding). Each row the overview, plan view, reports, system or epic view draws as a list row goes through the layout; a sub-line that is not a row of the grid (a detail line under a figure) may keep its format, and the pull request names each such case.
     - Below 100 columns the grid is not applied and the rows stay one line (the decision); the layout's own below-100 path is what draws them.
   - Done when:
     - A test per converted row builder asserts the cells' plain text and roles at 100 and 160 columns, and at 80 columns that the row is one line with the title cut last (evidence order: `test-first`).
     - `git grep -nE 'String\.format\("%s  %-36s' -- pm-operator/src/main` finds no line (evidence order: `none`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
4. **The tests prove what they say, on the project's input rule**
   - What:
     - `PlanViewLevelTest.noRowRepeatsAFact` (`pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java:157`) asserts `occurrences(doneTask.line(), "done") == 1` on a row whose state is `done` and whose outcome is `success`: the pre-PLAN-50 line `✓ TASK-001 … · done · success` also holds "done" once, so that assertion passes before and after. Replace it with assertions that fail on the old line: `done` once and `success` absent, and a failed row with `failed` once and `failure` absent.
     - `RowLayoutRolesTest.assertPlainTextUnchanged` (`tui/RowLayoutRolesTest.java:131`) compares the coloured and the `NO_COLOR` output of the same segments, not the text before the change; `PlanViewFullScreenTest.printedTreeCarriesStateRoles` (`:307`) looks for `ESC[32m` and `ESC[36m` anywhere in the output (both from the leaf's reading, HYPOTHESIS: re-read). Make each assert the cell it names.
     - `RowLayoutTest` (`pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java`) carries no `@EnableGeneratorController` and draws nothing from `Generators` (re-read: 0 hits at `26d4f522`): its project ids, widths and texts are input data. Give the class the annotation and draw them from `Generators`; the expected wording and the width constants stay literal. `RowLayoutRolesTest` carries the annotation but takes JSON literals: the same treatment for the values that are input.
     - The role tests the shipped plan asked for per view ("one `done`, one `failed` and one `attention` row") cover reports, system and the explorer for the cells those views really have (the state of a report's subject, the worker's state, the favourite's marker), not for cells they do not have (see deliverable 5). `ReportsCommand.subjectRole(item)` already gives a report's kind a role.
     - The D1 full-screen tests run at 160×40 only: add 120 and 100 columns for the rows deliverables 1 and 3 touch, and one case at 80.
   - Done when:
     - Each changed or added test fails against the code of `2a139b34` for the defect it names (the first assertion of `noRowRepeatsAFact` is the one that must now fail there), shown by a red commit before the fix (evidence order: `test-first`).
     - `RowLayoutTest` and `RowLayoutRolesTest` carry `@EnableGeneratorController` and take their input data from `Generators` (evidence order: `none`).
   - Persona: plan-marshall:persona-module-tester
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
5. **The design text says what the views have**
   - What:
     - `doc/design/terminal-client/15-overview.adoc:61` ("Every row of the overview, the plan view, the reports, and the system view follows one shared column grid at 100 columns or more") names no cells per view. The shipped plan's third deliverable asked for a state cell and a need cell in every one of five views; reports, the system view and the explorer have no such cells, and inventing columns would be wrong (the lane marked its D3.1 "not met as written"). Amend the sentence and the table's notes to say, per view, which cells its rows carry (the need and state cells in the overview and the plan view; the label and sub-label cells in the system view; a role on the subject cell in the reports; the marker and the facts in the explorer), and that a cell a view does not have is blank, never a new column.
     - `16-plan-view.adoc` wireframes indent the state with depth while the code keeps it at column 0, and the leaf wireframe keeps `running · run 3`; `25-system.adoc` has no label column although the grid gave the system view one: correct each to what the code draws after this plan. Under ADR 002 no design `#texts` section gains a restated key row: link the packs.
     - Do NOT edit `17-projects.adoc` (the explorer's `needs you: 2` text is the operator's open question).
   - Done when:
     - The three documents name no cell a view lacks and no text the code does not draw; they pass `pm-documents:ref-asciidoc` `validate` and `verify-links`, and `pm-documents:ref-documentation` `docs review` runs clean (evidence order: `none`).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation

## Standing Constraints

- Build and test through Maven only (`CLAUDE.md`). At the head: `./mvnw -pl pm-api,pm-mock-runtime,pm-operator verify -am`; the same with `-Pintegration-tests`; with `-Pcoverage` (minimum 80 %); the full `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed. Run that command yourself, as written: the build server's `quality-gate` runs plain `./mvnw verify`, so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- No new dependency or plugin. Test input data from `Generators` with `@EnableGeneratorController`; expected catalogue text and width constants literal; every new or changed operator text in English and German (`MessageCatalogue`); never catch or throw generic `Exception`/`RuntimeException` in production code; package-private over public; no `System.out`/`System.err` except where a CLI writes its own output; no shims, no deprecation cycle (pre-1.0).
- New code obeys `RawEscapeGuardTest` (every glyph a `Glyphs` constant, no raw `ESC[`), `LiteralTextGuardTest` and `TestSourceRulesTest`; width is counted in cells (`WCWidth`), not characters.
- The decisions of the banner stand: need 12, state 12, no grid below 100 columns. A change that would alter any of them is a stop-and-report, never made in the code or the design text.
- Never run `pm-operator` in the agent's own shell (`PM-SEC-3`); the terminal check runs through `ScreenCaptureIT` (`27-tui-testing.adoc`), and a harness that cannot type is a blocker, never a skip. Screen captures of the rows deliverables 1 to 3 change, in `en` and `de`, are saved as `pm-operator/src/test/resources/screen-captures/PLAN-246.txt` and a capture before and after is named in the pull request. Tests never read documentation (ADR 002).
- Ports: mock web port 22460 (`20000 + 10 × 246`), app port 22461; never stop or reuse a process this worktree did not start.
- Write-set discipline: the main checkout is never edited; only the session's own worktree and branch.
- The merge rule (`CLAUDE.md`, Git Workflow): the lane merges its own pull request once the gates hold: every review thread replied to and resolved, one CodeRabbit review on some head, build and Sonar green. If CodeRabbit refuses on quota, wait out the window and trigger it once more; ask the operator only if it still refuses. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. Commit each red test before its fix. No commit after the pull request enters the merge queue (lesson `2026-11-29-22-003`). The landing message is written into the ledger worktree's inbox, never into the main checkout's (lesson `2026-11-29-22-002`).
- ZERO Sonar findings (the operator, 2026-11-05): 0 open new-code issues (project `plan-marshall_pm-mcp-clients`), every open issue fixed in a commit of THIS pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); a dismissal needs the operator's word; no `NOSONAR`.
- The minors of `landings/PLAN-50.md` stay out unless a deliverable above touches the line: `plainLine` off by one (`RowLayout.java:261-270`), the facts alignment once a title passes 40, the dead catalogue keys (`operator.projects.list.needs_you`, `plan.node.state.done_times`, `plan.node.state.running_run`, `plan.job.status.*`) and dead methods (`PlanViewFormatting.taskStatus`, `phaseState`, `OverviewFormatting.stateRole`, `PlanViewLevel.taskRole`), the system worker label cutting `module-tester` and `implementer` (label 9; the width is the decision's), the explorer's lost indent of non-favourites. A line the plan touches anyway is cleaned in place and named in the pull request.
- Size: five deliverables, about 14 code files, 7 tests and 3 design documents. If the outline finds more than 20 code files or a need for a second design decision, it says so and the lane stops for a split before pushing; above 100 files or 20k lines stop and ask.

## Claim Labels

- OBSERVED: `RowLayout.compose` fixes the cell order — `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java:178` (`var fixed = select(Kind.NEED, Kind.STATE, Kind.LABEL, Kind.SUB_LABEL)`), read at `26d4f522`; the widths at `:42-51` (need 12, state 12, label 9, sub-label 12)
- OBSERVED: `SystemView.workerLayout` builds label, sub-label, state, title, facts, and its Javadoc says state and model come after role and harness — `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java:190-211`, read at `26d4f522`; `25-system.adoc:59-61` shows role, harness, model, state, plan
- OBSERVED: the printed tree appends the task outcome — `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:795-808` (`task.outcome()` into `taskInfoParts`), read at `26d4f522`
- OBSERVED: the ended-work row is one `String.format` in one plain segment — `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java:164`, read at `26d4f522`; `SystemView.java:402` still formats the worker's fixed prefix `%-14s%-10s%-12s` and `:536` the sub-line `%-22s`
- OBSERVED: the grid is applied only from 100 columns — `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java:41` (`DETAIL_COLUMNS = 100`) and `rowLine` at `:549-558` (`columns >= DETAIL_COLUMNS`); this is the decision, not a defect
- OBSERVED: `PlanViewLevelTest.noRowRepeatsAFact` is at `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java:157`; `RowLayoutTest` has 0 hits of `EnableGeneratorController` at `26d4f522` and `RowLayoutRolesTest` carries it at `:51`
- OBSERVED: the design's decision of 2026-12-03 (need 12, state 12, German words fitted, no grid below 100) — `plans/archive/PLAN-50-cli-column-grid.md`, "Operator decision 2026-12-03"; `15-overview.adoc:59-100` holds the grid table and the notes
- HYPOTHESIS: `EpicViewLevel` and the system models and jobs sub-lines keep private formats — the landing leaf's reading; confirm or refute at `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java` and `system/SystemView.java` § the row and sub-line builders (verify-at-outline)
- HYPOTHESIS: the German need words that cut are `! Entscheidung`, `! integrity pause`, `! waits for you`, `! needs a fix`, `! neue Findings`, `! braucht eine Korrektur`, and `! 2 · decision` in English — the leaf's arithmetic, not re-measured; re-measure each against `NEED_COLUMNS` (verify-at-outline)
- HYPOTHESIS: the plain text of the printed process tree before PLAN-50 carried no task outcome — the shipped plan required it byte-identical and the landing's reading of `plan-view.transcript` shows `· success` added on both task rows; confirm by diffing `plan-view.transcript` between `6ae19160` and `2a139b34` (verify-at-outline)
- HYPOTHESIS: `ReportsCommand.subjectRole(item)` already maps a report's kind to DONE, ATTENTION or the ended outcome, so the reports need no new column — the leaf's reading; confirm at `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java` § `subjectRole` (verify-at-outline)
- Verify-first clause: PLAN-48 (emitted, D4 and D5) edits `PlanCommand.java` and `15-overview.adoc`; PLAN-245 (running) edits `PlanCommand.java` and `ProjectWorkLevel.java`; re-read every anchor above at the then-current `main` before scoping.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java` — present at `26d4f522`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties` — present at `26d4f522`
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties` — present at `26d4f522`
- OBSERVED: `pm-api/src/main/resources/messages/system.en.properties` — present at `26d4f522`
- OBSERVED: `pm-api/src/main/resources/messages/system.de.properties` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutRolesTest.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/SystemFullScreenTest.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/EndedWorkLevelTest.java` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/resources/transcript/plan-view.transcript` — present at `26d4f522`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-246.txt` — absent; created by this plan
- OBSERVED: `doc/design/terminal-client/15-overview.adoc` — present at `26d4f522`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc` — present at `26d4f522`
- OBSERVED: `doc/design/terminal-client/25-system.adoc` — present at `26d4f522`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/epicview/EpicViewLevelTest.java` and the test of any other converted row builder — the set depends on what deliverable 3 finds; sweep and list them in the progress record (verify-at-outline)

## Dependencies and Sequencing

- Depends on: PLAN-50
- Dependency notes (staged 2026-12-08): PLAN-50 (landed, #763) built `RowLayout` and the three removed repeats this plan repairs. PLAN-63 (`verify-cli-presentation`) is the verification of the presentation work and follows this plan; its spec names this plan.
- Overlaps with:
  - `PLAN-48` (emitted, D4 and D5): `PlanCommand.java`, `15-overview.adoc`, `operator.{en,de}.properties` possibly; whichever merges second merges `main` and keeps both sides.
  - `PLAN-245` (running): `PlanCommand.java`, possibly `ProjectWorkLevel.java`; one file each, below the five-code-file bar.
  - `PLAN-140` (staged): `operator.{en,de}.properties` and `WorkChatDialogue` only; below the bar.
- Adjacent to: the explorer's text and the report row's plan name (the operator's open question L3-2) stay untouched; `PmConsole`, `AsciiOutput` and the chat dialogue are not in this plan.

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-246-cli-column-grid-repair.md
```

## Write-Boundary

The session touches only its own repository source and tests and creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

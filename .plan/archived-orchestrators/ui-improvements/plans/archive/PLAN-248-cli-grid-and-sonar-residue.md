# PLAN-248: The residue of PLAN-246 and PLAN-247 — two Sonar keys, a test that cannot fail, stale wireframes, the explorer noun

epic: ui-improvements
workstream: WS-05

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-12-08 on the operator's word ("1" to the orchestrator's proposal after the landings of PLAN-246 and PLAN-247: one residue plan, four deliverables, the `pm-exec` key left out).
> - It carries what the two landing analyses found and no plan owned: `landings/PLAN-247.md` L1-1 (the Sonar closure is short by two keys), `landings/PLAN-246.md` L2-1 and L2-3 to L2-5 (a test that cannot fail, weak assertions, a test without generator input, stale wireframes), and the explorer-noun decision of the PLAN-50 landing (L3-2, decided 2026-12-08 "as proposed", owner none until now).
> - Grounded at `origin/main` `0ccce1ba` (the code is that of PR #773, `accbba4c`, and #774, `59ff0449`).
> This spec is SELF-SUFFICIENT.

## Objective

Four small gaps the last landings left are closed. Two `java:S4449` issues of `main` stay open in files PLAN-247 changed. One CLI test cannot fail and four siblings check only that `NO_COLOR` leaves a text unchanged. The design wireframes of the overview and the system screen still show what the code no longer draws. The explorer line of the terminal client shows `! 2` where the design says `needs you: 2`, and a report row names its plan twice. None of it changes what an operator can do; all of it makes the product say what the design and the tests claim.

## Deliverables

1. **The two open Sonar keys**
   - What: close by a code change the two `java:S4449` issues that stay open on `main` after PLAN-247: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java` line 391 (`new RecipeRef(…)` receives `JsonTree.string(map, KEY_DESCRIPTION)` and `KEY_ORIGIN`, which can be null, for non-null parameters) and `pm-api/src/main/java/de/planmarshall/api/resource/HarnessEnrolmentResource.java` line 184 (the constructor call receives nullable arguments). The fix is the one PLAN-247 used elsewhere: the parameter gets `@Nullable` where the type already accepts null, or the call site applies the type's own default before the call. The `pm-exec` `NativeKernel.java:235` `java:S112` stays as it is (PLAN-247 recorded why in the interface's Javadoc); it is not part of this deliverable.
   - Done when:
     - Both issues are closed by a code change, none by `@SuppressWarnings`, `NOSONAR`, an exclusion or a dismissal; the open set read from the public Sonar web API with `resolved=false` (the `search` verb of `sonar_rest` lists resolved issues too and is NOT the open set) names, for these two files, no `java:S4449` at the head.
     - A `@Nullable` added to a public signature of `pm-api` is named in the pull request body once per site, and a test fails when the null case is handled the other way (the test order is stated in the landing message).
   - Persona: plan-marshall:persona-implementer
   - Skills: plan-marshall:ref-code-quality, pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
2. **The tests that cannot fail, and the generator input**
   - What: `RowLayoutRolesTest.Explorer.plainTextUnchanged` (`pm-operator/src/test/java/.../RowLayoutRolesTest.java`, about line 341) reads the first cell of the row under test and asserts that cell equals itself; the other four `plainTextUnchanged` methods pass a literal, but the helper `assertPlainCell` (about line 162) selects the cell whose text already equals that literal and then checks only that `Style` with `NO_COLOR` returns it unchanged. No view is exercised and all five pass on the code before PLAN-246. Rewrite the five so that each composes the real row (the explorer row, the ended row, the report row and the others the five name) through the view with the roles switched off and asserts the whole plain text of the cell against a LITERAL expected text, so a change of the cell's text, order or width fails it. Also: the assertions `assertFalse(at80.contains("\n"))` in `EpicViewLevelTest.planRowsUseTheGrid` and `EndedWorkLevelTest.endedRowsUseTheGrid` cannot fail (`compose` returns segments, never a newline); replace them with an assertion that can fail: the cells of the row at 80 columns add up to at most 80 cells and the title is the cell that carries the ellipsis. `EndedWorkLevelTest` carries no `@EnableGeneratorController` and its new test takes hand-written ids and titles as input: add the annotation and draw the ids and the titles from `Generators` (the expected values stay literal).
   - Done when:
     - Each rewritten `plainTextUnchanged` test fails when the text of the cell it names is changed in the view (shown by a mutation run per test: change the catalogue text or the cell order, run, restore; the failing identifiers are in the landing message). The test order is `mutation-after`.
     - The two "one line at 80" assertions are replaced by assertions that fail when the row is wider than 80 cells or when a cell other than the title is cut first (mutation run named in the landing message).
     - `EndedWorkLevelTest` carries `@EnableGeneratorController` and its input data comes from `Generators`.
   - Persona: plan-marshall:persona-module-tester
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
3. **The stale wireframes**
   - What: two design documents still show what the code no longer draws. `doc/design/terminal-client/15-overview.adoc` lines 111-133 (the project screen "By plan") has no state column and shows `! landing failed` where the code draws `! landing` (re-read the rendered row before correcting: the screen capture of PLAN-246, `pm-operator/src/test/resources/screen-captures/PLAN-246.txt`, and the code of `ProjectWorkLevel` are the sources). `doc/design/terminal-client/25-system.adoc` lines 87-105 (the full-screen wireframe) carries no worker row and no label column, although the document's own text (lines 107-108) and the design of PLAN-50 name them. Correct each wireframe to the rendered output of the code at the width the wireframe states (120 columns unless the document says otherwise), and leave every other line of the two documents unchanged.
   - Done when:
     - Each corrected wireframe equals, cell by cell, the screen the code renders for the same scenario and width (the rendering command or the test that produces it is named in the pull request; "equal" is shown by a side-by-side in the pull request body, not asserted by a sentence).
     - `validate` and `docs review` pass for the two documents; `verify-links` is judged from the main checkout or from CI, because the cross-repository links of these documents resolve there and not from a nested worktree (the lane states which it used).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
4. **The explorer noun and the report row (the operator's decision of 2026-12-08, L3-2 "as proposed")**
   - What: the explorer line of `pm-operator projects` shows the project's need as `! 2 · decision` (`ProjectsExplorerLevel.projectRow`, about line 328: the key `overview.needs.count` = `! {count}`), where the design (`doc/design/terminal-client/17-projects.adoc` line 367) says `needs you: 2 · decision`. Restore the noun: the project row's need cell reads `needs you: {count}` in English and `braucht dich: {count}` in German (the catalogue keys `project.explorer.needs_you` already hold both texts, `projects.{en,de}.properties` line 175, and are read nowhere on this path today; confirm by grep), in a form that still fits the grid of PLAN-246 (the need column is 12 cells and the grid is not applied below 100 columns; decide where the noun goes, state it in the pull request and keep `17-projects.adoc` equal to the result). A report row names its plan twice: `report.subject.plan_ended` is `{plan} ended: {outcome}` (English) and `{plan} ist beendet: {outcome}` (German) while the id cell of the same row already names the plan. Remove `{plan}` from `report.subject.plan_ended` in both languages (and from `report.subject.epic_ended` if the same holds there; read it first), colour the ended outcome with its role (the `ReportRoles` type of PLAN-246 maps a report kind to a role; the subject's outcome part takes the DONE, ATTENTION or DANGER role the ended row's outcome has elsewhere), and correct `doc/design/shared/reports.adoc` lines 335 and 392, which name the key and its text. The web app reads the same catalogue key if it shows it anywhere: grep `pm-web-app/src` for `report.subject.plan_ended` and report the result; a web change is out of scope here (report it).
   - Done when:
     - The explorer row at 120 and 100 columns, in English and German, shows the noun and the count (a test per language and width asserts the literal cell text and fails on the code before this deliverable), and below 100 columns the row stays as the design for "no grid" states.
     - A report row for an ended plan shows the plan once (in the id cell), the outcome after `ended:` or `ist beendet:`, and the outcome carries its role (a test per language asserts the literal text and the role and fails on the code before this deliverable); both catalogue files change together and the catalogue-parity test passes.
     - `17-projects.adoc` and `shared/reports.adoc` show what the code draws.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc

## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); state `sonar_open_new_issues=N` in the landing message.
- No `@SuppressWarnings`, no `NOSONAR`, no exclusion in the Sonar properties. A dismissal is made only on the operator's selection; the lane never dismisses.
- The pull request does NOT carry the label `skip-bot-review`: this plan has the usual review (the merge rule "at least one CodeRabbit review of some head, its findings handled").
- A catalogue text changes in English and German together (pm-api message packs); a design document changes in the same pull request as the code it describes.
- Test-first where the Done-when says a test fails on the old code (deliverable 4): the red run against the base head is evidence (`base-evidence`), stated in the landing message; deliverables 1 to 3 use the order each Done-when names.
- CUI standards (`CLAUDE.md`): input data from `Generators` with `@EnableGeneratorController` (the expected value stays literal); no Mockito, Hamcrest or PowerMock; JUnit 5 only; no generic `Exception`/`RuntimeException` in production code; `CuiLogger` and `LogRecord` for INFO and above.
- Build and test through Maven only, no new dependency or plugin; `./mvnw verify -pl pm-api -am`, `-pl pm-mock-runtime -am` and `-pl pm-operator -am` pass at the head beside the lane's build gate.
- Terminal check for deliverable 4 (an operator-visible text): the explorer row and a report row are rendered at 120, 100 and 80 columns in both languages and kept in the plan's working area; the PR lists them after the push (not a gate before it).

## Claim Labels

- OBSERVED: on `main` at `0ccce1ba` the public Sonar web API (`resolved=false`) lists exactly three open issues: `java:S4449` at `pm-mock-runtime/.../StartRegistry.java:391` (open since 2026-10-19), `java:S4449` at `pm-api/.../HarnessEnrolmentResource.java:184` (open since 2026-10-18) and `java:S112` at `pm-exec/.../NativeKernel.java:235`; the project measure `violations` reads 3; the quality gate is OK — read on 2026-12-08 (`landings/PLAN-247.md` L1-1).
- OBSERVED: `StartRegistry.java:385-394` at `0ccce1ba`: `recipeFrom` builds `new RecipeRef(requireNonNull(…KEY_KEY), requireNonNull(…KEY_NAME), JsonTree.string(map, KEY_DESCRIPTION), JsonTree.string(map, KEY_ORIGIN), …)`; the issue's text range is the `RecipeRef` constructor name on line 391 (read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java:391`).
- OBSERVED: `HarnessEnrolmentResource.java:178-186`: `fromMap` calls `new HarnessEnrolmentResource(client, executablePath, version, digest, status)` inside a `try` that catches `IllegalArgumentException | NullPointerException` (read at `pm-api/src/main/java/de/planmarshall/api/resource/HarnessEnrolmentResource.java:184`).
- OBSERVED: `RowLayoutRolesTest.java:158-172` (`assertPlainCell`) and `:341-345` (`Explorer.plainTextUnchanged`) — read by the orchestrator at `main` on 2026-12-08; the five tests pass on the code before PLAN-246 (the leaf's reading, `landings/PLAN-246.md` L2-1).
- OBSERVED: `doc/design/terminal-client/15-overview.adoc:111-133` shows no state column and `! landing failed`; `25-system.adoc:87-105` shows no worker row — read by the orchestrator at `main` on 2026-12-08. HYPOTHESIS: the code draws `! landing` (the leaf's reading) — confirm at the rendered output.
- OBSERVED: `ProjectsExplorerLevel.java:328-334` reads `overview.needs.count` (`! {count}`, `overview.{en,de}.properties:13`); `project.explorer.needs_you` (`needs you: {count}` / `braucht dich: {count}`, `projects.{en,de}.properties:175`) exists; `17-projects.adoc:367` shows `needs you: 2 · decision`; `report.subject.plan_ended` is `{plan} ended: {outcome}` / `{plan} ist beendet: {outcome}` (`reports.{en,de}.properties:32`), documented at `doc/design/shared/reports.adoc:335, 392`.
- HYPOTHESIS: `project.explorer.needs_you` is read nowhere on the explorer path today — confirm with `git grep` before deliverable 4 (verify-at-outline).
- HYPOTHESIS: `report.subject.epic_ended` repeats the epic name the same way — read it at the outline and apply the same rule only if it does.
- Verify-first clause: re-read each site at the current HEAD before each deliverable (`main` moves by the plans that merge meanwhile: PLAN-48, 239, 193 and 140 touch `pm-operator`, `pm-api` messages and `ChatRoutes`); an issue that closed by itself is reported and dropped, never fixed twice.

## Expected Surface

- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java` — present at `0ccce1ba`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/resource/HarnessEnrolmentResource.java` — present at `0ccce1ba`
- HYPOTHESIS: the tests under `pm-api/src/test/java/de/planmarshall/api/resource/` — a test of the `@Nullable` contract is added or extended there (verify-at-outline; no class named `HarnessEnrolmentResourceTest` exists, the existing tests of the record are found by grep)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutRolesTest.java` — present at `0ccce1ba`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/epicview/EpicViewLevelTest.java` — present at `0ccce1ba`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/EndedWorkLevelTest.java` — present at `0ccce1ba`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc` — present at `0ccce1ba`
- OBSERVED: `doc/design/terminal-client/25-system.adoc` — present at `0ccce1ba`
- OBSERVED: `doc/design/terminal-client/17-projects.adoc` — present at `0ccce1ba`
- OBSERVED: `doc/design/shared/reports.adoc` — present at `0ccce1ba`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java` — present at `0ccce1ba`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java` — present at `0ccce1ba`
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties` — present at `0ccce1ba`
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties` — present at `0ccce1ba`
- OBSERVED: `pm-api/src/main/resources/messages/reports.en.properties` — present at `0ccce1ba`
- OBSERVED: `pm-api/src/main/resources/messages/reports.de.properties` — present at `0ccce1ba`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/projects/ProjectsExplorerLevelTest.java` — present at `0ccce1ba`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-246.txt` — present at `0ccce1ba`
- HYPOTHESIS: the test class of the report row (`ReportsLevel`, `ReportRoles`) and the screen-capture file for the new rows are named at the outline.

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: PLAN-140 (`pm-api` messages `start.*`, `ChatRoutes.java`, `pm-operator` chat dialogues; the shared catalogue directory only, different files), PLAN-48 (`pm-operator` verbs: `PlansCommand`, `PlanCommand`, `ProjectsCommand` JSON paths; the explorer row code is a different class), PLAN-193 and PLAN-239 (web only, no shared file). The disjointness gate decides at emit.
- Adjacent to: PLAN-63 (`verify-cli-presentation` reads the screens this plan corrects; run it after this plan), PLAN-243 (web residue, no shared file).

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-248-cli-grid-and-sonar-residue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates
and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

# PLAN-250: The terminal client closes the residue of its two machine-readable and grid landings: the explorer row, the report roles, the `--json` edges, and the stale design text

epic: ui-improvements
workstream: WS-05

> Staged plan spec, runbook lane. It carries the code and document residue of two shipped CLI plans that no staged plan owns: PLAN-248 `cli-grid-and-sonar-residue` (#779, `landings/PLAN-248.md`, Open Defect 17) and PLAN-48 D2 and D3 (#775, `landings/PLAN-48.md`, Open Defect 15). Staged 2026-12-09 on the operator's word (handle-open Q5, proposal 1 of 3: "1"). One plan, five deliverables. The verification plan `verify-cli-presentation` reads the result, so nothing here waits for it.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Read before the first edit:** `landings/PLAN-248.md` and `landings/PLAN-48.md`. Every anchor below was read at `main` `7811d888` by a read-only leaf on 2026-12-09 and CORRECTS the ledger where the ledger was wrong: the `StartRegistry` hunk is in `pm-mock-runtime`, not `pm-operator`; the dead branch of `PlanCommand` is at `:252-257`; the two `15-overview.adoc` lines are `:61` and `:99`; the explorer groups are described at `17-projects.adoc:58,109,286`. The plan re-reads each file at its own head before the first edit, confirms or refutes every claim, drops one that no longer holds, and records each in its progress record.
> **Not defects, left alone:** the `RecipeRef` defaults in `pm-mock-runtime/.../StartRegistry.java:391-398` repeat what the `RecipeRef` constructor already does (they exist to silence Sonar `java:S4449`, so a revert changes no behaviour and no test can fail on it: the hunk stays and is recorded as untestable); the `MachineReadableRulesTest` has 11 tests and the design names no count (only the landing said 9); the web live notice `relay-docs: ended: merged` names the plan once through `fromLabel` (the earlier worry was a misreading). The `status --json --help` locale claim is a lead (deliverable 3).

## Objective

The two CLI landings of 2026-12-08 and 2026-12-09 left small, certain gaps in the terminal client and in the design text beside it. This plan closes them: a long project id no longer cuts the need words out of an explorer row, and only the need words take the attention role; the report roles and the enrolment refusal say what they should and are pinned by tests that can fail; the `--json` verbs refuse and fail the one way the design states, name their options in one scheme, and are tested with generated input; the design text and the screen snapshots stop describing what the code no longer does; and the web app's report menus give two same-outcome reports different names.

## Deliverables

Specification: `doc/design/terminal-client/15-overview.adoc` § truncation and the project row; `doc/design/terminal-client/17-projects.adoc`; `doc/design/shared/project-explorer.adoc`; `doc/design/terminal-client/01-commands.adoc#machine-readable`; `doc/design/terminal-client/04-console.adoc`.

1. **The explorer row keeps its need words and colours only them (PLAN-248 residue)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - A long project id cuts the need words. `ProjectsExplorerLevel.java:329-355` puts the id in the TITLE cell (`:347`) and `needs you: N` first among the facts (`:335`); `RowLayout.java:216-223` (plain, below 100 columns) lets the title take the whole room and `:265-270` (`factsWidth`) clamps the facts to what is left, so an id of about 62 characters at 80 columns (about 42 at the 60-column minimum) leaves no width for the facts. The design says the facts give way first and ids are never cut (`15-overview.adoc:103,105`), which is the rule that produces this when the need words are among the facts.
   - Decision (the orchestrator's, confidence 72, recorded): the need words are the point of the explorer row, so they survive. Reserve their width: the title may not take the room the need words need (`room - width(needWords)`), the rest of the facts still give way first, and the id is shortened with the design's own ellipsis rule only when it alone exceeds what is left. State this in `15-overview.adoc` at the truncation bullets (`:103,105`) as the one exception. If the lane finds that this contradicts "ids are never cut" in a way the design cannot state cleanly, it stops and reports, never picks.
   - `ATTENTION` colours the whole facts cell (`ProjectsExplorerLevel.java:348,352`: `needs ? ATTENTION : MUTED` on the joined facts), while the printed list paints only the need words (`ProjectsCommand.java:323`) and the counts and age stay muted. Give the explorer row the same split: the need words in `ATTENTION`, the readiness `DONE`/`MUTED`/`ATTENTION` as the printed list does, the counts and the age `MUTED`. `RowLayout.Builder.cell(Kind.FACTS, ...)` (`:668-674`) can be called twice and the cells join with one space, so the dot separator sits inside one of the texts. Fix the `RowLayout` javadoc (`:34-37`) to say what it now does and add one sentence to `17-projects.adoc` naming the roles.
 - Done when:
   - A new `ProjectsExplorerLevelTest` method builds a project with a generated id of 70 or more characters and `needsOperatorCount = 2` and asserts `row.layout().compose(80, false)` and `compose(60, false)` contain `needs you: 2` (en) and `braucht dich: 2` (de); it fails at `7811d888` (evidence order: `test-first`).
   - `RowLayoutRolesTest.Explorer.needNamedInWords` (`:418-424`, which asserts `ATTENTION` for the whole facts text) is replaced by one asserting `ATTENTION` for the segment `needs you: 2` only and `MUTED` for the counts and the age (evidence order: `test-first`).
   - `grep -n "attention role on the facts" pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java` shows the corrected sentence (evidence order: `none`).

2. **The report roles and the enrolment refusal are pinned by tests that can fail (PLAN-248 residue)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - `ReportRoles.endedRole` (`pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java:64-68`) falls back from the `outcome`/`end` params to `endedTail(item.subject())` (`:101-110`, the words after `ended:` or `beendet:`), so a catalogue subject with no params still gets its role; only a subject with no marker, such as `failed: timeout`, gets none (`token()` `:116-123` cuts only at ` (` or the facts separator). The catalogue never produces such a subject, so this is accepted and stated, not fixed: the tests below document it. There is no `ReportRolesTest`; the roles are covered only for subjects with params (`RowLayoutRolesTest.endedPlanNamedOnce` and `endedOutcomeRole`, `:316-350`, `endedEpicRole` `:352-369`).
   - `ReportsLevel.java:198` colours the whole TITLE cell with `ReportRoles.subjectRole(report)` (and `ReportsCommand.java:190-194` the whole subject column). The PLAN-248 spec said "the outcome part"; the shipped code is the whole cell and nothing in the design says otherwise. State the shipped behaviour in the design sentence that describes the report row (find it in `doc/design/terminal-client/` beside the reports level) instead of changing the code.
   - `HarnessEnrolmentResource.java:177-181` (`pm-api`) refuses any missing member with the one fixed sentence "Missing required fields for HarnessEnrolmentResource: client, executable_path, version or sha256_digest", which names all four whichever one is missing. Make the message name only the missing member or members.
 - Done when:
   - A new `ReportRolesTest` (`@ParameterizedTest`, `@EnableGeneratorController`) with empty params expects: `PLAN_ENDED` subject `ended: merged (#214)` gives `DONE`; `ist beendet: abgebrochen` gives `DANGER`; `ended: no change` gives no role; a marker-less `failed: timeout` gives no role (documenting the accepted gap) (evidence order: `test-first`).
   - `HarnessRolesResourcesTest.harnessEnrolmentRefusesAMissingMember` (`:121-132`) becomes parameterized over the four members and asserts the message contains the omitted member's name and none of the other three; it fails at `7811d888` (evidence order: `test-first`).
   - The design sentence on the report row names the whole-title-cell role (evidence order: `none`).

3. **The `--json` verbs fail and are named one way, and their tests take generated input (PLAN-48 residue)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - **A runtime that drops between two reads.** `StatusCommand.java:129-134` returns `notRunning()` when the first read (`/status`) throws `RuntimeUnavailableException`, but `printStatusJson` (`:172-192`) reads `/projects/<id>` at `:174` (`context.runtime(false).send(...)`) outside that try, so a runtime that drops between the two reads ends as `{"error":"internal_fault",...}` exit 1 (`PmOperator.handleExecutionException` `:323-358`). Catch `RuntimeUnavailableException` for the detail read as well and answer `{"running":false}` exit 0, as the first read does. (Before PLAN-48 the detail read swallowed every `IOException` and handed back the status body; the new behaviour is right for a refusal and wrong only for an unavailable runtime.)
   - **The dead branch.** `PlanCommand.refuseOrThrow` (`:252-257`, javadoc `:250`) throws `OperatorRefusedException` when `json`, but both callers (`:276`, `:279`) are unreachable with `json == true` because `:269-274` throws first for a `--json` run with `--changes`, `--changes-file` or an activity flag. Replace both calls with `refuse(err, ...)`, delete the method and its `throws`; `MachineReadableRulesTest.changesWithJsonIsRefused` (`:138`) already pins the behaviour.
   - **One naming scheme for the `--json` option text.** `plan.option.json` (`operator.en/de.properties:887`, used at `PlanCommand.java:180`) follows the `plan.option.*` pattern while `questions`, `reports`, `projects` and `epic` use `operator.json.option.<verb>` (`:891-894`), and `status`, `system`, `needs` and `plans` (`StatusCommand.java:88`, `SystemCommand.java:82`, `NeedsCommand.java:46`, `PlansCommand.java:83`) have no `descriptionKey` and show an English literal under a German locale. Move `plan.option.json` to `operator.json.option.plan`, add `operator.json.option.status`, `.system`, `.needs` and `.plans` in en and de (same shape and tone as the four that exist), and give the four commands their `descriptionKey`.
   - **A lead, not a fix: `status --json --help` under `LANG=C`.** `PmOperator.machineReadable(args)` (`:205-219`) treats the run as machine-readable on `--json` alone, so the usage text of `--help` is written through the unconverted writer (`AsciiOutput.of` `:180-181` unwraps it). `LANG=C` resolves to `en`, whose usage is mostly ASCII, so this matters only if the English usage carries a non-ASCII glyph. The plan runs the case first: in `AsciiOutputPromptsTest` run `status --json --help` under `langCEnv()` and call `assertAllAscii` on standard out. If it fails, `--help` and `-h` stop counting as machine-readable in `machineReadable(...)`; if it passes, nothing changes and the landing message says `not reproduced`.
   - **Tests that take input.** `RefusalJsonDocumentTest` (9 tests) has no `@EnableGeneratorController` and literal input. Add it and draw the input from `Generators`: the verb words (`"status"` `:40,94`, `"test"` `:127`), the unknown wire code `"some_new_code"` and message `"new"` (`:48`, a code-shaped lowercase token matching `CODE_SHAPED`), the legacy sentence `"No route matched for GET /api/v1/projects"` (`:56`; the expected `message("en")` is the literal prefix `The runtime refused: ` plus the input), the unreadable body `"<html>upstream</html>"` (`:81`), the local-condition message (`:87`), the fault message and gate message (`:110-111`, expected at `:115,117`), and the `ApiErrorCode.CONFLICT` choice (`:40,94`, from the enum with the expectation `code.wire()`). The wire words (`conflict`, `refused`, `route_missing`, `unreadable`, `project_not_enrolled`, `internal_fault`, `operator_checks`), the field names `error` and `message`, the prefix `The runtime refused: ` and the HTTP statuses stay literal: they are the contract.
 - Done when:
   - A `MachineReadableRulesTest` case: a fixture that answers 200 on `/api/v1/status` and drops the connection on `/api/v1/projects/<id>`, run as `status --json --project <id>`, prints exactly `{"running":false}` with exit 0; it fails at `7811d888` with `internal_fault` (evidence order: `test-first`).
   - `grep -n refuseOrThrow pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` finds nothing, and the existing `changesWithJsonIsRefused` passes (evidence order: `none`).
   - A test over `PmOperator.rootCommandLine(...)` walks every subcommand's `--json` option and asserts its description key resolves in `en` and `de` and matches `operator.json.option.<verb>`; it fails for `status`, `system`, `needs` and `plans` at `7811d888` (evidence order: `test-first`).
   - `grep -nE '"(some_new_code|new|the file is gone|no terminal|The condition holds\.)"' pm-operator/src/test/java/de/planmarshall/operator/RefusalJsonDocumentTest.java` finds nothing and `grep -n EnableGeneratorController` finds the class annotation (evidence order: `none`).
   - The `--help` case is recorded as `fixed` or `not reproduced` in the landing message (evidence order: `none`).

4. **The design text and the screen snapshots say what the code does (PLAN-248 and PLAN-48 residue)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What:
   - **`01-commands.adoc#machine-readable`** (`:168-221`). The sentence at `:218` says a stopped runtime answers `plans --json` with `{"running":false,"projects":[],...}` and `status --json` and `system --json` with `{"running":false}`. It must also say: `plans --json --ended` and `status --ended --json` print the short `{"running":false}` (`StatusCommand.java:271-285`, `:738-746`), and the verbs that start the runtime on demand through `context.runtime(true)` (`questions`, `reports`, `projects --list --json`, `needs`, `epic`, `plan`, `find`) never report a stopped runtime. `04-console.adoc:182` ("it starts the runtime on demand like every verb") is false for `status`, `system` and `plans --json`: correct it.
   - **The explorer.** `17-projects.adoc:47-56` shows only `All projects · by name`; the groups Being added, Favourites and Recent are gone from the wireframe (removed by #779) while `:58`, `:103`, `:109` and `:286` and `shared/project-explorer.adoc:40-41` still describe them. Decide by reading the code what the explorer renders today (`ProjectsExplorerLevel`) and make the wireframe and the prose agree with it: if the groups are gone in code, delete their prose and the shared design's rows; if they are drawn, restore the wireframe (it must equal the capture `pm-operator/src/test/resources/screen-captures/PLAN-248.txt`). The wireframe also shows `pm-mcp-clients` without the favourite star that `:64` shows.
   - **Stale lines.** `shared/project-explorer.adoc:69-70` describes the need cell as "the marker with its count and its first reason", but the terminal draws `needs you: N` words (`ProjectsExplorerLevel.java:333-337`): add a sentence for the terminal. `17-projects.adoc:359` shows `needs you: 2 · decision` and `:362` `needs you: setup`, but the printed list prints `ready   needs you: 2   3 plans · 1 epic   <age>` and `setup needs: <summary>   needs you: 1` (`ProjectsCommand.java:319-343`): align both. `15-overview.adoc:152` names the marker `landing failed`, the code draws `! landing` (`overview.needs.short.landing_failed`, `OverviewFormatting.java:357`; the long key is still used by the printed tree, `StatusCommand.java:681`): correct the sentence; the `By epic` wireframe (`:136-146`) is still the pre-grid layout: redraw it from a current capture. `15-overview.adoc:61` and `:99` already agree with the code and stay.
   - **Snapshots.** `doc/claude_review/cli/resources/screens/reports-printed.txt:4` and `cleanup-console.txt:70,72` still show the old subject text (`fix-relay ended: merged (#214)`, `docs-typo ended: no change`, the plan name repeated); `projects-explorer.txt` shows the old fact order. Regenerate them from a current run of the printed reports, cleanup console and project explorer through the screen capture harness (`27-tui-testing.adoc`), or, where a regeneration is not possible, edit the lines by hand and say so in the landing message. The other November snapshots (`overview-by-plan.txt`, `overview-80x24.txt`, `overview-what-waits.txt`, `system-view.txt`) stay and are listed in the landing message as dated.
 - Done when:
   - `grep -rn "needs you: [0-9] · decision\|needs you: setup" doc/design` finds nothing; `grep -n 'marker `landing failed`' doc/design/terminal-client/15-overview.adoc` finds nothing; `grep -n "like every verb" doc/design/terminal-client/04-console.adoc` finds nothing (evidence order: `none`).
   - `grep -rn " ended: " doc/claude_review/cli/resources/screens/reports-printed.txt doc/claude_review/cli/resources/screens/cleanup-console.txt` finds no line that repeats the plan name before `ended:` (evidence order: `none`).
   - `grep -n "Being added\|Favourites\|Recent" doc/design/terminal-client/17-projects.adoc` finds the groups in the wireframe and the prose together, or in neither (evidence order: `none`).
   - `01-commands.adoc:218` names `--ended` and the on-demand verbs (evidence order: `none`).

5. **The web report menus give two same-outcome reports different names (PLAN-248 residue, web)**
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - Since #779 the subject of an ended-plan report is `ended: merged`, without the plan name (`pm-api/.../reports.en.properties:39`, `reports.de.properties:39`; before it read `{plan} ended: {outcome}`). `ReportsView.svelte:1020-1023` (`rowMenuLabel`, `Report actions: <subject>`, whose docstring says "carrying the subject so two menus differ") and `:1107-1111` (`bodyToggleLabel`, `<action>: <subject>`) therefore give two ended reports with the same outcome the same accessible name. Add the origin, as the arrival notice does through `fromLabel` (`:563-566`: `from.plan`, else `from.epic`, else `from.project`), to both labels. The arrival notice itself reads `relay-docs: ended: merged` (a double colon): leave it; it is correct and the name stays once.
   - Stale fixtures still use the old subject text: `ReportsView.test.ts:544`, `:667`, `:680` (`relay-docs ended: merged`, `fix-relay ended: merged`). Feed them what the engine sends now.
 - Done when:
   - A new `ReportsView.test.ts` case dispatches two `plan.ended` reports with the same outcome and different `from.plan` and asserts the two `row-menu` accessible names and the two body toggles differ and each contains its origin; it fails at `7811d888` (evidence order: `test-first`).
   - The three stale fixtures read the current subject text and the suite passes (evidence order: `none`).
   - **Sonar:** the pull request's open new-code issues and the security hotspots still to review are read at the head after the push and stated as `sonar_open_new_issues=N` (`unknown` for a failed read, never `0`), with the rules left open.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29)**, for deliverable 5 only. Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle, so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop on it.
- **Modern Web Guidance (the operator, 2026-11-29)**, for deliverable 5 only. Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); not on the `Skills:` lines for the same reason.
  - Use only its `search` and `retrieve`, with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
  - Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
  - A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report, with the id and one line each. A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head: `./mvnw -pl pm-api,pm-mock-runtime,pm-operator verify` and `… -Pintegration-tests`; `./mvnw -pl pm-web-app verify`; the full `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed. Run the `-Ppre-commit` command yourself, as written, and name its log in the landing report. No `javac` and no ad-hoc verifier class.
- **Ports of this plan:** mock web port `22500`, app port `22501` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Terminal check** through the screen capture harness (`27-tui-testing.adoc`) for deliverables 1 and 4, in `en` and `de`, saved as `pm-operator/src/test/resources/screen-captures/PLAN-250.txt` (the explorer at 80 and 60 columns with a long id; the printed reports and the cleanup console). The web check of deliverable 5 uses the Playwright MCP server of `opencode.json` per `AGENTS.md` § Browser checks (the reports view with two ended reports, before and after, named `{plan}-{target}-{before|after}` under `.plan/temp/playwright-mcp/`); without it that check is NOT met, a blocker, never replaced by a unit test.
- **Code standards of `CLAUDE.md`:** every new text en and de through the catalogue; test input from `Generators` with `@EnableGeneratorController` (the expected contract value stays literal); never catch or throw generic `Exception`/`RuntimeException`; package-private over public; no `System.out`/`System.err` except where a CLI writes its own output; no new dependency or plugin; pre-1.0, no compatibility shim; no timer wait in a test. Tests never read documentation (ADR 002).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commit each red test before its fix**, so the test-first order shows in the history. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the `--help` case as `fixed` or `not reproduced`, and which snapshots were regenerated and which edited by hand. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: the explorer row puts the id in the title and the need words first in the facts, and the plain layout lets the title take the whole room — read at `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java:329-355`, `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java:216-223,265-270`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the explorer colours the whole facts cell and the printed list only the need words — read at `ProjectsExplorerLevel.java:348,352`, `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java:323`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: `endedRole` falls back to the subject tail, so a catalogue subject without params gets its role, and the title cell takes the role whole — read at `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java:64-68,101-123`, `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java:198`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the enrolment refusal names all four members whichever is missing, and the test only asserts a prefix — read at `pm-api/src/main/java/de/planmarshall/api/resource/HarnessEnrolmentResource.java:177-181`, `pm-api/src/test/java/de/planmarshall/api/resource/HarnessRolesResourcesTest.java:121-132`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the `StartRegistry` recipe defaults repeat the `RecipeRef` constructor and no test can fail on a revert — read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java:391-398`, `pm-api/src/main/java/de/planmarshall/api/start/RecipeRef.java:51-52`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the detail read of `status --json --project` is outside the try that answers `{"running":false}` — read at `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java:129-142,172-192`, `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:323-358`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: `PlanCommand.refuseOrThrow` has no reachable caller with `json == true` — read at `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:250-257,269-279`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the `--json` option text is split between `plan.option.json` and `operator.json.option.*`, and four commands have no description key — read at `pm-api/src/main/resources/messages/operator.en.properties:887,891-894`, `StatusCommand.java:88`, `SystemCommand.java:82`, `NeedsCommand.java:46`, `PlansCommand.java:83`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: `RefusalJsonDocumentTest` has no `@EnableGeneratorController` and literal input — read at `pm-operator/src/test/java/de/planmarshall/operator/RefusalJsonDocumentTest.java:40-127`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- HYPOTHESIS: `status --json --help` under `LANG=C` writes usage text with a non-ASCII glyph unconverted — confirm/refute with the `assertAllAscii` test in `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputPromptsTest.java` (verify-at-outline; the leaf read the wiring, nobody ran it)
- OBSERVED: the design sentence of the stopped runtime omits `--ended` and the on-demand verbs, and `04-console.adoc` says every verb starts the runtime — read at `doc/design/terminal-client/01-commands.adoc:218`, `doc/design/terminal-client/04-console.adoc:182`, `StatusCommand.java:271-285,738-746`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the explorer wireframe lost its groups while the prose and the shared design still describe them — read at `doc/design/terminal-client/17-projects.adoc:47-58,103,109,286`, `doc/design/shared/project-explorer.adoc:40-41`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: stale lines and snapshots as listed in deliverable 4 — read at `doc/design/shared/project-explorer.adoc:69-70`, `17-projects.adoc:359,362`, `15-overview.adoc:136-152`, `doc/claude_review/cli/resources/screens/reports-printed.txt:4`, `cleanup-console.txt:70,72`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the two web report-menu labels carry only the subject, which no longer names the plan — read at `pm-web-app/src/lib/views/ReportsView.svelte:1020-1023,1107-1111,563-566`, `pm-api/src/main/resources/messages/reports.en.properties:39`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- Verify-first clause: the line numbers were read at `7811d888`; PLAN-74 and PLAN-24 (documents only) run beside this plan, and PLAN-74's surface includes design documents of the terminal client. Re-read every anchor at the head before scoping; a claim that no longer holds is dropped and recorded, never fixed on a belief.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/projects/ProjectsExplorerLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutRolesTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/reports/ReportRolesTest.java` (created by this plan)
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/resource/HarnessEnrolmentResource.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/resource/HarnessRolesResourcesTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/json/MachineReadableRulesTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/RefusalJsonDocumentTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputPromptsTest.java`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-250.txt` (created by this plan)
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.test.ts`
- OBSERVED: `doc/design/terminal-client/01-commands.adoc`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/17-projects.adoc`
- OBSERVED: `doc/design/shared/project-explorer.adoc`
- OBSERVED: `doc/claude_review/cli/resources/screens/reports-printed.txt`
- OBSERVED: `doc/claude_review/cli/resources/screens/cleanup-console.txt`
- OBSERVED: `doc/claude_review/cli/resources/screens/projects-explorer.txt`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at staging, to be re-run at emit): see the recorded decision of 2026-12-09; the running documentation plans may share terminal-client design documents, which is documents only and never a block. Whichever plan merges second merges `main` and keeps both changes.
- Adjacent to: the verification plan for the CLI presentation (it reads the result of this plan and the operator-channel decision record), the seventh-phase and digit-key decisions (web, operator-bound), and the `RecipeRef` defaults in the mock runtime (left alone, see the header).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-250-cli-landing-residue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

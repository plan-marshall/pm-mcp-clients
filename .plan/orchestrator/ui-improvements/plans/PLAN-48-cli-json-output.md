# PLAN-48: Terminal: JSON for Scripts

epic: ui-improvements
workstream: WS-05

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE. PLAN-224 (#676) shipped: the wait on it is spent. Q-26 (pass-through vs client envelope; `find --json`; `--watch` with `--json`; the JSON when the runtime is not running) is still the operator's (DS-6 is not recorded).
> - D1 is open and independent of Q-26: `plans --json` still delegates to `status` (`PlansCommand:44,93,130-133`, pinned by `TuiCapabilityIT:354`) while `15-overview.adoc:20` promises one document of projects, plans, epics and needs; decide at outline whether `status --json` is covered. D1 can ship alone.
> - D2 is partly done: `--json` exists on `needs`, `status`, `system`, `plans` and the console recognises it (`PmConsole:546`). Open: `questions`, `reports`, `projects --list`, `epic <id>`, `plan <id>`, `find` (decide), JSON errors on stderr, and the JSON for "runtime not running" (`system --json` prints human text with exit 0). `needs`/`status`/`system` become hardening only.
> - D3 is open: no schema and no verb / terminal-mode / printed-mode / JSON table in `01-commands.adoc:85,128`; `03-dialogues.adoc:276` "There is no machine-readable output" contradicts `15-overview.adoc:20` and is amended. Link enumerations, never copy them (PLAN-199).
> - Stale: the `json/` test directory is created by this plan; "needs becomes hardening" (`NeedsOperatorKind.fromWireOrOther` exists); the PLAN-77 and verify-first clauses; the terminal-check clause: a PTY merges stdout and stderr, use process-level ITs (`PmOperatorProcessIT:398-410`).
> - Not a merge candidate with 44 or 50 (10 deliverables together; 48 does not touch the renderers). Overlap: the running PLAN-213 touches `QuestionsCommand` and `AnswerCommand`: run after 213 has merged.

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): D1 (`plans --json` as one document, `PlansCommand:44,93,130-133`) ships ALONE first; D2 and D3 wait for the operator's Q-26. After PLAN-213 has merged.

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Landing note 2026-12-04:** PLAN-233 (#714 `9a0b4478`) landed: 11 `pm-operator.plan.<sub>.usage.description` keys were added at the end of `operator.de|en.properties` (after `:887`); `PlanCommand.java` itself was not touched; expect a line-level conflict at the end of both catalogues.

> **Operator decision 2026-12-06** (handle-open, decision (g), the operator: "1"): deliverable 4 is folded in: the console `--json` bypass of PLAN-240's landing (L2-1). `AsciiOutput.java` and `AsciiOutputTest.java` join the surface. D1 still ships alone first.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claim 1 contradicted, already re-scoped). D1 (`plans --json`) alone is emit-ready; D2 and D3 wait on the Q-26 decision. Facts that bind over the body once it is emitted:
>
> - **Anchors moved:** `StatusCommand` option `:78`, json print `:136-151` (`printStatusJson`); `SystemCommand` option `:72`, not-running `:83-88`; `PmConsole` `--json` check `:547`; `TuiCapabilityIT` pin `:355-365`; `PmOperatorProcessIT` system json `:402-422`; `NeedsCommandTest` `:129,148`; `NeedsOneCountTest` `:121,171`; `OverviewCommandTest` `:570-583`; `PmOperatorTest` `:274,301`. Unchanged: `PlansCommand:44,93`, `NeedsCommand:45,69-73`.
> - Surface additions: `AsciiOutput.java`, `AsciiOutputTest.java` (and `OverviewCommandTest.langCPrintsAsciiOnEveryPrintedPath` `:302`). The PLAN-77 clause is stale (the CUI test dependencies are in every module); `@NullMarked` also covers `pm-api` now (PLAN-238).
> - **PLAN-240 landing defect in this territory (open decision (g)):** in the console, `PmConsole.java:160,534,555` wraps the writer in `AsciiOutput.of`, and `PmOperator.java:178-180` returns that already-wrapped writer for `--json` (`AsciiOutput.java:50-54`), so `status|plans|needs|system --json` typed in the console is glyph-substituted under `LANG=C`. The deliverables as written do NOT cover it and do not conflict with it. If folded: "console `--json` is never glyph-substituted (stdout AND the JSON error stream; `PmOperator.java:180` always wraps stderr), console path tested under `LANG=C` on the bytes". In the console `execute` receives `out, out`, so "JSON on stderr" cannot be separate there: state that.
> - Dependencies: PLAN-224 (#676), PLAN-213 (#699) shipped; PLAN-233 (#714) shipped: expect a conflict at the end of both `operator.*.properties` catalogues. No running plan shares a file.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). `NeedsCommand` exists with `--json` (claim 1, rescoped), `plans --json` still delegates to `StatusCommand` (`PlansCommand.java:144`); D2 and D3 still wait on the operator's Q-26 (wire pass-through or client envelope); D4 runs after the running PLAN-241, with which it shares `PmConsole`, `PmOperator` and `AsciiOutput` (declared). The 31 present paths exist; `pm-operator/src/test/java/de/planmarshall/operator/json/` is to be created.

> **Landing note 2026-12-07 (D1 landed alone, #760 `6ae19160`; `landings/PLAN-48-D1.md`; binds over the body and the earlier notes where they differ).** The runbook lane shipped D1 as the operator's order says. `plans --json` now prints one document of exactly `projects`, `plans`, `epics`, `needs` (`PlansCommand.java:163-198`, `fetchNeeds` over every page, `--project` filtering), a missing runtime prints `{"running":false}` (the `status --json` precedent, a Q-26 sub-answer: whether the stopped case carries the four empty collections is the operator's), a refused read prints nothing on stdout and exits 1. `PlansJsonSchemaTest` (`pm-operator/src/test/java/de/planmarshall/operator/json/`) exists. The next run carries **D4 and D5 only**: D2 and D3 still wait for the operator's Q-26 (DS-6 unrecorded), and the lane does not start them. D4's ordering gate (PLAN-241) is met; re-read `PmConsole.java:160` and `AsciiOutput` at emit (PLAN-241 and PLAN-244 changed that area). `15-overview.adoc:20` is half-true until D2/D3 amend it (`status --json` keeps the status body).

> **Landing note 2026-12-07 (PLAN-50 landed, #763 `2a139b34`; `landings/PLAN-50.md`):** `RowLayout` and the grid exist in `tui/`; `TuiRowText` is deleted; the printed process tree now appends the task outcome (`PlanCommand`, `· success` in `plan-view.transcript`). `PmConsole.java` and `AsciiOutput.java` were NOT touched by that PR, but `TuiLayout.java`, `TuiRow.java` and the overview and plan-view levels changed: re-read every D4 anchor at emit. The run carries **D4 and D5 only** (D2 and D3 wait for Q-26).

> **Operator decision 2026-12-08 (Q-26, the operator: "as proposed"; binds over the body and every earlier note where they differ; it releases D2 and D3 of this spec, which no running lane carries).** (1) Pass-through for the verbs that already pass the runtime's document through (`status`, `needs`, the other listing verbs); the typed document stays only where D1 made it (`plans --json`). (2) `find` gets no `--json`, and `--watch` combined with `--json` is refused: both answer with the JSON error `{"error": "<code>", "message": …}` on stderr that D2 specifies, and a non-zero exit. (3) The stopped runtime prints the four empty collections with `"running": false` (`{"running":false,"projects":[],"plans":[],"epics":[],"needs":[]}`), so a script needs no special case; the schema test of `plans --json` and the document of D3 follow. D2 and D3 are not emitted: the running lane carries D4 and D5 only, so they wait for the operator's word to stage a lane (a new plan or a split is the operator's).

> **Landing note 2026-12-08 (D4 and D5 landed, #768 `98181a65`; `landings/PLAN-48-D4D5.md`; binds over the body and the earlier notes where they differ).** D4 and D5 are SHIPPED; their deliverables stay in the list only as the record and the next run does NOT start them. D4's Done-when 2 was not met as written (it names the JSON error body, which is D2's) and moved into D2 below. The next run carries **D2 and D3 only**, under the operator decision of 2026-12-08 (Q-26). Facts for the run: the console already gives a `--json` run the raw writer for both streams (`PmOperator.execute`, `machineReadable(args)`), so D2's new verbs (`status`, `needs`, `questions`, `reports`, `projects --list`, `system`, `epic <id>`, `plan <id>`) inherit it; `plans --json` entries carry `project_id` (additive, last key), `plans --json --ended` prints the runtime's ended document; `needs` entries name their project as `project.id`; `15-overview.adoc:20` is half-true. The row is `staged` again, not `shipped`.

## Objective

Fix `plans --json` and add `--json` with stable, documented, schema-tested fields to every listing verb; errors as JSON on stderr (CLI-UX-S-06; CLI-UX-P-07).

Source of this plan (read before scoping):

- `doc/claude_review/cli/ux/plan.adoc#CLI-UX-S-06`
- `doc/claude_review/cli/ux/proposals.adoc#CLI-UX-P-07`

## Deliverables

1. **plans --json**
   - What: Prints projects, plans, epics and needs, not the status.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - A schema test of `plans --json` (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work`: stdout of `plans --json`, `status --json`, `needs --json` and stderr of a refused `--json` request; before and after captures recorded (evidence order: `none`)
2. **--json on listing verbs**
   - What: `status`, `needs`, `questions`, `reports`, `projects --list`, `system`, `epic <id>`, `plan <id>`; no reason line on stdout; errors `{"error": "<code>", "message": …}` on stderr.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - One schema test per verb (evidence order: `test-first`)
     - A refused `--json` request typed in the console prints the JSON error body `{"error": "<code>", "message": …}` on stderr unconverted under `LANG=C` (the Done-when D4 could not meet, because the body is this deliverable's; evidence order: `test-first`)
     - A `--json` usage error under `LANG=C` is converted to ASCII on stderr, pinned by a test that fails when the conversion in `PmOperator.handleParameterException` is dropped (evidence order: `test-first`)
     - The stopped runtime, `find` and `--watch` follow the operator decision of 2026-12-08 above: the four empty collections with `"running": false`, no `find --json`, and `--watch` with `--json` refused with the JSON error and a non-zero exit, each pinned by a test (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work`: stdout of `plans --json`, `status --json`, `needs --json` and stderr of a refused `--json` request; before and after captures recorded (evidence order: `none`)
3. **Schemas documented**
   - What: The schemas in `01-commands.adoc`.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The schemas state `project_id` of every `plans` and `epics` entry (nested epic plans included), that the `needs` entries name their project as a nested `project.id` instead, what `plans --json --ended` prints, and the stopped-runtime document; `15-overview.adoc:20` is corrected so that it no longer says `status --json` gives the four-key document (evidence order: `none`)
     - The document passes `doc-review` (under the runbook lane its checker `trace.py` does not run, so `pm-documents:ref-documentation` `docs review` and `pm-documents:ref-asciidoc` `validate` and `verify-links` stand in for it, clean, as PLAN-06 and PLAN-07 ran them) (evidence order: `none`)
4. **The console never glyph-substitutes machine-readable output** (PLAN-240 L2-1, major; folded in by the operator on 2026-12-06, handle-open decision (g)). In the interactive console `PmConsole.java:160` wraps the writer in `AsciiOutput.of`, `:534` and `:555` hand it to `PmOperator.execute` as stdout AND stderr, and `PmOperator.java:178-180` returns that already-wrapped writer for a `--json` run (`AsciiOutput.java:50-54`), so `status --json`, `plans --json`, `needs --json` and `system --json` typed in a `LANG=C` console are glyph-substituted while the one-shot `pm-mcp status --json` is correct. A machine-readable run gets the raw terminal writer (unwrap in the console, or give `execute` the unwrapped writer), the JSON error stream of deliverable 2 is exempt as well (`PmOperator.java:180` wraps stderr unconditionally), and the spec states that in the console stdout and stderr are one stream, so "errors as JSON on stderr" cannot be separate there. Done-when: a test drives the console path (`PmConsole.run`) with `status --json`, `plans --json`, `needs --json` and `system --json` under `LANG=C` and asserts the captured bytes equal the one-shot output of the same verb (evidence order: `test-first`); a test of a refused `--json` request in the console asserts the JSON error body is unconverted under `LANG=C`.
   - Folded 2026-12-07 (handle-open item PLAN-241 L3-1, orchestrator, confidence 72, threshold 70; the same ASCII-writer rule, the other direction): `WebCommand.java:701` prints the German `operator.devices.revoke_help` (`operator.de.properties:267`, `bestätigt`, `Änderungen`) through `termOut.println`, around the converting writer, while the prompt of the same `confirm()` (`:687`) is converted; the line goes through `AsciiOutput.text(context, …)` like the prompt. Done-when addition: a test in `AsciiOutputPromptsTest` drives the revoke confirm with an unconfirmed answer under `LANG=C` and the interface locale `de` and asserts every emitted byte is below 0x80 (evidence order: `test-first`).
   - What: One writer rule for machine-readable runs, in the console as in the one-shot path.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing

5. **`plans --json` repair after the first landing** (the two majors of `landings/PLAN-48-D1.md`; folded in by the orchestrator on 2026-12-07, handle-open rule, confidence 78)
   - What: Four repairs to what #760 shipped, the top-level keys staying exactly `projects`, `plans`, `epics`, `needs`:
     - Every entry of `plans` and of `epics` names its project (L2-1): the document concatenates every project's detail (`PlansCommand.java:175-179`) and `ActivePlanSummary` and `ActiveEpicSummary` carry no project id, so a consumer cannot tell the project of a plan, and one `plan_id` in two projects is ambiguous. A `project_id` field next to the existing keys is the minimal form; nesting per project would change the shape and is Q-26's, so it is not done here. Decide at outline whether the id is added to the two `pm-api` summary records or only in the client's map, and report the choice.
     - `PlansJsonSchemaTest` carries `@EnableGeneratorController` and draws its input data (project ids, page counts, scenario names, `:163-179`) from `Generators`; the expected values of the contract stay literal (L2-2).
     - A real refusal is proved in the captures (Done-when 2 of D1): the lines of `pm-operator/src/test/resources/screen-captures/PLAN-48.txt` that say "refused" run `plans --json --no-such-option`, a usage error (exit 2); the capture of a refused READ (exit 1, stdout empty, the refusal on stderr) is added, and the wording of the file is corrected.
     - `plans --json --ended` (the ended-work document, `status --ended --json`) has a test that pins it, and the `--json` help text and the class Javadoc (`PlansCommand.java:45-52`) say so.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - A schema test with two projects that share one `plan_id` fails at `6ae19160` (it cannot tell them apart there) and passes at the head: every entry of `plans` and `epics` names its project (evidence order: `test-first`)
     - `PlansJsonSchemaTest` carries `@EnableGeneratorController` and no hand-written literal is input data (holds at the head; checked by reading)
     - The refused-read case is shown by a capture or the process-level IT of `PmOperatorProcessIT.plansJsonRefusalSplitStreams` at the head, and `PLAN-48.txt` no longer calls a usage error a refusal (evidence order: `none`)
     - A test of `plans --json --ended` holds at the head (evidence order: `none`)

## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- Build and test through Maven only (CLAUDE.md). Beside the lane's build gate, these module builds pass at the head: `./mvnw -pl pm-operator verify -Pintegration-tests`.
- No new dependency or plugin unless this spec names it as approved by the operator.
- CUI standards (`CLAUDE.md`, `PLAN-77`): a test that takes input data draws it from `Generators` with `@EnableGeneratorController` (the expected value of a contract stays literal); a log call at INFO or above goes through a `LogRecord` of the module's own `LogMessages` class (one per module that logs, never one for the repository) with a `LogAsserts` test; `@NullMarked` applies in a module that declares JSpecify (`pm-operator`, `pm-mock-runtime`); until `PLAN-77` has landed the test-scope CUI dependencies are missing in `pm-api`, `pm-exec`, `pm-relay` and `pm-mock-runtime`, and a test there follows plain JUnit and reports the departure, never adds the dependency itself.
- Java 25, Lombok, records; no generic `Exception`/`RuntimeException`; JUnit 5 only, no Mockito (CLAUDE.md).
- Every new operator text goes through `MessageCatalogue` into `operator.en.properties` and `operator.de.properties`.
- `pm-operator` may not depend on `jackson-databind` if the build rules forbid it; write JSON with the streaming API the project already uses.
- Terminal check of the rendered output through the screen capture harness of `cli-pty-dialogue-harness` (`ScreenCaptureIT`, command line in `doc/design/terminal-client/27-tui-testing.adoc`): write this plan's captures to `pm-operator/src/test/resources/screen-captures/{plan}.txt`, run the set BEFORE the change and copy `pm-operator/target/screens/{plan}/` to `.plan/temp/terminal/{plan}/before/`, then run it AFTER and copy to `.../after/`. Capture at 120 × 30 and 80 × 24 in `en_US.UTF-8` and `de_DE.UTF-8` unless the target names other sizes or environments. Read every `.txt` and `.attrs.txt` with the file tools and compare them with the deliverable; the screen text shows no raw id, link name, state id, `-` placeholder, ISO time or HTTP status, and no text of a previous level. Never run `pm-operator` in the agent's own shell: the operator gate refuses a coding agent by design (`PM-SEC-3`) and is never worked around; only the harness, which clears the environment like every PTY test, runs it. If the harness is not available, the terminal Done-when clauses are NOT met — a blocker, never skipped.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks.

## Claim Labels

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/cli/ux/plan.adoc#CLI-UX-S-06`, `doc/claude_review/cli/ux/proposals.adoc#CLI-UX-P-07` — read at `doc/claude_review/cli/ux/plan.adoc`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/claude_review/cli/ux/plan.adoc:56-57 CLI-UX-S-06; proposals.adoc:125-126 CLI-UX-P-07
- Re-grounded note at HEAD 94bbefe1 (cleanup 2026-11-02): --json already exists on StatusCommand, PlansCommand and SystemCommand; NeedsCommand and the json/ test dir are still absent (created by this plan, correct). PLAN-26 put 'system' on one SystemView model with exit 1 on refused read: the system --json schema should be built from it.
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: yes | evidence: --json exists on NeedsCommand:45-46,69, PlansCommand:44, StatusCommand:78, SystemCommand:72, PmConsole:547; absorbed by the Re-grounding 2026-12-06 note (claim 1 contradicted, pass-through)
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 1 (that `needs` and the other verbs have no `--json`) is refuted: `NeedsCommand` carries `--json` (`NeedsCommand.java:45`, raw pass-through `:69-73`), and so do `PlansCommand.java:44`, `StatusCommand.java:76`, `SystemCommand.java:70` and `PmConsole.java:543`. The `json/` test directory is still absent, and the Questions, Reports, Projects, Epic and Plan commands still have no `--json`. The scope is those verbs and the test directory; `NeedsCommand` is not re-done, and its flag is the pattern to follow.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/json/` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `doc/design/terminal-client/01-commands.adoc` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorActs.java` — present at HEAD aa3a9be3
- OBSERVED: `doc/design/terminal-client/01-commands.adoc` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorRefusedException.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorProcessIT.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TuiCapabilityIT.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/NeedsCommandTest.java` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/SystemCommandTest.java` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/NeedsOneCountTest.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OverviewCommandTest.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ReadVerbExitCodesTest.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `doc/design/terminal-client/15-overview.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorTest.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AsciiOutput.java` — present at `89d3df45` (added by decision (g), 2026-12-06)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputTest.java` — present at `89d3df45` (added by decision (g), 2026-12-06)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java` — present at `4ef04193` (added by the handle-open fold of 2026-12-07, PLAN-241 L3-1)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputPromptsTest.java` — present at `4ef04193` (added by the handle-open fold of 2026-12-07, PLAN-241 L3-1)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/json/PlansJsonSchemaTest.java` — present at `6ae19160` (added by D1, #760); D5 edits it
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-48.txt` — present at `6ae19160` (added by D1, #760); D5 corrects it
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ActivePlanSummary.java`, `pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java` — present at `6ae19160`; D5 may add the project id here (decide at outline)

## Dependencies and Sequencing

- Depends on: PLAN-224, PLAN-241
- Dependency notes (cleanup 2026-12-07): PLAN-241 joins the declaration because D4 shares `PmConsole`, `PmOperator` and `AsciiOutput` with it and runs after it merges (the operator's order of 2026-12-06).
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): PLAN-224 (`cli-verb-modes-42a`, the successor of the superseded PLAN-42; the orchestrator, 2026-11-30). Takes over PLAN-42 D3: one table in `01-commands.adoc` with verb, terminal mode, printed mode and JSON, written against the modes the design states (help console-only, `epic <epic_id>` prints, `--print` on `plan` and `find` only; the operator's Q-24, 2026-11-29).
- Overlaps with: none known at staging
- Adjacent to: none

## Re-grounding 2026-11-07 (cleanup)

Checked at `aa3a9be3`. `NeedsCommand` is PLAN-36's alone (created there); `needs --json` belongs here only after PLAN-36 has landed: this plan builds on PLAN-36 for it, or drops it. `--json` exists on `StatusCommand` and `SystemCommand` only; `PlansCommand:44` declares it ("Prints the status as JSON"); there is no `operator/json/` test directory; the 22-verb tree has no `needs` verb.

## Re-grounding 2026-11-10 (cleanup, at `cc0d62af`)

This section supersedes the spec text and earlier notes where they differ.

- Claim 1 partly contradicted: `NeedsCommand` exists with `--json` (PLAN-36 #391; raw pass-through of page 1, `has_older`
  ignored; `NeedsOperatorKind.fromMap` throws on an unknown kind). Rescope `needs` to "harden the existing `--json`".
- D1 live bug corroborated: `plans --json` prints the STATUS (`PlansCommand.delegateToStatus`, `StatusCommand:101-116`)
  against `15-overview.adoc:20`; `TuiCapabilityIT:341-350` (`plansJsonStaysInline`) pins it.
- D2: `--json` present on status, system, needs; missing on questions, reports, `projects --list`, `epic <id>`,
  `plan <id>`; `find --json` (PLAN-84) neither included nor excluded — decide. `system --json` prints human text to stdout
  when the runtime is not running (`SystemCommand:79-85`) — define the not-running JSON for every verb. Errors as JSON on
  stderr need the error code from PLAN-30's renderer.
- **OPEN DECISION:** the `--json` schema is today the daemon's wire body passed through — document the API's schema, or
  re-emit a client envelope (no schema library; a hand-written schema test). `--watch` with `--json` unspecified.
- Docs: amend `03-dialogues.adoc:276` ("There is no machine-readable output") and the `01-commands.adoc` option lines.
- Terminal check: a PTY merges stdout and stderr (`PtySession` via `script(1)`): move the Done-when to process-level ITs
  (`PmOperatorProcessIT:398-410` pattern).
- Tests pinning current shapes: `TuiCapabilityIT:341-350`, `NeedsOneCountTest:97,144`, `OverviewCommandTest:461-478`,
  `NeedsCommandTest:107-130`, `SystemCommandTest:198-212`, `PmOperatorProcessIT:398-410`, `PmOperatorTest:335,362`,
  `ReadVerbExitCodesTest`.
- Dependencies: add PLAN-30 and PLAN-36 (landed); chain 30 → 42 → 48. Stale: the PLAN-77 clause, the verify-first clause.
- Disposition: AMEND (schema decision); HOLD until PLAN-42 lands.

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Claim 1 contradicted: NeedsCommand exists with --json (NeedsCommand:45, PLAN-36 #391); json/ test dir still absent; plans --json still delegates to status (PlansCommand:93,130-133, pinned TuiCapabilityIT:355)
- Already done: `needs`, `status` and `system --json` exist (#391); hardening and the rest are open. `01-commands.adoc` is listed twice in the surface; the verify-first clause names a HYPOTHESIS that does not exist.

## Re-Grounding 2026-11-22 (cleanup, at `7b60cec0`)

Verdicts persisted per claim by `ui-improvements/cleanup` (`corpus set-verdict`, origin/main `7b60cec0`; sibling repos read at their local refs only). Contradicted claims are stamped `rescoped: yes` with the corrections below; read before the outline:

- Claim 1 contradicted (`rescoped: yes`): `NeedsCommand` EXISTS with `--json` (`NeedsCommand:45`); `--json` is on status, plans, system and needs; `fromMap` no longer exists (`NeedsOperatorKind.fromWireOrOther :89`). **`needs` becomes hardening**; still missing: questions, reports, projects `--list`, epic, plan, find. `plans --json` still delegates to the status (`PlansCommand:93,130-133`). `03-dialogues.adoc:276` ("no machine-readable output") contradicts `15-overview.adoc:20`.
- Earlier dependency note (superseded by the declaration above; PLAN-42 was superseded and PLAN-174 has landed): PLAN-42 (staged); PLAN-174 (running) touches `Refusal*`, `ReportsCommand`, `ProjectsCommand`, `EpicCommand`, `PlanCommand`. Open decision: schema as wire pass-through or client envelope.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- Claim 1 contradicted: `needs` exists with `--json` as the runtime's body passed through (`NeedsCommand.java:45,69-73`, PLAN-36 #391); `--json` is on `status`, `plans`, `system`, `needs` and the console (`PmConsole.java:545`); `plans --json` delegates to `status` and is pinned that way (`PlansCommand.java:130-133`, `TuiCapabilityIT.java:353-363`).
- **D1** (the `plans --json` bug) can ship alone.
- **Operator decision**: `--json` = pass-through of the runtime's body (decided de facto). Amend `03-dialogues.adoc:276` ("no machine-readable output"), which contradicts `15-overview.adoc:20`. D2 shrinks to `plans`, `questions`, `reports`, `projects --list`, `epic <id>`, `plan <id>`, `find` and errors as JSON on stderr; field lists by reference to the resources.
- **D3 schemas** must not freeze removed vocabulary: five off-track signals (no `over_size`/`outside_footprint`), 15 report kinds (no `epic.overlap_found`), wait reason `unreadable`, seven phases with `sanity-check` (#570): link the shared design's enumerations, never copy them; schema tests tolerate unknown values (`fromWireOrOther`). Held on PLAN-42.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:**
  - It waits on PLAN-42.
  - **Needs the operator's word:** does `--json` pass the runtime's body through (today's de facto behaviour, `NeedsCommand.java:69-73`) or use a client envelope? Also undecided: whether `find --json` is included, and what `--watch` with `--json` does.
- **Claim 1 contradicted:**
  - `--json` already exists on `needs` (`NeedsCommand.java:45`), `status` (`:76`), `system` (`:70`) and `plans` (`:44`), and in the console (`PmConsole.java:545`).
  - `plans` delegates (`PlansCommand.java:93,130-133`). There is no `json/` package.
- `15-overview.adoc:20` makes `status --json` and `plans --json` the same picture. `status --json` prints the body of `/api/v1/status` (`StatusCommand.java:119-147`). D1 likely covers `status --json` too: settle that at outline.
- The D3 schemas must not freeze the vocabulary PLAN-199 removed: predictions, `over_size`, `added_dependencies`. Link the enumerations; never copy them.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-48-cli-json-output.md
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

- Re-ground at `98cea294`: `NeedsCommand` gained `--page` and the beyond-the-end line (`operator.needs.page_beyond`); `NeedsOneCountTest`
  pins per-kind counts across four surfaces (`needs --json` keeps them); `NeedsOperatorKind.fromWireOrOther` exists — re-check the premise
  "`fromMap` throws on unknown".

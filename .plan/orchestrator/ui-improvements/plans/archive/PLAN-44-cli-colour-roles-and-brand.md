# PLAN-44: Terminal: Style and Glyph Classes, Colour Roles Applied, Brand Line

epic: ui-improvements
workstream: WS-05

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.
> Scope note (cleanup 2026-11-02): 6 deliverables reach the split guard. Kept as one plan because the style classes, the glyph classes and the colour roles share one set of files; the lane may split by deliverable at outline when a pull request would pass 100 files, and says so in the progress record.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE; not emitted until the operator's five design decisions (DS-4) are recorded: ASCII of the check mark (`ok` vs `+`); line drawing vs "no byte above 0x7F" (LANG=C, German umlauts); kind tints vs the five roles; greeting wording; `console.colour` (engine schema) or NO_COLOR/TERM=dumb only.
> - D4 (cell attributes in `AnsiScreen`) is DONE: `AnsiScreen.java:50` `record CellStyle(bold,dim,reverse,colour)` (PLAN-02 #232), written by `ScreenCaptureIT:168,178`. Drop it. D1 Style, D2 Glyphs, D3 the raw-escape guard, D5 roles applied and D6 the brand line are open (no `Style` or `Glyphs` class; a second glyph table in `pm-api NodeState.java:27-45`; raw ESC at `TuiKeyRegistry:119,124-125`, `TuiScreenDriver:555`, `TerminalSanitizer:43`, `TerminalTitle:23`, `PmConsole:615` (OSC 52), `:997` (OSC 9), `OverviewFormatting:318` (OSC 8)). The greeting on `main` is `operator.entry.runtime_running` (`operator.en.properties:136`), not the brand line.
> - Split (recommended, the operator's word needed): 44a = Style, Glyphs (absorbing `NodeState`'s table), the raw-escape guard and the literal migration; 44b = roles applied, the brand line, a styled-segment row model (`TuiRow` is one plain string; `TuiLayout:389,440` inverts whole lines), docs. Design the row model together with PLAN-50's `RowLayout`.
> - PLAN-42's wait is spent (PLAN-224, #676, shipped). Remove the PLAN-77 clause and the verify-first "HYPOTHESIS above" clause; refresh the `PmConsole` anchors; reconcile `16-plan-view.adoc:114` (PLAN-224: the changes list carries no colour of its own).
> - Overlap: the running PLAN-213 edits `AnswerCommand:234`, `QuestionsCommand:138`, `ConsoleNotice:584`, all in this plan's colour sites: 44b after 213 has merged (a rebase, different regions). No overlap with 192, 204, 212, 216.

> **Operator decision 2026-12-03** (handle-open walk, design choice 1 of 5, the operator: "1"; binds over the body and the cleanup note): the split into 44a and 44b is APPROVED (44a: Style, Glyphs absorbing `NodeState`'s table, the raw-escape guard, the literal migration; 44b: roles applied, the brand line, the styled-segment row model, docs; 44b after PLAN-213 has merged, and before PLAN-50) and the five DS-4 decisions are taken as the reviewer recommended: (1) the ASCII check mark is `+` (one cell; `NodeState.asciiGlyph`, `shared/plan-view.adoc:56-61`), `03-dialogues.adoc:349` is fixed; (2) under `LANG=C` the client draws ASCII only, no byte above 0x7F in glyphs and lines (German catalogue text is outside the guard), `03-dialogues.adoc:322` is fixed; (3) the five roles only, no kind tints (`plan-overview.adoc:114-124` is fixed); (4) the greeting stays `✓ Runtime running (pm-mcpd <version>)` as shipped, the brand line goes into the full-screen headers only, `15-overview.adoc:54` is fixed; (5) colour is switched off by `NO_COLOR`, `TERM=dumb` or no TTY only, `console.colour` is removed from `03-dialogues.adoc:320`. The design fixes are a deliverable of 44a (docs), not done here.

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Landing note 2026-12-04:** PLAN-233 (#714 `9a0b4478`) landed: the cleanup row formats changed (`%-17s`→`%-15s`, `%-32s`→`%-30s`), the German cleanup summary and preview wrap at 80 columns, the eight `PLAN-174` captures were regenerated, and 11 `pm-operator.plan.<sub>.usage.description` keys were added at the end of `operator.de|en.properties` (after `:887`): re-read the `CleanupCommand.java` anchors, expect a line-level conflict at the end of the catalogues; the `zurückgehalten` keys are `aufgehalten` now.

> **Emit note 2026-12-05** (the operator: "analyze, land and emit"; re-grounded read-only at `main` `3766e9c4` by a level-3 leaf; gates at emit: surface declarative, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row, dependencies admitted, 1 file shared with the running PLAN-236 below the prompt bar): nothing is refuted and no DS-4 decision is contradicted by `main`. Emit as **44a only** per the Operator decision of 2026-12-03: Style, Glyphs absorbing `NodeState`'s table, the raw-escape guard and the literal migration, plus the doc fixes. The body is stale where it differs from the notes above: drop D4 (done, `AnsiScreen.java:50`), the PLAN-77 clause and the verify-first "HYPOTHESIS" clause (the spec has none), and the console-greeting wording of D5, D6 and D5's terminal check (the greeting is `operator.entry.runtime_running`, `operator.en.properties:136`, kept per DS-4 decision 4; the brand line goes in the full-screen headers only). Re-read these anchors at start: `PmConsole` OSC 52 is `:615` (not `:612`); the `NodeState` glyph consumers are `PlanCommand:700-701` and `PlanViewLevel:368,566,607-682` (the old `PlanCommand:369` and `PlanViewLevel:600,656-663` are gone); the `plan-view.adoc` state table starts at `:63` (header `:70`, the ASCII `+` row `:74`); the AnswerCommand/QuestionsCommand/ConsoleNotice blocks-word sites moved by 1 to 2 lines; `CleanupCommand` gained PLAN-233 hunks (`wrapToWidth`, `%-15s`/`%-30s`) — re-read its glyph sites; `operator.*.properties` gained eleven `pm-operator.plan.<sub>.usage.description` keys after about line 887 (expect an end-of-file conflict only). **The declared surface is understated again: list at outline the further files that carry glyph literals** — `ConfigCleanupCommand`, `ConsoleNoticeBuffer`, `DecisionBlockWords`, `FindCommand`, `HoldDialogue`, `NeedsOperatorNotices`, `OverviewFullScreenApp`, `OverviewStateStore`, `RolesCommand`, `StartDialogue`, `StartPrompt`, `WorkChatDialogue` (literals) and, with `\u` escapes, `ConfigCommand`, `ProjectCommand`, `EnrolHarnessCommand`, `ReviewDialogue`, `OperatorRefusedException` (all in `pm-operator/src/main/java/de/planmarshall/operator/`); the new guard must not conflict with `LiteralTextGuardTest`, which exempts ANSI/OSC literals from its text rule. `ConsoleNotice.java` is shared with the running PLAN-236 (one file, not blocking): 44b follows it. Source `S-02` (`plan.adoc:21-22`) is the origin of D1-D3 and is not in the source list above.

## Objective

Add `tui/Style.java` (role → SGR, switched off without a TTY, with `NO_COLOR`, `TERM=dumb` or `console.colour=false`) and `tui/Glyphs.java` (UTF-8 and ASCII tables), forbid raw `ESC[` and glyph literals elsewhere, apply the colour roles in every view, printed tree and dialogue, and add the product name to every full-screen header and the console greeting (CLI-VD-S-02, CLI-VD-S-03, CLI-VD-S-05; CLI-VD-P-01, CLI-VD-P-02, CLI-VD-P-05). The classes were the former `PLAN-38` (superseded by the structure review of 2026-10-30): they had no consumer but this plan, and both passes touch every view package.

Source of this plan (read before scoping):

- `doc/claude_review/cli/visual-design/plan.adoc#CLI-VD-S-03`
- `doc/claude_review/cli/visual-design/plan.adoc#CLI-VD-S-05`
- `doc/claude_review/cli/visual-design/proposals.adoc#CLI-VD-P-05`

## Deliverables

1. **Style** (from the former `PLAN-38`, superseded: its classes had no consumer but this plan)
   - What: Five roles and two weights on the 16 ANSI colours; no background colours except the selection; `tui/Style.java` (role → SGR, switched off without a TTY, with `NO_COLOR`, `TERM=dumb` or `console.colour=false`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - `StyleTest`: each role's SGR and every switch-off rule (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work`: overview and plan view with `LANG=C` (no byte above `0x7F`), with `NO_COLOR=1` and with `TERM=dumb` (attributes); before and after captures recorded (evidence order: `none`)
2. **Glyphs** (from the former `PLAN-38`)
   - What: `tui/Glyphs.java`: the UTF-8 table and the ASCII table of CLI-VD-P-02; ASCII when the locale is not UTF-8.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-java:junit-integration, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Done when:
     - `GlyphsTest`; with `LANG=C` every view writes no byte above `0x7F` (`TuiCapabilityIT`) (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work`: overview and plan view with `LANG=C` (no byte above `0x7F`), with `NO_COLOR=1` and with `TERM=dumb` (attributes); before and after captures recorded (evidence order: `none`)
3. **Guard** (from the former `PLAN-38`)
   - What: A test fails on a raw `ESC[` or a glyph literal outside `Style` and `Glyphs`; existing users moved.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - The guard fails on a planted literal (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work`: overview and plan view with `LANG=C` (no byte above `0x7F`), with `NO_COLOR=1` and with `TERM=dumb` (attributes); before and after captures recorded (evidence order: `none`)
4. **Attributes in AnsiScreen**
   - What: `AnsiScreen` keeps each cell's attribute (bold, dim, reverse, colour index).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java-cui:cui-logging
   - Done when:
     - `AnsiScreenTest` reads attributes back (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work` at 120 × 30: overview, plan view, epic, reports, system and the console greeting — the attributes of `!`, `✓`, `failed`, header, details; the brand line; before and after captures recorded (evidence order: `none`)
5. **Roles applied**
   - What: Overview, plan view, epic, projects, reports, system, printed trees and dialogues (`✓` green, `✗` red, the step line and the prompt question bold); expected screens updated.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-java:junit-integration, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Done when:
     - `TuiCapabilityIT` in `running-work`: `!` cells yellow, `✓` green, `failed` red, header bold, details dim; `NO_COLOR=1` writes no colour; `TERM=dumb` no attribute (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work` at 120 × 30: overview, plan view, epic, reports, system and the console greeting — the attributes of `!`, `✓`, `failed`, header, details; the brand line; before and after captures recorded (evidence order: `none`)
6. **Brand line**
   - What: `plan-marshall  Running work · … ● connected` in every full-screen header; the greeting `plan-marshall 0.9.1 · runtime running`.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-java:junit-integration, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Done when:
     - `TuiCapabilityIT` and the console transcript (evidence order: `test-first`)
     - Terminal check (screen capture) shows this deliverable's change as specified on: `running-work` at 120 × 30: overview, plan view, epic, reports, system and the console greeting — the attributes of `!`, `✓`, `failed`, header, details; the brand line; before and after captures recorded (evidence order: `none`)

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

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/cli/visual-design/plan.adoc#CLI-VD-S-03`, `doc/claude_review/cli/visual-design/plan.adoc#CLI-VD-S-05` — read at `doc/claude_review/cli/visual-design/plan.adoc`
  - verdict: corroborated | checked_at: 3766e9c463ad801f24623902fe023db81321ef0e | by: ui-improvements/analyze | rescoped: n/a | evidence: doc/claude_review/cli/visual-design/plan.adoc:29-30 (S-03) and :50-51 (S-05); proposals.adoc:120-121 (P-05); S-02 (plan.adoc:21-22) is the source of D1-D3 and not in the source list
- Re-grounded note at HEAD 94bbefe1 (cleanup 2026-11-02): Style.java, Glyphs.java and their tests are still absent in pm-operator tui/; tui/ now also holds TuiScreenDriver, TuiLayout, TuiMenu etc. and operator/system sources changed (PLAN-26); transcript/ now has IT classes (CancelDialogueIT, SummaryLineIT, PseudoTerminal, PtySession); Expected Surface needs no removal.
  - verdict: corroborated | checked_at: 3766e9c463ad801f24623902fe023db81321ef0e | by: ui-improvements/analyze | rescoped: n/a | evidence: no Style/Glyphs/StyleTest/GlyphsTest/RawEscapeGuardTest in pm-operator at HEAD; tui/ and transcript ITs exist; the OSC 52 literal is PmConsole.java:615 (not :612)
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural verify-first clause (re-read the files and confirm each hypothesis before each deliverable); no artifact to settle by reading.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Style.java` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/StyleTest.java` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/GlyphsTest.java` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RawEscapeGuardTest.java` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/AnsiScreen.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/AnsiScreenTest.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/projects/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/` — present at HEAD c4dc9bb4
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java` — present at HEAD aa3a9be3
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleBadge.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ClientEnvironment.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiRow.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/NodeState.java` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-api/src/main/resources/messages/system.en.properties` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `doc/design/terminal-client/05-transcripts-entry.adoc` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `doc/design/terminal-client/15-overview.adoc` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `doc/design/terminal-client/04-console.adoc` — present at `cc0d62af` (added by the cleanup of 2026-11-10)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TuiCapabilityIT.java` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `doc/design/shared/plan-overview.adoc` — present at `dc811fb3` (added by the cleanup of 2026-11-14)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicDecompositionDialogue.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/TerminalSanitizer.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/design/shared/plan-view.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-07, PLAN-34, PLAN-15
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-07` (`cli-terminal-design-docs`, shipped), `PLAN-34` (`cli-display-layer`), `PLAN-15` (`cli-footer-and-help-overlay`, shipped)
- Overlaps with: touches every view package: runs after `cli-display-layer`; `PLAN-50` (the column grid) follows it
- Adjacent to: none

## Re-grounding 2026-11-07 (cleanup)

Checked at `aa3a9be3`. `tui/Style.java`, `Glyphs.java` and `RawEscapeGuardTest` are absent; the only raw `ESC[` literals are the PAGE_UP/PAGE_DOWN constants in `TuiKeyRegistry:124-125`; glyph literals (✓ ✗ ▸ ◇ ● ○) sit in the command classes added to the surface. No brand line or `plan-marshall 0.9.1` greeting exists. The Objective's "dialogues" are those command classes, not only the view packages.

## Re-grounding 2026-11-10 (cleanup, at `cc0d62af`)

This section supersedes the spec text and earlier notes where they differ.

- **D4 "Attributes in AnsiScreen" is DONE** (PLAN-02 #232 `1864d8a3`: `AnsiScreen` `CellStyle`, `AnsiScreenTest:78-84`,
  `ScreenCaptureIT:157,167` `.attrs.txt`): drop it; keep its terminal check inside the roles deliverable.
- **Split recommended (6 deliverables, ~35 files):** 44a Style, Glyphs, guard and migration (check: `LANG=C`,
  `NO_COLOR`, `TERM=dumb` captures); 44b roles applied with a styled-segment row model, brand line and greeting, docs.
- **OPEN DESIGN DECISIONS (operator):** (1) ASCII of ✓: `ok` (`03-dialogues.adoc:349`) vs `+` (`shared/plan-view.adoc:56-61`,
  `NodeState.asciiGlyph`); (2) "line drawing keeps the terminal's line set" (`03-dialogues.adoc:322`) vs "ASCII only /
  no byte above 0x7F under LANG=C"; and the German catalogue under `LANG=C`; (3) kind tints plan = cyan, epic = magenta
  (`shared/plan-overview.adoc:114-124`) vs five roles with cyan = running (`03-dialogues.adoc:282-315`); (4) the greeting:
  `plan-marshall <version> · runtime running` (`15-overview.adoc:54`) vs `✓ Runtime running (pm-mcpd 0.9.0)`
  (`05-transcripts-entry.adoc`, `operator.en.properties:127,152`, `EntryFlow:143`); (5) `console.colour` has no definition
  (only `03-dialogues.adoc:320`).
- Glyph table gaps: `‖` (paused), `◆`, `▪`, `–`, `—`, `•`, `!`, the box-drawing set; no spinner exists. A second glyph
  table exists in pm-api `NodeState` (used by `PlanCommand:369`, `PlanViewLevel:600,609,656-663`): absorb it.
- Rows are one plain string (`TuiRow`; `TuiLayout:384,435` inverts whole lines): colouring cells needs a styled-segment
  row model — state the decision (PLAN-50 depends on it).
- Guard (D3): detect `\uXXXX` escapes of glyph code points; scope to `src/main`; exempt input-key constants
  (`TuiKeyRegistry:119,124-125`, `TuiScreenDriver:555`) and say what OSC literals do (`PmConsole:523,851`,
  `TerminalTitle:23`, `OverviewFormatting:360`).
- Surface: ~35 more files (commands, dialogues, epicview/planview/overview/projects levels, `ActionMenus`) — the
  paths added below are the shared seams; the per-command sites are re-listed when amending after PLAN-123.
- Stale: the PLAN-77 CUI clause and the verify-first "HYPOTHESIS above" (none exists).
- Sequencing: strictly after PLAN-123 (multi-file overlap) and after the PLAN-36 residue plan (NeedsCommand,
  OverviewFormatting, ConsoleNotice, TuiKeyRegistry footer).
- Disposition: AMEND and SPLIT after the operator's five design decisions; HOLD for PLAN-123.

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Already done: D4's cell attributes in `AnsiScreen` (PLAN-02, #232, 1864d8a3). The verify-first clause names a HYPOTHESIS that does not exist.

## Re-Grounding 2026-11-22 (cleanup, at `7b60cec0`)

Verdicts persisted per claim by `ui-improvements/cleanup` (`corpus set-verdict`, origin/main `7b60cec0`; sibling repos read at their local refs only). Contradicted claims are stamped `rescoped: yes` with the corrections below; read before the outline:

- Stale body: **D4 (AnsiScreen cell attributes) is DONE**: `tui/AnsiScreen.java:50` `CellStyle(bold,dim,reverse,colour)` and `ScreenCaptureIT:158` writes `.attrs.txt` (PLAN-02 #232); drop it at outline. The design conflict `03-dialogues.adoc:320-322` ("line drawing keeps the terminal's line set") against the spec's "no byte above 0x7F" is still unresolved.
- Declared surface understated: the glyph-literal files (`CredentialsCommand`, `DecomposeCommand`, `EpicDecompositionDialogue`, `RefusalRenderer`, `StartRenderer`, `WorkActionDialogue`, `dialogue/ChoicePrompt`) were added where each resolves to one file.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted. D4 is done (PLAN-02 #232: `AnsiScreen.CellStyle`, `.attrs.txt` captures): drop it.
- **Five operator decisions** are still open and come before the emit: ASCII of the check mark (`ok` vs `+`); line drawing vs "no byte above 0x7F"; kind tints vs the five roles; the greeting wording; `console.colour` has no definition (the engine schema has no `console.*` key; `TuiScreenDriver.java:214-228` reads `console.full_screen` itself) — `03-dialogues.adoc:320-322,349`, `shared/plan-view.adoc:66-71`, `15-overview.adoc:54`. Then a design amendment.
- Split proposed: 44a (`Style`, `Glyphs`, the raw-escape guard) and 44b (roles, brand line, the styled-segment row model PLAN-50 needs). The guard must state what the OSC literals of `TerminalTitle.java:23` and `TerminalSanitizer.java:43` do.
- The new dialogues of #578 and `doc-review-2026-11-24-001` § 3 (sanity-check question, protected-path decision) need the roles once designed: record it, no change now. Runs after PLAN-42.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-44-cli-colour-roles-and-brand.md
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

- Re-ground at `98cea294`: `ConsoleNotice` (+90, question body printed line by line behind an indent), `OverviewFormatting` (+114), the
  `TerminalSanitizer` classes, the OSC literal now `PmConsole.java:904` (was `:851`), `TuiKeyRegistry` (Javadoc only). Re-read the colour
  sites of `AnswerCommand`.

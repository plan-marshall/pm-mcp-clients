# PLAN-241: The CLI converts its prompts to ASCII under LANG=C, proves every path, and colours the dialogues and printed commands

epic: ui-improvements
workstream: WS-05

> Staged plan spec, runbook lane. It carries the residue of PLAN-240's landing that no staged plan owns (`landings/PLAN-240.md` L2-2, L1-2, L1-3 and the printed half of L1-1), staged on the operator's word of 2026-12-06 (handle-open, decision (g), proposal 1: "1"; the console `--json` bypass went into PLAN-48 as deliverable 4 and the roles of the reports, system and explorer views, the printed process tree and the plan-view task rows into PLAN-50 as deliverable 3).
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Staged 2026-12-06, not re-grounded for emit.** Every anchor below was read at `main` `89d3df45` (the PLAN-240 merge) by the orchestrator's landing analysis; the plan re-reads each file at its own head before the first edit and records a moved anchor in its progress record. The orchestrator re-grounds this spec (a read-only leaf, one `corpus spec-skills`, `corpus cross-check`) at emit.

> **Emit note 2026-12-06** (the operator: "emit the next 2 plans"; binds over the body where they differ; gates at emit: surface declarative with 32 resolved paths and none unresolved, `corpus spec-skills` `emit_allowed: true` with 0 unmapped, 0 Done-when findings, no verdict row, dependency PLAN-240 shipped, 0 overlaps with the running PLAN-137 and PLAN-204): re-grounded by fact, not by a leaf: `git diff 89d3df45 HEAD` over `pm-operator`, `pm-api`, `pm-mock-runtime`, `pm-web-app` and `doc` is EMPTY (the two commits since are ledger lands), so every anchor of the body holds at `main` `b53ed47c`; the plan still re-reads each file at its own head. PLAN-48 (deliverable 4) and PLAN-50 (deliverable 3) share `PmConsole`, `AsciiOutput` and `PlansCommand` with this plan and stay staged until it has merged or the operator accepts the overlap; PLAN-63 follows. Port-free (no web part).


## Objective

PLAN-240 shipped the ASCII fallback on the writer path (`AsciiOutput.of` in `PmOperator.execute` and `PmConsole`) and the colour roles on the full-screen path, and left three gaps: JLine prompts and `printAbove` write AROUND the converting writer, so `Glyphs.CHEVRON` (`›`) and `▶` reach a `LANG=C` terminal unconverted; nine dialogue sources and `ConsoleNotice` have no `LANG=C` case, so nothing proves the claim "covered by the wrapped writer they share"; and the nine string-composing dialogue sources and eight printed commands carry no `Style.Role`. This plan converts the prompts, proves every named path under `LANG=C`, and applies the roles to the dialogues and the printed commands, so that "the client writes ASCII only" (`03-dialogues.adoc:322`) is true and tested of every view the client has.

## Deliverables

1. **The prompts and `printAbove` convert under `LANG=C`** (PLAN-240 L2-2, major). Every prompt and every `printAbove` payload passes through the ASCII conversion of `Glyphs` / `AsciiOutput` before JLine writes it: `StartPrompt.java:35,160,324` (`SUFFIX` is `"  " + Glyphs.CHEVRON + " "`, used by `reader.readLine(prompt)` and `reader().printAbove(text)`), `OverviewFullScreenApp.java:3966`, `EnrolHarnessCommand.java:250`, `AcceptEditCommand.java:396`, `AnswerCommand.java:759,1387,1622,1691`, `ConfigCommand.java:337,1413`, `ProjectCommand.java:627,876`, `ProjectSelector.java:48`, `RolesCommand.java:415`, `WebCommand.java:685`, `ChatStreamFollower.java:842,915` (`printAbove` with `▶`), `FindCommand.readField` (`:449`, `:514`), the OSC title and notification payloads (`TerminalTitle.java:37`, `PmConsole.java:1009`), and the two too-narrow lines (`TuiScreenDriver.java:268`, `PlansCommand.java:124-129`). The outline settles first whether JLine already converts on a `dumb`/non-UTF-8 terminal (the landing could not establish it) and states the answer in the progress record; a path JLine converts itself needs the test of deliverable 2 and no code. Done-when: a test per named path types or prints it under `LANG=C` and asserts every emitted byte is below 0x80 (evidence order: `test-first`); `grep` of the named source lines at the head shows no unconverted `Glyphs.CHEVRON` or `▶` reaching `readLine` or `printAbove` (state which expression each now goes through).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-null-safety
   - Persona: implementer
2. **One `LANG=C` case per named path** (PLAN-240 L1-2, major). `langCRendersAscii` and `OverviewCommandTest.langCPrintsAsciiOnEveryPrintedPath` gain a case for each of `StartRenderer`, `StartPrompt`, `StartDialogue`, `ConsolePrompt`, `ReviewDialogue`, `WorkActionDialogue`, `WorkChatDialogue`, `StateDialogue` and `ConsoleNotice`, and for a printed tree and a dialogue; `AsciiOutputTest` covers more than `ChoicePrompt` and `RefusalRenderer`. Done-when: one test method per named source under `LANG=C`, each asserting the captured bytes are ASCII and the visible text equals the ASCII form the design names (evidence order: `test-first`); the count of the named sources and the count of the cases are equal in the progress record.
   - Skills: pm-dev-java:junit-integration, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: integration-tester
3. **The dialogues and the printed commands carry the roles** (PLAN-240 L1-3 and the printed half of L1-1). The nine string-composing dialogue sources (`StartRenderer`, `StartDialogue`, `ConsolePrompt`, `ReviewDialogue`, `WorkActionDialogue`, `WorkChatDialogue`, `StateDialogue`, `ConsoleNotice`, `StartPrompt`) and the printed commands `EpicCommand`, `ProjectsCommand`, `SystemCommand`, `ReportsCommand`, `PlansCommand`, `NeedsCommand`, `FindCommand` and `RuntimeCommand` draw the roles the design names (`✓` green, `✗` red, `!` yellow, a running state cyan, headers and the prompt question bold, details dim) through `Style`, and the plan-marshall mark of PLAN-219 `written by others` keeps its role decision recorded in the tree (PLAN-240 L1-5: the emit note asked for it and it is recorded nowhere). The roles of the reports, system and explorer views, `PlanCommand.renderNode` and the plan-view task rows are NOT here: they are PLAN-50 deliverable 3. Done-when: a test per source asserts the escape sequence of one `done`, one `failed` and one `attention` cell and asserts the plain-text output is byte-identical with `NO_COLOR` set (evidence order: `test-first`); the design sentence `03-dialogues.adoc:322` is amended to match what the code does, and the document passes `docs review` + `validate` + `verify-links`, clean.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: implementer

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). Beside the lane's build gate, `./mvnw -pl pm-operator verify -Pintegration-tests` passes at the head, and `./mvnw verify -Ppre-commit` is run as written, every rewrite reviewed and committed; name its log in the landing report.
- **No new dependency or plugin.** Java 25, Lombok, records; no generic `Exception`/`RuntimeException`; JUnit 5 only, no Mockito; input from `Generators` with `@EnableGeneratorController`, the expected value of a contract stays literal; a log call at INFO or above goes through the module's `LogMessages`; `@NullMarked`.
- **Every new operator text goes through `MessageCatalogue`** into `operator.en.properties` and `operator.de.properties`. Never a second glyph table: `Glyphs` is the one.
- **Terminal check** of the rendered output through the screen capture harness (`ScreenCaptureIT`, command line in `doc/design/terminal-client/27-tui-testing.adoc`): write the plan's captures to `pm-operator/src/test/resources/screen-captures/PLAN-241.txt`, run the set BEFORE the change and copy `pm-operator/target/screens/PLAN-241/` to `.plan/temp/terminal/PLAN-241/before/`, then AFTER to `.../after/`; read every `.txt` and say what changed. A capture under `LANG=C` is part of the set.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable and `sonar_open_new_issues`.

## Claim Labels

- OBSERVED: `StartPrompt.java:35` defines `SUFFIX` as `"  " + Glyphs.CHEVRON + " "` and `:160` / `:324-325` write it through `reader().printAbove(text)` and `reader.readLine(prompt)`, none through `Glyphs.ascii` — read at `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java` at `89d3df45` by the orchestrator (landing analysis of PLAN-240)
- OBSERVED: there is no `LANG=C` case for `StartRenderer`, `StartPrompt`, `StartDialogue`, `ConsolePrompt`, `ReviewDialogue`, `WorkActionDialogue`, `WorkChatDialogue`, `StateDialogue` or `ConsoleNotice`; `langCRendersAscii` gained the `status` tree only and `AsciiOutputTest` covers `ChoicePrompt` and `RefusalRenderer` alone — read in `landings/PLAN-240.md` L1-2 (leaf, taken from the landing analysis; not re-read by the orchestrator)
- HYPOTHESIS: JLine writes `Glyphs.CHEVRON` and `▶` unconverted around the writer on a `LANG=C` terminal. The landing could not settle it; deliverable 1's outline does.
- Verify-first clause: before each deliverable, re-read the named files at the current HEAD and confirm or refute every claim above; a refuted claim re-scopes the deliverable and the plan says so in the progress record.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AsciiOutput.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java` — present at `89d3df45` (the prompt at `:3966` only)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RolesCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java` — present at `89d3df45` (the too-narrow line at `:268`)
- HYPOTHESIS: `EpicCommand`, `ProjectsCommand`, `SystemCommand`, `ReportsCommand`, `NeedsCommand` and `RuntimeCommand` are in `pm-operator/src/main/java/de/planmarshall/operator/` (the cross-check read `PlansCommand`, `FindCommand`; the outline confirms the rest by `git ls-files`)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputTest.java` — present at `89d3df45`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OverviewCommandTest.java` — present at `89d3df45`
- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc` — present at `89d3df45` (the sentence at `:322`)
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties` — present at `89d3df45`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties` — present at `89d3df45`

## Dependencies and Sequencing

- Depends on: PLAN-240
- Dependency notes (the declaration above holds plan ids only so that `corpus dependencies` can read it): `PLAN-240` (`cli-colour-roles-and-brand`, shipped #745 `89d3df45`).
- Overlaps with: PLAN-48 (staged; `PmOperator.java`, `PmConsole.java`, `AsciiOutput.java`, `AsciiOutputTest.java`, the command classes it adds `--json` to) and PLAN-50 (staged; `PlansCommand`, the full-screen levels): the cross-check at emit decides; whichever merges second merges `main`. PLAN-140 (held; `WorkChatDialogue`, `ChatStreamFollower`) shares the chat files: run this plan before it or sequence by the cross-check.
- Adjacent to: PLAN-63 (verify the CLI presentation) FOLLOWS this plan: CLI-VD-V-03 and CLI-VD-V-04 pass only when this plan, PLAN-48 deliverable 4 and PLAN-50 deliverable 3 have landed.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-241-cli-prompts-ascii-and-dialogue-roles.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

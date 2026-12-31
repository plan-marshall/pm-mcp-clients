# PLAN-UI3-22: One word for one thing, and the help in both languages

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for the runbook lane, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

About 400 descriptions of commands and options are English on a German screen, and both languages use several words for one thing.

## Deliverables

1. **The help is German on a German screen**
   - What: Descriptions come from the catalogue's bundle, a guard refuses a hard-coded one, and the native binary carries both locales, proven by a native test.
   - Findings:
     - CR2-255 (minor): German help is mostly English. Measured at the landing of PLAN-UI3-15 (`a32afaee2`): 22 command classes outside `plan`, `web`, `runtime` and `epic` have English options, and at least 48 sub-verbs of all classes have an English description without a key. `GermanHelpTest` compares options and parameters only; it takes the descriptions too.
     - CR2-309 (minor): The native binary writes German dates and numbers in the English way
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Work**
   - What: Plan, epic, landing, review, end: one word each.
   - Findings:
     - CR2-091 (minor): A merge has three German words
     - CR2-119 (minor): End the plan in the menu, cancel in the shell and result
     - CR2-160 (minor): One plan status has two words
     - CR2-341 (polish): Done has three German words
     - CR2-342 (polish): The landing is Abschluss, and the verb is landet
     - CR2-365 (polish): German findings review names the planning role and dropping two ways
     - CR2-376 (polish): Two plan settings have two German names
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Machine**
   - What: Runtime, settings, setup, enrolment, token.
   - Findings:
     - CR2-202 (minor): German names the enrolment of a project with four words
     - CR2-256 (minor): German has two words, or two genders, for one thing: Finding, Task, Report, Token, Harness
     - CR2-257 (minor): German names withdrawing a consent with three different words
     - CR2-277 (minor): German uses "angehalten" for paused and for the runtime stopping
     - CR2-278 (minor): One stopping runtime is called draining, stopping and Stopping when done
     - CR2-310 (minor): German [aktualisiert] reads as already done **(cause unclear, settle first)**
     - CR2-371 (polish): The setup of a project is also called its onboarding
     - CR2-377 (polish): Settings are also called Configuration and Config
     - CR2-378 (polish): German calls this machine Maschine and Rechner
     - CR2-379 (polish): The first setup screen calls the runtime a server
     - CR2-382 (polish): German writes Web-Zugang and Webzugang for the same line
     - CR2-388 (polish): German calls the cleanup durations Laufzeiten and Fristen
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Spelling, number and address**
   - What: Du, plural forms, quotation marks, ids. `GermanCatalogueTest` also reads the keys of `operator`.
   - Findings:
     - CR2-340 (polish): One German refusal says Sie, all others du
     - CR2-354 (polish): German key lines mix two verb forms in one line **(cause unclear, settle first)**
     - CR2-372 (polish): A search without a match quotes the text in two ways
     - CR2-389 (polish): German system view: 3 läuft, and two words for queued
     - CR2-399 (polish): The id is written id, Id and ID; German also says Kennung
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Sentences of the documents that are not true**
   - What: Point 4 of PLAN-27's landing and the seven of PLAN-39's, each compared with the code first.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - `doc/claude_review/cross-cutting/plan.adoc:20,55` names `text-guard-baseline.json`, which does not exist.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).

6. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-002 (blocker): `PmOperator.call()` declares the generic `Exception`
     - CC-015 (major): Prompt keys, words and whole German texts are fixed in Java, beside the catalogue
     - CC-046 (major): The abandon confirmation offers `j) ja` in German and accepts only `y`/`yes`
     - CC-054 (major): The test that the console's terminal is never built on the JNI provider builds its own terminal and reads no production code
     - CC-059 (minor): `@OperatorVerb` is read by no code and sits on reads and on the root
     - CC-060 (minor): Prompt keys and words are decided in code by language, not taken from the catalogue
     - CC-071 (minor): The store confirmation of `credentials` offers `?` and takes it as "back"
     - CC-072 (minor): Commands are built by hand as helpers of other commands and carry mutable state set from outside
     - CC-077 (minor): The keys of the decision dialogue are hard-coded per language in the class; their labels come from the catalogue
     - CC-079 (minor): Branches behind the operator gate that no call reaches, one with an English literal and one option without effect
     - CC-080 (minor): The confirmations of `accept-edit` and `enrol-harness` take any word that starts with `y` or `j`, beside `Answers.isYes`
     - CC-086 (minor): The closed list of direct file reads is incomplete and guards only its own constants
     - CC-089 (minor): `StartActException` is an unchecked exception for a refusal the dialogue is meant to recover from
     - CC-090 (minor): A test switch read from the process sits in the production browser opener, beside the injected seam
     - CC-091 (minor): Two `TerminalTitle.set` overloads read `System.getenv()` and assume a terminal; no production code calls them
     - CC-106 (minor): Code no call reaches: the masked secret read and the earlier notice blocks
     - CC-107 (minor): The leave key of the chat's writing prompt is a literal in Java, twice
     - CC-111 (minor): Keys of links are literals in the code, not texts of the catalogue
     - CC-112 (minor): Yes/no confirmations take Enter and any other input as a silent "no"
     - CC-131 (minor): The leave key and the consent letters are literals of the code
     - CC-148 (minor): The runtime menu's mnemonics are literals in the code, not texts of the catalogue
     - CC-152 (minor): Logic that exists twice (the class and a level, or two places of the class)
     - CC-161 (minor): Texts and signs written as literals in a level
     - CC-168 (minor): Help texts of 64 commands, 245 options and 69 parameters exist only as English literals in the annotations
     - CC-175 (minor): The root's no-argument constructor and its `context == null` branch are reached by no call
     - CC-176 (minor): Four places read the process environment directly although the context carries it
     - CC-177 (minor): `printAboveIfOpen` after `stop()` returns before the closed terminal is touched; the catch the test is named for is never reached
     - CC-178 (minor): "Esc leaves the field with nothing sent" types no name, so the match it excludes cannot appear whatever Esc does
     - CC-179 (minor): The ended row at 80 columns is asserted only by the text the test filtered for
     - CC-180 (minor): "a level without a snapshot says it could not read one" asserts only that the row's text is not null
     - CC-181 (minor): "the epic view closes rows" asserts `assertNotNull` on a method that returns non-null for every non-null row
     - CC-182 (minor): `everyKindIsGrouped`: the loop over all kinds cannot fail, and `OVERDUE` is in none of the lists that can
     - CC-183 (minor): The start budget of PM-TECH-3 is asserted only on the native image; on the packaged JAR the test named for it cannot fail on the budget
     - CC-184 (minor): "the overview leaves the input on the prompt line" is satisfied by an empty output
     - CC-185 (minor): Test classes that take input data from hand-written literals and carry no `@EnableGeneratorController`
     - CC-186 (polish): Comments that no longer say what the code does
     - CC-187 (polish): `SystemCommand` is public with public statics; `--project .` is tested again after it was resolved
     - CC-191 (polish): `StartAnswers` keeps a check no call reaches and a second way to fill it
     - CC-193 (polish): Utility classes by hand, a Javadoc written twice, a Sonar rule switched off
     - CC-194 (polish): The bounded read exists twice, and the second copy has lost the clamp the first one explains
     - CC-198 (polish): Small things in `WorkActionsClient`
     - CC-199 (polish): Comments and Javadoc that say something else than the code
     - CC-200 (polish): The sequence that leaves the alternate screen is written three times; `BodyLine` is a class of two final fields
     - CC-202 (polish): Javadoc that names what is not there
     - CC-203 (polish): The package says its classes never talk to the runtime; `PlanChangeSizes` does
     - CC-204 (polish): Small leftovers in the models
     - CC-205 (polish): Assertions on a value that cannot be otherwise
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- Texts still different from the design after the other plans: "Cancel the epic" for "End the epic", and the word `cli` of the wire, which both clients print as it is; it gets a word.
- For CR2-119, CR2-342, CR2-379 and CR2-399 the shared glossary (`texts-and-languages.adoc`) decides first; the catalogues follow it.
- `draining` is "stops when the work is done" / "stoppt, sobald die Arbeit fertig ist"; `25-system.adoc:299` follows (CR2-310).

### Answered by the operator, 2026-12-27

- A plan the person paused is "pausiert"; "angehalten" goes in both clients (CR2-160). "aufgehalten" stays the word for a hold.
- The du form also holds for the terminal's action menus: "Starte den Plan" (CR2-354). The words for leaving stay.
- **`@Nullable` on return types stays** in `pm-operator`; nothing is converted. Ask the operator in the run for the one sentence in `CLAUDE.md` that says so.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 85, and about 160 with deliverable 6: then deliverable 6 is a pull request of its own. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21220`, app `21221`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 85 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/message/GermanCatalogueTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/message/MessageCatalogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/LiteralTextGuardTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/GermanHelpTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PicocliLanguageTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/NativeResourceBundleGuardTest.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RolesCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java`
- HYPOTHESIS: `pm-operator/pom.xml`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/entry.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/entry.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- HYPOTHESIS: `doc/design/shared/texts-and-languages.adoc`
- HYPOTHESIS: `doc/design/terminal-client/13-texts-operator.adoc`
- HYPOTHESIS: `doc/design/terminal-client/25-system.adoc`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/DirectFileAccess.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/DrainCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorActs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorGate.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerb.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerbs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartAnswers.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OnboardingSource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/package-info.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanChangeSizes.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/package-info.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/Style.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/package-info.java`
- OBSERVED: `doc/claude_review/cross-cutting/plan.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-13, PLAN-UI3-14, PLAN-UI3-15, PLAN-UI3-16, PLAN-UI3-17, PLAN-UI3-18, PLAN-UI3-19, PLAN-UI3-20, PLAN-UI3-21, PLAN-UI3-32, PLAN-UI3-33, PLAN-UI3-34, PLAN-UI3-35
- It runs last and alone: the catalogues belong to both clients, and the help touches every command class. Above 90 files the help (deliverable 1) is the first part and the words the second.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-22-words-and-help-in-both-languages.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

# PLAN-UI3-22: One word for one thing, and the help in both languages

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/orchestrator/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

About 400 descriptions of commands and options are English on a German screen, and both languages use several words for one thing.

## Deliverables

1. **The help is German on a German screen**
   - What: Descriptions come from the catalogue's bundle, a guard refuses a hard-coded one, and the native binary carries both locales, proven by a native test.
   - Findings:
     - CR2-255 (minor): German help is mostly English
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
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).

### Settle first

- For CR2-119, CR2-342, CR2-379 and CR2-399 the shared glossary (`texts-and-languages.adoc`) decides first; the catalogues follow it.
- `draining` is "stops when the work is done" / "stoppt, sobald die Arbeit fertig ist"; `25-system.adoc:299` follows (CR2-310).
- The operator's answers on the German word for a paused plan and on the form of the terminal's acts, see _Open questions_.

### Open questions

- Which German word stands for a plan the person paused: "pausiert" or "angehalten" (CR2-160, CR2-277).
- Whether the du form of the acts also holds for the terminal's menus, or whether those keep the infinitive (CR2-354).
- Both are put to the operator before this plan is emitted; if this section still stands at the start, ask first.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 85. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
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

## Dependencies and Sequencing

- Depends on: PLAN-UI3-13, PLAN-UI3-14, PLAN-UI3-15, PLAN-UI3-16, PLAN-UI3-17, PLAN-UI3-18, PLAN-UI3-19, PLAN-UI3-20, PLAN-UI3-21
- It runs last and alone: the catalogues belong to both clients, and the help touches every command class. Above 90 files the help (deliverable 1) is the first part and the words the second.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-22-words-and-help-in-both-languages.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

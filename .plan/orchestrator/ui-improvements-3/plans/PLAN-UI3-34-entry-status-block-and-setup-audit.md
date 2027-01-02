# PLAN-UI3-34: The entry and the status block, and what the code audit found in setup and settings

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The entry explains its choices, the status block leaves out what is unknown, `--no-input` and `q` do what they say while the server works, and a refusal keeps the runtime's reason. Cut out of PLAN-UI3-18 on 2026-12-30. Since 2026-12-31 also what PLAN-UI3-15 left: the web verbs, `status`, and the ids the help promises. Since 2027-01-02 what PLAN-UI3-38 left (deliverable 3); the recording limit, its third until then, went to PLAN-UI3-33, so that this plan need not wait for PLAN-UI3-29.

## Deliverables

1. **The entry and the status block**
   - What: What is unknown is left out, the entry explains its choices, an upgrade says what it looks for and sends.
   - Findings:
     - CR2-247 (minor): Two status lines on one screen contradict each other
     - CR2-248 (minor): Web app stays preselected where no browser can open
     - CR2-250 (minor): The status line calls the running runtime unknown
     - CR2-307 (minor): The entry question offers ? and then explains nothing
     - CR2-274 (minor): The consent for the version check leaves out who is asked and what is sent
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-007 (major): `project setup` and `project add` print "could not be read" for every refusal of the runtime
     - CC-010 (major): The aspect `config ecosystems` does not exist; the steps count seven
     - CC-011 (major): The common options `--no-input`, `--yes`, `--consent` exist on one aspect of seven
     - CC-035 (major): The entry prints "Web access on …" whatever the runtime answered to opening the listener
     - CC-037 (major): A state answered in the other client ends the dialogue with a refusal
     - CC-038 (major): A refused read of the state is printed as "could not be loaded", without the runtime's code
     - CC-040 (major): `--no-input` stops at a server state as if a choice were missing
     - CC-041 (major): `--no-input` names an option that does not exist
     - CC-042 (major): `q` does not leave while the server works, and what was typed answers the next state
     - CC-061 (minor): A failed read is shown as an empty or a different result
     - CC-119 (minor): The web consent reads with the line reader on a dumb terminal, which the where prompt beside it avoids
     - CC-120 (minor): After the onboarding dialogue the badges are formatted in the locale of the start, not the dialogue's
     - CC-125 (minor): Values of the runtime reach a prompt without the control characters removed
     - CC-126 (minor): A flat state gets its last link as the `Enter` default
     - CC-127 (minor): The client holds tables about states that the runtime does not report
     - CC-128 (minor): English words stand in catalogue sentences as "what is needed"
     - CC-134 (minor): A waiting state without links ends an interactive dialogue as "missing input", in the console without a line
     - CC-196 (polish): Texts of the speech role fall back to the word "Done"
     - CC-197 (polish): A run that answers 32 states by itself returns the last one without a word
   - Left by PLAN-UI3-31 (`landings/PLAN-UI3-31.md`), read at `1e12eb2f3`:
     - `step_out` and `back` have one key (`StateDialogue.linkKey`): where the engine offers both, in a later run's `roles.speech` and `store.confirm-move`, `b)` stands twice and the second cannot be chosen. `step_out` gets a key of its own there.
     - A later run that was left by `step_out` still prints "run again" with check marks over its values (`ConfigAspectRun.runWith`, `reportChanges`): it says that nothing was changed. PLAN-UI3-38 works on the same line; look first.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
3. **What PLAN-UI3-38 left in setup and settings** (`landings/PLAN-UI3-38.md`, read at `65bc43d16`, not run)
   - What:
     - (major) `config consents` and then `?5` prints a consent as one paragraph without a break: `StartPrompt.java:323` sends a text of several lines through `TerminalSanitizer.sanitizeLine`, which turns each end of a line into a space. Each script stands on a line of its own with its command and its digest (`08-transcripts-later.adoc`), and each line is sanitized for itself. `SettingsAnswersTest:117` asks for the words only and passes.
     - (minor) What the person chose is lost or told wrong: roles given with `config roles --set` are dropped when a role is open and the way leads over `speech` (`AspectRunSource.java:389`); `--reset` of a role still shows its departure as proposed (`RolesReview.java:90`, `StateDialogue.addRole`); `--set` without an effort sends `effort: ""` (`OfferedValues.java:132`), and values the state marks `available: false` are sent too (`:110`, `:284`); after `step_out` the line says "No setting changed." although a token was stored or a consent remembered (`AspectRunSource.java:278`).
     - (minor) At the prompt that asks for a token first, `q` and `?` are taken as the token (`StateDialogue.askTokenFirst`). Both work there as in every prompt; a token of one character is none.
     - (minor) Commands that do not work are printed: the one that goes on with `project setup --entry -- <entry> <step>` lacks `--entry --` (`ProjectSetupChange.java:139`); the help says "Setup step name or number", a number is refused, and the refusal comes only after the operator's check (`ProjectCommand.java:527`); `config set web.lan_port`, our own advice, is refused by the mock, whose values name no `web.*` (`ConfigCommand.java:1144`); `--no-input` at the credentials names the field and not `credentials set` (`ChoicePrompt.java:1130`). `project.kit` and `project.models` have neither title nor explanation (`projects.*.properties`).
     - (minor) `printNotOffered` ignores a secret that is asked for (`StateDialogue.java:1546`; no state of the mock reaches it). `OnboardingDialogueIT.java:150` does not look at the token that was sent. `SetupScreensTest:75` checks fewer wire names than PLAN-UI3-38 asked. `SetupAndSettingsWalkTest.saysThatNothingChanged` failed once under load in the gate of PLAN-UI3-37 and passed alone: find what it waits for. `language --model es-419` records nothing on the mock.
     - (minor, CC-129, from PLAN-UI3-32) The dialogues count characters where the views count cells (`ChoicePrompt.java:685-821`, `StateDialogue.java:1280`): they take the width `TuiLayout` computes.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test reads the explanation of a consent with two scripts line by line, at 80 columns and in both languages, and a control character in a script does not reach the screen; each value given with `--set` is in the request, or is refused with its reason; no command these screens print is refused by the mock; each other point has a test that fails at `65bc43d16`, or a line in the landing that says why none can (evidence order: `test-first`).

4. **The web verbs say what the runtime did** (left by PLAN-UI3-15, `landings/PLAN-UI3-15.md`, read at `a32afaee2`)
   - What:
     - (major) `web enable`, `web open` and every start of the console send `lan: false` (`WebCommand.java:160`, `EntryFlow.java:810`) though they name no network listener. The mock closes an open one without a word, the daemon answers 409. An act changes only the listener it names. The routes of the listeners follow with PLAN-UI3-35, 4; until then the status is read first and `lan` is sent as it stands.
     - The start of the console prints "Web access on" after a refusal: that is CC-035 in deliverable 2 (`EntryFlow.java:786`, still so at `a32afaee2`).
     - (minor) An address that was refused is still handed out: `web copy`, `web qr` and `web pair` check it as `web open` does.
     - (minor) A success without a proof. Decided: a missing `open` is unknown, not closed; `web disable` then reads the status and ends with 1, "not confirmed", when that says nothing either; `web enable` that answers `open: false`, and `web enable --lan`, are no success.
     - (minor) `web devices revoke a b` revokes the first and drops the second: refused with 2, as is a word behind `list`. A revocation of 0 devices says 0. Suggested commands carry `pm-operator` in a shell (`operator.devices.*`, `operator.runtime.upgrade.check_available`, `operator.config.show.unknown`). `web pair` without a code, `runtime upgrade --consent` without `--check`, and the second write of `config cleanup` that fails after the first each say so.
     - Decided: `credentials migrate` gets `--consent`, as the other verbs have it.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: with an open network listener `web enable`, `web open` and a start of the console leave it open against the mock, which answers 409 as the daemon does; each act without a proof ends with 1; each other point has a test that fails at `a32afaee2` (evidence order: `test-first`).
5. **`status` prints whole commands, only news, and nothing unknown as 0** (left by PLAN-UI3-15)
   - What:
     - (major) A command without an option is torn at 80 columns (`PrintedLines.optionsEnd`): `status.transcript` itself shows `epic findings` / `relay-hardening`. The caller marks what is a command and the writer keeps it whole; `03-dialogues.adoc:308` says it for every command.
     - (major) `status --watch` prints the whole tree again for every `system.metrics`, up to once a second (`PrintedWatch.java:142`). Decided: it prints again when something other than a passing time or a figure of the machine changed, and events that wait are taken together; `15-overview.adoc` follows.
     - (minor) A missing count of workers or build slots prints 0 (`StatusCommand.java:607`): it is left out. The page of needs, a project's detail and the ended work that could not be read are said, not left out (`:271`, `:462`, `:659`). A question without its reversibility is "unknown", not "reversible" (`QuestionsCommand.java:206`, `DecisionEnvelope.java:183`).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: the transcript of `status` at 80 columns holds every command on one line; ten `system.metrics` without another change print nothing, and three events at once print one tree; a refused page of needs, a refused project and an ended list without a project are each named; no line shows 0 for a figure that was not served (evidence order: `test-first`).
6. **Where the help says an id is shown, it is shown** (left by PLAN-UI3-15)
   - What: (major) "Id of the plan, as `plans` shows it", "Id of the epic, as the overview shows it", "Id of the project, as `projects` shows it" (`operator.en.properties:1244-1294`, `operator.plan.not_found.fix`, `operator.epic.not_found.fix`): the rows show titles and names only. Decided: the printed lists of plans, epics and projects show the id where it differs from the name; the title gives way to the width, never the id. The full-screen rows stay as they are, and the help names the printed list.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test takes the id from the printed list the help names and calls the verb with it, for a plan, an epic and a project whose names differ from their ids, at 80 columns and in both languages (evidence order: `test-first`).

### Settle first

- Since PLAN-UI3-14 every prompt goes through `ChoicePrompt` and `StartPrompt`, with one end for every dialogue: `q` or the end of the input 3, Ctrl+C 130. Build no second form.
- The client writes the sentences, never the served summary (CR2-029, CR2-030).
- **`--no-input` passes a state the server is working on** and stops at the first choice without an answer (CC-040); the test that says otherwise follows.
- **What was typed while the server worked is dropped** when the state changes (CC-042).

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 85, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21340`, app `21341`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review (deliverable 1)
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the findings of the code audit — read at `fbf90c2ef`, not run; confirm at the lines each finding names (verify-at-outline)
- OBSERVED: the major of deliverable 3 and its points on `--set`, `--reset`, `step_out`, the token's prompt and `--entry` — read again by the orchestrator at `65bc43d16`, not run; the rest by sub-agents only
  - verdict: corroborated | checked_at: 65bc43d16 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: StartPrompt.java:323; AspectRunSource.java:278,389; RolesReview.java:90; ProjectSetupChange.java:139
- OBSERVED: the majors of deliverables 4 to 6, read again by the orchestrator at `a32afaee2`, not run; their minors were read by sub-agents only
  - verdict: corroborated | checked_at: 65bc43d16 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: WebCommand.java:926 and EntryFlow.java:813 still send lan; PrintedLines.optionsEnd unchanged; PrintedWatch.java:44 still follows system.metrics
- HYPOTHESIS: the pull request stays at about 85 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/SpeechDialogue.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EntryFlowTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ProjectCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/AspectRunSourceTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SpeechRoleWalkTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/ChoicePromptTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/SpeechDialogueTest.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/terminal-client/04-console.adoc`
- HYPOTHESIS: `doc/design/terminal-client/07-transcripts-steps-4-7.adoc`
- HYPOTHESIS: `doc/design/terminal-client/08-transcripts-later.adoc`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-onboarding.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-dialogues.txt`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/onboarding/OnboardingAspect.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OnboardingSource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ProjectOnboardingSource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/LanListenerOpening.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PrintedLines.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PrintedWatch.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HelpTexts.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleWebVerbsTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PrintedLinesTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StatusCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StatusWatchTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/HelpTextsTest.java`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/status.transcript`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `doc/design/terminal-client/15-overview.adoc`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/RolesReview.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OfferedValues.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSetupChange.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SettingsAnswersTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SetupAndSettingsWalkTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/SetupScreensTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/transcript/OnboardingDialogueIT.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.de.properties`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-18, PLAN-UI3-38
- Both changed the same dialogue first; PLAN-UI3-19 and PLAN-UI3-21 follow this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-34-entry-status-block-and-setup-audit.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

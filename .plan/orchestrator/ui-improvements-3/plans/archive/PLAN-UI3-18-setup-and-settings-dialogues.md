# PLAN-UI3-18: Setting up the machine and a project, and changing the settings

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for the runbook lane, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

All setup runs through one dialogue that prints what it is served: raw keys, joined fields, `yes`. It learns to show a state, its choices and its help; the settings then say for whom they hold and what changed.

## Deliverables

1. **What a state shows**
   - What: Named columns instead of joined fields, a missing model is marked and not offered as the default, the stages of a check with their results.
   - Findings:
     - CR2-027 (major): A role without a model is offered for plain acceptance
     - CR2-028 (major): Steward's proposal ends in "Submitted?" with no reject
     - CR2-029 (major): No harness found: neither what was searched nor what to install
     - CR2-030 (major): A failed harness check looks as if it were still running
     - CR2-220 (minor): Yes/no fields in a row hide default and state
     - CR2-224 (minor): Role proposal printed as raw program data
     - CR2-228 (minor): Harness problems listed without mark, fix or missing figure
     - CR2-229 (minor): Confirming harnesses or a profile shows almost no facts
     - CR2-232 (minor): Token steps do not say what Enter does next
     - CR2-237 (minor): The harness consent does not say what is looked for or run
     - CR2-243 (minor): Changing the store or harnesses again shows ids instead of names
     - CR2-244 (minor): Dictation is shown as Off right after it was allowed
     - CR2-249 (minor): Finished setup work keeps its spinner and never gets a check mark
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Choices, keys and help**
   - What: The choices stand in the state, each with a key, what is recommended and what Enter takes; a secret is asked for as one; `?` explains the state.
   - Findings:
     - CR2-219 (minor): "Record this choice? [Enter]" hides the choice: in some steps Enter opens it, in others it records
     - CR2-221 (minor): Same act has different keys from step to step
     - CR2-222 (minor): Models consent reverses the answers and joins two questions
     - CR2-235 (minor): A token typed where the token is announced stands on the screen in clear
     - CR2-245 (minor): Leaving a setting promises that Enter continues the setup
     - CR2-251 (minor): `?` repeats the title and explains nothing
     - CR2-380 (polish): The line after leaving names dialogues as noun, sentence or question
     - CR2-381 (polish): The same answers are written with a capital or without
     - CR2-384 (polish): Dialogue titles have three weights
     - CR2-385 (polish): The act that Enter takes is bold in some dialogues only
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **The step line**
   - What: It names its level and its project, and leaves out a step that is not served.
   - Findings:
     - CR2-037 (major): Settings of one project look exactly like those of the machine
     - CR2-246 (minor): Step counter contradicts the step it names
     - CR2-252 (minor): Leaving a project setup does not say which project
     - CR2-308 (minor): Enter opens a project setup without naming it as one
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **A project's setup**
   - What: The state that is served is shown, a finished setup asks what to change, the pilot value is sent and shown.
   - Findings:
     - CR2-025 (major): A setup step shows a check mark and asks nothing
     - CR2-162 (minor): `--pilot` was given and the line still says no
     - CR2-178 (minor): Setup of an enrolled project does not ask what to change
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Tokens**
   - What: A list with state, expiry and command; never shown while typed; the buffer is cleared after every kind of failure (point 3 of PLAN-27's landing); one question before a check or a store.
   - Findings:
     - CR2-031 (major): The need to renew a credential leads to a help page
     - CR2-032 (major): `credentials status` shows a name and no status
     - CR2-033 (major): On TERM=dumb a typed token stands on the screen in clear
     - CR2-206 (minor): `config credentials --store file` asks Yes to a sentence about GitHub
     - CR2-207 (minor): `credentials verify` asks for a yes without a question
     - CR2-234 (minor): `credentials migrate` never names the move or the target store
     - CR2-236 (minor): The token screen says "Stored" before anything is stored
     - CR2-226 (minor): Failed provider says enter the token but offers no way
     - CR2-225 (minor): Checking the providers shows no single check and no date
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **The settings**
   - What: A value that is not offered is refused; before and after stand once; each value has its level and its words; a menu line explains itself.
   - Findings:
     - CR2-024 (major): Option values that do not exist are taken and most are reported as done
     - CR2-035 (major): `config cleanup --plans 60` asks to keep durations it does not show
     - CR2-036 (major): The setting just changed is shown twice, with two different values
     - CR2-209 (minor): Results of models, roles and providers do not say what was set
     - CR2-227 (minor): Settings refusal names neither cause nor a remedy
     - CR2-230 (minor): `--no-input` says --add is unused although the next step takes it
     - CR2-231 (minor): `?1` is refused where it should explain the line
     - CR2-233 (minor): "Tokens: none" beside a question about a provider token
     - CR2-238 (minor): "No consent is remembered." stands under a list of two consents
     - CR2-239 (minor): Consent dates are raw timestamps and the consequence is said three times
     - CR2-240 (minor): The documents question marks the old mode, not the chosen one
     - CR2-241 (minor): Bold and colour differ from one settings screen to the next
     - CR2-242 (minor): `plan settings` ends in four equal lines "Change a value:"
     - CR2-374 (polish): Documents, devices and cleanup stand under the heading Tokens
     - CR2-258 (minor): Ctrl+D in the settings is reported as a failure
   - From #1044, read at `150e2a6f0`: `config consents` names the step of each consent, and `consentStep` (`ConfigCommand.java:1775`) gives every kind it does not name the step "check for updates". That is wrong for `update_kit_skill`, `update_kit_server`, `update_project_skill` and `check_kit_updates`: they get a step of their own for the kit (a new text in both languages, in `08-transcripts-later.adoc#t-consents` too), and the title of `update_project_skill` gets its project. The kinds come from PLAN-UI3-12. A test goes through every `ConsentKind`, so a new kind without a step fails. A consent of a kind the terminal does not know is a row with its technical name that can be withdrawn (the operator, 2026-12-29; `consents.adoc#remembered`, written by PLAN-UI3-12), with a test of its own.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

### Settle first

- A consent is withdrawn by its id since PLAN-UI3-27 (`DELETE /api/v1/machine/consents/{consent_id}`), and `config consents --withdraw <kind>` asks which one where several projects carry the kind. Deliverable 6 changes the words of the list, not the way it withdraws; read `ConfigCommand.java` again, its line numbers are older than #1075 and #1077.
- `08-transcripts-later.adoc:204, 221` promises that `?5` lists the scripts of a consent; `config consents` has no such answer (left by PLAN-UI3-27). Deliverable 6 builds it.
- Since PLAN-UI3-14 every prompt goes through `ChoicePrompt` and `StartPrompt`, with one end for every dialogue: `q` or the end of the input 3, Ctrl+C 130. Build no second form.
- The client writes the sentences, never the served summary (CR2-029, CR2-030).
- Causes per stage of a check, two consents apart and an accept beside a reject are not served by a real runtime: built against the mock, listed in the landing as an ask.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 70, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21180`, app `21181`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the size is as the Standing Constraints estimate it: about 70 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/SpeechDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ProjectOnboardingSource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueRolesTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueSecretTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/ChoicePromptTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/AspectRunSourceTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/SpeechDialogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConfigScreensTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/CredentialsCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/CredentialsVerbsTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SecretReaderTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EntryFlowTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ProjectCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/OnboardingCatalogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-onboarding.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-settings.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-dialogues.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/console-settings.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/console-settings-de.transcript`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/terminal-client/08-transcripts-later.adoc`
- HYPOTHESIS: `doc/design/terminal-client/17-projects.adoc`
- HYPOTHESIS: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsentWithdrawTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-12, PLAN-UI3-15
- PLAN-UI3-12 brings the kinds of the consents to updates (its deliverable 10).
- The entry, the status block, the recording limit and the code audit's findings are in PLAN-UI3-34, which follows.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-18-setup-and-settings-dialogues.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

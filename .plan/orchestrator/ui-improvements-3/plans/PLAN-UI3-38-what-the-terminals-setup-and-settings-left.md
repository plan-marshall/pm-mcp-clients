# PLAN-UI3-38: The terminal's setup and settings say and do what PLAN-UI3-18 left

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for the runbook lane, staged on 2027-01-01 from the landing of PLAN-UI3-18 (`landings/PLAN-UI3-18.md`), on the operator's rule for leftovers: PLAN-UI3-34, which changes these files next, is full.
> Sources: the landing record; the findings `CR2-NNN` in `.plan/archived-orchestrators/ui-improvements-2/reviews/`; `doc/design/terminal-client/03-dialogues.adoc`, `05-` to `08-transcripts-*.adoc`; core's `state-catalogue/15-project-onboarding.adoc` and `credentials-and-enrolment/01-provider-credentials.adoc`. Read at `b11a4b030`, core at `4d3f4aab5`; nothing was run.

## Objective

#1089 merged with none of its six deliverables whole. After this plan no token stands on the screen, no role without a model can be accepted, no raw name of a field is printed, and the findings of PLAN-UI3-18 that are still open are built.

## Deliverables

1. **A secret stays off the screen, and a token says where it lies**
   - What:
     - (major, CR2-033) On `TERM=dumb` a typed token is echoed. `SecretReader.readAt` clears ECHO on JLine's dumb terminal, whose attributes never reach the real tty, so the line added by #1089 does nothing. Without a terminal that can switch the echo off, the secret is read through `System.console().readPassword()`; where that is missing too, the verb refuses and says why. The same path serves the secret of the setup (`ChoicePrompt`, near `:1103`). The buffer is cleared on every failure, also an unchecked one.
     - (major, against the contract) `CredentialsCommand.storeWire` reads `token_path` and takes `os` where it is missing. The contract answers `store`: `keychain`, `secret-service` or `file` (`01-processes-and-transport.adoc#api-no-secret-read` of the documentation), so a token in the file store is listed under the system's keychain, and `verify` sends `current=os`. Record, mock and fixtures take `store`; an absent one is "unknown". The mock's `token_path` goes.
     - CR2-235: a token typed into the menu that announces it is echoed (`printNotOffered`): the state asks for the token first, and a refused answer is never printed back there.
     - `credentials status` of an expired token names the plans it holds, as the list does (one function for both); one entry that cannot be read is "unknown" in its row and the list goes on.
     - CR2-206, CR2-207, CR2-234: `config credentials --store`, `credentials verify` and the result of `credentials migrate` name what is asked, the old store and the new one. CR2-232: nothing is "stored" before it is stored. One store has one name in both languages (`store_os`, `onboard.value.os`).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test with a real pseudo-terminal, or an `*IT` against the binary, shows that a token typed on `TERM=dumb` is not in what the terminal received, and it fails at `b11a4b030`; the three stores and an absent one each give their words from the contract's answer; each other point has a test that fails at `b11a4b030` (evidence order: `test-first`).
2. **What a state shows**
   - What:
     - (major, CR2-027) `roles.review` still offers `accept` with Enter while a role has no harness or no model: only a link `set` is held back, and the mock's link is `accept`. As in the web app (`RolesReview.svelte:822`), no link that accepts is offered while a role is open, and the prompt names the open roles (`onboard.roles.review.open_roles`). The way to choose for that role stays, also in a later run.
     - (major, new with #1089) The rows of a list print the wire's names: `model_id`, `source`, `kind`, `step`, and `{provider}` unfilled (`StateDialogue.addListField`, `labelOf`, `listItemName`), in `catalogue.select`, `store.choose`, `providers.select` and `onboard.summary`. A field without a label is left out again, as the Javadoc of `content` says; models are named by their id, harnesses by their name.
     - CR2-028: the steward's departures are each accepted or rejected and sent as `departures[]` with `role` and `decision`, as the web app does; the mock is ours and serves it. CR2-224: the arrow points from the old value to the proposal, as `07-transcripts-steps-4-7.adoc` shows it.
     - CR2-029, CR2-030: the client's own sentence instead of the served summary. CR2-220: why a store is recommended. CR2-229: the digest of `harness.confirm`. CR2-244: "no method allowed" instead of "Off".
     - CR2-249: a check that ended in a failure gets ✗, not ✓ (`finishProgress`); a passed line in a mixed list gets ✓ (the wire says `fail`, the code compares `failed`). One double blank (`Glyphs.SEP + " "`).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock's own `roles.review` Enter accepts nothing while a role is open; no list of any setup state of the mock prints a wire name or a brace, held by a test over all of them in both languages; one departure is accepted and one rejected in one answer; each other point has a test that fails at `b11a4b030` (evidence order: `test-first`).
3. **Choices, keys and help**
   - What: CR2-219: what Enter records stands before it is pressed, also for choices that ask for a value. CR2-221: no act without its key where the design gives one (`file` in `store.choose`). CR2-222: two consents are two questions; "Model tokens: none" does not stand over a consent whose tokens are not known yet. CR2-251: each state's `?` explains it in words of its own; the generic sentence promises neither `?<n>` nor a default where there is none. CR2-380, 381, 384, 385: as `03-dialogues.adoc` decides them (the act that Enter takes is bold).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding has a test that fails at `b11a4b030`, over the mock's own states and not over an invented frame; a test holds that every setup state has an explanation in both languages (evidence order: `test-first`).
4. **The step line and a project's setup**
   - What:
     - CR2-246: a state without a step (`wait.*`) shows no counter. CR2-037: `config set … --project` names the level in its result. CR2-252, CR2-308: the leave line names the project wherever the client knows it, and the greeting names an open setup as one.
     - (minor) `project setup <id> <step>` opens another step than the one named without a word, and Enter records it: the step is mapped to the contract's link (`aspect:operator_values`, `aspect:team_settings` and so on), the mock serves it, and another state that comes back is said.
     - CR2-178: a project that is set up asks what to change: `project.completed` with `reconcile`, `aspect:<name>` and `rename` (core, `15-project-onboarding.adoc:125`); the mock serves it.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each step named on the line opens that step against the mock, and an answer with another step is said and records nothing on Enter; a project that is set up offers the three ways; each finding has a test that fails at `b11a4b030` (evidence order: `test-first`).
5. **The settings**
   - What:
     - CR2-024: a value outside a known set is refused before it is sent, for every aspect and not for three: `models --allow`, `roles --set`, `providers --use`, `harnesses --default`, `config set` with an unknown key, `credentials set --kind`. Where the set comes from the runtime it is read there; `language --model` takes what its help says. The refusal has the form of `01-commands.adoc:292`.
     - `?5` of `config consents` lists the scripts of a consent, as `08-transcripts-later.adoc:204` promises: PLAN-UI3-18 had it and its landing does not name it. `ConsentRecord` has a count only: record and mock get the list; the landing names it as an ask.
     - A key that needs quotes is run with them (`ConfigCommand`, `Item.command`): the raw key is run, the quoted one is shown. `config documents --mode` prints its rows once. CR2-036: the store shows one value, and the label instead of the technical key.
     - CR2-209: the result of models, roles and providers says what was set. CR2-225: the checks of the providers stand in lines with their time (core, `01-provider-credentials.adoc`, _Again later_; the mock serves them). CR2-227, CR2-239, CR2-241: one remedy and not two, the consequence once, one weight for the titles.
     - German: the step texts of a withdrawn consent stand in the dative.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each refused value sends nothing; `?5` names each script; a key with a slash is rotated from the menu; each other point has a test that fails at `b11a4b030` (evidence order: `test-first`).

### Settle first

- **The documents and the tests are part of each deliverable.** These places do not show what is built: `05-transcripts-entry.adoc:465`, `07-transcripts-steps-4-7.adoc:305`, `08-transcripts-later.adoc:158-177` and `:260`, `19-actions.adoc:180`, and `consents.adoc` for "Model tokens". No document has the step line with the project.
- Tests that cannot fail are repaired with the part they belong to: `ProjectCommandTest.projectSetupOwnStepAcceptsTheOperatorState`, `SecretReaderTest` (the flag of a dumb terminal's object), `ConfigSettingsTest.menuExplainsAnItemOnQuestionMarkOne` (its `err`), and in `SetupSettingsDialogueFindingsTest` the frames that differ from the mock's (`roleWithoutModelIsMarked`, `questionMarkExplainsTheState`, `consentChoicesAreInDesignOrder`).
- Repaired before PLAN-UI3-18 and not to be built again: CR2-035, CR2-226, CR2-237, CR2-238, CR2-258 and the dates of CR2-239.
- "Ask to core" holds only for what neither core's state catalogue nor the documentation states. The mock is ours: a state the contract has is served there.
- Every prompt goes through `ChoicePrompt` and `StartPrompt`: `q` or the end of the input 3, Ctrl+C 130. Build no second form.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 70, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The lines named here are leads,** read at `b11a4b030`: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21380`, app `21381`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: the majors of deliverables 1 and 2, `?5` and the quoted key, read again by the orchestrator at `b11a4b030`, none of them run; that a dumb terminal's attributes never reach the tty was read by a sub-agent in JLine 4.7.1
- HYPOTHESIS: the other points were read by sub-agents only; confirm each at its place (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 70 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it.

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/SpeechDialogue.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ProjectCommandTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConfigSettingsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/CredentialsCommandTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/CredentialsVerbsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConfigAspectValuesTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/SetupSettingsDialogueFindingsTest.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/PromptKeys.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ProjectOnboardingSource.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SecretReaderTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConsentWithdrawTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueRolesTest.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/onboarding/ConsentRecord.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/terminal-client/05-transcripts-entry.adoc`
- HYPOTHESIS: `doc/design/terminal-client/07-transcripts-steps-4-7.adoc`
- HYPOTHESIS: `doc/design/terminal-client/08-transcripts-later.adoc`
- HYPOTHESIS: `doc/design/terminal-client/19-actions.adoc`
- HYPOTHESIS: `doc/design/shared/consents.adoc`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/console-settings.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/console-settings-de.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-onboarding.txt`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-18
- PLAN-UI3-34, PLAN-UI3-19 and PLAN-UI3-21 change the same dialogues after this plan.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-38-what-the-terminals-setup-and-settings-left.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

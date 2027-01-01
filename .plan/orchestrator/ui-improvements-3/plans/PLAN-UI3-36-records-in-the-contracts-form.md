# PLAN-UI3-36: The records of decisions, epics and the start in the contract's form

epic: ui-improvements-3
workstream: WS-04

> Staged plan spec for the runbook lane, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: `doc/specification/runtime-model/06-event-catalogue.adoc` (the closed catalogue, with the streams of each event); `02-local-api-resources.adoc#event-streams` of `plan-marshall-documentation`; finding CC-123 in `reviews/2026-12-27-cli-code/findings.md`. Read at `150e2a6f0`.

## Objective

Where the clients carry a spelling of their own (the dependency of a part, an epic's title, the type of an answer, the reason of an act that is not offered, a refused commit, a revocation), the records, the mock and both clients take the contract's. With them go the body of an answer and the place of a piece of a reply. Cut out of PLAN-UI3-25 on 2026-12-30.

## Deliverables

1. **The members the clients have in a form of their own**
   - What:
     - **The dependency of a decision's part:** the contract has `part_key` on a part and `depends_on`, options of another part (`02-link-grammar.adoc:171` of core). `DecisionPart.dependency` is a sentence in English; the terminal reads it with a pattern (`DecisionText.DEPENDENCY`), the web app takes the first number in it (`DecisionView.dependencyIndex`), and a sentence without one makes the part available at once. The record, both clients and the scenarios change together; the words are `decision.part.depends_on`.
     - **An epic's title:** the epic's resource answers `title`, and `display_name` is its project's (`02-local-api-resources.adoc:208`). `EpicResource` reads the epic's own name from `display_name`. The record, the web client's type, both epic views and the scenarios change together.
     - **The type of an answer** is `one`, `several` or `value` (core, `06-envelopes-questions-deadlines.adoc:138`). `AnswerType` has `one_option` and `several_options`, and `DecisionView.svelte` compares with the same words. The enum, both clients, the scenarios and `scripts/typical-run/answers.py` change together, without a second spelling.
     - **The reason why an act is not offered** is a message key with its arguments (core, `01-representation-and-link-forms.adoc:281`). `ActionAvailability.reason` is a text. The record carries key and arguments, the mock sends them, and both clients write the words in both languages; a key a client does not know gets a sentence of its own, never the raw key. The list is closed since documentation #314 (the operator's decision D1; `01-processes-and-transport.adoc#local-api`, _Endpoint names_): `plan_ended`, `epic_ended`, `project_released` and `act_not_available`, the last with optional arguments for the detail. Core has the same list since #1379 (`PlanActRefusal`; ADR `workflow-epic/003`): a released project is named before an ended plan or epic, every writing act of an ended epic is refused with `epic_ended`, and its chat stays offered; the mock answers in this order. A disabled chat keeps its own list, `chat_disabled_reason` (`role_undefined`, `role_unqualified`, `no_planning_role`, `tool_set_advisory`), or the reason its start is not ready. Read at `f838cb295`: `WorkActions` and `error.{en,de}.properties` know the first and the last only. The mock serves all four, an ended epic with its chat still offered among them; the engine sends `epic_ended` and `project_released` later (sent to core's closure epic by the document review).
     - **A refused commit** is the fact `commit_refused` (`reason`, `detail`) after a refused creation (core, `state-catalogue/09-bootstrap-and-lessons.adoc:87`). `StartStateResource` writes it to the facts and to its own member `start`, and reads only `start` (`:207`, `:258`, `:296`, read at `6906df1db`); the web client's type has it below `start` too (`client.ts:2262`). Both read the fact, and the second place goes. PLAN-UI3-11 works in `StartView`: look at it as that plan left it.
     - **The revoking device and the moment** on `stream.closed`: `06-event-catalogue.adoc` names the three members `channel`, `device` and `revoked_at` since #1072, as `EventName` does; their form is still to be stated there, `device` as the label and `revoked_at` in RFC 3339 UTC, and the mock sends the device, which it leaves out today. The event speaks of one connection and is never replayed after a reconnect (documentation #314, #1062): the mock keeps it out of its replay.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads both members in the contract's form and fails at `150e2a6f0`; a part that depends on one option of another opens for that option and stays shut for the others, in both clients; the German terminal shows no English there; both clients show an epic whose title and whose project's name differ; a part of each of the three answer types is read, shown and answered in both clients, as far as the contract names the body of the answer; an act that is not offered gives its reason in both languages, each of the four keys against the mock, and an unknown key shows no raw key; a client that reconnects after a revocation gets no second `stream.closed`; an answer that carries `commit_refused` in the facts only shows the refusal in both clients; the event `stream.closed` of a revocation carries the three members the catalogue names (evidence order: `test-first`).
2. **The mock refuses every incomplete event**
   - What: `05-mock-runtime.adoc:75` promises that the mock refuses an event without a member the catalogue requires. PLAN-UI3-4 built it for the load of a scenario and for the kinds with a reader in `EventRecords` only (`ScenarioLoader.java:1391`, read at `0488d4c84`). `POST /mock/broadcast` checks extra members only, but for the chat events and `plan.change_captured` (`MockRuntimeEngine.java:10452-10491`); events without a reader load incomplete, among them `cleanup.progress`, `job.*`, `task.ended`, `epic.row_changed` and `activity`. Both ways take one check against the members of `EventName`; a member the catalogue calls optional is no missing one.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: for every name of the catalogue a scenario and a broadcast without one required member are refused with the name of the member, and one without an optional member is taken (evidence order: `test-first`).
3. **What a draining runtime still runs**
   - What: (from core #1377, `8651bbdae`; `runtime-lifecycle/01-startup-recovery-drain.adoc#runtime-lifecycle-operations`) The status of a draining runtime lists what still runs: for each item its kind (`job`, `task`, `server`), its id and, where it has one, its scope; sorted, cut at 50 with the full count, and marked incomplete where a participant could not be read. `RuntimeStatus` has names as plain strings and a count. Record, mock and both clients take the structured list; the clients write the words for the three kinds, say `+N more` from the full count, and say that the list is not complete where it is not. `runtime.draining` comes again when the list has changed, at most once a second and never after the end: it carries no list, and both clients read the status again on it. No command line and no path is shown. `system.adoc:173` and `:242` follow.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads list, full count and mark; against the mock, in both clients and both languages, a drain with a job, a task and a server shows the three by kind and gets shorter on the repeated event, 60 items show the count that is left out, and an incomplete list says so (evidence order: `test-first`).

### Settle first

- Deliverable 3: the documentation states no names for the members on the wire yet. Read `02-local-api-resources.adoc` and core's `doc/plans/owed-outside.adoc` (_The list a drain waits for_) again; if neither has them, take `running[]` with `kind`, `id` and `scope`, `running_total` and `running_incomplete`, as the engine names them, and name them in the landing as an ask to the contract.
- **The body of an answer** has its form since 2026-12-30: core staged it as PLAN-CL-126, deliverable 3 (`pm-mcp-core-closure`, read at `6e1fbab64`): `revision`, and `parts[]`, each with `question_id` and `branch_keys[]` or `value`, `own_words`, `note`; or for the whole decision, instead of `parts`, `none_fits: true` or `later: true`. The choice is always a list, also for a part of the type `one`; `channel` and `device_id` are refused. A part is named by `question_id`, not by the `part_key` we proposed. Both clients and the mock send and read this form with the types of deliverable 1, against the mock, whether core has built it or not. Read `02-link-grammar.adoc` (`question-answer`) again first: if it differs by then, it wins. Core has built it (#1377, `8651bbdae`): `question-answer.schema.json` has this form, `parts` holds 1 to 6.
- **The place of a piece of a reply** (same plan, deliverable 4): `chat.turn.delta` carries `offset`, the length of the text before the piece in UTF-16 code units. Our event catalogue (`06-event-catalogue.adoc`) names the member, the mock sends it, and both clients lay a piece at its place instead of appending it (web app) or guessing by the overlap (terminal). A piece without it is taken as today. It goes with deliverable 1.
- The definition of `depends_on` of a decision's part is in core's `06-envelopes-questions-deadlines.adoc#question-envelope-schema`; only the line in `02-link-grammar.adoc` was read. Read it before deliverable 1.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 80, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The lines named here are leads,** read at `150e2a6f0`, while PLAN-UI3-4, -10 and -15 were running: read each place again.
- **The catalogue is right, the code follows it.** A stream or a member of an event is never changed here to fit a client. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21360`, app `21361`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each of the six forms differs from the contract — read at the commits the deliverable names
- HYPOTHESIS: the pull request stays at about 80 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionPart.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/EpicResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventKind.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/decision/DecisionRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/control/ControlRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/event/EventKindTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/AnswerType.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ActionAvailability.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/WorkActions.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/StartStateResource.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/start/StartCodecTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/start/StartContractTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/StartRegistryTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ControlScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatNarrativeCompletenessTest.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/typical-run.json`
- OBSERVED: `pm-mock-runtime/scripts/typical-run/answers.py`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/actions/ActionMenusTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/DialogueRepairTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/QuestionsCommandTest.java`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/startAnswer.ts`
- OBSERVED: `pm-web-app/src/lib/views/startAnswer.test.ts`
- OBSERVED: `pm-web-e2e/tests/voice.spec.js`
- OBSERVED: `doc/specification/runtime-model/06-event-catalogue.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/event/EventName.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/DecisionText.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/DecisionTextRowsTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ControlFixture.java`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecisionsScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioLoader.java`
- OBSERVED: `doc/specification/runtime-model/05-mock-runtime.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/system/RuntimeStatus.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/system/RuntimeDrainingEvent.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/system/SystemRecordsTest.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/+layout.svelte`
- HYPOTHESIS: `doc/design/shared/system.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-10, PLAN-UI3-15
- It shares fifteen code files with PLAN-UI3-29 and nine with PLAN-UI3-9 (`DecisionView`, `EpicView`, `client.ts`, the mock engine): it does not run beside either without the operator's decision. PLAN-UI3-25 follows this plan.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-36-records-in-the-contracts-form.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

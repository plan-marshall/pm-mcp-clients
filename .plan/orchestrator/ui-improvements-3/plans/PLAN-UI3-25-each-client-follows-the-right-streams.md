# PLAN-UI3-25: Each client follows the right streams

epic: ui-improvements-3
workstream: WS-04

> Staged plan spec for `/land-spec`, cut on 2026-12-29 on the operator's word ("1" to staging a plan of its own for the streams).
> Sources: `doc/specification/runtime-model/06-event-catalogue.adoc` (the closed catalogue, with the streams of each event); `02-local-api-resources.adoc#event-streams` of `plan-marshall-documentation`; finding CC-123 in `reviews/2026-12-27-cli-code/findings.md`. Read at `150e2a6f0`.

## Objective

The contract sends a decision, a report, a state, a step of progress and the tokens on the stream of their plan, epic, entry, project or of the reports, never on the runtime-wide one. Both clients wait for them on `/api/v1/events`. The mock hides it, because it sends every event there. Against a real daemon a decision and a report would not be announced by their events, and an open page would miss them. After this plan each client opens the streams its page needs, and the mock sends each event only where the catalogue says.

## Deliverables

1. **The web app: one connection per stream, opened by who needs it**
   - What: `client.ts` shares one connection for `/api/v1/events` among its listeners; every other path opens a connection per caller. The sharing becomes the rule for each path: the first listener opens it, the last closes it, and resume (`Last-Event-ID`), `reset`, retry, the end of a pairing and `stream.closed` hold for each stream by itself. A plan's page and its chat share the plan's stream. A listener that follows an event sent on two streams (`phase.changed` on R, P and E) reads once, not twice.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: two listeners of one path make one request and the last to leave ends it; a `reset` on a plan's stream reads that plan again and nothing else; a revoked device is reported once with three streams open; an event that arrives on two open streams causes one read (evidence order: `test-first`).
2. **The web app: the shell**
   - What: The shell follows R and the reports stream (`/api/v1/reports/events`). A decision that opens or leaves is learned from `needs_operator.changed`, which is on R, and from the read of what waits; `runtime.ts` waits for `decision.opened`, `decision.answered` and `decision.closed` on R today (`DECISION_EVENTS`), and for `report.sent` and `report.read` (`REPORT_EVENTS`). `progress.changed` and `state.entered` of the machine's setup are on M (`RECORD_EVENTS`): followed while the setup is open.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: with the mock sending by the catalogue, a decision of a plan whose page is not open is announced once, its count and its row follow, and it leaves quietly when it is answered elsewhere; this client's own answer is not announced as another's; a new report raises the count and one read in another browser lowers it; a step of the setup taken in the terminal shows in the open setup (evidence order: `test-first`).
3. **The web app: the pages**
   - What: A plan's page follows P, an epic's page with its intent and its decomposition E, a decision the stream of its scope (P, E, W, M or N), the list of reports the reports stream, each beside R, and closes it when it is left. Today `PlanView`, `EpicView`, `EpicDecompositionView`, `EpicIntentPanel`, `DecisionView` and `ReportsView` follow R only. On it these never arrive: the four events of a decision, `epic.auto_changed`, `epic.register_changed`, `epic.decomposition_changed`, `tokens.changed`, `source.*`, `instance.changed`. The sets in `refreshEvents.ts`, `planEvents.ts`, `epicEvents.ts`, `intentEvents.ts` and `decisionEvents.ts` name the stream they are read from, and a test checks each name against `EventName.java` **with its streams**.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: the test of the sets fails at `150e2a6f0` for each event above; a browser test for each page changes its subject from outside and sees the page follow without a reload; leaving a page ends its stream; a switch from one plan to another follows the second only (evidence order: `test-first`).
4. **The terminal: the console and its notices**
   - What: The console follows R and the reports stream; a decision is announced from `needs_operator.changed` and the read behind it (`NeedsOperatorNotices` does part of it). `ConsoleNotice` and `EventKind` still make a notice of an event R never carries. The cursor, the reset and the reconnect line stay one for the operator with two streams open: one line for a lost connection, one for its return.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock sending by the catalogue, a decision and a report are announced once each and held during a dialogue as before; a decision answered in the web app prints what it prints today; a runtime that goes and comes back prints two lines, not four; the thread of each stream ends with the console (evidence order: `test-first`).
5. **The terminal: the full screen, the dialogues and `system --watch`**
   - What: The levels of a plan, an epic, the reports and a decision follow their own stream while they are shown (`OverviewFullScreenApp.STRUCTURAL_EVENTS` holds `tokens.changed`, `state.entered`, `state.left` and `instance.changed`, none of them on R; `isReportEvent` the two of the reports). A setup dialogue follows M or W, as `03-dialogues.adoc` describes it with `GET /api/v1/events`. **`system --watch` waits for `system.update`, which no catalogue has** (`SystemCommand.java:132`), so it never prints again: the event is `system.metrics`; its test sends the wrong name too (`SystemWatchD4Test.java:90`).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test each for a plan, an epic and the reports changes the subject from outside and sees the level follow; going a level up ends the stream; `system --watch` prints again on `system.metrics`, and no name of an event in `pm-operator` is outside `EventName` (evidence order: `test-first`).
6. **The mock sends by the catalogue**
   - What: `MockRuntimeEngine.streamTargetsOf` adds the runtime-wide stream to every event. The targets come from `EventName.streams()` together with the event's scope, so R gets only what the catalogue gives it; an epic's stream gets the events of its plans the catalogue marks with E; `/api/v1/machine/events` is the machine scope's stream and no second name of R; a path that ends in `/events` and is none of the catalogue's is refused instead of answered as R. An event no stream takes is an error of the scenario, said by name. `EventStreamScopeTest` asserts today that a plan event reaches both. From the landing of PLAN-3 (#1040): the mock sends no `epic.decomposition_changed` when a chat changes the draft (`applyEpicDecompositionChange`); it does so here.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test goes through every `EventName` and finds it on each stream of the catalogue and on no other; an unknown event path answers `404`; all scenarios load; the suites of `pm-web-app`, `pm-web-e2e` and `pm-operator` pass against it (evidence order: `test-first`).
7. **The members the clients have in a form of their own**
   - What:
     - **The dependency of a decision's part:** the contract has `part_key` on a part and `depends_on`, options of another part (`02-link-grammar.adoc:171` of core). `DecisionPart.dependency` is a sentence in English; the terminal reads it with a pattern (`DecisionText.DEPENDENCY`), the web app takes the first number in it (`DecisionView.dependencyIndex`), and a sentence without one makes the part available at once. The record, both clients and the scenarios change together; the words are `decision.part.depends_on`.
     - **An epic's title:** the epic's resource answers `title`, and `display_name` is its project's (`02-local-api-resources.adoc:208`). `EpicResource` reads the epic's own name from `display_name`. The record, the web client's type, both epic views and the scenarios change together.
     - **The type of an answer** is `one`, `several` or `value` (core, `06-envelopes-questions-deadlines.adoc:138`). `AnswerType` has `one_option` and `several_options`, and `DecisionView.svelte` compares with the same words. The enum, both clients, the scenarios and `scripts/typical-run/answers.py` change together, without a second spelling.
     - **The reason why an act is not offered** is a message key with its arguments (core, `01-representation-and-link-forms.adoc:281`). `ActionAvailability.reason` is a text. The record carries key and arguments, the mock sends them, and both clients write the words in both languages; a key a client does not know gets a sentence of its own, never the raw key. The list is closed since documentation #314 (the operator's decision D1; `01-processes-and-transport.adoc#local-api`, _Endpoint names_): `plan_ended`, `epic_ended`, `project_released` and `act_not_available`, the last with optional arguments for the detail. A disabled chat keeps its own list, `chat_disabled_reason` (`role_undefined`, `role_unqualified`, `no_planning_role`, `tool_set_advisory`), or the reason its start is not ready. Read at `f838cb295`: `WorkActions` and `error.{en,de}.properties` know the first and the last only. The mock serves all four, an ended epic with its chat still offered among them; the engine sends `epic_ended` and `project_released` later (sent to core's closure epic by the document review).
     - **A refused commit** is the fact `commit_refused` (`reason`, `detail`) after a refused creation (core, `state-catalogue/09-bootstrap-and-lessons.adoc:87`). `StartStateResource` writes it to the facts and to its own member `start`, and reads only `start` (`:207`, `:258`, `:296`, read at `6906df1db`); the web client's type has it below `start` too (`client.ts:2262`). Both read the fact, and the second place goes. PLAN-UI3-11 works in `StartView`: look at it as that plan left it.
     - **The revoking device and the moment** on `stream.closed`: `06-event-catalogue.adoc:26` says "the channel and device that revoked it and when" and names no members; `EventName` chose `channel`, `device` and `revoked_at`. The catalogue is this repository's: it names the three members, `device` as the label and `revoked_at` in RFC 3339 UTC, and the mock sends the device, which it leaves out today. The event speaks of one connection and is never replayed after a reconnect (documentation #314, #1062): the mock keeps it out of its replay.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads both members in the contract's form and fails at `150e2a6f0`; a part that depends on one option of another opens for that option and stays shut for the others, in both clients; the German terminal shows no English there; both clients show an epic whose title and whose project's name differ; a part of each of the three answer types is read, shown and answered in both clients, as far as the contract names the body of the answer; an act that is not offered gives its reason in both languages, each of the four keys against the mock, and an unknown key shows no raw key; a client that reconnects after a revocation gets no second `stream.closed`; an answer that carries `commit_refused` in the facts only shows the refusal in both clients; the event `stream.closed` of a revocation carries the three members the catalogue names (evidence order: `test-first`).

### Settle first

- **Order.** The mock comes last, in the last pull request: today it sends a scoped event on both streams, so each client can move first and `main` stays green in between. The tests of deliverables 1 to 5 run against the mock as deliverable 6 leaves it, from the first commit on in the branch; the landing says how each part was tested before the mock changed on `main`. No switch between two behaviours of the mock lands.
- **Open connections of a browser.** Over HTTP/1.1 a browser holds about six connections to one address, for all its tabs together. R, the reports, a page's stream and a task's activity are four, so a second tab can block every request. Measure it first with two and three tabs against the mock and look up whether the real web listener speaks HTTP/2. If it does not hold, the choice (one tab that shares its streams, fewer streams, or an ask to the daemon) is the operator's, before deliverable 1.
- **What `needs_operator.changed` cannot say:** it carries the new summary, not which decision, its revision or the channel of the answer. What a notice names beyond that comes from the read; what the read lacks too is listed in the landing as an ask, and the notice leaves it out.
- **The body of an answer** has its form since 2026-12-30: core staged it as PLAN-CL-126, deliverable 3 (`pm-mcp-core-closure`, read at `6e1fbab64`): `revision`, and `parts[]`, each with `question_id` and `branch_keys[]` or `value`, `own_words`, `note`; or for the whole decision, instead of `parts`, `none_fits: true` or `later: true`. The choice is always a list, also for a part of the type `one`; `channel` and `device_id` are refused. A part is named by `question_id`, not by the `part_key` we proposed. Both clients and the mock send and read this form with the types of deliverable 7, against the mock, whether core has built it or not. Read `02-link-grammar.adoc` (`question-answer`) again first: if it differs by then, it wins.
- **The place of a piece of a reply** (same plan, deliverable 4): `chat.turn.delta` carries `offset`, the length of the text before the piece in UTF-16 code units. Our event catalogue (`06-event-catalogue.adoc`) names the member, the mock sends it, and both clients lay a piece at its place instead of appending it (web app) or guessing by the overlap (terminal). A piece without it is taken as today. It goes with deliverable 7.
- The definition of `depends_on` of a decision's part is in core's `06-envelopes-questions-deadlines.adoc#question-envelope-schema`; only the line in `02-link-grammar.adoc` was read. Read it before deliverable 7.
- Each stream keeps the rule of a silent stream (#1028), which PLAN-UI3-9 brings to the web app and PLAN-UI3-20 to the console: the later plan applies it to every stream that is open.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 140, so **three pull requests**: deliverable 7 (about 45), then 1 to 3 (about 40), then 4 to 6 (about 55). Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The lines named here are leads,** read at `150e2a6f0`, while PLAN-UI3-4, -10 and -15 were running: read each place again.
- **The catalogue is right, the code follows it.** A stream or a member of an event is never changed here to fit a client. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21250`, app `21251`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: the mock gives every event to the runtime-wide stream — read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` `:3118-3143` at `150e2a6f0`
- OBSERVED: no production code reads `EventName.streams()`, only tests do — searched in the Java sources at `150e2a6f0`
- OBSERVED: the console, the full screen and `system --watch` open `/api/v1/events` only, a task's activity and the chat aside — read in `PmConsole.java:1290`, `OverviewFullScreenApp.java:1697`, `SystemCommand.java:125`
- OBSERVED: the catalogue sends the events of a decision on P, E, W, M and N and those of the reports on Rep — read in `06-event-catalogue.adoc` at `150e2a6f0`
- HYPOTHESIS: the real daemon sends by the catalogue — not read; confirm in `plan-marshall-mcp` at `origin/main` (verify-at-outline)
- HYPOTHESIS: the change is about 140 files in three parts, each below 90 — confirm by counting at the setup (verify-at-outline)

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
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/CatalogueEvents.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/EventStreamScopeTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/CatalogueEventsOverHttpTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecisionsScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ReportsScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/EpicViewScenarioTest.java`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts`
- OBSERVED: `pm-web-app/src/lib/api/streamState.test.ts`
- OBSERVED: `pm-web-app/src/lib/chat/client.ts`
- OBSERVED: `pm-web-app/src/lib/chat/store.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/refreshEvents.ts`
- OBSERVED: `pm-web-app/src/lib/stores/refreshEvents.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/planEvents.ts`
- OBSERVED: `pm-web-app/src/lib/views/epicEvents.ts`
- OBSERVED: `pm-web-app/src/lib/views/decisionEvents.ts`
- OBSERVED: `pm-web-app/src/lib/components/intentEvents.ts`
- OBSERVED: `pm-web-app/src/lib/components/EpicIntentPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-e2e/tests/stream-resume.spec.js`
- OBSERVED: `pm-web-e2e/tests/decisions.spec.js`
- OBSERVED: `pm-web-e2e/tests/reports.spec.js`
- OBSERVED: `pm-web-e2e/tests/helpers/mockRuntime.js`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/NeedsOperatorNotices.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/DecisionText.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleEventsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNeedsNoticeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnnouncedDecisionNoticeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OverviewFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ReportsFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewFullScreenAppTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/system/SystemWatchD4Test.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/DecisionTextRowsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ControlFixture.java`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/13-cli-event-contract.txt`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/console-notices.txt`
- OBSERVED: `doc/design/shared/needs-and-find.adoc`
- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-10, PLAN-UI3-15
- The three were running when this was cut and change the mock, the settings and the console. PLAN-UI3-13, the last look at every web view, follows this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-25-each-client-follows-the-right-streams.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

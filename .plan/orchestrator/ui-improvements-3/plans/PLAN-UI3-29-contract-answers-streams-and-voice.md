# PLAN-UI3-29: What the contract answered, a stream that falls silent, and the voice

epic: ui-improvements-3
workstream: WS-04

> Staged plan spec for the runbook lane, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The members the contract has named since documentation #314 reach `pm-api`, the mock and both clients, a silent event stream is replaced, everything that blocks is announced, and dictation keeps the selection and its limit. Other plans build on it: PLAN-UI3-9 and PLAN-UI3-30 on deliverable 1, PLAN-UI3-33 on deliverable 3, PLAN-UI3-34 on deliverable 6. Cut out of PLAN-UI3-9 on 2026-12-30.

## Deliverables

1. **What the contract answered: reviews, decisions and the chat**
   - What: Documentation #314 (`b011b1f`, 2026-12-30) answered the clients' questions, and `06-event-catalogue.adoc` and `decisions.adoc` followed in #1062. Read at `f838cb295`, no code knows any of it. `pm-api`, the mock and both clients together:
     - **A review's item** (R-2, R-3; `02-local-api-resources.adoc#register-review`) carries `disposition_origin` when it was decided in a chat, `draft` (with `item_id`) and `read_back` (with `item_id`). `ReviewResource` holds one `draftedPlan` and one `readBack` for the whole review, `ReviewItemResource` neither: they move to the item. Both clients offer the act on a drafted plan of an earlier run, under its own item only, and the mark `changed in the chat` comes from the wire.
     - **An item nobody has decided yet** (major, landing of PLAN-UI3-4): the answer names the operator's `disposition` "so far", and the engine's own record has `null` while an item is undecided. Java reads an absent one as open (`ReviewItemResource.java:133`); the web app compares with `'open'` (`FindingsReviewModal.svelte:143,286`, `reviewProposal.ts:49`), so without the member it has no open item, nothing for _Accept the rest_, and shows a raw key. Absent and `null` are open in both clients, decided where `client.ts` reads the answer. Core answered on 2026-12-31: the wire carries the stored object with `kind` `keep`, `drop`, `promote`, `edit` or `move_to_watches` (with its `trigger`; `promote` with the drafted row; `store-schemas/04-epic-and-change-ledger.adoc:179` of core, `review-draft.schema.json`), and `null` while undecided. `ReviewDisposition` (`open`, `kept`, `watch`, `dropped`, `promoted`) goes; the record, the mock, `FindingsReviewModal.svelte`, `reviewProposal.ts` and `ReviewDialogue` read the object, without a second spelling.
     - **The revision of a draft** (core's answer, 2026-12-31): every write of an epic's decomposition draft and of a register review's draft raises a `revision`; an act or a commit names the one it was made on and is refused with `conflict` when it is older. `DecompositionResource` has the member, no act sends it. Both clients send it; on `conflict` the draft is read again, typed words stay, and what changed is said. Comparing the shown plans with the ones last checked goes. Core has built it (#1386, `4a82cc25e`; ADR `core-store/185`, `workflow-epic/021`): the revision is counted on after a draft was deleted, so a later draft never has an earlier number, and the refusal carries the current revision and draft.
     - **A row of the decomposition** (core's answer, 2026-12-31) has no order and no list of deliverables: the order is the place in the list, and the deliverables stand in the section's text. `DecompositionPlan.deliverables` goes from record, mock and both clients, which show the section's text; how the text looks there stands in no design: ask the operator.
     - **A changed row of a decomposition's draft** carries `origin`: its mark comes from the wire too (`EpicDecompositionView`).
     - **Who answered a decision** (D-2): the closing `answer` and the event `decision.answered` carry `device`, the label, for the channel `web`. `DecisionAnsweredEvent` has address, revision and channel. The web app then says `decision.chat.closed_elsewhere`, else `…_no_device`, as `decisions.adoc:130` states; the terminal's sentence names neither and stays.
     - **A message for a chat that is gone** (C-4): `ChatTurnRequest` sends `chat_id`; on `409` `conflict` the text stays with its writer, who is told that another chat is open now. It is not sent again by itself.
     - **Whether the role may propose a revision now** (C-5): the chat's reading carries `can_propose_revision`. The clients follow it and derive nothing from the phase.
     - **The plan of a task or a file** (C-6): a reference of these kinds may carry `subject` `{kind, id}`. **`TurnRef` throws on it today**, so one such reference makes the turn unreadable. With it the chip leads to its plan (WC-049); without it, it stays text.
     - **The question a project's setup waits on** (S-2): the setup's wait state carries `question_id`, absent while it waits on none. The chat of the setup opens on that decision (`…/workspace/decisions/{question_id}/chat`), in the web app beside the step; the clients still never pick it from the list of decisions. PLAN-UI3-11 left this out, PLAN-UI3-26 works in `ProjectOnboardingView.svelte` and lands first.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads each member, and an answer without it; against the mock, in both clients unless one is named: a review with two drafted plans, closed and opened again, shows each under its item and stages the right one; a review whose items carry no `disposition`, and one with `null`, offers every item as open in both clients, and each of the five kinds is shown in words in both languages; an instruction, an acceptance and a commit against an older revision are refused, keep what was typed and show the draft that stands; the mark of the chat is there in a second browser; a decision answered in another browser names that browser in the web app; a message to a chat that was replaced is refused, keeps its text and says why; a chat in finalize after the merge offers no revision and one before it does; a turn with a task of another plan is read and leads to that plan; the chat of a setup that waits on the second of two open decisions opens on the second (evidence order: `test-first`).
2. **The planning role at work in an epic's review**
   - What: `work-actions.adoc:357`: before the first item, the view shows the planning role at work on its proposals for the open items (`review.propose`; core, `state-catalogue/17-epic-decomposition-and-review.adoc:109-116`, the job `review-proposals`). The web app and the terminal show it, the mock serves a review whose proposals arrive one after the other, and an item whose proposal has arrived shows it without a new opening of the review.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock a review opens while proposals are missing and both clients say that the role is at work; each proposal appears on its item when it arrives, and what the operator is typing stays; with the last one the line goes; a role that is lost or finds nothing is said in words, and the items can be decided without a proposal (evidence order: `test-first`).
3. **An event stream that fell silent is replaced**
   - What: Follow-up 1 of the T3 Code comparison (#1028): `03-web-app.adoc`, _Live updates_; the bound is the event stream keep-alive of the timeouts specification of core. Built today: `client.ts` bounds the connect only, the read has no bound, and nothing listens to `visibilitychange` or `online`. The mock sends the keep-alive and gets a scenario that stops sending without closing; the console's half is in PLAN-UI3-33 and uses it.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - Most web views ignore `reset` (the views of a plan, an epic, Running work, a decision, the reports and the settings): after it they show what they had until the next event. A replaced stream meets `reset` more often, so they read again on it.
     - (major, landing of PLAN-UI3-27, read at `556f0a2a7`) In the settings it is more than an old picture: `handleEvent` (`SettingsView.svelte:305`) has no branch for `reset`, and `readAfterTheStreamCameBack` (`stores/runtime.ts:611`) reads neither the devices nor the listener. A device paired meanwhile is missing in the question of _Revoke all others_ and is signed out with the rest, and a listener that is on reads "off". Devices, listener and the settings record are read again, and a question that stands takes the new list.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: with a fixed clock a stream without a byte is replaced after the bound with its last event id, and one with comment lines only is not; a page that becomes visible, or a browser that is online again, after the bound reconnects at once, and before it does not; after a `reset` the settings show a device paired and a listener turned on meanwhile, and _Revoke all others_ names that device (evidence order: `test-first`).
4. **Everything that blocks is announced**
   - What: Follow-up 2 of the T3 Code comparison (#1028): `decisions.adoc#announce-blocking`, `overview.needs.notify`; `createDecisionAnnouncer` announces decisions only. The text of `decision.notify.allow.title` follows `interaction-affordances.adoc`. `disk_short` is announced too: the kind itself comes with PLAN-UI3-12, so the later of the two plans adds its test.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: one notification for each new item that blocks; none for a paused plan, a report, a due cleanup, an outdated bundle or an item found by reading again; the notification carries the subject and the reason, never the content (evidence order: `test-first`).
5. **A selection made while dictating is kept**
   - What: Follow-up 6 of the T3 Code comparison (#1028), task 3 of `doc/plans/voice-local-limit.adoc`: `03-web-app.adoc#web-voice-written-meanwhile`. Built today: both calls of `insertText` in `VoiceInput.svelte` insert over whatever is selected then.
   - Skills: pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: the selection the field had at the press is replaced; a selection made since, and one the text around it moved, are kept with the text behind them; text typed meanwhile stays; the same for a text that waited for a field that took none (evidence order: `test-first`).
6. **The recording limit of the local speech model**
   - What: Tasks 1 and 2 of `doc/plans/voice-local-limit.adoc`: the contract, the mock (a fast and a slow local model) and the web app's side. `onboarding-steps-4-7.adoc#speech` for the check line, `chat.adoc#microphone` for the recording, `01-roles-and-configuration.adoc#transcribe-speed` of core for the real-time factor. Built today: only the text of the check line, `onboard.roles.speech.limit`; `web.voice.recording_limit` is missing. PLAN-UI3-10 changes `SpeechLine.svelte` too: the later of the two merges `main` first. The terminal's side is in PLAN-UI3-34.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads the real-time factor and the longest recording in time, and an answer without them; against the slow model of the mock the check line names the limit, the time shows it from the start, and the recording ends at it with its text; the fast model's recording runs to two minutes and shows no limit (evidence order: `test-first`).

### Settle first

- **How a client learns that the role is still at work** (deliverable 2): `GET …/registers/{register}` names per item `proposal`, `disposition` and `version`, and no member for the work itself. Read `02-local-api-resources.adoc#register-review` again; if it still names none, an open item without a proposal is all a client knows, which does not tell "at work" from "failed": the plan proposes a member, builds it against the mock, and the landing lists it as an ask. `epic.register_changed` announces a change on the epic's stream, which the clients follow with PLAN-UI3-25; until then the mock sends it on both.
- The catalogue lacks `web.voice.recording_limit` (`chat.adoc`; from the document review, open at `2319826aa`): it comes with deliverable 6.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 90, **two pull requests**: deliverable 1 (about 45) is the first and 2 to 6 the second. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21290`, app `21291`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: no code knows the members of deliverable 1 — read at `f838cb295`
- HYPOTHESIS: the two pull requests come to about 90 files together — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockEventStream.java`
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.svelte`
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.test.ts`
- OBSERVED: `pm-web-app/src/lib/voice/insertText.ts`
- OBSERVED: `pm-web-app/src/lib/voice/insertText.test.ts`
- OBSERVED: `pm-web-e2e/tests/voice.spec.js`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/speech/LocalSpeechModel.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/speech/SpeechContractTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/SpeechRegistry.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SpeechRoleScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/SpeechLine.svelte`
- OBSERVED: `pm-web-app/src/lib/voice/dictation.ts`
- OBSERVED: `pm-web-app/src/lib/stores/projectSpeech.ts`
- OBSERVED: `pm-web-e2e/tests/speech-role.spec.js`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewItemResource.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/control/ReviewResourceTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/DraftedPlan.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewReadBackResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionAnsweredEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventName.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatTurnRequest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/TurnRef.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ChatTurn.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecisionView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecisionsScenarioTest.java`
- HYPOTHESIS: `pm-web-e2e/tests/stream-resume.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `doc/design/shared/decisions.adoc`
- HYPOTHESIS: `doc/design/web-app/chat.adoc`
- OBSERVED: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/FindingsReviewModal.test.ts`
- OBSERVED: `pm-web-app/src/lib/utils/reviewProposal.ts`
- OBSERVED: `pm-web-app/src/lib/utils/reviewProposal.test.ts`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/control/ReviewDisposition.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/control/DecompositionPlan.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/control/DecompositionResource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EpicDecompositionDialogue.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EpicDecompositionDialogueKeysTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-6
- It shares seven code files with PLAN-UI3-7 (`PlanView.svelte`, `client.ts` and `runtime.ts` with their tests, the mock engine), so running both at once is the operator's decision. PLAN-UI3-9 follows it.
- `disk_short` comes with PLAN-UI3-12: the later of the two adds the test of deliverable 4.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-29-contract-answers-streams-and-voice.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

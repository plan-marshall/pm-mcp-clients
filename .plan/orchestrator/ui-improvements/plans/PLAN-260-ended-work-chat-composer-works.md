# PLAN-260: The chat about ended work is the shared Chat, its composer works and its follow-up opens the start

epic: ui-improvements
workstream: WS-07

> Staged plan spec, runbook lane. Web code and web tests; one tree of one repository. It is the CLIENT HALF of deliverable 3 of the parked PLAN-193 ("Ended work and the follow-up plan"), split out on the operator's word of 2026-12-12 ("yes, stage D3's client half as its own plan"). Four deliverables.
> **Left out on purpose, and NOT built here:** the entry result of the accepted follow-up (the new entry's id, the event the entry announces itself with, the listing a client reads to find it: it needs the engine's and the daemon's contract, `engine-chat-contract-work-package.md` Part A item 3; PLAN-193 D3 keeps that half and stays parked); the chat of the project setup (D1), of the decomposition draft and the epic review (D2); deleting `ChatPanel` and the old client methods (D4, which waits for the places of the overview row menu and of the compact plan card). A change that needs `api/client.ts` beyond what is stated, or the mock beyond one additive state, is a finding in the inbox.
> **Read before the first edit:** `doc/design/web-app/chat.adoc` (ended work, the placement, the archive), `doc/design/shared/` texts of the follow-up (`start.chat.*`, `control.chat.follow_up.opened`), `plans/PLAN-193-web-chat-held-places.md` (its D3 and the Cleanup Re-Grounding of 2026-12-12). Every anchor below was read at `main` `8db5a475` on 2026-12-12; the plan re-reads each at its head, confirms or refutes it and records it in its progress record. A claim in a landing message is a lead, not a fact.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

The ended plan's and epic's chat is drawn today by the old `ChatPanel` as a one-card dialogue with no transcript and no composer: `WorkControlPanel.svelte` (the `ended` branch near `:1270-1290`) passes `turns={[]}` and `onSend={() => {}}`, the only live part is the follow-up proposal read by `apiClient.getEndedChat` (`:777`) and accepted by `startFollowUp` (`:868-891`, `apiClient.acceptFollowUp`), and `EpicView.svelte` (`:158-161`, `:229-235`) replaces its live chat by the same ended card when the epic ends. The shared `Chat` (`components/Chat.svelte`, store `chat/store.ts`) has an `archive` mode that refuses every act: `send`, `retry`, `editFailedTurn`, `stopReply`, `openNew`, `acceptProposal`, `rejectProposal` and `end` return at `if (archive …)` (`store.ts:1001,1261,1354,1407,1421,1438,1456,1470`), and no production code uses it (only the `ChatFixture` passes `archive: false`).

The design says otherwise: the chat about ended work is a chat. The operator reads the transcript, writes to the planning role, the role reads the archived record and never changes it, and the one proposal it can make is the follow-up plan; accepting it opens the start of a new plan in the same project with the description stored, and the chat goes on (`control.chat.follow_up.opened`, PLAN-136). This plan makes that true in the client with the contract that exists today: the routes `ChatRoutes.endedPlan` and `endedEpic`, the follow-up proposal and `acceptFollowUp`. It does not wait for the engine's entry result: the notice that the plan is being started stays what it is today.

## Deliverables

Specification: `pm-web-app/src/lib/chat/store.ts` and `store.test.ts`, `pm-web-app/src/lib/components/{Chat,WorkControlPanel}.svelte` and their tests, `pm-web-app/src/lib/views/{EpicView,PlanView}.svelte` and `EpicView.test.ts` only where the ended branch is mounted, `pm-web-e2e/tests/chat.spec.js`, `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java` only if deliverable 1's read finds the mock does not serve it.

1. **The store separates reading the record from acting in the chat**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: read how a chat about ended work is served first (the mock's `ChatRegistry` `endedWork` map and its turns, proposal and end for an ended subject; the routes `endedPlan` and `endedEpic`) and record in the progress record which acts an ended chat accepts. Then give the store an ended mode that keeps the archive untouched and lets the chat act: `send`, `retry`, `editFailedTurn`, `stopReply`, `acceptProposal`, `rejectProposal` and `end` work; `openNew` is decided from what the runtime accepts (an ended subject has one chat). Keep the read-only `archive` mode for what it was meant for if a caller needs it (none does today: say so and remove it only if nothing reads it); name the option for what it means. No act of the ended chat writes to the archived record: the client posts to the chat routes and nowhere else.
 - Order: `test-first` (the store test is red for each act that was refused and now works, against the ended routes of the mock or a fetch stub; keep every existing store test).
 - Done when:
   - the progress record states which acts the ended routes accept, read at `ChatRegistry` and the routes (evidence order: `none`).
   - a store test per act (send, stop, accept, reject, end) is red at `8db5a475` and green after, and the existing store tests hold at `8db5a475` (evidence order: `test-first`).
   - no request of an ended-chat act goes to a path other than the chat routes of the subject (a test asserts the paths) (evidence order: `test-first`).

2. **The ended panel draws the shared Chat**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: the `ended` branch of `WorkControlPanel.svelte` and the ended card of `EpicView.svelte` mount `Chat` for the ended plan or epic instead of the old `ChatPanel`: the transcript is shown, the composer works, the follow-up proposal is the proposal card with the labels `start.chat.start_follow_up` (accept) and the discard label it has today, and the chat's own states (`working`, failed turn, retry) are the shared ones. The two acts `chat` and `follow_up` of the ended bar (`chooseAct`, `:336-341`) open the same chat. `?chat=open` on an ended plan or epic (`endedChatOpen`) opens it. The old `getEndedChat` read and the local `endedProposal` state go once the store carries the proposal; `startFollowUp`'s notice and `onChanged()` stay. The live (not ended) `ChatPanel` branch of `WorkControlPanel` stays: it is deliverable 4 of PLAN-193.
 - Order: `test-first` for the composer and the transcript in the ended panel; `mutation-after` for the follow-up (the behaviour pre-exists: name the mutated line).
 - Done when:
   - a `WorkControlPanel` test with an ended plan shows the transcript, sends a message through the composer and sees the reply; red at `8db5a475`, green after (evidence order: `test-first`).
   - the same for an ended epic in `EpicView` (evidence order: `test-first`).
   - the existing ended-work tests of `WorkControlPanel.test.ts` (`getEndedChat`, `acceptFollowUp`) are changed to the store's reads and pass, each changed assertion named in the progress record (evidence order: `mutation-after`).

3. **The follow-up opens the start and the chat goes on**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: accepting the proposal calls `acceptFollowUp` with the proposal's turn id exactly as today, the card clears, `control.chat.follow_up.opened` is shown with the project, the project's list refreshes (`onChanged`), and the chat does NOT end: the transcript stays and the composer stays enabled. The new entry's id is not known (the contract has none): the notice names the project and the operator goes on from the project's starts, as today. A refused accept shows the refusal as the shared chat shows any refused proposal.
 - Order: `mutation-after` (name the line whose change turns the test red); the "chat goes on" clause is `test-first`.
 - Done when:
   - a test accepts the proposal, asserts `acceptFollowUp` was called with the turn id, the notice, the cleared card, `onChanged` called, the composer enabled and the transcript kept; the "composer enabled after accept" assertion is red at `8db5a475` and green after (evidence order: `test-first`).
   - a refused accept shows the refusal and keeps the proposal (evidence order: `mutation-after`).

4. **The place is checked in the browser and in the mock**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: integration-tester
 - What: add one case to `chat.spec.js` against the mock: open an ended plan and an ended epic of the fully-onboarded scenario, open the chat, write a message, read the reply, accept the follow-up proposal and see the notice with the chat still open. If deliverable 1's read finds the mock does not serve a turn or a proposal for an ended subject, add the smallest ADDITIVE state to `ChatRegistry` that does (the PLAN-250 and PLAN-252 precedent); no new scenario file (`StandardScenariosTest` pins six). Browser check of the ended panel and the ended epic card in `en` and `de`, light and dark, at `1440`, `1024` and `390` px, one screenshot each in the progress record.
 - Order: `none`
 - Done when:
   - the e2e case passes with `-Pe2e` against the mock started on this plan's ports (run id in the progress record) (evidence order: `none`).
   - the screenshots exist for each place and width (evidence order: `none`).
   - if the mock changed, its test passes and the change is named (evidence order: `none`).

## Standing Constraints

- **svelte-core-bestpractices:** load `svelte-core-bestpractices` before any `.svelte` or `.svelte.ts` edit and apply it (runes, `$effect` cleanup, event handling, styling); a Standing Constraint, not a `Skills:` line.
- **modern-web-guidance:** load `modern-web-guidance` before any CSS edit and run its search and retrieve for the technique used; apply what it returns.
- **Web Standards** of `CLAUDE.md`: no `{@html}`, no timer wait in a test (wait on the condition), flat ESLint, the npm scripts stay.
- **The archive never changes.** No act of this plan writes to an archived record; a test asserts the paths the client posts to (deliverable 1).
- **No contract is invented.** The follow-up's result stays the boolean the mock has (`StartRegistry.openFollowUp`); no `question_id`, no entry id, no new route builder. `pm-api` is not edited.
- **Files this plan must not touch:** `DecisionView*`, `StartView*`, `ProjectOnboardingView*`, `ChatPanel*` (it keeps its live users), `api/client.ts`, and the `decisions`, `start`, `workspace` e2e specs belong to PLAN-193's parked deliverables; `PlanView.svelte` is open in PLAN-259 (three raw elements): this plan edits it only if the ended mount needs it, and then only that mount. A change that needs one of them is a finding in the inbox.
- **No change outside this repository.** The sibling repositories are read-only and read at `origin/main`.
- **Ports of this plan:** mock web port `22600`, app port `22601` (`AGENTS.md` § Ports); pass them to every mock, app and e2e start; other plans run at the same time, so stop only what you started, and an assigned port that is in use is a blocker, never a reason to take another.
- **Test-change exception:** the unit tests named above change in this plan; `chat.spec.js` gains one case; no other e2e spec changes.
- **Order of evidence:** as stated per deliverable.
- **ZERO Sonar findings:** the pull request carries 0 open new-code issues and the hotspots to review are read; state both numbers in the landing message.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the acts the ended routes accept, the mutated line per test and every unmet Done-when; `deliverables_done` counts only fully met deliverables. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: the ended branch of `WorkControlPanel` draws `ChatPanel` with `turns={[]}` and a no-op `onSend` — read at `pm-web-app/src/lib/components/WorkControlPanel.svelte:1270-1290`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: read by the orchestrator on 2026-12-12
- OBSERVED: `startFollowUp` calls `apiClient.acceptFollowUp(subjectKind, subjectId, turnId)` and shows `control.chat.follow_up.opened` — read at `WorkControlPanel.svelte:868-891`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: read by the orchestrator on 2026-12-12
- OBSERVED: the chat store's archive mode returns before `send`, `retry`, `editFailedTurn`, `stopReply`, `openNew`, `acceptProposal`, `rejectProposal` and `end` — read at `pm-web-app/src/lib/chat/store.ts:1001,1261,1354,1407,1421,1438,1456,1470`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: read by the orchestrator on 2026-12-12 (the cleanup leaf's lines, re-read)
- OBSERVED: no production code passes `archive: true` to the store — read by `grep` over `pm-web-app/src/lib`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: orchestrator grep on 2026-12-12: only `store.ts:47` and `dev/ChatFixture.svelte:155` (`archive: false`) name it; `Chat.svelte` takes an `archive` prop that nothing sets
- OBSERVED: `ChatRoutes.endedPlan` and `ChatRoutes.endedEpic` address the chat of ended work like the running one — read at `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java:46-80`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: read by the orchestrator on 2026-12-12
- HYPOTHESIS: the mock's `ChatRegistry` serves a turn, a reply, a follow-up proposal and an end for an ended subject (it holds an `endedWork` map, `:275`) — confirm or refute at deliverable 1 by reading the registry and the routes (verify-at-outline)
- HYPOTHESIS: the ended routes of the real runtime accept a turn (the specification calls the chat "read-only over the archived record", `state-catalogue.adoc:138`, meaning the record, not the chat) — confirm by reading `state-catalogue.adoc:138` and the runtime model "Ended Work"; if the runtime refuses a turn, the plan stops at deliverable 1 and reports it (verify-at-outline)
- Verify-first clause: line numbers drift; PLAN-193, PLAN-259 and the other web plans edit nearby files; re-read every anchor at the head before scoping.
  - verdict: unverifiable | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/chat/store.ts`
- OBSERVED: `pm-web-app/src/lib/chat/store.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/Chat.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Chat.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-e2e/tests/chat.spec.js`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java` [append]

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): the parked PLAN-193 declares `chat/store.ts`, `WorkControlPanel.svelte`, `EpicView.svelte` and `ChatRegistry.java` (its D3 and D4); this plan takes the ended half of D3, so PLAN-193's D3 is amended to the entry result alone and PLAN-193 stays parked. The running PLAN-259 edits `PlanView.svelte` (three raw elements) and the vocabulary components, none of which this plan edits except possibly the ended mount of `PlanView`. A plan running beside this one merges `main` and keeps both.
- Sequencing inside the plan: deliverable 1 first (it settles what the runtime accepts), then 2 and 3, 4 last.
- Adjacent to: PLAN-193 D4 (`ChatPanel` deletion) loses one of its users when this plan lands.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-260-ended-work-chat-composer-works.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

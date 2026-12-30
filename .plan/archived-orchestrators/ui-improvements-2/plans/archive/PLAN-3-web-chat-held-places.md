# PLAN-3: One Chat Everywhere: Review, Decomposition, Ended Work, and the End of `ChatPanel`

epic: ui-improvements-2
workstream: WS-01

> Staged plan spec for `/land-spec`. Unparked and rewritten on 2026-12-29 on the operator's word ("yes, unpark PLAN-3 with that scope"), read at `main` `3e072b759`. It is the last plan of this epic.
> The spec as it stood while it was parked, with every note since 2026-11-25, is this file at commit `3e072b759`. Nothing in it binds any more; what still counts is written here.
> Old numbers: the review and the decomposition were Deliverable 2, the end of `ChatPanel` was Deliverable 4. Deliverable 3 (a follow-up plan names its entry) has shipped (#824, #924, #944). Deliverable 1, the chat in a project's setup, is **not** in this plan: it waits for the contract's owner and went to `ui-improvements-3`.

## Objective

Every place of the web app where the operator talks to a role shows the same `Chat`. Three places do not: the review of an epic draws the old `ChatPanel` and talks to the epic instead of the item; the decomposition has no chat about the draft; ended work draws the chat inside the panel of its acts. When they do, `ChatPanel` and the client methods that only it uses are removed.

## Deliverables

1. **The chat of a review**
   - What: _Chat_ in the review opens the shared `Chat` about the item that is shown, and about the whole register where no item is shown. `ChatTarget` gets the two subjects, `chatRoutesFor` their addresses `/api/v1/epics/{epic_id}/registers/{register}/chat` and `/registers/{register}/items/{item_id}/chat`; the events are those of the epic. Today `EpicView.svelte` reads and writes the chat of the epic (`getChat('epic:'+id)`, `:978-1019`), drops the item id `FindingsReviewModal` hands over (`:454`), and closes the chat without ending it. An accepted proposal changes the item's disposition or its text, and the review shows it at once (`control.chat.changed_in_chat`).
   - Placement, decided by the orchestrator from `work-actions.adoc#chat` ("a side column beside the object it was opened from (… the review)"): the review is a dialog, so the chat is a column **inside that dialog**, beside the item, built with `SideColumn` and its measures; where both do not fit, the chat takes the dialog's space and _Hide the chat_ returns to the item. A review has no address, so this chat does not write `chat=open`. `chat.adoc#placement` gets the sentence.
   - Also: the Javadoc of `ChatRoutes.java` still says these chats "are left out until the runtime specification … name their addresses", above the methods that build them; it is corrected.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-java:java-core
   - Persona: plan-marshall:persona-implementer
   - Done when: a test for an item and one for a register read the request's address, and both fail at `3e072b759`; another item shows another chat; `Escape` in the chat hides the chat and leaves the review open; after _Accept_ the item shows its new disposition without a reload; a browser test does this once against the mock at 1440 and at 390 px (evidence order: `test-first`).
2. **The chat of the decomposition**
   - What: _Chat_ on a draft opens the chat about the draft, `/api/v1/epics/{epic_id}/decomposition/chat`, in both places that show one. In `StartView.svelte` (`:1548-1564`) the button opens the chat of the start's entry today, although the epic exists by then (`createdId`). `EpicDecompositionView.svelte`, the page of _Decompose again_, has no chat and stands on no page template; it moves onto `WizardPage`, whose side column holds the chat, with `chat=open` in the address. An accepted change goes into the draft, and its checks run again.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: a test for each of the two pages reads the address of the draft and fails at `3e072b759`; while the sources are collected the chat stays the entry's; after _Accept_ the page shows the changed draft and its checks; hiding and opening keeps the text that was not sent (evidence order: `test-first`).
3. **The chat of ended work stands beside it**
   - What: The operator, 2026-12-15: the code follows the design, "never a panel above or inside" the object. `WorkControlPanel.svelte` draws the ended work's chat in itself (`:1392-1413`); it moves into the side column of `ObjectPage` on the page of the plan and of the epic, like the chat of running work, with `chat=open`. The archive stays as it is, and the one proposal is still the follow-up plan.
   - Left by #824, in the same lines: two tests cannot fail for what they claim (`WorkControlPanel.test.ts`, the ended chat's GET; `EpicView.test.ts`, `testid="chat"`), and no test says that the card is gone after _Accept_; the discard of a follow-up is worded `start.decomposition.discard` where `chat.adoc` says _Reject_; focus does not return after a chat that the address opened; `components-chat.adoc` leaves out `acceptLabel` and `rejectLabel` of `ProposalCard`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: for an ended plan and an ended epic the chat is in the side column and not in the panel, by a test that fails at `3e072b759`; an accepted follow-up still links the entry it opened (holds at `3e072b759`); each of the two tests is shown to fail when the line it guards is taken out; an epic that ends while its chat is open keeps no live stream (evidence order: `test-first`).
4. **`ChatPanel` goes**
   - What: The operator, 2026-12-14 and 2026-12-28. _Chat_ in the row menu of Running work (`OverviewView.svelte:1888`) and on the compact card of the plan's list column (`PlanView.svelte:2529`) opens the page of the plan or the epic with `chat=open`; so does every other host that hands `WorkControlPanel` no `onChat`, the epic in a list column included (`EpicView.svelte:1146`). There is no chat in a row or a card. Then `ChatPanel.svelte` and its test go, the chat state of `WorkControlPanel` with `chatNoticeIsInfo`, and the methods and types of `api/client.ts` without a caller: the entry, ended, subject and decision chat methods around `:3873-4006` and `:5193-5340`, `normaliseChat`, `normaliseFollowUp`, `ChatReadBack`. `chat/client.ts` is the one that stays. Texts no client reads any more go in both languages. This is WC-220 of the code audit.
   - Skills: pm-dev-frontend:javascript, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: `git grep -n ChatPanel -- pm-web-app pm-web-e2e` finds nothing; no exported chat method of `api/client.ts` is without a caller in the app; the row menu and the compact card each open the page with its chat, by a test that fails at `3e072b759`; the browser tests that waited for `chat-panel` (`control.spec.js`, `workspace.spec.js`) look at the side column; every removed text was searched in `pm-web-app` and `pm-operator` (evidence order: `test-first`).

### Settle first

- **The merge of PLAN-UI3-5 of `ui-improvements-3`.** It changes seven of these files. Do not start before its last part is on `main`; then read every line named here again.
- Which members the mock sends for a register and an item: `ChatRegistry.java`, the addresses at `:2438-2466`. Where an accepted proposal does not change the item or the draft there, the mock gets it.
- The page of _Decompose again_ on `WizardPage`: PLAN-UI3-11 reworks the cards on it afterwards. Move the page, leave the cards.
- What the design does not say is a question to the operator, not a choice of the run.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 45, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **Not in this plan:** the chat in a project's setup (`ProjectOnboardingView.svelte` keeps its dialog), and the other findings of the audit in `Chat`, its store and its transcript, which are PLAN-UI3-9's.
- **Only the mock can answer** these chats today. What a real runtime does not serve yet is listed in the landing as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `20030`, app `20031`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only.** Run `npm run test:theme` in `pm-web-e2e` before the pull request, because views change their layout.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: `EpicView.svelte` draws `ChatPanel` for the review and addresses the epic, not the item — read at `pm-web-app/src/lib/views/EpicView.svelte` `:978-1019`, `:1529-1550`
  - verdict: corroborated | checked_at: 3e072b75971fba4c97268ee58287f26bb4141289 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: EpicView.svelte:978-1019 addresses epic:epicId and draws ChatPanel at :1534
- OBSERVED: the builders and the mock's addresses of the three chats exist — read at `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java` § `decomposition`, `register`, `registerItem` and `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java` `:2438-2466`
  - verdict: corroborated | checked_at: 3e072b75971fba4c97268ee58287f26bb4141289 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: ChatRoutes decomposition, register, registerItem and ChatRegistry.java:2438-2466 read
- OBSERVED: `ChatPanel` has two users, `WorkControlPanel.svelte` and `EpicView.svelte` — `git grep ChatPanel` at `3e072b759`
  - verdict: corroborated | checked_at: 3e072b75971fba4c97268ee58287f26bb4141289 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: git grep ChatPanel names WorkControlPanel.svelte and EpicView.svelte only, beside tests
- OBSERVED: `EpicDecompositionView.svelte` has no chat and uses no page template — read at its imports
  - verdict: corroborated | checked_at: 3e072b75971fba4c97268ee58287f26bb4141289 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: imports read: no Chat, no page template
- HYPOTHESIS: the epic's id is known in `StartView.svelte` whenever a draft is shown (`createdId`, `:1176`) — confirm at `loadDecomposition` (verify-at-outline)
  - verdict: corroborated | checked_at: f1ad6ba00b69950a9c394d8181c81a914aa269e7 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: StartView.svelte:1272-1300 reads the draft by createdId and drops an answer for another epic
- HYPOTHESIS: an accepted proposal of a review or a draft changes the item or the draft in the mock — confirm at `ChatRegistry.java` (verify-at-outline)
  - verdict: contradicted | checked_at: f1ad6ba00b69950a9c394d8181c81a914aa269e7 | by: ui-improvements-2/analyze | rescoped: no | evidence: true for the draft, false for a review item until #1040 changed the mock (MockRuntimeEngine.java:1210-1224)
- HYPOTHESIS: the pull request stays at about 45 files — confirm by counting at the setup (verify-at-outline)
  - verdict: contradicted | checked_at: f1ad6ba00b69950a9c394d8181c81a914aa269e7 | by: ui-improvements-2/analyze | rescoped: no | evidence: 51 files, one pull request, below the limit of 90

## Expected Surface

The unit test beside each named part belongs to it.

- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/FindingsReviewModal.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/ChatPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ChatPanel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ProposalCard.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardPage.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- OBSERVED: `pm-web-app/src/lib/chat/types.ts`
- OBSERVED: `pm-web-app/src/lib/chat/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/routes.test.ts` (new)
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.ts`
- HYPOTHESIS: `pm-web-app/src/lib/chat/store.test.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.normalise.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/i18n/catalogue.test.ts`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/message/StartCatalogueTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatScenarioTest.java`
- OBSERVED: `pm-web-e2e/tests/control.spec.js`
- OBSERVED: `pm-web-e2e/tests/workspace.spec.js`
- OBSERVED: `pm-web-e2e/tests/showroom.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/chat.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/start.spec.js`
- HYPOTHESIS: `doc/design/web-app/chat.adoc`
- HYPOTHESIS: `doc/design/web-app/components-chat.adoc`

## Dependencies and Sequencing

- Depends on: none
- Waits for PLAN-UI3-5 of `ui-improvements-3` (another epic, so it is named here and not in the declaration): start only when its last part is on `main`.
- Before PLAN-UI3-9 and PLAN-UI3-11 of `ui-improvements-3`, which change the same views; PLAN-UI3-9 gives up WC-220 to this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-3-web-chat-held-places.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

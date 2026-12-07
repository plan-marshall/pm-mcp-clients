# PLAN-137: Web Chat in Its Places and the End of ChatPanel (D4 Web Chat, Part 3)

epic: ui-improvements
workstream: WS-07

> Staged plan spec, one shippable unit of work, ready for hand-off on the `runbook` lane. Drafted 2026-11-10 from the AGREED
> D4 and D5 documents. SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE, stays `parked`; NOT superseded. PLAN-192 and PLAN-193 took over nothing of D1-start or D3. Unpark after PLAN-192 has merged (192 is the first host of `Chat`: it builds the per-subject store host, the `chat=open` reader, the `{#key}` and `openNew` fixes, and the `TriagePage` / `SideColumn` focus return; this plan builds on that pattern, not beside it).
> - Moved to PLAN-193: D1 setup half -> 193 D1; D2 -> 193 D2; D4 -> 193 D3; D5 -> 193 D4. Moved to PLAN-192: the plan's and epic's chat acts (the header sentence "done by PLAN-135" is contradicted; nothing was). Strike all of it from the body. Superseded by the 2026-11-28 section: "Deleting `ChatPanel` stays this plan's with 192". Claim 0 (`decision.created`) is contradicted (no such event in `pm-web-app`).
> - LIVE (two deliverables plus residue): D1-start: the start's chat in `WizardPage`'s side column (docked at `StartView.svelte:932-935`, but the content is `ChatPanel` `:909` on a local `chatOpen`; `chat=open` is unread). D3 the decision chat: `TriagePage` side is docked (`DecisionView.svelte:1955-1963`) but holds `ChatPanel` (`:1920`); `isChatting` (`:836-837`) disables the answers the whole time a chat is open (texts exist: `web.chat.answers_wait`, `decisions.en:90-96,152-156`). Residue: the `chatGeneration`/`refreshChat` race (`StartView :123,:371`), `onChat={() => (chatOpen = true)}` (`:1170`: opens the entry chat docked, not a draft chat: decide it here: keep and say so, or hide the button until 193 D2), the UNSEEDED-subject proof (shared with 192).
> - D3 gains an addressing sub-item: the web calls `/api/v1/decisions/{id}/chat` (`client.ts:4758-4804`, "stays unaddressed") which the mock does not serve (`ChatRegistry.address :2313-2326`). Replace it with `ChatRoutes` decision addresses through `Chat`'s `{kind:'decision', scope}`: feasible now for plan scope (envelope `plan`) and workspace scope (envelope `project`); epic, entry and machine scope cannot be built until the contract names the id (`DecisionEnvelope.java:68-69`): the same question as PLAN-140 Q1.
> - Shared with running plans: PLAN-213 (`client.ts`, `DecisionView.test.ts`), PLAN-204 (`runtime.ts`); 217 and 218 first, or merge main.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Landing note 2026-12-04:** PLAN-207 (#710), PLAN-211 (#708), PLAN-218 (#709) landed: the `WorkControlPanel` anchors moved by about 200 lines, the `StartView` anchors (`:907-935`, `:1116-1170`) shifted, and PLAN-207 is no longer an overlap.

> **Landing note 2026-12-05:** PLAN-217 (#720 `a2547b10`) landed: line 15 "217 and 218 first, or merge main" is closed; the anchors into `DecisionView.test.ts` and `decisions.spec.js` (lines 84, 103, 169, 172) all moved (`DecisionView.test.ts` +727 lines, `decisions.spec.js` `:129-142`, `:205+`).

> **Handle-open note 2026-12-05** (handle-open, orchestrator, threshold 70 set by the operator: "handle-open. auto-decide at 70%+ confidence"; see `epic.md` Decisions 2026-12-05): UNPARKED, now `staged`: its gate (PLAN-192 merged, #700) is met; PLAN-213, 217, 218, 207 and 211 have landed too, so "217 and 218 first, or merge main" is closed. D3 is plan and workspace scope only (PLAN-140's Q1). Emit AFTER PLAN-236 lands: it shares 4 files with it (`StartView.svelte` and its test, `DecisionView.svelte` and its test), 2 with PLAN-85 (`routes.ts`, `runtime.ts`) and 1 with PLAN-204 (`runtime.ts`); re-ground every anchor at emit (`DecisionView.svelte` +18 and `isBlocking` at `:275-277` since PLAN-217; the e2e lines of `decisions.spec.js` moved: `:129-142`, `:205+`). PLAN-193 D1 waits for this plan.

> **Emit note 2026-12-06** (the operator: "analyze, land and emit"; re-grounded read-only at `main` `84ba771e` (after #729, #731, #735 and #737) by a level-3 leaf, the orchestrator reading its load-bearing points; binds over the body AND over every earlier note and section where they differ). The spec is a stack of amendments; this note is the one reading. READ THE LIVE SCOPE AS FOLLOWS:
>
> - **Live scope is two deliverables:** D1-start (the start's chat in `WizardPage`'s side column) and D3 (the decision chat in `TriagePage`'s side column), with the residue named in the Cleanup note of 2026-12-03. **Everything else in the body is NOT this plan's and the lane must not do it:** the project-setup half of D1 (PLAN-193 D1), D2 the decomposition and review chat (PLAN-193 D2), D4 ended work and the follow-up plan (PLAN-193 D3), D5 and the deletion of `ChatPanel` and the old chat client (PLAN-193 D4/D5). `ChatPanel.svelte` and `ChatPanel.test.ts` STAY: `EpicView.svelte:13`, `WorkControlPanel.svelte:10` (`:1243`, `:1261`) still import it. Delete only what this plan makes dead.
> - **Anchors now:** `StartView.svelte` sidePane `:962-984` (`ChatPanel` `:964`), `WizardPage` side wiring `:987-991`, `chatOpen` `:127`, `chatGeneration` `:134`, `refreshChat` `:405-425`, the decomposition `onChat` `:1231` (`SourceList onChat={openChat}` `:1280`). `DecisionView.svelte` state `:107-126`, `isChatting` `:1026-1028` (answers disabled at `:1433`, `:1571`, `:1983`, `:2053`, `:2105-2121`), `openChat` `:1245`, `closeChatPanel` `:1224`, `answerChatProposal` `:1300`, `chatSide` snippet `:2143-2164`, `TriagePage` `side`/`sideOpen`/`onHideSide` `:2183-2192`. `client.ts` decision-chat methods `:4762-4817` (callers only in `DecisionView`; the route `/api/v1/decisions/{id}/chat` is unserved), old entry and subject methods `openEntryChat :3337`, `getEntryChat :3349`, `endEntryChat :3372`, `answerChatProposal :3386`, `getEndedChat :3435`, `chatWithSubject :4610`, `answerSubjectChatProposal :4622`, `endChat :4634`. `DecisionEnvelope.java:69-70` (`project`, `plan`). The `isBlocking` anchor is gone (PLAN-236 replaced it with `blockingRank`): drop it. Tests: `StartView.scenarios.test.ts` describe "start-chat: the one chat panel" `:853-1040` (asserts chat-panel testids, rewrite), `DecisionView.test.ts` describe "the chat about a decision" `:1657-2035` plus the `getDecisionChat` spies `:375-378` and the `decisionChat` fixture `:314` (rewrite), `StartView.test.ts` chat tests `:472-588` (keep, adapt).
> - **Already on `main`, build on it:** `chat/registry.ts` (`chatStoreFor`, `releaseChatStoreByKey`, `subjectKeyFor`), `chat/routes.ts` decision scopes (plan, epic, entry, workspace, machine), `ChatStore` state, `ProposalCard` "Answer in these words" (`use_words`), the mock's decision addresses (`ChatRegistry.address :2311-2324`, `scopedAddress :2326-2352`), the `sideColumn` store (PLAN-236: `SideColumn` reports itself and `AppShell` makes its regions inert from that report), and `ObjectPage` hosting the plan and epic chat (PLAN-192). `chat=open` is route-generic: read `$runtimeStore.chatOpen` and call `setChatOpen` as `PlanView` does. Add no parser; edit neither `routes.ts` nor `runtime.ts` (they left the Expected Surface, and PLAN-204 is running on `runtime.ts`).
> - **D3 scope and wiring:** plan scope (envelope `plan`) and workspace scope (envelope `project`) only; epic, entry and machine decisions show `decision.chat.no_role` or the unavailable notice (PLAN-140's Q1). `web.chat.answers_wait`, `decision.chat.none_for_waiver`, `decision.chat.no_role` and `decision.chat.open` exist in the catalogue and are used nowhere in `pm-web-app`: D3 wires them. Decide the decomposition `onChat` (`StartView.svelte:1231`: opens the ENTRY chat docked, not a draft chat): keep it and say so in the PR, or hide it until PLAN-193 D2.
> - **PLAN-219 (#735) changed the start page:** `SourceTrust` is `trusted | third_party | untrusted` (`client.ts:1636`), `SourceList.svelte:130-134` shows "written by others" for `third_party`. Tests for "an untrusted source marked" must keep `third_party` apart from `untrusted`.
> - **Surface:** `client.test.ts` and `pm-web-e2e/tests/chat.spec.js` joined, `runtime.ts`, `routes.ts`, `start.spec.js` and `decisions.spec.js` left (the last two hold no chat case). Also read-only context: `SourceList.svelte` (touch only if the start's chat act changes). PLAN-204 (running) shares `client.ts` only, in other hunks (`EpicProcess`/`getEpicProcess` around `:559-743` and `:4338-4347` against this plan's chat methods): merge `main` before the PR. PLAN-239 (staged) shares no file.

## Objective

The AGREED design shows the same `Chat` in every place the operator talks to a role: a decision, the start, the decomposition,
the review of an epic's findings and watches, a project's setup question, and ended work. The web app has a different chat in
each of them, all drawn by `ChatPanel`, and the D5 defects live there (a decision's answers disabled the whole time its chat is
open, a review chat that ignores the item and never ends on the server). This plan puts `Chat` into those places, through the
side column `PLAN-142` builds on `WizardPage` and `TriagePage` (D6: no side column of the chat's own), and deletes `ChatPanel` and
the old chat client. The plan's and the epic's own chat acts were
done by PLAN-135.

## Deliverables

Specification: `doc/design/web-app/chat.adoc` § `#everywhere`, `#placement`, `#live`; `doc/design/web-app/navigation.adoc`
§ `#side-columns`, `#scope`; `doc/design/web-app/components.adoc` § `#templates`; `doc/design/shared/decisions.adoc` § `#chat`, `#setup`;
`doc/design/shared/starting-work.adoc` § `#chat`; `doc/design/shared/work-actions.adoc` § `#chat-places`, `#chat-ended`, `#review`;
`doc/design/shared/project-onboarding.adoc`.

1. **The chat in `WizardPage`'s side column; the start's and the project setup's chat**
 - What:
   - No side slot of this plan's own (D6 Q5). The wizard views pass `Chat` to `WizardPage`'s `side`, `sideOpen` (from `chat=open`)
     and `onHideSide` (_Hide the chat_ and `Escape`, a replace without `chat`), which `PLAN-142` builds with the API of
     `components.adoc#triage-page` (:374) and `#templates` (:361). Width (`480`, or `400` where `480` would drop the wizard's content
     below `480`), the take-the-space rule, _Hide the chat_ returning to the wizard's content, and the phone (the chat takes the screen
     and the bottom bar) are the template's, measured on its container; this plan asserts them in its views' tests.
   - The start's chat (`start.sources`, `start-epic.sources`): `refine` for a plan, `decompose` for an epic, not for a recipe, offered
     once a source is stored and each source from outside the machine is screened; proposals are a rewrite of or an addition to the
     description, stored through `start.store-description`, never another source; keys `control.chat.*`, never `start.*`.
   - The project onboarding's drawer (`ProjectOnboardingView.svelte:689` draws its own turns) and the decision chat of a question of the
     project's setup become `Chat` in the side column of the setup step; a question the setup's workflow raised itself has no role and says so
     (`decision.chat.no_role`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `StartView.scenarios.test.ts` and `ProjectOnboardingView.test.ts` assert the chat in the wizard's side column (`sideOpen` from
     `chat=open`, hidden by `onHideSide`), the offering rule, a recipe without chat, an untrusted source marked, and the stored
     description (evidence order: `test-first`).
2. **The decomposition chat and the epic review chat**
 - What:
   - The decomposition draft's chat and the review chat of one item or of the whole register as `Chat` with the scope the design names
     (the draft, the item, the register); an accepted change becomes the item's disposition or rewrite, or a change of the draft; a draft
     row or a register item changed in the chat is marked `changed in the chat` (`control.chat.changed_in_chat`) until the decomposition
     or the review is committed, the same on every device; the chat ends on the server when the review ends.
   - Addresses of these two chats follow the operator's answer to O10; until then this deliverable is blocked.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - Tests assert the item scope is sent (today it is ignored), the mark appears and goes on commit, and the chat ends on the server with
     the review (evidence order: `test-first`).
3. **The decision chat**
 - What:
   - `Chat` beside the decision, in the column engine's side column (`TriagePage`'s `side`, `PLAN-142`); a decision's own chat opens at
     the decision's own address (`/decisions/Q-007?chat=open`), never as the chat of a decision opened in place; the decision stays visible and answerable, its answers disabled only while the role writes a reply or a
     proposal waits for Accept or Reject, with the visible line that says why and the act that opens the chat (`web.chat.answers_wait`),
     enabled otherwise (today `DecisionView` disables them the whole time a chat is open). Answering closes the decision and ends its chat
     with it; a decision answered elsewhere ends the chat with `decision.chat.closed_elsewhere`; a waiver request offers no chat.
   - _Answer in these words_ ends the chat and sends the words to `decision.interpret`; the read-back shows in the decision's column, never
     in the chat. The role follows who asked (`implement`, `replan`, `decompose`). Another decision a notice names is a status card.
   - The web's answer sends no channel (the runtime derives it).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `DecisionView.test.ts` asserts: answers enabled while the chat is open and idle, disabled with the line while a reply is written and
     while a proposal waits, enabled again after; answering ends the chat; answered elsewhere ends it with the notice; the waiver has no chat
     (evidence order: `test-first`).
4. **Ended work and the follow-up plan**
 - What:
   - The ended plan's and the ended epic's chat (`replan`, `decompose`; from the row act and the ended view): the composer works (read
     only means that the archive never changes), the one proposal is the follow-up plan, _Start a plan with it_ opens the start of a new plan
     in the same project with the description stored and the chat goes on (`control.chat.follow_up.opened`, rendered by PLAN-136); the
     transcript is kept beside the archive entry.
   - The row act "Chat about it" of the ended work table stays PLAN-52's.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - A test asserts the composer is enabled, the archive is untouched by a turn, accepting the follow-up opens the start with the description
     and does not end the chat (evidence order: `test-first`).
5. **`ChatPanel` and the old chat client are gone**
 - What:
   - Delete `ChatPanel.svelte` and `ChatPanel.test.ts`; delete the old chat types and methods of `client.ts` (`ChatTurn`, `ChatProposal`,
     `ChatReadBack`, `getChat`, `chatWithSubject`, `answerSubjectChatProposal`, `endChat`, the decision and entry chat methods, `getEndedChat`
     as they are replaced) and the `start.chat.*` keys nothing uses; the e2e specs `control.spec.js`, `decisions.spec.js`, `workspace.spec.js`
     and `start.spec.js` follow.
   - Browser check in German and English, light and dark, at `1440`, `1024` and `390` px for every place.
 - Persona: plan-marshall:persona-integration-tester
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `git grep -n "ChatPanel" -- pm-web-app pm-web-e2e` is empty (evidence order: `none`).
   - Browser check (Playwright MCP) shows each place (the start, the project setup, the decomposition, the review, a decision, ended work) on
     `projects-and-start`, `running-work` and `fully-onboarded`; baseline and after snapshots and screenshots kept in the plan's working area, re-taken after any later visual fix (the pull request lists them after the push; not a gate before it) (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`), for the same reason not on the `Skills:` lines. Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`. Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`. A guide is a pattern for plain HTML: adapt it to Svelte, never paste it, and never let it add a dependency or overrule `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report (id and one line each). A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- Build and test through Maven only (`CLAUDE.md`): `./mvnw -pl pm-web-app verify`, `-Ppre-commit` (every rewrite reviewed and committed),
  `PM_MOCK_WEB_PORT=<mock port> PM_WEB_PORT=<app port> ./mvnw -pl pm-web-e2e verify -Pe2e`.
- No new dependency or plugin. Web standards of `CLAUDE.md`; no `style` attribute; every new text from the catalogue, en and de; the chat never
  borrows a `start.*` key; the text guard baseline does not grow.
- The views are edited for the chat only; their redesign belongs to the parked plans (PLAN-51, 53, 55, 58, 59, 52). Keep each edit to the
  chat's slot, its wiring and the lines named above, and say in the pull request which lines of each view changed.
- Ports: mock web port 21370 (`20000 + 10 × 137`), app port 21371 (`AGENTS.md` § Ports); never stop or reuse a process this worktree did not start.
- Write-set discipline: the main checkout is never edited; only the session's own worktree and branch.
- The merge rule: merge only when every thread has a reply and is resolved, every review body is answered and some head has had one CodeRabbit
  review; counts stated from `ci pr comments`; the run merges itself once the gates hold (no further operator word); commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`;
  no generator footer.
- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project
  `plan-marshall_pm-mcp-clients`), every open issue fixed in a commit of THIS pull request. State `sonar_open_new_issues=N` in the
  landing message. A dismissal needs the operator's word.
- If CodeRabbit refuses on quota, stop and ask the operator: a lane's standing review authorization never replaces the one
  CodeRabbit review (PLAN-36 merged unreviewed; epic.md Open Defects).

## Claim Labels

- OBSERVED: `DecisionView.svelte` keeps `chatOpen`, `chatBusyId`, `chatBusyToken`, `chatGeneration` and reacts to `decision.created`, `decision.opened`, and the chat close lines — read at `pm-web-app/src/lib/views/DecisionView.svelte:52-69,320-394,504,629`
  - verdict: contradicted | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: yes | evidence: DecisionView.svelte state :107-126, events opened :705, changed :724, answered :737, closed :793; decision.created absent in pm-web-app (84ba771e)
- OBSERVED: `ProjectOnboardingView.svelte` draws the setup question chat's turns itself (`chat-turn`, `chat_available`, `chatOffered`) — read at `pm-web-app/src/lib/views/ProjectOnboardingView.svelte:77,689`
  - verdict: corroborated | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: ProjectOnboardingView chatOffered :113, openChat :590, applyStep('chat') :603, drawer :956-1002; no template; the setup half is PLAN-193's (84ba771e)
- OBSERVED: `EpicView.svelte` renders `ChatPanel` for the review chat — read at `pm-web-app/src/lib/views/EpicView.svelte:973`
  - verdict: corroborated | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: EpicView ChatPanel import :13, rendered :1265-1279 for the review chat; PLAN-193 D2 (84ba771e)
- OBSERVED: `StartView.svelte` renders `ChatPanel` with `entry?.chat_available` — read at `pm-web-app/src/lib/views/StartView.svelte:912,1116,1125`
  - verdict: corroborated | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: StartView ChatPanel import :27, rendered :964-982 in sidePane :962-984; WizardPage side :987-991 (84ba771e)
- OBSERVED: `WizardPage.svelte` has the slots `steps`, default, `back`, `secondary`, `primary` and no side slot — read at `pm-web-app/src/lib/templates/WizardPage.svelte`
  - verdict: contradicted | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: yes | evidence: WizardPage.svelte imports SideColumn :3, side/sideOpen/onHideSide :18-22 (84ba771e)
- OBSERVED: D6 fixed the side column on `TriagePage` and `WizardPage` (`side`, `sideOpen`, `onHideSide`, built by `PLAN-142`), none on `ObjectPage` and none in the chat plans; `open=` forms wait for `PLAN-143`; a decision's own chat is at `/decisions/{id}?chat=open` — read at `doc/design/web-app/components.adoc:361,374,381`, `doc/design/web-app/navigation.adoc:275-284,383-418`, `doc/design/web-app/chat.adoc:40,342` (`4a84f727`, D6 merged `8568b56e`)
  - verdict: contradicted | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: yes | evidence: components.adoc:365-383 WizardPage and TriagePage and now ObjectPage take side/sideOpen/onHideSide (PLAN-192 #700); navigation.adoc:283-285 chat=open (84ba771e)
- HYPOTHESIS: each place's view sits on `WizardPage` (the start, the decomposition, the project's setup step) or on `TriagePage` (a decision, the epic's review, ended work) at the then-current HEAD, so its `Chat` has a `side` to go into — confirm/refute at each view's template use (verify-at-outline; a place whose view is on neither stops and loops back for that place: no interim slot)
  - verdict: contradicted | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: yes | evidence: live places StartView on WizardPage :987 and DecisionView on TriagePage :2183-2192; EpicView and PlanView on ObjectPage; ProjectOnboardingView no template; WorkControlPanel ChatPanel :1243,:1261 (84ba771e)
- OBSERVED: the docs define no route for the decomposition draft's chat or for a review chat — read at `../plan-marshall-documentation/doc/specification/runtime-model/01-processes-and-transport.adoc:166-168,280`
  - verdict: corroborated | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: ChatRoutes.java:27-28 decomposition and review chats unaddressed; builders :49-130 (84ba771e)
- HYPOTHESIS: the decision answers are disabled while a chat is open at `DecisionView.svelte` ~1011, 1058, 1161 (lines from `plan-125-001.md`, 2026-11-09) — confirm/refute at `pm-web-app/src/lib/views/DecisionView.svelte` § `isChatting` (verify-at-outline)
  - verdict: corroborated | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: DecisionView isChatting :1026-1028 disables answers :1433,:1571,:1983,:2053,:2105-2121; web.chat.answers_wait used nowhere in pm-web-app (84ba771e)
- HYPOTHESIS: the review chat ignores the item at `EpicView.svelte` ~472 and never ends on the server at ~506 (same source) — confirm/refute at `pm-web-app/src/lib/views/EpicView.svelte` § review chat (verify-at-outline)
  - verdict: corroborated | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: EpicView openReviewChat :760-770 reads getChat('epic:'+id); onChat dropped :1260; endReviewChat :798-801 local only; PLAN-193's (84ba771e)
- HYPOTHESIS: `EpicDecompositionView.svelte` and `DecompositionReviewView.svelte` have no chat today — confirm/refute at those files § chat (verify-at-outline)
  - verdict: contradicted | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: yes | evidence: StartView.svelte:1231 onChat={() => (chatOpen = true)} opens the ENTRY chat docked, not a draft chat; DecompositionReviewView onChat :28 (84ba771e)
- HYPOTHESIS: the web decision answer sends no `channel` — confirm/refute at `pm-web-app/src/lib/api/client.ts` § `answerDecision` (verify-at-outline)
  - verdict: corroborated | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: client.ts DecisionAnswerPayload :1226-1240 optional channel :1233; answerDecision calls pass request_id only (84ba771e)
- Verify-first clause: re-read every view line above at the then-current HEAD (PLAN-45 is running and edits `views/`; PLAN-51, 53, 55, 58 and 59 may have landed since); a view already restructured by a landed plan is edited at its new lines.
  - verdict: unverifiable | checked_at: 84ba771ee1bef4e6ebb01548fd774dac8de0a814 | by: ui-improvements/emit | rescoped: n/a | evidence: procedural re-grounding clause; the landings that moved the surface: PLAN-192 #700, 213, 217, 218, 207, 211, 236 #731, 85 #729, 219 #735 (84ba771e)

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/templates/WizardPage.svelte` — present at `1cc0e10e` (read only: its `side`, `sideOpen`, `onHideSide` are `PLAN-142`'s)
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` — present at `1cc0e10e`
- OBSERVED: `pm-web-app/src/lib/views/StartView.scenarios.test.ts` — present at `1cc0e10e`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte` — present at `1cc0e10e`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts` — present at `1cc0e10e`
- OBSERVED: `pm-web-app/src/lib/api/client.ts` — present at `1cc0e10e`
- OBSERVED: `pm-web-app/src/lib/views/startFixtures.ts` — present at `1cc0e10e`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts` — present at HEAD 84ba771e (Emit note 2026-12-06: tests the decision-chat and entry-chat methods, so it changes when they go)
- OBSERVED: `pm-web-e2e/tests/chat.spec.js` — present at HEAD 84ba771e (Emit note 2026-12-06: the only e2e file with chat cases; the new start-chat and decision-chat cases belong here; `start.spec.js` and `decisions.spec.js` hold no chat reference and left the surface)

## Dependencies and Sequencing

- Depends on: PLAN-136, PLAN-142, PLAN-143
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-136` (and through it C1, B3); `PLAN-142` (the side column on `WizardPage` and `TriagePage`; D6); the operator's answers to O3 (who adopts the chat in the views) and O10 (the two chat addresses). `PLAN-143` is soft: the `open=` forms of status cards and reference chips are written only once it has landed; until then the pushed address is the only form.
- Overlaps with:
  - `PLAN-51` (parked): `DecisionView.svelte`; this plan supersedes its deliverable 6 ("chat guards") and the chat line of its design-review amendment.
  - `PLAN-53` (parked): `StartView.svelte`; its chat line of the amendment is superseded.
  - `PLAN-55`, `PLAN-58`, `PLAN-59` (parked): `PlanView`, `EpicView` and `FindingsReviewModal`, `ProjectOnboardingView`; their chat lines are superseded, their redesign follows this plan.
  - `PLAN-52` (parked): `OverviewView.svelte` ("Chat about it" row act stays its own).
  - `PLAN-45` (running): `views/`.
- Adjacent to: `client.ts` is edited only for chat methods; the non-chat off-catalogue listeners (`StartView.svelte:186-190`) are listed for PLAN-53.

## Re-Grounding at Restart

Re-read every named view at the then-current HEAD; settle the HYPOTHESES; re-run `corpus surfaces`; check which of PLAN-45, 51, 53, 55, 58, 59, 52 landed and adjust the call sites.

## PLAN-133 Landing Residue (Amendment 2026-11-13)

- `PLAN-161` (chat bridge) first adapts the existing `client.ts` chat calls and the views to B1 (bodies with `client_turn_id`/`turn_id`,
  `ChatResource` reads through one normaliser). This plan replaces that adaptation and deletes it; the OBSERVED `client.ts` line refs are
  stale since `a139ec62` (ended-work calls already migrated there) — re-ground at outline.
- D4: `getEndedChat`/`acceptFollowUp` signatures carry `subjectKind`, `turnId` since `a139ec62`.
- D2 (review chat) and the decomposition chat need the O10 route builders in `ChatRoutes`, absent at `a139ec62`; see the epic's Open Items.

## PLAN-161 Landing Residue (Amendment 2026-11-14)

- D4 ("accepting the follow-up opens the start") and D3 (the decision chat address) rest on contract surfaces that do not exist at `dc811fb3`:
  the accept answers a `ChatResource` with no entry id and `StartRegistry.openFollowUp` broadcasts no `start.*` event; the decision envelope
  lacks the subject id for epic, entry and machine scopes. Both are in the epic's **contract Open Item** (with O10): this plan waits for it
  for D3, D4 and D2.
- Today the web shows `control.chat.follow_up.opened` ("go on with its sources") with no way there; the decision chat keeps "no chat"
  (operator decisions in #429).
- D5 deletes the old client including the dead decision-chat methods (`client.ts:3807-3860`, old shape, unserved route).
- The review chat now speaks the EPIC chat address (`EpicView.svelte:474`): review and epic share one transcript until O10.
- `StartChatResource`/`FollowUpProposalResource` deletion is `PLAN-140`'s, not this plan's.

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Claim 6 contradicted: No chat place sits on WizardPage or TriagePage: only ReportsView uses TriagePage; StartView, DecisionView, EpicView, onboarding and decomposition views use neither
- Claim 10 contradicted: DecompositionReviewView has an onChat prop (:26) and a decomposition-chat button (:254), wired by StartView:851; EpicDecompositionView has none
- No chat place sits on WizardPage/TriagePage yet. `DecompositionReviewView` already has an `onChat` prop and button (`:26`, `:254`, wired at `StartView:851`).

## Re-Grounding 2026-11-22 (cleanup, at `7b60cec0`)

Verdicts persisted per claim by `ui-improvements/cleanup` (`corpus set-verdict`, origin/main `7b60cec0`; sibling repos read at their local refs only). Contradicted claims are stamped `rescoped: yes` with the corrections below; read before the outline:

- Claims 0, 4, 6 and 10 contradicted (`rescoped: yes`). Claim 0: the state exists (`DecisionView` `chatDecisionId :92`, `chatOpen :94`, `chatBusy :102`) but `decision.created` exists nowhere (events `:553,569,581,620`). Claim 4: `WizardPage.svelte:15-22` has `side`/`sideOpen`/`onHideSide`. Claim 6: only `StartView` (WizardPage `:901`) and `DecisionView` (TriagePage `:1869`) sit on a template; `ProjectOnboardingView`, `EpicView` (bare `ChatPanel`), the ended-work chat in `WorkControlPanel` and `EpicDecompositionView` do not: loop back for that place. Claim 10: `StartView:1139` wires `onChat` to the entry chat, not a draft-scoped chat.
- D2 (and D3, D4) rest on the contract Open Item: `ChatRoutes` has no review or decomposition route builder and the mock has no such route. Parked; the spec has no "Unparked" section. PLAN-59 (`ProjectOnboardingView`) and PLAN-156 (`FindingsReviewModal`) are running and overlap.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- Claims 0, 4, 6, 10 contradicted: `DecisionView` holds chat state but `decision.created` exists nowhere (events `opened`/`changed`/`answered`/`closed`); `WizardPage` has a side column; only `StartView` (WizardPage) and `DecisionView` (TriagePage) sit on a template; `DecompositionReviewView` has an `onChat` button wired to a local flag that opens no chat.
- **Split.** Feasible after PLAN-135/136: the start place (WizardPage already docked, `StartView.svelte:925-928`: swap the content to `Chat`, `chat=open`) and the decision place (TriagePage side, `DecisionView.svelte:1869-1877`: narrow `isChatting` to the reply/proposal rule, address `/decisions/{id}?chat=open`). **Held:** the setup place (no template), the decomposition and review chats (no runtime address: `ChatRoutes.java:27-28`, runtime-model `01-processes-and-transport.adoc:179,289-300`), the ended-work follow-up (the contract Open Item) and the final `ChatPanel` deletion (EpicView's review chat still uses the old client, `EpicView.svelte:655-696`).
- The spec header cites `shared/project-onboarding.adoc`, which holds no chat text: the governing lines are `chat.adoc:31,34,40` and `decisions.adoc:135-142`.


## Split 2026-11-25

On the operator's word of 2026-11-25 ("split as proposed"), after the cleanup of 2026-11-25. **This section binds over the body and the earlier amendments where they differ.**

- **This plan keeps the start's place (D1 without the project setup) and the decision's place (D3).** Moved to PLAN-193 `web-chat-held-places` (parked): D1's project-setup half, D2 (decomposition and review chats: no runtime address), D4 (ended work: the chat contract Open Item), D5 (`ChatPanel` and the old client go: after all places and PLAN-192).
- D1 here: the start's chat in `WizardPage`'s side column (already docked, `StartView.svelte:925-928`): swap the content to `Chat` (PLAN-135), `sideOpen` from `chat=open`. D3: `Chat` in `TriagePage`'s side column beside the decision (`DecisionView.svelte:1869-1877`), `isChatting` narrowed to the reply/proposal rule, the address `/decisions/{id}?chat=open`. The browser check covers the start and a decision only. `ChatPanel` stays for the other places until PLAN-193.
- Uses PLAN-194's fixtures where they exist; otherwise `/mock/broadcast`.
- Removed from the Expected Surface (now the split plan's): pm-web-app/src/lib/views/ProjectOnboardingView.svelte, pm-web-app/src/lib/views/ProjectOnboardingView.test.ts, pm-web-app/src/lib/views/EpicDecompositionView.svelte, pm-web-app/src/lib/views/EpicDecompositionView.test.ts, pm-web-app/src/lib/views/DecompositionReviewView.svelte, pm-web-app/src/lib/views/DecompositionReviewView.test.ts, pm-web-app/src/lib/components/ChatPanel.svelte, pm-web-app/src/lib/components/ChatPanel.test.ts, pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java, pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java, pm-web-e2e/tests/control.spec.js, pm-web-e2e/tests/workspace.spec.js, pm-api/src/main/resources/messages/start.en.properties, pm-api/src/main/resources/messages/start.de.properties, pm-web-app/src/lib/components/FindingsReviewModal.svelte.

## Amendment 2026-11-26 (from PLAN-135's re-grounding, operator's word)

On the operator's word of 2026-11-26 ("move them to PLAN-137"), at `da3cafdf`. **This section binds over the body where they differ.**

- **Taken from PLAN-135 D1:**
  - The StartView chat refresh race: `chatGeneration`/`chatReadSeq` (`StartView.svelte:123-125`) and `refreshChat` (`:368-400`) have no test.
  - The decomposition `onChat`, which sets `chatOpen` without opening a chat (`StartView.svelte:1164`).
  - Both are settled when this plan puts `Chat` on the start place and the decomposition, each with a failing test first.
  - PLAN-135 keeps the `chat.ended` entry re-read.
- **Also taken:** the "UNSEEDED subject" e2e/browser proof of the PLAN-161 residue, shared with PLAN-192. It needs PLAN-194's fixtures.
- **Stale after the split:**
  - `:16-17` "the plan's and the epic's own chat acts were done by PLAN-135": they are PLAN-192's.
  - PLAN-135 builds `lib/chat/` beside the old bridge. Deleting `ChatPanel` and the bridge stays this plan's, together with PLAN-192.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:** it waits on PLAN-136 (running), with which it shares 5 code files once the surface below is corrected. It depends on PLAN-136. It also uses `Chat.svelte` and `chat/store.ts`, which PLAN-200 (running) changes. It stays parked.
- **Already on `main`:** #598 landed `Chat.svelte` and `lib/chat/`.
  - No view mounts `Chat` yet; only `dev/ChatFixture.svelte` does.
  - The PLAN-134 residue (a seeded decision chat, and the epic and entry knows lines) is met by #589 (`ChatFixtureScenarioTest.java:47-49`).
- **`chat=open` is parsed and stored already:** `routes.ts:159-160,609-612,724`; `runtime.ts:657,1906`; `setChatOpen` (`:2208`).
  - No view reads it: StartView (`:933-934`) and DecisionView (`:1947-1949`) keep a local `chatOpen`.
  - Wire the views to the store; add no new parser.
- **Claims contradicted:**
  - 0: the lines moved (`chatDecisionId :107`, `chatOpen :109`, `chatBusy :117`; events at `:585,604,617,656`), and `decision.created` is absent from pm-web-app.
  - 4: `WizardPage.svelte:3` has a `SideColumn` (`:18-20 side/sideOpen`).
  - 6: the templates are StartView on `WizardPage :932`, DecisionView on `TriagePage :1941`, EpicView on `ObjectPage :724`, PlanView on `ObjectPage :1344`; onboarding has none.
  - 10: `DecompositionReviewView:28,312` has `onChat`, and `StartView:1170` sets `chatOpen` only.
- Lines moved: DecisionView `chatSide` (`:1900-1921`); StartView `chatGeneration` (`:123`), `refreshChat` (`:371`), `onChat` (`:1170`).
- PLAN-136's branch adds `decision.chat.closed_elsewhere_no_device`; D3 rebases onto it.
- Every key D3 needs exists (`common:493`, `decisions:92-94`), so there is no "Texts to add" row.
- **Surface corrected:** the 2026-11-25 split moved these to PLAN-192/193:
  - `OverviewView.svelte`, `PlanView.svelte`, `EpicView.svelte`, `EpicView.test.ts`, `WorkControlPanel.svelte`, `WorkControlPanel.test.ts`, `client.test.ts`;
  - all are removed from this surface.
- **D5 belongs to PLAN-193.** The deletion of `ChatPanel` and the old client was moved there by the split of 2026-11-25 (`:233`). The later bullet "Deleting `ChatPanel` and the bridge stays this plan's, together with PLAN-192" is superseded.

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-137-web-chat-places.md
```

## Write-Boundary

The session touches only its own repository source and tests and creates NO file under `.plan/orchestrator/` other than its
own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

## Operator Decisions 2026-11-10 (Amendment)

Recorded in the epic's decision log (AskUserQuestion, 2026-11-10). They settle the open points above and supersede any text here that differs.

- **Chat adoption (O3):** this plan replaces every `ChatPanel` call site and the onboarding drawer, then deletes `ChatPanel`; the parked view plans only place `Chat` in their layouts.
- **Review and decomposition chats (O10):** own addresses, as PLAN-132 records.
- **Side column (O2):** per the D6 design session. *Settled 2026-11-11:* D6 merged (#403, `8568b56e`): no interim slot; the chat
  goes into `PLAN-142`'s `side` on `WizardPage` and `TriagePage` (`ObjectPage` has none); this plan builds no side slot on
  `WizardPage` (deliverable 1 is rewritten accordingly; `WizardPage.test.ts` left the surface); `480`/`400` are measured on the
  container; on a phone the chat takes the screen and the bottom bar.

## Staging Note 2026-11-10

The packages this spec names by placeholder were staged on 2026-11-10: the views package parts this plan waits for are PLAN-155 (decomposition and start sub-steps) and PLAN-156 (modals and pickers).

## PLAN-134 Landing Residue (Amendment 2026-11-14)

PLAN-134 landed without fixtures (#428). D3's decision chat and the start chat need these, which PLAN-140
D-R134 adds:
- a seeded decision chat;
- epic and entry knows and narrative in `running-work.json` and `fully-onboarded.json`.

Sequence D3 after that, or drive the events through `/mock/broadcast`.

# PLAN-3: The Chat's Held Places: Project Setup, Decomposition and Review, Ended Work, and the End of `ChatPanel`

epic: ui-improvements-2
workstream: WS-01

> **Renumbered 2026-12-13: this plan was `PLAN-193` and is `PLAN-3`** (the operator, one-time hand rename: "rename / renumber it starting from 3"; the
> ids of this epic restart at 1). The slug `web-chat-held-places` is unchanged. Everything below that says `PLAN-193` is the plan's own history
> and means this plan; the files that were `queue/PLAN-193.json`, `plans/PLAN-193-web-chat-held-places.md` and `landings/PLAN-193.md` are now
> `queue/PLAN-3.json`, `plans/PLAN-3-web-chat-held-places.md` and `landings/PLAN-3.md`. Text filed outside this tree before the rename (core's inbox item
> `ui-improvements-orchestrator-001`, `doc/input_from_clients.adoc` in `plan-marshall-mcp` and `plan-marshall-documentation`, the two briefs of this
> epic) still says PLAN-193 and is not rewritten.

> **Transferred 2026-12-12 from the epic `ui-improvements` (closed that day; its row there is `transferred`).** Everything below this note was
> written there and is carried verbatim: the dated notes, the claim verdicts (stamped `by ui-improvements/cleanup`, still valid for
> this text) and the re-grounding sections. Three facts bind over the body:
>
> - **D3's client half is PLAN-260** (`ended-work-chat-composer-works`, epic `ui-improvements`, emitted and running 2026-12-12). What is left of D3
>   here is only the entry result of the accepted follow-up (`StartRegistry.openFollowUp` is boolean; core's PLAN-CL-76 deliverable 5
>   owns the `follow_up` outcome), and the places that use it. Re-ground D3 against PLAN-260's merge before unparking it.
> - **The three engine questions are filed in core**: `pm-mcp-core-closure/inbox/ui-improvements-orchestrator-001.md` (landed in core
>   2026-12-12, #874): the setup run's chat subject (D1), the wire address of the decomposition and review chats (D2), the entry result of
>   the accepted follow-up (D3). The daemon's owner (`plan-marshall-mcp`, runtime model in `plan-marshall-documentation`) is NOT yet
>   written to. The answers, not this plan, unblock D1, D2 and D3.
> - **The briefs the body names moved with it**: `briefs/engine-chat-contract-work-package.md` and `briefs/engine-contract-questions.md`
>   in this epic's tree. Landing records of the epic `ui-improvements` (`landings/PLAN-192.md`, `landings/PLAN-213.md`) stay in its closed tree
>   at `.plan/orchestrator/ui-improvements/landings/` (or `archived-orchestrators/` once archived); `landings/PLAN-193.md` was copied.
>
> The plan stays `parked`, per deliverable, unparked only on the operator's word. **D4 is the operator's design decision first** (the overview
> row-menu chat and the compact plan chat).

> Staged plan spec, PARKED. Split out of PLAN-137 on the operator's word of 2026-11-25 ("split as proposed"): PLAN-137 keeps the start's
> and the decision's place; this plan holds the rest — PLAN-137 deliverable 1's project-setup half and deliverables 2, 4 and 5 — which the
> cleanup of 2026-11-25 found blocked. **Unparked per deliverable when its block is gone; re-ground then.** This spec is
> SELF-SUFFICIENT. **It adds no dependency.**

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP, stays `parked` per deliverable; no deliverable is done or contradicted. Unpark order: D1 first (after PLAN-192 and PLAN-137; the only one without a contract block), D3 and D2 when their contract items land, D4 strictly last.
> - D1 text is stale: PLAN-223 (#673) put the setup chat into a `Dialog` (`ProjectOnboardingView.svelte:956-1004`, hand-drawn turns `:964-976`, `applyStep('chat')` `:603`); the design wants `Chat` in a `WizardPage` side column (`chat.adoc:34,40`, `navigation.adoc:279`), the Dialog is an interim. The block is now "the setup step is on no template", not "no side column". Open: does the onboarding run carry the setup question's id (`ChatRoutes.workspaceDecision(projectId, questionId)`)? If D1 lands PLAN-223 L3-1 (the dialog scrolls as a whole) is moot.
> - D2: no address (`ChatRoutes.java:27-28`, runtime-model `:179`). D3: contract open (`StartRegistry.openFollowUp` is boolean `:689`) AND `Chat`'s archive mode refuses send, accept, reject and end (`store.ts:970,1305,1358,1372,1389,1407,1421`): add "`Chat` archive mode must send and accept" (or take it from PLAN-192's note). D4: also remove `getDecisionChat` and siblings (`client.ts:4758-4804`) once 137 replaces them; keep `start.chat.subject/waits/proposed/stored`.
> - Shared with running plans: PLAN-192 (`WorkControlPanel`, `EpicView`), PLAN-204 (`EpicView`, `EpicDecompositionView`), 213 (`client.ts`), 216 (`workspace.spec.js`); D4 touches the lines 192 changes. Open for the operator: is the setup Dialog interim or final? May D1 be unparked as its own small plan after 192?

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): the setup Dialog is INTERIM: D1 is unparked after PLAN-192 and PLAN-137 have landed (the operator unparks it, a row transition is not made now).

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Landing note 2026-12-04:** PLAN-207 (#710), PLAN-211 (#708), PLAN-218 (#709) landed: the `WorkControlPanel` anchors moved by about 200 lines, the `StartView` anchors shifted; PLAN-207 and PLAN-218 are no longer overlaps.

> **Landing note 2026-12-05:** PLAN-217 (#720) landed: the `decisions.spec.js` line numbers (line 110) moved.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claims 0 to 2 corroborated). Stays `parked` (KEEP): D2 and D3 are contract-blocked, D1 is ordering-blocked on PLAN-137's merge, D4 is last. Facts that bind over the body:
>
> - PLAN-192 landed (#700); 135, 136, 194 landed. Anchors moved: `ProjectOnboardingView.svelte` chat is a `Dialog` at `:957` (PLAN-223 #673, INTERIM per the operator on 12-03), `chatOffered` `:113`, `openChat` `:590`, `applyStep` `:505/:603`; `EpicView.svelte` `getChat` `:763`, `endReviewChat` `:798-801`, `ChatPanel` `:13/:1265`; `StartRegistry.openFollowUp` `:695`; old client `ChatReadBack :817`, `ChatTurn :1726`, `getEndedChat :3435`, `getChat :4597`, `chatWithSubject :4610`, `endChat :4634`. The ended-plan card (PLAN-236 #731, `WorkControlPanel.svelte:817-833`) is still the old `ChatPanel`.
> - After PLAN-137 lands this plan owns all four deliverables: D1 setup chat; D2 decomposition and review chats (needs `ChatRoutes` builders, a mock route and a runtime address; PLAN-137 must keep or hide the `onChat` button at `DecompositionReviewView` `:28,:312` and `StartView` `:1231/:1280`); D3 ended work (needs the `openFollowUp` and archive-mode contracts; `store.ts` refuses today); D4 shrinks to `ChatPanel.svelte` and its test, the `WorkControlPanel` (`:1243,:1261`) and `EpicView` (`:1265`) call sites and the old client methods those use. Re-read D4 after PLAN-137 merges.
> - Surface omissions: `StartView`, `DecisionView` (and tests), `client.test.ts`, `chat/store.ts` (refusals `:1001,:1261,:1354,:1407,:1421,:1438,:1456,:1470`), `chat/routes.ts`, `StartRegistry.java`, `ChatRegistry.java`, `chat.spec.js`, `EpicView.test.ts`. PLAN-204 (PR #692) holds `EpicView` and `EpicDecompositionView`, which D2 and D4 touch; PLAN-239 D3 shares the ended-work card.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). PARKED, unchanged: D1 and D4 are ordering-gated, D2 and D3 contract-gated (no chat address for the decomposition or review, `openFollowUp` still boolean, `StartRegistry.java:695`). The D2 text is STALE: `DecompositionReviewView`'s `onChat` is no longer 'a local flag that opens nothing': `StartView.svelte:1267` calls `setChatOpen(true)` and docks the entry's chat (PLAN-137). After #744 `ChatPanel` is imported only by `WorkControlPanel.svelte` (`:10`, rendered `:1243`, `:1261`) and `EpicView.svelte` (`:13`, `:1286`); the old decision and entry chat client methods are defined (`client.ts:3337-3372`, `:4770-4811`, `getChat :4597`) without a view caller, so D4's deletion list grows. PLAN-137's dependency is met.

> **Emit scope 2026-12-07 (the operator, handle-open item 20: "1"; binds over every PARKED statement above): D1 ONLY is live.** PLAN-192 (#700) and PLAN-137 (#744) have landed, so D1's ordering gate is gone: the project-setup chat leaves its interim `Dialog` (`ProjectOnboardingView.svelte:956-977`, `sendChat` `:597-607` through `applyStep('chat', { text })`, no question id) for the shared `Chat` in a `WizardPage` side column. D2 (no chat address: `ChatRoutes.java:27-29`), D3 (`StartRegistry.java:695` `boolean openFollowUp`; `chat/store.ts:1261` `if (archive) return null;`) and D4 (`ChatPanel` is still rendered at `EpicView.svelte:1286` and by `WorkControlPanel`; deletion waits on D1 to D3) stay HELD and are NOT part of the emitted scope; the emit text names D1 alone, and the held deliverables are re-grounded and un-held one by one. Open for the D1 outline, not settled by reading: does the onboarding run carry the setup question's id (`ChatRoutes.workspaceDecision(projectId, questionId)`)? If it does not, the outline stops and reports before the code. PLAN-137's dependency is met; PLAN-73 and PLAN-241 touch none of D1's files (read 2026-12-07).

> **Operator decision 2026-12-14 (D4's design question; binds over the D4 text and the cleanup note of 2026-12-12):** once `ChatPanel` is deleted, the
> overview row menu's chat act (`OverviewView.svelte`, the act runner that passes no `onChat`) and the compact plan card's chat (`PlanView.svelte`, the
> list-column card) both open the plan's page with `chat=open`, so the shared `Chat` stands in `ObjectPage`'s side column; there is no inline chat in a
> row or a card. Every other host that passes `onChat === null` to `WorkControlPanel` does the same for its object. The plan stays `parked`: D1 to D3
> still wait on their contracts, and D4 runs last.

> **Re-grounding 2026-12-14 (the operator's grilling, at `main` `4c126e10`; read-only; NOT an emit; binds over the body and the earlier notes where they differ).**
> PARKED, all of it (the operator: keep D4's row-menu and compact-card part here, no carve-out; the epic's "Done" needs `ChatPanel` gone, which waits on D2).
>
> - **PLAN-260 shipped** (#824, merge `9bdd56e9`, landing record in the archived `ui-improvements` tree): ended work draws the shared `Chat` with a working composer.
>   Archive mode no longer refuses send or accept; the only guard left is `openNew` (`chat/store.ts:1269` `if (archive) return null;`, comment `:310` "the record is
>   read-only, the chat is not"). **D3 is now the entry result of the accepted follow-up alone** (`StartRegistry.openFollowUp` boolean), still a contract item.
> - **`ChatPanel` has two users left**: `WorkControlPanel.svelte` (`:10`, rendered `:1252` in the `{:else}` of `{#if chatShown && (ended || onChat === null)}` at `:1235`) and
>   `EpicView.svelte` (`:14`, `:1341`, the review chat, D2). The overview row-menu act runner (`OverviewView.svelte:1407-1424`) and the compact list-column card
>   (`PlanView.svelte:2008-2015`) pass no `onChat`. The `chat=open` reader D4's decision relies on exists (`routes.ts:653-657` → `runtime.ts:713` → `PlanView.svelte:146,352`,
>   `ObjectPage` side column `:2250`); `ObjectPage.svelte:48` never shows the side column on a compact or in-column page, so D4 navigates to the full plan page.
> - Ports: mock web `20030`, app `20031` (`AGENTS.md`; the operator, 2026-12-14).

> Update 2026-12-25: core's PLAN-CL-76 has landed (core #1224, `752fcac1e`), the last plan of the chat engine. The engine has the outcome `follow_up` of `start.open` (`StartGate.openFollowUp`); by core's `doc/plans/owed-outside.adoc` nothing in the daemon calls it yet, so Deliverable 3 has a contract to build against and only the mock to run against. Read again before the plan is unparked.
>
> Update 2026-12-23 (the `analyze` of PLAN-32, read at `13ac091b` by a sub-agent; re-read before the plan is unparked). The substance of Deliverables 1, 2 and 4 holds. Moved: the setup's `Dialog` of `ProjectOnboardingView.svelte` `:962-1009` is `:1092-1139`, its `applyStep('chat')` `:597` is `:699`; `EpicView.svelte` `getChat` `:842` is `:861`, `endReviewChat` `:877-880` starts at `:896`, `<ChatPanel` `:1341` is `:1384`; `StartView.svelte` `:1272`, `:1287` are `:468`, `:1455`; `WorkControlPanel.svelte` `:1235`, `:1252` are `:1386`, `:1403`; `chat/store.ts:1269` is `:1272`. `client.ts` and `OverviewView.svelte` moved as well. The entry result of the follow-up has shipped in both halves (#924, #944): `openFollowUp` returns an entry id, and with an id the notice is `control.chat.follow_up.opened_entry`, a link to the entry.

## Objective

Every chat place of the web app uses `Chat`, and `ChatPanel` with the old chat client goes. Blocks at staging: the project setup step has no
template with a side column (`ProjectOnboardingView` draws its own drawer); the runtime specification names no address for the
decomposition and review chats (runtime-model `01-processes-and-transport.adoc:179,289-300`; `ChatRoutes.java:27-28`; epic Open Item O10);
the ended-work follow-up waits on the epic's chat contract Open Item; `ChatPanel` cannot go while EpicView's review chat uses the old client.

## Deliverables

1. **The project setup's chat** (blocked: no side column on the setup step)
 - What: the project onboarding's drawer (`ProjectOnboardingView.svelte`, chat drawer ~`:946`, sends via `applyStep('chat')`) and the decision
   chat of a question of the project's setup become `Chat` in the side column of the setup step; a question the setup's workflow raised itself
   has no role and says so (`decision.chat.no_role`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: `ProjectOnboardingView.test.ts` asserts the chat in the side column, `chat=open`, and the no-role line (evidence order: `test-first`).
2. **The decomposition chat and the epic review chat** (blocked: no runtime address)
 - What: the decomposition draft's chat and the review chat of one item or of the whole register as `Chat` with the scope the design names; an
   accepted change becomes the item's disposition or rewrite, or a change of the draft; a draft row or register item changed in the chat is
   marked `control.chat.changed_in_chat` until the decomposition or review is committed, the same on every device; the chat ends on the server
   when the review ends. `DecompositionReviewView`'s `onChat` button (today wired to a local flag that opens nothing) opens it. Route builders
   in `ChatRoutes` and the mock routes follow the runtime's addresses.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: tests assert the item scope is sent, the mark appears and goes on commit, and the chat ends on the server with the review (evidence order: `test-first`).
3. **Ended work and the follow-up plan** (blocked: the chat contract Open Item)
 - **MOVED 2026-12-21 (the operator, "1" at `handle-open` item 4): the entry result alone is no longer carried here.** Core's specification now states the contract (`pm-mcp-core/doc/specification/state-catalogue.adoc:139,224`: the applied proposal names the start it opened by its `entry_id`, in the chat read and in the event `chat.proposal`). Its `pm-api` and mock half is PLAN-28 Deliverable 4; its web half is PLAN-32 Deliverable 8; the terminal's share is PLAN-24's (Open Defects G6, C-1). This plan stays parked with its other deliverables; the text below is kept for the record and is not built from here.
 - **Split 2026-12-12 (the operator: "stage D3's client half as its own plan"): the CLIENT HALF is `PLAN-260-ended-work-chat-composer-works.md`** (the shared `Chat` for ended work, the composer that works, the archive that never changes, the follow-up accept with the notice as today). What stays HERE and stays parked is only the entry result of the accepted follow-up (the new entry's id, the event it announces itself with, the listing a client reads to find it), which needs the engine's and the daemon's contract (`briefs/engine-chat-contract-work-package.md` Part A item 3). When PLAN-260 has shipped, this deliverable reads as that entry result alone.
 - What: the ended plan's and epic's chat (`replan`, `decompose`): the composer works (the archive never changes); the one proposal is the
   follow-up plan; accepting opens the start of a new plan in the same project with the description stored and the chat goes on
   (`control.chat.follow_up.opened`, PLAN-136); the transcript is kept beside the archive entry. The row act "Chat about it" stays PLAN-52's.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: a test asserts the composer enabled, the archive untouched by a turn, accepting opens the start with the description and does not end the chat (evidence order: `test-first`).
4. **`ChatPanel` and the old chat client are gone** (after 1–3 and PLAN-192)
 - What: delete `ChatPanel.svelte` and `ChatPanel.test.ts`; delete the old chat types and methods of `client.ts` (`ChatTurn`, `ChatProposal`,
   `ChatReadBack`, `getChat`, `chatWithSubject`, `answerSubjectChatProposal`, `endChat`, the decision and entry chat methods, `getEndedChat`
   as they are replaced) and the `start.chat.*` keys nothing uses (the shared design keeps `start.chat.subject/waits/proposed/stored`,
   `shared/starting-work-texts.adoc:197-212`); the e2e specs follow. Browser check of every place in German and English, light and dark, at
   `1440`, `1024` and `390` px.
 - Persona: plan-marshall:persona-integration-tester
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: `git grep -n "ChatPanel" -- pm-web-app pm-web-e2e` is empty (evidence order: `none`); the browser check shows each place (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`), for the same reason not on the `Skills:` lines. Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`. Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`. A guide is a pattern for plain HTML: adapt it to Svelte, never paste it, and never let it add a dependency or overrule `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report (id and one line each). A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20030 PM_WEB_PORT=20031 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the
  full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20030`, app `20031` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`, never from memory. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. If CodeRabbit refuses on quota, wait out the window and trigger once more; ask the operator only if it still refuses.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Never touch, rebase or merge another plan's branch (the parked PLAN-42's included). Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `ProjectOnboardingView` uses no page template and draws its own chat `Dialog` (`:962-1009`), sending through `applyStep('chat', { text })` (`:597`) — re-read at `c65a6abd` (the drawer `:937-1000` and the send `:578-586` at `3dea04b2`)
  - verdict: corroborated | checked_at: f96d5aa0716ea1d8909bf8a9932f952fb80cbaaa | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: ProjectOnboardingView.svelte still draws its own chat Dialog at :1102, applyStep chat at :699
- OBSERVED: `ChatRoutes.java:27-28` leaves the review and decomposition chats out "until the runtime specification names their addresses"; runtime-model `01-processes-and-transport.adoc:179,289-300` lists plan, epic, entry, decision and ended routes only — read at `3dea04b2` / documentation `origin/main`
  - verdict: contradicted | checked_at: f96d5aa0716ea1d8909bf8a9932f952fb80cbaaa | by: ui-improvements-2/cleanup | rescoped: no | evidence: ChatRoutes.java:65-84 has decomposition, register and registerItem since #1030 and the mock serves them; only the web half of Deliverable 2 is left; the rewrite waits for the unparking
- OBSERVED: `EpicView.svelte:842` reads the review chat through `getChat('epic:'+id)` without the item, and `:877-880` (`endReviewChat`) ends it locally only — re-read at `c65a6abd` (`:655-658` and `:693-696` at `3dea04b2`)
  - verdict: corroborated | checked_at: f96d5aa0716ea1d8909bf8a9932f952fb80cbaaa | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: EpicView.svelte: getChat without the item at :981, endReviewChat ends it locally only at :1016-1019
- Verify-first clause: before each deliverable, re-read its block; a deliverable whose block still stands is not started and is reported.
  - verdict: unverifiable | checked_at: f96d5aa0716ea1d8909bf8a9932f952fb80cbaaa | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause, nothing to check at a head

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/components/ChatPanel.svelte` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/components/ChatPanel.test.ts` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/api/client.ts` — present at HEAD 3dea04b2
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java` — present at HEAD 3dea04b2
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/chat/ChatRoutesTest.java` — present at HEAD 3dea04b2
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` — present at HEAD 3dea04b2
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties` — present at HEAD 3dea04b2
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-e2e/tests/control.spec.js` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-e2e/tests/decisions.spec.js` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-e2e/tests/workspace.spec.js` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-e2e/tests/start.spec.js` — present at HEAD 3dea04b2
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/chat/store.ts` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/chat/routes.ts` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-e2e/tests/chat.spec.js` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/templates/WizardPage.svelte` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: D1 side column, only users today are `StartView`, `ObjectPage`, `TriagePage`)
- OBSERVED: `pm-web-app/src/lib/chat/types.ts` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: `ChatTarget` :135-139)
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: the row-menu act runner passes no `onChat`, `:1408`, so D4 needs a new place for its chat)
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: compact list-column card passes no `onChat` `:2022`, ended plan `:2303`)
- OBSERVED: `pm-web-app/src/lib/api/client.normalise.test.ts` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: uses `getChat`)
- OBSERVED: `pm-web-app/src/lib/i18n/catalogue.test.ts` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: D4 key deletion `:309-314,:344`)
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/StartCatalogueTest.java` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: D4 key deletion `:77-90`)
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: `project.chat.*` `:224-231`)
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: `project.chat.*`)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatScenarioTest.java` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: covers the registry's addresses and `openFollowUp`)
- OBSERVED: `pm-web-e2e/tests/projects.spec.js` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: covers the setup Dialog D1 replaces, `:77,:105-152`)
- OBSERVED: `pm-web-e2e/tests/showroom.spec.js` — present at `8db5a475` (cleanup 2026-12-12, declared surface understated: a comment at `:91` names `ChatPanel`, D4's `git grep` clause)
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.svelte` (named by the Deliverables; added by the cleanup of 2026-12-21)
- OBSERVED: `pm-web-app/src/lib/components/SourceList.svelte` (named by the Deliverables; added by the cleanup of 2026-12-21)

## Dependencies and Sequencing

- Depends on: PLAN-135, PLAN-136, PLAN-137, PLAN-194, PLAN-192
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): PLAN-135, PLAN-136, PLAN-137 (the start and decision places), PLAN-194 (fixtures); deliverable 4 also on PLAN-192.
- Blocks named per deliverable above.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Parked; every deliverable is still blocked:**
  - D1: there is no template on the setup step;
  - D2: there is no runtime address;
  - D3: the contract Open Item; `StartRegistry.openFollowUp` returns a boolean only (`StartRegistry.java:689`);
  - D4: it comes after D1-D3 and after PLAN-137/192.
- **D4 targets now:**
  - `ChatPanel` is imported by `WorkControlPanel:9`, `StartView:27`, `DecisionView:20` and `EpicView:12`;
  - the old client methods are at `client.ts:3400,3427,4514,4527,4539,4551`, and the types at `:802,1710,1717`.
- The keys needed exist (`decision.chat.no_role` `decisions:94`, `control.chat.changed_in_chat` `control:311`), so there is no "Texts to add" row.
- **Shared with PLAN-140:** both delete `start.chat.*` keys in `start.{en,de}.properties`. This plan deletes the keys the web no longer uses; both keep `start.chat.subject/waits/proposed/stored`. Whichever lands second rebases.
- Re-read the block of each deliverable before starting it.

## Re-Grounding 2026-12-08 (analyze of the stopped lane run; landings/PLAN-193.md; at `main` `5545f4bb`; NOT an emit)

The emit scope of 2026-12-07 is SPENT: the lane ran D1, hit its gate and stopped on the operator's word, with no code and no PR. The row is `parked` again. Facts that bind over the body:

- **The gate is refuted.** The setup run's state carries no question or decision id (`client.ts:216-242`; `MockRuntimeEngine.java:11527-11545`), and `ChatRoutes` has no chat subject for a project setup run (`workspaceDecision(projectId, questionId)` needs a question id, `ChatRoutes.java:116-124`). D1's heading names only the side-column block; the missing question id is a second one.
- **Two ways forward, the operator decides which:** (a) read the setup question from the decisions list (`getDecisions`, `client.ts:3958-3969`) and open its chat at the workspace decision route (`chat/routes.ts:62-68`, as `DecisionView.svelte:1458-1471` does) , a client-only change that departs from "the chat of a question of the project's setup" as the run delivers it; (b) a contract change in the daemon / `pm-mcp-core` (a question id on the run's state, or a chat subject for the setup run). Unverified lead from the lane, not re-read: that the question's id lives only in the decision record (`06-setup-epic-other.adoc:15`, another repository).
- **Decided 2026-12-09, on the operator's word: (b).** D1 waits for a contract change (a question id on the setup run's state, or a chat subject for the setup run) in the daemon / `pm-mcp-core`, another repository with its own owner. The client-only reading of the decisions list (a) is rejected. PLAN-193 stays `parked` and is NOT emitted until that contract exists on the runtime this repository builds against; no plan for the contract change is staged here (the operator words every staging). When it exists, D1 is re-grounded against the real field names before the next emit. Whether D2 and D3 meet the same gap (`ChatRoutes.java:27-29` names no address for them) is not read yet; re-read it with D1.
- D2, D3 and D4 are unchanged and still held. The declared `## Expected Surface` is unchanged: this note adds no file surface.

## Cleanup Re-Grounding 2026-12-09 (`ui-improvements/cleanup` at `db8b2383`; NOT an emit)

Claims 0 to 2 corroborated again, claim 3 procedural (`unverifiable`). The Claim Labels anchors for `EpicView.svelte` moved and must be re-read at emit: `getChat` :838, `chatWithSubject` :850, `endReviewChat` :873-876 (resets local state only), `ChatPanel` :1342 (the spec says :763, :798-801, :1286); the runtime-model anchor is `01-processes-and-transport.adoc#chat-routes` :292-296 (the spec says :179, :289-300). D1 still waits on the contract change decided 2026-12-09 (no question id or chat subject on the setup run, `client.ts:216-242`). The parked state stands.

## Cleanup Re-Grounding 2026-12-12 (`ui-improvements/cleanup` at `main` `8db5a475`; read-only leaf, sibling repositories read at `origin/main` after a fetch: `pm-mcp-core` `a88b9446`, `plan-marshall-mcp` `5ec6808`, `plan-marshall-documentation` `c7f4686`; NOT an emit)

Claims 0 to 2 corroborated at `8db5a475`, claim 3 procedural. **PARKED, no deliverable is emittable: all four blocks stand.** Binds over the body and the earlier notes where they differ.

- **D1 (setup chat): the contract does not exist.** No question id and no chat subject or route for a project-setup run in the engine, the daemon (no chat code at all) or the specification; the runtime model has no setup-run chat route. The core state catalogue (`state-catalogue.adoc:91`) treats a setup question only as a workspace decision (`/projects/{id}/workspace/decisions/{question_id}`, runtime-model `:209`) and the design agrees (`doc/design/shared/decisions.adoc:142`, `web-app/chat.adoc:31`): the setup chat is the DECISION chat of a setup question, not a free chat about the step. `client.ts:216-242` `ProjectOnboardingState` carries `chat_available`, `chat_disabled_reason` and `chat?` (the free Dialog chat) and no question id; the mock's `projectSetupState` (`MockRuntimeEngine.java` ~`:11523-11544`) emits none either. The operator's decision of 2026-12-09 (b) stands; nothing delivers it and no plan for it is staged. Current anchors: `ProjectOnboardingView.svelte` `chatOffered :113`, `openChat :590`, `sendChat :597-607`, `applyStep :505`, `Dialog :956-1003`; `WizardPage.svelte` is `pm-web-app/src/lib/templates/WizardPage.svelte` (users: `StartView`, `ObjectPage`, `TriagePage`).
- **D2 (decomposition and review chats): no address.** `ChatRoutes.java:27-28` unchanged; the core state catalogue names `decomposition.chat` and `review.chat` as chat callers (`:86-91`, `:112-116`) but the wire routes (runtime-model `:292`) still name plan, epic, entry, decision and ended only. `DecompositionReviewView` `onChat :28` opens the docked ENTRY chat through `StartView.svelte:1272,:1287` (`setChatOpen(true)`), not a draft or review chat; `EpicDecompositionView` has no chat symbol. `EpicView.svelte`: `openReviewChat :838-848`, `answerSubjectChatProposal :869`, `endReviewChat :873-876` (local only), `ChatPanel` `:1341`.
- **D3 (ended work): both blocks stand.** `StartRegistry.openFollowUp` returns `boolean` (`:702`, called at `MockRuntimeEngine.applyChatProposal :1086`) and the specification defines no richer result (`state-catalogue.adoc:138`, `09-bootstrap-and-lessons.adoc:32,46`); `chat/store.ts` archive mode refuses every act (`:1001,:1261,:1354,:1407,:1421,:1438,:1456,:1470`). The archive refusal is client-side and the plan's own; only the entry result needs a contract.
- **D4 (`ChatPanel` and the old client): the scope is larger than the spec says.** `ChatPanel` is imported by `WorkControlPanel.svelte` (`:10`, rendered `:1270` and `:1288`, the fallback for `onChat === null`) and `EpicView.svelte` (`:14`, `:1341`). `WorkControlPanel` falls back to it wherever its host passes `onChat === null`, which is more than D1 to D3 cover: `OverviewView.svelte:1408` (the row-menu act runner), `PlanView.svelte:2022` (compact, list column), `EpicView.svelte:986` and every ended plan or epic. **Deleting `ChatPanel` needs a new place for the overview row menu's chat and for the plan's compact chat; neither is in the spec or in D1 to D3.** Old client methods with a production caller: `getChat`, `chatWithSubject`, `answerSubjectChatProposal`, `endChat` (not `chat/client.ts:106`), `getEndedChat`, `acceptFollowUp` (all in `WorkControlPanel` and `EpicView`); with none but `client.test.ts`: the entry chat methods (`:3337-3386`), the decision chat methods (`:4770-4811`) and the private path helpers around `:4640-4760`. Keys: `start.chat.waits` (`SourceList.svelte:261`), `start.chat.start_follow_up` (`WorkControlPanel.svelte:1284`), `start.sources.chat` and `start.decomposition.accept` are in use; `start.chat.field`, `start.chat.proposed` and `project.chat.waiting` only by `ChatPanel`; a deletion needs `catalogue.test.ts` and `StartCatalogueTest.java` (declared above now). The Done-when `git grep -n "ChatPanel" -- pm-web-app pm-web-e2e` also needs the comments at `WorkControlPanel.svelte:57` and `showroom.spec.js:91`.
- **Surface:** the declared `## Expected Surface` was understated and is corrected above (twelve files, each named with its reason).
- **To unpark any deliverable the operator words one of:** (D1) the setup run's contract in `pm-mcp-core` / the daemon, or a different reading of D1; (D2) the runtime addresses for the draft and review chats; (D3) the open-follow-up result, or take D3's client half alone (archive mode that sends and accepts) with the entry result deferred; (D4) a decision for the overview row menu's chat and the compact plan chat, then D1 to D3.
- Unchecked: whether the daemon's owner has a contract change in flight outside `origin/main`; whether a `.test.ts` outside the grepped ones mocks the old methods.

## Hand-Off Command

Lane: `runbook`.

**DO NOT RUN while parked; unparked only on the operator's word (2026-12-15).** This plan is outside the emit and the run order of the web plans (PLAN-4, 5, 16; then 7, 8, 9, 10, 6, 11; PLAN-13, 14, 15, 2; PLAN-28 waits). The other plans keep treating it as a possible later overlap.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-3-web-chat-held-places.md
```

## Write-Boundary

The session implementing this spec touches only its own repository source, tests and design documents. It creates and edits NO file under
`.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message. The orchestrator owns every other ledger write. The session reports
its outcome through its PR and its inbox message (`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary).

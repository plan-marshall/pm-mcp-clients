# PLAN-202: Web Chat Sends Once Across a Reload and a Chat Change (PLAN-136 L3-2, PLAN-200 C1, C2, C4)

epic: ui-improvements
workstream: WS-07

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's word ("stage the fix plan"), from `landings/PLAN-200.md` C3 (= `landings/PLAN-136.md` L3-2, MAJOR), C1, C2 (minor) and C4 (minor, pre-existing). Grounded by the orchestrator at `origin/main` `39fb65e6`; `pm-web-app` and `chat.adoc` are unchanged since `9c31ff43`, the tree the PLAN-200 analysis read.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `39fb65e6`.

## Objective

PLAN-200 (#619) made Send of an unchanged text reuse the failed turn's `client_turn_id`. Its landing analysis found that "a lost answer never delivers the message twice" (`doc/design/web-app/chat.adoc:175`) still holds only within one page and one chat. Try again on a lost **reply** is also wrong in both of its paths:
- **L3-2 / C3:** Try again on a lost reply.
  - With the operator turn's id held, it re-posts an **accepted** turn. The runtime de-duplicates it, so no new reply comes and Try again does nothing.
  - Without the id (a turn read from a snapshot), it sends the text under a new id without saying so.
- **C1:** a snapshot of a different chat that arrives by the stream (a reconnect, or New chat on another device) drops every Not-sent and sending turn and clears the draft, even mid-POST.
- **C2:** the Not-sent turn lives only in memory, while the draft is persisted. After a reload, Send of the restored draft draws a new id, so a message whose answer was lost can arrive twice.
- **C4:** `send`, `retryTurn` and `retryByClientTurnId` have no in-flight guard. Try again while another send is in flight runs two POSTs at once, and the first to finish re-enables the composer.

This plan fixes these four and nothing else. The error banner of PLAN-136 L3-1 stays with PLAN-192.

## Deliverables

1. **Try again on a lost reply asks again, and the id is reused only for a Not-sent turn (L3-2 / C3, C4)**
 - What:
   - **The choice (default staged by the orchestrator, the operator may override before the run starts).** A lost reply means the operator's message was delivered and the role's reply was lost (`chat.adoc:102`, `control.chat.lost`). Re-posting the delivered message's `client_turn_id` can never bring a reply, because the runtime de-duplicates it (`chat.adoc:250`). So Try again on a lost reply **asks again**: it sends the operator's text as a new turn under a new id, which appears at once as a new operator turn. That makes it a visible, deliberate second message, never a hidden one. "Never sends twice" (`chat.adoc:175, 250`) keeps its meaning for a lost **answer to the POST**, that is a Not-sent turn.
   - `retryLostReply` (`pm-web-app/src/lib/components/Chat.svelte:376-390`) always sends the text of the operator turn before the lost reply as a new turn. It never calls `retryTurn` with an accepted turn's id.
   - `retryByClientTurnId` (`pm-web-app/src/lib/chat/store.ts:830-846`) acts only on a turn whose `delivery` is `not_sent`. Any other turn is left as it is: no POST, no state change.
   - **In-flight guard (C4):** while `sending` is true, `send`, `retryTurn` and `retryByClientTurnId` start no second POST (the same rule `handleSend` applies at `Chat.svelte:428`). `onretry` (`Chat.svelte:612`) and `retryLostReply` go through that guard.
   - `chat.adoc:102` gains one sentence saying what Try again on a lost reply does, in the same pull request.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `Chat.test.ts`: Try again on a lost reply whose operator turn holds a `client_turn_id` posts the text under a new id and adds one operator turn. It fails on a revert (evidence order: `test-first`).
   - `store.test.ts`: `retryTurn` with the id of an accepted turn posts nothing and leaves the turn unchanged. It fails on a revert (evidence order: `test-first`).
   - `store.test.ts`: Try again on a Not-sent turn while another send is in flight posts nothing until that send ends, and `sending` stays true until the last POST has ended. It fails on a revert (evidence order: `test-first`).
   - `chat.adoc:102` states what Try again on a lost reply does (evidence order: `none`).
2. **A Not-sent turn survives a reload and a chat change (C1, C2)**
 - What:
   - **C2, reload:**
     - The stored draft (`store.ts:78-112`, `{ chatId, text }` under `draftKey`, `:243`) also records the `client_turn_id` of the Not-sent turn that holds its text, when a failed send restores it (`:808-826`).
     - On reading it back, the store restores that turn as a Not-sent operator turn, with Try again and Edit the message. Send of the unchanged text then reuses the stored id (the PLAN-200 rule, `store.ts:1150-1153`).
     - A stored draft without an id behaves as today.
     - The storage key and its owner stay the same. No new storage area is introduced.
   - **C1, chat change by the stream:**
     - When `applySnapshot` takes a snapshot of a chat other than the current one (`store.ts:355-365`, `mergeServerAndPending(..., sameChat ? state.turns : [], ...)`, reached by `refreshFromReset`, `:388-401`), it keeps every operator turn that is `not_sent` or `sending`, with its text and id, as `ensureChatOpen` already does for its own chat change (`:650-656`).
     - `resolveSnapshotDraft` (`:304-315`) does not clear a draft that a send in flight or a Not-sent turn still owns.
     - A POST in flight across that change ends as the same Not-sent turn on failure, never as a lost text.
   - List every path that changes the chat id (`ensureChatOpen`, `refreshFromReset`, the first snapshot, `chat.ended`, and any other) in the pull request description, and state that each one keeps the turn.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `store.test.ts`: a failed send, then a new store on the same `localStorage` (a reload), shows one Not-sent turn with the text. Send of the unchanged draft posts the first `client_turn_id`. It fails on a revert (evidence order: `test-first`).
   - `store.test.ts`: a Not-sent turn, then a `reset` whose snapshot is a different chat, keeps the Not-sent turn with its text and the draft. It fails on a revert (evidence order: `test-first`).
   - `store.test.ts`: a send whose POST fails after a `reset` to a different chat ends as one Not-sent turn with its text, and the draft is restored. It fails on a revert (evidence order: `test-first`).
   - Browser check (Playwright MCP), against the mock with a send failure on demand: the turn is Not sent; after a reload the same turn shows Not sent with Try again, and Try again delivers it once. Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
  - Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
  - Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
  - A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
  - Name the guides applied in the landing report, with the id and one line each.
  - A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
  - `./mvnw -pl pm-web-app verify`;
  - `PM_MOCK_WEB_PORT=22020 PM_WEB_PORT=22021 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
  - the full `./mvnw verify`;
  - `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
  - Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22020`, app port `22021` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
  1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22020`; not a bare `exec:java`, which deletes the base and the device secret on shutdown, `AGENTS.md` § Ports and startup), then the app (`PM_MOCK_WEB_PORT=22020 ./pm-web-app/start.sh -p 22021`).
  2. Pair afresh each session (`POST http://127.0.0.1:22020/mock/pairing`, then `<app>/pair#code=<CODE>`).
  3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
  4. Stop the app and the mock afterwards.

  Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. A stored draft of the old shape is read as before, which is the same shape, not a second format.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:** `store.ts`, `store.test.ts`, `Chat.svelte`, `Chat.test.ts`, `chat.adoc`. `ChatTranscript.svelte` and `ChatTurn.svelte` stay untouched.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
  - State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
  - No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
  - every review thread replied to and resolved;
  - one CodeRabbit review on some head;
  - build and Sonar green.
  - Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
  - If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: `retryLostReply` calls `retryTurn` with an accepted turn's id, and otherwise `send(previous.text)` — read at `pm-web-app/src/lib/components/Chat.svelte:376-390`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Chat.svelte:376-391 retryLostReply: retryTurn(previous.client_turn_id) when set (382-384), else send(previous.text) (386-388)
- OBSERVED: `retryByClientTurnId` does not check `delivery` — read at `pm-web-app/src/lib/chat/store.ts:830-846`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: store.ts:830-846 retryByClientTurnId finds the turn by client_turn_id and re-posts it; no delivery check
- OBSERVED: `send` reuses the id only of an in-memory Not-sent turn — read at `pm-web-app/src/lib/chat/store.ts:1146-1153`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: store.ts:1146-1157 send() reuses an id only for an in-memory turn with delivery not_sent and equal text, else createClientTurnId() at 1160
- OBSERVED: the stored draft is `{ chatId, text }` with no turn id — read at `pm-web-app/src/lib/chat/store.ts:78-112`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: store.ts:71-74 StoredDraft is { chatId, text }; read/write at 78-105; no turn id stored
- OBSERVED: a snapshot of another chat merges with no previous turns, and the draft is cleared on the chat change — read at `pm-web-app/src/lib/chat/store.ts:304-315,355-365,388-401`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: store.ts:358-360 mergeServerAndPending uses [] when not sameChat; resolveSnapshotDraft 304-315 clears draft+storage on prevChatId change; applySnapshot 338-386
- OBSERVED: the failure path restores the draft only if `draftOwner === draftVersion` — read at `pm-web-app/src/lib/chat/store.ts:808-826`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: store.ts:807-826 catch: shouldRestoreDraft = draftOwner !== null && draftOwner === draftVersion gates writeStoredDraft and draft restore
- OBSERVED: the design promises "never delivers the message twice" and shows Try again on a lost reply — read at `doc/design/web-app/chat.adoc:102,175,250`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: chat.adoc:102 lost reply with Try again; :175 same id so a lost answer never delivers the message twice; :250 never sends twice
- HYPOTHESIS: the mock runtime offers a send failure on demand that a browser check can reach (`chat.adoc:252`, "failures on demand … an HTTP error") — confirm/refute at `pm-mock-runtime` before the browser check (verify-at-outline). If it does not, the browser Done-when is a blocker reported to the operator, and the mock is not changed in this plan
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ChatRegistry.java:110-113,750-790: POST /mock/inject arms an http_error; the next chat request (handle():399) answers it, incl. the turn POST. A chat GET could consume it first

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/chat/store.ts` — present at `39fb65e6`
- OBSERVED: `pm-web-app/src/lib/chat/store.test.ts` — present at `39fb65e6`
- OBSERVED: `pm-web-app/src/lib/components/Chat.svelte` — present at `39fb65e6`
- OBSERVED: `pm-web-app/src/lib/components/Chat.test.ts` — present at `39fb65e6`
- OBSERVED: `doc/design/web-app/chat.adoc` — present at `39fb65e6`

## Dependencies and Sequencing

- Depends on: `PLAN-200` (landed, #619), `PLAN-136` (landed, #618).
- Runs before `PLAN-192` (staged). PLAN-192 hosts `Chat` on the plan and epic pages, where long-lived streams make C1 more likely.
- Overlaps: `PLAN-192`, `PLAN-137` and `PLAN-193` (parked) share chat files. None of them is running.
- No overlap with the running PLAN-179, 201 and 139, or with the launched PLAN-190.

## Amendment 2026-11-29 (handle-open, on the operator's decisions)

Written before the emit, against `origin/main` `5b56c508`. Re-read each line it cites at the plan's start (verify-first): an item already fixed on `main` is dropped and named in the landing report, never re-done.

- **Deliverable 3 (new): every failed act of the chat says what failed (PLAN-136 L3-1, MAJOR).**
  - What:
    - Today a failed accept, reject, stop or end, or a 409 without a `chat.finding.*` key, only sets `error` (`pm-web-app/src/lib/chat/store.ts:1226`, `:1256`, `:1269`), and `Chat.svelte:562` shows an error only while `hasOlder` is true, as "Could not load the earlier turns" with a load-older retry. With `hasOlder` false nothing is shown.
    - Each act failure carries which act failed. The chat shows it as its own line: the `chat.finding.*` text when the refusal has one, otherwise one generic line naming the act, in English and German, with the keys in `control.{en,de}.properties` and `doc/design/web-app/chat.adoc` in the same pull request.
    - The line shows whatever `hasOlder` is. "Could not load the earlier turns" and its retry stay for a failed page read only.
    - The mock's 409 "The proposal … is not the open one" (`ChatRegistry.java:1823,2078`) is one test case.
  - Persona: plan-marshall:persona-implementer
  - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
  - Done when:
    - `Chat.test.ts`: a failed accept with `hasOlder` false shows the act's failure line, and with `hasOlder` true shows it and not "Could not load the earlier turns". It fails on a revert (evidence order: `test-first`).
    - `store.test.ts`: a 409 without a `chat.finding.*` key on accept leaves a failure that names the act. It fails on a revert (evidence order: `test-first`).
    - `chat.adoc` names the failure line and its keys (evidence order: `none`).
  - Surface: `pm-api/src/main/resources/messages/control.en.properties` and `control.de.properties` are added to the Expected Surface; the other files are already in it.
- **D1's lost-reply choice is confirmed** (handle-open Q-6, the orchestrator at confidence 80): the staged default stands; the operator's override window is closed.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-202-web-chat-send-once-across-reloads-and-chats.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

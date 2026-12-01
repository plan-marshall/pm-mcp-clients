# Landing Analysis: PLAN-202 — The Web Chat Sends Once Across a Reload and a Chat Change

epic: ui-improvements
workstream: WS-07
pr: #658 (merge commit `f1a08d42`), follow-up #662 (merge commit `76782551`)

> Landing record for PLAN-202 `web-chat-send-once-across-reloads-and-chats`, a runbook-lane plan (sender
> `rb-202-web-chat-send-once-across-reloads-and-chats`, message `rb-202-web-chat-send-once-across-reloads-and-chats-001.md`,
> created 2026-12-01T09:12:15Z). Written after the message was checked against git, the CI abstraction and the merged
> tree (the message is a lead, never a fact). #658: 8 files, +875/−42. #662: `store.ts` plus one test (+33).
> **The headline: none of what this plan fixed can be reached by an operator today** (see "Reachability").

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Try again on a lost reply asks again; the id is reused only for a Not-sent turn; in-flight guard | shipped-as-specified (code and unit tests) | `retryLostReply` (`Chat.svelte:401-412`) always goes through `store.send` and never `retryTurn` with an accepted id; `retryByClientTurnId` acts on `not_sent` only (`store.ts:969-973`); `send` and `retryByClientTurnId` carry the `sending` guard (`:1305`, `:970`), `retryTurn` goes through the latter (`:1353`). Tests: `Chat.test.ts:877-934`, `store.test.ts:415-450`, `:452-492`, each fails on a revert by its assertion. `chat.adoc:102` carries the sentence. |
| D2 — a Not-sent turn survives a reload and a chat change | shipped-as-specified for the unit Done-whens; **the browser Done-when is NOT MET** | the stored draft carries `clientTurnId` (`store.ts:102-120`, `:946-950`); the reload restores a Not-sent turn bound to its chat (`:303-314`, `:407-416`, `:478-495`); `applySnapshot` for another chat merges `pendingOperatorTurns` (`:488`); `resolveSnapshotDraft` keeps an owned draft (`:426-431`). Tests: `store.test.ts:494-516`, `:614-647`, `:649-689`. The PR body lists the chat-id paths and what each does; the `openNew` row is only half true (L3-1). The browser check was not done because the surface is not hosted (below). |
| D3 — every failed act says what failed (amendment) | shipped-as-specified | `role="status"` act line shown whatever `hasOlder` is (`Chat.svelte:583-587`); the older-turns line needs `olderError && hasOlder` (`:588`) and `olderError` is set by the page reads only (`store.ts:827`, `:1287`); keys `control.chat.failed.{accept,reject,stop,end}` at `control.{en,de}.properties:269-272`, 4/4 symmetric; `chat.adoc:112`. Tests: `Chat.test.ts:936-970`, `store.test.ts:856-883`. |
| Follow-up #662 (self-review round 2) | shipped, outside the spec, a real fix | `storedIdForDraftText` matched a `sending` turn, so an in-flight text edited back to itself stored that turn's id and a reload showed a "Not sent" twin of the delivered turn; it matches `not_sent` only (`store.ts:395-400`). Test `store.test.ts:581-612`, red at `21ddafe7` before `2d8a397b`. The PR carries `skip-bot-review` on the operator's answer to the lane's question. |

## Reachability (the operator's question, answered by reading)

The lane reported the D2 browser Done-when as not met because `Chat.svelte` is not hosted. Re-read by the orchestrator (`grep` over `pm-web-app/src`, non-test code):
- `createChatStore` is called once, at `Chat.svelte:51`. `Chat.svelte` is imported only by `lib/dev/ChatFixture.svelte:5`, which is mounted only on the dev route (`routes/dev/components/+page.svelte`). The fixture's store is inert (`ChatFixture.svelte:194-195`: `send` and `retryTurn` are no-ops).
- The chat an operator sees is `ChatPanel.svelte`, imported by `WorkControlPanel.svelte`, `EpicView.svelte`, `StartView.svelte` and `DecisionView.svelte` (the lane's "epic via `WorkControlPanel`" is imprecise; the conclusion holds). `ChatPanel` is presentational (`onSend(text)`, clears its field at once, no delivery state, no stored draft, no `client_turn_id`); the live send is `ApiClient.sendChatTurn` (`api/client.ts:4660-4688`), which draws a `client_turn_id` and reposts it once on `network_offline` or `timeout`, and stores nothing.
- So D1, D2 and D3 are correct in `Chat.svelte` and `store.ts` and have **no effect in the product** until a view mounts `Chat.svelte` (PLAN-192 per the spec's Dependencies, PLAN-137 and PLAN-140 for other places). The spec grounded its own claims in `Chat.svelte`'s code and never checked who mounts it; PLAN-200 and PLAN-136 before it fixed the same unmounted surface. This is the plan's one MAJOR finding, a process defect and not a code bug.

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (`execution-context-level-3`; the first dispatch was refused for a missing `WORKTREE` field and re-sent). It wrote nothing; its runtime denied Grep and Glob. The orchestrator re-read the points marked below and swept the review state.
- **Verdict:** layer 1 clean (D2's browser Done-when not met, by reachability); layer 2 clean; layer 3 findings — 1 major (reachability), 7 minor, 3 doc.
- **Re-read by the orchestrator** (each `checked`): the importers of `Chat.svelte` and `createChatStore` and `ChatFixture.svelte:190-197` (reachability); `store.ts:420-445` (`resolveSnapshotDraft`), `:1236-1250` (`openNew`) and `:920-932` (L3-1, L3-5). The rest stands as the leaf's reading.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 | D2 browser Done-when (reload, Try again delivers once; de/en × dark/light × 2 viewports) | not met | refutes | the lane produced no screenshots and no run; `Chat.svelte` is not hosted (above); the operator chose "report it and continue" |
| L1-2 | spec: "list every path that changes the chat id; each keeps the turn" | shipped, half true for `openNew` | partly refutes | PR #658 body table; `openNew` keeps the turn in memory only (L3-1) |
| L1-3 | spec Objective: the amendment supersedes "L3-1 banner stays with PLAN-192" | shipped | confirms | D3 |
| L1-4 | spec says 2 deliverables, the amendment makes 3 | the message reports `deliverables_done=2` of `3` | — | D2's browser item is the one not done |

**Layer 1 verdict:** findings — 1 (L1-1, a reachability blocker)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|-----------|--------------------|---------------------------------|---------|
| D1 | `Chat.svelte:401-412`; `store.ts:969-973`, `:1305`, `:1353`; `sending: true` is patched before the first `await` (`:917`) and cleared on both exits (`:942`, `:961`), so no path leaves it stuck or clears it early; `connect`, `disconnect`, `openNew` do not touch it | the three tests above, each by a count or an id assertion | none | checked |
| D2 | `store.ts:946-950` writes `{chatId,text,clientTurnId}`; a stored chat of another id drops the turn (`:409-412`, `:443-449`); a successful POST clears the stored id (`:937`) | `:494-516` (the id is `sentPayloads[1].client_turn_id === first`), `:614-647`, `:649-689` | the `ChatFixture.svelte` +2 lines are for type-checking, stated in the PR | checked |
| D3 | `store.ts:1152-1158` sets `proposal.finding` and `failure.finding`; `Chat.svelte:583-588` | `Chat.test.ts:936-970`, `store.test.ts:856-883`; one assertion strengthened, none removed | no test reads the German text | checked |
| #662 | `store.ts:395-400` | `store.test.ts:581-612` | none | checked |

- **Declared vs realized surface:** the lane declared none (`surface_delta: unmeasured`). The spec's Expected Surface names five files and the amendment adds `control.{en,de}.properties`; realized: those seven plus `ChatFixture.svelte` (+2 lines, type-checking). No removed or weakened test; `store.test.ts` gains 13 `it` in #658 and 1 in #662, `Chat.test.ts` 1 `it` and one `it.each` of 2.
- **Unborne claims:** none found. The lane's account of its two self-review rounds and of CodeRabbit's seven findings matches the commit history named in the message.

**Layer 2 verdict:** no findings.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-0 | `Chat.svelte`, `ChatFixture.svelte:5`, `ChatPanel.svelte` | any operator send | the operator's chat is `ChatPanel` with no Not-sent turn, no stored draft, no Try again; the fixed behaviour exists only in the dev fixture | MAJOR (acceptance) |
| L3-1 | `store.ts:1242-1246`, `:426-431` (re-read) | New chat with a Not-sent turn on screen | `openNew` clears the stored draft and sets `draft: ''` before `applySnapshot`, so `resolveSnapshotDraft` finds no owner and drops the stored id; the turn stays in memory only: Send of the empty composer cannot reuse its id and a reload loses it. A POST in flight across `openNew` that then fails also restores no draft. No test covers `openNew` | minor |
| L3-2 | `store.ts:852-865`; `chat/types.ts:125` | the POST was accepted and only the answer was lost, then a reload | the delivered server turn and a restored "Not sent" twin show together; Send reuses the id and the runtime de-duplicates. `reconcileAcceptedTurn` removes the twin only if the runtime returns the same `turn_id`; whether it does was not read (runtime side) | minor (risk) |
| L3-3 | `store.ts:664-687` | a failed Accept, then a stream event settles the proposal | `failure` is cleared only by a later snapshot, `connect`, `openNew` or the start of Accept/Reject; `stopReply` and `end` do not clear it; the line has no dismiss, so a stale line stays | minor |
| L3-4 | `store.ts:1152-1158` | a refusal with a `chat.finding.*` key | the finding may show on the proposal card and in the act line | minor (not shown by reading; the card renderer was not read) |
| L3-5 | `store.ts:924-929` (re-read) | — | the comment "a replacement chat clears the composer and bumps the draft version" is now mostly false: the `sending` keep-branch (`:427-431`) neither clears the draft nor bumps the version, so the carry-over block is mostly dead | doc |
| L3-6 | `store.ts:439-442` | — | the `draftTouched`-with-a-stored-draft branch cannot be reached (`setDraft` and `editFailedTurn` null `pendingStoredDraft` whenever they set `draftTouched`, `:1297-1299`, `:1361-1363`); PLAN-202 added `storedIdForDraftText` to it | minor |
| L3-7 | `store.ts:1300`, `:427` | the operator types other text | the stored id is overwritten, so the Not-sent turn survives a reload only while its text is the draft; an unrelated draft typed during a send now survives a chat change where it used to be cleared (by design, mostly) | minor |
| L3-8 | `chat.adoc:177-178` | — | still says the draft survives a reload and nothing of the Not-sent turn or its id surviving a reload or chat change; the spec set no doc Done-when for D2 | doc |
| L3-9 | `Chat.svelte:583` | a screen reader | the act line is an `{#if}`-rendered `role="status"` inserted with its text; such a region is often not announced; it matches the older-turns pattern | minor (not shown by reading) |
| L3-10 | `routes.ts:112-118`, `store.ts:443-446` | an archive store of another chat id | the draft key is shared, so it could clear a stored draft and id; unlikely for ended work | minor (not shown by reading) |
| L3-11 | `control.{en,de}.properties:269-272` | — | keys are symmetric but no test reads the German text | doc |

**Layer 3 not shown by reading:** the browser behaviour of everything above (the surface is unreachable); L3-2's runtime answer on a duplicate id; L3-4's card rendering; L3-9's announcement; L3-10.

**Layer 3 verdict:** findings — L3-0 major, 7 minor (L3-1 to L3-4, L3-6, L3-7, L3-9, L3-10 grouped: 8 with L3-10), 3 doc (L3-5, L3-8, L3-11). **Reported to the operator in the same turn; not fixed inline; a fix-plan spec only on the operator's word.** L3-0 is not a fix plan but a sequencing fact: the browser check owed here moves to the plan that hosts `Chat`.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Web Standards | no timer wait in a test; no `innerHTML` / `{@html}` | conforms | none seen in the diff |
| CLAUDE.md | no new dependency | conforms | none added |
| ADR 002 | tests never read documentation | conforms | no test reads an `.adoc` |
| spec Standing Constraints | load `svelte-core-bestpractices` and `modern-web-guidance`, name the guides | claimed, unverified | the message says `skills added: svelte-core-bestpractices, modern-web-guidance` and names the guide `accessible-error-announcement` (applied) and `forms` (checked, not applied); the code carries no evidence either way, and the same lane harness skipped them on PLAN-205 |
| spec | red test committed before its fix, review fixes included | conforms (as reported) | red commits `160f08a3`, `118831c1`, `4dbe1ac7`, `4ddb454c`, `21ddafe7` named with logs |
| spec | browser Done-when, "a blocker, never replaced by a unit test" | conforms | the lane asked the operator, reported and did not substitute a unit test |
| the lane's rule check | one `rg` through the shell | self-reported breach | corrected by the lane before continuing; nothing to do |

## Declaration Currency

`corpus declaration-currency` against the other 40 staged specs (footprint 8 paths): 5 name a file this plan changed:
- PLAN-140: `control.{en,de}.properties`; PLAN-207: the same two; PLAN-72: `Chat.svelte`, `Chat.test.ts`; PLAN-73: the two properties files and `Chat.svelte`, `Chat.test.ts`; PLAN-74: `chat.adoc`.
- Reported, never promoted to blocking: PLAN-202 is no longer in flight, so its pairs are released. The line numbers of these specs into `Chat.svelte` and `control.*.properties` are stale and are re-grounded at their emission. PLAN-192 and PLAN-137 do not name these files in their declared surface although they host `Chat`; their specs must be read against "Reachability" before they are emitted.

## Metrics and Anomalies

- Tokens: `unknown` (harness `opencode`, `deepseek-v4.1-flash/high` measured none); `plugin_version` unknown. `inbox landing-check` → `complete: false`, `missing_keys` = `total_tokens`, `plugin_version`; surface delta `unmeasured`.
- Anomalies: the build server held one job 4060 s in `queued` (the lane asked and waited by the operator's answer); one whole-tree `package` bound-expiry (re-run with a longer timeout, green); one flaky CI test (`EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort`, `pm-api`, untouched by the branch, generator seed `656667277686041766L`; green on rerun); Sourcery refused on quota (optional); a guard-less harness.

## Routing and Merge Behavior

- Review (#658): CodeRabbit (required) `COMMENTED` at `2026-11-30T23:54:07Z` and `2026-12-01T01:05:45Z`; five review-body findings, all `handled`; `unresolved_review_threads: 0`. #662 carries `skip-bot-review` and had no bot review, by the operator's instruction in the lane's question (the merge rule's "one CodeRabbit review on some head" is held by #658).
- CI/merge: `ci pr view` for both: `merged`, merge commits `f1a08d42` and `76782551`.
- Sonar: the landing says `sonar_open_new_issues=0` with `step.sonar-roundtrip.open_issue_rules=none`; the PR-scoped count was not read separately.
- Surface collisions: none in flight.
- Completeness: `complete: false` (above), an Open Defect.

## Reconciliation Actions

- [x] row `status` → `shipped`, `pr` `658`, `landing` `landings/PLAN-202.md`, `plan_marshall_plan_id` `rb-202-web-chat-send-once-across-reloads-and-chats`
- [ ] epic.md narrative reconciled: Open Defects (reachability; L3-1; the rest grouped)
- [x] PLAN-192's spec carries the owed browser check and the reachability fact (PLAN-137 is parked and re-grounds at its unpark)
- [ ] resume anchor updated; `queue-view.md` regenerated
- [ ] the message archived, then the pair archived with `archive-plan` (last)

## Follow-Ups

- **PLAN-192 (and PLAN-137, parked) must carry PLAN-202's browser Done-when** (written into PLAN-192's spec as its Amendment 2026-12-01): after `Chat` is hosted, a failed send is Not sent, survives a reload with Try again, and Try again delivers once; de/en × dark/light × 1440×900 and 390×844. Until a view hosts `Chat`, the operator's chat has none of PLAN-202's behaviour.
- L3-1 (`openNew` drops the stored id) and L3-3 (a stale act line) are the two with a behaviour effect; a small plan on the operator's word, best sequenced after the host, so it can be checked in a browser.
- The two global skills again: the lane's claim is unverified, and no enforcement exists (open since PLAN-205).

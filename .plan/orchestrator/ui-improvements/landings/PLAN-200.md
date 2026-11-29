# PLAN-200 landing record

epic: ui-improvements

**Plan:** `rb-200-web-chat-announce-once-send-once`, on the runbook lane.
- Harness `opencode`, model `deepseek-v4.1-flash/high`, effort `high`.
- `executor_version` `0.1.2183`; `plugin_version` and `total_tokens` `unknown`.
- Inbox: `rb-200-web-chat-announce-once-send-once-001.md`.
- Operator questions:
  1. Commit the pre-commit rewrites on this branch.
  2. "check now" (free text).
  3. Merge on the CI-green record.

**PR:** #619, merged as `9c31ff43` through the merge queue (merge-group run `46266594513`). 7 files, +300/−22.

**Analysed:** 2026-11-29, by one read-only sub-agent in three layers, by reading `git diff 9c31ff43^1 9c31ff43`, the PR commits and the local build logs. Nothing was built or run; every "fails on revert" is reasoned. Lenses: `svelte-core-bestpractices`, and the Modern Web Guidance guides read as local files.

**CI:**
- PR: green (build 25 and 27, sonar-build, integration tests, SonarCloud).
- `main` at `9c31ff43`: every build job green; `deploy-snapshot` was still in progress at the read.
- `main` at `e9bc5021` (ledger #628, which contains `9c31ff43`): Maven Build, Integration Tests and Scorecard green.
- **Recorded gap:** the local full-tree `verify -Ppre-commit` never went green at the final head. It failed only on two 60 s `/dev/components` timeouts. The operator chose "Merge on the CI-green record".

**Sonar:**
- PR 619: 0 open issues, 0 hotspots (`sonar_open_new_issues=0`, confirmed).
- Default branch, read 2026-11-29 after the `main` analysis of `9c31ff43` (13:50Z): gate OK, **3 open**. They are the three PLAN-181 keys, unchanged.

**Reviews:**
- CodeRabbit reviewed at `a0cda1e7` and `532b7829`. Its 2 inline findings were fixed and their threads resolved.
- Sourcery refused on quota; it is optional.

## Layer 1: specified

| D | Verdict | Evidence and residual |
|---|---|---|
| D1 announce once | met with a residual | `Chat.test.ts:476-489` (`it.each`, data `:412-474`) and `:491-535`. PLAN-136 (#618) had already removed the reply, notice and stop branches, so the only D1 production change is a comment (`Chat.svelte:74`). The tests pass at the parent `44e7bc42`: they guard against a regression, but a revert of #619 would not make them fail. The "a notice" case repeats `Chat.test.ts:375` (NIT) |
| D2 send once | met | `store.test.ts:317`, `:336`, `:375-413`. Each fails on a revert (reasoned). `chat.adoc:175` states both cases. The evidence order is test-first for the five Done-whens: `89168158` holds the tests only, and its red log shows exactly the 7 named tests failing. The two review-fix tests were committed with their fixes, so their red runs are local logs only. `maven-2026-11-29-120452.log` shows 2 failures, not 1; the second is the `/dev/components` timeout |

The hypothesis (the pending turn is re-appended in `ensureChatOpen`, and `applySnapshot`'s same-chat rule is untouched) is confirmed. The landing message cites `store.ts:626-631`, which are pre-merge line numbers; at the merged tree it is `:650-656`.

## Layer 2: implemented

1. All five Expected Surface files were changed; `Chat.svelte` by one comment line. `ChatTranscript.svelte` and `ChatTurn.svelte` are untouched, as the spec requires.
2. Two test files outside the surface, from the operator-approved commit `a0cda1e7`:
   - `MessageCatalogueTest.java:174`: literal first in an `equals`, equivalent.
   - `PmOperatorTest.java:199-202`: re-indentation.
3. `Chat.test.ts` was resolved with `git checkout MERGE_HEAD -- <file>`, a git write the lane does not sanction. The run reported it itself; no work was lost.

## Layer 3: correct

Rule checks are clean:
- no `{@html}` or `innerHTML`;
- no timer wait in a test (only `tick()` and `vi.waitFor`);
- no test reads an `.adoc` file;
- `aria-live="polite"` stays at `ChatTranscript.svelte:246`, and only the proposal effect writes to it.

| # | Sev | Finding |
|---|---|---|
| C3 | **MAJOR (carried)** | **PLAN-136's L3-2 is left as it was.** #619 does not touch `retryLostReply` (`Chat.svelte:376-390`). An operator turn read from a snapshot, which has no `client_turn_id`, is re-sent with a new id, so the message is sent twice. With the id held, `retryByClientTurnId` (`store.ts:830-846`) does not check `delivery === 'not_sent'`: an accepted turn is re-posted, de-duplicated, and no new reply comes. The paste PLAN-136's analysis proposed ("L3-2 → PLAN-200 D2") was never given, because the operator's word for it never came |
| C1 | MINOR | The L3-4 fix covers a chat change inside `ensureChatOpen` only. A snapshot of a **different** chat that arrives by the stream (a reconnect, or New chat on another device) runs `reset`, `refreshFromReset` and `applySnapshot(chat-2)`. That drops every Not-sent and sending turn and clears the draft, mid-POST too (`store.ts:309-315, 360, 388-401, 808-826`) |
| C2 | MINOR | "Never sends twice" holds for the life of one page only. The Not-sent turns live in memory, while the draft is persisted (`store.ts:809, 1150-1153`). After a reload, Send of the restored text draws a new id, so the message can be delivered twice. This contradicts `chat.adoc:175` |
| C4 | MINOR (pre-existing M3) | There is no in-flight guard in `send`, `retryTurn` or `retryByClientTurnId`. `onretry` (`Chat.svelte:612`) and `retryLostReply` bypass the `sending` check of `handleSend` (`:428`). Two POSTs can run at once, and the first to finish re-enables the composer. No new unguarded path was added |
| C5 | NIT (as the spec says) | Any composer text different from the Not-sent turn supersedes it, including an unrelated new message (`store.ts:1186-1191`) |
| C6 | NIT | A retried turn changes state where it sits. Try again shows on every Not-sent turn, while `chat.adoc:83` says the last one (pre-existing, `ChatTurn.svelte:243-250`) |
| C7 | NIT / contract question | Try again on an ended chat re-posts the same `client_turn_id` into the new chat. The mock de-duplicates per chat (`ChatRegistry.java:480`). The contract (`01-processes-and-transport.adoc:301`) does not say whether that is per chat or per subject |
| C8 | NIT | The comment sits above `scrollTarget`, not above `announcement` (`Chat.svelte:74` vs `:77`). `store.ts:791` is 103 characters, beyond `printWidth` 100 |

**L3-1 of PLAN-136 is untouched.** A failure still reads "Could not load the earlier turns" when `hasOlder` is true (`Chat.svelte:562`) and shows nothing otherwise. The reject path is now at `store.ts:1256`, end at `:1269`, stop at `:1226`. Since #619, a failed retry on an ended chat reaches the same banner.

F1 of the self-review is largely moot after `356e9573`: the replaced-chat path restores the field, and the test at `:412` asserts it. What remains is the C1 path.

## Routing and Merge Behavior

- **PLAN-192** (staged; hosts `Chat` on the plan and epic pages) inherits L3-2 (C3, MAJOR), L3-1, C1 and C2. On hosted pages with long-lived streams, C1 is more likely. Its surface has no conflict with #619's files.
- **PLAN-190:** no shared file and no chat surface, so it is unaffected.
- The sub-agent recommends one small fix plan for L3-2 together with C1 and C2. All three are in `store.ts` and `Chat.svelte`, below the five-file block. This is staged only on the operator's word.

## Candidate Lessons

1. When a sibling plan lands a deliverable first, point that deliverable's "fails on a revert" at the sibling's commit, and have the landing message say its own code change is a comment.
2. Landing line references must be re-read at the merged tree.
3. A client-only state that guards idempotency must live as long as the draft does (a reload, a new chat's snapshot), or "never twice" holds per page only.
4. Guarding one entry point for a loss across a chat change misses the others: list every path that changes the chat id.
5. Commit a review fix's red test separately, so the order is visible in the history.
6. (orchestrator) A proposed paste into a running plan has to be confirmed as delivered, or the defect stays open without an owner.

## Landing Checklist

- [x] row `status` → `shipped`; `pr` 619; `landing` `landings/PLAN-200.md`; `plan_marshall_plan_id` `rb-200-web-chat-announce-once-send-once`
- [x] epic.md: C3 is a MAJOR (PLAN-136 L3-2, carried); C1 and C2 have proposed owners
- [x] inbox message 001 archived
- [x] resume anchor and `queue-view.md` regenerated

## Follow-Ups

- **C3 (MAJOR), C1 and C2 go to the operator and are not fixed inline.** Proposed: one small runbook fix plan `web-chat-send-once-across-reloads-and-chats` (`store.ts`, `Chat.svelte` and their tests, `chat.adoc`), staged before PLAN-192 starts. The alternative is folding it into PLAN-192.
- C4 to C8 → the same fix plan, or any small lane.
- C7 → a contract question for `pm-api`/`pm-mcp-core` (is de-duplication per chat or per subject?).

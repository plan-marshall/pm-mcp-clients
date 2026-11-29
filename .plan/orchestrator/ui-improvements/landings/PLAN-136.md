# PLAN-136 landing record

epic: ui-improvements

**Plan:** `rb-136-web-chat-proposals-and-status`, on the runbook lane.
- Harness `opencode`, model `deepseek-v4.1-flash/high`, effort `high`.
- `executor_version` `0.1.2183`; `plugin_version` and `total_tokens` `unknown`.
- Inbox: `rb-136-web-chat-proposals-and-status-001.md`.
- Self-review reached round 3 at `budget-exhausted`. The operator answered twice: "fix the 5, then PR", then "fix this batch, then merge".

**PR:** #618, merged as `88c8595b` (2026-11-29T08:40:21Z). It has 37 files, +3159/−100 and 12 commits; the head was `a76b84a4`.

**Analysed:** 2026-11-29, by one read-only sub-agent in three layers, by reading `git diff 88c8595b^1 88c8595b`. Nothing was built or run; every "fails on revert" is reasoned.

**CI:**
- Merge group: green (the merge queue admitted the PR).
- `main` at `88c8595b`: Integration Tests `46243709100` green; Maven Build `46243709135` was still in progress at the read.
- `main` at `fc56e494` (ledger #625, which contains `88c8595b`): Maven Build `46244519877` and Integration Tests `46244519814`, both green.

**Sonar:**
- PR 618: 0 open new issues (`sonar_open_new_issues=0`, re-read by the sub-agent).
- Default branch, read 2026-11-29 after the `main` analysis of `88c8595b` (08:56:30Z): gate OK, **3 open**. They are the three PLAN-181 keys, unchanged.

**Reviews:**
- CodeRabbit reviewed once in full at `a76b84a4`'s predecessor `a5a11ad3`, with incremental reviews on later heads. It raised 28 body findings, and all 28 are handled.
- Threads: 28, 0 unresolved.
- Sourcery refused on quota; it is optional.

## Layer 1: specified

"4/4 met" overstates it: every deliverable is met with a residual.

| D | Verdict | Evidence and residual |
|---|---|---|
| D1 `ProposalCard`, pinned copy, refusals | met with a residual | `ProposalCard.test.ts:39-198`; the N2 exits at `store.test.ts:496`; refusals at `:383`; pinned copy and announcement at `Chat.test.ts:411,436,475`; docs at `chat.adoc:145`, `components-chat.adoc:51-55`, `README.adoc:387`. The "lapsed" exit is tested with a `changed_since` finding (`:160-165`) |
| D2 notices | met with a residual | `notices.test.ts` checks catalogue strings only, and most of its keys predate the PR, so it would mostly pass on a revert. Behaviour is covered for `proposal_carried`, `subject_ended` and `answered_elsewhere` (`Chat.test.ts:537,559`), the follow-up at `:590`, the empty notice at `ChatTurn.test.ts:233`, and the absent device at `DecisionView.test.ts:1149,1581`. `operator` and `entry_closed` have no component test. The evidence order is `mutation-after`, not the `test-first` the spec names |
| D3 status cards and placement | met with a residual | the fold at `ChatTurn.test.ts:306`, cards and chips at `:268`, the knows line at `Chat.test.ts:499`, the other subject at `store.test.ts:830`, one column at `:834`. **Not done:** a task without a plan subject still writes `/plans?open=task:…` (`markdown.ts:127`); "own subject replaces" is only an `href`; no `queued_revision` ref kind is rendered |
| D4 queued revision | met with a residual | plan head at `PlanView.test.ts:2589,2620,2677,2704`; overview at `OverviewView.test.ts:222,270`; `ProcessTreeTest.java:256` round-trips `origin`. The overview row shows no `revision_origin` and no way to the chat. Its removal test is driven by `needs_operator.changed` (`:283`). The browser screenshots were not committed (evidence order `none`) |

## Layer 2: implemented

1. Most claimed tests would fail on a revert (reasoned). `ChatStatusCard.test.ts` only echoes props: the act test passes the finished sentence as `state` (`:57`).
2. Production builds the act card as `"{act} — in the acts of {subject}"` (`ChatTurn.svelte:151-154`), with the raw wire `ref.act`. The spec asks for "Pause fix-relay — …".
3. Named in the surface but untouched:
   - `tokens.css` and `tokens.test.ts` (dropped by the re-grounding);
   - the `dev/components` page and its test;
   - `plan-view.spec.js`, `theme-readability.spec.js`, `theme-readability.adoc`;
   - `WorkControlPanel.*`, `control.*.properties`;
   - `routes.ts`, `runtime.ts`, `refreshEvents.ts`, `PlanChanges`, `intentEvents.ts`, `chat/types.ts`, `lineDiff.ts`, `client.test.ts`;
   - `work-actions.adoc`, `components-tags.adoc`.
4. Changed outside the surface:
   - `ProcessTree.java` and `ProcessTreeTest.java` (`origin` as a real field);
   - the `decisions.*` and `plan_view.*` properties;
   - `utils/wordDiff.ts` and its test.

## Layer 3: correct

Rule checks on the added lines are clean:
- no `{@html}`, `innerHTML`, `outerHTML` or `insertAdjacentHTML`: the proposal text and diff are text nodes (`ProposalCard.svelte:219-232`);
- no timer wait, no `require(`, no inline `style=`;
- en and de complete; no test reads an `.adoc` file;
- `ProcessTreeTest` uses `Generators`.

| # | Sev | Finding |
|---|---|---|
| L3-1 | **MAJOR** | Refusal and failure paths are hidden or mislabelled. With `hasOlder` true, any `chatState.error` shows "Could not load the earlier turns" plus a load-older retry (`Chat.svelte:561`). That covers accept, reject, stop and end failures, and a 409 without a `chat.finding.*` key, which the mock sends: "The proposal … is not the open one" (`ChatRegistry.java:1823,2078`). With `hasOlder` false, the same failures show nothing (`store.ts:1225,1239`) |
| L3-2 | **MAJOR** | "Try again" after a lost reply can send twice. An operator turn without a `client_turn_id` (one read from a snapshot) re-sends `previous.text` under a new id (`Chat.svelte:375-386`), against `chat.adoc:250`, "never sends twice". With the id held, `retryTurn` re-posts an accepted turn, which is de-duplicated, so it likely produces no new reply (reasoned). This overlaps the running PLAN-200 D2 |
| L3-3 | MINOR | `entry_closed` always reads "abandoned" (`Chat.svelte:291-292`), and a decision's withdrawal is never rendered. Both need a wire field |
| L3-4 | MINOR | The status cards are not live. The card's state repeats the narrative line (`ChatTurn.svelte:134-148`), nothing sets `ended`, and the queued card is built from `proposal.applies`, not the plan's `queued_revision` (`ProposalCard.svelte:145,186`) |
| L3-5 | MINOR | The overview never refreshes on `plan.revision_queued` (`OverviewView.svelte:340-350`) |
| L3-6 | MINOR | Every accept first reads `/plans/{findingPlanId}/process` (`store.ts:1208`), which is a sure 404 for epic, entry and decision-of-epic chats |
| L3-7 | MINOR | A 17-argument `ProcessTree` constructor kept "as every caller that predates origin builds it" (`ProcessTree.java:77`) is a compatibility shim, which CLAUDE.md forbids before 1.0. It has one caller (`DesignerRegistry.java:582`) |
| L3-8 | MINOR (a11y) | One notice line can carry three identical "Open it" links (`ChatStatusCard.svelte`), and the mark that would tell them apart is `aria-hidden` |
| L3-9 | MINOR | `follow_up.opened` fills `{project}` with the plan id or label (`ProposalCard.svelte:114`), and its way is a generic `/start` link (`:195`). This needs contract fields |
| L3-10 | NIT | Text is assembled in markup: `version · from_chat` (`PlanView.svelte:1649`); "not applied: " with an empty reason (`ProposalCard.svelte:67`); "Q-007 changed" in a decision chat (`Chat.svelte:204`) |
| L3-11 | NIT | Reject comes before Accept, and the act and hold cards share the lock icon |

All the residue the landing message names is confirmed:
- the card state does not come from the view's store;
- the queued card is fed from the proposal, not from the plan;
- `entry_closed` "started" and a decision's withdrawal need a wire field;
- the follow-up's project identity and start address need contract fields;
- no line explains an unavailable "Try again": `onlostretry` is dropped silently (`ChatTranscript.svelte:287`).

## Routing and Merge Behavior

- **PLAN-200 (running) is hit hardest.**
  - #618 already removed the reply, notice and stopped announcement branches.
  - It flipped the open-announcement test (`Chat.test.ts:~395`) and seeds the proposal announcement from the first snapshot (`Chat.svelte:469`).
  - So PLAN-200 D1's code is done on `main`. Its branch, based on `36764765`, will conflict in `Chat.svelte` and `chat/store.ts`.
  - PLAN-200 has to merge `main`, keep the proposal effect, and reduce D1 to its two remaining assertions: the region stays empty on a completed or stopped snapshot, and on a streamed completion.
  - This is a note for the running session. Its spec stays untouched.
- PLAN-179 (staged, re-grounded 2026-11-29 at `fc56e494`): only `PlanView.svelte`, `PlanView.test.ts` and `client.ts` (+11) of its surface moved.
- PLAN-192 (staged) hosts `Chat`, so it inherits L3-1 and L3-4.

## Landing Checklist

- [x] row `status` → `shipped`; `pr` 618; `landing` `landings/PLAN-136.md`; `plan_marshall_plan_id` `rb-136-web-chat-proposals-and-status`
- [x] epic.md: an Open Defect for L3-1 and L3-2 (MAJOR), and the minors with proposed owners
- [x] inbox message 001 archived
- [x] resume anchor and `queue-view.md` regenerated

## Follow-Ups

- **L3-1 and L3-2 (MAJOR) go to the operator at once and are not fixed inline.** A fix plan, or a fold, is staged only on the operator's word. Proposed:
  - L3-2 → the running PLAN-200 D2, by a paste;
  - L3-1, L3-4, L3-8, the D3 task-href and the replace-not-push → PLAN-192, which hosts `Chat` and creates `chat.spec.js`;
  - L3-5 and L3-6 → PLAN-179 D2, before it starts;
  - L3-3 and L3-9 → a contract follow-up (`pm-api`/`pm-mcp-core`);
  - L3-7 and L3-10 → any small lane.

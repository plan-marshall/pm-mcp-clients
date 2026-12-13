envelope_version=1
sender_type=plan
sender_id=rb-136-web-chat-proposals-and-status
epic=ui-improvements
kind=landing
created=2026-11-29T08:41:59Z

```landing-facts
schema=landing-facts/1
plan_id=rb-136-web-chat-proposals-and-status
epic=ui-improvements
pr=#618
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2183
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=28
review_body_findings_handled=28
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

# PLAN-136 — proposals, notices, status cards and the queued revision

Merged as PR #618, merge commit `88c8595be5addb3825c7ef3da907835aa75288bf` into `main`. Guard: `none` on this harness (unenforced).

## Deliverables

- **D1 `ProposalCard`, pinned proposal, refusals — met.** `ProposalCard.test.ts` covers every state, the four already-queued exits, the folded and refused cases; the pinned copy, the single announcement (seeded from the first snapshot) and the live 409 finding are in `Chat`/`store`. Evidence order `test-first`: the base run at `36764765` failed with `Failed to resolve import "./ProposalCard.svelte"` (`maven-2026-11-28-190848.log`); a mutation run at `ef46a44a` failed 10 tests (`maven-2026-11-28-193311.log`). The contrast clause is the existing PLAN-164 test (`tokens.test.ts`), order `none` — the binding re-grounding dropped that part of the work.
- **D2 The notices — met.** `notices.test.ts` asserts each notice in en and de; `Chat.test.ts` drives `proposal_carried` and `subject_ended` separately and shows the follow-up line without ending the chat. Order `mutation-after` (`ef46a44a`, `maven-2026-11-28-193311.log`).
- **D3 Subject notices, cards, placement — met at the Done-when.** 3/4-line fold, a card per decision/hold/act/queued revision, a chip for task/file/plan, the knows line before and after a turn, no answer or hold act on a card, own subject keeps `chat=open`, another subject pushes without it, one-column tested. Order `mutation-after` (same log).
- **D4 The queued revision in the plan view and the overview row — met.** Head line with the way to the proposing chat at its turn, decision/earlier origin, removal on leaving the queue, `version N · from the chat` via the wire's `origin` (now a real `ProcessTree` field with a round-trip test), the overview row in both applies cases and its removal. Order `mutation-after`; the browser check is order `none`: Playwright on `running-work` (mock 21360, app 21361, paired), screenshots in `.plan/temp/playwright-mcp/` (en/de, light/dark, 1440/390, proposal + refusals + folded notice + status card, plan head and overview row).

## Personas and skills

`plan-marshall:persona-implementer` for all four deliverables, `plan-marshall:persona-code-reviewer` for the self-review rounds and the review triage, `plan-marshall:persona-module-tester` for the tests. Skills per deliverable: D1 `pm-dev-frontend:javascript`, `:css`, `:jest-testing`, `pm-documents:ref-asciidoc`; D2 `:javascript`, `:jest-testing`, `pm-documents:ref-asciidoc`; D3 `:javascript`, `:css`, `:jest-testing`; D4 `:javascript`, `:jest-testing`. No skill was added for surface drift.

## Hypotheses

- D1's diff tokens and contrast test already exist — confirmed: `tokens.css:105-106,185-186,226-227,270-271`, `tokens.test.ts:83-84,233-240`.
- The plan head's line is part of the head slot — confirmed: `PlanView.svelte` head/attention region.
- The overview row has a second-line slot — confirmed: `OverviewView.svelte` `plan-row__sub`.
- A hold's state is readable through a resource — confirmed: `getPlanHolds` in `client.ts`; the live read is the traced follow-up.

## Findings

- **Self-review, 3 rounds.** Round 1: 4 blockers + 12 should-fix; fixed the announcement seeding, the 409 refusal finding, the real `origin` wire field, refused-stays-rejectable, cross-subject routing, the absent-device wording, the empty notice, punctuation splitting, the aria-hidden signs, the plan link. Round 2: fixed the decision-chat plan/version, the live `plan.revision_queued` exits, the announcement tests, the applied version, the refused pinned/confirm, the overview removal test, the unused parameter, the origin round-trip. Round 3 (`budget-exhausted`): open are the status card's live state/refresh (#4), the queued card fed from the plan (#5) and the `entry_closed`/withdrawn contract gap (#8) — all body shortfalls, none a Done-when item; the operator chose to fix the remaining batch and merge, and they are traced here.
- **CodeRabbit, five review batches** on successive heads: 28 body findings, all handled — fixed across `1727b1c4`, `1e03de95`, `9fb21cb4`, `e87e523b`, `a5a11ad3`, `e69ea8d4`, or answered with the stated reasons (live hold state; the follow-up project identity; the follow-up start address; the lost-reply recovery contract; the retry explanation needing a catalogue line). 0 unresolved threads at the merge head; `review-gate` `all_handled`.
- **SonarCloud:** 5 new-code findings on the first head, 3 on the second, 0 on every head from `e87e523b` on; 0 at the merge head.

## Reviewers

| Reviewer | Result | Head | History |
|---|---|---|---|
| coderabbit (required) | reviewed | `a5a11ad3` (`review_complete_after_handling`) | triggered once at PR open; incremental reviews of each head; reviews then paused by the bot; its qualifying review and the handled findings made the done exemption apply |
| sourcery (optional) | refused on quota | — | one trigger, answered that its review budget is spent; optional, never gating |

## Operator questions

1. Self-review at the 3-round limit with 5 non-blocking items — options: fix the 5 then PR / open the PR now / stop. Selected: **fix the 5, then PR**.
2. The CodeRabbit review loop on successive heads with Minor edge cases — options: fix this batch then merge / merge now with follow-ups / stop. Selected: **fix this batch, then merge**.

## Rule check

- Guard: `none` on this harness (unenforced); no guard-log line is reported as a kept rule.
- Shell discipline: the run issued a few multi-command shell calls with `;` (status/log inspections) where the lane requires one command per call; every repository file was read and edited with the file tools, and no `git grep`/`cat`/`find` was used for repository files.
- Builds: every build went through the resolved Maven canonical, routed to the daemon (`daemon_longpoll`); no direct wrapper or test binary was run.
- Spec read: `spec_source: ledger_worktree`, no `spec_differ`. Executor skew: `match` (0.1.2183 / 0.1.2183).
- A scoped `verify -pl pm-web-app -am` was used at the final heads because the unscoped `verify` twice hit the daemon's supervisory bound mid-`pm-operator`; the last unscoped green verify is at `9982984c` (5,594 tests), and later commits change only `pm-web-app` and its tests.
- The `/dev/components` fixture test timed out once under load (60 s) and passed on the rerun; CI green on every examined head.

## Build server

Preflight `ready`; every build routed (`daemon_longpoll`), none degraded; two routed `verify` runs hit the daemon's bound mid-`pm-operator` (no test failure) and were re-run scoped; one CI `pm-operator` flake (`PmConsoleHandoffTest.consolePlansUsesTheConsoleTerminal`) was re-run and green. No `killed` job.

## Residue

- Traced follow-ups: the status card's state read from its view's store/resource (holds through `getPlanHolds`); the queued-revision card fed from the plan's `queued_revision`/`plan.revision_queued`; `entry_closed` "started" and a decision's withdrawal need a wire field; a catalogue line explaining an unavailable **Try again**; the follow-up's project identity and start address need contract fields.
- Framework defect (reported by earlier lanes too): `resolve`'s `inbox_read_command` emits `--plan-id 136-…`, refused as `invalid_target_plan`; the three reads were taken at `rb-136-web-chat-proposals-and-status` (`no_mailbox`, nothing delivered).

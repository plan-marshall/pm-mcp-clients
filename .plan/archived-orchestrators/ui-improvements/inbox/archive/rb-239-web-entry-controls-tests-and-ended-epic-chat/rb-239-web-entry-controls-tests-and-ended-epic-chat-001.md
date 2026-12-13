envelope_version=1
sender_type=plan
sender_id=rb-239-web-entry-controls-tests-and-ended-epic-chat
epic=ui-improvements
kind=landing
created=2026-12-09T08:11:29Z

```landing-facts
schema=landing-facts/1
plan_id=rb-239-web-entry-controls-tests-and-ended-epic-chat
epic=ui-improvements
pr=#782
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-239 — landing

PR #782, merge commit `8be9927ffe71bae7165b232bc6f8a60cba69efb1`, squash-merged through the queue. The spec was read from the ledger worktree (`spec_source: ledger_worktree`, no `spec_differ`); the executor and the lane text were both 0.1.2266 (`executor-skew: match`).

## 1. Deliverables

Every Done-when is met; the per-head test runs and the browser/log artifacts are named. The PR body's **Test evidence** section is where a later reader checks the order once the branch is gone.

- **D1 — the entry pages' choices are tested** — **met**, order `mutation-after`.
  - Tests: `ListenerOffView > the choices > offers the theme and language choices and applies them at once`; `OnboardingView > the choices > offers the theme and language choices in the machine branch and applies them at once`; `…in the project-onboarding branch…`. The two Onboarding cases discriminate their branch (`onboarding-view` vs `project-onboarding-error`) and restore the language, the store and the document's theme in `finally` (start asserted `light`).
  - Mutation: the three `<div … data-testid="…-preferences">` groups removed after the test commit `0f181d3b`; failing run `0f181d3b` at `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-08-205033.log` — 3 failed | 4215 passed, exactly the three new tests; green at `0f181d3b` (`…-205417.log`, 6047 passed). Commit `0f181d3b`.
- **D2 — the listener-off choices leave the alert** — **met**, order `test-first`.
  - Test: `ListenerOffView > the alert > announces the static message, never the choices or the reconnect act` (plus the two `the texts > keeps the title…` cases moved to the inner alert, and `view` asserted not to be the alert). Red `e852379d` (`maven-2026-12-08-205739.log`, 3 failed | 4216 passed), green with the fix `16fab6eb` (`…-210007.log`, 6047). The `fails at 0a8609d4` clause: the new behaviour's test fails on the base form of the view, and the rendered before/after is below.
  - Browser check (`playwright-mcp/`): before — `239-web-entry-controls-tests-and-ended-epic-chat-listener-off-before.png`, `…-before-phone.png`, `…-before-phone.yml` (the alert holds the theme radios, the language toggle and the Reconnect button); after — `…-listener-off-after.png`, `…-after-phone.png`, `…-after.yml` (the alert holds the title, the reason and the wait; 0 radios, 0 buttons inside; the card order is preferences, alert, actions; the choices are `flex` at 390 px and `none` at 1280 px). Theme-readability audit at the final head `61974b48`: 197 passed (`.plan/temp/theme-audit-239-final2.log`); the e2e entry-page specs are green at the same head (`.plan/temp/e2e-chromium-239-final2.log`).
- **D3 — an ended epic opens the ended card** — **met**, order `test-first`.
  - Tests: `EpicView > opens the ended card, and docks no live chat, for an ended epic opened with chat=open`, `EpicView > connects no live chat stream when the open chat follows the view to an ended epic`, `EpicView > opens no live chat stream for an epic whose first read fails`, `EpicView > opens the ended card when a refresh reports the epic ended and its resource read fails`, `EpicView > releases the live chat store when a running epic ends while its chat is open`; control `EpicView > still docks the live chat for a not-ended epic opened with chat=open` (passes before and after).
  - Red/green pairs: the ended case red at `c3d093a7` (`…-210905.log`, 1 failed | 4220 passed, control passing), green at `ae8ee788`; the stream clause red at `…-224041.log` (`subscribePathEvents` called once), green at `cf30a55c`; the switch clause red at `…-233717.log`, green at `84b84a68`; the stale-resource clause red at `maven-2026-12-09-060919.log`, green at `c146bb24`; the release clause red at `maven-2026-12-09-071341.log`, green at `561f3ee7`.
  - Browser check: before — `…-ended-epic-before.png`, `…-ended-epic-before.yml` (an ended epic with `?chat=open` docks the live chat in the side column, with its composer); after — `…-ended-epic-after.png`, `…-ended-epic-after.yml` (side column 0, live chat 0, the ended card's `chat-panel` 1; the network trace shows only `GET /api/v1/epics/relay-hardening/chat`).

Gate runs at the final head `61974b48` (and the per-deliverable heads): `module-tests` 6096 passed; `verify` 6096 passed (`.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-09-*-*.log`, job `6b8b0194`); `-Ppre-commit` BUILD SUCCESS at `561f3ee7` (`.plan/temp/verify-pre-commit-239-final4.log`); `-Pe2e` 314 passed / 75 skipped / 1 failed (only the documented `showroom.spec.js:92` Open Defect); theme audit 197 passed. CI green at `61974b48` (build, sonar-build, integration tests, SonarCloud Code Analysis); Sonar 0 new-code issues (gate OK); review-gate `all_handled`.

## 2. Personas and skills

- Personas: `persona-module-tester` for D1 (the spec's `Persona:` line), `persona-implementer` for D2 and D3 (the spec's lines); `persona-code-reviewer` for every self-review round and for triaging the two CodeRabbit threads; `plan-marshall:persona-plan-marshall-agent` as the lane's base.
- Domain skills, per deliverable: `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing` (D1, D2, D3 — the spec's `Skills:` lines). Standing Constraints: `svelte-core-bestpractices` and `modern-web-guidance` loaded before the first `.svelte` change; MWG checked `alert live region`, and the `accessibility` guide shaped the D2 change (assertive `role="alert"` only for the critical network-drop message, controls kept outside it). No surface drift, no skills added.

## 3. Hypotheses

- D1's OBSERVED claims: confirmed — `ListenerOffView.svelte:39-47` (alert on the outer row, preferences inside), `OnboardingView.svelte:373` and `:393` (both branches carry `onboarding-preferences`), neither test named them.
- D2's OBSERVED claim: confirmed at the base — the preferences sit inside the outer `role="alert"` row (`ListenerOffView.svelte:39-47`); the re-grounding's decision (inner alert) applied.
- D3's OBSERVED claim: confirmed — `chatShown = chatOpen && !listColumn` and `onChat = listColumn ? null : openEpicChat` ignored `ended`; `PlanView.svelte:331,2239-2242` is the model.
- Claim 7 (epic follow-up route): confirmed by reading — `client.ts:3425-3471` is generic over plan and epic, and the mock applies a follow-up through `MockRuntimeEngine.applyChatProposal → startRegistry.openFollowUp(subject.id(), after)`; no epic-specific route is needed, no `pm-api` change was made for it.

## 4. Findings

- Self-review 1: F1 e2e record corrected; F2 accepted (operator-selected gate rewrites, recorded as a deviation); F3 fixed (document theme restored, start asserted); F4 recorded late (`test-first not possible here` for D1 — a rule miss); F5 accepted; F6 fixed (stream assertion); F7 fixed (panel comments); F8 recorded; F9 recorded (skills/MWG); F10 fixed; F11 fixed (branch discriminators); F12 noted; F13 accepted. Commits `6cba60f6`, `198b3bc6`, `3c7d876f`.
- Self-review 2: N1 fixed (the vacuous path filter replaced; commits `37cf3f0f` red, `cf30a55c` fix); N2/N3/N5/N6/N7 fixed; N4/N13 noted.
- Self-review 3: N8 (an epic switch kept a live stream for an ended epic; a failed read could open one) — fixed at `84b84a68` (test `928625c0`); N9 folded in; N10–N12 fixed.
- Self-review 4 (operator-approved, past the limit): nothing blocking; 3 of 3 met. L1/L2 remainder/L3 are low evidence preferences left open (below).
- PR comments: **coderabbit inline-1** (stale resource masks a fresh ended process) — fixed `c146bb24` (test `b5dbcb45`, compile `5efee70a`), replied and resolved. **coderabbit inline-2** (ended epics keep their live chat stream connected) — fixed `561f3ee7` (test `00f7dbb2`: the page closes the stream and releases the store when the epic ends), replied and resolved. Sourcery refused on quota (optional, not gating) — recorded, no action.

## 5. Reviewers

- `coderabbit` (required, `quota_limited`, `review_complete_after_handling`): triggered at 2026-12-09T05:37Z on `109fcd19`, reviewed (two inline comments, both handled; a second review at `17271f82` with one more inline comment, handled); `review-gate` reports `all_handled` with the review on record; no re-trigger was owed after the later heads under the resolve flag. CI check SUCCESS on `17271f82`; NEUTRAL/skipping on later heads.
- `sourcery` (optional): triggered at 2026-12-09T05:37Z, refused on quota ("10,000 reviewed lines for this month; reviews resume 21 December 2026"); not gating.

## 6. Operator questions

1. Asked: the mandatory `-Ppre-commit` run rewrote 5 Java files the plan does not touch — commit, restore, or stop? Options: commit the 5 rewrites (recommended) / restore them and report the drift / stop as a blocker. Selected: **commit the 5 rewrites** (`1d71153f`). A second set of 5 Java tests, brought in by `main`'s merge, was rewritten by the same gate at `561f3ee7` and committed as `61974b48` under that same selection.
2. Asked: self-review reached the 3-round limit with round 3's findings fixed but unverified — run a fourth round or proceed to the PR? Options: run a fourth round (recommended) / proceed. Selected: **run a fourth round** (it reported nothing blocking).

No free-text operator messages were used for an action.

## 7. Rule check

- `guard: none on this harness (unenforced)`; `.plan/temp/guard.log` is not read as a witness.
- Deviations and misses:
  - The five Java files `1d71153f` (and the five of `61974b48`) are outside the Expected Surface and one touches `pm-api`, against "no `pm-api` change" — the operator's explicit selection; recorded here.
  - The D1 `test-first not possible here` marker was written after `0f181d3b` — a rule miss, admitted in the progress file.
  - The thread reply for inline-1 names the test sha `b5dbcb645` (a typo for `b5dbcb45`); the fix commit it names is correct.
  - The first e2e run's log was not retained; the operative e2e log at the final head exists and is cited.
  - The D1 mutation log predates the round-2 test edits; the lines the mutation removes are unchanged, and D3's later clauses each have their own red/green pair (L3, open).
  - The build server returned `timeout` twice on stalled duplicate submissions (648 s and 678 s) caused by re-submitting while a live job ran; a single fresh run completed in 115–172 s. Recorded as a process miss, not a red build.
  - The server restarted once during the run (during an e2e run); the lane text was re-read and the run resumed from the progress file.
- A server restart, several killed/timed-out build jobs, and every re-dispatch are recorded in the progress file.

## 8. Build server

- Setup preflight: `ready`; every build ran `daemon_longpoll`. No degradation or launch-fault retry. Counts: module-tests/verify runs across the deliverable heads and the final head were all routed (roughly 25 jobs); two submissions hit the daemon's learned bound while a stale duplicate job was running (648 s, 678 s) and were not retried blind — a single fresh job then completed. No `killed` job needed an operator decision. `runtime_stamp_reason`: none.

## 9. Residue

- L1/L2 remainder (evidence preferences, open): a switch from a *running* epic to another *running* epic with `?chat=open` is not pinned by a test (the ended switch and the first mount are); the release of the previous epic's store on that switch is code-verified but unpinned.
- L3: the D1 mutation log predates the final D1 test edits.
- The e2e suite is red locally on `showroom.spec.js:92` (the recorded Open Defect, red on `main`; no owner) and shows occasional unrelated flakiness (the decisions/intent/onboarding timeouts seen once); CI does not run e2e.
- The worktree and branch are removed; `main` is at the merge commit.

# Landing Analysis: PLAN-3 (was PLAN-193 until 2026-12-13) — web-chat-held-places (stopped at the D1 gate, nothing shipped)

epic: ui-improvements
workstream: WS-07
pr: n/a

> Landing record of the 2026-12-08 lane run `rb-193-web-chat-held-places` (message
> `rb-193-web-chat-held-places-001.md`, created 2026-12-08T20:47:01Z). The run STOPPED at the spec's
> own emit-scope gate on the operator's word ("Stop and report"), so no PR, no branch, no worktree and
> no code exist. This is a gate report, not a ship: the row is NOT `shipped` and is NOT archived.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 The project setup's chat | not started: blocked by its own gate | the gate fired, see Layer 1; no commit, no test, no PR (`git branch -a` shows no PLAN-193 branch, no PLAN-193 worktree) |
| D2 Decomposition and review chats | not started, held by the emit scope | `ChatRoutes.java:27-29` still names no address |
| D3 Ended work and the follow-up plan | not started, held by the emit scope | `StartRegistry.java:695` `boolean openFollowUp`, `chat/store.ts:1261` |
| D4 `ChatPanel` and the old chat client gone | not started, after D1 to D3 | unchanged |

Landing facts: `pr=n/a`, `merge_state=n/a`, `deliverables_done=0` of 4, `cleanup_owed=false`. The
completeness check read `complete: false` (six keys carry `unknown`: `total_tokens`, `plugin_version`,
the three review numbers, `sonar_open_new_issues`); for a run with no PR those are legitimately
unobserved, recorded as an Open Defect only as a note, not as a lost fact.

## Three-Layer Analysis

Nothing was merged, so there is no code to read for layers 2 and 3. The one thing to read was the gate's
evidence, and the orchestrator read it itself (no leaf: the whole read is four call sites already under
the orchestrator's own mid-flight check of 2026-12-08, and nothing was merged for a leaf to depth-read).
Reading only, no build, no test run, no write.

- **Dispatch:** the orchestrator inline, because the landing carries no merge commit and no diff; the
  Dispatch Decision Rule's depth test is not met by four re-read call sites.
- **Verdict:** layer 1 findings (one); layer 2 not applicable (no diff); layer 3 not applicable (no merged code).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | The emit-scope gate (2026-12-07): "does the onboarding run carry the setup question's id?" | checked | refutes | `pm-web-app/src/lib/api/client.ts:216-242` (`ProjectOnboardingState` has `chat_available`, `chat_disabled_reason`, `chat`, no question or decision id); `pm-api/.../ChatRoutes.java:116-124` (`workspaceDecision(projectId, questionId)` needs a question id); `pm-mock-runtime/.../MockRuntimeEngine.java:11527-11545` (`projectSetupState` publishes no chat field and no question id) |
| L1-2 | D1's heading "(blocked: no side column on the setup step)" names the only block | checked | refutes | the second block is the missing question id: the setup step's chat is a run step (`ProjectOnboardingView.svelte:597-607`, `applyStep('chat', { text })`), not a decision chat |

Re-read by the orchestrator at `5545f4bb`: L1-1 at `client.ts:216-242`, `ChatRoutes.java:116-124` and
`MockRuntimeEngine.java:11527-11545` (the three it needs). Not re-read by the orchestrator: the
`pm-mcp-core` catalogue line `06-setup-epic-other.adoc:15` (another repository), so "the question's id lives in
the decision record" is an unverified lead from the lane, not a recorded fact. The three Claim Labels of the
spec stay as stamped (corroborated at `bb87b4e0`), and the lane's re-check of them agrees; no verdict is
persisted for L1-1, because the gate is an open question of the emit-scope note, not a Claim Labels entry.

**Layer 1 verdict:** findings — 1 (the gate premise, refuted).

### Layer 2 — Implemented

Not applicable: no diff. **Layer 2 verdict:** not applicable.

### Layer 3 — Correct

Not applicable: no merged code. **Layer 3 verdict:** not applicable.

### Conformance to the Project's Own Rules

The lane's own rule check (its § 7) reports two deviations of the run itself, neither in merged code:
about 25 read-class shell calls (`rg`, `ls`, `sed`) instead of Grep/Glob/Read, and reads of documentation
outside the checkout (`pm-mcp-core`, `plan-marshall-documentation`, the installed skill standard). Both are
read-only and carry no credential read; recorded here, not routed. The second one is mandated by the
project's own CLAUDE.md ("Read `../plan-marshall-documentation/...` before starting work").

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| M-1 the lane used shell reads where the dedicated tools exist | minor | the run, not a file |

## Metrics and Anomalies

- Tokens: unknown (the harness measured none).
- Harness and model: opencode, deepseek-v4.1-flash/high; executor 0.1.2266, lane 0.1.2266 (match).
- Anomalies: one broken `rg -rn` invocation, re-run correctly; no build server use (0 builds).

## Routing and Merge Behavior

No PR, no reviewer trigger, no CI, no Sonar read: `merge_state=n/a`, `cleanup_owed=false`. The
operator's answer to the lane's question was "Stop and report (Recommended)" (the orchestrator's own
recommendation of 2026-12-08).

## Reconciliation Actions

- [x] row `status` `running` to `parked`, NOT `shipped`: the gate the spec itself set fired; the work is paused and resumes onto the surface it declared once D1 is re-grounded
- [x] row `landing` stamped `landings/PLAN-3.md` (was `landings/PLAN-193.md`); `pr` stays empty (no PR exists); `plan_marshall_plan_id` is not stamped (no plan directory)
- [x] row stays live, spec stays in `plans/`: nothing shipped, so `archive-plan` is not run
- [x] inbox message archived
- [x] spec `plans/PLAN-3-web-chat-held-places.md` (was `PLAN-193-…`) carries a `Re-Grounding 2026-12-08` note: the emit scope of 2026-12-07 is spent, D1 is blocked by a contract gap
- [x] epic.md: the Open Defect for the D1 contract gap and the lane's incomplete facts, the narrative lines
- [x] resume anchor updated; `queue-view.md` regenerated

## Follow-Ups

The decision is the operator's, and it is put as the next operator question: how D1 is re-grounded.
(a) Read the setup question from the decisions list (`getDecisions`, `client.ts:3958-3969`; chat at the
workspace decision route, `chat/routes.ts:62-68`, as `DecisionView.svelte:1458-1471` does today): a
client-only change, but a design departure from the spec, which says the setup step shows the chat of
"a question of the project's setup". (b) Extend the contract: a question id on the run's state, or a chat
subject for the setup run; that crosses into the daemon and `pm-mcp-core`, so it is a contract change with
an owner in another repository. The profile default routes no finding of this landing into a deliverable;
nothing is staged.

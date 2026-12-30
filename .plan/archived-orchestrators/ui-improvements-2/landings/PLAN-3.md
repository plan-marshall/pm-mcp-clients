# Landing Analysis: PLAN-3 — One Chat Everywhere: Review, Decomposition, Ended Work, and the End of `ChatPanel`

epic: ui-improvements-2
workstream: WS-01
pr: #1040, merged as `f1ad6ba00` on 2026-12-29T21:14:32Z

> Written on 2026-12-29 from the message `rb-3-web-chat-held-places-001`. The record of the first run (2026-12-08, stopped at its gate) stands below, unchanged.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1 The chat of a review | shipped as specified | addresses `chat/routes.ts:52-66`; column inside the dialog `FindingsReviewModal.svelte:842-861`; _Accept_ `:420-430`; unit tests, browser test at 1440 and 390 px |
| 2 The chat of the decomposition | shipped as specified | `EpicDecompositionView.svelte:94-129` on `WizardPage`; `StartView.svelte:495-535` |
| 3 The chat of ended work beside it | shipped as specified | `PlanView.svelte:2734-2749`, `EpicView.svelte:993-1019`; the live store is released at `:160-174` |
| 4 `ChatPanel` goes | shipped as specified | no `ChatPanel` in `pm-web-app` or `pm-web-e2e`; the chat methods of `api/client.ts` and three texts are gone |

Added without a plan, explained by the reviews: `chat/appliedWatch.ts`, `chat/focus.ts`, `display/cutFreshness.ts`, `lib/test/endedChat.ts`; the mock applies an item's proposal to its disposition.

## Three-Layer Analysis

- **Dispatch:** one read-only leaf; reason: 51 files, 5200 changed lines. By reading, no build, no test run, no write.
- **Re-read by the orchestrator at `f1ad6ba00`:** L3-1 to L3-5, L2-1 and L1-1. The others are the leaf's reading.
- **Verdict:** layer 1 findings; layer 2 findings; layer 3 findings. No blocker, no major.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | `chat.adoc:168`: the mark `changed in the chat` stays until the review or the draft is committed, on every device | checked | refutes | `FindingsReviewModal.svelte:177-178`, reset at `:278`; draft rows have none. The wire has no member for it |
| L1-2 | the spec: `components-chat.adoc` leaves out `acceptLabel` and `rejectLabel` | checked | refutes | they stood there already (`:58`) |
| L1-3 | hypothesis: an accepted proposal changes the item or the draft in the mock | checked | refutes | true for the draft, false for the item; the mock got it with this plan |
| L1-4 | hypothesis: about 45 files | checked | refutes | 51 |

**Layer 1 verdict:** findings — 4

### Layer 2 — Implemented

| Finding | Severity | Evidence |
|---------|----------|----------|
| L2-1 Replies that arrive while a chat is hidden are not counted on its act (`chat.adoc:72`). Review: `FindingsReviewModal` never calls `setVisible`; the landing does not name it. Draft: the store is held and told (`EpicDecompositionView.svelte:124`, `StartView.svelte:321`), only the figure is missing at the act | minor | as named |
| L2-2 `proposalAcceptLabel` and `proposalRejectLabel` have no caller | polish | `Chat.svelte:34,36,58,59,762,763` |

Unborne claim of the lane: "equal revisions by the read that started last" holds for `EpicDecompositionView` only (L3-2). The reason given in the thread for the missing figure ("holds no chat store while hidden") stopped being true with a later commit of the same pull request.

**Layer 2 verdict:** findings — 2

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 A re-read of the review has no order against an act | `EpicView.svelte:987-990`, `:826-835` | _Accept_ in the chat, then _Keep_ or _Drop_ before the read answers | the decided item shows open until the next read; the server is right | minor |
| L3-2 Cuts of equal revision are not ordered between a read and an act | `StartView.svelte:1283-1296`, `EpicDecompositionView.svelte:276-286` | _Accept_ in the chat, an instruction at once, the first read answers last; the mock does not raise the revision for an instruction | the page shows the cut from before the instruction, _Agree_ commits the server's. `StartView.test.ts:991` uses `revision + 2` and cannot show it | minor |
| L3-3 `instructDecomposition` has no guard for the entry | `StartView.svelte:1303-1339` | an instruction to entry A, entry B opened before the answer | A's cut and read-back stand in B | minor |
| L3-4 Hiding the chat of the start does not return the focus | `StartView.svelte:558-562` | hiding on a wide window | the focus falls to the page | minor |
| L3-5 A proposal that was already open is announced as new | `Chat.svelte:577-598` | another item of the review is chosen | a wrong announcement for a screen reader | minor |
| L3-6 The mock against the contract | `MockRuntimeEngine.java:1210-1224`, `ChatScripts.java` | a chat change to a draft sends no `epic.decomposition_changed`; the third reply of every chat of an epic proposes a draft change, in a review too; `watch` without a trigger | no test can notice a second client that does not follow | minor |
| L3-7 Smaller ones: a useless read of `/plans/{item id}` before each accept (`chat/store.ts:383-391,1455`); a failed read after _Accept_ replaces the page with its chat (`EpicDecompositionView.svelte:290-294`); the error of an overtaken read stays (`StartView.svelte:1297-1300`); the notice of a failed re-read lies under the chat at 390 px | as named | — | — | polish |

"No reachable path lets two holders of one key meet" was attacked and not refuted: six callers of `chatStoreFor`, one view at a time. Nothing enforces it.

**Layer 3 not shown by reading:** where the chips of the mock's first reply lead from a review's or a draft's chat (a plan chip may open behind the dialog).

**Layer 3 verdict:** findings — 7

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| AGENTS.md § Git Workflow | the commit trailer | deviates | none; the operator's session instructions of that run forbid attribution lines, and they win |
| AGENTS.md § Web Standards | no timer wait, stores as the state model, texts through a text sink | conforms | read by the leaf in the changed files |

## Minors kept here (no deliverable)

None: every finding above went to `ui-improvements-3`, because this epic closes.

## Metrics and Anomalies

- Tokens: unknown (the harness measured none), the one key `landing-check` reports as missing. No Open Defect: nothing can supply it later.
- Duration: start about 12:20 local, merge 22:14 local, of which about two hours waiting for PLAN-UI3-5.
- Anomalies: five rounds of CodeRabbit, each on a race in code written for the round before; the lane then changed the design (the host holds the chat's store). One build timed out under a load of 47.

## Routing and Merge Behavior

- Review: CodeRabbit five reviews, Sourcery refused the size. `review-gate` read again on 2026-12-29 after the merge: 0 unresolved threads, 2 findings in review bodies (`outside-diff-1`, `additional-1`); both have a disposition in the lane's progress file. The landing's 26 is the lane's own count and includes the inline comments. Not a false claim.
- Two heads no reviewer saw: `c56895481` and the merge of `main` `8776fea91`. One review is enough by the operator's rule.
- CI/merge: all checks green at `8776fea91`; merged through the queue; no conflict in four merges of `main`.
- Sonar: the lane read 0 at the final head; read again now `undecidable` (the branch is gone); the check of SonarCloud passed.
- Halt-answer provenance: none.

## Reconciliation Actions

- [x] row to `shipped`; `pr`, `landing`, `plan_marshall_plan_id` stamped
- [x] the watch on PLAN-UI3-5 retired, the narrative reconciled
- [x] message `ui-improvements-2-orchestrator-008` to `ui-improvements-3`
- [x] row, spec and charter archived; the view regenerated

## Follow-Ups

By the profile `default`; all proposed to the session of `ui-improvements-3`, which decides: L1-1, L2-1 (review), L2-2, L3-1, L3-5 and the rest of the review to PLAN-UI3-9; L2-1 (draft), L3-2, L3-3 to PLAN-UI3-11; L3-4 to PLAN-UI3-7; L3-6 to PLAN-UI3-25 and PLAN-UI3-9. The two asks to core stay unfiled until the operator says so.

---

# The first run, 2026-12-08

## Landing Analysis: PLAN-3 (was PLAN-193 until 2026-12-13) — web-chat-held-places (stopped at the D1 gate, nothing shipped)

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

# Landing Analysis: PLAN-212 — The Mock's Epic Cancel Rows and Holds

epic: ui-improvements
workstream: WS-01
pr: #696 (merge commit `9033895d`, parent `803f1178`)

> Landing record for PLAN-212 `mock-epic-cancel-rows-and-holds`, a runbook-lane plan (sender `rb-212-mock-epic-cancel-rows-and-holds`, message `…-001.md`, created 2026-12-03T16:04:52Z). Written after the message was checked against git and the merged tree (the message is a lead, never a fact). Three files, exactly the spec's Expected Surface (`MockRuntimeEngine.java`, `ControlScenarioTest.java`, `MockRuntimeEngineTest.java`; +233/−24). A level-3 read-only leaf read the diff in three layers.
> **The headline: the lane's own grade is right: `deliverables_done=3` of 3. The test-first history is real (the red commits `aa1c4ac4`, `ffe8ed4d`, `bf4dc15a`, `00127012` precede the fixes `cf91cc1f`, `53a39661`, `7b9fb651`, `4dbd53b2`). No blocker, no major. Two minor residues (an epic cancel relabels a plan that ended by a non-cancel `scope.ended` as `cancelled`; the `scopeOf` change reaches every `hold.*` event, beyond the spec) and one gap against the spec's Objective (a non-null epic resource with zero rows still answers 200 `not_started`).**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 — ended plan's non-ended epic row becomes `cancelled`, no second `plan.cancelled` | met | `cancelEpicPlans` `MockRuntimeEngine.java:6461-6464`; `ControlScenarioTest$Epic#cancelBringsEndedPlanRowToCancelledWithoutSecondEvent` asserts 7 rows, 1 shipped, 6 cancelled, exactly one `plan.cancelled` (stronger than the Done-when's "not live" set, after a CodeRabbit thread); `cancelWithPlans` has no diff hunk |
| D2 — `hold.cleared` announced on plan and epic cancel | met | `handlePlanAction` collects `published` (`:6370-6371`), `cancelEpicPlans` calls `clearHoldsOf` (`:6465`, `:6475`), `removeHolds` is deleted (no grep hit); the broadcast runs after the `controlLock` block; tests `Holds#planCancelClearsHoldAndAnnouncesIt`, `Epic#epicCancelAnnouncesHoldCleared`, `Epic#epicCancelClearsHoldLeftOnAlreadyEndedPlan` |
| D3 — `next` refused on an epic with no row | met | `buildEpicActions` `:6100-6101` disables with "the epic lists no row"; `startNextEpicPlan` `:6524` throws instead of returning `{}`; `MockRuntimeEngineTest#nextOnControlEpicWithoutResourceIsRefused` asserts the disabled action, the 409 `act_not_available` and the equal reason |

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. The lane's 3/3 is correct.

### Layer 2 — Implemented
- The touched files are exactly the three of the Expected Surface. Nothing weakened or deleted; no allowlist or regex touched. 5 tests added, plus a `drainPlanEvents` sentinel helper (timeout-guarded, no sleeps).
- `scopeOf` (`:2827-2834`) is a change outside the spec's stated surface: the `hold.*` payloads carry only `subject_id` and `subject_kind`, so the plan-stream tests could not pass without it. It re-scopes every `hold.*` event (`endPlanByHold`, `releaseHold`, `retryHold` and scenario-seeded ones as well).

### Layer 3 — Correct
- L3-1 (minor): a plan that ended by a `scope.ended` event with a non-cancel outcome is relabelled `cancelled` by an epic cancel (`planEnded` true via `planActivities`, row set at `:6463`; `recordEndedWork` keeps the outcome only in `startRegistry`). The lane's hypothesis checked the status, not the outcome. Mock-only and obscure.
- L3-2 (minor): `scopeOf` has no test for the `epic`, `entry` and unknown `subject_kind` branches. The runtime-wide stream still receives every event and no epic-kind hold is seeded in the scenarios, so the PR text's "reach the epic stream" holds only for a future epic-kind hold.
- L3-3 (nit): the order differs between paths (`plan.cancelled` then `hold.cleared` on cancel; `hold.cleared` first in `endPlanByHold` `:6803`). Harmless.
- L3-4 (nit): the `IllegalStateException` at `:6524` is unreachable (the 409 branch runs first in the same `controlLock`), untested.
- Gap against the Objective: a non-null `EpicResource` with zero rows still answers 200 `not_started` (the spec's D3 names `controlEpics.get(epicId) == null`; the Objective says "starts a row, names why none starts, or is refused"). Declined in the lane's review threads; the leaf judged the decline defensible; carried here.
- Checked and fine: the locking (`clearHoldsOf` mutates `controlHolds` only inside `synchronized(controlLock)`, the broadcast follows the release); the already-ended plan's holds; an epic without a resource (`epicPlanIds`, `rowEnded` tolerate null).
- The declined threads are right: epic-subject holds on epic cancel and the `subject_kind` match in `clearHoldsOf` (latent, no epic-kind hold exists), the per-subject ordering queue, `/mock/broadcast` access control (a loopback test-control surface). Fixed and correct: `J0rM` (already-ended holds), `J0sB` (reason pin), `NoeJ` (exact counts).

### Conformance to the Project's Own Rules
- `guard: none` on this harness (`antigravity`); skills named by artefact only.
- The mailbox read was refused (`invalid_target_plan`, digit-leading id): the standing defect, now the sixth lane. The probe with the `rb-` id returned `no_mailbox`.
- The merge commit and the 9 branch commits carry `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer. The squash body holds a CodeRabbit "release notes" HTML-comment block (noise, not a footer).
- The landing-time `runbook_lane resolve` returned `build_command_unresolvable` on `main` (framework/config issue; the stamp came from `platform_runtime runtime-info`).

## Declaration Currency

- `epic.md`, Open Defect "PLAN-183 landed": L3-1 (MAJOR), the missing `hold.cleared` and the empty-200 `next` are closed by PLAN-212 (marked in place). The other PLAN-183 minors (L3-4 to L3-7, the untested capacity branch) and the empty-rows case stay open.
- No staged plan names `removeHolds`, `cancelEpicPlans`, `hold.cleared` or the epic `next` route. Line anchors in `MockRuntimeEngine.java` for PLAN-204, 213, 214 and 140 drift by +8 to +40 after `:2824`; each plan re-reads its anchors at start (verify-first); no edit.

## Metrics and Anomalies

- `total_tokens`, `model`, `effort` are `unknown` (harness `antigravity`).
- `sonar_open_new_issues=0`, `gate_status=OK`, 90.0% new coverage at `848ae4de`. CodeRabbit reviewed `4dbd53b2` (clean) and `3a83169e` (two threads handled), skipped `848ae4de` by `review_complete_after_handling`; Sourcery refused on quota twice and reviewed twice.
- PR #693 (the first attempt) was closed unmerged after a CodeRabbit quota refusal and silence (the lane's rule); #696 carried the work.

## Routing and Merge Behavior

Merged through the queue as #696 at `9033895d` after the final head `848ae4de`.

## Reconciliation Actions

- [x] queue `PLAN-212` → shipped, row stamped (`pr` 696, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the residue above; PLAN-183 entry marked
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): one small mock plan (only `ControlScenarioTest` and `MockRuntimeEngineTest` plus `MockRuntimeEngine`): refuse or explain the non-null resource with zero rows; record the outcome of a `scope.ended` plan as its row status on epic cancel; a `scopeOf` test for the `epic`, `entry` and unknown kinds. The epic-subject hold clearing and the `subject_kind` match stay latent until an epic-kind hold is seeded.

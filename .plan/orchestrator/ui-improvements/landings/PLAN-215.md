# Landing Analysis: PLAN-215 — Keep leaves the decomposition views, a removal is read back

epic: ui-improvements
workstream: WS-03
pr: #772 (merge commit `b6d150c30e9c0ff9a026c1c89156b3241832ba0d`, merged 2026-12-08T17:58:07Z, 18 files, +772 −171; PR #769 of the same branch was closed unmerged by the reviewer-quota policy)

> Landing record for one shipped plan. Runbook lane (sender `rb-215-web-decomposition-keep-and-read-back`, message `-001.md`, created 2026-12-08T18:00:30Z, drained in the round "analyze, land and emit" of 2026-12-08). Verified against the PR through `gh pr view`, the review gate through `runbook_lane review-gate` (`merge_allowed: true`, `all_handled`, 0 threads), `gh run` on `main`, the Sonar REST client, and the merged tree through `git show b6d150c3:` and the parent `abafe0b7`. One read-only leaf read the diff against the spec; the orchestrator re-read the load-bearing point (the epic-switch test, L2-1) at both trees. The lane's logs, progress file, build logs and the 32 browser screenshots were not opened (the screenshots are not in the repository).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D0 the act Keep posts is settled | met | the Amendment of 2026-11-30 settles it (Keep leaves both web views); no route carries it (`client.ts` has `/check`, `/instruct`, `/commit`); the daemon's route list lies outside the repository and rests on the spec's stamped claim |
| D1 the duplicate act keys retire | met | `decomposition.keep` and `start.decomposition.keep` are in `RETIRED_ACT_KEYS` (`catalogue.test.ts:43-44`); the `onKeep` prop and the `plan-keep-*` control are gone from `EpicDecompositionView`, `DecompositionReviewView` and `StartView`; no `plan-keep` outside the "no Keep" assertions (`EpicDecompositionView.test.ts:819,826`, `StartView.test.ts:729,736`, `DecompositionReviewView.test.ts:106,131`); both keys are removed in en and de; `operator.start.decomposition.keep` stays (the terminal's `k`) |
| D2 epic switch | met for the banner and the dialog; **the error, read-back and load-error resets are untested** (L2-1) | `resetForSwitch` (`EpicDecompositionView.svelte:77-90`) is called from the epic effect (`:62`, `:68`); the late-answer guards in `submitInstruct`, `acceptReadBack` and `agree` compare the epic id captured before the await with the current one (right token); test `:516` fails on the old code |
| D2 removal read-back | met | one `changedPlan`/`planOf` in `decompositionDiff.ts:62`/`:24`, used by both views, the first-plan fallback is gone; an edit that removes the plan shows `after: null`; the wizard read-back with `after: null` is at `DecompositionReviewView.svelte:113-155`, and a removal offers no Instruct again (`:141-150`; the lane's anchor `:144` is off by about three lines) |
| D2 browser check | not shown | 32 screenshots under `.plan/temp/playwright-mcp/`, not in the repository; the lane's word |
| D3 four assertions, stale key, e2e | met | the four assertions read `plan-status-<id>` (`DecompositionReviewView.test.ts:115`, `EpicDecompositionView.test.ts:742,804`, `StartView.test.ts:869`; the mutation runs are the lane's word); `operator.start.decomposition.drop` is gone outside `.plan/`; `decomposition.spec.js` holds no `page.route` (the scenario hypothesis was refuted: the only decomposition fixture is `running-work#active`, whose plan counts another spec asserts) |
| Constraints | met | no `{@html}`/`innerHTML`, no timer wait, catalogue keys changed in en and de, no Mockito; one file outside the Expected Surface, `pm-api/.../DecompositionCatalogueTest.java` (its required-key list names the removed `decomposition.keep`; justified); no `pm-operator` change |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (18 files) with a seven-question list; the orchestrator re-read `EpicDecompositionView.test.ts:505-585` at the merged tree and the parent's `load`, effect and template (`abafe0b7:…/EpicDecompositionView.svelte:40-106, 337-377`).
- **Verdict:** layers 1 and 3 sound. Layer 2: **no blocker**, **one major by rule R22 (a test that cannot fail)**, nine minors kept here. CI of the PR was green on every head; Sonar gate of `main` `OK`.

### Layer 1 — Specified

- **L1-1 (info):** the spec's "old values against none" (a removal) is read by the lane as "old values only": the Epic view omits the `+` side on a removal (`EpicDecompositionView.svelte:481-483`, asserted by `EpicDecompositionView.test.ts:~355`); the PR text says "shown against none". A deliberate reading, not a defect.
- **L1-2 (info):** the Standing Constraint "`pm-api` stays untouched" conflicts literally with the surface listing the `pm-api` message files; the PR names the tension.

### Layer 2 — Implemented

- **L2-1 (major, rule R22: a test that cannot fail; re-read by the orchestrator, confidence 85):** `shows neither the previous cut, its banner nor its error after a switch` (`EpicDecompositionView.test.ts:561`) passes on the parent. The parent's route-switch effect already calls `load(true)` (`abafe0b7:…svelte:55-61`), which sets `isLoading` and hides the whole body behind `{#if isLoading}` (`:337`); the test never releases the new epic's resource read, so it asserts only what the skeleton hides, on both trees. Taking `errorMessage = null`, `readBack = null` or `loadError = null` out of `resetForSwitch` breaks no test, so the Done-when "banner and error not shown, fails on a revert" holds only for the banner and the dialog (test `:516`, which does release the new read). The defect the resets fix is real: on the parent the previous epic's action error survives into the new epic's cut once its read lands. The PR cites one failing line (1429) for two tests. Folded into PLAN-243 as deliverable 5.
- **L2-2 (minor, a false design sentence, now more exposed):** `doc/design/shared/starting-work.adoc:206` says Discard goes "back to the review, the plan as it was". `StartView.discardReadBack` (`~:976`) only nulls the read-back and reloads a cut the server already holds instructed (the mock's `setDecomposition` persists it, `MockRuntimeEngine.java:5054-5100`); the Epic view's Discard only nulls the read-back (`EpicDecompositionView.svelte:273-275`). Pre-existing, but before this PR a null-plan wizard instruction had no read-back and no Discard; now add, rewrite and removal show one. The lane referred it to the epic (a rollback needs a daemon route; a `pm-api` change was forbidden). The sentence correction is folded into PLAN-243 deliverable 5; **the rollback itself is a product question for the operator** (see Residue).
- **L2-3 (minor):** `shows no plan rows when the instruction's answer equals the cut` (`:362`) passes on the parent too; the lane says it is a guard only. The `getEpicResource` once-count assertion also passes on the parent and cites no mutation run.
- **L2-4 (minor):** `resetForSwitch` does not reset `busy`: while the previous epic's request is pending the new epic's Agree and Send stay disabled (`:77-90`). Folded into deliverable 5.
- **L2-5 (minor, pre-existing):** the `!epicId` branch does not bump `loadGeneration` (`:59-64`); a late first-load answer could install a cut once the epic is cleared. Hard to reach.
- **L2-6 (minor):** `readBackPlan` (`:306-316`) reads `instructPlanId` live: clicking Add or Draft again while a read-back shows changes its plan; the footer buttons stay enabled behind the read-back (`:499-509`). The parent did the same.
- **L2-7 (minor):** `changedPlan` names one plan: a rewrite that changes or removes several is read back for the first removal only, and a removal hides a concurrent change (`decompositionDiff.ts:62-86`; a test encodes "prefers a removal").
- **L2-8 (minor):** the wizard sets a read-back for an edit even when the answer equals the cut (`StartView.svelte` `instructDecomposition`, `~:939-966`); the Epic view shows none. The wizard has no epic-switch guard (not required).
- **L2-9 (minor):** PR body and legacy syntax: the mock-cannot-remove note, the skills line and `sonar_open_new_issues` are missing from the PR body (the landing message carries them: `sonar_open_new_issues=0`); `DecompositionReviewView.svelte` stays in legacy `export let`/`$:` and the Epic view keeps `<svelte:fragment slot>` (pre-existing); `prettier --check` is not shown (`test:ci` does not run `format:check`).
- Not shown by reading: every unit test and the e2e, the mutation runs, the browser screenshots, `-Pcoverage`.

### Layer 3 — Correct

- A removal is read back from the old cut and never from the first plan; an epic switch clears the previous epic's committed banner and dialog and drops a late instruct, accept or agree answer of the previous epic (the three guards use the right token; an A→B→A round trip lets A's late answer land, which is harmless: same epic, same project).
- **CI of `main` at `b6d150c3` is RED, not by this plan.** `Maven Build` (run `48124568616`): `build (25)` failed, `build (27)` was cancelled; the one failing test is `EpicViewFullScreenTest.shouldOpenTheHold:259` in `pm-operator` ("relay-cursor-order holds: an integrity pause"), 1 of 3211. The plan changes no `pm-operator` file, the previous `main` run (`abafe0b7`) is green, and the test is a TUI test with fixed 40 ms waits (`ControlFixture.delay`). It is the same class that flaked once in the PLAN-245 landing (`shouldJumpToProject`, `landings/PLAN-245.md` Metrics): a flake lead with two observations in two methods. The Sonar gate of `main` is `OK` and its analyses are `SUCCESS`.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| ZERO Sonar | conforms | `sonar_open_new_issues=0` (the lane); gate of `main` `OK` |
| catalogue text in en and de | conforms | `start.decomposition.after` New/Neu; both Keep keys removed in both languages |
| web rules (no `innerHTML`, no timer wait) | conforms | grep of the changed files (leaf) |
| tests fail on the old code | one violation (L2-1), two guards (L2-3) | see above |
| persona and domain skills loaded | conforms | `svelte-core-bestpractices` and `modern-web-guidance` added on the standing rule; no guide credited |

## Metrics and Anomalies

- Lane: harness `opencode`, model `deepseek-v4.1-flash/high`, effort high, executor 0.1.2248 (match), `total_tokens` and `plugin_version` unknown; `deliverables_done` 4 of 4.
- Self-review: four rounds (the fourth on the operator's selection), final state `clear`. CodeRabbit: refused on quota on four triggers, PR #769 closed unmerged and #772 opened, then reviewed `21a6b6ea` (`reviewed`, 5 findings: one withdrawn, three fixed, one declined with a stated reason and referred to the epic: Discard on add). Sourcery refused on quota until 2026-12-21 (optional). The merge queue dequeued the PR once; the operator chose re-enqueue and it merged.
- The lane's own rule breaks (shell `grep`/`tail`/`ls`/`find`/`rm` instead of the file tools, reported by the lane): no consequence for the diff. One full `verify` hit its bound while another plan's build held the slot and was resubmitted.
- Environment: `showroom.spec.js` "opens the start entry's refinement chat" fails in the e2e suite on this machine and on `origin/main` (the stale `showroom.spec.js:88` selector of the Open Defects, now with a base run `maven-2026-12-08-090613.log`).

## Residue (carried)

- **Folded into PLAN-243** (staged web residue plan, now five deliverables): deliverable 5 carries L2-1 (the epic-switch test that can fail), L2-4 (`busy` on a switch) and the false design sentence of L2-2.
- **For the operator** (rated below the threshold): Discard on a read-back does not reverse a server-held instruction (L2-2); fixing it needs a daemon route or a client-side undo.
- **Open Defect (flake lead, no owner):** `EpicViewFullScreenTest` fails intermittently on `main` CI (`shouldJumpToProject` once, `shouldOpenTheHold` once); it made `main` red at `b6d150c3`.
- Minors L2-3, L2-5 to L2-9 stay in this record (rule R22).

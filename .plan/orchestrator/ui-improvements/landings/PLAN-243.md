# Landing Analysis: PLAN-243 — web-landing-residue (shipped, 5 of 6 deliverables met, no self-review)

epic: ui-improvements
workstream: WS-03
pr: #780 (merged 2026-12-09T01:08:55Z by the queue, merge commit `7727bd72`)

> Landing record of the 2026-12-08 lane run `rb-243-web-landing-residue` (message
> `rb-243-web-landing-residue-001.md`, created 2026-12-09T01:10:29Z). The run reported
> `self-review:not-run`: no code-review round read the diff before the pull request, so the layer-3 read
> below is the first adversarial read of this code.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 overview keeps its rows | done; two premises refuted and dropped | `OverviewView.svelte:447-512`; four `OverviewView.test.ts` tests that fail on a revert; the double availability load (`WorkControlPanel` has `load()` once per subject effect, `:520`) and the focus-return assertions (`control.spec.js:227/246/336/408-431`) already held |
| D2 plan view tells the truth | done | `PlanChanges.svelte:402`, `PlanView.svelte` retry and `announce`, spinner names `PlanView.svelte:2520`, `EpicIntentPanel.svelte:144`; `files_omitted ?? 0` is gone from `pm-web-app/src` |
| D3 dialogs and forms | done | `GitSourceIntakeModal` session guard, archive check retry, `Dialog.heldByAFloatingLayer`, `StartView.prSubmitting`; tests fail on a revert |
| D4 own answer posts no notice | done, wording stale | `DecisionView.svelte:925-934`; the spec says the own answer "does not close the chat a second time", the shipped code closes it explicitly (L3-1) |
| D5 decomposition switch | done | `EpicDecompositionView.svelte:35-90`, `starting-work.adoc:206` matches the code; the `mutation-after` evidence is the lane's logs, not read here |
| D6 work list column | 5 of 6 Done-whens; the browser clause is NOT met; the guards are thin | column held through `listProjectId` (`PlanView.svelte:1064`, `:2164`; `EpicView`); see Layer 2 |

Landing facts: `pr=#780`, `merge_state=merged`, `deliverables_done=5` of 6, `cleanup_owed=false`,
`steps=...,self-review:not-run,...`. The completeness check read `complete: false` (`total_tokens`,
`plugin_version` `unknown`, unobserved by the lane).

Re-read of the review numbers (2026-12-09, `review-gate --pr-number 780`): `unresolved_review_threads=0`
(equal), `review_body_findings_total=1` (equal); `review_body_findings_handled` 1 in the landing against 0
undisposed on the provider (`body_findings_undisposed`): not re-verified, the disposition lives in the
progress file and the lane states it answered `additional-1` with a reason. Sonar was NOT independently re-read: the Sonar MCP does not carry the project (a bogus project key returns the same "No issues were found", corrected 2026-12-09), and the repository provider answers `undecidable` for a merged PR whose head branch is gone (`head_revision_unavailable`). The only witnesses are the lane's own `sonar_open_new_issues=0` and a green `SonarCloud Code Analysis` check on the PR; the other review numbers equal the landing's.

## Three-Layer Analysis

Dispatch: one read-only leaf (general-purpose, sonnet) over `git diff 7727bd72^1 7727bd72` and the spec;
the orchestrator re-read three layer-3 items (L3-1, L3-2, L3-3) at `7727bd72`. Reading only, no build, no
test run, no write.

### Layer 1 — Specified

| Finding | Claim | Verdict | Evidence |
|---------|-------|---------|----------|
| L1-1 | D6 browser clause was exercisable | refuted by the spec's own surface: at 390 px the column is `display: none`, the `running-work` fixture lists two plans, so there is no scroll position to keep. The spec's Standing Constraint says a missing browser check is a blocker, never replaced by a unit test: the lane merged 5 of 6 instead of stopping | landing section 1 D6; `PlanView.svelte:2001,2172` |
| L1-2 | D4 "does not close the chat a second time" | contradicts the shipped code, which closes the own answer's chat explicitly before the successor is selected | `DecisionView.svelte:930-934` |
| L1-3 | D2 "`PlanViewCatalogueTest` pins the new text" | no catalogue text changed; the tests pin existing wording, and the terminal never renders `list_truncated`, so "the same rule in the terminal's wording" had nothing to change | diff of the three catalogue tests |
| L1-4 | anchors `PlanView:2150`, `EpicView:846` | moved to `:2164` and `:871` | `7727bd72` |

### Layer 2 — Implemented

- Every deliverable's code is present; the eleven CodeRabbit fixes of `2d0cf15e` and the one reasoned reply
  are in the diff.
- **D6 guards are thin:** only `NavRail.test.ts` gained assertions; the two Up tests in `PlanView.test.ts`
  are unchanged and the captured-change test only had a comment edited, so the lane's `mutation-after`
  claim for them is not visible in the diff. "Reads the other project's list after a switch" passes on the
  old code too. `EpicView` has no test in the diff (`EpicView.test.ts` untouched).
- **D2:** a `files_omitted: 0` case is untested, and the guard `> 0` hides the truncation notice entirely
  for a truncated list with no count.
- No file of the diff is unexplained (34 files, all trace to a deliverable).

### Layer 3 — Correct

No major defect. No `innerHTML`, `{@html}` or timer wait; runes and `$effect` use look sound.

| ID | Severity | Where | Defect | Effect |
|----|----------|-------|--------|--------|
| L3-1 | minor, re-read | `DecisionView.svelte:930` | `hideDecisionChat()` runs without `ownsChatOf(id)`, the guard used at `:661`, `:735`, `:1341` (false when in place) | answering an in-place decision from a plan view while `chatOpen` is true clears the shared flag the old code left alone; untested |
| L3-2 | minor, re-read | `PlanView.svelte:1064` | `listProjectId` is never cleared (EpicView clears it) | the old project's list shows under a new plan during the load, and permanently when the new plan fails to load or has no project; the spec said "no list of the old project shows under the new plan" |
| L3-3 | minor, re-read | `PlanView.svelte:129` | `planProjectId` is defined and never read | dead code |
| L3-4 | minor, fragile | `GitSourceIntakeModal.svelte:54-80` | `adoptedIn(session)` is read through the prop; an answer landing after the reopen is untested | stale answer could mark the new session done |
| L3-5 | minor | `OverviewView.svelte` | `detailRefreshError` is not reset in `selectProject` (`:776`); `refreshing` is one boolean shared by overlapping `refreshAll` calls | project A's refresh notice stays beside B's error; the first finisher clears the flag |
| L3-6 | minor | `WorkControlPanel.svelte:1158-1170` | the archive retry button is not disabled and shows no progress; a button inside `role="status"` | double click, a11y smell |
| L3-7 | minor | `PlanView.svelte:633-680` | a reopen read that supersedes an event-driven `loadIntent(true)` drops the "changed" announcement | a missed notice |
| L3-8 | minor | `EpicDecompositionView` | switching A, B, A resets `busy` while A's request is pending | a second act can start |
| L3-9 | nit | `OverviewView.svelte:1178` | `onclick=` on a Svelte-4 `Button` through `$$restProps`, `on:click` elsewhere | style only |

## Routing

PR #780 merged by the lane's own gates (the review handled, build and Sonar green). One CI flake
(`EpicViewFullScreenTest.shouldOpenEpicActions`) and one red e2e (`showroom.spec.js:92`) are the known open
defects of the epic, not new. The Discard rollback stays the daemon's: operator question 2, open.

## Reconciliation actions

- PLAN-243 `running → shipped`; `pr`, `landing`, `plan_marshall_plan_id` stamped; the pair archived after
  the message.
- The four shared code files with PLAN-239 (`WorkControlPanel.svelte`, `EpicView.svelte`, `EpicView.test.ts`
  and one more) are now on `main` as PLAN-243 left them; PLAN-239's lane sees them when it rebases.
- Open Defect 16 in `epic.md` carries the residue.

## Follow-ups

None staged (the operator words every staging). Residue for a web residue plan, if the operator wants one:
the D6 browser clause with a fixture that has a scroll, tests for the cross-project and failed-load column
in `PlanView` and `EpicView`, L3-1 and L3-2, the truncated-with-no-count notice, and the self-review round
the lane skipped.

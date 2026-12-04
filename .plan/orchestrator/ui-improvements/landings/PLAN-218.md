# Landing Analysis: PLAN-218 — The Start Page's Sources-Step Residue

epic: ui-improvements
workstream: WS-03
pr: #709 (merge commit `0e07b7b3`)

> Landing record for PLAN-218 `start-documents-by-others` (the StartView sources-step RESIDUE; the `by_others` behaviour is PLAN-219), a runbook-lane plan (sender `rb-218-start-documents-by-others`, message `…-001.md`, created 2026-12-04T02:36:19Z, `deliverables_done=4` of 4). Written after the message was checked against git and the merged tree (the message is a lead, never a fact). Six files (`StartView.svelte` +294/−, `StartView.test.ts` +318/−1, `StartView.scenarios.test.ts`, `grant-modal.spec.js`, `start.spec.js`, `vocabulary-baseline.json`). A level-3 read-only leaf read the diff in three layers.
> **The headline: the lane's grade is right: 4 of 4 met in behaviour, and the test-first order is in the git history (red commit before fix for D1, D2 and the `#212` test of D3). No blocker, no major. Four minor defects around the new forms and the repository read; two of them are siblings of the race D3 fixed.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — fields in forms | met | test-first: red `1bd460b6`, fix `ec83f3b9` | four `<form>`s holding `TextArea`, `TextField`, `RadioGroup`, `CheckField`; `documentsMode`; the `documents-add` submit button; the field components untouched (claim 8: tests select by the `testid` props the components already carry and by role for the radios) |
| D2 — step marks | met | test-first: red `afad184f`, fix `01026681` | `stepNumber` is 3 for started and 4 for decomposition; ✓ is `--active` at 3 and `--done` at 4, ③ `--active` at 4; the marks stay `aria-hidden`, `start-step` keeps the text; ② is not asserted |
| D3 — own repository | met | the `#212` test is test-first (`df617982`, `8e4497e7`); the no-remote clause is mutation-after (`5d434935`), stated honestly | `projectRemoteRead` is awaited in `submitIssue` with no timer; `isOwnRepository` is `projectRemote !== null && repository === projectRemote.repository` |
| D4 — format, touch, browser | met | Prettier order `none`; the browser check is mutation-after (`218-mutation-after.json`, not opened) | the `start.spec.js` diff is one quote-style line; `ActMenu` untouched: the plan refuted the touch hypothesis in the browser at 390 px (not verifiable by reading) |

## Three-Layer Analysis

### Layer 1 — Specified
As in the table: 4 of 4. Two files the forms forced are not in the Expected Surface (`scripts/vocabulary-baseline.json`, `pm-web-e2e/tests/grant-modal.spec.js`); `ActMenu.svelte` was only a hypothesis there.

### Layer 2 — Implemented
- About 12 tests added, one import removed. The scenarios and e2e edits move selectors (`issue-forge` and `issue-error` became `aria-describedby` and `role=alert`; the move test needs *Add documents*): adaptations, not loosenings, except that e2e `getByRole('alert')` is page-wide, not scoped to the issue panel.
- The vocabulary baseline shrank from 12 files and 44 findings to 11 and 38; the ratchet did not grow.
- Web rules: no `innerHTML`, `{@html}` or `waitForTimeout`; tests use `vi.waitFor` on conditions; the `svelte-ignore a11y_no_noninteractive_element_interactions` on the forms matches existing practice (`DemoFormFixture`, `ActMenu`).
- CodeRabbit's two findings fixed in `cbb75dc7` with discriminating tests (`f9524549`). The squash message ends `Co-authored-by: plan-marshall <noreply@cuioss.de>`; no generator footer (the CodeRabbit release-notes comments only).

### Layer 3 — Correct
- L3-1 (minor): Enter on a focused radio relies on native implicit submission (`createFormKeyboard.keydown` returns for radio and checkbox targets); the unit test fires `keyDown` on the `<form>`, which goes through the keyboard handler; jsdom cannot show the native path, only the browser check.
- L3-2 (minor): Enter on a `TextField` bypasses a disabled submit; `submitPullRequest` has no `busy` or re-entry guard (`submitIssue` has `issueSubmitting`); small in practice because `prOpen=false` removes the form synchronously after a valid parse.
- L3-3 (minor): `submitPullRequest` does not await `projectRemoteRead`: a bare `#12` typed while the read is pending uses `referenceOf` with an empty repository and gets `unknown_forge`. D3 scoped only the issue path; a sibling of the fixed race.
- L3-4 (minor): the awaited promise is the one captured at submit; if `load()` re-runs during the wait (new `entryGeneration`), `resolveProjectRepository` sets `projectRemote = null` and the comparison can ask the grant question for the own repository; the `entry_id` guard does not cover it. Narrow.
- Checked and fine: step numbering (`stepNumber` has no other caller); no double submit (Enter calls `preventDefault` before `onSubmit`); the marks stay `aria-hidden`, the field error is `role=alert`, the hint uses `aria-describedby`.

### Conformance to the Project's Own Rules
- Skills and process self-reported; no rule break found in the diff.

## Declaration Currency

- PLAN-219: "depends on PLAN-218" is satisfied; its `StartView.svelte:547-557` (`addDocuments`) shifted; "stays untouched: the fields PLAN-218 reworked" is true now; re-ground at emit. PLAN-215 (overlap 2 files with 218, decomposition block anchors `:815-870`, `:1150-1172`), PLAN-137 and PLAN-193 (`StartView` anchors `:907-935`, `:1116-1170`) shifted. PLAN-72 and PLAN-41 count the vocabulary baseline as 61 in 14 and 54 in 13; it is 38 in 11 now.

## Metrics and Anomalies

- `sonar_open_new_issues=0`, `unresolved_review_threads=0`; `total_tokens` unknown.

## Routing and Merge Behavior

Merged through the queue as #709 at `0e07b7b3`.

## Reconciliation Actions

- [x] queue `PLAN-218` → shipped, row stamped (`pr` 709, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 to L3-4
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): await `projectRemoteRead` in `submitPullRequest` and re-read the latest remote after the wait in `submitIssue` (L3-3, L3-4); scope `getByRole('alert')` in `grant-modal.spec.js` to the issue panel; an e2e for Enter on a radio.

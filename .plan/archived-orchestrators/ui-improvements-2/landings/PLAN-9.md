# Landing Analysis: PLAN-9 — Plan, report and list columns at every width, and the phone

epic: ui-improvements-2
workstream: WS-03
pr: #879 (merge commit `99f59e90b33a657b384a4af3b27161df55d02261`, merged 2026-12-17 through the merge queue, 31 files, +1092 −276, 20 commits, web app only)

> Landing record for one shipped plan, analysed 2026-12-17 from the lane's inbox message
> `rb-9-web-plan-report-list-widths-001` (a lead, corroborated below against git, the PR, the review threads, Sonar and the spec).
> The message's `landing-check` reads `complete: false` (missing `total_tokens`, `plugin_version`, both `unknown`: the
> opencode harness measured neither): a recurrence of the existing harness-gap defect (Open Defects F, OD 1), no second defect.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Child tasks as rows, the plan head at 390 px | shipped-as-specified, two minors | `NodeNarrative` facts nowrap, `PlanView` disclosure wired (`aria-expanded`, `aria-controls="plan-head-details"`, `display: none` while closed at 767 px and below), the `:global` specificity fix is right, `ActionBar` phone primary plus overflow with a focus restore that can fail. Minors: the disclosure opens below its details (L3-3), the focus restore queries the first bar of the page (L3-7). |
| D2 — Report heads, token tables, path, tree column | shipped, one weak assertion | VA-17 in `reports.spec.js:362-424` asserts the table inside its card and the cell overflow at 1024 px and the header cells at 390 px, with no timer wait; the "separate columns" markup cases of `ReportsView.test.ts` pass on the base, so only the style-source cases can fail (L2-4); the wider tree column may not change the 1440 px premise (L1-2). |
| D3 — Explorer list column and epic rows | **shipped in part** | the 220/320 px bound and the conditional id chip are borne by tests that can fail; the epic row's wait text is clipped at the phone with no way to read it (L3-2), the compact row switches on the window and not on the column (L3-6), and the 320 px container rule hides counts, reason and last-active with no replacement (L3-5). |
| D4 — Running work at 390 px | **shipped in part, claim overreaches** | the spec says the bounded list "ends at a row edge"; the lane removed the bound at 767 px and added `scroll-snap-type: y proximity`, which cannot end a bounded list on a row edge and is unreachable where the bound is gone (L2-3). The side-job wrap rule is right. The report says the clause is met as written. |
| D5 — Settings tabs and the pairing page at 390 px | shipped-as-specified, a premise missing | the strip scrolls on one line with the active tab brought into view, the pairing form precedes `entry-preferences` in the DOM, the credential act has one place. The spec forgot the first add: with no stored credential the tab shows only "none" (L1-1). The tab strip clips the keyboard focus ring (L3-1). |
| D6 — Browser check | **not shown by reading** | the 108 screenshots, the before/after pairs and every measured value live in git-ignored `.plan/temp`; the leaf and the orchestrator could neither accept nor reject them. |
| D7 — `WorkListColumn` narrow case and `lastScrollKey` | **met**, both cases can fail | read at `99f59e90`: `WorkListColumn.svelte` is not in the diff (tests only, the guard is unchanged); the narrow case rerenders with a new `currentPlanId` while narrow after the geometry exists and would read 60 instead of 0 without the early return; the new case switches `currentEpicId` to null with the same open id and would scroll to 60 without `lastScrollKey` (L2-6: it exercises a prop shape no view produces, which the spec allowed). The lane's mutation logs are git-ignored and were not read. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, resolved on `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the points marked `re-read` at `99f59e90`. What only a run or a git-ignored log shows is `not shown by reading`, never clean.

- **Dispatch:** one read-only leaf per landing — reason: 31 files over nine places of the web app and an e2e spec; the landing's context must not be shared with the epic's other landings.
- **Verdict:** layer 1 (one premise missing, one forced trade); layer 2 (built as specified, one claim overreaches); layer 3 (no blocker; **two majors by reading**, no build breaker).

### Layer 1 — Specified

- **L1-1 (major, checked, re-read):** D5's "one place for the credential act" does not cover the first add. `SettingsView.svelte` at `99f59e90` (Credentials tab, `:1381-1425`) shows `web.settings.credentials.none` when no credential is stored and no entry; the base (`99f59e90^1`) had `CredentialEntry credentialKey="github"` in its own section. The lane built what the spec says (spec D5: the aspect list and the `CredentialEntry` section carry no second copy), so the gap is the spec's. Consequence: a person with no stored credential cannot add one from Settings (onboarding and the terminal still can; whether the Credentials list can show a credential with no value is `not shown by reading`).
- **L1-2 (minor, partly unchecked):** the wider tree column (`wideColumn = columnWidth >= 720`, the 420/320/480 rule only for `data-layout='side'`) may not apply at 1440 px, where the object column is 480-544 px (`navigation.adoc:138-157`); the test asserts the style string.
- **L1-3 (minor, checked):** D3 and D4 as written force a loss: two lines per epic row at 390 px leave no room for the wait text, and "ends at a row edge" has no room for an unbounded list. The lane resolved both by clipping or unbounding.

### Layer 2 — Implemented

- **L2-1 (refuted by the orchestrator):** the leaf read the removal of the aspect "Change" links and of the `CredentialEntry` section as a feature removal beyond the spec. The spec's D5 says in terms that the Credentials tab's aspect list and the `CredentialEntry` section carry no second copy of the act; the lane did what it says. The consequence is L1-1, not a lane defect.
- **L2-2 (minor, checked):** `220px` and `320px` are repeated in three rules of `ProjectExplorerView.svelte` instead of one token.
- **L2-3 (minor, checked, re-read):** `OverviewView.svelte`: `scroll-snap-type: y proximity` plus `max-height: none` at 767 px; the snap cannot end a bounded list on a row edge, and the page now grows with the project count at the phone.
- **L2-4 (info, checked):** `ReportsView.test.ts` "separate columns" markup cases pass on the base (the diff changes no markup of `ReportsView.svelte`).
- **L2-5 (minor, checked):** `reports.spec.js:390-392` takes `.first()` of the filtered `[data-card]`, the outermost of nested cards, which weakens "table inside its card".
- **L2-6 (info, checked):** the new `lastScrollKey` case uses `currentEpicId: null` with the plan id unchanged, a prop shape no view produces; it still kills the mutant. The lane says the existing "keeps the place a reader scrolled to" case also goes red without the guard; the component's own comment (read at the PLAN-8 landing) says an equal re-render never reaches the effect, so that statement is unproven (the lane's log is git-ignored).
- **L2-7 (info, checked):** test-first is borne by git: `31a9ae63` (parent `03f57d20`) holds 11 test files only and precedes the implementation commits; D7 is mutation-after by design. The failing run itself is `not shown by reading`.

### Layer 3 — Correct

- **L3-1 (major, checked by code, the clip itself not shown by reading) — the tab strip clips the keyboard focus ring.** `Tabs.svelte` `.tabs`: `overflow-x: auto` (`:167`) makes it a scroll container; `.tabs__tab` has `padding: var(--space-2) 0` and no focus rule of its own; the global focus style (`base.css:80-86`) is `outline: 2px solid transparent; box-shadow: var(--focus-ring)`. A box-shadow ring is clipped at the container's padding box. Before PLAN-9 the strip did not scroll. `Tabs` is used by PlanView, EpicView, ProjectExplorerView, SettingsView, CleanupView and GitSourceIntakeModal. The same kind of clip as the machine chip of the PLAN-8 landing. `scrollbar-width: none` leaves no overflow cue.
- **L3-2 (major, checked, re-read) — the epic wait text is clipped on the phone with no way to read it.** `EpicView.svelte` `.workstream__wait` in its `max-width: 480px` block: `white-space: nowrap; overflow: hidden; text-overflow: ellipsis`, the span has no `title` and no disclosure. The lane lists "phone disclosure for truncated epic wait details" as accepted residue; CodeRabbit raised it and the lane answered in the thread without a fix. It follows from the spec's two-line rule (L1-3).
- **L3-3 (minor, checked):** `PlanView.svelte`: the details come before the disclosure Button in the markup, so opened at the phone they appear above the control; when the viewport widens, a focused hidden disclosure drops the focus.
- **L3-4 (minor, checked):** `ActionBar.svelte` phone `.btn__content` has `overflow: hidden; text-overflow: ellipsis` and no `white-space: nowrap`, so a long German label wraps instead.
- **L3-5 (minor, checked):** the 320 px container rule of `ProjectExplorerView.svelte` hides counts, reason badge, last-active and detail beside an open project page, with no replacement; `container-type: inline-size` gives the list an intrinsic width of 0.
- **L3-6 (minor, checked):** `EpicView.svelte` switches the compact row on the viewport (`@media (max-width: 480px)`), not on its column.
- **L3-7 (minor, checked):** `ActionBar.svelte` `restoreFocusAfterLayoutChange` uses `document.querySelector('.action-bar .btn')`, the first bar of the page, not its own (`bind:this` would be right).
- **L3-8 (minor, not shown by reading):** `.plan-head-links` and `.plan-acts` are `flex-wrap: nowrap` at 767 px; long link sets or German labels may overflow; the overflow-0 checks used mock data only.
- **L3-9 (minor, checked):** `NodeNarrative.svelte` `.child-task__fact { white-space: nowrap }`: a long harness-plus-model string cannot wrap.
- **L3-10 (minor, checked):** `Tabs.svelte` `afterUpdate` scrolls only when the selection or the tab list changes, not on a resize or a late font load.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No `innerHTML`, `{@html}`; no timer wait in a test; ES modules | conforms | none in the diff, `reports.spec.js` has no `waitForTimeout`. |
| Web skills (`svelte-core-bestpractices`, `modern-web-guidance`) | conforms in the new code | the lane names both; new `{#each}` blocks are keyed; `phoneLayout` follows `narrowLayout` and removes its listener; legacy-mode additions (`afterUpdate`, `$:`) sit in files that were legacy already. |
| A test must be able to fail | mostly conforms | D7 both cases can fail; `ReportsView` markup cases cannot (L2-4); the e2e `.first()` weakens one assertion (L2-5). |
| Spec wording is not narrowed silently | deviates in one place | D4 "ends at a row edge" is replaced by an unbounded list and reported as met (L2-3). |
| Zero Sonar findings on new code | conforms | gate passed, 0 new issues, 0 hotspots, 100.0% coverage on new code, 0.0% duplication on the SonarCloud comment of PR 879. |
| Reviews | conforms | 6 threads of 6 resolved (read with `gh`), CodeRabbit reviewed `53e0aaf7` and the last head `36c40a87`; Sourcery refused (quota, optional). |

## Minors kept here (no deliverable)

L1-2, L1-3 (resolved by the leftovers' wording), L2-2 to L2-7, L3-3 to L3-6 except where a leftover below takes them, L3-8, L3-9. L3-3 (the disclosure order) and L3-9 stay in this record: no staged plan declares `PlanView.svelte` or `NodeNarrative.svelte` with room, and they are not majors.

## Metrics and Anomalies

- `landing-check`: `complete: false`, missing `total_tokens` and `plugin_version`, both `unknown` (opencode, `deepseek-v4.1-flash/high`, executor `0.1.2266`): the harness gap, OD F1, a recurrence.
- Seven deliverables, seven reported done; 20 commits; three self-review rounds; CodeRabbit 5 inline findings at `53e0aaf7` (four fixed, one answered) and further threads at `36c40a87`; all 6 threads resolved. Intermediate local flakes of `ActionsFullScreenTest`, `OverviewFullScreenTest` and four e2e cases under host load, all green on rerun (they feed the existing Watch on flaky `pm-operator` tests: a fourth lane has now lost local runs, but no merge or queue slot, so the trigger "a lane losing a run" is read as not fired).
- Disclosed exceptions: shell reads of logs, one `lsof` check, manual dev servers started and stopped in the worktree. None changed shipped content.

## Routing and Merge Behavior

- 16 checks succeeded, 5 skipped; Sonar and CodeRabbit green on the last head; merged by the merge queue, `cleanup_owed=false`.

## Reconciliation Actions

- Row `PLAN-9`: `shipped`, `pr=879`, `landing=landings/PLAN-9.md`, `plan_marshall_plan_id=9-web-plan-report-list-widths`; the pair archived.
- **Leftovers placed (the standing rule: a major, a false claim or a cannot-fail test extends a fitting staged plan; `corpus append-deliverable`, all three succeeded, determinate):**
  - **PLAN-11 D8** (8, the cap): a person with no stored credential can add one from Settings, and rotate and replace keep their one place (L1-1; PLAN-11 declares `SettingsView.svelte` and `CredentialEntry`).
  - **PLAN-2 D8** (8, the cap): the tab strip keeps its focus ring while it scrolls, the active tab follows a resize, the action bar restores the focus on its own overflow button (L3-1, L3-10, L3-7; the same concern as the chip ring of its D7).
  - **PLAN-28 D4** (4): the epic row's wait text readable on the phone, the compact row on the column's width, one rule for the running-work list (L3-2, L3-6, L2-3, L1-3). PLAN-10 declares `EpicView` and `OverviewView` but is full at 8; PLAN-28 declares both and has room. **Consequence recorded:** PLAN-28 waits for core's answer to `ui-improvements-orchestrator-002`, so this deliverable waits with it; the operator may move it.
- Refuted: the leaf's L2-1 (a feature removal beyond the spec); the spec asked for it.
- Not a plan item: D6's evidence is git-ignored and was not read; the browser check is recorded as `not shown by reading`, not as met or failed.
- The Watch of 2026-12-16 (the epic head's row source) is unchanged; its part (2) `lastScrollKey` is settled by PLAN-9 D7 (both cases can fail, L2-6 notes the prop shape), and that part of the Watch is closed.

## Follow-Ups

- PLAN-10 and PLAN-13 wait on PLAN-9 only through edges that are now satisfied; their admission is read in the emit step.

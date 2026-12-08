# Landing Analysis: PLAN-209 — the shell's rail and bar name, count and link their destinations, Up holds at every width

epic: ui-improvements
workstream: WS-03
pr: #770 (merge commit `fef2ea9c2a9ed25f24a841e589d37fd485ee6313`, merged 2026-12-08T18:24:16Z, 41 files, +1307 −199, no label; parent `b6d150c3` = PLAN-215, #772)

> Landing record for one shipped plan. Runbook lane (sender `rb-209-web-shell-rail-and-bar`, message `-001.md`, created 2026-12-08T18:25:50Z, drained in the round "analyze, land and emit" of 2026-12-08, the second message of that round: it arrived while the first was being reconciled). Verified against the PR through `gh pr view`, the review gate through `runbook_lane review-gate` (`merge_allowed: true`, `all_handled`, 0 threads), `gh run list` on `main` (Maven Build green at `fef2ea9c`), the Sonar REST client, and the merged tree through `git show fef2ea9c:` against the parent `b6d150c3`. One read-only leaf read the diff against the spec; the orchestrator re-read the unmount mechanism (`PlanView.svelte:85-135, 2145-2153` at both trees) and the wide task-level Up test (`PlanView.test.ts:4139-4157`) against the parent's Up conditions. The lane's logs, progress file, build logs and browser artefacts were not opened (the artefacts are not in the repository).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 names, counts, labels | met; "at most two lines" is not enforced in CSS (only the browser check could show it) | the collapsed label is visually hidden with the sr-only pattern, not `display:none`, and the tooltip stays; rail, bar and More counts use `CountBadge`, attention from `item.count === 'attention'`; the hand-built pill CSS is gone; `.bottom-bar__label` sets no `text-overflow`/`nowrap` (`hyphens:auto`, `overflow-wrap:break-word`, no `line-clamp`); `.nav-rail__entry` is `position:relative`, so the collapsed badge sits at the entry's end corner, not literally the icon's |
| D2 destinations are links | met | `NavLink.svelte` + `navActions.ts`: every destination an `<a href>`; `handleClick` returns early on meta/ctrl/shift/alt or `button !== 0`, so modified clicks are never prevented, a middle click fires `auxclick` and follows the href, a plain click prevents default and calls `onActivate`; More stays a `<button aria-expanded>`; the eight hrefs are `/?lens=waits`, `/overview`, `/projects`, `/decisions`, `/reports`, `/system`, `/designer`, `/settings`; no e2e spec selects a destination by role `button` any more (17 spec files touched, the lane counted 15) |
| D3 Up at every width, parent isolation | met functionally; **an unrequested behaviour change** (L2-1) | the `!isLoading` gate is gone (`PlanView.svelte:2153`, `EpicView.svelte:850`); `projectOfShownObject` id-checked (`runtime.ts:1596-1604`), `fallBackFromCleanup` sets `lensProject` (`:1681`); `WorkListColumn.svelte:90-110` id-checks the tree and the epic; the deletion of plan A goes to the unscoped ended work and the notice names A's id from the cache only when `plan_id` equals the address (`:1546-1552`) |
| Folded stream residue | met | recovery timer reads `streamState` at each tick (`runtime.ts:319-322`), `stopRuntimeRecovery` clears the interval; `stream.closed` payload guarded (`client.ts:5328-5331`); `decisionEvents.ts`, `planEvents.ts`, `reportsEvents.ts` carry the sets, `viewEvents.test.ts` checks them against `EventName.java` |
| D4 browser check | not shown | the artefacts are under `.plan/temp/playwright-mcp/`, not in the repository; the lane's word |
| Constraints | met | no `{@html}`/`innerHTML`, no timer wait in a test, no catalogue key added or changed (the labels and count words come from existing `labelKey`s and `countLabel`; en and de are present), no doc file changed and none required (`navigation.adoc:172, 216-218` already state the behaviour); `TopBar.svelte` and `TopBar.test.ts` are NOT in the PR (the lane reverted them); `vocabulary-baseline.json` follows the removed buttons; `showroom.spec.js` (+8 −4) follows the links and the badge text |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (41 files, 62 tool uses); the orchestrator re-read the load-bearing points listed above.
- **Verdict:** layers 1 and 3 sound. Layer 2: **no blocker**; **two majors by rule R22** (a behaviour change the spec did not ask for, and tests that cannot fail); minors kept here. CI of the PR green on every head; Maven Build on `main` at `fef2ea9c` green; Sonar gate of `main` `OK`.

### Layer 1 — Specified

- **L1-1 (info):** the spec's D2 pins `/overview` as the href of Running work; the lane answered a CodeRabbit finding (a modified click opens the bare `/overview`) without a change. The lane's reading is right: `navigation.adoc:217-218` fills a bare `/overview` load from the remembered place by a replace, so a new tab lands where a plain click does.

### Layer 2 — Implemented

- **L2-1 (major, an unrequested behaviour change; re-read by the orchestrator, mechanism confidence 85, classification 75):** the work list column unmounts on every in-place plan or epic switch. `planProjectId` is now `shownPlan?.project?.project_id ?? ''` (`PlanView.svelte:129`, id-matched), the plan-switch effect sets `plan = null` and `currentProcessTree = null` (`:93-98`), and `{#if planProjectId}` (`:2145`) then removes `WorkListColumn`, which mounts again with a skeleton and a new `getProjectDetail` read. The parent used `plan?.project?.project_id ?? $runtimeStore.selectedProjectId` (`b6d150c3:…:116-117`) and the column stayed. `EpicView` has the same shape. The spec asked only that the column's Up never name plan A's epic, which `WorkListColumn.svelte:90-110` gives without an unmount. The lane lists the unmount among its "accepted preferences" (protection against a wrong-project column), but a click on a plan in the column itself now reloads the column, so its scroll and focus are lost inside the same project; the test `ignores stale selectedProjectId and stale currentProcessTree while switching plans` (`PlanView.test.ts:4229`) pins it. The browser check cannot be read here, so the user-visible cost is by reading. Folded into PLAN-243 deliverable 6.
- **L2-2 (major, rule R22: tests that cannot fail):** four new cases pass on the parent. (a) `carries one Up on the task level at wide width, in the work list column` (`PlanView.test.ts:4139`): **re-read** — at wide width with a project the parent rendered no plan-view Up (its Up sites are `$narrowLayout`-gated, `b6d150c3:…:1976, 2147, 2157`) and the column's Up, which is what the test asserts. (b) `keeps the task level's Up in its own column at narrow width`: **re-read** by the parent's `$narrowLayout && taskLevelTaskId` Up (`:2157`). (c) `drops the previous plan's captured change when the plan switches` — the leaf's reading: the parent's `loadPlanProcess` already cleared `changeFromEvent` on a plan-id change and the test waits for the final state; it guards only the lane's own `plan = null`. (d) `keeps destination names first in the collapsed rail…` (`NavRail.test.ts`) — the leaf's reading: jsdom applies no component CSS and the old `aria-label` gave the same name text; only the stylesheet-rule case guards the label. (c) and (d) are not re-read here (confidence at the threshold). The other new cases fail on the parent by the leaf's reading (NavLink, BottomBar, WorkListColumn, runtime, EpicView, `viewEvents`; `client.test.ts` probably). Folded into PLAN-243 deliverable 6.
- **L2-3 (minor):** `selectedProjectId` is not cleared by the deletion path, as the landing message says ("stale selection cleared"): `applyRoute('overview')` never touches it; it is only no longer read there (`runtime.ts:1681`); no test asserts it.
- **L2-4 (minor):** `PLAN_VIEW_EVENTS` and `handlesPlanViewEvent` (`planEvents.ts`) are used only by the test; PlanView uses `PLAN_EVENTS`.
- **L2-5 (minor):** the double-Up edge (wide, project id empty, task level) is unreachable in practice and untested; `navActions.navItemHref` keeps an unreachable `?? '/'`; Space does not activate a focused anchor (normal link semantics, a small change from the buttons).
- **L2-6 (minor):** the squash hides the test-first history and the D4 artefacts are not in the repository; both are the lane's word. The mailbox was never delivered (`no_mailbox`).
- Not shown by reading: every unit test and the e2e, the mutation runs, the browser screenshots, `prettier --check`, `-Pcoverage`.

### Layer 3 — Correct

- The eight destinations are links with the right hrefs, modified clicks reach the browser, the one `<nav>` landmark and `aria-current` stand, and the two shells keep Up at every width without naming another plan's epic. The deletion of a shown plan lands on the unscoped ended work and names the deleted id. No timer is left uncleared and the null `stream.closed` payload no longer throws.
- `main`: Maven Build green at `fef2ea9c` (the run at `b6d150c3` before it was red on a flaky pm-operator test, see `landings/PLAN-215.md`); Sonar gate `OK`.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| ZERO Sonar | conforms | `sonar_open_new_issues=0` (the lane); gate of `main` `OK` |
| tests fail on the old code | violated by four cases (L2-2) | see above |
| catalogue text in en and de | conforms | no key added or changed |
| web rules, Svelte standards | conforms | `$props`, `$derived`, `{@render}` in `NavLink.svelte`; the passed-in `class` needs `:global()` rules in the parents (acceptable) |
| persona and domain skills loaded | conforms | `svelte-core-bestpractices` and `modern-web-guidance` added on the standing rule; guides applied: `navbar`, `search-hidden-content` |

## Metrics and Anomalies

- Lane: harness `opencode`, model `deepseek-v4.1-flash/high`, effort high, executor 0.1.2248 (match), `total_tokens` and `plugin_version` unknown; `deliverables_done` 4 of 4 (the fold of the stream residue is a fifth stream, reported as met).
- Self-review: three rounds (the third at the round limit), final state `clear`; round 1 found a **blocker** (D3's `WorkListColumn.test.ts` and `runtime.test.ts` Done-when tests were never written; the deliverable had been reported done on the views' tests alone), fixed in `1a15e2fd`. CodeRabbit: one review of `f56587b1` (two inline findings fixed in `968d630c`, a stale-`lensProject` finding outside the diff fixed, one answered); Sourcery refused on quota until 2026-12-21 (optional). One earlier operator question (fold the stream residue): answered "fold".
- Lane notes: two bound expiries from build-slot starvation (re-run green); five shell file operations and one `node -e` (reported by the lane, no consequence); edits landed while a build ran (the runs were superseded by the final gate runs); the daemon reports `binary_diverges: true` (not acted on).
- Environment: `showroom.spec.js:92` ("opens the start entry's refinement chat") fails on the merge base too (the Open Defect of the stale selector, now at `:92`, with a base-tree run).

## Residue (carried)

- **Folded into PLAN-243** (staged web residue plan, now six deliverables, at the cap): deliverable 6 carries L2-1 (the column survives a same-project switch) and L2-2 (the four tests made able to fail or removed).
- **Open Defect, updated:** `showroom.spec.js:92` chat-panel failure (was recorded at `:88`), red on the merge base; no owner.
- Minors L2-3 to L2-6 stay in this record (rule R22).

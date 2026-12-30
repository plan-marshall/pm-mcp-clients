# Landing Analysis: PLAN-13 — The designer's flow rail and outline

epic: ui-improvements-2
workstream: WS-03
pr: #883 (merge commit `da4c7a1c`, merged 2026-12-18T03:24:28Z through the merge queue, 34 files, +3942 −687, 23 commits, web app and message packs)

> Landing record for one shipped plan, analysed 2026-12-18 from the lane's inbox message
> `rb-13-web-designer-flow-rail-and-outline-001` (a lead, corroborated below against git, the PR, the review threads and Sonar).
> The message's `landing-check` reads `complete: false` (`total_tokens`, `plugin_version` unknown): the harness-gap defect (Open Defects F, OD 1), a recurrence.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — The two flow icons | met | `workflowIcons.test.ts` asserts the literal ids, the files and distinct URLs; red commit `0dbf6e20` (tests only) precedes `4723b851`. The ids `flow-entry` and `flow-exit` break the family's dotted ids; the spec dictated them. |
| D2 — `OutlineTree` | met | tree role, `aria-level`, `aria-expanded` on the treeitem, arrows/Home/End, Enter on a call, one Tab stop, `aria-current`; red commit `e957037a` precedes the fix. The accessible name of a parent row was not asserted exactly (L3-1). |
| D3 — `FlowRail` in the designer | mostly met | finding on a non-first line, entry/exit pills, call icon and Open, Flow/Outline switch, Alt+O, desktop and phone defaults, stored choice; the cursor wiring and the out-of-order case are untested (L2-1, L2-2), one focus case cannot fail (L2-3). |
| D4a — Plan rail | met | glyph, word and duration, one step down with path and "Back to …", focus return, Escape one step, `list-row` on the nodes; reads `--color-running` through `stylesheetOf(FlowRail.svelte)`. |
| D4b — Outline and leaf tasks | met | tree role, task rows with `.status-label`, no `badge` token inside `process-tree`, the rail's task count. |
| D5 — Composed rail | met | shared rail with every node "planned", left-out group with catalogue reasons, scope in words. |
| D6 — Docs and browser check | partly, not shown by reading | the four documents carry the rules and strings; the 1440/1024/390 px evidence is git-ignored, and the lane says the screenshots predate the review fixes that set 44 px targets. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the points marked `re-read` at `da4c7a1c`. Git-ignored evidence was neither accepted nor rejected.

- **Dispatch:** one read-only leaf per landing, in parallel with PLAN-10's — reason: +3942 lines over new components, the designer and the plan view.
- **Verdict:** layer 1 (sound, small gaps); layer 2 (built as specified, three weak tests, no browser case for the designer); layer 3 (**one major by reading**, one test-gap item whose render is not settled).

### Layer 1 — Specified

- **L1-1 (info):** the spec says "adds no dependency" while D2 names `userEvent`; the lane asked and the operator approved (`@testing-library/user-event`).
- **L1-2 (info, checked):** leaf tasks live only in the Outline; the rail shows a count and Flow is the desktop default. The removed task rows were real links, so open-in-new-tab and copy-link on a task are gone, and two tests that pinned this were deleted. Spec silence, not a lane defect.
- **L1-3, L1-4, L1-5 (minor):** dotted-id break; node order from the runtime's `structure.states`, not the text order (asserted only through props); `process-designer.adoc` still states a one-second typing debounce while `ProcessDesigner.svelte` has no timer.

### Layer 2 — Implemented

- **L2-1 (minor, checked):** `selectedId={activeStateId}` (`ProcessDesigner.svelte:1763`) and the outline's `state:${activeStateId}` have no ProcessDesigner test; changing the wiring leaves the suite green.
- **L2-2 (minor, checked):** the order is asserted only through props.
- **L2-3 (minor, checked):** `FlowRail.test.ts` "keeps the focus in the rail" cannot fail for the component (`user.click` focuses a button); the "writes no address" assertions of `FlowRail` and `OutlineTree` hold for any component that never touches `location`.
- **L2-4 (minor, checked):** `PlanView.test.ts` "clips no row content and no focus ring on the rail" only checks that the node has no `overflow: hidden`; it cannot see an ancestor scroll container (`.plan-tree-panel`, `.designer__structure`); the leaf read those ancestors: padding of 12-16 px exceeds the 4 px ring, so no clip today.
- **L2-5 (minor, checked):** no Playwright case covers the designer's rail, outline, Alt+O or ring; `designer.spec.js` is in the surface and untouched; `plan-view.spec.js` and `showroom.spec.js` were changed for the new walk and have no timer wait.
- **L2-7, L2-8 (minor, checked):** `drillOpenerId` of `PlanView.svelte` is written at eight places and never read; five catalogue keys (`plan.view.toggle_node(.title)`, `toggle_sub_node(.title)`, `plan.node.select(.title)`, `plan.view.select_task.title`) have no reference left.
- **L2-9 (minor, not shown by reading):** 390 px with 44 px targets is not evidenced.
- Test-first is borne by git: the red commits `0dbf6e20`, `e957037a`, `59da23d5`, `62f13f9d`, `7569ae45` touch tests only and precede their fixes.

### Layer 3 — Correct

- **L3-1 (test gap, render not shown by reading):** `OutlineTree.svelte:289-300` puts the subtree (`ul role="group"`) inside the `li role="treeitem"`, which has no `aria-label` or `aria-labelledby`; a treeitem takes its name from content, so a parent row's name may include every descendant. Whether a browser announces it was not settled by reading; the tests assert the name with a loose regular expression and could not see it. Placed as an exact-name test with the fix.
- **L3-2 (major, checked, re-read) — a nested running node is not marked in the rail on a default load or a refresh.** `defaultNodeSelection` (`PlanView.svelte:1379`) returns the node holding the running task, and `findRunningTaskNode` recurses into `sub_nodes`, so it can be nested; the refresh path (`:1194`) sets only `fallbackNodeId` and `syncStaleNode` selects it without writing `drillIds`; `drillIds` is written only from the address (`:1180`), a drill step (`:1693`, `:1705`, `:1710`) and the jump drill (`:1842`); `FlowRail` marks `aria-current` only on the node whose id equals `selectedId` at the level it draws (`:331`, `:341`). The narrative then names a nested node while no rail node is marked. The mock's running task sits on a top-level node, so no fixture shows it.
- **L3-3 (minor, checked):** `FlowRail.svelte:349-352`, `:375` put `aria-label` on plain `div`s, where it is not announced.
- **L3-4 (minor, checked):** `.flow-rail__label`, `__call-name`, `__job-name` and `__outcome` carry no `overflow-wrap`, while `.outline-tree__label` does; a long dotted id overflows the 22.5 rem pane and at 390 px.
- **L3-5 (minor, checked in CSS):** the outline's focus ring is drawn on the row while the focusable element is the `li`, so the UA outline also encloses an expanded subtree.
- **L3-6 (minor, checked):** a bare `O` opens a node one step down (`FlowRail.svelte:213-226`), not in the spec's key set (Alt+O, arrows, Enter, Escape); active only with focus on the node, so WCAG 2.1.4 holds; PLAN-2's sweep must know it.
- **L3-7 to L3-9 (minor):** focus lands on the switch radio after Alt+O and the outline's expansion resets; an `$effect` writes `drillIds` from a `$derived` of it (`:1614`); a permanent roadmap-like note under every rail, "Job" in German beside the existing "Nebenarbeit", a reused PLAN-11 string for the rail's count.
- **L3-10 to L3-12 (info):** the composed rail has no one-step-down by the spec; selection and focus share one ring by decision; `list-style: none` loses list semantics in Safari.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No `innerHTML`/`{@html}`; no timer wait; ES modules | conforms | none in the diff; listeners attached with `{@attach}` and removed on destroy. |
| New dependency needs the operator | conforms | `@testing-library/user-event`, asked and approved (L1-1). |
| A test must be able to fail | mostly conforms | L2-1 to L2-4, L3-1 (a loose name assertion). |
| Zero Sonar findings on new code | conforms | gate passed, 0 new issues, 0 hotspots, 95.0% new coverage, 0.0% duplication (SonarCloud comment of PR 883). |
| Reviews | conforms | 17 threads of 17 resolved; CodeRabbit reviewed `a43f5dd` and `cd79ef7`, not the last head `9ba45bf4`. |

## Minors kept here (no deliverable)

L1-1 to L1-5, L2-6 to L2-9, L3-5 to L3-12 (L3-6: PLAN-2's sweep must read the bare `O`; L1-5: the debounce sentence is PLAN-15's neighbourhood).

## Metrics and Anomalies

- `landing-check`: `complete: false` (`total_tokens`, `plugin_version` unknown): the harness gap, a recurrence.
- Six deliverables, six reported done; 23 commits; the lane asked the operator once (the dependency).

## Routing and Merge Behavior

- 15 checks succeeded, 5 skipped, 1 neutral; Sonar green; merged by the merge queue.

## Reconciliation Actions

- Row `PLAN-13`: `shipped`, `pr=883`, `landing=landings/PLAN-13.md`, `plan_marshall_plan_id=13-web-designer-flow-rail-and-outline`; the pair archived.
- **Leftovers placed (`corpus append-deliverable`, determinate):** **PLAN-14 D7** a plan opened on a nested running node marks its place in the rail (L3-2); **PLAN-14 D8** the designer's rail and outline tested through the designer, in order, with the cursor, and in a browser (L2-1, L2-2, L2-3, L2-5; PLAN-14 is at 8, the cap); **PLAN-15 D7** the outline names each row by its own label, the rail's long ids wrap at the phone, and the clip test sees the ancestors (L3-1, L3-3, L3-4, L2-4).
- Not a plan item: the lane's removal of the task rows as links (L1-2) is the operator's to confirm if a link is wanted.

## Follow-Ups

- PLAN-14 and PLAN-15 are no longer held by PLAN-13; their admission is read in the emit step.

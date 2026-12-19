# Landing Analysis: PLAN-14 — The process designer's ways in, left panel and head (with the PLAN-13 leftovers)

epic: ui-improvements-2
workstream: WS-03
pr: #888 (merge commit `ca5888a3`, merged 2026-12-19 through the merge queue, 26 files, +4445 −502: `ProcessDesigner.svelte`, `PlanView.svelte`, `BlockPalette`, routes and stores, two message packs, three e2e specs, three design documents)

> Landing record for one shipped plan, analysed 2026-12-19 from the lane's inbox message
> `rb-14-web-designer-ways-in-and-panel-001` (a lead, corroborated below against git, the PR, the review threads and Sonar).
> The message's `landing-check` reads `complete: false` (`total_tokens`, `plugin_version` unknown): the harness-gap defect (Open Defects F, OD 1), a recurrence.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Route, level, ways in | met; two tests weaker than they read | `level` is whitelisted to project, machine and compiled (`routes.ts:54-80,539-550,700-709`), `unit` is only encoded and matched by `units.find`; the call-target test cannot discriminate the level in force (L2-3); no test clicks _Open in the designer_ (L2-4). |
| D2 — Panel and drawer | met, with defects | tabs, named regions, Alt+O from the panel, Escape and focus-out are asserted; the drawer rule `@container designer (max-width: 63.99rem)` is read by no style test (L2-2); the drawer does not close after an act (L3-2). |
| D3 — Units tab and head | met | the 3 px bar is read from `<style>` through `stylesheetOf`; groups, `list-row`, `aria-current`, icon, level words and scope word asserted. |
| D4 — Palette | met | closed groups with a search, relation label, one Tab stop per list with arrow keys (`userEvent.tab`), cursor insert with an exact expectation; all can fail against the base. |
| D5 — About tab | met | Add-frontmatter guarded by `{#if !isReadOnly}`; the row key is `` `${index}:${entry.id}` ``, unique for duplicate ids because the index is in it. |
| D6 — Design and rendered check | partly | tab names, keys and drawer description match the code; two older sentences contradict it (L1-2, L1-3); the browser evidence (12 page and 8 drawer screenshots) is git-ignored. |
| **D7 — Nested running node in the rail** | **met by reading** (run log not checkable) | **(a)** the lane chose the spec's second option (the rail stays at the level it draws and marks the closest ancestor; the narrative names the nested node). **(b)** `railSelectedId` (`PlanView.svelte:1611-1624`): the selected node itself when the drawn level holds it, else its closest ancestor in the drawn level, else none; ancestors from `ancestorIdsOf` (`:1822`); `selectedId={railSelectedId}` at `:2183`. **(c)** default load: `fallbackNodeId` holds the nested running node (`:1379-1387`), the derived mark follows. **(d)** refresh: the branch at `:1190-1195` still sets only `fallbackNodeId`, the mark is derived on every render so it holds. **(e)** drilling in afterwards marks the node itself; drilling into an unrelated branch leaves the rail unmarked (untested, L2-7). **(f)** the test (`PlanView.test.ts:984-1143`) puts the running task in nested `execute.land` under a `planned` top-level `execute`, asserts the ancestor's `aria-current` and the narrative title on a default load and after a refresh, and goes red when `railSelectedId` is replaced by `selectedNodeId`; the first assertion of its second test is trivially true, its refresh half is not. The spec's named removal ("drill path left unset") belongs to the first option; the lane substituted this one (L1-1). |
| **D8 — The designer's rail and outline tested through the designer** | **met by reading, one clause partly** | **(a)** `ProcessDesigner.test.ts:3925` moves the textarea selection and asserts `aria-current` on the rail and the outline node of that state, the first not marked; it fails when `selectedId={activeStateId}` (`:2722`, `:2731`) becomes null or a constant on the first state (a constant on the second state would pass: a minor gap). **(b)** `:3959` serves `states` reversed and asserts the order in rail and outline. **(c)** the focus case now has `onSelect` move focus out and fails on the old order (`FlowRail.test.ts:118-147`, the order swapped in `FlowRail.svelte:179-184`); the writes-no-address cases use `pushState`/`replaceState` spies and fail only if the component itself writes history (L2-6). **(d)** `designer.spec.js:126-204` at 1440 and 390 px: rail and outline by role, Alt+O, Enter on a call asserts `unit=` and `level=machine`, no `waitForTimeout`; the clip check is weaker than the recurring defect (L2-1): partly. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the drawer close points, the `Tabs` overflow and PLAN-2's existing Tabs leftover at `ca5888a3`. Git-ignored evidence was neither accepted nor rejected.

- **Dispatch:** one read-only leaf — reason: 26 files, a new panel, a drawer, tabs and two appended leftover deliverables that had to be read clause by clause.
- **Verdict:** layer 1 (sound, two documents contradict the code); layer 2 (built as specified, D7 and D8 genuinely met, tests weaker than they read in four places); layer 3 (**two majors by reading, behaviour not rendered**, one already placed).

### Layer 1 — Specified

- **L1-1 (minor):** the spec's D7 mutation ("drill path left unset on the fallback") exists only for the first option; under the second option the mark and the narrative show different nodes (`execute` and `execute.land`), which the spec accepts.
- **L1-2 (minor, checked):** `process-designer.adoc:117` still says "one node per state in the order of the text", while `components.adoc` says the order the runtime structure returns and the D8 test asserts it.
- **L1-3 (minor, checked):** `process-designer.adoc:118` says Alt+O toggles the switch "from the rail and from the outline"; the panel is the third origin in code and test.
- **L1-4 (info):** the spec header still says six deliverables; D7 and D8 carry their Done-when in a trailing paragraph, each clause satisfiable.

### Layer 2 — Implemented

- **L2-1 (minor, checked):** the e2e clip check (`designer.spec.js:157-190`) does not inflate the box by the 4 px ring (`--focus-ring`), skips `overflow: hidden` and `clip` ancestors (the workspace is `overflow: hidden` from 45rem, `ProcessDesigner.svelte:3548`), asserts no ring is present, and audits only the rail and outline, not the panel or tabs.
- **L2-2 (minor, checked):** the 64rem three-column and 45rem phone rules are pinned (`ProcessDesigner.test.ts:2987-3030`); the drawer rule is pinned by no test.
- **L2-3 (minor, checked):** the call-target test (`:3158`) uses a target whose first level is its level in force, and `openUnit` falls back to the level in force for an unknown level: a regression that takes the first level stays green.
- **L2-4, L2-5, L2-7 (minor, checked):** no test clicks _Open in the designer_; an unknown `unit`, or `level=compiled` for a unit with no default level, falls back silently and rewrites the address; no PlanView test of the mark after drilling in.
- **L2-6, L2-8 (info):** the writes-no-address tests are weak guards (the spec allowed a router spy, the lane chose a history spy); outside the surface: `runtime.ts`, `AppRouter.svelte(.test.ts)`, `FlowRail.svelte` (a behaviour change for every consumer, needed for D8(c)), `OutlineTree.test.ts`, two e2e specs, `components.adoc`, and `ProjectExplorerView.svelte` moving setup loads to a new `setupGeneration`.

### Layer 3 — Correct

- **L3-1 (major, checked in code, ring not rendered; already placed):** the left panel uses the shared `Tabs`: `.tabs` has `overflow-x: auto` (`Tabs.svelte:167`, so `overflow-y` is also `auto`) and `.tabs__tab` has `padding: var(--space-2) 0` (`:178`), no inline padding; the global focus ring is a box-shadow outside the box (`base.css:80-86`), so it is clipped at the strip's edges. This is the **pre-existing shared defect already recorded from PLAN-9 and placed in PLAN-2 D8 (Tabs focus ring)**; the designer panel now reaches it. PLAN-2 D8 covers the fix; the designer panel's ring check is in PLAN-15 D8 (c).
- **L3-2 (major, checked, re-read; behaviour not rendered) — the drawer stays open after an act:** `drawerOpen = false` is written at `ProcessDesigner.svelte:1576` (Escape), `:1613` (focus-out) and `:1627` (outside click) only; `openUnit` (`:967`) and `startFromCopy` (`:1008`) never set it, and the row menu returns focus to its own trigger inside the panel, so neither focus-out nor click-outside fires. Below the container width of 64rem the drawer therefore stays over the text that was just opened (up to 90% of the text pane at 390 px) until Escape. No test asserts the close.
- **L3-3 to L3-8 (minor, checked in code, not rendered):** the confirm and leave dialogs render outside the panel, so opening one closes the drawer by focus-out and Cancel returns focus into a `display: none` panel; `aria-controls="designer-panel"` references no id and the opener and the first tab share the name "Units"; the `panel-open` button is `min-block-size: 24px` with no phone rule, the only way into the panel at 390 px (L3-5, placed); a row menu near the panel's bottom edge is clipped by `.designer__panel` (`overflow-y: auto`); `.designer__unit-name` is a flex row with `text-overflow: ellipsis` (does not apply to flex items); in `BlockPalette` a group cannot be toggled while a search is active, and an open group's toggle is `tabindex=-1`.
- **L3-9 (minor, checked):** `designer.panel.about=Über` is a bare preposition as a tab label and `designer.panel.label=Einheiten, Bausteine und Über` is not a sentence; wrong rather than unpolished (placed with PLAN-15 D8 because PLAN-11 is full).
- **L3-10 to L3-12 (info):** no path or request injection (`unit` is matched by `units.find(name === unitId)`, `level` is whitelisted; no `innerHTML`, `{@html}`, `waitForTimeout` or `NOSONAR` in the diff); Insert inserts the template verbatim at the cursor, the Insert buttons are `tabindex=-1` with the detail pane's Insert as the keyboard route (documented); listeners are attached with `{@attach}` and cleaned, the Tabs ARIA wiring is sound.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No `innerHTML`/`{@html}`; no timer wait; ES modules | conforms | none in the diff. |
| Web skills as constraints | claimed | "skills added: svelte-core-bestpractices, modern-web-guidance"; guides tabs, responsive-design, light-dismiss-a-dialog named; not checkable. |
| A test must be able to fail | mostly conforms | D7 and D8 can fail; L2-1 to L2-3, L2-6 weak. |
| Zero Sonar findings on new code | conforms | gate passed, 0 new issues, 0 hotspots, 95.3% new coverage, 0.0% duplication (SonarCloud comment of PR 888). |
| Reviews | conforms | 38 threads of 38 resolved; CodeRabbit reviewed `0f657c6`, `2351b19`, `a628f57`, `cb057d7`, not the last head `8bbf3043` (one review is the rule). |

## Minors kept here (no deliverable)

L1-4, L2-4 to L2-8, L3-3, L3-4, L3-6 to L3-8, L3-11, L3-12 (L3-10 needs no action). L1-3's sentence falls under PLAN-2's Alt+O sweep as well as PLAN-15 D8 (d).

## Metrics and Anomalies

- `landing-check`: `complete: false` (`total_tokens`, `plugin_version` unknown; opencode, `deepseek-v4.1-flash/high`): the harness gap, a recurrence.
- Eight deliverables, eight reported done; two self-review rounds; the lane's own D8 evidence is `mutation-after` as the spec said.
- **The late-appended deliverables are the point of this record:** unlike PLAN-8's D7, PLAN-14's D7 and D8 were read clause by clause and are met; the one place they fall short is the e2e clip check (L2-1).

## Routing and Merge Behavior

- 15 checks succeeded, 6 skipped; Sonar green; merged by the merge queue.

## Reconciliation Actions

- Row `PLAN-14`: `shipped`, `pr=888`, `landing=landings/PLAN-14.md`, `plan_marshall_plan_id=rb-14-web-designer-ways-in-and-panel`; the pair archived.
- **Leftover placed (`corpus append-deliverable`, determinate):** **PLAN-15 D8** the drawer closes after an act and its opener is reachable on the phone, the guards can fail, the document tells the truth, the German tab label (L3-2, L3-5, L2-1 to L2-3, L1-2, L1-3, L3-9); PLAN-15 is at the cap of eight now. L3-1 is PLAN-2 D8 (already placed).

## Follow-Ups

- PLAN-15 and PLAN-2 (edges: PLAN-13, 14, 15) and PLAN-11 (shares 7 code files with the shipped PLAN-14, still 8 German catalogue files with the running PLAN-26) are read in the emit step.

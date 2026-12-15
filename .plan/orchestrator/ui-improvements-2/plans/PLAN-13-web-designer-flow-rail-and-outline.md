# PLAN-13: The flow drawn — the flow rail and the outline, in the designer and the plan view

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-12's design review of the process designer (`doc/claude_review/ux/designer-redesign-2026-12.adoc`, PR #836),
> inbox message `claude-designer-redesign-001` (cluster DR-1, the flow rail and the outline, first step), kind `finding`, drained the same day. The operator decided the design
> (OP-1, OP-3, OP-4, OP-7a, OP-7b) and approved the two new components (the flow rail, SVG, no library; the outline tree) and the two new icons. This spec is SELF-SUFFICIENT.
> **It adds no dependency.** Six deliverables, the cap. Findings are PLAN-12's reading at `9635b8dd`; the orchestrator re-read the claims below at the same commit (Claim Labels).
> The arcs, the following of a transition and the plan view's edges need a field from `pm-mcp-core` that is not served: they are NOT here (cluster DR-4, held, see Dependencies and Sequencing).
> Fifth grill run (2026-12-15): runs after PLAN-9; _Flow_ is the desktop default and _Outline_ the phone default, the choice remembered per browser; no `F6` binding and no `F6` browser check; `NodeNarrative.svelte` leaves the Expected Surface; Deliverable 4 is named in two parts with their own Done-when; new `de` strings cite the German rule set of PLAN-11.
> Sixth pass (2026-12-15): Expected Surface adds `storage.ts` (where the _Flow_ / _Outline_ choice is stored); the stale `F6` hypothesis mention is gone.

## Objective

Neither the designer nor the plan view draws a flow. The designer's structure is a list of state buttons that appears only after _Validate_; a call is text and cannot be opened;
entries and exits are bare names; a finding marks a state by a red rule on its first line only. The plan view's process is an indented containment tree of `div` rows with no tree
semantics and no arrow keys; three nested sub-workflows squeeze into 290 px; the composed process in the designer is a wrap of chips each labelled "phase · planned".
Draw the flow as a **rail** beside the text: one node per state, in text order, joined by a quiet order line with no arrow heads; the same rail per phase in the plan view's
_Process_ tab; and give both a text equivalent, an **outline** that is a real tree, one switch away (_Flow_ / _Outline_). Every node is reachable and operable with the keyboard
alone, a sub-workflow is opened one step down with a visible way back, and a person who cannot use the drawing gets the outline. Test-first throughout.

## Deliverables

1. **Entry and exit icons**
   - What: two new icons in the workflow family for an entry and an exit (`flow-entry`, `flow-exit`), the two SVG assets, their registration, and their rows in the catalogue of `workflow-visual-language.adoc`. The icons replace the arrow `→`, the `◂` and the `↳` glyphs of the structure (OP-7b), with the catalogue words as names.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `workflowIcons` test asserts the two ids `flow-entry` and `flow-exit` literally, in `WORKFLOW_ICON_IDS` and as files of the icon directory, and fails first because neither exists (the present test is only self-consistent and stays green without a literal id); the catalogue rows of `workflow-visual-language.adoc` carry both (evidence order: `test-first`).
2. **The outline tree component**
   - What: a new `OutlineTree` component: the text equivalent of a flow. `role="tree"` with `treeitem` rows carrying `aria-level`, `aria-expanded` where a row opens, `aria-current` on the selected row; the tree keys (arrows move and open/close, `Home`/`End`, `Enter` on a call's link opens the called unit through today's route and writes no address: PLAN-14 owns the `unit=` / `level=` change of the address and its tests); one Tab stop for the whole tree, roving focus inside. Each outcome is shown as its words without a link and each entry by its name only: the runtime serves no target state and no bound state yet, so those links belong to the DR-4 client plan (not staged, see `requests/REQ-1-core-flow-fields.md`), not to this plan. In the designer it replaces the structure list.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: an `OutlineTree` test asserts `role="tree"`, `treeitem` rows with `aria-level`, `aria-expanded` on a `treeitem` row (the toggle's `aria-expanded` is already asserted in `PlanView.test.ts` and passes today, so an assertion on a toggle is no evidence), the arrow keys with `userEvent`, `Enter` on a call's link opens the called unit through today's route (the test asserts no address change; the address assertion is PLAN-14's), an outcome and an entry carry no link, one Tab stop and `aria-current` on the selected row; a `ProcessDesigner` test asserts the outline replaces the structure list (evidence order: `test-first`).
3. **The flow rail, first step, in the designer**
   - What: a new `FlowRail` component beside the text (SVG drawn by Svelte markup, state ids and outcome words as `{expression}` text, no library). One node per state in text order: its id; for a call the called unit's own icon and name with _Open_ (which opens the called unit through today's route and writes no address; PLAN-14 owns the address change), for a side job the job's icon and name; the states joined by a quiet order line with no arrow heads; each node's outcome words in a third row; entries and exits as pills with the two new icons. A finding inside any of a state's lines marks the node: `danger` border, `✗` and the rule. The cursor in the text selects its node (`aria-current`); choosing a node moves the text cursor without taking the focus out of the rail. The cursor's node, a finding's node (DE-09) and `Enter` on a node all keep today's lookup of each state's first line (the state ids come from the runtime's structure and the client finds the line that opens each, `ProcessDesigner.svelte:221-236`, read at `f98fb91f`); it reads no outcome and no binding from the text. No field of core is needed. NOTE: today a finding marks a state on the state's FIRST line only (`ProcessDesigner.svelte:328-331` and `1474-1476`); marking the state whose range holds the finding's line (`stateRanges` already carries each range's `end`) is this deliverable's change, not existing behaviour. A switch _Flow_ / _Outline_ (`Alt`+`O`, from the rail and the outline; never inside the text editor, where an Alt-only key composes a character on macOS). **Defaults (the operator, 2026-12-15):** _Flow_ is the default on the desktop and _Outline_ is the default at the phone width; the choice is remembered per browser in the existing browser-local preferences (`browserStorage()` of `pm-web-app/src/lib/utils/storage.ts`, a key of its own beside `pm_rail_collapsed`, one choice for the designer and the plan view); a remembered choice wins over the width default. This plan owns the `Alt`+`O` key and this is its single definition: PLAN-14 only wires its left panel's named region into this rule and adds no second meaning.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `FlowRail` test asserts one node per state in text order, the call's unit icon and _Open_, the entry and exit pills, `✗` and the rule on a node with a finding in any of its lines (the present code marks the first line only), `aria-current` on the cursor's node and that choosing a node keeps the focus in the rail; a `ProcessDesigner` test asserts the _Flow_ / _Outline_ switch, that `Alt`+`O` fires it from the rail and from the outline, and that `Alt`+`O` does nothing when the focus is in the text editor, that the switch opens as _Flow_ on a desktop width and as _Outline_ at the phone width with nothing stored, and that a stored choice wins and is written on a change; the focus ring is asserted by class or `aria-current`, never by a computed style, which a test environment without the component's CSS cannot show (evidence order: `test-first`).
4. **The plan view's _Process_ tab as the rail** (two parts, each with its own Done-when, so that one failure does not block the other: **4a** the rail and the way one step down, **4b** the outline and the leaf tasks)
   - What: the same rail per phase in the plan view (icon, name, state as glyph and word, duration; a running bar in `--color-running`); a sub-workflow opens one step down with the path and _Back to …_; the same _Flow_ / _Outline_ switch (defaults and memory as in Deliverable 3), the outline a `role="tree"` with the tree keys. The rail opens a node's panel through today's props: `NodeNarrative.svelte` is PLAN-11's and is not touched here. The plan view's head folds nothing here (PLAN-9 folds it at the phone width). The running node leaves the brand colour for the state token: this deliverable owns DE-32's running node alone (the operator, 2026-12-14; PLAN-11 does not touch it). Site ownership, one owner per site: this plan owns everything INSIDE the process tree and the outline (the rail, the leaf-task rows, the running node's colour, `StatusLabel` in place of the undefined badge classes there); PLAN-11 owns every site outside them and does not touch these. The plan's process tree leaves PLAN-5 (decision Q1): its rows take PLAN-5's list rule (a row separated by structure), and the rail's phases and the outline's rows carry that separator's markup. **The tree's leaf tasks (the operator, 2026-12-14):** today each node lists its `leaf_tasks` as rows with the undefined classes `badge badge--state badge--state-*` and `badge badge--warning` (`PlanView.svelte:1944,1948`, inside the tree this deliverable replaces); the outline shows them as `treeitem` rows under their node with the app's `StatusLabel`, the rail node shows their count, and the undefined classes go with the old tree (PLAN-11 Deliverable 1 keeps only `NodeNarrative.svelte:181` and the activity log's `tool-failed` marker).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: **4a (the rail):** a `PlanView` test asserts the rail with glyph and word per phase, a sub-workflow opened one step down with _Back to …_ and the return of the focus to the opener, `Escape` going back exactly one step (and `Alt`+`←` bound to nothing), the rail's phases carrying the list rule's separator markup, and that the running bar's token is read from the `<style>` source of the component, as `views/theme.test.ts` does, because a computed style reads nothing without the component's CSS; **4b (the outline and the leaf tasks):** a `PlanView` test asserts the outline as a tree whose rows carry the list rule's separator markup, a node's leaf tasks as `treeitem` rows with `StatusLabel` and no class `badge`/`badge--*` on any row of the process tree and the outline (the node panel `NodeNarrative` and the activity log's `tool-failed` marker stay with PLAN-11 Deliverable 1, so the assertion is scoped to the tree and the outline); the separator and the badge-free rows are asserted by a class or element, never a computed style (evidence order: `test-first`).
5. **The composed process as the rail**
   - What: the designer's band shows the composed process with the plan view's rail, every node _planned_, the nodes left out in a group with their reasons, the scope named in words. This replaces the wrap of chips that reads "phase · planned" on every node.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test asserts the composed preview draws the shared rail with every node planned, the left-out group with its reasons and the scope in words (evidence order: `test-first`).
6. **The design and a rendered check**
   - What: `components.adoc` carries the two components and the selection rule (the ground plus a 3 px brand bar on a selected row, the ring on a selected node: OP-7a); `process-designer.adoc` `#edit` and `#editor` carry the rail, the switch and the outline; `plan-view-interaction.adoc` carries the rail, the one step down and the way back; `process-designer-texts.adoc` carries the new strings in `en` and `de`. The keys are written as decided (see Standing Constraints, Keys): no `Alt`+`←`, no `F6` (the regions are reached as named landmarks). A browser check of the designer and of the plan view at 1440, 1024 and 390 px, `en` and `de`, light and dark.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when: the four documents carry the rules and the strings named above, and the landing report names each place checked in the browser and what was seen (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **The design is decided; the build follows it.** The operator decided OP-1, OP-3 (read only: every edit is made in the text), OP-4 (the rail replaces the tree in the plan view's _Process_ tab, the outline one switch away), OP-7a and OP-7b and approved the two components and two icons. The agreed design is `doc/claude_review/ux/designer-redesign-2026-12.adoc` (PR #836: read it from the merged `main`), sections "The Agreed Design", `#agreed-flow`, `#agreed-outline`, `#agreed-plan`, `#agreed-colours`, `#agreed-texts`, `#agreed-new`. A question the document leaves open is the operator's: stop and report, never decide it in the code.
- **New components: `FlowRail` and `OutlineTree` only**, approved. SVG drawn by Svelte markup, no library, no dependency, no `{@html}`. A third component, or a dependency, is the operator's decision: stop and report. Both components render text only through `{expression}`.
- **Keys (decided by the operator 2026-12-14; binds over the agreed design where they differ).** `Alt`+`←` is NOT bound: it is the browser's Back on Windows and Linux; going back one step is `Escape` plus the visible _Back to …_ button. `F6` is never bound (decided 2026-12-15): the browsers use it to move the focus to the address bar, and the regions are reached as named landmarks; the plan runs no `F6` browser check and the documents state no `F6` binding. `Alt`+`O` is this plan's key and has one meaning, the _Flow_ / _Outline_ switch: it fires from the rail and the outline, never inside the text editor; PLAN-14 wires its left panel's named region into this rule and adds no second meaning. The plan's global key (`Alt`+`O`) is bound on the element, and PLAN-2's sweep moves it later into `pm-web-app/src/lib/components/shortcuts.ts`. A key of one widget (the tree's arrows, `Enter`, `Escape` inside the rail or the outline) stays on the element, as PLAN-2 Deliverable 3 rules. Any other key a browser or a screen reader owns is reported, not bound.
- **German texts (the operator, 2026-12-15).** Every new `de` string of this plan follows the German rule set of PLAN-11 (its Standing Constraints: the _du_ imperative for sentences and instructions, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text labelled as the runtime's) and is pinned with a literal expected value in the plan's catalogue test; the rule is cited here, not repeated.
- **A test that cannot fail is not evidence.** CSS is not loaded by the component tests: a ring, a bar or a token is asserted by class, by `aria-*` or by reading the component's `<style>` source (`views/theme.test.ts` is the pattern), or in the browser check; never by a computed style that reads empty.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20130 PM_WEB_PORT=20131 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20130`, app `20131` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED (re-read by the orchestrator at `9635b8dd`): `WorkflowStructureState` is `{id, kind, outcomes: string[], calls: string[]}` with no target and no line (`pm-web-app/src/lib/api/client.ts:1540-1545`); `PlanView.svelte` and `NodeNarrative.svelte` carry no `role="tree"`, `treeitem` or `aria-level`; `PlanView.svelte:2879-2881` paints the running node with `--color-brand` and the file has no `--color-running`, which only `StatusLabel.svelte:65` uses; `ProcessDesigner.svelte` has no debounce or timer
- HYPOTHESIS (verify at the outline, found by the landing read of PLAN-12): the `outcomes` strings of the real runtime may carry the target as text (the Javadoc example of `WorkflowValidationResult.StructureState` is `done → finalize.review`), while the mock's designer scenario serves `done (success)`. The outline shows each outcome's words as served and never parses them for a target (the design forbids it, `process-designer.adoc:119`); the outline test must pass with both shapes.
- OBSERVED (read by a sub-agent, cited file and line): task rows use the classes `badge`, `badge--state-*`, `badge--warning`, `badge--danger` (`PlanView.svelte:1944,1948,2122`, `NodeNarrative.svelte:181`) and no stylesheet defines them (DE-32: the sites inside the process tree and the outline, `PlanView.svelte:1944,1948`, are PLAN-13's; `NodeNarrative.svelte:181` and the `tool-failed` marker at `:2122` are PLAN-11's); the composed nodes are hard-coded `plan.node.kind.phase` and `planned` (`ProcessDesigner.svelte:1523-1531`); a finding marks only the first line of a state (`findingLines[stateRangeStart]`, `:1474-1476`); the toggle's `aria-expanded` is asserted today in `PlanView.test.ts:683,1070,1372`
- OBSERVED: `FlowRail.svelte` and `OutlineTree.svelte` exist nowhere; the icon directory `pm-web-app/src/lib/icons/workflows/` holds 40 files and no entry or exit icon; `Tabs.svelte`, `RowMenu.svelte`, `EmptyState.svelte` exist
- HYPOTHESIS (PLAN-12's walk, not shown by reading; verify-at-outline): the 290 px squeeze of three nested sub-workflows, the measured widths, the contrast values, and the screenshots named in the evidence list; the key `Alt`+`O` does not collide with the browser or the screen reader
- Evidence: the screenshots and boards of the design session are in `.plan/temp/designer-review/shots/` and `.plan/temp/designer-redesign/boards/` of the main checkout (not committed): `W-W09-1440-en-light.png`, `W-W14-1440-en-light.png`, `W-W12-1440-en-light.png`, `W-W12-390-de-light.png`, `W-P02-1440-en-light.png`, `W-P03-1440-en-light.png`, the decided board `round-2-board.png`

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/FlowRail.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/components/FlowRail.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/components/OutlineTree.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/components/OutlineTree.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/icons/workflows/flow-entry.svg` (new)
- OBSERVED: `pm-web-app/src/lib/icons/workflows/flow-exit.svg` (new)
- OBSERVED: `pm-web-app/src/lib/icons/workflowIcons.ts`
- OBSERVED: `pm-web-app/src/lib/icons/workflowIcons.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/utils/processNode.ts`
- OBSERVED: `pm-web-app/src/lib/utils/storage.ts` (`browserStorage()`, where the _Flow_ / _Outline_ choice of Deliverable 3 is stored per browser; read and written through the existing preferences, no new store)
- OBSERVED: `pm-api/src/main/resources/messages/designer.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/designer.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties`
- OBSERVED: `doc/design/web-app/components.adoc`
- OBSERVED: `doc/design/web-app/process-designer.adoc`
- OBSERVED: `doc/design/web-app/process-designer-texts.adoc`
- OBSERVED: `doc/design/web-app/plan-view-interaction.adoc`
- OBSERVED: `doc/design/web-app/workflow-visual-language.adoc`
- OBSERVED: `pm-web-e2e/tests/designer.spec.js`
- OBSERVED: `pm-web-e2e/tests/plan-view.spec.js`

## Dependencies and Sequencing

- Depends on: PLAN-5, PLAN-9
- Runs after PLAN-9 (it shares `PlanView.svelte` with PLAN-9's head fold, which this plan's _Process_ tab rail relies on: "The plan view's head folds nothing here"). PLAN-5 Deliverable 2, the list rule of `components.adoc` § Lists and rows, is a hard prerequisite: the rail, the outline and their rows use that rule. PLAN-5 leaves the designer's units and palette and the plan's process tree alone (the operator, 2026-12-14). The running node's colour (DE-32) and the badges inside the process tree and the outline are this plan's alone; PLAN-11 (which follows this plan) owns every site outside them. Run order: after PLAN-5 and PLAN-9, then PLAN-14, then PLAN-15, then PLAN-2.
- `Open` on a call node and `Enter` on a call in the outline open the called unit through today's route and write no address; the address change (`unit=`, `level=`) and its tests belong to PLAN-14.
- `ProcessDesigner.svelte`, its test and the designer's message files are shared with PLAN-14 and PLAN-15: the three run one at a time, in the order 13, 14, 15, then PLAN-2 (confirmed by the operator 2026-12-14; the phone's _Flow_ tab of PLAN-15 shows this rail).
- Not here, and held: cluster DR-4 (the arcs, following a transition, opening a call one step down, one scroll, the plan view's edges, the flow change in the confirmation). It needs two fields from `pm-mcp-core` (a state's `line` and its `transitions` with a target; the plan layout request) that the runtime does not serve. The client plan is staged when core serves the first (`requests/REQ-1-core-flow-fields.md` of this epic).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-13-web-designer-flow-rail-and-outline.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

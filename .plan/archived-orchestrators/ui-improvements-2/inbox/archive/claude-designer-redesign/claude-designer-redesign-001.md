envelope_version=1
sender_type=plan
sender_id=claude-designer-redesign
epic=ui-improvements-2
kind=finding
created=2026-12-13T20:53:52Z

# Finding cluster DR-1: The flow rail and the outline, first step, in the designer and the plan view

Source: PLAN-12, `doc/claude_review/ux/designer-redesign-2026-12.adoc` (walked at `9635b8dd`, before PLAN-5/9/10), sections
"The Agreed Design" (`#agreed-flow`, `#agreed-outline`, `#agreed-plan`, `#agreed-colours`, `#agreed-texts`, `#agreed-new`).
Decided by the operator on 2026-12-13 (OP-1, OP-3, OP-4, OP-7a, OP-7b; the new parts approved).

**Findings:** DE-01 (major, leads; first step), DE-02 (major; first step), DE-05 (major), DE-09 (major), DE-18 (minor), DE-31 (minor).

**What a person sees.** Neither the designer nor the plan view draws a flow. The designer's structure is a list of state
buttons that appears only after _Validate_; calls are text and cannot be opened; entries and exits are bare names; a finding
marks a state by a red rule only. The plan view indents a containment tree of `div` rows with no tree semantics and no arrow
keys; three nested sub-workflows squeeze into 290 px. The composed process is a wrap of chips each labelled "phase · planned".

**The agreed design (first step, without core's new field — DR-4 carries the rest).** A flow pane beside the text draws the
unit as a rail: one node per state (id; the called unit's own icon and name with _Open_, or the side-job icon and the job), the
states in text order joined by a quiet order line with no arrow heads, each node's outcome words in a third row, entries and
exits as pills with two NEW icons (entry, exit). A finding inside a state's lines: `danger` border, `✗` and the rule. Selected
node: the focus ring; selected row: ground plus a 3 px brand bar. A switch _Flow_ / _Outline_ (`Alt`+`O`); the outline is a
`role="tree"` with the tree keys and is what a screen reader gets. The cursor selects its node (`aria-current`), choosing a node
moves the text cursor without taking focus. The plan view's _Process_ tab: the same rail per phase (icon, name, state glyph +
word, duration; running bar in `--color-running`), a sub-workflow opens one step down with a path and _Back to …_, and the same
_Flow_ / _Outline_ switch. The composed process in the designer's band uses the plan view's rail, every node planned, the
left-out nodes with their reasons, the scope in words. The operator approved two new components (the flow rail, SVG, no library,
no dependency; the outline tree) and two new icons.

**Proposed deliverables (one plan, six deliverables).**
1. Entry and exit icons — Done when: `workflowIcons.test.ts` fails first on the two missing ids, then passes with the assets and
   the catalogue rows in `workflow-visual-language.adoc` (test-first).
2. The outline tree component — Done when: an `OutlineTree` test asserts `role="tree"`, `aria-level`, `aria-expanded`, the arrow
   keys, `Enter` on a link and `aria-current` on the selected row; a `ProcessDesigner` test asserts the outline replaces the
   structure list (test-first).
3. The flow rail, first step, in the designer — Done when: a `FlowRail` test asserts one node per state in text order, the call's
   unit icon and _Open_, the entry and exit pills, the `✗` and rule on a node with a finding in any of its lines (DE-09), the ring
   on the cursor's node and that choosing a node keeps the focus in the rail (DE-18), and the _Flow_ / _Outline_ switch
   (test-first).
4. The plan view's _Process_ tab — Done when: a `PlanView` test asserts the rail with glyph and word per phase, the running bar in
   the running token, a sub-workflow opened one step down with _Back to …_ (DE-31), and the outline as a tree (test-first).
5. The composed process as the rail — Done when: a `ProcessDesigner` test asserts the preview draws the plan view's rail with
   every node planned, the left-out group with reasons and the scope named in words (DE-05) (test-first).
6. The design and a rendered check — Done when: `components.adoc` (the two components, the selection rule),
   `process-designer.adoc#editor`, `plan-view-interaction.adoc` and `process-designer-texts.adoc` carry the agreed rules, and a
   browser check of the designer and the plan view at 1440/1024/390, `en`/`de`, light/dark is in the landing report (none).

**Expected surface** (swept against the tree at `9635b8dd`; new files marked):
- `pm-web-app/src/lib/components/FlowRail.svelte` (new), `pm-web-app/src/lib/components/FlowRail.test.ts` (new)
- `pm-web-app/src/lib/components/OutlineTree.svelte` (new), `pm-web-app/src/lib/components/OutlineTree.test.ts` (new)
- `pm-web-app/src/lib/icons/workflows/flow-entry.svg` (new), `pm-web-app/src/lib/icons/workflows/flow-exit.svg` (new)
- `pm-web-app/src/lib/icons/workflowIcons.ts`, `pm-web-app/src/lib/icons/workflowIcons.test.ts`
- `pm-web-app/src/lib/views/ProcessDesigner.svelte`, `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- `pm-web-app/src/lib/views/PlanView.svelte`, `pm-web-app/src/lib/views/PlanView.test.ts`
- `pm-web-app/src/lib/components/NodeNarrative.svelte`, `pm-web-app/src/lib/utils/processNode.ts`
- `pm-api/src/main/resources/messages/designer.en.properties`, `pm-api/src/main/resources/messages/designer.de.properties`
- `pm-api/src/main/resources/messages/plan_view.en.properties`, `pm-api/src/main/resources/messages/plan_view.de.properties`
- `doc/design/web-app/components.adoc`, `doc/design/web-app/process-designer.adoc`, `doc/design/web-app/process-designer-texts.adoc`,
  `doc/design/web-app/plan-view-interaction.adoc`, `doc/design/web-app/workflow-visual-language.adoc`
- `pm-web-e2e/tests/designer.spec.js`, `pm-web-e2e/tests/plan-view.spec.js`

**Order with staged plans.** After PLAN-5 (its D4 lists the designer's units and palette and the plan tree among the lists it
separates), or PLAN-5 leaves those two views alone. Before DR-4 (which adds the arcs to this rail). PLAN-11 takes DE-32 (the
running node's colour) as a fold; if DR-1 runs first it carries that rule. New components and icons: approved by the operator
2026-12-13.

**Evidence** (`.plan/temp/designer-review/shots/` of the PLAN-12 worktree, moved to the main checkout's `.plan/temp/`):
`W-W09-1440-en-light.png`, `W-W14-1440-en-light.png`, `W-W12-1440-en-light.png`, `W-W12-390-de-light.png`,
`W-P02-1440-en-light.png`, `W-P03-1440-en-light.png`; the decided board `.plan/temp/designer-redesign/boards/round-2-board.png`.

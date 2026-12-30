# PLAN-14: The process designer — ways in, the left panel and the head

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-12's design review of the process designer (`doc/claude_review/ux/designer-redesign-2026-12.adoc`, PR #836),
> inbox message `claude-designer-redesign-002` (cluster DR-2, ways in, the left panel and the head), kind `finding`, drained the same day. The operator decided the design
> (OP-5, OP-7a). This spec is SELF-SUFFICIENT. **It adds no dependency and no component** (`Tabs` and `RowMenu` exist). Six deliverables, the cap. Findings are PLAN-12's reading at `9635b8dd`;
> the orchestrator re-read the claims below at the same commit (Claim Labels).
>
> Fifth grill run (2026-12-15): follows PLAN-8 and runs after PLAN-9 (edges recorded); `level=compiled` is the wire's `default` level, read-only, offered for any unit, and a call target opens at its `level_in_force` (Deliverable 1, with a Done-when that fails today); the German rule set of PLAN-11 is cited for new `de` strings.

## Objective

Two of the three ways into the designer are missing — a project's _Process_ section and the machine settings' list of units — and the third is one head link on the plan; the address
cannot name a unit or a level. The units are one flat list without groups or level rows, and the head names a level as a scope, not the open unit's level. _Insert_ appends a block at the end of
the text, the palette's search never closes a group, link relations are titled "parameters", the palette costs 25 Tab stops. Nine frontmatter fields push the structure out of the first screen
and carry no finding marks. Two `complementary` landmarks have no name. Give the designer one left panel with three tabs (_Units_, _Building blocks_, _About this unit_), the three ways in and a
route that names the unit and its level. Test-first throughout.

## Deliverables

1. **The route and the two ways in** (a project's _Process_ section and the machine settings' list of units; the plan node's _Open in the designer_ is dropped, Q10, and waits on `requests/REQ-1-core-flow-fields.md` item 3)
   - What: the route is `/designer?project=&unit=&level=` (`process-designer.adoc#where-it-opens` names `unit` and `level` already; `routes.ts` carries `project` only). `level` takes `project`, `machine` and `compiled`. `compiled` in the route is the wire's `default` level (the `level` of a `WorkflowUnitLevel`, `client.ts:1491-1496`; `LEVEL_ORDER = ['project', 'machine', 'default']`, `ProcessDesigner.svelte:832`): it opens the unit's compiled text read-only (no save, no remove offered) and is offered for ANY unit that has a `default` level, not only for compiled-only ones (the operator, 2026-12-14; 2026-12-15). A call target opens at its `level_in_force` from the units list (`unit.levels.find(entry => entry.level === unit.level_in_force)`, as `openUnit` does at `ProcessDesigner.svelte:465`), never at a level guessed from the route's default; an address with no `level` opens the level in force. A project's page gets a _Process_ section with _Open in the designer_; the machine settings get the list _Workflow units of this machine_ with _Open in the designer_. A plan's node does NOT offer _Open in the designer_ (the operator, 2026-12-14): `ProcessNode` carries no unit name and no source level (`client.ts:400-414`, `ProcessNode.java:26-38`; `processNode.ts:26-27` only guesses a name for the icon), so the field is asked of core as item 3 of `requests/REQ-1-core-flow-fields.md` and never guessed. This plan owns the call-node address change: _Open_ on a call node and `Enter` on a call in PLAN-13's outline and rail (which PLAN-13 builds without writing an address) write `unit=` and `level=` through the new route, so the browser's Back returns to the calling unit. The left navigation rail's entry and the plan's head link stay (PLAN-12's review did not name the rail entry; it exists, `shell/nav.ts:106`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `routes` test asserts `unit` and `level` in the built and the parsed address, `level=compiled` included, and a `ProcessDesigner` test opens a unit that also has a project or machine copy with `level=compiled` and asserts the compiled (`default`) text is shown read-only (no save, no remove offered), which fails today because the route carries no `level` and the designer always opens the level in force; a `ProcessDesigner` test opens a call target and asserts the text of its `level_in_force` and the address's `level` agreeing with it; a `ProjectExplorerView` test finds the _Process_ section with _Open in the designer_; a `SettingsView` test finds the list of units; a `ProcessDesigner` test asserts that _Open_ on a call node of the rail and `Enter` on a call in the outline set `unit=` and `level=` in the address, which fails first because PLAN-13 writes no address (evidence order: `test-first`).
2. **The left panel and the drawer**
   - What: one left panel with three tabs _Units_ / _Building blocks_ / _About_ (`Tabs`). The workspace measured on itself: from a `64rem` container three columns (panel `17rem`, text `minmax(20rem, 1fr)`, the flow pane `26.25rem`; `64rem` replaces today's `calc(62.5rem + 2px)` at `ProcessDesigner.svelte:2238`); below it, down to the phone switch, the panel becomes a drawer opened from the text pane's head (light dismiss: Escape, and focus leaving); the phone is the existing viewport switch `isPhone` (`max-width: 767px`, `ProcessDesigner.svelte:278`, read only, already covered by `designer.spec.js:311-318` at 600 px), with PLAN-15's four read-only tabs (OP-6) — this plan stops at the phone switch and leaves the phone to PLAN-15 (the operator, 2026-12-14: one mechanism, the one that exists). The frontmatter is no longer above the structure. Each pane is a named region. The panel's named regions wire into PLAN-13's `Alt`+`O` rule (PLAN-13 owns the key and its single definition, the _Flow_ / _Outline_ switch, never inside the text editor): from the left panel it fires that same switch, and this plan adds no second meaning to it.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test asserts the three tabs by `role="tab"`, the frontmatter no longer above the structure, and one name per region (no two unnamed `complementary` landmarks), and that `Alt`+`O` fires PLAN-13's _Flow_ / _Outline_ switch from the panel (no second meaning) and does nothing when the focus is in the text editor; the drawer's closing on Escape and on focus leaving is asserted with the drawer open, and the breakpoint (`64rem`) and the phone switch (`max-width: 767px`) are asserted by reading the component's `<style>` source as `views/theme.test.ts` does, or in the browser check, never by a computed style or a container query a test environment does not evaluate (evidence order: `test-first`).
3. **The units tab and the head**
   - What: units grouped (phases and project-owned, axis variants, recipes, compiled only), one line each with the unit's mapped icon, the level in force below it, the acts in the `RowMenu` (_Open_, _Start from a copy_, _Read_, _Remove…_) in place of the buttons on the row, the open unit with `aria-current`, the ground and a 3 px brand bar; _A new recipe_ at the top of the recipes. The head names the open unit and the level it came from; the scope select names _this machine's projects_. This deliverable takes VA-20 in full (moved here from PLAN-9 on the operator's word of 2026-12-14): at about 300 px "this machine's copy" wraps to three lines, "Remove…" is cut and "Remove…"/"Insert" read as text; the units become one line each with the acts in the `RowMenu`. The rows follow the list rule of `components.adoc` § Lists and rows (PLAN-5 Deliverable 2).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test asserts the groups, one line per unit with the mapped icon, the acts in a `RowMenu`, the selected row's `aria-current`, the level rows and the head's level and scope words (evidence order: `test-first`).
4. **The building blocks**
   - What: _Insert_ puts the block at the cursor, not at the end; the palette's search closes the groups without a match; a link relation is titled by its own word and keyed correctly, not "parameters"; one Tab stop per list with the arrow keys, instead of 25 Tab stops. The palette's block rows take the list rule of PLAN-5 (a row separated by structure, today an alternating tint only), as the units rows do in Deliverable 3, because PLAN-5 leaves the designer to this plan.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test sets the cursor mid-text and asserts the inserted block at that position (the present test asserts only `toContain`, so it passes for an append and is no evidence); a `BlockPalette` test asserts the closed groups and the `link_relation` label; a `BlockPalette` test asserts the block rows carry the list rule's markup (a structural separator class or element, never a computed style); a `BlockPalette` test with `userEvent.tab` asserts one Tab stop per list and the arrow keys moving inside it, other items at `tabindex="-1"` (evidence order: `test-first`).
5. **The about tab**
   - What: the frontmatter in the _About_ tab with a finding mark on a field that carries a finding; one row per entry and per exit of the unit with its description.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test asserts a field's finding mark and one row per entry and exit with its description (evidence order: `test-first`).
6. **The design and a rendered check**
   - What: `process-designer.adoc` `#what`, `#input`, `#entry`, `#layout`, `#frontmatter` and `#blocks` carry the agreed rules, and `#where-it-opens` names `compiled` as a read-only `level`. `#what` and `#input` name the units as a list with visible acts on each row today; PLAN-12's list of changed sections does not name them, but moving the acts into a menu contradicts them, so they change here. `process-designer-texts.adoc` carries the new strings in `en` and `de`; every new `de` string follows the German rule set of PLAN-11's Standing Constraints (cited by name, not repeated here). A browser check at 1440, 1024 and 390 px, `en` and `de`, light and dark.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when: the two documents carry the rules and strings named above, and the landing report names each place checked in the browser and what was seen (evidence order: `none`).
7. A plan opened on a nested running node marks that node's place in the rail, on a default load and on a refresh
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
8. The designer's rail and outline are tested through the designer, in order, with the cursor, and in a browser
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-18 from the landing analysis of PLAN-13, PR #883 merged as da4c7a1c, finding L3-2 (major, by reading) of landings/PLAN-13.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: defaultNodeSelection at PlanView.svelte:1379 returns the node holding the running task, and findRunningTaskNode recurses into sub_nodes, so the node can be nested; the refresh path at :1194 sets only fallbackNodeId and syncStaleNode selects the node without writing drillIds; drillIds is written only from the address (:1180), a drill step (:1693, :1705, :1710) and the jump drill (:1842); FlowRail marks aria-current only on the node whose id equals selectedId at the level it draws; the mock's running task sits on a top-level node, so no fixture shows it; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) A plan whose running task sits in a nested node, loaded without an address and refreshed while another node was held, draws the rail at the level of that node with the node marked aria-current, or marks the ancestor that leads to it at the level it draws (one of the two is chosen and stated in the landing report), and the narrative names the same node. A PlanView test with a nested running task asserts the marked node on a default load and after a refresh, and fails when the drill path is left unset on the fallback (evidence order: mutation-after, one removal run). The landing report names the test that went red and the removal that did it; (Provenance: folded in 2026-12-18 from the landing analysis of PLAN-13, PR #883 merged as da4c7a1c, findings L2-1, L2-2, L2-3 and L2-5 of landings/PLAN-13.md; read by the orchestrator's leaf at that merge: the wiring selectedId equals activeStateId of ProcessDesigner.svelte:1763 and the outline's state:activeStateId have no ProcessDesigner test, so changing it leaves the suite green; no designer test feeds a structure out of text order; the FlowRail case that keeps the focus in the rail passes for any component because user.click focuses a button, and the writes no address assertions of FlowRail and OutlineTree hold for any component that never touches location; pm-web-e2e/tests/designer.spec.js is in the plan's surface and was not changed, so no browser case covers the rail, the outline, Alt+O or the focus ring; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) A ProcessDesigner test moves the text cursor to another state and asserts aria-current on that state's node of the rail and of the outline, and fails when the wiring is changed to a constant; a ProcessDesigner test with a structure served out of text order asserts the order of the nodes the spec names; the two FlowRail cases that cannot fail are either made to fail for the component (the focus assertion after a call that moves it, the location assertion through a router spy) or removed with the designer-level twin named as the evidence. A Playwright case in designer.spec.js at 1440 and 390 px in en opens the designer, asserts the rail and the outline by role, switches with Alt+O, opens a called unit with Enter, and asserts that the keyboard focus ring of the focused node is not clipped (its box inside the box of every ancestor that scrolls); it has no waitForTimeout and no time-only setTimeout. The landing report names the removal that turned each case red.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **The design is decided; the build follows it.** The operator decided OP-5 (one panel with three tabs: _Units_, _Building blocks_, _About this unit_) and OP-7a (the ground plus a 3 px brand bar on a selected row). The agreed design is `doc/claude_review/ux/designer-redesign-2026-12.adoc` (PR #836: read it from the merged `main`), sections `#agreed-layout`, `#agreed-panel`, `#agreed-new`. A question the document leaves open is the operator's: stop and report. Where this plan and PLAN-15 describe the narrow layout differently, PLAN-15 (OP-6, four tabs) is the phone's, and this plan stops at the phone switch (viewport below 768 px).
- **Keys (the operator, 2026-12-14).** `Alt`+`O` is PLAN-13's key with one meaning (the _Flow_ / _Outline_ switch); this plan only wires the left panel's named region into that rule, binds it on the element like PLAN-13 and gives it no second meaning, and PLAN-2's sweep moves it later into `pm-web-app/src/lib/components/shortcuts.ts`. A key of one widget (the drawer's `Escape`, the lists' arrow keys) stays on the element, as PLAN-2 Deliverable 3 rules. An Alt-only key never fires in a text field.
- **No new component, no new dependency.** `Tabs` and `RowMenu` are the pieces. A new component or dependency is the operator's decision: stop and report.
- **A test that cannot fail is not evidence.** A container query, a breakpoint, a ring or a bar is not evaluated by the component tests; assert it by class, by `aria-*`, by reading the component's `<style>` source (`views/theme.test.ts` is the pattern) or in the browser check.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20140 PM_WEB_PORT=20141 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20140`, app `20141` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED (re-read by the orchestrator at `9635b8dd`): the route builds `/designer?project=<id>` only (`pm-web-app/src/lib/routes.ts:508-510`); the left navigation rail has an entry `designer` (`pm-web-app/src/lib/shell/nav.ts:106`)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: routes.ts:508-510 builds /designer?project= or /designer; nav.ts:106 has the entry
- OBSERVED (read by a sub-agent, cited file and line): `ProjectExplorerView.svelte` carries no link or section to the designer; `SettingsView.svelte:1098-1101` has one head button to the designer and no list of units; `PlanView.svelte:785-787,2297-2299` has the head link `/designer?project=<id>`; the units are one flat `each` (`ProcessDesigner.svelte:1240`); _Insert_ appends (`:579`) and the present test asserts only `toContain` (`ProcessDesigner.test.ts:362-369`); `Tabs.svelte`, `RowMenu.svelte` exist; `process-designer.adoc:45` names `unit` and `level` already
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: no designer reference in ProjectExplorerView.svelte; SettingsView.svelte:1096-1102; PlanView.svelte:785-787, :2297-2299; ProcessDesigner.svelte:1240, insertBlock :579; ProcessDesigner.test.ts:362-369
- HYPOTHESIS (PLAN-12's walk, not shown by reading; verify-at-outline): the 25 Tab stops of the palette, the 290/300 px column widths, the axe finding `landmark-unique`
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: visual or runtime behaviour: not readable from files (the PLAN-12 walk measurements)
- DECIDED (the operator, 2026-12-14): the route's `level` includes a read-only `compiled`; `process-designer.adoc` gives `project` and `machine` today and Deliverable 6 adds it
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: process-designer.adoc:45 gives level=project and level=machine only; the operator's decision itself is not checkable
- Evidence: `.plan/temp/designer-review/shots/` of the main checkout (not committed): `W-W01-1440-en-light.png`, `W-W02-1440-en-light.png`, `W-W03-1440-en-light.png`, `W-W05-1440-en-light.png`, `W-W05-1024-en-light.png`, `W-W11-1440-en-light.png`, `walk-results.json`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: all six named screenshots exist in .plan/temp/designer-review/shots/; walk-results.json is one level up

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/routes.ts`
- OBSERVED: `pm-web-app/src/lib/routes.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/BlockPalette.svelte`
- OBSERVED: `pm-web-app/src/lib/components/BlockPalette.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- OBSERVED: `pm-api/src/main/resources/messages/designer.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/designer.de.properties`
- OBSERVED: `doc/design/web-app/process-designer.adoc`
- OBSERVED: `doc/design/web-app/process-designer-texts.adoc`
- OBSERVED: `pm-web-e2e/tests/designer.spec.js`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/FlowRail.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-5, PLAN-8, PLAN-9, PLAN-13
- Note on the list above: PLAN-8 and "after PLAN-9" recorded 2026-12-15.
- PLAN-5 Deliverable 2 (the list rule of `components.adoc` § Lists and rows) is a hard prerequisite: the units rows and the palette's block rows use it. PLAN-13 builds the rail and the outline whose call nodes this plan's address change (Deliverable 1) and left panel (Deliverable 2) work with.
- The operator, 2026-12-14: VA-20 moved from PLAN-9 into Deliverable 3, so PLAN-9 does not build it; the plan still runs after PLAN-9 and PLAN-8 (declared above), which the operator decided on 2026-12-15.
- `ProcessDesigner.svelte`, its test and the designer's message files are shared with PLAN-13 and PLAN-15: the three run one at a time, in the order 13 (after PLAN-5), 14, 15, then PLAN-2 (confirmed by the operator 2026-12-14).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-14-web-designer-ways-in-and-panel.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

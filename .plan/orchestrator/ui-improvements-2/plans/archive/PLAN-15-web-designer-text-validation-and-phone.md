# PLAN-15: The process designer — the text, the validation, placing and the phone

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-12's design review of the process designer (`doc/claude_review/ux/designer-redesign-2026-12.adoc`, PR #836),
> inbox message `claude-designer-redesign-003` (cluster DR-3, the text, the validation, placing and the phone), kind `finding`, drained the same day. The operator decided the design
> (OP-6). This spec is SELF-SUFFICIENT. **It adds no dependency, no component and no route.** Six deliverables, the cap. Findings are PLAN-12's reading at `9635b8dd`;
> the orchestrator re-read the claims below at the same commit (Claim Labels).
>
> Fifth grill run (2026-12-15): runs after PLAN-9 (edge recorded); quiet validation is silent and never a gate, only the explicit _Validate_ announces and unlocks _Place…_ and _Compare…_ (Deliverables 1, 4); _Place…_ takes the unit under the header's name but the confirmation names the unit and level it replaces and the digest re-keys (Deliverable 4); on the phone the drawer opens read-only as a list of units (Deliverable 5); the German rule set of PLAN-11 is cited for new `de` strings.

## Objective

The designer's structure follows the text only after _Validate_, never after a pause although the design says it does (`process-designer.adoc` `#edit`: one second of pause). The
editor soft-wraps while the gutter numbers source lines, so after a wrapped line every number and `✗` stands beside the wrong row. The validation result is not announced; closing the
composed process drops the focus to the page; the band never opens or closes; with no project the stage reads "composed against" with no object; _Place…_ is disabled without a reason.
_Compare…_ does not validate against the target, and the unit placed is the one opened, not the one the text's header names. At 390 px the validation result lies under the bottom bar (_Show the
composed process_ cannot be pressed in `en`), the input choice is hidden, the text and the structure are one stacked column, and _Remove…_ and _Add_ stay offered under "Edit and place it on a
wider screen". Fix them. Test-first throughout.

## Deliverables

1. **Quiet validation**
   - What: the text is validated after one second without typing, quietly (no band opened, no focus moved); a structure older than the text says from which line (`designer.structure.not_parsed`, a key the code does not use today). **Stale answers (the operator, 2026-12-14):** the last request wins — each validate request carries a sequence number and an answer older than the latest request is dropped (today none is: `validate()` at `ProcessDesigner.svelte:792-810` overwrites `result` and `structure` with whatever lands, even after an edit or `openUnit`); no quiet request is sent while the text equals the last validated text. **Quiet means silent and not a gate (the operator, 2026-12-15):** a quiet validation announces nothing (no live-region text, no focus move, no band change) and does not unlock anything: _Place…_ and _Compare…_ stay disabled until the operator presses _Validate_, and only the explicit _Validate_ announces its result (Deliverable 3's live region) and unlocks them. A quiet answer only refreshes the structure and the line marks. The result already carries an "outdated" mark after an edit (`designer.validate.outdated`); the structure has none.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test with fake timers asserts that the validate request is not sent at 999 ms, is sent at 1000 ms after the last key, and that a second key resets the timer; that an answer arriving after a newer request is dropped and the newer one shown; that no request is sent when the text equals the last validated text; the stale mark with its line is asserted on the structure; that a quiet answer changes no live-region text and leaves _Place…_ and _Compare…_ disabled, and that only the explicit _Validate_ announces the result and enables them (evidence order: `test-first`).
2. **The gutter**
   - What: the editor does not wrap (`white-space: pre`, horizontal scroll) and one line-height property serves the gutter and the text, so each number and `✗` stands beside its own row. The register's PLAN-259 residue on the gutter line (`ProcessDesigner.svelte:1306-1307`) gets its failing test here.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test asserts the editor's non-wrapping setting by the attribute or by reading the component's `<style>` source (`views/theme.test.ts` is the pattern) and that one custom property is read by the gutter, the text and the scroll; a computed style is no evidence, since a test environment does not load the component's CSS and no layout; the row alignment is asserted by a browser check at 390 and 1440 px in `pm-web-e2e/tests/designer.spec.js` or in the landing report (evidence order: `test-first`).
3. **The band**
   - What: the validation band is closed by default (the stage words and a summary) and opens to the findings or the composed process; the summary is a live region that exists before its text changes; the opener has `aria-expanded` and gets the focus back after _Close_; the fourth stage names _this machine's projects_ when no project is chosen.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `WorkflowValidationResults` test asserts the live region present before the result arrives, the closed and open states and the scope words; a `ProcessDesigner` test asserts `aria-expanded` on the opener and the focus on it after _Close_ (evidence order: `test-first`).
4. **Placing**
   - What: _Place…_ disabled says why (_Validate first._); _Compare…_ validates against the target first and returns with a finding; the unit is placed under the name the text's header gives (the operator, 2026-12-15), but the confirmation names the unit AND the level it replaces at the target (or says that it creates a new unit there) and says when the header's name differs from the unit opened; the digest the placement sends is re-keyed to the header-named unit's text at the target level (not the opened unit's digest), so a placement over a unit changed meanwhile is still refused as a conflict.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test asserts _Compare…_ calls the validate request with the target and returns with a finding, the name from the header with its note, the unit and level named in the confirmation, the digest of the header-named target unit (not of the opened unit) in the placement request when the two differ, and the disabled reason (evidence order: `test-first`).
5. **The phone**
   - What: at 390 px the head stacks with the scope select and _Validate_; a note says the phone reads and does not edit; four tabs _Input_ / _Text_ / _Flow_ / _About_, read only; the result sits under the tabs and never under the bottom bar; no write act (no _Remove…_, _Add_ or _Insert_). The units drawer (PLAN-14's) opens on the phone read-only: a list of units to open and read, with no _Start from a copy_, _Remove…_ or _A new recipe_ act. The _Flow_ tab shows PLAN-13's rail and carries the same _Flow_ / _Outline_ switch as the desktop, defaulting to _Outline_ on the phone (the outline is the accessible text equivalent). This is the phone's layout, at the existing viewport switch `isPhone` (`max-width: 767px`, `ProcessDesigner.svelte:278`), not a `45rem` container (the operator, 2026-12-14); PLAN-14 stops there.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `ProcessDesigner` test at the phone width asserts the four tabs including _Input_ and no write act, that the drawer opens as a list of units with no write act, and that the _Flow_ tab carries the _Flow_ / _Outline_ switch with _Outline_ shown first and the rail one switch away; an e2e test at 390 × 844 asserts that the validation result and _Show the composed process_ lie above the bottom bar and can be pressed (evidence order: `test-first`).
6. **The design and a rendered check**
   - What: `process-designer.adoc` `#editor`, `#validate`, `#place` and `#phone` and `process-designer-texts.adoc` carry the agreed rules and keys in `en` and `de`; every new `de` string follows the German rule set of PLAN-11's Standing Constraints (cited by name, not repeated here). A browser check at 1440, 1024 and 390 px, `en` and `de`, light and dark.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when: the two documents carry the rules and strings named above, and the landing report names each place checked in the browser and what was seen (evidence order: `none`).
7. The outline names each row by its own label, the rail's long ids wrap at the phone, and the clip test sees the ancestors
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
8. The designer's drawer closes after an act and its opener is reachable on the phone, its guards can fail and its document tells the truth
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-18 from the landing analysis of PLAN-13, PR #883 merged as da4c7a1c, findings L3-1, L3-3, L3-4 and L2-4 of landings/PLAN-13.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: OutlineTree.svelte puts the whole subtree, a ul with role group, inside the li with role treeitem, which has no aria-label or aria-labelledby, so the name from content can include every descendant's text (what a screen reader announces was not shown by reading); the OutlineTree tests assert the name with a loose regular expression and cannot see it; FlowRail.svelte puts aria-label on plain div elements at about :349-352 and :375, where it is not announced; .flow-rail__label, .flow-rail__call-name, .flow-rail__job-name and .flow-rail__outcome carry no overflow-wrap, while .outline-tree__label does; the PlanView case that clips no focus ring only checks that the node has no overflow hidden and cannot see an ancestor scroll container; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) (a) Each outline row's treeitem is named by its own label (aria-labelledby the row element), and an OutlineTree test asserts the exact accessible name of a parent row and of a leaf row with a name computation (not a regular expression) and fails when the subtree's text is part of the name. (b) The text that FlowRail puts in an aria-label on a non-interactive div is reachable by assistive technology (a role that takes a name, or visible or visually hidden text), and a test fails when it is a bare label on a div. (c) A long unbroken dotted id wraps in the rail's label, call name, job name and outcome at 390 px, asserted by the rule from the component's style through stylesheetOf, and a Playwright check at 390 px asserts that the rail's box has no horizontal overflow with such an id. (d) The PlanView case about clipped focus rings walks every ancestor of a rail node up to the page and asserts that none that scrolls or clips has less padding than the ring's width, and fails when the padding of .plan-tree-panel is removed. The landing report names, per point, the test that went red and the removal that did it; (Provenance: folded in 2026-12-19 from the landing analysis of PLAN-14, PR #888 merged as ca5888a3, findings L3-2, L3-5, L2-1, L2-2, L2-3, L1-2, L1-3 and L3-9 of landings/PLAN-14.md; read by the orchestrator's leaf and the first one re-read by the orchestrator at that merge: ProcessDesigner.svelte sets drawerOpen to false only on Escape (about :1576), on focus-out (:1613) and on a click outside (:1627), and openUnit (:967) and startFromCopy (:1008) never set it, so below the container width of 64rem the drawer stays over the text that was just opened, up to 90% of the text pane at 390 px, until Escape; the panel-open button has min-block-size 24px with no phone rule while it is the only way into the panel at 390 px; the drawer rule @container designer (max-width: 63.99rem) is read by no style test; the call-target test uses a target whose first level is its level in force, so a regression that takes the first level stays green; the e2e ring check does not inflate the box by the 4px ring, skips overflow hidden and clip ancestors and does not visit the left panel or the tabs; process-designer.adoc:117 still says one node per state in the order of the text while components.adoc and the test say the order the runtime structure returns, and :118 names two origins of Alt+O where the code and the test have three; the German tab label designer.panel.about is the bare preposition Ueber; the line numbers are re-read at this plan's head before anything is built, a point that no longer holds is recorded, not built.) (a) Open, Read and Copy of a unit row close the drawer and return the focus to the opener, and a ProcessDesigner test below 64rem asserts both and fails when the close is removed. (b) The panel-open button is at least 44 px high on the phone, asserted from the component style through stylesheetOf, and fails when the phone rule is removed. (c) The drawer rule and the phone rule of the panel are read from the component style by a test that fails when the rule is removed; the call-target test uses a unit whose level in force is neither its first level nor the caller's level and fails when openUnit takes either; the e2e ring check inflates the box by the ring width, includes overflow hidden and clip ancestors, asserts that a ring is present, and visits the left panel and its tabs at 1440 and 390 px in en, with no waitForTimeout. (d) process-designer.adoc says the order the runtime structure returns and names the panel as the third origin of Alt+O. (e) The German tab label and the panel's label read as words and as a sentence-less label list a German speaker would write (du-imperative where an act, a noun where a tab), pinned literally in the catalogue test. The landing report names, per point, the removal that turned the test red.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **The design is decided; the build follows it.** The operator decided OP-6 (the phone: four tabs _Input_, _Text_, _Flow_, _About_, read only, _Validate_ in the head). The agreed design is `doc/claude_review/ux/designer-redesign-2026-12.adoc` (PR #836: read it from the merged `main`), sections `#agreed-text`, `#agreed-band`, `#agreed-place`, `#agreed-phone`. A question the document leaves open is the operator's: stop and report.
- **Keys (the operator, 2026-12-14).** A global key of this plan is bound on the element, and PLAN-2's sweep moves it later into `pm-web-app/src/lib/components/shortcuts.ts`. A key of one widget stays on the element, as PLAN-2 Deliverable 3 rules. An Alt-only key never fires in a text field. `Alt`+`←` is not bound anywhere in the designer (PLAN-13).
- **Timers.** The one-second validation is a timer in the component; a test waits on it with fake timers, never with a real wait. No `waitForTimeout`, no `setTimeout` that only passes time.
- **No new component, route or dependency.** A new one is the operator's decision: stop and report.
- **A test that cannot fail is not evidence.** CSS (a wrap setting, a breakpoint, a ring) and layout (a number beside its row) are not evaluated by the component tests; assert them by attribute, by reading the component's `<style>` source (`views/theme.test.ts` is the pattern) or in the browser check at the named widths.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20150 PM_WEB_PORT=20151 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20150`, app `20151` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED (re-read by the orchestrator at `9635b8dd`): `ProcessDesigner.svelte` has no timer or debounce; `validateWorkflow` is called only from `validate()` bound to the _Validate_ button (`:796`, `:1135`), while `process-designer.adoc:119` says the structure refreshes after a pause of one second
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: ProcessDesigner.svelte has no timer or debounce; validateWorkflow only at :1762 inside validate() bound at :2196; process-designer.adoc:120 still says a one-second pause; lines drifted
- OBSERVED (read by a sub-agent, cited file and line): a result is marked outdated after an edit (`ProcessDesigner.svelte:564`, `WorkflowValidationResults.svelte:58-60`) but the structure is not, and `designer.structure.not_parsed` is unused; the gutter renders one button per source line (`:1299-1323`) and the editor sets no wrap (`:1966-1976`, `TextArea.svelte:133-150`); _Compare…_ loads and diffs without a validate call (`:885-891`); the phone hides the intake (`{#if !isPhone}`, `:1169`)
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: afterEdit :1156-1158 marks the result outdated, WorkflowValidationResults.svelte:58-60 renders it, designer.structure.not_parsed only in catalogues and tests, gutter one Button per line :2658-2672, no wrap in editor CSS :3294-3306; lines drifted
- HYPOTHESIS (PLAN-12's walk, not shown by reading; verify-at-outline): the click that timed out at 390 px in `en`, the bottom bar covering the result, the measured heights, the screenshots named below
  - verdict: unverifiable | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: the 390 px click timeout, the bottom bar covering the result and the heights are runtime behaviour
- Evidence: `.plan/temp/designer-review/shots/` of the main checkout (not committed): `W-W05-1440-en-light.png`, `W-W05-390-en-light.png`, `W-W09-1440-de-dark.png`, `W-W12-390-en-light.png`, `DE-phone-validation-390-en-light.png`, `W-W12-390-de-light.png`, `W-W13-1440-en-light.png`, `W-W18-390-en-light.png`, `y-place-diff-1440-en-light.png`
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: all nine named PNGs exist in the main checkout's .plan/temp/designer-review/shots/

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkflowValidationResults.test.ts`
- OBSERVED: `pm-api/src/main/resources/messages/designer.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/designer.de.properties`
- OBSERVED: `doc/design/web-app/process-designer.adoc`
- OBSERVED: `doc/design/web-app/process-designer-texts.adoc`
- OBSERVED: `pm-web-e2e/tests/designer.spec.js`
- OBSERVED: `pm-web-app/src/lib/components/OutlineTree.svelte`
- OBSERVED: `pm-web-app/src/lib/components/OutlineTree.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/FlowRail.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-9, PLAN-13, PLAN-14
- Note on the list above: "after PLAN-9" recorded 2026-12-15.
- Independent of PLAN-6 to PLAN-11 except that it runs after PLAN-9, which also changes phone widths of other views (PLAN-5 leaves the designer alone, the operator 2026-12-14; PLAN-13 and PLAN-14 already follow PLAN-5).
- `ProcessDesigner.svelte`, its test and the designer's message files are shared with PLAN-13 and PLAN-14: the three run one at a time, in the order 13, 14, 15 (confirmed by the operator 2026-12-14), so the phone's _Flow_ tab shows PLAN-13's rail and its outline.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-15-web-designer-text-validation-and-phone.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

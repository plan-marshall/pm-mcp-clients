# Landing Analysis: PLAN-210 — The Designer at Tablet Width

epic: ui-improvements
workstream: WS-03
pr: #711 (merge commit `760ad480`, parent `518f1586` = #710)

> Landing record for PLAN-210 `web-designer-at-tablet-width`, a runbook-lane plan (sender `rb-210-web-designer-at-tablet-width`, message `…-001.md`, created 2026-12-04T03:40:31Z, `deliverables_done=4` of 4). Written after the message was checked against git and the merged tree (the message is a lead, never a fact). The diff touches exactly the 10 files of the Expected Surface (+261/−18). A level-3 read-only leaf read the diff in three layers.
> **The headline: the lane's grade is right: 4 of 4 met in behaviour. The red-run log of the unit tests is archived (`.plan/temp/210-d1-red-run.log`, cited in the PR body); the `contain: size` clause has no unit assertion and rests on the browser mutation. No blocker, no major. One minor behaviour gap nobody looked at: the 641 to 767 px band now shows two panes.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — panes on their own width | met | test-first for 6 tests plus the 767 test; `contain: size` is mutation-after (the page scrolls 2151 px without it) | `.designer` is `container-name: designer; container-type: inline-size`; `@container designer (min-width: calc(40rem + 1px))` gives two panes, `calc(62.5rem + 2px)` three; `@media 900px` is gone, `639` became `767` in the CSS and the script (`matchMedia` at `:254`); `100vh` replaced by `flex:1 1 auto; min-height:0; contain:size` |
| D2 — stage result in words | met | test-first | `WorkflowValidationResults.svelte`: passed and failed carry an `Icon` with a label (`designer.validate.result.*`); `not_run` keeps its word and a decorative glyph; the new test asserts `role=img` "passed" and "failed" and the word "not run" |
| D3 — names, current item, group | met | test-first | both Insert buttons carry `aria-label` (row and `block-detail-insert`), Select `aria-pressed`, Remove `designer.remove.named`, the open unit `aria-current="true"`, the `designer__targets` fieldset a `<legend class="sr-only">` (`designer.place.question`); the test uses `getByRole('group', {name})` |
| D4 — browser check | met as reported only | mutation-after as the spec requires | widths, de/en, light/dark, 767/768, a failed-stage snapshot and the mutations are described; the screenshots sit under `.plan/temp/` and were not re-verified |

## Three-Layer Analysis

### Layer 1 — Specified
4 of 4. The Done-when items (container host, `@container` blocks, no 900/639, no `100vh`, the 767 stub, the 2 Insert names, `aria-pressed`, 2 Remove names, `aria-current`, the group) are all asserted through `stylesheetOf`, `blockOf`, `ruleOf` and `withoutBlocks`.

### Layer 2 — Implemented
- Nothing weakened; tests only added; `designer.spec.js` untouched and green in the reported e2e run (303 tests). The vocabulary baseline, the breakpoint guard and the other allowlists are untouched. No `max-width: 768px` or `min-width: 767px` added; the guard (`motion-and-breakpoints.test.ts`) does not look at the designer's 900/639 and has no designer allowlist.
- No `innerHTML`, `{@html}`, `waitForTimeout` or time-passing `setTimeout`; tests use `waitFor` and `try/finally` around the `matchMedia` stub. Three new keys (`insert_named`, `result.passed|failed`, `remove.named`) in both locales and in the texts doc; one layout sentence in `process-designer.adoc#layout`.
- The squash commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (plus the author's GitHub trailer); no generator footer.

### Layer 3 — Correct
- L3-1 (minor): in viewports of 641 to 767 px the workspace now shows two panes: the old `@media (max-width: 639px)` rule forced one column and #711 deleted it; units (20rem) sit beside a text pane of about 380 px or less, in the read-only phone mode. D4 measured only the 767/768 edge. It follows DQ-13 literally; nobody looked at 700 px.
- L3-2 (minor): the two-pane band uses `grid-template-rows: minmax(0,3fr) minmax(0,2fr)` with no 20rem floor, so the text pane can get small on short windows (the one-column band keeps its 20rem minimum).
- L3-3 (minor): the text pane meets 20 rem but the editor is 288 to 320 px at host widths 1002 to 1034 (the 32 px gutter); the plan's own residue F4. The Done-when widths 1000, 1024 and 1279 pass.
- L3-4 (nit): `contain: size` with `container-type: inline-size` makes `.designer`'s size depend on its parent (`.app-body` is a `flex:1` column, so it works); it would collapse to 0 if a parent stopped stretching it. L3-5 (nit): the English Remove name "Remove state…" does not literally contain the visible "Remove…" (WCAG 2.5.3, punctuation is normally ignored); the Insert label-in-name was fixed in German only.
- Checked and fine: panes keep DOM order (no reading or focus order change); the state is pure CSS (no `ResizeObserver`, no pane state to lose); `Dialog` renders through a portal with `position: fixed`, so the new containment does not affect it; PLAN-207's `returnFocusElement={unitsHeading}` is intact at `:1491` (no merge damage); `.sr-only` is global in `base.css`.

### Conformance to the Project's Own Rules
- No rule break found in the diff; process self-reported.

## Declaration Currency

- PLAN-72: its `ProcessDesigner` CSS anchors and the PLAN-205 overlap line moved (about 60 or more lines); re-ground at emit. PLAN-74 ("`process-designer-texts` restates key rows"): it carries 5 more rows. PLAN-73's baseline (`ProcessDesigner` de 9 / en 8) is unchanged by #711 and holds. PLAN-211 line 81 (the designer's 900/639 are PLAN-210's) is satisfied. PLAN-207 line 269 names `components/ProcessDesigner.svelte`, a wrong path (the file is under `views/`; not caused here).

## Metrics and Anomalies

- 303 e2e tests green per the report; `total_tokens` unknown.

## Routing and Merge Behavior

Merged through the queue as #711 at `760ad480`, after #710 (PLAN-207).

## Reconciliation Actions

- [x] queue `PLAN-210` → shipped, row stamped (`pr` 711, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 to L3-5
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): look at the 641 to 767 px band and decide a phone one-column rule or accept two panes; optionally raise the three-pane threshold to `calc(65rem + 2px)`; the units row overflowing its 20rem column (pre-existing, named in the report) in its own plan.

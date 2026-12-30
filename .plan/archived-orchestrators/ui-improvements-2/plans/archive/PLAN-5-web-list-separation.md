# PLAN-5: Every list type of the web app separates its elements

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 on the operator's word ("the list types, currently e.g. on reports, do not separate the
> elements enough. Find all list-types and create a plan for fixing"). This spec is SELF-SUFFICIENT. **It adds no dependency.** It holds an
> inventory first and the fix second; the inventory decides the file count (see the stop-rule).
> Fifth grill run (2026-12-15): Deliverable 1's Done-when makes every file of the grep result a row (52 `.svelte` files at HEAD) and keeps screenshots local; when Deliverable 4 stops short at the 90-file stop the orchestrator stages a named PLAN-5b for the unfinished views (the plan is extended, not leftover-filed); the prose of the run order matches the declared dependency edges.
> Sixth pass (2026-12-15): a too-weak place is recorded in the landing report (no leftover unless a major, a false claim or a cannot-fail test); the serial-chain prose says PLAN-11 also runs after PLAN-13.

## Objective

The elements of a list in the web app run into each other: on the reports view the cards of one group sit 8 px apart with no rule, tint step or
marker between them, and the same weakness shows in the other lists. The operator's reference is the Audit Notary web app (running at
`http://127.0.0.1:5173/` while this plan is written; the page `…/isms/documents/01JZB3E5G7J9M1P3R5T7W9Y1B4` shows a list whose elements read as separate
things). Find EVERY list type of the app, state one separation rule for them in the design, and apply it so that a person can tell where one element
ends and the next begins at a glance, in both themes, both languages and at 1440, 1024 and 390 px.

## Deliverables

1. **The inventory of every list type, and the Audit Notary reference**
   - What: walk the app (`pm-web-app/src/lib`, `routes`) and list each place that draws a sequence of like elements: the markup families
     (`<ul>`/`<ol>`/`<li>`, `role="list"`/`listbox`, a `{#each}` of `div` rows or cards, `DataTable`, `KeyValueList`, `WorkListColumn`,
     `SourceList`, `RowLink`/`RowMenu` rows, `StepBar`, `Breadcrumb`, the chat transcript, the palette's results, the settings rows, the
     reports' `items-list` and `report-card`). A starting set from a grep at `1d1e0295`: about 50 `.svelte` files carry list markup (the grep is
     in the Claim Labels; it is a lead, not the answer). For each list type: file and line, what an element is, how it separates today (gap, rule,
     tint, card, nothing), and a screenshot at 1440 px in the dark and the light theme (the screenshots stay local under `.plan/temp/`, git-ignored; the document names them by file name and never embeds or commits them). Look at the Audit Notary reference page in the browser
     and write down what makes its elements read as separate (rule, tint, spacing, hover band, marker); the Audit Notary app is a reference to
     look at, never code to copy. The inventory states which reference it used: the Audit Notary page at `127.0.0.1:5173` may be unreachable and
     the seed files `lists-dark.json` and `lists-light.json` may be gone; if the page is not reachable the inventory and the landing report say so
     and the plan carries on with the operator's description, and the text of this spec is the authority. Write the result to `doc/claude_review/ux/list-separation-inventory.adoc` (new; the folder holds the other
     reviews).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: the document has one row for EVERY file of the grep in the Claim Labels (52 `.svelte` files at `ca03f751`; the lane re-counts it at its start and states the figure) plus every further list the walk finds, each with the separation it has today, and a file with a row that no list type fits says why; the screenshots are local files under `.plan/temp/` that the document only names; a count of list types is stated with how it was measured; the measured inventory of PLAN-1 (`lists-dark.json` and `lists-light.json`, 118 lists per theme, in `.plan/temp/1_review/` of the main checkout, a local git-ignored folder that may be gone) seeds the walk when it is still there, and the Audit Notary observation of VA-53 (below) is already made and need not be repeated; the document and the landing report state which reference was used, and say so when the Audit Notary page or the seed files were not reachable (evidence order: `none`).
2. **One separation rule in the design**
   - What: from the inventory, state the rule in `doc/design/web-app/components.adoc` (a section "Lists and rows") and name the tokens it uses: the
     separator between elements of a flat list (a `1px` rule in `--color-border` or a tint step), the card list (gap and card edge), the grouped list
     (group head and its elements), the table (row rule, header), and the selected/hover state that must not erase the separation. The rule takes
     no new colour and no new token: it uses the tokens `theme-readability.adoc` already lists (it sets NO contrast for `--color-border`, `theme-readability.adoc:42`; only `--control-border` at 3:1, `:72`), and it cites no contrast figure the design does not hold. State the separation as STRUCTURE ONLY: a rule under every element including the last, one title at a
     common left edge, one fixed row rhythm (title, then an act row), no hover tint that erases it. PLAN-1 measured (VA-53, at `1d1e0295`): the app's rule is
     1.2:1 light on the app ground and 1.29:1 on the surface, 1.45:1 and 1.33:1 dark, a card's tint 1.07:1 to 1.12:1; the Audit Notary reference rule is 1.38:1
     and still separates, by that structure. **Contrast basis, decided by the operator 2026-12-14 and confirmed 2026-12-15:** no contrast figure is set for a separator; the
     separation is structural only, and the section says so explicitly. There is NO new token `--color-divider` and `--color-border` is not changed. The browser check of Deliverable 5 looks at the result against the Audit Notary reference; if structure alone reads too weak in some place, that place is recorded in the landing report (no leftover unless it is a major, a false claim or a cannot-fail test), never as an amendment of the rule. Link it from `README.adoc` and name the operator's reference
     as the motivation.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: the section names one rule per list family of Deliverable 1 and no family is left without one; `theme-readability` still passes; the section states that no separator contrast is required and the separation is structural only (evidence order: `none`).
3. **The shared pieces carry the rule**
   - What: put the rule into the pieces that already exist rather than into every view: `DataTable`, `KeyValueList`, `WorkListColumn`, `RowLink`,
     `RowMenu`, `SourceList`, `Card` (for a card list), and one shared style for a plain list row where none exists (a `Card`-like piece is
     NOT added: use a style or a prop of an existing piece; if none fits, stop and report to the operator, because a new component is the
     operator's decision). Each carries a test that fails when its separator is removed (the separator's class or element in the markup and its rule read from the
     component's `<style>` through `stylesheetOf`; a computed style is read only in Playwright; never a screenshot alone).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: each changed piece has a test that fails without its separator; `npm run lint` and the vitest suite pass (evidence order: `test-first`).
4. **The views that draw their own list use the pieces**
   - What: replace the hand-drawn separation of the views the inventory marks as "own list": `ReportsView` (`.items-list` at `:1657`, `.report-card`
     at `:1664`; the nested `padding-left` of the epic and project groups must not hide the separator at 390 px), `InboxView`, `SystemView`,
     `SettingsView`, `CleanupView`, `CompletionReportView`, `EpicView`, `EpicDecompositionView`, `DecompositionReviewView`, `ProjectExplorerView`,
     `StartView`, `DecisionView`, `OverviewView` (the running work rows and side jobs: three plans read as one block at 1024 px), `PlanView` and `NodeNarrative` (the child tasks only), `PlanSettingsModal` with the findings and hold dialogs, `StepBar`, the palette's results in `CommandPalette` and the chat transcript, and the onboarding screens that carry a list, as the inventory confirms; leave a view alone when its list
     already satisfies the rule and say so in the landing report. **Out of scope (the operator, 2026-12-14):** the process designer (`ProcessDesigner`, `BlockPalette`: its units and its palette) and the plan view's process tree. PLAN-13 replaces the tree with the flow rail and the outline and PLAN-14 rebuilds the units into grouped `RowMenu` rows; both apply this plan's rule from `components.adoc` § Lists and rows. The inventory still lists them, marked `out of scope: PLAN-13/PLAN-14`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: the vocabulary lint and the component tests pass; `reports.spec.js` and `work-list.spec.js` pass; the landing report lists each view changed or left, with the reason, the views added from VA-52 included (evidence order: `test-first`).
5. **Browser check**
   - What: every view of Deliverable 4 at 1440, 1024 and 390 px, `en` and `de`, light and dark, with at least five elements in each list and the
     longest title the mock offers; one `theme-readability` run (no separator colour is added, the run proves the tokens in use still pass); any place where structure alone still reads too weak is listed under `## Recorded, not built` in the landing report; one before/after pair of the reports view in the landing report.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report names each place checked and what was seen (evidence order: `none`).

## Standing Constraints

- **Stop-rule (one number: 90 files).** Build up to 90 files across Deliverables 3 and 4 and record the rest under `## Left for a second plan` in the landing report: finish Deliverables 1 and 2, apply 3, apply 4 to the views the operator reads most (reports, inbox, decisions, work lists, explorer) until 90 files are changed, and leave the remaining views for the second plan. **The second plan is PLAN-5b (the operator, 2026-12-15):** when Deliverable 4 stops short at 90 files, the orchestrator stages a plan named PLAN-5b for the unfinished views from the landing report's list (this plan is extended, its unfinished part is not filed as a leftover); PLAN-5b applies the same rule from `components.adoc` § Lists and rows and takes its views from the inventory's rows.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **Layout evidence (the operator, 2026-12-14).** The component tests run in jsdom with no component CSS and no layout (`vite.config.ts:162-194`; every geometry unit test today mocks its numbers), so a claim about geometry (one line, wraps, cut, an edge, fits, a width) is never asserted by a component test or a computed style there. A MAJOR finding's geometry is asserted first-failing in Playwright at its named width (`boundingBox`, `scrollWidth <= clientWidth`, a height against the line height; the helpers `expectNoHorizontalOverflow` and `expectWithinViewport` of `pm-web-e2e/tests/mobile.spec.js:31-42` are the pattern). Every other geometry claim is asserted by markup or class in the component test plus the component's `<style>` rule read through `stylesheetOf` (`pm-web-app/src/lib/test/stylesheet.ts`), and shown in the browser check.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20050 PM_WEB_PORT=20051 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20050`, app `20051` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin, and no new component.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `ReportsView.svelte` draws its groups with `.items-list` (flex column, `gap: var(--space-2)`, `padding-left: var(--space-3)`, `:1657-1662`) and `.report-card` (`:1664`), and at `max-width` breakpoint drops the group indent to `0` (`:1783-1785`) — read at `1d1e0295`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: ReportsView.svelte .items-list :1657-1662, .report-card :1664, the 640px rule :1778-1785
- OBSERVED: about 50 `.svelte` files under `pm-web-app/src` carry `<ul>`, `<ol>`, `<li>`, `role="list"` or `role="listbox"` (the grep `grep -rlE "<ul|<ol|<li|role=\"list\"|role=\"listbox\"" --include=*.svelte pm-web-app/src` at `1d1e0295`); the components that are lists by name include `DataTable`, `KeyValueList`, `WorkListColumn`, `SourceList`, `RowLink`, `RowMenu`, `StepBar`, `Breadcrumb`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: 52 .svelte files match the grep; the eight named components exist, only Breadcrumb, SourceList, StepBar and WorkListColumn match it
- OBSERVED: `doc/design/web-app/components.adoc` names no list-separation rule (`grep -n "separator\|divider" doc/design/web-app/*.adoc` finds the border token and the nested-card divider only) — read at `1d1e0295`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: grep separator|divider doc/design/web-app finds components.adoc:402 and theme-readability.adoc:42 only
- HYPOTHESIS: the Audit Notary reference page separates its elements by a rule or a tint rather than by gap alone — confirm or refute by looking at the page in the browser (verify-at-outline); the reference is another project's app and may have moved: if it is not reachable, say so in the inventory and take the operator's description as the reference
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: needs the Audit Notary page in a browser
- HYPOTHESIS (Provenance, folded in 2026-12-13 from inbox message `claude-ui-visual-assessment-010`, PLAN-1's walk of every route at 1440/1024/390 px in both themes at `1d1e0295`; read by that session, not yet re-read here — verify-at-outline): VA-52 the lists named in Deliverable 4's added views are separated by space alone or not at all; VA-53 `theme-readability.adoc` sets no contrast for `--color-border`; Deliverable 2 therefore states the separation as structure only and sets no contrast figure.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: VA-53 holds (theme-readability.adoc:42, :72); VA-52 is a visual claim not re-observed
- Verify-first clause: before Deliverable 3, re-read `theme-readability.adoc` to confirm it sets no contrast for `--color-border`; the rule is structural only and adds no colour or token.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/claude_review/ux/list-separation-inventory.adoc` (new)
- OBSERVED: `doc/design/web-app/components.adoc`
- OBSERVED: `doc/design/web-app/README.adoc` [append]
- OBSERVED: `pm-web-app/src/lib/components/DataTable.svelte`
- OBSERVED: `pm-web-app/src/lib/components/KeyValueList.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `pm-web-app/src/lib/components/RowLink.svelte`
- OBSERVED: `pm-web-app/src/lib/components/RowMenu.svelte`
- OBSERVED: `pm-web-app/src/lib/components/SourceList.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Card.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/InboxView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`, `EpicDecompositionView.svelte`, `DecompositionReviewView.svelte`, `StartView.svelte` and the onboarding screens under `pm-web-app/src/lib/views/onboarding/` — they carry list markup (the grep) but whether their lists fail the rule is the inventory's finding (verify-at-outline)
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/StepBar.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Chat.svelte` (the chat transcript, Deliverable 4)
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- OBSERVED: `doc/design/web-app/theme-readability.adoc`
- OBSERVED: `pm-web-e2e/tests/reports.spec.js`
- OBSERVED: `pm-web-e2e/tests/work-list.spec.js`
- OBSERVED: `pm-web-e2e/tests/data-table.spec.js`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: PLAN-2 (`DecisionView.svelte`, `SettingsView.svelte`; PLAN-2 touches their key handlers and one setting, this plan their list styles: sequence them or take the conflicts as two hunks), PLAN-3 (`EpicView.svelte`, `DecompositionReviewView.svelte`, `EpicDecompositionView.svelte`, `StartView.svelte`, parked), PLAN-7 and PLAN-28 (`OverviewView.svelte`, `ProjectExplorerView.svelte`, `EpicView.svelte`, `WorkListColumn.svelte`; PLAN-28, which draws the identity marks in the views, also `InboxView.svelte` and `ReportsView.svelte`). The run order of the web plans follows the declared dependency edges (the operator, 2026-12-15): PLAN-4, PLAN-5 and PLAN-16 as the first wave; PLAN-7 after PLAN-5, PLAN-8 after PLAN-7, PLAN-9 after PLAN-8, PLAN-10 after PLAN-9, PLAN-6 after PLAN-10, PLAN-11 after PLAN-6; PLAN-13 after this plan, then PLAN-14 (also after PLAN-8 and PLAN-9), PLAN-15 and PLAN-2 (also after PLAN-8); PLAN-28 last; PLAN-7 takes its hunks in those files as separate hunks
- Adjacent to: the visual assessment (PLAN-1) may add list findings; they fold into this plan's inventory rather than a second plan. The designer and the plan's process tree are left to PLAN-13 and PLAN-14 (the operator, 2026-12-14); those two plans depend on this plan's Deliverable 2 (the list rule in `components.adoc` § Lists and rows), which they apply, and PLAN-8 follows this plan.
- Order (the operator, 2026-12-14, aligned 2026-12-15): runs in the first wave beside PLAN-4 and PLAN-16 (PLAN-7 follows the first wave, it is no longer beside this plan); PLAN-13 follows once Deliverable 2 has landed, then PLAN-14, PLAN-15 and PLAN-2; PLAN-7, PLAN-8, PLAN-9, PLAN-10, PLAN-6 and PLAN-11 follow the first wave one at a time in the order of their declared edges (each follows the one before it; PLAN-11 also runs after PLAN-13, which it declares). PLAN-3 is parked and outside the order, a possible later overlap.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-5-web-list-separation.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

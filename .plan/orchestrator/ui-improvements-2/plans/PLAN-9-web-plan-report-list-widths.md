# PLAN-9: Plan, report and list columns at every width, and the phone

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-1's visual assessment (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, PR #829),
> inbox messages `claude-ui-visual-assessment-003` (cluster CL-3, plan and report at every width) and `-004` (cluster CL-4, squeezed list columns and the phone),
> kind `finding`, drained the same day. The operator chose "merge by area, keep everything": the eleven deliverables of the two clusters are combined into six.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Six deliverables, the cap. Findings are PLAN-1's reading at `1d1e0295`; each binds here only after the same fact is read at HEAD.
> Fifth grill run (2026-12-15): D1 names what the plan head folds and into what (from the markup, `PlanView.svelte:2251-2520`); D3 cites PLAN-8's inline-size bound and D4 cites none (the target is OverviewView's own running-work list); D5 states the DOM order, the one place of the credential act and the tab strip; PLAN-13, PLAN-14 and PLAN-15 state "after PLAN-9" in their own specs.
> Sixth pass (2026-12-15): Deliverable 3 alone reuses PLAN-8's inline-size bound (Deliverable 4 uses none).
> Seventh pass (2026-12-15): new `de` strings follow PLAN-11's German rule set and are pinned literally in this plan's tests (decision Q25).

## Objective

Several places break at a width the operator uses. "Tasks in this part" packs nine values into one row: at 1440 px units break from their numbers ("4 / min", "25 / k"),
at 390 px the row runs past the edge and its values are cut; the plan's id and PR chips grow into 60 px boxes and the act bar breaks into three rows. On a completion report the list
head "3 unread reports" runs into the report's path, the token tables cut values at the card edge at 1024 px, and a report's path wraps per segment at 390 px; the task page's tree column is
too narrow. On a project page the projects list is squeezed to about 320 px and its rows grow to five lines; at 390 px the running work list cuts its third project row mid-row; epic rows repeat the title as an id chip; Settings wraps its tabs to two rows at 390 px and the pairing page opens with theme and language
controls. Fix them with a test that fails first for each.

## Deliverables

1. **Child tasks as rows, and the plan head at 390 px**
   - What: "Tasks in this part" (`NodeNarrative`) is one row of nine values: row slots whose facts wrap to a second line in a narrow container, no unit separated from its number (`view-layouts.adoc:66`). At 390 px the plan's id and PR chips stay one line and the act bar is the primary plus an overflow. The plan's head (its id and PR chips, its tokens and its change line) takes about 450 px at 390 px today, so the _Process_ tab starts below the first screen: the head folds at the phone width (DE-30, from PLAN-12) so that the tab's first node is on the first screen. **What folds and into what (read from the markup at HEAD, `PlanView.svelte:2251-2520`, written now):** the head is the `ObjectPage` with the slots `id` (`plan-id-chip`), `state` (`plan-state-line`: the PR chip, the phase, the state label, the state sentence), `primary` (`plan-acts`), `secondary` (`plan-head-links`) and `tabs` (`plan-tabstrip`: `plan-tokens` with its breakdown toggle, `plan-change-size-row`, then the `Tabs`). At the phone width `plan-tokens` (with its breakdown) and `plan-change-size-row` fold behind ONE disclosure button (the `Button` ghost `aria-expanded` pattern of `tokens-toggle`, no new component), closed on load, placed in `plan-tabstrip` directly above the `Tabs`; the id chip, the PR chip and the state line stay on one line and `plan-head-links` stays; the `Tabs` and the _Process_ tab's first node follow without a gap. PLAN-13 Deliverable 4 leaves the head alone and relies on this.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `NodeNarrative` test asserts the row slots, each value with its unit in one unbreakable element, and the facts' wrap rule by the `<style>` source (`stylesheetOf`); a `PlanView` test asserts the act bar as the primary plus an overflow menu at the phone width and the chips' no-wrap rule by the `<style>` source; a `PlanView` test asserts the folded head by its markup (the disclosure button with `aria-expanded` false on load and the folded `plan-tokens` and `plan-change-size-row` inside what it controls) and the phone `@media` rule that applies the fold, found by reading the component's `<style>` source as `views/theme.test.ts` does, because jsdom has no layout and no media query; that the head, tokens and change line no longer take about 450 px and the _Process_ tab's first node is on the first screen is shown by the browser check's 390 px pair (evidence order: `test-first`).
2. **The report's two heads, its token tables and the path; the task page's tree column**
   - What: on a completion report the list head and the object head stand in separate columns (today "3 unread reportspm-mcp-clients ›" runs together); the token tables wrap by cell and cut no value at 1024 px; a report's path wraps as text at 390 px, not per segment; the task page's tree column is wide enough for a node on one line at 1440 px. PLAN-5 Deliverable 4 changes the separators of `ReportsView` and `CompletionReportView`: this plan follows it, read its merge first. The task page's file is found at the outline (`NodeNarrative` and `PlanView` are named by the assessment).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: component tests assert the two heads in separate columns by markup, the path as wrapped text and the tree column's width class; the token tables (VA-17, major) are asserted first-failing in Playwright at 1024 px: no cell of "By model" or "By phase" is cut (`scrollWidth <= clientWidth` per cell, the table inside its card's box) (evidence order: `test-first`).
3. **The explorer's list column and the epic rows**
   - What: on a project page the projects list is squeezed to about 320 px, its rows grow to five lines and the page to 1500 px: the column is bounded by the list column's inline-size bound (min and max) that PLAN-8 Deliverable 3 states once in `navigation.adoc` (this plan reuses that value and states no second one) and its rows keep one line at 1440 px. Epic rows repeat the title as an id chip and stack to four lines at 390 px, page 3110 px: the id chip shows only where it differs from the title and a row keeps two lines at 390 px.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a component test asserts the bound of the explorer's column, the value PLAN-8 states in `navigation.adoc`, by markup and the `<style>` source; a test asserts the id chip only where it differs from the title; the one-line rows at 1440 px and two lines per epic row at 390 px are shown in the browser check (evidence order: `test-first`).
4. **Running work at 390 px**
   - What: at 390 px the running work list cuts its third project row mid-row and a side job at the right edge ("lande CI-Fehler · fehlgeschlage"): the bounded list ends at a row edge and a side job's line wraps (the target is `OverviewView`'s own running-work list at 390 px, NOT the list column: `WorkListColumn.svelte:405-409` hides the column below 1024 px, so no bound of PLAN-8 is involved here); read register B, PLAN-243 D6 (column `display: none` at 390 px) first. The designer's units column (VA-20) is NOT here: PLAN-14 Deliverable 3 takes it in full, one line per unit with the acts in a `RowMenu` (the operator, 2026-12-14).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: an `OverviewView` test asserts the bounded list's row-edge rule and the side job's wrap rule by markup and the `<style>` source; the 390 px result is shown in the browser check (evidence order: `test-first`).
5. **Settings tabs and the pairing page at 390 px**
   - What: Settings at 390 px wraps its tabs to two rows and puts each credential's act somewhere else: the tab strip scrolls on one line with the active tab kept in view, and the credential act has ONE named place: the credential's own row (`credential-row`, rotate and replace at the row's end, `SettingsView.svelte:1412-1433`); the Credentials tab's aspect list and the `CredentialEntry` section carry no second copy of that act. The pairing page on a phone opens with theme and language controls (`entry-preferences`, `PairingView.svelte:108-112`, before the card's brand and form) and its task starts about 300 px down: the pairing task comes before the theme and language controls **in the DOM order, not by a CSS `order`** (the keyboard and screen-reader order follow the DOM).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: tests assert the tab strip's one-line scrolling rule and the active tab brought into view, by the `<style>` source and the component, one place for the credential act (the credential row only), and the pairing form before `entry-preferences` in the DOM order (a markup-order assertion, not a CSS one) (evidence order: `test-first`).
6. **Browser check**
   - What: plan, task, completion report, reports, the project page, running work, an epic row, Settings and the pairing page at 1440, 1024 and 390 px, `en` and `de`, light and dark, with the longest title and the longest German string the mock offers; one before/after pair of the plan head (the folded head with the _Process_ tab's first node on the first screen at 390 px) and of the project page in the landing report.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report names each place checked and what was seen (evidence order: `none`).
7. The list column's narrow-layout case can fail on the suppression, and lastScrollKey is settled by the code's own reading
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-8, PR #874 merged as 49b0029d; the PLAN-8 deliverable that asked for this was reported met and is not; read by the orchestrator's leaf and re-read by the orchestrator at that merge; re-read again at this plan's head before the test is written, a case that no longer holds is recorded, not built.) The case 'starts from the restored baseline matchMedia and keeps the geometry still while narrow although it scrolls when wide' of WorkListColumn.test.ts installs the row geometry after the scroll effect has run, and nothing runs the effect again while the window is narrow, so its first assertion (scrollTop 0 while narrow) cannot fail; the later widening step turns red when the narrow read is removed, which shows the effect reacts to the store, not that it suppresses scrolling, and a mutant that keeps the read and drops the early return on the narrow layout stays green. The case is rewritten so that the effect runs while narrow after the geometry exists (the open row changes by a new prop while narrow) and the scroll position stays 0, and it fails when the narrow condition is dropped from the early return while the store is still read (evidence order: mutation-after, the mutation named in the landing report). The guard lastScrollKey is settled one way: the effect reads only rowSignature (a derived string), the open row id, the narrow store and the column element, and the component's own comment says an equal re-render does not reach the effect, so the existing case 'keeps the place a reader scrolled to…' cannot go red when the guard is removed; either a new case reaches the guard (for example the open row named by currentEpicId and then by currentPlanId with the same id) and fails when it is removed, shown by that removal, or the guard is removed with the reason stated in the landing report. The landing report states the removal run of each mutation with its log, and does not count a case as evidence that was not shown red.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **Layout evidence (the operator, 2026-12-14).** The component tests run in jsdom with no component CSS and no layout (`vite.config.ts:162-194`; every geometry unit test today mocks its numbers), so a claim about geometry (one line, wraps, cut, an edge, fits, a width) is never asserted by a component test or a computed style there. A MAJOR finding's geometry is asserted first-failing in Playwright at its named width (`boundingBox`, `scrollWidth <= clientWidth`, a height against the line height; the helpers `expectNoHorizontalOverflow` and `expectWithinViewport` of `pm-web-e2e/tests/mobile.spec.js:31-42` are the pattern). Every other geometry claim is asserted by markup or class in the component test plus the component's `<style>` rule read through `stylesheetOf` (`pm-web-app/src/lib/test/stylesheet.ts`), and shown in the browser check.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20090 PM_WEB_PORT=20091 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20090`, app `20091` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **German (2026-12-15).** New `de` strings (the keys of this plan's catalogue changes) follow the one German rule set written in PLAN-11's Standing Constraints (du-imperative, glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text labelled); this plan cites it by name and does not repeat it. PLAN-11's `GermanCatalogueTest` is created later and sweeps the whole catalogue, so this plan pins the literal expected `de` values of the keys it adds in its own tests.
- **No new dependency or plugin, and no new component** (a new component is the operator's decision: stop and report). Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- HYPOTHESIS (read by PLAN-1's session at `1d1e0295`; verify-at-outline): cluster CL-3, findings VA-13, VA-14, VA-16, VA-17 (major), VA-19, VA-22 (plan and report widths); cluster CL-4, findings VA-15, VA-18, VA-20 (major; moved to PLAN-14 Deliverable 3 on the operator's word of 2026-12-14), VA-21, VA-23, VA-56 (squeezed columns and the phone); which VA number belongs to which sentence is in the assessment document
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: visual-assessment-2026-12.adoc cluster mapping read (membership and severities); the visual state at HEAD was not re-observed; PLAN-14.md:99 records VA-20 moved into its Deliverable 3
- OBSERVED: the assessment document is in PLAN-1's pull request #829; the screenshot names are in inbox messages `claude-ui-visual-assessment-003` and `-004`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment document in #829; inbox archive -003 and -004 name the screenshots
- HYPOTHESIS: the task page is drawn by `NodeNarrative` and `PlanView` or by a file the outline finds; `PairingView.svelte` and `CredentialEntry.svelte` carry the pairing and the credential acts (verify-at-outline)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: PlanView.svelte:2617 renders NodeNarrative; PairingView.svelte and CredentialEntry.svelte exist; the rotate act is web.settings.credentials.rotate

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte` (the list column; Deliverable 3 reuses the inline-size bound PLAN-8 states; Deliverable 4 uses no bound)
- OBSERVED: `doc/design/web-app/navigation.adoc` (read only here: the list column's numeric bound PLAN-8 Deliverable 3 states once)
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PairingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-e2e/tests/reports.spec.js` (the VA-17 Playwright assertion; the operator, 2026-12-14)
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-5, PLAN-8
- It follows PLAN-5 (Deliverable 4 changes the separators of `ReportsView` and `CompletionReportView`) and PLAN-8 (Deliverable 3 states the list column's bound in `navigation.adoc`, which Deliverable 3 here reuses; Deliverable 4 uses no bound); PLAN-10 follows it, and PLAN-13, PLAN-14 and PLAN-15 run after it (each states "after PLAN-9" in its own spec); the declared edges are PLAN-7, then 8, 9, 10, and PLAN-11 after 6, 10 and 13 (after the first wave 4, 5, 16). PLAN-5, PLAN-7 and PLAN-28 share `OverviewView`, `ProjectExplorerView` and `EpicView` (measured with `corpus cross-check` after staging); PLAN-6 runs after PLAN-10.
- Adjacent to: register B PLAN-243 D6 and register C's PLAN-259 rendered checks, which name the designer and the explorer.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-9-web-plan-report-list-widths.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

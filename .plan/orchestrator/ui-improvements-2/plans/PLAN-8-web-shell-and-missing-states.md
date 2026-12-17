# PLAN-8: Where am I: the trail, the top bar, the chip, and the places that are missing, empty or stopped

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-1's visual assessment (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, PR #829),
> inbox messages `claude-ui-visual-assessment-001` (cluster CL-1, the shell) and `-002` (cluster CL-2, missing, empty and stopped places), kind `finding`,
> drained the same day. The operator chose "merge by area, keep everything": the two clusters' eleven deliverables are combined into six, no finding is dropped.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Six deliverables, the cap. Findings are PLAN-1's reading at `1d1e0295`: each binds here only
> after the same fact is read in the tree at HEAD (verify-at-outline).
> Fifth grill run (2026-12-15): follows PLAN-7 (added); the machine chip shows and copies the bare name; two named bounds for the list column (block-size and inline-size); stated defaults for the missing places; "verify first" for D3/D4.
> Seventh pass (2026-12-15): new `de` strings follow PLAN-11's German rule set and are pinned literally in this plan's tests (decision Q25).

## Objective

A person who opens a page cannot tell where they are, and several places answer a missing or stopped state with a blank or a wrong act. The breadcrumb
never names the open object (a project page reads "Work / Projects", an open decision "Work / Decisions", a completion report "Records / Reports"; one epic has two trails
by place, and an onboarding run shows the id "Set up ent-cui"); at 390 px the top bar takes 91–117 px over a bottom bar of about 75 px; the machine chip is a span,
not the copy button; the palette lists an epic twice with no kind marks. `/decomposition` without an epic is a blank body, a link to a decision that does not exist
silently shows the list, `/overview?project=…` says "Nothing matches the filter." with no filter on screen, a plan that does not exist offers "Retry", `/start` with
no project is drawn as an error, an empty Projects screen and a stopped System each carry two brand primaries. Fix them, with a test that fails first for each.

## Deliverables

1. **The trail names the object, and the palette lists an object once**
   - What: `Breadcrumb` names lens › project › epic › object with titles for every object route (project, decision, report, epic, decomposition, onboarding run, plan, task); the epic and its decomposition give the same trail; an onboarding run shows the project's name, not `Set up {id}`. The command palette lists one entry per object, each with its `KindMark`. Register `CC-V-04` (tab titles show ids) is the sibling of the trail finding: cross-reference it, do not refile it; if the document title is the same fix, take it, and only if it is a one-line change.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `Breadcrumb` test per object route asserts lens › project › epic › object with titles, and the epic and its decomposition give the same trail; a `CommandPalette` test asserts one entry per object with its `KindMark` (evidence order: `test-first`).
2. **The top bar at 1024 and 390 px, and the machine chip**
   - What: at 390 px the bar keeps one trail line with the actions on it (today it takes 91–117 px over a bottom bar of about 75 px); at 1024 px a long trail no longer wraps the header with the actions jumping left, a wrapped actions row keeps its right edge. The machine chip is a `Chip` that is a button named "Copy {machine}" and copies (design `components-tags.adoc:140,142`; today a span). **The chip shows and copies the bare name** (today it prints the catalogue text `web.frame.machine`, "Machine: {name}" / "Maschine: {name}", `TopBar.svelte:142,171`): the "Machine:" label becomes visually hidden text, the copied value is the name only, and the connection mode (today the `title` of the chip, `connectionTitle` at `TopBar.svelte:31`, bound at `:138,167`) moves to an adjacent element or to the chip's accessible description. The sentence of the design `doc/design/web-app/README.adoc:160` ("the connection mode travels in its title") is amended to match, and `pm-web-e2e/tests/mobile.spec.js:28` (`toContainText('Machine:')`) is updated. PLAN-4 removes `LiveIndicator` from this file: read its merge first.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `TopBar` test finds a button named "Copy {machine}" that copies the bare name, shows the name without the "Machine:" label (the label only as visually hidden text) and carries the connection mode on the adjacent element or in the accessible description, not in the chip's `title`; `mobile.spec.js` and the README sentence at `doc/design/web-app/README.adoc:160` are updated to match; a test asserts the trail and the actions in one row by markup and the phone rule and the actions row's wrap rule by the `<style>` source (`stylesheetOf`); the bar's height at 390 px and the kept right edge at 1024 px are shown in the browser check (evidence order: `test-first`).
3. **The list column fills its band, and the project filter of Running work says what it is**
   - What: (verify first: where a test of this deliverable passes at HEAD, it is recorded as a guard and its fix dropped) on long plan and task pages the list column's ground stops at the window height: on `/plans/fix-relay` at 1440 px the column's ground reaches the page's end or the page keeps the band height (`navigation.adoc:113`). `/overview?project=plan-marshall` says "Nothing matches the filter." with no filter on screen and offers "Start the plan" while the project's setup is open: it shows the project's own empty sentence and a disabled start while setup is open, as the Projects lens does. **Two named bounds, stated once, in `navigation.adoc` beside the existing line the plan cites (`navigation.adoc:113`):** (a) the block-size rule, decided now: the column's ground reaches the page's end (today `WorkListColumn.svelte:349-365` caps the column with `max-block-size: var(--view-band-block-size)`, so the ground stops at the window height; the lane replaces the cap on the ground by a ground that reaches the page's end while the rows still scroll inside the band, unless the code contradicts this, in which case it reports); (b) a `min-inline-size` and a `max-inline-size` for the list column (today a fixed `280px` at `WorkListColumn.svelte:352-354`, hidden below 1024 px at `:405-409`), the values chosen at the outline and cited there. PLAN-9 Deliverable 3 reuses (b) for the explorer's column and states no second one; PLAN-9 Deliverable 4 uses neither.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: `navigation.adoc` states the block-size rule and the min/max inline-size of the list column once, with their values; a `WorkListColumn` test asserts both bounds by markup and by the `<style>` source (`stylesheetOf`), the rules using those values, the ground's reach shown in the browser check; an `OverviewView` test asserts the project's own empty sentence and a disabled start while setup is open (evidence order: `test-first`).
4. **The missing and empty places: decomposition, decision, plan, start, and the building-block catalogue**
   - What: **Verify first: if a test of this deliverable already passes at HEAD, record it as a guard and drop that fix (VA-08, and the second half of VA-11 in Deliverable 3).** `/decomposition` without an epic is a blank body: the default is an empty state with a link to the project's epics. A link to `/decisions/Q-999` silently shows the list: the not-found block in the detail place (register `UX-P-08` `project_not_found` appears met in the browser; this asks the same of a decision). A plan that does not exist offers "Retry": it offers "Back to the plans list" instead. `/start` with no project is drawn as an error with its act outside the card: a neutral empty state with its act inside (`components.adoc:461`). With no building block installed, the designer's block palette shows a search field and `Nothing matches "".` as if a search had failed: it shows an `EmptyState` with the sentence of a new key `designer.blocks.none` and no search field; the key and its `en`/`de` texts go into `process-designer-texts.adoc`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: component tests assert the empty state or redirect on `/decomposition`, the not-found block for an unknown decision, no retry on a `not_found` plan, and a neutral empty state with its act inside on `/start`; a `BlockPalette` test with an empty catalogue asserts an `EmptyState` with the sentence of the new key `designer.blocks.none` (en "No building blocks are installed.", de "Es sind keine Bausteine installiert.") and no search field, where today it reads `Nothing matches "".` under a search field as if a search had failed; the key is in `process-designer-texts.adoc` (evidence order: `test-first`).
5. **One primary per screen on an empty Projects and a stopped System**
   - What: with no project, two brand-filled "Add a project" acts stand on one screen; with the runtime stopped, System shows two brand primaries and still offers the upgrade. One brand act each (`components.adoc:28`), the filter and the sort hidden on an empty list, and no upgrade offer while the runtime is stopped.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: tests assert one brand act on the empty Projects screen and on the stopped System, the filter and sort hidden on an empty list, and no upgrade offer while stopped (evidence order: `test-first`).
6. **Browser check**
   - What: the trail of each object route, the top bar, the list column, the filtered Running work, the missing and the empty places (including the designer's empty block palette) at 1440, 1024 and 390 px, `en` and `de`, light and dark, with the longest title the mock offers; one before/after pair of the trail in the landing report.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report names each state checked and what was seen (evidence order: `none`).
7. The list column's narrow-layout test proves what it names, and the scroll guard is settled
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-16 from the landing analysis of PLAN-7, PR #871 merged as 9ff95f7b; read by the orchestrator's leaf and re-read at that merge; re-read again at this plan's head before the test is written, a case that no longer holds is recorded, not built.) The case 'starts from the restored baseline matchMedia and skips scrolling while narrow' of WorkListColumn.test.ts sets column.scrollTop to 0 itself and then asserts 0, so it passes whether or not the narrow layout suppresses scrolling; the case is rewritten so that it gives the rows a geometry that would scroll in a wide window and asserts that the same geometry does not scroll while narrow, and it fails when the narrow check of the scroll effect is removed (evidence order: mutation-after, the removal named in the landing report). The guard lastScrollKey in WorkListColumn.svelte is settled one way: either a new case fails when it is removed, shown by that removal, or the guard is removed with the reason stated; the existing case 'keeps the place a reader scrolled to when the rows are read again with the same ids' is not counted as evidence unless the removal run shows it red (PLAN-7 reported such a run, the landing analysis could not settle it by reading).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **Layout evidence (the operator, 2026-12-14).** The component tests run in jsdom with no component CSS and no layout (`vite.config.ts:162-194`; every geometry unit test today mocks its numbers), so a claim about geometry (one line, wraps, cut, an edge, fits, a width) is never asserted by a component test or a computed style there. A MAJOR finding's geometry is asserted first-failing in Playwright at its named width (`boundingBox`, `scrollWidth <= clientWidth`, a height against the line height; the helpers `expectNoHorizontalOverflow` and `expectWithinViewport` of `pm-web-e2e/tests/mobile.spec.js:31-42` are the pattern). Every other geometry claim is asserted by markup or class in the component test plus the component's `<style>` rule read through `stylesheetOf` (`pm-web-app/src/lib/test/stylesheet.ts`), and shown in the browser check.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20080 PM_WEB_PORT=20081 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20080`, app `20081` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **German (2026-12-15).** New `de` strings (the keys of this plan's catalogue changes) follow the one German rule set written in PLAN-11's Standing Constraints (du-imperative, glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text labelled); this plan cites it by name and does not repeat it. PLAN-11's `GermanCatalogueTest` is created later and sweeps the whole catalogue, so this plan pins the literal expected `de` values of the keys it adds in its own tests.
- **No new dependency or plugin, and no new component** (a new component is the operator's decision: stop and report). Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- HYPOTHESIS (read by PLAN-1's session at `1d1e0295` in the browser at 1440/1024/390 px, both themes, `en` and `de`; verify-at-outline): cluster CL-1, findings VA-01 to VA-06 (VA-01, the breadcrumb that never names the open object, is the major one): the trail, the top bar at 390 and 1024 px, the machine chip, the bounded list column, the palette; cluster CL-2, findings VA-07 to VA-12 and VA-54: the missing, empty and stopped places. Which VA number belongs to which sentence is in the assessment document, not claimed here
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: visual-assessment-2026-12.adoc cluster mapping read (membership and severities); the visual state at HEAD was not re-observed
- OBSERVED (PLAN-1's landing analysis re-read these at their lines, 2026-12-13): VA-07 holds, the empty `/decomposition` draws nothing under its head (`EpicDecompositionView.svelte:70-74` ends the load with no error and no cut, and the template has no final `else`); VA-01 holds in structure, `buildChain` (`pm-web-app/src/lib/navigation/chain.ts`) special-cases task, plan, epic and overview and sends every other route to `buildFallbackChain`, which names no open object
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: EpicDecompositionView.svelte :65-74 sets isLoading=false with no error and no cut, the template chain :401-575 has no final else; chain.ts:225-236
- HYPOTHESIS: two parts were NOT settled by reading and stay open until the plan looks: VA-08, what the object column draws for a decision id the list never held (`DecisionView.svelte:575` closes only for an id it has seen); and the second half of VA-11, a primary "Start the plan" shown while setup is open (`OverviewView.svelte:1394`). The first half of VA-11 holds: `common.filter.empty` is printed whenever `filteredPlans` is empty, with or without a typed query (`OverviewView.svelte:1551-1567`) (verify-at-outline)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: OverviewView.svelte:1550-1553 prints common.filter.empty; the open sites exist: DecisionView.svelte:578-585 and OverviewView.svelte:1394
- OBSERVED: the assessment document and its screenshots are in PLAN-1's pull request #829 and in `.plan/temp/1_review/` of the main checkout (local, git-ignored; moved there from PLAN-1's session worktree on 2026-12-13); the screenshot names are in the two inbox messages
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: the assessment document is in 7741bacd (#829); .plan/temp/1_review/ exists, git-ignored; the inbox archive names the screenshots
- HYPOTHESIS: `AppRouter.svelte` carries the router for the missing decision and the empty `/decomposition`; `ErrorState.svelte` carries the retry act (verify-at-outline)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: AppRouter.svelte:53-54 and :67-68; ErrorState actionLabel/onAct; EpicDecompositionView.svelte:409 uses common.action.retry

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/Breadcrumb.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.svelte`
- OBSERVED: `pm-web-app/src/lib/routes.ts`
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `doc/design/web-app/navigation.adoc` (the list column's numeric bound)
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/AppRouter.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/TriagePage.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ErrorState.svelte`
- OBSERVED: `pm-web-e2e/tests/mobile.spec.js` (the chip's "Machine:" assertion at `:28`)
- OBSERVED: `doc/design/web-app/README.adoc` (the top bar row at `:160`)
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/BlockPalette.svelte`
- OBSERVED: `pm-web-app/src/lib/components/BlockPalette.test.ts`
- OBSERVED: `pm-api/src/main/resources/messages/designer.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/designer.de.properties`
- OBSERVED: `doc/design/web-app/process-designer-texts.adoc`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-4, PLAN-5, PLAN-7
- It follows PLAN-5 and PLAN-7 and runs after PLAN-4 (it removes `LiveIndicator` from `TopBar.svelte`). PLAN-9 follows this plan and reuses the list column's inline-size bound stated in Deliverable 3. PLAN-2 and PLAN-14 depend on this plan. PLAN-2 also touches `CommandPalette.svelte`, `TopBar.svelte` and `DecisionView.svelte` (key handling and the skip link: two hunks); PLAN-3 (parked) and PLAN-6 share view files (measured with `corpus cross-check` after staging).
- Adjacent to: the register's `CC-V-04` and `UX-P-08`, cross-referenced, not refiled.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-8-web-shell-and-missing-states.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

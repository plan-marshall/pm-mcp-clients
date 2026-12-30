# PLAN-10: Row anatomy, step bars, cards and page heads: slots, repeats and the menu

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-1's visual assessment (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, PR #829),
> inbox messages `claude-ui-visual-assessment-005` (cluster CL-5, row anatomy) and `-006` (cluster CL-6, composition), kind `finding`, drained the same day. The operator chose
> "merge by area, keep everything": the eleven deliverables of the two clusters are combined into six. This spec is SELF-SUFFICIENT. **It adds no dependency.**
> Six deliverables, the cap. PLAN-5 owns the SEPARATION of lists (named, never repeated here); this plan is the rows' anatomy and the pages' composition.
> Findings are PLAN-1's reading at `1d1e0295`; each binds here only after the same fact is read at HEAD.
> Fifth grill run (2026-12-15): D1 gets a pre-step measure in en and de with a "not reproducible" exit; D2 pins the literal act word per kind; D3 names the real components (step-line list, `start-step-trail`) and the wrap/scroll rule; D5 drops the aspect numbers; the stale PLAN-6 cross-reference is replaced by PLAN-28 and PLAN-8.
> Sixth pass (2026-12-15): Expected Surface drops `StepBar.svelte` (Deliverable 3 says it is the machine onboarding's) and adds `attention.ts` and the `overview` catalogue files that Deliverable 2's act-word keys live in.
> Seventh pass (2026-12-15): the D2 act words in `de` follow PLAN-11's German rule set and are pinned literally in the tests (decision Q25).

## Objective

The rows and pages of the web app repeat, misplace and cut things. At 1024 px the running work rows reflow to three or four lines and the row menu "⋯" lands in a different place on
each row; the inbox repeats each row's own title at the right, names decisions by a bare id and shows three rows "Drop the legacy endpoints" that look identical; the state dots of Running work,
Projects and the epic's workstreams do not stand in one column; the decisions list cuts its triage facts with "…"; Cleanup repeats a group's name in its head and cuts its primary's label. Project
onboarding's ten-step bar runs off the right edge even at 1440 px with every step saying "waiting"; start, the onboarding run and reports put a card in a card; System and Cleanup stack overline,
title and subtitle without space; Setup numbers its aspects 1–4, 7; the plan settings dialog has three select widths. Fix them with a test that fails first for each.

## Deliverables

1. **The menu in the last slot, and a fixed state slot**
   - What: the row menu "⋯" is the row's last element at every container width (`components-tags.adoc:292`), in `RowLink` and the views that draw their own rows; the state dots of Running work, Projects and the epic's workstreams stand in one column (`components-tags.adoc:102`). **The assessment's proposed fix ("pass `fixed` to `StatusLabel`") is already in the code**: the workstream state label (`EpicView.svelte:1279`), the project row (`ProjectExplorerView.svelte:956`) and the plan row (`OverviewView.svelte:1478-1480`) pass `fixed` at `1d1e0295` and at HEAD, so the cause of the unaligned dots is NOT known. Find it first, as a pre-step: measure the dots' left edge per row in the browser (the mock's showroom or scenario) **in `en` and in `de`, at 1024 and at 1440 px**; **if the dots are aligned in all four measurements, record "not reproducible, VA-24 not built" in the landing report, build no fix for the dots, and keep the Playwright dot assertion as a guard** (the menu part of this deliverable stays). Otherwise check the rows that do NOT pass `fixed` (the project panel's plan rows, the ended rows and the landing rows in those three views) and the slot width (`--state-slot-width`, `8.5rem`) against a longer German state word. Then fix the cause found. PLAN-5 Deliverable 3 changes `RowLink`: run after it.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `RowLink` or view test asserts "⋯" is the row's last element in the markup; a Playwright test (VA-25, major) at 1024 and 1440 px asserts that "⋯" has the same right edge on every running-work row and that the state dots of the rows of each of the three lists share one left edge, in `en` and `de`, and fails before the fix (where the pre-step found the dots aligned, the dot clause is a guard that passes from the start and the landing report records the measurement instead); a test that only asserts the `fixed` prop passes today and is not evidence (evidence order: `test-first`).
2. **The inbox's right slot, the decisions' facts and the cleanup heads**
   - What: with 18 waits the inbox repeats each row's own title at the right and names decisions by a bare id ("decision Q-009"), so three rows "Drop the legacy endpoints" look identical: the right slot names the act the row asks for (one word per kind, the table below) and a decision row carries its title. The act word per `item.kind`, as the catalogue's own words in `en` / `de` (the lane writes them as new catalogue keys and may change a word only where the catalogue already holds an established word for the same act, and then records the change): `decision` Decide / Entscheiden; `waiver` (wire name `waiver_request` once the web hold-kind rename has landed) Review / Prüfen; `waits_for_you` (`operator_wait`) Answer / Antworten; `stalled`, `condition`, `landing_failed`, `overdue` Check / Nachsehen; `integrity_pause` (`integrity_hold`), `held` Unblock / Freigeben; `findings` Triage / Sichten; `setup` Set up / Einrichten; `credential` Renew / Erneuern; `cleanup_due` Clean up / Aufräumen; `other` and any unknown kind Open / Öffnen. Today the slot repeats the open place's own title (`attentionActLabelOf`, `stores/attention.ts:325`). The decisions list cuts its triage facts with "…": the facts wrap. Cleanup repeats a group's name in its head and cuts its primary's label: the group names itself once and the primary's label is whole.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: an `InboxView` test asserts, per `item.kind` of the table in the What, that the right slot reads exactly that literal act word in `en` and in `de` (not the row's own title) and that a decision row carries its title; tests assert the facts' wrap rule and no ellipsis by the `<style>` source, a group head names its group once and the primary's label is whole (evidence order: `test-first`).
3. **The onboarding step bar and the start's step bar**
   - What: project onboarding's ten-step bar runs off the right edge at 1440 px with no scroll cue, every step says "waiting", and title, bar and card start at three left edges. **The real components:** the project onboarding's bar is the `step-line` list of `ProjectOnboardingView.svelte` (`:656-675`, `step-line__list`, one `step-line__status` word per step); the start's bar is the `start-step-trail` of `StartView.svelte` (`:1051`). `StepBar.svelte` is the MACHINE onboarding's seven steps (`OnboardingView.svelte:399`) and is not this. **Rule:** at 1024 px and wider the step line wraps onto further lines (no scroll); only at the phone width does it scroll sideways, with a visible scroll cue; each step's state is stated once, one left edge for title, bar and card. The start's step bar names only its first step, a lone "⋯" floats outside the card and "Chat" is a bare word: every step is named, the overflow stays in its act row, "Chat" is a button. PLAN-8 (`StartView`) and PLAN-28 (the identity marks on the project views) share these views, and PLAN-3 (parked) may: read the merge first (PLAN-6 no longer touches them).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a Playwright test (VA-29, major) at 1440 px asserts the step bar's right edge inside its card or a visible scroll cue, and one left edge for title, bar and card, failing first; a `ProjectOnboardingView` test (the `step-line` list) asserts each step's state once, and the `<style>` source read through `stylesheetOf` holds the wrap rule at 1024 px and wider and the scroll rule with its cue at the phone width only; a test asserts every step named, the overflow inside its act row and "Chat" as a button (evidence order: `test-first`).
4. **No card in a card, one act row**
   - What: plan start and the onboarding run put a card in a card and the onboarding run has two act rows: a divider instead of a nested surface, one act row per step (`components.adoc:402`). The reports' nested card stays with PLAN-5 Deliverable 4.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: tests assert a divider instead of a nested surface in the start and the onboarding run, and one act row per step (evidence order: `test-first`).
5. **Page heads of System and Cleanup, and the settings and dialog alignment**
   - What: System and Cleanup stack overline, title and subtitle without space and the Runtime card mixes two key-value layouts: one head with its spacing, one key-value layout per card, the Models table at card width. Setup numbers its aspects 1–4, 7 (5–6 on Credentials) (decided: the setup aspects get no numbers), the plan settings dialog has three select widths, the projects hint is set at heading size and "All projects(by name)" lacks a space, Retention's buttons stand at different edges and "This browser" repeats each heading in its legend: no aspect numbers, one field width per dialog column and aligned act rows (by the `<style>` source), no heading repeated in a legend, the projects hint in hint style with its space.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: tests assert, by markup, one head element per page and one key-value layout per card on System and Cleanup, no aspect numbers (no digit before an aspect's name on any tab), no repeated heading in a legend, and the hint's class and its space; the spacing of the head, one field width per dialog column and aligned act rows are asserted from the component's `<style>` source through `stylesheetOf` (a rule, never a computed style: jsdom loads no component CSS and lays nothing out) and read in the browser check (evidence order: `test-first`).
6. **Browser check**
   - What: the six row views (running work, inbox, projects, epic, decisions, cleanup), the onboarding screens, start, System, Cleanup, Settings and the plan settings dialog at 1440, 1024 and 390 px, `en` and `de`, light and dark; one before/after pair of the inbox and of the onboarding bar in the landing report.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report names each place checked and what was seen (evidence order: `none`).
7. The eight lists the separation inventory left unchanged take the shared list row, and the visual minors of the same rule are closed
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
8. The epic-settings doc sentence names a command that does not exist, and three guards of the epic settings and the offline notice are pinned by a test that can fail
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-5, PR #868 merged, finding L2-1 (major) and the visual minors of landings/PLAN-5.md; read by the orchestrator's leaf and re-read by the orchestrator in the inventory lines of doc/claude_review/ux/list-separation-inventory.adoc at ba6e3cd4 and again at 05e053dc; re-read again at this plan's head before anything is built, a list that no longer holds is recorded, not built.) The inventory itself records eight lists as gap-only and 'left unchanged' (EpicIntentPanel, LocalChangesDiffPreview, WorkControlPanel's archive checks, PlanIntentPanel, PlanChanges, ConfinedFilePicker, BuilderCheckList, RecipeReadyView) while components.adoc says a view never hand-draws a gap-only list. Every one of them that is still a hand-drawn list at this plan's head takes its separation through the shared pieces or the .list-row of pm-web-app/src/styles/lists.css, and a test per component reads the separator's class or element in the markup and its rule from the component's style through stylesheetOf and fails when the separator is removed (evidence order: mutation-after, shown by the removal run). The inventory rows of the eight lists no longer say 'left unchanged' unless the row states the reason as a decision; the WorkControlPanel archive-check list is read as the inventory row for it, and a list in a file that another plan of this epic owns is recorded in the landing report with that plan, never edited here. The visual minors are closed or recorded with a reason: the group heads of ReportsView and EpicView draw a closing rule, RowLink does not double the rule inside a DataTable cell, the hover and selected tint does not touch the text edge where inline padding was dropped, and the .result-list and .list-rows specificity tie at screens.css:200 is resolved by one of the two selectors winning by rule, not by order. A Playwright check at 1024 px reads the computed separator of one list of each kind and is the only place a computed style is asserted. The landing report names, per list, the test that went red when its separator was removed; (Provenance: folded in 2026-12-17 from the landing analyses of PLAN-4 and PLAN-16, finding H2 of the epic's open defects; read by the orchestrator's leaf and re-read by the orchestrator at 05e053dc for (a) in work-actions.adoc:266 and EpicCommand.java:726, and for (b), (c) and (d) in WorkControlPanel.svelte:196-206 and :785-787 and +layout.svelte:361; re-read again at this plan's head before anything is written, a point that no longer holds is recorded, not built.) (a) The sentence of doc/design/shared/work-actions.adoc about the terminal no longer names a command epic common-files; it names the real surface, epic auto with its option --common-files, as the code of pm-operator carries it, and a grep of the document for epic common-files finds nothing. (b) A WorkControlPanel test gives the server an epic act that the table EPIC_ACTS does not list for that state and asserts the setting is not editable, and it fails when the epicTableActs conjunct of epicAutoEditable or of epicCommonFilesEditable is removed (evidence order: mutation-after, one removal run per conjunct). (c) A WorkControlPanel test makes applyEpicAction reject through the dialog and asserts the refusal notice is shown (epicSettingsNotice receives the failure), and it fails when that assignment is removed. (d) A layout test asserts the stream-offline notice is absent for an unpaired runtime and for a revoked one while the stream state is offline, and it fails when either the isPaired guard or the not-revoked guard is removed from the condition. The landing report names, per guard, the test that went red and the removal that did it. The spec wording point of the PLAN-16 D4 order (test-first cannot be met once D2 and D3 exist) is not a deliverable; it is recorded in the landing report only.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **Layout evidence (the operator, 2026-12-14).** The component tests run in jsdom with no component CSS and no layout (`vite.config.ts:162-194`; every geometry unit test today mocks its numbers), so a claim about geometry (one line, wraps, cut, an edge, fits, a width) is never asserted by a component test or a computed style there. A MAJOR finding's geometry is asserted first-failing in Playwright at its named width (`boundingBox`, `scrollWidth <= clientWidth`, a height against the line height; the helpers `expectNoHorizontalOverflow` and `expectWithinViewport` of `pm-web-e2e/tests/mobile.spec.js:31-42` are the pattern). Every other geometry claim is asserted by markup or class in the component test plus the component's `<style>` rule read through `stylesheetOf` (`pm-web-app/src/lib/test/stylesheet.ts`), and shown in the browser check.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20100 PM_WEB_PORT=20101 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20100`, app `20101` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **German (2026-12-15).** New `de` strings (the Deliverable 2 act words) follow the one German rule set written in PLAN-11's Standing Constraints (du-imperative, glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text labelled); this plan cites it by name and does not repeat it. PLAN-11's `GermanCatalogueTest` is created later and sweeps the whole catalogue, so this plan pins the literal expected `de` values of the keys it adds in its own tests.
- **No new dependency or plugin, and no new component** (a new component is the operator's decision: stop and report). Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- HYPOTHESIS (read by PLAN-1's session at `1d1e0295`; verify-at-outline): cluster CL-5, findings VA-24 to VA-28 (VA-25 and VA-26 are major: row anatomy); cluster CL-6, findings VA-29 to VA-37 (VA-29 is major, VA-35 is polish: composition); which VA number belongs to which sentence is in the assessment document
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: visual-assessment-2026-12.adoc cluster mapping read (membership and severities); the visual state at HEAD was not re-observed
- OBSERVED: `StatusLabel` already gets `fixed` in the three named lists at `1d1e0295` and at HEAD (`EpicView.svelte:1279`, `ProjectExplorerView.svelte:956`, `OverviewView.svelte:1478-1480`), so VA-24's proposed fix is a no-op (PLAN-1's three-layer landing analysis, re-read at those lines on 2026-12-13); its cause stays open
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: StatusLabel gets fixed at EpicView.svelte:1279, ProjectExplorerView.svelte:956, OverviewView.svelte:1478-1481
- OBSERVED: the assessment document is in PLAN-1's pull request #829; the screenshot names are in inbox messages `claude-ui-visual-assessment-005` and `-006`
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment document in #829; inbox -005 and -006 name the screenshots
- HYPOTHESIS: the `Setup` aspects and the projects hint are drawn in `SettingsView.svelte` and `ProjectExplorerView.svelte` (verify-at-outline)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: SettingsView.svelte:594 setupAspects and :1135-1140; ProjectExplorerView.svelte:1204 reorder_hint

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/RowLink.svelte`
- OBSERVED: `pm-web-app/src/lib/views/InboxView.svelte`
- OBSERVED: `pm-web-app/src/lib/stores/attention.ts` (`attentionActLabelOf`, the act-word function at :325-342: Deliverable 2's per-kind act words are chosen here; `InboxView.svelte:104` only renders them)
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties` and `pm-api/src/main/resources/messages/overview.de.properties` (the inbox/overview catalogue where `overview.needs.*` live: Deliverable 2's new act-word keys are added to both; `StepBar.svelte` is the machine onboarding's seven steps and not this plan's)
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/TriagePage.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- OBSERVED: `pm-web-e2e/tests/work-list.spec.js` (the VA-25 Playwright assertion; the operator, 2026-12-14)
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js` (the VA-29 Playwright assertion)
- OBSERVED: `pm-web-app/src/lib/components/EpicIntentPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PlanIntentPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PlanChanges.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ConfinedFilePicker.svelte`
- OBSERVED: `pm-web-app/src/lib/components/BuilderCheckList.svelte`
- OBSERVED: `pm-web-app/src/lib/views/RecipeReadyView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.css`
- OBSERVED: `doc/claude_review/ux/list-separation-inventory.adoc`
- OBSERVED: `doc/design/shared/work-actions.adoc`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- OBSERVED: `pm-web-app/src/routes/layout.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-5, PLAN-9
- It follows PLAN-5 (Deliverable 3 changes `RowLink`) and PLAN-9 (declared edges; PLAN-8 and PLAN-7 precede PLAN-9); PLAN-6 and PLAN-11 follow it. PLAN-5, PLAN-7, PLAN-9 and PLAN-28 share view files with it (measured with `corpus cross-check` after staging). Overlaps with PLAN-8 (`SystemView.svelte`, `ProjectExplorerView.svelte`, `StartView.svelte`, `DecisionView.svelte`) and with PLAN-11 (`SystemView.svelte`, `SettingsView.svelte`, `DecisionView.svelte`): PLAN-8 runs before this plan and PLAN-11 after it, so each takes the merge of the one before. PLAN-2 touches `DecisionView.svelte` and `SettingsView.svelte` for key handling.
- Adjacent to: PLAN-5 owns the separators of the same lists.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-10-web-row-anatomy-and-composition.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

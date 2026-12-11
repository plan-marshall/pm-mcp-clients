# PLAN-258: The residue of the web verification and of the last three landings is closed

epic: ui-improvements
workstream: WS-03

> Staged plan spec, runbook lane. Web code, web tests, terminal code, and documents; three trees of one repository. It carries the residue of PLAN-253 (Open Defect 32), PLAN-256 (33), PLAN-257 (34) and of the web final verification PLAN-75 (35 to 39 of `epic.md`; `landings/PLAN-253.md`, `-256.md`, `-257.md`, `-75.md`). Staged 2026-12-11 on the operator's word "one plan to be run in parallel with the existing 193". Five deliverables.
> **Left out on purpose, each waits for the operator and is NOT built here:** the raw `<button>` elements of the shell and of views and the 22 raw elements that need new vocabulary (an operator decision on the component vocabulary, and the lint stays red for them); the digit shortcut of the decision view (UX-P-06) and the epic and onboarding views that sit on no template (UX-P-03), because PLAN-193 holds `DecisionView`, `EpicView` and `StartView`; the empty-state view for a missing project (UX-P-08, no design for its act yet); the three UX proposals that are open only because the mock cannot show the state (UX-P-04, 07, 10); the choice of one page-header convention for `doc/design/web-app` (this plan states the truth about the two conventions that exist, it does not pick one); the text-guard rule for `CC-F-05` (the open proposal `CC-P-09`); the VD-V-07, VD-V-10 and `T1-T5` checks (a second person and a `visual.spec.js`).
> **Read before the first edit:** the four landing records named above, `doc/claude_review/verification-results/verify-web-final.adoc`. Every anchor below was read at `main` `643eabf4` by a read-only leaf on 2026-12-11 and re-read by the orchestrator where the Claim Labels say so; the plan re-reads each at its own head, confirms or refutes it, drops one that no longer holds and records each in its progress record. A claim in a landing message is a lead, not a fact.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

The web verification found that the product contradicts its own design in four visible places, and the three landings before it left a count that disagrees between the clients, tests that cannot fail, a terminal override the runtime made redundant, and documents that state what the code does not. None of it is large; all of it is concrete. Deliverable 1 fixes the four visible web defects, 2 the epic head count, 3 the thin tests and the stale guard comments, 4 the terminal residue, 5 the documents. The plan changes no vocabulary component's contract, adds no scenario and touches neither `DecisionView`, `EpicView` nor `StartView`.

## Deliverables

Specification: `pm-web-app/src/lib/components/{WorkListColumn,CodeField,SegmentedControl,ExternalLink}.svelte`, `pm-web-app/src/lib/views/{SystemView,ProcessDesigner,OverviewView,PlanView}.svelte` and their tests, `pm-web-e2e/tests/{designer,overview,text-guard}.spec.js` and `helpers/textGuard.js`, `pm-operator/src/main/java/de/planmarshall/operator/{ChatRevisionText,tui/TuiKeyRegistry}.java` and their tests, the documents under `doc/claude_review/` and `doc/design/` named in deliverable 5.

1. **Four visible defects of the web app are gone (Open Defects 36 and 37)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - *No uppercase.* `.work-list-column__title` (`WorkListColumn.svelte:354-361`, the `h2` at `:283`, drawn on the plan page and the epic page) and `.code-field__input` (`CodeField.svelte:167-179`, drawn on the pairing view) set `text-transform: uppercase`. Remove the transformation from both and keep their other declarations; `letter-spacing` on the work-list title goes with it unless the design says otherwise (read `doc/design/web-app/components.adoc` and `README.adoc` for the title and the code field). The code field's typed value keeps being normalised to upper case by its INPUT handling (`CodeField.test.ts:46-47` pin that); only the CSS goes.
   - *One primary on `/system`.* `SystemView.svelte:785` (the upgrade, when `upgrade_available_version` is set, the phase is `idle` and the runtime is not draining, `:758`) and `:948` (the cleanup `Review`, when anything is due, `:929`) are both `variant="primary"` and independent, so both show at once. The design says one primary act per screen, the act of the object shown (`components.adoc:28,317`, `README.adoc:396`, `interaction-affordances.adoc:122`), and names no exception for the cleanup banner. Make the cleanup `Review` `variant="secondary"` in every case: the banner is not the object shown. If a read of the design shows a different intended primary, state it in the progress record and follow the design.
   - *The designer at 768 px.* The intake shows from 768 px (`isPhone` is `max-width: 767px`, `ProcessDesigner.svelte:261-262`; the intake at `:1151-1164`), the shell rail leaves about 521 px, and `SegmentedControl.svelte:97-125` (`inline-flex`, options `white-space: nowrap`, no wrap and no `max-width`) is wider than the intake's content box, so the page overflows by 16 px (`scrollWidth` 769, `clientWidth` 753, measured in `verify-web-final.adoc:137-142`). Fix the cause with the smallest change that keeps the control readable at 768, 1280 and 1920 px (let the control wrap or scroll inside its own box, or let the intake constrain it); do not change the control's look at other widths. Change `SegmentedControl.svelte` only if the fix is in the vocabulary component, and say so.
 - Order: `test-first` for the overflow (an e2e case in `designer.spec.js` that sets the viewport to 768, 1280 and 1920 px, opens the designer with its intake showing and asserts `documentElement.scrollWidth - clientWidth <= 1`, the helper form of `mobile.spec.js:31-36`; run red at the head, then green) and for the second primary (a `SystemView.test.ts` case with an offered upgrade and a due cleanup that asserts exactly one `.btn--primary` in the view). The uppercase removal is `mutation-after`: a test that reads the computed `text-transform` of both elements (jsdom or the browser; name which) and fails when the rule is restored.
 - Done when:
   - the overflow case is red at the head and green after, at all three widths (run ids in the progress record) (evidence order: `test-first`).
   - a `SystemView` case with both the upgrade and the cleanup showing finds exactly one primary button; it is red before and green after (evidence order: `test-first`).
   - a test pins `text-transform` of the work-list title and of the code field as not `uppercase`, and the restored rule is named and fails it (evidence order: `mutation-after`).
   - `grep -rn "text-transform: uppercase" pm-web-app/src/lib` shows no remaining hit in `WorkListColumn.svelte` or `CodeField.svelte`; a hit anywhere else is listed in the progress record with its file (evidence order: `none`).
   - the system view, the plan page, the epic page, the pairing view and the designer at 768 px are browser-checked in `en` and `de`, light and dark, with one screenshot of each attached to the progress record (evidence order: `none`).

2. **The epic head count agrees across the clients (Open Defect 32, code defect)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `OverviewView.svelte:1071-1076` (`getEpicRunningCount`) returns the number of plan rows the view draws for the epic, so a paused plan counts as running: the mock's epic `relay-hardening` draws `2 running · 3 staged` where the epic page (`epic-view.spec.js:123`, `1 running · 1 paused`) and the terminal (`ProjectWorkLevel.java:187-194` and `StatusCommand.java:622-625`, the server's `runningPlansCount`; `15-overview.adoc:143`, `1 running · 3 staged`) read 1. A plan carries `phase_state` (`running`, `pausing`, `paused`, `waiting_for_you`, `held`; `client.ts:295`, `OverviewView.svelte:954-958`). Make the head count what the design says: a paused plan is paused, never running. The count is derived from the drawn rows (the filter narrows them, `OverviewView.test.ts:601-657` pins that), so exclude the rows whose state is `paused` and keep deriving from rows; read `ActiveEpicSummary` (`pm-api`) for what the server's `running_plans_count` counts, and pick the row rule that equals it whenever no filter is on. State the rule and the states it excludes in the progress record. Update the two assertions that pin the old figure (`OverviewView.test.ts:654-656` and `overview.spec.js:81-86`, `2 running · 3 staged` to `1 running · 3 staged`).
 - Order: `test-first` (a unit case with one running and one `paused` plan of the same epic, a head of `1 running`, run red at the head, then green; the case also covers a filter that hides the running plan).
 - Done when:
   - the unit case is red at the head and green after; the whole `OverviewView.test.ts` passes (evidence order: `test-first`).
   - `overview.spec.js` reads `1 running · 3 staged` for `relay-hardening` against the mock and passes (evidence order: `none`).
   - the progress record names the row rule and the server field it was compared with (evidence order: `none`).

3. **Thin tests can fail and the guard's words are true (Open Defects 33 and 39, tests and comments)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - `WorkListColumn.test.ts:146-171`: the keep-place test assigns `textContent` on a row (`:164`), which drops the row's children and is not a refresh. Drive a real refresh (the detail mock returns a new object with the same row ids, then the column's own reload path runs) and assert `scrollTop` stays 20; run the mutation of the effect's keying (the line the effect reads) and name it.
   - `:173-199`: the "rows change" half resolves the same `mockDetail` for any project, so the row ids do not change. Return different rows for the second project and assert the scroll moves to the new open row.
   - `:117-144`: `installMatchMedia` assigns `window.matchMedia` and never restores it (`beforeEach` only restores spies, `:56-57`). Restore it in `afterEach` (a saved original or `vi.stubGlobal` with `vi.unstubAllGlobals`).
   - `PlanView.svelte:689-698` resets `announceCarried` in the early return (`:696`); no test covers it. Write the scenario (a read of plan A ends with no intent record, then plan B opens) and assert B carries no announcement; name the mutated line.
   - Two blank lines at `PlanView.test.ts:3658-3659`; the comments `WorkListColumn.svelte:238-240` ("run after the DOM is painted": a Svelte `$effect` runs after the DOM update, not after paint) and `ExternalLink.svelte:64` ("so a view keeps the selector its end-to-end specs use": only `EpicView.test.ts:328-329` uses it) say what the code does.
   - `pm-web-e2e/tests/helpers/textGuard.js:35,67,86` still say "baseline" though no baseline exists; reword them. The exclusion `CHIP_CLASS` (`:91`, `badge|chip|tag` prefixed class tokens) and `isChipOrCode` (`:174-190`, also `code`, `pre`, `kbd`, `samp` and `data-dsl-token`) skip a whole subtree; say that in the header comment. `text-guard.spec.js` exercises `badge`, `code`, `data-dsl-token` and a negative `stage` control only: add a `chip` case, a `tag` case and a negative case for a class that merely contains the word (`entry-kind-tag`, read), each red against a version of the helper without that skip.
 - Order: `mutation-after` for the three web unit tests (the behaviour pre-exists; name each mutated line and show the test fail with it); `test-first` for the three `text-guard.spec.js` cases.
 - Done when:
   - each of the four tests above has a named mutated line and a run that fails with the mutation and passes restored (evidence order: `mutation-after`).
   - the three guard cases are red without the skip they pin and green with it (evidence order: `test-first`).
   - `grep -n "baseline" pm-web-e2e/tests/helpers/textGuard.js` finds nothing that names a file or a baseline that does not exist (evidence order: `none`).
   - `grep -n "textContent =" pm-web-app/src/lib/components/WorkListColumn.test.ts` finds no row mutation (evidence order: `none`).

4. **The terminal residue of PLAN-257 is closed (Open Defect 34)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - *The paused-plan override.* `ChatRevisionText.java:49-57` makes a paused plan show `on_start` whatever the revision's own key says, with the state trimmed and lower-cased (`:54`) where the callers matched `"paused"` exactly before. The runtime's specification says the runtime names the point: `pm-mcp-core` `doc/specification/state-catalogue.adoc:134` (`chat.applies.on_start` while the plan is paused) and `phase-workflows/08-dynamic-re-planning.adoc:136` (a paused plan applies the revision when it is started), read at `origin/main`. The web app has no such override (`OverviewView.svelte:1008-1021` maps the key). Read `pm-mock-runtime` for the `queued_revision` of a paused plan: if the mock sends `after_task` for a paused plan, correct that state to what the runtime's specification says (additive, no new scenario file) so the two clients agree; then remove the override, the `PAUSED` constant and the `phaseState` argument of `ChatRevisionText.line` from its two callers (`ProjectWorkLevel.java:277`, `PlanViewLevel.java:516`), and change the tests that pin it (`ChatRevisionTextTest.java:96-142`, `ProjectWorkLevelTest.java:87-128`, `PlanViewLevelTest.java:158-201`, `WorkChatDialogueTest.java:1531`) to pin the key-driven line instead. If the runtime read at the head no longer says that, keep the override and record why (a finding in the inbox, not an edit of the sibling repository).
   - *The footer drops a cell that fits.* `TuiKeyRegistry.fit` (`:364-388`; `:379-380` keeps one cell fewer when every body cell was kept) can drop a body cell that fits in a window a German footer reaches (`Hilfe` 7 against `mehr` 6, `:381`). Make `fit` keep the cell whenever the line, with or without the `more` cell, fits the width, and prove it with a test that goes through `TuiLayout.render` at the real window width and not through `fit` with `columns - 1` (`TuiKeyRegistryTest.java:263-269` calls `fit` directly).
   - *The design pages show what the registry prints.* `16-plan-view.adoc:42`, `24-reports.adoc:105` and `25-system.adoc:114` show footer lines; compare each with what `TuiKeyRegistry` produces for that level at 80 and 120 columns in `en` (the five-level proof pins them) and set the page to the printed line, or label it as the wide line. `15-overview.adoc:359` is prose, not a sample, and stays as it is.
 - Order: `test-first` for the `fit` case; the override removal is `mutation-after` (name the line whose restoration turns a test red).
 - Done when:
   - the German-footer case through `TuiLayout.render` is red at the head and green after (run ids in the progress record) (evidence order: `test-first`).
   - after the override is removed (or kept with the recorded reason), a test pins the line a paused plan prints from the revision's own key, and restoring the override line turns it red (evidence order: `mutation-after`).
   - `./mvnw verify -pl pm-operator -am` is green through the build seam (evidence order: `none`).
   - the three design pages show the printed footers and name their width (read) (evidence order: `none`).

5. **The documents say what the code and the records say (Open Defects 32, 33 and 39, documents)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What:
   - `verify-web-onboarding.adoc`: `:289-293` says two rows stay `partial` and calls `harness.none` one of them, while the table grades `harness.none` `pass` (`:191`), `UC-ONB-4` is `not verified` (`:297-301`) and the totals (`:306`) say 7 `partial`; `:315` says one check fails and is routed as one message, `:330` names two. Read the matrix and the table and make the prose, the totals and the message count agree with them.
   - `verify-web-work-views.adoc:180-188` cites `OverviewView.svelte:1065-1070` and `:1584`, now `:1071-1076` and `:1590` before deliverable 2, and says the count defect is "not fixed here"; keep the record's finding as dated history, name this plan as the fix and correct the anchors the later paragraphs repeat (`:227,385,429,469` read).
   - `components.adoc:194` says _Abandon_ is disabled "while a Sources request is pending"; `StartView.svelte:1560-1567` sets `disabled: busy`, true for any busy act, with no `disabledReason`. State what the code does and keep the item open. `interaction-affordances.adoc:126` says unenrolling takes a typed name "when the project rows are rebuilt"; `ProjectExplorerView.svelte:1684-1702` passes no `typedName` (only `SettingsView.svelte:1605` does): say it does not yet. `chat.adoc:359` lists seven views that adopt the chat; four import it (`DecisionView`, `EpicView`, `PlanView`, `StartView`): list those. `needs-and-find.adoc:17` ("that assumption stands confirmed here") has no antecedent and `:90` still heads a section "What the Staged Plans Rely On": reword both to what the page now says, keeping the dated decision.
   - `verify-web-final.adoc`: `:86` ("The PR body names the run at the final head") sends the reader outside the record: name the gate run the record cites and say the merge head was not itself gated; `:141` says `mobile.spec.js` covers "320 and 375 px only": it also sweeps 12 routes at 390 px (`:179-199`) and measures none at 768, 1280 or 1920 (after deliverable 1 the designer has such a case in `designer.spec.js`: say so); `:193` and `cross-cutting/analysis.adoc:39` list the guard's exclusions as "a chip or badge": list `badge`, `chip` and `tag` classes, `code`, `pre`, `kbd`, `samp` and `data-dsl-token`, each subtree whole; `:175` and `:234-235` say the design documents "do not carry by their own convention" the page-header attributes: nine of the 26 files of `doc/design/web-app` carry `:toc-title:`, `:sectnums:` and `:source-highlighter:` (README, chat, components, components-brand, components-chat, components-fields, components-tags, navigation, theme-readability) and 17 do not, so there is no single convention; say that and name the choice as open. `visual-design/analysis.adoc:63-68` says the danger background at rest "is gone on the thirteen of the 24 declared views the walk reached": bound it to the views and tabs the walk reached (the Settings `access` tab, where the devices list sits, was not) and fix the phrase.
   - `visual-design/verification.adoc:47-52` (`VD-V-06`): the clause "no `button` without the `Button` or `IconButton` class" counts the internal buttons of the vocabulary components (`SegmentedControl`, `Chip`, `Tabs`, `Toggle`, `BlockPalette`, all under `src/lib/components`). Reword it to "no raw `<button>` outside `src/lib/components`", matching `components.adoc:26`, and keep the other clauses.
 - Done when:
   - each sentence above is read at the head and either changed to what the code or the record shows, or left with a recorded reason (evidence order: `none`).
   - the changed files pass `asciidoc validate` and `verify-links`; the new page-header findings the validator reports on `doc/design/web-app` are named, not fixed (evidence order: `none`).
   - `VD-V-06` no longer counts a vocabulary component's own button (read) (evidence order: `none`).

## Standing Constraints

- **svelte-core-bestpractices:** load `svelte-core-bestpractices` before any `.svelte` or `.svelte.ts` edit and apply it (runes, `$effect` cleanup and keying, event handling, styling); a Standing Constraint, not a `Skills:` line.
- **modern-web-guidance:** load `modern-web-guidance` before any CSS edit and run its search and retrieve for the technique used (wrapping, overflow, inline sizes); apply what it returns.
- **Web Standards** of `CLAUDE.md`: no `{@html}`, no timer wait in a test (wait on the condition), flat ESLint, the npm scripts stay.
- **Code Standards** of `CLAUDE.md` for `pm-operator`: Java 25, no generic exceptions, no `System.out` outside a CLI's own output, JUnit 5 only, input data from `Generators` with `@EnableGeneratorController`, the expected value of a contract literal; no new dependency.
- **Mock corpus rule:** `StandardScenariosTest` pins six primary scenarios; no new scenario file. Deliverable 4 may correct one queued-revision state of the mock (additive, the PLAN-250 and PLAN-252 precedent).
- **Files this plan must not touch:** `DecisionView*`, `EpicView*`, `StartView*`, `WorkControlPanel*`, `ChatPanel*`, `chat/store.ts`, `api/client.ts` and the `chat`, `control`, `decisions`, `start` and `workspace` e2e specs belong to PLAN-193; a change that needs one of them is a finding in the inbox.
- **No change outside this repository.** The sibling repositories are read-only and read at `origin/main`.
- **Ports of this plan:** mock web port `22580`, app port `22581` (`AGENTS.md` § Ports); pass them to every mock, app and e2e start; other plans run at the same time, so stop only what you started, and an assigned port that is in use is a blocker, never a reason to take another.
- **Test-change exception:** the unit tests, `designer.spec.js`, `overview.spec.js` and `text-guard.spec.js` named above change in this plan; no other e2e spec changes unless a deliverable says so.
- **Order of evidence:** as stated per deliverable.
- **ZERO Sonar findings:** the pull request carries 0 open new-code issues and the hotspots to review are read; state both numbers in the landing message.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the mutated line per test, the rule of deliverable 2 and the runtime file and line of deliverable 4, and every unmet Done-when; `deliverables_done` counts only fully met deliverables. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: `.work-list-column__title` and `.code-field__input` set `text-transform: uppercase` — read at `pm-web-app/src/lib/components/WorkListColumn.svelte:354-361`, `CodeField.svelte:167-179`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: re-read by the orchestrator at be4fc460 (WorkListColumn) and by a read-only leaf at 643eabf4 (both); no test or e2e spec pins either rule
- OBSERVED: the upgrade panel and the cleanup banner of `/system` are both `variant="primary"` with independent conditions — read at `pm-web-app/src/lib/views/SystemView.svelte:758,785,929,948`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: orchestrator re-read `:927-950` at 643eabf4; the leaf found no test naming the primary variant of either button
- OBSERVED: the designer intake shows from 768 px and `SegmentedControl` has no wrap rule — read at `ProcessDesigner.svelte:261-262,1151-1164`, `SegmentedControl.svelte:97-125`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: leaf reading of the CSS and the breakpoint; the 16 px figure is the measurement of `verify-web-final.adoc:137-142`, not re-measured
- OBSERVED: `getEpicRunningCount` returns the drawn rows of the epic and the web and the terminal heads differ for a paused plan — read at `OverviewView.svelte:1071-1076`, `ProjectWorkLevel.java:187-194`, `overview.spec.js:81-86`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: orchestrator re-read the function at 643eabf4; the leaf read the test, the e2e pin and the terminal formatter
- OBSERVED: the runtime's specification names `chat.applies.on_start` while the plan is paused — read at `/Users/oliver/git/pm-mcp-core` `doc/specification/state-catalogue.adoc:134`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: leaf read at `origin/main`; also read by the orchestrator at `cf5762d9` on 2026-12-11; `08-dynamic-re-planning.adoc:136` says "a paused plan applies it when the operator starts it again" and does not name the key
- OBSERVED: `TuiKeyRegistry.fit` keeps one body cell fewer at `:379-380` — read at `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:364-388`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: leaf reading; no test reaches the German window (`TuiKeyRegistryTest.java:263-269` calls `fit` directly)
- OBSERVED: `WorkListColumn.test.ts:164` assigns `textContent`, `:195-198` resolves the same `mockDetail`, `:120` is never restored — read at `pm-web-app/src/lib/components/WorkListColumn.test.ts`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: leaf reading of `:56-57,117-171,173-199`
- OBSERVED: `text-guard.spec.js` exercises `badge`, `code`, `data-dsl-token` and a negative `stage` control only — read at `pm-web-e2e/tests/text-guard.spec.js:31-35,139-151`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: leaf reading; `textGuard.js:91,174-190` skip `chip` and `tag` as well
- OBSERVED: nine of the 26 design pages of `doc/design/web-app` carry the full page header and 17 the short one — read at `doc/design/web-app/*.adoc` lines 1-8
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: orchestrator counted `:sectnums:` at be4fc460 (9 of 26); the leaf named the 17 files
- OBSERVED: four views import the chat — read at `DecisionView.svelte:20`, `EpicView.svelte:14-15`, `PlanView.svelte:7`, `StartView.svelte:28`
  - verdict: corroborated | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: leaf `git grep` of the chat imports
- HYPOTHESIS: the mock sends `after_task` for the queued revision of a paused plan (so the override is what makes both clients agree today) — confirm or refute by reading `pm-mock-runtime` before the override is removed (verify-at-outline)
- Verify-first clause: line numbers drift; PLAN-193 and the other web plans edit nearby files; re-read every anchor at the head before scoping.
  - verdict: unverifiable | checked_at: 643eabf4 | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/CodeField.svelte`
- OBSERVED: `pm-web-app/src/lib/components/CodeField.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/SegmentedControl.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ExternalLink.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-e2e/tests/designer.spec.js`
- OBSERVED: `pm-web-e2e/tests/overview.spec.js`
- OBSERVED: `pm-web-e2e/tests/text-guard.spec.js`
- OBSERVED: `pm-web-e2e/tests/helpers/textGuard.js`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ChatRevisionTextTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/ProjectWorkLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `doc/claude_review/verification-results/verify-web-onboarding.adoc`
- OBSERVED: `doc/claude_review/verification-results/verify-web-work-views.adoc`
- OBSERVED: `doc/claude_review/verification-results/verify-web-final.adoc`
- OBSERVED: `doc/claude_review/visual-design/analysis.adoc`
- OBSERVED: `doc/claude_review/visual-design/verification.adoc`
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc`
- OBSERVED: `doc/design/web-app/components.adoc`
- OBSERVED: `doc/design/web-app/interaction-affordances.adoc`
- OBSERVED: `doc/design/web-app/chat.adoc`
- OBSERVED: `doc/design/web-app/needs-and-find.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`
- OBSERVED: `doc/design/terminal-client/24-reports.adoc`
- OBSERVED: `doc/design/terminal-client/25-system.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): PLAN-193 (parked; D1 of it is unparked by the operator after PLAN-192 and PLAN-137) holds `EpicView`, `DecisionView`, `StartView` and the chat store, none of which this plan touches; the one shared file is `pm-mock-runtime/.../MockRuntimeEngine.java` (193 rewrites the start and chat states; this plan edits it only if deliverable 4's hypothesis holds, one queued-revision state: whichever merges second merges `main` and keeps both changes); `WorkListColumn` is drawn inside `EpicView` and `PlanView`, so a plan running beside this one sees the title change on the epic page, not a code conflict.
- Adjacent to: the web final verification (done), whose four `fail` verdicts this plan answers; a later verification re-run of `VD-V-06` and `VD-V-08` belongs to whoever stages the next web verification.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-258-residue-after-the-verification.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

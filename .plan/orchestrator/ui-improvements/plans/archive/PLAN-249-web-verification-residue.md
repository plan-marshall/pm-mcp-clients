# PLAN-249: The web app fixes what the verification landings found: tab titles, page width, a real not-found state, an honest Discard, the chat and refresh gaps, and the raw elements

epic: ui-improvements
workstream: WS-03

> Staged plan spec, runbook lane. It carries the web residue that no staged plan owns: the failures of the verification landings PLAN-41 (`landings/PLAN-41.md`, Open Defect 19) and PLAN-65 (`landings/PLAN-65.md`, Open Defect 20), the code residue of PLAN-243 and PLAN-239 (Open Defects 16 and 18), and the wording follow-up of the operator's Discard decision. Staged 2026-12-09 on the operator's word (handle-open Q4, proposal 1 of 4: "1"; Q2 "1" for the Discard wording). It is ONE plan with six deliverables, the cap.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Left out on purpose, each waits for the operator and is NOT built here:** the seventh phase (`phase.name.sanity-check`; `PhaseLabel.svelte:7-14` names six; `CC-V-02`, `UC-V-06`; the design session decides), the digit keys of a decision (`UX-V-08`; the design has no text, the check text is the only source), and a `CC-F-05` rule of the text guard (`CC-V-01`; either the rule or the check row goes). A decision of the operator on any of them is a new spec, not an amendment of this one.
> **Read before the first edit:** `landings/PLAN-41.md` and `landings/PLAN-65.md` (their result documents have defects of their own, L3-1 to L3-9 and L3-1 to L3-10; nothing here rests on those documents being right, every anchor below was read in the code at `main` `7811d888` by a read-only leaf on 2026-12-09). The plan re-reads each file at its own head before the first edit, confirms or refutes every claim, drops one that no longer holds, and records each in its progress record.

## Objective

The verification landings of 2026-12-09 left failures in the shipped web app that no plan owns, and the shipped code of two earlier plans has small, certain gaps. This plan closes them in `pm-web-app`: the browser tab of a plan or an epic names it by its title and not its id; three views take their page width from a template; an unknown project shows the error pattern (title, cause, act) and not a bare paragraph; the Discard button of a read-back says what it does (it closes the view, the server keeps the change); the chat, the work list and the refresh of the views stop leaking state across a switch; and the 31 raw elements the vocabulary lint counts move onto the closed component vocabulary.

## Deliverables

Specification: `doc/design/shared/texts-and-languages.adoc` § _Titles and Ids_; `doc/design/web-app/view-density-and-filtering.adoc` § _Page Templates_ and `doc/design/web-app/README.adoc` (the interim width bound); `doc/design/web-app/components.adoc` § _ErrorState_ and § _The vocabulary is closed_; `doc/design/shared/starting-work.adoc` § _Discard_ and `doc/design/shared/starting-work-texts.adoc`; the checks `CC-V-04`, `UX-V-04`, `UX-V-06`, `VD-V-05b` of `doc/claude_review/`.

1. **The tab title names the plan and the epic (`CC-V-04`)**
 - What:
   - `ROUTE_TITLES` (`pm-web-app/src/lib/routes.ts:263`, built on `namedTitle` `:213`) takes only ids: plan and task (`:280-284`) pass `state.selectedPlanId`, epic and decomposition (`:285-288`) pass `state.selectedEpicId`, so the tab reads the id (`plan.view.title={plan}` in `plan_view.*.properties:1`, `epic.view.title={epic}` in `epic_view.*.properties:1`). The design says a plan, an epic, a project, a task is "named by their title in every view of both clients" and "never the id alone" (`texts-and-languages.adoc:195,197`).
   - The titles are already in the runtime store the layout spreads into the title state (`+layout.svelte:278-290` calls `ROUTE_TITLES[route]({...$runtimeStore, attentionTotal})`): `currentProcessTree` (`runtime.ts:174`, field `title`, set by `PlanView.svelte:1064-1088`) and `currentEpicTitle` (`runtime.ts:178`, `{epicId, title}`, set by `EpicView.svelte:471`; the breadcrumb of `TopBar.svelte:45-53` reads both). Extend `TitleState` (`routes.ts:~177`) with them and let plan, task, epic and decomposition use the title when it belongs to the selected id, and the existing `*.title.loading` key otherwise (never the id).
   - `EpicDecompositionView` and `StartView` do not set `currentEpicTitle`: the decomposition route shows the epic's `…title.loading` text until the outline sets the title, OR the view sets `currentEpicTitle` as `EpicView` does; the outline chooses the smaller change and records it. The project route keeps `project.explorer.title`.
   - One sentence in `texts-and-languages.adoc` § _Titles and Ids_ states that the browser tab follows the rule (today no design sentence says what a plan or epic tab shows).
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality, pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: implementer
 - Done when:
   - `routeTitles.test.ts` (`:57-71`, `:105-118`): with `selectedPlanId` and a `currentProcessTree` of that plan, `ROUTE_TITLES.plan` returns `{key: 'plan.view.title', args: {plan: <the title>}}`; with another plan's tree or none it returns the `.loading` key; the same for task, epic (`currentEpicTitle`) and decomposition (evidence order: `test-first`).
   - `src/routes/layout.test.ts` asserts `document.title` for a plan and an epic route after the title has loaded, in en and de, and with the open-decision count prefix (`decision.notify.tab_title`) kept (evidence order: `test-first`).
   - The browser check (see Standing Constraints) shows the tab of one plan and one epic reading its title (evidence order: `none`).

2. **Three views take their page width from a template (`UX-V-04`)**
 - What:
   - Three views set a page width of their own, which the design forbids ("A view sets no page width of its own", `view-density-and-filtering.adoc:38`; `README.adoc:259`): `SettingsView.svelte:1737-1741` (`.settings-view`, `max-width: 64rem`), `CleanupView.svelte:702-707` (`.cleanup-container`, `max-width: 1000px`), `ProjectExplorerView.svelte:1693-1700` (`.projects-lens`, `max-inline-size: 1400px`). None imports a page template, so `pageWidth.test.ts` (`VIEWS_ON_TEMPLATES`, `:21-33`, a hand-kept list of seven views, helper `pageWidthOffenders` in `src/test/templateStyle.ts:282-310`) cannot see them.
   - Move each view onto the template the design's table names for its kind (`view-density-and-filtering.adoc:18-38`; `DashboardPage` 1440 px, `ObjectPage`, `WizardPage` 720 px, `TriagePage` uncapped), drop its own width rule, and append the view to `VIEWS_ON_TEMPLATES` so the existing test pins it. Settings and the explorer match no interim bound the README allows; Cleanup's 1000 px is the README's interim bound for a table or card grid, so Cleanup may keep it ONLY if the design table names no template for it, and the outline records which.
   - A view that loses its reading measure on a wider page (Settings' forms at 1440 px instead of 1024 px) is handled inside the view with the measure the design names for a reading column, never a new page width.
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
 - Persona: implementer
 - Done when:
   - `pageWidth.test.ts` lists the three views in `VIEWS_ON_TEMPLATES` and its `pageWidthOffenders` call finds no `max-width`/`max-inline-size` on their page roots; removing the template import from one of them fails it (evidence order: `test-first`).
   - The browser check shows the three views at 1440 px and at 390 px with no horizontal overflow (evidence order: `none`).

3. **An unknown project shows the error pattern (`UX-V-06`)**
 - What:
   - `ProjectExplorerView.svelte:1216-1218` renders a missing project as `<p class="text-muted" data-testid="project-page-not-found">` with `project.page.not_found` ("No project is enrolled as {project}.", `projects.{en,de}.properties:204`). The design's error state shows a title, one fix sentence and the cause and the code under _Details_ (`components.adoc:446-456`; the shared component is `ErrorState.svelte`, which `ProjectExplorerView` already uses at `:1030,1043,1208,1289,1367,1432,1552`).
   - The missing project is a client inference (the list loaded and the id is absent), so no API code stands behind it; `project_not_found` is not a runtime code (`ApiErrorCode.java:57` has `PROJECT_NOT_ENROLLED`). Give the state its own `error.<code>.title`, `.cause`, `.fix` keys in `error.{en,de}.properties` (resolved by `displayError`, `display/index.ts:148-169`) with a fix that fits a mistyped address ("open the project list and choose one", not the generic "enrol the project first and repeat the act"), keep `data-testid="project-page-not-found"` on the wrapper, and offer one act, back to the project list (`navigateTo('projects')`, already used at `:1226`). The old `project.page.not_found` text leaves the packs if nothing else reads it.
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality, pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: implementer
 - Done when:
   - A new `ProjectExplorerView.test.ts` case with an unknown `requestedProjectId` expects the `error-state` with its heading, the act, and the code only inside `details` (evidence order: `test-first`).
   - `pm-web-e2e/tests/error-pattern.spec.js` (today only `/plans/does-not-exist`, `:27-48`) gains `/projects/does-not-exist` with the same assertions (evidence order: `test-first`).
   - The catalogue test (`catalogue.test.ts`) and the en/de key-parity check hold with the new keys; the text of the title, cause and fix is written in both languages (evidence order: `none`).

4. **Discard says what it does (the operator's decision of 2026-12-09)**
 - What:
   - Decision: Discard of a read-back keeps its behaviour (it closes the read-back, and in the start view reloads the cut the server already holds; it never undoes the instruction already sent; no daemon route, no client-side undo). Only the label and a help text change, so that the button no longer implies an undo. The design sentence is already right (`starting-work.adoc:206`: "the instruction is not undone, and a rollback belongs to the daemon").
   - The two read-back buttons are `EpicDecompositionView.svelte:507-509` (`read-back-discard`, key `decomposition.discard`, handler `:287-289`, `readBack = null` only) and `DecompositionReviewView.svelte:151-153` (`read-back-discard`, key `start.decomposition.discard`, used by `StartView.svelte:1284`, handler `:971-974`). Both keys are shared with a different meaning and MUST NOT change: `decomposition.discard` also labels the instruct dialog's Cancel (`EpicDecompositionView.svelte:569-571`, `instruct-cancel`), and `start.decomposition.discard` also labels the ended chat card's reject (`ChatPanel.svelte:148`, `WorkControlPanel.svelte:1276`). Add new keys for the read-back buttons (for example `decomposition.read_back.close` and a `.hint`) and wire both buttons to them.
   - Label and hint, both in en and de: the label closes ("Close" / "Schließen"); the hint says the change stays ("The change stays on the server; closing only hides this read-back." / "Die Änderung bleibt auf dem Server; Schließen blendet nur diese Rückmeldung aus."). The outline may refine the wording with the `ref-documentation` tone rules; it may not promise an undo. The hint is shown as text beside the button and is the button's `aria-describedby`, never only a tooltip.
   - NOT changed: `control.review.discard` (`FindingsReviewModal.svelte:369-373`, a real server call `discardReviewReadBack`, `EpicView.svelte:780-790`) and the terminal client's keys (`operator.start.decomposition.discard`, `start.decomposition.discarded`); the design text tables `starting-work-texts.adoc:361-363` and `starting-work.adoc:197,206` name the new keys.
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality, pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: implementer
 - Done when:
   - `DecompositionReviewView.test.ts:188-202` and a new `EpicDecompositionView.test.ts` case assert the label of `read-back-discard` in en and de and the hint wired as `aria-describedby`; `instruct-cancel` still reads "Discard"/"Verwirf die Änderung" (evidence order: `test-first`).
   - The catalogue keys exist in `decomposition.*` and `start.*` packs in both languages, the design tables list them, and `catalogue.test.ts` (`:346` lists the old key) is updated (evidence order: `none`).

5. **The chat, the work list and the refresh stop leaking across a switch (residue of PLAN-243 and PLAN-239)**
 - What: each item is read at its anchor first, fixed with the smallest change, and pinned by the assertion named. The group is the plan's largest; the outline orders it by file.
   - **Chat and work-list lifecycle.**
     - `DecisionView.svelte:932-934`: the `answered` handler calls `hideDecisionChat()` (`setChatOpen(false)`, `:1396`) when `chatTarget?.id === id`, without `ownsChatOf` (`:1180`: `!inPlace && …`), so an in-place decision clears the shared `chatOpen`. Guard it with `ownsChatOf` like `:661`, `:735-738` and `:1341`.
     - `PlanView.svelte:135,1062-1066`: `listProjectId` is only ever set, never cleared on a switch or a failed load, so the old project's work list stays under the new plan (`{#if listProjectId}` `:2164`). Clear it as `EpicView.svelte:495-507` does. `planProjectId` (`:129`) is unused: delete it.
     - `EpicView.svelte:99-103`: the chat effect's `epic === null` gate works for an epic switch only because the switch effect (`:51-70`) is declared first. Gate it on `shownEpicProcess` (`epic?.epic_id === epicId`, already derived near `:78`) so it no longer depends on declaration order. `EpicView.svelte:158-160` disconnects twice (`chatStore.disconnect()` then `releaseChatStoreByKey`, which disconnects itself, `registry.ts:44-50`): remove the redundant call.
     - `PlanView.svelte:326-339,151-166,179-186,201-203` (a lead the leaf confirmed by reading, not by running): `chatDocked = chatOpen && ended === null` reads `ended` from `plan?.ended`, which is the previous plan's during a switch and `null` before the first read, so a direct open of an ended plan with `chat=open`, or a switch from a running to an ended plan, opens the path stream before the read says "ended"; when it lands only `setVisible(false)` runs and the store is kept. Derive `ended` from the shown plan (`shownPlan`, `:123`), gate the dock effect on `shownPlan !== null`, and release the store on end as `EpicView.svelte:151-165` does. Verify by running the case first (it is a lead until a red test shows it).
   - **Refresh and request state.**
     - `OverviewView.svelte:776-800`: `selectProject` resets `endedError` but not `detailRefreshError` (`:85`, set `:467`, cleared only `:459`), so the old project's refresh notice stays beside the new project; and one shared `refreshing` flag (`:87`) is cleared by whichever `refreshAll` ends first (`:389`, `:1178`, `:1414`). Reset the error on a project switch; count overlapping refreshes (or a generation) so the flag clears when the last one ends.
     - `WorkControlPanel.svelte:1160-1170`: `archive-check-retry` is `disabled={busy}` only; `load()` (`:515-555`) sets no pending flag, so repeated clicks start parallel reads. Disable it while the read is pending.
     - `PlanView.svelte:642-696`: a newer `loadIntent` (the tab effect `:697`, a retry `:2515/2537/2561`) supersedes an event-triggered `loadIntent(true)` (`:957`) before it sets `intentAnnounced`, so the "the record changed" notice is lost although it changed. Keep the announcement of a superseded call when the newer read answers a newer revision.
     - `EpicDecompositionView.svelte:77-98,244-246,274-280,300-308`: `resetForSwitch` already resets `busy` and bumps `actionGeneration` (`:89-92`), so the claim "A-B-A resets `busy`" is a misreading; the real gap is that the data guards compare epic ids (`targetId !== epicId`), so a late answer of the FIRST visit of epic A installs a read-back, cut, committed state or error into the SECOND visit of A. Compare the generation as the `finally` blocks do (`:261,283,311`).
   - **Tests the landings left thin.**
     - `GitSourceIntakeModal.test.ts` covers an adopt in the first session (`:171`) and a late answer after Escape (`:190-221`); missing: close, reopen, adopt again shows `git-source-done` with its plan id, and the first session's late answer does not overwrite it (`GitSourceIntakeModal.svelte:40-67`, `adoptedIn`).
     - `EpicView.test.ts:1512-1571`: `waitFor(() => expect(pathEvents).not.toHaveBeenCalled())` (`:1570`) passes at its first poll, and `released` (`:1520`) is never asserted there. Make it wait for B's read to settle, assert `released`, and add the running-A to running-B switch with `?chat=open` (stream for B, one release of A).
     - `PlanView.test.ts:4349-4371` ("reads the other project's list") asserts only `getProjectDetail` was called with the new project and passes on the old code; replace it with the assertion of the first PlanView item above.
     - A browser check that the work list column scrolls: `WorkListColumn.svelte:275-287` scrolls (`overflow-y: auto`, 280 px) but the `running-work` scenario has too few rows (`scenarios/running-work.json`: 5 plans, 2 epics) and the column is `display: none` below 1024 px (`:326-330`, held by `work-list.spec.js:138-151` at 390 px). Add one scenario with more than twelve plans in one epic (a NEW scenario file, so no other spec's count moves; `running-work.json` is not edited) and a case in `work-list.spec.js` at 1440x900 asserting the column scrolls and keeps its selected row in view.
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
 - Persona: implementer
 - Done when:
   - For each item above a test fails on the code at `7811d888` and passes after the fix (evidence order: `test-first`): in-place answer keeps `chatOpen` true; plan A then plan B with a rejected load renders no `work-list-column` for A's project; epic running-A to running-B with `chatOpen` calls `chatStoreFor` for B only after B's read, `released` once; `disconnect` once when a running epic ends; an ended plan opened with `chat=open` never calls `subscribePathEvents`; the overview shows no refresh notice of the previous project after `selectProject`, and two overlapping `refreshAll` keep `refreshing` true until the last ends; `archive-check-retry` is disabled after the first click and the API is called once; a superseded `loadIntent(true)` still shows the changed notice; an A-B-A switch with the first visit's `submitInstruct` resolving late installs no read-back.
   - The new `work-list.spec.js` case passes with `-Pe2e` (evidence order: `none`).
   - An item whose red test cannot be made to fail on the old code is reported in the landing message as `not reproduced` and left unchanged, never fixed on a belief.

6. **The 31 raw elements move onto the closed vocabulary (`VD-V-05b`)**
 - What:
   - `pm-web-app/scripts/vocabulary-lint.mjs` (run: `cd pm-web-app && npm run lint:vocabulary`; part of `npm run lint`) counts a raw `<button>`, `<a>`, `<input>`, `<textarea>` or `<select>` (and a `<svelte:element>` of one) in any `.svelte` outside `src/lib/components/` and `src/test/`, and an outline removal outside `lib/components`. Its baseline `scripts/vocabulary-baseline.json` holds 31 findings in 11 files (per file and rule, no line numbers) and can only shrink; `vocabularyLint.test.ts:45-105` enforces that. The rule-to-component map is: button to `Button`, a to `Link`, input to `TextField`, textarea to `TextArea`, select to `SelectField`, outline to `tokens.css` (`--focus-ring`). The design rule is `components.adoc:26` ("The vocabulary is closed").
   - The findings (log of `b818009e`; `EpicView.svelte` moved +24 lines since and `PlanView.svelte` changes in deliverable 5, so regenerate with `node scripts/vocabulary-lint.mjs 2>&1 | grep '^warning'` first): `shell/BottomBar.svelte:136` button; `shell/CommandPalette.svelte:392` input; `shell/NavRail.svelte:111/177/206` button and `:191` input; `templates/GapStrip.svelte:153/187` button; `views/DecisionView.svelte:1770` button; `views/EpicView.svelte:1077/1296` a; `views/PlanView.svelte:1836/1860/2376/2463` button and `:1899` a; `views/ProcessDesigner.svelte:1173/1376/1555/1571` input, `:1234/1293/1459` button, `:1305` textarea; `views/ProjectExplorerView.svelte:1007/1504` select, `:1383` button, `:1520` input; `views/ProjectOnboardingView.svelte:721` input; `views/SettingsView.svelte:1275/1659` input.
   - Replace each with the vocabulary component and keep its behaviour, its test ids and its keyboard and focus order. A raw element the components cannot express (the nav rail's collapsed buttons, the palette's combobox input, an inline editable field) is NOT exempted and the vocabulary is NOT extended by this plan (a new component or prop is the operator's decision): it stays in the baseline, and the landing message lists each remaining entry with the reason and the missing prop. The baseline is rewritten only with `--write-baseline` after the count fell.
 - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
 - Persona: implementer
 - Done when:
   - `npm run lint:vocabulary -- --error` reports every converted element gone, `vocabulary-baseline.json` shrinks to exactly the entries listed as not expressible (target 0), and `vocabularyLint.test.ts` passes (evidence order: `none`).
   - Every converted view's existing tests pass unchanged except a selector that named the raw tag; the theme-readability audit (`npm run test:theme` in `pm-web-e2e`) and `-Pe2e` pass for the touched views (evidence order: `none`).
   - **Sonar:** the pull request's open new-code issues and the security hotspots still to review are read at the head after the push and stated as `sonar_open_new_issues=N` (`unknown` for a failed read, never `0`), with the rules left open.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle, so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop on it.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); not on the `Skills:` lines for the same reason.
  - Use only its `search` and `retrieve`, with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
  - Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
  - A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report, with the id and one line each. A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head: `./mvnw -pl pm-web-app verify`; `PM_MOCK_WEB_PORT=22490 PM_WEB_PORT=22491 ./mvnw -pl pm-web-e2e verify -Pe2e -am`; the full `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed. Run the `-Ppre-commit` command yourself, as written, and name its log in the landing report. The pm-api text packs and the mock runtime are part of the build (`-am`).
- **Ports of this plan:** mock web port `22490`, app port `22491` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks: start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22490`) and the app (`PM_MOCK_WEB_PORT=22490 ./pm-web-app/start.sh -p 22491`), pair afresh, take a snapshot before and after plus one screenshot per target named `{plan}-{target}-{before|after}` under `.plan/temp/playwright-mcp/`, then stop both. Targets: the tab of a plan and an epic (deliverable 1), Settings, Cleanup and the explorer at 1440 and 390 px (2), `/projects/does-not-exist` (3), the epic decomposition and the start read-back (4), a plan opened ended with the chat open (5), the nav rail and the palette (6). Without the MCP server the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **Web standards of `CLAUDE.md`:** no timer wait in a test (wait on the condition the code produces: an awaited event, a `waitFor` that can fail, or fake timers); text only through text-treating sinks, no `{@html}`; no new dependency or plugin; pre-1.0, no compatibility shim. Every new web text goes through the catalogue in en and de (the packs are shared with the terminal client, so a key the terminal also reads is never reworded here). Tests never read documentation (ADR 002). A test is fed with what the engine sends: no `page.route` rewrite that invents a wire value. Test input data comes from the test generators where the module has them.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection, transmitted as the lane's rule says.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. The change is large; if it passes 100 files or 20k lines, split the pull request by deliverable (the bots give no review above that) and merge the parts in order. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commit each red test before its fix**, so the test-first order shows in the history. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, and per item of deliverable 5 `fixed` or `not reproduced`, and per entry of deliverable 6 `converted` or `stays (reason)`. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: `ROUTE_TITLES` passes only ids for plan, task, epic and decomposition, and the project route has no project name — read at `pm-web-app/src/lib/routes.ts:263-288`, `TitleState` `:~177-190`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the browser title is set in one place from `ROUTE_TITLES[route]({...$runtimeStore, attentionTotal})` — read at `pm-web-app/src/routes/+layout.svelte:278-290`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the plan and epic titles are in the runtime store already (`currentProcessTree.title`, `currentEpicTitle`) — read at `pm-web-app/src/lib/stores/runtime.ts:174,178` and `pm-web-app/src/lib/views/EpicView.svelte:471`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the design never says what a plan or epic tab shows, and says a plan, epic, project or task is named by its title and never by the id alone — read at `doc/design/shared/texts-and-languages.adoc:195,197`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: three views set their own width and import no page template, so the width test cannot see them — read at `pm-web-app/src/lib/views/SettingsView.svelte:1737-1741`, `CleanupView.svelte:702-707`, `ProjectExplorerView.svelte:1693-1700`, `pm-web-app/src/lib/templates/pageWidth.test.ts:21-33`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- HYPOTHESIS: the design table of page templates names a template for Settings, Cleanup and the explorer (a Settings page on `DashboardPage` or `ObjectPage`, the explorer on `TriagePage`) — confirm/refute at `doc/design/web-app/view-density-and-filtering.adoc` § _Page Templates_ (`:18-38`) and `doc/design/web-app/README.adoc:259` (verify-at-outline)
- OBSERVED: a missing project renders a bare muted paragraph, not the error pattern, and no test covers it — read at `pm-web-app/src/lib/views/ProjectExplorerView.svelte:1216-1218`, `pm-web-e2e/tests/error-pattern.spec.js:27-48`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: `project_not_found` is not a runtime code; the nearest is `PROJECT_NOT_ENROLLED` and its fix text does not fit a mistyped address — read at `pm-api/src/main/java/de/planmarshall/api/ApiErrorCode.java:57`, `pm-api/src/main/resources/messages/error.en.properties:39-41`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the two read-back Discard buttons share their keys with the instruct dialog's Cancel and the ended chat card's reject — read at `pm-web-app/src/lib/views/EpicDecompositionView.svelte:507-509,569-571`, `pm-web-app/src/lib/views/DecompositionReviewView.svelte:151-153`, `pm-web-app/src/lib/components/ChatPanel.svelte:148`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the design sentence on Discard is already correct and the label is what implies an undo — read at `doc/design/shared/starting-work.adoc:206`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the in-place decision's `answered` handler closes the shared chat without `ownsChatOf` — read at `pm-web-app/src/lib/views/DecisionView.svelte:932-934,1180`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: `PlanView` never clears `listProjectId` and `planProjectId` is unused — read at `pm-web-app/src/lib/views/PlanView.svelte:129,135,1062-1066`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the epic chat effect's `epic === null` gate holds only because of the declaration order of the switch effect, and the chat disconnect is redundant — read at `pm-web-app/src/lib/views/EpicView.svelte:99-103,51-70,158-160`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- HYPOTHESIS: `PlanView` opens the path stream of an ended plan before the read says "ended", and keeps the store after — confirm/refute by running the red test at `pm-web-app/src/lib/views/PlanView.svelte:151-203,326-339` (verify-at-outline; the leaf read it, nobody ran it)
- OBSERVED: `selectProject` does not reset `detailRefreshError`, and one `refreshing` flag is shared by overlapping refreshes — read at `pm-web-app/src/lib/views/OverviewView.svelte:85,87,459,467,776-800`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the archive check retry is disabled only by `busy`, and a superseded `loadIntent` drops the changed notice — read at `pm-web-app/src/lib/components/WorkControlPanel.svelte:1160-1170`, `pm-web-app/src/lib/views/PlanView.svelte:642-697`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: `resetForSwitch` resets `busy` and the generation; the A-B-A gap is the id compare of the late data guards — read at `pm-web-app/src/lib/views/EpicDecompositionView.svelte:77-98,244-246,274-280,300-308`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the thin tests (`waitFor(not.toHaveBeenCalled())` at its first poll, `released` unasserted, "reads the other project's list" passing on old code, no reopen-then-adopt case) — read at `pm-web-app/src/lib/views/EpicView.test.ts:1512-1571`, `PlanView.test.ts:4349-4371`, `GitSourceIntakeModal.test.ts:171-221`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the work list column is `display: none` below 1024 px and the `running-work` scenario has five plans — read at `pm-web-app/src/lib/components/WorkListColumn.svelte:326-330`, `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- OBSERVED: the vocabulary lint counts 31 findings in 11 files and its baseline can only shrink — read at `pm-web-app/scripts/vocabulary-lint.mjs`, `pm-web-app/scripts/vocabulary-baseline.json`, `pm-web-app/src/lib/vocabularyLint.test.ts:45-105`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/staging | rescoped: n/a | evidence: read at origin/main 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 by a read-only leaf on 2026-12-09, anchors as cited in the claim
- Verify-first clause: the line numbers were read at `7811d888`; PLAN-74 (documents only) and PLAN-24 (documents only) run beside this plan and touch no web file. Re-read every anchor at the head before scoping; a claim that no longer holds is dropped and recorded, never fixed on a belief.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/routes.ts`
- OBSERVED: `pm-web-app/src/lib/routeTitles.test.ts`
- OBSERVED: `pm-web-app/src/routes/layout.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- OBSERVED: `pm-web-app/src/lib/templates/pageWidth.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/GitSourceIntakeModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/GitSourceIntakeModal.test.ts`
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/NavRail.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/GapStrip.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- OBSERVED: `pm-web-app/scripts/vocabulary-baseline.json`
- OBSERVED: `pm-web-app/src/lib/vocabularyLint.test.ts`
- OBSERVED: `pm-web-e2e/tests/error-pattern.spec.js`
- OBSERVED: `pm-web-e2e/tests/work-list.spec.js`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json` (read only; a new scenario file is added beside it)
- OBSERVED: `pm-api/src/main/resources/messages/error.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/error.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/decomposition.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/decomposition.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties`
- OBSERVED: `doc/design/shared/texts-and-languages.adoc` [append]
- OBSERVED: `doc/design/shared/starting-work.adoc`
- OBSERVED: `doc/design/shared/starting-work-texts.adoc`
- OBSERVED: `doc/design/web-app/view-density-and-filtering.adoc` [append]

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at staging, 2026-12-09): the running PLAN-74 shares one design document, `view-density-and-filtering.adoc` (documents only, never a block); the staged PLAN-140 shares two files; the parked PLAN-193 shares twelve code files, which would block only if it were un-parked and emitted beside this plan (it is held for the operator's contract decision, Q6). Whichever merges second merges `main` and keeps both changes; the cross-check is re-run at emit.
- Adjacent to: the seventh phase, the digit keys and the text-guard rule `CC-F-05` (left out above, operator decisions); the terminal client's Discard keys (unchanged); the corrective documentation plan for the two verification result documents (not staged)

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-249-web-verification-residue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

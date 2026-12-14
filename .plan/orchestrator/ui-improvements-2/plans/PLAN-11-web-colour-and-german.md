# PLAN-11: Colour and face at rest, and the German interface

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from PLAN-1's visual assessment (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, PR #829),
> inbox messages `claude-ui-visual-assessment-007` (cluster CL-7, colour and face at rest) and `-008` (cluster CL-8, German and wording), kind `finding`, drained the same day.
> The operator chose "merge by area, keep everything": the eight deliverables of the two clusters are combined into six. This spec is SELF-SUFFICIENT. **It adds no dependency.**
> Six deliverables, the cap. Findings are PLAN-1's reading at `1d1e0295`; each binds here only after the same fact is read at HEAD.

## Objective

The web app uses colour and words where the design says it should not. A failed check on the epic decomposition paints the whole card edge red; paths and ids in five places are set in
Courier instead of the app's mono face; the brand colour marks a count, a marker and the system banners beside the bar's brand primary; the focus ring is drawn on load on the report title and the secret
field; an untrusted PR's paths are listed in the attention colour; "in my own words" on a decision is centred ghost text with labels in mixed case. The German interface shows English ("Deliverables",
"Schritt 2 von 10: Identity", "4 von 4 Tasks", "Prüfe die Findings", the runtime's setup summaries verbatim), acts that are not the _du_ imperative, two words for retry, headings written as questions, and
a bottom bar that hyphenates "Entscheidun-gen". Fix them with a test that fails first for each.

## Deliverables

1. **Danger and attention colour on the icon, brand only for the primary, focus and selection, and no undefined badge class**
   - What: a failed check on the epic decomposition paints the whole card edge red and the sentence in the danger colour: the colour sits on the icon only (`README.adoc:396`); an untrusted PR's paths are listed in the attention colour: the text colour. The brand colour marks a count ("4 unread reports"), a marker ("this one" as a brand pill) and, on a draining System, the Cleanup banner and the Update box beside the bar's brand primary: brand only for the primary, focus and selection (`components.adoc:28`, `components-tags.adoc:66,131`). The act menu's "Cancel" in the danger text colour is by design (`components.adoc:172`) and stays. The task rows of `NodeNarrative` (`NodeNarrative.svelte:181`) and the activity log's `tool-failed` marker (`PlanView.svelte:2122`, a tool-call row, not a task row) carry the classes `badge`, `badge--state`, `badge--state-*`, `badge--warning` and `badge--danger` that no stylesheet defines (DE-32, the badge half, from PLAN-12): they use the app's state label instead. The leaf-task rows of the plan's process tree (`PlanView.svelte:1944,1948`) are NOT here: PLAN-13 Deliverable 4 replaces that tree and rebuilds them with `StatusLabel` (the operator, 2026-12-14). The running node's colour (`--color-brand` to `--color-running`) is NOT here either: PLAN-13 Deliverable 4 owns it alone (the operator, 2026-12-14).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: component tests assert by markup or class that the decomposition's failed check puts the danger colour on its icon only and not on the card edge or the sentence, and the `<style>` source read through `stylesheetOf` holds no danger colour rule on the card edge or the sentence; the untrusted paths use the text colour class, and the `<style>` rule of the reports count, the access marker and the system banners names no brand colour (a rule read from the source, never a computed colour: jsdom loads no component CSS); a `NodeNarrative` test asserts that no task row carries, and a `PlanView` test that the `tool-failed` marker does not carry, a class no stylesheet defines (`badge`, `badge--state`, `badge--state-*`, `badge--warning`, `badge--danger`) and that the app's state label is used; the colours themselves are read in the browser check (evidence order: `test-first`).
2. **The mono face, the focus ring and the decision's own-words act**
   - What: paths and ids in five places are set in the generic `monospace` (Courier) instead of `var(--font-mono)` (`README.adoc:340`). The focus ring is drawn on load on the report title and the secret field: it shows for keyboard focus only (`:focus-visible`). "In my own words" on a decision is centred ghost text and its labels mix cases: an option or a button, labels in sentence case.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: `git grep -n "font-family: monospace" -- pm-web-app/src` is empty and the five places use `var(--font-mono)`; the `<style>` source read through `stylesheetOf` draws the ring under `:focus-visible` only, with no `:focus` rule that draws it on load, and the five places' rules name `var(--font-mono)` (a rule from the source, never a computed style or a computed outline); a component test asserts by markup that "In my own words" is an option or a button and its labels are in sentence case; the ring on load and the face are shown in the browser check (evidence order: `test-first`).
3. **Catalogue German, acts and headings, and the restored draft's notice**
   - What: no German value named below stays English: the report heading "Deliverables" (`reports.de.properties:57`), "Schritt 2 von 10: Identity", "4 von 4 Tasks" (`overview.de.properties:69`; the German kind word is "Aufgabe", `components-tags.adoc:208`), "Prüfe die Findings" on the epic (source not traced: find it). Every `de` act is a _du_ imperative ("Speichern" at `common.de.properties:274`, "Geheimnis speichern" in `entry.de.properties`); retry reads "Versuche es erneut" everywhere, not "Erneut versuchen" at `common.de.properties:85,273,303` beside "Versuche es erneut" at `projects.de`, `system.de` and `start.de` (`texts-and-languages.adoc:98-99`); the headings written as questions become statements (`README.adoc:342`). The English catalogues change where a key's English text must change too. The designer's restored-draft notice ("Your draft from {time} is back.") is a full-width band in the danger tone with a red discard title (DE-21, from PLAN-12): it becomes the neutral notice with a plain title.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: the catalogue test passes and no `de` value named above is English; "Tasks" reads "Aufgaben"; every `de` act is a _du_ imperative, retry is "Versuche es erneut" everywhere and the listed headings are statements; a `ProcessDesigner` test asserts the neutral notice for "Your draft from {time} is back." by its class or `role` (the neutral notice's, not the danger one's) and a plain title of the discard question, never by a computed colour, which a test environment without the component's CSS cannot show (the tone itself is read in the browser check) (evidence order: `test-first`).
4. **The runtime's setup summaries in German**
   - What: `SettingsView.svelte:1157` shows the runtime's setup summaries verbatim ("English, models English", "4 models on 2 harnesses") in the German interface: build each aspect's summary from the catalogue by aspect, or name the runtime's text as the runtime's. Check whether the engine localises the summary: if it does not, that is a lead for `pm-mcp-core`, recorded in the landing report and not written into that repository from here.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `SettingsView` test asserts the German summary of an aspect, or the runtime's text is named as such on screen; the landing report records the engine lead (evidence order: `test-first`).
5. **The bottom bar and the casing**
   - What: the bottom bar hyphenates "Entscheidun-gen": `hyphens: none` on its labels; sentence case for the heading "alongside"; "last used since 12:13" reads "last used at 12:13" (`en` and `de`).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a `BottomBar` component test asserts the labels' class and the `<style>` source read through `stylesheetOf` holds `hyphens: none` on it (jsdom hyphenates nothing; the unbroken "Entscheidungen" is shown in the browser check at 390 px); a catalogue test asserts the sentence case and "last used at" (evidence order: `test-first`).
6. **Browser check**
   - What: the decomposition's failed check, the five mono places, the reports count, the draining System, the focus ring on load, the decision, the German Settings, report, epic and bottom bar, the designer's restored-draft notice and the task rows and the `tool-failed` marker with the app's state label, at 1440, 1024 and 390 px, `en` and `de`, light and dark.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: the landing report names each place checked and what was seen (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **Layout evidence (the operator, 2026-12-14).** The component tests run in jsdom with no component CSS and no layout (`vite.config.ts:162-194`; every geometry unit test today mocks its numbers), so a claim about geometry (one line, wraps, cut, an edge, fits, a width) is never asserted by a component test or a computed style there, and neither is a colour, a face or a ring: no assertion of a computed colour or computed style in jsdom. A MAJOR finding's geometry is asserted first-failing in Playwright at its named width (`boundingBox`, `scrollWidth <= clientWidth`, a height against the line height; the helpers `expectNoHorizontalOverflow` and `expectWithinViewport` of `pm-web-e2e/tests/mobile.spec.js:31-42` are the pattern). Every other claim about how a thing is drawn is asserted by markup or class in the component test plus the component's `<style>` rule read through `stylesheetOf` (`pm-web-app/src/lib/test/stylesheet.ts`), and shown in the browser check.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20110 PM_WEB_PORT=20111 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20110`, app `20111` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin, and no new component** (a new component is the operator's decision: stop and report). Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- HYPOTHESIS (read by PLAN-1's session at `1d1e0295`; verify-at-outline): cluster CL-7, findings VA-38 to VA-43 and VA-55 (colour and face at rest; VA-41 to VA-43 are polish); cluster CL-8, findings VA-44 to VA-47 (German and wording; VA-44 is the major one, VA-47 polish); which VA number belongs to which sentence is in the assessment document
- OBSERVED: the assessment document is in PLAN-1's pull request #829; the screenshot names are in inbox messages `claude-ui-visual-assessment-007` and `-008`; the German message keys are named with file and line in the second one
- HYPOTHESIS: the English catalogue files named in `-008` change only where the English text itself must change; the register's `OD 30` (`L3-12`, German texts of the TERMINAL client) is a different client and is not merged here

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- OBSERVED: `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- OBSERVED: `pm-web-app/src/lib/components/SourceList.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte`
- OBSERVED: `pm-api/src/main/resources/messages/reports.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/entry.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/settings.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/settings.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/system.de.properties`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-6, PLAN-10
- It runs last of the WS-03 view plans, in the serial chain PLAN-5, 8, 9, 10, 6, 11: after PLAN-10 and after PLAN-6. Overlaps with: PLAN-2 (`SettingsView.svelte`, `DecisionView.svelte`), PLAN-5 (`ReportsView`, `SettingsView`, `SystemView`, `CompletionReportView`, `SourceList`, `DecisionView`), PLAN-8, PLAN-9 and PLAN-10 (view files) and PLAN-2's new `shortcuts.*.properties` catalogue (measured with `corpus cross-check` after staging). Mostly small hunks in files the others restyle, each taking the merge of the plan before it. The running node's colour and the leaf-task badges of the process tree are PLAN-13's alone (Deliverable 4).
- Adjacent to: the German texts of the terminal client (register A, `OD 30`), a different client.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-11-web-colour-and-german.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

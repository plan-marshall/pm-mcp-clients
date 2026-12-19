# PLAN-2: One registry for the web app's keyboard shortcuts, a help for them, and the core acts bound

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, one shippable unit. Staged 2026-12-13 from the inbox message `audit-notary-plan-12-keyboard-shortcuts-001` (kind `finding`, sender
> plan `plan-12-keyboard-shortcuts` of the Audit Notary project, drained the same day; archived under `inbox/archive/`). That plan had NOT landed
> when it wrote the message (it has since: `ab45d158`, #150, 2026-12-13; the outline re-reads the four defaults against that landing): everything below taken from it is "reported by that plan's executors" and is re-checked against THIS app's code
> before it binds. This spec is SELF-SUFFICIENT. **It adds no dependency** (no hotkey library). Six deliverables, in order.
> Fifth grill run (2026-12-15): save is `Ctrl/Cmd+Enter` (the textarea convention at `forms/index.ts:97`), no `Cmd/Ctrl+S`; the "Aria strings" constraint is gone; Deliverable 6 asserts one `Escape` only (Q7 is a guard, no tooltip component); the single-key setting is browser-local on the "This browser" tab; the design's `Ctrl+←/→`, `[`/`]`, `j`/`k` have a stated default; the skip link and the focus after a palette result move from Deliverable 5 to Deliverable 3; PLAN-8 is now a dependency; new `de` strings follow PLAN-11's German rule set.
> Sixth pass (2026-12-15): Deliverable 5 says the existing hint text, not a tooltip, names the keys.

## Objective

The web app handles the keyboard in about a dozen private places: the command palette's window listener (`CommandPalette.svelte:369`), the filter's `/`
(`FilterInput.svelte:68`), the dialog's Escape (`Dialog.svelte:228`), the act menu (`ActMenu.svelte:186`), the page templates' `onKeydown`
(`ObjectPage`, `WizardPage`, `TriagePage`, `GapStrip`), the decision detail (`DecisionView.svelte:1898`), the chat and the composer. No file lists them, no
screen shows them, no element announces them (`aria-keyshortcuts` appears nowhere), and the register's `UX-P-06` (a digit shortcut in the decision
view) is still open. Build one registry that holds every binding with its scope, move the existing keys into it unchanged in intent, show them
(a help, the hint on the act, the palette), and bind the core acts — "do not overdo it": about a dozen bindings, each with a reason in a table.

## Deliverables

1. **Assess first, bind second: the keyboard design**
   - What: a written assessment in a new `doc/design/web-app/keyboard.adoc` (linked from `README.adoc`): every lens and act (create, save as `Ctrl/Cmd+Enter`, next/previous,
     switch lens, open search, go to a lens, close/back, the acts of dialogs and of the decision detail) with how often it is used and whether a
     shortcut is worth having, as ONE table: act, place, shortcut or none, why. Target: about a dozen new bindings plus the existing ones
     (`Ctrl/Cmd+K`, `/`, `Escape`). The rules of the registry (Deliverable 2) are stated there, with their sources: WCAG 2.1 SC 2.1.4 *Character Key
     Shortcuts*, the browser/OS reserved combinations list (`Cmd/Ctrl+N`, `+T`, `+W`, `+L`, `+R`, `+F` among them) with where it comes from, and the four
     decisions below. **Save is `Ctrl/Cmd+Enter`** and nothing binds `Cmd/Ctrl+S` (the operator, 2026-12-15): it extends the convention the app already has for text areas (`handleTextAreaKeyDown`, `forms/index.ts:97`: `Enter` with `ctrlKey` or `metaKey`), and `git grep -niE "meta\+s|control\+s" -- pm-web-app/src` finds nothing at HEAD. The design's own key table has three rows the app does not build (`Ctrl+←/→`, `[`/`]`, `j`/`k`, `navigation.adoc:236-258`; only `TriagePage.svelte:490-491` has the first two): **the stated default is "build `Ctrl+←/→` and `[`/`]`, amend `j`/`k` away"**; the lane may decide otherwise with a reason in the table, and lists each of the three choices in the landing report. The product requirement for the keyboard belongs to the documentation repository (`plan-marshall-documentation`); name it as a lead
     in the landing report, never write it here.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: the table has a reason in every row and a binding or `none` in every row; the four decisions are recorded as taken; the table starts from the key table of `doc/design/web-app/navigation.adoc:236-258` and records for each of its rows `bound` or `amended` (`Ctrl+←/→` and `[`/`]` bound and `j`/`k` amended away, unless the lane gives a reason for another choice), and it carries the skip link and the focus after a palette navigation as rows (folded in from VA-49 to VA-51, see Provenance), and beside each act a column "terminal" with the terminal client's key for the same act (`?`, `/`, `Esc`, `q`, `↑`/`↓`, `Enter`, `o`, `E`/`R`/`S`; the terminal's keys as agreed on 2026-12-14, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` § The Key Matrix and § The Agreed Design) stating the two differences as intended (`g`: the first row of a list in the terminal, the first key of _go to a lens_ here; a digit: a group or a numbered row in the terminal overview, a lens by its rail position after `g` here), and a line that a change of a shared key is made in both clients' design documents, with a link to the terminal's key list (`doc/design/terminal-client/02-levels.adoc`) (folded in from the terminal assessment, see Provenance) (evidence order: `none`).
2. **The registry and its tests, before any component changes**
   - What: `pm-web-app/src/lib/components/shortcuts.ts` holds every binding with its scope (global, a lens, a sheet, a dialog), a label key and a handler, one
     listener per scope; it renders the visible hint (`⌘` on macOS, `Ctrl` elsewhere) and the `aria-keyshortcuts` string. The rules (copy these, they are the
     part worth copying): a binding never fires while the focus is in a text field **unless it carries Cmd/Ctrl**; an Alt-only binding never fires in a text
     field (the operator, 2026-12-14: on macOS Option composes characters, on a German Mac Option+L is `@`, Option+5 `[`, Option+8 `{`, and the designer's
     editor needs them); a single-character
     binding can be switched off, and with it off its hint and `aria-keyshortcuts` disappear too; no binding takes a reserved browser/OS combination;
     a sequence ("go to a lens") only under the 2.1.4 rule; a disabled act's binding only moves the focus to it (and its reason); a modified letter
     key matches by the physical key (`event.code`), not `event.key`, so a non-Latin layout works. No hotkey dependency.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: `shortcuts.test.ts` fails at `1d1e0295` (the file does not exist) and passes with the change; it covers scope, no firing in a text field without Cmd/Ctrl, no Alt-only binding firing in a text field, no reserved combination, the platform hint, the switch-off and `event.code` matching (evidence order: `test-first`).
3. **Move the existing keys into the registry, behaviour unchanged**
   - What: first an explicit sweep of every `.svelte` and `.ts` file for private key handling (`git grep -nE "onkeydown|on:keydown|svelte:window|addEventListener\(['\"]key" -- pm-web-app/src`, minus tests; a grep done earlier is not trusted: the Audit Notary plan found a fourth window-level listener its earlier spec missed), recorded as a list in the landing report with the disposition of each (`moved`, `element-level widget key, stays`, `removed`). Then move: the palette (`Ctrl/Cmd+K`, only without Alt or Shift), the filter `/`, the dialog's Escape, the act menu, the template keys and the decision detail's keys. An element-level key of one control (arrows, Enter and Escape inside a combobox, radio group, number field) is the widget pattern and stays with its element. The designer's global keys, bound on the element by PLAN-13, PLAN-14 and PLAN-15 (`Alt`+`O` of PLAN-13 and any global key PLAN-14 and PLAN-15 add), are moved too; their widget keys (the tree's and the lists' arrows, `Enter`, `Escape` inside a widget, the drawer's `Escape`) stay on the element. The Escape handler of `ChatPanel.svelte:85` is recorded in the sweep list as a handler that STAYS and is not moved. A component no longer tests `event.key` for a shortcut itself. **Two small additions ride here, moved from Deliverable 5 (the operator, 2026-12-15, so the shell is touched early and once):** the skip link and the focus after a palette result. The skip link is the first focusable element of the shell (WCAG 2.4.1, VA-50): it stands in `AppShell.svelte` before `<NavRail/>` and moves the focus to `<main class="app-body">`, which gets an id (`AppShell.svelte:70-84`; today the first focusable is the rail's `brand-home` on a desktop and the breadcrumb below 768 px, where the rail is hidden); after a palette result is opened the focus is on the opened object's heading (VA-49; the rule is stated in Deliverable 1, not cited from `navigation.adoc:261`). Their strings follow the shared German rule set (Standing Constraints).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: every existing component test of a moved key passes unchanged; each moved key has one registry test that runs its act; the sweep list is in the landing report; the `/` key is moved FIXED, not unchanged: a registry test asserts that `/` focuses the filter on a view that has one and opens the palette elsewhere, as `navigation.adoc:250` and `view-density-and-filtering.adoc:62` say (VA-48; today the palette's capture-phase listener takes `/` first); a `CommandPalette` test asserts that after a result is opened the focus is on the opened object's heading (VA-49), and a shell test asserts that the skip link is the first focusable element of `AppShell` and moves the focus to the `<main>` that carries the id (evidence order: `test-first`).
4. **The help, the hint on the act, the palette, the setting**
   - What: a help dialog (`ShortcutHelp.svelte`, a `Dialog`, no new piece beyond it) listing every binding of the current place, grouped by scope, opened with the help key and from the command palette; the palette shows each command's binding beside it; a `shortcut` prop on `Button` and `Link` that sets the existing hint text (the advisory the app already draws; no tooltip component is added) and `aria-keyshortcuts` from the registry; ONE general setting ("Single-key shortcuts", default on) that switches the single-character bindings off (Deliverable 2's rule). **The setting is browser-local (the operator, 2026-12-15):** it stands on the "This browser" tab of Settings (`web.settings.tab.browser`, `SettingsView.svelte:1505`) beside theme and language and is stored in `preferences.ts` as they are; nothing else writes it. All strings in `en` and `de` in the catalogue; every new `de` string follows the shared German rule set (Standing Constraints).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: tests assert the help's content equals the registry's bindings for the place, the palette entry, the prop's output on `Button` and `Link`, and that the setting off removes the hint and the attribute of every single-character binding (evidence order: `test-first`).
5. **The core acts are bound, per lens**
   - What: from the table of Deliverable 1, through the registry only: create on the list columns, save as `Ctrl/Cmd+Enter` on the sheets that save (only when the sheet holds changes, and never a status act such as submit for review or release; no `Cmd/Ctrl+S`), go-to-lens, the decision detail's digit choice (`UX-P-06`), next/previous where a pager exists. Each bound act carries `aria-keyshortcuts` and the existing hint text that names the keys (no tooltip component).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: one test per binding asserts that it runs its act and that it does nothing in a text field unless it carries `Cmd` or `Ctrl` (an `Alt`-only binding never fires in a text field, whatever the key, decision Q8: macOS `Option` composes characters); the `UX-P-06` test asserts the digit picks the option the label names; the skip link and the focus after a palette result are Deliverable 3's, not tested here (evidence order: `test-first`).
6. **The keyboard-only workday path, run early; and the Escape trap**
   - What: one Playwright spec `pm-web-e2e/tests/keyboard.spec.js` that drives search, go to a lens, create, save and close by keyboard only; write it in the same task as Deliverable 4 and RUN it then, not at the end (the Audit Notary spec failed at its first run and its later steps had never executed). The Escape check is a guard (decision Q7, the operator 2026-12-15): no tooltip component exists and none is added; the spec drives the help dialog open by keyboard and asserts that ONE `Escape` press closes it. It is first-failing only if the Close-button focus path needs two presses (WCAG 1.4.13 is the reason); in that case the fix is that the advisory shows only for `:focus-visible` focus and never cancels Escape. Two presses are never accepted (the operator, 2026-12-14).
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:javascript
   - Done when: `keyboard.spec.js` passes under `-Pe2e` on the final head and its first run is recorded in the landing report; the spec asserts that one `Escape` press closes the help dialog opened by keyboard (decision Q7; a Playwright assertion, first-failing if the Close-button focus path needs two presses); the spec also checks the skip link and the focus after a palette navigation, both built in Deliverable 3 (evidence order: `none`).
7. The machine chip's focus ring is not clipped, and the shell's chip and trail tests can fail
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
8. The tab strip keeps its keyboard focus ring while it scrolls, and the focus after a layout change lands on the right control
   - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-8, PR #874 merged as 49b0029d; read by the orchestrator's leaf and the CSS re-read by the orchestrator at that merge; re-read again at this plan's head, since the keyboard work changes focus handling.) The machine chip became a button, and `.app-header__machine` of TopBar.svelte is an inline-flex wrapper with `overflow: hidden` and no padding directly around it, while the app's focus indicator is a box-shadow outside the border box (`styles/base.css`, `button:focus-visible`), so a keyboard focus ring of the chip is cut on every side (WCAG 2.4.7): the wrapper keeps the ring whole while still letting the chip shrink and truncate, shown in the browser at 1440, 1024 and 390 px with the chip focused by the keyboard, and a test reads the `<style>` source through `stylesheetOf` and fails while the wrapper clips its child's outline (evidence order: test-first). The screen-reader description of the chip leads with the label 'Machine:' and then the connection sentence (today `descriptionIds` is `[describedBy, prefixId]` in Chip.svelte, so the label trails). TopBar.test.ts asserts 'visually hidden' by the `.sr-only` class alone, which stays green when the rule is deleted: the rule's declarations are read through `stylesheetOf`, and the case 'keeps the trail and the actions in one row by markup', which passes on the old markup, is dropped or rewritten to assert what the change made; the case fails when the rule is removed (evidence order: mutation-after). routeTitles.test.ts uses an onboarding id and project name that are equal, so reverting the read of `routes.ts` to the old field stays green: the case uses two different values and fails on the old field; (Provenance: folded in 2026-12-17 from the landing analysis of PLAN-9, PR #879 merged as 99f59e90, findings L3-1 (major), L3-7 and L3-10 of landings/PLAN-9.md; read by the orchestrator's leaf and re-read by the orchestrator at that merge: Tabs.svelte .tabs has overflow-x auto (a scroll container), .tabs__tab has padding var(--space-2) 0 and no focus rule of its own, and the global focus style of pm-web-app/src/styles/base.css:80-86 is a box-shadow ring, which a scroll container clips at its padding box; the same kind of clip as the machine chip of PLAN-8; re-read again at this plan's head before anything is built, a point that no longer holds is recorded, not built.) (a) The keyboard focus ring of every tab in Tabs.svelte is shown whole on all sides while the strip scrolls: the strip leaves room for the ring inside its own box (padding or an inset ring), and a Tabs test reads that rule from the component's style through stylesheetOf and fails when the room is removed; the measured clip is not asserted by jsdom, a Playwright check at 390 px reads the ring's box against the strip's box for the first and the last tab. Every place that uses Tabs (PlanView, EpicView, ProjectExplorerView, SettingsView, CleanupView, GitSourceIntakeModal) shows the same strip, and the landing report names them. (b) The active tab is brought into view also when the strip's size changes (a resize, a late font load), not only when the selection or the tab list changes; a test fails when the resize path is removed. (c) ActionBar.restoreFocusAfterLayoutChange puts the focus back on the overflow button of its own bar, bound to the component, and not on the first bar of the page; a test with two bars on one page fails when the page-wide query is used. The landing report names, per point, the test that went red and the removal that did it.

## Decisions (taken by the operator 2026-12-14, "as proposed")

The four questions that changed the Audit Notary plan's design, answered for this app by the operator on 2026-12-14. They bind; the outline does not reopen them:

| Question | Decision |
|---|---|
| The help key | `?`, switchable off by the single-key setting; also reachable from the command palette. |
| Where the key-hints switch lives | One general setting "Single-key shortcuts", browser-local, on the "This browser" tab of Settings beside theme and language. |
| Go to a lens | `g`, then the item's position in the rail (1-9); the same keys in `en` and `de`; follows the rail's configured items. Letters of lens names are rejected because they differ per language. |
| Closing the help with the keyboard | One Escape press, always. Two presses are never accepted. A guard only: no tooltip component is added; Deliverable 6 asserts that one press closes the help dialog opened by keyboard. |

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- **The source is a lead.** The Audit Notary message is another project's report of a plan that had not merged; each of its statements binds here only after the same fact is read in THIS app. Its code is never copied: read its approach, write this app's.
- **German.** Every new `de` string of this plan follows the ONE shared German rule set written in PLAN-11's Standing Constraints (du-imperative, the glossary applied catalogue-wide, runtime text labelled); it is cited there by name and not repeated here.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20020 PM_WEB_PORT=20021 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20020`, app `20021` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair). A long Playwright run needs an explicit build timeout.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: the web app has no shortcut registry and no `aria-keyshortcuts` (`grep -rnE "aria-keyshortcuts|keyshortcut" pm-web-app/src` finds nothing); the documented keys are `Ctrl+K` and `/` for the find panel (`doc/design/web-app/README.adoc:94`) — read at `1d1e0295`
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: no aria-keyshortcuts or keyshortcut in pm-web-app/src; doc/design/web-app/README.adoc:95 still names Ctrl+K and /
- OBSERVED: private key handlers at `CommandPalette.svelte:369` (window, capture), `FilterInput.svelte:68` (window, `/`), `Dialog.svelte:228` (window, capture), `ActMenu.svelte:186` (`svelte:window`), `ChatPanel.svelte:85` (window, Escape), `ObjectPage.svelte:186`, `WizardPage.svelte:112`, `TriagePage.svelte:514`, `GapStrip.svelte:148`, `DecisionView.svelte:1898`, `Chat.svelte:613`, `Compose.svelte:166` — read at `1d1e0295` (a `grep` of `.svelte` and `.ts`, tests excluded; not a claim of completeness: see Deliverable 3)
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: all twelve key handlers still exist; CommandPalette.svelte now :382 (was :369) and DecisionView onDetailKeydown bound :1928 (was :1898); further keydown sites now exist, the claim never asserted completeness
- OBSERVED: `doc/design/web-app/interaction-affordances.adoc:60` names "shortcut" as a word a hover advisory may carry, and nothing defines a binding — read at `1d1e0295`
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: interaction-affordances.adoc:60 still lists Shortcut or state as an advisory kind; the key table is navigation.adoc:234-258
- OBSERVED (the cleanup of 2026-12-15 re-read the code; this REPLACES the hypothesis that all three behaviours occur here): only the layout-dependent key matching occurs: `CommandPalette.svelte:344` compares `event.key.toLowerCase() === 'k'`, so a non-Latin layout does not reach the palette. A tooltip that swallows Escape does not occur: `Dialog.svelte:181-195` closes on Escape in the capture phase, and the advisory is a native `title` with no key handler (read by the cleanup's leaf, not re-read). A platform-dependent `aria-keyshortcuts` does not occur: it appears nowhere in `pm-web-app/src`. The rules for the two behaviours that do not occur are kept as guards only
  - verdict: contradicted | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: yes | evidence: re-read: Dialog.svelte:181-195 closes on Escape in the capture phase; no aria-keyshortcuts in pm-web-app/src; CommandPalette.svelte:344 compares event.key.toLowerCase()==='k' (layout-dependent). Only one of the three behaviours occurs; the spec bullet now says so (rescoped)
- HYPOTHESIS: the strings of Deliverable 4 go into a new catalogue file `pm-api/src/main/resources/messages/shortcuts.en.properties` and `shortcuts.de.properties`, the catalogue's one-file-per-area convention (`ls pm-api/src/main/resources/messages`) — confirm the naming rule in `pm-web-app/src/lib/i18n/catalogue.test.ts` (verify-at-outline)
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: messages dir holds area.locale.properties pairs and no shortcuts file; naming rule read in pm-web-app/src/test/catalogue-fixture.ts:12,53, MessageCatalogue.java:393
- HYPOTHESIS (Provenance, folded in 2026-12-13 from inbox message `claude-ui-visual-assessment-009`, PLAN-1's keyboard walk at 1024 px, `en`, dark, at `1d1e0295`; read by that session, not yet re-read here — verify-at-outline): VA-48 `CommandPalette.svelte:352` claims `/` in the capture phase, so `FilterInput.svelte:68` never fires on Decisions; VA-49 after a palette result opens with Enter the focus is on the body, against `navigation.adoc:261`; VA-50 no skip link, about fifteen Tab stops before the content; VA-51 the key table of `navigation.adoc:236-258` (`Ctrl+←/→`, `[`/`]`, `j`/`k`) is built only in `TriagePage.svelte:490`. The lens key of that message is Deliverable 5's go-to-lens and is not repeated.
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: CommandPalette.svelte:365 takes / in a capture-phase window listener (registered :382), FilterInput.svelte:68 bubble phase, returnFocus :328/:337, no skip link, TriagePage.svelte:490-491 only for [ ] and Ctrl+arrows; the VA-49 body-focus outcome is runtime and not read
- OBSERVED (Provenance, folded in 2026-12-14 from inbox message `claude-terminal-review-011`, PLAN-17's terminal assessment merged as PR #847, `5d42fb7c`; the terminal's keys read at `65b6a045`, the agreed ones from the assessment): `?` (help), `/` (filter) and one press of `Escape` (back) mean the same in both clients; `g` and a digit do not (Deliverable 1). No code change in the web app follows from the fold; no file surface is added (`doc/design/web-app/keyboard.adoc` is declared already).
  - verdict: unverifiable | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: the terminal binds ? at TuiKeyRegistry.java:613 and the web has no ? handler; same meaning in both clients is a target, not a fact
- OBSERVED (PLAN-1's landing analysis re-read these at their lines on 2026-12-13, main `5d707d53`): VA-48 holds in mechanism, `CommandPalette.svelte:350-352` takes `/` in a capture-phase window listener before the views' own `/` shortcuts and `FilterInput.svelte:66-68` listens in the bubble phase; VA-49 holds in mechanism, `CommandPalette.svelte:324` returns focus to the control that opened the palette (`returnFocus?.focus()`) and nothing moves it to the opened object. Its design basis is weaker than the finding says: `navigation.adoc:261` ("The focus never falls to the page") concerns a column sliding out or the chat taking space, not a palette result, so Deliverable 1 states the rule for a palette navigation itself rather than citing that line as if it already required it; VA-50 holds (no skip link, no `#main` target, no "skip to" text in any `.svelte`, `.ts` or `.html` under `pm-web-app/src`); VA-51 holds (`[`, `]` and `Ctrl+←/→` only in `TriagePage.svelte:490-491`, no `j` or `k` anywhere)
  - verdict: corroborated | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: same mechanisms as claim 5 at drifted lines; navigation.adoc:261 still reads The focus never falls to the page; no skip link, no j or k
- Verify-first clause: before Deliverable 5, re-read the table of Deliverable 1; a binding whose reason is not written is not built.
  - verdict: unverifiable | checked_at: dd782ddc7d4a412ad38f92042360220cbe03aa5d | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural clause about the order of work, not a state of the tree

## Expected Surface

- OBSERVED: `doc/design/web-app/keyboard.adoc` (new)
- OBSERVED: `doc/design/web-app/README.adoc` [append]
- OBSERVED: `pm-web-app/src/lib/components/shortcuts.ts` (new)
- OBSERVED: `pm-web-app/src/lib/components/shortcuts.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/components/ShortcutHelp.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/components/ShortcutHelp.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/components/Button.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Link.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Dialog.svelte`
- OBSERVED: `pm-web-app/src/lib/components/FilterInput.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ActMenu.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Compose.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.test.ts`
- OBSERVED: `pm-web-app/src/lib/shell/preferences.ts`
- OBSERVED: `pm-web-app/src/lib/templates/ObjectPage.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/WizardPage.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/TriagePage.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/GapStrip.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/AppShell.svelte` (the skip link and the `<main>` id; the operator, 2026-12-14)
- OBSERVED: `pm-web-app/src/lib/shell/NavRail.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte` [append] (the sweep moves the designer's global keys, `Alt`+`O` of PLAN-13 and the global keys PLAN-14 and PLAN-15 add, into the registry; the keys of one widget stay on the element; the operator, 2026-12-14, Q6)
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts` [append]
- OBSERVED: `doc/design/web-app/navigation.adoc`
- HYPOTHESIS: `pm-api/src/main/resources/messages/shortcuts.en.properties` and `pm-api/src/main/resources/messages/shortcuts.de.properties` (new; verify-at-outline, Claim Labels)
- OBSERVED: `pm-web-e2e/tests/keyboard.spec.js` (new)
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/Chip.svelte`
- OBSERVED: `pm-web-app/src/lib/routeTitles.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/Tabs.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Tabs.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/ActionBar.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ActionBar.test.ts`

## Dependencies and Sequencing

- Depends on: PLAN-4, PLAN-8, PLAN-13, PLAN-14, PLAN-15
- Note on the list above: PLAN-8 reworks the shell this plan puts the skip link into; fifth grill run, 2026-12-15.
- Overlaps with: PLAN-13, PLAN-14, PLAN-15 (`ProcessDesigner.svelte` and its test: this plan runs after all three and moves only the designer's global keys; a widget key of the rail, the outline, the lists or a drawer is not moved), PLAN-5 (`DecisionView.svelte`, `SettingsView.svelte`: this plan their key handlers and one setting, PLAN-5 their list styles), PLAN-3 (`DecisionView.svelte`, parked), PLAN-4 (`TopBar.svelte`: it removes the live badge; `AppShell.svelte`: it adds the offline notice to the notices slot, this plan the skip link before the rail; two hunks)
- Adjacent to: `ChatPanel.svelte` (its Escape handler is not touched here); the element-level keys of the form fields stay with their elements.
- The four decisions above were taken by the operator on 2026-12-14; nothing is held.
- Order (the operator, 2026-12-14; the declared edges, 2026-12-15: PLAN-4, 5 and 16 first wave; PLAN-8 after PLAN-7; PLAN-13 after PLAN-5, then PLAN-14, then PLAN-15, then this plan): after PLAN-4 (`TopBar.svelte`), after PLAN-8 (the shell) and after PLAN-13, PLAN-14 and PLAN-15, which run in that order. PLAN-3 is parked and outside the order; it stays a possible later overlap (`DecisionView.svelte`). The designer plans bind their keys on the element; Deliverable 3's sweep moves their global keys (`Alt`+`O` of PLAN-13 and the global keys PLAN-14 and PLAN-15 add) into `shortcuts.ts`; their widget keys (the tree's and the lists' arrows, `Enter`, `Escape` inside a widget) stay on the element (the operator, 2026-12-14).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-2-web-keyboard-shortcuts.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

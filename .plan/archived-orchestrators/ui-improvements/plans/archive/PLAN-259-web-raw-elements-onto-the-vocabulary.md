# PLAN-259: The 22 raw elements of the web app move onto the closed component vocabulary

epic: ui-improvements
workstream: WS-03

> Staged plan spec, runbook lane. Web code, web tests and the web design page; one tree of one repository. It answers the operator's vocabulary decision of 2026-12-12 (handle-open, option 1: "stage one web plan that adds the props and converts the 22 elements"). It carries Open Defect 36's raw-element remainder, the `VD-V-05b` finding of PLAN-41 (31 raw elements, 22 left after PLAN-252 and PLAN-256) and the `VD-V-06` reading of `epic.md`. Five deliverables.
> **Left out on purpose, each waits for the operator and is NOT built here:** the seventh phase (`CC-V-02`), the `CC-F-05` text-guard rule (`CC-V-01`), the one page-header convention, UX-P-06, UX-P-03 and UX-P-08, and everything PLAN-193 holds (`DecisionView`, `EpicView`, `StartView`, `WorkControlPanel`, `ChatPanel`, `chat/store.ts`, `api/client.ts`).
> **Read before the first edit:** `doc/design/web-app/components.adoc` (the vocabulary rule at `:26`, the one primary act, the icon-only rule), `pm-web-app/scripts/vocabulary-lint.mjs` and `scripts/vocabulary-baseline.json`, `landings/PLAN-252.md` and `landings/PLAN-256.md` (why 22 elements were left). Every anchor below was produced by running `node scripts/vocabulary-lint.mjs` in `pm-web-app` at `main` `8db5a475` on 2026-12-12 and by reading the call site. The plan re-runs the lint at its own head, confirms or refutes each site, and records the result in its progress record. A claim in a landing message is a lead, not a fact.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

The vocabulary lint (`components.adoc` § rules) reports 22 raw `<button>`, `<a>`, `<input>` and `<textarea>` elements in eight files outside `src/lib/components/`, and the baseline (`scripts/vocabulary-baseline.json`) holds them. They are the elements the closed vocabulary could not express when PLAN-252 and PLAN-256 looked at them. The operator decided to give the vocabulary the props it lacks rather than to reword the check around them. The plan does this in one pass: it settles per site which component carries it (an existing one first, a new prop only where none can), converts the sites, and leaves the baseline empty so the lint guards the rule from then on. It adds no component, changes no look the design states, and changes no behaviour a test or an e2e spec pins.

The 22 sites at `8db5a475` (file:line, element, what it is):

- `shell/BottomBar.svelte:136` button, the "More" item with `aria-haspopup`, `aria-expanded` and `aria-current`.
- `shell/CommandPalette.svelte:392` input, the palette's `type="search"` combobox (`role`, `aria-expanded`, `aria-autocomplete`, `aria-controls`, `aria-activedescendant`).
- `shell/NavRail.svelte:111` button, the brand home link (icon and word, `aria-label`); `:177` button, the language toggle (text `DE`/`EN`); `:191` input, the theme radios (`type="radio"`, label by `for`); `:206` button, the rail toggle (icon only).
- `templates/GapStrip.svelte:153` button, a level mark (kind mark, optional name); `:187` button, a step (kind mark and title).
- `views/PlanView.svelte:1878` button, the tree toggle; `:1902` button, the node select (`aria-pressed`, `aria-current`); `:1941` a, the task row (`href` or none, composite content).
- `views/ProcessDesigner.svelte:1173` input `type="file"`; `:1234` button, a unit in the list; `:1293` button, a gutter line (`tabindex="-1"`); `:1305` textarea, the editor (`bind:this`, scroll and cursor handlers); `:1376` input, the frontmatter icon field; `:1459` button, a structure row; `:1555` and `:1571` input `type="radio"`, the place target.
- `views/ProjectExplorerView.svelte:1432` button, the ended row; `:1562` input `type="text"`, the setting field.
- `views/SettingsView.svelte:1278` input `type="text"`, the device rename field.

## Deliverables

Specification: `pm-web-app/src/lib/components/{Button,IconButton,Link,RowLink,TextField,TextArea,RadioGroup,CodeField,ConfinedFilePicker,SegmentedControl}.svelte` and their tests (only those a site needs), `pm-web-app/src/lib/shell/{BottomBar,CommandPalette,NavRail}.svelte`, `pm-web-app/src/lib/templates/GapStrip.svelte`, `pm-web-app/src/lib/views/{PlanView,ProcessDesigner,ProjectExplorerView,SettingsView}.svelte` and their tests, `pm-web-app/scripts/vocabulary-baseline.json`, `pm-web-app/src/lib/vocabulary.test.ts`, `doc/design/web-app/components.adoc`, the e2e specs named in the deliverables.

1. **Each of the 22 sites has a named carrier, and the vocabulary has the props it needs**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - *Decide per site first.* Read the 22 sites and the ten components of the Specification line and write a table (site, carrier, new prop or none, reason) into the progress record before any edit. The candidates are `RadioGroup` (the three radios), `IconButton` (the rail toggle), `RowLink` (the task row, the ended row), `CodeField`, `ConfinedFilePicker` (the file input) and `SegmentedControl` (the theme choice); a site goes to an existing component whenever that component expresses it without a change of its contract. The lead of PLAN-256 was a content-free `Button`, icon-only and tree-row variants, `TextField` `ariaLabel` and label-less inline, and editor and file variants: it is a lead, not the answer.
   - *Add only the props the table names*, each the smallest that carries the site: for instance a `Button` that takes a content snippet and passes `aria-*`, `tabindex` and a look that draws no box (the nav items, the tree toggle, the gutter line); a `Link` or `RowLink` that takes composite content; `TextField` passing `role`, the `aria-*` of a combobox and `type="search"`, `ariaLabel` in place of a visible label, and a label-less inline form; `TextArea` carrying the editor's refs and handlers. A prop that no site uses is not added. Every new prop has a default that leaves each existing caller unchanged.
   - *Document and test each addition.* `components.adoc` states the prop and the rule for when it applies; the component's own test pins it (with a case that fails without the prop).
   - A site no component can express even with a prop stays in the baseline with its reason in the table and in `components.adoc`; the plan does not extend the vocabulary a second time for it.
 - Order: `test-first` for each new prop (the component test is red without it); the table is first.
 - Done when:
   - the progress record holds the 22-row table before the first edit, one carrier named per site (evidence order: `none`).
   - each new prop has a component test that is red without the prop and green with it, and the existing component tests hold at `8db5a475` (evidence order: `test-first`).
   - `components.adoc` names each added prop and the rule for it (read) (evidence order: `none`).

2. **The shell converts (6 sites)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `BottomBar.svelte:136`, `CommandPalette.svelte:392`, `NavRail.svelte:111,177,191,206` take the carriers of deliverable 1. The combobox keeps every attribute and the keyboard path it has (`aria-activedescendant` follows the selection, arrow keys, Enter, Escape); the theme choice keeps the stored value and the `theme-{choice}` test ids; the language toggle, the brand home, the rail toggle and the More item keep their test ids, labels, advisories and `aria-*`. The rendered look does not change: `.nav-rail__*`, `.bottom-bar__item` and `.command-palette__field` keep their rules or move them into the component with the same declarations.
 - Order: `mutation-after` (the behaviour pre-exists; the existing `NavRail`, `BottomBar` and `CommandPalette` tests and the `shell`, `theme` and `command-palette` e2e specs are the guard; name one mutated line per converted element and show a test fail with it).
 - Done when:
   - the shell unit tests and the e2e specs that drive these six elements pass at the head, run ids in the progress record (evidence order: `mutation-after`).
   - `node scripts/vocabulary-lint.mjs` reports no finding in `shell/` (evidence order: `none`).
   - the rail, the bottom bar and the palette are browser-checked at 320, 768 and 1280 px in `en` and `de`, light and dark, one screenshot each in the progress record, against the screenshots before the change (evidence order: `none`).

3. **The strip, the plan view, the explorer and the settings convert (8 sites)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `GapStrip.svelte:153,187`, `PlanView.svelte:1878,1902,1941`, `ProjectExplorerView.svelte:1432,1562` and `SettingsView.svelte:1278` take the carriers of deliverable 1. The tree toggle and the node select keep `aria-label`, `aria-pressed`, `aria-current` and their `select-node-*` and `task-*` test ids; the task row keeps `href`, its click handler that leaves a modified click to the browser (`activateTask`) and `aria-current="page"`; the setting field keeps its `id` (`setting-{aspect}`) and draft binding; the rename field keeps its `aria-label` and test id. `PlanView.svelte` is also drawn by PLAN-193; this plan edits only the three elements named, nothing near the chat.
 - Order: `mutation-after` (existing tests are the guard; name one mutated line per element).
 - Done when:
   - `GapStrip`, `PlanView`, `ProjectExplorerView` and `SettingsView` unit tests and the e2e specs that drive them pass at the head (evidence order: `mutation-after`).
   - `node scripts/vocabulary-lint.mjs` reports no finding in these four files (evidence order: `none`).
   - the strip, the plan tree and task rows, the explorer's ended list and setting field and the device rename are browser-checked in `en` and `de`, light and dark, one screenshot each (evidence order: `none`).

4. **The process designer converts (8 sites)**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `ProcessDesigner.svelte:1173,1234,1293,1305,1376,1459,1555,1571` take the carriers of deliverable 1. The editor's scroll sync, cursor tracking and gutter (`syncGutterScroll`, `updateCursorFromTextarea`, `selectLine`) keep working with the same refs; the gutter line stays out of the tab order (`tabindex="-1"`); the file input keeps `accept`, its hint wiring (`aria-describedby`) and `designer-file-input`; the place-target radios keep the group name and the `isComparing` disabled state; the frontmatter icon field keeps `data-dsl-token`. The designer's 768 px layout (PLAN-258 deliverable 1) holds.
 - Order: `mutation-after` (the `ProcessDesigner` unit tests and `designer.spec.js` are the guard; name one mutated line per element).
 - Done when:
   - the `ProcessDesigner` unit tests and `designer.spec.js` (the 768, 1280 and 1920 px overflow case included) pass at the head (evidence order: `mutation-after`).
   - `node scripts/vocabulary-lint.mjs` reports no finding in `ProcessDesigner.svelte` (evidence order: `none`).
   - the designer is browser-checked with an open unit, an editor with a finding on a line, the intake with a file chosen and the place dialog, in `en` and `de`, light and dark (evidence order: `none`).

5. **The baseline is empty and the lint guards the rule**
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
 - Persona: implementer
 - What: `scripts/vocabulary-baseline.json` holds only what deliverable 1's table left standing, each remaining entry with its reason beside it in `components.adoc`; the expected end state is `{}`. `vocabulary.test.ts` and `vocabularyLint.test.ts` pass against the new baseline (read how they read it before editing). `npm run lint` is clean with the lint's `--error` form when the baseline is empty. `visual-design/verification.adoc` (`VD-V-05b`) and `verify-web-design-system.adoc` are NOT edited here: the plan names the new count in its progress record for the next verification.
 - Order: `none` (a guard over the result).
 - Done when:
   - `node scripts/vocabulary-lint.mjs --error` exits 0, or its findings equal the baseline and each is named with its reason (evidence order: `none`).
   - `./mvnw verify -pl pm-web-app -am` and `./mvnw verify -Pe2e -pl pm-web-e2e -am` pass at the head (evidence order: `none`).
   - a raw `<button>` added to a view fails the lint (shown once, then removed) (evidence order: `none`).

## Standing Constraints

- **svelte-core-bestpractices:** load `svelte-core-bestpractices` before any `.svelte` or `.svelte.ts` edit and apply it (runes, snippets for content props, event handling, styling); a Standing Constraint, not a `Skills:` line.
- **modern-web-guidance:** load `modern-web-guidance` before any CSS edit and run its search and retrieve for the technique used; apply what it returns.
- **Web Standards** of `CLAUDE.md`: no `{@html}`, no timer wait in a test (wait on the condition), flat ESLint, the npm scripts stay.
- **The look does not change.** A converted element keeps its rendered result; a visual difference the design states is the only allowed one, and it is named in the progress record with the design line.
- **Accessibility holds:** every converted control keeps its accessible name, its role and its keyboard path; run the `a11y-check` guidance on each converted area.
- **Files this plan must not touch:** `DecisionView*`, `EpicView*`, `StartView*`, `WorkControlPanel*`, `ChatPanel*`, `chat/store.ts`, `api/client.ts` and the `chat`, `control`, `decisions`, `start` and `workspace` e2e specs belong to PLAN-193; a change that needs one of them is a finding in the inbox.
- **No new dependency and no new component file** unless deliverable 1's table shows a site no existing component can carry and the operator has not said otherwise: in that case the site stays in the baseline and the plan reports it.
- **No change outside this repository.** The sibling repositories are read-only and read at `origin/main`.
- **Ports of this plan:** mock web port `22590`, app port `22591` (`AGENTS.md` § Ports); pass them to every mock, app and e2e start; other plans run at the same time, so stop only what you started, and an assigned port that is in use is a blocker, never a reason to take another.
- **Test-change exception:** the unit tests of the converted files and of the components that gain a prop change in this plan; an e2e spec changes only where a selector pointed at a raw element's class and the converted element no longer carries it, and the change is named in the progress record.
- **Order of evidence:** as stated per deliverable.
- **ZERO Sonar findings:** the pull request carries 0 open new-code issues and the hotspots to review are read; state both numbers in the landing message.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more. A change above 100 files or 20,000 lines is split before the pull request is opened.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the 22-row table with its carriers, every new prop, the mutated line per element and every unmet Done-when; `deliverables_done` counts only fully met deliverables. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: the vocabulary lint reports 22 findings (12 button, 1 a, 8 input, 1 textarea) in eight files — read by running `node scripts/vocabulary-lint.mjs` in `pm-web-app`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: run by the orchestrator on 2026-12-12; the total line reads 22, the per-file rows match `scripts/vocabulary-baseline.json`
- OBSERVED: the baseline holds the same 22 — read at `pm-web-app/scripts/vocabulary-baseline.json`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: read in full by the orchestrator; per-file counts 1, 1, 4, 2, 3, 8, 2, 1
- OBSERVED: the call sites at the file:lines of the Objective are the elements described — read at each site (the orchestrator read all 22, nine to eleven lines each)
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: orchestrator read of each site on 2026-12-12; element kind, `aria-*`, `class` and test id as listed
- OBSERVED: the components `RadioGroup`, `IconButton`, `RowLink`, `CodeField`, `ConfinedFilePicker` and `SegmentedControl` exist under `src/lib/components/` — read by `ls`
  - verdict: corroborated | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: orchestrator `ls` on 2026-12-12; that each can carry a given site is NOT read
- HYPOTHESIS: some of the 22 sites (the three radios, the rail toggle, the file input, the task row, the ended row) are expressible by an existing component without a new prop — confirm or refute per site by reading the component's props at outline (verify-at-outline; deliverable 1's table settles it)
- HYPOTHESIS: the combobox's `aria-activedescendant` and keyboard path can pass through `TextField` without changing its contract for other callers — confirm by reading `TextField.svelte` and its test at outline
- Verify-first clause: line numbers drift; PLAN-193 and the other web plans edit nearby files; re-run the lint and re-read every anchor at the head before scoping.
  - verdict: unverifiable | checked_at: 8db5a475 | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/Button.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Button.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/IconButton.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Link.svelte`
- OBSERVED: `pm-web-app/src/lib/components/RowLink.svelte`
- OBSERVED: `pm-web-app/src/lib/components/TextField.svelte`
- OBSERVED: `pm-web-app/src/lib/components/TextField.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/TextArea.svelte`
- OBSERVED: `pm-web-app/src/lib/components/TextArea.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/RadioGroup.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ConfinedFilePicker.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.svelte`
- OBSERVED: `pm-web-app/src/lib/shell/NavRail.svelte`
- OBSERVED: `pm-web-app/src/lib/templates/GapStrip.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/scripts/vocabulary-baseline.json`
- OBSERVED: `pm-web-app/src/lib/vocabulary.test.ts`
- OBSERVED: `pm-web-app/src/lib/vocabularyLint.test.ts`
- OBSERVED: `doc/design/web-app/components.adoc`
- OBSERVED: `pm-web-e2e/tests/designer.spec.js`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): PLAN-193 (parked, the operator unparks it per deliverable) declares `PlanView.svelte` and `OverviewView.svelte` in its surface; this plan edits three elements of `PlanView.svelte` and nothing of the chat, so a plan running beside it merges `main` and keeps both. No other live plan.
- Sequencing inside the plan: deliverable 1 first (the table and the props), then 2, 3 and 4 in any order, 5 last.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-259-web-raw-elements-onto-the-vocabulary.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

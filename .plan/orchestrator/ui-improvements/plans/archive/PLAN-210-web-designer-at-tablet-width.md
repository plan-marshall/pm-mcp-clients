# PLAN-210: The Designer at Tablet Width

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. It was staged on 2026-11-30 on the operator's handle-open decision of 2026-11-29 (D-2, the UI audit routing, the operator: "1": "N9 `web-designer-at-tablet-width` (UA-076 and the stages part of UA-022, after PLAN-179 and PLAN-205)"). Its source is the UI audit `ui-audit-2026-11-29-001`.
> - The audit's findings: UA-076 (MAJOR), the stages part of UA-022 (MAJOR, a screen-reader failure at verification), and the designer parts of UA-028, UA-032, UA-036 and UA-089. The designer part of UA-087 (the `100vh`) comes with the layout.
> - It applies DQ-13 (decided 2026-11-29, written into `README.adoc:283` by #640).
> - Grounded at `origin/main` `0dad9a66`. Line numbers are at `0dad9a66`.
> This spec is SELF-SUFFICIENT.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; its predecessors (PLAN-179 #644, PLAN-205 #659) are shipped and it is ready; disjoint from the running plans (shares `ProcessDesigner.svelte` only with the staged PLAN-207 and PLAN-73).
> - Refresh the anchors (about +6 after `:2160`): `ProcessDesigner.svelte:1768` (`320px 1fr 360px`), `:2166`, `:2173`, `:254`, `:1661`; no `container-type` / `@container` yet. Cover BOTH Insert buttons: `BlockPalette.svelte:96-102,101` and the selected block's detail Insert at `:154` (`block-detail-insert`); `ProcessDesigner:1228` Remove; `<fieldset class="designer__targets">` `:1516` has no `<legend>`; `WorkflowValidationResults` has no test file. Re-check the `designer.spec.js:264/272` baseline now that PLAN-179 shipped.
> - Fix the overlap text about PLAN-211: its guard bans only `max-width: 768px` and `min-width: 767px`; it does not look at 900 or 639 ("expects 900/639 gone" is inert). Not mergeable with PLAN-211 (8 deliverables, no shared surface).

> **Emit note 2026-12-03** (the operator: "emit", with 204, 207, 211 and 218 running: the fifth plan on the operator's word; gates at emit: surface declarative, 0 files shared with the four running plans, spec-skills `emit_allowed`, 0 done-when findings, every verdict row admits): the running PLAN-207 may add one prop line in `ProcessDesigner.svelte` for its `Dialog` focus return (its operator decision of 2026-12-03): merge main, re-read `ProcessDesigner.svelte` at start. PLAN-72, 73 and 74 (staged) overlap and stay behind this plan. Re-read every anchor at start (verify-first).

## Objective

The process designer switches its three panes on the viewport, so at tablet widths its text editor collapses:
- **UA-076:** the workspace is `grid-template-columns: 320px 1fr 360px` (`ProcessDesigner.svelte:1765-1771`) and stacks only at `@media (max-width: 900px)` (`:2160-2165`). Beside an expanded 232 px rail, a 1000 px window leaves the text pane 1fr minus 680 px; the audit measured a 39 px editor. DQ-13: a part in the designer's workspace switches on its host's width (`README.adoc:283`).
- **UA-087 (designer part):** `.designer { height: 100vh }` (`:1658-1663`) is taller than the frame's body (945 px in a 900 px window).
- **UA-089 (designer part):** the phone edge is 639 px in CSS (`:2167`) and in the script (`:254`). The frame's phone is below 768 px (`README.adoc:279`, `process-designer.adoc#phone`).
- **UA-022 (stages):** a stage's result is an `aria-hidden` icon and a colour (`WorkflowValidationResults.svelte:19-21,32-34`). Only `not_run` has a word, so a screen reader hears "parses" for a passed and for a failed stage. The design says "never colour alone" (`process-designer.adoc:208`).
- **UA-028 (designer):** the building blocks' *Insert* buttons (`BlockPalette.svelte:96-102`) are N identical names. So are the units' *Remove…* buttons (`ProcessDesigner.svelte:1220-1227`), the same defect seen at grounding.
- **UA-032 (designer):** the selected block (`BlockPalette.svelte:84-95`) and the open unit (`ProcessDesigner.svelte:1200-1203`) are shown by colour only.
- **UA-036 (designer):** the place dialog's radios sit in a `<fieldset>` with no legend (`ProcessDesigner.svelte:1516-1548`).

## Deliverables

1. **The workspace switches on its own width (UA-076, the designer parts of UA-087 and UA-089, DQ-13)**
 - What:
 - **The panes:**
   - The workspace's host is a named inline-size container (`.designer`, `:1658-1663`, or a wrapper around `.designer__workspace`; a container cannot query itself).
   - The three-pane grid (`:1765-1771`) stands only where the host fits the blocks pane, the structure pane and a text pane of at least `20rem`.
   - Narrower, the structure pane goes below the text. Narrower still, one column.
   - The `@media (max-width: 900px)` rule (`:2160-2165`) goes.
 - **The phone edge** is the frame's: `@media (max-width: 767px)` instead of `639px` (`:2167`), and `matchMedia('(max-width: 767px)')` instead of `639px` (`:254`). The read-only phone mode is a decision of the frame (`process-designer.adoc#phone`).
 - **The height:** `.designer` fills the frame's body instead of `100vh` (`:1661`), so the page does not scroll by the browser's toolbar.
 - **The design text:** one sentence in `process-designer.adoc#layout` (`:53-81`) says how the panes stack when the workspace is narrower than three panes need.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
 - Done when:
 - `ProcessDesigner.test.ts`, read with `stylesheetOf` and `blockOf` (`src/lib/test/stylesheet.ts`):
   - the host sets `container-type: inline-size` with a name;
   - the workspace's column rules stand in `@container` blocks;
   - no `@media (max-width: 900px)` and no `639px` remain;
   - `.designer` no longer sets `height: 100vh`.
   - It fails on a revert (evidence order: `test-first`).
 - `ProcessDesigner.test.ts`: the phone mode is read from `matchMedia('(max-width: 767px)')` (the stub records the query). It fails on a revert (evidence order: `test-first`).
2. **A stage's result in words (UA-022, stages part)**
 - What:
 - Each stage's icon (`WorkflowValidationResults.svelte:32-34`) gets its result as its accessible name, from the catalogue (`Icon`'s `label`, `Icon.svelte:16-17,27-31`): new keys for passed and failed, for example `designer.validate.result.passed` and `designer.validate.result.failed`, en and de.
 - `not_run` keeps its visible word (`designer.validate.not_run`).
 - Rows for the new keys go into `process-designer-texts.adoc` beside `designer.validate.not_run` (`:245`).
 - The component has no test today, so `WorkflowValidationResults.test.ts` is created.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when: `WorkflowValidationResults.test.ts` (new): for a result with a passed, a failed and a not-run stage, each stage's accessible text names its result ("passed", "failed", "not run" in en). It fails on a revert (evidence order: `test-first`).
3. **Names that tell the controls apart, the current item, the dialog's group (UA-028, UA-032, UA-036, designer parts)**
 - What:
 - **Insert:** each building block's *Insert* is named with its block (`BlockPalette.svelte:96-102`), from a catalogue key with a `{block}` argument (en and de, with its row in `process-designer-texts.adoc`). The visible word stays *Insert*.
 - **Remove:** each unit's *Remove…* is named with its unit (`ProcessDesigner.svelte:1220-1227`), the same way.
 - **The current item:**
   - The selected block's button carries `aria-pressed="true"` (`BlockPalette.svelte:84-95`).
   - The open unit's button carries `aria-current="true"` (`ProcessDesigner.svelte:1200-1210`).
 - **The place dialog's radios** (`:1516-1548`) get a legend from `designer.place.question` (the dialog's title, `:161`). It is visually hidden, because the title already asks the question.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `BlockPalette.test.ts`:
   - two blocks' *Insert* buttons have different accessible names, each with its block's name;
   - the selected block's button is `aria-pressed="true"`, and the others are not.
   - It fails on a revert (evidence order: `test-first`).
 - `ProcessDesigner.test.ts`:
   - two units' *Remove…* buttons have different names;
   - the open unit carries `aria-current`;
   - the place dialog's radio group is found by `getByRole('group', { name: <the question> })`.
   - It fails on a revert (evidence order: `test-first`).
4. **The browser check, at every width the audit did not walk**
 - What:
 - Playwright MCP, scenario `designer`, a unit opened in the editor. At each of these windows, `browser_evaluate` measures the editor's `textarea` `clientWidth` and the page's `scrollHeight` against `innerHeight`:
   - 1000 × 900, rail expanded and collapsed;
   - 1024 × 900;
   - 1279 × 900;
   - 1440 × 900 (three panes side by side);
   - 768 × 1024 and 767 × 1024 (the frame's edge: editable at 768, read-only at 767).
 - A validation with a failed stage: the accessibility snapshot names each stage's result.
 - The building blocks: each *Insert* is named with its block.
 - `de` and `en`, dark and light.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript
 - Done when: browser check in which:
 - the editor is at least 320 px wide at 1000, 1024 and 1279, rail expanded and collapsed;
 - three panes stand at 1440;
 - the page does not scroll vertically at 1000 × 900;
 - the 767/768 edge switches the read-only mode.
 - It covers `de` and `en`, dark and light, with the snapshots and screenshots named below (evidence order: `mutation-after`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-web-app verify`;
- `PM_MOCK_WEB_PORT=22100 PM_WEB_PORT=22101 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22100`, app port `22101` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22100`), then the app (`PM_MOCK_WEB_PORT=22100 ./pm-web-app/start.sh -p 22101`).
2. Pair afresh each session (`POST http://127.0.0.1:22100/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. No new token: the minimum editor width is a value of the designer's own rule.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's own style source, as the existing guards do, is allowed.
- **Keep the change minimal:**
- Change the files of the Expected Surface.
- These stay untouched:
  - the editor's focus rule (`ProcessDesigner.svelte:1889-1901`, PLAN-205's);
  - the designer's dialogs (PLAN-207's);
  - the place dialog's focus (PLAN-178's residue);
  - `designer.spec.js:264/272` (PLAN-179 D4's).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: the workspace is a fixed three-pane grid that stacks on a viewport query — read at `pm-web-app/src/lib/views/ProcessDesigner.svelte:1765-1771,2160-2165`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProcessDesigner.svelte:1765-1772 .designer__workspace grid-template-columns 320px 1fr 360px; :2160-2165 stacks to 1fr under @media max-width:900px.
- OBSERVED: the designer is `100vh` tall — read at `ProcessDesigner.svelte:1658-1663`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProcessDesigner.svelte:1658-1663 .designer height:100vh.
- OBSERVED: the phone edge is 639 px in CSS and in the script — read at `ProcessDesigner.svelte:254,2167`; the design at `doc/design/web-app/README.adoc:279`, `doc/design/web-app/process-designer.adoc:269-272`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProcessDesigner.svelte:254 matchMedia('(max-width: 639px)') and :2167 @media max-width:639px; README.adoc:279 phone is below 768px; process-designer.adoc:269-272 At Phone Width.
- OBSERVED: DQ-13 is in the design — read at `README.adoc:283`; container-query precedent at `pm-web-app/src/lib/views/OverviewView.svelte:1505,1584`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: README.adoc:283 states a designer workspace part switches on its host width via container query; OverviewView.svelte:1505 container-type:inline-size and :1584 @container (min-width: 760px).
- OBSERVED: a stage's result is an `aria-hidden` icon with no word except `not_run` — read at `pm-web-app/src/lib/components/WorkflowValidationResults.svelte:19-21,32-40`; `Icon` takes `label` at `pm-web-app/src/lib/components/Icon.svelte:16-17,27-31`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkflowValidationResults.svelte:19-21 statusLabel returns text only for not_run; :32-34 Icon sits in aria-hidden span; Icon.svelte:16-17 label prop and :27-31 role img plus aria-label.
- OBSERVED: `WorkflowValidationResults` has no test — read by listing `pm-web-app/src/lib/components/` at `0dad9a66`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components/ holds WorkflowValidationResults.svelte and no WorkflowValidationResults.test.ts; git grep finds it used only by ProcessDesigner.svelte:9,1444.
- OBSERVED: *Insert* and *Remove…* repeat one name per row; the selected block and the open unit are colour-only — read at `pm-web-app/src/lib/components/BlockPalette.svelte:84-102`, `ProcessDesigner.svelte:1200-1227`; keys at `pm-api/src/main/resources/messages/designer.en.properties:55,95`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: BlockPalette.svelte:96-102 Button per row with the designer.blocks.insert text; ProcessDesigner.svelte:1223-1229 Button with designer.remove.action per row; selected :86 and active :1202 are class-only, no aria state; keys designer.en.properties:55,95.
- OBSERVED: the place dialog's fieldset has no legend; the dialog's title is `designer.place.question` — read at `ProcessDesigner.svelte:161,1516-1548`, `designer.en.properties:68`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProcessDesigner.svelte:1516-1548 <fieldset class=designer__targets> has no <legend>; :161 title is designer.place.question; designer.en.properties:68.
- HYPOTHESIS: `20rem` for the text pane and the blocks and structure panes at their current widths give the stacking edges a usable editor at 1000 px — confirm in the browser; adjust the values, never the rule, and name them in the PR
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs a browser run at 1000 px; current grid is 320px 1fr 360px (ProcessDesigner.svelte:1768) with stack edge 900px (:2160).
- HYPOTHESIS: `Button` passes `aria-label` through to its `<button>` — confirm in `Button.svelte`; if not, the name is a visually hidden span inside the button
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Button.svelte:68 spreads {...$$restProps} onto the <button>, so aria-label passes through (title and aria-describedby are set after it at :69-70).

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/WorkflowValidationResults.test.ts` — absent at `0dad9a66`; created by this plan
- OBSERVED: `pm-web-app/src/lib/components/BlockPalette.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/BlockPalette.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/designer.en.properties` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/designer.de.properties` — present at `0dad9a66`
- OBSERVED: `doc/design/web-app/process-designer.adoc` — present at `0dad9a66`
- OBSERVED: `doc/design/web-app/process-designer-texts.adoc` — present at `0dad9a66`
- HYPOTHESIS: `pm-web-e2e/tests/designer.spec.js` — present at `0dad9a66`; changed only if a case selects *Insert* or *Remove…* by its old name

## Dependencies and Sequencing

- **Depends on:**
- PLAN-179 (running, #644): it changes `designer.{en,de}.properties` and `designer.spec.js`, and owns the designer e2e red (`designer.spec.js:264/272`), so this plan's e2e run needs that baseline.
- PLAN-205 (launched): it changes the editor's focus rule inside the wrapper this plan re-lays.
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-179: 1, `designer.spec.js`, plus the two properties files.
- PLAN-205: 1, `ProcessDesigner.svelte`.
- PLAN-207 (staged): 1, `ProcessDesigner.svelte` (its surface writes it under `lib/components/`).
- PLAN-211 (staged with this one): 0. PLAN-211's breakpoint guard expects the designer's 900 and 639 to be gone, or excludes them.
- **Not in this plan:**
- the non-designer parts of UA-028 (`RolesReview`, `LessonPicker`; `NodeNarrative` is PLAN-208's);
- UA-032 (`StepBar`, the onboarding);
- UA-036 (`ConsentBox`, `LanguageChoice`).

## Dropped at Grounding

None. Every item was re-read on `0dad9a66` and is present.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-210-web-designer-at-tablet-width.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

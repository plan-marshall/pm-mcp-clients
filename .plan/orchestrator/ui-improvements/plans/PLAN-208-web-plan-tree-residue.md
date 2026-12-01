# PLAN-208: The Plan Tree's Residue

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. It was staged on 2026-11-30 on the operator's handle-open decision of 2026-11-29 (D-2, the UI audit routing, the operator: "1": "stage N7, N9, N11, N8"). Its source is the UI audit `ui-audit-2026-11-29-001` and the Open Defect "PLAN-62's layer-3 minors outside PLAN-190" (decided the same day: owner N7).
> - The audit's findings: UA-024 (MAJOR), UA-077, UA-086 (downgraded to MINOR at verification), UA-092, UA-095, and the `UpLink` parts of UA-040 and UA-070.
> - It also takes the task-row and narrative parts of UA-039 and UA-028, which `landings/PLAN-190.md` § Residue moves to N7.
> - **Deliverable 1 carries PLAN-190 L3-1 (MAJOR), L3-2 and L3-3.** `landings/PLAN-190.md` proposed them as this plan's first item; the operator confirmed it on 2026-11-30 (question 2).
> - Grounded at `origin/main` `0dad9a66`, after PLAN-190 (#641 `4011ed23`). Line numbers are at `0dad9a66`.
> This spec is SELF-SUFFICIENT.

## Objective

The plan's tree and the plan page still carry the audit's tree findings, PLAN-62's layer-3 minors, and the minors PLAN-190 left behind:
- **UA-024:** the tree's expand toggle is a bare `<button class="toggle-btn">` with `padding: 0` (`PlanView.svelte:1586-1602`, `:2613-2623`). At 390 px it measures 6 × 20 px, against the 2.75rem touch target of `README.adoc:285`. Its name is "Toggle node" for every node (`plan_view.en.properties:121-124`).
- **UA-077:** `.node-item { overflow: hidden }` (`:2570-2575`) clips the tree. The task row wraps since #641 (`:2700-2715`), but `overflow-wrap: anywhere` lets "TASK-001" break inside the id.
- **UA-092:** `.node-select:hover` uses `--color-bg-subtle-hover` (`:2609-2611`). That is an alias of `--color-bg-raised` (`tokens.css:134`), `#ffffff` in light (`:87`), so the hover is white on a white card.
- **UA-086:** the jump scrolls with `behavior: 'smooth'` (`:1295`) whatever the person's motion setting is. `base.css:131-135` only reaches CSS scrolling.
- **UA-095:** `stripControlSequences` (`outputSafety.ts:16`) removes only `ESC ]` and `ESC P` and keeps their payloads, so an OSC 8 link shows as `8;;https://…`.
- **UA-040 and UA-070:** `UpLink` falls back to `href="#"` (`UpLink.svelte:16`) and repeats its name as `title` (`:36`).
- **UA-039 (task rows):** the tree's task rows (`PlanView.svelte:1651-1656`) and the narrative's (`NodeNarrative.svelte:137-142`) navigate, but they are `<button>`s (PLAN-190 L3-4).
- **PLAN-62 minors:**
- L3-1: a reopen of the same plan keeps `rememberedNode` (`runtime.ts:2156-2162`).
- L3-2: `node=` carries the bare id (`runtime.ts:2348-2352`), while `navigation.adoc:202` says it is the path.
- L3-3: the parser drops `node=` beside `tab=intent` (`routes.ts:597-601`), against `plan-view-interaction.adoc:134`.
- L3-5: the jump button's name is "to where it is" (`plan_view.en.properties:41`).
- L3-7: `getNodeDisplayName` strips any leading kind word (`processNode.ts:44-74`).
- L3-9: the leaf spacer has a fixed width (`:2637-2640`).
- L3-10: the narrative's outline prints the kind word (`NodeNarrative.svelte:199`).
- The e2e gaps.
- **PLAN-190 minors:**
- L3-1 (MAJOR): the task feed resets on every refresh, because the activity effect guards on `plan !== null` (`PlanView.svelte:835`) and `plan = res` runs on every read (`:888`).
- L3-2: a stale fall-back node (`:849-858`, `:928`).
- L3-3: the stream is held across a plan switch.
- L3-6: `follow=on` survives a node selection (`runtime.ts:2348` uses `switchTab`, which keeps `follow`, `history.ts:291-296`).
- L3-7: a weak jump test.

## Deliverables

1. **The task's feed survives a refresh and a plan switch (PLAN-190 L3-1 MAJOR, L3-2, L3-3)**
 - What:
 - The activity effect (`PlanView.svelte:830-846`) depends on a `$derived` of the shown plan's id (for example `plan?.plan_id ?? null`), never on the `plan` object. A refresh's `plan = res` (`:888`) then does not re-run it: no unsubscribe, no skeleton, no re-read, and the scroll position is kept.
 - The feed of a task starts only once the read of *its* plan is accepted (`plan_id === planId`). Moving from P1's task to P2's closes P1's stream at once. If P2's read fails, no stream is left open.
 - At the task level, a refresh no longer sets `fallbackNodeId` (`:924-928`). The return to the plan picks the part the process is at at that moment (`plan-view-interaction.adoc:79`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `PlanView.test.ts`: at the task level, a `phase.changed` event of any plan followed by the refresh read leaves the subscription alone. `subscribeTaskActivity` is called once with no unsubscribe, and the rows stay rendered. It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`: a switch from P1's task to P2's task, whose read fails, unsubscribes P1's stream and subscribes none. It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`: after a refresh at the task level, the return through the head selects the part the process is at, not the part held before the refresh. It fails on a revert (evidence order: `test-first`).
2. **The tree's rows: a real target, nothing cut, a visible hover, task rows as links (UA-024, UA-077, UA-092, PLAN-62 L3-9, UA-039 task-row part)**
 - What:
 - **The toggle** keeps its own button and glyph: the icon set has no chevron (`icons/uiIcons.ts`), so `IconButton` cannot be used.
   - It gets at least 24 × 24 px. On the phone it gets the control height `--control-height` (44 px below 768 px, `tokens.css:297-299`), as `IconButton.svelte:114-120` does.
   - Its name names its node. `plan.view.toggle_node` and `plan.view.toggle_sub_node` take `{name}` (en and de, `plan_view.*.properties:121-124`).
   - `aria-expanded` stays.
 - **The leaf spacer** takes the toggle's width from the same custom property (`:2637-2640`), so the state icons line up (PLAN-62 L3-9).
 - **The node row** is at least `--control-height` high.
 - **`.node-select:hover`** takes `--color-bg-subtle` (`:2609-2611`). The alias stays for PLAN-72.
 - **Task rows:**
   - A task id never breaks: `.task-id` stays whole, and the row wraps between its parts.
   - `.node-item { overflow: hidden }` (`:2570-2575`) clips no row content and no focus ring. Remove it, or keep the rounded corners another way.
 - **Task rows become links.**
   - The tree's task rows (`:1651-1656`) and the narrative's child-task rows (`NodeNarrative.svelte:137-142`) become `<a href>` to `/plans/{id}/tasks/{task}` (`pathForRoute('task', …)`, `routes.ts:443-446`), with `aria-current`.
   - An unmodified primary click keeps `openTaskLevel`, with `preventDefault`, as `UpLink.svelte:24-28` does. A modified click is left to the browser.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `PlanView.test.ts`:
   - each toggle's accessible name carries its node's display name, with `aria-expanded`;
   - a task row is a link with `href="/plans/fix-relay/tasks/TASK-003"`;
   - a plain click pushes the task level, and a ctrl-click is not prevented.
   - It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`, read with `stylesheetOf` and `ruleOf` (`src/lib/test/stylesheet.ts`):
   - `.toggle-btn` sets a 24 px minimum in both axes, and the phone rule sets `--control-height`;
   - `.toggle-spacer` takes the same width;
   - `.node-select:hover` uses `--color-bg-subtle`;
   - `.task-id` does not wrap;
   - `.node-item` no longer sets `overflow: hidden`.
   - It fails on a revert (evidence order: `test-first`).
 - `NodeNarrative.test.ts`: a child task is a link with its task's `href`, and a plain click calls `onSelectTask`. It fails on a revert (evidence order: `test-first`).
3. **Addresses: the node path, a node beside another tab, the remembered node, the follow mode, `UpLink` (PLAN-62 L3-1, L3-2, L3-3; PLAN-190 L3-6; UA-040 and UA-070 `UpLink`)**
 - What:
 - **The path (L3-2):**
   - `selectPlanNode` writes `node=` as the node ids from the plan down, joined by `/` (`navigation.adoc:202`, `node=execute/land`).
   - A load resolves the path along the tree. A path that names no shown node falls back by the default order (`plan-view-interaction.adoc:134`).
   - Pre-1.0: no reader for the bare form.
 - **A node beside another tab (L3-3):** `applyTabKeys` (`routes.ts:597-601`) keeps `node=` when the tab is not Process. The load records the node without leaving that tab, which `selectPlanNode(…, { keepTab })` (`runtime.ts:2345`) already serves.
 - **The remembered node (PLAN-62 L3-1):** a fresh open of a plan (`openPlanView`, `runtime.ts:2156-2162`) drops `rememberedNode`. Only a tab return writes it back (`plan-view-interaction.adoc:135`). The test that keeps it across a reopen changes with it.
 - **The follow mode (PLAN-190 L3-6):** a node selection writes the address without `follow=on` (`navigation.adoc:215`). Today `switchTab` (`history.ts:291-296`) keeps it, and only the store ends follow (`runtime.ts:2343`).
 - **`UpLink`:** with no URL (`formatAddress` → `null`) it draws text, not a link with `href="#"` (`UpLink.svelte:16`, `components.adoc:145`). The `title` that repeats its name goes (`:36`, `interaction-affordances.adoc` "never restate the label").
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `runtime.test.ts`:
   - selecting a sub-node `land` under `execute` writes `node=execute/land` with no `follow=on`;
   - `openPlanView` of the plan already open leaves `rememberedNode` `null`.
   - It fails on a revert (evidence order: `test-first`).
 - `routes.test.ts`: `/plans/fix-relay?tab=intent&node=execute` parses with `node: 'execute'` and `tab: 'intent'`. It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`:
   - a load of `?node=execute/land` selects `land`;
   - a load of `?tab=intent&node=execute` shows Intent, and the switch to Process selects `execute`.
   - It fails on a revert (evidence order: `test-first`).
 - `UpLink.test.ts`:
   - an address with no URL renders no `a[href="#"]`, and its name as text;
   - the link carries no `title`.
   - It fails on a revert (evidence order: `test-first`).
4. **Names and plain text: the jump's name, the kind word, control sequences, the jump under reduced motion (PLAN-62 L3-5, L3-7, L3-10; the `NodeNarrative` part of UA-028; UA-095; UA-086; PLAN-190 L3-7)**
 - What:
 - **The jump's name (L3-5):** `plan.path.jump` gets a verb. en is the design's own name, "Jump to now" (`plan-view-interaction.adoc:74`), and de an equivalent. The key is web-only: the terminal uses `operator.plan.keys.where`.
 - **The kind word (L3-7):**
   - `getNodeDisplayName` drops a leading kind word only where the rest is the node's own id, so `phase execute` reads `execute` and "Phase overview" stays whole.
   - One sentence of `plan-view-interaction.adoc:66` is narrowed to say this.
 - **The narrative's outline (L3-10, UA-028):** it draws the kind as the tree does, as a `WorkflowIcon` named by the kind word, not as a word (`NodeNarrative.svelte:199`). Its overriding `aria-label` (`:192`) goes, so the name carries the title, the kind and the state.
 - **Control sequences (UA-095):** `stripControlSequences` removes whole OSC (`ESC ] … BEL` or `ESC \`) and DCS (`ESC P … ESC \`) sequences before the single-byte rule. Their 8-bit forms (`0x9D`, `0x90`, terminated by `0x9C` or BEL) go too. The file header (`:1-11`, also touched by PLAN-205 D0 F5) states it.
 - **The jump under reduced motion (UA-086):** the jump scrolls with `behavior: 'auto'` when `prefers-reduced-motion: reduce` matches, as `TriagePage.svelte:341-343` does.
 - **The jump test (PLAN-190 L3-7):**
   - It asserts the element scrolled: the task's row, or the part's.
   - It covers the `findRunningNode` fall-back (`:1055`, `:1111`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:javascript-security, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
 - Done when:
 - `processNode.test.ts`: `{kind: 'phase', node_id: 'execute', title: 'phase execute'}` reads `execute`, and `{kind: 'phase', node_id: 'overview', title: 'Phase overview of tasks'}` keeps its title. It fails on a revert (evidence order: `test-first`).
 - `NodeNarrative.test.ts`:
   - the outline's sub-node shows no kind word as text;
   - its accessible name carries the kind word and the state word.
   - It fails on a revert (evidence order: `test-first`).
 - `outputSafety.test.ts`:
   - `"a\x1b]8;;https://x\x07link\x1b]8;;\x07b"` yields `"alinkb"`;
   - a DCS with an `ESC \` terminator and the 8-bit OSC are removed whole.
   - It fails on a revert (evidence order: `test-first`).
 - `PlanView.test.ts`:
   - with `matchMedia('(prefers-reduced-motion: reduce)')` matching, the jump calls `scrollIntoView` with `behavior: 'auto'`;
   - the scrolled element is the target row (`data-testid` asserted);
   - the `findRunningNode` fall-back scrolls the running node's row;
   - the jump button's name is the new en text.
   - It fails on a revert (evidence order: `test-first`).
5. **The e2e gaps and the browser check**
 - What:
 - `plan-view.spec.js`:
   - The row shows no kind word, which the spec never asserted.
   - The jump's scroll check can fail: the list column is first scrolled so that `task-TASK-003` is out of view, then the jump brings it into view. Today `:83` asserts a row that `:65` already shows.
   - The button is found by its new name (`:77`).
 - Browser check (Playwright MCP), scenario `running-work`. On `/plans/fix-relay` and its task level:
   - **At 390 × 844, de and en, dark and light:** `browser_evaluate` measures each toggle at least 44 px high and 24 px wide. A task row's id stands on one line, and no row content is clipped.
   - **At 1440 × 900, light:** the node hover differs from the card (computed `background-color` on hover is not `rgb(255, 255, 255)`). Task rows at the tree's width cut no column.
   - **A refresh:** with the task column open and scrolled, `POST /mock/…` (a process event of another plan) leaves the feed's rows and `scrollTop` as they were.
   - **Reduced motion:** with `browser_emulate_media` `reducedMotion: "reduce"`, two `browser_evaluate` reads of the list column's `scrollTop` right after the jump are equal (no smooth scroll).
   - **The addresses:** a middle click on a task row opens its address in a new tab, and `?node=execute/<sub>` loads the sub-part selected.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript
 - Done when:
 - `plan-view.spec.js`: the jump case fails when the jump's `scrollIntoView` is removed, and the "no kind word" assertion fails when `getNodeDisplayName` returns the raw title. Each is shown by a reverted run (evidence order: `mutation-after`).
 - Browser check with the measurements above, in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844, with the snapshots and screenshots named below (evidence order: `mutation-after`).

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
- `PM_MOCK_WEB_PORT=22080 PM_WEB_PORT=22081 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22080`, app port `22081` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22080`), then the app (`PM_MOCK_WEB_PORT=22080 ./pm-web-app/start.sh -p 22081`).
2. Pair afresh each session (`POST http://127.0.0.1:22080/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`. The "before" shots come from the branch base, never from the changed build.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim, so there is no reader for the bare `node=` form. No new token and no new icon: the hover takes `--color-bg-subtle`, and the alias `--color-bg-subtle-hover` stays for PLAN-72 (VD-S-08).
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's own style source, as the existing guards do, is allowed.
- **Keep the change minimal:**
- Change the files of the Expected Surface, each in the rule or function named.
- The one design edit is the sentence of `plan-view-interaction.adoc:66` (deliverable 4).
- These stay untouched:
  - `PlanView.svelte`'s focus rule (PLAN-205's);
  - the column window's viewport switch and the fixed 280 px list column (PLAN-190 L3-5, not this plan's);
  - `PlanChanges.svelte`'s file rows (UA-039, not this plan's).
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

- OBSERVED: the activity effect guards on `plan !== null`, and every read reassigns `plan` — read at `pm-web-app/src/lib/views/PlanView.svelte:830-846` (guard `:835`), `:888`
  - verdict: corroborated | checked_at: c848dd6281f3e81e1521efbab3c3c3bea84e0935 | by: ui-improvements/next | rescoped: n/a | evidence: runtime.ts:2287-2293 openPlanView keeps rememberedNode at :2292 (moved +131 by PLAN-203; content unchanged)
- OBSERVED: at the task level, the fall-back is cleared once by an effect and set again by a refresh — read at `PlanView.svelte:849-858`, `:924-928`
  - verdict: corroborated | checked_at: c848dd6281f3e81e1521efbab3c3c3bea84e0935 | by: ui-improvements/next | rescoped: n/a | evidence: runtime.ts:2464-2484 selectPlanNode: switchTab(current,'process') :2479, address.node = nodeId :2481 (moved +131; content unchanged)
- OBSERVED: the toggle is a bare button with `padding: 0`, and its name names no node — read at `PlanView.svelte:1586-1602`, `:2613-2623`; `pm-api/src/main/resources/messages/plan_view.en.properties:121-124`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Toggle button :1586-1602 (aria-label plan.view.toggle_node, no node name); .toggle-btn padding:0 now at :2631-2641 (drifted from 2613-2623); plan_view.en.properties:121-124 match.
- OBSERVED: the icon set has no chevron — read at `pm-web-app/src/lib/icons/uiIcons.ts` (names `act.*`, `kind.*`, `nav.*`, `state.*`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: uiIcons.ts ICON_URLS holds only nav.*, act.*, state.*, kind.* (:66-113); git grep -i chevron over pm-web-app/src finds nothing.
- OBSERVED: the phone control height is 44 px — read at `pm-web-app/src/styles/tokens.css:59,297-299`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: tokens.css:59 --control-height:34px; :297-301 max-width:767px sets 44px.
- OBSERVED: `.node-item` clips; task rows wrap with `overflow-wrap: anywhere` — read at `PlanView.svelte:2570-2575`, `:2700-2715`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte .node-item overflow:hidden at :2588-2593; .task-row overflow-wrap:anywhere at :2718-2733 (and .node-info :2676). Lines drifted from 2570-2575 and 2700-2715.
- OBSERVED: the node hover is `--color-bg-subtle-hover` = `--color-bg-raised` = `#ffffff` in light — read at `PlanView.svelte:2609-2611`, `tokens.css:87,134`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte .node-select:hover uses --color-bg-subtle-hover at :2627-2629; tokens.css:87 --color-bg-raised:#ffffff and :134 --color-bg-subtle-hover:var(--color-bg-raised).
- OBSERVED: task rows in the tree and in the narrative are buttons — read at `PlanView.svelte:1651-1656`, `NodeNarrative.svelte:137-142`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Tree task row is a button at PlanView.svelte:1651-1656 (data-testid task-...); narrative child task is a button at NodeNarrative.svelte:137-142.
- OBSERVED: the jump scrolls smoothly regardless of motion, and `base.css` only sets `scroll-behavior` — read at `PlanView.svelte:1295`, `pm-web-app/src/styles/base.css:131-135`; the pattern at `pm-web-app/src/lib/templates/TriagePage.svelte:341-343`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte:1295 scrollIntoView behavior smooth with no motion check; base.css:131-135 only sets html scroll-behavior:auto under reduced motion; TriagePage.svelte:341-343 has reducedMotion() via matchMedia.
- OBSERVED: `stripControlSequences` leaves OSC and DCS payloads — read at `pm-web-app/src/lib/utils/outputSafety.ts:16-22`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: outputSafety.ts:16 regex strips ESC plus one char from [@-Z\\-_] (covers ESC P and ESC ]) but not the payload that follows, so OSC and DCS payload text stays; code at :13-23.
- OBSERVED: `UpLink` falls back to `#` and restates its name as `title` — read at `pm-web-app/src/lib/components/UpLink.svelte:16,36`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: UpLink.svelte:16 href = formatAddress(address) ?? '#'; :35-36 aria-label and title both set to accessibleName.
- OBSERVED: `openPlanView` keeps `rememberedNode` for the same plan — read at `pm-web-app/src/lib/stores/runtime.ts:2156-2162`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:2156-2162 openPlanView keeps rememberedNode when rememberedNode.planId === planId.
- OBSERVED: `selectPlanNode` writes the bare id through `switchTab`, which keeps `follow` — read at `runtime.ts:2333-2353`, `pm-web-app/src/lib/navigation/history.ts:291-296`; the design at `doc/design/web-app/navigation.adoc:202,215`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:2333-2353 selectPlanNode writes switchTab(current,'process') plus address.node=nodeId; history.ts:291-296 switchTab spreads the address and drops only node and file, so follow stays; navigation.adoc:202,215 as cited.
- OBSERVED: the parser reads `node=` only with Process — read at `pm-web-app/src/lib/routes.ts:597-601`; the design at `doc/design/web-app/plan-view-interaction.adoc:134`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: routes.ts:597-601 reads node= only when processShown (tab undefined or process); plan-view-interaction.adoc:134 matches.
- OBSERVED: the jump's en name is "to where it is"; the key is used by the web app only — read at `plan_view.en.properties:41`, `PlanView.svelte:1570`, `PlanView.test.ts:1458`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: plan_view.en.properties:41 plan.path.jump=to where it is; used at PlanView.svelte:1570; PlanView.test.ts now :1459; git grep finds the key only in the web app, the de catalogue, a PlanViewCatalogueTest and design docs.
- OBSERVED: `getNodeDisplayName` strips any leading kind word, and the mock's titles are `phase <id>` — read at `pm-web-app/src/lib/utils/processNode.ts:44-74`; `pm-mock-runtime/src/main/resources/scenarios/running-work.json` (`"title": "phase execute"` ×18)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: processNode.ts:44-72 getNodeDisplayName strips a leading kind word (raw or localized) when more text follows; running-work.json has 18 lines with title 'phase execute'.
- OBSERVED: the outline overrides the name and prints the kind word — read at `NodeNarrative.svelte:188-201`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NodeNarrative.svelte:188-201 child-node button sets aria-label from getNodeDisplayName plus select text and prints child-node__kind with the kind word.
- OBSERVED: the e2e jump check is vacuous, and there is no "no kind word" assertion — read at `pm-web-e2e/tests/plan-view.spec.js:65,77,83`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: plan-view.spec.js:66 asserts task-TASK-003 visible before the jump; :83 toBeInViewport on the same row adds nothing; no kind-word assertion in the file. Lines drifted by one (:78-83).
- OBSERVED: `browser_emulate_media` takes `reducedMotion` — read in `@playwright/mcp` README:950-958 (local npx cache)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Playwright MCP README.md:950-955 lists browser_emulate_media with optional reducedMotion (local npx cache 381cec31605a419a).
- HYPOTHESIS: the runtime's node titles carry the kind word only before the node's own id — confirm against the engine's process resource at the start; if a title carries it before anything else, stop and ask before narrowing `getNodeDisplayName`
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs the engine's process resource in pm-mcp-core plus a stop-and-ask decision; not settled by the client source (getNodeDisplayName :44-72 only handles a leading kind word).
- HYPOTHESIS: dropping `.node-item { overflow: hidden }` keeps the card's rounded corners clean — confirm in the browser; if not, clip the corners another way
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs a browser run: .node-item has overflow:hidden with border-radius var(--radius-md) at PlanView.svelte:2588-2593; whether corners stay clean without it is visual.
- HYPOTHESIS: `selectPlanNode` can resolve the path from `currentProcessTree` — confirm in `runtime.ts`; if the tree is not the shown plan's, the view passes the path
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: currentProcessTree exists in runtimeStore (runtime.ts:165,250) and PlanView sets it at :893 (nulled at :815), but no plan-id check on read elsewhere; the tree carries plan_id so selectPlanNode can match it or the view passes the path.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/NodeNarrative.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/NodeNarrative.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/UpLink.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/UpLink.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/routes.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/routes.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/utils/processNode.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/utils/processNode.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/utils/outputSafety.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/utils/outputSafety.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/plan-view.spec.js` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties` — present at `0dad9a66`
- OBSERVED: `doc/design/web-app/plan-view-interaction.adoc` — present at `0dad9a66`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.ts` — present at `0dad9a66`; changes only if the follow mode is dropped in `switchTab` rather than in `selectPlanNode`

## Dependencies and Sequencing

- **Depends on:** PLAN-190 (merged, #641 `4011ed23`). Deliverable 1 carries PLAN-190 L3-1..3 on the operator's word of 2026-11-30.
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-179 (running, #644): 2, `PlanView.svelte` and `PlanView.test.ts`. #644 is not rebased onto `4011ed23`, so expect a conflict in `PlanView.svelte`.
- PLAN-205 (launched): 2, `PlanView.svelte` (one focus rule) and `outputSafety.ts` (its D0 F5 header). Whichever lands second keeps both the header text and the new rule.
- PLAN-203 (launched): 3, `runtime.ts`, `runtime.test.ts` and `PlanView.svelte`.
- PLAN-204 (staged): 3, `runtime.ts`, `runtime.test.ts` and `routes.ts`.
- PLAN-85 (staged, waits): 4, `runtime.ts`, `runtime.test.ts`, `routes.ts` and `routes.test.ts`.
- PLAN-209 (staged with this one): 4, `PlanView.svelte`, `PlanView.test.ts`, `runtime.ts` and `runtime.test.ts`. Run PLAN-208 first.
- PLAN-192 (staged): 1, `PlanView.svelte`.
- PLAN-202, 206 and 207: 0.
- **Not in this plan:**
- PLAN-190 L3-5, the column window: `$narrowLayout` measures the viewport and the list column is a fixed `flex: 0 0 280px`, against `navigation.adoc:84-96`. It goes to the design session or a plan of its own.
- PLAN-190 L3-8..L3-11 (NITs).

## Dropped at Grounding

- PLAN-62 L3-4 (the jump scrolls an ancestor row): fixed by #641. The jump scrolls the target's own row (`PlanView.svelte:1279-1296`). Its weak test is carried as PLAN-190 L3-7 in deliverable 4.
- PLAN-62 L3-6 (the narrative's Intent link on the task route): closed by construction in #641 (`landings/PLAN-190.md`, PLAN-62 table).
- PLAN-62 L3-8 (leaf-task rows do not wrap): fixed by #641 (`PlanView.svelte:2700-2715`). The broken id is carried as UA-077 in deliverable 2.
- PLAN-62 L3-11: not dropped. The store ends follow (`runtime.ts:2343`), but the address keeps `follow=on`, so it is carried as PLAN-190 L3-6 in deliverable 3.
- PLAN-196 L3-2 (`history.back()` Close): latent, not present as a defect.
- Close steps back only after the view's own push (`PlanView.svelte:693-702`).
- The flag resets whenever no object is open (`:660-668`).
- Every task push clears `openObject`, so Close never steps back over a task entry (`landings/PLAN-190.md`, INFO).

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **Deliverable 1 is confirmed** (question 2): PLAN-190 L3-1 (MAJOR), L3-2 and L3-3 belong here. The conditions in the header and in Dependencies ("waits for the operator's word") are met.
- **Re-read against `788039b6`:** #644 changed `PlanView.svelte` (the Intent tab, `:2237-2268`) and `PlanView.test.ts` after this spec was grounded. Re-read every `PlanView` line number before deliverable 1.

## Re-Grounding 2026-12-01 (next, at `c848dd62`)

Re-read against `c848dd62` after PLAN-205 (#659 `33b6c15e`) and PLAN-203 (#661 `04a1892b`) merged; no deliverable is done or duplicated by either. Every OBSERVED claim about behaviour still holds. **This section binds over the body where they differ.**
- **Line numbers.** `PlanView.svelte` is unchanged apart from one rule (`:2446`, `.change-size-link:focus-visible`, now `outline: 2px solid transparent`), so the `PlanView` lines of the Claim Labels stay exact. Every `runtime.ts` citation after about `:415` moved by about +131: `openPlanView` and its `rememberedNode` keep are `runtime.ts:2287-2293` (the keep at `:2292`); `selectPlanNode` is `:2464-2484` (`switchTab(current,'process')` `:2479`, `address.node = nodeId` `:2481`, `lensFollow: nodeId ? false : s.lensFollow` `:2474`); the "drops the remembered node when another plan opens" test is `runtime.test.ts:2163-2170`. The CSS lines in the body are the ones the Claim Labels carry (`.node-item` `:2588-2593`, `.toggle-btn` `:2631-2641`, `.toggle-spacer` `:2655-2658`, `.task-row` `:2718-2733`). `navigation.adoc:203` (not `:202`) says `node=` is the path.
- **D4, `outputSafety.ts` header.** PLAN-205 landed its header at `:1-17`; the regex is `:23`, the C0/C1 class `:24-29`. Its second paragraph (`:8-9`) records "an OSC or DCS sequence is not removed as a unit: only its ESC introducer is taken": **rewrite that paragraph** to the behaviour this deliverable ships, never add beside it. `outputSafety.test.ts` has no OSC/DCS case today: the three assertions are new.
- **D4, the jump test (PLAN-190 L3-7).** Narrower than written: the jump tests already assert the scrolled element in three cases (`PlanView.test.ts:1484-1485`, `:1524-1525`, `:1558-1559`). Only "opens the path, selects the running task and scrolls to it" (about `:1587-1594`) asserts nothing but `{behavior: 'smooth', block: 'center'}`. Rescope the item to that test plus the `findRunningNode` fall-back case, and the reduced-motion `'auto'` case.
- **D3, the node path.** `phaseNode` carries `address.node` verbatim (`runtime.ts:690`, `:2042`), `addressOfState` writes it back (`:1933`), and the layout's `syncPath` rewrites the address from the store on every update (`routes/+layout.svelte:275`). A `selectPlanNode` that writes `node=execute/land` into the address alone is overwritten by the bare store value at the next layout pass. Put the path-to-id conversion at the boundary: parse the path to a node id on load, and render the path from `currentProcessTree` in `addressOfState` and `fieldsOfAddress` (or make `phaseNode` the path and let `PlanView` resolve the last segment). Name `addressOfState`, `fieldsOfAddress` and `+layout.svelte` `syncPath` in the pull request. The existing tests that load `?node=execute` (`PlanView.test.ts:1889`, `:1956`, `:2007`, `:3656`) stay green (a one-segment path equals the bare id of a root node) but are no longer bare-form tests.
- **D3, `follow=on` (PLAN-190 L3-6).** The store already sets `lensFollow: false` (`runtime.ts:2474`) and `syncPath` rewrites the address from the store, so in the running app `follow=on` may already be dropped one tick after `selectPlanNode`'s write, and the defect shows only in a store-only unit test. Reproduce the survival in the browser first; fix it at the cause, never cosmetically.
- **D2, the phone-rule test.** `--control-height` is already 44px below 768px (`tokens.css:297-301`), so no phone rule in `PlanView` is needed. The toggle uses `min-block-size: var(--control-height)` and `min-inline-size`; the test says "uses `var(--control-height)`", not "sets" it. The browser measure (at least 44px high at 390px) stands.
- **D2, the vocabulary baseline.** `PlanView` is baselined at `button: 5` in `scripts/vocabulary-baseline.json`; a raw `<a>` for the tree's task row adds an `a` finding the ratchet refuses. Use `RowLink` (`isAppPath` guarded, with `aria-current`) or `Link`, or accept one `a` warning and lower `button` to 4 with `--write-baseline`. `base.css` `a:focus-visible` already carries the transparent outline.
- **PLAN-205's guard.** `src/styles/tokens.test.ts` now fails any rule that contains `var(--focus-ring)` without `outline: 2px solid transparent`, and any `outline: none` beside it: every focus rule this plan writes (the toggle, the task-row link, the `UpLink` text) follows it.
- **The jump rename.** `pm-web-e2e/tests/chrome.spec.js:89` asserts the jump's title is not `/^to where it is$/i`: it becomes vacuous after the rename to "Jump to now"; update it to the new name (add the path to the Expected Surface). `PlanView.test.ts:1325` (`'Toggle node'`) and `:1459` (`'to where it is'`) change with the rename (already in the listed file). Check `PlanViewCatalogueTest.java:125` (`plan.path.jump`) for a placeholder-parity entry the two toggle keys with `{name}` may need.
- **Dependencies.** PLAN-203 and PLAN-205 are merged (#661, #659), no longer launched: drop "whichever lands second keeps both" for `outputSafety.ts` and the `PlanView` focus rule. "Keep `PlanView.svelte`'s focus rule untouched" is satisfied by not editing `.change-size-link:focus-visible` (`:2445-2448`). Confirm the `follow=on` wording of the `openTaskLevel` doc (`runtime.ts:2308-2310`) still matches.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-208-web-plan-tree-residue.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

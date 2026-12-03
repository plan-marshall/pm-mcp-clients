# PLAN-216: The Overview's Rows Conform

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-29 (handle-open, the operator: "1", replacing the fold rule of 2026-11-18) on the Open Defect "PLAN-52 landed (2026-11-17, #459, `d79cc5f1`)" (epic.md, its `→ DECIDED 2026-11-29` marker: "a small runbook web plan `web-overview-rows-conform`"), from `landings/PLAN-52.md` L1-1, L1-2, L1-7, L3-1 to L3-6, L3-10, L3-12 and L3-13. It also takes the Overview half of UI audit UA-010 (`.plan/temp/ui-audit/report.md`, unowned per epic.md's routing). Grounded at `origin/main` `0dad9a66`; `OverviewView.svelte` last changed in `88c8595b` (#618).
> This spec is SELF-SUFFICIENT. **It adds no dependency** and changes no `pm-api` contract. Line numbers are at `0dad9a66`.
> **Re-grounded 2026-12-03 at `origin/main` `99bda03b`.** `OverviewView.svelte` and `OverviewView.test.ts` are unchanged since `0dad9a66`; every line number cited for them holds. **The orchestrator's decision at emission (2026-12-03, a default; the operator may overrule): D1 drops the column alignment of the plan rows and replaces `overview.spec.js:212-253` with the design's "a row never moves under the pointer" check, because `RowLink` (untouched by this plan) has no column grid and the design does not require aligned columns.** Drifts and gaps:
> - e2e: `plan-view.spec.js:261` -> `:272-277` (#671); the other cited sites hold (`helpers/plans.js:18,33`; `showroom.spec.js:44,105`; `theme-readability.spec.js:274-280,670-679,796-798`; `mobile.spec.js:84-88`; `control.spec.js:403-405`; `workspace.spec.js:100-118`; `epic-view.spec.js:46-49`; `overview.spec.js:154-155`).
> - `web.nav.pinned.*` is at `common.{en,de}.properties:490-494` (ended `:490`; `filtered` and `page` are new); `navigation.adoc` heading `:76`, pinned-row bullet `:78`; `plan-overview.adoc:55` already states the `ended` pinned row for this view.
> - ADD to the Expected Surface (they select the project list as `tab`, the `! N` name, or `badge--*`): `pm-web-e2e/tests/helpers/pairing.js:63-71` (`openProject`, five specs plus the theme spec), `start.spec.js:121-127` (name `/^! 1 plan-marshall$/`), `overview.spec.js:43-57,99-108,162,243,268,286`, `plan-view.spec.js:272`, `showroom.spec.js:41`, `theme-readability.spec.js:251-252`, `mobile.spec.js:85`; vitest `pm-web-app/src/lib/views/theme.test.ts:257-265` (pins `! 2` and `badge--attention`); `OverviewView.test.ts:437,452` (`.work-card__open`) and `:823,839` (`aria-selected`).
> - D3's "no `badge` class" means no class token starting with `badge`: the wrappers `badge--attention` (`:798,:1132,:1263,:1328`), `badge--phase :1154`, `badge--state :1160`, `badge--kind :896` go too.
> - D2: `loadProjects :382-388` also jumps to `projects[0]` when the open project is missing; `refreshAll :432-433` is the one the spec names.
> - `RowLink` emits `aria-current="page"` (`RowLink.svelte:57`); `components.adoc:256/:350` say `"true"`; the Done-when follows the component (a design/component mismatch from PLAN-205, not this plan's to fix).
> - PLAN-227's lint scans `OverviewView.svelte` (baseline `a: 2, button: 6`, shrink-only, `vocabulary-baseline.json:22-25`): new markup uses components only; drop the baseline entry when the raw elements are gone. The lint has no text rule.
> - PLAN-229: `theme-readability.spec.js` is out of the default `-Pe2e`; run `npm run test:theme` in `pm-web-e2e` with this plan's ports (about 200 s) to check the moved selectors; the workflow that should run it on `main` is red (PLAN-229's Open Defect).
> - `control.actions.open` and `.title` (`control.{en,de}.properties:231-232`) have no user after D1; retire them or leave them (no unused-key test exists).
> - Overlaps now: PLAN-179, 203, 205 merged; PLAN-207 and 192 staged (`control.spec.js`, `workspace.spec.js`, `WorkControlPanel.svelte`); PLAN-228 removed only `overview.kind.plan/epic` from `overview.{en,de}.properties` (the keys this plan uses all remain).
> - Components confirmed imported by production views: `RowLink`, `RowMenu`, `ActMenu`, `PrChip`, `StatusLabel`, `ReasonBadge`, `CountBadge`, `WorkControlPanel`.

## Objective

Running work does not follow the design's rows:
- **The rows (L1-1, L3-13):**
- A plan row is a `div` with `on:click` (`pm-web-app/src/lib/views/OverviewView.svelte:1072-1080`), its title a plain `<button>` (`:1088-1097`). An epic card is the same (`:1240-1256`).
- The acts open a side panel above the list through an `IconButton` named "Actions" on every row (`:1028-1051`, `:1192-1203`, `:1279-1290`).
- The view has no `RowLink` or `RowMenu`.
- The design: a row is a `RowLink`, its acts in a `RowMenu` whose name carries the row's subject; there is no panel of acts above the list and no word _Actions_ (`doc/design/web-app/components.adoc:181,327,356`).
- **The project list (UA-010):** it is `role="tablist"` with `role="tab"` buttons and no panel, arrow keys or roving index (`:787-818`). The design: a list whose rows are chosen is a list of `RowLink`s with `aria-current`, never tabs (`components.adoc:358`). The address of a selected project is `/overview?project={id}` (`doc/design/web-app/navigation.adoc:191`).
- **The pinned row (L1-2, L3-1):** when the selected project leaves the list, `refreshAll` silently selects the first project (`:421-441`, `:433`), and `OverviewView.test.ts:532-558` pins that jump. The design: a selection the list does not hold is one pinned row at the top, labelled with its reason (`navigation.adoc:76-78`; `web.nav.pinned.*`, `common.en.properties:487-491`; precedent `lib/templates/TriagePage.svelte:539-545`).
- **The skeleton on a background refresh (L3-3):** every live event runs `refreshAll` (`:341-352`), which runs `loadProjectDetail`. That sets `isLoadingDetail = true` (`:402`) and swaps the list for a skeleton (`:1054-1057`), destroying the focused row. The design: "a row never moves under the pointer" (`doc/design/shared/plan-overview.adoc:55`).
- **VD-S-06 (L1-7, L3-2):** no plain text button, no acting link, no state pill (`doc/claude_review/visual-design/plan.adoc:52-54`). Today the view has:
- plain buttons: `ended-open` (`:901-907`), `ended-report` (`:944-951`), `overview-control__close` (`:1031`), `work-card__open` (`:1088`, `:1250`);
- pills: `badge--outcome` (`:911`, `:915`), `badge--warning badge--off-track` (`:1143`), `badge--counts` (`:1272`), the alongside row's `badge--state` (`:1350`), and the project's `! N` text (`:798-804`);
- a PR link with `href={… || '#'}` (`:928`, UA-040).
- **Minors:**
- **The by-epic filter misfiles child plans (L3-4).** `epicFilterFields` (`:136-146`) leaves out the child plans' phase, state and off-track, which `planFilterFields` (`:116-128`) matches. A query such as "execute" keeps the plan but not its epic, and the plan lands under "without epic" (`:1305-1312`).
- **Wrong empty states (L3-5, L3-6):**
  - A project with no plans and no filter reads "Nothing matches the filter." (`:1219-1223`, `:1232-1236`). `overview.projects.none_active` is reached only without `detail` (`:1066-1069`).
  - With no project, "Nothing runs …" stands twice (`:782-785`, `:823-827`).
  - A failed read shows the error in the sidebar and "Nothing runs" in the main panel (`:771-780`, `:823-827`).
- **The ended page is never restored (L3-10).** Leaving Ended work and coming back is always page 1 (`:465`, `:544`). The address names no page (`navigation.adoc:194`), and the remembered place never holds the mode (`navigation/rememberedPlace.ts:4-5`).
- **The phase token twice (L3-12).** `overview.time.in_phase` is fed the wire phase beside `PhaseLabel` (`:1153-1157`, `:1181-1188`). The design: "Never twice … `2 h 10 min`, not `in execute 25 min`" (`doc/design/web-app/components-tags.adoc:268`). The terminal keeps the key (`pm-operator/.../overview/ProjectWorkLevel.java:263`).

## Deliverables

1. **Every running-work row is a `RowLink` with its acts in a `RowMenu` (L1-1, L3-13)**
 - What:
 - **The rows:** each plan row (the snippet at `:1070-1207`, nested or not) and each epic card (`:1240-1302`) is a `RowLink` with the object's address (`/plans/{id}`, `/epics/{id}`, as `pathForRoute` writes them).
   - The kind mark, tags and since go in its slots.
   - The `div` `on:click` handlers and the `work-card__open` buttons go.
   - The test ids `plan-card` and `epic-card` stay on the row, because `helpers/plans.js:18,33`, `showroom.spec.js:44,105`, `theme-readability.spec.js:274-280,670-679,796-798`, `plan-view.spec.js:261` and `mobile.spec.js:84-88` select by them. A selector that reads `.work-card__open` or `.card-action` is moved to the row's link or menu in the same pull request.
 - **The acts:**
   - Each row's acts stand in a `RowMenu` (`act.more`), whose accessible name carries the row's subject (`components.adoc:181`).
   - Its entries come from `actsFor` (`lib/actions/byState.ts`), as `ProjectExplorerView.svelte:674,965` does, with `disabledReason` for a disabled entry.
   - The side panel `overview-control` (`:1028-1051`) and its "Actions" trigger go.
   - An act that has a dialogue of its own (a reason, a confirmation, the settings) opens that dialogue as `WorkControlPanel` runs it today. The outline settles how, without a second runner of the same act (verify-at-outline).
   - `control.spec.js:403-405` and `workspace.spec.js:100-101,117-118` reach the acts through the row's menu.
 - `overview.spec.js:154-155`, which is true by construction (L2 of the landing), is replaced by a check that can fail, or removed with the reason in the PR.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - `OverviewView.test.ts`:
   - each plan and epic row holds one link to its object's address;
   - the row holds a `RowMenu` named with the row's title and no "Actions" control;
   - no `overview-control` panel is rendered;
   - a menu entry runs the act it names.
   - It fails on a revert (evidence order: `test-first`).
 - `overview.spec.js` (`-Pe2e`): a middle click on a plan row's link opens the plan in a new tab, and the row menu opens at the row by keyboard. It fails on a revert (evidence order: `test-first`).
2. **The project list is a list, a selection it does not hold stays pinned, and a background refresh keeps the rows (UA-010, L1-2, L3-1, L3-3)**
 - What:
 - **The project list** (`:787-818`): a list of `RowLink`s to `/overview?project={id}`. The selected one carries `aria-current` (`RowLink`'s `current`). The `tablist` and `tab` roles go. The `! N` needs mark becomes the catalogue's `ReasonBadge` or `CountBadge` with an accessible name (`:798-804`).
 - **The pinned row:** when the selected project leaves the list, `refreshAll` (`:421-441`) keeps it selected, shown as one pinned row at the top of the project list labelled `web.nav.pinned.ended`. Its detail stays readable. It never jumps to `projects[0]`. `OverviewView.test.ts:532-558` is rewritten to the design.
 - **A background refresh:** `refreshAll` reads the detail without `isLoadingDetail` (`:402`). The skeleton (`:1054-1057`) stands only on the first read of a project and on a project switch. The rows of the old answer stay until the new one replaces them.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `OverviewView.test.ts`: no element with role `tab` or `tablist`, and the selected project's link carries `aria-current="page"`. It fails on a revert (evidence order: `test-first`).
 - `OverviewView.test.ts`: on a live event whose project list lacks the selected project, the view keeps it selected as a pinned row reading "ended", and `getProjectDetail` is never called with another project. It fails on a revert (evidence order: `test-first`).
 - `OverviewView.test.ts`: while a background `getProjectDetail` is pending, the plan row element that held the focus is the same node and still focused, and no skeleton is rendered. It fails on a revert (evidence order: `test-first`).
3. **No plain text button, no acting link, no state pill (VD-S-06, L3-2, UA-040)**
 - What:
 - `ended-open` (`:901-907`) becomes the row's `RowLink`, and `ended-report` (`:944-951`) a `Button` or an entry of the ended row's `RowMenu`.
 - The outcome and end reason (`:911`, `:915`), the off-track mark (`:1143`), the epic's counts (`:1272`) and the alongside state (`:1350`) use the tag components the design names (`StatusLabel`, `ReasonBadge`, `CountBadge`; `components-tags.adoc`).
 - The PR number is a `PrChip` with no `href="#"` fallback (`:925-934`, `:1110-1119`).
 - The `.badge*` rules that no element uses any longer leave the style block.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - `OverviewView.test.ts`: in the plan, epic, ended and alongside rows, no `<button>` renders as text without the `Button`/`IconButton` class, no element carries a `badge` class, and no anchor has `href="#"`. It fails on a revert (evidence order: `test-first`).
4. **The minors: the by-epic filter, the empty states, the ended page, the phase once (L3-4, L3-5, L3-6, L3-10, L3-12), and the browser check**
 - What:
 - **The filter:** `epicFilterFields` (`:136-146`) includes each child plan's phase, state and off-track, as `planFilterFields` does (`:116-128`), so a plan never lands under "without epic" only because its epic did not match.
 - **The empty states:**
   - A project with no plans or epics and no query reads `overview.projects.none_active`. "Nothing matches the filter." stands only while a query hides rows.
   - With no project, "Nothing runs …" stands once.
   - A failed project read leaves the main panel without the empty sentence.
 - **The ended page:**
   - Back to Ended work returns to the page that was left. The outline settles the home: the history entry's state (`navigation/history.ts:24-34`), not the address (`navigation.adoc:194`) and not the remembered place (`rememberedPlace.ts:4-5`).
   - If no home works without a design line, the item is reported as a design question and not built.
 - **The phase once:** the since column shows the duration alone (`phaseDuration`, `:608-613`) beside `PhaseLabel` (`components-tags.adoc:268`). `overview.time.in_phase` stays for the terminal (`ProjectWorkLevel.java:263`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `OverviewView.test.ts`, by epic with the query `execute`: a plan in `execute` stands under its epic, not under "without epic". It fails on a revert (evidence order: `test-first`).
 - `OverviewView.test.ts`: a project with empty plans and epics reads "No active work in this project." and not the filter sentence. With no project, the sentence stands once. After a failed read, only the error shows. It fails on a revert (evidence order: `test-first`).
 - `OverviewView.test.ts`: a plan row's since reads the duration without the phase token. It fails on a revert (evidence order: `test-first`).
 - `OverviewView.test.ts` or `overview.spec.js`: page 2 of Ended work, then an ended plan, then Back shows page 2. It fails on a revert (evidence order: `test-first`). If not built, the landing report states the design question instead.
 - Browser check (Playwright MCP), scenario `running-work`:
   - Running work by plan and by epic, and Ended work with its pages.
   - Tab through the project list and the rows; open a row menu by keyboard and by mouse; middle-click a row.
   - A live event (`POST /mock/…` as the scenario offers) keeps the focused row.
   - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).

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
- `PM_MOCK_WEB_PORT=22160 PM_WEB_PORT=22161 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22160`, app port `22161` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario running-work --web-port 22160`; not a bare `exec:java`), then the app (`PM_MOCK_WEB_PORT=22160 ./pm-web-app/start.sh -p 22161`).
2. Pair afresh each session (`POST http://127.0.0.1:22160/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin, and no `pm-api` contract change.** The `alongside` onboarding or setup run waits on a contract change (`AlongsideLanding`) and is not here. Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. The served order stays: no client sort.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
- Change the files of the Expected Surface only.
- These stay untouched:
  - `RowLink.svelte`, `RowMenu.svelte` and `ActMenu.svelte` (PLAN-205's focus rules);
  - `WorkControlPanel.svelte` beyond what deliverable 1's act runner needs (PLAN-207 and PLAN-192 change it);
  - `runtime.ts`, unless the pinned row needs a store field.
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

- OBSERVED: no `RowLink` or `RowMenu` in the view; rows are `div`s with `on:click` and plain title buttons — read at `pm-web-app/src/lib/views/OverviewView.svelte:1072-1097,1240-1256`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OverviewView.svelte has no RowLink or RowMenu. Plan rows are divs with on:click at :1073-1081 (plan-card) and a title button work-card__open at :1088-1097; the epic card at :1241-1256 does the same.
- OBSERVED: an "Actions" `IconButton` per row opens a side panel above the list — read at `OverviewView.svelte:1028-1051,1192-1203,1279-1290`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: IconButton act.more with data-testid overview-actions-* at :1192-1203 (plan) and :1279-1290 (epic) calls openControls. The overview-control section with WorkControlPanel sits above the list at :1028-1051.
- OBSERVED: the design wants `RowLink` rows with a subject-named `RowMenu`, no acts panel, and chosen lists as `RowLink`s with `aria-current` — read at `doc/design/web-app/components.adoc:181,327,356,358`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components.adoc:181 (RowMenu named by subject), :327 (RowLink row, acts in RowMenu, no acts panel), :356 (clickable row is a RowLink), :358 (chosen lists are RowLinks with aria-current, not tabs).
- OBSERVED: the project list is `role="tablist"` — read at `OverviewView.svelte:787-818`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OverviewView.svelte:787-818 project-list has role=tablist with role=tab buttons and aria-selected.
- OBSERVED: a lost selection jumps to the first project, pinned by a test — read at `OverviewView.svelte:421-441`, `OverviewView.test.ts:532-558`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: refreshAll at :421-442 calls selectProject(projects[0].project_id) when the open project is gone (:432-433). OverviewView.test.ts:532-557 pins it: moves to the first project left.
- OBSERVED: the pinned-row design and keys, with a precedent — read at `doc/design/web-app/navigation.adoc:76-78`, `pm-api/src/main/resources/messages/common.en.properties:487-491`, `lib/templates/TriagePage.svelte:539-545`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: navigation.adoc:76-78 pinned row design; common.en.properties has web.nav.pinned.ended/read/resolved at :490-492 (drifted from 487-491); TriagePage.svelte:539-545 renders the pinned row with the reason.
- OBSERVED: every live event's refresh sets the loading flag that swaps the list for a skeleton — read at `OverviewView.svelte:341-352,400-418,1054-1057`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Events at :341-352 call refreshAll(), which calls loadProjectDetail (:400-418) and sets isLoadingDetail=true. :1054-1057 then swaps the list for a Skeleton.
- OBSERVED: plain buttons, pills and a `'#'` link — read at `OverviewView.svelte:798-804,901-951,1031,1088,1143,1250,1272,1350,925-934`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Plain badge spans at :798-804, ended buttons :901-951, close button :1031, work-card__open buttons :1088 and :1250, and href={item.pull_request_url || '#'} at :925-934; the # link and pills are present.
- OBSERVED: the epic filter omits the child plans' phase and state — read at `OverviewView.svelte:116-146,1305-1312`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: epicFilterFields at :136-146 includes the child plans' title and plan_id only; planFilterFields at :116-128 has phase and state, but the epic filter omits them.
- OBSERVED: the empty-state sentences — read at `OverviewView.svelte:771-785,823-827,1066-1069,1219-1236`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Empty-state sentences at :782-785 (projects.empty), :823-827, :1066-1069 (none_active), and :1219-1236 (filter.empty). Lines match.
- OBSERVED: the ended page resets to 1 and lives nowhere — read at `OverviewView.svelte:465,544`, `navigation.adoc:194`, `rememberedPlace.ts:4-5`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: currentEndedPage = 1 in selectProject (:465) and openEndedWork (:544). navigation.adoc:194 lists the mode of a lens only (mode, group, follow). rememberedPlace.ts:4-5 says never the mode, and the type has no page.
- OBSERVED: the phase token is repeated beside `PhaseLabel`; the terminal still uses the key — read at `OverviewView.svelte:1153-1157,1181-1188`, `components-tags.adoc:268`, `pm-operator/.../overview/ProjectWorkLevel.java:263`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OverviewView.svelte:1153-1157 PhaseLabel beside :1181-1188 overview.time.in_phase with the raw phase token. components-tags.adoc:267 (the claim says 268) says words come from phase.name keys. ProjectWorkLevel.java:263 still uses overview.time.in_phase.
- OBSERVED: e2e suites select the rows by `plan-card`, `epic-card`, `.work-card__open`, `.card-action`, `overview-actions-*` and `overview-control` — read at `pm-web-e2e/tests/{control.spec.js:403-405,workspace.spec.js:100-118,epic-view.spec.js:46-49,helpers/plans.js:18,33,mobile.spec.js:84-88,plan-view.spec.js:261,showroom.spec.js:44,105,theme-readability.spec.js:274-280,670-679,796-798}`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: plan-card, epic-card, work-card__open, card-action, overview-actions-*, overview-control are selected in control.spec.js:403-405, workspace.spec.js:100-118, epic-view.spec.js:46-49, helpers/plans.js:18,33, mobile.spec.js:84-88, plan-view.spec.js:261, showroom.spec.js:44,105, theme-readability.spec.js:274-280,670-679,796-798 (also overview.spec.js).
- HYPOTHESIS: the row's menu can run every act through `actsFor` and the client's act calls, opening the existing dialogues where an act needs one, without the side panel — confirm/refute at outline (verify-at-outline); if refuted, report which acts need the panel before building
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis to confirm at outline (actsFor and the client act calls versus the side panel); it needs design reading and a run, not just source.
- HYPOTHESIS: the history entry's state can hold the ended page across Back — confirm/refute at outline; if refuted, report it as a design question (deliverable 4)
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis about history entry state holding the ended page across Back; needs a browser check.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/overview.spec.js` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/control.spec.js` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/workspace.spec.js` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/epic-view.spec.js` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/theme-readability.spec.js` — present at `0dad9a66`
- OBSERVED: `pm-web-e2e/tests/mobile.spec.js` — present at `0dad9a66`
- HYPOTHESIS: `pm-web-e2e/tests/helpers/plans.js`, `showroom.spec.js`, `plan-view.spec.js` — present at `0dad9a66`, touched only where a selector moves
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`, `overview.de.properties` — present at `0dad9a66`, touched only for a needed name or retired key
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.ts` — present at `0dad9a66`, touched only for the ended page

## Dependencies and Sequencing

- **Depends on:** nothing that must land first.
- **Overlaps** (code files; none reaches 5):
- PLAN-207 (staged): 2, `control.spec.js` and `workspace.spec.js`, which both use the overview's act panel. A third, `WorkControlPanel.svelte`, applies only if deliverable 1 needs its act runner. PLAN-207 leaves `OverviewView.svelte` untouched by its own constraint, the UA-010 half included. Whichever merges second keeps both.
- PLAN-205 (staged): 0. It changes `RowLink`/`ActMenu` focus rules, which this plan uses but does not edit.
- PLAN-203 (staged): 0 (1 if the ended page went to `rememberedPlace.ts`, which this spec avoids).
- PLAN-179 (running, #644): 0.
- **Runs before:** PLAN-144 and PLAN-83, which reuse the running-work rows (the landing's open question).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-216-web-overview-rows-conform.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

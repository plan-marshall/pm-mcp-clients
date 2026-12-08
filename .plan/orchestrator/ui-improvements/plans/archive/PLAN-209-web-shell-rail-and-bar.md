# PLAN-209: The Shell's Rail and Bar

epic: ui-improvements
workstream: WS-02

> Staged plan spec, one shippable unit of work, for the `runbook` lane. It was staged on 2026-11-30 on the operator's handle-open decision of 2026-11-29 (D-2, the UI audit routing, the operator: "1": "N8 `web-shell-rail-and-bar` (UA-021, after PLAN-205)"). Its source is the UI audit `ui-audit-2026-11-29-001`.
> - The audit's findings: UA-021 (MAJOR, rail part), and the rail, bottom-bar and More-sheet parts of UA-039, UA-041 and UA-042.
> - It applies DQ-03 (decided 2026-11-29, written into `interaction-affordances.adoc:68` by #640).
> - It also takes the shell's Up minors of the Open Defect "PLAN-185 landed" (L3-2..L3-6), which the operator's decision of 2026-11-29 (D-68) sends to N8.
> - The onboarding input of UA-021 is PLAN-193's and stays out.
> - Grounded at `origin/main` `0dad9a66`. Line numbers are at `0dad9a66`.
> This spec is SELF-SUFFICIENT.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE. Its waits (PLAN-205, 208, 179) are shipped; it is the head of the chain 209, 85, 72, 226 and stays never beside PLAN-85. D1 rail and bar names / counts / labels, D2 destinations as links and D4 the browser check are open and ready. D3 (Up at every width and the PLAN-185 minors L3-2..L3-6) is open and collides with the running PLAN-204 (it rewrites `shownObjectOf` `runtime.ts:1514-1531`, which L3-6 also edits) and PLAN-192 (`PlanView`, `EpicView`).
> - Orchestrator's default (the operator may overrule): keep D3 inside this plan as the LAST deliverable; it starts only after PLAN-204 has merged (merge main first; PLAN-192's hunks merge main); the browser check D4 trims its Up checks until D3 has run. If 204 has not merged when D3 is reached, the lane reports D3 as owed (not met) and a successor plan carries it.
> - Re-ground D3: `PlanView` now has three Up sites (`:1851` task column, `:2004`, `:2017` error branch), `EpicView:720`; L3-3 `runtime.ts:1566-1576` (`selectedProjectId ?? lensProject` fallbacks `:1570,:1575` unchecked); L3-4 `PlanView:1995-2001`, `EpicView:716-718`; L3-5 `WorkListColumn.svelte:~90-106` (`upParent` `~:96`); name the second Up site and the error-branch Up.
> - The e2e blast radius is understated: about 12 specs select the rail or bar by role `button` (`control`, `designer`, `devices`, `epic-view`, `mobile`, `navigation`, `onboarding`, `overview`, `plan-changes`, `plan-view`, `reports`), so D2 touches about 24 files: replace the 4-file hypothesis by the population derived by search at the start. `overview.spec.js` and `mobile.spec.js` are also in the running PLAN-216's surface: accept a merge of main.
> - Refresh: `NavRail.svelte:284-287,160-168,144,150`, `BottomBar.svelte:136-144,160-167,439-441,126,180,148`; no `CountBadge` in the shell.

> **Operator decision 2026-12-03** (handle-open walk, the operator chose to fold): the stream residue is FOLDED IN as one more deliverable before the browser check (D4 stays last; PLAN-209 then holds 5 deliverables): the recovery timer passes `keepLive` when a stream is connected or its comment `stores/runtime.ts:427-434` is corrected (`:306-309`), the null guard on the `stream.closed` payload (`api/client.ts:5315-5316`), one exported event-name set checked against `EventName` for the literals of `stores/runtime.ts` and `DecisionView`, `PlanView`, `ReportsView`. It starts only after PLAN-204 has merged (`runtime.ts`). Sources: the Open Defects entries on PLAN-203 (recovery timer, null `stream.closed`, dispatch literals) in `epic.md`.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: line shifts `client.ts` +10 after `:553`, `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`, `PlanChanges.svelte` about +19 after `:400`, `running-work.json` +2 after `:3608`; `fix-relay`'s `change` is now 16/340/27/2 (a cut list of 12 plus 4). `client.ts:5315-5316` is `:5325-5326` (line 22).

> **Landing note 2026-12-05:** PLAN-221 (#722 `ba3b8b66`) landed: `PlanView.svelte` line shifts about −2 to 0 before `:560`, +24 to +27 across `:560-2470`, +40 after the Intent block (UpLink sites `1947/2114/2126`→`1971/2140/2152`); the Prettier fold re-indented the file (review diffs with `-w`). Its `PlanView.svelte` anchors (lines 18, 36-39, 85-88) were drifted at base and are unrepaired: re-ground at emit.

> **Handle-open note 2026-12-05** (handle-open, orchestrator, threshold 70 set by the operator: "handle-open. auto-decide at 70%+ confidence"; see `epic.md` Decisions 2026-12-05): AT EMIT add the stream-residue fold as a deliverable, not only as a decision note: PLAN-203's `retryRuntime()` drops a live stream (`runtime.ts:307`, `setInterval(() => void retryRuntime(), …)` with no `keepLive`), `stream.closed` with a null payload is read unguarded (`client.ts:5327-5328`), and the six dispatch literals. It shares `runtime.ts` with the running PLAN-204. PLAN-190 L3-4 (task rows are links, UA-039) is D2.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claim 10 contradicted in part and already scoped; claim 12 contradicted, population understated). D1 (names, counts, labels), D2 (links) and D4 (browser check) can start now; **D3 (Up) and the stream residue wait for PLAN-204's merge** (`EpicView.svelte`, `runtime.ts`, `runtime.test.ts`, `EpicView.test.ts`: 4 shared files, below the five-file block) and PLAN-204 is stale. Recommend emit with D3 and the stream deliverable gated on 204, or split them off. Facts that bind over the body:
>
> - The stream-residue fold is a decision note only, not yet a deliverable: add it as one (`runtime.ts:308` `setInterval(retryRuntime)` without keepLive; `client.ts:5327` `stream.closed` read unguarded); its files `client.ts`, `DecisionView.svelte`, `ReportsView.svelte` (dispatch literals) are missing from the surface.
> - The e2e population is at least 15 specs (chrome, control, designer, devices, epic-view, mobile, navigation, onboarding, overview, plan-changes, plan-view, reports, showroom, system, workspace): derive it by search at the start, not the four-spec hypothesis.
> - Anchors: `NavRail.svelte:150` (tooltip), `:160-168` (count); `BottomBar.svelte:118-137`, `:128-136`, `:152-160`, `:172-181`, label CSS `:277-282`, count CSS `:285-297`; `PlanView.svelte` Up `:1976`, `:2145`, `:2155`, `parentEpicId` `:2141`; `EpicView.svelte:822`; `runtime.ts` `shownObjectOf` `:1527-1556` (name `:1534,:1542`), `projectOfShownObject` `:1579-1589` (id-checked; only the fallbacks `:1583,:1588` are not). PLAN-85 landed (#729, about 170 lines left `BottomBar`); PLAN-205 (#659), 208, 179, 203 landed: "never beside PLAN-85" and "builds on PLAN-205" are closed.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). Claim 10 is contradicted for the EPIC half: PLAN-204 (#692) made the epic notice name id-keyed (`runtime.ts:1552-1554`, `currentEpicTitle?.epicId === address.epicId`, with `chain.ts` `epicTitle`), so D3 keeps only the PLAN half (`runtime.ts:1546`, an unchecked `currentProcessTree?.title`) and the two fallbacks (`:1594`, `:1599`); L3-6's epic half is closed. The anchors moved: `EpicView.svelte:822` is now `:843`; `PlanView.svelte:2145`, `NavRail.svelte:285-286` and `BottomBar.svelte:277-282` hold. The e2e population is 15 specs, not 4 (claim 12; derive by search). PLAN-204 has merged, so the D3 gate of the Cleanup 2026-12-03 note is met. The surface additions below are certain, not hypothetical.

## Objective

The frame's rail and bottom bar name, count and link their destinations in ways the design does not allow. The shell's Up comes and goes:
- **UA-021:** the collapsed rail hides each entry's label with `display: none` (`NavRail.svelte:284-287`). The entry's name is then only the count's `aria-label` on a generic `<span>` (`:160-168`), announced as "3 open, button" instead of "Decisions". DQ-03: the hidden label becomes `.sr-only`, and its tooltip stays (`:152`, `interaction-affordances.adoc:68`).
- **UA-042:** the rail's and the bar's counts are hand-built brand pills (`NavRail.svelte:361-373`, `BottomBar.svelte:439-451`). The design has `CountBadge` with the attention tone for what waits (`components-tags.adoc:123-133`, `:312`). What waits shows "18", not "! 18".
- **UA-041:** the bar's label is cut with `text-overflow: ellipsis` (`BottomBar.svelte:431-436`), so German reads "Entscheidun…". The design says each item keeps a visible label (`README.adoc:160`).
- **UA-039 (shell part):** the rail's entries (`NavRail.svelte:144-157`), the bar's (`BottomBar.svelte:126-133`) and the More sheet's (`:180-186`) navigate, but they are `<button>`s. A middle click and a copied link do not work (`components.adoc:27,145`).
- **PLAN-185 minors:**
- L3-2: Up is absent at narrow widths during every first read (`PlanView.svelte:1906`, `EpicView.svelte:704`: `!isLoading`).
- L3-3: the deletion fall-back's project falls back to a stale selection or lens on a cache mismatch (`runtime.ts:1436-1446`).
- L3-4: there is no Up at ≥ 768 px on a deep link with no project (`PlanView.svelte:1898`, `EpicView.svelte:700`: the column renders only with a project).
- L3-5: an in-place switch from A to B keeps A's epic in the column's Up (`WorkListColumn.svelte:90-106` reads `currentProcessTree` unchecked; `PlanView.svelte:1902`).
- L3-6: the deletion notice can name the previous object (`runtime.ts:1384-1401`).

## Deliverables

1. **The rail's and the bar's names, counts and labels (UA-021 rail part, UA-042 rail and bar, UA-041)**
 - What:
 - **The collapsed label:** `.nav-rail--collapsed .nav-rail__item-label` becomes visually hidden (the global `.sr-only` pattern), not `display: none` (`NavRail.svelte:284-287`). Each entry's accessible name begins with its destination. The tooltip `title={collapsed ? label : undefined}` (`:152`) stays, per DQ-03.
 - **The counts:**
   - The counts of the rail (`:160-168`), the bar (`BottomBar.svelte:136-144`) and More (`:160-167`) become `CountBadge`: `attention` for what waits, neutral for the rest, with `label` from today's `countLabel` keys.
   - The hand-built pill rules go (`NavRail.svelte:361-373`, `BottomBar.svelte:439-451`).
   - The collapsed rail keeps its badge at the icon's corner (`NavRail.svelte:375-…`).
 - **The bar's label:** it wraps to at most two lines, with `hyphens: auto` (`<html lang>` follows the locale, `i18n/index.ts:54`). It is never cut: the `ellipsis` and the `nowrap` go (`BottomBar.svelte:431-436`). The item keeps its 44 px minimum.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - `NavRail.test.ts`:
   - in the collapsed rail, each destination is found by a name that starts with its label (for example `/^Decisions/`);
   - with a count, the count's words follow the label;
   - the label's collapsed rule is not `display: none` (read with `ruleOf`).
   - It fails on a revert (evidence order: `test-first`).
 - `NavRail.test.ts` and `BottomBar.test.ts`:
   - the What waits count renders a `CountBadge` with the attention tone and the text `! 18` (the `overview.needs.count` form);
   - the other counts are neutral `CountBadge`s.
   - It fails on a revert (evidence order: `test-first`).
 - `BottomBar.test.ts`: `.bottom-bar__label` sets no `text-overflow: ellipsis` and no `white-space: nowrap` (read with `ruleOf`). It fails on a revert (evidence order: `test-first`).
2. **Destinations are links (UA-039, the rail, the bar and the More sheet)**
 - What:
 - **Each entry is an `<a href>` with `aria-current`:** the rail (`NavRail.svelte:144-157`), the bottom bar (`BottomBar.svelte:126-133`) and the More sheet (`:180-186`). The `href`s:
   - What waits: `/?lens=waits` (`navigation.adoc:216`);
   - Running work: `/overview`. A load without the app's mark fills it from the remembered place (`navigation.adoc:217-218`);
   - every other destination: its own route's path through `formatAddress` or `pathForRoute` (`routes.ts:437`, `:674`).
 - **Clicks:** an unmodified primary click keeps today's handler (`openAttention`, `openRunningWork`, `navigateTo`) with `preventDefault`, as `UpLink.svelte:24-28` does. A modified click is left to the browser.
 - **What stays a button:** *More* opens a sheet and stays a `<button>` (`BottomBar.svelte:148-…`). The theme and language controls stay as they are. The brand stays as it is (its start-page address depends on onboarding, `runtime.ts:610-…`).
 - **The selectors:** the `data-testid`s stay. Every e2e that selects these entries as buttons follows them.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `NavRail.test.ts` and `BottomBar.test.ts`:
   - each destination is a link with its `href` (`/?lens=waits`, `/overview`, `/decisions`, …);
   - a plain click pushes the same address as today;
   - a ctrl-click is not prevented;
   - *More* is still a button with `aria-expanded`.
   - It fails on a revert (evidence order: `test-first`).
3. **Up stands at every width and names the shown object's parent (PLAN-185 L3-2..L3-6)**
 - What:
 - **First read (L3-2):** at narrow widths, Up shows during the first read whenever the chain knows the parent: the address's project, or a cached tree or epic of the *same* object. The `!isLoading` gate goes (`PlanView.svelte:1906`, `EpicView.svelte:704`).
 - **Stale project (L3-3):** `projectOfShownObject` (`runtime.ts:1436-1446`) takes the project only from a cached resource that names the shown object. Otherwise it takes none (the unscoped ended work), never `selectedProjectId` or `lensProject`.
 - **No project (L3-4):** where no work-list column renders (no project, `PlanView.svelte:1898`, `EpicView.svelte:700`), the view shows its own Up at every width.
 - **Plan switch (L3-5):** `WorkListColumn`'s Up (`:90-106`, `:219`) and `PlanView`'s `parentEpicId` (`:1902`) read a tree only where `plan_id` is the shown plan, and an epic resource only where `epic_id` is the shown epic. During a switch from A to B, the column never names A's epic.
 - **The notice (L3-6):** `shownObjectOf` (`runtime.ts:1384-1401`) names the object from the cache only where the cache's id is the address's id. Otherwise it uses the id.
 - L3-7 ("(by X, )") stays with the cleanup-contract alignment (Q-29).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `PlanView.test.ts` and `EpicView.test.ts`:
   - at narrow widths, during a pending first read with the project known, `plan-view-up` and `epic-view-up` stand;
   - at a wide width with no project and a failed read, the view's own Up stands.
   - It fails on a revert (evidence order: `test-first`).
 - `WorkListColumn.test.ts`: with `currentProcessTree` of plan A and `currentPlanId` B, the column's Up does not name A's epic. It fails on a revert (evidence order: `test-first`).
 - `runtime.test.ts`:
   - the deletion of plan A, while the cache holds plan B and `selectedProjectId` is P, goes to the ended work without P;
   - the notice for plan A, while the cache holds B, names A's id, not B's title.
   - It fails on a revert (evidence order: `test-first`).
4. **The browser check**
 - What: Playwright MCP, scenario `running-work`. The checks:
 - **At 1440 × 900, rail expanded and collapsed:** the accessibility snapshot names each collapsed entry by its destination (Decisions, not "3 open"), and its tooltip shows the label. The counts render as `CountBadge`s (What waits `! N`).
 - **Links:** a middle click on Decisions opens `/decisions` in a new tab. A plain click on Running work opens the remembered place.
 - **At 390 × 844 in `de`:** every bar label is whole (no `…`), at most two lines. `browser_evaluate` shows `scrollWidth <= clientWidth` on each label. Also checked at 320 × 640.
 - **Up:** a plan's Up at 390 during the first read, with the network throttled through a slow mock read if the mock offers one, else by a reload screenshot taken at once. A deep link to an unknown plan at 1440 with no project selected shows Up.
 - Dark and light, `de` and `en`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript
 - Done when: browser check with the observations above, in `de` and `en`, dark and light, at 1440 × 900, 390 × 844 and 320 × 640, with the snapshots and screenshots named below (evidence order: `mutation-after`).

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
- `PM_MOCK_WEB_PORT=22090 PM_WEB_PORT=22091 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22090`, app port `22091` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22090`), then the app (`PM_MOCK_WEB_PORT=22090 ./pm-web-app/start.sh -p 22091`).
2. Pair afresh each session (`POST http://127.0.0.1:22090/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. No new token or catalogue key: the counts reuse `countLabel`'s keys, and `CountBadge` stays as it is.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's own style source, as the existing guards do, is allowed.
- **Keep the change minimal:**
- Change the files of the Expected Surface.
- These stay untouched:
  - the theme radios' and the rail's focus rules (PLAN-205's);
  - the onboarding chat input (PLAN-193's);
  - the cleanup sentence's shape (Q-29);
  - the brand control.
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

- OBSERVED: the collapsed rail hides the label with `display: none`, while the entry's tooltip is the label — read at `pm-web-app/src/lib/shell/NavRail.svelte:152,159,284-287`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NavRail.svelte:150,159,285-286 collapsed label display:none
- OBSERVED: the counts are hand-built pills, named by an `aria-label` on a generic span — read at `NavRail.svelte:160-168,361-373`, `pm-web-app/src/lib/shell/BottomBar.svelte:136-144,160-167,439-451`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NavRail.svelte:162-164; BottomBar.svelte:129-133,153-157 count spans with aria-label
- OBSERVED: `CountBadge` has `count`, `attention` and `label`, and renders `! N` for attention — read at `pm-web-app/src/lib/components/CountBadge.svelte:1-28`; the design at `doc/design/web-app/components-tags.adoc:123-133,312`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: CountBadge.svelte:11-15,24; overview.en/de.properties:13
- OBSERVED: the bar's label is cut — read at `BottomBar.svelte:431-436`; the design at `doc/design/web-app/README.adoc:160`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: BottomBar.svelte:277-282 label ellipsis and nowrap
- OBSERVED: `<html lang>` follows the locale — read at `pm-web-app/src/lib/i18n/index.ts:54`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: i18n/index.ts:54 document.documentElement.lang
- OBSERVED: rail, bar and sheet entries are buttons that navigate — read at `NavRail.svelte:144-157`, `BottomBar.svelte:126-133,180-186`; the design at `doc/design/web-app/components.adoc:27,145`, `navigation.adoc:216-218`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NavRail.svelte:144; BottomBar.svelte:118,172 buttons; More :140 stays a button
- OBSERVED: DQ-03's sentence is in the design — read at `doc/design/web-app/interaction-affordances.adoc:68`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: interaction-affordances.adoc:68
- OBSERVED: the narrow Up waits for the first read — read at `pm-web-app/src/lib/views/PlanView.svelte:1906`, `pm-web-app/src/lib/views/EpicView.svelte:704`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte:2145; EpicView.svelte:843 (shifted by PLAN-204)
- OBSERVED: the work-list column renders only with a project, and the views' Up is narrow-only — read at `PlanView.svelte:1898-1908`, `EpicView.svelte:700-707`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanView.svelte:2137-2139; EpicView.svelte:839-840; Up narrow-only
- OBSERVED: the column's Up reads the cached tree and epic without an id check; `parentEpicId` drops to `null` during a switch — read at `pm-web-app/src/lib/components/WorkListColumn.svelte:90-106,219`, `PlanView.svelte:1902`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkListColumn.svelte:90-106 chain without id check; chain.ts buildPlanChain :88-127
- OBSERVED: the fall-back's project and the notice's name come from an unchecked cache — read at `pm-web-app/src/lib/stores/runtime.ts:1384-1401,1436-1446`
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: yes | evidence: the epic half of the notice name is id-checked since PLAN-204 (runtime.ts:1552-1554, currentEpicTitle.epicId); the plan half runtime.ts:1546 and the fallbacks :1594,:1599 stay unchecked; absorbed by the Re-grounding 2026-12-07 note added in this cleanup
- HYPOTHESIS: `formatAddress({ route: 'inbox', lens: 'waits' })` is `/?lens=waits` and every rail destination has a path — confirm in `routes.ts` at the start; a destination without one keeps its button and is named in the PR
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: routes.ts:311,644-647,682,737; RAIL_GROUPS routes have FIXED_ROUTE_PATHS entries
- HYPOTHESIS: `mobile.spec.js`, `chrome.spec.js`, `work-list.spec.js` and `column-window.spec.js` select rail or bar entries by role `button` — confirm with a search; each one found is updated
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: yes | evidence: 15 e2e specs select a rail or bar entry by role button, not 4; absorbed by Re-Grounding 2026-11-30 claim 12, Cleanup 2026-12-03 and Re-grounding 2026-12-06 (at least 15, derive by search)
- HYPOTHESIS: two lines suffice for every de label at 320 px — confirm in the browser; if not, stop and ask for a short catalogue form
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: needs a 320 px browser run

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 10 is refuted in part: `runtime.ts:1391,1399` do take the name from `currentProcessTree.title` and `currentEpicResource.display_name` unchecked, but `projectOfShownObject` (`:1436-1446`) id-checks the cache (`tree.plan_id === planId`, `resource.epic_id === id`); only its fallbacks, `selectedProjectId` and `lensProject`, are unchecked. The defect is the name and the fallbacks, not the project lookup.
- Claim 12 is refuted: more specs select the rail or the bar by role button than the four named. `mobile.spec.js` (`:78,:137,:139,:151`) and `chrome.spec.js` (`:269-271`) do, and so do `navigation.spec.js:106`, `overview.spec.js:19,262`, `plan-changes.spec.js:18` and `plan-view.spec.js:20`; `work-list.spec.js` (`:158-165`) and `column-window.spec.js` (`:52,:55`) use `data-testid`. A rail or bar change re-reads every one of them.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/shell/NavRail.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/shell/NavRail.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts` — present at `0dad9a66`
- HYPOTHESIS: `pm-web-e2e/tests/mobile.spec.js`, `chrome.spec.js`, `work-list.spec.js` and `column-window.spec.js` — present at `0dad9a66`; changed only where they select an entry as a button
- OBSERVED: `pm-web-app/src/lib/api/client.ts` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte` — present at `616e64c6` (cleanup 2026-12-07)
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte` — present at `616e64c6` (cleanup 2026-12-07)


## Dependencies and Sequencing

- Depends on: PLAN-205
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): PLAN-205 (launched), which changes the focus rules of `BottomBar.svelte` and `NavRail.svelte` that this plan's markup sits under.
- **Overlaps:**
- **PLAN-85 (staged, waits): 5**, `BottomBar.svelte`, `BottomBar.test.ts`, `NavRail.svelte`, `runtime.ts` and `runtime.test.ts`. **This blocks: the two never run at the same time.**
- PLAN-208 (staged with this one): 4, `PlanView.svelte`, `PlanView.test.ts`, `runtime.ts` and `runtime.test.ts`. Run after PLAN-208.
- PLAN-179 (running, #644): 4, `PlanView.svelte`, `PlanView.test.ts`, `EpicView.svelte` and `EpicView.test.ts`.
- PLAN-204 (staged): 4, `EpicView.svelte`, `EpicView.test.ts`, `runtime.ts` and `runtime.test.ts`.
- PLAN-203 (launched): 3, `runtime.ts`, `runtime.test.ts` and `PlanView.svelte`.
- PLAN-205: 2, `BottomBar.svelte` and `NavRail.svelte`.
- PLAN-192 (staged): 2, `PlanView.svelte` and `EpicView.svelte`.
- **Pre-existing on `main`:** `chrome.spec.js:31` is red (owner PLAN-179 D4). A red there that this plan did not cause is recorded, not fixed.

## Dropped at Grounding

None. Every item was re-read on `0dad9a66` and is present.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **The scope is confirmed as written** (question 8): UA-021, the rail, bar and More-sheet parts of UA-039, UA-041 and UA-042, and PLAN-185 L3-2..L3-6. It never runs at the same time as PLAN-85 (5 shared code files).
- **Re-read against `788039b6`:** #644 changed `EpicView.svelte`(+test) and `PlanView.svelte`(+test).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-209-web-shell-rail-and-bar.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

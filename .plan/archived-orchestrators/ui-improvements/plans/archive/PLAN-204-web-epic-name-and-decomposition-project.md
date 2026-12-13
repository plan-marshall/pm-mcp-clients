# PLAN-204: Web Epic Page Names the Epic, and Its Decomposition Loads the Epic's Own Project (UI audit UA-037, UA-038)

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's word ("do all 4"), from the UI audit `ui-audit-2026-11-29-001`: UA-037 (MAJOR, rendered) and UA-038 (MAJOR, verified). Routed as N6 `web-epic-name-and-decomposition-project` in the epic's decision "UI AUDIT FILED". Grounded by the orchestrator at `origin/main` `2951b25a`. `pm-web-app`, `pm-api` and `pm-mock-runtime` are unchanged since `1bda9a3a`, the tree the audit read, and every line below was read again at `2951b25a`.
> This spec is SELF-SUFFICIENT. **It adds no dependency** and changes no `pm-api` contract. Line numbers are at `2951b25a`. It runs strictly after `PLAN-190` lands, and the run re-reads every line number after that landing.
> **Re-grounded 2026-12-03 at `origin/main` `99bda03b`** (read-only check; supersedes the line numbers of "Re-Grounding 2026-11-30 (`ae80c281`)" where they differ; every body claim holds, none refuted, none done). **The orchestrator's decision at emission (a default; the operator may overrule): PLAN-191 L3-2 (the German word for "held": web "aufgehalten" against the design table `epic-view.adoc:161` and the shared `state.epic.held` "zurückgehalten") is NOT taken here; it goes to the design session. Everything else (D1, D2, D0 PLAN-179 L3-1 and L3-2, PLAN-191 L3-1) is in.**
> - `runtime.ts`: `currentEpicResource` `:167` (interface, holds), initial value `:251` -> `:255`; `shownObjectOf :1384-1410` -> `:1514-1543`, epic name `:1399` -> `:1529`; `openEpicDecomposition :2402-2405` -> `:2567-2570`; `projectOfShownObject :1566-1576` (new context, no conflict).
> - `runtime.test.ts`: cleanup-notice fixture `:1783-1801` -> `:1834-1850` (`display_name: 'UI Overhaul'` `:1837`, assertion `:1848-1850`).
> - `client.ts`: `EpicProcess :558-568` -> `:559-569`; `EpicResource :724-742` -> `:725-743`; `getEpicProcess :4276` -> `:4338`; `getEpicResource :4285` -> `:4347`.
> - Unchanged since `ae80c281` (hold at the stated lines): `chain.ts`, `chain.test.ts`, `TopBar.svelte` (chain `:44-58`), `TopBar.test.ts`, `EpicView.svelte` (switch effect `:46-62`, `onDestroy :304-305`, `loadEpic :313-352`, `decompose :359`, head `:743`, `waitLabel :417-435`), `EpicDecompositionView.svelte`, the decomposition `+page.svelte`, `routes.ts:449-450`, `decomposition.spec.js:8,95`, the mock and `running-work.json` lines, `navigation.adoc :173/:188/:221`.
> - D0: all four items are still open on `main` (PLAN-179 L3-1 at `EpicView.svelte:46-62`; L3-2 at `components/EpicIntentPanel.test.ts:252-277` and `.svelte:61`; PLAN-191 L3-1 at `:417-435`). `overview.epic.waits.other` moved `:143` -> `:141`; `common.de.properties:319` and `epic_view.{en,de}.properties:55-60` hold.
> - Not named above: `theme-readability.spec.js` also has `?project=` at `:1056` (keep it, as `:571`). `EpicDecompositionView.test.ts` pins `'pm-mcp-clients'` at `:83`, `:185`, `:195`, `:216`, `:430-431` and mocks only `getDecomposition`: after D2 every case needs a `getEpicResource` mock; `instructDecomposition` (`:186`) uses the project too, and the `load(false)` path (`epic.decomposition_updated` and `epic.launchable` events) must reuse the resolved project. `EpicView.test.ts` has no store assertions today, so the D1 title tests read `get(runtimeStore)`.
> - `lib/test/runtimeState.ts` is not needed (the field is optional); the queue-view row still lists it (stale).
> - Dependencies: PLAN-190, 179, 203, 208, 220 merged. Overlaps: PLAN-209 four files (run PLAN-204 first), PLAN-215 three (after), PLAN-221 one (`EpicIntentPanel.test.ts`), PLAN-192 one (`EpicView.svelte`); PLAN-212, 213 and 216: none (their earlier notes of one shared file are stale).
> - Verification: `-Pe2e` now runs without the theme audit and stops on an `npm ci` mismatch (PLAN-229, PLAN-222); ports `22040`/`22041` hold.

## Objective

- **UA-037:** on every epic page the top bar's breadcrumb reads "Running work › pm-mcp-clients › pm-mcp-clients". The epic segment shows the project's name, not the epic's title ("Relay Hardening").
  - `buildEpicChain` takes the epic's title from `EpicResource.display_name` (`pm-web-app/src/lib/navigation/chain.ts:130`), and so does the cleanup notice for a deleted epic (`pm-web-app/src/lib/stores/runtime.ts:1399`).
  - By contract that field is the **project's** display name (`pm-api/src/main/java/de/planmarshall/api/control/EpicResource.java:34, 76`), and the mock serves it so (`running-work.json:1917-1918`).
  - The tests enshrine the misreading: their fixtures put the epic's title into `display_name` (`chain.test.ts:48-50`, `runtime.test.ts:1783-1798`).
  - The design wants "titles rather than slugs" in the breadcrumb (`doc/design/web-app/navigation.adoc:173`).
- **UA-038:** a reload of `/epics/E/decomposition` for an epic outside `pm-mcp-clients` loads, checks and commits against `pm-mcp-clients`.
  - The route page reads `?project=` and falls back to the literal `'pm-mcp-clients'` (`pm-web-app/src/routes/epics/[id]/decomposition/+page.svelte:11`).
  - The view falls back to the same literal (`pm-web-app/src/lib/views/EpicDecompositionView.svelte:22`) for every read and act (`:73, 186, 206, 223, 226`).
  - The address writer, correctly per design, never writes a project (`pm-web-app/src/lib/routes.ts:449-450`). The design says "the chain to its left is derived from the object … never written into the address" (`navigation.adoc:187`), with the path `/epics/{id}/decomposition` (`navigation.adoc:221`).

This plan fixes these two and nothing else. The `pm-api` contract stays as it is.

## Deliverables

1. **The epic's segment shows the epic's title (UA-037)**
 - What:
   - **The source:** the cleanest existing one is the epic's process (`EpicProcess.title`, `pm-web-app/src/lib/api/client.ts:558-568`, `getEpicProcess` at `:4276`). `EpicView` already reads it on every load (`pm-web-app/src/lib/views/EpicView.svelte:307-319`) and draws it as the page's head (`:726`).
     - The resource has no title field (`client.ts:724-742`), and adding one would be a contract change, which this plan does not make.
     - The process tree of a plan already carries `epic.title` for the plan chain (`chain.ts:60-64, 110-114`). This plan uses the same kind of source for the epic itself.
   - **The store:**
     - `RuntimeState` gains the shown epic's title beside `currentEpicResource` (`runtime.ts:167, 251`).
     - `EpicView` writes it where it writes the resource (`EpicView.svelte:318`), from `process.value.title`, and clears it wherever it clears the resource (`:51, 293`).
   - **The chain:**
     - `ChainFacts` (`chain.ts:22-32`) gains `epicTitle`. `buildEpicChain` titles the epic `facts.epicTitle || epicId` and never reads `display_name` for it (`:130`).
     - `display_name` moves to the project segment, where the contract puts it: `facts.projectDisplayName || epic?.display_name || projectId` (`:132`).
     - `TopBar` (`pm-web-app/src/lib/shell/TopBar.svelte:44-56`) passes the store's epic title. `WorkListColumn`, `TriagePage` and `EpicView`'s Up use the chain only for Up, where the epic is the last segment, so they stay untouched.
   - **The cleanup notice:** `shownObjectOf` names a deleted epic by the store's epic title, else its id (`runtime.ts:1394-1401`), never by `display_name`.
   - Correct the fixtures that put the epic's title into `display_name` (`chain.test.ts:48-50`, `runtime.test.ts:1783-1798`) to the contract: `display_name` is the project's.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `chain.test.ts`: the epic route, given an epic resource with `display_name: 'pm-mcp-clients'` and the epic title `Relay Hardening`, gives "Running work › pm-mcp-clients › Relay Hardening". Without a title it gives the epic id, never the project's name. It fails on a revert (evidence order: `test-first`).
   - `TopBar.test.ts`: on the epic route with the store's epic title set, the breadcrumb's last segment reads that title. It fails on a revert (evidence order: `test-first`).
   - `EpicView.test.ts`: after the process loads, the store holds its title; after a change of epic and after destroy, it is cleared. It fails on a revert (evidence order: `test-first`).
   - `runtime.test.ts`: the cleanup notice for a deleted epic names its title, or its id when the title is unknown, never the resource's `display_name`. It fails on a revert (evidence order: `test-first`).
   - Browser check (Playwright MCP), `running-work` scenario: the epic page of `relay-hardening` shows the breadcrumb "Running work › pm-mcp-clients › Relay Hardening" (the `de` lens word in `de`). At 390 × 844 the segment shortens as the breadcrumb does today, with no horizontal scroll. Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).
2. **The decomposition takes its project from the epic, never from a literal (UA-038)**
 - What:
   - **No query and no literal:**
     - The route page (`+page.svelte:9-12`) reads no `?project=` and names no project. It opens the decomposition of the epic in the path.
     - `openEpicDecomposition` (`runtime.ts:2359-2362`) takes the project as optional. Its `EpicView` caller (`EpicView.svelte:343`) may keep passing it.
   - **The project of the epic:**
     - `EpicDecompositionView` resolves its project from the epic itself: `project_id` of `getEpicResource(epicId)` (`client.ts:4285`), the read `EpicView` already makes. It does not use the selection (`:22`), which a remembered place or the lens can set to another project.
     - The resolved project is used for every read and act (`:73, 186, 206, 223, 226`), and is read once per epic.
     - While it is unresolved, the view shows its loading state. When the epic cannot be read, it shows the existing error pattern (`loadError`, `errorCodeOf`) and sends no decomposition request.
     - The literal `'pm-mcp-clients'` leaves `pm-web-app/src` outside tests, `routes/dev` and `startFixtures.ts`.
   - The address stays `/epics/{id}/decomposition` (`routes.ts:449-450`, `navigation.adoc:187, 221`). `routes.ts` is not changed.
   - `pm-web-e2e/tests/decomposition.spec.js:8, 95` drop `?project=`, so the e2e suite opens the address the app writes.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `EpicDecompositionView.test.ts`: with `selectedProjectId` naming another project (and again with none), and the epic resource naming `plan-marshall`, `getDecomposition`, `checkDecomposition` and `commitDecomposition` are called with `plan-marshall`. It fails on a revert (evidence order: `test-first`).
   - `EpicDecompositionView.test.ts`: when `getEpicResource` fails, the error pattern shows and no decomposition request is made, never one for `pm-mcp-clients`. It fails on a revert (evidence order: `test-first`).
   - `decomposition.spec.js` (`-Pe2e`): `/epics/relay-hardening/decomposition` without a query shows the cut. It does NOT fail on a revert, because the literal happens to name that epic's project. It pins the address the app writes (evidence order: `test-first`).
   - Browser check (Playwright MCP), `running-work` scenario:
     - Open `/epics/platform-setup/decomposition` (an epic of `plan-marshall`) directly and reload it.
     - The request log shows `/api/v1/projects/plan-marshall/epics/platform-setup/decomposition` and no request for `pm-mcp-clients`, and the view shows the state of that answer.
     - Then open `/epics/relay-hardening/decomposition`: the cut shows.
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
  - `PM_MOCK_WEB_PORT=22040 PM_WEB_PORT=22041 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
  - the full `./mvnw verify`;
  - `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
  - Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22040`, app port `22041` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
  1. Start the mock (`./pm-mock-runtime/start.sh --scenario running-work --web-port 22040`; not a bare `exec:java`, which deletes the base and the device secret on shutdown, `AGENTS.md` § Ports and startup), then the app (`PM_MOCK_WEB_PORT=22040 ./pm-web-app/start.sh -p 22041`).
  2. Pair afresh each session (`POST http://127.0.0.1:22040/mock/pairing`, then `<app>/pair#code=<CODE>`).
  3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
  4. Stop the app and the mock afterwards.

  Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin**, and no `pm-api` contract change: `EpicResource` keeps its fields. Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. The `?project=` query is dropped, not read as a second source.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:** `chain.ts`, `chain.test.ts`, `runtime.ts`, `runtime.test.ts`, `TopBar.svelte`, `TopBar.test.ts`, `EpicView.svelte`, `EpicView.test.ts`, `EpicDecompositionView.svelte`, `EpicDecompositionView.test.ts`, `routes/epics/[id]/decomposition/+page.svelte`, `pm-web-e2e/tests/decomposition.spec.js`, and `lib/test/runtimeState.ts` only if the new store field needs it. `routes.ts`, `WorkListColumn.svelte`, `TriagePage.svelte`, `pm-api` and `pm-mock-runtime` stay untouched. `mobile.spec.js:214` and `theme-readability.spec.js:571` keep their `?project=`, which is then ignored.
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

- OBSERVED: the epic chain titles the epic with `display_name`, and the project segment ignores it — read at `pm-web-app/src/lib/navigation/chain.ts:127-156`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: chain.ts:126-155 buildEpicChain: epicTitle = epic?.display_name || epicId; project segment uses facts.projectDisplayName || projectId
- OBSERVED: `EpicResource.displayName` is the project's display name, and the resource has no title — read at `pm-api/src/main/java/de/planmarshall/api/control/EpicResource.java:28-34, 76`, `pm-web-app/src/lib/api/client.ts:724-742`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicResource.java:28-34 javadoc displayName is the project's display name, 76 defaults to projectId, no title component; client.ts:724-742 EpicResource has display_name, no title
- OBSERVED: the epic's process carries `title` and `project`; `EpicView` reads it and draws the title — read at `pm-web-app/src/lib/api/client.ts:558-568, 4276`, `pm-web-app/src/lib/views/EpicView.svelte:307-319, 726`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:558-568 EpicProcess has title and project; getEpicProcess 4276; EpicView.svelte:743 draws {epic.title} (drifted from 726); loadEpic 321+
- OBSERVED: the top bar builds the breadcrumb from `currentEpicResource` — read at `pm-web-app/src/lib/shell/TopBar.svelte:44-56`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: TopBar.svelte:44-57 buildChain(...) with epic: $runtimeStore.currentEpicResource feeds the crumbs
- OBSERVED: the cleanup notice names a deleted epic by `display_name` — read at `pm-web-app/src/lib/stores/runtime.ts:1394-1401`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:1393-1400 shownObjectOf epic case: name = state.currentEpicResource?.display_name || address.epicId, used for the cleanup notice
- OBSERVED: the test fixtures put the epic's title into `display_name` — read at `pm-web-app/src/lib/navigation/chain.test.ts:48-50, 196-205`, `pm-web-app/src/lib/stores/runtime.test.ts:1783-1798`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: chain.test.ts:46-50,196-205 epic display_name 'Relay Hardening' asserted as epic title; runtime.test.ts:1783-1798 display_name 'UI Overhaul' expected in the cleanup notice
- OBSERVED: the mock serves `display_name` as the project's, and the process title as "Relay Hardening" — read at `pm-mock-runtime/src/main/resources/scenarios/running-work.json:1134-1138, 1915-1918`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: running-work.json:1134-1138 process title 'Relay Hardening'; resource display_name 'pm-mcp-clients' (project) at 1962-1972 (drifted from 1915-1918)
- OBSERVED: the route page and the view fall back to the literal `'pm-mcp-clients'`, which every read and act then uses — read at `pm-web-app/src/routes/epics/[id]/decomposition/+page.svelte:9-12`, `pm-web-app/src/lib/views/EpicDecompositionView.svelte:22, 73, 186, 206, 223, 226`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: decomposition/+page.svelte:11 project ?? 'pm-mcp-clients'; EpicDecompositionView.svelte:22 selectedProjectId || 'pm-mcp-clients', used at 73,186,206,223,226
- OBSERVED: the writer writes no project, as the design says — read at `pm-web-app/src/lib/routes.ts:449-450`, `doc/design/web-app/navigation.adoc:187, 221`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: routes.ts:449-450 decomposition path is /epics/{id}/decomposition with no project; navigation.adoc:187,221 state that path
- OBSERVED: `openEpicDecomposition` writes the given project into the selection; `EpicView` passes the epic's project — read at `pm-web-app/src/lib/stores/runtime.ts:2359-2362`, `pm-web-app/src/lib/views/EpicView.svelte:343`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: runtime.ts:2402-2405 openEpicDecomposition writes selectedProjectId (drifted from 2359); EpicView.svelte:359 passes resource?.project_id ?? epic?.project ?? ''
- OBSERVED: the mock keys decompositions by epic id only, so a wrong project is invisible in its answer and visible only in the request path — read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:4991-5005`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:4990-5005 handleGetDecomposition looks up decompositions.get(epicId); projectId only echoed in the 404 body
- OBSERVED: the e2e suite opens the decomposition with `?project=` — read at `pm-web-e2e/tests/decomposition.spec.js:8, 95`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: decomposition.spec.js:8 and :95 goto /epics/relay-hardening/decomposition?project=pm-mcp-clients
- HYPOTHESIS: `GET /api/v1/epics/platform-setup` answers `project_id: plan-marshall` in `running-work` (fixture `running-work.json:2258-2268`, served by `handleGetEpicResource`, `MockRuntimeEngine.java:6896`) — confirm/refute at the mock before the browser check (verify-at-outline). If it does not, the browser check uses another epic outside `pm-mcp-clients`, or it is a blocker; the mock is not changed in this plan.
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: running-work.json:2311-2322 epic platform-setup resource project_id plan-marshall (drifted from 2258-2268); handleGetEpicResource MockRuntimeEngine.java:6896 serves controlEpics.get(epicId) with 200
- HYPOTHESIS: the epic resource is served for an epic whose cut is still a draft, so the view can always resolve its project from it — confirm/refute at the mock (`relay-hardening`, a draft cut at `running-work.json:3418-3421`) and at the specification of `GET /api/v1/epics/{id}` (verify-at-outline). If not, the view falls back to `EpicProcess.project`, never to a literal.
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: handleGetEpicResource 6896-6909 serves any epic in controlEpics regardless of cut; relay-hardening resource at running-work.json:1962 and draft cut at 3470-3474; spec 01-processes-and-transport.adoc:420-425 ties only the decomposition sub-resource to a draft
- HYPOTHESIS: `lib/test/runtimeState.ts` needs the new store field — confirm/refute at outline.
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Whether lib/test/runtimeState.ts needs the new store field depends on the field chosen at outline

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/navigation/chain.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/navigation/chain.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/shell/TopBar.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/routes/epics/[id]/decomposition/+page.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-e2e/tests/decomposition.spec.js` — present at `2951b25a`
- HYPOTHESIS: `pm-web-app/src/lib/test/runtimeState.ts` — present at `2951b25a`, touched only if the new field needs it

## Dependencies and Sequencing

- Depends on: `PLAN-190` (running). **It runs strictly after PLAN-190 lands**, as the routing decided. The run re-grounds every line number at the tree after that landing.
- Overlap with `PLAN-190` (code files):
  - 3 shared with its declared surface: `chain.ts`, `runtime.ts` and `runtime.test.ts`.
  - 4 counting `chain.test.ts`, which PLAN-190's `buildTaskChain` change (`chain.ts:36`) will very likely touch.
  - `routes.ts` and `routes.test.ts`, which the routing's estimate of 5 assumed, are not touched: the project is resolved from the epic, not carried in the address.
  - Both plans also work in one function, `shownObjectOf` (`runtime.ts:1384-1410`): PLAN-190 re-grounded at `runtime.ts:1400-1401`, this plan works at `:1399`.
- Overlap with `PLAN-179` (running): 2 code files, `EpicView.svelte` and `EpicView.test.ts`. That is below the five-file block, but this plan runs after PLAN-190 anyway, and whichever of it and PLAN-179 merges second merges `main`.
- Overlap with `PLAN-203` (staged): 2 code files, `runtime.ts` and `runtime.test.ts`, in different hunks.
- `PLAN-137` (parked) also names `EpicDecompositionView.svelte`.

## Amendment 2026-11-29 (handle-open, on the operator's decisions)

Written before the emit, against `origin/main` `5b56c508`. Re-read each line it cites at the plan's start (verify-first): an item already fixed on `main` is dropped and named in the landing report, never re-done.

- **D0 (new, before deliverable 1): the PLAN-191 web minors** (`landings/PLAN-191.md`):
  - L3-1: the web's `waitLabel` does not echo an unknown wait reason (`pm-web-app/src/lib/views/EpicView.svelte:416-417`), though the operator chose "echo the reason" for the table both clients share.
  - L3-2: German `held` is `aufgehalten` in the shared catalogue (`pm-api/src/main/resources/messages/common.de.properties:316` `state.plan.held`), while the terminal's words and the design say `zurückgehalten`; align on the design's word in the catalogue and the design's Texts row.
  - Done when: `EpicView.test.ts` shows an unknown reason echoed, failing on a revert (evidence order: `test-first`); the German word matches the design (evidence order: `none`).
  - Persona: plan-marshall:persona-implementer
  - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
  - Not here: PLAN-191 L3-3/L3-4 (`WorkActionDialogue`, `pm-operator`) go to PLAN-42a, L3-5 (`ReportRecordsTest`) to the next `pm-api` test plan.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **D0 (question 10): PLAN-179 L3-1 and L3-2** (`landings/PLAN-179.md`), both unanswered CodeRabbit follow-ups of #644:
  - L3-1: the epic switch effect (`EpicView.svelte:46-61` at `788039b6`) clears `epic`/`resource` but not `errorCode`/`resourceErrorCode`; `loadEpic` no longer clears them (`:318-321`) and the skeleton needs `errorCode === null` (`:725`). After A's first read fails, a switch to B shows A's error with a busy retry. Reset both codes in the switch branch. Done when: an `EpicView.test.ts` case (A's first read fails, switch to B, B's skeleton shows, A's error does not) fails on a revert (evidence order: `test-first`).
  - L3-2: `EpicIntentPanel.test.ts:252-277` never reaches the `refreshing` branch (`EpicIntentPanel.svelte:61`) and asserts before the older read's continuation runs. Rewrite it so it holds a record, refreshes, releases the older read, awaits its continuation, then asserts. Done when: it fails with the `refreshing` guard removed (evidence order: `mutation-after`).
- **Re-ground before the emit** against `4011ed23` (PLAN-190) and `788039b6` (PLAN-179): the body's lines `EpicView.svelte:51,293,318,343` moved; the title clearing of deliverable 1 sits on the same effect as L3-1. The orchestrator does it; PLAN-204 moves up in the emit order.

## Re-Grounding 2026-11-30 (at `ae80c281`)

Re-grounded read-only by a sub-agent against `origin/main` `ae80c281`. Since `2951b25a`, #641 `4011ed23` (PLAN-190) and #644 `788039b6` (PLAN-179) changed `EpicView.svelte`, `chain.ts`, `runtime.ts` and their tests. `TopBar.svelte`, `EpicDecompositionView.svelte`, the decomposition route page, `routes.ts` and `decomposition.spec.js` are unchanged; `running-work.json` grew by 53 lines (#644). Both amendments stand: the D0 of 2026-11-29 (the PLAN-191 minors) and the D0 of 2026-11-30 (PLAN-179 L3-1/L3-2) are one D0 with four items. **This section binds over the body and both amendments where they differ.**

- **Body claims, re-read:**
  - `chain.ts`: `ChainFacts` `:22-32`, `epic.title` in the plan chains `:60-64`, `:110-114`, `buildEpicChain` `:127-157` (epic titled with `display_name` `:130`, project title `:132`) hold. #641's `buildTaskChain` (`:36-84`, `kind: 'task'` `:77-81`) does not touch D1.
  - `chain.test.ts`: the fixture `display_name: 'Relay Hardening'` `:48-50` holds; the epic-chain test moved to `:190-210` (asserts `chain[2].title` 'Relay Hardening' `:205`, project 'pm-mcp-clients' `:199`).
  - `runtime.ts`: `currentEpicResource` `:167`, `:251` hold; `shownObjectOf` `:1384-1410`, epic name from `display_name` `:1399` holds; `openEpicDecomposition` moved to `:2402-2405`.
  - `runtime.test.ts`: fixture `:1783-1798` holds (`display_name: 'UI Overhaul'` `:1788`, assertion `:1799-1801`).
  - `EpicView.svelte`: the process read moved to `loadEpic` `:313-352` (process branch `:328-331`, resource branch `:332-345`); the head moved to `:743` (`epic-title`); the resource write to `:334`; the clears to `:52` (switch effect) and `:305` (`onDestroy`); the decompose caller to `:359`.
  - `client.ts`: `EpicProcess` `:558-568`, `EpicResource` `:724-742`, `getEpicProcess` `:4276`, `getEpicResource` `:4285` hold. `TopBar.svelte` chain `:44-58` holds. `EpicResource.java` `:28-34`, `:76`, `:117` holds.
  - Decomposition: route page fallback `'pm-mcp-clients'` `+page.svelte:9-12` (`:11`); `EpicDecompositionView.svelte` fallback `:22`, project passed at `:73, 186, 206, 223, 226`; `routes.ts:449-450`; `decomposition.spec.js:8,95` hold. `navigation.adoc:173`, `:221` hold; `:187` moved to `:188`.
  - Mock: `handleGetDecomposition` `MockRuntimeEngine.java:4991-5005`, `handleGetEpicResource` `:6896` hold. `running-work.json`: process fixture `:1134-1138` holds; relay-hardening resource moved to `:1968-1971`; platform-setup to `:2317-2320`; the draft cut to `:3472-3475`.
- **Hypotheses:** `platform-setup` has `project_id: plan-marshall` — confirmed in the fixture (`:2317-2320`); confirm the served answer before the browser check. An epic resource exists for an epic whose cut is a draft — confirmed (`:1968`, `:3472-3475`). `lib/test/runtimeState.ts` needs the new field — refuted if the field is optional like `currentEpicResource?`; removed from the surface.
- **D0, verified:**
  - **PLAN-179 L3-1 holds.** The switch effect (`EpicView.svelte:46-62`, branch `:48-58`) clears `epic`, `resource`, `currentEpicResource` (`:52`) and the review state, not `errorCode`/`resourceErrorCode` (`:86`, `:88`). `loadEpic` no longer clears them (comment `:318-320`; only `resourceLoading = true` `:321`); `errorCode` clears only when a process read answers (`:330`). The skeleton needs `errorCode === null` (`:725`), otherwise `ErrorState` shows with `busy={resourceLoading}` (`:729-735`). Fix: reset both codes in the branch at `:49-58`.
  - **PLAN-179 L3-2 holds.** `EpicIntentPanel.test.ts:252-277` sends the event while `record === null` (`:267`), so the `refreshing` operand of `EpicIntentPanel.svelte:61` is never reached; the last assertion (`:276`) runs right after `releaseFirst` (`:275`) without awaiting the continuation.
  - **D1's title clearing sits on the same effect** (beside `:52`, plus `onDestroy` `:305`). Write the title in the **process** branch (`:328-331`, from `process.value.title`), not the resource branch `:334`, or a failed resource read leaves the crumb without the title.
  - **PLAN-191 L3-1 holds.** `waitLabel` (`EpicView.svelte:417-435`) returns `''` for an unknown reason (`:432-433`); the design's row is `waits: {reason}` (`doc/design/shared/epic-view.adoc:163-165`). The web keys `epic.views.wait.*` (`epic_view.{en,de}.properties:55-60`) have no `other` key: add `epic.views.wait.other` in both packs, or reuse `overview.epic.waits.other` (`overview.en.properties:143`, no `{plan}`).
  - **PLAN-191 L3-2: the defect holds, the fix target is contested** (needs the operator's word, or goes to the design session on texts). The web's `epic.views.wait.held` reads `wartet: aufgehalten` (`epic_view.de.properties:59`); the amendment's `common.de.properties:316` is now `:319` (`state.plan.held=aufgehalten`), beside `state.epic.held=zurückgehalten` `:326`. The design's Texts row says `wartet: zurückgehalten` (`epic-view.adoc:159-161`; also `:93`, `:129`, `:133`), but `doc/design/shared/texts-and-languages.adoc:131` rules _held_ is "aufgehalten" wherever it stands, and `OverviewFormattingTest.java:169` pins "aufgehalten".
- **Surface rule for D0:** the body's "`pm-api` … stays untouched" yields for D0's catalogue lines only (`epic_view.{en,de}.properties`). No contract change.
- **Deliverables:** D0 (four items; may be cut as D0a for PLAN-179's and D0b for PLAN-191's), D1, D2 — 3 or 4.
- **Code files:** D1 and D2: `chain.ts`(+test), `runtime.ts`(+test), `TopBar.svelte`(+test), `EpicView.svelte`(+test), `EpicDecompositionView.svelte`(+test), `routes/epics/[id]/decomposition/+page.svelte`, `pm-web-e2e/tests/decomposition.spec.js` (12). D0 adds `EpicIntentPanel.test.ts`, `epic_view.{en,de}.properties` → 15, if L3-2 is settled as the epic view's own line; settled through `common.de.properties:319` and `OverviewFormattingTest.java` it is 17 — then cut L3-2 to the design session. `EpicIntentPanel.svelte` is mutation-only.
- **Targets updated:** "Keep the change minimal" drops `lib/test/runtimeState.ts` and adds `EpicIntentPanel.test.ts` and `epic_view.{en,de}.properties`. `routes.ts`, `WorkListColumn.svelte`, `TriagePage.svelte`, `pm-mock-runtime` and the `pm-api` Java code stay untouched.
- **Dropped as fixed on `main`:** none.
- **Coordination with PLAN-209:** PLAN-209 L3-6 rewrites the same `shownObjectOf` line (`runtime.ts:1384-1401`) to trust the cache only when its id equals the address's id. Key the new title to its epic id (store it with the id, or check `currentEpicResource?.epic_id`).
- **Observation for a Done-when check:** `TopBar.svelte:53` passes `projectId: selectedProjectId || lensProject`, which wins over `epic.project_id` in `buildEpicChain:131`; on a deep link to another project's epic the project segment can pair one project's id with another's name once D1 moves `display_name` there.
- **Overlaps:** PLAN-220 0; PLAN-202 0; PLAN-203 2 (`runtime.ts`(+test), other hunks); PLAN-205, 206, 207 0; PLAN-208 2 (`runtime.ts`(+test); its count of 3 included `routes.ts`, no longer touched); **PLAN-209 4** (`EpicView.svelte`(+test), `runtime.ts`(+test)) on the same line `runtime.ts:1399` — run PLAN-204 first; PLAN-192 1; PLAN-212, 214 0; PLAN-213 0 (its "1, `client.ts`" is stale); PLAN-215 3 (sequenced after); PLAN-216–219 0.
- **Emit verdict:** held behind PLAN-220 (the operator), and needs the operator's word on PLAN-191 L3-2's German word or L3-2 cut to the design session. Then **ready**, ahead of PLAN-209 and PLAN-215.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-204-web-epic-name-and-decomposition-project.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

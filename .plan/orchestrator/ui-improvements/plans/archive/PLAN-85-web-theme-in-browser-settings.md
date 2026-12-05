# PLAN-85: Web: Theme and Language on the Pairing Page and in "This Browser"

epic: ui-improvements
workstream: WS-03

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP whole (the reviewer offered a SPLIT, see below); all deliverables open on `main`, all BottomBar / NavRail / AppShell / RadioGroup / `routes.ts` anchors hold.
> - Still waiting: PLAN-209 (5-6 shared files, the BottomBar region: order 209, then 85, then 72), and the operator's item C of the design-session brief (where the phone's onboarding and listener-off pages keep language and theme once the frame bar goes). PLAN-205 is shipped; the note that PLAN-206 also holds `OnboardingView.svelte` is stale (shipped).
> - Done elsewhere: the `setTheme` / `pm_theme` helper work (#588) and the PLAN-60 `readRevision` D0 (PLAN-205, `adoptReadRevision`, `SettingsView:722-729`). Open: D1 controls on the pairing and revoked pages off the phone bar, D2 the `browser` tab (`SETTINGS_TABS` `routes.ts:99` has 5 tabs; no `web.settings.tab.browser` key), D3 the bundle of about nine entry-page minors, the PLAN-03 residue ("36 roles" in `SettingsView.test.ts:18`, `.scenarios.test.ts:21,125`).
> - The epic names this plan carrier of PLAN-152's i18n store residue ("D0 at its emit"), but the spec says `i18n/index.ts` is not changed and `pendingLocale` now exists (`i18n/index.ts:64-68`): re-read at emit who carries it.
> - Split option (not applied; it would raise the plan count): plan A = D1 + D2 + the roles input (waits on 209 and item C); plan B = D3 "entry pages show the wire" (no theme dependency, can emit earlier; `RevokedView` is shared, B lands first; B's `runtime.ts` overlap with the running PLAN-204 is a different function). The operator decides.

> **Operator decision 2026-12-03** (handle-open walk, design choice 4 of 5, the operator: "1"; binds over the body and the cleanup note): item C is settled: the phone's onboarding page and the listener-off page get their OWN language and theme controls, from the same small component as the pairing and revoked pages, so D1 covers all four entry pages once the frame bar (`BottomBar.svelte:234-273`) goes; `onboarding.adoc:41` is rewritten (the page carries the controls, not the phone's bar). The SPLIT is approved: plan A = D1 + D2 + the roles input (after PLAN-209), plan B = D3 "entry pages show the wire" (the bundle of about nine entry-page minors; no theme dependency; lands BEFORE A because `RevokedView` is shared; its `runtime.ts` overlap with the running PLAN-204 is a different function). The split is made at this plan's emit re-ground: B gets its own queue row and spec then, B is emitted first and does not wait for PLAN-209.

> **Landing note 2026-12-04:** PLAN-211 (#708) changed the `app.html` inline script (strict `light`/`dark` check plus `style.colorScheme`; `theme.ts applyTheme` sets it too): the line "the inline script storage is not changed by this plan; a test that finds it changed fails" is true only against the new script; `+layout.svelte` anchors moved by −9 lines (PLAN-207 removed the `LessonSourceModal` mount).

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: line shifts `client.ts` +10 after `:553`, `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`, `PlanChanges.svelte` about +19 after `:400`, `running-work.json` +2 after `:3608`; `fix-relay`'s `change` is now 16/340/27/2 (a cut list of 12 plus 4). `client.ts:5200-5235` and `:3121-3130` shift +10 (lines 53, 55, 98, 248). PLAN-235 (#716 `79effc72`) landed: it touched `OnboardingView.svelte` (+3 lines at `:87-96`), `onboarding.spec.js` (+89 lines at `:248-335`) and `onboarding.adoc` (the heading rule is now `:44`, the focus rule `:45`; `:41` and `onboarding.spec.js:52` still hold); lines 12 and 238 still name PLAN-206 as the holder of `OnboardingView.svelte`.

> **Emit note 2026-12-05** (the operator: "analyze, land and emit"; gates at emit: surface declarative, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row; 2 files shared with the running PLAN-204 (`runtime.ts`, `runtime.test.ts`), below the five code files; 1 with the emitted PLAN-236 (`onboarding.spec.js`)): three claims of the verdict table are contradicted but already re-scoped by the cleanup of 2026-11-30 (`MachineSettingsView` does not exist, the entry views render inside the frame, `contrast.js` writes `pm_theme`); PLAN-211 changed the `app.html` inline script (strict light/dark and `colorScheme`): the "storage not changed" line is true only against the new script; PLAN-235 touched `OnboardingView.svelte`, `onboarding.spec.js`, `onboarding.adoc`; PLAN-214 shifted `client.ts` +10; re-read every anchor at start (verify-first).

## Objective

Operator request of 2026-10-30: the light/dark/system control no longer stands on every page, and settings of one type are not spread over several plans (operator, same day). The two preferences of the browser, **theme** and **language**, are therefore handled together here: each control is offered in exactly two places:

- **On the pairing page**, the first screen a browser shows, so both choices are made before anything else is read. A page without a way to Settings (the revoked-device page is the other one) carries the same controls.
- **In Settings, in a new view "This browser"** (`/settings/browser`), beside the other settings of the browser rather than of the machine. A choice applies at once; the view has no Save button and says in one sentence that it is kept in this browser and never sent to the machine.

Both controls leave the rail foot (desktop) and the More sheet (phone), where `PLAN-39` put them. The collapse button of the rail stays on the rail: it is a layout toggle of the rail itself, not a preference to be chosen elsewhere. The storage of both is unchanged: the theme stays in `localStorage` under `pm_theme` (`light`, `dark`, `system`) as `PLAN-04` built it and the language under `pm_locale` (the operator confirmed on 2026-10-30 that local storage is fine), and the inline script of `app.html` keeps setting the theme before the first paint. How the language switch refreshes the texts stays the work of `PLAN-16`; this plan only moves where the person chooses. The design documents change in the same pull request (`doc/design/web-app/README.adoc` §§ shell, rail and themes).

## Deliverables

1. **The controls on the pairing page, off the frame**
   - What: the three-way theme choice and the language choice become components (`ThemeChoice.svelte` and `LocaleSwitch.svelte`, extracted from `NavRail.svelte` and `BottomBar.svelte`; the name `LanguageChoice` is taken by the onboarding's interface-language component in `components/`, a different thing) used by `PairingView.svelte`, `RevokedView.svelte` and the new view; `NavRail.svelte`, `BottomBar.svelte`, `AppShell.svelte` and `routes/+layout.svelte` lose both controls (the props go; the state and the `writeThemeChoice` and `setLocale` calls move to where the components are mounted or stay in the layout as one handler each, whichever leaves less code); the rail keeps its collapse button. Texts stay in the catalogue (`web.frame.theme.label`, `web.frame.language.*` as they exist, and the existing choice labels; no new wording is invented for the pairing page).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-dev-frontend:javascript-security
   - Done when:
     - Component tests: the pairing page and the revoked page show both controls and apply a choice at once (texts in the other language after choosing it); the rail and the More sheet show neither (evidence order: `test-first`)
     - `pairing.spec.js` and `chrome.spec.js`: choosing dark and German on the pairing page paints and reads them before pairing and both survive pairing and a reload; the rail has no theme and no language control (evidence order: `test-first`)
     - Every e2e test and helper that chose a theme or a language through the rail control (`helpers/contrast.js` `setTheme`, `theme-readability.spec.js`, others found by a search for the control's test ids) uses a place that still exists, and the contrast audit passes in both themes with the same tests or more (evidence order: `none`)
     - Browser check (Playwright MCP) shows this deliverable's change as specified on: the pairing page (empty profile) and `fully-onboarded`: the pairing page with the control in light and dark, the rail and the More sheet without it; baseline and after snapshots plus screenshots kept in the plan's working area, re-taken after any later visual fix (the pull request lists them after the push; not a gate before it) (evidence order: `none`)
2. **"This browser" in Settings**
   - What: `BrowserSettingsView.svelte` at `/settings/browser`, reached from the Settings area (a link beside the existing settings pages; `PLAN-60` makes it the tab "This browser" of the one settings view): the theme choice and the language choice with one sentence ("Kept in this browser. It is not sent to the machine."), applied at once, no Save, no "changed" mark; the view is the one home of every setting that belongs to the browser alone, so a later such setting goes here and not into another plan's view. The design lands in `doc/design/web-app/browser-settings.adoc` (linked from the README) and the README states the new placement of the control; the texts `web.settings.browser.*` are added in English and German.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-dev-frontend:javascript-security, pm-documents:ref-asciidoc
   - Done when:
     - `BrowserSettingsView.test.ts`: the three theme choices and the languages, the current ones marked, a choice applies at once and is stored under `pm_theme` and `pm_locale`, no save control (evidence order: `test-first`)
     - An e2e test: from Settings to "This browser", choose light and the other language, reload, both choices stand; the route is reachable from the rail's Settings destination (evidence order: `test-first`)
     - Browser check (Playwright MCP) shows this deliverable's change as specified on: `fully-onboarded` → `/settings/browser` in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844; baseline and after snapshots plus screenshots kept in the plan's working area, re-taken after any later visual fix (the pull request lists them after the push; not a gate before it) (evidence order: `none`)
     - The design documents state the new placement and no document still says the control stands in the rail foot or the More sheet (a search for "rail foot" and "More sheet" with "theme" finds none) (evidence order: `none`)

3. **The entry pages show what the wire sends (folded from the PLAN-157 landing, operator 2026-11-23)**
   - What: the layer-3 findings of `landings/PLAN-157.md`, each re-read at `3ae8a305` and still open. The entry pages (`PairingView`, `RevokedView`, `ListenerOffView`) are not in the surface of deliverables 1 and 2 (option A took the controls off them); this deliverable adds them.
     - `RevokedView` resolves its reason sentence from keys the wire never sends. The runtime ends the stream with `device_revoked` (with channel, device and time) or `device_expired`, and `RevokedInfo` (`runtime.ts:55-60`) carries `reason`, `revoked_by`, `revoked_at` and `details`, no channel; `resolveReason` (`RevokedView.svelte:25-75`) matches `device`, `terminal`, `others`, `self` and `idle`, so the table lines of `entry.adoc` § `#revoked` and their tests cover invented inputs and a real revocation never shows the terminal, others, self or idle line. Settle at outline which facts the wire carries (`runtime.ts:745-755`, `client.ts:5200-5208`); carry the channel in `RevokedInfo` if the wire has it, or amend the design table to the lines the wire can drive; derive every line from the real values; drop the `as unknown as Record<string, string>` reads and the unused `days: 30`.
     - The `shellGone` guard is not pinned: `layout.test.ts:105-123` passes with `if (shellGone) return` (`+layout.svelte:257`) removed (the catalogue store is preset in `beforeEach`, and `initRuntime` never calls the probe the test asserts on). Write a test that fails without the guard.
     - Read at outline and fix where small: the held-figure retry is unbounded (`stores/heldFigure.ts` with `+layout.svelte:312-318`, a refetch on every store update while the figure fails); `createReconnectLoop.start()` is not idempotent (`runtime.ts:343`, a second call overwrites `interval`); the revoked-by fallback line changed text in a "pure restyle"; the exact-8 `CodeField` against the old "at least eight" and what `pair` is sent (`client.ts:3128`, raw); the narrowed `data:image/webp` scan and its silent build-dir skip.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when:
     - `RevokedView.test.ts` is fed `device_revoked` and `device_expired` as the wire sends them and shows each line; a test fed with the old keys is gone. Evidence order: `test-first`.
     - The `shellGone` test fails with the guard removed. Evidence order: `mutation-after`.

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`), for the same reason not on the `Skills:` lines. Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`. Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`. A guide is a pattern for plain HTML: adapt it to Svelte, never paste it, and never let it add a dependency or overrule `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks. Name the guides applied in the landing report (id and one line each). A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- Build and test through npm scripts and Maven only (CLAUDE.md). Beside the lane's build gate, these module builds pass at the head: `./mvnw -pl pm-web-app verify`, `./mvnw -pl pm-web-e2e verify`.
- No new dependency or plugin unless this spec names it as approved by the operator.
- Frontend standards (`CLAUDE.md`, `PLAN-80`): `pm-dev-frontend` (`javascript`, `css`, `jest-testing`, `lint-config`, `javascript-security`) and `pm-dev-frontend-cui` (`cui-javascript-project`) apply to `pm-web-app` and `pm-web-e2e`; text from the runtime or from a model reaches the DOM through text-treating sinks only (no `innerHTML`, `outerHTML`, `insertAdjacentHTML`, `{@html}`); a test waits on a condition, never on an arbitrary timer; the tests run on Vitest with Testing Library and the `jest-testing` standards apply as method.
- Ports of this plan: mock web port `20850`, app port `20851` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- The storage of the choices (`pm_theme` and `pm_locale` in `localStorage`, the inline script of `app.html`, `theme.ts`, the i18n module) is not changed by this plan; a test that finds it changed fails. How the language switch refreshes the texts is `PLAN-16`'s; a defect found in it here is reported to that plan, not fixed twice.
- The contrast audit (`theme-readability.spec.js`) passes in both themes after the change, with the same tests or more.
- Every new text goes through the message catalogue (`web.settings.browser.*` in `settings.{en,de}.properties` of `pm-api`).
- Behaviour is unchanged apart from the placement of the choice; no colour or token changes.
- Browser check of the rendered output, with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks: start the mock (`./mvnw -pl pm-mock-runtime exec:java -Dexec.args="--scenario <scenario> --web-port 20850"`), then `PM_MOCK_WEB_PORT=20850 ./pm-web-app/start.sh -p 20851` (read the port from `pm-web-app/target/pm-web-app.port`); the MCP browser starts with an empty profile, so pair again every session with a fresh single-use code (`POST http://127.0.0.1:20850/mock/pairing`, then open `<app>/pair#code=<CODE>`), never through the `Network:` URL; reach a state with `POST /mock/goto/<state>` and a reload. Check each target in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844 (`browser_resize`). Read the page through `browser_snapshot` (the accessibility tree is the evidence of text and structure) and keep one `browser_take_screenshot` per target; the server writes to its `--output-dir` `.plan/temp/playwright-mcp/` (`opencode.json`), so name every file `{plan}-{target}-{before|after}` and never write to the repository root. Take a baseline snapshot BEFORE the change and one AFTER, and record both paths in the progress record. The visible text of a checked view shows no raw enum, state id, `{placeholder}`, ISO time or emoji outside model-written blocks. Stop the app (`./pm-web-app/stop.sh`) and the mock afterwards. If the Playwright MCP server is not available in the run, the browser Done-when clauses are NOT met — a blocker reported as such, never replaced by a unit test or skipped.
- Write-set discipline: the main checkout of this repository is never edited by the run; work only in the plan's worktree.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks.

## Claim Labels

- OBSERVED: the theme is stored in `localStorage` under `pm_theme` with `light`, `dark`, `system`, and `app.html` reads it in an inline script before the first paint — read at `pm-web-app/src/lib/theme.ts` and `pm-web-app/src/app.html` at HEAD 07104678
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: theme.ts:11 choices light/dark/system, :20 key pm_theme, :57 read, :76 write; app.html:20 inline script reads localStorage pm_theme before first paint.
- OBSERVED: the choice stands in the rail foot (`NavRail.svelte`, fieldset `theme-choice`) and, on a phone, in the More sheet (`BottomBar.svelte`); `+layout.svelte` holds `themeChoice` and calls `writeThemeChoice` — read at HEAD 07104678; `doc/design/web-app/README.adoc` § Light and Dark Themes (line 374) and the rail description (line 171) say so
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NavRail.svelte:195 fieldset.theme-choice (:207 test ids); BottomBar.svelte More sheet fieldset :209, frame bar :252; +layout.svelte:210 themeChoice, :286-290 chooseTheme calls writeThemeChoice; design README.adoc:153 (rail foot) and :430-432 (Light and Dark Themes).
- OBSERVED: `PairingView.svelte`, `RevokedView.svelte`, `SettingsView.svelte` (devices, `/settings`) and `MachineSettingsView.svelte` (`/settings/machine`) exist; `nav.ts` has a Settings destination — read at HEAD 07104678
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: MachineSettingsView does not exist (not in pm-web-app/src/lib/views). routes.ts:763-764 redirects /settings/machine to /settings?tab=setup; SETTINGS_TABS routes.ts:99 has 5 tabs (setup, access, credentials, consents, retention); :762 says the browser tab arrives with PLAN-85. SettingsView exists as a tab host. (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- OBSERVED: the language choice is stored in local storage under `pm_locale` and is offered in the rail foot and the More sheet beside the theme — stays stored as it is; its control moves with the theme control
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: i18n/index.ts:8 LOCALE_STORAGE_KEY pm_locale; language toggle in NavRail.svelte:187-188 and BottomBar.svelte:202-206 (sheet), :245-249 (frame bar), beside the theme fieldsets.
- HYPOTHESIS: `PairingView` and `RevokedView` render without the frame, so the control has to be mounted by the views themselves (`PLAN-39` kept the frame controls on such pages) — confirm/refute at the two views and `AppShell.svelte` (verify-at-outline)
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: Entry views render inside the frame: +layout.svelte:336 AppShell wraps content; :383-388 RevokedView and PairingView sit in the content snippet; AppShell.svelte:35,45 mounts NavRail and BottomBar; BottomBar.svelte:235-273 keeps frame controls for pages without destinations. (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- HYPOTHESIS: `helpers/contrast.js` `setTheme` sets the theme through the page's control or storage, and other e2e specs click the rail's theme control — search `pm-web-e2e/tests` for the control's test ids and `pm_theme` (verify-at-outline)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: setTheme writes pm_theme before navigation (contrast.js:36-45) and asserts it (assertTheme :21-24, :69). Other specs click the rail control: chrome.spec.js:98,105 and workspace.spec.js:72,75 use theme-dark/theme-light; mobile.spec.js:160-162,241 use sheet-/frame-theme ids. The setTheme work is already done.
- OBSERVED (reported by the run of PLAN-80, not verified here): the contrast matrix of `theme-readability.spec.js` calls `setTheme` (`helpers/contrast.js`) before `page.goto`, and `app.html` re-derives `data-theme` from `localStorage.pm_theme`, which nothing writes — so the "dark" audit may run under the light theme. This plan changes where the choice is made and the helpers that set it: it makes `setTheme` set `pm_theme` in the page's origin before the app loads (or choose through the control on the pairing page) and asserts `document.documentElement.dataset.theme` equals the requested theme in every audited test, so no audit passes under the wrong theme.
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: No longer true: contrast.js:41 setTheme writes localStorage pm_theme, :69 and :295 assertTheme checks dataset.theme; +layout.svelte:288 writeThemeChoice also writes pm_theme; brand-s12-screenshots.spec.js:275 writes it too. The dark audit cannot silently run under light. (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- Verify-first clause: before each deliverable, re-read the named files at the current HEAD and confirm or refute every claim above; `PLAN-60` (the one settings view), `PLAN-70` (light theme pass), `PLAN-16` (locale switch) and `PLAN-37` (accessibility baseline) edit the same files. A refuted claim re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural verify-first clause (re-read at the then-current HEAD); no artifact to settle by reading.
- OBSERVED: `RevokedView` resolves its reason from `device`, `terminal`, `others`, `self`, `idle`, `device_revoked` and `device_expired`, and the wire sends only the last two — read at `pm-web-app/src/lib/views/RevokedView.svelte:25-75` (3ae8a305) and `runtime.ts:55-60,745-755`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: RevokedView.svelte:23-76 resolveReason handles device, terminal, others/all_others, self/this_device, idle (days: 30 at :64), device_revoked, device_expired, with as-unknown casts at :37,42. The wire sends only device_revoked/device_expired (client.ts:5227; pm-api StreamClosedEvent). RevokedInfo is at runtime.ts:66-71.
- OBSERVED: the `shellGone` guard stands at `+layout.svelte:257` and `layout.test.ts:105` is the only test that names it — read by `git grep -n shellGone -- pm-web-app/src`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: shellGone declared +layout.svelte:247, set :249, guard at :257; the only test naming it is layout.test.ts:105 (git grep over pm-web-app/src).

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 2 is refuted: `MachineSettingsView` does not exist in `pm-web-app/src/lib/views`. `routes.ts:763-764` redirects `/settings/machine` to `/settings?tab=setup`, `SETTINGS_TABS` (`routes.ts:99`) has five tabs (setup, access, credentials, consents, retention), and `routes.ts:762` says the browser tab arrives with this plan. `SettingsView` is the tab host: the "This browser" tab is a new tab of it, not an edit of a view that is gone.
- Claim 4 is refuted: the entry views render inside the frame. `+layout.svelte:336` wraps the content in `AppShell`, `RevokedView` and `PairingView` sit in its content snippet (`:383-388`), `AppShell.svelte:35,45` mounts `NavRail` and `BottomBar`, and `BottomBar.svelte:235-273` keeps the frame controls for pages without destinations. The pairing page therefore already has the frame's theme and language controls; the work there is to check them, not to add a frame.
- Claim 6 is refuted: `setTheme` in `pm-web-e2e/tests/helpers/contrast.js:36-45` writes `pm_theme` and `assertTheme` (`:69`, `:295`) checks `dataset.theme`; `+layout.svelte:288` `writeThemeChoice` and `brand-s12-screenshots.spec.js:275` write it too. The dark audit cannot silently run under light, and the `setTheme` change this spec lists is already done.

## Expected Surface



- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte` — present at HEAD 1cc0e10e (tab host; owned by PLAN-60 / PLAN-45)
- OBSERVED: `pm-web-app/src/lib/routes.ts` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/chrome.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/settings.en.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/settings.de.properties` — present at HEAD 1cc0e10e
- OBSERVED: `doc/design/web-app/README.adoc` — present at HEAD 1cc0e10e (routes row of the tab only)
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.test.ts` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.scenarios.test.ts` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/routes.test.ts` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-web-e2e/tests/mobile.spec.js` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.test.ts` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-web-app/src/lib/views/RevokedView.svelte` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `pm-web-app/src/lib/views/RevokedView.test.ts` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `pm-web-app/src/lib/views/ListenerOffView.svelte` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `pm-web-app/src/lib/stores/heldFigure.ts` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `pm-web-app/src/routes/+layout.svelte` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `pm-web-app/src/routes/layout.test.ts` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `doc/design/web-app/entry.adoc` — present at HEAD 3ae8a305 (folded D3, 2026-11-23)
- OBSERVED: `doc/design/web-app/machine-settings.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-e2e/tests/brand-s12-screenshots.spec.js` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)

## Dependencies and Sequencing

- Depends on: `PLAN-04` (`web-theme-and-titles`, shipped), `PLAN-27` (`web-brand`, shipped), `PLAN-39` (`web-app-shell`, shipped), `PLAN-76` (`shared-port-assignment`, shipped)
- Overlaps with: `PLAN-60` (the one settings view: this plan's view becomes its tab "This browser"; run one after the other, either order), `PLAN-70` (light theme pass: `theme-readability.spec.js`), `PLAN-16` (locale switch in the same frame), `PLAN-37` (accessibility baseline), `PLAN-83` (`AppShell`, shell files), `PLAN-46` (shell)
- Adjacent to: `PLAN-60`

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions (messages 001, 003, 005, 007, 008, 009).
**Gate: D1, D2 and D3 merged** (documents `AGREED`) and the D1 foundation / D2 engine / D3 brand assets packages; **it starts
after `PLAN-109`** (the rail icon is not its concern). Queue status: `parked`; the orchestrator re-grounds this spec
(deliverables, Expected Surface) when it is restarted. The Expected Surface above is NOT widened now (a parked row is not in
the disjointness gate population). When restarted:

- The rail-foot bear (D3, a reversible test with a fixed, contrast-checked opacity) moves above the collapse control once
  theme and language leave the rail foot; the pairing and revoked layouts are checked **together with the figure** (005).
- The duplicated language toggle in `BottomBar` (`:169`, `:212`) goes, inside D2's bottom bar and More sheet (What waits ·
  Running work · Decisions · More) (003, 007).
- Theme and language become a `RadioGroup`, applied at once (008); `/settings/browser` follows D2's address scheme and routes
  table (it becomes the tab "This browser" of `PLAN-60`'s one settings view).
- The per-browser transcription choice ("Dieser Browser") belongs to the D4 voice package, not to this plan (009).

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Claim 4 contradicted: +layout.svelte:309-374 renders RevokedView, PairingView, ListenerOffView, OnboardingView inside AppShell; BottomBar.svelte:205-239 fallback frame bar carries both controls
- Claim 4 is refuted: `+layout.svelte:309-374` renders the entry pages inside `AppShell`, and `BottomBar.svelte:205-239`'s fallback bar carries both controls. Option A of 2026-11-10 conflicts with this spec's Write-Boundary list (old surface still listed): settle at outline.

## Re-Grounding 2026-11-22 (cleanup, at `7b60cec0`)

Verdicts persisted per claim by `ui-improvements/cleanup` (`corpus set-verdict`, origin/main `7b60cec0`; sibling repos read at their local refs only). Contradicted claims are stamped `rescoped: yes` with the corrections below; read before the outline:

- Claims 2 and 4 contradicted (`rescoped: yes`): `MachineSettingsView.svelte` no longer exists (PLAN-60 #457; `/settings/machine` redirects to `?tab=setup`, `routes.ts:728`); `+layout.svelte:354-361` renders `RevokedView`, `PairingView`, `ListenerOffView` and `OnboardingView` inside `AppShell` and the `BottomBar` frame fallback `:243` carries both controls: option A dropped this deliverable. The body still carries the pre-option-A Objective and D1/D2 text; the `ThemeChoice.svelte`/`LocaleSwitch.svelte` rows of the Write-Boundary are obsolete.
- Open ambiguity: which `BottomBar` toggle goes (the More-sheet one, which `README.adoc:156` requires, or the frame-bar one, needed on the phone before pairing)? Both are asserted in `mobile.spec.js:159,240` (added to the surface). `README.adoc:485` documents `?tab=browser` and a `/settings/browser` redirect the code does not have (`routes.ts:730`: "browser arrives with PLAN-85"). Re-read `PairingView`, `RevokedView`, `ListenerOffView` at `fe44e6a7` (PLAN-157 #535).

## Folded from the PLAN-157 landing 2026-11-23 (analyze, operator)

The operator chose (decision 2, proposal 1) to fold the layer-3 findings of PLAN-157 (#535) into this plan as deliverable 3. **A correction of the proposal's premise:** the Expected Surface of this plan does NOT hold the entry views (option A of 2026-11-10 took them out; only the Write-Boundary list below still names them), so the fold widens the surface by the nine paths added above; the wire-value work of the entry pages is unrelated to the theme tab and can move to another plan on the operator's word. PLAN-85 was NOT re-grounded at this fold beyond the two new claims: its older claims (surface touched by PLAN-59, 156 and 157: `routes.ts`, `SettingsView.svelte`, `chrome.spec.js`, `runtime.ts`) are re-read before the emit, and the plan emits after PLAN-144 lands.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- Claims 2, 4 contradicted: `MachineSettingsView.svelte` is gone (`/settings/machine` → `?tab=setup`); the pairing and revoked views render inside `AppShell`, which always mounts the rail and the bottom bar (`+layout.svelte:336-390`, `AppShell.svelte:35,45`).
- **D1 is deleted** (option A, 2026-11-10: both controls stay in the rail foot and the More sheet, `README.adoc:150,156,426`); `ThemeChoice.svelte`, `LocaleSwitch.svelte` and `BrowserSettingsView.svelte` leave the surface. The `setTheme`/`pm_theme`/`dataset.theme` bullet moves to PLAN-70 D1.
- **D2** becomes the tab `browser` of the one `SettingsView` (`README.adoc:426,487,494`): add it to `SETTINGS_TABS`/`TAB_KEYS`, the panel (with `RadioGroup`), the `replaceLegacyAddress` rule for `/settings/browser`, texts `web.settings.browser.*`, and `machine-settings.adoc:60` (sixth tab). Drop `browser-settings.adoc`. Delete the Done-when "no document still says the control stands in the rail foot or More sheet" (the design requires it); replace by "`README.adoc:426,487` match the tab as built". State who owns this browser's dictation choice (`web.voice.browser_choice`): if the voice package has not landed, the tab ships theme and language only.
- **Operator decision before emit**: which duplicate toggle in `BottomBar` goes. Proposal: keep the More sheet toggle, make the frame-bar controls (`BottomBar.svelte:234-273`) the documented pre-pairing place, and fix `README.adoc:426`'s "no rail" sentence.
- **D3 RevokedView**: the wire carries channel, device and time for `device_revoked`/`device_expired` (`06-event-catalogue.adoc:26`); `RevokedInfo` drops the channel (`runtime.ts:66-71`) and the view resolves invented reason keys. Carry the channel and derive "in the terminal" / "from device X"; amend the rows of `entry.adoc:84-100` the wire cannot tell apart ("all other devices", "idle"); no test fed with invented keys.
- Removed from the Expected Surface (void or replaced, see above): pm-web-app/src/lib/views/BrowserSettingsView.svelte, pm-web-app/src/lib/views/BrowserSettingsView.test.ts.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:**
  - **Needs the operator's word:**
    1. Which duplicate `BottomBar` language toggle goes: the More-sheet one (`sheet-language-toggle`, `BottomBar.svelte:202`) or the frame-bar one (`frame-language-toggle`, `:245`). Both are asserted in `mobile.spec.js:159,240`.
       - Proposal of 2026-11-25: keep the More sheet, make the frame bar the documented pre-pairing place, and fix `web-app/README.adoc:426` "A browser before pairing has no rail".
    2. Who owns this browser's dictation choice, `web.voice.browser_choice`. It is named in `README.adoc:426,487`, `machine-settings.adoc:78` and `chat.adoc:318`, but in no catalogue and no web code. If the voice package does not own it, the tab ships theme and language only.
  - Its other gates are met: PLAN-60, 144 and 150 shipped, and `RadioGroup.svelte` exists.
- **Claims 5 and 6, fixed by #588 (`51e3bcc9`):**
  - `setTheme` writes `pm_theme` and asserts the theme (`contrast.js:21-24,36-47,69`);
  - it persists before `goto` (`theme-readability.spec.js:664-667`);
  - nothing of the theme helper stays in scope.
- **D2:**
  - `MachineSettingsView` does not exist. `routes.ts:754-765` maps `/settings/machine` to `?tab=setup` (`:762` "browser arrives with PLAN-85").
  - `SETTINGS_TABS` (`routes.ts:99`) has 5 tabs, and `TAB_KEYS` is at `SettingsView.svelte:51`.
- The entry views sit inside `AppShell` (`+layout.svelte:336,384-388`; `AppShell.svelte:35,45`).
- **D3 lines moved:**
  - `RevokedView.svelte:37-72` still uses invented keys and `as unknown` casts (`:37,42`), and `days: 30` (`:64`);
  - the reconnect `start()` (`runtime.ts:363-365`) is still not idempotent;
  - `holdFigure` is at `+layout.svelte:316`.
- **ADR 002:**
  - New `web.settings.browser.*` keys go into `settings.{en,de}.properties`, and the design text links the catalogue. Tests state literals and read no `.adoc`.
  - If dictation stays unbuilt, `web.voice.browser_choice` goes to that document's "Texts to add" table.
- `chrome.spec.js:31` is red on `main` (PLAN-199 landing, no owner). It is in this surface but not this plan's work without the operator's word.

## Amendment 2026-11-28 (PLAN-03 residue)

On the operator's word of 2026-11-28 ("5 and 6: … add to existing (preferred)"). **This section binds over the body where they differ.**
- `SettingsView.test.ts:18` and `SettingsView.scenarios.test.ts:21,125` still pass `36 roles` as the roles step's summary (Watch "PLAN-03 residue outside its boundary").
  - Re-read the scenario's role count in the mock fixture the tests stand for. Make the input match it, as `Generators` input or as the fixture's own value.
  - The expected text stays a literal.
- Done when: the two tests pass on the fixture's value and fail on the old one (evidence order: `test-first`).
- The plan still waits on the operator's two decisions of its 2026-11-28 section: which `BottomBar` toggle goes, and who owns `web.voice.browser_choice`.

## Re-Grounding 2026-11-30 (at `ae80c281`)

Re-grounded by a read-only leaf against `origin/main` `ae80c281`, on the operator's answers of 2026-11-30 (open item 4). Since `33aed802` the files this plan touches changed only in #618 (web chat) and #640 (design questions; `web-app/README.adoc` moved by +6). **This section binds over the body and every earlier section where they differ.**

- **Gate: decided by the operator on 2026-11-30. Both decisions are binding:**
  - **4a: both phone language toggles go.**
    - **The More sheet's toggle goes:** the group `sheet-group-frame` (`BottomBar.svelte:196-231`): `sheet-language-toggle` `:199-207` and the theme fieldset `:209-229`. On a phone, theme and language move to Settings → *This browser*.
    - **The frame bar goes:** the `{:else}` branch `:234-273`: `frame-language-toggle` `:242-250` and the theme fieldset `:252-272`, shown whenever `canNavigate` is false (`:35-40`). The pairing and revoked pages' own controls replace it (D1).
    - **Also goes:** the props `themeChoice`/`onChooseTheme` (`:11-16,27`) and the imports `setLocale` and `THEME_CHOICES` (`:5-6`); the doc comment's controls sentence (`:22-23`); the CSS rules `.bottom-sheet__controls`/`__control` `:327-344`, `.sheet-theme*` `:346-385` and `.bottom-bar--frame` `:402-409`; the AppShell prop pass `AppShell.svelte:45`; the key `web.frame.bottom.frame` (`common.{en,de}.properties:304`), which no other code reads.
    - **Option A stands for the desktop.** The rail foot keeps both controls (`NavRail.svelte:183-224`), and the collapse control stays.
  - **4b: the tab ships theme and language only.** `web.voice.browser_choice` moves into a new `.Texts to add` table in the voice design's § Texts (`chat.adoc:262-322`; the row is `:319-321` today), in the format of `shared/plan-overview.adoc:183`, for whichever plan builds dictation. No `web.voice.*` key goes into a pack.
- **Open before the emit (needs the operator's word):**
  - The frame bar also serves the phone's onboarding and `ListenerOffView`, because `canNavigate` is false there too. `onboarding.adoc:41` says "below that width … the phone's bar carries the language and the theme". Under 4a those two pages lose both controls on a phone.
  - Proposal: the onboarding's own phone head, which already carries the brand, carries the same pair, and `onboarding.adoc:41` is rewritten to say so. `ListenerOffView` gets none. Taking it adds `OnboardingView.svelte` and its tests, which PLAN-206 also holds.
- **Settle at outline:** on a desktop the rail and its foot also show on the pairing and revoked pages (`AppShell.svelte:35` always mounts the rail; the foot `NavRail.svelte:178-224` sits outside the `canNavigate` block). Proposal: the pages' own controls show below 768 px only, so no screen has two theme choices.
- **Claims:** 1 (`pm_theme`) holds: `theme.ts:20`, `app.html:20`. 2 moved: `NavRail.svelte:187,195-211`, `BottomBar.svelte:196-273`; `+layout.svelte:210,286-290` holds. 3 still contradicted: no `MachineSettingsView`; `/settings/machine` maps to `?tab=setup` at `routes.ts:762-765` (`:762` "browser arrives with PLAN-85"). 4 (`pm_locale`) holds: `i18n/index.ts:8`. 5 and 6 gone (#588). 7 holds (`RevokedView.svelte:37,42,64`). 8 holds (`+layout.svelte:247-257`, `layout.test.ts:105`).
- **D1, rebuilt under 4a** (no longer deleted):
  - **Controls:** `PairingView.svelte` and `RevokedView.svelte` get the theme choice (as `RadioGroup`, amendment 008) and the language choice, applied at once. Texts: the existing `web.frame.theme.{label,light,dark,system}` and `web.frame.toggle_language(.title)`. The handler is `chooseTheme` at `+layout.svelte:286-290`, state at `:210`; the outline picks a shared store or prop. Extracted components may not be named `LanguageChoice` (taken by `components/LanguageChoice.svelte`). `NavRail.svelte` stays untouched unless the outline reuses an extracted control (one more file shared with PLAN-205 and PLAN-209).
  - **Tests that change:** `BottomBar.test.ts:80-93` (asserts the sheet controls at `:87-91`): invert so the sheet shows neither; `renderBar` loses its props (`:30-34`). `mobile.spec.js:158-162` (sheet): invert. `mobile.spec.js:228-244` (`frame-language-toggle`/`frame-theme-dark` at `:240-241`, bar visible at `:238-239`): rewrite so the pairing page's own controls show at 390 px and no bottom bar shows. `pairing.spec.js`: dark and German chosen on the pairing page survive pairing and a reload.
  - **Tests that stay:** no other test names `sheet-*`, `frame-*` or `sheet-group-frame`. Unchanged desktop rail-foot asserts: `onboarding.spec.js:52`, `brand-s12-screenshots.spec.js:299` (`language-toggle`), `chrome.spec.js:262-284` (phone bar).
  - **Dropped from D1:** the Done-when "the rail has no theme and no language control" (option A); the `helpers/contrast.js` bullet (#588); the rail-foot bear move of 2026-11-06.
  - **Design lines that change:** `web-app/README.adoc:160` (the sheet carries none and points to *This browser*); `README.adoc:432` rewritten (controls in the rail foot, the tab *This browser*, and the pairing and revoked pages; drop "with this browser's dictation"; drop "A browser before pairing has no rail", false on a desktop today, `AppShell.svelte:35`); `theme-readability.adoc:20` ("in the More sheet on a phone"); `entry.adoc` § `#pairing` `:14-54` and § `#revoked` `:56-105` (add the controls); `onboarding.adoc:41` per the open point. Unchanged: `README.adoc:154,195`.
- **D2, the tab `browser`:** add `browser` to `SETTINGS_TABS` (`routes.ts:99`; `routes.test.ts:302` asserts five tabs and changes); add to `TAB_KEYS` (`SettingsView.svelte:51`); in `replaceLegacyAddress` (`routes.ts:762-765`) map `/settings/browser` to `?tab=browser`; `runtime.ts:1779` needs no change. Texts: `web.settings.tab.browser` and `web.settings.browser.*` in `settings.{en,de}.properties` (tabs at `:116-121`). Design: `machine-settings.adoc:60` gets the sixth tab; `:78` stays. Done-when: `README.adoc:160,432,493` match the tab as built, `:493` names theme and language only (4b); `theme-readability.adoc:20` names no More sheet.
- **D3 lines** (none fixed): `RevokedInfo` `runtime.ts:66-71` (no channel); wire filter `client.ts:5217-5235` (`:5227`); `resolveReason` `RevokedView.svelte:23-76`, invented keys `:45-65`, casts `:37,42`, `days: 30` `:64`, still `$:`; `RevokedView.test.ts` invented keys at `:64,80,95,111,126,153,168,184`; the `entry.adoc` reason table `:78-101`; `shellGone` `+layout.svelte:257` with `layout.test.ts:105`; held-figure retry still unbounded (`holdFigure` `+layout.svelte:314-318`, `heldFigure.ts:30-44`); reconnect `start()` `runtime.ts:370-373`, not idempotent; `pair` `client.ts:3121-3130` now sends `code.trim()`, the exact-8 check `CodeField.svelte:98-102`; the `data:image/webp` scan `MascotFigure.test.ts:90-103` still skips a missing build dir.
- **Amendment 2026-11-28 (PLAN-03 residue) holds:** `SettingsView.test.ts:18`, `SettingsView.scenarios.test.ts:21,125` still pass "36 roles"; fixture `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`.
- **Expected Surface — add:** `pm-web-app/src/lib/shell/AppShell.svelte`, `pm-web-app/src/lib/views/PairingView.svelte`, `PairingView.test.ts`, `pm-web-e2e/tests/pairing.spec.js`, `pm-api/src/main/resources/messages/common.{en,de}.properties`, `doc/design/web-app/theme-readability.adoc`, `doc/design/web-app/chat.adoc`; only if extracted, the new control components and tests; conditional on the open point, `doc/design/web-app/onboarding.adoc` and `pm-web-app/src/lib/views/OnboardingView.svelte`. **Write-Boundary trim** (unchanged by this plan): `NavRail.svelte`, `theme.ts`, `i18n/index.ts`, `workspace.spec.js`, `theme-readability.spec.js`, `helpers/contrast.js`, `BrowserSettingsView.*`. **Drop** `brand-s12-screenshots.spec.js`.
- **Overlaps** (shared code files at `ae80c281`): **PLAN-209: 6** (`BottomBar.svelte`(+test), `runtime.ts`(+test), `mobile.spec.js`, `chrome.spec.js`; 7 with `NavRail.svelte` if extracted) — **blocks**: PLAN-209 rewrites `BottomBar.svelte:126-186,431-451`, this plan removes `:196-273` on top. PLAN-208: 4. PLAN-205: 3 (4 with `NavRail`). PLAN-211: 3. PLAN-203: 2. PLAN-207: 1. PLAN-206: 0 (2–3 under the open point). PLAN-202, 192, 220: 0. Unsplit PLAN-72: 5 (blocks).
- **Emit verdict: hold.** It emits after PLAN-209 has merged (order 205 → 209 → 85), once the phone onboarding/listener-off point is settled. Its other gates are met. Ports stay `20850`/`20851`.
- `chrome.spec.js:31`: not this plan's work (`landings/PLAN-179.md`).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-85-web-theme-in-browser-settings.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

- OBSERVED: `pm-web-app/src/routes/+layout.svelte` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/shell/NavRail.svelte` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/shell/AppShell.svelte` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/shell/ThemeChoice.svelte` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `pm-web-app/src/lib/shell/LocaleSwitch.svelte` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `pm-web-app/src/lib/theme.ts` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/i18n/index.ts` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/PairingView.svelte` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/RevokedView.svelte` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte` — present at HEAD 1cc0e10e (tab host; owned by PLAN-60 / PLAN-45)
- OBSERVED: `pm-web-app/src/lib/views/BrowserSettingsView.svelte` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `pm-web-app/src/lib/views/BrowserSettingsView.test.ts` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `pm-web-app/src/lib/routes.ts` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/pairing.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/chrome.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/mobile.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/workspace.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/theme-readability.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/helpers/contrast.js` — present at HEAD 1cc0e10e
- OBSERVED: `doc/design/web-app/README.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/design/web-app/entry.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/design/web-app/theme-readability.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/settings.en.properties` — present at HEAD 1cc0e10e
- OBSERVED: `pm-api/src/main/resources/messages/settings.de.properties` — present at HEAD 1cc0e10e

## Operator Decisions 2026-11-10 (Amendment)

Recorded in the epic's decision log (AskUserQuestion, 2026-11-10). They settle the open points above and supersede any text here that differs.

- **Placement (option A):** the AGREED README stands: theme and language stay in the rail foot (desktop) and the More sheet (phone). This plan is reduced to: (1) the "This browser" tab `?tab=browser` of the one settings view (theme and language as `RadioGroup`, applied at once, stored under `pm_theme`/`pm_locale`, the sentence "Kept in this browser. It is not sent to the machine."), and (2) the duplicated language toggle of `BottomBar.svelte` (`:172`, `:215`) goes. Deliverable 1 of the re-grounding amendment (controls off the frame) is dropped; nothing moves to the pairing or revoked pages; `README.adoc`, `entry.adoc` and `theme-readability.adoc` are not changed for placement. The re-grounding's claim 6 (`setTheme` before `page.goto`) is PLAN-70's deliverable 1.
- Expected Surface reduced to outcome A (see the section above).

## Staging Note 2026-11-10

The packages this spec names by placeholder were staged on 2026-11-10: the entry pages are restyled by PLAN-157 (no theme or language control is added there, option A).

## Unparked 2026-11-14 (cleanup, operator)

Emit after `PLAN-60` (tab host), `PLAN-144` (`BottomBar`) and `PLAN-150` (`RadioGroup`). `PLAN-109` is met.
- Option A applies: only the tab and the `BottomBar` duplicate toggle.
- Claim 4 is refuted.
- The Write-Boundary still lists the old pairing/revoked surface; trim it at outline.

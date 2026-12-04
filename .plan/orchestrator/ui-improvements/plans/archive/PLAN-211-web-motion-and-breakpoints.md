# PLAN-211: Motion and Breakpoints

epic: ui-improvements
workstream: WS-02

> Staged plan spec, one shippable unit of work, for the `runbook` lane. It was staged on 2026-11-30 on the operator's handle-open decision of 2026-11-29 (D-2, the UI audit routing, the operator: "1": "N11 `web-motion-and-breakpoints` (UA-085, after PLAN-179)"). Its source is the UI audit `ui-audit-2026-11-29-001`.
> - The audit's findings: UA-085 (MAJOR, borderline after verification), UA-088, the phone-edge part of UA-089, and the theme part of UA-098.
> - It also takes `Toggle`'s missing reduced motion from the Open Defect "PLAN-149 defects" (decided 2026-11-29, D-36: "`Toggle` motion to N11").
> - It applies DQ-08 (the operator, proposal 2), DQ-10 and DQ-13. Their design text is in `components.adoc:483` and `README.adoc:283,432`, written by #640.
> - UA-094 is not taken: there is no toast host (see Dropped at Grounding).
> - Grounded at `origin/main` `0dad9a66`. Line numbers are at `0dad9a66`.
> This spec is SELF-SUFFICIENT.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; predecessors shipped; five deliverables as ruled "one plan" on 2026-11-30 (no split). Ready.
> - The phone-edge rule has ELEVEN sites, not ten: add `onboarding/AutoResultScreen.svelte:180` (orchestrator's default: yes, same one-line rule). Two existing tests pin the 768 query and go red unless updated: `OnboardingView.scenarios.test.ts:2733` (not in the surface) and `PairingView.test.ts:217-218` (a hypothesis line): add both. Refresh anchors: ConsentBox, SettingsView, `screens.css`, PlanView (`:1894`, `:2217`, `:2344`); two spinner sites pass no label (`PairingView:117`, `onboarding/WorkingScreen:20`) and two pass `size="1.5rem"` (`PlanChanges:343`, `PlanView:2344`).
> - Order: PLAN-221 moves the two intent-panel spinners and PLAN-214 touches the `PlanChanges` spinner (D1's list changes if they land first); PLAN-226's duration rule would trip `Toggle.svelte:92-94` (150 ms), so 211 first; its "no literal ms" guard and 226's duration rule are compatible but duplicated.
> - Running overlap: PLAN-216 (`OverviewView:1905`), PLAN-192 (`ChatPanel:319`, which this spec moves to 767px; the new guard refuses any `max-width: 768px` in `src`, so a 192 branch adding one turns the guard red). Whichever lands second merges main.

> **Operator decision 2026-12-03** (handle-open walk, the operator chose to fold): the focus and forced-colours residue is FOLDED IN as the 6th deliverable, before the browser check (the cap of the split guard: nothing more may be folded in): a `@media (forced-colors: active)` block on `WorkflowIcon.svelte` (`:30-40`: `currentColor` background under a mask), the `ActMenu` focus ring off the dimmed element (`ActMenu.svelte:305-312`) with a contrast test, and the ring guard in `tokens.test.ts` also catching `!important` and `outline: none` in `components/`. Add `pm-web-app/src/lib/components/WorkflowIcon.svelte`, its test, `pm-web-app/src/lib/components/ActMenu.svelte` and `pm-web-app/src/lib/tokens.test.ts` (verify the path) to the Expected Surface. Sources: the PLAN-205 entries in `epic.md`.

> **Emit note 2026-12-03** (emit of PLAN-211 after the landings of PLAN-212 #696 and PLAN-216 #695; gates at emit: surface declarative, 0 files shared with the in-flight 192, 204, 213, spec-skills `emit_allowed`, 0 done-when findings; every claim row is `stale: declared_surface_touched`, so re-read each anchor at start, verify-first): `OverviewView.svelte` is rewritten by PLAN-216, its `max-width: 768px` media query is now near `:1848` (was `:1905`), the file is 1876 lines; the Overview's `WorkControlPanel` runs headless (`hideBar`). Running overlap: PLAN-192 adds `ChatPanel` at `:319` (a `max-width: 768px` there turns the new guard red: the second to land merges main).

## Objective

Motion the person asked to reduce still runs, ten parts switch to the phone layout one pixel early, and the first paint can take the wrong canvas:
- **UA-085:** `Spinner` rotates forever (`Spinner.svelte:18`) with no reduced-motion rule. Its label is the English literal `Loading…` (`:3`). DQ-08 (`components.adoc:483`): under reduced motion it stands still and shows its label as visible text, and the label comes from the catalogue. It has 11 call sites outside `routes/dev`, two without a label (`PairingView.svelte:117`, `onboarding/WorkingScreen.svelte:21`).
- **`Toggle` (PLAN-149):** `transition: background-color 150ms ease, border-color 150ms ease` (`Toggle.svelte:92-94`) hard-codes its time. Only the motion tokens fall to `0ms` under reduced motion (`tokens.css:290-293`, DQ-11).
- **UA-088:** `transition: all` in `Button.svelte:98`, `CheckGroup.svelte:140` and `RadioGroup.svelte:187` animates the focus ring, a theme switch and the breakpoint's padding.
- **UA-089 (phone edge):** ten rules switch at `max-width: 768px`, while the frame is a tablet at 768 (`README.adoc:275-279`; the frame's own rules use `767px`, for example `tokens.css:297`). The rules:
- `ChatPanel.svelte:319`, `ConsentBox.svelte:194`, `FindingsReviewModal.svelte:609`, `StepBar.svelte:220`;
- `OverviewView.svelte:1905`, `PairingView.svelte:398`, `SettingsView.svelte:2014`, `SystemView.svelte:1664`;
- `onboarding/screens.css:197`, `styles/choice-screen.css:151`.
- **UA-098 (DQ-10):** the inline theme script (`app.html:16-36`) sets no `color-scheme`, so the canvas before the CSS follows the system. It accepts any stored value as the theme (`:30`), against `README.adoc:432` ("a stored value that names no theme gets" the system).

## Deliverables

1. **The spinner stands still under reduced motion and shows its label (UA-085, DQ-08)**
 - What:
 - `Spinner.svelte` moves to runes. Its `label` is required, with no literal default (`:3`).
 - The rotation runs only under `prefers-reduced-motion: no-preference`. Under `reduce` the ring stands still, and the label, visually hidden today (`:7`), stands beside it as visible text.
 - Sizes the component does not define fall back silently today (`PlanChanges.svelte:343` passes `1.5rem`, which has no `data-size` rule, `:21-44`). Each such size gets its rule, or the call site takes a defined size.
 - The two sites without a label pass a catalogue key that names their wait: `PairingView.svelte:117` and `onboarding/WorkingScreen.svelte:21`. Use an existing key of the screen, or a new key with its row in the screen's texts table.
 - The other nine sites are checked for room for the visible label:
   - `EpicIntentPanel.svelte:118`, `OutlinePanel.svelte:129`, `PlanIntentPanel.svelte:205`;
   - `PlanChanges.svelte:343,406`, `PlanView.svelte:1796,2119,2246`;
   - `StartView.svelte:979`, `routes/+layout.svelte:333`.
   A site that has no room is named in the PR, with the layout change made there.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `Spinner.test.ts`, read with `stylesheetOf` and `blockOf`:
   - the `animation` stands only inside `@media (prefers-reduced-motion: no-preference)`;
   - the `reduce` block makes the label visible (no clip, no 1 px box);
   - the component renders no `Loading…` literal;
   - the label it is given is its accessible name.
   - It fails on a revert (evidence order: `test-first`).
 - `PairingView.test.ts` and the `WorkingScreen` test (or `OnboardingView.test.ts`): the spinner's name is the catalogue text. It fails on a revert (evidence order: `test-first`).
2. **Transitions follow the motion tokens and name their properties (Toggle from PLAN-149, UA-088)**
 - What:
 - `Toggle.svelte:92-94` takes `var(--duration-fast) var(--ease-standard)` for the same two properties.
 - `Button.svelte:98`, `CheckGroup.svelte:140` and `RadioGroup.svelte:187` replace `transition: all` with the properties they animate (`background-color`, `border-color`, `color`, and `box-shadow` only where the ring should ease), on the motion tokens.
 - A new guard, `src/styles/motion-and-breakpoints.test.ts`, scans every `.svelte` style block and `.css` file under `src/` outside `routes/dev`, `lib/dev` and `src/test`:
   - no `transition: all` and no `transition-property: all` is left;
   - the four components' transitions name no literal millisecond time.
   - The population comes from the source, never from a hand list, with a floor of today's file count.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - `motion-and-breakpoints.test.ts`: no file under `src/` declares `transition: all`, and `Toggle`'s transition uses `--duration-fast`. It fails on a revert of any one of the four files (evidence order: `test-first`).
 - `Toggle.test.ts`: `.toggle`'s `transition` reads the motion tokens (read with `ruleOf`). It fails on a revert (evidence order: `test-first`).
3. **The phone edge is the frame's (UA-089, phone-edge part; DQ-13)**
 - What:
 - Each of the ten `max-width: 768px` rules moves to the frame's edge, `max-width: 767px`. The exception is a part that sits inside a column, the side column or a dialog: it switches on its host's width (`@container`, DQ-13, `README.adoc:283`). The rules:
   - `ChatPanel.svelte:319`, `ConsentBox.svelte:194`, `FindingsReviewModal.svelte:609`, `StepBar.svelte:220`;
   - `OverviewView.svelte:1905`, `PairingView.svelte:398`, `SettingsView.svelte:2014`, `SystemView.svelte:1664`;
   - `onboarding/screens.css:197`, `styles/choice-screen.css:151`.
 - The PR lists each site's choice. `ChatPanel` moves to `767px` here, because PLAN-192 moves it into the side column and owns its container rule.
 - **The guard:** `motion-and-breakpoints.test.ts` refuses a viewport query at the frame's edge on the wrong side, in `@media` and in `matchMedia(` strings: `max-width: 768px` or `min-width: 767px`. Its population is derived from the source.
 - The off-scale widths (640, 1023/1024, the script's 1100, the designer's 900 and 639) are not changed here. The designer's are PLAN-210's.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when: `motion-and-breakpoints.test.ts` finds no `max-width: 768px` and no `min-width: 767px` under `src/`, and its scan reads at least today's style sources. It fails on a revert of any one of the ten sites (evidence order: `test-first`).
4. **The theme before the first paint (UA-098, DQ-10)**
 - What:
 - `app.html`'s inline script (`:16-36`) accepts only `light` and `dark` as a stored choice. Anything else, `system` included, follows `prefers-color-scheme`.
 - It sets `document.documentElement.style.colorScheme` with `dataset.theme`.
 - Its comment (`:8-15`) says so instead of "any stored value other than `system` is the theme itself".
 - The daemon hashes the served entry's inline script itself (`plan-marshall-mcp` `StaticWebApp.java:140-185`), so no hash is renewed by hand. The `csp.test.ts` rules (no static `style` attribute, `:37`) still hold.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:javascript-security, pm-dev-frontend:jest-testing
 - Done when:
 - `theme.test.ts`, the executed-script cases (`:110-…`):
   - a stored `high-contrast` gives the system's theme;
   - `light` and `dark` set both `dataset.theme` and `style.colorScheme`.
   - The "keeps no list of the choices" assertion (`:98`) gives way to its opposite.
   - It fails on a revert (evidence order: `test-first`).
 - `csp.test.ts` stays green at the head (evidence order: `none`, a regression guard that exists).
5. **The browser check under reduced motion and at the edge**
 - What: Playwright MCP, scenarios `running-work` and `onboarding`. The checks:
 - **Reduced motion:** with `browser_emulate_media` `reducedMotion: "reduce"`, each spinner a scenario reaches stands still, and its label shows beside it without overflowing its row:
   - the plan's activity and its token detail;
   - Intent;
   - Changes;
   - the frame's initialising state;
   - pairing;
   - the onboarding's working step.
   `browser_evaluate` shows `getComputedStyle(el).animationName === 'none'` on the ring. A `Toggle` and a `Button` change state with no transition (`transitionDuration` `0s`).
 - **Without the emulation:** the spinner rotates and the label is hidden, as before.
 - **At 768 × 1024 and 767 × 1024:** Overview, Settings, System, pairing and the onboarding's choice screen switch their phone layout together with the frame (rail at 768, bottom bar at 767).
 - **A cold load** with `pm_theme=dark` in a light system paints no light canvas first: a screenshot at `domcontentloaded`, and `document.documentElement.style.colorScheme === 'dark'`.
 - `de` and `en`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript
 - Done when: browser check with the observations above, in `de` and `en`, dark and light, at 1440 × 900, 768 × 1024, 767 × 1024 and 390 × 844, with the snapshots and screenshots named below (evidence order: `mutation-after`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **The `spinner` guide versus the design.** The guide slows the spinner under reduced motion (`spinner`, `motion`). The operator's DQ-08 stops it and shows the label (`components.adoc:483`): the design wins.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-web-app verify`;
- `PM_MOCK_WEB_PORT=22110 PM_WEB_PORT=22111 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22110`, app port `22111` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22110`), then the app (`PM_MOCK_WEB_PORT=22110 ./pm-web-app/start.sh -p 22111`).
2. Pair afresh each session (`POST http://127.0.0.1:22110/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim: `Spinner`'s `label` becomes required, and no default is kept for old callers. No new token: the motion tokens of `tokens.css:65-66` and `:290-293`.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's own style source and `app.html`, as the existing guards do, is allowed.
- **Keep the change minimal:**
- Change the files of the Expected Surface, each in the rule or line named.
- These stay untouched:
  - the focus rules of `Toggle` and `Button` (PLAN-205's);
  - `SegmentedControl`'s hard-coded time (UA-091, PLAN-72's);
  - the off-scale widths;
  - the designer's widths (PLAN-210's);
  - `ChatPanel` beyond its one query (PLAN-192's).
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

- OBSERVED: `Spinner` rotates with no reduced-motion rule, and its default label is the literal `Loading…` — read at `pm-web-app/src/lib/components/Spinner.svelte:2-8,18`; the test pins the literal at `Spinner.test.ts:16`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Spinner.svelte:3 label default 'Loading…', :18 animation spin 0.8s with no reduced-motion rule (none in the file or base.css); Spinner.test.ts:16 pins aria-label 'Loading…'.
- OBSERVED: the eleven non-dev call sites, two without a label, one with an undefined size — read at `EpicIntentPanel.svelte:118`, `OutlinePanel.svelte:129`, `PlanIntentPanel.svelte:205`, `PlanChanges.svelte:343,406`, `PlanView.svelte:1796,2119,2246`, `PairingView.svelte:117`, `StartView.svelte:979`, `onboarding/WorkingScreen.svelte:21`, `routes/+layout.svelte:333`
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: Non-dev Spinner sites are twelve not eleven (the claim's own list has 12; plus dev page :587). Two without label (PairingView:117, WorkingScreen:21) is right; undefined 1.5rem size occurs twice (PlanChanges:343, PlanView:2246), not once. (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- OBSERVED: the design asks for a still ring with a visible catalogue label — read at `doc/design/web-app/components.adoc:29,483`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components.adoc:29 motion tokens fall to 0ms under reduced motion; :483 Spinner stands still and shows its label as visible text.
- OBSERVED: `Toggle` hard-codes 150 ms; the motion tokens fall to `0ms` under reduced motion — read at `pm-web-app/src/lib/components/Toggle.svelte:92-94`, `pm-web-app/src/styles/tokens.css:65-66,290-293`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Toggle.svelte:92-94 transition 150ms ease hard-coded; tokens.css:65-66 --duration-fast/base and :290-294 fall to 0ms under prefers-reduced-motion.
- OBSERVED: `transition: all` in three components — read at `Button.svelte:98`, `CheckGroup.svelte:140`, `RadioGroup.svelte:187`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: transition: all at Button.svelte:98, CheckGroup.svelte:140, RadioGroup.svelte:187 and nowhere else in pm-web-app/src.
- OBSERVED: ten rules switch at `max-width: 768px`; the frame's rules use `767px` — read at the ten sites of Deliverable 3 and `tokens.css:297`, `AppShell.svelte:78`, `NavRail.svelte:518`; the design at `doc/design/web-app/README.adoc:275-283`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: max-width:768px in ChatPanel:319, ConsentBox:194, FindingsReviewModal:622, StepBar:220, OverviewView:1905, PairingView:398, SettingsView:2014, SystemView:1664, screens.css:197, choice-screen.css:151 (ten); frame uses 767px (tokens.css:297, AppShell:78, NavRail:518); README.adoc:275-283.
- OBSERVED: the inline theme script takes any stored value and sets no `color-scheme` — read at `pm-web-app/src/app.html:8-36`; its tests at `pm-web-app/src/lib/theme.test.ts:89-108,110-…`; the design at `README.adoc:432`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: app.html:16-36 reads pm_theme and sets dataset.theme to any stored value other than system, no color-scheme set; theme.test.ts:89-106 and :108 ff.; README.adoc:432 describes the stored value naming no theme.
- OBSERVED: the daemon computes the inline script's CSP hash from the served document — read at `plan-marshall-mcp` `pm-mcp-server/src/main/java/de/planmarshall/mcp/server/web/StaticWebApp.java:140-185`, `WebRequestHandler.java:53-61` (sibling checkout)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Sibling plan-marshall-mcp StaticWebApp.java:143-189 extractInlineScriptHash/extractScriptHash/sha256Hash hash the served index; WebRequestHandler.java:58-63 builds the CSP script-src with that hash.
- OBSERVED: `browser_emulate_media` takes `reducedMotion` — read in `@playwright/mcp` README:950-958 (local npx cache)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Playwright MCP README.md:950-955 lists browser_emulate_media with reducedMotion.
- HYPOTHESIS: every one of the eleven sites has room for the visible label — confirm in the browser; a site without room gets its layout change, named in the PR
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs a browser run per site (twelve non-dev Spinner call sites); not decidable from source.
- HYPOTHESIS: none of the ten `768px` parts besides `ChatPanel` sits in a column, the side column or a dialog in a way that needs `@container` — confirm per site at the start; `FindingsReviewModal` is a dialog and the likeliest exception
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Per-site layout judgement (column, side column, dialog) at the start; FindingsReviewModal.svelte:622 is the dialog case; ChatPanel.svelte:319 is the stated exception; a design decision.

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 1 is refuted in its counts: the non-dev `Spinner` sites are twelve, not eleven (the claim's own list names twelve; the dev page `:587` is the thirteenth and is out of scope). Two without a label (`PairingView:117`, `WorkingScreen:21`) is right; the undefined `1.5rem` size occurs twice (`PlanChanges:343`, `PlanView:2246`), not once. The deliverable covers all twelve and both sizes.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/components/Spinner.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/Spinner.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/Toggle.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/Toggle.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/Button.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/CheckGroup.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/RadioGroup.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/ChatPanel.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/ConsentBox.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/FindingsReviewModal.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/StepBar.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/PairingView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/SystemView.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.css` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/WorkingScreen.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/styles/choice-screen.css` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/styles/motion-and-breakpoints.test.ts` — absent at `0dad9a66`; created by this plan
- OBSERVED: `pm-web-app/src/app.html` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/theme.test.ts` — present at `0dad9a66`
- HYPOTHESIS: `pm-web-app/src/lib/views/PairingView.test.ts`, `pm-web-app/src/lib/views/OnboardingView.test.ts` — present at `0dad9a66`; for the two labels
- HYPOTHESIS: `pm-api/src/main/resources/messages/{pairing,onboarding}.{en,de}.properties` and their texts tables — present at `0dad9a66`; only if no existing key names the wait
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanChanges.svelte` — present at `0dad9a66`; only if its `1.5rem` size is moved to a defined one

## Dependencies and Sequencing

- **Depends on:** PLAN-179 (running, #644). It changes `FindingsReviewModal.svelte` and the intent panels, three of which hold spinners, and it owns the e2e reds this plan's e2e run needs as a baseline.
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-205 (launched): 4, `Toggle.svelte`, `Toggle.test.ts`, `Button.svelte` and `SettingsView.svelte`. Each side changes a different rule. Running after PLAN-205 is recommended.
- PLAN-206 (staged): 3, `ConsentBox.svelte`, `screens.css` and `WorkingScreen.svelte`.
- PLAN-85 (staged, waits): 3, `app.html`, `PairingView.svelte` and `SettingsView.svelte`.
- PLAN-179: 1, `FindingsReviewModal.svelte`, plus the spinner sites in the intent panels only if a site needs room.
- PLAN-192 (staged): 1, `ChatPanel.svelte`.
- PLAN-193 (parked): 1, `ChatPanel.svelte`.
- PLAN-210 (staged with this one): 0.
- **Watch W-16** (`/plans/{id}` scrolls sideways at 390 px): PLAN-205's browser walk measures it. If it is routed here, it is added as an amendment at the emit, not now.

## Dropped at Grounding

- UA-094 (the toast's four seconds ignore focus and hover): not taken. `Toast` has no host: `Toast.svelte` is imported only by `routes/dev/components/+page.svelte` (search of `pm-web-app/src` at `0dad9a66`). DQ-09 sends the pause to whichever plan builds the first toast host.
- UA-086 (the plan's smooth scroll): not dropped. It is PLAN-208's deliverable 4.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **One plan, as written** (question 9). UA-089's off-scale widths (640, 1023/1024, and the script's 1100) are not taken here: they go to N14, the deferred UI audit plans.
- PLAN-179 has landed (#644, `788039b6`); of this plan's dependencies only PLAN-205 remains.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-211-web-motion-and-breakpoints.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

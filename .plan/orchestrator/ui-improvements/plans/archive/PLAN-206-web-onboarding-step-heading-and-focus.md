# PLAN-206: The Onboarding Names Each Step from the Catalogue and Moves the Focus to It (UA-015, UA-072, UA-075, UA-079)

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's word ("do all 4"), from the UI audit `ui-audit-2026-11-29-001`. Its findings: UA-015 (MAJOR, rendered), UA-072 (MAJOR, rendered), UA-075 (filed MAJOR, MINOR after verification) and UA-079 (MINOR). Grounded at `origin/main` `2951b25a`; `pm-web-app`, `doc/design`, the message packs and `pm-mock-runtime` are unchanged since `1bda9a3a`, the tree the audit read.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `2951b25a`.

## Objective

The machine onboarding has four defects. The audit saw only step 1 rendered; this plan walks every step.
- **UA-015:** pressing a step's act by keyboard swaps the screen and leaves the focus on `<body>`. The new step is never announced. `ScreenHost.svelte:13-25` draws the screen with no focus handling. The design rule is that the focus never falls to the page (`navigation.adoc:259`).
- **UA-072:** each step's heading comes from the runtime first:
  - 17 screens draw `view.field('summary') || $t(…)`, and the consent screen draws `view.field('summary') ?? $t('common.consent.yes')`, so the runtime's English ASCII summary wins over the catalogue title;
  - a German operator reads "Choose your languages" over a German screen;
  - the terminal does it right: catalogue title first (`StateDialogue.java:572-591`), and the design says the same for one state (`onboarding.adoc:210`).
- **UA-075:** the summary and token screens put two-child rows into the three-column `completed-row` grid (`screens.css:89-98`). The value is squeezed into the `8rem` column, and the `1fr` column stays empty.
- **UA-079:** at 320 px, the automatic result's four-column table overflows the card, and the page scrolls sideways.

## Deliverables

1. **The focus moves to the new step's heading (UA-015)**
 - What:
   - **When the focus moves:** `ScreenHost` moves the focus after `tick()` when the state's id changes:
     - to the new screen's first heading: the `<h1>`, or `ConsentBox`'s `<h2>` on a consent screen (`ConsentBox.svelte:36`);
     - the heading carries `tabindex="-1"`, set by the shared heading of Deliverable 2 or by the host;
     - a screen without a heading falls back to its card.
   - **When it does not move:**
     - on the first render after a page load;
     - on a refresh of the same state (a stream update, a refusal);
     - so it keys on the state's id (`OnboardingView.svelte:56`), never on the screen component, because two consent states in a row share one.
   - The refusal line (`OnboardingView.svelte:344-351`, `role="alert"`) stays as it is.
   - One sentence in `onboarding.adoc` states the rule for every step.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `OnboardingView.scenarios.test.ts`: activating a link that moves to the next state leaves `document.activeElement` on the new screen's heading. This holds for at least the guided step, a consent step and a working step. It fails on a revert (evidence order: `test-first`).
   - `OnboardingView.scenarios.test.ts`: a refresh of the same state, and the first render, leave the focus where it was. It fails on a revert (evidence order: `test-first`).
   - `onboarding.adoc` states the focus rule (evidence order: `none`).
2. **The heading is the catalogue's, and the runtime's summary stands under it (UA-072)**
 - What:
   - **The rule** is the terminal's (`StateDialogue.java:572-591`):
     - the heading is `onboard.<state id without the leading "onboard.">.title`, formatted with the state's facts (the catalogue's block of state titles, `onboarding.en.properties:391-432`, 84 `.title` keys in `en` and in `de`);
     - where that key is missing, or a placeholder stays unfilled, it falls back to the screen's own key as today;
     - the summary is never the heading.
   - **The summary** stands as a sentence under the heading, and is not printed when it repeats the heading. This is `HarnessNoneScreen.svelte:15-17,28-40` and `onboarding.adoc:210`, made general.
   - **One helper** carries the rule: a field of the screen context (`screens.ts:68-106`, built in `OnboardingView.svelte:280-298`) or one shared heading component, chosen at outline. Each screen calls it instead of `view.field('summary') || …`:
     - `AutoResultScreen.svelte:76`, `DefaultsScreen.svelte:221`, `HarnessAddScreen.svelte:16`, `HarnessBlockedScreen.svelte:13`, `HarnessChooseScreen.svelte:16`, `HarnessConfirmScreen.svelte:16`
     - `LanguageScreen.svelte:23`, `ModelsScreen.svelte:36`, `ProbeFailedScreen.svelte:25`, `ProvidersScreen.svelte:13`, `ProvidersFailedScreen.svelte:35`, `RolesReview.svelte:436`
     - `StatusScreen.svelte:16`, `StoreScreen.svelte:32`, `SummaryScreen.svelte:22`, `TokensScreen.svelte:23`, `WorkingScreen.svelte:17`
     - `ConsentScreen.svelte:31`
   - **`TokensScreen`** today falls back to `onboard.harness.choose.title`. Its states have their own titles (`onboarding.en.properties:395-397`).
   - **The consent screen** takes the catalogue title. Whether its summary stands under it is decided at outline by what the terminal prints for a consent frame. `ConsentBox`'s API stays as it is unless that needs it; if it does, `ConsentBox.svelte` joins the surface, named in the PR.
   - Existing heading assertions that change are updated to the catalogue's title, each named in the PR. They are at `OnboardingView.test.ts:37,103,133,161` and `OnboardingView.scenarios.test.ts:275,465,1149,1188,1526,1621,1640,1722`, and in `pm-web-e2e/tests/onboarding.spec.js:74-215`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - `OnboardingView.scenarios.test.ts`, run in `de` over the registered screens, one case per screen above:
     - a state whose `summary` is English shows the German catalogue title as its heading, for example "Wähle deine Sprachen" for `language.choose`;
     - the summary stands under it.
     - The expected texts are literal catalogue texts.
     - It fails on a revert (evidence order: `test-first`).
   - `OnboardingView.scenarios.test.ts`: a summary equal to the title is printed once, and a title whose placeholder the facts do not fill falls back to the screen's own key. It fails on a revert (evidence order: `test-first`).
3. **Rows and the result table fit their width, and the walk of every step (UA-075, UA-079)**
 - What:
   - **Rows:** `screens.css:89-98` gains a two-column modifier for rows with a name and a value. `SummaryScreen.svelte:26-30` and `TokensScreen.svelte:28-32` use it. `CompletedScreen.svelte:24-32` keeps its three columns (check, name, value).
   - **The result table:** below `768px`, `AutoResultScreen.svelte:79-111` becomes a list of rows, each a labelled pair, as `README.adoc:276` asks. It is usable at `320px` without horizontal scrolling (`README.adoc:279`). Its styles live in `screens.css:163-181`; the labels come from the table's own catalogue keys (`onboard.auto.result.*`).
   - **The walk:** every screen the mock's `onboarding` scenario reaches:
     - the guided path from `onboard.mode` through `onboard.completed`, and the automatic path;
     - states that no link reaches (the three `harness.tokens-*`, `harness.probe-failed`, `providers.failed`) through `POST /mock/goto/<state>` and a reload.
     - The PR lists the states walked.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `OnboardingView.scenarios.test.ts`:
     - the rows of the summary and token screens carry the two-column modifier, and its rule in `screens.css` has two columns (read with `ruleOf`);
     - the completed card's rows do not carry it.
     - It fails on a revert (evidence order: `test-first`).
   - `OnboardingView.scenarios.test.ts`: `screens.css` carries the phone block that lays the result table out as labelled rows, and each cell of a rendered result carries its column's label. It fails on a revert (evidence order: `test-first`).
   - Browser check (Playwright MCP), against the `onboarding` scenario, over EVERY step reached as above:
     - each step is activated by keyboard;
     - after each step, `browser_evaluate` shows `document.activeElement` is the new heading;
     - in `de`, every heading is German;
     - at 320 × 844 the automatic result has no horizontal page scroll.
     - Check in `de` and `en`, dark and light, at 1440 × 900 and 390 × 844, plus 320 × 844 for the result and the summary (evidence order: `mutation-after`).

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
  - `PM_MOCK_WEB_PORT=22060 PM_WEB_PORT=22061 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
  - the full `./mvnw verify`;
  - `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
  - Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22060`, app port `22061` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
  1. Start the mock (`./pm-mock-runtime/start.sh --scenario onboarding --web-port 22060`), then the app (`PM_MOCK_WEB_PORT=22060 ./pm-web-app/start.sh -p 22061`).
  2. Pair afresh each session (`POST http://127.0.0.1:22060/mock/pairing`, then `<app>/pair#code=<CODE>`).
  3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
  4. Stop the app and the mock afterwards.

  Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. No new catalogue key: the state titles already exist in `en` and `de`.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
  - Change `ScreenHost.svelte`, `OnboardingView.svelte`, `screens.ts`, the 18 screens of Deliverable 2, `screens.css`, `OnboardingView.test.ts`, `OnboardingView.scenarios.test.ts` and `onboarding.adoc`.
  - These stay untouched:
    - `HarnessNoneScreen.svelte`, already right;
    - `ProjectOnboardingView.svelte`, which PLAN-193 and PLAN-137 hold;
    - `navigation.adoc`;
    - the mock.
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

- OBSERVED: `ScreenHost` draws the screen and moves no focus — read at `pm-web-app/src/lib/views/onboarding/ScreenHost.svelte:13-25`; hosted at `pm-web-app/src/lib/views/OnboardingView.svelte:353`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ScreenHost.svelte:13-25 renders Screen or MissingScreen, no focus code; hosted at OnboardingView.svelte:353
- OBSERVED: the screen context and `field` come from the view, keyed by `stateId` — read at `OnboardingView.svelte:56,173-176,280-298`, `screens.ts:68-106`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OnboardingView.svelte:56 stateId, 173-176 stringField, 280-298 view context (field: stringField); screens.ts:68-106 OnboardingScreenContext
- OBSERVED: 17 screens take the summary before the catalogue for their `<h1>` — read at `AutoResultScreen.svelte:76`, `DefaultsScreen.svelte:221`, `HarnessAddScreen.svelte:16`, `HarnessBlockedScreen.svelte:13`, `HarnessChooseScreen.svelte:16`, `HarnessConfirmScreen.svelte:16`, `LanguageScreen.svelte:23`, `ModelsScreen.svelte:36`, `ProbeFailedScreen.svelte:25`, `ProvidersScreen.svelte:13`, `ProvidersFailedScreen.svelte:35`, `RolesReview.svelte:436`, `StatusScreen.svelte:16`, `StoreScreen.svelte:32`, `SummaryScreen.svelte:22`, `TokensScreen.svelte:23`, `WorkingScreen.svelte:17`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: All 17 cited lines hold view.field('summary') || $t(...) inside the h1 (AutoResult:76 ... WorkingScreen:17; SummaryScreen:22)
- OBSERVED: the consent screen does the same through `ConsentBox`'s `<h2>` — read at `ConsentScreen.svelte:31`, `pm-web-app/src/lib/components/ConsentBox.svelte:36`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ConsentScreen.svelte:31 title={view.field('summary') ?? $t('common.consent.yes')}; ConsentBox.svelte:36 <h2 class=consent-box__title>{title}</h2>
- OBSERVED: `HarnessNoneScreen` already puts the catalogue heading first and the summary under it — read at `HarnessNoneScreen.svelte:15-17,28-40`; the design states it for that state — read at `doc/design/web-app/onboarding.adoc:210`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: HarnessNoneScreen.svelte:28-40 h1 is $t('onboard.harness.none.title'), summary in a <p> beneath; onboarding.adoc:210 states it
- OBSERVED: the terminal takes `onboard.<state>.title` with the facts first and the summary only as a fallback — read at `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java:572-591,689-706`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StateDialogue.java:572-593 titleOf: catalogue key .title with facts first, summary only as fallback, then untitled; 689-706 normalise/prefix
- OBSERVED: the catalogue carries a title per state in `en` and `de` (84 `.title` keys each) — read at `pm-api/src/main/resources/messages/onboarding.en.properties:391-432`, `onboarding.de.properties:19,56`; `hasMessage` exists — read at `pm-web-app/src/lib/i18n/index.ts:872-881`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 84 onboard.*.title keys in each of onboarding.en/de.properties (en 391-432 block; de:19 language.choose, :56 harness.blocked); i18n/index.ts:872 hasMessage exists
- OBSERVED: the mock's states carry English summaries — read at `pm-mock-runtime/src/main/resources/scenarios/onboarding.json` (for example `language.choose` "Choose your languages"); `POST /mock/goto/<state>` exists — read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:8723-8724`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: onboarding.json:301 language.choose summary 'Choose your languages'; MockRuntimeEngine.java:8769-8770 POST /mock/goto/<state> (drifted from 8723-8724)
- OBSERVED: `completed-row` is `auto 8rem 1fr`, and the summary and token rows have two children — read at `onboarding/screens.css:89-98`, `SummaryScreen.svelte:26-30`, `TokensScreen.svelte:28-32`, `CompletedScreen.svelte:24-32`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: screens.css:89-98 .completed-row grid-template-columns: auto 8rem 1fr; SummaryScreen:26-30 and TokensScreen:28-32 rows have two spans; CompletedScreen:24-32 has three
- OBSERVED: the automatic result is a four-column table with no phone rule — read at `AutoResultScreen.svelte:79-111`, `screens.css:163-181`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: AutoResultScreen.svelte:79-112 four-column result-table; screens.css:163-181 table rules; its only @media (max-width: 768px) at 197 has no result-table rule
- OBSERVED: on the phone a table becomes labelled rows, the layout is usable down to 320 px, and the focus never falls to the page — read at `doc/design/web-app/README.adoc:276,279`, `navigation.adoc:258-259`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: README.adoc:280 phone table becomes labelled rows and :285 usable down to 320px (drifted from 276,279); navigation.adoc:258-259 focus never falls to the page
- OBSERVED: e2e and unit tests assert English headings — read at `pm-web-e2e/tests/onboarding.spec.js:74,86,93,99,120,180,215`, `OnboardingView.test.ts:37,103,133,161`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: onboarding.spec.js:74,86,93,99,120,180,215 getByRole heading with English names; OnboardingView.test.ts:37,103,133,161 h1 text assertions
- HYPOTHESIS: each state's facts carry the parameters its title names (`{name}` for `harness.blocked`, `{count}` for `harness.confirm`) — confirm/refute per state at outline; where not, the screen's own key stands
  - verdict: contradicted | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: yes | evidence: Mock facts do not carry them: onboarding.json:844-860 harness.blocked facts have harness (no name); :1111-1125 harness.confirm facts have default (no count). Real-engine facts not checked here (spec re-scoped: Re-Grounding 2026-11-30 cleanup)
- HYPOTHESIS: the app shows a state reached by `/mock/goto` after a reload — confirm before the walk; a state that cannot be reached is listed in the landing message, never skipped silently
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs a browser run: whether a state set by /mock/goto is shown after reload
- HYPOTHESIS: the consent screen needs no change to `ConsentBox`'s API — confirm at outline
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: A design decision at outline; ConsentBox.svelte takes a title prop and draws an h2 today

## Re-Grounding 2026-11-30 (cleanup, at `46c6977d`)

- Claim 12 is refuted for the mock: its facts do not carry the values the claim names. `onboarding.json:844-860` `harness.blocked` facts have `harness` and no name; `:1111-1125` `harness.confirm` facts have `default` and no count. A heading or test that reads those facts from the mock finds nothing; either the scenario gains the fact in this plan's own scenario change (named in the deliverable), or the test asserts the fall-back heading. The real engine's facts were not checked and stay a HYPOTHESIS to settle at outline.

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/onboarding/ScreenHost.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/DefaultsScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessAddScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessBlockedScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessConfirmScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/LanguageScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ModelsScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProbeFailedScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProvidersScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ProvidersFailedScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/StatusScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/StoreScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/SummaryScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/TokensScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/WorkingScreen.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.css` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts` — present at `2951b25a`
- OBSERVED: `doc/design/web-app/onboarding.adoc` — present at `2951b25a`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/StateHeading.svelte` — absent at `2951b25a`; created only if the outline chooses a shared heading component over a context helper
- HYPOTHESIS: `pm-web-e2e/tests/onboarding.spec.js` — present at `2951b25a`; changed only if a heading it names in `en` changes

## Dependencies and Sequencing

- **Depends on:** nothing open. The design change of the UI-audit decisions (in flight, #640) touches no line of `onboarding.adoc`.
- **Overlaps:** 0 code files with the running PLAN-179 and PLAN-190, the staged PLAN-192, PLAN-85, PLAN-205 and PLAN-207, and the parked PLAN-193 and PLAN-137. `pm-web-e2e/tests/onboarding.spec.js`, only if touched, is also in PLAN-85's surface.
- **Runs before:** the audit's N3 (onboarding choices and forms), which the routing places after it.

## Amendment 2026-11-29 (handle-open, on the operator's decisions)

Written before the emit, against `origin/main` `5b56c508`. Re-read each line it cites at the plan's start (verify-first): an item already fixed on `main` is dropped and named in the landing report, never re-done.

- **D0 (new, before deliverable 1).**
  - (a) **PLAN-182 L3-1 (MAJOR, untested):** `adoptRecordedLocaleBeforeStep` (`pm-web-app/src/lib/i18n/index.ts:689-690`, bound `ADOPTION_BOUND_MS` `:723`), which the record step calls (`stores/runtime.ts:2019`), gets a test that fails when the bound is lost. Done when: `i18n/index.test.ts` (new) fails on a revert of the bound (evidence order: `test-first`).
  - (b) **PLAN-182 L3-2 (MAJOR, untested):** the Change round trip is tested for `language` only; add `harness` (consent → reconfigure), `store` and `back` in `OnboardingView.scenarios.test.ts`, and the `harness` path in `pm-web-e2e/tests/onboarding.spec.js`. Done when: each fails on a revert of its branch (evidence order: `test-first`). The Java side (`OnboardingScenarioTest.java`) only if the web tests cannot reach the mock's branch; say so in the PR.
  - (c) **The PLAN-64 residue** (`landings/PLAN-64.md` L3-2..L3-7, the fold rule of 2026-11-18): `WorkingScreen.svelte:41` labels every link "Continue without the advice"; `AutoResultScreen.svelte:27` keys; `ConsentScreen.svelte:22` "No" takes `links[0]`; `OnboardingView.svelte:127` `goBack()` on `history.length`; `StatusScreen.svelte:43` a token title with no field; `MissingScreen.svelte:26` the literal prompt. Fix what is still on `main`; one test per fix, failing on a revert (evidence order: `test-first`).
  - Persona: plan-marshall:persona-implementer
  - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
  - Surface added: `pm-web-app/src/lib/i18n/index.test.ts` (new), `pm-web-app/src/lib/views/onboarding/MissingScreen.svelte`, `pm-web-e2e/tests/onboarding.spec.js` (now changed, no longer a hypothesis).
  - The aspect vocabulary after `change:`/`reconfigure:` is an engine question (`briefs/engine-contract-questions.md`, question 2): use the catalogue's spelling and report a mismatch, never invent one.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-206-web-onboarding-step-heading-and-focus.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

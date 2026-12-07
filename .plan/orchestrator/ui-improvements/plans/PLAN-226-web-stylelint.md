# PLAN-226: Web: stylelint for the Token Rules

epic: ui-improvements
workstream: WS-03

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-30 on PLAN-72's re-grounding: the operator chose option 1, "Split into three, and approve `postcss-html` as the stylelint companion". This plan is part 2 of the split proposed in `plans/PLAN-72-web-token-cleanup-lint.md` § Re-Grounding 2026-11-30 (at `ae80c281`).
> - Its sources:
>   - VD-S-08 (`doc/claude_review/visual-design/plan.adoc`) and the operator's decision for stylelint (`doc/design/web-app/README.adoc:47,52`);
>   - the UI audit `ui-audit-2026-11-29-001`, UA-093 and UA-091 (DQ-12);
>   - PLAN-72's Amendments of 2026-11-29;
>   - `landings/PLAN-70.md` L3-1..L3-3 (question 25).
> - Grounded at `origin/main` `90f915ef`. Line numbers are at `90f915ef`. Several of them change when PLAN-72 lands first; re-read them then.
> This spec is SELF-SUFFICIENT.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; all five deliverables open; it waits for PLAN-72 (its old-name and dot-token rules fail the current tree) AND PLAN-211 (`Toggle.svelte:92-94` 150 ms fails the duration rule); so the whole tooling lane trails 209, 85, 72. `postcss-html` is operator-approved (2026-11-30). Not mergeable with PLAN-72 (9 deliverables, a new-dependency plan inside a 50-file sweep).
> - Refresh: D3 `NodeNarrative.svelte:353` (was `:323`), `CleanupView:844` (`:817`), `PlanView:2835` (`:2730`); `SegmentedControl:122-124` and `OverviewView:1428` hold. D4 `ProjectExplorerView` still allowlisted (`tokens.test.ts:50`), `readSvelteControlMetadata :1021`, `collectStyleRules :1073`, `templateStyle.ts rulesOf :41`, `ruleOf :75`; PLAN-205 shifted `tokens.test.ts` by +80 to +100. D5 `theme-readability.adoc#verification-matrix :192-193`. Fallbacks: 59 in 21 files (spec says 62). `PairingQr.svelte:85,99` (and an SVG `fill` at `:62` stylelint does not read).
> - Option: D4 is test hygiene without a stylelint dependency and could be peeled off as its own plan (it shares `tokens.test.ts` with 72 and 207). The old-name and dot-token rules exist twice (vitest in 72, stylelint here): both stay. Shares `PlanView.svelte` with the running PLAN-192 and `OverviewView.svelte` with PLAN-216.

> **Operator decision 2026-12-03** (handle-open walk, design choice 5 of 5): PLAN-226 carries UA-091 (fallbacks, 59 places in 21 files) as part of its scan gaps; UA-090 (font weights) is accepted as left and is not carried here. Order: after PLAN-72.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-04:** PLAN-211 (#708) landed: the dependency on it and `Toggle.svelte:92-94` is satisfied; the "duplicated guard" note names `motion-and-breakpoints.test.ts` (`SegmentedControl` is still its own); the three `tokens.test.ts` allowlist rows PLAN-207 (#710) removed are gone; its UA-091 carrier stands.

> **Landing note 2026-12-05:** PLAN-221 (#722 `ba3b8b66`) landed: `PlanView.svelte` line shifts about −2 to 0 before `:560`, +24 to +27 across `:560-2470`, +40 after the Intent block (UpLink sites `1947/2114/2126`→`1971/2140/2152`); the Prettier fold re-indented the file (review diffs with `-w`). `PlanView:2835` and `:2730` (lines 18, 100, 216) are `:2985`; drop 221 from the "1 each" overlap (line 267); `NodeNarrative.svelte:353` holds.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claims 5, 6, 7 contradicted, all re-scoped). **Not ready: trails PLAN-72**, which trails the 209 chain (the old-token names and 26 aliases are still in the tree, so the old-name and dot-token rules fail today). Facts that bind over the body:
>
> - **D3 shrinks from 5 to 4 transitions:** `OverviewView.svelte` lost its transition (#695) and `Toggle.svelte` its literal (PLAN-211 #708). Present: `SegmentedControl.svelte:122-124`, `NodeNarrative.svelte:353`, `CleanupView.svelte:844`, `PlanView.svelte:2994`.
> - `var(--x, literal)` fallbacks are about 49 single-line occurrences in 19 files (18 non-test plus `Compose.test.ts`), not 62 in 21; multi-line ones are not counted.
> - `ALLOWLISTED_Z_INDEX_FILES` (`tokens.test.ts:46-49`) has TWO entries, not six: `ProjectExplorerView` (declares no z-index) and `SideColumn.svelte` (`:85` is `var(--layer-menu)`, a token); both stale, and the planned "every entry still declares a numeric z-index" test would empty the map. Open question: should the allowlist map disappear entirely? `SideColumn.svelte` is missing from the narrative's z-index remedy (the entry comes out of `tokens.test.ts`).
> - Anchors: `tokens.test.ts` `walkFiles :332`, raw-colour scan `:794`, `readSvelteControlMetadata :1075`, `collectStyleRules :1127`, `isBorderlessDeclaration :1190`, `collectBorderDeclarations :1204`; `theme-readability.adoc` verification-matrix `:193`, audit-allowlist `:180`. PLAN-211 landed; `postcss-html` approved.

> **Landing note 2026-12-07 (PLAN-72 landed, #759 `bea1a3db`; `landings/PLAN-72.md`):** the gate "after PLAN-72" is met. The 26 aliases and the 179 old-name uses are gone, so the old-name and dot-token rules of this plan no longer fail the tree. `tokens.test.ts` shifted by about +150 lines and now holds `OLD_TOKEN_NAMES` (`:163-190`, the 26 names, test at `:938-966`) and a dot-token `color:` scan (`:968-1018`, the dot set derived from `STATE_DOTS` minus the `TEXT_PAIRS` foregrounds on `--color-bg-surface`): both vitest rules stay beside the stylelint ones, as the cleanup of 2026-12-03 said. The pair `--color-attention-text` on `--color-bg-surface` stands in `TEXT_PAIRS` (`:241`). `theme-readability.adoc` lost its "Old Token Names as Aliases" section and `README.adoc:391` is one sentence; re-read D5's anchors there. Re-read every `tokens.test.ts` anchor of the body (`walkFiles`, the raw-colour scan, `readSvelteControlMetadata`, `collectStyleRules`, `isBorderlessDeclaration`, `collectBorderDeclarations`) at emit. PLAN-72's minors that sit on this surface stay in its landing record: the dot-token scan has no positive control (`:970-981`), and the mutation of the spec did not isolate the new pair; this plan's D4 may pick them up only on the operator's word.

## Objective

The operator's decision (`README.adoc:52`) says: "The token rules — no raw colour literal and no old token name in a view or a component — are enforced with stylelint in the Maven build." Today no stylelint exists (`package.json:32-56`). The token rules live as regex scans in `tokens.test.ts` (`:792-833`). UA-093 found what those scans miss:
- named colours;
- `color-mix()` and `oklch()`;
- old names;
- a dot token used as text (UA-084 slipped through that gap);
- durations.

stylelint cannot read a `.svelte` style block without a custom syntax. That syntax is `postcss-html`, which the operator approved on 2026-11-30.

The plan also carries:
- the five hard-coded transition times of UA-091 that no plan owns;
- the stale z-index allowlist entry (`tokens.test.ts:49`: `ProjectExplorerView` declares no numeric `z-index`);
- the PLAN-70 scanner minors:
  - the false negatives of the bordered-control scan;
  - a fourth rule reader, `collectStyleRules` (`tokens.test.ts:993-1017`), beside `src/test/templateStyle.ts`;
  - the duplicate tokens read and contrast pair in `views/theme.test.ts:232-248`.

## Deliverables

1. **stylelint with `postcss-html` in the Maven build**
 - What:
 - Add the two approved devDependencies `stylelint` and `postcss-html` (see Standing Constraints).
 - One flat ESM config, `pm-web-app/stylelint.config.js` (`export default`):
   - an `overrides` entry gives `**/*.svelte` the `customSyntax: 'postcss-html'`;
   - `ignoreFiles` holds `src/styles/tokens.css`, the one file that defines the literals (`theme-readability.adoc#audit-allowlist`);
   - `reportDescriptionlessDisables` and `reportNeedlessDisables` are on.
 - **Scripts:**
   - `package.json` `lint` becomes `eslint . && stylelint "src/**/*.{css,svelte}" && node scripts/vocabulary-lint.mjs`;
   - a `lint:style` script is added;
   - `quality` keeps running `lint`.
   - The Maven execution `npm-lint` (`pom.xml:91-98`, phase `verify`, `run lint`) then runs stylelint without a POM change.
 - **`PairingQr.svelte`'s two style literals** (`:85` `#ffffff`, `:99` `#0f172a`): each gets a `stylelint-disable-next-line` with its reason (the QR card stays white in every theme, `theme-readability.adoc#audit-allowlist`). UA-096's `#0f172a` is not otherwise changed here.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:lint-config, pm-dev-frontend:css, pm-dev-frontend-cui:cui-javascript-project
 - Done when:
 - `./mvnw -pl pm-web-app verify` runs stylelint in `npm-lint`, and its log shows it.
 - With one `color: #fff;` added to a view's style block, the same build fails at `npm-lint`; the run is named in the PR, then reverted (evidence order: `mutation-after`).
 - `npm ci` in the build installs the two packages from the committed `package-lock.json` (evidence order: `none`).
2. **The token rules, each proven by a fixture**
 - What:
 - **The rules** (the config, built-in stylelint rules only):
   - **raw hex:** `color-no-hex`;
   - **named colours:** `color-named: 'never'`;
   - **colour constructors and mixes with a literal:** `function-disallowed-list` for `rgb`, `rgba`, `hsl`, `hsla`, `hwb`, `lab`, `lch`, `oklab`, `oklch` and `color`. `color-mix()` stays allowed with token arguments, and a literal inside it is caught by the hex, named-colour and constructor rules;
   - **old token names:** `declaration-property-value-disallowed-list` over every property, custom properties included, with the 26 v1 names as a literal list (the expectation of VD-S-08, as PLAN-72's `OLD_TOKEN_NAMES`);
   - **a dot token used as text:** the same rule for `color` with `var(--color-attention)` and `var(--color-neutral)`;
   - **durations:** the same rule for `transition`, `transition-duration` and `transition-delay`. It refuses a literal time other than `0s` or `0ms`.
 - **The test:** `src/styles/stylelint.test.ts` (new, `// @vitest-environment node`) runs stylelint's Node API with the repository config on inline fixtures (`code` plus `codeFilename`, both a `.svelte` and a `.css` name). Fixtures are inline strings, never files under `src/`, because `tokens.test.ts`'s scans walk every `.svelte` and `.css` file there (`walkFiles` `:330-341`).
   - Each rule has one positive fixture, asserting the rule name and the line.
   - Negative fixtures:
     - `color: var(--color-attention-text)`;
     - `background: var(--color-attention)`;
     - `color-mix(in srgb, var(--color-brand) 20%, transparent)`;
     - `currentColor`;
     - `transition: none`;
     - `transition: background-color var(--duration-fast) var(--ease-standard)`;
     - a described `stylelint-disable-next-line`.
   - A disable without a description is a finding.
 - **The vitest scans stay** (decision): the raw-colour scan (`tokens.test.ts:792-833`) also reads markup (an SVG `fill="#…"`), which stylelint does not read. PLAN-72's dot-token scan derives its population from `STATE_DOTS` and `TEXT_PAIRS`, while the stylelint list is named in the config. stylelint is the edit-time rule for style blocks; the scans stay as the derived guard.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:lint-config, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - `stylelint.test.ts`: each positive fixture is a finding of its rule at its line, and each negative fixture is none. It fails before the config holds the rule, and it fails on a revert of any one rule (evidence order: `test-first`).
 - The tree lints clean: `npm run lint` exits 0 at the head with every rule active (evidence order: `none`).
3. **Transitions on the motion tokens (UA-091, transition part)**
 - What:
 - These five rules take `var(--duration-fast) var(--ease-standard)` for the properties they animate:
   - `SegmentedControl.svelte:122-124` (150 ms, reserved for this plan by PLAN-211);
   - `NodeNarrative.svelte:323` (`0.15s ease`);
   - `CleanupView.svelte:817` (`0.15s`);
   - `OverviewView.svelte:1428` (`0.15s ease`);
   - `PlanView.svelte:2730` (`0.15s ease`).
 - `Toggle.svelte:92-94` is PLAN-211's.
 - The `animation` cycle lengths of looping marks are **named as left** (not motion-scale transitions): `Button.svelte:182`, `ChatTurn.svelte:446`, `MascotFigure.svelte:119`, `Skeleton.svelte:91`, `Spinner.svelte:18`, `WaitingMark.svelte:95-115`, `ReportsView.svelte:1470`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - `stylelint.test.ts` lints the five files as they stand and finds no duration finding. It fails at the branch base and on a revert of any one of the five (evidence order: `test-first`).
4. **`tokens.test.ts` and `theme.test.ts`: the stale z-index entry and the PLAN-70 scanner minors**
 - What:
 - **The stale entry:**
   - `ProjectExplorerView.svelte` leaves `ALLOWLISTED_Z_INDEX_FILES` (`:49`).
   - A new test requires every allowlisted file to still declare at least one numeric `z-index`, read with the scan's own regex (`:882`), so an entry cannot outlive its cause.
 - **One rule reader (L3-2):**
   - `collectStyleRules` (`:993-1017`) goes.
   - `src/test/templateStyle.ts` gains the one exported reader of every rule of a stylesheet, flattening `@media` and `@supports`, beside `rulesOf` and `ruleOf` (`:41,75`). The bordered-control scan uses it.
 - **The class reader (L3-1):** `readSvelteControlMetadata` (`:941-991`):
   - reads the string-literal class names inside `class={…}`;
   - keeps a class value that holds the other quote;
   - never matches `data-class=`. Today `\bclass` matches it (`:977`).
 - **The scan's population (L3-1):**
   - The bordered-control scan (`:1076-1108`) walks `src/lib` and `src/routes`. It also reads the `.css` files of `src/styles` other than `tokens.css`, with raw `input`, `select` and `textarea` as the tags: `base.css`.
   - It counts logical border sides (`border-inline[-start|-end]`, `border-block[-start|-end]`, with and without `-color`) in `collectBorderDeclarations` and `isBorderlessDeclaration` (`:1055-1074`).
 - **`views/theme.test.ts` (L3-3):**
   - the per-theme re-read of `tokens.css` (`:234-237`) goes, and the `beforeAll` read (`:189`) is reused;
   - the contrast loop (`:239-248`) goes, because it repeats `TEXT_PAIRS`'s `--color-text-primary` on `--color-bg-surface` (`tokens.test.ts:207-215`, `SURFACES`);
   - the computed-token assertion (`:230`) stays.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:jest-testing, pm-dev-frontend:css
 - Done when:
 - `tokens.test.ts`: the new allowlist test fails with the `ProjectExplorerView` entry restored (evidence order: `test-first`).
 - `tokens.test.ts` cases with inline sources:
   - `<input class={on ? 'field-a' : 'field-b'}>` yields both classes;
   - `<input class="x 'y'">` yields `x` and `'y'`;
   - `<input data-class="z">` yields no `z`;
   - `border-inline-start: 1px solid var(--color-border)` is a collected declaration;
   - the scan's file list holds a file of `src/routes` and `src/styles/base.css`.
   - Each fails on a revert of its fix (evidence order: `test-first`).
 - The reader of `templateStyle.ts` has a test (in `src/test/`) with a rule inside `@media` and one inside `@supports`. `tokens.test.ts` declares no CSS rule reader of its own; a search finds no `function collectStyleRules` (evidence order: `test-first`).
 - `views/theme.test.ts` reads `tokens.css` once and calls no `contrastRatio`. The pair stays in `TEXT_PAIRS` (evidence order: `none`).
5. **The design text names the lint**
 - What:
 - `doc/design/web-app/theme-readability.adoc` § Automated Verification Matrix (`:195-…`) gains the stylelint tier:
   - the config file;
   - the rules of deliverable 2;
   - where it runs (`npm run lint`, Maven phase `verify`);
   - the described per-line disable as the only exception path.
 - The bullet about the theme test (`:206`, as PLAN-72 leaves it) no longer claims a contrast read.
 - `README.adoc:52` stays as written: it is the decision.
 - Persona: plan-marshall:persona-documenter
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Done when:
 - The section names `stylelint.config.js`, and the theme-test bullet names no contrast read; a revert removes both. It passes `pm-documents:ref-asciidoc` `validate` and `verify-links`. Under the runbook lane, `pm-documents:ref-documentation` `docs review` runs clean in place of `trace.py` (evidence order: `none`).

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
- `PM_MOCK_WEB_PORT=22260 PM_WEB_PORT=22261 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22260`, app port `22261` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** The only rendered change is a transition time: 150 ms becomes `--duration-fast` (120 ms, 0 ms under reduced motion) at five rules. A snapshot cannot show it. The stylelint fixtures and the lint of the tree are the evidence.
- **Exactly two new dependencies, both approved by the operator:**
  - `stylelint` (VD-S-08; the operator's decision of 2026-10-25, `doc/design/web-app/README.adoc:47,52`);
  - `postcss-html` (the operator, 2026-11-30: "the operator chose option 1, 'Split into three, and approve `postcss-html` as the stylelint companion'").
  - No other package: no shared config (`stylelint-config-standard`, `stylelint-config-html`, `stylelint-config-recommended`), no plugin, no formatter.
  - Pin them as the repository pins its devDependencies: a caret range in `package.json` `devDependencies` (`:32-56`) and the exact resolved versions in `package-lock.json`, which the build installs with `npm ci` (`pom.xml:66`). Take the latest stable release of each at install time that supports `engines.node` `>=22.17` (`package.json:8`). Name both versions in the PR body and the landing report.
  - If a rule cannot be written with the built-in rules (HYPOTHESIS below), stop and ask the operator: a plugin is a further dependency.
- **Web standards** of `CLAUDE.md`: ES modules only, so the config is `stylelint.config.js` with `export default`, never `.stylelintrc.*` or CommonJS. Also: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. No new token.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's style source and `tokens.css`, as the existing scans do, is allowed.
- **Keep the change minimal:**
- Change the files of the Expected Surface, each in the rule or function named.
- Named as left, in the landing report with their counts:
  - the `var(--token, literal)` fallbacks of UA-091: 62 in 21 files, 58 of them on `tokens.css` tokens and 8 contradicting the token. Decided: left, because removing them touches 21 files, 12 of them PLAN-72's, beyond this plan's size;
  - the `animation` cycle lengths;
  - the font weights (UA-090: 44 places in 24 files);
  - raw spacing;
  - the vitest scan's skipping of comment-like lines (UA-093).
- These stay untouched:
  - `Toggle`'s transition (PLAN-211's);
  - the focus rules (PLAN-205's);
  - `PairingQr`'s `#0f172a` beyond its disable comment (UA-096).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`). A change needed after that takes the pull request out of the queue first.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch. After merging `main`, run `npm run lint`: a style block another plan added must lint clean.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: the operator's decision for stylelint in the Maven build — read at `doc/design/web-app/README.adoc:47,52`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/design/web-app/README.adoc:47,52
- OBSERVED: no stylelint and no `postcss-html` in the app; `lint` is `eslint . && node scripts/vocabulary-lint.mjs` — read at `pm-web-app/package.json:25,32-56`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: package.json:25 lint script; no stylelint in the tree
- OBSERVED: Maven runs `npm run lint` in `verify` and installs with `npm ci` — read at `pm-web-app/pom.xml:66,91-98`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pom.xml:65,91-97 npm-install and npm-lint
- OBSERVED: the raw-colour scan reads hex, `rgb()` and `hsl()` per line, skips comment-like lines, and walks every `.svelte` and `.css` file under `src/`, `src/test` included — read at `pm-web-app/src/styles/tokens.test.ts:330-341,792-833`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: tokens.test.ts:332,794-834 raw-colour scan
- OBSERVED: no named colour, `color-mix()`, `oklch()`, `rgb()` or `hsl()` in a style block outside `tokens.css`; `PairingQr.svelte` carries `#ffffff` and `#0f172a` in its style block — read by `git grep` and at `pm-web-app/src/lib/components/PairingQr.svelte:85,99`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PairingQr.svelte:85,99 literal colours; ALLOWLISTED_COLOR_LITERAL_FILES tokens.test.ts:38-40
- OBSERVED: the literal transition times — read at `SegmentedControl.svelte:122-124`, `NodeNarrative.svelte:323`, `CleanupView.svelte:817`, `OverviewView.svelte:1428`, `PlanView.svelte:2730`, `Toggle.svelte:92-94` (PLAN-211's); the motion tokens at `tokens.css:65-66`
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: yes | evidence: four literal transitions at HEAD (SegmentedControl.svelte:122-124, NodeNarrative.svelte:353, CleanupView.svelte:844, PlanView.svelte:2994), not five; absorbed by the Re-grounding 2026-12-06 note (D3 shrinks from 5 to 4)
- OBSERVED: 62 `var(--x, literal)` fallbacks in 21 files, none a colour — read by `git grep` under `pm-web-app/src`
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: yes | evidence: 48 single-line var(--x, literal) fallbacks in 19 files at HEAD, not 62 in 21; absorbed by the Re-grounding 2026-12-06 note (about 49 in 19)
- OBSERVED: the z-index allowlist names `ProjectExplorerView.svelte`, which declares no numeric `z-index`; the other five entries each declare one — read at `tokens.test.ts:44-51`, the regex at `:882`
  - verdict: contradicted | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: yes | evidence: ALLOWLISTED_Z_INDEX_FILES has 2 entries (tokens.test.ts:46-49), not six; absorbed by the Re-grounding 2026-12-06 two-entry bullet
- OBSERVED: `readSvelteControlMetadata` (`:941-991`, `\bclass` at `:977`), `collectStyleRules` (`:993-1017`), the border helpers (`:1055-1074`), and the scan walking `src/lib` only (`:1076-1108`) — read at `tokens.test.ts`; the readers `rulesOf` and `ruleOf` — read at `pm-web-app/src/test/templateStyle.ts:41,75`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: tokens.test.ts:1075,1127,1190,1204,1216; templateStyle.ts:41,75 (the line anchors are stale)
- OBSERVED: `views/theme.test.ts` reads `tokens.css` in `beforeAll` (`:189`) and again in the per-theme loop (`:205`, `:234-237`), and its contrast loop (`:239-248`) repeats a `TEXT_PAIRS` pair — read at `pm-web-app/src/lib/views/theme.test.ts`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: theme.test.ts:189,230,234-249
- HYPOTHESIS: the built-in rules `color-no-hex`, `color-named`, `function-disallowed-list`, `declaration-property-value-disallowed-list` and the config options `customSyntax` (in `overrides`), `reportDescriptionlessDisables` and `reportNeedlessDisables` cover every rule of deliverable 2 without a plugin, and `color-named: 'never'` leaves `transparent` and `currentColor` alone — confirm with the fixtures; if a rule needs a plugin, stop and ask
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: stylelint is not installed; a hypothesis about built-in rules
- HYPOTHESIS: `postcss-html` parses every `.svelte` file of the tree, including Svelte expression attributes such as `style={…}` (`ActMenu.svelte:194`) — confirm with the first tree lint; a file it cannot parse is reported in the PR, never ignored
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: postcss-html parsing of Svelte cannot be settled by reading
- HYPOTHESIS: stylelint's Node API runs under vitest's node environment — confirm in deliverable 2; if not, the test runs the CLI with `execFileSync` on temporary files under `target/`, as `vocabularyLint.test.ts:320-…` does
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: vite.config.ts:163 jsdom is global; a node-environment run is a run result
- HYPOTHESIS: the widened bordered-control scan finds no violation in `src/routes` or `base.css` — confirm at deliverable 4; a finding is fixed with `--control-border` in that rule and named in the PR
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: no input, select or textarea under pm-web-app/src/routes

## Expected Surface

- OBSERVED: `pm-web-app/package.json` — present at `90f915ef`
- OBSERVED: `pm-web-app/package-lock.json` — present at `90f915ef`
- OBSERVED: `pm-web-app/stylelint.config.js` — absent at `90f915ef`; created by this plan
- OBSERVED: `pm-web-app/src/styles/stylelint.test.ts` — absent at `90f915ef`; created by this plan
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/test/templateStyle.ts` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/views/theme.test.ts` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/components/PairingQr.svelte` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/components/SegmentedControl.svelte` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/components/NodeNarrative.svelte` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/views/CleanupView.svelte` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte` — present at `90f915ef`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at `90f915ef`
- OBSERVED: `doc/design/web-app/theme-readability.adoc` — present at `90f915ef`
- HYPOTHESIS: `pm-web-app/src/test/templateStyle.test.ts` — new, the home of the reader's test (or beside `src/test/colourMetrics.test.ts`)
- HYPOTHESIS: `pm-web-app/src/styles/base.css` — only if the widened scan finds a violation there
- HYPOTHESIS: `pm-web-app/pom.xml` — expected unchanged: `npm-lint` already runs `npm run lint`

## Dependencies and Sequencing

- Depends on: PLAN-72, PLAN-211
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged):
  - PLAN-72 (re-scoped, "old tokens out"). The old-name and dot-token rules fail the lint while the old names or the ten UA-084 uses stand, and both plans share `tokens.test.ts`, `theme-readability.adoc` and four of the five transition files.
  - PLAN-211 through PLAN-72, which waits for it: `Toggle.svelte:92-94` fails the duration rule until PLAN-211 lands.
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-72: 5 (`tokens.test.ts`, `SegmentedControl.svelte`, `CleanupView.svelte`, `OverviewView.svelte`, `PlanView.svelte`). They are sequenced, not concurrent.
- PLAN-205: 3 (`tokens.test.ts`, `SegmentedControl.svelte`, `PlanView.svelte`).
- PLAN-208: 2 (`NodeNarrative.svelte`, `PlanView.svelte`).
- PLAN-207 and PLAN-223: 1 each (`tokens.test.ts`). Both edit `ALLOWLISTED_Z_INDEX_FILES` (`:46-48`); the new allowlist test also guards their entries.
- PLAN-203: 1 (`CleanupView.svelte`).
- PLAN-211 and PLAN-216: 1 each (`OverviewView.svelte`).
- PLAN-192, 209 and 221: 1 each (`PlanView.svelte`).
- PLAN-85: 0 code files (it names `theme-readability.adoc` in its text).
- PLAN-202, 204, 206, 210, 212-215, 217-219, 222, 224 and PLAN-227: 0.
- **Adjacent to:**
  - PLAN-227: its `vocabulary-lint.mjs` is run by the same `lint` script. Neither edits the other's files.
  - PLAN-211's `motion-and-breakpoints.test.ts` guards four components' transitions; this plan's rule guards every style block.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-226-web-stylelint.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

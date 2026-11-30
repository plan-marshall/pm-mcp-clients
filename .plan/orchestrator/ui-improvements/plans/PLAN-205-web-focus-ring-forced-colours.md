# PLAN-205: The Focus Stays Visible in Forced Colours (UA-013, UA-014, UA-017, UA-023, the ActMenu half of PLAN-149)

epic: ui-improvements
workstream: WS-02

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's word ("do all 4"), from the UI audit `ui-audit-2026-11-29-001`. Its findings: UA-013 (MAJOR), UA-014 (MAJOR, borderline after verification), UA-017 (MINOR) and UA-023 (MAJOR, reasoned). It also takes the `ActMenu` half of the Open Defects `PLAN-149 defects` and `RowMenu focus ring` (decided 2026-11-15, proposal 1). It applies the operator's DQ-05 decision. Grounded at `origin/main` `2951b25a`; `pm-web-app` is unchanged since `1bda9a3a`, the tree the audit read.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `2951b25a`.

## Objective

The app draws its focus ring as `outline: none` plus `box-shadow: var(--focus-ring)`. Forced colours (Windows High Contrast) drop the box-shadow, so a keyboard user there sees no focus anywhere.
- **UA-013:** the pattern stands in `base.css:79-86` and in 16 component and view rules. The six fields already do it right (`CodeField.svelte:190`: `outline: 2px solid transparent` beside the ring).
- **UA-014:** the theme radios of the More sheet and of the pre-pairing frame are clipped to 1 px with no focus rule (`BottomBar.svelte:356-366`). The rail's own rule (`NavRail.svelte:514-516`) draws only the box-shadow.
- **UA-017, three parts:**
  - the designer's textarea removes its outline and sits in a wrapper with `overflow: hidden`, so its ring is clipped;
  - the button-like controls draw the ring on `:focus`, so a mouse click rings them;
  - `ActMenu` draws a second ring style on its entries, doubled with the first.
- **UA-023:** `Icon` paints through `mask-image` on `background-color: currentColor`. Forced colours replace that background, so an icon-only control (⋯, copy) draws nothing.
- **The test gap:** the field guard (`Field.test.ts:117-124`) accepts a rule that removes the outline whenever it draws the ring, which is exactly this defect. Nothing outside the fields checks it.

The DQ-05 decision (epic.md 2026-11-29): a transparent outline beside every ring, and `:focus-visible` for button-like controls. The design sentence belongs to the design change of the UI-audit decisions (in flight, #640, `README.adoc:279`); this plan does not edit it.

## Deliverables

1. **Every ring keeps a transparent outline, and button-like controls ring on keyboard focus only (UA-013, the button half of UA-017, the test gap)**
 - What:
   - Every rule that draws `var(--focus-ring)` and removes the outline sets `outline: 2px solid transparent` instead of `outline: none`, as the fields do (`CodeField.svelte:190`). One `outline-offset` value app-wide, chosen at outline: none, as the fields have it, or `2px`, where the ring sits. The rules:
     - `styles/base.css:79-86`
     - `CommandPalette.svelte:531-534`, `Toggle.svelte:107-110`, `ExternalLink.svelte:102-105`, `Link.svelte:152-155`
     - `SegmentedControl.svelte:139-142`, `IconButton.svelte:109-112`, `DataTable.svelte:151-154`, `RowLink.svelte:96-99`
     - `Button.svelte:133-136`, `FilterInput.svelte:142-146`, `PlanChanges.svelte:523-526`, `Dialog.svelte:252-255`
     - `GapStrip.svelte:207-212`, `PlanView.svelte:2243-2246`, `SettingsView.svelte:1718-1721`
   - `Button` (`:133`), `IconButton` (`:109`), `Toggle` (`:107`) and `SegmentedControl` (`:139`) draw the ring on `:focus-visible`, not `:focus`. Fields keep `:focus`, which is right for a text control.
   - **Close the loophole:**
     - `Field.test.ts:117-124` refuses a rule that removes the outline, even beside the ring.
     - `tokens.test.ts` gains, beside its static scans (`:759`), one scan over every `.svelte` style block and `.css` file under `src/` (outside `routes/dev` and `lib/dev`). Every rule that draws `var(--focus-ring)` sets the transparent outline (`TRANSPARENT_OUTLINE`, `src/test/fieldContract.ts:13`), and none removes it (`REMOVED_OUTLINE`, `:7`).
     - The scan derives its population from the source, never from a hand list, and asserts a floor of today's ring rules.
   - The vocabulary lint's baseline shrinks with `--write-baseline` for the `outline: none` findings that go (`scripts/vocabulary-baseline.json`: `base.css`, `CommandPalette`, `GapStrip`, `PlanView`, `SettingsView`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `tokens.test.ts`: the new scan finds at least the 17 ring rules of today, and every one of them sets the transparent outline and removes none. It fails on a revert (evidence order: `test-first`).
   - `Field.test.ts`: the field guard fails a rule that removes the outline even where it draws the ring, which is `FilterInput.svelte:142-146` before the fix. It fails on a revert (evidence order: `test-first`).
   - `Toggle.test.ts:212-213`, `SegmentedControl.test.ts:283-284` and the new scan: `Button`, `IconButton`, `Toggle` and `SegmentedControl` draw the ring on `:focus-visible`, and no `:focus` rule of theirs draws it. It fails on a revert (evidence order: `test-first`).
2. **The clipped and the doubled rings: theme radios, the designer's editor, the act menu (UA-014, the rest of UA-017, the `ActMenu` half of PLAN-149)**
 - What:
   - **Theme radios:**
     - `BottomBar.svelte` gains `.sheet-theme__input:focus-visible + .sheet-theme__option` with the ring and the transparent outline. It serves both the More sheet (`:209-229`) and the frame (`:251-…`).
     - `NavRail.svelte:514-516` gains the transparent outline.
   - **The designer's editor:**
     - `.designer__editor` removes its outline (`ProcessDesigner.svelte:1894`) inside `.designer__editor-wrap { overflow: hidden }` (`:1853`).
     - It gains a `:focus-visible` mark drawn inside the textarea: an inset ring, or an outline with a negative offset. The wrapper cannot clip it, and forced colours keep it.
     - Its `outline: none` goes.
   - **`ActMenu`:**
     - Its entries carry both classes (`ActMenu.svelte:204`). `.act-menu__item:focus` draws the ring on every focus (`:342-346`), and `focusFirst()` focuses the first entry on every open (`:51-55`), so a mouse open rings it. `.row-menu__item:focus-visible` adds a 2 px brand outline (`:353-357`), a second ring style against `components.adoc:347`.
     - After this plan, one focus mark: `.act-menu__item:focus-visible` with `--focus-ring` and the transparent outline.
     - The duplicated `.row-menu__*` rule bodies (`:272-286`, `:293-296`, `:314-328`, `:338-357`, the phone rule `:374-378`) go, so each style is stated once. A class name stays on the markup where a test or a consumer selects by it (`RowMenu.test.ts:353-452` uses `row-menu__list--above`); list which in the PR.
     - The hover rule no longer lights a disabled entry: `.row-menu__item:hover:not(:disabled)` (`:338`) ignores `aria-disabled`.
   - The `ActMenu.test.ts:15-33` "focuses first item" test asserts the focus (a PLAN-149 test-quality finding).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `tokens.test.ts`, the forced-colours section:
     - each theme radio's label rings with the transparent outline on `:focus-visible` of its input, in `BottomBar.svelte` and `NavRail.svelte`;
     - `.designer__editor:focus-visible` draws a mark that is inset or has a negative offset, and `.designer__editor` no longer removes its outline.
     - It fails on a revert (evidence order: `test-first`).
   - `ActMenu.test.ts:512-521` and `RowMenu.test.ts:273-300`:
     - the menu entry's only focus mark is `.act-menu__item:focus-visible` with `--focus-ring` and the transparent outline;
     - no `:focus` rule draws a ring;
     - no hover rule lights an `aria-disabled` entry;
     - the ≥ 3:1 check of `components.adoc:192` is kept, measured on the pair the ring now draws on;
     - `ActMenu.test.ts:15` asserts `document.activeElement` is the first entry.
     - It fails on a revert (evidence order: `test-first`).
3. **Icons in forced colours, and the browser check (UA-023)**
 - What:
   - `Icon.svelte:36-52` gains `@media (forced-colors: active) { .ui-icon { forced-color-adjust: none; } }`. The mask keeps `currentColor`, which carries the forced system colour of its host (ButtonText in a button, LinkText in a link).
   - If the emulated browser shows otherwise, use the audit's explicit system colours (`CanvasText`, `ButtonText` in buttons) and state why in the PR.
   - `BrandMark.svelte:122-131` is the precedent.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
   - `tokens.test.ts`, the forced-colours section: `Icon.svelte` carries the `@media (forced-colors: active)` block with `forced-color-adjust: none` on `.ui-icon`, read with `blockOf` (`src/lib/test/stylesheet.ts:24`) as `BrandMark.test.ts:198-204` does. It fails on a revert (evidence order: `test-first`).
   - Browser check (Playwright MCP), with forced colours emulated (`browser_emulate_media` `forcedColors: "active"`, a core tool of `@playwright/mcp@0.0.83`):
     - **Tab through:**
       - the shell: the rail, the top bar, the rail's theme radios at 1440, and the More sheet's theme radios at 390;
       - a plan: its tabs, the change-size link, the overflow `⋯` and its menu entries opened by keyboard and by mouse;
       - a dialog: the box and its footer;
       - the designer's editor.
     - **At each stop:** `browser_evaluate` shows a non-`none` outline of at least 2 px on `document.activeElement`, and the screenshot shows the mark and the `⋯` icon.
     - **Without forced colours:**
       - the ring looks as before, with no second mark;
       - a mouse open of the act menu draws no ring.
     - Scenarios `running-work` and `designer`.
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
  - `PM_MOCK_WEB_PORT=22050 PM_WEB_PORT=22051 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
  - the full `./mvnw verify`;
  - `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
  - Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22050`, app port `22051` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
  1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22050`), then the app (`PM_MOCK_WEB_PORT=22050 ./pm-web-app/start.sh -p 22051`).
  2. Pair afresh each session (`POST http://127.0.0.1:22050/mock/pairing`, then `<app>/pair#code=<CODE>`).
  3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
  4. Stop the app and the mock afterwards.

  Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. No new token: `--focus-ring` stays the box-shadow of `tokens.css:129`, and the outline stands beside it.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file. Reading a component's own style source, as the existing guards do, is allowed.
- **Keep the change minimal:**
  - Change the files of the Expected Surface, each in its focus rule only. The one exception is `ActMenu.svelte`'s duplicated menu CSS.
  - These stay untouched:
    - the six fields that already carry the outline (`CodeField.svelte:190`, `TextField.svelte:181`, `TextArea.svelte:160`, `SecretField.svelte:250`, `NumberField.svelte:298`, `SelectField.svelte:159`);
    - `Tabs.svelte` (PLAN-179's);
    - `README.adoc:279` (the design change's).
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

- OBSERVED: `base.css` pairs `outline: none` with `box-shadow: var(--focus-ring)` for raw controls — read at `pm-web-app/src/styles/base.css:79-86`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: base.css:79-86 button/input/select/textarea/a :focus-visible { outline: none; box-shadow: var(--focus-ring) }
- OBSERVED: `--focus-ring` is a two-layer box-shadow in every theme block — read at `pm-web-app/src/styles/tokens.css:129,198,239,283`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: tokens.css:129,198,239,283 --focus-ring: 0 0 0 2px bg-surface, 0 0 0 4px brand (box-shadow)
- OBSERVED: 16 more rules pair `outline: none` with the ring — read at `CommandPalette.svelte:532`, `Toggle.svelte:108`, `ExternalLink.svelte:103`, `Link.svelte:153`, `SegmentedControl.svelte:140`, `IconButton.svelte:110`, `DataTable.svelte:152`, `RowLink.svelte:97`, `Button.svelte:134`, `FilterInput.svelte:143`, `PlanChanges.svelte:524`, `ActMenu.svelte:344`, `Dialog.svelte:253`, `GapStrip.svelte:210`, `PlanView.svelte:2244`, `SettingsView.svelte:1719`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: All listed outline: none rules pair with the ring at the cited lines except PlanView.svelte now 2446 (cited 2244); ActMenu.svelte:344 (plus 350 row-menu rule with no ring)
- OBSERVED: six fields already set `outline: 2px solid transparent` — read at `CodeField.svelte:190`, `TextField.svelte:181`, `TextArea.svelte:160`, `SecretField.svelte:250`, `NumberField.svelte:298`, `SelectField.svelte:159`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: outline: 2px solid transparent at CodeField:190, TextField:181, TextArea:160, SecretField:250, NumberField:298, SelectField:159
- OBSERVED: `Button`, `IconButton`, `Toggle`, `SegmentedControl` and `ActMenu` ring on `:focus` — read at `Button.svelte:133`, `IconButton.svelte:109`, `Toggle.svelte:107`, `SegmentedControl.svelte:139`, `ActMenu.svelte:342`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ring on :focus at Button.svelte:133, IconButton:109, Toggle:107, SegmentedControl:139, ActMenu:342
- OBSERVED: the field guard accepts a removed outline when the same rule draws the ring — read at `pm-web-app/src/lib/components/Field.test.ts:117-124` (patterns at `src/test/fieldContract.ts:7,13`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Field.test.ts:117-124 only requires var(--focus-ring) in the same block that removes the outline; REMOVED_OUTLINE/TRANSPARENT_OUTLINE at fieldContract.ts:7,13
- OBSERVED: `tokens.test.ts` has no outline rule at all; the vocabulary lint flags `outline: none` only outside `src/lib/components/` and only as a warning — read at `tokens.test.ts:759-1140`, `scripts/vocabulary-lint.mjs:9-11,141-143`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: tokens.test.ts (1140 lines) has no outline rule (only the --color-mascot-outline token, line 104); vocabulary-lint.mjs:9-11,138-143 skips src/lib/components/ and prints warning: lines
- OBSERVED: the theme radios are clipped with no focus rule in the bottom bar, and the rail's rule has no outline — read at `pm-web-app/src/lib/shell/BottomBar.svelte:213,256,356-366,381-385`, `NavRail.svelte:514-516`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: BottomBar.svelte:213,256 radios, 356-366 clip/overflow hidden, 381-385 checked rule, no focus rule; NavRail.svelte:514-516 :focus-visible + option has box-shadow only
- OBSERVED: the designer's textarea removes its outline inside an `overflow: hidden` wrapper — read at `pm-web-app/src/lib/views/ProcessDesigner.svelte:1849-1855,1889-1901`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ProcessDesigner.svelte:1849-1855 .designer__editor-wrap overflow: hidden; 1889-1901 .designer__editor border none, outline: none (1894)
- OBSERVED: `ActMenu` entries carry both classes, ring on `:focus`, add a 2 px brand outline on `:focus-visible`, and hover ignores `aria-disabled` — read at `ActMenu.svelte:204,334-357`; the tests pin it at `ActMenu.test.ts:512-521` and `RowMenu.test.ts:273-300`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ActMenu.svelte:204 both classes; 342-345 ring on :focus; 354-358 row-menu :focus-visible 2px brand outline; 338-340 hover:not(:disabled) ignores aria-disabled; ActMenu.test.ts:512-521, RowMenu.test.ts:273-300 pin it
- OBSERVED: "focuses first item" asserts no focus — read at `ActMenu.test.ts:15-33`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ActMenu.test.ts:15-33 'renders menu items and focuses first item' asserts only items and text, no focus assertion
- OBSERVED: `Icon` paints `currentColor` through a mask, with no forced-colours rule; only `BrandMark` has one — read at `Icon.svelte:37-52`, `BrandMark.svelte:122-131`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Icon.svelte:37-52 background-color currentColor + mask, no forced-colors rule; only BrandMark.svelte:123 has @media (forced-colors: active)
- OBSERVED: the design asks for `--focus-ring` on every focusable element, menu entries included, at ≥ 3:1 — read at `doc/design/web-app/README.adoc:279`, `components.adoc:192,347`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: components.adoc:192 ring >= 3:1 for every entry, :347 --focus-ring on everything incl. menu entries; README.adoc:285 every interactive element carries --focus-ring (drifted from 279)
- OBSERVED: the pinned Playwright MCP offers `browser_emulate_media` with `forcedColors` as a core tool — read in `@playwright/mcp@0.0.83` README:950-958 (local npx cache; `opencode.json:10`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: @playwright/mcp@0.0.83 README:950-958 browser_emulate_media with forcedColors, under 'Core automation' (889-1152); opencode.json:10 pins 0.0.83
- HYPOTHESIS: with `forced-color-adjust: none`, the icon's `currentColor` takes the forced system colour of its host — confirm/refute in the emulated browser (Deliverable 3); if refuted, use explicit system colours
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs the emulated-browser run (forced-color-adjust: none and currentColor of the mask icon)
- HYPOTHESIS: the `--focus-ring` on an act-menu entry is not clipped by `.act-menu { overflow-y: auto }` (`ActMenu.svelte:264`; padding `--space-1`, 4 px, equals the ring's reach) — confirm in the browser; if clipped, draw it inset as in the designer
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Needs a browser check of whether .act-menu overflow-y: auto clips the 4px ring

## Expected Surface

- OBSERVED: `pm-web-app/src/styles/base.css` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/styles/tokens.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/Field.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/Button.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/IconButton.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/Toggle.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/Toggle.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/SegmentedControl.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/SegmentedControl.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/ActMenu.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/ActMenu.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/RowMenu.test.ts` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/Link.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/ExternalLink.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/RowLink.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/DataTable.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/FilterInput.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/PlanChanges.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/Dialog.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/components/Icon.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/shell/CommandPalette.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/shell/BottomBar.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/shell/NavRail.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/templates/GapStrip.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte` — present at `2951b25a`
- OBSERVED: `pm-web-app/scripts/vocabulary-baseline.json` — present at `2951b25a`

## Dependencies and Sequencing

- **Depends on:** nothing that must land first. The design sentence of DQ-05 belongs to the design change of the UI-audit decisions (in flight, #640, `README.adoc:279`); this plan does not edit that line. The landing message states whether #640 is in `main`.
- **Overlaps** (code files shared; none reaches 5, so none blocks):
  - PLAN-179 (running): 1, `PlanView.svelte`.
  - PLAN-190 (running): 1, `PlanView.svelte`.
  - PLAN-192 (staged): 2, `PlanView.svelte` and `GapStrip.svelte`. Its D4 replaces GapStrip's buttons, so whichever lands second keeps the ring rule on what remains.
  - PLAN-85 (staged): 2, `BottomBar.svelte` and `SettingsView.svelte`.
  - PLAN-72 (parked): 3, `base.css`, `tokens.test.ts` and `vocabulary-baseline.json`.
  - PLAN-207 (staged): 1, `tokens.test.ts`.
  - PLAN-206 (staged): 0.
  - Each edit in a shared view or template is one CSS rule.
- **Runs before:** the audit's N8 (shell rail and bar) and N9 (designer at tablet width), which the routing places after it.

## Amendment 2026-11-29 (handle-open, on the operator's decisions)

Written before the emit, against `origin/main` `5b56c508`. Re-read each line it cites at the plan's start (verify-first): an item already fixed on `main` is dropped and named in the landing report, never re-done.

- **D0 (new, before deliverable 1).**
  - (a) **The stale revision of the settings** (PLAN-60 L3-1, MAJOR; the fold rule of 2026-11-18): `readRevision` is set only at `SettingsView.svelte:624`, `:750`, `:819`; a consent withdrawal (`withdraw`, `:925`) and a token replace never refresh it, so the next write goes out at an old revision and may get a spurious 409. Done when: `SettingsView.test.ts` shows a write after a withdrawal carrying the new revision, failing on a revert (evidence order: `test-first`).
  - (b) **A hover rule that ignores `aria-disabled`** (PLAN-149): `.row-menu__item:hover` styles a disabled item as live (`landings/PLAN-149.md:54`). The hover is suppressed for `[aria-disabled="true"]`, beside this plan's focus-ring work on the same items. Done when: the item test or the stylesheet guard shows it (evidence order: `none` if CSS-only, stated).
  - (c) **The PLAN-164 Changes-tab minors** (the fold rule): F4 the spinner of `PlanChanges.svelte:309-312` gets a test; F5 the header of `pm-web-app/src/lib/utils/outputSafety.ts:1-11` stops overclaiming; F6 `styles/tokens.test.ts:243-251` guards the selected row's `--color-brand-subtle` ground. Done when: F4's and F6's tests fail on a revert (evidence order: `test-first`).
  - Persona: plan-marshall:persona-implementer
  - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
  - Surface added: `pm-web-app/src/lib/views/SettingsView.test.ts`, `pm-web-app/src/lib/components/PlanChanges.svelte`, `PlanChanges.test.ts`, `pm-web-app/src/lib/utils/outputSafety.ts`, `pm-web-app/src/styles/tokens.test.ts` (where not already listed).
- **The browser walk of deliverable 3 also measures `/plans/{id}` at 390 px** (watch W-16: it scrolled horizontally at 498 px before PLAN-55): record the page width; if it still scrolls, report it, do not fix it here.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **Re-read against `788039b6`:** #644 changed `PlanView.svelte` and `vocabulary-baseline.json` (EpicView's `button` entry is gone).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-205-web-focus-ring-forced-colours.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

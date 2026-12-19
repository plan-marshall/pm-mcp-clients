# Landing Analysis: PLAN-6 — Identity marks (tokens, two components, glyph set, style guides)

epic: ui-improvements-2
workstream: WS-03
pr: #886 (merge commit `c3848ec5`, merged 2026-12-18 through the merge queue, 46 files, +2440 −37: 24 glyph SVGs and `identityIcons.ts`, `ProjectMark.svelte` and `EpicMark.svelte` with tests, `tokens.css` and its tests, `identityTokens.test.ts`, the `/dev/components` page, a favicon drawing, one theme-readability case and the design documents)

> Landing record for one shipped plan, analysed 2026-12-18 from the lane's inbox message
> `rb-6-identity-marks-001` (a lead, corroborated below against git, the PR, the review threads and Sonar).
> The message's `landing-check` reads `complete: false` (`total_tokens`, `plugin_version` unknown): the harness-gap defect (Open Defects F, OD 1), a recurrence. `deliverables_done=3` of 4 is by design: D4 was recorded, not built.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — The style guides state the scheme | met by reading | new `components-identity.adoc`; the register in `README.adoc` and `components-tags.adoc`; `git grep -n "kind-project" -- doc/design` has 5 hits and none says the project kind icon stands first; all 77 token rows of `theme-readability.adoc` equal `tokens.css` in both themes (compared by script, 0 mismatches). `asciidoc validate`, `verify-links` and `doc-review` were not run by the leaf. |
| D2 — Two components, tokens, the glyph set | met | all 10 fills and all 120 tone tokens equal the spec tables (re-derived by script from the OKLCH rule, no channel off by more than the allowed step); 24 glyph files equal the spec's 24 names; `ProjectMark` and `EpicMark` only render letters, never derive or propose them; a glyph reaches a tile only through `mark.glyph` and `isIdentityGlyphId`. Test-first holds: `91f06213` holds four test files only and precedes `e95ffafe`. |
| D3 — Browser check | partly | one theme-audit case and the dev-page fixture are in the diff; the captures (light, dark, forced colours, 1440 px) are git-ignored; no kept test renders forced colours, print or 390 px. The lane stopped for the operator's release twice (two heads) as the spec asked. |
| D4 — An open row menu above the following rows | not built by the spec's own clause; closure evidence not in the repository | see L2-1. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the contrast of one pair and the epic tile layout at `c3848ec5`. Git-ignored evidence was neither accepted nor rejected.

- **Dispatch:** one read-only leaf — reason: 46 files, a token table of 130 values and a glyph set.
- **Verdict:** layer 1 (sound, one figure unmeetable, one design gap); layer 2 (built as specified, one pin lost); layer 3 (no defect that blocks; two things PLAN-28 must take). **No major.**

### Layer 1 — Specified

- **L1-1 (minor, checked):** the spec says "at least 4.71:1" for ochre light; `#926e10` on white computes to 4.708 (by hand 4.709, by script 4.708), so the literal figure is unmeetable. The lane made the tests pass by rounding to two decimals (`identityTokens.test.ts:153-174`, `theme-readability.spec.js:1087,1123-1124`), so the effective floor is about 4.705 and the real WCAG floor of 4.5 is never asserted by name. The lane's answer to CodeRabbit is arithmetically right.
- **L1-2 (info):** every letter-and-fill pair clears 4.5:1 in light and dark (lowest light: ochre 4.708; lowest dark: brick 6.620; tones: 6.115 light, 5.682 dark).
- **L1-3 (minor, re-computed by the orchestrator):** the epic's front and back tile are drawn side by side with no gap or ring (`EpicMark.svelte:79-111`), and the contrast between them is far below 3:1: indigo front tone-1 `#293986` against the indigo back `#3f53a3` is 1.47:1 (the leaf: 1.07 to 1.9 across hues and tones); the default (first proposed) tone is barely distinguishable from the project colour, so the two tiles merge into one blob. The spec accepts that dark tones sit close and lean on the letters, but names a "second edge" only for forced colours and print.
- **L1-4, L1-5 (info):** letters on a 20 px tile are 7.2 to 7.6 px and px-based (they do not follow text zoom; the spec fixes 20 px as smallest); the refusal tile is drawn in production too (stricter than the spec).

### Layer 2 — Implemented

- **L2-1 (minor, checked) — D4 and the pin:** the lane re-read the point at head as the provenance clause told it to, wrote the spec's first-row `elementFromPoint` case (`464e659a`, `582cd368`, +51 lines in `work-list.spec.js`), found it passed without any lift, and deleted it (`39896b95`, `b57019ee`). Its reason, that `container-type: inline-size` no longer applies layout containment or a stacking context in current Chromium, matches the current CSS Containment text as the leaf and the orchestrator recall it, but neither could confirm the spec text or the version from here; the lane's first reason ("computed `contain` is none") proves nothing, as the lane itself said in `582cd368`. The 335-test run is in a git-ignored log. Nothing in `main` now pins "an open menu of a first row is not covered": the only `elementFromPoint` test (`row-menu.spec.js:97`) checks the last report row against the phone bottom bar. **Consequence for PLAN-10 L3-1:** it is recorded as "not reproduced in Chromium, evidence not in the repository", no longer as an open major; its leftover D4 here stays in the spec as recorded-not-built. WebKit and Gecko were not observed.
- **L2-2 (minor, checked):** the forced-colours and print tests (`ProjectMark.test.ts:105-119`, `EpicMark.test.ts`) look only for substrings in the stylesheet text; `toContain('color: CanvasText')` is satisfied by the glyph rule; a wrong selector would not fail them.
- **L2-3 (minor, partly not shown by reading):** the contrast and derivation tests read `paletteFor` as the root block overlaid with one theme block (`identityTokens.test.ts:75-76`), so a token missing from the dark block would silently fall back to the light value; the parity test at `tokens.test.ts:370` compares `x?.toLowerCase()` on both sides, so undefined equals undefined; a theme-varying-set test was extended and likely catches it, not confirmed.
- **L2-4 (info):** the lane's argument that the contract lists are literal on purpose holds: fixtures are literal and independent of production, the test derives its own OKLCH tones from the spec rule and can fail, and the one list built from a production constant is pinned to a literal list by the first test. The two mutation tests use gross mutations (`#FFFF00`, `#FFFFFF`): they prove the checker, not the tokens.
- **L2-5, L2-6 (info):** only one of the 24 glyphs is rendered on the dev page, and at 20 px a glyph is 12.4 px with 0.8 px lines; `components.adoc` and `vocabulary.test.ts` are outside the surface and a consequence of the new part (62 to 64 names, 8 to 9 groups); `doc/design/shared/project-explorer.adoc:64` still says "the project's kind mark" (not caught by the spec's grep, not shown as a defect).

### Layer 3 — Correct

- **L3-1 (minor, checked):** `hue`, `tone` and `size` are typed only and flow into inline style strings (`ProjectMark.svelte:68-71`, `EpicMark.svelte:27-34`); a value no list names gives an unresolved variable and a transparent tile, and once PLAN-28 brings the hue from the wire it is untrusted and could break out of the attribute. The glyph is safe: it goes through the `isIdentityGlyphId` whitelist.
- **L3-2 (info):** the marks carry `role="img"` with `aria-label` of the letters and no way to be decorative where the name follows ("CL, image" then the name); the refusal tile's label is "!". Correct to spec; placement belongs to PLAN-28.
- **L3-3 (info):** letters are validated by `Intl.Segmenter` at grapheme granularity (`ProjectMark.svelte:42-43,66`): emoji, ZWJ sequences, combining marks and surrogate pairs are handled by reading; the tests cover `ÄB` and `ABC` only.
- **L3-4 to L3-8 (info):** the stack box is 1.18 × the size with fractional pixel sizes; the colour rule holds (an identity colour is used only as a tile `background-color`); print and forced colours use transparent tiles with 1 px outlines and `print-color-adjust: exact`; the favicon SVG is valid and bakes the light-theme indigo with `Inter` falling back to a system font; the 24 glyphs are valid, on one 24 grid, 1.5 stroke, no script; `$props`, `$derived` and one DEV `$effect` are used correctly; no `{@html}`, no unkeyed `{#each}`, no timer wait.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| No `{@html}`/`innerHTML`; no timer wait; ES modules | conforms | none in the diff. |
| Web skills as constraints | claimed | "skills added: svelte-core-bestpractices, modern-web-guidance"; not checkable. |
| A test must be able to fail | mostly conforms | L2-2 (substring checks), L2-3. |
| Zero Sonar findings on new code | conforms | gate passed, 0 new issues, 0 hotspots, 100.0% new coverage, 0.0% duplication (SonarCloud comment of PR 886). |
| Reviews | conforms | 21 threads of 21 resolved; CodeRabbit reviewed `495eea0` and `4bfbb04`, not the last head `41f56a63` (one review is the rule). |

## Minors kept here (no deliverable)

L1-1 (the ochre 4.708 rounding), L1-4, L1-5, L2-1 (the lost first-row menu pin: no plan takes it; it passes without a lift and cannot go red for the removal the spec asked to mutate), L2-2 to L2-6, L3-2 to L3-8.

## Metrics and Anomalies

- `landing-check`: `complete: false` (`total_tokens`, `plugin_version` unknown; opencode, `deepseek-v4.1-flash/high`): the harness gap, a recurrence.
- Three of four deliverables built, D4 recorded not built; three self-review rounds; the lane asked the operator twice for the merge release (the second because `origin/main` moved and brought production code into the merge head); CodeRabbit and Sourcery quota waits recorded; theme audit and e2e were green at branch head `70b1c58f` and not re-run on the merge head `41f56a63`.

## Routing and Merge Behavior

- 14 checks succeeded, 5 skipped, 1 neutral; Sonar green; merged by the merge queue.

## Reconciliation Actions

- Row `PLAN-6`: `shipped`, `pr=886`, `landing=landings/PLAN-6.md`, `plan_marshall_plan_id=rb-6-identity-marks`; the pair archived.
- **Leftover placed (`corpus append-deliverable`, determinate):** **PLAN-28 D6** the marks check hue, tone and size, a decorative form beside a name, a ring between the epic's two tiles (L3-1, L3-2, L1-3). PLAN-28 waits for core's answer, so D6 waits with it.
- PLAN-10's landing record and the epic's annotation are corrected for L2-1 (L3-1 of PLAN-10 is not reproduced).

## Follow-Ups

- PLAN-11 (colour and German) is no longer held by PLAN-6; its other edges are PLAN-10 and PLAN-13 (both shipped): its admission is read in the emit step. PLAN-28 still waits on core's answer and on PLAN-21.

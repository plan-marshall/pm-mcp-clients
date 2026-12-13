# Landing Analysis: PLAN-226 — web: stylelint for the token rules

epic: ui-improvements
workstream: WS-03
pr: #764 (merge commit `5edb8e9903e4362d5f826198b8c3a0cbf6a78781`, merged 2026-12-08, branch `feature/226-web-stylelint`)

> Landing record for one shipped plan. Runbook lane (sender `rb-226-web-stylelint`, message `-001.md`, created 2026-12-08T01:38:45Z, drained in the round "analyze, land and emit" of 2026-12-08). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged tree through `git show 5edb8e99:`. The lane's facts are leads: its progress file, `guard.log`, build logs and capture files were not opened. 15 files, +2156 −137 (`package-lock.json` +1432: 102 packages added, 0 removed, 0 version changes).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 stylelint with `postcss-html` in the build | shipped, one addition | `package.json`: `lint` runs eslint, stylelint, vocabulary-lint; `lint:style` added; `quality` untouched; carets `stylelint ^17.16.0`, `postcss-html ^2.0.1`; `stylelint.config.js:39-49` is ESM `export default`, `overrides` gives `**/*.svelte` the `postcss-html` syntax, `ignoreFiles` is `src/styles/tokens.css`, `reportDescriptionlessDisables` and `reportNeedlessDisables` on; `PairingQr.svelte` carries two described `stylelint-disable-next-line color-no-hex` lines (`:85`/`:86`, `:100`/`:101`); `pom.xml` unchanged, `npm-lint` already runs `run lint`. Addition: `reportUnscopedDisables` (`:43`). Not shown by reading: the Maven log line, the mutation run, `npm ci` |
| D2 the token rules, each proven by a fixture | shipped, with deviations | the rules at `stylelint.config.js:52-53`, `:57-68`, `:72-78`; `stylelint.test.ts` holds 14 positive, 10 negative, 3 disable, 1 ignore and 5 tree tests (33 `it` cases; 28 inline fixtures, 5 file reads). Deviations: the test runs under jsdom, not node (claim a, below); `reportUnscopedDisables`; the gaps of L2-3 |
| D3 transitions on the motion tokens | shipped, four sites | `SegmentedControl.svelte:122-124`, `NodeNarrative.svelte:353`, `CleanupView.svelte:844`, `PlanView.svelte:2994`; `stylelint.test.ts:250-264` lints five files, `OverviewView` is the fifth and carries no transition (nothing to revert there: "fails on a revert of any one" holds for four) |
| D4 `tokens.test.ts` and `theme.test.ts` | shipped, with one dead test (L2-1) | `collectStyleRules` is gone and `styleRulesOf` (`templateStyle.ts:96-150`) replaces it, with `@media`/`@supports` tests; the class reader tests (bound classes, the other quote, `data-class`) and the border-side test at `tokens.test.ts:1397-1412`; the bordered-control scan reads `src/lib`, `src/routes` and the `.css` files of `src/styles` but `tokens.css`; `theme.test.ts` lost its re-read and its contrast loop |
| D5 the design text names the lint | shipped, **one false claim** (L1-1) | `theme-readability.adoc` § Verification Matrix names `stylelint.config.js` and the four rule groups; the theme-test bullet names no contrast read; `README.adoc:52` untouched |
| Constraints | met | exactly two direct dependencies (stylelint 17.16.0, postcss-html 2.0.1; 102 transitive in the lock); no `{@html}`, `innerHTML` or timer wait; ES modules only; no test reads an `.adoc`; fixtures are inline strings |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (15 files, a config plus its scans); the orchestrator re-read the load-bearing points at `5edb8e99`: the emptied-allowlist test (`tokens.test.ts:911-934`), the doc bullet (`theme-readability.adoc:198`) and the config comment (`stylelint.config.js:8-14`).
- **Verdict:** layer 1 sound with one claim the tool cannot satisfy; layer 2 confirmed with one major (the claim) and one test that cannot fail; layer 3 no defect found for the rules the spec asked. The code is safe on `main`.

### Layer 1 — Specified

- **L1-1 (major, a false claim inherited from the spec, re-read):** `theme-readability.adoc:198` says the lint "Makes the described per-line disable the only exception path", and the comment of `stylelint.config.js:8-14` says "the only exception path — a disable that names its rule and carries its reason". It is not the only path: a rule-scoped block `/* stylelint-disable color-no-hex -- reason */` passes `reportDescriptionlessDisables`, `reportNeedlessDisables` and `reportUnscopedDisables` and suppresses to the end of the file; `stylelint-disable-line` passes too. Failure scenario: that comment at the top of a view's style block silences every later literal in the file and the build stays green; no fixture covers the block form. Stylelint has no per-line-only switch and the spec forbids a plugin, so the sentence could not be satisfied as written: reword it (and the comment), or add a fixture that documents the block-form behaviour. The lane said so in its residue.

### Layer 2 — Implemented

- **L2-1 (major, a test that cannot fail, re-read):** `tokens.test.ts:911-934` asserts `entries.length` is 0 at `:917` before the per-entry loop, so the loop (`:919-933`) is unreachable; restoring a stale entry fails on the emptiness assertion, never on "still declares a numeric z-index", so the stale check itself is untested. The test `'ensures every allowlisted z-index file has a valid reason'` (`:842-850`) now iterates an empty map and cannot fail, and the `isAllowlisted` branch at `:887` is dead. The map was emptied (SideColumn too, which uses `var(--layer-menu)`): that follows the 2026-12-06 re-grounding and answers the spec's open question (the allowlist may disappear); the emptiness tripwire is a judgement call that is reasonable, but then the dead loop and the dead tests should go with the map.
- **L2-2 (minor):** `Z_INDEX_PATTERN` (`tokens.test.ts:54`) is added but the test 'detects numeric z-index … across line breaks' (`:1118-1145`) keeps its own `zIndexRegex` (`:1138`): it proves a copy, the scan's pattern can drift unseen.
- **L2-3 (minor):** the rule list is tested by sampling: no fixture for `transition-duration` (`:76`), only `rgb` and `oklch` of the ten function names, two of the 26 old names (`--color-primary`, `--shadow-sm`; the count is pinned at `tokens.test.ts:938`); deleting an entry fails no test. The spec asked for one fixture per rule, not per list entry.
- **L2-4 (minor, false negatives constructed from the regexes):** the duration pattern (`:37`) is case-sensitive, so `transition: all 150MS` and `.15S` pass; `0.0s` and an ident like `fade-1s` are flagged (false positives); `animation*` and a duration reached through `--t: 150ms; transition: all var(--t)` pass (the animation cycles are named as left). The dot-token rule (`:28-29`) is case-sensitive and checks the `color` property only (the spec limits it): `fill`, `text-decoration-color`, `caret-color` and an indirection through a custom property pass. The old-name rule checks values only: a definition `--color-primary: var(--brand);` passes stylelint (the vitest scan still catches it). Markup attributes (`fill="red"`, `stop-color="white"`) are caught by neither stylelint nor the vitest scan (hex, `rgb`, `hsl` only). Caught, as claimed: `var( --color-attention )`, `var(--color-attention, x)`, a nested fallback, `color-mix(in srgb, #fff 20%, …)`, `.15s`, a time in a comma list; `-text` and `-subtle` correctly excluded by `(?![\w-])`.
- **L2-5 (minor):** `tokens.test.ts:1418-1422` 'declares no CSS rule reader of its own' only forbids the string `function collectStyleRules`; a renamed local reader passes.
- **L2-6 (minor):** `classNamesOf` (`tokens.test.ts:1180-1207`) reads `class="a {on ? 'b' : 'c'}"` as the tokens `a`, `{on`, `?`, `'b'`, `:`, `'c'}`, so the real classes b and c are missed and a bordered control behind that form escapes the scan; template-literal classes too. Not a regression (the old reader missed them), and the spec asked for three cases only.
- **L2-7 (minor):** `styleRulesOf` (`templateStyle.ts:138-146`) flattens `@media`, `@supports` and `@container` only; `@layer`, `@scope` and `@starting-style` blocks are dropped silently (whether the tree uses them is not shown).
- **L2-8 (minor, doc drift):** the `PairingQr` caption disable (`:100`) and the D5 bullet cite `theme-readability.adoc#audit-allowlist`, which lists `#ffffff` and `#000000` QR modules and says nothing of the caption ink `#0f172a`; the doc bullet lists two of the three report options (not `reportUnscopedDisables`). `package.json` adds `stylelint` out of alphabetical order; `stylelint.config.js:17-19` has an import Prettier would collapse and `stylelint.test.ts` has lines over `printWidth` (`format:check` is not in the Maven build).
- **The one-catalogue design is sound:** `src/styles/deprecatedTokenNames.js` (new, not in the spec) is imported by `tokens.test.ts:937` and `stylelint.config.js:18`; the pattern `${name}(?![\w-])` has no metacharacters; the count 26 is pinned (`:938`). Hazards: a wrong name fails both consumers the same way; the file sits under `src/styles`, so Sonar sees it as production source and vitest counts it in coverage (it is covered); the root config fails loudly if the file moves.
- Not shown by reading: the 33 stylelint tests under jsdom and each failing on its revert, `npm run lint` exiting 0 across the tree (`src/**/*.{css,svelte}` includes `src/routes` and `src/test/fixtures`), `npm ci` on Node ≥ 22.17, postcss-html's treatment of `style=` attributes, Prettier `format:check`, and the Sonar read (the leaf notes a possible super-linear backtracking hotspot candidate in the duration pattern `\d*\.?\d+`, `:37`; the lane read 0 issues, 0 hotspots at the merge head).

### Layer 3 — Correct

- The lint does what the operator's decision asked: a literal in a view's style block fails the build (the lane's mutation run, `maven-2026-12-07-220040.log`, is a lead). The disable reasons are accurate (L2-8 aside); an unscoped, a descriptionless and a needless disable cannot leak past the file they sit in.
- The lane's claims: (a) jsdom instead of node is **confirmed and sound**: `src/setupTests.ts:50` clears `sessionStorage` in a global `beforeEach` and `vite.config.ts:171-172` sets `jsdom`, so the node environment would run that hook without `sessionStorage`; stylelint's Node API needs no DOM; (b) 33 `it` cases, true as a count; (c) `reportUnscopedDisables` is proven by the fixture at `stylelint.test.ts:221-233`, which is not vacuous; the block-form gap is L1-1; (d) `OverviewView` in the tree list is harmless as a guard and vacuous as red evidence; (e) `-Dmaven.test.skip=true` on the mutation run skips only `npm-test` (`pom.xml` `<skip>${maven.test.skip}</skip>`), `npm-lint` is gated by `${skip.lint}`: sound, run not shown; (f) nothing of `tokens.test.ts`'s coverage was lost without cause (the raw-colour, mascot, v1-token, dot-token, focus-ring and outline scans stand; the bordered-control scan is wider), except the z-index tests of L2-1; `theme.test.ts` dropped its token non-empty assertion and the contrast loop, both repeated by `TEXT_PAIRS`; (g) the three CodeRabbit fixes are real and tested (`templateStyle.ts:102-109` statement at-rule, `:116-129` a brace in a string, `stylelint.config.js:28-29` padded and fallback `var()`); (h) every rule of D2 is present at its stated strength; the finer gaps are L2-3 and L2-4.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| no new dependency beyond the two approved | conforms | 2 direct, 102 transitive, 0 removed (read from the lock) |
| ES modules, flat config, no `{@html}`, no timer wait | conforms | config, catalogue and tests all `import`/`export` |
| ADR 002: tests read no documentation | conforms | `tokens.css` and component sources only |
| keep-minimal | conforms with the additions named | `deprecatedTokenNames.js`, `templateStyle.test.ts`, `reportUnscopedDisables`; `SideColumn` left the allowlist |
| commit each red test before its fix | conforms by the lane's account | `b7c90f8f`, `8222ab22`, `269afe6d`, `b8f288cc`, not shown by reading |
| ZERO Sonar | PR-level confirmed by the lane (0 open new-code issues, 0 hotspots, one `javascript:S7780` fixed in `55c636a0`), not shown by reading; see Anomalies for `main` | |

## Minors kept here (no deliverable)

L2-2 to L2-8 and the rest of the catalogue hazards. L1-1 and L2-1 are a false claim and a test that cannot fail: they are the Open Defect of this landing (see Follow-Ups).

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`, `plugin_version=unknown`, `model=deepseek-v4.1-flash/high`, `effort=high`, `harness=opencode`): `inbox landing-check` reports `complete: false` with two missing keys, the harness gap of decision 8 (2026-11-23). `executor_version=0.1.2248`. `surface_delta` is `unmeasured`.
- The lane's own deviations: `guard: none on this harness (unenforced)`; shell reads of logs and listings through `ls`, `grep`, `sed -n`, `head`/`tail`, `wc`, `cp`/`rm`, `lsof`; four `-Pe2e` runs in `--execution-mode in_process` (the daemon does not forward `PM_MOCK_WEB_PORT`/`PM_WEB_PORT`); two bound expiries re-run with raised bounds; the mutation run carried `-Dmaven.test.skip=true`.
- **The Sonar gate of `main` is still red** (`new_reliability_rating` 3, `Maven Build` failure at `5edb8e99`): the Open Defect routed to PLAN-245 (running).
- The pre-existing e2e failure `pm-web-e2e/tests/showroom.spec.js:88` (`chat-panel` replaced by #744) is the lane's residue again: 314 passed, 75 skipped; no owner yet. A `row-menu.spec.js:66` geometry precondition failed once and passed later (flake). `verify-links` resolves two `../../../../plan-marshall-documentation` links only from a normal checkout, not from a worktree (pre-existing).
- Named as left, with the lane's counts: the `var(--token, literal)` fallbacks (about 49 single-line occurrences in 19 files; the body's 62 in 21 is stale), the `animation` cycle lengths in the seven files, the font weights of UA-090 (44 places in 24 files), raw spacing, the vitest scan's skipping of comment-like lines (UA-093).

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `589dc3f9` (merge risk Low, five inline findings, all answered and resolved; the two real defects fixed test-first at `cda2359e`); no re-trigger for later heads (`review_complete_after_handling`); Sourcery refused on quota (optional, resumes 21 Dec 2026). `runbook_lane review-gate --pr-number 764` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`: identical to the landing.
- CI at the merge commit: `Integration Tests`, `Theme Readability Audit`, `Scorecard` success; `Maven Build` failure (the `main` Sonar gate, above).

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 764
- [x] row `landing` stamped `landings/PLAN-226.md`
- [x] row `plan_marshall_plan_id` stamped `rb-226-web-stylelint`
- [x] epic.md narrative reconciled
- [x] resume anchor updated
- [x] `queue-view.md` regenerated
- [x] inbox message archived

## Follow-Ups

- **Open Defect (owner none):** the two PLAN-226 majors, L1-1 (reword `theme-readability.adoc:198` and `stylelint.config.js:8-14`, or add a block-form fixture) and L2-1 (delete the emptied allowlist map with its dead loop and tests, or give the stale check a test that can fail). Both are small and sit in files no staged plan touches; the candidate hosts are PLAN-74's un-parking (it already carries the doc drift of the PLAN-73 landing; it is parked on the operator's timing) or one small repair plan. The operator's word decides; nothing is staged.
- L2-2 to L2-8 stay in this record (rule R22: minors). PLAN-72's two minors on this surface (`tokens.test.ts` dot-token scan without a positive control, the vacuous `PlanView.test.ts:3957` assertion) are still unowned; PLAN-243 edits `PlanView.test.ts` and may pick up the second on the operator's word.
- PLAN-243 ("after PLAN-226 ships") is unblocked as to its dependency.

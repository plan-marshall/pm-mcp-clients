envelope_version=1
sender_type=plan
sender_id=rb-226-web-stylelint
epic=ui-improvements
kind=landing
created=2026-12-08T01:38:45Z

```landing-facts
schema=landing-facts/1
plan_id=rb-226-web-stylelint
epic=ui-improvements
pr=#764
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced) — the modern-web-guidance rule-check section below lists what the run itself did.

# PLAN-226 — web: stylelint for the token rules

Merged as `5edb8e9903e4362d5f826198b8c3a0cbf6a78781` (PR #764, queue merge into `main`).

## 1. Deliverables

Every Done-when as written, its evidence order, and the run that shows the failing state.

**D1 — stylelint with `postcss-html` in the Maven build** (met)
- "`./mvnw -pl pm-web-app verify` runs stylelint in `npm-lint`" — `none` — met. `maven-2026-12-07-204721.log:1182-1186` shows `npm-lint` running `eslint . && stylelint "src/**/*.{css,svelte}" && node scripts/vocabulary-lint.mjs`; the job is green.
- "one `color: #fff;` in a view fails the same build at `npm-lint`, then reverted" — `mutation-after` — met with a named deviation. `maven-2026-12-07-220040.log` (`OverviewView.svelte 1635:12 ✖ Disallowed hex color "#fff" color-no-hex`, `BUILD FAILURE` at the `npm-lint` goal), injected at `d4036a2a`, reverted, tree clean. Deviation: the run carried `-Dmaven.test.skip=true`, because the plain build stops one phase earlier at `npm-test` — the vitest raw-colour scan sees the same literal — so only the skip reaches the step the Done-when names.
- "`npm ci` installs the two packages from the committed lock" — `none` — met. `maven-2026-12-07-204721.log:55,63` (`npm ci`, 358 packages) then the stylelint binary in the same log; the lock pins stylelint 17.16.0 and postcss-html 2.0.1.
- Commits: `d2589e22` (config, scripts, lock), plus the `PairingQr` disable lines in `fd9cc637` (see 3 below).

**D2 — the token rules, each proven by a fixture** (met)
- "each positive fixture is its rule at its line, each negative none; fails before the config holds the rule, and on a revert of any one rule" — `test-first` — met. Red `b7c90f8f`, `maven-2026-12-07-205452.log` (13 failed, `expected [] to deeply equal ['color-no-hex']` …); green at `fd9cc637` (28 fixtures). A one-rule revert measured separately: `color-named` removed at the head → `maven-2026-12-07-220134.log` — exactly 1 of 28 failed, `expected [] to deeply equal ['color-named']`; restored. Today 33 fixtures (29 before the review round).
- "the tree lints clean, `npm run lint` exits 0 at the head with every rule active" — `none` — met; every head from `09edc48c` on runs `npm run lint` green, the final `verify` included (0 errors, 13 pre-existing ESLint warnings).
- Commits: `b7c90f8f` (red), `fd9cc637` (rules + disables).

**D3 — transitions on the motion tokens (UA-091)** (met, four sites)
- "`stylelint.test.ts` lints the five files as they stand and finds no duration finding; it fails at the branch base and on a revert of any one of the five" — `test-first` — met for the four literal transitions. Red `8222ab22`, `maven-2026-12-07-210324.log` (4 failed: SegmentedControl, NodeNarrative, CleanupView, PlanView; OverviewView green). The base tree at `6ae19160`, with the committed test copied in, fails at `maven-2026-12-07-211153.log` (`Failed to resolve import "stylelint"` — the tool does not exist at the base, so the file cannot run there; the substantive red evidence is the `8222ab22` run). `OverviewView` stays in the five-file list because the spec says "as they stand"; it lost its transition in #695, so it has nothing to revert — the 2026-12-06 re-grounding binds D3 to four.
- Commits: `8222ab22` (red), `09edc48c` (the four).

**D4 — `tokens.test.ts` and `theme.test.ts`** (met)
- "the new allowlist test fails with the `ProjectExplorerView` entry restored" — `test-first` — met. Red `269afe6d`, `maven-2026-12-07-211453.log:1172` (`expected 2 to be +0`, both entries still in the map — stronger than the restored entry).
- "the inline cases: bound classes, the other quote, `data-class`, `border-inline-start`, the file list; each fails on a revert" — `test-first` — met. Same log, 6 failures in `tokens.test.ts` (`[] vs ['field-a','field-b']`, `['z'] vs []`, `[] vs ['border-inline-start: …']`, routes `false→true`).
- "the reader of `templateStyle.ts` has its `@media`/`@supports` test; `tokens.test.ts` declares no CSS rule reader of its own" — `test-first` — met. Same log, 2 failures in `templateStyle.test.ts` and 1 in `tokens.test.ts`; the file now imports `styleRulesOf` and a scan of its own source finds no `function collectStyleRules`.
- "`views/theme.test.ts` reads `tokens.css` once and calls no `contrastRatio`; the pair stays in `TEXT_PAIRS`" — `none` — met: one read in `beforeAll`, no `contrastRatio`/`parseThemes`/`tokenOf` left, `TEXT_PAIRS` untouched.
- Commits: `269afe6d` (red), `6683398a` (fix).

**D5 — the design text names the lint** (met)
- "the section names `stylelint.config.js` and the theme-test bullet names no contrast read; a revert removes both; it passes `validate` and `verify-links`; `docs review` runs clean" — `none` — met with the verify-links caveat in 9 below: `theme-readability.adoc:192-198,207-208`; validate 0 issues; `docs review` 0 issues; `verify-links` from the worktree reports the two pre-existing line-11 `../../../../plan-marshall-documentation` targets, which verify clean (0 broken) from the main checkout.
- Commit: `d4036a2a`.

Review-round commits: `b8f288cc` (red fixtures), `cda2359e` (fix), `55c636a0` (Sonar S7780), `29fd241b` (merge of `origin/main`).

## 2. Personas and skills

- Production code (D1–D4): `plan-marshall:persona-implementer`; tests: the same persona with the module-tester practice; D5: `plan-marshall:persona-documenter`.
- Per deliverable: D1 `pm-dev-frontend:lint-config`, `pm-dev-frontend:css`, `pm-dev-frontend-cui:cui-javascript-project`; D2 `pm-dev-frontend:lint-config`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`; D3 `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`; D4 `pm-dev-frontend:jest-testing`, `pm-dev-frontend:css`; D5 `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`.
- skills added: `svelte-core-bestpractices`, `modern-web-guidance` — operator standing rule 2026-11-29. `svelte-core-bestpractices` contributed no rule: the `.svelte` edits are style-block lines and comments. `modern-web-guidance` `motion` (retrieved): "Keep non-motion transitions (such as `color` or `background-color` changes on links and buttons) enabled; only dampen or disable spatial movement" — the four transitions stay, as background-color transitions on the motion tokens, and the reduced-motion zeroing stays where the repository already owns it (`tokens.css:261-264`), not in the components.
- No surface drift: every changed file is in the spec's Expected Surface.

## 3. Hypotheses

- Built-in rules cover the rules without a plugin; `color-named: 'never'` leaves `transparent`/`currentColor` alone — **confirmed** (no `plugins`/`extends`; the `transparent`/`currentColor` negatives pass; the tree lints clean).
- `postcss-html` parses every `.svelte`, including `style={…}` — **confirmed** (the `.svelte` fixture reports at its line; the full tree lints green, and both `PairingQr` disables are *used*, or `reportNeedlessDisables` would fail).
- Stylelint's Node API runs under vitest's `node` environment — **refuted as to the environment**: `src/setupTests.ts:50` clears `sessionStorage` in a global `beforeEach`, so the file fails before its first assertion. The suite therefore runs the Node API under the project's default jsdom environment, keeping the inline fixtures; the spec's CLI-on-temp-files fallback was not needed. Named here and in the PR.
- The widened bordered-control scan finds no violation in `src/routes` or `base.css` — **confirmed** (`base.css:58-74` has `border: none` on its raw controls; no control in `src/routes`).
- The re-grounding facts held: four transitions, both allowlist entries stale, the old-name and dot-token rules kept beside the vitest scans.

## 4. Findings

- Self-review round 1 (14 findings): the blocking one — D1's mutation-after evidence — was produced (`maven-2026-12-07-220040.log`); fixed: an orphaned duplicate doc comment, a false guard comment and an inverted example in the config, the "single place the literals are defined" overstatement in the doc, an overstated environment comment, and the missing `var(--color-neutral)` fixture. Kept with reasons: the empty-allowlist assertion (the Done-when needs the test to fail on the restored entry; the per-entry check stays for a deliberate reintroduction), D3's `OverviewView` entry (the spec's five-file wording), the base-sha import failure (reported as such).
- Self-review round 2: one blocking item — no gate run at the then-head — plus the surviving config-header overstatement; both closed (`589dc3f9`, then the gate re-run). No open finding after round 2.
- CodeRabbit (`589dc3f9`, 5 inline findings, all answered and resolved; the two real defects fixed test-first at `cda2359e`): a statement at-rule joining the next selector; a `{` inside a CSS string moving the rule depth; the 26 retired names duplicated between the config and the token scan (now one catalogue in `src/styles/deprecatedTokenNames.js`); `var( --x )` and `var(--x, fallback)` escaping the dot-token rule; an unscoped `stylelint-disable` bypassing every rule — `reportUnscopedDisables` is now on and a fixture proves it, while a rule-scoped block disable with a reason remains possible (stylelint has no per-line-only switch), as the reply states.
- Sonar found `javascript:S7780` on `deprecatedTokenNames.js` at `cda2359e`; fixed with `String.raw` at `55c636a0`; the read at the merge head is 0 issues, 0 hotspots.
- The PR body carries the same finding list with commit references.

## 5. Reviewers

- **coderabbit** (required): reviewed `589dc3f9` (qualifying review, `kind=reviewed`, `coveredCommitId=589dc3f9`, merge risk Low), 5 inline findings all handled and their threads resolved; `review_complete_after_handling` applies, so no re-trigger was posted for the later heads and the standing authorization carries the review. Trigger: `@coderabbitai review` at 2026-12-07T22:39Z, reviewed within ~8 minutes.
- **sourcery** (optional): refused on quota — "you've used your 10,000 reviewed lines for this month. Reviews resume on 21 December 2026." Optional, so no gate; recorded here for the cycle.

## 6. Operator questions

None asked — no question-tool call in the run. No free-text operator messages.

## 7. Rule check

`guard: none on this harness (unenforced)`, so nothing was enforced and nothing can be claimed as kept by a guard. The run's own actions, honestly:

- **Shell rule** — file reads and searches I did through the shell instead of the file tools: `ls` (`.plan/temp` layout, the base tree's `.plan`, `src/test` and `src/lib/test`, `.github/workflows`, `pm-web-e2e/test-results`), `grep` and `sed -n` over build logs (many), `head`/`tail` pipes on those greps, `wc -l` on three test files, `cp`/`rm` for the base-tree copy and its clean-up, `date`, `lsof` for the assigned ports. None of them read or wrote repository source outside the worktree.
- **Executor rule** — `npm install` in the worktree (to produce the committed lock), `npm view` (version and engine facts), `npx modern-web-guidance` (the spec's own instruction). No lint/test binary was invoked directly; every build went through `plan-marshall:build-maven:maven`.
- **Build routing** — one-off `--execution-mode in_process` for the four `-Pe2e` runs: the daemon does not forward `PM_MOCK_WEB_PORT`/`PM_WEB_PORT`, so a routed e2e build would have used the operator's own loop (7420/5173) instead of the plan's 22260/22261. Verified with `help:system` (`MARSHALLD_JOB=1`, no port variable in the child).
- **Bound expiries** — the full `verify` at `--timeout 1500` and the first `-Ppre-commit` at `--timeout 3600` both reached their bound inside the merged tree's tests; each was re-run with a raised bound (`3600`, then `7200`) and both are green.
- **D1's mutation run** carried `-Dmaven.test.skip=true` (see 1).
- **Spec read** — `spec_source: ledger_worktree`, no `spec_differ` marker; the spec was read once at setup and re-resolved at landing for the stamp.
- **executor-skew** — `match` (executor 0.1.2248, lane 0.1.2248); recorded, never asked.
- **Runtime stamp** — `plugin_version=unknown`: the platform-runtime seam reported no version at setup and again at landing; `executor_version: 0.1.2248` is the one the executor carries.

## 8. Build server

- Setup preflight: `ready` (project enrolled, version 1). Every build ran with the default routing except the four e2e runs (7 above).
- Mechanisms: `daemon_longpoll` for every Java/npm build in the run; `in_process_fallback` for the four `-Pe2e` runs (port environment). No `killed` job. Two bound expiries, both re-run (7 above). No launch fault, no degraded routing.

## 9. Residue

- **Pre-existing e2e failure** (not this diff): `pm-web-e2e/tests/showroom.spec.js:88` expects `chat-panel`; PLAN-137 (`2e3451d0`, #744) moved the start entry's chat to the side column's `chat` surface and updated `StartView.scenarios.test.ts` but not this spec. On `main` by ancestry; the module is untouched by this plan; `-Pe2e` is not part of the CI build. 314 passed, 75 skipped at the merge head. A `row-menu.spec.js:66` geometry precondition failed once and passed on the later runs (flake).
- **`verify-links` in a worktree**: the two line-11 links to `../../../../plan-marshall-documentation/doc/use-cases/03-plans.adoc` resolve only from a normal checkout (four levels up from the worktree lands in the worktrees directory). The same file in the main checkout verifies 0 broken; pre-existing and untouched.
- **The two old-token catalogues stay two consumers, one source** (`src/styles/deprecatedTokenNames.js`); the vitest scans stay beside the stylelint rules, as the spec decided.
- **Named as left, with their counts** (the spec's Standing Constraints, re-grounded): the `var(--token, literal)` fallbacks of UA-091 — about **49 single-line occurrences in 19 files** (the body's 62 in 21 is stale; the 2026-12-06 re-grounding binds); the `animation` cycle lengths in the seven files the spec names; the font weights of UA-090 (44 places in 24 files); raw spacing; the vitest scan's skipping of comment-like lines (UA-093). `Toggle`'s transition (PLAN-211's) and the focus rules (PLAN-205's) stay untouched.
- **One narrower gap than the doc claims, stated**: a rule-scoped block `stylelint-disable` that carries a reason still suppresses its rule to the end of the file; stylelint has no per-line-only switch, and the unscoped form is now a finding (`reportUnscopedDisables`). The tree carries two disables, both `-next-line` and described.
- `runtime_stamp_reason`: the resolve result carried none; `plugin_version` is still `unknown` from the seam.

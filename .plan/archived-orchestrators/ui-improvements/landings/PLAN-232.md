# Landing Analysis: PLAN-232 — The Theme-Readability Workflow Green and the Two e2e Script Gaps Pinned

epic: ui-improvements
workstream: WS-02
pr: #721 (merge commit `2a6462cc`)

> Landing record for PLAN-232 `ci-theme-readability-green`, a runbook-lane plan (sender `rb-232-ci-theme-readability-green`, message `…-001.md`, `deliverables_done=5` of 5, harness `opencode`, model `deepseek-v4.1-flash/high`). Written after the message was checked against git, the PR commit list, `gh run` and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; no build was run.
> **The headline: 5 of 5 deliverables are met, and the workflow is green on `main`: the push run at the merge commit (`47463027413`, 192 passed, BUILD SUCCESS) and the next one (`47477398278`) succeeded, after a pre-fix run (`47455167938`) failed with "Playwright does not support chromium on ubuntu26.04-x64". No blocker, major, false claim or test that cannot fail; by rule R22 nothing becomes a deliverable. D3 and D4 are mutation-after, as the lane states.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — the cause removed | met | CI baseline: the pre-fix run `47455167938` is the red state, no local failing run | `.github/workflows/theme-readability.yml` sets `install-playwright: false` with a reason comment; `pm-web-e2e/package-lock.json:264-266` resolves `@playwright/test` 1.64.1 (`package.json:29` still says `^1.50.0`); `pm-web-e2e/pom.xml:106-118` has `install-playwright-browsers` (`npx playwright install chromium`, pre-integration-test), which runs under `-Pe2e`, the profile the workflow passes |
| D2 — proved by dispatch | met | n/a | `workflow_dispatch` runs on the branch all succeeded (`47394033171` at `d4546699`, `47408345873` at `f3428b93` (not named in the message), `47410306341` at `eaa270bb`, `47413560769` at `849d225e`); the push runs on `main` after the merge succeeded (`47463027413` at `2a6462cc` on `ubuntu-26.04`, `47477398278` at `a2547b10`); the PR's own checks are green (build/conclusion, integration-tests/conclusion, SonarCloud, Sourcery; CodeRabbit NEUTRAL after quota refusals and one full review). The "37/37 push runs failed" figure was not re-counted |
| D3 — the equal-mtime case | met | mutation-after: the tests `3c72d11b` pass on unchanged code; the mutation logs sit under `.plan/temp/` (not re-run) | `pm-web-e2e/scripts/fresh-state.test.js` (+58) adds source-equal, class-equal, source-older and class-older cases; the strict `>` is at `fresh-state.js:101` and `:108`, and a change to `>=` makes the equal cases return a reason, so they fail; mtimes are set by `utimesSync` in whole seconds (no sleep, no race) |
| D4 — the block-comment case | met | mutation-after: refactor and tests in one commit `d4546699`, the red state was never committed | `guard-ports.js:92-98` takes an optional config text (default the real file), the strip is at `:97`, the match at `:98`, `main()` unchanged; `guard-ports.test.js` has four cases (real file true, absent false, block-comment-only false, comment plus real line true); `test:ports-guard` runs the script and the test, so the default Maven build runs it; removing the strip makes the block-comment-only case fail |
| D5 — the record left | met | n/a | the PR body names `DEV_PAGE_IMPORT` as left; no change to `devRouteExclusion.ts` |

## Three-Layer Analysis

### Layer 1 — Specified
5 of 5. The required checks of ruleset 24733894 are still `build / conclusion` and `integration-tests / conclusion` (read through `gh api`): the theme audit is not among them. The `-Pe2e` baseline was the operator's selection ("Green — proceed"), recorded in the message.

### Layer 2 — Implemented
- The net diff is exactly five files: the workflow, `pm-web-e2e/package.json`, `fresh-state.test.js`, `guard-ports.js`, `guard-ports.test.js`; `tests/port-guard.spec.js` untouched, as required. `f3428b93` (a blank line in `StateDefinitionTest.java`) is in the PR commit list but absent from the net diff (info).
- No test deleted, weakened or skipped. The workflow diff is only `install-playwright: true`→`false` plus the comment: the trigger (push to `main`, `workflow_dispatch`), the `uses:` pin on the full SHA `62f3383…` with `# v0.47.0`, `permissions: contents: read` are unchanged; no secret, Sonatype or GPG credential added.
- The squash commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (after the author's line); no generator footer.
- Evidence order: no test-only red commit precedes a fix (`9fe61559` D1 fix, `3c72d11b` D3 tests, `d4546699` D4 tests and the `guard-ports.js` refactor together).

### Layer 3 — Correct
- The root cause is confirmed by the failing run and two green push runs: the version is resolved from the lock by the local `npx playwright` (`npm ci` has run through the frontend plugin), which sidesteps the `^1.50.0` range the reusable workflow reads.
- L3-1 (minor): there is no browser cache and no `install-deps`: the chromium download repeats every run and relies on the runner image carrying its libraries; it worked on the 26.04 image, an image change could break it (the spec marked this UNKNOWN and settled it by dispatch).
- L3-2 (nit): `reports-folder` still lists `pm-web-e2e/test-results`; the message says the assemble step only warns for an absent folder (not confirmed in the log of `47463027413`). L3-3 (info): the range `^1.50.0` against the lock's 1.64.1 stays divergent: harmless while the workflow ignores the range, it would bite again if `install-playwright` were flipped back.
- L3-4 (nit): `fresh-state.js:5-13` still cites `start.sh:33-77`, and `global-setup.js:82` carries a stale line reference; `execFileSync` in `global-setup.js:83-95` has no timeout (the spec's nits, left). L3-5 (minor, D4's order): the refactor and its tests ship in one commit, so the red state exists only in the mutation log.
- L3-6 (pre-existing, outside the surface): `pm-api` `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort[2]` is flaky: an unseeded `Generators.nonBlankStrings()` (`:445-455`) can parse as a port, so the expected `JsonFormatException` is not thrown (seed `-7288650270389524023L`); the file is untouched by the diff. The `Generators` rule does not forbid a fix: `Generators.letterStrings(...)` is used 42 times in `pm-api` tests and a letter-only string can never parse as a port; a `@GeneratorSeed` would also do. It fits the staged PLAN-234 `pm-api-test-residue`.
- Not repeated: SonarCloud's "0.0% coverage on new code" on this PR (the e2e module is `sonar.skip`), not a finding.

### Conformance to the Project's Own Rules
- No rule break found in the diff; the standing constraint on commit order was not followed for D4 (above).

## Declaration Currency

- PLAN-73 (`:11`, parked): "the theme-readability workflow is red on `main`, so `-Pe2e` does not exercise the guard any more: validate with `npm run test:theme`" is stale: green since #721 (`npm run test:theme` stays valid locally); `epic.md:953` says PLAN-73 stays parked until PLAN-232 and PLAN-192 have landed: the PLAN-232 half is met, only PLAN-192 remains (landed: so the gate is met; PLAN-73 stays parked for the operator).
- PLAN-41 (`:13`): "the theme-readability workflow is red on `main` since PLAN-229; a check that cannot run is `not verified`" and the rewording of CC-V-01, CC-V-07 and VD-V-02 to `npm run test:theme`: the audit can now be cited from the workflow; revisit at emit. PLAN-75 (`:97`, `:12`): re-check "The suite is red on `main`" (a `-Pe2e` claim, not the workflow's). PLAN-85, 72, 226: no change (they gain a working CI evidence path). PLAN-204 (running): not affected.
- `epic.md`: the PLAN-229 entry "D5's objective open" (`:979-982`, repeated `:1166`) is closed; the PLAN-222 entries "fresh-state test gap" (`:988-989`, `:1533`) are closed (the unproven baseline was settled by the operator's "Green — proceed"). The repository `CLAUDE.md` ("the audit runs on pushes to `main`") is now accurate.

## Metrics and Anomalies

- `sonar_open_new_issues=0` (the PR check is SUCCESS; the issues API not re-read); `total_tokens` unknown.

## Routing and Merge Behavior

Merged through the queue as #721 at `2a6462cc`, after #722 and #720's neighbours; the first green push run on `main` is `47463027413`.

## Reconciliation Actions

- [x] queue `PLAN-232` → shipped, row stamped (`pr` 721, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the PLAN-229 and PLAN-222 entries closed; one entry for the minors (no plan staged, R22)
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

None staged (R22: only minors, nits and info). Operator's word, optional: fix the flaky `EntryRecordsTest` case (a letter-only generator or a seed; fits PLAN-234); cache the chromium download in the workflow.

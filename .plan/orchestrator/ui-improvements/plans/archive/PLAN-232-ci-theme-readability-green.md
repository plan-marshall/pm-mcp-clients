# PLAN-232: Theme-readability workflow green and the two e2e script gaps pinned

epic: ui-improvements
workstream: WS-02

> Staged plan spec, runbook lane. Grounded at origin/main `1480bb142fd4144654d2f722de70cc5dd1c59111` (short `1480bb14`).

> **Emit note 2026-12-04** (the operator: "analyze, land and emit"; gates at emit: surface declarative, 0 files shared with the running PLAN-204 and PLAN-217, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row): grounded at `1480bb14`; since then the web tree changed through many merges (PLAN-211 #708 added `motion-and-breakpoints.test.ts` and its guards, #716 and #715 touched `pm-web-e2e`): re-read `.github/workflows/theme-readability.yml`, its last run and the `pm-web-e2e` scripts at start (verify-first); the workflow stays NON-required.

## Objective

`.github/workflows/theme-readability.yml` has failed on every one of its 11 runs since PLAN-229 added it, so the audit has never run on a push to `main`. Make it green, keep it NON-required, and close the two test gaps PLAN-222 left in the `pm-web-e2e` scripts: the equal-mtime (tie) case of `fresh-state.js` and the block-comment case of the port guard. Any dependency change, Playwright bump or change to `cuioss/cuioss-organization` is the operator's decision: the lane stops and asks.

## Deliverables

1. Find and remove the cause that stops the workflow before Maven runs, using workflow-only, dependency-free changes first.
   - The cause read from the failed run `47089063161` at `1480bb14` (`gh run view --log-failed`): step "Install Playwright browsers" ran `npx playwright@1.50.0 install chromium` and died with `Playwright does not support chromium on ubuntu26.04-x64`. The reusable workflow hard-codes `runs-on: ubuntu-latest` (no runner input) and derives 1.50.0 from the `^1.50.0` range in `pm-web-e2e/package.json`, not from the lock (1.64.1).
   - First candidate: `install-playwright: false` in the caller, so the `install-playwright-browsers` exec of `pm-web-e2e/pom.xml` installs the lock-resolved browser. Whether chromium then launches on that runner without `install-deps` is UNKNOWN: settle it by a `workflow_dispatch` run on the PR branch, not by reasoning.
   - Second: the `reports-folder` list names `pm-web-e2e/test-results`, which is probably absent (PLAN-229 landing L3-8); the assemble step only warns for one missing folder, so keep or trim it by what the green run shows.
   - STOP and ask the operator, with the evidence, for anything else: a range or lock bump of `@playwright/test`, a runner pin or input in `cuioss/cuioss-organization`, any new dependency or plugin.
   - Skills: none
   - Persona: implementer
2. Prove it by dispatch. Run the workflow with `workflow_dispatch` on the PR branch until Maven runs the `theme-readability` project to its end. If the audit then reports contrast or a11y findings, report them and stop; never weaken a check, a threshold or the project selection to get green. Every run that is not green is recorded with its failing step.
   - Skills: none
   - Persona: implementer
3. Equal-mtime tests in `pm-web-e2e/scripts/fresh-state.test.js`: the source-versus-stamp comparison (`fresh-state.js:101`, `newestSource.mtimeMs > stampMtime`) and the class-versus-stamp comparison (`:108`) are strict, like `pm-mock-runtime/start.sh` (`-gt`). Add one case per site where the newest file and the stamp carry the same mtime and the mock is NOT rebuilt (`mockFixture(t)` sets all files at `STAMP_SECONDS`). Consumer-visible set to pin: rebuild needed or not for source newer, source equal, source older, class newer, class equal, class older, and no stamp.
   - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
   - Persona: module-tester
4. Block-comment case for the port guard. `strictPortIsBound()` (`pm-web-e2e/scripts/guard-ports.js:90-96`) reads the real `pm-web-app/vite.config.ts`, strips block comments (`:95`) and matches `strictPort: holdsAssignedPort(),` (`:96`). It takes no input, so a test of the strip needs a small refactor: an optional config-text argument, the real file as the default, `main()` unchanged. Cases: true for the real line; false when absent; false when the line is only inside a `/* ... */` comment; true when it is both inside a comment and outside one; false for a line comment is not claimed. Put them in `pm-web-e2e/scripts/` as a `node:test` file run by `test:ports-guard`, so the default Maven build runs them; `pm-web-e2e/tests/port-guard.spec.js` runs only under `-Pe2e` and stays as is.
   - Skills: pm-dev-frontend:javascript, plan-marshall:ref-code-quality
   - Persona: module-tester
5. Leave a record: the `DEV_PAGE_IMPORT` constant in `pm-web-app/src/lib/dev/devRouteExclusion.ts:31` hard-codes `src/routes/dev/` (the other half of the 2026-11-05 epic entry). It is NOT changed here; the PR description names it as left for a plan that touches the build check.
   - Skills: none
   - Persona: implementer


### Done-when

- The operator's `./mvnw verify -Pe2e -pl pm-web-e2e -am` on a clean `main` is green BEFORE the lane starts (precondition, not a deliverable: PLAN-222 never had a proven baseline). Without it the lane stops.
- A `workflow_dispatch` run of `theme-readability.yml` on the PR branch is green; at `1480bb14` 11 of 11 runs failed (new behaviour, so "fails at `1480bb14`" is the right form). The run id is in the PR description.
- The new equal-mtime tests go red when `>` is mutated to `>=` at `fresh-state.js:101` and at `:108` (each mutation tried once, then reverted), and the new block-comment test goes red when the strip at `:95` is removed.
- Holds at `1480bb14`: the required checks of ruleset `main-branch-protection` (id 24733894) are `build / conclusion` and `integration-tests / conclusion`; after the plan they are the same two, and the theme audit is not among them. `npm run lint`, `test:ports-guard` and `test:setup` in `pm-web-e2e` are green.
- Open Sonar findings at the PR head: lane reads the open new-code findings (issues plus hotspots to review), rules left open, `unknown` for a failed read and never `0`.

## Standing Constraints

- Never add a dependency or a plugin and never change a `package.json` range or lock without the operator's word (CLAUDE.md). Pre-1.0: no shims.
- The workflow's `uses:` pin of `cuioss/cuioss-organization` (full SHA, v0.47.0) stays; changing it needs the operator.
- The audit stays non-required: no ruleset edit, no `build / conclusion` wiring.
- Web rules: ES modules, flat ESLint config, no arbitrary timer wait in a test; tests use `node:test` as the neighbouring files do.
- Ports: this plan uses the block `20000 + 10 x NN` (mock web) and `+ 1` (app) of its assigned plan number, per `AGENTS.md` § Ports; NN is 232.
- Sonar: an open finding is fixed in a pushed commit or dismissed only on the operator's selection (`operator-selected: {issue-key}: {reason}`, transmitted through `sonar_rest transition`); the lane never dismisses on its own.
- Build through Maven/npm scripts only; no ad-hoc verifier classes.

## Claim Labels

- OBSERVED: the failing step is the browser install on `ubuntu26.04-x64` with `playwright@1.50.0`; "Assemble test reports" fails afterwards only because Maven never ran — read in the log of run `47089063161` and `.github/workflows/theme-readability.yml`
- OBSERVED: `runs-on: ubuntu-latest` is hard-coded in all jobs of the reusable workflow and the Playwright version is read from the first `package.json` naming `@playwright/test` with `^~>=` stripped — read at `cuioss/cuioss-organization/.github/workflows/reusable-maven-integration-tests.yml@62f33838540c8f837a66de6c3d0dd644c0f3d5da`
- OBSERVED: `pm-web-e2e/package.json` has `^1.50.0`, `package-lock.json:264-266` resolves 1.64.1; `pm-web-e2e/pom.xml` installs with the local `npx playwright install chromium` under `-Pe2e`
- OBSERVED: the strict comparisons are at `pm-web-e2e/scripts/fresh-state.js:101` and `:108`; `fresh-state.test.js` has no equal-mtime case
- OBSERVED: `strictPortIsBound()` takes no argument and strips block comments at `guard-ports.js:95`
- HYPOTHESIS: Playwright 1.64.1 supports `ubuntu26.04-x64` — confirm/refute by the dispatch run of deliverable 2 (verify-at-outline)
- HYPOTHESIS: `gh workflow run theme-readability.yml --ref {branch}` runs the branch's version of the workflow — confirm at the first dispatch (verify-at-outline); if the lane cannot dispatch, STOP and ask
- HYPOTHESIS: a green run needs no `install-deps` — confirm by the dispatch run
- HYPOTHESIS: the audit itself is clean on current `main` — never executed in CI; refute by deliverable 2
- Verify-first clause: re-read the first failing step of a fresh run before changing anything; the cause may have moved since `1480bb14`.

## Expected Surface

- OBSERVED: `.github/workflows/theme-readability.yml` — workflow inputs
- OBSERVED: `pm-web-e2e/scripts/fresh-state.test.js` — equal-mtime cases
- OBSERVED: `pm-web-e2e/scripts/guard-ports.js` — optional config-text argument for `strictPortIsBound`
- HYPOTHESIS: `pm-web-e2e/scripts/guard-ports.test.js` — new `node:test` file for the block-comment cases; name and the `test:ports-guard` script wiring in `pm-web-e2e/package.json` are decided at outline (the script file may instead be an existing one)
- HYPOTHESIS: `pm-web-e2e/package.json` — script wiring only, never a dependency or range
- OBSERVED: `pm-web-e2e/tests/port-guard.spec.js` — read, not changed (adjacent)

## Dependencies and Sequencing

- Depends on: none (the operator's `-Pe2e` baseline is a precondition, see Done-when).
- Overlaps with: no running plan (192, 204, 212, 213, 216) names a file of this surface (grep of the spec corpus: none). Staged `PLAN-41` names `pm-web-e2e/package.json`; this plan changes scripts wiring only, so a conflict there is textual. `PLAN-85` names `pm-web-e2e/tests/onboarding.spec.js`, not touched here.
- Adjacent to: `pm-web-app/src/lib/dev/devRouteExclusion.ts:31` (`DEV_PAGE_IMPORT`) stays untouched; `pm-web-e2e/global-setup.js:82` and `fresh-state.js:5` carry stale line references and `execFileSync` has no timeout (nits, left).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-232-ci-theme-readability-green.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its PR and its inbox message.

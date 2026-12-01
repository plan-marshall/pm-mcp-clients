# PLAN-230: The Theme-Readability Audit Is Timed, and Moves to a Non-Blocking CI Run on `main` If It Takes More Than Two Minutes

epic: ui-improvements
workstream: WS-02

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-12-01 on the operator's word: "if theme-readability takes some time (more than 2 minutes) it is a good candidate for CI-only execution on main" (the pattern of audit-notary: accessibility and theming checks run on merges to `main`, non-blocking, with a badge in the README and a skill for checking and fixing).
> This spec is SELF-SUFFICIENT. **It adds no dependency and no plugin.** The first deliverable decides whether the rest is done: a measurement under two minutes ends the plan with a record.

## Objective

`pm-web-e2e/tests/theme-readability.spec.js` (1258 lines) is the contrast and readability audit: every declared view in `de` and `en`, light and dark, at several viewports, with axe (`tests/helpers/a11y.js`, `@axe-core/playwright`) and a text guard, written against a committed baseline. It runs only under `-Pe2e` (about 7 minutes for the whole Playwright suite, `workers: 1`, `fullyParallel: false`, `retries: 2` in CI). **No CI workflow runs it today**: `integration-tests.yml` runs `-Pintegration-tests` only and `maven.yml` runs `lint` and the ports guard of `pm-web-e2e`. So the audit guards nothing automatically, and its last known state on `main` was red (PLAN-222 owns a valid `-Pe2e` run).

This plan times the audit in a valid run. If its median is more than 120 s, it puts the audit in its own Playwright project that the default local `-Pe2e` run skips, adds a workflow that runs it on every push to `main` and on demand (not a required check, so it never blocks a merge), adds a README status badge, and adds a project skill that tells a session how to read a failure and fix it. If it is 120 s or less, the plan records the numbers and stops.

## Deliverables

Read first: `pm-web-e2e/playwright.config.js`, `pm-web-e2e/package.json`, `pm-web-e2e/pom.xml` (profile `e2e`, `env-mock-port`), `pm-web-e2e/tests/theme-readability.spec.js` (`:31` `DECLARED_VIEWS`, `:62` `GUARD_LOCALES`, `:626-700` the matrix, the baseline read and write helpers near `:80-150`), `pm-web-e2e/tests/helpers/ports.js`, `.github/workflows/integration-tests.yml` and `maven.yml` (the pinned reusable workflows), `doc/design/web-app/theme-readability.adoc`.

1. **The audit is timed in a valid `-Pe2e` run (the decision input)**
 - What:
   - Run the suite as `CLAUDE.md` says: `cd pm-web-app && npm ci`, `./mvnw -q compile -pl pm-mock-runtime -am`, then `PM_MOCK_WEB_PORT=21790 PM_WEB_PORT=21791 ./mvnw verify -Pe2e -pl pm-web-e2e -am`. If PLAN-222 has landed, use its documented path instead. Three runs, one machine.
   - Read the per-spec durations of each run from Playwright's own reporter output (the `json` or `list` reporter that ships with Playwright; add none) and record, per run and as the median, the duration of `theme-readability.spec.js` and of the whole suite; the number of tests the audit runs; and whether it passes. A run that fails for a reason outside the audit (mock start, port) is repeated, not counted.
   - If the audit fails at the base, record the failing tests by name and the cause; a red audit is moved as it is (D2 to D4 do not fix it), and the PR says so.
 - Persona: plan-marshall:persona-integration-tester
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
   - The PR body has `## Timing` with three runs and the median for `theme-readability.spec.js` and for the whole suite, the audit's test count and its pass or fail state, each number taken from the reporter output of a run named by its start time. A median is `unknown` only if three valid runs could not be had, and then D2 to D4 are not done and the PR says which dependency blocks (PLAN-222). Order: none.
2. **If the median is more than 120 s: the audit is its own Playwright project, skipped by the default local run**
 - What: Applies only if D1's median of `theme-readability.spec.js` exceeds 120 s; otherwise D2 to D4 are `not applicable` and the PR says so with the median.
   - In `playwright.config.js` give the existing `chromium` project `testIgnore: /theme-readability\.spec\.js/` and add a second project `theme-readability` with `testMatch: /theme-readability\.spec\.js/` on the same device. The rest of the suite runs exactly as before.
   - A local way to run the audit stays: an npm script `test:theme` (`playwright test --project=theme-readability`) in `pm-web-e2e/package.json`, and a documented Maven property or profile switch that `-Pe2e` honours (the profile already exists; reuse it, add no plugin). The default `-Pe2e` run no longer runs the audit.
   - The committed baseline the audit writes and reads (`theme-readability.spec.js` baseline helpers) is untouched by the split.
 - Persona: plan-marshall:persona-integration-tester
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:lint-config
 - Done when:
   - At the head, `npm run test:theme` in `pm-web-e2e` runs only `theme-readability.spec.js` and reports its full test count (the D1 count), and the default `playwright test --list` no longer lists it while listing every other spec (the count of the other specs equals D1's suite count minus the audit's). `npm run quality` in `pm-web-e2e` is green. Order: none.
3. **If the median is more than 120 s: a workflow runs the audit on `main`, never blocking a merge**
 - What: Applies only if D2 applies.
   - Add `.github/workflows/theme-readability.yml` with `on: push: branches: [main]` and `workflow_dispatch`, and no `pull_request` and no `merge_group` trigger, so it is never part of the merge queue. Pin every action by full commit SHA with a version comment, as the other workflows do. Prefer a reusable workflow of `cuioss-organization` at the SHA the other workflows already use if one runs a Maven profile; otherwise one job: checkout, Java 25, Node (the version `pm-web-app` pins), the registry token env that `maven.yml` sets (`github-token-env: true`'s meaning: the workflow token the server of `.mvn/settings.xml` reads), then the Maven command of D1 restricted to the audit project. Upload the Playwright report as the run's artifact. Permissions `contents: read` only.
   - It is not added to the ruleset's required checks (the repository ruleset is the operator's: the PR says in one line that it must stay non-required, and does not edit rulesets).
   - If the push of a file under `.github/workflows/` is refused for want of the `workflow` scope, that is a blocker: report it with the exact refusal text and the workflow's full text in the PR body for the operator to place.
 - Persona: plan-marshall:persona-integration-tester
 - Skills: pm-dev-frontend:javascript
 - Done when:
   - The workflow file exists at the head, has no `pull_request` and no `merge_group` trigger (a search of the file finds neither), pins every `uses:` by a 40-hex SHA (a search finds no other form), and a `workflow_dispatch` run on the plan's branch (or, if the workflow cannot run from a branch, a run after the merge, read by the lane or reported by the operator) ends green or red with its job duration and the report artifact named in the PR body. A run that cannot be had is `not evidenced` and the PR says so. Order: none.
4. **The status is visible, and a skill says how to check and fix it**
 - What: Applies only if D2 applies.
   - A badge at the top of `README.md` for the workflow of D3 (the standard Actions badge URL of this repository's workflow file, linking to the workflow's runs), with one sentence under it: what the audit guards, that it runs on every merge to `main` and is not a merge condition, and the `npm run test:theme` command for the local run.
   - A project skill `.claude/skills/theme-readability/SKILL.md` (frontmatter `name`, `description`; the layout of the existing `.claude/skills/ui-audit/SKILL.md`, which this plan reads first and does not edit): when to use it (the badge is red, or a view or token changed), how to read the failing run (the artifact, the test name carries view, locale, theme and viewport), how to reproduce one case locally, what a fix is (a token or a rule in the design system, never a widened allowlist: every allowlist entry carries its selector and its reason, `theme-readability.spec.js:642`), and the pointer to `doc/design/web-app/theme-readability.adoc`. It names the files; it copies no code.
   - `doc/design/web-app/theme-readability.adoc` gains the one fact the audit now has: where it runs (a link-only sentence, per ADR 002 `#texts` sections stay link-only), and the sentence in `CLAUDE.md`'s Build list on the Playwright suite names that the audit is run by the `main` workflow and locally with `npm run test:theme`. Both are named in the PR.
 - Persona: plan-marshall:persona-documenter
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Done when:
   - `README.md` carries the badge whose link names the workflow file of D3 (the file name in the badge URL equals the file D3 added), `.claude/skills/theme-readability/SKILL.md` exists with the sections above and names no file that does not exist (a search of each named path finds it), and the `CLAUDE.md` Build sentence and the design page name the same command as D2's npm script. Order: none.

## Standing Constraints

- The audit moves; it does not shrink. No test of `theme-readability.spec.js` is deleted, skipped, loosened or given a retry beyond the config's own, no baseline entry is added to make a red audit green, and no allowlist entry is added without its selector and reason.
- The pull-request gate keeps every check it has today. The unit tests of `pm-web-app` that guard tokens and forced-colours (`tokens.test.ts` and the component tests) stay blocking and are not touched.
- No new dependency and no new plugin. No ruleset, secret or repository setting is edited: what needs one is reported to the operator.
- Web standards of `CLAUDE.md` bind the lines touched in `pm-web-e2e`: ES modules, the flat ESLint config, no timer wait in a test; the scripts `lint`, `format`, `test`, `test:ci-strict` and `quality` stay.
- Where the project analyses its pull requests with Sonar (`resolve` reports `sonar: configured`): an open Sonar finding is fixed in a pushed commit, or DISMISSED ONLY ON THE OPERATOR'S SELECTION — the question tool names each finding key, the progress record records the selection as `operator-selected: {issue-key}: {reason}`, and the chosen key is transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. The lane never records a dismissal of its own, and `sonar-gate --dismissed-keys` is refused. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-finding count at the head: `0` confirmed, or every remaining finding's key selected by the operator; an `undecidable` read blocks.

## Claim Labels

- OBSERVED: no workflow runs the Playwright suite — `.github/workflows/` holds `dependabot-auto-merge.yml`, `dependency-review.yml`, `integration-tests.yml` (`verify -Pintegration-tests`), `maven.yml` and `scorecards.yml`; `epic.md` records `-Pe2e` "not run by CI" (the PLAN-185 landing).
- OBSERVED: the Playwright config runs one worker, no full parallelism, two retries in CI, a 30 s test timeout and one `chromium` project (`pm-web-e2e/playwright.config.js:7-31`).
- OBSERVED: the audit is 1258 lines, reads and writes a committed baseline, and runs a matrix of themes (`light`, `dark`) and viewports (`theme-readability.spec.js:626-700`) beside per-view locale checks (`:62`, `:92`).
- OBSERVED: the whole `-Pe2e` suite takes about 7 minutes (`CLAUDE.md`, Build).
- HYPOTHESIS: the audit alone takes more than 120 s — unmeasured; D1 decides (verify-at-outline). It is the largest spec by line count, and the 7 minutes cover about 40 specs.
- HYPOTHESIS: the lane's token can push a file under `.github/workflows/` — confirm by the push; a refusal is the D3 blocker above.
- HYPOTHESIS: `cuioss-organization` offers no reusable workflow that runs a Maven profile with a Playwright browser — confirm at the pinned SHA's `.github/workflows/` (verify-at-outline); if one exists, D3 uses it.
- HYPOTHESIS: Playwright's browsers are installable on `ubuntu-latest` through the `playwright install` the project's scripts already call or the frontend plugin runs — confirm in the D3 run (verify-at-outline).
- Verify-first clause: settle the timing (D1) before touching any file; a median of 120 s or less ends the plan.

## Expected Surface

- OBSERVED: `pm-web-e2e/playwright.config.js`
- OBSERVED: `pm-web-e2e/package.json`
- OBSERVED: `pm-web-e2e/tests/theme-readability.spec.js`
- OBSERVED: `.github/workflows/theme-readability.yml` (new file)
- OBSERVED: `README.md`
- OBSERVED: `.claude/skills/theme-readability/SKILL.md` (new file)
- OBSERVED: `doc/design/web-app/theme-readability.adoc`
- OBSERVED: `CLAUDE.md`
- HYPOTHESIS: `pm-web-e2e/pom.xml` (only if the Maven profile needs a property to select the project; verify-at-outline)

## Dependencies and Sequencing

- Depends on: PLAN-222 (a valid `-Pe2e` run: fresh mock and dependencies) must have landed before D1 can give a trustworthy median; PLAN-222 is running. `corpus cross-check` also names four files shared with PLAN-222 (`CLAUDE.md`, `pm-web-e2e/package.json`, `pm-web-e2e/playwright.config.js`, `pm-web-e2e/pom.xml`), so the dependency doubles as the sequencing: emit this plan only after PLAN-222 has landed, and read its landed version of those files first.
- Overlaps with: PLAN-205 and PLAN-211/72 only through `doc/design/web-app/theme-readability.adoc` (a doc-only overlap never blocks); PLAN-85 and PLAN-209 touch tokens the audit reads, not the files here.
- Adjacent to: PLAN-229 (parallel unit tests: `pm-web-e2e` is not touched there) and PLAN-231 (duplication: the audit's own duplication is out of its scope).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-230-e2e-theme-readability-ci-only.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

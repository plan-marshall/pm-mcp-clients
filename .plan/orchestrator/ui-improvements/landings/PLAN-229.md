# Landing Analysis: PLAN-229 — The Test Run, Parallel and Measured

epic: ui-improvements
workstream: WS-01
pr: #678 (merge commit `b7d5892f`, parent `51605dcb`)

> Landing record for PLAN-229 `test-run-parallel-and-measured`, a runbook-lane plan (sender `rb-229-test-run-parallel-and-measured`, message `…-001.md`, created 2026-12-02T19:30:57Z). Written after the message was checked against git, `gh` and the merged tree (the message is a lead, never a fact). 25 files, +315/−352. A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the contested points (the workflow failure, the config split, the workflow file) and they hold.
> **The headline: the lane's own grade is right: `deliverables_done=5` of 6. D1-D4 and D6 are met; D5 (the theme-readability audit moved out of the default `-Pe2e`) is met on its Done-when lines but its objective is not: the audit now runs nowhere, because the new main-only workflow failed on its first run (`Theme Readability Audit`, run `46951945513`, conclusion `failure`; the lane names `@playwright/test` 1.50.0 on `ubuntu26.04`). No MAJOR defect. The CI effect is smaller than the PR body says: `build (25)` is slower at the final head.**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 — baseline and hazard inventory | met | eight hazard classes match the leaf's own searches (system properties, `System.in`, fixed ports, full-screen timing, log capture and others); the PR's hazard table has small misstatements |
| D2 — parallel JUnit 5 class execution in `pm-api`, `pm-mock-runtime`, `pm-operator` | met literally | `junit-platform.properties` in the three modules (`enabled=true`, `mode.default=same_thread`, `mode.classes.default=concurrent`); `@ResourceLock` on `ExitCodesTest`, `PicocliLanguageTest`, `PmOperatorTest`, `RefusalStreamTest`, `StartDialogueTest`; `@Isolated` on `SystemFullScreenTest`; `--web-port 0` in `StartStopScriptsTest` with a connected-socket check. The "5/5 green runs" are not verifiable by reading and predate the final head |
| D3 — audit of four suites | partial on depth | most top classes sit in bulk "distinct" rows; `RefusalStreamTest` against `ExitCodesTest` is not examined; the `PmOperator.java:252-256` citation is the interrupt branch, not the refusal-exit mapping |
| D4 — duplicate groups consolidated | met | 36 removals (23 `pm-operator`, 2 `pm-mock-runtime`, 0 `pm-api`, 11 `pm-web-app`) are true duplicates; `PmOperatorTest`, `ClientCommandTest`, `MockRuntimeCliTest` are parameterised without losing an invocation; `ReadVerbExitCodesTest` derives its excluded 500 cases from `ExitCodesTest.http500RefusalCommandForms` (one input-class difference: the unknown-code body became the `internal_fault` body) |
| D5 — theme audit timed and split off | **PARTIAL (the lane's own grade, confirmed)** | median 200.16 s over three runs (above the 120 s bar); `playwright.config.js` adds the `theme-readability` project only on `PM_E2E_INCLUDE_THEME=1` or `--project=theme-readability` in argv (re-read, `:8-26`); `pom.xml` takes `-Dplaywright.project`; `.github/workflows/theme-readability.yml` (`push: [main]`, `workflow_dispatch`, SHA-pinned). The default run was checked by `--list` only (365 tests, 36 files), not run. **The workflow is red (`gh run view 46951945513`: failure).** |
| D6 — README, skill, design link, CLAUDE.md | met | paths exist; the text says the audit runs on `main`, which is not true today |

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. D5 is the one deliverable whose objective is open; the lane graded it and reported the red run.

### Layer 2 — Implemented
- The 25 files match the Expected Surface; no stray production edit; no dead code.
- New coupling (minor): a form dropped from `ExitCodesTest.http500RefusalCommandForms` silently loses its 500 case in `ReadVerbExitCodesTest` too; the match is exact argv equality (both sides use the same plan id).
- The test count (5,548 Java tests after the removals) and the coverage deltas are the lane's measurements; not confirmable by reading.

### Layer 3 — Correct
No MAJOR defect.
- L3-1 (medium, INFER, latent): `ChatProposalsTest` and `MockRuntimeExtensionLoggingTest` use `@EnableTestLogger` / `LogAsserts`, whose capture is global per JVM, and run concurrently with no lock; a class logging through the same logger while an assertion runs gives a rare flake or a false "no log" pass. The hazard is missing from the D1 inventory. Fix: a shared `@ResourceLock` key on the log-asserting classes.
- L3-2 (minor): `Resources.SYSTEM_PROPERTIES` locks serialise about 90 s of tests; the injected browser opener already makes the property redundant in at least two classes (INFER).
- L3-3 (minor): the custom lock key `"system.in"` matches no JUnit constant: it locks only classes that all use the same key; no comment says so.
- L3-4 (minor): other timing-sensitive full-screen or Awaitility tests are not isolated (INFER); `@Isolated` on `SystemFullScreenTest` has no comment.
- L3-5 (minor): the `junit-platform.properties` files in `src/test/resources` apply to failsafe ITs too.
- L3-6 (minor): generator-seed safety under parallel runs is evidenced by runs only.
- L3-7 (minor): the `PM_E2E_INCLUDE_THEME` and argv sniffing in `playwright.config.js` is undocumented (CodeRabbit accepted it as an intentional opt-in).
- L3-8 (minor): the workflow's `reports-folder` lists `pm-web-e2e/test-results`, which probably does not exist (output goes to `target/` via `PLAYWRIGHT_OUTPUT_DIR`); `-am` re-runs the upstream unit tests; no `concurrency` group.
- L3-9 (minor): the workflow is red on every push to `main` until fixed: the badge is red and notifications fire. It stays a non-required check (no `pull_request` or `merge_group` trigger, so the merge queue is not at risk).
- Safe: permissions `contents: read`; the reusable workflow pinned by a full SHA; `-Pe2e` scripts `lint`, `format`, `test`, `test:ci-strict`, `quality` kept.

### Conformance to the Project's Own Rules
- JUnit 5 only, no Mockito, `@EnableGeneratorController` kept, no timer wait. Sonar: `sonar_open_new_issues=0`, quality gate ok (the lane's read; not re-read).
- One CodeRabbit review (after five quota refusals); seven threads, all replied and resolved; Sourcery refused (optional).
- `complete: false` on `total_tokens` (`unknown`); harness `antigravity`, `plugin_version` 0.1.0.

## Declaration Currency

Staged or running specs that name a file or a fact this merge changed (informational; each re-grounded at emission):
- PLAN-228: `RefusalStreamTest` (now `@ResourceLock`, +3 lines) and `ConfigCommandTest` (+42); a test that sets a global takes the lock its siblings use. Its header carries the note since 2026-12-02.
- PLAN-72 (parked): five path overlaps (`theme-readability.adoc`, four `pm-web-app` view tests: `Devices.scenarios.test.ts`, `OnboardingView.test.ts`, `PairingView.scenarios.test.ts`, `SettingsView.scenarios.test.ts`); its "about 7 min" for the Playwright suite is stale. Re-ground before it unparks.
- PLAN-73 (text guard), PLAN-74, PLAN-85 (`SettingsView.scenarios.test.ts`), PLAN-211 (`OnboardingView.test.ts`), PLAN-226 (`theme-readability.adoc`; its D5 edits the Automated Verification Matrix of the same file), PLAN-140 and PLAN-219 (`StartDialogueTest.java`), PLAN-48 (`PmOperatorTest`, `ReadVerbExitCodesTest`).
- PLAN-216 (semantic): the default `-Pe2e` no longer runs `theme-readability.spec.js`, whose selectors it names (`:274-280,670-679,796-798`); a selector regression there is not caught by the blocking build. Run it with `-Dplaywright.project=theme-readability`.
- `CLAUDE.md` was updated by the merge and no longer carries a timing ("without the theme-readability audit", `CLAUDE.md:44`); the leaf's INFER that it still says "about 7 min" was wrong (re-read 2026-12-02).

## Metrics and Anomalies

- The PR body's "CI effect" section quotes older heads (`9d2325c5`, `b9b1925a`) and flatters the result. At the final head `1df4b67e` (run `46942431695`), checked with `gh` by the leaf: `build (25)` 916 s against 730 s baseline (+25 %, slower), `build (27)` 751 s against 765 s (−2 %), `sonar-build` 1085 s against 1320 s (−17.8 %). The local −62 % to −72 % compares against a contended baseline. Parallel execution may not help on a 4-core runner (INFER; the runner's core count is `unknown`).
- `onboarding.spec.js:168` fails in the full `-Pe2e` suite (the lane's finding; it came with `f93315fb`, PLAN-206).
- Two items the lane marks "not evidenced": a pre-merge `workflow_dispatch` (404) and a full default `-Pe2e` run after the config split.

## Routing and Merge Behavior

Merged through the queue as #678 at `b7d5892f`; the ledger #680 (`51605dcb`) landed just before without touching a non-ledger file.

## Reconciliation Actions

- [x] queue `PLAN-229` → shipped, row stamped (`pr` 678, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the red workflow (D5), L3-1, the stale CI-effect text
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged):
1. Repair the theme-readability workflow: bump `@playwright/test` (1.50.0) or pin `ubuntu-24.04` in the reusable workflow (a `cuioss-organization` change); fix `reports-folder`. A small plan of its own; until then the audit is unrun anywhere.
2. `@ResourceLock` for the log-asserting classes (L3-1), a tests-only change; with the comment on the `"system.in"` key (L3-3).
3. Correct the PR text's CI effect; decide whether the `build (25)` +25 % is acceptable.
4. Re-ground PLAN-72 and PLAN-228 (done for 228); a note to PLAN-216 and PLAN-226.

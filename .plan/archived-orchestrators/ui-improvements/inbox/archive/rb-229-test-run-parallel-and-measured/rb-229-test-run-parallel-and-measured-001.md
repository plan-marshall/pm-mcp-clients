envelope_version=1
sender_type=plan
sender_id=rb-229-test-run-parallel-and-measured
epic=ui-improvements
kind=landing
created=2026-12-02T19:30:57Z

# PLAN-229 landing

```landing-facts
schema=landing-facts/1
plan_id=rb-229-test-run-parallel-and-measured
epic=ui-improvements
pr=#678
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=5
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2210
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## Deliverables

**D1 — baseline and shared-state hazard inventory recorded (record-only at `3cd2db64`) — MET**

- Baseline `surefire:test` (`maven-2026-12-01-192927.log`): `pm-api` 237 s (1,522 tests, 94.48% / 80.73%), `pm-mock-runtime` 404 s (1,025 tests, 93.80% / 80.82%), `pm-operator` 1,005 s (3,001 tests, 94.51% / 82.16%); 10 local cores (`ubuntu-latest` core count: `unknown`).
- Inventoried all 8 hazard classes + `@EnableGeneratorController` verified thread-safe across 5 parallel runs.

**D2 — parallel JUnit 5 class execution enabled across `pm-api`, `pm-mock-runtime`, and `pm-operator` (`63595ee1`, `b9b1925a`, `1df4b67e`) — MET**

- Added `junit-platform.properties` to `pm-{api,mock-runtime,operator}/src/test/resources/`; added `@ResourceLock` (`ExitCodesTest`, `PicocliLanguageTest`, `PmOperatorTest`, `RefusalStreamTest`, `StartDialogueTest`), `@Isolated` (`SystemFullScreenTest`), and ephemeral `--web-port 0` with explicit connected socket check (`StartStopScriptsTest`).
- 5/5 consecutive green verify runs preserved all 5,548 Java tests with `0.0` pt `-Pcoverage` delta (`maven-2026-12-02-060321.log`). Measured `pm-web-app` uncontended `test:ci` 77.01 s / `test:coverage` 245.57 s (`vite.config.ts:162-166`).
- Measured CI effect (`1df4b67e` run `46942431695` vs `46648886763` baseline): `sonar-build` `1,085 s` (`970 s` at `9d2325c5`, `863 s` at `b9b1925a`) vs `1,320 s` baseline (`-17.8%` to `-34.6%`); `build (27)` `751 s` vs `765 s` (`713 s` at `b9b1925a`, `908 s` at `9d2325c5`); `build (25)` `916 s` vs `730 s` (`814 s` at `b9b1925a`, `912 s` at `9d2325c5`).

**D3 — four suites audited for redundant/same-aspect tests (`.plan/temp/rb-229-test-run-parallel-and-measured/d3-audit.md`) — MET**

- Ranked all 4 suites and documented every audited group against verified production `file:line`.

**D4 — proven duplicate groups consolidated (`4fd137a8`..`85df5e06`, `b9b1925a`, `11df98fa`) — MET**

- Removed 36 redundant tests (`23` in `pm-operator`, `2` in `pm-mock-runtime`, `0` in `pm-api`, `11` in `pm-web-app`) and parameterized `PmOperatorTest` (`@EnumSource`), `ClientCommandTest`, and `MockRuntimeCliTest`; `ReadVerbExitCodesTest` derives its excluded 500 cases from `ExitCodesTest.http500RefusalCommandForms(PLAN_ID)`.
- All 5 top-reduction `mutation-after` revert checks failed retained tests; `-Pcoverage` verified (`0.0` / `+0.01/+0.06` pt delta); plain Java verify (`maven-2026-12-02-071157.log`): `571 s` (`-65%` vs `1,653 s` baseline) and `pm-web-app` `test:ci` 60.03 s / `test:coverage` 75.31 s (`npm-2026-12-02-070457.log`).

**D5 — `theme-readability` audit timed (> 120 s) and moved to standalone Playwright project and `main`-only workflow (`86969819`, `b9b1925a`) — PARTIAL**

- 3 valid `-Pe2e` runs on `21790`/`21791`: median `200.16 s` (Runs 1–3: `233.83 s`, `200.16 s`, `188.95 s`; 192/192 passed; pre-existing `onboarding.spec.js:168` failed in full suite from `f93315fb`).
- Split `pm-web-e2e/playwright.config.js`, added `test:theme` in `pm-web-e2e/package.json` (`192 passed` live in `npm-2026-12-02-075423.log`; default `npx playwright test --list` lists `365` tests across `36` files), updated `pm-web-e2e/pom.xml`, and added `.github/workflows/theme-readability.yml` (`push: branches: [main]` + `workflow_dispatch`, SHA-pinned `@62f33838540c8f837a66de6c3d0dd644c0f3d5da`).
- Conservative gaps: `npm run format:check` fails only on 13 pre-existing untouched `tests/*.spec.js` files on `main`; after splitting the config, default `test:e2e` was verified via `--list` (`365`), `npm run lint`, `npm run test:ports-guard`, and `npm run test:ci-strict` rather than another full local E2E run (`not evidenced`); pre-merge `workflow_dispatch` returned HTTP 404 (`not evidenced`), and post-merge `theme-readability.yml` push run `46951945513` on `main` (`b7d5892f`) triggered cleanly and failed in `Install Playwright browsers` (`Error: ERROR: Playwright does not support chromium on ubuntu26.04-x64` for `@playwright/test` `1.50.0` on `ubuntu-latest`).

**D6 — README badge, troubleshooting skill, design link, and CLAUDE.md (`b841c0ce`, `88eb7eeb`, `b9b1925a`, `11df98fa`, `1df4b67e`) — MET**

- Updated `README.md`, `.claude/skills/theme-readability/SKILL.md` (with subshell `cd` blocks, `stop.sh` note, and line `589`/`642` pointers), `doc/design/web-app/theme-readability.adoc` (link-only), and `CLAUDE.md` (preserving `PLAN-222` `#660`).

## Gates & Checks

- Local full reactor `./mvnw verify` on final pushed head `1df4b67e`: `BUILD SUCCESS` across all 8 modules (`21:03 min` under concurrent machine load).
- Targeted verification on final fixes: `ExitCodesTest` + `ReadVerbExitCodesTest` (`145/145`, `0` failures); `StartStopScriptsTest` (`3/3`, `0` failures).
- GitHub CI on `1df4b67e` (`46942431695`, `46942438937`): `overall_status: success` (all 19 checks passed/skipped as designed); merge-queue run `46948241245`: `completed` / `success`.

## Review & Sonar Disposition

- **CodeRabbit (`required`):** Quota-refused on attempts #1–#5 (`08:57Z`–`15:08Z`), silent during GitHub incident on #6 (`16:40Z`), accepted `@coderabbitai full review` at `16:51Z` and reviewed `9d2325c5` (`PRR_kwDOVBOtss8AAAABbuXmsA`: 3 inline threads + 1 review-body note) and incremental `6e8590e0` (`PRR_kwDOVBOtss8AAAABbvJdmA`: 3 inline threads, accepted our `theme-readability.yml` rationale).
  - `6a80ae248b029bf66fb756da` (`PRRT_kwDOVBOtss6-u_xL`): fixed in `11df98fa`, replied & resolved.
  - `c5c2b86e3a930b94535e58dd` (`PRRT_kwDOVBOtss6-u_xU`): `wontfix` (reusable workflow `test` job narrows permissions to `contents: read` like `integration-tests.yml`, public packages resolve cleanly), replied & resolved; CodeRabbit accepted.
  - `68b304cbf59688d1559feb04` (`PRRT_kwDOVBOtss6-u_xg`): fixed in `11df98fa` (`ExitCodesTest.http500RefusalCommandForms`), replied & resolved.
  - `830651c647578cad03d96650` (review-body minor): `wontfix` (intentional opt-in so default/wildcard Playwright runs skip >120 s audit).
  - `7ceb525300a33abac85656fe` (`PRRT_kwDOVBOtss6-wbhF`): fixed in `1df4b67e`, replied & resolved.
  - `c86db5ecb9b5c911be6b3be8` (`PRRT_kwDOVBOtss6-wbhO`): fixed in `1df4b67e`, replied & resolved.
  - `0fa95b78a56cc9d87f38332b` (`PRRT_kwDOVBOtss6-wbhZ`): fixed in `1df4b67e`, replied & resolved.
- **Sourcery (`optional`):** Refused on weekly 250k diff-char budget (`1d4h`).
- **SonarQube Cloud (`plan-marshall_pm-mcp-clients`):** Fixed `java:S1481` (`AaI2BaincEptUphT843D`) at `9d2325c5`; read at `1df4b67e`: `0` confirmed open issues/hotspots (`analysis_revision == head_revision == 1df4b67e`), `quality_gate_status=ok`.

## Mailbox & Spec Sync

- Checked orchestrator mailbox 3 times (`rb-229-test-run-parallel-and-measured`); received `orchestrator-ui-improvements-001.md` (`PLAN-222` `#660` landed on `main`) and merged `origin/main` twice (`88eb7eeb` preserving `PLAN-222` in `CLAUDE.md`, `6e8590e0` merging `PLAN-224` `#676` + ledger `#679`). Ledger commit `51605dcb` (`#680`) landed on `main` immediately before enqueue without touching any non-ledger files and PR #678 merged cleanly via the merge queue as `b7d5892fe912d6373a5662a6c846fb81a21d966c`.

## Merge & Cleanup

- Merged PR #678 via GitHub merge queue to `main` at `b7d5892fe912d6373a5662a6c846fb81a21d966c` (`merge_group` run `46948241245`, `conclusion: success`).
- Removed `.plan/local/worktrees/229-test-run-parallel-and-measured`, pruned `chore/229-test-run-parallel-and-measured` locally and remotely, and pulled `main` to `b7d5892fe912d6373a5662a6c846fb81a21d966c` cleanly.
- Reminder: keep `.github/workflows/theme-readability.yml` checks non-required in the repository ruleset. Follow-up needed for post-merge run `46951945513` failure: bump `@playwright/test` (`1.50.0`) or pin `ubuntu-24.04` in `reusable-maven-integration-tests.yml` because `ubuntu-latest` (`ubuntu26.04-x64`) is unsupported by Playwright `1.50.0`.

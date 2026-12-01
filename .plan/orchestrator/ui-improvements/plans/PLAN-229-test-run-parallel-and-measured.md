# PLAN-229: The Test Suites Run in Parallel, Measured Before and After

epic: ui-improvements
workstream: WS-01

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-12-01 on the operator's question "is there a sensible way to optimise test duration?" and the word "the duplication and parallelisation issue are the interesting ones; Sonar stays as it is but would benefit from parallel optimisation".
> This spec is SELF-SUFFICIENT. **It adds no dependency and no plugin**: it sets a JUnit Platform property file and, only if the measurement says so, an existing surefire parameter. Numbers are from the run of `main` at `f93315fb` (GitHub run 46648886763).

## Objective

Every pull request runs the same unit suites three times: on JDK 25 (730 s of the job), on JDK 27 (765 s) and in the Sonar job with JaCoCo (1320 s, the critical path of the merge queue). Inside each run the suites execute one test class after another in one JVM: the effective POM of `pm-operator` carries no parallel, fork or reuse setting, and no module has a `junit-platform.properties`. The tests are about 10 of the 12 plain minutes: `pm-operator` surefire 327 s (3001 tests), `pm-web-app` vitest 109 s, `pm-mock-runtime` surefire 105 s (1025 tests), `pm-api` surefire 68 s (1522 tests).

This plan measures first, then lets the classes of `pm-operator`, `pm-mock-runtime` and `pm-api` run concurrently where they are safe, locks or isolates the ones that are not, and reports what the pull request's own CI run shows against the baseline. The Sonar job is left as it is (same command, same gate); it gains from the shorter test phase because JaCoCo runs inside the same surefire execution.

## Deliverables

Read first: `CLAUDE.md` (Build, Code Standards), `doc/developer/` of each module for how its tests are built, and the baseline in this section.

1. **The baseline and the hazard inventory are recorded before anything changes**
 - What:
   - On a checkout of `origin/main` at the plan's base sha, run `./mvnw verify -pl pm-api,pm-mock-runtime,pm-operator -am` and read, per module, the `surefire:test` duration and the test count (Maven's own timestamps in the build log; no tool is added). Record them, with the machine's core count, in the PR body under `## Baseline`.
   - Record the core count of the CI runner too, if the run log of the PR's `Maven Build` job shows it (it names the runner image); if not, say `unknown`, and add no step to the workflow to find out. The core count bounds the gain: a two-core runner cannot go much past 2x.
   - Inventory the shared state that makes a class unsafe to run beside another, by reading the test sources of the three modules, and record one line per class that has any of it: `System.setProperty`/`clearProperty`/`setOut`/`setIn`/`setErr`; a fixed TCP port or a stub server (`ServerSocket`, `StallingSocketProxy`, `FakeRuntimeServer`, `MockHttpServer`); a non-constant `static` field; the process working directory or a fixed path outside `@TempDir`; `Locale.setDefault`; and the generator seed of `@EnableGeneratorController` (213 classes carry it). Name for each whether it is safe as is, needs `@ResourceLock("<key>")`, or needs `@Isolated`.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-core
 - Done when:
   - The PR body has `## Baseline` with, for each of the three modules, the surefire duration and the test count at the base sha, and `## Hazards` with one line per class from the inventory; the line count equals the number of classes the searches for `System\.(setProperty|clearProperty|setOut|setIn|setErr)`, `ServerSocket`, `Locale\.setDefault` and a non-constant `static` field find in `src/test` of the three modules, and a class found by a search and not listed fails the criterion. Order: none (a record).
2. **`pm-operator` runs its test classes concurrently**
 - What:
   - Add `pm-operator/src/test/resources/junit-platform.properties` with `junit.jupiter.execution.parallel.enabled=true`, `junit.jupiter.execution.parallel.mode.default=same_thread` and `junit.jupiter.execution.parallel.mode.classes.default=concurrent`: classes run beside each other, the methods of one class stay on one thread, so a class's `@BeforeEach` state and `@Nested` order are unchanged. The parallelism is the default dynamic (the core count); do not hard-code a thread number.
   - Every class the D1 inventory marks gets the minimal fix: `@ResourceLock("<key>")` (with `Resources.SYSTEM_PROPERTIES`, `SYSTEM_OUT`, `SYSTEM_ERR` or a named key), `@Isolated`, or a per-test free port and `@TempDir` instead of a fixed path. Nothing is weakened: no test is deleted, disabled or given a retry, and no `Thread.sleep` is added.
   - If the generator seed of `@EnableGeneratorController` is process-global and makes concurrent classes see each other's values or fail reproducibility, say so in the PR and resolve it in the smallest way the library offers (a lock key on the affected classes, or `same_thread` for them). Do not change the generator library.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-core, pm-dev-java:junit-integration
 - Done when:
   - At the head, `./mvnw verify -pl pm-operator -am` is green five times in a row on the lane's machine (record the five runs); the test count at the head equals the baseline count of D1 (no test lost or added); and a search of `pm-operator/src/test` for the hazards of D1 finds every listed class carrying its lock, isolation or the stated reason. Order: none.
   - The `surefire:test` duration of `pm-operator` at the head is at least 25 % below the D1 baseline measured on the same machine, or the PR states the measured numbers and the reason it is not (core count, a dominating serial class named by its time) and proposes the next step. A gain below 25 % is a result, not a failure; a flaky run is a failure.
   - `./mvnw verify -Pcoverage -pl pm-operator -am` at the head is green and the instruction and branch coverage of `pm-operator` is not lower than at the base sha by more than 0.1 point (JaCoCo's agent and parallel classes are compatible; the run proves it). Order: none.
3. **`pm-mock-runtime` and `pm-api` run their test classes concurrently, the same way**
 - What: D2's file, lock and isolation rules for the two modules (`pm-mock-runtime/src/test/resources/junit-platform.properties`, `pm-api/src/test/resources/junit-platform.properties`). `pm-exec` (87 tests) and `pm-relay` (26 tests) are left alone: their durations are 5 s each. The hazard classes of `pm-mock-runtime` carry the stub servers and scenario files (`MockHttpServerTest`, `StartStopScriptsTest`, the `*ScenarioTest` classes); of `pm-api` the fake runtime server and the process-spawning classes (`FakeRuntimeServer`, `OnDemandStartTest`, `SpawnPlanTest`, `MachinePathsTest`). These names are leads from a search, not the inventory: D1's inventory decides.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-core
 - Done when:
   - At the head, `./mvnw verify -pl pm-mock-runtime,pm-api -am` is green five times in a row, the test counts equal the D1 baseline, every hazard class of D1 in the two modules carries its lock, isolation or reason, and the surefire durations are reported against the baseline as in D2 (at least 25 % below, or the numbers and the reason). Coverage is not lower than the base by more than 0.1 point per module. Order: none.
4. **The effect is read in CI and the web suite is checked for the same lever**
 - What:
   - Read the duration of the PR's `Maven Build` jobs (`build (25)`, `build (27)`, `sonar-build`) at the final head from `ci` (`gh`-free: the CI abstraction) and put them beside the baseline of this spec (730 s, 765 s, 1320 s at run 46648886763) in the PR body under `## CI effect`. The Sonar job is not changed: same command, same gate, same project key.
   - For `pm-web-app`, read `vite.config.ts`'s `test` block and `package.json`'s `test:ci` and `test:coverage` scripts. Vitest runs test files in parallel workers by default; record whether this project overrides that (pool, `maxWorkers`, `fileParallelism`, `isolate`) and the plain and coverage durations (109 s plain, about 148 s with coverage in the Sonar job). Change nothing in `pm-web-app` unless a measured setting is clearly worse than the default and the change is one line; otherwise record the finding.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-frontend:jest-testing, pm-dev-frontend:javascript
 - Done when:
   - The PR body has `## CI effect` with the three job durations at the head and the baseline beside them, and `## Web suite` with the vitest settings read and the two durations. The Sonar job's durations are read at the head with `sonar-build` green and the quality gate unchanged (no `sonar.*` property differs from `main`). Order: none.

## Standing Constraints

- Measure, do not assume: every claim of a gain carries the two numbers it compares, taken on the same machine (and, for CI, the same job on `main` and on the head). A number the lane could not read is `unknown`, never estimated.
- No test is deleted, disabled, weakened or retried by this plan; the test count of each module at the head equals the base. (Removing duplicated tests is PLAN-231's work, after this plan.)
- No new dependency and no new plugin (`CLAUDE.md`). A surefire parameter of the existing plugin (`forkCount`, `reuseForks`) is allowed only if the JUnit-level setting measured worse, and the PR names the measurement. The JaCoCo `argLine` (`@{argLine}`) stays as the parent POM sets it.
- A lock is the smallest one: prefer a per-test resource (a free port, a `@TempDir`) over a lock, and a lock over `@Isolated`, and `@Isolated` over turning the module back to sequential.
- Test code standards of `CLAUDE.md` bind the lines the plan touches: JUnit 5 only, `@DisplayName`, AAA, no Mockito, `Generators` for input, `@EnableGeneratorController` where input is generated.
- Where the project analyses its pull requests with Sonar (`resolve` reports `sonar: configured`): an open Sonar finding is fixed in a pushed commit, or DISMISSED ONLY ON THE OPERATOR'S SELECTION — the question tool names each finding key, the progress record records the selection as `operator-selected: {issue-key}: {reason}`, and the chosen key is transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. The lane never records a dismissal of its own, and `sonar-gate --dismissed-keys` is refused. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-finding count at the head: `0` confirmed, or every remaining finding's key selected by the operator; an `undecidable` read blocks.
- A flaky result at any of the five runs of D2 or D3 is a blocker to report, not a pass: the lane isolates the class it found and runs the five again.

## Claim Labels

- OBSERVED: the three modules have no `junit-platform.properties` and no parallel, fork or reuse setting — the effective POM of `pm-operator` (`help:effective-pom`, 2026-12-01) shows only `argLine` entries for surefire, and `find pm-operator/src/test -name junit-platform.properties` finds nothing.
- OBSERVED: the plain `Maven Build` of `f93315fb` spends its time in the test phase — `pm-operator surefire:test` 327 s, `pm-web-app npm-test` 109 s, `pm-mock-runtime surefire:test` 105 s, `pm-api surefire:test` 68 s, the rest under 40 s each (the timestamps of the run log, run 46648886763, job `build (25)`).
- OBSERVED: the Sonar job runs the same suites with JaCoCo and is the critical path — `sonar-build` 1320 s, `pm-operator` 9:18 against 5:34 plain, `pm-api` 2:34 against 1:20, `pm-mock-runtime` 2:55 against 1:50, `pm-web-app` 3:50 against 3:04 (same run).
- OBSERVED: `@EnableGeneratorController` is on 105 classes of `pm-operator`, 58 of `pm-mock-runtime`, 50 of `pm-api` (`git grep -l`, 2026-12-01); `LogAsserts`/`EnableTestLogger` is on 2 classes of `pm-mock-runtime` and none elsewhere.
- HYPOTHESIS: class-level concurrency is safe for most classes, because each test builds its state from `@TempDir` (62 of the 197 `pm-operator` test files use it) — confirm or refute by the D1 inventory (verify-at-outline).
- HYPOTHESIS: `@EnableGeneratorController`'s seed state is per-thread or per-class and does not leak between concurrent classes — confirm at `de.cuioss.test:cui-test-generator` (the controller extension) and by running the five green runs (verify-at-outline). A refutation limits D2 and D3 to the lock the library needs.
- HYPOTHESIS: the private repository's `ubuntu-latest` runner has two cores, which bounds the CI gain (a GitHub fact, not read here) — confirm in the run log or record `unknown`.
- HYPOTHESIS: `pm-operator`'s time is spread over many classes and not dominated by one serial class (the largest leaf classes are 5 to 10 s, `Tests run` lines of the Sonar job log) — confirm with the per-class times at the head (verify-at-outline).
- Verify-first clause: settle the generator-seed hypothesis and the hazard inventory before scoping D2; a refutation loops back to the lock design, not to dropping the plan.

## Expected Surface

- OBSERVED: `pm-operator/src/test/resources/junit-platform.properties` (new file)
- OBSERVED: `pm-mock-runtime/src/test/resources/junit-platform.properties` (new file)
- OBSERVED: `pm-api/src/test/resources/junit-platform.properties` (new file)
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ExitCodesTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/PicocliLanguageTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/ReadVerbExitCodesTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/RefusalStreamTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/StartTestSupport.java` (a search hit for system properties, standard streams or ports; the inventory decides which of them change)
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/http/MockHttpServerTest.java`, `pm-mock-runtime/src/test/java/de/planmarshall/mock/cli/StartStopScriptsTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/testsupport/FakeRuntimeServer.java`, `pm-api/src/test/java/de/planmarshall/api/runtime/OnDemandStartTest.java`, `pm-api/src/test/java/de/planmarshall/api/posix/SpawnPlanTest.java`, `pm-api/src/test/java/de/planmarshall/api/MachinePathsTest.java`

## Dependencies and Sequencing

- Depends on: none. It can run beside the web plans.
- Overlaps with: PLAN-231 (the duplication plan edits the same test trees: run PLAN-231 after this plan has landed, so its measurements start from the parallel suite); the in-flight and staged CLI plans (PLAN-224, 225, 228, 140) edit `pm-operator` tests: this plan adds property files and annotations on a few named classes only, so the overlap is small and a conflict is resolved by keeping both.
- Adjacent to: PLAN-222 (the `-Pe2e` run and `pm-web-e2e`): untouched here. The Sonar job and the `cuioss-organization` workflow are not changed.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-229-test-run-parallel-and-measured.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

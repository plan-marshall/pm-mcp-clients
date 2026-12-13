# PLAN-231: The Same Aspect Is Checked Once: An Audit of the Test Suites, Then the Consolidation It Justifies

epic: ui-improvements
workstream: WS-01

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-12-01 on the operator's idea "check for duplication: are the same code aspects checked multiple times without sensible gain?" and the word that duplication is one of the two interesting levers (the other is PLAN-229).
> This spec is SELF-SUFFICIENT. **It adds no dependency and no plugin.** It deletes or merges a test only against the evidence rule below; it never trades a guard for time.

## Objective

The unit suites hold 3001 tests in `pm-operator`, 1522 in `pm-api`, 1025 in `pm-mock-runtime` and 3877 in `pm-web-app`. Several of the largest `pm-operator` classes check one contract through many verbs: `OperatorGateScopeTest` ("the operator gate on act paths", 179 tests, 9.4 s), `ReadVerbExitCodesTest` (79 tests, 8.2 s) beside `ExitCodesTest` (885 lines) and `RefusalStreamTest`, and a command-by-command family (`ConfigCommandTest` 74, `QuestionsCommandTest` 48, `ProjectCommandTest` 46, `RolesCommandTest` 33). Whether those are the same aspect checked many times without gain, or one aspect per verb that each earns its test, is not known: nobody has read them against each other.

This plan reads them (an audit, with an evidence rule for what counts as a duplicate), then consolidates only what the audit proves redundant, in the form that keeps every distinct assertion: one parameterised test over a derived set, one shared helper, or the removal of a test whose every assertion another retained test makes. The result is reported in test count, time and coverage, before and after.

## Deliverables

Read first: `CLAUDE.md` (Code Standards: JUnit 5, `@ParameterizedTest` for 3 or more variants, `Generators`, no Mockito), `doc/developer/` of `pm-operator`, `doc/adr/002*` (tests never read `.adoc`), `landings/PLAN-139.md` (a lane deleted a test under a "style" subject: that is the failure this plan must not repeat) and PLAN-229's PR body (the parallel suite and the baseline numbers).

1. **`pm-operator` is audited: which tests check one aspect more than once**
 - What:
   - Rank the classes by time and by test count from the Surefire XML reports of one full `pm-operator` run (`pm-operator/target/surefire-reports/TEST-*.xml`, the per-testcase `time` attribute; no tool is added). The audit covers the 40 slowest classes and the 40 with most tests, which includes the families named in the Objective.
   - For each audited group (a set of tests, in one or several classes, that drive one production branch), write one row: the production branch under test (`file:line` of the branch or method), the tests, the input each uses, the assertion each makes (the expected value), and the verdict: `distinct` (an assertion no other test makes), `same-aspect` (the production branch and the assertion are the same and only the verb, the locale or the literal differs without reaching different code), or `redundant` (every assertion is made, with the same input class, by a retained test).
   - A duplicate is judged by the evidence rule: two tests are the same aspect only if they reach the same production line and assert the same expected value for the same input class. A different locale (`de` against `en`), a different exit code, a different verb that reaches different code (its own refusal text, its own gate scope), a different boundary (empty, single, many, stale) is distinct. Where the verdict rests on a judgement, the row says `unclear` and the group is left alone.
   - Nothing is changed in D1: it is a record.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-core
 - Done when:
   - The PR body has `## Audit pm-operator` with one row per group in the format above, the ranking tables (class, tests, seconds) it was drawn from, and the totals: groups audited, tests inside them, tests per verdict. Every row names a production `file:line` that exists at the base sha (a search of each named path and line finds the method), and every `redundant` or `same-aspect` row names, for each of its tests, the retained test that makes the same assertion. Order: none.
2. **`pm-mock-runtime`, `pm-api` and `pm-web-app` are audited the same way**
 - What: D1's method on the three other suites. For `pm-web-app` (vitest), rank by the time per file of one run and by the number of tests per file, and audit the 25 slowest and the 25 largest files; scenario files that mount a whole view (`OnboardingView.scenarios.test.ts` is the example) are read for assertions repeated across screens that the screen's own test already makes. `pm-exec` and `pm-relay` (5 s each) are out of scope.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:jest-testing
 - Done when:
   - The PR body has `## Audit pm-mock-runtime`, `## Audit pm-api` and `## Audit pm-web-app` in D1's format with their ranking tables and totals, and the same rule holds that every row names an existing production `file:line` and every duplicate row names the retained test. Order: none.
3. **`pm-operator` is consolidated where the audit found `redundant` or `same-aspect` groups**
 - What:
   - For a `same-aspect` group: one `@ParameterizedTest` whose cases are DERIVED from the code that defines the set (the verb registry of the picocli command tree, the gate's scope table), not retyped, so a new verb is tested without a new test; the distinct per-verb assertions stay as cases or stay as their own tests. For a `redundant` test: removal, with the retained test named in the commit message.
   - Where the same set-up is typed in many tests, a shared helper in the module's existing test support (`StartTestSupport` or the support class beside the tests) replaces it; no new test library.
   - The groups are changed one commit each, so a reviewer reads one group at a time. A group the audit marked `unclear` or `distinct` is not touched.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-core
 - Done when:
   - At the head, for every consolidated group the PR body's `## Consolidation pm-operator` table lists the removed or merged tests and, for each, the retained test and the expected value it keeps; a search of the diff for a deleted `@Test` or `@ParameterizedTest` method finds each in that table, and the table lists no test the audit did not rate `redundant` or `same-aspect`. Order: none.
   - For the five consolidated groups with the largest reduction in tests, the production branch the group guards is reverted once (the branch of the `file:line` of the audit row, restored afterwards) and at least one RETAINED test fails; record the five failing runs by the test's name. A group whose retained tests do not fail on the revert is restored to its base form. Order: `mutation-after`.
   - `./mvnw verify -pl pm-operator -am` at the head is green, and `./mvnw verify -Pcoverage -pl pm-operator -am` shows instruction and branch coverage of `pm-operator` not lower than at the base sha by more than 0.1 point; the test count, the surefire duration and the two coverage figures at the base and at the head are in the PR body under `## Effect pm-operator`. Order: none.
4. **The other three suites are consolidated by the same rule, and the total effect is reported**
 - What: D3's rule and form for the groups D2 rated `redundant` or `same-aspect` in `pm-mock-runtime`, `pm-api` and `pm-web-app`. In `pm-web-app` a consolidated vitest group keeps the `data-testid` and role-based queries the project already uses and adds no snapshot test.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:jest-testing, pm-dev-frontend:javascript
 - Done when:
   - The same three conditions of D3 hold for each of the three modules, with `## Consolidation <module>` and `## Effect <module>` sections (coverage for `pm-web-app` is vitest's `test:coverage` statement and branch figures; not lower than the base by more than 0.1 point), and a closing `## Total` section sums the removed tests, the test-time change per module and the change in the run's wall time of the `Maven Build` job's three variants (read from CI at the head, against the PLAN-229 landing's numbers). The Sonar job is unchanged. Order: none (the `mutation-after` runs of the five largest groups per module are the D3 form).

## Standing Constraints

- The evidence rule decides, not the count or the time: a test is removed only if every assertion it makes is made by a retained test for the same input class; a test is merged only if each of its cases survives as a case. A guard is never traded for time, and no test is disabled, skipped or marked `@Disabled` to reach a number.
- No test is deleted under a subject other than the consolidation (the PLAN-139 failure): every deleted or merged method appears in a `## Consolidation` table and its commit message names the retained test.
- Derive the case set of a parameterised test from the code that defines it (the registry, the table, the enum); a hand-typed list of the same names is itself a duplicate.
- No new dependency and no new plugin. Test standards of `CLAUDE.md` bind every line touched: JUnit 5 only, `@DisplayName`, AAA, no Mockito, `Generators` for input data and `@EnableGeneratorController` where input is generated, expected contract values stay literal.
- The suite stays safe for the parallel execution of PLAN-229: a merged test carries the lock or isolation of the tests it replaces.
- Where the project analyses its pull requests with Sonar (`resolve` reports `sonar: configured`): an open Sonar finding is fixed in a pushed commit, or DISMISSED ONLY ON THE OPERATOR'S SELECTION — the question tool names each finding key, the progress record records the selection as `operator-selected: {issue-key}: {reason}`, and the chosen key is transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. The lane never records a dismissal of its own, and `sonar-gate --dismissed-keys` is refused. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-finding count at the head: `0` confirmed, or every remaining finding's key selected by the operator; an `undecidable` read blocks.
- A suite with no `redundant` or `same-aspect` row after D1 and D2 ends the plan with the audit as its result: no consolidation is invented to show an effect.

## Claim Labels

- OBSERVED: the suites' sizes — `pm-operator` 3001 tests, `pm-api` 1522, `pm-mock-runtime` 1025, `pm-web-app` 3877 (the `Tests run` lines of run 46648886763 and the PLAN-206 landing message).
- OBSERVED: the largest `pm-operator` groups by display name are `OperatorGateScopeTest` (179 tests, 9.4 s), `ReadVerbExitCodesTest` (79, 8.2 s), `ConfigCommandTest` (74, 8.5 s), `QuestionsCommandTest` (48, 6.7 s), `ProjectCommandTest` (46, 6.4 s), `RolesCommandTest` (33, 5.2 s) (the `Time elapsed` lines of the Sonar job log, same run); `ExitCodesTest` is 885 lines and `ReadVerbExitCodesTest` 153 (`wc -l`).
- OBSERVED: the full-screen tests drive a virtual terminal at 0.5 s per test — `PlanViewFullScreenTest` 12 tests in 7.3 s, `ActionsFullScreenTest` 15 in 6.6 s, `EpicViewFullScreenTest` 10 in 4.3 s (same log).
- HYPOTHESIS: `OperatorGateScopeTest`, `ReadVerbExitCodesTest`, `ExitCodesTest` and `RefusalStreamTest` repeat one refusal-and-exit contract through many verbs — confirm or refute by D1's rows at `pm-operator/src/main/java/de/planmarshall/operator/` (the gate and the exit mapping; verify-at-outline). The suites may be right as they are.
- HYPOTHESIS: the verb set the per-verb tests walk is the picocli command tree and can be derived from it — confirm at `PmOperator.java` and `OperatorVerbs.java` (verify-at-outline).
- HYPOTHESIS: the scenario test files of `pm-web-app` repeat assertions the screens' own tests make — confirm by D2's rows (verify-at-outline).
- Verify-first clause: D1 and D2 are read first and may end the plan. A refutation of the first hypothesis changes nothing but the audit's result.

## Expected Surface

- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/OperatorGateScopeTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/ReadVerbExitCodesTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/ExitCodesTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/RefusalStreamTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/QuestionsCommandTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/ProjectCommandTest.java`, `pm-operator/src/test/java/de/planmarshall/operator/RolesCommandTest.java` (the audit's first leads; D1 decides the real set)
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StartTestSupport.java` (the shared helper, if one is extended)
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/` (directory: the audit decides which files)
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/` (directory: the audit decides which files)
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts` (the named example of a scenario file; the audit decides the rest)

## Dependencies and Sequencing

- Depends on: PLAN-229 (the suites run in parallel and carry their locks; the baseline starts from that suite).
- Overlaps with (`corpus cross-check`, 2026-12-01, each a shared test file): PLAN-224 (running, 1 file: `OverviewCatalogueTest.java`), PLAN-228 (3 files, with `ConfigCommandTest`), PLAN-140 (5 files), PLAN-193 (parked, `ChatRoutesTest`), PLAN-212 (2), PLAN-213 (3), PLAN-214 (2), PLAN-219 (2) and PLAN-229 (10, its lock annotations). Run this plan after PLAN-224, 225, 228, 140 and 229 have landed; the staged plans 212, 213, 214 and 219 edit tests of `pm-api` and `pm-mock-runtime` that the audit may rate, so a consolidation of a file one of them still names waits for it. The web plans that edit `pm-web-app` tests (PLAN-208, 223 running; 209, 211, 213 and others staged): its `pm-web-app` deliverables (D2, D4) are the part to hold if one of them is in flight.
- Adjacent to: PLAN-230 (the e2e audit's own duplication is not in scope) and PLAN-72/226 (lint rules over tests).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-231-test-duplication-audit-and-consolidation.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

# PLAN-234: Test-suite residue: log-test locks, import and doc guards, coverage

epic: ui-improvements
workstream: WS-01

> Staged plan spec, runbook lane. Grounded at origin/main `1480bb142fd4144654d2f722de70cc5dd1c59111` (short `1480bb14`).

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Emit note 2026-12-05** (the operator: "analyze, land and emit"; gates at emit: surface declarative, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row; 0 files shared with the running PLAN-204): grounded at `1480bb14`; since then PLAN-213 (#699), 214 (#715), 233 (#714), 235 (#716) and 232 (#721) landed (`StateDefinitionTest.java` was touched by #716 and #722; PLAN-232 reports the flaky `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort[2]`: an unseeded `Generators.nonBlankStrings()` can parse as a port, seed `-7288650270389524023L`; a letter-only generator or a seed fixes it, optional here): re-read every anchor at start (verify-first).

## Objective

Close the test-suite hygiene items the landings left open: the two log-asserting classes run concurrently with no `@ResourceLock`, nothing fails a test on a Hamcrest import or on a test that reads a documentation file (ADR 002), the shipped-profile test does not check the JSON-pointer escape rule, and one `Generators.nonEmptyStrings()` flake source remains. Last, raise `pm-api` branch coverage to the 0.80 the project requires.

## Deliverables

1. One source-scan guard test in `pm-api` with positive controls (a fixture that must trip each rule), three rules:
   - No test source imports `org.hamcrest`. The root `pom.xml:183` keeps `org.hamcrest:hamcrest:*:jar:test` in the `bannedDependencies` list (Awaitility brings it) and must stay: the guard bans imports, not the jar. At `1480bb14` no import exists.
   - No test reads a file below `doc/` or an `*.adoc` file (ADR `doc/adr/002-tests-read-no-documentation.adoc`: a test may read the `src/` of another module, never `doc/`). A plain scan false-positives, because many `doc/...` and `.adoc` strings are data (`PlanChangesContractTest`, `GitSourceRecordsTest`, `StartContractTest`): key the rule on the file-API call (`Path.of`, `Paths.get`, `Files.read*`, `new File`, `getResource*`) whose argument names `doc/` or ends `.adoc`, and on a `pm-web-app` equivalent only if one reads a doc (none does at `1480bb14`; a web guard is out of scope unless the lane finds a reader).
   - Every class that carries `@EnableTestLogger` also carries `@ResourceLock`.
   Name the consumer-visible set per rule: passes on a clean tree, fails on the positive-control fixture, names the offending file and line, ignores a mention in a comment or a string that is not a file-API argument.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
2. `@ResourceLock` on the two log-asserting classes. They are in `pm-mock-runtime`, not `pm-api`: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatProposalsTest.java` (`@EnableTestLogger` `:89`, `LogAsserts` `:385-491`) and `pm-mock-runtime/src/test/java/de/planmarshall/mock/junit5/MockRuntimeExtensionLoggingTest.java` (`:33`, assertions `:44`, `:53`). They are the only two users of `@EnableTestLogger` in the repository and there is no `@ResourceLock` anywhere. `junit-platform.properties` (`parallel.enabled=true`, `mode.classes.default=concurrent`) is identical in `pm-api`, `pm-mock-runtime` and `pm-operator`. The guard of deliverable 1 would fail at the sha for these two (new behaviour); the lock makes it pass. Because the guard scans the whole repository, it may live where the scan root is reachable from every module; settle at outline (see Claim Labels).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: module-tester
3. The pointer-escape test and the `nonEmptyStrings` sweep.
   - `pm-api/src/test/java/de/planmarshall/api/host/ShippedProfileUsageModelTest.java:73-78` checks the usage-model pointer only for a leading `/` and length at most 256 (`MAX_POINTER_LENGTH`). Add the RFC 6901 rule: a reference token holds `~` only as `~0` or `~1`. Cases: valid, `~` at the end, `~2`, `~~`, an empty token, and the root pointer. The validator rule itself is in `pm-mcp-core` (not visible here): the test states the rule it checks and the PR names that gap.
   - `Generators.nonEmptyStrings()` is the PLAN-43 flake source (`OnboardingRecordsTest.shouldReportUnassigned` was fixed with `nonBlankString()`). At `1480bb14` the only remaining use is `pm-operator/src/test/java/de/planmarshall/operator/NeedsOneCountTest.java:203` (`"/api/v1/items/" + Generators.nonEmptyStrings().next()`). Replace it with the generator that cannot yield blank or control characters for a path segment and confirm no other use: a repository-wide search is the sweep.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
4. LAST, may be split into a second plan at outline: `pm-api` branch coverage to 0.80. The step before any code is a fresh `./mvnw verify -pl pm-api -am -Pcoverage` measurement; the epic recorded 0.72 at `078b2ec5` and 0.73 at `572dc739` (not re-measured for this spec). Write tests for the uncovered branches the report names, ranked by size, not by guess; no production change to inflate numbers, no exclusion added to the JaCoCo configuration. If the 0.80 needs more than one plan's worth of tests, record the number reached and split the rest.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester


### Done-when

- The guard test runs in the default `./mvnw verify -pl pm-api -am` and fails on each positive-control fixture; run on the tree before deliverable 2 (the lock rule), it fails for the two classes (new behaviour; "fails at `1480bb14`" holds only for the lock rule).
- Holds at `1480bb14`: no `org.hamcrest` import in any test source; no test reads a doc `*.adoc`.
- The new pointer test goes red when `ShippedProfileUsageModelTest` accepts `~2` (mutation tried once).
- No `nonEmptyStrings` use remains outside the `Generators` library itself.
- `./mvnw verify -pl pm-api -am -Pcoverage` reports branch coverage at or above 0.80 for `pm-api`, or the PR states the number reached and the split plan's slug.
- Open Sonar findings at the PR head: listed (issues plus hotspots to review, `unknown` for a failed read, never `0`).

## Standing Constraints

- JUnit 5 only (`@DisplayName`, `@Nested`, AAA, `@ParameterizedTest` for 3+ variants); no Mockito, PowerMock, Hamcrest. Input from `Generators`, `@EnableGeneratorController` on classes that take input; contract text stays literal.
- Never add a dependency or a plugin and never weaken the enforcer's Hamcrest ban without the operator's word. No JaCoCo exclusion or threshold change to reach 0.80.
- The guard is a plain JUnit test reading `src/` text (ADR 002 allows source reads); it never reads `doc/`.
- Logging tests keep `@EnableTestLogger`/`LogAsserts`; the lock is `org.junit.jupiter.api.parallel.ResourceLock` on a named shared resource.
- Never catch generic `Exception` in production code; tests may declare `throws`.
- Sonar: fix in a pushed commit or dismiss only on the operator's selection (`sonar_rest transition`); the lane never dismisses alone.

## Claim Labels

- OBSERVED: `@EnableTestLogger` is used only by `ChatProposalsTest` and `MockRuntimeExtensionLoggingTest`, both in `pm-mock-runtime`; no `@ResourceLock` exists in Java code — read by repository search at `1480bb14`
  - verdict: contradicted | checked_at: 3564a181892a9d766beef63329011e68cf6e46f6 | by: ui-improvements/analyze | rescoped: no | evidence: five @ResourceLock users exist in pm-operator at 1480bb14 (ExitCodesTest, PicocliLanguageTest, PmOperatorTest, RefusalStreamTest, StartDialogueTest: git grep -c ResourceLock 1480bb14 -- pm-operator/src/test = 2 each); the two @EnableTestLogger users in pm-mock-runtime claim holds
- OBSERVED: `junit-platform.properties` with `parallel.enabled=true`, `mode.default=same_thread`, `mode.classes.default=concurrent` in `pm-api`, `pm-mock-runtime`, `pm-operator` test resources
- OBSERVED: root `pom.xml:183` bans `org.hamcrest:hamcrest:*:jar:test` for `pm-api`; no `org.hamcrest` import exists
- OBSERVED: `ShippedProfileUsageModelTest.java:73-78` checks a leading `/` and length only
- OBSERVED: the only remaining `nonEmptyStrings()` use is `NeedsOneCountTest.java:203`; the earlier `OnboardingRecordsTest`/`SystemRecordsTest` uses are gone
- OBSERVED: ADR `doc/adr/002-tests-read-no-documentation.adoc` states "A test never reads a file below `doc/`"
- HYPOTHESIS: the recorded coverage (0.72, 0.73) still holds at `1480bb14` — confirm by the first measurement (verify-at-outline); refutation re-scopes deliverable 4
- HYPOTHESIS: a single guard in `pm-api` can scan test sources of every module through a relative path; if the build runs `pm-api` without the sibling sources on disk, one guard per module is needed — confirm at `pm-api/pom.xml` and the scan helper (verify-at-outline)
  - verdict: corroborated | checked_at: 3564a181892a9d766beef63329011e68cf6e46f6 | by: ui-improvements/analyze | rescoped: n/a | evidence: TestSourceRulesTest.java:502-522 resolves the repository root from the code source and discovers every top-level module src/test/java; asserted against the root pom module set at :78
- HYPOTHESIS: a `ResourceLock` on one shared key per class is enough because the two classes only share the JUL root logger — confirm by running the module with the lock removed (the two classes fail or flake)
  - verdict: unverifiable | checked_at: 3564a181892a9d766beef63329011e68cf6e46f6 | by: ui-improvements/analyze | rescoped: n/a | evidence: sufficiency of one shared lock key is not shown by reading (the confirming run with the lock removed is a run); the JUL handler is JVM-global
- Verify-first clause: re-run the search for `@EnableTestLogger`, `org.hamcrest` and `nonEmptyStrings` at outline; new users since `1480bb14` extend the sweep.

## Expected Surface

- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatProposalsTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/junit5/MockRuntimeExtensionLoggingTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/host/ShippedProfileUsageModelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/NeedsOneCountTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/guard/TestSourceRulesTest.java` — the new guard test and its fixtures under `pm-api/src/test/resources/`
- HYPOTHESIS: further `pm-api/src/test/java/de/planmarshall/api/**` test classes for the coverage gaps — named after the first measurement
- OBSERVED: `pom.xml` — read, not changed (Hamcrest ban stays)

## Dependencies and Sequencing

- Depends on: none.
- Overlaps with: the running `PLAN-213` names `pm-api/src/test/java/de/planmarshall/api/decision/DecisionRecordsTest.java` and `.../overview/NeedsAndFindContractTest.java` (two shared test files, below the five-code-file bar; whichever merges second merges `main`; the gate says an overlap prompt applies at emit); `PLAN-212` (running) names `junit-platform.properties` and `MockRuntimeEngine` and says its test classes hold no shared state and need no `@ResourceLock`; this plan does not touch its classes (`ControlScenarioTest`, `MockRuntimeEngineTest`). `PLAN-140` (staged) names `ChatProposalsTest`: sequence this plan before or after it, textual conflict only, expected below five shared code files. `PLAN-48` (staged) names `NeedsOneCountTest`: one line, rebase.
- Adjacent to: the engine's own pointer validator in `pm-mcp-core` stays untouched; production code of `pm-api` stays untouched except where a coverage test needs a visible seam (then stop and say so).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-234-pm-api-test-residue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its PR and its inbox message.

# PLAN-237: The mock runtime catches specific exceptions, not RuntimeException

epic: ui-improvements
workstream: WS-01

> Staged plan spec, runbook lane. Grounded at origin/main `2023dbbb` (the ledger land #726 after `93f44d68`; the code is as of `a2547b10`..`ba3b8b66`). Staged 2026-12-05 on the operator's word (the walk of the open items after handle-open, item 3: "Try to fix them. Only keep the ones where they are really false positive").

## Objective

`pm-mock-runtime` carries 34 `// cui-rewrite:disable InvalidExceptionUsageRecipe` markers in its main sources (23 in `MockRuntimeEngine.java`, 2 each in `MockRuntimeCli`, `MockRuntimeExtension`, `ChatRegistry`, `ScenarioLoader`, `ScenarioRegistry`, 1 in `MockHttpServer`; the PLAN-181 landing recorded 7). The project rule is "never catch or throw generic `Exception`/`RuntimeException` in production code" (`CLAUDE.md`, Code Standards). Replace each catch of `RuntimeException` (alone or in a multi-catch with `IOException`) by the specific exception types the guarded code can raise, and keep a marker only where it is a real false positive, each with a one-line reason beside it. Behaviour of the mock stays the same: no scenario, wire output or log line changes.

## Deliverables

1. Inventory first, then the sweep of the `RuntimeException` catches. Read each of the 34 markers (list: `rg -n "InvalidExceptionUsageRecipe" pm-mock-runtime`) and the `try` body under it, and classify it:
   - FIX: the body can raise only named exceptions (for example `JsonFormatException`, `UncheckedIOException`, `IllegalArgumentException`, `NumberFormatException`, `DateTimeException`, `ClassCastException` from a deliberate cast, `NoSuchElementException`): catch exactly those, in the same arm, same result.
   - REMOVE: the `catch` hides nothing a caller needs (the swallowed exception is a programming error): let it propagate, and say so in the PR.
   - KEEP: a real false positive (for example a catch at a thread or server boundary that must not die, where the recipe's rule does not apply): the marker stays and carries a one-line reason on the same comment (`// cui-rewrite:disable InvalidExceptionUsageRecipe: <reason>`); a boundary catch that stays logs the exception once through the module's `LogMessages` record.
   The sites that catch only `IllegalArgumentException`, `IllegalStateException` or `UnknownHostException` (for example `MockRuntimeCli.java:335`, `ChatRegistry.java:2307`, `MockRuntimeEngine.java:2217,8851`, `ScenarioLoader.java:1109`, `ScenarioRegistry.java:133`) are in scope only as far as the recipe flags them: decide each (a marker with a reason, or a specific type).
   - Skills: pm-dev-java:java-core, pm-dev-java-cui:cui-logging
   - Persona: implementer
2. A guard so the count does not grow back: one JUnit test in `pm-mock-runtime` that scans the main sources for the marker and fails when a marker has no reason text after the recipe name, or when a `catch (RuntimeException` or `catch (Exception` appears without a marker (a plain source scan, ADR 002 allows source reads, never `doc/`; a positive-control fixture that must trip each rule, a negative control that must pass). The number of kept markers is not hard-coded: each carries its reason.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
3. Behaviour tests for the sites where a catch was narrowed or removed and a test exists to hold the arm: for every changed catch the existing tests that reach the arm must still pass; where no test reaches an arm (the file-read or parse failure arms), add one case that triggers the named exception and asserts the same outcome as before (input from `Generators`, `@EnableGeneratorController`; the expected catalogue text stays literal). The first run on the unchanged tree is the evidence of the unchanged behaviour (green before, green after).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester

### Done-when

- `rg -c "InvalidExceptionUsageRecipe" pm-mock-runtime/src/main` lists only markers that carry a reason; the PR names the count before (34) and after, and for each kept marker the reason.
- No `catch (RuntimeException` or `catch (Exception` remains in `pm-mock-runtime/src/main` without a marker; the guard test (deliverable 2) is green and goes red on each positive-control fixture.
- `./mvnw verify -pl pm-mock-runtime -am` is green (the mock's scenario and extension tests unchanged in their expectations), and the PR states that no scenario file, wire output or catalogue text changed.
- The three PLAN-181 Sonar rules the entry named (`java:S1313`, `java:S4449`, `java:S112`) are not re-opened by the change: open Sonar findings at the PR head are listed (issues plus hotspots to review, `unknown` for a failed read, never `0`).
- No `pm-mock-runtime` public API, `MockRuntimeExtension` annotation or scenario format changes.

## Standing Constraints

- Never catch or throw generic `Exception`/`RuntimeException` in production code; this plan removes the exceptions to that rule rather than adding new ones. A marker is allowed only with a reason.
- JUnit 5 only (`@DisplayName`, `@Nested`, AAA, `@ParameterizedTest` for 3+ variants); no Mockito, PowerMock, Hamcrest. Input from `Generators`, `@EnableGeneratorController`; contract text stays literal.
- Logging through `CuiLogger` and the module's `LogMessages` class; every new INFO-and-above `LogRecord` is covered by `LogAsserts`. A swallowed exception that was silent stays silent unless it was a boundary catch.
- Never add a dependency or a plugin. Never change a scenario file, a wire name or a catalogue text; a behaviour change found on the way is reported in the PR and not fixed here.
- A change to a sibling module (`pm-api`, `pm-exec`, `pm-operator`) is out of scope: `Libc.java`, `RecipePlanId.java` and `NativeKernel.java` carry the same marker and stay for a later plan.
- Sonar: fix in a pushed commit or dismiss only on the operator's selection; the lane never dismisses alone.

## Claim Labels

- OBSERVED: 34 lines with `InvalidExceptionUsageRecipe` in `pm-mock-runtime` main sources (`git grep` at `2023dbbb`): `MockRuntimeEngine.java` 23, `MockRuntimeCli.java` 2, `MockRuntimeExtension.java` 2, `ChatRegistry.java` 2, `ScenarioLoader.java` 2, `ScenarioRegistry.java` 2, `MockHttpServer.java` 1
- OBSERVED: most sites are `catch (IOException | RuntimeException _)` that swallow a read or parse failure (for example `MockRuntimeEngine.java:1871,3476,3581,3714,3795,5453,6301,8436`); a few name `IllegalArgumentException` or `IllegalStateException`
- OBSERVED: the PLAN-181 landing recorded seven markers on `catch (RuntimeException)` (`landings/PLAN-181.md` L3-1); the operator decided on 2026-12-05 to fix them
- HYPOTHESIS: a read or parse failure in the mock raises `UncheckedIOException` or the JSON reader's own format exception, so the multi-catch narrows without a behaviour change — confirm per site at the inventory (verify-at-outline); a site that can raise an unrelated runtime exception becomes REMOVE or KEEP
- HYPOTHESIS: the thread and server boundary catches (`MockHttpServer.java:191`, `MockRuntimeExtension.java:100,121`, `MockRuntimeCli.java:267`) are the false positives that stay, with a reason — confirm per site
- Verify-first clause: re-run `rg -n "InvalidExceptionUsageRecipe" pm-mock-runtime` at outline; sites added since `2023dbbb` extend the sweep, lines shift with every plan that edits `MockRuntimeEngine.java`.

## Expected Surface

- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioLoader.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/cli/MockRuntimeCli.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockHttpServer.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/junit5/MockRuntimeExtension.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/guard/ExceptionMarkerGuardTest.java` — the new guard test and its fixtures under `pm-mock-runtime/src/test/resources/`
- HYPOTHESIS: further `pm-mock-runtime/src/test/java/de/planmarshall/mock/**` test classes for the arms that no test reaches — named at the inventory
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/LogMessages.java` — a record for a kept boundary catch, only if one needs a log line

## Dependencies and Sequencing

- Depends on: none.
- Overlaps with: every staged or running plan that edits `MockRuntimeEngine.java` or `ChatRegistry.java` (PLAN-140, 219, 44, 48, 50 touch the mock); the file has 23 of the 34 markers across about 12,000 lines, so a concurrent edit merges badly. Emit only when no running plan edits `MockRuntimeEngine.java` (the operator's rule: code overlap blocks from five shared code files, and this plan would share one very large file: treat any shared edit of it as blocking for the first emit, and re-run the cross-check at emit).
- Adjacent to: PLAN-234 (running, `pm-mock-runtime` test files `ChatProposalsTest.java` and `MockRuntimeExtensionLoggingTest.java` for `@ResourceLock`): different files, same module; merge main before starting.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-237-mock-generic-exceptions.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its PR and its inbox message.

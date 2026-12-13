# PLAN-242: The documentation-read guard knows every read form, and the exception-marker guard has no blind spot

epic: ui-improvements
workstream: WS-01

> Staged plan spec, runbook lane. It carries the guard residue of two landings that no staged plan owns: PLAN-238's D5 (`landings/PLAN-238.md` L1-1, major: the documentation-read rule was reported met and is only partly met; the same residue closes PLAN-234's L3-2) and PLAN-237's guard blind spots (`landings/PLAN-237.md` L3-2, minor). Staged 2026-12-06 on the operator's word (handle-open, decision (h), proposal 1: "1"). Test-only: no production code changes.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Staged 2026-12-06, not re-grounded for emit.** Every anchor below was read at `main` `b53ed47c` by the orchestrator; the plan re-reads each file at its own head before the first edit and records a moved anchor in its progress record. The orchestrator re-grounds this spec (`corpus spec-skills`, `corpus cross-check`) at emit.

> **Emit note 2026-12-06** (the operator: "emit the next 2 plans"; binds over the body where they differ; gates at emit: surface declarative with 4 resolved paths, `corpus spec-skills` `emit_allowed: true`, 0 Done-when findings, no verdict row, dependencies PLAN-237 and PLAN-238 shipped, 0 overlaps with every other spec and with the running PLAN-137 and PLAN-204): re-read by the orchestrator at `main` `b53ed47c` on 2026-12-06 (`TestSourceRulesTest.java:489-512`, `ExceptionMarkerGuardTest.java:53,77,239`), so every anchor holds. It runs beside PLAN-241 (disjoint: `pm-operator` against `pm-api` tests and `pm-mock-runtime` tests).


## Objective

Two test guards promise more than they check. `TestSourceRulesTest.documentationReads` (`pm-api`) is meant to fail the build when a test reads the `doc/` tree, and it knows only `Path.of`, `Paths.get`, `Files.read*`, `Files.lines`, `Files.newBufferedReader`, `new File` and `getResource*`; a read through `.resolve("doc/…")`, `Files.newInputStream`, `Files.walk`, `Files.list`, `new FileReader`, `new Scanner` or `fs.getPath` passes. `ExceptionMarkerGuardTest` (`pm-mock-runtime`) is meant to keep every broad catch marked with a reason, and it matches `RuntimeException` and `Exception` only, scans one source root, and rejects a reason written without an ASCII letter or digit. This plan closes both, each gap with a fixture that trips the rule, so the guards check what their Javadoc says.

## Deliverables

1. **The documentation-read rule knows the missing read forms** (PLAN-238 L1-1, major). `documentationReads` (`TestSourceRulesTest.java`, the call pattern in the method that starts at `:489`) also matches `.resolve(`, `Files.newInputStream`, `Files.walk`, `Files.list`, `new FileReader`, `new Scanner` and `fs.getPath` / `getPath(`, and keeps the `namesDocumentation` segment match as the only test of the literal. The class Javadoc (`:47`) names the full call list. A path held in a variable stays out (the landing record keeps that case, as the emit note of PLAN-238 said). Done-when: one fixture per added form under `pm-api/src/test/resources/guard` trips the rule with the form named in the violation detail, one negative fixture per added form (a `javadoc/` or `adoc/` segment) stays silent, and the rule reports zero violations on the current test tree (evidence order: `test-first`); the count of added forms and the count of fixture-tripping test methods are equal in the progress record.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: implementer
2. **The exception-marker guard covers `Throwable` and `Error` and every main source root** (PLAN-237 L3-2, minor). `BROAD_TYPE` (`ExceptionMarkerGuardTest.java:77`) also matches `Throwable` and `Error`, and the scan covers every main source root of the module the guard names instead of the single `MAIN_SOURCES` (`:53`); `scanReachesTheSources` (`:92`) proves each root is reached. The plan first counts the unmarked `catch (Throwable|Error` in the module at its head: a hit is marked with a reason or narrowed to a specific type, never left to fail the build, and the progress record says which. Done-when: one fixture per added type trips `unmarked-broad-catch`, a catch of a specific type stays silent, and the guard passes on the module's main sources at the head (evidence order: `test-first`); the number of roots scanned is stated and `scanReachesTheSources` fails when one is dropped.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: implementer
3. **A marker's reason is any text, not an ASCII-only text** (PLAN-237 L3-2 and the post-merge CodeRabbit nit, still open). The reason check at `:239` (`comment.matches("(?s).*[A-Za-z0-9].*")`) accepts a comment with any letter or digit of any script (`\p{L}`/`\p{N}`) and still rejects a comment of punctuation or whitespace only. Done-when: a fixture whose reason is written in non-ASCII letters only passes, a fixture whose reason is punctuation only trips `marker-without-reason`, and the existing `marker-without-reason.txt` and `marker-empty-block-reason.txt` cases keep their line numbers (evidence order: `test-first`).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: implementer

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). Beside the lane's build gate, `./mvnw verify -pl pm-api,pm-mock-runtime -am` passes at the head, and `./mvnw verify -Ppre-commit` is run as written, every rewrite reviewed and committed; name its log in the landing report.
- **Test-only.** No file under `src/main` of any module changes, except a marker or a narrowing that deliverable 2's count forces, which the progress record names one by one.
- **No new dependency or plugin.** Java 25; no generic `Exception`/`RuntimeException` catch or throw; JUnit 5 only, no Mockito; input from `Generators` with `@EnableGeneratorController`, the expected value of a contract stays literal; `@NullMarked`.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commit each red fixture before its fix**, so the test-first order shows in the history. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable and `sonar_open_new_issues`, and is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: `documentationReads` matches `Path.of`, `Paths.get`, `Files.(read*|lines|newBufferedReader)`, `new File` and `getResource(AsStream)`, and none of `.resolve`, `Files.newInputStream`, `Files.walk`, `Files.list`, `new FileReader`, `new Scanner`, `getPath` — read at `pm-api/src/test/java/de/planmarshall/api/guard/TestSourceRulesTest.java:489-512` at `b53ed47c` by the orchestrator
- OBSERVED: `BROAD_TYPE` is `(RuntimeException|Exception)`, `MAIN_SOURCES` is `Path.of("src/main/java")` and the reason check is `[A-Za-z0-9]` — read at `pm-mock-runtime/src/test/java/de/planmarshall/mock/guard/ExceptionMarkerGuardTest.java:53,77,239` at `b53ed47c` by the orchestrator
- HYPOTHESIS: the module has more than one main source root, or generated sources under `target` that the scan should not reach; deliverable 2's outline settles which roots exist (`git ls-files pm-mock-runtime` and the POM) before the change.
- HYPOTHESIS: `pm-mock-runtime` main holds no unmarked `catch (Throwable|Error` today (the landing of PLAN-237 confirmed none for `RuntimeException|Exception|Throwable|Error`); deliverable 2's count confirms it.
- Verify-first clause: before each deliverable, re-read the named files at the current HEAD and confirm or refute every claim above; a refuted claim re-scopes the deliverable and the plan says so in the progress record.

## Expected Surface

- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/guard/TestSourceRulesTest.java` — present at `b53ed47c`
- OBSERVED: `pm-api/src/test/resources/guard/` — present at `b53ed47c` (the fixture directory; the new `doc-read-*.txt` fixtures go here)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/guard/ExceptionMarkerGuardTest.java` — present at `b53ed47c`
- OBSERVED: `pm-mock-runtime/src/test/resources/guard/` — present at `b53ed47c` (the fixture directory; the new marker and catch fixtures go here)

## Dependencies and Sequencing

- Depends on: PLAN-237, PLAN-238
- Dependency notes (the declaration above holds plan ids only so that `corpus dependencies` can read it): `PLAN-237` (`mock-runtime-specific-catches`, shipped #737) and `PLAN-238` (`pm-api-null-marked-and-guard-residue`, shipped as #741, #743, #746, #747).
- Overlaps with: none staged. PLAN-137 and PLAN-204 are running; neither names these files.
- Adjacent to: none.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-242-test-guard-residue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

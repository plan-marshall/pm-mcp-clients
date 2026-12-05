# Landing Analysis: PLAN-234 — Test-suite residue: log-test locks, import and doc guards, coverage

epic: ui-improvements
workstream: WS-01
pr: #728 (merged to `main` as `3564a181892a9d766beef63329011e68cf6e46f6`, merge-group run 47527405711, success)

> Landing record for one shipped plan. Runbook lane (sender `rb-234-pm-api-test-residue`, message
> `rb-234-pm-api-test-residue-001.md`, drained 2026-12-05). Written by the `analyze` verb after
> verifying claims against ground truth (the PR through `ci pr queue-state`, the merge diff and the
> merged code through `git`, the provider's review numbers through `runbook_lane review-gate`).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 one source-scan guard with positive controls (Hamcrest import, doc read, logger lock) | shipped-as-specified | `pm-api/src/test/java/de/planmarshall/api/guard/TestSourceRulesTest.java` plus eight `.txt` fixtures under `src/test/resources/guard/`; the lane reports 14 tests (not recounted here) |
| D2 `@ResourceLock` on the two log-asserting classes | shipped-as-specified | `ChatProposalsTest` and `MockRuntimeExtensionLoggingTest` carry `@ResourceLock("jul-root-logger")`, the key the guard requires (`TestSourceRulesTest.java:69`, regex `:273`) |
| D3 RFC 6901 pointer test and the `nonEmptyStrings` sweep | shipped-as-specified | `ShippedProfileUsageModelTest.checksRfc6901Escapes` (8 cases incl. `~2`); `NeedsOneCountTest.java:203` now `Generators.letterStrings(1, 12)`; no `nonEmptyStrings` use left at `3564a181` |
| D4 `pm-api` branch coverage to 0.80 | shipped-as-specified (no source change) | the lane measured 80.76 % (1,647 missed of 8,559 branches); the figure is a run output and is not re-read here |

All 13 changed files are explained by a deliverable; production code and `pom.xml` are untouched.

## Three-Layer Analysis

The landing was read on three layers — the spec, the deliverable trace, and the merged code — by one
read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`), and the orchestrator
re-read the points recorded below as re-read. The reading is **by reading, no build, no test run, no
write**: what only a run could show is tagged `not shown by reading`.

- **Dispatch:** one read-only leaf for this landing — reason: every full ship gets its own leaf, so one landing's read does not share context with another's.
- **Re-read by the orchestrator at `3564a181`:** `TestSourceRulesTest.java:69,78-79,240-258,268-282,300-325,490`; `git grep -c ResourceLock 1480bb14 -- pm-operator/src/test` (five files, 2 each); `git grep nonEmptyStrings 3564a181` (no hit); the `NeedsOneCountTest` diff. Not re-read, taken from the leaf as unverified leads: the 14-test breakdown, the fixture line numbers and the eight pointer cases.
- **Verdict:** layer 1 findings (minor); layer 2 findings (minor); layer 3 findings (one major, two minor) — the layer-3 defect is the lock rule's modifier hole below.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | Spec OBSERVED "no `@ResourceLock` exists in Java code" (claim 0) | checked | refutes | five `pm-operator` test classes carry it at `1480bb14` (`ExitCodesTest`, `PicocliLanguageTest`, `PmOperatorTest`, `RefusalStreamTest`, `StartDialogueTest`); the verify-first clause should have caught it; no code consequence |
| L1-2 | HYPOTHESIS "one guard in `pm-api` reaches every module's test sources" (claim 7) | checked | confirms | `TestSourceRulesTest.java:78` asserts the discovered module set against the root pom's modules (five modules, not three) |
| L1-3 | HYPOTHESIS "one shared key per class is enough" (claim 8) | not_shown_by_reading | none | its confirming test is a run with the lock removed; the JUL handler `@EnableTestLogger` installs is JVM-global, so an unannotated class logging concurrently is not covered by the lock |
| L1-4 | Done-when "the guard fails on each positive-control fixture" | checked | refutes | wording only: a control passes by asserting the rule trips; it should read "the rule trips on each control" |
| L1-5 | Standing constraint "the guard reads `src/` text" | checked | refutes | the guard also reads the root `pom.xml` (`:490`); ADR 002 bans only `doc/`, so no rule is breached |

Persisted verdicts (`corpus set-verdict`, producer `ui-improvements/analyze`, checked at `3564a181`): claim 0 `contradicted` (rescoped no), claim 7 `corroborated`, claim 8 `unverifiable`.

**Layer 1 verdict:** findings — 5 (all minor or info; one claim not shown by reading)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `TestSourceRulesTest.java` (the guard), fixtures `hamcrest-import`, `hamcrest-wrapped`, `doc-read`, `doc-read-split`, `unlocked-logger`, `wrong-lock`, `locked-logger`, `mentions-only` | the guard's own `HamcrestImports`, `DocumentationReads` and `LoggerLocks` groups | claim "split `Path.of("doc", …)` caught" overstates: `doc-read-split.txt` is caught through the last literal ending `.adoc` (`:254`), not through a split `doc` segment | checked |
| D2 | `@ResourceLock("jul-root-logger")` added to both classes | `LoggerLocks.treeIsClean` | none | checked |
| D3 | `ShippedProfileUsageModelTest` pointer check; `NeedsOneCountTest.java:203` | `checksRfc6901Escapes` (`~2` case goes red under the mutation); the sweep is a search | the "mutation tried once, red at `fa5b3b82`" claim cannot be re-read | checked |
| D4 | no source change | the coverage run (a run output) | none | not_shown_by_reading |

**Layer 2 verdict:** findings — 2 minor (narrative overstatements); D4 not shown by reading

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 lock rule skips a logger class declared with a modifier | `TestSourceRulesTest.java:300-325` (`annotationBlockStart`) with `:276-278` | `@EnableTestLogger` then `public class FooTest {}` (or `final`, `abstract`, `static`, `sealed`, `public record`) and no `@ResourceLock` | the walk back from `class` stops at the modifier (the character before the identifier is not `@`), the header is empty, `unlockedLoggers` `continue`s: no violation, the guard passes and the original flake can return; no fixture covers a modifier; the two real classes carry none, so the tree is clean today | major |
| L3-2 doc-read rule gaps | `:254`, `:242-243` | `Path.of("doc", "design", "x.md")` or `Path.of("..", "doc", "x.json")` (the literal `"doc"` lacks `/`); `Files.lines(root.resolve("doc/x.adoc"))` or `Files.newBufferedReader` (outside the key set); a literal such as `"javadoc/"` trips `contains("doc/")` | a doc read can pass unseen; a non-doc segment can false-positive; the tree is clean today | minor |
| L3-3 two edge cases of the text scan | `:226`, masking | an `import` not at a line start, a fully qualified `org.hamcrest.X` use without an import, a text block containing an escaped triple quote | not flagged or ended early; rare, the Hamcrest rule is defined as an import ban | info |

**Layer 3 not shown by reading:** build, coverage (80.76 %) and Sonar results are run outputs; the lock's sufficiency for the JVM-global JUL handler needs a run.

**Layer 3 verdict:** findings — 3 (one major)

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Code Standards | JUnit 5 only, no Mockito, PowerMock or Hamcrest | conforms | the 13 changed files use only `org.junit.jupiter`; `pom.xml` ban untouched |
| CLAUDE.md Code Standards | `@DisplayName`, `@Nested`, AAA | conforms | `@DisplayName` on the class and every nested group and test |
| CLAUDE.md Code Standards | `@ParameterizedTest` for 3+ variants | deviates (minor) | `LoggerLocks` has four fixture-to-expectation tests and `mentions-only.txt` is asserted in three separate tests (`:169-203`, `:111-117`, `:149-155`) |
| CLAUDE.md Code Standards | input from `Generators`, `@EnableGeneratorController` | conforms | the guard takes only fixture names; the pointer cases are contract literals; `NeedsOneCountTest` keeps the annotation and uses `letterStrings(1, 12)` |
| CLAUDE.md Code Standards | no generic `Exception` in production code; no `System.out` | conforms | no production change; none in the changed files |
| ADR 002 | a test never reads below `doc/`; no dependency or plugin added | conforms | the guard reads `src/test/java`, `src/test/resources/guard` and the root `pom.xml`; no POM change |
| CLAUDE.md Build | compile, verify, `-Pcoverage`, Sonar | not_shown_by_reading | run outputs; only the lane's report and CI link exist |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 spec claim "no `@ResourceLock` anywhere" false at the grounding sha | minor | five `pm-operator` test classes (spec text only) |
| L1-4 Done-when wording "fails on each fixture" | minor | spec Done-when 1 |
| L1-5 guard also reads the root `pom.xml` | minor | `TestSourceRulesTest.java:490` |
| L2 narrative overstates the split-path catch and understates the module scan (five modules) | minor | `TestSourceRulesTest.java:254`, `:72-78` |
| L3-2 doc-read rule gaps | minor | `TestSourceRulesTest.java:242-254` |
| L3-3 text-scan edge cases | info | `TestSourceRulesTest.java:226` |
| convention: parameterize the four lock-rule tests and the three `mentions-only` assertions | minor | `TestSourceRulesTest.java:111-203` |
| the guard pins the file name `HarnessIsolationArchTest.java` and scans only `<module>/src/test/java`; `-pl pm-exec -am` does not build `pm-api`, so only a build including `pm-api` runs it | info | `TestSourceRulesTest.java:79,506` |

## Metrics and Anomalies

- Tokens: `unknown` (the harness measured none; recorded as unobserved, not zero). Harness `opencode`, model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2241`, plugin version `unknown`.
- Duration: not recorded in the landing.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check` — `missing_keys`: `total_tokens`, `plugin_version` (both `unknown`); recorded as an Open Defect in `epic.md`. The lane's base merge (`7cb411a0`) brought `origin/main`'s `.plan/orchestrator` ledger files into the branch; the plan authored none of them. The first full `verify` hit the build daemon's 856 s bound and was re-submitted with `--timeout 1800`.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed at `78ebefa6` and the review stands for the later heads; Sourcery (optional) reviewed, its 17 findings and CodeRabbit's 7 (24 threads) were fixed or answered and resolved. Re-read at analysis time: `runbook_lane review-gate --pr-number 728` gives `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, equal to the landing's numbers; `review_body_findings_handled: 0` equals the total (nothing to handle; the progress file was not consulted). No difference to classify.
- CI/merge: merged through the merge queue; `ci pr queue-state` reports `pr_state: merged`, `merge_commit_sha 3564a181…`, merge-group run `47527405711` `completed` with `success`; `main` is one commit after the ledger land #727.
- Sonar: the landing reports `sonar_open_new_issues: 0`, quality gate `ok`, no open issue rules. Not re-measured here (the SonarQube MCP does not see this project; the provider read was not run in this analysis), so the figure is the lane's claim, not a measured fact of this record.
- Collisions: none observed; the diff touched only files in the spec's Expected Surface.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-234 --status shipped`
- [x] row `pr` stamped — `--set-row PLAN-234 --field pr --value 728`
- [x] row `landing` stamped — `--set-row PLAN-234 --field landing --value landings/PLAN-234.md`
- [x] row `plan_marshall_plan_id` stamped — `--set-row PLAN-234 --field plan_marshall_plan_id --value rb-234-pm-api-test-residue`
- [x] epic.md narrative reconciled: Open Defect for the incomplete landing; Open Defect for the layer-3 lock-rule hole; the queue annotation line of PLAN-234 updated
- [x] layer-1 verdicts persisted (claims 0, 7, 8)
- [x] inbox message archived, then `archive-plan --plan-id PLAN-234`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile (`standards/plan-profiles/default.md` § Handling leftovers): a layer-3 defect is reported to the operator at once and never fixed inline; it becomes a staged fix-plan spec only on the operator's word. Minors and infos stay in this record.

- L3-1 (major): the lock rule's modifier hole — recorded as an Open Defect in `epic.md`, reported to the operator, NOT staged. Candidate: one small WS-01 plan, which can also take the L3-2 doc-read gaps and the planned `@NullMarked` residue of the walk (item 4 of the 2026-12-05 walk: "after PLAN-234 lands stage one small WS-01 plan, the flaky `EntryRecordsTest` fix goes into it").
- L3-2 and the minors: stay in this record.

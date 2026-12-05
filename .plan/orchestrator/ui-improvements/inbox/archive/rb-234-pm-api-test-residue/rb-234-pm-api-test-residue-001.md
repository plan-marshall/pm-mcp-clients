envelope_version=1
sender_type=plan
sender_id=rb-234-pm-api-test-residue
epic=ui-improvements
kind=landing
created=2026-12-05T14:11:24Z

```landing-facts
schema=landing-facts/1
plan_id=rb-234-pm-api-test-residue
epic=ui-improvements
pr=#728
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2241
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-234 — test-suite residue: landing

PR #728, merged to `main` as `3564a181892a9d766beef63329011e68cf6e46f6` (merge-group run `47527405711`, success). Branch `chore/234-pm-api-test-residue` deleted locally and remotely; the worktree is removed; `main` is at `3564a181`.

## 1. Deliverables

| Done-when | Verdict | Test | Order | Failing run / commit |
|---|---|---|---|---|
| Guard runs in the default `verify -pl pm-api -am` and fails on each positive-control fixture; before D2 it fails for the two classes | met | `TestSourceRulesTest` (14 tests: 3 rule groups + controls) | test-first | `69a511ca`, job log `916e7f845abb46bc8ad5ec19acc1c5bb`: `ChatProposalsTest:90`, `MockRuntimeExtensionLoggingTest:34` |
| Holds at `1480bb14`: no `org.hamcrest` import in any test source; no test reads a doc `*.adoc` | met | `TestSourceRulesTest.HamcrestImports.treeIsClean` + `DocumentationReads.treeIsClean` (the tree is a descendant of `1480bb14` and clean) | none | — |
| The new pointer test goes red when `ShippedProfileUsageModelTest` accepts `~2` | met | `ShippedProfileUsageModelTest.checksRfc6901Escapes` | mutation-after | `fa5b3b82`, job log `74e9e374ab23432b96e309ebb9883739`: case `[7]` expected `false`, got `true` (mutation accepting `~2`); reverted |
| No `nonEmptyStrings` use remains outside the `Generators` library | met | repository-wide `*.java` search | none | — |
| `verify -pl pm-api -am -Pcoverage` reports branch coverage ≥ 0.80, or the reached number and the split plan's slug | met | `verify -Pcoverage` (log `593e0cb0a89f4987b82bea4e4b7f0cb2`), report `pm-api/target/site/jacoco/index.html` | none | 1,647 missed of 8,559 branches = 80.76 % |
| Open Sonar findings at the PR head: listed | met | plan-less Sonar read at `a99db63f` | none | 0 new issues, 0 hotspots, quality gate `OK` |

Commits on the branch: `69a511ca` (D1 guard), `61b7ac6b` (D2 locks), `fa5b3b82` (D3 pointer + sweep), `0bafe84b` (D1 pre-commit formatting), `78ebefa6` (D1 Javadoc accuracy), `972f3397` (D1 guard hardening from review), `7cb411a0` (merge of `origin/main`), `a99db63f` (D1 pre-commit formatting). D4 produced no source change: the coverage target was already met.

Per-head test runs: `verify -Ppre-commit` green at `0bafe84b` (5,758 tests) and at the merged head `7cb411a0` content (5,762 tests); CI Maven Build + Integration Tests green on both pushed heads `972f3397` and `a99db63f`.

## 2. Personas and skills

- Persona: `module-tester` for all four deliverables (both are test work).
- D1 / D3 / D4 skills: `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- D2 skills: `pm-dev-java:java-core`, `pm-dev-java:junit-core`.
- No surface drift: every changed file is within the spec's Expected Surface (`pm-api/.../guard/TestSourceRulesTest.java` and its `src/test/resources/guard/` fixtures, `ShippedProfileUsageModelTest`, `ChatProposalsTest`, `MockRuntimeExtensionLoggingTest`, `NeedsOneCountTest`; `pom.xml` read only). No skill added.

## 3. Hypotheses

- "The recorded coverage (0.72, 0.73) still holds at `1480bb14`" — **refuted**: the fresh measurement is 80.76 % (1,647 of 8,559 missed). Deliverable 4 needed no tests.
- "A single guard in `pm-api` can scan test sources of every module through a relative path" — **confirmed**: the root is resolved from the test's code source and the module list from the root POM's `<module>` declarations; the scan reaches `pm-api`, `pm-mock-runtime` and `pm-operator` test sources in one run.
- "A `ResourceLock` on one shared key per class is enough because the two classes only share the JUL root logger" — **confirmed in the guard and the code**: both classes lock `"jul-root-logger"`; the guard requires that exact key.
- OBSERVED "no `@ResourceLock` exists in Java code" — **refuted**: five exist in `pm-operator` (`PmOperatorTest:67`, `PicocliLanguageTest:43`, `ExitCodesTest:103`, `RefusalStreamTest:64`, `StartDialogueTest:61`). Spec text, no code consequence.

## 4. Findings

- Self-review round 1 (persona-code-reviewer): F2/F3 Javadoc inaccuracies fixed (`78ebefa6`); F5 (no build at the exact head) mitigated by a scoped compile at the head; F4 (`pm-mcp-core` pointer-validator gap) named in the PR body; F1 a spec-dictated limitation. Round 2: **open: none**.
- 24 review threads (CodeRabbit 7, Sourcery 17). Fixed in `972f3397`: shared `jul-root-logger` key required; qualified and reordered `@EnableTestLogger` recognised (whole annotation block read backwards); wrapped `import` matched; split `Path.of("doc", …)` caught (all literals in the call); comments, text blocks and normal strings masked so examples do not trip a rule; module coverage derived from the root POM's `<module>` list. Answered with a reason and resolved: path held in a variable (a dataflow analysis, outside a plain JUnit text scan); `Path.of`/`Paths.get` construction as a read (the spec's keyed set names them); test-package `package-info`/`@NullMarked` (no `pm-api` test package carries either); `new FileReader`/`new FileInputStream` (outside the spec's listed set). All 24 threads resolved; `review-gate` `unresolved_review_threads: 0`, `review_body_findings_total: 0`.

## 5. Reviewers

- **coderabbit** (required): qualifying review at `78ebefa6` (`final_review_risk_coverage` `kind=reviewed`, `coveredCommitId=78ebefa6`) and the resolve row marks `review_complete_after_handling`, so the review stands for the later heads and no re-trigger was required. Its 7 findings were fixed or answered and their threads resolved. A rate-limit notice appeared at `972f3397` ("next included review in 26 minutes"); the qualifying review on record makes the quota policy inapplicable.
- **sourcery** (optional): reviewed `78ebefa6`, findings fixed or answered, threads resolved; re-triggered on `a99db63f` (check then `SKIPPED`). Optional, not gating.

## 6. Operator questions

None asked. No operator free-text message was received.

## 7. Rule check

- guard: none on this harness (unenforced) — this run reports its own actions, not a guard log.
- spec read: `spec_source: ledger_worktree`, no `spec_differ` marker.
- `executor-skew`: `match` (executor `0.1.2241`, lane `0.1.2241`).
- Shell: file reads and searches used the file tools; the shell carried only `git`, the executor, `mvn` through the executor, and `ci`. No guard refusal, no sub-agent dispatched except the read-only self-review, no restarts.
- The base merge (`7cb411a0`) brought `origin/main`'s `.plan/orchestrator` ledger files into the branch; the plan authored none of them.

## 8. Build server

- Setup preflight: `ready`.
- Builds: `daemon_longpoll` for every build. Fallbacks: the first full `verify` hit the daemon's `856 s` bound after 2,697 tests passed (job log `b5187736…`), so it was re-submitted with `--timeout 1800` (job `947c105d`, green, 1,238 s); the merged-head `verify -Ppre-commit` (job `a86fe80f`, green, 1,119 s) and the `-Pcoverage` measurement (green, 191 s) also ran in-process after routing. No `killed` job.
- `runtime_stamp_reason`: none; `plugin_version` is `unknown` (the resolve seam reported no version).

## 9. Residue

- The pointer validator lives in `pm-mcp-core` and is not reachable from `pm-api`; the test states the RFC 6901 rule it checks and the PR names that gap.
- The guard is a shallow source-text scan by the spec's design; a doc read through a variable, constant or parameter is not detected (no such read exists today).
- The shared logger key is a string literal in the two classes, consistent with `pm-operator`'s existing `@ResourceLock("system.in")` precedent.
- No coverage split plan is needed: `pm-api` is already at 80.76 % branch coverage.

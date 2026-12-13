# Landing Analysis: PLAN-237 — mock generic exceptions (D1–D3)

epic: ui-improvements
workstream: WS-01
pr: #737 (merged to `main` as `84ba771ee1bef4e6ebb01548fd774dac8de0a814`, merge-group run 47621157094, success)

> Landing record for one shipped plan. Runbook lane (sender `rb-237-mock-generic-exceptions`, message `rb-237-mock-generic-exceptions-001.md`, drained 2026-12-06). Written by the `analyze` verb after verifying claims against ground truth (the PR through `ci pr queue-state`, the merge diff and the merged code through `git`, the provider's review numbers through `runbook_lane review-gate`).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 inventory and sweep | shipped as specified; one premise changed | markers 34 → 5 (`git grep` at `84ba771e^1` and `84ba771e`); the five kept have a reason on the line above: `MockRuntimeCli.java:266`, `MockHttpServer.java:190`, `MockRuntimeExtension.java:99,121`, `ScenarioLoader.java:1510`. The spec's "reason on the same comment" became the plain marker with the reason above, on the operator's choice (a `: <reason>` suffix is said to make `-Ppre-commit` rewrite the catch; `not shown by reading`) |
| D2 guard | shipped as specified | `ExceptionMarkerGuardTest` with 12 fixtures under `src/test/resources/guard` (10 positive, 2 negative); the leaf traced every positive control against the code; non-vacuity at `scanReachesTheSources` |
| D3 behaviour | shipped; the "green before" clause is not evidenced | `NarrowedCatchFallbackTest` (8 cases), `NarrowedCatchBehaviourTest` (4), `ScenarioLoaderTest` +3 regression cases; the two self-review blockers have tests that reach the real path |

All 23 changed files are in the Expected Surface (7 main files, tests and fixtures under `pm-mock-runtime/src/test/**`). No `pm-api`, `pm-exec`, `pm-operator` or `pm-relay` file, no scenario file, wire name or catalogue text changed.

## Three-Layer Analysis

One read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`); the orchestrator re-read the point recorded below. By reading: no build, no test run, no write.

- **Re-read by the orchestrator at `84ba771e`:** `ScenarioRegistry.java:165` (the narrowed `find` catch, `IllegalArgumentException | UncheckedIOException | ScenarioValidationException`). The leaf's other claims (each narrowing traced to what its try body can throw) are taken from the leaf.
- **Verdict:** no layer-1 contradiction, no major or blocker; layer-2 and layer-3 findings minor and info.

### Layer 1 — Specified

The spec's Emit note had left the same-comment premise to be verified; it did not hold, and the operator chose the plain-marker form. A boundary catch that stays "logs once through the module `LogMessages` record" is met loosely: Http logs through `LOGGER.debug`, Ext through its own helpers, Cli through `err.println`, Loader rethrows. No `LogRecord` was added. Info.

### Layer 2 — Implemented

- **L2-1 (minor):** D3's "green before, green after" is not evidenced (the base worktree had no executor); both `Narrowed*` Javadocs claim "passes on the unchanged tree as well" with no run behind it. By reading the cases hit the retained `IOException` arms, so they are real behaviour tests. `NarrowedCatchFallbackTest.java:35-40`, `NarrowedCatchBehaviourTest.java:34-39`.
- **L2-2 (info):** the landing says the guard test has "8 cases"; the class has 7 test methods running as 14 invocations (8 is exact for `NarrowedCatchFallbackTest`). `ExceptionMarkerGuardTest.java:83-170`.

### Layer 3 — Correct

- **L3-1 (minor):** `ScenarioRegistry.find` was narrowed from `RuntimeException` to three types; a public method now lets other unchecked failures escape. No main-source caller of `ScenarioRegistry.find` was found by the leaf, so the effect is limited to tests and API users; `not shown by reading` that state-representation decoding raises no unchecked type (`ScenarioLoader.java:1140-1144`). Signature unchanged, so Done-when 5 holds. `ScenarioRegistry.java:160-168`.
- **L3-2 (minor):** guard blind spots, beyond what the spec asked: `Throwable` and `Error` are not matched; only `pm-mock-runtime` main is scanned; a marker with a reason anywhere passes; the reason check `[A-Za-z0-9]` rejects a non-ASCII-only reason (the post-merge CodeRabbit nit, still open). `ExceptionMarkerGuardTest.java:74-77,239,259-267`.
- **L3-3 (info):** the kept `ScenarioLoader` boundary now reports a non-object workflow unit as an explicit `IOException` ("a workflow unit must be a JSON object") instead of an NPE message: same exception type and field path, different message text. `ScenarioLoader.java:1609-1618`.

**Layer verdicts:** layer 1 info only; layer 2 minor and info; layer 3 minor and info. No defect that needs the operator at once.

## Conformance to the Project's Own Rules

Marker count and reasons confirmed; no unmarked `catch (RuntimeException|Exception|Throwable|Error)` remains in `pm-mock-runtime` main; no `throw new RuntimeException/Exception`; the new tests use `Generators` and `@EnableGeneratorController`. The four markers outside `pm-mock-runtime` (`pm-api`: `Libc`, `RecipePlanId`, `NativeKernel`) are untouched, as the spec says.

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L2-1 "green before" not evidenced | minor | `NarrowedCatchFallbackTest.java:35-40` |
| L3-1 `ScenarioRegistry.find` swallows less | minor | `ScenarioRegistry.java:160-168` |
| L3-2 guard: `Throwable`/`Error`, scope, reason anywhere, ASCII-only reason check | minor | `ExceptionMarkerGuardTest.java:74-77,239` |
| post-merge CodeRabbit nit: assert the kept list is empty (the file's `keptCleanupMalformedBodyKeepsNothing` asserts only `assertNotNull`) | minor | `NarrowedCatchFallbackTest` |
| L2-2 "8 cases" is 7 methods / 14 invocations; L3-3 message change; L1 loose logging clause | info | named lines |

## Metrics and Anomalies

- Tokens: `unknown`. Model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2241`, plugin version `unknown`.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check` (`missing_keys`: `total_tokens`, `plugin_version`; the sixth landing in a row; recorded with the existing Open Defect). The lane merged `origin/main` into its branch (no rebase, no forced push); the merge brought `.plan/orchestrator/` changes in, none edited.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `2eaaadb1`, `f6a47f2b`, `3e872eaa`; every finding handled. Re-read: `runbook_lane review-gate --pr-number 737 --required-reviewer coderabbit` gives `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, equal to the landing. Sourcery refused on its monthly quota.
- CI/merge: `ci pr queue-state` reports `pr_state: merged`, `merge_commit_sha 84ba771e…`, merge-group run `47621157094` `completed` with `success`.
- Sonar: the landing reports 0 open new-code issues at `3e872eaa`, gate passed at 82.1% new-code coverage, and `sonar_open_new_issues: 0` in the facts. Not re-measured here; the figure is the lane's claim. The two post-merge CodeRabbit threads were answered and resolved by the lane with the reason "deferred".
- Collisions: none observed.

## Reconciliation Actions

- [x] row `status` → `shipped`; `pr` 737; `landing` `landings/PLAN-237.md`; `plan_marshall_plan_id` `rb-237-mock-generic-exceptions`
- [x] epic.md narrative reconciled (STATE, Open Defects)
- [x] inbox message archived, then `archive-plan --plan-id PLAN-237`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile: no layer-3 or major defect; minors and infos stay in this record. Nothing is staged. The two CodeRabbit nits and L3-2 fit one small guard-residue plan, or fold into a future `pm-mock-runtime` plan, on the operator's word.

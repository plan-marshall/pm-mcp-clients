envelope_version=1
sender_type=plan
sender_id=rb-237-mock-generic-exceptions
epic=ui-improvements
kind=landing
created=2026-12-06T07:20:48Z

```landing-facts
schema=landing-facts/1
plan_id=rb-237-mock-generic-exceptions
epic=ui-improvements
pr=#737
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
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

guard: none on this harness (unenforced).

## Deliverables

### D1 — Inventory and sweep — met
- Done-when 1 (markers only with a reason; count 34→5 and each reason): **met**, order `none`. Marker grep at HEAD: 34 → 5. Kept: `MockRuntimeCli` (startup boundary), `MockHttpServer` (handler boundary), `MockRuntimeExtension` setup and teardown (lifecycle boundaries), `ScenarioLoader` (codec-dispatch boundary wrapping every codec refusal). Each is the exact plain marker with its reason on the line above — a `: <reason>` suffix made `-Ppre-commit` rewrite the catch, worked around with the operator's chosen form. Commits `6c212180`, `9cd610f0`, `03a318b7`.
- Done-when 5 (no public API / annotation / scenario-format change): **met**, order `none`. Diff is catch-clause / validation / tests only; signatures unchanged.

### D2 — Guard — met
- Done-when 2 (no unmarked broad catch; guard green and red on each positive control): **met**, order `none`. `ExceptionMarkerGuardTest` green (8 cases). Positive controls each assert one violation: `marker-without-reason`, `marker-empty-block-reason`, `marker-with-suffix`, `marker-with-prefix`, `marker-trailing`, `catch-without-marker`, `catch-with-multicatch-exception`, `catch-runtime-exception`, `catch-multiline`, `catch-after-block-comment`; `clean.txt` and `catch-in-literal.txt` pass. Commits `c827a97b`, `87c636a3`, `03a318b7`, `81dd116d`.

### D3 — Behaviour — met (with one evidence gap)
- Done-when 3 (scoped `verify` green; no scenario/wire/catalogue change): **met**, order `none`. Scoped pre-commit verify green (2642 tests) on `3e872eaa`; whole-tree `verify` green on `3d077d2d` and the merge head. No scenario file, wire name or catalogue text changed.
- Done-when 4 (S1313/S4449/S112 not re-opened; open findings listed): **met**, order `none`. Confirmed read at `3e872eaa`: 0 open new-code issues, 0 hotspots; none of the three rules open; gate passed at 82.1% new-code coverage.
- The deliverable's "first run on the unchanged tree (green before, green after)" is **not evidenced**: the detached base worktree came back `executor_in_worktree: absent`, which §1 treats as not evidence, so it was removed cleanly. The new cases pass on the narrowed head, and the full module suite passes.

## Personas and skills

- D1: `persona-implementer`; skills `pm-dev-java:java-core`, `pm-dev-java-cui:cui-logging`.
- D2, D3: `persona-module-tester`; skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- Self-review and PR triage: `persona-code-reviewer`.
- No skills added for surface drift; every touched file is within the spec's Expected Surface.

## Hypotheses

- "a read or parse failure raises `UncheckedIOException` or the JSON reader's own format exception, so the multi-catch narrows": **refuted** as stated. `JsonTree.parse` throws only `IOException` (`pm-api/.../json/JsonTree.java:55,68`); the plain parse sites narrowed to `IOException`. The `ScenarioLoader` codec dispatch, however, raises an open unchecked set — `ArrayIndexOutOfBoundsException` (`PlanCompletionReport.parseFrom`, separator-only `from`), `NullPointerException` (`TokenUsageRecord.populateLegacyWaste`, null cause), `DateTimeException` (`ProjectSummary.fromMap:136`) — so that boundary is KEPT broad with a reason.
- "the thread and server boundary catches (`MockHttpServer`, `MockRuntimeExtension` setup/teardown, `MockRuntimeCli`) are the false positives that stay": **confirmed**.
- Verify-first (34 markers at HEAD): **confirmed** — 34 at the sweep.

## Findings

- Self-review round 1: **blocker** — `ScenarioLoader` narrowed past `DateTimeParseException` (escaped instead of `ScenarioValidationException`); fixed `7c20cb51` with a regression test.
- Self-review round 2: **blocker** — a non-object workflow unit reached `WorkflowUnit.fromMap` with null (`NullPointerException`); fixed at source `2eaaadb1` with a test.
- Self-review round 3: merge-ready; two accepted nits.
- CodeRabbit: 5 inline findings + 1 nitpick (fixed `87c636a3`); 4 findings (third unchecked escape, trailing marker, empty block-comment reason, scope-kind input) fixed `03a318b7`; `java:S5976` fixed `81dd116d`. All threads answered and resolved.
- Post-merge CodeRabbit findings (after `84ba771e`, deferred): the guard's `[A-Za-z0-9]` reason check should accept Unicode letters; `NarrowedCatchFallbackTest` should assert the kept list is empty rather than non-null. Both threads answered with that reason and resolved.

## Reviewers

- `coderabbit` (required, quota-limited, review_complete_after_handling): qualifying reviews on `2eaaadb1`, `f6a47f2b` and `3e872eaa`; every finding handled; the standing review authorization covered the later heads.
- `sourcery` (optional): refused on monthly quota (resumes 21 December 2026).

## Operator questions

1. Asked how the four kept boundary markers should carry their reason after the `: <reason>` suffix was proved not to suppress the recipe. Selected **"Plain marker + reason line above"**.
2. Asked how to proceed when the required Sonar gate was red only on new-code coverage (53.6% < 80%). Selected **"Add tests to raise coverage, but it must be sensible tests, not coverage only"**. Added `NarrowedCatchFallbackTest` (8 behaviour cases); the gate then passed at 82.1%.

## Rule check

- Guard: none on this harness (unenforced); no guard-log line is evidence either way.
- Spec read from the ledger worktree (`spec_source: ledger_worktree`); no `spec_differ` marker.
- Executor-skew: `match` (executor 0.1.2241, lane 0.1.2241).
- The base-evidence base worktree was created detached at `origin/main`, reported `executor_in_worktree: absent`, and was removed cleanly (never force).
- The branch was brought up to date by merging `origin/main` (`f6a47f2b`) and merged via the merge queue; no rebase, stash, restore or forced push.
- The merge brought `.plan/orchestrator/` changes in from main; none was edited by this run.

## Build server

- Setup preflight: `ready`.
- Every build ran `daemon_longpoll`; no degradation, no launch-fault retry, no killed job.

## Residue

- Post-merge CodeRabbit nits (deferred): Unicode-letter reason check in the guard; assert the kept list is empty in `NarrowedCatchFallbackTest`.
- D3's "green before" base run is not evidenced (base tree had no executor).

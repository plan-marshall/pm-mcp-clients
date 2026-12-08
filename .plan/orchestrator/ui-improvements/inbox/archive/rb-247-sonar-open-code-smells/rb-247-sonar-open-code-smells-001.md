envelope_version=1
sender_type=plan
sender_id=rb-247-sonar-open-code-smells
epic=ui-improvements
kind=landing
created=2026-12-08T19:13:31Z

# PLAN-247 landing — rb-247-sonar-open-code-smells

```landing-facts
schema=landing-facts/1
plan_id=rb-247-sonar-open-code-smells
epic=ui-improvements
pr=#774
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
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

- **D1 `pm-api`**
  - *Done-when 1* (every open `pm-api` key closed by a code change, none by suppression) — **met**; 84 keys; no `@SuppressWarnings`/`NOSONAR`/exclusion added (the only `NOSONAR` in the touched files is pre-existing, `WorkflowCatalogue.java:89`); test evidence order `none` (the closure is read from the analysis, not a test).
  - *Done-when 2* (re-typed signatures covered; a test fails when the null case is handled the other way) — **met**; order `mutation-after`; test `de.planmarshall.api.contract.NullableContractTest` (11 tests, green at `b015c76e`); failing run from mutating the committed fix (`RuntimeLifecycleState.fromValue` absent → `STOPPED`) at commit `b015c76e`, identifier `NullableContractTest.shouldAnswerDocumentedState` — 1 failure, 10 passed; log `.plan/local/worktrees/247-sonar-open-code-smells/.plan/local/marshalld/job-logs/97bcb9da92374b1ba47b000933fe84aa.log`. `Display.word` is covered by the pre-existing `DisplayTest`. Commit `b015c76e`.
- **D2 `pm-mock-runtime`**
  - *Done-when 1* (every open key closed by a code change) — **met**; 31 keys; order `none`.
  - *Done-when 2* (scenario tests green at the head, no scenario file changed) — **met**; order `none`; `verify` green at the merged head (6017 tests) and `git diff --name-only bb87b4e0 59ff0449 | grep scenarios/` is empty. Commit `c560d7df`.
- **D3 `pm-operator` and the PLAN-245 suppressions**
  - *Done-when 1* (every open key closed by a code change) — **met**; 8 keys; order `none`.
  - *Done-when 2* (no class-level `@SuppressWarnings("java:S2583")` left on the four classes) — **met**; none in the tree; order `none`.
  - *Done-when 3* (picocli tests green; a test fails when a removed or re-typed check goes the other way) — **met**; order `mutation-after`; tests `ProjectOpenEntryNullKindTest` (3), `StatusCommandTest.projectWithoutDetailIsShownAsTheRowAlone`, `PlanCommandTest.planWithoutEpicDrawsTheFlatLine`, green at `af1bec8a`; failing runs from mutating the committed fixes — `ProjectOpenEntry` default `plan`→`epic` at commit `7ded3eb0`, identifier `ProjectOpenEntryNullKindTest.shouldNormaliseAbsentKind` (2 failures, log `.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-08-164942.log`), and the `PlanCommand` epic guard inverted at commit `af1bec8a`, identifier `PlanCommandTest.planWithoutEpicDrawsTheFlatLine` (1 failure, log `.plan/local/worktrees/247-sonar-open-code-smells/.plan/local/marshalld/job-logs/9051edc9e8a4452bbfb6aeaed3eb602a.log`). Commits `7ded3eb0`, `af1bec8a`.
- **D4 `pm-web-app`**
  - *Done-when 1* (every open key closed) — **met vacuously**; the read of the open set carries no `pm-web-app` key; order `none`.
  - *Done-when 2* (`npm run quality` and the unit tests pass at the head) — **met**; order `none`; `quality` green (lint + 203 test files, 4164 tests) at `7ded3eb0` (log `.plan/local/plans/NO_PLAN/build-results/default/npm-2026-12-08-170258.log`), and CI's `build / sonar-build` ran the same web checks green on the merged head `61230419` (run 48133306881). The module's content was unchanged by this plan, including after the merge of `main`.

Per-head test runs against pushed heads: `7ded3eb0` verify green (6015); `8669c3b9` verify green (6015); `af1bec8a` verify green (6017); merged head `61230419` verify green (6017). CI green on `8669c3b9`, `af1bec8a` and `61230419`.

## Personas and skills

- Implementation (all four deliverables): `plan-marshall:persona-implementer`, plus — D1–D3 — `plan-marshall:ref-code-quality`, `pm-dev-java:java-core`, `pm-dev-java:java-null-safety`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`; D4 — `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`, `plan-marshall:ref-code-quality`.
- Every self-review round: `plan-marshall:persona-code-reviewer`.
- Skills added for surface drift: none — the changed `pm-exec` file is a Javadoc-only record of the one key no deliverable covers, named in the PR body and below.
- D4 named no domain skill change because it changed no file; its declared skills were loaded as the standard for the module check.

## Hypotheses

- **Confirmed**: "124 issues fit one pull request under 100 files" — 124 issues in 82 files; the branch's net footprint is 91 files (+878/−281), which includes the three new test classes and the merge of `main`.
- **Refuted**: the per-module lead (pm-api 188 / pm-mock-runtime 163 / pm-operator 140 / pm-web-app 9). The open set is pm-api 84, pm-mock-runtime 31, pm-operator 8, pm-exec 1, pm-web-app 0.
- **Refuted**: the per-rule lead (S1192 132 / S4449 127 / S1612 38 / …). The open rules are `java:S4449` 108, `java:S2589` 14, `java:S1313` 1, `java:S112` 1. (The 500-row list the lead came from is unfiltered, as the spec itself warns.)
- **Confirmed by the read**: the 124 open keys match the project measure `violations` 124 on 2026-12-08. No key had closed itself since staging; no file outside the four modules carried an open key except the one `pm-exec` key.

## Findings

- **CI / Sonar on the first head (`7ded3eb0`)**: 9 new-code findings, all introduced by this PR — `java:S9435` 1, `java:S3776` 2, `java:S3358` 1, `java:S4165` 4, `javabugs:S6416` 1. Disposition: all fixed in `8669c3b9` (link parser split per link, hold-acts reader extracted, redundant assignments dropped, negated ternary inverted, an absent required text value refused as a null) — re-read 0 on every head afterwards.
- **Self-review round 1** (pre-merge, `persona-code-reviewer`): 4 minors.
  1. `HarnessEnrolmentResource` now refuses an absent required member with `NullPointerException` where it threw `IllegalArgumentException` — **accepted, named**: forced by `javabugs:S6416` (an IAE on a provably-null path), the JSON readers wrap both into the same `JsonFormatException`, and `Objects.requireNonNull` is the record's own convention for a missing member.
  2. The `pm-mock-runtime` no-fixture fallback of `GET /api/v1/system` prints the engine's own LAN listener host instead of the hardcoded foreign IP — **accepted, named**; scenario-driven answers are untouched (no scenario file changed).
  3. `StatusCommand`/`PlanCommand` null arms had no test — **fixed** in `af1bec8a` (two new tests, one mutation run each side).
  4. `pm-exec/NativeKernel.java` is outside the spec's surface (Javadoc only) — **named here** so it is attributable.
- **Self-review round 2** (merged tree): **clear**; nothing new. Its only note was a consistency *preference* (`requireAbsolutePath` keeps `IllegalArgumentException` for a null path while its siblings now use `NullPointerException`), not a defect — harmonising it would change one more exception type for a contract-violating input, so it stays.
- **CI / PR comments**: none — no bot reviewed the PR (label `skip-bot-review`, see Reviewers); there were no review threads and no review-body findings (`review-gate`: 0 / 0 / 0).

## Reviewers

| Reviewer | Required? | Outcome | History |
|---|---|---|---|
| `coderabbit` | required by configuration | **skipped by the spec's waiver** | No trigger posted; `CodeRabbit` check SKIPPED; no review on record. The operator's word (2026-12-08, quoted in the spec: "use skip-bot-review as pr label") waives the "at least one CodeRabbit review" rule for this plan; the label was set at PR creation. |
| `sourcery` | optional | skipped | No trigger posted (optional, and the same waiver). |

The lane's own `persona-code-reviewer` self-review ran twice (above) and is the review this PR has. **No bot reviewed it**; the landing fact `review_decision` on GitHub is `none`, which is the state the spec asked for.

## Operator questions

none asked. No free-text operator message was received during the run.

## Rule check

- **guard**: `none` on this harness (unenforced) — no guard log exists for the run, and the rule-check counts the run's own actions below.
- **Spec read**: `resolve` read the ledger worktree copy (`spec_source: ledger_worktree`), no `spec_differ` marker. `executor-skew`: `match` (executor and lane text both 0.1.2248).
- **Deviations I must record**:
  1. One shell `sleep 90` while waiting for the sub-agents, and one `git diff --stat` poll of their progress — the lane forbids `sleep` and polling. No other waiting used it.
  2. The self-review subagent received the section-1 rules as a condensed block, not verbatim.
  3. I read public repository sources from `raw.githubusercontent.com` and the public SonarCloud API from the Code Mode runtime to map the analysis' text ranges and flows. Both are this repository's own public data; nothing outside the repository that is not public, and no credential file, config directory or environment dump was read.
  4. `npm run quality` first routed to the daemon and came back `log_file_failed` (the `pm-web-app` sub-tree holds no `.plan`); it was re-run once with `--execution-mode in_process` per the launch-fault rule, then green.
  5. One Maven `module-tests` run hit its 900s bound after 1591 green tests (daemon queue pressure); it was not re-submitted with the same bound — the full `verify` followed instead.
  6. `pr edit` needs a body prepared with `--for edit`; two attempts that passed the `pr-create` slot were refused (`At least one of --title or a prepared body must be provided`) before the right kind was used. No PR content was left stale.
- **Everything else kept**: every build went through the resolved build commands and the default routing; every CI action through `ci`; no `gh`/`glab`/`npm`/`mvn` invoked directly; one command per shell call; file reads/edits through the tools; no repository file edited in the main checkout; no `git stash`/`restore`/`checkout --`/`rebase`/forced push; the base branch was merged, never rebased; `.plan/` writes limited to the temp progress and landing files, the CI body slot, and the one inbox message.

## Build server

- Setup preflight: `ready` (project enrolled). Default routing used for every build; no `killed` job.
- Mechanisms: `daemon_longpoll` 9 builds (all Maven), `in_process_fallback` 1 (the npm quality run, after its launch fault).
- Bound expiry: 1 Maven `module-tests` (900s explicit, after 374s queueing, 1591 tests green before the bound) — recorded, continued with the full `verify` rather than re-submitting the same bound.
- Launch-fault retry: 1 (`log_file_failed` on the npm routing, reason `the submitting project tree … holds no .plan directory`), re-run in-process once, green.
- `runtime_stamp_reason`: none carried by `resolve`.

## Residue

- **`pm-exec NativeKernel.java:229` (`java:S112`) stays open.** `Downcall.call() throws Throwable` is the shape `MethodHandle.invokeExact` declares and every body is one such call; narrowing it would change what callers must catch. The reason is recorded in the interface's Javadoc. No deliverable of the spec covers `pm-exec`, so the plan closes 123 of 124 keys; the orchestrator's post-merge `violations` read of `main` is expected to show exactly this one.
- **`main` after the merge still needs its own analysis read** to confirm `violations` fell from 124 to 1 — the PR's gate only sees new code, as the spec states.
- The `pm-mock-runtime` fallback `network_listener` display change (deviation 2) is the one visible fixture change; if any consumer relies on the old IP in the *no-fixture* fallback, it is this line (`MockRuntimeEngine.handleGetSystem`), not the scenarios.
- No cleanup owed: no base worktree was created, the plan worktree was removed, both refs pruned, and the main checkout is at the merge commit `59ff0449099f017ac5401e8bbb88bc3a0d6d4f09`.

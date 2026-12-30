envelope_version=1
sender_type=plan
sender_id=rb-21-terminal-overview-and-plan-view
epic=ui-improvements-2
kind=landing
created=2026-12-20T04:52:45Z

```landing-facts
schema=landing-facts/1
plan_id=rb-21-terminal-overview-and-plan-view
epic=ui-improvements-2
pr=#897
merge_state=merged
cleanup_owed=false
deliverables_total=7
deliverables_done=7
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2304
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

- **D1 — The bands and the groups: met.** Test-first evidence: failing run `b04ed87b` (compile: overview band/group/glyph/height APIs absent), passing at `ff4016c5`; tests `OverviewBandsTest`, `ProjectsOverviewLevelTest`, `TuiLayoutTest`, `OverviewFormattingTest`. Per-head module-tests/test-compile evidence: `79707376`, `fa1124af`, `a374101a`, `28a4a413`, `111bd5d1`; build gate green at `111bd5d1`. Recorded in the PR body's Test evidence section.
- **D2 — Enter acts, o opens: met.** Test-first evidence: failing run `678b3ee5` (compile: key actions/handler absent), passing at `365f6bbb`; tests `OverviewKeysTest`. Per-head module-tests/test-compile evidence: same pushed heads above; build gate green at `111bd5d1`. Recorded in the PR body's Test evidence section.
- **D3 — The top row: met.** Test-first evidence: failing run `2797e97b` (compile: TuiScreen counts constructor absent), passing at `b2ad774d`; tests `TuiLayoutTest`. Per-head module-tests/test-compile evidence: same pushed heads above; build gate green at `111bd5d1`. Recorded in the PR body's Test evidence section.
- **D4 — The plan view's information: met.** Test-first evidence: failing run `bce1c79a` (compile: waits/hold constructor absent), passing at `50608ca0`; tests `PlanViewLevelTest`, `WorkerActivityLevelTest`. Per-head module-tests/test-compile evidence: same pushed heads above; build gate green at `111bd5d1`. Recorded in the PR body's Test evidence section.
- **D5 — The printed forms: met.** Test-first evidence: failing run `6d9a422a` (compile: `--all`, numbered/80-column APIs absent), passing at `a8d28e98`; tests `NeedsCommandTest`, `StatusCommandTest`, `EpicCommandTest`, transcript goldens. Per-head module-tests/test-compile evidence: same pushed heads above; build gate green at `111bd5d1`. Recorded in the PR body's Test evidence section.
- **D6 — The explorer and the empty states: met.** Test-first evidence: failing run `a2712aa6` (4 test failures), passing at `78c5d4a1`; tests `ProjectsExplorerLevelTest`, `ProjectsOverviewLevelTest`, `TuiKeyRegistryTest`. Per-head module-tests/test-compile evidence: same pushed heads above; build gate green at `111bd5d1`. Recorded in the PR body's Test evidence section.
- **D7 — A plan is shown by its title, and a link event says what the link does: met.** Test-first evidence: failing run `3ae80a83` (compile: `planLabel`/4-arg WorkerActivityLevel absent), passing at `af38215d`; tests `WorkerActivityLevelTest`, `PlanViewFormattingTest`. Per-head module-tests/test-compile evidence: same pushed heads above; build gate green at `111bd5d1`. Recorded in the PR body's Test evidence section.

## Personas and skills

- All seven deliverables used `plan-marshall:persona-implementer` and named `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc` (D7 named `java-core` and `junit-core`); skills added: none.

## Hypotheses

- No unconfirmed hypotheses remain; the review findings and CI/Sonar remediation were confirmed and fixed in commits `79707376`, `fa1124af`, `a374101a`, `28a4a413`, and `111bd5d1`.

## Findings

- Self-review: clear.
- CodeRabbit: 37 inline review threads handled and resolved — 26 fixed in `79707376`, 8 follow-up findings fixed in `a374101a`, 3 final findings fixed in `111bd5d1`; every finding has a disposition line in `.plan/temp/rb-21-terminal-overview-and-plan-view/progress.md`.
- CI: build, integration-tests, native-image, dependency-review, and SonarCloud Code Analysis green on `111bd5d1`; Sonar confirmed 0 open new-code issues at `111bd5d1` (analysis_revision=head_revision).
- Review-gate on `111bd5d1`: `merge_allowed: true`, `reason: all_handled`, unresolved threads 0, review-body findings 0/0/0.

## Reviewers

| Reviewer | Status | Head reviewed | History |
| --- | --- | --- | --- |
| coderabbit (required, quota-limited) | reviewed / handled | `28a4a413`, `111bd5d1` | Findings handled across `79707376`..`111bd5d1`; standing authorization applies; no further trigger needed. |
| sourcery (optional, quota-limited) | refused | none | Refused for PR size (>150,000 diff characters); optional, does not gate. |

## Operator questions

- None asked.

## Rule check

- guard: none on this harness (unenforced).
- Spec read: `spec_source=ledger_worktree`, `spec_differ=true`.
- One shell staging step before the first commit used `git add -A` instead of path-specific staging (rule deviation); subsequent commits staged named paths. A background verify job hung in `PlanViewScenarioTest.emptyActivityDoesNotSeed`; the run killed its own stuck build processes and re-ran `verify` green. Worktree cleanup succeeded, but `switch-and-pull --base main` was refused (`pull_failed: divergent branches` at `pre_sha ff771d6c5c1c534f54c64161000a3b0e72defd73`); the main checkout was not moved by hand.

## Build server

- State: ready. All builds used the daemon long-poll mechanism with no fallbacks; final `verify -Ppre-commit` (job `3bb11a2fe354414b8abbef945bb811c5`) and `verify` (job `50e14613e1b04224ac2925002b2d7526`) green at `111bd5d1`.

## Residue

- Main checkout `switch-and-pull --base main` failed because the checkout has divergent branches; worktree was already removed and branch refs pruned locally and remotely. Operator action is needed only to reconcile the main checkout.
- Merge commit: `ae53f50240a5a161c1698f103aff2d4080a0006e`.

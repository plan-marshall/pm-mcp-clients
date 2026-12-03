envelope_version=1
sender_type=plan
sender_id=rb-212-mock-epic-cancel-rows-and-holds
epic=ui-improvements
kind=landing
created=2026-12-03T16:04:52Z

```landing-facts
schema=landing-facts/1
plan_id=rb-212-mock-epic-cancel-rows-and-holds
epic=ui-improvements
pr=#696
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2232
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## 1. Deliverables

- **D1 (L3-1 — Ended-plan rows on epic cancel):**
  - `cancelEpicPlans` (`pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:6457-6480`, lines `6461-6468`) sets an already-ended plan's non-ended epic row (`planEnded` true, `!rowEnded`) to `STATUS_CANCELLED` (`cancelled`) before continuing without emitting a second `plan.cancelled`.
  - Done-when 1: **met** — `ControlScenarioTest$Epic#cancelBringsEndedPlanRowToCancelledWithoutSecondEvent` (`pm-mock-runtime/src/test/java/de/planmarshall/mock/ControlScenarioTest.java:449-489`); `order`: `test-first`; failing commit `aa1c4ac4`, log `.plan/local/marshalld/job-logs/819028d299d5412a9d943c07a3ff4384.log`; passed at `cf91cc1f` (`.plan/local/marshalld/job-logs/5452a062ce174e42a5c6efd8d4a1f00c.log`), helper-reuse at `4dbd53b2` (`.plan/local/marshalld/job-logs/36ee8b3d47b24b28abd777cc318dd2f2.log`), and strengthened final row count/status assertions (`7` rows, `1` `shipped`, `6` `cancelled`, `1` `plan.cancelled`) at `848ae4de` (`.plan/local/marshalld/job-logs/66664673515b46dbb7cd784998d90e62.log`).
  - Done-when 2: **met** — `ControlScenarioTest$Epic#cancelWithPlans` (`ControlScenarioTest.java:398-444`); `order`: `none`; unchanged test passed at `cf91cc1f` and in subsequent full runs.
- **D2 (L3-2 — Announce `hold.cleared` on plan and epic cancel):**
  - `handlePlanAction` (`MockRuntimeEngine.java:6363-6388`) and `cancelEpicPlans` (`MockRuntimeEngine.java:6465-6466, 6475-6476`) clear holds via `clearHoldsOf(planId)` instead of `removeHolds` and queue `HoldChangedEvent.EVENT_CLEARED` for broadcast after `controlLock` release; unused `removeHolds` was removed, and `scopeOf` (`MockRuntimeEngine.java:2827-2834`) resolves `subject_id`/`subject_kind` via `EventScopeKind.fromWireOrNull` so `hold.*` events reach `/api/v1/plans/{planId}/events` and `/api/v1/epics/{epicId}/events`.
  - Done-when 1: **met** — `ControlScenarioTest$Holds#planCancelClearsHoldAndAnnouncesIt` (`ControlScenarioTest.java:223-252`); `order`: `test-first`; failing commit `ffe8ed4d`, log `.plan/local/marshalld/job-logs/8262ec7f0dc143c7a2a2b54c8a4ff10f.log`; passed at `53a39661` (`.plan/local/marshalld/job-logs/fdcb329f90d347efbab8f71525762f1e.log`).
  - Done-when 2: **met** — `ControlScenarioTest$Epic#epicCancelAnnouncesHoldCleared` (`ControlScenarioTest.java:494-518`); `order`: `test-first`; failing commit `ffe8ed4d`, log `.plan/local/marshalld/job-logs/8262ec7f0dc143c7a2a2b54c8a4ff10f.log`; passed at `53a39661` (`fdcb329f90d347efbab8f71525762f1e.log`).
  - Review follow-up test (Sourcery `PRRT_kwDOVBOtss6_J0rM`): `ControlScenarioTest$Epic#epicCancelClearsHoldLeftOnAlreadyEndedPlan` (`ControlScenarioTest.java:523-553`); `order`: `test-first`; failing commit `00127012`, log `.plan/local/marshalld/job-logs/b71aed0165674c638e318c22c3366032.log`; passed at `4dbd53b2` (`36ee8b3d47b24b28abd777cc318dd2f2.log`).
- **D3 (L3-3 — Refuse `next` on an epic without rows):**
  - `buildEpicActions` (`MockRuntimeEngine.java:6100-6104`) disables `ACTION_NEXT` with `"the epic lists no row"` when `controlEpics.get(epicId) == null`, and `startNextEpicPlan` (`MockRuntimeEngine.java:6522-6525`) throws `IllegalStateException` instead of returning an empty map.
  - Done-when 1: **met** — `MockRuntimeEngineTest#nextOnControlEpicWithoutResourceIsRefused` (`pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java:1304-1334`); `order`: `test-first`; failing commit `bf4dc15a`, log `.plan/local/marshalld/job-logs/97b7d3ca19c6439585c0051e1bcae491.log`; passed at `7b9fb651` (`.plan/local/marshalld/job-logs/52f204308e804d9e8f42b0e7a3f47412.log`), reason equality pinned at `4dbd53b2` (`36ee8b3d47b24b28abd777cc318dd2f2.log`).
  - Done-when 2: **met** — `ControlScenarioTest$Epic#nextPlan` (`ControlScenarioTest.java:558-590`) and `endedPlanIsNotStarted` (`ControlScenarioTest.java:595-612`); `order`: `none`; green at `7b9fb651` (`52f204308e804d9e8f42b0e7a3f47412.log`) and all subsequent builds.
- **Per-head gate builds (`auto` routing, daemon):**
  - `7b9fb651`: `verify -Ppre-commit --timeout 1800` (5711 tests, 0 rewrites, `1d1345e188b441dcb7168c06d45d5bb8.log`), `verify -pl pm-mock-runtime -Pcoverage -am --timeout 1165` (`2b4c72562255426c99890d081a3e81bf.log`), `verify -pl pm-mock-runtime -Pintegration-tests -am --timeout 1165` (1033 tests, `f73943c598b748a59b0ccc646be662b9.log`).
  - `53cab447` (merged `origin/main` `1480bb14`): `verify -Ppre-commit --timeout 1800` (5711 tests, 0 rewrites, `8b2587a1a0784f64a095086c683f6b36.log`).
  - `4dbd53b2`: `verify -Ppre-commit --timeout 1800` (5712 tests, 0 rewrites, `605f2f2937194d22856270a8adf15728.log`), `verify -pl pm-mock-runtime -Pcoverage -am --timeout 1165` (2550 tests, `0611f5ddde6b413ca6eb00c0fda21a79.log`), `verify -pl pm-mock-runtime -Pintegration-tests -am --timeout 1165` (1034 tests, `f5f70d814294424fbfe3ac847f181cde.log`).
  - `f7751919` (merged `origin/main` `ea4acd02`): `verify -Ppre-commit --timeout 1800` (896s, `f2455c4e58ff486faed14ca407957e16.log`), `verify -pl pm-mock-runtime -Pcoverage -am --timeout 1165` (356s, `a083bd37df4440a8828b3fddb2f51a8f.log`), `verify -pl pm-mock-runtime -Pintegration-tests -am --timeout 1165` (1034 tests, `6fd7effe15b64b809989e062c93ca3cc.log`).
  - `3a83169e` (merged `origin/main` `803f1178`): `verify -Ppre-commit --timeout 1800` (842s, `25933fcf83894fddb77bb420b3b97316.log`), `verify -pl pm-mock-runtime -Pcoverage -am --timeout 1165` (238s, `a8c719f73ec349afa33ab168268f3c06.log`), `verify -pl pm-mock-runtime -Pintegration-tests -am --timeout 1165` (1034 tests, `7732ab37c1f64869a3c59afb3d8e43b6.log`).
  - `848ae4de` (final head merged as `9033895d92943196f0ab019c8652648644d2e600`): `verify -Ppre-commit --timeout 1800` (1271s, `180b08cdcc6e4d8083067a5ea7ab2bcf.log`), `verify -pl pm-mock-runtime -Pcoverage -am --timeout 1165` (409s, `82a0acd5109447b8a103137e498c86a9.log`), `verify -pl pm-mock-runtime -Pintegration-tests -am --timeout 1165` (1034 tests, `a508d23423f44f88a95cba776cd9224d.log`).

## 2. Personas and skills

- D1: `plan-marshall:persona-implementer`; `pm-dev-java:java-core`, `pm-dev-java:javadoc`, `pm-dev-java:java-null-safety`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- D2: `plan-marshall:persona-implementer`; `pm-dev-java:java-core`, `pm-dev-java:javadoc`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- D3: `plan-marshall:persona-implementer`; `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- Self-review & PR triage: `plan-marshall:persona-code-reviewer` (`plan-marshall:ref-code-quality`). No skills added for surface drift.

## 3. Hypotheses

- D1 (`the mock records no end for a plan other than ended`): **confirmed** — `MockRuntimeEngine.java:2630-2638`, `2669-2671`, `6354-6362`, `12938-12939` (`STATE_ENDED` is the only recorded end value; `STATUS_CANCELLED` maps to `STATE_ENDED`).
- D3 (`an in-memory Scenario reaches the epic action routes in MockRuntimeEngineTest`): **confirmed** — `MockRuntimeEngine.java:4247-4265`, `4304-4311`, `4357-4375`, `6109-6174` (`MockRuntimeEngine` loads in-memory `Scenario` fixtures with control epics without requiring `resource`).

## 4. Findings

- Self-review round 1: PASS (0 blocking defects; 1 non-blocking preference on reusing `drainPlanEvents` in D1 test, addressed in `4dbd53b2`).
- CI & SonarCloud at `848ae4de`: all checks passed (`SonarCloud Code Analysis`, `build (25)`, `build (27)`, `quarkus-alignment`, `integration-tests`, `dependency-review`), `0` confirmed new issues, `gate_status=OK`, `90.0%` new coverage. Merge-queue run `47142300475` succeeded.
- PR #696 threads (all replied to and resolved, `unresolved_review_threads: 0`):
  - `sourcery-ai thread PRRT_kwDOVBOtss6_J0rM` (`4dbd53b2`): fixed already-ended child-plan hold clearing in `cancelEpicPlans` with test-first regression test `epicCancelClearsHoldLeftOnAlreadyEndedPlan` (`00127012`).
  - `sourcery-ai thread PRRT_kwDOVBOtss6_J0sB` (`4dbd53b2`): pinned `"the epic lists no row"` equality check in `MockRuntimeEngineTest:1323`.
  - `coderabbit thread PRRT_kwDOVBOtss6_NoeJ` (`848ae4de`): replaced hardcoded `liveStatuses` set in `ControlScenarioTest:476-486` with exact row count and final status assertions (`7` rows total, `1` `shipped`, `6` `cancelled`).
  - `sourcery-ai thread PRRT_kwDOVBOtss6_J0rU` & `PRRT_kwDOVBOtss6_MUzn` (declined): D2 specifies clearing child-plan holds in `cancelEpicPlans` via `clearHoldsOf` while keeping changes minimal.
  - `sourcery-ai thread PRRT_kwDOVBOtss6_J0rk` & `PRRT_kwDOVBOtss6_MUze` (declined): `clearHoldsOf`/`holdFor`/`handleListHolds` are pre-existing helpers keyed by `subjectId`; minimal scope preserves existing lookup semantics.
  - `sourcery-ai thread PRRT_kwDOVBOtss6_J0ru`, `PRRT_kwDOVBOtss6_MUzu`, & `coderabbit thread PRRT_kwDOVBOtss6_Nod0` (declined): D3 is scoped to `controlEpics.get(epicId) == null`; non-null `EpicResource` with empty rows returns `200 not_started`, and changing that would alter other behavior outside PLAN-212 scope.
  - `sourcery-ai thread PRRT_kwDOVBOtss6_J0r2` (declined): `controlLock` must be released before `broadcastEvent` to avoid listener deadlock; per-subject event queue is outside PLAN-212 minimal scope.
  - `sourcery-ai thread PRRT_kwDOVBOtss6_MUzR` (declined): `/mock` is the loopback test-control surface and `scopeOf` routes `subject_id`/`subject_kind` symmetrically with `plan_id`/`epic_id`/`scope`; `/mock/broadcast` access control is outside PLAN-212 scope.

## 5. Reviewers

- `coderabbit` (required, `quota_limited=true`, `review_complete_after_handling=true`):
  - PR #693 (`7b9fb651`): refused on quota at `2026-12-03T10:14:04Z`; silent after 90-min re-trigger (`11:45:15Z`) and escalated trigger (`11:51:37Z`); closed PR #693 unmerged per §6 step 7.2.
  - PR #696: silent on `7b9fb651`; refused on quota on `53cab447` (`12:37:52Z`); reviewed cleanly on `4dbd53b2` (`IC_kwDOVBOtss8AAAABt72mWA`, `final_review_risk_coverage kind=reviewed`, `coveredCommitId=4dbd53b2a7eb559f1ce4b5cbf20ec1f4b5339b23`, 0 actionable comments); reviewed `3a83169e` (`PRR_kwDOVBOtss8AAAABb-MuDA`, 2 inline threads handled, `final_review_risk_coverage kind=reviewed`, `coveredCommitId=3a83169e83b6b75ad1b86ef0f7d533f3fd997367`); skipped on `848ae4de` per `review_complete_after_handling=true` with qualifying reviews on record.
- `sourcery` (optional, `quota_limited=true`, `review_complete_after_handling=false`):
  - PR #693 (`7b9fb651`): refused on quota (`10:14:20Z`).
  - PR #696: refused on hard quota on `7b9fb651` (`11:58:32Z`, `11:59:24Z`); reviewed `53cab447` (`PRR_kwDOVBOtss8AAAABb8MraQ`, 6 inline threads); reviewed `f7751919` (`PRR_kwDOVBOtss8AAAABb9gLXw`, 4 inline threads); refused on hard quota on `848ae4de` (`15:17:09Z`).

## 6. Operator questions

none asked.

## 7. Rule check

- `guard: none on this harness (unenforced)`.
- `spec_source`: `ledger_worktree` (no `spec_differ`).
- `executor-skew`: `match` (`0.1.2232`).
- Mailbox reads 1–3: resolved `inbox_read_command` (`--plan-id 212-mock-epic-cancel-rows-and-holds`) returned `error: invalid_target_plan` (`^[a-z][a-z0-9-]*$`); probing with `--plan-id rb-212-mock-epic-cancel-rows-and-holds` returned `mailbox_state: no_mailbox`, `count: 0`.
- Re-running `runbook_lane resolve` on `main` at landing time returned `error: build_command_unresolvable` (`canonicals: [quality-gate, verify]`); `platform_runtime runtime-info` supplied the landing runtime stamp (`harness: antigravity`, `bundle_version: 0.1.0`, `executor_version: 0.1.2232`).
- All section 1 rules (scope, test-first evidence, executor-only, shell, `.plan/` state, git, commit trailer, review quota policy) kept.

## 8. Build server

- Setup preflight: `ready` (daemon `daemon_longpoll` used for all builds; `in_process_fallback`: 0).
- Timeouts/re-attaches recorded: `verify -Ppre-commit --timeout 1165` at `7b9fb651` timed out at explicit `1165s` and passed with `--timeout 1800`; `verify -pl pm-mock-runtime -Pcoverage -am` default `300s` at `7b9fb651` timed out and passed with `--timeout 1165`; builds exceeding the `300s` daemon long-poll bound (`f2455c4e58ff486faed14ca407957e16`, `a083bd37df4440a8828b3fddb2f51a8f`, `25933fcf83894fddb77bb420b3b97316`, `a8c719f73ec349afa33ab168268f3c06`, `180b08cdcc6e4d8083067a5ea7ab2bcf`, `82a0acd5109447b8a103137e498c86a9`) were re-attached with `build_server wait --plan-id NO_PLAN --bound 1500` and completed `success`.
- `runtime_stamp_reason`: `platform_runtime runtime-info` on `antigravity` reported `transcripts: none` and omitted `model`/`effort` (recorded as `unknown`), and landing-time `runbook_lane resolve` returned `build_command_unresolvable`.

## 9. Residue

- PR #693 closed unmerged per §6 step 7.2 after CodeRabbit quota + silent escalation.
- Out-of-scope suggestions declined cleanly on PR #696: clearing epic-subject holds on epic cancel (`PRRT_kwDOVBOtss6_J0rU` / `MUzn`), matching `subject_kind` in `clearHoldsOf` (`PRRT_kwDOVBOtss6_J0rk` / `MUze`), refusing `next` for non-null `EpicResource` with empty rows (`PRRT_kwDOVBOtss6_J0ru` / `MUzu` / `Nod0`), per-subject hold-event ordering queue (`PRRT_kwDOVBOtss6_J0r2`), and `/mock/broadcast` authentication (`PRRT_kwDOVBOtss6_MUzR`). None blocking.

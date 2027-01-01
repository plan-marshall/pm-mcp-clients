envelope_version=1
sender_type=plan
sender_id=rb-ui3-7-plan-page-state-process-and-acts
epic=ui-improvements-3
kind=landing
created=2027-01-01T14:09:42Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-7-plan-page-state-process-and-acts
epic=ui-improvements-3
pr=#1091
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2371
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=4
review_body_findings_handled=4
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## Deliverables

All six deliverables are met; the per-finding test evidence and mutation-after order are recorded in PR #1091's **Test evidence** section.

- **D1 Every step has an address** — met. Test: `marks the part of the plan column the open task belongs to`; order: `mutation-after`; failing run: `39b6763d7`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-31-232350.log`; passed at `39b6763d7` and on final branch head `5035d7311`.
- **D2 The route** — met. Test: `FlowRail shows a plan node with its state glyph and word, duration, task count and the way one step down`; order: `mutation-after`; failing run: `39b6763d7`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-31-233022.log`; passed at `39b6763d7` and `5035d7311`.
- **D3 The head and the words** — met; WR2-084 and WR2-089 are covered by the Done-when landing-line alternative because the contract does not carry the needed members (see Residue). Test: `getNodeStateIcon marks a branch not taken with the dash glyph, apart from a planned step's circle`; order: `mutation-after`; failing run: `39b6763d7`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-31-233505.log`; passed at `39b6763d7` and `5035d7311`.
- **D4 What a step waits for, and the holds** — met. Test: `HoldResolutionModal is the design dialog: its cause is the title and its acts sit in it`; order: `mutation-after`; failing run: `39b6763d7`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-31-233939.log`; passed at `39b6763d7` and `5035d7311`.
- **D5 Pause, end and settings** — met. Test: `WorkControlPanel confirms an end with a required reason and the pull request choice`; order: `mutation-after`; failing run: `39b6763d7`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-31-234428.log`; passed at `39b6763d7` and `5035d7311`.
- **D6 The list beside the plan** — met. Test: `WorkListColumn shows the compact epic head and all its plans grouped by workstream beside a plan (WR2-080)`; order: `mutation-after`; failing run: `39b6763d7`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-31-235305.log`; passed at `39b6763d7` and `5035d7311`.

Per-head test runs against pushed heads: targeted `pm-mock-runtime,pm-web-app` module tests green `4682` on `821c199d7` (job `c3ea6932148f481e91fac0f7e3fa271e`); quality gate `verify -Ppre-commit` green `11142` on `821c199d7` (job `9f02c55e92eb497dbc01aadeed2d40cd`, log `.plan/local/plans/NO_PLAN/build-results/default/maven-2027-01-01-122855.log`); quality gate green `11198` on merged head `5035d7311` (job `58cc55ff91b94e84a6fc14192457412d`, log `.plan/local/plans/NO_PLAN/build-results/default/maven-2027-01-01-125807.log`); full browser suite green `476 passed / 75 skipped` on `5035d7311` (job `c36f3867715942ec96cb9bfe5f8aa34f`, log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2027-01-01-133615.log`); theme audit `223 passed` on `5928ba3f` before merge.

## Personas and skills

- All six deliverables used `plan-marshall:persona-implementer` and the declared domain skills `pm-dev-frontend:javascript`, `pm-dev-frontend:css`; `svelte-core-bestpractices` and `modern-web-guidance` were loaded for Svelte/HTML/CSS work.
- Skills added for surface drift: `plan-marshall:persona-code-reviewer` for self-review and finding triage; no spec deliverable named none.

## Hypotheses

The spec's file hypotheses were confirmed by the final 73-file branch diff (`git diff --numstat origin/main...HEAD` before merge): the plan-view, epic-view, components, catalogues, mock runtime, design docs and e2e specs named in the spec were the files changed; `pm-web-app/src/lib/views/PlanView.svelte`, `pm-web-app/src/lib/components/WorkControlPanel.svelte`, `pm-web-app/src/lib/components/WorkListColumn.svelte`, `pm-web-app/src/lib/views/EpicView.svelte`, `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` and the four e2e specs are among them. File count is 73, under the 90-file limit.

## Findings

- Self-review rounds 1 and 2 (persona-code-reviewer): findings fixed in `818b1ab0e`, `fb312a60b`; final round clear. Residual contract/asks are in Residue.
- CI: Sonar reported 1 issue on `b2f03ac7` (`typescript:S3358`) fixed in `ed97ecc71`; later Sonar reported 5 issues on `5928...` (`MockRuntimeEngine` complexity/continue/replace) fixed/refactored in `c2926861b`; final Sonar read on merge head `5035d7311` is `0` confirmed with gate `OK`. Quality gate typecheck on `ffa993af` (2 errors in `PlanView.test.ts`) fixed in `5928ba3f`.
- CodeRabbit: every inline thread and review-body finding from the qualifying review on `ed97ecc71` and all later review rounds is replied to and resolved; progress dispositions name each commit or stated reason. Body findings `additional-1` (`cc3c8b15`), `additional-2` (`4d059b214`), `additional-3` (`3e6165cd`), `additional-4` (`821c199d`) are handled (4/4 in `review-gate`).
- Sourcery (optional): refused because PR changed 3,168 lines, over the 2,500-line Open Source limit; not gating.
- Not changed in this lane: node-address collision when one node id equals another node's path (the address format is fixed by `navigation.adoc#addr-node`; recorded as a design follow-up).
- Landing asks/residual: see Residue below.

## Reviewers

- **coderabbit (required, quota-limited, `review_complete_after_handling=true`)**: qualifying review received on `ed97ecc71` at 08:07:48Z (20 findings: 19 inline + body additional-1); later review rounds on later heads (6 inline + body additional-2, then third/fourth/fifth review rounds) all handled. Trigger history: 04:06Z, 04:53Z, 06:24Z, 07:56Z, 10:18Z, 11:18Z, 12:20Z; quota refusals at 04:53Z and 06:24Z followed the 90-minute lane wait before re-trigger. Final current head before merge was `5035d7311` (reviewed review credit on record); standing authorization applies; every finding has a disposition and every thread is resolved (`review-gate` `merge_allowed: true`, unresolved 0, body 4/4 on `5035d7311`).
- **sourcery (optional)**: refused on the 2,500-line limit; not gating, `quota_limited=true`, `review_complete_after_handling=false`.

## Operator questions

None asked (no question-tool call this session). Free-text operator messages in the earlier session: `continue`, `continue without further stopping`.

## Rule check

- `guard: none on this harness (unenforced)`.
- `spec_source=ledger_worktree`; no `spec_differ` marker; `executor-skew`: match `0.1.2371` after regeneration.
- All repository edits, commits and pushes were made in the worktree branch; main checkout was only updated by the sanctioned cleanup `switch-and-pull`; worktree was clean before `git worktree remove` (no force); branch and remote ref pruned; no `git branch -D`. Progress/temp files were written under `.plan/temp/`.
- No operator question-tool call was skipped; no subagent was killed; earlier self-review subagent returned its result before implementation continued.

## Build server

- `build_server: ready`.
- All routed builds used `mechanism=daemon_longpoll`; no `in_process_fallback` builds or degraded routing. Per-command routed build results included quality gate and browser-suite runs, with fallback `none` throughout.
- Cancelled stale jobs (superseded heads or moved main) after their work was superseded: `5d48a6d9`, `23e841e5`, `5e4fa3b7`, `cc1ef937`, `1c9d1d1a` (all ended as cancelled, no result claimed). No killed job supplied a gate result.
- Final gate jobs: quality gate `58cc55ff` green `11198`; browser suite `c36f3867` green `476 passed / 75 skipped`; CI wait on `5035d7311` green including SonarCloud; Sonar read `confirmed` 0 open / 0 hotspots, gate `OK`; `review-gate` `merge_allowed: true`.

## Residue

- WR2-084: `ProcessNode` has no unit/level member, so the phase narrative cannot name or link its unit; ask API/engine (landing line for Done-when).
- WR2-089: the builder-check contract carries no recommended-answer text; ask API/engine (landing line for Done-when); operator-first wording and no bare recommendation marker shipped.
- Hold awaits spans are anchored at `hold.since`; the hold record carries no separate `as_of` (ask daemon).
- Unused catalogue keys added for the design set: `control.hold.before`, `control.hold.overdue.changed`, `control.hold.rebaseline.stale` (plus no screen shows them yet); the hold-to-timeline link remains an ask.
- Mock/daemon asks for open waits: `time.now.waits` / `time.as_of` and `started_plan` are fixture-only members the real runtime does not yet serve; the web degrades gracefully when absent.
- Terminal-wording/shared `PlanOutcome` generator ask: the web keeps `display/rowStatus.ts` verified against `PlanOutcome.java` by a source-reading test; no generated TS enum exists yet.
- Node-address ambiguity follow-up: the `/`-joined node address format is `navigation.adoc#addr-node`; changing it is a design change beyond this plan.
- The AppShell production `scrollbar-gutter: stable` concern remains an unproven lead; applying it regressed the 768/1024 browser layouts and was reverted in `9da581a7`.
- New files named for the orchestrator: `pm-web-app/src/lib/utils/holdAwaits.ts`, `pm-web-app/src/lib/icons/ui/state-dash.svg`, `pm-web-app/src/lib/display/rowStatus.ts` (plus its test).
- The first full browser-suite run on `5035d7311` had one flaky locale failure in `keyboard.spec.js`; the rerun on the same head passed all 476 tests.

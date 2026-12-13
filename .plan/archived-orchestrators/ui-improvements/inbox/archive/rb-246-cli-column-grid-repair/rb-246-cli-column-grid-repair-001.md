envelope_version=1
sender_type=plan
sender_id=rb-246-cli-column-grid-repair
epic=ui-improvements
kind=landing
created=2026-12-08T19:11:16Z

```landing-facts
schema=landing-facts/1
plan_id=rb-246-cli-column-grid-repair
epic=ui-improvements
pr=#773
merge_state=merged
cleanup_owed=true
deliverables_total=5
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

# PLAN-246 — the column grid repaired, landing

guard: none on this harness (unenforced).

The branch merged as `accbba4c5ab20fb00c9951c8cfd8f02542ea3fcb` (PR #773). The pre-commit rewrites of the gate itself are committed in `41868da0`, `3978d758`, `96cde7f8`; they are unrelated to the plan and change no behaviour.

## Deliverables

- **D1 / DW1 — met.** `SystemWorkerRowTest.drawsTheDesignsOrder` (100 and 160 columns, role→harness→model→state→plan, state RUNNING); order `test-first`; failing at `2a139b34` (base tree, red log `.plan/temp/terminal/246-cli-column-grid-repair/red-base-2a139b34.log`, job `392d5a7f7bc14a06aec13a4a828fbb17`); commits `8e0155c4`, `676fec9d`, `93de09ed`, `1546a67a`, `bff301ac`. The PR body's Test evidence names the base head; `2a139b34` is the PLAN-50 head the clause names, and `RowLayout` differs from `84d7953a` by an import only.
- **D1 / DW2 — met.** `NeedColumnsTest.needsFitTheColumn` (13 kinds, en + de, literal words, ≤ `NEED_COLUMNS`) and `countPrefixUsesTheShortWord` (`! 2 · wartet`); order `none`.
- **D2 / DW1 — met.** `PlanCommandTest.printedTaskRowsDropTheImpliedOutcome` (literal done/success and failed/failure lines); order `test-first`; failing at `2a139b34`; commit `bab2a6e6`.
- **D2 / DW2 — met.** `plan-view.transcript` carries no `· success`; `PlanViewTranscriptTest`; order `none`.
- **D3 / DW1 — met.** `EndedWorkLevelTest.endedRowsUseTheGrid` and `EpicViewLevelTest.planRowsUseTheGrid` (100/160 plus 80 for both, German state words checked for `…`); order `test-first`; failing at `2a139b34`; commits `45a280ae`, `93de09ed`, `f3449687`.
- **D3 / DW2 — met.** `git grep -nE 'String\.format\("%s  %-36s' -- pm-operator/src/main` finds no line; order `none`.
- **D4 / DW1 — met.** `PlanViewLevelTest.noRowRepeatsAFact` (fails at `2a139b34` line 161), `RowLayoutRolesTest.idAndSubjectRoles`, `SystemFullScreenTest.workerRowUsesTheGridOrder`, `OverviewFullScreenTest.endedWorkRowUsesTheGrid`; order `test-first`; failing at `2a139b34`; commit `99522aa4`/`737cc9b9`.
- **D4 / DW2 — met.** `RowLayoutTest` and `RowLayoutRolesTest` carry `@EnableGeneratorController` and draw input from `Generators`; order `none`.
- **D5 / DW1 — NOT MET AS WRITTEN.** `validate` passes all three documents and `docs review` is clean (`.plan/temp/terminal/246-cli-column-grid-repair/docs-review-{15,16,25}.json`, 0 issues), but `verify-links` reports 5 + 3 + 7 pre-existing cross-repository links (`plan-marshall-documentation`, `pm-mcp-core`) broken because the four-level-up sibling checkouts do not exist under the worktree; the changed links are internal and valid. `deliverables_done` is therefore 4 of 5.

Terminal check: `pm-operator/src/test/resources/screen-captures/PLAN-246.txt`; before `.plan/temp/terminal/246-cli-column-grid-repair/before/`, after `.../after/`; en/de at 120/100/80. The worker row before `busy planner claude opus-4.5 fix-relay`, after `planner claude opus-4.5 busy fix-relay`; the ended row before `▸ plan … merged`, after `merged ▸ plan … #214`.

## Personas and skills

- Steps: D1–D3 `persona-implementer`, D4 `persona-module-tester`, D5 `persona-documenter` (per the spec's `Persona:` lines). The self-review rounds loaded `persona-code-reviewer`; the docs steps loaded `pm-documents:ref-asciidoc` and `pm-documents:ref-documentation`.
- Deliverables: D1–D3 `pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing`; D4 `pm-dev-java:junit-core, pm-dev-java-cui:cui-testing`; D5 `pm-documents:ref-asciidoc, pm-documents:ref-documentation`. No skill was added for surface drift; `ReportRoles` is the one new production type and is explained in the PR.

## Hypotheses

- D3 `EpicViewLevel` and the system sub-lines keep private formats — confirmed at `EpicViewLevel.planRowSegments`, `SystemView.modelLine` (`%-22s`); the model/job sub-lines are detail lines under a figure and keep their format.
- D1 the German/English need words cut — confirmed (`NEED_COLUMNS` includes `! `; `! Entscheidung` 14, `! waits for you` 15).
- D2 the pre-PLAN-50 printed tree carried no outcome — confirmed (`git show 6ae19160:.../plan-view.transcript` has no `· success`).
- D4 `ReportsCommand.subjectRole` already maps a report kind to a role — confirmed (`ReportsCommand.subjectRole`); it moved to `ReportRoles` for the view.

## Findings

- Self-review round 1: 17 findings; the HIGH one — the converted rows cut the German state words — fixed by `overview.epic.status.short.*` and `overview.ended.short.*` (`93de09ed`); the doc wireframes, the role-test tautology and the epic 80 case fixed in `478783a2`/`f3449687`; `assertPlainCell` fixed in `11fb4f51`.
- Self-review round 2: the `assertPlainCell` literal, the generated node title, the 16-plan-view state column and the English `given back` word fixed in `11fb4f51`.
- Self-review round 3: clear with the accepted residuals below.
- CodeRabbit (head `74a6d1a1`): three Minor inline findings — the count-prefixed need marker, the model column width, and a half-drawn-screen wait — all fixed in `1546a67a`, each thread replied to and resolved.
- Sonar: 5 → 3 → 2 → 0 new-code issues as the refactors landed (`3abc4377`, `08e85434`, `1546a67a`, `bff301ac`); final quality gate passed, 0 new issues, 89.5% new coverage.
- CI: `pm-mock-runtime` `ChatReplyEvents` hung twice on the daemon bound and passed on retry; `pm-operator/start.sh` errored once and passed on retry; neither module is touched by this plan.

## Reviewers

- CodeRabbit (required): reviewed `74a6d1a1` with the `final_review_risk_coverage` marker (`kind=reviewed`); three findings handled; the resolve marks it `review_complete_after_handling`, so the later heads (the refactors and the main merge) are covered and no re-trigger was posted. `review-gate` on the merge head `f3e830a3`: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`.
- Sourcery (optional): refused on the monthly quota ("reviews resume 21 December 2026"); optional, not a gate.

## Operator questions

None asked. The only user message was the lane invocation.

## Rule check

- guard: none on this harness (unenforced), so "all kept" is not claimed. The run's own shell actions: the base-tree test copies used `cp` (the base-evidence recipe), the `.bak` files the asciidoc formatter wrote were removed with `rm`, and the base tree's owner marker was written with the file tool. The main checkout was never edited.
- The spec read came from the ledger worktree (`spec_source: ledger_worktree`); no `spec_differ` was reported.
- `executor-skew`: `match` (0.1.2248 both).
- The base tree `.plan/local/worktrees/246-cli-column-grid-repair-base` (detached at `2a139b34`) remains: it carries the nine copied test files, `SystemWorkerRowTest`, `NeedColumnsTest`, `PLAN-246.txt` and the owner marker, so `git worktree remove` refuses without force; `cleanup_owed=true` names it.
- Two flaky timeouts: the local integration run (job `00fe6f08`) and the local pre-commit run (job `a3aed42c`) both hit the 1742s daemon bound on the untouched `pm-mock-runtime` `ChatReplyEvents`; both passed on retry.

## Build server

Setup preflight `ready`. Every build routed (`daemon_longpoll`), none fell back; no job was killed. The full `verify -Ppre-commit` at the merge head `f3e830a3` is green (job `e20182ad`); the scoped verify, `-Pintegration-tests`, `-Pcoverage` and full verify are green at the pre-merge heads (jobs `10c9b292`, `3ac5c541`, `96cd8ff4`, `f529b251`), and the merge head's CI (`build (25)`, `build (27)`, `sonar-build`, `integration-tests`) is green on `f3e830a3`. The timeout flake above is the only blemish.

## Residue

- D5's `verify-links` clause is not met in this worktree (the pre-existing cross-repo links); CI with sibling checkouts is the verifying environment.
- The base tree above is owed a removal once its copied evidence files are cleared.
- The running-work overview's need cell has no terminal capture (`plans` opens the needs list in that scenario); `NeedColumnsTest` is its evidence.
- `! 2 · decision` still cuts in English (14 cells), as the 2026-12-03 decision allows; the German short word now fits.

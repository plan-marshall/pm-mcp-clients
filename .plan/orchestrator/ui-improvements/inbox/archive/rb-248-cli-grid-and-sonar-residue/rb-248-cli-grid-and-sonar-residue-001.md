envelope_version=1
sender_type=plan
sender_id=rb-248-cli-grid-and-sonar-residue
epic=ui-improvements
kind=landing
created=2026-12-09T05:26:44Z

```landing-facts
schema=landing-facts/1
plan_id=rb-248-cli-grid-and-sonar-residue
epic=ui-improvements
pr=#779
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-248 — the residue of PLAN-246 and PLAN-247

Merged as a1535b49 (PR #779, queue settle `merged`, merge-group run 48234456100 green). One dequeue before it: merge-group run 48188409019 failed on `StartScriptTest.backgroundRunWritesPidFile » JUnit Failed to close extension context` (3291 tests, 0 failures, 1 error) while the same head's pull-request builds and the local `verify` were green; the operator chose "re-enqueue the merge queue" and the second run passed.

## 1. Deliverables

**D1 — the two open Sonar keys: met.**
- *Both keys closed by a code change, no suppression; the open set names no `java:S4449` for the two files at the head* — order `none`; `read_open_issues` at `be0fd67e`: `count_status: confirmed`, **0** open new-code issues, gate passed, 0 hotspots; the branch analysis lists none for `StartRegistry` or `HarnessEnrolmentResource`. Commit `e10991b0`.
- *A `@Nullable` added to a public `pm-api` signature is named once per site, and a test fails when the null case is handled the other way* — **no `@Nullable` was added**: both records keep their non-null contract and both sites are closed at the call site (the deliverable's second option); named in the PR body. Order `mutation-after`: `HarnessRolesResourcesTest.harnessEnrolmentRefusesAMissingMember` red with the presence check reverted (`.plan/local/plans/NO_PLAN/build-results/pm-api/maven-2026-12-08-215844.log`), `StartRecordsTest.recipeRefDefaultsAbsentMembers` red from mutating the committed normalisation (`.plan/…/pm-api/maven-2026-12-08-203515.log`). Commit `e10991b0`.

**D2 — the tests that cannot fail, and the generator input: met.**
- *Each rewritten `plainTextUnchanged` fails on a mutation run* — order `mutation-after`; five runs, logs under `.plan/local/plans/NO_PLAN/build-results/pm-operator/`: `maven-2026-12-08-204329.log` (PlanView state), `204509.log` (need), `204823.log` (report title), `204914.log` (worker state), `215952.log` (explorer need fact). Commit `20b4e9bf`.
- *The two "one line at 80" assertions fail on width or on a cell cut before the title* — order `mutation-after`; `205333.log` (`plainRoom` +10) and `205409.log` (state cell cut first), both failing `EpicViewLevelTest.planRowsUseTheGrid` and `EndedWorkLevelTest.endedRowsUseTheGrid`.
- *`EndedWorkLevelTest` carries `@EnableGeneratorController`, input from `Generators`* — order `none`; read in the diff.

**D3 — the stale wireframes: met.**
- *Each corrected wireframe equals the render at 120 columns; the render named; a side-by-side* — order `none`; both blocks equal the code's render byte for byte (separators 119 cells, no trailing whitespace), renders under `.plan/temp/terminal/248/{d3,after}/`, capture set `PLAN-248` (project screen) and `PLAN-50` (system screen); the side-by-side is in the PR body. Commit `8823efbe`.
- *`validate` and `docs review` pass; `verify-links` judged from the main checkout* — order `none`; `validate` 0 errors and `docs review` 0 issues for both, `verify-links` 0 broken of 54 and 33 **from the main checkout** (from the nested worktree the five cross-repository links do not resolve, as the deliverable says).

**D4 — the explorer noun and the report row: met.**
- *The explorer row at 120 and 100, en and de, shows the noun and the count; below 100 it is the plain row* — order `test-first` (base-evidence); `ProjectsExplorerLevelTest.needInWords` red at base `5545f4bb` (`.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-08-212404.log`), green in `verify`. Commit `e86a5082` (fixed on in `daa814c5`, `2132ac8b`).
- *A report row names the plan once, the outcome after `ended:`, in its role; both catalogues change and parity passes* — order `test-first` for the text (same base log) and `mutation-after` for the role; with `ReportRoles.endedRole` reverted the role tests fail (`.plan/…/pm-operator/maven-2026-12-08-221706.log`). Commits `e86a5082`, `2132ac8b`, `27768922`.
- *`17-projects.adoc` and `shared/reports.adoc` show what the code draws* — order `none`; the explorer block equals the render, the subject examples corrected, `validate` unchanged against `main`.

Per-head test runs: local `verify` 6059 at `27768922` (log `711db5e6`), 6059 at `b690b347` (log `122ac6b0`), 6094 at the merge head `be0fd67e` (log `393402f5`), plus CI `Maven Build`/`Integration Tests` on every pushed head (green).

## 2. Personas and skills

- D1: `persona-implementer`; skills `plan-marshall:ref-code-quality`, `pm-dev-java:java-core`, `pm-dev-java:java-null-safety`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- D2: `persona-module-tester`; `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- D3: `persona-documenter`; `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`.
- D4: `persona-implementer`; `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-documents:ref-asciidoc`.
- Self-review and PR triage: `persona-code-reviewer`.
- Skills added for surface drift: `pm-dev-java:java-core`/`junit-core` covered; the mock-runtime modules and the web e2e selectors were touched under the same Java/web standards; nothing dropped.

## 3. Hypotheses

- `StartRegistry:391` passes nullable `description`/`origin` — **confirmed**; `HarnessEnrolmentResource:184` passes four nullable members — **confirmed**.
- The code draws `! landing` — **confirmed** at the render (`! landing`, not `! landing failed`).
- `project.explorer.needs_you` is read nowhere on the explorer path — **confirmed** (only `ProjectsCommand`, the printed list).
- `report.subject.epic_ended` repeats the epic the same way — **confirmed**; `{epic}` removed too.
- `RowLayoutRolesTest.assertPlainCell` selects the cell by the expected text — **confirmed** (the Explorer test compared a cell with itself).

## 4. Findings

- Self-review round 1: 13 findings — 10 fixed (`daa814c5`), 1 answered (15-overview:152, out of scope), 2 accepted as documented deviations.
- Self-review round 2: 10 findings — R1–R4 fixed (`2132ac8b`), the rest answered or accepted.
- Self-review round 3: no code-level blocker; the stale `d4b` renders and one PR-body contradiction fixed before the PR was listed.
- CodeRabbit (11 inline threads at `b690b347`): 5 fixed (`27768922`), 6 answered with a reason; every thread replied to and resolved. `finding: coderabbit inline 1 — answered (facts give way first; the 12-cell need column cannot hold `braucht dich: 2`)`; `inline 2 — answered (no need kind on the wire; the shared row describes the web badge)`; `inline 3 — answered (D3 leaves every other line unchanged; the block equals the render)`; `inline 4 — answered (the web app is out of scope by the spec)`; `inline 5 — answered (the event's scope is the project; the notice is the web's)`; `inline 6 — answered (same as 1)`; `inline 7 — fixed (the role derives from `stateRole` and the catalogue, so `failed`/`done` keep their roles)`; `inline 8 — fixed (outcome words derived from `overview.ended.outcome` in both languages)`; `inline 9 — fixed (a supplied outcome alone decides; a neutral outcome stays neutral)`; `inline 10 — fixed (the capture comment names the `j` presses)`; `inline 11 — fixed (the card is selected by `data-report-id`)`.
- CodeRabbit's reply on the notice finding says it does not consider it addressed: the web app's live notice and menu label are out of this plan's scope by its own text and are reported below.

## 5. Reviewers

- **coderabbit** (required, `quota_limited`, `review_complete_after_handling`): reviewed `b690b347` (marker `kind=reviewed`, covered `b690b347`), 11 findings all handled; rate-limited for the next head ("next included review in 31 minutes"), so the standing authorization applies and no re-trigger was posted; the merge-gate read at the merge head is clean.
- **sourcery** (optional): refused on quota ("10,000 reviewed lines for this month; reviews resume 21 December 2026") — optional, no obligation, recorded.

## 6. Operator questions

1. "PR #779 was dequeued: the merge-group run failed on one JUnit error in `StartScriptTest.backgroundRunWritesPidFile` … How should I proceed?" — options: "Re-enqueue the merge queue (Recommended)", "Stop and leave the PR open", "Re-run the failed merge-group job first"; selected **"Re-enqueue the merge queue (Recommended)"**. The re-enqueue's merge group passed.
Free text: none.

## 7. Rule check

- guard: none on this harness (unenforced). No guard log to read.
- Shell file operations beyond the file tools: `cp` for the base-evidence recipe (the skill's own step: save the base copy, copy the test in, restore) and `cp` of the PR body draft into the `ci` body slot; `mkdir` for `.plan/temp/base-248/orig`. Everything else was read with the file tools.
- Every build went through `plan-marshall:build-maven:maven run` with the resolved canonicals; every CI action through `plan-marshall:tools-integration-ci:ci`; every script through `.plan/execute-script.py`.
- Two build runs were re-attached after the bounded wait returned `running` (same job ids `2820bf68`, `711db5e6`); no build was backgrounded.
- The `resolve` read the ledger worktree copy (`spec_source: ledger_worktree`), no `spec_differ`.
- `executor-skew`: `match` (executor 0.1.2266, lane 0.1.2266).
- One earlier `verify -pl pm-operator -am -Dit.test=ScreenCaptureIT` run failed on `test_selector_matched_nothing` before `-Dfailsafe.failIfNoSpecifiedTests=false` was added; a selection error, not a test result, and no green was claimed from it.
- Restarts/re-dispatches: three self-review rounds in one sub-agent session; no killed sub-agent.
- Deviation recorded: chapter D4's "the need cell reads …" is met by placing the noun+count in the facts cell (the 12-cell column cannot hold `braucht dich: 2`); stated in the PR body as the decision the deliverable asks for.

## 8. Build server

- Setup preflight: `ready` (enrolled). Every build submitted with the default routing and resolved as `daemon_longpoll`; no degradation, no launch-fault retry, no `killed` job. Builds: 20+ (targeted classes, scoped verifies, capture sets, four full verifies, two mutation rounds).

## 9. Residue

- The web app's live report notice and the report menu's accessible name no longer name the plan (`report.subject` is the outcome alone): out of scope by the deliverable's own text, needs `handleReportEvent`/`ReportsView` to read `from`. CodeRabbit does not consider that finding addressed.
- `shared/project-explorer.adoc:69-70` and `17-projects.adoc:359` still describe the need as a marker with its first reason; no wire kind exists for the CLI, pre-existing drift.
- `15-overview.adoc:152` still lists `landing failed` while the code draws `! landing`; pre-existing, and D3 forbids touching other lines.
- `doc/claude_review/cli/resources/screens/{reports-printed,cleanup-console}.txt` are dated snapshots that still show the old subject.
- An earlier plan's base worktree `.plan/local/worktrees/246-cli-column-grid-repair-base` still exists; not this run's to remove.

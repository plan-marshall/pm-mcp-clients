envelope_version=1
sender_type=plan
sender_id=rb-50-cli-column-grid
epic=ui-improvements
kind=landing
created=2026-12-07T21:54:56Z

```landing-facts
schema=landing-facts/1
plan_id=rb-50-cli-column-grid
epic=ui-improvements
pr=#763
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=2
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced)

# PLAN-50 landing

## Deliverables

- **D1.1** (`*FullScreenTest`: task and phase states start in one column) — **met**, order `test-first`; `PlanViewFullScreenTest.statesStartInOneColumn`; failing at base `4ef04193` (`.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-07-182014.log`, phase `✓` at 4, task at 6), passed at `3f46d95e`. Commit `a3717016` (with the fixes in `52e90fdf`, `e97d73be`, `12aeea98`, `3f46d95e`).
- **D1.2** (terminal check, 120×30 / 100×30 / 80×24, plan view, overview, system, reports) — **met**, order `none`; before `4ef04193` and after `3f46d95e` in `.plan/temp/terminal/50-cli-column-grid/{before,after}`. Caveats: the overview capture is the projects/needs page, so no plan/epic row is shown; the system capture at 120 is text-identical before/after (roles/no-grid only), and the sub-label column is only in the uncaptured Workers drill-down.
- **D2.1** (no row repeats a fact of its own row or its details line) — **met for the spec's narrowed three-repeat scope**, order `test-first`; `PlanViewLevelTest.noRowRepeatsAFact` and `ReportsLevelTest.detailsCarryBodyIdAndTimes`; failing at base `4ef04193` (`maven-2026-12-07-182014.log`), passed at `3f46d95e`. The three named repeats (`plan.leaf.task` status/outcome, "tasks done" twice, report age twice) are gone; the plan-view transcript was updated with the task outcome.
- **D2.2** (terminal check) — **met**, order `none`; `after/plan-view-120x30-en.txt` and `after/reports-120x30-en.after.txt`.
- **D3.1** (a role test per view for the state and need cell of a done/failed/attention row) — **not met as written**, order `test-first`; `RowLayoutRolesTest` and `PlanViewFullScreenTest.printedTreeCarriesStateRoles` fail at base `4ef04193` (`maven-2026-12-07-182452.log`: 13 run, 6 failed; `maven-2026-12-07-182014.log`: the printed tree) and pass at `3f46d95e`. The reason is a spec-text defect: the reports, system and projects explorer views have no done/failed/attention state or need cells at all, so the sentence cannot be satisfied without inventing columns; the code gives every cell those views do have its role, with a test per view (report id/facts, system label/worker state, explorer need), and the plan view, overview and printed tree assert the trio.
- **D3.2** (`NO_COLOR` plain text byte-identical to before) — **met on the role-adds-no-text reading**, order `test-first`: the role tests prove a role adds no visible byte, and the printed-tree and system `.txt` are identical before/after. The literal reading conflicts with D1/D2 (the row text changes by design) and the PLAN-240 reference set has no explorer capture and a console screen for "system".
- **D3.3** (a terminal check of each of the five views before and after) — **met**, order `none`; `PLAN-50.txt` captures plan view, overview, system, reports, projects explorer and the printed plan tree in both `before/` and `after/` (the printed tree is `plan fix-relay --all`, `PlanCommand.renderNode`).
- **`RowLayoutTest`** pins the composition rules: grid padding, facts first, title last, id whole, the empty need column, no padding below the grid, role per cell.

`deliverables_done=2` because D3 is not fully met as written (D3.1); the code part of D3 is delivered and verified.

Per-head test runs: `module-tests` green at `e97d73be` (5889), `12aeea98` (5901), `3f46d95e` (5901); `verify` green at `887fad5d` (6011), `e97d73be` (5999), `3f46d95e` (6011); `test-compile` green at `12aeea98`.

## Personas and skills

- Persona `plan-marshall:persona-implementer` for every deliverable.
- D1/D2 skills: `pm-dev-java:java-core`, `java-lombok`, `javadoc`, `java-null-safety`, `junit-core`; `pm-dev-java-cui:cui-testing`, `cui-logging`.
- D3 skills: `pm-dev-java:java-core`, `java-null-safety`, `junit-core`; `pm-dev-java-cui:cui-testing`.
- No skill added for surface drift (all changes stay in pm-operator/pm-api). Files beyond the Expected Surface, explained: `OverviewFormatting.java` (the short state/need helpers), `overview.{en,de}.properties` (short state/need keys), `24-reports.adoc` (the details line no longer carries the times), `plan-view.transcript` (the task outcome), `TuiRowText.java` deleted (no caller after both levels moved to `RowLayout`), `RowLayoutTest.java` (new), `PLAN-50.txt` (new).

## Hypotheses

The spec carries OBSERVED claim labels, no HYPOTHESIS lines. Re-verified at HEAD: `RowLayout` absent (confirmed); `plan.leaf.task` `{status} · {outcome}` (confirmed); "tasks done" twice (confirmed); report age twice (confirmed).

## Findings

- Self-review round 1: H1 empty need column (fixed `52e90fdf`), H2 explorer `! ! 2` (fixed), M2 not-in-plan repeat (fixed), M3 doc/code below-100 (fixed), M5 missing captures (fixed), M6 no test-first evidence (base runs recorded). Round 2: the double marker on overview plan/epic rows (fixed `e97d73be`), before captures for projects/printed tree (re-run), wrong printed-tree surface (now `plan fix-relay --all`). Round 3: low docs/dead code (fixed `0f890ecd`), `RowLayout` edge cases and Sonar (fixed `3f46d95e`).
- CodeRabbit (11 inline findings, all handled; threads resolved): German `not_taken` → `entfällt`; normalized `planned` status; task outcome restored in the row facts and the transcript; build-slot wait state; report times per the spec's D2 (doc amended); the epic row's empty state cell; facts allocation without a title; the title separator; repeated-cell separators; per-cell role on truncation; ASCII before measuring (`12aeea98`).
- SonarCloud: 12 new-code issues at `887fad5d` → 9 at `12aeea98` (RowLayout S3776/S6885/S4449/S1854) → **0 confirmed** at `3f46d95e`.
- CI: `build / quarkus-alignment` failed once on a Maven Central HTTP 429 (transient), re-run green.

## Reviewers

- `coderabbit` (required, quota-limited, `review_complete_after_handling`): reviewed `887fad5d` with the `final_review_risk_coverage` marker (`kind=reviewed`); every finding fixed or answered; not re-triggered for the later heads under the done exemption. Review gate at `3f46d95e`: `merge_allowed: true`, 0 unresolved threads, 0 body findings.
- `sourcery` (optional): triggered at 20:21, no review published (silent); no obligation.

## Operator questions

1. "Self-review reached its 3-round limit ... How should I proceed?" — options: Continue to the PR and merge / Fix the low items first / Stop the run. Selected: **Fix the low items first** (then continue). No other question was asked; no free-text operator message chosen an option.

## Rule check

- Guard: `guard: none on this harness (unenforced)`; no guard log line is claimed.
- Rule breaks by the run itself: several shell `grep`/`ls`/`wc` invocations during exploration (the lane reads and searches files with the file tools); one `git show HEAD:<path> > <base path>` restore of a tracked base-tree test file (the base recipe's file-tool restore was implemented as a redirect); `cp`/`rm` in the detached base tree (the base-evidence recipe); the build server's bound expiries were handled by the split form, not by raising the same bound.
- `executor-skew`: **match** (executor 0.1.2248, lane 0.1.2248).
- Spec read: `spec_source: ledger_worktree`, no `spec_differ`.
- Builds: every build through the resolved `build` map; no CI CLI, build wrapper, test binary or `sleep` was run directly.
- Base worktrees: two detached `50-cli-column-grid-base` trees at `4ef04193`, each cleaned and removed with `git worktree remove` (no force); `cleanup_owed=false`.

## Build server

- Setup preflight: `ready`.
- Mechanism: `daemon_longpoll` for every build. One 300 s wrapper-floor expiry (a first `clean package`), then the split form (`test-compile` then `module-tests`); one 1680 s daemon-bound expiry on a routed `clean install`, then the split form. No launch-fault retry, no `killed` job.

## Residue

- D3's spec text asks for a state/need trio in reports/system/explorer that those views do not have; the code gives their cells roles and the landing reports D3 as not met as written. An operator/spec amendment ("the cells each view has") would close it.
- `17-projects.adoc`'s `projects --list` wireframe still says `needs you: 2` — that is `ProjectsCommand`'s printed list, unchanged; the full-screen explorer now prints `! 2`. `20-texts-projects.adoc` documents `operator.projects.list.needs_you`, now unused by the full-screen explorer (kept in the catalogue).
- Pre-existing and outside D2's narrowed scope: the report row repeats the plan name in its subject; the system details keep their old indent below 100 columns.
- The `before` capture set was re-run after the `after` set (order inverted); its content is the base rendering.
- `needMarkerIsSingle` was added after the recorded base red run; it is a regression guard, not the Done-when's red test.

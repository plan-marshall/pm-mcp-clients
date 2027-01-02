envelope_version=1
sender_type=plan
sender_id=rb-ui3-16-overview-and-plan-page
epic=ui-improvements-3
kind=landing
created=2027-01-02T06:00:05Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-16-overview-and-plan-page
epic=ui-improvements-3
pr=#1100
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2371
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=3
review_body_findings_handled=3
sonar_open_new_issues=0
```

This replaces the blocked landing of the first run (`rb-ui3-16-overview-and-plan-page-001.md`).

## For PLAN-UI3-39: the fold table

- **File:** `pm-api/src/main/resources/route/route-folds.json`, read in Java through `de.planmarshall.api.process.RouteFolds`. No route of the runtime serves it: the web app reads the file at build time.
- **Folded at first** (`open_at_first` is false): the planning phases that are done, a phase that is over, a step that is over, the steps done, the steps not reached, the tasks done, the further tasks, a task, and what is not in the plan. `one_line_from` (2) says from how many on things join in one line, `short_step_seconds` (5) up to what time a step counts as short.
- **Open at first:** only the line of the plan's position (`position`). The position follows the plan's own path; an earlier failed step stays folded. Without a path the step that waits is the place.
- **When a fold the person made is given up:** when the plan moves into that node (`fold_ends_when_the_plan_moves_in` is true). Until then it stays, through every refresh.
- The table is refused when a rule is missing or names a line that does not exist. The design text is in `plan-route.adoc#open`.

## Deliverables

Two pull requests: **#1094** (part 1, `ef42d9679`, 88 files) and **#1100** (part 2, `842d80d1e`, 90 files).

1. **The overview never starts a runtime** (#1094): done. The repeated reading reads without starting, a malformed time does not end the recovery, a silent read is given up after 10 seconds.
2. **Message rows, bands and the filter** (#1094): done.
3. **Each need can be read and acted on** (#1094): done.
4. **The head of a plan and its route** (CR2-072, 074, 338 and 077 in #1094, the rest in #1100): done, with CR2-112 as below.
5. **An ended plan** (CR2-203 and 339 in #1094, the rest in #1100): done.
6. **Details of a task and a change** (#1100): done.

The pull request bodies name the test of each finding. Each was seen to fail without its repair, but for these:

- **CR2-067:** `main` already filled the columns, so no test can fail before the change.
- **CR2-112, not repaired:** a step cannot show when its earlier runs began and ended, because the contract does not serve the history of its runs. **Ask to the runtime:** begin, end and outcome of each run of a step in `GET /plans/{id}/process`.
- **No test of its own:** a plan is read before its changes list, so that a refused list does not hide the plan.
- **Guards of what was right already:** `foldIsGivenUp` and `unreadableLaterPage`.

## Hypotheses

- **Causes and files of the findings:** confirmed in the code for deliverables 1 to 3, with `file:line` in the progress file. CR2-068 and CR2-026 were already repaired.
- **Size of about 65 files:** false. The two parts changed 88 and 90 files.
- **The runtime serves the members of the time as the specification states them:** not proven against a real runtime. The client is built on the specification and the mock, and shows less where a member is missing.

## Findings

- **Checks of #1100 at its final head `49280f130`:** quality gate green without a rewrite, browser suite 476 passed and 75 skipped, integration tests 240 (10 skipped) and 2, GitHub checks green, Sonar 0 open with its gate OK (coverage 91.0 %, duplication 0 %).
- **Checks of #1094 at its final head `4fe93caf8`:** quality gate and GitHub checks green, Sonar 0 open with its gate OK (90.4 %, 0 %). Its integration tests (236 with 10 skipped, and 2) ran at `50204e9bb`, before the last fixes, and again in the GitHub checks of the head.
- **The merge queue dropped #1100 once.** `OperatorDialogueAndCommandRolesTest.needsCommandCarriesRoles` prints ages three times by the real clock and compares them; two ages passed a full hour in between. The test is not part of the change. Enqueued again without a change, it passed.
- **CodeRabbit** reviewed #1100 several times: 28 threads, and 3 findings in the review body. All are handled and no thread is open. Sourcery refused both pull requests for their size.
- **A wide review by a sub-agent** of everything a plan's page says beside its process found 8 more defects, among them the same text on every wait for the operator, and a question's time above a hold's command. All are repaired in #1100.
- **The runs on `main`:** all five of `842d80d1e` succeeded (Maven Build with the snapshot deploy, Integration Tests, Native Image, Theme Readability Audit, Scorecard), as did those of `ef42d9679`.

## Decisions taken without asking

**Commits no review bot read as a whole**
- #1094: everything after `d64857d78`. A review agent read those up to `c9784c9f2`.
- #1100: `5f89121ba`, `7e7ed95f6`, `993500ad2` and `49280f130`. CodeRabbit checked the four fixes it had asked for at `993500ad2`. A review agent read the first two but for a last small fix (a build without a slot beside a question, and an earlier failed build) and its test.

**Overview and needs (#1094)**
- The 10 second limit holds only for reads the view repeats by itself, never for an act of the operator.
- In German an aborted plan is `gestoppt` and a cancelled one `abgebrochen`.
- After printed output an act waits for a key. A refused act returns at once, with its first line whole in the status row.
- A plan's need opens the plan, also inside an epic.
- Needs are grouped alike in `needs`, `status`, the printed epic and the overview. The numbers equal the overview's for `needs --all` or a single page.
- Rows left over go to the needs first. A band without room is folded to its heading, which can then be selected. At 80x24 with four full bands, unfolding shows only `N more`.
- A later page of the needs that fails keeps as many shown needs as the count says, by number only.
- `a` works on the overview but is not named in its footer.
- `plans --project <unknown>` says that no such project is enrolled.
- The 9-argument constructor of `ProjectSummary` is gone.

**Plan page (#1100)**
- The key `n` is gone; the parts that are not in the plan stand at the end of all steps.
- `plan --depth` is applied by the client and no longer sent.
- `--tokens` prints the breakdown below the route. In a narrow head the tokens lose their split, never the count of tasks that were not measured.
- An end that is neither success nor failure has the neutral sign `▪`. Unknown states and reasons are shown cleaned, never dropped.
- Older entries of ended work are a last row that can be selected.
- A task that several steps hold stands once, in the step at work.
- The first wait for the operator speaks for the plan, so a question before a hold is what the plan asks.
- The short `answer Q-014` is offered only where one page held the whole list of needs; otherwise the command names the scope.
- A hold's time comes only from the hold itself. Without it, no time is shown.
- An overdue wait never counts as what stops a plan: `! overdue` stands beside its sentence.
- Opening a plan reads the needs first, and like the other acts of the operator without the 10 second limit. CodeRabbit asked for the limit there; the design says no (`15-overview.adoc`), and it accepted that.

## Questions asked

None in this run.

## Residue

- **Unstable tests:** `OperatorDialogueAndCommandRolesTest.needsCommandCarriesRoles` (above) needs a fixed clock. `ChatStreamFollowerTest.ctrlCStillInterrupts` was seen failing on Java 27 by the session of #1099, not by this run.
- **Commands for unusual ids** (`OverviewFormatting`, `ActionSupport.openOn`; not touched because of the limit of 90 files):
  - The needs list and `!` offer `plan cancel` for a plan whose id is a subcommand's name.
  - A shared question id of a scope beginning with a dash is offered without `--`.
  - `status --project` has the same gap for an id beginning with a dash.
- **Two blocking holds at once:** the head can name one hold and show the time of the older one.
- **Rules held twice:** the opening command in `FindCommand.opening` and `PlanPrint.opening`, and the command of a shared id in `PlanFactsReader.askedIn` and `OverviewFormatting`.
- **`pausing now` in the overview's rows** still reads "pausing after the phase" (`OverviewFormatting`); the plan page is right.
- **ASCII signs:** the German kind word `geaendert` moves its activity row by one cell.
- **For PLAN-UI3-17:** the head of an epic still shows its id (`EpicViewLevel.level()`, `EpicCommand.printResource`).

**What the runbook missed**
- A limit of 90 files that is reached exactly forces leftovers and rules held twice.
- CodeRabbit reviews each push of fixes and found edge cases of the last fix in four rounds of about an hour each. One wide review of that corner by a sub-agent ended it, and should come after the second such round.
- A reviewer's answer in a thread that is already resolved was missed and cost one round. Such answers have to be read before the local gates of the next head.
- `-Dtest=<Class>` leaves out nested test classes; `<Class>*` runs them.
- `java:S3358` (nested ternary) is missing in the list of gate 5. It came back twice, both times from a fix.
- A cancelled browser run leaves its app server on the plan's port and a generated file in the worktree.

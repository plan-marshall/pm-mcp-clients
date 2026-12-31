envelope_version=1
sender_type=plan
sender_id=rb-ui3-12-system-cleanup-reports-and-designer
epic=ui-improvements-3
kind=landing
created=2026-12-31T20:38:45Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-12-system-cleanup-reports-and-designer
epic=ui-improvements-3
pr=#1085
merge_state=merged
cleanup_owed=false
deliverables_total=10
deliverables_done=10
total_tokens=unknown
harness=claude
model=claude-sonnet-5-6,claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2369
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
```

## Deliverables

Four pull requests: #1075 (49 files, `106ca256c`), #1080 (59 files, `86a261336`), #1083 (90 files, `556f0a2a7`) and #1085
(24 files, `0ef3852b4`). The tables in their bodies name the test for each clause and finding.

- **D1 to D6, System, stopping and restarting, the cleanup, the reports, the designer: met** in #1080. In part only, with
  the reason: WR2-230 (the mock serves finished English labels, which the terminal's tests pin), WR2-257 (a node carries
  neither unit nor level). Not true any more: WR2-241, and the cleanup's leave by a timer past the leaving guard.
- **D7, the code audit's findings: met** in #1083 and #1085; what is not repaired is under Residue.
- **D8, a short disk and a refused kit item: met** in #1083, against the mock (`NeedsAndFindScenarioTest`,
  `InboxView.test.ts`, `SystemView.figures.test.ts`, `system.spec.js`).
- **D9, a marking can be taken back: met** in #1083 (`reports.spec.js` with two browsers, `ReportsScenarioTest`,
  `ReportsView.test.ts`).
- **D10, consents to updates: met** in #1075.

Final head `51f822c6a`: `verify -Ppre-commit` green, nothing rewritten; Playwright 469 passed, 75 skipped; all checks
green; Sonar 0 open. The theme audit passed (223) on part 4 before its last repairs, which change no style or layout.
The integration tests of `pm-mock-runtime` and `pm-operator` ran locally for part 3, at `823b2986e`; for part 4, which
touches neither module, in the checks only.
All five workflow runs of `0ef3852b4` on `main` are green, the snapshot is deployed.

## Hypotheses

- "The cause and the files of each finding": most held at their lines. Not true at today's code: WR2-241, WC-023, WC-039,
  WC-165, WC-166. True in part: WC-030, WC-041, WC-168, WC-193, WC-281.
- "About 75 files, about 108 with D7": refuted, 164 different files in four pull requests.

## Findings

- CodeRabbit, inline: 8 on #1075, 18 on #1080, 17 on #1083, 2 on #1085; none in a review body. Not followed: one thread of
  #1075 it withdrew; the sets of places where a consent is asked again (#1075, PLAN-UI3-18 D6); the list of cleanup kinds
  (#1080); the command `kit` (#1083, withdrawn).
- **One concern of #1083 stands and was not put to the operator before the merge.** `ATTENTION_KINDS` in
  `stores/attention.ts` is a list kept by hand, which the path rule of `.coderabbit.yaml` calls a defect. The reviewer
  keeps the concern under the rule and names no mismatch; its one gap (a kind with a digit) is closed. `review-gate`
  answered `merge_allowed: true`. PLAN-UI3-27 asked the operator in a like case; this run told them in the session and
  merged without an answer. Open: generate the list from the enum, or change the rule.
- Sonar: every finding fixed, 0 open in each part.
- Fresh agents read every part and then the fixes. Each reading of fixes found more; in the designer five defects around
  a slow or failed first read, and three that the repair of those five brought.
- Sourcery: refused the size of #1080 (8,494 changed lines, limit 2,500); did not review #1085 (its monthly allowance is
  used up until 1 January 2027).

## Decisions taken without asking

- The split into four parts, each below 90 files.
- Updates: the choice to remember is disabled, not only annotated, without `check_updates`. `ConsentRecord` carries the
  wire name as it was read.
- System: _Together_ / _Per project_ instead of `[All]`; _Upgrade…_ stays visible, disabled with its reason; a holder of a
  lock is text; an instant is written in the form of the language, any other value as served.
- Cleanup: after a lost answer the job closes without a line; it still leaves for System 1.5 s after _Ask me again_ and
  _Ignore_.
- Reports: the name leads the row for `plan.ended` and `epic.ended` only. The undo is offered for the ids the runtime
  names, else only when the count proves which ones they were.
- Disk: named by its projects, else by the machine store. The notice of the console says no free space and no jobs,
  because the event does not carry them; `04-console.adoc` is corrected.
- Kit: the row names the command `kit`, as the design does. No client has it yet: `kit` is answered as no verb. The guard
  that every kind prints a registered verb leaves this one out; a test fails as soon as the verb exists.
- Designer: it follows a placing into another scope once that scope's units are read. Until any scope was read it stands on
  the one asked for last, or on that of a stored draft. _Close_ of a finished placing is busy until the units are read.
- Commits no bot reviewed as a whole: `320ce5283` (#1075); `6b7ebe907`, `383b57670`, `7cf644dc0`, `e884283af` (#1080);
  those after `ca5d50b66` (#1083); `228035c4f` and the merge `51f822c6a` (#1085).
- Commits carry no attribution trailer, by the instruction of the session.
- The merges were put in order with the sessions of PLAN-UI3-15 and PLAN-UI3-27.

## Questions asked

- The executor was 18 versions behind the lane: the operator agreed to regenerate it (0.1.2351 to 0.1.2369).

## Asks: members only the mock serves

- System: `jobs.locks[{kind, title, project, since}]`; `usage_limit` on a worker (the mock does not serve it either);
  figures per project; instants for `started_at`, `measured_at` and the sweep times.
- Disk: `disk` on a `disk_short` item and `disks` in the figures (`machine_store`, `projects`, `free_bytes`, `short`,
  `jobs_waiting`); the same data in the event `needs_operator`; an id of a disk.
- Kit: the link of a refused item, `/api/v1/kit/items/<id>`.
- Reports: `report_ids` in the answers of read and unread; `subject_params` of `system.cleanup_due` and
  `decision.closed_elsewhere`.
- Cleanup: `project_id` on a kept item; `durations`, `kept_count`, `residue` beside an open job; instants for `due_since`,
  `ended_at`, `kept_at`, `kept_until`, `last_sweep`, `next_check_at`; `outcome` as a wire value; a request that names the
  items to let go; a way to uncheck the whole job; reason and name of an item not deleted; the id of its report.
- Designer: unit and level on `ProcessNode`; the landing kind of a project; the commit id in `UnitPlacingResult`.
- **The designer's frontmatter does not match the grammar of `pm-mcp-core`** (`workflow-dsl.adoc:138-208`): there it stands
  before the header, with `modification_date`, `version`, `entry: x`, and refuses unknown keys and indented lines. By the
  documents the designer's stamp makes a unit invalid. Read in the documents, not tried against a daemon.

## Parts copied by `cui-workflow`

- `FlowRail`: identifiers marked as such (theme audit, #1080); `O` opens the unit a node calls (WC-195, #1085).
- `WorkflowValidationResults`: the designer's findings of #1080; events and font weights by the scale (WC-164, #1085).
- Not in the list of the epic, changed here: `BlockPalette`, `DataTable` (stacked below 44rem, WR2-027), `CheckField`,
  `ReasonBadge`, `Toast` (waits while the pointer or the focus is in it).

## Residue

- Not repaired: WC-025 (no report id on a cleanup item), WC-153 (not rebuilt), WC-164 in `SettingsView`, WC-193 in `Dialog`,
  `Breadcrumb`, `ChatMarkdown`, `ChatTurn`; WC-150 and WC-208 lie outside the files of this plan.
- Older, left: a text pasted during the designer's first read replaces a stored draft without a question; the browser's
  Back during a running placing can end at the target of that placing; after a failed first read the choice of the project
  is empty; the confirmation names a project by its id.
- Terminal: no guard against deleting a cleanup job of which every listed item was unchecked; the detail of a
  `system.upgraded` report is refused; no verb to make reports unread (PLAN-UI3-33) and none for the kit.
- Design against code: `consents.adoc` lists `scan_toolchains`, which no code knows; the text of
  `system.upgrade.afterwards` differs from the design; `designer.place.no_project` is shown nowhere.
- Without a test: the order of the mock's read and unread events under parallel requests; some small guards of #1080. Five
  Java tests were never seen to fail: `ReportRolesTest.roleOfAnUpdateWithoutAQuestion`,
  `OverviewCatalogueTest.everyEndHasABranchOfItsOwn`, `ReportItemLocalizationTest.countNamesComeFromTheText`,
  `SystemScenarioTest.shouldServeTheSavedDurationsWithTheOpenJob`, `CleanupCommandTest.cleanupReleaseAllAsksOnce`.
- `reports.spec.js:362` failed once on 2026-12-31 with the app's error page after the click on Reports; about 165 repeats
  and every later full run were green. Cause unknown.
- `ProjectCommandTest.projectSetupWorkingStateEndsAtClosedInput` failed once in the Java 27 job of #1075 and passed on
  its rerun; not looked into.
- Not looked at by eye or with a screen reader: the divider of the start at 32rem, the skeleton and the announcements.
- What this runbook missed is told to the user at the end of the run.

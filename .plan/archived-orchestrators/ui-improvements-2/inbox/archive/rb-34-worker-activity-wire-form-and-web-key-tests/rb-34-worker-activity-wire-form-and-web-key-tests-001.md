envelope_version=1
sender_type=plan
sender_id=rb-34-worker-activity-wire-form-and-web-key-tests
epic=ui-improvements-2
kind=landing
created=2026-12-23T18:21:25Z

```landing-facts
schema=landing-facts/1
plan_id=rb-34-worker-activity-wire-form-and-web-key-tests
epic=ui-improvements-2
pr=#942
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=high
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=12
review_body_findings_handled=12
sonar_open_new_issues=0
```

# Landing of PLAN-34 — the worker's activity is core's journal entry, and each bound key is pressed on the real component

Pull request #942, merge commit `36b7db59` on `main` (59 files, +4728 −1658). Worktree removed, the branch pruned locally
and on the remote, the main checkout at `36b7db59`.

## Deliverables

- **D1 — `pm-api` and the mock (met).** `ActivityEntry` reads and writes the journal entry with its nested members;
  `ActivityEntryKind` holds the twelve kinds and answers nothing for any other; `ActivityEvent` reads the entry as the
  event's payload; both scenarios serve journal entries and the stream sends `activity`. Evidence:
  `ActivityEntryTest.EachKind` (one case per kind), `Kinds.shouldKeepAnUnknownKind`,
  `PlanViewScenarioTest.ServedEntries.areJournalEntries`, `activityStream`, `activityStreamOfATemplateTask`. Red at
  074448ca: the `pm-api` test does not compile against the old record; the mock's tests ran 83 with 5 failures against
  the unchanged scenarios. `git grep` finds `assistant_text`, `task.activity`, `target_title` in tests only.
- **D2 — terminal (met).** `ActivityLines` draws the entries for `WorkerActivityLevel` and for
  `plan <id> --activity <task>`. Evidence: `WorkerActivityLevelTest.EachKind` (`en`, `de`, literal lines of
  `ActivityKindsFixture`), `PlanViewCommandTest.shouldPrintTheLinesOfTheLevel`, the two control-sequence tests. Red at
  074448ca: compile failure, and `PlanViewCommandTest` 10 run with 5 failures. `doc/design/shared/plan-view.adoc` and
  `doc/design/terminal-client/16-plan-view.adoc` describe the twelve kinds and no title of a target.
- **D3 — web app (met).** One reader (`readActivityEntry` in `client.ts`) for the first read and the stream;
  `display/activity.ts` builds the rows with the terminal's rules; every member is a text node after its control
  sequences are removed. Evidence: `PlanView.test.ts` (each kind from the first read and from the stream against the
  same rows; a malformed member leaves the other rows drawn), red 20 failed of 4770 against the unchanged component;
  `pm-web-e2e/tests/plan-view.spec.js` "draws a failed tool call with its failure and its size on the row of the call".
- **D4 — key tests and documents (met).** `viewShortcuts.test.ts`, `TriagePage.test.ts`, `NavRail.test.ts`; with the
  eight bindings and handlers removed 8 failed and 82 passed, restored 90 passed. `isAltOKey` is gone. `keyboard.adoc`
  and `components.adoc` were read against the components. `OverviewView.test.ts` and `ProjectExplorerView.test.ts`
  were not touched (PLAN-32's).

Builds at the merged head `097ca6ea`: `verify -Ppre-commit` green at `617bffb2` (it rewrote the import grouping of one
test, `43020625`), `verify` green at `097ca6ea` (`pm-api` 1740, `pm-exec` 115 with 3 skipped, mock 1213, relay 22,
operator 3935, web 4836), the Playwright suite green at `097ca6ea` on ports 20340/20341 (344 passed, 75 skipped). CI
green at `097ca6ea`, integration tests and native image included. Sonar at `097ca6ea`: 0 open, gate OK, 95.9 % coverage
on new code.

## Hypotheses

- "No specification describes a conversion of the entry on its way to the clients": **corroborated** by reading
  (documentation 1af4a56, core 0d00ff09c, daemon 9f4fbe3): clients `doc/specification/runtime-model/06-event-catalogue.adoc:128`,
  core `doc/specification/store-schemas/16-task-queue.adoc:52`, core
  `doc/specification/harness-profiles/01-profile-schema.adoc:325`, hub `doc/requirements/16-model-work.adoc:114` and
  `doc/use-cases/03-plans.adoc:22` name the entry and no other form.

## Findings

- **The daemon serves neither the activity route nor its stream** (`plan-marshall-mcp`: no match for "activity"; core
  `doc/plans/owed-outside.adoc:366`). Nothing here is proven against `pm-mcpd`; the mock is the only server the
  clients ran against. Owed to the milestone exit.
- **The journal carries no call id.** A `tool_result` is paired with the earliest open call of its attempt. A result
  whose call left the journal's window, or a lost result while calls overlap, shifts the later results of that
  attempt by one call. The gate-2 review and CodeRabbit both named it; a call id in `activity-entry.schema.json`
  (`pm-mcp-core`) would close it. Not changed here (the rule is the spec's).
- **The response wrapper `TaskActivity`** (`tokens_so_far`, `gap_count`, `server_only`, the head members) is specified
  in none of the four repositories; `ActivityPage` of core has a cursor and has-more with no specified wire names. The
  wrapper's wire form is unchanged.
- **The envelope's `at` and the entry's `at` collide.** The hub (`01-processes-and-transport.adoc:294`) lists `at`
  beside the payload and has no rule for a payload with its own `at`. One member serves both; this repository's event
  catalogue now says so.
- The journal's question entry carries `question_id` only, no question text; `unmapped_lines` is read and not shown.
- The web feed dropped `gap_count` and `server_only` although the shared design asks for the gap row and the note
  (CodeRabbit's find); fixed here.
- Six files on `main` were left unformatted by #924, #915 and #905; the quality gate rewrote them in this change
  (`681a4d0e`).

## Decisions taken without asking

- Executor 0.1.2304 against lane 0.1.2312 (skew in the last number, distance 8): continued, as the runbook allows.
- No attribution line in the commits or the pull request body: this session's instruction, which replaces the
  trailer of `CLAUDE.md` for this run.
- The reader is lenient: a member of the wrong type is dropped, a nested member lacking a required part is dropped,
  a number is a JSON number only. An unknown kind keeps its wire value and draws the neutral word with the cleaned
  kind.
- One family of kind words: both clients read `plan.activity.kind.*`; `state.activity.*` is removed. Link relation,
  signal and action words come from the catalogue with the cleaned value as fallback, in both clients.
- Sizes use the existing formatters (`4 KB`, where the old samples said `4 KiB`); the kind column is 10 wide in both
  terminal forms; a link entry without a target draws a row; the bare clock as a row's date is removed from the web app.
- A wrapped stream payload is not unwrapped (it reads as an entry of no known kind); an entry of the stream whose
  `seq` is already held is not drawn twice.
- The mock no longer routes a stream by a payload's `task_id`; the seed goes to the task's stream at one position above
  the highest `seq` its read answers, with the template route as fallback.
- Files beyond the Expected Surface were touched where the old form lived (`NodeNarrative.svelte`, `display/format.ts`,
  `display/index.ts`, the catalogues, `StateWordsCompletenessTest`, the event catalogue, `Traceability.adoc`,
  `texts-and-languages.adoc`). `doc/claude_review/**` was left as it is.
- D2's red evidence is a compile failure for the level's test (the old type cannot express the entry) and 5 failed
  tests of the printed form; the rail-toggle test of D4 drives the real `NavRail` with a `rerender`.
- Review handling: CodeRabbit reviewed `fa3e81c5` on its own (4 threads, 2 architecture findings, 10 additional
  comments). The 4 threads are fixed and resolved. Of the 12 body findings 7 are fixed (one of them with a guard test
  in place of the proposed derivation) and 5 answered without a change: the pairing (no call id), the version skew of
  the wire form (before 1.0, no shim), the schema's kind list as a literal expectation, the golden fixture's literal
  values, and generating TypeScript from Java (a build change outside this plan). `review-gate` parsed 0 body findings;
  the count of 12 is my own.
- **Commits no reviewer saw:** `e7d3ff93`, `617bffb2`, `43020625` and the merges `097ca6ea` (CodeRabbit is
  `review_complete_after_handling`; its review of `fa3e81c5` is on record, and its allowance was used).
- `main` moved twice during gate builds (`2c21bdd7`, six workflow pins; later the land-spec runbook). The first merge
  (`fa3e81c5`) happened while the gate build was in `pm-api`; the build reads none of the moved files. The second was
  merged before the queued build started.
- The pull request was pushed and opened while the fourth Playwright run was in progress, because the only failure
  of the run before it was a page-load timeout outside the change; that run and the one at the final head are green.
- Sourcery (optional) refused the size (5,284 changed lines over its limit of 2,500); no split.
- First Sonar read at `fa3e81c5`: 2 findings (`java:S1192` in `MockRuntimeEngine`, `java:S1130` in
  `WorkerActivityLevelTest`), both fixed in `e7d3ff93`.
- Not run locally: `-Pintegration-tests` and `clean verify -Pcoverage`. CI ran the integration tests and the native
  image green at the head, and Sonar measured the coverage of the new code.

## Questions asked

None.

## Residue

- The proof of the entry against the real daemon, once it serves `GET …/tasks/{task}/activity` and its stream.
- A call id in the journal's schema, so a result names its call (finding for `pm-mcp-core`).
- A specification of the `TaskActivity` wrapper and of the envelope's `at` beside a payload's own `at`.
- Runbook: the Playwright suite serves the worktree through the dev server, so an edit of `pm-web-app` during a run
  fails tests that are not in the change; an unmeasured command with `-D` flags runs under the 300 s default and, when
  it is ended, leaves its dev server on the assigned port; `-pl pm-web-e2e -am` does not run `pm-web-app`'s unit
  tests; on a loaded machine the suite's 5 s page-load expectations fail in tests outside the change (runs 2 and 3:
  `intent.spec.js:250`, `mobile.spec.js:179`, `column-window.spec.js:108`), with 0 local retries and no way to run one
  spec again through Maven; CI does not run the suite on a pull request, so the local run is the only gate; a measured
  `verify` ended as `timeout` at 1026 s under load, in `pm-web-app`'s tests with no failed test in the log by then (the retry with `--timeout 2400` took 380 s);
  `review-gate` reported 0 body findings for a review body that held 12.

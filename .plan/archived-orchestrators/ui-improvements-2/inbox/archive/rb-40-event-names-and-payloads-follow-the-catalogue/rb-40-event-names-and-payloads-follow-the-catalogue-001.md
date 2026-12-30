envelope_version=1
sender_type=plan
sender_id=rb-40-event-names-and-payloads-follow-the-catalogue
epic=ui-improvements-2
kind=landing
created=2026-12-29T06:00:48Z

```landing-facts
schema=landing-facts/1
plan_id=rb-40-event-names-and-payloads-follow-the-catalogue
epic=ui-improvements-2
pr=#1031
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=18
review_body_findings_handled=18
sonar_open_new_issues=0
```

# PLAN-40: event names and payloads follow the catalogue

Landed in three pull requests; main is at 3742d47e1. Executor 0.1.2351 = lane 0.1.2351.

## Deliverables

| Part | Pull request | Merge commit | Deliverables |
|---|---|---|---|
| 1 | #1024 | 69befaa40 | 1, 2, 4: `pm-api` (one name and one record per event), the mock, the terminal |
| 2 | #1027 | 4e895a7f7 | 3, 7 and the web half of 5: the web app and its browser tests |
| 3 | #1031 | 3742d47e1 | 6, 8 and the Java half of 5: the pairing verb, the closed lists, `call_id` in the terminal and the profiles |

All 8 deliverables are met. One "Done when" is met in substance and not as written: the guard of deliverable 1(d) holds the
catalogue as a literal table in the test and does not read the `.adoc` tables (operator's decision of 2026-12-27; ADR 002
forbids a test reading documentation). A change of the catalogue document alone is therefore not noticed: `report.unread`,
which #1028 added to the catalogue during the run, has no name in `pm-api` and the guard is green.

Sonar: 0 open new-code findings at the final head of each part (#1024 at cad8beda7 and after, #1027 at e0137e38b, #1031 at
503699dff; the first analyses listed 43 and 2, all fixed, none dismissed). Review-body findings by my own count: #1027 5
(4 + 1), #1031 13; the gate counted the same 5 and 13. #1024 had no bot review (below).

## Hypotheses

- The items a drain waits for are in the status resource: **confirmed** (`RuntimeStatus.java:31-32`).
- Who decided a cleanup and when is in a resource: **refuted**; no resource has it (`CleanupJob.java:26-33`,
  `CleanupSummary.java:24-34`). The web app leaves it out of the sentence.
- The harness's call id is at a place one pointer reaches: **confirmed** for recorded lines of Claude Code and OpenCode 2.6.7
  (Claude Code only where the tool block is the first content element).

## Findings

Questions to the owner of the catalogue, none of them changed here:

1. **Streams.** The catalogue puts `decision.*`, `state.entered`, `progress.changed`, `report.*` and
   `epic.decomposition_changed` on scoped streams. Both clients read the runtime's stream only, and the mock sends every
   event there. Against a daemon that follows the catalogue, the console and the web app would get no decision
   announcement. This is the most important one. Inferred by reading; nothing here ran against a daemon.
2. **Members the designs show and the catalogue lacks**: the cause of a hold; subject and summary of `report.sent`; device
   and answer of `decision.answered`; `asked_by` in `RuntimeStatus` (the design says the status names who asked); who and
   when of a decided cleanup and of a stop; the reason of a withdrawn decision; the failed step and reason of an upgrade as
   texts (shown raw); `revoked_by` of `stream.closed`; a cause of `instance.changed`.
3. **Wire keys `pm-api` chose itself** where the catalogue names a member only in prose; they need the catalogue's
   confirmation: `stream.closed` channel, device, revoked_at, successor; `cleanup.job_opened` counts, freed_bytes;
   `settings.changed` keys, channel; `favourites.changed` project_ids, channel; `workflow.unit_*` channel; `project.changed`
   display_name, readiness, released; `needs_operator.changed` needs_operator; `epic.row_changed` waits_for_plan, cause;
   `state.*` kind; `subworkflow.*` subworkflow; `instance.changed` composition_event; `tokens.changed` coverage; `source.*`
   kind; `epic.register_changed` id; `epic.decomposition_changed` state; `report.read` report_ids; `decision.*` address;
   `plan.change_captured` unplanned_total.
4. **The shipped harness profiles** (`claude.json`, `opencode.json`): their `match` values and the pointers `/name`, `/size`
   fit no recorded top-level line of either harness. That was so before this plan; only `call_id` was added and tested.
5. `EventKind` in `pm-api` still has kinds no event name carries (`PAIRED`, `FRESH_CODE`, `OPERATOR_WAIT`, `LANDING_FAILED`).

Behaviour that changed and that a reader of transcripts will see: a hold notice has no cause; a report notice says "New
report" without a subject; the drain line says who asked and is always replaced by a status read; a decision answered
elsewhere is told without device and answer; a cancel is `scope.ended`, so the plan's chat ends with it; a result listed
before its own call is drawn at no call, in both clients.

## Decisions taken without asking

- The split into three parts along what compiles together, after two parts did not fit under the file limit.
- The mock's own facts of an event travel in a reserved member `$mock` that is stripped before sending; `/mock/broadcast`
  takes them in a sibling `mock` object and refuses a member outside the catalogue.
- Events the catalogue does not have were removed or mapped (`plan.paused`/`resumed` to `activity.changed`, `plan.cancelled`
  to `scope.ended`, `project.enrolled`/`released` to `project.changed`, and others).
- In #1031 the mock replaces an open pairing code when a request names the other verb (a review finding; the spec does not
  state it; `05-mock-runtime.adoc` now does).
- `report.unread` is left to its work package (`doc/plans/live-view-and-changes.adoc`).
- Review findings answered and not changed: the streams of `EpicDecompositionView` (finding 1 above); `PLACE_OF_STEP` in
  `SystemView` derived from the catalogue; the journal member list of `PlanViewScenarioTest` and the status table of
  `ApiContractTest` derived from documents (ADR 002); an arrival that a later first page lacks is announced also where it
  may have been read.
- The remote branch `feature/40-event-names-and-payloads-follow-the-catalogue` (184f663c9, the whole work before the split)
  was deleted with `git push --delete`: the prune verb removes only the tracking ref.
- **Commits no reviewer formally reviewed**: all of #1024 (below); #1027: 659727ed1, 9e0a55f80, e0137e38b; #1031: 530890335,
  9b0ce735d, 938315291, affa1d3f6, 503699dff and the two merges of main. CodeRabbit resolved its threads on them and
  verified affa1d3f6 by inspection, but posted no review of those heads. Each was read by a fresh agent or by me.
- One `npm run check` was run directly in the worktree, outside `maven run`, to confirm a type error.
- No commit carries an attribution trailer (instruction of the session).

## Questions asked

1. 2026-12-27: the guard of deliverable 1(d) cannot read the catalogue's tables without breaking ADR 002. Answer: a literal
   table in the test.
2. 2026-12-28: part 1 (about 150 files, compiles only together) is above CodeRabbit's limit. Answer: it merges on the
   agent review of gate 2, green checks and 0 Sonar findings, without the required bot review.

## Residue

- The questions under Findings, above all the streams (1).
- `report.unread` has no name and no record in `pm-api`.
- A typed list of the steps of an upgrade in `pm-api`, so that `PLACE_OF_STEP` can follow it.
- Message keys no code reads any more: `system.upgrade.failed_both`, `system.stopped.title`, `system.stopped.unexpected`,
  `system.stopping.since`, `system.stopping.by_signal`, `system.busy.stopping`, `system.cleanup.item_deleted`,
  `decision.outcome.answered_elsewhere`, `decision.outcome.answered_elsewhere_no_device`, `decision.outcome.withdrawn`.
- `SystemView` ignores `reset`; the web banner always offers "Withdraw the stop" and ignores `withdrawable`.
- `doc/design/web-app/chat.adoc:224` (text of #1028) states as present what task 3 of `voice-local-limit` still plans.
- Unstable tests seen, not of this plan: `OperatorDialogueAndCommandRolesTest.needsCommandCarriesRoles` (compares console
  runs by text with real ages; fails when a run crosses a full hour); `mobile.spec.js:226` and `chrome.spec.js:78` (timeouts
  at a machine load near 40, green on the rerun).
- Seven screen-capture sets of `pm-operator` were converted by script and not run one by one.
- A helper agent left a scratch copy at `/private/tmp/claude-501/s/749229688430/scratchpad/copy`; its delete was denied and
  it was not removed.
- Sourcery reviewed none of the parts (line limit, then the monthly allowance).

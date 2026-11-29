envelope_version=1
sender_type=plan
sender_id=rb-139-cli-chat-knows-and-status
epic=ui-improvements
kind=landing
created=2026-11-29T16:54:51Z

```landing-facts
schema=landing-facts/1
plan_id=rb-139-cli-chat-knows-and-status
epic=ui-improvements
pr=#624
merge_state=open
cleanup_owed=false
deliverables_total=5
deliverables_done=0
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2183
steps=setup:done,implement:done,build-gate:partial,self-review:budget-exhausted,pr:done,reviews:done,merge:blocked
unresolved_review_threads=0
review_body_findings_total=17
review_body_findings_handled=17
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

# PLAN-139 continuation — review clean, merge blocked by the CI build timeout

guard: none on this harness (unenforced)

PR #624 (`feature/139-cli-chat-knows-and-status`) is open at head `ed0be274`, mergeable, with every review
finding handled and every thread resolved. It is **not merged**: the branch's required Maven Build check
is cancelled by its own **45-minute job timeout** on every run, so the merge queue never admits the PR.

## What the continuation closed

- **Orchestrator list, items 1–13** (the majors first): the `o` hand-off through `PmOperator.commandLine`
  (factory, handlers and resource bundle shared with `execute`); `o <id>` only for a single known token;
  `o` with no status line staying in the chat; the starter prefill through `readLine(prompt, …, buffer)`
  with `1\n\n\n` asserted to send the starter; notices above the idle prompt; sanitised knows items,
  revision arguments, channel/device, role and the unknown-act fallback; `revision_queued_unscheduled`;
  the recovered `chat.ended` bound to its own chat; `new` re-initialising the starters; the atomic
  notice hand-off; `changes` printing from a monitor-held snapshot; status lines rendered from the
  completion's own references (streamed replies) and deduplicated by reply turn; `MockTiming.fromWire`;
  the ordered `ChatDialogueIT` anchors; the D5 texts, the four-capture set and the two `ScreenCaptureIT`
  columns with their doc.
- **CodeRabbit, three rounds**: 17 findings, all fixed and answered with the commit, all threads resolved.
  The latest review of `ca0dac3c` rates the risk **Low** and says the three remaining minors "should not
  block it"; they were fixed anyway in `ed0be274`.
- `verify` green at `1853b6f0` (5629 tests) and `-Pintegration-tests` green (1177); focused suites green at
  `ed0be274` (63 tests in `WorkChatDialogueTest`/`ChatRevisionTextTest`, plus `ChatKnowsIT` and the capture
  set at `1853b6f0`/`ca0dac3c`).

## Still open, as written

- **D3 held lines**: the code keeps the lines in order, but the PTY attempt posts only two turns, so the
  clause has no evidence. Commit `46422fb4` (first run) removed the test under a "style" subject; that is
  named here as a defect of that run.
- **D1** `changes` not being a message; **D3** a real `TERM=dumb` assertion, the mock in `ordered` timing
  for notices, `ended_elsewhere` with device/channel and the decision causes; **D4** the origin and paused
  cases on the view and the row, removal on refusal and lapse; **D5** the `s` capture and the status-line
  flow in the IT. With these open, no deliverable is fully met as written (`deliverables_done=0`).
- Sonar: every read is `stale_analysis` because no analysis of the head completes with the build job
  cancelled; the merge gate's Sonar condition is therefore `undecidable`, never a `0`.

## The blocker, and the plan it needs

`build / gate` passes, `integration-tests / test` passes, `quarkus-alignment` and `dependency-review`
pass; then `build / build (25)`, `build / build (27)` and `build / sonar-build` are **CANCELLED at
2718 s** and `build / conclusion` fails. The same happened on `242fb371` and on the rerun. The job log shows
the tests green up to the cancellation (the pm-operator suite alone runs 3,000+ tests; the whole verify is
5,600+).

**A further optimisation plan for the tests is needed before this PR can merge through its own gate.** Its
scope:
1. **The Maven Build job**: raise or remove the 45-minute timeout, and/or split the verify into
   per-module jobs (api, mock-runtime, operator, relay, operator CLI, web) so no single job carries the
   whole suite.
2. **Path-aware build selection**: `check-changes` already classifies docs-only heads, but the build job
   still runs every module. A Java-only change should skip `pm-web-app`/`pm-web-e2e` and vice versa; this
   change touches no web file.
3. **Test-suite cost**: surefire/failsafe fork parallelism per module, the 1,177 integration tests and the
   capture harness measured and trimmed where they duplicate unit coverage, and the Maven cache reused
   across jobs.
4. **The local lane**: `verify` on the shared machine needs more than 40 minutes under contention, so the
   runbook lane could not produce a local green at this head; a scoped-gate canonical (touched modules)
   would let a lane prove its head without the full tree.

Until that lands (or the workflow timeout is raised), every `/plan-marshall` run will hit the same block
on merge.

envelope_version=1
sender_type=plan
sender_id=rb-139-cli-chat-knows-and-status
epic=ui-improvements
kind=landing
created=2026-11-29T22:05:00Z

```landing-facts
schema=landing-facts/1
plan_id=rb-139-cli-chat-knows-and-status
epic=ui-improvements
pr=#624
merge_state=merged
merge_commit=e414d16b66f3f2c2aaee84a8b4fd3943518294e7
cleanup_owed=false
deliverables_total=5
deliverables_done=0
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2183
steps=setup:done,implement:done,build-gate:pass,self-review:done,pr:done,reviews:done,sonar-roundtrip:done,merge:done,cleanup:done
unresolved_review_threads=0
review_body_findings_total=42
review_body_findings_handled=42
sonar_open_new_issues=0
sonar_new_code_coverage=86.2
```

# PLAN-139 landed — the CI cancellations were one hanging test, not a slow suite

guard: none on this harness (unenforced)

PR #624 merged into `main` as `e414d16b`, through the merge queue, with the merge-group run green.

**This supersedes landing 003.** That record named the 45-minute Maven Build timeout and suite cost as the
blocker and asked for a test-optimisation plan. That was wrong: the three jobs were cancelled because **one
test hung** — `planViewHandsOffThroughTheCommandFactory` opened the interactive plan view with nothing typed
and waited for a key that never came. The suite was never too slow. No timeout was raised, no optimisation
plan was started, and none is needed.

## What closed the block

- `89b12bc2` — the hand-off test runs the plan view through a non-interactive context and asserts the
  `PmOperator.commandLine` factory; `@Timeout(30)` on the status-line class; `heldLinesAreKeptInOrder`
  restored (the first run's "style" commit `46422fb4` had deleted it) and asserting the follower's own
  `Outcome.heldLines()`, then made deterministic by waiting for the writing prompt to be redrawn before the
  next line (`48c52c67`, see residue).
- `bf65290e` — the CI environment carries no `TERM`, so the idle-notice test took the deferred path and timed
  out; the contexts now set or clear `TERM` explicitly.
- `b0514340` — 19 new-code Sonar findings fixed (complexity splits, the 8-parameter constructor, string
  constants, nullable call sites, dead helpers/import). Sonar had failed only on new-code coverage, 77.3%.
- `a07824b6` — `ChatStreamFollowerTest` (queued notice and end, `drainNotices` on the queue, malformed and
  unrouted events, a notice and a foreign completion during a reply), the act-command mapping over all ten
  acts, and the dead 4-argument `open` removed. New-code coverage 86.2%, gate green.

Final head: build (25) 664 s, build (27) 942 s, sonar-build 995 s — all green; integration tests green;
Sonar 0 new issues; 42 review findings disposed, 23 threads resolved, 0 open.

## Residue, not claimed as met

- **D1–D5 evidence gaps** (unchanged): `changes` not asserted as a message; no real `TERM=dumb` assertion;
  notices not driven by the mock in `ordered` timing; `ended_elsewhere` with device/channel and the decision
  causes unasserted; the D4 origin and paused cases not on the view and the row; removal on refusal and lapse
  unasserted; the `s` capture and the status-line flow in the IT absent.
- **Behavioural minors for a later plan**: `ANSWERED_ELSEWHERE` uses `decision.chat.answered`; the decision
  status never refreshes; an act line uses the hold mark and has no `o)` hint; the notice path reads status on
  the SSE thread without the lock; the immediate notice path has no chat-id filter; an `IOException` on
  `older` ends the chat; notices are not flushed after a reserved line; cursor control is decided by `TERM`
  only; `ENTRY_CLOSED` hard-codes `other`.
- **CodeRabbit round 4/5 minors** (resolved as triaged, not fixed, per the operator's instruction): the
  no-target test proving continuation; the longer `o` line reaching the turns endpoint; waiting for the
  completion before `q`; the fold label before the order assertion; synchronising the deferred-notice test
  with client processing; `chat.proposal` events not routed while the chat is open; the polling reply not
  refreshing the knows line; transcript notice turns printing an empty author on the `older` page.
- **Two fixes prepared but not landed**: `48c52c67` (treat a null `task_id` as unscheduled; the writing-prompt
  wait) was committed locally after the PR entered the merge queue; GitHub refuses pushes to a queued branch,
  so it is not in `e414d16b`. The null-`task_id` path cannot be produced through the formatter's normal route;
  the held-lines test passed on every run.

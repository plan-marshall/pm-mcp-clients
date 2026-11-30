envelope_version=1
sender_type=plan
sender_id=rb-220-cli-chat-notice-test-stable
epic=ui-improvements
kind=landing
created=2026-11-30T17:24:44Z

```landing-facts
schema=landing-facts/1
plan_id=rb-220-cli-chat-notice-test-stable
epic=ui-improvements
pr=#656
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2183
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-220 landing — the idle-notice tests of the chat pass on every run

PR #656, merge commit `e09eb107cc76adaa9ddcd7f2238cf2f590d9f72b`, merge-group run 46469171859 (success).

## 1. Deliverables

### D1 — Name the cause — met (evidence order `none`)

The cause is in the test, not in the product.

- `runIdleNotice` waited on `eventsSent` (base `WorkChatDialogueTest.java:2386-2402`), which proves
  only that the fake server wrote the event to the SSE socket. The follower reads and routes it
  asynchronously (`ChatStreamFollower.java:540-582`), so on a loaded host the notice was still in
  flight when the dialogue reached its only flush, `WorkChatDialogue.runSingleStep` →
  `flushNotices` (`WorkChatDialogue.java:325`).
- After that flush the dialogue blocks in `askMessageOrNew`; nothing flushes a queued notice while
  a prompt is idle. The test's 5 s deadline expired and it typed `q`, which leaves through
  `case LEAVE -> throw new StartPrompt.StartLeftException()` (`WorkChatDialogue.java:475`) without
  another iteration. The notice stayed in `ChatStreamFollower.pendingNotices`/`queue` and was
  never printed.
- Red run cited: CI 46374803518 `build (27)`. Its failed log captures the screen at `you  › q` and
  `Left the chat; it stays with fix-relay.` with no notice line; the assertion message contains no
  `TASK-4` (`ci checks logs --match TASK-4` → 0 lines). Run 46336665156 shows the same shape at
  5.130 s.
- Local reproduction attempt: 7 runs before the fix — 5 scoped runs of
  `WorkChatDialogueTest$NoticesAndEndedCauses`, 1 whole-class run and 1 full
  `-pl pm-operator -am package` (3001 tests, 1184 s), the last two with the JVM constrained to one
  processor. No local red; the CI log is the failing run.

### D2 — Fix the cause, not the deadline — met (evidence order `mutation-after`)

Test `noticeWithoutCursorControl` (`WorkChatDialogueTest.java:2376-2379` at the merged tree);
helper `runIdleNotice` (`:2387`).

- `cc8d6f34`: without cursor control the helper posts one turn and lets its reply complete on the
  same stream, so the wait is on the condition the code produces.
- `04f11a52`: the notice is sent only after the turn is posted (`:2396`), so it is routed while the
  reply is followed and queued for the prompt that follows — the ordering that lost it on CI.
  `term.type("hi\n\n")` at `:2438`; `replyPayload()` at `:2605`.
- Mutation evidence: on the committed head `04f11a52`, removing the `flushNotices` call from
  `WorkChatDialogue.runSingleStep` (`WorkChatDialogue.java:325`) failed the test:
  `Tests run: 15, Failures: 1`, `noticeWithoutCursorControl -- Time elapsed: 5.111 s`
  (job `a49d9f1d5a714b219dcf0d3466a1ae20`; log
  `.plan/temp/rb-220-cli-chat-notice-test-stable/mutation-after-flush-removed-late-path.log`).
  The production line was restored; `git status` clean.
- 50 consecutive local runs of the three `runIdleNotice` cases, all green, JVM constrained to one
  processor; last job `b00fb72fa330422eb735add78d9d152f`.
- No assertion was removed or relaxed; the 5 s values are unchanged.

### D3 — Green on CI, on more than one run — met (evidence order `none`)

- Run 46439236323 on `04f11a52`: `build (25)` success 722 s, `build (27)` success 703 s,
  `sonar-build` success 1058 s.
- Run 46445994979 on `7057d48e` (the merge head): `build (25)` success 856 s, `build (27)` success
  949 s, `sonar-build` success 997 s.
- Merge group run 46469171859: success.
- Deviation from the What: no `rerun` of a single head was issued. The base moved to `46c6977d`
  before the enqueue, so the required base merge produced `7057d48e` and its own full CI run; the
  test therefore passed on two CI runs of the pull request's heads rather than twice on one head.

Per-head test runs: the CI runs above, plus the local `verify` at `04f11a52` (812 s) and at
`7057d48e` (916 s).

## 2. Personas and skills

| Step | Persona | Skills |
|---|---|---|
| D1 | `plan-marshall:persona-module-tester` | pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing |
| D2 | `plan-marshall:persona-implementer` | pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing |
| D3 | `plan-marshall:persona-implementer` | pm-dev-java:junit-core |
| every self-review round, every PR comment triage | `plan-marshall:persona-code-reviewer` | — |

No surface drift: the change touched only `WorkChatDialogueTest.java`, which the Expected Surface
names. `skills added: none`.

## 3. Hypotheses

- "The notice arrives while no prompt is pending, is queued for the next prompt, and the first
  prompt has already been drawn" — **confirmed** as the failure mechanism: the only flush is
  `WorkChatDialogue.java:325`, before `askMessageOrNew`; `q` leaves at `:475` with no second flush.
- "The race is in the test alone (the deadline starts before the dialogue has opened its stream)" —
  **confirmed**: the 5 s deadline started right after the runner thread (base
  `WorkChatDialogueTest.java:2418`), and the latch proved only that the server wrote the event.

## 4. Findings

Self-review round 1 (`persona-code-reviewer`):

1. Medium — D1's evidence clause (local red log or loop count/load) — **met by this landing** (the
   7-run local attempt is stated above; the red run is the CI log).
2. Low — the late ordering was tolerated but exercised by nothing — **fixed** in `04f11a52`.
3. Low — the 5 s window remained the pass condition under >5 s starvation — **accepted**: the
   condition is now guaranteed to be produced, and raising the bound alone is forbidden by the spec.
4. Low — the new `assertTrue` inside the handler cannot fail the test (the fixture swallows
   `AssertionError`) — **accepted**: it mirrors the pre-existing idiom at `:2475` and `:2519`.
5. Info — `replyPayload()` duplicates the literal in `heldLinesAreKeptInOrder` — **accepted** to
   keep the change minimal.
6. Info — stale spec line numbers and the `epic.md` mechanism sentence — **carried here** (see
   Residue).

CI and PR comments: CodeRabbit generated no actionable comments (summary: "No actionable comments
were generated in the recent review"); no inline threads; Sourcery refused on quota. No finding to
dispose.

## 5. Reviewers

| Reviewer | Kind | Outcome | Head reviewed | Trigger / wait history |
|---|---|---|---|---|
| coderabbit | required | reviewed | `04f11a52`, then `7057d48e` | `@coderabbitai review` at 14:28; reviewed `04f11a52` (marker `kind=reviewed`). After the base merge its summary marker became `unchanged_files_carry_forward`, so the gate refused; `@coderabbitai full review` at 15:24 was answered "rate limited" (next included review in 3 min). Waited the full 90 min (15:24→17:00), re-triggered `@coderabbitai full review` at 17:00; review completed and the gate reported `all_handled` at `7057d48e`. |
| sourcery | optional | refused (quota) | — | `@sourcery-ai review` at 14:28; hard quota, "1 day and 1 hour". Optional, not gating. |

Standing review authorization: not needed; a qualifying `kind=reviewed` review exists at the merge
head.

## 6. Operator questions

None asked. The quota policy was spent before any question was due (wait 90 min, re-trigger).

Free-text operator messages: "pause after current"; "do you use the build-server for the builds?";
"continue" (twice).

## 7. Rule check

- guard: none on this harness (unenforced). The counts below are the run's own, not a guard log's.
- Spec read: `spec_source=ledger_worktree`; `spec_differ` absent.
- `executor-skew`: `match` (executor 0.1.2183, lane 0.1.2183).
- Shell file operations the run issued, all reported: `ls` 3× (progress dir, inbox dir, surefire
  reports — the last piped through `grep`, a shell-rule violation); `grep -c` on a repository test
  file 1× (a shell read where a file tool was required); `grep -n` on installed skill scripts
  outside the repository 3× and a `read` of the skill tool-output file outside the repository 1×
  (repository-external reads); `cp` 2× for the mutation logs into `.plan/temp/`.
- Builds: 123 total, 122 `daemon_longpoll`, 1 `in_process_fallback` (`reason=unreachable`, 12:47);
  no `killed` job, no launch-fault retry.
- Restarts, killed sub-agents, re-dispatches: none.

## 8. Build server

- Setup preflight: `ready` (registered).
- Per-mechanism: `daemon_longpoll` 122, `in_process_fallback` 1.
- Fallbacks: one build (12:47, the first run after the strengthened test was compiled) resolved
  `in_process` with `reason=unreachable`; the next build was routed again. No degradation otherwise.
- `runtime_stamp_reason`: none.

## 9. Residue

- The spec's OBSERVED line numbers are stale after the change; the merged-tree numbers are used in
  this landing (`runIdleNotice` `:2387`, `turnPosted.await` `:2396`, `term.type("hi\n\n")` `:2438`,
  `replyPayload` `:2605`).
- `epic.md:1088-1090` still describes the mechanism as "the stream's event was not sent before the
  chat answered". That is disproved: the event was sent; the follower had not yet read and routed
  it. The orchestrator owns that file, so the correction belongs here.
- D3's literal `rerun` was not issued; the merge-head run served as the second run (see D3).
- One `-Ppre-commit` attempt failed on `ActionsFullScreenTest.shouldOpenEpicActionsInProject`
  (8.531 s, a terminal-driver test this change does not touch) and passed on re-run; treated as
  environment-dependent.

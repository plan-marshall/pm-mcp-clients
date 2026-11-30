# Landing Analysis: PLAN-220 — The Idle-Notice Tests of the Chat Pass on Every Run

epic: ui-improvements
workstream: WS-07
pr: #656 (merge commit `e09eb107cc76adaa9ddcd7f2238cf2f590d9f72b`, first parent `46c6977d`)

> Landing record for PLAN-220 `cli-chat-notice-test-stable`, a runbook-lane plan (sender
> `rb-220-cli-chat-notice-test-stable`, message `rb-220-cli-chat-notice-test-stable-001.md`, drained
> 2026-11-30). Written after the message was checked against git, the CI abstraction and the lane's own
> evidence (a lead, never a fact).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — name the cause | shipped-as-specified | The landing names it: the test's `eventsSent` latch proved only that the fake server wrote the event; the follower routes it asynchronously (`ChatStreamFollower.java:540-582`), so the notice could be routed after the dialogue's only flush (`WorkChatDialogue.java:325`) and was then never printed. Re-read at HEAD: the flush is at `:325`, the blocking prompt read at `:336`, the two leave paths at `:446` and `:475`. The red run is cited (CI 46374803518, 46336665156); a local red was not reproduced (7 local attempts, stated). |
| D2 — fix the cause, not the deadline | shipped-modified | One file, `WorkChatDialogueTest.java`, +33/−6 (`git show --stat e09eb107`); the 5 s values are unchanged; no assertion removed or relaxed. The wait is now on conditions the code produces (`turnPosted`, `eventsSent` latches; test `:2376-2379`, helper `:2387-2453`). Modified, not as specified: the case no longer covers an idle first prompt (see Layer 2). The mutation (removing `flushNotices` from `runSingleStep`) fails the test by reading (the only consumer of the queue is reached through that call). |
| D3 — green on CI, on more than one run | shipped-modified | The lane did not issue a `rerun`; the base moved to `46c6977d`, so the required base merge made a second head (`7057d48e`) with its own full run. `ci checks status --pr-number 656`: 20 checks, overall success; `build (25)` 856 s, `build (27)` 949 s, `sonar-build` 997 s on run 46445994979, the run the message names. The merge-group run 46469171859 is not read separately here; the merge commit is on `origin/main`. |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf per landing — reason: reading the merged test and the code it exercises is the depth the dispatch rule exists for; the leaf wrote nothing, and the orchestrator re-read the points marked below.
- **Verdict:** layer 1 clean (one mechanism claim refuted, below); layer 2 findings — 2 minor; layer 3 findings — 1 minor, 1 not shown by reading.
- **Re-read by the orchestrator** (every point it records as `checked`): `WorkChatDialogue.java:318-341` (`:325` flush, `:336` prompt read), `:436-480` (`:446` blank line leaves, `:475` `LEAVE` throws); `WorkChatDialogueTest.java:2374-2453` (handler order `:2392-2412`, deadline loop `:2440-2443`, `term.type("hi\n\n")` `:2438`). The vacuity and `seenNotice` points (`FakeRuntimeServer.java:262`, `renderNotice` `:718`) were not re-read and stand as the leaf's reading.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | claim 0: the failing test and helper sit where the spec says | checked | confirms | `WorkChatDialogueTest.java:2374-2379` |
| L1-2 | claim 3: without cursor control a notice is queued, not printed at once | checked | confirms | `ChatStreamFollower.java:574`, flag `:111`, `:142` |
| L1-3 | claim 5 (HYPOTHESIS): the notice is queued and the first prompt is already drawn | checked | confirms | `WorkChatDialogue.java:325`, `:336` |
| L1-4 | claim 6 (HYPOTHESIS): the race is in the test alone, the deadline starting before the stream opens | checked | refutes | the mechanism is not the deadline's start: once the one flush is missed, no longer wait helps, because nothing flushes until the operator types (`WorkChatDialogue.java:325`, `:336`). Persisted `contradicted`, `rescoped: no` — the plan is shipped and the spec archived with this landing. |

**Layer 1 verdict:** findings — 1 (L1-4, minor, the spec's own second hypothesis named the wrong mechanism; D1 settled it as designed)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `WorkChatDialogue.java:325`, `:336`, `:475` | n/a (a finding) | none | checked |
| D2 | `WorkChatDialogueTest.java:2387-2453` | `noticeWithoutCursorControl` (`:2376`) | L2-1, L2-2 | checked |
| D3 | CI runs 46439236323, 46445994979, merge group 46469171859 | n/a | none | checked (the runs by `ci checks status`; the lane's per-run timings stand) |

- **L2-1 (minor).** The new ordering exercises the same flush line through a reply-follow path, but not the path the CI log shows: a notice routed while the operator idles at the first prompt, then `q`. No case runs that scenario any more; the change replaces coverage rather than widening it, despite the PR summary's wording. The first-prompt idle arrival is untested.
- **L2-2 (minor).** The 5 s `turnPosted` wait and the 5 s deadline remain progress bounds; a host slower than that still goes red, though no longer by an ordering race. Not shown by reading: whether that bound ever binds on CI.
- Vacuity check (leaf, not re-read): the `assertTrue` inside the handler cannot pass the test vacuously — an `AssertionError` is not caught by the handler's `IOException` catch, so the stream closes, no notice is sent and `:2378` fails.

**Layer 2 verdict:** findings — 2 (both minor)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `WorkChatDialogue.java:325` (the only flush), `:446`, `:475` | Without cursor control, a notice or `chat.ended` routed after the first flush while the operator idles at the prompt (blocking read `:336`, `:439`), then `q` or a blank line | The notice is queued and printed only after the next turn; when the operator leaves it is never printed. The test fix passes by no longer making that arrival, so it hides this behaviour rather than fixing it. | minor |

**Layer 3 not shown by reading:** L3-2: whether the delayed or dropped idle notice breaches a documented contract. The test's own name says the notice prints "at the next prompt"; whether the specification or the design says it must show before the operator leaves was not opened by this reading, and no test pins either outcome.

**Layer 3 verdict:** findings — 1 (L3-1), not shown by reading — 1 (L3-2). **Reported to the operator in the same turn; not fixed inline; a fix-plan spec only on the operator's word.**

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | JUnit 5 only, no Mockito, PowerMock or Hamcrest | conforms | the change uses `CountDownLatch`, `assertTrue`, `TimeUnit` |
| CLAUDE.md | `@DisplayName`, `@Nested` | conforms | `WorkChatDialogueTest.java:2375`; no new test method |
| CLAUDE.md | AAA | conforms | act `runIdleNotice`, assert `:2377-2378` |
| CLAUDE.md | Input data from `Generators` | deviates (minor) | the typed `hi` (`:2438`) and ids `T-1`, `T-2`, `C-1` in `replyPayload` (`:2605`) are hand-written input, as elsewhere in the file |
| CLAUDE.md | `@EnableGeneratorController` on test classes that take input | conforms | `WorkChatDialogueTest.java:73` |
| CLAUDE.md | No arbitrary timer wait | conforms | latch awaits and the existing `pump()` poll on `seenNotice` |
| CLAUDE.md | No generic `Exception` in production code | conforms | no production file changed |
| spec Standing Constraints | minimal change, no `@Disabled`, no retry, no raised 5 s | conforms | one file, +33/−6 |

## Metrics and Anomalies

- Tokens: `unknown` — the harness (`opencode`, `deepseek-v4.1-flash/high`) measured none; recorded as unobserved, not zero. `plugin_version` is `unknown` for the same reason (the landing is `complete: false`, below).
- Duration: not stated by the lane beyond CI; 123 builds (122 `daemon_longpoll`, 1 `in_process_fallback`, `reason=unreachable`).
- Anomalies: a CodeRabbit gate stall (summary marker `unchanged_files_carry_forward` after the base merge, then a rate limit; 90 min wait, re-trigger at 17:00, reviewed at `7057d48e`); one `-Ppre-commit` attempt failed on `ActionsFullScreenTest.shouldOpenEpicActionsInProject` and passed on re-run (environment-dependent, a test this change does not touch); the lane reported shell-rule violations of its own (`ls`, `grep -c`, `grep -n` outside the repository, `cp`) — a guard-less harness (`guard: none on this harness (unenforced)`).

## Routing and Merge Behavior

- Review: `runbook_lane review-gate --pr-number 656` re-read now: 0 unresolved threads, 0 review-body findings, `merge_allowed: true`, `all_handled`; matches the landing. `review_body_findings_handled` 0 of 0: nothing to re-verify. CodeRabbit (required) reviewed `04f11a52` and `7057d48e`; Sourcery (optional) refused on quota.
- CI/merge: `ci pr view`: merged, merge commit `e09eb107` on `origin/main`, one file. `ci checks status`: 20 checks, overall success. The base moved to `46c6977d` before the enqueue, so one base merge (`7057d48e`) was needed; no conflict.
- Sonar: the landing says `sonar_open_new_issues=0` and `quality_gate_status=ok`. The SonarCloud check on the PR reads success. The PR-scoped open count is `undecidable` by read (`head_revision_unavailable`; analysis revision `7057d48e`, the merge head), so the `0` is corroborated by the gate, not by a measured count. On main the three standing keys remain open (`AaFGfsYupdXNQ-N4ArY-`, `AaGRMDtGxhXuOwwhaS0K`, `AaEcTdY0MJNX7b6L9QAy`; D-64), none new.
- Surface collisions: none. Declared surface `WorkChatDialogueTest.java`; realized the same one file.
- Completeness: `inbox landing-check` → `complete: false`, `missing_keys` = `total_tokens`, `plugin_version` (both `unknown`: the harness measured neither). Recorded as an Open Defect; the landing is reconciled as far as its facts go.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-220 --status shipped`
- [x] row `pr` stamped — `656`
- [x] row `landing` stamped — `landings/PLAN-220.md`
- [x] row `plan_marshall_plan_id` stamped — `rb-220-cli-chat-notice-test-stable` (the sender, as the other runbook rows carry it)
- [x] epic.md narrative reconciled: the "main CI red" Open Defect is resolved; its mechanism sentence is corrected (the event was sent; the follower had not yet read and routed it); L3-1 and the incomplete landing are new Open Defects
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated
- [x] the message archived, then the pair archived with `archive-plan` (last)

## Follow-Ups

- L3-1 (the idle notice dropped on leave) is recorded as an Open Defect in `epic.md` and reported to the operator; no spec is staged without the operator's word. The held plans PLAN-140 and PLAN-225 touch `WorkChatDialogue.java` and may absorb it (PLAN-225 covers the chat repair).
- Main CI: re-queue #646 (trivial docs), which fell out of the merge queue on this test.
- The red-CI clause the staged specs carry ("record it with the log and ask the operator; never take it as green; never change that test") is dropped from the staged specs now that main CI is no longer red on it.

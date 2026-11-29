# PLAN-139 landing analysis: `cli-chat-knows-and-status` (PR #624, squash `e414d16b`, head `a07824b6`)

Analysed 2026-11-29 by a read-only sub-agent in three layers (by reading, never building), from the spec with both Continuation sections, the merged diff, PR #624, its review threads and CI. Harness `opencode`, `deepseek-v4.1-flash/high`. The orchestrator re-read L3-M1 (`WorkChatDialogue.java:654-690` on `origin/main`) and the unlanded commit `48c52c67` (not an ancestor of `origin/main`).

The landing message `rb-139-cli-chat-knows-and-status-004` was written into the MAIN checkout's `.plan/orchestrator/ui-improvements/inbox/`, untracked, not into the ledger worktree. The orchestrator moved it into the ledger: same bytes (`cmp`), then the stray copy was removed. Its facts:
- `deliverables_done=0` of 5;
- 42 of 42 review-body findings handled;
- Sonar 0 new, new-code coverage 86.2 %.

**Verdict.** By reading, D1 is met and D2–D5 are partly met: the code is mostly there, but Done-when evidence is missing. There is no blocker. There are 2 MAJORs, one in the code and one in the process, plus 15 minors and 6 nits.

- **CI at head:** green: `build (25)` 11:04, `build (27)` 15:42, `sonar-build`, `integration-tests`. The push run on `main` for `e414d16b` is green.
- **SonarCloud:** the gate passed with 0 new issues. `main` reads the same 3 known keys.

## Layer 1: specified

| # | Finding |
|---|---|
| 1.1 | Continuation 2's residue "an act's status line uses the hold mark and no `o)` hint" is **contradicted by the design** (`28-chat.adoc:46` shows the ‖ mark with the command as its tail). Drop it. |
| 1.2 | Every Continuation 2 line reference has drifted. The current lines are `WorkChatDialogue.java:746, 1265-1277, 1306-1318, 654-690, 588, 449-450, 692-695, 749` and `ChatStreamFollower.java:563-581`. |
| 1.3 | D3: only the end and the notices are followed from another device. `chat.proposal` is not routed (`ChatStreamFollower.java:67-68`), and a non-notice `chat.turn.completed` at idle is dropped (`:237-258`). |
| 1.4 | D4: `h) chat` opens the plan chat, not the decision chat that proposed the revision (`ProjectWorkLevel.java:246`). |
| 1.6 | The Expected Surface is over-listed: about 20 named paths were not touched. This is harmless. |
| 1.7 | "version 8 · from the chat" is still named by the shared design (`work-actions.adoc:415`, `plan-view.adoc:264`). It is an open design point. |
| 1.8 | Whether `sanity-check` comes before the revision window is unchecked. The mock test treats it as outside the window. |

## Layer 2: implemented (at `e414d16b`)

- **D1 (met):**
  - The knows line at open (`WorkChatDialogue.java:1154-1199`), and reprinted when it changes (`:1217-1228`).
  - `older` (`:583-596`), and the reserved words (`:499-529`).
  - Its tests can fail on a revert. The one weak test is the starter test, which passes even if the number sends at once.
- **D2 (partly met):**
  - The status lines exist per target kind.
  - "No act of the target offered" is tested for a decision only.
  - `o` is asserted only through `OpenTarget`; nothing asserts the chat is not ended.
  - `openWithoutStatusLine` (`Test:2043`) **cannot fail**.
- **D3 (partly met):**
  - The notice is tested at follower level only.
  - `changesPrintsTheFoldedLines` passes when the fold label is missing.
  - The `TERM=dumb` test removes `TERM` instead of setting it, and cannot fail.
  - `endedCauseIsPrinted` pins wrong texts.
  - The phase-aware no-proposal notice is met (PLAN-138 L3-6).
  - The restored `heldLinesAreKeptInOrder` (`Test:2493-2536`) asserts `Outcome.heldLines()`, not that the lines are offered. It is weaker than the deleted original.
- **D4 (partly met):** the view and the row test only the open/after_task case. Removal is tested only for "none queued".
- **D5 (partly met):** 20 keys in en/de. `ChatKnowsIT` is green, but has no status line or `o`, and its `changes` case is vacuous. The realistic `s` capture in `PLAN-138.txt` is absent.
- **Continuation 2:**
  - The hang is fixed (a non-interactive `OperatorContext`, `Test:2104-2110`).
  - `@Timeout(30)` is in place (`Test:1991`, `ChatStreamFollowerTest:54`).
  - The PR body's catalogue claim is gone.
- **Continuation 1:** #1, #4, #5, #6 and #8 are fixed. #2 and #3 are partly done. #7 has no rawOutput escape test. #9, #12 and #13 are partly done. #10 is open.
- **PLAN-138:** L3-5 and L3-6 are fixed, and so is L3-9 (with a weaker test). **L3-1 is not fixed**: the escape test still asserts on `screen()` (`Test:568`) and has no OSC case.
- **Outside the Expected Surface:**
  - `ChatRevisionText.java` and its test (new);
  - `ChatStreamFollowerTest.java` (new);
  - `PmOperator.java` (`commandLine` public, `Factory` widened).

## Layer 3: correct

| ID | Sev | Where | Failure scenario |
|---|---|---|---|
| **L3-M1** | **MAJOR** | `WorkChatDialogue.java:654-690`; `ChatStreamFollower.java:574-578`; mock `ChatRegistry.java:612-633` | The runtime re-emits one notice turn under the same `turn_id` with all its lines so far (mock; `state-catalogue.adoc` chat narrative). `showNoticeNow` prints every emission in full, so four events print TASK-1 three times, TASK-2 twice, and so on. `ChatKnowsIT.foldedNoticeAndChanges` cannot catch it, because it reads the whole screen. |
| **L3-M2** | **MAJOR (process)** | PR #624's review threads | 23 of 40 threads were resolved with no reply in the thread. Their only answer is one PR comment, 11 minutes before the merge. The lane's merge rule ("every thread answered") was broken, and the PR body ("17 findings, all fixed and answered") is stale. |
| L3-1 | MINOR | `:346-347`, `:405` | Status lines are de-duplicated by the operator turn id, not the reply's, so `◆ Q-007` can print twice. |
| L3-2 | MINOR | `ChatLoopState.reset :119-134` | `new` keeps the old chat's status targets, so `o` opens the old Q-007. |
| L3-3 | MINOR | `ChatStreamFollower.java:574` | A `chat.ended` at an idle prompt is queued until the operator types. |
| L3-4 | MINOR | `:654-662`, `:1231`, `:1252-1317` | The SSE thread and the dialogue thread share a `LinkedHashMap` and `statusAbove` without one lock. |
| L3-5 | MINOR | `StartPrompt.reader() :342-351` | An unsynchronised lazy init, raced by the SSE thread, can build two `LineReader`s. |
| L3-6 | MINOR | `:658` | Early notices are merged into one list, so two 2-line notices fold as one 4-line notice. |
| L3-7 | MINOR | `:515-519` | `o ok` counts as `o <id>`, and the message is swallowed. |
| L3-8 | MINOR | `ActionSupport.java:419`; `run :206-209` | The target's exit code is discarded, so a refused hand-off returns 0. |
| L3-9 | MINOR | `ChatRevisionText.java:46` | `task_id: null` prints "applies after null". **The fix `48c52c67` was committed after the PR entered the queue and never landed.** |
| L3-10 | MINOR | `:1394-1409` | Notice turns in the transcript and in `older` print an empty `  replan  ` line. |
| L3-11 | MINOR | `ChatStreamFollower.java:67`, `:374-375` | `chat.proposal` from another device is not routed, and the knows line is not reprinted on the polling path. |
| L3-12 | MINOR | `Test:2493-2536`, `:2574-2576` | `heldLinesAreKeptInOrder` paces itself with `parkNanos(150ms)`, a timer wait. It can flake; its fix is in the unlanded `48c52c67`. |
| L3-13 | MINOR (rule) | `WorkChatDialogueTest :1723-2660`, `ChatRevisionTextTest` | No `Generators` in 938 new test lines, and no `@EnableGeneratorController`. A CLAUDE.md breach. |
| L3-14 | MINOR | `Test:568` | PLAN-138 L3-1 is still vacuous, and there are no rawOutput ESC/CSI/OSC tests. |
| L3-15 | MINOR | `:746`, `:749`, `:1268` | `ANSWERED_ELSEWHERE` prints `decision.chat.answered`; `ENTRY_CLOSED` hard-codes `other`; a decision is always "open". The tests pin the wrong texts. |
| N1–N6 | NIT | | A recursion in re-prompting; `Q` leaves; `commandLine` is public; `changes` with nothing prints nothing; a `ScreenCaptureIT` field parse; a presence-only anchor. |

No generic catch, no `System.out`, no `.adoc` read in a test, no Mockito or Hamcrest. The trailers are correct.

## Overlap

- **PLAN-140:**
  - **Shared code files:** 4 (`WorkChatDialogue.java`, `ActionSupport.java`, `actions/WorkActionsClient.java`, `WorkChatDialogueTest.java`), below the block of 5. The doc file `22-texts-actions.adoc` is shared too.
  - **Inherited behaviour:** `WorkChatDialogue.run` now opens `o` targets for every caller.
  - **Line references:** every one in PLAN-140 for these files is stale.
  - **Missing from its surface** if the residue goes there:
    - `ChatStreamFollower.java`(+Test), `StartPrompt.java`, `ChatRevisionText.java`(+Test);
    - `overview/ProjectWorkLevel.java`(+Test), `planview/PlanViewLevel.java`(+Test);
    - `transcript/ChatKnowsIT.java`, `transcript/ScreenCaptureIT.java`, `screen-captures/PLAN-138.txt`;
    - `PmOperator.java`, `operator.*.properties`.
- **PLAN-42 (42a):** shares `PmOperator.java`, `operator.*.properties` and `27-tui-testing.adoc`. The parked branch shares only `operator.*.properties` with #624; a rebase conflict there is unchecked.
- **PLAN-179, PLAN-190:** none.

## Residue (owner: PLAN-140 at its re-grounding, as decided 2026-11-29 in handle-open D-1)

1. **Behaviour:**
   - **L3-M1, the MAJOR:** de-duplicate notice turns by `turn_id` and print only the new lines.
   - L3-1 to L3-11 and L3-15.
   - From Continuation 2:
     - `older` `IOException` ends the chat (`:588`);
     - notices are not flushed after a reserved line (`:449-450`);
     - cursor control is decided by `TERM` only (`:692`);
     - no chat-id filter on the immediate path (`ChatStreamFollower:577`);
     - `drainNotices` keeps the first end (`:253`), `drainQueuedEvents` the last (`:212`);
     - queued ends are skipped after the stream closes (`:371`);
     - `h) chat` goes to the wrong chat.
   - Drop "the act line's hold mark" (1.1).
2. **The lost commit `48c52c67`:** the null `task_id` fix and the held-lines wait.
3. **Evidence gaps:**
   - rawOutput ESC/CSI/OSC tests, which also close PLAN-138 L3-1;
   - `openWithoutStatusLine` sends a message after `o`;
   - the starter test edits the prefill;
   - a real `TERM=dumb` case;
   - the mock in `ordered` timing;
   - `ended_elsewhere` and the decision causes;
   - the origin, paused and unscheduled cases on the view and the row, and removal on refusal and on lapse;
   - status line and `o` in `ChatKnowsIT`;
   - the `s` capture in `PLAN-138.txt`;
   - held lines asserted as offered;
   - the fold-label guard;
   - `Generators` input.
4. **PLAN-138 after this merge:**
   - **Fixed:** L3-5, L3-6, L3-9.
   - **Remain, for PLAN-140:** L3-1, L3-2, L3-3, L3-4, L3-7, L3-8, L3-10, L3-11.
5. **Doc:** 13 more restated key rows in `22-texts-actions.adoc:299-350`, for the ADR 002 cleanup.

## Closes

- PLAN-138 L3-5, L3-6, L3-9.
- The PLAN-139 hang (Continuation 2).
- Continuation 2's PR-body item.

The Open Defect "PLAN-139 residue" stays open, owner PLAN-140, with the list above.

## Lesson candidates

1. A commit made after a PR enters the merge queue is lost (`48c52c67`). At landing, check the lane branch for commits not on `main`.
2. A whole-screen wait is vacuous when the awaited text was printed before the action. Assert on the output after a mark.
3. A fixture that sends one `completed` event per notice does not model the runtime's extend-in-place notice turn. Test the re-emission.
4. Count "every thread answered" from the API, not from the PR body.
5. Restore a deleted test as it was.
6. A lane's landing message can land in the main checkout's `.plan/orchestrator/…/inbox/`, where the store seam is not used. Sweep there at every landing. This one is a plan-marshall defect: the lane's `inbox write` resolved the store to the main checkout.

## Unchecked

- Nothing was built or run.
- The real runtime's re-emission of notice turns is assumed from the mock and the state catalogue.
- JLine `printAbove` under concurrent writes.
- Where `sanity-check` sits relative to the revision window.
- The failing-run ids of the PR's evidence table.
- A 42a rebase conflict in `operator.*.properties`.

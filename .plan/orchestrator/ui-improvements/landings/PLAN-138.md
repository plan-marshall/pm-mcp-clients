# PLAN-138 landing record

epic: ui-improvements

**Plan:** `rb-138-cli-chat-dialogue`, on the runbook lane.
- `plugin_version=0.1.0` is the antigravity placeholder; the installed version is 0.1.2183.

**PR:** #612, squash `36764765` (26 files, +3614/−287). The merge queue rebased it onto `aefa4b87` (#611). Merged 2026-11-28T17:24:56Z.
- Head `470e77fa` is a merge of `33317afd`.
- Commits: D1 to D5 (`d6f1e703`, `45906d74`, `984c79c1`, `c3ac5ad7`, `486ebf2e`), self-review `cb544ab5`, Sonar and coverage `5f55ee24`/`8df4b20c`, CodeRabbit fixes `84e90120`.

**Analysed:** 2026-11-28, by a sub-agent in three layers, by reading only (no build). The orchestrator re-checked the pre-commit job: `23cf1681…` executes `verify -Ppre-commit -pl pm-api,pm-mock-runtime,pm-operator`.

**CI:**
- Merge group: Maven Build `46168983258` and Integration Tests `46168983288`, both green.
- Main after the merge: `46170353158` and `46170353122`, both green.
- #612 references nothing #611 deleted, and adds no test that reads a document.

**Sonar.**
- PR 612: gate OK, 0 new issues, 0 hotspots, coverage on new code 81.5 %.
- Default branch, read 2026-11-28 after the `main` task `AaIjQEB-rEcOj1c1ythX` (17:42:23Z, after this merge): gate OK, coverage on new code 90.0 %, `count_status: confirmed`, **3 open**. They are the three PLAN-181 keys.

**CodeRabbit:** one finished review on `8df4b20c` (14:20Z). Its one thread is resolved. Sourcery skipped, because the diff is over its limit.

**Build gate at the final head:**
- `-Ppre-commit`, scoped to `pm-api,pm-mock-runtime,pm-operator` (5669 tests).
- `-Pintegration-tests` (1161 tests).
- Both ran after `470e77fa`.

## Layer 1: specified (the Re-Grounding of 2026-11-27 binds)

| Item | Verdict |
|---|---|
| D1 body `text` + `client_turn_id`; same id after a failed POST; `--message` exits 2; `--no-input` exits 3; open on an unseeded plan; one-shot `render` path settled; old chat types out of the terminal | met (`WorkChatDialogue.java:143-146,200-201,256-282`; `PlanCommand.java:1087`; `EpicCommand.java:736`; `PlanCommandTest:1468-1576`). `ChatTurnResource`/`ChatProposalResource` remain as orphans in pm-api |
| D2 empty line, `q` and `Ctrl+D` leave without end; `new` with y/n; `chat_end`/`chat.kept` replaced by `chat_leave`/`chat.left` | met (`WorkChatDialogue.java:303-366`; `WorkChatDialogueTest:198-435`) |
| D3 ordered lines, no partial line, `s` stop, restart, failures, held line, snapshot kept on a failed read | met (`ChatStreamFollower.java:149-357,555-603`; `WorkChatDialogueTest:441-1157`) |
| D3 "an ESC/CSI/OSC sequence in a delta never reaches the output" | **partly: the test is vacuous** (L3-1). The code does sanitize (`ChatStreamFollower.java:605-614`) |
| D3 the O9 sentence goes into the design first | met (`19-actions.adoc:448`, `04-console.adoc:334`) |
| D4 refusals, `changed_since`, `already_queued` exits, `lapsed`, applied, ended-work follow-up, `sanity-check`; the dead `startFollowUp` deleted | met (`WorkChatDialogue.java:414-545`; `WorkChatDialogueTest:1164-1680`) |
| D4 "before the phase where a revision is proposed, says so once" | partly: the old code, phase-blind (L3-6) |
| D4 "✓ accepted: applies after the current task" | partly: the old key has no ✓ (`operator.en.properties:365`) |
| D5 keys en/de; `LiteralTextGuardTest`; `ChatDialogueIT` (6 scenarios); captures | met. The `s` prompt capture never presses `s` |

**Test-first:** confirmed from the job logs:
- D1 `d7bea0be…`;
- D2 `8a534583…`;
- D3 `4bd3e306…`;
- D4 `261267e4…`: 11 failed and 281 passed, not 80 as the message says;
- D5 `de0f86f5…`, `445d3ef7…`.

**True count:** 5 of 5 deliverables. D3's escape Done-when is not met in substance, and two D4 bullets are partly met.

## Layer 2: implemented

**Outside the surface:** `ActionsFullScreenTest.java` and `OverviewActionsMenuTest.java` (the `chat.kept` → `chat.left` assertions), named in the PR body.

**Untouched surface files:** `ControlFixture`, `ReviewDialogue`, `ActionMenus`, `ChoicePrompt`, `ScreenCaptureIT` and `doc/Traceability.adoc`. PM-WF-24 (`:152-160`) still traces the web only; the terminal chat and `ChatDialogueIT` are not traced.

**Stale or false claims:**
1. `plugin_version=0.1.0`.
2. "Self-review `29126279`" names no object.
3. "D4 11 failed / 80 passed": the log says 281 passed.
4. "32 captures": `PLAN-138.txt` defines 8, so 32 is presumably output files.

**Against ADR 002 (merged first):** 13 restated key rows were added to `22-texts-actions.adoc`. That file is outside the ADR's 10 documents, so nothing breaks, but it restates keys again.

## Layer 3: correct (reported to the operator; no fix plan staged)

**Clean:**
- Model text is sanitized before printing: reply lines, role, progress, failure reason, proposal, findings and transcript. The sanitizer covers ESC, 8-bit C1 and bidi. Sanitizing per completed line joins a sequence split across deltas before it is stripped.
- Refusal messages are sanitized at construction.
- en/de parity; `@NullMarked`; no generic catch; no `System.out`; `Generators` in every new test.
- The SSE thread is a daemon and is closed with try-with-resources.

| # | Severity | Finding | Where |
|---|---|---|---|
| L3-1 | minor (test) | The escape-injection test is vacuous: it asserts on the parsed screen, which swallows every CSI, and it has no OSC case. It passes with `stripControlSequences` removed. It must assert on `virtual.rawOutput()` | `WorkChatDialogueTest.java:484,533`; `VirtualScreenTerminal.java:121-122` |
| L3-2 | minor | A retry after a lost answer can hang. `drainQueuedEvents()` before the re-post drops events that came while "Retry?" was asked. The de-duplicated POST returns the same `turn_id`, and if its `chat.turn.completed` was drained, `followReply` blocks without a bound until `q`, Ctrl+C or the stream closes | `WorkChatDialogue.java:257-281`; `ChatStreamFollower.java:139-147,177-191` |
| L3-3 | minor | The counterpart of PLAN-135's L3-3: declining "Retry?" drops the message, and retyping it draws a new `client_turn_id`, a double send after a lost answer | `WorkChatDialogue.java:256,278-279` |
| L3-4 | minor | Duplicate output after a dropped stream: the streamed lines stay, and the whole reply is printed again on one line | `ChatStreamFollower.java:193-196`; `WorkChatDialogue.java:268-270,684-694` |
| L3-5 | minor | A `chat.ended` during a reply ends the dialogue silently with exit 0: no cause notice and no `chat.left` | `ChatStreamFollower.java:359-370`; `WorkChatDialogue.java:247-249` |
| L3-6 | minor | The no-proposal notice ignores the phase. In `execute` and in ended or epic chats its text is wrong | `WorkChatDialogue.java:250,396-403` |
| L3-7 | minor (unverified at runtime) | Stopping the input thread relies on `terminal.raise(INT)` plus `interrupt()` with a 500 ms cap. If the thread survives, two `readLine` calls race, and the restore can leave INT on `SIG_IGN`. It works on a PTY | `ChatStreamFollower.java:158-168,201-213` |
| L3-8 | minor | The untrusted quote can come out unbalanced when `untrusted` is first known at `completed` | `ChatStreamFollower.java:567-585,605-614` |
| L3-9 | minor | Only the first line typed while the role writes is held; later lines are dropped without notice | `ChatStreamFollower.java:260-261` |
| L3-10 | minor | The overtaken check matches the refusal's `serverMessage` text, which is the mock's convention; no pm-api type carries the finding keys | `WorkChatDialogue.java:61-62,475-485` |
| L3-11 | info | Dead or unsafe API is left behind: `WorkChatDialogue.render` (tests only); `WorkActionsClient.chatTurn(kind,id,message)` draws a fresh UUID per call and has no caller; the orphan pm-api types | `WorkChatDialogue.java:167`; `WorkActionsClient.java:410-411` |
| L3-12 | info | Multi-line messages lose their indentation | `StartPrompt.java:274` |
| L3-13 | info | Opening a chat is now an act, as `19-actions.adoc:42` says, so a read-only gate can no longer read a chat | `WorkActionsClient.openChat` |

## Residue

**Shared files:**
- PLAN-62 and PLAN-200: none.
- PLAN-136: `work-actions.adoc` (doc only).

**PLAN-139:** its gate is open.
- It shares 6 code files with this merge and builds on them.
- Re-grounded at `36764765`: `## Re-Grounding 2026-11-28` in its spec.
- L3-1, L3-4 and L3-5 fall into its D3/D5 files; L3-5 is folded into its D3, the other two are optional.
- The D4 split is no longer needed.

**PLAN-140** (staged, after PLAN-139):
- Add the orphan `ChatTurnResource`/`ChatProposalResource` to its deletions.
- `ReviewDialogue.java:108` already opens `WorkChatDialogue.run`.
- The start chat `ChatDialogue` still ends on an empty line.

**PLAN-42, 44 and 48:** they share `PlanCommand`, `EpicCommand`, `ActionSupport`, `WorkActionDialogue` and the `operator` packs. They rebase at their unpark.

## The duplicate run (stopped 2026-11-28)

A second build of this plan was a `/plan-marshall` run, `plan-138-cli-chat-dialogue`.
- Its branch was `feature/plan-138-cli-chat-dialogue`, based on `6932a4dd`.
- It held 8 commits and 8 more changed files, and it had no pull request.
- It was still in the execute phase at 20:55Z, after #612 had merged.

The operator stopped it on 2026-11-28.

**Verified by a read-only sub-agent:**
- `main` at `33aed802` holds everything the spec requires.
- No deliverable and no document change exists only in the stopped run.
- Its extra keys `control.chat.changed_since_no_version` and `control.chat.follow_up.opened_no_project` were against the spec ("Add no `control.chat.*` key").

**Cleanup:**
- The worktree and the local branch are removed. The branch was never pushed.
- The work is kept locally in `.plan/temp/plan-138-dup/`: `branch.bundle`, `full-vs-base.patch`, `uncommitted.patch`, `solution_outline.md` and `status.json`.

**Reusable ideas from it** (reported to the operator; folded into no spec):
- L3-6: the "no change yet" notice is checked against the phase, outside execute and finalize (its `WorkChatDialogue.java:693-718`). These are PLAN-139's files.
- L3-9: every line typed while the role writes is kept (its `:337-357`).
- Captures:
  - `ScreenCaptureIT` gains `timing=realistic` and "keys after the broadcast" columns, documented in its `27-tui-testing.adoc:204-237`;
  - with these, the `s` prompt capture really shows a reply being written. It still never presses `s`;
  - this fits PLAN-139's D5.
- Mock chat steps get identifiers instead of English words, so the German captures carry no English (`ChatScripts.java:54-62`). Optional.

**Not reusable:**
- Its escape test checks the follower's lines, not the terminal output.
- It also ends silently on `chat.ended`.
- It matches the server's message text.
- It avoids L3-2 and L3-3 only by dropping "Retry?".

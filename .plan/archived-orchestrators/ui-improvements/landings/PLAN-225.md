# Landing Analysis: PLAN-225 — The Terminal Chat's Repair

epic: ui-improvements
workstream: WS-07
pr: #677 (merge commit `a2651439`, parent `237edc93`)

> Landing record for PLAN-225 `cli-chat-dialogue-repair`, a runbook-lane plan (sender `rb-225-cli-chat-dialogue-repair`, message `…-001.md`, created 2026-12-02T21:59:22Z, harness `opencode`, steps `self-review:budget-exhausted`). Written after the message was checked against git, `gh` and the merged tree (the message is a lead, never a fact). 10 files in the squash (`gh` counts 11), +1244/−196. A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the two contested points (that `WorkActionsClient.java` is untouched, and the lane's own grades) and they hold.
> **The headline: the lane says `deliverables_done=3` of 5; the leaf's grade is 2 of 5. D1 (the lost commit) and D2 (the re-emitted notice) are met and their tests fail on a revert. D3 is graded "met as written" by the lane but only about 6 of about 15 items were taken, and the landing's "every item is listed" misses one (notices not flushed after a reserved line is handled). D4 (3 of 10 items) and D5 are partial. The routing the spec put at the heart of D4 (the plan and epic decision routes in `WorkActionsClient.chatRoutes`, and `h) chat` under a queued revision) was NOT built, so PLAN-140, which depends on it, has to build it itself. The terminal and screen-capture Done-whens are not evidenced (`ScreenCaptureIT` was skipped); the operator chose "merge, record the shortfall" at the lane's question. No new MAJOR defect.**

## Deliverable Fidelity vs Spec

| Deliverable | Lane | Verdict | Evidence |
|-------------|------|---------|----------|
| D1 — the lost commit | met | met | `ChatRevisionText.java:46` is `args.get("task_id") == null && !onStart`, byte-identical to the one-line change of `48c52c67` (read from the rescue branch); `ChatRevisionTextTest.nullTaskId` uses `Generators`; `heldLinesAreKeptInOrder` (`WorkChatDialogueTest.java:3064-3109`) blocks on `awaitWritingPrompt` through `VirtualScreenTerminal.awaitOutput` (wait/notify), with no `parkNanos`, `Thread.sleep` or `pump()` left; cherry-pick `21fbb057` keeps the original authorship, then `b943fa71` |
| D2 — the re-emitted notice | met | met | per-turn `NoticeProgress` (`WorkChatDialogue.java:116-125`, `progressFor :787`, `unprintedText :796`, `unprintedNarrative :807`, `foldNotice :818-831`); the early buffer is keyed by turn id (`earlyNotices :173`, `streamListener.notice :181-193`, `showEarlyNotices :357-370`); `reEmittedNoticePrintsOnlyNewLines` asserts TASK-4, phase execute, Q-009 and the fold each print once; red `5e86f96d`, fix `b9fe8cc4` |
| D3 — the stream and the dialogue agree | "met as written" | **partial, about 6 of 15 items** | taken (each a red-then-fix pair): L3-5 (`be96c0f9`, `ccf74fe8`), the chat-id filter on the immediate path (`d7957aa9`, `ea109d52`), L3-3 (`bbe9a993`, `1e7fca3f`), the older-page `IOException` (`c0aaffbc`, `57efb124`), one end rule (`8f56ef41`, `29623302`), L3-6 via D2; not taken and listed: L3-4, cursor control from the terminal, queued ends after the stream closes, PLAN-138 L3-2, L3-3, L3-4, L3-7, L3-8; **not taken and not listed: notices not flushed after a reserved line is handled** (`askMessageOrNew` recurses unchanged, `WorkChatDialogue.java:535-537`) |
| D4 — status lines, `o`, end texts, `h) chat`, dead API | not met as written | partial, 3 of 10 | fixed: L3-7 (`:530-534`, `namesStatusTarget :615-618`), L3-2 (`reset :142-143`), L3-10 (`showTurn` NOTICE → `showNotice`); not done: L3-1, L3-8, L3-11 routing, `h) chat` routing (`WorkActionsClient.java` untouched), the dead API, PLAN-138 L3-10; L3-15 "refuted" is supported in part: `ChatEndedEvent.java:137` refuses channel and device for every cause but the operator's, and `DecisionEnvelope` has no state field |
| D5 — the evidence PLAN-139's landing found missing | not met as written | partial | done: raw-output tests for delta, completed turn and notice; a real `TERM=dumb` (`contextWithCursorControl`); the fold-label guard; `Generators` in `ChatRevisionTextTest` and `ChatStreamFollowerTest`; not done: `openWithoutStatusLine`, the starter prefill, held lines offered at the prompt, the mock's `ordered` timing, the `ended_elsewhere` and decision end causes, `ChatKnowsIT` additions, `PLAN-138.txt` (`ChatKnowsIT.java`, `ScreenCaptureIT.java` and `PLAN-138.txt` are not in the diff), the cursor-control mutation (the lane says it changes nothing) |

The terminal and screen-capture Done-whens are not evidenced (the lane says so): `ScreenCaptureIT` was skipped in the integration run and `PLAN-138.txt` is untouched; the evidence is in-process `VirtualScreenTerminal` tests. The spec says an unavailable harness is a blocker, never a skip; the operator chose "Merge, record the shortfall" (landing §6 Q2).

`self-review:budget-exhausted` left undone (landing §4): F1's end-filter half on the queued path (`flushNotices :729-733` has no dialogue-level test for another chat's end; `endOfAnotherChatIsNotShown` covers only the immediate listener path), F2's `sendTurn` guard test (absent), and N3: round-1 tests and fixes share commits (`4449ec17`, `31b9f4ef`, `13c6be79`, `dc2b3b5c`, `7e37cbe4` carry fixes without a preceding red commit).

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. Lane `3` of `5`; leaf `2` of `5` (the one D3 overgrade).

### Layer 2 — Implemented
- Files: nine declared paths touched (`WorkChatDialogue`, `ChatStreamFollower`, `ChatRevisionText`, `StartPrompt`, three tests, `operator.{en,de}.properties`); undeclared `tui/VirtualScreenTerminal.java` (a +50 test helper, disclosed drift); declared but untouched: `ActionSupport`, `WorkActionsClient`, `ChatKnowsIT`, `ScreenCaptureIT`, `PLAN-138.txt`: exactly the unmet items.
- Tests: 14 `@Test` added, none removed (`ChatRevisionTextTest` 1, `ChatStreamFollowerTest` 3, `WorkChatDialogueTest` 10); five follower tests moved to the `ends()` API. Non-vacuity: all fail on a revert except `drainNoticesKeepsTheFirstEnd` (a regression guard: the old `drainNotices` already kept the first end) and `readerIsBuiltOnce` (non-deterministic: nothing proves the second thread reached the null check first; the lane reports it red at `be96c0f9`, so it fails in practice).
- Reachability: every new production method is reachable; `VirtualScreenTerminal.awaitOutput` is test-only. Untested production branches: the `sendTurn` end guard (`:439-443`), the `followActiveTurn` re-check (`:464-467`), the `endedWhileIdle` guards after `askProposal` and `askRejectOnly` (about `:1059`, `:1202`), `runSingleStep :386`.
- Catalogue: one key added, `operator.actions.chat.older_unreadable`, in both packs (`:539`); used at `WorkChatDialogue.java:689`; no orphan, no one-sided key.
- Generators: ids from `Generators`, `@EnableGeneratorController` on the classes; literals remain as typed lines (`"o ok"`, `"hi"`, `"new"`, `"y"`, `"q"`, `"older"`) and in the edited `heldLinesAreKeptInOrder` ("alpha/beta/gamma", "C-1"): a minor deviation from L3-13.

### Layer 3 — Correct
No new MAJOR defect (the area's MAJOR, PLAN-139 L3-M1, is fixed).
- L3-1 (minor, landing accuracy): D3's grade is overstated and one item is missing from a list claimed complete.
- L3-2 (minor, INFER, a microsecond window): `following` is false during `client.postTurn` (`WorkChatDialogue.java:472`) and true only at `ChatStreamFollower.java:355`; a `chat.ended` arriving in the window is consumed by `listener.ended` (`:660`, `WorkChatDialogue.java:196-206`), which sets `endedWhileIdle` and never queues it; `drainReplyEvents` (`:392-406`) then waits on `queue.take()` for an end that is gone.
- L3-3 (minor, INFER): on `new`, the old chat ends (`:952`) but `openChatId` changes only at `:954-961`; a `chat.ended` echo for the old chat is treated as the open chat's end, printing the cause, `reset`, then `control.chat.ended` again; a notice of the new chat arriving between `openChat` returning and `:961` is dropped by the `:188` filter. The test's `/chat/end` emits no event, so it is unevidenced.
- L3-4 (minor, open item with one new read): `statusTargets` (a `LinkedHashMap`, `:113`) is written under the monitor on the stream thread but read and written on the dialogue thread without it (`namesStatusTarget :617`, new in this PR; `openTarget`; `showDecisionStatus :1455`); `statusAbove` is shared the same way.
- L3-5 (minor, INFER): `listener.notice` holds the dialogue monitor (`:182`) and calls `showNoticeNow` → `showDecisionStatus` → `client.decision(id)` (`:1449`) and `holdsQuietly()` (`:1480`), which are HTTP calls, while `idleEnd()` (`:430`), `flushNotices` (`:722`) and the `confirmAndStartNew` block (`:954`) wait on the same monitor: a stall, not a deadlock; older pattern with more users.
- L3-6 (nit): two stacked Javadoc blocks at `ChatStreamFollower.java:271-281`; "in arrival order" over `ConcurrentHashMap.values()` (`:299`) has no order (harmless with one open chat).
- L3-7 (minor): `readerIsBuiltOnce` ordering is not forced; a second latch released by thread two on entering `reader()` would force it.
- L3-8 (minor): the untested production branches above.
- L3-9 (nit): the fold count stays at the first crossing while the turn grows (lane F7); `@SuppressWarnings("java:S8491")` on `takePendingEnded` (`ChatStreamFollower.java:282`) was operator-directed, so "0 open Sonar issues" includes a suppression; `awaitOutput` rescans the whole output per write (test helper); `noticeProgress` and `foldedNoticeLines` grow per turn id for the session.
- Java rules hold: no generic exception, no Mockito, `catch (IOException _)` only, no `System.out`, no new public type; `StartPrompt.reader()` is now synchronized and correct.
- Remaining case (PLAN-138 L3-2): `drainQueuedEvents` drops a non-notice `completed` (`keepNotice` → `completedNotice` returns null for a message turn). Not taken.

### Conformance to the Project's Own Rules
- The artefact trail (commit pairs, three review rounds with findings F1 to F12) is consistent with the claimed implementer, module-tester and code-reviewer use; `skills added: none` is true; the drift file is disclosed. Skill loading is not verifiable.
- Shell habits are self-reported: `test -f && echo`, shell `grep`/`sed`/`ls` reads, two pipelines, an inline `python3 <<EOF` edit of `ChatStreamFollower` (guard none, unenforced).
- The mailbox read: `inbox read --plan-id 225-…` refused as `invalid_target_plan` (a digit-leading id): reported, not fixed (the standing defect).
- Routing deviation: scoped builds ran in-process while the daemon was down; one `-Pcoverage` run hit the daemon bound (1787 s) and was re-run in-process; disclosed.
- Operator interaction: Q1 (Sonar S8491) was dismissed without a selection; the lane then acted on the free text "use SuppressWarnings". Q2: "Merge, record the shortfall".

## Declaration Currency

Staged specs naming a file this merge changed (informational; each re-grounded at emission):
- **PLAN-140 (cli-chat-places) is stale in several places:** "the plan and epic decision routes are PLAN-225's and are reused" is refuted (`WorkActionsClient.java` is untouched by #677; `chatRoutes :645-646` knows only plan and epic); "PLAN-225 changes `WorkActionsClient.java` and the packs" is true of the packs only (+1 key at `:539` in both); "depends on PLAN-225, which builds the routing and the repaired dialogue" is true of the repair only; "leaves the surface (now PLAN-225's): `ChatKnowsIT`, `ScreenCaptureIT`, `PLAN-138.txt`" is still owed and no spec owns it now; D1's "answered in the web app (iPad)" cannot be rendered (`ChatEndedEvent.java:137`); its `WorkChatDialogue` anchors (`:654-690` and the like), `chatReset` and `onNotice` are gone from the merged tree. The epic.md Open Defect "PLAN-139 residue changes owner to PLAN-225" is only partly true.
- PLAN-213 cites `WorkChatDialogue.java:1271`; it is `:1451` (`DecisionBlockWords.text` in `showDecisionStatus`); `DecisionEnvelope.java:180`'s default `"plan"` is still present.
- PLAN-44 and PLAN-48 (`operator.{en,de}.properties`): citations after `:539` shift +1 (225) and about `:750` shift −1 (228's removal of `delete_confirm`).
- PLAN-228 and PLAN-225's own specs cite pre-merge lines (historical).
- 31 other staged specs: checked and clean on declared paths; prose line citations are not searchable.

## Metrics and Anomalies

- `complete: false` on `total_tokens` and `plugin_version` (`unknown`; harness `opencode`, `deepseek-v4.1-flash/high`). `sonar_open_new_issues=0` is the lane's claim (SonarCloud SUCCESS; the count is not readable with `gh`).
- CodeRabbit reviewed the final head `01bd48a8` (18:24Z) and `792b5489`; the landing says its qualifying review is on `f82a7b96` (a benign understatement). Sourcery skipped (budget). Merged 2026-12-02T21:57:38Z; no commit after the enqueue found (the enqueue time is not verifiable).
- The PR body gives the L3-3 red job as `a9974a4e…` with in-process red `2d0fc8df…`, the landing `f6ddf468…`, and `2d0fc8df…` is also L3-5's red job in both: probably one run covering two tests (not verifiable). The PR body is stale on the per-head gate runs.
- Two flaky tests failed CI (`build (27)` at `97027f46`, `build (25)` at `1eee1fb8`), fixed by waiting on a condition (test fixes, not the production windows of L3-3).
- #677 and #683 merged cleanly in `main`: #683 changed `WorkActionsClient.java` only (`:257-262`), #677 never touched it; the packs do not overlap.

## Routing and Merge Behavior

Merged through the queue as #677 at `a2651439` with head `01bd48a8`; labels empty; 11 files, +1245 lines.

## Reconciliation Actions

- [x] queue `PLAN-225` → shipped, row stamped (`pr` 677, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the D3, D4 and D5 residue and the minors
- [x] inbox message archived, then `archive-plan`; the local branch `rescue/plan-139-48c52c67` is left for the operator to delete (`48c52c67`'s content is in `a2651439`; `-D` is forbidden)

## Follow-Ups

Operator's word needed (nothing staged):
1. A successor for the PLAN-225 remainder, or PLAN-140 absorbing the routing (PLAN-140's D1 and D3 need the plan, epic, entry and decision routes in `WorkActionsClient.chatRoutes` and `openEvents` anyway): D3 L3-4, the flush after a reserved line, cursor control from the terminal, queued ends after close, PLAN-138 L3-2, L3-3, L3-4, L3-7, L3-8; D4 L3-1, L3-8, L3-11 routing, `h) chat` routing, the dead API (`render`, the three-argument `chatTurn`), PLAN-138 L3-10, the L3-15 contract question; D5 `openWithoutStatusLine`, the starter prefill, held lines offered, the mock's `ordered` timing, `ended_elsewhere` and decision end causes, `ChatKnowsIT`, `PLAN-138.txt` through `ScreenCaptureIT`.
2. A contract question to the engine side: can `ANSWERED_ELSEWHERE` carry a device, and can the decision read carry a state (PLAN-140 D1 depends on it).
3. The missing tests: the `sendTurn` end guard, the proposal-prompt end guards, the queued-path end filter, and a deterministic ordering latch in `readerIsBuiltOnce`.
4. The local branch `rescue/plan-139-48c52c67` can go now (the merge holds `48c52c67`'s content, which the leaf confirmed); it was cherry-picked, so a safe `-d` will refuse and `-D` is forbidden: leave it, the operator deletes it.

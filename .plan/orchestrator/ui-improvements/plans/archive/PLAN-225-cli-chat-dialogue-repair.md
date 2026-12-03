# PLAN-225: The Terminal Chat's Repair: the Lost Commit, Re-Emitted Notices, the Stream and the Status Lines (PLAN-139 and PLAN-138 Residue)

epic: ui-improvements
workstream: WS-07

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-30 to split PLAN-140 in two: this repair, and PLAN-140 (`cli-chat-places`), which keeps only the places. Source: `plans/PLAN-140-cli-chat-places.md`, `## Amendment 2026-11-30 (the operator's answers to the open questions)` (questions 1 and 3) and `## Re-Grounding 2026-11-30 (at \`ae80c281\`)`, the proposed "PLAN-140 (this id): the chat dialogue's repair"; the residue lists are `landings/PLAN-139.md` (§ Layer 3, § Residue) and `landings/PLAN-138.md` (Layer 3). Grounded at `origin/main` `90f915ef`. `pm-operator`, `pm-api` and `pm-mock-runtime` are unchanged since `ae80c281` (`git diff --stat ae80c281 origin/main` over the three modules is empty).
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `90f915ef`.

## Objective

PLAN-139 (#624) landed with one MAJOR in the code (L3-M1), a fix commit that never reached `main` (`48c52c67`), and residue that the operator routed to PLAN-140 on 2026-11-29. PLAN-138 left its own residue there too. This plan repairs the terminal chat dialogue that PLAN-138 and PLAN-139 built, before any new place opens it (PLAN-140):
- it brings the lost commit onto `main` (deliverable 1);
- a notice turn the runtime re-emits under the same `turn_id` prints only its new lines (deliverable 2);
- the stream follower and the dialogue agree on the stream, the ends and the shared state (deliverable 3);
- status lines, `o`, the end texts, the `h) chat` under a queued revision and the dead API are right (deliverable 4);
- the tests PLAN-139's landing found vacuous or missing can fail (deliverable 5).

The view and row cases of the queued revision (origin, paused, unscheduled; removal on refusal and on lapse) are PLAN-140's, not this plan's.

## Deliverables

Read first:
- `landings/PLAN-139.md` (§ Layer 3, § Residue), `landings/PLAN-138.md` (Layer 3, L3-1 to L3-11);
- `doc/design/terminal-client/28-chat.adoc` (status lines, notices, `o`, ends);
- `doc/adr/002*` (tests never read `.adoc`).

1. **The lost commit `48c52c67` (PLAN-139 L3-9, L3-12)**
 - What:
   - Cherry-pick it from the local branch `rescue/plan-139-48c52c67`: `git cherry-pick 48c52c67`. The branch lives in the main clone; the lane's worktree shares its object store, so the commit is reachable without a fetch. Never push to `rescue/plan-139-48c52c67` and never delete it; the orchestrator removes it after this plan lands.
   - Its two changes: `ChatRevisionText` reads a null `task_id` as unscheduled instead of printing "applies after null" (`ChatRevisionText.java:46`, `!args.containsKey("task_id")`; plus its `ChatRevisionTextTest` case), and `heldLinesAreKeptInOrder` (`WorkChatDialogueTest.java:2493`) waits for the prompt's redraw before the next line instead of `parkNanos(150ms)`.
   - Its test hunks lie in the nested class `NoticesAndEndedCauses` (`WorkChatDialogueTest.java:2349`), which PLAN-220 edits. Simulated onto `90f915ef` it is clean (`git merge-tree --write-tree --merge-base=48c52c67^ origin/main 48c52c67` → tree `b54b7988`); run that simulation again at this plan's base. If the cherry-pick does not apply cleanly, re-apply its two changes by hand and say so in the PR.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Both changes are on the branch, and the `ChatRevisionTextTest` null-`task_id` case fails with the one-line fix at `ChatRevisionText.java:46` reverted. Run it once with the revert and record the failing run (evidence order: `mutation-after`).
   - `heldLinesAreKeptInOrder` and the helpers it calls contain no `parkNanos`, `Thread.sleep` or other wait that only passes time (evidence order: `none`).
2. **A re-emitted notice turn prints only its new lines (PLAN-139 L3-M1, MAJOR)**
 - What:
   - The runtime re-emits one notice turn under the same `turn_id` with all its lines so far (the mock: `pm-mock-runtime/.../ChatRegistry.java:612-633`; `state-catalogue.adoc` chat narrative). `showNoticeNow` (`WorkChatDialogue.java:665-690`, from `onNotice` `:654`) prints every emission in full, through the immediate path (`ChatStreamFollower.java:574-578`) and the queued one. Four emissions print TASK-1 four times, TASK-2 three times, and so on.
   - Keep what was printed per notice `turn_id`, and print only the lines not printed before. A re-emission that crosses the fold threshold (`> 3` lines, `:670`) folds as the design says once, not once per emission. The early-notice buffer (`earlyNotices`, `:157`, `:294-300`) follows the same rule.
   - The mock is not changed: it is the model of the runtime.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - A test feeds four re-emissions of one notice turn (one, two, three and four lines under one `turn_id`) and asserts, after a mark taken before each event, what each event adds to the output: TASK-1 is printed once, each later event adds only its new line, and the fold appears once. It fails on a revert of the fix (evidence order: `test-first`). `ChatKnowsIT.foldedNoticeAndChanges` reads the whole screen and is not this evidence.
3. **The stream and the dialogue agree (PLAN-139 L3-3, L3-4, L3-5, L3-6, the Continuation-2 items; PLAN-138 L3-2, L3-3, L3-4, L3-7, L3-8)**
 - What:
   - **First re-read PLAN-139 L3-3** ("a `chat.ended` at an idle prompt is queued until the operator types", `ChatStreamFollower.java:574`) at this plan's base. PLAN-220 may have closed it with the idle-notice fix. If it has, drop it and name PLAN-220's fix (commit and file:line) in the landing.
   - PLAN-139:
     - L3-4: the SSE thread and the dialogue thread share `statusTargets` (`LinkedHashMap`, `WorkChatDialogue.java:112`) and `statusAbove` (`:158`, set at `:673-688`, read at `:1355`) without one lock.
     - L3-5: `StartPrompt.reader()` (`StartPrompt.java:342-351`) is an unsynchronised lazy init that the SSE thread can race into building two `LineReader`s.
     - L3-6: early notices are merged into one list (`:658`), so two 2-line notices fold as one 4-line notice. Keep each notice its own.
   - The Continuation-2 items:
     - an `IOException` from `older` (`showOlderPage`, `:583-596`, `client.chatPage` `:588`) ends the chat instead of saying the page could not be read;
     - notices are not flushed after a reserved line is handled (`:449-450`);
     - cursor control is decided from `TERM` alone (`cursorControl`, `:692-695`); decide it as `28-chat.adoc` states it, from the terminal the prompt draws on;
     - the immediate notice path has no chat-id filter (`ChatStreamFollower.java:574-578`): a notice of another chat on the same stream prints;
     - `drainNotices` keeps the first end (`:253`), `drainQueuedEvents` the last (`:208-213`): one rule for both;
     - queued ends are skipped after the stream closes (re-locate; `:371` at #624).
   - PLAN-138 (lines stale since #624; re-locate at the outline):
     - L3-2: `drainQueuedEvents` (`ChatStreamFollower.java:194`, called at `WorkChatDialogue.java:388`) before a re-post can drop the `chat.turn.completed` of the de-duplicated turn, so the follow blocks;
     - L3-3: declining "Retry?" and retyping draws a new `client_turn_id` (the id is drawn at `:368`, the retry asked at `:378-379`);
     - L3-4: after a dropped stream the streamed lines stay and the whole reply prints again on one line;
     - L3-7: stopping the input thread relies on `terminal.raise(INT)` plus `interrupt()` (`ChatStreamFollower.java:351-353`);
     - L3-8: the untrusted quote can come out unbalanced when `untrusted` is first known at `completed` (`:753`).
   - An item already fixed at the base is dropped and named with its evidence. An item no deterministic test can force (L3-7 is the likely one) is not fixed blind: it is named in the landing with the reason.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Every item taken has a test that fails on a revert of its fix. The concurrency items (L3-4, L3-5) force the losing order with latches, not sleeps. Commit each red test before its fix (evidence order: `test-first`).
   - The landing lists every item of this deliverable as fixed (with its test), dropped as already fixed (with file:line, or PLAN-220's commit for L3-3), or not taken (with the reason) (evidence order: `none`).
4. **Status lines, `o`, end texts, `h) chat` and dead API (PLAN-139 L3-1, L3-2, L3-7, L3-8, L3-10, L3-11, L3-15; PLAN-139 1.4; PLAN-138 L3-10, L3-11)**
 - What:
   - PLAN-139:
     - L3-1: status lines are de-duplicated by the operator's turn id, not the reply's (`WorkChatDialogue.java:346-347`, `:405`), so `◆ Q-007` can print twice.
     - L3-2: `ChatLoopState.reset` (`:119-134`) clears every turn set but not `statusTargets` (`:112`), so after `new` `o` opens the old chat's Q-007.
     - L3-7: `o ok` counts as `o <id>` and the message is swallowed (`:515-519`).
     - L3-8: the target's exit code is discarded (`ActionSupport.java:418`, `commandLine.execute(argument)`), so a refused hand-off returns 0.
     - L3-10: notice turns in the transcript and in `older` print an empty `  replan  ` line (`showTurn`, `:1394-1409`).
     - L3-11: `chat.proposal` from another device is not routed (`ChatStreamFollower.java:67-68`, `ROUTED_EVENTS`), and the knows line is not reprinted on the polling path.
     - L3-15: `ANSWERED_ELSEWHERE` prints `decision.chat.answered` (`:746`) where the cause is answered elsewhere (`decision.chat.closed_elsewhere`, `decisions.en.properties`); `ENTRY_CLOSED` hard-codes `outcome: other` (`:749`); a decision's status line always says "open" (`:1268`). The tests pin the wrong texts: correct them with the code.
   - **`h) chat` under a queued revision opens the chat that proposed it** (PLAN-139 1.4). `ChatRevisionText` advertises `h) chat` when the revision's chat is open (`:50-52`), and that chat is `revision.subject()` (a decision for a decision's revision, `:57-66`). The row's `h` runs `WorkChatDialogue.run` on the plan (`WorkActionDialogue.java:342-343`). Route it to the revision's subject. `WorkActionsClient.chatRoutes` (`actions/WorkActionsClient.java:646-647`) maps plan and epic only: add the plan-decision and epic-decision routes (`ChatRoutes.planDecision`, `ChatRoutes.epicDecision`, `pm-api/.../chat/ChatRoutes.java:94-108`). The entry, workspace and machine decision subjects stay PLAN-140's.
   - PLAN-138:
     - L3-10: the overtaken check matches the refusal's `serverMessage` text (`:938-945`), the mock's convention. If the contract (pm-api's refusal type, the state catalogue) names a code or finding field for it, match on that. If it names none, do not invent one: name the contract gap in the landing and leave the match.
     - L3-11: dead or unsafe API: `WorkChatDialogue.render` (`:253`, tests only) and the three-argument `WorkActionsClient.chatTurn` (`:411-412`, a fresh UUID per call, no production caller) are removed with their test-only uses.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - For L3-1, L3-2, L3-7, L3-8, L3-10, L3-11 (routing) and L3-15, a test pins the behaviour or the text in English and German and fails on the current code. Commit each red test before its fix (evidence order: `test-first`).
   - A test drives `h` on a plan row whose queued revision came from a decision's open chat, and asserts the request goes to that decision's chat route, not the plan's. It fails on the current code (evidence order: `test-first`).
   - `git grep -n "static void render(\|chatTurn(String kind, String id, String message)" -- pm-operator/src/main` finds nothing (evidence order: `none`).
5. **The evidence PLAN-139's landing found missing (PLAN-138 L3-1 = PLAN-139 L3-14; PLAN-139 L3-13; § Residue 3 except the view and row cases)**
 - What:
   - **Raw output:** ESC, CSI and OSC sequences in a delta, a completed turn and a notice never reach `virtual.rawOutput()`. The escape test at `WorkChatDialogueTest.java:568` asserts on `screen`, which swallows every CSI, and has no OSC case.
   - `openWithoutStatusLine` (`:2043`) sends a message after `o` and can fail.
   - The starter test edits the prefill before sending.
   - A real `TERM=dumb` case: `env.put("TERM", "dumb")`, not `env.remove("TERM")` (`:2651`).
   - The mock in `ordered` timing.
   - `ended_elsewhere` and the decision end causes.
   - `ChatKnowsIT` (`transcript/ChatKnowsIT.java`): the status line and `o`; its `changes` case (`foldedNoticeAndChanges`, `:88`) asserts on the output after a mark, not on the whole screen.
   - The `s` capture in `pm-operator/src/test/resources/screen-captures/PLAN-138.txt`, run through `ScreenCaptureIT`.
   - Held lines asserted as offered at the prompt, not only as `Outcome.heldLines()`.
   - The fold-label guard: `changesPrintsTheFoldedLines` (`:2369`) fails when the fold label is missing.
   - **`Generators`** (L3-13): every test this plan adds or edits in `WorkChatDialogueTest`, `ChatStreamFollowerTest` and `ChatRevisionTextTest` draws its input from `Generators` with `@EnableGeneratorController`; the expected catalogue text stays literal.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java:junit-integration, pm-dev-java-cui:cui-testing
 - Done when:
   - The raw-output test fails with `OutputSafety.stripControlSequences` removed from the delta path, and again from the notice path. Run each mutation once and record it (evidence order: `mutation-after`).
   - `openWithoutStatusLine`, the `TERM=dumb` case, the fold-label guard and the held-lines-offered case each fail with the production line they name mutated (the status line printed, cursor control forced on, the fold label dropped, the held lines not offered). Run each once and record it (evidence order: `mutation-after`).
   - `ChatKnowsIT` and the `PLAN-138.txt` set pass with `-Pintegration-tests`, and `ChatKnowsIT`'s `changes` case fails when the folded lines are not printed by `changes` (evidence order: `mutation-after`).

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-api,pm-operator verify -am`;
- `./mvnw -pl pm-operator verify -Pintegration-tests -am` (`ChatKnowsIT`, `ChatDialogueIT`, the screen captures);
- `./mvnw -pl pm-api,pm-operator verify -Pcoverage -am` (minimum 80 %);
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- PLAN-220 has landed before this plan starts; if `noticeWithoutCursorControl` is red at the head, stop and report.
- **Ports of this plan:** mock web port `22250`, app port `22251` (`AGENTS.md` § Ports), if any run needs them. An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** The change is in the terminal client and its tests. The terminal check runs through the screen capture harness (`ScreenCaptureIT`, `doc/design/terminal-client/27-tui-testing.adoc#screen-captures`).
- Never run `pm-operator` in the agent's own shell: the operator gate refuses a coding agent by design (`PM-SEC-3`) and is never worked around.
- If the harness is not available, or cannot type into the chat, the terminal Done-when is NOT met. That is a blocker reported to the operator, never a skip.
- **No new dependency or plugin.** Code standards of `CLAUDE.md`: Java 25, no generic `Exception`, JUnit 5 only, no Mockito, input from `Generators` with `@EnableGeneratorController`, the expected catalogue text literal. Every new or changed operator text goes through `MessageCatalogue` into both packs, and `LiteralTextGuardTest` stays green. No timer wait that only passes time: wait on a latch, an awaited condition or a bounded poll of the condition the code produces. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file, and no design `#texts` section gains a table row.
- **Keep the change minimal:**
- Only the items named in the deliverables. Each has a source landing; quote it in the commit that carries it.
- Not taken here, even where the code is adjacent: the decision's chat, the start chat, the menus, the `ChatDialogue` deletion, the pm-api orphans, `role_unqualified`, the view and row cases of the queued revision (all PLAN-140's); the 13 restated key rows of `22-texts-actions.adoc` (the design session's); PLAN-138 L3-12 and L3-13.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved; a bot reply that says it is not marking a finding as addressed keeps that finding open until it is answered;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **The size:** about 16 files. Above 100 files or 20k lines, stop and ask the operator for a split before pushing (the review bots refuse larger pull requests).
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`: PLAN-139's `48c52c67` was lost that way). A change needed after that takes the pull request out of the queue first.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch; `rescue/plan-139-48c52c67` is cherry-picked from, never pushed to or deleted.
- **The landing message** states every claim with line numbers re-read at the merged tree, and is written into the ledger worktree's inbox, never into the main checkout's (lesson `2026-11-29-22-002`).

## Claim Labels

- OBSERVED: `48c52c67` is not on `origin/main` and is pinned as the local branch `rescue/plan-139-48c52c67` ("fix(cli-chat): treat a null task id as unscheduled, wait for line consumption in the held-lines test"; `ChatRevisionText.java` 1 line, `ChatRevisionTextTest.java` +17, `WorkChatDialogueTest.java` +39/−7) — read at `git log -1 rescue/plan-139-48c52c67`, `git show --stat 48c52c67`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: On local branch rescue/plan-139-48c52c67 (not on origin/main, ls branch -r --contains empty): ChatRevisionText.java 1/1, ChatRevisionTextTest +17, WorkChatDialogueTest numstat +33/-6 (cited +39/-7; 39 lines changed).
- OBSERVED: the cherry-pick onto `90f915ef` is clean — read at `git merge-tree --write-tree --merge-base=48c52c67^ origin/main 48c52c67` (tree `b54b7988`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git merge-tree --write-tree --merge-base=48c52c67^ main 48c52c67 reports no conflicts, tree 55876a24 at current main 46c6977d (was b54b7988 at the older head).
- OBSERVED: the null-`task_id` bug is on `main` — read at `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java:46`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: main ChatRevisionText.java:46 var unscheduled = !args.containsKey(task_id) && !onStart; the rescue commit changes it to args.get(task_id) == null, so the null bug is on main.
- OBSERVED: a notice is printed in full on every emission — read at `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java:654-690`, `ChatStreamFollower.java:574-578`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkChatDialogue.showNoticeNow :665-690 prints every call's rendered lines with no dedupe; ChatStreamFollower.java:577 noticePrinter.accept(completed.lines()) on every completed event.
- OBSERVED: `reset` does not clear `statusTargets` — read at `WorkChatDialogue.java:112`, `:119-134`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: statusTargets declared WorkChatDialogue.java:112; reset(ChatResource) :119-134 clears the id sets but not statusTargets (nor lastStatusTarget).
- OBSERVED: the hand-off's exit code is discarded — read at `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java:418`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ActionSupport.java:418 commandLine.execute(argument) inside runInProcess; the int exit code is discarded.
- OBSERVED: the end causes print the texts PLAN-139 L3-15 names — read at `WorkChatDialogue.java:746-749`, `:1268`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: showEndedCause WorkChatDialogue.java:745-749 prints control.chat.carried, decision.chat.answered, control.chat.subject_ended, control.chat.entry_closed (cited 746-749); :1268 is now showDecisionStatus. What L3-15 names is not checkable.
- OBSERVED: `chat.proposal` is not a routed event — read at `ChatStreamFollower.java:67-68`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ChatStreamFollower.java:67-68 ROUTED_EVENTS = started, progress, delta, completed, ended; no chat.proposal.
- OBSERVED: `h` on a row opens the row's own chat and `chatRoutes` maps plan and epic only, while the revision line advertises the chat of its subject — read at `WorkActionDialogue.java:342-343`, `actions/WorkActionsClient.java:646-647`, `ChatRevisionText.java:50-66`; the decision route builders exist at `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java:94-130`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkActionDialogue.chat() :342-343 opens WorkChatDialogue.run(kind,id); WorkActionsClient.chatRoutes :646-647 maps epic else plan only; ChatRevisionText.java:50-66 advertises chat/origin of subject; ChatRoutes.java:94-130 decision builders exist.
- OBSERVED: the dead API — read at `WorkChatDialogue.java:253` (`render`), `actions/WorkActionsClient.java:411-412` (`chatTurn` with a fresh UUID)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkChatDialogue.render :253 and WorkActionsClient.chatTurn(kind,id,message) :411-412 (UUID.randomUUID) have no production callers; only tests (ControlDialoguesTest:492,500, WorkChatDialogueTest:1618).
- OBSERVED: the escape test asserts on `screen`, and the dumb-terminal case removes `TERM` — read at `WorkChatDialogueTest.java:568`, `:2651`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkChatDialogueTest.java:568 assertFalse(screen.contains escape) on screen; contextWithCursorControl :2651 env.remove(TERM) for the dumb-terminal case.
- HYPOTHESIS: PLAN-139 L3-3 shares PLAN-220's cause and is closed by its fix — confirm or refute at the start of deliverable 3
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: HYPOTHESIS comparing PLAN-139 L3-3 with PLAN-220's cause; needs both plans' text and the PLAN-220 branch fix, not settled by reading HEAD source.
- HYPOTHESIS: PLAN-138 L3-3, L3-4, L3-7 and L3-8 still exist at moved lines (`#624` rewrote both files) — confirm or refute in deliverable 3; a refuted item is dropped and reported
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: HYPOTHESIS that PLAN-138 L3-3/L3-4/L3-7/L3-8 still exist at moved lines; the items' content is not in the claim, so no source reading can settle it.
- HYPOTHESIS: the contract names no code or finding field for the overtaken refusal (PLAN-138 L3-10) — confirm or refute in deliverable 4 before changing the match
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Contract of the accept 409 body is the daemon's. HEAD matches serverMessage equal to chat.finding.changed_since (WorkChatDialogue.java:73,938); ChatProposal has a finding field (:49,69) for refused proposals, a different thing.
- Verify-first clause: before each deliverable re-read the named files at the then-current head (PLAN-220 edits `WorkChatDialogueTest` and may edit `ChatStreamFollower` and `WorkChatDialogue`). A refuted claim re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural verify-first clause, not a source claim.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ChatStreamFollowerTest.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ChatRevisionTextTest.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatKnowsIT.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-138.txt` — present at `90f915ef`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`, `operator.de.properties` — present at `90f915ef`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java` — present at `90f915ef`; changes for the `h) chat` routing of deliverable 4 if the row's `h` is not routed in `WorkActionsClient` alone
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ActionSupportTest.java` — present at `90f915ef`; changes for PLAN-139 L3-8
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.en.properties`, `decisions.de.properties` — present at `90f915ef`; change only if a corrected end text of L3-15 has no key yet

## Dropped at Grounding

- "The act line's hold mark" (PLAN-139 Continuation 2): contradicted by the design (`28-chat.adoc:46`, `landings/PLAN-139.md` 1.1).
- PLAN-138 L3-5, L3-6, L3-9: fixed by #624 (`landings/PLAN-139.md`, Closes).
- PLAN-134 D-new-1, the D5 scenarios, M1 and the D-R134 items: shipped by PLAN-194 (#589); the ended-work chat: #612 (PLAN-140 `## Re-Grounding 2026-11-30`).

## Dependencies and Sequencing

- **Depends on:** PLAN-220 (`cli-chat-notice-test-stable`, launched): it edits `WorkChatDialogueTest`'s `NoticesAndEndedCauses` and may edit `ChatStreamFollower`/`WorkChatDialogue`; strict order, this plan starts on the `main` it landed on. PLAN-139 (#624) and PLAN-138 landed.
- **Unblocks:** PLAN-140 (`cli-chat-places`), which follows this plan.
- **Overlaps (all below the five-code-file bar):**
  - PLAN-140 (staged, after this plan): `actions/WorkActionsClient.java`, `operator.{en,de}.properties`, and `WorkActionDialogue.java` if this plan touches it;
  - PLAN-224 (staged): `actions/WorkActionsClient.java`, `operator.{en,de}.properties`;
  - PLAN-44 (staged): `ActionSupport.java`, `operator.{en,de}.properties`, and `WorkActionDialogue.java` if touched;
  - PLAN-213 (staged): none (it reads `WorkChatDialogue.java:1271` and does not change it).

  Whichever merges second merges `main`.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-225-cli-chat-dialogue-repair.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

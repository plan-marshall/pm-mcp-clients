# PLAN-220: The Idle-Notice Tests of the Chat Pass on Every Run (main's CI red)

epic: ui-improvements
workstream: WS-07

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's word ("1 and emit it. We will hold back the other plans until this did land"), on question 12 and the Open Defect "`main` CI red at `WorkChatDialogueTest.noticeWithoutCursorControl`" (epic.md, recorded 2026-11-30). Grounded at `origin/main` `934a3e12`; `pm-operator` is unchanged since `788039b6`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `934a3e12`. Every other plan of the epic is held until this one has landed: it is the first merge after it.

## Objective

`main`'s CI fails on one test of `pm-operator`, so a merge group can fail for every pull request:
- `WorkChatDialogueTest$NoticesAndEndedCauses.noticeWithoutCursorControl` ("without cursor control the notice prints between the lines at the next prompt", `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java:2374-2379`) failed at 5.13 s, 1 of 3001 tests:
  - the push build of `788039b6`, run 46336665156, attempt 1 (`build / sonar-build`);
  - the same run, attempt 2;
  - #646's merge group, run 46374803518 (`build (27)`).
- #644's own merge group (run 46335456944) passed on the same tree, so the failure depends on timing. #644 changed nothing in this path (one `equals` order at `:2149`, one reindent at `ChatStreamFollower.java:131`). The test came with PLAN-139 (#624).
- The mechanics, as read:
  - `runIdleNotice` (`:2385-…`) serves `/events`, which sends one `chat.turn.completed` notice and counts down `eventsSent`; `/chat` waits up to 5 s on that latch (`:2397-2402`) before answering.
  - The test then polls `seenNotice` (`:2578-2581`, an en dash on the screen or in the output) for up to 5 s (`:2418-2421`), types `q` and joins the runner for 5 s.
  - Without cursor control the follower does not print a notice at once (`immediateNotices` false, `ChatStreamFollower.java:574`); it is printed "at the next prompt".
  - 5.13 s is the 5 s deadline plus the join: the notice never reached the screen or the output.
- The two sibling cases share `runIdleNotice`: `noticeFoldsAboveThreeLines` (`:2357-2368`) and `changesPrintsTheFoldedLines` (`:2370-2372`), both with cursor control.

The cause is not known. It may be in the test (a race between the stream, the first prompt and the deadline) or in the code (a notice queued for "the next prompt" that an idle prompt never flushes; compare PLAN-139 L3-3, "a `chat.ended` at an idle prompt is queued until the operator types", `landings/PLAN-139.md`). This plan finds it and fixes it, so the three cases pass on every run.

## Deliverables

1. **Name the cause**
 - What:
 - Reproduce the failure locally before changing anything:
   - run the nested class many times (for example `./mvnw -pl pm-operator verify -am -Dtest='WorkChatDialogueTest$NoticesAndEndedCauses' -Dsurefire.failIfNoSpecifiedTests=false` in a loop, or under parallel load like the full build's);
   - keep the log of the first red run.
 - Read the path from the stream's notice to the printed line without cursor control: `ChatStreamFollower` (`:111`, `:142`, `:574`, the queued-notice drain), `WorkChatDialogue` (where the prompt prints queued notices) and the test's `runIdleNotice`.
 - Name the cause with file and line: the race, which side loses it, and why the CI host loses it more often.
 - If it cannot be reproduced after a fair attempt, say so with the loop count and the load used, and name the most likely cause by reading. Deliverable 2 then fixes that cause and explains why.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when: the landing report names the cause with file:line and cites the log of a red local run (or the loop count and load of the failed attempt to reproduce) (evidence order: `none`).
2. **Fix the cause, not the deadline**
 - What:
 - **If the cause is in the code** (a notice queued for the next prompt is not printed at an idle prompt, or is lost): fix it so a notice that arrives without cursor control is printed at the next prompt as the test's name says, including the first prompt after the chat opens. The fix is in `ChatStreamFollower` / `WorkChatDialogue` only.
 - **If the cause is in the test:** the test waits on the condition the code produces (the notice's arrival at the follower, or the prompt's redraw), not on a fixed 5 s window racing the output. It still asserts what it asserts today: the notice text `TASK-4 done` without cursor control.
 - Never:
   - `@Disabled`, a retry annotation, a surefire rerun setting, or an assumption that skips the test;
   - weakening an assertion;
   - only raising the 5 s values. A longer bound is acceptable only beside a fix of the race, and only if deliverable 1 shows that the work takes that long on the CI host.
 - The two sibling cases get the same treatment if they share the race.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - A code fix: a test that forces the losing order (for example the notice arriving before or right after the first prompt, made deterministic with latches, not sleeps) fails on a revert of the fix (evidence order: `test-first`).
 - A test fix: the corrected test fails when the production line it names (the print of a queued notice at the prompt) is removed (evidence order: `mutation-after`).
 - Either way, the three cases of `NoticesAndEndedCauses` that use `runIdleNotice` pass in at least 50 consecutive local runs under the same load that reproduced the failure; the landing cites the log (evidence order: `none`).
3. **Green on CI, on more than one run**
 - What:
 - The pull request's `build (25)`, `build (27)` and `sonar-build` are green, and its merge group is green.
 - Before the merge, re-run the pull request's Maven Build once more (`gh run rerun <id>`), so the test has passed on at least two CI runs of the head.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:junit-core
 - Done when: the landing message names the two green CI runs of the head and the green merge-group run (evidence order: `none`).

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-operator verify -am`;
- `./mvnw -pl pm-operator verify -Pcoverage -am` (minimum 80 %);
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22200`, app port `22201` (`AGENTS.md` § Ports), if any run needs them. An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** The change is in the terminal client and its tests.
- **No new dependency or plugin.** Code standards of `CLAUDE.md`: Java 25, no generic `Exception`, JUnit 5 only, no Mockito, input from `Generators` with `@EnableGeneratorController`, the expected catalogue text literal. No timer wait that only passes time: wait on a latch, an awaited condition or a bounded poll of the condition the code produces. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
- The idle-notice path and its tests only.
- PLAN-139 L3-M1 (re-emitted notice turns printed again), the lost commit `48c52c67` (the null `task_id` text and the held-lines test) and the rest of PLAN-139's residue belong to PLAN-140. Do not take them, even where the code is adjacent. If the fix here touches the same lines, say so in the PR.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved; a bot reply that says it is not marking a finding as addressed keeps that finding open until it is answered;
- one CodeRabbit review on some head;
- build and Sonar green, on two CI runs of the head (deliverable 3).
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`: PLAN-139's `48c52c67` was lost that way). A change needed after that takes the pull request out of the queue first.
- **Other plans:** none runs beside this one (the operator, 2026-11-30). Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree, and is written into the ledger worktree's inbox, never into the main checkout's (lesson `2026-11-29-22-002`).

## Claim Labels

- OBSERVED: the failing test and its helper — read at `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java:2374-2379` (`noticeWithoutCursorControl`), `:2385-2431` (`runIdleNotice`), `:2397-2402` (the `/chat` latch wait), `:2418-2421` (the 5 s deadline loop), `:2578-2581` (`seenNotice`)
  - verdict: corroborated | checked_at: e09eb107cc76adaa9ddcd7f2238cf2f590d9f72b | by: ui-improvements/analyze | rescoped: n/a | evidence: WorkChatDialogueTest.java:2374-2379 noticeWithoutCursorControl and helper runIdleNotice at e09eb107 (three-layer read, re-read)
- OBSERVED: the failure — CI runs 46336665156 (attempts 1 and 2) and 46374803518, each `noticeWithoutCursorControl -- Time elapsed: 5.13 s <<< FAILURE!`, `Tests run: 3001, Failures: 1`
- OBSERVED: one green run on the same tree — merge-group run 46335456944 of #644
- OBSERVED: without cursor control a notice is not printed at once — read at `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java:574` (`immediateNotices && EVENT_COMPLETED.equals(name) && !following`), the flag at `:111`, `:142`
  - verdict: corroborated | checked_at: e09eb107cc76adaa9ddcd7f2238cf2f590d9f72b | by: ui-improvements/analyze | rescoped: n/a | evidence: ChatStreamFollower.java:574 no immediate print without cursor control; flag :111, :142; event queued via enqueue
- OBSERVED: #644 did not change this path — `git diff dc751661 788039b6 -- pm-operator/`: `WorkChatDialogueTest.java:2149` (an `equals` order) and `ChatStreamFollower.java:131` (a reindent)
- HYPOTHESIS: the notice arrives while no prompt is pending, is queued for "the next prompt", and the first prompt has already been drawn, so it is printed only after the operator types (the shape of PLAN-139 L3-3) — confirm or refute in deliverable 1
  - verdict: corroborated | checked_at: e09eb107cc76adaa9ddcd7f2238cf2f590d9f72b | by: ui-improvements/analyze | rescoped: n/a | evidence: WorkChatDialogue.java:325 the only flushNotices, before the blocking prompt read :336; re-read by the orchestrator
- HYPOTHESIS: the race is in the test alone (the deadline starts before the dialogue has opened its stream) — confirm or refute in deliverable 1
  - verdict: contradicted | checked_at: e09eb107cc76adaa9ddcd7f2238cf2f590d9f72b | by: ui-improvements/analyze | rescoped: no | evidence: mechanism is not the deadline start: once the one flush is missed no longer wait helps, nothing flushes until the operator types (WorkChatDialogue.java:325,336); plan shipped, spec archived with the landing

## Expected Surface

- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java` — present at `934a3e12`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java` — present at `934a3e12`; changes only if the cause is in the code
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` — present at `934a3e12`; changes only if the cause is in the code

## Dependencies and Sequencing

- **Depends on:** nothing. `main` at `934a3e12`.
- **Holds:** every other plan of the epic (the operator, 2026-11-30). PLAN-202, 203, 205 and 208 are re-emitted after this one lands.
- **Overlaps:** PLAN-140 (staged, not yet re-grounded) also edits `WorkChatDialogue`, `ChatStreamFollower` and `WorkChatDialogueTest`; it is re-grounded after this landing.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-220-cli-chat-notice-test-stable.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

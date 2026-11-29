# PLAN-139: Terminal Chat: What the Role Knows, Status Lines, the Subject's Notices (D5 Terminal Chat, Part 2)

epic: ui-improvements
workstream: WS-07

> Staged plan spec, one shippable unit of work, ready for hand-off on the `runbook` lane. Drafted 2026-11-10 from the AGREED D5
> documents. SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

D5 gave the terminal the same awareness as the web chat: a line under the head says what the role knows, an empty chat offers numbered
starters, older turns are read a page at a time, what has acts of its own is shown as a status line with `o) open it` (the chat carries
out no act but its own proposal), an act the role names is printed as its command and never run, the subject's narrative arrives as
`–` lines while the chat stays, and a plan's queued revision is told in the plan view. This plan builds that on the dialogue of
PLAN-138 and the mock of PLAN-134. The decision, review, decomposition and start places are PLAN-140.

## Deliverables

Specification: `doc/design/terminal-client/28-chat.adoc` (the whole part); `doc/design/terminal-client/19-actions.adoc` § `#chat-context`;
`doc/design/shared/work-actions.adoc` § `#chat-knows`, `#chat-acts`, `#chat-narrative`; `doc/design/shared/plan-view.adoc` § `#chat-revision`;
`doc/design/terminal-client/04-console.adoc` § `#line-editor`; `doc/design/terminal-client/22-texts-actions.adoc`.

1. **What the role knows, the starters, older turns, the reserved lines**
 - What:
   - Print `replan knows: the description, 17 tasks, phase execute, version 7 · as of 10:42` (`control.chat.knows`, `control.chat.knows.*`) under the head
     from the chat's `context`; reprint it above a reply when what it names changed, with its new time.
   - An empty chat prints `control.chat.empty` and the scope's starters numbered (`control.chat.starter.<scope>`); a first line that is only the number of a starter
     puts its text into the line editor, where it can be changed, and sends nothing; once the chat has a turn a number is a message.
   - A chat with turns prints its newest page (50 turns); `older` (German `älter`, `operator.actions.chat.older_command`) as the whole first line prints the page before
     above the prompt until `This is the beginning of the chat.` (`operator.actions.chat.no_older`).
   - Reserved first lines, compared as typed: `q`, `new`/`neu`, `older`/`älter`, `changes`/`änderungen`, `o`, `o <id>`; every other line, one that only begins with such a word
     included, is a message; to send a reserved word, type it with a space before it (sent without that space).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Tests assert the knows line at open and after a changed turn, the starter prefill, `older` to the beginning, and that `older now` and ` changes` are messages while
     `older` and `changes` are not; each fails on a revert (evidence order: `test-first`).
2. **Status lines and `o`**
 - What:
   - Where a reply or a notice names a decision, a hold, the plan's queued revision or an act the role names, a status line follows it with the target's mark, id and
     state in the words of its view, kept current while the chat is open, never offering the target's acts: `◆ Q-007 · open · blocks the plan   o) open it`.
   - `o` as the whole first line opens the target of the last status line printed (also one printed by `older` or `changes`), `o <id>` another, and says
     `operator.actions.chat.nothing_to_open` where none was printed; it leaves the chat, which stays as after an empty line, and opens the decision's answer dialogue,
     a hold's dialogue, the plan view (queued revision), or the view of the subject that owns the act; `h) chat` there or `plan chat` returns to the chat.
   - An act the role names is printed with its command and never run: `pause` `plan pause <plan_id>`, `start` `plan start <plan_id>`, `cancel`, `abandon`, `settings`
     `config <aspect> --plan <plan_id>` with `<aspect>` as a placeholder, `next_plan` `epic next <epic_id>`, `auto`, `decompose`, `archive`, `cancel_epic` `epic cancel <epic_id>`; the
     command carries no argument the reference does not name.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - A test per target kind asserts the status line, that no act of the target is offered, that `o` leaves the chat without ending it and opens the right dialogue, `o` with no
     line printed, and that no printed command carries an argument the reference lacks (evidence order: `test-first`).
3. **What happened meanwhile**
 - What:
   - While the chat is open it follows its subject's stream (the plan's, the epic's, the entry's, the scope of a decision, the workspace's for ended work, which has no notices),
     so a turn, a proposal or the end from another device arrives as in the web app.
   - A notice line starts with `–`, muted, with its time (`control.chat.line.*`), printed above the prompt and never inside a reply being printed (lines that arrive while a reply is
     printed wait until it ends); a line that names a decision or a hold is followed by its status line.
   - More than three lines of one notice turn fold into `5 changes to fix-relay · changes shows them` (`operator.actions.chat.lines_folded`); `changes` prints them. Without cursor
     control (`TERM=dumb`, a screen reader) the lines are printed between lines, at the next prompt, as every notice of the console.
   - A chat ended from another device or by the subject prints the notice of its cause (`chat.ended.ended_by`) and returns to the prompt.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:java-security, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Tests with the mock in `ordered` timing assert a notice never lands inside a printed reply, the fold at 3 and 4 lines, `changes`, the `TERM=dumb` form, and each ended cause
     (evidence order: `test-first`).
4. **The queued revision in the plan view and the overview**
 - What:
   - The plan view (`PlanViewLevel`, `PlanViewFormatting`) and the overview row say `Revision from the chat queued · applies after TASK-4` (`control.chat.revision_queued`; a paused plan
     `applies when fix-relay starts again`) with `h) chat` on that chat's subject where `chat_open` is true, or `from an earlier chat` / `from the chat of Q-007` (`control.chat.revision_origin`)
     without a way where it is not; the version line says `version 8 · from the chat` (`control.chat.from_chat`) after it is applied; the line goes when it is refused or lapses.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Tests assert each case in en and de on the plan view and the overview row, and the removal on each exit (evidence order: `test-first`).
5. **Texts and evidence**
 - What:
   - The keys of `28-chat.adoc` § `#texts` in `operator.*.properties` (en and de), the narrative lines through `control.chat.line.*` of PLAN-132; a PTY test `ChatKnowsIT` (knows line, starter, `older`,
     a status line and `o`, a folded notice, `changes`) and screen captures in `en` and `de` saved as `pm-operator/src/test/resources/screen-captures/PLAN-139.txt`.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java:junit-integration, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - `ChatKnowsIT` passes with `-Pintegration-tests` and asserts the screen (evidence order: `test-first`).

## Standing Constraints

- Build and test through Maven only (`CLAUDE.md`). `./mvnw -pl pm-api,pm-mock-runtime,pm-operator verify` and `… -Pintegration-tests` pass at the head, and so does `-Ppre-commit` with every rewrite committed.
- No new dependency or plugin. Test input data from `Generators` with `@EnableGeneratorController`; expected catalogue text literal; every new text en and de; never catch or throw generic `Exception`/`RuntimeException`;
  package-private over public; no `System.out`/`System.err` except where a CLI writes its own output; no shims. Output safety: control sequences removed from every runtime or model string.
- Terminal check through the screen capture harness (`27-tui-testing.adoc`), saved as `pm-operator/src/test/resources/screen-captures/PLAN-139.txt`, in `en` and `de`.
- Ports: mock web port 21390 (`20000 + 10 × 139`), app port 21391 (`AGENTS.md` § Ports); never stop or reuse a process this worktree did not start.
- Write-set discipline: the main checkout is never edited; only the session's own worktree and branch.
- The merge rule: merge only when every thread has a reply and is resolved, every review body is answered and some head has had one CodeRabbit review; counts stated from `ci pr comments`; merge on the
  operator's word only; commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project
  `plan-marshall_pm-mcp-clients`), every open issue fixed in a commit of THIS pull request. State `sonar_open_new_issues=N` in the
  landing message. A dismissal needs the operator's word.
- If CodeRabbit refuses on quota, stop and ask the operator: a lane's standing review authorization never replaces the one
  CodeRabbit review (PLAN-36 merged unreviewed; epic.md Open Defects).

## Claim Labels

- OBSERVED: `PlanViewLevel`, `PlanViewFormatting`, `OverviewFormatting` exist in `planview/` and `overview/` and are edited by PLAN-123 (running) — read at `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`, `.../overview/OverviewFormatting.java`; the PLAN-123 surface in `queue-view.md`
  - verdict: corroborated | checked_at: 3dea04b2419b7f1f164a7694f4b9aa445965e710 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanViewLevel, PlanViewFormatting, OverviewFormatting, ProjectWorkLevel exist; PLAN-123 shipped (3dea04b2)
- OBSERVED: the terminal has no chat that follows a stream and no `o`, `older` or `changes` — read at `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` § `execute`
  - verdict: corroborated | checked_at: 3dea04b2419b7f1f164a7694f4b9aa445965e710 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkChatDialogue has no stream-following chat and no o/older/changes (3dea04b2)
- OBSERVED: events are pushed above the prompt by the console with `LineReader.printAbove` — read at `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:652,788`
  - verdict: corroborated | checked_at: 3dea04b2419b7f1f164a7694f4b9aa445965e710 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PmConsole.java:746,888 (3dea04b2)
- HYPOTHESIS: a dialogue can print a `–` line above its prompt through the same `LineReader` it asks with, without `PmConsole` — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java` § `reader()` (verify-at-outline)
  - verdict: corroborated | checked_at: 3dea04b2419b7f1f164a7694f4b9aa445965e710 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartPrompt.java:268 reader() returns the dialogue's LineReader; 04-console.adoc:322-331 (3dea04b2)
- HYPOTHESIS: the plan view and the overview row get `queued_revision` from the resources PLAN-132 extends, so no new route is read — confirm/refute at `pm-api/src/main/java/de/planmarshall/api/overview/ActivePlanSummary.java` after PLAN-132 (verify-at-outline)
  - verdict: corroborated | checked_at: 3dea04b2419b7f1f164a7694f4b9aa445965e710 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ActivePlanSummary.java:45-46,66,175-196; ProcessTree.java:45-46,65; QueuedRevision.java:34; pm-operator does not read it yet (3dea04b2)
- HYPOTHESIS: pre-filling a line editor buffer for a starter is possible with `LineReader.readLine(prompt, null, buffer)` — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java` § `read` (verify-at-outline)
  - verdict: unverifiable | checked_at: 3dea04b2419b7f1f164a7694f4b9aa445965e710 | by: ui-improvements/cleanup | rescoped: n/a | evidence: JLine 4.5.0 API (pm-operator/pom.xml:16) not settleable by reading the tree (3dea04b2)
- Verify-first clause: re-read the files above at the then-current HEAD (PLAN-123, 44 and 50 touch `planview/` and `overview/`); PLAN-138 and PLAN-134 must have landed.
  - verdict: unverifiable | checked_at: 3dea04b2419b7f1f164a7694f4b9aa445965e710 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural; PLAN-138 not landed (3dea04b2)

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewFormattingTest.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewFormattingTest.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatKnowsIT.java` — absent at `1cc0e10e`; created by this plan
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-139.txt` — absent; created by this plan
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties` — present at `1cc0e10e`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties` — present at `1cc0e10e`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties` — present at `1cc0e10e`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties` — present at `1cc0e10e`
- OBSERVED: `doc/design/terminal-client/22-texts-actions.adoc` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatDialogue.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java` — present at HEAD aa0ca871 (re-grounding 2026-11-27, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java` — present at HEAD aa0ca871 (re-grounding 2026-11-27, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java` — present at HEAD aa0ca871 (re-grounding 2026-11-27, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/ProjectWorkLevelTest.java` — present at HEAD aa0ca871 (re-grounding 2026-11-27, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java` — present at 36764765 (re-grounding 2026-11-28, created by PLAN-138)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatDialogueIT.java` — present at 36764765 (re-grounding 2026-11-28; only if its scenarios are reused)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/VirtualScreenTerminal.java` — present at 36764765 (re-grounding 2026-11-28; read only, use `rawOutput()`)
- OBSERVED: `doc/design/terminal-client/28-chat.adoc` — present at 36764765 (re-grounding 2026-11-28, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java` — present at 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-138.txt` — present at 33aed802 (amendment 2026-11-28)
- OBSERVED: `doc/design/terminal-client/27-tui-testing.adoc` — present at 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatScripts.java` — present at 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java` — present at 601072bd (continuation 2026-11-29: `o` from a view-opened chat)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorActions.java` — present at 601072bd (continuation 2026-11-29)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java` — present at 601072bd (continuation 2026-11-29)

## Dependencies and Sequencing

- Depends on: `PLAN-138`, `PLAN-134`.
- Overlaps with:
  - `PLAN-123` (running): `planview/*`, `overview/*`, `operator.*.properties`.
  - `PLAN-44`, `PLAN-50` (staged): `planview/` and `overview/` directories; this plan follows them.
  - `PLAN-84` (running): `PmConsole.java` (only if the notices need it).
  - `PLAN-79` (staged): rewrites every operator test.
- Adjacent to: `AnswerCommand` and `ReviewDialogue` (PLAN-140), the web's own status cards (PLAN-136).

## Re-Grounding at Restart

Re-read every named file at the then-current HEAD; settle the HYPOTHESES; re-run `corpus surfaces`; list which of PLAN-123, 44, 50 landed.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; PLAN-138 has not landed, so the verify-first precondition is unmet.
- **D3**: the cause key `chat.ended.ended_by` exists nowhere; the cause texts are `control.chat.ended_elsewhere`, `subject_ended`, `entry_closed` (`control.en.properties:289-292`).
- **D5**: the shared knows/starter/folded/revision texts exist (`control.en.properties:243-333`); only six `operator.actions.chat.*` keys are new (`older_command`, `no_older`, `changes_command`, `lines_folded`, `nothing_to_open`, `open_hint`, `22-texts-actions.adoc:224-244`).
- **D1**: the knows line prints a phase name; `phase.name.*` has six values and no `sanity-check` — depend on the seven-phase package or test with a generic phase.
- **Dependency cycle**: it needs PLAN-140's D-R134 mock fixtures while PLAN-140 follows it. Cut D-R134 into its own package ahead of PLAN-139 (PLAN-140 allows the split); until then drive events through `/mock/broadcast`.
- Overlaps the off-track/over_size removal package (`PlanViewFormatting`, `PlanViewFormattingTest:145`). Merge rule as PLAN-138.


## Split 2026-11-25

On the operator's word of 2026-11-25 ("split as proposed"), after the cleanup of 2026-11-25. **This section binds over the body and the earlier amendments where they differ.**

- **Depends on PLAN-194** `mock-chat-fixtures-and-residue` (the narrative and knows fixtures, split out of PLAN-140's D-R134); until it lands, drive the events through `/mock/broadcast`. The PLAN-140 dependency for the fixtures is gone.

## Re-Grounding 2026-11-27 (at `aa0ca871`)

Re-grounded read-only by a sub-agent at `aa0ca871`, after #589 (PLAN-194), #591 (PLAN-197), #587 and #594. **This section binds over the body and the earlier amendments where they differ.**

- **Gate: PLAN-138 has NOT landed.** Its row is `staged`. On main, `ActionSupport.java:388` still prints `--message` as JSON, and `WorkChatDialogue.java:160` still ends the chat on an empty line. D1–D3 and D5 are blocked until it lands. PLAN-134 (#428) and PLAN-194 (#589) are met. **Not emittable.**
- **Proposed split (the operator's word pending):** D4 could become its own small package now. It needs no PLAN-138 file and no dialogue. D1–D3 and D5 would stay here.
- **D1: keep.**
  - Where the knows line comes from:
    - `context` is on `ChatResource` (`:49`) and on each role turn's `chat.turn.started` (`ChatTurnStartedEvent.java:52`).
    - Reprint the line from the turn's context, or re-read `context` after the turn.
  - `older` reads `ChatRoutes.page(before)` (`:152`) through a new `WorkActionsClient` call.
  - `StartPrompt.read` trims every answer (`:251`). The chat must read its first line untrimmed, or the space-before-a-reserved-word rule cannot hold.
  - Phase names: still six, no `sanity-check`. Test with a generic phase.
- **D2: keep, rescoped.**
  - The blocks words come from `DecisionBlockWords.text` (`DecisionBlockWords.java:54`, `decisions.en.properties:4-9`). `nothing` reads "blocks nothing" and `task` reads "blocks one task; the plan goes on". The words never default to "blocks the plan" (PLAN-197).
  - `o` leaves the chat through PLAN-138's leave (`operator.actions.chat.left`).
  - The decision answer's and the hold's `h) chat` belong to PLAN-140. Here the way back to the chat is `plan chat`.
  - There is no `decision.state.*` key for the status line's state word. Name it at outline.
- **D3: keep.**
  - Each ended cause maps to an existing key (mapping per `web-app/chat.adoc:109`):
    - operator: `control.chat.ended`, or `ended_elsewhere` from another device;
    - proposal carried: `control.chat.carried`;
    - answered elsewhere: `decision.chat.closed_elsewhere`;
    - subject ended: `control.chat.subject_ended`, or for a decision `decision.chat.answered` / `decision.chat.withdrawn`;
    - entry closed: `control.chat.entry_closed`.
  - The keys are at `control.en.properties:253,298-301` and `decisions.en.properties:90-92`. The body's `chat.ended.ended_by` key does not exist.
  - "Never inside a reply being printed" needs PLAN-138's streamed reply.
- **D4: keep; candidate for the split.**
  - The plan view reads `ProcessTree.queuedRevision` (`PlanViewLevel.java:91`), and the overview row reads `ActivePlanSummary.queuedRevision`.
  - Also cover `control.chat.revision_queued_unscheduled` (`:310`, new).
  - **Drop "version 8 · from the chat".** The terminal plan view has no version line, and no wire field names a version caused by the chat. Open point for the design.
- **D5: keep.**
  - SEVEN new operator keys, en and de: the six of `22-texts-actions.adoc:224-244` plus `operator.actions.key.open` (`:402`), which no catalogue has.
- **Fixtures:**
  - What `ChatKnowsIT` can take from the scenarios:
    - `running-work.json` C-0006 `storage-v2`: the full knows line and a 3-line notice;
    - C-0001 and C-0005: open revision proposals.
  - Do not use C-0006's `pr_merged #198` line (PLAN-194 L3-1).
  - These still go through `/mock/broadcast` in `ORDERED` timing:
    - starters, since no chat is empty;
    - the fold, since no notice has more than 3 lines;
    - the decision status line after a notice;
    - `older` pages, since no chat has more than 50 turns.
- **Hypothesis settled:** JLine 4.5.0 has `readLine(String, Character, String)`. The prefill needs the prompt passed to `readLine`; today `askInline` prints it to `out` (`StartPrompt.java:206-211`). How it behaves in a PTY is still for the outline.
- **Surface:**
  - Added: `actions/WorkActionsClient.java`, `WorkChatDialogueTest.java`, `planview/PlanViewLevelTest.java`, `overview/ProjectWorkLevelTest.java`.
  - Only if used: `PmConsole.java` and the two scenarios.
  - Likely untouched: `plan_view.*.properties`, `22-texts-actions.adoc`.

## Re-Grounding 2026-11-28 (at `36764765`)

Re-read by a read-only sub-agent after #612 (PLAN-138) and #611 (PLAN-198, ADR 002). Emitted on the operator's word of 2026-11-28 ("analyze, land and emit"). **This section binds over the body and every earlier section where they differ.**

- **Gate open:**
  - PLAN-138 landed (#612, `36764765`). PLAN-134 (#428) and PLAN-194 (#589) are met.
  - The `aa0ca871` gate bullet is stale. `ActionSupport.chat` (`:382-387`) only runs `WorkChatDialogue.run`. An empty first line, `q`/`v` and `Ctrl+D` leave (`WorkChatDialogue.java:303-310`, `chat.left` `:151-155`).
  - No code file is shared with PLAN-62, 200 or 136 (all running).
- **Claim 1 contradicted:** the dialogue follows the subject's stream.
  - `ChatStreamFollower` is opened before `openChat` (`WorkChatDialogue.java:200-201`).
  - It routes only `chat.turn.{started,progress,delta,completed}` and `chat.ended` (`ChatStreamFollower.java:57-63`), and only while a reply is followed (`followReply` `:149-175`).
  - Events at the idle `you ›` prompt are queued and dropped by `drainQueuedEvents` (`:139-147`, called at `WorkChatDialogue.java:259-260`).
  - D3 extends this class; do not add a second reader.
- **D1:**
  - Prefill is settled. `StartPrompt.askInline(…, prefill)` (`:221-228`) calls `readLine("", null, (Character) null, prefill)` (`:272`). PLAN-138's held line uses it (`WorkChatDialogue.java:230-231,240`); the starter reuses it.
  - Reserved words: `read` still trims (`StartPrompt.java:274`), and `isNewCommand` trims and uses `equalsIgnoreCase` (`WorkChatDialogue.java:307-311,331-334`). "Compared as typed" and "a leading space sends it" need an untrimmed first line. Change `q` and `new` along with `older`, `changes` and `o`.
  - Knows line: `showHead` (`:666-682`) prints none, and `context` is read only for the version (`:591-597`). Reprint it from `ChatTurnStartedEvent.context` (`:52`) in `ChatStreamFollower.onStarted` (`:283-304`).
  - `older`: `ChatRoutes.page` (`:152`) plus a new `WorkActionsClient` call.
  - Phases: still six `phase.name.*` (`common.en.properties:421-426`).
- **D2:** `o` leaves through `StartPrompt.StartLeftException`, which prints `chat.left` (`WorkChatDialogue.java:151-155`). Add `o` and `o <id>` to the reserved first lines beside `q` and `new`.
- **D3:**
  - Notices at the idle prompt need `printAbove` while `askInline` reads. Its prompt is printed to `out`, not passed to `readLine` (`StartPrompt.java:221-228`). Pass it, or the redraw loses `you ›`.
  - Hold notices while `followReply` prints (`ReplyRenderState` `:511-624`).
  - **Ended (folds PLAN-138 L3-5):** today a `chat.ended` during a reply ends the dialogue silently with exit 0 (`ChatStreamFollower.java:359-370` → `WorkChatDialogue.java:247-249`). Replace this with the cause notice (the keys of the `aa0ca871` D3) and a return to the prompt, with a test that fails on a revert.
- **D4 corrected:**
  - No `pm-operator` code reads the queued revision: `git grep -i queuedrevision pm-operator/src` is empty, and `PlanViewLevel.java:91` is the `tree` field.
  - The wire is `ProcessTree.java:65` and `ActivePlanSummary.java:66`. The keys are `control.chat.revision_queued` and `_unscheduled` (`control.en.properties:309-310`).
  - `planview/` and `overview/` are unchanged since `aa0ca871`. "version 8 · from the chat" stays dropped.
- **D5:**
  - The seven keys are still absent from `operator.*.properties`. Their design rows are at `22-texts-actions.adoc:276-296` and `:462` (`key.open`).
  - **ADR 002** (`doc/adr/002-tests-read-no-documentation.adoc`): no test reads `28-chat.adoc` or `22-texts-actions.adoc`, and expected texts stay literal in the tests.
  - The escape test asserts on `virtual.rawOutput()`, never on `screen()`, because `AnsiScreen` consumes every CSI.
- **Folded from PLAN-138 (same files):**
  - L3-1: PLAN-138's own escape test (`WorkChatDialogueTest:484,533`) moves to `rawOutput()` and gains an OSC case.
  - L3-5: folded into D3 above.
  - L3-4 is optional: reprint nothing twice after a dropped stream (`WorkChatDialogue.java:268-270,684-694`).
- **Split:** the reason for the proposed D4 split, running while PLAN-138 was unlanded, is gone. The spec has 5 deliverables, within the limit, so it is emitted unsplit.

## Amendment 2026-11-28 (the stopped PLAN-138 run's ideas)

Folded on the operator's word of 2026-11-28 ("1: yes"). The source is the stopped duplicate `/plan-marshall` run of PLAN-138 (`landings/PLAN-138.md` § The duplicate run).
- It may be read for reference, never merged. It is the git bundle `/Users/oliver/git/pm-mcp-clients/.plan/temp/plan-138-dup/branch.bundle`, branch `feature/plan-138-cli-chat-dialogue`, based on `6932a4dd`.
- Implement against `main`'s classes. B's code predates #612 and does not fit them.
- **This section binds over the body and every earlier section where they differ.**
- The plan keeps 5 deliverables.

**D3 gains two items. Both are layer-3 findings of the PLAN-138 landing.**
- **The no-proposal notice is phase-aware (PLAN-138 L3-6).**
  - Today `reportNoProposalOnce` (`WorkChatDialogue.java:396-403`) prints `operator.actions.chat.no_proposal` whenever the chat holds no proposal, whatever the phase. In `execute` and `finalize`, and in ended or epic chats, that text is wrong.
  - Say it once, and only on a plan chat whose phase (`chat.knows.phase`, the knows line of D1) comes before the revision window, that is outside `execute` and `finalize`. Elsewhere print nothing.
  - B did this at its `WorkChatDialogue.java:693-718`. If `28-chat.adoc` names the phase rule differently, the design wins. Say so in the PR.
- **Every line typed while the role writes is kept (PLAN-138 L3-9).**
  - Today only the first non-blank line is held: `session.heldFirstLine.compareAndSet(null, line)` (`ChatStreamFollower.java:260-261`). Later lines are dropped without notice.
  - Keep each line in typed order, and offer them after the reply as the held line is offered today (`WorkChatDialogue.java:230-231,240`).
  - B did this at its `:337-357`.
- **Done-when added to D3:**
  - A `WorkChatDialogueTest` case per phase asserts the notice in a phase before the window, and its absence in `execute`, `finalize`, an ended chat and an epic chat.
  - A case types three lines during a reply and asserts all three are offered, in order.
  - Each fails on a revert (evidence order: `test-first`).

**D5 gains realistic-timing captures.**
- `ScreenCaptureIT` gains a `timing=realistic` column and a "keys after the broadcast" column, so a capture can show a reply while it is being written. Document both in `doc/design/terminal-client/27-tui-testing.adoc`, beside the existing columns. B's version is at its `ScreenCaptureIT` (+67 lines) and its `27-tui-testing.adoc:204-237`.
- With these, PLAN-138's `s` prompt capture in `PLAN-138.txt` shows a reply being written and really presses `s`. PLAN-139's own captures use the columns where a notice or status line arrives during a reply.
- **Done-when added to D5:** the `s` capture shows a reply being written and the stop after `s`, in `en` and `de` (evidence order: `none`; the captures are the evidence).

**Not folded:**
- B's escape test: D5 already moves PLAN-138's test to `rawOutput()`.
- B's silent `chat.ended`: D3 already fixes it.
- B's mock step identifiers in `ChatScripts.java`: optional. Take them only if a German capture would otherwise carry English, and name them in the PR.

**Surface added:**
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`
- `pm-operator/src/test/resources/screen-captures/PLAN-138.txt`
- `doc/design/terminal-client/27-tui-testing.adoc`
- Only if taken: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatScripts.java`

## Continuation 2026-11-29 (the first run stopped before the pull request)

The first run (2026-11-29, harness `opencode`, model `deepseek-v4.1-flash/high`; inbox
`rb-139-cli-chat-knows-and-status-001.md`) stopped with the self-review blockers open. It opened no pull request.
- The branch is `feature/139-cli-chat-knows-and-status` at `88c1801e`, base `8cb7aa72`. It has 7 commits, 18 files,
  +1989/−43.
- A read-only sub-agent of the orchestrator verified the branch on 2026-11-29. Nothing was built.
- **It merges cleanly with `main` at `601072bd`** (`git merge-tree` exit 0).
- It touches no `PmConsole.java` (PLAN-201) and no `pm-web-app` file (PLAN-136, 200).

**Where to start.**
- Check out the existing branch and keep its commits.
- Merge `origin/main` (no force-push).
- Close every item below before the pull request. Each of them binds as a Done-when of the deliverable it names.
- Commit `46422fb4` is labelled "style", but it removed a test and an assertion. Name it in the PR body as a defect of
  the first run, and restore what it removed.

**Done on the branch (keep):**
- D1:
  - the knows line at open and its reprint (`WorkChatDialogue.java:1097-1138`);
  - the starters printed (`:494-518`);
  - `older`/`älter` with `WorkActionsClient.chatPage` (`:530-540`);
  - the untrimmed first line (`StartPrompt.java:240-324`).
- D2: the status lines for decision, hold, act and queued revision with `o) open it` (`:1155-1262`), and
  `ActionSupport.openTarget` (`:397-425`).
- D3:
  - notices kept out of a reply (`ChatStreamFollower.java:463-471`);
  - the fold above 3 lines and `changes`;
  - the ended cause (`:655-669`);
  - the phase-aware no-proposal rule (`:768-784`);
  - the held lines (`:638-644`).
- D4: `ChatRevisionText` (en/de, open, paused, origin), the plan-view row and the overview detail.
- D5: the design keys in en and de, and `ChatKnowsIT` for the knows line, the starters and `older`.

**Open: the defects on the branch.**
1. **MAJOR.** `ActionSupport.runInProcess` builds `new CommandLine(new PlanCommand(context))` without the `PmOperator`
   factory (`ActionSupport.java:421`). The subcommands have no no-arg constructor, so `o` on a queued revision, a plan
   act or an epic act very likely throws `InitializationException`.
   - Fix it.
   - Add a test that drives `o` through the real hand-off for every kind (D2).
2. **MAJOR.** `o` with no status line prints `nothing_to_open` and then still leaves the chat (`:443-446`).
   `openWithoutStatusLine` must assert that the chat stays open.
3. **MAJOR.** `OPEN_ID` matches any line that starts with `"o "` (`:468`), so a message like "o well, …" is swallowed
   and the chat is left. Accept only a single id token, from the status targets.
4. `o` is lost for a chat opened from a view: `WorkActionDialogue.java:343`, `ReviewDialogue.java:108` and
   `OperatorActions.java:102` call `run()`, which drops `openRequest`.
5. `startersActive` is never cleared (`:106`, `:497`). After the first turn a typed number is a message.
6. **The starter pre-fill works in JLine 4.5.0.** `readLine(prompt, mask, buffer)` writes the buffer before the first
   redraw, and accept-line returns it; main's `heldLineOfferedAsNextFirstLine` proves the path. The failing assertion
   lacked the empty line that sends:
   - use input `"1\n\n\n"`;
   - restore the send assertion;
   - drop `edited.isBlank() ? starter : edited` (`:400`);
   - pass the rendered `you ›` as the `readLine` prompt instead of `out.print` (`StartPrompt.java:255-256`), so a
     redraw keeps the prompt.
7. The output is unsanitised:
   - knows item arguments (`:1116`);
   - revision `applies` arguments such as `task_id` (`ChatRevisionText.java:37`, `WorkChatDialogue.java:929`);
   - `channel` and `device` (`:661-662`);
   - the role name in the head (`:1079`).
   Sanitise each one, and test each one with an ESC/CSI/OSC sequence on `rawOutput()`. This also closes the
   folded PLAN-138 L3-1.
8. `noticePrinter` is never called, so `onNotice`/`earlyNotices` are dead and an idle notice waits for the next line.
   Wire it so a notice prints above the prompt while the operator sits at it (`printAbove`). `following` is written
   but never read.
9. `ChatDialogueIT:75-83`: restore the four ordered anchors after "replan answers". They are now presence-only.
10. Test gaps:
    - D1: `changes` not being a message.
    - D2: no act of the target offered, `o <id>`, an epic act, no command argument beyond the reference.
    - D3: the mock in `ordered` timing instead of `FakeRuntimeServer`, a real `TERM=dumb` form, `ended_elsewhere`
      (device and channel), the decision causes, the held-lines test (restored).
    - D4: the origin and paused cases on the view and the row, and the removal on refusal and on lapse.
11. D4: `control.chat.revision_queued_unscheduled` is unused. Every `applies` key other than `on_start` is formatted
    as `after_task`, and its `task_id` is missing.
12. D5:
    - the 14 terminal keys (`status.*`, `act.*`, `label`) belong in `22-texts-actions.adoc`;
    - `ChatKnowsIT` must also cover the status line with `o`, the fold and `changes`;
    - `screen-captures/PLAN-139.txt`;
    - the `ScreenCaptureIT` `timing=realistic` and "keys after the broadcast" columns, with `27-tui-testing.adoc`.
13. Minors:
    - `chat.left` prints twice after a successful `o` (`:1146`, `runDetailed:223`);
    - a decision's status is always "open" (`status.answered` unused);
    - an act's status line uses the hold mark and offers no `o`;
    - `ANSWERED_ELSEWHERE` must use `decision.chat.closed_elsewhere`;
    - `ENTRY_CLOSED`'s outcome is hard-coded `"other"`;
    - the knows reprint compares `as_of`;
    - `changes` with no notices prints nothing;
    - a folded notice skips its status lines;
    - `knowsSignature` is dead;
    - `starterPrefill` trims;
    - verify that the plan view binds the key `ChatRevisionText` advertises.

`MessageCatalogueTest` and `PmOperatorTest` hold pre-commit rewrites only. They may stay; name them in the PR.

## Continuation 2026-11-29 (2): the CI hang, then merge

The second run (inbox `rb-139-cli-chat-knows-and-status-003.md`) opened PR #624 (head `ed0be274`). Every review thread is resolved, but the PR cannot merge: `build (25)`, `build (27)` and `sonar-build` are cancelled at the 45-minute job timeout on all 5 runs. **This section binds over every earlier section.**

**The cause is a hanging test, not a slow suite.** A read-only analysis by a sub-agent of the orchestrator, verified by the orchestrator at `ed0be274`:
- Every cancelled log stops at `[INFO] Running status lines and o (D2)`. For run 46285492139 that is 17:09:59/17:12:43, then silence until the cancel at 17:47:39.
- `main` and the other PRs build in 10–23 minutes.
- `WorkChatDialogueTest.StatusLinesAndOpen.planViewHandsOffThroughTheCommandFactory` (`WorkChatDialogueTest.java:2053-2076`, added in `86e3950a`) calls `ActionSupport.open(context, …, OpenTarget("plan", "fix-relay", null))`.
  - Its class-level `context` is interactive, on a 160-column xterm `VirtualScreenTerminal`, with no machine config, so the full-screen plan view starts.
  - The view waits for a key forever: nothing is typed, there is no `endOfInput()` and no timeout.
- The local green at `1853b6f0` predates this test.
- Raising the CI timeout does not help. The schema of `read-project-config` says not to raise it to cover a hang.

**Deliverable of this run (the only blocker):**
- Make `planViewHandsOffThroughTheCommandFactory` end. Either give it a non-interactive context, so `PlanCommand` prints its scrollback containing `fix-relay`, or type the leave key and call `virtual.endOfInput()` before the call.
- Keep its assertion that the hand-off goes through the command factory.
- Add `@Timeout` to the nested class `StatusLinesAndOpen`, so a future hang fails in seconds.
- Done when:
  - `./mvnw -pl pm-operator verify` passes locally in normal time;
  - CI's `build (25)`, `build (27)` and `sonar-build` complete green;
  - `sonar_open_new_issues=0` is read at the head (the first analysis of this branch).

**Also before the merge (cheap, evidence only):**
- Restore the test `heldLinesAreKeptInOrder` that `46422fb4` deleted under a "style" subject (D3 clause "held lines in order"). Make it pass at the head.
- Correct the PR body: it says `MessageCatalogueTest`/`PmOperatorTest` carry pre-commit rewrites, which are no longer in the diff.

**Not in this run; routed as residue after the merge** (epic.md Open Defects, "PLAN-139 residue"; proposed owner PLAN-140):
- `ANSWERED_ELSEWHERE` prints `decision.chat.answered` instead of `closed_elsewhere` (`WorkChatDialogue.java:737`).
- The decision's state never updates (`:1259`).
- An act's status line uses the hold mark and no `o)` hint (`:1305`).
- The notice path runs status reads on the SSE thread without the dialogue's lock (`:645-680`, `ChatStreamFollower.java:556`).
- Notices of another chat are not filtered on the immediate path.
- An `older` `IOException` ends the chat (`:579`).
- After a reserved line, notices are not flushed (`:441`).
- Cursor control is decided by `TERM` only (`:683`).
- `ENTRY_CLOSED` hard-codes `outcome: other` (`:740`).
- D1–D5 evidence gaps: `changes` not shown to be no message; status-line and `o` cases in `ChatKnowsIT`; a `TERM=dumb` case; `ended_elsewhere` with device/channel; origin and paused cases on the view and the row; the `s` capture.

The merge rule is unchanged: one CodeRabbit review on some head, every thread resolved, build and Sonar green. The deliverables are reported as written. Items that stay open go into the landing message as residue, never as met.

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-139-cli-chat-knows-and-status.md
```

## Write-Boundary

The session touches only its own repository source and tests and creates NO file under `.plan/orchestrator/` other than its
own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

## PLAN-134 Landing Residue (Amendment 2026-11-14)

PLAN-134 landed (#428, `7adb56c2`):
- The re-grounding verdict ":111-116 unverifiable" is now **corroborated**. `queued_revision` is on the plan and on
  `ActivePlanSummary`.
- Known mock bug: `plan.paused` (state `pausing`) is narrated as `paused`. Fix routed to PLAN-140 D-R134.
- The scenario files carry no narrative yet; PLAN-140 D-R134 adds it. Until then, the PTY test drives events
  through `/mock/broadcast`.

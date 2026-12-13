# PLAN-140: Terminal Chat in Its Places: Decision, Review, Decomposition, Start (D4/D5 Terminal Chat, Part 3)

epic: ui-improvements
workstream: WS-07

> Staged plan spec, one shippable unit of work, ready for hand-off on the `runbook` lane. Drafted 2026-11-10 from the AGREED D4 and D5
> documents. SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE; NOT emitted: it waits on the operator's Q1-Q4 (below), now with the reviewer's recommendations. PLAN-225 landed (#677) WITHOUT the routing this plan builds on: `WorkActionsClient.chatRoutes` (`:645-646`) still knows plan and epic only, although `ChatRoutes` has had the five decision builders since #409 (`:94-130`).
> - Recommended answers: Q1 (scoped or unscoped decision-chat addressing; `DecisionEnvelope.java:68-69` carries `plan` and `project` only): plan and project-setup (workspace) decisions now, epic and entry when the contract names the id (the same answer settles PLAN-137 D3). Q2 (the machine decision chat; the runtime spec refuses it `:296`, the mock serves it `ChatRegistry:2321,2387`): offer none, leave the mock. Q3 ("answered elsewhere" cannot carry a device, `ChatEndedEvent.java:137`): print `decision.chat.closed_elsewhere_no_device` (`decisions.en:94`) and change the "(iPad)" example in `14-transcripts-decisions.adoc`. Q4: absorb PLAN-225's routing as D0 (one writer of `WorkActionsClient`); the rest of PLAN-225's residue (L3-1, L3-8, PLAN-138 L3-x, `ChatKnowsIT`, `PLAN-138.txt`) is NOT taken (it would double the size). New Q5: split D3 (the start chat) out as a ready first plan.
> - D0 first: the routing (`chatRoutes` gains entry, plan-decision, epic-decision, entry-decision, workspace-decision). D1 decision chat stays gated on Q1-Q3 (`AnswerCommand` has no "chat"; `operator.decision.chat_wait` is absent). D2 review and decomposition chats: out (no address). D3 start chat: open (`ChatDialogue:37,61`, `StartDialogue:861`; seven pm-api orphans; the mock has no "unqualified" refusal), independent of Q1-Q3, needs only the entry routing. D4 menus: the first half is DONE (`ActionMenusTest:57-75,104-120,239-245`, `OperatorActions.chatAboutEnded` #612): keep only the queued-revision cases (paused, unscheduled, origin, removal on refusal or lapse). D5: `26-cleanup.adoc:50` still says "frees 1.8 GB"; `ScreenCaptureIT` was skipped by PLAN-225, a harness that cannot type blocks the terminal check.
> - Sequencing: never beside PLAN-219 (5 shared files); PLAN-44 shares 4-5 (`AnswerCommand`, `ActionMenus`, `ActionSupport`, `operator.*`). Stale: "PLAN-225 builds the routing"; the PLAN-224 and PLAN-228 overlaps are gone. If Q1 is answered by adding ids to `DecisionEnvelope.java`, that file is in the running PLAN-213's surface.

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): Q1 plan and project-setup (workspace) decisions now, epic and entry when the contract names the id (the same answer settles PLAN-137 D3); Q2 offer no machine decision chat, leave the mock; Q3 print `decision.chat.closed_elsewhere_no_device` and change the "(iPad)" example in `14-transcripts-decisions.adoc`; Q4 absorb PLAN-225's routing as D0, and (the same day, walk 7) the chat-dialogue residue of PLAN-225 and the PLAN-138 L3 items too, so the outline splits this plan past six deliverables; Q5 D3 (the start chat) is split out as the ready FIRST part. If Q1 adds ids to `DecisionEnvelope.java`, that file is in the running PLAN-213's surface: after 213 has merged.

> **Operator decision 2026-12-03** (handle-open walk, the operator chose to fold): the chat-dialogue residue of PLAN-225 (D3, D4, D5 parts: notices not flushed after a reserved line, the latent minors) and the PLAN-138 L3 items are FOLDED IN (PLAN-225's own routing is D0). With D0 and the residue this plan passes the six-deliverable guard: the outline splits it into two staged parts, D3 (the start chat) as the ready first part (Q5). Item L3-2 of the idle-notice entry is answered by a fact: the design says notices print at the next prompt without cursor control (`28-chat.adoc:78`); add one design sentence about leaving the chat, no code. Sources: the PLAN-225 and PLAN-138 entries in `epic.md`.

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Landing note 2026-12-04:** PLAN-207 (#710) landed: its `WorkControlPanel`/`control.spec.js` overlap is closed and the anchors (`:291`, `:325`) moved.

> **Landing note 2026-12-04:** PLAN-214 (#715 `bbbe0b4f`) landed: "PLAN-163 D0 (staged) corrects the `fix-relay` fixture" (`:431-432`) is stale (`landings/PLAN-163.md` exists) and `fix-relay`'s `change` is now 16/340/27/2, a cut list of 12 plus 4: any fixture of item 1 that names a `change` for it must match or the load is refused as "more than one size of change"; `MockRuntimeEngine.java:1062` still holds.

> **Handle-open note 2026-12-05** (handle-open, orchestrator, threshold 70 set by the operator: "handle-open. auto-decide at 70%+ confidence"; see `epic.md` Decisions 2026-12-05): Q1-Q4 are already decided (the operator's "do it all as proposed" of 2026-12-03, the Operator decision above); the line "it waits on the operator's Q1-Q4" in the cleanup note is stale. What holds it is a free slot and "never beside PLAN-219" (5 shared files) and the split at six deliverables. Re-ground at emit.

> **Operator decision 2026-12-06** (handle-open, the operator: "1" on decision (f), proposal 1 of 4; binds over the body, the Re-Scoped section of 2026-11-30 and every earlier note where they differ): (f1) the ordering of 2026-12-03 stands, as TWO plans: the first is D3, the start's chat (`ChatDialogue` replaced by the shared dialogue, the seven pm-api orphans deleted, the poll interrupt), ready first (Q5); the second is D0 (the routing PLAN-225 did not build), D1, D4, D5 and the folded PLAN-225 and PLAN-138 residue. (f2) Q3 is REPLACED: the dialogue prints the existing `decision.chat.answered` (`WorkChatDialogue.java:889`) and the "(iPad)" example of `14-transcripts-decisions.adoc:258` is changed; `decision.chat.closed_elsewhere_no_device` is not built. (f3) The `role_unqualified` item leaves this plan (D3 keeps `start.chat.role_unqualified` as it is); the missing refusal code is a contract request to the owner of `ApiErrorCode`, filed on the operator's word. The split into two queue rows, the spec files of the two parts and the emit are the operator's word; this plan is NOT staged as two yet and is NOT emitted.

> **Re-grounding 2026-12-06 (read-only, at `main` `89d3df45`; NOT an emit: the plan is held for the operator, see the three questions below).** Verdicts stamped (claims 0 to 7 corroborated, 8 unverifiable; `by: ui-improvements/reground`). Facts that bind over the body once the plan is emitted:
>
> - **PLAN-225 (#677) landed WITHOUT the routing** this spec says it builds: `WorkActionsClient.chatRoutes` is still plan and epic only (`WorkActionsClient.java:645-646`; #677 did not touch the file). So "the plan and epic decision routes are PLAN-225's and are reused" is wrong: the plan builds the plan-, epic-, entry- and workspace-decision routes in `chatRoutes` and carries scope and question id through the client methods (about ten take `(kind, id)`).
> - **Two orderings in one spec.** The Re-Scoped section of 2026-11-30 (single plan of four deliverables D1, D3, D4, D5; the PLAN-225 and PLAN-138 residue moved to PLAN-225) is OLDER than the Cleanup, Operator decisions of 2026-12-03 and Handle-open of 2026-12-05 notes at the top of the body, which fold the PLAN-225 and PLAN-138 residue back in, absorb the routing as a D0 and split D3 out as a ready first part. PLAN-225 landed with most of that residue untaken (`landings/PLAN-225.md:17,60,87`), so it is owned by nobody today.
> - **Q1 (2026-12-03)** limits D1 to plan and workspace decisions: `DecisionEnvelope` (`:69-70`) carries `plan` and `project` only; no machine subject (Q2).
> - **Q3 (2026-12-03) cannot be implemented as worded:** `decision.chat.closed_elsewhere_no_device` needs `{channel}` and `ChatEndedEvent.java:137` refuses channel and device unless the operator ended the chat; the dialogue already prints `decision.chat.answered` (`WorkChatDialogue.java:889`); the "(iPad)" example is `14-transcripts-decisions.adoc:258`.
> - **No refusal code for "no role qualifies"** (`ApiErrorCode`; `control.chat.unqualified` has no code user): the spec's own "stop and ask" applies.
> - **Anchors moved:** `StartDialogue` `:306/:849/:861` are `:311/:886/:898`; `StartDialogueTest:830` is `:890`; `start.{en,de}.properties` `:238-251` are `:243-256`, `:252` is `:257`, `:279` is `:284`; keep `start.chat.field` (`:46`, used by the web) and `start.chat.role_unqualified` (`:48`, `StartCatalogueTest.java:84`); `control.chat.unqualified` `:259` is `:263`; `ActionMenus` `:132-138,255,275` are `:133-138,256,276`; `PlanViewLevel:230,498` are `:244-245,511-514`; `ProjectWorkLevel:245-247` is `:271-273`; `operator.actions.key.chat` `:528` is `:529`; `ActionSupport.chat` is `:387`; `26-cleanup.adoc` has a second "frees 1.7 GB" at `:71`; the scenario is `projects-and-start.json:1197`, not `running-work.json`.
> - **Surface understated** (add): `StartRegistry.java:1268` (the `StartStateResource.of(...)` call; dropping the `chat` component changes the factory and drops the `chat` link, `StartStateResource.java:425-427`), `StartRendererTest`, `StartDialogueContractTest`, `StartCatalogueTest`, `ChatDialogueIT`, `ChatStreamFollower` and its test, `WorkChatDialogueTest`, `doc/design/web-app/chat.adoc:252`, `19-actions.adoc` and the `shared/` design files. Count: about 55 to 60 files, 10 deletions (about 1,400 lines); with the folded residue about 65. Under the 100-file limit, over the 15-file and six-deliverable guards either way.
> - **Landed since, no longer overlaps:** PLAN-224, PLAN-44 (folded into PLAN-240), PLAN-219, PLAN-220, PLAN-225, PLAN-240. Live overlaps: PLAN-48 (2 files, `operator.{en,de}.properties`), PLAN-193 parked (2 to 3), PLAN-73 (2, `control.{en,de}.properties`), PLAN-50 (0 by file). None with the running PLAN-137, 204, 238.
> - **Guards for new code (PLAN-240 and PLAN-44a):** `RawEscapeGuardTest` (every glyph a `Glyphs` constant, no raw `ESC[`), `LiteralTextGuardTest` (every text a catalogue key in en and de), `TestSourceRulesTest` (`Generators`, `@EnableGeneratorController`). The new decision prompt and any `printAbove` line must NOT repeat the JLine paths PLAN-240 left unconverted under `LANG=C` (`StartPrompt.SUFFIX` `›`, `ChatStreamFollower` `▶`).
> - **Held for the operator** (the default profile): (f1) which ordering stands, and whether a plan of D0 plus D1, D3, D4, D5 plus the folded residue (six or more deliverables) is split; (f2) Q3 replaced by the existing `decision.chat.answered`; (f3) the unqualified-role refusal. Until the operator answers, the plan is NOT emitted.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). PLAN-225 landed WITHOUT the routing: `WorkActionsClient.chatRoutes` (`:645-646`) is still plan and epic only, `DecisionChatIT` and `screen-captures/PLAN-140.txt` do not exist, and `ChatDialogue` is still used (`StartDialogue.java:898`). The spec holds two contradictory orderings and the operator decision of 2026-12-06 (two plans, D3 first) is not yet staged as two rows: it cannot be emitted as written. The surface also names `StartRegistry`, `StartRendererTest`, `StartDialogueContractTest`, `ChatDialogueIT`, `ChatStreamFollower` and its test, `WorkChatDialogueTest`, `pm-api` `StartCatalogueTest` (under `.../api/message/`), `19-actions.adoc`, `chat.adoc` and `projects-and-start.json`. The dependency list now names PLAN-225. Follow-up named by handle-open 2026-12-07 (PLAN-219 landing L3-1): the start-chat part takes the typed `StartStateResource.LINK_PICK` (`StartStateResource.java:124`) for the literal `"pick"` at `StartDialogue.java:540`.

> **Split 2026-12-07 (the operator, handle-open item 19: "1"; binds over the body, the Re-Scoped section of 2026-11-30 and every earlier note where they differ). THIS plan is now PART B.** PART A, the start's chat, is staged as **PLAN-244** `cli-start-chat-dialogue` (`ChatDialogue` replaced by the shared dialogue, the terminal-only `start.chat.*` keys and the seven `pm-api` chat types deleted, the `StartApi` poll stops on an interrupt, the entry case of `WorkActionsClient.chatRoutes`, the start chat evidence): deliverable 3 below and every Expected Surface line that serves it LEFT this spec. What stays here: the routing of the DECISION subjects in `WorkActionsClient.chatRoutes` (plan-decision, epic-decision, entry-decision, workspace-decision; the entry chat case is PLAN-244's), D1 the decision's chat (with `decision.chat.answered` for the answered-elsewhere line, decision (f2)), D4 the menus (only the queued-revision, view and row cases), D5 the evidence (`DecisionChatIT`, `PLAN-140.txt`, `26-cleanup.adoc:50`, the "(iPad)" example of `14-transcripts-decisions.adoc:258`) and the folded PLAN-225 and PLAN-138 residue; D2 (the review and decomposition chats) stays blocked and out. With the residue this part passes the six-deliverable guard: its outline splits the residue off if the count says so, and says so. ORDER (the operator): PLAN-241 first, then PLAN-244, then this plan; this plan edits `WorkActionsClient.java` and the packs after PLAN-244 and rebases on it. Not emitted; the emit is the operator's word.

> **Landing note 2026-12-08 (PLAN-244 landed, #762 `c7616d31`; `landings/PLAN-244.md`; binds over the body and every earlier note where they differ).** Part A is done: the start's chat runs in the shared dialogue (`StartDialogue.java:897-906`), `ChatDialogue` and the seven `pm-api` chat types are gone, and the entry case of `WorkActionsClient.chatRoutes` stands (`:639-645`, `prefix` `:785-791`). The dependency on it is met. `WorkChatDialogue` changed for it (`displaySubject` `:170,:215`, `ProposalKind.DESCRIPTION` `:1181,:1290`, the `"plan".equals(kind)` version guard `:1300`, `ChatScopeKind.ENTRY` `:1386-1390`, a `StartPrompt` overload `:279`): re-read every anchor of this spec that names those files. An empty first line now leaves the start chat and KEEPS it; Ctrl+C inside it returns to `start.sources` (`:314-317`), by the shared convention. Deliverable 5's "start chat case" is done by `ChatDialogueIT.startChatInEnglishAndGerman` and `PLAN-244.txt`: it needs no new case. **Deliverable 6 is folded in** (the orchestrator, confidence 74): a German regression, the dead `StartApi` chat surface, an orphan false text and vacuous assertions the PLAN-244 landing found, all on files this plan edits anyway (`WorkChatDialogue`, `WorkActionsClient`, the packs). Size: with deliverable 6 the plan carries five live deliverables (3 is a stub, 2 stays blocked on O10); the outline says whether the count calls for a split, and the residue of deliverable 6 is the part to split off first.

## Objective

The dialogue of PLAN-138 and PLAN-139 holds for every place a chat opens; the terminal has the plan's, the epic's and ended work's. This plan adds
the places that are missing or wrong: the decision's chat (`h)` / `t)` at its prompt; the key is not advertised today), and the `h) chat` of the menus and ended views. The review's and the decomposition's chats are PARKED (they wait on the engine's chat contract, see `## Parked`), and the start's chat is PLAN-244's (shipped, #762); this plan carries its residue.

## Deliverables

Specification: `doc/design/terminal-client/14-transcripts-decisions.adoc` § `#t-decision-chat` and the setup note; `doc/design/terminal-client/19-actions.adoc`
§ `#chat`; `doc/design/terminal-client/18-starting.adoc` § `#chat`; `doc/design/shared/decisions.adoc` § `#chat`, `#setup`;
`doc/design/shared/starting-work.adoc` § `#chat`; `doc/design/shared/work-actions.adoc` § `#chat-places`; `doc/design/terminal-client/28-chat.adoc`.

1. **The decision's chat**
 - What:
   - At a decision's prompt `h) chat` (German `t) chat`, `operator.actions.key.chat`) stands with _none fits_ and _later_, for the whole decision; it is no answer and the
     plan waits while it runs. It opens the chat with the decision as its scope; the role follows who asked (`implement` for Q-007, `replan` or `decompose` for one a quorum or a
     server rule raised); a setup question of the workflow's own is refused with `decision.chat.no_role`; a waiver request offers no chat.
   - A proposed answer is offered only where the part takes own words; `Enter` sends it to `interpret` as the operator's words and the read-back follows as in the own-words
     dialogue; `r) reject` drops it and the chat goes on. A revision accepted in the chat leaves the decision open unless the runtime closes it as withdrawn.
   - Leaving (empty first line, `q`, `Ctrl+D`) keeps the chat and prints the decision again, answerable in all its ways; left while the role writes or a proposal is open, the decision's
     answers are held and its prompt offers `h) chat`, `l) later` and `?` only, under `operator.decision.chat_wait`, and is drawn again once the reply has finished or the proposal was
     decided. Answering the decision ends its chat; `– Q-007 was answered in the web app (iPad); the chat has ended.` where it was answered elsewhere.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Tests assert the key is offered in `en` and `de`, not for a waiver, refused with the catalogue text for a rule-raised setup question; a proposed answer reaches `interpret`
     unchanged; the held prompt while writing and with a proposal open; answering ends the chat (evidence order: `test-first`).
2. **PARKED 2026-12-09: the review's chat and the decomposition's chat** — not built by this run; the text moved to `## Parked` and waits on the engine's chat contract (`briefs/engine-chat-contract-work-package.md`, the operator's direct session in `pm-mcp-core`).
3. **The start's chat: MOVED to PLAN-244** (staged 2026-12-07, Part A). Nothing of it is built by this plan.
4. **`h) chat` in the menus and the ended views**
 - What:
   - `h) chat` in the menu below a row and in the menu of `a` on ended work and an ended view opens the same dialogue with its scope (`ActionMenus`, `ActionsMenu`); on ended work the chat is
     read only in the sense that the archive never changes, its composer works, and its one proposal is the follow-up plan (done by PLAN-138 for `plan chat`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core
 - Done when:
   - Tests assert the key in the row menu and the ended menu and that it opens the chat of the right subject (evidence order: `test-first`).
5. **Evidence and documents**
 - What:
   - PTY tests `DecisionChatIT`, and a start chat case in the existing ITs; screen captures in `en` and `de` saved as `pm-operator/src/test/resources/screen-captures/PLAN-140.txt`:
     a decision chat with a proposed answer, a held prompt, the start chat.
   - The text table of `14-transcripts-decisions.adoc` and `22-texts-actions.adoc` is updated with every key the places use.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java:junit-integration, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - The ITs pass with `-Pintegration-tests` and assert the screen (evidence order: `test-first`).
6. **The start chat's residue (PLAN-244 landing, #762; `landings/PLAN-244.md`)**
 - What:
   - **The German dative.** `start.chat.subject` (`start.de.properties:43`) is the nominative "ein neuer Plan in {project}" and is passed as `{subject}` into prepositional German messages: `operator.actions.chat.left` (`operator.de.properties:377`, the leave line of every empty first line: "Chat verlassen; er bleibt bei ein neuer Plan in X."), `control.chat.ended` (`control.de.properties:257`), `control.chat.new_confirm.body` (`:306`), `control.chat.ended_elsewhere` (`:307`), `control.chat.carried` (`:309`) and the retention line at `operator.de.properties:541` (HYPOTHESIS, named by the analysis, not re-read). The deleted `start.chat.kept` read "bei einem neuen Plan"; this is a regression. Make each read right for a plan and an epic ("bei einem neuen Plan in X", "bei einem neuen Epic in X") by a dative select argument or a rewording of the carrier message, and move the expectation of `ChatDialogueIT` (`:271`, which pins "bei ein neuer Plan in pm-mcp-clients") with it. English stays.
   - **The dead start-chat surface of `StartApi`.** `openEntryChat` (`:132`), `entryChatTurn` (`:148`), `entryChatPage` (`:176`), `isWriting` (`:185`), `answerEntryChatProposal` (`:200`), `endEntryChat` (`:214`), `REPLY_WAIT` (`:56`), the two-argument constructor (`:72`) and `ReplyWait` (`:336`) have no production caller since `ChatDialogue` left (`git grep` at `c7616d31` finds only `new StartApi(context)` at `StartDialogue.java:106` and `WorkActionDialogue.java:470`). Delete them with their `StartApiTest` cases (`:185-345`). The interrupt guarantee PLAN-244 asked for belongs to the poll the start chat now runs, `WorkActionsClient.awaitReply` (`:577-606`, already interrupt-aware): give it one test for the kind `entry`.
   - **The orphan text.** `control.chat.wait_ended` (`control.{en,de}.properties:267`) has no user left and says "an empty line ends the chat and stops the reply", which is false now: delete it from both packs and from any catalogue test that lists it.
   - **Tests that cannot fail.** `StartStateResource` can no longer carry a `chat` link, so `assertNull(state.link("chat"))` at `pm-mock-runtime/src/test/java/de/planmarshall/mock/StartContractTest.java:217,227` and `StartScenarioTest.java:818,863,878` are vacuous: remove them, or replace each with an assertion about what the state does carry.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - A catalogue test with the German expectation as a literal asserts the six carrier messages for a plan and for an epic, and the IT expects the dative (evidence order: `test-first`).
   - `git grep -nE "entryChatTurn|openEntryChat|endEntryChat|answerEntryChatProposal|entryChatPage" -- pm-operator/src/main` finds no line, and a test interrupts the thread that waits in `WorkActionsClient.awaitReply` for an entry chat and asserts the wait ends without the next read (evidence order: `test-first`).
   - `git grep -n "chat.wait_ended" -- pm-api pm-operator pm-web-app/src` finds no line, and no `link("chat")` assertion on `StartStateResource` remains (evidence order: `none`).

## Standing Constraints

- Build and test through Maven only (`CLAUDE.md`). `./mvnw -pl pm-api,pm-mock-runtime,pm-operator verify` and `… -Pintegration-tests` pass at the head, and so does `-Ppre-commit` with every rewrite committed.
- No new dependency or plugin. Test input data from `Generators` with `@EnableGeneratorController`; expected catalogue text literal; every new text en and de; never catch or throw generic
  `Exception`/`RuntimeException`; package-private over public; no `System.out`/`System.err` except where a CLI writes its own output; no shims. The answer dialogue's sanitizing writer
  (PLAN-124) stays the only path for decision text.
- Terminal check through the screen capture harness (`27-tui-testing.adoc`), saved as `pm-operator/src/test/resources/screen-captures/PLAN-140.txt`, in `en` and `de`.
- Ports: mock web port 21400 (`20000 + 10 × 140`), app port 21401 (`AGENTS.md` § Ports); never stop or reuse a process this worktree did not start.
- Write-set discipline: the main checkout is never edited; only the session's own worktree and branch.
- The merge rule: merge only when every thread has a reply and is resolved, every review body is answered and some head has had one CodeRabbit review; counts stated from `ci pr comments`; merge on the
  operator's word only; commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project
  `plan-marshall_pm-mcp-clients`), every open issue fixed in a commit of THIS pull request. State `sonar_open_new_issues=N` in the
  landing message. A dismissal needs the operator's word.
- If CodeRabbit refuses on quota, stop and ask the operator: a lane's standing review authorization never replaces the one
  CodeRabbit review (PLAN-36 merged unreviewed; epic.md Open Defects).

## Claim Labels

- OBSERVED: `AnswerCommand.java` offers no `h) chat` today (PLAN-124 removed the advertisement until the surface exists); `git grep -n chat -- AnswerCommand.java` finds one unrelated line — read at `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
  - verdict: corroborated | checked_at: db8b2383d686174ed583829be0d2cadff004cb16 | by: ui-improvements/cleanup | rescoped: n/a | evidence: AnswerCommand.java has no chat reference at db8b2383 (git grep); re-grounded after #773,#775,#779,#780,#782 touched no chat code
- OBSERVED (PARKED deliverable 2, not in this run): `ReviewDialogue` has a `CHAT` decision and the key `chat` at its prompt — read at `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java:106,120,175,201`
  - verdict: corroborated | checked_at: db8b2383d686174ed583829be0d2cadff004cb16 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ReviewDialogue.java:109 case CHAT, :123 enum Decision CHAT, :188 offer key chat
- OBSERVED: `StartDialogue` handles `h` with `openChat()`, which runs `WorkChatDialogue.run(..., KEY_ENTRY, ...)` for the entry (PLAN-244 #762 replaced `ChatDialogue`) — read at `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:313,889-902`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartDialogue.java:313 (h calls openChat), :889 openChat, :902 WorkChatDialogue.run(context, prompt, KEY_ENTRY, entryId, displaySubject, false); claim rewritten to the shipped code, read 2026-12-09 at 7811d888
- OBSERVED: `ChatDialogue.java` no longer exists in the tree (only `WorkChatDialogue.java` and the stale-named `ChatDialogueIT.java` remain) — read with `git ls-files` at `pm-operator/src/main/java/de/planmarshall/operator/`
  - verdict: corroborated | checked_at: 7811d888ce68c7b6e78096ca8bdcf3159dedbf82 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git ls-files: no ChatDialogue.java; WorkChatDialogue.java, WorkChatDialogueTest.java and ChatDialogueIT.java (stale name) remain; claim rewritten, read 2026-12-09 at 7811d888
- OBSERVED: the design says the decision chat's key is `operator.actions.key.chat` (`h`, `t`) and that without the surface it is not advertised — read at `doc/design/terminal-client/14-transcripts-decisions.adoc:17,195,253`
  - verdict: corroborated | checked_at: db8b2383d686174ed583829be0d2cadff004cb16 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 14-transcripts-decisions.adoc:17,195,253; operator.en.properties:529 key h, operator.de.properties:529 t
- HYPOTHESIS (PARKED deliverable 2, not in this run): the review chat's item scope is not sent by the current client (the web one is the same) — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java` § `case CHAT` (verify-at-outline)
  - verdict: corroborated | checked_at: db8b2383d686174ed583829be0d2cadff004cb16 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ReviewDialogue.java:110 WorkChatDialogue.run(context,out,epic,epicId,false,!prompt.asks()) carries no item scope
- HYPOTHESIS: `ActionMenus` and `ActionsMenu` already list a chat entry that runs `WorkChatDialogue` for plans and epics only — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java` (verify-at-outline)
  - verdict: corroborated | checked_at: db8b2383d686174ed583829be0d2cadff004cb16 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ActionMenus.java:137-138,256,276; ActionsMenu.java:39; OperatorActions.java:98-102 chatAboutEnded
- HYPOTHESIS: `StartApi` carries the entry's chat routes and needs the B1 route builders — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java` § chat (verify-at-outline)
  - verdict: corroborated | checked_at: db8b2383d686174ed583829be0d2cadff004cb16 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartApi.java:133,149,177,201,215 call ChatRoutes.entry; nothing outside StartApi calls them (dead surface, deliverable 6)
- Verify-first clause: PLAN-123 (running) and PLAN-124 (landed) edit `AnswerCommand`; re-read the decision prompt at the then-current HEAD before scoping deliverable 1; the operator's answer to O10 is read before scoping deliverable 2.
  - verdict: unverifiable | checked_at: db8b2383d686174ed583829be0d2cadff004cb16 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause; ChatRoutes.java:27-28 still leaves draft and review chats out so O10 is unanswered in code

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionsMenu.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerMultipartTest.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/AnswerDialogueIT.java` — present at `1cc0e10e`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/DecisionChatIT.java` — absent at `1cc0e10e`; created by this plan
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-140.txt` — absent; created by this plan
- OBSERVED: `doc/design/terminal-client/14-transcripts-decisions.adoc` — present at `1cc0e10e`
- OBSERVED: `doc/design/terminal-client/22-texts-actions.adoc` — present at `1cc0e10e`
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties` — present at `7adb56c2` (D-R134)
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties` — present at `7adb56c2` (D-R134)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorActions.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java` — present at HEAD 7b60cec0 (cleanup 2026-11-22, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/decisions.en.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/decisions.de.properties` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/design/terminal-client/28-chat.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java` — present at HEAD 33aed802 (cleanup 2026-11-28, declared surface understated)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java` — present at HEAD 33aed802 (cleanup 2026-11-28, declared surface understated)
- OBSERVED: `doc/design/terminal-client/26-cleanup.adoc` — present at HEAD 33aed802 (amendment 2026-11-28)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java` — present at `c7616d31` (deliverable 6: the dead chat surface leaves)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartApiTest.java` — present at `c7616d31` (deliverable 6)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/actions/WorkActionsClientTest.java` — present at `c7616d31` (deliverable 6: the interrupt test of `awaitReply`)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatDialogueIT.java` — present at `c7616d31` (deliverable 6: the German expectation, `:271`)
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties` — present at `c7616d31` (deliverable 6: `:377`, `:541`)
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties` — present at `c7616d31` (deliverable 6)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/StartContractTest.java` — present at `c7616d31` (deliverable 6: `:217,227`)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/StartScenarioTest.java` — present at `c7616d31` (deliverable 6: `:818,863,878`)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-123, PLAN-138, PLAN-139, PLAN-225, PLAN-241, PLAN-244
- Dependency notes (split 2026-12-07): PLAN-241 (running) and PLAN-244 (Part A, staged) come first, in that order (the operator, handle-open item 19); this plan edits `WorkActionsClient.java` and the packs after PLAN-244.
- Dependency notes (cleanup 2026-12-08): PLAN-241 (#763) and PLAN-244 (#762) have landed, so the order above is met; the claims about `StartDialogue` running `ChatDialogue` are history (PLAN-244 deleted `ChatDialogue`, the start's chat runs `WorkChatDialogue`), and deliverable 3 already says MOVED. The surface gained `WorkChatDialogue.java` and `start.{en,de}.properties` for deliverable 6.
- Dependency notes (cleanup 2026-12-07): PLAN-225 (landed, #677) joins the declaration: it builds the routing and the repaired dialogue this plan opens, and through it PLAN-220.
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-138`, `PLAN-139`; `PLAN-123` landing; the operator's answer to O10.
- Overlaps with:
  - `PLAN-123` (running): `AnswerCommand.java`.
  - `PLAN-30` (staged): `AnswerCommand`, `WorkActionDialogue`, `operator.*.properties`, `LiteralTextGuardTest`.
  - `PLAN-44` (staged): `AnswerCommand.java`, `ActionSupport`, `PmConsole`.
  - `PLAN-79` (staged): rewrites every operator test.
- Adjacent to: `EntryFlow` and the project onboarding dialogue (the setup question chat is the decision chat of deliverable 1).

## Re-Grounding at Restart

Re-read every named file at the then-current HEAD; settle the HYPOTHESES; re-run `corpus surfaces`; list which of PLAN-123, 30, 44 landed.

## PLAN-133 Landing Residue (Amendment 2026-11-13)

- `StartApi` already runs the start chat on the B1 model (`a139ec62`); the HYPOTHESIS "StartApi needs the B1 route builders" is settled true.
  This plan still replaces its 60 s polling with stream-following and the `start.chat.*` texts; `StartChatResource` deletion stays here.
- **m5:** the poll loop `StartApi.java:158-160` (`LockSupport.parkNanos`, up to 600 GETs) does not check the interrupt flag. The
  replacement must stop on interrupt; one test.
- `PLAN-161` adapts `WorkActionsClient`/`WorkChatDialogue` to B1 first; this plan and `PLAN-138` replace that adaptation.
- D2 (review/decomposition chat) needs the O10 route builders in `ChatRoutes` (absent at `a139ec62`); see the epic's Open Items.

## PLAN-161 Landing Residue (Amendment 2026-11-14)

- The terminal's ended-work menu and `h) chat` need the same new-entry surface as `PLAN-138` D4, and D1's decision chat address needs the
  decision envelope's subject id: both in the epic's contract Open Item.
- Owner of the orphaned old-shape `pm-api` chat types: after deleting `StartChatResource`/`FollowUpProposalResource`, this plan also deletes
  `control.ChatTurnResource`, `ChatProposalResource`, `ChatScope`, `ChatState`, `ChatRole` and `StartStateResource.chat` with their codecs
  and tests, if nothing else uses them.

## Finding from `analyze-fix-build-time` (#432), 2026-11-14

- **Rebuild "no role qualifies" (operator: "Rebuild on ChatRegistry").** PLAN-133 moved the start chat into `ChatRegistry`;
  the old `StartRegistry` fixture member `chat.available: false` that produced `start.chat.role_unqualified` went with it, and so did
  its tests. `StartStateResource.CHAT_ROLE_UNQUALIFIED` still exists and nothing sets it. Give the mock a way to refuse opening a chat
  because no role qualifies (a scenario flag or state read by `ChatRegistry`, answered with the contract's refusal), a scenario that
  uses it, and the terminal's line for it; keep the constant (or its B1 successor) — do not delete it with the old start-chat types. If
  the B1 contract has no refusal code for it, it belongs to the epic's chat contract Open Item: stop and ask.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted.
- **D2** (review and decomposition chats) is out of the emit: the runtime specification names no address for them (runtime-model `01-processes-and-transport.adoc:179,293`; `ChatRoutes.java:15-26`); it stays blocked until it does. D1, D3, D4 and D5 stand without it.
- **D3 Done-when** contradicts the shared design and the web app, which keep `start.chat.subject/waits/proposed/stored` (`shared/starting-work-texts.adoc:197-212`): delete `ChatDialogue.java` and only the terminal-only `start.chat.*` keys (`start.en.properties:238-252`); Done-when = `git grep -n ChatDialogue -- pm-operator pm-api` is empty. "No role qualifies" maps to `control.chat.unqualified` (`control.en.properties:250`), replacing `StartStateResource.CHAT_ROLE_UNQUALIFIED`.
- **D1**: remove the decision-chat note (`14-transcripts-decisions.adoc:17,253`) and advertise the key; add `operator.decision.chat_wait` (documented `:451`, absent from the properties). Tests must not hard-code the decision kinds (the sanity-check question and the protected-path decision arrive, #578).
- **D4** is mostly present (`ActionMenus.java:132-138,255,275`; `OperatorActions.java:102`): rescope to the row-menu and ended-view key tests and the views that lack the key.
- **D-R134** (nine items, above the scope guard) becomes its own package ahead of PLAN-139; its item 6 stays "stop and ask". Merge rule as PLAN-138.


## Split 2026-11-25

On the operator's word of 2026-11-25 ("split as proposed"), after the cleanup of 2026-11-25. **This section binds over the body and the earlier amendments where they differ.**

- **The amendment "PLAN-134 Landing Residue" (D-R134) moved to PLAN-194** `mock-chat-fixtures-and-residue`, which lands before PLAN-139 and this plan. It is not part of this plan any more; its mock and `pm-api` chat files leave the surface (`control.{en,de}.properties` stay for `control.chat.unqualified`). This plan follows PLAN-139 as before; the cycle is gone.
- Removed from the Expected Surface (now the split plan's): pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java, pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java, pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatScripts.java, pm-mock-runtime/src/main/resources/scenarios/running-work.json, pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json, pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatProposalsTest.java, pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatRevisionQueueTest.java, pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatContextNarrativeTest.java, pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatListenerAndResidueTest.java, pm-api/src/main/java/de/planmarshall/api/chat/ChatProposal.java, pm-api/src/test/java/de/planmarshall/api/chat/ChatMessageKeysTest.java.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:**
  - It follows PLAN-139 (launched, not landed), with which it shares 7 code files.
  - D2 stays blocked: the runtime specification still names no review or decomposition chat address (documentation `01-processes-and-transport.adoc:296`; `ChatRoutes.java:27-28`).
- **Already on `main`:** the ended-work chat and its follow-up (#612, `OperatorActions.chatAboutEnded :98-102`).
- **D3, add to the deletions** the orphans PLAN-138 left in pm-api:
  - `control.ChatTurnResource`, `ChatProposalResource`, `ChatScope`, `ChatState`, `ChatRole`;
  - their only users are `start/StartChatResource`, `FollowUpProposalResource`, `StartCodecTest`, `StartContractTest` and `ControlCataloguesTest`.
- **The D3 Done-when grep is wrong:** `ChatDialogue` as a substring also matches `WorkChatDialogue` and `transcript/ChatDialogueIT.java` (#612). Use `git grep -nw ChatDialogue -- pm-operator pm-api`. Today it finds only `ChatDialogue.java` and `StartDialogueTest.java:830`.
- **D3 keys:** keep `start.chat.waits_title` (used by `StartDialogue`) and `start.chat.start_follow_up` (`:279`, and the web `WorkControlPanel.svelte`).
- **D1/D3:** `WorkActionsClient` must route the decision and entry subjects. `:613` maps plan and epic only.
- **D5 under ADR 002:**
  - Add no restated key rows to `14-transcripts-decisions.adoc` or `22-texts-actions.adoc`; link the packs.
  - A key not yet built goes to "Texts to add". `operator.decision.chat_wait` (`:451`) is still missing from the packs.
- **Shared with PLAN-193:** both delete `start.chat.*` keys in `start.{en,de}.properties`. This plan deletes the terminal-only ones; both keep `start.chat.subject/waits/proposed/stored`. Whichever lands second rebases.

## Amendment 2026-11-28 (PLAN-03 residue)

On the operator's word of 2026-11-28 ("5 and 6: … add to existing (preferred)"). **This section binds over the body where they differ.**
- D5 gains one document correction: `doc/design/terminal-client/26-cleanup.adoc:50` says `frees 1.8 GB`, while the fixture frees `1997956704` bytes (`reports-and-system.json:678,697`).
  - Write the size as the terminal formats it for that fixture value.
  - Leave the review captures under `doc/claude_review/` alone. They record what was seen.
- Done when (D5): the line matches the size the console prints for that fixture value (evidence order: `none`).

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **First item, before every deliverable: PLAN-139's lost commit `48c52c67`** (question 3). Cherry-pick it: `ChatRevisionText` reads a null `task_id` as unscheduled instead of printing "applies after null" (`ChatRevisionText.java:46`, with its `ChatRevisionTextTest` case), and the held-lines test of `WorkChatDialogueTest` waits for the prompt's redraw before the next line. If it does not apply cleanly, re-apply its two changes by hand and say so in the PR. Done when: both changes are on the branch and the `ChatRevisionTextTest` case fails with the one-line fix reverted (evidence order: `mutation-after`).
- **PLAN-139 L3-M1 (MAJOR) stays here** (question 1) and is the first code deliverable: a notice turn the runtime re-emits under the same `turn_id` prints only the lines not printed before (`WorkChatDialogue.java:654-690`, `ChatStreamFollower.java:574-578`; mock `ChatRegistry.java:612-633`). Done when: a test feeds four re-emissions and asserts what each event adds to the screen (TASK-1 printed once), and it fails on a revert (evidence order: `test-first`). `ChatKnowsIT.foldedNoticeAndChanges` reads the whole screen and is not this evidence.
- **Re-grounding owed before the emit:** against `788039b6` and with the PLAN-139/138/134 residue (`landings/PLAN-139.md` § Residue). The orchestrator does it; this spec is not emitted before.

## Re-Grounding 2026-11-30 (at `ae80c281`)

Re-grounded read-only by a sub-agent against `origin/main` `ae80c281`, with the residue of PLAN-139 (`landings/PLAN-139.md` § Layer 3 and § Residue), PLAN-138 (`landings/PLAN-138.md`) and PLAN-134 (epic.md, PARTLY RETIRED 2026-11-29). Since #624 `e414d16b`, `WorkChatDialogue.java`, `ChatRevisionText.java`, `StartPrompt.java`, `ActionSupport.java`, `actions/WorkActionsClient.java`, `StartDialogue.java`, `StartApi.java`, `ReviewDialogue.java`, `AnswerCommand.java`, `ChatDialogue.java`, `OperatorActions.java`, `actions/ActionMenus.java` and the mock's `ChatRegistry.java` are unchanged; `ChatStreamFollower.java` (`:131`) and `WorkChatDialogueTest.java` (`:2149`) changed only by #644's pre-commit rewrites, with no line shift. Every line of `landings/PLAN-139.md` holds. **This section binds over the body, every earlier section and both amendments where they differ.**

- **Amendment 2026-11-30, first item (the lost commit `48c52c67`):** it exists ("fix(cli-chat): treat a null task id as unscheduled, wait for line consumption in the held-lines test"; `ChatRevisionText.java` 1 line, `ChatRevisionTextTest.java` +17, `WorkChatDialogueTest.java` +39/−7; parent `a07824b6`, the head of #624). It is not on `origin/main` and was reachable from no ref; **the orchestrator pinned it on 2026-11-30 as the local branch `rescue/plan-139-48c52c67`** in the main clone (lane worktrees share its object store). A cherry-pick simulation onto `ae80c281` (`git merge-tree --write-tree --merge-base=48c52c67^ origin/main 48c52c67`) is clean (tree `a747131e`). The bug is still there (`ChatRevisionText.java:46` `!args.containsKey("task_id")`). Its test hunks (`WorkChatDialogueTest.java:2522-2567`, `heldLinesAreKeptInOrder` `:2493`) lie in the nested class `NoticesAndEndedCauses` (`:2349`), where PLAN-220 works (`:2376`, `:2385-2421`, `:2578`): run the simulation again after PLAN-220 lands.
- **Amendment 2026-11-30, L3-M1** holds at `WorkChatDialogue.java:654-690` (`onNotice` `:654`, `showNoticeNow` to `:690`, `cursorControl` `:692`), `ChatStreamFollower.java:574-578` (the path PLAN-220 also names) and the mock's `ChatRegistry.java:612-633`. First after the cherry-pick, after PLAN-220.
- **Body claims, re-read:**
  - D1: `AnswerCommand.java` has no "chat"; the note at `14-transcripts-decisions.adoc:17,253`, the held prompt `:257`, the `operator.decision.chat_wait` row `:451` hold; the key is absent from every pack; the decision subjects now have builders (`ChatRoutes.java:94-130`). `WorkActionsClient` maps plan and epic only, moved to `:641-648` (`chatRoutes` `:646-647`): D1 and D3 still route the decision and entry subjects.
  - D2: `ReviewDialogue` `case CHAT` `:107-108`, enum `:121`, offer `:182` hold. **Still blocked:** `ChatRoutes.java:27-28` leaves the draft and review chats out; neither plan-marshall-documentation `5367da2` nor pm-mcp-core `340cfc04` names a `/chat` route for them. D2 stays out of the emit.
  - D3: `StartDialogue.java:306` → `openChat` `:849`, `new ChatDialogue` `:861`; `ChatDialogue.java:86-87` ends the chat on an empty line; `ChatDialogue` is used at `ChatDialogue.java:37,61`, `StartDialogue.java:861`, `StartDialogueTest.java:830` (the 11-28 note missed `:861`). The terminal-only `start.chat.*` keys `start.en.properties:238-252` hold; keep `waits_title` (`:252`) and `start_follow_up` (`:279`). The orphans `control.ChatTurnResource`, `ChatProposalResource`, `ChatScope`, `ChatState`, `ChatRole`, `start.StartChatResource`, `FollowUpProposalResource` (with tests) are present. `control.chat.unqualified` moved to `control.en.properties:259` (de `:259`); `StartStateResource.CHAT_ROLE_UNQUALIFIED` `:91`. The PLAN-161 m5 poll `StartApi.java:157` (`parkNanos`, no interrupt check) holds. The 2026-11-14 finding "rebuild no role qualifies" holds: `pm-mock-runtime/src/main` has no "unqualified" refusal, so the mock's `ChatRegistry.java` and a scenario join the surface.
  - D4: `ActionMenus.java:132-138,255,275`, `OperatorActions.chatAboutEnded` `:98` hold; D4 stays rescoped to tests plus the views lacking the key.
  - D5: `26-cleanup.adoc:50` "frees 1.8 GB" holds.
- **PLAN-139 residue:** L3-1..L3-11 and L3-15 hold at `landings/PLAN-139.md:64-78`; L3-9 and L3-12 are fixed by the cherry-pick. L3-13 holds (no `Generators`/`@EnableGeneratorController` in `WorkChatDialogueTest`, `ChatRevisionTextTest`). L3-14 holds (`WorkChatDialogueTest.java:568` asserts on `screen`, so PLAN-138 L3-1 is still vacuous). The Continuation-2 items (`:588`, `:449-450`, `:692`, `ChatStreamFollower:577`, `:253`/`:212`, `:371`, `h) chat` to the wrong chat) hold. "The act line's hold mark" is dropped. **L3-3** (`ChatStreamFollower.java:574`, a `chat.ended` at an idle prompt queued until the operator types) may share PLAN-220's cause: re-read it after PLAN-220 lands and drop it if that fix closes it.
- **PLAN-138 residue:** L3-1 at `WorkChatDialogueTest.java:568` (= PLAN-139 L3-14); L3-2 `drainQueuedEvents` now `ChatStreamFollower.java:194`, called at `WorkChatDialogue.java:388`; L3-10 the `serverMessage` match `WorkChatDialogue.java:938-945`; L3-11 the three-argument `chatTurn` with a fresh UUID `WorkActionsClient.java:411-412`. L3-3, L3-4, L3-7, L3-8: lines stale (#624 rewrote both files); re-locate at the outline.
- **Dropped as already on `main`:** PLAN-138 L3-5, L3-6, L3-9 (fixed by #624, `landings/PLAN-139.md:126,132`); PLAN-134 D-new-1 (`applyChatProposal` applies `after`, PLAN-194 #589, `MockRuntimeEngine.java:1062`); the PLAN-134 D5 scenarios (PLAN-194, `ChatFixtureScenarioTest.java`); PLAN-134 M1 (PLAN-194); the D-R134 items (PLAN-194); the ended-work chat (#612). The epic.md entry "D-new-1 and the D5 scenarios … stay open, owner PLAN-140" can close.
- **Standing Constraints to refresh before the emit:** the lane merges its own PR once the gates hold (`CLAUDE.md`); a CodeRabbit quota refusal is waited out and re-triggered once; run `-Ppre-commit` yourself (PLAN-198 L3-1); commit each red test before its fix; no commit after the PR enters the merge queue; the red-CI clause only if PLAN-220 has not landed.
- **Dependencies:** PLAN-123 (#404), PLAN-30 (#438), PLAN-79 (#502) shipped. PLAN-44 (staged) shares `AnswerCommand`, `ActionSupport`; PLAN-42 (parked; to be superseded by PLAN-224) shares `PmOperator.java` and `operator.*.properties`. Strict order: **after PLAN-220**.
- **Size: over the guard** (the cherry-pick, L3-M1, D1, D3, D4, D5, the mock rebuild and about 30 residue items; over 40 code files). **Proposed split, staged only on the operator's word:**
  - **PLAN-140 (this id): the chat dialogue's repair**, after PLAN-220. Five deliverables, about 14 code files: D0 the cherry-pick; D1 L3-M1; D2 stream and concurrency (PLAN-139 L3-3 unless closed by PLAN-220, L3-4, L3-5, L3-6; the Continuation-2 items; PLAN-138 L3-2, L3-3, L3-4, L3-7, L3-8); D3 status lines, `o`, texts and dead API (PLAN-139 L3-1, L3-2, L3-7, L3-8, L3-10, L3-11, L3-15; `h) chat`; PLAN-138 L3-10, L3-11); D4 evidence (raw-output ESC/CSI/OSC tests = PLAN-138 L3-1/PLAN-139 L3-14; L3-13 `Generators`; the § Residue 3 evidence gaps except the view/row cases). Surface: `WorkChatDialogue.java`, `ChatStreamFollower.java`, `ChatRevisionText.java`, `StartPrompt.java`, `ActionSupport.java`, `actions/WorkActionsClient.java`, `WorkChatDialogueTest.java`, `ChatStreamFollowerTest.java`, `ChatRevisionTextTest.java`, `transcript/ChatKnowsIT.java`, `transcript/ScreenCaptureIT.java`, `screen-captures/PLAN-138.txt`, `operator.{en,de}.properties`.
  - **140b: the decision chat and menus** (body D1, D4, the decision part of D5, the view/row evidence gap), after PLAN-140. About 14 files: `AnswerCommand`, `WorkActionsClient`, `WorkActionDialogue`, `OperatorActions`, `ActionMenus`, `ActionsMenu`, `operator.{en,de}`, `AnswerMultipartTest`, `AnswerDialogueIT`, a new `DecisionChatIT`, `PLAN-140.txt`, the view/row cases.
  - **140c: the start chat** (body D3, the pm-api orphans, `role_unqualified` on the mock's `ChatRegistry`, `26-cleanup.adoc:50`). About 22 files: `StartDialogue`, `StartApi`, the `ChatDialogue` deletion, `StartDialogueTest`, `StartApiTest`, `start.{en,de}`, `control.{en,de}`, 7 pm-api deletions with tests, `StartStateResource`, `StartCodecTest`, `StartContractTest`, `ControlCataloguesTest`, the mock's `ChatRegistry` with a scenario. Never alongside PLAN-219 (5 shared files).
  - Body D2 stays blocked and out of all three.
- **Overlaps (full surface; split assignment in brackets):** PLAN-220 (running) 1–3 (`WorkChatDialogueTest.java`; `ChatStreamFollower.java`, `WorkChatDialogue.java` if its cause is in the code) (140); PLAN-202 2 (`control.{en,de}.properties`) (140c); PLAN-207 2 (`control.{en,de}`) (140c); **PLAN-219 5** (`start.{en,de}.properties`, `StartContractTest.java`, `StartDialogue.java`, `StartDialogueTest.java`) — blocks (140c); PLAN-213 0, or 1 (the mock's `ChatRegistry.java`) with the `role_unqualified` rebuild (140c); the rest 0.
- **Emit verdict:** blocked by PLAN-220 and by the operator's word on the split. After PLAN-220 lands: re-run the cherry-pick simulation, re-read L3-3, refresh the Standing Constraints; then PLAN-140 (repair) is **ready**; 140b follows; 140c never with PLAN-219.

## Re-Scoped 2026-11-30 (the operator: split in two)

On the operator's decision of 2026-11-30 to split PLAN-140 in two, not three: the repair, and one combined plan of the places (the re-grounding's proposed 140b and 140c together). Grounded at `origin/main` `90f915ef`; `pm-operator`, `pm-api` and `pm-mock-runtime` are unchanged since `ae80c281`, so every line of `## Re-Grounding 2026-11-30 (at \`ae80c281\`)` holds. **This section binds over the body and every earlier section and amendment where they differ.**

- **Moved to PLAN-225** (`cli-chat-dialogue-repair`, WS-07, ports `22250`/`22251`):
  - the first item of `## Amendment 2026-11-30` (the cherry-pick of `48c52c67` from `rescue/plan-139-48c52c67`) and its second item (PLAN-139 L3-M1);
  - the whole PLAN-139 residue (`landings/PLAN-139.md` § Residue 1 to 3, except the view and row cases) and the PLAN-138 residue (L3-1, L3-2, L3-3, L3-4, L3-7, L3-8, L3-10, L3-11);
  - the `h) chat` under a queued revision (PLAN-139 1.4), with the plan-decision and epic-decision routes in `WorkActionsClient.chatRoutes`.
- **PLAN-140 now holds only the places, four deliverables** (body numbering kept):
  - **D1, the decision's chat**, as the body and `## Re-Grounding 2026-11-25` say: the key advertised (the note at `14-transcripts-decisions.adoc:17,253` removed), `operator.decision.chat_wait` added to both packs (documented `:451`, absent from every pack at `90f915ef`), the held prompt (`:257`), tests that do not hard-code the decision kinds. `WorkActionsClient.chatRoutes` gains the entry, workspace and machine decision subjects (`ChatRoutes.java:94-130`); the plan and epic decision routes are PLAN-225's and are reused.
  - **D3, the start's chat:**
    - `ChatDialogue` replaced by the shared dialogue (`StartDialogue.java:306` → `openChat` `:849`, `new ChatDialogue` `:861`); `ChatDialogue.java` deleted;
    - only the terminal-only `start.chat.*` keys deleted (`start.en.properties:238-251` and de); `start.chat.waits_title` (`:252`), `start.chat.start_follow_up` (`:279`) and `start.chat.subject/waits/proposed/stored` stay;
    - the seven pm-api orphans deleted: `control.ChatTurnResource`, `ChatProposalResource`, `ChatScope`, `ChatState`, `ChatRole`, `start.StartChatResource`, `FollowUpProposalResource`, with `StartChatResourceTest` and `FollowUpProposalResourceTest`; their other users `StartStateResource`, `StartCodecTest`, `StartContractTest`, `ControlCataloguesTest` follow (`git grep -lw` at `90f915ef`);
    - the PLAN-161 m5 poll (`StartApi.java:157`, `parkNanos` without an interrupt check) stops on interrupt, with one test;
    - **`role_unqualified` on the mock's `ChatRegistry`** (the finding of 2026-11-14): the mock can refuse opening a chat because no role qualifies, answered with `control.chat.unqualified` (`control.en.properties:259`, de `:259`), replacing `StartStateResource.CHAT_ROLE_UNQUALIFIED` (`:91`); a scenario uses it; the terminal prints the line. If the B1 contract has no refusal code for it, stop and ask.
    - Done-when grep: `git grep -nw ChatDialogue -- pm-operator pm-api` is empty (at `90f915ef` it finds `ChatDialogue.java:37,61`, `StartDialogue.java:861`, `StartDialogueTest.java:830`) (evidence order: `none`).
  - **D4, the menus**, rescoped as `## Re-Grounding 2026-11-25` says (`ActionMenus.java:132-138,255,275`, `OperatorActions.chatAboutEnded :98-102`): tests for the key in the row menu and the ended menu, and the views that lack the key. **Plus the view and row evidence gap** of `landings/PLAN-139.md` § Residue 3: the origin, paused and unscheduled cases of the queued revision on the plan view and the overview row (`PlanViewLevel.java:230,498`, `ProjectWorkLevel.java:245-247`), and its removal on refusal and on lapse, each a test that fails on a revert of the line it pins (evidence order: `test-first`). The unscheduled text itself is fixed by PLAN-225 (`48c52c67`).
  - **D5, evidence and documents:** `DecisionChatIT` (new), the start chat case in the existing ITs, `screen-captures/PLAN-140.txt` in `en` and `de`; under ADR 002 no restated key rows in `14-transcripts-decisions.adoc` or `22-texts-actions.adoc` (link the packs, a key not yet built goes to "Texts to add"); `doc/design/terminal-client/26-cleanup.adoc:50` "frees 1.8 GB" written as the console formats the fixture's `1997956704` bytes (`## Amendment 2026-11-28`).
- **Body D2 (the review and decomposition chats) stays blocked and out:** the runtime specification still names no address for them (`ChatRoutes.java:27-28`).
- **Size, stated honestly: four deliverables, about 40 code files and 4 design documents, 10 of them deletions** (`ChatDialogue.java`, the seven pm-api types, `StartChatResourceTest`, `FollowUpProposalResourceTest`). Over the 15-file guard; the operator accepted this size for one plan. Above 100 files or 20k lines, stop and ask for a split before pushing.
- **Expected Surface (replaces the body's list):**
  - OBSERVED, present at `90f915ef`: `pm-operator/.../AnswerCommand.java`, `actions/WorkActionsClient.java`, `OperatorActions.java`, `actions/ActionMenus.java`, `actions/ActionsMenu.java`, `StartDialogue.java`, `StartApi.java`; `ChatDialogue.java` (deleted); `pm-api/.../start/StartStateResource.java`; the seven pm-api types (deleted); `pm-mock-runtime/.../runtime/ChatRegistry.java`; `pm-api/.../messages/operator.{en,de}.properties`, `start.{en,de}.properties`; tests `AnswerMultipartTest`, `transcript/AnswerDialogueIT`, `StartDialogueTest`, `StartApiTest`, `actions/ActionMenusTest`, `overview/OverviewActionsMenuTest`, `overview/ProjectWorkLevelTest`, `planview/PlanViewLevelTest`, pm-api `StartCodecTest`, `StartContractTest`, `control/ControlCataloguesTest`, `StartChatResourceTest` and `FollowUpProposalResourceTest` (deleted); `doc/design/terminal-client/14-transcripts-decisions.adoc`, `18-starting.adoc`, `26-cleanup.adoc`.
  - OBSERVED, absent at `90f915ef`, created by this plan: `pm-operator/src/test/java/de/planmarshall/operator/transcript/DecisionChatIT.java`, `pm-operator/src/test/resources/screen-captures/PLAN-140.txt`.
  - HYPOTHESIS: `WorkActionDialogue.java`, `WorkChatDialogue.java` (the decision chat's leave and held outcome), `control.{en,de}.properties`, `decisions.{en,de}.properties`, one mock scenario JSON and one mock test for `role_unqualified`, `doc/design/terminal-client/22-texts-actions.adoc`, `28-chat.adoc`.
  - Leaves the surface (now PLAN-225's): `ChatStreamFollower.java`, `ChatRevisionText.java`, `StartPrompt.java`, `ActionSupport.java`, `WorkChatDialogueTest.java`, `ChatStreamFollowerTest.java`, `ChatRevisionTextTest.java`, `transcript/ChatKnowsIT.java`, `screen-captures/PLAN-138.txt`.
- **Dependencies and Sequencing:**
  - **Dependency order: PLAN-225** (strict order; it builds the routing and the repaired dialogue this plan opens), and through it on PLAN-220.
  - **Never beside PLAN-219** (5 shared files: `start.{en,de}.properties`, `StartContractTest.java`, `StartDialogue.java`, `StartDialogueTest.java`).
  - **PLAN-224: 5 shared code files** (`AnswerCommand.java`, `StartApi.java`, `actions/WorkActionsClient.java`, `operator.{en,de}.properties`): at the bar; the orchestrator decides at the emit whether they run together.
  - **PLAN-44: 5 shared** if `WorkActionDialogue.java` changes (`AnswerCommand`, `ActionMenus`, `WorkActionDialogue`, `operator.{en,de}`), else 4.
  - Below the bar: PLAN-202 (`ChatRegistry.java`, `control.{en,de}`), PLAN-207 (`control.{en,de}`), PLAN-193 (`start.{en,de}`; both keep `start.chat.subject/waits/proposed/stored`, whichever lands second rebases), PLAN-213 (`ChatRegistry.java`).
- **Ports** stay `21400`/`21401`.
- **Standing Constraints, refreshed (replace the body's list where they differ):**
  - Build and test through Maven only (`CLAUDE.md`). At the head: `./mvnw -pl pm-api,pm-mock-runtime,pm-operator verify -am`; the same with `-Pintegration-tests`; with `-Pcoverage` (minimum 80 %); the full `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
  - Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
  - PLAN-220 and PLAN-225 have landed before this plan starts; if `noticeWithoutCursorControl` is red at the head, stop and report.
  - Never run `pm-operator` in the agent's own shell (`PM-SEC-3`); the terminal check runs through `ScreenCaptureIT`, and a harness that cannot type is a blocker, never a skip.
  - Tests never read documentation (ADR 002); no design `#texts` section gains a table row.
  - ZERO Sonar findings on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`.
  - **The merge rule** (`CLAUDE.md`, Git Workflow): the lane merges its own pull request once the gates hold: every review thread replied to and resolved (a bot reply that says it is not marking a finding as addressed keeps it open until answered); one CodeRabbit review on some head; build and Sonar green. This replaces "merge on the operator's word only" of the body. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
  - If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses. This replaces "stop and ask the operator" of the body.
  - **Commit each red test before its fix**, review fixes included.
  - **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`). A change needed after that takes the pull request out of the queue first.
  - The landing message states every claim with line numbers re-read at the merged tree and is written into the ledger worktree's inbox, never into the main checkout's (lesson `2026-11-29-22-002`).
- **Emit verdict:** blocked until PLAN-225 lands. Then re-read the D1/D3/D4 anchors at that `main` (PLAN-225 changes `WorkActionsClient.java` and the packs), re-count the PLAN-224 and PLAN-44 overlaps, and emit. Never beside PLAN-219.
- **The epic.md entry** "D-new-1 and the D5 scenarios … stay open, owner PLAN-140" can close (`## Re-Grounding 2026-11-30`, Dropped); the Open Defect "PLAN-139 residue" changes owner to PLAN-225.

## Cleanup Re-Grounding 2026-12-09 (`ui-improvements/cleanup` at `db8b2383`; NOT an emit)

All nine claims re-grounded; no earlier verdict changed. Claims 2 and 3 stay `contradicted` (PLAN-244 #762: `StartDialogue.openChat` :889 now calls `WorkChatDialogue.run(..., KEY_ENTRY, ...)` at :902; `ChatDialogue` is gone), so the spec still needs its re-scope before an emit. The spec is NOT obsolete: D1 and D2 are still open (`WorkActionsClient.chatRoutes` :639-645 knows plan, epic and entry only; the `ChatRoutes` decision builders :121 have no caller; `operator.decision.chat_wait` is in no pack; `DecisionChatIT` and `screen-captures/PLAN-140.txt` do not exist; `26-cleanup.adoc:50` says "frees 1.8 GB", :71 "frees 1.7 GB"), and every D6 residue is still present (`control.chat.wait_ended` in `control.{en,de}.properties:268`, `start.de.properties:43` `start.chat.subject`, the `link("chat")` null-assertions at `StartContractTest:217,227` and `StartScenarioTest:818,863,878`, the dead `StartApi` chat surface). Anchors that moved: `decision.chat.answered` is printed at `WorkChatDialogue.java:920` (not :889), `control.chat.wait_ended` is at :268 (not :267), and the `operator.*.properties` anchors :377 and :541 must be re-read (#775 added 8 lines to those packs). `decision.chat.closed_elsewhere_no_device` already exists (`decisions.{en,de}:94`, not built by this plan; the operator's decision f2 says not to use it). The declared Expected Surface is intact (every file exists except the two this plan creates).

## Re-Scope 2026-12-09 (the operator, handle-open Q3 "1"; at `main` `7811d888`; binds over the Objective, the Deliverables, the Claim Labels, the Expected Surface and every earlier note where they differ)

The operator chose to re-scope this plan so it can be emitted without waiting for the engine. What changed:

- **Contradicted claims rewritten.** Claims 2 and 3 now state the shipped code (PLAN-244 #762): `StartDialogue.openChat` (`:889`) runs `WorkChatDialogue.run(..., KEY_ENTRY, ...)` (`:902`), and `ChatDialogue.java` is gone. Both are re-read and stamped `corroborated`; the other seven claims keep their verdicts.
- **Deliverable 2 (the review's and the decomposition's chat) is PARKED**: it waits on the engine's chat contract (`briefs/engine-chat-contract-work-package.md`, the operator's direct session in `pm-mcp-core`; decision 6 of 2026-11-23). Its text moved to `## Parked` unchanged, and `ReviewDialogue.java`, `DecomposeCommand.java` and `EpicDecompositionDialogue.java` left the Expected Surface with it. It returns as its own spec once the engine contract exists; nothing is staged now.
- **Deliverable 3 stays a stub** (the start chat moved to PLAN-244, shipped).
- **Live deliverables, numbering unchanged so that every later note keeps its reference: 1 (the decision's chat), 4 (`h) chat` in the menus and the ended views), 5 (evidence and documents; the screen captures and the IT case no longer include a review scope choice), 6 (the start chat's residue).** Four live deliverables, under the cap of six.
- **Verify-first.** Before deliverable 1 re-read `AnswerCommand.java` at the then-current head (it offers no `h) chat` today: a grep for the key finds nothing, re-read 2026-12-09); `PLAN-123` and `PLAN-124` have landed. The anchors of deliverable 6 moved: `decision.chat.answered` at `WorkChatDialogue.java:920`, `control.chat.wait_ended` `:268`, `operator.*` `:377`/`:541` (re-read them).
- **Overlap.** The plan shares `doc/design/shared/work-actions.adoc` with the running PLAN-74 (documents only, never a block); the staged plans PLAN-30, PLAN-44 and PLAN-79 share `AnswerCommand.java` and the operator packs and are not running.

## Parked

The text below was deliverable 2 of this plan until 2026-12-09. It is NOT part of the run; it becomes its own spec after the engine's chat contract exists.

2. **The review's chat and the decomposition's chat**
 - What:
   - `h) chat` in the review asks its scope, `1) this item ←   2) the whole register`, and opens the chat with that scope; an accepted change becomes the item's disposition or rewrite
     (`ReviewDialogue` opens the whole epic's chat whatever the choice today); the decomposition's `h) chat` opens the chat of the draft; both end with their review or draft.
   - The addresses of these two chats follow the operator's answer to O10; until then this deliverable is blocked.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Tests assert the item scope is the one requested, a register scope the other, an accepted change lands on the item, and the chat ends with the review (evidence order: `test-first`).

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-140-cli-chat-places.md
```

## Write-Boundary

The session touches only its own repository source and tests and creates NO file under `.plan/orchestrator/` other than its
own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

## Operator Decisions 2026-11-10 (Amendment)

Recorded in the epic's decision log (AskUserQuestion, 2026-11-10). They settle the open points above and supersede any text here that differs.

- **Review and decomposition chats (O10):** own addresses, as PLAN-132 records; this plan follows them.

## PLAN-127 Landing Residue (Amendment 2026-11-13)

- `AnswerCommand` line refs are stale since `98cea294` (no `chat` yet: the PLAN-140 premise holds). `EpicCommand` chat now at `:699`,
  `PlanCommand` chat at `:799`, `ActionSupport.chat` at `:350-386`. The EOF contract (`StartPrompt.StartLeftException`) and the
  `readOwnWords`/`clarified` path are shared with the answer verb.

## PLAN-134 Landing Residue (Amendment 2026-11-14)

PLAN-134 (#428, `7adb56c2`) landed without its fixtures and with open review findings. The operator's
routing on 2026-11-14 folds all of PLAN-134's mock residue into this plan. Do it as **D-R134** before the CLI
deliverables, in the same commit stream as the `role_unqualified` work on `ChatRegistry`, which edits the same files.
Line refs are at `7adb56c2`: CR = `pm-mock-runtime/.../ChatRegistry.java`, ME = `.../MockRuntimeEngine.java`.

1. **Scenarios (PLAN-134 D5, not shipped).** Extend `running-work.json` and `fully-onboarded.json` with:
   - a plan with a running task, and narrative events on it;
   - a plan decision chat that carries a revision proposal;
   - an ended plan;
   - knows and narrative for an epic and an entry.

   All of it must pass the load validation. PLAN-136, PLAN-137 and PLAN-139 consume these fixtures. Until they
   exist, their browser and PTY checks drive the events through `/mock/broadcast`.
2. **D-new-1 (m2 from PLAN-133, not shipped).** `applyChatProposal` (ME:918-931) only bumps an epic's rows or
   draft revision. Make it apply `after`, and update `ChatProposalsTest:216-232`.
3. **Race test.** Add a test for the replaced-worker race. The fix shipped untested: the check and replace in
   `playFailure` happen under one lock (CR:688-699).
4. **Review findings left unfixed (CodeRabbit "not marking addressed"), each with a test:**
   - **M1.** `scope.ended` does not close the revision window. `revisionWindowOpen` (ME:994-1014) ignores
     `planActivities`. A revision accepted from that plan's decision chat queues and never settles. It must be
     refused as lapsed. Thread 4573728016.
   - **m1.** `plan.paused`, whose state is `pausing`, is narrated as `paused` (CR:1195-1198). The later real
     `paused` is then deduplicated away (CR:1166). Thread 4573726390.
   - **m2.** `planFor` (ME:1024-1038) binds an epic or entry decision `X/Q-9` to a plan named `X` by id prefix.
     Thread 4569017923.
   - **m4.** An infeasible task outcome is narrated as done (CR:1115-1117).
   - **m5.** A `chat.proposal` ACCEPTED sent through `/mock/broadcast` (CR:1885-1897) skips `revisionRefusal`. It
     also overwrites a queued revision and can throw an NPE that the IOException-only catch at CR:1791 does not catch.
5. **Operator decision 2026-11-14, REFUSED stays rejectable.** A proposal refused for no plan, a passed boundary or
   a failed check must accept `reject`. Today `answer` (CR:1618) needs `isOpen()`, which is true for OPEN only
   (`ChatProposal:103`). Extend `isOpen()` to REFUSED for reject only. Thread 4573384117. The contract text lives in **pm-mcp-core**
   `doc/specification/state-catalogue.adoc` § `chat-proposal-states` (epic Open Item "chat proposal contract"),
   not in this repo.
6. **Operator decision 2026-11-14, the conflict and lapse notice gets a line key.** pm-mcp-core
   `state-catalogue.adoc` § `chat-proposal-states` says conflict and lapse are "told by a notice", but its closed
   `chat.line.*` table (§ `chat-narrative`) has no key for it. The key is named there first (epic Open Item
   "chat proposal contract"); this plan mirrors the named key.
   - Add the key to the catalogue and to `control.en/de.properties` (`ChatMessageKeysTest`).
   - Emit it as a notice turn on a conflict and on a lapse.
7. **Test pins PLAN-134 left out.** For apply, refuse, lapse, chat-end and decision, assert `plan.revision_queued`,
   the overview row, `activity.changed` and their order. Today only accept is pinned (`ChatRevisionQueueTest:100-128`).
   Assert "reject still taken" per refusal, and add a test for "another subject".
8. **Narrative completeness (PLAN-134 D1/D2 partly shipped):**
   - the "pull request merged" line;
   - epic and entry lines (`row_*`, `source_*`, `auto_changed`);
   - knows for epics and entries beyond `description` (ME:952-953): sources, rows, items;
   - pins for native `decision.opened` and for pausing.
9. **Smaller items:**
   - The hard-coded hold `H-1` in later plan replies (`ChatScripts:51,148-152`).
   - No `instance.changed` is emitted on an applied revision (CR:1318-1329).
   - Check against the contract that re-sending `chat.turn.completed` per notice extension is allowed (CR:602-622).

This is about 9 items, which breaks the ~6 scope guard. If the plan grows past it, split D-R134 into its own PR
first. It must land before PLAN-136, PLAN-137 and PLAN-139 need the fixtures.

## PLAN-162 Landing Note (Amendment 2026-11-15)

PLAN-162 (#444, `6b97acd2`) edited `MockRuntimeEngine.java` (+252), `ScenarioLoader.java` (+159) and `running-work.json` (+396), so every `ME` line above moved,
by +44 where the landing was read: `applyChatProposal` 918 to 962, `revisionWindowOpen` 994 to 1038, `planFor` 1024 to 1068. `ChatRegistry.java` is unchanged, so the `CR`
refs hold. Item 4, m5: the broadcast handler now calls `chatRegistry.handleBroadcast` first and then `applyStateEffectOf`, which can answer 400 `invalid_arguments`;
re-verify the order before editing. The loader runs `validatePlanChanges` on every scenario: a fixture of item 1 (an ended plan, a plan with chat) that names a `change`
for a captured plan stays consistent with that plan's `plan_changes` entry. `PLAN-163` D0 (staged) corrects the `fix-relay` fixture in `running-work.json`; item 1 edits
the same file: do not run them at once. (`landings/PLAN-162.md`.)

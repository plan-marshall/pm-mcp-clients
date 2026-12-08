# PLAN-244: The Start's Chat in the Shared Dialogue, and the Old Start-Chat Types Gone (Part A of PLAN-140)

epic: ui-improvements
workstream: WS-07

> Staged plan spec, one shippable unit of work, ready for hand-off on the `runbook` lane. Split out of PLAN-140 on the operator's word of 2026-12-07
> (handle-open item 19, "1"; decision (f) of 2026-12-06: two plans, the start's chat first). PLAN-140 keeps the decision's chat, the menus, the evidence
> and the folded residue (Part B). This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief. **It adds no dependency.**
> Not emitted: the emit is the operator's word, and it follows the running PLAN-241 (see Dependencies and Sequencing).

## Objective

The terminal's start chat is the last place that runs its own dialogue: `StartDialogue` opens `ChatDialogue`, which ends the chat on an empty line and keeps its
own `start.chat.*` texts, while the plan's and the epic's chat run the shared dialogue (`WorkChatDialogue`). This plan runs the start's chat, for a new plan and for
a new epic, in the shared dialogue, deletes `ChatDialogue` with the terminal-only texts it used and the seven `pm-api` chat types nothing else uses, and makes the
poll of the start's chat stop on an interrupt.

## Deliverables

Specification: `doc/design/terminal-client/18-starting.adoc` § `#chat`; `doc/design/shared/starting-work.adoc` § `#chat`; `doc/design/terminal-client/28-chat.adoc`.

1. **The start's chat runs in the shared dialogue**
 - What:
   - `StartDialogue` (`:898`, `new ChatDialogue(...)`) opens the shared dialogue instead: `h) chat` at `start.sources` and `start-epic.sources` is offered once a source is stored and
     each source from outside the machine is screened, for a plan and for an epic, never for a recipe; the proposals are a rewrite of or an addition to the description, stored
     through `start.store-description`, never another source; an empty first line leaves the chat and keeps it (the old dialogue ended it).
   - `WorkActionsClient.chatRoutes` (`:645-647`) knows the entry subject: it gains the entry case beside plan and epic, so the shared dialogue reaches the entry's chat (the decision
     subjects are PLAN-140's, not this plan's).
   - The poll of the start's chat (`StartApi.java:157`, `LockSupport.parkNanos` in the reply wait, up to 600 reads) stops on an interrupt instead of running on.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - Tests assert the offering rule (a stored source and a screened outside source offer the key; a recipe does not), an untrusted source marked as such, the stored description, and that an
     empty first line leaves the chat and keeps it (evidence order: `test-first`).
   - A test interrupts the thread that waits for a start-chat reply and asserts the wait ends without the next read (evidence order: `test-first`).
   - A test asserts `WorkActionsClient` reaches the entry's chat routes (evidence order: `test-first`).
2. **The old start-chat types and texts leave**
 - What:
   - Delete `ChatDialogue.java` and only the terminal-only `start.chat.*` keys it used (`start.en.properties:243-256` and the German pack: heading, subject_new, you, you_line, role_line,
     prompt, proposal, before, after, accept_prompt, kept, ended, untrusted, open). Keep `start.chat.subject`, `waits`, `proposed`, `field`, `stored` (`:43-47`, the web app reads them),
     `role_unqualified` (`:48`, decision (f3) of 2026-12-06: it stays as it is; `StartCatalogueTest.java:84`), `waits_title` (`:257`, `StartDialogue` uses it) and `start_follow_up` (`:284`).
   - Delete the seven `pm-api` chat types nothing else uses: `control.ChatTurnResource`, `ChatProposalResource`, `ChatScope`, `ChatState`, `ChatRole` and `start.StartChatResource`,
     `FollowUpProposalResource`, with `StartChatResourceTest` and `FollowUpProposalResourceTest`; their remaining users follow (`StartStateResource` and its `chat` component, whose
     factory call is `StartRegistry.java:1268`; `StartCodecTest`, `StartContractTest`, `ControlCataloguesTest`, `StartRendererTest`, `StartDialogueContractTest`, `StartCatalogueTest`).
   - `StartStateResource.CHAT_ROLE_UNQUALIFIED` stays (decision (f3)).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core
 - Done when:
   - `git grep -nw ChatDialogue -- pm-operator pm-api` finds no line (evidence order: `none`).
   - `git grep -nw "StartChatResource\|FollowUpProposalResource\|ChatTurnResource\|ChatProposalResource\|ChatScope\|ChatState\|ChatRole" -- pm-api pm-operator pm-mock-runtime` finds no line outside
     the types that remain by decision (evidence order: `none`).
   - The catalogue tests hold at the head: every remaining `start.chat.*` key is defined in English and German and used (evidence order: `none`).
3. **Evidence and documents**
 - What:
   - The start chat case in the existing PTY test `ChatDialogueIT` (`transcript/`), and screen captures in `en` and `de` saved as `pm-operator/src/test/resources/screen-captures/PLAN-244.txt`:
     the offer at `start.sources`, a proposal with its read-back, the empty first line leaving the chat.
   - `doc/design/terminal-client/18-starting.adoc` § `#chat` says the chat runs in the shared dialogue and that an empty line leaves it; `doc/design/web-app/chat.adoc` is read for the lines that name the
     deleted `pm-api` types and corrected where it does. Under ADR 002 no design `#texts` section gains a restated key row: link the packs.
 - Persona: plan-marshall:persona-module-tester
 - Skills: pm-dev-java:junit-core, pm-dev-java:junit-integration, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - The IT passes with `-Pintegration-tests` and asserts the screen of the start chat in both locales (evidence order: `test-first`).
   - The two design documents name no deleted type and no deleted key (evidence order: `none`).

## Standing Constraints

- Build and test through Maven only (`CLAUDE.md`). At the head: `./mvnw -pl pm-api,pm-mock-runtime,pm-operator verify -am`; the same with `-Pintegration-tests`; with `-Pcoverage` (minimum 80 %); the full
  `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed. Run that command yourself, as written: the build server's `quality-gate` runs plain `./mvnw verify`, so a green
  `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- No new dependency or plugin. Test input data from `Generators` with `@EnableGeneratorController`; expected catalogue text literal; every new text in English and German; never catch or throw generic
  `Exception`/`RuntimeException`; package-private over public; no `System.out`/`System.err` except where a CLI writes its own output; no shims, no deprecation cycle (pre-1.0).
- New code obeys `RawEscapeGuardTest` (every glyph a `Glyphs` constant, no raw `ESC[`), `LiteralTextGuardTest` (every text a catalogue key in en and de) and `TestSourceRulesTest`; it does not repeat the JLine
  paths PLAN-240 left unconverted under `LANG=C` (`StartPrompt.SUFFIX`, `ChatStreamFollower`'s `▶`).
- Never run `pm-operator` in the agent's own shell (`PM-SEC-3`); the terminal check runs through `ScreenCaptureIT` (`27-tui-testing.adoc`), and a harness that cannot type is a blocker, never a skip. Tests never
  read documentation (ADR 002).
- Ports: mock web port 22440 (`20000 + 10 × 244`), app port 22441; never stop or reuse a process this worktree did not start.
- Write-set discipline: the main checkout is never edited; only the session's own worktree and branch.
- The merge rule (`CLAUDE.md`, Git Workflow): the lane merges its own pull request once the gates hold: every review thread replied to and resolved, one CodeRabbit review on some head, build and Sonar green. If
  CodeRabbit refuses on quota, wait out the window and trigger it once more; ask the operator only if it still refuses. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
  Commit each red test before its fix. No commit after the pull request enters the merge queue (lesson `2026-11-29-22-003`). The landing message is written into the ledger worktree's inbox, never into the
  main checkout's (lesson `2026-11-29-22-002`).
- ZERO Sonar findings (the operator, 2026-11-05): 0 open new-code issues (project `plan-marshall_pm-mcp-clients`), every open issue fixed in a commit of THIS pull request; state `sonar_open_new_issues=N` in the
  landing message (`unknown` for a failed read, never `0`); a dismissal needs the operator's word; no `NOSONAR`.
- Size: three deliverables, about 25 code files and 2 design documents, 9 of the files deletions (`ChatDialogue.java`, the seven `pm-api` types, their two tests). Over the 15-file guard on purpose; above 100 files
  or 20k lines, stop and ask for a split before pushing.

## Claim Labels

- OBSERVED: `StartDialogue` opens the old dialogue — `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java:898` (`new ChatDialogue(api, prompt, kind, project).run(entryId, api.openEntryChat(entryId))`)
- OBSERVED: `ChatDialogue` ends the chat on an empty line — `pm-operator/src/main/java/de/planmarshall/operator/ChatDialogue.java:84-92`
- OBSERVED: the poll loop does not check the interrupt flag — `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java:157` (`LockSupport.parkNanos(replyWait.pause().toNanos())`)
- OBSERVED: `WorkActionsClient.chatRoutes` knows plan and epic only — `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java:645-647`
- OBSERVED: the seven `pm-api` types have no user outside each other, their tests and `StartStateResource` — `git grep -lw` over `pm-api pm-operator pm-mock-runtime pm-relay pm-exec` at `616e64c6` (users: `StartCodecTest`, `StartContractTest`, `ControlCataloguesTest`, `StartChatResourceTest`, `FollowUpProposalResourceTest`, `StartStateResource`)
- OBSERVED: the terminal-only `start.chat.*` keys are `start.en.properties:243-256`; `:43-48`, `:257` and `:284` are kept — read at `pm-api/src/main/resources/messages/start.en.properties`
- HYPOTHESIS: the shared dialogue reaches the entry's chat once `chatRoutes` has the entry case, with no further change to `WorkChatDialogue` — confirm/refute at `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java` § subject handling and `pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java` § `entry` (verify-at-outline)
- HYPOTHESIS: no web consumer reads the `chat` link or component of `StartStateResource` (`StartStateResource.java:425-427`); dropping it changes the start state's links — confirm/refute at `pm-web-app/src/lib/api/client.ts` § start state and `pm-api/src/main/java/de/planmarshall/api/start/StartStateResource.java` (verify-at-outline; if the web app reads it, stop and report before deleting)
- HYPOTHESIS: the German `start.chat.*` keys mirror the English ones one to one — confirm/refute at `pm-api/src/main/resources/messages/start.de.properties` (verify-at-outline)
- Verify-first clause: PLAN-241 (running) edits `StartDialogue`, `StartPrompt`, `WorkChatDialogue`, `ChatStreamFollower` and `operator.{en,de}.properties`; re-read every anchor above at the then-current `main` before scoping, and settle the three HYPOTHESES.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ChatDialogue.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartApiTest.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartRendererTest.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueContractTest.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatDialogueIT.java` — present at `616e64c6`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-244.txt` — absent; created by this plan
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/StartStateResource.java` — present at `616e64c6`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/StartChatResource.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/FollowUpProposalResource.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ChatTurnResource.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ChatProposalResource.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ChatScope.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ChatState.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ChatRole.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/start/StartChatResourceTest.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/start/FollowUpProposalResourceTest.java` — present at `616e64c6`; deleted by this plan
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/start/StartCodecTest.java` — present at `616e64c6`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/start/StartContractTest.java` — present at `616e64c6`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/control/ControlCataloguesTest.java` — present at `616e64c6`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/StartCatalogueTest.java` — present at `616e64c6`
- OBSERVED: `pm-api/src/main/resources/messages/start.en.properties` — present at `616e64c6`
- OBSERVED: `pm-api/src/main/resources/messages/start.de.properties` — present at `616e64c6`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java` — present at `616e64c6` (the `StartStateResource.of(...)` call at `:1268`)
- OBSERVED: `doc/design/terminal-client/18-starting.adoc` — present at `616e64c6`
- OBSERVED: `doc/design/web-app/chat.adoc` — present at `616e64c6`

## Dependencies and Sequencing

- Depends on: PLAN-225, PLAN-241
- Dependency notes (staged 2026-12-07): PLAN-225 (landed, #677) repaired the shared chat dialogue this plan moves the start's chat into; PLAN-241 (running) is declared too: it shares `StartDialogue.java` and the packs, and the operator's order is PLAN-241, then this plan, then PLAN-140.
- Overlaps with:
  - `PLAN-241` (running): `StartDialogue.java`, `StartPrompt`, `WorkChatDialogue`, `ChatStreamFollower`, `operator.{en,de}.properties`; this plan shares `StartDialogue.java` and the packs with it: emit after PLAN-241 lands.
  - `PLAN-140` (Part B, staged): `WorkActionsClient.java` and `operator.{en,de}.properties`; this plan runs first and PLAN-140 rebases on it.
  - `PLAN-48` (staged): `operator.{en,de}.properties`.
  - `PLAN-193` (D1 live): `start.{en,de}.properties` (both keep `start.chat.subject/waits/proposed/stored`; whichever lands second rebases).
- Adjacent to: the decision's chat, the menus and the review and decomposition chats stay with PLAN-140 and stay untouched here.

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-244-cli-start-chat-dialogue.md
```

## Write-Boundary

The session touches only its own repository source and tests and creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

# PLAN-228: Terminal: The Routed Refusal Minors, One Kind Word, and the Terminal Chat's Trace

epic: ui-improvements
workstream: WS-05

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-30 to split PLAN-224: PLAN-224 keeps its deliverables 1, 2 and 5, and its deliverables 3 and 4 become this sibling plan, which runs after PLAN-224. The items themselves were routed to "PLAN-42a D0" by the operator's decision Q-24 of the handle-open run (epic.md, Decisions 2026-11-29 "HANDLE-OPEN OVER EVERY OPEN ITEM") and by markers of 2026-11-29 in epic.md. Its sources are `landings/PLAN-174.md`, `landings/PLAN-184.md`, `landings/PLAN-189.md`, `landings/PLAN-191.md`, `landings/PLAN-201.md` and `landings/PLAN-138.md`. Grounded at `origin/main` `90f915ef`.
> This spec is SELF-SUFFICIENT. Line numbers are at `90f915ef`. `pm-operator`, `pm-api` and `doc/` have not changed since `ae80c281` (#653 touched `.plan/` only), so the numbers equal PLAN-224's. PLAN-224 merges the parked branch `feature/42-cli-verb-modes-and-help` first, and that merge moves lines in `PlanCommand.java` (`:564` becomes `:595` on the branch), `doc/Traceability.adoc` and `operator.{en,de}.properties`. Re-anchor every line at the head this plan starts from.
> **Re-grounded 2026-12-02 at `origin/main` `b7d5892f`** (PLAN-224 #676 and PLAN-229 #678 merged; PLAN-222, 223 and 220 too). Every claim below still holds; the lines moved as follows. Re-read each at the head you start from, and treat these as pointers.
> - Deliverable 1 (a): `EnrolHarnessCommand` declined line `:122`; `ConfigCleanupCommand.java:436` (stdout, exit 1) unchanged, and the two further `ConfigCommand.NO_SETTING` prints at `:465` and `:470` sit beside the exit-3 stop (`:457-461`, stays on stdout) and the `RECORD_KEPT` path, so read their exit code before moving one; `RolesCommand` declined line `:359`. `ConfigCommand` and `AcceptEditCommand` already print to stderr (PLAN-224), except `ConfigCommand.java:755` (`change.out()`, the `applyAgain` refusal): decide it against `03-dialogues.adoc#refusals` and report it.
> - (b): `AnswerCommand` 404 `:170`, `ProjectCommand` `:120` and `:588` (already stderr, still "not found" by status). **`ReportsCommand` already words a 404 by its body** (PLAN-224: `:283-290` for `reports read`, `:344-349` for `reports open`, a bare 404 keeps `operator.reports.not_found`): that is the pattern to follow for `AnswerCommand` and `ProjectCommand`, not a second deliverable.
> - (c) `CleanupCommand.java:1213,1229` and `operator.en.properties:749,756` (was `:748,755`). (d) `StartApi.java:400`. (e) `WorkActionsClient.java:260` (the second parse), `PlanSettingsUpdateResult.java:83`, `ControlDialoguesTest.java:1040,1061,1664-1665` unchanged. Deliverable 2 (a): `PlanCommand.java:623` (was `:564`), `FindCommand.java:222`, `StatusCommand.java:329,490,550`, `EndedWorkLevel.java:170`, `ProjectWorkLevel.java:183,211`, `EpicCommand.java:275,310`, `OverviewCatalogueTest.java:75-76`; (b) `EpicViewFormatting.java:167-168`, `EpicViewLevel.java:367`, `EpicViewLevelTest.java:208`; (c) `doc/Traceability.adoc:153-160`.
> - `RefusalStreamTest` (+3 lines) and `ConfigCommandTest` (+42) changed on `main`: re-read them before adding cases. PLAN-229 made the test classes run in parallel (`junit-platform.properties`): a test that sets a global (a property, a stream, a locale) takes the `@ResourceLock` its siblings use.
> - **Overlap, now:** PLAN-225 (RUNNING) shares `actions/WorkActionsClient.java` and `operator.en.properties` (2 code files, under the bar); whichever merges second merges `main`. PLAN-140 (staged) shares four code files. PLAN-224's landing names more minors of its own (`landings/PLAN-224.md`, Open Defects in `epic.md`); they are NOT taken here unless the operator says so.

## Objective

The landings of PLAN-174, PLAN-184, PLAN-189, PLAN-191, PLAN-201 and PLAN-138 left minor findings in the terminal client. On 2026-11-29 the operator routed them to the D0 of PLAN-42a (PLAN-224). On 2026-11-30 the operator moved them out of PLAN-224 into this plan, so that PLAN-224 stays the parked-branch merge plus help.

This plan:
- makes the remaining refusals of the one-shot verbs follow `03-dialogues.adoc#refusals` (stderr, one rendering of a 404, the catalogue's text before the runtime's English) and closes the `plan settings` and review-register minors (deliverable 1);
- gives both clients one kind word (`common.kind.*`), removes the second "next launchable" rule, tests the epic's wait reasons and traces the terminal chat under PM-WF-24 (deliverable 2);
- shows the corrected cleanup confirmation on screen through the existing PLAN-174 capture set (deliverable 3).

## Deliverables

Read first:
- `landings/PLAN-174.md` (L1-3, L1-4, L3-3, L3-5, L3-7, L3-9), `landings/PLAN-184.md` (L3-2 to L3-4), `landings/PLAN-189.md` (L3-3), `landings/PLAN-201.md` (L3-2, L3-9), `landings/PLAN-191.md` (L3-3, L3-4), `landings/PLAN-138.md` (PM-WF-24, "Untouched surface files");
- `doc/design/terminal-client/03-dialogues.adoc#refusals` (`:266-269`), `doc/design/shared/texts-and-languages.adoc:135`, `doc/design/terminal-client/26-cleanup.adoc:70-78`;
- `doc/adr/002*` (tests never read `.adoc`; design `#texts` sections are link-only).

1. **The refusal minors (was PLAN-224 D3; D-9: PLAN-174 minors; D-76: PLAN-184 L3-2 to L3-4; D-72: PLAN-189 L3-3)**
 - What:
   - (a) **Stdout-then-exit** (PLAN-174 L1-4, beside the `ConfigCommand` and `AcceptEditCommand` sites that PLAN-224 D1 moves to stderr). These sites print a refusal on stdout and then exit 1:
     - `EnrolHarnessCommand` prints `enrolment.harness.declined` (`EnrolHarnessCommand.java:121-124`);
     - `ConfigCleanupCommand` prints `operator.settings.no_setting` and returns `PmOperator.EXIT_FAILURE` (`ConfigCleanupCommand.java:436-438`);
     - `RolesCommand` prints `operator.roles.qualify.declined` (`RolesCommand.java:358-361`).

     Every refusal that exits non-zero prints on stderr, as `03-dialogues.adoc#refusals` says. The `--no-input` stop (exit 3) stays on stdout, as it does in `plan settings`. That covers `EnrolHarnessCommand.java:115-119`, `ConfigCleanupCommand.java:385-387,458-460,465-467` and `RolesCommand.java:347-351`.
   - (b) **One rendering of a 404** (PLAN-174 L1-3, L3-3, L3-9):
     - `DecompositionSupport.notFound` (`DecomposeCommand.java:276`, called with `err` at `:82,129,212`) renames its `out` parameter.
     - It, `AnswerCommand` (`:166-171`; also `:478`, `:506`) and `ProjectCommand` (`:117-122`; also `:587`, `:735`) word a 404 by its body, as `PlanCommand.refuseRead` (`:178-182`) does, and never always as "not found".
   - (c) **`CleanupCommand`** (PLAN-174 L3-5): "Delete?" appears once, as `26-cleanup.adoc:75` shows. Today the preview appends `operator.cleanup.choose.delete_confirm` (`CleanupCommand.java:1229`), and the prompt bar starts with `operator.cleanup.choose.delete_prompt` (`:1213`).
   - (d) **`StartApi`** (PLAN-174 L3-7): `StartActException.message` (`StartApi.java:399-401`) shows the catalogue text of the runtime's code before the server's `message`, so a German screen shows no runtime English.
   - (e) **Settings refusals** (PLAN-184):
     - L3-4: the 400 branch of `WorkActionsClient.updatePlanSettings` (`WorkActionsClient.java:258-264`) parses the body once and reads the reason from the `OperatorRefusedException` it built. `OperatorRefusedException` has no `reason` accessor today (`reason` is a non-argument, `OperatorRefusedException.java:60`), so it gains one, read in the constructor's single parse.
     - L3-3: `PlanSettingsUpdateResult.resultOrNull` (`pm-api/src/main/java/de/planmarshall/api/control/PlanSettingsUpdateResult.java:83`) is annotated `@Nullable`.
     - L3-2: the PLAN-184 `plan settings` dialogue cases (`ControlDialoguesTest.java:1157-1270`) draw their input from `Generators`. Today they sit in the outer class (`:71`, no `@EnableGeneratorController`) and use the literal plan id `"p"`. Moving them into the nested `PlanSettingsBehaviour` (`:1662-1665`, which carries `@EnableGeneratorController`) is one way to do this.
   - (f) **The review register** (PLAN-189 L3-3): `workActionFindings` (`ControlDialoguesTest.java:1040`) asserts that the `findings` arm sends the `findings` register, as `workActionWatches` (`:1061`, `:1077`) asserts its own.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - For (a), (b), (c) and (d), a test pins the stream and the text in English and German, and fails on the current code (`RefusalStreamTest` is the home of the stream tests) (evidence order: `test-first`).
   - For (f), the test fails when the `findings` arm sends `watches`. For (e) L3-4, a test with a 400 body that carries `reason` still shows the reason and fails when the reason is no longer read. Run each once with its mutation and record the run (evidence order: `mutation-after`).
   - `resultOrNull` carries `@Nullable` in the diff. The three PLAN-184 dialogue cases run under `@EnableGeneratorController` and contain no hand-written plan id. `./mvnw -pl pm-api,pm-operator verify -am` passes, and `LiteralTextGuardTest` stays green (evidence order: `none`).
2. **One kind word, the epic's wait reasons, and the terminal chat's trace (was PLAN-224 D4; PLAN-201 L3-2/L3-9; PLAN-191 L3-3/L3-4; D-85's trace: PLAN-138 PM-WF-24)**
 - What:
   - (a) **One kind word** (`shared/texts-and-languages.adoc:135`: `common.kind.<kind>` is "the only kind word of both clients"):
     - `FindCommand.kindOf` (`FindCommand.java:220-223`) formats through `MessageCatalogue.format`, not through `getOrDefault` on the raw template. Its fallback to the wire value gets a test.
     - The other Java readers of `overview.kind.plan|epic` read `common.kind.*`: `EpicCommand.java:275,310`, `PlanCommand.java:564` (`:595` after PLAN-224's merge), `StatusCommand.java:329,490,550`, `overview/EndedWorkLevel.java:170`, `overview/ProjectWorkLevel.java:183,211`.
     - `overview.kind.plan` and `overview.kind.epic` leave both `overview.*` packs (`overview.{en,de}.properties:12-13`). `OverviewCatalogueTest.java:75-76` stops requiring them and adds them to its retired list (`:60-64`).
     - `doc/design/shared/reports.adoc:390` ("the kind of the path's parts uses `overview.kind.*`") names `common.kind.*`. This is a design line that the removal would otherwise leave false; it is a link-line change, and no `#texts` row is added.
   - (b) **The epic's wait reasons:**
     - `waitReasonLine`'s `UNREADABLE` and `HELD` branches (`EpicViewFormatting.java:167-168`) get a test in both locales. Today no test names either branch.
     - `EpicViewLevel.nextLaunchable()` (`:367-375`) has only a test caller (`EpicViewLevelTest.java:208`), and its rule differs from the live one (`WorkActionDialogue.nextLaunchable`, `:527`, reached through `OperatorActions.java:84-85`). It is removed together with its test, so only one rule remains.
   - (c) **PM-WF-24** (`doc/Traceability.adoc:152-160`) traces the terminal chat too:
     - Implementation adds `pm-operator` (`WorkChatDialogue`, `ChatStreamFollower`).
     - Verified by adds `WorkChatDialogueTest` and `transcript/ChatDialogueIT`.
     - These are link lines only, and no test file changes.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - `OverviewCatalogueTest` fails while either key is still in a pack. The `kindOf` fallback test fails with `getOrDefault` restored. The two `waitReasonLine` tests fail with their key swapped (evidence order: `test-first`).
   - `git grep -n "overview\.kind\.\(plan\|epic\)" -- pm-operator/src pm-api/src/main doc/design` finds nothing, and `git grep nextLaunchable -- pm-operator/src/main/java/de/planmarshall/operator/epicview` finds nothing (evidence order: `none`).
   - `doc/Traceability.adoc` and `doc/design/shared/reports.adoc` pass `pm-documents:ref-asciidoc` `verify-links`, and the PM-WF-24 diff is link lines only (evidence order: `none`).
3. **Terminal check: the cleanup confirmation asks once (PLAN-174 L3-5 on screen)**
 - What:
   - Reuse the capture set `pm-operator/src/test/resources/screen-captures/PLAN-174.txt`. Its four `PLAN-174-cleanup-delete-{80x24,120x30}-{en,de}` rows open the console, type `cleanup` and `d`, and show the delete confirmation. No new set is needed.
   - The committed screens `screen-captures/PLAN-174/PLAN-174-cleanup-delete-*.after.txt` show the question twice today: `Delete?` then `Delete? y) yes …` (`-80x24-en.after.txt:22-23`), and `Löschen?` then `Löschen? j) ja …` (`-80x24-de.after.txt:23-24`). They are replaced by the screens of the after-run.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:junit-integration, pm-dev-java-cui:cui-testing
 - Done when:
   - **Terminal check:**
     - Run `ScreenCaptureIT` with the PLAN-174 set before and after deliverable 1 (c), and copy `pm-operator/target/screens/PLAN-174/` to `.plan/temp/terminal/PLAN-228/{before,after}/`.
     - Every delete `.txt` and `.attrs.txt` is read. The after-screens show the question once, in English and German. They contain no raw key, no English on the German screen, and no line cut mid-word at 80 columns.
     - The four committed `.after.txt` files equal the after-run's screens.
     - (evidence order: `none`)

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-api,pm-operator verify -am`;
- `./mvnw -pl pm-operator verify -Pintegration-tests -am` (the screen captures of deliverable 3);
- `./mvnw -pl pm-api,pm-operator verify -Pcoverage -am` (minimum 80 %);
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22280`, app port `22281` (`AGENTS.md` § Ports), if any run needs them. An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** The change is in the terminal client, its texts, its tests and two design/trace link lines. The terminal check of deliverable 3 runs through the screen capture harness (`ScreenCaptureIT`, `doc/design/terminal-client/27-tui-testing.adoc#screen-captures`).
- Never run `pm-operator` in the agent's own shell: the operator gate refuses a coding agent by design (`PM-SEC-3`) and is never worked around.
- If the harness is not available, or cannot type into the console, the terminal Done-when is NOT met. That is a blocker reported to the operator, never a skip.
- **No new dependency or plugin.** Code standards of `CLAUDE.md`: Java 25, no generic `Exception`, JUnit 5 only, no Mockito, input from `Generators` with `@EnableGeneratorController`, the expected catalogue text literal. Every new or changed operator text goes through `MessageCatalogue` into both packs, and `LiteralTextGuardTest` stays green. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file, and no design `#texts` section gains a table row.
- **Keep the change minimal:**
- Only the items named in the deliverables. Each has a source landing; quote it in the commit that carries it.
- Not taken here, even where the code is adjacent:
  - PLAN-174 L1-2 (one-line versus three-line refusals), L2-2 (the guard's exemptions), L2-6 (captures nobody compares), L3-4 (two undeclared behaviour changes), L3-6, L3-8;
  - PLAN-138 L3-1 to L3-11 (PLAN-140's);
  - the web's retired-key list (`pm-web-app/src/lib/i18n/catalogue.test.ts:47-57`).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved; a bot reply that says it is not marking a finding as addressed keeps that finding open until it is answered;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **The size:** about 40 files (18 production, about 15 tests, 4 packs, 2 adoc, 4 capture screens). Above 100 files or 20k lines, stop and ask the operator for a split before pushing (the review bots refuse larger pull requests).
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`). A change needed after that takes the pull request out of the queue first.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch: the parked `feature/42-cli-verb-modes-and-help` is PLAN-224's to merge, and this plan neither merges nor reads from it.
- **The landing message** states every claim with line numbers re-read at the merged tree, and is written into the ledger worktree's inbox, never into the main checkout's (lesson `2026-11-29-22-002`).

## Claim Labels

- OBSERVED: `pm-operator`, `pm-api` and `doc/` are unchanged between `ae80c281` and `90f915ef` — read at `git diff --stat ae80c281 origin/main` (only `.plan/` paths)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git diff --stat excluding .plan between ae80c281, 90f915ef and HEAD 46c6977d is empty: pm-operator, pm-api and doc/ unchanged.
- OBSERVED: three stdout-then-exit-1 refusals remain — read at `EnrolHarnessCommand.java:121-124`, `ConfigCleanupCommand.java:436-438` (`EXIT_FAILURE` = 1, `PmOperator.java:75`), `RolesCommand.java:358-361`; the `ConfigCommand` and `AcceptEditCommand` sites of L1-4 move to stderr on the parked branch (`git diff origin/main...origin/feature/42-cli-verb-modes-and-help`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: stdout then return 1 at EnrolHarnessCommand.java:121-124, ConfigCleanupCommand.java:436-438 (EXIT_FAILURE=1, PmOperator.java:75), RolesCommand.java:358-361; branch diff moves AcceptEditCommand declined and ConfigCommand conflict lines to err.
- OBSERVED: the `--no-input`/missing-input stops print on stdout with exit 3 — read at `EnrolHarnessCommand.java:115-119`, `ConfigCleanupCommand.java:385-387,458-460,465-467`, `RolesCommand.java:347-351`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: stdout + exit 3: EnrolHarnessCommand.java:115-119; ConfigCleanupCommand.java:385-387, :456-460 (EXIT_MISSING_INPUT=3), :463-467; RolesCommand.java:346-351.
- OBSERVED: `notFound(PrintWriter out, …)` is called with `err` and prints `decomposition.epic_not_found` — read at `DecomposeCommand.java:82,129,212,276-281`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DecomposeCommand.java:82,129,212 call DecompositionSupport.notFound(spec.commandLine().getErr(), ...); notFound(PrintWriter out,...) :276-281 prints decomposition.epic_not_found.
- OBSERVED: `AnswerCommand` and `ProjectCommand` word every 404 as "not found" — read at `AnswerCommand.java:166-171`, `ProjectCommand.java:117-122`; `PlanCommand.refuseRead` renders by the body — read at `PlanCommand.java:178-182`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: AnswerCommand.java:166-171 prints operator.decision.not_found to err and ProjectCommand.java:117-122 prints project-not-found; both word every 404 the same; PlanCommand.refuseRead :178-182 renders by the body via RefusalRenderer.
- OBSERVED: "Delete?" is printed twice — read at `CleanupCommand.java:1213,1229`, `operator.en.properties:748,755`, `screen-captures/PLAN-174/PLAN-174-cleanup-delete-80x24-en.after.txt:22-23` (and `-de` `:23-24`); the design shows it once at `26-cleanup.adoc:75`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: CleanupCommand.java:1213 consentPromptLabel delete_prompt and :1229 delete_confirm ('Delete?', operator.en.properties:748,755) printed twice; PLAN-174 en capture shows both lines; 26-cleanup.adoc:75 shows once.
- OBSERVED: `StartActException` prefers the server's `message` — read at `StartApi.java:399-401`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: StartApi.java:399-401 message(locale) returns linkId + bodyMessage when present, else refusal.message(locale).
- OBSERVED: the 400 branch parses the body twice, and `OperatorRefusedException` exposes no reason — read at `WorkActionsClient.java:258-264`, `OperatorRefusedException.java:60,453-502`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: WorkActionsClient.java:258-264 builds OperatorRefusedException (parses body) then JsonTree.parse(body) again for reason; OperatorRefusedException NON_ARGUMENTS includes reason (:60) and accessors :453-502 expose no reason.
- OBSERVED: `resultOrNull` returns `null` without `@Nullable`; the `control` package is not `@NullMarked` — read at `PlanSettingsUpdateResult.java:83`, `control/package-info.java`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanSettingsUpdateResult.resultOrNull :83 returns null with no @Nullable; control/package-info.java has no @NullMarked.
- OBSERVED: the PLAN-184 dialogue cases take a literal plan id outside any `@EnableGeneratorController` scope — read at `ControlDialoguesTest.java:71,1157-1270` (the nested classes at `:1431,1664,1807,1997,2238` carry it)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ControlDialoguesTest outer class :71 has no @EnableGeneratorController; cases like :1157-1270 use literal ids p/e; @Nested+@EnableGeneratorController only at :1431,1664,1807,1997,2238.
- OBSERVED: `workActionFindings` asserts the output text only, while `workActionWatches` asserts the register — read at `ControlDialoguesTest.java:1040-1056,1061-1080`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ControlDialoguesTest workActionFindings :1040-1056 asserts only the output text; workActionWatches :1061-1080 also asserts a request target containing register=watches.
- OBSERVED: `overview.kind.plan|epic` have nine Java readers, `OverviewCatalogueTest` requires them, and one design line names them, while the design names `common.kind.*` as the only kind word — read at `git grep "overview\.kind\."`, `OverviewCatalogueTest.java:75-76`, `shared/reports.adoc:390`, `shared/texts-and-languages.adoc:135`, `common.{en,de}.properties:413-420`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Nine Java readers of overview.kind.plan|epic in pm-operator main; OverviewCatalogueTest:75-76 requires them; reports.adoc:390 names overview.kind.*; texts-and-languages.adoc:135 common.kind.* only kind word; common.{en,de}.properties:413-420.
- OBSERVED: `FindCommand.kindOf` uses `getOrDefault` on the raw template — read at `FindCommand.java:220-223` (`KIND_AREA = "common"`, `:112-114`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: FindCommand.kindOf :220-223 uses MessageCatalogue.getMessages(locale, KIND_AREA).getOrDefault(KIND_KEY_PREFIX + kind.value(), kind.value()); KIND_AREA common at :111-113.
- OBSERVED: no test names `waitReasonLine`'s `UNREADABLE` or `HELD` branch — read at `EpicViewFormatting.java:167-168` and `git grep` over `pm-operator/src/test`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicViewFormatting.waitReasonLine :150 has case UNREADABLE :167 and HELD :168; no pm-operator test references waitReasonLine, EpicWaitReason or the reason.unreadable/held keys.
- OBSERVED: `EpicViewLevel.nextLaunchable` has only a test caller — read at `git grep nextLaunchable` (`EpicViewLevelTest.java:208`; production callers use `WorkActionDialogue.nextLaunchable`, `:527`, via `OperatorActions.java:84-85`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicViewLevel.nextLaunchable() :367 only test caller EpicViewLevelTest:208; production WorkActionDialogue.nextLaunchable :527 via OperatorActions.java:84-85.
- OBSERVED: PM-WF-24 traces only the web — read at `doc/Traceability.adoc:152-160`; `WorkChatDialogue.java`, `ChatStreamFollower.java`, `WorkChatDialogueTest.java` and `transcript/ChatDialogueIT.java` exist at `90f915ef`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Traceability.adoc:153-160 PM-WF-24 lists pm-web-app, pm-api, ChatPanel.test.ts, pm-web-e2e only; WorkChatDialogue.java, ChatStreamFollower.java, WorkChatDialogueTest.java and transcript/ChatDialogueIT.java exist at HEAD.
- OBSERVED: the `plan settings` dialogue keeping a codeless refusal's own reason is the design — read at `doc/design/terminal-client/02-levels.adoc:108` ("the dialogue keeps the reason the runtime's body carries")
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/design/terminal-client/02-levels.adoc:108 says the dialogue keeps the reason the runtime's body carries where the catalogue does not know the code.
- OBSERVED: the PLAN-174 capture set covers the delete confirmation in both locales and both sizes — read at `screen-captures/PLAN-174.txt` (rows `PLAN-174-cleanup-delete-*`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PLAN-174.txt lines 21-24 list PLAN-174-cleanup-delete-{80x24,120x30}-{en,de}; all four .after.txt files exist in screen-captures/PLAN-174/.
- Verify-first clause: before each deliverable, re-read the named files at the then-current head (after PLAN-224's merge). A refuted claim re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural verify-first clause, not a source claim.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RolesCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorRefusedException.java` — present at `90f915ef`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/PlanSettingsUpdateResult.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`, `EpicCommand.java`, `PlanCommand.java`, `StatusCommand.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`, `overview/ProjectWorkLevel.java`, `epicview/EpicViewLevel.java` — present at `90f915ef`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`, `overview.de.properties` — present at `90f915ef`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/OverviewCatalogueTest.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/RefusalStreamTest.java`, `ControlDialoguesTest.java`, `EnrolHarnessCommandTest.java`, `RolesCommandTest.java`, `DecomposeCommandTest.java`, `AnswerRefusalTest.java`, `ProjectCommandTest.java`, `CleanupCommandTest.java`, `StartApiTest.java`, `FindCommandTest.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/epicview/EpicViewFormattingTest.java`, `epicview/EpicViewLevelTest.java` — present at `90f915ef`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-174/PLAN-174-cleanup-delete-{80x24,120x30}-{en,de}.after.txt` — present at `90f915ef`
- OBSERVED: `doc/Traceability.adoc`, `doc/design/shared/reports.adoc` — present at `90f915ef`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`, `operator.de.properties` — present at `90f915ef`; change only if a refusal of deliverable 1 needs a new or reworded key (for example a body-worded 404, or the single cleanup question)
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`, `StatusCommandTest.java`, `EpicCommandTest.java` — present at `90f915ef`; change only where a pinned kind word or refusal stream moves
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.{en,de}.properties` — change only if `decomposition.epic_not_found` gives way to the body's wording

## Dropped at Grounding

- PLAN-184 L3-2's `ControlCommandTest` `--yes` case: it already draws its input from `Generators` (`ControlCommandTest.java:463-490`: `planId()`, `Generators.integers(2, 90)`), inside a class with `@EnableGeneratorController` (`:48`). Only the `ControlDialoguesTest` cases remain (deliverable 1 (e)).
- PLAN-174 L1-4's `ConfigCommand.java:735-750` and `AcceptEditCommand.java:330` sites: moved to stderr by the parked branch, which PLAN-224 D1 merges (`ConfigCommand` `change.err()`, `AcceptEditCommand` `err.println(... "enrolment.accept.declined" ...)`).
- PLAN-174 L1-3's empty-body 404 rendering for `epic decompose`: it already renders the same refusal as `plan <id>` and `epic <id>`, pinned by `RefusalStreamTest.emptyBodyNotFoundRendersTheSameRefusal` (`:170-186`). The wording of `notFound` itself and of `AnswerCommand`/`ProjectCommand` stays (deliverable 1 (b)).
- PLAN-174 L3-1 (major, `plan settings` `422 invalid_value`): retired by PLAN-184 (#587 `9011e6d1`).
- PLAN-184 L3-1 (the dialogue shows a codeless refusal's own reason): it is the design, `02-levels.adoc:108`.
- The re-anchor candidates of PLAN-224's hypothesis (`ConfigCleanupCommand.java:345-385`, `RolesCommand.java:231-239`): refuted. `:345-353` returns from a `void` helper, `:385-387` is the exit-3 stop, and `RolesCommand.java:228-239` already prints on stderr. The live sites are `:436-438` and `:358-361` (deliverable 1 (a)).

## Dependencies and Sequencing

- **Depends on:** PLAN-224 (`cli-verb-modes-42a`): this plan runs after PLAN-224 ("it merges the parked branch first; whichever merges second merges main"; the operator, 2026-11-30). PLAN-220 (`cli-chat-notice-test-stable`): every plan of the epic is held until it lands (the operator, 2026-11-30).
- **Split from:** PLAN-224 (its deliverables 3 and 4), which gets a `## Re-Scoped 2026-11-30 (the operator: split)` section.
- **Unblocks:** nothing named.
- **Overlaps:**
  - PLAN-224 (precedes; `PlanCommand.java`, `doc/Traceability.adoc`, `operator.{en,de}.properties`);
  - PLAN-140 (staged; five shared code files: `AnswerCommand.java`, `DecomposeCommand.java`, `StartApi.java`, `actions/WorkActionsClient.java`, `StartApiTest.java`, plus `operator.{en,de}.properties`). This **reaches the five-code-file bar**: the orchestrator decides whether the two may run at the same time;
  - PLAN-219 (`EpicCommand.java`, `PlanCommand.java`);
  - PLAN-216 (`overview/ProjectWorkLevel.java`, `overview.{en,de}.properties`).

  Whichever merges second merges `main`.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-228-cli-routed-minors.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

# PLAN-224: Terminal: The Parked Work of PLAN-42, Its Folded Residue, and Help as the Design Says

epic: ui-improvements
workstream: WS-05

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision Q-24 of the handle-open run (epic.md, Decisions 2026-11-29 "HANDLE-OPEN OVER EVERY OPEN ITEM": "PLAN-42: the design wins; split into 42a (the parked branch plus the D0 folds of D-9, D-47, D-54, D-58, D-60, D-72, D-76, D-85's trace); D1/D2 cut to the design; D3 → PLAN-48"), recorded at the Open Defect "PLAN-42 checkpoint 1 (2026-11-23)" (`→ DECIDED 2026-11-29`). It supersedes `PLAN-42-cli-verb-modes-and-help.md`. Its sources are `landings/PLAN-42.md`, `landings/PLAN-163.md`, `landings/PLAN-171.md`, `landings/PLAN-174.md`, `landings/PLAN-184.md`, `landings/PLAN-189.md`, `landings/PLAN-191.md`, `landings/PLAN-201.md` and `landings/PLAN-138.md`, each routed to "PLAN-42a D0" by a marker of 2026-11-29 in epic.md. Grounded at `origin/main` `ae80c281`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `ae80c281` unless a line names the parked branch (`90757a51`) or the `git merge-tree` result of the two.

## Objective

PLAN-42 was parked after its checkpoint (2026-11-23). Its branch `feature/42-cli-verb-modes-and-help` (`90757a51`, 4 commits on `4d57b6fa`, 22 files, +680/-90) holds finished work: the `--changes` one-shot path, the capture-identity guard, the German plan tree, the refusal streams, the singular and zero confirmation tests, and the four false Traceability lines. That work never reached `main`. Since then, 106 commits have landed on `main`. The operator decided that the design wins, so the parts of PLAN-42 the design contradicts are cut.

This plan:
- brings the parked branch onto `main` (deliverable 1);
- finishes what its checkpoint left open (deliverable 2);
- takes in the landing minors that the operator routed to "PLAN-42a D0" on 2026-11-29 (deliverables 3 and 4);
- makes `help` do what `doc/design/terminal-client/01-commands.adoc` already says (deliverable 5).

Deliverables 1 to 4 are the D0 of the operator's fold rule (2026-11-18) and are done first, in order. Deliverable 5 comes last.

What leaves PLAN-42:
- **D1 (verb modes) is cut.** The design says `epic <epic_id>` prints into the scrollback (`01-commands.adoc:160`, `19-actions.adoc:221`), `--print` exists only where the design names it (`plan`, `find`: `01-commands.adoc:119-123,131-133`), and the code already does exactly this (no `--print` on `status`, `system`, `projects`, `needs`, `questions`, `reports`, `plans`; `EpicCommand` has no full-screen path).
- **D2 (help) is cut to the design:** `help [<verb>]` is console-only (`01-commands.adoc:135-141,160`), `pm-operator --help` is picocli's (`:147`), and `help` names the designer in one line (`:159`). A shell `help` verb, `?` at the prompt and a `--help` on every subcommand are not in the design and are not built.
- **D3 (the verb-mode table with its JSON column) moves to PLAN-48.**

## Deliverables

Read first:
- `landings/PLAN-42.md` (checkpoint 1, L3-1 to L3-15);
- the parked branch: `git log --oneline origin/main..origin/feature/42-cli-verb-modes-and-help` (`7b081721` D0, `19cce18b` D6, `37ea9e17` D4, `90757a51` D5) and `git diff origin/main...origin/feature/42-cli-verb-modes-and-help --stat`;
- `doc/design/terminal-client/01-commands.adoc:113-160`;
- `doc/adr/002*` (tests never read `.adoc`; design `#texts` sections are link-only).

1. **The parked branch is merged into this plan's branch and re-proven at the merged head (PLAN-42 D0 (a)-(e), D4, D5 (a), D6: D-47, D-54 with D-55, D-58, D-9 in part)**
 - What:
   - The lane creates its own branch and worktree from `origin/main`, as always. Its first commit merges the parked branch: `git merge --no-ff origin/feature/42-cli-verb-modes-and-help` (`90757a51`).
     - Merge, not cherry-pick: the merge keeps the four commits and their order, and the lane forbids `git rebase`.
     - Never push to `feature/42-cli-verb-modes-and-help` and never edit its worktree (`.plan/local/worktrees/42-cli-verb-modes-and-help`). The orchestrator removes both after this plan lands.
   - `git merge-tree --write-tree origin/main 90757a51` (run 2026-11-30) conflicts in exactly two files. Resolve them as follows:
     - `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`: `main` split `renderNode` into `nodeInfo` (`:663-684`), `printLeafTasks` (`:686-701`) and `printLeafJob` (`:703-720`) (#556, #571, #587, #612). Keep `main`'s structure and put the branch's catalogue calls inside those helpers. These English literals go:
       - `"run " + …` (`:665`);
       - `"tasks: %d of %d done"` (`:678`);
       - `"waits: "` (`:681`);
       - `"off-track: "` (`:697`);
       - `"waits slot"` (`:713`).

       They are replaced by `operator.plan.tree.run`, `.tasks`, `.waits`, `.off_track` and `.waits_slot`. Also keep the branch's `kindPrefix(kind, locale)` and `titleNamesItsKind(title, locale)` in place of `main`'s `kindPrefix(node.kind())` (`:601`) and `startsWith("phase ")` (`:628`).
     - `doc/design/shared/plan-view.adoc`: take `main`'s link-only `#texts` (`:270-285`, ADR 002) and drop every table row the branch added there. `plan.changes.none` stays in the packs (`plan_view.{en,de}.properties` on the branch).
   - The other 20 files merge without conflict, among them `operator.{en,de}.properties`, which PLAN-139 (#624) also changed. Read the merged packs once for duplicate keys.
   - Record the test count of `pm-operator` at `origin/main` `ae80c281` and at the merged head. This is the D4 baseline the checkpoint left open.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - At the merged head, the German plan-tree test of `PlanCommandTest` fails when one catalogue call inside `nodeInfo`, `printLeafTasks` or `printLeafJob` is reverted to `main`'s English literal. Run it once per helper and record the three failing runs. These are the conflict regions, so the branch's evidence does not carry over (evidence order: `mutation-after`).
   - At the merged head, the `--changes` round-trip test (prints the list, runs `--file` on a printed path of four or more segments) fails with `ChangesLevel.abbreviatedPath` restored in the one-shot. The fixed-case `system.confirm.what` test fails with the `one` branch changed to `other` in `system.en.properties`. Run each once and record it (evidence order: `mutation-after`).
   - `git diff origin/main -- doc/design/shared/plan-view.adoc` adds no table row under `[#texts]`. The four searches `decision-log`, `credentials migrate`, `shim`, `Seatbelt` in `pm-operator` and `pm-exec` source find nothing that `doc/Traceability.adoc` still names. The landing names both test counts (evidence order: `none`).
2. **What the checkpoint left open (D-47, D-60: PLAN-42 checkpoint L3-1 to L3-12)**
 - What:
   - (a) **D0 (f), the design lines** (L3-1, L3-8, L3-10). These lines go to what the code does:
     - `doc/design/terminal-client/16-plan-view.adoc:114` no longer says that removed and added lines "take the terminal's colours" or that they "keep their `−`". The full-screen rows carry no per-cell style, and the one-shot prints an ASCII `-`.
     - "so that the output feeds `patch`" (the branch's wording) states what the output is: the breadcrumb and the file row come first, with no `---`/`+++` header.
     - `16-plan-view.adoc:162-165` (Live) says that the changes level reads live.
     - `doc/design/shared/plan-view.adoc:191` names the one-shot's ASCII marker.
     - `:194` says that the one-shot exits 1 on stderr for `plan.changes.unavailable`.
   - (b) **The key path** (L3-3):
     - Add a test that drives the key-driven open through `OverviewFullScreenApp` (`changesOpenSelected`, `:2931`; after the merge it reads `answerReadAgainst` before the request and applies it at the `showFile` call, `:2954` on `main`). The test lets a capture land between the file read and the apply, and shows that the old hunks are not applied. Calling `level.showFile` alone does not count.
     - The read of `ChangesLevel.answer` (a non-volatile field, `ChangesLevel.java:73` on the branch) is made safe against the thread that replaces it: either a `volatile` field or a read under the same lock as the apply.
   - (c) **The flag combinations** (L3-4): `refusesConflictingModes` (`PlanCommandTest.java:1294` on the branch) also covers `--components` and `--watch` together with `--changes`.
   - (d) **`ExitCodesTest`** (L3-2; lines at the merge-tree result):
     - `drain` (`:255`) names an argument, or is listed with its reason.
     - `credentials` (`:263`), `recipe` (`:290`) and `roles` (`:321`) are listed in the test with their reason (an installation layout or an answer shape the shared setup does not serve).
     - The "no parent help" guard (`:667-669`) also runs for the rows without arguments.
     - `web devices` stays exempt, and the guard asserts its default output.
   - (e) **`config set --no-input`** (L3-5) prints the conflict line and then `common.conflict.no_input`, both on stdout (`ConfigCommand.java:734-742` on the branch). This matches `shared/work-actions.adoc:187` ("the line is printed above the question again; with `--no-input` the verb stops there"). Pin both lines and their order with a test; the design is not changed.
   - (f) `listTitlesAreGerman` (`PlanCommandTest.java:1375-1396` on the branch) pins a text that differs between the two packs, not `Epics:` (L3-6).
   - (g) **Kind words** (L3-7):
     - Add a test for the `sub_workflow` kind prefix and for `titleNamesItsKind` in both locales.
     - A German title that starts with "Phase" but does not name the kind (for example "Phasenplan") keeps its prefix.
   - (h) **The printed path** (L3-9): the one-shot prints each file's path unpadded in its own field, so that any path without control characters, including one with two spaces in a row, round-trips into `--file`. A path that needed sanitising is named in the `16-plan-view.adoc:114` sentence as the one that does not round-trip.
   - (i) **`ReportsCommand`** (L3-11): add tests for `reports open` with a 404 that has a body, and for `reports read` with a non-empty `rawCode`.
   - (j) **Generators** (L3-12): every test this plan adds or edits draws its input from `Generators`, with `@EnableGeneratorController`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - The key-path test fails when `answerReadAgainst` is replaced by `changes.answer()` at apply time. Run it once with that mutation and record the failing run (evidence order: `mutation-after`).
   - The tests of (c), (d), (e), (f), (g), (h) and (i) exist and fail on the current code before their fix, or, where the code already does the right thing, with the production line mutated. Commit each red test before its fix (evidence order: `test-first`).
   - A search of `16-plan-view.adoc` and `shared/plan-view.adoc` finds neither "take the terminal's colours" nor "feeds `patch`" in the old sense. The changed lines pass `pm-documents:ref-asciidoc` `validate` and `verify-links` (evidence order: `none`).
3. **The refusal minors routed to this plan (D-9: PLAN-174 minors; D-76: PLAN-184 L3-2 to L3-4; D-72: PLAN-189 L3-3)**
 - What:
   - (a) **Stdout-then-exit** (PLAN-174 L1-4, beside what deliverable 1 moved): `EnrolHarnessCommand` prints `enrolment.harness.declined` on stdout and exits 1 (`EnrolHarnessCommand.java:121-124`). Also re-read the sites L1-4 named in `ConfigCleanupCommand` and `RolesCommand`. Every refusal that exits non-zero prints on stderr, as `03-dialogues.adoc#refusals` says. The `--no-input` stop (exit 3) stays on stdout, as it does in `plan settings`.
   - (b) **One rendering of a 404** (PLAN-174 L1-3, L3-3, L3-9):
     - `DecompositionSupport.notFound` (`DecomposeCommand.java:276`, called with `err` at `:82,129,212`) renames its `out` parameter.
     - It, `AnswerCommand` and `ProjectCommand` word a 404 by its body, as `PlanCommand.refuseRead` does, never always "not found".
   - (c) **`CleanupCommand`** (PLAN-174 L3-5): "Delete?" appears once, as `26-cleanup.adoc:75` shows.
   - (d) **`StartApi`** (PLAN-174 L3-7): `StartActException` shows the catalogue text of the runtime's code before the server's `message`, so a German screen shows no runtime English.
   - (e) **Settings refusals** (PLAN-184):
     - L3-4: the 400 branch of `WorkActionsClient.updatePlanSettings` (`WorkActionsClient.java:258-264`) parses the body once and reads the reason from the `OperatorRefusedException` it built.
     - L3-3: `PlanSettingsUpdateResult.resultOrNull` (`pm-api/.../control/PlanSettingsUpdateResult.java:83`) is annotated `@Nullable`.
     - L3-2: the `plan settings` dialogue tests (`ControlDialoguesTest.java:71`, the PLAN-184 cases) and `ControlCommandTest`'s `--yes` test draw their input from `Generators`.
   - (f) **The review register** (PLAN-189 L3-3): `workActionFindings` (`ControlDialoguesTest.java:1040`) asserts that the `findings` arm sends the `findings` register, as `workActionWatches` asserts its own.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - For (a), (b), (c) and (d), a test pins the stream and the text in English and German, and fails on the current code (evidence order: `test-first`).
   - For (f), the test fails when the `findings` arm sends `watches`. For (e) L3-4, a test with a 400 body that carries `reason` still shows the reason and fails when the reason is no longer read. Run each once with its mutation and record it (evidence order: `mutation-after`).
   - `./mvnw -pl pm-api,pm-operator verify` passes, and `LiteralTextGuardTest` stays green (evidence order: `none`).
4. **One kind word, the epic's wait reasons, and the terminal chat's trace (PLAN-201 L3-2/L3-9; PLAN-191 L3-3/L3-4; D-85's trace: PLAN-138 PM-WF-24)**
 - What:
   - (a) **One kind word** (`shared/texts-and-languages.adoc:135`: `common.kind.<kind>` is "the only kind word of both clients"):
     - `FindCommand.kindOf` (`FindCommand.java:220-223`) formats through `MessageCatalogue.format`, not `getOrDefault` on the raw template. Its fallback to the wire value gets a test.
     - The other Java readers of `overview.kind.plan|epic` read `common.kind.*`: `EpicCommand.java:275,310`, `PlanCommand.java:564`, `StatusCommand.java:329,490,550`, `overview/EndedWorkLevel.java:170`, `overview/ProjectWorkLevel.java:183,211`.
     - `overview.kind.plan` and `overview.kind.epic` leave both `overview.*` packs. `OverviewCatalogueTest.java:75-76` stops requiring them and adds them to its retired list (`:60-63`).
   - (b) **The epic's wait reasons:**
     - `waitReasonLine`'s `UNREADABLE` and `HELD` branches (`EpicViewFormatting.java:167-168`) get a test in both locales.
     - `EpicViewLevel.nextLaunchable()` (`:367-375`) has a test caller only (`EpicViewLevelTest.java:208`), and its rule differs from the live one (`WorkActionDialogue.nextLaunchable`, `:527`). It is removed with its test, so only one rule remains.
   - (c) **PM-WF-24** (`doc/Traceability.adoc:153-160`) traces the terminal chat too:
     - Implementation adds `pm-operator` (`WorkChatDialogue`, `ChatStreamFollower`).
     - Verified by adds `WorkChatDialogueTest` and `transcript/ChatDialogueIT`.
     - Link lines only.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - `OverviewCatalogueTest` fails while either key is still in a pack. The `kindOf` fallback test fails with `getOrDefault` restored. The two `waitReasonLine` tests fail with their key swapped (evidence order: `test-first`).
   - `git grep -n "overview\.kind\." -- pm-operator/src pm-api/src/main` finds nothing, and `git grep nextLaunchable -- pm-operator/src/main/java/de/planmarshall/operator/epicview` finds nothing (evidence order: `none`).
   - `doc/Traceability.adoc` passes `pm-documents:ref-asciidoc` `verify-links`, and the PM-WF-24 diff is link lines only (evidence order: `none`).
5. **Help as the design says it (PLAN-42 D1/D2, cut to the design)**
 - What:
   - (a) **`help <verb>` at the console's prompt** prints that verb's own usage: the localised picocli usage of the registered subcommand, the text `pm-operator --help` derives from the same resource bundle (`PmOperator.applyResourceBundle`, `:262-267`).
     - It replaces the stub `operator.console.help.for` (`PmConsole.java:634-638`), whose text sends the operator to `pm-operator {verb} --help`, an option no subcommand has (`mixinStandardHelpOptions` is only on `PmOperator.java:43`).
     - The key leaves both packs.
     - A word that is not a verb answers `operator.console.not_a_command`.
   - (b) **`help` lists what the design lists:**
     - the verbs "in the console and as direct verbs" and "in the console only" (`01-commands.adoc:117-141`), with the aliases `tui` (`04-console.adoc:193`) and `!`;
     - `operator.help.designer`, printed once (`01-commands.adoc:159`; today no code prints it).
     
     `operator.console.help.body` (`operator.en.properties:265` and its German line) is corrected accordingly:
     - `status` is the overview of running work as a tree, not "runtime and listener status";
     - `web [qr|copy [ssh]]` replaces `web [pair|qr|copy]`;
     - `needs`, `find` and `/` are added.
   - (c) **One console-only set** (the PLAN-118 fold): `OperatorVerbs.CONSOLE_ONLY` (`:34`, `exit, quit, help, tui`) holds the design's console words only. `quit` is not in the design (`exit` and Ctrl+D are, `01-commands.adoc:141`): it leaves the set and `PmConsole.java:219` (pre-1.0, no alias kept). `OperatorVerbsTest.java:62` follows.
   - (d) **`help` is not a shell verb** (`01-commands.adoc:160`): `pm-operator help` keeps exiting with the usage code, and a test pins it.
   - (e) **The `epic next` row** (the PLAN-127 amendment of PLAN-42): `01-commands.adoc:66` gains `--no-raise` as `19-actions.adoc:31` has it. `--no-input` is the common flag of `:113` and is not repeated.
   - Not built (cut by Q-24): `--print` on other view verbs, `epic <epic_id>` full screen, a shell `help` verb, `?` as `help`, `--help` on every subcommand.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
 - Done when:
   - `PmConsoleTest` (`:121-186`, which pins `Help for status:` today): `help plan` prints the usage of `plan` (its `--changes` option line) in English and German. `help nosuch` prints `operator.console.not_a_command`. `help` prints the designer line once and every registered verb. Each fails on the current code (evidence order: `test-first`).
   - `OperatorVerbsTest` fails with `quit` back in the set. The `pm-operator help` test fails if `help` is registered as a subcommand (evidence order: `mutation-after`).
   - **Terminal check:**
     - Capture set `pm-operator/src/test/resources/screen-captures/PLAN-224.txt`: the console's `help` and `help plan`, and `pm-operator --help`, at 120×30 and 80×24 in `en_US.UTF-8` and `de_DE.UTF-8`.
     - Run before and after, and copy `pm-operator/target/screens/PLAN-224/` to `.plan/temp/terminal/PLAN-224/{before,after}/`.
     - Every `.txt` and `.attrs.txt` is read and matches the deliverable. No raw key, no English on the German screen, no line cut mid-word at 80 columns.
     - (evidence order: `none`)

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-api,pm-operator verify -am`;
- `./mvnw -pl pm-operator verify -Pintegration-tests -am` (the screen captures, `ChatDialogueIT`);
- `./mvnw -pl pm-api,pm-operator verify -Pcoverage -am` (minimum 80 %);
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22240`, app port `22241` (`AGENTS.md` § Ports), if any run needs them. An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** The change is in the terminal client, its texts, its tests and its design lines. The terminal check of deliverable 5 runs through the screen capture harness (`ScreenCaptureIT`, `doc/design/terminal-client/27-tui-testing.adoc#screen-captures`).
- Never run `pm-operator` in the agent's own shell: the operator gate refuses a coding agent by design (`PM-SEC-3`) and is never worked around.
- If the harness is not available, or cannot type into the console, the terminal Done-when is NOT met. That is a blocker reported to the operator, never a skip.
- **No new dependency or plugin.** Code standards of `CLAUDE.md`: Java 25, no generic `Exception`, JUnit 5 only, no Mockito, input from `Generators` with `@EnableGeneratorController`, the expected catalogue text literal. Every new or changed operator text goes through `MessageCatalogue` into both packs, and `LiteralTextGuardTest` stays green. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file, and no design `#texts` section gains a table row.
- **Keep the change minimal:**
- Only the items named in the deliverables. Each has a source landing; quote it in the commit that carries it.
- Not taken here, even where the code is adjacent:
  - PLAN-174 L1-2 (one-line versus three-line refusals), L2-2 (the guard's exemptions), L2-6 (captures nobody compares), L3-4 (two undeclared behaviour changes), L3-6, L3-8;
  - PLAN-42 L3-13/L3-14 (the `planview` → `OutputSafety` import cycle, `PlanCommand.refuse()` duplication);
  - PLAN-138 L3-1 to L3-11 (PLAN-140's).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved; a bot reply that says it is not marking a finding as addressed keeps that finding open until it is answered;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **The size:** about 60 files. Above 100 files or 20k lines, stop and ask the operator for a split before pushing (the review bots refuse larger pull requests).
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`). A change needed after that takes the pull request out of the queue first.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch: the parked `feature/42-cli-verb-modes-and-help` is read and merged from, never pushed to.
- **The landing message** states every claim with line numbers re-read at the merged tree, and is written into the ledger worktree's inbox, never into the main checkout's (lesson `2026-11-29-22-002`).

## Claim Labels

- OBSERVED: the parked branch holds 4 commits on `4d57b6fa` (`7b081721`, `19cce18b`, `37ea9e17`, `90757a51`), 22 files, +680/-90, and is pushed — read at `git log --oneline origin/main..HEAD` in the parked worktree and `git ls-remote origin refs/heads/feature/42*` (`90757a51`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git log 4d57b6fa..feature/42-cli-verb-modes-and-help = 7b081721 19cce18b 37ea9e17 90757a51; merge-base 4d57b6fa; 22 files +680/-90; ls-remote origin shows refs/heads/feature/42-cli-verb-modes-and-help at 90757a51 (side branch).
- OBSERVED: merging it into `ae80c281` conflicts only in `PlanCommand.java` (three hunks in `renderNode`, against `nodeInfo`/`printLeafTasks`/`printLeafJob`) and `doc/design/shared/plan-view.adoc` (the `#texts` table against `main`'s link-only text) — read at `git merge-tree --write-tree origin/main HEAD`, result tree `7f4f89b1`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git merge-tree --write-tree main branch at 46c6977d: conflicts only in PlanCommand.java (3 hunks in renderNode, :689-781 vs nodeInfo/printLeafTasks/printLeafJob) and shared/plan-view.adoc (:283-504); tree id now 922da9fd (main moved).
- OBSERVED: `main` prints English in the plan tree — read at `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java:665,678,681,697,713` and the kind check `:628`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: main PlanCommand.java: kind check startsWith('phase ') at :628; English literals 'run ' :665, 'tasks: %d of %d done' :678, 'waits: ' :681, 'off-track: ' :697, 'waits slot' :713.
- OBSERVED: `main`'s key-driven open has no capture-identity check, `readOpenFile` has one — read at `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:2931-2954`, `:1827-1838`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OverviewFullScreenApp.changesOpenSelected :2931-2954 sends the file read and calls showFile with no capture check; readOpenFile :1827-1838 guards with changes.answer() == fresh and openPath match.
- OBSERVED: D0 (f) is not done on the branch or on `main` — read at `doc/design/terminal-client/16-plan-view.adoc:114` (both refs) and `doc/design/shared/plan-view.adoc:191,194`
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: D0 (f) is not defined in the claim. Branch rewrote 16-plan-view.adoc:114 (so refs differ) and added a changes-follow-capture sentence near :167; shared/plan-view.adoc:191 (Untrusted) and :194 (Live) are unchanged on both refs.
- OBSERVED: the design keeps `help` console-only, `pm-operator --help` picocli's, `epic <epic_id>` printing, and names the designer line — read at `doc/design/terminal-client/01-commands.adoc:135-141,147,159,160`, `doc/design/terminal-client/19-actions.adoc:221`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 01-commands.adoc:135-141 help/exit/web/find are console-only, :147 pm-operator --help is picocli's, :159 designer line (operator.help.designer), :160 epic <epic_id> prints; 19-actions.adoc:221 epic <epic_id> prints the epic's view.
- OBSERVED: no view verb other than `plan` and `find` has `--print`, and `EpicCommand` has no full-screen path — read at `git grep 'names = "--print"'` over `pm-operator/src/main` and `EpicCommand.java` (only `--tokens`, `:85`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Only FindCommand.java:125 and PlanCommand.java:158 declare names=--print in pm-operator main; EpicCommand has only --tokens at :85 and no full-screen path.
- OBSERVED: `help <verb>` prints a stub that names a `--help` no subcommand has, and the designer line is printed nowhere — read at `PmConsole.java:634-642`, `operator.en.properties:120`, `PmOperator.java:43`, `git grep operator.help.designer` (packs only)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PmConsole.printHelp :634-642 prints operator.console.help.for; operator.en.properties:120 says run 'pm-operator {verb} --help'; only PmOperator.java:43 has mixinStandardHelpOptions; operator.help.designer is only in packs, docs, tests.
- OBSERVED: the console-only set holds `quit`, which the design does not name — read at `OperatorVerbs.java:34`, `PmConsole.java:219`, `01-commands.adoc:141`; `tui` and `!` are named at `04-console.adoc:193` and `03-dialogues.adoc:47`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: OperatorVerbs.java:34 CONSOLE_ONLY = exit, quit, help, tui; PmConsole.java:219 handles quit; 01-commands.adoc:141 names exit only, no quit in doc/design/terminal-client; tui at 04-console.adoc:193, ! at 03-dialogues.adoc:47.
- OBSERVED: `01-commands.adoc:66` lists `epic next <epic_id> [--raise-scope]` while the code has `--raise-scope`, `--no-raise` and `--no-input` — read at `EpicCommand.java:496-504`, `19-actions.adoc:31`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 01-commands.adoc:66 epic next <epic_id> [--raise-scope]; EpicCommand.java:496-504 declares --raise-scope, --no-raise, --no-input; 19-actions.adoc:31 shows [--raise-scope|--no-raise].
- OBSERVED: `overview.kind.plan|epic` have nine Java readers and `OverviewCatalogueTest` requires them, while the design names `common.kind.*` as the only kind word — read at `OverviewCatalogueTest.java:75-76`, `shared/texts-and-languages.adoc:135`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: overview.kind.plan/epic read at EpicCommand:275,310; PlanCommand:564; StatusCommand:329,490,550; EndedWorkLevel:170; ProjectWorkLevel:183,211 (nine sites); OverviewCatalogueTest:75-76 requires them; texts-and-languages.adoc:135 common.kind.* only kind word.
- OBSERVED: `EpicViewLevel.nextLaunchable` has a test caller only — read at `git grep nextLaunchable` (`EpicViewLevelTest.java:208`; production callers use `WorkActionDialogue.nextLaunchable`, `:527`, via `OperatorActions.java:84`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: EpicViewLevel.nextLaunchable() :367 has only the test caller EpicViewLevelTest:208; production uses WorkActionDialogue.nextLaunchable :527 via OperatorActions.java:84-85 (caller OverviewFullScreenApp:1293).
- OBSERVED: PM-WF-24 traces the web only — read at `doc/Traceability.adoc:153-160`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/Traceability.adoc:153-160 PM-WF-24 Implementation is pm-web-app and pm-api; Verified by ChatPanel.test.ts and pm-web-e2e only.
- OBSERVED: the `plan settings` dialogue keeping a codeless refusal's own reason is the design — read at `doc/design/terminal-client/02-levels.adoc:108` ("the dialogue keeps the reason the runtime's body carries")
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 02-levels.adoc:108 says one-shot prints the neutral line and 'the dialogue keeps the reason the runtime's body carries'.
- HYPOTHESIS: the stdout-then-exit sites of PLAN-174 L1-4 in `ConfigCleanupCommand` and `RolesCommand` still exist at moved lines (re-anchor; `ConfigCleanupCommand.java:345-385` and `RolesCommand.java:231-239` are candidates) — confirm or refute in deliverable 3; a refuted site is dropped and reported
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Both sites exist at moved lines: ConfigCleanupCommand.java:436-438 (out.println NO_SETTING then EXIT_FAILURE) and RolesCommand.java:358-361 (declined on out, return 1); the old candidates :345-385 and :231-239 are stale.
- HYPOTHESIS: `ScreenCaptureIT` can open the console with no verb and type `help` into it (its set format has a keys column) — confirm in deliverable 5 before the "before" run
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ScreenCaptureIT.java:139 consoleCapture = capture.command().isEmpty() drives the console and types keys (:194); set header has a keys column (PLAN-138.txt line 2 name|scenario|states|command|keys|...).
- Verify-first clause: before each deliverable re-read the named files at the then-current head. A refuted claim re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural verify-first clause, not a source claim.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/ChangesLevel.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerbs.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/PlanSettingsUpdateResult.java` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`, `operator.de.properties` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties`, `plan_view.de.properties` — present at `ae80c281`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`, `overview.de.properties` — present at `ae80c281`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/OverviewCatalogueTest.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`, `ExitCodesTest.java`, `ConfigCommandTest.java`, `ReportsCommandTest.java`, `RuntimeActDialogueTest.java`, `AcceptEditCommandTest.java`, `PmConsoleTest.java`, `OperatorVerbsTest.java`, `FindCommandTest.java`, `ControlDialoguesTest.java`, `ControlCommandTest.java` — present at `ae80c281`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/ChangesLevelTest.java`, `overview/OverviewChangesKeysTest.java`, `epicview/EpicViewFormattingTest.java`, `epicview/EpicViewLevelTest.java` — present at `ae80c281`
- OBSERVED: `doc/design/terminal-client/01-commands.adoc`, `16-plan-view.adoc`, `doc/design/shared/plan-view.adoc`, `doc/Traceability.adoc` — present at `ae80c281`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-224.txt` — absent at `ae80c281`; created by this plan
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java`, `RolesCommand.java` — present at `ae80c281`; change only if the L1-4 sites still exist
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java` — present at `ae80c281`; changes only if the usage of one subcommand cannot be rendered from `PmConsole` without it
- HYPOTHESIS: `doc/design/terminal-client/04-console.adoc` — present at `ae80c281`; changes only if a console-only word is named there differently from `01-commands.adoc`
- HYPOTHESIS: the tests of `EnrolHarnessCommand`, `DecomposeCommand`, `AnswerCommand`, `ProjectCommand`, `CleanupCommand`, `StartApi` — the lane names the files it adds

## Dropped at Grounding

- PLAN-42 D1 (`--print` on the view verbs, `epic <epic_id>` full screen): contradicted by the design, which the operator ruled wins (`01-commands.adoc:119-123,131-133,160`, `19-actions.adoc:221`). The code already conforms (no `--print` outside `PlanCommand`/`FindCommand`; `EpicCommand` prints).
- PLAN-42 D2's shell `help` verb, `?` at the prompt, and `--help` on every subcommand: not in the design (`01-commands.adoc:135-141,147,160`). `?` is a level value (`:110`) and the evidence key of a decision (`04-console.adoc:147`).
- PLAN-42 D3 (the verb-mode table with its JSON column): moved to PLAN-48 by Q-24.
- PLAN-42 D5 (b) and (c): closed by #522, `pm-mcp-core` #536 and `plan-marshall-documentation` #198 (PLAN-42 re-grounding 2026-11-22).
- PLAN-174 L3-1 (major, `plan settings` `422 invalid_value`): retired by PLAN-184 (#587 `9011e6d1`), with the "do not edit `PlanCommand.java:1655-1666`" fence of PLAN-42 D6.
- PLAN-184 L3-1 (the dialogue shows a codeless refusal's own reason): it is the design, `02-levels.adoc:108`.
- The PLAN-118 fold's second set (`PmOperatorTest` `{help, exit}`): gone since #611. Only `OperatorVerbs.CONSOLE_ONLY` and its pin `OperatorVerbsTest.java:62` remain (deliverable 5 (c)).
- From PLAN-163: `plan.changes.file_not_found` (catalogued) and the `01-commands.adoc` `--changes` synopsis (fixed before 2026-11-23).

## Dependencies and Sequencing

- **Depends on:** PLAN-220 (`cli-chat-notice-test-stable`, launched): every plan of the epic is held until it lands (the operator, 2026-11-30). PLAN-139 (#624, landed) was the unpark gate of PLAN-42a and is met.
- **Supersedes:** PLAN-42 (`cli-verb-modes-and-help`), which gets a `## Superseded 2026-11-30` section. Its parked branch `feature/42-cli-verb-modes-and-help` (`90757a51`) is merged by deliverable 1. The orchestrator deletes that branch and its worktree after this plan lands.
- **Unblocks:** PLAN-48 (takes PLAN-42 D3), PLAN-63 (verifies help and verb modes as the design states them), PLAN-44 (ordered after PLAN-42).
- **Overlaps (all below the five-code-file bar):**
  - PLAN-219 (`PlanCommand.java`);
  - PLAN-140 (`WorkActionsClient.java`, `operator.en.properties`);
  - PLAN-216 (`overview.{en,de}.properties`).

  Whichever merges second merges `main`.

## Re-Scoped 2026-11-30 (the operator: split)

On 2026-11-30 the operator decided to split this plan. **Deliverables 3 and 4 move to PLAN-228 (`cli-routed-minors`, WS-05, ports 22280/22281)**, which runs after this plan. This plan keeps deliverables 1, 2 and 5 unchanged, with their numbers, so that every reference to "deliverable 5" and to the PLAN-224 capture set stays valid. Deliverables 3 and 4 above are void here: do not build them in this plan.

- **Objective:** the bullet "takes in the landing minors that the operator routed to 'PLAN-42a D0' on 2026-11-29 (deliverables 3 and 4)" now reads "PLAN-228". Deliverables 1 and 2 are the D0 this plan keeps, and they are done first, in order. Deliverable 5 comes last.
- **Sources** that move with deliverables 3 and 4: `landings/PLAN-174.md`, `landings/PLAN-184.md`, `landings/PLAN-189.md`, `landings/PLAN-191.md`, `landings/PLAN-201.md`, `landings/PLAN-138.md`. This plan keeps `landings/PLAN-42.md`, `landings/PLAN-163.md` and `landings/PLAN-171.md`.
- **Claim Labels** that move to PLAN-228:
  - the nine `overview.kind.plan|epic` readers;
  - the test-only `EpicViewLevel.nextLaunchable`;
  - PM-WF-24 tracing only the web;
  - the `plan settings` dialogue keeping a codeless refusal's reason (`02-levels.adoc:108`);
  - the HYPOTHESIS on the PLAN-174 L1-4 sites in `ConfigCleanupCommand`/`RolesCommand` (re-grounded at `90f915ef`: the live sites are `ConfigCleanupCommand.java:436-438` and `RolesCommand.java:358-361`).
- **Expected Surface loses** the files that only deliverables 3 and 4 named:
  - `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
  - `pm-api/src/main/java/de/planmarshall/api/control/PlanSettingsUpdateResult.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
  - `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
  - `pm-api/src/main/resources/messages/overview.en.properties`, `overview.de.properties`
  - `pm-api/src/test/java/de/planmarshall/api/message/OverviewCatalogueTest.java`
  - `pm-operator/src/test/java/de/planmarshall/operator/FindCommandTest.java`, `ControlDialoguesTest.java`, `ControlCommandTest.java`
  - `pm-operator/src/test/java/de/planmarshall/operator/epicview/EpicViewFormattingTest.java`, `epicview/EpicViewLevelTest.java`
  - HYPOTHESIS `ConfigCleanupCommand.java`, `RolesCommand.java`
  - HYPOTHESIS the tests of `EnrolHarnessCommand`, `DecomposeCommand`, `AnswerCommand`, `ProjectCommand`, `CleanupCommand`, `StartApi`

  These stay, because deliverables 1, 2 or 5 still change them: `PlanCommand.java`, `doc/Traceability.adoc` (the parked branch's four Traceability lines; deliverable 1's search), and `operator.{en,de}.properties`.
- **Dropped at Grounding** entries that move to PLAN-228: PLAN-174 L3-1 and PLAN-184 L3-1. **Standing Constraints**, "Not taken here": the PLAN-174 L1-2/L2-2/L2-6/L3-4/L3-6/L3-8 and PLAN-138 L3-1 to L3-11 lines move to PLAN-228. PLAN-42 L3-13/L3-14 stays here.
- **Overlaps** (all below the five-code-file bar):
  - PLAN-219 (`PlanCommand.java`), unchanged;
  - PLAN-140 now shares `operator.en.properties` only (`WorkActionsClient.java` left with deliverable 3);
  - PLAN-216 no longer overlaps (`overview.{en,de}.properties` left with deliverable 4);
  - new: PLAN-228, which runs after this plan and shares `PlanCommand.java`, `doc/Traceability.adoc` and `operator.{en,de}.properties`.

  Whichever merges second merges `main`.
- **Unblocks** adds PLAN-228.
- **The size:** now about 35 files (the parked branch's 22, plus deliverable 2's tests and design lines, plus deliverable 5's console, verbs, tests and the `PLAN-224.txt` capture set). The 100-file stop rule is unchanged.
- **Dependencies** otherwise unchanged (PLAN-220 holds every plan of the epic).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-224-cli-verb-modes-42a.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

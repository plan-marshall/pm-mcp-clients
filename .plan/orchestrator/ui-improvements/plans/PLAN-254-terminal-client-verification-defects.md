# PLAN-254: The terminal client's needs rows, help text, arrival line, ended-work key and footer show what the design and the checks say, and the decision chat's untested paths get tests

epic: ui-improvements
workstream: WS-05

> Staged plan spec, runbook lane. It carries the CODE residue of the verification PLAN-63 (`epic.md` Open Defect 26, findings F2 to F5 as verified by a read-only leaf at `main` `ca4666c3` on 2026-12-10), of the landing PLAN-250 (Open Defect 24, item D-2) and of the landing PLAN-140 (Open Defect 22, items L3-3, L3-5, L3-7). Staged 2026-12-10 on the operator's word ("Open defects: make it one or two plans"; this is the code plan, `PLAN-253` is the documents plan). Six deliverables, `pm-operator` and the message catalogue of `pm-api`; no web file, no mock file.
> **Decided by the orchestrator, 2026-12-10 (above the handle-open threshold of 69; change it by a new spec):** the footer fix of deliverable 5 is built. The check `CLI-UX-V-02` names `q` among the keys that stay at 80 columns, the design (`15-overview.adoc:358-362`) puts `? help` and `q leave` in one tier, and the test that pins the opposite (`TuiLayoutTest.java:414-415`, "the help key is never the one the width takes away") is satisfied by `? more` as the key `?`.
> **Left out on purpose, each waits for the operator and is NOT built here:** the activity screen's link event (F5a: `link submit:TASK-003` prints a raw link name and target; it needs a design line for what a link event shows), the rule for a plan shown by title in one view and by id in the next (F5d: a design conflict between `texts-and-languages.adoc:193-197` and `04-console.adoc:45`, `16-plan-view.adoc:29,178`), the decision chat with a proposed answer (L3-4: it needs a mock chat whose proposal is an `answer`, a mock change), whether the held prompt redraws when a reply finishes (L3-6: a design decision first), the nits L3-8 to L3-11 and D-4 to D-9, and the web items.
> **Read before the first edit:** `landings/PLAN-140.md`, `landings/PLAN-250.md` and Open Defect 26 of `epic.md`. Every anchor below was read at `ca4666c3`; the plan re-reads each one at its own head before the first edit, confirms or refutes it, drops one that no longer holds, and records each in its progress record. A pasted claim or a landing message is a lead and is verified.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

The verification of the terminal client's presentation (PLAN-63) found five defects that the unit tests did not: the overview names the kind twice in a machine row, the German `pm-operator -h` is English, the console's arrival line prints an ISO instant, `E` on a needs row opens a level scoped by a URL, and the plan view's 80-column footer drops `q leave`. This plan fixes each with a red test first, and gives the decision chat of PLAN-140 the tests its landing analysis found missing, so that a removed branch fails something.

## Deliverables

Specification: `doc/design/shared/needs-and-find.adoc` § machine items; `doc/design/terminal-client/15-overview.adoc` § footer (`:358-362`); the checks `CLI-VD-V-05`, `CLI-CC-V-01`, `CLI-CC-V-02`, `CLI-UX-V-02` of `doc/claude_review/cli/`; `doc/design/terminal-client/14-transcripts-decisions.adoc`.

1. **A machine row names the kind once (finding F2, `CLI-VD-V-05`)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `ProjectsOverviewLevel.java:232-252` draws the kind cell from `shortNeedsItemKind` and the title cell from `OverviewFormatting.formatNeedsItemSubject` (`:485-499`); for a credential item without a place the subject is `overview.needs.credential` ("credential") and for a cleanup item `overview.needs.subject.cleanup` ("cleanup"), so the row reads `! credential  credential` and `! cleanup  cleanup`. The design (`shared/needs-and-find.adoc:26-45`) shows a machine item as the kind mark `machine` plus the reason bracket and no title. Make the subject of a placeless machine item what the design shows (the reason, or nothing), never the kind word again; the printed `needs` list uses the same function and changes with it. The findings row is NOT a defect: its subject is the epic title and its act the verb `epic findings <id>`; do not touch it. Remove a catalogue key (en and de) that no code reads any more.
 - Done when:
   - `NeedColumnsTest`: a credential item and a cleanup item without a place never produce a kind cell equal to the subject cell, in `en` and `de`, at 120 and 80 columns; fails on the code at `ca4666c3` (evidence order: `test-first`).
   - A capture of the overview with a credential and a cleanup row in `en` and `de` (`screen-captures/PLAN-254.txt`, per `27-tui-testing.adoc`) shows no row that repeats its kind (evidence order: `none`).

2. **The German help of `pm-operator` is German, and the root `--json --help` is ASCII-safe in German too (finding F4, `CLI-CC-V-01`; Open Defect 24 D-2)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What:
   - `PmOperator.java:44` carries the literal `description = "Operator command line of PM-MCP."` and `mixinStandardHelpOptions = true` takes Picocli's own English texts for `-h`/`--help` and `-V`/`--version`. The German texts exist under the wrong keys: `pm-api/src/main/resources/messages/operator.{en,de}.properties:851-853` hold `usage.help`, `usage.version`, `pm-operator.description`, which Picocli never reads. Read the Picocli 4.7.7 documentation for the keys it reads for a command's description (`usage.description` under the command's qualified name) and for the standard help options of the mixin (`mixinStandardHelpOptions.help`, `.version`, or the keys the jar's `CommandLine.Model` resolves) and put the texts under those keys, in `en` and `de`; remove the literal from the annotation and the unused keys. Check that the subcommands' own keys (`pm-operator.status.usage.description` and the like) still resolve.
   - `LiteralTextGuardTest` passes although the annotation holds an English literal: extend it so that a literal `description`, `header` or `footer` in a `@Command` or `@Option` annotation of `pm-operator/src/main` fails, with a negative control that plants one.
   - Open Defect 24 D-2: the root `pm-operator --json --help` writes its usage unconverted (`PmOperator.java:203-219`, `machineReadable`); `AsciiOutputPromptsTest.jsonHelpIsAsciiUnderLangC` pins `en` under `LANG=C` only. Add the case for `de` under a non-UTF-8 locale; fix the code if it is red, and say `not reproduced` in the landing message if it cannot be made red.
 - Done when:
   - A test over the German `-h` (the root and one subcommand) asserts that the description, the help option and the version option carry the German catalogue text and no English text outside the glossary; fails on the code at `ca4666c3` (evidence order: `test-first`).
   - `LiteralTextGuardTest`: a planted `@Command(description = "…")` literal fails the guard and the real sources pass (evidence order: `test-first`).
   - The `de` non-UTF-8 `--json --help` case asserts ASCII-only output (evidence order: `test-first` if red at head, else `none` with the not-reproduced statement).

3. **The console's arrival line prints a relative age, not an ISO instant (finding F5, second surface, `CLI-CC-V-02`)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `EntryFlow.java:443-451` passes `page.oldestUnreadTime()` (an ISO instant) straight into the catalogue key `report.arrival.line`, so the console prints `▪ 7 unread reports since 2026-10-13T08:00:00Z · reports shows them`. Every other screen formats a time through the display layer: `Display.time(locale, iso, clock)` (`pm-api` `display/Display.java:229`; the instant forms are at `:190,207`). Pass the value through it with the context's clock, in the style the neighbouring screens use, in `en` and `de`; an absent time stays the empty string it is today.
 - Done when:
   - A test over `EntryFlow`'s arrival line with a fixed clock asserts that the line contains no ISO instant (no `T` between digits and no trailing `Z`) and contains the display layer's text for that age, in `en` and `de`; fails on the code at `ca4666c3` (evidence order: `test-first`).
   - The capture `console-find` and the console captures that carried the instant are regenerated, and the progress record says which were regenerated and which were edited by hand (evidence order: `none`).

4. **`E` on a needs row opens the ended work of the row's project (finding F5, third surface, `CLI-CC-V-02`)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: `OverviewFullScreenApp.openEndedLevel` (`:3254-3270`) takes, on the OVERVIEW level, `stack.selected().id()` as the project id and guards only against the `__` group rows. A "Needs you" row's id is `needs:` plus the URL-encoded link of the item (`ProjectsOverviewLevel.java:48,188`), so the ended-work level opens with that string as its scope and reads `Ended work · needs%3Afindings%7C%2Fapi%2Fv1%2Fepics%2F…` and `Nothing in needs%3A…`. Map a needs row to the project its item belongs to (the item carries the project; read `ProjectsOverviewLevel` and the item type for the field), or do nothing when the row has no project; never use a row id that is not a project id as a scope.
 - Done when:
   - `OverviewFullScreenApp` test (or the existing key-handling test class of the overview): with a needs row selected, `E` opens the ended-work level whose scope is the item's project id and whose title and body contain no `%3A`; with a row that has no project nothing opens; fails on the code at `ca4666c3` (evidence order: `test-first`).
   - The capture `overview-120-en-E` and its `de` arm are regenerated and show the project name (evidence order: `none`).

5. **The plan view's footer keeps `q leave` at 80 columns (finding F3, `CLI-UX-V-02`)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: at 80 columns the plan view's footer reads `↑↓ move   Enter details   → open   Esc back   a actions   ? more   ? help` and leaves `q leave` out. `TuiKeyRegistry.fit` and `keepCells` (`:359-413`, the doc comment at `:347` says "the help cell is always kept") reserve two cells for the one key `?`: `? more` and `? help`. When `? more` is drawn it stands for the `?` key; do not reserve or draw a separate `? help` cell then, so `q leave` (the check names `a`, `Enter`, `Esc`, `?`, `q`) fits. The footer priority of the design (`15-overview.adoc:358-362`) puts `? help` and `q leave` in one tier before the level's jumps and cuts no key in the middle; a level whose footer fits without `? more` keeps `? help` as before. Update the assertion at `TuiLayoutTest.java:414-415` ("the help key is never the one the width takes away") to what it means: the `?` key is present, as `? help` or as `? more`, and `q leave` is present at 80 columns in the plan view. List every other level whose 80-column footer changes in the progress record and regenerate its capture.
 - Done when:
   - `TuiLayoutTest.footersAtEightyColumns` (or its plan-view case): the plan view's footer at 80 columns contains `a`, `Enter`, `Esc`, `?` and `q`, contains no cut key and no residue, and `? more` appears exactly when a key was left out; fails on the code at `ca4666c3` (evidence order: `test-first`).
   - `TuiCapabilityIT.helpOverlayShowsAllKeys` and `footerHasNoResidue` stay green; the captures `plan-80-en.txt`, `PLAN-50/plan-view-80x24-en.txt` and the other regenerated ones are named with the reason (evidence order: `none`).

6. **The decision chat's untested paths are tested (Open Defect 22 L3-3, L3-5, L3-7)**
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, plan-marshall:ref-code-quality
 - Persona: implementer
 - What: the behaviour exists; the order of evidence is `mutation-after` (a test written against shipped code is run once against the production line reverted, must fail, and the revert is not kept).
   - `AnswerChatTest` (L3-3): the answered-elsewhere path (`decisionClosed`, `answeredElsewhere`), `r) reject`, the hold's release, Ctrl+C in the chat, and the waiver test that today guards the prompt text only (the `chatTarget` waiver guard is unreachable from it): one test each; removing the production branch must fail it.
   - `StartChatDativeTest` (L3-5): the class carries no `@EnableGeneratorController` and its inputs are hand-written; draw the input from `Generators`, and prove that `WorkChatDialogue` feeds the dative to the carrier messages (the landing found it unproven for five of the six); the expected catalogue texts stay literal.
   - `PlanViewLevelTest` and `ProjectWorkLevelTest` (L3-7): the queued-revision cases "paused" and "removal on refusal or lapse" have no test; the landing's "removal" is the pre-existing `queuedRevisionRow`. Add both for the two levels.
 - Done when:
   - For each new test of `AnswerChatTest` and each of the four queued-revision cases, the assertion fails when the production line it guards is reverted and the revert is restored; the progress record names each mutated line (evidence order: `mutation-after`).
   - `StartChatDativeTest` carries `@EnableGeneratorController`, takes its input from `Generators`, and one assertion fails when the dative is replaced by the nominative in `WorkChatDialogue` (evidence order: `mutation-after`).
   - `./mvnw -pl pm-api,pm-operator verify` passes with no timer wait added (evidence order: `none`).
   - **Sonar:** the pull request's open new-code issues and the security hotspots still to review are read at the head after the push and stated as `sonar_open_new_issues=N` (`unknown` for a failed read, never `0`), with the rules left open.

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). At the head: `./mvnw -pl pm-api,pm-operator verify` and `… -Pintegration-tests`; the full `./mvnw verify`; `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed IN THE SAME PULL REQUEST. Run the `-Ppre-commit` command yourself, as written, and name its log in the landing report. No `javac` and no ad-hoc verifier class.
- **Ports of this plan:** mock web port `22540`, app port `22541` (`AGENTS.md` § Ports); the plan needs the mock for the terminal captures (`27-tui-testing.adoc`). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Terminal check** through the screen capture harness (`27-tui-testing.adoc`) for deliverables 1, 3, 4 and 5, in `en` and `de`, saved as `pm-operator/src/test/resources/screen-captures/PLAN-254.txt`, and `ScreenCaptureIT` for the footer at 80 columns.
- **Code standards of `CLAUDE.md`:** every new text en and de through the catalogue; test input from `Generators` with `@EnableGeneratorController` (the expected contract value stays literal); never catch or throw generic `Exception`/`RuntimeException`; package-private over public; no `System.out`/`System.err` except where a CLI writes its own output; no new dependency or plugin; pre-1.0, no compatibility shim; no timer wait in a test. Tests never read documentation (ADR 002).
- **No web file, no mock file.** `pm-web-app`, `pm-web-e2e` and `pm-mock-runtime` are untouched; if a deliverable seems to need one, stop that deliverable and report it `blocked` with the reason.
- **Order of evidence.** Deliverables 1 to 5 fix a defect: the red test is committed before its fix (`test-first`). Deliverable 6 tests shipped behaviour: `mutation-after`; report it as such, never as `test-first`.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more; stop with a landing message that lists every unmet Done-when rather than merging with one unstated.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** the documents plan PLAN-253 may edit `doc/design/terminal-client/04-console.adoc`, `14-transcripts-decisions.adoc` and `doc/claude_review/cli/visual-design/verification.adoc`; this plan may edit `15-overview.adoc` and `shared/needs-and-find.adoc` where a deliverable changes what they state. The running PLAN-63 reads the terminal client and the captures: a capture regenerated here is not its evidence. Whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, the root-help case of deliverable 2 as `fixed` or `not reproduced`, which captures were regenerated and which edited by hand, per test of deliverable 6 the mutated line, the `self-review` outcome as it was (not `clear` unless it ran), and every unmet Done-when. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: the subject of a placeless credential or cleanup need repeats the kind cell — read at `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:485-499`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java:232-252`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 by a read-only leaf on 2026-12-10 (the PLAN-63 findings verification, landings/PLAN-140.md); the orchestrator re-read OverviewFormatting, EntryFlow, OverviewFullScreenApp, PmOperator and TuiLayoutTest
- OBSERVED: `PmOperator.java:44` carries an English description literal and `mixinStandardHelpOptions` takes Picocli's English texts; the German texts sit under keys Picocli does not read — read at `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:44`, `pm-api/src/main/resources/messages/operator.de.properties:851-853`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 by a read-only leaf on 2026-12-10 (the PLAN-63 findings verification, landings/PLAN-140.md); the orchestrator re-read OverviewFormatting, EntryFlow, OverviewFullScreenApp, PmOperator and TuiLayoutTest
- OBSERVED: the root `--json --help` writes usage unconverted and its test pins `en` under `LANG=C` only — read at `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java:203-219`, `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputPromptsTest.java:695`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 by a read-only leaf on 2026-12-10 (the PLAN-63 findings verification, landings/PLAN-140.md); the orchestrator re-read OverviewFormatting, EntryFlow, OverviewFullScreenApp, PmOperator and TuiLayoutTest
- OBSERVED: the console's arrival line passes the oldest unread time as an ISO instant — read at `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java:443-451`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 by a read-only leaf on 2026-12-10 (the PLAN-63 findings verification, landings/PLAN-140.md); the orchestrator re-read OverviewFormatting, EntryFlow, OverviewFullScreenApp, PmOperator and TuiLayoutTest
- OBSERVED: `E` on an overview needs row takes the row id as a project id — read at `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java:3254-3270`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 by a read-only leaf on 2026-12-10 (the PLAN-63 findings verification, landings/PLAN-140.md); the orchestrator re-read OverviewFormatting, EntryFlow, OverviewFullScreenApp, PmOperator and TuiLayoutTest
- OBSERVED: the footer reserves a `? more` and a `? help` cell and the layout test pins the help cell — read at `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java:347-413`, `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java:414-415`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 by a read-only leaf on 2026-12-10 (the PLAN-63 findings verification, landings/PLAN-140.md); the orchestrator re-read OverviewFormatting, EntryFlow, OverviewFullScreenApp, PmOperator and TuiLayoutTest
- OBSERVED: the decision chat's answered-elsewhere, reject, hold-release and interrupt paths, and the queued-revision cases "paused" and "removal", have no test; `StartChatDativeTest` has no `@EnableGeneratorController` — read at `landings/PLAN-140.md` (L3-3, L3-5, L3-7) and `pm-operator/src/test/java/de/planmarshall/operator/AnswerChatTest.java`, `StartChatDativeTest.java`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 by a read-only leaf on 2026-12-10 (the PLAN-63 findings verification, landings/PLAN-140.md); the orchestrator re-read OverviewFormatting, EntryFlow, OverviewFullScreenApp, PmOperator and TuiLayoutTest
- HYPOTHESIS: Picocli 4.7.7 reads the command description under `usage.description` of the command's qualified name and the mixin's help options under `mixinStandardHelpOptions.help` and `.version` — confirm/refute from the documentation of resource bundles in the jar at the head (verify-at-outline)
- Verify-first clause: the line numbers were read at `ca4666c3`; PLAN-63 and PLAN-253 may have changed neighbouring files. Re-read every anchor at the head before scoping; a claim that no longer holds is dropped and recorded, never fixed on a belief.
  - verdict: unverifiable | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/NeedColumnsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputPromptsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerChatTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartChatDativeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/LiteralTextGuardTest.java`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-254.txt` [new]
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/shared/needs-and-find.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): the running PLAN-63 reads the terminal client and its captures and writes documents only (never a block); the documents plan PLAN-253 shares `doc/design/` files at most (documents, never a block); every other hit is an archived plan.
- Adjacent to: the web plan PLAN-252 (web code and one mock state; no shared file), the verification PLAN-63 (its findings F2 to F5 are fixed here; it records what it read before)

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-254-terminal-client-verification-defects.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

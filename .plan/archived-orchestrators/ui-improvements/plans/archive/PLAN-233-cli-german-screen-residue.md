# PLAN-233: German CLI screen residue and the PLAN-224 fixes pinned

epic: ui-improvements
workstream: WS-05

> Staged plan spec, runbook lane. Grounded at origin/main `1480bb142fd4144654d2f722de70cc5dd1c59111` (short `1480bb14`).

> **Finding 2026-12-03** (the doc-edit change of PR #698, `Log` reworded to `Protokoll`): in the 80x24 German cleanup screens the token-usage row now wraps one character early ("11 Protokoll" then "e"), the "Übersicht" summary wraps at a different point, and the one extra line scrolls the "✓ Runtime läuft" line off the top (the regenerated `PLAN-174-cleanup-*-80x24-de.after.txt` captures show it). Deliverable 1 owns it: its width test also covers the cleanup table rows and the summary, not only the delete preview. Also still open and named by the same PR: `zurückgehalten` stands under other German keys (`overview.epic.*`, `overview.needs.held`, `epic_view` ended_held, `operator.actions.epic.reason.held`, `operator.console.badge.held`, `control.hold.kind.held`), so the design's "held is aufgehalten wherever it stands" is not true for them; the operator decides whether one more change aligns them.

> **Emit note 2026-12-04** (the operator: "analyze, land and emit"; gates at emit: surface declarative, 0 files shared with the running PLAN-204, at most the one `MockRuntimeEngine.java` file shared with the two other plans emitted in this round, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row): grounded at `1480bb14`, since then PR #698 (`7be7b0bd`) reworded `Log` to `Protokoll` in the German texts and regenerated the four `PLAN-174-cleanup-*-de.after.txt` captures (deliverable 1 already carries the 80x24 wrap it caused), and PLAN-212 (#696) shifted the `MockRuntimeEngine.java` anchors after `:2824` by +8 to +40 lines: re-read every anchor at start (verify-first). Shares `MockRuntimeEngine.java` with PLAN-214 and PLAN-235 (one file, no prompt): merge main.

## Objective

Close the German-screen residue and the unpinned fixes of the terminal client: the cleanup delete preview that wraps mid-word at 80 columns, the two PLAN-224 fixes no test pins, a catalogue typo, the Traceability "Verified by" lines of rows with no implementation here, and the hand-written literals PLAN-224 left in `PlanCommandTest`. Last, try a catalogue-only way to German `help plan` descriptions; if it needs a picocli factory or a picocli bump, the lane stops and the operator decides.

## Deliverables

1. Cleanup screens in German at 80 columns, and the captures regenerated.
   - `pm-operator/src/test/resources/screen-captures/PLAN-174/PLAN-174-cleanup-delete-80x24-de.after.txt` lines 7-8 and 19-20 hard-wrap mid-word ("nicht mehr re / gistriertes Projekt", "registriertes P / rojekt löschen?"). `CleanupCommand.java` `previewText` (`:1333-1346`) renders the `operator.cleanup.delete_preview*` messages (`pm-api/src/main/resources/messages/operator.de.properties:752-755`) as one long line; `MAX_LINE = 80` is `:74`. Wrap at word boundaries (reuse the public `StateDialogue.wrap(String, int)` at `StateDialogue.java:305` or a catalogue `\n` as `_keep` already does), for the preview and the same for `summary`/`summary_frees` (`:837-838`) when they exceed 80.
   - English text left in the German capture lines 11, 12 and 15 (`merged (#214)`, `no change`, `letzte Bereinigung today 03:00`) comes from the runtime's free text: `CleanupItemEntry.outcome`, `CleanupSummary.lastSweepAt` (strings) and the mock fixtures (`MockRuntimeEngine.java:293` `SWEEP_TODAY`, `:10123-10130`, and the scenario JSONs `reports-and-system.json`, `fully-onboarded.json`). The client cannot translate free text. Change the MOCK fixtures to what the real runtime sends only where that is known; if the wire contract needs a coded outcome (an engine change outside this repository), STOP and ask; otherwise leave the words and say so in the PR.
   - Regenerate the captures: `./mvnw verify -pl pm-operator -am -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=PLAN-174 -Dpm.screens.out={absolute dir}` (macOS or Linux, `/usr/bin/script`; set file `screen-captures/PLAN-174.txt`; `doc/design/terminal-client/27-tui-testing.adoc:160-164`). Captures are evidence only, nothing compares them: a unit test in `CleanupCommandTest` asserts no output line of the German preview and summary exceeds `MAX_LINE`.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: implementer
2. Pin the two PLAN-224 fixes (landing `PLAN-224` L3-1, L3-2).
   - `OverviewFullScreenApp.changesOpenSelected` (`:2991-3042`) takes its snapshot under the monitor, reads the file outside it (`CHANGES_READ_ATTEMPTS = 2`, `plan.changes.overtaken`) and applies under it again. The test hook `onFileRead.run()` (`OverviewChangesKeysTest.java:149`) runs on the fake server thread without taking the monitor, so putting the read back under the monitor passes. Pin the rule: a test where the hook asks for the monitor from another thread and fails if the read holds it.
   - `PmConsole.java:222` loops on `exit` only; `quit` was removed. `OperatorVerbsTest.java:63` only checks the completer lacks `quit`. Add a `PmConsoleTest` case that `quit` is an unknown verb (the notice for an unknown verb) and `exit` ends the console, in `en` and `de`.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: module-tester
3. Small residue in one change.
   - `Prozesbaums` typo: `pm-api/src/main/resources/messages/operator.de.properties:879` (`plan.option.depth`, to `Prozessbaums`); the English twin is `:879` of `operator.en.properties`. Add a catalogue test only if one already guards German spelling of keys, otherwise just fix.
   - `doc/Traceability.adoc` PM-WF-19 (`:117-124`) and PM-SKILL-4 (`:173-180`) say "Implementation: none in this repository" but keep `Verified by: link:../pm-operator/src/test/java/...`; rows with no implementation here say "Verified by: none". Align them.
   - Generators literals PLAN-224 left in `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`: `printsPipedHunksWithTabsAndOneMarker` (`:1286`), `printsTheEmptyList` (`:1317`), `refusesABlankFile` (`:1344`), `refusesConflictingModes` (`:1362`, literals "fix-relay", "TASK-1", "src/A.java" at `:1373`, `:1384`). Input comes from `Generators`; expected contract text stays literal.
   - The PLAN-174/176 CLI minors named in `epic.md`: the PLAN-174 minors went to PLAN-42a D0 (branch `feature/42-cli-verb-modes-and-help`) and PLAN-176's are web/engine; the lane finds nothing CLI-side addressed here and says so in the PR instead of inventing work.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
   - Persona: implementer
4. LAST: German `help plan` descriptions. `PlanCommand.java:84-96` declares `description = "Inspects or controls plans."`; `:129-143` set `descriptionKey` on options and parameters only; `PmOperator.java:273-278` `applyResourceBundle` sets the bundle recursively. Try the picocli bundle keys `<command>.usage.header` / `usage.description` in `operator.de.properties` and `operator.en.properties`. If this works in the existing picocli version, assert the German header of `help plan` and its subcommands in a test. If it needs an `IHelpFactory`, a picocli bump or a new dependency, STOP and ask the operator; deliverables 1 to 3 stay committed.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: implementer


### Done-when

- `CleanupCommandTest` has a new line-width case for the German delete preview and summary; at `1480bb14` the capture shows the mid-word breaks (new behaviour: the case fails at `1480bb14`).
- The regenerated `PLAN-174-cleanup-delete-80x24-de.after.txt` has no line cut inside a word.
- The new `OverviewChangesKeysTest` case fails when `changesOpenSelected` reads inside `synchronized(OverviewFullScreenApp.this)` (mutation tried once, reverted); the new `PmConsoleTest` case fails when `quit` is added to the loop's exit test (mutation tried once).
- `grep` of `PlanCommandTest.java` finds no hand-written input literal in the four named tests; `doc/Traceability.adoc` PM-WF-19 and PM-SKILL-4 read "Verified by: none".
- Holds at `1480bb14`: `./mvnw verify -pl pm-operator -am` is green and the catalogue parity tests of `pm-api` stay green.
- Open Sonar findings at the PR head: listed (issues plus hotspots to review, `unknown` for a failed read, never `0`).

## Standing Constraints

- Never add a dependency or plugin and never bump picocli without the operator's word (CLAUDE.md); no deprecation cycles or shims.
- JUnit 5 only, `@DisplayName`, AAA, `@EnableGeneratorController`, input from `Generators`; no Mockito/Hamcrest; no `System.out` except where the CLI writes its own output; `CuiLogger` for logging.
- German texts keep `\u` escapes in `*.properties` as the file does; `en` and `de` change together (parity tests).
- Captures regenerate through `ScreenCaptureIT` only, never by hand edit.
- A wire-contract change (coded outcome, sweep time as a timestamp) belongs to the engine repositories: the lane reports it and stops.
- Sonar: fix in a pushed commit or dismiss only on the operator's selection (`sonar_rest transition`); the lane never dismisses alone.

## Claim Labels

- OBSERVED: capture lines hard-wrap mid-word; the English capture fits the same lines in 80 columns — read at `pm-operator/src/test/resources/screen-captures/PLAN-174/PLAN-174-cleanup-delete-80x24-de.after.txt` and the English counterpart
- OBSERVED: `CleanupItemEntry.outcome` and `CleanupSummary.lastSweepAt` are free-text strings; `overview.ended.outcome` (an ICU select over coded outcomes) is used by `FindCommand`, `StatusCommand`, `EndedWorkLevel` but not by `CleanupCommand` — read at `pm-api/src/main/java/de/planmarshall/api/system/`
- OBSERVED: the typo is at `operator.de.properties:879` (the file is `operator.de.properties`, not a `plan_view` file)
- OBSERVED: no test pins the monitor rule or the removal of `quit` — `OverviewChangesKeysTest.java:149`, `OperatorVerbsTest.java:63`
- OBSERVED: the mock fixtures hold the English words — `MockRuntimeEngine.java:293`, `:10123-10130`
- HYPOTHESIS: `StateDialogue.wrap` yields the right breaks for German words with `ß`/umlauts and ANSI-free text — confirm at `StateDialogue.java:305` and the new test (verify-at-outline)
- HYPOTHESIS: picocli of the managed version reads `<command>.usage.header` from the resource bundle set by `applyResourceBundle` for every subcommand — confirm/refute by the trial of deliverable 4 (`PmOperator.java:273-278`, `${version.picocli}` in `pm-operator/pom.xml`)
- HYPOTHESIS: the real runtime sends coded outcomes the client could render — unverified here, the daemon specification is outside this repository
- Verify-first clause: re-measure the German preview at 80x24 and at 80x30 before changing the wrap; refutation (the lines already fit) loops back to re-scope.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java` — `previewText`, `printJob`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties` — wrap, typo, header keys
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties` — twin keys
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-174/PLAN-174-cleanup-delete-80x24-de.after.txt` — regenerated
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java` — Generators literals
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OverviewChangesKeysTest.java` — monitor test (HYPOTHESIS: the class may sit in a sub-package; verify-at-outline)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleTest.java` — `quit` case (HYPOTHESIS for the exact path)
- OBSERVED: `doc/Traceability.adoc`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/CleanupCommandTest.java` — width case
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` and `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json` — only if the fixtures change
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`, `PmOperator.java` — only if the header trial needs code

## Dependencies and Sequencing

- Depends on: none.
- Overlaps with (by named file, from the staged spec corpus, not by reading them in depth): `PLAN-44` (names `CleanupCommand`, `PlanCommand.java`, `PmConsole.java`, both `operator.*.properties`), `PLAN-48` (`PlanCommand.java`, `PmConsole.java`, `PmOperator.java`, `operator.*.properties`, `NeedsOneCountTest`), `PLAN-50` (`CleanupCommand`, `operator.*.properties`, captures), `PLAN-140` (`PmConsole`, `operator.*.properties`, captures), `PLAN-219` (`PlanCommand.java`, captures). The code overlap is above five files with PLAN-44 and PLAN-48; run this plan before them or rebase on them, and expect line-level conflicts in `operator.de.properties`. PLAN-42a (branch `feature/42-cli-verb-modes-and-help`) touches the help and verb area: check `PlanCommand.java` and `PmConsole.java` there before outline. Running plans 192, 204, 212, 213, 216: `PLAN-213` names `OverviewFullScreenApp` and `PmConsole` (its spec); expect a textual overlap in `PmConsole` and `OverviewFullScreenApp`, sequence after 213 lands.
- Adjacent to: `pm-api/.../MockRuntimeEngine.java` stays untouched unless a fixture changes; PLAN-212/214 own that file's other regions.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-233-cli-german-screen-residue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its PR and its inbox message.

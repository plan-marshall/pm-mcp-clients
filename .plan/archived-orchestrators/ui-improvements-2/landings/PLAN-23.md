# Landing Analysis: PLAN-23 — Terminal console completion, numbered needs and refusals

epic: ui-improvements-2
workstream: WS-04
pr: #903 (merge commit `25c2cd8f`, 90 files, +5538 −617 by `git diff c05880e9 25c2cd8f`; the lane says +5271 −578), merged 2026-12-20 through the merge queue

> Landing record for one shipped plan, analysed 2026-12-20 on the operator's word ("analyze, land and emit"), from the inbox message `rb-23-terminal-console-completion-refusals-001` (kind `landing`, a lead, corroborated below against git and the PR) and one read-only three-layer leaf. The orchestrator re-read the main points at `25c2cd8f`; the rest is marked leaf-only or hypothesis. Sonar was not re-read: the connector is down, so `sonar_open_new_issues=0` with gate `ok` is the lane's own value. GraphQL read by the orchestrator: 26 review threads, 0 unresolved. One leaf claim was wrong and is not used: it said PLAN-29's branch had merged in #903; PLAN-29's PR is #905 and is open.

## Deliverable Fidelity vs Spec

The lane counts 7 of 8 deliverables done. D6 is absent from `main` (checked). D8 is counted met by the lane and is not: its point (a) is unfixed (L3-1).

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Prompt, status block, notices | met, with caveats | `ConsolePrompt.format`, `ConsoleStatusBlock.format`, `PmConsoleTest`, `SseReaderTest`. The allowlist entries `console-80x24-en` and `cleanup-80x24-en` stay, so the colour check cannot tell whether the rebuilt screen complies. The prompt no longer shows `setup 3/7` and nothing at the prompt says that Enter continues an onboarding (leaf-only). |
| D2 — Numbered needs and the stale list | met | `NeedsListSession`, `PmConsole.resolveNumberedArgument`, `NumberedNeedsTest`; the staleness bound holds the runtime with a latch (leaf-only). |
| D3 — Completion | met, one test cannot fail | `ConsoleCompleter` is the installed completer; L2-1. |
| D4 — The shell completion script | met | `CompletionCommand` (`bash`, `zsh`), `CompletionCommandTest` runs `bash -n`, `NativeOperatorHealthIT`. No injection path: the bash text is the model's own, the zsh preamble is a catalogue string. |
| D5 — Usage hints and refusals per context | partly met | `UsageHintsTest` goes through the real console; the gate refusals name the act. `TuiLayout.needed(View)` returns the constant `MIN_COLUMNS` for every view (checked), which is not "the narrowest width a view's layout needs"; L2-2, L3-6. |
| D6 — Notices on any terminal, never inside a dialogue | not met, absent from `main` | no `ConsoleNoticeHold`, `TerminalNotifier` or `console.notify` at `25c2cd8f` (checked). The lane built it at `62cae2fc` (53 files, +1420 −172, base `07f4f02d`) and split it off at the 90-file stop; that commit is on no branch and no reflog entry (checked, L3-9). |
| D7 — Designer mock reseed validation | met against the mock | `validateScenarioStart` from `setScenario` and `reset()`, `validateSeed` in `goToState`; the named mutation tests exist and assert that the stores stay intact (leaf-only; not re-run). |
| D8 — Device revoke by seen id, usage text, German leave keys | partly met | (a) not fixed, L3-1; (b) and (c) met: `j`/`v` in `ProjectSelector`, `CredentialsCommand` and the German catalogue, the German expiry line pinned. |

## Three-Layer Analysis

### Layer 1 — Specified

- **L1-1 (major, checked by the leaf).** The spec's Standing Constraint says a finding without a test name or a "no longer holds" record blocks the merge. The landing message carries per-deliverable test lists and no table for the 35 findings (TE). The merge went through the lane's own gate; the table is missing, not the tests.
- **L1-2 (spec defect).** The header says six deliverables and eight are listed; the 90-file stop was written for six. D6 still says `integrity_pause` becomes `integrity_hold`, which #860 already did (the spec's own Dependencies section says so). "Each deliverable removes the allowlist entries of the screens it fixes" is unmet only because the two entries were tied to D6.
- No clause asks a test to read a file below `doc/`; ADR 002 is not contradicted.

### Layer 2 — Implemented

- **L2-1 (major, checked by the leaf; the test text and the option line re-read).** `ConsoleCompleterTest.typoMatcherDropsTheTypedWord` (`:303`) has the candidates `plan` and `plans` and the typed word `plsn`, so removing `!word.equals(candidate.value())` from the matcher leaves it green. Both typo tests set `COMPLETE_MATCHER_TYPO` themselves (`:247`, `:306`); `git grep COMPLETE_MATCHER` in `pm-operator/src/main` finds nothing at `25c2cd8f`, so nothing proves the production reader runs the typo matcher.
- **L2-2 (major, checked).** `TooNarrowTextTest` computes `needed − 1` from the function it tests and rebuilds the same switch and format call as production; it passes for any `needed()` value and never drives a real view at `needed − 1`. `TuiLayout.needed` returns `MIN_COLUMNS` for every view (`TuiLayout.java:62-65`, re-read); `OverviewFullScreenApp.java:355` still uses `MIN_COLUMNS` directly.
- **L2-3 (leaf-only).** `dialogueReadsDisableHistoryAndCompletion` pins that `setDialogueMode` sets two reader variables; the call sites (`PmConsole.java:283, :489, :859, :929`) carry TE-122 and TE-123.
- **L2-4 (leaf-only).** TE-152 (help prose wrapped to the width) has no unit test; `ScreenCaptureIT` is the only evidence.
- **L2-5 (leaf-only).** `OperatorVerbs.java:27` says the test keeps its own literal set of 25 verbs; `consoleCompleterMatchesOperatorVerbs` compares two reads of the same annotation, so a new verb never fails it. There are 26 verbs with `completion`.
- **L2-6 (leaf-only).** No `Generators.` call in the added operator test lines, with `@EnableGeneratorController` present; fixture ids may be exempt.
- **L2-7 (leaf-only).** The `ProjectSelectorTest.germanPlanPromptLeavesOnV` mutation went red by a hang, not by an assertion.

### Layer 3 — Correct

- **L3-1 (major, checked).** D8(a) "a device is revoked by the id the person saw" is not fixed. `WebCommand.resolveTarget` (`:446`) resolves the position against a fresh list at command time, and `DevicesD8Test:138-146` asserts that with `--yes` the device now at position 2 (`dev-after-2`) is revoked and the printed line names it. That is the PLAN-20 L3-4 hazard written down as expected behaviour; only the line the person reads changed. The landing calls D8 met.
- **L3-2 (minor, leaf-only).** `resolveNumber` with a number beyond the list and an unchanged list returns the line unchanged, so `answer 99` reads "No decision called 99".
- **L3-3 (minor, leaf-only).** The German `revoke_others_title` reads "Alle 1 gekoppelte Gerät" for one device (`operator.de.properties:346`).
- **L3-4 (minor, leaf-only).** In German the credentials confirmation takes only `j`; the `y` that worked before is refused. `ChoicePrompt.isLeave` hardcodes `q` and `v` instead of reading the catalogue.
- **L3-5 (minor, leaf-only).** The shell gate refusal names the leaf verb (`runtime stop` shows `stop`), pinned in `ExitCodesTest`.
- **L3-6 (minor, leaf-only).** `TuiScreenDriver.run` (`:311`) tests and prints the overview's width and text whichever view runs.
- **L3-7 (hypothesis).** JLine's default completion styles stay coloured under `NO_COLOR` (only the two group styles are overridden).
- **L3-8 (hypothesis).** Completion reads the daemon on every Tab with no time bound (`needsItems` loops all pages); ids and display values from the daemon are not sanitised, only descriptions.
- **L3-9 (major for the work, checked).** `62cae2fc` is an object with no ref: `git merge-base --is-ancestor` says it is not an ancestor of `25c2cd8f`, `git for-each-ref --contains` lists nothing and the reflog has no entry. The D6 work of 53 files exists only until the object store is pruned.
- **L3-10 (minor, partly checked).** `OperatorGate.verifyAct()` (`:128`, re-read) still throws `new OperatorRefusedException(e.getMessage())`, the old one-line text without the refused act. `04-console.adoc:23-28` still describes `pm [1 question] ›` badges; `25-system.adoc:390-391` still has `{columns}` where the catalogue uses `{needed}` and `{actual}`; `01-commands.adoc` does not list `completion`; `git diff --stat doc/design` is empty although the spec's Expected Surface lists `01-commands.adoc` and `04-console.adoc` (leaf-only for the design lines). The lane's test names are off (`OperatorD8CatalogueTest` and `NeedsListSessionTest` live inside other files).

## Cross-cutting checks

- **PLAN-22's findings after #903 (leaf, checked by the leaf).** The English `choose_another` and `choose_again` are both `o` (`operator.en.properties:567-568`, the same pair as before); the filter Esc and `pageRows` are untouched. Nothing worsened beyond L2-2 and L3-6.
- **Scope (leaf).** Outside `pm-operator` and `doc/design`: the `pm-api` catalogues for operator, overview, system and error, `SseReader.retryMillis` (new public), `MockRuntimeEngine` and its test, `doc/Traceability.adoc`, one line of `01-cli-and-installer.adoc`. The Harness Integration Table and the specification tables are untouched.
- **D6's remainder against the other plans (leaf, `git show --stat 62cae2fc`).** It touches `ConsoleNotice`, `ConsoleNoticeHold` and `TerminalNotifier` (new), `PmConsole`, `EntryFlow`, `WebCommand`, the hold, event and needs kinds, the catalogues, `running-work.json`, `OverviewFormatting`, `OverviewGroup` and hooks in dialogue classes. PLAN-24 shares five code files with it (`AnswerCommand`, `ConsoleNotice`, `EntryFlow`, `StartPrompt`, `ChoicePrompt`) and consumes the hold-notice contract (TE-160), so it comes after D6; PLAN-29 shares one code file (`OverviewFormatting.java`) and the overview catalogues; PLAN-25 shares `ProjectCommand.java` and the operator catalogues.
- **Review threads (orchestrator).** 26 of 26 resolved. Sourcery refused the PR (line limit); CodeRabbit reviewed.

## Conformance to the Project's Own Rules

- Landing facts: `merge_state=merged`, `cleanup_owed=false`, `unresolved_review_threads=0`, Sonar 0 open issues and gate `ok`, new-code coverage 85.0% (the lane's values, not re-read).
- The lane's rule check records read-class shell commands instead of the dedicated tools, one killed local Maven after a timeout and two failed push or lock races retried; no `gh`, no `javac`. The guard was unenforced.

## Metrics and Anomalies

- Two local quality-gate runs timed out on CPU contention from other worktrees and were retried green. `NativeTranscriptIT.statusMatchesRecordedTranscript` (the time-of-day flake) and two transient tests (`WorkChatDialogueTest.heldLineOfferedAsNextFirstLine`, `ChoicePromptTest.workingWaitInterruptAttributes`) were rerun green without a code change.
- Harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2304`.

## Routing and Merge Behaviour

- The lane rebased onto `809ff2d8` then `c05880e9` (PLAN-22 and the ledger land) and merged through the merge queue as `25c2cd8f`; branch and worktree removed. Nothing is owed by the lane except the D6 it split off.

## Reconciliation Actions

- Row PLAN-23: `pr 903`, `landing landings/PLAN-23.md`, status `running` → `shipped`; the pair archived; the inbox message archived.
- Open Defects G14 records D6 (not built in a PR, commit `62cae2fc` unreferenced), D8(a) and the cannot-fail tests. PLACEMENT: none; D6 is a plan of its own (53 files on top of the 90 merged), PLAN-24 consumes its hold-notice contract; waits on the operator's word.
- PLAN-29 and PLAN-15 (running) rebase onto `25c2cd8f`; reported.

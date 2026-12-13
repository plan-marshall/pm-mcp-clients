# Landing Analysis: PLAN-241 — the prompts convert under LANG=C, every named path has its case, the dialogues and printed commands carry the roles

epic: ui-improvements
workstream: WS-05
pr: #753 (merge commit `4ef04193452efd5796abf0f2fec63ed1bb151e94`, merged 2026-12-07T14:43:10Z, branch `fix/241-cli-prompts-ascii-and-dialogue-roles`)

> Landing record for one shipped plan. Runbook lane (sender `rb-241-cli-prompts-ascii-and-dialogue-roles`, message `rb-241-cli-prompts-ascii-and-dialogue-roles-001.md`, created 2026-12-07T14:44:47Z, drained in the round "analyze landed. After that, handle-open"). Verified against the PR through `gh pr view` (70 files, +4041 −585, re-counted), the review numbers through `runbook_lane review-gate`, and the merged code through `git show 4ef04193:` and `git diff 4ef04193^1 4ef04193`. The lane's facts are leads: the progress file, `guard.log` and the transcript were not opened. The plan was emitted 2026-12-06 and ran on a trace; the merge queue dequeued it once (a pre-existing `WorkChatDialogueTest` flake) and the lane asked the operator, who chose to stabilise the test.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 prompts and `printAbove` convert under `LANG=C` | shipped with ONE named-class path missed | every named path goes through `AsciiOutput.text` / `Glyphs.ascii` / `TuiLayout.text` (`StartPrompt`, `OverviewFullScreenApp:3966`, `EnrolHarnessCommand`, `AcceptEditCommand`, `AnswerCommand`, `ConfigCommand`, `ProjectCommand`, `ProjectSelector`, `RolesCommand`, `ChatStreamFollower`, `FindCommand.readField`, `TerminalTitle:53`, `PmConsole` notification and `printAbove`, `TuiScreenDriver:268`); the JLine question the outline had to settle is answered by a test (`AsciiOutputPromptsTest.jlineDoesNotConvertGlyphsOnDumbOrAsciiTerminal`: a US-ASCII `DumbTerminal` writes `?` for the chevron, so conversion before JLine is required). MISSED: `WebCommand.java:701` writes `revoke_help` through `termOut.println` around the converting writer, and the German text holds `bestätigt` and `Änderungen` (`operator.de.properties:267`) |
| D2 one `LANG=C` case per named source | shipped as specified | count parity 9 = 9: `StartRenderer`, `StartPrompt`, `StartDialogue`, `ConsolePrompt`, `ReviewDialogue`, `WorkActionDialogue`, `WorkChatDialogue`, `StateDialogue`, `ConsoleNotice` each have one `AsciiOutputTest` method (plus `RuntimeActDialogue` as a tenth); `OverviewCommandTest.langCPrintsAsciiOnEveryPrintedPath` covers the same nine in one method plus a printed tree and a dialogue |
| D3 roles on the dialogues and printed commands | shipped, the assertion weaker than the Done-when | `OperatorDialogueAndCommandRolesTest`, `StateDialogueRolesTest` and per-command role tests assert the escape sequence is present and the plain text equals the `NO_COLOR` text modulo SGR; they do not pin the role to the cell (a role on the wrong span passes), and `SystemCommand` has no DONE assertion; `03-dialogues.adoc:322` amended to the true statement (SGR kept, other bytes above `0x7F` become `?`, `--json` and JLine's typed-character echo excluded) |
| Constraint set | met by reading, deviations below | no generic exception, no `System.out` added, no timer wait or sleep in the added test lines, no dependency, no `.properties` file changed; `Glyphs.FALLBACK` gained the one pencil glyph (`U+270E` to `*`), no second table |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (`execution-context-level-3`, by reading only) over 70 files; the orchestrator re-read the load-bearing points at `4ef04193`: `WebCommand.java:686-706`, `operator.de.properties:267`, `ActionSupport.java:468-480`, `ReportsCommand.java:200-212`, `SystemCommand.java:300-312`, `ChatStreamFollower.java` (no `stripEnvelope` line in the diff). The points not re-read (`ChoicePrompt`, `PmConsole` environment sources, `TerminalTitle` truncation, `FindCommand` surrogate echo, the test-file readings) are the leaf's readings and are recorded as leads.
- **Verdict:** layer 1 sound with three premise points; layer 2 implemented with gaps; layer 3 one major defect (a missed D1 path), otherwise minor or info. The code is safe on `main`: the defect shows only a `?` in a German help line under `LANG=C`.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (minor) | JLine does not convert: the outline question the spec left to the lane is settled by a test | checked | confirms | `AsciiOutputPromptsTest.jlineDoesNotConvertGlyphsOnDumbOrAsciiTerminal` |
| L1-2 (minor) | "the client writes ASCII only ... of every view" (`03-dialogues.adoc:322`) cannot hold for JLine's echo of typed non-ASCII; the lane amended the sentence with an exclusion; `FindCommand.readField` converts its own echo beyond that exclusion | checked | refutes | `03-dialogues.adoc:322`, `FindCommand.java:490,555` |
| L1-3 (info) | the Done-when "plain-text output byte-identical with `NO_COLOR`" conflicts with the design: bold and dim stay under `NO_COLOR` (only `TERM=dumb` removes weights); the tests implement identity modulo SGR | checked | refutes | the role tests, `Style` |
| L1-4 (info) | the D3 premise "`PlansCommand` carries no `Style.Role`" is not borne out: `PlansCommand` is untouched, its fallback `StatusCommand` already had 9 role uses at the parent; only the new too-narrow ATTENTION line is new | not_shown_by_reading | none | `PlansCommand.java` |

No layer-1 verdict is persisted: the findings name no corpus claim of a staged spec; PLAN-50 and PLAN-48's own claim rows are unchanged.

### Layer 2 — Implemented

- Fifteen D1 paths, nine D2 sources and eight printed commands trace to code and to a test; the `LANG=C` tests are not vacuous (`LC_ALL` and `LC_CTYPE` removed, `LANG=C` set, the byte assertion fails without the conversion and `contains("> ")` pins the `>` form; `TuiScreenDriverTest` uses locale `de` so the too-narrow text holds umlauts).
- **L2-1 (minor):** the role tests assert an SGR code anywhere in the output, not the cell; a role on the wrong span passes (exceptions: `written by others` dim, the question bold, the System counters, the `FindCommand` and `ProjectsCommand` span tests).
- **L2-2 (minor):** `consolePromptIsAscii` and `consoleNoticeIsAscii` (and their `OverviewCommandTest` twins) wrap the formatter output in `AsciiOutput.of`, so they test the writer, not `PmConsole.readCommand` (`:253`) or `printAboveOrHold` (`:952`); `TuiCapabilityIT` covers the console prompt through a PTY.
- **L2-3 (minor, a false claim in the lane's report):** the lane says it fixed a `ChatStreamFollower` timing race through `stripEnvelope` and the EOF order; the diff of `ChatStreamFollower.java` contains no `stripEnvelope` line (0 hits, re-read) and only converts the writing prompt (`:365-369`) and `printAbove` (`:916`); only `WorkChatDialogueTest` changed for the flake (`awaitOutput("you", n, 5000L)` and a bounded `Thread.join`, condition waits).
- **L2-4 (minor):** files no deliverable explains: `EpicViewLevel.java`, `overview/ProjectWorkLevel.java`, `overview/ProjectsOverviewLevel.java` (whitespace reindent), `PmConsole.java:241` brace reflow, the `PmOperator.java` import tidy, `WorkActionsClient.java` class to record (public shape change, needed so `ChatStreamFollower` can call `client.context()`), `WorkActionDialogue.java:494` drops a duplicated `StartPrompt.SUFFIX` from the archive prompt (a visible fix not in the spec), `WorkChatDialogueTest`; the `FindIT` switch to scrollback ("12 matches span 39 lines") is not explained by reading.
- **L2-5 (info):** `PLAN-241.txt` screen-capture spec present (16 lines, three `LANG=C` entries); the generated captures are not shown by reading.
- Not shown by reading: the 5983 tests, the red runs (seven red commits named), IT 146, CI, Sonar `0`, the doc checks (`docs review` 0, `validate` 0 errors, `verify-links` 32).

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `WebCommand.java:701` | the revoke confirm (`confirm()`): any answer other than Enter, `b` or `back`, with the interface locale `de` under `LANG=C` | `termOut.println(MessageCatalogue.format(locale, "operator.devices.revoke_help", ...))` bypasses the converting writer; `bestätigt` and `Änderungen` reach the terminal as non-ASCII bytes; the `LANG=C` test covers the English text only | **major** (D1's own Done-when: no unconverted line reaches a prompt path; the effect is small) |
| L3-2 | `ActionSupport.java:474` | `printWorkList`: `highlight(row, state, role, style, 0)` searches from index 0 while the id column precedes the state; an id holding the state word (`fix-running`, state `running`) | the id is coloured instead of the state; the substring-leak class the lane says it fixed, left unscoped here | minor |
| L3-3 | `SystemCommand.java:264, :321` | `paintSystemStates` / `highlightTokens`: a longest-first single pass without a word boundary over the whole WORK, WORKERS, JOBS and MODELS lines | a state word inside free text (a project or model label) is coloured; the worker rows are correct (`workerLine(locale, worker, styleState)`, `SystemView:360-383`) | minor |
| L3-4 | `SystemCommand.java:307` | `modelExtrasStart` hard-codes column 22 and the triple-space separator of `SystemView.modelLine` (`"%-22s %s"`) | a label wider than 22 or a layout change disables or misplaces the colour | minor |
| L3-5 | `ReportsCommand.java:206` | `endedRole` without `outcome` in `subjectParams` falls back to English tokens after `ended:` or `beendet:` | a German failed plan (`fehlgeschlagen`) gets no role; whether the runtime always sends `outcome` is not shown by reading | minor |
| L3-6 | `ChoicePrompt.java:759`, `PmConsole.java:621, :1083`, `TerminalTitle.java:39`, `FindCommand` | the ASCII mode is decided from three environment sources: `clientEnvironment().buildEnvironment()`, `context.environment()` and `System.getenv()` (the reader-based `ChoicePrompt` constructor, `readPassword`, the 2-argument `TerminalTitle.set`) | they agree in production and drift under test; no test drives the reader-based constructor under a context `LANG=C`; `readPassword(LineReader, String)` has no caller in main | minor |
| L3-7 | `TerminalTitle.java:53`, `FindCommand.java:555, :578` | the title is truncated to `TITLE_MAX` and converted after (`…` to `...` can pass it); `readField` echoes each UTF-16 char alone (a supplementary character echoes two `?`, `eraseLast` removes one); a legacy overload hard-codes `LANG=en_US.UTF-8` | an over-long OSC title; a stray `?`, only under `LANG=C` with a non-BMP key | info |

`Glyphs.ascii` maps by code point and every `Glyphs` constant has a `FALLBACK` entry; a `UTF-8` user is unchanged (`AsciiOutput.text` returns the input when `asciiMode` is false). Control characters stay neutralised because the conversion runs after the sanitising.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| no generic exception, no `System.out` added | conforms | the added main lines hold none |
| JUnit 5 only, no Mockito or Hamcrest, no timer wait | conforms | no `assertThat`, `sleep` or `waitForTimeout` in the added test lines |
| input from `Generators` with `@EnableGeneratorController` | deviates (minor) | `OperatorDialogueAndCommandRolesTest` carries the annotation and uses no `Generators`; `StateDialogueRolesTest` has neither |
| `@ParameterizedTest` for three or more variants | deviates (minor) | `OverviewCommandTest` loops nine printed paths, `TuiCapabilityIT` loops the printed commands in plain `for` loops |
| every public type documented | conforms | the new overloads and `AsciiOutput.text` carry Javadoc |
| every new operator text through `MessageCatalogue`; `Glyphs` the one table | conforms | no `.properties` change; the pencil glyph added to `Glyphs.FALLBACK` |
| no new dependency | conforms | no POM in the 70-file diff stat |
| spec D1 no unconverted line reaches a prompt path | deviates | L3-1 |
| spec D3 a test per source asserts one done, one failed, one attention cell | deviates (minor) | L2-1 |
| logging through `LogMessages`, `@NullMarked`, ZERO Sonar | not shown by reading | no logging added; no new package; Sonar needs a run |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-2 `readField` converts its own echo beyond the amended exclusion | minor | `FindCommand.java:490, :555` |
| L2-1 role tests assert presence anywhere, not the cell | minor | `OperatorDialogueAndCommandRolesTest` |
| L2-2 two unit cases test the writer, not the console path | minor | `AsciiOutputTest` |
| L2-3 the lane's `stripEnvelope` and EOF claim is not in the diff | minor (a false claim of the report) | `ChatStreamFollower.java` |
| L2-4 eight changed files or edits no deliverable explains | minor | listed above |
| L3-2 `printWorkList` highlights from index 0 | minor | `ActionSupport.java:474` |
| L3-3 `highlightTokens` has no word boundary | minor | `SystemCommand.java:321` |
| L3-4 `modelExtrasStart` column-22 coupling | minor | `SystemCommand.java:307` |
| L3-5 `endedRole` English-token fallback | minor | `ReportsCommand.java:206` |
| L3-6 three environment sources for the ASCII mode | minor | `ChoicePrompt.java:759`, `PmConsole.java:621, :1083`, `TerminalTitle.java:39` |
| L3-7 title truncation order, surrogate echo, hard-coded legacy locale | info | `TerminalTitle.java:53`, `FindCommand.java:555, :578` |

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`, `model=unknown`, `effort=unknown`, `harness=antigravity`, `plugin_version=0.1.0`, `executor_version=0.1.2248`): the landing message is INCOMPLETE under `inbox landing-check` (`missing_keys` `total_tokens`, `model`, `effort`), the known harness gap (decision 8, 2026-11-23): one pointer line. The facts block is otherwise present and complete (`deliverables 3/3`, `merge_state=merged`, `cleanup_owed=false`).
- Duration: emitted 2026-12-06T22:32Z, merged 2026-12-07T14:43Z (about 16 hours, six red-then-green rounds, three CodeRabbit reviews, the `merge_group` dequeue).
- Anomalies: `merge_group` run `47788767899` dequeued on the pre-existing `WorkChatDialogueTest.streamEndFallsBackToPollingWithoutBlocking` (the lane asked the operator, who chose "stabilise the test, test-first"), stabilised in `dc7334e1`; one `OverviewFullScreenTest.shouldFilterAndClearWithEsc:458` flake at `08cfb10d`; one `verify -Ppre-commit` job timed out at its 1800 s bound across a session pause and was superseded. The `theme-readability.yml` run on this merge commit is `success`.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed three heads, 16 inline threads plus one nitpick and one outside-diff item, fixed in `13ca27f5`, `3eb9ee9d`, `1a557257`, `08cfb10d`, all threads replied and resolved; Sourcery skipped (`hard_quota`, diff over 150,000 characters). `runbook_lane review-gate --pr-number 753` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true`, `reason: all_handled`: the first two equal the landing; `review_body_findings_handled` (the lane's 18 fixed findings sit outside that counter) is not re-verified.
- CI/merge: merge queue, `merge_group` run `47842774727`, merge commit `4ef04193`, 70 files, +4041 −585 (re-counted).
- Sonar: the lane reports `sonar_open_new_issues=0`, gate `ok`, 13 smells cleared across heads, 95.7 % new coverage; not re-read in this round: neither verified nor contradicted.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 753
- [x] row `landing` stamped `landings/PLAN-241.md`
- [x] row `plan_marshall_plan_id` stamped `rb-241-cli-prompts-ascii-and-dialogue-roles`
- [x] epic.md narrative reconciled (Decisions entry, the WebCommand Open Defect)
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

- **L3-1 is a major under rule R22 and becomes an Open Defect for the handle-open of this round**: no staged spec edits `WebCommand.java` (`corpus surfaces`: only the shipped PLAN-241 and the staged PLAN-140's `ActionSupport.java` entry are near it), so the residue has no open plan of the same surface; the staging or the fold is the operator's word, put through handle-open. Nothing is staged or edited here.
- L3-3, L3-4 and L3-5 name the reports and system views that PLAN-50 deliverable 3 (roles of the reports, system and explorer views) edits; the fold into PLAN-50 is a minor and stays in this record unless handle-open decides it. L3-2 names `ActionSupport.printWorkList`, an entry of staged PLAN-140's surface.
- L2-1 (cell-level role assertions) is the evidence PLAN-63 (`verify-cli-presentation`) should read when it is un-held.

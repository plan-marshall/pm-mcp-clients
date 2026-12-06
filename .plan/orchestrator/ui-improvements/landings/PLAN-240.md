# Landing Analysis: PLAN-240 — styled-segment rows, the colour roles, the brand line, the widened ASCII path (D1–D5)

epic: ui-improvements
workstream: WS-05
pr: #745 (merged to `main` as `89d3df454712394dd432c7d3cb2cfe1787704a7b`, merge-group run 47685527092, success)

> Landing record for one shipped plan. Runbook lane (sender `rb-240-cli-roles-applied-and-brand-line`, message `rb-240-cli-roles-applied-and-brand-line-001.md`, drained 2026-12-06). Written by the `analyze` verb after verifying claims against ground truth (the PR through `ci pr queue-state`, the merge diff and the merged code through `git`, the provider's review numbers through `runbook_lane review-gate`). The plan carries the two PLAN-44a majors as D4 and D5 (folded in on the operator's word of 2026-12-06, see `landings/PLAN-44.md`).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 styled-segment row model | shipped as specified | `TuiSegment`, `TuiRowText`, `TuiRow` with `List<TuiSegment>` and `line()` returning the visible text; `TuiLayout.rowLine`/`fitRuns`/`styledLine`/`roleStyle` (`:541-660`) pad, cut and invert by segment. All 28 `new TuiRow(` main sites and 7 test sites edited; no `String`-line constructor kept (the spec's "no other shim" held). `TuiLayoutTest.Segments` |
| D2 the roles are applied | PARTLY: the IT Done-when is met, the body is not | roles reach the overview, the epic view, the plan view's state cell and `status`; `TuiCapabilityIT.rolesReachTheViews` and `colourSwitchesOff` find what the Done-when names. The reports, system and projects explorer views build plain segments (`ReportsLevel.java:197`, `SystemLevel.java:344,373`, `ProjectsExplorerLevel.java:349`), the printed process tree (`PlanCommand.renderNode`) got a glyph and no role, and nine dialogue sources keep none (the landing discloses the last only) |
| D3 brand line in every full-screen header | shipped as specified | `TuiLayout.header` (`:226-250`), key `operator.overview.brand` in both catalogues; `brandLineInEveryHeader` covers six headers and the greeting; the brand steps aside when it does not fit; not pinned at the 60-column minimum |
| D4 ASCII fallback on printed and console paths | PARTLY: the writer path is met; prompts, the console `--json` and the per-path cases are not | `AsciiOutput.of`, `PmOperator.execute`, `PmConsole` wrap the writers; `QrCodeRenderer` has an ASCII mode. See L2-1, L2-2, L1-2 |
| D5 `NodeState`'s table absorbed | shipped as specified | `NodeState` is value-only; `Glyphs.stateGlyph(state[, ascii])` gives `+ > ! x o -  .`, all distinct, UTF-8 glyphs unchanged (`GlyphsTest.nodeStatesHaveDistinctAsciiGlyphs`); no other consumer of the removed accessors in the repository; `03-dialogues.adoc` defers to the one state table in `shared/plan-view.adoc` |

The lane reports 5 of 5. By reading, D1, D3 and D5 hold; D2 and D4 hold on their IT Done-whens and fall short of their bodies. What only a run shows (the red-before-green order, the before and after captures, the attribute files, Sonar 0, test counts) is `not shown by reading`; the lane admits the red-run logs of D1 died with the removed base worktree.

## Three-Layer Analysis

One read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`); the orchestrator re-read the points recorded below. By reading: no build, no test run, no write. The leaf corrected the brief: the first parent of `89d3df45` is `a5ca691a` (PLAN-238/3, #747), so the PLAN-240 diff is `89d3df45^..89d3df45` (44 files, +1750 −214), not `84ba771e..89d3df45`.

- **Re-read by the orchestrator at `89d3df45`:** L2-1 (`PmConsole.java:160` wraps the console writer in `AsciiOutput.of`; `:534` and `:555` hand that wrapped writer to `PmOperator.execute`; `PmOperator.java:178-180` decides `machineReadable` and `AsciiOutput.of(out, environment, true)` returns the writer it was given, so the console's converting writer survives); L2-2 for `StartPrompt` (`SUFFIX` is `"  " + Glyphs.CHEVRON + " "` at `:35`, used by `reader.readLine(prompt)` at `:324-325`, and `reader().printAbove(text)` at `:160`, none through `Glyphs.ascii`); L1-1 (the three views' plain segments and `PlanCommand.renderNode` using `Glyphs.stateGlyph` only). The other claims are taken from the leaf.
- **Verdict:** no blocker; **four majors** (two of them the same defect seen from two layers), nine minors, six infos.

### Layer 1 — Specified

- **L1-1 (major):** D2's body says the roles are applied "in the projects explorer, the reports and system views, the printed trees and the dialogues". The reports, system and explorer views draw plain segments and get only the header's bold and the details' dim; the printed process tree and `EpicCommand`, `ProjectsCommand`, `SystemCommand`, `ReportsCommand`, `PlansCommand`, `NeedsCommand`, `FindCommand`, `RuntimeCommand` (none in the diff) carry no role; plan-view task rows (`PlanViewLevel.java:606`) are plain `leaf` rows, so a task's `✓` is not green. The IT Done-when is met, and the landing discloses only the dialogue gap.
- **L1-2 (major, disclosed in part):** D4's Done-when asks for one `LANG=C` case per named path and for `langCRendersAscii` to gain "a printed tree and a dialogue". There is no case for `StartRenderer`, `StartPrompt`, `StartDialogue`, `ConsolePrompt`, `ReviewDialogue`, `WorkActionDialogue`, `WorkChatDialogue`, `StateDialogue` or `ConsoleNotice`; `langCRendersAscii` gained the `status` tree only; `AsciiOutputTest` covers `ChoicePrompt` and `RefusalRenderer` alone.
- **L1-3 (minor):** the nine string-composing dialogue sources keep no role (admitted in the Residue).
- **L1-4 (minor):** the design sentence "the client writes ASCII only" (`03-dialogues.adoc:322`) is unchanged and, with L2-2, not true of every view.
- **L1-5 (info):** the PLAN-219 mark `written by others` keeps no role (`StartRenderer`, `StartDialogue` and `PLAN-219.txt` untouched, so the plain text is byte-identical by construction); the emit note asked for the decision to be recorded and it is recorded nowhere in the tree.
- **L1-6 (info):** `shared/plan-view.adoc` was not edited (it already says `·` → `.`); `03-dialogues.adoc` gained a bullet that defers to it.
- **L1-7 (info):** `PlanViewLevelTest.taskGlyphFollowsItsStatus` is an adapted old test; the real red test for D5 is `GlyphsTest.nodeStatesHaveDistinctAsciiGlyphs`.

### Layer 2 — Implemented

- **L2-1 (major, same defect as L3-1):** the `--json` bypass fails in the console. `status --json`, `plans --json`, `needs --json` and `system --json` typed in a `LANG=C` console are glyph-substituted, which is the CodeRabbit major the lane says it fixed in `a2ec6085`; the one-shot `pm-mcp status --json` path is correct. `AsciiOutputTest.machineReadableKeepsTheWriter` pins the helper's return value, not `execute`'s detection or the console path.
- **L2-2 (major, same defect as L3-2):** the landing says the remaining dialogue sources and `ConsoleNotice` "are covered by the wrapped writer they share". That holds for writer output and is false for JLine prompts and `printAbove`, which write around the writer. Unconverted `Glyphs.CHEVRON` (`›`) prompts: `StartPrompt.java:35,160,324`, `OverviewFullScreenApp.java:3966`, `EnrolHarnessCommand.java:250`, `AcceptEditCommand.java:396`, `AnswerCommand.java:759,1387,1622,1691`, `ConfigCommand.java:337,1413`, `ProjectCommand.java:627,876`, `ProjectSelector.java:48`, `RolesCommand.java:415`, `WebCommand.java:685`; also `ChatStreamFollower.java:842,915` (`printAbove` with `▶`), `FindCommand.readField` (`:449`, `:514`), the OSC title and notification payloads (`TerminalTitle:37`, `PmConsole:1009`) and two too-narrow lines (`TuiScreenDriver:268`, `PlansCommand:124-129`). Whether JLine already turns these into `?` at `LANG=C` is `not shown by reading` (the spec says so too).
- **L2-3 (minor):** "double writer wrap closed" is partly true: in the console `execute` wraps the already-wrapped writer again for stderr and for stdout without `--json`. Idempotent, so harmless but stacked.
- **L2-4 (minor):** `WorkChatDialogueTest.java:1147` (step key `chat.step.reading_plan` → `chat.step.read`) is outside every deliverable, a CI fix on an unrelated surface the lane took to the operator (question 2).
- **L2-5 (info):** the commit message names `TuiRowText.mark`; the real API is `TuiRowText.segments(line, Mark...)`.

### Layer 3 — Correct

- **L3-1 (major):** see L2-1.
- **L3-2 (major):** see L2-2.
- **L3-3 (minor):** `RefusalRenderer.java:177,202` and `ChoicePrompt` use `Style.forProcess()` (stdin/stdout `System.console()` and `System.getenv()`) for a stderr write, so with stderr redirected an SGR can land in the file; `ChoicePrompt.ascii` (`:748`) reads `System.getenv()` where every other path uses `context.clientEnvironment()`.
- **L3-4 (minor):** one state, different roles: `pausing` is ATTENTION in `StatusCommand.stateRole:557` and `ProjectWorkLevel.roleOfPhaseState:242` and RUNNING in `EpicViewLevel.roleOfStatus:683`; `ProjectWorkLevel` colours the whole `phase · state` segment, `StatusCommand` only the state word.
- **L3-5 (minor):** production overloads kept for tests, against "no compatibility shim": `TuiLayout(String[,boolean])`, `TuiScreenDriver(terminal, locale[, ascii])` (default `Style.enabled()`, colour on whatever `NO_COLOR` says), `PlanViewLevel(tree, ended)`, `taskGlyph(status)`, `StatusCommand.renderAlongsideLandings` (3-arg).
- **L3-6 (minor):** formatting damage from a scripted edit: `PmConsole.java:242` and `ChoicePrompt.java:751` (`{        while`/`{        try`), the inline `java.util.Arrays` at `PmOperator.java:178`, a redundant `Objects.requireNonNull(segment.text(), …)` in `PlanCommand.printRows`.
- **L3-7 (minor):** `line()` is no longer stripped for some rows (`ProjectsOverviewLevel`, the epic row in `ProjectWorkLevel`); the screen is padded anyway, so only `line()` and `searchable()` differ, and no test pins it.
- **L3-8 (minor):** weak tests: `OverviewCommandTest.langCPrintsAsciiOnEveryPrintedPath` ignores each verb's exit code and checks neither for empty output nor for expected text (a path that errors with an ASCII message passes); `rolesReachTheViews` finds `▶` colour 6 on the first row holding `▶`, which in the plan view is the selection cursor, so the running node's own cell is not isolated; `OverviewCommandTest` now builds its context with `interactiveTerminal=false` for the whole class, so printed colour is asserted by the one `status` case; `TERM=dumb` is tested on the printed `plans` tree, not on a full-screen view.
- **L3-9 (minor):** none of the new or changed test classes (`AsciiOutputTest`, `OperatorStyleTest`, `TuiLayoutTest.Segments`, `GlyphsTest`) uses `Generators` or `@EnableGeneratorController`; the spec said not to repeat that PLAN-44 deviation.
- **L3-10 (info):** `AsciiPrintWriter` overrides `write(int)`, `write(char[],int,int)` and `write(String,int,int)`; nothing is dropped, escapes (≤ 0x7F) pass, `Glyphs.ascii` is idempotent; a surrogate pair split across single-char writes becomes `??` (still ASCII); with `LANG=C` the wrapper autoflushes `main`'s stdout on every `println` (performance only).
- **L3-11 (info):** the brand costs 15 columns; at 80×24 the deepest plan-view breadcrumb (54 characters in the design example) gets 52 columns and is cut with `…`; at 60 columns the breadcrumb gets 32 of 47; `headerFitsATinyWidth` covers 4 to 20 columns only.
- **L3-12 (info):** segment layout reads correctly: width on visible text, a cut keeps the run order and the suffix, the selection inverts every run, no role sets a background but the selection; no level writes an escape sequence (the only SGR producers are `Style.paint` in `PlanCommand.printRows`, `StatusCommand`, `OperatorStyle.highlight`, the two dialogues and `TuiLayout`'s attributes).

**Layer verdicts:** layer 1 major (2) and minor/info; layer 2 major (2) and minor/info; layer 3 major (2, the same two defects) and minor/info. No blocker. Under the `default` profile the majors are reported to the operator at once and NOT fixed or staged without the operator's word.

## Conformance to the Project's Own Rules

- Confirmed: every new text goes through `MessageCatalogue` (`operator.overview.brand` in both catalogues); no `pm-web`, `pm-relay`, `pm-exec` or `pm-mock-runtime` file changed; `NodeState` has no other consumer; the raw-escape guard of PLAN-44a holds by reading.
- Not met: `Generators` and `@EnableGeneratorController` in the new tests (L3-9); no production shim (L3-5).
- Surface: files outside the declared surface and the Emit note's extras are all explained by a deliverable (`AsciiOutput`, `OperatorStyle`, `PmConsole`, `PmOperator`, `QrCodeRenderer`, `WebCommand` for the QR callers, `RefusalRenderer`, `TuiRowText`, `TuiSegment`, the brand key, `16-plan-view.adoc`'s header sentence, five test classes) except `WorkChatDialogueTest.java` (L2-4). Named and unchanged: `PlanViewFormatting`, `EpicCommand`, `ConsoleNotice`, `StartRenderer`, `LoadRefusal`, `FindCommand`, `27-tui-testing.adoc`.

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-3 nine dialogue sources keep no role | minor | the dialogue sources named in the spec |
| L1-4 the design sentence "ASCII only" unchanged | minor | `doc/design/terminal-client/03-dialogues.adoc:322` |
| L2-3 stacked writer wrap | minor | `PmOperator.java:178`, `PmConsole.java:160` |
| L2-4 unrelated CI fix | minor | `WorkChatDialogueTest.java:1147` |
| L3-3 `Style.forProcess()` on a stderr write; `ChoicePrompt.ascii` reads `System.getenv()` | minor | `RefusalRenderer.java:177,202`, `ChoicePrompt.java:748` |
| L3-4 one state, two roles | minor | `StatusCommand.java:557`, `ProjectWorkLevel.java:242`, `EpicViewLevel.java:683` |
| L3-5 production overloads kept for tests | minor | `TuiLayout`, `TuiScreenDriver`, `PlanViewLevel`, `StatusCommand` |
| L3-6 formatting damage | minor | `PmConsole.java:242`, `ChoicePrompt.java:751` |
| L3-7 `line()` not stripped for some rows | minor | `ProjectsOverviewLevel`, `ProjectWorkLevel` |
| L3-8 weak tests | minor | `OverviewCommandTest`, `TuiCapabilityIT` |
| L3-9 no `Generators` | minor | the four new or changed test classes |
| L1-5, L1-6, L1-7, L2-5, L3-10, L3-11, L3-12 | info | named lines |

## Metrics and Anomalies

- Tokens: `unknown`. Model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2248`, plugin version `unknown`.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check` (`missing_keys`: `total_tokens`, `plugin_version`; the seventh landing in a row; recorded with the existing Open Defect). `self-review:budget-exhausted` in the steps line. The lane read the spec from the ledger worktree (`spec_source: ledger_worktree`, `spec_differ: true`): the main-checkout copy predates the 2026-12-06 amendment and the ledger copy, not yet landed, was the one implemented, so an emit does not wait for a land. A foreign Maven process of `204-web-epic-name-and-decomposition-project` has been running on the machine since 3 December and held it twice into explicit timeouts. The lane asked the operator two questions in-lane (the dialogue roles; the unmapped step key) and was told "regenerate the executor" once. Rule breaks disclosed: a few shell edits (`sed -i`, a `python3` rewrite, a `grep -c`) early in the run.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `6a86e447` with 13 inline findings (one major), every thread answered and resolved, later rounds rejected three first replies and the re-work landed in `478786e8`. Re-read: `runbook_lane review-gate --pr-number 745 --required-reviewer coderabbit` gives `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, reason `all_handled`, equal to the landing. Sourcery refused on its monthly quota (resumes 21 December 2026). CodeRabbit's major (a `--json` document glyph-substituted) is closed for the one-shot path only (L2-1).
- CI/merge: `ci pr queue-state` reports `pr_state: merged`, `merge_commit_sha 89d3df45…`, merge-group run `47685527092` `completed` with `success`.
- Sonar: the landing reports `sonar_open_new_issues: 0` and a measured 0 on the merge head `11ef6690`, no hotspots. Not re-measured here; the figure is the lane's claim.
- Collisions: none observed with PLAN-137, 204 and 238's four PRs (no shared file named by the leaf).

## Reconciliation Actions

- [x] row `status` → `shipped`; `pr` 745; `landing` `landings/PLAN-240.md`; `plan_marshall_plan_id` `rb-240-cli-roles-applied-and-brand-line`
- [x] epic.md narrative reconciled (STATE, Open Defects)
- [x] inbox message archived, then `archive-plan --plan-id PLAN-240`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile: the majors are reported to the operator at once; nothing is staged without the operator's word. Candidates, one fold each (rule R22): the console `--json` bypass (L2-1) fits PLAN-48 (staged, `--json` output: same files `PmOperator`, `PmConsole`); the three views and the printed trees without a role (L1-1) fit PLAN-50 (staged, the column grid on this row model); the unconverted prompts and the missing per-path `LANG=C` cases (L2-2, L1-2) fit PLAN-63 (staged, verify the CLI presentation) or one small plan. The nine dialogue sources' roles (L1-3) need the segment model at the sanitising layer and fit one small plan on their own.

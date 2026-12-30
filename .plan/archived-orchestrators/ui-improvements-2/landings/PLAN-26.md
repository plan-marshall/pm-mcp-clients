# Landing Analysis: PLAN-26 — Terminal colour rule, degradation, ASCII and German texts

epic: ui-improvements-2
workstream: WS-04
pr: #893 (merge commit `6d27231b`, D1 to D4, 94 files, +3272 −589) and #894 (merge commit `96cf3be9`, D5, 63 files, +1333 −342), both merged 2026-12-19 through the merge queue

> Landing record for one shipped plan, analysed 2026-12-19 on the operator's word ("analyze"), from the lane's own report (`.plan/temp/landing-26-terminal-colour-degradation-german.md`, a lead, corroborated below against git, both PRs and the review gate) and not from an inbox message: the epic inbox held no message from `rb-26-terminal-colour-degradation-german`, so `landing-check` could not run. The lane's `landing-facts` block reads `total_tokens=unknown`, `plugin_version=unknown`, `deliverables_done=4` of 5, `harness=opencode`, `model=deepseek-v4.1-flash/high`; a harness-gap recurrence (Open Defects F, OD 1) and an absent inbox message.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — The colour rule | met by reading, weaker guard than it reads | colour on the leading glyph only, selected row plain inverse, rule faint (`TuiLayout.java:625,648,260`; `Style`; picocli `Ansi.OFF` in `PmOperator`); the machine check `AttributeColourCheckIT` allowlists 11 of 18 capture sets, among them the overview, plan view, help, console, decision, system and cleanup screens, so TE-228 and TE-229 are machine-checked only on onboarding, settings and the dumb/ASCII captures (L2-1). |
| D2 — Degradation | met, one Done-when clause unsatisfiable as written | piped output carries no ESC (`DegradationTest.pipedOutputCarriesNoSgr` can fail); `NO_COLOR`, `dumb`, `dumb-color` and the capability gating of OSC, bell, OSC 9 and OSC 52 read correctly (`TerminalCapability.java:47-55`); the lane's "D2 residue" (capture lines with `TERM=dumb` and `> file`) is true, and the premise cannot be written in the capture format (L1-1). |
| D3 — ASCII fallback and glyphs | met | no byte above 0x7F under `LANG=C`, umlauts transliterated, `▶`, `▸` and `›` distinct (`Glyphs.java:239-247`, `GlyphsTest.documentedFallbacks`); the spec's own clauses conflicted and the lane amended the table (L1-4); the German quotes become `?` (L3-2). |
| D4 — German and message texts | met, three deviations | the named English values are German now; `Finding` stays in a new string (L3-5); the lane accepted a `Landung` residue the spec does not allow (L2-7). |
| D5 — Remaining terminal text and polish findings (#894) | met, yardstick edited | 28 of 28 sampled test methods named in the lane's table exist; two design rows were rewritten to the code the same PR shipped (L2-6). |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, `orchestrator.analyze`, 27 findings and 10 conformance rows), by reading, no build, no test run, no write. The orchestrator re-read nine points at `96cf3be9` before recording them: `TerminalCapability.java:40-55` (exact `dumb`, `dumb-color`), `WorkChatDialogue.java:933`, `Glyphs.java:290-298` (`?` for any other char above 0x7F), `ConsoleNotice.java:298` (`leadingCount` returns 1) and `:318-326` (`landingWhat`), `AttributeColourCheckIT.java:70-98` (no count assertion), `TerminalTitleTest.java:64-72` and `TerminalTitle.java:70` (`terminal.getType()` overrides the map), `operator.de.properties:96`, and the `Traceability.adoc` stat of each PR (only #894 changes it). One figure the leaf gave was corrected: the colour-rule set holds 18 captures, not 20 (11 allowlisted). The other points are the leaf's reading, unverified by the orchestrator.

- **Dispatch:** one read-only leaf — reason: two PRs, 157 files, an escape-sequence and degradation core, and a lane report that itself names a residue.
- **Verdict:** layer 1 (sound, one unsatisfiable Done-when clause and one premise that does not hold); layer 2 (built as specified, guards weaker than they read in five places, a yardstick edited to the code); layer 3 (**no blocker, no major**; ten minor defects by reading, four of them re-read, behaviour not run).

### Layer 1 — Specified

- **L1-1 (minor, checked):** D2's Done-when "capture lines with `TERM=dumb` and `> file`" cannot be written in the capture format: a capture command is an argv list and `PtySession` quotes every element (`PtySession.java:318`), so `>` is a literal argument. The lane's "D2 residue" is true and was unsatisfiable. Correct the spec's Done-when to the form a capture can carry (a piped run in `DegradationTest`), or move it.
- **L1-2 (minor, checked):** TE-259's premise "`timing_conflict` names an undocumented `--drain`" does not hold at main: `--drain` is declared on `stop`, `restart` and `upgrade` (`RuntimeCommand.java:154`); the lane followed the code and rewrote the design table (`25-system.adoc:402-403`).
- **L1-3 (info, not shown by reading):** the spec treats the contrast failures as removed because colour now sits on a glyph; the glyph itself (a yellow `!` or cyan dot on a light xterm) still has the low contrast the spec quotes (1.70:1, 1.98:1) and no check validates luminance.
- **L1-4 (info, checked):** D3 says "`▶` is `>`" and also requires `▶`, `▸`, `›` to differ; the lane resolved it by amending the table (`▶` to `|`, `▸` to `+`, `›` stays `>`).

### Layer 2 — Implemented

- **L2-1 (minor, checked, re-read):** 11 of the 18 colour-rule captures are allowlisted (`colour-rule-allowlist.txt`), so the two majors TE-228 and TE-229 are machine-checked on a minority of screens. `overview-ascii-80x24-en` is the same scenario as the allowlisted `overview-80x24-en` and is not allowlisted, so the overview entries may be stale; the check has no stale-entry detection (not shown by reading).
- **L2-2 (minor, checked, re-read):** `AttributeColourCheckIT` iterates whatever `*.attrs.txt` files exist and asserts only that `failures` is empty; it never asserts that more than zero captures were checked or that every capture of the set produced its pair, so it can pass vacuously.
- **L2-3 (minor, checked):** the colour-rule set is `en` only, has no 200x50 or 120x40 overview and no `NO_COLOR` capture, where the spec's Standing Constraints ask for 80x24, 120x40 and 200x50 in `en` and `de`, plus `NO_COLOR`, ASCII and `TERM=dumb` at 80x24; `NO_COLOR` and `de` are not in the lane's residue list.
- **L2-4 (minor, checked, re-read):** `TerminalTitleTest.writesNoOscOnDumbTerminals` builds a `DumbTerminal` whose type is always `dumb`, and `TerminalTitle.java:70` passes `terminal.getType()`; the `dumb-color` row would pass even if `dumb-color` were unrecognised, so it cannot fail.
- **L2-5 (minor, checked):** TE-247 and TE-259 are "follows the design", and the same PR edited the design to the code (`25-system.adoc:343-346`, `:402-403`); `Plan26PolishTextsTest` then pins the new text. The yardstick moved to fit the code, where the spec says a design question stops the lane.
- **L2-6 (minor, checked):** the lane accepted a "R7 residue" of German `Landung` (`designer.de:83,93,128`, `error.de:82`, `git_sources.de:51`); the spec gives no such allowance and TE-243/TE-250 ask for one term.
- **L2-7 (minor, checked):** `Plan26TextsTest` and `Plan26PolishTextsTest` take hand-written literals as input and carry no `@EnableGeneratorController` (`CLAUDE.md`); the expected catalogue strings are legitimate literals.
- **L2-8 (minor, checked, re-read):** the Traceability rows for the colour rule and degradation (PM-ARCH-11) changed only in #894; #893, which built that behaviour, carries no Traceability change, and is 94 files by `git diff --stat` against the spec's stop of 90 (the lane says 93).
- **L2-9 (info, checked):** files the diff touched that no deliverable names (`RecipeCommand`, `MessageCatalogue.formatIfComplete`, `OperatorContext.activeTerminalType`, `SanitizingPrintWriter`, `OverviewFullScreenApp`, `WorkChatDialogue`, `ConsoleNotice`, `CleanupCommand`, `SystemCommand`, `PlanViewFormatting` made public, `ProjectWorkLevel`, `SystemView`, two message packs, two web test files) all trace to D3 to D5 text items or to the lane's review fixes; none is a rogue change.
- **L2-10 (info, checked):** 28 of 28 sampled test methods the lane names exist at `96cf3be9`; "failed at the start head, passed after" with run ids is not checkable by reading.

### Layer 3 — Correct

- **L3-1 (minor, checked, re-read):** dumb detection is now exact-case: `TerminalCapability.java:47` compares `dumb` and `dumb-color` with `equals`, where `WorkChatDialogue` used `equalsIgnoreCase`. Input `TERM=Dumb` or `DUMB`: SGR, OSC and cursor control are sent to a terminal that declared itself dumb.
- **L3-2 (minor, checked, re-read):** under `LANG=C` every char above 0x7F that is neither in `FALLBACK` nor `TRANSLITERATION` becomes `?` (`Glyphs.java:298`); the German quotes U+201E/U+201C and the English U+201C/U+201D are in the catalogues (`common.de:206`, `start.de:63`, `system.de:118`, `overview.en:60`). Input: a German title with quotes in an ASCII locale; effect: `?name?`.
- **L3-3 (minor, checked, re-read):** `ConsoleNotice.leadingCount` returns `1` when the detail has no leading number (`:298`), so a detail like `items held` reads "1 held for you"; the free detail used to show. A fabricated count.
- **L3-4 (minor, not shown by reading, re-read):** `landingWhat` returns `removal` for `subject_kind == landing` as well as for `what == removal` (`ConsoleNotice.java:322`); whether a plain landing failure carries `subject_kind: landing` on the wire is not established, and if it does every landing failure is announced as "the removal from git failed".
- **L3-5 (minor, checked, re-read):** the new string `operator.console.notice.findings` reads "neues Finding / neue Findings" (`operator.de.properties:96`), against the glossary `Finding = Befund` for new `de` strings; the badge at `:67` has the same word.
- **L3-6 (minor, checked):** the ASCII table merges glyph pairs of the same class as TE-239: `▸`, `✓` and the box corners give `+`, and `▶` (selected-row marker and RUNNING state) gives `|` like `│` and the spinner (`Glyphs.java:243-267`), so a selected row reads as a box edge in ASCII.
- **L3-7 (minor, not shown by reading):** `RowLayout.asciiPiece` sets `glyphEnd` to the length of the converted glyph, and `<>`, `||`, `\->`, `...` are 2 to 3 cells, so a coloured ASCII glyph can exceed the one-cell rule (`AttributeColourCheckIT.java:263` would flag it); reachability from a real screen is not shown.
- **L3-8 (minor, checked):** option columns pad on `String.length()` not display width (`AnswerCommand.java:1343`, `ChoicePrompt.java:690`, `EpicCommand.java:295`); umlauts are one char each, so TE-241/TE-254 are met for the tested inputs.
- **L3-9 (minor, not shown by reading):** `EntryFlow.readDumbLine` (`:445`) appends every char of 32 or more including DEL and the rest of an ESC sequence; harmless under cooked mode, a corrupted answer if JLine runs raw on `TERM=dumb`.
- **L3-10 (info, checked):** prompt badges are painted with the ATTENTION role but carry no leading glyph, so `Style.paint` returns them unchanged and the badge has no colour; the design was edited to match. A silent no-op.
- **L3-11 (info, checked):** `NO_COLOR` (non-empty value only), `dumb`, `dumb-color`, piped output and the OSC gating read correctly; `forProcess` relies on `System.console().isTerminal()`, so a piped stdin with a terminal stdout degrades to no colour.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| JUnit 5 only, no Mockito/Hamcrest/PowerMock | conforms | sampled tests use JUnit 5 only. |
| Input data from `Generators`, `@EnableGeneratorController` | deviates | `Plan26TextsTest` and `Plan26PolishTextsTest` (L2-7); `DegradationTest` conforms. |
| No generic `Exception`/`RuntimeException` in production | conforms | new catches are `NumberFormatException`, `IOException`, `DateTimeParseException`. |
| No `System.out/err` outside a CLI's own output; package-info and Javadoc | conforms | none new in the production diff. |
| Pre-1.0, no shim | deviates | `SystemCommand.formatBytes(long)` (`:415`) stays beside the locale overload with no production caller, and `ReportsLevel.rows(locale)` keeps a `systemDefaultZone` overload. |
| German glossary (Finding = Befund) | deviates | L3-5. |
| Traceability in the same PR, PR-size stop 90 files | deviates | L2-8. |
| Zero Sonar findings, no new dependency, test-first | not shown by reading | no pom in either diff stat; the Sonar read was not repeated by the orchestrator (the Sonar MCP is unavailable in this session); the lane reports `open_issue_count=0` at `2dce9461`, `507612d4`; fail-then-pass logs are not readable. |

## Metrics and Anomalies

- **Review state, re-read 2026-12-19T17:55Z** with `runbook_lane review-gate --pr-number {893,894} --required-reviewer coderabbit`: `unresolved_review_threads` 0, `review_body_findings_total` 0, `merge_allowed` true on both; the lane's numbers hold. `review_body_findings_handled` is 0 of 0 (`all_handled`), and CodeRabbit left 11 threads on #893 and three inline findings on #894 that were resolved before merge (lane progress file; not re-counted here).
- **Sonar:** lane value `sonar_open_new_issues=0`, quality gate passed, 91.7% new coverage on #893 and 97.1% on #894; not re-read by the orchestrator.
- **Tokens:** `total_tokens` unknown (the harness measured none). `model` `deepseek-v4.1-flash/high`.
- **Flaky tests:** `OverviewFullScreenTest.shouldFilterAndClearWithEsc:464` failed twice on a test race the lane fixed in `3567e72b`; a watch already (flaky pm-operator tests).

## Routing and Merge Behaviour

Two PRs, the second retargeted to `main` after #893 merged. Both through the merge queue. `cleanup_owed=false`; the lane worktree `.plan/local/worktrees/26-terminal-colour-degradation-german` still stands at `96cf3be9` on `fix/26-terminal-colour-degradation-german-d5` and its remote branch of #894 was not read as deleted; it is the operator's to remove.

## Reconciliation Actions

- Queue row PLAN-26: `running` to `shipped`; `pr` `893,894`; `landing` `landings/PLAN-26.md`; `plan_marshall_plan_id` `26-terminal-colour-degradation-german` (the sender the lane carries).
- Plan profile `default`: no blocker, no major, no layer-3 defect above minor. Every minor and info stays in this record and is not chased; the layer-3 defects (L3-1 to L3-9) are reported to the operator in the turn that recorded them, and none becomes a spec without the operator's word. L1-1 and L1-2 name specification text; they are corrected in place only if a staged plan still carries the clause (PLAN-27 owns the capture harness and traceability, see `epic.md` Open Defects G9).
- Parallelization consequences: PLAN-26's declared surface was measured against PLAN-30 at 3 shared files (`operator.de/en.properties`, `PmOperator.java`) and the two plans did not run together, so no collision occurred; PLAN-11's German catalogue overlap (8 files) is now sequenced, PLAN-21 and PLAN-25 lose their edge on PLAN-26.

# PLAN-240: The CLI applies the colour roles through a styled-segment row model, and the full-screen headers carry the brand line

epic: ui-improvements
workstream: WS-05

> Staged plan spec, runbook lane: **PLAN-44b**, the second half of the split the operator approved on 2026-12-03 (handle-open walk, design choice 1 of 5: "44b after PLAN-213 has merged, and before PLAN-50"). PLAN-44 shipped its first half as #733 `0a8609d4` (`landings/PLAN-44.md`): `Style`, `Glyphs`, the raw-escape guard and the literal migration. Staged 2026-12-05 by the `analyze` verb when that landing was reconciled, from deliverables 5 and 6 of the PLAN-44 spec, the styled-segment row model its notes require, and the DS-4 decisions. Grounded at `main` `0a8609d4`. The orchestrator EMITS the command below; it never launches the plan inline, and a re-ground and an Emit note come at emit.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief. The archived `plans/archive/PLAN-44-cli-colour-roles-and-brand.md` is the audit record of the first half, not an input.

## Objective

`Style` (five roles and two weights on the 16 ANSI colours) exists and has no consumer, and a screen row is one plain string, so a cell cannot be coloured and a selected row inverts as a whole line. This plan gives the row a styled-segment model, applies the roles in the overview, the plan view, the epic view, the projects explorer, the reports and system views, the printed trees and the dialogues, and adds the product name to every full-screen header. The greeting `✓ Runtime running (pm-mcpd <version>)` stays as shipped (DS-4 decision 4). The row model is the one PLAN-50's column grid is built on, so it is designed with `RowLayout` in mind and PLAN-50 follows this plan.

## Deliverables

1. **A styled-segment row model.** `TuiRow` (`pm-operator/src/main/java/de/planmarshall/operator/tui/TuiRow.java`, today `record TuiRow(String id, String line, @Nullable String details, boolean needsOperator, boolean openable)`) carries its first line as an ordered list of segments, each a text and an optional `Style.Role`, and the layout pads, truncates, converts to ASCII (`TuiLayout.text()`) and inverts a selected row by segment, never by raw string. The unstyled constructors `TuiRow.leaf` and `TuiRow.openable` stay as the plain-text entry points, so a caller that has no role is unchanged; pre-1.0, no other compatibility shim. The details line stays one plain string unless the roles of deliverable 2 need it. The model is stated in the plan's first progress record (the segment type, where its width is counted, how a segment is cut at the right edge, how the selection inverts across segments) and in `doc/design/terminal-client/` where the design names rows. Done-when: `TuiLayoutTest` cases fail at `0a8609d4` and pass after the change, for a row of two or more segments (padding to the cell width counts the visible text and never the escape sequence; truncation cuts the visible text and keeps the segment order; the ASCII suffix `...` fits; a selected row is inverted across all its segments and a deselected one is not); the unstyled rows render byte-for-byte as before (holds at `0a8609d4` for every row `TuiLayoutTest` and the screen captures already pin).
   - Skills: pm-dev-java:java-core, pm-dev-java:java-lombok, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: implementer
2. **The roles are applied.** The overview, the plan view, the epic view, the projects explorer, the reports and system views, the printed trees and the dialogues colour what the design names: `✓` done (green), `✗` failed (red), `!` attention (yellow), a running state (cyan), a header and the step line and the prompt question bold, details dim; a role never reaches a background colour except the selection. A level sets a role through the segment model of deliverable 1; no level writes an escape sequence (the guard of PLAN-44a stays green). Colour is off without a TTY, with `NO_COLOR` non-empty and with `TERM=dumb` (`Style.forEnvironment`); the expected screens are updated. Done-when: `TuiCapabilityIT` in the scenario `running-work` finds `!` cells yellow, `✓` green, `failed` red, a header bold and details dim; with `NO_COLOR=1` no colour attribute is written and with `TERM=dumb` no attribute at all (the cases fail at `0a8609d4`: `Style` has no consumer); a terminal check records before and after captures at 120 × 30 and 80 × 24 in `en_US.UTF-8` and `de_DE.UTF-8` for the overview, the plan view, the epic, the reports, the system view and a printed tree, with the attribute files read.
   - Skills: pm-dev-java:junit-integration, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-core
   - Persona: integration-tester
3. **The full-screen headers carry the brand line.** Every full-screen header reads `plan-marshall  Running work · … ● connected` (the product name, the view's own title and the connection mark); the console greeting is NOT changed (DS-4 decision 4: the brand line goes in the full-screen headers only, `15-overview.adoc:54`). The line passes through `Glyphs`, so under `LANG=C` it is ASCII. Done-when: `TuiCapabilityIT` and the console transcript show the brand line in the header of each full-screen view and show the greeting unchanged (the header cases fail at `0a8609d4`: no header carries the product name; the greeting case holds at `0a8609d4`); under `LANG=C` the header carries no byte above `0x7F`.
   - Skills: pm-dev-java:junit-integration, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:java-core
   - Persona: integration-tester

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). Beside the lane's build gate, `./mvnw -pl pm-operator verify -Pintegration-tests` passes at the head, and `./mvnw verify -Ppre-commit` is run as written, every rewrite reviewed and committed; name its log in the landing report (the build server's `quality-gate` runs plain `./mvnw verify`, Open Defect PLAN-198 L3-1).
- **No new dependency or plugin.** Java 25, Lombok, records; no generic `Exception`/`RuntimeException`; JUnit 5 only, no Mockito; input from `Generators` with `@EnableGeneratorController`, the expected value of a contract stays literal; a log call at INFO or above goes through the module's `LogMessages`; `@NullMarked`. The conventions the PLAN-44 landing recorded as deviations (one-method-many-asserts instead of `@ParameterizedTest`, hand-written literal input, the import order the gate rewrites) are not repeated in the new tests.
- **Every new operator text goes through `MessageCatalogue`** into `operator.en.properties` and `operator.de.properties`.
- **Terminal check** of the rendered output through the screen capture harness (`ScreenCaptureIT`, command line in `doc/design/terminal-client/27-tui-testing.adoc`): write the plan's captures to `pm-operator/src/test/resources/screen-captures/{plan}.txt`, run the set BEFORE the change and copy `pm-operator/target/screens/{plan}/` to `.plan/temp/terminal/{plan}/before/`, then AFTER to `.../after/`. Read every `.txt` and `.attrs.txt` with the file tools and compare it with the deliverable; a capture is never replaced by the unit test.
- **The ASCII path is not widened here.** The PLAN-44a landing recorded two majors that are NOT part of this plan unless the operator says so (`landings/PLAN-44.md` L2-1: the ASCII fallback reaches the full-screen app only; L2-2: `NodeState`'s glyph table was not absorbed and `·` maps to `-` against `.` in `NodeState`). The new header and the new segments go through `Glyphs` and `TuiLayout.text()` like everything on the full-screen path, and a screen this plan adds to a printed path states in the progress record whether it converts under `LANG=C`.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`); no `NOSONAR`; a dismissal only on the operator's selection.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and Sonar are green. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history (the PLAN-44 landing could not show it). Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** whichever merges second merges `main` and keeps both changes; never touch another plan's branch.

## Claim Labels

- OBSERVED: `TuiRow` is `record TuiRow(String id, String line, @Nullable String details, boolean needsOperator, boolean openable)` with the factories `leaf` and `openable`, and `new TuiRow(` is called in nine places of `EpicViewLevel`, seven of `ProjectWorkLevel`, four of `ProjectsOverviewLevel`, two each of `EndedWorkLevel`, `ProjectsExplorerLevel` and `SystemLevel`, one each of `PlanViewLevel` and `ReportsLevel` — read at `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiRow.java` and by `git grep -c "new TuiRow("` at `0a8609d4`.
- OBSERVED: a selected row is inverted as a whole line: `TuiLayout.java:434-436` builds `text(cursor(selected) + row.line())` and branches on `selected` — read at `0a8609d4`. The old anchors `:389,440` moved with PLAN-44a.
- OBSERVED: `Style` has no production consumer (`Style.java:75` is the only construction site) and `Style.Role` names ATTENTION 33, RUNNING 36, DONE 32, DANGER 31 as colours and MUTED 2, PLACE 1, SELECTION 7 as weights — read at `0a8609d4` (`landings/PLAN-44.md` L2-3, L3-4).
- OBSERVED: the ASCII conversion sits in `TuiLayout.text()` (`TuiLayout.java:88`, `ascii ? Glyphs.ascii(value) : value`) and is reached only from `OverviewFullScreenApp.java:327` — read at `0a8609d4`; the segment model keeps its text going through that method.
- OBSERVED: the greeting is `operator.entry.runtime_running` (`operator.en.properties:136`) and DS-4 decision 4 keeps it; the brand line goes in the full-screen headers only — the Emit note of PLAN-44 of 2026-12-05 and `doc/design/terminal-client/15-overview.adoc:54` as fixed by #733.
- HYPOTHESIS: a segment list on `TuiRow` can replace the `line` string without touching the 28 construction sites beyond those that need a role, because `leaf` and `openable` stay — confirm or refute at `TuiRow.java` and the call sites above (verify-at-outline). If the record's accessor `line()` is read by a filter (`searchable()`), keep it returning the visible text.
- HYPOTHESIS: the details line needs no role of its own beyond MUTED for the whole line — confirm or refute against `doc/design/terminal-client/15-overview.adoc` and `03-dialogues.adoc:282-315` (verify-at-outline).
- HYPOTHESIS: PLAN-50's `RowLayout` can be built on this model without a second row type — confirm or refute at the PLAN-50 spec's `RowLayout` section (verify-at-outline); a refutation is reported to the operator before the model is fixed.
- Verify-first clause: re-ground the whole Expected Surface and every anchor above at `main` at emit (a read-only leaf); the surface is wide (about 35 files across six view packages, the printed commands and the dialogues) and the claim "the surface is understated" held for PLAN-44 twice. A refuted claim loops back to re-scope the deliverable it feeds.

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiRow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreen.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Style.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/projects/`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/reports/`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TuiCapabilityIT.java`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc` [append]

## Dependencies and Sequencing

- Depends on: PLAN-44
- Overlaps with: PLAN-48 (staged, `--json` output) shares eleven files with PLAN-44's surface and, by the same token, with this plan's; PLAN-140 (staged, CLI chat places) shares eight; the cross-check at emit decides. PLAN-50 (the column grid) and PLAN-63 (verify the CLI presentation) FOLLOW this plan.
- Adjacent to: `NodeState` in `pm-api` and the ASCII fallback of the printed paths (the two majors of `landings/PLAN-44.md`, not taken here unless the operator folds them in); `AnsiScreen` keeps each cell's attributes since PLAN-02 and stays untouched; the console greeting stays as shipped.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-240-cli-roles-applied-and-brand-line.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

# PLAN-21: The overview as agreed, and the plan view's information

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-4 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-004`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 6 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): findings cut from 43 to 21 (TE-61, TE-72, TE-73, TE-74 and TE-76 move to the new staged plan PLAN-29; 17 unassigned minors stay in the assessment and the landing record (standing leftover rule)); `Space` is the only fold toggle and `Enter`/`→` on a group row only unfold (design `15-overview.adoc` amended); the paused glyph becomes `‖` with a layout test (TE-81), minimum terminal height 20 rows and one capture below 24 rows; at 80 columns the title and the kind are cut, never the command; the colour allowlist clause is a Standing Constraint; PLAN-19 is a direct dependency; the web hold-kind rename is a precondition; the German rule set of PLAN-11 is cited; the Traceability rows are this plan's own.

## Objective

**Findings (21):** TE-58 (major), TE-59 (major), TE-60 (major), TE-62 (major), TE-63 (major), TE-64 (major), TE-65 (major), TE-66 (major), TE-67 (major), TE-68 (major), TE-227 (major, moved here from PLAN-26); minor and polish: TE-81, TE-90, TE-91, TE-92, TE-93, TE-94, TE-95, TE-96, TE-97, TE-99.

**Out of scope, moved to PLAN-29 (fifth grill run, 2026-12-15).** TE-61 (major), TE-72, TE-73, TE-74 and TE-76 are the row-level findings of the overview and the printed lists; they ship as the staged plan `PLAN-29-terminal-overview-rows-minors.md` (one shippable unit, follows this plan), so this plan stays within the deliverable cap and its PR size.

**Out of scope, stays in the assessment and the landing record (fifth grill run, 2026-12-15).** The unassigned minor and polish findings TE-69, TE-70, TE-71, TE-75, TE-77, TE-78, TE-79, TE-80, TE-82, TE-83, TE-84, TE-85, TE-86, TE-87, TE-88, TE-89 and TE-98 are not built by this plan (TE-81 stays here, Deliverable 1); the standing leftover rule applies: the orchestrator files a leftover only for one that is a major, a false claim or a cannot-fail test (checked at landing), the rest stay in the landing record, and the landing report does not list them as `no longer holds`.

**What a person sees.** The overview is titled _Running work_ but shows no running work; its first screen is the needs list, where the command to type is the part that is cut (15 of 17 rows at 80, 7 of 18 at 120) while the title pads. A waiting plan never says what it waits for; a held plan reads `running`. The printed `needs` rows are 89–120 cells and wrap at 80; the printed epic counts `needs you: 3` and names none. On `TERM=dumb` the scrollback tree names 2 of 18 needs.

**The agreed design.** The agreed design, sections _The Full-Screen Frame_ and _The Overview_ (decisions 2, 3, 11, 12, 14, 15): four bands (Needs you, Runs now, Waits, Ended today); below 120 the needs fold into four group rows (Decide, Review, Unblock, This machine) that unfold in place; from 120 numbered rows; `Enter` runs the row's act, `o` opens the object, `Space` folds and unfolds a need group, `Esc` is always back and never folds, and on the overview, which has no level above it, `Esc` does nothing and `q` leaves; **`Space` is the only fold toggle, and `Enter` and `→` on a group row only unfold it, never fold it** (decided, 2026-12-15; this plan amends `15-overview.adoc` to say so, and PLAN-22 amends `16-plan-view.adoc`); the top row with the breadcrumb cut from the left and `!18 ▶3 ⏸2`, no live indicator, `✗ reconnecting` only while lost; the act verbs and the texts of _Texts_. Colour per TC-9.

**Corrections of the assessment's own review (inbox `claude-terminal-review-012`, the review of PR #847).** The need groups hold the 13 values of `NeedsOperatorKind` (`pm-api/.../overview/NeedsOperatorKind.java`: decision, waiver, waits_for_you, stalled, condition, integrity_pause, held, landing_failed, findings, setup, credential, cleanup_due, other); `completion_review` and `overdue` are not kinds of the contract and are not in the groups or the act table; this plan ships _Unblock_ without `overdue`; PLAN-23 Deliverable 6 adds `overdue` to the contract and to _Unblock_ (verb _Check_ / _Nachsehen_) unconditionally, because the specification (`plan-marshall-documentation/doc/specification/runtime-model/01-processes-and-transport.adoc:381`) is the authority for the hold kinds, and renames `integrity_pause` to `integrity_hold` there without a shim (TE-131). This plan names every kind through the constants of `NeedsOperatorKind` (the grouping test iterates `NeedsOperatorKind.values()`), never through a literal string, so the rename passes through the grouping without a change here. Shared root R4 (assessment, section _Shared Roots_): "the shared contract (`NeedsOperatorKind`, `HoldKind`, the mock) uses `integrity_pause` and has no `overdue`, against the specification's `integrity_hold` and `overdue`." Shared root R6: "the plan view's header and plan line do not carry the need or the hold (`operator.plan.header.holds` unused)." What `Enter` runs on a need is the command `OverviewFormatting.needsItemCommand` already derives (`04-console.adoc#pushed`), with its fallbacks for an item that names no plan, no epic or no link; the act table of the document states it per kind, and Deliverable 2's key tests assert that command. **A band longer than the screen (decided).** Each band gets a row budget: its share of the screen height, at least 3 rows; the lane defines the "share of screen height" rule and shows the arithmetic at 80×24 in a capture, and if four bands plus the needs do not fit, the needs group folds to one row and the bands keep three rows each. The band's heading and count always stay visible. The overflow is one `N more` row; `Enter` on the `N more` row opens that band as a full-screen list level, and `Esc` returns to the overview. Within a band the order stays needs-first.

## Deliverables

1. **The bands and the groups**
   - What: The bands and the groups. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built. The band longer than the screen is built as decided in the Objective: the row budget, the `N more` row, the full-screen list level. **Row cut at 80 columns (default):** at 80 columns the title and the kind are cut, never the command, and the title keeps a minimum width (the lane states the number in `15-overview.adoc`); the rule holds for the printed forms of Deliverable 5. **The paused glyph (TE-81, decided 2026-12-15):** the glyph of the paused, pausing and held states becomes `‖` (`Glyphs.PAUSED`, one cell in every terminal, no width table; `OverviewFormatting.stateGlyph` maps to it and `Glyphs.PAUSED_BARS` is removed); `15-overview.adoc` is amended (its mock at `:129` draws `⏸`, its table at `:77` already says `‖ paused`), and a layout test asserts that a row with a paused plan aligns with the rows around it. **Minimum height:** the view needs 20 rows; below it the existing "terminal too small" text is shown (`15-overview.adoc` is amended to state the 20 rows beside the 60-column minimum at `:481`), and one capture below 24 rows (for example 80×20) shows it and the rows at the least height that still draws.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: capture lines of the overview at 80/120/200 `en`/`de` show the four bands on one screen at 80 with the needs folded, a group unfolded and folded again by `Space`; an overview test asserts the grouping of every `NeedsOperatorKind`; with a band holding more rows than its budget (twenty running plans, captured at 80×24, 120×40 and 200×50) the capture lines show the band's heading and count, its rows within the budget (at least 3) and one `N more` row, a capture at 80×24 shows the arithmetic of the row budget (with the needs group folded to one row and three rows per band when four bands plus the needs do not fit), and a key test asserts that `Enter` on the `N more` row opens that band as a full-screen list level and `Esc` returns to the overview; a layout test asserts that at 80 columns the command of every need row stays whole with the longest German kind and a long plan id, and that the title keeps its minimum width (TE-58, TE-59, TE-81, TE-95, TE-96) (evidence order: `test-first`).
2. **Enter acts, o opens**
   - What: Enter acts, o opens. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a key test per act of the table _The acts of a need_ asserts what `Enter` runs; `o` opens the object; `1`–`9` act from 120; `Space` is the only key that folds a need group (it unfolds a folded one and folds an unfolded one), `Enter` and `→` on a group row only unfold it and never fold an unfolded one, and `Esc` never folds one; this plan owns `Esc` and `q` on the overview (on the overview `Esc` does nothing and `q` leaves; PLAN-22 owns `←`, `h` and the keys of every other level); `Enter` on a need runs the act and returns to the overview when the act ends (PLAN-24 adds the origin line only); `15-overview.adoc` is amended for the fold rule and for the row `projects`, `Esc` on the `plans` root of its _Levels, Roots, and Returning_ table, which today sends `Esc` from the `plans` root to the projects root; `Enter` on the setup row of a project level opens the setup (TE-60, owned here only) (evidence order: `test-first`).
3. **The top row**
   - What: The top row. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a layout test asserts the breadcrumb cut from the left by segments, the counts only when they fit, nothing while connected and `✗ reconnecting` while lost (TE-90); `operator.overview.connected` removed (evidence order: `test-first`).
4. **The plan view's information**
   - What: The plan view's information. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the plan line names what a waiting plan waits for and a held plan's hold (shared root R6: TE-64, TE-65, TE-99), the selection on the current phase (TE-91), the activity's columns (TE-97) (evidence order: `test-first`).
5. **The printed forms**
   - What: The printed forms. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built. `--all` is added to `NeedsCommand` (the agreed `more_numbered` text names it; no such option exists today) and the printed list shows every need with it; a test asserts it. The printed `needs` page prints each line's number as reserved width and keeps its 80-column test; "the last list" is the most recent printed `needs` page of the console session, and PLAN-23 makes `answer <n>` act on its line `n`. This deliverable also owns the text form of the scrollback needs list (moved here from PLAN-26): the text form names every need, and PLAN-21 is the only owner of TE-62 (the printed form) and of TE-227.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: `needs`, `status` and the printed epic fit 80 columns without wrapping and name every item with its command (TE-62, TE-63, TE-66, TE-92, TE-93), capture lines at 80×24, 120×40 and 200×50; the scrollback tree lists every need with its command (TE-227); this plan owns the text form of the scrollback needs list, built on its own needs data (Deliverables 1 and 2), so that no other plan adds a text form of its own (evidence order: `test-first`).
6. **The explorer and the empty states**
   - What: The explorer and the empty states. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: in the explorer, `ready` agrees with the overview and every empty state names its act (TE-67, TE-68, TE-94) (evidence order: `test-first`).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **The landing report carries a TE table:** every finding of this plan with its test name or its "no longer holds" record. A finding without one blocks the merge.
- **The colour allowlist (every deliverable).** Each deliverable removes the `colour-rule-allowlist.txt` entries of the screens it fixes (overview, plan view, epic view, the explorer) in its own commit, and the colour check (`AttributeColourCheckIT`) is green with those entries gone.
- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text labelled); this plan cites it and does not repeat it.
- **Traceability.** This plan updates its own rows of `doc/Traceability.adoc` (the `traced-implementation` skill requires it); PLAN-27 re-reads them at its head.
- **Either/or items do not stop the lane.** An item left either/or to the lane, or "reported, not decided", takes the stated default; the lane records the choice in the landing report and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). Stopping stays for design questions that change behaviour.
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20210`, app `20211` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
- OBSERVED (read at `65b6a045`): `NeedsOperatorKind` has 13 values (`NeedsOperatorKind.java:21-39`). The assessment's TE-72 (now in PLAN-29) and TE-227 say "18 kinds": 18 is the number of need ROWS in the capture, not of kinds; read "13 kinds" wherever they say it
- OBSERVED (read at `65b6a045`): `NeedsCommand` has `--json` (`:46`) and `--page` (`:50`) and no `--all`; the agreed `operator.needs.more_numbered` text (`{count} more: needs --all · answer <n> acts on line n`) names an option that does not exist: Deliverable 5 adds `--all` to `NeedsCommand`, with its option description in the catalogue, and the assessment's "What Is New" omits it
- OBSERVED (the assessment, TE-81, decided 2026-12-15): TE-81 files `⏸` (U+23F8) as width-ambiguous; `OverviewFormatting.java:298` maps PAUSED/PAUSING/HELD to `Glyphs.PAUSED_BARS` (`⏸`, `Glyphs.java:85`), `Glyphs.PAUSED` is `‖` (`Glyphs.java:83`), and `15-overview.adoc:77` already names `‖ paused`. The decision: the paused glyph is `‖`, one cell, with no width table; Deliverable 1 amends the design and tests the row alignment
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.

## Expected Surface

- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`
- HYPOTHESIS: the code that builds the scrollback needs list (TE-227, Deliverable 5): the lane names the file at outline and adds it here
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/projects.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreen.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-19, PLAN-20, PLAN-26
- Precondition (not a plan): the web hold-kind rename (run directly, skip-bot-review) lands before this plan; it renames the web app's hold kinds to the specification's (`integrity_hold`, `waiver_request`, `operator_wait`, and adds `overdue` and `bundle_drift`) and is part of no plan. This plan ships _Unblock_ with the renamed kind through the constants of `NeedsOperatorKind` (see the Objective).
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- PLAN-26 builds the colour rule (colour on a glyph only, no faint text) in the same drawing code (`TuiLayout`, `OperatorStyle`, `Style`); cluster TC-4: "After TC-9's colour rule or with it". The terminal run order is PLAN-18 alone first, then PLAN-19, PLAN-20, PLAN-11 (web), PLAN-26, PLAN-21, then PLAN-22 and PLAN-23, then PLAN-24 and PLAN-25, and PLAN-27 last; with PLAN-26 before it, this plan draws the bands in the final rule. PLAN-26 creates `colour-rule-allowlist.txt` and fixes the entries no later plan rebuilds; this plan removes the entries of the screens it fixes (Standing Constraints).
- PLAN-7 Deliverable 3 (the running count in the overview, `ProjectWorkLevel`, `StatusCommand`) touches the same lines as TE-59: PLAN-7 lands first (advisory, when staged together; no edge) and this plan re-reads its merge before Deliverable 1 (decided 2026-12-15; cluster TC-4 had left the order open).
- Cluster order: After TC-9's colour rule (PLAN-26 first). TE-59 relates to PLAN-7 D3 (the running count): PLAN-7 first (advisory, when staged together; no edge). The needs' acts and groups are shared with TC-6: this plan builds them; PLAN-23 numbers them and adds `overdue` to Unblock (TE-131). PLAN-29 (the five findings moved out of this plan) runs after this plan.
- PLAN-19 and PLAN-20 run before this plan: PLAN-20 shares `StatusCommand` and the message catalogues with it, PLAN-19 the message catalogues; PLAN-26 follows both, so the chain is PLAN-19, PLAN-20, PLAN-11 (web), PLAN-26, then this plan.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-3 (2 message catalogue(s)), PLAN-6 (1 document(s)), PLAN-7 (2 code file(s): `StatusCommand.java`, `ProjectWorkLevel.java`), PLAN-11 (4 message catalogue(s)), PLAN-13 (2 message catalogue(s)), PLAN-18 (1 code file(s): `EpicCommand.java`), PLAN-19 (2 message catalogue(s)), PLAN-20 (1 code file(s): `StatusCommand.java`; 2 message catalogue(s)), PLAN-22 (6 code file(s): `OverviewFullScreenApp.java`, `PlanViewLevel.java`, `WorkerActivityLevel.java`, `TuiKeyRegistry.java`, `TuiLayout.java`, `TuiViewStack.java`; 2 message catalogue(s); 1 document(s)), PLAN-23 (2 code file(s): `NeedsCommand.java`, `RefusalRenderer.java`; 2 message catalogue(s)), PLAN-24 (1 code file(s): `PlanCommand.java`; 2 message catalogue(s)), PLAN-25 (3 code file(s): `PlanCommand.java`, `StatusCommand.java`, `OverviewFullScreenApp.java`; 2 message catalogue(s)), PLAN-26 (8 code file(s): `PlanCommand.java`, `StatusCommand.java`, `EpicViewFormatting.java`, `OverviewFormatting.java`, `PlanViewFormatting.java`, `Glyphs.java`, `RowLayout.java`, `TuiLayout.java`; 6 message catalogue(s)), PLAN-27 (1 code file(s): `TuiKeyRegistry.java`). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-21-terminal-overview-and-plan-view.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

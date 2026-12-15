# PLAN-29: The overview's rows: refusals in view, short kinds, German columns, the selection marker, scroll directions

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-15 in the fifth grill run on the plans (working name PLAN-21b; the orchestrator assigned the id PLAN-29, because `PLAN-21b` is not a plan id of the grammar), split off PLAN-21 (finding cluster TC-4 of PLAN-17's terminal assessment, `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`, inbox message `claude-terminal-review-004`): the five findings TE-61, TE-72, TE-73, TE-74 and TE-76 moved out of PLAN-21 so that plan stays within its deliverable cap and its PR size. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build: the five findings are quoted below with their evidence. **It adds no dependency beyond PLAN-21.** 5 deliverables, every one test-first. The plan has the id PLAN-29 (`queue/PLAN-29.json`); its ports are `20290`/`20291` by the `20000 + 10 × NN` rule.
>
> Sixth pass (2026-12-15): the overlap list names the interaction of Deliverable 1's fixed status row with PLAN-22's footer strings and `TuiLayout.java`.

## Objective

**Findings (5):** TE-61 (major); minor: TE-72, TE-73, TE-74, TE-76.

**The five findings, as the assessment states them (section _Findings_, columns: TE, area, severity, kind, state, size, colour, language, capture, design line, finding, cluster).**

- **TE-61** (area 3, major, kind `status`, state `code`, size all, colour all, language all, capture `—`, design line: plain reading): "Refusals, disabled reasons and dropped-mnemonic notes in the full-screen views are appended as the last body row, so on a list longer than the screen they fall below the viewport and are only counted in `N more`." _Evidence:_ CODE `PO/overview/OverviewFullScreenApp.java:1018-1030`; `PO/tui/TuiLayout.java:703-729`. Cluster TC-4.
- **TE-72** (area 3, minor, kind `text`, state S13, sizes 120 and 200, colour all, languages `en` and `de`, capture `w-S13/S13-200-de.txt`; `w-S13/S13-120-en.txt`, design lines `doc/design/terminal-client/15-overview.adoc:92` and `:159`): "The 12-cell need cell draws the long need words, so it cuts 5 of 18 kinds in English and 14 of 18 in German even at 200 columns (`new findi…`, `Integritä…`), although short catalogue words exist; `shortNeedsItemKind` uses the short key only for `landing_failed`." _Evidence:_ OBSERVED `w-S13/S13-200-de.txt` rows 4-21; CODE `PO/overview/OverviewFormatting.java` (`shortNeedsItemKind`). Cluster TC-4. (The "18" is the number of need ROWS in the capture; the contract has 13 kinds, see PLAN-21's Claim Labels.)
- **TE-73** (area 3, minor, kind `visual`, states S49 and S50, sizes 80 and 120, colour all, language `de`, captures `w-S50/S50-120-de.txt`; `w-S49/S49-120-de.txt`, design line: plain reading): "In the printed `needs` and `status` the German kind labels overflow their fixed columns (`Landen fehlgeschlagen`, `braucht eine Korrektur`, `! Entscheidung Plan`) and shift every later column." _Evidence:_ OBSERVED `w-S50/S50-120-de.txt`, `w-S49/S49-120-de.txt`. Cluster TC-4.
- **TE-74** (area 3, minor, kind `visual`, state S20, size all, colour all, language all, capture `w-S20/S20-120-en.txt`, design line: plain reading): "The selected running row reads `▶ ▶ running`: the selection marker and the running glyph are the same character (in ASCII both become `>`)." _Evidence:_ OBSERVED `w-S20/S20-120-en.txt` rows 13-15. Cluster TC-4.
- **TE-76** (area 3, minor, kind `information`, state S13, sizes 80 and 60, colour all, language all, capture `w-S13/S13-80-en.txt`, design line `doc/design/terminal-client/15-overview.adoc:41`): "The scroll indicators have no direction: both edges read `4 more`." _Evidence:_ OBSERVED `w-S13/S13-80-en.txt` row 22; CODE `MSG/overview.en.properties:120-121` (`operator.overview.more_above={count} more`, `operator.overview.more_below={count} more`). Cluster TC-4.

**What a person sees.** A refusal, a disabled reason or a dropped-mnemonic note is the last row of the body, so on a list longer than the screen it is below the viewport and the person never reads why a key did nothing. The need cell cuts the kind word of most rows (`new findi…`, `Integritä…`). The German printed `needs` and `status` push their later columns right when a kind label is long. A selected running row shows the same glyph twice. Both scroll edges say `4 more`, so the person cannot tell which way the rest lies.

**The agreed design.** The agreed design, sections _The Full-Screen Frame_ and _The Overview_ (decisions 2, 3, 11, 12, 14, 15): the frame is a top row, the body, a footer; a refusal is shown, never swallowed; the kind words are the short closed words of the catalogue; columns of the printed forms align. Colour per TC-9 (PLAN-26 built the rule first).

**What PLAN-21 already built that this plan uses.** The bands, the groups, the row budget and the `N more` row of PLAN-21 Deliverable 1; the paused glyph `‖` (one cell); the printed forms that fit 80 columns and keep the command whole (PLAN-21 Deliverable 5, the rule "cut the title and the kind, never the command"). This plan re-reads PLAN-21's merge before its first deliverable and builds on its row layout; a finding that PLAN-21 already removed is recorded as `no longer holds` with the commit.

## Deliverables

1. **Refusals stay in view**
   - What: Refusals stay in view. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built. The refusal, the disabled reason and the dropped-mnemonic note are drawn in a status row that belongs to the frame (a fixed row above the footer, or the last row of the body area that the list never scrolls under), not appended to the list rows; the lane states the choice in `15-overview.adoc` and takes the least change to `OverviewFullScreenApp.buildScreen` and `TuiLayout`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a layout test with a list longer than the body shows a refusal row in the viewport at 80×24, 120×40 and 200×50 whatever the selection and the scroll position, and the note is cleared by the next key as before; a capture at 80×24 with twenty running plans and a refused key shows it (TE-61) (evidence order: `test-first`).
2. **The short kind word in the need cell**
   - What: The short kind word in the need cell. Same read-first clause as Deliverable 1. `shortNeedsItemKind` returns the catalogue's short word for every value of `NeedsOperatorKind.values()` (13 at the head of this spec, 14 once PLAN-23 adds overdue) (iterate `NeedsOperatorKind.values()`, never a literal string, so the hold-kind rename of PLAN-23 passes through), in `en` and `de`; where a short key is missing the lane adds it to the catalogue under the German rule set of PLAN-11 Standing Constraints (du-imperative where a sentence, the glossary applied, no English noun inside a German sentence).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a parameterised test over every `NeedsOperatorKind` and both languages asserts the short word is at most 12 cells (the width of the need cell) and not cut; capture lines at 120×40 and 200×50 in `en` and `de` show no `…` in the need cell (TE-72) (evidence order: `test-first`).
3. **German columns in the printed forms**
   - What: German columns in the printed forms. Same read-first clause as Deliverable 1. The printed `needs` and `status` size each column from the widest label of the rows printed (by display cells), or use the short word of Deliverable 2, so a long German label never moves a later column; the command stays whole by the rule of PLAN-21 Deliverable 5.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a layout test prints `needs` and `status` in `de` with the three labels of the finding (`Landen fehlgeschlagen`, `braucht eine Korrektur`, `! Entscheidung Plan`) and asserts that every row has the same cell offset for every later column, at 80 and 120 columns; captures at 80×24 and 120×40 in `de` (TE-73) (evidence order: `test-first`).
4. **The selection marker is not the running glyph**
   - What: The selection marker is not the running glyph. Same read-first clause as Deliverable 1. The selection marker gets a character that no state glyph uses (the lane picks it from `Glyphs` and states it in `15-overview.adoc`, with its ASCII form under the design's "Glyphs and Their Fallbacks"; the selection stays carried by more than colour), and the paused glyph stays PLAN-21's `‖`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a test over every state glyph (`Glyphs`) asserts that none equals the selection marker in the Unicode and in the ASCII form, and a capture of a selected running row at 120×40 and with ASCII reads two different characters (TE-74) (evidence order: `test-first`).
5. **Scroll indicators with a direction**
   - What: Scroll indicators with a direction. Same read-first clause as Deliverable 1. `operator.overview.more_above` and `operator.overview.more_below` carry the direction in the text and, below the width that fits it, in an arrow glyph with its ASCII fallback from the design's "Glyphs and Their Fallbacks" (`en` and `de`; the German under the rule set of PLAN-11).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a layout test with a list scrolled to the middle asserts that the top and the bottom edge read differently and that each states its count; captures at 80×24 and at 60 columns (TE-76) (evidence order: `test-first`).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **The landing report carries a TE table:** every finding of this plan (TE-61, TE-72, TE-73, TE-74, TE-76) with its test name or its "no longer holds" record. A finding without one blocks the merge.
- **The colour allowlist (every deliverable).** Each deliverable removes the `colour-rule-allowlist.txt` entries of the screens it fixes in its own commit, and the colour check (`AttributeColourCheckIT`) is green with those entries gone.
- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text labelled); this plan cites it and does not repeat it.
- **Traceability.** This plan updates its own rows of `doc/Traceability.adoc` if it changes what a row says (the `traced-implementation` skill requires it); PLAN-27 re-reads them at its head.
- **Either/or items do not stop the lane.** An item left either/or to the lane takes the stated default; the lane records the choice in the landing report and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). Stopping stays for design questions that change behaviour.
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20290`, app `20291` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair; this plan has the id PLAN-29 (`queue/PLAN-29.json`), so its pair is `20290`/`20291` by that rule); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: terminal-assessment-2026-12.adoc exists at HEAD (merged in PR #847 as 5d42fb7c); commits 65b6a045 and 5391324c exist; adoc:22 walked at 65b6a045, written on 5391324c; adoc:46-48 captures stay on the operator's machine
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment adoc:263,301 give 245 design sections; adoc:652,678 give 293 findings (1/62/184/46); the 'about 22 of 25 re-read held' figure is not checkable by reading
- OBSERVED (read at `ca03f751`): `OverviewFullScreenApp.buildScreen` appends the status message as a `TuiRow.leaf(STATUS_ROW_ID, ...)` to the visible rows (`OverviewFullScreenApp.java` around `:1018-1031`), `OverviewFormatting.shortNeedsItemKind` is at `:355`, `Glyphs.RUNNING` is `▶` (`Glyphs.java:51`), and `operator.overview.more_above` and `operator.overview.more_below` both read `{count} more` (`overview.en.properties:120-121`)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: OverviewFullScreenApp.java:1026-1031 buildScreen adds TuiRow.leaf(STATUS_ROW_ID, ...) at :1029; OverviewFormatting.java:355 shortNeedsItemKind; Glyphs RUNNING = U+25B6; overview.en/de.properties:120-121 more_above and more_below '{count} more' / '{count} weitere'; ca03f751 exists
- OBSERVED (read at `65b6a045`): `NeedsOperatorKind` has 13 values (`NeedsOperatorKind.java:21-39`); the assessment's "18 kinds" in TE-72 counts need ROWS of the capture
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: NeedsOperatorKind.java:21-39 has 13 values; adoc:756 TE-72 'cuts 5 of 18 kinds' with evidence rows 4-21 (18 capture rows)
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows, or that PLAN-21 already removed, is recorded, not built.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause; the 'PLAN-21 already removed' part is not checkable at HEAD

## Expected Surface

- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc` (read only; PLAN-26 amends it)
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/overview.en.properties`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/` (the capture sets of the screens this plan fixes)

## Dependencies and Sequencing

- Depends on: PLAN-21
- Note on the list above: PLAN-18, PLAN-19, PLAN-20 and PLAN-26 are reached through it.
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Precondition (not a plan): the web hold-kind rename (run directly, skip-bot-review) lands before PLAN-21 and therefore before this plan.
  **Status 2026-12-15: landed in part.** The integrity hold is renamed everywhere as `integrity_hold` (PR #860, `144405f9`: `pm-api`'s `HoldKind`, `NeedsOperatorKind` and `EventKind` read `integrity_pause` as the new name and write only the new one, the catalogue keys and texts, the operator, the mock runtime, the web app and the end-to-end tests), which makes the terminal part of that rename in PLAN-23 Deliverable 6 done. Not done, on purpose: `waiver` and `waits_for_you` keep their names (the design `needs-and-find.adoc#reasons` states them and `pm-api` normalises the specification's two spellings), and `overdue` and `bundle_drift` are not added (new kinds with new German texts: `overdue` stays PLAN-23 Deliverable 6, `bundle_drift` has no owner yet). The precondition of this plan is met for the integrity hold; the remaining difference to the specification's names is an open question of the operator, recorded in `epic.md`.
- Workstream WS-04, the terminal plans. Order: PLAN-18, PLAN-19, PLAN-20, PLAN-11 (web), PLAN-26, PLAN-21, then this plan, in parallel with PLAN-22 and PLAN-23 where the overlap gate allows (this plan shares `TuiLayout.java` with PLAN-22 and `NeedsCommand.java` with PLAN-23: the plan that runs second re-reads the other's merge). PLAN-27 runs last.
- Overlaps with (by the declared surfaces, the orchestrator measures them again at filing): PLAN-21 (the same row layout and catalogue files), PLAN-22 (`TuiLayout.java`; `operator.*.properties`; Deliverable 1's fixed status row above the footer interacts with PLAN-22's footer strings and with `TuiLayout.java`: the plan that runs second re-reads the other's merge and keeps the footer row count and the status row apart), PLAN-23 (`NeedsCommand.java`; the catalogues), PLAN-26 (`OverviewFormatting.java`, `TuiLayout.java`, `Glyphs.java`, `RowLayout.java`), PLAN-27 (the capture sets). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

The plan has the id PLAN-29 (`queue/PLAN-29.json`); the ports `20290`/`20291` (Standing Constraints) follow the `20000 + 10 × NN` rule.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-29-terminal-overview-rows-minors.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

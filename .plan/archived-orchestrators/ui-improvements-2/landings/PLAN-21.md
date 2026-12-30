# Landing Analysis: PLAN-21 — Terminal overview and plan view

epic: ui-improvements-2
workstream: WS-04
pr: #897 (merge commit `ae53f502`, head `111bd5d1`, 86 files, +5647 −732), merged 2026-12-20 through the merge queue

> Landing record for one shipped plan, analysed 2026-12-20 on the operator's word ("analyze"), from the inbox message `rb-21-terminal-overview-and-plan-view-001` (kind `landing`, a lead, corroborated below against git and the PR) and one read-only three-layer leaf over the merged diff. Every point recorded as checked was re-read by the orchestrator at `ae53f502`; the rest is marked leaf-only. The lane's `landing-facts` block reads `deliverables_done=7` of 7, `unresolved_review_threads=0`, `sonar_open_new_issues=0`, `total_tokens=unknown`, `plugin_version=unknown`, `harness=opencode`, `model=deepseek-v4.1-flash/high` (the harness gap of Open Defects F, OD 1, again).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — The bands and the groups | partly met | bands, groups, the "N more" row, the row budget, the paused glyph and `MIN_ROWS=20` are built (`ProjectsOverviewLevel.java:295-480`, `TuiLayout.java:42`, design `15-overview.adoc` amended). Not shown: the capture lines and the 80×24 budget arithmetic; the paused-glyph test checks the constant and its width, not that the row aligns (leaf-only). The Waits band holds paused plans only (`:312-318`, checked). |
| D2 — Enter acts, o opens | partly met | the key rules are implemented (`OverviewFullScreenApp.java:3002-3028`) and tested; the "key test per act of the table" is met for the decision kind only, the per-kind command test calls `openNeedsItemAct` directly (leaf-only). |
| D3 — The top row | met | `TuiLayout.header` cuts from the left by segments, counts only when they fit, nothing when connected, `✗ reconnecting` when lost; `TuiLayoutTest` covers it (leaf-only). |
| D4 — The plan view's information | partly met | the plan line carries `waits for X` and a hold, the selection falls back to the waiting node, the activity head gains a state word; the hold text omits "since when" (L3-3), and `waitsForOf` and `holdTextOf` have no test. |
| D5 — The printed forms | partly met | `--all`, numbered 80-column rows, the needs lists of `status` and `epic`; the 80×24, 120×40, 200×50 capture lines and a `TERM=dumb` capture are missing. |
| D6 — The explorer and the empty states | met with a caveat | the explorer's readiness agrees with `setup_needs_operator`, the empty texts name a command; the bodies of `ProjectsExplorerLevelTest` and `TuiKeyRegistryTest` were not read. |
| D7 — A plan is shown by its title, a link event says what it does | partly met | `planLabel()` and the title breadcrumbs exist, link events print action plus title; the title is read from a wire field nothing sends (L2-3, checked). |

## Three-Layer Analysis

### Layer 1 — Specified

- **L1-1 (spec defect, checked by the leaf).** D7 is a seventh deliverable above the cap of six, names no wire field for the link-target title, and tells the outline to amend `doc/specification/cli-and-security/04-console.adoc`, which does not exist in this repository. The lane invented a field (L2-3).
- **L1-2 (spec defect).** D5's "fit 80 columns without wrapping" and "a command is never cut" cannot both hold for a long plan or epic id (L3-6); the spec does not say which wins.
- **L1-3 (spec defect).** D1 asks the bands to keep at least three rows and the needs group to fold; it does not say what happens between 20 and 24 rows at a width of 120 or more (L3-1), nor which `phase_state` values a Runs or a Waits row holds (L3-2).
- **L1-4.** The spec's Expected Surface omits files the plan needed (`ActivityEntry.java` in `pm-api`, `PlansCommand`, `PmOperator`, `SystemCommand`, `OverviewGroup`, `Traceability.adoc`, a console design file); the corpus gate compared PLAN-21 on a surface that was too small.

### Layer 2 — Implemented

- **L2-1 (checked).** The proof the spec demanded is not in the PR: no capture set was added (the only changed capture file is `colour-rule-allowlist.txt`), and the landing report carries no capture lines and no TE table, although the spec says a finding without a record blocks the merge. This is the headline gap; the layout is evidenced by unit assertions only.
- **L2-2 (checked).** `doc/Traceability.adoc` is not in the 86-file diff, although the spec says this plan updates its own rows.
- **L2-3 (checked).** `target_title` and `tool_target_title` appear in `ActivityEntry.java:126,163-164` and in `WorkerActivityLevelTest.java` and nowhere else (`git grep` at `ae53f502`: no mock scenario, no design file, no daemon contract). If the daemon does not send them, every real link event prints the action and the raw id, and D7 works only in the unit test. Open item for the daemon owner, see Open Defects G10.
- **L2-4.** `AttributeColourCheckIT` was broadened in this PR (any ASCII fallback glyph is a coloured run, the rule regex matches U+2500, faint on the rule line is allowed), and the `TuiCapabilityIT` residue check of "overview projects" was dropped (leaf-only); a green colour check partly reflects relaxed rules. PLAN-26's allowlist has five entries fewer, as the spec wanted.
- **L2-5 (cannot-fail tests, leaf-only).** `OverviewKeysTest.enterOnANeedRunsItsAct` (the stubbed verb runner pushes nothing, so "returns to the overview" cannot fail); `PlanViewLevelTest.heldPlanLineNamesHold` (the hold string is injected, the production `holdTextOf` is never run); `ProjectsOverviewLevelTest.wideShortTerminalLowersTheBudget` and `compactLayoutAtTheLeastHeight` (run at 120×8 and 80×8, below `MIN_ROWS=20`, and accept budgets under three rows); `commandWholeAt80Columns` (one short command, one item).

### Layer 3 — Correct

- **L3-1 (major by the leaf, minor by consequence; checked).** `bandLimits` can lower the per-band budget to one and then fill every limit with zero (`ProjectsOverviewLevel.java:436-442`); only the narrow path folds the needs band first. At a width of 120 or more and 20 to 23 rows, the band rows vanish. The tests bless it.
- **L3-2 (checked in part).** Runs hold `running` and `pausing`, Waits holds `paused` only (`:312-318`); a plan whose `phase_state` is `waiting_for_you` or `held` appears in neither band nor header count, only in a needs row that a fold or a page can hide (hypothesis for the consequence).
- **L3-3.** `holdTextOf` builds `holds: <kind>` where the design line says `holds: a condition since 14:02`; the test hides it by injecting the literal.
- **L3-4.** Ages are cut to six cells (`RowLayout.AGE_COLUMNS = 6`, checked): `2 h 10 min` prints as `2 h 1…`.
- **L3-5.** `waitsForOf` reads the first needs page only and renders `waits for held · …` next to a hold; a plan whose need is on page two shows no wait (hypothesis).
- **L3-6.** A command wider than its row overflows in the TUI and is cut with an ellipsis in `status` and `epic` (`RowLayout.commandLine`, `printFitted`); the spec tension of L1-2.
- **L3-7.** The needs numbering is keyed by a row id built from kind, link, project, epic, plan and since; two items equal in all of these collide.
- **L3-8.** `String.format` without `Locale.ROOT` for the row numbers (`ProjectsOverviewLevel.groupRow`, `OverviewFormatting.printedNeedsRow`) can print non-ASCII digits under another default locale.
- **L3-9.** The breadcrumb is split on `·` as well as `›`; a plan title with `·` is re-joined with `›` once the header must be cut.
- **L3-10.** Text: `No project is enrolled yet. + add a project starts one.` reads awkwardly; the overview empty text names `plan add --project <name>` and says `lists the 0 enrolled projects` with zero projects; a paused plan with no need prints `paused at execute · paused`; the design mock draws the kind column as `submits  Fix Relay Transport` while the code keeps `link` and puts `submits …` in the body.
- **L3-11 (hypothesis).** `holdTextOf` makes a blocking `actionsClient().hold()` call on every plan open and live update of a held plan; not checked whether this runs on the key or render thread.
- **L3-12.** At 120 columns or more nothing folds, but Space still changes `unfoldedGroups`, so a later narrowing opens those groups; `needs --all` is ignored with `--json` or `--page`.

## Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| JUnit 5 only, no Mockito/Hamcrest/PowerMock | conforms by sampling | the sampled tests are JUnit 5. |
| Deliverable cap of six | deviates | seven deliverables (L1-1). |
| Test-first, evidence in the report | partly shown | each deliverable names a failing and a passing head; the capture and TE evidence is absent (L2-1). |
| Traceability in the same PR | deviates | L2-2. |
| Zero Sonar findings | lane value only | `sonar_open_new_issues=0`, quality gate `ok`; not re-read by the orchestrator (the SonarQube connector is down). |
| Review state | conforms | 37 CodeRabbit threads, 37 resolved (re-counted through GraphQL 2026-12-20); reviews at four earlier heads and none at `111bd5d1`, within the one-review rule; the PR body cites its build at `d92f4f5a`, the report at `111bd5d1`. |

## Metrics and Anomalies

- 7 of 7 deliverables reported met; this record reads 2 met, 5 partly met. `total_tokens` unknown, `model` `deepseek-v4.1-flash/high`.
- The lane's own count of CodeRabbit threads (37, 26 fixed in the first round) is the largest of the epic; a sign that the unit proof did not hold the layout.

## Routing and Merge Behaviour

One PR through the merge queue. `cleanup_owed=false`; the lane worktree `.plan/local/worktrees/21-terminal-overview-and-plan-view` was not read as removed, and its removal is the operator's.

## Reconciliation Actions

- Queue row PLAN-21: `running` to `shipped`; `pr` `897`; `landing` `landings/PLAN-21.md`; `plan_marshall_plan_id` `rb-21-terminal-overview-and-plan-view` (the sender the lane carries).
- Plan profile `default`: no blocker; two majors (L2-1 the absent capture and TE evidence, L2-3 the invented wire field) and the minors above. Under the default profile the majors are reported to the operator in the turn that recorded them and become a spec only on the operator's word; every minor and info stays in this record.
- Parallelization: PLAN-21's accepted overlaps held: PLAN-11 merged first and the message packs merged without a lost key (the PLAN-11 leaf compared them); PLAN-30 appends to the operator packs and its PR reports `MERGEABLE`. PLAN-22, 23, 28 and 29 lose their edge on PLAN-21; PLAN-24 and 25 wait on PLAN-23.

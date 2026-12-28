# Findings located in the code: design-plans-a-to-g

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Read at `0b08262af` (main of 2026-12-27). Nothing was written, built or run. Lists of production files come from opened code or grep. File counts per plan are my estimates (±15 %), based on those lists plus the tests that name the same symbols. (new) = file does not exist yet, name is mine.

## Legend
W = pm-web-app/src/lib · WV = W/views · WC = W/components · WR = pm-web-app/src/routes · E = pm-web-e2e/tests
O = pm-operator/src/main/java/de/planmarshall/operator · OT = same below src/test
P = pm-api/src/main/java/de/planmarshall/api · PT = same below src/test · MSG = pm-api/src/main/resources/messages (each area = 2 files, en+de)
ENG = pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java · MT = pm-mock-runtime/src/test/java/de/planmarshall/mock · SC = pm-mock-runtime/src/main/resources/scenarios · GEN = pm-mock-runtime/scripts/typical-run
DS / DW / DT = doc/design/shared / web-app / terminal-client · "+T" = its test file beside it

## Result first
1. **C and D cannot start on their own as the message says.** The list of open waits (`time.now.waits[]`) is served only at `GET /api/v1/plans/{id}`. Neither client reads that address: web only `/process` (W/api/client.ts:4910), terminal the same (O/PlanCommand.java:318). C5, D1 (since when) and D3 need the records of F1 first.
2. **F (about 145) and A (about 97) are over 90 files.** G is about 45 without the timeline.
3. **Proposal: a foundation plan T0 first** (F1 plus the mock extras), then the web app and the terminal in parallel, with F and G joined per client.

## Plan A (web, small terminal part)
- **A1 rail** — W/shell/{NavRail,AppShell,TopBar}.svelte +T, W/shell/preferences.ts; WR/+layout.svelte, layout.test.ts. E: chrome, mobile, column-window, navigation, brand-s12-screenshots, helpers/textGuard.js.
  Today theme, language and fold control stand in the rail's foot (NavRail.svelte:182-207). AppShell draws the rail always, also around pairing, revoked and onboarding; only its groups are hidden (`canNavigate`).
- **A2 first call** — WV/FirstCallView.svelte +T (new), WV/{PairingView,RevokedView,ListenerOffView,UnreachableView,OnboardingView}.svelte + their tests (PairingView 2, OnboardingView 3), WV/AppRouter.svelte +T, W/i18n/index.ts +T, W/theme.ts +T, W/shell/LocaleSwitch.svelte (reworked or removed), MSG pairing, common. E: pairing, onboarding, entry, helpers/pairing.js.
  `pm_theme` and `pm_locale` are read apart (theme.ts, i18n/index.ts:8), so "one of two values kept" needs a rule. helpers/pairing.js sets neither key: every browser test that pairs would probably meet the new page. Change the helper first.
- **A3 language of the models** — WC/LanguageChoice.svelte (has no test; +T new), WV/onboarding/LanguageScreen.svelte, WV/OnboardingView.scenarios.test.ts, MSG onboarding, PT/message/OnboardingCatalogueTest.java.
  Today both languages are asked (LanguageChoice.svelte).
- **A4 settings texts** — WV/{BrowserSettingsView,SettingsView}.svelte +T, WV/onboarding/CompletedScreen.svelte, MSG settings, onboarding.
- **A5 ways** — WV/SettingsView.svelte:1171 and :1342 (both go), SystemView.svelte:1152, StartView.svelte:1508, ProjectOnboardingView.svelte:813, CompletedScreen.svelte:40, ReportsView.svelte:1112, each +T; W/catalogue.test.ts list in W/i18n; DW/process-designer-texts.adoc (`designer.machine.design` goes). E: reports, system, projects.
- **A6 terminal sentence** — MSG onboarding, O/dialogue/StateDialogue.java only if the text needs a new place, OT onboarding catalogue and transcript tests. Both languages are already asked there (StateDialogue.java:990-992).
- **Added: closed decision** — W/utils/reportDetail.ts (no test; +T new), W/api/decisionAddress.ts, W/api/client.ts +T, WV/{ReportsView,DecisionView}.svelte +T, O/ReportsCommand.java +T (`detailArgs`, :466-492), ENG, MT/DecisionsScenarioTest.java, SC/reports-and-system.json.
  `viewOfDetail` does not know `/projects/<id>/workspace/decisions/<q>` nor `/machine/decisions/<q>`. The mock answers 404 for a closed decision (from the landing message, not re-read).
- **Added: ways from What waits** — W/stores/attention.ts +T (:244 `/settings?tab=credentials` without the entry; no case for a bundle), WV/SettingsView.svelte.
- **Added: kind of scope in the address** — W/routes.ts +T, decisionAddress.ts, attention.ts, DW/navigation.adoc. Needs the contract owner's word on the form.
- **Page for an unknown address** (DW/entry.adoc#unknown-address) — WV/NowhereView.svelte +T (new), W/routes.ts, AppRouter, MSG common. Not built. The texts are designed; plan B names it, so give it to one plan only.
- **Documents** — doc/specification/cli-and-security/03-web-app.adoc:17, DW/{entry,navigation,navigation-ways-in,interaction-affordances:63,components:265}.adoc, DS/reports.adoc, doc/Traceability.adoc. The two other sentences are in `plan-marshall-documentation`: a second pull request.

**Size A: about 97.** Split: **A-i** rail, first call, languages, settings texts (A1-A4, A6) about 65; **A-ii** ways, closed decision, scope kind, unknown address, both clients, about 50.

## Plan B (waits for PLAN-UI3-2)
- **B1 pictures** — [the files are in place since #1011, the old four are gone; the binding of poses is open] W/assets/mascot/*.webp: 4 go, up to 32 come (8 poses × 2 crops × 2 sizes; fewer if some poses need no bust), mascotFiles.ts (today six poses, all mapped to one drawing).
- **B2 one place chooses** — W/display/errorPose.ts +T (new), WC/{ErrorState,EmptyState,MascotFigure}.svelte +T.
- **B3 the 37 places** — WV/{CleanupView,CompletionReportView,DecisionView,EpicDecompositionView,EpicView,InboxView,OverviewView,PlanView,ProjectExplorerView,ProjectOnboardingView,ReportsView,StartView,SystemView,OnboardingView,PairingView}.svelte, WV/onboarding/{MissingScreen,CompletedScreen,ModeScreen}.svelte, W/shell/NavRail.svelte +T, W/stores/heldFigure.ts +T, about 6 view tests.
- **B4** — WR/dev/components/+page.svelte, +page.test.ts; E/brand-s12-screenshots.spec.js, pairing.spec.js.
- **Documents** — DW/brand-mark-mascot.adoc ("shoulders" → "chest"), brand-mark-mascot-places.adoc (three missing rows), components-brand.adoc.

**Size B: 75 to 85**, a third of it pictures. If PLAN-UI3-2 commits the pictures to their final place, about 50.

## Plan C (web)
- **C1 every step selectable** — WV/PlanView.svelte +T, W/routes.ts +T, W/stores/runtime.ts +T (`selectPlanNode`), W/utils/processNode.ts +T, W/icons/workflowIcons.ts +T.
  Cause: `nodeIdOfPath` splits `node=` at every `/` (PlanView.svelte:1418-1434), while engine ids hold a slash (`phases.finalize/finalize.concurrent-wait` in SC/typical-run.json).
- **C2 route** — PlanView.svelte, W/utils/planRoute.ts +T (new), WC/OutlineTree.svelte +T, MSG plan_view (about 40 new keys, 5 changed), PT/message/PlanViewCatalogueTest.java.
- **C3 head and scroll** — PlanView.svelte (state joined with whole duration at :794-799), W/templates/ObjectPage.svelte (+T), WC/WorkListColumn.svelte +T, WV/OverviewView.svelte +T. E: plan-view, work-list, mobile, theme-readability.
- **C4 words** — processNode.ts +T, W/display/index.ts +T, **P/process/PruneReason.java**, PT/process/ProcessTreeTest.java, MT/PlanViewScenarioTest.java, SC/{running-work,fully-onboarded}.json where they use the old reasons, WV/ProcessDesigner.svelte:550 (uses `plan.node.state.planned`).
- **C5 waits of a step** — WC/NodeNarrative.svelte +T, PlanView.svelte, client.ts +T. **Needs T0.**
- **C6 more than twelve steps** — WV/ProcessDesigner.svelte +T, WC/UnitList.svelte +T (new) or OutlineTree, WC/FlowRail.svelte +T, MSG designer, PT/message/DesignerCatalogueTest.java, E/designer.spec.js. Main line and side steps are not served: only template order with `designer.flow.first_step`.
- **Follow-up in the terminal**: the changed shared keys move output there: OT/{planview/PlanViewLevelTest,planview/PlanViewFormattingTest,PlanCommandTest}, transcript/plan-view.transcript.
- **Documents** — DW/{plan-view-interaction,components,process-designer}.adoc, DS/{plan-view,plan-route,plan-route-texts}.adoc, dev/components page 2.

**Size C: about 65.** Not built: route, fold state, All steps. `jumpToCurrentPosition` exists.

## Plan D (terminal)
- **D1 fixed head** — O/planview/PlanViewLevel.java +T, O/overview/OverviewFullScreenApp.java +T, O/tui/{TuiLayout,TuiScreen}.java +T, OT/PlanViewFullScreenTest.java. The summary is today an ordinary row that scrolls (`summaryRow`, PlanViewLevel.java:574).
- **D2 route** — O/planview/PlanRoute.java +T (new), PlanViewLevel, O/tui/TuiKeyRegistry.java +T, O/tui/Glyphs.java +T, OT/overview/{BackKeyContract,KeysOnEveryLevel,OverviewReloadKeys,OverviewReturnLevels,OverviewActionsMenu}Test.java. The fold rules should be written once as a table that W/utils/planRoute.ts follows too.
- **D3 several waits, age never cut** — O/tui/RowLayout.java +T, OT/tui/RowLayoutRolesTest.java, O/overview/{OverviewFormatting,ProjectWorkLevel}.java +T, O/StatusCommand.java +T. **Several waits need T0.**
- **D4 words** — O/planview/PlanViewFormatting.java +T (`plan.node.state.short.*`, :37-131), MSG plan_view.
- **D5 print** — O/PlanCommand.java +T (`printProcessTree` :679, `renderNodes` :732), OT/{PlanViewCommandTest,AsciiOutputTest,PrintedColumnsTest}, OT/transcript/PlanViewTranscriptTest.java, transcript/plan-view.transcript.
- **D6 report** — PlanCommand.java (:1374-1640), O/planview/PlanCompletionLevel.java +T, OT/ReportsFullScreenTest.java, MSG reports, PT/message/ReportCatalogueTest.java.
- **Captures** — about 5 sets below src/test/resources/screen-captures name `plan-view`; ScreenCaptureIT.java.
- **Documents** — DT/{16-plan-view,15-overview,01-commands,24-reports}.adoc.

**Size D: about 62.** `--all`, `--depth`, `--print`, `--tokens` exist (PlanCommand.java:152-185); their meaning changes.

## Plan E (brief)
Waits for the engine. Would touch the files of C and D again (planRoute, PlanViewLevel, NodeNarrative, PlanCommand) plus new records in P/process. No reason to start.

## Plan F
- **F1 records and words** — new in P/process or a package of its own: PlanTime, TimeNow, OpenWait, TimeShare, Unmeasured, PhaseTime, EpicTime, WaitShort, TimeGroup, WaitReason, PlanResource (about 10-12). Changed: P/overview/{ActivePlanSummary,ActiveEpicSummary}.java, P/control/EpicResource.java, P/report/PlanCompletionReport.java, P/display/Display.java; PT/overview/OverviewRecordsTest, PT/control/ControlResourcesTest, PT/report/ReportRecordsTest, PT/contract/NullableContractTest, PT/display/DisplayTest, new PlanTimeTest and TimeCatalogueTest; MSG common (about 75 keys). ENG (the overlay of `time` goes, :7602 and :7960), MT/{TypicalRunTimeTest,TypicalRunScenarioTest,RunningWorkScenarioTest,EpicViewScenarioTest}.
  Not built: no record, key, colour or icon of the time exists in production code.
- **Web basics (F2)** — W/display/time.ts +T (new), WC/TimeBar.svelte, TimeParts.svelte +T (new), 5 new icons in W/icons/ui (hammer, cloud, joining branches, moon, dashed circle), W/icons/uiIcons.ts +T, pm-web-app/src/styles/tokens.css + tokens.test.ts (nine `--color-time-*`), dev/components page 2, E/theme-readability.spec.js.
- **F2 lists** — WV/{OverviewView,InboxView,ProjectExplorerView}.svelte +T, WC/WorkListColumn.svelte +T, W/stores/{runtime,refreshEvents,attention}.ts +T, client.ts +T. Rows show the time in the phase today (OverviewView.svelte:1135).
- **F3 plan head and step** — WV/PlanView.svelte +T, WC/NodeNarrative.svelte +T, WV/planEvents.ts.
- **F4 epic** — WV/EpicView.svelte +T, WV/epicEvents.ts +T; O/epicview/{EpicViewLevel,EpicViewFormatting}.java +T, O/EpicCommand.java +T, transcript/control-epic.transcript; MSG epic_view; E/epic-view.spec.js.
- **F5 terminal lists** — O/overview/{OverviewFormatting,ProjectsOverviewLevel,ProjectWorkLevel,OverviewFullScreenApp}.java +T, O/{NeedsCommand,NeedsListSession,StatusCommand,PmConsole,ConsoleStatusBlock}.java +T, O/tui/TuiLayout.java +T (header counts, :398), transcript/{status,console-status}.transcript, OT/{PrintedColumns,PrintedWideColumns,GermanAgeDisplay}Test, about 6 capture sets, MSG overview, operator.
- **F6 terminal plan** — O/PlanCommand.java +T (`--time` new), PlanViewLevel +T, PlanTimeLevel.java +T (new), TuiKeyRegistry +T (`w` is bound in the system view only, :859), OT/ListingJsonSchemaTest.
- **Documents** — DS/{time-places,epic-view,plan-overview}.adoc, DT/{15-overview,16-plan-view,01-commands}.adoc, pm-mock-runtime/README.adoc.

**Size F: about 145** (shared 38, web 55, terminal 50).

## Plan G
- **G1 web report** — WV/CompletionReportView.svelte +T, client.ts + client.normalise.test.ts (`paused_seconds`, client.ts:1482), WV/ReportsView.test.ts, MSG reports, E/reports.spec.js.
- **G2 web ended work** — WV/OverviewView.svelte +T, PlanView.svelte +T (ended banner), P/overview/EndedWorkItem.java, MSG overview (`overview.ended.col.ended`). `total_seconds` of an ended item is not served: the column is left out until then.
- **G3 terminal report and ended work** — PlanCommand.java +T (:1443-1464), PlanCompletionLevel +T, O/overview/EndedWorkLevel.java +T.
- **G4 / G5 timeline** — web: WV/TimelineView.svelte +T, a route, routes.ts, AppRouter, chain.ts; terminal: a new sub-verb and level, TuiKeyRegistry; P/process timeline records, ENG paging, MSG plan_view. **Not built**: only the keys `plan.timeline.title` and `.open` exist. Needs the design (L3-4).
- **G6 phases** — the same files as G1 and G3, plus TimeParts.
- **Leftovers of the message** — waivers, accepted failures, follow-up plans, balance of fixes: same files as G1/G3, but new texts and a design are needed.

**Size G: about 45 without the timeline; the timeline alone about 45.**

## Extras
- **X-I1 mark** — client.ts:3987-4006 (two `PUT …/mark`) +T, WV/StartView.svelte:1104 +T, WC/IdentityMarkEditor.svelte +T, ProjectExplorerView.test, EpicSettingsDialog.test, ENG (`handleSetProjectMark`, `handleSetEpicMark`), StartRegistry.java (`create` takes no mark), MT/IdentityMarkScenarioTest, SC/running-work.json:10224-10232, E/identity-marks.spec.js, DS/{starting-work,project-onboarding}.adoc. About 16 files.
  Half built: `StartEpicRequest` and the mock's direct epic start take `mark`; the entry's `create` does not. The terminal has no act to set a mark, by design (DS/starting-work.adoc#identity-mark), so "both" in the epic's table means the web app only.
- **X-N1 title** — P/overview/NeedsOperatorItem.java (no `title`), PT/overview/NeedsAndFindContractTest, attention.ts +T, InboxView +T, OverviewFormatting +T, NeedsCommand +T, ENG:8817-8844 (serves the title beside the record), SC/running-work.json (59 items, none with a title), OT/overview/NeedColumnsTest. About 15. Belongs to T0 (record) and F2/F5 (display).
- **X-A1 activity** — P/process/TaskActivity.java (`gap_count` goes; `next_cursor`, `has_more` come) and 2 PT files, client.ts:727, :4939, :5383, PlanView.svelte:2155 +T, PlanCommand.java:347, O/planview/WorkerActivityLevel.java +T, O/overview/WorkerActivityStream.java +T, OverviewFullScreenApp.java:2233, :3949, ENG (:9655, :14188), SC/{running-work,fully-onboarded}.json (17 places), OT/PlanViewCommandTest. About 20. Not built.
- **X-39-1 disposition** — P/control/ReviewItemResource.java:109, :137, PT/control/{ReviewResourceTest,ControlResourcesTest}, client.ts +T, WC/FindingsReviewModal.svelte:121 +T, W/utils/reviewProposal.ts +T, EpicView +T, SC/{running-work,fully-onboarded}.json (5 items each), OT/ControlDialoguesTest, E/{control,epic-view}.spec.js. About 15.
- **X-39-2 draft** — WC/FindingsReviewModal.svelte (`asked`, `isWorkedOn`: null counts as "this item") +T, O/ReviewDialogue.java:303 +T, MSG control, DS/work-actions.adoc. About 8. P/control/DraftedPlan.java names no item; if the owner adds one, that record too. The terminal says a draft is waiting, then offers to stage it all the same.
- **X-mock** — ENG:8106-8113; test in MT/runtime/MockRuntimeEngineTest or ReportsScenarioTest; GEN/typical_run.py:123 (`"plans": []`), SC/typical-run.json regenerated, MT/TypicalRunFiguresTest. 5 files. Confirmed: `reports.empty` holds no report of its own and falls through to the scenario's four top-level routes.
- **X-scenarioFetch** — W/api/scenarioMockFetch.ts +T, perhaps scenarioContracts.test.ts. 2-3 files. The routes of a state stand at `representation.facts.runtime.routes`, not at `states.<id>.routes`; the `ScenarioState` type does not know them.

## Changed files per plan (estimate)
| Plan | Files | Against 75 / 90 |
|---|---|---|
| A | 97 | over; A-i 65, A-ii 50 |
| B | 75-85 | at the limit because of pictures |
| C | 65 | fits |
| D | 62 | fits |
| F | 145 | over |
| G | 45, timeline +45 | fits only without the timeline |

## How to split F and G
| Part | Content | Files |
|---|---|---|
| **T0** foundation | F1; all `common.time.*` words incl. those for builds and holds without a record; the 13 prune reasons; X-N1 record; X-mock; X-scenarioFetch; X-39-1 | about 65 |
| **T-web** | F2, F3, F4 web, G1, G2, G6 web | about 75 |
| **T-cli** | F4 terminal, F5, F6, G3, G6 terminal | about 72 |
| **T-line** | G4, G5 for both, after the design | about 45 |

- Both clients then only read records and keys; no catalogue area is written twice at the same time. Give area-specific keys (`overview`, `epic_view`, `reports`, `plan_view`) to T0 as well where both clients use them. Rule of the epic: a key comes with the screen that shows it, so T0 needs that exception agreed.
- The sentence of the state is built twice (Java, TypeScript). One table of cases in T0 as test data for both would keep them equal.
- X-A1 fits neither T part (75 + 20 is over). Give it to C (web) and D (terminal) with the record in T0, or make it a small plan of its own.

## Order
1. PLAN-40 lands (event names, `plan.wait_changed`, mock engine, scenarios).
2. T0. 3. C and D side by side (C owns PlanView, D owns PlanViewLevel). 4. T-web after C, T-cli after D. 5. T-line, E.
A-i can start now. A-ii after PLAN-40. B after PLAN-UI3-2 and best after A.
Design to settle first: L3-2 (words), L3-3 (row of a held plan), the epic's row, designer link, short node words, timeline.

## Shared code files, 5 or more
- **C / T-web**: PlanView.svelte, NodeNarrative.svelte, WorkListColumn.svelte, OverviewView.svelte, client.ts, runtime.ts (+ tests). One after the other.
- **D / T-cli**: PlanViewLevel, PlanCommand, PlanCompletionLevel, OverviewFullScreenApp, OverviewFormatting, ProjectWorkLevel, StatusCommand, TuiLayout, TuiKeyRegistry. One after the other.
- **A / B**: NavRail, PairingView, OnboardingView, CompletedScreen, StartView, ProjectOnboardingView, SystemView, ReportsView, DecisionView.
- **A-i / A-ii**: SettingsView, CompletedScreen, AppRouter, routes.ts: 4, workable.
- **B / T-web**: PlanView, OverviewView, EpicView, InboxView, ProjectExplorerView, CompletionReportView (B changes few lines in each).
- **PLAN-40 / T0**: ENG, ScenarioLoader, SC/{running-work,reports-and-system,fully-onboarded}.json, ControlScenarioTest, ReportsScenarioTest, MockRuntimeEngineTest.
- **PLAN-40 / A-ii**: DecisionView +T, runtime.ts +T, ENG, DecisionsScenarioTest, reports-and-system.json.
- **PLAN-40 / T-web**: runtime.ts, refreshEvents.ts, epicEvents.ts, each +T (3 production files).
- **PLAN-40 / T-cli**: PmConsole, OverviewFullScreenApp +T (below 5). **PLAN-40 / D**: OverviewFullScreenApp +T, PlanViewCommandTest, 16-plan-view.adoc (below 5).
- **C / D**: only MSG plan_view and shared documents, no client code. **A / C**: routes.ts, runtime.ts at most.

## Facts that contradict the design or the plan texts
1. DS/plan-route-texts.adoc has thirteen prune reasons, P/process/PruneReason.java three (`lane_choice`, `unneeded_step`, `not_in_plan`). typical-run already serves `other_lane`, `plan_default`, `posture`: the web app shows the unknown word for them (W/display/index.ts:94-107).
2. "C, D can start": see Result 1.
3. The contract lets `create` of `start-epic.ready` take the mark (documentation `02-local-api-resources.adoc#identity-marks`); DS/starting-work.adoc#identity-mark still says it is set right after with its own act, and StartView.svelte (comment above :1104) says the link carries none.
4. W/stores/attention.ts (comment at `attentionDecisionOf`) says the contract carries no title of an item; `#needs-operator-list` has it for a decision.
5. DS/plan-view.adoc:59 and DW/components.adoc:361 put the designer link last among the acts, DW/process-designer.adoc:51 into the head.
6. DW/plan-view-interaction.adoc:100 says left-out parts are not selectable, :107 describes their details.
7. DT/15-overview.adoc:108 gives the state 29 columns; `! aufgehalten, wartet auf dich` needs 30.
8. The epic says the 278 routes of `typical-run` are the states' own; correct, but they stand below `facts.runtime.routes`.
9. No browser test uses `typical-run` yet.
10. The kinds of a wait's `subject` in the test data (`checks`, `analysis`, `review`) are in no list of the contract; do not build a closed enum from them.

## Not checked
- PLAN-41 and PLAN-42 findings against these files; joining them will raise the counts.
- What #1007 (PLAN-UI3-2) contains, and whether a branch of PLAN-40 already moved lines.
- Engine side in pm-mcp-core; the thirteen reasons against core's registry (only the design's statement).
- German texts; whether native reflection or resource configuration has to list new records.
- The capture sets were counted by grep, not read. Test files were mostly not opened, only matched by symbol.
- `helpers/pairing.js` was not opened; that it keeps no theme or language follows from a grep for the two keys.
- Of the design, I read DW/brand-mark-mascot-texts only in part, and the terminal documents only at the cited places.

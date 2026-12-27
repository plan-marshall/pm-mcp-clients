# Findings located in the code: web-2-acts-failures-words

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Tree checked at 0b08262af, clean. Read only: no build, test or browser was run. Verdicts come from reading the code. 105 ids in Plans 2, 3 and 4 (39 + 35 + 31); compared by script with `clusters.md`: each id once, none missing.

## A) Legend

All paths are below `the root of this repository`.

- **Folders:** V = `pm-web-app/src/lib/views`, C = `pm-web-app/src/lib/components`, LIB = `pm-web-app/src/lib`
- **Views in V:**
  - PEV ProjectExplorerView, POV ProjectOnboardingView, CLV CleanupView, SYV SystemView, SEV SettingsView, OV OverviewView
  - EV EpicView, EDV EpicDecompositionView, PV PlanView, DV DecisionView, RV ReportsView, CRV CompletionReportView
  - STV StartView, PD ProcessDesigner, RVK RevokedView
- **Onboarding, in V/onboarding:** WS WorkingScreen, SCR `screens.ts` + StateHeading, CNS ConsentScreen, MOS ModelsScreen
- **Components in C:** WCP WorkControlPanel, HRM HoldResolutionModal, PSM PlanSettingsModal, ESD EpicSettingsDialog, BTN Button, ACT ActMenu, SL SourceList, PIP PlanIntentPanel, MOC ModelsChoice, EVI EvidenceView, PHL PhaseLabel, FI FilterInput
- **Other web files:**
  - L = `pm-web-app/src/routes/+layout.svelte`, RT = LIB`/stores/runtime.ts`, CL = LIB`/api/client.ts`, HIST = LIB`/navigation/history.ts`
  - BS = LIB`/actions/byState.ts`, FMT = LIB`/display/format.ts`, DISP = LIB`/display/index.ts`, CP = LIB`/shell/CommandPalette.svelte`
  - USG = LIB`/forms/UnsavedChangesGuard.svelte`, OBJ = LIB`/templates/ObjectPage.svelte`
- **M/x** = `pm-api/src/main/resources/messages/x.{en,de}.properties`
- **MOCK** = `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`; SC/x = `pm-mock-runtime/src/main/resources/scenarios/x.json`
- **"≈"** = line is approximate.

## B) One line per id

### Plan 2
WR2-011 | open | PEV, M/projects | - | PEV:1838-1844 puts what ends and what stays both in `consequences`; separate them, use the existing `project.release.*` keys
WR2-012 | open | PEV, M/projects | - | M/projects.de:183 and PEV:1889 "abbrechen?", default Cancel, body repeats title; say "verwerfen", own leaving word
WR2-150 | open | PEV, POV | - | PEV:1275 and POV:1077 show Abandon as a button without "…"; move into the menus
WR2-167 | open | M/projects, PEV | design | M/projects.de:47-69 against :184-191: two German word pairs; choose one per act
WR2-172 | open | PEV | - | PEV:495-514 `scope_active` only sets an error; list what runs, offer Release
WR2-026 | open | CLV, MOCK | mock, api | CLV:438-456 does not know `read_reports`/`unenrolled_project`; map the kinds, count item counts, serve totals
WR2-029 | open | CLV | - | CLV:307-327 keeps the job until `leaveForSystem` (:90) after 1.5 s; close at once; minor per landing
WR2-232 | open | CLV | design | CLV:688 primary delete button; decision wins: stays on page, plain, "…", red only in confirmation
WR2-254 | open | CLV, M/system | design | CLV:714 releases all without asking; confirm with `kept.confirm_all`; "Release" is now project-only
WR2-255 | open | CLV | - | CLV:577 preview replaces the list while the action bar stays; open the plan beside it
WR2-256 | open | CLV | - | CLV:904 `.item-row--excluded` dims by opacity; use a readable colour
WR2-028 | open | L, RT, CL | - | L:367-379 always offers withdraw; RT:859-877 drops served `can_withdraw`; read it, use `system.stopping.by_signal`
WR2-238 | open | L, BS, M/system, MOCK | mock, api | L:347-368 names the work twice, no since/who; say once, use `system.stopping.since`
WR2-241 | open | SYV, L, CL, MOCK | mock, api | SYV:921-925 filled button "reconnecting", stop facts lost (:325); state who and when, wait quietly
WR2-242 | open | SYV | - | SYV≈1360 uses the short `system.confirm.running_what`; use `system.confirm.what`
WR2-243 | open | SYV | - | SYV:1274,1292-1305,1347 danger styling and ticks beside running work; use neutral marks
WR2-244 | open | L | - | L:442 leaving act says `system.confirm.keep`; use a word that fits withdrawing
WR2-280 | open | L, RT | - | L:124-146, RT:1524 silent after withdrawal; show existing `system.stopping.withdrawn`
WR2-366 | open | SYV, M/system | - | SYV:809-829 shows finished wording for a running upgrade step; add a running form
WR2-375 | open | SYV, M/system | - | SYV:620-632,≈1369 restart uses stop's explanation and leaving word; give it its own
WR2-082 | open | M/control | - | `control.plan.cancel`, `control.epic.cancel`, `control.end.*`: use "End the plan…" and "End the epic…"
WR2-124 | open | HRM | - | HRM uses `actLabel(confirming)` as title and button, with dots; name consequence, drop dots
WR2-125 | open | HRM, WCP | design | HRM reason optional, WCP:1110-1143 required for the same end; one rule
WR2-126 | open | WCP, M/control | - | WCP:1069-1095 pause choices without explanation; add one sentence each
WR2-127 | open | WCP, MOCK | mock, api | WCP:1110-1143 omits unused `control.end.what_ends`; add counts, epic line, PR link; drop placeholder
WR2-133 | open | WCP, M/control | mock? | WCP:1310-1314 passes only `running`; name the plans the epic's end affects
WR2-266 | open | WCP, MOCK | mock | WCP `noticeFor` says nothing after ending; mock keeps phase running; recheck live
WR2-004 | open | OV, BTN | - | OV:1524-1538 grey starts, no way to the setup; filled setup act plus visible reason
WR2-111 | open | DV, PSM, BTN | - | DV≈2574 no reason at all; PSM:320 reason hidden by BTN:130; show a line
WR2-112 | open | DV, BTN | - | DV:2592 passes the reason, BTN:130 hides it; texts `decision.chat.none_for_*` exist
WR2-138 | open | ACT, WCP | - | ACT:239-246,336-343 reason only on focus; show it under the entry
WR2-148 | open | PEV | - | PEV:774-785,1048-1067 released row offers grey Add a plan; offer Enrol again, visible reasons
WR2-161 | open | SL, STV | - | SL:274 prints Continue's reason beside Chat; move to STV:1863, give Chat its own
WR2-173 | open | ACT, SL, M/start | design | SL:33-40 reason only through ACT; show it, link settings, plain landing name (`start.en`:62)
WR2-022 | open | USG, HIST, SEV | - | USG mounted only in `dev/DemoFormFixture`; `beforeNavigate` never sees HIST:238 pushState; hook app navigation
WR2-033 | open | USG, DV, STV, PSM | - | Same cause as 022; add dirty state to note, description and settings dialog
WR2-047 | open | SEV | - | SEV:547-566,1734-1741 singular texts for "all others"; use `devices.others_explain`, plural leaving word
WR2-217 | open | SEV | - | SEV:1031-1049,1624 withdraws consent at once, notice far above (:1184); confirm or undo beside row
WR2-253 | open | M/designer | - | M/designer.en:105 `remove.none` names no consequence; de:101 starts with lower-case level; reword both

### Plan 3
WR2-034 | open | new `routes/+error.svelte`, HIST, RT | design | No `+error.svelte`; unknown address becomes inbox or framework 404; add own page
WR2-037 | open | EV, EDV, PV, DV, PEV, M/error | design | EV:1014, EDV:425, PV:2708, DV:2624, PEV:1356 differ; one not-found pattern
WR2-044 | open | RV, M/reports | - | RV:526 uses the terminal key `operator.reports.not_found`; add a web text
WR2-119 | open | DV, CL, MOCK | mock, api | DV:334-345 searches only the open list; read closed decision; belongs to PLAN-43 plan A
WR2-275 | open | RT, LIB`/navigation/rememberedPlace.ts` | - | RT≈675-700 opens a remembered plan that is gone; forget it, show the list
WR2-278 | open | PV | - | PV:2719-2728 error above the kept, deleted plan; leave to parent with `web.nav.gone`
WR2-021 | open | SEV, RT | - | SEV:1212 reads missing settings as empty; RT:2500-2513 swallows the error; keep and show it
WR2-061 | open | CP | - | CP:659-667 only the retry button; add a sentence that search failed
WR2-062 | open | DISP, M/error, LIB`/api/errors.ts` | - | DISP:141 falls to `error.unknown`; add `internal_error` and server-failure texts
WR2-136 | open | LIB`/chat/messages.ts`, M/control, MOCK | mock | `messages.ts`:46 translates `control.chat.lost` without a reason; add text without it, serve cause
WR2-152 | open | PEV | - | PEV:1587-1595,1775-1783 two full error blocks for one read; show one with heading
WR2-277 | open | WCP, OBJ, PV | - | WCP failure renders inside OBJ's `primary` slot (PV:2773-2787); place below the head
WR2-373 | open | SYV, CLV | - | SYV:895-905, CLV:525 wrap ErrorState in a red notice; plain, as RV:1333
WR2-388 | open | SYV | - | SYV:895 shows a failure only without snapshot; mark old figures with `system.figure.stale`
WR2-105 | open | OV | - | OV:1197-1200 skeleton only in the header; add for list (:1224) and main (:1308)
WR2-178 | open | WS, MOCK | mock | WS shows spinner and general note only; list the running checks from served items
WR2-187 | open | WS, SC/onboarding | mock | WS last line draws `ScreenActs`; mock links `harness.scan`, `verify-profile`, `roles.propose`; remove both
WR2-191 | open | WS | - | WS always spins, also for `*.record`/`validate`; show a tick for recorded states
WR2-295 | open | WS | - | WS uses Spinner; use C/WaitingMark
WR2-297 | open | L | - | L:329-332 says `web.frame.initializing` while pairing; use `web.pair.page.pairing`
WR2-381 | open | WCP | - | WCP:539-542 closes first, ActionBar only greys (:1046); show the act as loading
WR2-386 | open | RT | - | RT≈793-810 awaits `getProjects()` before showing the route; show first
WR2-042 | done | - | - | UnreachableView.svelte:34 draws it; L:297 holds it after first start; cold offline start: text only, by design
WR2-063 | open | M/common, L | - | `common.error.stream_offline.*` technical, no age of data; reword; `catalogue.test.ts`:636 pins it
WR2-276 | open | CL | design | CL≈5545 stops for good at `retryLimit`; go on slowly, retry on focus and online
WR2-068 | open | OV | - | OV:1220,1308,1336 bare lines or blank panel; use C/EmptyState with next act
WR2-088 | open | PIP, M/intent | - | PIP:214,265,272 headings without empty text; only non-goals has one (:195)
WR2-095 | open | EV | mock? | EV:1358 says "no match" without a filter; use `epic.plans.none`; "unknown" part not traced
WR2-156 | open | STV | - | STV:1308-1317 uses an error text; make an empty state with the add act
WR2-227 | open | CRV, M/reports | mock, api | CRV:407 "no deliverables yet" for an ended plan; say none existed; phase not served
WR2-234 | open | CLV, CL | mock | CLV:537 literal `'tomorrow 03:00'`; CL drops next check, durations, residue without a job; keep them
WR2-333 | open | M/projects | - | M/projects:10 `project.explorer.empty` offers no next step; reword
WR2-031 | open | DISP, C/ErrorState, PEV, M/error | - | M/error.en:127 needs `{project_id}`; DISP:150 looks up without values; pass them through ErrorState
WR2-130 | open | WCP | - | WCP:1237 `$t(line.label)` without values, repeated at :1254 with them; pass values, print once
WR2-224 | open | CRV, SC/reports-and-system | mock | Mock keys `input_tokens`; contract reads `input` (TokenComponentRecord:52); fix mock, CRV:213 says "not reported"

### Plan 4
WR2-023 | open | RV | mock | RV:1488,96,627,1602,1123 print served `subject`; build from kind + `subject_params` with `report.subject.*`
WR2-225 | open | CRV, MOCK | mock, api | CRV:161-168 raw `by`, ≈668 raw `cause_summary`; use existing keys, serve codes
WR2-230 | open | CLV, MOCK | mock, api | CLV:312,537 literals; MOCK:304,11477-11505 finished English labels; serve instants, use `system.cleanup.details.*`
WR2-179 | open | SCR, SEV | mock, api | `headingTextsOf` and SEV:1234,1529 print served `summary`; drop it, build values from figures
WR2-196 | open | MOS, MOC, SC/onboarding | mock | MOC:304 `humanizeKey(harnessId)`; use harness names, mark default; mock offers no `back`
WR2-200 | open | M/onboarding, common, settings, operator, enrolment | design | German texts mix infinitive/du and Provider/Anbieter; operator decided du-form everywhere
WR2-202 | open | CNS, M/onboarding | - | CNS:115 passes `runs` beside `sends`; drop for speech; singular title (:95), one "nicht wieder"
WR2-210 | open | SEV | - | SEV:1112 maps `defaults` to a missing step key, shown as English "Defaults"; map to `plans`
WR2-213 | open | SEV | - | SEV:1231,≈1526 label the value "runtime"; name the setting instead
WR2-219 | open | SEV, M/settings | - | SEV≈1770-1815 kind twice, free text field; once, use a select, add `credentials.stored`
WR2-351 | open | SCR | mock | `*.reconfigure` states print served `summary`; settled by the change for 179
WR2-092 | open | M/epic_view | - | M/epic_view.de: staged "vorgemerkt", handed_back "zurückgegeben", paused "angehalten"; take design words
WR2-097 | open | EDV | - | EDV:446 prints raw `cut.status`; add a translated state text
WR2-099 | open | EDV, M/decomposition | - | EDV:605-625 fills "der neue Plan" into "an {plan}"; give adding its own question
WR2-107 | open | EVI, DV, MOCK | mock, api | EVI:28-35 makes labels from keys; DV:2610 raw scope; closed key list with texts
WR2-141 | open | HRM | - | HRM `ACT_KEYS` lacks `observe_now`, `cancel_run`; texts exist; mark `cancel_run` irreversible
WR2-313 | open | EV, SC/running-work, SC/fully-onboarded | mock, api | EV:1169 prints strings such as "2 documents"; serve sources with kind, title, link
WR2-320 | open | PHL, DV, PV | - | PHL:91 shows phase · role unlabelled, DV:2261 too; label role "asked by"; PV:2493 role in id slot
WR2-052 | open | CP, FI, M/shortcuts | - | CP:497,509 and FI:50 both name "/"; one line, "Suche" for palette; frame not checked
WR2-286 | open | M/common | - | M/common.en:161 "Process Designer" in title case; use sentence case
WR2-312 | open | M/control, decomposition, plan_view, git_sources, projects | - | control.de:18, decomposition.de:56, plan_view.de:221, git_sources.de:18,53,55, projects.de:39 infinitives; du-form
WR2-318 | open | DV, M/decisions | design | DV:2453,2461 same label twice; decisions:146 "Read back"/"Zurücklesen"; name the result
WR2-323 | open | WCP, M/control | - | control.en:96 "at most {no file}"; WCP:1184-1196 title repeated as label; reword the zero case
WR2-343 | open | STV, M/start | - | STV:1341 heading "Sources" over a refusal; own heading, act named as `project.action.continue_setup`
WR2-344 | open | M/projects | - | M/projects.en:176 "to begin onboarding"; say "to begin the setup"
WR2-379 | open | SYV, CRV, PV, MOCK | mock | SYV:643-653 raw role, harness, model; one form in all three; mock names differ
WR2-056 | open | RVK, MOCK | mock, api | RVK:22-24 prints served time unformatted (MOCK:3880 "today at 14:10"); serve instant, use `formatTime`
WR2-067 | replaced | - | design | Replaced by PLAN-43 (`ui-improvements-3/epic.md`:109): time design, plan F; code is OV≈1637
WR2-263 | open | FMT, SYV, CLV, PV | - | FMT:379-400 `formatBytes` has no locale; add it, update all callers
WR2-328 | open | C/Chat.svelte | - | Chat.svelte:401 uses style `clock`, which has seconds; use hours and minutes
WR2-359 | open | RV, FMT | design | RV:1174 always `relative`, FMT:91-96 months; older than a week: `short`

## C) Notes

**Where English text on a German screen comes from**
1. Served by the mock: 023, 107, 179, 225, 230, 238, 313, 351, 379 (056 is a time, not a sentence).
2. Raw wire value or key printed by the client: 097, 107, 141, 196, 210 (`humanizeKey` turns a missing key into an English word).
3. Literals in code: 230, 234 (CleanupView only).
4. The catalogue itself: 092, 200, 312, 318, 323.
- Catalogues: M/*.{en,de}, shared with `pm-operator`, so a key change also reaches its golden tests.
- Guards: `GermanCatalogueTest`, `MessageCatalogueTest`, one `*CatalogueTest` per area; `pm-web-app/src/lib/i18n/catalogue.test.ts`; `pm-web-e2e/tests/text-guard.spec.js` with `helpers/textGuard.js`. The browser guard skips `data-model-text`, chips and code.

**Shared causes**
- `Button`/`ActMenu` hide the reason: 004, 111, 112, 138, 148, 173. 161 differs (sentence in the wrong place).
- Unused, incompatible leave guard: 022, 033. Served `summary`: 179, 351.
- Lookup without values: 031, 130, 136. Unknown error fallback: 062, 152. No not-found pattern: 034, 037, 044, 119, 275, 278.

**One change each (same component)**
- CleanupView: 026, 029, 230, 232, 234, 254, 255, 256, with 373 and 263.
- `+layout` stop banner: 028, 238, 244, 280 (063, 297 in the same file).
- WorkControlPanel + HoldResolutionModal: 082, 124-127, 130, 133, 141, 266, 277, 323, 381; two in sequence if too large.
- WorkingScreen: 178, 187, 191, 295. SystemView: 241, 242, 243, 366, 375, 388, 379.
- ProjectExplorerView: 011, 012, 148, 150, 152, 167, 172. Not-found pages: 034, 037, 044, 278.
- These groups cross the borders of Plans 2, 3 and 4: cut by file, or run the plans in sequence.

**Files most ids touch (my assignment):** mock (engine or scenarios) about 20; CleanupView 10, WorkControlPanel 10, SystemView 9; ProjectExplorerView, DecisionView, SettingsView 8 each; `+layout` 7; `runtime.ts`, M/projects, M/control 6 each; `client.ts`, PlanView 5 each.

**Contradictions**
- 232: proposal loses to the decision. 254: "Release" is now project-only; `system.cleanup.kept.release*` and `cleanup.adoc` need another word.
- 200/312: `texts-and-languages.adoc`:93,99,100 and `GermanCatalogueTest`:43-50 pin "Erneut versuchen"; both must follow the du decision.
- 012 wants its own leaving word, 167 one word per act: settle together. 125 needs one rule for the reason.
- 141 and 124 must follow "Unblock" instead of releasing a hold; `control.pause.where` and `control.end.keep` also still say "hold".
- 276: `README.adoc`:165 lets the stream give up, yet says the notice disappears by itself.

**Findings that are off**
- 042: built; the picture probably shows a start with no earlier connection (inferred).
- 029: not major (PLAN-41 landing). 111: plan settings do pass a reason, it is only hidden. 224: first cause is the mock's key names.

**Must follow**
- Design: `texts-and-languages`, `cleanup(-texts)`, `system(-texts)`, `work-actions(-texts)`, `project-explorer`, `decisions(-texts)`, `starting-work`, `reports`, `consents` in `doc/design/shared`; `view-layouts.adoc`:95, `interaction-affordances`, `components-fields`, `entry`, `onboarding(-texts)`, `machine-settings`, `navigation`, `keyboard`, `process-designer-texts`, `README` in `doc/design/web-app`.
- Tests: the component test beside each view; browser specs system, projects, control, decisions, overview, onboarding, start, reports, error-pattern, navigation, epic-view, decomposition, pairing, stream-resume, text-guard; `pm-operator` catalogue and golden tests; mock runtime tests.
- `Button` is a shared part copied by cui-workflow: name it in the plan that changes it.

**Not checked:** nothing was seen running (266 needs a live look); "unknown" in 095; plan names in 133; the frame in 052; whether the real engine, which is not in this repository, serves the same texts as the mock; other infinitives in the German catalogues beyond those listed (my wide search failed).

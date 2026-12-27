# Findings located in the code: cli-3-plan-overview-reports

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Plans 3, 4 and 11: 109 ids, one line each (39 + 42 + 28). Read only, HEAD 0b08262af. Paths and causes were read in the code; "concluded" marks what I inferred. Nothing was run.

## A) Legend
ROOT = the root of this repository
O = ROOT/pm-operator/src/main/java/de/planmarshall/operator
- App = O/overview/OverviewFullScreenApp.java; OF = O/overview/OverviewFormatting.java; POL = O/overview/ProjectsOverviewLevel.java; PWL = O/overview/ProjectWorkLevel.java; EWL = O/overview/EndedWorkLevel.java
- PVL, PVF, PCL, WAL, CHL = O/planview/ PlanViewLevel, PlanViewFormatting, PlanCompletionLevel, WorkerActivityLevel, ChangesLevel (.java)
- EVL, EVF = O/epicview/ EpicViewLevel, EpicViewFormatting
- TL, RL, TVS, TSD, TKR, GL, STY = O/tui/ TuiLayout, RowLayout, TuiViewStack, TuiScreenDriver, TuiKeyRegistry, Glyphs, Style
- PC, EC, SC, NC, CL, DC, RC, FC, QC = O/ PlanCommand, EpicCommand, StatusCommand, NeedsCommand, CleanupCommand, DecomposeCommand, ReportsCommand, FindCommand, QuestionsCommand
- EDD = O/EpicDecompositionDialogue.java; RD = O/ReviewDialogue.java; CN = O/ConsoleNotice.java; CSB = O/ConsoleStatusBlock.java; LR = O/LoadRefusal.java; CCC = O/ConfigCleanupCommand.java; CLI = O/ClientCommand.java; SP = O/StartPrompt.java; RAD = O/RuntimeActDialogue.java; RTC = O/RuntimeCommand.java; CRED = O/CredentialsCommand.java; PMO = O/PmOperator.java; PMC = O/PmConsole.java; OS = O/OperatorStyle.java
- SYL, SYV, SYC = O/system/SystemLevel.java, O/system/SystemView.java, O/SystemCommand.java; RPL = O/reports/ReportsLevel.java; PEL = O/projects/ProjectsExplorerLevel.java; CP, SD = O/dialogue/ChoicePrompt.java, StateDialogue.java
- API = ROOT/pm-api/src/main/java/de/planmarshall/api; MSG = ROOT/pm-api/src/main/resources/messages (`<name>.en` and `.de.properties`)
- MOCK = ROOT/pm-mock-runtime/src/main/resources/scenarios (engine: ROOT/pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java)
- BND = built by the new design

## B) One line per id

### Plan 3
001 | open, BND | PC, PVF, MSG | - | PC:679 printProcessTree never reads tokens/components; print by phase and role as PVL:625 does
002 | open, BND | PC, PVF, MSG | - | PC:917, PVF:144 test only noneYet; use API/process/ProcessTokens.notMeasured and tasksMeasured
007 | replaced | PVL, PC, App, MSG | api, mock | time.adoc sentence: state, time, cause below; today PVL:574, App:1035, PC:679
008 | open | App | - | App.planOpenSelected sets the pending answer (App:533); use App.openPlanWaitAct, hold first
009 | open, BND | App, PVL, PC, API/process/ProcessTree | api, mock | App:969 reads with ended=null; ProcessTree has no outcome or end: serve and show
018 | open | OF, EC | - | OF:1089 HELD/LANDING_FAILED prefers the epic; plan first, hold act per design
019 | open | DC, EDD, MSG | - | DC:90/132 only print; EDD exists but is reached only from menus; mark failing plan
020 | open | RD, MSG | mock | RD:111 no open item goes straight to finish(); print title, count, decided items
040 | done | - | - | CN:909-924 onEpic plus command(); landed with #980 (7f0654b5a)
051 | open | App, EWL | - | App:621-631 opens nothing without a project; push the empty ended level
052 | open | EWL, App, MSG | - | EWL:154 ignores hasOlder; add an "older" row, loading only at G/scroll today
053 | open | MSG overview.de | - | overview.de:106,109 both "abgebrochen"; give aborted its own word, align with :99
054 | open | TL, EWL | design | TL:93/721 details only from 100 columns; 15-overview leaves them out below 100
055 | open, BND | PVL, App, PC, EVL, EC | - | PVL:574, PC:679, EVL:661, EC:353 title twice or id only; one title head
056 | open, BND | EC, EVL, EVF, MSG | api, mock | EC:353, EVL:664 count new findings only; count the needs list
057 | open, BND | PC, PVF, MSG | - | PC:923-925 floor=false for the parts, unmeasured count dropped; use one formatter
058 | open | EC, EVL, EVF, MSG | mock | EC:499, EVL:615 reuse label "Tokens"; name the sum and the unmeasured plans
107 | open | PC | - | PC:1750 hold id and --act required; make both optional, open HoldDialogue
108 | open, BND | PVL, PC | mock | process says running while actions say pausing; take pausing from either, one answer
109 | open, BND | App | api, mock | App:1403 offers ended menu only if isEnded(); same cause as 009
110 | open | WAL, CHL, PCL, PC | - | WAL:276, CHL:117, PCL:62 build own paths; share the plan view's path
111 | open | PC, PCL, MSG reports | mock | PC:1637/1696 no separator, waste reasons shown for unmeasured tasks; separate both
148 | open | EC, OF, SC | - | EC:134 cuts every line at 80; wrap, command on its own line
149 | open, BND | EC, EVL, MSG | api, mock | epic plans without state and time (EC:403); time-places#served
150 | open, BND | EC, EVL, MSG | api, mock | epic head without phase, start, duration (EC:353, EVL:659)
151 | open | EC, MSG operator | - | EC:96 `all` is never read; remove the option
152 | open | EC, EVL, MSG | mock | EC:499 plan total and listed plans differ; name the missing ones
153 | open | DC | - | DC:382 index restarts per workstream; EDD:396 already numbers through
154 | open | RD | - | RD:725 yes_no text already ends in the mark, SP.askRaw:250 adds another
215 | open | POL, OF | mock | POL:508/540 skip waiting_for_you; band it when the needs list lacks it
266 | open | PC, PCL, MSG reports | - | PC:1474 always passes phase "refine"; use deliverables_none_no_phase; PCL:113 shows nothing
267 | open | App, MSG | mock | App:4494 silently falls back plan, epic, project; say so in the status row
268 | open | PC | - | PC:1603 showTokens branch prints the total without a label
269 | open | MOCK reports-and-system | mock | mock serves input_tokens, cache_read_tokens (:250); API/report/TokenComponentRecord and web read input, cache_read
337 | replaced | POL, MSG overview | api, mock | decided "paused by you 31 min"; today POL:563 pausedReason
351 | open, BND | PVL (cell: TSD) | - | PVL:245/428 path appends the plan label for the head row; stray cell is 080
386 | replaced | PC | - | design: Tokens line has no time, times stand in Ran; PC:1390 passes `ran`
387 | open | API/report/TokenFormat, PC, PVF, EVF | - | TokenFormat.formatSplit scales each part alone; take the total's unit; web check needed
395 | open | CN, MSG operator | - | CN:688 plan hold prints leadingCount; print the reason for a plan

### Plan 4
003 | open | TVS, POL, App | - | TVS:68 filters rows already cut by POL.layoutBands; filter POL:352 bandRows first
004 | open | App, TSD | - | App:1617 runVerb, TSD:714 suspendFor redraws at once; wait for a key
059 | open | TL, TVS, TKR | - | TL:481 footerText and TL:510 pinnedLines know no editing state; add its keys
060 | open | TVS, MSG | - | TVS:68 empty result adds no row; add message plus "Esc clears the filter"
061 | open | POL | - | POL:417 bandLimits gives equal shares; redistribute unused rows
062 | open | POL, App | - | POL:673 returns the openable band heading; start on the first need
063 | replaced | OF, POL, RL | - | needs-and-find: question leads and gives way, age never cut; OF:782-825, RL:77
064 | open | NC, OF, POL, MSG | - | NC:147 numbers served order, POL by group; NC:158 prints the hint in a shell
065 | open | POL, MSG | - | POL:472 counts groups and needs together; count needs
066 | open | POL | - | POL:709 numbers single needs beside numbered groups; one numbering
067 | open | OF, RL, MSG | - | OF:565 empty subject, so RL:432 drops scope and age; give machine needs a subject
068 | open | App, TKR, MSG overview | - | App:3130/3145/3190/3240 only jumps; open it; overview:154 becomes "what needs you"
069 | open | OF | mock, api | OF:1121 link names no decision, so `questions`; serve the address
070 | replaced | OF, POL, RL | - | age keeps two units and is never cut (PLAN-43); POL:819, OF:853 use 6 columns
071 | open | QC | - | QC:213 Display.eventTime gives a clock time; print the age as needs does
072 | open | POL, RL | design | POL:527 off track only from 120; design row at 80 does not place it
073 | open | POL, App | mock | POL running rows, App:1237 count detail.plans only; add the epics' plans
074 | open | PVL, PVF | design | PVL:768 taskFacts puts off track last; new task row does not place it
075 | open | POL, MSG overview | - | POL:330 always offers `plan add --project`; with no project `project add <path>`
076 | open | PWL, SC, MSG overview | - | PWL:355 need "landing" plus text overview.landing.unit; drop the kind
077 | open, BND | RL, EWL | - | RL:53 STATE_COLUMNS 12 cuts "zusammengeführt"; column as wide as the longest
078 | replaced | RL, PWL, POL, PEL | design | 15-overview grid gives columns to work; explorer keeps the single-space line
079 | replaced | PVL, RL | engine | the route replaces the tree; today PVL:799, RL:604
080 | open | TSD | - | TSD:573 no reset on selection change; diff leaves last cell (concluded)
081 | open | App | - | App:1384 default branch has no overview actions; reuse openPlanActions App:1483
082 | open | POL, App, TL | - | POL:330 joins sentence and fix in one leaf; two message rows, see 352
083 | open | LR, App, MSG error | mock | LR:86 joins title and cause; one short line with the cross
084 | open | SC, MSG overview | mock | SC:578 text names no project; use a project text, unknown project refused
085 | open | PWL, MSG | - | PWL:128 empty row only if epics are empty too; say it for plans
112 | open | PVL, PVF | api | not built; design keeps it, in a step's details (PVL:840)
113 | open | WAL, App | - | WAL:379 details repeat the whole line; show only the cut rest, else no open
114 | open | TL | - | TL:790 and TL:742 both inverse; drop the row's while a menu is open
171 | open | PEL, RL | - | PEL:353 facts are one run, cut inside; RL drops whole facts instead
172 | open | PEL, RL | - | PEL:355 factsReserve covers only the need words; shorten the name with the ellipsis
270 | open | PC, PCL | mock | PC:1407, PCL:104 print served word ended(); compute from the end time
271 | open | SYL, App, TKR, MSG system | - | App:2567 swallows the cause; SYL.unavailable plus SYL.footer; keep refusal, only r and q
301 | open | PMC, FC, MSG overview, operator | - | PMC:923 hint names no keys; FC choose "or q to leave" becomes "q) leave"
302 | replaced | OF, NC, POL | - | column order as 063; bold number and act still missing in NC:147
338 | open, BND | PWL | - | PWL:282 appends PR last; design order is phase, PR, then times
339 | open | SC, MSG overview | - | SC renderEndedOverview passes project "all"; add a text without a project
352 | open | TL, TKR, TVS, POL, PWL, EWL, EVL, CHL, WAL, RPL, SYL | - | messages are selectable TuiRow.leaf; add a message row kind and footer
396 | replaced | CSB, MSG operator | mock | block becomes "need you, the longest for ..."; CSB:134 drops the breakdown

### Plan 11
038 | open | CL, MOCK, MSG | mock | CL:1023 "more" counts plans only; mock serves no items for other kinds
098 | open | FC, API/overview/FindMatch, mock engine | api, engine, mock | FC.titleOf drops places without a title; FindMatch has no pull request
099 | open | TL, TKR | - | TL:470 footer is one plain string; style each key bold
100 | open | POL | - | POL:819 groupRow uses plain segments; role PLACE
101 | open | GL, STY | design | GL.FALLBACK: running `\|`, paused `\|\|`; choose another sign (PLAN-43 left it open)
283 | open | RPL, App, MSG | - | App:817 reads page 1 only, RPL:78 counts older; add a row that loads them
284 | open | RC, MSG reports | - | RC:129 same hint with --older; name the ids shown
285 | open | RPL, TL, RL, RC | - | TL:60/63 fixed widths, RL:354 pads, then RL:892 cuts; widths from content
286 | open | PC, PCL, MSG reports | design | PC:1509, PCL:147 never print API DecisionRecord.answer; add it
287 | open | CL, MSG | mock | CL:996 prints durations only when served at the top; add the three commands
288 | open | CL | - | CL:529 counts listed items; use job.summary()
289 | open | CCC, MSG | - | CCC:171 merges and loses the origin; keep it per kind, print "from machine"
290 | open | TSD | - | same as 080: root rows stay six, details shrink, no reset (concluded)
291 | open | SYC | - | SYC.printSnapshot states the lifecycle first only; repeat it in the footer line
292 | open | CLI, MSG operator | - | CLI status prints operator.client.none alone; help lists no ids; verb becomes `harness`
346 | open | TL, STY, OS, CSB | - | STY.paint and TL:875 colour without bold; `!` for a need gets both
347 | open | TKR, GL, MSG shortcuts | - | TKR:138 arrows become ^v in ASCII; words "Up/Down" there
348 | open | PWL, SC | - | PWL:362 Role.DANGER on the `!`; use ATTENTION
358 | open | WAL, PC | - | WAL:358, PC:649 print the warning unpainted; use OS.paintWarning
359 | open | RTC, CL, DC, CRED, ActionSupport, ConfigAspectRun, MSG | - | CL:397, DC:148, CRED:485 unpainted, RTC:254 no mark; one success-line helper
383 | open | PMO | - | PMO:405 leaves picocli's AUTO, which is off with NO_COLOR; bold-only scheme
384 | open | SP, SD, CP, CRED, WorkActionDialogue, RD | - | SD:1261-1271 bolds step part or all, others plain; one title helper
385 | open | SP, CP, RD, WorkActionDialogue, StartDialogue | - | SP:250 paints the whole question, SP:283 nothing; bold only act and [Enter]
390 | open | App, RPL | mock | App:2608 and App:4460 both replace the level; race unproven; one applied page
391 | open | CL, MSG operator:901 | - | CL:986 printJob prints the act note on a listing; print it on acts only
392 | open | RAD, CP | - | RAD:204 STOP uses ATTENTION, which paints only a glyph; use PLACE, question only
393 | open | GL | design | GL.FALLBACK maps the plan sign and the check both to `+`; new sign in 03-dialogues
394 | open, partly BND | GL, PVL, EVL, RPL, EWL, OF, CL | design | running work loses it by the grid; RPL:59, OF:49, CL:1517 remain

## C) Notes
1. Shared causes
- Missing ended facts: 009, 109. ProcessTree has no outcome/end member; runtime.next needs it, or read the ended page.
- Routing hold / decision / command: 008, 018, 068, 069, 107 (App.openPlanWaitAct, OF:1078-1165).
- Selectable message rows: 060, 075, 082, 085, 271, 352. Build the row kind first.
- Overview bands: 003, 061, 062, 065, 066, 100, 215 (073 beside them). Needs row in POL, OF and RL: 063, 064, 067, 069, 070, 302.
- Screen diff without reset: 080, 290 and the cell of 351. One change in TSD.renderIfChanged; prove it with a failing test first.
- Token text: 001, 002, 057, 058, 152, 387. Completion report, printed and level: 111, 266, 268, 269, 270, 286, 386.
- Epic view, printed and level: 055, 056, 058, 148-152. Title and prompt weight: 384, 385, 392. Bold in STY/TL: 099, 100, 346.
2. Must be one change each
- 075 + 082; 009 + 109; 063 + 067 + 070 + 302; 061 + 065 + 066; 002 + 057 + 001; 056 + 149 + 150; 171 + 172; 384 + 385 + 392; 019 + 153; 020 + 154; 101 + 393 (one ASCII table).
- Head of the plan view: 007, 009, 055, 108, 351. State columns: 072, 077, 078, 338.
3. Files most ids touch (ids in B, approximate): App 19, MSG about 45, PC 18, POL 17, OF 10, EC 9, PVL 11, EVL 8, TL 9, RL 10, CL 6, SC 5, TSD 4. App, POL, PC and RL cross Plans 3 and 4: do not run those two in parallel. Plan 11 meets Plan 4 in TL, POL, PWL, TSD, RPL and SC.
4. Contradictions
- 054 wants the reason at 80 columns; 15-overview leaves details out below 100. plan-overview.adoc:149 draws the reason in the row. Needs a design answer.
- 072, 074: the design does not say where "off track" stands at 80 columns or in the new task row.
- 078: solved for work, but the explorer keeps the joined line by design.
- 070 against the decision of two units; 007's wording against time.adoc. The decisions win.
- 387 also changes the web's own token texts if the rule is applied there; I did not check the web side.
- 292 names `client`; the verb is to become `harness`, which was decided to run alone. Do it there or after it.
- 19-actions still draws the epic head with the id while its text says the title (055).
- 101, 393, 394: the client follows 03-dialogues.adoc:350-462, so the design changes first.
5. Findings partly wrong or outdated
- 019: the dialogue exists (EDD, from the act menu and the start); only the verbs `epic decompose` and `epic review` do not open it.
- 153: right for the printed form only. 290: the grouping is not at fault, the redraw is.
- 269: a mock fault, not a client fault. 108, 215: the mock's two answers contradict each other.
- 390: seen in one of seven captures; the code sets head and list from one level, so the cause is open.
6. Also due with the first overview plan: `WorkActionsClient.epic` reads with runtime(true), and `reports open` marks a report without detail as read (both noted in epic.md).
7. Must follow
- Tests (ROOT/pm-operator/src/test/java/de/planmarshall/operator): PlanCommandTest, PlanViewCommandTest, PlanViewFullScreenTest, planview/*Test, EpicCommandTest, EpicViewFullScreenTest, epicview/*Test, NeedsCommandTest, NumberedNeedsTest, NeedsItemCommandsTest, overview/*Test, tui/{TuiLayout,RowLayout,TuiViewStack,TuiScreenDriver,TuiKeyRegistry,FooterDesign,Glyphs,Style}Test, AsciiOutputTest, StatusCommandTest, ReportsCommandTest, ReportsPrintedWidthTest, reports/*Test, CleanupCommandTest, SystemCommandTest, system/*Test, FindCommandTest, QuestionsCommandTest, DecomposeCommandTest, ReviewPromoteEditTest, RuntimeActDialogueTest, ClientCommandTest, ConsoleNotice*Test, CatalogueReferenceTest; pm-api tests of TokenFormat, FindMatch, ProcessTree.
- Transcripts (ROOT/pm-operator/src/test/resources/transcript): plan-view, control-epic, status, console-status. Capture sets (.../screen-captures): baseline, states-work, terminal-console, console-notices, colour-rule and its allowlist.
- Design (ROOT/doc/design): terminal-client 03, 04, 05-08, 13, 15, 16, 17, 19, 22 (both), 24, 25, 26; shared plan-overview, completion-report (:32), 24-reports.adoc:155 (286), needs-and-find, cleanup, texts-and-languages.
8. Not checked: no test, build or client run and no pictures opened; the web client; which runtime.next fields the engine will serve; whether the default cleanup answer of the mock lacks `durations` (287, concluded from CL:996); why the mock's explorer and find answers lack titles (098); exact counts in point 3.

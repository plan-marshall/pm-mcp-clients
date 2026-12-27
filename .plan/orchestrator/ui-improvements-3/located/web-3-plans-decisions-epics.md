# Findings located in the code: web-3-plans-decisions-epics

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Read-only pass over all 76 ids of Plans 5, 6 and 7 (33 + 31 + 12). Result: 74 open, 2 replaced (090, 228), 0 done. Evidence comes from reading code, messages, design and mock scenarios; no test, build or browser was run. The id set matches `clusters.md`, one line per id.

## A) Legend
Root: the root of this repository; L = pm-web-app/src/lib
- Views (L/views/*.svelte): PV PlanView, OV OverviewView, EV EpicView, DV DecisionView, ED EpicDecompositionView, CR CompletionReportView, PX ProjectExplorerView, IB InboxView, RV ReportsView
- Components (L/components/*.svelte): WCP WorkControlPanel, WLC WorkListColumn, HM HoldResolutionModal, FR FlowRail, NN NodeNarrative, BC BuilderCheckList, SL StatusLabel, FI FilterInput, RG RadioGroup, CG CheckGroup, FM FindingsReviewModal, CH Chat, CT ChatTranscript, TU ChatTurn, PC ProposalCard, CO Compose, PSM PlanSettingsModal, IMF IdentityMarkField, IMC IdentityMarkChoice
- Templates (L/templates): SC SideColumn, OP ObjectPage. Shell (L/shell): AS AppShell, NR NavRail, TB TopBar
- TypeScript: PN L/utils/processNode.ts, RD L/utils/reportDetail.ts, CN L/navigation/chain.ts, AT L/stores/attention.ts, CS L/chat/store.ts, BY L/actions/byState.ts, CL L/api/client.ts, IM L/display/identityMark.ts
- MSG(x) = pm-api/src/main/resources/messages/x.{en,de}.properties; API = pm-api/src/main/java/de/planmarshall/api; MOCK = pm-mock-runtime (engine and scenarios)
- [ND] = built by the new design (time.adoc, time-places.adoc, plan-route.adoc)

## B) One line per id

### Plan 5 (33)
008 | open [ND] | PV, WCP, WLC, MSG(plan_view) | mock | PV:2459, 2762 print bare phase_state; use the time.adoc sentence, explain Start
076 | open (the design keeps the banner, does not repair it) | PV, MSG(plan_view) | - | PV:586-590 drops the task id, banner 2824-2833 has no link; name and link the task
078 | open | OV | - | OV:1606-1613 off track drawn as state dot; use warning icon and text
121 | open (head sentence [ND], hold block not) | WCP, PV, HM | - | WCP:626-627 opens the dialog on load; show hold as first block, no automatic dialog
129 | open | WCP, PV, EV | - | WCP:1057-1058 notice sits in the acts slot; move to a status line above the view
229 | open | CR, MSG(overview) | - | `overview.ended.outcome` has no `failed`, reads "ended"; CR:102 has no failed icon; add both
315 | open | PV, MSG(plan_view) | - | PV:2516, 2899 "so far", 2561, 2655 "No activity entries yet"; wording for ended plans
064 | open | OV, PX, EV | - | OV:845-856, PX:970-985, EV:589-591 colour cancelled/abandoned danger; make neutral
069 | open | WLC | - | WLC:133-146 paused is attention, `waiting_for_you` falls to neutral; use shared tone table
101 | open (row and word [ND]) | PN | - | PN getNodeStateIcon defaults not_taken to `state.dot`; use "–" (plan-view.adoc state table)
151 | open | PX | - | PX:1490-1491 hard-codes `tone="running"`; take the state's tone
288 | open | SL | - | SL `.status-label--fixed` aligns start, 8 px dot in 20 px line; centre on first line
122 | open | WCP, HM | - | WCP:987 passes `holds[0]` only; list every hold
123 | open | HM, MSG(control) | - | HM title by kind, sizes without unit, empty labels; cause as title, bytes, labels, "Unblock"
142 | open [ND] | HM, CL, MSG(control) | - | CL:1120 HoldRecord lacks `awaited`, already served; show waits, expected time, PR link
065 | open | FI | - | FI:91-95 shows count without a query; show only with text, keep the live region
080 | open (short state [ND]) | WLC | - | WLC lists the project's plans; add epic head and workstreams from the epic resource
086 | open | WLC | - | WLC holds active work only; pin and mark the open ended/staged object
100 | open | OV | mock | OV:256 keeps ended rows and mock serves one; drop from list and count
102 | open | OV, MSG(overview) | - | OV:1344-1350 filters loaded page silently; add sentence like `report.filter.loaded_only`
103 | open | OV, CN | - | OV:1310-1324 no way back; CN buildOverviewChain ignores ended mode; link the project
264 | open | AS, NR, TB, templates | - | AS:136, 174, NR:214 `min-block-size:100vh`; bound the shell, scroll the content only
305 | open [ND] | PV | - | PV:1761-1770 needs selectedNodeId, null at task level; select the task's part
314 | open | OV | - | OV:1799-1802 alongside landings drawn outside the filter; filter them too
081 | open [ND] | PV | - | PV:3357-3371 overflow hidden on stacked panels; each side scrolls, route alone when narrow
084 | open (its place [ND]) | NN, CL, API | engine, api, mock | ProcessNode carries no unit/level; serve both, add "Open in the designer"
089 | open | BC, CL, API | engine, api, mock (answer only) | BC:33 sorts operator last, bare marker; operator first, name the recommended answer
090 | replaced | - | - | epic.md, From the landing of PLAN-43 (cause was PV:1401-1411)
303 | open [ND] | FR, PV | - | PV:1837 passes a bare count to FR; say "16 tasks" (designer uses FR too)
074 | open (plan fold [ND], epic line not) | PV, EV, MSG(plan_view, epic_view) | - | PV:2898-2916, 3008-3018, EV:1121-1130; real disclosure above its content, no loose "·"
096 | open | EV, MSG(epic_view) | mock possibly | EV:1134-1142 lists only served plans, no links; list all, link, "Hide" label
228 | replaced (duration part) | - | - | epic.md, PLAN-43 landing; "workers, models" half needs a check, see C
360 | open | CR, MSG(reports) | - | CR phase table has no head, waste in mono; use one DataTable form

### Plan 6 (31)
010 | open | DV | - | DV:1084, removeDecision 1602-1621 jumps to successor; keep the closed one, next on click
117 | open | DV, MSG(decisions) | - | DV:1049, 2202 outcome stands above next head unnamed; name the decision it belongs to
118 | open | DV, MSG(decisions) | mock possibly | DV:1050-1067 no title, optionLabelOf (867) falls back to id; carry title and label
120 | open | DV | - | DV:1573-1588 and 1089-1118 set no outcome; use existing `decision.outcome.rethink`
226 | open | RD, RV, DV | design (plan A of PLAN-43), mock/api | RD:46-47 loses the id, RV:1111-1112 opens the list; open that closed decision
036 | open, partly done | AT, IB | mock, api (title, N-1) | AT:270 title is the plan's, 284-291 plan mark; decision's title and mark
106 | open | DV | - | DV:571, 595, 2161 repeat project and plan; say once, let the title wrap
108 | open | DV | - | DV:1801-1808 adds the same band to each option; once per part
109 | open | DV, MSG(decisions) | - | DV:1810-1814 names recommending role as every voter; use the vote's role or none
110 | open | DV, RG, CL | - | CL:1515 QuorumVote lacks served `reason`, votes never drawn; show votes with reasons
113 | open | DV, MSG(decisions) | mock | DV:2606-2612 always offers none_fits; only where a role asked (decisions.adoc#outcomes)
115 | open | DV | - | DV:2227 PhaseLabel draws nothing for "descriptions"; show the setup step's word
317 | open | DV, MSG(decisions) | - | DV:559-564 raw "plan fix-relay", 2249-2265 colons and wide grid; mark, title, KeyValue
114 | open | DV | - | DV:2338 draws all parts; one at a time with answers so far (decisions.adoc#parts)
140 | open | DV; passages: CL, API DecisionInterpretation | api, engine, mock (passages only) | DV:2487-2503 hides own words after read-back; keep them beside the reading
316 | open | DV | - | DV:2378-2404 recommendation precedes options at 2406; put it below
319 | open | RG, CG | - | RG marker inline and `auto-fill` minmax 240; marker below the label, auto-fit
387 | open | DV, MSG(decisions) | - | DV:2573-2580 calls submitDecision (1518) at once; restate with `decision.confirm`
009 | open | FM, MSG(control) | - | FM edit panel uses `control.review.instruct_plan`; own key naming the finding
131 | open | FM | - | FM edit panel follows the drop field, edit() moves no focus; open at item, focus
327 | open | FM, CL, MSG(control) | mock (L3-1) | FM:121, 146, 376 read `state`; use `disposition`, hide "accept remaining" at 0
329 | open | FM | - | FM cards have border plus line, `list-rows` inside dl; one flat list form
382 | open | EV, FM | - (contract for an item as chat subject unchecked) | EV:942 openReviewChat ignores itemId, draws after modal; Chat inside the review
032 | open | SC, CH, CT, OP | - | SC body height unbounded, so CT log never scrolls; bound it, CT follow logic exists
143 | open | CS, CT, PC | - | CS:700-711 overwrites the only `chat.proposal`; keep the old card as "replaced"
144 | open | TU, CT, CL, API | api, engine, mock (or design change) | CT passes localDevice to every operator turn; serve the turn's device
145 | open | CH, PV, EV, DV | - | CH:410-436 `references` prop is passed by nobody; pass tasks/files, list below field
324 | open | SC, CH, TU, CO | - | SC:44-46 own row for Hide, TU meta row always reserved; join rows
325 | open | DV | - | DV:391-393 title is the id, 2561-2604 chat acts stay; use title, hide while open
326 | open | PC, MSG(chat area) | - | PC repeats `proposal.summary`, no epic-told line; say once, add the line
330 | open | PC, MSG(chat area) | - | PC folded line and ChatStatusCard say the same; one line with "accepted:"

### Plan 7 (12)
007 | open | ED, CL, API DecompositionResource | mock, api (intent, deliverables, sources) | ED omits served `objective` (CL:2388), `description` (CL:2397); show them, add Chat
098 | open | CN, ED | - | CN:388-392 returns buildEpicChain, whose last segment is the epic; append Decomposition, epic title
139 | open | EV, OV, ED | - | EV:555 opens decomposition at once; ask for the instruction first (ED:271 dialog exists)
311 | open | ED | - | ED label, `conflictsFor` line and banner repeat the reason; say it once
066 | open, mostly [ND] | OV | - | OV:1747-1755 shows counts only; running_since, plans_done, plans_total are already in ActiveEpicSummary
093 | open, "paused by you" [ND] | EV, MSG(overview) | - | EV:629 'none' gives '', 575 bare paused; use existing `overview.epic.waits.none`
134 | open | WCP, EV, BY | - | WCP noticeFor (757-782) returns '' for next; use unused `control.epic.next_none`
309 | open | OP, EV | - | OP `.object-page__head` flex-wrap pushes the acts away; fix their place (every head)
091 | open | EV | - | EV:241 opening a plan leaves a list column, nothing beside; draw the plan
310 | open | EV, MSG(epic_view) | api/mock (raw string) | EV:1219-1228 no gap, `alongside_landings` printed raw; use OV's displayUnit
128 | open | PSM, WCP, CL, MSG(control) | api, mock (inherited value) | PSM spans have no columns, PlanSettingsValue no inherited value; table with origin
132 | open | IMF, IMC, IM | mock/design (missing project mark) | IM epicMarkOf returns null without a project mark; say what is missing, rename group

## C) Notes
Shared causes
1. New plan head and route settle or absorb 008, 081, 101, 303, 305 and parts of 074, 080, 084, 121; time-places settles 142, most of 066, part of 093. Do not repair these on the old PlanView first.
2. Tone tables are copied in PV, NN, WLC, OV, EV, PX and CR. One shared table settles 064, 069, 151 and part of 229.
3. The DV successor/outcome path settles 010, 117, 118, 120.
4. Bounding SC settles 032 and the base for 324. 264 is the same kind of fault in the shell and touches every view: give it to the shell plan, before 032 and 081.
5. FI alone settles 065 in OV, EV, DV, PX, RV; SL alone settles 288 everywhere.

One change each, same component rewritten
- DV: 010, 106, 108, 109, 110, 113, 114, 115, 117, 118, 120, 140, 316, 317, 325, 387 (16 ids), with 319 (RG). 226 follows plan A.
- FM: 009, 131, 327, 329, 382, together with L3-1, since FM and CL:1036 still read `state`.
- Chat: 032, 143, 144, 145, 324, 326, 330. Holds: 121, 122, 123, 142; 129 shares WCP.
- ED: 007, 098, 139, 311. WLC: 069, 080, 086. OV: 064, 066, 078, 100, 102, 103, 314.
- PV: 008, 074, 076, 081, 303, 305, 315. CR: 229, 360.

Ids per file, lead or shared: DV 18, EV 11, PV 10, OV 9, FM 5, WCP 6, WLC 4, CL 9, HM 4, ED 4, PC 3, CR 2.

Contradictions and decisions
- 123 and all hold wording: "Unblock" lifts a hold, "Release" only gives up a project, own act is "pause".
- 113 leaves two ways open; decisions.adoc#outcomes decides: not offered where no role asked.
- 101 is no conflict: "○" is not reached, "–" is not needed.
- 228: the epic replaces the whole id with the report section Time. Its second half, the count of workers and models under Tokens, is not about time. Ask whether it is meant to fall too.
- 139 and 007 both change the way into ED, and 121 and 129 both move things out of WCP's acts: fix the order.
- 076 stays necessary: the new design keeps the banner in the attention region, and plan-overview.adoc still demands the way to the task's activity.
- Wrong findings: none proven. 036 is partly outdated: IB already shows the decision id and names the act.

Needs from outside the web app: engine for 084, 089 (answer), 140 (passages), 144; api or mock for 007, 036, 100, 113, 128, 226, 310. The web-only half of 089 and 140 can go first.

Tests to follow (under L unless named)
- views/: PlanView, OverviewView, EpicView, DecisionView, EpicDecompositionView, CompletionReportView, ProjectExplorerView, InboxView, ReportsView (.test.ts)
- components/: WorkControlPanel, WorkListColumn, HoldResolutionModal, FlowRail, NodeNarrative, BuilderCheckList, StatusLabel, FilterInput, RadioGroup, CheckGroup, FindingsReviewModal, ChatTurn, ProposalCard, Compose, PlanSettingsModal, IdentityMarkField; also navigation/chain, stores/attention, actions/byState, display/identityMark, utils/processNode, templates/ObjectPage. I found no test file for reportDetail or SideColumn.
- pm-web-e2e/tests: plan-view, overview, work-list, decisions, chat, epic-view, decomposition, control, reports, inbox, column-window, identity-marks, text-guard, theme-readability (.spec.js). A first test on `typical-run` needs state routes in `scenarioMockFetch.ts`, which serves none.
- MSG changes touch pm-api's catalogue tests; mock changes its FixtureConsistencyTest and ScenarioStateContractTest.

Design documents to follow: shared/ plan-view, plan-overview, epic-view, work-actions, decisions, completion-report, starting-work; web-app/ plan-view-interaction, chat, components-tags, navigation, view-density-and-filtering.

Not checked
- Nothing was seen in a browser; layout ids (264, 288, 309, 310, 319, 324, 329) are judged from CSS only.
- 132: why the letters read "HR". 096: whether the mock lacks plans or serves them unmeasured. 118: whether a wrong option id comes from the mock. 382: whether the chat contract accepts a review item as subject.
- 326, 330: exact catalogue file of the chat keys. 264: which templates besides those using `--view-band-block-size` (PV, EV, OV, WLC, tokens.css) must change.
- Terminal client: not looked at, though MSG changes and L3-1 reach it. Line numbers are of HEAD 0b08262af; PLAN-40 and PLAN-UI3-1 are running and may move them.


# Findings located in the code: web-1-layout-pairing-look

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Plans 1, 12, 13 located at 0b08262af. 104 ids: 98 open, 5 replaced (040 071 072 075 083), 1 unclear (374), 0 done. Everything comes from reading code; nothing was run or rendered. "probably" marks an inference.

## A) Legend
Paths are under `pm-web-app/src/` unless noted.
- V = lib/views, C = lib/components, S = lib/shell, T = lib/templates, O = lib/views/onboarding, ST = lib/stores, CSS = styles
- Views: OV = V/OverviewView, PV = V/PlanView, EV = V/EpicView, PX = V/ProjectExplorerView, RP = V/ReportsView, CR = V/CompletionReportView, DV = V/DecisionView, SY = V/SystemView, SE = V/SettingsView, SV = V/StartView, PO = V/ProjectOnboardingView, PD = V/ProcessDesigner (all .svelte)
- RT = ST/runtime.ts
- MSG = `pm-api/src/main/resources/messages/*.{en,de}.properties`. "api" in the needs column means this module (packs only).
- MOCK = `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`

## B) One line per id

### Plan 1
001 | open | OV, PV, EV, C/WorkListColumn, T/TriagePage, T/columnWindow.ts | design | C/WorkListColumn (280px), PV:3219, OV:1867 fixed columns; put all three on the column engine
054 | open | PV, EV, OV, T/GapStrip | - | GapStrip is drawn only by TriagePage; comes with 001
077 | open | OV | - | OV:2181-2214 stacks sidebar and main; one column with Up
087 | open | PV | - | PV:3637 `.object-page{flex:1 1 auto}` also stretches the compact head; restrict it, scroll per column
116 | open | DV, C/Button | - | DV:2944-2966 actions do not wrap, Button is nowrap; let both wrap
135 | open | PV, EV, T/ObjectPage | - | PV:2743 side chat measured after the fixed 280px list; engine shares the width (001)
294 | open | PX | - | `.projects-list` has no side padding, window gap is 0; add column padding
003 | open | OV, CSS/lists.css | - | OV:2111-2166 fixed table, min-width 680px; labelled rows below container width
025 | open | CR, C/DataTable | - | CR:689-709, 921-946, 983 tables and waste grid break words; labelled rows by container query
027 | open | SY, C/DataTable | - | SY:635, 657 tables scroll without a sign; labelled rows when narrow
183 | open | O/AutoResultScreen, O/screens.css | - | Phone list exists (screens.css:190ff); value/label shrink and break; stack label over value
236 | open | SY | - | SY:1453 two columns, stacked only at 767 viewport; use a container query
342 | open | PX | - | PX:2152-2177 `.ended-row` nowrap without icon; two lines plus KindMark
005 | open | C/ActMenu, C/RowMenu, C/ActionBar | design | ActMenu `inset-inline-end:0`, `place()` vertical only; flip to the side that fits
137 | open | DV, C/Button | - | DV:2606-2612 `none_fits` in a nowrap Button; allow wrapping
166 | open | C/SourceList, C/ActMenu | - | `.source-list__add` is full width, menu at its end; shrink to the trigger
289 | open | MSG overview.de:64 | api | Placeholder too long; "Kennung, Titel oder PR-Nummer"
308 | open | EV, C/Button | - | EV:1078 repeats the next plan of the button; drop text, wrap label
321 | open | MSG operator.de `control.hold.act.abort_plan`, C/HoldResolutionModal | api | Shorten to "Brich den Plan ab…"
335 | open | PX | - | PX:2108 identity flex-wrap; keep star and menu in a no-wrap group
348 | open | O/screens.css, C/Button, MSG onboarding.de:365 | api | nowrap Button in WizardFooter; let it wrap
354 | open | SE | - | SE:2137 `.form-footer` grid squeezes the line; put it above when narrow
363 | open | RP, MSG `report.filter.placeholder` | api | Five nouns in the placeholder; shorten
006 | open | C/PlanChanges, lib/utils/shortenMiddle.ts | - | `.change-path` cuts the end, binary shows no path; shorten middle, keep file name
038 | open | S/TopBar, C/Breadcrumb | - | Ellipsis on inline-flex links does nothing; only `id` crumbs shortened; shorten all middle
079 | open | C/RowLink, OV | - | Tags squeeze the nowrap title; title first, facts on line two
104 | open | C/PlanChanges | - | `.diff-line` 4ch 4ch grid, line scroll without sign; one scroller, drop empty column
160 | open | C/SourceList, C/LocalChangesDiffPreview, SV | - | SV:1733 and SourceList files print the raw path; use the 006 shortener
307 | open | C/PlanIntentPanel, C/EpicIntentPanel | - | PlanIntentPanel:240, EpicIntentPanel:274 lose the space; break at slashes
368 | open | PD | - | PD:2965, 3580 code ellipsis beside label; put the code on its own line
035 | open | C/RowLink, V/InboxView | - | RowLink 48rem container rule drops the tags; keep state and time last
071 | replaced | PV | - | Section _Now_ takes state and time (plan-view-interaction.adoc:23), PLAN-43 plan C
075 | replaced | PV, C/NodeNarrative | - | Route 320-400px plus selected part (plan-view-interaction.adoc, Process tab), PLAN-43 plan C
083 | replaced | PV, C/OutlineTree | - | PV:1885-1932 process outline gives way to the route; PD still uses OutlineTree
094 | open | EV, C/RowLink, MSG `epic.views.wait.*` | api | EV:614 passes the row's own plan; drop `{plan}`, use RowLink
149 | open | PX, C/RowLink | - | PX:1931-1947, 2040-2052 row rules; fixed state and act places
159 | open | C/SourceList | - | `.source-line` flex-wrap, reference 12rem; two-line grid, acts fixed
223 | open | RP, C/Link | - | `.report-from` links 44px high, tail wraps (RP:1816); one inline path line
285 | open | SE, C/ActionBar | - | `.action-bar` wraps in the table cell; keep one line there
002 | open | SE, C/DataTable | - | SE:2220-2225 hides columns 2 and 3; labelled pairs
045 | open | SE | - | SE:~1441 ActionBar stays while renaming; hide it for that row
048 | open | C/Tabs | - | `scrollbar-width:none` without fade; add an edge cue
053 | open | S/BottomBar, C/Dialog | - | More sheet has no counts; Dialog draws no close; add both
157 | open | SV | - | SV:1267 h1 is `sr-only`; show it above the steps

### Plan 12
039 | open | V/RevokedView, PLAN-40/43 entry screens | - | `.revoked-title` inherits body's fixed 20px (base.css:36); set line-height token
040 | replaced | - | - | epic.md, landing of PLAN-43: not built from the reviews
041 | open | V/PairingView | - | Commands are Chips, click copies unseen; draw a visible Copy
057 | open | V/RevokedView:58-62, MSG devices, pairing | api, design | Expired without `revoked_at` reads "unknown"; add an undated sentence
058 | open | RT:912, V/PairingView, V/RevokedView, routes/+layout | - | 401 passes 'unauthorized', so no known reason; show "no longer accepted"
059 | open | V/RevokedView, V/PairingView, C/CodeField | design | Only "Pair this browser"; add reason, code field, command (operator's answer)
060 | open | V/PairingView, RT, C/Toast | - | `web.pair.done.paired_as` is used nowhere; toast with Rename
298 | open | V/PairingView | - | QR drawn on `isCodeValid` even after refusal; hide on error
050 | open | C/FilterInput:66 | - | `type="search"` plus own clear; hide the native cancel button
051 | open | S/CommandPalette, ST/searchIndex.ts, MOCK:8989 | mock | Groups by run of kind; head "ended", place, scroll sign; mock titles epic by id
300 | open | S/CommandPalette | - | Row `align-items:baseline` with wrap; centre marks, no wrap
301 | open | MOCK:9047, S/CommandPalette | mock, probably engine | CommandPalette:613 already draws the tile; find answer probably lacks project or mark
282 | open | V/InboxView, ST/attention.ts:301, MSG overview | api | Fallback name equals reason; capitalised object names, drop the repeat
293 | open | OV, MSG `overview.landing.unit`, `.removal` | api | OV:~1800-1840 text carries `{state}` beside StatusLabel; remove it there
070 | open | C/ActionBar | - | `primary ?? secondary[0]` drawn as primary on phones; keep it secondary
072 | replaced | PV | - | components.adoc Fixed Places: designer is last act, _Decide_ stands in _Now_
085 | open | PV:~2800, MSG | api | Uses `report.action.details`; "Completion report" (components.adoc:363)
201 | open | CSS/choice-screen.css:72, C/HarnessChoice | - | `opacity:.65` fades the reason; mute only name and box
265 | open | RT:2657-2927, PV, PX, OV, SV, V/CleanupView, S/CommandPalette | - | Openers set no focus; share `focusOpenedHeading` (CommandPalette:270)
267 | open | RP:553, 1077 | - | `showDetail` probably replaces the history entry; push it
268 | open | T/TriagePage, PV, EV, V/CleanupView | - | `whenEvent` needs focus in the frame; bind per view, join with 001, 265
270 | open | CSS/base.css, S/BottomBar:242 | - | Sticky bar, no scroll-padding anywhere; add bottom scroll-padding on phones
380 | open | PO | - | Path step (markup line ~97-122) is no form; submit on Enter

### Plan 13
283 | open | C/RowLink | - | `border-radius` on the element with the rule bends its ends; move radius inside
337 | open | T/WizardPage, T/WizardFooter, SV:1493 | - | Footer drawn when slots exist, though empty; draw only filled, move both ways on
347 | open | CSS/choice-screen.css:50, O/screens.css, T/WizardFooter, O/SpeechLine | - | Last-row rule meets the footer rule; one owner of the line
361 | open | CSS/lists.css:17, RP:1797, CR:804, 830, 847, 983 | design | Design demands the last rule; exception for cards or withdraw
362 | open | CR:772 | - | Programmatic focus on mount shows the ring; same as 385
367 | open | C/FlowRail:505-508 | - | Transparent start border opens the frame; draw it in the border colour
385 | open | CR:772, C/ErrorState | - | Same cause as 362; no ring for programmatic heading focus
231 | open | SY:1392, V/CleanupView:787, ~537 | - | Titles without line-height inherit 20px; set tokens
291 | open | V/InboxView | - | `.inbox__title` is text-lg; use the page title size
292 | open | lib/navigation/chain.ts:341, S/TopBar | - | Fallback chain has no kind; start each trail with lens and mark
334 | open | PX:906-931 | - | `pageActs` offers setup and ended_work the page already shows; drop them
346 | open | O/screens.css `.steps-overview`, O/ModeScreen | - | `.list-rows` padding 0 probably beats the box; raise the selector
364 | open | SY:755-790 | design | Upgrade banner plus Update row; keep one place (system.adoc:62)
215 | open | SE:1961 | - | `.aspect/consent/credential-row` flex-wrap; grid with one act place per width
306 | open | C/PlanIntentPanel:191-220 | - | Ghost Button padding versus plain StatusLabel; one edge
349 | open | O/SpeechScreen | - | `.speech-method__status` padding space-2; indent as CheckField's description
350 | open | C/LanguageChoice, C/HarnessChoice, C/ModelsChoice, C/AspectChoice, O/ScreenActs | - | `.choice-screen__actions` plus a separate WizardFooter; one footer
353 | open | SE:1339-1348, 2137 | - | Button stretched by the `.form-footer` grid; start-aligned (with 354)
356 | open | RP:1681 | - | space-between floats the count; keep by title, hide act without unread
357 | open | RP | - | Ghost Button stretches in the column flex; start-aligned, secondary
365 | open | SY:1509, 1531 | - | Label is max-content per row, highlight padded; shared label column
370 | open | C/BlockPalette | - | `.palette__name` flex without `min-inline-size:0`; fixed act column
377 | open | lib/actions/byState.ts | - | Tables order acts by state; Pause, Chat, state's acts, menu, Design process
378 | open | C/HoldResolutionModal:173-187 | - | Close last and in the body; use the footer slot, Close first
290 | open | SE:2095 (827, 1275, 1700), PX:2278, C/WorkControlPanel | - | Notices in brand; success role, one "Saved" on Retention
302 | open | C/ErrorState, routes/+layout | - | Compact form has no mark; draw danger mark (components.adoc:503)
304 | open | PV:3529, C/FlowRail:635, C/OutlineTree:463 | - | `color:brand`; use text colour (route parts follow plan C)
322 | open | CSS/base.css, C/WorkControlPanel:1080, 1128, 1318, C/ConsentBox:93, C/LocalChangesDiffPreview:98 | - | Native inputs without `accent-color`; set it once in base.css
340 | open | C/GrantModal, SV or C/SourceList, MSG `start.issue.grant.*` | api, design | Lower-case labels, refusal shown as error; capitalise, neutral tone
341 | open | V/EpicAdoptView:47, 87-96 | - | Boxed items, first one primary; divider rows, both secondary
374 | unclear | C/ErrorState, C/Icon | - | Mark is a CSS mask with a danger token, no theme rule; probably late load at capture
284 | open | V/PairingView | - | `@container (max-width:50rem){padding:0}`; keep the inset
287 | open | S/NavRail | - | Collapsed count at the corner with `translateY(-4px)`; move outside the icon
296 | open | S/TopBar:148-177 | - | Search drawn whenever not `frameOnly`; hide it when not paired
299 | open | V/InboxView:424 | - | `.inbox__error` flex without centring; centre or let the child fill
336 | open | PO:1297 | - | Own step line, rule per item; drop it once wrapped
339 | open | PX | - | List without side padding in an `overflow-x:hidden` column cuts the ring; same as 294

## C) Notes

**Shared causes that settle several ids**
1. Overview, Plan and Epic outside the column engine (only Inbox, Projects, Decisions, Reports use TriagePage): 001 054 077 135, plus the Plan and Epic half of 268. 087 is a separate CSS rule in the same block.
2. C/RowLink narrow layout: 035 079 149 283. 094 joins if Epic rows move to RowLink.
3. Menu placement: 005 166. ActMenu and ActionBar's overflow need the same sideways flip as RowMenu.
4. Button nowrap: 116 137 308 348; 321 also shrinks by text.
5. Labelled rows instead of tables, by container query: 002 003 025 027. 183 already has such a list.
6. Path shortener that keeps the file name: 006 160. `shortenMiddle` cuts evenly, so a path variant is needed. 038 is a separate fix.
7. Fixed body line-height of 20px (base.css:36): 039 231. A rule for h1-h3 in base.css would settle both.
8. `.form-footer` in Settings: 353 354. Brand notices: 290. PX list padding: 294 339. Heading ring: 362 = 385. Last rule: 347, 361.

**Files many ids touch (ids in B)**
- MSG 11, PV 11 (5 stay open for these plans apart from 001/054/135/087/265/304: see PLAN-43 below), SE 8, PX 8, OV 7, EV 5, SY 6, RP 5, C/RowLink 5, C/Button 4, C/ActionBar 3, SV 4. Counts by hand, roughly right.

**Must be one change**
- 001 054 077 087 135 268 (columns)
- 041 057 058 059 298 284 (pairing and revoked pages)
- 035 079 149 283, best with 094
- 005 166; 294 339; 353 354; 362 385; 347 350 337 (wizard footer); 051 300 301 (find)
- 002 045 285 (device table)

**Collision with PLAN-43**
- PV is rewritten by plan C (route, section _Now_). Keep 304 (PV part), 085 and 087 behind it, or give them to it. The entry pages also belong to plan A.
- 377 is already decided by plan-view-interaction.adoc:25.

**Contradictions**
- 361 against components.adoc ~530-545 ("including the last"). It needs a design decision before building.
- 005: components.adoc:203 forbids leaving the viewport but fixes the menu to the trigger's inline end. The flip needs a sentence.
- 054 offers "draw the strip or strike it"; navigation.adoc is AGREED, so draw it.
- 059: the drawing in paired-devices.adoc (~65-72) has no code field and must follow the operator's answer.
- 070 with the design: on a phone the first act of the order is shown, but not as primary.

**Findings partly wrong**
- 041: copying already works by click; only the visible Copy is missing.
- 268: Projects and Decisions do bind the keys, but only while the focus is inside the frame.
- 301: the web app already draws the tile.
- 183: rows are already stacked on the phone; the remaining fault is inside the pair.

**Tests that must follow** (`pm-web-e2e/tests`)
- column-window, mobile, navigation, keyboard, overview, plan-view, epic-view, projects, decisions, reports, system, data-table, list-separation, row-menu, work-list, plan-changes, pairing, devices, entry, start, git-sources, grant-modal, onboarding, speech-role, designer, error-pattern, theme-readability
- Unit tests sit beside each component (`X.test.ts`), also byState.test.ts, chain.test.ts, attention.test.ts, searchIndex.test.ts, V/listSeparation.test.ts.

**Design documents that must follow**
- components.adoc (menu flip, last rule), entry.adoc and paired-devices.adoc (057 059), system.adoc (364), starting-work-texts.adoc (340), needs-and-find.adoc (289), reports.adoc (363). The last two only if they fix the wording.

**Not checked**
- No rendering, so widths and pixel claims are unconfirmed, and 374 cannot be settled by reading.
- `showDetail` in RP was not read (267). In the mock, what `extractProject` returns for a decision was not read (301), nor the engine's find answer.
- 299: the ErrorState width inside the panel; 346: the stylesheet order. Both are inferred.
- Line numbers with "~" come from an earlier reading pass and may be off by a few lines.
- `pm-operator` was not checked for use of the changed MSG keys. Check before changing 094, 293, 321, 340 and 282, because the packs are shared.

Every id of the share has exactly one line (44 + 23 + 37 = 104).

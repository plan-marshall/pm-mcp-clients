# Findings located in the code: web-4-setup-projects-system

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Plans 8-11 of WR2: 92 ids, each located in the code (read only; nothing run, no browser). None is done or fully replaced; two are unclear (203, 205). "Open" means the cause is still in the code, not that I saw the screen.

## A) Legend
Root: the root of this repository
- W/ = pm-web-app/src/lib/ ; V/ = W/views/ ; O/ = V/onboarding/ ; C/ = W/components/
- M/x = pm-api/src/main/resources/messages/x.{en,de}.properties (served by the runtime, shared with the terminal; every M/ change also changes the matching text table in doc/design)
- K/x = pm-mock-runtime/src/main/resources/scenarios/x.json ; KJ/ = pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/
- D/ = doc/design/
- client = W/api/client.ts ; OV = V/OnboardingView.svelte ; SV = V/SettingsView.svelte ; PE = V/ProjectExplorerView.svelte ; PO = V/ProjectOnboardingView.svelte ; START = V/StartView.svelte ; SYS = V/SystemView.svelte ; CLEAN = V/CleanupView.svelte ; PD = V/ProcessDesigner.svelte ; WVR = C/WorkflowValidationResults.svelte
- Needs: "mock" = serve more; "api" = pm-api field missing; "engine" = the real runtime must serve it too.

## B) One line per id

### Plan 8 (32)
014 | open | O/HarnessChooseScreen, C/HarnessChoice, M/onboarding, K/onboarding | mock | HarnessChooseScreen:18,33 draws only `back`; draw `add`, "Look again", default sentence
015 | open | C/HarnessChoice, M/onboarding, K/onboarding | mock, api | HarnessChoice:235-241 never tests `supported`; say unsupported version and the needed range
016 | open | O/HarnessAddScreen, M/onboarding, K/onboarding | mock | HarnessAddScreen:18-32 is a read-only list; build the form, submit with params
017 | open | O/screens.ts, new O/ verify screen, K/onboarding | mock (Back) | screens.ts:214 sends harness.verify-profile to WorkingScreen; draw served `verification.stages`
185 | open | C/HarnessChoice | - | HarnessChoice:250-263 badge and button both say "Default"; use one radio column
188 | open | M/onboarding, O/ProbeFailedScreen, K/onboarding | mock | M/onboarding:426 title contradicts summary "Checking 2 harnesses"; ProbeFailedScreen:33 always mono
189 | open | OV, O/HarnessNoneScreen, K/onboarding | mock | OV:88-91 makes the last link primary; honour `preselected`/rel
192 | open | O/HarnessConfirmScreen, K/onboarding | mock | HarnessConfirmScreen:18-23 shows only `default`; show id, path, worker_eligible, token_usage
193 | open | O/HarnessAddScreen, M/onboarding, K/onboarding | mock (Back) | M/onboarding:427 title and `onboard.link.add` wording; add Back
194 | open | O/ConsentScreen, C/ConsentBox, M/onboarding, K/onboarding | mock | Catalogue consent serves one kind only; action text M/onboarding:386; one block per harness
195 | open | O/WorkingScreen, M/onboarding, K/onboarding | mock | M/onboarding:73 title; WorkingScreen lacks elapsed time and way out; neither served
197 | open | O/RolesReview, K/onboarding | mock | RolesReview:450-453 counts all roles; count departures; mock's qgate departure equals its value
198 | open | O/ConsentScreen, C/ConsentBox | - | ConsentScreen:108-127 ignores served role, harness, model; title and summary repeat the question
199 | open | O/screens.ts, O/RolesReview, M/onboarding | design | screens.ts:219 draws roles.propose as working; `departures` served unread; link text M/onboarding:358
018 | open | O/screens.ts, O/StatusScreen or new O/ screen, C/CredentialEntry, K/onboarding | mock | screens.ts:232 credential states use StatusScreen without a field; use CredentialEntry, drop `continue`
203 | unclear | C/AspectChoice, M/onboarding | design | AspectChoice:195-205; generic line is the design's; protection text waits for missing design (e)
204 | open | C/AspectChoice, M/onboarding | - | AspectChoice:~245-250 shows only `token_stored`; add "token missing", variant choice, defaults sentence
205 | unclear | K/onboarding, O/screens.ts, OV | mock, design | OV:315-320 chooses text by kind; sonar.consent is not in the design; drop that state
206 | open | O/ProvidersFailedScreen, OV | - | ProvidersFailedScreen:61-69 secondary, `continue_without` filled as last link; make retry primary
208 | open | O/StatusScreen, M/onboarding, K/onboarding | mock | StatusScreen never reads served `plans`; result per provider is not served
176 | open | O/ModeScreen, C/MascotFigure | - | ModeScreen draws no figure; rail during onboarding belongs to PLAN-43 plan A
177 | open | M/onboarding, O/ModeScreen | - | M/onboarding:15 `onboard.entry.intro` holds terminal words; give the web its own text
181 | open | W/stores/runtime.ts, OV, C/StepBar | design | runtime.ts:315-329 returns 1 for auto.*, github.*, sonar.*, summary, settings.*; derive from state
182 | open | O/AutoResultScreen, M/onboarding, K/onboarding | mock | M/onboarding:367 "Continue", :212 "detected"; "No model was asked" and reasons per row missing
184 | open | O/LanguageScreen, C/LanguageChoice, K/onboarding | mock | LanguageScreen:30-37 never passes `systemLocale` (LanguageChoice:55-59); "Why?" missing; locale unserved
186 | open | O/HarnessBlockedScreen, O/ProbeFailedScreen, M/onboarding | - | HarnessBlockedScreen:25, ProbeFailedScreen:33 print the command without Copy or "in a terminal"
190 | open | O/HarnessConfirmScreen, M/onboarding, K/onboarding | mock | HarnessConfirmScreen:18-23 does not list harnesses; use `onboard.harness.confirm.primary`
273 | open | W/stores/runtime.ts, OV | mock, api | runtime.ts:1871 reloads silently; `common.error.state_moved` (M/common:220) unused in web
274 | open | C/StepBar | - | StepBar:28-30,41 `isDone` is untracked in legacy mode; pass values in or use runes
180 | open | C/ConsentBox, O/ConsentScreen, K/onboarding | mock | ConsentBox:88-116 draws a lone radio; `fetches`/`installs` and "List every action" missing
209 | open | O/ConsentScreen, M/onboarding, K/onboarding | mock | ConsentScreen:113-118 shows served fields only; harness.reconfigure-consent serves only its kind
279 | open | O/ConsentScreen, OV | - | ConsentScreen:40-52 decline is silent; show `common.consent.nothing_done` (M/common:186, unused)

### Plan 9 (14)
019 | open | O/StoreScreen, C/AspectChoice, K/fully-onboarded | mock | StoreScreen:48-58 shows bare acts when `stores` is empty; pickDefaultStore ignores `current`
207 | open | OV, SV, W/stores/runtime.ts, C/StepBar | - | runtime.ts:2967 only sets ?step=N, never sends `reconfigure:<aspect>`; OV:373-381 always full bar
220 | open | O/MissingScreen, OV, M/onboarding, K/running-work | mock | MissingScreen:21-28 always names the terminal; separate "cannot be opened" with retry
221 | open | O/ModelsScreen, O/ProvidersScreen, C/ModelsChoice, C/AspectChoice, K/fully-onboarded | mock | Empty lists have no words and stay recordable; ProvidersScreen:22-25 also drops the chosen providers
020 | open | SV, client, M/settings, KJ/MockRuntimeEngine | mock, api, engine | SV:1519-1533 rows have no Change; Check, Check all and results are not served
214 | open | SV | - | SV:1553 `warn` only when expired; expiryLabel 1136-1146 must mark "expires soon"
218 | open | SV, M/settings | - | SV:1820-1831 field and LAN sentence unconditional; use `loopbackSession`, `credentials set` for replace
055 | open | SV | - | SV:880-899 writes the page error (:1181-1183); put it on the field and disable Save
216 | open | SV, client, M/settings | - | SV:1663-1693 has two fields; build all five kinds plus the reminder
046 | open | SV, C/LanListenerModal, M/entry, M/devices | design | SV:1467-1494, M/entry:10-18, M/devices:10,20 differ; one name "Network listener"
211 | open | SV, M/settings | - | SV:1263 hint unconditional; options :605-612 lack descriptions; use the loopback state
212 | open | SV | - | SV:1241-1248 only Change; add existing key `web.settings.aspects.ask_steward` (M/settings:12)
272 | open | O/RolesReview, K/onboarding, K/fully-onboarded | mock | RolesReview:552-558 free text field; originOf:216-227 tests change before unmet; models per harness unserved
372 | open | SV | - | SV:203-205 takes every unit; keep only machine-level copies and recipes

### Plan 10 (21)
030 | open | PO | - | PO:322-325 discards the act's answer, reload finds no run (:438); show card :800-817
153 | open | PE, C/IdentityMarkEditor, C/IdentityMarkField | - | PE:2306-2312 sticky card scrolls inside; section and row spacing :1699-1770; use displayUnit
154 | open | PO | - | PO:1041-1082 puts save, continue and abandon side by side; one primary, abandon apart
155 | open | PO | - | PO:940-969 `currentStep <= 3` shows the build environment in step 2; move to 3
013 | open | START, W/start/sourceLabels.ts, C/SourceList, KJ/StartRegistry, K/projects-and-start | mock | StartRegistry:1364-1376 passes flagged with a verdict; START:1862 trusts it; sourceLabels:218-226 too
162 | open | W/start/sourceLabels.ts, C/SourceList, M/start | - | sourceLabels.ts:176-181 is text only; link to /settings?tab=credentials
163 | open | C/SourceList | - | SourceList:109-111,145-168,192-196 ignores the accepted disposition; retry only for `failed`
168 | open | C/ConfinedFilePicker | - | ConfinedFilePicker:134-151 roots primary, :114-122 and :180-204 list directories twice, note :217 last
158 | open | START, W/routes.ts | - | START:565 updates the project id, not startKind; routes.ts:273 reads it
169 | open | V/RecipeReadyView, START | - | RecipeReadyView:99-118 hint stays without a title; START:1879 start is not held
174 | open | START, KJ/StartRegistry, K/projects-and-start | mock | START:694-697 takes the served title, which is the entry's own; derive from first description
175 | open | START, V/RecipeReadyView, M/start | - | START:1427-1449 omits served parallelization_scope and overlap_max_files; show them with origin
164 | open | START | - | START:1392 prints the raw origin, :1403-1411 equal labels; use `start.recipe.origin_*`
165 | open | START | - | START:763-787 opens panels additively, description :1597 always; one panel, each closable
170 | open | START, M/start | - | START:1729 prints "{n} · {branch}"; say "2 files changed against main"
171 | open | START, M/start | - | START:1764-1788 no heading or date; `recorded_at` is served (client:2433)
269 | open | START | - | START:869-871,1653 and :924,1683 not held while empty; disable Add with reason
271 | open | W/start/sourceLabels.ts, START, M/start | - | START:923-929 uses readForgeReference; sourceLabels:52 builds /issues/, :73 accepts both; pass the kind
338 | open | C/SourceList, W/start/sourceLabels.ts | - | SourceList:103,121-141,199-200, sourceLabels:166-174 repeat the time; state each fact once
146 | open | PE | - | PE:1226 draws being_added before favourites :1291; move after recent :1317
147 | open | PE | - | PE:1037-1040 always prints counts; use projectCountsText (W/display/projectCounts.ts:102)

### Plan 11 (25)
024 | open | V/CompletionReportView | - | CompletionReportView:447-454 never prints `answer`, though typed at client:1417; add below the question
222 | open | V/ReportsView, M/reports, K/reports-and-system, KJ/MockRuntimeEngine | mock, design | ReportsView:1488 and trail :95-96 print served subject; design wants exactly "ended: merged (#214)"
237 | open | SYS, client | - | SYS:1040 formatTime rejects "13:40"; :1004 needs uptime_formatted; client:2549 drops started_at; kept/sweep undrawn
239 | open | SYS, M/system, client | mock, api, engine | SYS:720-726 select filters one project; the design's per-project split needs per-project answers
240 | open | SYS, M/system | - | SYS:1191-1194 counts locks beside "Jobs"; count jobs used and queued
384 | open | SYS, client, M/system, KJ/MockRuntimeEngine | mock, api, engine | SYS:1220-1225 plain text; only `locks_held` served (client:1699); holders and since missing
233 | open | CLEAN, client | - | client:2670 drops logs_count; CLEAN:649-662 mark after name, Open for all; kindOf misses wire kinds
235 | open | CLEAN, client, M/system, KJ/MockRuntimeEngine | mock, api, engine | CLEAN:707-713 "Release 0 selected"; CleanupKeptItem.java:25-32 has no project; add Open
389 | open | SYS | - | SYS:929 hides the line; keep it with next_check_at (`system.cleanup.line_none`)
245 | open | PD, M/designer | - | PD:1033-1075 openUnit clears the structure and never validates; quiet-validate at once
246 | open | PD, M/designer | - | PD:2737-2741 claims a last parse although `structure` is null; note shifts title; reserve space
257 | open | PD, client, M/designer, K/designer | mock, api, engine | PD:3080 names "this machine's projects"; one composition only; serve one per project with choice
258 | open | PD, WVR, M/designer | - | PD:3071-3106 second band beside WVR; WVR:128,132 and PD:3085; one band, one Close
248 | open | PD | - | PD:2510-2642 read-only values are TextFields; plain text, "none" where empty
249 | open | PD, M/designer | - | PD:335-339 project option has no description; use unused `designer.place.project_hint` plus level in force
250 | open | WVR, M/designer | - | WVR:49-52 "not run" without reason; `designer.validate.no_project` (M/designer:67) is unused
251 | open | PD, M/designer | - | M/designer:81-83 (de case, singular, zero); PD:364 title stays "Place…"; repeats at :3177
259 | open | PD, M/designer | - | PD:2199-2204 result omits the target; openedLevel stays old, so head :443 is wrong
260 | open | PD, M/designer | - | PD:2340 loadAll opens units[0] (:976-977); say "Removed: …", open nothing
247 | open | PD, M/designer | - | M/designer:112 "on the left"; PD:2675-2685 bare opener; button look and "Open Units"
252 | open | PD, M/designer | - | PD:2424-2434 native file input; app button plus file name
261 | open | PD, M/designer | design | PD:3011 `!isReadOnly` hides the palette on phones and compiled units; list read-only or drop tab
262 | open | PD | - | PD:1399-1440 openIntakeText never calls closeDrawerAfterAct (:1766); close, focus the text
281 | open | PD | - | PD:2948-2979 row has no press action, only the menu; open on row press
376 | open | PD | design | PD:2902 second tab row, :3966 drawer min(17rem, 90%); full-width units list, no tabs

## C) Cutting notes
**Shared causes**
1. OV:88-91 "last link is primary" settles 189 and 206, and part of 018, 182, 208.
2. The web never sends `reconfigure:<aspect>` (runtime.ts:2967 only changes the address). It settles 207 and 220 and is a precondition for 019, 221, 212, 020. e2e onboarding.spec.js:455-465 pins today's behaviour.
3. screens.ts sends decision states to generic Working/Status screens: 017, 018, 195, 199, 208.
4. The client normaliser drops served values: 233, 237. The cleanup kinds `read_reports` and `unenrolled_project` are not what CLEAN:400-413 tests (`report`, `unenrolled`): 233, 235.
5. PD opens text without validating and without words for an empty structure: 245, 246.

**Must be one change (same component)**
- StepBar + deriveStepFromState + frame: 181, 207, 274. The design has EIGHT onboarding steps, the app seven (StepBar:18-26, OV:330-338) and the mock says 7. Settle this first; PLAN-43 plan A changes the same frame.
- HarnessChoice 014+015+185; HarnessAddScreen 016+193; HarnessConfirmScreen 190+192; ProbeFailedScreen 186+188.
- ConsentBox/ConsentScreen 180+194+198+209+279; AspectChoice 019+203+204+221; RolesReview 197+199+272 (crosses Plans 8 and 9).
- SettingsView 020+046+055+211+212+214+216+218+372; PO 030+154+155; PE 146+147+153.
- SourceList/sourceLabels 013+162+163+271+338; StartView add forms 165+170+171+269+271; ready step 158+169+174+175.
- SYS 237+239+240+384+389; CLEAN 233+235; PD structure 245+246; result band 257+258+250; place dialog 249+251+259; drawer 247+261+262+281+376; remove 260; About 248.

**Files with most ids**: M/ texts about 35; PD 14; K/onboarding about 20; START 11; SV 10 (with 207); OV 8; SYS 5; PE 3; PO 3. Plan 11's designer ids are practically one serial queue on PD (4026 lines).

**Contradictions and wrong parts**
- 222 against D/shared/reports.adoc: the design's subject is `ended: merged (#214)` and "the row's own cell names the plan". Smallest repair in line with the design: name the plan prominently in the row and in the trail; otherwise change the design.
- 203: its proposal removes a line the design wants; its protection text waits for missing design (e).
- 205: sonar.consent does not exist in the design; remove the state rather than reword it.
- 199: a list on a page of its own goes beyond the design, which decides in roles.review.
- 180 partly wrong: "This consent is for this run only." is drawn (ConsentBox:113-114). 204 partly wrong: the variant is printed, but cannot be chosen.
- 338: "· untrusted" is the design's; leave it.
- 209: decision "clients write the words" against consents.adoc "a client adds nothing of its own"; the design sentence must follow.
- 261 and 376 overlap: a phone drawer without tabs makes 261 obsolete.
- 235: "Release" is now reserved for giving up a project, but `system.cleanup.kept.release*` (M/system:188-191) uses it for kept items; needs a new word.
- 216: machine-settings.adoc#conflict ("The record the page writes") must follow the five kinds.

**Found beside the ids**: CLEAN:537 hardcodes 'tomorrow 03:00' as the next check. O/ProvidersScreen:22-25 discards the operator's choice (put with 221).

**Copied parts to name for PLAN-UI3-3 (rule 7)**: WorkflowValidationResults (250, 258); Button only if 247 needs a new look. I expect no change to FlowRail, OutlineTree or SegmentedControl.

**Tests that follow**: V/{OnboardingView.scenarios, SettingsView, SettingsView.scenarios, StartView, StartView.scenarios, RecipeReadyView, ProjectExplorerView, ProjectOnboardingView, SystemView, CleanupView, ReportsView, CompletionReportView, ProcessDesigner}.test.ts (OnboardingView.scenarios:2621 pins 019); component tests for ConfinedFilePicker, LanListenerModal, IdentityMark*, WorkflowValidationResults, BlockPalette; W/start/sourceLabels.test.ts; e2e onboarding, entry, devices, start, git-sources, lesson-source, projects, reports, system, designer, mobile, speech-role, text-guard, theme-readability; mock scenario tests; pm-operator tests, because it shares M/ and `locks_held`.
**Design that follows**: D/web-app/{onboarding, onboarding-steps-4-7, onboarding-texts, machine-settings, process-designer, process-designer-texts}, D/shared/{consents, starting-work*, reports, system-texts, cleanup-texts}.

**Not checked**: nothing was seen live. For 030 and 279 look at the running app first (PLAN-41 note). 055: I did not confirm that NumberField takes an error prop. 153: the glued spacing is read from CSS, not measured. The real runtime is not in this tree, so "engine" is inferred from missing pm-api or client fields. The terminal's use of changed texts was not traced per key. A leading "~" marks an approximate line; component line numbers for Plans 8-10 come from my earlier pass over the same tree.

Count: 32 + 14 + 21 + 25 = 92, one line each.

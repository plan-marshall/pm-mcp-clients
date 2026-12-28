# Findings located in the code: cli-1-choices-decisions-words

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Plans 1, 5 and 8 of clusters.md: 112 ids (37 + 38 + 37), read at HEAD 0b08262af. Result: 4 done, 2 unclear, 106 open. Nothing was run. Everything rests on reading code, catalogues, scenarios and git history. "~" marks an approximate line; "[located]" marks a place found by key or call but whose path I did not trace to the screen.

## A) Legend
- OP = pm-operator/src/main/java/de/planmarshall/operator/ ; OPT = the same path under src/test/java
- MSG = pm-api/src/main/resources/messages/ . `operator` means operator.en + operator.de.properties, and so on. "de:NN" is a line of the German file.
- API = pm-api/src/main/java/de/planmarshall/api/
- MOCK = pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java ; SCN = pm-mock-runtime/src/main/resources/scenarios/
- D = doc/design/ (TC = terminal-client, SH = shared)
- Classes without a path lie in OP. ChoicePrompt, StateDialogue and AspectRunSource lie in OP/dialogue, OverviewFullScreenApp in OP/overview.

## B) One line per id

### Plan 1
005 | open | ActionSupport, PlanCommand, HoldDialogue | - | ActionSupport.endWork:230 skips consent with --reason; ResolveCommand:1750 posts at once. Always confirm.
006 | open | PlanCommand, HoldDialogue, MSG control | - | PlanCommand:1788, HoldDialogue:183/197 print control.hold.released for every act. Name outcome by act.
011 | open | AnswerCommand | - | AnswerCommand:684-711 sends an unchecked option. Refuse with printNotOffered:1998, exit 1.
012 | open | AnswerCommand, MSG operator | - | AnswerCommand:684/818 sends --words without read-back. Use the dialogue's read-back, print the words.
013 | done | - | - | AnswerCommand.confirmNonReversible:2700ff prints label and `operator.decision.follows` (#979)
017 | open | EpicCommand, WorkActionDialogue, MSG operator | - | EpicCommand:1069-1075 posts with "Cancelled by operator". Route through WorkActionDialogue.endEpic:320.
021 | open | ProjectCommand, API project/EnrolledProject, MSG projects | mock, api | EnrolledProject:134-135 reads counts the scenarios lack; ProjectCommand:693. Settle contract, list the work.
024 | open | ConfigAspectRun, AspectRunSource, ConfigCommand, EpicCommand | mock | ConfigAspectRun:264 ticks any value; EpicCommand:884 reads non-"on" as off. Validate first.
025 | open | ProjectCommand, OverviewFullScreenApp | - | ProjectCommand:475-481 prints ✓ and returns; explorer calls it at OverviewFullScreenApp:5036. Run the dialogue.
103 | open | ActionSupport, WorkActionDialogue, MSG operator | - | ActionSupport.confirmEnd:364, `operator.actions.cancel.confirm` (478) names no plan. Add {plan}.
104 | open | PlanCommand, ActionSupport, WorkChatDialogue | - | PauseCommand:1046 and endWork:230 ask before any read. Read the subject first.
105 | open | PlanCommand, MSG control | mock | PlanCommand:1883/1893 print only `control.settings.applies`. Print key, old and new value.
125 | open | AnswerCommand, MSG operator | - | AnswerCommand:410-420 prints "Choose" per part plus choice_required. Name the answering option once.
140 | open | MSG control + operator, ActionMenus | - | `control.epic.cancel=Cancel` control.en:108, :212. Write "End the epic…".
141 | done | - | - | ReviewDialogue.decide/drop keeps refusedReasons and re-reads the review
142 | open | EpicCommand, WorkActionDialogue | mock | EpicCommand:930 posts archive at once. Use WorkActionDialogue.archive:491 (check and question).
143 | open | ReviewDialogue, MSG control | - | ReviewDialogue:725-727 asks with `control.review.finish`. State what finishing does.
144 | open | EpicCommand, MSG control/operator | - | EpicCommand:901 prints raw `on`/`off`. Use existing `control.epic.auto_*` keys.
145 | open | DecomposeCommand, MSG decomposition | - | DecomposeCommand:215-218 applies, prints only the read-back. Print outcome and next step.
146 | open | LessonSourceCommand, MSG lesson_source | api? | LessonSourceCommand:265 `lesson_source.release.next`. Name where the lesson went; address needs served.
162 | open | ProjectCommand, StateDialogue | mock, api? | ProjectCommand:264 feeds Enter into identity; the pilot value is not sent. Send and show it.
163 | open | AcceptEditCommand, MSG enrolment | mock | AcceptEditCommand:355-396 prints served details, [y/N]. Say what accepting trusts.
164 | open | ProjectCommand, API ProjectReleaseRequest | design | ProjectCommand:562 `--force` skips pending landings silently. Name them and confirm, or drop it.
165 | open | ProjectCommand, API project | mock, api | ProjectCommand:729-790 asks first, refuses scope_active after. Read running work first (as 021).
205 | open | ChoicePrompt | - | ChoicePrompt:1163-1166 takes a number for keyed choices. Accept numbers only without a key.
206 | open | ConfigCommand, CredentialsCommand, StateDialogue, MSG onboarding | mock | CredentialsCommand:794, ConfigCommand ~1541 run the provider check. Ask one question naming the target store.
207 | open | CredentialsCommand, StateDialogue, MSG onboarding | mock | CredentialsCommand:437 opens a consent without question. Title it with the question, checks after.
208 | done | - | - | CredentialsCommand:738 `operator.credentials.remove_confirm` (#979); it does not name affected providers
209 | open | ConfigAspectRun, MSG operator | - | ConfigAspectRun:252/281, `aspect_done` "run again". Print only changed values, in words.
261 | open | RuntimeCommand, MSG operator | - | RuntimeCommand:550 prints `status_upgrade_withdrawn` as a status row. Use `system.upgrade.withdrawn`.
262 | open | RuntimeCommand, MSG operator | - | RuntimeCommand:237 prints stop_ways also after --now. Print ways only while they apply.
263 | open | RuntimeCommand, MSG operator | - | RuntimeCommand:580-599 prints title and "upgrade --now". Name step, wait and withdrawal.
293 | open | PmConsole | - | PmConsole.resolveNumber:723-750 passes a number through for a non-answer row. Refuse or resolve it.
294 | open | PmConsole, MSG operator | - | PmConsole:809-833 one title for three causes, refusal above list. Split texts, refusal last.
295 | open | WebCommand, MSG operator | - | WebCommand:679 does not mark the device in use. Mark the own browser.
296 | open | WebCommand, MSG operator | - | WebCommand:478-494 answers revoke_usage for an unknown position. Name position and range.
297 | open | WebCommand, MSG operator | mock | WebCommand:732 prints one status_line for both verbs, port unchecked. Print the outcome, validate port.

### Plan 5
010 | open | PlanCommand | - | PlanCommand:384-396 expects a list; the body is an object with `plans` (MOCK:11110). Read member.
014 | open | AnswerCommand, DecisionText | - | AnswerCommand.renderOptions:2068 omits trade-off and consequences. Print them.
015 | open | WorkChatDialogue, MSG operator | design | WorkChatDialogue:1644-1665, :1521 show no leave key at a proposal. Decision: Enter accepts.
016 | open | WorkChatDialogue, MSG operator | design | WorkChatDialogue:670 `askRaw("")`, a second prompt without words. Give the line a text.
026 | open | OverviewFullScreenApp | - | OverviewFullScreenApp.runDialogue suspends; task prints refusal, then view redraws. Put it in statusMessage.
086 | open | MSG control | - | `control.hold.act.abort_plan` control.en:211 names no cause, de does. Follow SH work-actions-review-texts:233.
087 | open | QuestionsCommand, MSG operator | - | QuestionsCommand:98-106 prints no closing line; fixed widths :135/:162. Add "answer <id>".
115 | open | PmOperator, MSG operator | - | PmOperator:493 blames the first unmatched word. Name the real one; timeline verb is deferred.
116 | open | PlanCommand, WorkActionDialogue, StartDialogue, MSG operator/start | - | PlanCommand:1125, WorkActionDialogue:144, StartDialogue:1431 name no option. Name options, JSON only with --json.
117 | open | PlanCommand, RefusalRenderer, MSG error/operator | - | error.* texts speak of view and list. Name id, state, allowed acts, list verb.
127 | open | AnswerCommand | - | AnswerCommand:1311 reuses the hint formatter for details. Print the full evidence.
128 | open | AnswerCommand, QuestionsCommand | - | AnswerCommand:2963-2973 falls to `common.unknown`. Leave the cell out.
129 | open | AnswerCommand | - | AnswerCommand Walk.back ~950: `changed` stays null on a plain back. Set it to report reopening.
130 | open | AnswerCommand | - | AnswerCommand:1719 offers "none fits" for any askingRole. Offer only where the runtime takes it.
131 | open | WorkChatDialogue | - | WorkChatDialogue:1516-1539 names keys, no reason. Say that the proposal must be answered first.
132 | open | WorkChatDialogue | - | handleProposal:1195 reject path is silent. Print the existing `control.chat.rejected`.
133 | open | WorkChatDialogue, ChatStreamFollower | - | WorkChatDialogue:618 shows a streaming turn, then asks. Show the writing prompt first.
134 | open | WorkChatDialogue, MSG operator | - | showChanges:832 prints nothing when empty. Say that no change is proposed.
155 | done | - | - | ReviewDialogue.acceptRemaining/showProposal prints every proposal (#996)
156 | open | ReviewDialogue | - | ReviewDialogue:562/580 two bare options. Use `operator.actions.review.keep_as` (seems unused).
157 | open | ReviewDialogue, WorkChatDialogue | api? | ReviewDialogue:138 opens the epic chat without the item. Pass the item as scope.
158 | open | StartDialogue, MSG start | - | StartDialogue:1039 `act("choose:"+key)` prints link id. Say recipe unknown, list recipes.
159 | open | RefusalRenderer, PlanCommand, EpicCommand, ReportsCommand, MSG error/operator | - | error.de:45 generic. Name id, kind and list verb; `answer` already does.
216 | open | RefusalRenderer, CatalogueCommand, CompletionCommand, MSG operator | - | `operator.refusal.local.*` (963/964) on every local refusal; CompletionCommand ~73. Give own cause, exit 2.
217 | open | RolesCommand, MSG operator | mock | RolesCommand:228/330 map any 404 to not_found. Separate unread from missing; mock lacks route.
218 | open | ConfigCommand | - | ConfigCommand:1443-1681 pass noInput=false; option exists only on set, unset, harnesses. Add it everywhere.
272 | open | RefusalRenderer, MSG error | - | RefusalRenderer.titleLine:135 drops the unknown code. Print the raw code.
273 | open | RuntimeCommand, MSG operator | - | Same line as 262: `operator.runtime.stop_ways` (951) lacks `pm-operator`.
303 | open | ProjectCommand, ClientCommand, CredentialsCommand, AcceptEditCommand, RolesCommand, ConfigCommand, PmOperator, MSG | - | PmOperator:467 prints picocli's English; about 36 err.println in six classes. Use RefusalRenderer.
304 | open | RefusalRenderer, MSG operator | - | operator.de:850/853, act_on_one lack `pm-operator`. Prefix unless context.isConsoleActive().
305 | open | PmOperator | - | PmOperator:135-160 returns null silently. Print TuiScreenDriver.printUnavailable.
306 | open | PmOperator or PmConsole, MSG operator | - | PmConsole.run ~205 never checks for a terminal. Say it on stderr.
353 | open | PlanCommand | - | PlanCommand:415 returns null without pendingUnavailable (set only ~:431). Set it there too.
360 | open | AnswerCommand, MSG operator | - | AnswerCommand:2076 marks with a bare arrow. Add the word "recommended".
361 | open | AnswerCommand | - | AnswerCommand:1087→1161 answers any wrong key "needs answer". Use printNotOffered.
362 | open | WorkChatDialogue | - | WorkChatDialogue:1108 and event path :1012 both print `control.chat.ended`. Print once.
397 | open | PmOperator, MSG operator | - | operator:842/845 same title for two causes; PmOperator:244/538 pass the leaf name. Pass full path.
398 | open | RefusalRenderer | - | renderParts:190 paints the fix RUNNING, render() does not. Use one role.

### Plan 8
088 | open | MSG plan_view | - | plan_view.de:192 "Epic {epic}" is a command. Write `epic {epic}`.
089 | open | QuestionsCommand | - | QuestionsCommand:143-147, :191 print raw phase and subject. Use the catalogue words.
090 | open | PlanCommand | - | PlanCommand:698/783/864/887 print wire words. Use the full screen's state keys (with 118).
091 | open | MSG overview (reports [located]) | - | overview.de:99, :102 "zusammengeführt" against control.de:363 "gemergt". Use gemergt.
118 | open | PlanCommand, ActionSupport, EpicCommand, CleanupCommand, MSG | mock, engine | Same lines as 090; PlanCommand:888 "job ("; MOCK:305, :6732 serve English. Keys with values.
119 | open | MSG operator | design | operator:480, :601, :1099 "cancelled" against "End the plan" (478). Use "ended".
160 | open | MSG overview, epic_view | - | overview.de:219/220/223 against epic_view.de:44/48. One word per status.
202 | open | MSG projects, operator, overview, system, workspace | - | projects.de:36-73, :191 mix registrieren and austragen. Use eintragen/austragen.
255 | open | all command classes, MSG operator | - | About 414 hard-coded `description =` lines (rough count). Add bundle keys; PmOperator.applyResourceBundle resolves them.
256 | open | MSG operator, onboarding, control | - | operator.de:68/120/136/445/483/546-551/735; onboarding.de:45/88/354/434. Befund, Aufgabe, Bericht, das Token, der Harness.
257 | open | MSG operator | - | operator.de:251/254/256 three words. Use zurücknehmen.
275 | open | SCN reports-and-system | mock, engine | Texts exist (system.de:205: temp, workers…); MOCK:11482 and SCN:3008 serve "temporary_files". Serve the keys.
276 | open | PlanCommand | - | PlanCommand:~1463 passes translated `common.none` ("keine") into `select none`. Pass literal "none".
277 | open | MSG operator | - | operator.de:942 "wird angehalten" against "stoppt" (80, 83). Use stoppt for the runtime.
278 | open | MSG operator, system | - | operator.en:943 "draining", de "läuft aus"; system.de:90/306/307 "Leerung". Say "stops when done".
309 | open | pm-operator/pom.xml | - | pom.xml ~194-203 buildArgs lack locales. Add `-H:IncludeLocales=en,de`; native test needed.
310 | unclear | MSG operator, system | design | operator.de:82, system.de:293 follow TC 25-system:299. The design word must change first.
340 | open | MSG operator | - | operator.de:44, 1079, 1080, 1081 say Sie. Write du.
341 | open | MSG overview, control | - | overview.de:101 "fertig" against :99 "abgeschlossen"; control.de:351 "erledigt". One word each.
342 | open | MSG common, operator, git_sources | design | common.de:345 "landet" against :417 "Abschluss". The glossary must choose.
343 | open | PlanCommand, MSG plan_view | - | plan_view:202 with PlanCommand:849 has no plural. Add a plural form.
344 | open | QuestionsCommand, MSG operator | - | operator:126/127 title case and "pending". Sentence case, one word.
354 | unclear | MSG overview, operator, epic_view, plan_view | design | overview.de:149-165, operator.de:431 mix. Finding wants infinitives, decision says du. Operator decides.
365 | open | MSG operator, control | - | control.de:241/266, operator.de:512 "planende Rolle", :526 "verwirf". Planungsrolle, lass es fallen.
366 | open | EpicCommand, MSG | - | EpicCommand:360 hard-codes "epic". Use the kind word; source of "in epic" not located.
371 | open | MSG start, projects, error | - | start.en:8/9, projects.en:162/176/181/182 say onboarding. Write setup.
372 | open | MSG projects | - | projects:169/170 use '…' (en, de). Use “…” and „…“.
376 | open | MSG control, onboarding | - | control.de:62 Haltung, onboarding.de:398 Ausrichtung, :484 Prüfhaltung; :281 Rückfrage, :483 Rückfragen. One each.
377 | open | MSG operator | - | operator.en:362/364/366, de:359/361/363. "Settings", and drop "Config".
378 | open | MSG operator, common | - | operator.de:963 (also common.de:545) "Rechner". Write Maschine.
379 | open | MSG onboarding, operator | design | onboarding:346, operator.de:405 "server". Write runtime; TC 05:180 follows.
380 | open | StateDialogue, ChoicePrompt, MSG operator | - | StateDialogue:740-752 puts a whole title into `operator.dialogue.left`. Use a short label.
381 | open | StateDialogue or MSG onboarding/common | - | StateDialogue:1686 prints `onboard.link.*` capitalised. Lower case after a key; web shares the keys.
382 | open | MSG entry | - | entry.de:24 "Webzugang". Write Web-Zugang as operator.de:180.
388 | open | MSG operator | - | operator.de:893 "Laufzeiten". Write Fristen.
389 | open | MSG system + its renderer | - | system.de:36/37/258 "wartend" against :24/25; "3 läuft" composed in the renderer [located]. Plural form.
399 | open | MSG operator, projects, start, onboarding | design | operator.en:1072/1092, projects.en:96, start.en:57/242/244; de :1130, onboarding.de:78. id / Kennung.

## C) Summary

**Where English on a German screen comes from**
1. Hard-coded: picocli descriptions (255), "job (" PlanCommand:888, "epic" EpicCommand:360, "Cancelled by operator" EpicCommand:1069, picocli messages PmOperator:467.
2. Wire values printed raw: PlanCommand tree, QuestionsCommand, EpicCommand auto.
3. Served by the mock: MOCK:305 "tomorrow 03:00", MOCK:6732 "no configuration of replan…", MOCK:11482 step names. By decision these become keys with values.
4. Wrong German catalogue values: the rest of Plan 8.

**Catalogues:** 25 areas `MSG<area>.{en,de}.properties`, class MessageCatalogue. The web app shares them, so a text change moves both clients.

**Guards**
- pm-api/src/test/…/message: MessageCatalogueTest (areas, ICU arguments, duplicate keys), GermanCatalogueTest (glossary; it skips every `operator.` key, which is why "Findings" and "Task" survive there, 256), StateWordsCompletenessTest, Plan26TextsTest, Plan26PolishTextsTest (pinned texts), one *CatalogueTest per area.
- OPT: LiteralTextGuardTest (printed literals; by its Javadoc not annotations), CatalogueReferenceTest (unused keys), OperatorCatalogueHygieneTest, GermanHelpTest, PicocliLanguageTest, NativeResourceBundleGuardTest.
- Web: pm-web-app/src/lib/i18n/catalogue.test.ts (key parity, pinned German). Extend GermanCatalogueTest to `operator.` with 256.

**Must be one change (same component)**
- AnswerCommand: 011 012 014 125 127 128 129 130 360 361, plus L3-3 (:223) and L3-4.
- WorkChatDialogue: 015 016 131 132 133 134 362, and 157 with ReviewDialogue 143 156.
- RuntimeCommand: 261 262 263 273 (262 and 273 are one line), words 277 278.
- Printed plan tree: 010 088 090 118 343 353. QuestionsCommand: 087 089 344.
- RefusalRenderer/PmOperator: 117 159 216 272 303 304 397 398, then 115 305 306.
- ConfigAspectRun and settings runs: 024 206 207 209 218. ProjectCommand: 021 025 162 164 165. WebCommand: 295 296 297. PmConsole: 293 294.

**Shared causes**
- Shell verbs bypass an existing dialogue: 005 017 103 104 142. Route them through WorkActionDialogue/HoldDialogue.
- Client and mock disagree on the shape: 010, 021, 165, 275. Settle the contract first; 010 is client only.

**Files touched most (ids, approximate):** MSG operator ~45, AnswerCommand 10, PlanCommand ~15, WorkChatDialogue 9, ProjectCommand 6, RefusalRenderer 7, EpicCommand 7, MSG control ~12, MSG onboarding ~8. The texts plan (8) should run last or alone; 255 is best its own plan.

**Contradictions**
- 354 against the du decision; 310 against TC 25-system:299.
- 140 and 119 follow "End the epic"; EpicCommand and `operator.actions.epic.cancel.*` (618-626, 766) still say cancel, in German too.
- 015: TC 19-actions:491 conflicts with :495; the decision takes :495.
- 160: German has both "pausiert" and "angehalten" for paused (common.de:335 "angehalten"). The hold/pause decision settles English only: ask for the German word before 160 and 277.
- 006 is affected by "Unblock" replacing "Release" for holds. 115's timeline part waits for the design.
- 275's proposal ("use the catalogue texts") is wrong as a client change: the client already does, the served keys are wrong. 276 is not a translation error but a code error. 208's done state does not name affected providers.

**Must follow**
- Transcripts OPT/../resources/transcript: plan-view, status, start-plan(-no-input), web-pair, console-settings(-de), console-status, control-epic. Capture lists in screen-captures/ (states-work, states-settings, states-onboarding, terminal-console, console-notices).
- Tests: the *CommandTest of each class above, WorkChatDialogueTest, Answer*Test, RefusalRendererTest, RuntimeActDialogueTest, ReadVerbExitCodesTest, ExitCodesTest.
- Design: TC 01, 03, 04, 05, 08, 13, 14, 16-26, 28; SH texts-and-languages, work-actions*, decisions*, consents, cleanup-texts, epic-view, system-texts.

**Not checked:** no screen was run; pictures were not opened; core/daemon wire values are unknown (needs "engine" is inferred); design line references beyond those cited; the exact test and transcript lines that break; "in epic" (366) and the "3 läuft" renderer (389) were not located; 091 reports text and 146 tracker address only by key.

Count check: 37 + 38 + 37 = 112 ids, compared with the ids extracted from clusters.md.

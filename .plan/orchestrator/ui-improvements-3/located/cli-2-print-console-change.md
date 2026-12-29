# Findings located in the code: cli-2-print-console-change

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Share: Plans 2 (36 ids), 9 (34), 10 (24) = 94 ids, plus P27-1 to P27-6. Tree: the root of this repository at 0b08262af. Read only; no builds or tests were run, no file changed. "Cause not confirmed" marks what I infer from the code and did not see happen.

## A) Legend
- ROOT = the root of this repository
- O/ = ROOT/pm-operator/src/main/java/de/planmarshall/operator/
- OT/ = ROOT/pm-operator/src/test/java/de/planmarshall/operator/ ; OR/ = ROOT/pm-operator/src/test/resources/
- M/ = ROOT/pm-api/src/main/resources/messages/ ("M/operator" = operator.en.properties and operator.de.properties)
- API/ = ROOT/pm-api/src/main/java/de/planmarshall/api/ ; MOCK/ = ROOT/pm-mock-runtime/src/main/
- DT/ = ROOT/doc/design/terminal-client/ ; DS/ = ROOT/doc/design/shared/ ; SPEC/ = ROOT/doc/specification/cli-and-security/
- OFSA = O/overview/OverviewFullScreenApp.java (holds the inner class OverviewKeyHandler, :2781)
- WRAP = the new common writer for printed lines (see C1)

## B) One line per id

### Plan 2, printed output
298 | open | WRAP (new; seam PmOperator.java:144,196 and PmConsole.java:226), O/PlanCommand, O/SystemCommand, O/WebCommand, O/ConfigCommand, O/RefusalRenderer, O/ActionSupport, O/StartPrompt | - | println everywhere without a width (RefusalRenderer.java:186-190); wrap at words, commands stay whole
039 | open | O/QrCodeRenderer.java, O/ConsoleWebVerbs.java, O/WebCommand.java, O/LanListenerOpening.java | - | QrCodeRenderer.java:49 puts side lines beside the code without a width; print below if too wide
043 | open | O/StatusCommand.java, O/PlanCommand.java, O/EpicCommand.java, O/overview/OverviewFormatting.java | - | OverviewFormatting.java:498 osc8Link has no caller; use it for every PR number
210 | open | O/QrCodeRenderer.java, O/ConsoleWebVerbs.java, O/WebCommand.java, M/operator | - | QrCodeRenderer.java:106 "##", one row per module; leave out when taller than the screen, say so
299 | open | O/WebCommand.java, O/PmConsole.java, M/operator | - | WebCommand.java:115 and PmConsole.java:1117 print ways_in only; print URL, browser, code, then list
300 | open | O/ConsoleWebVerbs.java, O/WebCommand.java, M/operator | - | WebCommand.java:213-216 prints a loopback URL without a word; add "this machine only" line
044 | open | O/ConfigCommand.java, O/ConfigCleanupCommand.java, O/CleanupCommand.java, O/system/SystemView.java, O/ConfigAspectRun.java | - | ConfigCommand.java:2008 fills fixed gaps from the catalogue row; common column helper, longest cell
045 | open | O/tui/Glyphs.java | - | Glyphs.java:247 FALLBACK lacks the multiplication sign and quotation marks; add x, " and '
106 | open | O/planview/ChangesLevel.java | - | ChangesLevel.java:70,420-437 fixed path width; shorten path before figures and mark
126 | open | O/AsciiOutput.java, O/StartPrompt.java | - | StartPrompt.java:80 wraps an already converting writer, newline becomes blank; do not wrap twice (cause not confirmed)
166 | open | O/AcceptEditCommand.java, M/operator | - | AcceptEditCommand.java:355 renderComparison is a table; two labelled lines for size and for digest
167 | open | O/AcceptEditCommand.java | - | AcceptEditCommand.java:382 formatSize uses Locale.ROOT; use the interface locale, as HoldDialogue.size does
264 | open | WRAP, O/AsciiOutput.java, O/ReportsCommand.java, O/CleanupCommand.java, O/RefusalRenderer.java | - | CleanupCommand.java:271 pads before ASCII conversion; convert first, then measure
333 | open | O/tui/Glyphs.java | - | Glyphs.java:262 maps U+21B3 to backslash and "->"; map to "->"
334 | open | O/tui/RowLayout.java, O/tui/TuiLayout.java, O/tui/Glyphs.java | - | TuiLayout.java:803 converts after RowLayout measured; measure the converted text
335 | open | O/StatusCommand.java | - | StatusCommand.java:588 cuts at 80; fold into two lines as DT/15 #status-tree now draws
349 | open | O/planview/ChangesLevel.java | - | ChangesLevel.java:~384 prints path, then figures; right-align figures, cut path in the middle
368 | open | O/StatusCommand.java | - | StatusCommand.java:705 prints the separator with empty counts; leave it out
046 | open | O/StatusCommand.java | - | StatusCommand.java:787,818 drops time, joins and cuts facts; build PLAN-43 row, state with time
047 | open | O/SystemCommand.java, O/system/SystemView.java, M/system | - | SystemCommand footer() is a bare list, SystemView.java:538 left-aligns figures; "→ more:", right-align
048 | open | O/ReportsCommand.java | - | ReportsCommand.java:195,237 print leaf, subject, detail apart; subject once, age and command one line
049 | open | O/overview/OverviewFullScreenApp.java, O/overview/ProjectsOverviewLevel.java, O/PlansCommand.java | design | OFSA:541 loadInitialData uses by() only with a project; group bands or refuse without --project
050 | replaced | O/PlanCommand.java (built with the route, PLAN-43 plans C/D) | - | PLAN-43 message :168: route replaces the tree in print, --all every step; today renderNode :779 cuts silently
168 | open | O/overview/OverviewFullScreenApp.java | - | OFSA:541-548 explorer root returns early, overviewHeaderCounts :1237 gives zeros; load the counts
169 | open | O/ProjectsCommand.java, O/overview/ProjectsExplorerLevel.java | - | ProjectsCommand.java:315 prints served order under "by name" :321; share orderedAllProjects
336 | open | O/StatusCommand.java, M/overview | design | StatusCommand renderProjectNode marker "! %-2d"; write "needs you: 2"; DT/15:~705 still draws bare form
369 | open | O/overview/ProjectsOverviewLevel.java | - | ProjectsOverviewLevel.java:334 counts projects.size(); count enrolled ones only
147 | open | O/EpicCommand.java, O/OperatorActs.java, M/operator, M/control | design | EpicCommand.java:682-1031 has no settings verb; add `epic settings` as list with value and origin
170 | open | O/AcceptEditCommand.java, M/operator | - | AcceptEditCommand.java:206 workspace help hides pending/<entry_id>/entry.json; add verb `entry` or name the path
211 | open | O/PmOperator.java | - | PmOperator.java:407-415 replaces picocli's colours only without attributes; own scheme, bold names
212 | open | O/ConfigCommand.java, M/operator | - | ConfigCommand.java:667,675 print raw keys, :1106 "is not set"; use aspect labels, values, change line
213 | open | O/ConfigCommand.java, M/operator | api, mock | ConfigCommand.java:1206-1215 prints class().wire(); words for each class; with K-1's finding `code`
214 | open | O/CatalogueCommand.java, M/operator | api, mock | M/operator.en:1153 leading blanks are stripped by .properties; write \u0020, name the columns; build with K-1
265 | open | O/ConfigCommand.java, O/CatalogueCommand.java, O/EnrolHarnessCommand.java, O/RolesCommand.java, M/operator | - | ConfigCommand.java:1362,1404,1421 descriptions without values; list them, drop --project where no level exists
350 | open | O/PlanCommand.java, O/ActionSupport.java, M/operator | - | ActionSupport.java TerminationOptions "Work item ID"; remove UC codes, say what the value is
364 | open | O/StartRenderer.java, M/start | api, mock | StartRenderer.java:245 fills {origin} with "domain"; RecipeRef has no domain name; add it or omit

### Plan 9, console
135 | done | - | - | ConsoleCompleter.java:286-303: items without a decision id are skipped since #998 (mock Q-007 not checked)
311 | open | O/ConsoleCompleter.java | api, mock | ConsoleCompleter.java:304 plan title instead of question, :249 project id twice; title (N-1), state glyph, order
312 | open | O/ConsoleCompleter.java, M/operator | - | ConsoleCompleter.java:180 builds the heading with an empty verb; "did you mean" and an own heading
313 | open | O/PmConsole.java, O/ConsoleCompleter.java, M/operator | - | PmConsole.java:501 sets no LIST_MAX, JLine asks in English; list what fits, count the rest
314 | open | O/PmConsole.java | - | PmConsole.java:501 completionVariables ignores NO_COLOR; clear all COMPLETION_STYLE_* then
315 | open | O/PmConsole.java, O/ConsoleCompleter.java, M/operator | - | Same place as 313: no limit; close with "6 more: type a letter"
316 | open | O/PmConsole.java, M/operator | design | PmConsole.java:270 binds Tab to COMPLETE_WORD on dumb too; print one line instead
317 | open | O/ConsoleCompleter.java | - | ConsoleCompleter.java:263-273 ids for five verbs only, options first; ids first for each verb with an id
318 | open | O/ConsoleCompleter.java, O/SystemCommand.java | - | ConsoleCompleter.java:227 --by always plan/epic, SystemCommand --by free String; model/role, refuse others
319 | open | O/ConsoleCompleter.java, O/PmConsole.java | - | ConsoleCompleter.java:201 options before ids, second Tab enters JLine's menu; keep groups and order
400 | open | O/PmConsole.java | - | PmConsole.java:501 leaves COMPLETION_STYLE_STARTING at JLine's cyan; set default foreground
041 | open | O/ConsoleCompleter.java (class ConsoleHistorySearch) | - | ConsoleCompleter.java:514 draws prompt and query only; show the match, say when none fits
320 | open | O/ConsoleCompleter.java (class ConsoleHistorySearch) | - | ConsoleCompleter.java:526 leaves at 27, "OC" stays in the input; read the whole sequence, take the match
136 | open | O/StartPrompt.java, O/WorkChatDialogue.java | - | StartPrompt.java:254 prints the prompt outside JLine, printAbove :202 cannot redraw it; readLine(prompt)
321 | open | O/ConsoleNotice.java, O/ConsoleNoticeBuffer.java, M/operator | mock | ConsoleNotice.java:1299,1312 leaf falls back to the kind; plan name from the report, its own title
322 | open | O/ConsoleNotice.java | - | ConsoleNotice.java:1289 String.valueOf(scope map); print the project's or epic's name
092 | open | O/tui/TuiKeyRegistry.java, M/overview, M/operator | - | TuiKeyRegistry.java:330-345 merges by equal label; name each act, keep Enter and o apart
093 | open | O/tui/TuiScreenDriver.java, O/tui/TuiKeyRegistry.java | - | TuiScreenDriver.java:792 binds no Home/End, digits leak; bind all forms to first and last
120 | open | O/ChatRevisionText.java, M/operator | design | ChatRevisionText.java:54-56 prints "h) chat", h is back there; point to `a actions`
121 | open | O/tui/TuiKeyRegistry.java, O/overview/OverviewFullScreenApp.java | - | TuiKeyRegistry.java:344 hides BACK for OVERVIEW only, planFooter OFSA:502; hide on every root
203 | open | O/overview/OverviewFullScreenApp.java, M/overview | - | OFSA:4249-4268 returns silently; open the ended work or say why not, on both levels
279 | open | O/tui/TuiKeyRegistry.java, M/operator, M/system | - | TuiKeyRegistry.java:639 has its own key for p; use the footer's word
323 | open | O/PmConsole.java, O/OperatorVerbs.java, M/operator | - | M/operator.en:308 help body lists tui as direct verb and web twice; correct the body
355 | open | O/tui/TuiLayout.java, O/tui/TuiKeyRegistry.java | - | TuiLayout.java:592 breaks at any blank, helpGroups :298 knows no state; break between pairs, pass omitted keys
356 | open | O/tui/TuiScreenDriver.java | - | TuiScreenDriver.java:741 menuKeyMap lacks PgUp/PgDn, Esc prefix closes; bind to first and last act
367 | open | O/tui/TuiLayout.java | - | TuiLayout.java:131 CONTINUATION_INDENT 4; hang below the keys column
401 | open | O/overview/OverviewFullScreenApp.java | - | OFSA:2977 handleLocked does not ask helpVisible; let only closing keys act
324 | open | O/PmConsole.java, O/ConsoleStatusBlock.java, M/operator | - | PmConsole.java:448-463 counts waivers as questions; count both separately
325 | open | O/PmConsole.java, M/system | - | PmConsole.java:1707 prints console_older at the greeting too; own text for the start
122 | open | O/HoldDialogue.java, M/operator | - | HoldDialogue.java:354-377 takes every answer but yes as no; explain ?, refuse others, ask again
123 | open | O/ActionSupport.java, M/operator | - | ActionSupport.java:182 askEndReason takes ? as reason; explain and ask again
137 | open | O/dialogue/ChoicePrompt.java, O/StartPrompt.java, O/ActionSupport.java, O/WorkActionDialogue.java, O/WorkChatDialogue.java, O/StartDialogue.java, M/operator, M/start | - | StartPrompt.java:250 leaves the ending to each caller; one prompt ending: Enter, leave, ?
326 | open | O/WorkChatDialogue.java, O/ConfigCommand.java, O/dialogue/ChoicePrompt.java, O/dialogue/StateDialogue.java, O/AnswerCommand.java, O/PlanSettingsDialogue.java, M/operator | - | WorkChatDialogue.java:1541, ConfigCommand.java:264, ChoicePrompt.java:1186 build lists by hand, without Enter; one builder
402 | open | O/FindCommand.java, M/operator | - | FindCommand.java choose()/offered() know no ? and no Enter; explain ?, name Enter

### Plan 10, what changes while the person looks
280 | open | O/overview/OverviewFullScreenApp.java, M/operator | design | OFSA:2520 uses operator.tui.unavailable.too_narrow (M/operator.en:837); short line naming `reports`
327 | open | O/tui/TuiViewStack.java, O/overview/ProjectsOverviewLevel.java | - | TuiViewStack.java:298 keeps the index when the id is gone; select the group that holds it
345 | open | O/tui/TuiScreenDriver.java, O/overview/OverviewFullScreenApp.java, M/operator | design | TuiScreenDriver.run checks the size only at start; decided: view stays, one line with the size needed
042 | open | O/LoadRefusal.java, M/operator | - | LoadRefusal unreachable() yields the unknown-refusal text; own text with start command (snapshot kept since #979)
094 | done | - | - | OFSA:1823 handleSseDisconnect sets connected=false and redraws; the header shows it (#979)
328 | open | O/PmConsole.java, O/StatusCommand.java, M/operator | - | PmConsole.java:1424 and M/operator.en:134,941 name no command; add `runtime start`
095 | open | O/ConsoleNoticeBuffer.java, O/overview/OverviewFullScreenApp.java, M/overview | design | OFSA:412-414 leavingLine knows no lost connection; pass lost and since when
096 | open | O/ConsoleNoticeBuffer.java, O/overview/OverviewFullScreenApp.java, M/overview | - | ConsoleNoticeBuffer.java:109 holds counts only; hold id, plan and command
138 | open | O/AnswerCommand.java, O/HeldPrompt.java, M/decisions | mock | AnswerCommand.java:1785 listens only for held decisions; listen always, close with who answered (part of PLAN-39)
097 | open | O/StatusCommand.java | - | StatusCommand.java:132 is the only use of watch; follow the stream and print again
281 | open | O/SystemCommand.java, M/system | - | SystemCommand.java:132 waits for "system.update", which nobody sends; use system.metrics and runtime.draining
282 | open | O/StatusCommand.java | - | StatusCommand.java:1024-1028 old render prints RUNNING and "none"; use lifecycle_state, omit the unknown
357 | open | O/PlanCommand.java, M/operator | design | PlanCommand.java:414 uses watch only to skip the view, nothing follows; follow, say "following · q ends"
124 | open | O/ActionSupport.java, O/WorkActionDialogue.java, O/HoldDialogue.java, M/operator | - | ActionSupport.java:182 returns null on blank, the verb ends with 1; ask again
258 | open | O/ConfigCommand.java | - | ConfigCommand.java:235-242 throws a refusal at the end of input; leave as q does
259 | open | O/ConfigCommand.java, O/FindCommand.java, O/WorkChatDialogue.java, O/ActionSupport.java, O/WorkActionDialogue.java | - | WorkChatDialogue.java:395, FindCommand.java:413,426, ActionSupport StartLeft catch print nothing; one leaving line
329 | open | O/PmConsole.java | - | PmConsole.java:410 handles only UserInterruptException, dumb gives SIGINT; handle the signal (cause not confirmed)
330 | open | O/PmConsole.java, O/InterruptKey.java | - | PmConsole.java:1050 runs a verb without an INT handler; interrupt the verb, keep the console
331 | open | O/ConfigCommand.java, O/WorkChatDialogue.java, DT/01 | design | q settled as table by #979 (DT/01:301); left: settings Ctrl+D 1, chat Ctrl+C 0 (:400)
403 | open | O/PmConsole.java, O/InterruptKey.java | - | PmConsole.java:411,1043 look for the key separately; print the hint once (cause not confirmed)
139 | open | O/WorkChatDialogue.java, O/ChatStreamFollower.java, M/operator | - | WorkChatDialogue.java:593 posts before followReply draws a prompt; line "sent" first, discard typed Enter
204 | open | O/StartRenderer.java, O/StartDialogue.java, M/start | - | StartDialogue.java:546 stores all lines, the row shows the first; add "…" and the line count
363 | open | O/StartDialogue.java, O/StartPrompt.java | - | StartPrompt.java:254 prompt printed outside JLine, paste redraws from column 0; readLine(prompt) (cause not confirmed)
373 | open | O/StartPrompt.java, O/StartDialogue.java | - | Same seam as 363: JLine counts from column 0; readLine(prompt), then test wide characters (cause not confirmed)

### From the landing of PLAN-27
P27-1 | open | O/actions/WorkActionsClient.java, O/overview/OverviewFullScreenApp.java | - | WorkActionsClient.java:856 runtime(true), called by OFSA:2205 refreshEpic; read without starting; failing test first
P27-2 | open | O/overview/SnapshotRecovery.java, API/ ProjectSummary, ActivePlanSummary, ActiveEpicSummary, EndedWorkItem, UnixSocketHttpClient | api | SnapshotRecovery.run lets a parse error (ProjectSummary Instant.parse) end the thread; catch it, add a read timeout
P27-3 | open | O/SecretReader.java | - | SecretReader readInto catches UserInterruptException and IOException only; clear in every failure
P27-4 | open | DT/01-commands.adoc, SPEC/02-operator-channel.adoc, SPEC/01-cli-and-installer.adoc, OT/PmOperatorProcessIT.java, ROOT/doc/Traceability.adoc | design | #1009 moved the lines: q row now DT/01:301, PM-DIST-1 :452-457, Javadoc PmOperatorProcessIT:~327; sentences not re-judged
P27-5 | open | O/OperatorActs.java | - | OperatorActs.java:86 every web verb but `devices` is an act; except `qr` (and check `copy`)
P27-6 | open | OR/screen-captures/states-*.txt, OT/transcript/ScreenCaptureIT.java | - | The seven states files hold 80x24 almost only; add 120x40 and 200x50

## C) Shared causes and order
1. **Wrapping of printed lines (298, with 039, 044, 046, 048, 166, 264, 335):** there is no common wrapper. Partial ones: O/dialogue/PromptWrap.java, PmConsole.printWrapped (:1186, help only, 78), CleanupCommand.wrapToWidth (80), ProjectCommand.wrap (80, uses length()), TuiLayout.wrap (:592), ChoicePrompt (80), StartDialogue (80).
2. Fixed cuts at 80: StatusCommand.java:184,212,588; EpicCommand.java:137,597; NeedsCommand.java:147; ReportsCommand.java:62; OverviewFormatting.java:911; ProjectsCommand rule of 77.
3. 49 files under pm-operator/src/main/java contain println or printf. Most (grep count): PlanCommand 76, AnswerCommand 66, ConfigCommand 56, ProjectCommand 37, EntryFlow 36, CleanupCommand 36, EpicCommand 34, RolesCommand 33, StatusCommand 28, PmConsole 26, WebCommand 23, CredentialsCommand 23, ReportsCommand 20, StateDialogue 20, RuntimeCommand 18, ChoicePrompt 18, ConfigCleanupCommand 17, EnrolHarnessCommand 15, DecomposeCommand 15, ProjectSelector 14, AcceptEditCommand 14, LessonSourceCommand 13, ProjectsCommand 12, QuestionsCommand 11.
4. Candidate seam: AsciiOutput.of in PmOperator.java:144,196-197 and PmConsole.java:226; most command output passes there. A writer there can convert to ASCII first, then wrap by cells (settles 264 too). It must leave alone: --json, QR codes, prompts printed without newline, the full-screen view. The PLAN-43 message says of 298: build it once, for all printed output.
5. **Prompt outside the line editor (136, probably 363 and 373):** StartPrompt.ask/askRaw/askInline print the prompt, then call readLine() without one; askInlineRaw (:304) already does it right. One change.
6. **End reason (123, 124, part of 137 and 259):** ActionSupport.askEndReason, one function, used by plan cancel, epic cancel and holds.
7. **Leaving, keys, exit codes (137, 258, 259, 326, 331, 402):** each dialogue has its own loop. One change with one builder for the offered keys and one for leaving.
8. **Completion (311-319, 400):** ConsoleCompleter and PmConsole.completionVariables; one change. 041 and 320 rewrite the class ConsoleHistorySearch in the same file.
9. **Help overlay and key registry (092, 121, 279, 355, 367, 401; 093 and 356 in the driver):** one change.
10. **ASCII (045, 126, 264, 333, 334):** Glyphs, AsciiOutput, RowLayout; do it before or with the wrapper.
11. **QR and web (039, 210, 299, 300):** one change. **status (046, 335, 336, 368, 097, 282):** one rewrite of StatusCommand. **Changes (106, 349):** one change in ChangesLevel. **Closing line (095, 096)** and **console interrupts (329, 330, 403)**: one change each.
12. Files most ids touch (from B, ids named there): M/operator about 50; PmConsole 16; OFSA 14 with P27-1; ConsoleCompleter 10; StatusCommand 9; ConfigCommand 9; ActionSupport 6; TuiKeyRegistry 6; StartPrompt 6; WorkChatDialogue 6. The message files are shared by all plans and by the web app, so expect conflicts there.
13. P27-1 goes into the first plan that changes the overview: from this share that is the one with 049, 168, 203, 327 or 345.
14. **Contradictions:** 336 against DT/15 #status-tree, which still draws `! 2 ferry-booking`. 331 against the table rewritten by #979: q with 0 for pause, cancel and start is now design; answer and waiver are missing in it (P27-4). 357 against DT/01:142 (`--watch` only with `--activity`) while DT/16:232 lists it for the plan. 401 (only closing keys act) against 355 (list the acts of the state): decide what the open box is.
15. **Decisions and design that apply:** 345 decided (view stays, one line). 046 answered and 050 replaced by PLAN-43. 335 has a new two-line drawing. The key text `! what needs you` replaces `! what waits` (M/overview.en:154): change with 092/355. "hold" and "pause", "Unblock": the texts of 122, 137 and 259 follow. 213, 214: wire form K-1 changes routes, bodies and the finding's `code`; do them there or after it. 311: titles of decisions come with N-1.
16. **Findings partly wrong or outdated:** 357 says the print follows silently; in the code it does not follow. 042: the view keeps its snapshot since #979, only the text is open. 321: the code prints the id when the event has one; the missing plan name is the mock's `from`. 138: a refused answer already has the words "already answered" (AnswerCommand.java:1545); the live closing is missing. 364: the word twice is the client's; the missing name is the API's.
17. The epic's sentence "Answered by it: the CR2 ids listed in the message" means ROOT/.plan/archived-orchestrators/ui-improvements-2/inbox/archive/rb-43-design-review-time-complex-runs-first-call/rb-43-design-review-time-complex-runs-first-call-001.md:165-175; of my share it names 046, 050 and 298 (and 335 at :153).
18. **Tests that must follow (OT/):** AsciiOutputTest, AsciiOutputPromptsTest, tui/GlyphsTest, tui/TuiLayoutTest, tui/TuiKeyRegistryTest, tui/HelpOverlayTest, tui/ConsoleNoticeBufferTest, ConsoleCompleterTest, PmConsoleTest, PmConsoleBehaviourTest, ConsoleLeavingTest, ConsoleNoticeTest, QrCodeRendererTest, WebEnableLanTest, StatusCommandTest, SystemCommandTest, AcceptEditCommandTest, ConfigCommandTest, ConfigScreensTest, CatalogueCommandTest, FindCommandTest, HoldFrameTest, ControlDialoguesTest, ActionsFullScreenTest, WorkChatDialogueTest, StartDialogueTest and its siblings, InterruptKeyTest, InterruptExitCodeTest, HandlerInterruptExitCodeTest, dialogue/ChoicePromptTest, dialogue/PromptWrapTest, planview/ChangesLevelTest, overview/SnapshotRecoveryTest, overview/OverviewFullScreenTest, OverviewExplorerKeysTest, ProjectsFullScreenTest, SecretReaderTest, GermanHelpTest.
19. **Transcripts and captures:** OR/transcript/{status,console-status,console-settings,console-settings-de,plan-view,control-epic,start-plan,web-pair}.transcript; OR/screen-captures/states-{work,console,dialogues,settings,reports-system,connection,onboarding}.txt, console-notices.txt, terminal-console.txt, 15-cli-footer-and-help-overlay.txt, colour-rule*.txt and the PLAN-*.txt that quote changed lines.
20. **Design documents:** DT/01, 03 (keys, leaving), 04 (Tab, history, Ctrl+C, notices), 05, 08, 15 (status tree, help box, resize, closing line), 16, 17, 18, 19, 24, 25, 26, 28; DS/texts-and-languages.adoc, DS/plan-route.adoc for 050; the text lists DT/13, 21, 22, 23.
21. **Not checked:** nothing was run, so all causes come from reading. Not confirmed: 126, 329, 363, 373, 403. Not opened in full: ProjectCommand, StateDialogue, AnswerCommand and EntryFlow, so 044, 137 and 326 may touch more files. For 265 and 350 I did not list every option. For 135 I did not check whether the mock now serves Q-007. For P27-4 I located the places but did not compare each sentence with the code. Line numbers with "~" are approximate. The web app was not looked at. Test names in 18 come from file names and text searches, not from reading each test.

Id check: Plan 2 = 36 lines, Plan 9 = 34, Plan 10 = 24, P27 = 6; counted by hand, one line per id.

# Findings located in the code: cli-4-setup-projects

> Written by a read-only sub-agent on 2026-12-27 at `a279b859f`; a lead, not a proof. Read each place again before changing it.

Read only, nothing changed. HEAD 0b08262af. All code paths come from reading; no screen was run. "mock/engine" means the mock serves too little and I infer that the real runtime must serve it too (engine code not opened).

## A) Legend
Base: the root of this repository
- O/ = pm-operator/src/main/java/de/planmarshall/operator/
- D/ = O/dialogue/
- A/ = pm-api/src/main/java/de/planmarshall/api/
- M/x = pm-api/src/main/resources/messages/x.{en,de}.properties (2 files; line numbers are en)
- K/ = pm-mock-runtime/src/main/java/de/planmarshall/mock/
- S/ = pm-mock-runtime/src/main/resources/scenarios/
- T/ = doc/design/terminal-client/, H/ = doc/design/shared/
- DOC/ = /Users/oliver/git/plan-marshall-documentation
- SD = D/StateDialogue.java, CP = D/ChoicePrompt.java, SR = O/StartRenderer.java, ST = O/StartDialogue.java, CC = O/ConfigCommand.java, CAR = O/ConfigAspectRun.java, CRED = O/CredentialsCommand.java

## B) Plan 6 (46)
CR2-027 | open | SD, M/onboarding | mock (preselects accept) | SD:772 stateChoices checks no missing model; mark it, no Enter
CR2-028 | open | SD, M/onboarding, S/onboarding.json | mock, engine | M/onboarding:358 "Submitted" is the link label; ask accept, add reject
CR2-029 | open | SD, M/onboarding | - | SD content drops summary when titled; client sentence, key onboard.harness.none.install_one exists
CR2-030 | open | SD, M/onboarding | engine (cause per stage) | SD:1887 isStructural drops `verification`; print stages with result
CR2-031 | open | CRED, M/operator | - | CRED:115 prints usage; list entries with state, expiry, command
CR2-032 | open | CRED, M/operator | - | CRED:678 prints providerHint only; add state, kind, expiry, store
CR2-033 | open | O/SecretReader, CP, M/operator | - | SecretReader:81 raw mode keeps echo on dumb terminal; force off or refuse
CR2-034 | done | - | - | CC:1732 printConsents runs before CC:1739 interact (#979)
CR2-035 | open | O/ConfigCleanupCommand, M/operator | - | ConfigCleanupCommand:390 confirms without printRows; print changed rows with ✎ first
CR2-036 | open | CAR, M/operator | - | CAR:264 prints old lastFacts, then effective values; print before → after once
CR2-037 | open | SD, CAR, CC, D/AspectRunSource, M/operator | mock (project values, origin) | step title, CC:666 printValues, CC:1285 set_done name no level
CR2-219 | open | SD, CP, M/operator | mock (some states serve no params) | SD:816/928 list choices only after Enter; show them in the state
CR2-220 | open | SD, M/onboarding | - | SD:1439/1450 joins fields, BARE_FIELDS:130 prints "yes"; named columns
CR2-221 | open | M/operator, SD, CP | - | SD:786 linkKey: keyless links fall to numbers; add mnemonics
CR2-222 | open | SD, M/onboarding, S/onboarding.json | mock, engine (two consents) | SD:804 keeps served order no, no_advice, yes; fix order, split
CR2-223 | done | - | - | SD:1655 texts with `{` are no label any more (#979); not listed as settled in clusters.md
CR2-224 | open | SD, M/onboarding | - | SD:1450 stringifies a nested map; render proposal's harness, model, effort
CR2-225 | open | CAR, M/operator | mock (checks and date per provider) | CAR:264 prints string facts only; one row per check
CR2-226 | open | S/onboarding.json | mock, engine | providers.failed lacks link fix_credential; client key (M/operator:585) and label exist
CR2-227 | open | D/AspectRunSource, M/operator | - | AspectRunSource:283 one settings_unreachable for all; pass cause and remedy
CR2-228 | open | SD, M/onboarding | - | SD:1450 prints name, cause, fix unmarked; key onboard.harness.choose.usage_partial_missing exists
CR2-229 | open | SD, M/onboarding, S/onboarding.json | mock, engine (harness.confirm facts) | SD:1650 no label for worker_eligible/token_usage; default shown as id
CR2-230 | open | CAR, M/operator | - | CAR:229-231 reportUnused before the stop, raw state id; say "not reached"
CR2-231 | open | CC, M/operator | - | CC:264 printMenuRefusal refuses `?1`; explain the line
CR2-232 | open | SD, M/onboarding, S/onboarding.json | mock | generic "Record this choice"/"Continue" labels; name the next act
CR2-233 | open | M/common | - | common.en:182 label "Tokens"; say "Model tokens"
CR2-234 | open | CRED, M/operator | - | CRED:821 starts the aspect run without heading; name move and stores
CR2-235 | open | SD, CP | mock (token served as text, not secret) | CP:1422 printNotOffered echoes what was typed; ask secret directly
CR2-236 | open | CRED, M/operator | - | CRED:182 "Stored in" before storing; CRED:361 askKind lacks ? and leave
CR2-237 | open | SD, M/common, M/onboarding, S/fully-onboarded.json | mock (only kind, no yes_remember) | client must write the facts by kind
CR2-238 | open | CC, M/operator | - | CC:1775 says CONSENTS_NONE for an unknown kind; name the remembered kinds
CR2-239 | open (dates done, #968) | CC, M/operator | - | CC:1734, 1783, 1785 say the consequence three times; keep one
CR2-240 | open | CC | - | CC:2000 printChoice marks only the current; mark the chosen with ✎
CR2-241 | open | CC, CAR, O/ConfigCleanupCommand, SD, O/EnrolHarnessCommand, O/CatalogueCommand | - | headings printed without Style.Role (e.g. CC:666); use PLACE and DONE
CR2-242 | open | O/PlanCommand, M/operator | - | PlanCommand:2049 one key for four groups; name the group
CR2-243 | open | SD, M/onboarding | - | SD:1413 no onboard.value.os/file; harness id not mapped to its name
CR2-244 | open | D/SpeechDialogue, M/onboarding | - | onboarding.en:91 count 0 reads "Off"; own sentence for none allowed
CR2-245 | open | SD, CAR, M/operator | - | SD:646 and 557 always left_onboarding (operator.en:568); own text for `config`
CR2-246 | open | SD, S/onboarding.json | mock | SD:1830 stepOf guesses completed+1; omit without a served step
CR2-247 | open | O/ConsoleStatusBlock, M/operator | - | ConsoleStatusBlock:189 missing web → "off", :173 version unknown; leave out
CR2-248 | open | O/EntryFlow, O/OperatorContext, M/operator | - | EntryFlow:541 looks at SSH only; use OperatorContext.defaultBrowserOpen's headless check
CR2-249 | open | SD | - | SD:627 only ends the line; rewrite it with ✓ or ✗
CR2-250 | open | O/ConsoleStatusBlock, M/operator | - | same lines as CR2-247
CR2-274 | open | O/RuntimeCommand, M/system | - | RuntimeCommand:484 title only; add looks-for, sends, never lines
CR2-307 | open | O/EntryFlow, M/operator | - | EntryFlow:551 answers no_explanation to `?`; explain the choices
CR2-374 | open | CC, M/operator | - | CC:559 null group never ends "Tokens"; add blank line or group

## B) Plan 7 (38)
CR2-022 | open | O/ProjectCommand | - | :170 reads absent *_count from detail body with plans[], so 0; or drop view
CR2-023 | open | O/StartApi, ST, SR | - (mock already serves reason, project_id, need) | StartApi:251 throws generic refusal for 409 start_refused; use SR:369 refused
CR2-173 | open | A/project/EnrolledProject, S/running-work.json | mock, api | fromMap:127-130 defaults missing readiness to READY
CR2-174 | open | O/projects/ProjectsExplorerLevel, O/ProjectsCommand, O/ProjectSelector, O/ProjectCommand, M/projects | mock (ready plus a need) | raw setup_needs_summary printed; say "setup open"
CR2-175 | open | O/projects/ProjectsExplorerLevel, O/overview/OverviewFullScreenApp, O/tui/TuiViewStack | - | TuiViewStack:75 filters rows of all groups; one deduplicated list
CR2-176 | open | M/projects, O/tui/TuiKeyRegistry, O/ProjectsCommand, O/ProjectSelector | - | projects.en:10 text; TuiKeyRegistry:928 keys do not depend on rows
CR2-177 | open | O/ProjectsCommand, O/projects/ProjectsExplorerLevel, O/ProjectSelector | - | ProjectsCommand:333 display name only, explorer and selector id only; print both
CR2-178 | open | O/ProjectCommand, D/ProjectOnboardingSource, SD, M/projects | mock, engine (choice state) | ProjectCommand:470 shows the served state, always identity
CR2-179 | open | ST | - | ST:835-837 passes empty KEY_TITLE; pass the current title
CR2-180 | open | SR, M/start | mock (title for local changes) | SR:161 ready prints sources, never ready.recipe
CR2-181 | open | SR, ST, M/start | - | SR:262 always asks "Go on?"; key start.recipe.no_option exists
CR2-182 | done (client) | - (rest: K/runtime/StartRegistry) | mock (accepts malformed id) | SR:202 prints the typed id (#980)
CR2-183 | open | SR, M/start | - | SR:228 never reads RecipeRef.takesRequest; mark it
CR2-184 | open | SR, M/start, K/runtime/StartRegistry | mock (failure not on the entry) | SR:294 adoption ignores entry.adoptionFailure
CR2-185 | open | SR, M/start | - | start.en:157 has no {plan} although the detail carries it
CR2-186 | open | SR, M/start | - | SR:453 appends the epoch, JVM-locale zone; use the shared time format
CR2-187 | open | SR, M/start | - | SR:376 prints text(actionKey); print `project setup <id>`
CR2-188 | open | ST, M/start | - | ST:711 pendingActs has no other lesson; key start.source.choose_another exists
CR2-189 | open | SR, ST, O/StartApi | - (needs two more reads) | SR:126 uses option; key start.source.option_count exists
CR2-190 | open | ST, SR, M/start | - | ST:741 asks "1-n" over unnumbered rows; number them, name back
CR2-191 | open | SR, M/start | api, engine (issue open state) | SR:388 title replaces reference; print both
CR2-192 | open | K/runtime/StartRegistry | mock | refusalKey treats every other kind as alone; client follows offers
CR2-193 | open | SR, ST, M/start | - | SR:307 the prompt is only "?"; ask "Which recipe?" (start.recipe.list exists)
CR2-194 | open | SR, M/start | - | start.en:215-216 indents differ; one indent below the source
CR2-195 | open | ST, SR | - | ST:674 prints one bare source line; add step line, all sources, ?, leave
CR2-196 | open | SR, ST | - | SR:183 and ST:816 both print the prompt (same: SR:262, ST:1107)
CR2-197 | open | SR, M/start, K/runtime/StartRegistry | mock (sends no args for issue, lesson) | start.en:40 speaks of a plan with local changes
CR2-198 | open | SR, M/start | mock (reference repeats the count) | start.en:216 hard-codes "untrusted"; drop it for own sources
CR2-199 | open | A/start/EntryResource, K/runtime/StartRegistry, SR, M/start | api, mock, engine, design | EntryResource has no follow-up member
CR2-200 | open | SR, O/SettingNames, M/start | - | SR:471 passes raw reasonArgs landing; name it through SettingNames.value
CR2-201 | open | SR, M/start, K/runtime/StartRegistry | mock | same cause as CR2-197; choose the sentence by the present source
CR2-251 | open | SD, CP, M/operator, M/onboarding, M/projects | - | CP:1254 printStateHelp gives title and keys only; explain state and options
CR2-252 | open | SD, O/ProjectCommand, M/operator | - | SD:740 leave label names no project; add its path
CR2-253 | open | O/ProjectCommand, M/projects | - | ProjectCommand:280, 485 return silently; print ready line and next acts
CR2-254 | open | O/ProjectSelector | - | ProjectSelector:421-422 raw phase and state; use the overview words
CR2-308 | open | SD, O/ProjectCommand, O/PmConsole, O/EntryFlow, M/operator | - | SD:1304 stepLine has no level; add "project <id>", greeting names it
CR2-370 | open | SR, ST | - | SR:183 prints the prompt before ST:813 asks(); same edit as CR2-196
CR2-375 | open | M/operator | - | operator.en:174 "set up up to step"; German is fine

## B) Extras
**X-harness** (work package tasks 1-5, then the options)
- Counts from one grep for the old names, tests included: pm-api 23, pm-operator 18, pm-mock-runtime 5, pm-web-app 3, pm-relay 0, pm-exec 0, pm-web-e2e 0. Total 49, before the choices readers below and the documents. The package text names pm-relay and pm-web-e2e; I found no hit there.
- pm-api main: A/host/{HostDetection,ProfileDocumentReader,package-info}, A/intent/{IntentDecider,PlanIntentResource}, A/resource/HarnessEnrolmentResource, profiles.index, profiles/{antigravity,claude,codex,opencode}.json, M/system. A/system/RuntimeMetrics hits on text only; A/report/PlanCompletionReport has its own FIELD_DECISIONS, which stays.
- pm-api tests: 7 in api/host, IntentContractTest. The package move touches every file in A/host.
- pm-operator main: ClientCommand, ConfigCommand, EnrolHarnessCommand, HarnessDiscovery, OperatorGate, PmOperator, system/SystemView. Tests: ClientCommandTest, ExitCodesTest, HandlerInterruptExitCodeTest, HarnessDiscoveryTest, OperatorD4FindingsTest, OperatorGateTest, OperatorGateScopeTest, PmOperatorProcessIT, RefusalStreamTest, SystemFullScreenTest, tui/RowLayoutRolesTest. The package also names OperatorActs and PmConsole.
- mock: onboarding.json, reports-and-system.json, FullyOnboardedScenarioTest, IntentScenarioTest, OnboardingScenarioTest.
- Choices: web src/lib/api/client.ts, intentWireCatalogues.test.ts, components/PlanIntentPanel.svelte with its test; `"decisions"` also stands in fully-onboarded, running-work and typical-run.json (separate intent from operator decisions by hand).
- Options: ClientCommand.java:178/200/222 install, update, remove have no @Option at all. Needed: `--scope user|project` on all three, `--yes` on install and update only (01-cli-and-installer.adoc:357-370); `--yes` is refused when enforcement weakens (:381).
- Every subcommand but `status` must become a runtime request (:357). That is new behaviour, not a rename: keep it a separate step.

**X-kit** (kit, export, the never built verbs)
- Kit design is complete: H/kit.adoc (316 lines, texts from :228); T/01-commands.adoc:122; T/08 settings row 14; T/17 own-settings line 8; H/project-onboarding, H/starting-work.
- Verbs: `kit add|update|remove|check|allow|deny|labels|technology` (01-cli-and-installer.adoc:132-136).
- Nothing exists in code: no kit record in pm-api, no `kit.*` key, no mock route, no command. Routes specified: `GET /machine/kit`, `/projects/{id}/kit`, `/epics/{id}/kit` (DOC 01-processes-and-transport.adoc:209), acts `kit_allow`, `kit_deny` (:177). I found no body definition in 02-local-api-resources.adoc: settle it before the plan.
- To build: a pm-api kit package, a new pack M/kit registered in MessageCatalogue, mock routes and scenario states, O/KitCommand, PmOperator, OperatorActs, console verb list, `config` row 14 in ConfigCommand. This is a plan of its own.
- Export: `decision-log export [--project] [--kind]... [--point]... [--since] [--calibration] --out <dir>` (02-operator-channel.adoc:95 and :171). Never overwrites, needs no confirmation, sends nothing out, the runtime audits the counts.
- Route found: `GET …/decision-log` per plan, epic and workspace (DOC 01-processes:215), read only. No export or audit route found: open question to the engine. No client record: A/report/DecisionRecord is the report's, not the log's. No T/ transcript exists for the export; the design comes first.
- `waive|decline|unwaive|waivers` as verbs: T/01-commands.adoc:200; 01-cli-and-installer.adoc:149-150 (also :61); 02-operator-channel.adoc:38, 65-68 and its waive section; implementation-watch/cli-and-security.adoc:107-129 (PM-WATCH-CLI-22, -24); specification/cli-and-security.adoc:58. No code registers them.
- Keep `answer --action waive|decline` (T/01:152), H/decisions.adoc:174 and T/14: that is the surviving way. T/01:200 also lists `decision-log export` as open: remove it there once built.

**X-catalogue** (K-1, DOC 02-local-api-resources.adoc#catalogue-bodies)
- Specified: one `revision` per catalogue file; `PUT …/records/{key}` with `revision`, `members{}`, `confirmed[]`; `DELETE …/records/{key}` with `revision`, `members[]`; switching on or off is setting member `enabled`; the read also answers `findings[]`.
- Today terminal and mock agree with each other on another form: `/records/{key}/members/{member}`, `/actions/enable|disable`, a revision per record (K/http/MockCatalogueRoutes.java:28-33, 235; O/CatalogueCommand.java:120-190, 262, 282, 301).
- Change: O/CatalogueCommand (paths, bodies, revision from the document, print `findings`), K/http/MockCatalogueRoutes, tests CatalogueCommandTest, MockCatalogueRoutesTest, ReadVerbExitCodesTest.
- Both sides must change in one pull request. pm-api has no catalogue record; the command parses by hand, and the web will need the same bodies.
- `code`: A/config/ConfigCheckFinding.java has file, pointer, line, reason, class and no `code`. Add it there; also K/http/MockConfigRoutes, S/fully-onboarded.json, ConfigCommand's check output, ConfigCheckCodecTest, MockConfigRoutesTest, ConfigCommandTest, MockRuntimeEngineTest.
- Catalogue findings carry the same members plus `level` and `key`.
- T/01-commands.adoc:188 prints file, pointer, reason, class: decide whether the terminal shows `code`. The web settings wait for a design.

## C) Notes for cutting
**Shared causes**
1. Generic state rendering (SD:1399-1660): 027, 028, 029, 030, 220, 224, 228, 229, 232, 237, 243.
2. Prompt, keys and help of a state (SD:644-816, CP): 219, 221, 222, 235, 245, 251, 252.
3. Step line and level (SD:1304, 1830): 037, 246, 308.
4. Result of a `config` run (CAR:219-290): 036, 225, 230, 245, part of 037.
5. Prompt printed twice (SR:183, 262): 196 and 370 are one edit; 181 touches the same line.
6. "Alone" sentence: 197 and 201 are one edit; 192 sits in the same mock method.
7. Refused start: 023 and 187 (023 only routes to the text 187 corrects).
8. Status block: 247 and 250 are one edit. Project rows: 173, 174, 177, 175.

**Files many ids touch** (production ids): SD 23, M/operator 27, M/start 18, M/onboarding 14, SR 20, ST 11, CC 6, CRED 4, CP 4, CAR 5, S/onboarding.json 6. Counts are from the lines above, rounded by hand.

**One change each**
- SD and CP groups 1-3 rewrite one component: one plan, or strictly in sequence. 178, 251, 252, 308 of Plan 7 belong to it, so Plans 6 and 7 cannot run in parallel as cut.
- SR/ST ids (179-201 without 182 and 192, plus 023, 370): one plan, in sequence with nothing else on `start`.
- Independent of both: CRED with SecretReader (031-033, 234, 236); CC with cleanup (035, 231, 238-240, 374); EntryFlow with status block (247, 248, 250, 307); project rows (173-177, 022, 254).
- X-harness edits ConfigCommand, EnrolHarnessCommand and onboarding.json: run it alone, before or after Plan 6. X-catalogue shares ConfigCommand and fully-onboarded.json.

**Contradictions**
- 029 (and 030) propose showing the runtime's summary; the decision says the clients write the sentences. Do the latter.
- 022: T/01-commands.adoc:187 has no verb for one project, while :42 of the same file lists `project <project_id>`. The design contradicts itself; decide keep or drop.
- 177: the design (H/project-explorer.adoc:61) wants the display name and the id after it. The full-screen view shows only the id, so it is wrong too.
- X-kit: the operator dropped the waiver verbs, but #1009 lists them again in the specification and the watch.

**Findings that are wrong, settled or not the client's**
- 223 is settled by #979 although clusters.md lists it open; the now unused text onboard.auto.consent.tokens could show the estimate.
- 034 and 182 settled as noted there; 239 half.
- 192 is purely the mock; 226 and 222 mostly mock and engine. The client part of 178 cannot be proven until a choice state is served.
- 023 is the client's, not the mock's: the mock sends project and need (MockRuntimeEngine gateAllows).

**What must follow**
- Tests: StateDialogueTest, StateDialogueRolesTest, StateDialogueSecretTest, ChoicePromptTest, DialogueDefaultsTest, DialogueSafetyTest, OnboardingCatalogueTest, OnboardingKeySetTest, SpeechDialogueTest, AspectRunSourceTest, ConfigCommandTest, ConfigScreensTest, CredentialsCommandTest, CredentialsVerbsTest, SecretReaderTest, CleanupCommandTest, EntryFlowTest, EntryFlowStaticsTest, StartRendererTest, StartDialogue*Test (5), ProjectCommandTest, ProjectSelectorTest, ProjectsFullScreenTest, ProjectsExplorerLevelTest, OverviewExplorerKeysTest, ConsoleTextsTest, LiteralTextGuardTest, MnemonicCollisionTest (new keys of 221).
- Capture sets (pm-operator/src/test/resources/screen-captures): states-onboarding, states-settings, states-dialogues, states-work, states-connection, states-console, terminal-console, 22-cli-state-dialogue-onboarding, 32-cli-config-contract, 91-cli-interrupt-and-transcripts, 94-cli-coderabbit-residue, PLAN-19, 20, 24, 33, 219, 241, 244.
- Design: T/03-dialogues, T/05 to 08 transcripts, T/13 texts, T/17-projects, T/18-starting, T/20 texts, T/25-system, T/26-cleanup, T/04-console, H/starting-work, H/project-explorer. 199 needs design first.

**Not checked**: engine source; screens (nothing run); web screens for the same causes, only that EnrolledProject and EntryResource are read there; which tests assert each old text; every hit of the capture sets (chosen by name and by a text search); exact count of changed files per plan.

Check: 84 ids, one line each (46 + 38), plus the three extras.

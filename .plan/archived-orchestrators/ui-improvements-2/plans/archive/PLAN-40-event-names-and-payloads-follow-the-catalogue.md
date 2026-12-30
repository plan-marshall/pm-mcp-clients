# PLAN-40: The clients name and read the events as the catalogue has them

epic: ui-improvements-2
workstream: WS-06

> Staged plan spec, one shippable unit. Staged 2026-12-25 on the operator's word ("yes"), from the inbox message `clients-doc-status-2026-12-25-003` and the open defect G27. Every fact below was read again at clients `48672fd5f`, core `eff863f8b` and documentation `a6c9d33`.
>
> What is NOT here, and why: a record for every event of the catalogue that has none today (nobody would use it); the routes; the engine's or the daemon's side; the answers that G27 expected as questions, because the documents already give them (Standing Constraints, _The two rules that settle most differences_).
>
> Extended 2026-12-26 at the drain: Deliverable 8 (the contract's closed lists, from the document review of 2026-12-25), and the answers of the owners on P-1 and on the events (`clients-input-2026-12-26-001`; clients #992, documentation #294). The lists are read at clients `cf39cd35b`.
>
> Extended 2026-12-25 to seven deliverables at the `analyze` of PLAN-37: core answered two contract points of REQ-7 (Deliverables 5 and 6), and Deliverable 7 takes what PLAN-37 left. The number of deliverables of a staged plan may grow to eight by the leftover rule. Deliverables 5 to 7 share no file with 1 to 4 except the mock's engine and its scenarios.
>
> Read again 2026-12-27 at clients `1545b9b91` (after PLAN-27 and PLAN-39), documentation `5bc96b3` and core `9e8148d17`. PLAN-39 changed no event record, no `EventName`, `LinkRelation` or `ApiErrorCode`. Built already: `settings.changed` is sent for writes of the configuration (#996), the mock's decision events carry address and scope (#997), a notice's command has one derivation (#980). New in the text: the decision events, `plan.wait_changed`, the names the mock invents beyond the eight, thirteen error codes instead of six, thirty files.
>
> Read again 2026-12-27 in the evening at clients `a91271843` (after PLAN-43, #1006, #1008 and #1009), documentation `bbee0fc`. Eleven files of the surface changed; `MockRuntimeEngine` serves `time` beside two answers and `OverviewFullScreenApp` closes its terminal differently, so line numbers moved and no claim fell. The event catalogue changed its links only. New: two error codes, the moved sections of the Local API, and the scenario `typical-run`, which sends no event and has seven calls with results without a `call_id`: it stays as it is, or its generator (`pm-mock-runtime/scripts/typical-run/`) is changed and run, never the JSON by hand.

## Objective

The event catalogue of the specification is the closed list of what the runtime streams to both clients. `pm-api`, the mock runtime and the clients have drifted from it: eight names in use are not in it, four of its names are missing in `pm-api`, and most of the affected records have other members. The mock and the clients agree with each other, so no test shows it. Today the effect is visible only against the mock: a pause made in the terminal is announced as `plan.paused`, which neither client follows. Against a daemon that keeps to the catalogue, the clients would miss what they read from invented members, such as who drains the runtime. No daemon sends these events yet, so the change is still cheap.

## Deliverables

1. **`pm-api` has one name and one record per event, with the catalogue's members**
   - What: (a) *Names*: `EventName` gets `favourites.changed`, `workflow.unit_put`, `workflow.unit_deleted` and `plan.wait_changed`. `machine.settings_changed`, `onboarding.step_completed`, `project.enrolled`, `project.released` (as an event; the report kind of that name stays), `plan.paused`, `plan.resumed`, `plan.cancelled` and `landing.failed` go, with their records; what they said is `settings.changed`, `progress.changed`, `project.changed`, `activity.changed`, `scope.ended` and `hold.opened`. (b) *Members*: the records of `hold.*`, `phase.changed`, `task.off_track`, `state.*`, `subworkflow.*`, `step.*`, `report.read`, `runtime.draining`, `cleanup.decided` and `decision.closed` get the members the catalogue names and lose the others. Since #992 the catalogue also has `plan.wait_changed` (`plan_id`, `state_entered_at`, the first open `wait`), which gets its name, its record and an event of the mock; showing it belongs to the plans for the time. `project.mark_changed` and `epic.mark_changed` carry ids only: record and mock lose the mark, and both clients read the project or the epic again. The *decision events* carry the address, `revision`, `channel` on `answered` and `closure` on `closed`: `decision.opened` and `decision.changed` lose the envelope, `decision.answered` loses `answer`, `device` and `request_id`. Both clients read the decision at its address instead (`DecisionView.svelte`, `announcedDecisionOf` in `runtime.ts`, `ConsoleNotice.questionLine`), and a client knows its own answer from the response to its own act; a case that this does not cover is a question for the hub, never an extra member. `report.sent` and `cleanup.job_opened` lose the objects they carry whole. The remaining event records are compared in the same pass, and the landing report has one row per record with what changed. (c) *Duplicates*: `task.off_track`, `device.renamed` and `device.revoked` keep one record each; the three records of `api/web`, which have no caller, go. (d) *The guard*: a test reads the tables of `06-event-catalogue.adoc` and compares the names in both directions and the members of every record.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: the guard test finds no difference, and it fails at 48672fd5f for a name missing in `pm-api`, for a name missing in the catalogue and for a record with another member; none of the eight names is an event name in a main source of `pm-api` (the report kind `project.released` stays); one record per event name is left (evidence order: `test-first`).
2. **The mock sends only what the catalogue has**
   - What: The mock builds many payloads by hand, so a record alone does not hold it to the contract. Its acts send the catalogue's events: a pause, a start and its point as `activity.changed`, an end as `scope.ended`, a started plan or epic as `scope.started` (today `plan.started` and `epic.started`), a changed order of favourites as `favourites.changed` (today a `project.changed`), a machine setting as `settings.changed`, a completed step of the onboarding as `progress.changed`, one `report.read` for all reports of a marking. `runtime.draining` and `cleanup.decided` have the catalogue's members. The names the mock invents beyond the eight (`unit.*`, `source.pr_observed`, `source.local_changes_captured`, `source.lesson_claimed`, `source.lesson_retired`, `epic.decomposition_updated`, `epic.launchable`, `intake.created`, `project.unenrolled`, `store.edit_accepted`, `entry.opened`) become the catalogue's or go; `EpicDecompositionView.svelte` follows two of them and follows `epic.decomposition_changed` instead. A changed consent of the machine sends `settings.changed` too. The place that sends an event refuses a name or a member the catalogue does not have, and so does the loading of a scenario, as `05-mock-runtime.adoc` (_Validation at load_) requires. What the mock needs for itself (`$internal`, the drain's generation) never reaches a client.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test pauses a plan over HTTP and reads `activity.changed` with `pausing` and the point on the runtime's stream, and fails at 48672fd5f; the same for an end, a start, the favourites, a machine setting and an onboarding step, each failing at 48672fd5f; a scenario with an unknown member does not load and the message names the file, the state and the member; every scenario loads (evidence order: `test-first`).
3. **The web app reads the catalogue's members and nothing else**
   - What: `runtime.ts` guesses between spellings (`who`, `by`, `draining_by`; `count`, `remaining_count`, `remaining_work_count`) and keeps a list of names outside the catalogue (`RUNTIME_EVENT_NAMES_OUTSIDE_CATALOGUE`). It reads the catalogue's member, and reads the resource for what the event does not carry: the items a drain still waits for, and who decided a cleanup and when. The list of exceptions goes, with `machine.settings_changed` and `onboarding.step_completed` replaced. `favourites.changed` refreshes the project views. A `settings.changed` with the level `machine` reads the machine's settings and its speech role again; today only the methods of the projects are read again (`landings/PLAN-39.md` L3-9). Where a resource does not name a fact either, the screen leaves the sentence out rather than guess, and the landing report names the fact for the hub.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test sends `runtime.draining` with the catalogue's members and finds who asked and the items read from the resource, and fails at 48672fd5f; a changed order of favourites and a machine setting changed in another client show without a reload, each in a test that fails at 48672fd5f; the names the store follows are all members of `EventName`, without an exception list; no alternative spelling is left (evidence order: `test-first`).
4. **The terminal reads the catalogue's members and nothing else**
   - What: The console's notice of a hold takes what it is on from the event's `scope` in the envelope, no longer from `subject_kind` and `subject_id`; the command stays the one derivation of PLAN-39 Deliverable 8. `landing.failed` goes from `EventKind`: a failed landing is `hold.opened` with the kind `landing_failed`. The overview's drain banner and `PmConsole` follow the new members of `runtime.draining` and `report.read`. The fallbacks for events without an envelope go where no sender is left. `CleanupCommand.decidedElsewhere` reads `who` of a refusal without `CleanupDecidedEvent`, which loses that member, and `doc/Traceability.adoc` names the guard test.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test sends each hold kind in the catalogue's form, for a plan and for an epic, and asserts the whole notice line; the notice of a failed landing comes from `hold.opened`; the drain banner names who asked and how many items are left from the catalogue's event and the resource, and fails at 48672fd5f; the transcripts of the console are unchanged, or the landing report explains each line that differs (evidence order: `test-first`).
5. **A result stands at its own call**
   - What: Added 2026-12-25 on core's answer (`pm-mcp-core-closure`; core PLAN-CL-102, #1231). An activity entry of the kinds `tool_call` and `tool_result` carries the harness's own id as `call_id`, 1 to 128 characters, and leaves it out where the harness reports none, where it is longer, or where masking would change it (`activity-entry.schema.json`; core's ADR `core-queue/015`). `ActivityEntry` has no such member, and both clients pair by order (`ActivityLines`, `display/activity.ts` `resultsByCall`), which is wrong as soon as two calls run at once. The record gets the member. Both clients pair by `call_id` within the attempt where both entries have it, and by order among the entries without one; a result whose id no call has is assigned to nothing. The shipped profiles `claude.json` and `opencode.json` map the id with the pointer `call_id` in both kinds, read from a real line of that harness's output; a harness whose output has no id keeps the profile without the pointer, and the landing report says which. `codex.json` and `antigravity.json` map neither kind and stay. The mock's scenarios have two overlapping calls with ids and one pair without. `shared/plan-view.adoc` and `16-plan-view.adoc` say how a result finds its call.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: in each client a test with two calls whose results arrive in the other order finds each result at its call, and fails at c6e7e5933; entries without an id are paired by order as before, also when they stand between entries with one; a result with an unknown id is drawn at no call; a test reads the pointer of each profile that has one against a recorded line of its harness (evidence order: `test-first`).
6. **The request of a pairing code names its verb**
   - What: Added 2026-12-25; the clients' proposal P-1 is accepted (the message of `pm-mcp-core-closure` the operator handed over). `POST /api/v1/web/pairings` carries `verb` with `pair` or `open`. `web pair` and the opening of the network listener send `pair`; `web open` sends `open`; the entry sends `open` on the desktop, where it opens the browser itself, and `pair` in an SSH session. The mock refuses a request without the verb or with another one, and gives the device the redemption creates that `paired_by`, so a second start on the desktop finds its browser and issues no code. `PairedDeviceResource.pairedBy` knows `pair` and `open`; `entry` goes. `01-cli-and-installer.adoc` names the member where it describes each of the four places.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test per place reads the sent verb, the entry in both surroundings, and fails at c6e7e5933; against the mock a desktop start, the redemption of its code and a second start issue one code and open no pairing page again; a request without a verb is refused (evidence order: `test-first`).
7. **What the microphone left behind**
   - What: From `landings/PLAN-37.md`, all read again at `c6e7e5933`. (a) `Escape` closes the dialog on top: a recording's own binding (`VoiceInput.svelte`, `modal: false`) wins today over every dialog that was registered before it, so `Escape` in the command palette drops the recording and leaves the palette open. (b) `error.transcription_failed.cause` says that nothing of the recording was kept, beside _Try again_ for the recording the field holds; it says what is true for the runtime and does not contradict the field, in `en` and `de`. (c) Two tests that cannot fail for what they claim: the end-to-end test asserts the requests of the chat again after the dictation into a decision's own words (`voice.spec.js:203,217`), and `VoiceInput.test.ts:321` waits for the text the app shows. (d) Sentences that are not true: the level meter and _No sound arrives_ belong to the methods that record and not to the browser's recognition (`chat.adoc:222,223`, `components-chat.adoc:93`); `components-chat.adoc:100` names the tests there are; `UX-P-03` names the findings review as a dialog without a template. (e) `voice-local-limit.adoc` gets the retry after a failed provider into its second task, and `chat.adoc` says that the limit is not kept yet. (f) `PM-WATCH-CLI-34` is handled as the lifecycle of the watch says for a guarded item, with its backlink.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test opens the palette over a running recording, presses `Escape` and finds the palette closed and the recording running, a second `Escape` cancels it, and it fails at c6e7e5933; `Escape` in a dialog around the field still cancels the recording first; the test of the failed method reads the new sentence; the end-to-end test fails when a dictated text is sent from the decision (shown once by a planted send, not kept); each sentence of (d) names what the code does (evidence order: `test-first`).
8. **The contract's closed lists: relations and error codes**
   - What: Two closed lists of `pm-api` lag behind the documents. (a) `LinkRelation` has six values; the hypermedia format of core (`01-representation-and-link-forms.adoc`, _Resources_, on `origin/main`) has thirteen: `self`, `project`, `epic`, `plan`, `process`, `activity`, `detail`, `next`, `prev`, `status`, `web`, `credentials`, `events`. `STOP` names an act and goes; an act is never a relation. (b) `ApiErrorCode` lacks fifteen codes: `tool_not_offered` (400), `item_not_registered` (404), `item_in_use`, `provides_conflict`, `ecosystem_not_on_machine`, `name_taken`, `replacement_invalid` and `refines_invalid` (409; the last two new with documentation #296), `source_unreachable` (502), and `pin_missing`, `release_url_missing`, `import_invalid`, `pin_unchanged`, `rebaseline_stale` and `local_transcription_unavailable` (`01-processes-and-transport.adoc`, the whole list; `identity_mark_in_use` stands only at the refusal of a mark there and stays); the web app's test already uses the text key of the last one. (c) `EntryCatalogueTest` checks a sentence with the command `pm-operator web lan`, which does not exist; it uses the command the entry prints. The clients show a code they meet with its text; no client gets a new act here.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer

Done when: a test holds the relations and the error codes against the two documents' lists in both directions and fails at cf39cd35b for STOP, for a missing relation and for each of the fifteen codes; every new code has its text in both languages; no class names STOP (evidence order: `test-first`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **The catalogue is the target and is not changed here.** `doc/specification/runtime-model/06-event-catalogue.adoc` is this repository's file, but core and the hub build on it. A member a client seems to need and the catalogue lacks is a question for the hub, listed in the landing report, never an extra member.
- **The two rules that settle most differences**, both in `plan-marshall-documentation`, `02-local-api-resources.adoc#event-streams` (until 2026-12-27 in `01-processes-and-transport.adoc`; documentation #296 moved the resources, the events and the forms of the acts there and left the routes and the error codes in `01`): the envelope already carries `event`, `at` and `scope` (`kind`, `id`, `project_id`), so no payload repeats the instant or the scope beyond what the catalogue lists; and "a client that needs more reads the resource the event names". By them `decision.closed` carries `closure`, and `cleanup.decided` carries neither who nor when (questions 3 and 4 of the brief `engine-contract-questions.md`).
- **One known difference between the documents**: `#process-events` of the same file says a node's event carries its "new state", core's `ProcessEvents.Event` has a `state`, and the catalogue lists `state_id` and the state's kind. The catalogue counts here; the landing report repeats the difference for the hub. No client reads that member.
- **The other repositories are read at their `origin/main`** with `git show origin/main:…` after a fetch, never changed.
- **Nothing is proven against a daemon.** The documents and the landing report say so.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **A reviewer's request is checked against this spec and the catalogue before it is followed.**
- Order: 1, then 2, then 3 and 4. The guard of Deliverable 1 is written first. 5, 6 and 7 are independent of them and of each other. If the change is split (_Setup_ 1), 1 to 4 are one part and 5 to 8 the other. About 140 files are expected, and a pull request holds at most 90 (the operator, 2026-12-26), so it is split. Where 1 to 4 alone pass 90, the new names, records and the mock's sending come first with both clients still building, and the old names, the refusal and the guard's second direction follow.
- **P-1 stands in the owners' documents** since 2026-12-26: `cli-and-security/03-web-server.adoc`, _Pairing Protocol_ (`verb` is required, `pair` or `open`), `01-cli-and-installer.adoc` here, and core's `web-devices.schema.json`. Deliverable 6 is built as written; only the documents' sentence is there already.
- **`call_id` is untrusted and optional.** It is compared and never shown, stored or used as a key of anything else.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20400 -Dpm.web.port=20401`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20400`, app `20401` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No timer wait in a test. Pre-1.0: no shim, no second spelling kept beside the specified one.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1) so that each part builds alone.
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `EventName` lacks `favourites.changed`, `workflow.unit_put`, `workflow.unit_deleted` and `plan.wait_changed`; the eight names of Deliverable 1 are used in `pm-api` and not in the catalogue — read at `48672fd5f`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: catalogue against EventName read by a leaf, plan.wait_changed added to the claim
- OBSERVED: the members of the records named in Deliverable 1 differ from the catalogue's tables — read at `48672fd5f`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: RuntimeDrainingEvent, HoldChangedEvent, PhaseChangedEvent read by a leaf
- OBSERVED: the mock's plan acts send `plan.paused`, `plan.resumed` and `plan.cancelled` (`MockRuntimeEngine.java:6986-7009`), and no main source of either client names one of the three — read at `48672fd5f`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:6986-7009, lines corrected
- OBSERVED: the web app reads `who`, `by` and `draining_by`, and `count`, `remaining_count` and `remaining_work_count` as alternatives (`runtime.ts:1503-1522`, `:1790`) — read at `48672fd5f`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: runtime.ts:1503-1522 and 1790, lines corrected
- OBSERVED: core's `ReportService.Announcement` carries the list of the reports read, and `ProcessEvents.Event` has `nodeId`, `firing` and `outcome` — read at core `eff863f8b`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: core 9e8148d17: ReportService.java:244, ProcessEvents.java:129
- HYPOTHESIS: the resources of the system and of the cleanup name the items a drain waits for, and who decided a cleanup and when — confirm in Deliverable 3 at the route table of `01-processes-and-transport.adoc`, at `02-local-api-resources.adoc` and at `pm-api`'s `system` package
  - verdict: contradicted | checked_at: 3742d47e18e781fcc082ec6c48be259732f1e347 | by: ui-improvements-2/analyze | rescoped: no | evidence: half true: RuntimeStatus names the items a drain waits for, no resource names who decided a cleanup or when (CleanupJob.java:26-33)
- HYPOTHESIS: the tables of `06-event-catalogue.adoc` are regular enough to be read by a test; where a payload is prose, the test holds the members in a literal list beside the row's name — confirm in Deliverable 1
  - verdict: unverifiable | checked_at: 3742d47e18e781fcc082ec6c48be259732f1e347 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: not tried: ADR 002 forbids a test that reads documentation; the guard holds the catalogue as a literal table (the operator, 2026-12-27)
- OBSERVED: core's `activity-entry.schema.json` has the optional `call_id` (1 to 128 characters) and `harness-profile-v1.schema.json` the pointer in both kinds; no source of this repository names it; `claude.json` and `opencode.json` map both kinds, `codex.json` and `antigravity.json` neither — read at core `caa43b80f` and clients `c6e7e5933`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: core activity-entry.schema.json:18, harness-profile-v1.schema.json:320; no call_id in the clients
- OBSERVED: no request for a pairing code names a verb; the four places are `WebCommand` (`web pair`, `web open`), `EntryFlow`, `LanListenerOpening` and `ConsoleWebVerbs` — read at `c6e7e5933`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: WebCommand.java:195 and EntryFlow.java:827 send without a verb
- HYPOTHESIS: the output of Claude Code and of OpenCode carries the id in the line of the call and in the line of the result, at a place one pointer reaches — confirm in Deliverable 5 at a recorded line
  - verdict: corroborated | checked_at: 3742d47e18e781fcc082ec6c48be259732f1e347 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: one pointer reaches the id on the recorded lines; that the line also selects the kind was not part of the claim and is false for both harnesses

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventName.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/event/EventKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/HoldChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/PlanControlEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionAnsweredEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionClosedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/entry/DeviceRenamedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/entry/DeviceRevokedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/onboarding/MachineSettingsChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/onboarding/OnboardingStepCompletedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/PhaseChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ProjectWorkChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/TaskOffTrackEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/InstanceChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/StateEnteredEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/StateLeftEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/StepClosedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/StepOpenedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/SubworkflowCalledEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/SubworkflowReturnedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/TaskOffTrackEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/project/ProjectChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/project/ProjectEnrolledEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/project/ProjectReleasedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReportReadEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReportSentEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/system/CleanupDecidedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/system/CleanupJobOpenedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/system/RuntimeDrainingEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/web/DeviceRenamedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/web/DeviceRevokedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/web/StreamClosedEvent.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/control/ControlRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/entry/EntryCataloguesTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/entry/EntryRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/event/EventEnvelopeTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/event/EventKindTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/onboarding/OnboardingRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/overview/OverviewRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/process/ProcessTreeTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/project/ProjectRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/report/ReportRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/system/SystemRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/web/PairedDeviceTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioLoader.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatNarrativeCompletenessTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatRevisionQueueTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ChatWindowAndNarrativeTruthTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ControlScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/EntryScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/OnboardingScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SpeechRoleScenarioTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeHoldTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewFullScreenAppTest.java`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.test.ts`
- OBSERVED: `pm-web-app/src/lib/stores/refreshEvents.ts`
- OBSERVED: `pm-web-app/src/lib/stores/refreshEvents.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/epicEvents.ts`
- OBSERVED: `pm-web-app/src/lib/views/epicEvents.test.ts`
- OBSERVED: `doc/design/web-app/machine-settings.adoc`
- OBSERVED: `doc/Traceability.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/ActivityEntry.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/process/ActivityEntryTest.java`
- OBSERVED: `pm-api/src/main/resources/profiles/claude.json`
- OBSERVED: `pm-api/src/main/resources/profiles/opencode.json`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/entry/PairedDeviceResource.java`
- OBSERVED: `pm-api/src/main/resources/messages/error.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/error.de.properties`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/ActivityLines.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewCommandTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/LanListenerOpening.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java`
- OBSERVED: `pm-web-app/src/lib/display/activity.ts`
- OBSERVED: `pm-web-app/src/lib/display/activity.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.svelte`
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/shortcuts.ts`
- OBSERVED: `pm-web-e2e/tests/voice.spec.js`
- OBSERVED: `doc/design/shared/plan-view.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`
- OBSERVED: `doc/design/web-app/chat.adoc`
- OBSERVED: `doc/design/web-app/components-chat.adoc`
- OBSERVED: `doc/claude_review/ux/proposals.adoc`
- OBSERVED: `doc/plans/voice-local-limit.adoc`
- OBSERVED: `doc/specification/cli-and-security/01-cli-and-installer.adoc`
- OBSERVED: `doc/specification/cli-and-security/03-web-app.adoc`
- OBSERVED: `doc/implementation-watch/cli-and-security.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/resource/LinkRelation.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/resource/ApiErrorCode.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/EntryCatalogueTest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionOpenedEvent.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/decision/DecisionRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/event/EventNameTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/resource/ApiContractTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecisionsScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecompositionScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DesignerScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/GitSourceScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/IdentityMarkScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/LessonSourceScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ReportsScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/StartScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SystemScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/StartRegistryTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNeedsNoticeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleWebVerbsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/EntryFlowTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PairingValidityTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleEventsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WebEnableLanTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ConsoleNoticeIT.java`
- OBSERVED: `pm-web-app/src/lib/stores/projectSpeech.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.test.ts`
- OBSERVED: `pm-web-e2e/tests/decisions.spec.js`

## Dependencies and Sequencing

- Depends on: PLAN-39
- PLAN-39 changes `MockRuntimeEngine`, `StartRegistry`, `ConsoleNotice` and two scenarios this plan changes again, and its Deliverable 8 makes the one derivation Deliverable 4 builds on. The anchors above are read again at `origin/main` after its merge.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-40-event-names-and-payloads-follow-the-catalogue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

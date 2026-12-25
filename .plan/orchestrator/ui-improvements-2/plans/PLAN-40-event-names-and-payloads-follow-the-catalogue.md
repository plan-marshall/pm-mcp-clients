# PLAN-40: The clients name and read the events as the catalogue has them

epic: ui-improvements-2
workstream: WS-06

> Staged plan spec, one shippable unit. Staged 2026-12-25 on the operator's word ("yes"), from the inbox message `clients-doc-status-2026-12-25-003` and the open defect G27. Every fact below was read again at clients `48672fd5f`, core `eff863f8b` and documentation `a6c9d33`.
>
> What is NOT here, and why: a record for every event of the catalogue that has none today (nobody would use it); the routes; the engine's or the daemon's side; the answers that G27 expected as questions, because the documents already give them (Standing Constraints, _The two rules that settle most differences_).

## Objective

The event catalogue of the specification is the closed list of what the runtime streams to both clients. `pm-api`, the mock runtime and the clients have drifted from it: eight names in use are not in it, three of its names are missing in `pm-api`, and most of the affected records have other members. The mock and the clients agree with each other, so no test shows it. Today the effect is visible only against the mock: a pause made in the terminal is announced as `plan.paused`, which neither client follows. Against a daemon that keeps to the catalogue, the clients would miss what they read from invented members, such as who drains the runtime. No daemon sends these events yet, so the change is still cheap.

## Deliverables

1. **`pm-api` has one name and one record per event, with the catalogue's members**
   - What: (a) *Names*: `EventName` gets `favourites.changed`, `workflow.unit_put` and `workflow.unit_deleted`. `machine.settings_changed`, `onboarding.step_completed`, `project.enrolled`, `project.released` (as an event; the report kind of that name stays), `plan.paused`, `plan.resumed`, `plan.cancelled` and `landing.failed` go, with their records; what they said is `settings.changed`, `progress.changed`, `project.changed`, `activity.changed`, `scope.ended` and `hold.opened`. (b) *Members*: the records of `hold.*`, `phase.changed`, `task.off_track`, `state.*`, `subworkflow.*`, `step.*`, `report.read`, `runtime.draining`, `cleanup.decided` and `decision.closed` get the members the catalogue names and lose the others. The remaining event records are compared in the same pass, and the landing report has one row per record with what changed. (c) *Duplicates*: `task.off_track`, `device.renamed` and `device.revoked` keep one record each; the three records of `api/web`, which have no caller, go. (d) *The guard*: a test reads the tables of `06-event-catalogue.adoc` and compares the names in both directions and the members of every record.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: the guard test finds no difference, and it fails at 48672fd5f for a name missing in `pm-api`, for a name missing in the catalogue and for a record with another member; none of the eight names occurs in a main source of `pm-api`; one record per event name is left (evidence order: `test-first`).
2. **The mock sends only what the catalogue has**
   - What: The mock builds many payloads by hand, so a record alone does not hold it to the contract. Its acts send the catalogue's events: a pause, a start and its point as `activity.changed`, an end as `scope.ended`, a started plan or epic as `scope.started` (today `plan.started` and `epic.started`), a changed order of favourites as `favourites.changed` (today a `project.changed`), a machine setting as `settings.changed`, a completed step of the onboarding as `progress.changed`, one `report.read` for all reports of a marking. `runtime.draining` and `cleanup.decided` have the catalogue's members. The place that sends an event refuses a name or a member the catalogue does not have, and so does the loading of a scenario, as `05-mock-runtime.adoc` (_Validation at load_) requires. What the mock needs for itself (`$internal`, the drain's generation) never reaches a client.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test pauses a plan over HTTP and reads `activity.changed` with `pausing` and the point on the runtime's stream, and fails at 48672fd5f; the same for an end, a start, the favourites, a machine setting and an onboarding step, each failing at 48672fd5f; a scenario with an unknown member does not load and the message names the file, the state and the member; every scenario loads (evidence order: `test-first`).
3. **The web app reads the catalogue's members and nothing else**
   - What: `runtime.ts` guesses between spellings (`who`, `by`, `draining_by`; `count`, `remaining_count`, `remaining_work_count`) and keeps a list of names outside the catalogue (`RUNTIME_EVENT_NAMES_OUTSIDE_CATALOGUE`). It reads the catalogue's member, and reads the resource for what the event does not carry: the items a drain still waits for, and who decided a cleanup and when. The list of exceptions goes, with `machine.settings_changed` and `onboarding.step_completed` replaced. `favourites.changed` refreshes the project views. Where a resource does not name a fact either, the screen leaves the sentence out rather than guess, and the landing report names the fact for the hub.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a test sends `runtime.draining` with the catalogue's members and finds who asked and the items read from the resource, and fails at 48672fd5f; a changed order of favourites and a machine setting changed in another client show without a reload, each in a test that fails at 48672fd5f; the names the store follows are all members of `EventName`, without an exception list; no alternative spelling is left (evidence order: `test-first`).
4. **The terminal reads the catalogue's members and nothing else**
   - What: The console's notice of a hold takes what it is on from the event's `scope` in the envelope, no longer from `subject_kind` and `subject_id`; the command stays the one derivation of PLAN-39 Deliverable 8. `landing.failed` goes from `EventKind`: a failed landing is `hold.opened` with the kind `landing_failed`. The overview's drain banner and `PmConsole` follow the new members of `runtime.draining` and `report.read`. The fallbacks for events without an envelope go where no sender is left. `machine-settings.adoc:215` names `settings.changed`, and `doc/Traceability.adoc` names the guard test.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test sends each hold kind in the catalogue's form, for a plan and for an epic, and asserts the whole notice line; the notice of a failed landing comes from `hold.opened`; the drain banner names who asked and how many items are left from the catalogue's event and the resource, and fails at 48672fd5f; the transcripts of the console are unchanged, or the landing report explains each line that differs (evidence order: `test-first`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **The catalogue is the target and is not changed here.** `doc/specification/runtime-model/06-event-catalogue.adoc` is this repository's file, but core and the hub build on it. A member a client seems to need and the catalogue lacks is a question for the hub, listed in the landing report, never an extra member.
- **The two rules that settle most differences**, both in `plan-marshall-documentation`, `01-processes-and-transport.adoc#event-streams`: the envelope already carries `event`, `at` and `scope` (`kind`, `id`, `project_id`), so no payload repeats the instant or the scope beyond what the catalogue lists; and "a client that needs more reads the resource the event names". By them `decision.closed` carries `closure`, and `cleanup.decided` carries neither who nor when (questions 3 and 4 of the brief `engine-contract-questions.md`).
- **One known difference between the documents**: `#process-events` of the same file says a node's event carries its "new state", core's `ProcessEvents.Event` has a `state`, and the catalogue lists `state_id` and the state's kind. The catalogue counts here; the landing report repeats the difference for the hub. No client reads that member.
- **The other repositories are read at their `origin/main`** with `git show origin/main:…` after a fetch, never changed.
- **Nothing is proven against a daemon.** The documents and the landing report say so.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **A reviewer's request is checked against this spec and the catalogue before it is followed.**
- Order: 1, then 2, then 3 and 4. The guard of Deliverable 1 is written first.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20400 -Dpm.web.port=20401`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20400`, app `20401` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No timer wait in a test. Pre-1.0: no shim, no second spelling kept beside the specified one.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1) so that each part builds alone.
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `EventName` lacks `favourites.changed`, `workflow.unit_put` and `workflow.unit_deleted`; the eight names of Deliverable 1 are used in `pm-api` and not in the catalogue — read at `48672fd5f`
  - verdict: corroborated | checked_at: 48672fd5f5d23e7f978ddd5c977a665dfeaf6742 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: read by the orchestrator at the staging of 2026-12-25
- OBSERVED: the members of the records named in Deliverable 1 differ from the catalogue's tables — read at `48672fd5f`
  - verdict: corroborated | checked_at: 48672fd5f5d23e7f978ddd5c977a665dfeaf6742 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: read by the orchestrator at the staging of 2026-12-25
- OBSERVED: the mock's plan acts send `plan.paused`, `plan.resumed` and `plan.cancelled` (`MockRuntimeEngine.java:6954-6969`), and no main source of either client names one of the three — read at `48672fd5f`
  - verdict: corroborated | checked_at: 48672fd5f5d23e7f978ddd5c977a665dfeaf6742 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: read by the orchestrator at the staging of 2026-12-25
- OBSERVED: the web app reads `who`, `by` and `draining_by`, and `count`, `remaining_count` and `remaining_work_count` as alternatives (`runtime.ts:1466-1475`, `:1743`) — read at `48672fd5f`
  - verdict: corroborated | checked_at: 48672fd5f5d23e7f978ddd5c977a665dfeaf6742 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: read by the orchestrator at the staging of 2026-12-25
- OBSERVED: core's `ReportService.Announcement` carries the list of the reports read, and `ProcessEvents.Event` has `nodeId`, `firing` and `outcome` — read at core `eff863f8b`
  - verdict: corroborated | checked_at: 48672fd5f5d23e7f978ddd5c977a665dfeaf6742 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: read by the orchestrator at the staging of 2026-12-25
- HYPOTHESIS: the resources of the system and of the cleanup name the items a drain waits for, and who decided a cleanup and when — confirm in Deliverable 3 at the route table of `01-processes-and-transport.adoc` and at `pm-api`'s `system` package
- HYPOTHESIS: the tables of `06-event-catalogue.adoc` are regular enough to be read by a test; where a payload is prose, the test holds the members in a literal list beside the row's name — confirm in Deliverable 1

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

## Dependencies and Sequencing

- Depends on: PLAN-39
- PLAN-39 changes `MockRuntimeEngine`, `StartRegistry`, `ConsoleNotice` and two scenarios this plan changes again, and its Deliverable 8 makes the one derivation Deliverable 4 builds on. The anchors above are read again at `origin/main` after its merge.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-40-event-names-and-payloads-follow-the-catalogue.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

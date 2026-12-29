# PLAN-35: The live activity is complete and says what happened, and the marks' open clause

epic: ui-improvements-2
workstream: WS-06

> Staged plan spec, one shippable unit. Staged 2026-12-23 at the `analyze` of PLAN-32, PLAN-33 and PLAN-34. It is the ONE shared leftover plan of the leftover rule for what no staged plan could take: two majors and two false sentences of PLAN-34 (`landings/PLAN-34.md`, L3-1 to L3-4), one unmet clause, one false test title, one false text and one mock defect of PLAN-32 (`landings/PLAN-32.md`, D2, L2-1, L3-1, L3-2). PLAN-24 and PLAN-27 are at their cap of eight; PLAN-3 is parked. A later leftover fills this plan while it is staged.
>
> What is NOT here, and why: the verb of a pairing code, the title on a needs-operator item, the mark on the entry's `create` link, a call id in the journal and the start of the activity stream wait for their owners (`requests/REQ-7-contract-points-of-the-december-landings.md`); the minors of the three landings stay in their records.

## Objective

Three leftovers. (1) The web app loses entries of a worker's live activity for good when its stream is interrupted, and then shows the result of one command on another, so "failed" can stand on a command that succeeded; and it shows a refused connection as "connection to registry.example.org:443", because the word of the kind exists only for screen readers. (2) The terminal does not read the activity live although the shared design says both clients do, and its printed form leaves out two notes its document promises. (3) The mock's overview does not list an epic started in the run, so nobody can see both marks there, a test says it does, and the hint of an epic's colour is false once all tones are taken.

## Deliverables

1. **The web reads the activity again when the stream says it lost entries**
   - What: `loadTaskActivity` (`PlanView.svelte:1461-1487`) handles the event `activity` only. The catalogue says that on `reset` the client reads the scope's resources again (`doc/specification/runtime-model/06-event-catalogue.adoc:25`), as the chat's store already does (`chat/store.test.ts:184`). On `reset`, and on an entry whose `seq` is more than one above the highest known `seq` above 0, the view reads the activity again and replaces the list; an entry that arrives while that read runs is kept once. The read keeps the rows on screen until the answer is there, and a failed read keeps them and is tried again as today's failed first read is. A read never starts a second stream beside the open one. The interval between the first read and the first connect is closed by the same rule as far as the client can: whether the server replays from a position is REQ-7's question, so no cursor is invented. The Javadoc-style comment of `resultsByCall` (`display/activity.ts`) states the order of results as a fact; it says what it is, an assumption the journal does not guarantee.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: `PlanView.test.ts` sends `reset` after a lost `tool_result` and finds each result on its own call, and fails at 13ac091b; a jump of `seq` reads again, and fails at 13ac091b; a repeated or an older `seq` does not read again; an entry that arrives during the read appears once; leaving the task during the read starts nothing (evidence order: `test-first`).
2. **The web shows the word of an entry's kind**
   - What: The row's kind is an icon with an `aria-label` (`PlanView.svelte:2385-2393`), so the screen shows `connection to registry.example.org:443` for a refused connection, `repeating: nudged` without `off track`, and a bare id for a question. The shared design asks for the word (`doc/design/shared/plan-view.adoc:167`: each row with the time and the word of its kind). The word (`plan.activity.kind.*`) stands visibly in the row beside its icon, for every kind; the icon is then decorative, so a screen reader hears the word once. At narrow widths the word stays and the body wraps. Tests read what is on screen: `activityRowTexts()` (`PlanView.test.ts:73`) reads the `aria-label` and hides this defect; it reads the visible text.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: `PlanView.test.ts` finds the visible word of each kind of the journal and of an unknown one, and fails at 13ac091b; the accessible text of a row holds the word once; `pm-web-e2e/tests/plan-view.spec.js` finds `refused` visible in the egress row at 1440 and at 390 px without horizontal overflow (evidence order: `test-first`).
3. **The terminal's activity is live, and both of its forms show the same notes**
   - What: The shared design (`doc/design/shared/plan-view.adoc:212`) and `doc/design/terminal-client/16-plan-view.adoc:122` say the live stream is open while the level is shown. No code in `pm-operator` requests `…/activity/events`; the level reads again on structural events of the runtime's stream only. `WorkerActivityLevel` opens the stream with the level, appends its entries, reads again on `reset` and on a jump of `seq` (the rule of Deliverable 1), and closes it when the level is left; the selection and the scroll position stay where the operator put them. The printed form (`PlanCommand.printTaskActivity`, `:604`) leaves out the note of entries that gave way (`plan.activity.gap`), the note of a harness without an event stream (`plan.activity.server_only`) and the line for no entries (`plan.activity.empty`), which the full-screen level draws (`WorkerActivityLevel.java:227,232`); it prints them. The printed form stays one read and opens no stream.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test shows an entry the mock sends after the level opened, without a key press, and fails at 13ac091b; a test shows that leaving the level closes the stream; `reset` leads to one new read; `PlanViewCommandTest` prints the three notes in `en` and `de` with literal lines, and fails at 13ac091b; `16-plan-view.adoc` says what the code does (evidence order: `test-first`).
4. **An epic started in the mock stands in its overview, and two false statements go**
   - What: (a) The mock keeps an epic started in the run in `startedEpics` (`MockRuntimeEngine.java:951`), which feeds the check of marks and Find only; the project's detail and its counts do not list it. They do, with its title and its mark. (b) `gateAllows` (`:5983`) accepts two fixed projects, so an epic cannot be started in a project added in the run; it accepts every enrolled project that is ready, and the refusals of today stay. (c) `takeProjectMark` (`:5533`) called for a checkout that is being added (`:5804`) overwrites the mark of an enrolled project of the same name; the mock refuses the act before anything is written, in the form the mock already uses for a project that is enrolled. (d) `identity-marks.spec.js:128` says "draws both marks in the overview" and reads the epic in Find; with (a) and (b) it reads both marks in the overview, which is PLAN-32's Deliverable 2 as written. (e) `common.mark.colour.hint.epic` (`common.en.properties:577`, `common.de.properties:577`) says the proposal is the first tone no active epic uses; with six tones that is false once all are taken. The text is true in both cases, and the German one follows it.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a scenario test starts an epic with a mark and finds it with that mark in the project's detail and counted, and fails at 13ac091b; the same in a project added in the run, and fails at 13ac091b; a test shows that adding a checkout named like an enrolled project changes no mark, and fails at 13ac091b; the end-to-end test reads both marks in the overview; `IdentityMarkCatalogueTest` holds the corrected hint in `en` and `de` (evidence order: `test-first`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **Activity is untrusted text.** Plain text after the control sequences are removed; no `{@html}`, no link a client follows.
- **No contract is invented.** A cursor, a call id or a new member of the wire is REQ-7's; the lane reports what it misses and builds without it. The daemon serves no activity route yet, so nothing here is proven against it, and the report says so.
- Order: Deliverables 1 and 2 in the same component, 1 first; 3 and 4 are independent.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20350 -Dpm.web.port=20351`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20350`, app `20351` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No timer wait in a test. Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1).
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `loadTaskActivity` ignores every event but `activity`, and compares `seq` only to drop a repeated entry (`PlanView.svelte:1475-1487`, `:1963`) — read at `13ac091b`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: PlanView.svelte:1475-1476 takes ACTIVITY_EVENT only; seq used in isKnownEntry :1962 only
- OBSERVED: the kind's word is only the `aria-label` of the icon (`PlanView.svelte:2385-2393`), and `activityRowTexts()` reads it (`PlanView.test.ts:73`) — read at `13ac091b`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: PlanView.svelte:2386-2393, the word only in aria-label :2390; PlanView.test.ts:73-79 reads it
- OBSERVED: `git grep activity/events` finds no production code of `pm-operator`; `printTaskActivity` prints neither note — read at `13ac091b`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: no activity/events in pm-operator; printTaskActivity :604-635 prints none of the three notes
- OBSERVED: `startedEpics` is read by the check of marks, Find and `knowsEpic` only (`MockRuntimeEngine.java:5575,5630,5644,8598,13614`); `gateAllows` names two projects — read at `13ac091b`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java reads at :5575, :5630, :5644, :8598, :13614 only; gateAllows :5983-5998 names two projects
- HYPOTHESIS: a reconnect of the mock's activity stream answers `reset`, because its seed takes a stream id and is not buffered — read by a sub-agent only; re-read before Deliverable 1's end-to-end part relies on it
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:9158-9188 never buffers the seed; an unknown Last-Event-ID gives reset :9084-9091

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/display/activity.ts`
- OBSERVED: `pm-web-app/src/lib/display/activity.test.ts`
- OBSERVED: `pm-web-e2e/tests/plan-view.spec.js`
- OBSERVED: `pm-web-e2e/tests/identity-marks.spec.js`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/IdentityMarkCatalogueTest.java` (Deliverable 4: it pins the old hint at `:88`; added by the cleanup of 2026-12-24)
- OBSERVED: `doc/design/shared/starting-work-texts.adoc` (Deliverable 4: the design's table carries the same hint, `:539`; added by the cleanup of 2026-12-24)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java` (Deliverable 3: it opens the level and holds the connection, the level is a view model; added by the cleanup of 2026-12-24)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewFullScreenAppTest.java` (added by the cleanup of 2026-12-24)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewCommandTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/WorkerActivityLevelTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` (the started epics, the gate of a start, the mark of a checkout being added)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/IdentityMarkScenarioTest.java`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`

## Dependencies and Sequencing

- Depends on: none
- PLAN-24 changes `PlanCommand.java` and the mock beside this plan in other places; whichever merges second re-reads the other's merge.
- PLAN-27 runs after both and re-reads the captures of the terminal's activity.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-35-live-activity-and-mark-leftovers.md effort=high
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

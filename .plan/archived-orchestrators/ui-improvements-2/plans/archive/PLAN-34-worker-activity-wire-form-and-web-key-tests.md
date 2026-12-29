# PLAN-34: The worker's activity as core writes it, and the web's keys pressed for real

epic: ui-improvements-2
workstream: WS-06

> Staged plan spec, one shippable unit. Staged 2026-12-23 at the `cleanup` run the operator asked for ("merge, file, cleanup"). It is the ONE shared leftover plan of the leftover rule for what no staged plan could take: Open Defects G19 (PLAN-2), G21 item 2 (found while the requests to the daemon were checked) and two parts of PLAN-259's residue. PLAN-24 is at its cap of eight and is Java; PLAN-27 is at eight; PLAN-32 is launched; PLAN-3 is parked. A later leftover fills this plan while it is staged (up to eight deliverables).
>
> What is NOT here, and why: the routes of `pm-operator catalogue` (G21 item 1) wait for the hub's answer K-1 on the member names, which the same change needs; the mark's wire form waits for I-1; the minors of PLAN-2 stay in its landing record.

## Objective

Two leftovers. (1) Both clients read a worker's activity in a form nobody writes: core's journal entry is nested and closed (`at`, `text`, `tool{name,target}`, `result{bytes,failed}`, `path`, `link{rel,target}`, twelve kinds), the clients and the mock use a flat form of their own with seven kinds, so against the real runtime the activity of a worker shows no time, no tool, no file and empty "wrote" rows. The contract, the mock, the terminal and the web app move to core's entry. (2) PLAN-2 bound keys in the web app whose tests register their own handlers, so a deleted binding stays green: each of them is pressed on the real component, and the two documents that describe them say what the code does.

## Deliverables

1. **The activity entry in `pm-api` and the mock is core's journal entry**
   - What: Read first, at `origin/main` of `pm-mcp-core`: `pm-core/src/main/resources/de/planmarshall/core/queue/activity-entry.schema.json` (the closed schema, copied in § The Entry below), `doc/specification/harness-profiles/01-profile-schema.adoc#worker-activity` and `doc/specification/store-schemas/16-task-queue.adoc#activity-journal`; and here `doc/specification/runtime-model/06-event-catalogue.adoc:128` (the event `activity` on a task's stream carries one entry of the journal). `ActivityEntry` reads and writes that entry: `seq`, `attempt`, `source`, `kind`, `at`, `text`, `truncated`, `tool{name,target}`, `result{bytes,failed}`, `path`, `stop_reason`, `link{rel,target}`, `question_id`, `signal{signal,action}`, `egress{destination}`, `launch_model`, `served_model`, `end`, `unmapped_lines`. `usage` is read past, no client shows it. `ActivityEntryKind` has the twelve kinds; the aliases (`tool`, `wrote`, `changed`, `asked`) go, and a kind outside the list is kept as unknown and never turned into `text`. The members with no source in core go with every reader: `timestamp`/`time`, `content`, `size`, `files`, `questions`, `target_title`/`tool_target_title`, the link as one string `submit:TASK-003`. `ActivityEvent` reads the entry as the event's payload, as the catalogue says; its form `{plan_id, task_id, entry}` goes. The mock writes the same entry in `fully-onboarded.json` and `running-work.json` (about 50 entries) and in its stream: the event is `activity`, not `task.activity`, and the kind `text`, not `assistant_text` (`MockRuntimeEngine.java:256`, `:9069-9085`); a failed tool call is two entries, `tool_call` and `tool_result`. The wrapper of the route's answer (`TaskActivity`: `tokens_so_far`, `gap_count`, `server_only`) is specified nowhere and stays as it is; the landing report says so.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a `pm-api` test reads one entry of each of the twelve kinds in the schema's form and finds every member, and fails at 074448ca (`at`, `tool`, `result`, `path` and the nested `link` are not read); an unknown kind reads as unknown, and fails at 074448ca (it reads as `text`); a scenario test reads every activity entry the mock serves against the schema's required members and closed kinds, and fails at 074448ca; the mock's stream sends `activity` with an entry `ActivityEvent` reads; `git grep` finds `assistant_text`, `task.activity` and `target_title` in no production file (evidence order: `test-first`).
2. **The terminal shows core's entry, with the call and its result on one line**
   - What: `WorkerActivityLevel.entryLine` (`:325-405`) and `PlanCommand` (`:637-690`) draw the entries of Deliverable 1. The look of `doc/design/shared/plan-view.adoc#worker` and `doc/design/terminal-client/16-plan-view.adoc#activity` stays: a `tool_result` is no row of its own, its failure and its size stand on the row of the call it follows in the same attempt; a call without a result yet is drawn without them. A link prints its action word and the target's id; core sends no title, so the title and the rule for two targets with one title go from the code and from the sentence in `16-plan-view.adoc`. The action words cover core's six relations (`ack`, `submit`, `ask`, `consult`, `yield`, `infeasible`); words for relations core never sends in an entry go. The kinds the design does not draw yet, decided here and written into `plan-view.adoc#worker` in the same change: `signal` is the off-track line the transcript shows (`off track`, the signal, what the server did); `egress` says that a connection to the named destination was refused; `attempt_end` says that the attempt ended and how; `turn` draws nothing, its tokens are in the head; an unknown kind draws its time and a neutral word, never "wrote". Every text and target passes the control-sequence filter as today. New words go into `plan_view.en.properties` and `plan_view.de.properties`; the German words follow `doc/design/shared/texts-and-languages.adoc`.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc, pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: plan-marshall:persona-implementer
   - Done when: `WorkerActivityLevelTest` draws one entry of each kind in `en` and `de` with literal expected lines, among them a failed call with its size on one line, a call without a result, a `turn` that draws nothing and an unknown kind that is not "wrote", and fails at 074448ca; the printed form (`plan <id> --activity <task>`) shows the same lines (`PlanCommandTest` or `PlanViewCommandTest`); a control sequence in `text`, `tool.target`, `path` and `egress.destination` is removed; the two design documents describe the twelve kinds and no longer promise a target's title (evidence order: `test-first`).
3. **The web app shows core's entry**
   - What: `client.ts` (`ActivityEntry`, `:463`) and `PlanView.svelte` (`toActivityEntry` `:1471`, the first read `:2004`, the rows `:2355-2378`) read the entry of Deliverable 1 through ONE reader for the first read and the stream; today the stream reader maps `text` and the first read does not. The stream's event is `activity`. The rows follow the same rules as the terminal's: the result on the row of its call, the action word and id of a link, the off-track, egress and attempt-end entries, nothing for `turn`, a neutral row for an unknown kind. Every member is untrusted: a text node, never markup, and a member of the wrong type is dropped and never throws. The words are the ones of Deliverable 2.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: `PlanView.test.ts` draws one entry of each kind from the first read and the same entry from the stream with the same row, and fails at 074448ca; a malformed member (a number for `tool`, `null` for `link`) leaves the other rows drawn; `pm-web-e2e/tests/plan-view.spec.js` shows a failed call with its size against the mock (evidence order: `test-first`).
4. **Each key the web app binds is pressed on the real component, and the documents say what it does**
   - What: The defect is a test that cannot fail: `coreShortcuts.test.ts` registers its own handlers with `vi.fn()` and stays green when a view's binding is deleted. Missing on the real component at 074448ca: `c` (`ProjectExplorerView.svelte:976`, end-to-end only), `Alt+PageUp` (`OverviewView.svelte:908`), `Alt+PageDown` (`OverviewView.svelte:921`, `ReportsView.svelte:243`), `Ctrl+ArrowRight` (`TriagePage.svelte:488`), `[` moving the focus (`TriagePage.svelte:503`, end-to-end only). The digits, `g` with a digit, `]`, `Ctrl+ArrowLeft` and `Alt+O` have such a test and need nothing. The new tests stand in ONE new file for the three views, `pm-web-app/src/lib/views/viewShortcuts.test.ts`, and in `TriagePage.test.ts`; `OverviewView.test.ts` and `ProjectExplorerView.test.ts` are PLAN-32's. Beside them two controls of the rail that no test clicks (PLAN-259's residue): the language toggle and the rail toggle (`NavRail.svelte:186`, `:203`; `NavRail.test.ts` passes an empty `onToggle`). `isAltOKey` (`FlowRail.svelte:82`) has no caller and goes. Documents: in `keyboard.adoc` the row of `c` says "Create item (add plan / add epic)" and the code opens the project setup, as the button `+` of the projects list does; the row of `Alt+O` names the Process Designer only and `PlanView.svelte:1561` binds it too; `components.adoc` omits the prop `shortcut` of `Button`, `Link`, `NavLink` and the `RadioGroup` option.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Persona: plan-marshall:persona-module-tester
   - Done when: for each missing binding and both toggles one test renders the real component, presses the key or clicks the control and asserts the effect a person sees; the landing report shows each of them red with its binding or handler removed and green with it (the bindings exist, so each holds at 074448ca); `git grep isAltOKey` finds nothing; the rows of `keyboard.adoc` and the prop tables of `components.adoc` match the code, checked by reading in the landing report.

## The Entry

Core's closed schema at `2ef7b2a7c`, re-read at the head before the first test. Required: `format_version` (1), `seq`, `attempt`, `source` (`harness`, `runtime`, `server`), `kind`, `at` (date-time). No other member than these and the ones below is allowed.

|kind|its member|
|-|-|
|`text`|`text` (at most 2000 characters), `truncated`|
|`tool_call`|`tool{name, target}`, `target` may be `null`|
|`tool_result`|`result{bytes, failed}`|
|`file_changed`|`path`, one path|
|`turn`|`stop_reason`, `usage`|
|`link`|`link{rel, target}`, `rel` one of `ack`, `submit`, `ask`, `consult`, `yield`, `infeasible`|
|`question`, `answer_ack`|`question_id`; the question's text is NOT in the entry|
|`signal`|`signal{signal, action}`|
|`egress`|`egress{destination}`|
|`model_differs`|`launch_model`, `served_model`|
|`attempt_end`|`end`, `unmapped_lines`|

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **Core's schema decides.** Where this spec and the schema at `pm-mcp-core` `origin/main` differ, the schema wins and the landing report names the difference. The daemon does not serve the route yet (`plan-marshall-mcp` `9f4fbe3`), so nothing here is proven against it, and the report says so.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **Activity is untrusted text.** Plain text after the control sequences are removed; no `{@html}`, no link a client follows.
- Order: Deliverable 1 first; Deliverables 2 and 3 on it; Deliverable 4 is independent.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20340 -Dpm.web.port=20341`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20340`, app `20341` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No timer wait in a test. Pre-1.0: no shim, the old form is removed and not read beside the new one.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1).
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: core's activity entry is nested and closed (`additionalProperties: false`), has twelve kinds and no title of a link's target (`pm-core/src/main/resources/de/planmarshall/core/queue/activity-entry.schema.json`) — read at core `2ef7b2a7c`
  - verdict: corroborated | checked_at: 074448cad617ae1369be24c8b33199068f229eed | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: activity-entry.schema.json read at core 2ef7b2a7c: additionalProperties false, twelve kinds, link has rel and target only
- OBSERVED: `ActivityEntryKind` has seven kinds and `fromValue` turns an unknown one into `MODEL_TEXT`; the mock's stream sends `task.activity` with the kind `assistant_text` — read at `074448ca`
  - verdict: corroborated | checked_at: 074448cad617ae1369be24c8b33199068f229eed | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: ActivityEntryKind.java seven constants, fromValue ends in return MODEL_TEXT; MockRuntimeEngine.java:256 task.activity, sendActivitySeed puts assistant_text
- OBSERVED: `coreShortcuts.test.ts` registers its own handlers; `Alt+PageUp`, `Alt+PageDown` and `Ctrl+ArrowRight` occur in no test that renders the component that binds them — read at `074448ca`
  - verdict: corroborated | checked_at: 074448cad617ae1369be24c8b33199068f229eed | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: git grep over pm-web-app views and pm-web-e2e tests: PageUp, PageDown and Ctrl+ArrowRight only where the views register them
- HYPOTHESIS: no specification describes a conversion of the entry on its way to the clients; none was found in the four repositories, the event catalogue says "one entry of the task's activity journal" — re-read the hub's Local API at the head
  - verdict: unverifiable | checked_at: 074448cad617ae1369be24c8b33199068f229eed | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: an absence: no conversion text found in four repositories, the daemon has no activity route yet

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/ActivityEntry.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/ActivityEntryKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/process/ActivityEvent.java`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties` (the words `state.activity.*`, `:364-371`)
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/process/ProcessTreeTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/changes/PlanChangesContractTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/StateWordsCompletenessTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/PlanViewCatalogueTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` (the activity route and its stream only)
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/PlanViewScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/PlanChangesScenarioTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewCommandTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/WorkerActivityLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewCatalogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/KeysOnEveryLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/BackKeyContractTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewReloadKeysTest.java`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/viewShortcuts.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/templates/TriagePage.test.ts`
- OBSERVED: `pm-web-app/src/lib/shell/NavRail.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/FlowRail.svelte`
- OBSERVED: `pm-web-e2e/tests/plan-view.spec.js`
- OBSERVED: `doc/design/shared/plan-view.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`
- OBSERVED: `doc/design/web-app/keyboard.adoc`
- OBSERVED: `doc/design/web-app/components.adoc`

## Dependencies and Sequencing

- Depends on: none
- PLAN-32 (launched) changes `client.ts`, `MockRuntimeEngine.java` and the two `common` catalogues in other places; PLAN-33 (running) changes `MockRuntimeEngine.java` and `running-work.json` in the holds. Whichever merges second re-reads the other's merge.
- PLAN-24 and PLAN-27 change `PlanCommand.java` and the terminal's tests after this plan or beside it; both re-read them at their start.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-34-worker-activity-wire-form-and-web-key-tests.md effort=high
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

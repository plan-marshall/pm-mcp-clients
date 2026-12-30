# PLAN-39: The clients say and send what the specification says

epic: ui-improvements-2
workstream: WS-06

> Staged plan spec, one shippable unit. Staged 2026-12-25 at the `analyze` of PLAN-24, PLAN-36 and PLAN-38. It is the ONE shared leftover plan of the leftover rule for what no staged plan could take: PLAN-27 is at its cap of eight, PLAN-37 is the web microphone, PLAN-3 is parked. The findings are in `landings/PLAN-24.md`, `landings/PLAN-36.md` and `landings/PLAN-38.md`.
>
> What is NOT here, and why: the routes of the findings review's acts, which no specification names (asked as R-1 at the hub, `requests/REQ-8-review-routes-and-speech-narrowing.md`); the differences between the event catalogue and the event records of `pm-api` (G27); the names of files changed between the preview and the creation of a plan, which no contract carries; the minors that stay in the three landing records.

## Objective

Both clients were built against the mock, and in several places the mock and the clients agree with each other but not with the specification. A refused start is announced as started. An answer does not say which revision of the decision it answers. The speech role uses another link, another path after a failed check and other fields than the state catalogue. _Accept the remaining proposals_ keeps every item, whatever was proposed. The daemon is not built yet, so nobody was hurt; once it is, each of these is wrong information or a refused act. Two more leftovers of the terminal's dialogues belong to the same code: the prompt that is held while a chat is open, and an `Enter` that accepts a proposal nobody has read.

> **Update note 2026-12-25 (#966 and #967, documents only).** They changed several documents this spec names. The status lines of `machine-settings.adoc`, `onboarding-steps-4-7.adoc` and `onboarding-texts.adoc` now say that the speech role is not proven against the daemon: read them again before Deliverable 3 (g) and change only what is still missing. The line numbers of the documents are those of before #966.

## Deliverables

1. **A refused start is told as refused**
   - What: By `pm-mcp-core`, `doc/specification/state-catalogue/09-bootstrap-and-lessons.adoc` (`start.ready`, `start.create`, `start.committed`), a creation that succeeds ends in `start.committed`, and one that is refused returns to `start.ready` with the fact `commit_refused` (`reason`, `detail`). `StartState` does not know `start.committed`; the mock answers a success with `start.ready` (`StartRegistry.create`); the terminal prints "has started" for every answer with an id (`StartDialogue.create`, `:822`), and the web app does the same (`StartView.svelte:985-998`). `pm-api` gets the state and the fact, the mock ends a success in `start.committed` and can be told to refuse a creation, and both clients print the cause of a refusal and stand at the ready step again, as `18-starting.adoc#create-failed` shows. An epic whose creation was refused does not go on to its decomposition. The name of the id's parameter follows the catalogue (`plan_slug`), in both clients and the mock.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: a terminal test refuses the creation because the edited id is taken, finds the cause and the ready step and no "has started", and fails at fce67e32; the same in a component test of `StartView`, which fails at fce67e32; the same for an epic, which opens no decomposition; a successful creation is announced in both clients from `start.committed`; an answer to `create` in any other state is told as an answer that was not understood, never as a start (evidence order: `test-first`).
2. **An answer names its revision and goes to its scope**
   - What: An answer carries the `revision` of the decision it answers (`pm-mcp-core`, `hypermedia-format/02-link-grammar.adoc`, `question-answer`), and an act against an older one is refused `conflict` with the current revision (`plan-marshall-documentation`, `runtime-model/01-processes-and-transport.adoc`, the refusals). `DecisionEnvelope` has the revision, `DecisionAnswerRequest` does not. A single decision, its answer and its chat are addressed below its scope only (the same file, the route table): `/plans/`, `/epics/`, `/entries/`, `/projects/{id}/workspace` and `/machine`. Today both clients use `/api/v1/decisions/{id}` for the short form, for `interpret`, `withdraw` and the chat, and `DecisionAddress.scopePathOf` sends a machine's and an unknown scope to `/plans/`. Both clients send the revision with every answer, address every act below the scope, and refuse a scope they do not know instead of guessing. The mock serves the scoped routes, refuses an older revision, and no longer serves the unscoped ones except the list. `lesson release` goes to the project's act `lesson_release` as the route table names it, no longer to a route of its own; `01-commands.adoc` and `doc/Traceability.adoc` say that no daemon serves it yet.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: in each client a test changes the decision while the dialogue is open, answers, and finds `conflict`, the decision printed again and nothing recorded, and fails at fce67e32; a test per scope reads the address of the answer, the interpretation and the chat, those of the machine and of an entry failing at fce67e32; an unknown scope is refused with a line and no request; no source of the two clients and the mock names `/api/v1/decisions/` followed by an id; the test of `lesson release` reads the project's act and fails at fce67e32 (evidence order: `test-first`).
3. **The speech role as the state catalogue has it**
   - What: `pm-mcp-core`, `doc/specification/state-catalogue/19-onboarding-aspects-models-providers.adoc`, `roles.review` to `roles.speech-write`. (a) The link of the overview is `speech`, not `dictation`; what the person reads stays _Dictation_ and _Diktieren_. (b) `not_found`, `check_failed` and `cancelled` of the check return to `roles.speech` with the reason shown, and only `found` goes on to `roles.speech-write`; the mock walks that way, can cancel, and records no method as allowed whose check failed. (c) `allow` carries the provider with its base URL, model id and credential key, as `TranscribeConfiguration.SpeechProvider` of core holds them; both clients ask for them, the token itself stays with the credentials, and the consent names the address the voice goes to. (d) What a consent says is read from its `kind`, so it needs no fact `method`. (e) The web app's consent has the label `common.consent.field.sends` where it says where the voice goes, today it says "Runs"; it offers a provider only with the fields to name one. (f) `local_transcription_unavailable` of core is a reason the clients know. (g) `machine-settings.adoc:12`, `onboarding-steps-4-7.adoc:12` and `onboarding-texts.adoc:12` say that the engine carries the role and the daemon does not; `onboarding-steps-4-7.adoc:105` is true of both clients afterwards.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a scenario test walks each exit of the check to the state the catalogue names, and fails at fce67e32; both clients show the reason of a failed check at the methods, each in a test that fails at fce67e32; the request of `allow` with a provider carries the base URL, the model id and the credential key; a consent without the fact `method` says in both clients what is sent and where; the web test reads the label beside the address; the landing report has one row per name of the catalogue with the name the code uses (evidence order: `test-first`).
4. **_Accept the remaining_ does what it says**
   - What: Core proposes per item one of `keep`, `drop`, `promote`, `move_to_watches` with its rationale (`model-work/08-epic-coordination.adoc#epic-review`; the shape: `review-draft.schema.json`), and `accept_remaining` takes the proposal for every item not decided yet, after one confirmation that lists them. In `pm-api` the proposal is free text, and both clients keep every item (`ReviewDialogue.acceptRemaining`, `EpicView.svelte`), while the question says "Take the proposal". The proposal becomes the closed disposition with its rationale, in `pm-api` and in the mock's scenarios. The confirmation lists each item with its proposal. The act then does what was proposed: keep, move to the watches, and drop with the rationale as the reason. An item proposed for a plan needs its draft read first, so it stays open and the line after the act says how many wait for that. An item without a proposal, or with one the client does not know, stays open too. A refused act does not end the review: it prints its reason, and the reason the operator typed is offered again. `19-actions.adoc:410` and `:416` and `shared/work-actions.adoc:377` say the same. The routes stay as each client has them.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: `ReviewPromoteEditTest.acceptRemainingIsSent` is rewritten: with one item of each proposal, the requests are the proposed ones, the item proposed for a plan has none, and the closing line counts it; it fails at fce67e32; the same in a component test of the web app, which fails at fce67e32; the confirmation shows the proposals in `en` and `de`; a refused drop leaves the review open with the typed reason (evidence order: `test-first`).
5. **The answer dialogue loses nothing and hides nothing**
   - What: Four points of `AnswerCommand`. (a) The held prompt (`askHeld`, `:1532-1553`): what is not offered is answered with one line, the leave keys leave, and once the reply has ended the prompt is printed again without a key (the operator, 2026-12-15); a decision that was closed meanwhile is told as closed, `l` included. (b) A waiver refused `conflict` prints the request as it stands now before it asks again, and offers the reason typed before. (c) A refused or failed `interpret` returns to the options with the reason, and the words typed are offered again. (d) A vote the runtime calls `no_consensus` is printed as that, as `shared/decisions.adoc` lists it. Beside them: an act whose connection breaks says that it is not known whether it was taken, in place of "Error reading interactive input".
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test per point, (a) with an unknown key, a leave key, a reply that ends while the prompt waits, and a decision closed meanwhile; each fails at fce67e32; the texts have literal lines in `en` and `de` (evidence order: `test-first`).
6. **An `Enter` accepts only a proposal the operator has seen**
   - What: In the terminal's chat an empty line at the read-back of a proposal accepts it (`WorkChatDialogue.askProposal`, `:1461-1475`). When a reply ends with a proposal while the operator types, the next `Enter` was meant for the message. What was typed before the read-back was printed is never an answer to it: it is kept as a half-typed line is kept (PLAN-38), and while such a line is held an empty line at the read-back is answered with one line that names the keys instead of accepting. `y` (German `j`) accepts always. Without anything held, `Enter` accepts as the design says. The sentence of `19-actions.adoc` on the half-typed line is corrected to what happens: each held line is offered at its own first line, in order, the half-typed one last.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a test types a part of a line, lets the reply end with a proposal, presses `Enter` and finds nothing accepted, the keys named and the part kept, and fails at fce67e32; the same with an entered line and with the empty line that sends a message; `y` accepts; without typed input `Enter` accepts as before (evidence order: `test-first`).
7. **Two names the documents already state**
   - What: Added 2026-12-25, found while `REQ-8` was checked against the owners' documents. (a) The detail of a report is `detail`, the local-API path of the view it opens, absent or `null` where there is none (`plan-marshall-documentation`, `01-processes-and-transport.adoc#reports`, _Record_ and _Representation_; core's `report-event.schema.json`). The mock and `pm-api` write `detail_link`, and `detail` is read as a command text of older fixtures. One name is left, `detail`, in `pm-api`, the mock's scenarios and both clients, always a path; `doc/design/shared/reports.adoc#wire-detail` states it and no longer calls it a candidate, and `24-reports.adoc` follows. (b) A project's narrowing of the speech methods is in its effective configuration, `GET /api/v1/config?project=`, as `transcribe.methods` (the same file, `#transcriptions`, _Shown to the clients_; core's `08-project-configuration-local.adoc#project-levels`). The web app offers the microphone in a field of a project only with a method the project allows, and names the reason where none is left, as it does for the machine; a field without a project follows the machine alone. The mock serves the value, and its transcription route refuses by it. PLAN-37 has landed and reads no narrowing (`voice/methods.ts`, `usableMethods`): the browser's own recognition is offered and runs in such a field without a question to the runtime, and _Try again on this machine_ can offer a local model the project leaves out; both follow the project's methods too. `chat.adoc#microphone` then no longer says that the app does not read it, and `03-web-app.adoc#web-voice` is true as it stands.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: `detail_link` occurs in no source, scenario or design document; a report with `detail` opens its view in both clients, in tests that read the mock's answer and fail at fce67e32; a component test with a project that allows one of two methods finds the microphone with that one, and with none allowed finds it off with its reason; both fail before this deliverable (evidence order: `test-first`).
8. **A notice prints the command that opens its hold, and `config show` takes `--machine`**
   - What: Added 2026-12-25 at the drain of the inbox (`clients-doc-status-2026-12-25-001` and `-002`), both read again at `48672fd5f`. (a) By `04-console.adoc#pushed` the command of a notice and of `needs` is one derivation: a hold opens the plan or the epic it is on. `needs`, `status` and `!` take it from `OverviewFormatting.needsItemCommand` (`:1035`), which is right. The pushed notice has its own in `ConsoleNotice.holdLine` (`:671`): `held` and `landing_failed` always print `epic <id>`, and `stalled`, `condition` and `integrity_hold` always print `plan <id>`, so a plan's held item is printed with `epic <plan id>`, which opens nothing. The event names what it is on (`subject_kind`, or the envelope's scope). One derivation is left, used by both. The row `integrity_hold` of the table in `04-console.adoc` gets `epic <id>` for an epic's, as its neighbours have it. (b) `01-commands.adoc` gives `config show`, `set` and `unset` the same three level options, and `ShowCommand` has only `--project` and `--plan`. `--machine` is added as the explicit form of the read without a scope, exclusive with the other two.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: for each of `held`, `landing_failed`, `stalled`, `condition` and `integrity_hold` a test sends the event of a plan's hold and of an epic's hold and asserts the whole command, equal to the one `needs` prints for the same item; the plan's `held` and `landing_failed` and the epic's `stalled`, `condition` and `integrity_hold` fail at 48672fd5f; `config show --machine` prints what `config show` prints, which fails at 48672fd5f, and is refused together with `--project` and together with `--plan`, a test each (evidence order: `test-first`)

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **The specification wins, read at its `origin/main`.** `pm-mcp-core` and `plan-marshall-documentation` are read with `git show origin/main:…` after a fetch, never changed. Where this spec and the specification differ, the specification counts and the landing report says so. A name the specification leaves open is the lane's choice only after a search in both repositories, and the report says where it searched.
- **Nothing is proven against a daemon.** The documents and the landing report say so where they name these acts.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **A reviewer's request is checked against this spec and the design before it is followed.** PLAN-24 needed a third pull request because an agreed text was changed back on a reviewer's word.
- **German.** A new `de` string follows the German rule set of the catalogue (du-imperative, the glossary).
- Order: 1 and 2 first; 3, 4, 6 and 7 (a) are independent; 7 (b) after 3; 5 after 2, because both change `AnswerCommand`; 8 is independent.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20390 -Dpm.web.port=20391`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20390`, app `20391` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No timer wait in a test. Pre-1.0: no shim, no second route kept beside the specified one.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1): Deliverables 1 to 3 first, then 4 to 8.
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `StartDialogue.create` announces every answer that names an id, `StartView.svelte` sets `justCreated` for any answer, `commit_refused` occurs in no source and no document of this repository — read at `fce67e32`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: read at the staging of 2026-12-25; the commits since fce67e32 change the CI configuration and the land-spec skill only
- OBSERVED: core's catalogue has `created` -> `start.committed` and `refused` -> `start.ready` with `commit_refused` (`09-bootstrap-and-lessons.adoc:87,96,104,119`) — read at core `37d5984c`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: read at the staging of 2026-12-25; the commits since fce67e32 change the CI configuration and the land-spec skill only
- OBSERVED: `DecisionAnswerRequest` has no revision, `DecisionEnvelope` has one; `question-answer` names the `revision` it answers (`02-link-grammar.adoc:191`) — read at `fce67e32` and core `37d5984c`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: read at the staging of 2026-12-25; the commits since fce67e32 change the CI configuration and the land-spec skill only
- OBSERVED: the route table has a single decision below its scope only (`01-processes-and-transport.adoc:209`) and `lesson_release` among the acts of a project (`:177`) — read at documentation `d4b5bc9`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: read at the staging of 2026-12-25; the commits since fce67e32 change the CI configuration and the land-spec skill only
- OBSERVED: the catalogue's link is `speech`, a failed check returns to `roles.speech`, `allow` carries the provider's base URL, model id and credential key (`19-onboarding-aspects-models-providers.adoc`) — read at core `37d5984c`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: read at the staging of 2026-12-25; the commits since fce67e32 change the CI configuration and the land-spec skill only
- OBSERVED: `acceptRemaining` keeps every open item in both clients, and `ReviewItemResource.proposal` is a text — read at `fce67e32`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: read at the staging of 2026-12-25; the commits since fce67e32 change the CI configuration and the land-spec skill only
- OBSERVED: `askHeld` repeats the prompt for an input it does not know without a line, and `askProposal` takes an empty line as accept — read at `fce67e32`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: read at the staging of 2026-12-25; the commits since fce67e32 change the CI configuration and the land-spec skill only
- HYPOTHESIS: the state `start.committed` reaches the client in the answer to `create` and not in an event only — the route's answer is "the new state" by the documentation's _Operator endpoints_; confirm in Deliverable 1
- OBSERVED: `ConsoleNotice.holdLine` chooses `plan` or `epic` by the kind for `held`, `landing_failed`, `stalled`, `condition` and `integrity_hold`, `needsItemCommand` by the id the item names; `ShowCommand` declares no `--machine` — read at `48672fd5f`
  - verdict: corroborated | checked_at: 48672fd5f5d23e7f978ddd5c977a665dfeaf6742 | by: ui-improvements-2/analyze | rescoped: n/a | evidence: read by the orchestrator at the drain of 2026-12-25: ConsoleNotice.java:671-745, OverviewFormatting.java:1035-1055, ConfigCommand.java:1027-1043

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/StartState.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/start/EntryResource.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionAnswerRequest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/speech/SpeechUnavailableReason.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/control/ReviewItemResource.java`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/control.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/control.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/operator.de.properties`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/SpeechRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DecisionsScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/SpeechRoleScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/StartScenarioTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/DecisionAddress.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/SpeechDialogue.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueContractTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerTranscriptTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ReviewPromoteEditTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/SpeechRoleWalkTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/LessonSourceCommandTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReportFrom.java` (Deliverable 7)
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/report/ReportItem.java` (Deliverable 7)
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/report/ReportRecordsTest.java` (Deliverable 7)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockConfigRoutes.java` (Deliverable 7)
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json` (Deliverable 7)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/FullyOnboardedScenarioTest.java` (Deliverable 7)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ReportsCommandTest.java` (Deliverable 7)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ReportsPrintedWidthTest.java` (Deliverable 7)
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.svelte` (Deliverable 7)
- OBSERVED: `pm-web-app/src/lib/views/ReportsView.test.ts` (Deliverable 7)
- OBSERVED: `doc/design/shared/reports.adoc` (Deliverable 7)
- OBSERVED: `doc/design/terminal-client/24-reports.adoc` (Deliverable 7)
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/ConsentBox.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/SpeechScreen.test.ts`
- OBSERVED: `pm-web-e2e/tests/speech-role.spec.js`
- OBSERVED: `doc/design/terminal-client/01-commands.adoc`
- OBSERVED: `doc/design/terminal-client/03-dialogues.adoc`
- OBSERVED: `doc/design/terminal-client/07-transcripts-steps-4-7.adoc`
- OBSERVED: `doc/design/terminal-client/14-transcripts-decisions.adoc`
- OBSERVED: `doc/design/terminal-client/18-starting.adoc`
- OBSERVED: `doc/design/terminal-client/19-actions.adoc`
- OBSERVED: `doc/design/shared/work-actions.adoc`
- OBSERVED: `doc/design/web-app/machine-settings.adoc`
- OBSERVED: `doc/design/web-app/onboarding-steps-4-7.adoc`
- OBSERVED: `doc/design/web-app/onboarding-texts.adoc`
- OBSERVED: `doc/Traceability.adoc`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeHoldTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `pm-web-app/src/lib/voice/methods.ts` (Deliverable 7)
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.svelte` (Deliverable 7)
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.test.ts` (Deliverable 7)
- OBSERVED: `doc/design/web-app/chat.adoc` (Deliverable 7)

## Dependencies and Sequencing

- Depends on: none
- PLAN-37 changes `client.ts`, `StartView.svelte`, `DecisionView.svelte` and `FindingsReviewModal.svelte` in other places; PLAN-27 re-reads the terminal's texts and captures. PLAN-37 has merged (#965, `c6e7e5933`); its anchors were read again there on 2026-12-25 and hold, only line numbers moved. With PLAN-27 it shares the texts of `onboarding.*` and `operator.*` (PLAN-27 removes unused ones), `ConfigCommand.java` and `WorkChatDialogueTest.java`. The operator decided on 2026-12-25 that both run at the same time: re-read `origin/main` before the last full verify, and whichever merges second resolves the catalogues by keeping PLAN-27's removals and this plan's additions. The anchors above are then re-read at `origin/main` first, and what PLAN-27 captured of a screen this plan changes is captured again here.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-39-clients-follow-the-specified-contracts.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

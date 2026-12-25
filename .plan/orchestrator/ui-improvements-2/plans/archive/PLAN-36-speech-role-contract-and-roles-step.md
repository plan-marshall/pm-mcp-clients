# PLAN-36: The speech role: contract, mock, and the roles step of both clients

epic: ui-improvements-2
workstream: WS-07

> Staged plan spec, one shippable unit. Staged 2026-12-24 on the operator's word ("take the voice input"). First of the two plans that build the work package `doc/plans/web-voice-input.adoc` (Milestone 11): its tasks 1 and 2. PLAN-37 builds tasks 3 to 5, the microphone.
>
> What is NOT here, and why: any microphone, recording or browser choice (PLAN-37); the measured speed of a local model and the limit it gives (`onboard.roles.speech.limit`, "recordings up to 0:48"), which is the package `voice-local-limit` and was not asked for; a screen for a project's narrowing, which the design says is not designed yet (`doc/design/web-app/chat.adoc#methods`).

## Objective

Dictation needs to know which methods this machine allows. Today nothing does: the state `roles.speech` is drawn read-only, three consent kinds of the design do not exist in the contract, and no route takes a recording. After this plan the operator allows, checks and withdraws the methods of the speech role (the browser's recognition, a local model, a provider) in the web app and in the terminal, against the mock; the machine's answer names them with their availability; and `POST /api/v1/transcriptions` answers a recording with a scripted text, so that PLAN-37 has something to record for.

## Deliverables

1. **The contract of the speech role in `pm-api`**
   - What: (a) `ConsentKind` gains `scan_speech_model`, `transcribe_browser` and `transcribe_provider`. The last two are only remembered: they offer _yes, and don't ask again_ and _not now_, never a plain yes (`doc/design/shared/consents.adoc#speech`); `rememberable()` cannot say that, so the kind says it. (b) A read model of the speech role in the machine's answer (`GET /api/v1/machine`): each method (`browser`, `local`, `provider`) with whether it is allowed and whether it is available, and if not, why (consent missing, model not found, credential missing); for the local model its name, its model file and whether it knows English only; for the provider its id. (c) The transcription: the route `POST /api/v1/transcriptions?method=local|provider` with `project` and `language` as optional parameters, the recording as the `audio/wav` body, the answer `{text}` whose `text` may be empty, and the error codes `transcription_not_allowed` and `transcription_failed` with its reason. A `language` that is not two letters of ISO 639-1 and a recording above 8 MB are `invalid_arguments`. (d) The texts of `doc/design/web-app/onboarding-texts.adoc#texts-speech` and the `common.transcribe.*` and `common.consent.kind.*` keys of `doc/design/shared/consents.adoc#texts`, in English and German. Two keys collide with what stands today: `onboard.roles.speech.title` has another text, and the design's `onboard.roles.speech.consent.title` stands as `onboard.roles.speech-consent.title`; the design's texts win, a key without a reader goes.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Persona: plan-marshall:persona-implementer
   - Done when: contract tests read and write every method in every availability with literal wire names; a member the client does not know is read over; a test shows that each kind of consent offers exactly the answers the design gives it; the catalogue tests hold every key above in `en` and `de` (evidence order: `test-first`).
2. **The mock plays the speech role**
   - What: The onboarding scenario has `roles.speech` and one fixed `roles.speech-consent`. It gains the way the design describes: the methods are chosen in `roles.speech`; `roles.speech-consent` asks one consent per chosen method, in turn, each with its own answer; `roles.speech-check` looks for the local model and checks it; `roles.speech-write` records the allowed methods. A method whose consent is not given is not allowed. The scenarios offer a local model found, one not found, one that knows English only and one that fails the sample, and a provider with and without its token. `GET /api/v1/machine` follows what was recorded; a withdrawn `transcribe_browser` or `transcribe_provider` takes its method out of use at once, a withdrawn `scan_speech_model` leaves a checked model in use. `POST /api/v1/transcriptions` answers in the order the specification gives (allowed by the machine, not narrowed away by the project, consent, the language of an English-only model), then with a scripted text, an empty text, or a failure of the provider, chosen by the scenario or by the control route the mock already uses for failures on demand. It checks that the body is a 16 kHz mono WAV and refuses another, so that a wrong recording of PLAN-37 fails here and not at the daemon. Nothing of a recording is written to a log.
   - Skills: pm-dev-java:java-core, pm-dev-java:java-security, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: scenario tests walk the four states for each method and each outcome of the check; one test per refusal and per scripted answer of the transcription; a test sends a body with every byte value and shows that the mock read it unchanged; a test shows that a body that is no 16 kHz mono WAV is refused (evidence order: `test-first`).
3. **The web app's roles step and machine settings**
   - What: `roles.speech` leaves the read-only states (`STATUS_STATES` of `screens.ts`) and gets its screen after `doc/design/web-app/onboarding-steps-4-7.adoc#speech`: the methods with where the audio goes, the model file, the provider, _Allow n methods_ and _Back_; then the consents, each with its own answer; then the check line with its four outcomes; then the overview's line with the short names. The roles overview shows the line _Dictation · the speech role_ with _Allow methods…_; _Use the defaults_ leaves the role off. The machine settings show the allowed methods under ④ Roles, and a speech consent withdrawn in _Remembered consents_ shows its method as no longer allowed without a reload (`doc/design/web-app/machine-settings.adoc#speech`).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: component tests walk each method to _allowed_, with a refused consent, with each outcome of the check and with a missing token; the registry test of the screens names `roles.speech` as an input state; an end-to-end test against the mock allows two methods, sees them in the machine settings and withdraws one; axe finds nothing on the new screens at 1440 and 390 px (evidence order: `test-first`).
4. **The terminal's roles step**
   - What: `v) dictation` of the roles overview (key `operator.key.dictation`) leads through `doc/design/terminal-client/07-transcripts-steps-4-7.adoc#t-roles-speech`: the note that the terminal records no audio, the methods as toggles, the model file before the consents, one consent per kind (`r`/`n` for the two that are only remembered, `y`/`r`/`n` for `scan_speech_model`), the check line, and `✓ Dictation: …`. The list of remembered consents of `pm-operator config` shows and withdraws the three kinds. The dialogue has toggles, a value prompt and the rememberable consent already (`ChoicePrompt`); the plan reuses them and adds no second form of any of them.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a transcript test holds the whole walk of the design in `en` and `de` with literal lines; `y` at `transcribe_browser` is refused with the answers that are offered; a test withdraws each kind; the design's transcript and the output agree, and where they do not the document is corrected in this change (evidence order: `test-first`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **The wire names follow the specification, and what it leaves open is reported.** The hub names the route, its parameters and what the machine's answer holds (`01-processes-and-transport.adoc#transcriptions` in `plan-marshall-documentation`), not every member name. Where a name is this plan's choice, the landing report lists it, so that the daemon's owner can take or change it. The daemon and the engine serve nothing of this yet; nothing here is proven against them, and the report says so.
- **A recording is never kept.** No log line, no scenario file, no test artefact holds audio of a person; test recordings are generated tones.
- The package file `doc/plans/web-voice-input.adoc` stays; PLAN-37 completes it.
- Order: 1, then 2, then 3 and 4, which are independent of each other.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20360 -Dpm.web.port=20361`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20360`, app `20361` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No timer wait in a test. Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1).
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: `ConsentKind` has 14 kinds and none of the three speech kinds; its answers are described by `rememberable` and `noBehavior` only (`pm-api/src/main/java/de/planmarshall/api/onboarding/ConsentKind.java:21-66`) — read at `e1dd326d`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: ConsentKind.java:21-66 read in full
- OBSERVED: the web app draws `roles.speech` read-only "until the speech role is built" (`pm-web-app/src/lib/views/onboarding/screens.ts:219-229`) — read at `e1dd326d`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: screens.ts:219-229 read
- OBSERVED: the onboarding scenario has `roles.speech` and `roles.speech-consent`, the latter with the fixed kind `transcribe_browser`, and neither `roles.speech-check` nor `roles.speech-write` (`scenarios/onboarding.json`) — read at `e1dd326d`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: scenarios/onboarding.json: states read, neither speech-check nor speech-write
- OBSERVED: `onboard.roles.speech.title` reads "Choose the methods of speech transcription" (`onboarding.en.properties:89`), the design gives it "Dictation · the speech role" — read at `e1dd326d`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: onboarding.en.properties:89 against onboarding-texts.adoc
- OBSERVED: the request of `pm-api` carries its body as bytes (`HttpRequest.java:28`); no route `transcriptions` and neither error code exists — read at `e1dd326d`
  - verdict: corroborated | checked_at: e1dd326d64e8caf8f90bbc95af0b169577a29dcf | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: HttpRequest.java:28; no hit for transcriptions in production code
- HYPOTHESIS: the mock's web listener hands a binary body on unchanged; only `pm-api`'s own request type was read — Deliverable 2's test decides it
- HYPOTHESIS: `pm-operator config` lists consents generically by kind, so the three new ones need no change of `ConfigCommand` (`:1710-1742`) — read in part

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/onboarding/ConsentKind.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/resource/ApiErrorCode.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/MachineApiPaths.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/speech/` (new: the speech role's read model and the transcription)
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/OnboardingCatalogueTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/GermanCatalogueTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/onboarding/OnboardingRecordsTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` (the machine's answer, the route of the transcriptions)
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/SpeechRegistry.java` (new)
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/OnboardingScenarioTest.java`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/screens.registry.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.test.ts`
- OBSERVED: `pm-web-e2e/tests/onboarding.spec.js`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/OnboardingDialogueIT.java`
- OBSERVED: `doc/design/terminal-client/07-transcripts-steps-4-7.adoc`
- OBSERVED: `doc/Traceability.adoc`

## Dependencies and Sequencing

- Depends on: none
- PLAN-24 changes `StateDialogue.java`, `ChoicePrompt.java` and the mock beside this plan in other places (the keys of the terminal's decisions and holds); whichever merges second re-reads the other's merge.
- PLAN-35 changes the mock's overview and two texts of `common.*.properties`; no shared deliverable.
- PLAN-27 re-reads the terminal's captures after this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-36-speech-role-contract-and-roles-step.md effort=high
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

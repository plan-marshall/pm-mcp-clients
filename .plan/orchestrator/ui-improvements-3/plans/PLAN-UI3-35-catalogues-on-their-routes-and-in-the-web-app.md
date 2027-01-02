# PLAN-UI3-35: The catalogues on their specified routes, in both clients, and the web listeners without a port

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Each catalogue file has its own revision and its records their own routes, a refused file can be read and rewritten, the web app gets the tab _Catalogues_, and the listeners take their port from the configuration. Cut out of PLAN-UI3-21 on 2026-12-30.

## Deliverables

1. **The catalogue on its routes**
   - What: One revision for each file, `PUT` and `DELETE` of a record with its members, `enabled` as a member; terminal and mock in the same change (K-1, `#catalogue-bodies`).
   - Findings:
     - CR2-214 (minor): Catalogue members are not set under their record in English
   - From the document review of 2026-12-29 (#1041, `machine-settings.adoc`): the clients leave the provisional `GET`/`PUT /api/v1/machine/settings` for `GET /api/v1/machine` and `/api/v1/config/machine/{key}`: `ConfigCommand.java`, `client.ts`, the mock and their tests in one change. Look first whether PLAN-UI3-10 has done it.
   - A level file that is refused as a whole (documentation #309, `02-local-api-resources.adoc#catalogue-bodies`; the operator, 2026-12-29; inbox `doc-review-2026-12-29-001`): reading a catalogue says `file: read | absent | refused`, with `revision` for `read` only. A change of a refused file is answered `409` `catalogue_file_refused` with `findings[]` and `rewritable`. Where `rewritable` is true, a `PUT` with `rewrite_refused_file: true` and no `revision` writes the file again with this one record, and the answer carries `rewrote_refused_file: true`; `DELETE` does not take the member. The answer of a change names in `dropped[]` the members that went with a refused entry. `pm-api`, the mock and the terminal together: the terminal shows what was found, offers the rewrite only where `rewritable` is true, after a confirmation that says the other records of the file are lost, and names the dropped members. The web app shows it with deliverable 3.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the mock serves a refused file, rewritable and not, and against it the terminal shows the findings, rewrites only after the confirmation, never offers it where `rewritable` is false, and names the dropped members; the documents of the design say what the client shows (evidence order: `test-first`).
2. **A finding of the check has a `code`**
   - What: In `pm-api`, the mock and the terminal, which writes words for each class.
   - Findings:
     - CR2-213 (minor): `config check` ends in bare class names
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - `credentials_file_invalid` (500, documentation #299, `01-processes-and-transport.adoc:265`) has no code in `ApiErrorCode` and no text in either client.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **The catalogues in the web app**
   - What: The operator's decision D2 (#1062, `machine-settings.adoc#catalogues`; UC-ONB-10 and UC-PRJ-1, documentation #314): the tab _Catalogues_ of the settings (`/settings?tab=catalogues`) lists the machine's catalogues with each record's values in force, the level each comes from, what is switched off, and what was refused. A record is set, added, unset, switched on and off at the machine's level against the revision of its file; a member that decides about a host is confirmed first. The same acts stand in a project's setup for its own level, where unsetting such a member sends `expected_overrides`. A refused file is shown and rewritten as in deliverable 1. `SETTINGS_TABS` has no such tab at `f838cb295`; routes, records and mock come from deliverable 1.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock, in a browser and in both languages: the tab opens from its address and from the page; a changed member shows its new level and what it overrides, and unset gives the lower value back; a member that decides about a host is never sent without its confirmation; a change against an old revision writes nothing and shows the value that stands; a refused file is rewritten only where `rewritable` is true and after the confirmation; the same for a project's level; typed text is guarded like in every form (evidence order: `test-first`).
4. **The web listeners take no port**
   - What: `pm-operator web enable` and `web disable` lose `--port` (#1062, `01-commands.adoc`; the requirement says the acts take no port option): a listener's port is a value of the configuration (`web.port`, `web.lan_port`), used the next time the listener opens. Both leave the provisional `PUT /api/v1/web` with its port for `PUT` and `DELETE /api/v1/web/listeners/{loopback|lan}`: `WebCommand`, `LanListenerOpening`, `EntryFlow` and the mock in one change. The devices go with them (left by PLAN-UI3-15, read at `a32afaee2`): a device is renamed with `PATCH` and all others are revoked with `?others` (`01-processes-and-transport.adoc:248`); the terminal sends `PUT` and `?scope=` (`WebCommand.java:542, 577`), the web app `PUT` for the name (`client.ts:4286`), and the mock takes only the contract's forms afterwards. The daemon serves only `PUT /api/v1/web` today (read at `96abd43`): the landing says that web access needs its next version.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: `--port` is refused as an unknown option, no client sends a port or calls `/api/v1/web`, `config` sets both ports, and the help and the transcripts name no `--port` (evidence order: `test-first`).

5. **The setup's states as the engine serves them** (core's answer of 2026-12-31 to our request, points 6 to 8)
   - What:
     - **A later run is told by a member:** the representation of a state carries `onboard_run` (`first_run`, `auto`, `reconfigure`, or `null`). Both clients read it for their words and the way back, and what stands in for it goes: the comparison of an aspect with a machine that is set up (`machineSteps.ts:191`, `stores/runtime.ts:137`, `AspectRunSource`). The mock serves it; `machine-settings.adoc:108` follows.
     - **Two consents in one state:** `catalogue.consent` has one link for each kind and answer: `yes:model_advice`, `yes_remember:model_advice`, `no:model_advice`, and the same for `probe_harness_models`. A state with one consent keeps `yes`, `yes_remember` and `no`. The same form holds where the choice of the voice asks for several methods at once (core #1386, `4a82cc25e`): `yes_remember:transcribe_browser` and `no:transcribe_browser`, likewise for `transcribe_provider`, and for `scan_speech_model` with `yes:` too; a client offers only the links the state has. Mock, `ConsentScreen.svelte`, the terminal's state dialogue and the design take them.
     - **The steward's task:** its role and its start are served, so the time at work counts from the served start, also after a reload. The task cannot be left, on purpose: no client offers an act that ends or skips it, and the design's sentences on leaving it go. `q` in the terminal and closing the page stay: they end the client, not the task (`03-dialogues.adoc:274`).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock, in both clients: each of the four values gives its words and its way back, also after a reload; one of the two consents is remembered and the other declined, and each request carries its own link; the time of a steward's task is right after a reload, and no act is offered on it but the client's own end (evidence order: `test-first`).
6. **What PLAN-UI3-40 left** (`landings/PLAN-UI3-40.md`, read at `65bc43d16`, not run)
   - What:
     - (minor) A project's setup that is finished meanwhile drops an identity the person typed without a word (`ProjectOnboardingView.svelte:673`, `isComplete` gives an empty list): the words are shown, as while the run goes on.
     - (minor) The card of an overtaken identity always shows the row of the mark, also where both are equal, and never the recorded one (`:697`, `recorded: null`): a row stands only where the two differ, and has both.
     - (minor) A navigation of the router that replaces an entry can give it a wrong number (`navigation/history.ts:147`): show by a test whether it happens, and repair it then. `RoleAnswers.java:231` of the mock answers `changed` where nothing changed.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: each point has a test that fails at `65bc43d16`, or a line in the landing that says why it is not true (evidence order: `test-first`).

### Settle first

- Deliverable 5: core writes the three points into its documents with PLAN-CL-128 (not found in core on 2026-12-31). Read `state-catalogue/14-machine-onboarding.adoc` and `19-onboarding-aspects-models-providers.adoc` again and follow them where they differ from the names here.
- **Deliverable 3 has a place in the design, but no picture and no words:** `machine-settings.adoc#catalogues` is one paragraph. Draw the tab and a project's part in the design documents first, with the texts in both languages, and ask the operator before it is built. Ask there too where the web app shows the check of a checkout's configuration before it lands (`config check`): UC-PRJ-1 has it in a project's settings, no design of the web app names it.
- The catalogues' records are in `08-catalogue-records.adoc` of core since core #1363; levels, merge, validation and the operator's acts stay in `07-catalogues.adoc`.
- From the document review handed over by `ui-improvements-2` on 2026-12-29:
  - Deliverable 1, `unset` of a record: at the project level, unsetting a member that decides about a host sends `expected_overrides`, and `409 conflict` shows the new value and asks again (`02-operator-channel.adoc:174`, #1036); contract, mock and terminal together. The engine has it since core #1380 (ADR `core-catalogue/008`, read at `1716a14e9`): the conflict names the members and never a value, so the client reads the catalogue again and shows the value from there; an entry that is missing, or one for a member the change does not unset, is refused `invalid_arguments`; a level whose file or sidecar path holds something other than a file reads `refused` with a finding, never `absent`, and is not `rewritable`. The mock answers in the same way, and deliverable 3 follows it in the web app.
- The words for a refused catalogue file, its rewrite with the loss of the other records, and the dropped members stand in no design document: propose them in `01-commands.adoc` and ask the operator before the texts are built.

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 84, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21350`, app `21351`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **The theme audit runs on `main` only:** run `npm run test:theme` in `pm-web-e2e` before the pull request with deliverable 3. Where PLAN-UI3-13 has landed, the new tab joins its pictures (`visual.spec.js`).
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review (deliverables 1 and 2)
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 84 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/CatalogueCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/WebEnableLanTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EntryFlowTest.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/config/ConfigCheckFinding.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/resource/ApiErrorCode.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/config/ConfigCheckCodecTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/resource/ErrorTextsTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockCatalogueRoutes.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockConfigRoutes.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/http/MockCatalogueRoutesTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/http/MockConfigRoutesTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.ts`
- HYPOTHESIS: `pm-web-app/src/lib/routes.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectOnboardingView.test.ts`
- HYPOTHESIS: `pm-web-e2e/tests/entry.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `doc/design/terminal-client/08-transcripts-later.adoc`
- HYPOTHESIS: `doc/design/web-app/machine-settings.adoc`
- HYPOTHESIS: `doc/design/shared/project-onboarding.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/onboarding/MachineOnboardingState.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/AspectRunSourceTest.java`
- HYPOTHESIS: `pm-web-app/src/lib/machineSteps.ts`
- HYPOTHESIS: `pm-web-app/src/lib/machineSteps.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.consents.test.ts`
- HYPOTHESIS: `doc/design/web-app/onboarding.adoc`
- HYPOTHESIS: `doc/design/web-app/onboarding-steps-4-7.adoc`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/RoleAnswers.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-10, PLAN-UI3-21, PLAN-UI3-27, PLAN-UI3-31
- PLAN-UI3-31 gives both clients the way out of a later run (`step_out`) before deliverable 5 changes how they know one.
- PLAN-UI3-21 renames in the same commands and scenarios first. PLAN-UI3-27 changes the settings of the web app and runs now.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-35-catalogues-on-their-routes-and-in-the-web-app.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

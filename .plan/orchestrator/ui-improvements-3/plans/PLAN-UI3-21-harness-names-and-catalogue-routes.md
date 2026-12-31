# PLAN-UI3-21: The verb `harness`, five names, and the catalogues on their specified routes

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The command is registered as `client` and has to be `harness`; `doc/plans/harness-decision-log-hold-names.adoc` describes this and four more renamings. The catalogue verbs and the mock agree with each other on a form the contract does not have.

## Deliverables

1. **The renamings**
   - What: As the work package lists them, in its order; it is then closed as its rules say.
   - Findings:
     - CR2-292 (minor): Client verbs name neither the harnesses nor the next step
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **The options of the harness verbs**
   - What: `--scope user|project` on `install`, `update` and `remove`, `--yes` on the first two, refused where enforcement would get weaker (`01-cli-and-installer.adoc#harness-installer`). Whether every subcommand but `status` becomes a request to the runtime is new behaviour: when the routes are not specified, it is named in the landing and not built.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
3. **The catalogue on its routes**
   - What: One revision for each file, `PUT` and `DELETE` of a record with its members, `enabled` as a member; terminal and mock in the same change (K-1, `#catalogue-bodies`).
   - Findings:
     - CR2-214 (minor): Catalogue members are not set under their record in English
   - From the document review of 2026-12-29 (#1041, `machine-settings.adoc`): the clients leave the provisional `GET`/`PUT /api/v1/machine/settings` for `GET /api/v1/machine` and `/api/v1/config/machine/{key}`: `ConfigCommand.java`, `client.ts`, the mock and their tests in one change. Look first whether PLAN-UI3-10 has done it.
   - A level file that is refused as a whole (documentation #309, `02-local-api-resources.adoc#catalogue-bodies`; the operator, 2026-12-29; inbox `doc-review-2026-12-29-001`): reading a catalogue says `file: read | absent | refused`, with `revision` for `read` only. A change of a refused file is answered `409` `catalogue_file_refused` with `findings[]` and `rewritable`. Where `rewritable` is true, a `PUT` with `rewrite_refused_file: true` and no `revision` writes the file again with this one record, and the answer carries `rewrote_refused_file: true`; `DELETE` does not take the member. The answer of a change names in `dropped[]` the members that went with a refused entry. `pm-api`, the mock and the terminal together: the terminal shows what was found, offers the rewrite only where `rewritable` is true, after a confirmation that says the other records of the file are lost, and names the dropped members. The web app shows it with deliverable 6.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the mock serves a refused file, rewritable and not, and against it the terminal shows the findings, rewrites only after the confirmation, never offers it where `rewritable` is false, and names the dropped members; the documents of the design say what the client shows (evidence order: `test-first`).
4. **A finding of the check has a `code`**
   - What: In `pm-api`, the mock and the terminal, which writes words for each class.
   - Findings:
     - CR2-213 (minor): `config check` ends in bare class names
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - `credentials_file_invalid` (500, documentation #299, `01-processes-and-transport.adoc:265`) has no code in `ApiErrorCode` and no text in either client.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

5. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-004 (major): Verbs of the specification with no registered command, outside the design's open list
     - CC-087 (minor): `enrol-harness` runs the version probe in the client process and resolves the executable from the probe's first word or the client id
     - CC-105 (minor): `bundle_drift` of the design has no kind, no badge and no command
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
6. **The catalogues in the web app**
   - What: The operator's decision D2 (#1062, `machine-settings.adoc#catalogues`; UC-ONB-10 and UC-PRJ-1, documentation #314): the tab _Catalogues_ of the settings (`/settings?tab=catalogues`) lists the machine's catalogues with each record's values in force, the level each comes from, what is switched off, and what was refused. A record is set, added, unset, switched on and off at the machine's level against the revision of its file; a member that decides about a host is confirmed first. The same acts stand in a project's setup for its own level, where unsetting such a member sends `expected_overrides`. A refused file is shown and rewritten as in deliverable 3. `SETTINGS_TABS` has no such tab at `f838cb295`; routes, records and mock come from deliverable 3.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock, in a browser and in both languages: the tab opens from its address and from the page; a changed member shows its new level and what it overrides, and unset gives the lower value back; a member that decides about a host is never sent without its confirmation; a change against an old revision writes nothing and shows the value that stands; a refused file is rewritten only where `rewritable` is true and after the confirmation; the same for a project's level; typed text is guarded like in every form (evidence order: `test-first`).
7. **The web listeners take no port**
   - What: `pm-operator web enable` and `web disable` lose `--port` (#1062, `01-commands.adoc`; the requirement says the acts take no port option): a listener's port is a value of the configuration (`web.port`, `web.lan_port`), used the next time the listener opens. Both leave the provisional `PUT /api/v1/web` with its port for `PUT` and `DELETE /api/v1/web/listeners/{loopback|lan}`: `WebCommand`, `LanListenerOpening`, `EntryFlow` and the mock in one change.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: `--port` is refused as an unknown option, no client sends a port or calls `/api/v1/web`, `config` sets both ports, and the help and the transcripts name no `--port` (evidence order: `test-first`).

### Settle first

- **Deliverable 6 has a place in the design, but no picture and no words:** `machine-settings.adoc#catalogues` is one paragraph. Draw the tab and a project's part in the design documents first, with the texts in both languages, and ask the operator before it is built. Ask there too where the web app shows the check of a checkout's configuration before it lands (`config check`): UC-PRJ-1 has it in a project's settings, no design of the web app names it.
- The catalogues' records are in `08-catalogue-records.adoc` of core since core #1363; levels, merge, validation and the operator's acts stay in `07-catalogues.adoc`.

- From the document review handed over by `ui-improvements-2` on 2026-12-29:
  - `antigravity` and `codex` reach `["command"]` only (`01-harness-detection.adoc`, #1036); `antigravity.json:84`, `codex.json:88` and `HarnessIntegrationTableTest.java:45,47` still say `serve` too. `claude` and `opencode` keep both.
  - Deliverable 3, `unset` of a record: at the project level, unsetting a member that decides about a host sends `expected_overrides`, and `409 conflict` shows the new value and asks again (`02-operator-channel.adoc:174`, #1036); contract, mock and terminal together.
  - `AspectOwnedKeys.java:41` holds `harness.`, the key is `harnesses.default` (`01-commands.adoc:187`): the client does not see that an aspect owns it.
  - CC-004: `epic-worktree`, `kit`, `harness` and `workflows validate|catalogue` are on the design's list of open verbs now (#1036); the finding keeps what stands outside it.
- The package names `pm-relay` and `pm-web-e2e`, where no hit was found: search again.
- `FIELD_DECISIONS` of `PlanCompletionReport` is the report's own name and stays.
- The words for a refused catalogue file, its rewrite with the loss of the other records, and the dropped members stand in no design document: propose them in `01-commands.adoc` and ask the operator before the texts are built.
- **The probe of a harness's version belongs to the runtime** (`02-operator-channel.adoc:164`). Until it serves one, the deviation stands in the implementation watch and the landing lists the ask (CC-087).
- CC-004 names verbs of the specification that no command has. `waive`, `decline`, `unwaive` and `waivers` are not built (the operator, 2026-12-27), `kit` and the export of the log of decisions wait for a plan of their own.
- **The profiles map no tool call of a real line** (`claude.json:69-72`, `opencode.json:67-70`; L3-6 of PLAN-40), so in a run both clients would show no tool row. A call inside a message cannot be selected by the top-level kind: core has to build it first. It took our proposal on 2026-12-30 and staged it as PLAN-CL-126, deliverable 2 (`pm-mcp-core-closure`): the mapping of the events gets `blocks` with `pointer` (an array in the line) and `kind_pointer` (in one of its elements), and one value may stand in the `match` of more than one kind, so that the one `tool_use` line of OpenCode 2.x gives a call and its result. If core's schema has the member when this plan starts, the mapping and a test on a recorded line belong to it; before that the engine would refuse the profile, so it stays out and the landing says so.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 115, so **two pull requests**: deliverables 1, 2 and 5 (about 55), then 3, 4, 6 and 7 (about 60). Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21210`, app `21211`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **The theme audit runs on `main` only:** run `npm run test:theme` in `pm-web-e2e` before the pull request with deliverable 6. Where PLAN-UI3-13 has landed, the new tab joins its pictures (`visual.spec.js`).
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the plan is about 115 files in two parts, each below 90 — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorGate.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/host/HostDetection.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/host/ProfileDocumentReader.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/intent/IntentDecider.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/intent/PlanIntentResource.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/resource/HarnessEnrolmentResource.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/config/ConfigCheckFinding.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockCatalogueRoutes.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/http/MockConfigRoutes.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanIntentPanel.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/intentWireCatalogues.test.ts`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ClientCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/HarnessDiscoveryTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/OperatorGateTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/CatalogueCommandTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/http/MockCatalogueRoutesTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/http/MockConfigRoutesTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/config/ConfigCheckCodecTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConfigCommandTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/OnboardingScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/IntentScenarioTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/intent/IntentContractTest.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `doc/design/terminal-client/08-transcripts-later.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorKind.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/resource/ApiErrorCode.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/resource/ErrorTextsTest.java`
- OBSERVED: `pm-api/src/main/resources/messages/error.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/error.de.properties`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-web-e2e/tests/entry.spec.js`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/config/AspectOwnedKeys.java`
- HYPOTHESIS: `pm-api/src/main/resources/profiles/antigravity.json`
- HYPOTHESIS: `pm-api/src/main/resources/profiles/codex.json`
- OBSERVED: `pm-web-app/src/lib/views/SettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/routes.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- HYPOTHESIS: `pm-api/src/main/resources/messages/web.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/web.de.properties`
- OBSERVED: `doc/design/web-app/machine-settings.adoc`
- HYPOTHESIS: `doc/design/shared/project-onboarding.adoc`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WebEnableLanTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-10, PLAN-UI3-18
- It renames in six modules, among them scenarios both setup plans change, so it runs with as little beside it as possible.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-21-harness-names-and-catalogue-routes.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

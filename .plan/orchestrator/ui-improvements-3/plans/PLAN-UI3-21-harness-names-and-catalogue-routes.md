# PLAN-UI3-21: The verb `harness`, and five names

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The command is registered as `client` and has to be `harness`; `doc/plans/harness-decision-log-hold-names.adoc` describes this and four more renamings. The catalogues follow in PLAN-UI3-35.

## Deliverables

1. **The renamings**
   - What: As the work package lists them, in its order; it is then closed as its rules say. With them the id of an added harness: `onboarding.adoc` and `onboarding-texts.adoc` say `harness_id` since #1072, for the field of the form, the member of the state, `onboard.field.harness_id` and `onboard.harness.add.required.harness_id`. The code says `client_id` (read at `0488d4c84`: `HarnessAddScreen.svelte`, `HarnessConfirmScreen.svelte`, `harnessAdd.ts`, both catalogues `onboarding.*.properties`, the scenario `onboarding.json`). The profile documents and their reader follow as the package's own point on the harness identifier says.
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
3. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-004 (major): Verbs of the specification with no registered command, outside the design's open list
     - CC-087 (minor): `enrol-harness` runs the version probe in the client process and resolves the executable from the probe's first word or the client id
     - CC-105 (minor): `bundle_drift` of the design has no kind, no badge and no command
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- From the document review handed over by `ui-improvements-2` on 2026-12-29:
  - `antigravity` and `codex` reach `["command"]` only (`01-harness-detection.adoc`, #1036); `antigravity.json:84`, `codex.json:88` and `HarnessIntegrationTableTest.java:45,47` still say `serve` too. `claude` and `opencode` keep both.
  - `AspectOwnedKeys.java:41` holds `harness.`, the key is `harnesses.default` (`01-commands.adoc:187`): the client does not see that an aspect owns it.
  - CC-004: `epic-worktree`, `kit`, `harness` and `workflows validate|catalogue` are on the design's list of open verbs now (#1036); the finding keeps what stands outside it.
- The package names `pm-relay` and `pm-web-e2e`, where no hit was found: search again.
- `FIELD_DECISIONS` of `PlanCompletionReport` is the report's own name and stays.
- **The probe of a harness's version belongs to the runtime** (`02-operator-channel.adoc:164`). Until it serves one, the deviation stands in the implementation watch and the landing lists the ask (CC-087).
- CC-004 names verbs of the specification that no command has. `waive`, `decline`, `unwaive` and `waivers` are not built (the operator, 2026-12-27), `kit` and the export of the log of decisions wait for a plan of their own.
- **The profiles map no tool call of a real line** (`claude.json:69-72`, `opencode.json:67-70`; L3-6 of PLAN-40), so in a run both clients would show no tool row. A call inside a message cannot be selected by the top-level kind: core has to build it first. It took our proposal on 2026-12-30 and staged it as PLAN-CL-126, deliverable 2 (`pm-mcp-core-closure`): the mapping of the events gets `blocks` with `pointer` (an array in the line) and `kind_pointer` (in one of its elements), and one value may stand in the `match` of more than one kind, so that the one `tool_use` line of OpenCode 2.x gives a call and its result. Core's schema has the member since #1377 (`8651bbdae`; ADR `core-profile/029`, `harness-profiles/01-profile-schema.adoc`), so the mapping and a test on a recorded line belong to this plan: `blocks` for `claude`, the one line with two kinds for OpenCode 2.x; the usage and the stop reason of a `turn` stay pointers into the line.
- **No worker may write where a harness keeps its programs** (#1052; core #1393, `49f96b9bd`, `harness-profiles/01-profile-schema.adoc#headless-helpers`; it built `headless.helpers` and `headless.cache_home`). It belongs to deliverable 1, in the same two files. `claude.json` loses `~/.local/share/claude` from `writable_paths` and says `helpers: []`, `cache_home: null`. `opencode.json` loses `~/.cache/opencode`, declares the helper `rg` with the path `~/.cache/opencode/bin`, the variable `OPENCODE_RIPGREP_PATH` and the host tool `rg`, and `cache_home` with `XDG_CACHE_HOME`. `codex` says the same as `claude`. A test of `pm-api` reads the members and holds that no path of a helper lies in the write set. The listing of the harnesses shows `helper_tool_missing` in words in both clients (core, `owed-outside.adoc`). `size` and `is_error` of a tool result in `claude.json` point at the block's `content` and its failure flag (core #1394).
- **The launcher names two more checks.** The engine reads a self-check line only when it names all seven (`SelfCheckResult`, core #1393); `pm-exec` writes five (`Launcher.java:210-216`, read at `65bc43d16`), so a daemon with that engine could not read one. It adds `git_metadata` and `withheld` as `not_applicable`, with its test and `package-info.java`. The mechanisms themselves stay with the work package `exec-hardening`. The daemon's own core must be #1393 or later when it takes this launcher: an older one refuses the two names. Say so in the landing.

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 65, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21210`, app `21211`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the size is as the Standing Constraints estimate it: about 55 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorGate.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/host/HostDetection.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/host/ProfileDocumentReader.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/intent/IntentDecider.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/intent/PlanIntentResource.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/resource/HarnessEnrolmentResource.java`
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
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/http/MockConfigRoutesTest.java`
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
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-web-e2e/tests/entry.spec.js`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/config/AspectOwnedKeys.java`
- HYPOTHESIS: `pm-api/src/main/resources/profiles/antigravity.json`
- HYPOTHESIS: `pm-api/src/main/resources/profiles/codex.json`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessAddScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/HarnessConfirmScreen.svelte`
- OBSERVED: `pm-web-app/src/lib/views/onboarding/harnessAdd.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.harness.test.ts`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/profiles/claude.json`
- HYPOTHESIS: `pm-api/src/main/resources/profiles/opencode.json`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/host/ProfileDocumentReaderTest.java`
- HYPOTHESIS: `pm-exec/src/main/java/de/planmarshall/exec/Launcher.java`
- HYPOTHESIS: `pm-exec/src/main/java/de/planmarshall/exec/package-info.java`
- HYPOTHESIS: `pm-exec/src/test/java/de/planmarshall/exec/LauncherTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-10, PLAN-UI3-18, PLAN-UI3-34, PLAN-UI3-38
- The catalogues, the `code` of a finding and the ports of the web listeners are in PLAN-UI3-35, which follows.
- It renames in six modules, among them scenarios both setup plans change, so it runs with as little beside it as possible.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-21-harness-names-and-catalogue-routes.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

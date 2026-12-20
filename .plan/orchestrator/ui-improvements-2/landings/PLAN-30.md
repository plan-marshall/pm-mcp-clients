# Landing Analysis: PLAN-30 — The shared non-UI plan

epic: ui-improvements-2
workstream: WS-05
pr: #898 (merge commit `097c9a9c`, 101 files, +4499 −717), merged 2026-12-20 through the merge queue

> Landing record for one shipped plan, analysed 2026-12-20 on the operator's word ("analyze, land and emit"), from the inbox message `rb-30-shared-non-ui-code-follow-ups-004` (kind `landing`, a lead, corroborated below against git and the PR) and one read-only three-layer leaf over the merged diff (it also read the sibling checkout `../pm-mcp-core` at `c488b7b1` for the core schema). Every point recorded as checked was re-read by the orchestrator at `097c9a9c`; the rest is marked leaf-only. The lane's `landing-facts` block reads `deliverables_done=1` of 6, `unresolved_review_threads=0`, `sonar_open_new_issues=0`, `total_tokens=unknown`, `plugin_version=unknown`, `harness=opencode`, `model=deepseek-v4.1-flash/high`.

## Deliverable Fidelity vs Spec

The lane counts one deliverable as done because no failing run at the base `ff771d6c` was captured for the Done-when clauses "fails at `ff771d6c`" of D1 to D5. The leaf read the base for every such clause: the tested behaviour was absent there, so each test genuinely fails at the base (several by a test-compile error, not by an assertion). **The gap is missing evidence, not missing behaviour.** The verdicts below read the behaviour.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — Launcher: ABI floor, report members, `--self-check` | partly met | ABI floor (`Confinement.java:36-50`, `Landlock.java:77-83`), the three report members (`Launcher.java:252`) and the `--self-check` form with its `FakeKernel` tests are built. The self-check runs the filesystem write pair only: the specified read refusal with its control is not run (L3-1), and an unobserved refusal can be reported as enforced (L3-2). |
| D2 — Relay `serve --job` only, claude deadline 15, machine profile set, harness table | partly met | `ServeCommand`, `RelayMode` use, `Workspace`, `neutral.json` and `HostDetection.NEUTRAL` are gone; `claude.json` ships 15; the machine profile set is read and verified. The Harness Integration Table guard does not read the specification (L3-3), and `ProfileDocumentReaderTest` carries no neutral assertion although the Done-when names it. |
| D3 — `pm-operator config check` | met | verb, exit codes 0/1/2, read classification and the mock route are built; the CLI and the mock agree on the candidate shape. Exit 1 on any finding follows the local specification, not the plan text "a refusing class". |
| D4 — `pm-operator catalogue` against the mock | met against the mock | five acts, gate classification and the mock routes; the CLI and the mock agree on the candidate shape. Two defects: L3-4, L3-5. |
| D5 — The start wizard's Back | met | `pm-api` offers `back` while no source is stored, the mock and `StartView.svelte` follow the contract, `start.spec.js` is rewritten; the negative controls are real. |
| D6 — The native-image proof | met | `requireGraalVmEnvironment` moved into `@BeforeEach`, `required` with `jvm` refused, `NativeRequirements.requireScript`, workflow `concurrency`, skip count and upload, a negative-control fixture for the bundle guard. The only fail-first runs the lane captured are D6's. |

## Three-Layer Analysis

### Layer 1 — Specified

- **L1-1 (spec defect).** D2's Done-when "the Harness Integration Table test fails when a row of the specification is changed" cannot be met by a test that, under ADR 002, may not read the specification; the spec's own guard (`PM-WATCH-CLIENT-25`) says the test compares with the table. The spec contradicts itself.
- **L1-2 (spec defect).** D3's Done-when says exit 1 "on a refusing class"; the local specification (`01-cli-and-installer.adoc:138`) says exit 1 on any finding. The build followed the specification (leaf-only on the plan text; the build checked by the leaf).
- **L1-3 (spec defect).** D1's Done-when "the checks the specification lists" is not decomposed: the specification lists six check pairs, only the write pair of the filesystem check was built and the report calls the rest `not_applicable`.

### Layer 2 — Implemented

- **L2-1 (checked).** `ProfileDocumentReaderTest` holds no assertion about `neutral` (`git show 097c9a9c:pm-api/src/test/java/de/planmarshall/api/host/ProfileDocumentReaderTest.java`, no match); only `HostDetectionTest` carries it.
- **L2-2 (leaf-only).** `PmExecIT.selfCheck` accepts ABI below 2 as `not_applicable`, so it cannot fail on such a kernel; the nested Landlock ITs now need ABI 3 (`PmExecIT.java:290-298`). `CatalogueCommandTest.staleWriteConflict` runs against a fake server that answers 409 to every write; the revision logic is covered in `MockCatalogueRoutesTest:142-155`.
- **L2-3 (leaf-only).** `TranscriptNormalizer.java:105-125` hides a clock dependence only (the age field is `%6s` of a truncated duration); its filter `^ *\d+ .*` with the first duration match is broad.
- **L2-4 (leaf-only).** The watch file `doc/implementation-watch/job-runtime.adoc` (declared in the Expected Surface) was not touched; `PM-WATCH-JOB-45` is not updated.

### Layer 3 — Correct

- **L3-1 (major, checked).** `Launcher.java:129-134`: the self-check reports `filesystem: enforced` on a write refusal plus its write control only. The core specification's check lists a read refusal (a fixture outside the read set) with its control and says a failed filesystem check sets `confinement: unavailable` for every job; the read pair needs no new mechanism, and the read-set denial is what protects `<PM_MCP_BASE>`. The report words the rest as "non-filesystem checks `not_applicable`", which hides that the filesystem pair is half done.
- **L3-2 (major, checked; likelihood hypothesis).** `Launcher.java:130` `outsideRefused = !kernel.attemptWrite(outside)`, and `NativeKernel.java:146-153` returns `false` on any `IOException`. Nothing establishes before confinement that the outside path is writable (a missing, read-only or full temp directory, a security module), so such a host reports `enforced` for a refusal nobody observed, which the plan's own rule forbids ("an unobserved refusal is never reported as enforced").
- **L3-3 (major, checked).** `HarnessIntegrationTableTest.java:38-47`: the `SPECIFICATION_ROWS` text block is a literal copy; the class comment says "a review of the specification checks that the literals below still match". The same PR edited the specification table (`01-harness-detection.adoc`, `reaches` gained `"serve"`, the version patterns loosened). The guard passes whether or not the document drifts again; the lane reports the test as met.
- **L3-4 (minor, checked).** `operator.en.properties:1044,1051` (`operator.catalogue.show.member`, `operator.catalogue.finding`) start with literal spaces after `=`, which `Properties.load` strips; the German keys use `\u0020\u0020` (`operator.de.properties:1044,1051`) and the existing English keys use `\u0020`. The English output loses the indent the German keeps.
- **L3-5 (minor, checked).** `CatalogueCommand.java:261` sends `"confirmed": true` on every `set`, so the host-deciding check the mock enforces never fires from the CLI; it is a client-side prompt only, and `--yes` skips the display `PM-WATCH-CLI-33` requires. The sentence in `01-commands.adoc` ("only on display and interactive confirmation (or `--yes`)") is false for the `--yes` path (leaf-only).
- **L3-6 (minor, checked).** `RelayMode.java:18` still carries `boolean job`, always true and never read, so the `!job` branch of `ServeCommand` is dead (leaf-only on the branch); `HarnessDiscovery.isSupported` and `SUPPORTED_CLIENTS` are test-only (leaf-only).
- **L3-7 (minor, leaf-only).** `ProfileDocumentReader.java:209-218` `merge()` lets a verified machine profile of a shipped harness replace the shipped version probe and pattern and take the machine file's `precedence`, where `PM-WATCH-CLIENT-24` says only signals are added; the "accepted" control of `OperatorGateTest.MachineProfileSet` builds a context with no `PM_MCP_BASE` and may read the developer's real profile directory (hypothesis).
- **L3-8 (minor, checked for the constants, leaf-only for the schema).** `Launcher.java:252` writes `seccomp: unavailable`, `egress: unenforced`, `git_metadata: unenforced` on every launch; `egress` and `git_metadata` are specified for some job kinds only, and `unavailable` is the schema's value for "the platform offers none", not "the launcher installed none". The self-check uses `not_applicable` for "mechanism not built" and for "could not run" alike, and core reads it as no consequence.
- **L3-9 (minor, leaf-only).** The mock holds the config-check findings twice in different order (`MockConfigRoutes` and `fully-onboarded.json`); its file `team/marshall.yaml` is not a `.marshall/config` path; the catalogue data is hard-coded in `MockCatalogueRoutes.scenario()`; `config check --json` error rendering is deferred (the lane's residue).
- **L3-10 (minor, leaf-only).** CLAUDE.md says an empty `GRAALVM_HOME` or `JAVA_HOME` fails the native job; only `NativeOperatorHealthIT` enforces it. The README marks `harness-names-in-code` and `relay-session-mode-removal` `done` while the lane lists round-3 residue.
- **L3-11 (major, cross-repository, from the lane's own finding 001).** The relay now serves `serve --job` only, so the end-to-end tests of `plan-marshall-mcp` that start it with `serve --client` fail against any relay built from `097c9a9c`. G11 recorded "lands with or before #898"; no pull request was opened there and #898 merged. A request to the owner is the only route (Open Defects G11).

## Cross-cutting checks

- `serve --client`, `session(`, `PM-MCP-Workspace`, `HostDetection.NEUTRAL`: at `097c9a9c` `git grep` in `pm-relay` finds the flag only in the two refusal tests (`PmMcpTest:99-101`, `PmMcpProcessIT:211-213`); the leaf's wider grep over the other modules and the documentation found nothing else (checked for `pm-relay`, leaf-only for the rest).
- The candidate wire contracts of `config check` and the catalogue acts agree between the CLI and the mock (leaf-only); neither is in the core specification the leaf could read, so both stay candidates until the daemon owner answers (Open Defects G11).

## Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Review state | conforms | 24 of 24 CodeRabbit threads resolved (re-counted through GraphQL 2026-12-20); one qualifying review at `330dbf7e`; `merge_allowed` was true at merge. Sourcery refused for size. |
| Zero Sonar findings | lane value only | `sonar_open_new_issues=0`, quality gate `ok` at `c90863ca`, new coverage 83.1%, duplication 0.3%; not re-read (the SonarQube connector is down). |
| Test-first where the Done-when says so | reported, not met for D1 to D5 | only D6's fail-first runs were captured; the leaf found the base absent for every clause (missing evidence). |
| Shell file operations | the lane reports breaks | read-class `grep`, `sed`, `cat`, `ls`, `find` and write-class `cp`, redirects and temporary debug edits (reverted before commit); no credential file read. |
| Main checkout | repaired on the operator's free-text word | `switch-and-pull` refused on a divergent main; the lane ran `git reset --hard origin/main` at the operator's instruction; the primary checkout is on `main` at `097c9a9c`, clean. |

## Metrics and Anomalies

- 1 of 6 deliverables reported met; this record reads D3, D5 and D6 met, D4 met against the mock with two minors, D1 and D2 partly met. 6536 tests in the final head's full verify (reported, not re-read); the e2e run passed 335 with 75 skipped; eight Linux-only `PmExecIT` cases were skipped on the macOS host (ABI unknown). Two native-job and build flakes (a time-of-day transcript flake fixed at `241a6141`, `StartScriptTest.backgroundRunWritesPidFile`) were recorded by the lane. Three routed-build bound expiries. `total_tokens` unknown, model `deepseek-v4.1-flash/high`.

## Routing and Merge Behaviour

One PR through the merge queue. `cleanup_owed=false`; the lane worktree and the branches are gone. No other repository was touched.

## Reconciliation Actions

- Queue row PLAN-30: `running` to `shipped`; `pr` `898`; `landing` `landings/PLAN-30.md`; `plan_marshall_plan_id` `rb-30-shared-non-ui-code-follow-ups`.
- Inbox message `rb-30-shared-non-ui-code-follow-ups-004` archived.
- Plan profile `default`: no blocker; four majors (L3-1, L3-2, L3-3, L3-11), reported to the operator in the turn that recorded them; they become a spec only on the operator's word. Every minor stays in this record.
- Parallelization: PLAN-22 and PLAN-23 (running) append to the operator packs PLAN-30 changed; they must rebase onto `097c9a9c` (reported, nothing to record in the queue).
- Handle-open item 5 (web catalogue settings): the trigger "PLAN-30 D4 has landed" is met; the second trigger, the daemon owner's answer to the candidate wire contract, is not. The deferral stands.

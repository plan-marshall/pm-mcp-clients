# Landing Analysis: PLAN-247 — the open Sonar code smells of the repository closed by code changes

epic: ui-improvements
workstream: WS-01
pr: #774 (merge commit `59ff0449099f017ac5401e8bbb88bc3a0d6d4f09`, merged 2026-12-08T19:05:38Z, 91 files, +878 −281, label `skip-bot-review`; parent `bb87b4e0` = the ledger land #776)

> Landing record for one shipped plan. Runbook lane (sender `rb-247-sonar-open-code-smells`, message `-001.md`, created 2026-12-08T19:13:31Z, drained in the round "analyze landed" of 2026-12-08). Verified against the PR through `gh pr view`, the review gate through `runbook_lane review-gate` (`merge_allowed: true`, `all_handled`, 0 threads), `gh run list` on `main` (Maven Build green at `0ccce1ba`), the Sonar gate and measures of `main`, the public SonarCloud issue API for the open set, and the merged tree through `git show 59ff0449:` against the parent. One read-only leaf read the whole diff against the spec (the only independent review of the 91 files: no bot reviewed the PR, by the operator's waiver). The lane's logs, mutation-run logs and build logs were not opened.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 `pm-api` (84 keys) | met by the leaf's reading; **two keys of the plan's population stay open** (L1-1) | 59 production files changed plus `NullableContractTest`; every site is an annotation, a named constant or a default applied before the constructor; no suppression added |
| D2 `pm-mock-runtime` (31 keys) | met; no scenario file in the diff | `git diff --stat` lists no `scenarios/` file; `StartRegistry.java:391` stays open (L1-1) |
| D3 `pm-operator` (8 keys) and the four S2583 suppressions | met | the class-level `@SuppressWarnings("java:S2583")` is gone from `StatusCommand`, `PlanCommand`, `StartRenderer`, `ProjectWorkLevel`; the null flow is explicit (`@Nullable` locals); no behaviour change |
| D4 `pm-web-app` | met vacuously | no web file in the diff; the lane read no web key in the open set |
| Constraints | met | `git grep` for `SuppressWarnings("java:` and `NOSONAR`: 25 files at the parent, 21 at the merge, the four removed are exactly those above, none gained; `sonar-project.properties` and every POM unchanged; one file outside the four modules, `pm-exec/.../NativeKernel.java` (Javadoc only, named by the lane); no scenario, doc or ledger file |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (59 tool uses) over the whole diff; the orchestrator read the open Sonar set of `main` itself.
- **Verdict:** layers 1 and 3 sound by the leaf's reading. Layer 2: **no blocker, no major**; **one false claim of substance, found by the orchestrator** (L1-1: the closure is 122 of 124 keys, not the 123 the lane states); five minors kept here. CI of the PR green on every pushed head; Maven Build on `main` at `0ccce1ba` green; Sonar gate of `main` `OK`.

### Layer 1 — Specified

- **L1-1 (false claim, closure shortfall; read by the orchestrator against the public SonarCloud issue API, confidence 90):** the lane says the plan closes 123 of 124 keys and that `main`'s `violations` should read exactly 1 (the `pm-exec` `java:S112`). `violations` of `main` reads **3** after the merge (124 on 2026-12-08 before it): the `pm-exec` `NativeKernel.java:235` `java:S112` (deliberate, recorded in the interface's Javadoc), and two `java:S4449` keys the plan's own population contained: `StartRegistry.java:391` (`new RecipeRef(…)`, a nullable `JsonTree.string(map, KEY_DESCRIPTION)` and `KEY_ORIGIN` passed to a non-null parameter) and `HarnessEnrolmentResource.java:184` (`new HarnessEnrolmentResource(client, executablePath, version, digest, status)`, last updated by the analysis of 2026-12-06). Both files are in the diff. The spec's Done-when "every open key closed by a code change" is therefore not met for two keys; the lane's 500-row `sonar_rest search` list (line-0 rows, resolved issues included) could not show it. The operator's goal ("fix all sonar issues") needs a last small change for these two (and a decision for the third). Owner: none yet; a decision for the operator (see Residue).
- **L1-2 (info):** the Standing Constraint "keep the exception type for the inputs it threw on" is broken by one disclosed change (L2-1).

### Layer 2 — Implemented

- **L2-1 (minor, disclosed, confidence 90):** `HarnessEnrolmentResource` throws `NullPointerException` instead of `IllegalArgumentException` for a null `client`, `version` or `sha256Digest`; `requireAbsolutePath` still throws IAE for a null path, so the record is mixed. The only production catch (`fromMap`) already caught both, the callers pass non-null values.
- **L2-2 (minor):** the `GET /api/v1/system` no-fixture fallback of the mock prints `mbp-oliver.local:<lanListenerPort>` instead of the literal `192.168.1.20:7421`; the lane names the host but not the dynamic port. Nothing in tests, scenarios or e2e reads the old value (read, not run). A machine-specific host name now appears in a mock answer.
- **L2-3 (minor):** `Display.javaLocale` no longer tolerates a null locale (a `@NullMarked` contract violation only; callers pass non-null).
- **L2-4 (minor):** `ProjectOpenEntry.fromJson` pre-default is a no-op duplicate of the constructor and untested; the same pattern (about 35 default-before-constructor sites in `pm-api`) only adds code paths to keep in sync. The leaf compared every default to its constructor: equal.
- **L2-5 (minor):** the lane's correction: `RuntimeLifecycleState.fromValue` has no behaviour change (the lane's mutation target was STOPPED only in its test run).
- Not shown by reading: every unit test and the integration tests, the mutation runs, `-Pcoverage`.

### Layer 3 — Correct

- The three removed S2589 guards were dead (`Display.javaLocale`, a `currentDigest != null` in the mock engine, a `row.title() != null` in `planRowSummary`); the S3776 refactors (`HoldRecord.readActs`, `ScenarioLoader.parseLink`) are the old loops moved verbatim; `LoadRefusal`'s `ErrorTexts.title` call is the same result; no guard a caller relies on was removed.
- The new tests are characterisation tests: all of `NullableContractTest`, `ProjectOpenEntryNullKindTest`, `ScenarioNullContractTest` and the two new command tests pass on the parent, by design of a no-behaviour-change plan; the lane's mutation runs are the evidence they can fail (plausible by reading). Not a defect.
- `main`: Maven Build green at `0ccce1ba`; Sonar gate `OK` (new coverage 89.5 %, duplication 0.1 %); project measures bugs 0, vulnerabilities 0, code smells 3, coverage 89.8 %.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| ZERO Sonar on new code | conforms | `sonar_open_new_issues=0` (the lane); gate of `main` `OK` |
| no suppression for a code smell | conforms | none added, four removed |
| merge rule (one CodeRabbit review) | waived by the operator's word (`skip-bot-review`), the review gate honoured it | `review-gate`: `merge_allowed: true`, `all_handled`, 0 threads; no CodeRabbit review on record |
| tests fail on the old code | n/a by design | characterisation tests (L3) |
| persona and domain skills loaded | conforms | persona and skills named per deliverable |

## Metrics and Anomalies

- Lane: harness `opencode`, model `deepseek-v4.1-flash/high`, effort high, executor 0.1.2248 (match), `total_tokens` and `plugin_version` unknown; `deliverables_done` 4 of 4.
- Self-review: two rounds, final state `clear`; round 1 four minors (one fixed with two new tests). First head had nine new-code Sonar findings of its own, fixed in `8669c3b9`.
- Lane notes: one shell `sleep 90` and a `git diff --stat` poll, a Maven `module-tests` bound expiry (900 s, after 374 s queueing), an npm quality launch fault (`log_file_failed`, re-run in process), the lane read public repository sources and the public SonarCloud API (public data).
- The review gate honoured `skip-bot-review`: `merge_allowed: true` with no CodeRabbit review on record. The open question of the spec ("whether the gate honours the label") is answered by this run.

## Residue (carried)

- **For the operator (L1-1):** two `java:S4449` keys the plan's population contained stay open (`StartRegistry.java:391`, `HarnessEnrolmentResource.java:184`), and the third open key is the deliberate `pm-exec` `java:S112`. A small plan closes the two; whether to close the third (narrowing `Downcall.call() throws Throwable` changes what callers must catch) is the operator's call.
- Minors L2-1 to L2-5 stay in this record (rule R22).

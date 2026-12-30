# Landing Analysis: PLAN-18 — The native binary runs again, and CI proves it

epic: ui-improvements-2
workstream: WS-04
pr: #869 (merge commit `d213e36ac30dd6af7a90bb2b89cbf3a398b92348`, merged 2026-12-16T11:53:21Z, 10 files, +1334 −24, 23 commits)

> Landing record for one shipped plan, analysed 2026-12-16 from the lane's inbox message
> `rb-18-native-binary-runs-again-001` (a lead, corroborated below against git, the PR and the merged tree).
> The message's `landing-check` read `complete: false` (missing `total_tokens`, `plugin_version`, both `unknown`: the
> harness measured neither); folded into the existing harness-gap defect (Open Defects F, OD 1) as a recurrence,
> no second defect (see Metrics).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — CI builds and runs the native image | shipped-as-specified | NEW `.github/workflows/native-image.yml` (the existing six workflows are untouched): `./mvnw verify -Pnative,integration-tests -Dpm.it.native.required=true` (line 72), GraalVM 25 through `graalvm/setup-graalvm` and `actions/checkout`, both pinned by a 40-hex SHA with a version comment (lines 36, 41), triggers `pull_request` with a path filter, `merge_group` (line 24), `push` to `main`; `permissions` read-only, `timeout-minutes: 60`. Skip-becomes-failure sits in `BinaryUnderTest.locate` (lines 42-45), `PmExecIT.launcher`, `NativeTranscriptIT`, `NativeMeasurementsIT`, and is inert without the property. The job is advisory, not a required check (the operator decides later). |
| D2 — A failing native check | shipped-as-specified | `NativeOperatorHealthIT.helpExitsZero` / `statusExitsZero` run the built `pm-operator` against the `RUNNING_WORK` mock; they assert exit 0, usage text and empty stderr, so the `Could not inject spec` crash fails them. The red CI run is a lane claim (see below). |
| D3 — The bundle fixed | shipped-as-specified | `EpicCommand.CatalogueBundle` (lines 688-710) extends plain `ResourceBundle` with `handleGetObject` / `getKeys`; no registration added (the spec's first form). Re-read: same keys filtered by `hasKey`, same values via `format`, `containsKey` through the default key set; only `getKeys` order is now unspecified (`Map.copyOf`), which picocli does not use. |
| D4 — A guard against the next bundle | shipped-as-specified | `NativeResourceBundleGuardTest.bundlesPassedToPicocliAreNativeSafe`: a 1053-line source parser in a test class, scanning reactor-derived native module roots for `.resourceBundle(` / `.setResourceBundle(` arguments. It can fail (against the base `EpicCommand` the direct `new CatalogueBundle` call resolves to an unregistered list bundle). One `@Test`, no negative-control fixture. |

## Three-Layer Analysis

Read on three layers by one read-only leaf (`execution-context-level-3`, resolved on `orchestrator.analyze`), by reading, no build, no test run, no write; the orchestrator re-read the points recorded below as `re-read`. What only a run or CI log shows is `not shown by reading`.

- **Dispatch:** one read-only leaf per landing — reason: reading the merged guard parser (1053 lines), the workflow and the ITs is the depth the dispatch rule exists for, and the landing's context must not be shared with the epic's other landings.
- **Verdict:** layer 1 findings (2 minor); layer 2 findings (6 minor); layer 3 findings (no blocker, no major; 9 minor, several latent) —
  every layer carried a minor; nothing at major or above.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 | D1 expects `PmMcpProcessIT` and `PmExecIT` to go red with the binary broken; TE-01's mechanism (`bindSpec` → `CatalogueBundle`) exists only in `pm-operator`, so they cannot go red from it (the lane's own record: they passed) | checked | refutes | spec line 36 |
| L1-2 | D1's skip-to-fail property and D2's env-var gate (`GRAALVM_HOME`/`JAVA_HOME`, spec line 41) are never reconciled; the gap is built as `NativeOperatorHealthIT.java:57-58` | checked | refutes | spec 36-41 |
| L1-3 | Premises hold at the base `a703db25`: exactly six workflows, no native/graal text under `.github`; the `BinaryUnderTest` / `PmExecIT` JVM fallbacks; `CatalogueBundle extends ListResourceBundle`; reusable workflow has no GraalVM input | checked | confirms | spec 83 and base files |
| L1-4 | D4 relies on "registering a bundle makes it safe", unproven by reading (D3 took the no-registration form) | not_shown_by_reading | none | spec 51 |

**Layer 1 verdict:** findings — 2 (minor); 1 not shown by reading. The two minors name the spec; no staged spec in this epic names the same claim, so no corpus verdict is persisted (the claim belongs to a spec already shipped and archived).

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `native-image.yml`; `BinaryUnderTest.java:42-45` | none for the skip-to-fail branch itself (it runs only when the binary is absent, which no CI run exercised) | — | checked (no test of the new branch) |
| D2 | `NativeOperatorHealthIT.java:57-114` | yes: exit 0 + usage + empty stderr | — | checked |
| D3 | `EpicCommand.java:688-710` | indirect only: `EpicCommandTest` `containsKey` over the spec; no direct test of `handleGetObject` / `getKeys` | — | checked |
| D4 | `NativeResourceBundleGuardTest.java` | yes against the base source; no negative-control fixture for the forwarding, alias, qualified-type or registration branches | — | checked |

- `NativeMeasurementsIT.java:72` (the `SGR` pattern and the prompt assertion's use of it) is touched with no deliverable behind it: the lane names it only as a self-review "unexplained SGR normalization (low)". re-read.
- The squash commit's PR body states 16 threads and head `a7fcbc9e`; the lane reports 21 threads and merge head `ebcf2956`. The body was stale at merge. re-read (`git show -s d213e36a`, line 108).
- Every other touched file maps to a deliverable; `PmOperatorProcessIT` and `PmMcpProcessIT` changed by Javadoc only.
- CI run ids, the red-then-green history, 6179 tests and the log quote are lane claims: not shown by reading.

**Layer 2 verdict:** findings — 6 (minor); CI-evidence claims not shown by reading.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `NativeOperatorHealthIT.java:57-58` vs `:69-72` | `-Dpm.it.native.required=true` with `GRAALVM_HOME` or `JAVA_HOME` empty | the class-level `@EnabledIfEnvironmentVariable` disables the class before `setUp` can `fail()`: the TE-01 crash detector is silently absent from the job. `graalvm/setup-graalvm` sets both today, so the loss is latent. re-read | minor |
| L3-2 | `BinaryUnderTest.java:42-48` | binary present and `-Dpm.it.jvm=true` | `locate` returns the JVM command; every IT using it passes on the JVM while the job claims native. re-read | minor |
| L3-3 | `ChatDialogueIT`, `ConsoleNoticeIT`, `SummaryLineIT`, `TuiCapabilityIT`, `PmExecIT` | `/usr/bin/script` or Landlock assumption not met; `@EnabledOnOs` | environment skips survive the property and shrink the job's coverage without a failure (present on `ubuntu-latest` today) | info |
| L3-4 | `native-image.yml` (whole file) | every push to a PR | no `concurrency` group (grep: none), so each push starts a full ~8 min native build over the previous one; no upload of failsafe reports or `native-measurements.txt`, so a red native IT is diagnosable from the log only. re-read | minor |
| L3-5 | `NativeResourceBundleGuardTest.java:718-726` | a registration written as `resources[].bundle` in `reachability-metadata.json` (the form this repository's native config uses) | the guard recognises only the legacy `bundles[].name` spelling and fails closed on a legitimate fix | minor |
| L3-6 | same, `:51-52` | a forwarding helper with a parameter annotation that carries an argument | its forwarding is never learned; calls through it are not analysed (fail-open, latent) | minor |
| L3-7 | same, `:449-515` | same-named `ResourceBundle` variable in another method; base-typed for-each variable | declaration found by first file-wide match, not the enclosing method; shadowing or an unassigned base-typed variable resolves as safe | minor |
| L3-8 | same, `:541-564` | a factory with one safe `return new …` and one `return legacy(locale)` | `sawReturn` stays true and the factory passes | minor |
| L3-9 | same, `:82` and `:361-377` | a module's native profile text changes shape | only `checked > 0` is asserted; no assertion that `pm-operator`, `pm-relay`, `pm-exec` are all scanned or that `PmOperator` lines 288, 307, 418 were reached; unbalanced calls are skipped silently | minor |
| L3-10 | `CLAUDE.md` Build section | — | `pm.it.native.required` and the new job are documented only in Javadoc and the workflow header | info |

**Layer 3 not shown by reading:** that the native binary exits 0 after the `CatalogueBundle` change (shown only by the lane's CI runs); `failOnWarning` compile cleanliness; the SGR pattern's behaviour under other CSI sequences and the 3 s `PROMPT_WINDOW_SECONDS` on a shared runner; whether `MessageCatalogue.format` can return null (no regression either way: `ListResourceBundle` failed on a null as well).

**Layer 3 verdict:** findings — 8 minor, 2 info; no blocker, no major. Not a layer-3 defect that stops anything: the three silent-skip holes (L3-1, L3-2, L3-3) are the ones the operator should see, because the job's purpose is to refuse a native crash silently passing.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md § Dependencies | never add a dependency or a plugin without asking | conforms | no `pom.xml` among the 10 files |
| CLAUDE.md § Publishing | no deployment target | conforms | no deploy or publish step; permissions `contents: read`, `packages: read` |
| CLAUDE.md (workflows) | pinned by full SHA with a version comment | conforms | `native-image.yml:36,41` (the SHA-to-tag mapping is not shown by reading) |
| CLAUDE.md § Code Standards | never catch or throw generic `Exception` in production code | conforms | production diff is `EpicCommand` only, no catch or throw |
| CLAUDE.md § Code Standards | JUnit 5 only, `@DisplayName`, no Mockito / Hamcrest | conforms | new and changed tests |
| CLAUDE.md § Code Standards | input data from `Generators`, `@EnableGeneratorController` | deviates | `NativeOperatorHealthIT.java:123-128` hand-writes the process environment (USER, HOSTNAME, LANG, TERM, PATH); mirrors the pre-existing `NativeTranscriptIT` pattern |
| CLAUDE.md § Build | native ITs gated on `GRAALVM_HOME` and `JAVA_HOME`; local verify unchanged | conforms | with the silent-skip caveat of L3-1 |
| CLAUDE.md § Git | commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>` | conforms | squash commit carries `Co-authored-by: plan-marshall <noreply@cuioss.de>` |
| CLAUDE.md § Code Standards | compiler `failOnWarning` | not_shown_by_reading | needs a build; CI reported green |

## Minors kept here (no deliverable)

Every finding above is a minor or an info, so by the `default` profile (Handling leftovers: minors and infos stay in the landing record) none becomes a deliverable by itself: L1-1, L1-2, L2 (no test of the skip-to-fail branch; no direct `CatalogueBundle` test; no negative-control fixture; the unexplained `NativeMeasurementsIT.java:72` SGR edit; the stale PR body), L3-1 to L3-10. They are collected in one Watch in `epic.md` (see Follow-Ups) so a later plan on the native job or the guard can take them in one place.

## Metrics and Anomalies

- Tokens: `unknown` — the harness (`opencode`, model `deepseek-v4.1-flash/high`, effort `high`) measured none; recorded as unobserved, not as zero.
- Plugin version: `unknown`; executor `0.1.2266`.
- Duration: not recorded in the message (wall clock from the progress file not read).
- Anomalies: three routed `verify` attempts hit the daemon's 503 s supervisory bound under host CPU contention (at `26f38ac9`, `0dfe5a08`, `a7fcbc9e`) and were completed by split runs; one mistyped `execute-tool.py` command; the lane used one shell pipeline and `cp`/`rm` for the base-sha worktree copy (its own rule-check lists them); three round-2 self-review dispatches failed with `sessionID not found` and were repeated; Sourcery refused on quota.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed four heads (08:05, 09:11, 10:14, 11:31 on 2026-12-16; the last on merge head `ebcf2956`); the lane reports 21 inline threads, all replied and resolved, five latent parser-edge ones answered with reasons. Sourcery refused on quota (optional). **Re-read at 2026-12-16 after the merge:** `runbook_lane review-gate --pr-number 869 --required-reviewer coderabbit` → `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`; this agrees with the landing's 0 / 0 / 0 (`review_body_findings_handled` is `0` of `0`, nothing to re-verify). The merged PR body's "16 threads" is the one stale figure (L2).
- CI/merge: all checks green at the merge head by the lane's report; PR #869 read `MERGED` at `d213e36a` through the CI abstraction; merge through the queue; no rebase conflict reported; branch deleted locally and remotely, `cleanup_owed=false`. The native-image job is advisory, not required.
- Sonar: the landing's `sonar_open_new_issues=0` with `step.sonar-roundtrip.open_issue_rules=none`. Read after the merge: `sonar_rest gate-status --pr 869` → `OK`, six conditions OK (new coverage 91.7, duplication 0.0); the SonarCloud bot's latest PR comment reads "0 New issues" (statuses OPEN, CONFIRMED); `sonar read_open_issues` is `undecidable` (`head_revision_unavailable`, the branch is deleted) and `sonar_rest search` lists seven issues of all statuses in `NativeResourceBundleGuardTest` with no status column, so those seven are not read as open (the bot's 0 is the measurement). Zero open new-code issues, by the bot comment.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-18 --status shipped`
- [x] row `pr` stamped — `orchestrator queue --set-row PLAN-18 --field pr --value 869`
- [x] row `landing` stamped — `orchestrator queue --set-row PLAN-18 --field landing --value landings/PLAN-18.md`
- [x] row `plan_marshall_plan_id` stamped — `18-native-binary-runs-again` (the lane name the sender `rb-18-native-binary-runs-again` carries)
- [x] epic.md narrative reconciled: Queue annotations (PLAN-18 shipped; the edges declared on it satisfied), Open Defects A (the CI job entry), one new Watch for the PLAN-18 residue
- [x] landing message consumed (`inbox archive`), then the pair moved (`archive-plan`)
- [x] resume anchor updated; `queue-view.md` regenerated

## Follow-Ups

Routed under the `default` plan profile (`standards/plan-profiles/default.md`, Handling leftovers): no follow-up becomes a spec without the operator's word, and minors stay in the record.

- The three silent-skip holes (L3-1, L3-2, L3-3) and the missing `concurrency` group and report upload (L3-4): recorded as ONE Watch in `epic.md`; reported to the operator in this turn. A natural home is a staged terminal plan on the native job or tests (PLAN-27 touches tests, captures and traceability); not folded, awaiting the operator's word.
- The guard's latent fail-open and fail-closed gaps (L3-5 to L3-9): the same Watch.
- The stale squash-commit PR body (16 threads against 21), the unexplained SGR edit and the `Generators` deviation: kept here, no action.
- The `CLAUDE.md` Build section does not name the new job or `pm.it.native.required` (L3-10): kept here; a documentation change for whichever plan next touches `CLAUDE.md`.

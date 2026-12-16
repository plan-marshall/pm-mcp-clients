envelope_version=1
sender_type=plan
sender_id=rb-18-native-binary-runs-again
epic=ui-improvements-2
kind=landing
created=2026-12-16T11:55:32Z

```landing-facts
schema=landing-facts/1
plan_id=rb-18-native-binary-runs-again
epic=ui-improvements-2
pr=#869
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-18 landing report — The native binary runs again, and CI proves it

## Deliverables

All four deliverables are fully met; each Done-when is graded as written. The PR body's **Test evidence** section carries the same per-Done-when lines (the place a later reader checks after the branch is gone).

- **D1 — CI builds and runs the native image: met.** `.github/workflows/native-image.yml` is a NEW workflow (`integration-tests.yml` untouched), runs `./mvnw verify -Pnative,integration-tests -Dpm.it.native.required=true` with GraalVM 25, builds/runs all three native binaries (`pm-operator`, `pm-mcp` from `pm-relay`, `pm-exec`), uses own steps because `reusable-maven-integration-tests.yml@62f33838` has no GraalVM setup input (documented exception), every action pinned by full SHA + version comment (`actions/checkout` v7.0.1, `graalvm/setup-graalvm` v1.6.11), triggers `pull_request` with path filter (five modules, `.mvn/**`, `mvnw`, `pom.xml`, workflow file), `merge_group`, `push` to `main`; not a required check yet (operator decides later). Skip-becomes-failure is `-Dpm.it.native.required=true` in `BinaryUnderTest.locate`, `PmExecIT.launcher`, `NativeTranscriptIT`, `NativeMeasurementsIT`; local `verify` unchanged without the property. Test name: `native-image` workflow + existing native ITs. Order: `test-first`; failing run commit `6130efab`, CI run 49747580840 (https://github.com/plan-marshall/pm-mcp-clients/actions/runs/49747580840), output: `picocli.CommandLine$InitializationException: Could not inject spec` / `UnsupportedFeatureError ... de.planmarshall.operator.EpicCommand$CatalogueBundle`; expected red ITs: `PmOperatorProcessIT`, `NativeTranscriptIT` (5 tests), `NativeMeasurementsIT`, dialogue ITs (`AcceptEditDialogueIT`, `AnswerDialogueIT`, `CancelDialogueIT`, `ChatDialogueIT`, `ChatKnowsIT`, `CleanupDialogueIT`, `ConsoleNoticeIT`, `DecisionChatIT`, `DirectDialogueInterruptIT`, `FindIT`, `InterruptDialogueIT`, `NeedsIT`, `OnboardingDialogueIT`, `PauseDialogueIT`, `PlanChatIT`, `ProjectSetupDialogueIT`, `RuntimeStopDialogueIT`, `SummaryLineIT`, `TuiCapabilityIT`, `ViewDialogueInterruptIT`); `pm-exec` and `pm-relay` native ITs passed. First green: `f88fc2e0` CI run 49751874561; final merge head `ebcf2956` CI run 49784965065 native-image success. Commits: `986cf583`, `6130efab`, `64ffbd17`, `ac801c85`, `76239738`, `90913867`, `183bae44`, `3cd05730`. Artifact: `.plan/temp/rb-18-native-binary-runs-again/d1-ci-run-49747580840.md`.
- **D2 — A failing native check: met.** New class `NativeOperatorHealthIT` runs built `pm-operator` with `--help` and `status` against `RUNNING_WORK` mock runtime, gated locally on `GRAALVM_HOME`/`JAVA_HOME`. Test names: `NativeOperatorHealthIT.helpExitsZero`, `NativeOperatorHealthIT.statusExitsZero`. Order: `test-first`; failing run commit `99318b77`, CI run 49748150426 (https://github.com/plan-marshall/pm-mcp-clients/actions/runs/49748150426), output: `picocli.CommandLine$InitializationException: Could not inject spec`; passed at `f88fc2e0` CI run 49751874561 and merge head `ebcf2956` CI run 49784965065. Commits: `99318b77`, `41d6b4de`, `392ea240`.
- **D3 — The bundle fixed: met.** `EpicCommand.CatalogueBundle` now extends plain `ResourceBundle` (map-backed `handleGetObject`/`getKeys`) instead of `ListResourceBundle`; first form chosen, no bundle registration added. Native IT of D2 passes; JVM tests of `EpicCommand`/`next` pass unchanged; `MessageCatalogue.resourceBundle` (plain anonymous `ResourceBundle`) works in native image via the same `--help` path. Test names: `NativeOperatorHealthIT.helpExitsZero`/`statusExitsZero` + unchanged JVM `EpicCommandTest`/`MachineReadableOptionTextTest`. Order: `test-first`; failing run commit `99318b77`, CI run 49748150426; passed at `f88fc2e0` CI run 49751874561 and merge head `ebcf2956`. Commit: `fcbd0e9c`.
- **D4 — A guard against the next bundle: met.** `NativeResourceBundleGuardTest` scans reactor-derived native module sources, resolves direct calls, forwarding helpers (incl. aliases/throws), variable initialisers/reassignments, qualified/nested types and `MessageCatalogue.resourceBundle`; checks per-module registrations plus shared `pm-api` native-image resources; fails closed on unresolved types/cycles; covers `EpicCommand` and `PmOperator` lines 288, 307, 417-418. Test name: `NativeResourceBundleGuardTest.bundlesPassedToPicocliAreNativeSafe`. Order: `test-first`; failing run on detached base `faa730cd`, local `module-tests` scoped run log `.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-16-105852.log` line 224: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java:644 passes unregistered ListResourceBundle subclass de.planmarshall.operator.EpicCommand$CatalogueBundle to picocli`; passed at `a7fcbc9e` local scoped guard test and CI Maven Build run 49776443631. Commits: `77bcc348`, `f88fc2e0`, `b6a3067e`, `28e031d8`, `3e1cdf83`, `72e67af1`, `26f38ac9`, `0dfe5a08`, `a7fcbc9e`.

Per-head local test runs (pushed heads): test-compile at `986cf583` + D2-D4 working tree (177 s); verify at `77bcc348` (355 s); quality-gate verify at `f88fc2e0` (301 s), `392ea240` (452 s), `a7fcbc9e` (441 s), merge head `ebcf2956` (405 s); test-compile and module-tests at `a7fcbc9e` (40 s, 205 s, 6179 tests measured). CI Maven Build verify green at `f88fc2e0`, `26f38ac9`, `0dfe5a08`, `a7fcbc9e`, and merge head `ebcf2956`.

### TE table (Standing Constraint: landing report carries a TE table)

| Finding | Severity | Record / test |
|---|---|---|
| TE-01 — native `pm-operator` exits 1 on every call (`Could not inject spec` / `CatalogueBundle`) | blocker | confirmed and fixed: `NativeOperatorHealthIT.helpExitsZero`/`statusExitsZero` fail at `99318b77` CI run 49748150426 with `Could not inject spec`, pass at `f88fc2e0` CI 49751874561 and merge head `ebcf2956`; fix `fcbd0e9c` |
| TE-02 — no CI job builds/runs native image; ITs skip without binary | major | confirmed and fixed: `.github/workflows/native-image.yml` with `-Dpm.it.native.required=true`; first red run 49747580840 at `6130efab` (pm-operator ITs red), green merge head run 49784965065 at `ebcf2956` |

## Personas and skills

- Setup / implementation: persona `plan-marshall:persona-implementer` for all four deliverables; D1 skills `pm-dev-java:manage-maven-profiles`; D2, D3, D4 skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc`. Self-review rounds: persona `plan-marshall:persona-code-reviewer` with adversarial-refute lenses (rounds 1 and 2 reported findings, round 3 clean).
- Domain skills: D1 `pm-dev-java:manage-maven-profiles`; D2-D4 `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc`. Skills added for surface drift: none.

## Hypotheses

- HYPOTHESIS: native binary exits 1 on every call (needs GraalVM run) — **confirmed**: CI run 49747580840 at `6130efab` produced `picocli.CommandLine$InitializationException: Could not inject spec` caused by `UnsupportedFeatureError: Resource bundle lookup must be loaded during native image generation: class de.planmarshall.operator.EpicCommand$CatalogueBundle` (repro at `EpicCommand.java:644` / base `:685-699`).
- HYPOTHESIS: a runner can run the native job (GraalVM 25 setup and native builds within limits) — **confirmed**: CI run 49747580840 built `pm-exec`, `pm-mcp`, and `pm-operator` native images on `ubuntu-latest` (Maven 8:23 min); final merge-head native-image run 49784965065 succeeded.
- HYPOTHESIS / Expected Surface: new `.github/workflows/native-image.yml` does not edit `integration-tests.yml` — **confirmed**: new file only; existing six workflows untouched.

## Findings

- Self-review round 1 (persona-code-reviewer): guard missed base-typed variable/helper forwarding bypasses (major), factory/registration substring checks (minor), unexplained SGR normalization (low), GRAALVM_HOME-only gate (low), conditional Javadocs false (low) — fixed in `b6a3067e`, `ac801c85`, `392ea240`.
- Self-review round 2: remaining low findings F1-F5 (assignment fail-open/cycle, transitive forwarding, anchored factory match, FQN registration and ambiguity, two pre-existing IT Javadocs) — fixed in `28e031d8`, `90913867`; guard hardening in `3e1cdf83`.
- Self-review round 3: clean, no findings, open items empty; later guard hardening from review comments in `72e67af1`, `26f38ac9`, `0dfe5a08`, `a7fcbc9e`.
- CodeRabbit inline findings (21 threads total: 7 in first review 99318b77, 9 in second review 0dfe5a08, 5 in merge-head review ebcf2956): all 21 replied and resolved. Fixed in commits `41d6b4de`, `76239738`, `9c09fc23`, `3e1cdf83`, `72e67af1`, `26f38ac9`, `0dfe5a08`, `a7fcbc9e` (incl. `.mvn/**`+`mvnw` paths, `packages: read`, derived native roots, per-module registrations, comment/profile filtering, alias/throws/generic/comparison parsing, cycle/assignment/factory resolution, qualified/nested types). The last 5 latent parser-edge findings (intermediate-helper aliases, call-site assignment scope, parenthesized/alternate factory returns, `resources[].bundle` metadata spelling, generic type-parameter `extends`) were triaged as latent hardening not present in current tree and answered with reasons (threads resolved; recorded in Residue).
- CodeRabbit review-body findings/architecture observations answered in PR comment https://github.com/plan-marshall/pm-mcp-clients/pull/869#issuecomment-7769443232 and fixed where applicable (`76239738`, `9c09fc23`, `72e67af1`, `0dfe5a08`, `3cd05730`, `a7fcbc9e`).
- Final `review-gate` at merge head `ebcf2956` with `--required-reviewer coderabbit`: `merge_allowed: true`, `all_handled`, unresolved threads 0, review_body_findings_total 0, handled 0.

## Reviewers

- **coderabbit (required)**: reviewed — qualifying review on record covering merge head `ebcf2956` (`final_review_risk_coverage` sourceCommitId/coveredCommitId `ebcf2956`, kind `reviewed`; earlier qualifying reviews covered `99318b77`, `90913867`, `0dfe5a08`, `a7fcbc9e`). `review_complete_after_handling=true`, so no re-trigger obligation after later heads; all findings from all reviews replied and threads resolved; body findings answered. Review history: automatic reviews at 08:05:06, 09:11:41, 10:14:21, 11:31:21 (merge head); quota notices were shown but qualifying reviews existed, quota policy not needed; final CI check CodeRabbit SUCCESS at merge head.
- **sourcery (optional)**: refused on quota — issue comment 2026-12-16T07:47:01Z: free monthly reviewed-lines quota exhausted; no review; not gating; no re-trigger wait needed for an optional reviewer whose quota refusal is known.

## Operator questions

none asked. No question-tool calls were made in this run; no free-text operator messages.

## Rule check

guard: none on this harness (unenforced). The run's own rule-check, not a guard-log count:

- Own actions/breaks: one shell pipeline `pgrep -fl ... | wc -l` (a pipe, contrary to the one-command/no-pipes shell rule); shell `cp`/`rm` used for the base-sha worktree test copy and owner-marker cleanup (base-tree recipe housekeeping); one mistyped command `python3 .plan/execute-tool.py ...` failed with "No such file" and had no effect; no shell `cat`/`ls`/`grep`/`find`/`head`/`sed`, no `git grep`, no redirects/heredocs, no inline Python, no direct build wrapper, no direct gh/glab; no `git stash`/`restore`/`checkout --`/`rebase`/force-push; `git worktree remove` used for base/plan cleanup (not `worktree-remove` verb). All routed builds were through the resolved `build` commands; details in Build server below.
- Sub-agents: self-review round 1 dispatched (general, persona-code-reviewer standard) and completed; three follow-up dispatches for round 2 were rejected with `sessionID not found: ses` (no work performed), then round 2 and round 3 succeeded; no killed sub-agents; no session restarts. Progress file is the run memory; every item was recorded after it completed.
- Spec read facts: `spec_source: ledger_worktree`; `spec_differ` absent. `executor-skew`: `match` (executor `0.1.2266`, lane `0.1.2266`).
- Guard log: harness has no guard (`guard: none`), so no guard-log line is claimed as enforcement.

## Build server

- Setup preflight (`build_server preflight --project-path worktree`): `ready` (registered true, version 1).
- Builds all ran with default `auto` routing and reported `mechanism: daemon_longpoll`; `in_process_fallback` count 0; fallback/degradation/launch-fault retries: none.
- Bound expiries (daemon supervisory bound 503 s) occurred on routed `verify` attempts at `26f38ac9`, `0dfe5a08`, and `a7fcbc9e` under host CPU contention from concurrent other-worktree builds; recorded and continued with the split/final runs: test-compile at `a7fcbc9e` 40 s, module-tests at `a7fcbc9e` 205 s (6179 tests measured), quality-gate verify at `a7fcbc9e` 441 s and at merge head `ebcf2956` 405 s, all `daemon_longpoll`. No `killed` jobs.
- No `runtime_stamp_reason`; `plugin_version` is `unknown`; `executor_version` 0.1.2266.

## Residue

- Latent hardening suggestions answered with reasons, not changed (no current source/metadata exercises them): transitive forwarding through an intermediate helper's local alias; call-site-scoped variable assignment resolution; parenthesized/alternate returns in `MessageCatalogue.resourceBundle`; GraalVM 25 reachability metadata `resources[].bundle` spelling; generic type-parameter `extends` clause parsing; `native-image.properties` Java line-continuation in bundle Args; filtering POM bundle options to effective native plugin arguments only.
- The native-image job is intentionally advisory and not a required check yet; the operator decides later. PR-trigger path coverage excludes `pm-web-app`/`pm-web-e2e` by this plan's specified filter; operator may widen before requiring it.
- The source guard runs in the Maven Build/unit-test lane (`verify`), not in the native-image job (which enables `integration-tests`); both lanes were green on the merge head.
- Sourcery optional review was refused on quota; no review obtained.
- Local GraalVM was not installed (`GRAALVM_HOME` unset), so native build/run evidence is from the CI native-image job, as the spec permits.
- No dangling base or plan worktrees remain (`cleanup_owed=false`); branch `fix/18-native-binary-runs-again` deleted locally and remotely; main checkout switched and pulled to merge commit `d213e36ac30dd6af7a90bb2b89cbf3a398b92348`.

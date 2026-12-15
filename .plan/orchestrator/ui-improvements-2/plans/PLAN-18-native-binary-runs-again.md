# PLAN-18: The native binary runs again, and CI proves it

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-1 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-001`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 4 deliverables, every one test-first.
>
> Fifth grill run (2026-12-15): the job builds and runs all three native binaries (`pm-operator`, `pm-relay`, `pm-exec`); "skip becomes failure" is the system property `-Dpm.it.native.required=true` (an IT that falls back to the JVM or skips when no native binary is built fails instead); the existing ITs go red at Deliverable 1 (recorded), the new failing check is a new IT; triggers `pull_request` (paths), `merge_group` and `push: main` (no path filter); not a required check yet; the guard of Deliverable 4 covers every bundle passed to picocli from any module.
>
> Sixth pass (2026-12-15): the TE table is tagged by deliverable: Deliverable 1 TE-02 (no CI job builds or runs the native image), Deliverable 2 TE-01 (the crash, proved by the failing IT; Deliverable 3 is its fix).

## Objective

**Findings (2):** TE-01 (blocker), TE-02 (major).

**What a person sees.** The native `pm-operator`, the form the product ships, exits 1 in 0.02 s on every call, `--help` and `status` included: picocli reports `Could not inject spec`, caused by `UnsupportedFeatureError: Resource bundle lookup must be loaded during native image generation: class de.planmarshall.operator.EpicCommand$CatalogueBundle` (`EpicCommand.java:644`; `NextCommand.bindSpec` hands picocli a `ListResourceBundle` subclass), since #426 (2026-11-13). No CI workflow passes `-Pnative`, and `NativeTranscriptIT` and `NativeMeasurementsIT` skip themselves when the binary is absent, so nothing saw it for a month.

**The agreed design.** Decision 10 (the operator, 2026-12-14): this cluster goes first and alone, ahead of every other cluster.

**What a reading shows and what it does not (the orchestrator's three-layer analysis of PR #847).** The mechanism is plausible by reading: `NextCommand.bindSpec` hands picocli a `ListResourceBundle` subclass (`EpicCommand.java:641-645`, `CatalogueBundle` at `:685-699`), `EpicCommand` is a static subcommand of `PmOperator`, so the tree and `bindSpec` run on every call; the `native` profile of `pm-operator/pom.xml` only has `-H:IncludeResources=messages/.*`; nothing under `.github` names `native` or `graal`. The exit 1 itself, the exception text and the "every call" are what the assessment's session observed on its own GraalVM CE 25 build (`build-native.log`, on the operator's machine): a reading cannot show them, which is why Deliverable 2 is a test that fails first.

## Deliverables

1. **CI builds and runs the native image**
   - What: CI builds and runs the native image. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built. This deliverable is built first inside the one pull request (its commit is the first), so the red run Deliverable 2 needs as its evidence exists before the fix.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:manage-maven-profiles
   - Done when: a NEW workflow file `.github/workflows/native-image.yml` (`integration-tests.yml` is not edited: all six existing workflows are plain callers of `cuioss/cuioss-organization` reusable workflows, pinned by SHA) runs `./mvnw verify -Pnative,integration-tests -Dpm.it.native.required=true` with GraalVM 25 and builds and runs all three native binaries (`pm-operator`, `pm-relay` as `pm-mcp`, `pm-exec`), not `pm-operator` alone. It is a plain caller of `reusable-maven-integration-tests.yml` if that reusable workflow, read at its pinned SHA, accepts a native profile and GraalVM setup inputs; otherwise it carries its own steps with every action pinned by full SHA plus a version comment (the `graalvm/setup-graalvm` action among them), and that is recorded in the landing report as a documented exception. The triggers are `pull_request` (with a path filter: `pm-operator`, `pm-relay`, `pm-exec`, `pm-api`, `pm-mock-runtime`, the parent or root POM, and the workflow file itself), `merge_group` (so a merge queue's checks report) and `push` to `main` (no path filter), as `integration-tests.yml` has them. The job is NOT a required check yet: the operator decides that later, after it has run green for a while; the landing report says so. "Skip becomes failure" is one named mechanism: the system property `-Dpm.it.native.required=true`. `BinaryUnderTest.locate` (`pm-api/src/test/java/de/planmarshall/api/testsupport/BinaryUnderTest.java:36-39`, which today falls back to the JVM when `target/<binary>` is not executable), `PmExecIT.launcher()` (`pm-exec/src/test/java/de/planmarshall/exec/PmExecIT.java:100-106`, the same fallback) and the two `Assumptions.assumeTrue(binary.nativeImage(), ...)` of `NativeTranscriptIT` and `NativeMeasurementsIT` fail instead when the property is `true` and no native binary is there; the property is set by the job only, so a local `verify` is unchanged. With the property set and the binary still broken, the existing ITs that run the native binary (`PmOperatorProcessIT`, `PmMcpProcessIT`, `PmExecIT`, the transcript ITs) go red at this deliverable: the lane records which, in the landing report, as the expected red of the first run; the job adds no deployment target and weakens no pin; the job is green on the final head, and its first run (red, with the binary still broken) is linked in the landing report (TE-02; evidence order: `test-first`).
2. **A failing native check**
   - What: A failing native check, committed second, before the fix. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a NEW native IT (a new class, not an edit of an existing one; the existing ITs are already red from Deliverable 1) that runs the built `pm-operator` binary with `--help` and `status` against the mock runtime fails at the head with the `Could not inject spec` exit (recorded in the landing report), with `-Pnative,integration-tests` and GraalVM 25. The failing run is read from the CI job of Deliverable 1 (already on the branch) on the commit that holds the check and not yet the fix (the job's run is linked in the landing report); locally the check runs only when `GRAALVM_HOME` is set (TE-01, the crash itself; Deliverable 3 fixes it and the same IT turns green; evidence order: `test-first`).
3. **The bundle fixed**
   - What: The bundle fixed, committed third. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: the descriptions reach picocli without a `ListResourceBundle` subclass looked up at run time (or the bundle is registered for the image; the lane does not stop at this either/or: it takes the first form, registers the bundle only if the first fails in the native image, and records the choice in the landing report, and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule)); the native IT of Deliverable 2 passes; the JVM tests of `EpicCommand` and `next` pass unchanged (evidence order: `test-first`).
4. **A guard against the next bundle**
   - What: A guard against the next bundle, committed last. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a test fails when any class under `pm-operator/src/main`, `pm-relay/src/main` or `pm-exec/src/main` passes a `ResourceBundle` subclass to picocli (`resourceBundle(...)`, `setResourceBundle(...)`) that the native configuration does not register. The guard covers every bundle passed to picocli from any module, `MessageCatalogue.resourceBundle` at `PmOperator.java:288`, `:307` and `:417-418` (`applyResourceBundle`) included, not `EpicCommand` alone. The landing report records whether the `MessageCatalogue` bundle works in the native image (the native IT of Deliverable 2 reaches it through `--help`) (evidence order: `test-first`).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **The landing report carries a TE table.** One row per finding of this plan (TE-01, TE-02): the finding with its test name, or its `no longer holds` record. A finding with neither blocks the merge.
- **Reported, not decided: the lane does not stop.** An item that is only reported or leaves an either/or to the lane takes the stated default, the lane records the choice in the landing report, and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). Stopping stays for design questions that change behaviour.
- **Order inside the one pull request.** The job commit first (Deliverable 1), the failing native IT second (Deliverable 2, its red CI run is the evidence), the fix third (Deliverable 3), the guard test last (Deliverable 4).
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20180`, app `20181` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.
- **The native build runs in CI.** The native check of Deliverable 2 fails in the CI job of Deliverable 1 (`./mvnw verify -Pnative,integration-tests`, GraalVM 25 set up by the job); locally it runs only when `GRAALVM_HOME` and `JAVA_HOME` name a GraalVM 25 installation. The plan does not stop for a missing local GraalVM. The operator authorised the job on 2026-12-14: a job in the NEW workflow file `.github/workflows/native-image.yml`, a plain caller of `reusable-maven-integration-tests.yml` when that reusable workflow takes a native profile and GraalVM setup inputs, otherwise its own steps with every action (`graalvm/setup-graalvm` among them) pinned by full SHA plus a version comment, recorded as a documented exception. An action is a workflow step, not a Maven dependency or plugin. The job adds no deployment target and weakens no pin; a change that did either is reported, not made.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
- OBSERVED (read at `65b6a045`): `EpicCommand.java:641-645` (`bindSpec` calls `built.resourceBundle(new CatalogueBundle(...))`) and `:685-699` (`CatalogueBundle extends ListResourceBundle`); #426 is `98cea294` (2026-11-13), the class is absent on its parent
- OBSERVED (read at `65b6a045`): `pm-operator/pom.xml` profile `native` (`:181`) passes `-H:IncludeResources=messages/.*` and no bundle registration; `NativeMeasurementsIT.java:77` skips with `Assumptions.assumeTrue(binary.nativeImage())`; `git grep -i 'native\|graal' -- .github` is empty
- CORRECTION of the assessment (TE-02): `NativeMeasurementsIT` does assert something about the product, `consoleOutput.contains("pm › ")` within 3 s (`:103-105`); it is skipped without an image, so the point that CI never sees a crashing binary holds
- HYPOTHESIS: the native binary exits 1 on every call (the assessment's own build; a reading shows only that the mechanism is plausible) — confirm or refute in Deliverable 2, which records the result in the landing report
- OBSERVED: all six workflows of `.github/workflows/` are plain callers of `cuioss/cuioss-organization` reusable workflows, pinned by SHA (`integration-tests.yml` calls `reusable-maven-integration-tests.yml@62f33838…` with `verify -Pintegration-tests`), so the native job goes into a NEW file, `native-image.yml`, not into `integration-tests.yml`
- HYPOTHESIS: `reusable-maven-integration-tests.yml` accepts a native profile and GraalVM setup inputs — read its inputs at the pinned SHA at outline; if it does not, `native-image.yml` carries its own steps (every action pinned by full SHA plus a version comment) as a documented exception; a change that weakens the pin or adds a deployment target is the operator's decision
- HYPOTHESIS: a runner of this repository can run the native job (GraalVM 25 set up by `graalvm/setup-graalvm`, the native build of `pm-operator` within the runner's memory and time limits) — confirm in the first run of the job
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.

## Expected Surface

- HYPOTHESIS: `.github/workflows/native-image.yml` (a new file; `integration-tests.yml` is not edited)
- OBSERVED: `pm-operator/pom.xml`
- OBSERVED: `pm-relay/pom.xml` and `pm-exec/pom.xml` (their `native` profiles, built by the job; only if the job needs a change there)
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/testsupport/BinaryUnderTest.java` (`locate`, the `pm.it.native.required` check)
- OBSERVED: `pm-exec/src/test/java/de/planmarshall/exec/PmExecIT.java` (`launcher()`, the same check)
- OBSERVED: `pm-relay/src/test/java/de/planmarshall/relay/PmMcpProcessIT.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java` (`:288`, `:307`, `:417-418`, the bundle of the message catalogue)
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorProcessIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/NativeMeasurementsIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/NativeTranscriptIT.java`

## Dependencies and Sequencing

- Depends on: none
- Cluster order, as filed: First, alone (decision 10). It changes the build: the CI job (new file `native-image.yml`, GraalVM 25, `./mvnw verify -Pnative,integration-tests`) is the operator's decision, taken and authorised on 2026-12-14.
- Order (run order of the terminal plans, the operator): PLAN-18 alone and first (alone in the native-binary area: PLAN-7 re-reads it), then PLAN-19, PLAN-20, PLAN-26, PLAN-21 (PLAN-26 declares the dependencies PLAN-18, PLAN-19, PLAN-20 and PLAN-11), then PLAN-22 and PLAN-23, then PLAN-24 and PLAN-25, and PLAN-27 last.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-21 (1 code file(s): `EpicCommand.java`). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-18-native-binary-runs-again.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

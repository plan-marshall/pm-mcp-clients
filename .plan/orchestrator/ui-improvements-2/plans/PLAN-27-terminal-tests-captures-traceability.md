# PLAN-27: Tests, captures and traceability

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-10 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-010`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 4 deliverables, every one test-first.

## Objective

**Findings (24):** TE-268 (major), TE-269 (major), TE-270 (major), TE-271 (major); minor and polish: TE-272, TE-273, TE-274, TE-275, TE-276, TE-277, TE-278, TE-279, TE-280, TE-281, TE-282, TE-283, TE-284, TE-285, TE-286, TE-287, TE-288, TE-289, TE-290, TE-291.

**What a person sees.** Seven rows of `doc/Traceability.adoc` claim what the operator does not implement; three watch entries are open though built. The key registry's guard test checks its own copy; `FakeRuntimeServer` swallows 25 assertions; the CLI-10 guard tests the test's launcher. Capture set 22 still captures the removed verb `onboard`; the sets reach few mock states.

**The agreed design.** The agreed design, section _Captures_: capture lines for every new state and the attribute check (TC-9 builds the check, this cluster the sets that are not part of another cluster).

## Deliverables

1. **Tests that can fail**
   - What: Tests that can fail. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: each of TE-269, TE-270, TE-271, TE-276 to TE-280 fails first against a planted defect, then passes against the code (evidence order: `test-first`).
2. **Traceability and the watch**
   - What: Traceability and the watch. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: the seven rows corrected, the three watch entries closed with their guards, the tests that do not test the claim replaced (TE-268, TE-272 to TE-275) (evidence order: `none`).
3. **The capture sets**
   - What: The capture sets. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: set 22 without `onboard` (TE-286; OD 28/31 may hold it: check first), sets for the states the walk had to reach by hand (TE-288), the committed outputs removed (TE-290), the keys before a capture typed before it (TE-291) (evidence order: `test-first`).
4. **The test layers named**
   - What: The test layers named. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: `27-tui-testing.adoc` names the verb and transcript layers and the flake rule's waits removed (TE-283, TE-285); the remaining area findings (evidence order: `none`).

## Standing Constraints

- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **Test-first, and proved by captures.** Each deliverable's named test fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20270`, app `20271` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held; the defects found are named below where they touch this plan
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.

## Expected Surface

- OBSERVED: `doc/ImplementationWatch.adoc`
- OBSERVED: `doc/Traceability.adoc`
- OBSERVED: `doc/design/terminal-client/01-commands.adoc`
- OBSERVED: `doc/design/terminal-client/27-tui-testing.adoc`
- OBSERVED: `doc/specification/cli-and-security/01-cli-and-installer.adoc`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/testsupport/FakeRuntimeServer.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ActionsFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerChatTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerKeysTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/CredentialsCommandTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OperatorContextTerminalTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OperatorGateScopeTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OperatorGateTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/OverviewFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ProjectsFullScreenTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/layout/SwitchedSymlinkLayoutIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewExplorerKeysTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewFullScreenAppTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewReloadKeysTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewReturnLevelsTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/AcceptEditDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/CancelDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatKnowsIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/CleanupDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/OnboardingDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/PauseDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ProjectSetupDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TranscriptAssert.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TranscriptHarnessTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TranscriptNormalizer.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/TuiCapabilityIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-18
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Order (cluster TC-10): any time; its capture sets follow the plan whose screens they show.
- Cluster order, as filed: Any time; its capture sets follow the cluster whose screens they show.
- Overlaps with (measured by the orchestrator from the declared surfaces, 2026-12-14): PLAN-21 (1 code file(s): `TuiKeyRegistry.java`), PLAN-22 (2 code file(s): `TuiKeyRegistry.java`, `TuiKeyRegistryTest.java`), PLAN-23 (2 document(s)). The overlap gate decides what runs at once; the plan that runs second re-reads the other's merge.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-27-terminal-tests-captures-traceability.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

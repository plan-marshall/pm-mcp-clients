envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:58Z

# Finding cluster TC-10: Tests, captures and traceability

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (24):** TE-268 (major), TE-269 (major), TE-270 (major), TE-271 (major); minor and polish: TE-272, TE-273, TE-274, TE-275, TE-276, TE-277, TE-278, TE-279, TE-280, TE-281, TE-282, TE-283, TE-284, TE-285, TE-286, TE-287, TE-288, TE-289, TE-290, TE-291.

**What a person sees.** Seven rows of `doc/Traceability.adoc` claim what the operator does not implement; three watch entries are open though built. The key registry's guard test checks its own copy; `FakeRuntimeServer` swallows 25 assertions; the CLI-10 guard tests the test's launcher. Capture set 22 still captures the removed verb `onboard`; the sets reach few mock states.

**The agreed design.** The agreed design, section _Captures_: capture lines for every new state and the attribute check (TC-9 builds the check, this cluster the sets that are not part of another cluster).

**Proposed deliverables (one plan, 4 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. Tests that can fail. Done when: each of TE-269, TE-270, TE-271, TE-276 to TE-280 fails first against a planted defect, then passes against the code.
2. Traceability and the watch. Done when: the seven rows corrected, the three watch entries closed with their guards, the tests that do not test the claim replaced (TE-268, TE-272 to TE-275).
3. The capture sets. Done when: set 22 without `onboard` (TE-286; OD 28/31 may hold it: check first), sets for the states the walk had to reach by hand (TE-288), the committed outputs removed (TE-290), the keys before a capture typed before it (TE-291).
4. The test layers named. Done when: `27-tui-testing.adoc` names the verb and transcript layers and the flake rule's waits removed (TE-283, TE-285); the remaining area findings.

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `doc/ImplementationWatch.adoc`
- `doc/Traceability.adoc`
- `doc/design/terminal-client/01-commands.adoc`
- `doc/design/terminal-client/27-tui-testing.adoc`
- `doc/specification/cli-and-security/01-cli-and-installer.adoc`
- `pm-api/src/test/java/de/planmarshall/api/testsupport/FakeRuntimeServer.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- `pm-operator/src/test/java/de/planmarshall/operator/ActionsFullScreenTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/AnswerChatTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/AnswerKeysTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/CredentialsCommandTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/OperatorContextTerminalTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/OperatorGateScopeTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/OperatorGateTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/OverviewFullScreenTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/ProjectsFullScreenTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/dialogue/StateDialogueTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/layout/SwitchedSymlinkLayoutIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewExplorerKeysTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewFullScreenAppTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewReloadKeysTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewReturnLevelsTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/AcceptEditDialogueIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/CancelDialogueIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatDialogueIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/ChatKnowsIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/CleanupDialogueIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/OnboardingDialogueIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/PauseDialogueIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/ProjectSetupDialogueIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/TranscriptAssert.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/TranscriptHarnessTest.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/TranscriptNormalizer.java`
- `pm-operator/src/test/java/de/planmarshall/operator/transcript/TuiCapabilityIT.java`
- `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`

**Order.** Any time; its capture sets follow the cluster whose screens they show.

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.

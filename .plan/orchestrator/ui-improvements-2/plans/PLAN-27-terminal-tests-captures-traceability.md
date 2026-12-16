# PLAN-27: Tests, captures and traceability

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, one shippable unit. Staged 2026-12-14 by the orchestrator from the finding cluster TC-10 of PLAN-17's terminal assessment (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, merged as PR #847 at `5d42fb7c`), inbox message `claude-terminal-review-010`. The assessment is the yardstick and the agreed design: its sections _Findings_ (one row per TE-NN with state, size, colour mode, language, capture, design line and evidence), _The Operator's Decisions_ and _The Agreed Design_ are read first. This spec is SELF-SUFFICIENT for the build. **It adds no dependency.** 5 deliverables; Deliverables 1, 3 and 5 are test-first, Deliverables 2 and 4 keep evidence `none` with a named document.
>
> Fifth grill run (2026-12-15): code wins for TE-281 and TE-287 and the lane corrects both documents; the committed outputs to remove are listed here (TE-290) and the lane only verifies them; TE-269 gets a named production hook; the three watch entries get named guard tests; the traceability rows are re-read at the starting head; TE-288 is bounded to named states; TE-286 has an outcome; TE-248 arrives from PLAN-26 as Deliverable 5; the allowlist assertion is read-only and names its format.
>
> Sixth pass (2026-12-15): the allowlist shrink list and the dependency list and Order add PLAN-22 and PLAN-29 (PLAN-29 states that this plan runs last); Deliverable 3's captures name PLAN-29's states; the leftover wording follows the standing leftover rule; the Expected Surface adds the committed outputs Deliverable 3 removes and the design tables Deliverable 5 amends.

## Objective

**Findings (25):** TE-268 (major), TE-269 (major), TE-270 (major), TE-271 (major); minor and polish: TE-248 (moved here from PLAN-26), TE-272, TE-273, TE-274, TE-275, TE-276, TE-277, TE-278, TE-279, TE-280, TE-281, TE-282, TE-283, TE-284, TE-285, TE-286, TE-287, TE-288, TE-289, TE-290, TE-291.

**What a person sees.** Seven rows of `doc/Traceability.adoc` claim what the operator does not implement; three watch entries are open though built. The key registry's guard test checks its own copy; `FakeRuntimeServer` swallows 25 assertions; the CLI-10 guard tests the test's launcher. Capture set 22 still captures the removed verb `onboard`; the sets reach few mock states.

**The agreed design.** The agreed design, section _Captures_: capture lines for every new state and the attribute check (TC-9 builds the check, this cluster the sets that are not part of another cluster).

## Deliverables

1. **Tests that can fail**
   - What: Tests that can fail. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: each of TE-269, TE-270, TE-271, TE-276 to TE-280 fails first against a planted defect, then passes against the code; this deliverable owns TE-269 (the key registry's guard test made able to fail: it tests the registry itself, not its own copy, and fails against a planted defect in the registry's data), and PLAN-22 does not assert it; the one small production hook this needs is named: `TuiKeyRegistry` gets a package-private entry point `validate(registry)` over the registry's map type (its private record `LevelKeys` becomes package-private so the test can build bad data), `validateAll()` calls it with the real registry, and `TuiKeyRegistryTest` deletes its private copy of `validate()` and feeds the production `validate` an injected duplicate trigger and an injected unbound footer entry (`TuiKeyRegistry.java:114,561`; `TuiKeyRegistryTest.java:366-380`); a planted defect is a test fixture or a test-local subclass or stub, never a mutation of production code; the tests that do not test their claim are replaced by tests that do: PM-CRED-5, PM-SEC-6 and PM-CLIENT-3 (TE-272), the per-verb gate test with a request count and more than the `CLAUDECODE` marker (TE-274), `OperatorGateTest` without the pinned harness precedence (TE-275); the fixed waits named by the flake rule are replaced by waits on a condition (TE-283); `TuiCapabilityIT` gains the alternate-screen, cursor-restore, VS Code and native-or-JVM assertions and no longer swallows `IOException` (TE-282); the Javadoc of `ChatKnowsIT` claims only what it tests (TE-289); PLAN-26's colour check (`AttributeColourCheckIT`) is made able to fail: it fails against a planted defect, a fixture capture whose attribute lines carry a role colour on a text cell, and passes against the captures generated in the test run; at the end of the run a test asserts that `pm-operator/src/test/resources/screen-captures/colour-rule-allowlist.txt` (created by PLAN-26, shrunk by PLAN-21, PLAN-29, PLAN-22, PLAN-23, PLAN-24 and PLAN-25) is empty or that every remaining entry carries a justification in the defined format `screen | owner-plan | justification` (the file is read, never written, by this plan); the guard tests of the three implementation-watch entries that Deliverable 2 closes are named here and each is checked to be able to fail: PM-WATCH-RUN-1 by `PmOperatorProcessIT.detachedStart` and `PmOperatorTest.Status.deadRecord` and `silentRecord`; PM-WATCH-RUN-5 by `PmOperatorProcessIT.statusWithoutRuntime` and `PmOperatorTest.Status.notRunning`, which assert that the base directory is not created (the entry's Guard text names a tree hash before and after, so Deliverable 2 amends the text to what these tests prove, unless adding the hash assertion to `statusWithoutRuntime` is a few lines; the lane records which); PM-WATCH-CLI-14 by the per-verb gate test of TE-274 (`OperatorGateScopeTest`, with the request count and every host marker) made real in this deliverable (evidence order: `test-first`).
2. **Traceability and the watch**
   - What: Traceability and the watch. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: the seven rows of `doc/Traceability.adoc` (PM-CRED-1, PM-CRED-3, PM-SEC-2, PM-DIST-1, PM-DIST-2, PM-DIST-4, PM-DIST-5) are each re-read at the head this plan starts from and corrected to what is built then, not to what the assessment saw at `65b6a045`: PLAN-19 to PLAN-26 each update their own Traceability rows in their own pull requests, and this deliverable only reconciles what is left (TE-268); the three watch entries PM-WATCH-RUN-1, PM-WATCH-RUN-5 and PM-WATCH-CLI-14 are closed with the guard tests Deliverable 1 names (TE-273); documentation only, no Java (evidence order: `none`; the named documents are `doc/Traceability.adoc`, `doc/implementation-watch/runtime-model.adoc` and `doc/implementation-watch/cli-and-security.adoc`, with the index `doc/ImplementationWatch.adoc`).
3. **The capture sets**
   - What: The capture sets. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: set 22 without `onboard` (TE-286). The check first: the lane reads OD 28 and OD 31 of the epic's open defects (the three stale capture sets whose row 69 is unproven) at its head; if they still hold the removal of set 22's `onboard` lines, the TE table records `held by OD 28/31` and nothing is built for TE-286; otherwise the `onboard` and `onboard --auto --yes` lines are removed and the `project setup` captures after them are written (`22-cli-state-dialogue-onboarding.txt:18-26`). Sets for the states the walk had to reach by hand (TE-288), bounded to the states that PLAN-19 to PLAN-26 built, which are: PLAN-19, the onboarding states of the numbered dialogue (consent, value, toggle and secret fields, the working state with `Ctrl+C`, none found, check, store unavailable) on the `onboarding` scenario; PLAN-20, the `config` aspects, consents, credentials and `web devices` on `fully-onboarded`; PLAN-21, the overview with folded and unfolded groups, the plan view, the epic view and the printed `needs` on `running-work`; PLAN-29, the overview with a refusal row in view on a list longer than the screen, the scroll indicators with their direction (above and below read differently, at 80 and 60 columns) and the selection marker beside a running row (the marker differs from the running glyph, in Unicode and ASCII); PLAN-22, the footers per width and the help overlay; PLAN-23, the status block, the numbered `needs` and the stale-list refusal, the completion menu, a pushed notice and the too-narrow text; PLAN-24, the decision opened from the overview, the holds, the findings review, the start and the chat on `running-work` and `projects-and-start`; PLAN-25, the reports, the system view, the cleanup and the runtime acts on `reports-and-system`; PLAN-26, the `NO_COLOR`, ASCII and `TERM=dumb` arms of those screens and a lost runtime (the lost connection). A state of those plans that has no capture line yet gets one; a state that none of these plans built is recorded in the landing report, no leftover unless it is a major, a false claim or a cannot-fail test. The built design sections no test guards get a capture or transcript test (TE-284), bounded to the design sections that PLAN-19 to PLAN-26 (PLAN-29 included) touched; any other unguarded section is recorded in the landing report, no leftover unless it is a major, a false claim or a cannot-fail test. The committed outputs are removed (TE-290), and they are exactly these ten files and nothing else (verified with `git ls-files` at HEAD `ca03f751`; `ScreenCaptureIT` writes its outputs below `target/screens/`): below `pm-operator/src/test/resources/screen-captures/PLAN-174/` the eight `PLAN-174-cleanup-{choice,delete}-{80x24,120x30}-{en,de}.after.txt`, and below `pm-operator/src/test/resources/screen-captures/PLAN-50/` the two `plan-view-80x24-en.txt` and `plan-view-80x24-en.attrs.txt`; together with them the sentence in the header of `PLAN-174.txt` (lines 8-14) that says the eight screens are committed is rewritten to say the outputs are written below `target/screens/PLAN-174/` only. The lane verifies the list at its head and removes nothing that is not on it; the Done-when pins this list. The keys before a capture are typed before it (TE-291) (evidence order: `test-first`).
4. **The test layers named**
   - What: The test layers named. The findings the Done-when names are read in `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (section _Findings_): re-read each cited line at the head the plan starts from before the test is written; a finding is a lead, and one that no longer holds is recorded in the landing report, not built.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: `27-tui-testing.adoc` names the verb and transcript layers (TE-285) and the flake rule's waits; design 01's exit codes for `q` before the done state (TE-281) and the specification's `harness` against the design's `client` (TE-287): the code wins for both and the lane corrects the two documents; it does not choose. TE-281: `doc/design/terminal-client/01-commands.adoc:264` says `3` and is corrected to the code's values `0` (`plan cancel`, `plan pause`, `cleanup`, `project setup`) and `1` (`accept-edit`), which `CancelDialogueIT.java:48`, `PauseDialogueIT.java:47` and `AcceptEditDialogueIT.java:96,113` pin. TE-287: `doc/specification/cli-and-security/01-cli-and-installer.adoc:81` names `harness install|update|remove|status` with `--scope` and `--force` and is corrected to the verb `client` with no options, as `ClientCommand.java:35-41` and `01-commands.adoc:107,145` have it. The landing report records both corrections (evidence order: `none`; the named documents are `27-tui-testing.adoc`, `01-commands.adoc` and `01-cli-and-installer.adoc`).
5. **The design keys no code references**
   - What: TE-248, moved here from PLAN-26 (which keeps TE-244). The design tables name keys that the operator references nowhere: 44 `operator.projects.*`, 15 `onboard.settings.*`, 6 `operator.devices.*`, 3 `operator.consents.*`, `operator.reports.key_count`, `.reconnected`, `.already_read` and `operator.actions.settings.no_input`, 72 by the assessment's count, which the lane recounts at its head. Each is either referenced by the code that shows its text or removed from the pack and from the design table that names the key (the lane finds it with a grep of the key over `doc/design/`): `operator.projects.*` is in `doc/design/terminal-client/20-texts-projects.adoc` (`:18`); `onboard.settings.*`, `operator.devices.*` and `operator.consents.*` are in `doc/design/terminal-client/23-texts-settings.adoc` (and `operator.devices.*` also in `08-transcripts-later.adoc`, `onboard.settings.*` also in `doc/design/shared/texts-and-languages.adoc` and `doc/design/web-app/machine-settings.adoc`, `operator.consents.*` also in `doc/design/shared/consents.adoc`: a shared or web document is amended only where it names a terminal key that is removed); `operator.reports.*` is in `doc/design/terminal-client/24-reports.adoc`; `operator.actions.settings.no_input` is in `22-texts-actions.adoc`. The lane lists which in the landing report.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a test over the message packs fails while a key of those families is referenced by no production code and is still in the pack, and passes once each key is referenced or removed in `en`, `de` and the design table (TE-248) (evidence order: `test-first`).
6. The row layout's keep-path test fails when the keep path is replaced
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer

Done when: (Provenance: folded in 2026-12-16 from the landing analysis of PLAN-7, PR #871 merged as 9ff95f7b; read by the orchestrator's leaf and re-read by the orchestrator at that merge: RowLayout.truncate with keep greater than zero keeps the leading segments whole and cuts the tail; re-read again at this plan's head, since PLAN-21, PLAN-26 and PLAN-29 change the row layout before it.) reservedLeadingFactsStayWholeWhileTailIsCut of RowLayoutTest uses facts of 4 to 6 columns, a separator and 40 to 50 columns with a reserve of 12 at width 50: the allotted facts width is far above the kept columns plus the cut suffix, so a plain cut of the same segments draws the same text and the test stays green when the index > 0 branch of truncate is replaced by cut. The test is rewritten with a width within the suffix width of the kept columns, where the keep path and the plain cut differ, and it fails when the branch is replaced by cut (evidence order: mutation-after, the replacement named in the landing report); the lead segment keeps its style role in the drawn segments.

## Standing Constraints

- **German.** A new `de` string follows the one German rule set of PLAN-11 Standing Constraints (du-imperative, the glossary Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text stays the runtime's and is labelled); cited by name, not repeated here.
- **The assessment is the yardstick (the operator, 2026-12-14).** The agreed design and the 16 decisions are the operator's; a design question the document leaves open stops the lane at that deliverable and is reported, never decided by the lane. The texts follow the three-text rule of `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (what happened, why, what to do) and live in the catalogue in `en` and `de` (`pm-api/src/main/resources/messages/`).
- **Test-first, and proved by captures (Deliverables 1, 3 and 5).** Each of their named tests fails at the head the plan starts from and passes with the change (state both in the landing report). Screens are proved with `ScreenCaptureIT` (`pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`, capture sets `pm-operator/src/test/resources/screen-captures/{set}.txt`; `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path`) at 80×24, 120×40 and 200×50 in `en` and `de`, and at 80×24 with `NO_COLOR`, ASCII and `TERM=dumb` where the deliverable touches degradation; the captured lines are read and quoted in the landing report.
- **The landing report carries a TE table.** One row per finding of this plan (TE-268 to TE-291 and TE-248): the finding with its test name, or its `no longer holds` record (a documentation-only finding names the changed document). A finding with neither blocks the merge.
- **Reported, not decided: the lane does not stop.** An item that is only reported or leaves an either/or to the lane takes the stated default, the lane records the choice in the landing report, and the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test (standing leftover rule). Stopping stays for design questions that change behaviour. (TE-281 and TE-287 are no longer such items: the code wins and the documents are corrected, Deliverable 4.)
- **Traceability.** This plan reconciles `doc/Traceability.adoc` only as Deliverable 2 says; PLAN-19 to PLAN-26 each update their own rows (the `traced-implementation` skill requires it).
- **A finding is dropped only by name.** A lane may drop a finding only by naming it and the reason in the landing report; a finding the code no longer shows is recorded the same way.
- Build and test through Maven only: `./mvnw -pl pm-operator verify -am` while working, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20270`, app `20271` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair); a test or a mock this plan starts uses them.
- **No new dependency or plugin.** Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only (no Mockito, PowerMock or Hamcrest), input test data from `Generators` with `@EnableGeneratorController`, contract values literal, `CuiLogger` with `LogRecord` constants, every package with a `package-info.java`. Pre-1.0: no shim, no deprecation cycle.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start; port `5173` belongs to another project.

## Claim Labels

- OBSERVED: the findings of this cluster, with their evidence lines, are in `doc/claude_review/ux/terminal-assessment-2026-12.adoc`, walked at `65b6a045` (before PLAN-6 and PLAN-7 landed) and written on `5391324c`; the captures are on the operator's machine and not in the repository
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: terminal-assessment-2026-12.adoc exists at HEAD (merged in PR #847 as 5d42fb7c); commits 65b6a045 and 5391324c exist; adoc:22 walked at 65b6a045, written on 5391324c; adoc:46-48 captures stay on the operator's machine
- OBSERVED (the orchestrator's three-layer analysis of PR #847): the assessment's counts (245 sections, 293 findings, the severity tally, the contrast figures) are exact; about 25 of its findings were re-read against the code and about 22 held
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: assessment adoc:263,301 give 245 design sections; adoc:652,678 give 293 findings (1/62/184/46); the 'about 22 of 25 re-read held' figure is not checkable by reading
- Verify-first clause: before each deliverable, re-read the findings it names at HEAD (their cited `file:line`); a finding the code no longer shows is recorded, not built.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/ImplementationWatch.adoc`
- OBSERVED: `doc/implementation-watch/cli-and-security.adoc`
- OBSERVED: `doc/implementation-watch/runtime-model.adoc`
- OBSERVED: `doc/design/terminal-client/20-texts-projects.adoc`
- OBSERVED: `doc/design/terminal-client/22-texts-actions.adoc`, `23-texts-settings.adoc`, `24-reports.adoc` and `08-transcripts-later.adoc` (Deliverable 5: the design tables that name `onboard.settings.*`, `operator.devices.*`, `operator.consents.*`, `operator.reports.*` and `operator.actions.settings.no_input`)
- OBSERVED: `doc/design/shared/texts-and-languages.adoc`, `doc/design/shared/consents.adoc` and `doc/design/web-app/machine-settings.adoc` (Deliverable 5, only where they name a removed terminal key)
- OBSERVED: `doc/Traceability.adoc`
- OBSERVED: `doc/design/terminal-client/01-commands.adoc`
- OBSERVED: `doc/design/terminal-client/27-tui-testing.adoc`
- OBSERVED: `doc/specification/cli-and-security/01-cli-and-installer.adoc`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/testsupport/FakeRuntimeServer.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java` (the package-private `validate(registry)` hook of Deliverable 1)
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/*.json` (the scenario states Deliverable 3 reaches: `onboarding`, `fully-onboarded`, `running-work`, `projects-and-start`, `reports-and-system`)
- OBSERVED: `pm-api/src/main/resources/messages/*.properties` (Deliverable 5: keys referenced or removed)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorProcessIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PmOperatorTest.java`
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
- OBSERVED: `pm-operator/src/test/resources/screen-captures/*.txt` (the capture sets, set 22 and the new sets of Deliverable 3)
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-174/` and `PLAN-50/` (the ten committed outputs Deliverable 3 removes: eight `PLAN-174-cleanup-*.after.txt`, `PLAN-50/plan-view-80x24-en.txt` and `.attrs.txt`)
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-174.txt` (the header comment at lines 8-14 that Deliverable 3 rewrites)
- OBSERVED: `pm-operator/src/test/resources/screen-captures/colour-rule-allowlist.txt` (new in PLAN-26; read, not written, by this plan)
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/AcceptEditDialogueIT.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/AttributeColourCheckIT.java` (new in PLAN-26)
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
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-18, PLAN-19, PLAN-20, PLAN-21, PLAN-29, PLAN-22, PLAN-23, PLAN-24, PLAN-25, PLAN-26
- PLAN-18 first and alone (the operator's decision 10, 2026-12-14): the native binary cannot run, and every capture and test of the other plans is only as good as the binary the product ships; the dependency is the operator's to lift.
- Order (run order of the terminal plans, the operator): PLAN-18 alone and first, then PLAN-19 and PLAN-20, PLAN-11 (web, before PLAN-26), PLAN-26, PLAN-21, then PLAN-29 (staged after PLAN-21; it states that this plan runs last), PLAN-22 and PLAN-23, then PLAN-24 and PLAN-25, and this plan last, after PLAN-19 to PLAN-26 and PLAN-29: its capture sets show the screens those plans build, and the colour check it makes able to fail is built by PLAN-26.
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

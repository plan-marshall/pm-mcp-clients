envelope_version=1
sender_type=plan
sender_id=rb-27-terminal-tests-captures-traceability
epic=ui-improvements-2
kind=landing
created=2026-12-26T21:06:06Z

```landing-facts
schema=landing-facts/1
plan_id=rb-27-terminal-tests-captures-traceability
epic=ui-improvements-2
pr=#979
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=34
review_body_findings_handled=34
sonar_open_new_issues=0
```

## Deliverables

Pull requests of the plan: #968 (part 1, Deliverables 1, 2 and 4, merged as 561138de3), plan-marshall-documentation#287 (the backlinks of the three closed watch entries, merged as ddc0bbc) and #979 (part 2, Deliverables 3, 5, 6, 7 and 8, merged as 1cdf12a30).

1. **Tests that can fail**: met. One row per finding in the table below; the red evidence comes from planted fixtures. `AttributeColourCheckIT` fails on a planted role colour (`plantedCaptureFailsTheCheck`), and `allowlistIsEmpty` holds. The guards of the three watch entries: PM-WATCH-RUN-1 by `PmOperatorProcessIT.detachedStart`, `killedDuringStart` and `PmOperatorTest.Status`; PM-WATCH-RUN-5 by `runtimeFreeVerbLeavesTheTree` and `runtimeStopLeavesTheTree`, which compare the tree before and after; PM-WATCH-CLI-14 by `OperatorGateScopeTest`.
2. **Traceability and the watch**: met. Seven rows read again, six corrected, PM-CRED-1 was right; the three entries are deleted and the index follows.
3. **The capture sets**: met. Seven sets `states-*.txt`; set 22 without `onboard`; the ten committed outputs are gone; the keys before a capture are typed before it. States without a row are under Residue.
4. **The test layers named**: met. TE-281: `01-commands.adoc` says 0 and 1, as the code does. TE-287: the specification said `client` without options after #968; #981 (another plan) has since set it back to `harness` on purpose, see Decisions.
5. **The design keys no code references**: met. 88 keys removed in en, de and the design tables (list below); two keys are now used by the code instead (`onboard.settings.documents.row`, `operator.consents.channel_terminal`).
6. **The row layout**: met, removal below.
7. **Closed input and echo**: met, removals below; (d) was built by PLAN-31 and is confirmed.
8. **Secret entry**: met, removals below. `credentials remove` ends with exit code 3 when nothing was removed.

### Checks

- #968: `verify -Ppre-commit` green, all checks green, 0 open Sonar findings.
- #979 at af4ff597c, the merged head: `clean verify -Ppre-commit,coverage` green and nothing rewritten (5080 tests in `pm-operator` alone); all checks green; 0 open Sonar findings, gate OK, coverage of new code 89.9 %; no open thread. `review-gate` counts 0 findings in review bodies; my own count is 34, all answered.
- After the merge on `main`: every workflow run of 1cdf12a30 succeeded (Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard), and the snapshot is deployed.

### Captured lines

- The place a decision was opened from: `Needs you › Decide › Q-009 · the answer returns you to the overview`
- A lost connection in the system view: `plan-marshall  System · pm-mcpd 0.9.1   ✗ reconnecting`; in the overview: `plan-marshall  What needs you · what runs                        ✗ reconnecting`
- `Ctrl+C` in the working state: `[2/7] Harnesses · Checking 2 harnesses`, `⠹ Checking 2 harnesses^C`, `Left [2/7] Harnesses. Nothing was sent.`
- The store is unavailable: `[5/7] Credentials · The macOS Keychain is not available now … Check again? [Enter]   o) Choose another store   q) leave`
- A project that is not ready: `✗ pm-mcp-clients is not ready: credential sonar.`
- An overtaken chat proposal: `not applied: fix-relay changed since (version 9)`
- Notices held back by a dialogue: `2 more notices arrived during the dialogue and are not shown here. needs lists what waits for you.`
- The seven `states-*` sets were recorded once more at af4ff597c: 230 rows, all green, every row with its screen. I read the English screens at 80×24 of the last five sets, and compared `states-connection` and `states-console` with the recording before; the differences I saw are ages and port numbers.

### Keys removed (TE-248)

- `onboard.settings.*` (21): `aspects`, `consents`, `credential.action`, `credential.entry`, `credential.entry_value`, `credential.kind`, `credential.lan`, `credential.now`, `credential.replace`, `credential.replace_value`, `credential.rotate`, `credential.rotate_value`, `credential.stored`, `credential.verify_title`, `documents`, `documents.keep`, `documents.save`, `tokens.expired`, `tokens.expires`, `tokens.no_expiry`, `tokens.title`
- `operator.actions.settings.*` (1): `no_input`
- `operator.consents.*` (2): `list_scripts`, `scripts`
- `operator.credentials.*` (4): `action`, `no_kind`, `plans_go_on`, `title`
- `operator.devices.*` (14): `act_failed`, `act_options`, `act_prompt`, `label_input`, `label_prompt`, `listener_off`, `others`, `quit`, `rename_or_revoke`, `rename_or_revoke_prompt`, `revoke_action`, `revoke_this_confirm`, `revoked_this`, `selected`
- `operator.projects.*` (44): `architecture.edit_domains`, `architecture.use`, `being_added`, `build_map.confirm`, `build_map.edit_route`, `change_range`, `checkout.edit_path`, `checkout.use`, `commit.action`, `commit.done`, `commit.leave`, `consent.if_not`, `consent.reads`, `consent.writes`, `edit_line`, `enrolled`, `enrolment.containers_off`, `from_login`, `key.skip`, `key.step_out`, `key.try_again`, `key.yes_project`, `left_run`, `list.needs_you`, `release.confirm`, `release.entry_deleted`, `release.epic_ended`, `release.plan_ended`, `release.removal_landed`, `released`, `run_consent.no_unknown`, `run_consent.this`, `run_consent.title`, `run_consent.why`, `run_consent.yes_project`, `setup.release`, `setup.title`, `setup.unenrol`, `unenrol.confirm`, `unenrol.refused`, `unenrol.refused_fix`, `unenrolled`, `use_these`, `working_directory`
- `operator.reports.*` (2): `key_count`, `reconnected`

## Hypotheses

The spec labels no claim HYPOTHESIS. Its statements read again at the head the plan started from (594586d11):

- Refuted: PM-CRED-1 is wrong in `doc/Traceability.adoc` (it was right); TE-276 (built already); TE-278 for `StateDialogueTest`; OD 28 and OD 31 hold the removal of set 22's `onboard` lines (they only record the staleness).
- Larger than stated: TE-278. The fake runtime closed every event stream with its handler, so no live event ever reached a test. TE-248: 88 keys, not 72.
- Confirmed: the other findings of the table.

## Findings (TE table)

| Finding | Test, record or document |
|---|---|
| TE-248 | `CatalogueReferenceTest` (`everyKeyIsUsed`, `everyUsedKeyHasItsText`); 88 keys removed in en, de and the design tables |
| TE-268 | `doc/Traceability.adoc`: PM-CRED-3, PM-SEC-2, PM-DIST-1, -2, -4, -5 corrected to what is built; PM-CRED-1 was right at the head the plan started from |
| TE-269 | `TuiKeyRegistryTest` on the production `TuiKeyRegistry.validate(Map)` |
| TE-270 | `FakeRuntimeServerTest`, `lateFailureReachesTheTest` among them |
| TE-271 | `SwitchedSymlinkLayoutIT` |
| TE-272 | `CredentialsVerbsTest.typedSecretReachesTheStoreRequestOnly` (PM-CRED-5), `AnswerDirectFormTest.actNamesItsChannel` (PM-SEC-6), `HostDetectionTest`, `OperatorGateTest`, `OperatorGateScopeTest` (PM-CLIENT-3) |
| TE-273 | PM-WATCH-RUN-1, PM-WATCH-RUN-5 and PM-WATCH-CLI-14 deleted; guards: `PmOperatorProcessIT` (`detachedStart`, `killedDuringStart`, `runtimeFreeVerbLeavesTheTree`, `runtimeStopLeavesTheTree`), `PmOperatorTest.Status`, `OnDemandStartTest`, `OperatorGateScopeTest` |
| TE-274 | `OperatorGateScopeTest` (`everyVerbHasARow`, `actVerbRefuses`, `readOnlyVerbRuns`, `actVerbWithOpenProjectRefusesWithoutTerminal`) |
| TE-275 | `OperatorGateTest` without the pinned precedence |
| TE-276 | no longer holds: `AnswerKeysTest.editKeyOfTheLanguage` asserts the words sent |
| TE-277 | `OverviewFullScreenAppTest` |
| TE-278 | live tests with an event stream that stays open (`Response.openEvents`); for `StateDialogueTest` it no longer holds |
| TE-279 | `StartDialogueTest`, `OperatorContextTerminalTest.leaseClosesOnlyAnOwnedTerminal`, `ProjectsFullScreenTest`, `TuiCapabilityIT.residueCheckFailsOnPlantedResidue`; `keepsPinnedSize` and the echo assertion of `ChatDialogueIT` removed |
| TE-280 | `TranscriptHarnessTest.recordingNeverPasses`, exact times |
| TE-281 | document: `01-commands.adoc` (exit codes 0 and 1) |
| TE-282 | `TuiCapabilityIT` (alternate screen, cursor, VS Code, native or JVM) |
| TE-283 | waits on a condition in the live tests |
| TE-284 | rows `auto-*`, `harness-none`, `harness-add`, `harness-checking`, `store-check`, `store-unavailable`, `providers-select` (the last states from the test scenario `onboarding-held`); `#t-mode` by `PLAN-19.txt`; `#t-store-move` has no row, the mock has no such state |
| TE-285 | document: `27-tui-testing.adoc` (five layers) |
| TE-286 | `22-cli-state-dialogue-onboarding.txt` without `onboard`; OD 28 and OD 31 did not hold the removal |
| TE-287 | document: `01-cli-and-installer.adoc` (the verb `client`, no options) |
| TE-288 | the seven sets `states-*.txt` |
| TE-289 | document: Javadoc of `ChatKnowsIT` |
| TE-290 | the ten committed outputs removed, header of `PLAN-174.txt` rewritten |
| TE-291 | `ScreenCaptureKeysIT` |

## Removal that turned the test red (Deliverables 6 to 8)

| Point | Removal | Red test |
|---|---|---|
| 6 | the `index > 0` branch of `RowLayout.truncate` replaced by the cut | `reservedLeadingFactsStayWholeWhileTailIsCut` |
| 7 (a) | the end-of-input branch of `terminalCancelState` | `closedStdinEndsTheWorkingWait`, `projectSetupWorkingStateEndsAtClosedInput` |
| 7 (b) | `enterRawMode` | `echoIsOffBeforeThePrompt`, `ctrlCWithSignalsRestoresTheAttributes` |
| 7 (c) | none: `kindBearingYesOnlyConsentNeverGrantsOnEnter` is a guard; `fieldThatIsNoSecretIsReadWithTheEcho` names the exception | |
| 7 (d) | none: built by PLAN-31, `DevicesD8Test` lines 135 and 158 | |
| 8 (a) | the guard for the empty buffer | `editingKeysAreNotStored` (3 cases) |
| 8 (b) | none: the Javadoc states the conversion | |
| 8 (c) | before the confirmation was built | the removal cases of `CredentialsVerbsTest` |

## Decisions taken without asking

- PR #979 was opened before its full local build, so that the checks and the review ran while the build waited for its place; the full build passed at the merged head before the merge.
- A second worktree for part 2, while part 1 waited in its reviews.
- Commits carry no `Co-Authored-By` line: the session does not allow attribution lines.
- #968: the only commit after the last reviewed head 8c59e8f4f is a merge of `main` (#978).
- The description of #968 does not name TE-268 and TE-273; both are met by its Deliverable 2.
- The approved state "store unavailable" lives in the test scenario `onboarding-held.json`, not in the mock's shared onboarding scenario: the web app has no screen for it and its registry test failed.
- Reading again after a loss got a thread of its own (`SnapshotRecovery`): asked for by the reviews of #979, larger than the finding the captures showed.
- A project keeps its rows on the overview when its read stays unanswered: older behaviour of `fetchOverviewExtras`, against `15-overview.adoc`, fixed because the new reading made it visible.
- Rows of older capture sets that were stale on main corrected: `plan-nope-*` of `PLAN-33.txt` (the verb refuses, exit 1), `answered-*` of `13-cli-event-contract.txt` (Enter now continues an open project setup).
- The harness sends an event only once the mock counts the client's stream, and fails a capture whose event brings no new line. For this `GET /mock/state` names the number of open event streams (`streams`, new field, `MockRuntimeTest.stateCountsTheRegisteredStreams`).
- Every act that changes what the overview shows (favourite, order, sort, reports read or opened) goes through `SnapshotRecovery.keep`, not only the reorder CodeRabbit named.
- Six rounds of CodeRabbit on #979, 34 body findings with those of #968, all handled. The sixth found that a read left unanswered when a level or the view opens was not made again, and that nothing was read while the stream is refused.
- Five full builds of part 2. (1) Red: `PmConsoleHandoffTest` waited for a prompt that leaving the view now brings back by itself. (2) Green at 28909a236, but `build (25)` on GitHub was red there: `reportReadDuringTheRecoveryIsReadAfterIt` opened a level beside the running view without its monitor. Both causes were proven with a delay before the fix. (3) Green at 1a618204b; it changed an import order, and `main` had moved by #992. (4) Red at c5a1ec7fc: `AsciiOutputPromptsTest.consoleJsonVerbWritesTheOneShotBytesUnderLangC` passed its limit of 30 s; every long class took 1.8 times as long as in build 3, the load average was above 100, and GitHub was green. The limit of this one test is now 120 s. (5) Green at af4ff597c, nothing rewritten; this is the merged head.
- Commits of #979 no reviewer saw: the import order, the merge of `main` with #985, #987 and #992 (documents), and the limit of 120 s; CodeRabbit had paused its reviews. It answered the fixes of its sixth review in 1a618204b in the threads, without a new review of that head.
- The fix of the race in `refreshPlan` has no test: it lay between two neighbouring reads of fields.
- Earlier rounds: One request declined, and withdrawn by the reviewer: a keepalive in the mock so that `streams` forgets a client that left; the documents say "registered" instead.
- Gate 2 ran a second time on 77df4755e, because the merge of `main` (#981) had a conflict in `17-projects.adoc`: ten findings, nine fixed in 2904cc666, one left (the timestamp below). Fixed among them: the needs band vanished when its read was not answered; `reconnecting` stood during a reading that only followed a change; the other view of a project, the choices of the system view and the way back to a plan's changes did not use the recovery; captures with a held notice did not wait for the stream.
- #981 names the verb of the harness bundles `harness` in the specification and the watch and says that the code follows with the package `harness-decision-log-hold-names`. That replaces the correction TE-287 made in part 1 (`client`); part 2 leaves it as #981 has it.
- Self-review of part 2 by a fresh agent ran late, on a7c6b0e9d, after the pull request was open: every Done-when met, seven findings, six fixed, one left (below).

- Red evidence for the live tests of TE-278 and the others of Deliverable 1 comes from planted fixtures, never from a mutation of production code.
- The act `withdraw` sends an empty body and so names no channel; the channel of PM-SEC-6 is tested on the answer (TE-272).
- Own finds of part 1, fixed there: `config consents` printed a raw ISO time; the test's screen parser ignored the line and column edits JLine sends; the gate ran after the project selector, so 70 act rows asked for a project first; an act behind an option of its parent passed the gate, and a help call was refused; an act with `--project ?` and no terminal ended with 3 instead of 4. `runtime install`, `runtime uninstall`, `lesson release` and `sweep --apply` count as acts; a help call does not.
- Defects the captures of part 2 showed, fixed there: a refused or closed event stream counted as a connection; a catalogue sentence with a parameter was taken for the label of a fact; `config consents` and the confirmation of a decision that cannot be undone asked before their text was on the terminal; no open level was read again after a loss.
- The user allowed on request (2026-12-26): the seven capture files, control requests to the mock in `ScreenCaptureIT` and the state "store unavailable" in the mock's onboarding scenario. A first attempt had been denied by the permission check.
- The executor was 0.1.2304 against 0.1.2312 of the lane; the owner's rule lets the run go on.

## Questions asked

One, answered with yes: whether the seven capture files, the control requests to the mock in `ScreenCaptureIT` and the state "store unavailable" may be written, after the permission check had denied the first attempt.

## Residue

- A capture whose event a dialogue holds back does not check that the notice was drawn; it only waits for the stream before it sends the event. The committed screen shows the notice.

- A malformed timestamp in an answer of the runtime (`Instant.parse` in `ActivePlanSummary`, `ActiveEpicSummary`, `EndedWorkItem`) throws an exception nothing catches and ends the thread that reads; before the change it ended the event listener. The view then says `reconnecting` until it is left.
- The web app has no screen for `store.unavailable`.
- No row, because the mock has no such state: `store.move`, `cleanup.running`, `cleanup.completed`, `cleanup.residues`, `reports.all-read`.
- `CatalogueReferenceTest` counts a quoted key inside a comment as a use.
- Not every other capture set was recorded again after the last harness change (1a618204b). Recorded shortly before it: 13, PLAN-33, PLAN-138, console-notices, terminal-console.
- The scenarios of the mock have fixed dates and the captures use the real clock, so the ages in two recordings differ ("70 d", "71 d") and move a column.
- A bundle entry the operator changed has no way out without the option `--force`, which the code does not have: an operator decision.
- PM-DIST-2, the roadmap and other places of the documentation repository still name `pm-operator harness` with `--scope` and `--force`.
- `HostDetectionTest` still pins the order of the harnesses that PM-CLIENT-3 specifies.
- ADR 001 names the deleted watch ids as history.
- PM-WATCH-RUN-5 has no trace of opened files at the level of the operating system; its guard compares the tree.
- The console says "Lost the connection to the runtime (unknown)" when the runtime names no reason.
- Dated captures made with the old screen parser may differ from new ones.
- `OperatorGateScopeTest` needs 10 minutes on a loaded machine (995 s in build 4).
- The web tests timed out locally once, under load, and passed alone.
- Sourcery reviewed neither pull request (its quota).
- For the runbook: `-Pintegration-tests` runs no unit test; a changed scenario of the mock needs the web tests too (cost one red round of checks); the self-review belongs before the pull request, it ran late twice; the build queue shared with other sessions cost several hours, and a build that is red under load costs the most.

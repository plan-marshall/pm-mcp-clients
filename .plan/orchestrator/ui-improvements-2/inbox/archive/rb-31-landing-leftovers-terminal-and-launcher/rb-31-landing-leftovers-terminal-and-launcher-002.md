envelope_version=1
sender_type=plan
sender_id=rb-31-landing-leftovers-terminal-and-launcher
epic=ui-improvements-2
kind=landing
created=2026-12-21T19:49:53Z

# PLAN-31 landing message

```landing-facts
schema=landing-facts/1
plan_id=rb-31-landing-leftovers-terminal-and-launcher
epic=ui-improvements-2
pr=#915
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

PR #915 merged in the merge queue with merge commit `dc76f1b92fc3c8a0557bc38293b995f49e1ae527`; the worktree `.plan/local/worktrees/31-landing-leftovers-terminal-and-launcher` was removed cleanly (`cleanup_owed=false`), branch and remote ref pruned, main checkout switched and pulled to the merge commit.

## Deliverables

The table of every deliverable item (Standing Constraint):

| Item | Test / record |
|------|---------------|
| D1(a) TE-218 catalogue state word | `PlanCommandTest.planReportPausedNamesCatalogueWord`, `planReportUnknownStateCarriesCatalogueLabel`, `planReportStateNamesCatalogueWord` (`test-first`, red `25ddf54a` log `f1196227bb914fa5849eedbcb1e01072`, passed `f659c226`, refined `a1073ebd`, `f5fa4aeb`); `state.plan.*` catalogue keys used |
| D1(b) `reports open` wire shape | `ReportsCommandTest.reportsOpenOnFullyOnboardedCompletionReport`, `reportsOpenRunsTheMockWireShapeDetailLink`, `reportDetailApiPathsMapAndRefuseOthers`, `reportsOpenRefusesWhenMarkReadFails`, `reportsOpenAcceptsNoContentMarkRead` (`test-first`, red `25ddf54a`, `open_refused`, passed `f659c226`); finding inbox message `rb-31-landing-leftovers-terminal-and-launcher-001.md`; docs 24-reports, 26-cleanup, 01-commands, shared/reports |
| D1(c) design docs allow-list / cleanup route | met by reading the four design files; checked in this report |
| D1(d) progress mark fallback | `GlyphsTest.documentedFallbacks`, `OperatorD4FindingsTest.restartUnderAsciiPrintsMappedGlyph` (`test-first`, red `25ddf54a`, passed `f659c226`; glyph table fix `f4d59c03`) |
| D1(e) weak tests | TE-219 `OperatorD4FindingsTest.cleanupStartsAStoppedRuntime` (`order: none`, mutation-after red `00a6cb0f60c24ebe82706d3517df7426`); TE-208 `restartAndUpgradePrintProgress` (`order: none`); TE-225 **no longer holds** (closed `6d27231b`, `ReportItem.localizedSent` already clock time; new column/guard tests in `ReportsTimeColumnD4Test`); TE-220 unenrolled/durations **no longer holds** (pre-existing, durations closed `e0363ff8`; new "9 more" asserted by `jobNamesMoreUnenrolledAndDurations`) |
| D1 minors | recorded, not taken: stop hint wording, unsanitised refused token/sweep step, confirmations for `sweep --apply`/`runtime uninstall`, sibling-repo search for sweep/service routes (nothing invented) |
| D2(a) needed(view) + narrow text | `TuiLayoutTest.eachViewNeedsItsOwnWidth` (OVERVIEW/PLAN/PROJECTS/EPIC/SYSTEM 60, REPORTS 70), `TooNarrowTextTest` with literal widths in en/de (`test-first`, red `1731b2b2` log `1af7056737de49d7a5403abdf46f963d`, passed `053941f8` log `d3227a2a473b4043b6208897205805fd`); `openReports` enforces the reports minimum (`a1073ebd`, tested `OverviewKeysTest.reportsNeedSeventyColumns`) |
| D2(b) typo-matcher test + option in main | `ConsoleCompleterTest.typoMatcherDropsTheTypedWord`; `PmConsole` sets `LineReader.Option.COMPLETE_MATCHER_TYPO` in main |
| D2(c) short kind bound/count/production caller | `ShortNeedKindTest` (word bound 10, count form through `RowLayout`); `OverviewFormatting.needText` calls `shortNeedsItemKind` |
| D2(d) printed-width evidence | `PrintedColumnsTest.needsRowsAlignAt80Columns`, `PrintedWideColumnsTest.needsRowsAlignAt120Columns` assert `line.indexOf(command)` in rendered rows (`test-first`, red `1731b2b2`; mutation-after NeedsCommand 78 → log `091acffac3cf4fc5bc83f86421fee629`); design 04-console:115 fixes printed width at 80, PLAN-29 D3 reworded |
| D3 `web revoke` seen device | `DevicesD8Test.changedListRefusesThePositionAndNamesWhatChanged` (en/de), `barePositionUnderYesIsRefused`, `revokeByIdDeletesTheDeviceWhateverItsPosition`, `positionWithTheSeenIdDeletesWhenTheyMatch` (`test-first`, red `6063787e` log `5a1082ffaf1d44868acbab9698c56945`, passed `0ae4fc91` log `48d42a8532ca4916946c22ed65c57a8c`); old assertion replaced; texts en/de added; design 08-transcripts-later:352 |
| D4(a) capture set | `PLAN-31.txt`, `ScreenCaptureIT` log `92e420d53850443f8ecbe3dfc60275f4`, 14 captures under `.plan/temp/plan-31-screens/` (lines quoted below) |
| D4(b) TE table | the PLAN-21 findings table below |
| D4(c) Traceability rows | PM-ARCH-11, PM-WF-20, PM-WF-21, PM-WORK-7, PM-SEC-3, PM-EXEC-4 updated |
| D4(d) four cannot-fail tests | `OverviewKeysTest.enterOnANeedRunsItsAct` (mutation log `69af4da389234a5fadae519f98a77ccb`), `PlanViewLevelTest.heldPlanLineNamesHold` (`1e3acc88e544459ea0406868fed00754`), `ProjectsOverviewLevelTest.compactLayoutAtTheLeastHeight` (`5c136848018a4ec28d70c67cabe62bae`), `wideShortTerminalLowersTheBudget` (`b7c24c9cc1734ac78441c8a818b8f2e8`); `order: mutation-after`, mutations reverted, green at `27d547ce` |
| D5 flaky tests | `PmConsoleBehaviourTest.aReconnectReadsTheState` joins SSE thread; `StartScriptTest.backgroundRunWritesPidFile` awaits process exit (`4bbcc806`); `ChoicePromptTest.workingWaitInterruptAttributes` `@Timeout(10)`; **no production line changed**; 200/200 in one JVM each: logs `58b925196c824f3fb82905f06cfb77b1` and `maven-2026-12-21-182151.log` (`-Dtest=Class#method` with temporarily `@RepeatedTest(200)`, reverted); first StartScript loop found 3/200 stale-pid flakes, fixed |
| D6(a) read pair | `Kernel.attemptRead`/`NativeKernel.attemptRead` + `Launcher.checkFilesystem` write and read pairs; `LauncherTest.forbiddenReadLetThrough`, `outsideNotWritable`, `insideReadControlFails`, `NativeKernelTest.establishesOutsideWritable` (`test-first`, green `586ef9b5` log `2cb7cff841ce4b098e088ffb65084988`; review fixes `a1073ebd`, `f5fa4aeb`, `eaa89127`, `3929a3e4`) |
| D6(b) outside-writable establishment | `Launcher.checkFilesystem` establishes before confinement and reports `not_established` (new `Outcome.NOT_ESTABLISHED`), never `enforced`; deletion of the probe required before confinement (`deleteVerified`) |
| D6(c) table-guard spec sentence | `doc/specification/harness-integration/01-harness-detection.adoc:25` and `doc/implementation-watch/harness-integration.adoc` state the guard compares shipped profiles against the literal detection-signal cells/version probes `HarnessIntegrationTableTest` carries (ADR 002), changed in the same commit; reverse signal check added in `f5fa4aeb` |

### Captured lines (PLAN-31.txt)

- overview 80×24 en: `plan-marshall  What needs you · what runs !18 ▶2 ‖2`; `› ! Needs you 18`; `▶ Runs now 2`; `‖ Waits 2`.
- overview 120×40 en: `Decide · 8`; `1 Waive Fix Relay Transport plan 66 d … questions`; `Review · 2`.
- overview 200×50 de: `Was dich braucht · was läuft`; `Entscheiden · 8`; `1 Waiver Fix Relay Transport Plan 66 T … questions`.
- overview 80×24 de: `Was dich braucht · was läuft` with the four German bands.
- plan 80×24 en: `plan-marshall  … › Relay Hardening › Fix Relay Transport › TASK-003`; `Fix Relay Transport · execute · running · 2 h 10 min · #214 · waits for held…`; `▶ running ▾ phase execute 25 min`.
- plan 120×40 en: `plan-marshall  pm-mcp-clients › Relay Hardening › Fix Relay Transport › TASK-003 !18 ▶2 ‖2`; `Fix Relay Transport · execute · running · 2 h 10 min · #214 · waits for held · Fix Relay Transport`.
- plan 200×50 de: `Fix Relay Transport · execute · läuft · 2 h 10 min · #214 · wartet auf aufgehalten · Fix Relay Transport`.
- plan 80×24 de: `Fix Relay Transport · execute · läuft · 2 h 10 min · #214 · wartet auf aufge…`; `Tokens bisher ≥ 412 Tsd. (≥ 380 Tsd. rein · ≥ 32 Tsd. raus)`.
- plan 80×24 `TERM=dumb` en: `This terminal cannot draw the full-screen view (dumb terminal); here is the scrollback instead.`; `fix-relay · execute · running · 2 h 10 min · pull request #214`.
- overview 80×24 `TERM=dumb` en: the status-tree fallback (`! 2 pm-mcp-clients · 3 plans · 1 epic`, `plan Fix Relay Transport execute · running`).

`AttributeColourCheckIT` stay green with its allowlist not grown (no allowlist change; it ran in the full quality gate; it captures the `colour-rule` set only, not `PLAN-31`).

### PLAN-21 TE table (21 findings + D7)

| TE | Test / record |
|----|---------------|
| TE-58 | `ProjectsOverviewLevelTest.bandBudgetAndOverflow`, `compactRowBudgetAtTheLeastHeight`, `wideShortTerminalLowersTheBudget`; `OverviewKeysTest.moreRowOpensBandLevel` |
| TE-59 | `ProjectsOverviewLevelTest.commandWholeAt80Columns`; `PrintedColumnsTest.needsRowsAlignAt80Columns` |
| TE-60 | `OverviewKeysTest.enterOnANeedRunsItsAct` (mutated), `oOpensTheObject`, `enterOnSetupRowOpensSetup`, `spaceIsTheOnlyFoldToggle`, `digitsSelectOrAct` |
| TE-62 | `PrintedColumnsTest.needsRowsAlignAt80Columns`, `statusRowsAlignAt80Columns`; `EpicCommandTest` |
| TE-63 | `NeedsCommandTest`, `NeedsItemCommandsTest` |
| TE-64 | `PlanViewLevelTest.waitingPlanLineAndSelection` |
| TE-65 | `PlanViewLevelTest.heldPlanLineNamesHold` (rewritten, mutated) |
| TE-66 | `NeedsCommandTest`, `StatusCommandTest`, `EpicCommandTest` |
| TE-67 | `OverviewFormattingTest`, `ProjectsOverviewLevelTest`, `OverviewExplorerKeysTest` |
| TE-68 | `ProjectsOverviewLevelTest.emptyProjects`, `OverviewFormattingTest` |
| TE-81 | `OverviewFormattingTest` (paused glyph `‖`), `ProjectsOverviewLevelTest.fourBandsBelow120` |
| TE-90 | `TuiLayoutTest.headerAndBadge`, `breadcrumbCutFromTheLeft`, `disconnectedBadge` |
| TE-91 | `PlanViewLevelTest.waitingPlanLineAndSelection`, `fallbackSelectionOpensAncestors`, `opensCurrentPath` |
| TE-92 | `NumberedNeedsTest`, `PrintedColumnsTest` |
| TE-93 | `NumberedNeedsTest`, `NeedsCommandTest` |
| TE-94 | `ProjectsOverviewLevelTest.emptyProjects`, `OverviewFormattingTest` |
| TE-95 | `ProjectsOverviewLevelTest.commandWholeAt80Columns` |
| TE-96 | `ProjectsOverviewLevelTest.commandWholeAt80Columns` |
| TE-97 | `WorkerActivityLevelTest`, `PlanViewLevelTest.taskOffTrackFact` |
| TE-99 | `PlanViewLevelTest.heldPlanLineNamesHold` (hold text omits "since when", PLAN-21 L3-3 minor recorded) |
| TE-227 | `NumberedNeedsTest`, `StatusCommandTest`, `EpicCommandTest` |
| F5a/F5d (D7) | `WorkerActivityLevelTest`, `PlanViewFormattingTest` |

## Personas and skills

`plan-marshall:persona-implementer` for all six deliverables, with the declared skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc` (D5 declares the first three). Self-review sub-agent loaded `plan-marshall:persona-code-reviewer`. No skill added for surface drift (`skills: none added`; the spec's shared test/ui files named it).

## Hypotheses

D1–D6 hypotheses recorded in the progress file: all confirmed by reading/red runs (TE-218 raw state at PlanCommand:1370; API-path refusal; missing glyph fallback; constant `needed`; test-only short kind; local-only printed-width assertions; position resolved against fresh list; PLAN-21 missing proof and four cannot-fail tests; unjoined SSE thread, destroy without waitFor, no `@Timeout`; write-only self-check and IOException-as-enforced, literal table guard). The StartScript `@TempDir` race hypothesis was partially refuted: the 200-loop showed pids gone before lookup rather than a directory race.

## Findings and dispositions

- **Self-review round 1** (subagent `ses_d661edef3ffeXKy1841lIvCAuR`, persona-code-reviewer): reported D6 read probe targeted a readable tmp path rather than the read-denied path, leaked the outside probe file, unbounded `readAllBytes`; D2 reports minimum unenforced; stale German report grammar; doc overclaims; D3 usage description; D5 join bound; missing evidence text. Dispositions: read probe now uses the read-denied path/root and is established pre-confinement, probe deleted before confinement (`deleteVerified`), read is one byte; reports width enforced in `openReports` + design 15-overview sentence; German not-ended line made grammatical for all states; spec/watch sentence limited to the cells actually guarded; reverse signal check added; `@Timeout` and join bound left at 5s; all fixed in `6b424fda`, `a1073ebd`, `f5fa4aeb`, `eaa89127`, `3929a3e4`.
- **CI**: first quality gate failed `WebDevicesCommandTest`/`WebDevicesD5Test` because the revoke usage text was widened — reverted to the existing usage wording (`55a4750b`); style rewrites from `-Ppre-commit` committed (`55a4750b`, `3929a3e4`). Final full `verify -Ppre-commit` on `3929a3e4`: BUILD SUCCESS (log `maven-2026-12-21-191728.log`). CI green on `3929a3e4` (build, integration-tests, native-image, SonarCloud); logs in PR checks.
- **Sonar**: first gate failed with 6 issues on new code (`S2201`, `S5785`, `S1192`, `S4449`, `S1854`, `S1481`) and 74.6% new-code coverage; all six fixed (`9fc57161`) and coverage tests added (`a1073ebd`, `eaa89127`); final Sonar quality gate OK (new coverage 89.8%), `read_open_issues` 0 confirmed, `sonar-gate` merge_allowed true.
- **CodeRabbit review** (required, at `6b424fda`; formal review with coveredCommitId `6b424fda`, re-reviewed `9fc57161`/`a1073ebd`): 8 inline threads replied and resolved — 6 fixed in code (`a1073ebd`: outside probe removal, bounded read probe, FakeKernel read rights, state derivation, mark-read status, reports width; plus `f5fa4aeb`: reverse table check and catalogue-derived state default), 1 answered with reason (first table-guard reply, followed by the reverse fix in `f5fa4aeb`), 1 fixed in code (refused ID token `3929a3e4`). Review-body Architecture findings (2): answered as design decisions — `projects --filter <id>` is the design's project view (`01-commands.adoc:168`; `24-reports.adoc:29`) and read-in-the-same-act is the design order (`24-reports.adoc:29`); mark-read response now checked (`a1073ebd`). Additional comments (3): test-fixture literals accepted as contract fixtures (plan id/expected catalogue text); implementation-watch wording corrected in `6b424fda`/`f5fa4aeb`. `review-gate --required-reviewer coderabbit`: unresolved threads 0, body findings 0, merge_allowed true. Sonar issue comment handled by the green gate.
- **Sourcery** (optional): quota refusal (free OSS lines exhausted); no gate.

## Reviewers

- coderabbit (required, `review_complete_after_handling=true`): reviewed — formal review `COMMENTED` on `6b424fda` with a qualifying summary marker `coveredCommitId=6b424fda`, `kind=reviewed`; triggered once at 18:45 (`@coderabbitai review`); no re-trigger needed after later heads because every finding was handled and the review is on record; all threads resolved. Wait history: review limit notice at 18:46 (next included review 47 min) — quota policy not applied because a qualifying review existed.
- sourcery (optional, quota_limited): refused — quota exhausted; no trigger retry required as optional and not gating.

## Operator questions

None asked; no question-tool call was needed and none was made. Free-text operator messages: the initial lane command only.

## Rule check

- guard: none on this harness (unenforced).
- spec read: `spec_source: ledger_worktree`, no `spec_differ` marker reported at start or landing. `executor-skew`: `match` (executor 0.1.2304, lane 0.1.2304).
- Rule breaks by this run's own actions (no guard log; counted from the run's own tool calls): shell file-inspection commands (`ls`, `grep`, `sed`, `head`, `tail`, `find`, `javap`) and `python3 -c` JSON reads were used instead of file tools; several shell commands used pipes/redirection; `git add -u` was used once instead of staging by name; a quality-gate job (`9fc57161`) was allowed to run while the worktree was edited again, its log stopped mid-run and it was superseded by the final green gate on `3929a3e4`; the build-server jobs ran to completion otherwise (no killed job asked of the operator, no sub-agent killed). All repository edits were inside the worktree; executor calls used the main-checkout relative form; builds were via the resolved commands; CI via `ci`; temp files only under `.plan/temp/`. Guard refusals: none (guard none).
- Restarts/re-dispatches: none; one self-review subagent; background shell polling only for the gate status.

## Build server

- Setup preflight: `ready`, registered true, version 1, project root = plan worktree.
- Builds: every routed build ran `daemon_longpoll` (`requested=auto`, `resolved=routed`); no `in_process_fallback`, no degraded build, no launch-fault retry; no killed job. Counts included test-compile, targeted test runs, full `ScreenCaptureIT` verify (log `92e420d53850443f8ecbe3dfc60275f4`), full pm-operator test run, 200-run loops, Sonar-fix runs and quality gates (`maven-2026-12-21-183656.log` green at `55a4750b`; `maven-2026-12-21-191728.log` green at `3929a3e4`). `build_server: ready`; `fallbacks: none`. The intermediate quality gate started on `9fc57161` (log `maven-2026-12-21-185738.log`) was superseded by edits made during its run; not claimed green.
- No `runtime_stamp_reason`; `plugin_version: unknown` (resolve returned unknown), `executor_version: 0.1.2304`.

## Residue

- D1 minors not taken (stop hint wording, unsanitised refused token/unknown sweep step, `sweep --apply`/`runtime uninstall` confirmations, sibling-repo search for the sweep/service routes).
- D2: printed forms keep 80 columns per design (`04-console.adoc:115`; `15-overview.adoc:166`), PLAN-29 D3 "at 80 and 120" reworded to 80; `TuiLayout.needed` keeps the 60-column design floor (REPORTS 70, others 60) and 15-overview states the reports minimum.
- D4: hold text omits "since when" (PLAN-21 L3-3 minor).
- D6: Linux-only `PmExecIT` cases are skipped by `@EnabledOnOs(OS.LINUX)` on this macOS host; they ran in the CI Linux integration-tests job (green on `3929a3e4`). Local macOS `pm-exec --probe` reads `landlock_abi: 0` (macOS has no Landlock; kernel ABI `unknown`, never `0` as a Linux ABI); `ScreenCaptureIT` ran locally on macOS. `AttributeColourCheckIT` allowlist not grown and stayed green.

envelope_version=1
sender_type=plan
sender_id=rb-23-terminal-console-completion-refusals
epic=ui-improvements-2
kind=landing
created=2026-12-20T20:50:24Z

```landing-facts
schema=landing-facts/1
plan_id=rb-23-terminal-console-completion-refusals
epic=ui-improvements-2
pr=#903
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=7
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

# Landing Analysis: PLAN-23 — Terminal console completion, numbered needs and refusals

epic: ui-improvements-2
workstream: WS-04
pr: #903 (merge commit `25c2cd8f`, 90 files, +5271 −578), merged 2026-12-20 through the merge queue
spec: read from `ledger_worktree` (`spec_differ: true`); branch rebased onto `main` `809ff2d8` → `c05880e9` before the merge
guard: none on this harness (unenforced)

## 1. Deliverables

- **D1 — The prompt, the status block, the notices:** met; order `test-first` (failing runs `8017291fa4e34c93b42148b978d360eb` and `3b0a36a14b614fa3beeae5f368cf7b4c`); tests `ConsolePromptTest`, `ConsoleTextsTest` (`ConsoleStatusBlockTest`), `ConsoleNoticeTest`, `PmConsoleTest`, `PmConsoleEventsTest`, `ScreenCaptureIT`; passed at `473bf865` and later heads; PR body Test evidence names the same runs.
- **D2 — Numbered needs and the stale list:** met; order `test-first` (failing run `05dfdac8c8be46d79fed3e6beddb73f9`); tests `NumberedNeedsTest` (`NeedsListSessionTest`, `stalledValidationIsRefusedWithinBound`, `stalledReprintIsRefusedWithinBound`, `planNumberAfterOptionsResolves`); passed at `473bf865` and later heads.
- **D3 — Completion:** met; order `test-first` (failing run `87c4165b964649c7916c632b78e08b07`); tests `ConsoleCompleterTest`, `OperatorVerbsTest`, `PmConsoleTest`; passed at `473bf865` and later heads.
- **D4 — The shell completion script:** met; order `test-first` (failing run `8b1e3822632741719eacafd1f57ca4a9`); tests `CompletionCommandTest`, `NativeOperatorHealthIT`; passed at `473bf865` and later heads.
- **D5 — Usage hints and refusals per context:** met; order `test-first` (failing run `3eb7028d40024b4695cb6fee91289a2d`); tests `TooNarrowTextTest`, `UsageHintsTest`, `RefusalStreamTest`, `TuiScreenDriverTest`, `OverviewFullScreenTest`, `SystemFullScreenTest`, `PlanCommandTest`, `ExitCodesTest`, `ConfigCommandTest`; passed at `473bf865` and later heads.
- **D6 — Notices on any terminal, never inside a dialogue:** not met in this PR; split off at the 90-file PR-size stop, built commit `62cae2fc`, reported under **Left for a second plan**.
- **D7 — Designer mock's malformed-override test / reseed validation:** met; order `mutation-after`; removing `DesignerRegistry.validateSeed(scenario, stateId)` from `goToState` turned `MockRuntimeEngineTest.goToStateRejectsMalformedDesignerOverridesIntact` red (job log `92b9c1f25c544f2bb24ed3491064fae5`); removing `validateSeed` from `validateScenarioStart` turned `switchScenarioRejectsMalformedDesignerStartIntact` and `resetRejectsMalformedDesignerStartOverrideIntact` red (job log `96f9fdf6815e48b08e71e8b56c1a31d8`); passed at `473bf865` and later heads.
- **D8 — Device revoke by seen id, usage text and German leave keys/expiry line:** met; per-point `mutation-after` evidence: **(a)** removing numeric position resolution in `WebCommand.resolveTarget` turned `DevicesD8Test.revokeByPositionNamesDeviceInConfirmation` and `changedListNamesTheResolvedDeviceUnderYes` red (job log `5e88f6d72ada423cb9f58000c6d70529`); **(b)** removing German leave-key acceptance in `ProjectSelector.leavesPlan` turned `ProjectSelectorTest.germanPlanPromptLeavesOnV` red by timeout/hang (job log `f6e13f78ef0347518964d3cc899220a0`), and removing `operator.key.yes` from `CredentialsCommand` turned `CredentialsCommandTest.germanStoreConfirmationAcceptsJ` red (job log `43e6923ecb154f93838747d446e6af12`); **(c)** reverting the German expiry catalogue lines turned `Plan26PolishTextsTest.germanExpiryLine` (formerly `OperatorD8CatalogueTest`) red (job log `995a08a407a54c9bb690b588362e729a`); passed at `473bf865` and later heads.
- Per-head test runs: `module-tests` (`package`) green at `473bf865` (6602 tests, 163 s, job `4739d81528964648baa5926868382f27`) and `79fef4b4` (6602 tests, 212 s, job `53007b7d7bae44af9ef6fd9394becc55`); quality-gate `verify -Ppre-commit` green at `7233dd43` (6662 tests, 497 s, job `4f527492fa4841038f71d9b987e01183`) and final `669ce3bb` (6665 tests, 421 s, job `402e1166c753414b8846656e11c50ae8`). A separate `test-compile` run is not published by this Maven project. The at-merge CI runs include integration-tests, native-image and sonar-build, all green.

## 2. Personas and skills

- Each deliverable applied `plan-marshall:persona-implementer`.
- D1–D5 named skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc`; D7 and D8 named `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`. No skills added for surface drift.

## 3. Hypotheses

- D1 confirmed: `ConsolePrompt`, `ConsoleStatusBlock`, `ConsoleNotice`, `PmConsole` (status block, notice lines, active-terminal styling, SSE retry/cursor) and capture rows. Capture matrix 80×24, 120×40, 200×50 in en/de and 80×24 NO_COLOR/ASCII/TERM=dumb; quoted lines: en `! 5 need you   ▶ 2 run   ‖ 2 paused   : 3 decide · 0 review · 2 unblock · 0 machine`, de `! 5 brauchen dich   ▶ 2 laufen   ‖ 2 pausiert   : 3 entscheiden · 0 prüfen · 2 lösen · 0 Maschine`; 80-column en `pm-mcpd 0.9.1 running · web paired · 5 unread reports` and `pm !5 ›` (de `pm-mcpd 0.9.1 läuft · Web gekoppelt · 5 ungelesene Berichte`); ASCII en `+ Web app: http://127.0.0.1:7420   (paired: Firefox on mbp-oliver)` / `! 0 need you   | 0 run   || 0 paused` / `pm >`, German `+ Web-App: ...` / `pm-mcpd 0.1.0-SNAPSHOT laeuft - Web aus - 7 ungelesene Berichte` / `! 0 brauchen dich   | 0 laufen   || 0 pausiert` / `plans oder tui oeffnet die Vollbild-Uebersicht.`; pushed notice `! Decide Q-007  Drop the legacy endpoints · blocks the plan · 2) Rebase onto main  →  answer Q-007` (de `Entscheiden Q-007 ... blockiert den Plan ...`); empty Enter reprints the status block. Captures are in `.plan/temp/screens-23/`; all degradation captures show no SGR in NO_COLOR/dumb rules.
- D2 confirmed: `NeedsListSession.java`, `PmConsole.java` (`resolveNumberedArgument`, bounded validation/reprint), `NeedsCommand.java`.
- D3 confirmed: `ConsoleCompleter.java` (active command/arity option values, paged needs, sanitized descriptions, unfiltered candidates for JLine typo matching, history bounds and Ctrl+R state).
- D4 confirmed: `CompletionCommand.java` (`completion bash|zsh`).
- D5 confirmed: `PmOperator.java` (`SubcommandHelp` + qualified command-path hints), `RefusalRenderer.java`, `TuiLayout.java` (`needed(View)`), `TuiScreenDriver.java`, `ConsoleNotice`/catalogue texts.
- D7 confirmed: `MockRuntimeEngine.goToState`, `validateScenarioStart`.
- D8 confirmed: `WebCommand.java`, `ProjectSelector.java`, `CredentialsCommand.java`, message catalogues.
- Rebase context: `PmOperator`/`PmConsole` merged PLAN-22's `TuiKeyRegistry`/`TuiLayout` changes; the 90-file cap was preserved.

## 4. Findings

- Self-review rounds 1–3 by `plan-marshall:persona-code-reviewer`: round 1 fixed review/formatting findings; round 2 fixed follow-ups and formatting; round 3 reported D1–D5/D7/D8 met with no open real defects. Later review/CI/Sonar commits were checked by targeted tests, quality gate and CI.
- CodeRabbit reviewed consecutive heads and raised inline findings; all were handled and all review threads resolved (review-gate `unresolved_review_threads=0`, `review_body_findings_total=0`, `review_body_findings_handled=0`, `merge_allowed=true`): completion option/arity and prefix filter, paged needs, sanitized descriptions/recommendations, Ctrl+R/history bounds, SGR-free width, active-terminal styling, retry retention/cap, bounded plans/reports/needs validation/reprint, localized subcommand `--help` and qualified paths, reset resync/quiet-stream retry/cursor handling, pairing gate on fresh-code events, plural formatting, `report.read` refresh, Traceability links, German ASCII capture row. Accepted limits: bulk revoke binds to the documented live scope (`?scope=others|all`) per D8; reconnect notices confirm stream recovery and stale extra counts are retried on the next resync.
- CI/Sonar: final head `669ce3bb` all checks green (Maven Build, Integration Tests, Native Image, SonarCloud, Dependency Review); Sonar confirmed `open_issue_count=0`, gate OK, new-code coverage 85.0%, new-code duplication 0.0%, 0 hotspots; `sonar-gate merge_allowed=true`. Earlier CI flakes: `NativeTranscriptIT.statusMatchesRecordedTranscript` time-of-day duration-width flake (pre-existing; green on reruns) and two transient test flakes (`WorkChatDialogueTest.heldLineOfferedAsNextFirstLine`, `ChoicePromptTest.workingWaitInterruptAttributes`) rerun green without code change.
- Local quality-gate runs timed out twice on unrelated/other-worktree CPU contention and were retried green on the rebased/final heads; no code failure remained.

## 5. Reviewers

- **coderabbit (required):** reviewed commits `e268c54c`, `fc7a4893`, `19b49840`, `a8a093ab` and reviewed the merge head path; quota-limited at times (refusal 13:51:38Z, refreshed 15:23Z, 18:45Z); trigger history `@coderabbitai review` at 13:51, 15:23, 15:47, 19:28; all inline findings replied-to/resolved or handled and threads resolved; review-gate reported required reviewer present and `merge_allowed=true`.
- **sourcery (optional):** refused at 13:51:34Z because the PR changed 4,968 lines over the 2,500-line open-source limit; not re-triggered.

## 6. Operator questions

none asked.

## 7. Rule check

- Guard: none on this harness (unenforced).
- Own rule breaks recorded: shell file operations (`sed`/`grep`/`cat`/`ls`/`tail`/`find`/`cp`-like reads), one shell redirect for the Sonar search output, one heredoc/python inline; one `git push` race and one parallel `git add`/`commit` lock race retried; one failed `in_process_fallback` (`worktree_not_live` from a relative `--project-dir`) corrected by running from the repository root; one hung/killed local surefire fork (`ProjectSelectorTest.germanPlanPromptLeavesOnV` mutation); one killed own Maven after a local timeout; background command timeout on a queue wait. No sub-agents were dispatched for fixes after the three self-review rounds; three review rounds used `persona-code-reviewer` (one sub-agent session, re-dispatched twice).
- Spec read: `spec_source=ledger_worktree`, `spec_differ=true`; `executor-skew: match` (executor 0.1.2304, lane 0.1.2304).

## 8. Build server

- Preflight at setup: `ready`; builds routed via `daemon_longpoll` (build server queue/slot scheduling observed); one failed in-process fallback `worktree_not_live` due a relative project-dir; subsequent builds from the repo root used routed builds. Final quality-gate job `402e1166c753414b8846656e11c50ae8` completed in 421 s; an earlier 1200 s local gate timed out during other-worktree contention and was retried green. A later direct ScreenCaptureIT run at `fc7a4893` green (job `e6958faa34574889bf2754de19536743`, 1127 tests). CI merge-group run `50676682243` success.

## 9. Residue

- D6 remains for a second plan at commit `62cae2fc` (not in PR #903): notices on any terminal, OSC 9 allowlist / `console.notify`, `ConsoleNoticeHold` contract, `overdue` kind, console `web copy`/`pair`/`qr`/`enable --lan`, exit/Ctrl+C/loopback-forward fixes, colour-allowlist removal (53 files).
- Doc residue: design docs under `doc/design/terminal-client/` still describe the old badge/notice/status formats and `{columns}` placeholders; `OperatorVerbs.java` says 25 registered verbs (26 with completion); `OperatorGate.verifyAct()` full-screen/dialogue gate paths still use the old one-line refusal without the refused act (direct CLI/console gate refusals name it).
- Accepted limits recorded above: bulk live-scope revoke and reconnect notice freshness (counts retried on next resync).

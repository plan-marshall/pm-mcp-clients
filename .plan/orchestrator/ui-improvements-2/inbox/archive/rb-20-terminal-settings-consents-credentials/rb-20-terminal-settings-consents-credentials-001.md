envelope_version=1
sender_type=plan
sender_id=rb-20-terminal-settings-consents-credentials
epic=ui-improvements-2
kind=landing
created=2026-12-18T16:12:08Z

# Landing report — PLAN-20 Terminal settings, consents, credentials and devices

```landing-facts
schema=landing-facts/1
plan_id=rb-20-terminal-settings-consents-credentials
epic=ui-improvements-2
pr=#885
merge_state=merged
cleanup_owed=false
deliverables_total=8
deliverables_done=8
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high,muse-ember-1.1-free/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

Guard: `guard: none on this harness (unenforced)`.

## 1. Deliverables

Per Done-when the full test-first/mutation-after record and PR-body location are in the PR #885 Test evidence section; all 8 deliverables are met.

- **D1 `--project` on aspects and `.`** — met. Test-first: failing run `b90954dd` output `eb5ba1fa09284c5cbf0d9bca95b3418a`; passed at `a031dd1c`. Tests: `ProjectSelectorTest.projectDotResolvesByGitTopLevel`, `projectDotOutsideEveryEnrolledProjectIsRefused`, `projectDotResolvesFromLinkedWorktree`, `projectDotResolvesByRemoteName`, `planQuestionOffersTheLivePlans`, `planQuestionOffersOnlyTheNamedProjectsPlans`, `projectDotAndPlanQuestionCombine`, `planQuestionStopsWithoutATerminal`; `ConfigAspectProjectTest.projectLevelAspectAcceptsProject`, `machineOnlyAspectRefusesProject`, `projectQuestionOffersTheEnrolledProjects`. Commits `b90954dd`, `a031dd1c`.
- **D2 Current values and non-interactive runs** — met. Test-first: failing run `0a97d552` output `68c18be12eb64e2cbeef87dffe3f9b9c`; passed at `d6d32e74` / `95c9ada4`. Tests: `ConfigAspectValuesTest.eachAspectPrintsEffectiveValuesAndSource`, `planDefaultsShowsLabelledCurrentValues`, `yesRunPrintsWhatChanged`, `noInputStopNamesStateAndAnsweringOption`, `documentsWithoutModeAndTerminalDoesNotWrite`. Commits `0a97d552`, `95c9ada4`.
- **D3 Credentials** — met. Test-first: failing run `41573e45` output `f346ad2615ce429fafae9e122c72caf4`; passed at `322ab3d1` / `0b53ad95`. Tests: `CredentialsVerbsTest.confirmationStoresOnlyOnYes` (n, q, ?, empty), `confirmationStoresOnYes`, `confirmationAtEndOfInputStoresNothing`, `removeSaysRemoved`, `credentialsHeaderIsFramed`, `setAsksTheKind`, `verifyRunsTheProviderCheck`, `verifyRefusesWrongReportedKey`, `verifyRequiresAPositiveResult`, `verifyUsesTheProjectScope`, `rotateSendsTheProjectScope`, `migrateRunsTheStoreAsp`, `expiredTokenIsMarkedWithWarning`, `credentialHeaderExpiryBranches`; `SecretReaderTest.readsWithoutEchoOrMask` and `CredentialsVerbsTest.noLengthEchoOnTheCredentialsPath` are regression guards for TE-44 passing at the plan-start head. Commits `41573e45`, `0b53ad95`.
- **D4 Consents** — met. Test-first: failing run `abfb99b9` output `5c527334bee1427fabee0b8050712cdc`; passed at `44fd16a7` / `af713489`. Tests: `ConsentWithdrawTest.withdrawalSaysMachineWideAndNamesConsequence`, `interactiveConfirmationAsksToWithdraw`, `consentsListReAsksAndReturns`, `consentConflictNamesCurrentValue`. Commits `abfb99b9`, `af713489`.
- **D5 Web devices** — met. Test-first: failing run `f36651e9` output `6a2aee20024940eab95a4887679f804a`; passed at `49189e77` / `df9f814f`. Tests: `WebDevicesD5Test.listShowsIdsAndActOnOneLineEn`, `listShowsActOnOneLineDe`, `revokeByPositionUsesListedDevice`, `revokeByFullIdAccepted`, `revokeByUnknownPositionRefusedWithUsage`, `interactiveOptionNotOffered`, `germanDeviceRowsUseCatalogueWords`; `WebDevicesCommandTest` listener/revoke/action coverage. Commits `f36651e9`, `df9f814f`.
- **D6 `config` screens and texts** — met. Test-first: failing run `8747b90f` output `5ba36a90239c47228d6652dfb83b9d1c`; passed at `810acaf7` / `3f7fa4a3`. Tests: `ConfigScreensTest.harnessDefaultNeedsYes`, `documentsConfirmationAndCatalogueText`, `documentsPromptOffersOthersAndReAsks`, `settingsListReAsksAndReturns`, `germanConfigLocalizesSummaries`, `germanSettingsPromptUsesGermanLeaveKey`, `settingsScreenPrefixAndGroups`, `germanSummariesLocalizeAllShapes`, `documentsConfirmReAsksAndGermanBackKeeps`, `pilotTextIsAStatement`; transcript tests. Commits `8747b90f`, `3f7fa4a3`.
- **D7 values in every dialogue, proposal survives Enter, mock serves catalogue states** — met. Test-first/mutation-after: failing run `1c88a28c` output `0342f277` / `234e6d80`; passed at `2c6e9fc2` / `5d4eafeb`. Tests: `DialogueSourceTest` project typed values/link guard, `AspectRunSourceTest` choose/send/body/link guard, `DialogueDefaultsTest` enum/toggle/optional defaults, `StateDialogueTest` optional skip, `OnboardingScenarioTest` catalogue ids and recorded first-run body; web `ConsentScreen.test.ts` for the remembered-only consent path added in review fix `d1009d04` / `1211be48`. Commits `1c88a28c`, `5d4eafeb`.
- **D8 secret, consent and working wait cannot fail open or hang** — met. Test-first/mutation-after: failing run `859f8dc4` output `03cef197`; passed at `7258a2d0` / `57c45c9a`. Tests: `SecretReaderTest.endOfInput`, `emptyEndOfInput`, `ioErrorClearsBuffer`, `readsWithoutEchoOrMask`; `DialogueSafetyTest` secret names/consent-no-kind/working-wait exits/backoff/Ctrl+C/echo-off; `StateDialogueTest.workingStateWaitsWithoutATimeLimit`, `ctrlCLeavesWorkingStateAndReentryResumes`; `EntryFlowTest.dialogueStopDoesNotGoOnToWebConsent`. Commits `859f8dc4`, `57c45c9a`.

### TE table (34 findings)

| TE | Disposition |
|---|---|
| TE-09 | `ConfigAspectProjectTest.projectLevelAspectAcceptsProject`, `machineOnlyAspectRefusesProject` |
| TE-10 | `ProjectSelectorTest.projectDotResolvesByGitTopLevel`, `projectDotOutsideEveryEnrolledProjectIsRefused`, `projectDotResolvesFromLinkedWorktree`, `projectDotResolvesByRemoteName` |
| TE-13 | `ConfigAspectValuesTest.planDefaultsShowsLabelledCurrentValues`, `eachAspectPrintsEffectiveValuesAndSource` |
| TE-14 | `ConfigAspectValuesTest.yesRunPrintsWhatChanged`, `eachAspectPrintsEffectiveValuesAndSource` |
| TE-15 | `ConfigAspectValuesTest.noInputStopNamesStateAndAnsweringOption` |
| TE-16 | `CredentialsVerbsTest.confirmationStoresOnlyOnYes`, `confirmationStoresOnYes` |
| TE-17 | `ConsentWithdrawTest.interactiveConfirmationAsksToWithdraw`, `withdrawalSaysMachineWideAndNamesConsequence` |
| TE-18 | `ConsentWithdrawTest.withdrawalSaysMachineWideAndNamesConsequence` (machine-wide text built; project-scoped consent listing is the plan-recorded leftover, not built) |
| TE-19 | `WebDevicesD5Test.listShowsIdsAndActOnOneLineEn`, `revokeByPositionUsesListedDevice`, `revokeByFullIdAccepted` |
| TE-20 | `CredentialsVerbsTest.removeSaysRemoved` |
| TE-23 | `ProjectSelectorTest.planQuestionOffersTheLivePlans`, `planQuestionOffersOnlyTheNamedProjectsPlans`, `projectDotAndPlanQuestionCombine`, `planQuestionStopsWithoutATerminal` |
| TE-32 | `ConfigScreensTest.harnessDefaultNeedsYes` |
| TE-33 | `ConsentWithdrawTest.withdrawalSaysMachineWideAndNamesConsequence` |
| TE-34 | `WebDevicesD5Test.revokeByPositionUsesListedDevice`, `WebDevicesCommandTest.directRevocationAsks` |
| TE-35 | `WebDevicesD5Test.interactiveOptionNotOffered`, `listShowsActOnOneLineDe`; `WebDevicesCommandTest.plainListEndsWithActOnOneAndHasNoInteractiveOption` |
| TE-36 | `ConfigScreensTest.documentsConfirmationAndCatalogueText` |
| TE-37 | `ConfigScreensTest.documentsConfirmationAndCatalogueText` |
| TE-38 | `ConfigScreensTest.documentsPromptOffersOthersAndReAsks` |
| TE-39 | `ConfigAspectValuesTest.documentsWithoutModeAndTerminalDoesNotWrite` |
| TE-40 | `ConsentWithdrawTest.consentsListReAsksAndReturns`, `ConfigScreensTest.settingsListReAsksAndReturns` |
| TE-41 | `ConsentWithdrawTest.consentsListReAsksAndReturns`, `ConfigScreensTest.settingsListReAsksAndReturns` |
| TE-42 | `ConsentWithdrawTest.consentConflictNamesCurrentValue` |
| TE-43 | `CredentialsVerbsTest.credentialsHeaderIsFramed` |
| TE-44 | no longer holds — SecretReader no echo/mask cured at plan-start head by PLAN-19; regression guard `CredentialsVerbsTest.noLengthEchoOnTheCredentialsPath` and `SecretReaderTest.readsWithoutEchoOrMask` pass at the head the plan starts from |
| TE-45 | `CredentialsVerbsTest.setAsksTheKind` |
| TE-46 | `CredentialsVerbsTest.verifyRunsTheProviderCheck`, `verifyRequiresAPositiveResult`, `verifyRefusesWrongReportedKey`, `migrateRunsTheStoreAsp` |
| TE-47 | `WebDevicesD5Test.listShowsIdsAndActOnOneLineEn` (asserts listener-off not offered while off); `WebDevicesCommandTest.plainListEndsWithActOnOneAndHasNoInteractiveOption` |
| TE-48 | `WebDevicesD5Test.revokeByPositionUsesListedDevice` (asserts no `web pair issues a new code` on ordinary revoke) |
| TE-49 | `WebDevicesD5Test.germanDeviceRowsUseCatalogueWords`, `WebDevicesCommandTest.listsDevicesNonInteractively` (lan fixture) |
| TE-50 | `CredentialsVerbsTest.expiredTokenIsMarkedWithWarning`, `credentialHeaderExpiryBranches` |
| TE-51 | `ConfigScreensTest.germanConfigLocalizesSummaries`, `germanSummariesLocalizeAllShapes` |
| TE-52 | `ConfigScreensTest.pilotTextIsAStatement` |
| TE-53 | `ConfigScreensTest.germanSettingsPromptUsesGermanLeaveKey` |
| TE-56 | `ConfigScreensTest.settingsScreenPrefixAndGroups` |

### Screen captures (read and quoted)

ScreenCaptureIT `PLAN-20` captures are under `.plan/temp/plan20-screens/` (80×24, 120×40, 200×50 en/de for config overview, consent withdraw, documents confirm, credentials rotate, web devices list/revoke, roles.speech and providers.credentials; 80×24 NO_COLOR, ASCII and TERM=dumb for the degradation set). The 120×40 and 200×50 captures carry the same lines (the overview lines at 200×50 are identical to 80×24; see `PLAN-20-config-overview-200x50-en.txt` and `...-120x40-en.txt`). Quoted lines:

- `PLAN-20-config-overview-80x24-en.txt`: `Settings · How this machine is set up`; `1) Language              English, models English`; `3) Models                4 models on 2 harnesses`; `4) Roles                 31 roles`; `8) github                GitHub · fine-grained · ⚠ expires in 9 days`; `Open: 1-13   q) leave   ?   ›`.
- `PLAN-20-config-overview-80x24-de.txt`: `Einstellungen · Wie diese Maschine eingerichtet ist`; `1) Sprache                 Englisch, Modelle Englisch`; `3) Modelle                 4 Modelle auf 2 Harnesses`; `4) Rollen                  31 Rollen`; `11) Dokumente               Jedes Mal fragen`; `Öffne: 1-13   v) verlasse   ?   ›`.
- Degradation `PLAN-20-config-overview-80x24-nocolor-en.txt` omits colour while retaining `⚠ expires in 9 days`; `...-ascii-en.txt` renders `Settings - How this machine is set up`, `4 models on 2 harnesses`, `! expires in 9 days`; `...-dumb-en.txt` keeps `Settings · How this machine is set up` and the same rows.
- `PLAN-20-consent-withdraw-80x24-en.txt`: `Withdraw "look for harnesses"?`; `This withdrawal applies machine-wide, in every project.`; `Asked again in [2/7] Harnesses, the next time its action runs. Nothing recorded with it changes.`; `Withdraw? [Enter]   k) keep it   ?   ›`. `...-de.txt`: `Dieser Widerruf gilt maschinenweit, in jedem Projekt.`; `Wird in [2/7] Harnesses beim nächsten Lauf ihrer Aktion wieder erfragt.`; `Entziehen? [Enter]   b) behalten   ?   ›`.
- `PLAN-20-documents-confirm-80x24-en.txt`: `How should documents be taken into a plan?`; `3) Ask each time            the default; Copy is preselected when asked ←`; `Copy from now on? [Enter]   b) back   ?   ›`. `...-de.txt`: `Wie sollen Dokumente in einen Plan übernommen werden?`; `Kopieren ab jetzt? [Enter]   b) zurück   ?   ›`.
- `PLAN-20-credentials-rotate-80x24-en.txt`: `Credentials · A new token for github`; `  entry       github, used by GitHub`; `  now         fine-grained, expires in 9 days`; `  Stored in the system keychain; it is never shown again and never reaches a model or a log.`; `Token (not shown while you type): ›`. `...-de.txt`: `Zugangsdaten · Ein neues Token für github`; `  jetzt       fine-grained, läuft in 9 Tagen ab`; `  Gespeichert in dem Systemschlüsselbund; es wird nie wieder angezeigt und erreicht weder ein Modell noch ein Protokoll.`
- `PLAN-20-web-devices-list-80x24-de.txt`: `Gekoppelte Geräte · Die Browser, die auf dieser Maschine handeln können`; `1) Firefox on mbp-oliver   dev-1   gekoppelt 12. Mai von lokaler Verbindung`; `2) Safari on iPad   dev-2   gekoppelt 20. Mai von einem Netzwerk`; `eines wählen: web devices revoke <n>`.
- `PLAN-20-web-devices-revoke-80x24-en.txt`: `Revoke Safari on iPad? It is signed out at once; its open pages close with the reason.`; `Revoke? [Enter]   b) back   ?   ›`; `...-de.txt`: `Safari on iPad widerrufen? Das Gerät ist sofort abgemeldet; seine offenen Seiten schließen sich mit dem Grund.`; `Widerrufen? [Enter]   b) zurück   ?   ›`.
- `PLAN-20-roles-speech-80x24-en.after.txt`: `[4/7] Roles · Choose the methods of speech transcription`; `Allow? [Enter]   b) Back   q) leave   ?  ›`; `...-de.after.txt`: `[4/7] Rollen · Wähle die Methoden der Sprachtranskription` (capture set uses `roles.speech`); `PLAN-20-providers-credentials-80x24-en.after.txt`: `[6/7] Providers · SonarCloud needs a token`; `  Provider: SonarCloud`; `Store the SonarCloud token? [Enter]   Enter) Continue   q) leave   ?  ›`; `Token (not shown while you type): ›`.

## 2. Personas and skills

- D1–D6: persona `plan-marshall:persona-implementer`; skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc` (per the spec's Deliverables 1–6).
- D7–D8: persona `plan-marshall:persona-implementer`; skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- Self-review and PR triage: `plan-marshall:persona-code-reviewer`; PR review fixes followed the spec's standards.
- Surface drift: `pm-web-app/src/lib/views/onboarding/screens.ts`, `ConsentScreen.svelte`, `ConsentBox.svelte` and `ConsentScreen.test.ts` were touched for the new mock states and remembered-only consent; the spec's Expected Surface did not list `pm-web-app`. Skills added: none (no frontend domain skill was loaded; deviation recorded in Rule check).

## 3. Hypotheses

- D1: `--project` absent on aspects, `.` dropped/no git resolution, `--plan ?` absent — **confirmed** (`ConfigCommand.java:1022-1316`, `OperatorUrlUtil.java:60`, `ProjectSelector.java:45`).
- D2: current values/change print/`--no-input` stop/documents write-back — **confirmed** (`StateDialogue.java:1207`, `ConfigAspectRun.java:181-202`, `ConfigCommand.java:1496`).
- D3: confirmation stores on any-but-b, remove says stored, header unframed, kind never asked, verify/migrate absent, expired no warning — **confirmed** (`CredentialsCommand.java:348-363,505-514,153-185,449-454,48-54`; `ConfigCommand.java:538-553`); TE-44 no longer holds (SecretReader no echo at `:77-92`).
- D4: opposite withdraw prompt, no machine-wide text, raw step key, empty conflict value — **confirmed** (`ConfigCommand.java:1380-1408,1397-1400`).
- D5: list shows no id/revoke sends position as id, generic confirm, no act-on-one/`-i`, listener-off always offered, wrong revoked line, wire words in de — **confirmed** (`WebCommand.java:406-424,630-653,481-496,498-510,447-449,636-642`).
- D6: confirm without `--yes`, documents confirm/wire text/prompt, silent invalid, no return to list, English summaries in de, pilot text, q) verlasse, settings title/revision/indent — **confirmed** (`AspectRunSource.java:257-263`, `ConfigCommand.java:1468-1536,575-586,1418-1429,138-153,230-233,327-357,334-338`).
- D7: (a) project values dropped, (b) no AspectRunSource test, (c) link overwrite + locale on refused 200, (d) toggle/enum defaults lost/optional sent empty, (e) mock deviates catalogue — **confirmed** (`ProjectOnboardingSource.java:88-99`, `AspectRunSource.java:330-338`, `StateDialogue.java:464-467,665-697,648-663,585-591`).
- D8: (a) secret fails open for named fields/EOF/I-O clear, (b) consent without kind grants on Enter, (c) working wait hangs/no backoff/JLine under --no-input, (d) weak working tests + silent EntryFlow stop, (e) echo test vacuous — **confirmed** (`StateDialogue.java:621-624,539-546,407-425`, `SecretReader.java:66-92`, `ChoicePrompt.java:953-980`, `EntryFlow.java:441-453`).

## 4. Findings

- Self-review rounds 1–3: round 1 16 findings fixed in `1b645eab`; round 2 6 findings fixed in `a8b27d8a` (project identity residual put to the operator); round 3 clear, accepted residual `--project .` basename/display/remote-name match (operator selected "Keep git top-level match (Recommended)"). All recorded in the progress file.
- CodeRabbit required reviewer: first review `0c841a58` (11 inline threads + 4 architecture findings + additional findings), second review `b1cc837c` (5 inline threads), third review `c07cf646` (2 inline threads: project-scoped credential status read and remembered-only consent `remember` semantics). Fixed in `b1cc837c`, `2bd26856`, `d1009d04`, `1211be48`; all threads have replies and resolved; the PR comment issuecomment-7837189051 answers the architecture/additional review-body items, and the two final inline questions are answered on their threads (credential scoped GET has no checked-in contract: accepted residual; remembered-only consent fixed). Self-review/CodeRabbit dispositions are recorded in progress lines.
- CI: `b1cc837c` green (after prior failures were fixed in `b1cc837c`); `c07cf646` green; `d1009d04` failed only the new `ConsentScreen.test.ts` stub preference-order assertion (production fix passed, test fixed in `1211be48`), rerun on `1211be48` is green; final head `c35df181` remote CI green (21 checks, `native-image`, `integration-tests`, `build/sonar-build`, `SonarCloud Code Analysis` all success, CodeRabbit/Sourcery skipped).
- Sonar: at `0c841a58` 52 open new-code issues and 77.2% coverage; after `b1cc837c` 8 issues; after `c07cf646` **0 open new-code issues**, quality gate **OK**, coverage 81.4%, reliability/security/maintainability A, duplicated lines 0.0%, hotspots 100%; final read at `c35df181` `open_issue_count: 0` confirmed, rules none, gate OK (81.4% coverage, 0.0% duplication, 100% hotspots reviewed).
- Env-flaky local gates: `verify` at `b1cc837c` failed once on `AsciiOutputPromptsTest.consoleJsonVerbWritesTheOneShotBytesUnderLangC` timeout (6313 passed, 1 timeout); `adbfdd67` (`c07cf646`) was killed after 1968s stuck in the pre-existing `PlanViewScenarioTest.emptyActivityDoesNotSeed` SSE read (thread dump showed it; unrelated to this diff) and is recorded as a killed own job, not a test failure. Targeted tests passed at `b1cc837c`/`2bd26856`. At `c35df181` under heavy concurrent worktree load the same pre-existing flakes recurred: `07add0a5` killed own job after 1643s stuck in `PlanViewScenarioTest.emptyActivityDoesNotSeed` (`jstack` at `SseReader.firstByte`), `78dbc242` failed one `pm-web-app` dev/components 20s timeout (6316 Java passed, 0 failed), `11b050c7` failed `StartStopScriptsTest.stopInOneWorktreeLeavesOtherWorktreeMockRunning` process start, `564fc3e8` failed four `pm-web-app` dev/components 20s timeouts (6316 Java passed, 0 failed); worktree stayed clean, no rewrites.
- Final gates at `c35df181`: local `verify` job `4680127` green (6316 tests, 437s run); local `verify -Ppre-commit` job `dfa6fba5` green (6316 tests, 1308s, worktree clean/no rewrites; previous attempt `093250d2` failed pre-existing `EpicViewFullScreenTest.shouldOpenEndedEpic` view-leave timeout); `ScreenCaptureIT PLAN-20` `b1072b48` at `0c841a58` (terminal capture set unchanged at final head; only web consent changed afterward).
- Sonar read/final facts: `c35df181` — `open_issue_count: 0` confirmed, rules none, quality gate OK (new reliability/security/maintainability A, 81.4% new-code coverage, 0.0% duplicated lines, 100% hotspots reviewed); no hotspots, no operator-selected dismissals.
- Merge and cleanup: PR #885 enqueued at position 1 (merge_queue rule active on main); merge-group run `50332453615` completed success; merged with merge commit `2df14f2d0024d0732bd0024643d26a4492de66bf`. Worktree `.plan/local/worktrees/20-terminal-settings-consents-credentials` was clean, removed; local and remote branch `feature/20-terminal-settings-consents-credentials` pruned; main switched and pulled from `2b97b167` to `2df14f2d`.

## 5. Reviewers

| Reviewer | Required? | Result | Heads | Notes |
|---|---|---|---|---|
| coderabbit | required | reviewed | `0c841a58` (2026-12-18T06:25:22Z), `b1cc837c` (08:40:37Z), `c07cf646` (10:01:43Z/10:08:17Z), `1211be48` (11:13:56Z), `f9a28dfd` (12:27:36Z) | `review_complete_after_handling: true`; all 20 threads resolved and all findings answered/handled; final `review-gate` at `c35df181` returned `merge_allowed: true`, `unresolved_review_threads: 0`, `review_body_findings_total: 1`, `review_body_findings_handled: 1`. |
| sourcery | optional | refused | triggers on `0c841a58` (06:12:42Z) | Refused twice: PR diff larger than 150,000 characters. |

## 6. Operator questions

- Earlier question about the failing test: options included investigating the test first; selected **"Investigate the test first"**.
- Earlier question about the flaky select helper in full-screen tests: selected **"Fix the flaky select helper"**.
- "How should I resolve `--project .`?" options: Keep git top-level match (Recommended), Extend contract for exact project_root, Refuse ambiguous names; selected **"Keep git top-level match (Recommended)"**. Accepted residual: `--project .` matches the git top-level basename/displayName/remote basename against the closed projects API (no `project_root` field), recorded in `ProjectSelector.java` and the landing.

## 7. Rule check

- Guard: `guard: none on this harness (unenforced)`; there is no guard log to read for this run (`.plan/temp/guard.log` absent/unenforced). Deviations are reported from the run's own actions:
  - Shell/read-tool rules: multiple diagnostic `shell` file operations were used (grep/tail/head/sed/nl/ls/cat and inline Python heredocs for inspecting JSON/diff/capture data), contrary to §1's shell/file-tool rule; no repository source edits were made by shell (all source edits were Edit/Write tools, all commits via `git -C {worktree}`, temp files under `.plan/temp/`, CI bodies via `ci pr prepare-comment`).
  - One parallel `git add`/`git commit` pair hit an index.lock; retried after add completed; no force operations, no `git add -A`, no branch deletion.
  - One own hung build (`adbfdd67`, stale `c07cf646`) was killed after 1968s with jstack evidence of the pre-existing `PlanViewScenarioTest.emptyActivityDoesNotSeed` stall; a later stale `06b07bf6` completed as failure (new web test assertion) and was rerun at `1211be48`.
  - No guard refusal was observed; no foreign process was killed.
- Spec read: `spec_source=ledger_worktree` (no `spec_differ` marker reported at resolve); executor-skew verdict: `match 0.1.2266` (recorded at setup; resolve executor version 0.1.2266).
- Surface drift: `pm-web-app` changes were needed for the new mock states/remembered-only consent; no frontend domain skill was loaded (deviation named above).

## 8. Build server

- Setup preflight: `ready`; all routed builds ran via `daemon_longpoll` (no in-process fallback; `fallbacks: none`). Builds exercised many modules (compile, targeted tests, full verify, pre-commit, captures, web tests) across the run.
- Failures/timeouts recorded: `6b92b0ca` env-flaky `AsciiOutputPromptsTest` timeout; `adbfdd67` killed own stale job stuck in pre-existing `PlanViewScenarioTest`; `07add0a5` killed own stale job stuck in pre-existing `PlanViewScenarioTest` (`jstack` at `SseReader.firstByte`); `06b07bf6` failed on the new ConsentScreen test assertion and was fixed in `1211be48`; `78dbc242`, `11b050c7`, `564fc3e8` and `093250d2` failed pre-existing environment flakes (pm-web-app dev/components 20s timeouts; `StartStopScriptsTest` process start; `EpicViewFullScreenTest.shouldOpenEndedEpic` view-leave timeout) under concurrent worktree load with Java suites otherwise passing (6316/0), until `4680127` (`verify`) and `dfa6fba5` (`verify -Ppre-commit`) passed at the same head; earlier `4a4aa` timed out at 1200s in the web suite after 358 Java tests passed; `8990c98b` failed on the new unused-argument test expectation and was fixed. No launch-fault retry or launch-fault fallback was used.
- Final `verify`/pre-commit job IDs and results are recorded above and in progress: local `verify` `4680127` green (6316 tests) and `verify -Ppre-commit` `dfa6fba5` green (6316 tests, clean worktree) at `c35df181`. Merge queue: first `wait-for-queue-settle` poll window (540s) found the PR still at position 1 `AWAITING_CHECKS` with merge_group run `50332454694` in progress; the next wait settled `merged` in 179s with merge-group run `50332453615` success.

## 9. Residue

- Residuals accepted and recorded: `--project .` basename/display/remote-name match (operator selection; projects API lacks `project_root`); project-scoped credential status/verify GET has no checked-in runtime endpoint (`CredentialStatusResource` documents only path-keyed GET; `02-levels.adoc:47` only defines project entries via `credentials set --project`); default precedence ambiguity in frames combining conflicting current/recommendation facts is untested in catalogue/mock and accepted as unverified; `ChoicePrompt` stream EOF `ready()` is a test-only path (no production caller).
- Plan-recorded leftover not built: project-scoped consent listing/withdrawal (TE-18 remains machine-wide text only per D4).
- No dependency or plugin added; no allowlist edit (PLAN-26 owns it).
- Cleanup complete: plan worktree clean and removed; branch pruned locally and remotely; main at merge commit `2df14f2d0024d0732bd0024643d26a4492de66bf`.

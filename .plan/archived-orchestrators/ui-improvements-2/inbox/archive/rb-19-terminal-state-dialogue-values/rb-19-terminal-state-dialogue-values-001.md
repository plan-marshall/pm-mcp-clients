envelope_version=1
sender_type=plan
sender_id=rb-19-terminal-state-dialogue-values
epic=ui-improvements-2
kind=landing
created=2026-12-17T10:42:34Z

```landing-facts
schema=landing-facts/1
plan_id=rb-19-terminal-state-dialogue-values
epic=ui-improvements-2
pr=#876
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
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

# PLAN-19 terminal-state-dialogue-values — landing

Merged as `279de31794b0fce449533215eb18bc627414ef13` (PR #876, merge queue settle `merged` after merge-group run `50031059171` passed). Local head was `3566ea49`; main was updated to `279de317`.

## 1. Deliverables

| Deliverable / Done-when | Verdict | Order | Test | Failing run | Commit |
|---|---|---|---|---|---|
| D1 values/toggles/secrets, TE-03..05 transcripts, TE-07 letter keys | met | `test-first` | `StateDialogueTest.valueToggleAndSecretAreSentThroughTheLinkContract`, `letterKeysWorkAndUnknownKeyListsOfferedKeys`, `typedParametersCoverAllKinds`, `typedParametersAcceptNamesOptionalTypesAndFacts`, `germanDictationKeyDoesNotLeave`; `SecretReaderTest.readsWithoutEchoOrMask` | `eeab5566` output `d6ffda85d9824a3cbff6267c362bc765` | implemented `4e873050`, completed `3566ea49` |
| D2 consents one by one, no Enter default, y/n/r, one prompt per consent | met | `test-first` | `StateDialogueTest.consentEnterRePromptsAndNeverGrants`, `consentsAreAskedOneByOneAndNoRedraws`; `ChoicePromptTest.consentEnterPromptsTypeYn`, `consentAcceptedKeys` | `eeab5566` output `e8c850eff5d74077b786b9748d850786` (did not compile without the new prompt seam) | `4e873050`, completed `3566ea49` |
| D3 Change step names, in-place progress with no time limit, Ctrl+C leaves and re-entry resumes | met | `test-first` | `StateDialogueTest.automaticResultNamesEachChangeByItsStep`, `workingStateWaitsWithoutATimeLimit`, `reReadsAWorkingState`, `ctrlCLeavesWorkingStateAndReentryResumes`; `ChoicePromptTest.workingWaitInterruptAttributes` | `eeab5566` output `e8c850eff5d74077b786b9748d850786` | `4e873050`, `31a05b2e`, `3566ea49` |
| D4 frame texts, keep key, `?`, language switch, no double intro, no `Chosen:`, no `[1/1]` | met | `test-first` | `StateDialogueTest.frameTextsFollowTheDesign`, `languageSwitchesAtOnceAndDoneFrameCarriesSummary`, `drivesThreeStates`; `ChoicePromptTest.echoesTheAnswer`, `keepKeyIsGermanAndOffered`; `EntryFlowTest.unonboardedChoiceHereAndQuit` | `eeab5566` output `e8c850eff5d74077b786b9748d850786` | `4e873050`, `2d14f8b3`, `3566ea49` |
| D5 speech role and steward proposal states in mock, render and send values | met | `test-first` | `StateDialogueTest.speechRoleAndStewardProposalSendTheirValues`; `OnboardingScenarioTest.shouldCarryTheNewOnboardingStatesAndParams`; `RolesProposeScreen.test.ts` | `eeab5566` output `7e77fabcc1ea471c8859e4699077ace6` | `4e873050`, `f5b42805`, `2d14f8b3` |
| D6 entry asks one y/n web-app consent, connects only on yes, line after Done | met | `test-first` | `EntryFlowTest.entryConnectsWebAppOnlyOnYesAfterOnboarding` | `eeab5566` output `e8c850eff5d74077b786b9748d850786` | `4e873050`, `2d14f8b3` |

The PR body carries each Done-when's Test evidence line, as required for survival past the squash merge. `deliverables_done=6`.

Per-head local test runs (all pushed heads tested; full gate at final head): `19681af8`, `275e4b72`, `47fa5335`, `59081616`, `9ff47811`, `f35398d4`, `c2797d03`, `acad9a0c`, `abc4bc4e`, `75f31594`, `e74a2ed6`, `31a05b2e`, `d7e5e65a`, `3566ea49` (module/verify runs; final `verify` log `87f8536c85dd4099aed01b5a210c0d06`, 6209 tests, 573 s; final `verify -Ppre-commit` log `6caaa20651fd4cd1850214c1be19552f`, 6209 tests, 870 s; CI build run `50020603928` and integration run `50020603974` green).

### Screen captures (ScreenCaptureIT PLAN-19)

Capture set `pm-operator/src/test/resources/screen-captures/PLAN-19.txt`; artifacts `.plan/temp/plan19-captures/` at 80×24, 120×40 and 200×50 in en/de plus NO_COLOR, LANG=C ASCII and TERM=dumb for the consent screen. Captured lines read:

- `PLAN-19-value-80x24-en.stdout.txt`: `[1/7] Language · Choose your languages`, `Interface language: Deutsch`, `Record this choice? [Enter]`, `Interface:  1) de  2) en: ›`, `Left [1/7] Language. Nothing was sent. Enter continues the setup.`
- `PLAN-19-toggle-80x24-en.after.txt`: `[3/7] Models · Choose the models plans may use`, `Models:  1) [ ] opus-5.5  2) [ ] sonnet-5.5  3) [ ] qwen-coder-32b: ›`
- `PLAN-19-secret-80x24-en.after.txt`: `[6/7] Providers · SonarCloud needs a token`, `Token (not shown while you type): ›`
- `PLAN-19-consent-80x24-de.after.txt`: `[2/7] Harnesses · Auf dieser Maschine nach Harnesses suchen?`, `n) Nicht jetzt   m) Ja, und nicht mehr fragen   j) Ja   ? ›`; degradation captures `PLAN-19-consent-80x24-{nocolor,dumb,ascii}-en.*.txt` exist under the same directory.
- `PLAN-19-propose-80x24-en.after.txt`: `[4/7] Roles · The steward proposes departures`, `Proposed departures`, `Accept these? [Enter]   b) Back   q) leave   ? ›`
- `PLAN-19-speech-80x24-en.after.txt`: `[4/7] Roles · Allow these methods for dictation?`, `n) Not now   r) Yes, and don't ask again   ? ›`

### TE table

| Finding | Disposition / test or capture |
|---|---|
| TE-03 | `StateDialogueTest.valueToggleAndSecretAreSentThroughTheLinkContract`; capture `PLAN-19-secret-80x24-en.after.txt` (token prompt, not echoed, no length) |
| TE-04 | `StateDialogueTest.valueToggleAndSecretAreSentThroughTheLinkContract`, `typedParametersCoverAllKinds`, `typedParametersAcceptNamesOptionalTypesAndFacts`; value/toggle captures |
| TE-05 | `StateDialogueTest.typedParametersCoverAllKinds` + `ConfigCommandTest.configLanguageRunsTheAspect` (aspect link posts the value through the shared `AspectRunSource` submit path) |
| TE-06 | `StateDialogueTest.speechRoleAndStewardProposalSendTheirValues`; `OnboardingScenarioTest.shouldCarryTheNewOnboardingStatesAndParams`; `RolesProposeScreen.test.ts` |
| TE-07 | `StateDialogueTest.letterKeysWorkAndUnknownKeyListsOfferedKeys`; `germanDictationKeyDoesNotLeave` |
| TE-08 | `StateDialogueTest.consentEnterRePromptsAndNeverGrants`; `ChoicePromptTest.consentEnterPromptsTypeYn` |
| TE-11 | `StateDialogueTest.automaticResultNamesEachChangeByItsStep` |
| TE-12 | `StateDialogueTest.workingStateWaitsWithoutATimeLimit`, `reReadsAWorkingState`, `ctrlCLeavesWorkingStateAndReentryResumes` |
| TE-21 | `StateDialogueTest.frameTextsFollowTheDesign` (`Record this choice? [Enter]`) |
| TE-22 | `ChoicePromptTest.keepKeyIsGermanAndOffered` (`b` from catalogue) |
| TE-24 | `StateDialogueTest.consentEnterRePromptsAndNeverGrants`; `ChoicePromptTest.consentAcceptedKeys` |
| TE-25 | `StateDialogueTest.workingStateWaitsWithoutATimeLimit` (one progress row in place, `Glyphs.SPINNER` used) |
| TE-26 | `StateDialogueTest.frameTextsFollowTheDesign`; capture `PLAN-19-value-80x24-en.stdout.txt` (`Left [1/7] Language. Nothing was sent. Enter continues the setup.`) |
| TE-27 | `StateDialogueTest.consentsAreAskedOneByOneAndNoRedraws` (`Nothing was done.` and redraw) |
| TE-28 | `EntryFlowTest.entryConnectsWebAppOnlyOnYesAfterOnboarding` |
| TE-29 | `StateDialogueTest.languageSwitchesAtOnceAndDoneFrameCarriesSummary` (summaries + `pm-operator project add`) |
| TE-30 | `StateDialogueTest.frameTextsFollowTheDesign`; `ChoicePromptTest.statePromptKeepNoPrimaryAndHelp` |
| TE-31 | `StateDialogueTest.languageSwitchesAtOnceAndDoneFrameCarriesSummary` |
| TE-54 | `StateDialogueTest.drivesThreeStates` (asserts no `Chosen:`); `ChoicePromptTest.keyedPromptDrawsTheBarAndAnswersByKey` |
| TE-55 | `EntryFlowTest.unonboardedChoiceHereAndQuit` (intro and step list printed once) |
| TE-57 | `StateDialogueTest.frameTextsFollowTheDesign` (no `[1/1]`) |

## 2. Personas and skills

- D1–D6: `plan-marshall:persona-implementer`; module tests `plan-marshall:persona-module-tester`; review triage `plan-marshall:persona-code-reviewer`; secrets/trust boundary `plan-marshall:persona-security-expert`.
- Declared domain skills per deliverable: `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `pm-dev-java:javadoc`.
- Surface drift: `pm-web-app/src/lib/views/onboarding/RolesProposeScreen.svelte`, its test and `screens.ts` registry were added for the steward proposal state (Expected Surface named the messages/mock/operator files); no additional frontend domain skill was loaded — deviation recorded.

## 3. Hypotheses

- D1 confirmed: TE-03 provider token never asked, TE-04 only link id, TE-05 aspect run sends no values, TE-07 numbers/ids only, TE-54 `Chosen:` echo (`StateDialogue.java:288-302`, `OnboardingSource.java:93-101`, `AspectRunSource.java:310-322`, `ChoicePrompt.java:463-469`).
- D2 confirmed: TE-08 Enter granted consent via preselected yes, TE-24 no y/r/n, TE-27 n not redrawn (`StateDialogue.java:288-302`, `ChoicePrompt.java:338-345`, `StateDialogue.java:264-268`).
- D3 confirmed: TE-11 seven `Change` labels, TE-12 no progress and 60 s give-up, TE-25 spinner unused (`StateDialogue.java:62,259-281`, `onboarding.en.properties:305-312`).
- D4 confirmed: TE-21 bare prompt, TE-22 German keep `l` hard-coded, TE-26 leave lacks step/Enter, TE-29 Done lacks summary/add, TE-30 `?` no explanation, TE-31 fixed locale, TE-55 double intro, TE-57 `[1/1]` (`ChoicePrompt.java:742-748,787-789,811-813,834-841`, `StateDialogue.java:178,385-386`, `EntryFlow.java:216-240`).
- D5 confirmed: TE-06 `roles.propose` and `roles.speech-consent` absent from mock/messages (grep of `onboarding.json`/`onboarding.en.properties`).
- D6 confirmed: TE-28 entry did not connect the web app after onboarding (`EntryFlow.java:212-213,322-335`).

## 4. Findings

- Self-review rounds 1–11: mock/params alignment, timeout shim removal, reachable speech/steward states, letter-key/consent coverage, coverage sweep (96.1% new executable lines locally), Sonar new-code issues cleared (S107, S3776, S1130, S1192, S5778), and CodeRabbit findings addressed — see progress file lines 33–85.
- CI: `ProjectSetupDialogueIT.unknownInputReAsks` fixed in `7b97dbc3`; Sonar new-code findings fixed through `9ff47811`, `c2797d03`, `b3066cd0`, `1401a4f6`/`d7e5e65a`; TuiScreenTest and quarkus 429 failures were transient/environmental and green on re-run; final CI run green.
- CodeRabbit: 18 inline findings (12 in the first review on `abc4bc4e`, 2 follow-ups on `8ffe980a`, 3 on `a29a7681`, 1 on `d7e5e65a`) all fixed and replied to, every thread resolved. Final review-gate: 19 review threads total, 19 resolved, 0 unresolved; 0 review-body items; `merge_allowed: true` (`all_handled`).
- Recorded dispositions: `finding: coderabbit inline` lines 55–66 and 82 of the progress file (thread ids `PRRT_...` with commits `2d14f8b3`, `8ffe980a`, `255e5fff`, `3566ea49`).

## 5. Reviewers

- **coderabbit** (required; `quota_limited=true`, `review_complete_after_handling=true`): formal qualifying review `COMMENTED` on `abc4bc4e` (marker `kind=reviewed`, `sourceCommitId=coveredCommitId=abc4bc4e967c72158f583bbb754cda7275271902`). Triggers posted `@coderabbitai review` at 03:20, 04:25, 04:47, 04:58; later pushes auto-reviewed and produced follow-up findings, all handled through `3566ea49`; no standing-authorization gap remains. Final head `3566ea49`; review-gate `--required-reviewer coderabbit` at that head: `merge_allowed: true`, `all_handled`.
- **sourcery** (optional): refused on its monthly quota at 03:20/03:21; not gating.

## 6. Operator questions

None asked. Free-text operator messages: none beyond the initial run invocation.

## 7. Rule check

- `executor-skew`: `match` (executor 0.1.2266, lane 0.1.2266).
- Spec read: `spec_source=ledger_worktree`; `spec_differ` absent.
- `guard: none on this harness (unenforced)`. No guard log refusals.
- Deviations kept by the run during this continuation: many read-only shell inspections used `grep`/`sed`/pipes/inline Python instead of file tools (rule §1 Shell/Tool Usage); two parallel `git add` + `commit` calls raced on `index.lock` (recovered, no repository damage); self-review sub-agent dispatch is not recorded in the progress file (self-review rounds were performed in the lane context); local verification/pre-commit rounds hit environment timeouts due high machine load (load avg 33–54), all re-run and green at the final head.
- PR body has no generator footer; all commits carry `Co-Authored-By: plan-marshall <noreply@cuioss.de>`.

## 8. Build server

- Preflight: `ready`.
- 38 routed Maven builds for this worktree, all `daemon_longpoll`; `in_process_fallback=0`; degraded results 0; launch-fault retries 0.
- Killed/timeout jobs: three earlier pre-change working-timeout jobs recorded in progress line 4 (`d6ffda`, `294a01`, `4dd69`); in the continuation, `5079603a` (pre-commit timeout 1200 s), `cc3c37d8` (pre-commit timeout 1200 s), `4649d77b` (pre-commit timeout 1200 s), and `a4602fe4` (verify timeout 600 s under load), each re-run; `175ee667` failed on a flaky pm-web-app dev-test timeout and was re-run green. Final green: `verify` log `87f8536c85dd4099aed01b5a210c0d06` (573 s, 6209 tests) and `verify -Ppre-commit` log `6caaa20651fd4cd1850214c1be19552f` (870 s, 6209 tests) at `3566ea49`.

## 9. Residue

- Two CodeRabbit suggestions were handled without changing the static-fixture/display-coupling architecture: `roles.propose` reject enum is a static scenario list guarded by `OnboardingScenarioTest` parity rather than derived by `ScenarioLoader`; and toggles from facts submit wire ids (e.g. `claude`) and display that wire id in the option label rather than the separate `name` (`Claude Code`). Both were resolved after review; neither blocks the stated Done-when.
- `cleanup_owed=false`: worktree removed with `git worktree remove`, no base worktree exists; branch and remote ref pruned; main updated to `279de317`.
- Local `.plan/temp/plan19-captures` and `.plan/temp/rb-19-terminal-state-dialogue-values/progress.md` remain as evidence; nothing under `.plan/orchestrator/` was edited.

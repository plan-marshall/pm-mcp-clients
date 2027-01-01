envelope_version=1
sender_type=plan
sender_id=rb-ui3-31-typed-text-stays-or-is-asked-about
epic=ui-improvements-3
kind=landing
created=2027-01-01T17:03:59Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-31-typed-text-stays-or-is-asked-about
epic=ui-improvements-3
pr=#1095
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2371
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced).

# PLAN-UI3-31 landing — typed text stays or is asked about

Two pull requests, one plan: **PR #1090** merged as `d012e865cc4d4401d890bbca0f4e8a0beeeab338` (deliverables 1 and 2, 46 files), **PR #1095** merged as `1e12eb2f3a31c98f26dc6e08bd75afa8fc60fb51` (deliverables 3 and 4, 54 files). Both within the 90-file limit. Worktree and base trees removed; `cleanup_owed=false`.

## 1. Deliverables

Every deliverable's tests are named in the PR body's **Test evidence** section (PR #1090 and PR #1095), which remains the place to check each order after the branch is gone.

- **D1 — Back and Forward ask before typed text is lost: met; order `test-first`.** Browser tests `pm-web-e2e/tests/unsaved-changes.spec.js` (Back/Forward at start, setup and settings; Stay/Leave/Forward; multi-entry and two-quick-press steps; double Back with forward entries), unit tests `UnsavedChangesGuard.test.ts`, `history.test.ts`. Failing run at base `a60df50a1d050679c9d473fd80c941d761209bca`: 5 new browser tests failed, 470 passed; output `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2027-01-01-030636.log` (pm-web-e2e). The Ended-work Back clause is a regression check (`pm-web-e2e/tests/overview.spec.js`, order `none`; passes on base and head, not a fails-at-base clause). Commits in PR #1090 through `15735fff`.
- **D2 — What was typed in the start, the draft and a project's setup stays or is asked about: met; order `test-first`.** Tests in `StartView.test.ts`, `DecompositionReviewView.test.ts`, `EpicDecompositionView.test.ts`, `ProjectExplorerView.test.ts`, `ProjectOnboardingView.test.ts`, `IdentityMarkField.test.ts`, `IdentityMarkEditor.test.ts`, `decompositionDiff.test.ts`, `StartDialogueContractTest.java`, `ProjectsCatalogueTest.java`. Failing run at base `8ee6abe3c8f521ee53f8417177e07142205358b7`: web suite 20 failed, output `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2027-01-01-032940.log`; terminal contract 2 failed, output `.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2027-01-01-033250.log`. Commits in PR #1090 through `50659089`.
- **D3 — A later run of the setup can be left, and records what was chosen: met; order `test-first`.** Tests `SetupStatesCatalogueTest`, `LaterRunRecordsScenarioTest`, `OnboardingScenarioTest`, `ConfigRoutesTest` (mock), `AspectRunSourceTest`, `StateDialogueTest`, `SpeechRoleWalkTest` (operator), `runtime.test.ts`, `OnboardingView.*.test.ts`, `ConsentScreen.test.ts`, `onboarding.spec.js` (web). Failing run at base `556f0a2a7ebf85ed6dded8eb963c5ab281b0bebd`: pm-mock-runtime 20 failed output `.plan/local/plans/NO_PLAN/build-results/pm-mock-runtime,pm-operator,pm-web-app/maven-2027-01-01-104806.log`; pm-operator targeted 21 failed output `.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2027-01-01-111323.log`; pm-web-app 52 failed output `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2027-01-01-110606.log`. Commits in PR #1095 through `7a924407`, merged with `f0539c6ed` and `1f2ce605b`.
- **D4 — The settings never name fewer than an act touches: met; order `test-first`.** Tests `SettingsView.review.test.ts` (devices read before acts, event during Try again, 404 withdrawal), `SettingsView.acts.test.ts` (each form compares its own value), `LanListenerModal.test.ts`, `StepBar.test.ts`, `AspectChoice.test.ts`, `OnboardingView.harness.test.ts` (blocked id after reload; neuter `eines`), `OnboardingView.consents.test.ts`, `ConsentScreen.test.ts` (Not now names its link), in the pm-web-app base log above. Commits in PR #1095 through `7a924407`.

Per-head test runs recorded: module-tests `pm-web-app` at base setup `d22942bb735940b3884550c804c0b56a` (`maven-2026-12-31-225402.log`), `pm-web-app` at PR1 `a4bc660d` job `2d018329`, PR1 `7b8315ec` quality gate `0477ce9f36314ee3aa1dfc73a0c4e01b`, PR1 final `15735fff` quality gate `eb8746838938425dafe5779b1e7bd982` and e2e `3de28264419f40efb0744132ff922e10`; PR2 `3df76cfbd` quality gate `938fefe4e8b847ca93095d7b3ff09d60`, `28007c9e` quality gate `16533884ca49419fbdef48eeecd6c210` and e2e `f2564ae51c254475966c3ae60077526b`, `937c0c21` quality gate `8e376f98dedd4ba19dac0c73f4f504ec`, `7a924407` quality gate `2bcd609c160e4f70811cf0c4c155d88b` and e2e `7c3a7d11c0ed4ebeb84865ae51575335`, `f0539c6ed` quality gate `7300342762d34ef6aa4f32463b81ddec` and e2e `4ba8e14f36724934b9e48c7f5b12c809`, `1f2ce605b` quality gate `c7954cb1d7794c78b26abfa64d5cbe10` (web/e2e tree identical to `f0539c6ed`). Base failing runs are the four logs above. CI green at all merged heads (`15735fff`, `1f2ce605b`).

## 2. Personas and skills

- D1: persona `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`.
- D2: persona `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-java:java-core`, `pm-dev-java:junit-core`.
- D3: persona `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-java:java-core`, `pm-dev-java:junit-core`.
- D4: persona `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-frontend:css`.
- No skill was added for surface drift.

## 3. Hypotheses

- "The two pull requests come to about 50 and 35 files" — confirmed by the merged diffs: PR #1090 `46 files`, PR #1095 `54 files`; both under the 90-file limit.
- The Expected Surface `HYPOTHESIS` paths materialized as named or as the equivalent test/file; the observed surface paths were edited and verified by the tests named in §1. No expected-surface path was blocked.
- Settle first for D3: `step_out` carries `reason: text[1..2000]` as a **required** member; both clients therefore send a fixed localized text (`onboard.step_out.reason`: "Left the settings without a change" / "Die Einstellungen ohne Änderung verlassen") and never ask the person (`pm-web-app/src/lib/stores/runtime.ts:3090`, `pm-operator/.../AspectRunSource.java:653-659`, `StateDialogue.java:780-795`). Recorded as required by the spec.

## 4. Findings

- PR1 self-review rounds 1–3: F1 free id, F2 high-water/positions across framework entries, F3 repeated guards, F4 restore order, F5/F10 docs, F6 waiting voice words, F7 read-back rows — all fixed and tested; F9 Ended-work is the regression clause above.
- PR1 CodeRabbit review on `2f6dc9ae`: 10 inline threads + body `additional-1` (doc fix) fixed in `a4bc660d`; follow-up review on `9b0f3f1d`/`9b0f3f1d` inline thread `LEHbk` (overlapping Back restore), body `outside-diff-1` (background writes), `outside-diff-2` (identity draft) fixed in `17806888`/`50659089`/`15735fff`; final reply confirmed `LEHbk`; dispositions: `coderabbit additional additional-1 — a4bc660d`, `coderabbit outside-diff outside-diff-1 — 15735fff`, `coderabbit outside-diff outside-diff-2 — 50659089`; review-gate all handled.
- PR1 Sonar: 2 new issues (`StartDialogue` and `history.ts` complexity) fixed in `2f6dc9ae`; 0 open at `15735fff`.
- PR2 self-review: medium terminal `step_out` shortcut regression fixed in `bf459cd4` (maps to existing `back` key `b`/`z`; consent path also sends fixed reason); low `onboard.field.reason` kept after OnboardingCatalogueTest proved it required; stale comment corrected; remaining low: mock does not reject a missing `reason` (clients send and tests assert fixed reason; recorded in residue); "nothing recorded" assertion covered indirectly by state assertions.
- PR2 CodeRabbit review on `937c0c21`: 3 inline minor test findings (`PRRT_kwDOVBOtss7LIszT`, `PRRT_kwDOVBOtss7LIszX`, `PRRT_kwDOVBOtss7LIszZ`) fixed in `7a924407`, replied and resolved; review-gate final on `1f2ce605b`: unresolved 0, body findings 0/0, merge allowed true.
- PR2 Sonar: 8 new issues (`StateDialogue` S1192/S3358, `MockRuntimeEngine` S3776/S1192, `SetupStatesCatalogueTest` S1612) fixed in `937c0c21`; 0 open at `1f2ce605b`.
- CI/merge-queue flakes: PR #1090 first merge-group run failed unrelated `OperatorDialogueAndCommandRolesTest.needsCommandCarriesRoles`; re-enqueued and merged. PR #1095 e2e reruns had unrelated flakes (pairing page mock connect, `plan-view` decision detail, `row-menu` phone-width geometry); final full e2e runs green at `28007c9e`, `7a924407`, `f0539c6ed`. Theme audit first run had one transient Vite 500 on `/dev/components`; isolated rerun passed.

## 5. Reviewers

- `coderabbit` (required; `quota_limited=true`, `review_complete_after_handling=true`): PR #1090 reviewed `2f6dc9ae` (COMMENTED, marker `final_review_risk_coverage`, kind `reviewed`), follow-ups on `9b0f3f1d`/`f8190199` handled, confirmed `LEHbk` on `15735fff`. PR #1095 refused on quota at `2027-01-01T12:46:18Z`; waited 90 minutes (eligible `14:16:18Z`), posted `@coderabbitai review` at `14:24:38Z`; qualifying review `COMMENTED` at `14:33:29Z` on `937c0c21`, marker `final_review_risk_coverage` `kind=reviewed` covers `937c0c21`; 3 findings fixed in `7a924407`, replied and resolved. Standing authorization applies on final head `1f2ce605b` (review of `937c0c21`; every finding handled; current head carries no new logic from `937c0c21` beyond merges of `21236bb06` and `ef42d9679`, and all gates green).
- `sourcery` (optional): refused on quota/line limit in both PRs (PR #1090 lines 2647 > 2500; PR #1095 monthly allowance used), not required.

## 6. Operator questions

None asked. No question-tool calls; no free-text operator messages.

## 7. Rule check

- guard: none on this harness (unenforced). Spec read: `spec_source=ledger_worktree`, `spec_differ` not reported. Executor skew: match (executor `0.1.2371`, lane `0.1.2371`).
- Rule departures by the run's own actions (not a guard log; none exists): shell was used for git, progress-file appends, build-log reads, temp probes and base-evidence test copying/restoring instead of dedicated file tools for some read-class operations; some shell calls used multiple commands/loops; progress file was appended via shell. No guard refusals were recorded (guard none). No model switches recorded; stamp is single `deepseek-v4.1-flash/high` at `high` effort.
- Sub-agents used for D2/D3/D4 implementation and self-review; no killed sub-agents or restarts in the final record; re-dispatches were review/wait polls.
- Every routed build used `daemon_longpoll`; `in_process_fallback` count 0; no fallback was used. No build job was killed.
- Theme audit ran locally (`npm run test:theme`, ports 21310/21311): 222/223 passed first run, one transient Vite dev-module 500 on `/dev/components`; isolated rerun of that test passed. No theme contrast/step failure.

## 8. Build server

Setup state `ready`; all builds routed to `daemon_longpoll` (0 `in_process_fallback`), no degraded fallback, no retries, no killed jobs. Several builds waited in the build-server slot queue (recorded in progress); failures were expected base-evidence failures, one pre-commit failure (`OnboardingCatalogueTest` after a removed label, restored in `28007c9e`), and issues fixed in later commits. No `runtime_stamp_reason` reported (executor resolved `0.1.2371`).

## 9. Residue

- Worktrees (`ui3-31-typed-text-stays-or-is-asked-about`, `-base`) removed; local/remote branches pruned; main pulled to `1e12eb2f3`; temporary probe and landing files remain under `.plan/temp/` only.
- Low self-review note: the mock accepts `step_out` without validating the required `reason`; both clients send the fixed localized reason and tests assert the body, and the mock's catalogue test pins the grammar. No functional gap found in client behavior.
- Theme audit full matrix had one transient Vite 500 on the first run; failing test passed on rerun. Not a code failure.

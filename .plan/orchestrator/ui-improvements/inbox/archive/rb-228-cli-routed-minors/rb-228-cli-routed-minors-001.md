envelope_version=1
sender_type=plan
sender_id=rb-228-cli-routed-minors
epic=ui-improvements
kind=landing
created=2026-12-03T02:34:51Z

```landing-facts
schema=landing-facts/1
plan_id=rb-228-cli-routed-minors
epic=ui-improvements
pr=#683
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=1
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2210
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## 1. Deliverables

- **Deliverable 1 — The refusal minors (met):**
  - D1.1 (`order: test-first`, **met**): `RefusalStreamTest` (`enrolHarnessDeclinedIsOnStderr`, `configCleanupUnreadableConflictIsOnStderr`, `rolesQualifyDeclinedIsOnStderr`, `bodyWorded404RendersCode`, `bodyWorded404RendersMessage`), `CleanupCommandTest.deleteConfirmationAsksOnce`, `StartApiTest.actRefusedWithKnownCodeShowsCatalogueTitleFirst` — red commit `c6c397e9`, failing run `39bd61809ef34beba68489f5b68b4868` / `.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-02-215426.log` (26 failed: 2 `StartApiTest`, 22 `RefusalStreamTest`, 2 `CleanupCommandTest`); fixed in commit `88ef1aaf` (plus `510de778` from CodeRabbit with red commit `ccebd961` / `178672916a1041c79a145eb9a51c5a6d.log`).
  - D1.2 (`order: mutation-after`, **met**):
    - `WorkActionDialogue.java:180` (`REGISTER_FINDINGS` -> `REGISTER_WATCHES`) caught by `ControlDialoguesTest#workActionFindings` at `88ef1aaf` (output `.plan/local/marshalld/job-logs/f45116bc77404a4cbb93add02010869a.log`).
    - `WorkActionsClient.java:260` (`refusal.reason()` -> `null`) caught by `settingsCodeless400ShowsTheBodyReason`, `settingsRefusedThenApplied`, and `client` at `88ef1aaf` (output `.plan/local/marshalld/job-logs/df8a4b6b5cb8479cacca5eed048d4ce8.log`).
  - D1.3 (`order: none`, **met**): `PlanSettingsUpdateResult.resultOrNull` carries `@Nullable`, PLAN-184 cases run in `ControlDialoguesTest.PlanSettingsBehaviour` (`@EnableGeneratorController`, generated `planId` & `reason`), `verify -Pcoverage -pl pm-api,pm-operator -am` passed at `96966ee6` (`5581` tests, `4e76405d8dd54f589cbd91880e10e80f` / `maven-2026-12-03-000432.log`), and full `verify` + `module-tests` passed at final head `a358cb01`.
- **Deliverable 2 — One kind word, wait reasons, and PM-WF-24 trace (code/docs met; D2.1 evidence variance):**
  - D2.1 (`order: test-first` / `mutation-after`):
    - `OverviewCatalogueTest.shouldNameTheKindsAndTheOneWaitWordOnly`: `test-first` **met** — red commit `2fa054b4`, failing run `9f2340dae88b4337a3b413c07cd11bb8.log` (1 failure); fixed in `3fa5474e`.
    - `FindCommandTest.kindOfFallsBackToWireWhenCatalogueKeyIsAbsent`: **not met as written on `test-first` order** — added in fix commit `3fa5474e` alongside package-private `kindOf(String, String)` and proven by `mutation-after` dropping the missing-key check (`84d5e2c3c6114ae798c7c54e0eba2ad5.log`), rather than `getOrDefault` restored (where an absent key still returns `wire`).
    - `EpicViewFormattingTest.waitReasonLineNamesUnreadableAndHeld`: added in `2fa054b4`, **not observed failing at `2fa054b4`** (branches existed on `main`); proven by `mutation-after` swapping `UNREADABLE` / `HELD` keys across all 4 `en`/`de` cases (`e83b11478d9943e49173fd8876c83b86.log`).
  - D2.2 (`order: none`, **met**): 0 matches for `overview.kind.(plan|epic)` in `pm-operator/src`, `pm-api/src/main`, `doc/design`; 0 matches for `nextLaunchable` in `pm-operator/src/main/java/de/planmarshall/operator/epicview`.
  - D2.3 (`order: none`, **met**): `PM-WF-24` in `doc/Traceability.adoc` adds link lines only; `asciidoc verify-links` passed all intra-repo links in `doc/design/shared/reports.adoc` (42 valid), `doc/Traceability.adoc` (145 valid), `doc/design/terminal-client/26-cleanup.adoc` (28 valid), and `doc/design/shared/texts-and-languages.adoc` (33 valid) (cross-repo `../../plan-marshall-documentation/...` links are broken only relative to `.plan/local/worktrees/...`).
- **Deliverable 3 — Terminal check: cleanup confirmation asks once (D1(c) & `.after.txt` update met; D3.2 pre-existing German wrap/English words not met):**
  - D3.1 (`order: none`, **met**): `ScreenCaptureIT` (`-Pintegration-tests -pl pm-operator -am -Dpm.screens=PLAN-174`) ran before D1(c) at `237edc93` (`99447fad6eef414d9dc95616c2ef746a`, 1170 tests) and after D1(c) (`0c198a15edfd4b0c9c37104927509179`, 1170 tests), copied to `.plan/temp/terminal/PLAN-228/{before,after}/`.
  - D3.2: Read all delete `.txt`, `.after.txt`, and `.after.attrs.txt` captures. All 4 after-screens show `Delete?` / `Löschen?` once with no raw keys. Pre-existing failures already present in `before/`: `PLAN-174-cleanup-delete-80x24-de.after.txt` wraps mid-word at col 80 (`re`/`gistriertes`, `P`/`rojekt`) and both German captures carry English fixture/date text (`merged (#214)`, `no change`, `today 03:00`).
  - D3.3 (`order: none`, **met**): 4 committed `.after.txt` files under `pm-operator/src/test/resources/screen-captures/PLAN-174/` equal `.plan/temp/terminal/PLAN-228/after/` screens (commit `f9e2c79b`).
- **Per-head build verification:**
  - `88ef1aaf` & `3fa5474e`: `verify -pl pm-api,pm-operator -am` (`5576` / `5581` tests, `03ff050fd3e341bc81d8e8cca264bff1`, `11e7dd34bc774144aeb0c5e745c6a450`).
  - `f9e2c79b`: `verify -Pintegration-tests -pl pm-operator -am -Dpm.screens=PLAN-174` (`1170` tests, `0c198a15edfd4b0c9c37104927509179`), `verify -Ppre-commit` (`5691` tests, `82cf7f704d9f49a78d46784d405a1f65`).
  - `2a8828a9`: `verify` (`5691` tests, `19ce537654f74506913cf0dd6bb68530`).
  - `96966ee6`: `verify -Pcoverage -pl pm-api,pm-operator -am` (`5581` tests, `4e76405d8dd54f589cbd91880e10e80f`), full `verify` (`5691` tests, `77efc9fe3b104e589cf3961fccb815dc`).
  - `510de778`: full `verify` (`5693` tests, `7e27f70589934daeaae4b146199a39b1`).
  - `a358cb01`: full `verify` (`5707` tests, `cc8707373a054cb2a6e0277474d82863`), `test-compile` (`269a582b5a6d4208b2125354971df916`), `module-tests` (`5707` tests, `735989cb95e142c3a6297efe812d2072`).
- **Merge commit:** `99bda03b54ab2c116046fa7f34a2ca49b31f84b6` on `main`.

## 2. Personas and skills

- Production code & docs: `plan-marshall:persona-implementer`, `pm-dev-java:java-core`, `pm-dev-java:java-null-safety`, `pm-documents:ref-asciidoc`.
- Unit/integration tests & mutations: `plan-marshall:persona-module-tester`, `pm-dev-java:junit-core`, `pm-dev-java:junit-integration`, `pm-dev-java-cui:cui-testing`.
- Self-review & PR triage: `plan-marshall:persona-code-reviewer`.

## 3. Hypotheses

- `ConfigCommand.java:755` (`WriteOutcome.KEPT` -> exit `0`) and `ConfigCleanupCommand.java:458-473` (no-input exit `3`, `RECORD_KEPT` -> `0`): confirmed **not** non-zero refusals — kept on `stdout` (`88ef1aaf`).
- `StartApi.StartActException.message(locale)`: confirmed server English messages bypassed `ErrorTexts.title` when `code != null`, and `codeOf()` missed top-level `code` fields (`refusal.code() != null` fixed both in `88ef1aaf` and `510de778`).
- `OperatorRefusedException.java:285`: Sonar `java:S4449` triggered because `extracted.reason()` is `@Nullable`; assigning to local `rawReason` resolved it cleanly (`3e490b4e`).

## 4. Findings

- **Self-review Round 1 (`19a5303a`, Changes Required):**
  - Reverted out-of-scope `pm-web-app/src/lib/i18n/catalogue.test.ts` (`96966ee6`).
  - Synced stale `doc/design/terminal-client/26-cleanup.adoc`, `doc/design/shared/texts-and-languages.adoc:183`, and `PlanCommand.refuseRead` Javadoc (`96966ee6`).
  - Added `EpicViewFormatting.waitReasonLine` key-swap mutation proof and missing failing log IDs (`96966ee6`).
- **Self-review Round 2 (`19a5303a` on `96966ee6`):** `clear`.
- **CodeRabbit inline `PRRC_kwDOVBOtss8AAAABHNBHeg` (thread `PRRT_kwDOVBOtss6-62EQ` on `StartApi.java:400`):** Fixed in `510de778` (red test `ccebd961`), replied and resolved. Disposition: `coderabbit inline PRRC_kwDOVBOtss8AAAABHNBHeg — 510de778`.
- **SonarCloud on `510de778`:** 2 open issues — `AaI5cn7-VSE_i2eixgb0` (`java:S1192`, `AnswerCommand.java:170`) and `AaI5cn3sVSE_i2eixgbz` (`java:S4449`, `OperatorRefusedException.java:285`). Fixed in `3e490b4e`; `a358cb01` confirmed `0` open issues, `0` hotspots, `gate_status: OK`.
- **GitHub CI on `a358cb01`:** All checks green (`build / conclusion`, `integration-tests / conclusion`, `SonarCloud Code Analysis`, `dependency-review`).

## 5. Reviewers

- `coderabbit` (`required_bots`): reviewed `96966ee6` (`PRR_kwDOVBOtss8AAAABb0Y4Ig`, `review_complete_after_handling=true`); 1 inline finding addressed in `510de778` and resolved. Not re-triggered on later heads per `review_complete_after_handling=true` and `review-gate` (`merge_allowed=true`).
- `sourcery` (`optional_bots`): hit weekly 250k budget at `2026-12-03T00:52:35Z` and `00:53:46Z`, then auto-reviewed `a358cb01` (`PRR_kwDOVBOtss8AAAABb01Z-g`, `APPROVED`, 0 issues).

## 6. Operator questions

- None asked. Note on inbox read: `inbox_read_command` with `--plan-id 228-cli-routed-minors` failed regex validation (`invalid_target_plan: ^[a-z][a-z0-9-]*$`); reading with `plan-228-cli-routed-minors` succeeded cleanly (`no_mailbox`) on all 3 reads.

## 7. Rule check

- guard: none on this harness (unenforced).
- `spec_source=ledger_worktree` (no `spec_differ`); `executor-skew=match (0.1.2210)`.
- All 3 mailbox reads performed (`no_mailbox`). Feature worktree removed cleanly without force (`git worktree remove`); branch pruned and `main` updated via `switch-and-pull`.
- Note on D3 before-capture helper tree: `git-workflow worktree-create --detach --base 237edc93` created `.plan/local/worktrees/228-cli-routed-minors-base` with `executor_in_worktree=absent`, so `cp` copied `.plan/execute-script.py` into that disposable detached tree to run the routed `before` capture (`99447fad6eef414d9dc95616c2ef746a`), then removed the disposable tree with `git worktree remove --force` after copying captures to `.plan/temp/terminal/PLAN-228/before/`.

## 8. Build server

- Setup preflight: `ready`.
- Mechanism counts: `18` `daemon_longpoll`, `0` `in_process_fallback`, `0` `degraded`, `0` `killed`.

## 9. Residue

- Pre-existing `PLAN-174-cleanup-delete-80x24-de.after.txt` col-80 mid-word wraps and English fixture/date words remain in both before/after captures.
- Scratch artifacts kept under `.plan/temp/rb-228-cli-routed-minors/` and `.plan/temp/terminal/PLAN-228/`.

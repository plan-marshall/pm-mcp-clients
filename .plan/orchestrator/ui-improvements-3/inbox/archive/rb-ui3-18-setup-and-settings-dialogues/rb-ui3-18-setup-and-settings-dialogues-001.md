envelope_version=1
sender_type=plan
sender_id=rb-ui3-18-setup-and-settings-dialogues
epic=ui-improvements-3
kind=landing
created=2027-01-01T05:52:24Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-18-setup-and-settings-dialogues
epic=ui-improvements-3
pr=#1089
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=0
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2371
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=2
review_body_findings_handled=2
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

## Deliverables

1. **What a state shows** — not fully met as written: `order: test-first` for `SetupSettingsDialogueFindingsTest` (failing base `a60df50a1`, log `.plan/local/plans/NO_PLAN/build-results/pm-api,pm-operator/maven-2027-01-01-004302.log`; passed at final `83b0b224`), but CR2-232's assertion was tightened after that base run, CR2-028 remains open (the runtime/mock serves no reject link on the steward proposal; ask to core/daemon), CR2-244 is not met (no distinct dictation state is served to show the allowed state), and CR2-237 was already covered by existing scenario tests. Design document: `doc/design/terminal-client/08-transcripts-later.adoc` updated; the other state texts already described the shown fields.
2. **Choices, keys and help** — not fully met as written: `order: test-first` for `SetupSettingsDialogueFindingsTest`, `StateDialogueTest`; CR2-221/222/245/251/233 covered, while CR2-219 (no preview of parameter choices before Enter), CR2-235, and polish CR2-380/381/384/385 remain partial/open (shared catalogue and prompt-weight rules are not fully covered by this PR; ask to the operator/design for the remaining wording choices).
3. **The step line** — not fully met as written: `order: test-first` for `SetupSettingsDialogueFindingsTest.projectStepLineNamesItsProject`/`leavingProjectSetupNamesProject`, `AsciiOutputTest.stateDialogueIsAscii`, `StateDialogueRolesTest`; CR2-037/252/308 covered, CR2-246 not met (the counter/name contradiction depends on served states the mock does not expose; ask to core/daemon).
4. **A project's setup** — not fully met as written: `order: test-first` for `ProjectCommandTest.projectAddPilotShowsAndSendsTheValue`, `projectSetupStepOpensDialogue`, `projectSetupOwnStepAcceptsTheOperatorState`; CR2-025/162 covered, CR2-178 not met (the mock serves only `project.identity` as a reusable state, not the what-to-change choice for an enrolled project; ask to core/daemon).
5. **Tokens** — not fully met as written: `order: test-first` for `CredentialsCommandTest` usage/status/held-plan/removed-status/expiry-timestamp cases and `CredentialsVerbsTest.migrateRunsTheStoreAsp`; CR2-031/032/234/236 covered and the listing now reads live status, omits `not_found`/404 entries, fails on malformed status and quotes copied commands; CR2-033 is implemented in `SecretReader` but has no dedicated failing-base test, and CR2-206/207/225 remain partial/not met (provider check dates and the plain confirm/check prose are not served as separate fields; ask to core/daemon).
6. **The settings** — not fully met as written: `order: test-first` for `ConfigAspectValuesTest.valueOutsideTheKnownSetIsRefused`, `ConfigAspectValuesTest.changedByAnotherClientIsNotAttributedToTheArgument`, `ConfigSettingsTest.menuExplainsAnItemOnQuestionMarkOne`, `ConsentWithdrawTest.everyConsentKindNamesItsStep`, `ControlCommandTest.settingsShow`; CR2-024/230/231/233/238/240/242/374 and the kit consent steps/doc covered, while CR2-035/036/209/227/239/241/258 remain partial/not met (cleanup preview, result summaries, consent timestamp formatting and shared styling require design/runtime fields; ask to design/core).

Per-head runs: `module-tests` was run on each pushed head `bfc12714`, `2be87897`, `2a61c6b4`, `9df01d5f`, `22a0f908`, `cfd26cfc`, `34d92cdd`, `9d7caa81`, `00cfe022`, `6da4e4c8`, `83b0b224`; local `verify` green at final head `83b0b224` (plus merge-base verification) and the profile's browser gate `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=21180 -Dpm.web.port=21181` ran green. Test evidence order and base-run identifier are named in the PR body's **Test evidence** section.

## Personas and skills

Per step: `plan-marshall:persona-implementer`, with the declared domain skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`; no additional skill was added for surface drift. Commits carry the resolved trailer `Co-Authored-By: plan-marshall <noreply@cuioss.de>`.

## Hypotheses

- D1/D2 state and prompt rendering: confirmed in `StateDialogue.java`, `AspectRunSource.java`, `ProjectCommand`, `CredentialsCommand`, `ConfigCommand`; the runtime-served gaps (CR2-028/178/244/246) remain as asks.
- D3 step line/leave label: confirmed in `StateDialogue.java` and the project-onboarding source.
- D4 project setup: confirmed in `ProjectCommand.java` (`PilotSource`, initial frame from `source.choose(step)`).
- D5 tokens: confirmed in `CredentialsCommand.java`, `SecretReader.java`; CR2-206/207/225 remain partial because the status payload does not carry separate check dates/prose.
- D6 settings/consents: confirmed in `ConfigCommand.java`, `ConfigAspectRun.java`, `AspectRunSource.java`; remaining polish items are listed in the Deliverables section.

## Findings

Self-review found no open issue; the PR comment cycle was fully handled: CodeRabbit body findings `coderabbit nitpick nitpick-1` and `coderabbit additional additional-1` are disposed in `22a0f908`; all CodeRabbit/Sourcery threads (including the 21 Sourcery findings on `6da4e4c8`) were fixed or answered with reasons and resolved; `review-gate` at final head reports `unresolved_review_threads: 0`, `review_body_findings_total: 2`, `review_body_findings_handled: 2`, `merge_allowed: true` (`all_handled`). CI, Sonar and the test transcript evidence for the final head were green; Sonar's 52 initial new-code issues were driven to 0 confirmed open new-code issues at `83b0b224`.

## Reviewers

- **coderabbit** (required; resolve marks `quota_limited=true`, `review_complete_after_handling=true`): reviewed the PR heads through `cfd26cfc`; findings handled in `9df01d5f`, `22a0f908`, `cfd26cfc`, `34d92cdd`, `9d7caa81`; its final re-trigger on the last head was refused by quota (awaitable window notice, recorded), so the standing review authorization applies on the record of its qualifying review plus all findings/threads handled and `review-gate` passing.
- **sourcery** (optional; `quota_limited=true`, `review_complete_after_handling=false`): reviews through `6da4e4c8` produced 29 findings across the cycle; all fixed or answered in `34d92cdd`, `9d7caa81`, `83b0b224`; the final trigger on `83b0b224` was silent (review check skipped, no new comments) and no new finding was left unresolved.
- PR body dispositions: `finding: coderabbit nitpick nitpick-1 — 22a0f908`, `finding: coderabbit additional additional-1 — 22a0f908`.

## Operator questions

None asked. No model switch occurred; the runtime stamp is `opencode` / `deepseek-v4.1-flash/high` / `high`; `plugin_version=unknown` (runtime-info seam); `guard: none on this harness (unenforced)`.

## Rule check

The `guard: none` path means no guard log was kept (`guard_log` path read; no enforcement). No rule violation remained in the delivered source: the run read `spec_source: ledger_worktree` with no `spec_differ`; no generic exception was added; no new dependency; no timer wait; tests use `Generators`/`@EnableGeneratorController` for new input-bearing test cases and literals only for contract/wire expectations; no direct `gh` or build-wrapper invocation was made (all builds and CI reads went through the resolved `build-maven` and `tools-integration-ci` commands). Build-server routing was `daemon_longpoll` throughout with no fallback; two intermediate routed test builds failed on mid-edit compile errors (`8fb5de...`, `91d222...`) and were rerun green after the fixes; the final `verify` and browser-suite runs were green. Worktree cleanup was done without force after a clean status; branch local+remote pruned; main switched-and-pulled to `b11a4b03`.

## Build server

Preflight `ready`; builds: `daemon_longpoll` (all routed builds), `in_process_fallback`: none; fallbacks: none; no killed jobs. Job evidence includes final verify `65bb5a29ec9647a2ba27cc45eaadfc6b`, browser suite `a160cf4f2b18444081c24dc2a5118b24`, and merge-queue run `53095164419`.

## Residue

- The worktree was removed cleanly and the local branch pruned; no cleanup is owed.
- Open/partial findings listed per deliverable above are residue for follow-up work; CR2-028/178/244/246 and the provider/check/consent fields need runtime/daemon support or operator/design decisions before their client changes can land.
- The base tree used for the failing evidence was removed; its recorded log remains at `.plan/local/plans/NO_PLAN/build-results/pm-api,pm-operator/maven-2027-01-01-004302.log`.

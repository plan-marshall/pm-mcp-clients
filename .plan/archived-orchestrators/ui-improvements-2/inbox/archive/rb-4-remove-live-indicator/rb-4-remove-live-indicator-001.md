envelope_version=1
sender_type=plan
sender_id=rb-4-remove-live-indicator
epic=ui-improvements-2
kind=landing
created=2026-12-16T00:41:33Z

```landing-facts
schema=landing-facts/1
plan_id=rb-4-remove-live-indicator
epic=ui-improvements-2
pr=#867
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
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

## 1. Deliverables

- **D1 — The badge is removed** — **met**; order: `none`; test: catalogue test + vocabulary lint (`maven-2026-12-15-192359.log`, `maven-2026-12-15-193719.log`); commit `f113024b` (removal/rename), amended in `7edd4ce5`/`39583537` for the offline notice work; final head `489099aa` checks green.
- **D2 — The way back after the stream gave up is stated, and it is not a permanent badge** — **met**; order: `test-first`; tests: `ErrorState.test.ts` compact/titleLevel, `layout.test.ts` four stream states + notices slot + retry + unreachable suppression, `catalogue.test.ts` literal `en`/`de` keys, `MockRuntimeEngineTest.streamOnlyHookDropsStreamsWhileApiAnswers`, `chrome.spec.js` stream-offline e2e step, `error-pattern.spec.js` unreachable-page assertion; failing run commit `f113024b`, output identifiers `maven-2026-12-15-182027.log` (3 web tests failed) and `maven-2026-12-15-182404.log` (e2e drop returned 404) and job `86c01cd9b0be436cb8a99e80f7c52e32` (mock 404); passed at `7edd4ce5` (`maven-2026-12-15-190040.log`, 324 e2e passed) and final merge head `489099aa` (`maven-2026-12-15-235456.log`, 324 passed); commits `7edd4ce5`, `39583537`, `6efc0e78`, `b7f502b4`, `aca1558c`, `c3ffeef6`, `d977c3e4`.
- **D3 — Browser check** — **met**; order: `none`; 24 views checked (1440/1024/390 px × en/de × light/dark × connected/offline); connected: search trigger and machine chip in place, no badge, no gap, no notice, no overflow, top bar 45 px at 1440/1024 and 91 px at 390; offline: compact `ErrorState` at top of content area above `main`, H2 title, one line, no mark, no fix sentence, cause folded in closed `Details`, `Try again`/`Erneut versuchen`, notice height 45 px desktop and 61 px at 390; restored hook and clicked `Try again` in browser and the notice vanished; screenshot files `.plan/temp/playwright-mcp/plan4-connected-{1440,1024,390}-{en,de}-{light,dark}.png` and `plan4-offline-{1440,1024,390}-{en,de}-{light,dark}.png` (24 files exist).
- **Per-head test runs** (module-tests / test-compile where run): `6efc0e78` — module-tests `b174bffe`, test-compile `60ff756f`; `b7f502b4` — module-tests `24b0023e`, test-compile `5913bfdc`; `c3ffeef6` — module-tests `a184a746`, test-compile `95c1d730`; `d977c3e4` — module-tests `bebb2412`, test-compile `5260c89e`; `d5e29fd6` — module-tests `1ba444ef`, test-compile `28dabc1c`; final head `489099aa` — module-tests `f1d59971` (6178 tests), test-compile `1b6ed192`; e2e runs at `7edd4ce5`, `c3ffeef6`, `d977c3e4`, `489099aa` all 324 passed. The PR body's **Test evidence** section carries the order and failing-run identifiers for a later reader after the branch is gone.

## 2. Personas and skills

- D1/D2: persona `plan-marshall:persona-implementer`; declared domain skills `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`, and for D2 `pm-dev-java:java-core`, `pm-dev-java:junit-core`.
- D3: persona `plan-marshall:persona-integration-tester`; domain skill `pm-dev-frontend:javascript`.
- D1/D2/D3 skill declarations: as above (none of the deliverables said `skills: none named`).
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`; modern-web-guidance guides applied: `content-first-noise-reduction`, `accessibility`, `html`.

## 3. Hypotheses

- **HYPOTHESIS (D2): no other view reads `runtimeStore.streamState` for display** — **confirmed**: `Chat.svelte:657` reads its own `chatState.streamState`; the new shell notice at `+layout.svelte:360` is the only display read of the runtime store's state; `runtime.ts:996` writes `offline` on failed initialization.
- Verify-first clause (D2): re-read `runtime.ts:1010-1025` (`retryEventStream`) and `AppShell.svelte`'s notices slot before implementing — done.

## 4. Findings

- Self-review round 1: all 3 deliverables met; fixed the false `runtime.ts:994` comment and the inaccurate `MockRuntimeEngine.streamDropped` locking comment in `6efc0e78`; historical `doc/claude_review/` records and out-of-Expected-Surface comments left as history; editing `error-pattern.spec.js` was required by the D2 "no notice" Done-when. Round 2: clear — no code/Done-when finding open.
- CodeRabbit inline stream-states (thread `PRRT_kwDOVBOtss7Epuw9`): fixed in `b7f502b4` by exporting `EVENT_STREAM_STATES` and deriving the test cases; bot marked addressed; thread resolved.
- CodeRabbit inline stream-recovery (thread `PRRT_kwDOVBOtss7Epuw-`): fixed in `aca1558c`/`c3ffeef6` by awaiting reconnection, broadcasting `decision.opened`, asserting the polite live-region title and nav count; bot acknowledged "the event-specific assertion addresses the finding" at 22:23:24Z; thread resolved.
- Sonar `java:S3776` (`AaJ7h82VhSSGeiHdwC-6`) and `java:S1117` (`AaJ7h851hSSGeiHdwC-7`), introduced by the first mock hook version, both fixed in `d977c3e4` (split GET/POST control dispatch into a switch helper; renamed shadowing test variable); final Sonar read at `489099aa`: 0 confirmed open issues.
- CI build / quarkus-alignment failed once on external Maven Central HTTP 429 (unrelated); workflow rerun green on `489099aa`.
- Local flaky existing tests encountered and rerun green: `pm-operator` `TuiScreenTest.levelChangeLeavesNoResidue` (once), `OverviewFullScreenTest.shouldFilterAndClearWithEsc` (once), `ConsoleSettingsTranscriptTest.machineSettingsClockMovedForward120Days` (once), and `pm-mock-runtime` chat timing timeouts on `ChatProposalsTest`/`ChatReplyEventsTest` (once under load).
- Sourcery (optional) refused: monthly reviewed-lines allowance exhausted (20:59Z), re-triggered after merges; no review obtained, optional so non-gating.
- Mailbox: `mailbox_state: no_mailbox` (never delivered) at setup, before self-review, and before merge gate; no delivered items.

## 5. Reviewers

- **coderabbit** (required): reviewed head `6efc0e78` (formal COMMENTED review plus risk marker `coveredCommitId: 6efc0e78`; `review_complete_after_handling: true`); findings handled; no re-trigger required for later heads; final `review-gate --required-reviewer coderabbit`: `merge_allowed: true`, `all_handled`; `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`.
- **sourcery** (optional): refused on quota; re-trigger posted; no review; non-gating.

## 6. Operator questions

- None asked (no question-tool call in the run; no free-text operator messages).

## 7. Rule check

- `guard: none on this harness (unenforced)` — nothing was enforced by a tool-call guard; no "all kept" claim is made and no guard-log line is reported as if enforced.
- Spec read: `spec_source: ledger_worktree`; no `spec_differ` marker. Executor-skew verdict: `match` (executor 0.1.2266, lane 0.1.2266).
- Rule deviations: the test-first e2e red run used default ports 7420/5173 because the daemon dropped the env prefix (`maven-2026-12-15-182404.log`), not the assigned 20040/20041; all later e2e runs used `-Dpm.mock.webPort=20040 -Dpm.web.port=20041` and port 20040 was confirmed in the logs. All builds were routed (`daemon_longpoll`), no in-process fallback was used.
- Shell/file discipline: edits and tests lived in the worktree; no shell file reading/search commands (no cat/ls/grep/find/head/sed), no shell pipes/&&/loops; one executor notation typo (`tool-integration-ci`) returned Unknown notation and was corrected; no repo files edited in the main checkout; `.plan/` writes were temp/progress plus the CI body slot and the final landing message. Sub-agents: 2 self-review rounds (round 1 findings fixed, round 2 clear); no restarts/killed sub-agents. All 24 browser screenshots are present and were inspected by the self-review sub-agent.

## 8. Build server

- Setup preflight: `ready` (project registered, daemon reachable).
- Build mechanisms: `daemon_longpoll: 44`, `in_process_fallback: 0`; fallbacks/retries: none (no degraded submit, no `executor_absent_from_worktree`, no launch-fault retry). Three bound expiries were recorded and continued: first full package at 300 s, two verify attempts at 635 s / 1200 s; subsequent split/verify runs were green. Flaky existing tests caused reruns (listed in Findings). Final head `489099aa`: verify `20d1ff63` (6178 tests), pre-commit verify `be447d36` (6178 tests), module-tests `f1d59971` (6178 tests), test-compile `1b6ed192`, e2e `maven-2026-12-15-235456.log` (324 passed, ports 20040/20041), CI run `49677962984` green after 429 rerun. No `killed` jobs. No `runtime_stamp_reason` was reported.

## 9. Residue

- Historical `doc/claude_review/` records still mention the former live indicator (kept as history; the design docs `doc/design/web-app/README.adoc` and `onboarding.adoc` were updated as specified).
- Optional Sourcery review remains refused on monthly quota; it never gated the merge.
- Nothing else left open; worktree removed, branch removed locally and remotely, main checkout updated to `3d74ce71`.

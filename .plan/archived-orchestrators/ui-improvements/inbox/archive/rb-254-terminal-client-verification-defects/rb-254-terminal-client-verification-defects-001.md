envelope_version=1
sender_type=plan
sender_id=rb-254-terminal-client-verification-defects
epic=ui-improvements
kind=landing
created=2026-12-10T11:42:50Z

```landing-facts
schema=landing-facts/1
plan_id=rb-254-terminal-client-verification-defects
epic=ui-improvements
pr=#806
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=5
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

guard: none on this harness (unenforced).

# PLAN-254 — the terminal client's needs rows, help text, arrival line, ended-work key and 80-column footer, plus the decision chat's tests

PR #806, merged by the merge queue; merge commit `51b2fe3b2d3cd625ca0d0911907437ae578aff2d`.

## 1. Deliverables

Recorded per Done-when; the PR body's **Test evidence** section carries the same table for a reader after the branch is gone. "met" below means the Done-when's criteria hold on the merged head.

- **D1.1 `NeedColumnsTest`** — met, `order: test-first`. `NeedColumnsTest.machineRowNamesTheKindOnce` (en/de × 120/80); red at `ca4666c3` (18 run, 4 failed: the subject repeated the kind word), green after `12fd4b7d`. Failing output: `.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-10-075816.log` (pre-fix) and the parent job log `710da9ab…` (that job-log file lived in the branch worktree and is gone).
- **D1.2 capture** — met, `order: none`. `.plan/temp/terminal/254/after/overview-needs-{120,80}-{en,de}.txt`: `! cleanup d… blocks nothing · …` / `! credential blocks nothing · …` (de `! Aufräumen…` / `! Zugangsda…`); the subject cell is empty, the act cell keeps the verb.
- **D1 (What) catalogue key** — met, verified: no key became unread; `overview.needs.subject.cleanup` is still read by `pm-web-app/src/lib/stores/attention.ts` (out of boundary).
- **D2.1 German help** — met for the description, the help option and the version option (root and the `status` subcommand), `order: test-first`; red at the base tree (root 6 failures, no-English 3, subcommand 3), green after `8e59fb8b`. Noted: the subcommand's own option texts (`--project`, `--by`) stay English — L3-12.
- **D2.2 guard** — met as written, `order: test-first`: `LiteralTextGuardTest.Annotations` plants a `@Command(description = "…")` and fails; the real sources pass. Scope is the root command's file (see Residue).
- **D2.3 `de` non-UTF-8 `--json --help`** — met, `order: test-first`: red at the base tree, green after `8e59fb8b`.
- **D3.1 arrival line** — met, `order: test-first`: `EntryFlowTest.reportsArrivalNoticeNamesTheAge` pins the line by the display's moment and the `2 ` count, with no ISO instant; red before `bba31852`.
- **D3.2 captures** — met for this plan's captures (`console-arrival-120-{en,de}.txt`, `console-find-120x30-{en,de}.txt`) after the German grammar fix in `83171053`: `since 13 Oct, 10:00` / `seit 13. Okt., 10:00`. `PLAN-174/*`'s archived instant is left as that plan's record (see Residue).
- **D4.1 `E` on a needs row** — met, `order: test-first`: `OverviewReturnLevelsTest.endedLevelOfANeedsRowUsesTheItemsProject` + `…PlacelessNeedsRowOpensNothing`; red at `ca4666c3` (ENDED vs OVERVIEW), green after `39dad4e2`.
- **D4.2 captures** — met: `overview-120-{en,de}-E` regenerated into `.plan/temp/terminal/254/set15/`, `Ended work · pm-mcp-clients` / `Beendete Arbeit · pm-mcp-clients`, no `%3A`.
- **D5.1 footer test** — met, `order: test-first`: the plan footer at 80 keeps `a`, `Enter open`, `Esc back`, `?`, `q leave` and ends `? more`; red before `f2b31dc4`.
- **D5.2 ITs and captures** — met with the named relaxation: `TuiCapabilityIT.helpOverlayShowsAllKeys` and `footerHasNoResidue` green (the latter now accepts `? help` or `? more`, never both); `plan-80-en` and `PLAN-50/plan-view-80x24-en.txt` show the fixed footer. Every changed 80-column footer: the overview (gains `q leave`, ends `? more` alone) and the plan view (gains `q leave`, ends `? more` alone); the activity footer fits and keeps `? help`.
- **D6.1 reject + the four queued-revision cases** — met, `order: mutation-after`: `AnswerChatTest.rejectDropsTheProposal` fails when `WorkChatDialogue`'s reject call is flipped to accept (`.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-10-084852.log`); `ChatRevisionTextTest.pausedPlan`, `StartChatDativeTest.dialogueCarriesTheDative`, the two level paused cases and the two removal cases fail when their production line is reverted (`maven-2026-12-10-084703.log` for the helper and the carrier, `maven-2026-12-10-093456.log` for the two per-level paused wiring lines).
- **D6.2 `StartChatDativeTest`** — met: `@EnableGeneratorController`, inputs from `Generators`, and the dative→nominative mutation fails `dialogueCarriesTheDative`.
- **D6.3 `./mvnw -pl pm-api,pm-operator verify`** — met: 4928 tests green; no timer wait added (the new tests wait on latches or the fixture, never `sleep`).
- **D6.4 Sonar** — met: `sonar_open_new_issues=0` (confirmed at `6878c5b1`), rules `none`, gate `ok`.
- **D6 left open** — answered-elsewhere, the hold's release, Ctrl+C in the chat and the waiver `chatTarget` guard are **not covered**. The waiver guard is unreachable (answering a waiver never calls `chatTarget`); the other three need a terminal/stream state the `AnswerChatTest` fixture does not drive deterministically (an SSE `chat.ended` push races the prompt's next read — an attempt is in the build history and was dropped as flaky). **Deliverable 6 is therefore not fully met.**

## 2. Personas and skills

- Persona for every deliverable: `persona-implementer` (the spec's `Persona: implementer`); self-review rounds and the PR triage: `persona-code-reviewer` (dispatched as the sub-agent standard).
- Domain skills per deliverable, all six: `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `plan-marshall:ref-code-quality`.
- `skills added: none` — no deliverable left the Expected Surface's modules.

## 3. Hypotheses

- **Confirmed** — placeless credential/cleanup subject repeats the kind (`OverviewFormatting.java:490-496`).
- **Confirmed** — Picocli 4.7.7 reads `pm-operator.usage.description` and `mixinStandardHelpOptions.help`/`.version` (docs + the rendered help).
- **Confirmed** — the arrival line passed the ISO instant (`EntryFlow.java:446`).
- **Confirmed** — `E` took the row id as a project id (`OverviewFullScreenApp.java:3265-3271`).
- **Confirmed** — `fit`/`keepCells` reserved two cells for the one `?` key (`TuiKeyRegistry.java`).
- **Confirmed** — the chat's reject, the dative carrier and both queued-revision cases had no test.
- **Refuted** — the deliverable's premise "the behaviour exists" for the paused queued revision: `ChatRevisionText` ignored the plan's state, so the design's rule (`shared/plan-view.adoc:261-264`) was added in `8a3d64b9`. Its evidence for that clause is `test-first`, the four tests are `mutation-after`.

## 4. Findings

- Self-review round 1: 16 findings. Fixed: the D4 named captures regenerated; `Enter open` restored; the arrival-line anchor corrected to `24-reports.adoc#arrival`; the PLAN-50 blob set trimmed to the two named files; the count assertion tightened; the strict footer prefix added; generated fixture ids; the reject fixture drops the proposal. Stated open: D6's four paths and the guard scope. Round 2 verified every fix and reported no new defect.
- PR comments: CodeRabbit's six inline findings — fixed in `83171053` (German arrival grammar via `TimeStyle.SHORT`, strict footer prefix, `2 ` count token, `Generators`), or answered with a reason (the paused-rule concern names `pm-mock-runtime`'s `ChatRegistry`, excluded by the boundary; the `E` capture already shows the ended screen). All six threads replied to with the commit or the reason and resolved; the review-body nitpick fixed in `83171053` and answered on the PR. Sourcery refused on quota, optional.
- Sonar: one `java:S3776` at `OverviewFullScreenApp.openEndedLevel` — fixed by extracting `scopeProjectIdOf`/`overviewScopeProjectId` (`2207bc8f`); the head of the merge reads 0.
- CI: one flake, `StartScriptTest.backgroundRunWritesPidFile » JUnit Failed to close extension context`; the job was re-run and green.

## 5. Reviewers

- `coderabbit` (required, `quota_limited`, `review_complete_after_handling`) — triggered 2026-12-10T10:10Z at `c4502409`, reviewed (marker `final_review_risk_coverage`, `kind=reviewed`, `coveredCommitId=c4502409`); all six findings handled; no re-trigger for the later heads, per the done exemption. The latter were produced by that review's own findings.
- `sourcery` (optional) — refused on quota: "10,000 reviewed lines for this month; reviews resume 21 December 2026". No gate.

## 6. Operator questions

None asked.

## 7. Rule check

- `guard: none on this harness (unenforced)` — no tool-call guard log exists for this run; no guard refusal to attribute.
- Spec read: `spec_source=ledger_worktree`; no `spec_differ` marker (the two copies did not differ). `executor-skew`: `match` (executor and lane `0.1.2266`).
- Kept: one deliverable per spec order; every red test committed before its fix for D1–D5 (test-first), D6 committed as tests + the one production rule it needed; every build through the seam; every CI action through `ci`; no `gh`/`glab`, no direct build wrapper, no `javac`, no ad-hoc verifier; worktree-only edits; no `.plan/orchestrator` write except this message; commit trailers.
- **Not kept, disclosed**: one `perl -0pi` in-place edit of a test file (`ChatRevisionTextTest`) to update a call signature — a shell edit instead of the edit tool. Several read-only shell probes of build logs outside the repository (`grep`/`tail`/`wc`/`ls`) and one `find` for the Picocli jar in `~/.m2`. The base-tree test copy and restore used `cp`/`rm` as §1 prescribes. No guard existed to record any of it.
- Build-server: preflight `ready`; every build `daemon_longpoll`; no launch fault, no killed job. One bound expiry: the full `verify -Ppre-commit` hit the 900 s bound mid-reactor and was continued with the scoped `verify -Ppre-commit -pl pm-operator -am` (6028 tests green), then the merge head ran the full `verify` green.
- Restarts: none. Sub-agents: one reviewer, two rounds.

## 8. Build server and gates

- Gates at the merge head `6878c5b1`: full `verify` 6139 tests green (`.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-10-112947.log`, BUILD SUCCESS); CI green (Maven Build, Integration Tests, SonarCloud); `sonar-gate` `merge_allowed: true` on a 0 count.
- Earlier in the run: `verify -pl pm-api,pm-operator` 4928 tests, `verify -Pintegration-tests -pl pm-api,pm-operator` 154 ITs, full `verify` 6138, `verify -Ppre-commit` 6138 (rewrites committed `7df89d38`, re-run clean), scoped pre-commit 6028 after the review fixes, scoped pre-commit 6029 after the PR's inline fixes.
- `runtime_stamp_reason`: none carried; `PLAN-254.txt` capture set and the `screen-captures/PLAN-50/` named capture are the committed terminal evidence.

## 9. Residue

- **D6**: answered-elsewhere, hold release, Ctrl+C and the waiver `chatTarget` guard uncovered — the deliverable is not fully met (see §1).
- **L3-12**: the annotation guard covers the root command only; ~350 live literals of other commands/options remain, and the German subcommand usage still shows `--project`/`--by` in English.
- **`PLAN-174/*`**: the archived console captures still carry the old ISO instant; they are that plan's record and were not rewritten.
- **Ledger**: the status file of this plan and the orchestrator's own bookkeeping are the orchestrator's to settle; this message is the landing.

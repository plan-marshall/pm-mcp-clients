envelope_version=1
sender_type=plan
sender_id=rb-28-identity-marks-wire-and-choice
epic=ui-improvements-2
kind=landing
created=2026-12-23T00:06:38Z

```landing-facts
schema=landing-facts/1
plan_id=rb-28-identity-marks-wire-and-choice
epic=ui-improvements-2
pr=#924
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=claude
model=unknown
effort=unknown
plugin_version=0.1.2304
executor_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: present

Merged: PR #924, merge commit `cec6bcba7a6113229d5811b719840af3f5a64ce0`, head `e50955a356c0d4984ebd50362404d261e510b38f`, 113 files, +3524/-471.

The review-body numbers above are what `review-gate` reports and they are wrong for this PR: its parser does not read CodeRabbit's "· N" section titles. The review body held 8 findings, all handled by hand (§ 4).

`model` and `effort` are what `resolve` measures. The session itself states `claude-sonnet-5-6` at effort high.

## 1. Deliverables

The order of each Done-when is also in the PR body, section **Test evidence**.

**D1, the mark on the wire, in the mock and in the terminal: met.** The wire form (member names, proposal read, `project.mark_changed`, `epic.mark_changed`, settings routes) is the clients' CANDIDATE contract until the daemon owner confirms it. Commit `70aa1d83`, with fixes `7613920f`, `fcbe7fb2`, `0c1b7981`, `eb03bfb7`, `ec08717a`, `0c819640`, `a07f7823`.
- Derivation rule, literal examples and generated ids: `IdentityLettersRuleTest`, `test-first`, failing run `db0600fc` plus tests and a stub, job `49bdf7cd9f494a4888035bcbdf7fcd09`.
- Taken pair refused with alternatives, archived pair accepted: `IdentityMarkScenarioTest`, `test-first`, same run.
- `[CL]` in the overview line, no brackets without a mark: `IdentityMarkTerminalTest.overviewLine`, `test-first`, same run with generated letters. The literal `[CL]` was pinned in `fcbe7fb2` (order `none` for the literal).
- `verify -pl pm-api,pm-mock-runtime,pm-operator -am` passes: covered by the full `verify` at `e50955a3` (job `d3afb425`), order `none`.

**D2, the launcher's outcome: met.** Value chosen: `control_failed`. No request to the owner of `pm-mcp-core` was needed. The closed set, `pm-mcp-core/pm-runtime/.../SelfCheckResult.java:114-123`: `ENFORCED("enforced")`, `NOT_REFUSING("not_refusing")`, `CONTROL_FAILED("control_failed")`, `NOT_APPLICABLE("not_applicable")`. `LauncherTest.outsideNotWritable`, `test-first`, failing run `dc76f1b9` plus the test of `c518d705`, job `a5ca2234fb51440fae089509a3cebf3f` (expected `control_failed`, was `not_established`). Fix `9f87e6f2`.

**D3, three tests that prove what they claim: met.** Commit `cb2ddd54`.
- `StartScriptTest.backgroundRunWritesPidFile`: `mutation-after`, `cb2ddd54` with `start.sh` writing `$PPID`, job `183c55c907964386a08f012c1998a1aa`.
- Count-form test, now `ShortNeedKindTest.countFormIsCutToTheNeedCellForEveryKindAndLanguage`: `mutation-after`, `cb2ddd54` with `NEED_COLUMNS` 11, same job (12 of 13 count-form cases fail).
- TE-225 and TE-220: `mutation-after`. At `b33f492c^` (job `faf2d627f4e646f685f62409a3cd9633`) 4 of 7 tests fail: the "9 more: cleanup" line, the shared time column, the omitted repeated sent time, the time column whole at 80. Commit that closed each assertion that passes there:
  - sent time as clock time and localized created age (all of `ReportsD4Test`, `sentTimeDoesNotRepeat`, "today 11:20" / "sent 11:25"): `6d27231b` (#893)
  - time column start and width <= 77: `0b288d8d` (#763)
  - "Unenrolled projects" heading: `ae2564b5` (#64), catalogued by `e0363ff8`
  - `legacy-portal` listed: `ae2564b5` (#64)
  - durations footer: `45addc92` (#435), wording `e0363ff8` (#438)
- A mutation of those fixes (job `498b237d47ab459b82397008f37023b0`) fails 7 of 7 tests. Two assertions were not tripped and were never seen failing: absence of "sent 59 d ago" / "sent last month", and width <= 77.

**D4, the accepted follow-up names its entry: met.** The wire form `entry_id` is the clients' CANDIDATE contract of `pm-mcp-core`'s `state-catalogue.adoc` (lines 139 and 224) until the daemon owner confirms it. `ChatProposalsTest.OpenedEntry` and `StartRegistryTest.FollowUp`, `test-first`, failing run `cb2ddd54` plus tests, job `b72583c292ba4ddeb286b3b31f7e3bd5` (4 of 68 fail; the "none" and "unchanged" cases guard unchanged behaviour and passed before). Commit `38b70872`, restricted to applied follow-ups in `4593446e`.

Module tests and test compile ran and passed at every head pushed to the PR: `eb03bfb7`, `a0064cdc`, `0c819640`, `d27bd57d`, `f0c8110a`, `043ff49d`, `e50955a3`. Earlier branch heads before the PR had full or scoped runs.

Outside the spec, two tests fixed in this PR on the operator's selection:
- `PlanViewScenarioTest` could hang without end (`97665043`).
- `WorkChatDialogueTest.heldLineOfferedAsNextFirstLine` failed in the merge queue and removed the PR from it (`fc4f929a`). It typed its next Enters while the reply's writing reader still read and swallowed them. Proved with a temporary 300 ms delay, not committed: unchanged test fails (job `888dba91`), fixed test passes (job `5fc14b7f`).

## 2. Personas and skills

- D1 to D4: `persona-implementer`; tests under `persona-module-tester`; skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- Self-review rounds and PR comment triage: `persona-code-reviewer`.
- No skill added for surface drift. No global skill declared.

## 3. Hypotheses

- D1, where the proposal travels: settled before the run by § Core's Answer as a read; built that way.
- D1 verify-first: core's answer read (`rb-cl-97-identity-marks-001`, PLAN-CL-97, ADR `core-config/015`) and § Core's Answer states it. One conflict it did not compare: the glyph set. Core's `IdentityGlyph.java` and `doc/design/web-app/components-identity.adoc` § Glyph Set share 13 of 24 names. The operator selected our design set. **Core needs to be told.**
- D2, the runtime's closed set: confirmed, `SelfCheckResult.java:114-123`.
- D4, `openFollowUp` returned a boolean and the event was built before the apply hook ran: confirmed, `StartRegistry.openFollowUp` and `ChatRegistry` at `cb2ddd54`.

## 4. Findings

**Self-review** (3 rounds, the limit; round-3 fixes not reviewed again):
- Round 1, 9 findings: 1, 2, 3, 5, 7, 8, 9 fixed (`7613920f`); 6 fixed for the ended heading, the other places left; 4 left (the mock has no restore act).
- Round 2, 9 findings: 1, 3, 4, 7 fixed (`fcbe7fb2`); 2 refuted; 5, 6, 8, 9 declined with reasons (residue).
- Round 3, 7 findings: all fixed (`0c1b7981`). A defect in those fixes (stale scripted link answered 409) was found while writing the PR body and fixed (`eb03bfb7`).

**CodeRabbit**, on `eb03bfb7`:
- 9 threads, all replied and resolved: 8 fixed (`4593446e`, `ec08717a`), 1 declined (`XX` only after all 936 pairs).
- outside-diff-1, additional-1: fixed (`ec08717a`; additional-1 removed the compatibility constructors, on the operator's selection).
- additional-2 declined (no web file; glyph ownership open), additional-3 no change needed, additional-4 fixed (`4593446e`).
- architecture-1 fixed (`4593446e`); architecture-2 declined (pre-1.0, no shim); architecture-3 declined (trivial; the terminal re-reads on the event).

**Sonar**: 11 findings at `eb03bfb7`, 10 fixed in `4593446e` / `ec08717a`; one `java:S2184` introduced by a fix, fixed in `0c819640`; `java:S6539` on `MockRuntimeEngine` suppressed by annotation (`a07f7823`) on the operator's instruction. Both `sonar_rest transition` values (`wontfix`, `accept`) answered HTTP 400. At the merge head: 0 open, 0 hotspots, gate OK.

**CI**: at `d27bd57d` `native-image` failed twice because the Maven wrapper download from `repo.maven.apache.org` was refused; third attempt passed. Merge queue run `51177404768` failed on the chat test above; run `51201677959` passed.

## 5. Reviewers

- `coderabbit` (required): reviewed `eb03bfb7` (formal review 2026-12-22T14:10:08Z), triggered once. Not re-triggered: `review_complete_after_handling`, every finding handled. Merge head `e50955a3`; the later heads carry the fixes of its findings and the two test fixes unreviewed.
- `sourcery` (optional): triggered at `eb03bfb7`, `f0c8110a`, `043ff49d`, `e50955a3`; refused for size.

## 6. Operator questions

1. May the run read the named sibling-checkout files? {Allow these reads; Stay inside the repo} — **Allow these reads**.
2. May I also read core's identity-mark records and ADRs? {Allow these reads; Use the spec only} — **Allow these reads**.
3. May I read the rest of core's identity-mark code and tests? {Allow these reads; Use the ADR only} — **Allow these reads**.
4. Which glyph set should the mock accept? {Our design set; Core's set; Accept both} — **Our design set**.
5. The gate rewrites 271 files; what should I do? {Discard, hand-fix mine; Separate reformat PR; Commit all in this PR} — free text **"2, but use skip-bot-review as pr label"**.
6. A test unchanged by the branch can hang; what should I do? {Fix it in this PR; Separate small PR; Leave it, just re-run} — **Fix it in this PR**.
7. Round-3 findings 1 and 2; what should this PR do? {Add both here; Scenario without refusal; Leave both open} — **Add both here**.
8. Round-3 findings 3 to 7, round limit reached; how to continue? {Fix, then open PR; Fix and review again; Leave them open} — **Fix, then open PR**.
9. Removing the short record constructors takes the PR above 100 files; what should I do? {Follow-up PR; Remove them here; Keep them} — **Remove them here**.
10. `java:S6539` still open; how to proceed? {Dismiss as won't fix; Split the class now; Stop before merge} — **Dismiss as won't fix**.
11. SonarCloud rejected the dismissal; how to proceed? {I accepted it, check now; Stop before merge; Split the class now} — free text **"USe the proper SupressWarnings annotation"**.
12. `main` moved by an inbox note; what should I do? {Enqueue f0c8110a now; Merge and re-run gates} — **Enqueue f0c8110a now**.
13. The PR was dropped from the merge queue by a flaky test; how to proceed? {Enqueue again; Fix the test first; Stop, leave open} — **Fix the test first**.

Other operator messages: the `/model` command (kept Sonnet 5.6) and `/effort` (high). No model switch.

## 7. Rule check

Spec read: `spec_source=ledger_worktree`, no `spec_differ`. `executor-skew`: match (0.1.2304). `guard: present`, but no file exists at its log path `.plan/temp/guard.log`, so the list below is from the run's own record and may be incomplete.

Not kept:
- **No commit carries the `Co-Authored-By` trailer**, which the lane and this spec require: a session instruction forbids attribution lines.
- One `git ls-files` in `pm-mcp-core` listed a file name outside the operator-granted reads (not read).
- The round-1 self-review sub-agent read harness-saved command outputs outside the repository.
- Several shell reads instead of the file tools (`grep`, `find -exec grep`, `find`, `wc -l`), and `cp` for base-tree test copies.
- Shell redirects into `.plan/temp/` for large `ci` outputs.
- The base tree's `LauncherTest` was restored by reversing the edits, not from a saved copy.
- Three mistyped git subcommands (`grep-none`, `grep-files`, `grep-placeholder`); nothing ran.
- `--help` probes, one by a sub-agent with an unknown notation.
- Several re-reads of the lane text after a compaction came late.
- The PR exceeds the spec's 100-file limit (operator's selection 9).
- `git restore .` on the branch worktree to drop gate rewrites (operator's selection 5).
- Temporary uncommitted edits for two hang or flake diagnoses, removed afterwards.

Other events: one `ci pr edit` failed (body prepared for create); one build failed to compile (`ERR_ACT_NOT_AVAILABLE`), fixed before commit; `resolve` failed once from the main checkout with `build_command_unresolvable` (its architecture data then named the root module at `.claude/worktrees/stop-exit-status`, written by another session and not touched), was run with `--project-dir` on the branch worktree, and works again now.

## 8. Build server

- Setup preflight: `ready`; `build-routing`: `auto`.
- Every build whose routing line was recorded ran as `daemon_longpoll`; no `in_process` fallback and no launch-fault retry. No exact build count was kept.
- Bound expiries: job `e5ef44fe` (daemon default 300 s), not re-submitted at that bound; job `36064c1a` (explicit 1500 s), the `PlanViewScenarioTest` hang.
- No `killed` job. No `runtime_stamp_reason`.

## 9. Residue

- **Reformat PR still to open** (operator's selection 5): the quality gate's rewrites, from the new `main`, labelled `skip-bot-review`.
- Flaky, not fixed: `WorkChatDialogueTest.oWithAWordThatNamesNoTargetIsAMessage` failed once when its teardown could not delete its temporary directory.
- Operator CLI: keys typed between a reply appearing and its writing reader stopping are swallowed (shown by the test experiment). By reading only, not verified: a half-typed line is dropped when the reply completes.
- Restoring an archived project whose pair is taken is not refused (the mock has no restore act).
- No mark in the terminal's reports, find, cleanup and decisions.
- `epic` without an argument expects an array, the mock serves `{"epics":[…]}` (predates).
- Glyph-set conflict with core (13 of 24 names match).
- The mock's glyph, hue and tone lists repeat the web app's.
- The proposal rule answers `XX` when all 936 pairs are taken.
- `pm-api` carries `identity_mark_in_use` ahead of the documentation specification's error list.
- Terminal tests use hand-written fixtures; other `supplyAsync` tests were not checked for the same hang.
- Two existing tests changed with the new scenario state (`IntentScenarioTest` 45 to 46, `ScenarioStateContractTest`).
- `review-gate` misses CodeRabbit's "· N" titles and reports 0 body findings.
- The PR body names `043ff49d` for its gate runs; the merged head `e50955a3` passed the same gates.
- The mailbox answered `no_mailbox` / `never_delivered` at all reads: it could not be confirmed empty.

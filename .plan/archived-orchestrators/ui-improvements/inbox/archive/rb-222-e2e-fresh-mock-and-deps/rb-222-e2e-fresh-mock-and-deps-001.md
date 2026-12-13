envelope_version=1
sender_type=plan
sender_id=rb-222-e2e-fresh-mock-and-deps
epic=ui-improvements
kind=landing
created=2026-12-01T20:16:00Z

```landing-facts
schema=landing-facts/1
plan_id=rb-222-e2e-fresh-mock-and-deps
epic=ui-improvements
pr=#660
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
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

# PLAN-222 landing

Merged as `166fadaeca5df134e7042683451049352a62beff` (PR #660, head `214ddb7e`). The local `-Pe2e` run now rebuilds a stale mock by `pm-mock-runtime/start.sh`'s rule and stops before any test when the installed web dependencies are out of step with their lock.

## 1. Deliverables

**D1 — the mock is rebuilt when stale, and a browser-free test runs in the default build — met**
- D1.1 (`test-first`, `fresh-state.test.js`): failing run commit `7c5052a2`, `default/maven-2026-11-30-185122.log` (`# tests 8 / # pass 2 / # fail 6`; scenario, catalogue, class and missing-classpath cases red against the classes-only rule); passing at `a433a759`. Commit `a433a759`.
- D1.2 (`mutation-after`, `npm-setup-test`): green `default/maven-2026-11-30-204055.log:3182-3241` (`# pass 8`); mutation `>`→`>=` in the source comparison, failing run `default/maven-2026-11-30-205903.log:3239,3301,3329-3332` (`# fail 2`), reverted. Commit `a433a759`; fixture/tmp-path follow-up `28f218c0`.
- D1.3 (`mutation-after`, two runs at `28f218c0`): `pm-web-e2e/maven-2026-12-01-014135.log:245` rebuild line naming `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`, the `./mvnw compile …` at `:249-405`, `rebuilt in 11699 ms`; the run right after it, `…015345.log:245-247`, `classes are current (370 ms to check)` with no Maven start; both `481 passed`. Mutation (old classes-only condition of `:60-69`): `default/maven-2026-11-30-230201.log:248` shows no rebuild and no Maven start. Commit `a433a759`.
- Deviation: the spec names `scenarios/web-pairing.json`, which is no longer a file (`web-pairing` is an alias for `onboarding#web.pair` in `onboarding.json`, `ScenarioRegistry.java:240`); the touched file is `onboarding.json` and the rebuild line names it.

**D2 — the suite stops when `pm-web-app/node_modules` does not match its lock — met**
- D2.1 (`test-first`, `fresh-state.test.js`): failing run commit `a9125e31` with the check replaced by `return []`, `default/maven-2026-11-30-211539.log:3196-3334` (`not ok 10-13, 15`, `# fail 5`); passing at `e879c834` (`…213316.log`, `# pass 15`).
- D2.2 (`mutation-after`): with `node_modules` moved aside, `pm-web-e2e/maven-2026-11-30-232708.log:246-250` stops before any test with the message; with the config call removed, `…233020.log:251` fails at the webServer start (`sh: vite: command not found`, exit 127). Commits `e879c834`, `2a873852`.

**D3 — `CLAUDE.md` and `AGENTS.md` say what the suite now guarantees — met** (`none`; no failing output exists for a documentation review). `pm-documents:ref-documentation:docs review` on both files: `total_issues: 0` each; every changed line names behaviour D1 and D2 built (re-read at the head while answering the reviewers). Commits `5f38c82e`, `2a873852`, `a9be1b6c`, `214ddb7e`.

Per-head test runs: `module-tests` green at `a433a759`, `e879c834`, `28f218c0` (15/15 setup tests), `6f28d556`, `7dc9cd33`, `a218f455`, `214ddb7e`; `verify -pl pm-web-e2e -am` green at `5f38c82e` and `28f218c0`; `-Pe2e` green at `0e837887`, `28f218c0` (two runs) and `6f28d556` (four runs, see §9).

Measured cost: freshness check 7-29 ms warm (370 ms in the cited run); stale path 11.7-31.9 s; no-op `./mvnw -q compile -pl pm-mock-runtime -am` `real 5.26 s`. The hypothesis is confirmed; the decision did not rest on it.

## 2. Personas and skills

- D1, D2: `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`, `pm-dev-frontend-cui:cui-javascript-project` (loaded as standards; the JS fundamentals and test standards were read).
- D3: `plan-marshall:persona-documenter`; skill `pm-documents:ref-documentation`.
- Self-review and every PR comment: `plan-marshall:persona-code-reviewer`.
- `skills: none named` — no deliverable declared none; no skill was added for surface drift.

## 3. Hypotheses

- "The no-op `./mvnw -q compile` costs seconds to tens of seconds and the check milliseconds" — confirmed: 5.26 s versus 7-29 ms (370 ms cold).
- "`chrome.spec.js:31` was a stale-mock effect" — still unverified. The `-Pe2e` runs at `214ddb7e`'s content are green in 480/482, 481/482, 478/482 and 481/482; nothing in this work shows whether that spec's earlier failure was staleness, so it is not claimed fixed.

## 4. Findings

- Self-review round 1 (all nitpicks; no blocker or defect): quoted the classpath tmp path and made the fixture's "older" ordering real (`28f218c0`); re-ran the head gates and the ordered `-Pe2e` pair for the evidence-order finding. Round 2 verified both and closed the rest on stated dispositions.
- CodeRabbit, review 1 on `28f218c0` (7 Minor findings): AGENTS.md reuse exception (`2a873852`, `a9be1b6c`), millisecond-precision claim (`2a873852`), shell interpolation → `execFileSync` (`2a873852`); mirrored input lists, both-class-directories, timestamp precision and package integrity answered with the plan's own scope (each in its thread and in `review-gate`'s disposition list).
- CodeRabbit, review 2 on `6f28d556` (1 Minor): IDE write during the Maven run precedes the stamp — answered with the `start.sh` parity reason.
- CodeRabbit, review 3 on `a218f455` (2 Minor): the installed-tree claim and the `PM_MOCK_WEB_PORT` reuse case — both fixed in `214ddb7e`.
- No pre-existing test assertion was removed or relaxed; no doc or comment the change made false remains; every changed file is named by the spec.

## 5. Reviewers

- `coderabbit` (required): refused on quota four times (02:09, 03:42, 05:14, 06:47 UTC, each 90 minutes apart per the quota policy), reviewed `28f218c0` at 08:26:31Z, then reviewed `6f28d556` and `a218f455` on its own; every finding handled and every thread resolved. `review-gate` on the merge head: `merge_allowed: true`, 0 unresolved threads, 0 body findings. The reviewer is `review_complete_after_handling` and holds a qualifying review, so the heads after `28f218c0` raised no re-trigger obligation; the reviews it published were handled as they arrived.
- `sourcery-ai` (optional): refused on its review budget ("2 days and 11 hours"); later posted "Approved" on `6f28d556` and again on `a218f455`. Never gating.

## 6. Operator questions

1. "PR #660 was dequeued from the merge queue: the merge-group run failed on `pm-api` `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort(String)[2]` — a generator-seeded flake in a module this PR does not touch … How should the run proceed?" — options: "Re-enqueue now (Recommended)", "Stop and report". Selected: **Re-enqueue now**.
   No other question was asked; no free-text operator message was received.

## 7. Rule check

guard: none on this harness (unenforced). `.plan/temp/guard.log` holds no line for this run because nothing was enforced; the count below is the run's own.

Kept: every script through `python3 .plan/execute-script.py`; every build through the resolved `build` map (module-tests, test-compile, verify, quality-gate) with `--project-dir`; every CI action through `ci`; `git` only inside the worktree for staging/commit/push and the two merges; no `git stash`, `restore`, `checkout --`, `rebase` or forced push; `.plan/` writes only under `.plan/temp/`, the `ci` body slots and the base tree's own marker (not used); no read outside the repository root except the harness's own shell-output cache, which the tool writes itself and which I read back twice (the `-Pe2e` run A and the merge-group log).

Deviations, reported rather than glossed:
- Read-class shell file operations were used for build logs, which truncate in the tool: `grep`/`sed`/`tail`/`cat`/`ls` (roughly 60 calls), plus `lsof` for the port check, `date` for timestamps and `ps` once. The rule says file tools only.
- The spec's own evidence commands were run directly rather than through the build map: `PM_MOCK_WEB_PORT=22220 PM_WEB_PORT=22221 ./mvnw -pl pm-web-e2e verify -Pe2e -am` once as written (the map has no `-Pe2e` canonical), and `/usr/bin/time -p ./mvnw -q compile -pl pm-mock-runtime -am` for the "always" cost the spec asks to measure. Every later `-Pe2e` run went through `maven run` with the ports as `-Dpm.mock.webPort`/`-Dpm.web.port`.
- `touch` (to make the scenario newer than the stamp), `mv` (to move `pm-web-app/node_modules` aside and back) and `rm` (to remove a stray empty scenario file my own `touch` had created, and a stale compiled copy) were used where the spec prescribes a file-state change the file tools cannot express.
- The mailbox read command `resolve` emits (`--plan-id 222-e2e-fresh-mock-and-deps`) is refused by the orchestrator as `invalid_target_plan` (its plan-id pattern forbids a leading digit). I read the mailbox under `plan-222-e2e-fresh-mock-and-deps`, which reports `no_mailbox` / `never_delivered` at all three reads. A previous lane hit the same thing.
- The spec read's own facts: `spec_source: ledger_worktree`, no `spec_differ` marker at either resolve.
- `executor-skew`: `match`, executor `0.1.2210` = lane `0.1.2210`.
- No sub-agent broke a rule; the self-review agent was read-only and reported findings without edits.

## 8. Build server

Setup preflight `ready`. Every build was routed through the daemon (`mechanism: daemon_longpoll`, `requested=auto`, `resolved=routed`); no build fell back in-process and none was a launch fault, so there are no degradations to list. Two bound expiries: one at the daemon's learned 1593 s (2026-11-30, module-tests) and one at an explicit 2400 s (2026-12-01, quality-gate) — both recorded and continued with the split form or a raised bound. No job was killed without a verdict. Build counts by mechanism: `daemon_longpoll` 24, `in_process_fallback` 0.

## 9. Residue

- `mockBuildNeeded`, like `start.sh`, treats only a missing `pm-mock-runtime/target/classes` as "classes missing"; a targeted `./mvnw -pl pm-api clean` would leave the setup starting the mock without local API classes. Kept identical to `start.sh` on purpose (the plan's parity requirement); recorded for the spec's "design question for later" (`start.sh --build-only` as the single implementation).
- The `-Pe2e` suite at the merge head's content is not reliably green on this machine: four runs gave 7, 2, 3 and 1 reds, a different set each time, all in specs this PR does not touch and against `pm-web-app`/`pm-web-e2e/tests` byte-identical to `origin/main` (`git diff origin/main...HEAD -- pm-web-app pm-web-e2e/tests` is empty): `pm-web-e2e/maven-2026-12-01-125500.log`, `-133134.log`, `-135720.log`, `-142140.log`. Mostly the single-use pairing code (`KXQB-MRTN`) already consumed when a spec pairs again; the run behaves as it does on main. Not shown by a run on a main checkout.
- Two `pm-api` and one `pm-web-app` generator/load flakes were seen in the gates and in the first merge-group run (`EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort`, `src/routes/dev/components/+page.test.ts` 20 s timeout); each passed on re-run or the PR was re-enqueued on the operator's selection.
- `chrome.spec.js:31` stays an open question, as the spec requires.

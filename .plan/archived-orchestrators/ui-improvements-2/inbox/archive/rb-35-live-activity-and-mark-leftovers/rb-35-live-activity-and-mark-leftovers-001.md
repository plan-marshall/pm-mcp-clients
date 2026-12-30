envelope_version=1
sender_type=plan
sender_id=rb-35-live-activity-and-mark-leftovers
epic=ui-improvements-2
kind=landing
created=2026-12-24T19:57:03Z

```landing-facts
schema=landing-facts/1
plan_id=rb-35-live-activity-and-mark-leftovers
epic=ui-improvements-2
pr=#951
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2, claude-opus-5-6
effort=high
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=3
review_body_findings_handled=3
sonar_open_new_issues=0
```

## Deliverables

Pull request #951, merge commit `c2b1d23e`. Head `4a087287`: `verify -Ppre-commit` green without a rewrite, Playwright 353 passed and 75 skipped, Sonar 0 open, gate OK, 92.9 % coverage on new code.

1. **Web reads again**: on `reset` and on a jump of `seq`; rows stay, no second stream, failed read tried again.
2. **Word of the kind**: visible beside a decorative icon; `refused` read at 1440 and 390 px in the browser.
3. **Terminal live**: the level opens and closes its stream; the printed form names the gap, a harness without steps and an empty journal.
4. **Mock and hint**: a started epic is listed with its mark and counted, work starts in every ready enrolled project, a checkout named like an enrolled project is refused; the hint is corrected in both languages.

Which tests were seen failing without the change:

- D1, D2 unit tests, the D3 fixture tests and the printed notes: before the change.
- D4 scenario tests and the catalogue test: after the merge, against the mock and catalogue of `05bc6e09`. The first red run had stopped `startedEpicStandsInTheProjectsDetail` on an error of the test itself.
- Not seen failing: both e2e tests, the mock-backed terminal test, and the tests added for the review findings.

Nothing is proven against the daemon: it serves no activity route.

## Hypotheses

- Confirmed: the mock's activity seed is written to the stream and not buffered (`MockRuntimeEngine.java:9300`, `sendActivitySeed`), and an unknown `Last-Event-ID` answers `reset` (`:9226`, `replayPlanFor`). Lines at `c2b1d23e`.
- Corrected: the spec speaks of the form the mock "already uses" for an enrolled project. There was none; see Decisions.

## Findings

- Self-review (one fresh agent, on the first two commits): 6 should-fix, all fixed; nits fixed or listed under Residue.
- CodeRabbit: 9 threads and 3 findings in the review body. `review-gate` reported 0 body findings; the 3 are my own count. All answered. Two are answered but not fully met: release in the mock, and one missing test (both under Residue). CodeRabbit did not mark the thread on the duplicate id as addressed; I resolved it.
- Sourcery did not review: its monthly allowance was used up.
- Two tests of PLAN-33 (#940) failed once each in CI and are outside this change: `ConsoleWebVerbsTest.anExpiredCodeIsNotShownAsValid` (pull request, green on one rerun) and `InterruptKeyTest.takesOneKey` (the build of the merge commit on `main`, see Residue). Both type into a virtual terminal. Likely cause of the second, by reading: `InterruptKey.take` waits 20 ms (`WAIT_MILLIS`) for a byte another thread hands on, which a loaded runner can exceed. The cause of the first is not established.

## Decisions taken without asking

- No attribution trailer on the commits: an instruction of the session replaced the rule of `CLAUDE.md`.
- Executor 0.1.2304 against lane 0.1.2312: within the allowed distance, continued.
- The mock refuses with `409 enrolment_root_conflict` and the `project_id`, a code `pm-api` already names.
- The terminal reads once after every connection of the stream, the first too, because it asks for no position.
- The terminal's selection follows the newest entry only while it stands on the last row; the `activityFollow` flag is gone.
- Commits no full review saw: `0bb70957`, `35f4d36e`, `009c6c00`, `50ef7b01`, `4a087287`. CodeRabbit looked at parts of them in its thread replies.
- The project skills `java-core`, `junit-core`, `cui-testing`, `javadoc`, `css` and `ref-asciidoc`, which the spec names, were not loaded.
- One web test file was run with `npx vitest` directly while working; every gate ran through Maven.
- Guides of modern-web-guidance applied: `icons`, `typography`.
- The failed build of the merge commit on `main` was started again once.

## Questions asked

None.

## Residue

- **The build of the merge commit on `main` is red and its snapshot is not deployed** (Maven Build, run 51638714205; at the time of this message). Attempt 1: `InterruptKeyTest.takesOneKey` on Java 25. Attempt 2: the setup of Java 27 was answered `403`, "Adoptium API temporarily offline"; nothing was compiled. The run is to be started again once `api.adoptium.net` answers. The merge queue's own build of the same change was green, and so were Integration Tests and Native Image on `main`.
- The two unstable tests of PLAN-33 named above need a fix; they can turn any build red.
- The mock does not end a started epic when its project is released, nor coordinate a start in flight with a release; reads of a released project leave the epic out.
- No test creates an entry under an id that a detail lists without the scenario seeding it.
- The mock's decomposition routes accept the two fixed projects only.
- Terminal: no back-off for a stream that ends at once (one connection and one read a second while the level is shown); the selection is kept by row index, so a note added above moves it; the entry that showed a jump is appended after one read, also where that answer ends below it.
- Web: an entry without a position that arrives during a read is drawn twice where the answer holds it; the guard against another task's failed read has no test of its own.
- Runbook: the Playwright command with ports is unmeasured, so its first run ended at 300 s and left a dev server of this run on 20351.

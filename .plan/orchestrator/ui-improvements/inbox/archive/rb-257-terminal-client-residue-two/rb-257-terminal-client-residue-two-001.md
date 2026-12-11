envelope_version=1
sender_type=plan
sender_id=rb-257-terminal-client-residue-two
epic=ui-improvements
kind=landing
created=2026-12-11T00:12:17Z
revision=1
amended=2026-12-11T00:13:03Z

# Landing — PLAN-257 terminal client residue (two)

```landing-facts
schema=landing-facts/1
plan_id=rb-257-terminal-client-residue-two
epic=ui-improvements
pr=#814
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=0.1.2266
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

The per-Done-when order, test name and failing-run identifier below are the same lines the PR body's
**Test evidence** section carries for a later reader once the branch is gone.

- **D1 — every level's 80-column footer is proven, and the design page says what the footer does: met.**
  `TuiKeyRegistryTest.fiveLevelFootersAtEightyAndOneTwentyColumns`; order `mutation-after` — the five
  levels' `q leave` cells were removed (`TuiKeyRegistry.java:633`, `:711`, `:725`, `SystemLevel.java:301`,
  `EpicViewLevel.java:219`), failing run commit `84e0643a` log `79bbf0d88ac5408884becae73e83235f.log`
  (20 failures, "q leave is kept"), restored green `a76c2a3725bd4564838e4fd232e00322.log`. Commits
  `f09201b5`, `84e0643a`, `fda4ac73`. Capture: `ScreenCaptureIT -Dpm.screens=PLAN-257` rendered
  `.plan/temp/terminal/257/after` (10 screens, five levels × en/de at 80×24), log
  `6b5eadd484524c028a97dece40f32862.log`.
- **D2 — an absent arrival time and an option value do not break the output: met.**
  `ReportsTest.reportsArrivalNoticeWithoutATimeHasNoDanglingSince` (en/de) and
  `PmOperatorTest.jsonRunWithAnOptionValueOfHelpKeepsTheDocument`; order `test-first` — failing run commit
  `2c5ad5e2` log `97b2d60d356141acbd49e5e07590a86c.log` (dangling "since"/"seit"; "B?ro" converted),
  passed at `49e2df22` log `010b29b001fe446a8ef440d753d589a3.log`. Commit `49e2df22`.
- **D3 — the decision chat's other paths are proven: met.** `AnswerChatTest.answeredElsewherePrintsItsNotice`,
  `.holdReleasePrintsItsNotice`, `.ctrlCLeavesWithNothingSent`; order `mutation-after` — mutated
  `WorkChatDialogue.java:989` (`decision.chat.answered` key), `:958` (notice rendering key) and
  `StartPrompt.java:379` (`readRaw` `UserInterruptException` → `IllegalStateException`); failing runs logs
  `5b45619011c549e29bb233e302f0e76a` (first two) and `51d1447ff079464ea9460200369e602b` (Ctrl+C), restored
  green `8463e8f97e8247aeaf82bb6bd723da9e`. Commits `8224e11f`, `d438110f`, `f939f24f`; the three-test set
  42× green across the run (20× at `f939f24f`, 20× at `04a28829`, plus the final tree runs), Ctrl+C 20× at
  the final code.
- **D4 — the carriers and the removal are proven: met.** `StartChatDativeTest.newChatNamesTheEarlierOne`,
  `.newChatBesideAProposalNamesTheSubject`, `.endedElsewhereNamesTheSubject`,
  `.carriedProposalNamesTheSubject`, `.foldedNoticeNamesTheSubject`, `.dialogueCarriesTheDative`;
  `PlanViewLevelTest.queuedRevisionRemoved`, `ProjectWorkLevelTest.queuedRevisionRemoved`;
  `NeedColumnsTest` `assertNotEquals` dropped. Order `mutation-after` — mutated `WorkChatDialogue.java:388`,
  `:968`, `:976`, `:1048`, `:1067` (`carrierSubject` → `displaySubject`), `PlanViewLevel.rows:246`
  (`if (true)`), `ProjectWorkLevel.update`; failing run at `170c6b05`'s parent log
  `4999072795db49dc9cbe8b5d77613fdb` (9 failures), restored green
  `607b6429026e48729ba291ee2de39750`. Commit `170c6b05`.
- **D5 — the paused-plan rule is checked against the runtime and the mock: not fully met — Done-when 1 is
  not met as written.** `ChatRevisionTextTest.appliesForEveryPlanState` (running, pausing, paused, waiting,
  waiting_for_you, held), `.unreadStateKeepsThePoint`, `.queuedForTheStart`; order `none` — no behaviour
  changed (a paused plan keeps `on_start`, the other states keep the revision's own point), so no failing
  output was captured or claimed. Passed `1b7e945063394613aa7bdf6e126226e2`. Commit `55f429a0`. The first
  Done-when asks for a runtime `file:line` naming a paused plan's `applies`; `pm-mcp-core` at `origin/main`
  `cf5762d9` carries no chat/revision source (whole file list read), and the daemon checkout carries none
  either. The only implementation of the rule is `pm-mock-runtime/ChatRegistry.java:1448-1451`
  (boundary at `task.ended` or `plan.started`/`resumed`), `:1613-1616` (`appliesOnStart` reads the
  revision's own key) and `:2096-2104` (the queued revision keeps the proposal's `applies` verbatim). The
  tests therefore pin the mock's behaviour, not a runtime line.

Per-head test runs against pushed heads: `module-tests` on `d4104058`, `336f3df2`, `35622a3b`, `de351d8e`,
`077b3975`, `af169837` (10–12 reruns per step, `AnswerChatTest` + `StartChatDativeTest`); quality gate
`verify -Ppre-commit` green at `a64906e4`, `04a28829`, `d4104058`, `de351d8e`, `af169837`.

## 2. Personas and skills

Setup, build gate, PR, review and merge steps ran in the runbook lane's main context. Every implementation
step ran as `persona-implementer` (the spec's own `Persona:` line). Skills per deliverable: D1–D4
`pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`,
`plan-marshall:ref-code-quality`; D5 `pm-dev-java:java-core`, `pm-dev-java:junit-core`,
`plan-marshall:ref-code-quality`. Skills added: none.

## 3. Hypotheses

- The four terminal footers keep `q leave` at 80 columns and never carry `? help` beside `? more` —
  **confirmed**, `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java:241`
  (20/20 arms).
- An absent arrival time renders a dangling "since"/"seit", and an option value of `help` is converted —
  **confirmed** by the test-first failures at `2c5ad5e2`.
- The answered-elsewhere end can reach the dialogue before it reads its first line, which is why the notice
  must print from the stream, not from a timer — **confirmed** by the CI timeout at `5fc5b50a` and the
  mechanism in `WorkChatDialogue.java:473-487` and `ChatStreamFollower.java:230-253,657-666`.
- A runtime source names a paused plan's `applies` — **refuted**: no chat/revision source in `pm-mcp-core`
  `origin/main` `cf5762d9`; the rule exists only in `pm-mock-runtime/ChatRegistry.java:1448-1451,1613-1616,
  2096-2104`.

## 4. Findings

- Self-review round 1 (six): the overview overclaimed `q leave` and the proof's omissions; `PLAN-257.txt` was
  a definition without the renders and named a wrong screen; `ProjectWorkLevel.update` was dead API;
  `24-reports` did not document the count-only line; `ChatRevisionText`'s Javadoc stated runtime facts and
  its state test was case-sensitive; Ctrl+C could not pin exit 0. Fixed in `71d7e01c`.
- Self-review round 2 (five): the overview line was still unconditional; the help line was not asserted; the
  epic-origin sentence; a vacuous empty-part guard; case-freedom untested. Fixed in `04a28829`.
- Self-review mutations after those fixes (four intended failures, log `22a1f09e…`, restored
  `43d4ae80…`).
- CI: `EpicViewFullScreenTest.shouldOpenEpicView:72` (pre-existing frame race) and
  `SystemFullScreenTest.workerRowUsesTheGridOrder(int)[1]` (pre-existing truncation) — green on rerun.
- CI: my own event-order races in the ending tests (`StartChatDativeTest.foldedNotice`,
  `AnswerChatTest.answeredElsewhere`, then a real 60 s timeout in
  `StartChatDativeTest.endedElsewhereNamesTheSubject` at `5fc5b50a`). Fixed across `48d28208`, `9d963e67`,
  `336f3df2`, `35622a3b`, `af169837`: the tests run the dialogue in a bounded worker, await the drawn line,
  end the input and join; the ended-elsewhere scripts send their end only after the turn POST; each worker's
  failure is rethrown after the join.
- CodeRabbit: 9 minor findings on `04a28829` (fixed/answered, threads resolved); 2 on `9d963e67` (the stream
  ordering and the unreleased prompt — both fixed in `336f3df2`); 1 on `de351d8e` (swallowed worker
  failures — fixed in `077b3975`/`af169837`). All threads resolved.

## 5. Reviewers

- **coderabbit** (required; `quota_limited=true`, `review_complete_after_handling=true`): first trigger
  2026-12-10T16:23:15Z refused ("next included review available in 4 minutes"); under the 90-minute policy
  the next trigger was not before 18:53:26Z. Reviewed at 19:24 on `48d28208` (9 findings, all handled),
  at 23:02 on `de351d8e` (1 finding, handled). That review is the qualifying one at any head of this PR;
  its check on `af169837` is `COMPLETED/NEUTRAL` (no re-review, no obligation).
- **sourcery** (optional; does not gate): refused at 16:23:27Z — 10,000 reviewed lines used, reviews resume
  2026-12-21.

## 6. Operator questions

None asked — no question tool call in this run.

## 7. Rule check

- Guard: `none` on this harness (unenforced); the run's own actions are the record.- Read-class shell file operations issued instead of the dedicated tools: `grep`/`sed` over test sources and
  the job log, and one in-place `python3` rewrite of the catch form in the two test files (the same text the
  project's rewrite had just produced). Every file the run changed went through `Read`/`Edit`.
- Builds: all through the build server, `mechanism=daemon_longpoll`; no fallback, no killed job.
- Spec read: `spec_source=ledger_worktree`, no `spec_differ`.
- `executor-skew`: `match` (executor 0.1.2266, lane 0.1.2266).
- Operator messages and model switches: none; `deepseek-v4.1-flash/high` throughout.

## 8. Build server

Preflight `ready`. `daemon_longpoll` for every build (quality gate ×5, `module-tests` ×12, scoped reruns);
`in_process_fallback` 0; no degraded build, no retry, no killed job. Runtime stamp: `resolve` reported
`plugin_version=unknown`; the version was read from the installed bundle's
`.claude-plugin/plugin.json` (`0.1.2266`, the same version the executor reported), so the landing carries it
rather than the failed seam's `unknown`. `total_tokens` stays `unknown`: no `record-metrics` entry exists
for this plan, so no phase was measured — the drain check reports that key as the gap it is, and it is
never bent to `0`.

## 9. Residue

- D5's first Done-when is not met as written — the runtime names no paused-plan `applies`; only the mock's
  `ChatRegistry` does. The tests assert the mock's behaviour (the plan is not paused during the start rule),
  and the residue is a runtime-side wording gap, not a code change in this plan.
- Working tree clean; plan worktree removed; `main` at `bf313d8`.

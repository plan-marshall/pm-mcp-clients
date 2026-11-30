envelope_version=1
sender_type=plan
sender_id=rb-179-web-intent-panels-and-epic-residue
epic=ui-improvements
kind=landing
created=2026-11-30T01:46:30Z

```landing-facts
schema=landing-facts/1
plan_id=rb-179-web-intent-panels-and-epic-residue
epic=ui-improvements
pr=#644
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2183
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=8
review_body_findings_handled=8
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-179 landing — merged as 788039b6

PR #644 (reopened after #635 was closed unmerged on the operator's word, because CodeRabbit refused five review triggers on quota), branch `feature/179-web-intent-panels-and-epic-residue`, merged into `main` as `788039b6018b8a3749bd1d92e05d066a9995efe3` through the merge queue; the merge-group run 46335456498 concluded success. The workspace was removed, the branch's local and remote refs pruned, and the main checkout fast-forwarded to the merge commit (dc751661 → 788039b6).

## Deliverables

**D1 — the epic view follows its epic — met.** The three re-groundings bind: the reload on an epic change and its generation guard were already on `main` and are dropped from the obligation. What is delivered and evidenced:
- "keeps the failed-read banner while its retry runs, and takes it down on a read" — met, `test-first`; `EpicView.test.ts`; failing run job `71736ebd1a9b4730b3add3952a76a48f` (`.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-11-29-092816.log`); commit `6f487494`.
- "keeps the failed first read on screen while an event re-reads it" — met, `mutation-after`; with `errorCode = null` restored, job `8b40fa3399464efa81a4bdaf3186f834` fails it (`maven-2026-11-29-140149.log`); commit `6ac40789`.
- "keeps the failed first read on screen while its retry runs" (the ErrorState retry, CodeRabbit's finding) — met, `test-first`, same file; commit `7b8c3373`.
- "takes Next plan out of a stale resource and refuses the act until a read answers", "names every tab panel after its own tab", "draws the failed-read banner in the compact list column too", "reserves no notice space while the read answers", `FindingsReviewModal` "drops a typed instruction…" — met, `test-first` (same `092816` run for the first three; the notice one added with its fix in `a33b75fa`); commits `6f487494`, `a33b75fa`.
- "follows the epic the route switches to in place" — met, with B's head, rows, intent and act; regression of the reload already on `main`, so its failing run is the head's own first version (job `8b40fa33…`, missing the acts mock), not a mutation of `main`'s line; commit `6ac40789`.
- "lets the older of two overlapping reads finish last…" — met as the regression the re-grounding welcomes (the guard is `main`'s); the test now waits on the released read before asserting; commit `a33b75fa`.
- `epic-view.spec.js` "follows the epic the command palette switches to in place" — met, `mutation-after`: the palette-era head failed (`maven-2026-11-29-120338.log`) and the head run passes (`maven-2026-11-29-142132.log`); commits `2e42b9c3`, `f9890f6e`, `5ff8a076`.

**D2 — the intent panels refresh by what moved — met.** Subject filter, held record with retry in all three panels and in the plan tab, live regions, `aria-controls`, the not-reviewed count, the outline's empty state, the catalogue texts and the removed import are all covered by `intentEvents.test.ts`, `EpicIntentPanel.test.ts`, `PlanIntentPanel.test.ts`, `OutlinePanel.test.ts`, `PlanView.test.ts`, `BuilderCheckList.test.ts`, all `test-first` (the `*-refresh-failed` elements did not exist before the change; job `41f2039447b14e71a16bfe8785ac1f49`, `maven-2026-11-29-101442.log`). Commits `dda53fa6`, `6ac40789`, `7b8c3373`.

**D3 — the over-size read and the chart — void.** Deleted by the re-grounding of 2026-11-28 (`over_size` removed by PLAN-199). No file of it is touched; the setup tab's chart is not mounted because there is no chart to mount.

**D4 — the tests that could not fail, and browser evidence — NOT MET as written.** What is done and evidenced:
- The expanded reason across a refresh, the unsubscribe on destroy, the non-404 rethrow, and the subject/held-record/live-region tests — met, `test-first`; commit `63345a8c`.
- The e2e cases (live refresh, absent record, `not_run`, no non-goals) and the per-theme fixture ids — met; the live-refresh negative half is bounded by the record's two readers; commit `0f1997b7`, `36a99ab6`.
- The full `-Pe2e` at the head: 480 passed, 0 failed, no retry, including `designer.spec.js:264` and `chrome.spec.js:31` (`.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-11-29-142132.log`).
- The browser check, after the last visual commit, in `.plan/temp/browser-check/`: `179-epic-view-before.png` / `179-epic-view-after.png` (command-palette switch), `179-intent-refresh-before.png` / `179-intent-refresh-after.png` (the broadcast refetched the epic's intent route), `179-intent-absent-record.png`, `179-intent-not-run.png`, `179-intent-no-non-goals.png` (en/light 1440×900), `179-intent-absent-record-de-dark-phone.png`, `179-intent-no-non-goals-de-dark-phone.png` (de/dark 390×844). Order `none`.
- **Why the deliverable is not fully met:** the clause "each rewritten or added test is shown to fail with the production line it names reverted" cannot be met for PLAN-145's two out-of-order tests. They were run against the removed read-sequence guard and stayed green (`maven-2026-11-29-140149.log`), which confirms the 2026-11-28 re-grounding's suspicion that they cannot fail. The `/vote/i` absence assertion is tautological in the same way: the panel renders no vote element. Both are reported, not silently kept. The Amendment's "red run on `main` cited first" also has no citation: the base worktree could not be produced (`worktree-create --detach` reported `executor_in_worktree: absent` twice, which the lane treats as no evidence, so the tree was removed) and `chrome.spec.js:31` does not reproduce at this head.

**D5 — a plan's intent may carry no non-goals — met.** `IntentContractTest.java` "a plan intent record may carry no non-goals, and an absent member is refused" and `client.test.ts` / `PlanIntentPanel.test.ts` for the empty list and the "none stated" line — met, `mutation-after`: reverting the reader, the constructor or the empty-state branch fails each (jobs `876c36e009a142cf866c6391361a7584`, `maven-2026-11-29-113242.log`, and `3e23e9154b734af0b31bf20bc29546cf`, `maven-2026-11-29-114440.log`). The epic's minimum of one is untouched. The design line (104) and the mock's light-lane record travel with it. Commit `63345a8c`.

**Evidence order and the base-sha instrument.** The base worktree the lane prescribes could not be produced in this session (see D4); the `mutation-after` runs stand in its place and no clause is relabelled `test-first`.

## Personas and skills

- D1, D2, D3, D5: `plan-marshall:persona-implementer`; D4: `plan-marshall:persona-module-tester`; every self-review round: `plan-marshall:persona-code-reviewer`.
- Skills named by the spec and loaded: `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- Skills added for surface drift: none.

## Hypotheses

- "the event stream carries a subject for `plan.revision_queued`, `epic.decomposition_changed` and `epic.register_changed`" — **partly refuted**, as the re-grounding of 2026-11-25/28 established: a plan revision carries `plan_id`, the two epic events name no epic and travel on the epic stream only. The implementation filters on the plan subject and reads the epic panel on its own `epic.row_changed` instead (`intentEvents.ts:66-78`).
- "the `OverSizeChart` is not mounted on the project page's setup tab" — **refuted by the re-grounding**: chart and test were deleted by #566 and `over_size` dropped by #570; the premise is gone (PLAN-199).
- "the Java and the TypeScript readers of the over-size body disagree on an absent `buckets`" — moot, as the over-size distribution was removed; no code of it remains in this tree.
- "the engine writes an empty `non_goals` list as `[]` and not as an absent member" — confirmed by the re-grounding (`IntentCodec.java:178-186`); the client accepts `[]` and refuses an absent member (`IntentJson.requireObjects`).

## Findings

- Self-review round 1 (14 items): the failed-first-read test could not fail, the in-place switch did not assert the acts, the e2e's no-read half was racy, the plan tab's held-record failure was untested, the dev fixture passed no plan id to the subject filter, the intent Javadoc claimed a mandatory non-goal, the theme and RowMenu assertions had been relaxed, and the mock's `find` change was unnamed — all closed in `6ac40789`, `0f1997b7`, `36a99ab6`. A second confirming round was not dispatched; the two CodeRabbit passes below served as further review rounds, and every item from them is closed.
- CodeRabbit pass 1 (5 minor findings on 520cfcf4): the cancelled control epic's `ended` flag, a plan revision during the first read, the empty notice wrapper, the plan title's wrapping and the out-of-order test's barrier — all closed in `a33b75fa`; Sonar then found S3776/S1192 in the new mock collector, closed in `bcd60347`.
- CodeRabbit pass 2 (3 minor findings on the merged head): a revision during a pending read, the ErrorState retry replaced by the skeleton, the workstream name's wrapping — all closed in `7b8c3373`.
- `chrome.spec.js:31`: not reproduced; the base run could not be taken. Most likely a stale `pm-mock-runtime/target/classes` (the suite's global setup compiles only when that directory is missing). A hypothesis, reported as one.
- `EpicIntent.java:45` bounds `non_goals` 0 to 30 while its own specification says at least one — an engine finding for `pm-mcp-core`, not decided here.

## Reviewers

| Reviewer | State | Head reviewed | History |
|---|---|---|---|
| coderabbit (required) | reviewed | `b6c5ee76` (and `520cfcf4` before it) | refused on quota five times on #635 (15:33Z, 17:03Z, 18:35Z, 20:02Z, 21:34Z) with the 90-minute cadence; the operator chose to close #635 and reopen #644; accepted one trigger at 23:20Z, reviewed `520cfcf4` (5 findings), reviewed the merged head `b6c5ee76` automatically (3 findings). `review_complete_after_handling`: its review stands for every later head; all 8 findings disposed, 0 threads open. |
| sourcery (optional) | refused | none | budget exhausted (250 000 diff characters over seven days; next request in ~4 days at the last check). |

## Operator questions

1. "CodeRabbit quota": options [wait and re-trigger every 90 minutes / stop and leave the PR open / try one more retry now] → selected **wait and re-trigger every 90 minutes**.
2. "CodeRabbit still limited (5 refusals)": options [keep cycling / stop and leave the PR open / close and reopen the PR] → selected **close and reopen the PR**.

Free-text operator messages: none.

## Rule check

- Guard: `none` on this harness (unenforced); the resolve result reported `guard: none`, so no guard-log line is claimed in either direction.
- Spec read: `spec_source: ledger_worktree`; no `spec_differ` marker was reported at setup or at landing.
- `executor-skew`: `match` (executor 0.1.2183, lane 0.1.2183).
- Build server: setup preflight `ready`; builds by mechanism: many `daemon_longpoll`, the four `-Pe2e` runs `in_process_fallback` (the plan's ports must reach the mock, and the suite reads them from the environment); fallbacks: one `timeout` at the 300 s learned bound, re-submitted with the raised 1268 s bound and green; no launch-fault retry; no `killed` job; no `runtime_stamp_reason`.
- Builds without a mechanism line: the local module-tests runs reported `indeterminate` for `pm-web-app` (npm/vitest carries no Surefire summary) although their logs show 3 780 tests passing; the gate canonical `verify -Ppre-commit` and `verify` were used for the head.
- Shell/executor form: every script through `python3 .plan/execute-script.py …`; the four `-Pe2e` runs carried their port environment prefix on the same form.
- Rule breaks: none known.

## Build server

Setup preflight: `ready` (registered, verified handshake). The daemon routed most builds (`daemon_longpoll`, serialized behind other plans' builds at times); the `-Pe2e` runs and the two runs that needed the environment were dispatched `in_process` (`in_process_fallback`) for that call only. One routed build hit its 300 s learned bound (`timeout`, job `a277a959…`); it was re-submitted with `--timeout 1268` and passed. No build was deferred on a launch fault.

## Residue

- D4 is not fully met as written (the two out-of-order tests cannot fail; the Amendment's base red has no citation).
- `EpicIntent.java:45`'s wider bound is an engine finding for `pm-mcp-core`.
- The mock's `find` now answers a control epic under its id and dedupes by id; the CLI's `FindCommandTest` follows the one more row — a mock-contract change outside the web tree.
- The epic panel's revision filter reads a named plan only while the membership is unknown or the plan is one of the held record's.
- `module-tests` reports `indeterminate` for `pm-web-app`; the gate canonicals were used instead.

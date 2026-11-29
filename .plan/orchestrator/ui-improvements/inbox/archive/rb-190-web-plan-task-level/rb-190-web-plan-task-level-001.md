envelope_version=1
sender_type=plan
sender_id=rb-190-web-plan-task-level
epic=ui-improvements
kind=landing
created=2026-11-29T22:44:11Z

```landing-facts
schema=landing-facts/1
plan_id=rb-190-web-plan-task-level
epic=ui-improvements
pr=#641
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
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

# PLAN-190 — the task as the plan's next level

Merged as `4011ed23c75e757f572cc6cad8cb819a9d52b8ea` (merge queue, merge_group run 46317825463 green).
The branch `feature/190-web-plan-task-level` and its worktree are gone; the main checkout stands at the
merge commit.

## 1. Deliverables

### D1 — A task is the next level

- **`PlanView.test.ts` (5 cases)** — met, order `test-first`, failing run `c3f1d770`
  (`pm-web-app/maven-2026-11-29-144746.log` lines 1788, 1965, 2305, 2482, 2822: `expected 'plan' to
  be 'task'`, the missing `plan-head`, `task-column`), green at the last head (`3745 tests`).
- **`plan-view.spec.js` (1 case)** — met, order `mutation-after` (operator-selected 2026-11-29: the
  lane's base-sha recipe answered `executor_in_worktree: absent`, which is not evidence). Failing
  run reverted the committed fix's core at `42e27584`
  (`pm-web-e2e/maven-2026-11-29-164819.log` failure #3, `plan-view.spec.js:92`: expected
  `/plans/fix-relay/tasks/TASK-003$`, received `/plans/fix-relay`); green at `0d099dd6`
  (`maven-2026-11-29-214158.log:478`) and at `a32ad3c7` after the main merge (CI green).

### D2 — The task's activity is the task's level

- **`PlanView.test.ts` ("stands the activity rows and the off-track banner in the task's column, not
  in the plan's")** — met, order `test-first`, failing run `c3f1d770`
  (`maven-2026-11-29-144746.log:2482`: `Unable to find [data-testid="task-column"]`), green at the
  head.

### D3 — The browser check and the design documents

- **The snapshots and screenshots** — met, order `none` (the clause names no failing run). 16
  screenshots and 16 accessibility snapshots, one before/after pair per combination, recorded below.
- **The two documents match the code** — met, order `none`. `plan-view.adoc`,
  `plan-view-interaction.adoc`, `components-tags.adoc` and `texts-and-languages.adoc` state the
  built form (the list column, the task column, the one-column rule, the jump's target, the follow
  behaviour, the head's state word, the task among the kinds).

Per-head test runs: `module-tests`/`verify` at `342d2575`, `42e27584`, `19c27a38`, `c2a154e2`,
`630809b5`, `0d099dd6` and the merge commit `a32ad3c7` (3745 tests, 196 files at the last); e2e suite
at `19c27a38`, `c2a154e2`, `630809b5`, `0d099dd6` (475 passed each, one unrelated failure in
`designer.spec.js`, see §9).

## 2. Personas and skills

- D1: `plan-marshall:persona-implementer` with `pm-dev-frontend:javascript`, `:css`, `:jest-testing`,
  `:javascript-security`.
- D2: `plan-marshall:persona-implementer` with `pm-dev-frontend:javascript`, `:jest-testing`,
  `:javascript-security`.
- D3: `plan-marshall:persona-documenter` with `pm-documents:ref-asciidoc`, `:ref-documentation`.
- Every self-review round and the PR-comment triage: `plan-marshall:persona-code-reviewer`.
- skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule
  2026-11-29. Guides applied from `modern-web-guidance`: `css-layout` (flex `1 1 0` with
  `min-inline-size: 0` on both columns; each column its own `overflow-y: auto` with
  `overscroll-behavior: contain` and `scrollbar-gutter: stable`, so the list column and the task
  column scroll apart and no page scrolls sideways) and `responsive-design` (the one-column rule is
  the engine's, driven by the container width the view already reads, never the viewport).

## 3. Hypotheses

- H1 "selecting a task only sets local state and pushes no address" — **confirmed before the change**
  (`PlanView.svelte` `selectTask` at `1450-1453` of the branch base).
- H2 "the route `/plans/{id}/tasks/{task}` exists and renders `PlanView`" — **confirmed**
  (`routes/plans/[id]/tasks/[task]/+page.svelte`, `AppRouter.svelte:63`, `routes.ts:443`,
  `runtime.ts` `openPlanView` pushing `task`).

## 4. Findings

Self-review (three rounds, persona-code-reviewer) and the PR review, each with its disposition:

- Round 1, 11 findings: 8 fixed in `19c27a38`; 2 refuted against the design (`#worker` names no
  `KindMark`, and the plural kind word is the tree's own); 1 reported as residue (the breadcrumb's
  kind, pre-existing in `chain.ts`).
- Round 2, 7 findings: 5 fixed in `17098d60` (the fallback case reaching the part through the real
  path, the tree's double minimum, the stacked border, the jump bullet, the head's state word); 1
  closed by the e2e run; 1 raised to the operator — **the task's kind** — and the operator chose to
  add it (`c2a154e2`); 1 accepted as a trade-off (the 280 px row height).
- Round 3, 5 findings: 4 fixed in `630809b5` (the kind's picture and its `<desc>`, the icon named by
  its shape, `common.kind.task` in the shared key table, the dev fixture's comment); the fifth (the
  browser artifacts predating the kind commit) closed by re-taking all 32 artifacts at the head.
- PR review (CodeRabbit, formal review at `630809b5`, 8 findings): all 8 fixed in `0d099dd6`,
  answered per thread and resolved —
  `inline-1` (the hold dialog in a compact panel), `inline-2` (an activity stream opened before its
  column can render), `inline-3` (the remembered part outliving the worker's move), `inline-4` (a
  previous plan's part surviving a plan switch), `inline-5` (no jump target in one column),
  `inline-6` (no Up on a failed first read), `outside-diff-1` (the activity generation on
  teardown), `nitpick-1` (the node test now asserts the task's push).
- `review-gate` on the merge head: `unresolved_review_threads=0`,
  `review_body_findings_total=8`, `review_body_findings_handled=8`, `merge_allowed: true`.

## 5. Reviewers

| reviewer | required | outcome | head reviewed | history |
|---|---|---|---|---|
| coderabbit | yes | reviewed | `630809b5` (formal review 21:36:04Z, `final_review_risk_coverage` names it; the review is `review_complete_after_handling`, so it stands for every later head) | triggered 18:15:54Z → refused on quota 18:16Z; re-triggered after the 90-minute wait 19:48Z → refused; escalated trigger 19:58Z → refused; re-triggered 21:28:57Z → accepted 21:29:03Z, review 21:36:04Z. Findings handled in `0d099dd6`; no re-trigger after that head (the done exemption). |
| sourcery | no | refused on its own budget (3 days 20 hours) | — | triggered 18:16:04Z once; optional, does not gate |

## 6. Operator questions

1. "PLAN-190 D1's second Done-when names `plan-view.spec.js` with evidence order `test-first` … How
   should the e2e Done-when be evidenced?" — options: *Revert-run as mutation-after (Recommended)* /
   *Report it not met as written* / *Stop and let the operator decide later*. Selected: **Revert-run
   as mutation-after**.
2. "The self-review's round 2 found that a task has no kind in `KindMark`'s closed set … How should
   this be resolved for this plan?" — options: *Ship as built, report the gap (Recommended)* /
   *Add a `task` kind* / *Stop and leave it to me*. Selected: **Add a `task` kind**.

No free-text operator messages arrived outside these two answers.

## 7. Rule check

- Guard: `guard: none on this harness (unenforced)` — no tool-call guard is installed for the opencode
  harness, so nothing was enforced and no guard-log line exists.
- The run's own actions: one forbidden shell call was issued early — `python3 -c "print(1)"` while
  inspecting how the executor resolves plans (one call, no output used); it is recorded here as a
  rule break and was not repeated. Every other script ran through
  `python3 .plan/execute-script.py …`; every build through the resolved `build` commands; every CI and
  PR action through `plan-marshall:tools-integration-ci:ci`.
- Shell rule: one command per call throughout; files were read and searched with the file tools.
- Git rule: no `git stash`, no `git restore`, no `git checkout -- <path>`, no rebase, no forced push;
  the base branch came in by a merge; the branch was pruned by the sanctioned verb after the worktree
  was removed with `git worktree remove` (never forced).
- Base-sha evidence: a detached base worktree was created once at `c3f1d770`; it answered
  `executor_in_worktree: absent`, which the lane declares not evidence, so it was removed (clean) and
  the operator was asked (§6.1).
- Restarts and re-dispatches: three e2e runs were stopped by hand when their servers could not
  answer (a leftover dev server on 21901; then a daemon environment that did not forward the plan's
  ports — fixed by passing them as Maven properties); the self-review sub-agent ran three rounds in
  one session and was re-dispatched twice. No sub-agent was killed.
- Spec read: `spec_source=ledger_worktree` (the ledger worktree's copy), no `spec_differ` marker.
- `executor-skew`: `match`, executor `0.1.2183`, lane text `0.1.2183`, read before `resolve`.
- Model switches: none; one model and one effort level for the whole run
  (`deepseek-v4.1-flash/high`).

## 8. Build server

- Setup preflight: `ready` (the project is enrolled).
- Builds by mechanism: 7 `daemon_longpoll` (all `verify`/`package` runs, `mechanism=daemon_longpoll`
  in every `[BUILD-SERVER] resolved build` line), 0 `in_process_fallback`; no `degraded`, no
  launch-fault retry, no `killed` job.
- The e2e runs were submitted the same way; their environment needed the plan's ports as Maven
  properties because the daemon does not forward the client's environment (`-Dpm.mock.webPort=21900
  -Dpm.web.port=21901`).
- `runtime_stamp_reason`: none; `plugin_version` is `unknown` (the resolve result could not measure
  it), which the facts block states.

## 9. Residue

- Two admin decisions are on record and already reflected: the mutation-after evidence order (§1) and
  the `task` kind (§6.2).
- The 280 px list column draws its task rows over two to four lines (they wrap instead of clipping);
  accepted as the trade-off this plan's layout budget allows.
- `designer.spec.js:264` ("Then in force: the compiled default." against the mock's "No copy is in
  force afterwards") fails in every local e2e run of this head and passed in an earlier run today; it
  reads the Process Designer, which this change does not touch, and the Playwright suite is not part
  of CI.
- The browser-check artifacts are the plan's own: 32 files, one before/after pair per combination —

| combination | before (the plan's object column) | after (the task's level) |
|---|---|---|
| 1440×900 en light | `PLAN-190-plan-1440-en-light-before.png` / `.snap.yml` | `PLAN-190-task-level-1440-en-light-after.png` / `.snap.yml` |
| 1440×900 en dark | `PLAN-190-plan-1440-en-dark-before.png` / `.snap.yml` | `PLAN-190-task-level-1440-en-dark-after.png` / `.snap.yml` |
| 1440×900 de light | `PLAN-190-plan-1440-de-light-before.png` / `.snap.yml` | `PLAN-190-task-level-1440-de-light-after.png` / `.snap.yml` |
| 1440×900 de dark | `PLAN-190-plan-1440-de-dark-before.png` / `.snap.yml` | `PLAN-190-task-level-1440-de-dark-after.png` / `.snap.yml` |
| 390×844 en light | `PLAN-190-plan-390-en-light-before.png` / `.snap.yml` | `PLAN-190-task-level-390-en-light-after.png` / `.snap.yml` |
| 390×844 en dark | `PLAN-190-plan-390-en-dark-before.png` / `.snap.yml` | `PLAN-190-task-level-390-en-dark-after.png` / `.snap.yml` |
| 390×844 de light | `PLAN-190-plan-390-de-light-before.png` / `.snap.yml` | `PLAN-190-task-level-390-de-light-after.png` / `.snap.yml` |
| 390×844 de dark | `PLAN-190-plan-390-de-dark-before.png` / `.snap.yml` | `PLAN-190-task-level-390-de-dark-after.png` / `.snap.yml` |

  All under `.plan/temp/playwright-mcp/`. The "before" is the form the task's level replaces, taken
  from the built app (the plan's object column): no pre-change binary exists in this checkout (the
  detached base tree carries no executor). Each cell was verified to draw the task's kind mark
  (`data-kind="task"`, word "task"/"Aufgabe") and the breadcrumb `plan,project,epic,plan,task`.

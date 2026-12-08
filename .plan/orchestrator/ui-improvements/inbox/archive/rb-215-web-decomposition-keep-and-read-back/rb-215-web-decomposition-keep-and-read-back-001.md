envelope_version=1
sender_type=plan
sender_id=rb-215-web-decomposition-keep-and-read-back
epic=ui-improvements
kind=landing
created=2026-12-08T18:00:30Z

## Landing — PLAN-215 web decomposition: Keep leaves, a removal is read back

```landing-facts
schema=landing-facts/1
plan_id=rb-215-web-decomposition-keep-and-read-back
epic=ui-improvements
pr=#772
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

The PR is #772 (merged, merge commit `b6d150c3`; PR #769 was closed unmerged by the reviewer quota policy). Claims below are re-read at the merged tree `b6d150c3`.

### 1. Deliverables

D0 — **met** (order `none`). The act Keep posts is settled by the spec's Amendment of 2026-11-30 (question 6, proposal 2): *"Keep leaves both web views, as Drop did in #561 … The terminal's `k` stays its return to the cut"*. No route carries it: the client has `/check`, `/instruct` and `/commit` only (`pm-web-app/src/lib/api/client.ts`), and the engine's act lines are the spec's own stamped claim (pm-mcp-core `state-catalogue/17-epic-decomposition-and-review.adoc:32,41-42`, `model-work/08-epic-coordination.adoc:189,194` at `3e377e87`). The daemon's route list lies outside this repository and was not re-read (the Stay-inside rule); the spec's claim carries it. Evidence order `none`, so no failing run exists and none is claimed.

D1 (removal branch) — **met**, order `test-first`. Tests `retires every duplicate act key the shared family replaced` and `offers no Keep act on a staged plan in English or German` (Epic view, Start wizard, review view); red at `d4ac3f43` (`maven-2026-12-08-065126.log` lines 798/1295/1317/1543/1951, 4 failed / 4162 passed), green at `c00397f4`. At the merged tree: no source looks up `decomposition.keep` or `start.decomposition.keep` (`DecompositionReviewView.svelte:127` now uses `start.decomposition.after`), both keys are in `RETIRED_ACT_KEYS` (`catalogue.test.ts:43-44`), and no `plan-keep-*` control remains in a view (only the tests' absence assertions name it).

D2 (epic switch) — **met**, order `test-first`. Tests `clears the previous epic's committed banner and dialog when the route switches before the new resource lands` and `shows neither the previous cut, its banner nor its error after a switch`; red at `41f31318` (`maven-2026-12-08-070346.log` line 1429), green at `61ce94e6`. The reset is `resetForSwitch` (`EpicDecompositionView.svelte:77`, called from the effect at `:62`/`:68`), and the late-answer guards sit in `submitInstruct` (`:225`, target at `:230`), `acceptReadBack` (`:259`) and `agree` (`:281`).

D2 (removal read-back) — **met**, order `test-first`. Tests `reads a removal back from the old cut, never from the first plan`, `shows no plan rows when the instruction's answer equals the cut`, and `decompositionDiff.test.ts`; red at `41f31318` (`maven-2026-12-08-070346.log` lines 1371/1391/1412), green at `61ce94e6`. The one function is `changedPlan` (`decompositionDiff.ts:62`, `planOf` at `:24`); the Epic view's read-back plan is `EpicDecompositionView.svelte:306`. **Caveat reported:** the equal-cut half cannot fail on a revert — the unfixed code also showed no rows there — so that assertion is a guard; the removal test is the failing evidence, and it also fails under a reverted title naming (`maven-2026-12-08-083021.log` line 1369).

D2 (wizard read-back) — **met**, order `test-first`. Test `reads back the plan a null-plan rewrite removed, before Agree`; red at `41f31318` (`maven-2026-12-08-070346.log` line 1572 — the read-back was absent), green at `61ce94e6`. The view takes `after: null` and shows the removed plan's old line alone (`DecompositionReviewView.svelte:114-133`), and a removal offers no Instruct again (`:144` sits inside `{#if readBack.after}`).

D2 (browser check) — **met**, order `mutation-after`. 32 screenshots `215-web-decomposition-keep-and-read-back-{epic,readback,start,start-readback}-{en,de}-{light,dark}-{1440,390}-after.png` under `.plan/temp/playwright-mcp/`, plus `…-{epic,start}-en-{light,dark}-1440-before.png` from the mutation that re-adds the Keep control (the failing state). Read at 1440 × 900 and 390 × 844, en and de, light and dark: no Keep control in the Epic view or the wizard, and an Edit's read-back shows old against new (the wizard's row labels "Edit"/"New" in en, "Bearbeite ihn"/"Neu" in de). The wizard reaches its decomposition under `projects-and-start`.

D3 (four assertions) — **met**, order `mutation-after`. Mutation: the review view's dropped span behind `{#if false}` and the Epic label set to `''`; red at `dd337cda` (`maven-2026-12-08-075329.log` lines 1754/2226/2243/2260, 4 failed / 4174 passed), mutation reverted, tree clean. The assertions read `plan-status-<id>` at the merged tree (`DecompositionReviewView.test.ts:115`, `EpicDecompositionView.test.ts:742,804`, `StartView.test.ts:869`), and the fixture plan is titled `relay-archive`.

D3 (stale key) — **met**, order `none`. At the merged tree a Grep over the checkout finds `operator.start.decomposition.drop` only under `.plan/`.

D3 (e2e) — **met**, order `none`. `pm-web-e2e/tests/decomposition.spec.js` holds no `page.route` and no `status: 'dropped'` (Grep at the merged tree); the scenario hypothesis is refuted (below), and the dropped mark stays with the unit tests, as the PR states.

Per-head test runs: `module-tests` (`verify -pl pm-web-app -am`) at `d4ac3f43`, `c00397f4`, `41f31318`, `61ce94e6`, `de8225e2`, `dd337cda`, `64b0a1ae`, `a21508f5`, `46f0268f`, `c2f55e34`; full `verify` at `21a6b6ea` (5982) and at the merge head `d5923c2f` (5999); `verify -Ppre-commit` at `21a6b6ea`, `c2f55e34` and `d5923c2f`; e2e at `dd337cda`, `c848e7b6` and `d5923c2f`.

### 2. Personas and skills

Personas: `persona-implementer` for all four deliverables (each declares it); `persona-code-reviewer` for the four self-review rounds and for triaging every PR comment. `persona-module-tester`'s judgement was applied through the declared `pm-dev-frontend:jest-testing` standard (no separate load).

Skills: D0 `pm-dev-frontend:javascript`; D1 and D2 `pm-dev-frontend:javascript, pm-dev-frontend:jest-testing`; D3 `pm-dev-frontend:jest-testing`. `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29` (both are global skills, deliberately not on the `Skills:` lines). Modern Web Guidance searches: "before after diff display" and "announce updated content screen reader" (both at `2026_11_16-268fb9ea`, telemetry off); **no guide shaped this change** — it adds no new HTML/CSS primitive, no form validation and no generated content, so no guide id is credited. No module outside the Expected Surface was touched; the one file the surface did not name is `pm-api/src/test/java/de/planmarshall/api/message/DecompositionCatalogueTest.java`, whose required-key list had to drop `decomposition.keep` because the key leaves the pack (a hint, not a fence).

### 3. Hypotheses

- "No route of the daemon carries the engine's `keep`" — **confirmed** for this repository's client contract (`client.ts` has `/check`, `/instruct`, `/commit`); the daemon half is outside the checkout and carried by the spec's stamped claim, and the Amendment settled the consequence (proposal 2).
- "A scenario can serve a wire-dropped staged plan without changing another suite's counts" — **refuted**. The only decomposition fixture is `running-work#active` (`ScenarioRegistry.java:259`), and `decomposition.spec.js` counts its four plans in the commit message, so a dropped row changes another assertion; the e2e keeps only its no-Drop checks.
- "The `projects-and-start` epic start reaches the decomposition step in the browser" — **confirmed** in the browser check: the wizard walked to `started-decompose` and its decomposition rendered (4 plans, no Keep).

### 4. Findings

Self-review (4 rounds, `persona-code-reviewer`):
- major — the equal-cut test could not fail: strengthened, and the strengthening shown to fail under a reverted title naming.
- major — Instruct again on a removal named a plan the cut no longer holds: fixed (`c848e7b6`), and then withdrawn from the removal read-back entirely (the act would reverse the removal).
- major — a late instruct answer became the new epic's read-back: fixed (`a21508f5`), with the switch also clearing the dialog's plan.
- minor — the D2 fix commit sharpened a red test's own final assertion; the red run failed at the missing read-back, before that assertion.
- nit — the `ChangedPlan` doc comment and the `RETIRED_ACT_KEYS` rationale: fixed (`a21508f5`).
- nit — the `DecompositionCatalogueTest` change outside the Expected Surface: accepted and reported here.
- round 3 — the design sentence did not describe the removal read-back: fixed (`21a6b6ea`); the operator approved a 4th round, which reported **clear**.

CodeRabbit (5 findings): terminal removal acts and terminal old values — **withdrawn by the bot** after the reply (out of scope by the spec's Standing Constraints); surface delimiter — **fixed** (`c2f55e34`, bot confirmed "Addressed in commits 46f0268 to c2f55e3"); agree/accept switch guard — **fixed** (`c2f55e34`); removal new side — **fixed** (`c2f55e34`). The Discard-on-add finding was **declined with a stated reason** (pre-existing behaviour, no rollback in the contract, a `pm-api` change is forbidden) and referred to the epic; the bot accepted the referral and did not mark it addressed. All three threads are resolved.

CI: green on every head pushed to the PR. Local: one flake in `pm-operator` `ConsoleDialogueTranscriptTest` (one extra blank line) in a full `verify`; the same module suite and the full verify at the same and later heads passed.

### 5. Reviewers

- **coderabbit** (required, `quota_limited`, `review_complete_after_handling`): triggered 2026-12-08T10:13:23Z — refused on quota; re-triggered after 90 minutes (11:48Z) — refused at 12:12:37Z; escalated trigger after a further 90 minutes (13:44Z, `@coderabbitai full review`) — refused; per the quota policy PR #769 was closed unmerged and #772 opened from the same branch; its automatic refusal at 14:03:07Z was followed by a trigger after 90 minutes (15:47:54Z), which it accepted. **Reviewed** commit-covered `21a6b6ea` (review `COMMENTED` 16:01:37Z; marker `final_review_risk_coverage` names sourceCommitId = coveredCommitId = `21a6b6ea`, kind `reviewed`). Every finding handled or withdrawn; it is the review at any head of this PR, so no re-trigger followed the later heads.
- **sourcery** (optional, `quota_limited`): triggered twice, refused on its monthly quota both times ("reviews resume on 21 December 2026"). Optional, so it does not gate.

### 6. Operator questions

1. "The self-review reached its 3-round limit … Run a 4th round to confirm, or accept the run as budget-exhausted?" — options {run a 4th review round, accept budget-exhausted}; selected **Run a 4th review round** (which reported clear).
2. "The merge queue dequeued PR #772 … Re-enqueue, or stop?" — options {re-enqueue the merge queue, stop and report the blocker}; selected **Re-enqueue the merge queue** (the re-enqueued run merged).

Free-text operator messages: none.

### 7. Rule check

`guard: none on this harness (unenforced)` — nothing was enforced by a tool-call guard, so this section counts the run's own actions.

Rule breaks by the run itself (the lane's Shell rule: files are read and searched with the file tools, never with shell commands):
- shell `grep` over build-result log files (several times, to read failure lines);
- shell `tail` and `ls` over build-result and daemon directories;
- one shell `find` over `.plan/temp` for the screenshots;
- `rm` of the base tree's owner marker and `rm -rf pm-mock-runtime/target/machine` (the documented scenario-base reset).

Every repository file was created and edited with the file tools inside the worktree; every script call went through `.plan/execute-script.py`; every build through the resolved build commands; every CI action through `ci`; no `gh`, no `git grep`, no `sleep`, no forced push; no `git stash`, `restore`, `checkout --`, `rebase` or `worktree add`; the one `git commit --amend` corrected an unpushed trailer typo. The detached base tree's owner marker was written inside `.plan/local/` of that tree and deleted before removal; the base tree was removed with `git worktree remove`, never with force.

Spec read: `spec_source: ledger_worktree`, with no `spec_differ` marker. `executor-skew`: **match** (`0.1.2248` both sides) at the start; the worktree executor was `present` (copy from main) at creation and every routed build re-ran it. Server restart: the lane text was re-read and recorded.

### 8. Build server

Setup preflight: **ready**. Builds: `auto` routing throughout; the counted mechanisms are `daemon_longpoll` for every module and gate build, and `in_process_fallback` for the e2e runs, which the plan's assigned ports require in the process environment (the daemon receives none). Fallbacks and retries, one entry each:
- e2e at the plan's ports: `in_process` by plan (assigned ports only in the process environment);
- full `verify` at `21a6b6ea`: one **bound expiry** (`timeout_used_seconds` 1567, `timeout_source: explicit`) while another plan's build held the slot — resubmitted once with `--timeout 3000`, green;
- no launch-fault retry, no `killed` job, no degraded fallback.

### 9. Residue

- Open, referred to the epic: Discard on an added or rewritten read-back does not reverse the server-held instruction (the contract has no rollback; a `pm-api` change is forbidden). The CodeRabbit finding stays unaddressed on purpose.
- Open, for a terminal plan: the terminal's removal read-back (`instruct again`, the old values) — `pm-operator` is untouched by this plan's Standing Constraints.
- Environment, not this plan's code: `showroom.spec.js` "opens the start entry's refinement chat" fails in the e2e suite on this machine and fails on `origin/main` too (base run `maven-2026-12-08-090613.log` line 6858, 2 failed / 313 passed including a `row-menu` failure). One showroom pairing failure was this run's own footprint (its browser session had consumed the mock's `KXQB-MRTN` code); the mock's scenario base was reset and the suite then showed only the base-failing test.
- The base-evidence worktrees (`215-web-decomposition-keep-and-read-back-base`, created twice for the e2e and the pm-operator comparison) were removed with `git worktree remove`, never with force; nothing is owed.
- PR #769 stays closed unmerged; #772 is the landing.

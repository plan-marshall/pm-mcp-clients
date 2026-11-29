# PLAN-62 landing record

epic: ui-improvements

**Plan:** `plan-62-web-plan-phase-workflows`, on the `plan-marshall` lane.
- Harness `claude`, model `claude-opus-5-5`, effort `low`.
- `plugin_version` and `executor_version` `0.1.2183`.
- `total_tokens=42986171`, `total_wall_seconds=106575` (about 29.6 h).
- Inbox `plan-62-web-plan-phase-workflows-001..009.md`: eight candidate lessons, then the landing.

**PR:** #610, merged by the merge queue as `14d728b3` (2026-11-28T22:59:38Z). It has 15 files, +1608/−132 and 14 commits; the head was `8f745a56`.
- The run made two operator-approved rebases onto `main`. The first resolved a content conflict with PLAN-135 in `runtime.ts`. The second was an overlap-only ask on `doc/design/shared/plan-view.adoc`.
- The operator granted one extra code-review round after a triage inline fix ("Jump to now") had brought in a scroll regression.

**Analysed:** 2026-11-29, by one read-only sub-agent in three layers, by reading only (`git diff 14d728b3^1 14d728b3`). Nothing was built or run; every "fails on revert" is reasoned. The binding scope is the spec's Re-Grounding of 2026-11-27 (D1 kept, D6 rescoped, D2 narrowed, D3 deleted).

**CI:**
- Merge group: Maven Build `46198112336` and Integration Tests `46198112271`, both green.
- `main` at `14d728b3`: `46199373455` and `46199373453`, both green.
- `main` at `601072bd` (ledger #621): `46199932682` and `46199932707`, both green.

**Sonar:**
- PR: `sonar_open_new_issues=0` and `count_status: confirmed`, per the landing message.
- Default branch, read 2026-11-29 after the `main` analysis of `14d728b3` (2026-11-28T23:20:55Z): gate OK, 0 new issues, coverage on new code 90.0 %, **3 open**. They are the three PLAN-181 keys (`MockRuntimeEngine.java` S1313, `MockRuntime.java` S4449, `NativeKernel.java` S112), unchanged.

**Reviews:**
- CodeRabbit reviewed four heads: `e60ac549`, `a16a421f`, `24103cce` and `2f27c071`.
- Threads: 0 of 8 unresolved. Review-body items: 3 of 3 handled.
- Code review: 0 blocking, 6 advisory. Functional review: 2 met, 3 met with residuals.

## Layer 1: specified

| Item | Verdict |
|---|---|
| D1 leaf toggle | met (`PlanView.svelte:1788-1808`; `PlanView.test.ts:1338`; e2e `plan-view.spec.js:97`) |
| D1 kind as icon, name without the kind word | met with a residual: there is no e2e assertion of "no kind word in the row", which the Done-when names (`PlanView.svelte:1825-1832`, `processNode.ts:21-72`; `PlanView.test.ts:1354,1365`) |
| D1 "Jump to now" | met with a residual: the e2e scroll check is vacuous, because `plan-view.spec.js:94` asserts a row that `:63` already shows (`PlanView.svelte:1770-1777,1168-1172`; `PlanView.test.ts:1448`) |
| D1 taken and not-taken steps | met (`running-work.json:5826-5869`; `PlanView.svelte:2368-2374`; e2e `:97-128`). NIT: the spec says "muted, with reason", and no reason is shown |
| D1 prune reason and task status through the catalogue | met (`display/index.ts:97-118`; `NodeNarrative.test.ts:137,151`; en and de `plan.prune.*`) |
| D1 `sanity-check` and the wireframe | met (`PlanView.test.ts:1406`; `plan-view.adoc:29,120`) |
| D6 `node=` | met with a residual: L3-1 (`runtime.ts:2294-2310,2197-2228`; `PlanView.svelte:810-822`; `runtime.test.ts:2090-2112`; e2e `:135`) |
| D2 Intent link | met (`NodeNarrative.svelte:48-69,104-113`; `NodeNarrative.test.ts:339`; e2e `:157`) |
| Browser check | met with a residual: 32 after-shots on the operator's decision, but no before-shots, which the Standing Constraint requires |

## Layer 2: implemented

1. Most claimed tests would fail on a revert (reasoned).
2. `PlanView.test.ts:1566` "…scrolls to it" checks only that `scrollIntoView` was called, never on which element. The code scrolls the first `.node-item--running` row, which is an ancestor (L3-4).
3. `PlanView.test.ts:1918` (keep-tab) seeds the store directly. No real address reaches that state (L3-3).
4. Two jump paths have no test: the `findRunningNode` fallback, and the address losing `node=` on a running-task jump.
5. Named in the surface but untouched:
   - `navigation/history.ts` and its test, whose work was already done;
   - `icons/uiIcons.ts`, which was optional: `nav.running` was reused.
6. Outside the surface: `PlanViewScenarioTest.java` (+57), a justified test of the fixture.
7. One advisory in the PR body is stale: "`PRUNE_REASONS` duplicates the Java enum". Commit `20e1162` removed that list.

## Layer 3: correct

No MAJOR finding. Rule checks on the added lines are clean:
- no `{@html}` or `innerHTML`;
- no timer wait;
- no test reads an `.adoc` file;
- no new catalogue key;
- en and de complete.

| # | Sev | Finding |
|---|---|---|
| L3-1 | MINOR | A remembered node outlives a reopen of the same plan (`runtime.ts:2157-2162`). A later Intent → Process switch writes the old `node=` into the address while the tree shows its default selection (`:2205-2211`). `runtime.test.ts:2099` enshrines the retention |
| L3-2 | MINOR | `node=` carries the bare `node_id` (`PlanView.svelte:900-909`), while `navigation.adoc:203` documents a `/`-joined path (`node=execute/land`) |
| L3-3 | MINOR | `plan-view-interaction.adoc:134` promises that `tab=intent&node=` records the node, but `routes.ts:597` drops it, so the `keepTab` branch (`PlanView.svelte:816`) is dead from an address |
| L3-4 | MINOR | A running-task jump scrolls the first running ancestor row, not the task (`PlanView.svelte:1161-1172`), contrary to `plan-view-interaction.adoc:73` |
| L3-5 | MINOR | The icon button's only accessible name is `plan.path.jump` = "to where it is" (`plan_view.en.properties:40`): no verb, and no visible label |
| L3-6 | MINOR | On the task route, the narrative's Intent link switches the tab to `intent` without changing the address (`routes.ts:540-554`) |
| L3-7 | MINOR | `getNodeDisplayName` strips any leading kind word from a real title, so "Tasks overview" reads "overview" (`processNode.ts:45-72`) |
| L3-8 | NIT | Leaf-task rows have no wrap, `min-width:0` or overflow rule (`PlanView.svelte:2422-2434`), which fits the reported clipping. This predates the PR |
| L3-9 | NIT | The leaf spacer is a fixed `0.8rem`, while the toggle's width depends on its glyph (`:2362-2365`) |
| L3-10 | NIT | The narrative's sub-node outline still prints the kind word (`NodeNarrative.svelte:199`) |
| L3-11 | NIT | `selectPlanNode` keeps `follow=on` (`routes.ts:712`), while `navigation.adoc:215` says a selection ends the follow mode |

The landing message lists eight advisories. Six are confirmed, one (the leaf-row clipping) is plausible by reading, and one is stale (`PRUNE_REASONS`). The analysis found two gaps the message does not list: the vacuous e2e scroll check, and the missing e2e "no kind word" assertion.

## Routing and Merge Behavior

- Merge by the merge queue. The run made two rebases, each of which re-staled every head-dependent finalize verdict (candidate lesson 002, a duplicate of `2026-11-13-10-002`).
- Overlap with the running plans:
  - `runtime.ts` and `runtime.test.ts` are declared by PLAN-136 and PLAN-200 (web chat). The diff touches the plan-view region, not the chat region.
  - `PlanView.svelte`, `PlanView.test.ts`, `runtime.ts` and `plan-view.spec.js` are in the surface of PLAN-190 (staged). PLAN-190's Re-Grounding of 2026-11-28 is at `33aed802`, before this merge, so it is **re-grounded at `14d728b3` before it is emitted**.
- Pre-existing on `main`, outside this plan: the designer e2e red (`designer.spec.js:272`, owner PLAN-179 D4), and the `/dev/components` page test that times out under local parallel load (candidate lesson 005).

## Candidate lessons (inbox 001-008)

| Msg | Routing |
|---|---|
| 001 the triage hook's documented inline-fix commit omits `--step` (`no_sanction`) | promoted: plan-marshall store `2026-11-29-07-001` (bug; related to `2026-11-12-19-001`) |
| 002 a pre-merge rebase re-stales every head-dependent verdict | duplicate of `2026-11-13-10-002` (active); not filed again |
| 003 a review sub-agent's npm at the worktree root left `.svelte-kit/generated/` behind | promoted: `2026-11-29-07-002` (bug). Local fact: `pm-web-app/.gitignore:5` ignores `.svelte-kit/`, and the root `.gitignore` does not (Watch, epic.md) |
| 004 the learned build-server timeout is tighter than the observed runs | promoted: `2026-11-29-07-003` (manage-build-server, bug). Fact: `verify -pl pm-mock-runtime -am` takes about 4–6 min under load |
| 005 PLAN-135's `/dev/components` page test times out under local load | project-local: Open Defect in epic.md; no owner yet (the operator's word) |
| 006 a triage inline fix shipped a UI regression that only the next review round caught | promoted: `2026-11-29-07-004` (anti-pattern) |
| 007 owed architecture hint: one failing Playwright spec shows as several Maven build-error findings | owed `architecture enrich insight` (re-target to `pm-web-e2e`), recorded in epic.md. The orchestrator writes no architecture store; this is the operator's word |
| 008 owed architecture hint: lint warnings in `pm-web-e2e` `reports.spec.js` and `start.spec.js` | the same as 007 |

## Landing Checklist

- [x] row `status` → `shipped`; `pr` 610; `landing` `landings/PLAN-62.md`; `plan_marshall_plan_id` `plan-62-web-plan-phase-workflows`
- [x] epic.md: the layer-3 minors with owners proposed; candidate lesson 005 as an Open Defect; 003, 007 and 008 as Watches
- [x] inbox messages 001 to 009 archived
- [x] resume anchor and `queue-view.md` regenerated

## Follow-Ups

- Fold into PLAN-190 at its re-grounding, on the operator's word: L3-1, L3-4 and the two untested jump paths, L3-6 and L3-11. They sit in `selectTask`, `selectPlanNode` and `openPlanView`, which PLAN-190 D1 reshapes anyway.
- Not PLAN-190's, and no owner yet: L3-2 and L3-3 (the address scheme against `navigation.adoc`), L3-5 (catalogue text), L3-7, L3-8 and L3-10 (row rendering), and the two e2e gaps. They need a small follow-up plan, staged only on the operator's word.
- `marshal.json` is stale against the installed plan-marshall: `/marshall-steward` is owed (the landing message).

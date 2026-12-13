# Landing: PLAN-261 — the last small residues of the epic

PR #827, merged 2026-12-13T12:45:03Z as `41ae8ba347f5112f1809ad3e2a8d38468d1976b8` through the merge queue (parent `1d1e0295`). Runbook lane, WS-03, 28 non-ledger files. Landing message: `rb-261-last-small-residues-of-the-epic-001` (`complete: false`: `total_tokens=unknown` on the opencode harness, the known Open Defect 1; every other key carries a value).

Analysed 2026-12-13 by one read-only leaf (three layers, by reading only); the orchestrator re-read the points marked `checked` below at `origin/main`. Everything else is a lead.

## Corroboration

- Sonar (PR 827): quality gate OK (new coverage 100.0, duplication 0.0, hotspots reviewed 100.0), **0 issues**.
- Review gate: 0 unresolved threads, 0 body findings, `merge_allowed: true`. CodeRabbit reviewed two heads and every finding was handled; Sourcery was refused on quota (optional).
- The landing message's numbers (deliverables 5 of 5, 0 open Sonar issues) match.

## Deliverable fidelity

| D | Verdict | Note |
|---|---------|------|
| D1 text guard, seventh rule | met | `textGuard.js:36-69`; report run over the real journeys: 48 reads, all `0 - none`, 36 passed (log read by the leaf). |
| D2 one head count | shipped-modified | The lane kept the overview's "not `paused`" rule (extended to `staged`, `ended`) instead of the spec's `running`-only fallback, because the spec's own D2.3 (the overview test keeps its outcome, running plus pausing is 2) forbids the fallback. The spec's fallback and D2.3 conflicted; the lane's choice is stated and offered for overrule. |
| D3 test and comment honesty | met; D3.1 shipped-modified | D3.1 took the allowed second branch (the test says what it shows). D3.2 is met but its check is degraded (F5). |
| D4 terminal | met | counter test, `cut` test, dead guard removed (reachability read), footer facts. D4.2 covers the `index == 0` path only (F6). |
| D5 records | met; D5.3 and D5.4 shipped-modified | `palette__name` stays a finding (`BlockPalette` is no vocabulary component); `CLI-VD-V-04` stays `pass`; tally 6/8/7 of 21. |

Layer 1: five of five met in substance. Layer 2: sound, no blocker or major. Layer 3: no contradiction of the design; one design-silence decision and two cross-client residues.

## Findings (all minor or info; no blocker, no major)

Checked by the orchestrator (read at `origin/main`):
- **F2** `projectCounts.ts:9`: `NOT_RUNNING_STATES` is a denylist of three states on an open `phase_state` string; every unknown state counts as running (fail-open). The test claims "every state of the plan vocabulary".
- **F4** `FixtureConsistencyTest.java:203-214`: the new case checks the list item (`:153`) against the epic resource and never reads the project detail's `running_plans_count` (`fully-onboarded.json:216`), the figure the web reads; reverting `:216` to 3 leaves it green.
- **F5** `WorkListColumn.test.ts:66-74,285-316`: the start-of-case `toBe(originalMatchMedia)` cannot fail (one caller of `installMatchMedia`), the end-of-case `not.toBe` proves only that the stub was installed, and nothing verifies the `afterEach` restore. The order-dependence is gone and so is the restore check.
- **L3-1** `projectCounts.ts:17-27` against `EpicView.svelte:655-664`: the head counts `pausing`, `waiting_for_you` and `held` as running; the epic page's breakdown counts `running` strictly and the others by name, so one epic reads "2 running" on the overview and "1 running · 1 pausing" on its page. The design (`plan-overview.adoc:77,78,101`) names the figure and is silent on the counting sentence. The helper's comment says the rule is "taken from the design's words" and cites `:77`, which only lists the states: a mild overclaim (F3).

Leads (read by the leaf, not re-read here): F1 `textGuard.js:55-58` (the dangling-hint lookbehind with `(` would flag `plan(s)`; the 48 real views read 0), F6 `RowLayoutTest.java:106-122` (the `index > 0` keep path has only the explorer test), F7 the overview comment "the one rule all three epic rows share", F8 the three head-count sites read two row sources (the overview the project's top-level `plans`, the explorer and work column the nested `epic.plans`; both give 1 in `fully-onboarded` by coincidence of the paused exclusion), F9 the plan-level footer is defined twice (registry and `PlanViewLevel`), L3-2 the terminal still reads the server's `runningPlansCount` (`ProjectWorkLevel.java:194`, `StatusCommand.java:623`) and a `pm-api` Javadoc describes client behaviour (`ActiveEpicSummary.java:30-32`), L3-3 `staged_plans_count` is still the served field, L3-5 `doc/claude_review/cross-cutting/plan.adoc:17-20,53-55` still names `text-guard-baseline.json`.

L3-4 (checked by the leaf, mutation log `094132`): a paused plan counts as running at none of the three sites, the regression guard of PLAN-258 D2.

Not corroborated by reading (the lane's word only): red-at-base runs for D1.1, D2.1, D2.2, the `TuiKeyRegistryTest` and `RowLayout` mutation logs, the shuffle seeds, the "24 declared views" count.

## Handling (default profile)

No layer-3 defect needs the operator at once. Everything minor is residue and goes to the successor epic as inbox messages, not as edits to its files: `ui-improvements-orchestrator-001` (the epic head count: the rule, the row source, the terminal, the state list; four proposed deliverables), `-002` (test strength; three), `-003` (two record leftovers, to be folded into later plans), all filed in the inbox of `ui-improvements-2` on 2026-12-13. The one decision in them is the head count's rule (L3-1); the lane's rule stands until it is decided.

Spec lessons: D2's fallback and D2.3 contradicted each other in the spec (a Done-when that forbids the fallback the spec offers); a spec that names two ways to meet one clause must say which wins.

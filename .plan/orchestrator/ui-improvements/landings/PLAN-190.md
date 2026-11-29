# PLAN-190 landing analysis: `web-plan-task-level` (PR #641, merge `4011ed23`)

Analysed 2026-11-29 by a read-only sub-agent in three layers (by reading, never building), from the message `rb-190-web-plan-task-level-001`, the spec, the merged diff, PR #641 and its threads. Harness `opencode`, `deepseek-v4.1-flash/high`. The orchestrator re-read L3-1 on `origin/main`: the effect at `PlanView.svelte:835` reads `plan`, and `loadPlanProcess` reassigns `plan = res` on every refresh (`:888`).

**Verdict.** By reading, D1 and D2 are met and D3 is partly met; 4 of 5 Done-whens are met and 1 is partly met. There is no blocker and **1 MAJOR**.

- **CI:** green, 16 checks.
- **Sonar:** the gate passed with 0 new issues at head `a32ad3c7`. `main` reads the same 3 known keys.
- **Review:** 6 of 6 threads resolved. The 8 review-body findings were addressed in `0d099dd6`.
- **Bot acceptance:** two CodeRabbit follow-ups ("I am not marking the finding as addressed", 21:41Z) were resolved without a reply, and the PR merged at 22:42Z. So "8/8 handled" is overstated; the two concerns are L3-2 and L3-3 below.

## Layer 1: specified

| Claim | Verdict |
|---|---|
| The task as the list column's object, alone with Up at one column (`plan-view-interaction.adoc:22`, `plan-view.adoc:53`) | Built (`PlanView.svelte:1709-1746, 1748-1890, 1944-1955`) |
| `navigation.adoc:84-96` (#window): the window is computed from the container, list columns are 220–320 px and share the room | **Deviates.** The one-column switch is the viewport query `$narrowLayout` (`utils/narrowLayout.ts:9`); the list column is a fixed `flex: 0 0 280px` (`:2373`); `columnWindow.ts` is unused. The landing's claim "driven by the container width" is false. A probable squeeze at 1024–1279 px with the rail expanded is unverified. |
| A task carries no tab of the plan (`plan-view-interaction.adoc:85`) | True: `applyRoute` clears `objectTab` (`runtime.ts:1727`) |
| `common.kind.task` (en "task", de "Aufgabe") | True (`common.{en,de}.properties:413`), the operator's decision |
| New keys `plan.view.open.title` and others | In no design texts table (INFO) |

## Layer 2: implemented (at `4011ed23`)

| Done-when | Verdict |
|---|---|
| D1 unit: a task push, the compact head with the tree and no tabs, the head returns, no `tab=` | **Met**: `PlanView.test.ts:3580-3653`, `runtime.test.ts:2135-2203`. The `tab=` assertion (`:3590`) is vacuous, because Process is the default and is never written. Test-first is proven by the 14:47Z log (6 failures), not by the commit order. |
| D1 e2e: open, reload, head, Up | **Met** (`mutation-after`, on the operator's word): red `164819.log:879`, green `214158.log` after `0d099dd6` |
| D2: rows and banner in the task column | **Met**: `PlanView.test.ts:3655-3670` |
| D3a: snapshots and screenshots | **Partly met.** The 32 files postdate the last commit that changed a shot state (`c2a154e2`). The "before" shots were taken from the post-change build, so there is no baseline. |
| D3b: the documents match the code | Met, except the #window deviation |

**Outside the Expected Surface:** 17 files, among them `ActionBar`, `WorkControlPanel` (`compact`), `WorkListColumn`, `KindMark`, `chain.test.ts`, the dev page, `showroom.spec.js`, 4 properties files, `components-tags.adoc`, `texts-and-languages.adoc` and the kind-mark svg. The PR body explains each; the landing message does not list them as drift.

## Layer 3: correct

| ID | Sev | Finding |
|---|---|---|
| **L3-1** | **MAJOR** | `PlanView.svelte:835`: the activity effect guards on `plan !== null` (added in `0d099dd6` for a CodeRabbit finding). `plan = res` on every refresh (`:888`) re-runs it, so `loadTaskActivity` (`:1199-1238`) unsubscribes, shows the spinner, re-reads and re-subscribes. The refresh events are runtime-wide, not filtered by plan (`:769-785`, `refreshEvents.ts:39-44`). So the operator watching a worker sees the feed blank and lose its scroll position whenever any plan emits `phase.changed`. No test covers it. Fix: guard on a `$derived` boolean or on the plan id. |
| L3-2 | MINOR | The stale fall-back, an unanswered CodeRabbit follow-up: at the task level the effect at `:851-853` clears `fallbackNodeId` once; a refresh sets it again (`:924-928`) without re-running the effect. The plan's head then shows the old part, not "the part the process is at" (`plan-view-interaction.adoc:79`). |
| L3-3 | MINOR | A plan switch, an unanswered CodeRabbit follow-up: `plan !== null` passes while the previous plan is still held. Moving from P1's task to P2's opens P2's stream behind the skeleton; if P2's read fails, the stream stays open with no column. |
| L3-4 | MINOR | Task rows navigate but are `<button>` elements, not links (`:1651-1656`; `NodeNarrative` `onSelectTask` `:2282`). UI audit UA-039 is therefore NOT closed, as `epic.md` assumed. |
| L3-5 | MINOR | The column window uses the viewport and a fixed 280 px (Layer 1). |
| L3-6 | MINOR | `selectPlanNode` ends the follow mode (`runtime.ts:2343`) but keeps `follow=on` until `syncPath`; no test covers the end of follow. |
| L3-7 | MINOR | The jump test (`PlanView.test.ts:1583-1596`) asserts only the `scrollIntoView` options. The e2e `toBeInViewport` is probably vacuous, and the `findRunningNode` fall-back is untested. |
| L3-8..L3-11 | NIT | Derived state written in an `$effect` (`:849-858`); an unkeyed `{#each activityEntries}` (`:1819`); a heading order with `<h2>` before the task's `<h1>`; "Open this task's level…" jargon and the dead key `plan.activity.select_task`. |
| L3-12/13 | INFO | Raw role, harness and model in the task head. The rule scan is clean: no `{@html}`, `innerHTML`, timer waits or CommonJS; en/de parity holds. |

## PLAN-62 and PLAN-196 items checked here

| Item | Status after this merge |
|---|---|
| PLAN-62 L3-1 | **Open**: `openPlanView` keeps `rememberedNode` for the same plan (`runtime.ts:2161`) |
| PLAN-62 L3-4 | Fixed in code (`:1259-1294`); the test is weak (L3-7) |
| PLAN-62 L3-6 | Closed by construction |
| PLAN-62 L3-11 | Fixed but untested (L3-6) |
| PLAN-62 L3-8 | Closed: rows wrap (`:2650-2715`) |
| PLAN-196 L3-2 (`history.back()`) | Not made worse: every task push clears `openObject`, so Close never steps back over a task entry. It stays latent (INFO). |

## Overlap with plans not yet merged

| Plan | Files it shares with this merge |
|---|---|
| **PLAN-179** (running, #644, not rebased onto `4011ed23`) | 6: `PlanView.svelte`(+test), the dev page (+test), `common.{en,de}.properties`. #644 also changes `ObjectPage.svelte`, which now renders the compact head. A conflict in `PlanView.svelte` is likely. |
| **PLAN-204** | 4: `navigation/chain.ts`(+test) (`buildTaskChain` now `kind:'task'`), `runtime.ts`(+test). Re-ground it. |
| **PLAN-192** | 2: `PlanView.svelte`, `WorkControlPanel.svelte` (`compact`) |
| **PLAN-203** | 2: `runtime.ts`(+test) |
| **PLAN-205** | 1: `PlanView.svelte` |
| **PLAN-207** | 1: `WorkControlPanel.svelte` |
| **PLAN-202, PLAN-206** | none |

## Residue

- **L3-1 (MAJOR), L3-2 and L3-3:** one small fix. All three sit in N7's surface (PLAN-208 `web-plan-tree-residue`, being drafted). Proposed: its D0, on the operator's word.
- **L3-4:** UA-039 (task rows as links) moves to N7.
- **L3-5..L3-7, PLAN-62 L3-1:** to N7.
- **The #window deviation:** to N7, or to the design session if the 280 px trade-off is to be kept.
- **D3:** no true "before" baseline exists; this is recorded, not re-done.

## Lesson candidates

1. A review-triage fix added a reactive dependency to an `$effect` guard, so every refresh resets the feed. This repeats lesson `2026-11-29-07-004`. Rule: a guard reads a `$derived` boolean, never the state object.
2. A bot reply after a fix that says "not marking as addressed" must keep the finding open. Resolving the thread is not accepting the fix.
3. "Before" shots taken from the post-change build do not meet the baseline clause.
4. The landing's claims about applied guides ("container width, never the viewport") must cite a file and line; here the claim was false.

## Unchecked

- Nothing was built or run.
- The reset rate depends on the runtime's event volume.
- The 1024–1279 px layout was not rendered.
- The `.snap.yml` contents.
- Sonar beyond the check-run summary.

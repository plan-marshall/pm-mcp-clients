# Landing Analysis: PLAN-208 — The Plan Tree's Residue

epic: ui-improvements
workstream: WS-01
pr: #671 (merge commit `237edc93`, parent `5a8bdacb`)

> Landing record for PLAN-208 `web-plan-tree-residue`, a runbook-lane plan (sender `rb-208-web-plan-tree-residue`, message `…-001.md`, created 2026-12-02T21:21:43Z). Written after the message was checked against git, `gh` and the merged tree (the message is a lead, never a fact). 23 files, 28 commits. A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the contested point (L3-3: `NodeNarrative.svelte` carries no `white-space: nowrap` on `.child-task__id`) and it holds.
> **The headline: all five deliverables are met by the code and the tests, no MAJOR defect, and the lane's `5` of `5` holds for the code. D5's browser Done-when is only partly evidenced: de and en were measured as "en light and de dark", two of the four theme and language combinations, and two of the spec's measurements (a task id on one line at 390 px, no column cut at 1440 px) are not reported as measured. The narrative column's child-task ids still break mid-word (L3-3), visible in the lane's own 1440 px screenshot.**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 — the process feed survives a refresh and a plan switch | met | `PlanView.svelte:849` `shownPlanId` derived; `:851-873` effect keyed on `loadedPlanId === planId`; `:924-927` retry token; `:958` no task-level fallback. Tests `PlanView.test.ts` about `:3884-4005`: refresh keeps the feed, a plan switch with a failed read unsubscribes, a return picks the running part; each fails on a revert. The lane added a CodeRabbit-driven retry of a failed activity read (beyond the spec, tested) |
| D2 — tree rows: toggle names, targets, hover, task ids, task-row links | met (two minors) | toggle names with `{name}` (`PlanView.svelte:1687-1688`, both packs); `min-block-size: var(--control-height)` and `--toggle-size: 24px` (`:2701-2740`); `.task-id` has `white-space: nowrap`; tree rows are `<a>` with `activateTask` (`:1572-1583`, `:1744-1750`); `NodeNarrative.svelte` `activateChildTask`; nine style and link tests in `PlanView.test.ts` plus the `NodeNarrative` link test |
| D3 — the selected node in the address, the Up link | met (the follow half unproven in the app) | `runtime.ts:2457` `nodePathIn`, `:2490-2518` `selectPlanNode` (writes the path, `delete address.follow`), `:2297` `openPlanView` clears `rememberedNode`; `routes.ts:595-602` parses `node=` for any tab; `UpLink.svelte` text branch; tests in `runtime.test.ts`, `routes.test.ts`, `PlanView.test.ts`, `UpLink.test.ts` |
| D4 — display name, kind icon, escape scanner, reduced motion, jump label | met | `processNode.ts:56-70` strips the kind word only when the rest equals `node_id`; `outputSafety.ts` whole-sequence scanner (7 tests); `PlanView.svelte:1358-1360` `reducedMotion()` gives `'auto'`; en "Jump to now" / de "Spring zum Jetzt"; `plan-view-interaction.adoc:66` |
| D5 — browser check and e2e | partial | `plan-view.spec.js:70-96` (row-name assertion, viewport squeeze, button "Jump to now"), `chrome.spec.js:87-91`; six `208-web-plan-tree-residue-*` screenshots under `.plan/temp/playwright-mcp/`; the mutation-after logs are claimed by name only (not verifiable); the browser matrix is two of four combinations |

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. The lane's `5` of `5` is right for the code and the tests; D5's browser Done-when is not fully evidenced, and the message does not say so.

### Layer 2 — Implemented
- The spec declares 19 paths and the merge touches 23 (`inbox landing-check`: `expansion_detected`). Added beyond the surface: `vocabulary-baseline.json` (`PlanView`: `button 5` → `a 1, button 4`; the re-grounding allowed it), `tokens.test.ts` (allowlists `--toggle-size`), `chrome.spec.js` (the re-grounding required it), `onboarding.spec.js` (the operator chose to fix it on the PR), and `OverviewChangesKeysTest.java` (whitespace only: INFER, the `-Ppre-commit` profile's wider indent, an unintended side effect). Missing: `history.ts` (a HYPOTHESIS entry; the lane dropped `follow` in `selectPlanNode`, consistent with the spec).
- `plan-view-interaction.adoc` changed in three places: `:66` (as specified), `:135` (disclosed) and `:69` (needed by D2, not disclosed).
- About 32 `it(` added, none removed (`PlanView.test.ts` +17, `outputSafety.test.ts` +7, `NodeNarrative` +2, `UpLink` +2, `runtime` +2, `routes` +1, `processNode` +1). Non-vacuity reasoned per test: all fail on a revert except "scrolls to the running node where the position names none", a characterisation test that passes on the old code.
- Reachability: every new function and key has a production caller outside tests and the dev fixture; no orphan key or CSS rule; `--color-bg-subtle-hover` keeps its one user.

### Layer 3 — Correct
No MAJOR defect.
- L3-1 (minor, INFER): `PlanView.svelte:958` refreshes with `isNodeShown(res.nodes, namedNodeIn(res.nodes))` instead of `selectedNodeId`. With no `node=` selection `namedNodeIn` is null, so every plan-level refresh recomputes the default part: an operator who never clicked a node sees the narrative move to the new running part on each `phase.changed`. Before the merge the fallback was sticky. The lane lists it as finding F11 ("disclosed rather than changed").
- L3-2 (minor, not verifiable): `delete address.follow` (`runtime.ts:2510-2513`) may be cosmetic: the re-grounding said `lensFollow` is already false at `:2505` and the layout's `syncPath` rewrites the address. The spec required reproducing the `follow=on` survival in the browser first; the message reports none, only a store-only mutation run.
- L3-3 (minor, re-read): `NodeNarrative.svelte` child-task rows (`.child-task__id`, `:170`) have no `white-space: nowrap`; the ids break ("TASK-" / "001") in the lane's own 1440 `hover-after` screenshot. The spec's "A task id never breaks" sits under the tree rows (`.task-id`), which were fixed; UA-077's id break remains in the narrative column.
- L3-4 (minor, INFER): `getNodeDisplayName` strips the kind word only when the rest equals `node_id`. The spec's HYPOTHESIS that the engine's titles carry the kind word only before the node's own id is unverifiable (stop and ask if refuted) and the message's Hypotheses list does not mention it. A real node with id `execute.envelope` and title `sub-workflow envelope` would show the kind word in the tree row.
- L3-5 (minor): `selectPlanNode` falls back to the bare id when `currentProcessTree` is null or not that plan's (`runtime.ts:2495-2498`); `syncStaleNode` repairs it on load, but "no reader for the bare form" holds only for sub-nodes.
- L3-6 (minor): `href={taskHref ?? undefined}` on both task-row `<a>` elements: with no path the row is a non-focusable anchor, a keyboard regression against the old `<button>`; the narrative's child-task rows carry no `aria-current` (the lane argues the narrative never shows the open task: finding F12).
- Nits: `PlanView.test.ts:3912` has `async () => {    let onRuntimeEvent` on one line and `PlanView.svelte:958` is over 100 columns; `pm-web-app`'s `quality` script has no `format:check`, so CI is green (INFER: `npm run format:check` would fail on these files); `runtime.ts:2476` cites `navigation.adoc#addr-node`, which does not exist (the sentence is at `navigation.adoc:203`); `activityReadFailed` is a `$state` read only in non-reactive code; "Spring zum Jetzt" is terse.
- CLAUDE.md web rules hold: no `innerHTML` or `{@html}`, no timer wait, ES modules, no new dependency, the five scripts intact, no `.adoc` read by a test. `--toggle-size` is a component-local property, not a design token (the spec's "no new token" read as design tokens).

### Conformance to the Project's Own Rules
- `skills added: svelte-core-bestpractices, modern-web-guidance` is present; four guides are named (`accessibility`, `form-factor-adaptation`, `motion`, `single-line-overflow`); whether each was retrieved is not verifiable. The `form-factor-adaptation` ("coarse-pointer target size") claim is overstated: no `pointer: coarse` rule, the 44 px comes from the existing `--control-height` below 768 px (INFER).
- The mailbox read: the plan id is not digit-leading, so no `invalid_target_plan` and none reported. No shell-listing habit visible. Pushes were batched (disclosed), and a type error at `b651ade3` was fixed four commits later (disclosed).

## Declaration Currency

Line shifts of this merge: `PlanView.svelte` +6 from `:68`, +12 from `:732`, +28 from `:827`, about +63 from `:1227`, +72 from `:1292`, +96 from `:1493`, +98 from `:1650` (CSS +97 from `:2587`); `runtime.ts` +4 from `:165`, +5 from `:2288`, +31 by `selectPlanNode`; `routes.ts` +1 after `:597`; `chrome.spec.js` +1 after `:85`; `onboarding.spec.js` +1 after `:176`; `tokens.test.ts` +1 after `:32`.
- PLAN-209 ("run after PLAN-208": now satisfied): `PlanView.svelte:1898-1908` is about `:1996-2006`; `runtime.ts:1384-1401,1436-1446` is `:1388-1405,:1440-1450`; `routes.ts:674` is `:675`; `chrome.spec.js:269-271` is `:270-272`; the task-row and narrative links are a ready pattern for its rail and bar links.
- PLAN-221: `PlanView.svelte` citations (`:488-535`, `:800-802`, `:2237-2266`, `:525-530`) drift +6 to +98; its one-`phase.changed`-per-read tests run against the new activity effect and `loadPlanProcess` token logic; `plan-view-interaction.adoc` changed at `:66`, `:69`, `:135`.
- PLAN-226: `tokens.test.ts:49,:792-833,:993-1017` +1; style-block cites in `NodeNarrative.svelte` and `PlanView.svelte` shift; `--toggle-size` is allowlisted (check its fixtures).
- PLAN-85: `chrome.spec.js:98,105` → about `:100,107`; `routes.ts:99,:762-764` → `:764-765`; `onboarding.spec.js:176-181` has a German-heading fix its D1 should know.
- PLAN-204: `runtime.ts` citations shift +4 to +31; `selectPlanNode` and `rememberedNode` now carry the path. PLAN-192: `PlanView.svelte` citations +6 to +98. PLAN-72: `vocabulary-baseline.json` `PlanView` changed. PLAN-207: `tokens.test.ts` +1. PLAN-214: `plan_view.{en,de}.properties` values changed at `:41`, `:122`, `:124`. PLAN-216: `plan-view.spec.js` references +5 and +9 after `:67`.
- Not affected by reading: 140, 210, 211, 212, 213, 215, 217, 218, 219.

## Metrics and Anomalies

- `complete: false`: `inbox landing-check` names `total_tokens=unknown` and `plugin_version=unknown` as missing (harness `opencode`).
- `sonar_open_new_issues=0` and 96 % coverage are the lane's reads (Sonar check SUCCESS at the head `60cb8011`; not re-read). CodeRabbit reviewed `a9cbfd48`, `dcd88127` and `2c3a8ffa` (7 findings, six threads plus one body note, all resolved); Sourcery refused on its own budget.
- GitHub stopped creating runs for about two hours in the lane's account (not checkable).

## Routing and Merge Behavior

Merged through the queue as #671 at `237edc93` (2026-12-02T21:02:24Z) with head `60cb8011` after 28 commits.

## Reconciliation Actions

- [x] queue `PLAN-208` → shipped, row stamped (`pr` 671, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: D5's browser matrix and the minors
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged):
1. A browser re-check: de and en by dark and light at 390 px, a task id on one line, the narrative's child-task id break (L3-3), the dark hover.
2. Decide whether a plan-level refresh re-picking the default part is intended (L3-1); if so, state it in the design.
3. Reproduce the `follow=on` survival in the browser to settle L3-2; confirm the engine's node titles against `getNodeDisplayName` (L3-4).
4. `npm run format:check` on `PlanView.test.ts:3912` and `PlanView.svelte:958`; consider `format:check` in `quality` (PLAN-226's area).
5. Re-ground 209, 221, 226, 85 and 204 before emission; mark 209's "after PLAN-208" as satisfied.

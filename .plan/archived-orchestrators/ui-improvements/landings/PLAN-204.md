# Landing Analysis: PLAN-204 — the epic's name in the breadcrumb and the decomposition's project

epic: ui-improvements
workstream: WS-03
pr: #692 (merge commit `49dbac1af02dc95c92e3633bc84f57729c385338`, merged 2026-12-07T05:50:22Z, branch `fix/204-web-epic-name-and-decomposition-project`)

> Landing record for one shipped plan. Runbook lane (sender `rb-204-web-epic-name-and-decomposition-project`, message `-001.md`, created 2026-12-07T05:52:08Z, drained in the round "analyze, land and emit"). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged code through `git show 49dbac1a:`. The lane's facts are leads: the progress file and `guard.log` were not opened. The plan was emitted on 2026-12-03 and ran four days; the merge queue dequeued it once on a `pm-operator` generated-data flake and the lane re-enqueued the same head on its own question to the operator.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D0 minors (amended) | shipped as specified | unknown wait reason echoed (`EpicView.svelte:540` default case, key `epic.views.wait.other`); a switched epic clears the previous epic's error (`EpicView.svelte:60`); the `EpicIntentPanel` refresh test rewritten to reach the `refreshing` branch (`EpicIntentPanel.svelte:72`); PLAN-191 L3-2 dropped to the design session as the re-grounding says |
| D1 the epic's title (UA-037) | shipped as specified | `chain.ts:132` `facts.epicTitle \|\| epicId`, `display_name` moved to the project crumb (`:135`); `TopBar.svelte:44-47` passes the store title keyed by epic id; `runtime.ts:1549-1552` names a deleted epic by title, else id, never `display_name`; `currentEpicTitle` is written only at `EpicView.svelte:434` and cleared at `:62` and `:388`, the same two paths that clear `currentEpicResource` |
| D2 the decomposition's project (UA-038) | shipped as specified | `EpicDecompositionView.svelte:79-103` reads `project_id` of `getEpicResource` once per epic, shows the loading state while unresolved, the error pattern with no decomposition request on a failed read; the route page reads no `?project=`; `git grep pm-mcp-clients 49dbac1a -- pm-web-app/src` outside tests, `routes/dev`, `startFixtures.ts` and `test/` returns no hit |
| Constraint: keep-minimal list, no `pm-api` contract change | met with one deviation | 15 files, +421 −54; `routes.ts`, `WorkListColumn`, `TriagePage`, `pm-mock-runtime` untouched; `EpicResource` unchanged; the two `pm-api/src/main/resources/messages/epic_view.{en,de}.properties` gained `epic.views.wait.other` (L1-1) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf per landing (reading 15 files of Svelte and TypeScript whose defects live in async ordering); the orchestrator re-read the load-bearing points at `49dbac1a`: `EpicDecompositionView.svelte:21-30, :74-106, :212, :348`, `EpicView.svelte:62, :388, :434, :439`, `TopBar.svelte:42-64`, and the `pm-api` diff (two lines, the new key in both catalogues).
- **Verdict:** layer 1 sound with soft points; layer 2 confirmed with two weak tests; layer 3 no blocker, minor residuals. The code is safe on `main`.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (minor) | D0's amendment (echo an unknown wait reason) needs a message string, yet the keep-minimal list says `pm-api` stays untouched; the lane added the key to both catalogues, the only `pm-api` change | checked | refutes | `epic_view.{en,de}.properties:61`; `EpicView.svelte:542` its only user |
| L1-2 (minor) | the e2e Done-when guards nothing: the mock's default selection is `pm-mcp-clients` and the epic lives there, so `decomposition.spec.js` passes with or without `?project=` (the spec says so itself) | checked | confirms | `decomposition.spec.js:8, :95` |
| L1-3 (info) | the D1 premise holds: `display_name` is the project's by contract | checked | confirms | `EpicResource.java:34` |

No layer-1 verdict is persisted: no finding names a corpus claim of a staged spec.

### Layer 2 — Implemented

- Every deliverable traces to code and to tests; no file is unexplained; the e2e change is the two-line `?project=` removal; no `.adoc` read, no `setTimeout`/`waitForTimeout`, no `innerHTML`/`{@html}` in the diff; the new waits are `vi.waitFor` and `tick`.
- **L2-1 (minor):** the epic-id key guard (`title.epicId === selectedEpicId`, `TopBar.svelte:44-47`, `runtime.ts:1552`) has no test that can fail: `TopBar.test.ts:152` and the `runtime.test.ts` cases use matching ids only; removing the guard keeps every test green.
- **L2-2 (minor):** the test "reuses the epic's project on an event-driven reload" (`EpicDecompositionView.test.ts:187`) does not prove "read once per epic": `getEpicResource` always resolves `plan-marshall` and its call count is never asserted, so a load that re-read the resource every time would pass.
- **L2-3 (minor):** the new `epic.views.wait.other` key has no `pm-api` test; only the web test reaches it through the catalogue (key parity is checked by `EpicViewCatalogueTest.java:122`).
- Not shown by reading: the mutation-after run of the `EpicIntentPanel` test, the browser checks (19 captures, 8 per matrix), the per-head test runs (3922 tests at the end), `-Pe2e` 292 passed / 75 skipped.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `EpicDecompositionView.svelte:26, :90, :212, :348` | a switch from epic A to epic B: `epicId` is derived and flips at once, `projectId` is replaced only after B's resource read; `cut`, `committed`, `readBack` and `errorMessage` are not reset on the switch | in the window, an open instruct dialog could call `instructDecomposition(projectId of A, epicId of B)`; A's committed banner can render beside B's cut; a failed B read announces from A's stale `cut` | minor (old behaviour on a path this diff made newly reachable) |
| L3-2 | `chain.ts:135`, `TopBar.svelte:62` | a cross-project deep link with a remembered selection naming another project | the project crumb's label is the epic's project, its link the selected project's; for one render it can show the previous epic's project name, since `currentEpicResource` is unkeyed and cleared by a post-render effect (`EpicView.svelte:51-62`) | minor; the spec's accepted residual (line 227) |

The guards the lane describes hold under the four traced races: a same-epic reload overtaking the first read (`loadGeneration`, `:80`, the `finally` at `:103` leaves `isLoading` to the newest read), a switch while the project read is pending (`targetId` captured before the await), the single-slot project cache keyed by epic (`:87-91`), and the destroy guard (`EpicView.svelte:387` bumps the generation before the store is cleared; test at `EpicView.test.ts:1050`). A pending read is not invalidated when `epicId` becomes empty and `onDestroy` does not bump the view's generation: a late answer writes component-local state only, harmless. **Not shown by reading:** whether the runtime serves an `EpicResource` for an epic whose cut is still staged and uncommitted (`EpicDecompositionView.svelte:90`): a 404 would show the error pattern and never load the cut.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| no new dependency | conforms | no `package.json`, POM or lockfile in the diff |
| no generic exception | conforms | the new catch is `catch (err: unknown)` with `errorCodeOf` (`EpicDecompositionView.svelte:96`) |
| no timer wait in a test; text sinks only; ES modules | conforms | see Layer 2 |
| the literal `pm-mcp-clients` leaves production source | conforms | zero hits |
| keep-minimal list, no `pm-api` change | deviates (minor) | L1-1: one message key |
| `svelte-core-bestpractices` | conforms | `EpicView` and `EpicDecompositionView` are runes mode; the legacy `<svelte:fragment slot="footer">` at `EpicDecompositionView.svelte:530` is unchanged |
| ZERO Sonar, tests green, browser checks | not shown by reading | run results |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 a message key outside the keep-minimal list | minor | `epic_view.{en,de}.properties:61` |
| L1-2 the e2e spec guards nothing | minor | `decomposition.spec.js:8, :95` |
| L2-1 epic-id key guard untested | minor | `TopBar.svelte:44-47`, `runtime.ts:1552` |
| L2-2 "read once per epic" unasserted | minor | `EpicDecompositionView.test.ts:187` |
| L2-3 new key without a `pm-api` test | minor | `epic_view.en.properties:61` |
| L3-1 stale component state across an epic switch | minor | `EpicDecompositionView.svelte:26, :90, :212, :348` |
| L3-2 cross-project project-crumb pairing | minor (accepted) | `chain.ts:135`, `TopBar.svelte:62` |

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`, `plugin_version=unknown`): the landing message is INCOMPLETE under `inbox landing-check`, the `opencode` harness gap (decision 8, 2026-11-23): one pointer line. `model=deepseek-v4.1-flash/high`, `effort=high`.
- Duration: emitted 2026-12-03, merged 2026-12-07T05:50Z (four days, the spec was long-lived; the lane's own wait was the queue and the quota of the reviewers).
- Anomalies: the merge queue dequeued the PR once (merge-group run 47754479897, `pm-operator` `WorkChatDialogueTest.streamEndFallsBackToPollingWithoutBlocking`, a generated-data flake, `pm-web-app` skipped); the lane asked the operator and re-enqueued the same head. A `-Ppre-commit` run froze when the machine slept (exit 143) and was re-run green. Direct `./mvnw` runs per the spec's own constraint, deviations recorded by the lane. The stuck surefire process of this plan's worktree is still the operator's open act.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `54ce5e6b` twice, two inline findings (a stale resource read storing the wrong project; a late read after unmount restoring the title), both fixed in `d5a2ab1b`, replied and resolved; Sourcery refused on quota (optional). `runbook_lane review-gate --pr-number 692` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`: identical to the landing; `review_body_findings_handled` not re-verified.
- CI/merge: merge queue, one dequeue and re-enqueue of the same head (above); merge head `46d91b9e`.
- Sonar: the lane reports `sonar_open_new_issues=0`; the re-read at analysis time is `undecidable` (`analysis_revision` `46d91b9e`, no figure): neither verified nor contradicted.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 692
- [x] row `landing` stamped `landings/PLAN-204.md`
- [x] row `plan_marshall_plan_id` stamped `rb-204-web-epic-name-and-decomposition-project`
- [x] epic.md narrative reconciled
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

- **L3-1 (stale state across an epic switch) and L2-2 (read once) belong to PLAN-215** (`web-decomposition-keep-and-read-back`, staged, WS-03; it depends on PLAN-204, which has now shipped, and it edits `EpicDecompositionView.svelte`): rule R22 folds them into a staged spec when one fits. The operator's word decides; nothing is staged or edited.
- L2-1 and L2-3 stay in this record; the cross-project crumb pairing (L3-2) is the spec's accepted residual.

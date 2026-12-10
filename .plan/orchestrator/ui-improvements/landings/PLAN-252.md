# Landing Analysis: PLAN-252 — web-verification-residue-two (STOPPED before merge, PR #802 open; D2, D3 code and D5.3 met, D1 partly, D4 partly, D5 evidence and D6 not done)

epic: ui-improvements
workstream: WS-03
pr: #802 (open, head `7d42b55b`, branch `feature/252-web-verification-residue-two`, base `d0823513`; 20 files, +343/−127; mergeable CLEAN)

> Landing record of the lane run `rb-252-web-verification-residue-two` (message `rb-252-web-verification-residue-two-001.md`, created 2026-12-09T21:47:31Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). The run stopped by its own spec's merge rule (an unmet Done-when forbids the merge). Facts: `deliverables_done=0` is wrong (see D-6), steps `implement:partial, self-review:open, reviews:n/a, merge:n/a`; CI is green (Sonar, both builds, quarkus-alignment, integration-tests, dependency-review); CodeRabbit and Sourcery were both quota-refused, so the PR has NO review (CodeRabbit "next review in 42 min", Sourcery out until 2026-12-21); Sonar read through the MCP for PR 802: no open issues (`sonar_open_new_issues=0` at `7d42b55b`, hotspots not read). One read-only leaf read the PR diff and the spec; the report is a lead and each claim was re-read.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 31 raw elements onto the vocabulary | partly: baseline 31→25, only downward | clean conversions: ProjectOnboarding `TextField`, PlanView `Button` ×2, DecisionView `Button`; Explorer sort `SelectField` and EpicView `:1080` `ExternalLink` (one, not two; baseline `a` 2→1); the "not convertible" claim holds for CommandPalette combobox, NavRail, Settings inline rename (`SettingsView:1277`, `TextField` has no `ariaLabel`) and `EpicView:1298` (`ExternalLink` has no `testid`); it is REFUTED for `ProjectExplorerView.svelte:1553` (`SelectField` has `ariaLabel`, `testid`, `options`, `onchange`); D1.2 (`test:theme`, `-Pe2e`, screenshots) not run |
| D2 refresh error, counted flag, `announceCarried` | partly: D2.1, D2.2 met; D2.3/2.4 not reproduced | `OverviewView.svelte:793` resets `detailRefreshError`, `refreshesInFlight` at `:481-516`; three tests at `OverviewView.test.ts:~842-923`, test commit `11750256` before fix `256e8b13`, red before; "not reproduced" is plausible (`PlanView:108` resets `intentSettled`, first read has `changedRevision` null) but the diff has NO PlanView test for it, so no regression guard, and the early return at `PlanView:690-694` never clears `announceCarried` (latent) |
| D3 480px cap, tab title, unknown project | met in code, browser clause not run | `SettingsView.svelte:1782-1796` cap moved onto `:global(.field)`, `.radio-group`, `.field-row`, `.form-footer`; `pageWidth.test.ts` two real tests, red before; `EpicDecompositionView` sets `currentEpicTitle` (one extra serial read; a failed title read is swallowed), cleared in `onDestroy`; `layout.test.ts` en/de (the de case compares an identical epic title: adds little); `texts-and-languages.adoc:198` corrected; `announce={false}` removed at `ProjectExplorerView:1266`, test asserts `role=alert`, red before; D3.4 (1440 px) not run |
| D4 thin tests | partly | PlanView thin test strengthened (row `work-item-core-plan`), no mutated line named; explorer test clicks the act and asserts `currentRoute='projects'`; German tests added (`EpicDecompositionView.test.ts` "Verwirf die Änderung"; `DecompositionReviewView.test.ts` asserts `instruct-cancel` "Schließen", a different key than the spec named); `catalogue.test.ts` five `decomposition.*` keys; mutation evidence for three tests only; `GitSourceIntakeModal.test.ts` NOT in the diff: `await Promise.resolve()` flushes remain at `:213,214,264,265` against the spec's explicit clause |
| D5 -Pe2e, browser evidence, finding, Sonar | partly | D5.3 met (`view-density-and-filtering.adoc:40`, "names widths only" and "maps kinds"; says Settings is not on `DashboardPage`); `-Pe2e`, screenshots and the `/projects/does-not-exist` case not run; the Sonar read is now possible and clean |
| D6 additive state, `work-list.spec.js` | not done | nothing in the diff; the lane's claim that a state can feed the work list is plausible: `WorkListColumn.svelte:59` reads `getProjectDetail` (`GET /api/v1/projects/{id}`), the scenario's routes include `/projects/pm-mcp-clients` and `pm-mcp-core`, and `explorer.long-id` already overrides `GET /api/v1/projects` through `facts.runtime.routes`; the 43 states match the spec's count |

## Layer 3 — Correct

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | minor | `tokens.test.ts:1048-1055` | the focus-ring floor lowered from 24 to 23 with a comment as reason; defensible, relaxes a guard |
| D-2 | minor | `PlanView` test file | no `announceCarried` A→B guard test; add a pending A read then a switch to B, and clear the flag in the early return |
| D-3 | minor | `ProjectExplorerView.svelte:1553` | the settings `<select>` is convertible; the lane's reason is wrong |
| D-4 | minor | `EpicView.svelte:1080` | the `ExternalLink` lands in a plain `span`: 24 px minimum, loses the running-text exemption |
| D-5 | major (process) | Standing Constraints | `modern-web-guidance` not run, `-Ppre-commit` not run, no 1440 px or Playwright evidence |
| D-6 | minor | landing message | `deliverables_done=0` and `self-review:open` although D2, D3 and D5.3 are met; the report is more pessimistic than the diff |
| D-7 | minor | `GitSourceIntakeModal.test.ts` | the two `Promise.resolve` flushes stay against the spec's clause (the lane admits it) |

Nothing makes the PR unmergeable: no conflicts, CI green, Sonar clean, 20 files (no review-limit risk). It is not mergeable under the spec's own rule (unmet Done-whens).

## Routing

Remaining work for the same branch (or a new plan): the `announceCarried` test and flag (D-2); the two `Promise.resolve` flushes and the mutation lines (D-7); Explorer `:1553` (D-3); `./mvnw verify -Ppre-commit` with its rewrites; `-Pe2e`, the theme audit and the 1440 px evidence with `modern-web-guidance` run; D6 (state, two Java test edits `IntentScenarioTest` 43→44 and `ScenarioStateContractTest.declaredRoute`, the spec case); one CodeRabbit review; then merge. Open Defect 23 keeps these.

## Reconciliation actions

- Queue row PLAN-252 `parked` (the lane stopped; not shipped), `pr` #802 set; the spec stays staged with the row; the message is archived. `epic.md`: Decisions entry; Open Defect 23 keep-line updated. The operator decides how it is finished (a question put in the reply).

## Follow-Ups

None staged. Candidates: finish on the same branch, or merge after the code steps and re-stage the evidence and D6 as a new plan.

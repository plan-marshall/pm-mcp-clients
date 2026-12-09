# Landing Analysis: PLAN-249 — web-verification-residue (shipped, 1 of 6 deliverables fully met; D6 not started, E2E clauses unmet)

epic: ui-improvements
workstream: WS-03
pr: #794 (merged 2026-12-09, merge commit `d33b9f17`)

> Landing record of the lane run `rb-249-web-verification-residue` (message `rb-249-web-verification-residue-001.md`, created 2026-12-09T18:27:20Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Facts: `deliverables_done=1` of 6 (D4 only), `unresolved_review_threads=0`, `sonar_open_new_issues=0` (not checkable by reading), `steps=...self-review:budget-exhausted...`, `cleanup_owed=true`, `total_tokens` and `plugin_version` `unknown`. The PR body states the unmet clauses openly. One read-only leaf read the merge diff and the spec; the orchestrator re-read three leads at `origin/main` (Settings `max-width: 480px` at `SettingsView.svelte:1774,1789`; `StandardScenariosTest` pins six primary scenarios; PR #799 open, BEHIND, 43 files).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 tab titles | met | `routes.ts:190-196,248-276` (`TitleState`, id-keyed plan and epic titles), `routeTitles.test.ts`, `layout.test.ts` (en and de, count prefix, `waitFor`); browser shots `249-tab-plan-after.png`, `249-tab-epic-after.png` exist (the PR body still says "not run": stale) |
| D2 page width | met in code, browser clause partly | the three views sit in `DashboardPage`/`TriagePage`, own `max-width` removed, the guard fails on removal; the 1440 Settings shot shows the cards at 480 px with two thirds empty (X1) |
| D3 unknown project | partly | `ProjectExplorerView.svelte:1259-1269` `ErrorState`, test asserts heading, act, code only in `details`; keys sit in `common.error.project_not_found.*` (the `error.*` area is closed to `ApiErrorCode` members, justified in the PR notes); `error-pattern.spec.js:48-71` written, NEVER run with `-Pe2e`; `249-not-found-after.png` is a blank frame |
| D4 Close read-back | met | `…read_back.close` + `aria-describedby` in `EpicDecompositionView.svelte:512-520` and `DecompositionReviewView.svelte:156-166`; shared `decomposition.discard` keys untouched; `instruct-cancel` keeps Discard; `catalogue.test.ts` lists only the two `start.*` keys |
| D5 twelve residue items | partly | items 1, 3, 4, 6, 7, 8, 10 fixed with tests; 2 fixed but the old thin test kept beside the new one; 9 test only (probably passes on the old code); 5 (Overview) reported "not reproduced" but DOUBTFUL (below); 11 added, not replaced; 12 (work-list scroll E2E) not done |
| D6 31 raw elements | not implemented | `vocabulary-baseline.json` untouched; no `converted/stays` list |

**The E2E blocker is real and the clause was mis-specified.** `StandardScenariosTest` asserts exactly the six primary scenarios and fails on any seventh `.json`; the spec ordered "a NEW scenario file" (`:83`) and its verify-first clause did not catch the invariant. The run added an 8875-line `running-work-long.json` (`016145ba`) and reverted it (`71c4dfbb`), which is accurate. Unblocking is an operator decision on the mock corpus (widen `primary.txt`, `StandardScenarios.PRIMARY_SCENARIOS` and the test), or extending `running-work.json` and re-pinning every spec that counts its rows (the spec forbade that); a jsdom test cannot assert scrolling. The orchestrator's spec error, recorded.

## Layer 3 — Correct

| id | severity | anchor | consequence |
|---|---|---|---|
| X1 | major (probable, medium confidence) | `SettingsView.svelte:1774,1789` `.settings-section { max-width: 480px }` | every section is capped, including the paired-devices table (`devices-table`, was 1024 px) now in a 480 px scroller; the spec asked a reading measure for forms only; the Access tab was never captured |
| X2 | minor | `EpicView.svelte:428` (`onDestroy` sets `currentEpicTitle: null`), `AppRouter.svelte:66-68` | EpicView unmounts on the `decomposition` route, so the decomposition tab always reads the loading text; `texts-and-languages.adoc:198` says "until the epic's page has set the title", misleading; no decomposition-route case in the layout test |
| X3 | major (process) | PR body vs landing | the PR body says "browser checks not run", the landing says they ran; D3 and D4 browser clauses not claimed; the D3 shot is blank |
| X4 | minor | landing | no per-item `fixed / not reproduced` list for D5's twelve and no D6 `converted / stays` list, which the spec requires |
| X5 | minor | landing | "7 of 9 met" is a miscount (the spec lists ten items: 8 fixed, 2 not reproduced) |
| X6 | minor | `PlanView.svelte` `announceCarried` | the flag resets only when the newest read settles for the same plan; a plan switch mid-read can leave it set and announce a spurious change on the next plan |
| X7 | nit | `ProjectExplorerView.svelte:1264` `announce={false}` | the not-found state that replaces the page is not announced |
| X8 | nit | tests | `de` of `instruct-cancel` not asserted; no navigation assertion for the act; `await Promise.resolve()` flushes (no sleeps, no `{@html}`) |
| X9 | nit | scope | beyond the spec, each justified in the PR or review: `chain.ts`/`nav.ts` id flags, `templateStyle.ts` markup scan, `nav.test.ts`, `$state.raw`; the `view-density-and-filtering.adoc` append the spec listed was not done, the D2 hypothesis refutation lives only in a commit body |

**D5 item 5, "not reproduced", doubtful** (base `OverviewView.svelte` untouched): `selectProject` (`:776-808`) clears `endedError` but not `detailRefreshError`; `loadProjectDetail` (non-background) clears it only on success (`:459`), so with B's read pending or failing, A's notice stays; `refreshAll` sets `refreshing` at `:482` and clears it in each `finally` (`:512`) with no counter, so overlapping calls end it early. A test that never held two reads open could not reproduce either. Both stay open.

**The pre-commit rewrite is still owed to `main`.** The run left three pm-operator files rewritten (whitespace only: `AnswerCommand.java` +6/-4, `WorkActionsClientTest.java` +24/-24, `ProjectWorkLevelTest.java` +4/-4; all PLAN-140's files) and opened PR **#799** `chore/249-openrewrite-format` (open, BEHIND, 43 changed files because the branch carries pre-squash history); its net diff should be those three files, and it must not revert ledger files (diffing its head against `d33b9f17` shows PLAN-140 ledger deletions from its older base). Merging needs the operator's word; the worktree `249-web-verification-residue` is clean and removable once #799 is merged or closed.

Process: the PR merged with D6, the E2E clauses and two D5 items unmet; the quota policy and the PR body cover the merge, the landing's `self-review:budget-exhausted` contradicts its own section 4 (a first round ran and later rounds were skipped); no clearance is claimed.

## Routing

- D6 (31 raw elements), D5-5 (Overview), D5-2/D5-11 (thin PlanView test), D3b/D3 browser/D4 browser (an `-Pe2e` run), X1, X2 (needs the doc line too), X6 to X8: no owner; candidate one follow-up web plan "web-verification-residue-2" (no overlap with the running PLAN-250, PLAN-251 or PLAN-74; X2's doc line is documents only).
- D5-12 (work-list scroll E2E): the operator decides the mock corpus first (open question).
- PR #799: the operator's word to merge, or rebase it onto `main` first.
- X3 to X5: this record.

## Reconciliation actions

- Queue row PLAN-249 `shipped` (1 of 6), `pr` #794, `landing` set; pair archived; message archived.
- `epic.md`: Decisions entry, Open Defect 23, a pointer on Open Defects 16, 18 and 19.

## Follow-Ups

None staged (the operator words every staging). Open questions for the operator: the follow-up web plan; the mock corpus for the work-list E2E; PR #799.

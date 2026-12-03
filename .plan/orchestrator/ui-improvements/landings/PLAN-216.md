# Landing Analysis: PLAN-216 — The Overview's Rows Conform to the Design

epic: ui-improvements
workstream: WS-03
pr: #695 (merge commit `8fdf5ca5`)

> Landing record for PLAN-216 `web-overview-rows-conform`, a runbook-lane plan (sender `rb-216-web-overview-rows-conform`, message `…-001.md`, created 2026-12-03T15:24:20Z, harness `opencode`, model `deepseek-v4.1-flash/high`). Written after the message was checked against git, the merged tree and the red-run log (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the contested point (`OverviewView.svelte` `rowMenuItems`) in the merged tree and it holds.
> **The headline: the behaviour of all four deliverables is present and unit-tested; the lane's grade of 2 of 4 is about evidence order and is wrong in both directions: D4's ended page IS test-first (the unit test is in the red commit and in the log's failed list), while D2's "never renders the project list as tabs" test was added in the review-fix commit `7163a7cc`, not red-first as the report says. The one functional gap: three epic acts (`next`, `auto`, `common_files`) are no longer reachable from the overview rows; the code excludes them on purpose, but the spec asked to report a refuted hypothesis before building and the report marks it "confirmed".**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — rows are a `RowLink` with a `RowMenu` | met | unit red-first; the e2e (middle click, menu by keyboard) added with its fix, not red-first (the lane's grade is right) | plan row `OverviewView.svelte:1309-1383`, epic row `:1432-1462`, `RowMenu` label `overview.row.more_for` (`:562-572`); no `overview-control` panel, no "Actions" `IconButton` |
| D2 — project list is a list, a lost selection stays pinned, a background refresh keeps the rows | met | pin and focus tests red-first; the "no tabs, `aria-current`" test came with the review fix `7163a7cc`, NOT red-first (the report's "failing `9e052092`" is wrong for it) | `refreshAll` `:456-483` pins, `loadProjectDetail(…, background)` `:435-454` skips the skeleton, project rows are `RowLink`s `:1014-1040`, no `role=tab` |
| D3 — no text button, no acting link, no state pill | met | red-first (log) | `StatusLabel`, `ReasonBadge`, `PrChip`; the epic counts stay text (`:1443-1451`, `components-tags.adoc:64`); baseline entry dropped |
| D4 — the minors and the browser check | met (filter, empty states, phase once, ended page) | ended page red-first and evidenced (spec allows unit OR e2e; the report's "NOT EVIDENCED" is wrong); the browser `mutation-after` is genuinely not evidenced (no revert, predates the last two commits) | unit tests and the e2e "returns to the ended page it left on Back" |

Process breach: the spec says "commit each red test before its fix, review fixes included"; `01a1dd4f`, `7163a7cc` and `142f839b` each carry test and fix in one commit.

## Three-Layer Analysis

### Layer 1 — Specified
As in the table: behaviour 4 of 4, evidence order gaps in D1 (e2e), D2 (one test) and D4 (the browser `mutation-after`). The right grade is "4 of 4 in behaviour, three order gaps"; the lane's 2/4 stays as its own record.

### Layer 2 — Implemented
- Files match the Expected Surface plus the spec's own re-ground additions; the extras are sanctioned (`WorkControlPanel.svelte`: the `hideBar` prop and the exported `runAct`; `theme.test.ts`, `pairing.js`, `start.spec.js`, `showroom.spec.js`, `plan-view.spec.js`, `vocabulary-baseline.json` shrunk correctly). `RowLink`, `RowMenu`, `ActMenu` and `runtime.ts` are untouched, as specified.
- Web rules: no `innerHTML` or `{@html}` in production code (the only `outerHTML` is in a test failure message, `OverviewView.test.ts:1072`); no `waitForTimeout` or `setTimeout` in the touched specs; ES modules; both standing skills named in the report.
- Weakened: the column-alignment e2e is replaced as the spec decided; `control.spec.js` dropped two `toBeFocused()` "focus returns to its opener" assertions (pause and chat dialogs) with no replacement (L3-3). About 14 unit tests and four e2e added.
- The squash body ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (plus the author, from GitHub); no generator footer; the CodeRabbit release-notes block sits in the commit message (nit).

### Layer 3 — Correct
- L3-1 (MAJOR, borderline; re-read): `rowMenuItems` (`OverviewView.svelte:523-528`) filters the epic acts `next`, `auto` and `common_files` out as "parameterised" (the code comment says they "stay on the epic's own bar"). The old overview panel offered them (`next` was its primary act). The acts still exist on the epic page, so nothing is lost, but the overview no longer starts an epic's next plan, and the spec's hypothesis "the menu can run every act" is refuted for three acts while the report says "confirmed". Fix: resolve the labels with the neutral forms (`control.epic.next_any`, `auto_on`/`auto_off`, `overlap_change`, which exist in `control.en.properties:190,202-205`), or record the design decision that they live on the epic page.
- L3-2 (minor): row menu entries never carry server availability (`actsFor` is called without the offered list); a refused act shows as `control-failure` text in the headless panel, detached from the row; the old bar showed disabled entries with reasons.
- L3-3 (minor): the dialog opener and the focus return are untested and probably degraded (the opener is now a closed menu item).
- L3-4 (minor): the headless `WorkControlPanel` renders `<section aria-label="control.actions.title …{subjectId}">` (`:915`) once an act ran: an empty landmark named "Actions" with a raw id; `control.actions.open(.title)` are dead keys.
- L3-5 (minor): a double load per act (`load()` then `runAct` loads again when `actions` is null); a failed background detail read still sets `detail=null` and replaces the rows with the error (`loadProjectDetail` `:444-448`).
- L3-6 (minor): a pinned project's detail goes stale after the pin and its row menus stay live; `loadProjects` (`:407-412`) falls back to `projects[0]` on the first load for an unknown selection. Accepted by the spec's note.
- L3-7 (nit): the row wrappers are still `div role="presentation" onclick` behind `svelte-ignore a11y_*` (`:1302-1308`, `:1427-1431`), an interceptor over a real anchor so a plain click routes in-app; the spec said the `div` handlers go. Name it as a decision.
- Acts the old panel offered: `decision` was already excluded (`handledActIds`), no regression; `resolve_hold` is a table act and stays; the headless panel hides the "open hold" button.

### Conformance to the Project's Own Rules
- `guard: none` on this harness; skills claimed by artefact only.
- Shell reads (`sed`, `grep`, `wc`, `head`, `tail`, `lsof`) instead of the file tools, self-reported (rule breaks; no verdict affected).
- The landing-time `resolve` failed `build_command_unresolvable` after `main` advanced (framework issue, the stamp is the setup-time one, `plugin_version: unknown`).

## Declaration Currency

- PLAN-207 (`:163`) says OverviewView keeps "its `role="tablist"` project list": the tablist is gone (reword to "done by PLAN-216"); its `openGitSource` anchor `:1021-1023` is now `:1255`; its Dialog conversion must keep the `hideBar` mode of `WorkControlPanel` (now the Overview's only use of it; PLAN-216 touched `control.spec.js` and `workspace.spec.js`).
- PLAN-192 (`:15`): `OverviewView.svelte:1035` is now `:1263`, headless; `workspace.spec.js:114-128` and the panel's `load()` and `runAct` changed.
- PLAN-211 (`OverviewView:1905`) is now `:1848`; PLAN-226 (`:1428`) and PLAN-72's OverviewView counts drifted (the file is 1876 lines); PLAN-72's note that PLAN-216 needs a note is open.
- No other staged spec asserts the "Actions" panel or `.work-card__open`.

## Metrics and Anomalies

- `deliverables_done=2` of 4 as graded by the lane (see the table); `total_tokens` `unknown`; `sonar_open_new_issues=0`.
- CodeRabbit reviewed `229ed57d` and `fc290090` (six findings, all fixed and resolved); Sourcery refused on budget, then approved `7163a7cc`. Final head `ec2b07cc` merged as `8fdf5ca5`. Playwright 295 passed, theme-readability 192 passed (green for this PR).

## Routing and Merge Behavior

Merged through the queue as #695 at `8fdf5ca5`; `main` advanced twice during the run and each move was merged before enqueue.

## Reconciliation Actions

- [x] queue `PLAN-216` → shipped, row stamped (`pr` 695, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 to L3-7 and the grade correction
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): a small plan of about 5 files: the three epic acts in the row menu (or the recorded decision that they live on the epic page); the offered list for `actsFor` so unavailable acts show disabled with a reason; the focus-return e2e for dialogs launched from a row menu; the headless landmark and the dead `control.actions.open*` keys; a browser re-run of the D4 check at the merged head.

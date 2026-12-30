# Landing Analysis: PLAN-5 — web-list-separation (every list type of the web app separates its elements)

epic: ui-improvements-2
workstream: WS-03
pr: #866

> Landing record of the runbook-lane run `rb-5-web-list-separation` (message `rb-5-web-list-separation-001.md`, created
> 2026-12-15T23:24:53Z). PR #866 merged as `ba6e3cd47906506fbfa6c255607e4c89b7d4d082` (60 files: 57 outside `doc/`).
> Corroborated against git (`main` carries `ba6e3cd4`) and the `ci` abstraction (`pr queue-state`: `merged`, same sha).
> Harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2266` (lane `0.1.2266`, verdict `match`). `steps`
> parsed by last-colon split: all `done`, self-review `clear`.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 Inventory of every list type, and the Audit Notary reference | shipped-as-specified, with a false closing claim (see L2-1) | `doc/claude_review/ux/list-separation-inventory.adoc`: 69 surfaces, 7 list families, rows 1-52 for the 52 files of the grep, rows 53-69 for the walk (leaf read); the Audit Notary page was unreachable and the lane said so, as the spec allows |
| D2 One separation rule in the design | shipped-as-specified | `doc/design/web-app/components.adoc` § Lists and rows (3 doc files in the diff); structural separation only, no new colour or token (`tokens.css` untouched, leaf read) |
| D3 The shared pieces carry the rule | shipped-as-specified | separator rules in `RowLink.svelte:80` (re-read), `DataTable.svelte:184` (re-read) and the other pieces; tests read the stylesheet with `ruleOf` / `stylesheetOf`, so the six piece tests fail without their separator (leaf) |
| D4 The views that draw their own list use the pieces | shipped-modified | the closed view list was applied, but the inventory's own rows record eight lists as "left unchanged" (rows 7, 9, 12, 17, 19, 20, 28, 44, re-read at `inventory.adoc:87-124`) while the landing says nothing is left for a second plan |
| D5 Browser check | shipped, evidence is the lane's narrative only | 14 routes at three widths, en/de, both themes, 0 horizontal overflow; screenshots are local and were not opened here (not shown by reading) |

Landing facts: `deliverables_done=5` of 5, `cleanup_owed=false`, `unresolved_review_threads=0`,
`review_body_findings_total=0`, `sonar_open_new_issues=0`. The completeness check read `complete: false`: `total_tokens` and
`plugin_version` carry `unknown` (unobserved, not zero).

## Three-Layer Analysis

One read-only `execution-context-level-3` leaf read the merge (reading only, no build, no test run, no write). The
orchestrator re-read the points marked "re-read" at `ba6e3cd4`; every other point is an unverified lead of the leaf.

- **Dispatch:** one read-only leaf per landing — reason: a 60-file merge across components, views, onboarding screens, tests and three design documents is the depth the dispatch rule exists for.
- **Verdict:** layer 1 findings (two minor); layer 2 findings (**one major**, four minor, two info), two `not shown by reading`; layer 3 findings (three minor, one info), two `not shown by reading`. No blocker.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | VA-53 holds at `main`: `--color-border` is named as dividers and frames with no contrast, 3:1 is set for `--control-border` only; the `ReportsView` `.items-list` premise matches the pre-image | checked | confirms | `doc/design/web-app/theme-readability.adoc:42,:72` |
| L1-2 | Expected Surface names `Chat.svelte` as the chat transcript; the transcript is `ChatTranscript.svelte` and `ChatTurn.svelte` and `Chat.svelte` is untouched | checked | refutes | the diff; the landing narrative names the right pair |
| L1-3 | The Objective says every list type, but the closed D4 view list leaves a failing list outside it with no deliverable and no named remainder path (the stop-rule and `PLAN-5b` cover only unfinished D4 views) | checked | refutes | spec Objective and D4; the consequence is L2-1 |

The spec's combined claim on the Provenance hypothesis (VA-52 and VA-53) stays `unverifiable`: the reading confirms VA-53 only,
and VA-52 is a visual claim the leaf did not re-observe, so no `corpus set-verdict` is persisted from this reading (a
half-covered claim is not settled by half a confirmation).

**Layer 1 verdict:** findings — 2 minor (spec scope).

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `inventory.adoc` | n/a (document) | claim "no second plan needed" is false (L2-1, re-read) | checked |
| D2 | `components.adoc` § Lists and rows | `theme-readability` run (narrative) | the grouped-list rule requires a group head closing with a 1 px rule; `ReportsView` `.project-header` and `.epic-header` draw none (L2-2, re-read at `ReportsView.svelte:1624-1652`) | checked |
| D3 | `RowLink.svelte:80`, `DataTable.svelte:184`, `lists.css` | `RowLink.test.ts`, `RowMenu.test.ts`, `SourceList.test.ts`, `WorkListColumn.test.ts`, `KeyValueList.test.ts`, `lists.test.ts` use exact-selector `ruleOf` (throws when the rule is gone); `Card.test.ts` and `DataTable.test.ts` passed before the change | `.card-list` (`lists.css:28`, re-read) is untested and near a no-op; five choice views the inventory calls "left unchanged" gained the class (L2-3) | checked |
| D4 | 14+ views (`listSeparation.test.ts`, 62 cases) | `bodyOf` joins every rule whose selector merely contains the string, so a sibling rule can satisfy `toContain` (L2-4); no test shows the rule survives hover or selected | "59 files" in the narrative against 60 in the diff (57 outside `doc/`) | checked |
| D5 | n/a (browser run) | n/a | every browser and run claim, and the Playwright and theme runs, are cited at `9a457a8b`; `c2cfe677` and the merge head `68922002` changed `ChatTurn`, `WorkListColumn`, `OverviewView` and `RowLink` CSS afterwards and no e2e or browser run on the final head is named (CI only) | not_shown_by_reading |

| Finding | Severity | Statement |
|---------|----------|-----------|
| **L2-1** | **major** | The landing reports `## Left for a second plan: none` and "no `PLAN-5b` remainder", yet the inventory records `EpicIntentPanel` (`:87`, "rule ready for a follow-up"), `LocalChangesDiffPreview` (`:89`), `WorkControlPanel` archive checks (`:92`), `PlanIntentPanel` (`:97`), `PlanChanges` (`:99`), `ConfinedFilePicker` (`:100`), `BuilderCheckList` (`:108`) and `RecipeReadyView` (`:124`) as gap-only or tint-only lists "left unchanged"; `components.adoc` (about `:517`) says a view never hand-draws a gap-only list. The remainder is neither fixed nor filed (inventory lines re-read at `ba6e3cd4`). |
| L2-2 | minor | Group heads of `ReportsView` and `EpicView` (`.workstream__title`, `:1504`) draw no closing rule and `EpicView`'s row rule moved from `border-top` to `border-block-end` (`:1549`), so the first row has no rule above it; `listSeparation.test.ts` asserts heads only for `DecisionView`, `DecompositionReviewView` and `EpicDecompositionView` |
| L2-3 | info | five choice and adopt views "left unchanged" gained `card-list` |
| L2-4 | minor | `listSeparation.test.ts` helper `bodyOf` (`:19-21`) matches by substring and the last test (`:109-125`) checks source text for `list-row`, which `list-rows` already implies and comments count; the tests still fail when a named rule is removed outright |
| L2-5 | minor | browser and run evidence is cited at `9a457a8b`, not at the merge head (not shown by reading) |
| L2-6 | info | the 390 px nested-indent claim holds in CSS (`ReportsView.svelte:1660`, `:1783-1785`); the 640 px media rule is now redundant; no Playwright geometry assertion (the spec requires one only for a major geometry finding) |

**Layer 2 verdict:** findings — 1 major, 4 minor, 2 info; 2 not shown by reading.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `RowLink.svelte:80` (re-read), `OverviewView.svelte:1282`, `DataTable.svelte:184` (re-read), `OverviewView.svelte:1581,:1871` | a `RowLink` inside a `DataTable` cell, and the epic-card `RowLink` before `.nested-plans` | the global `border-block-end` on every `RowLink` doubles the rule where a wrapper already draws one (the cell draws it too); `border-radius: var(--radius-sm)` stays on a bottom-bordered row, so the underline ends are rounded | minor |
| L3-2 | `NodeNarrative.svelte:345,:363-366`, `PlanView.svelte:3033-3035`, `CommandPalette.svelte:599-614`, `SystemView.svelte:1525-1528` | hover or selected state of a row | inline padding was dropped (`padding-block` only) while the hover or selected ground stays, so the tint touches the text edge | minor |
| L3-3 | `screens.css:200` (re-read), `lists.css:8` (re-read), `AutoResultScreen.svelte:123` | the onboarding result page at desktop width | `.result-list { display: none }` and the global `.list-rows { display: flex }` tie at specificity 0,1,0; the winner is source order only. `+layout.svelte:3` imports `tokens.css` and `base.css`, and route CSS probably loads later, so `display: none` probably wins; if it does not, the phone list and the table both show on desktop. The `.steps-overview` padding ties the same way | minor, not shown by reading |
| L3-4 | `lists.css:18`, `lists.test.ts:16-20` | any row | `.list-row:last-child` repeats the `.list-row` rule exactly and a test pins the redundant copy | info |
| L3-5 | `ChatTurn.svelte:306,:329-337` | a role turn or a notice turn | `list-row` (`padding-block: space-2`) plus the role's own `padding: space-2 0` doubles the vertical padding; a notice turn's shorthand overrides the row rhythm; whether it reads as one fixed rhythm needs a browser | info, not shown by reading |

**Layer 3 not shown by reading:** L3-3 (cascade order of the route CSS against `lists.css`) and L3-5 (the visual rhythm of chat turns).

**Layer 3 verdict:** findings — 2 minor, 2 info, 1 minor and 1 info not shown by reading. No blocker or major.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md § Web Standards | no `innerHTML` / `{@html}` | conforms | no added line matches `@html`, `innerHTML` or `NOSONAR` (leaf) |
| CLAUDE.md § Web Standards | no arbitrary timer wait in a test | conforms | the new tests use no timers; `WorkListColumn.test.ts` uses a condition `waitFor` |
| CLAUDE.md § Dependencies | no new dependency or plugin | conforms | no `pom.xml` or `package.json` in the diff |
| Spec Standing | no new colour or token, `--color-border` unchanged | conforms | `lists.css` and the component diffs use existing border and spacing tokens only |
| Spec Standing | geometry by markup and `stylesheetOf`, computed style only in Playwright | conforms | no computed-style assertion in jsdom |
| Spec Standing | svelte-core-bestpractices and modern-web-guidance loaded before the first `.svelte` or CSS change | deviates | the lane's own §2 and §7 admit both were loaded after the edits |
| Spec Standing | stop-rule: apply D3 and D4, record the rest under "Left for a second plan" | deviates | "none" recorded at 57 non-doc files while the inventory names eight failing lists (L2-1) |
| Spec D2 / `components.adoc` | a grouped list's head closes with a 1 px rule | deviates | `ReportsView` and `EpicView` heads (L2-2) |
| CLAUDE.md § Git Workflow | commit ends with `Co-Authored-By: plan-marshall` | conforms | the merge message carries the trailer and no generator footer |
| Spec Standing | zero Sonar findings stated | not_shown_by_reading | narrative fact (see Routing) |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-2 `Chat.svelte` named instead of `ChatTranscript`/`ChatTurn` | minor | spec Expected Surface |
| L1-3 Objective wider than D4's closed list | minor | spec Objective, D4 |
| L2-2 group heads draw no closing rule | minor | `pm-web-app/src/lib/views/ReportsView.svelte:1624` |
| L2-4 `bodyOf` substring match | minor | `pm-web-app/src/lib/views/listSeparation.test.ts:19` |
| L2-5 evidence cited at `9a457a8b` | minor | landing narrative |
| L3-1 doubled rule around `RowLink` in a cell and before nested plans | minor | `pm-web-app/src/lib/components/RowLink.svelte:80` |
| L3-2 hover and selected tint touches the text edge | minor | `pm-web-app/src/lib/components/NodeNarrative.svelte:345` |
| L3-3 `.result-list` ties with `.list-rows` | minor | `pm-web-app/src/lib/views/onboarding/screens.css:200` |
| L2-3, L2-6, L3-4, L3-5 | info | `lists.css:27`, `ReportsView.svelte:1783`, `lists.css:18`, `ChatTurn.svelte:306` |

The visual minors (L2-2, L3-1, L3-2, L3-5) sit in the views that PLAN-9 (plan and report list widths) and PLAN-10 (row
anatomy and composition) rebuild next; those plans re-read the rule before their first deliverable. The orchestrator did not
append them: minors stay in the record under the `default` profile.

## Metrics and Anomalies

- Tokens: `unknown` (harness measured none).
- Duration: not recorded in the message.
- Anomalies: CodeRabbit refused on quota at 20:29Z and the lane waited 90 minutes (until 21:59Z) before re-triggering; first CI on the merge head failed in the untouched `pm-operator` test `StartScriptTest.backgroundRunWritesPidFile` and was rerun green; one local `module-tests` run failed in `ConsoleDialogueTranscriptTest` (environment-dependent blank line), rerun green; two routed `verify` runs hit the explicit 635 s bound and continued with the split form. Rule deviations the lane itself reported: one shell `grep -rlE` at the start of D1, and the late load of the two web skills. The Audit Notary reference page and the PLAN-1 seed files were unreachable.

## Routing and Merge Behavior

- Review: CodeRabbit reviewed `9a457a8b` (14 inline findings and one outside-diff finding, all fixed in `c2cfe677`, 14 of 14 threads replied and resolved); Sourcery refused on quota (optional). Re-read at 2026-12-16 with `runbook_lane review-gate --pr-number 866`: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true` — identical to the landing's numbers, no difference to classify; `review_body_findings_handled` **not re-verified** (the progress file is gone with the worktree).
- CI/merge: merged through the merge queue; worktree and branch removed, `cleanup_owed=false`.
- Sonar: landing claims `sonar_open_new_issues=0`, gate `ok`. The orchestrator's `read_open_issues` for PR 866 returned `count_status: undecidable` (`head_revision_unavailable`, post-merge); **not re-verified**, not recorded as a difference.
- Collisions with the other two lanes: PLAN-5 and PLAN-16 declared two shared code files (`EpicView.svelte`, `OverviewView.svelte`); PLAN-16 merged first and PLAN-5 merged `main` before its last head ("`epic-view` merge brought no list change"); no conflict or re-verify signal is reported, so the declared surfaces were right and no spec is corrected.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-5 --status shipped`
- [x] row `pr` stamped — `#866`
- [x] row `landing` stamped — `landings/PLAN-5.md`
- [x] row `plan_marshall_plan_id` stamped — `web-list-separation` (the sender's `{plan}`)
- [x] epic.md narrative reconciled against the queue rows (Queue annotations: PLAN-6, 8, 9, 10 now unblocked on PLAN-5)
- [x] defect opened: H1, the remainder of the list separation (the major L2-1)
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated and committed with the row change

## Follow-Ups

Routing applied under the epic's `default` plan profile (Handling leftovers) and the operator's leftover rule of 2026-12-13
(a major goes into a staged plan that works on a similar location, up to 8 deliverables, else into the one shared leftover plan):

- **L2-1 (major) — no fitting staged plan.** `corpus surfaces` shows no staged spec declaring `EpicIntentPanel`, `PlanIntentPanel`, `PlanChanges`, `ConfinedFilePicker`, `BuilderCheckList` or `RecipeReadyView`; `LocalChangesDiffPreview` is declared by PLAN-11 (colour and German, a different concern) and `WorkControlPanel` by PLAN-3 (parked) and, until now, PLAN-16. The epic's one leftover plan, PLAN-7, is staged at 6 deliverables with slots 7 and 8 already claimed, so it cannot take a plan-sized remainder. Recorded as Open Defect **H1** in `epic.md` (form three of the profile); staging a remainder plan (the spec's own `PLAN-5b` path) needs the operator's word and is put to them in this turn's report.
- The false closing claim ("nothing left for a second plan") is part of H1; the lane's report is corrected here, not in the landing message.
- Visual minors stay here; PLAN-9 and PLAN-10 touch the same views.

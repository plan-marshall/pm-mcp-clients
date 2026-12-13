# Landing Analysis: PLAN-1 — The visual assessment of the whole web app, and the plans that follow from it

epic: ui-improvements-2
workstream: WS-03
pr: #829 (merge commit `7741bacd7375c42792f591849aa0317d5eb0d5ca`, merged 2026-12-13 16:25:20Z)

> Landing record for one shipped plan. Claude-Code-only plan: no plan directory, no runbook lane, no landing message. The evidence set is the pull
> request, the merge commit, the document it added, the untracked screenshot folder (now `.plan/temp/1_review/` of the main checkout) and the ten inbox messages the session filed
> (drained on 2026-12-13 into PLAN-2, PLAN-5 and PLAN-7 to PLAN-11, see `epic.md` § Decisions). Claims were corroborated against git and the CI
> abstraction; the pull request body is the session's own report and is data, not fact.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. App running, walk planned | shipped-as-specified | walk list of 46 rows with the scenario per row (document lines 34 onward); `dev-components` is "not judged" and `st-designer-invalid` "the invalid unit was not reached", both named with a reason |
| 2. General walk (3 widths, en/de, light/dark) | shipped-modified | 46 rows x 12 captures = 552 matrix shots, plus 48 badge, 3 reference, 7 keyboard = 610; the folder holds 600 png and 10 jpg = 610 (counted by the orchestrator). Not every row carries a verdict `ok` or a finding (see layer 2) |
| 3. The three named questions | shipped-as-specified | sections end in one verdict each: (a) "the plan covers it" (line 655), (b) and (c) "the plan leaves a gap" (lines 704, 736) |
| 4. The assessment document | shipped-as-specified | 56 findings VA-01..VA-56, 7 cells each, contiguous and unique; severities 0/18/33/5 equal the summary; per-view totals partition 1..56 |
| 5. Findings go to the orchestrator | shipped-as-specified | 10 messages `claude-ui-visual-assessment-001..010`, all `kind: finding`, all valid, drained 2026-12-13; the document's finding-to-cluster map covers all 56 ids once and equals the message table |
| 6. The pull request | shipped-as-specified | two files only (`README.adoc` +4, the document +817), no `pm-web-app`, `pm-api` or `pm-web-e2e` file; body names the counts and the messages; the commit trailer is present |

## Three-Layer Analysis

The landing was read on three layers by one read-only leaf (`execution-context-level-3`, `orchestrator.analyze`), because reading a merged document against the code it describes is the depth the dispatch rule exists for. By reading, no build, no test run, no write. The orchestrator re-read the points below at their lines (CommandPalette `:350-352` and `:322-326`, FilterInput `:66-70`, EpicView `:1277-1281`, ProjectExplorerView `:954-958`, OverviewView `:1478-1481`, theme-readability `:40-44`, chain.ts `:193-197`, InboxView `:220-224`, EpicDecompositionView `:68-74`, TopBar `:160-164`); every other `checked` point is recorded as the leaf's, not re-read.

- **Dispatch:** one read-only leaf per landing — reason: the landing is a document of 56 claims about the code, and verifying the major ones means reading about twenty views.
- **Verdict:** layer 1 findings (2 minor/info); layer 2 findings (6 minor); layer 3 findings (1 false proposed fix, 3 points not settled by reading).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 | The spec and the narrative count 46 "routes", but the document counts 46 walk-list rows (route x scenario: `/` appears in three rows, `/system` and `/designer` in three each) | checked | refutes | document line 34 onward |
| L1-2 | D2's Done-when is checkable for the counts, not for coverage: one row verdict stands for 12 captures | checked | confirms | spec D2 |
| L1-3 | The premises hold on main `5d707d53`: the badge is rendered between the search button and the machine chip; PLAN-2, PLAN-4 and PLAN-5 had not landed; the only web-app source change since `1d1e0295` is #827 (head-count derivation), which touches no layout a finding describes | checked | confirms | `TopBar.svelte:162`, `git log 1d1e0295..HEAD -- pm-web-app/src` |

**Layer 1 verdict:** findings — 2 (both minor or info; no premise is wrong)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D2 | document walk list | none (document) | the narrative's split "33 showroom, 13 state rows" is not recoverable: 34 rows lack the `st-` prefix, 12 have it | checked, refutes |
| D2 | document walk list | none | no row carries the word `ok`; `dev-components` and `st-designer-invalid` carry neither a verdict nor a finding; rows `inbox`, `settings-consents`, `st-overview-empty`, `st-inbox-empty`, `st-reports-empty` say "calm", `st-entry` and `settings-machine` say "as" another row | checked, refutes |
| D2 | walk list | none | twelve findings are named in no walk-list row (VA-02, 03, 04, 06, 36, 47, 48 to 53) | checked, refutes |
| D4 | findings table | none | VA-50 and VA-51 name no screenshot file, against the standing constraint | checked, refutes |
| D4 | findings table | none | the design is cited with file and line but not quoted in VA-09, 15, 17, 25, 51, 54, 55 | checked, refutes |
| D3 | audit notary section | none | the narrative counts 3 reference screenshots, the document names two files | checked, refutes |

The mechanical checks that hold: 56 ids contiguous and unique; severity and per-view totals equal; the cluster map covers every id once and equals the message table; all 24 design `file:line` citations resolve at `1d1e0295` and on main and every quoted wording is verbatim; every path in a "files it would touch" cell exists except `shortcuts.ts` (VA-51), which is marked new in PLAN-2; all seven tables are well-formed and the ten anchors unique; the diff touches exactly the two named files.

**Layer 2 verdict:** findings — 6 (all minor; the document is complete as to its findings, incomplete as to the walk list's own bookkeeping)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `visual-assessment-2026-12.adoc` row VA-24 (about line 321) | VA-24's proposed fix reads "Pass `fixed` to `StatusLabel` in these lists" | **A false claim.** The three named lists already pass `fixed` at `1d1e0295` and at HEAD (`EpicView.svelte:1279`, `ProjectExplorerView.svelte:956`, `OverviewView.svelte:1478-1480`, re-read by the orchestrator), so the fix changes nothing and a plan that follows it carries a test that passes today. The cause of the unaligned dots is not shown by reading; the rows that do NOT pass `fixed` are the project panel's plan rows, the ended rows and the landing rows | minor (the finding) / false claim (its fix) |
| L3-2 | `CommandPalette.svelte:324` and `navigation.adoc:261` | VA-49 cites "The focus never falls to the page" | the design line concerns a column sliding out or the chat taking space, not a palette result: the finding is sound by plain reading and its design basis is stretched | minor |
| L3-3 | `visual-assessment-2026-12.adoc:726` against VA-51 | the keyboard table says `j`, `]` on a list do "Nothing" while VA-51 says `TriagePage` binds `]` | the walk visited Decisions, whose handler acts on `]` when focus is inside the template, so the row is not fully consistent with the finding | minor |

Confirmed by reading (re-read by the orchestrator where listed above): VA-48 (`/` taken in the capture phase, the filter's bubble-phase handler never fires), VA-49 mechanism, VA-50 (no skip link anywhere), VA-51 (`[`, `]`, `Ctrl+Left/Right` only in `TriagePage.svelte:490-491`, no `j`/`k`), VA-07 (the empty decomposition draws nothing), VA-11 first half, VA-26, VA-44, VA-01 (structure), VA-03, 04, 06, 09, 39, 45, 46, 47 (wording), and VA-53 / question (b): `theme-readability.adoc` names `--color-border` only as "Dividers and card frames" (`:42`) and states 3:1 for `--control-border` alone; the stated ratios recompute to 1.20 and 1.29 (light), 1.45 and 1.33 (dark), 1.38 (the reference rule).

**Layer 3 not shown by reading:** VA-08 (what the object column draws for a decision id the list never held: `DecisionView.svelte:575` closes only for an id it has seen); the second half of VA-11 (a primary "Start the plan" while setup is open: `OverviewView.svelte:1394`); the pixel-only majors VA-13 to VA-18, VA-20, VA-25, VA-29 (layout and wrapping, which a screenshot shows and the code does not settle, except that `StepBar` and the onboarding step line use `overflow-x: auto` and the onboarding has ten steps, agreeing with VA-29); the run's own measurements (axe 0 violations in 368 shots, no sideways scroll, 118 lists per theme); the PLAN-5 half of VA-52 and VA-53, the PLAN-2, PLAN-4 and PLAN-5 specs and the epic register, which the leaf did not read.

**Layer 3 verdict:** findings — 3 (one false proposed fix, two minor); not shown by reading — 4

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `CLAUDE.md` § Git Workflow | commits end with the plan-marshall trailer | conforms | merge commit message |
| spec Standing Constraints | looking, not fixing: no `pm-web-app`, `pm-api` or `pm-web-e2e` file changed | conforms | `git show --stat 7741bacd`: two files |
| `CLAUDE.md` § Web Standards | no `{@html}`, `innerHTML` or timer wait proposed | conforms | no proposed fix names one |
| spec Standing Constraints | every finding names a screenshot file | deviates | VA-50, VA-51 |
| spec Standing Constraints | a design claim is quoted with its file and line | deviates | VA-09, 15, 17, 25, 51, 54, 55 |
| `pm-documents:ref-asciidoc` | English prose, well-formed tables and anchors | conforms | seven tables consistent, ten unique anchors; the four header-attribute misses are shared by the folder and named in the document; the checker run itself is not shown by reading |

## Minors kept here (no deliverable)

Per the standing rule for leftovers (`epic.md` § Decisions, 2026-12-13): minors and infos stay in this record. None of them has a plan; the document is a December 2026 review and is not edited in place by a plan.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 "46 routes" is 46 rows | minor | `visual-assessment-2026-12.adoc` walk list |
| L2 walk-list bookkeeping: no row says `ok`; two rows with neither verdict nor finding; 33/13 split not recoverable; 12 findings named in no row; 3rd reference screenshot untraceable | minor | `visual-assessment-2026-12.adoc:34`, `:667` |
| L2 VA-50 and VA-51 name no screenshot; seven design claims not quoted | minor | `visual-assessment-2026-12.adoc:570` |
| L3-2 VA-49's design basis is stretched | minor | `navigation.adoc:261` |
| L3-3 keyboard-table row against VA-51 | minor | `visual-assessment-2026-12.adoc:726` |
| the document says the run was made at `1d1e0295`, "the base of the epic", and does not mention #827, which merged before it; no finding is affected | info | `visual-assessment-2026-12.adoc:17` |
| the design file `shared/texts-and-languages.adoc` is cited relative to `doc/design/`, the others relative to `doc/design/web-app/` | info | document |

## Metrics and Anomalies

- Tokens: `unknown` (a direct Claude Code session; the harness measured none and none is guessed)
- Duration: not recorded (a direct session; none was measured)
- Anomalies: none in the run. Housekeeping, done 2026-12-13 on the operator's word: the 610 screenshots and the session's scripts and measurements (636 files, 89 MB, untracked) were moved from the session worktree's `.plan/temp/ui-visual-assessment/` to `.plan/temp/1_review/` of the main checkout (local, git-ignored); the document's evidence sentence is adapted in a pull request, and the session worktree and its branch are removed. The recorded capture pids (21960, 1226) are not alive and ports 21930 and 21931 are free: nothing is left running.

## Routing and Merge Behavior

- Review: CodeRabbit generated its release notes; the review-gate numbers were not re-read for this landing (a documentation-only pull request; the pull request body says "Merge only on the operator's word", and the operator reported it landed).
- CI/merge: merged through the queue into `main` as `7741bacd`; the head branch `feature/1-ui-visual-assessment` is gone from the remote. The pull request body states `./mvnw verify -Ppre-commit` exit 0 and AsciiDoc validation with 0 warnings and 4 header-attribute errors shared by every document in the folder (register A, OD 38); not re-run here.
- Sonar: `sonar_open_new_issues=n/a` (no code), the project's stated answer for a document-only change.
- Surface collisions: none. The plan changed no source.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-1 --status shipped`
- [x] row `pr` stamped — `orchestrator queue --set-row PLAN-1 --field pr --value 829`
- [x] row `landing` stamped — `orchestrator queue --set-row PLAN-1 --field landing --value landings/PLAN-1.md`
- [x] row `plan_marshall_plan_id` — not stamped: a Claude-Code-only plan has none
- [x] epic.md narrative reconciled against the queue rows
- [x] the leftover rule applied (see Follow-Ups)
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated
- [x] the screenshots moved to `.plan/temp/1_review/`; the session worktree `.plan/local/worktrees/1-ui-visual-assessment` and its local branch removed on the operator's word (2026-12-13)

## Follow-Ups

Routing applied: the epic's plan profile is `default`; the standing rule for leftovers of 2026-12-13 (`epic.md` § Decisions) decides. Only a major, a false claim or a cannot-fail test becomes a deliverable; everything else stays in this record.

- **L3-1, the false fix of VA-24, and the cannot-fail test it would produce** → folded into the staged plan on the same location, **PLAN-10 Deliverable 1** (it owns CL-5, VA-24 to VA-28, and names these three views). The deliverable now states the fix is already in the code, asks the plan to find the cause by measuring the dots' left edge, and requires a test that fails before the fix; "tests assert `StatusLabel` `fixed`" is removed because it passes today. Expected surface: unchanged, the three views are already declared; PLAN-10 stays at 6 deliverables.
- **VA-08 and the second half of VA-11, not settled by reading** → recorded as HYPOTHESIS with verify-at-outline in **PLAN-8**'s Claim Labels (it owns CL-2, VA-07 to VA-12); the confirmed VA-07, VA-01 and first half of VA-11 are recorded there as OBSERVED. No new deliverable, no new surface.
- **VA-49's stretched design basis** → recorded in **PLAN-2**'s Claim Labels (it owns CL-9): Deliverable 1 states the rule for a palette navigation itself instead of citing `navigation.adoc:261` as already requiring it. The confirmed VA-48, 49, 50, 51 are recorded there as OBSERVED. No new surface.
- Layer-1 and layer-2 minors and infos: kept above, no plan.

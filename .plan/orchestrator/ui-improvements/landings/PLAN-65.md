# Landing Analysis: PLAN-65 — verify-web-work-views (shipped, 3 of 3, D3 not met as claimed)

epic: ui-improvements
workstream: WS-03
pr: #786 (merged 2026-12-09, merge commit `7abcfd25`)

> Landing record of the lane run `rb-65-verify-web-work-views` (message `rb-65-verify-web-work-views-007.md`, created
> 2026-12-09T12:11:25Z, amended once; six `finding` messages `-001` to `-006` preceded it). Documents only: the merge adds
> `doc/claude_review/verification-results/verify-web-work-views.adoc` (432 lines) and edits
> `doc/claude_review/use-cases/analysis.adoc`, both inside the declared surface. `self-review:clear` after two
> sub-agent rounds and one CodeRabbit round (three findings, all fixed or withdrawn by the reviewer); Sourcery approved.
> `cleanup_owed=true`: the lane worktree `.plan/local/worktrees/65-verify-web-work-views` was left (the sanctioned
> `git worktree remove` refused for ignored content); the operator chose "leave it and record `cleanup_owed`". It is
> the operator's to remove. The lane merged with the Sonar condition unreadable on the operator's recorded choice,
> twice (the second after `main` moved); I could not verify that choice from the ledger.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 run the checks | done, with a narrowing and two verdicts that misread the code | 18 rows (11 pass, 6 fail, 1 not verified), each with verdict and evidence; commit `b818009e`, date, machine, mock, app and browser once at document level (`verify-web-work-views.adoc:31-60`), residue as a section; 16 checks were walked en / light / 1440 only (stated, `:51-56`, `:418`), where the spec says a check is never narrowed and names both locales, both themes and 390 px |
| D2 record the result | done | the file exists and lists all 18 checks; matrix rows of `use-cases/analysis.adoc` moved (`:346-386`, totals 39 = 20+8+1+10 check out); `asciidoc validate`, `verify-links` and `doc-review` are cited but their outputs sit in gitignored `.plan/temp/` |
| D3 route what failed | **NOT met as claimed** | six messages exist for six `fail` rows only by count: `-004` and `-005` both file `UC-V-06` (the same title; `-004` amended, cites `plan-view.adoc:45`; `-005` still cites `:44`, names no owning plan), and **no message files `UC-V-08`**; `-006` (`CC-V-08`) says "see the `UC-V-08` finding", and the result document (`:401`) and the PR body list "`-005` = `UC-V-08`", which is false. Coverage is 5 of 6 checks |

Landing facts: `pr=#786`, `merge_state=merged`, `deliverables_done=3` of 3 (as the lane states it), `cleanup_owed=true`.
The completeness check read `complete: false` (`total_tokens` and `sonar_open_new_issues` `unknown`): unobserved by the
lane, owes no paste. The landing's own claim "six findings filed for six fail verdicts" is wrong (see D3).

Re-read of the review numbers (2026-12-09, `review-gate --pr-number 786`): `unresolved_review_threads=0`,
`review_body_findings_total=0`, `merge_allowed: true`, `all_handled`; all equal the landing's. Sonar was NOT re-read and
stays `unknown`: the Sonar MCP does not carry this project, the provider cannot decide a merged documentation-only PR
whose `sonar-build` was skipped. Nothing in the documents claims Sonar passed.

## Three-Layer Analysis

Dispatch: one read-only leaf (general-purpose) over `git show 7abcfd25`, the spec, the result document and the six
messages; the orchestrator re-read the load-bearing claims (the finding titles, the `UC-V-08` grep over the inbox, the
overview count code `OverviewView.svelte:1060-1074`). Reading only, no build, no test run.

### Layer 1 — Specified

All 18 checks carry a verdict. The `analysis.adoc` edit is inside the Expected Surface and justified for the passages it
names. Not honoured: the spec's no-narrowing rule (en / light / 1440 for 16 checks, stated); the emit refresh's note that
the `UX-V-12` browser-tab clause is runnable (the document never mentions a browser tab); the emit refresh's rule to record
what is there for the `UC-V-08` chat clause and `fail` on a contradiction (recorded `not verified`: "the mock has no ended
route", the code was readable).

### Layer 2 — Implemented (verdicts spot-checked against the code at HEAD, reading)

| Recorded verdict | Result | Evidence |
|------------------|--------|----------|
| `UX-V-04` fail (three views set their own width) | confirmed | `SettingsView.svelte:1739` `max-width: 64rem`, `CleanupView.svelte:704` `max-width: 1000px`, `ProjectExplorerView.svelte:1698` `max-inline-size: 1400px`; the helper test is `pm-web-app/src/lib/templates/pageWidth.test.ts` |
| `UX-V-06` fail (`project_not_found`) | confirmed | `ProjectExplorerView.svelte:1216-1218` a bare `<p data-testid="project-page-not-found">` with the key `project.page.not_found`; `ErrorState` only for load errors (`:1207`) |
| `UX-V-08` fail (digit keys) | confirmed as written | `DecisionView.svelte:1696` handles `Enter` only; no digit handler under `pm-web-app/src/lib`; the requirement is the review's own check text (`ux/verification.adoc:103`), no design text found |
| `UC-V-06` fail (six phases) | confirmed | `PhaseLabel.svelte:7-14` six keys; `plan-view.adoc:45` names seven incl. `sanity-check`; this is a third filing of PLAN-41's `CC-V-02` (Open Defect 19) |
| `UC-V-08` fail (the epic's counts disagree with its rows) | **contradicted in substance** | `OverviewView.svelte:1065-1074` computes "running" from the DRAWN plans (`getEpicPlans(...).length`) and "staged" from `staged_plans_count`, which by design has no rows; in the mock (`running-work.json:440-475`) `drop-legacy-api` carries no `epic_id`, so it falls under "without epic"; "five named plans against three drawn" counts staged plans as if they were rows. What stands is a mock-fixture oddity (`running_plans_count` 1 with two plans carrying the epic id), not an app defect |
| `CC-V-08` fail (numbers disagree) | partly confirmed | "frees 1.3 vs 1.9 GB" is a checked-items sum (`CleanupView.svelte:191-494`, `selectedFreedBytes`) against the summary's `freed_bytes` (`reports-and-system.json:678,:697`, both 1997956704): a selection against a total, not a disagreement; the 12-vs-3 plans point may be a gap (not read); the draining banner naming one of two blockers (mock declares two, `reports-and-system.json:2751-2765`) was not read in the view code |
| `UC-V-10`, `UX-V-01`, `UC-V-04` pass | confirmed | `ProjectOnboardingView.svelte:801-828`; rail keys `common.en.properties:288-290`; `system.en.properties:63,:93`, `PlanView.svelte:2283-2299` |

### Layer 3 — Correct

| ID | Severity | Where | Defect | Effect |
|----|----------|-------|--------|--------|
| L3-1 | **major** | D3, `:401`, the PR body, `-006` | the `UC-V-08` finding was never filed; `-005` duplicates `-004`; the document names `-005` as `UC-V-08` | one fail has no routing message and the document points at a message that is not there; the orchestrator would otherwise route a non-defect |
| L3-2 | **major** | `UC-V-08` fail and half of `CC-V-08` | the verdicts rest on a misreading of the count code and of the selection total | a non-defect routed to PLAN-52; `analysis.adoc:127,:220` keep `UC-PLN-4` `partial` partly on the false epic-counts claim |
| L3-3 | **major** | matrix rows `:346-386` | rows move to `conforms` on evidence the same record calls `fail` or contradicts: `UC-SYS-1` and `UC-V-04` pass on "counts it down: 1 left" while `:192-196` says the banner undercounts the two blockers; `UC-CTL-3` and `UC-PLN-5` move on `UC-V-08` (a `fail`); `UC-CTL-1` drops the old "confirm buttons unstyled" with no evidence | a reader trusts "conforms" for a view the same file calls broken |
| L3-4 | minor | the cited evidence | every screenshot, `doc-review-run.txt` and the build log sit under gitignored `.plan/temp/` and `.plan/local/`; only file:line anchors are checkable | a later reader of `main` cannot open them |
| L3-5 | minor | `:167-168`, `:335` | "an ended epic still docks the LIVE chat until PLAN-239 lands" is stale at merge (#782 is on `main`) | a reader assumes the defect persists |
| L3-6 | minor | the verified commit | `b818009e` predates #782; the merged head `a08a20a0` differs; stated | none |
| L3-7 | minor | the lead | no pass or not-verified tally; `UX-V-05` is easy to overlook | |
| L3-8 | minor | citations | the `de`-dark file is named `…-de-light-1440.png` (admitted, `:104`); `UX-V-01` cites `ux-v-01-inbox-de-dark-1440.png`, absent from the landing's list | |
| L3-9 | minor | `UC-V-08` screenshot-only clauses ("Intent filled", "findings opens on F-0004") | not checkable here | |
| L3-10 | minor | `UX-V-12` | the browser-tab clause the refresh called runnable is not mentioned | silent omission |

No skipped-e2e problem: the checks were walks plus unit tests (`pageWidth`, `byState`, `FixtureConsistencyTest`); the
`brand-s12` skip does not apply; `npm run test:theme` was not run (stated, `:419`).

## Routing

Held in the inbox, not routed: the four sound fails go with Open Defect 20: `UX-V-04` (PLAN-52 / the page-width
package), `UX-V-06` (the not-found states), `UX-V-08` (digit keys, no design text yet), `UC-V-06` (a duplicate of
Open Defect 19's `CC-V-02`, the seven-phase package). `UC-V-08` has no finding and its fail is contradicted; the
`CC-V-08` finding keeps one sound clause at most. A corrective edit of the result document and the matrix rows (L3-1
to L3-3, L3-5) is the follow-up candidate.

## Reconciliation actions

- PLAN-65 `running → shipped`; `pr`, `landing`, `plan_marshall_plan_id` stamped; the seven messages archived; the pair
  archived.
- Open Defect 20 in `epic.md` carries the fails and L3-1 to L3-10.
- `cleanup_owed`: the worktree `65-verify-web-work-views` stays; the operator removes it.
- The Sonar condition stays `unknown`; the watch on documentation-only plans holds.

## Follow-Ups

None staged (the operator words every staging). Candidates: a documents-correction plan for the result documents of
PLAN-41 and PLAN-65 (PLAN-41 L3-1 to L3-3 and L3-9; PLAN-65 L3-1 to L3-3 and L3-5), folded into PLAN-74 or standing
alone; the web residue plan (Open Defects 16, 18, 19, 20); the seven-phase package.

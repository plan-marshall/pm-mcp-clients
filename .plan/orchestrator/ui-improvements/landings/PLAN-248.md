# Landing Analysis: PLAN-248 — cli-grid-and-sonar-residue (shipped, 4 of 4)

epic: ui-improvements
workstream: WS-05
pr: #779 (merged 2026-12-09T05:23:19Z by the queue, merge commit `a1535b49`)

> Landing record of the 2026-12-08 lane run `rb-248-cli-grid-and-sonar-residue` (message
> `rb-248-cli-grid-and-sonar-residue-001.md`, created 2026-12-09T05:26:44Z). The merge queue dequeued the
> PR once (merge-group run `48188409019`, one JUnit error in `StartScriptTest.backgroundRunWritesPidFile`
> while the same head's builds were green); the operator chose to re-enqueue and the second run passed.
> The self-review ran three rounds and cleared.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 the two open `java:S4449` keys | done | `HarnessEnrolmentResource.java:177-181` refuses a missing member, `harnessEnrolmentRefusesAMissingMember` fails on a revert; `StartRegistry.java:391-398` closed at the call site, no `@Nullable` added (the spec's second option) |
| D2 tests that cannot fail, generator input | done | `RowLayoutRolesTest.assertPlainCell` compares the selected cell with a literal; the two 80-column assertions check width, state-word prefix, title prefix, ellipsis; `EndedWorkLevelTest:37` carries `@EnableGeneratorController`; mutation logs are the lane's, not re-run here |
| D3 stale wireframes | done, equality unverified | `15-overview.adoc:111-133` and `25-system.adoc:87-105` changed; the renders under `.plan/temp/terminal/248/` were not read |
| D4 explorer noun and report row | done, wording shifted | `ProjectsExplorerLevel.java:~334-348`, `ReportRoles`, `report.subject.*` outcome-only in both catalogues; `ProjectsExplorerLevelTest.needInWords` (en, de; 120, 100, 80) fails on the old code |

Landing facts: `pr=#779`, `merge_state=merged`, `deliverables_done=4` of 4, `self-review:clear`,
`cleanup_owed=false`. The completeness check read `complete: false` (`total_tokens`, `plugin_version`
`unknown`, unobserved by the lane).

Re-read of the review numbers (2026-12-09, `review-gate --pr-number 779`): `unresolved_review_threads=0`,
`review_body_findings_total=0`, `merge_allowed: true`, `all_handled`; Sonar was NOT independently re-read: the Sonar MCP does not carry the project (a bogus project key returns the same "No issues were found", corrected 2026-12-09), and the repository provider answers `undecidable` for a merged PR whose head branch is gone (`head_revision_unavailable`). The only witnesses are the lane's own `sonar_open_new_issues=0` and a green `SonarCloud Code Analysis` check on the PR; the other review numbers equal the landing's.

## Three-Layer Analysis

Dispatch: one read-only leaf (general-purpose, sonnet) over `git diff a1535b49^1 a1535b49` and the spec;
the orchestrator re-read the web notice (`ReportsView.svelte:550-551`) and the catalogue key
(`report.subject.epic_ended`, both languages). Reading only, no build, no test run, no write.

### Layer 1 — Specified

| Finding | Claim | Verdict | Evidence |
|---------|-------|---------|----------|
| L1-1 | the landing calls D4's noun placement a "deviation" | the spec delegates it ("decide where the noun goes, state it in the PR"): a decision, not a deviation | spec D4 |
| L1-2 | D4 "the outcome part takes the role" | contradicted by the code: the whole TITLE cell takes one role, so `ended: merged (#214)` is coloured whole; `RowLayoutRolesTest` asserts exactly that | `ReportsLevel.java:198` |
| L1-3 | D4 "the project row's need cell reads ..." | the explorer row has no need cell now; the need words sit in the facts cell | `ProjectsExplorerLevel.java:~334` |
| L1-4 | D3 "leave every other line unchanged" | `15-overview.adoc:53` and `:62` (the explorer sentences) changed, D4-driven; the spec never reconciles the two | diff |

### Layer 2 — Implemented

- **D1, `StartRegistry.java:391-398`:** no test fails on a revert of this hunk (`StartRecordsTest.recipeRefDefaultsAbsentMembers`
  tests only the `RecipeRef` constructor, `RecipeRef.java:51-52`); the landing admits the hunk is
  behaviour-preserving, so "each changed site has a test that fails when reverted" is not borne out here.
- **D3:** the new `17-projects.adoc` wireframe lost the Being added, Favourites and Recent groups while the
  text at about `:136-137` still describes them.
- Cosmetic: `EpicViewLevelTest:206` has a joined line.
- No file of the diff is unexplained.

### Layer 3 — Correct

No major defect. ASCII under `LANG=C`, generic exceptions, `CuiLogger`, `@NullMarked`, Mockito and
`Generators` use are clean.

| ID | Severity | Where | Defect | Effect |
|----|----------|-------|--------|--------|
| L3-1 | minor, web regression | `ReportsView.svelte:550-551` (re-read) | `noticeSubject = report.subject` and the catalogue's `report.subject.epic_ended` is now `ended: {end}`, so the live notice no longer names the plan; `noticeFrom = fromLabel(report)` may carry some of it (not checked) | out of the plan's scope by its own text; CodeRabbit did not consider the thread addressed |
| L3-2 | minor | `ProjectsExplorerLevel.java:~335` | below 100 columns the need lives in the facts cell and the facts are cut first (`RowLayout.plainRoom`) | a very long project id at 80 columns can cut the need words; the old `! N` need cell was never cut |
| L3-3 | minor | `ProjectsExplorerLevel.java:348` | `ATTENTION` colours the whole facts cell; the printed list paints only the need words | the landing's "same colour as the printed list" is loose |
| L3-4 | minor | `ReportRoles` | the role match is exact on the token, not a substring: a subject like `failed: timeout` with no `outcome` param gets no role; the role tests cover only mapped outcomes | a missing colour |
| L3-5 | minor | `HarnessEnrolmentResource` / `StartRegistry` | the refusal message lists all four member names, not the missing one; `StartRegistry` duplicates the `RecipeRef` defaulting | a vaguer message, duplication |

## Routing

PR #779 merged by the lane's own gates after one operator-chosen re-enqueue. The dequeue was one JUnit
error in `StartScriptTest.backgroundRunWritesPidFile` ("Failed to close extension context"), not reproduced
by the same head's builds: a flake candidate, recorded for the next cleanup.

## Reconciliation actions

- PLAN-248 `running → shipped`; `pr`, `landing`, `plan_marshall_plan_id` stamped; the pair archived after
  the message.
- Open Defect 17 in `epic.md` carries the residue.
- The base worktree `246-cli-column-grid-repair-base` is still owed removal (the lane says not this run's).

## Follow-ups

None staged (the operator words every staging). Residue for a CLI residue plan or for PLAN-63
(`verify-cli-presentation`, blocked by PLAN-24): the web notice (L3-1), the stale doc lines
(`shared/project-explorer.adoc:69-70`, `17-projects.adoc:359` and `:136-137`, `15-overview.adoc:152`,
the two `doc/claude_review/cli/resources/screens` snapshots), a test of the `StartRegistry` hunk, and the
width cut of the explorer facts.

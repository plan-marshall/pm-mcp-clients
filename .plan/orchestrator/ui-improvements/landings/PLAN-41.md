# Landing Analysis: PLAN-41 — verify-web-design-system (shipped, 3 of 3)

epic: ui-improvements
workstream: WS-02
pr: #784 (merged 2026-12-09, merge commit `09d0fa49`)

> Landing record of the lane run `rb-41-verify-web-design-system` (message
> `rb-41-verify-web-design-system-005.md`, created 2026-12-09T10:46:55Z; four `finding` messages `-001` to `-004`
> preceded it). Documents only: the merge adds `verify-web-design-system.adoc` and `verify-web-texts.adoc` under
> `doc/claude_review/verification-results/` (534 lines, 2 paths, exactly the declared surface). `self-review:clear`
> after one sub-agent round and two CodeRabbit rounds (5 findings fixed; the re-review reported no actionable
> comment). The lane merged with the Sonar condition unreadable, on an operator choice it records twice ("Merge on the
> recorded evidence", the second time after `origin/main` moved); I could not verify that choice from the ledger.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 run the checks | done, one verdict over-claimed | 13 rows (12 spec'd checks plus `VD-V-05b`) each with verdict, evidence, commit `b818009e`, date, environment, residue; the landing's own table lists 12 and says "12 checks" |
| D2 record the result | done | both documents exist; `docs review` 0 issues, `validate` 0 errors, `verify-links` 0 broken; both state that the two analysis documents carry no verdict matrix, so no row moved (honest) |
| D3 route what failed | done | the four `finding` messages equal the four `fail` rows one to one: `-001` `VD-V-05b`, `-002` `CC-V-02`, `-003` `CC-V-04`, `-004` `CC-V-01` |

Landing facts: `pr=#784`, `merge_state=merged`, `deliverables_done=3` of 3, `self-review:clear`,
`cleanup_owed=false`. The completeness check read `complete: false` (`total_tokens`, `plugin_version`,
`sonar_open_new_issues` all `unknown`): unobserved by the lane, owes no paste.

Re-read of the review numbers (2026-12-09, `review-gate --pr-number 784`): `unresolved_review_threads=0`,
`review_body_findings_total=0`, `merge_allowed: true`, `all_handled`; all equal the landing's. Sonar was NOT
re-read and stays `unknown`: the Sonar MCP does not carry this project, the provider cannot decide a merged PR whose
head branch is gone, and a documents-only PR skips `sonar-build` (watch: Sonar on documentation-only plans). Nothing
in the two documents claims Sonar passed.

## Three-Layer Analysis

Dispatch: one read-only leaf (general-purpose) over `git show 09d0fa49`, the spec and the two documents; the
orchestrator re-read the load-bearing major finding. Reading only, no build, no test run.

### Layer 1 — Specified

All twelve spec'd checks and `VD-V-05b` carry a verdict; the matrix-row skip is stated, not hidden. The landing
message's D1 table omits `VD-V-05b` (12 rows against 13).

### Layer 2 — Implemented (verdicts spot-checked against the code at HEAD, reading)

| Recorded verdict | Result | Evidence |
|------------------|--------|----------|
| `CC-V-02` fail (six phases, design names seven) | confirmed | `PhaseLabel.svelte:7-14` six keys; `common.en.properties:427-432` six words; `plan-view.adoc:45` and `texts-and-languages.adoc:150-162` name seven; the code comment at `PhaseLabel.svelte:16` still says "six phases" |
| `CC-V-04` fail (tab titles show ids) | confirmed | `routes.ts:280-288` passes `selectedPlanId` and `selectedEpicId` into `namedTitle` (`:213-220`); the design never says whether the tab shows id or title, the expectation is the check text only |
| `CC-V-01` fail (no CC-F-05 rule) | confirmed | `textGuard.js:36-43` six rules, none for broken or repeated strings |
| `VD-V-05b` fail (31 findings, 11 files) | confirmed | the baseline totals 31; `vocabulary-lint.mjs:624-700` lets the baseline only shrink |
| `VD-V-03` pass, `VD-V-05` not verified, `VD-V-02`, `CC-V-07` | confirmed | `app.html:17-38`, `chrome.spec.js:94-138`, `vocabulary.test.ts:77,199` (`PENDING_LIST = {VoiceInput}`), `theme-readability.spec.js:28-32,517,569-580` |
| `VD-V-04` mascot clause | **contradicted** | see L3-1 |
| `VD-V-02` "the focus clause is asserted nowhere" | partly contradicted | `tokens.test.ts:186-189` asserts `--color-brand` against the app, rail, surface and raised backgrounds at 4.5:1 in both themes, and `--focus-ring` is `--color-bg-surface` plus `--color-brand` (`tokens.css:128`); the clause was coverable by reading |

### Layer 3 — Correct

| ID | Severity | Where | Defect | Effect |
|----|----------|-------|--------|--------|
| L3-1 | **major** (a recorded pass with no run behind it) | `verify-web-design-system.adoc:156-158` (`VD-V-04`) | says the mascot surfaces are asserted by `brand-s12-screenshots.spec.js` and "both are green in the runs above"; that spec is `test.skip` unless `PM_E2E_BRAND_SHOTS=1` (`brand-s12-screenshots.spec.js:36-39`, re-read) and all 75 skipped tests of `e2e-chromium.log` are its tests | the "mascot only on calm surfaces" clause has only the `NavRail.test.ts:320-327` unit test and a reading (`WaitingMark` only in `ChatTurn.svelte:197`) behind it; the emoji and monogram clauses are properly evidenced |
| L3-2 | minor | `verify-web-design-system.adoc:19-24` | the lead counts both files' results ("Eight checks pass ... four fail") against a table of 6 pass, 1 not verified, 1 fail | a reader tallying the table sees a mismatch |
| L3-3 | minor | `VD-V-02` | rolled up as `pass` while one clause is `not verified`; `VD-V-05` is wholly `not verified` for one pending component | inconsistent rule application |
| L3-4 | minor | the cited evidence | most artifacts live in gitignored `.plan/temp/` (`.plan/temp/verify-41/*`, the logs, the validator outputs) | a later reader of `main` cannot open them |
| L3-5 | minor | `CC-V-02` | only the phase enum is examined, not "every enum value in the six scenarios" | the check's enum clause is partly evidenced |
| L3-6 | minor | the verified commit | `b818009e` predates #782 (`EpicView`, `ListenerOffView`, `WorkControlPanel`); the documents say so, counts unchanged | none |
| L3-7 | minor | `:252-254`, `:204-205` | "all three ran over this file and its sibling" followed by "1 file" | reads as contradictory |
| L3-8 | minor | `VD-V-01` | says "two decisions" where the README lists four plus the 2026-11-29 one | the note papers over it |
| L3-9 | minor | `visual-design/analysis.adoc:29-54` | its CC-F-06 row ("theme falls back to system on every full load") is now contradicted by the `VD-V-03` pass and stays stale (outside the Expected Surface) | a stale analysis row |

## Routing

The four failures are routed by the lane as inbox findings; none has an owner plan: `VD-V-05b` (the vocabulary lint:
PLAN-151, 170, 227 and the views that still draw raw elements), `CC-V-02` (the seven-phase package that waits for
the design session: `plan-view.adoc:45`, then a web `phase.name.sanity-check` key), `CC-V-04` (the shell title
package that owns `ROUTE_TITLES`), `CC-V-01` (a CC-F-05 rule in `textGuard.js`, or the check row dropping CC-F-05).
PLAN-65's findings `UC-V-06` and `CC-V-08` name the same seven-phase gap. They are in Open Defect 19.

## Reconciliation actions

- PLAN-41 `running → shipped`; `pr`, `landing`, `plan_marshall_plan_id` stamped; the four findings and the landing
  message archived; the pair archived.
- Open Defect 19 in `epic.md` carries the four failures and L3-1 to L3-9.
- The Sonar condition stays `unknown`; the watch on documentation-only plans holds.

## Follow-Ups

None staged (the operator words every staging). Candidates: a documents fix for L3-1 to L3-3 and L3-9 (a small
documentation plan or folded into PLAN-74), the four routed failures as a web residue plan together with Open
Defects 16 and 18, and the seven-phase package after the design session.

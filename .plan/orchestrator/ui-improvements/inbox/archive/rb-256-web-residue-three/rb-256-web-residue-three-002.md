envelope_version=1
sender_type=plan
sender_id=rb-256-web-residue-three
epic=ui-improvements
kind=finding
created=2026-12-10T22:05:35Z

# Finding: PLAN-256's post-merge residues (self-review round, after the merge)

epic: ui-improvements
from: rb-256-web-residue-three (self-review of the merged PR #816, merge commit `fd711a42`)
observed_at: 7db29c50da53feeed4ca9ef632a64397b7cb92cf

The lane's self-review round ran after the merge (a process miss of this run), so the items below
could not be fixed on the branch. Two of its claims are refuted by artifacts the reviewer could not
read; the rest are real and listed here for a follow-up plan.

## Real, worth a follow-up

1. **`showroom.spec.js` now asserts less than the case needs** (`pm-web-e2e/tests/showroom.spec.js:96-102`).
   The old assertion pinned the proposal body's own hook (`chat-proposal-after`) to contain
   `fsynced`; the repaired case asserts the whole `chat` region contains it. The side column's
   proposal card carries its own hooks (`ProposalCard.svelte`, `data-testid="proposal-card"` /
   `proposal-diff`), so a precise assertion was available. **Severity: low.** The scope question is
   settled: the orchestrator's inbox decision (`rb-256-web-residue-three/orchestrator-001.md`)
   extends the Test-change exception to exactly this case.
2. **The "rows change" half of the new scroll test asserts default geometry**
   (`pm-web-app/src/lib/components/WorkListColumn.test.ts:173-198`). The mock returns the same
   `mockDetail` for the second project; the list is destroyed and re-created, so every row reports
   `offsetTop 0` and `scrollTop === 0` holds for any row. The first half (open row 120 → 60) is
   precise. **Severity: low.**
3. **Two comments overstate their case** — `WorkListColumn.svelte:239` says the effect runs "after
   the DOM is painted" (effects run after the DOM update, before paint), and
   `ExternalLink.svelte:64` says the testid keeps "the selector its end-to-end specs use" (the
   `epic-pr-*` hooks are used by `EpicView.test.ts`, not by an e2e spec). **Severity: truncation of
   truth, cosmetic.**
4. **PR #816's body trails the merged head**: it cites `49f314c2`, says "eighteen → seventeen"
   where the README moved nineteen → eighteen, and its Changes section omits
   `showroom.spec.js`. The README itself is correct (28 `AGREED` / 23 `FINAL` of 52). The body is
   part of the record a later reader checks; **severity: low.**

## Refuted

- "The merged head was never measured." It was: `-Pe2e` at `7db29c50` is
  `pm-web-e2e/maven-2026-12-10-210839.log` (317 passed, 0 failed), and `-Ppre-commit` at the same
  head is the quality-gate job `097a7acc50be470da0c0b73d9adebd96` (green). Both were run after the
  reviewer's prompt was written; the reviewer read the earlier citations only.
- "No browser evidence / `/projects/{id}` shows no work list." Seven screenshots exist under
  `.plan/temp/rb-256-web-residue-three/shots/`. The project page does not render the column — the
  column belongs to `PlanView`/`EpicView` — so the browser check was taken on `/plans/fix-relay`
  (1440 px and 390 px) plus the project page for the layout, which is what the run reported.

## Note for the next plan

The lane's evidence rule asks a Done-when's artifact to survive the run. Build logs and screenshots
live under `.plan/`, which is not tracked, so a reader of the merged PR cannot open them. A later
plan should either carry a failing-run line into the PR body (as #816's Test evidence does) or
attach the log/screenshot itself.

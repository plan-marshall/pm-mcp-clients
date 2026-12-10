envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=finding
created=2026-12-10T06:01:45Z

# Finding: `CLI-VD-V-05` fails its no-repeat clause in the overview's needs rows

**Check:** `CLI-VD-V-05` of `doc/claude_review/cli/visual-design/verification.adoc` — in the plan view the state of
every task row starts in the column of the phase rows, and no row of the overview, the plan view, the system view or
the reports repeats a fact of its own row or its details line.

**Verdict:** `fail` (the one-state-column clause passes; the no-repeat clause does not).

**Evidence:** the one-state-column clause holds — `PlanViewFullScreenTest.statesStartInOneColumn` passes at 160, 120,
100 and 80 columns, asserting the `✓` of a phase row and of a task row at index 2, and
`pm-operator/target/screens/PLAN-50/plan-view-120x30-en.txt` shows `✓ done  phase init` and `✓ done  TASK-001` in one
column.

The no-repeat clause does not hold in the overview. In
`pm-operator/target/screens/PLAN-50/overview-120x30-en.txt` (running-work, 120 × 30, en_US.UTF-8, commit `d0823513`):

```text
! credential credential                               blocks nothing · waits since 16 Oct, 11:00 · credentials
! cleanup d… cleanup                                  blocks nothing · waits since 15 Oct, 10:00 · cleanup
! new findi… Relay Hardening                          blocks the epic · waits since 16 Oct, 16:25 · epic findings re…
```

The kind cell and the subject (or the act) of the same row say the same fact: a credential is the need, the subject
and the act; a cleanup is the need and the act; a finding is the need and the act. The German and 80-column arms in
the same set carry the same rows.

**What the check does prove:** the state column is shared by phase and task rows at all four widths, and
`PlanViewLevelTest.noRowRepeatsAFact` passes for the plan view.

**Plan concerned:** PLAN-246 (`cli-column-grid-repair`), whose D1 owns the need cell and the row grid, with PLAN-50
(`cli-column-grid`) as the origin of the grid. `landings/PLAN-50.md` records that `noRowRepeatsAFact` could not fail
on its first assertion, and `landings/PLAN-246.md` records one tautology left in `RowLayoutRolesTest`, so the repeat
was not caught by the tests.

**Nothing was fixed:** this plan verifies only.

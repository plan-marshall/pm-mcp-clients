# REQ-10: Open points of the time design

epic: ui-improvements-2
status: DRAFT 2026-12-27, not filed. Filing needs the operator's word.

From the landing of PLAN-43. Read at core `85f4eab1b` and documentation `bbee0fc`.

## For core (`pm-mcp-core-closure`)

1. `finalize.concurrent-wait` tells one open wait, `ci`. The agreed design shows CI, the analysis and each reviewer with their own time, expected time and last change. Can `now.waits[]` name each, and with which `reason` and `subject`?
2. A build inside a composite job has no record of its own. Does it stay `unmeasured`, and does `unmeasured.reasons` then name `build`?
3. A hold that is not about changed files stands behind every other wait. Can the row of a held plan say that it is held, and since when?
4. The cap of a re-offer is not kept with the plan, so `attempt 2 of 3` cannot be served.
5. The timeline is sorted by when a thing began, while an ended job shows when it ended; the contract says "in the order it happened". Which one holds?
6. Do the votes of several models count as their work or as waiting for the operator?

## For the contract (`plan-marshall-documentation`)

1. The first of several open waits, and the group and reason of an open hold: core's code answers both, the contract says neither.
2. The kinds of a `subject`, and the name of a reviewer.
3. Whether `GET` of a decision below its scope answers for a closed one; the kind of a scope in the web address of a decision.
4. Five kinds of report without a detail (`plan.hold_released`, `project.onboarded`, `project.released`, `source.flagged`, `decision.closed_elsewhere`): is that meant to stay?
5. The remaining points of `doc/design/shared/time-places.adoc#served`.

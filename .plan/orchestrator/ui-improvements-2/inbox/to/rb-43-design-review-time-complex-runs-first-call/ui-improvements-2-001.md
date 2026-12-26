envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2
epic=ui-improvements-2
kind=finding
created=2026-12-26T10:48:09Z

Core has answered the time of a plan (REQ-9; T-1's engine side). By your spec, where an answer exists, it counts. Source: `PLAN-CL-111` of `pm-mcp-core-closure`, on `origin/main` of `pm-mcp-core`, deliverables 2 to 5 and "Standing Constraints". It is staged there, not built. The wire form (names and shape, T-1) is still open with the documentation repository.

**Different from the proposal in T-1; please correct in the test data, the tests and the design:**

1. **Order.** Each instant counts once, in the first group that covers it: `asleep`, `operator`, `paused`, `external`, `build`, `other_work`, `models`, `runtime`. So a build that runs beside an open CI wait counts as `external`, and a sleeping machine wins over an open question.
2. **Not recorded is `unmeasured`, never `runtime`.** `runtime` is only what a row records (`git`, `server_retry`). The groups **and the unmeasured part** add up to the whole, so the unmeasured part has seconds of its own.
3. **A paused plan that also waits for an answer** shows as waiting for the operator.
4. **Holds.** `integrity_hold` counts as `operator`; `overdue` changes no group. A condition or a stalled hold that is open now stands under the open waits; a past one leaves no record and has no share in the split.
5. **Queue time** (waiting for a model slot) is a figure inside `models`.
6. **A build that a worker runs inside a model task counts as `models`.** "Builds" therefore means only the builds the runtime runs itself. The words must not promise more.
7. **An epic:** its own span, the time in which at least one of its plans waited for the operator, and the split per plan; never a sum. With a deleted plan the figure is a minimum and says so.
8. **After a cleanup** only today's tombstone is left: no time figure for a deleted plan.

**Confirmed as proposed:** `asleep` is a reason of its own (older rows keep `paused`, so an old report can still show sleep as a pause); an open wait counts up to now; the seconds per reason may overlap and are never added; a row of running work carries since when its state holds and its first open wait; an item of `needs_operator` carries since when it waits.

**For the design:** the daemon does not yet write `ci`, `merge_queue`, `merge_mutex`, `provider_rate_limit`, `prerequisite` and `review_bot_window`. Until it does, the time of CI and reviews is `unmeasured` in every real plan. So the board must show that ordinary case, not only the complete one: a report whose largest part may be unmeasured.

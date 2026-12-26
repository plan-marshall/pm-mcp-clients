# REQ-9: Where a plan's time goes

epic: ui-improvements-2
status: FILED 2026-12-25 on the operator's word ("If not add corresponding changes to …/plan-marshall-documentation and …/pm-mcp-core-closure/inbox. For both: pull first and land"). Waiting for both owners.

The filed texts are the authority; this is their index.

| Owner | Where | What |
|-|-|-|
| documentation | #289 (`8c65949`): `PM-WF-14`, `UC-PLN-1`, `-4`, `-5`, `-6`, and `doc/input_from_clients.adoc` T-1 | the requirement and the use cases are written; the wire form is asked, with a proposal |
| core | inbox of `pm-mcp-core-closure`, `ui-improvements-orchestrator-009` (ledger PR #1259) | one derived figure from the wait rows, for running and ended plans; eight decisions that are core's |

## What was found

- The engine specifies 13 wait reasons and typed rows; the completion report reads only `paused`, and `paused` also covers a sleeping machine.
- An open wait has no row, and no summary carries since when the plan is in its state.
- Rows can overlap, so nothing may add them up; the clients must not derive the split.
- The writers of the CI, merge-queue, mutex and review-bot rows are owed by the daemon (`owed-outside.adoc`), which has no epic: until they are wired, the external part is unmeasured.

## What waits on it

- The implementation plans of the time display that follow PLAN-43.

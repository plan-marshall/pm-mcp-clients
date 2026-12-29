# REQ-9: Where a plan's time goes

epic: ui-improvements-2
status: FILED 2026-12-25 on the operator's word ("If not add corresponding changes to …/plan-marshall-documentation and …/pm-mcp-core-closure/inbox. For both: pull first and land"). Core answered on 2026-12-26 (all five gaps confirmed, PLAN-CL-111, after PLAN-CL-85). ANSWERED 2026-12-26: T-1 is decided and stands in `02-local-api-resources.adoc#plan-time` of the documentation (#294, moved with #296). The engine's side is core PLAN-CL-111.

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

## Core's answer, 2026-12-26

The authority is `PLAN-CL-111` of `pm-mcp-core-closure`. It differs from our proposal in four points: the order (`asleep`, `operator`, `paused`, `external`, `build`, `other_work`, `models`, `runtime`); time nobody recorded is `unmeasured`, never `runtime`; a build inside a model task counts as `models`; past conditions and stalled holds leave no record. Handed to the running PLAN-43 the same day through its mailbox. T-1 follows since documentation #294.

## What waits on it

- The implementation plans of the time display that follow PLAN-43.

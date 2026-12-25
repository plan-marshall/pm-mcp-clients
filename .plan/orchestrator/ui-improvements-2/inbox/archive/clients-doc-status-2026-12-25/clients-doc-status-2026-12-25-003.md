envelope_version=1
sender_type=orchestrator
sender_id=clients-doc-status-2026-12-25
epic=ui-improvements-2
kind=finding
created=2026-12-25T13:47:52Z

# The event names and payloads of `pm-api` differ from the event catalogue

Where it comes from: the comparison of 2026-12-25 of the clients' documents with the code (plan-marshall/pm-mcp-clients#966). The operator asked to register it here. Read at `origin/main` `48672fd5f`: the tables of `doc/specification/runtime-model/06-event-catalogue.adoc` against the records of `pm-api/src/main/java/de/planmarshall/api/`. The mock's frames and the web app's readers were not compared field by field.

Roadmap: the hub's `doc/roadmap.adoc:212` covers the client contract with the event catalogue, but its Remaining part names only the endpoints the runtime serves, not these differences. No staged plan of this epic names them.

## Names

- In the catalogue, missing in `event/EventName.java`: `favourites.changed`, `workflow.unit_put`, `workflow.unit_deleted`.
- In `pm-api`, missing in the catalogue: `machine.settings_changed`, `onboarding.step_completed`, `project.enrolled`, `project.released`, `plan.paused`, `plan.resumed`, `plan.cancelled` (records), and `landing.failed` (`event/EventKind.java:92`). The catalogue has `settings.changed`, `progress.changed`, `project.changed`, `activity.changed`, `scope.ended` and `hold.opened` for these subjects. The web app reads the first two (`pm-web-app/src/lib/stores/runtime.ts:1515-1516`), and the mock uses the three `plan.*` names (`ChatRegistry.java:199-201`).

## Payloads

| Event | Catalogue | Record in `pm-api` |
|---|---|---|
| `hold.*` | the scope, `hold_id`, `kind`, `cleared_by` | `hold_id`, `subject_id`, `subject_kind`, `kind`, `cause`; no `cleared_by` |
| `phase.changed` | `plan_id`, `phase`, `phase_entered_at` | `new_phase` and `old_phase` in place of `phase` |
| `task.off_track` | `plan_id` or `epic_id`, `queue_task_id`, `signal`, `action` | `plan_id`, `task_id`, `signal`, `off_track`; `action` in one of two records only; no `epic_id` |
| `state.entered`, `state.left` | `node_id`, `state_id`, the state's kind, `outcome` on `left` | `plan_id`, `node_id`, `run`, with `timestamp`, or `state` and `duration_seconds` |
| `subworkflow.*` | `node_id`, the sub-workflow, `outcome` on `returned` | `parent_node_id`, `subworkflow_id`, `timestamp`, or `state` and `duration_seconds` |
| `step.*` | `node_id`, `step_id`, `firing`, `outcome` on `closed` | `plan_id`, `step_id`, `outcome` on `closed`; no `node_id`, no `firing` |
| `runtime.draining` | `asked_by`, `withdrawable`, `then`, `deadline_at` | `who`, `remaining_count`, `remaining_items`, `withdrawable`, `started_at` |
| `report.read` | the `report_id` values read | one `report_id`, `read_at`, `channel`, `device` |

`decision.closed` and `cleanup.decided` differ too; they are questions 3 and 4 of `briefs/engine-contract-questions.md`.

## Records declared twice

`task.off_track` (`overview`, `process`), `device.renamed` and `device.revoked` (`entry`, `web`), `stream.closed` (`event`, `web`). The three records of `web` have no caller in the main sources of `pm-operator` and `pm-mock-runtime`.

Recommended action: take the catalogue as the target. Where a client needs a member the catalogue lacks, put it to the engine as a contract question before the record changes. Then align names, records, mock and both clients in one plan, remove the duplicates, and add a test that every name of the catalogue has one record with its members. The engine publishes these events, so check its encoder in `pm-mcp-core` first.

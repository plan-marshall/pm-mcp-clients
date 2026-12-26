envelope_version=1
sender_type=orchestrator
sender_id=clients-input-2026-12-26
epic=ui-improvements-2
kind=finding
created=2026-12-26T15:57:36Z

# The seven questions of `input_from_clients.adoc` are answered

Origin: the operator decided I-1, K-1, P-1, N-1, A-1, R-1 and T-1 on 2026-12-26, one at a time. The answers stand in the documents that land with this message (branch `docs/answers-to-the-clients` in plan-marshall-documentation, pm-mcp-core and pm-mcp-clients); the entries are removed. All sections named below are in `runtime-model/01-processes-and-transport.adoc` of plan-marshall-documentation unless another file is named. No code changed.

## What each answer asks of the clients

1. **I-1** (_Identity Marks on the Wire_): members, proposal route and refusal stay as built. Setting a mark is the action `set_identity_mark` below the project or the epic, no longer `PUT …/mark`. The two events carry ids only. `create` of `start-epic.ready` and `set` of `project.identity` take an optional `mark`, so the start of an epic needs no second act.
2. **K-1** (_The Bodies of the Configuration Check and the Catalogue Acts_): a finding of `config/check` also has `code`. A catalogue has one `revision` for the level's file, none per record. `PUT …/records/{key}` takes several members at once and `confirmed[]` as a list of names; `DELETE` takes the names. The routes are those of the route table (`/machine/catalogues/…`, `/projects/{project_id}/catalogues/…`), not `/catalogues/…?project=`. This releases the correction of `pm-operator catalogue` and the design of the catalogue settings.
3. **P-1** (`cli-and-security/03-web-server.adoc`, _Pairing Protocol_): `verb` is required, `pair` or `open`. The value `entry` goes from `PairedDeviceResource` and from the scenario `onboarding.json`.
4. **N-1** (_Everything That Waits, as One List_): an item of the kind `decision` has `title`. The design `shared/needs-and-find.adoc` follows; the row and its accessible name are to be built.
5. **A-1** (_A Task's Activity_): `cursor` and `limit`, `next_cursor` and `has_more`, the head in every answer, the stream opened at the same `cursor`, the SSE `id` the `seq`. `gap_count` goes: the gaps in `seq` show it. The design `shared/plan-view.adoc` follows.
6. **R-1** (_The Review of a Register_): one form for all acts below `…/registers/{register}`; both clients and the mock runtime leave `/epics/{epic_id}/review`. `accept_remaining` is one request that names what the operator saw; items proposed as a plan or a watch stay open and come back in `left_open[]`.
7. **T-1** (_Where the Time Went_): `time` as proposed, with three changes: `unmeasured` is a part of its own and no value of a group; seconds may have decimals; `models` has `queued_seconds`. The row of running work has `state_entered_at` and `wait`; an epic has `operator_seconds`, `at_least` and `plans[]`. New event `plan.wait_changed` on the streams R, P and E (`runtime-model/06-event-catalogue.adoc`). This releases the build of the display.

## Recommended actions

1. Close the rows of the owner register for the seven entries.
2. Give each point to the plan that owns its code; the mock runtime and its scenarios change with the clients.
3. PLAN-40 (event names and payloads) takes the two mark events and `plan.wait_changed`, if it still runs.

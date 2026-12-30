# REQ-7: Contract points PLAN-32, PLAN-33 and PLAN-34 met and could not settle

epic: ui-improvements-2
status: FILED 2026-12-24 on the operator's word ("file and land them"). The hub: entries P-1, N-1, A-1 and the third question of I-1 in `doc/input_from_clients.adoc` (documentation PR #282, `1d6d0b2`). Core: `ui-improvements-orchestrator-008` in the inbox of `pm-mcp-core-closure` (core PR #1210, `0c3112252`). Drafted 2026-12-23. Answered in part 2026-12-25: points 1 and 6 (PLAN-40 Deliverables 5 and 6); points 2, 3 and 5 wait for the hub.
origin: `landings/PLAN-32.md`, `landings/PLAN-33.md`, `landings/PLAN-34.md`; Open Defects G22 item 4.

Every point was checked against the owners' documents before it was filed (clients `13ac091b`, core `49148e3ec`, documentation `1af4a56`, daemon `9a9086c`). The filed text is the authority; this is its index.

| Draft point | What became of it |
|-|-|
| 1. The verb of a pairing code | hub P-1. The runtime keeps the issuing verb, the body of `POST /api/v1/web/pairings` is stated nowhere, and the clients' specification and core's `web-devices.schema.json` contradict each other about the entry on the desktop. Core is asked to correct its description after the answer. |
| 2. The title on what needs the operator | hub N-1. A decision has a title, the list does not carry it. |
| 3. The mark at the start of an epic | hub I-1, third question. Core sets it at `start-epic.ready`, before the epic exists (ADR `workflow-epic/013`); only the route is open. The web writes it after the start as a change of settings. |
| 4. Two writes of a mark | NOT FILED, answered: core's act takes no version; the assembly serializes the acts and an event announces each change (ADR `workflow-epic/013`). |
| 5. The start of the activity stream | hub A-1, wider than drafted. The engine serves pages of at most 200 entries from a cursor (`ActivityService`, `ActivityPage`) and opens the stream from one; the clients and the mock read one answer with a head no document states. The question about the two times `at` is answered by the clients' own event catalogue (the entry's `at` is the event's). |
| 6. A call id in the activity journal | core `-008`. |

## What waits on it

- The row of PLAN-32 Deliverable 4 that shows a decision's title: N-1.
- Reading the activity page by page in `pm-api`, the mock and both clients: A-1. Not staged. PLAN-35 builds what is possible without it.

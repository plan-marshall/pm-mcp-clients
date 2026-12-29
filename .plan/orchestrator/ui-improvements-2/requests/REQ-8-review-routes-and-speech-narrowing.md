# REQ-8: Contract points PLAN-24, PLAN-31 and PLAN-36 met and could not settle

epic: ui-improvements-2
status: FILED 2026-12-25 on the operator's word ("yes, do all 3 as proposed"), one point of three. The hub: entry R-1 in `doc/input_from_clients.adoc` (documentation PR #284, `9838f8e`). ANSWERED 2026-12-26 (documentation #294), built with PLAN-39.
origin: `landings/PLAN-24.md` (L1-4), `landings/PLAN-36.md`, `landings/PLAN-31.md`; `owner-register.md`.

Every point was checked against the owners' documents before it was filed (clients `594586d1`, core `bb680f2e9`, documentation `d4b5bc9`, daemon `9a9086c`). The filed text is the authority; this is its index.

| Draft point | What became of it |
|-|-|
| 1. The routes and bodies of the findings review's acts | hub R-1. The epic resource makes them acts of `…/registers/{register}`; no document names route or body. Both clients use `…/review`, which is not that place, and differ in `keep`, `drop` and the last act. |
| 2. How a client learns a project's narrowing of the speech methods | NOT FILED, answered: `GET /api/v1/config?project=`, and a request without `project` is held to the machine alone (`01-processes-and-transport.adoc#transcriptions`). PLAN-39 Deliverable 7 (b); PLAN-37's session was told, because its spec said the opposite. |
| 3. `detail_link` or `detail` | NOT FILED, answered: `detail`, a local-API path (the same file, `#reports`; core's `report-event.schema.json`). PLAN-39 Deliverable 7 (a). |

## What waits on it

- One set of routes for the review in both clients and the mock. PLAN-39 leaves the routes as they are.

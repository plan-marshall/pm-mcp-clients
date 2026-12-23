# REQ-6: Message to `pm-mcp-core` — the 24 glyph names of a project's identity mark

epic: ui-improvements-2
status: DRAFTED 2026-12-23, NOT FILED. Drafted on the operator's word ("yes", 2026-12-23). Filing (a message in core's epic inbox, landed there by a pull request, as REQ-1 was) waits for a second word of the operator; nothing has left this machine.
origin: PLAN-28's landing analysis (`landings/PLAN-28.md`, L1-1 and L1-2), Open Defects G20.

Core was read at its `origin/main` `b8ee2c904`, the clients at `origin/main` `a48da11e`.

## The message

Your PLAN-CL-13 Deliverable 8 (f) asks that the 24 glyph names be shown to equal the clients' set. They do not: 13 of 24 match. The cause is our request: `ui-improvements-orchestrator-002` item 3 said "a glyph name from a set of 24 the client draws" and did not list the names, so PLAN-CL-97 had none to read.

| | Names |
|---|---|
| In both (13) | `anchor` `bolt` `cloud` `compass` `drop` `flame` `key` `leaf` `moon` `mountain` `rocket` `tree` `wave` |
| Clients only (11) | `bridge` `cup` `feather` `fish` `gem` `kite` `lantern` `planet` `shell` `spark` `sprout` |
| Core only (11) | `bell` `circle` `diamond` `heart` `hexagon` `shield` `snowflake` `square` `star` `sun` `triangle` |

The clients' set is the one of their design, `pm-mcp-clients` `doc/design/web-app/components-identity.adoc`, § The Glyph Set; one drawing per name exists in `pm-web-app/src/lib/icons/identity/`. The operator kept this set when PLAN-28 was built. The design leaves out `star` and `bell` on purpose, because those shapes already mean something in the app.

**Request:** take the clients' 24 names into `IdentityGlyph`, into Store Schemas § Project Enrolment Store (`11-enrolment-store.adoc:43`) and into `ProjectMarkTest.closedGlyphList`. Until then core refuses the eleven names in the second row, and the clients have no drawing for the eleven in the third.

**No request about the events.** Deliverable 8 (e) wants the event to carry enough to refresh a colour-only or glyph-only change. The clients do not need more from core: they follow ADR `workflow-setup/004` and read the project or the epic again on `project.mark_changed` and `epic.mark_changed`, so the announcement with an unchanged letters pair is enough as long as it is sent for every accepted change.

## What waits on it

PLAN-32 offers the clients' 24 names and runs against the mock, so it does not wait. Against the real runtime, eleven of them are refused until core has changed its set.

## Open

- The operator's word to file it.
- Core's answer, or the landing of PLAN-CL-13 Deliverable 8 (f).

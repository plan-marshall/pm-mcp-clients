# REQ-4: Request to the daemon owner (`plan-marshall-mcp`) and `pm-mcp-core` — confirm or correct two candidate wire contracts

epic: ui-improvements-2
status: FILED IN PART 2026-12-23 on the operator's word ("merge, file, cleanup"): what the specifications leave open is entry K-1 of `doc/input_from_clients.adoc` in `plan-marshall-documentation` (PR #281, `1af4a56`). The rest was answered before it was sent.
earlier status: DRAFTED 2026-12-21, NOT FILED. Drafted on the operator's word ("1" at `handle-open` item 5, 2026-12-21). Filing waits for a second word of the operator; nothing has left this machine.
origin: PLAN-30's mid-flight findings `rb-30-shared-non-ui-code-follow-ups-002` and `-003` (2026-12-20, archived), Open Defects G11 items D3 and D4.

## What the clients cannot do alone

PLAN-30 (PR #898, `097c9a9c`) built two client features against routes the daemon does not serve yet. The wire forms below are the clients' CANDIDATE contracts, taken by `pm-operator` and written into the mock runtime (`pm-mock-runtime`) as contract fixtures. Nothing was read in the daemon or in core to confirm them.

### A. `pm-operator config check`

- Route: `POST /api/v1/config/check`, started on demand, read without operator checks.
- Request: `{"root": "/absolute/checkout/root"}`.
- Response `200`: `{"findings": [{"file": "team/marshall.yaml", "pointer": "/roles/0/model", "line": 12, "reason": "unknown lifecycle", "class": "refuse_lifecycle"}]}`; `pointer` and `line` are optional; `class` is one of `refuse_lifecycle`, `refuse_use`, `degrade`.
- Client behaviour: one finding per line with the refusing classes first; `--json` passes the document through; exit 0 with no finding, 1 with any, 2 when the check cannot run (runtime unreachable, root unreadable, non-200) (clients' specification `01-cli-and-installer.adoc:138`).
- Where it lives in this repository: `pm-api` `ConfigCheckFinding`, `ConfigCheckResult`, `ConfigCheckRequest`, `ConfigFindingClass`, `ConfigCheckCodecTest`; `ConfigCommandTest`; `MockConfigRoutesTest`.

### B. `pm-operator catalogue` (the catalogue acts)

- Routes: `GET /api/v1/catalogues/{catalogue}` (optional `?project=<project_id>`); `PUT` and `DELETE /api/v1/catalogues/{catalogue}/records/{key}/members/{member}` (bodies `{"value": …, "revision": n, "confirmed": true}` and `{"revision": n}`); `POST …/records/{key}/actions/enable` and `…/disable` (body `{"revision": n}`).
- `GET` response: `{"catalogue": "domains", "records": [{"key": "java", "enabled": true, "revision": 1, "members": [{"name": "implementation", "value": "maven", "level": "shipped", "overrides": null, "host_deciding": true}]}], "findings": []}`.
- A member that decides for the host needs `confirmed: true`, given after an interactive confirmation or `--yes`. Refusals: `400 invalid_arguments` with a `findings` detail (`{file, pointer, reason, class}`), `404 target_not_found`, `409 conflict`.
- Known weak point of the client (re-read 2026-12-21): `CatalogueCommand.java:261` sends `confirmed: true` on every `set`, so the host-deciding check of the mock never fires from the CLI; the contract question below includes what the daemon wants the client to send.

## The request

1. Confirm or correct each route, body, response and refusal above, and state which of the two the daemon serves first.
2. For B, state where the real catalogue mechanism lives (the note of PLAN-30 says it follows in `pm-mcp-core`) and in which order; the mock routes are fixtures until then.
3. State what the client sends in `confirmed` for a member that does not decide for the host.

## What waits on it

The web catalogue settings (Open Defects G11, item 5 of the first `handle-open`) wait on the PLAN-30 D4 contract and on this answer; no plan of this epic carries them yet. `pm-operator` keeps its candidate contract until a correction arrives, as the finding said: a correction is a follow-up, not a stop.

## Open

- The operator's word to file it (the daemon owner's inbox and, for B item 2, core's).
- The answers above.

## Outcome 2026-12-23

Read at `plan-marshall-documentation` `8e18e3b`, `pm-mcp-core` `2ef7b2a7c`, `plan-marshall-mcp` `9f4fbe3`:

- A: the route `POST /api/v1/config/check` is specified (Runtime Model, Local API) and planned in the daemon (`doc/plans/configuration-api.adoc`, `blocked`). Open and filed: the member names of the bodies.
- B item 1: the routes are specified (Runtime Model, Local API, since `ce5175d` of 2026-12-15): `/api/v1/machine/catalogues/{catalogue}` and `/projects/{project_id}/catalogues/{catalogue}`, `PUT` and `DELETE` at `.../records/{key}`, a switch being a set of `enabled`. The clients' candidate differs, so the clients are wrong: Open Defects G21 item 1, not a question to anybody.
- B item 2: the mechanism is built in core (`core.catalogue`, PLAN-CL-93); its routes are on the hub's list for the daemon.
- B item 3 (`confirmed`) and the member names: open and filed.

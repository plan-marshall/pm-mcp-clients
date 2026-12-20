envelope_version=1
sender_type=plan
sender_id=rb-30-shared-non-ui-code-follow-ups
epic=ui-improvements-2
kind=finding
created=2026-12-20T00:49:18Z

# PLAN-30 D4 CANDIDATE wire contract: catalogue acts

The daemon owner must confirm or correct this candidate contract taken by `pm-operator catalogue` and the mock runtime. The real catalogue mechanism follows in `pm-mcp-core`; the mock routes are contract fixtures.

**Routes:**
- `GET /api/v1/catalogues/{catalogue}` (read; optional `?project=<project_id>`)
- `PUT /api/v1/catalogues/{catalogue}/records/{key}/members/{member}` body `{"value": <value>, "revision": <n>, "confirmed": true}` (act; host-deciding member requires `confirmed: true` after interactive confirmation or `--yes`)
- `DELETE /api/v1/catalogues/{catalogue}/records/{key}/members/{member}` body `{"revision": <n>}`
- `POST /api/v1/catalogues/{catalogue}/records/{key}/actions/enable` body `{"revision": <n>}`
- `POST /api/v1/catalogues/{catalogue}/records/{key}/actions/disable` body `{"revision": <n>}`

**Show response shape (candidate):** `{"catalogue": "domains", "records": [{"key": "java", "enabled": true, "revision": 1, "members": [{"name": "implementation", "value": "maven", "level": "shipped", "overrides": null, "host_deciding": true}]}], "findings": []}`.

Refusals: `400 invalid_arguments` with a `findings` detail (`{file,pointer,reason,class}`), `404 target_not_found`, `409 conflict`.

**Evidence / tests in this repository:** `CatalogueCommand`, `CatalogueCommandTest`; `MockCatalogueRoutes`, `MockCatalogueRoutesTest`; `OperatorGateScopeTest`; `GermanHelpTest`; mock scenario catalogues `domains/java` (host-deciding `implementation`) and `review-bots/coderabbit`.

Source: PLAN-30 deliverable D4, branch `feature/30-shared-non-ui-code-follow-ups` (PR #898 in `pm-mcp-clients`). A correction is a follow-up, not a stop.

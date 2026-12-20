envelope_version=1
sender_type=plan
sender_id=rb-30-shared-non-ui-code-follow-ups
epic=ui-improvements-2
kind=finding
created=2026-12-20T00:49:15Z

# PLAN-30 D3 CANDIDATE wire contract: `POST /api/v1/config/check`

The daemon owner must confirm or correct this candidate contract taken by `pm-operator config check` and the mock runtime.

**Route:** `POST /api/v1/config/check` (started on demand, read without operator checks).

**Request body:**
```json
{"root": "/absolute/checkout/root"}
```

**Response (`200`):**
```json
{"findings": [{"file": "team/marshall.yaml", "pointer": "/roles/0/model", "line": 12, "reason": "unknown lifecycle", "class": "refuse_lifecycle"}]}
```
`pointer` and `line` are optional; `class` is one of `refuse_lifecycle`, `refuse_use`, `degrade`.

**pm-operator behaviour:** prints one finding per line with refusing classes first, `--json` passes the route document through; exits 0 with no findings, 1 with any finding (spec `01-cli-and-installer.adoc:138`), 2 when the check cannot run (unreachable runtime, unreadable root, non-200).

**Evidence / tests in this repository:** `pm-api` `ConfigCheckFinding`, `ConfigCheckResult`, `ConfigCheckRequest`, `ConfigFindingClass`, `ConfigCheckCodecTest`; `ConfigCommandTest`; `MockConfigRoutesTest`; `MockRuntimeEngineTest.configCheckScenarioRouteValidatesRoot`.

Source: PLAN-30 deliverable D3, branch `feature/30-shared-non-ui-code-follow-ups` (PR #898 in `pm-mcp-clients`). A correction in `pm-mcp-core`/`pm-mcpd` is a follow-up, not a stop.

envelope_version=1
sender_type=plan
sender_id=rb-30-shared-non-ui-code-follow-ups
epic=ui-improvements-2
kind=finding
created=2026-12-20T00:49:12Z

# PLAN-30 D2 cross-repository follow-up: relay end-to-end tests

The relay in `plan-marshall/pm-mcp-clients` now serves only `serve --job`; `--client`, the session mode, the `PM-MCP-Client` and `PM-MCP-Workspace` headers and the neutral profile are removed.

**Required in `plan-marshall-mcp`:** the end-to-end tests that still start the relay through `serve --client` need their pull request to land with or before this change. No pull request was opened from this repository-only plan; the follow-up has to be filed and landed in `plan-marshall-mcp`.

Source: PLAN-30 (shared non-UI follow-ups), deliverable D2, branch `feature/30-shared-non-ui-code-follow-ups` (PR #898 in `pm-mcp-clients`).

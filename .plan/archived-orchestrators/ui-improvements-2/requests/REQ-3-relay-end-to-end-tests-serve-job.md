# REQ-3: Request to `plan-marshall-mcp` — the end-to-end tests that start the relay through `serve --client`

epic: ui-improvements-2
status: WITHDRAWN 2026-12-23, NOT FILED: answered before it was sent. The operator's word to file it ("merge, file, cleanup") was checked against the daemon first.
earlier status: DRAFTED 2026-12-21, NOT FILED. Drafted on the operator's word ("1" at `handle-open` item 5, 2026-12-21). Filing (a message in the owner's inbox, landed there by a pull request, as REQ-1 was) waits for a second word of the operator; nothing has left this machine.
origin: PLAN-30's mid-flight finding `rb-30-shared-non-ui-code-follow-ups-001` (2026-12-20, archived), Open Defects G11 item 1 and G12 item 4.

## What the clients cannot do alone

`pm-relay` (binary `pm-mcp`, repository `plan-marshall/pm-mcp-clients`) serves only `serve --job` since PLAN-30 D2 (PR #898, `097c9a9c`, merged 2026-12-20). Removed with it: `serve --client`, the session mode, the headers `PM-MCP-Client` and `PM-MCP-Workspace`, and the neutral profile.

- The end-to-end tests of `plan-marshall-mcp` that start the relay through `serve --client` cannot start it any more. This is reported by PLAN-30's own lane, which did not read those tests; which tests they are, and whether any of them still passes, is not read here (HYPOTHESIS).
- The plan was repository-only, so no pull request was opened in `plan-marshall-mcp`, and #898 merged without one. The request is therefore overdue: it was to land with or before #898.

## The request

1. Name the end-to-end tests of `plan-marshall-mcp` (`pm-e2e`) that start the relay with `serve --client`, `PM-MCP-Client` or `PM-MCP-Workspace`, and move each to `serve --job`, or retire it with the reason.
2. Say whether anything else in `plan-marshall-mcp` still relies on the removed session mode or on the neutral profile (the daemon's harness profiles, the install documentation, a start script).
3. Answer when the pull request lands, so this epic can record that the client contract and its consumer agree again.

## What waits on it

Nothing in this epic is blocked. Until it lands, a build of `plan-marshall-mcp` that takes the current `pm-mcp-clients` snapshot may fail at those tests; the clients' own tests do not cover the daemon side (CLAUDE.md of this repository: the binaries against the real daemon are covered by `pm-e2e`).

## Open

- The operator's word to file it (the owner's epic inbox, kind `finding`).
- The owner's answer: the tests named, the pull request, and the answer to item 2.

## Outcome 2026-12-23

Read at `plan-marshall-mcp` `origin/main` `9f4fbe3` and `plan-marshall-documentation` `8e18e3b`:

- Item 1: `pm-e2e` starts the relay with `serve --job` (`JobChainIT.java:61`, `RelayContractIT.java:42,49`); `serve --client` is in no test.
- Item 2: what still reads the removed session headers (`IdentityAttributes.java:48-62`, `TokenAuthenticationMechanismTest.java`, `McpSocketTest.java`) is the daemon's own work package `doc/plans/harness-names.adoc` (status `open`), which removes them. The hub lists the end-to-end part in `doc/discussions/open-questions.adoc#plan-marshall-mcp-epic`.
- Nothing is left to ask.

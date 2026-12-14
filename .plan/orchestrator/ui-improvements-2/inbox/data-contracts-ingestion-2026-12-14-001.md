envelope_version=1
sender_type=orchestrator
sender_id=data-contracts-ingestion-2026-12-14
epic=ui-improvements-2
kind=finding
created=2026-12-14T12:30:48Z

# `pm-operator config check` (code follow-up)

Where it comes from: the analysis `doc/articles/data-contracts-executable-governance.adoc` of plan-marshall-documentation,
landed with pm-mcp-clients #845 (`a7edacec`), pm-mcp-core #926 (`f7efdd78`) and plan-marshall-documentation
#241 (`f36c1cc5`). No code was touched.

## Decision and its code

- Milestone 6 (the configuration model), a register item of WS-02 until the operator makes it a plan.
- Target: the verb `pm-operator config check [<root>] [--json]` sends the checkout's root (made absolute) to
  `POST /api/v1/config/check` and prints one line per finding with its consequence class, refusing classes first; a
  read without operator checks; exit `0`, `1` on a refusing class, `2` when the check cannot run. The mock runtime
  needs the route with a scenario of findings for the client tests.
- Specification: `doc/specification/cli-and-security/01-cli-and-installer.adoc#config-check-verb` and the command tree
  there; `doc/design/terminal-client/01-commands.adoc` (the line and the `config check` bullet); the engine side
  `https://github.com/plan-marshall/pm-mcp-core/blob/main/doc/specification/domain-extensions/06-configuration.adoc#config-check`.
- Built today (`origin/main` at `a7edacec`): `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
  has the subcommands up to `show` (`:848`) and `set`/`unset`; no `check`. The runtime side does not exist yet (the
  engine's team-file readers are not built), so the verb can be built against the mock only.

## Recommended actions

1. Record it in the register of carried open issues; build it against the mock when the operator makes it a plan, and
   integrate it with the real runtime in Milestone 6 with the configuration model.

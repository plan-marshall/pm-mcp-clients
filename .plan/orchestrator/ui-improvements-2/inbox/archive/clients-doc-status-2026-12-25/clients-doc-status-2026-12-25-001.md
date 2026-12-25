envelope_version=1
sender_type=orchestrator
sender_id=clients-doc-status-2026-12-25
epic=ui-improvements-2
kind=finding
created=2026-12-25T13:38:40Z

# `config show --machine` is designed but not built

Where it comes from: the comparison of 2026-12-25 of the clients' documents with the code and the central roadmap (plan-marshall/pm-mcp-clients#966, plan-marshall/plan-marshall-documentation#285). The operator asked to register here every command that is specified but not built and that no roadmap item covers. This option is the only one. Built state read at `origin/main` `9f6fede61`.

- Target: `doc/design/terminal-client/01-commands.adoc:91` gives `config show [<aspect>|<key>] [--machine|--project <project_id>|--plan <plan_id>]`.
- Built today: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java:1027` (`ShowCommand`) declares `--project` and `--plan` only, so `config show --machine` is no known option. Without either option the read goes out without a scope (`OperatorUrlUtil.appendScope`).
- Roadmap: no item of `doc/roadmap.adoc` or `doc/later-improvements.adoc` names `config show` or its level options.
- Specification: `doc/specification/cli-and-security/01-cli-and-installer.adoc:72` and `02-operator-channel.adoc:50` name `config show` without `--machine`, so the option is stated by the design only.

Recommended action: decide between the two. Either add `--machine` as the explicit form of the read without a scope, exclusive with `--project` and `--plan`, with a test for each; or remove it from the design line. It is minor and fits a leftover plan that touches the terminal's settings verbs.

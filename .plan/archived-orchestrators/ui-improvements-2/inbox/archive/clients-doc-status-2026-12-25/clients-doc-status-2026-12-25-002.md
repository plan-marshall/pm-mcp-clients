envelope_version=1
sender_type=orchestrator
sender_id=clients-doc-status-2026-12-25
epic=ui-improvements-2
kind=finding
created=2026-12-25T13:47:47Z
revision=1
amended=2026-12-25T13:48:15Z

# Console notices print a command that opens nothing for some holds

Where it comes from: the comparison of 2026-12-25 of the clients' documents with the code (plan-marshall/pm-mcp-clients#966, #967). The operator asked to register it here. Found by reading at `origin/main` `48672fd5f`, not by a run. No roadmap item and no staged plan of this epic names it.

- Target: the command of a notice and of `needs` is one derivation (`doc/design/terminal-client/04-console.adoc#pushed`).
- Built today: there are two derivations.
  - `needs`, `status` and `!` use `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:1035` (`needsItemCommand`), which chooses `plan` or `epic` by the id the item names.
  - The pushed notice uses `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java:671` (`holdLine`), which chooses by the kind and mostly ignores its argument `epic`.
- Effect in the notice:
  - `held` and `landing_failed` always print `epic <id>`, so the hold of a plan prints `epic <plan id>`.
  - `stalled`, `condition` and `integrity_hold` (the `default` branch) always print `plan <id>`, so the hold of an epic prints `plan <epic id>`.
  - `overdue` and the operator wait read `epic` and are right.

Recommended action: let the notice and `needs` share one derivation. Test each of the five kinds with a plan's and an epic's hold, and assert the whole command. Terminal only (`pm-operator`); the wire does not change.

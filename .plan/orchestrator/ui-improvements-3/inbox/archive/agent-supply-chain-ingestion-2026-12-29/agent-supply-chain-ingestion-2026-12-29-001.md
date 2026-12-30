envelope_version=1
sender_type=orchestrator
sender_id=agent-supply-chain-ingestion-2026-12-29
epic=ui-improvements-3
kind=finding
created=2026-12-29T19:05:51Z

# Consents to updates in both clients, and the reports of what was updated (code follow-ups)

## Where it comes from

The operator's decisions of 2026-12-29 on updates, taken with the ingestion of two articles analysed in
`plan-marshall-documentation` (`doc/articles/agent-supply-chain.adoc`). Landed as documents only: pm-mcp-core#1343
(merge `ddea2c05b`), pm-mcp-clients#1044 (merge `cd35312d8`), plan-marshall-documentation#308 (merge `308c95d`).
No code was touched. "Built today" was read at pm-mcp-clients `cd35312d8`.

## Decision 1: the confirmation of an update carries "don't ask again" per type

Milestone 13, the kit in both clients. The update dialogue of a kit item carries one unchecked choice named for the
item's type; confirmed with it, the consent of that type is remembered. An item that was not updated by itself shows
what was raised below its row. The kit offers _Look for releases daily_.

- `doc/design/shared/kit.adoc#update-remember`, `#machine-kit` (the daily lookup), and the four texts of its table
- `doc/design/shared/consents.adoc#updates` and the five rows of `#kinds`, with their titles in `#texts`
- the rule: `pm-mcp-core/doc/specification/kits/01-items-and-registry.adoc#kit-unattended-update`

_Built today_: `pm-api/src/main/resources/messages/common.en.properties` has the title of `check_updates` (line 204)
and none of `update_kit_skill`, `update_kit_server`, `update_project_skill`, `check_kit_updates`, `install_release`;
no message pack holds a key `kit.item.update` or `kit.update.*`, so the kit's update dialogue has no texts yet.

## Decision 2: reports tell what was updated without a question

The Reports lens shows two new kinds, `kit.updated` ("Fancy MCP updated to 1.04") and `system.upgraded`, each with
its detail. No toast: a report never interrupts.

- `doc/design/shared/reports.adoc#kinds` and the two subjects of its texts table

_Built today_: `pm-api/src/main/resources/messages/reports.en.properties` ends its subjects with
`report.subject.system_cleanup_due` (line 45); a report of a kind a client does not know is skipped, so both kinds
are invisible until the clients know them.

## Decision 3: the upgrade's confirmation carries "don't ask again"

- `doc/design/shared/system.adoc#upgrade-remember`, and the two texts added in `doc/design/shared/system-texts.adoc`

_Built today_: `pm-api/src/main/resources/messages/system.en.properties` has `system.upgrade.afterwards` (line 126)
and neither `system.upgrade.remember` nor `system.upgrade.remember_needs_check`.

## Recommended actions

1. The texts of the three decisions into the message packs, English and German, with the plan that builds each view.
2. Only the shared design was changed. The terminal client's pages (the consent list, the kit's transcripts, the
   system view) and the web app's (machine settings, the kit's dialogue, the system view) need their rendering of
   the remember choice; the plan that builds each writes it into that client's design.
3. The engine's share (consent kinds, the unattended update, the report kinds) was sent to `pm-mcp-core-kit` of
   `pm-mcp-core`; the views wait for it and for the local API of `plan-marshall-mcp`.

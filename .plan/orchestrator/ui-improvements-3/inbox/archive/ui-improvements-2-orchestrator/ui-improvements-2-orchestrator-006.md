envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T19:26:30Z

# Consents to updates (#1044): which plan takes what

The operator asked on 2026-12-29 to stage #1044. The change itself, its rules and what is missing in the message packs are in the message `agent-supply-chain-ingestion-2026-12-29-001` (#1045), which is on `main` and reaches your inbox with the next resync of the ledger worktree. This message adds the plans and what I read in the code at `150e2a6f0`. Take both together; they are one change. No new plan is needed.

## Proposed staging

**PLAN-UI3-12, one more deliverable (contract, mock, web app).** It already holds the system view, the reports and the contract work of `disk_short`.
- `ConsentKind`: `update_kit_skill`, `update_kit_server`, `update_project_skill`, `check_kit_updates`, `install_release`, each only remembered (`Remembering.ONLY`), with the titles of `consents.adoc#texts` in both languages.
- `ReportKind`: `kit.updated`, `system.upgraded`, with the two subjects of `reports.adoc`.
- The web app's confirmation of an upgrade carries the unchecked choice (`system.upgrade.remember`; without `check_updates` the line `system.upgrade.remember_needs_check`) and sends `remember: true`. `client.ts:4451` sends `when` and `version` only.
- The report `system.upgraded` opens the system view: `viewOfDetail` (`reportDetail.ts:34-52`) knows `system/cleanup` and answers null for the system itself, so the row would open nothing.
- `SettingsView.svelte:1607` calls the title without values: the title of `update_project_skill` needs `project`. PLAN-UI3-10 works in this file and is to land first.
- Done when, against the mock: an upgrade confirmed with the choice leaves the consent in the list and withdrawing it removes it; without the choice nothing is remembered; both reports, and the failed upgrade with its reason, are shown in both languages.

**PLAN-UI3-17, joined to its deliverable 6 or 8 (terminal).** The same choice in `runtime upgrade`, the two report kinds in the list, and the transcript in `25-system.adoc#t-upgrade`, which #1044 did not change. The contract comes from PLAN-UI3-12.

**PLAN-UI3-18, joined to its deliverable 6 (terminal).** `config consents`: `consentStep` (`ConfigCommand.java:1775-1794`) gives every kind it does not name the step "check for updates", which would be wrong for the four kinds of the kit.

**PLAN-UI3-13.** UC-SYS-1 has a new paragraph _Don't ask again_: walk it with the last pass.

**The Watch, with `kit`.** The choice in the kit's update dialogue, what was raised below a row, and _Look for releases daily_ wait for the plan of `kit`. Until then a report `kit.updated` is shown and leads nowhere.

## Order: the kinds should land before the engine sends them

`ConsentRecord.fromMap` throws for a kind it does not know, and `MachineSettingsRecord` reads its list of consents through it. One remembered consent of a new kind therefore makes the whole settings record unreadable for the terminal (`ConfigCommand.java:275`), not only its row. Read in the code, not run. A report of an unknown kind is skipped (`ReportsPage.java:137`) and does no such harm. Whether an unknown consent should be skipped too is worth deciding in PLAN-UI3-12.

## Not specified yet: asks to the owners of the contract

- The names of the parameters of both report subjects. The design writes `item`, `release`, `result`, `version`, `reason`; `02-local-api-resources.adoc#reports` names none.
- `remember` in the request of an upgrade stands only in core (`runtime-lifecycle/01-startup-recovery-drain.adoc#unattended-upgrade`), not in the documents of the local API.

PLAN-3 (#1040) is not touched by this change.

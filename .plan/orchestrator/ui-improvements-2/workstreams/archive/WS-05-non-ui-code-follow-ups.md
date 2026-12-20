# WS-05: The non-UI code follow-ups

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-05-non-ui-code-follow-ups.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

Opened 2026-12-19 on the operator's word, at the `handle-open` run of that day. The document reviews of this epic found code that no user-interface plan owns: the launcher's report and self-check, the relay's session mode and the harness profiles, `pm-operator config check`, the catalogue acts, the start wizard's Back contract and the native-image job's proof. They were recorded as § G of `epic.md` (the register of the archived WS-02) and decided on 2026-12-17 as the content of ONE shared plan. The workstream closes when that plan has landed and its leftovers are placed.

## Scope

- In scope: `pm-exec`, `pm-relay`, the profile documents and host detection in `pm-api`, the verbs `config check` and `catalogue` of `pm-operator` with their routes in `pm-mock-runtime`, the start wizard's Back in `pm-api`, the mock and the web app, and the native-image test support.
- Out of scope: the user-interface plans of WS-01, WS-03 and WS-04; the web catalogue settings (they wait for the operator's design); the terminal client's share of C-1, C-2 and S-1 (PLAN-24, WS-04); every change in `plan-marshall-mcp` and `pm-mcp-core`.

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-30-shared-non-ui-code-follow-ups | staged | G4, G2, G1, G3 (CLI and mock), G5 and the native residue: six deliverables, the cap |

## Sequencing and Surface Notes

- One plan only. Inside it the order is the launcher first (the real runtime refuses today's launcher), then the relay, `config check`, the catalogue acts, the start wizard's Back, the native proof.
- Shared surface with other workstreams: `ConfigCommand.java`, `PmOperator.java` and the `operator.*` catalogues with PLAN-24 and PLAN-26 (WS-04); `StartView.svelte` with PLAN-3 and PLAN-11 (WS-01, WS-03); `doc/Traceability.adoc` with PLAN-27.

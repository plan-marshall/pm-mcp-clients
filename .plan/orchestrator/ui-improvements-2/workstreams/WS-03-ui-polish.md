# WS-03: The visual polish of the web app

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-03-ui-polish.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

Opened 2026-12-13 on the operator's word. The web app (`pm-web-app`) is looked at in the browser, as a person sees it, and what that shows is
fixed: one assessment of the whole UI (PLAN-1, a direct Claude Code session, no lane), and the plans that follow from it. Three items were
named by the operator before the assessment: the live/connection badge goes (PLAN-4), the list types do not separate their elements enough
(PLAN-5, with the Audit Notary web app as the visual reference), and the keyboard shortcuts are not consistent (PLAN-2, from the Audit Notary
plan `plan-12-keyboard-shortcuts`, drained from the inbox the same day).

## Scope

- In scope: what a person sees and does in `pm-web-app` — layout, density, separation, colour, motion, the keyboard; the design documents
  under `doc/design/web-app/` that state it; the Playwright specs that guard it.
- Out of scope: the engine, the daemon and the wire contract (their owners answer through the inbox), the terminal client, and the chat's held
  places (WS-01).

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-1 | launched | The visual assessment. Claude Code only: a direct session, never emitted as a lane; emitted 2026-12-13. Its findings are filed to this epic's inbox and staged as plans by `analyze`. |
| PLAN-2 | staged | Keyboard shortcuts: one registry, one help, the existing keys moved in. |
| PLAN-4 | staged | The live/connection badge is removed. |
| PLAN-5 | staged | Every list type separates its elements; inventory first. |

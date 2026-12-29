# WS-01: The chat's held places

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-01-chat-held-places.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

The chat of the planning role is built and drawn by the shared `Chat` component in the web app, and by the console in the terminal client.
Four places still hold the old hand-drawn `ChatPanel` or have no chat at all: the project setup run, the decomposition and the review of
an epic, ended work, and the places the design adds (the overview row menu and the compact plan chat). This workstream moves them onto
the shared chat and ends `ChatPanel`. It is the old WS-07 of the epic `ui-improvements`, reduced to what is still open: the client half
of ended work shipped as PLAN-260 there.

## Scope

- In scope: PLAN-3, rewritten 2026-12-29: the chat of the review, of the decomposition and of ended work, and the end of `ChatPanel`.
- Out of scope: the chat in a project's setup (it waits for the contract's owner; handed to `ui-improvements-3`), the engine, and the daemon's `.../chat` routes.
- The blocks of 2026-12-12 are gone: the addresses exist (#1030), an accepted follow-up names its entry (#924, #944), and the design questions are decided.

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-3-web-chat-held-places | staged | four deliverables; starts when PLAN-UI3-5 of `ui-improvements-3` has landed. The last plan of the epic. |

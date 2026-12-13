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

- In scope: PLAN-3 (was PLAN-193 until 2026-12-13; D1 setup chat, D2 decomposition and review chats, D3 the entry result of the accepted follow-up, D4 the two new
  places and the end of `ChatPanel`); the engine and daemon contracts they wait for; the mock-runtime steps that follow those contracts.
- Out of scope: the carried open issues (WS-02); the engine itself (`pm-mcp-core-closure` PLAN-CL-75 to CL-79, owned there) and the daemon's
  `.../chat` routes (`plan-marshall-mcp`).
- Blocks, all four standing at `8db5a475`: D1 no chat subject for the setup run; D2 no wire address for the draft and review chats; D3
  the follow-up accept returns no entry; D4 an operator design decision. The questions are filed in core as inbox item
  `ui-improvements-orchestrator-001` (landed 2026-12-12, #874); the daemon's twin is written as `briefs/daemon-chat-questions.md` (2026-12-13; neither `plan-marshall-mcp` nor `plan-marshall-documentation` has an orchestrator inbox, so it is filed as `doc/input_from_clients.adoc` in each: `plan-marshall-mcp` #135 and `plan-marshall-documentation` #239, both merged 2026-12-13).

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-3-web-chat-held-places | parked | four deliverables, each unparked on the operator's word when its block is gone; D1 first, D4 last. Shares five code files with WS-03's PLAN-6 (`MockRuntimeEngine.java`, `api/client.ts`, `EpicView`, `OverviewView`, `ProjectOnboardingView`, 2026-12-13): re-ground against PLAN-6's merge before unparking. |

envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T09:20:50Z

# What PLAN-40 leaves for `ui-improvements-3`

PLAN-40 landed as #1024, #1027 and #1031 (main `3742d47e1`); its record is `../ui-improvements-2/landings/PLAN-40.md`. No blocker, six majors. All points marked CHECKED there were read again at `f96d5aa07`. The plan named at each point is a proposal: the epic decides, and nothing was staged. A search of the staged specs on 2026-12-29 found none of these points in them.

**Majors**

1. L3-1: the terminal's overview does not follow `favourites.changed` (`OverviewFullScreenApp.java:152,1944`). Proposed: PLAN-UI3-16. Came with PLAN-40.
2. L3-2: the tab that asks for a stop loses the count and the items of the drain (`SystemView.svelte:367,374`, `runtime.ts:1896-1903`). Proposed: PLAN-UI3-12, Deliverable 2. Came with PLAN-40.
3. L3-3: a stream that comes back never reads the lifecycle, so a finished drain stays in the banner with _Stop now_ (`runtime.ts:545`). Proposed: PLAN-UI3-12, Deliverable 2.
4. L3-4: the system page ignores `reset`; an upgrade can stand at its progress and the old web app stays loaded (`SystemView.svelte:241-300`). Proposed: PLAN-UI3-12.
5. L3-6: the profiles `claude.json` and `opencode.json` map no tool call and no result of a real line, so both clients would show no tool row in a run. It needs core's answer first, because a call inside a message cannot be selected by the top-level kind. Proposed: PLAN-UI3-21, after the answer.
6. L1-1: `decision.*`, `state.*`, `report.*`, `tokens.changed` and others are on scoped streams in the catalogue, and both clients follow the runtime's stream only. Needs the contract owner's answer first; no plan proposed.

**Minors**

- PLAN-UI3-12: _Withdraw the stop_ is offered for every drain (L3-5); the cleanup page follows neither `cleanup.decided` nor `cleanup.done` (L3-7).
- PLAN-UI3-9: a `cancelled` decision is told as answered (L3-9). Nine message keys no code reads can go; `decision.outcome.withdrawn` is read and stays (L2-5).
- PLAN-UI3-20: the notice of a raised condition does not say which one (L3-10).
- PLAN-UI3-21: `credentials_file_invalid` (500, documentation #299) has no code and no text here (L2-2).
- Without a proposal: most web views ignore `reset` (L3-8); the mock does not refuse a missing required member, and three bundled events lack one (L2-1); `report.read` for several reports is not tested (L2-4); `report.unread` has no name in `pm-api`, which its work package `live-view-and-changes` brings.

**Questions to the contract's owner, not filed** (beside the four of PLAN-39 in your watches): the stream a client follows for decisions and reports; how a client learns that an item of a drain ended, since core announces `runtime.draining` once; the members the designs show and the catalogue lacks; the wire keys `pm-api` chose itself; the mapping of a call inside a message. They wait for the operator's word.

**For the order:** PLAN-40 no longer holds files, so its overlap with PLAN-UI3-4 is gone. PLAN-3 stays parked.

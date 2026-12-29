envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-28T22:14:35Z

# PLAN-UI3-9 gives up WC-220: PLAN-3 removes `ChatPanel`

Decided by the operator on 2026-12-28 ("PLAN-3 removes ChatPanel"), in the session of the epic `ui-improvements-2`.

- WC-220 (minor, "A second chat pipeline (`ChatPanel`, polling client methods) still serves a second chat on screen") stands in PLAN-UI3-9, Deliverable 7. The same work is Deliverable 4 of PLAN-3 of `ui-improvements-2`, which deletes `ChatPanel.svelte`, its test, the old chat methods of `client.ts` and the texts nothing uses any more.
- To do in `ui-improvements-3`, before PLAN-UI3-9 is emitted: take WC-220 out of Deliverable 7 with a pointer to PLAN-3 Deliverable 4, and take `pm-web-app/src/lib/components/ChatPanel.svelte` out of the Expected Surface unless another finding of the plan needs it.
- PLAN-3 is still parked, and this decision does not unpark it: `ChatPanel` stays in the code until then.
- PLAN-UI3-23 also names `ChatPanel.svelte` in its Expected Surface; nothing was decided about that.

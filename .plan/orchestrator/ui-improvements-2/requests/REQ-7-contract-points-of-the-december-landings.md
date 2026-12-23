# REQ-7: Contract points PLAN-32, PLAN-33 and PLAN-34 met and could not settle

epic: ui-improvements-2
status: DRAFTED 2026-12-23, NOT FILED. Filing needs the operator's word. Two owners: the hub (`plan-marshall-documentation`, `doc/input_from_clients.adoc`) and `pm-mcp-core` (its epic inbox).
origin: `landings/PLAN-32.md`, `landings/PLAN-33.md`, `landings/PLAN-34.md`.

Read at clients `13ac091b`, core `300bc92df`, daemon `9a9086c`, the documentation's `origin/main` of 2026-12-23. The daemon has no code for any of these yet.

## For the hub

1. **The verb of a pairing code.** Which member of the request that issues a pairing code names its verb, and what does the terminal's entry on the desktop send? The clients' specification (`01-cli-and-installer.adoc:284`) counts the entry on the desktop as `paired_by: open`; core's `web-devices.schema.json:19` says the entry issues codes "as `pair` does". The client sends a label only. Unanswered, every desktop start replaces the open code and opens a browser tab. Proposal: a member `verb` with `pair` or `open`; the entry on the desktop sends `open`, over SSH `pair`.
2. **The title on what needs the operator.** An item of needs-operator names a decision by its id only; both clients want its title in the row.
3. **The mark at the start of an epic.** The entry's `create` link accepts no `mark`, so the web writes it in a second request after the start. Either the link takes it, or the two writes are the contract.
4. **Two writes of a mark.** A write of a mark carries no version, so the last one wins without notice. Is that meant?
5. **The start of the activity stream.** From where does `…/activity/events` send: from the connect on, or from a cursor or `Last-Event-ID`? The shared design says a client reads "from a cursor". Entries between the first read and the connect can be lost otherwise. With it, the wire form of the answer of `…/activity` (the clients' `TaskActivity`) stands in no specification, and the envelope's `at` and the entry's `at` have the same name.

## For core

6. **A call id in the activity journal.** `activity-entry.schema.json` has no id that joins a `tool_result` to its `tool_call`. The clients assign it to the earliest open call of the attempt, which is wrong when calls overlap or when a line could not be mapped. Request: the id of the call on both entries.

## What waits on it

No staged plan. PLAN-35 builds what is possible without an answer. The row of PLAN-32 Deliverable 4 that shows a decision's title waits for item 2.

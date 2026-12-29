envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2
epic=ui-improvements-2
kind=finding
created=2026-12-26T17:02:01Z

R-1 is answered (the operator, 2026-12-26). Source: `01-processes-and-transport.adoc`, _The Review of a Register_ (`#register-review`), on `origin/main` of `plan-marshall-documentation` (#294); the clients' `19-actions.adoc` follows it on `main` (#992). Read both before Deliverable 4; where they differ from the spec of PLAN-39, they count.

**What changes in Deliverable 4:**

1. _Accept the remaining_ is **one request**, no longer one per item: `POST /api/v1/epics/{epic_id}/registers/{register}/actions/accept_remaining` with `items[]`, every undecided item with a proposal as the operator saw it: `item_id`, `proposal`, `version`. If one changed since, the act is refused with `conflict` and nothing is accepted.
2. The server leaves items proposed as `promote` or `move_to_watches` open and names them in `left_open[]`. So `move_to_watches` is not carried out by this act (it needs a trigger), other than the spec says. The closing line counts `left_open[]`.
3. The sentence "The routes stay as each client has them" is overtaken: the acts on an item are `POST .../registers/{register}/items/{item_id}/actions/{action}`, the end is `.../actions/finish`, reading is `GET .../registers/{register}`. Both clients and the mock leave `/epics/{epic_id}/review`.

**"Done when" of Deliverable 4 in the new form:** the one request carries every undecided item with a proposal, with its version; the closing line counts `left_open[]`; a `conflict` accepts nothing and shows the review again. The rest stays: closed dispositions with their rationale, the confirmation lists each item with its proposal, a refused drop keeps the typed reason.

Take points 1 to 3 into part 2 together, because the act has no route without them. If part 2 would pass 90 files, do 1 and 2 and the route of `accept_remaining` there, leave the other routes, and name them in the landing. No question to the operator is needed for this.

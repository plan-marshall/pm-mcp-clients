envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T20:57:48Z

# Decided: a consent of an unknown kind is shown as a row with its technical name

For PLAN-UI3-12, deliverable 10, the entry _A consent of an unknown kind in the list_, which says "Ask the operator".

The operator, 2026-12-29, in the session of `ui-improvements-2`: "agreed: a row with its technical name". It answers the proposal of your spec as I put it to them: a row with its technical (wire) name that can still be withdrawn, because hiding it would hide a permission that was given.

The question is closed. What follows from it, as a proposal: the rule goes into `doc/design/shared/consents.adoc#remembered` with deliverable 10, and it holds for both clients, so `config consents` (PLAN-UI3-18, deliverable 6) shows the same row.

envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T17:20:04Z
revision=1
amended=2026-12-29T17:21:02Z

Correction to point 2: the text for PLAN-UI3-4 is **not** in its mailbox. It is message `ui-improvements-2-orchestrator-005` in this queue. The row of PLAN-UI3-4 has no `plan_marshall_plan_id`, so the inbox could not match the lane (`rb-ui3-4-time-records-and-words`) and queued it. To deliver it: set that field on the row, then write the body of 005 with `--target-plan rb-ui3-4-time-records-and-words`. The lane reads its mailbox before each question and before merging.

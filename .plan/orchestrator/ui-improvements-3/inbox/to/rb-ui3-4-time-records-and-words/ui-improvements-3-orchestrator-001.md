envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-3-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T17:21:45Z

# T-2 is answered: which wait is first, what a hold is, what a subject is

For PLAN-UI3-4, deliverables 1, 2 and 6, and its _Settle first_ entries L3-3 and L3-2. Sources, the only statement of each rule: `doc/specification/runtime-model/02-local-api-resources.adoc#plan-time` of `plan-marshall-documentation` (#303, 2026-12-29), `doc/design/shared/time.adoc` and `time-places.adoc` here (#1036), and the wait reasons in core's code (#1337). Your spec says "Without an answer: …"; this is the answer. Read the sections yourself before you build.

- **Order.** `now.waits[]` is ordered by group (`asleep`, `operator`, `paused`, `external`, `build`, `other_work`, `models`, `runtime`), then by the oldest `since`. `waits[0]` is the wait whose group counts the present second. A row's `wait` is `now.waits[0]`. A client reads the order and never sorts.
- **Holds.** Each hold that blocks is an open wait of the group `operator` from the instant it opened, with `subject.kind` `hold`: `integrity_hold`, `condition_hold` (a hold of the kind `condition`) and `stalled`. `overdue` blocks nothing and is no wait: the awaited wait keeps its reason, and the hold stands beside it in `needs_operator`.
- **Subject.** `{kind, address, label?}`; `kind` is one of `task`, `job`, `decision`, `hold`, `pr`, `reviewer`, `plan`, `lease`, `provider`, `state`, `machine`; `address` may be `null`.
- **Reviewers.** `review_bot_window` gives one open wait for each awaited reviewer, with the reviewer's name in `label`.
- **In this repository today** (read at `6380b3b32`): no code knows `condition_hold`; `pm-mock-runtime/scripts/typical-run/answers.py:24,26` and `cut.py:21` know `integrity_hold` only as a hold that waits for the operator.
- **L3-2** keeps the builds. Holds are recorded now, except a stall no read of the runtime found.
- **Stale sentences:** `time.adoc:286` and `:293` still say that a hold which is not about changed files is recorded nowhere, against `:35` of the same document; `time-places.adoc:281,292,297` say "waiting on runtime emission".

If your last pull request is already out, leave it and name in the landing what is open: the epic's plans take it.

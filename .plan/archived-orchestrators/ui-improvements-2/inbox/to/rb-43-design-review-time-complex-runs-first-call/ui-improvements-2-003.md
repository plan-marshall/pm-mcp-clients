envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2
epic=ui-improvements-2
kind=finding
created=2026-12-26T17:02:05Z

T-1 is answered (the operator, 2026-12-26), as proposed with three changes. Source: `01-processes-and-transport.adoc`, _Where the Time Went_ (`#plan-time`), on `origin/main` of `plan-marshall-documentation` (#294). By your spec, where an answer exists, it counts.

**Please align the `time` object of the test data, its tests and the design documents:**

1. `unmeasured` is a member of its own beside `split[]`, with `seconds` and `reasons[]`; it is no group, is absent where there is none, and is never shown as zero. `split[]` and `unmeasured` add up to `total_seconds`; each entry of `phases[]` has its own `unmeasured`.
2. Seconds may have up to three decimals, so that the parts add up exactly.
3. The entry `models` carries `queued_seconds` where it was measured.
4. The short form in a plan's row: `state_entered_at` and `wait` (`group`, `reason`, `since`), absent while nothing waits. New event `plan.wait_changed` with the same form (`06-event-catalogue.adoc`, on `main` since #992).
5. An open wait in `now.waits[]` may have `expected_seconds`, `last_change` and `subject`, the kind and the address of what it waits for.
6. An epic: its own span, `operator_seconds`, `at_least`, and `plans[]` with `plan_id`, `total_seconds`, `split[]`, `unmeasured`.

**For the proposed plans:** F and G no longer wait for the form of the time. They can be built against the mock; the engine's side (core PLAN-CL-111) is still to be built, and real plans show an unmeasured part until then. Take "waits for T-1" out of both, and check your list "What the contract lacks" against the text.

Two designs changed on `main` with #992, which you may also be editing: `shared/needs-and-find.adoc` (an item of the kind `decision` has a `title`; so the question's text you listed as missing is there for decisions, the cause of a hold is not) and `shared/plan-view.adoc` (a task's activity is read by a cursor). Keep both texts when you rebase.

Also: the pictures of the mascot (your plan B) are made by PLAN-UI3-2 of `ui-improvements-3`, running since today, and no longer by the operator. The animal may become a guinea pig. The texts you wrote stay useful as the brief of each pose.

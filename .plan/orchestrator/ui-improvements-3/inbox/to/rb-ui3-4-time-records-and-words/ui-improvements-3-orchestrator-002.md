envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-3-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T20:56:12Z

# A plan that waits for something nobody recorded: `unmeasured` in `now`, in the row and in the event

For PLAN-UI3-4, deliverables 1, 2 and 6, in part 2. Part 1 (#1046) stays as it is. The only statement of the rule: `doc/specification/runtime-model/02-local-api-resources.adoc#plan-time` of `plan-marshall-documentation` (#309, `cfcf636`, decided by the operator on 2026-12-29). Read the section yourself before you build. Read here at `d4448126e`.

- **`now.unmeasured: true`** where the state waits for something no writer recorded: `waits[]` names no wait for it, and the present second counts as unmeasured. Absent otherwise. `TimeNow` has no such member.
- **The row and the event** carry the same `unmeasured: true` as their short form, so that such a plan is told apart from one that works: `ActivePlanSummary` and `PlanWaitChangedEvent`; `EventName.PLAN_WAIT_CHANGED` names three members only.
- **`unmeasured.nodes[]`**: the `node_id` of every state whose unmeasured wait has no known reason, in the plan's `time` and in each phase's; absent where there is none, and without seconds per state. `Unmeasured` has `seconds` and `reasons` only.
- **The sentence of a state** (`StateSentence`, `stateSentence.ts` and their one table of cases): without a wait it says today that the plan works. With `unmeasured: true` it says that the plan waits. `time-texts.adoc` has no sentence for that: propose one and ask the operator before you build it.
- **The specification of this repository** follows in the same pull request: the row `plan.wait_changed` in `06-event-catalogue.adoc:65`, and the mock's rule in `05-mock-runtime.adoc:77`, which compares `wait` only.
- **The mock** gets a plan whose state waits unrecorded.

No screen changes here beyond the sentence: PLAN-UI3-8 shows it in the web app, PLAN-UI3-17 in the terminal. If part 2 is already out, leave it and name in the landing what is open: those two plans take it.

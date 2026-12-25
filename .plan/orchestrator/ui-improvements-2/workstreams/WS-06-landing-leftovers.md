# WS-06: The leftovers of the landings

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-06-landing-leftovers.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

Opened 2026-12-21 on the operator's word ("cleanup, distribute, land as it fits best"). The landing analyses of PLAN-21, PLAN-22, PLAN-23, PLAN-25, PLAN-29 and PLAN-30 left majors, false claims and tests that cannot fail with no owner (`epic.md` § Open Defects G10, G12 to G17). The leftover rule places each one in a fitting staged plan (up to 8 deliverables) and, where none fits, in ONE shared plan that later leftovers fill too. This workstream holds that shared plan.

## Scope

- In scope: the terminal client's reports, runtime acts, widths and tests, the device revoke, the proof of PLAN-21's views, the two flaky `pm-operator` tests of main's CI, and the launcher's self-check of `pm-exec`, as far as no staged plan of WS-01, WS-03 or WS-04 owns them.
- Out of scope: PLAN-23's hold notice (a plan of its own once its commit is on a branch), the web leftovers (PLAN-28), the key set of PLAN-22 (PLAN-24), everything that needs the daemon owner's answer (G11), every change in `plan-marshall-mcp` and `pm-mcp-core`.

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-31-landing-leftovers-terminal-and-launcher | shipped (#915) | The shared leftover plan: PLAN-25's reports and acts (G17), the width API and the printed-width evidence (G14, G15), the revoke by id (G14), PLAN-21's proof (G10), the flaky tests (G16), the launcher's self-check (G12): six deliverables, the cap |
| PLAN-34-worker-activity-wire-form-and-web-key-tests | shipped (#942) | The second shared leftover plan, staged 2026-12-23: the activity entry in core's form in `pm-api`, the mock and both clients (G21), the web's keys pressed on the real components (G19): four deliverables |
| PLAN-35-live-activity-and-mark-leftovers | shipped (#951) | The third shared leftover plan, staged 2026-12-23: the web's live activity after a loss and the visible word of an entry's kind, the terminal's live activity, the started epic in the mock's overview (G22) |
| PLAN-38-terminal-input-secret-and-sanity-check | shipped (#957) | The fourth shared leftover plan, staged 2026-12-24: typed text is kept, the type `secret`, the highlight of the activity level, the unstable tests, the seventh phase (G25, G24, `CC-V-02`): five deliverables |
| PLAN-39-clients-follow-the-specified-contracts | staged | The fifth shared leftover plan, staged 2026-12-25: the start, the decisions, the speech role and the findings review as the specification has them, the held prompt, two names the documents already state (G26), and the command of a hold's notice with `config show --machine`: eight deliverables, the cap |
| PLAN-40-event-names-and-payloads-follow-the-catalogue | staged | The events of `pm-api`, the mock and both clients as the event catalogue has them (G27), staged 2026-12-25 on the operator's word: after PLAN-39; seven deliverables, three added the same day: the call id of an activity entry, the verb of a pairing code, what PLAN-37 left |

## Sequencing and Surface Notes

- One shared plan at a time (PLAN-31, PLAN-34, PLAN-35 and PLAN-38 shipped, PLAN-39 open; the web app is in scope since PLAN-34). Later leftovers of the same kind fill it only while it is staged; once launched, a new leftover goes to another staged plan or to a second shared plan.
- Shared surface with other workstreams: `PlanCommand.java`, `PmOperator.java`, the overview code and `doc/Traceability.adoc` with PLAN-24 and PLAN-27 (WS-04); `Launcher.java` and `NativeKernel.java` with nobody.

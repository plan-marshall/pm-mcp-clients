# WS-08: The second review of both clients

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-08-second-review.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

Opened 2026-12-25 on the operator's word: another full, visual quality review of the current UI, no code review, in all dimensions (consistency, completeness, correctness, UX, lack of bugs, ambiguity), in two plans, one for the web app in Chrome and one for the terminal client. It follows the first reviews (PLAN-1, PLAN-12, PLAN-17), whose findings most plans of this epic repaired.

## Scope

- In scope: looking at the running clients against the mock, a complete set of screenshots of each, findings, the reconciliation with the first reviews, and proposed clusters.
- Out of scope: every change of a client, a test, a design or a specification; code review; the staging of the plans that follow, which is the orchestrator's at the landing.

## Where the Results Are

- Reports: `reviews/02-second-ui-review/` and `reviews/02-second-cli-review/` in this epic's directory, written by the two plans through their own pull requests. This is an exception to the ledger's write-boundary, given by the operator for these two directories only.
- Screenshots, on the operator's machine only: `.plan/temp/02_second_ui_review` and `.plan/temp/02_second_cli_review` of the main checkout.

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-41-second-web-ui-review | running | The web app in Chrome: six deliverables, findings `WR2-` |
| PLAN-42-second-cli-review | staged | The terminal client: six deliverables, findings `CR2-`; beside PLAN-41 since 2026-12-25; compares with its report where it is there in time |

## Sequencing and Surface Notes

- Neither plan shares a file with another plan. Each pins the commit it looks at and looks again at what landed meanwhile.
- After each landing the orchestrator reads `clusters.md`, checks the blockers and majors, and stages the plans.

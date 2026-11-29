envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:30:31Z

# Candidate lesson: a pre-merge rebase onto main re-stales every head-dependent finalize verdict

- Component: plan-marshall:phase-6-finalize (merge gate / verdict-input binding)
- Suggested classification: ACTIONABLE (improvement, cost)

## Observation

An operator-approved pre-merge rebase onto main moved the head, and every head-dependent finalize verdict (simplify, both code reviews, ci-verify, automatic-review, sonar-roundtrip) went `verdict_inputs_undeclared`. The merge gate admitted the head only after a full replay of all of them. It happened twice in this run: once for a real content conflict with PLAN-135 and once for an overlap-only threshold ask with no content change on the plan's own files.

## Corrective action

When a rebase leaves the plan's own diff unchanged (patch-id stable, or only base-side files moved), verdicts whose inputs are the plan's diff should be carried forward rather than re-staled. Only the verdicts that read the merged tree (ci-verify, sonar) need re-running. At minimum, the gate should say which verdicts a rebase will invalidate before the operator approves it, so the cost is known up front.

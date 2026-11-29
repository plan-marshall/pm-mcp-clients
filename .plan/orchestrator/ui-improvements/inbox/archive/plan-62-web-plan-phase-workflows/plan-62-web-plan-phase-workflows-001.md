envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:30:20Z

# Candidate lesson: triage inline-fix commit without --step is refused by the commit gate

- Component: plan-marshall:phase-6-finalize / plan-marshall:workflow-integration-git
- Suggested classification: ACTIONABLE (bug, doc/gate contract mismatch)

## Observation

The unified-triage hook documents committing inline fixes without `--step`. The git-workflow commit gate refuses exactly that call with `no_sanction`. The run only got the fix committed by passing `--step sonar-roundtrip`.

## Corrective action

Align the two: either the triage hook's documented commit invocation names the sanctioning step (`--step {current finalize step}`), or the commit gate admits triage inline fixes under an explicit triage sanction. Today the documented path always fails on first try.

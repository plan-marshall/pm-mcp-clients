envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:30:52Z

# Candidate lesson: learned build-server timeout for `verify -pl pm-mock-runtime -am` is tighter than observed runs

- Component: plan-marshall:manage-build-server (adaptive timeout learning)
- Suggested classification: ACTIONABLE (bug), with a KNOWLEDGE fact attached (observed duration range)

## Observation

The build server's learned timeout for `verify -pl pm-mock-runtime -am` was 315 s. Observed runs of the same command took 226-339 s, so the learned value sat inside the observed spread, and a green run was killed for timing out.

## Corrective action

The learned timeout should be set from a high percentile or the observed maximum plus a safety margin, not from a mean-like value. It should also widen after a timeout kill whose run was otherwise progressing. Fact for the hints store: in this repository, `verify -pl pm-mock-runtime -am` takes about 4-6 min under load.

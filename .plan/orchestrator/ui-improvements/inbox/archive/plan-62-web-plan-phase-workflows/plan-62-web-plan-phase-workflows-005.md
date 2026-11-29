envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:31:02Z

# Candidate lesson: PLAN-135's dev/components page test times out under local parallel load

- Component: pm-web-app (src/routes/dev/components/+page.test.ts), project-local
- Suggested classification: ACTIONABLE (bug, flaky test), cross-plan: the test came from PLAN-135 on main, not from this plan

## Observation

`pm-web-app/src/routes/dev/components/+page.test.ts` has a 60 s timeout. Locally it timed out four times under parallel build load, yet it passes when run alone and passes on CI. That made local verify runs of this plan fail for reasons outside its change.

## Corrective action

Make the test independent of machine load: find what dominates its runtime (probably rendering every component in one test) and split it or cut the render cost, rather than raising the timeout further. Until then, local verify failures in this one test should be read as load-induced, not as a regression of the plan under test.

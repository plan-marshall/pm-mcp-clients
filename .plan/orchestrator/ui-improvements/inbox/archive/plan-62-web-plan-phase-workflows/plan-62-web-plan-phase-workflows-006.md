envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:31:11Z

# Candidate lesson: a triage inline fix shipped a regression that only the next full code-review round caught

- Component: plan-marshall:phase-6-finalize (unified triage inline fixes) / pm-dev-frontend:javascript (Svelte render timing)
- Suggested classification: ACTIONABLE (anti-pattern)

## Observation

A triage inline fix ("Jump to now") did a DOM lookup before the Svelte render had produced the element. Neither a test nor the fix's own verification covered that path. Only the next full code-review round found the regression. That used up the code-review loop-back budget, and an operator grant was needed to continue.

## Corrective action

An inline fix that changes UI behaviour should come with a test that exercises the changed path: here, awaiting `tick()` / the rendered condition before the lookup, asserted in a component test. It should not lean on the next review round to catch it. In Svelte, a DOM query that depends on reactive state must run after the render (`await tick()` or an action/effect), never synchronously in the handler that changed the state.

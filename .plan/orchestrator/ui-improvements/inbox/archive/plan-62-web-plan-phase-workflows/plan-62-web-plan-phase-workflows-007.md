envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:32:29Z

component=plan-marshall:phase-6-finalize
category=improvement
title=Owed architecture hint (preference-emitter): one failing Playwright spec surfaces as several Maven build-error findings

# Owed architecture hint: one failing Playwright spec surfaces as several Maven build-error findings

- Source: finalize-step-preference-emitter, plan plan-62-web-plan-phase-workflows
- Recurrence: (module=maven, finding-class="build error [other]", disposition=taken_into_account) x3 within the plan (threshold 2)
- Owed call: `architecture enrich insight --module maven` (the recorded module attribution; the hint concerns the pm-web-e2e Maven e2e build, so the orchestrator may re-target it to pm-web-e2e)

## Generalized hint (verbatim)

In the Playwright e2e build (`verify -Pe2e -pl pm-web-e2e`), a single failing spec is reported as several generic "Build error [other]" findings: npm deprecation noise, the exec-maven-plugin exit status and the run-playwright-tests failure. Triage them as one root cause by finding the failing spec in the Playwright report, and check whether that spec also fails on main before treating it as the plan's defect.

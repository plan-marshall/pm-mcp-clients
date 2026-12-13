envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=candidate-lesson
created=2026-11-28T23:32:39Z

component=plan-marshall:phase-6-finalize
category=improvement
title=Owed architecture hint (preference-emitter): pm-web-e2e reports.spec.js carries pre-existing lint warnings that fail npm run quality

# Owed architecture hint: pre-existing lint warnings in pm-web-e2e reports.spec.js fail `npm run quality`

- Source: finalize-step-preference-emitter, plan plan-62-web-plan-phase-workflows
- Recurrence: (module=npm, finding-class="lint issue in pm-web-e2e/tests/reports.spec.js", disposition=taken_into_account) x2 within the plan (threshold 2)
- Owed call: `architecture enrich insight --module npm` (the recorded module attribution; the file belongs to pm-web-e2e, so the orchestrator may re-target it there)

## Generalized hint (verbatim)

pm-web-e2e `tests/reports.spec.js` (and `tests/start.spec.js`) carry pre-existing `no-unused-vars` lint warnings, so the module's local `npm run quality` (lint plus format:check) reports them while the Maven build, which runs lint without failing on these warnings, stays green. A plan whose footprint does not touch those files should treat these findings as pre-existing rather than as its own regression.

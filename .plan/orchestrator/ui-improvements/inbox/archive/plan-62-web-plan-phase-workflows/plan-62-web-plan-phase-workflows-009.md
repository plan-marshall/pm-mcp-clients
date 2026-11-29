envelope_version=1
sender_type=plan
sender_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
kind=landing
created=2026-11-28T23:34:30Z

## What landed

plan-62-web-plan-phase-workflows shipped as #610 (merged by the merge queue as 14d728b3).

```landing-facts
schema=landing-facts/1
plan_id=plan-62-web-plan-phase-workflows
epic=ui-improvements
pr=#610
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=42986171
total_wall_seconds=106575.0
harness=claude
model=claude-opus-5-5
effort=low
plugin_version=0.1.2183
executor_version=0.1.2183
steps=finalize-step-sync-baseline:done,finalize-step-simplify:done,functional-review:done,code-review:done,architecture-refresh:done,pre-push-quality-gate:done,push:done,create-pr:done,ci-verify:done,automatic-review:done,sonar-roundtrip:done,branch-cleanup:done,lessons-capture:done,finalize-step-preference-emitter:done,record-metrics:done,finalize-step-print-phase-breakdown:done,emit-landing:done,archive-plan:pending
unresolved_review_threads=0
review_body_findings_total=3
review_body_findings_handled=3
sonar_open_new_issues=0
step.functional-review.deliverables_met=2
step.functional-review.deliverables_met_with_residuals=3
step.functional-review.deliverables_not_met=0
step.functional-review.criteria_unevidenced=0
step.code-review.blocking_count=0
step.code-review.advisory_count=6
step.code-review.rules_cited=5
step.branch-cleanup.merge_mechanism=merge_queue
step.branch-cleanup.head_binding_unconsulted=push
step.sonar-roundtrip.count_status=confirmed
```

## Residue

- Two operator-approved rebases onto main (a content conflict with PLAN-135 in runtime.ts, then an overlap-only ask on doc/design/shared/plan-view.adoc) each re-staled every head-dependent finalize verdict and forced a full replay before the merge gate admitted the head.
- The code-review loop-back budget ran out after a CodeRabbit-triage inline fix (Jump to now) introduced a scroll regression; the operator granted one extra round, which fixed it with a collapsed-ancestor test.
- Advisories carried open (not fixed in this plan): the remembered node survives a same-plan reopen; a tab=intent&node= link is dropped by the parser so the keep-tab branch is unreachable from an address; node= carries the bare node_id while navigation.adoc documents a '/'-joined path; the running-task jump scrolls the first running ancestor row; two jump paths lack a test; no before-shots for the browser record; leaf-task row clipping and the awkward en text of plan.path.jump.
- Pre-existing on main, outside this plan: the designer e2e failure (designer.spec.js:272) and the PLAN-135 /dev/components test that times out locally under parallel load.
- The mechanically computed unresolved_review_threads (0 of 8) and review_body_findings_total/handled (3/3) were measured at the landing from the PR and the findings store, since no lifecycle step records them yet.
- marshal.json is stale against the installed plan-marshall; /marshall-steward should be run.

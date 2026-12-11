<!-- GENERATED FILE — never hand-edit. Rendered from this epic's ledger (status.json, resume_anchor.md, queue/*.json) by `orchestrator regenerate-view --slug ui-improvements`. On a merge conflict in this file, do not merge it by hand: merge the source files, run `orchestrator regenerate-view --slug ui-improvements`, and `git add` the result. -->

# Queue view: UI improvements of both clients from the Claude review

## START HERE

**Resume anchor**: EMITTED, not yet started: PLAN-75 (web final verification, runbook lane; 4 free slots, R=0); the operator confirms the launch and the start. PLAN-253, 254, 255, 256 and 257 all SHIPPED (253 4 of 5 #807; 256 2 of 5 #816, the closed first attempt was #811; 257 4 of 5 #814; landings/PLAN-253.md, PLAN-256.md, PLAN-257.md). Residue is Open Defects 32 (253), 33 (256 with the lane's post-merge finding), 34 (257: one major, the runtime specification names the paused-plan timing so the client override stays redundant; one minor layer-3 defect in TuiKeyRegistry.fit); none staged. PLAN-193 parked. PLAN-24 D4 then D5 sibling runs are the operator's. Ask one per turn: whether to stage the residue of Open Defects 32, 33 and 34 (one plan or folded into the next of their area), waiver chatTarget guard, L3-12, vocabulary decision for the 22 raw elements, F5a/F5d, L3-4/L3-6, stale capture sets, PLAN-226's two majors. epic.md is about 308000 bytes: cleanup is advised (relocation_candidate_count 3). RESTART: on resume run inbox list, then land status; when PLAN-75 sends its landing, analyze, land, and emit.
**Phase**: orchestrating
**Archived**: 255 rows in queue/archive/, 255 files in plans/archive/ and 5 charters in workstreams/archive/
**Parked**:
- PLAN-193 (WS-07) — landing=landings/PLAN-193.md
**Queue** (staged, in order):
1. PLAN-75 (WS-03)

## Ordered Queue

| # | Plan | Workstream | Status | Surface (expected) | Lane |
|---|------|------------|--------|--------------------|------|
| 1 | PLAN-75 | WS-03 | staged | doc/claude_review/README.adoc; doc/claude_review/cross-cutting/analysis.adoc; doc/claude_review/ux/analysis.adoc; doc/claude_review/verification-results/verify-web-final.adoc; doc/claude_review/visual-design/analysis.adoc; pm-web-e2e/tests/mobile.spec.js; pm-web-e2e/tests/visual.spec.js | runbook |
| 2 | PLAN-193 | WS-07 | parked | pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java; pm-api/src/main/resources/messages/start.de.properties; pm-api/src/main/resources/messages/start.en.properties; pm-api/src/test/java/de/planmarshall/api/chat/ChatRoutesTest.java; pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java; pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java; pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java; pm-web-app/src/lib/api/client.test.ts; pm-web-app/src/lib/api/client.ts; pm-web-app/src/lib/chat/routes.ts; pm-web-app/src/lib/chat/store.ts; pm-web-app/src/lib/components/ChatPanel.svelte; pm-web-app/src/lib/components/ChatPanel.test.ts; pm-web-app/src/lib/components/WorkControlPanel.svelte; pm-web-app/src/lib/components/WorkControlPanel.test.ts; pm-web-app/src/lib/views/DecisionView.svelte; pm-web-app/src/lib/views/DecisionView.test.ts; pm-web-app/src/lib/views/DecompositionReviewView.svelte; pm-web-app/src/lib/views/DecompositionReviewView.test.ts; pm-web-app/src/lib/views/EpicDecompositionView.svelte; pm-web-app/src/lib/views/EpicDecompositionView.test.ts; pm-web-app/src/lib/views/EpicView.svelte; pm-web-app/src/lib/views/EpicView.test.ts; pm-web-app/src/lib/views/ProjectOnboardingView.svelte; pm-web-app/src/lib/views/ProjectOnboardingView.test.ts; pm-web-app/src/lib/views/StartView.svelte; pm-web-e2e/tests/chat.spec.js; pm-web-e2e/tests/control.spec.js; pm-web-e2e/tests/decisions.spec.js; pm-web-e2e/tests/start.spec.js; pm-web-e2e/tests/workspace.spec.js | runbook |

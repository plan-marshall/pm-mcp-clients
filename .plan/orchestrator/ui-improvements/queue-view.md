<!-- GENERATED FILE — never hand-edit. Rendered from this epic's ledger (status.json, resume_anchor.md, queue/*.json) by `orchestrator regenerate-view --slug ui-improvements`. On a merge conflict in this file, do not merge it by hand: merge the source files, run `orchestrator regenerate-view --slug ui-improvements`, and `git add` the result. -->

# Queue view: UI improvements of both clients from the Claude review

## START HERE

**Resume anchor**: NOTHING RUNNING, NOTHING STAGED: the live queue holds only PLAN-193 (parked; the operator unparks it per deliverable, D1 first). PLAN-253, 254, 255, 256, 257 and 75 all SHIPPED (PLAN-75 3 of 3, #818 be4fc460, landings/PLAN-75.md: 1 pass, 4 fail, 3 not verified). Open Defects 32 to 34 (residue of 253, 256, 257) and 35 to 39 (the four fail verdicts of PLAN-75 and its residue) wait for the operator; none staged. Ask one per turn: whether and how to stage the residue and the product work of Open Defects 32 to 39 (one web plan, one terminal plan, a documents plan), the VD-V-06 rewording, the header-attribute convention, waiver chatTarget guard, L3-12, vocabulary decision for the 22 raw elements, F5a/F5d, L3-4/L3-6, stale capture sets, PLAN-226's two majors. PLAN-24 D4 then D5 sibling runs are the operator's; VD-V-10 and T1-T5 wait on a second person. epic.md is about 315000 bytes: cleanup is advised (relocation_candidate_count 3). RESTART: on resume run inbox list, then land status.
**Phase**: orchestrating
**Archived**: 256 rows in queue/archive/, 256 files in plans/archive/ and 6 charters in workstreams/archive/
**Parked**:
- PLAN-193 (WS-07) — landing=landings/PLAN-193.md
**Queue** (staged, in order):
- (empty)

## Ordered Queue

| # | Plan | Workstream | Status | Surface (expected) | Lane |
|---|------|------------|--------|--------------------|------|
| 1 | PLAN-193 | WS-07 | parked | pm-api/src/main/java/de/planmarshall/api/chat/ChatRoutes.java; pm-api/src/main/resources/messages/start.de.properties; pm-api/src/main/resources/messages/start.en.properties; pm-api/src/test/java/de/planmarshall/api/chat/ChatRoutesTest.java; pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java; pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java; pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java; pm-web-app/src/lib/api/client.test.ts; pm-web-app/src/lib/api/client.ts; pm-web-app/src/lib/chat/routes.ts; pm-web-app/src/lib/chat/store.ts; pm-web-app/src/lib/components/ChatPanel.svelte; pm-web-app/src/lib/components/ChatPanel.test.ts; pm-web-app/src/lib/components/WorkControlPanel.svelte; pm-web-app/src/lib/components/WorkControlPanel.test.ts; pm-web-app/src/lib/views/DecisionView.svelte; pm-web-app/src/lib/views/DecisionView.test.ts; pm-web-app/src/lib/views/DecompositionReviewView.svelte; pm-web-app/src/lib/views/DecompositionReviewView.test.ts; pm-web-app/src/lib/views/EpicDecompositionView.svelte; pm-web-app/src/lib/views/EpicDecompositionView.test.ts; pm-web-app/src/lib/views/EpicView.svelte; pm-web-app/src/lib/views/EpicView.test.ts; pm-web-app/src/lib/views/ProjectOnboardingView.svelte; pm-web-app/src/lib/views/ProjectOnboardingView.test.ts; pm-web-app/src/lib/views/StartView.svelte; pm-web-e2e/tests/chat.spec.js; pm-web-e2e/tests/control.spec.js; pm-web-e2e/tests/decisions.spec.js; pm-web-e2e/tests/start.spec.js; pm-web-e2e/tests/workspace.spec.js | runbook |

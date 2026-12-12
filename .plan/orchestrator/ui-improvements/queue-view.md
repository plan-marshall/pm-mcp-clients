<!-- GENERATED FILE — never hand-edit. Rendered from this epic's ledger (status.json, resume_anchor.md, queue/*.json) by `orchestrator regenerate-view --slug ui-improvements`. On a merge conflict in this file, do not merge it by hand: merge the source files, run `orchestrator regenerate-view --slug ui-improvements`, and `git add` the result. -->

# Queue view: UI improvements of both clients from the Claude review

## START HERE

**Resume anchor**: FINALIZING 2026-12-12. PLAN-259 SHIPPED and archived (#823, landings/PLAN-259.md; residue in the register of ui-improvements-2). RUNNING: PLAN-260 (PR #824 open, 1 of N=4). STAGED, NOT emitted: PLAN-261 last-small-residues-of-the-epic (WS-03, runbook, 5 deliverables, ports 22610/22611): blocked by dependency admission until PLAN-260 lands, then the operator words the emit. PLAN-193 TRANSFERRED to ui-improvements-2. NEXT: land PLAN-260 (analyse; residue to the register of ui-improvements-2), emit PLAN-261, land it, then close this epic (close.md: no in-flight plan, freeze into history.md), archive only on the operator's word. RESTART: inbox list, then land status.
**Phase**: orchestrating
**Archived**: 259 rows in queue/archive/, 259 files in plans/archive/ and 5 charters in workstreams/archive/
**Running**:
- PLAN-260 (WS-07)
**Queue** (staged, in order):
1. PLAN-261 (WS-03)

## Ordered Queue

| # | Plan | Workstream | Status | Surface (expected) | Lane |
|---|------|------------|--------|--------------------|------|
| 1 | PLAN-260 | WS-07 | running | pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java; pm-web-app/src/lib/chat/store.test.ts; pm-web-app/src/lib/chat/store.ts; pm-web-app/src/lib/components/Chat.svelte; pm-web-app/src/lib/components/Chat.test.ts; pm-web-app/src/lib/components/WorkControlPanel.svelte; pm-web-app/src/lib/components/WorkControlPanel.test.ts; pm-web-app/src/lib/views/EpicView.svelte; pm-web-app/src/lib/views/EpicView.test.ts; pm-web-e2e/tests/chat.spec.js | runbook |
| 2 | PLAN-261 | WS-03 | staged | doc/claude_review/cross-cutting/proposals.adoc; doc/claude_review/cross-cutting/verification.adoc; doc/claude_review/use-cases/analysis.adoc; doc/claude_review/verification-results/verify-cli-presentation.adoc; doc/claude_review/verification-results/verify-web-final.adoc; doc/claude_review/verification-results/verify-web-work-views.adoc; doc/claude_review/visual-design/analysis.adoc; doc/claude_review/visual-design/verification.adoc; doc/design/terminal-client/15-overview.adoc; doc/design/terminal-client/16-plan-view.adoc; doc/design/terminal-client/24-reports.adoc; doc/design/terminal-client/25-system.adoc; pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java; pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json; pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java; pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java; pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java; pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java; pm-web-app/src/lib/components/ExternalLink.svelte; pm-web-app/src/lib/components/WorkListColumn.svelte; pm-web-app/src/lib/components/WorkListColumn.test.ts; pm-web-app/src/lib/display/projectCounts.ts; pm-web-app/src/lib/views/OverviewView.svelte; pm-web-app/src/lib/views/ProjectExplorerView.svelte; pm-web-e2e/tests/helpers/textGuard.js; pm-web-e2e/tests/text-guard.spec.js | runbook |

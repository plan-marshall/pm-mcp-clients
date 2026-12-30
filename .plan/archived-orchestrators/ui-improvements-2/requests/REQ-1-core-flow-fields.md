# REQ-1: Request to `pm-mcp-core` — the transitions of a workflow unit, and the plan's process layout

epic: ui-improvements-2
status: FILED 2026-12-14 on the operator's word, through core's epic `pm-mcp-core-closure` inbox as `ui-improvements-orchestrator-003` (kind finding), landed in core as PR #922 (`412c3b39`). Ask 1 ANSWERED 2026-12-20 by core's ADR `workflow-verify/051` (noticed 2026-12-29); asks 2 and 3 not settled here. Handed to `ui-improvements-3`. Drafted 2026-12-13.
origin: PLAN-12's design review of the process designer (`doc/claude_review/ux/designer-redesign-2026-12.adoc`, PR #836), inbox message `claude-designer-redesign-004` (cluster DR-4), decision OP-2 of the operator (2026-12-13): "file the request, build a first step meanwhile". The first step is PLAN-13.

## What the web client cannot do alone

The designer and the plan view are to draw a unit's flow: the states, what leads from one to the next, the loops, a call into a sub-workflow, and for a plan the branches it did not take
(`doc/design/web-app/process-designer.adoc`, to be changed by PLAN-13 and the plan that follows this request). The client cannot draw the edges from what the runtime serves:

- The validate answer's structure gives each state `outcomes: string[]`, display strings such as "done -> finalize.review", with no target field and no source line
  (`pm-web-app/src/lib/api/client.ts:1540-1545`, read at `9635b8dd`).
- The design forbids the client to parse the text itself: the structure is the runtime's parse, never the client's (`doc/design/web-app/process-designer.adoc:119`).
- The core AST holds what is needed, according to the review (`OutcomeTransition`, `entryBindings`, `SubWorkflowCall`, `SourceLocation`; not re-read here, the repository of the AST is `pm-mcp-core`).
- A plan layout request `GET /plans/{id}/process/layout?node=` (edges, loops marked back) is specified, its core adapter is staged as PLAN-V2-292 (`pm-mcp-core/doc/Traceability.adoc`, the line that names it), and the client has no call for it.

## The request (as PLAN-12's session worded it)

1. In the structure of the validate answer, each state gets `line` (its first line in the text, from `SourceLocation`) and `transitions: [{outcome, target}]`, where `target` is a state id or an
   exit (`{kind: "exit", name}`); each entry its bound state and the line of its binding (`entry start -> …`, from core's `entryBindings` and `SourceLocation`; the validate answer's `entries` are names only today, `pm-api/src/main/java/de/planmarshall/api/designer/WorkflowValidationResult.java`, the `Structure` record); each call its called unit id and entry. `outcomes` may stay for display. (Added after message `claude-designer-redesign-006`, the review's correction in PR #836: PLAN-13's first step shows outcomes as words and entries by name, without links; the links to a target state and to an entry's bound state wait on these fields.)
2. The plan layout request `GET /plans/{id}/process/layout` served by the core adapter (PLAN-V2-292), with the edges, the loops marked back with their run count, and the branches not taken.
3. On a plan's process node (`ProcessNode`: `node_id, title, kind, state, …, links` today, `pm-api/src/main/java/de/planmarshall/api/process/ProcessNode.java:26-38`), the workflow unit it runs and the level that unit came from (`project`, `machine`, compiled). (Added 2026-12-14 by the operator's grilling decision on PLAN-14: a plan node's _Open in the designer_ at the level it came from needs it; the client never guesses the unit from `node_id` or the title.)

## What waits on it

The client plan of cluster DR-4 (six deliverables; not staged): the model (`client.normalise`, the mock's designer scenario serving the fields), the arcs and following a transition with the
keys, one scroll for text and rail, opening a call one step down read only, the plan view's edges (`↺ ×{count}`, a branch not taken dashed), and the flow change in the placing confirmation. Deliverable 5 waits on item 2, the others on item 1. Item 3 is not part of DR-4: when core serves it, a plan node's _Open in the designer_ (dropped from PLAN-14 Deliverable 1) is staged as a deliverable of a staged plan or the leftover plan.
It is staged when core serves item 1. Until then PLAN-13 draws the rail without edges (the states in text order, the calls, the entries and exits).

## Open

- DECIDED 2026-12-14 (the operator: "File the REQ-1 changes and land the pr"): the channel is the core inbox of `pm-mcp-core-closure`, the precedent below. Kept for the record: the channel was the operator's decision. The precedent of this epic is a message to core's epic `pm-mcp-core-closure` inbox (core's item `ui-improvements-orchestrator-001`, landed in core 2026-12-12 as #874, and PLAN-6's ask), which needs a write to core's ledger and a land there: an act outside this tree, done only on the operator's word. Alternatives: a work package in `pm-mcp-core`'s `doc/plans/`, or an issue in the `pm-mcp-core` repository. There is no core epic in this store.
- The orchestrator has not read the core AST; the wording of the fields is PLAN-12's proposal and core owns it.

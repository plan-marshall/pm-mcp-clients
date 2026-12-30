envelope_version=1
sender_type=plan
sender_id=claude-designer-redesign
epic=ui-improvements-2
kind=finding
created=2026-12-13T20:53:54Z

# Finding cluster DR-4: The whole flow rail — a request to pm-mcp-core, and the client after it

Source: PLAN-12, `doc/claude_review/ux/designer-redesign-2026-12.adoc` (walked at `9635b8dd`), sections "The Agreed Design"
(`#agreed-flow` "The whole rail", "Opening a call", `#agreed-keys`, `#agreed-place`, `#agreed-plan` "Data") and "Is a Flow Drawn
Today?". Decided by the operator on 2026-12-13 (OP-2: file the request, build a first step meanwhile — the first step is DR-1;
the route of the request: in this message, for the orchestrator to file with core).

**Findings:** DE-01 (major; the arcs, following a transition, opening a call one step down), DE-02 (major; edges, loops, branches
not taken in the plan view).

**What a person sees, and why the client cannot fix it alone.** Neither the designer nor the plan view shows what leads from a
state to the next, the loops, or the branches a plan did not take. The validate answer gives each state
`outcomes: string[]` — display strings such as "done -> finalize.review" — with no target field and no line
(`pm-web-app/src/lib/api/client.ts:1540-1545`), and the client must not parse the text (`process-designer.adoc:119`). The core
AST holds what is needed (`OutcomeTransition`, `entryBindings`, `SubWorkflowCall`, `SourceLocation`). The plan layout request
`GET /plans/{id}/process/layout?node=` (edges, loops marked back) is specified, its core adapter is staged (PLAN-V2-292), and the
client has no call for it.

**The request to `pm-mcp-core` (for the orchestrator to file).**
1. In the structure of the validate answer, each state gets `line` (its first line in the text, from `SourceLocation`) and
   `transitions: [{outcome, target}]` where `target` is a state id or an exit (`{kind: "exit", name}`), each entry its bound
   state, each call its called unit id and entry. `outcomes` may stay for display.
2. The plan layout request `GET /plans/{id}/process/layout` served by the core adapter (PLAN-V2-292), with the edges, the loops
   marked back with their run count, and the branches not taken.

**The client after it (one plan, six deliverables; starts when core serves 1, deliverable 5 when core serves 2).**
1. The model — Done when: a `client.normalise` test asserts `line` and `transitions` read from the answer, and the mock runtime's
   designer scenario serves them (test-first).
2. The arcs and the follow — Done when: a `FlowRail` test asserts the spine with outcome words, the arcs with `↺ <outcome>` in
   their lanes, the selected node's transitions in brand, and `→` / `Enter` following an outcome to its target with the focus on
   it; `Alt`+`←` returns (test-first).
3. One scroll — Done when: a `ProcessDesigner` test asserts each node at its state's line (`line × line-height`) and one scroll
   container for the text and the rail (test-first).
4. Opening a call — Done when: a `ProcessDesigner` test asserts _Open_ / `O` opens the called unit read only one step down, the
   path bar names the way, _Back to …_ and Escape return to the caller with its cursor and selection (test-first).
5. The plan view's edges — Done when: a `PlanView` test asserts the layout call, the loop arc with `↺ ×{count}` and its reason,
   and a branch not taken dashed with the words "not taken" (test-first).
6. The flow change in the confirmation — Done when: a `ProcessDesigner` test asserts _What changes in the flow_ lists the states
   added and removed and the transitions moved before the text difference (test-first); `process-designer.adoc#place` and
   `plan-view-interaction.adoc` carry the rules.

**Expected surface of the client plan** (swept against the tree at `9635b8dd`; `FlowRail` is new in DR-1):
- `pm-web-app/src/lib/api/client.ts`, `pm-web-app/src/lib/api/client.normalise.test.ts`
- `pm-web-app/src/lib/components/FlowRail.svelte`, `pm-web-app/src/lib/components/FlowRail.test.ts`
- `pm-web-app/src/lib/views/ProcessDesigner.svelte`, `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- `pm-web-app/src/lib/views/PlanView.svelte`, `pm-web-app/src/lib/views/PlanView.test.ts`
- `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/DesignerRegistry.java`, `pm-mock-runtime/src/main/resources/scenarios/designer.json`
- `pm-api/src/main/resources/messages/designer.en.properties`, `pm-api/src/main/resources/messages/designer.de.properties`
- `doc/design/web-app/process-designer.adoc`, `doc/design/web-app/plan-view-interaction.adoc`

**Order.** After DR-1 (the rail exists) and after core serves the fields; nothing of the client is staged before that. The
request itself is the operator's decision, already given (2026-12-13).

**Evidence:** `W-W09-1440-en-light.png`, `W-P02-1440-en-light.png`, `W-P03-1440-en-light.png`; the decided board
`.plan/temp/designer-redesign/boards/round-2-board.png` ("First step" beside "With core's field").

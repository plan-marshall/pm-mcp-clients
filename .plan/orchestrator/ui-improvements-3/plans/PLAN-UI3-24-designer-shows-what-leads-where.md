# PLAN-UI3-24: The designer shows what leads where

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for the runbook lane, cut on 2026-12-29 on the operator's word ("create a residual plan for it or add it to the existing plans in the next epic"), from message `ui-improvements-2-orchestrator-003`.
> Sources: `doc/design/web-app/process-designer.adoc`; `.plan/archived-orchestrators/ui-improvements-2/requests/REQ-1-core-flow-fields.md`; core's ADR `workflow-verify/051` in `pm-mcp-core`, accepted 2026-12-20.

## Objective

The process designer draws the steps of a unit without the ways between them and says that the transitions follow "once the runtime sends them". Core sends them now. The rail and the outline show what leads where, and a person can follow it.

## Deliverables

1. **The fields core sends**
   - What: `WorkflowValidationResult` reads and writes, for each state, `line`, `transitions[] {outcome, target}` (a state id, or `{"kind":"exit","name"}`) and `call {unit, entry}` with an `entry` that may be missing; for each entry `name`, `state` and `line`. `outcomes` stay for display. **Today `entries` is read as a list of strings, and core sends objects:** the contract, the web client's type and the mock change together. The mock's designer scenario serves a unit with a loop, a branch, a call and two exits.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads the answer of the ADR (loop, call, exit, an entry with its state and line) and fails at `fea1e09e3`; an unknown kind of target is kept as text and refuses nothing; the mock serves the fields for each unit it validates (evidence order: `test-first`).
2. **The ways in the rail and in the outline**
   - What: As `process-designer.adoc#editor` states them: the ways the outcomes lead, each outcome of the selected step with the step it leads to, an exit with the steps it is reached from, an entry with the step it is bound to. A way can be followed with the keys and with a press, and the text follows. In the outline the main line stands in the column and the side steps are folded below the step they leave from; a unit of more than twelve steps opens there. The sentence `designer.flow.first_step` goes in both languages, and so do the sentences of the design that say "until then".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: a test each for a loop back, a branch, an exit reached from two steps and an entry bound to a step that is not the first; following a way selects its target in the rail, the outline and the text; a screen reader hears the target of each outcome; `git grep first_step` finds nothing in the clients (evidence order: `test-first`).
3. **One scroll for the text and the rail**
   - What: The selected step and its lines are on the screen together; the lookup of a state's line uses the served `line` instead of a search in the text.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: a browser test at 1440 px selects a step far down and finds it and its first line visible; two states whose names begin alike each find their own line (evidence order: `test-first`).
4. **A call opens one step down, read only**
   - What: `designer.flow.open` on a call opens the called unit at the entry the call names, read only, and the way back returns to the calling step.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: a test opens a call with and one without a named entry; Back returns to the calling unit with its step selected; a draft that was changed is asked about first, as everywhere (evidence order: `test-first`).
5. **What a placing changes in the flow**
   - What: The confirmation of _Place_ says which steps and which ways are new, gone or lead elsewhere, against the copy in force.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: a changed target, a new step and a removed exit are each named in words; an unchanged flow says so; the confirmation without a copy in force compares with nothing and says that (evidence order: `test-first`).
6. **The ways in the process of a plan**
   - What: The repeated way with its count (`×{count}`) and a branch not taken, dashed, from `GET /api/v1/plans/{plan_id}/process/layout` (`02-local-api-resources.adoc#process-layout` of the documentation) joined with the process answer by `node_id`. PLAN-UI3-7 draws the process of a plan first: only what it left is built here.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock a plan with a loop shows the count and one with a branch not taken shows it; `too_large` and an `indeterminate` change map each show their sentence; or the landing names the lines of PLAN-UI3-7 that already do it (evidence order: `test-first`).
7. **From a node of a plan into the designer**
   - What: A node of the process names the unit it comes from and the level that unit was taken from: `unit` and `unit_level` (`project`, `machine`, `default`; `02-local-api-resources.adoc`, _Node_, read at documentation `origin/main` on 2026-12-29). `pm-api` and the mock carry both, and _Open in the designer_ on a node opens that unit at that level. No client and not the mock reads `unit_level` today.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads a node with each of the three levels and one without the members; against the mock the act opens the unit at the level the node names, and it is not offered on a node without a unit (evidence order: `test-first`).

### Settle first

- Whether the daemon serves the layout request was not read. Without it deliverable 6 is built against the mock, and the landing lists it as an ask.
- _Open in the designer_ on a node of a plan (deliverable 7): where the act stands and its words are not in the design. Propose them in `process-designer.adoc` and ask the operator before they are built. The record of `pm-api` that holds a node was not looked up here: name it at the setup.
- `FlowRail` and `WorkflowValidationResults` are copied by `cui-workflow`: name each change in the landing.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 45, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The lines named here are leads,** read at `fea1e09e3`. PLAN-UI3-12 changes the designer before this plan starts: read each place again.
- What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21240`, app `21241`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: `WorkflowValidationResult.Structure` reads entries, exits, outcomes and calls as strings, without a line and a target — read at `pm-api/src/main/java/de/planmarshall/api/designer/WorkflowValidationResult.java` `:100-200` at `fea1e09e3`
- OBSERVED: core's answer carries `line`, `transitions`, `call` and entries as objects — read in ADR `workflow-verify/051` at `origin/main` of `pm-mcp-core` on 2026-12-29
- OBSERVED: the designer prints `designer.flow.first_step` — read at `pm-web-app/src/lib/views/ProcessDesigner.svelte` `:2767`
- HYPOTHESIS: PLAN-UI3-7 draws the repeated way and the branch not taken of a plan — confirm in its landing (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 45 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it.

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/designer/WorkflowValidationResult.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/designer/DesignerRecordsTest.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/message/DesignerCatalogueTest.java`
- OBSERVED: `pm-api/src/main/resources/messages/designer.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/designer.de.properties`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/DesignerRegistry.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/designer.json`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/DesignerScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/DesignerRegistryTest.java`
- OBSERVED: `pm-web-app/src/lib/components/FlowRail.svelte`
- OBSERVED: `pm-web-app/src/lib/components/FlowRail.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkflowValidationResults.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkflowValidationResults.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProcessDesigner.test.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.test.ts`
- OBSERVED: `pm-web-app/src/lib/i18n/catalogue.test.ts`
- OBSERVED: `pm-web-app/src/routes/dev/components/+page.svelte`
- OBSERVED: `pm-web-e2e/tests/designer.spec.js`
- OBSERVED: `doc/design/web-app/process-designer.adoc`
- OBSERVED: `doc/design/web-app/process-designer-texts.adoc`
- OBSERVED: `doc/design/web-app/components.adoc`
- OBSERVED: `doc/design/shared/plan-route.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/components/OutlineTree.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/typical-run.json`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-7, PLAN-UI3-12, PLAN-UI3-28, PLAN-UI3-37
- PLAN-UI3-37 brings the frontmatter of core's grammar into the designer and the mock before the flow is drawn.
- PLAN-UI3-12 repairs the designer first (its deliverables 5 to 7). PLAN-UI3-13, the last look at every view, and PLAN-UI3-3 follow this plan.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-24-designer-shows-what-leads-where.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

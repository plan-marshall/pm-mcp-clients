# PLAN-212: The Mock's Epic Cancel Ends Every Row and Clears Its Holds

epic: ui-improvements
workstream: WS-01

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's decision of the handle-open run ("1"), recorded in epic.md at the Open Defect "PLAN-183 landed" (`→ DECIDED 2026-11-29`: "a small runbook mock plan `mock-epic-cancel-rows-and-holds`"). Its source is `landings/PLAN-183.md`: L3-1 (MAJOR), L3-2 and L3-3 (minor). Grounded at `origin/main` `0dad9a66`. The decision's re-read at `5b56c508` still holds line for line.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `0dad9a66`.
> **Re-grounded 2026-12-03 at `origin/main` `99bda03b`.** Every anchor of this spec holds; the three files changed only by #644, already in the Amendment. No merged plan since (202, 203, 205, 206, 208, 222-229) touched them.
> - D1: `cancelEpicPlans :6449-6466` (`continue :6453-6455`, `removeHolds :6458`, `setRowStatus :6459`); `planEnded :6474-6478`; `rowEnded :6485-6496`; `STATUS_CANCELLED :569`.
> - D2: plan cancel arm `:6354-6362` (`removeHolds :6357`); single event published `:6377-6379`; epic `published` `:6388` and loop `:6434-6437` (the body's `:6387` and `:6436-6438` are off by 1-2); `clearHoldsOf :6836-6849`; `endPlanByHold :6787-6790`; `removeHolds :6302-6304`.
> - D3: `buildEpicActions :6086-6107` (`next` enabled `:6092`); the 409 path `:6401-6404`; `startNextEpicPlan :6506-6523` (empty return `:6509-6511`); the loader accepts an epic without `resource` (`readEpicResources :4304-4311`, state seeded `:4362-4373`).
> - Tests: `ControlScenarioTest` `Epic :272`, `cancelWithPlans :359-406` (held `:403`), `ending :138-159`, `nextPlan :411-443`, `endedPlanIsNotStarted :448-465`, helpers `:747-762`; `MockRuntimeEngineTest` builder `:166-178`, `send :115-121`, epic cancel `:1283`.
> - HYPOTHESIS 2 (an in-memory Scenario reaches the epic routes) is supported by reading the loader; confirm at D3's start.
> - PLAN-229: `pm-mock-runtime` test classes now run concurrently (`junit-platform.properties`); the two test classes hold no shared state; give each new case its own runtime or engine instance, no `@ResourceLock` needed. No new log record is added.
> - Overlaps now: PLAN-179 merged (#644); PLAN-203 and 206 merged and did not touch the engine; PLAN-140, 204 and 214 still staged (whichever merges second merges `main`).

## Objective

The mock's epic control claims more than it does. Three gaps:
- **L3-1 (MAJOR):**
- `cancelEpicPlans` (`MockRuntimeEngine.java:6449-6466`) ends every plan of the epic with its own `plan.cancelled`. But it `continue`s past a plan that already ended (`:6453-6455`) without `setRowStatus`.
- A plan ended by its own act (a plan cancel sets `controlPlanStates` to `ended`, `:6354-6362`, and never touches its epic row) therefore keeps `running`/`staged`/`paused`/`held` under an ended epic. This contradicts the method's own Javadoc ("an ended epic lists no row still to run", `:6440-6441`).
- Trigger: plan cancel on `relay-cursor-order`, then epic cancel on `relay-hardening` (`running-work#control.epic`).
- **L3-2:**
- Both cancels drop a plan's holds through `removeHolds` (`:6302-6304`; plan cancel `:6357`, epic cancel `:6458`) and publish no `hold.cleared`.
- The hold path does publish it: `endPlanByHold` → `clearHoldsOf` (`:6787-6790`, `:6836-6849`).
- A client that shows the hold never hears that it went.
- **L3-3:**
- `next` on an epic with a control state but no resource returns an empty answer from `startNextEpicPlan` (`:6506-6511`).
- The 200 then carries neither `started_plan` nor `not_started`: a success that names nothing.

The result: after an epic cancel no row of the epic shows live work, every cleared hold is announced, and `next` either starts a row, names why none starts, or is refused.

## Deliverables

1. **The epic cancel brings the row of an already-ended plan in line (L3-1)**
 - What:
 - In `cancelEpicPlans`, a plan that has ended but whose row does not show it (`planEnded` true, `rowEnded` false, `:6474-6497`) gets its row set to an ended status.
 - It gets no second `plan.cancelled`: the Javadoc's "is not told again" stays true.
 - The status is `cancelled` (`STATUS_CANCELLED`, `:569`), unless the mock records a different end for that plan; if it does, use that one and say so in the PR (HYPOTHESIS below).
 - A plan whose row already shows an end (`shipped`, `rowEnded`) keeps it, as today (`ControlScenarioTest.java:381-382`).
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `ControlScenarioTest` (nested `Epic`): on `RUNNING_WORK + "#control.epic"`:
   - a plan cancel of `relay-cursor-order`, then an epic cancel of `relay-hardening` with `with_plans: true` (reasons from `Generators`);
   - the row of `relay-cursor-order` then reads `cancelled`;
   - no row of the ended epic reads `running`, `staged`, `paused`, `pausing` or `held`;
   - the plan's event stream carries exactly one `plan.cancelled` for it, the plan cancel's.
   - It fails with the `continue` restored (evidence order: `test-first`).
 - The existing `cancelWithPlans` (`ControlScenarioTest.java:359-409`) stays green unchanged (evidence order: `none`).
2. **Every cancel that clears a hold announces it (L3-2)**
 - What:
 - The plan cancel/abandon arm of `handlePlanAction` (`:6354-6362`) and `cancelEpicPlans` (`:6458`) clear holds through `clearHoldsOf` (`:6836`) instead of `removeHolds`.
 - Both publish one `hold.cleared` (`HoldChangedEvent.EVENT_CLEARED`) per cleared hold, after the control lock is released, as `endPlanByHold` does.
 - `handlePlanAction` publishes a single `eventName`/`event` today (`:6377-6379`), so it needs a list of transitions, in the shape of `handleEpicAction`'s `published` (`:6387`, `:6436-6438`).
 - `removeHolds` goes if it has no caller left.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `ControlScenarioTest`, plan cancel: cancelling a held plan (`relay-cursor-order` on `#control.holds`, hold `H-0001`) puts one `hold.cleared` naming `H-0001` and one `plan.cancelled` on the plan's stream, and `GET …/holds` is empty. It fails with `removeHolds` restored at `:6357` (evidence order: `test-first`).
 - `ControlScenarioTest`, epic cancel with `with_plans: true` on `#control.epic`: the stream of the held `relay-cursor-order` (held per `ControlScenarioTest.java:403`) carries a `hold.cleared` for its hold. It fails with `removeHolds` restored at `:6458` (evidence order: `test-first`).
3. **`next` on an epic without rows is refused, not an empty success (L3-3)**
 - What:
 - Where the mock holds a control state but no resource for an epic (`controlEpics.get(epicId) == null`), `buildEpicActions` (`:6086-6107`) offers `next` disabled with a reason (the epic lists no row).
 - The POST then answers `409 act_not_available` with that reason, as every unavailable act does (`:6400-6404`), and `GET …/actions` shows the same.
 - Basis: the Runtime Model validates every epic act "like every operator act" (`plan-marshall-documentation` `runtime-model/01-processes-and-transport.adoc:427`). No client reads `started_plan`/`not_started`: `git grep` finds them only in the mock.
 - The empty early return (`:6509-6511`) goes or becomes unreachable.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `MockRuntimeEngineTest`: an in-memory `Scenario` with a control epic without `resource` (epic id from `Generators`), built as at `MockRuntimeEngineTest.java:166-178`.
   - `POST …/actions/next` answers `409 act_not_available` with the reason;
   - `GET …/actions` lists `next` as disabled.
   - It fails on a revert (evidence order: `test-first`).
 - `nextPlan` and `endedPlanIsNotStarted` (`ControlScenarioTest.java:411-466`) stay green (evidence order: `none`).

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-mock-runtime verify -am`;
- `./mvnw -pl pm-mock-runtime verify -Pintegration-tests -am`;
- `./mvnw -pl pm-mock-runtime verify -Pcoverage -am` (minimum 80 %);
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22120`, app port `22121` (`AGENTS.md` § Ports). The plan has no browser check; a mock it starts by hand uses these ports. An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Code standards of `CLAUDE.md`:
- Java 25;
- no generic `Exception`/`RuntimeException` in production code;
- `CuiLogger` through `LogMessages`;
- JUnit 5 only (no Mockito, PowerMock or Hamcrest);
- input test data from `Generators` with `@EnableGeneratorController`; the expected wire value (an event name, a status, an error code) stays literal;
- package-private over public. Pre-1.0: no shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:** the epic and plan control routes of `MockRuntimeEngine.java` only. The other PLAN-183 minors are not this plan's:
- L3-4 `PlanActivity` Javadoc, L3-5 the `done` leftovers, L3-6 the runtime-wide events, L3-7 `raise_scope`/`terminal_reason`;
- the untested capacity branch and `planStateOf` arms.
- A fix that changes another behaviour is reported, not made.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: `cancelEpicPlans` `continue`s past an ended plan before `setRowStatus` — read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:6449-6466` (`continue` `:6453-6455`, `setRowStatus` `:6459`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:6449-6466 cancelEpicPlans: continue at :6453-6455 when planEnded, setRowStatus(..., STATUS_CANCELLED) at :6459.
- OBSERVED: a plan cancel/abandon sets the control state `ended`, removes holds, and sets no row status — read at `MockRuntimeEngine.java:6354-6362`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:6354-6362 ACTION_CANCEL/ABANDON puts STATE_ENDED, removes pause point and holds (removeHolds), emits cancelled event; no setRowStatus.
- OBSERVED: `planEnded` is true by control state, recorded activity or row; `rowEnded` reads only the row — read at `MockRuntimeEngine.java:6474-6497`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:6474-6478 planEnded = control state ended OR planActivities ended OR rowEnded; :6485-6496 rowEnded reads only the epic row status via planStateOf.
- OBSERVED: `removeHolds` drops holds silently; `clearHoldsOf` returns `hold.cleared` payloads and `endPlanByHold` publishes them — read at `MockRuntimeEngine.java:6302-6304`, `:6787-6790`, `:6836-6849`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: removeHolds :6302-6304 removeIf silently; clearHoldsOf :6836-6848 returns hold.cleared payloads; endPlanByHold :6787-6790 publishes them via broadcastEvent(EVENT_CLEARED).
- OBSERVED: `handlePlanAction` publishes one event; `handleEpicAction` publishes a list — read at `MockRuntimeEngine.java:6377-6379`, `:6387`, `:6436-6438`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: handlePlanAction publishes one event at :6377-6379; handleEpicAction collects a published list (:6388) and broadcasts each at :6434-6436, response :6437.
- OBSERVED: `startNextEpicPlan` returns an empty answer when the epic has no resource — read at `MockRuntimeEngine.java:6506-6511`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngine.java:6506-6511 startNextEpicPlan returns the empty answer when controlEpics.get(epicId) is null.
- OBSERVED: every shipped control epic carries a `resource`, so no scenario reaches L3-3 — read in `running-work.json` and `fully-onboarded.json` (`facts.runtime.control.epics`); `readEpicResources` accepts an epic without one (`MockRuntimeEngine.java:4304-4312`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Every control.epics entry in running-work.json (resources at :1968,:2232,:2317) and fully-onboarded.json (:1884,:2187) carries resource; other control blocks have empty or no epics; readEpicResources :4304-4311 skips an epic without one.
- OBSERVED: no client reads `started_plan`/`not_started` — `git grep` over `pm-operator/src/main` and `pm-web-app/src` at `0dad9a66`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git grep for started_plan, not_started, startedPlan, notStarted in pm-operator/src/main and pm-web-app/src: only an unrelated task state 'not_started' in CompletionReportView.test.ts:499.
- OBSERVED: the tests pin the epic cancel without the ended-plan row and without `hold.cleared` — read at `pm-mock-runtime/src/test/java/de/planmarshall/mock/ControlScenarioTest.java:359-409`, `:138-158`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ControlScenarioTest.java:359-406 epic cancel asserts rows (shipped first, six cancelled) with no previously ended plan row and no hold.cleared; :138-158 plan ending asserts holds empty only.
- HYPOTHESIS: the mock records no end for a plan other than `ended`, so `cancelled` is the right row status — confirm by reading `planActivities` and the abandon arm; if refuted, use the recorded end and state it in the PR
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: recordActivityOf :2630-2638 and the abandon arm :6354-6362 treat only STATE_ENDED as an end; no other end value is recorded, so cancelled (STATUS_CANCELLED :569, mapped to ended at :12938) is the row status.
- HYPOTHESIS: an in-memory `Scenario` reaches the epic action routes in `MockRuntimeEngineTest` — confirm at D3's start; if refuted, put the test in `ControlScenarioTest` with a minimal state the loader accepts, and state why
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: MockRuntimeEngineTest reaches epic cancel only via the shipped RUNNING_WORK scenario (:1283); whether an in-memory Scenario with control epics is accepted is not shown by reading, to confirm at D3.

## Expected Surface

- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ControlScenarioTest.java` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java` — present at `0dad9a66`

## Dependencies and Sequencing

- **Depends on:** nothing that must land first. PLAN-139 shipped (#624 `e414d16b`).
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-179 (running, #644): 2, `MockRuntimeEngine.java` and `MockRuntimeEngineTest.java`. It edits the intent routes, a region disjoint from the control routes.
- PLAN-140 (staged): 1, `MockRuntimeEngine.java`.
- PLAN-203, PLAN-204, PLAN-206 (staged): 1 each, `MockRuntimeEngine.java`.
- PLAN-214 (staged with this one): 1, `MockRuntimeEngine.java` (the changes region).
- The landing message re-reads the line numbers above against the then-current `main`.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **Re-read against `788039b6`:** #644 changed `MockRuntimeEngine.java`(+test); `find`'s `ended` now reads `controlEpicStates` under `controlLock`, so an epic cancel changes what `find` answers.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-212-mock-epic-cancel-rows-and-holds.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

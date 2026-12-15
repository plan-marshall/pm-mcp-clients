# PLAN-7: The leftovers of the closed epic: one epic head count and the tests that prove less than they say

epic: ui-improvements-2
workstream: WS-02

> Staged plan spec, one shippable unit. Staged 2026-12-13 as the epic's ONE specialised leftover plan (standing rule of 2026-12-13): it takes the
> landing-analysis findings of PLAN-261 of the closed epic `ui-improvements` (inbox messages `ui-improvements-orchestrator-001` and `-002`, kind `finding`,
> drained the same day) and it is the place later leftovers of this epic go when no other staged plan works on a similar location. While it is `staged`
> it may grow to 8 deliverables by `corpus append-deliverable`; once emitted it keeps its size. This spec is SELF-SUFFICIENT. **It adds no dependency.**
> Six deliverables. Each finding below is a major, a false claim or a test that cannot fail; the minors and infos of those messages stay in the epic's
> register (`epic.md`, section E) and in the closed epic's landing record.
> Fifth grill run (2026-12-15): the epic's head stays `N running · M staged` with N strict, and the breakdown of the other states lives on the epic page only (Deliverable 1's sentence is corrected); the single source of the state vocabulary of Deliverable 2's test is named; the terminal overlaps of Deliverable 3 and the rule "PLAN-7 lands first, the terminal plans re-read it" are stated.
> Sixth pass (2026-12-15): the serial-chain prose says PLAN-11 also runs after PLAN-13.
> Seventh pass (2026-12-15): the terminal overlap rule is advisory (decision Q26): PLAN-7 lands first when staged together, the terminal plans re-read its merge, and no dependency edge is declared.

## Objective

The closed epic's last cleanup plan (PLAN-261, #827, `41ae8ba3`) made the three places that name an epic's running plans share one helper,
`runningPlanCount` (`pm-web-app/src/lib/display/projectCounts.ts`). Its landing analysis left two groups with no owner. First, the rule is not decided: the
overview's epic head counts `pausing`, `waiting_for_you` and `held` as running, while the epic page's own breakdown counts `running` strictly, so one epic
reads "2 running" on the overview and "1 running · 1 pausing" on its page, the helper's comment cites a design line that only lists states, and its test is
titled "every state of the plan vocabulary" while it covers seven. Second, three tests prove less than their names say (the fixture test never reads the
figure the web reads, the `matchMedia` restore is checked by nothing, `lastScrollKey` has no test that reddens without it). Decide the rule, put it in one
place, make the three sites and the terminal agree, and make the tests able to fail.

## Deliverables

1. **The counting sentence is decided and stated once**
   - What: **decided by the operator 2026-12-14: (a) `running` strictly** counts as running in an epic's head; every other state, an unknown one included, never counts as running. The outline does not ask again. **Clarified 2026-12-15:** the head keeps its form `N running · M staged` (`plan-overview.adoc:78`) with N strict (running only); the breakdown of the other states ("2 running · 1 pausing · 1 waiting for you") lives ONLY on the epic page (`EpicView.svelte`, `countsText`), never in a head, and no other active state is named beside the count in a head. The answer is written as ONE sentence in `doc/design/shared/plan-overview.adoc` beside lines 77, 78 and 101, and the helper's comment (`projectCounts.ts`) and the overview's comment ("the one rule all three epic rows share") are made to say what the design states and what the app decided, not that the rule is "taken from the design's words" while the cited line only lists the states.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: `plan-overview.adoc` carries one sentence stating that only `running` counts as running in an epic's head, that the head reads `N running · M staged`, and that the breakdown of the other states lives on the epic page only; the two comments name that sentence; the landing report cites the operator's decision of 2026-12-14 (evidence order: `none`).
2. **One row source, and a rule that is not a denylist on an open string**
   - What: the overview counts the project's top-level `plans` matched by `epic_id` or title (`OverviewView.svelte`), while the project explorer and the work column count the nested `epic.plans` (`ProjectExplorerView.svelte`, `WorkListColumn.svelte`); where the nested list is absent but the served count is above 0 the explorer and the column show neutral or 0. Make the three sites (and `EpicView.svelte`'s `countsText`, as far as Deliverable 1's sentence reaches it) read one row source. `NOT_RUNNING_STATES` is three states against an open string (`phase_state`), so `waiting`, `stalled`, `failed`, `aborted`, `done`, `merged`, `completed`, `shipped`, `cancelled`, `abandoned`, `handed_back` and any unknown state count as running: turn the rule into the allowlist Deliverable 1 decided (`running` only), and test it against the full state vocabulary the app knows. **The single source of that vocabulary (named now):** the test reads the keys `overview.epic.counts.*` of `pm-api/src/main/resources/messages/overview.en.properties` (waiting, staged, running, pausing, paused, shipped, cancelled, abandoned, held at HEAD, `:154-164`) and the statuses of the select in `overview.epic.status` (`:166`, which adds `handed_back` and `returned`) from the catalogue file itself, plus the plan states of the closed list of `plan-overview.adoc:77` (`running`, `pausing`, `paused`, `waiting_for_you`, `held`) and `staged`, `ended`; no list is typed into the test, and a state in none of them is the "unknown" case. Whether the real daemon fills the nested `plans` completely is unverified: say so in the landing report, never assume it.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a test fails when the nested list is absent and the top-level rows exist; `projectCounts.test.ts` covers every state the app knows by name and its title says what it covers (evidence order: `test-first`).
3. **The terminal reads the same number**
   - What: the terminal reads the server's `runningPlansCount` (`ProjectWorkLevel.java:194`, `StatusCommand.java:623`) and the server's rule is unspecified, so the two clients can differ for a pausing, held or waiting plan; the `pm-api` Javadoc of `ActiveEpicSummary` now describes the web's behaviour, which is out of place there. **Decided by the operator 2026-12-14:** the terminal derives the epic's running count by Deliverable 1's rule from the epic's own rows, which it already holds (`epic.plans()` at `ProjectWorkLevel.java:159` and `StatusCommand.java:627`, each `ActivePlanSummary` with its `phaseState`); neither client reads the served `runningPlansCount` for an epic's head. The mock serves `running_plans_count` as a static scenario value that `FixtureConsistencyTest` pins to the exactly-`running` rows, so the mock agrees. Move the divergence note out of the `pm-api` Javadoc. **Terminal overlaps and their rule (fifth grill run, 2026-12-15):** this deliverable changes `StatusCommand.java` (`:623-627`) and `ProjectWorkLevel.java` (`:159`, `:194`), which PLAN-21 (the overview and the plan view), PLAN-20, PLAN-25 and PLAN-26 also change. The rule (advisory, decision Q26): PLAN-7 lands first when staged together; the terminal plans re-read its merge. No dependency edge is declared for it, and none is added. PLAN-18 runs first and alone in the native-binary area (the build of the three native binaries), and PLAN-7 re-reads its result before its operator hunks (PLAN-18's Order says the same). `staged_plans_count` is still the served field, so the head mixes a derived and a served figure: record that, change nothing about it.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-java:javadoc
   - Done when: a terminal test with an epic whose rows are one `running`, one `pausing` and one `waiting_for_you` and a served `runningPlansCount` of 3 shows 1 running in the overview line and in `status`, and fails while the terminal reads the served field; the Javadoc of `ActiveEpicSummary` no longer describes the web (evidence order: `test-first`).
4. **The fixture test and the restore are checked by something**
   - What: `FixtureConsistencyTest` checks the `/api/v1/epics` list item against the epic resource's rows but never the project detail's `running_plans_count` (`fully-onboarded.json:216`), which is what the web reads; its name says "one running and one paused plan" and it asserts only the running count. Make it read every place the fixture counts and name what it asserts. In `WorkListColumn.test.ts` the `installMatchMedia` helper has one caller, so its start-of-case `toBe(originalMatchMedia)` cannot fail and removing the `afterEach` restore turns no test red: add the case that fails without the restore, and start the stub-installing case from a function the test itself controls.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Done when: `FixtureConsistencyTest` goes red when `fully-onboarded.json:216` says 3; a `WorkListColumn` test goes red when the `afterEach` restore is removed (evidence order: `mutation-after`).
5. **The scroll key, the row layout's keep path and the text guard**
   - What: `lastScrollKey` in `WorkListColumn.svelte` has no test that reddens when it is removed: the effect keys on `rowSignature`, the resolved open id and `$narrowLayout`, so only a change of those keys reaches it; write that case, or remove the guard and say why in the landing report. `RowLayoutTest.java:106-122` covers the `index == 0` fallback; add the case for the `index > 0` keep path (`RowLayout.java:538-542`) with several facts segments. The repeated-text rule's dangling-hint alternative in `pm-web-e2e/tests/helpers/textGuard.js:66` would flag a plural or optional suffix such as `plan(s) done` as a key hint: fix the lookbehind so it does not, while `a) b) c)` is still found, and document the narrower enumerator form in the header of the helper.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
   - Done when: a test goes red when `lastScrollKey` is removed or the landing report states why it was removed; a `RowLayoutTest` case covers the keep path; `text-guard.spec.js` passes `plan(s) done` and fails `a) b) c)` (evidence order: `test-first`).
6. **The designer mock reaches its states with goto (DE-33, from PLAN-12)**
   - What: the mock's designer states are reachable by `goto` on a running mock, not only from the scenario's start state: `DesignerRegistry.init` is called from the scenario switch and `reset`, never from `goToState`, so a `goto` to `designer.empty-catalogue`, `designer.unit-invalid` or `designer.no-project` leaves the registry as the start state seeded it. **Decided by the operator 2026-12-15:** a `goto` seeds the registry from the goto target; a RESET always returns to the START state of the scenario (never to the goto target), as it does today.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core
   - Done when: a mock test reaches each of `designer.empty-catalogue`, `designer.unit-invalid` and `designer.no-project` by `goto` on a running mock and asserts its facts; one further test covers the reset path: after a `goto` to one of those states a reset returns the registry to the scenario's START state, not to the goto target. Today the registry is seeded only from the scenario's start state (`DesignerRegistry.init` is called from the scenario switch and `reset`, not from `goToState`); after the change `init` also runs from `goToState` with the goto target, and `reset` still seeds from the start state (evidence order: `test-first`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines (the lane would stop with `named_skill_not_found`). A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins. The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`; never `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, never commit a `.mwgrc`. Adapt a guide to Svelte, never paste it, never let it add a dependency. Name the guides applied in the landing report.
- Build and test through Maven only: the module builds, `PM_MOCK_WEB_PORT=20070 PM_WEB_PORT=20071 ./mvnw -pl pm-web-e2e verify -Pe2e -am`, the full `./mvnw verify` and `./mvnw verify -Ppre-commit` at the head. Ports: mock web `20070`, app `20071` (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair).
- **No new dependency or plugin, and no new component** (a new component is the operator's decision: stop and report). Java 25, no generic `Exception`/`RuntimeException` caught or thrown in production code, JUnit 5 only, input test data from `Generators` with `@EnableGeneratorController`, contract values literal. No `{@html}` with model or engine text, no timer wait in a test. No raw `button`/`input` where the component vocabulary has the piece (`vocabularyLint`). Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- The merge rule (`CLAUDE.md`, Git Workflow): the run merges its own pull request once every review thread has a reply and is resolved, every review-body item is answered, some head has had one CodeRabbit review, the build and Sonar are green. The pull request body states thread count, resolved count and review-body items from `ci pr comments`. Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- HYPOTHESIS (read by the closing epic's orchestrator at `41ae8ba3`, not yet re-read here — verify-at-outline): `runningPlanCount` counts every state except `paused`, `staged`, `ended` as running (`projectCounts.ts:9`); the epic page's `countsText` counts `running` strictly (`EpicView.svelte:655-664`); the overview's rows come from the top-level `plans` (`OverviewView.svelte:1055-1068`), the explorer's and the column's from `epic.plans` (`ProjectExplorerView.svelte:1368`, `WorkListColumn.svelte:148,168`)
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: projectCounts.ts:9 NOT_RUNNING_STATES; EpicView.svelte:654-664; OverviewView.svelte:1055-1068; ProjectExplorerView.svelte:1368; WorkListColumn.svelte:148,168
- HYPOTHESIS (same source): `FixtureConsistencyTest.java:203-214` never reads `running_plans_count` of the project detail (`fully-onboarded.json:216`); `WorkListColumn.test.ts:285-316` and `:73-75` check the `matchMedia` restore by nothing; `RowLayoutTest.java:106-122` covers the `index == 0` path only; `textGuard.js:66` matches `plan(s)` as a key hint
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: re-read: FixtureConsistencyTest.java:203-214 never reads the project detail's running_plans_count; the matchMedia restore is checked by nothing that can fail (one installing case, WorkListColumn.test.ts:288); RowLayoutTest.java:106-122 covers the index==0 branch; textGuard.js matches plan(s) as a key hint at :66, not :55-58 and the afterEach is at :73-75: line drift only, corrected in the spec
- OBSERVED: the PLAN-261 landing record is `landings/PLAN-261.md` of the closed epic `ui-improvements` (archived with it); the inbox messages `ui-improvements-orchestrator-001` and `-002` carry its points
  - verdict: corroborated | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: landings/PLAN-261.md exists in the archived epic; the inbox messages -001 and -002 cite the landing analysis of PLAN-261 (#827)
- Verify-first clause: before Deliverable 2 re-read the three sites and the epic page at HEAD; a site the later plans of this epic changed is re-grounded, not assumed.
  - verdict: unverifiable | checked_at: 3473c98fa931088f1e5ebaba5ec0379ea8184115 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/display/projectCounts.ts`
- OBSERVED: `pm-web-app/src/lib/display/projectCounts.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- OBSERVED: `doc/design/shared/plan-overview.adoc`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/overview/ProjectWorkLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StatusCommandTest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/FixtureConsistencyTest.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java`
- OBSERVED: `pm-web-e2e/tests/helpers/textGuard.js`
- OBSERVED: `pm-web-e2e/tests/text-guard.spec.js`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/DesignerRegistry.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/DesignerRegistryTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/MockRuntimeEngineTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-5
- The two share four code files, `OverviewView.svelte`, `ProjectExplorerView.svelte`, `EpicView.svelte` and `WorkListColumn.svelte`; this plan starts after PLAN-5 has merged and re-reads it.
- Overlaps with (terminal): PLAN-20, PLAN-21, PLAN-25 and PLAN-26 on `StatusCommand.java` and `ProjectWorkLevel.java`; this plan lands first when staged together and they re-read its merge (advisory: no dependency edge is declared; Deliverable 3); PLAN-18 runs first and alone in the native-binary area.
- Overlaps with: PLAN-5, PLAN-28 and the area plans of WS-03 on `OverviewView.svelte`, `ProjectExplorerView.svelte`, `EpicView.svelte` and `WorkListColumn.svelte` (measured with `corpus cross-check` after staging; the figure is in the epic's queue annotation). It changes how rows are counted, they change how rows look: the web plans run PLAN-4, 5 and 16 as the first wave and then follow the declared edges PLAN-7, then PLAN-8 (which follows this plan), then 9, 10, 6, 11 (PLAN-28, which draws the identity marks in the views and follows PLAN-6, also touches `InboxView.svelte` and `ReportsView.svelte`), and this plan takes its hunks in the four shared files as separate hunks.
- Deliverable 1's decision was taken by the operator on 2026-12-14 (`running` strictly); nothing is asked at the outline.
- Order (the operator, 2026-12-14, aligned 2026-12-15): runs after PLAN-5 (and after the first wave) and is the head of the chain PLAN-7, 8, 9, 10, 6, 11 (11 also after 13, which PLAN-11 declares; PLAN-8 declares the dependencies PLAN-7); it no longer runs beside PLAN-5 (four code files shared with PLAN-5, below the five-file threshold: take the hunks as two, rebased on PLAN-5's merge). PLAN-13 runs after PLAN-5 and is not beside this plan. PLAN-3 is parked and outside the order.
- Adjacent to: the epic's register section E, which holds the minors and infos of the same messages and of `ui-improvements-orchestrator-003` and `-004`; a later leftover is added here with `corpus append-deliverable` while the plan is staged.

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-2/plans/PLAN-7-ui-leftovers.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates and edits NO file under `.plan/orchestrator/` other than
its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

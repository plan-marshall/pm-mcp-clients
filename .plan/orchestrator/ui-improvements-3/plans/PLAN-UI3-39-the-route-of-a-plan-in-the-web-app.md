# PLAN-UI3-39: The route of a plan in the web app, and a head that says since when

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, staged on 2027-01-01 from the landing of PLAN-UI3-7 (`landings/PLAN-UI3-7.md`), on the operator's rule for leftovers: PLAN-UI3-28, which changes the same page, is full.
> Sources: `doc/design/shared/plan-route.adoc` with `plan-route-texts.adoc` (`AGREED`), `time.adoc`, `plan-view.adoc`, `work-actions.adoc`, `doc/design/web-app/plan-view-interaction.adoc`; the decisions `DR-NN` in `.plan/archived-orchestrators/ui-improvements-2/landings/PLAN-43.md`; the findings `WR2-NNN` in `.plan/archived-orchestrators/ui-improvements-2/reviews/`. Read at `21236bb06`; nothing was run.

## Objective

#1091 repaired the small findings on the page of a plan, but not what two of its deliverables are named after: the process is still drawn in the order of the template, and the head still gives the plan's whole duration as the time of its state. After this plan the web app shows the agreed route, as the terminal does since PLAN-UI3-16, and the dialogs of pause, end and settings say what the design has them say.

## Deliverables

1. **The route**
   - What: (major) `PlanView.svelte:2630-2690` shows `FlowRail` or `OutlineTree` over the raw template; no part of `plan-route.adoc` is built. Build `#route` and `#rounds`: one line for each part of the way, the newest last; the planning phases that are over as one line; a line for each round with what was found; where the plan is stands last and open, down to the task, the question or each single wait; what follows as one line; the time in a column of its own; _All steps, in the order of the process_ one button away, which is today's view (DR-19, DR-21, DR-31). A unit of more than twelve steps is a list.
     - The fold rules are the table PLAN-UI3-16 built for the terminal, not a second set.
     - The page opens where the plan is: today a waiting child loses to its running parent, and an ended plan opens on `init` (`defaultNodeSelection`, `:1531`). `findCurrentPositionNode` is asked first; an ended plan opens at its end. What the person folded or opened stays until the position moves into another node.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: the mock's plans with no round, one round and several rounds, a waiting one and an ended one each show the lines `plan-route.adoc` draws, in both languages; a test holds that both clients fold the same nodes of the same plan; _All steps_ shows every step; at 390, 768 and 1440 px the time is never cut (evidence order: `test-first`).
2. **The head says the state first, and since when**
   - What:
     - (major) "waiting for you · for 6 h" is the plan's total duration (`:834-848`, `duration_seconds`): a plan that ran six hours and has waited five minutes says six hours. The time comes from `time.now` (`entered_at`, and `waits[].since`), the whole duration is named as such (DR-03, DR-08, DR-20). The state stands before the pull request and the phase, and _Now_ is built as `plan-view-interaction.adoc` has it.
     - WR2-008: a pausing plan says "pausing after the task" (`WorkActions.pausing_point`, `control.plan.state.pausing`), and _Start_ on it does not say that the plan had stopped.
     - _Jump to now_ opens no level (`plan-view-interaction.adoc#selection`) and is not there on an ended plan; today it opens the task and in one column the process disappears (`:2185`).
     - The head of a task says "asked by implement" for the role that does the task (`:2736`): the bare role. The test that holds the wrong text goes.
     - The steps left out have neither their line nor a mark when chosen: `.not-in-plan-node` is scoped and never reaches the `Button` (`:3884-3896`). The comma stands outside the button's name.
     - On a narrow page the head stays and process and details scroll each on their own, or the design says what is shown instead.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: a plan that ran for hours and waits for minutes gives the minutes, and an ended one how long it took; each other point has a test that fails at `21236bb06`, the one on the style by the computed style in the browser suite (evidence order: `test-first`).
3. **Pause, end and their confirmations**
   - What: what `work-actions.adoc` draws and #1091 left out:
     - WR2-124, WR2-125: the confirmation of an act on a hold names plan or file and shows the same facts as the hold, the recorded and the current size among them; ending from a hold says what ends, that the epic is told, and asks about the pull request, as the end from the menu does: one dialog for both.
     - WR2-126: the pause dialog says that the epic is told. WR2-127: an open pull request is a link, "Give a reason first" stands once.
     - WR2-123: "Tried", "recorded" and "current" are labels with a value, sizes have a unit; the act of the held state is "Unblock" / "Aufheben" there too (`control.*:21`, `byState.ts:182`), by the decision of 2026-12-27.
     - WR2-133: ending an epic from a row of the overview counts its plans by state too (`OverviewView.svelte:1899`). WR2-134: "… started" comes from the plan the panel offered, not from `started_plan`, which only the mock serves. WR2-266: the line that a plan was ended leads to the ended work.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding has a test that fails at `21236bb06` or a line in the landing that says why it is not true, in both languages (evidence order: `test-first`).
4. **Settings, the list beside the plan, and paths**
   - What: WR2-128: a row of the plan's settings without a field says why, an inherited value says from where, and the plan's state and the epic line stand there (`control.settings.epic_told`). WR2-323: the field reads "Files", not "Common files allowed: 0"; the test that asserts the old label follows. WR2-086: an opened epic that is not in the list is pinned as a plan is (`WorkListColumn.svelte:290`, `EpicView.svelte:1063`); a pinned plan does not say "staged" before its state is read (`:295`), and a failed refresh of the epic keeps the grouped column (`:103`). WR2-307: a path inside a sentence does not break in a word; "n/a" and "and/or" are no paths (`shortenMiddle.ts:16`).
     - The fixture `GET /plans/fix-relay` has `phase_entered_at` after its `as_of`.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-java:java-core, pm-dev-java:junit-core
   - Persona: plan-marshall:persona-implementer
   - Done when: each point has a test that fails at `21236bb06` (evidence order: `test-first`).

### Settle first

- **The route is the plan's first work, not its last.** PLAN-UI3-7 reported deliverables as met whose _What_ was not built, because only the listed findings were counted. Here the _What_ counts, and the landing says for each line of `plan-route.adoc#route` and `#rounds` where it is built.
- The fold table is `pm-api/src/main/resources/route/route-folds.json` (`RouteFolds`, read at `65bc43d16`). Nothing in it belongs to the terminal and no route serves it: the web app takes it at its build, as it takes the catalogues; do not copy it.
- **Rules the terminal holds in code, not in the table** (`PlanRoute`, `RouteNode`): steps not reached are always one line; a failed step shows in a finished phase however short it was; a failed step beside the running one is folded; a single step that is done has its own line; the planning phases join only as the first ones in a row; a phase begun after the present one "runs again"; entries of one phase merge by its name and the rank of their state; only waits for the operator, a build, an outside event and other work have lines; parts not in the plan are grouped by reason; an ended plan shows the phases it began. The same test of both clients covers each. One that `plan-route.adoc` contradicts is changed in both.
- The passes of a round come from `GET /plans/{id}/timeline`; its reader in `pm-api` comes with PLAN-UI3-32, and this plan builds the web app's own. `typical-run` serves phases as `init`, `running-work` as `phase init`: the title loses the word. Words: `plan.route.*` of the catalogue. States of the mock to look at: `plan.held`, `plan.paused-with-question`, `loop-back.third`, `finalize.concurrent-wait`, `machine.slept`, `ended.merged`.
- Tests that cannot fail are replaced with their part: "says pausing in the head" (passes without the repair), "names no running work when a paused plan is abandoned" (has no process tree), and the checks of WR2-081, 304, 306, 367, 128 and 378 that only match the text of a stylesheet.
- Not here: the unit of a step with its link into the designer (WR2-084) is PLAN-UI3-24, deliverable 7; the contract has both members. The way from a hold to the timeline waits for the timeline's design.
- `plan-view.adoc:48` says that the head of a plan shows phase and role together; no role is passed there. The sentence follows what is built.

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 60, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `21236bb06`, before PLAN-UI3-16 and PLAN-UI3-37 landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21390`, app `21391`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: that no part of the route is built, the order of `defaultNodeSelection` and the source of the head's time, read again by the orchestrator at `21236bb06`, not run
- HYPOTHESIS: the other points were read by sub-agents only; confirm each at its place (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 60 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- OBSERVED: `pm-web-app/src/lib/views/PlanView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/PlanView.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/FlowRail.svelte`
- OBSERVED: `pm-web-app/src/lib/components/OutlineTree.svelte`
- OBSERVED: `pm-web-app/src/lib/components/OutlineTree.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkControlPanel.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/HoldResolutionModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- OBSERVED: `pm-web-app/src/lib/components/PlanSettingsModal.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- OBSERVED: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- OBSERVED: `pm-web-app/src/lib/views/EpicView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/OverviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/utils/shortenMiddle.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/PlanIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EpicIntentPanel.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/utils/processNode.ts`
- HYPOTHESIS: `pm-web-app/src/lib/actions/byState.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/typical-run.json`
- HYPOTHESIS: `pm-web-e2e/tests/plan-view.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/control.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/work-list.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/theme-readability.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `doc/design/web-app/plan-view-interaction.adoc`
- HYPOTHESIS: `doc/design/shared/plan-view.adoc`
- HYPOTHESIS: `doc/design/shared/plan-route.adoc`
- HYPOTHESIS: `doc/design/shared/work-actions.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-7, PLAN-UI3-16, PLAN-UI3-37
- PLAN-UI3-16 builds the fold table, PLAN-UI3-37 repairs the acts on a hold in the same panel. PLAN-UI3-28 follows this plan, so that its audit findings are repaired in the page that stays.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-39-the-route-of-a-plan-in-the-web-app.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

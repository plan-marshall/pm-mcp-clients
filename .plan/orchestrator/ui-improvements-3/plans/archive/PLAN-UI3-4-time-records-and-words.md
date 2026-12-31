# PLAN-UI3-4: The foundation: the time of a plan on the wire, its words, and a mock that tells the truth

epic: ui-improvements-3
workstream: WS-04

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The agreed design shows where the time of a plan goes, but neither client reads it: the open waits stand only in `GET /api/v1/plans/{id}`, which no client calls. This plan builds the records, the words and the test data once, so that the web app and the terminal can then be built side by side without writing the same files. No screen changes except where a wrong value is corrected.

## Deliverables

1. **The records of the time**
   - What: In `pm-api`, read with the streaming parser: the plan's resource with `time` (`now` with `waits[]`, `split[]`, `unmeasured`, `reasons[]`, `phases[]`), the short form of a row (`state_entered_at`, `wait`), the time of an epic and of a completion report, as `02-local-api-resources.adoc#plan-time` of the documentation states them. Figures may have three decimals. An unknown group, reason or kind of `subject` is kept as text and never refused.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
2. **The words of the time, once for both clients**
   - What: The keys of `time-texts.adoc` in the area `common`, `en` and `de`, their order and signs; the keys both clients use in `overview`, `epic_view`, `reports` and `plan_view`. This is the agreed exception to the rule that a key comes with its screen: the two client plans follow at once. The sentence of a plan's state is derived in Java and in TypeScript: one table of cases as test data holds both to the same result.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
3. **Why a step was left out**
   - What: `PruneReason` knows three reasons, the design thirteen (`plan-route-texts.adoc`), and `typical-run` already serves others. All thirteen are read, with their words.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
4. **What waits has a title, a review's item its disposition**
   - What: `NeedsOperatorItem` carries the `title` of a decision (N-1). A review's item is read by `disposition`, not `state`, in `pm-api`, the web client and the mock (L3-1 of PLAN-39); against a real runtime the web app shows no open item today. The five review items of the two scenarios follow.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
5. **A task's activity page by page**
   - What: `TaskActivity` gets `next_cursor` and `has_more`, `gap_count` goes; the mock pages and opens the stream at the same cursor (A-1). Both clients read further pages; their screens stay as they are.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
6. **The mock and the test helper**
   - What: The fall-through of `handleCompletionRoute` is limited to the routes of the state, so `reports.empty` and `reports.completion-*` answer 404 (L3-5 of PLAN-43). The epic's token figures of `typical-run` are filled in the generator, and the scenario is written again by it. The overlay that served `time` beside the records goes. `scenarioMockFetch.ts` serves the routes of a state.
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - The mock loads and sends an event without a member the catalogue requires, although `05-mock-runtime.adoc:75` refuses it (`ScenarioLoader.java:1265`); three bundled events lack one (`running-work.json:5255,7288`, `reports-and-system.json:3227`). It refuses them, and the three are completed.
     - "One `report.read` for all reports of a marking" is tested with one report only (`ReportsScenarioTest.java:128`): the test takes several.
     - The branch coverage of `pm-api` stood at 0.72 to 0.73 against the gate of 0.80, and no workflow here names the profile `coverage`. Measure first with `./mvnw verify -Pcoverage -pl pm-api -am`. Below the gate, the records this plan changes get their missing tests; what is still missing then goes into the landing with its figure.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
7. **The records of a role at its usage limit and of a plan's changes by commit**
   - What: Follow-ups 5 and 7 of the T3 Code comparison (#1028), the part both clients need. A task held by the usage limit of its harness: record, reset time, the words of the harness as untrusted text, and `common.time.state.usage_limit` (`time-texts.adoc`, `plan-view.adoc`, _A Leaf_); `RoleSummaryResource` carries only `startFailureGuardHeld`. A plan's commits and one commit's files: `plan-view.adoc#by-commit` and `02-local-api-resources.adoc#plan-commits` of the documentation, with the keys `plan.changes.commit.*`; `PlanChangesRoutes` answers the whole change only. No screen changes here: PLAN-UI3-7 shows both in the web app, PLAN-UI3-16 in the terminal.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, pm-dev-frontend:javascript
   - Persona: plan-marshall:persona-implementer
   - Done when: a contract test reads each new member and an answer without it; the mock serves a role at its limit with the reset time and the words of the harness, and a plan with several commits, with one, and with a commit a rebase replaced; a commit's files differ from the whole's (evidence order: `test-first`).

### Settle first

- Decided by the operator on 2026-12-27: the German word for a plan the person paused is "pausiert", no longer "angehalten". `time-texts.adoc` and `time.adoc` follow here, and so does `state.plan.paused`.
- The words for unmeasured time that comes from builds and holds without a record (L3-2 of PLAN-43's landing): two more reasons in `time-texts.adoc`, in the pattern of the ones there.
- How a row says that a plan is held when its first open wait is another one (L3-3). Asked in `ui-improvements-orchestrator-010` of core and T-2 of the documentation. Without an answer: the row's own `phase_state` says held, and the time is the one of the hold's record.
- **Two spellings of one wire field** in `client.ts` (`state` and `lifecycle_state`, `project` and `project_id`, three shapes of the reports answer, `heap_*` and `memory_*`): where only the mock or a test writes the second one, both follow the contract and the second reading goes (question 7 of the web code audit, 2026-12-28; `reviews/2026-12-27-web-code/report.md`). What a runtime may still send stays and is named in the landing.
- `scenarioMockFetch.ts` moved to `pm-web-app/src/lib/test/` with PLAN-UI3-5 (#1034). `RoleSummaryResource` also carries `qualificationState`.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 80, deliverable 7 included. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21040`, app `21041`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
  - verdict: corroborated | checked_at: fea1e09e3 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: premises read by a read-only leaf at fea1e09e3 on 2026-12-29; scenarioMockFetch.ts has moved, the surface is corrected
- HYPOTHESIS: the pull request stays at about 75 files — confirm by counting at the setup (verify-at-outline)
- HYPOTHESIS: a real runtime will serve the members of the time as `02-local-api-resources.adoc#plan-time` states them; the engine's side is not built yet — confirm at `origin/main` of `plan-marshall-documentation` (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/overview/ActivePlanSummary.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/overview/ActiveEpicSummary.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/control/EpicResource.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/report/PlanCompletionReport.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/display/Display.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/process/PruneReason.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorItem.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/control/ReviewItemResource.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/process/TaskActivity.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/overview/OverviewRecordsTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/control/ControlResourcesTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/report/ReportRecordsTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/contract/NullableContractTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/display/DisplayTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/process/ProcessTreeTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/overview/NeedsAndFindContractTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/control/ReviewResourceTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/TypicalRunTimeTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/TypicalRunScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/TypicalRunFiguresTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/RunningWorkScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/EpicViewScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/PlanViewScenarioTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/typical-run.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- HYPOTHESIS: `pm-mock-runtime/scripts/typical-run/typical_run.py`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- OBSERVED: `pm-web-app/src/lib/test/scenarioMockFetch.ts`
- OBSERVED: `pm-web-app/src/lib/test/scenarioMockFetch.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/FindingsReviewModal.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reviewProposal.ts`
- HYPOTHESIS: `pm-web-app/src/lib/utils/reviewProposal.test.ts`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/WorkerActivityStream.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `doc/design/shared/time.adoc`
- HYPOTHESIS: `doc/design/shared/time-texts.adoc`
- HYPOTHESIS: `doc/design/shared/time-places.adoc`
- HYPOTHESIS: `doc/design/shared/plan-route-texts.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/resource/RoleSummaryResource.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/resource/HarnessRolesResourcesTest.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/changes/PlanChangesRoutes.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/changes/PlanChanges.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/changes/PlanChangesCaptured.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/changes/PlanChangesAnswer.java`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/changes/PlanChangesContractTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/PlanChangesScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioLoader.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/scenario/ScenarioLoaderTest.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/ReportsScenarioTest.java`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`

## Dependencies and Sequencing

- Depends on: none
- Starts after PLAN-40 of `ui-improvements-2` has landed: that plan renames events, adds `plan.wait_changed` and changes the mock engine and the same scenarios. The line above cannot name a plan of another epic. PLAN-UI3-7, -8, -9, -16 and -17 build on this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-4-time-records-and-words.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

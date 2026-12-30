# PLAN-UI3-8: Where the time went: running work, epics, ended work and the report

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for the runbook lane, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Plans F and G of the design review for the web app: every list says how long a plan waits and for whom, an epic says how many plans wait for the person, and the report says where the time went. Joined with the findings on the same four views.

## Deliverables

1. **The parts of the time**
   - What: One bar and one list of parts, with the colours and signs of `time.adoc`, light and dark, "not measured" among them, never as zero. The page of components shows them.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
2. **Running work, what waits, the project's page**
   - What: The state's own time first (DR-02, DR-04, DR-06, DR-08, DR-41). Lists react to `plan.wait_changed`. The question of a decision leads its row.
   - Findings:
     - WR2-066 (minor): /overview?group=epic, the epic's row: The epic row says only "1 running · 3 staged".
     - WR2-068 (minor): /overview, nothing runs; ended work of a project with nothing ended: One grey sentence in the list column, the rest of the page blank: no figure, no title, no act.
     - WR2-078 (minor): Running work, a plan off track: "off track: repeating" has an amber dot like a state and stands beside "● running": two dots in one row, amber elsewhere means that something waits.
     - WR2-105 (minor): /overview, first read: While the list of projects is read, the page has only its title "Running work".
     - WR2-093 (minor): Epic, plan rows: The plan that can start says only "staged"; the paused plan does not say by whom.
     - WR2-289 (polish): find panel, empty field: The hint is cut: "Ein Teil einer Kennung oder eines Titels, oder eir".
     - WR2-293 (polish): Running work, Alongside: A side job says its state twice: "landing CI failure · failed" and "● failed"; "removing 2 moved documents from git · running" and "● running".
     - WR2-314 (polish): Running work, filter with matches: "relay" gives "2 matches", but four rows stay: the two side jobs under "Alongside" do not contain the word.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **The head of a plan and its step**
   - What: Each open wait with the time it may take and its last change; the parts one step deeper (DR-03, DR-04, DR-13).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
4. **Epics**
   - What: What waits for the person, the epic's own duration, in how much of it a plan waited, a time in each row, "at least" once a plan was deleted (DR-17).
   - Findings:
     - WR2-091 (minor): /epics/relay-hardening?open=plan:…: The plan named in the address is not opened and nothing says so.
     - WR2-095 (minor): /epics/platform-setup: An epic without workstreams says "Nothing matches the filter." with no filter on the page.
     - WR2-096 (minor): Epic, tokens per plan: Open, the split shows 120 k and 1.40 M under a total of "≥ 3.86 M" and does not say which plans are missing.
     - WR2-308 (polish): Head of an epic: "Next plan: relay-reconnect-metrics" stands twice, as text and right below as button.
     - WR2-309 (polish): Head of the epic relay-hardening: Its acts stand below the head at the left; those of the other epics and of plans stand at the right of the title.
     - WR2-310 (polish): /epics/relay-hardening?tab=landings: "Landings alongside the epic" is glued to the rule above, the sentence about the missing analysis to the box above.
     - WR2-313 (polish): Epic, tab Intent, "Sources": The sources are two lines "2 documents" and "1 issue": how many, not which, and no link.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Ended work**
   - What: Whole titles and labelled rows on narrow windows, the way back, and a filter that says what it searched.
   - Findings:
     - WR2-003 (major): /overview?mode=ended, the table of ended work: At 1440 the last column reads "Completion repo".
     - WR2-100 (minor): /overview, a plan ends while it is open: The ended plan stays in the list with "!
     - WR2-102 (minor): /overview?mode=ended, filter: "4 matches" stands beside "page 1 of 3".
     - WR2-103 (minor): /overview?mode=ended: Nothing on the page of ended work leads back to the running work of the project: no Up, no switch where "Ended work" was pressed.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **The report**
   - What: The section _Time_ (DR-14), the parts of each phase, the answer below each question, and one form for tables, moments and tokens.
   - Findings:
     - WR2-024 (major): completion report, section Decisions: The list shows the question but never the answer: "Q-011 Withdraw the plan?
     - WR2-025 (major): completion report, Tokens: Tables break inside words and figures: "Co/ver/ag/e", "1 not me/as/ure/d", "3 nich/t gem/ess/en", "≥ 1 / k out)", at 1440 beside a plan too ("Abdecku/ng").
     - WR2-229 (minor): completion report of a failed plan: The state in the head is a red dot with the word "ended" / "beendet"; that it failed is said by colour only.
     - WR2-360 (polish): completion report, Tokens: Three forms for the same kind of figure: phases in mono type without a head row, roles and models in a table in the normal type, waste in mono again and larger.
     - WR2-362 (polish): an opened completion report: When a report opens, its title stands in a drawn box ("fix-relay" in violet); on the page that does not exist the box is blue.
     - WR2-385 (polish): The title of a report is framed as the page loads: The name of the plan at the head of the report stands in a violet frame, although nobody has touched a key.
     - WR2-227 (minor): completion report of a plan without deliverables: A plan that has ended says "no deliverables yet" / "noch keine Liefergegenstände", as if some could still come.
     - WR2-224 (minor): completion report, Tokens, "Show raw components": Under "execute" stands "input NaN M · cache read NaN M · cache write NaN M · output NaN M · reasoning NaN M", in German "Eingabe NaN Mio.
     - WR2-225 (minor): completion report, German words: Between German labels stand English codes: "Pick transport (delegated)", "2 tasks", "retryable 1 · stall 1", "returned with findings 1", "their worker was…
     - WR2-379 (polish): a worker and its model: The same kind of worker is "implement · claude sonnet · attempt 1" on the plan, "implementer / claude / sonnet-4.5" in three columns on System and "implementer cla…
     - WR2-328 (polish): what the role knows: "as of 12:00:00", "Stand 20:35:12": the only times of the app with seconds beside times like "16:02".
     - WR2-359 (polish): /reports, time of a report: Every row says "2 months ago", though the reports are hours and a day apart.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

### Settle first

- **PLAN-UI3-4 has built the records, the mock and the words** (#1046, #1065, #1070, read at `0488d4c84`): which wait is first, the hold reasons, and `unmeasured` in `now`, in a plan's row, in `plan.wait_changed` and in `nodes[]`. The sentence stands ready in `stateSentence.ts` (one table of cases with Java, `state-sentence-cases.json`), and nothing calls it yet. Still to do here: `ActivePlanSummary` in `client.ts` reads neither `wait` nor `state_entered_at` nor `unmeasured`, and nothing handles `plan.wait_changed`. The web app shows a plan with `unmeasured` as waiting, never as working, and names the states with the unmeasured time.
- From the landing of PLAN-UI3-4, settled by the orchestrator on 2026-12-30:
  - A recorded wait that is open speaks before one nobody recorded, as built. `time.adoc:168` ("the one whose part counts the present second … never disagree") gets this exception, and so does the Javadoc of `StateSentence`.
  - An unknown `phase_state` together with a wait of an unknown group builds the key `state.plan.<phase_state>` unchecked, so a raw key would be shown (`StateSentence.java:97`, `stateSentence.ts:143`). Both say `plan-marshall works` with the wait's time then; the table of cases gets the combination, and those with `unmeasured` it lacks (a hold wait, an unknown group, a known decision).
  - `time-places.adoc` names `state_entered_at` and `wait` as the members of a row in every table and never `unmeasured`: it follows. `time-texts.adoc:16` ties `common.time.unrecorded.hold` to `integrity_hold` and `condition_hold`, but only a stall can lack a record (`time.adoc`, _A hold_): it names `stalled`, and the key's words follow in both languages.
  - `PlanWaitChangedEvent` keeps `wait` as an untyped map, the row as `OpenWait`: the event takes the same record, and its tests use reasons of the contract.
- `overview.epic.waits.held` differs from the design and `overview.epic.waits.unreadable` stands in no document any more (from the document review, open at `2319826aa`): the first follows, the second goes, in both clients.
- The epic's row (minor 4 of PLAN-43's landing): `state_entered_at` and `wait` as in a project's answer, and nothing where they are not served.
- `total_seconds` of an ended item is not served: that column stays out, and `overview.ended.col.ended` keeps its short text until it is served (`time-texts.adoc:291` says so then).
- Since PLAN-UI3-6 the rows of an epic are `RowLink` with a `detail` line (test ids `epic-row-*`), and `WorkListColumn` has neither a width nor a media query of its own.

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall:runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 75, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21080`, app `21081`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the size is as the Standing Constraints estimate it: about 75 files — confirm by counting at the setup (verify-at-outline)
- HYPOTHESIS: a real runtime will serve the members of the time as `02-local-api-resources.adoc#plan-time` states them; the engine's side is not built yet — confirm at `origin/main` of `plan-marshall-documentation` (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OverviewView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/InboxView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ProjectExplorerView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/EpicView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/CompletionReportView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PlanView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/ReportsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SystemView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/NodeNarrative.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/NodeNarrative.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkListColumn.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/DataTable.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/DataTable.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/EmptyState.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/EmptyState.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/Chat.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/refreshEvents.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/refreshEvents.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/epicEvents.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/epicEvents.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/planEvents.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.normalise.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/format.ts`
- HYPOTHESIS: `pm-web-app/src/lib/display/format.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/icons/uiIcons.ts`
- HYPOTHESIS: `pm-web-app/src/lib/icons/uiIcons.test.ts`
- HYPOTHESIS: `pm-web-app/src/styles/tokens.css`
- HYPOTHESIS: `pm-web-app/src/styles/tokens.test.ts`
- HYPOTHESIS: `pm-web-app/src/routes/dev/components/+page.svelte`
- HYPOTHESIS: `pm-web-app/src/routes/dev/components/+page.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- HYPOTHESIS: `pm-web-e2e/tests/overview.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/epic-view.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/reports.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/inbox.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/data-table.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/theme-readability.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- OBSERVED: `doc/design/shared/time-texts.adoc`
- OBSERVED: `doc/design/shared/time.adoc`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/PlanWaitChangedEvent.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/time/StateSentence.java`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/test/resources/time/state-sentence-cases.json`
- OBSERVED: `pm-web-app/src/lib/display/stateSentence.ts`
- HYPOTHESIS: `doc/design/shared/time-places.adoc`
- HYPOTHESIS: `doc/design/shared/epic-view.adoc`
- HYPOTHESIS: `doc/design/shared/plan-overview.adoc`
- HYPOTHESIS: `doc/design/shared/completion-report.adoc`
- HYPOTHESIS: `doc/design/web-app/view-layouts.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-7, PLAN-UI3-9, PLAN-UI3-12, PLAN-UI3-28
- The code audit's findings are in PLAN-UI3-30, which follows.
- The timeline (plan G, 4) is not in it: it needs a design first.

## Hand-Off Command

```text
/plan-marshall:runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-8-time-in-lists-epics-and-reports.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

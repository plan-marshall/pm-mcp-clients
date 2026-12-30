# PLAN-UI3-17: Where the time went: epics, reports, system and cleanup in the terminal

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Plans F and G of the design review for the terminal, joined with the findings on epics, reports, system and cleanup.

## Deliverables

1. **Lists**
   - What: State and time in the overview, `needs`, `status`, the console and the header (DR-04, DR-06, DR-08, DR-11).
   - Findings:
     - CR2-395 (polish): A held plan is announced as 1 held
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **The time of a plan**
   - What: The key `w`, `plan --time`, and `plan --time --json`, which prints the plan's time as it is served (DR-13, DR-18).
   - Findings:
     - CR2-387 (polish): The token split changes the unit inside its bracket
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Epics**
   - What: What waits for the person, the epic's own duration, a time in each row, the settings of an epic, tokens that name what they add up (DR-17).
   - Findings:
     - CR2-056 (minor): The head of an epic leaves out what the design puts there
     - CR2-058 (minor): "Tokens" is heading, line and sum at once
     - CR2-147 (minor): No screen lists an epic's settings
     - CR2-149 (minor): The printed epic head counts three needs and names none
     - CR2-150 (minor): Printed epic view leaves decided facts out
     - CR2-151 (minor): Option --all shows nothing more
     - CR2-152 (minor): Token block lists 1.52 M of 3.86 M without a word
     - CR2-366 (polish): The kind epic stays lower case on German screens
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **The report**
   - What: The section of the time with its dates, once; each decision and each own call on a line of its own; the line of the change (DR-14, DR-15, DR-38).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
5. **The list of reports and what was found**
   - What: Every report can be reached, widths follow the content, a result says where it is; `reports open` marks a report without a detail as read no longer.
   - Findings:
     - CR2-098 (minor): Find results lack the place and the matched number
     - CR2-283 (minor): Two unread reports are counted but cannot be reached full screen
     - CR2-284 (minor): The older page offers "read --all", which marks the first page
     - CR2-285 (minor): A report's subject is cut although there is room
     - CR2-390 (polish): After marking a report read, head and list count differently
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **System and cleanup**
   - What: The view follows its grouping, a cause that is not swallowed, cleanup shows all it deletes, how long things are kept and its next act.
   - Findings:
     - CR2-038 (major): The cleanup job lists only the plans of all it will delete
     - CR2-271 (minor): A system view that failed to load names no cause and offers keys that do nothing
     - CR2-275 (minor): Cleanup prints raw step names in both languages
     - CR2-287 (minor): The printed cleanup job names no next act and no durations
     - CR2-288 (minor): Ignoring the job counts 3 items of 20
     - CR2-289 (minor): A project's cleanup durations do not say which are its own
     - CR2-291 (minor): The lifecycle state scrolls away before it can be read
     - CR2-391 (polish): A listing warns "This acts on the whole job"
     - CR2-392 (polish): Stop asks in plain type, restart and upgrade in bold
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - An item line of the cleanup is printed in fixed columns (`CleanupCommand.java:1104-1113`), and only its mark moves to a second line. Whether a long German title still fits 80 columns was not run: look first.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

7. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-154 (minor): A held plan is drawn with the sign of a paused one
     - CC-159 (minor): Five `clean` methods with five results
     - CC-160 (minor): The pull request number, the unmeasured tasks, a need's scope and a worker's row are each formatted twice
     - CC-165 (minor): The epic view reads a landing's analysis out of the text of an event
     - CC-188 (polish): Printed columns are padded by `String.length()` and `%-Ns`, not by the display width the module computes
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
8. **A disk that is almost full, and `reports unread`**
   - What: Follow-ups 3 and 4 of the T3 Code comparison (#1028), the terminal's part: `04-console.adoc` (`disk_short`, `operator.console.badge.disk_short`), `system.adoc`, `reports.adoc#undo-read`, `24-reports.adoc`. Also `kit_refused` (#1041): badge and notice in `04-console.adoc`, group _This machine_ in `15-overview.adoc`. The kinds, the route, the event and the mock come from PLAN-UI3-12.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock's scenario with a short disk: the notice, the badge in both numbers and the way to `system`, gone when the disk recovers; `reports read` prints the command that takes it back with the ids it read, and `reports unread` makes exactly those unread; a list open in the console follows `report.unread` (evidence order: `test-first`).
9. **Consents to updates: the upgrade and its reports**
   - What: the terminal's part of #1044 (`system.adoc#upgrade-remember`, `reports.adoc#kinds`). `runtime upgrade` offers _don't ask again_ beside its confirmation and sends `remember: true` (`RuntimeCommand.executeUpgrade` sends `when` and `version` only); without `check_updates` it says `system.upgrade.remember_needs_check`. The list of reports shows `kit.updated` and `system.upgraded`. The transcript `25-system.adoc#t-upgrade` has no such answer yet: #1044 changed the shared design only, so its form is written here first. The kinds, the texts and the mock come from PLAN-UI3-12.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock, an upgrade confirmed with _don't ask again_ leaves `install_release` in `config consents`, and one confirmed without it leaves nothing; both reports and the failed upgrade with its reason stand in `reports` in both languages (evidence order: `test-first`).

### Settle first

- **Upgrading without a dialogue** (`--no-input`, `--now`): whether an option may remember the consent is not designed. Until it is, only the dialogue remembers it.
- The arguments of `kit.updated` and `system.upgraded`, and `remember`, are the contract's since documentation #314. A cleanup that another client decides while the choice is open ends it with the line without a name (`26-cleanup.adoc:167`, #1062); the words come from PLAN-UI3-12.
- Workers in the system view are busy, idle **or waiting on a harness's usage limit, with its reset time** (UC-SYS-2, documentation #303); `system.adoc#workers` knows the first two only and gets the line in the same change, in the words of `common.time.state.usage_limit`. The record and its mock come from PLAN-UI3-4. The design comes with PLAN-UI3-12.
- A plan that waits for something nobody recorded (documentation #309, `02-local-api-resources.adoc#plan-time`; also sent to the running PLAN-UI3-4): `now`, a plan's row and `plan.wait_changed` carry `unmeasured: true`, and the unmeasured part names its states in `nodes[]`. The terminal shows such a plan as waiting, never as working, and the states with the unmeasured time. The members, the mock and the sentence come from PLAN-UI3-4, else from PLAN-UI3-8.
- `total_seconds` of an ended item is not served: that column stays out.
- The unit of a token figure (CR2-387) is a rule of `pm-api`, so the web app's texts are checked with it.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 75, about 85 with deliverable 7, about 90 with deliverable 8 and about 95 with deliverable 9: then 7 to 9 are a pull request of their own. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21170`, app `21171`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 75 files — confirm by counting at the setup (verify-at-outline)
- HYPOTHESIS: a real runtime will serve the members of the time as `02-local-api-resources.adoc#plan-time` states them; the engine's side is not built yet — confirm at `origin/main` of `plan-marshall-documentation` (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/NeedsListSession.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/overview/FindMatch.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/report/TokenFormat.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorActs.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/NeedsCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EpicCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EpicViewFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ReportsCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ReportsFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/CleanupCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SystemFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/FindCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/json/ListingJsonSchemaTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/control-epic.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/status.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-reports-system.txt`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/epic_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/15-overview.adoc`
- HYPOTHESIS: `doc/design/terminal-client/16-plan-view.adoc`
- HYPOTHESIS: `doc/design/terminal-client/24-reports.adoc`
- HYPOTHESIS: `doc/design/terminal-client/25-system.adoc`
- HYPOTHESIS: `doc/design/terminal-client/26-cleanup.adoc`
- HYPOTHESIS: `doc/design/shared/epic-view.adoc`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-12, PLAN-UI3-16
- PLAN-UI3-12 brings the need `disk_short`, the route `reports/unread`, the event `report.unread` and their mock (its deliverables 8 and 9), and the consents to and reports of updates (its deliverable 10).
- The timeline (plan G, 5) is not in it: it needs a design first.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-17-time-epics-reports-and-system.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

# PLAN-UI3-32: A full-screen view that lives, what the code audit found, and changes by commit

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

A full-screen view redraws cleanly, stops once at Ctrl+Z, says when a key was refused and what happened when it closes, and the terminal shows a plan's changes by commit. Cut out of PLAN-UI3-16 and PLAN-UI3-20 on 2026-12-30.

## Deliverables

1. **A view that lives**
   - What: It redraws without leftovers, keeps its place when the window changes, shows one line with the size it needs when that is too small, and says at its end what happened meanwhile, also that the connection was lost.
   - Findings:
     - CR2-080 (minor): A reversed cell stays at the right edge after moving
     - CR2-290 (minor): System view by role keeps a model line of the old grouping
     - CR2-327 (minor): A change of the window size moves the selection to another entry
     - CR2-345 (polish): Below the smallest size an open view goes on without its counts
     - CR2-280 (minor): Reports does not open in a narrow window, and the reason is cut off
     - CR2-095 (minor): After a lost connection the closing line says nothing arrived
     - CR2-096 (minor): The closing line does not say which decision arrived
     - CR2-099 (minor): Footer keys are not bold
     - CR2-114 (minor): Two selection bars stand on the screen while the menu is open
     - CR2-346 (polish): The sign for what needs you is not bold
     - CR2-357 (polish): The watched plan looks like a finished print
     - CR2-348 (polish): The sign ! is red for a failed landing and yellow elsewhere
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - (major) The overview does not follow `favourites.changed` (`OverviewFullScreenApp.java:152-156,1944-1948`): when the web app changes the favourites, the open list stays as it was.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-005 (major): `plan <id> --watch`, `--tokens` and `--components` are parsed and change nothing that is printed
     - CC-043 (major): By reading: one Ctrl+Z runs the suspend twice on the system terminal, so that after `fg` the process stops again
     - CC-044 (major): By reading: an escape sequence the key map does not know is not swallowed, its tail is replayed as keys of the level
     - CC-045 (major): The full-screen view reads only the first page of what waits and counts all pages
     - CC-047 (major): From the `projects` root the header never carries the counts
     - CC-048 (major): `Enter` on a node that waits leaves the view and prints the questions instead of opening the decision
     - CC-049 (major): Nine keys end in silence when the runtime refuses or cannot be reached
     - CC-050 (major): "Ended today" calls every plan that was not merged "failed"
     - CC-051 (major): "Ended today" is ordered by project, not by the time of the end
     - CC-135 (minor): The suspend handler and the loop both write the terminal: a frame can be drawn on the normal screen while the process is about to stop
     - CC-136 (minor): `suspendFor` enters the alternate screen again when the dialogue threw
     - CC-137 (minor): Keys are bound in three places beside the registry, and the registry's arrow triggers are glyphs, not keys
     - CC-138 (minor): The display width is computed by five hand-written loops in three classes (and three more outside the package)
     - CC-139 (minor): The filter bar waits 20 ms for the rest of an escape sequence, the levels 100 ms
     - CC-140 (minor): The header draws a breadcrumb that fits without removing control sequences
     - CC-141 (minor): A failed `/bin/kill` marks the loop thread interrupted and is otherwise silent
     - CC-142 (minor): `run()` checks only the size; the caller that passes a refused verdict would enter the alternate screen
     - CC-143 (minor): The header's longest wait is never computed or handed to the frame
     - CC-144 (minor): `systemBanner` and `systemBannerFromEvent` are written by three threads without a guard
     - CC-145 (minor): A parse failure on a reading thread ends the thread, and the header keeps saying connected
     - CC-146 (minor): `applyRefreshedData` reads the view stack from the stream and recovery threads outside the monitor
     - CC-147 (minor): The notice buffer stays active while a dialogue of the view runs
     - CC-149 (minor): `E` on an overview row that names no project opens the first project's ended work
     - CC-150 (minor): The completion level's footer offers `Enter open`, and `Enter` does nothing there
     - CC-151 (minor): The system level follows `Work` and `p` differently from the design
     - CC-153 (minor): `redrawSoon` raises `WINCH` into whatever handler is installed
     - CC-155 (minor): The head of an ended plan prints the wire word of its outcome
     - CC-156 (minor): Width, truncation, wrapping and padding computed beside `TuiLayout`
     - CC-157 (minor): The folded need group row is laid out by hand, with a width that depends on the language
     - CC-158 (minor): One state is turned into a sign, a role and a word in parallel switches that already differ
     - CC-162 (minor): A value outside a closed list is printed as the wire sent it
     - CC-163 (minor): The language is decided by a string test in three places
     - CC-164 (minor): The explorer's menu writes its keys by hand beside the registry
     - CC-166 (minor): The tokens by phase overwrite each other under one title, and every part carries the total's floor
     - CC-167 (minor): `ChangesLevel` guards one of its five fields and reads that one three times in a call
     - CC-201 (polish): `run` hands an unavailable terminal to the driver, which checks the size alone
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
3. **The changes of a plan by commit, and a task that waits for a usage limit**
   - What: Follow-ups 5 and 7 of the T3 Code comparison (#1028), the terminal's part: `plan-view.adoc#by-commit` and _A Leaf_ there; for `roles list` `02-operator-channel.adoc`. Records, words and mock come from the last deliverable of PLAN-UI3-4.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: `c` opens the choice and is absent with one commit; `plan <id> --changes --commit <sha>` prints that commit alone; a commit a rebase replaced returns to all changes and says so; a task at the usage limit names the harness and the time without `!`; `roles list` names the limit with its reset time (evidence order: `test-first`).
4. **Six tests that can fail by chance**
   - What: Met by the landing of PLAN-UI3-10, read at `0210c599f`, not run. `PmConsoleBehaviourTest.java:774` (`aLockedRefreshGivesUpWithinTheBound`) needs the first status read within 300 ms, and would stay green over a blocking `lock()`: a bound of its own, and an assertion tight enough to see it. `StartDialogueTest.java:327` types before the prompt stands: it types after it is shown. `AnswerLosesNothingTest.java:564`, `:573` demand that no thread of the whole JVM has a name other classes use at the same time: they look at their own threads only. Three more, read at `65bc43d16`: `UnixSocketHttpClientTest.waitsWithoutALimit` (`:240-275`) counts a request before the handler of `/silent` is sure to have counted it: it awaits a latch the handler counts down. `OperatorDialogueAndCommandRolesTest.needsCommandCarriesRoles` uses the real clock: a fixed one. `ChatStreamFollowerTest.ctrlCStillInterrupts` failed on Java 27: find the cause first.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: the first test fails when `tryLock` is replaced by `lock`, shown once and put back; none of the six depends on the load of the machine or on another class (evidence order: `test-first`).
5. **What PLAN-UI3-16 left** (`landings/PLAN-UI3-16.md`, read at `65bc43d16`, not run)
   - What:
     - (major) The head of a page gives way in the wrong place: `TuiLayout.headLine` (`:626`) fits sentence and time into what the command on the right leaves. `time.adoc:174` and `:306` say that a long name is cut and a time never is. At 80 columns a long plan id with `answer <scope>/<id>` (`PlanFactsReader.java:196`) cuts the time. The command gives way first.
     - (major) A need whose act opens a view ends on "Press any key" although nothing was printed: `openNeedsItemAct` (`OverviewFullScreenApp.java:1870`) runs `plan <id>` and `system` as a printing dialogue, and `suspendFor` waits after `q`. A verb that opened a view returns at once (`15-overview.adoc:48`).
     - (minor) The passes through the rounds of a plan are not shown (CR2-112). #1100 left them out because "nothing serves them"; `GET /plans/{id}/timeline` does (`02-local-api-resources.adoc#timeline-resource`), and `typical-run.json` has the entries. `pm-api` has no reader of it: this plan adds one, which reads page by page. What the route of a plan draws of it is in `plan-route.adoc#rounds`.
     - (minor) A refused act shows the first line of the refusal only; cause and way out are covered by the view (`OverviewFullScreenApp.java:1451`). With no project the explorer's message can still be selected (`ProjectsExplorerLevel.java:133`, CR2-352): `TuiRow.message`. A plan that is held or waits, and that no need names, stands in no band (`ProjectsOverviewLevel.java:801`, CR2-215).
     - (minor) The help of `plan --depth` says "(default 3)"; the default is the fold table (`operator.*.properties`, `PlanCommand.java:159`). A merged entry ranks failed above done (`RouteNode.java:108`): show by a test whether that can hide a phase that ended well. Two holds that block at once can mix the text of one with the time of the other. `pausing now` reads "after the phase" in a row of the overview. `geaendert` shifts a row by one cell in ASCII. Suggested commands for ids that need quoting are wrong (`ActionSupport.openOn`, `OverviewFormatting`, `status --project`). Two rules are held twice: `FindCommand.opening` and `PlanPrint.opening`, `askedIn` and `OverviewFormatting`.
     - (minor) The links in a head have no test at `ProjectsOverviewLevel:916`, `ProjectWorkLevel:272`, `EpicViewLevel:478` and `:582`. The mock's loader refuses a malformed instant at `projects[].last_activity_at` only (`ScenarioLoader.java:1790`); the clients read the times of plans and epics tolerantly, so a broken scenario loads in silence. `TuiScreenDriver.java:807` reads the terminal without a time limit.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: at 80 columns, in both languages, a head with a plan id of 40 characters and a command shows sentence and time whole; `q` in a view opened from a need is the only key until the overview stands again, and an act that printed still waits for one; a plan with three rounds shows each pass from the mock's timeline, also where it has a second page; each other point has a test that fails at `65bc43d16`, or a line in the landing that says why none can (evidence order: `test-first`).

### Settle first

- From the landing of PLAN-UI3-4, read at `0488d4c84`: a refused further page of a task's activity opens nothing and says nothing (`OverviewFullScreenApp.java:3797,3965`): the view says it, as for a refused first page. The stream reconnects at the position of the first read (`:2319`) and reads every page again: it goes on after the last entry held. A test reads a second page in the full screen. How many entries gave way comes from PLAN-UI3-28; what a commit without a deliverable shows is settled there.

- Changes by commit: a commit that is none of the plan's is refused with `target_not_found`, no longer `not_found` (documentation #304); so a client notices that a rebase replaced the chosen commit.
- Since PLAN-UI3-14 every prompt goes through `ChoicePrompt` and `StartPrompt`, with one end for every dialogue: `q` or the end of the input 3, Ctrl+C 130. Build no second form.

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 80, one pull request; above 90, deliverables 1 and 2 are the first part. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21320`, app `21321`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review (deliverable 1)
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the findings of the code audit — read at `fbf90c2ef`, not run; confirm at the lines each finding names (verify-at-outline)
- HYPOTHESIS: the six tests of deliverable 4 can fail by chance — read at `0210c599f` and `65bc43d16`, not run (verify-at-outline)
- OBSERVED: the two majors of deliverable 5, the route of the timeline and the help of `--depth` — read again by the orchestrator at `65bc43d16`, not run; the other points were read by sub-agents only
  - verdict: corroborated | checked_at: 65bc43d16 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: TuiLayout.java:626; OverviewFullScreenApp.java:1870 with TuiScreenDriver.suspendFor; PlanCommand.java:159
- HYPOTHESIS: the pull request stays at about 80 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreen.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RolesCommand.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiScreenDriverTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiViewStackTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/OverviewFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewFormattingTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/planview/ChangesLevelTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/overview/SnapshotRecoveryTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/RolesCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleBehaviourTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/AnswerLosesNothingTest.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/terminal-client/15-overview.adoc`
- HYPOTHESIS: `doc/design/terminal-client/16-plan-view.adoc`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/plan-view.transcript`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/overview/ChangeSize.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/SnapshotRecovery.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/ActivityLines.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/ChangesLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerActions.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanFactsReader.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanHead.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanRoute.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/RouteNode.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanPrint.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/projects/ProjectsExplorerLevelTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/OperatorDialogueAndCommandRolesTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ChatStreamFollowerTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/http/UnixSocketHttpClientTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioLoader.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-16
- The same four classes carry overview, plan and lists: PLAN-UI3-17 follows this plan.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-32-full-screen-views-live-and-audit.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

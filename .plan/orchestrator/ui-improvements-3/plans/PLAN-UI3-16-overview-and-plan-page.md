# PLAN-UI3-16: The overview, and the page of a plan: its state and its process

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Plan D of the design review joined with the findings on the overview: the head of a plan stays above its route and says what it does and since when, the route folds what is done, and the overview shows everything that waits, readable at 80 columns.

## Deliverables

1. **The overview never starts a runtime**
   - What: The repeated reading after a lost connection reads an epic with start on demand (`WorkActionsClient.epic`): it reads without starting, proven by a test that fails today. A malformed time does not end the recovery, and a read that never answers is given up (points 1 and 2 of PLAN-27's landing).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each statement above has a test that fails before the change and passes after it; what no test can show is named in the landing; the documents of the design say what is built (evidence order: `test-first`).
2. **Message rows, bands and the filter**
   - What: A message is a kind of row that cannot be selected. The filter finds what a band leaves out and shows that it is on; bands use the whole height, count needs only and number once; the epics' plans are among what runs.
   - Findings:
     - CR2-003 (major): At 120 columns the filter leaves out needs behind "9 more"
     - CR2-059 (minor): Typing a filter and an applied filter look the same
     - CR2-060 (minor): A filter without a match leaves an empty screen without a word
     - CR2-061 (minor): Half the needs are hidden while half the screen is empty
     - CR2-062 (minor): The selection starts on a heading instead of the first need
     - CR2-065 (minor): "7 more" stands for 14 hidden needs when a group is unfolded
     - CR2-066 (minor): An unfolded group shows the numbers 1 to 4 twice
     - CR2-068 (minor): Key ! only selects a row instead of opening what waits
     - CR2-073 (minor): Plans that run inside an epic are missing from Runs now
     - CR2-075 (minor): Without any project the overview proposes a plan that cannot start
     - CR2-082 (minor): The empty overview is one cut line drawn as a selected row
     - CR2-085 (minor): A project view without plans is blank and says nothing
     - CR2-100 (minor): Group names of the overview are not bold at 80 columns
     - CR2-168 (minor): The explorer's header lacks the counts
     - CR2-215 (minor): A plan that waits for you is in no band
     - CR2-352 (polish): Views with only a message select it and offer Enter
     - CR2-369 (polish): The count of enrolled projects includes a released one
     - CR2-049 (minor): plans --by epic shows the same screen as plans
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Each need can be read and acted on**
   - What: A hold, a decision and a command each open their own dialogue; a machine's need has a subject; a verb started from the view waits before the view returns.
   - Findings:
     - CR2-004 (major): What an act prints is covered by the view at once
     - CR2-008 (major): Enter on a held plan's waiting step answers "No open questions."
     - CR2-018 (major): Needs in the epic view name the command just typed
     - CR2-064 (minor): The same number names different needs in two lists
     - CR2-067 (minor): Clean up and Renew carry their command in the id column
     - CR2-026 (major): An act refused in the project list gives no visible answer
     - CR2-081 (minor): Key a does nothing on a running plan of the overview
     - CR2-083 (minor): The refusal in the status row runs two sentences together
     - CR2-084 (minor): plans --project prints "Nothing runs" and leaves out that it means one project
     - CR2-076 (minor): A landing row names its kind twice at 80 columns
     - CR2-053 (minor): Aborted and cancelled are both `abgebrochen` in German
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **The head of a plan and its route**
   - What: As `plan-route.adoc`: the head stays (DR-09, DR-12), what is done is folded, one row for each phase, all steps can be reached (DR-22, DR-31), several waits on a line each (DR-07, DR-10), the words of the web app (DR-25, DR-26). `plan --print` writes the folded route, `--all` every step (DR-32).
   - Findings:
     - CR2-055 (minor): Plan and epic heads repeat or replace the title
     - CR2-057 (minor): A token floor does not say what is not measured
     - CR2-001 (major): --tokens and --components print the plain tree and no breakdown
     - CR2-002 (major): Tokens that were not measured are printed as 0
     - CR2-108 (minor): A pausing plan reads as running
     - CR2-351 (polish): Selecting the plan's head doubles the path and leaves a stray cell
     - CR2-112 (minor): A step never shows when its earlier runs began and ended
     - CR2-072 (minor): The off-track plan is not marked at 80 columns
     - CR2-074 (minor): The off-track signal is the first thing cut from a task
     - CR2-338 (polish): German details line at 120 loses the pull request
     - CR2-077 (minor): German outcome merged is cut on wide screens with room
     - CR2-088 (minor): German print translates a command that must be typed as it is
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **An ended plan**
   - What: Its outcome, its end and its report, and only what still works; ended work without a project and with its older entries.
   - Findings:
     - CR2-009 (major): An ended plan hides its outcome, its end and its report
     - CR2-109 (minor): An ended plan offers Pause and End the plan
     - CR2-051 (minor): plans --ended without a project shows the running overview
     - CR2-052 (minor): Ended work does not say that older entries exist
     - CR2-054 (minor): Ended work at 80 hides why a plan was stopped
     - CR2-339 (polish): "Nothing in all has ended yet." is no sentence
     - CR2-203 (minor): Key E does nothing in project list and system view
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **Details of a task and a change**
   - What: One path in every place, figures before the cut path, only what the row could not hold.
   - Findings:
     - CR2-110 (minor): Activity and changes name their place differently from the plan view
     - CR2-113 (minor): An opened activity entry is repeated as if it were another
     - CR2-106 (minor): At 60 columns the unplanned mark of a changed file is cut
     - CR2-349 (polish): Rows of the changes are not in columns
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
7. **A view that lives**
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

8. **What the code audit found in these files**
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
     - CC-129 (minor): The dialogues count characters where the views count cells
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
9. **The changes of a plan by commit, and a task that waits for a usage limit**
   - What: Follow-ups 5 and 7 of the T3 Code comparison (#1028), the terminal's part: `plan-view.adoc#by-commit` and _A Leaf_ there; for `roles list` `02-operator-channel.adoc`. Records, words and mock come from the last deliverable of PLAN-UI3-4.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: `c` opens the choice and is absent with one commit; `plan <id> --changes --commit <sha>` prints that commit alone; a commit a rebase replaced returns to all changes and says so; a task at the usage limit names the harness and the time without `!`; `roles list` names the limit with its reset time (evidence order: `test-first`).

### Settle first

- Changes by commit: a commit that is none of the plan's is refused with `target_not_found`, no longer `not_found` (documentation #304); so a client notices that a rebase replaced the chosen commit.
- Since PLAN-UI3-14 every prompt goes through `ChoicePrompt` and `StartPrompt`, with one end for every dialogue: `q` or the end of the input 3, Ctrl+C 130. Build no second form.
- Below 100 columns an ended plan shows its reason in the row, as `plan-overview.adoc:149` draws it (CR2-054).
- "off track" stands in the state column at 80 columns and in a task's row (CR2-072, CR2-074): one sentence in `15-overview.adoc` and `16-plan-view.adoc`.
- `! aufgehalten, wartet auf dich` needs 30 columns, the design gives 29.
- The key reads `! what needs you` / `! was dich braucht`.
- The fold rules of the route stand in one table the web app follows too.
- **A fold stays** until the person opens it or the position moves into another node; `.` opens the position again. `16-plan-view.adoc` says so.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 75, and about 93 with deliverable 8: then deliverable 8 is a pull request of its own, and deliverable 9 (about 6 files more) goes with it. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21160`, app `21161`. Never stop or reuse a process this worktree did not start.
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

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/SnapshotRecovery.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/http/UnixSocketHttpClient.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/WorkerActivityLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/ChangesLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNoticeBuffer.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreen.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/Style.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/LoadRefusal.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/process/ProcessTree.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/overview/SnapshotRecoveryTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/OverviewFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewLevelTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/planview/PlanViewFormattingTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanViewCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiScreenDriverTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiViewStackTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/RowLayoutTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/overview/BackKeyContractTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/overview/NeedColumnsTest.java`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/plan-view.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-work.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/baseline.txt`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/plan_view.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/15-overview.adoc`
- HYPOTHESIS: `doc/design/terminal-client/16-plan-view.adoc`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/shared/plan-overview.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/overview/ChangeSize.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/ActivityLines.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerActions.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportRoles.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/planview/ChangesLevelTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/RolesCommand.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/RolesCommandTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-4, PLAN-UI3-15
- Overview, plan and lists go through the same four classes, so nothing else in the terminal changes them at the same time.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-16-overview-and-plan-page.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

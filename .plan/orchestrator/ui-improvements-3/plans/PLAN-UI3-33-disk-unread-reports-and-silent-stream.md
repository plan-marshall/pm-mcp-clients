# PLAN-UI3-33: A disk that is almost full, reports made unread, updates, and a silent stream in the terminal

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, divided from its first plan on 2026-12-30 on the operator's word ("at most 6 deliverables (sof-cap). If necessary create additional plan").
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The terminal says when the disk runs short, takes _read_ back, remembers the consent to an update, and replaces an event stream that fell silent. Cut out of PLAN-UI3-17 and PLAN-UI3-20 on 2026-12-30.

## Deliverables

1. **A disk that is almost full, and `reports unread`**
   - What: Follow-ups 3 and 4 of the T3 Code comparison (#1028), the terminal's part: `04-console.adoc` (`disk_short`, `operator.console.badge.disk_short`), `system.adoc`, `reports.adoc#undo-read`, `24-reports.adoc`. Also `kit_refused` (#1041): badge and notice in `04-console.adoc`, group _This machine_ in `15-overview.adoc`. The kinds, the route, the event and the mock come from PLAN-UI3-12.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock's scenario with a short disk: the notice, the badge in both numbers and the way to `system`, gone when the disk recovers; `reports read` prints the command that takes it back with the ids it read, and `reports unread` makes exactly those unread; a list open in the console follows `report.unread` (evidence order: `test-first`).
2. **Consents to updates: the upgrade and its reports**
   - What: the terminal's part of #1044 (`system.adoc#upgrade-remember`, `reports.adoc#kinds`). `runtime upgrade` offers _don't ask again_ beside its confirmation and sends `remember: true` (`RuntimeCommand.executeUpgrade` sends `when` and `version` only); without `check_updates` it says `system.upgrade.remember_needs_check`. The list of reports shows `kit.updated` and `system.upgraded`. The transcript `25-system.adoc#t-upgrade` has no such answer yet: #1044 changed the shared design only, so its form is written here first. The kinds, the texts and the mock come from PLAN-UI3-12 (part 1, #1075, landed). `reports open` of a `system.upgraded` report opens the system view: its detail is `/api/v1/system`, which has no id, so `detailArgs` (`ReportsCommand.java:517`) refuses it as a path no verb shows. Beside it: `rememberConsent` (`RuntimeCommand.java:652`) sends revision 0 when the settings cannot be read; the write is refused and ends the run, so the check the operator just agreed to does not run, though the comment says "best-effort". The check runs, and one line says that the consent was not remembered.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: against the mock, an upgrade confirmed with _don't ask again_ leaves `install_release` in `config consents`, and one confirmed without it leaves nothing; both reports and the failed upgrade with its reason stand in `reports` in both languages, and `reports open` of the upgrade's report shows the system view and marks it read (evidence order: `test-first`).
3. **The console replaces a stream that fell silent**
   - What: Follow-up 1 of the T3 Code comparison (#1028), the console's half: `03-web-app.adoc`, _Live updates_, last sentence, by the same bound as the web app. The keep-alive of the mock and its silent scenario come from PLAN-UI3-29.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: with a fixed clock a stream without a byte is replaced after the bound with its last event id, and one with comment lines only is not; no notice is shown twice after it (evidence order: `test-first`).
4. **What the code audit found in these files**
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
5. **The recording limit of the local speech model on the check line**
   - What: Task 2 of `doc/plans/voice-local-limit.adoc`, the terminal's part: `onboarding-steps-4-7.adoc#speech`, with the text `onboard.roles.speech.limit`, which exists. The record and the mock's two models come from PLAN-UI3-29 (its deliverable 6).
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: against the slow model of the mock the check line names the longest recording in time, in both languages; the fast model shows none (evidence order: `test-first`).

### Settle first

- **Upgrading without a dialogue** (`--no-input`, `--now`): whether an option may remember the consent is not designed. Until it is, only the dialogue remembers it.
- The arguments of `kit.updated` and `system.upgraded`, and `remember`, are the contract's since documentation #314. A cleanup that another client decides while the choice is open ends it with the line without a name (`26-cleanup.adoc:167`, #1062); the words come from PLAN-UI3-12.

## Standing Constraints

- **Runner (the operator, 2027-01-01):** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 55, one pull request. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21330`, app `21331`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- HYPOTHESIS: the findings of the code audit — read at `fbf90c2ef`, not run; confirm at the lines each finding names (verify-at-outline) (deliverable 4)
- HYPOTHESIS: the pull request stays at about 55 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemLevel.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/http/SseReader.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleEventsTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleBehaviourTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ReportsCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ReportsFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SystemFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EpicViewFullScreenTest.java`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/04-console.adoc`
- HYPOTHESIS: `doc/design/terminal-client/15-overview.adoc`
- HYPOTHESIS: `doc/design/terminal-client/24-reports.adoc`
- HYPOTHESIS: `doc/design/terminal-client/25-system.adoc`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/EndedWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectsOverviewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/SpeechDialogue.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/SpeechDialogueTest.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-12, PLAN-UI3-17, PLAN-UI3-20, PLAN-UI3-29
- PLAN-UI3-12 brings the need `disk_short`, the route `reports/unread`, the event `report.unread` and their mock (its deliverables 8 and 9), and the consents to and reports of updates (its deliverable 10).
- PLAN-UI3-29 brings the keep-alive of the mock and the scenario that falls silent (its deliverable 3), and the record and the mock of the recording limit (its deliverable 6).
- PLAN-UI3-17 and PLAN-UI3-20 change the lists and the console first.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-33-disk-unread-reports-and-silent-stream.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

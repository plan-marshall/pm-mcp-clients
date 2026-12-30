# PLAN-UI3-20: The console: Tab, history, notices and help

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The prompt a person lives in: Tab lists what fits here with its title, the history search shows what it found, a notice names its object, and the help gives each key its act.

## Deliverables

1. **Tab**
   - What: Ids first for each verb that takes one, with the question's title and its mark; a list that fits, in the client's own words and colours, with the count of the rest.
   - Findings:
     - CR2-311 (minor): Completion candidates lack title, state or order
     - CR2-312 (minor): Headings of the completion do not say what the list is
     - CR2-313 (minor): Tab asks a question in English instead of listing
     - CR2-314 (minor): With NO_COLOR the list of candidates is still coloured
     - CR2-315 (minor): At 80 columns the completion list leaves out its end
     - CR2-316 (minor): On TERM=dumb Tab does nothing and says nothing
     - CR2-317 (minor): After a sub-verb Tab offers options only and types dashes
     - CR2-318 (minor): Tab offers system --by two values it does not have, and it takes them in silence
     - CR2-319 (minor): The second Tab picks an option and drops headings and order
     - CR2-400 (polish): The typed letters are cyan in the completion list
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **The history search**
   - What: It shows the match, says when none fits, and takes the match on an arrow key.
   - Findings:
     - CR2-041 (major): History search never shows the command it found
     - CR2-320 (minor): The right arrow in the history search leaves "OC" on the prompt
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Notices and the greeting**
   - What: A notice names its plan or epic and the command that leads there; questions and waivers are counted apart.
   - Findings:
     - CR2-321 (minor): Report notice names neither the plan nor its command
     - CR2-322 (minor): Notice of several reports prints a raw data structure
     - CR2-324 (minor): Exit hint counts waiver requests as questions
     - CR2-325 (minor): The greeting's advice cannot help directly after opening
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - The notice of a raised condition names the plan and not the condition (`ConsoleNotice.java:524,619-641`), for example `ci_red`.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Keys and help**
   - What: Each act has its name, Home and End work, back is not offered at a root, breaks stand between the pairs.
   - Findings:
     - CR2-092 (minor): The key overlay merges keys and gives wrong acts at 80
     - CR2-093 (minor): End and Home can act as the keys 4 and 1
     - CR2-121 (minor): Esc is offered as back where there is no way back
     - CR2-279 (minor): System help calls p "switch project", the footer "per project"
     - CR2-323 (minor): help lists tui as a shell verb and web twice
     - CR2-355 (polish): Help overlay tears keys from acts and lists c on a running plan
     - CR2-356 (polish): PgUp and PgDn close an open act list
     - CR2-367 (polish): Help overlay continues a wrapped line under the group names
     - CR2-401 (polish): Keys act behind the help box, which offers only Esc
     - CR2-086 (minor): Only the German menu says why the plan is aborted
     - CR2-301 (minor): Find field names neither Enter nor Esc
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Interrupts, and two leftovers**
   - What: Ctrl+C ends a running verb and keeps the console, the hint stands once; the title of the window is written under the line reader's lock; `web qr` is no operator act; the capture sets also hold 120x40 and 200x50 (points 5 and 6 of PLAN-27's landing).
   - Findings:
     - CR2-329 (minor): With TERM=dumb Ctrl+C at the prompt ends the console and drops the typed line
     - CR2-330 (minor): Ctrl+C while a command loads ends the whole console
     - CR2-403 (polish): After a Tab list one Ctrl+C prints the exit hint twice
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

6. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-024 (major): The history file records an `answer` with the option it chose and with the operator's own words
     - CC-025 (major): A history file that fails its security check is written to all the same
     - CC-026 (major): Every line that starts with `plan`, `plans`, `projects` or `system` is run as a full-screen view
     - CC-027 (major): The number of a `needs` row is found with hand-kept option lists that miss `--words`
     - CC-028 (major): Ctrl+C while a verb runs without a prompt ends the whole console (staged: CR2-330, CR2-329)
     - CC-029 (major): On a terminal without cursor control a notice is still printed above the line at once
     - CC-052 (major): The console's completer offers `plan` and `epic` as the values of `system --by`
     - CC-094 (minor): The history search ends at ESC and leaves the rest of a key's sequence in the input (staged: CR2-320)
     - CC-095 (minor): `--by` and `--project` values are a list of the completer, not of the option (staged: CR2-318)
     - CC-096 (minor): The console's own words are kept in five places that can drift
     - CC-097 (minor): Tab offers ids for five places only; a project's verbs and the sub-verbs of a plan or epic get none (staged: CR2-311, CR2-317)
     - CC-098 (minor): Tab reads the runtime on the reading thread with no bound
     - CC-099 (minor): The console never closes the terminal it created
     - CC-100 (minor): The window title is written from the event threads past the line reader (staged: PLAN-UI3-20, deliverable 5)
     - CC-101 (minor): The notice of a decision builds its command by hand
     - CC-102 (minor): Literal fallbacks in notices, one of them a command that cannot work
     - CC-103 (minor): Values of one-line notices are not all reduced to one line
     - CC-104 (minor): A lifecycle state this version does not know prints a catalogue key and the wire word
     - CC-192 (polish): `SecretReader` clears `ISIG` a second time; JLine 4.7.1's raw mode already does
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
7. **The console replaces a stream that fell silent**
   - What: Follow-up 1 of the T3 Code comparison (#1028), the console's half: `03-web-app.adoc`, _Live updates_, last sentence, by the same bound as the web app. The keep-alive of the mock and its silent scenario come from PLAN-UI3-9.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: with a fixed clock a stream without a byte is replaced after the bound with its last event id, and one with comment lines only is not; no notice is shown twice after it (evidence order: `test-first`).
8. **Three tests that can fail by chance**
   - What: Met by the landing of PLAN-UI3-10, read at `0210c599f`, not run. `PmConsoleBehaviourTest.java:774` (`aLockedRefreshGivesUpWithinTheBound`) needs the first status read within 300 ms, and would stay green over a blocking `lock()`: a bound of its own, and an assertion tight enough to see it. `StartDialogueTest.java:327` types before the prompt stands: it types after it is shown. `AnswerLosesNothingTest.java:564`, `:573` demand that no thread of the whole JVM has a name other classes use at the same time: they look at their own threads only.
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: the first test fails when `tryLock` is replaced by `lock`, shown once and put back; none of the three depends on the load of the machine or on another class (evidence order: `test-first`).

### Settle first

- Since PLAN-UI3-14 every prompt goes through `ChoicePrompt` and `StartPrompt`, with one end for every dialogue: `q` or the end of the input 3, Ctrl+C 130. Build no second form.
- Tab on a terminal without cursor control prints one line (CR2-316): a sentence in `04-console.adoc`.
- In the help box only the keys that close it act (CR2-401); it lists the acts of the state (CR2-355).
- **History keeps `answer <id>` only:** options, positions and own words behind the id are dropped (CC-024); the design follows the specification.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 55, and about 73 with deliverables 6 and 7. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21200`, app `21201`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 55 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleCompleter.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNotice.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleNoticeBuffer.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleStatusBlock.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/InterruptKey.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorVerbs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorActs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleCompleterTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PmConsoleBehaviourTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerLosesNothingTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiKeyRegistryTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/TuiLayoutTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/HelpOverlayTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/InterruptKeyTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/terminal-console.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/console-notices.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-console.txt`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/15-cli-footer-and-help-overlay.txt`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/overview.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/shortcuts.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/shortcuts.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/04-console.adoc`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/terminal-client/27-tui-testing.adoc`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsolePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorStateDirectory.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/http/SseReader.java`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-9, PLAN-UI3-17
- PLAN-UI3-9 brings the keep-alive of the mock and the scenario that falls silent (its deliverable 8).

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-20-console-tab-history-and-help.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

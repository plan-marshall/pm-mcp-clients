# PLAN-UI3-19: Projects, and starting a plan or an epic

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for the runbook lane, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

The state of a project is one thing on every screen, a start shows what the plan gets, and a start that is refused says why and names the way on.

## Deliverables

1. **The state of a project**
   - What: Missing readiness is not ready; "setup open" in words; display name and id everywhere; one list without doubles.
   - Findings:
     - CR2-022 (major): `project <id>` reports no work for a busy project
     - CR2-173 (minor): A project whose readiness is not served is called ready
     - CR2-174 (minor): Project rows show the technical key of a setup need
     - CR2-175 (minor): The filter lists the same project twice
     - CR2-176 (minor): The empty explorer names a key text that is not there
     - CR2-177 (minor): The printed project list uses other project names than the view
     - CR2-254 (minor): The plan choice shows wire words, also in German
     - CR2-171 (minor): At 80 columns the last activity of a project is cut away
     - CR2-172 (minor): A long project name pushes its state off the row unmarked
     - CR2-169 (minor): The printed list says "by name" and is not
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Leaving a project**
   - What: Running work is read first and listed; what is pending is named.
   - Findings:
     - CR2-021 (major): The release confirmation does not say that running plans end
     - CR2-164 (minor): `project release --force` is offered against the design
     - CR2-165 (minor): Unenrolling is offered while the project still runs work
     - CR2-253 (minor): A finished project setup names no next act
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Before the start**
   - What: Id, title, settings and sources of what will start, one prompt, a step line and a way out.
   - Findings:
     - CR2-158 (minor): recipe run with a wrong name answers with an internal name
     - CR2-179 (minor): Editing the title shows it as empty
     - CR2-180 (minor): Ready step leaves out what the plan starts from
     - CR2-181 (minor): A recipe that cannot run still offers to go on
     - CR2-195 (minor): A failed source hides the other sources and the step
     - CR2-196 (minor): Start prompts are printed twice
     - CR2-370 (polish): A start without input still prints the question
     - CR2-193 (minor): The choice of an epic shows "?" twice and no question
     - CR2-204 (minor): A pasted description shows only its first line as stored
     - CR2-183 (minor): A recipe that asks for a request does not say so
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **A refused start**
   - What: The cause, the project and the command.
   - Findings:
     - CR2-023 (major): `plan add` on a project that is not ready does not say so
     - CR2-184 (minor): An epic that could not be adopted is offered without a hint
     - CR2-185 (minor): A claimed lesson does not say which plan claims it
     - CR2-187 (minor): A refused start names no command for the way on
     - CR2-200 (minor): The landing is named by its wire key
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Sources**
   - What: A numbered list, what it holds, more than one, each described as what it is; the mock serves the facts it sends no longer as one sentence.
   - Findings:
     - CR2-186 (minor): A rate limit is given as a raw number of seconds
     - CR2-188 (minor): A lesson claimed meanwhile offers no other lesson
     - CR2-189 (minor): Source keys do not count lessons and changed files
     - CR2-190 (minor): Removing a source asks for a number the list does not show
     - CR2-191 (minor): Issue and pull request rows lack number and address
     - CR2-192 (minor): After an issue or a lesson no second one is offered
     - CR2-194 (minor): Sources of a start are hard to tell from their remarks
     - CR2-197 (minor): The reason for missing keys speaks of another plan
     - CR2-198 (minor): Own local changes are marked untrusted
     - CR2-201 (minor): A pull request is explained as local changes
     - CR2-364 (polish): Recipe list says domain domain
     - CR2-375 (polish): "set up up to step" doubles a word
     - CR2-199 (minor): A follow-up does not say what it follows
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

6. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-030 (major): The client resolves the working directory's project by directory name, twice and by two different rules
     - CC-034 (major): A refused adoption is dropped without a word
     - CC-109 (minor): `--description -` reads `System.in` to its end and closes it, also inside the console
     - CC-110 (minor): Under `--no-input` the client answers "copy or move" itself
     - CC-122 (minor): The project and plan selectors stop after three answers that name nothing
     - CC-124 (minor): A run with `--no-input` opens a terminal and a line reader for the width of a list
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- A package manager that is not supported (pnpm, Yarn, Bun; core #1328, `07-catalogues.adoc#other-package-managers`): the setup says which one it found and that it is not supported, instead of proposing commands. Neither the design nor a client has a word for it. Read first which member of the setup's state carries it; if none does, only the text is designed and the landing lists the question. The design and the shared text come from PLAN-UI3-11, if it lands first.
- Since PLAN-UI3-14 every prompt goes through `ChoicePrompt` and `StartPrompt`, with one end for every dialogue: `q` or the end of the input 3, Ctrl+C 130. Build no second form.
- `project.adding.abandon` differs from the design (from the document review, open at `2319826aa`): it follows it, and the web app's use of the key too.
- `project <id>` stands in line 42 of `01-commands.adoc` and has no verb in line 187: it stays, as the read of one project (CR2-022).
- Left by PLAN-UI3-26 (2026-12-30, `landings/PLAN-UI3-26.md`; major, read at `8ee6abe3c`): after a changed title the ready step still prints the id of the title before, "← from the title" (`StartRenderer.java:166-175`), and the question for the id right after it offers the same old id as free (`StartDialogue.java:783-790`). Neither says an id the work will not have: with a changed title and no typed id the line says that the id is made from the title, as the web app's empty field does. `StartRendererTest` shows it. That the free id after a refusal is sent as the id comes with PLAN-UI3-31, deliverable 2; if this plan lands first, it does so for the terminal.
- The follow-up of an entry (CR2-199) needs a design and a member nobody serves: named in the landing, not built.
- The word the client chooses for a release with `--force` names the pending landings and asks (CR2-164).
- Left by PLAN-UI3-11 (2026-12-30, `landings/PLAN-UI3-11.md`): the terminal prints no line after `decomposition.committed`, though the design shows one (`18-starting.adoc:420`, `start.decomposition.then`): it prints it, and names only plans that can start (PLAN-UI3-26 corrects the same line in the web app). Whether a dependency has shipped needs no new member: the epic's rows carry the status of the plans a dependency names. The German words of a project are "eintragen", "austragen" and "abgeben": the packs `operator`, `overview`, `system` and `workspace` still say "registrieren", and three tests of the cleanup expect it. The German `project.explorer.empty` still names "+ add".

## Standing Constraints

- **Runner (the operator, 2026-12-30):** the runbook lane, `/plan-marshall-runbook-lane`; its contract governs setup, builds, gates, reviews, merge and landing. It does not say two things, so they stand here:
  - **More than one pull request.** Where this spec names several, or the count passes the limit below, each part is a pull request of its own that builds alone and passes every gate before it merges. The next one is a new branch from the `origin/main` that holds the one before, in the same worktree. The landing message is filed once, after the last part, and names every pull request. How to cut: `.claude/skills/land-spec/SKILL.md`, _Setup_, the passage on the limit of files.
  - **The browser suite.** Where `pm-web-app` or `pm-web-e2e` changed, `verify -Pe2e -pl pm-web-e2e -am` is a gate too, with the ports of this spec as goals (`-Dpm.mock.webPort=… -Dpm.web.port=…`): the build server drops environment variables.
- **At most 90 changed files** in a pull request; the estimate is 60, and about 60 with deliverable 6. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21190`, app `21191`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 60 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/project/EnrolledProject.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/start/EntryResource.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/start/RecipeRef.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SettingNames.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/projects/ProjectsExplorerLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiViewStack.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/StartRegistry.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/projects-and-start.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/running-work.json`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StartRendererTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StartDialogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ProjectCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ProjectSelectorTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ProjectsFullScreenTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/projects/ProjectsExplorerLevelTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/project/ProjectRecordsTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewExplorerKeysTest.java`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/start-plan.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-work.txt`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/start.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/projects.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/17-projects.adoc`
- HYPOTHESIS: `doc/design/terminal-client/18-starting.adoc`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `doc/design/shared/project-explorer.adoc`
- HYPOTHESIS: `doc/design/shared/starting-work.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-18, PLAN-UI3-34, PLAN-UI3-38

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-19-projects-and-starting-work.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

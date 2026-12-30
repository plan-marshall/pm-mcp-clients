# PLAN-UI3-14: What is done is what the person chose: acts, answers, reviews and the chat

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/orchestrator/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

In several places the terminal acts without asking, takes an answer that was never offered, or reports the wrong outcome. The dialogues with the right questions mostly exist; the shell verbs go around them. This comes first, because here a wrong key has a consequence no later screen takes back.

## Deliverables

1. **Answers**
   - What: An option that was not offered is refused and nothing is sent; own words are read back; `answer <id> <option>` asks for the confirmation the design has (L3-4 of PLAN-39); each option shows its trade-off; the line after a broken connection names the scope of a question (L3-3).
   - Findings:
     - CR2-011 (major): An option number that does not exist is recorded as the answer
     - CR2-012 (major): Own words given as an option are recorded without a read-back
     - CR2-014 (major): Options hide their trade-off and consequences, also when irreversible
     - CR2-125 (minor): answer --no-input does not say how to answer
     - CR2-127 (minor): Asking for the evidence repeats the line already shown
     - CR2-128 (minor): A machine decision is headed `unknown`
     - CR2-129 (minor): Changing an earlier part does not say that a later one reopens
     - CR2-130 (minor): Setup and machine decisions offer none fits against the rule
     - CR2-360 (polish): The recommended option's arrow has no colour and no word
     - CR2-361 (polish): The waiver prompt refuses a key in other words
     - CR2-138 (minor): A decision answered or withdrawn elsewhere stays open and then "does not exist"
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Acts that end something ask first**
   - What: The shell verbs use `WorkActionDialogue` and `HoldDialogue`. The subject is read before anything is asked, named, and what ends is listed; a reason that is asked for explains `?` and asks again.
   - Findings:
     - CR2-005 (major): Acts that cannot be undone run from options without a consent
     - CR2-017 (major): Cancelling an epic ends it at once without a question
     - CR2-103 (minor): Questions before ending a plan name neither plan nor consequence
     - CR2-104 (minor): Unknown or wrong plans are asked about before they are refused
     - CR2-142 (minor): epic archive shows no check and asks nothing
     - CR2-140 (minor): Menu entry Cancel… does not say it ends the epic
     - CR2-122 (minor): ? at the hold's question closes it as if answered no
     - CR2-123 (minor): A question mark is taken as the reason for ending a plan
     - CR2-124 (minor): An empty reason throws the person out of the cancellation
     - CR2-069 (minor): One decision row has no id and leads to the whole question list
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **The answer after an act says what changed**
   - What: By the act, with the old and the new value and the next step.
   - Findings:
     - CR2-006 (major): An aborted plan is reported as going on
     - CR2-105 (minor): A changed plan setting is not named in its confirmation
     - CR2-144 (minor): epic auto on does not say what it does or changed
     - CR2-145 (minor): epic instruct does not say whether the change is stored
     - CR2-146 (minor): After lesson release the lesson still waits for its release
     - CR2-163 (minor): Accept-edit does not say what accepting does
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Reviews and the decomposition**
   - What: Finishing says what it does, the kept way of an item has words, the chat opens on the item, `epic decompose` and `epic review` open the dialogue that exists.
   - Findings:
     - CR2-143 (minor): Finishing a review does not say what happens to open items
     - CR2-156 (minor): Keep asks a bare choice without its item or a default
     - CR2-157 (minor): Chat on a finding opens on the whole epic without asking
     - CR2-154 (minor): Prompt mark is printed twice
     - CR2-020 (major): The watches review shows no watch, only a finish question
     - CR2-019 (major): The decomposition is only printed: no plan can be opened or agreed, a failed check names no way on
     - CR2-153 (minor): Numbers restart per workstream, so 1) names two plans
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **The chat**
   - What: When a line is sent, what became of a proposal, one end; the prompt goes through the line editor, which also repairs notices and pasted text.
   - Findings:
     - CR2-010 (major): plan without an id denies the two plans that run
     - CR2-015 (major): Chat head says an empty line leaves; at the proposal it accepts
     - CR2-016 (major): Nothing says that a chat message is sent by an empty line
     - CR2-131 (minor): A message at an open proposal is refused without the reason
     - CR2-132 (minor): Rejecting a proposal is not confirmed
     - CR2-133 (minor): A reply still being written looks finished and cannot be stopped
     - CR2-134 (minor): changes prints nothing and says nothing
     - CR2-362 (polish): Starting a new chat prints the line about the earlier one twice
     - CR2-139 (minor): After a message is sent nothing says that the reply is on its way
     - CR2-136 (minor): A chat notice is printed onto the open prompt line
     - CR2-363 (polish): A pasted text leaves a garbled first line
     - CR2-373 (polish): A long line with wide characters is torn while typing
     - CR2-120 (minor): The plan's head offers a chat key that means something else
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **One end for every prompt and every dialogue**
   - What: One builder for the offered keys, with Enter, `?` and the way out; one line and one exit code for leaving.
   - Findings:
     - CR2-137 (minor): Prompts leave out the default, the help or the way out
     - CR2-326 (minor): The list of offered keys leaves out keys that work
     - CR2-402 (polish): The find prompt refuses ? and names nothing for Enter
     - CR2-259 (minor): Four dialogues are left without a word
     - CR2-331 (minor): Leaving a dialogue ends with 0, 1, 3 or 130 by dialogue
     - CR2-205 (minor): At "Record this choice?" the key 1 is taken like Enter and records
     - CR2-107 (minor): plan resolve asks for a hold id and names no way to find it
     - CR2-116 (minor): --no-input stops without the option that answers
     - CR2-293 (minor): answer <n> refuses a line number of the needs list it offers
     - CR2-294 (minor): answer 2 without a list: "out of date" and "(unknown)"
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

7. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-001 (blocker): `epic cancel` ends the epic and its plans without the question the design requires
     - CC-003 (major): Three options of the design are not the options the verbs take (`--over-scope`, `--at-once`, `--time`)
     - CC-006 (major): `epic auto` reads every word but `on` as off, and sends an empty act without a word
     - CC-008 (major): `find` opens a project with `projects --filter <id>`, the design says `project <id>`
     - CC-019 (major): `accept-edit entry <entry_id>` of the specification is no registered form
     - CC-020 (major): A target opened from a chat gets a second system terminal when the chat runs in a direct verb
     - CC-021 (major): `plan cancel`, `plan abandon` and `epic cancel` without an id ask the reason and the consent, then post to an empty id
     - CC-031 (major): `plan chat` and `epic chat` end with exit code 0 and no line after Ctrl+C
     - CC-032 (major): `epic next` raises the scope and writes the started line from its own arithmetic; the design starts one plan over an unchanged scope
     - CC-033 (major): `StartPrompt.ask`, `askRaw` and `askInline` print the question outside the line reader that then edits the line
     - CC-036 (major): A consent is granted by the other language's key
     - CC-039 (major): The menu of a held epic and of a failed landing offers acts from a table of the client
     - CC-074 (minor): The answer type of a part is never read: several options and a value are asked as one choice
     - CC-078 (minor): A dialogue key wins over an option that has the same key; the direct form decides the other way
     - CC-108 (minor): Refusals of the action, hold, review and plan-settings dialogues go to stdout when the verb runs as one shell command
     - CC-113 (minor): `q` leaves the hold and the review without the line that Ctrl+C prints; `--no-input` ends a hold with 3 and no line
     - CC-114 (minor): The client keeps its own lists of what an act is and when a proposal may come
     - CC-115 (minor): A later decomposition run prints the step counter `[3/3]`
     - CC-116 (minor): Agreeing to a decomposition can end or repeat without a reason
     - CC-117 (minor): Plan settings: a second conflict, a retry that came too late and an unknown group end without a line
     - CC-118 (minor): Runtime texts printed without the control-sequence strip in the action and settings dialogues
     - CC-121 (minor): English literals as the message of exceptions that can reach the operator
     - CC-123 (minor): The dependency of a decision part is read out of the runtime's English sentence
     - CC-130 (minor): An action or act the client does not know gets its wire name as label and the name of a catalogue key as mnemonic
     - CC-132 (minor): An epic answered with 200 is raised as a refusal after a search for a substring
     - CC-133 (minor): A secret falls back to the echoing line reader when the prompt has no terminal
     - CC-189 (polish): The answer dialogue reads the terminal width once; the prompt wraps at the live width
     - CC-195 (polish): The typed word `Enter` accepts a multiple choice
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- The texts of a hold that PLAN-UI3-7 adds (`control.hold.awaits*`, `before`, `overdue.changed`, `rebaseline.*`, `give_up_landing.explain`) belong to `HoldDialogue` too: whoever comes first adds the key it shows, the other uses it.
- At a proposal in the chat Enter accepts, as at every prompt; `19-actions.adoc:491` follows line 495, and the head's sentence about the empty line goes while a proposal is open.
- "Unblock" lifts a hold, "pause" is the person's own act.
- Which item a drafted plan belongs to is not served (L3-2 of PLAN-39): the act is off where the client does not know it.
- **`plan cancel` and `plan abandon` without `--close-pr` and `--keep-pr` ask** when a pull request is open, as the dialogue does; under `--no-input` they stop with exit code 3 and name both options (the operator, 2026-12-28). `19-actions.adoc` and the help say so.
- **`epic next` over a full scope starts this one plan and leaves the scope as it is** (the operator, 2026-12-28: "Limit stays"): `--over-scope|--no-over-scope`, `over_scope` in `pm-api`, both clients (`WorkControlPanel` too), their texts and the mock. The runtime has to follow: the landing lists it as an ask to core, first of all; nothing is filed there without the operator's word.
- **A held epic's acts come from its hold record,** as a plan's do, not from a table of the client (CC-039); if the record is not served, the landing lists the ask.
- CC-001 is CR2-017 of deliverable 2: one repair, one test.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 70, and about 85 with deliverable 7. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21140`, app `21141`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 70 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/DecisionText.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HeldPrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WorkActionDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ReviewDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EpicDecompositionDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WorkChatDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ChatStreamFollower.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ChatRevisionText.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanSettingsDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/WorkChatDialogueTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ControlDialoguesTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ReviewPromoteEditTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/DecomposeCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/EpicCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PlanCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/dialogue/ChoicePromptTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/InterruptExitCodeTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ExitCodesTest.java`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/control-epic.transcript`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/control.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decisions.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/decomposition.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/lesson_source.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/lesson_source.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/enrolment.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/enrolment.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/14-transcripts-decisions.adoc`
- HYPOTHESIS: `doc/design/terminal-client/19-actions.adoc`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/actions/ActionMenus.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/actions/HoldActs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/actions/WorkActionsClient.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/control/PlanActionRequest.java`
- HYPOTHESIS: `pm-web-app/src/lib/components/WorkControlPanel.svelte`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`

## Dependencies and Sequencing

- Depends on: none

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-14-what-is-done-is-what-was-chosen.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

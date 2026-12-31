# PLAN-UI3-15: Printed output holds together, and a refusal says what to do

epic: ui-improvements-3
workstream: WS-06

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Every line a verb prints is written without a width, so it breaks in the middle of words and of commands. One writer for all printed output repairs that once; then the verbs print the facts their full-screen views show, and a refusal names the object and a command that can be typed.

## Deliverables

1. **One writer for printed lines**
   - What: Between words, with the indentation of the line, commands whole; fixed cuts at 80 go; ASCII is measured after the conversion.
   - Findings:
     - CR2-298 (minor): Printed lines tear words, figures and commands at the terminal edge
     - CR2-045 (minor): With LANG=C quotation marks and the retry sign become a question mark
     - CR2-126 (minor): With LANG=C the chat opened from a decision runs into one paragraph
     - CR2-166 (minor): The accept-edit table breaks at 80 and at 120 columns
     - CR2-167 (minor): German byte sizes use the English thousands comma
     - CR2-264 (minor): With LANG=C the longer signs tear lines and shift columns
     - CR2-333 (polish): With LANG=C the sign of a sub-workflow has a stray backslash
     - CR2-334 (polish): In ASCII the German columns shift by one per umlaut
     - CR2-393 (polish): In ASCII the plus sign means plan and done
     - CR2-101 (minor): With LANG=C running and paused differ by one stroke
     - CR2-394 (polish): The sign ▸ means a plan here and a closed branch there
     - CR2-347 (polish): With LANG=C the arrow keys read as Ctrl+V or the letter v
     - CR2-170 (minor): `accept-edit entry` does not exist
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Pairing, addresses and the web verbs**
   - What: The code and long addresses stay whole and can be used at every width; the outcome of an act is printed.
   - Findings:
     - CR2-039 (major): QR code is torn apart at 80 columns by its own URL
     - CR2-210 (minor): In LANG=C at 80x24 the pairing QR is taller than the screen
     - CR2-299 (minor): web prints a paragraph of commands instead of the ways in
     - CR2-300 (minor): Pairing QR shows 127.0.0.1 without saying "this machine only"
     - CR2-295 (minor): Revoking this machine's browser is not marked as such
     - CR2-296 (minor): web devices revoke 99 asks for the position it was given
     - CR2-297 (minor): web enable and web disable do not say what they did
     - CR2-043 (minor): Pull request numbers cannot be clicked
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Printed status, system, reports and trees**
   - What: The facts of the full-screen views, state with its time, one numbering, counts that say what they count; `--watch` goes on printing until it is ended.
   - Findings:
     - CR2-046 (minor): The status tree leaves out times and cuts the warning
     - CR2-047 (minor): The printed system view ends with a bare list of commands
     - CR2-048 (minor): Printed reports need three lines each and print the plan twice
     - CR2-335 (polish): The first line of status is cut at 80 at every width
     - CR2-336 (polish): The printed tree shows a bare count before each project
     - CR2-368 (polish): Printed project rows end in a separator with nothing after it
     - CR2-097 (minor): status --watch prints once and ends
     - CR2-281 (minor): system --watch prints once and never again
     - CR2-282 (minor): status says running while the console says stopping
     - CR2-071 (minor): Waiting time is a bare clock time for questions weeks old
     - CR2-087 (minor): The questions list names no command to answer
     - CR2-089 (minor): Questions keep wire words and uneven columns
     - CR2-344 (polish): Open Questions is the one title in capitals and counts pending
     - CR2-044 (minor): Columns are ragged where the design aligns them
     - CR2-148 (minor): Printed epic view cuts texts and a command
     - CR2-090 (minor): The printed plan shows wire words for some states
     - CR2-118 (minor): German screens keep English state words, values and help
     - CR2-343 (polish): One task is counted in the plural
     - CR2-111 (minor): The token report glues figures and explains the wrong tasks
     - CR2-266 (minor): A finished plan without change says "no deliverables yet"
     - CR2-267 (minor): Opening a report about a plan lands on its epic
     - CR2-268 (minor): The token total has no label below the change map
     - CR2-269 (minor): The parts of a token count are printed as 0 although they are served
     - CR2-270 (minor): One end, two ages: "71 d ago" and "2 months ago"
     - CR2-286 (minor): The completion report names a decision and not its answer
     - CR2-276 (minor): German reports say "keine von dir angehalten" for no pause
   - Handed over by `ui-improvements-2` on 2026-12-29, read again in the code at `fea1e09e3`:
     - Not read again, from PLAN-26: under `LANG=C` the terminal turned a character it does not know, quotation marks among them, into `?`. Look first; if it is still so, it prints a plain sign instead.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Refusals**
   - What: The object, what is wrong with it, and a command that works where the person is; each local refusal has its own cause and exit code 2; an unknown code is printed as it is.
   - Findings:
     - CR2-115 (minor): plan timeline blames the valid plan id
     - CR2-117 (minor): Refusals speak of a view and a list a shell lacks
     - CR2-159 (minor): Unknown or closed items get a refusal that names nothing
     - CR2-216 (minor): Refusals explain themselves in words about codes and conditions
     - CR2-217 (minor): "Role implement not found" where the roles could not be read
     - CR2-218 (minor): config and its aspects do not know --no-input
     - CR2-272 (minor): An unknown refusal sends the person to details that do not exist
     - CR2-303 (minor): Refusals have five shapes, most without mark or fix
     - CR2-304 (minor): Fixes in the shell name console verbs without pm-operator
     - CR2-305 (minor): --tui on a dumb terminal opens the prompt without a word
     - CR2-306 (minor): pm-operator without a terminal ends without a word
     - CR2-353 (polish): plan in a pipe does not say why no view opens
     - CR2-397 (polish): German gate title "Operatorische Aktionen"
     - CR2-398 (polish): The arrow before a fix is cyan in some refusals only
     - CR2-328 (minor): Without a runtime the prompt names no way to get it back
     - CR2-042 (major): With the runtime gone, views say it refused and advise an update
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **The runtime verbs**
   - What: The ways to stop only while they apply, the step of an upgrade, what a withdrawal did.
   - Findings:
     - CR2-261 (minor): Runtime acts answer with a bare status word
     - CR2-262 (minor): After stopping now the client offers stop now and withdraw
     - CR2-263 (minor): Upgrade when done does not say that it waits, or for what
     - CR2-273 (minor): After runtime stop two bare commands stand without a word
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **Help, results and their weight**
   - What: Values of each option, no internal codes, warnings and results in the design's colour, bold also without colours.
   - Findings:
     - CR2-211 (minor): Help draws option names as yellow text
     - CR2-212 (minor): `config show` prints raw keys and values under a bare title
     - CR2-265 (minor): Help names no allowed values and offers levels that do not exist
     - CR2-350 (polish): Help shows internal codes and descriptions that repeat the name
     - CR2-383 (polish): With NO_COLOR the help loses its bold too
     - CR2-358 (polish): The warning sign of an off-track worker has no colour
     - CR2-359 (polish): The success mark is green, uncoloured or missing by verb
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

7. **What the code audit found in these files**
   - What: findings of `/ui-audit cli code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-cli-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - CC-009 (major): `status --watch` is accepted and does nothing
     - CC-012 (major): The modes of `cleanup` are not exclusive: a second mode is dropped silently and `--all` alone releases everything
     - CC-013 (major): The action of `web devices` is a free positional: a mistyped action lists and exits 0, and `--all` turns any action into a revoke
     - CC-014 (major): `web open` opens a closed listener and issues a pairing code without asking
     - CC-016 (major): Closed value sets are free strings: a wrong value is taken silently or shows a raw catalogue key
     - CC-017 (major): `reports open` marks a report read that has no detail or cannot be read
     - CC-018 (major): `reports open` refuses two details the design maps to a read verb
     - CC-022 (major): A refusal with a known code never prints the detail the runtime sent
     - CC-023 (major): The QR code has a quiet zone of 2 modules and writes no colour sequence
     - CC-053 (major): Every usage error but an unknown verb, option or argument is printed in picocli's English
     - CC-055 (minor): `epic instruct --action <unknown>` ends in an untranslated exception text and exit 1
     - CC-056 (minor): Closed value sets are free strings: the completion script cannot complete them
     - CC-057 (minor): Checks written after parsing end in three different ways, none through `ParameterException`
     - CC-058 (minor): `catalogue set` always sends `confirmed: true`, also where it could not know the member decides the host
     - CC-062 (minor): `client status` reports name, status and version, not the drift checks of the specification
     - CC-063 (minor): `plans --json --ended` opens a terminal although a machine-readable run opens none
     - CC-064 (minor): Options and branches without effect or without a place in the design
     - CC-065 (minor): One level of three is checked by hand in three commands and refused with exit 1, beside a literal exit 2 for the sibling case
     - CC-066 (minor): The timing options of `runtime stop|restart|upgrade` are declared three times; contradicting forms are dropped silently
     - CC-067 (minor): `runtime upgrade --notes` and `--withdraw` fail with a generic error when no runtime runs
     - CC-068 (minor): A refused change of `config consents` exits 0, and an unknown `--withdraw` kind answers "No consent is remembered."
     - CC-069 (minor): The conflict path of `config documents` prints an unsanitized value under a key of the web client and does not read a broken body
     - CC-070 (minor): `config cleanup` parses its durations by hand and ends three kinds of wrong input with three exit codes
     - CC-073 (minor): `system --watch` ends silently with exit 0 when the stream cannot be opened, and a local refusal of `web pair` is thrown as `IOException`
     - CC-075 (minor): `--action` of `answer` is a free string checked after the decision is read; an unknown value exits 3 on stdout
     - CC-076 (minor): A missing sub-verb or required argument ends five different ways, none through a `ParameterException`
     - CC-081 (minor): `reports open` prints a refused detail without stripping control sequences, and a malformed escape in a detail ends as a JDK message
     - CC-082 (minor): `reports read --all` accepts a `204` and then parses its empty body
     - CC-083 (minor): `LoadRefusal` formats the fix line without the arguments its text names
     - CC-084 (minor): Three parsers read the refusal body and accept different shapes
     - CC-085 (minor): `verifyAct` turns the gate's refusal into a local refusal: exit code 1, wrong cause and fix, JSON code `refused`
     - CC-088 (minor): English sentences of exceptions reach the operator beside the catalogue
     - CC-092 (minor): A refused read of the listener's state is reported as "the runtime reports no address"
     - CC-093 (minor): A level's read failure is given the raw message as its cause
     - CC-169 (minor): Three places build a `CommandLine`, and two of them differ from the root
     - CC-170 (minor): `--json` and `--no-input` are read from the raw arguments beside the parser
     - CC-171 (minor): Option groups are declared again in every command; two mixins cover 5 of about 130 repeated declarations
     - CC-172 (minor): Exclusions are checked by hand in at least 14 places and end three different ways, one with a literal English sentence
     - CC-173 (minor): Exit code 3 is produced in thirty catch blocks; the handler maps an escaping `MissingInputException` or `StartLeftException` to 1
     - CC-174 (minor): `epic next` installs a resource bundle of its own that the root replaces
     - CC-190 (polish): `sweep` says that the runtime serves no sweep on stdout and exits 1
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).
8. **What the landing of PLAN-UI3-14 left** (`landings/PLAN-UI3-14.md`, 2026-12-29)
   - What: What is typed arrives as it was typed, and four gaps in the dialogues that plan rebuilt.
     - (major, older) No line reader of `pm-operator` sets `DISABLE_EVENT_EXPANSION`, so JLine drops every backslash and replaces `!!`: a chat message, a reason or a description `fix C:\temp\new` is sent as `fix C:tempnew`, without a word. Readers are built in about ten places (`StartPrompt.java:628,649`, `PmConsole.java:234` and others): one factory builds them all.
     - (CR2-014, reported as met) An option with a trade-off and a consequence shows the trade-off only; `decisions.adoc` wants both (`AnswerCommand.optionDetail`).
     - `plan resolve <plan> --act show_pr --no-input` prints the pull request and then stops with "Needs a choice" and exit code 3, although the act was done (`HoldDialogue.applyAct` gives the same hold back).
     - An act of a hold that cannot be undone asks "<act>?" and no more: `end_plan` of an epic's hold names neither the plan nor what follows, and epic holds speak of "the plan" (`HoldDialogue.openQuestion`). `19-actions.adoc` says each "confirms first and names what follows".
     - A decision answered elsewhere can stay open on the screen: an event that arrives while a check runs starts no second one (`HeldPrompt.startCheck`). One more check follows then.
     - `find` prints `project <id>`, `plan <id>` or `epic <id>`; an id that equals a subcommand (`add`, `setup`, `release` …) runs that subcommand. Decided on 2026-12-29: ids stay free, and `find` prints `project -- <id>` for such an id; a test proves that picocli opens it.
   - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: each point above has a test that fails before its repair and passes after it; for the first, a message with a backslash and one with `!!` arrive unchanged in the console, in a direct verb and in the chat (evidence order: `test-first`).

### Settle first

- Since PLAN-UI3-14 (#1030, #1033, #1038) every prompt goes through `ChoicePrompt` and `StartPrompt`. Leaving with `q` or the end of the input ends with exit code 3, Ctrl+C with 130, and `n` at a consent is an answer and ends with 0. Look first which findings of deliverable 7 that has settled (CC-173 among them).
- The writer converts to ASCII first and wraps by cells then. It leaves alone: `--json`, QR codes, prompts without a line end, the full-screen views. The candidate seam is `AsciiOutput.of` in `PmOperator` and `PmConsole`.
- The plain signs for running, paused, plan and check stand for two things each (CR2-101, CR2-393): new signs in `03-dialogues.adoc:350-462` first, then the table in `Glyphs`.
- **Exit codes:** `2` for a value the verb can refuse when it reads the line (closed sets, counts, options that exclude each other), `1` for a state the runtime or the machine is in; the table in `01-commands.adoc` says so. This replaces "each local refusal has exit code 2" where the two differ.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 80, and about 115 with deliverable 7, 125 with deliverable 8: then deliverables 7 and 8 are a pull request of their own. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21150`, app `21151`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Transcripts and capture sets** that show a changed line follow in the same pull request; they are written by the harness, never by hand.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 80 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AsciiOutput.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/QrCodeRenderer.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConsoleWebVerbs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/LanListenerOpening.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/system/SystemView.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanCompletionLevel.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EpicCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/QuestionsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/NeedsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigCleanupCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CatalogueCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CompletionCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RolesCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AcceptEditCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RefusalRenderer.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/LoadRefusal.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiKeyRegistry.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorStyle.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/AsciiOutputTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/tui/GlyphsTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/PrintedColumnsTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/QrCodeRendererTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/StatusCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/SystemCommandTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/ReportsPrintedWidthTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/RefusalRendererTest.java`
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/RuntimeActDialogueTest.java`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/reports-and-system.json`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/status.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/console-status.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/transcript/web-pair.transcript`
- HYPOTHESIS: `pm-operator/src/test/resources/screen-captures/states-reports-system.txt`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/operator.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/error.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/system.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/reports.de.properties`
- HYPOTHESIS: `doc/design/terminal-client/01-commands.adoc`
- HYPOTHESIS: `doc/design/terminal-client/03-dialogues.adoc`
- HYPOTHESIS: `doc/design/terminal-client/15-overview.adoc`
- HYPOTHESIS: `doc/design/terminal-client/24-reports.adoc`
- HYPOTHESIS: `doc/design/terminal-client/25-system.adoc`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/decomposition/InstructAction.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/report/ReadReportsResponse.java`
- HYPOTHESIS: `pm-api/src/main/java/de/planmarshall/api/system/SystemWindow.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ClientCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/DecomposeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/EnrolHarnessCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HarnessDiscovery.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/LessonSourceCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorGate.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorRefusedException.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/OperatorStateDirectory.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/RecipeCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartAnswers.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartApi.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/StartPrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/SweepCommand.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFullScreenApp.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HoldDialogue.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/HeldPrompt.java`
- HYPOTHESIS: `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- HYPOTHESIS: `doc/design/terminal-client/19-actions.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-14
- Its estimate is the highest of the epic: when the setup counts more than 80 files, the refusals (deliverable 4) become the second part.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-15-printed-output-and-refusals.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

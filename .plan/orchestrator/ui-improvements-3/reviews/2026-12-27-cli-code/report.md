# UI audit: cli code, 2026-12-27

Audit: cli code full
Commit: fbf90c2ef
Scope: whole client
Baseline: none
Verdict: The terminal client's code keeps its hard seams well and its command surface badly. Every command gets its context through one factory, the operator gate sits on every act, there is one `System.exit`, no generic catch, `@NullMarked` on all eleven packages, and the native-image metadata is generated, not kept by hand. Against that, picocli is used as a tokenizer only: closed value sets are free strings (so a wrong word is taken silently and the completion script completes none of them), options that exclude each other are resolved by silent precedence, no command uses `@ArgGroup`, a refused input ends in three different ways with exit code 1, 2 or 3, and the help of 64 commands and 245 options is an English literal. Of the two blockers one is real for a person (`epic cancel` cancels the epic and all its plans without the question the design requires, CC-001) and one is the letter of `CLAUDE.md` with no visible effect (`throws Exception` on the root, CC-002). The majors a person meets first are verbs that parse an option and do nothing with it (`status --watch`, `plan --tokens`, `--watch`), refusals of the runtime that are printed as "could not be read" or not at all, the console's history that records an answer with its words against the specification, and Ctrl+C or Ctrl+Z ending or stopping the client where the design says it stays. 17 findings are already in the epic's ledger on `main` as located points or staged plans (thirteen seen by the second look, four by a reader's statement only); they are marked in `findings.md`, and the 7 that a staged plan covers in full stand under **Not worth a plan**. Plan the command model (C1) and the missing or differing verbs (C3) first, since several findings of C3 are differences between a document and the code that need the operator's word on which side is right; the catalogue pass (C2) touches most command files and runs last.
Counts: 2 blocker, 52 major, 131 minor, 20 polish
Duration: 1 h 13 min (2026-12-27 23:40 to 2026-12-28 00:53)
Looked at: 161 files read of 161 that exist in `pm-operator/src/main` (71959 lines, all Java; the module has no `src/main/resources`), each read in full by one of ten area readers, by their own statement; in twelve files of the package `tui` the nine licence-header lines were skipped. The main run read none of them itself. Beside them: the whole picocli model searched across all files by an eleventh reader (4 files read in full), and the tests searched by pattern by a twelfth (0 of 303 test files read in full, 6 partly).
Not looked at: the tests in full (by the rule of the reference file: a code audit opens a test only to confirm a behaviour; the pattern search is in `areas/x2-tests.md` with its counts, and 78 test files without `@EnableGeneratorController` were listed and not judged); the message catalogues and everything else of `pm-api` (not this module; searched by key only); the generated native-image metadata of this commit (no build was run; one reader read the generated files of a sibling worktree's build at another commit, said so, and nothing rests on it alone); any running behaviour (`not seen by rule`: a code audit starts nothing, so every "what the code does" is from reading); the design documents as a whole, which `full` asks for: each reader read the documents of its files, several only at the passages of its verbs or keys (`areas/*.md` say which lines), so the check "the design does not want this" of the 54 standing blockers and majors rests on the passages the reader and the second look opened, not on every document read whole; the ledger at the pin (the second look read the ledger in the main checkout, which is `main`, as the skill asks; the readers searched the pin's copy, which has no `located/` and not the plans staged since, so a reader's "not in the ledger" says little); the older reports of the client (the call said `baseline=none`); the **For the other kind** list of a visual report, which the reference file puts first: no report of the new cli visual series existed at the start (a trial of it ran beside this one and had no `report.md`), and the lists of the older terminal review were not looked for.

The findings are here with their heading and what would be right; `findings.md` beside this file has each in full: the place, the evidence, what the code does, the rule it breaks, the call that reaches it, the second look and the cluster. The check reads both files as one. Ids are given by severity, then by reader.

## Coverage

`coverage.md` holds the table of all 161 files with their lines, reader and state. In short:

| Reader | Files | Lines | Read in full | Areas it carried |
|---|---|---|---|---|
| g01-commands-a | 16 | 7598 | 16 | 1 to 6, 8, 12: the root, `plan`, `plans`, `project`, `projects`, `epic`, `find`, `catalogue`, `completion` |
| g02-commands-b | 11 | 9146 | 11 | 1 to 6, 12: `config`, `cleanup`, `credentials`, `roles`, `runtime`, `status`, `system`, `web` |
| g03-commands-c | 13 | 6250 | 13 | 1 to 6, 10, 12: `answer`, `accept-edit`, `drain`, `enrol-harness`, `lesson`, `needs`, `questions`, `recipe`, `reports`, `sweep` |
| g04-context-refusals | 26 | 4915 | 26 | 5, 8, 10, 12: context, gate, refusals, state directory, secrets, output safety |
| g05-console-jline | 16 | 7420 | 16 | 1, 5, 7, 10, 12: the console, its completer, notices, the stream follower |
| g06-root-dialogues | 16 | 10074 | 16 | 5, 6, 8, 10, 12: the entry, the start, hold, review, action and chat dialogues |
| g07-dialogue-actions-layout | 15 | 6152 | 15 | 5, 6, 10, 11, 12: the packages `dialogue`, `actions`, `layout` |
| g08-tui | 17 | 6008 | 17 (licence headers of 12 skipped) | 10, 11, 12: the package `tui` |
| g09-overview-app | 5 | 5600 | 5 | 10, 11, 12: the full-screen application |
| g10-levels | 26 | 8796 | 26 | 6, 11, 12: the levels of overview, plan view, epic view, projects, reports, system |
| x1-picocli-tree | none | | 4 beside the lists | 1 to 9 across all files, by search; area 9 (the native image) is its alone |
| x2-tests | none | | 0 of 303 test files | the tests that cannot fail, by pattern |

Areas 1 to 12 of the reference file were all carried by at least one reader. The command tree as registered, with the gate per verb, is in `command-tree.md`.

The design against the code, the first of the three questions of the reference file, is in `design-against-the-code.md`: per reader what `doc/design/terminal-client/` asks and the code implements, does not implement, or implements differently, with the places on both sides. The differences that are defects are findings (most of C3); the verbs the documents themselves list as open (`harness` for `client`, `workflows`, `waive`, `decline`, `unwaive`, `waivers`, `grant-access`, `decision-log export`, `discharge-owed`, `drop-capture`, `quality-report`, `audit verify`, `profile`) are listed there and are no findings. The second question (the class behind each row the last visual report has a finding on) was not answered, see **Not looked at**; the third (tests that cannot fail) is cluster C10.

## Findings

### CC-001 · blocker · `epic cancel` ends the epic and its plans without the question the design requires
Expected: the verb asks what the design names (plans too or left running, the reason) and sends only on the   confirmation, as `plan cancel` does through `ActionSupport.endWork`. Cluster C3; second look: reproduced.

### CC-002 · blocker · `PmOperator.call()` declares the generic `Exception`
Expected: the root declares the checked exceptions it can throw. Cluster C9; second look: reproduced.

### CC-003 · major · Three options of the design are not the options the verbs take (`--over-scope`, `--at-once`, `--time`)
Expected: the verbs take the options the design lists, or the design lists what the verbs take. Cluster C1; second look: reproduced.

### CC-004 · major · Verbs of the specification with no registered command, outside the design's open list
Expected: every verb of the command tree answers, or is listed as open with its owner. Cluster C3; second look: reproduced.

### CC-005 · major · `plan <id> --watch`, `--tokens` and `--components` are parsed and change nothing that is printed
Expected: `--watch` follows the activity until `q`; `--tokens` prints the tokens by phase and by role and   `--components` their raw components. Cluster none; second look: reproduced.

### CC-006 · major · `epic auto` reads every word but `on` as off, and sends an empty act without a word
Expected: a value outside `on|off` and a call that names nothing are usage errors before any request. Cluster C1; second look: reproduced.

### CC-007 · major · `project setup` and `project add` print "could not be read" for every refusal of the runtime
Expected: a refusal the runtime codes is printed with the texts of its code; only a body that cannot be read is   "unreadable". Cluster C4; second look: reproduced.

### CC-008 · major · `find` opens a project with `projects --filter <id>`, the design says `project <id>`
Expected: a project match names and opens `project <id>`. Cluster C3; second look: reproduced.

### CC-009 · major · `status --watch` is accepted and does nothing
Expected: `status --watch` prints the tree again as it changes, or the option does not exist. Cluster C1; second look: reproduced.

### CC-010 · major · The aspect `config ecosystems` does not exist; the steps count seven
Expected: the eighth aspect is a verb, the settings list has the rows of the design, and a step is counted of eight. Cluster C3; second look: reproduced.

### CC-011 · major · The common options `--no-input`, `--yes`, `--consent` exist on one aspect of seven
Expected: every aspect verb accepts the three common options with one spelling and one description. Cluster C1; second look: reproduced.

### CC-012 · major · The modes of `cleanup` are not exclusive: a second mode is dropped silently and `--all` alone releases everything
Expected: two modes on one command line, and `--all` without `--release`, are a usage error (exit 2) before anything is sent. Cluster C1; second look: reproduced.

### CC-013 · major · The action of `web devices` is a free positional: a mistyped action lists and exits 0, and `--all` turns any action into a revoke
Expected: the four actions are part of the grammar, an unknown one is a usage error (exit 2), and `--others`/`--all` are accepted with `revoke` only and not together. Cluster C1; second look: reproduced.

### CC-014 · major · `web open` opens a closed listener and issues a pairing code without asking
Expected: as one shell command the verb asks before it opens a closed listener or issues a code, and pairs when the listener was closed. Cluster C3; second look: reproduced.

### CC-015 · major · Prompt keys, words and whole German texts are fixed in Java, beside the catalogue
Expected: keys, words and texts of a prompt come from the catalogue; an option value is one word in every language. Cluster C2; second look: reproduced.

### CC-016 · major · Closed value sets are free strings: a wrong value is taken silently or shows a raw catalogue key
Expected: a value outside the listed set is refused at parsing as a usage error (exit 2) and the set is offered by completion. Cluster C1; second look: reproduced.

### CC-017 · major · `reports open` marks a report read that has no detail or cannot be read
Expected: both lines are printed and the report stays unread; only `reports read <report_id>` marks it. Cluster C4; second look: lowered from blocker.

### CC-018 · major · `reports open` refuses two details the design maps to a read verb
Expected: the activity path runs `plan <plan_id> --activity <task_id>`, a decision's path below a plan or an epic runs that `plan` or `epic`. Cluster C3; second look: reproduced.

### CC-019 · major · `accept-edit entry <entry_id>` of the specification is no registered form
Expected: the six forms the specification lists, or the specification's line without `entry`. Cluster C3; second look: reproduced.

### CC-020 · major · A target opened from a chat gets a second system terminal when the chat runs in a direct verb
Expected: the nested command draws and reads on the terminal the outer dialogue holds. Cluster C5; second look: reproduced.

### CC-021 · major · `plan cancel`, `plan abandon` and `epic cancel` without an id ask the reason and the consent, then post to an empty id
Expected: the missing id is a usage error before anything is asked or sent. Cluster C1; second look: reproduced.

### CC-022 · major · A refusal with a known code never prints the detail the runtime sent
Expected: the three lines of a known code carry the runtime's detail beside the catalogue's texts. Cluster C4; second look: reproduced.

### CC-023 · major · The QR code has a quiet zone of 2 modules and writes no colour sequence
Expected: a quiet zone of four modules and black modules on white whatever the theme. Cluster C3; second look: reproduced.

### CC-024 · major · The history file records an `answer` with the option it chose and with the operator's own words
Expected: an `answer` line reaches the history without the option, the words, the note and the reason. Cluster C5; second look: reproduced.

### CC-025 · major · A history file that fails its security check is written to all the same
Expected: a history file that cannot be verified is not used (no history file for this session), and the operator is told once. Cluster C5; second look: reproduced.

### CC-026 · major · Every line that starts with `plan`, `plans`, `projects` or `system` is run as a full-screen view
Expected: only a line that opens a view takes the view's rule; a line dialogue of `plan`/`projects`/`system` holds its notices as every dialogue does and reports its interrupt. Cluster C5; second look: reproduced.

### CC-027 · major · The number of a `needs` row is found with hand-kept option lists that miss `--words`
Expected: which token is the positional is read from the command model, so the operator's own words are never rewritten, and a row that names no plan is refused for `plan <n>`. Cluster C5; second look: reproduced.

### CC-028 · major · Ctrl+C while a verb runs without a prompt ends the whole console (staged: CR2-330, CR2-329)
Expected: Ctrl+C ends the running verb and the console keeps its prompt. Cluster none; second look: reproduced.

### CC-029 · major · On a terminal without cursor control a notice is still printed above the line at once
Expected: on the dumb rule a notice waits and is printed between lines, before the next prompt. Cluster C5; second look: reproduced.

### CC-030 · major · The client resolves the working directory's project by directory name, twice and by two different rules
Expected: one resolution of the checkout path, the one the runtime applies, and a refusal `project_not_enrolled` where it resolves none. Cluster C6; second look: reproduced.

### CC-031 · major · `plan chat` and `epic chat` end with exit code 0 and no line after Ctrl+C
Expected: `130` and the one "Left …" line when the chat is the verb of a shell command; `0` only where a view or the console opened it. Cluster C6; second look: reproduced.

### CC-032 · major · `epic next` raises the scope and writes the started line from its own arithmetic; the design starts one plan over an unchanged scope
Expected: the act `over_scope`, the flags `--over-scope`/`--no-over-scope`, the scope left as it is, and a started line that states what the runtime answered. Cluster C6; second look: reproduced.

### CC-033 · major · `StartPrompt.ask`, `askRaw` and `askInline` print the question outside the line reader that then edits the line
Expected: the prompt text is the `prompt` argument of `LineReader.readLine(String prompt)`. Cluster C6; second look: reproduced.

### CC-034 · major · A refused adoption is dropped without a word
Expected: the refusal is printed with its text and fix, and a run that may not ask ends with `1`. Cluster C6; second look: reproduced.

### CC-035 · major · The entry prints "Web access on …" whatever the runtime answered to opening the listener
Expected: a refused listener is shown as the runtime's refusal and no "✓" line claims the access. Cluster C6; second look: reproduced.

### CC-036 · major · A consent is granted by the other language's key
Expected: only the yes key of the interface language grants a consent; every other letter is answered with the keys offered. Cluster C6; second look: reproduced.

### CC-037 · major · A state answered in the other client ends the dialogue with a refusal
Expected: a link refused because the state moved on is followed by the new state, not by an error; a state changed while the prompt waits is announced and drawn. Cluster C6; second look: reproduced.

### CC-038 · major · A refused read of the state is printed as "could not be loaded", without the runtime's code
Expected: a refused read prints the title, cause and fix of its error code, as a refused answer does. Cluster C6; second look: reproduced.

### CC-039 · major · The menu of a held epic and of a failed landing offers acts from a table of the client
Expected: the menu offers the acts the runtime names for this hold, as it does for a plan: one act of a condition (the one it names), no retry on an integrity hold, "give up the removal" only for a move's removal. Cluster C6; second look: reproduced.

### CC-040 · major · `--no-input` stops at a server state as if a choice were missing
Expected: a server state is waited for without a terminal and the run stops at the first choice state the arguments do not answer. Cluster C6; second look: reproduced.

### CC-041 · major · `--no-input` names an option that does not exist
Expected: the line names the option of the verb that answers the state (`--landing pull-request|main|files`), or says that the state has none. Cluster C6; second look: reproduced.

### CC-042 · major · `q` does not leave while the server works, and what was typed answers the next state
Expected: `q` (German `v`) leaves the wait as `Ctrl+C` does, and input typed before a state was printed does not answer it. Cluster C6; second look: reproduced.

### CC-043 · major · By reading: one Ctrl+Z runs the suspend twice on the system terminal, so that after `fg` the process stops again
Expected: one Ctrl+Z stops the process once, and `fg` shows the view again. Cluster C7; second look: reproduced.

### CC-044 · major · By reading: an escape sequence the key map does not know is not swallowed, its tail is replayed as keys of the level
Expected: a key the level does not bind does nothing, as `Alt+letter` already does and as the filter bar already does with `consumeEscapeSequence()` (500-511). Cluster C7; second look: reproduced.

### CC-045 · major · The full-screen view reads only the first page of what waits and counts all pages
Expected: every item the count names is reachable in the view, or the view says that more are not loaded. Cluster C7; second look: reproduced.

### CC-046 · major · The abandon confirmation offers `j) ja` in German and accepts only `y`/`yes`
Expected: the answer the prompt offers is the answer the confirmation accepts, in both languages. Cluster C2; second look: reproduced.

### CC-047 · major · From the `projects` root the header never carries the counts
Expected: the counts of what needs the operator, runs and is paused stand in the header of the explorer and of the   levels opened from it. Cluster none; second look: reproduced.

### CC-048 · major · `Enter` on a node that waits leaves the view and prints the questions instead of opening the decision
Expected: `Enter` opens the decision itself. Cluster C7; second look: reproduced.

### CC-049 · major · Nine keys end in silence when the runtime refuses or cannot be reached
Expected: a key whose read is refused or unanswered leaves the refusal in the status row. Cluster C7; second look: reproduced.

### CC-050 · major · "Ended today" calls every plan that was not merged "failed"
Expected: the row names the plan's outcome with the word of the catalogue, as the ended-work level does. Cluster C8; second look: reproduced.

### CC-051 · major · "Ended today" is ordered by project, not by the time of the end
Expected: the band lists the plans that ended today with the last one first, across projects. Cluster C8; second look: reproduced.

### CC-052 · major · The console's completer offers `plan` and `epic` as the values of `system --by`
Expected: The values offered for an option are the ones that option of that verb accepts. Cluster none; second look: reproduced.

### CC-053 · major · Every usage error but an unknown verb, option or argument is printed in picocli's English
Expected: A usage error is a catalogue text in the interface language, whatever its kind. Cluster none; second look: reproduced.

### CC-054 · major · The test that the console's terminal is never built on the JNI provider builds its own terminal and reads no production code
Expected: the assertion fails when the client's own terminal is built on another provider than FFM (or `exec`). Cluster C10; second look: reproduced.

### CC-055 · minor · `epic instruct --action <unknown>` ends in an untranslated exception text and exit 1
Expected: an unknown value of a closed set is a usage error (exit `2`) in the catalogue's text. Cluster C1; second look: lowered from major.

### CC-056 · minor · Closed value sets are free strings: the completion script cannot complete them
Expected: the fixed values are part of the command model, so the script completes them. Cluster C1; second look: lowered from major.

### CC-057 · minor · Checks written after parsing end in three different ways, none through `ParameterException`
Expected: one way for an input the parser accepted and the verb refuses, with one exit code. Cluster none; second look: lowered from major.

### CC-058 · minor · `catalogue set` always sends `confirmed: true`, also where it could not know the member decides the host
Expected: `confirmed` is true only after the operator confirmed or gave `--yes`. Cluster C1; second look: not needed (never a blocker or major).

### CC-059 · minor · `@OperatorVerb` is read by no code and sits on reads and on the root
Expected: one classification of a verb, read by the code that gates. Cluster C9; second look: not needed (never a blocker or major).

### CC-060 · minor · Prompt keys and words are decided in code by language, not taken from the catalogue
Expected: keys and words come from the catalogue with their label. Cluster C2; second look: not needed (never a blocker or major).

### CC-061 · minor · A failed read is shown as an empty or a different result
Expected: a file or an answer that cannot be read says so; a coded refusal prints its code's text. Cluster C4; second look: not needed (never a blocker or major).

### CC-062 · minor · `client status` reports name, status and version, not the drift checks of the specification
Expected: per harness and scope the version, `bundle_outdated`, `bundle_modified` with entries, the enforcers. Cluster C3; second look: not needed (never a blocker or major).

### CC-063 · minor · `plans --json --ended` opens a terminal although a machine-readable run opens none
Expected: no terminal is created for a run that prints one document. Cluster C1; second look: not needed (never a blocker or major).

### CC-064 · minor · Options and branches without effect or without a place in the design
Expected: the design lists what the verbs take; nothing is parsed that does nothing. Cluster C1; second look: not needed (never a blocker or major).

### CC-065 · minor · One level of three is checked by hand in three commands and refused with exit 1, beside a literal exit 2 for the sibling case
Expected: one declaration of the level options and one exit code for a combination the grammar does not allow. Cluster C1; second look: not needed (never a blocker or major).

### CC-066 · minor · The timing options of `runtime stop|restart|upgrade` are declared three times; contradicting forms are dropped silently
Expected: one declaration of the timing, and forms the design writes as separate lines are not combinable. Cluster C1; second look: not needed (never a blocker or major).

### CC-067 · minor · `runtime upgrade --notes` and `--withdraw` fail with a generic error when no runtime runs
Expected: the verb starts the runtime like every verb outside the closed list, or answers its own "not running" line. Cluster C4; second look: not needed (never a blocker or major).

### CC-068 · minor · A refused change of `config consents` exits 0, and an unknown `--withdraw` kind answers "No consent is remembered."
Expected: a change that was not applied is not reported as done, and the refusal names the kind that was not found. Cluster C4; second look: not needed (never a blocker or major).

### CC-069 · minor · The conflict path of `config documents` prints an unsanitized value under a key of the web client and does not read a broken body
Expected: the terminal's own conflict text with a sanitized, translated value, and a `--yes` text that says what it answers. Cluster C4; second look: not needed (never a blocker or major).

### CC-070 · minor · `config cleanup` parses its durations by hand and ends three kinds of wrong input with three exit codes
Expected: a value that is no duration is a usage error of the option, named with the option. Cluster C1; second look: not needed (never a blocker or major).

### CC-071 · minor · The store confirmation of `credentials` offers `?` and takes it as "back"
Expected: `?` explains, an unknown key asks again. Cluster C2; second look: not needed (never a blocker or major).

### CC-072 · minor · Commands are built by hand as helpers of other commands and carry mutable state set from outside
Expected: reading the settings and storing a credential are plain collaborators, not picocli command objects built past the factory. Cluster C9; second look: not needed (never a blocker or major).

### CC-073 · minor · `system --watch` ends silently with exit 0 when the stream cannot be opened, and a local refusal of `web pair` is thrown as `IOException`
Expected: a watch that cannot follow says so; a refusal is a refusal type. Cluster C4; second look: not needed (never a blocker or major).

### CC-074 · minor · The answer type of a part is never read: several options and a value are asked as one choice
Expected: a part is asked in the form its answer type names, or the dialogue says that this client cannot answer it and sends nothing. Cluster C6; second look: reproduced; main run set minor from major.

### CC-075 · minor · `--action` of `answer` is a free string checked after the decision is read; an unknown value exits 3 on stdout
Expected: an unknown value of `--action` is a usage error (exit `2`) before any request, and the completion offers the values. Cluster C1; second look: lowered from major.

### CC-076 · minor · A missing sub-verb or required argument ends five different ways, none through a `ParameterException`
Expected: one way for a missing sub-verb and one for a missing required argument, with the exit code of the table. Cluster C1; second look: not needed (never a blocker or major).

### CC-077 · minor · The keys of the decision dialogue are hard-coded per language in the class; their labels come from the catalogue
Expected: the letter a prompt accepts is read from the same catalogue entry that shows it. Cluster C2; second look: not needed (never a blocker or major).

### CC-078 · minor · A dialogue key wins over an option that has the same key; the direct form decides the other way
Expected: one rule for both forms, stated in the design. Cluster C6; second look: not needed (never a blocker or major).

### CC-079 · minor · Branches behind the operator gate that no call reaches, one with an English literal and one option without effect
Expected: no option without effect and no branch the gate excludes. Cluster C9; second look: not needed (never a blocker or major).

### CC-080 · minor · The confirmations of `accept-edit` and `enrol-harness` take any word that starts with `y` or `j`, beside `Answers.isYes`
Expected: one yes, and one handling of a failed read, for both confirmations. Cluster C2; second look: not needed (never a blocker or major).

### CC-081 · minor · `reports open` prints a refused detail without stripping control sequences, and a malformed escape in a detail ends as a JDK message
Expected: every text of a report that reaches the terminal is stripped, and an unreadable detail is the refusal `operator.reports.open_refused`. Cluster C4; second look: not needed (never a blocker or major).

### CC-082 · minor · `reports read --all` accepts a `204` and then parses its empty body
Expected: a `204` prints the count of the ids that were sent, or is not accepted. Cluster C4; second look: not needed (never a blocker or major).

### CC-083 · minor · `LoadRefusal` formats the fix line without the arguments its text names
Expected: the full-screen level shows the same fix line as the printed refusal, with the project id. Cluster C4; second look: not needed (never a blocker or major).

### CC-084 · minor · Three parsers read the refusal body and accept different shapes
Expected: one reading of a refusal body, so a body the printed path names by its code is not the unknown refusal   in a level or in `StartActException.code()`. Cluster C4; second look: not needed (never a blocker or major).

### CC-085 · minor · `verifyAct` turns the gate's refusal into a local refusal: exit code 1, wrong cause and fix, JSON code `refused`
Expected: a refusal of the operator checks keeps code 4, the gate's three texts and `operator_checks` on every   way it leaves. Cluster C4; second look: not needed (never a blocker or major).

### CC-086 · minor · The closed list of direct file reads is incomplete and guards only its own constants
Expected: one statement of the closed list that matches the specification and that every direct read passes, or   no class that says it enforces one. Cluster C9; second look: not needed (never a blocker or major).

### CC-087 · minor · `enrol-harness` runs the version probe in the client process and resolves the executable from the probe's first word or the client id
Expected: the probe runs as the specification says, and the path recorded is that of `headless.executable`. Cluster C3; second look: not needed (never a blocker or major).

### CC-088 · minor · English sentences of exceptions reach the operator beside the catalogue
Expected: every sentence the operator reads comes from the catalogue in the interface language. Cluster C4; second look: not needed (never a blocker or major).

### CC-089 · minor · `StartActException` is an unchecked exception for a refusal the dialogue is meant to recover from
Expected: a runtime refusal is a checked failure like `OperatorRefusedException`, which the same class throws two   methods further down for the same condition. Cluster C9; second look: not needed (never a blocker or major).

### CC-090 · minor · A test switch read from the process sits in the production browser opener, beside the injected seam
Expected: the context's `BrowserOpener` seam is the one way a test replaces the browser. Cluster C9; second look: not needed (never a blocker or major).

### CC-091 · minor · Two `TerminalTitle.set` overloads read `System.getenv()` and assume a terminal; no production code calls them
Expected: one entry that takes the environment and the terminal flag from the context. Cluster C9; second look: not needed (never a blocker or major).

### CC-092 · minor · A refused read of the listener's state is reported as "the runtime reports no address"
Expected: a refused read is shown as that refusal, as the pairing request's refusal is at `:229-232`. Cluster C4; second look: not needed (never a blocker or major).

### CC-093 · minor · A level's read failure is given the raw message as its cause
Expected: one way to build the refusal of a failed read, the catalogue's cause. Cluster C4; second look: not needed (never a blocker or major).

### CC-094 · minor · The history search ends at ESC and leaves the rest of a key's sequence in the input (staged: CR2-320)
Expected: a key sequence is read as one key. Cluster C5; second look: not needed (never a blocker or major).

### CC-095 · minor · `--by` and `--project` values are a list of the completer, not of the option (staged: CR2-318)
Expected: the values of an option are declared once, on the option, and both completions read them there. Cluster C5; second look: not needed (never a blocker or major).

### CC-096 · minor · The console's own words are kept in five places that can drift
Expected: one table of the console's own commands (word, alias target, description key, sub-words) that dispatch, help and completer read. Cluster C5; second look: not needed (never a blocker or major).

### CC-097 · minor · Tab offers ids for five places only; a project's verbs and the sub-verbs of a plan or epic get none (staged: CR2-311, CR2-317)
Expected: an id is offered wherever the command model has an id parameter. Cluster C5; second look: not needed (never a blocker or major).

### CC-098 · minor · Tab reads the runtime on the reading thread with no bound
Expected: a completion read has the bound the console's other reads have and offers the verbs when it runs out. Cluster C5; second look: not needed (never a blocker or major).

### CC-099 · minor · The console never closes the terminal it created
Expected: the console closes the terminal it opened, in a `finally` that covers the entry flow too. Cluster C5; second look: not needed (never a blocker or major).

### CC-100 · minor · The window title is written from the event threads past the line reader (staged: PLAN-UI3-20, deliverable 5)
Expected: one writer at a time: what another thread sends goes through the reader's lock or is held while a view draws. Cluster C5; second look: not needed (never a blocker or major).

### CC-101 · minor · The notice of a decision builds its command by hand
Expected: the notice prints the command `needs` prints for the item. Cluster C5; second look: not needed (never a blocker or major).

### CC-102 · minor · Literal fallbacks in notices, one of them a command that cannot work
Expected: a value the event does not carry is the catalogue's word (`common.unknown`), and an item without an id gets `questions` as its command, as the table says. Cluster C5; second look: not needed (never a blocker or major).

### CC-103 · minor · Values of one-line notices are not all reduced to one line
Expected: `sanitizeLine` for every value of a one-line notice. Cluster C5; second look: not needed (never a blocker or major).

### CC-104 · minor · A lifecycle state this version does not know prints a catalogue key and the wire word
Expected: the catalogue's word for an unknown state, never the key or the wire word. Cluster C5; second look: not needed (never a blocker or major).

### CC-105 · minor · `bundle_drift` of the design has no kind, no badge and no command
Expected: the row of the design, or the design marks the kind as an open item. Cluster C3; second look: not needed (never a blocker or major).

### CC-106 · minor · Code no call reaches: the masked secret read and the earlier notice blocks
Expected: removed; a secret is never read through `readLine`. Cluster C9; second look: not needed (never a blocker or major).

### CC-107 · minor · The leave key of the chat's writing prompt is a literal in Java, twice
Expected: the leave key is a catalogue text like the stop key, read in one place. Cluster C2; second look: not needed (never a blocker or major).

### CC-108 · minor · Refusals of the action, hold, review and plan-settings dialogues go to stdout when the verb runs as one shell command
Expected: the refusal that ends the verb is written to the verb's stderr. Cluster C6; second look: lowered from major.

### CC-109 · minor · `--description -` reads `System.in` to its end and closes it, also inside the console
Expected: standard input is read without closing it, and `-` is refused where the input is the terminal the console reads. Cluster C6; second look: reproduced; main run set minor from major.

### CC-110 · minor · Under `--no-input` the client answers "copy or move" itself
Expected: the run stops at the state with exit `3` and the line naming `--copy | --move`. Cluster C6; second look: lowered from major.

### CC-111 · minor · Keys of links are literals in the code, not texts of the catalogue
Expected: each key is read from `operator.key.<relation>` (as `ReviewDialogue` and `askProposal` do), so a relation has one key per language. Cluster C2; second look: not needed (never a blocker or major).

### CC-112 · minor · Yes/no confirmations take Enter and any other input as a silent "no"
Expected: Enter prints `Type y or n.` and asks again; an input that is not offered is answered with one line and the same prompt. Cluster C2; second look: not needed (never a blocker or major).

### CC-113 · minor · `q` leaves the hold and the review without the line that Ctrl+C prints; `--no-input` ends a hold with 3 and no line
Expected: one "Left …" line on both ways, and the missing choice named under `--no-input`. Cluster C6; second look: not needed (never a blocker or major).

### CC-114 · minor · The client keeps its own lists of what an act is and when a proposal may come
Expected: the hold's offered acts and their "cannot be undone" mark, and whether the role may propose, are read from what the runtime reports. Cluster C6; second look: not needed (never a blocker or major).

### CC-115 · minor · A later decomposition run prints the step counter `[3/3]`
Expected: no counter outside the start. Cluster C6; second look: not needed (never a blocker or major).

### CC-116 · minor · Agreeing to a decomposition can end or repeat without a reason
Expected: both cases say what the runtime answered. Cluster C6; second look: not needed (never a blocker or major).

### CC-117 · minor · Plan settings: a second conflict, a retry that came too late and an unknown group end without a line
Expected: each of the three says what happened (`common.conflict.changed`, `control.settings.too_late`, a refusal of the group). Cluster C6; second look: not needed (never a blocker or major).

### CC-118 · minor · Runtime texts printed without the control-sequence strip in the action and settings dialogues
Expected: every runtime string passes `OutputSafety.stripControlSequences` before it is printed. Cluster C6; second look: not needed (never a blocker or major).

### CC-119 · minor · The web consent reads with the line reader on a dumb terminal, which the where prompt beside it avoids
Expected: both prompts of the entry read by the same rule. Cluster C6; second look: not needed (never a blocker or major).

### CC-120 · minor · After the onboarding dialogue the badges are formatted in the locale of the start, not the dialogue's
Expected: one locale for everything printed after the dialogue. Cluster C6; second look: not needed (never a blocker or major).

### CC-121 · minor · English literals as the message of exceptions that can reach the operator
Expected: a catalogue text, or an exception type the handler maps to one. Cluster C6; second look: not needed (never a blocker or major).

### CC-122 · minor · The project and plan selectors stop after three answers that name nothing
Expected: the same prompt again, until an answer or the leave key. Cluster C6; second look: not needed (never a blocker or major).

### CC-123 · minor · The dependency of a decision part is read out of the runtime's English sentence
Expected: the part number and the answer as fields, or a message key with arguments as the chat's narrative lines carry them. Cluster C6; second look: not needed (never a blocker or major).

### CC-124 · minor · A run with `--no-input` opens a terminal and a line reader for the width of a list
Expected: the width comes from the context without a reader. Cluster C6; second look: not needed (never a blocker or major).

### CC-125 · minor · Values of the runtime reach a prompt without the control characters removed
Expected: every value of the runtime in a prompt is printed after the control characters and sequences are removed, as in the content. Cluster C6; second look: lowered from major.

### CC-126 · minor · A flat state gets its last link as the `Enter` default
Expected: `Enter` takes only a link the runtime marks; without one it asks again. Cluster C6; second look: not needed (never a blocker or major).

### CC-127 · minor · The client holds tables about states that the runtime does not report
Expected: what a state is and where it belongs comes from what the runtime reports; a state the client does not know is shown without a step, not under "Done". Cluster C6; second look: not needed (never a blocker or major).

### CC-128 · minor · English words stand in catalogue sentences as "what is needed"
Expected: what is needed is a text of the catalogue or the option that answers the state; for a consent `--consent <kind>`. Cluster C6; second look: not needed (never a blocker or major).

### CC-129 · minor · The dialogues count characters where the views count cells
Expected: one measure for a row, the one of `TuiLayout.displayWidth`. Cluster C8; second look: not needed (never a blocker or major).

### CC-130 · minor · An action or act the client does not know gets its wire name as label and the name of a catalogue key as mnemonic
Expected: an action without a text is left out or shown by a catalogue fallback, never with a key name as its key; a clash is a refusal the view shows, not an exception. Cluster C6; second look: not needed (never a blocker or major).

### CC-131 · minor · The leave key and the consent letters are literals of the code
Expected: the leave key is a text of the catalogue like every other key. Cluster C2; second look: not needed (never a blocker or major).

### CC-132 · minor · An epic answered with 200 is raised as a refusal after a search for a substring
Expected: an answer the client cannot read prints the client's own text. Cluster C6; second look: not needed (never a blocker or major).

### CC-133 · minor · A secret falls back to the echoing line reader when the prompt has no terminal
Expected: a secret without a terminal is refused, never read with the echo on. Cluster C6; second look: not needed (never a blocker or major).

### CC-134 · minor · A waiting state without links ends an interactive dialogue as "missing input", in the console without a line
Expected: the client says that the state offers nothing to answer here. Cluster C6; second look: not needed (never a blocker or major).

### CC-135 · minor · The suspend handler and the loop both write the terminal: a frame can be drawn on the normal screen while the process is about to stop
Expected: only the loop thread draws; a signal only asks it to. Cluster C7; second look: not needed (never a blocker or major).

### CC-136 · minor · `suspendFor` enters the alternate screen again when the dialogue threw
Expected: after an error in the dialogue the terminal stays on the normal screen until the view decides to draw again. Cluster C7; second look: not needed (never a blocker or major).

### CC-137 · minor · Keys are bound in three places beside the registry, and the registry's arrow triggers are glyphs, not keys
Expected: one declaration per key, which the binding, the footer and the help overlay all read. Cluster C7; second look: not needed (never a blocker or major).

### CC-138 · minor · The display width is computed by five hand-written loops in three classes (and three more outside the package)
Expected: one function that measures and one that cuts, used by all. Cluster C8; second look: not needed (never a blocker or major).

### CC-139 · minor · The filter bar waits 20 ms for the rest of an escape sequence, the levels 100 ms
Expected: one timing for one ambiguity. Cluster C7; second look: not needed (never a blocker or major).

### CC-140 · minor · The header draws a breadcrumb that fits without removing control sequences
Expected: the layout removes control sequences from every text it draws, the header included. Cluster C7; second look: not needed (never a blocker or major).

### CC-141 · minor · A failed `/bin/kill` marks the loop thread interrupted and is otherwise silent
Expected: the interrupt flag is set for an interruption only, and a suspend that could not happen is told. Cluster C7; second look: not needed (never a blocker or major).

### CC-142 · minor · `run()` checks only the size; the caller that passes a refused verdict would enter the alternate screen
Expected: the one verdict of `availability` decides in `run()` too. Cluster C7; second look: not needed (never a blocker or major).

### CC-143 · minor · The header's longest wait is never computed or handed to the frame
Expected: beside the needs count the header names the longest of these waits. Cluster C7; second look: lowered from major.

### CC-144 · minor · `systemBanner` and `systemBannerFromEvent` are written by three threads without a guard
Expected: the pair is replaced as one value under one guard, as the class does for `refusals`. Cluster C7; second look: lowered from major.

### CC-145 · minor · A parse failure on a reading thread ends the thread, and the header keeps saying connected
Expected: a reading thread survives an answer it cannot parse, or the view shows that it lost the stream. Cluster C7; second look: not needed (never a blocker or major).

### CC-146 · minor · `applyRefreshedData` reads the view stack from the stream and recovery threads outside the monitor
Expected: the stack is read under the monitor that guards it everywhere else. Cluster C7; second look: not needed (never a blocker or major).

### CC-147 · minor · The notice buffer stays active while a dialogue of the view runs
Expected: as the design says, or the design is changed to what the code does. Cluster C7; second look: not needed (never a blocker or major).

### CC-148 · minor · The runtime menu's mnemonics are literals in the code, not texts of the catalogue
Expected: one source of a menu's mnemonics, the catalogue, in the language of the client. Cluster C2; second look: not needed (never a blocker or major).

### CC-149 · minor · `E` on an overview row that names no project opens the first project's ended work
Expected: `E` opens the ended work of the row's project, and nothing (with a reason) where the row has none. Cluster C7; second look: not needed (never a blocker or major).

### CC-150 · minor · The completion level's footer offers `Enter open`, and `Enter` does nothing there
Expected: a level's footer names only keys that act on it. Cluster C7; second look: not needed (never a blocker or major).

### CC-151 · minor · The system level follows `Work` and `p` differently from the design
Expected: as the design says, or the design names the one-project form. Cluster C7; second look: not needed (never a blocker or major).

### CC-152 · minor · Logic that exists twice (the class and a level, or two places of the class)
Expected: one place per rule. Cluster C9; second look: not needed (never a blocker or major).

### CC-153 · minor · `redrawSoon` raises `WINCH` into whatever handler is installed
Expected: the model is marked changed for the loop; no signal is sent to a reader that did not resize. Cluster C7; second look: not needed (never a blocker or major).

### CC-154 · minor · A held plan is drawn with the sign of a paused one
Expected: a held plan carries `!` on every level. Cluster C8; second look: lowered from major.

### CC-155 · minor · The head of an ended plan prints the wire word of its outcome
Expected: the head names the outcome with the word of the catalogue, in the form of `operator.plan.header.ended`. Cluster C8; second look: lowered from major.

### CC-156 · minor · Width, truncation, wrapping and padding computed beside `TuiLayout`
Expected: a cell's width, its cut and its padding come from the one place of the `tui` package. Cluster C8; second look: not needed (never a blocker or major).

### CC-157 · minor · The folded need group row is laid out by hand, with a width that depends on the language
Expected: the group row is laid out by the shared row layout, its label column as wide as its texts. Cluster C8; second look: not needed (never a blocker or major).

### CC-158 · minor · One state is turned into a sign, a role and a word in parallel switches that already differ
Expected: one table per closed list gives the sign, the role and the word of a state. Cluster C8; second look: not needed (never a blocker or major).

### CC-159 · minor · Five `clean` methods with five results
Expected: one cleaning of a runtime text for a cell, in one place. Cluster C8; second look: not needed (never a blocker or major).

### CC-160 · minor · The pull request number, the unmeasured tasks, a need's scope and a worker's row are each formatted twice
Expected: each of these is formatted in one place, and that place reads the catalogue. Cluster C8; second look: not needed (never a blocker or major).

### CC-161 · minor · Texts and signs written as literals in a level
Expected: a word shown to the operator comes from the catalogue, a sign from `Glyphs`. Cluster C2; second look: not needed (never a blocker or major).

### CC-162 · minor · A value outside a closed list is printed as the wire sent it
Expected: one answer for a value outside a closed list, and it is a word of the catalogue. Cluster C8; second look: not needed (never a blocker or major).

### CC-163 · minor · The language is decided by a string test in three places
Expected: the catalogue (or the display layer of `pm-api`) answers what depends on the language; a role is decided   from a served value, not from a rendered text. Cluster C8; second look: not needed (never a blocker or major).

### CC-164 · minor · The explorer's menu writes its keys by hand beside the registry
Expected: the menu takes the key of an action from the registry. Cluster C8; second look: not needed (never a blocker or major).

### CC-165 · minor · The epic view reads a landing's analysis out of the text of an event
Expected: the level shows what the epic resource serves as landings and their analysis, or nothing. Cluster C8; second look: not needed (never a blocker or major).

### CC-166 · minor · The tokens by phase overwrite each other under one title, and every part carries the total's floor
Expected: the parts add up to the total, and a part is a floor only when one of its own tasks was not measured. Cluster C8; second look: not needed (never a blocker or major).

### CC-167 · minor · `ChangesLevel` guards one of its five fields and reads that one three times in a call
Expected: the class states the lock its callers must hold, or reads its state once per call. Cluster C8; second look: not needed (never a blocker or major).

### CC-168 · minor · Help texts of 64 commands, 245 options and 69 parameters exist only as English literals in the annotations
Expected: Every description a help page or a completion menu shows comes from the catalogue in the interface language. Cluster none; second look: reproduced; main run set minor from major.

### CC-169 · minor · Three places build a `CommandLine`, and two of them differ from the root
Expected: One construction of the configured command line, used by every caller. Cluster C1; second look: not needed (never a blocker or major).

### CC-170 · minor · `--json` and `--no-input` are read from the raw arguments beside the parser
Expected: Whether a run is machine-readable is what the parser matched. Cluster C1; second look: not needed (never a blocker or major).

### CC-171 · minor · Option groups are declared again in every command; two mixins cover 5 of about 130 repeated declarations
Expected: A group the design names once (`<level>`, `<source>`, `common`, `01-commands.adoc:132-137`) is declared once. Cluster C1; second look: not needed (never a blocker or major).

### CC-172 · minor · Exclusions are checked by hand in at least 14 places and end three different ways, one with a literal English sentence
Expected: Two flags that exclude each other are refused the same way on every verb, with a catalogue text. Cluster C1; second look: not needed (never a blocker or major).

### CC-173 · minor · Exit code 3 is produced in thirty catch blocks; the handler maps an escaping `MissingInputException` or `StartLeftException` to 1
Expected: The mapping of "not finished" to 3 holds in one place, so a verb that forgets the catch still exits 3. Cluster C1; second look: not needed (never a blocker or major).

### CC-174 · minor · `epic next` installs a resource bundle of its own that the root replaces
Expected: One way the descriptions reach picocli. Cluster C1; second look: not needed (never a blocker or major).

### CC-175 · minor · The root's no-argument constructor and its `context == null` branch are reached by no call
Expected: The root has the one constructor the factory rule of the module uses, and a non-null context. Cluster C9; second look: not needed (never a blocker or major).

### CC-176 · minor · Four places read the process environment directly although the context carries it
Expected: The environment is read from the context everywhere. Cluster C9; second look: not needed (never a blocker or major).

### CC-177 · minor · `printAboveIfOpen` after `stop()` returns before the closed terminal is touched; the catch the test is named for is never reached
Expected: one test in which `printAbove` is reached on a closed terminal, so that the catch and its rethrow while   running are what decides the result. Cluster C10; second look: not needed (never a blocker or major).

### CC-178 · minor · "Esc leaves the field with nothing sent" types no name, so the match it excludes cannot appear whatever Esc does
Expected: a positive control beside the negative claim, as the next test has it (`assertTrue(output.contains(FIELD_PROMPT), output)`,   line 854), and an input that would list the match if Esc did not leave. Cluster C10; second look: not needed (never a blocker or major).

### CC-179 · minor · The ended row at 80 columns is asserted only by the text the test filtered for
Expected: at 80 columns an assertion on what the row keeps and what it drops there. Cluster C10; second look: not needed (never a blocker or major).

### CC-180 · minor · "a level without a snapshot says it could not read one" asserts only that the row's text is not null
Expected: the row's text is compared with the catalogue's sentence ("Failed to load the system view; reload with   r.", `pm-api/src/main/resources/messages/system.en.properties:320`). Cluster C10; second look: not needed (never a blocker or major).

### CC-181 · minor · "the epic view closes rows" asserts `assertNotNull` on a method that returns non-null for every non-null row
Expected: the row the selection goes to, and that the closed rows have left `rows(...)`. Cluster C10; second look: not needed (never a blocker or major).

### CC-182 · minor · `everyKindIsGrouped`: the loop over all kinds cannot fail, and `OVERDUE` is in none of the lists that can
Expected: every kind is compared with its group, `OVERDUE` included. Cluster C10; second look: not needed (never a blocker or major).

### CC-183 · minor · The start budget of PM-TECH-3 is asserted only on the native image; on the packaged JAR the test named for it cannot fail on the budget
Expected: the test either asserts the budget or says in its name and outcome that it only measured (an   assumption that reports a skip instead of a pass). Cluster C10; second look: not needed (never a blocker or major).

### CC-184 · minor · "the overview leaves the input on the prompt line" is satisfied by an empty output
Expected: the exit code and the prompt text the line ends with are asserted, so that a run that printed nothing   fails. Cluster C10; second look: not needed (never a blocker or major).

### CC-185 · minor · Test classes that take input data from hand-written literals and carry no `@EnableGeneratorController`
Expected: input from `Generators`, the class annotated; literals only where they are the expectation. Cluster C10; second look: not needed (never a blocker or major).

### CC-186 · polish · Comments that no longer say what the code does
Expected: the package and class comments describe the package as it is. Cluster C9; second look: not needed (never a blocker or major).

### CC-187 · polish · `SystemCommand` is public with public statics; `--project .` is tested again after it was resolved
Expected: package-private where nothing outside the package needs it; one place that knows `.`. Cluster C9; second look: not needed (never a blocker or major).

### CC-188 · polish · Printed columns are padded by `String.length()` and `%-Ns`, not by the display width the module computes
Expected: one measure of width for every printed column. Cluster C8; second look: not needed (never a blocker or major).

### CC-189 · polish · The answer dialogue reads the terminal width once; the prompt wraps at the live width
Expected: one width per printed block, the terminal's at the time it is printed. Cluster C6; second look: not needed (never a blocker or major).

### CC-190 · polish · `sweep` says that the runtime serves no sweep on stdout and exits 1
Expected: a line that ends the verb with `1` goes where the other refusals of the module go, stderr. Cluster C4; second look: not needed (never a blocker or major).

### CC-191 · polish · `StartAnswers` keeps a check no call reaches and a second way to fill it
Expected: one way to fill the carrier and no unreachable refusal. Cluster C9; second look: not needed (never a blocker or major).

### CC-192 · polish · `SecretReader` clears `ISIG` a second time; JLine 4.7.1's raw mode already does
Expected: the comment and the extra `setAttributes` match the library version the build uses. Cluster C5; second look: not needed (never a blocker or major).

### CC-193 · polish · Utility classes by hand, a Javadoc written twice, a Sonar rule switched off
Expected: `@UtilityClass`; one Javadoc; the finding fixed or dismissed on the operator's word. Cluster C9; second look: not needed (never a blocker or major).

### CC-194 · polish · The bounded read exists twice, and the second copy has lost the clamp the first one explains
Expected: one helper. Cluster C9; second look: not needed (never a blocker or major).

### CC-195 · polish · The typed word `Enter` accepts a multiple choice
Expected: an input the prompt does not offer is answered with the keys offered. Cluster C6; second look: not needed (never a blocker or major).

### CC-196 · polish · Texts of the speech role fall back to the word "Done"
Expected: a label lookup of its own, without the step's fallback. Cluster C6; second look: not needed (never a blocker or major).

### CC-197 · polish · A run that answers 32 states by itself returns the last one without a word
Expected: the bound is reported as a refusal, as in `enter`. Cluster C6; second look: not needed (never a blocker or major).

### CC-198 · polish · Small things in `WorkActionsClient`
Expected: the revision keeps its type; a query value is encoded as one; the suppression is either needed everywhere or nowhere. Cluster C9; second look: not needed (never a blocker or major).

### CC-199 · polish · Comments and Javadoc that say something else than the code
Expected: the comment states what the code does. Cluster C9; second look: not needed (never a blocker or major).

### CC-200 · polish · The sequence that leaves the alternate screen is written three times; `BodyLine` is a class of two final fields
Expected: one method leaves the screen; a data carrier is a record. Cluster C9; second look: not needed (never a blocker or major).

### CC-201 · polish · `run` hands an unavailable terminal to the driver, which checks the size alone
Expected: the branch returns the verdict without a driver. Cluster C7; second look: not needed (never a blocker or major).

### CC-202 · polish · Javadoc that names what is not there
Expected: the Javadoc names the parameters and the anchors that exist. Cluster C9; second look: not needed (never a blocker or major).

### CC-203 · polish · The package says its classes never talk to the runtime; `PlanChangeSizes` does
Expected: the package text and the classes agree. Cluster C9; second look: not needed (never a blocker or major).

### CC-204 · polish · Small leftovers in the models
Expected: final where a field is set once; no parameter, literal or comment that carries nothing. Cluster C9; second look: not needed (never a blocker or major).

### CC-205 · polish · Assertions on a value that cannot be otherwise
Expected: the line is removed or replaced by what the test means (in `TuiViewStackTest` "no act throws" is   already said by the calls above it). Cluster C10; second look: not needed (never a blocker or major).

## For the other kind

For `/ui-audit cli visual`: what the code makes the readers suspect about a screen, with the verb and state to look at. Nobody looked. (Also in `for-the-other-kind.md`.)


**From g01-commands-a**

- `plan findings <id>` and `plan watches <id>` print the runtime's JSON body as it came, without `--json`
  (`PlanCommand.java:1194`, `:1223`); `epic findings|watches` do the same when no terminal is attached
  (`EpicCommand.java:968`, `:1000`). Look at `pm-operator plan findings <id>` in a terminal.
- Raw bodies as a fallback: `plan <id>` with a body the parser cannot read (`PlanCommand.java:380`),
  `plan <id> --activity` (`:359`), `plan report` (`:1354`), `plan resolve` (`:1797`), `epic <id>` (`EpicCommand.java:311`).
- Columns padded by `String.length()` and `%-Ns`, not by display width: `projects --list` (`ProjectsCommand.java:346`,
  the fixed rule of 77 at `:229`), `plan report` (`PlanCommand.java:1689-1694`, `:1311`), `project release`
  (`ProjectCommand.java:877-895`), `epic decompose` (`DecomposeCommand.java:402`), `catalogue show`. Look at each with
  a CJK or emoji title and at a width below 80.
- `epic <id>` is cut at a fixed 80 columns whatever the terminal's width (`EpicCommand.java:134-139`).
- `plan <id>` prints `tokens so far` with a hint (`operator.plan.tree.tokens_hint`, `PlanCommand.java:721-725`); the
  option that hint is likely to name prints nothing more (finding CC-005). Look at `plan <id> --print` then `--tokens`.
- `epic auto <id>` without a word prints `Automatic for <id>: ` with nothing behind the colon.
- `catalogue set` prints its confirmation prompt before it knows whether a terminal answers
  (`CatalogueCommand.java:324-328`).
- `plan report` head: the report word is lower-cased in every language but German (`PlanCommand.java:1399-1401`).

**From g02-commands-b**

- `StatusCommand.printFitted` fits every line to a fixed 80 columns (`StatusCommand.java:181-185`, `:588`) whatever the terminal's width; whether a wide terminal should use its width is a question for the screen audit.
- `StatusCommand.renderProjectNode` builds the marker column with `String.format("! %-2d ", …)` (:696): a project with 100 or more needs is one cell wider than the others.
- `SystemCommand.paintSystemStates` colours state words by searching the finished line for the translated word (`SystemCommand.java:357-370`, `:414-435`); a title or model name that contains such a word would be coloured too.
- `SystemCommand.modelExtrasStart` assumes the extras of a model row begin after column 22 and three blanks (:400-407).
- `CredentialsCommand` `status` prints one line `entry  <provider hint>` per call (`CredentialsCommand.java:677-678`); whether that is the designed status screen should be looked at on the screen.
- `ConfigCommand.confirmApply` with an unknown `--mode` shows a catalogue key in the question (finding CC-016).

**From g03-commands-c**

- `answer <id>` at 60 to 70 columns with a long recommended label: the prompt row is wrapped between keys and the `[Enter]` part painted (`AnswerCommand.java:863-874`); look at the wrapped row and at the same dialogue after a resize (finding CC-189).
- `answer <id>` on a decision with one part and its description equal to the question: the question is printed once in the place role (`:505-510`, `:2055-2057`); look that it is not missing or doubled when the texts differ only in white space.
- `answer <id>` on a costly decision answered in own words: the confirmation offers `Enter`, `?` and leave, no `b) back` (`:2476-2482` against `:2700-2731`).
- `questions` with a long id or scope: columns are `%-6s %-15s` (`QuestionsCommand.java:162`); a full address (`<scope>/<id>`) is longer than 6 and shifts the row. The phase is printed as its wire value (`:147`), while the dialogue shows the catalogue word (`AnswerCommand.java:2963-2973`).
- `enrol-harness <id>` with a long executable path: values are cut at 66 with an ellipsis (`EnrolHarnessCommand.java:237-243`), the table is `labelWidth + 132` wide; look at it at 80 columns. `accept-edit` likewise: 144 columns (`AcceptEditCommand.java:89-93`).
- `reports` and `needs` print for a fixed width of 80 (`ReportsCommand.java:62`, `NeedsCommand.java:147`) whatever the terminal has.
- `sweep` in German: the label column is 37 wide by `length()` (`SweepCommand.java:106`).
- `plan cancel <id>` result line uses the parameter `plan` for an epic too (`ActionSupport.java:264-268`); look at `epic cancel`.
- `pm-operator answer <id>` (shell) → `h` → `o`: the state of finding CC-020.

**From g04-context-refusals**

- `pm-operator web pair` and console `web qr`, on a dark theme and on a light one: does a phone read the code, with
  two modules of border and the terminal's own colours (finding CC-023)?
- `pm-operator credentials set <key>`, `Ctrl+C` at the secret prompt: `SecretReader.java:98-99` prints the line end
  only on the normal path, so look where the cursor stands and where the next line starts after the interrupt.
- `pm-operator plans` with a refused level: the three rows of `LoadRefusal.rows()` (`LoadRefusal.java:93-99`) and
  the status line `title + " " + cause` (`:86-88`) for a long cause on an 80-column terminal.
- Leaving the console (`exit`, `Ctrl+D`): `TerminalTitle` is set at three places of `PmConsole` (`:300`, `:615`,
  `:1623`) and nothing in the files read resets it; look at the window title after the console has ended.
- A state directory that exists with mode `0755`: the history is silently not kept (`PmConsole.java:233-236`
  swallows the `InsecureOperatorFileException`) and the overview does not remember its place; look whether anything
  tells the operator.
- An act in the overview from a terminal a coding agent drives: the status row shows the gate's sentence through
  `verifyAct` (finding CC-085); look that it fits the row.

**From g05-console-jline**

- `plan chat <id>` / `plan pause <id>` in the console with a decision opening meanwhile: what stands above the prompt afterwards (CC-026: a meanwhile line naming the overview is expected from the code).
- `TERM=dumb`: half a typed line when a notice arrives (CC-029); Ctrl+C at the prompt (CR2-329).
- Ctrl+R: the search line is drawn with `\r` and erase-line on the cursor's row (`ConsoleCompleter.java:523`); look at it with a typed line that wraps, and with the prompt on the last row.
- After `exit`: the window title; the code never sets it back (`PmConsole.java:307-315`).
- A runtime with an unknown `lifecycle_state`: the first line of the status block and the prompt (CC-104).
- `WorkingLine` redraws with `\r` and no erase (`WorkingLine.java:74`); look at a text wider than the terminal, where each tick may add a row.
- Tab with an id that is long, or with more candidates than rows; `web ` Tab (no `qr`, `copy`).
- `web qr` while the console holds no code: it draws a QR code of the bare `http://127.0.0.1:<port>` (`ConsoleWebVerbs.java:112-114`).
- The reply of a role in a chat: continuation lines are indented by `role.length()`, not by its display width (`ChatStreamFollower.java:1008`).

**From g06-root-dialogues**

- `plan chat <plan_id>`, an open proposal (`Accept? …`), while the chat ends elsewhere or a notice arrives: where does the line land relative to the question (finding CC-033)?
- Any dialogue prompt (`plan add` at `Start the plan?`): type a few characters, press Ctrl+A or Home, type again: does the question text stay (finding CC-033)?
- Console, `plan add --description -`: what the prompt does while the read waits, and whether `pm ›` reads again after Ctrl+D (finding CC-109).
- `pm-operator` on an onboarded machine: the first line. The transcripts show `✓ Runtime started|running (pm-mcpd …)` (`05-transcripts-entry.adoc:29`, `:48`); the code prints it only while the machine is not onboarded (`EntryFlow.java:234-241`).
- `pm-operator`, not onboarded, `w`: is `✓ Web access on …` printed before the ways in (`05-transcripts-entry.adoc:208`; `EntryFlow.java:414-429` prints none)?
- German interface, `plan add` at the ready step and `epic add` at a plan of the cut: the keys shown (`e`, `b`, `k`) against `i`, `z`, `b` of the other German dialogues (finding CC-111).
- `epic next` on a full scope: question, key and started line (finding CC-032).
- `TERM=dumb`, entry after a completed onboarding, Ctrl+C at `Connect the web app?` (finding CC-119).

**From g07-dialogue-actions-layout**

- A consent state of the onboarding (`harness.consent`): the prompt always ends with `q) leave` and `?` (`ChoicePrompt.java:963-964`); the design shows `y) yes   r) yes, and don't ask again   n) not now   ?` without it. Look at step 3 in English and German.
- A state with a kind without `yes_remember` (`harness.add-consent`, `auto.consent`): look whether `This consent is for this run only.` stands there; the dialogue classes do not print `common.consent.once_only`.
- A remembered consent in `config harnesses`: look for the line `✓ Consent remembered: …   (withdraw: …)`; `StateDialogue` prints none itself.
- A working state: the progress line is written with `\r` and no erase (`StateDialogue.java:616-625`); a shorter summary after a longer one may leave the tail. It shows one spinner glyph, no time after five seconds, no role/harness/tokens and no `q) leave` line. Look at the harness scan and at `catalogue.advise`, also with output that is no terminal (`| cat`), where `\r` is still written.
- A list or enum parameter (`language.choose`, a toggle of harnesses): options are printed in one prompt row `label:  1) a  2) b`, marks are `[x]`/`[ ]` here and `[✓]` in `askMulti` (`ChoicePrompt.java:826`); the row is not wrapped. Look at 80 columns with five or more options.
- `Enter` at an enum without a default: the line reads ` is not offered here: 1, 2` with an empty input (`StateDialogue.java:947-948`).
- A numbered choice with consequences on a terminal narrower than 80 columns: the columns are laid out to 80 whatever the width (`ChoicePrompt.java:785-792`). Look at `plan pause <id>` at 60 columns.
- The menu of a held epic with a `condition` hold: three acts (grant, add the credential, raise the budget) at once (CC-039).
- A project state the table does not know: the step line names the step "Done" (CC-127).

**From g08-tui**

- `plans` on a real terminal: `Ctrl+Z`, then `fg` (finding CC-043): does the view come back, or the shell prompt a second time; is the cursor visible and the shell on the normal screen while stopped.
- `plans` at 120 columns with needs: `Delete`, `Insert`, `F5`, `Shift+↑`; any level: `F3`, `F4` and then any key (finding CC-044).
- A dialogue opened from a view (`a`, `!`), then `Ctrl+Z` inside it: the driver's `TSTP` handler is still installed and re-enters the alternate screen on `fg` while the dialogue reads.
- Resize while a view is open, narrower and wider: `Display.resize` reflows its remembered lines (`library/jline-4.7.1/src/Display.java:248-263`) and the driver resets the display only for a new level, row count, help or menu (`TuiScreenDriver.java:573-578`), so look for cells of the old frame.
- Shrink an open view below 60 columns or 20 rows: nothing leaves the view; `render` draws at any size.
- The actions menu with more entries than the body has lines (20 rows): `windowOffset` fits the selected row, and the selected menu entry can lie below the window (`TuiLayout.java:1040-1065`).
- The header's right side: the code draws `!2 ▶1 ‖1` with one space between and no time (`TuiLayout.java:398-415`); the design shows `!2 2 h 30 min  ▶1`.
- The help overlay of the overview below 120 columns: `1`..`9` are labelled `act on row`, where they select a group.
- A terminal with East Asian ambiguous width set to wide: `●`, `○`, `◆`, `▶`, `★`, `…`, `›` are counted as one column by `WCWidth`.
- A terminal that ignores `keypad_xmit` (arrows arrive as `ESC [ A`): only the terminfo sequences are bound.
- `kill -TERM` of `pm-operator plans`: the driver's hook and JLine's own closing hook run in no fixed order (`library/jline-4.7.1/src/AbstractUnixSysTerminal.java:133`).
- A need row whose command is wider than the row: `commandLine` never cuts it, `fitRuns` then cuts the line from the right.

**From g09-overview-app**

- `pm plans` with more than 20 needs (mock): the count of the needs band and of the header against the rows that can be
  reached (`N more`, the band level). finding CC-045.
- `pm projects` at 120 columns with running work and needs: the right end of the header on the explorer, then after
  `Enter` → running work, and after `S`. finding CC-047.
- `pm plans`, any level: whether a duration stands beside `!N` in the header. finding CC-143.
- `pm plans`: the header's `▶N` and `‖N` against the counts in the band headings `Runs now N` and `Waits N`, with one
  plan in `pausing` and one that waits for CI (the header counts `running` + `pausing`; the design puts the plan that
  waits for CI into _Runs now_). finding CC-152.
- `pm plans` with a project whose ended work today exceeds one page of `/ended?page=1`: the count of `Ended today`
  (computed in the client from the first page per project, `OverviewFullScreenApp.java:708-727`).
- `LANG=de_DE.UTF-8 pm projects`, a project being added, `x`, answer `j`: what the screen says afterwards. finding CC-046.
- `LANG=de_DE.UTF-8 pm system`, `a`: the mnemonics beside `Stoppe…`, `Starte neu…`, `Aktualisiere…`. finding CC-148.
- `pm plans` → ended plan → `c`: the footer cell `Enter open`. finding CC-150.
- `pm plans` at 80 columns, a folded group row selected, `E`: which project's ended work opens. finding CC-149.
- `pm plans`, stop the runtime, press `E`, or `Enter` on a task in a plan view: whether the status row says anything.
  finding CC-049.
- `pm plan <id>` with an open decision, `Enter` on the waiting node: what is on the scrollback after the view closed
  (a list of questions, not the decision). finding CC-048.
- `pm system` → `Enter` on `Work` with one paused and no running plan: the level that opens (`Runs now`, possibly
  empty). finding CC-151.
- Reports level (`R`) with more unread reports than one page: `Reports · N unread` against the rows.

**From g10-levels**

1. `plans` below 120 columns, a need older than an hour: the group row cuts the age to six cells
   (`ProjectsOverviewLevel.java:828`), e.g. `2 h 3…`; `needs`/`status` pad it to six as well
   (`OverviewFormatting.java:853`). Ledger id 070.
2. `plans`, more needs than one page: the band heading shows `needsOperator.total()` while the rows and the `N more`
   row count the items of the page read (`ProjectsOverviewLevel.java:305-308`, `:472-480`): heading and rows may
   disagree.
3. `plans`, _Ended today_ with a cancelled plan and with two projects: finding CC-050, CC-051; the row also reads
   `shipped 01:27 #398` without the separator and without `ran …`.
4. `plans` → a project, a held plan: `‖ held` (finding CC-154). The same row carries the kind word in the title
   (`▸ plan  Title`) and, by epic, four spaces and a tree branch written into the title (`ProjectWorkLevel.java:243`).
5. `plans` → a project, a plan in the phase `refine`: the details show `overview.progress.tasks` with `0`/`0`
   (`ProjectWorkLevel.java:264-267`).
6. `plan <id>` of a running plan: fold the running phase with `Space` and wait for the next event (finding ?); the same
   on a workstream in `epic <id>`.
7. `plan <id>`, `t`: every phase and role with `≥` when the total is a floor; two top-level nodes of one title
   (finding CC-166).
8. `plan <id>`, a pruned node: `not in plan: <title> (<prune reason with spaces>)` (`PlanViewLevel.java:827-837`).
9. `plan <id>` → a task: a tool result is tied to the earliest open call of its attempt
   (`ActivityLines.java:88-105`); after the journal gave up old entries (`gap`), look whether sizes stand on the wrong
   call.
10. `plan <id>` → a task → `Enter` on an entry: the details repeat the whole line wrapped at `columns - 6`
    (`WorkerActivityLevel.java:379-380`; ledger id 113).
11. `plan <id>`, `c` (completion level), in German: three label forms in one list: padded without a colon (`entry`),
    padded with ` : ` (own calls, change map), unpadded with `: ` (deliverables, decisions, tokens)
    (`PlanCompletionLevel.java:118-121`, `:156-158`, `:261-264`); coverage as `3 / 41`.
12. `epic <id>`: the head row in German (`· epic`), the landings count against the rows below it, a landing's `?`
    (finding CC-165).
13. `projects`, `s`: _most used_ orders by `lastActive`, that is most recently used
    (`ProjectsExplorerLevel.java:155-158`); see question 2.
14. `system` in the console: the workers inside the root figure's details (fixed `String.format` columns) against the
    section _Workers_ behind `Enter` (grid columns); a model name longer than 22 or a role longer than 14 characters.
15. `reports` level, an ended report in a third language or with a changed subject text: the subject loses its role
    (finding CC-163).

**From x1-picocli-tree**

- `pm-operator web --help` and `pm-operator config --help` with the interface language German: German headings over English command and option lines (CC-168). Same for the description column of the console's completion menu behind `web `, `runtime `, `config `.
- Every `--help`: the synopsis names positionals by the Java field (`<planId>`, `<epicId>`, `<questionId>`, `<projectId>`) where the design writes `<plan_id>`: only 9 of 69 `@Parameters` set a `paramLabel`. Look at `plan pause --help`, `answer --help`.
- Console, `help plan`: the usage is the shell's (`Usage: pm-operator plan …`), although a verb is typed there without the program name (`OP/PmConsole.java:1174`).
- `pm-operator status -h`: `-h` exists on the root only, the sub-commands get `--help` alone (`OP/PmOperator.java:371-374`), so `-h` behind a verb is the unknown-option refusal; `namesAHelpToken` (`OP/PmOperator.java:320`) nevertheless treats that line as a help request and skips the project selector.
- `pm-operator plan pause` in German: one English line from picocli, no hint (CC-053).
- A verb that ends in an unexpected exception: the line is `<verb>: <exception message>` in the exception's language, and `<verb>: ` with nothing behind it for an exception without a message (`OP/PmOperator.java:551-557`); the module writes no log, so nothing else records it.
- Console, `system --by ` + Tab (CC-052) and `plan pause ` + Tab (CC-097).

**From x2-tests**

- `pm-operator system` with a runtime that answers the status but not the system snapshot: which sentence the
  single row shows and whether `r` is offered (CC-180; no test fixes the text).
- `pm-operator plans`, `E`, at 80 columns: what the ended row keeps of outcome, kind and facts (CC-179).
- Console, `/` then Esc with a name already typed: whether the prompt comes back and nothing is listed (CC-178).


## Baseline

None: the call said `baseline=none`, so no earlier finding was given a verdict, every finding has the status `new`, and the series `CC-` starts at 001. The older series of this client (`CR2-` of the second terminal review, 403 findings) were not reconciled. Where the second look saw that the epic's ledger on `main` already holds a point (a located row or a staged plan), the finding's `Old id` line in `findings.md` names the place: thirteen findings; four more carry a `CR2-` or plan id by their reader's statement only, and the line says so.

## Looked at and fine

`looked-at-and-fine.md` holds every reader's list with places. The ones a next run need not check again:

- Every `@Command` is registered once and reached from the root; no `[op]` verb without the gate call and no read with it; `OperatorActs` agrees with the specification's list.
- One parameter handler and one execution handler, set on the root for every run; one `System.exit`, in `main`; every literal exit code of a command is one of the design's (0, 1, 2, 3, 4, 130); `config check` returns 0/1/2 as the specification says.
- Every `descriptionKey` that exists resolves in both languages; the usage headings and the two standard help options are catalogue keys.
- `completion` is picocli's `AutoComplete` over the root's model; the console's verbs, sub-verbs and options come from the same `CommandSpec`.
- No `ScopedValue`, `ThreadLocal` or static field carries a context; the context reaches a command only through its constructor, called by the one factory.
- `picocli-codegen` is on the processor path with `-Aproject`; no hand-kept reflection or resource configuration in the module; the catalogue is included by `-H:IncludeResources=messages/.*`.
- `@NullMarked` on all eleven packages; no catch or throw of `Exception`, `RuntimeException` or `Throwable` (the one generic `throws` is CC-002); no `System.out` or `System.err` beside the client's own writer; the module does not log, so no `LogMessages` is owed.
- Every terminal a verb creates is cleared and, where owned, closed in `finally`; the levels are pure models that return rows and write no escape sequence; the footer of the system level is generated from the key registry.
- In the tests: no Mockito, PowerMock or Hamcrest import, no `Thread.sleep`, no `@Disabled`, no `assertTrue(true)` (all by search over the 303 files, not by reading them).

## Questions for the operator

The ten that change the most; all 60 that the readers wrote are in `questions-all.md`.

1. **Does the rule "never `@Nullable` on a return type" of the skill `pm-dev-java:java-null-safety` hold in `pm-operator`?** `CLAUDE.md` asks for `@NullMarked` on every package only, and the module returns `@Nullable` from well over a hundred methods by the readers' counts (seven of the ten readers reported it: about 55 in the levels, about 40 in the full-screen application, seven public ones in `tui`, and the helpers of the commands, among them a nullable exit code). The seven reports are not findings of this run, because a skill against the repository's own rule is a question. (1) The rule holds, a plan converts the methods to `Optional`; (2) the rule holds for public methods only; (3) the project waives it and says so in `CLAUDE.md`. Recommendation: 3, because the row-id lookups are called in key handlers where `Optional` adds nothing, and a waiver that is not written down is found again by every review.
   (reader: g10-levels)
2. **The exit code of an input the verb refuses itself.** `01-commands.adoc:296` gives `1` to "a refusal the client
   makes itself", `:299` gives `2` to "an unknown … option value", the staged `PLAN-UI3-15` says "each local refusal
   has its own cause and exit code 2", and `:197` says an empty `find` text is refused "never with a usage line". The
   code uses `1`, `2` and both ways of printing (finding CC-057). Proposals: (1) `2` for every value the verb could have
   rejected at the parse (closed sets, counts, exclusive flags), `1` for a state the runtime or the machine is in;
   (2) `1` for everything the verb words itself; (3) keep per verb. Recommendation: (1), stated in the exit-code table.
   (reader: g01-commands-a)
3. **How an `answer` line reaches the history** (CC-024). The specification says "recorded without the option it chose"; the design says answers are never written. Proposals: (1) record `answer <id>` only, every option and positional behind the id dropped; (2) do not record `answer` lines at all; (3) record the line and change the specification. Recommendation: 1, it is what the specification says and keeps ↑ useful.
   (reader: g05-console-jline)
4. **`--no-input` at a server state** (CC-040). The design passes server states and stops at the first unanswered choice; the code and a test stop at the server state. (1) The client waits for a server state under `--no-input`, without a terminal, and the design stays. (2) The design says that a run under `--no-input` ends at a server state the runtime does not finish within the request. Recommendation: 1; a script cannot do anything with exit 3 at a state that asks nothing.
   (reader: g07-dialogue-actions-layout)
5. `epic next` over a full scope: the design says `over_scope`, `--over-scope|--no-over-scope`, scope unchanged; `pm-api` (`PlanActionRequest.java:43`) and the client say `raise_scope`, `--raise-scope|--no-raise`, scope plus one. (1) The design is the target and contract and client follow; (2) the contract is the target and `19-actions.adoc`, `01-commands.adoc:77` and `shared/work-actions.adoc:224` are corrected. Recommendation: (1), the shared design states the intent ("leaves the scope as it is").
   (reader: g06-root-dialogues)
6. **May a live read reopen a node the operator folded?** The design says `Space` folds and that what was opened stays
   open; it does not say what a read does to a fold. (1) A fold stays until the operator opens it or the position moves
   into another node; (2) the current position is always open, a fold of it lasts until the next event; (3) as 1, and
   `.` opens the position again. Recommendation: 1 with 3, since `.` already exists for "show me where it is"
   (`16-plan-view.adoc:57`).
   (reader: g10-levels)
7. **`plan cancel|abandon` without `--close-pr` and `--keep-pr`** (finding ?): the design names both flags and no default; the code closes the pull request.
   1. Closing is the default; say so in `19-actions.adoc` and the help, and drop `--close-pr` or keep it as the explicit form.
   2. Keeping is the default (the less destructive one).
   3. The direct verb asks, as the dialogue does, and stops with `3` under `--no-input`.
   Recommendation: 3, because the dialogue has no preselection and closing a pull request is seen by others.
   (reader: g03-commands-c)
8. **The acts of an epic's hold** (CC-039). `WorkActions` carries only `hold_kind` for an epic. (1) The client reads the epic's hold record as it does for a plan. (2) The contract gains the acts in `WorkActions`. (3) The table stays and the design names it as the client's. Recommendation: 1, because the client already reads a plan's hold record that way and it needs no change of the contract; 3 contradicts the principle that the client holds no rule of its own.
   (reader: g07-dialogue-actions-layout)
9. **Typed-ahead input** (CC-042). The code keeps what was typed during a wait for the next prompt, on purpose. (1) Drop it when the state changes, as the design says for a state changed by another channel. (2) Keep it and say so in the design. Recommendation: 1; an `Enter` typed during a scan otherwise takes the proposal of a state nobody read.
   (reader: g07-dialogue-actions-layout)
10. **Where does the version probe of `enrol-harness` run?** The specification says "as a probe job"
   (`02-operator-channel.adoc:164`); the client runs it itself (finding CC-087). Proposals: (1) the runtime runs it and
   the client only shows the result; (2) the specification states that the terminal client probes with a reduced
   environment and the runtime re-checks; (3) leave it and record the deviation in the implementation watch.
   Recommendation: 1, since the login `PATH` already travels in the request (`01-cli-and-installer.adoc:189`).
   (reader: g04-context-refusals)

## Clusters

### C1 · The command model: options, closed values, exclusive options and usage errors
- Findings: CC-003, CC-006, CC-009, CC-011, CC-012, CC-013, CC-016, CC-021, CC-055, CC-056, CC-058, CC-063, CC-064, CC-065, CC-066, CC-070, CC-075, CC-076, CC-169, CC-170, CC-171, CC-172, CC-173, CC-174
- Files: ~55
- Why together: the option declarations of the command classes change together: enum types and completion candidates, @ArgGroup for exclusive options, @Mixin for the common options, ParameterException through @Spec with one exit code

### C2 · Help texts, prompt keys and yes/no words from the catalogue
- Findings: CC-015, CC-046, CC-060, CC-071, CC-077, CC-080, CC-107, CC-111, CC-112, CC-131, CC-148, CC-161
- Files: ~70
- Why together: one pass over every annotation description, prompt key and literal word, with the two message packs; it touches most command files and should run alone or last

### C3 · Verbs and behaviour the specification and design name and the code does not have
- Findings: CC-001, CC-004, CC-008, CC-010, CC-014, CC-018, CC-019, CC-023, CC-062, CC-087, CC-105
- Files: ~45
- Why together: each is a difference between a document and a verb; several need the answer which side is right before a line changes

### C4 · Refusals: what is printed, where, and what stays silent
- Findings: CC-007, CC-017, CC-022, CC-061, CC-067, CC-068, CC-069, CC-073, CC-081, CC-082, CC-083, CC-084, CC-085, CC-088, CC-092, CC-093, CC-190
- Files: ~40
- Why together: one rendering of a refusal with the runtime detail, and every catch that turns a refusal into another text or into nothing

### C5 · The console and JLine: history, signals, dispatch, notices, completion
- Findings: CC-020, CC-024, CC-025, CC-026, CC-027, CC-029, CC-094, CC-095, CC-096, CC-097, CC-098, CC-099, CC-100, CC-101, CC-102, CC-103, CC-104, CC-192
- Files: ~30
- Why together: PmConsole, ConsoleCompleter and the terminal builder of OperatorContext change together

### C6 · Dialogues: states, --no-input, consent keys, rules the client keeps itself
- Findings: CC-030, CC-031, CC-032, CC-033, CC-034, CC-035, CC-036, CC-037, CC-038, CC-039, CC-040, CC-041, CC-042, CC-074, CC-078, CC-108, CC-109, CC-110, CC-113, CC-114, CC-115, CC-116, CC-117, CC-118, CC-119, CC-120, CC-121, CC-122, CC-123, CC-124, CC-125, CC-126, CC-127, CC-128, CC-130, CC-132, CC-133, CC-134, CC-189, CC-195, CC-196, CC-197
- Files: ~45
- Why together: StateDialogue, ChoicePrompt, the start and action dialogues share the prompt and the stop rules

### C7 · The full-screen application and its driver
- Findings: CC-043, CC-044, CC-045, CC-048, CC-049, CC-135, CC-136, CC-137, CC-139, CC-140, CC-141, CC-142, CC-143, CC-144, CC-145, CC-146, CC-147, CC-149, CC-150, CC-151, CC-153, CC-201
- Files: ~30
- Why together: OverviewFullScreenApp and the tui package: keys, suspend, escape sequences, paging, header, silent keys, threads

### C8 · The levels: one place for width, state words, signs and figures
- Findings: CC-050, CC-051, CC-129, CC-138, CC-154, CC-155, CC-156, CC-157, CC-158, CC-159, CC-160, CC-162, CC-163, CC-164, CC-165, CC-166, CC-167, CC-188
- Files: ~45
- Why together: the formatting classes of the levels and the dialogues move to the one place of the tui package

### C9 · Java rules, dead branches and comments
- Findings: CC-002, CC-059, CC-072, CC-079, CC-086, CC-089, CC-090, CC-091, CC-106, CC-152, CC-175, CC-176, CC-186, CC-187, CC-191, CC-193, CC-194, CC-198, CC-199, CC-200, CC-202, CC-203, CC-204
- Files: ~60
- Why together: mechanical changes without behaviour: a generic throws, code no call reaches, Javadoc and package texts, test seams in production code

### C10 · Tests that cannot fail
- Findings: CC-054, CC-177, CC-178, CC-179, CC-180, CC-181, CC-182, CC-183, CC-184, CC-185, CC-205
- Files: ~25
- Why together: each test gets an assertion that can fail; no production file changes

**Not worth a plan**, because a staged plan of the epic already holds the whole point (the plan's id is the reason; the finding's `Old id` line has the place): CC-005 (staged: PLAN-UI3-16 (CR2-001, CR2-357)); CC-028 (staged: PLAN-UI3-20 (CR2-330, CR2-329)); CC-047 (staged: PLAN-UI3-16 (CR2-168)); CC-052 (staged: PLAN-UI3-20 (CR2-318)); CC-053 (staged: PLAN-UI3-15 (CR2-303)); CC-057 (staged: PLAN-UI3-15, deliverable 4 (CR2-303)); CC-168 (staged: PLAN-UI3-22, deliverable 1 (CR2-255)). Every other finding is in one cluster; the polish findings ride with the cluster that changes their file. Findings that a staged plan covers in part (CC-003 `--time` only, CC-004 the rename to `harness` only) stay in their cluster.

C6 holds 42 findings in about 45 files and C1 27 in about 55: both stay below the 90 files of the epic's rule by estimate, and both can be cut in two by file (C6: `dialogue/` against the root dialogues; C1: by command class) if the estimate grows.

## Skills

| Skill or document | What it added | What it did not cover |
|---|---|---|
| `pm-dev-java:java-core` | Loaded by eleven readers (one read only its `SKILL.md`, not the `standards/` files). Its review rules carried the findings about a catch that continues with a default, a check-then-act on shared state, and unchecked exceptions for a recoverable refusal. | picocli, JLine, anything about a terminal. |
| `pm-dev-java:java-null-safety` | Loaded by the same eleven. Its rule against `@Nullable` return types was reported by seven readers; it contradicts what the module does and `CLAUDE.md` does not repeat it, so it is question 1, not seven findings. `@NullMarked` on every package: checked, holds. | The same. |
| picocli 4.7.7, user manual (`https://picocli.info/`, revision line "version 4.7.7") | The measure of areas 1 to 9. Sections the readers opened and cited: 2.3 Annotation Processor, 4.8 Enum Types, 8.1 Mutually Exclusive Options, 9.3 Exception Exit Codes, 10.2 Custom Validation, 12.2 Mixin Standard Help Options, 14.5 Usage Width, 17.9 Inherited Command Attributes, 17.17 Required Subcommands, 18.2 Mixins, 19.1 to 19.4 Internationalization, 29.3 GraalVM. | It is the manual of the current site, which is 4.7.7 today; a later release would silently replace it. |
| picocli 4.7.7, `CommandLine.java` at tag `v4.7.7` | The handlers' inheritance by sub-commands, the description-key fallbacks, where completion candidates come from, the usage width default. | |
| JLine 4.7.1, the documentation pages of tag `4.7.1` (`website/docs/`: terminal, line-reader, tab-completion, history, terminal-attributes, terminal-size, non-blocking-input, screen-clearing, unicode-support, grapheme-cluster-mode, attributed-strings, key-bindings, interactive-features, mouse-support, print-above, terminal-providers, troubleshooting, whats-new, architecture) | The measure of area 10. | The wiki the reference file names is the wiki of JLine 3; the pages of the tag were taken in its place. |
| JLine 4.7.1, sources at tag `4.7.1` (`Terminal`, `TerminalBuilder`, `LineReader`, `LineReaderBuilder`, `Attributes`, `Display`, `NonBlockingReader`, `WCWidth`, `AttributedString`, `Signals`, `Completer`, `Candidate`, `BindingReader`, and fetched by readers: `DefaultHistory`, `PosixSysTerminal`, `LineReaderImpl`, `AttributedStringBuilder`) | The history rules (CC-025), the default signal handler (CC-029), `printAbove` (CC-030), the software signals behind Ctrl+Z (CC-045), what a prompt strips (the lowering of a claim about control characters). | |

The versions were read from `pm-operator/pom.xml` (`version.jline` 4.7.1) and from the parent POM `pm-mcp-parent` 0.1.5 in `~/.m2` (`version.picocli` 4.7.7), with the resolved jars present in `~/.m2`; the `dependency:list` of the reference file was not run. The jars hold no sources, so the annotated source came from the tags. What each reader opened is in `library-places.md`.

## Second look

77 claims were rated blocker or major by a reader and went to seven fresh sub-agents that got the title, the place, the evidence, what would be right and the rule, and not the reader's account of the code. Their 77 verdicts: 64 reproduced, 12 lowered from major to minor, 1 lowered from blocker to major, 0 raised, 0 dropped. The 77 claims are 69 findings, because eight claims were a second reader's copy of a point (20 reader findings in all were joined into 13 findings). Of the 69, one became a question after the review before filing; of the other 68, 54 stand as blocker or major and the rest are minor: eleven by the second look, three by the main run (one where the four second looks of the help texts disagreed, two after the review before filing: a state not shown to be served, a rule not quoted), each with its reason in the finding. Where two second looks of one point disagreed and the lower rating stands, the finding names both. Nine reader findings became questions, not findings: seven reports of `@Nullable` return types (question 1), and two where the design is silent (questions 6 and 7).

A fresh sub-agent read this report against `common.md` and `cli-code.md` before filing and named 23 points (`review-before-filing.md`); what the main run did with each is in `repairs-after-review.md`. Two of its points are declared and not repaired: the design documents were not read whole, and no list of a visual report was taken.

## What moved on main since the pin

The pin `fbf90c2ef` is the head of the branch `feature/ui3-1-ui-audit-and-ui-design-skills` (this run is a trial of the skill itself): against `origin/main` at the start (`c480860a3`) it differs in `pm-operator` by two test files (`ScreenCaptureIT.java`, `ScreenCaptureKeysIT.java`) and in no file of `pm-operator/src/main`, so the production code read is that of `main`. Since then `origin/main` gained two commits, `2319826aa` (design texts of the mascot) and `370ef232d` (the ledger); neither touches `pm-operator`. Nothing was looked at again.

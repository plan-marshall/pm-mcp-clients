envelope_version=1
sender_type=orchestrator
sender_id=ui-audit-2026-12-27-cli-code
epic=ui-improvements-3
kind=finding
created=2026-12-27T23:53:37Z

ui-audit cli code full at fbf90c2ef

Verdict: The terminal client's code keeps its hard seams well and its command surface badly. Every command gets its context through one factory, the operator gate sits on every act, there is one `System.exit`, no generic catch, `@NullMarked` on all eleven packages, and the native-image metadata is generated, not kept by hand. Against that, picocli is used as a tokenizer only: closed value sets are free strings (so a wrong word is taken silently and the completion script completes none of them), options that exclude each other are resolved by silent precedence, no command uses `@ArgGroup`, a refused input ends in three different ways with exit code 1, 2 or 3, and the help of 64 commands and 245 options is an English literal. Of the two blockers one is real for a person (`epic cancel` cancels the epic and all its plans without the question the design requires, CC-001) and one is the letter of `CLAUDE.md` with no visible effect (`throws Exception` on the root, CC-002). The majors a person meets first are verbs that parse an option and do nothing with it (`status --watch`, `plan --tokens`, `--watch`), refusals of the runtime that are printed as "could not be read" or not at all, the console's history that records an answer with its words against the specification, and Ctrl+C or Ctrl+Z ending or stopping the client where the design says it stays. 17 findings are already in the epic's ledger on `main` as located points or staged plans (thirteen seen by the second look, four by a reader's statement only); they are marked in `findings.md`, and the 7 that a staged plan covers in full stand under **Not worth a plan**. Plan the command model (C1) and the missing or differing verbs (C3) first, since several findings of C3 are differences between a document and the code that need the operator's word on which side is right; the catalogue pass (C2) touches most command files and runs last.

Counts: 2 blocker, 52 major, 131 minor, 20 polish (205 findings, ids CC-001 to CC-205; first run of the series, baseline none). 161 of 161 production files of `pm-operator/src/main` read. Ten questions for the operator are in the report.

## Blockers and majors

- CC-001 · blocker · `epic cancel` ends the epic and its plans without the question the design requires
- CC-002 · blocker · `PmOperator.call()` declares the generic `Exception`
- CC-003 · major · Three options of the design are not the options the verbs take (`--over-scope`, `--at-once`, `--time`)
- CC-004 · major · Verbs of the specification with no registered command, outside the design's open list
- CC-005 · major · `plan <id> --watch`, `--tokens` and `--components` are parsed and change nothing that is printed
- CC-006 · major · `epic auto` reads every word but `on` as off, and sends an empty act without a word
- CC-007 · major · `project setup` and `project add` print "could not be read" for every refusal of the runtime
- CC-008 · major · `find` opens a project with `projects --filter <id>`, the design says `project <id>`
- CC-009 · major · `status --watch` is accepted and does nothing
- CC-010 · major · The aspect `config ecosystems` does not exist; the steps count seven
- CC-011 · major · The common options `--no-input`, `--yes`, `--consent` exist on one aspect of seven
- CC-012 · major · The modes of `cleanup` are not exclusive: a second mode is dropped silently and `--all` alone releases everything
- CC-013 · major · The action of `web devices` is a free positional: a mistyped action lists and exits 0, and `--all` turns any action into a revoke
- CC-014 · major · `web open` opens a closed listener and issues a pairing code without asking
- CC-015 · major · Prompt keys, words and whole German texts are fixed in Java, beside the catalogue
- CC-016 · major · Closed value sets are free strings: a wrong value is taken silently or shows a raw catalogue key
- CC-017 · major · `reports open` marks a report read that has no detail or cannot be read
- CC-018 · major · `reports open` refuses two details the design maps to a read verb
- CC-019 · major · `accept-edit entry <entry_id>` of the specification is no registered form
- CC-020 · major · A target opened from a chat gets a second system terminal when the chat runs in a direct verb
- CC-021 · major · `plan cancel`, `plan abandon` and `epic cancel` without an id ask the reason and the consent, then post to an empty id
- CC-022 · major · A refusal with a known code never prints the detail the runtime sent
- CC-023 · major · The QR code has a quiet zone of 2 modules and writes no colour sequence
- CC-024 · major · The history file records an `answer` with the option it chose and with the operator's own words
- CC-025 · major · A history file that fails its security check is written to all the same
- CC-026 · major · Every line that starts with `plan`, `plans`, `projects` or `system` is run as a full-screen view
- CC-027 · major · The number of a `needs` row is found with hand-kept option lists that miss `--words`
- CC-028 · major · Ctrl+C while a verb runs without a prompt ends the whole console (staged: CR2-330, CR2-329)
- CC-029 · major · On a terminal without cursor control a notice is still printed above the line at once
- CC-030 · major · The client resolves the working directory's project by directory name, twice and by two different rules
- CC-031 · major · `plan chat` and `epic chat` end with exit code 0 and no line after Ctrl+C
- CC-032 · major · `epic next` raises the scope and writes the started line from its own arithmetic; the design starts one plan over an unchanged scope
- CC-033 · major · `StartPrompt.ask`, `askRaw` and `askInline` print the question outside the line reader that then edits the line
- CC-034 · major · A refused adoption is dropped without a word
- CC-035 · major · The entry prints "Web access on …" whatever the runtime answered to opening the listener
- CC-036 · major · A consent is granted by the other language's key
- CC-037 · major · A state answered in the other client ends the dialogue with a refusal
- CC-038 · major · A refused read of the state is printed as "could not be loaded", without the runtime's code
- CC-039 · major · The menu of a held epic and of a failed landing offers acts from a table of the client
- CC-040 · major · `--no-input` stops at a server state as if a choice were missing
- CC-041 · major · `--no-input` names an option that does not exist
- CC-042 · major · `q` does not leave while the server works, and what was typed answers the next state
- CC-043 · major · By reading: one Ctrl+Z runs the suspend twice on the system terminal, so that after `fg` the process stops again
- CC-044 · major · By reading: an escape sequence the key map does not know is not swallowed, its tail is replayed as keys of the level
- CC-045 · major · The full-screen view reads only the first page of what waits and counts all pages
- CC-046 · major · The abandon confirmation offers `j) ja` in German and accepts only `y`/`yes`
- CC-047 · major · From the `projects` root the header never carries the counts
- CC-048 · major · `Enter` on a node that waits leaves the view and prints the questions instead of opening the decision
- CC-049 · major · Nine keys end in silence when the runtime refuses or cannot be reached
- CC-050 · major · "Ended today" calls every plan that was not merged "failed"
- CC-051 · major · "Ended today" is ordered by project, not by the time of the end
- CC-052 · major · The console's completer offers `plan` and `epic` as the values of `system --by`
- CC-053 · major · Every usage error but an unknown verb, option or argument is printed in picocli's English
- CC-054 · major · The test that the console's terminal is never built on the JNI provider builds its own terminal and reads no production code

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

Not worth a plan, because a staged plan already holds the whole point: CC-005 (staged: PLAN-UI3-16 (CR2-001, CR2-357)); CC-028 (staged: PLAN-UI3-20 (CR2-330, CR2-329)); CC-047 (staged: PLAN-UI3-16 (CR2-168)); CC-052 (staged: PLAN-UI3-20 (CR2-318)); CC-053 (staged: PLAN-UI3-15 (CR2-303)); CC-057 (staged: PLAN-UI3-15, deliverable 4 (CR2-303)); CC-168 (staged: PLAN-UI3-22, deliverable 1 (CR2-255)).

## Where

Report: `.plan/temp/ui-audit/2026-12-27-cli-code-full/report.md` (the findings in full in `findings.md` beside it; `coverage.md`, `questions-all.md`, `for-the-other-kind.md`, `design-against-the-code.md`, `looked-at-and-fine.md`, `command-tree.md` in the same folder). The folder is not committed.

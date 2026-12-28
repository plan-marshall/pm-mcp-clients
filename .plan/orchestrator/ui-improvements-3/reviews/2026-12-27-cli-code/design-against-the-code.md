# The design against the code, per reader

Pin fbf90c2ef. A reader id such as `g05-3` is resolved to its `CC-` id in the `Reader:` line of `findings.md`. Short forms the readers use: `OP/` and `O/` are `pm-operator/src/main/java/de/planmarshall/operator/`, `T/` is `doc/design/terminal-client/`, `SPEC` is `doc/specification/cli-and-security/01-cli-and-installer.adoc`.

## g01-commands-a

Implemented:
- The verb names of `01-commands.adoc:41-85`, `:140-161` for `plans`, `plan` (add, pause, start, cancel, abandon, chat,
  findings, watches, resolve, settings, report), `epic` (add, next, auto, decompose, review, instruct, archive,
  findings, watches, chat, cancel), `projects`, `project` (add, setup, favourite, release, unenrol), `find`,
  `catalogue`, `completion` (`PmOperator.java:49-77`, `PlanCommand.java:98-110`, `EpicCommand.java:59-71`,
  `ProjectCommand.java:56-62`).
- `--tui` on the root (`01-commands.adoc:24`, `PmOperator.java:90-91`, `:118-123`).
- `plans [--project] [--by plan|epic] [--ended] [--json]` and the stopped-runtime document
  (`01-commands.adoc:140`, `:256`; `PlansCommand.java:75-99`, `:177-180`); `project_id` on every plan, epic and nested
  plan (`01-commands.adoc:252`, `PlansCommand.java:217-246`).
- `plan <id> [--print] [--json] [--all|--depth <n>] [--activity <task_id>]`, `--changes [--file <path>]`
  (`01-commands.adoc:142-147`, `PlanCommand.java:147-191`).
- `projects [--list] [--filter <text>] [--json]` (`01-commands.adoc:41`, `ProjectsCommand.java:60-69`).
- `project add [<path>] [--pilot]`, `project setup <id> [<step>]`, `--entry`, `project favourite <id> [--off]`,
  `project release <id> [--reason]` with `--yes`/`--no-input` and exit `3` (`17-projects.adoc:38-40`,
  `ProjectCommand.java:225-233`, `:446-455`, `:514`, `:581-591`, `:756-760`).
- `epic instruct … --instruction [--plan] [--action]`, `epic decompose [--instruction]`, `epic cancel [--reason]
  [--with-plans|--without-plans]` as options (`19-actions.adoc:44-47`).
- `find <text> [--print]`, the kinds, the path, the ended mark, exit `3` on leaving (`01-commands.adoc:159-161`, `:197`).
- Level addressing `--project .` resolved before the parse (`02-levels.adoc:74`, `PmOperator.java:205-209`).
- `completion bash|zsh` from picocli's model, no id read (`SPEC:54`, `CompletionCommand.java:57-62`).

Not implemented:
- `plan timeline` (`01-commands.adoc:71`; finding 4); `kit`, `workflows`, `harness` (finding 4).
- `plan --time`, `plan report --time` (`01-commands.adoc:75`, `:142`; staged, finding 3); `epic auto --at-once`.
- `plan --activity --watch` following, `plan --tokens [--components]` (finding 5).
- The question of `epic cancel` (finding 1).
- Fixed values in the completion (finding 11).
- `02-levels.adoc` (`config …` levels, origins): not in these 16 files; `ConfigCommand` belongs to another reader.

Differently:
- `epic next`: `--raise-scope|--no-raise` for `--over-scope|--no-over-scope` (finding 3).
- `client` for `harness`, and its `status` without the drift checks (findings 4, 19).
- `find` → `projects --filter <id>` for `project <id>` (finding 8).
- `plan --json` without an id (Question 5).
- `catalogue <catalogue> <action> …` is one command with a positional action, not five sub-verbs; the design's
  listing (`01-commands.adoc:100`) allows either reading, the effect is findings 11 and 12.
- Help texts: the catalogue for some, English literals for most (finding 10).

## g02-commands-b

| Design | Code | State |
|---|---|---|
| `status … [--watch]` (`doc/design/terminal-client/01-commands.adoc:102`) | `StatusCommand.java:122`, `:132` | not implemented (option parsed only) |
| `status --by plan\|epic`, `--ended`, `--project`, `--json` (`01-commands.adoc:102-104`, `:190`) | `StatusCommand.java:104-120`, `:142`, `:582` | implemented; `--by` unvalidated |
| `{"running":false}` for a stopped runtime (`01-commands.adoc:256`) | `StatusCommand.java:92`, `:1014-1022`; `SystemCommand.java:196-203` | implemented |
| `--watch` with `--json` refused, exit 1 (`01-commands.adoc:259`) | `StatusCommand.java:132-135`; `SystemCommand.java:148-152` | implemented |
| `system [--project] [--window] [--by] [--watch] [--json]` (`01-commands.adoc:108`, `25-system.adoc:23`, `:36`) | `SystemCommand.java:67-84`, `:123-140` | implemented; values unvalidated |
| `system` footer `plans · cleanup · system --window today · system --by role` (`25-system.adoc:71`) | `SystemCommand.java:295-308` | implemented |
| eight aspects with `ecosystems` (`01-commands.adoc:30`, `:180`) | `ConfigCommand.java:67-82`, `:141-151` | not implemented (seven) |
| common `--no-input`, `--yes`, `--consent` (`01-commands.adoc:135-137`) | `ConfigCommand.java:1411-1417` only | differently (one aspect of seven) |
| `<level>` as one of three (`01-commands.adoc:132`) | `ConfigCommand.java:777`, `:1089-1090` | implemented by hand, exit 1 |
| `config check` 0/1/2 (`doc/specification/cli-and-security/01-cli-and-installer.adoc:160`) | `ConfigCommand.java:1152`, `:1173` | implemented |
| settings rows 13 "Diagram format", 14 "Kit" (`08-transcripts-later.adoc:174-175`) | `ConfigCommand.java:353-386` | not implemented |
| "Apply yours again?" for every setting (`08-transcripts-later.adoc:244`) | `ConfigCommand.java:1798-1812`, `:2152-2154` | differently (consents: none; documents: other text) |
| `--mode copy\|move\|ask` (`08-transcripts-later.adoc:245`) | `ConfigCommand.java:1955-1957` | implemented, unvalidated |
| `Store the new token? [Enter]   b) back   ?` (`08-transcripts-later.adoc:262`) | `CredentialsCommand.java:539-555`, `operator.en.properties:289` | differently (`y) store`, `?` is back) |
| `cleanup` forms as alternatives (`01-commands.adoc:118`, `26-cleanup.adoc:21-28`) | `CleanupCommand.java:151-175`, `:222-237` | differently (combinable, first wins) |
| `config cleanup --project` with machine-only options refused (`26-cleanup.adoc:204`) | `ConfigCleanupCommand.java:120-124` | implemented (literal exit 2) |
| `runtime stop\|restart [--when-done\|--now]`, `upgrade` forms (`25-system.adoc:26-33`) | `RuntimeCommand.java:168-175`, `:299-306`, `:374-381`, `:397-407` | implemented; forms combinable |
| timing conflict text (`25-system.adoc:409-411`) | `RuntimeCommand.java:107-118` | implemented |
| `web devices [list]`, `rename\|revoke\|listener-off`, `revoke --others\|--all` (`01-cli-and-installer.adoc:95-97`) | `WebCommand.java:314-317`, `:352-360`, `:377-379` | differently (free positional) |
| `web open` asks before opening a listener or issuing a code (`01-cli-and-installer.adoc:304`) | `WebCommand.java:238-270` | not implemented |
| `web enable --lan` asks, `-y`/`--yes` answers (`01-commands.adoc:184`) | `WebCommand.java:134`, `LanListenerOpening.java:96` | implemented |
| texts from the catalogue (`01-cli-and-installer.adoc:188`) | annotations of all eleven files | differently (help descriptions literal) |

## g03-commands-c

`doc/specification/cli-and-security/01-cli-and-installer.adoc` (Command Tree, lines 63-156) and `02-operator-channel.adoc`:
- Implemented: `drain` (`:83`), `recipe run` (`:118`), `lesson check` / `lesson release --lesson` (`:119-121`; `LessonSourceCommand.java:143-212`), `questions` (`:122`), `answer <id> [<option>]` (`:123`), `needs` (`:124`), `reports` and `reports read|open` (`:126-127`), `accept-edit` (`:153`), `sweep [--apply]` (`:155`), `enrol-harness <harness_id>` (`02-operator-channel.adoc:59`).
- Not: `accept-edit entry <entry_id>` (`02-operator-channel.adoc:104`; finding 3).
- Differently: `lesson check` and `questions`, `needs` carry `@OperatorVerb` though the tree lists them among the verbs that are no operator verbs (`:61`; finding 16). They run no gate, so the behaviour is as specified.

`doc/design/terminal-client/01-commands.adoc`:
- Implemented: `needs [--page <n>|--all] [--json]` with `operator.needs.page_beyond` (`:153-158`; `NeedsCommand.java:91-98`); `questions --json` and `reports --json` pass the runtime's body through (`:223-229`; `QuestionsCommand.java:68-73`, `ReportsCommand.java:97-102`); `reports --json read` is refused before the sub-verb runs (`:259`; `PmOperator.java:435-459`); `answer` options `--words`, `--note`, `--plan`, `--action waive|decline --reason` (`:150-152`); exit `130`, `3` with `--no-input`, `1` for a declined `accept-edit` (`:302-308`).
- Differently: `needs --all --json` prints one page (finding 10); `--action` values and exit code (finding 8); `lesson`/`recipe` without a sub-verb exit `0` with the usage on stdout (finding 9); the keys of the prompts are not catalogue texts (`:264`; finding 13); help texts (`:264`; finding 7); `enrol-harness <harness_id>` (`:128`) shows its parameter as `<client>` (no `paramLabel`, `EnrolHarnessCommand.java:66-68`).
- Extra in the code: `questions --project`, `--plan` (`QuestionsCommand.java:46-52`); `answer -i/--interactive`, `--no-input` (`AnswerCommand.java:199-203`); `recipe run --source` (`RecipeCommand.java:74-75`, added to the documents at 118); `enrol-harness -y/--yes`, `--no-input`.

`doc/design/terminal-client/14-transcripts-decisions.adoc`:
- Implemented: reversible with a clear majority, Enter takes the recommendation (`:36`; `AnswerCommand.java:2020-2031`); costly/irreversible keep the recommendation behind `?r` and confirm (`:44`, `:68-71`; `:2102-2116`, `:2700-2731`); parts with back, reopen and "Part n was opened again" (`:87-112`; `:924-969`, `:1646-1663`); own words, read-back, clarify at most twice, words offered again (`:119-150`; `:2743-2854`); note (`:165-168`); later reads first, none fits only with an asking role or a quorum (`:190-195`; `:1141-1154`, `:1719-1723`); the refusals `conflict`, `already_answered`, `invalid_answer`, `dependency_unanswered` (`:193`; `:1488-1548`); act unknown (`:194`; `:249-258`); typed-ahead discarded (`:196`); the chat, the held prompt and its end without a key (`:259-265`; `:1681-1790`); a waiver request with required reason, reason kept per act, conflict shows the request again (`:321-323`; `:1040-1234`).
- Differently: answer types other than one option (finding 5); dialogue keys against option keys (finding 14); a nested target of the chat in a direct verb (finding 4).
- Not checked here: `operator.decision.opened_from` (`:45`) is printed by the overview, not by this class; the delegation read-back (`:149`) has no branch in `readBack` (`AnswerCommand.java:2819-2854` knows `OWN_OPTION` and `UNCLEAR` only) — whether `DecisionInterpretation` carries a delegation was not followed up.

`doc/design/terminal-client/24-reports.adoc`:
- Implemented: grouping project → epic → plan, the hint lines, `--older`, the empty text (`:52-56`; `ReportsCommand.java:110-182`); `reports read --all` reads the list first, marks its ids, prints `0` on an empty list and the older line (`:28`; `:293-331`); already read and not found (`:30`; `:342-366`); `reports open` runs only a read verb, refuses `--yes` and acts by `@ReadVerb` (`:25`; `:518-562`); it reads the report before it runs the view (`:29`, "reads the report in the same act as the view it ran"; `:456-458`).
- Differently: no detail and unreadable are marked read (finding 1); the activity path and a decision's path are refused (finding 2).
- Not in these files: `plan report` (`PlanCommand`), the arrival line, the full-screen level.

`doc/design/shared/decisions.adoc` exists and was read for the elements of a decision (`:30-42`).

## g04-context-refusals

Implemented:
- Operator checks before an act, exit code 4, the two conditions, markers from the effective profile set plus the
  gate's own signals (`OperatorGate.java:83-99`, `:155-169`, `:204-214`) — `02-operator-channel.adoc:156`.
- The console's acts ask `OperatorActs.isAct` before the gate (`OperatorActs.java:59-66`) — `04-console.adoc:312`.
- State directory and its modes; `overview.json` — `01-cli-and-installer.adoc:177`.
- Secret input character by character into a cleared `char[]` — `04-console.adoc:323`.
- Output safety list — `04-console.adoc:307`. Notifications — `04-console.adoc:283-302`.
- JSON error document and its codes — `01-commands.adoc:258`. Exit codes 1, 4, 130 — `01-commands.adoc:288-309`.
- `web enable --lan`: the question with no as `Enter`, `--yes`, the port named, no code without address or
  fingerprint, exit 0 with an open listener — `01-commands.adoc:184`, `05-transcripts-entry.adoc:143-145`.
- No passphrase, session or presence proof anywhere in the gate — `doc/adr/003-operator-channel-sandbox-first.adoc:125-126`.

Not implemented:
- "the detail the runtime sent" on a refusal with a known code — `03-dialogues.adoc:296` (finding 1).
- QR quiet zone of 4 modules and forced black on white — `01-cli-and-installer.adoc:225`, `:301` (finding 2).
- The profile files in the closed list of `DirectFileAccess` — `01-cli-and-installer.adoc:173` (finding 6).

Differently:
- The gate's refusal out of a view: code 1 and the local texts — `04-console.adoc:312` (finding 5).
- The version probe in the client, the executable from the probe's first word — `02-operator-channel.adoc:164`
  (finding 7).
- The diagnostic names the marker, not the harness — `02-operator-channel.adoc:156` (question 1).
- One secret reader for shell verb and console — `02-operator-channel.adoc:16` (question 3).

Seen outside the list, for the reader of that file: `PmConsole.readPassword` (`PmConsole.java:2151-2153`) reads a
secret through `LineReader.readLine(…, '*')` into a `String` with `System.getenv()`; nothing in `src/main` calls it,
and `04-console.adoc:323` rules that way out. The specification's `plan timeline` (`01-cli-and-installer.adoc:112`)
has no registered subcommand in `PlanCommand`.

Design documents read: `02-operator-channel.adoc` in full; `01-cli-and-installer.adoc` in full;
`01-commands.adoc` in full; `03-dialogues.adoc` partly (lines 279-328: interruption, refusals, without prompts, the
terminal itself); `04-console.adoc` partly (lines 196-327: hand-off, keys, notifications, output safety, operator
checks, line editor); `doc/adr/003-operator-channel-sandbox-first.adoc` partly (lines 104-183: decision,
alternatives, consequences); `05-transcripts-entry.adoc` by search only (lines 143-145).

## g05-console-jline

Implemented:
- Prompt `pm ›`, count from the runtime's summary, `✗ reconnecting`, `[stopping]`/`[upgrading]` (`04-console.adoc:23-25`; `ConsolePrompt.java:71-96`, `ConsoleStatusBlock.java:50-56`).
- Status block in the greeting and on Enter, breakdown only when it fits, third line while draining (`04-console.adoc:26-31`; `ConsoleStatusBlock.java:97-141`, `PmConsole.java:473-494`).
- Enter continues the machine's onboarding first, then a project's with an address (`04-console.adoc:32`; `PmConsole.java:475-490`).
- Window title of whole badges that fit (`04-console.adoc:33`; `PmConsole.java:2104-2114`).
- `/` with text, bare `/` as a field, empty text refused with the catalogue's text (`04-console.adoc:34`; `PmConsole.java:919-941`).
- Reread on every event that can change what waits; the title at once, the prompt at its next draw (`04-console.adoc:35`; `PmConsole.java:1486-1491`, `:1579-1626`).
- Notice only for an added item, baseline from the status read at start (`04-console.adoc:129`; `NeedsOperatorNotices.java:151-189`, `:238-247`).
- Notices held during a dialogue, own answer dropped by scope and id, five at most, own lines always (`04-console.adoc:168-173`; `ConsoleNoticeHold.java`, `ConsoleNotice.java:1055-1067`).
- Answered elsewhere: line for another channel, none for `cli` (`04-console.adoc:181-188`; `ConsoleNotice.java:999-1010`).
- Reconnect with `Last-Event-ID`, the named `retry:`, back-off with jitter, never starting the runtime, state read again, one line (`04-console.adoc:193-195`; `PmConsole.java:1286-1321`, `:1348-1360`, `:1441-1447`).
- Lending the terminal to a nested verb and taking it back in a `finally`; `--json` without a hold (`04-console.adoc:209-217`; `PmConsole.java:1079-1102`).
- Keys: Ctrl+C with text clears it and ↑ brings it back, on the empty prompt the hint; Ctrl+D and `exit` count together (`04-console.adoc:255-276`; `PmConsole.java:410-426`, `:444-452`); one Ctrl+C for one reader (`:277`; `InterruptKey.java`, `PmConsole.java:1042-1046`).
- Notifications only where the terminal shows one, scope and kind only (`04-console.adoc:283-302`; `PmConsole.java:1849-1890`).
- Typed-ahead input discarded or kept (`04-console.adoc:156`; `TypedAhead.java`).
- Chat: reply printed above the writing prompt line by line, `s` stops, the leave key leaves, other lines held; notices never inside a reply; without cursor control at the next prompt (`28-chat.adoc:76-78`, `04-console.adoc:321`; `ChatStreamFollower.java:496-560`, `:647-653`, `:767-780`).

Not implemented:
- An `answer` recorded without its option (`01-cli-and-installer.adoc:177`; g05-1).
- Notices between lines on a terminal without cursor control (`04-console.adoc:322`; g05-6).
- `bundle_drift` (`04-console.adoc:111-114`; g05-18).
- Ids of projects and of sub-verbs in the completion (`04-console.adoc:271`; g05-10).
- Ctrl+C that leaves a running verb to the prompt (`03-dialogues.adoc:277`; g05-5).

Differently:
- The view's notice rule holds for every `plan`/`projects`/`system` line, not only for a view (`04-console.adoc:174`, `:204-206`; g05-3).
- The decision notice's command is a second derivation (`04-console.adoc:127`; g05-14).
- A bare number is refused with `operator.console.number_not_a_command` (`PmConsole.java:624`); the design names `operator.console.not_a_command` (`04-console.adoc:389-391`). Both keys carry the same text (`operator.en.properties:98`, `:309`).
- `pm (stopped) ›` exists in the code (`ConsolePrompt.java:84-88`); `04-console.adoc:25` says a stopped runtime shows `✗ reconnecting`.
- The terminal is not closed by the console (`04-console.adoc:201-202` "the one the console created on entry"; g05-12).

## g06-root-dialogues

Implemented:
- Entry: where prompt with the SSH preselection, `?`, leave key, ways in over SSH, pairing code or the paired browser (`EntryFlow`, `05-transcripts-entry.adoc`).
- Start: sources, lessons, local-changes preview, recipe parameters, ready step with edit, adoption with retry/back/abandon, `--no-input` stop with the missing choice (`StartDialogue`, `18-starting.adoc`).
- Runtime acts: keep, confirm, exit codes (`RuntimeActDialogue`, `25-system.adoc:37`, `:180`, `:286`).
- Chat: reserved lines (`new`, `older`, `changes`, `o`, `o <id>`), held lines typed before a read-back, answer proposals of a decision chat, status lines with `o`, notices folded above three lines (`WorkChatDialogue`, `28-chat.adoc`, `19-actions.adoc:505`).
- Review: mnemonics from the catalogue, untrusted mark, stop under `--no-input`.

Not implemented:
- `h) chat` and `d) drop` at the cut of a decomposition (`18-starting.adoc:396-402`); `x` as a discard of an edit (`18-starting.adoc:419`; `EpicDecompositionDialogue.java:337-341` re-reads only, the text says so).
- `k) kit` at the ready step of an epic (`18-starting.adoc:354`, `:360`; `StartDialogue.java:812-831` offers Enter, `e`, `?`).
- The scope question of the review's chat, `1) this item ← 2) the whole register` (`19-actions.adoc:456`; `ReviewDialogue.java:137-140` opens the epic's chat directly).
- `?` at the ready, adoption and follow-up states prints `operator.dialogue.no_explanation` instead of the state's explanation (`03-dialogues.adoc:41`).
- `--over-scope|--no-over-scope` (finding 4).

Differently:
- `f) finish` of a review asks yes/no first (`ReviewDialogue.java:724-729`); `19-actions.adoc:441-442`, `:457` finish at once.
- `epic archive` with the completion review still to run returns after `control.archive.review_first` (`WorkActionDialogue.java:495-500`); `19-actions.adoc:221` prints the check below it once the review is done.
- The result of ending a plan is worded from the requested action (`WorkActionDialogue.java:312-317`), not from the outcome the runtime reports (`19-actions.adoc:58`, an integrity hold ends as `aborted`).
- The runtime line of the entry and the web-access line of the `w` path (see For the other kind).
- Leaving a selector or a hold prints no "Left" line (findings 12, 21).

## g07-dialogue-actions-layout

`doc/design/terminal-client/03-dialogues.adoc`
- Implemented: the frame with step line, content, prompt (`:19-32` → `StateDialogue.java:1234-1246`, `:1304-1322`); title order catalogue → summary → untitled (`:29` → `StateDialogue.java:1594-1615`); `Enter` takes the preselection (`:39` → `ChoicePrompt.java:902-908`); letters from `operator.key.<relation>` (`:41` → `StateDialogue.java:786-802`); not-offered line (`:53` → `ChoicePrompt.java:1422-1426`); secret with echo off and length (`:54` → `StateDialogue.java:845-864`); unknown type (`:55` → `StateDialogue.java:652-661`); consent without `Enter` default and `Nothing was done.` (`:229`, `:245` → `ChoicePrompt.java:926-953`, `StateDialogue.java:607-612`); leave line on `q` and `Ctrl+C` (`:43` → `ChoicePrompt.java:1345-1363`, `StateDialogue.java:556-560`); language switch after `language.record` (`:496` → `StateDialogue.java:602-606`, `:634-642`, from the value sent, not from what the runtime recorded); the prompt wrapped between keys (`19-actions.adoc:447` → `PromptWrap.java:49-56`).
- Not implemented in these files: `?<n>` and the state's explanation for a state prompt (`:42`, `:224`; `askState` prints one generic line `operator.state.help`, `ChoicePrompt.java:898-900`, `:1254-1258`); numbers that toggle in the state prompt and `✎` for a changed line (`:40`, `:219`; a list parameter is asked after the link, `StateDialogue.java:1020-1039`); the long value shortened in the middle (`:30`); the event stream while a prompt waits and `already_answered` (`:290`, g07-2); the optional consent's "what it goes on with" (`:246`); the remembered-consent line (`:248`); check lists with spinner and `✓`/`✗` (`:254-265`; one progress line only); time, role, harness and tokens of a model at work and `q` there (`:270-277`, g07-7); `!` (`:52`, an open item by the design itself).
- Differently: the consent prompt always carries `q) leave` (`:229` vs `ChoicePrompt.java:963`); consent keys in the `askConsent` path (g07-1); `--no-input` (`:301`, g07-5, g07-6, g07-11); content wrapped at 76 characters, not cells (`:30`, g07-12); refusals of a read (`:296`, g07-3).

`doc/design/terminal-client/19-actions.adoc`
- Implemented: the menu's entries from the runtime's list with disabled reasons (`:92` → `ActionMenus.java:231-246`); the decision first on a waiting plan (`:92` → `ActionMenus.java:159-171`); the hold's acts above the plan's and its end in place of the plan's (`:92` → `ActionMenus.java:71-81`); mnemonics from `operator.actions.key.*` (`:91` → `ActionMenus.java:290-298`); an ended subject offers the chat alone (`:92` → `ActionMenus.java:133-138`); the review's calls (`:448` → `WorkActionsClient.java:298-347`); chat routes, stop, proposal (`:462-505` → `WorkActionsClient.java:369-570`).
- Not implemented in these files: labels and keys for `Plans at once`, `Kit…`, an epic's settings (`:79-81`); the acts _commit or restore_, _accept/refuse these changes_, _take it as the baseline_, _stage it again_, _drop it_, _give up the landing_ (`:342-360`, g07-13).
- Differently: an epic's and a landing's hold acts from the client's table (g07-4).

`doc/design/terminal-client/08-transcripts-later.adoc`
- Implemented: arguments as answers by matching the state's facts, unused arguments reported (`:27-34` → `AspectRunSource.java:132-154`, `:319-328`); a consent answered only by `--consent <kind>`, `--no-icons`, `--no-advice` (`:58` → `AspectRunSource.java:330-344`); `--yes` never answers a consent (`AspectRunSource.java:293-296`); the run from `settings.choose` and back (`:182` → `AspectRunSource.java:253-290`).
- Differently: the stop line (`:43`, `:54` → g07-6); server states under `--no-input` (`:47` → g07-5).

`doc/design/shared/consents.adoc`
- Implemented: no `Enter` default, yes/remember/no from the links (`:32`); the speech consent's body with `kind` and `revision` and the walk ended by a refusal (`:187` → `SpeechDialogue.java:219-227`); `Sends` and `never` lines (`:193` → `SpeechDialogue.java:247-252`).
- Not in these files: `common.consent.once_only` (`:30`), `common.consent.remembered` with the withdraw hint (`:34`).
- Differently: a consent state is recognised by link ids and a `kind` fact, not by its id `…consent` (`:19` vs `StateDialogue.java:762-770`).

## g08-tui

Implemented:
- Alternate screen, hidden cursor, keypad mode, `Display`, `BindingReader`/`KeyMap`, restore in a `finally` (`15-overview.adoc:666`; `TuiScreenDriver.java:325-379`, `:583-592`).
- The model apart from the drawing; the selection by row id; `Esc` closes help, then clears the filter, then pops (`15-overview.adoc:297-303`; `TuiViewStack.java:344-359`).
- The registry, its guard and the footer by priority with `? help` / `? more` (`15-overview.adoc:308-311`, `:397-410`; `TuiKeyRegistry.java:456-478`, `:530-544`, `:661-681`).
- The key table of the overview and of the plan view (`15-overview.adoc:313-388`, `16-plan-view.adoc:157-199`; `TuiKeyRegistry.java:695-737`, `:881-921`), `w` excepted.
- The help overlay: groups, wrapped lines, the row's details dropped first, `Esc close` (`15-overview.adoc:467-474`; `TuiLayout.java:544-581`, `TuiKeyRegistry.java:298-321`).
- Thresholds 60 / 80 / 100 columns and 20 rows, the reports' 70 (`15-overview.adoc:495-522`; `TuiLayout.java:41`, `:75-96`).
- The reasons and their order (`15-overview.adoc:554-580`; `TuiScreenDriver.java:193-216`, `FullScreenAvailability.java:32-43`).
- The status row, the banner, the `n more above/below` indicators with their arrow forms (`15-overview.adoc:53-54`; `TuiLayout.java:196-209`, `:984-1011`, `:1067-1076`).
- The filter inside the view, `Esc` cancels (`15-overview.adoc:211-212`; `TuiScreenDriver.java:444-498`).
- The hand-off to a dialogue: cursor shown, alternate screen left, re-entered on return (`15-overview.adoc:623-631`, `04-console.adoc:234-240`; `TuiScreenDriver.java:594-607`, `:714-730`).

Not implemented:
- The longest wait beside the needs count in the header (`15-overview.adoc:43` "what needs the operator with the longest of these waits"; `TuiLayout.java:398-415`, `TuiScreen.java:39-42` carries counts only).
- `w` (where the time went) in the plan view (`16-plan-view.adoc:185-186`; the design itself says "not built yet", `15-overview.adoc:420-421`).
- The text key `operator.overview.keys.group` for `1`..`4` below 120 columns (`15-overview.adoc:338`): every digit is `act_row` (`TuiKeyAction.java:38-54`).
- `operator.plan.more_above` / `more_below` (`16-plan-view.adoc:297-303`): the catalogue has no such keys, the layout uses `operator.overview.more_above` on every level (`TuiLayout.java:1000`, `:1008`).

Differently:
- "the terminal's resize signal redraws" (`15-overview.adoc:666`): the `WINCH` handler is empty and the 250 ms poll notices the size (`TuiScreenDriver.java:327-330`, `:352-362`).
- "One thread draws" (`15-overview.adoc:668`): the suspend handler and the shutdown hook write too (finding 3).
- "re-enters the alternate screen only on a normal return" (`15-overview.adoc:637`): also after an exception (finding 4).
- "a level is a record of its kind, its parent, and its selection by row id (`TuiViewStack`)" (`15-overview.adoc:302-303`): `TuiLevel` is a record of kind, id and title; the selection is in the mutable private class `Frame`, the parent is the position in the list (`TuiLevel.java:26`, `TuiViewStack.java:33-40`).
- "every footer is built from the key registry" (`15-overview.adoc:418-419`): the menu's footer is a catalogue line (finding 5).
- The header's counts are separated by one space (`TuiLayout.java:410-412`), the design draws two (`15-overview.adoc:30`, `:43`).
- `n` (the nodes not in this plan) is bound and in the plan's footer cells (`TuiKeyRegistry.java:788`, `:907`); the key table of `16-plan-view.adoc:157-199` and the literal footer of `15-overview.adoc:443` do not list it.

## g09-overview-app

Implemented:
- Two roots, one stack, `Esc` pops one level and restores its model (`15-overview.adoc:227-303`;
  `OverviewFullScreenApp.java:4684-4762`, `:5161-5187`).
- Four bands, groups, `Space`/`Enter`/digits/`Tab`/`o` (`15:45-47`; `:3427-3555`).
- Connection state and reading again every second (`15:596-618`; `:1736-1761`, `SnapshotRecovery.java:98-110`,
  `:1204`).
- Leaving line with the place, also when nothing arrived (`15:643`; `:411-419`, `:430-440`).
- Saved place and the system choice (`15:674`, `25:158`; `:1047-1140`).
- Activity stream open only while its level is shown, gap and reset read again (`16:144-145`; `:2284-2354`,
  `WorkerActivityStream.java:103-149`).
- Changes level: file read outside the monitor, overtaken read dropped (`16:206`; `:4012-4063`, `:2423-2490`).
- Reports: `Enter` opens the detail and reads, `m`, `M`, `p`, `e` (`24:118-128`; `:4429-4547`).
- System: `a` menu, `w`/`b`/`p`, drain line below the header (`25:134-156`; `:2492-2511`, `:4627-4682`, `:1915-1927`).
- Dialogue hand-off leaves and re-enters the alternate screen, fresh snapshot afterwards (`15:623-631`; `:1320-1340`,
  `:1655`, `:2902`).

Not implemented:
- The longest wait in the header (`15:43`) — finding 4.
- Counts in the header on the `projects` root (`15:43`, `17:48`) — finding 3.
- `Show more`/paging of what waits (`shared/needs-and-find.adoc:54`) — finding 1.
- `The plan changed: replan` in the header for a moment (`16:204`): no text or state for it in `overview/` or
  `planview/` (`grep replan` finds only the completion report's printing).
- `w` in the plan view (`16:185-186`); the design itself says it "is not built yet" (`15:420`).
- `bundle_drift` in the group _This machine_ (`15:45`): `NeedsOperatorKind` has no such constant, so
  `OverviewGroup.of` cannot place it; an unknown wire kind becomes `OTHER` and lands in _Unblock_.
- "the view's notice buffer is inactive while it is suspended" (`15:634`) — finding 10.

Differently:
- `Enter` on a waiting node prints the questions instead of opening the decision (`16:63`) — finding 6.
- System `Enter` on `Work` and `p` (`25:132`, `shared/system.adoc:90`) — finding 14.
- `E` on the overview falls back to the first project (`15:202-203`) — finding 12.
- The plan level binds `n` (`NON_LANE`, `OP/tui/TuiKeyRegistry.java:788`, `:907`; handled at `:3061`) which the key
  table of `16-plan-view.adoc:157-199` does not list.
- "redraws only what changed" by an event that marks the model (`15:668`): the app raises `WINCH` instead — finding 16.

## g10-levels

Overview root (`15-overview.adoc#full-screen-layout`, `ProjectsOverviewLevel`):
- Implemented: four bands in the design's order with glyph, name and count (`:304-324`, `:482-489`); groups of needs
  and one numbered row per group below 120 columns, every need a row from 120, the first nine numbered (`:687-714`,
  `:791`); band budgets, `N more`, the needs band folding first when the bands do not fit (`:417-445`,
  `15-overview.adoc:46`); row ids by identity (`:647-665`).
- Differently: _Ended today_ (findings 1, 2; no `ran`); _Waits_ shows `paused at <phase> · <reason>` and takes paused
  plans that carry a need kind (`:540-573`; design `15-overview.adoc:49`, ledger 337); a `Runs now` row has title and
  facts only, no state cell and no time column (`:513-538`; design `:50`, ledger 078); the age of a group row is cut
  (ledger 070); `This machine` holds `bundle_drift` in the design (`:45`) and `NeedsOperatorKind` has no such value
  (ledger: text `overview.needs.bundle_drift` missing).
- Not: the second line of a running row from 100 columns (phase with tasks, pull request, whole duration, epic).

A project (`15-overview.adoc#full-screen-project`, `ProjectWorkLevel`):
- Implemented: by plan and by epic, plans without an epic, _Alongside_ with landings and the setup row, off track in the
  details, the pull request URL under `?` (`:143-186`, `:274-277`, `:302-313`, `:315-339`).
- Differently: the row is `need | state (short word) | ▸ plan  Title | phase · long state`, no time column; the design
  row is title, state sentence with its sign, time (`15-overview.adoc:151-152`; ledger 078, 338); a held plan's sign
  (finding 3); the failed landing takes `Style.Role.DANGER` (ledger 348).

Ended work (`15-overview.adoc#ended`, `EndedWorkLevel`):
- Implemented: pages appended as the operator scrolls, the first page refreshed without losing older ones, outcome word
  from the catalogue, reason and URL in the details (`:92-131`, `:189-199`, `:218-227`).
- Differently: facts are `#412 · today 15:59`; the design puts outcome, time and pull request in the state cell and the
  run time in the time column, under a header row `Title / Outcome / ran` (`15-overview.adoc:716-726`); no run time,
  no header row (ledger 052, 077).

Plan view (`16-plan-view.adoc`, `PlanViewLevel`, `WorkerActivityLevel`, `ChangesLevel`, `PlanCompletionLevel`):
- Implemented: open one level / fold toggle / close as three separate acts (`PlanViewLevel.java:291-346`), `*`
  (`:353-364`), `.` (`:371-374`), tokens toggle; the activity level with head, banner, gap, server-only, empty, entry
  names kept across reads, `Enter` opening an entry once (`WorkerActivityLevel.java:298-308`, `:353-385`); the changes
  level with the file's hunks below its row, `−`/`+` marks in the level and ASCII marks printed, the path full in the
  printed row, an overtaken file read dropped (`ChangesLevel.java:266-283`, `:381-393`, `:533-552`).
- Differently: the tree of process nodes instead of the route with rounds (ledger 079); the plan's lines are one joined
  leaf row inside the list, not fixed lines above it (`PlanViewLevel.java:574-607`; ledger 007, 055); the ended head
  (finding 5); the tokens by phase and role are summed in the client and carry no raw components
  (`:625-664`; design `16-plan-view.adoc:61`; ledger 001, 057); a pruned node prints its reason token (finding 12).
- Not: `w` (where the time went) has no model in these files; "when a new round begins, the one before it folds"
  (`16-plan-view.adoc:204`) — nothing removes from `expandedNodes`; `The plan changed: replan` in the header.
- Completion level (`24-reports.adoc#completion`): outcome, reason, ran, deliverables, decisions, own calls, change,
  change map and tokens are rows; not: the answer of a decision and who gave it (`PlanCompletionLevel.java:141-148`;
  ledger 286), `w` and `t` in the level (`24-reports.adoc:139`), the longest waits.

Projects (`17-projects.adoc#explorer`, `projects/*`):
- Implemented: the four groups, _Recent_ without the favourites, the mark and the star, `needs you: N` first and
  reserved, roles of the facts (`ProjectsExplorerLevel.java:331-372`); the menus of a ready project, one that is not
  ready (disabled `e`/`p` with the reason), one being added, a released one, _Continue starting_ first
  (`ProjectsExplorerActions.java:74-146`).
- Differently: `All projects` is sorted in the client, "most used" by last activity (question 2); the menu's keys are
  literals (finding 14). Ledger 171, 172 for the cut of the facts.

Reports (`24-reports.adoc#full-screen`, `reports/*`):
- Implemented: grouped by project, epic, plan in the runtime's order, headings not selectable, `created · sent` only
  where they differ, the subject's role over the whole cell, details = body and id, `without`/`withoutAll`/`neighbourOf`
  for `m` and `M` (`ReportsLevel.java:144-232`, `:269-301`).
- Differently: the role of an ended report is found by comparing rendered texts (finding 13); fixed widths (ledger 285);
  only the first page (ledger 283).

System (`25-system.adoc#full-screen`, `system/*`):
- Implemented: six figures in the design's order from one formatter for both views (`SystemView.java:145-156`), the
  sections behind `Enter`, the footer from the registry with `b` and `p` named by their target, window and grouping
  cycles, tokens never money, `not measured` with the harness.
- Differently: the workers under the root figure are fixed-width strings, not the grid row of `25-system.adoc:121`
  (finding 10); a state outside `overview.state.*` is its wire word (finding 12).
- Not in these files: the progress line while draining below the header, "below 80 columns the details lines are left
  out" (`25-system.adoc:156-157`) — the level always returns the details; the driver decides.

## x1-picocli-tree

- Implemented: the verb list of `01-commands.adoc:21-131` but for the items below; `--tui` on the root (`:24`, `OP/PmOperator.java:90`); no verb `start` and no verb `onboard` (`:19`); the console-only words `tui`, `help`, `exit` come from `OperatorVerbs.CONSOLE_ONLY` and are no shell verbs (`:163-173`, `OP/OperatorVerbs.java:34`); `web qr` registered to refuse (`:195`, `OP/WebCommand.java:280`); `--json` handed to a parent is refused (`:259`, `OP/PmOperator.java:435-459`); exit codes 0/1/2/3/4/130 (`:288-309`).
- Not implemented, and a document says so (no defect):
  - `harness install|update|remove|status`: registered as `client` (`OP/ClientCommand.java:35`); `doc/Traceability.adoc:466` names "the verb `harness`, `--scope`, `--yes`, …" as not yet implemented, and the work package `doc/plans/harness-decision-log-hold-names.adoc:22` renames `ClientCommand` to `HarnessCommand`.
  - `workflows validate|catalogue` (specification `:137-140`): work package `doc/plans/cli-unit-validate.adoc` ("Design the two verbs …").
  - `waive`, `decline`, `unwaive`, `waivers`, `grant-access`, `decision-log export`, `discharge-owed`, `drop-capture`, `quality-report`, `audit verify`, `profile`, `epic-worktree`: the design's open verbs, `01-commands.adoc:200`.
  - `plan <plan_id> --time` and `plan report --time` (`01-commands.adoc:75`, `:142`): no `--time` option exists; `plan --time` is a deliverable of the staged plan `PLAN-UI3-17` (`.plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-17-time-epics-reports-and-system.md:23`).
- Not implemented, and no document says so: `kit`, `plan timeline`, `config ecosystems` (x1-picocli-tree-6); `epic auto --at-once` (x1-picocli-tree-7); the common options on the aspects (x1-picocli-tree-2).
- Differently: `epic next --raise-scope|--no-raise` for the design's `--over-scope|--no-over-scope` (x1-picocli-tree-7); options the code has and the design's listing does not: `status|plans --by-epic` (named only in `01-commands.adoc:257`), `answer -i|--interactive`, `plan --task` as a second name of `--activity`, `epic review --agree`, `project release --force`, `recipe run --source`, `credentials set --kind`.
- Specification `01-cli-and-installer.adoc:210` ("picocli with the `picocli-codegen` annotation processor … help, completion, and ANSI output come from picocli"): implemented (`pm-operator/pom.xml:130-153`, `OP/CompletionCommand.java:58`).

## x2-tests

Not judged: this reader read no production file against a design document. The one place used is
`doc/design/terminal-client/04-console.adoc:319` (FFM, no JNI): implemented in
`pm-operator/src/main/java/de/planmarshall/operator/OperatorContext.java:465-473`, not guarded by the test named for
it (x2-tests-1).

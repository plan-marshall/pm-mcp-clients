# PLAN-17: The terminal client, assessed rigorously, and a re-design modelled as boards and decided with the operator

epic: ui-improvements-2
workstream: WS-04

> Staged plan spec, **CLAUDE CODE ONLY**. Staged 2026-12-14 on the operator's word: "create a new Claude Code only plan, similar to the already archived analysis. The goal is a
> full assessment of pm-operator regarding implementation status (terminal, TUI), usability, shortcuts, autocomplete, how relevant the information being displayed is, whether the
> structure of information is correct / optimal, and such. It is to be a rigorous quality assessment. For the proposal the plan must walk me through the similar structured boards.
> Although not that visual like the web, we must use the corresponding design skills." Neither a `/plan-marshall` plan nor a runbook lane: it is a direct Claude Code session in its own
> worktree, because the work is looking at the running terminal client, drawing alternatives and deciding between them with the operator, which a lane cannot do. The queue row is
> `parked` on purpose (the precedent of PLAN-12: `next` never emits a parked row; the queue's `lane` vocabulary has no value for this form, `epic.md` § Queue annotations). This spec is
> SELF-SUFFICIENT. **It changes no source file and builds nothing of the re-design**: its outputs are one document, local boards the operator decides on, and the inbox messages that make
> the orchestrator stage the plans that build the decided design. Six deliverables, the cap.

## Objective

`pm-operator` is the operator's second client, and the only one that works over a plain terminal: a console (JLine 4, `PmConsole.java`, 1171 lines) with picocli verbs, and full-screen views
(`tui/`: `TuiScreenDriver`, `TuiLayout`, `TuiKeyRegistry`) for the overview, the plan view, reports, system, the projects explorer and the chat. It is 136 main classes and 54,365 lines with 221 test
files, specified by 28 design documents (`doc/design/terminal-client/01` to `28`) that carry the status `AGREED`. Nobody has yet looked at it as a person who has to run work from it sees it.
This plan does that **rigorously** and then **prepares a re-design** in the way PLAN-6 (the identity marks) and PLAN-12 (the designer) did: model a number of alternatives as boards, show them
in rounds, let the operator decide, and write the decision down so completely that a plan can build it without asking again.

The assessment answers, with evidence and a score, seven questions:

1. **Implementation status.** What of the design and of the specification is built, partly built, missing, or built differently; what runs that no design describes; what no test guards; and
   whether the packaged native binary behaves as the JVM run does.
2. **Usability.** What a person has to press, type and read to get twelve named tasks done, and where the client fights the task.
3. **Keys and shortcuts.** Every key at every level: collisions, mnemonics, discoverability, the same key meaning the same thing, the terminal's own hazards (`Esc` delay, `Ctrl+S`, `Alt`,
   multiplexers, ssh), and the consistency with the web app's registry (PLAN-2).
4. **Completion.** What `Tab` completes at the console and what it does not, whether it is right in context, how candidates are shown, history search, abbreviations, and completion of the
   non-interactive CLI in a shell.
5. **The relevance of the information.** For each screen: the question the person asks of it, and for every line and column whether it is needed, useful, noise, or missing.
6. **The structure of the information.** Order (does the first screenful answer "does anything need me"), grouping, labels, ids against names, truncation at 80, 120 and 200 columns, density,
   empty states, headers and footers, the three texts of a refusal.
7. **The craft in monospace and the degradation.** Hierarchy, rhythm, alignment, the glyph set and its ASCII fallback, colour that never carries a state alone, contrast of every style pair on a
   dark and a light terminal, 16-colour, `NO_COLOR`, `TERM=dumb`, a screen reader's linear reading, a resize, a terminal smaller than 80 by 24, pipes and exit codes.

The proposal is not a list of fixes. It is a design the operator chooses between on boards: the same screens drawn on the same character grid with the app's real palette and glyphs, one board per
alternative, with the keys that drive it as numbered steps.

## Deliverables

1. **The client is running, and the inventory and the walk list are made**
   - What: in the session's own worktree (`.plan/local/worktrees/17-terminal-quality-review`, created from `origin/main` upfront), build the module through Maven only
     (`./mvnw -pl pm-operator -am package -DskipTests`; `GRAALVM_HOME` set means the native binary may be built and compared, otherwise the document says the native comparison was not made and
     why). Run it against the mock runtime on this plan's OWN ports, mock web `20170` (and `20171`, reserved, no app is started here): `PM_MOCK_WEB_PORT=20170 pm-mock-runtime/start.sh` after
     `lsof` shows the ports free; the captures of `ScreenCaptureIT` (`doc/design/terminal-client/27-tui-testing.adoc:153`, "Screen Captures for Review": `./mvnw -pl pm-operator verify
     -Pintegration-tests -Dit.test=ScreenCaptureIT -Dpm.screens=SET -Dpm.screens.out=/absolute/path/.plan/temp/terminal-review/SET`, the sets under `pm-operator/src/test/resources/screen-captures/`)
     are the first source of screens; for anything a set does not reach, drive the process on a pseudo-terminal of a pinned size with `PtySession`'s method (`pm-operator/src/test/java/de/planmarshall/operator/transcript/PtySession.java`, `ScreenCaptureIT.java` beside it) (`script(1)`; `expect` is installed,
     `tmux` is not). Never stop or reuse a process this session did not start; port `5173` belongs to another project. Then make the **inventory**: every verb of the command tree
     (`01-commands.adoc`), every console part (prompt and badges, pushed notices, history, `Tab`, `exit`), every full-screen view and the keys that open it (overview `plans`, plan view, projects
     explorer, reports `R`, system `S`, cleanup, the actions menu, the help overlay, the chat), every dialogue (onboarding steps 1 to 7, a decision in each variant of `14-transcripts-decisions.adoc`,
     a question, a hold, a review, start and start-epic, the plan's settings, the runtime acts), every refusal and error state, and every non-interactive form (`--no-input`, piped output,
     `TERM=dumb`, `NO_COLOR`, a non-terminal stdin), each row naming the design document and the class behind it. From it make the **walk list**: one row per state, the way it is reached (a
     capture-set line, or the scripted keys), and the sizes it is walked at: 80 by 24, 120 by 40 and 200 by 50; a dark and a light terminal background; truecolor, 16 colours and `NO_COLOR`; `en`
     and `de`. Screens go only under `.plan/temp/terminal-review/` of the session's worktree, which is not tracked.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: the inventory table has one row per verb, console part, view, dialogue, refusal and non-interactive form with its design document and class; the walk list has one row per state with the capture-set line or the scripted keys that reach it, or a named reason it cannot be reached (evidence order: `none`).
2. **The implementation status, and the walk**
   - What: (a) **design against code against behaviour**: every section of the 28 design documents gets a verdict `built`, `partial`, `missing` or `deviates`, with the line of the design quoted and the
     file and line of the code (or the capture) behind it; behaviour the client shows that no design describes is listed as `undocumented`. (b) **specification and watch**: the rows of
     `doc/Traceability.adoc` for the operator, the specification parts the terminal implements (`doc/specification/cli-and-security/`), and the entries of `doc/ImplementationWatch.adoc` and
     `doc/implementation-watch/` are reconciled with (a): what the watch says is open and is built, what it says is done and is not. (c) **the tests**: each of the three layers of
     `27-tui-testing.adoc` (model and layout, `VirtualScreenTerminal`, `PtySession`) mapped to the design sections it guards; a section no layer guards is `unguarded`, a test that can never fail
     (a literal compared with itself, an assertion on a mock's own answer) is named. (d) **the walk**: every state of the walk list at the sizes, colour modes, languages and backgrounds of
     Deliverable 1. Every finding gets an id `TE-NN`, a severity (`blocker` unusable or unreadable, `major` confusing or cannot be done, `minor`, `polish`), a kind (`status`, `usability`, `keys`,
     `completion`, `information`, `visual`, `a11y`, `robustness`, `consistency`, `text`), the state, the size, the colour mode, the language, the capture file name, and the line of the design where
     the design is the basis. Judge against the design AND against plain reading, and say which; a taste is not a defect. A finding the epic already holds (the register in `epic.md`, PLAN-6's
     `[CL]` letters, PLAN-7's terminal running count) is cross-referenced, never re-filed.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every section of every design document of the terminal client has one of the four verdicts with its quoted line and its code or capture reference; every row of the traceability table and every watch entry for the operator is reconciled; each of the three test layers is mapped; every row of the walk list has a verdict `ok` or one or more `TE-NN` findings (evidence order: `none`).
3. **The quality assessment: tasks, keys, completion, information, craft**
   - What: one scorecard, **screen by dimension**, each cell scored 0 (unusable), 1 (poor), 2 (adequate), 3 (good) or 4 (exemplary) with an evidence line, and no score without one. The
     dimensions and what each measures: **(a) tasks** — twelve tasks run end to end and counted in keystrokes, decisions, lines read and dead ends, and put beside the web app's count where the web
     does the same task (onboard the machine; see what needs me; see what runs; answer a question; take a decision in parts; read a report; pause, start and cancel a plan; start a plan or an epic from
     a source; open a plan's view down to a leaf; find a project or a plan; change a value at the machine, the project and the plan level; check the system and restart the runtime; run a cleanup;
     chat with the planning role; pair a phone); **(b) keys** — the matrix of every key of `TuiKeyRegistry` (and of the console's keys table, `04-console.adoc` "Keys of the Console") by level, with
     collisions, the mnemonic, where the key is shown (footer, help overlay, `?`), the same key meaning the same thing at every level, the terminal's hazards, the comparison with the web's registry
     (PLAN-2) and with the yardsticks a terminal person knows (`less`, `htop`, `k9s`, `lazygit`: named from knowledge, the keys listed, nothing fetched); **(c) completion** — a matrix of what `Tab`
     completes (verbs, options, aspects, ids of questions, projects and plans) against what exists, tried in each context (after `plan`, after `--project`, in an option value, a mistyped verb), the
     candidates' display (menu, grouping, descriptions, order), `Ctrl+R`, abbreviations, speed when a runtime read is needed, and whether a shell completion script for the non-console CLI exists and
     installs; **(d) information** — for each screen the question the person asks of it, the first screenful against that question, and every line and column marked `needed`, `useful`, `noise` or
     `missing`; order, grouping, labels, ids against names, truncation at the three widths, empty states, the three texts (what happened, why, what to do) of ten refusals picked across the verbs,
     and the vocabulary against the web's catalogue; **(e) craft and degradation** — hierarchy, rhythm, alignment, the glyph set and its ASCII fallback (`Glyphs.java`, `AsciiOutput.java`), wide
     characters, truncation marks, colour never the sole carrier of a state, the contrast ratio of every style pair of `Style.java` and `OperatorStyle.java` on a dark and a light terminal
     background (computed, with the background assumed and said), 16 colours, `NO_COLOR`, `TERM=dumb`, a screen reader's reading of a redraw, a resize, a terminal below 80 by 24; **(f) robustness** —
     `Ctrl+C` and `Ctrl+D` in every state, a lost runtime and its return, a long output, exit codes against `01-commands.adoc`, a non-terminal stdin, and the start time of the JVM run against the
     native binary where one was built. **The design skills are used, and said so:** `frontend-design:frontend-design` as the critique of hierarchy, density and rhythm, each of its rules named as
     transposed to a character grid; `dataviz` for anything the client draws as a bar, a tree, a sparkline or a table (form and colour rules); `a11y-enforcer:contrast` for every style pair (the
     ratios are computed and tabled); `a11y-enforcer:a11y-check` for what applies to a terminal (the reading order, the non-colour carrier, the linear reading), with the part it cannot run
     named; `theme-readability` and the project `ui-audit` are web tools: their rules are read for what transposes, the document says "not run on the terminal, and why". **No design skill for a
     terminal is installed; the document says so as a gap and names how each web rule was transposed.** Each skill's result row says what it found and what it did not cover.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: the scorecard has a score and an evidence line in every cell, the twelve tasks are tabled with their counts, the key matrix and the completion matrix are complete for every level and context, every screen has its relevance table, ten refusals are read against the three-text rule, every style pair has its ratio on both backgrounds, each skill has a result row including "not run, and why", and every weakness found is a `TE-NN` finding (evidence order: `none`).
4. **The alternatives, modelled as boards**
   - What: model at least three alternatives of the client as boards, in the way of `.plan/temp/1_plans_epics` and the designer boards of PLAN-12 (an `index.html` that opens the final board, a
     `boards.html` as the source, `render.mjs` rendering each board to a PNG through the Playwright copy in `pm-web-e2e/node_modules`, `archive/round-N/` for each round shown; the files under
     `.plan/temp/terminal-redesign/` of the session's worktree, moved to the main checkout's `.plan/temp/` when the session ends). The boards are **less visual than the web's and exact instead**:
     every screen is drawn on a **character grid** (a monospaced cell grid with a column ruler at 80, 120 and 200 and a row ruler at 24, 40 and 50, so no board can cheat a width), with the client's
     real palette and glyphs read from `Style.java`, `OperatorStyle.java` and `Glyphs.java`, in a dark and a light terminal, plus one 80 by 24 board in `NO_COLOR` and one in the ASCII glyph
     set; the captures of Deliverable 1 are drawn first as the **baseline** every alternative is measured against. The alternatives differ in the idea of the information architecture and the
     interaction, not in colour. Every alternative states: (1) what stands on the first screen and in what order (the answer to "what needs me"), and what is behind a key; (2) the key model: global
     keys, keys per level, a filter, a command palette or a prompt line, how help is shown, what `Esc` and `q` do, and the numbered keystrokes of each of the twelve tasks; (3) the completion
     model: what completes where, how candidates are shown, what is previewed, history search; (4) the layout rules: what a single column does at 80, what a list with a detail does at 120 and
     200, how a row truncates, how the footer and the header are used; (5) the degradation: 16 colours, `NO_COLOR`, ASCII, `TERM=dumb` with its printed equivalent, a terminal below 80 by 24;
     (6) the consistency with the web app and with what a terminal person expects. Examples of ideas, not a list to copy: the baseline repaired part by part (the yardstick); an
     attention-first overview (what needs me, what runs, what waits, what ended, in that order); a list-and-detail cockpit that is one column at 80; a command-first console with a richer
     completion menu and fewer full-screen views; one drill-down stack with a breadcrumb and a `:` palette. The session chooses its own ideas from what the assessment found. The states every board
     shows: the overview, a plan's view down to a leaf, a decision with a question open, the console prompt with a pushed notice and a completion menu open, a refusal, the help, and an empty
     state. Where a bar, a tree or a table is drawn apply the `dataviz` skill's form and colour rules and `frontend-design:frontend-design` for the craft; every colour pair on a board has its
     ratio stated (`a11y-enforcer:contrast`). Each alternative is rated against the same criteria, written beside it, each with its figure: the keystrokes of the twelve tasks, the keys needed to
     reach any item, the lines of output at 80 columns, the density, the contrast, the degradation, and the cost and risk of building it in `pm-operator` (a new dependency, a new TUI library, a
     change of what the runtime serves, or a change of the native image is the operator's decision and is named as such; JLine 4 and picocli are the standing basis).
   - Persona: plan-marshall:persona-documenter
   - Skills: none
   - Done when: at least three boards exist as PNG beside their source, each showing the seven states at 80 by 24, 120 by 40 and 200 by 50 in a dark and a light terminal, with the `NO_COLOR` and the ASCII variants, and the baseline drawn from real captures; every colour pair on a board has its ratio stated and passes the rule the document names, or is listed as an exception with its reason; the keystrokes of the twelve tasks are numbered per alternative; each alternative carries its ratings against the criteria (evidence order: `none`).
5. **Show, discuss, decide**
   - What: show the operator the boards in a first round (a short comparison of the alternatives, the scorecard's weakest cells, the ratings, a recommendation, and the open points as a numbered
     list with a proposal each, as round 2 of the identity marks did), take the operator's answers, and model the next round from them; repeat until the operator says "decided". The session is
     interactive: it asks in the conversation, one open point at a time where they depend on each other, and never decides a design question itself. The boards of each round are kept in
     `archive/round-N/`; the final board is the decided design. The boards are local files of the operator's machine: never committed, uploaded, published or turned into an artifact.
   - Persona: plan-marshall:persona-documenter
   - Skills: none
   - Done when: every open point has the operator's recorded answer (a stated "all as proposed" counts for the points it names) and the final board shows the decided design in both terminal backgrounds, at three sizes, in `NO_COLOR` and in ASCII; the rounds held are listed with their dates (evidence order: `none`).
6. **The document, the plans that follow, and the pull request**
   - What: write `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (new; the folder holds the other reviews and links in its `README.adoc`): scope and method (and whether it was run before
     or after PLAN-6 and PLAN-7 changed the terminal's lines), the inventory and the walk list, the implementation-status table, the scorecard, the findings table (`TE-NN`, kind, severity, state,
     finding, evidence, proposed fix in one sentence, files it would touch), the task paths, the key and completion matrices, the relevance tables, the skills' results, the alternatives with their
     ratings in words (the boards are local; the document names their paths and describes each so that it stands without the image), the operator's decisions with their dates, and **The Agreed
     Design**: every rule of the decided design written out (the information architecture of each screen in order, the key model per level, the completion model, the layout rules at the three
     widths, the texts in `en` and `de` as new or changed catalogue keys, the glyph set and its fallback, the colours with their ratios, the degradation) so that a plan can build it without the
     boards. Add the list of changes it implies to `doc/design/terminal-client/*` (and to `doc/design/shared` where a shared screen changes) as a list, not as an edit of them. State plainly what was
     not looked at and why (a real terminal emulator's rendering of glyph widths and fonts is not seen through a pseudo-terminal; a native binary not built; a runtime other than the mock). Findings
     are numbered once and never renumbered. Then group the Agreed Design and the findings into clusters that a plan of at most 6 deliverables can build (by area, not by severity alone: the
     implementation gaps of Deliverable 2, the overview and plan-view information, the keys and the help, the completion, the console's notices and refusal texts, the degradation and the
     accessibility; a new dependency, a new TUI library, a changed wire or a change of the native image is named as the operator's decision and never assumed). For each cluster write ONE message
     with the orchestrator's inbox verb (`orchestrator inbox write --slug ui-improvements-2 --sender-type plan --sender-id claude-terminal-review --kind finding --payload-file …`, the payload
     staged with the `Write` tool first): the cluster's name, the finding ids, what a person sees, the proposed deliverables with their `Done when` (a test that fails first for each, in the
     layer of `27-tui-testing.adoc` that can prove it), the expected surface (full repo-relative paths, swept against the tree) and the evidence. A finding about the web registry's consistency with
     the terminal's is sent as a fold into PLAN-2; findings the register of `epic.md` already holds are cross-referenced, never re-filed. Then commit the document and its README row from the
     session's own worktree (branch from `origin/main`) and open the pull request; it contains no source and no board, so the build gate is `./mvnw verify -Ppre-commit` for the document rules only.
     The merge follows `CLAUDE.md` (Git Workflow): outside a `/plan-marshall` or runbook run the operator's word merges. This session stages nothing itself.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: every finding of Deliverable 2 and 3 is in the table with an id; every decision of Deliverable 5 is in the document; the Agreed Design is written out with no reference to a board for a rule; the document validates against the AsciiDoc rules of the repository; `orchestrator inbox list --slug ui-improvements-2` shows one `valid` live message per cluster and the document maps each finding id and each part of the Agreed Design to its cluster message; the pull request is open, green, and its body names the finding counts, the scorecard's summary, the decisions and the cluster messages (evidence order: `none`).

## Standing Constraints

- **Claude Code only.** This plan is run by a Claude Code session started by the operator in its own worktree (`.plan/local/worktrees/17-terminal-quality-review`, created from `origin/main` upfront, with `.plan/execute-script.py` copied in). It is never emitted as `/plan-marshall` or a runbook lane, and `next` does not select it. The operator starts it and says when it is running.
- **Looking and designing, not building.** No file of `pm-operator`, `pm-api`, `pm-mock-runtime`, `pm-exec`, `pm-relay` or the web modules is changed, and no design document is edited; a fix, even a one-line one, is a finding. The only repository files written are the document and its README row. A build (`./mvnw`) for the capture runs is allowed and changes no tracked file. The boards, their scripts, the captures and the scorecard's working files live under `.plan/temp/` only.
- **Nothing leaves the machine but the pull request.** The boards and the captures are never committed, uploaded, published, turned into an artifact or sent to a hosted page (the operator, 2026-12-13); the document describes them in words and names their local paths. The yardsticks (`less`, `htop`, `k9s`, `lazygit`, the CLI conventions) are cited from knowledge; a web lookup, if one is made, sends no project content, and what it supplied is named in the document as a lead.
- **Rigour.** A score has an evidence line; a verdict has its quoted line and its code or capture reference; a count of keystrokes names the task and the path; a ratio names the pair and the assumed background. A claim the session did not observe is labelled HYPOTHESIS in the document. A finding is never softened to keep a score, and a taste is never reported as a defect.
- **The design skills are used, and said so.** `frontend-design:frontend-design`, `dataviz`, `a11y-enforcer:contrast` and `a11y-enforcer:a11y-check` are loaded where Deliverables 3 and 4 name them; `theme-readability` and `ui-audit` are read for what transposes. The document names each skill used, what it supplied, and the gap that no terminal design skill exists. They are Standing Constraints and not `Skills:` lines because the lane that resolves `Skills:` is not used here.
- **The operator decides.** Every design question is put to the operator with a proposal; none is settled by the session. A new dependency, a new TUI library, a new command, a changed wire and a change of the native image are named in the document as the operator's decision.
- **Own processes only.** Ports: mock web `20170`, `20171` reserved (`AGENTS.md`: `20000 + 10 × NN`; the operator, 2026-12-14: no two plans share a pair). Stop only the mock and the processes this session started, by process id; never the process on port `5173`.
- **Language.** The document is English; German strings are quoted as they appear in the catalogue.
- The merge rule and the commit trailer of `CLAUDE.md`: commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer in the pull request body. ZERO Sonar findings is moot (no code), and is stated as `sonar_open_new_issues=n/a`.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree. Under `.plan/orchestrator/` this session writes only its own inbox messages, through the inbox verb.

## Claim Labels

- OBSERVED (read at `9413643a`, 2026-12-14): `pm-operator` has 136 main classes with 54,365 lines and 221 test files; the console is `PmConsole.java` (1171 lines) on JLine 4.5.0 and picocli (`pm-operator/pom.xml:16,32-50`); the full-screen views are the package `tui/` (`TuiScreenDriver` 641 lines, `TuiLayout` 810, `TuiKeyRegistry` 854, `RowLayout` 795, `Glyphs` 250, `Style` 127) with `planview/`, `overview/`, `reports/`, `system/`, `projects/`, `epicview/`, `actions/`
- OBSERVED: the design is `doc/design/terminal-client/README.adoc` and parts `01` to `28`, status `AGREED`; the console's keys are the table at `04-console.adoc` "Keys of the Console" (`:245-274`); the design says `Tab` "completes verbs, options, aspects, ids of questions, projects, and plans" and "completion is computed from picocli's model of the commands" (`04-console.adoc:267`, `:337`); the line editor section is `04-console.adoc:328`
- OBSERVED: the tests have three layers (`27-tui-testing.adoc:19-40`): model and layout, `VirtualScreenTerminal` with `AnsiScreen`, and `PtySession` on a `script(1)` pseudo-terminal; `ScreenCaptureIT` renders a named set of screens from `pm-operator/src/test/resources/screen-captures/{set}.txt` into an absolute output directory (`27-tui-testing.adoc:153-175`); `script` and `expect` are installed on this machine, `tmux` is not
- OBSERVED: the review folder is `doc/claude_review/ux/` (`README.adoc`, `analysis.adoc`, `findings.adoc`, `visual-assessment-2026-12.adoc`, `designer-redesign-2026-12.adoc`); the way boards were made and decided is `.plan/temp/1_plans_epics` of the main checkout and PLAN-12's boards; PLAN-6 records the result
- OBSERVED: terminal-related work already staged elsewhere in the epic: PLAN-6 D3 prints `[CL]` and `[RH]` before a project and an epic in the terminal's lines; PLAN-7 D3 derives the terminal's running count from `epic.plans()` (`ProjectWorkLevel.java:159`, `StatusCommand.java:623-629`); PLAN-2 builds the web's key registry
- HYPOTHESIS: `ScreenCaptureIT` and `PtySession` reach most of the walk list, and the standard mock scenarios hold the states (a decision with a question, a refusal, a plan with a process tree) — confirm in the capture sets and the scenario files (verify-at-outline); a state they cannot reach is a stated gap, never a reason to guess
- HYPOTHESIS: the client has no shell completion script for the non-console CLI (no `AutoComplete` generation in the sources) — confirm by reading the picocli wiring and the install path (verify-at-outline); if one exists, its coverage is assessed like the console's
- HYPOTHESIS: the pseudo-terminal runs of this machine show the screens as a real terminal would, up to glyph widths and fonts — the document states what a pseudo-terminal cannot show
- HYPOTHESIS: a native binary cannot be built in the session (no `GRAALVM_HOME`) — confirm at the start; if it can, JVM and native are compared on start time and on the screens
- Verify-first clause: before Deliverable 6, re-read the register in `epic.md` § Open Defects and the staged specs PLAN-2, PLAN-6 and PLAN-7 for the terminal: a finding they already hold is cross-referenced or sent as a fold, not filed again.

## Expected Surface

- OBSERVED: `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (new)
- OBSERVED: `doc/claude_review/ux/README.adoc` [append]

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: none on the surface (it changes no source). It reads the terminal as PLAN-6 (D3, the `[CL]` letters in the terminal's lines) and PLAN-7 (D3, the running count of `status`) will change it: run it BEFORE they land to see the current state, or after to see their result, and say which in the document's method section; the operator decides the order. It runs in parallel with any emitted plan, because it touches no source and holds its own worktree and its own ports (`20170`, `20171`).
- Adjacent to: PLAN-2 (the web's key registry: the keys of the two clients are compared and a finding about their consistency is a fold into it), PLAN-1's and PLAN-12's assessments (the same way of working: a walk, findings with ids, boards in rounds, a decision, a written design).

## Hand-Off

Not a command of a lane. The operator opens a Claude Code session in a new worktree and gives it this spec's path:

```text
.plan/orchestrator/ui-improvements-2/plans/PLAN-17-terminal-quality-review.md
```

The orchestrator never emits this plan and never launches it; the row stays `parked` until the operator says it is running, and is transitioned to `shipped` by `analyze` when the pull request is merged and the messages are drained.

## Write-Boundary

The session implementing this spec touches only the files its Expected Surface names. It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` messages — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
messages. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

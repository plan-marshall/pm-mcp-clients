# PLAN-12: The process designer, analysed in full, and a re-design modelled as boards and decided with the operator

epic: ui-improvements-2
workstream: WS-03

> Staged plan spec, **CLAUDE CODE ONLY**. Staged 2026-12-13 on the operator's word ("create another review plan, similar to plan 1 (Claude Code, no
> plan-marshall): analyse the designer thoroughly, use the available design skills and prepare a re-design, in a way similar to `.plan/temp/1_plans_epics`,
> where you modelled a number of alternatives that we discussed as part of the plan"). Neither a `/plan-marshall` plan nor a runbook lane: it is a direct
> Claude Code session in its own worktree, because the work is looking at the running app, drawing alternatives and deciding between them with the
> operator, which a lane cannot do. The queue row is `parked` on purpose: `next` never emits a parked row, and the queue's `lane` vocabulary
> (`plan-marshall`, `runbook`) has no value for this form, so the row's `lane` field is not meaningful here (see `epic.md` § Queue annotations). This spec
> is SELF-SUFFICIENT. **It changes no source file of the web app and builds nothing of the re-design**: its outputs are one document, local boards the
> operator decides on, and the inbox messages that make the orchestrator stage the plans that build the decided design. Six deliverables, the cap.

## Objective

The process designer (`/designer`, `ProcessDesigner.svelte`) is the one part of the operator's work that only the web app offers: a workflow unit is text
and structure side by side. It is a single view of 2264 lines that shows a project's units in a column of about 300 px, the text, the structure, the
building blocks, the frontmatter, the validation and the placing with its difference. PLAN-1's assessment already found its units column too narrow (VA-20) and
the operator wants more than a fix: look at the designer thoroughly, as a person who has to change a workflow unit sees it, judge it with the design skills
that are installed, and **prepare a re-design**. Prepare means what was done for the project and epic marks (PLAN-6): model a number of alternatives as
boards, show them in rounds, let the operator decide, and write the decision down so completely that a plan can build it without asking again.

## Deliverables

1. **The app is running, and the walk of the designer is planned**
   - What: start the mock runtime and the web app on the standing ports (`pm-mock-runtime/start.sh`; mock web `21930`, app `21931`; never stop or reuse a process this session did not start; port `5173` belongs to another project's app). Use the mock scenario `designer` (`pm-mock-runtime/src/main/resources/scenarios/designer.json`) and the states its rows reach (`designer.empty-catalogue`, `designer.unit-invalid`, the validate and place paths of `pm-web-e2e/tests/designer.spec.js`). List every state of the designer into a walk list: the three ways in (a project's setup, a node of the plan view, the machine settings), the input choice (an uploaded file, a pasted text, an installed unit), the text and the structure side by side, the frontmatter, the building blocks, validating with the composed process, placing with the difference first, removing, the empty catalogue, the invalid unit, the phone width. Use the browser tools (Claude in Chrome, or headless Chromium through the Playwright copy in `pm-web-e2e/node_modules`) to look; save screenshots only under `.plan/temp/designer-review/` of the session's worktree, which is not tracked.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: the walk list has one row per state with the scenario or the mock call that reaches it; a state the mock cannot reach is named with the reason (evidence order: `none`).
2. **The analysis: the walk, the reading and the task**
   - What: (a) the walk: each state of the walk list at 1440, 1024 and 390 px, in `en` and `de`, light and dark; (b) the reading: `ProcessDesigner.svelte`, `BlockPalette.svelte`, `WorkflowValidationResults.svelte`, `NodeNarrative.svelte` and the designer's tests read against `doc/design/web-app/process-designer.adoc`, `process-designer-texts.adoc` and `workflow-visual-language.adoc` (a section of the design is `built`, `deviates` or `weak`, with the line quoted); (c) the task: the path of a person who changes a unit (find the unit, open it at the right level, change it, see whether it is valid, see what placing changes, place it or take it back), with the number of steps and decisions each path costs today and where the screen fights the path; (d) the skills: run the project's `ui-audit` on the designer, `theme-readability` on its colours, `a11y-enforcer:a11y-check` and `a11y-enforcer:contrast` on its states, and apply `frontend-design:frontend-design` as a critique of hierarchy, density, rhythm and the way the structure is drawn; each skill's result is named in the document with what it found and what it did not cover. Every finding gets an id `DE-NN`, a severity (`blocker` unusable or unreadable, `major` confusing or cannot be done, `minor`, `polish`), the state, the width, the language and the theme, a screenshot name, and a line quoted from the design where the design is the basis. Judge against the design AND against plain reading, and say which; do not report a taste as a defect. Findings PLAN-1 already holds about the designer (VA-20, and the designer rows of VA-28, VA-33, VA-54 and VA-55) are cross-referenced, never re-filed.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every state of the walk list has a verdict `ok` or one or more `DE-NN` findings; every section of the three design documents named in (b) has one of the three verdicts with its quoted line; the task paths of (c) are tabled with their step counts; each skill of (d) has a result row, including "not run, and why" where it could not run (evidence order: `none`).
3. **The alternatives, modelled as boards**
   - What: model at least three alternatives of the designer as boards, in the way of `.plan/temp/1_plans_epics` (an `index.html` that opens the final board, a `boards.html` as the source with `render.mjs` rendering each board to a PNG through the Playwright copy in `pm-web-e2e/node_modules`, `archive/round-N/` for each round shown; the files under `.plan/temp/designer-redesign/` of the session's worktree and moved to the main checkout's `.plan/temp/` when the session ends). The alternatives differ in the idea of the layout, not in colour: for example a baseline that keeps today's layout and repairs its parts (the yardstick every other alternative is measured against), the structure drawn as a graph of the workflow with the text in a drawer, and one guided path from the choice of the unit to placing it with the text and the structure as steps of it; the session chooses its own ideas from what the analysis found. Each board is built from the app's real tokens (`pm-web-app/src/styles/tokens.css`), its component vocabulary (`doc/design/web-app/components*.adoc`) and its icons (`workflow-visual-language.adoc`), in light and dark, at 1440, 1024 and 390 px, with real German and English strings of `process-designer-texts.adoc`, and shows the same states: the choice of the input, editing the text and the structure, the building blocks, a validation with findings, and placing with the difference. Where a workflow's structure is drawn (nodes, edges, state), apply the `dataviz` skill's form and colour rules; apply `frontend-design:frontend-design` for the craft and `theme-readability` and `a11y-enforcer:contrast` for every colour pair; the boards state the pair and its ratio. Each alternative is rated against the same criteria, written beside it: the steps of the task paths of Deliverable 2, density, the keyboard, contrast and focus, the phone width, and the cost and risk of building it in `pm-web-app` (new components are the operator's decision and are named as such).
   - Persona: plan-marshall:persona-documenter
   - Skills: none
   - Done when: at least three boards exist as PNG beside their source, each showing the five states in both themes and at three widths (a board that cannot show a state names why); every colour pair on a board has its ratio stated and passes the contrast rules of `theme-readability.adoc`, or is listed as an exception with its reason; each alternative carries its ratings against the criteria of the task paths (evidence order: `none`).
4. **Show, discuss, decide**
   - What: show the operator the boards in a first round (a short comparison of the alternatives, the ratings, a recommendation, and the open points as a numbered list with a proposal each, as round 2 of the identity marks did), take the operator's answers, and model the next round from them; repeat until the operator says "decided". The session is interactive: it asks the operator in the conversation, one open point at a time where they depend on each other, and never decides a design question itself. The boards of each round are kept in `archive/round-N/`; the final board is the decided design. The boards are local files of the operator's machine: never committed, uploaded, published or turned into an artifact.
   - Persona: plan-marshall:persona-documenter
   - Skills: none
   - Done when: every open point has the operator's recorded answer (a stated "all as proposed" counts for the points it names) and the final board shows the decided design in both themes and at three widths; the rounds held are listed with their dates (evidence order: `none`).
5. **The re-design document**
   - What: write `doc/claude_review/ux/designer-redesign-2026-12.adoc` (new; the folder holds the other reviews and links in its `README.adoc`): scope and method, the walk list, the findings table (`DE-NN`, state, severity, finding, evidence, proposed fix in one sentence, files it would touch), the task paths, the skills' results, the alternatives with their ratings in words (the boards are local; the document names their paths and describes each so that it stands without the image), the operator's decisions with their dates, and **The Agreed Design**: every rule of the decided design written out (layout and its container-query breakpoints, every part and its states, the keyboard, the colours with their ratios, the texts in `en` and `de` as new or changed keys, the phone width) so that a plan can build it without the boards. Add the list of changes it implies to `doc/design/web-app/process-designer.adoc`, `process-designer-texts.adoc`, `components*.adoc` and `workflow-visual-language.adoc`, as a list and not as an edit of them. State plainly what was not looked at and why. Findings are numbered once and never renumbered.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: every finding of Deliverable 2 is in the table with an id; every decision of Deliverable 4 is in the document; the Agreed Design is written out with no reference to a board for a rule; the document validates against the AsciiDoc rules of the repository (evidence order: `none`).
6. **The plans follow: the design goes to the orchestrator, and the pull request**
   - What: group the Agreed Design and the findings into clusters that a plan of at most 6 deliverables can build (by area, not by severity alone; a new component, a changed route or a new dependency is named as the operator's decision and never assumed). For each cluster write ONE message with the orchestrator's inbox verb (`orchestrator inbox write --slug ui-improvements-2 --sender-type plan --sender-id claude-designer-redesign --kind finding --payload-file …`, the payload staged with the `Write` tool first): the cluster's name, the finding ids, what a person sees, the proposed deliverables with their `Done when` (a test that fails first for each), the expected surface (full repo-relative paths, swept against the tree) and the evidence. A finding that belongs to a staged plan's spec is sent as a fold into it (PLAN-8 to PLAN-11 own the findings of PLAN-1's assessment); findings the register of `epic.md` already holds are cross-referenced, never re-filed. Then commit the document and its README row from the session's own worktree (branch from `origin/main`) and open the pull request; it contains no source of the web app and no board, so the build gate is `./mvnw verify -Ppre-commit` for the document rules only. The merge follows `CLAUDE.md` (Git Workflow): outside a `/plan-marshall` or runbook run the operator's word merges. This session stages nothing itself.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-documents:ref-asciidoc
   - Done when: `orchestrator inbox list --slug ui-improvements-2` shows one `valid` live message per cluster and the document maps each finding id and each part of the Agreed Design to its cluster message; the pull request is open, green, and its body names the finding counts, the decisions and the cluster messages (evidence order: `none`).

## Standing Constraints

- **Claude Code only.** This plan is run by a Claude Code session started by the operator in its own worktree (`.plan/local/worktrees/12-designer-redesign-review`, created from `origin/main` upfront, with `.plan/execute-script.py` copied in). It is never emitted as `/plan-marshall` or a runbook lane, and `next` does not select it. The operator starts it and says when it is running.
- **Looking and designing, not building.** No file of `pm-web-app`, `pm-api`, `pm-mock-runtime` or `pm-web-e2e` is changed; a fix, even a one-line one, is a finding. The only repository files written are the document and its README row. The boards, their scripts and the screenshots live under `.plan/temp/` only.
- **Nothing leaves the machine but the pull request.** The boards and the screenshots are never committed, uploaded, published, turned into an artifact or sent to a hosted page (the operator, 2026-12-13); the document describes them in words and names their local paths. `modern-web-guidance` may be used for its `search` and `retrieve` only, with `DISABLE_TELEMETRY=1`, a guide it supplied is named in the document, and a call that would send project content out is not made.
- **The design skills are used, and said so.** `ui-audit`, `theme-readability`, `a11y-enforcer:a11y-check`, `a11y-enforcer:contrast`, `frontend-design:frontend-design` and `dataviz` (for any drawing of the workflow's structure) are loaded where Deliverables 2 and 3 name them; `svelte-core-bestpractices` is loaded before the first `.svelte` file is read for a judgement of how it is built. The document names each skill used and what it supplied. They are Standing Constraints and not `Skills:` lines because the lane that resolves `Skills:` is not used here.
- **The operator decides.** Every design question is put to the operator with a proposal; none is settled by the session. A new component, a new dependency, a new route and anything that changes what the runtime serves are named in the document as the operator's decision.
- **Evidence.** Every finding names the state, the width, the language, the theme and a screenshot file name. A claim of the design is quoted with its file and line. A rating of an alternative names the criterion and the figure behind it.
- **Own processes only.** Stop only the mock and the dev server this session started, by process id; never the process on port `5173`.
- **Language.** The document is English; German strings are quoted as they appear.
- The merge rule and the commit trailer of `CLAUDE.md`: commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer in the pull request body. ZERO Sonar findings is moot (no code), and is stated as `sonar_open_new_issues=n/a`.
- Write-set discipline: the main checkout is never edited; work only in the session's own worktree. Under `.plan/orchestrator/` this session writes only its own inbox messages, through the inbox verb.

## Claim Labels

- OBSERVED: the designer is the route `/designer` (`pm-web-app/src/lib/routes.ts`), the view `pm-web-app/src/lib/views/ProcessDesigner.svelte` (2264 lines) with `BlockPalette.svelte` (312 lines), `WorkflowValidationResults.svelte` (196 lines) and `NodeNarrative.svelte`, its tests beside them and `pm-web-e2e/tests/designer.spec.js` — read at `5d707d53`
- OBSERVED: the design is `doc/design/web-app/process-designer.adoc` (277 lines), `process-designer-texts.adoc` (544), `workflow-visual-language.adoc` (723; icons, families, the unit and phase map) and `README.adoc` (the rail entry, the route table); the mock scenario is `pm-mock-runtime/src/main/resources/scenarios/designer.json` — read at `5d707d53`
- OBSERVED: PLAN-1's assessment holds VA-20 for the designer (the installed units column is about 300 px, "this machine's copy" wraps to three lines, "Remove…" is cut, "Remove…" and "Insert" read as text) and touches it again in VA-28, VA-33, VA-54 and VA-55 (`doc/claude_review/ux/visual-assessment-2026-12.adoc`); PLAN-5 D4 and PLAN-10 D5 list the designer among the views they change
- OBSERVED: the way boards were made and decided is `.plan/temp/1_plans_epics` of the main checkout (`index.html`, `boards.html`, `render.mjs`, `palette.mjs`, `tones.mjs`, `boards/final-board.png`, `archive/round-1` and `round-2`); PLAN-6 records the result
- HYPOTHESIS: the mock's `designer` scenario reaches every state of the walk list; a state it cannot reach is a stated gap, never a reason to guess — confirm in the scenario file and `designer.spec.js` (verify-at-outline)
- HYPOTHESIS: the structure of a workflow unit can be drawn as a graph (nodes, edges, state) from what the runtime serves for a unit today, without a new field — confirm in the designer's structure code and `pm-api` (verify-at-outline); if it cannot, an alternative that needs the field is marked as such and priced as a request to core
- HYPOTHESIS: the browser tools can drive both themes and languages from the app's own controls without a code change — confirm in the first state walked
- Verify-first clause: before Deliverable 6, re-read the register in `epic.md` § Open Defects and the specs PLAN-5, PLAN-8 to PLAN-11 for the designer: a finding they already hold is cross-referenced or sent as a fold, not filed again.

## Expected Surface

- OBSERVED: `doc/claude_review/ux/designer-redesign-2026-12.adoc` (new)
- OBSERVED: `doc/claude_review/ux/README.adoc` [append]

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: none on the surface (it changes no source). It reads the designer as PLAN-5 (D4 lists it among the list-drawing views) and PLAN-10 (D5, the page heads and the key-value layouts) will change it: run it BEFORE they land to see the current state, or after to see their result, and say which in the document's method section; the operator decides the order. It runs in parallel with any emitted plan, because it touches no source and holds its own worktree and ports.
- Adjacent to: PLAN-1's assessment (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, cross-referenced, not re-done) and PLAN-6 (the same way of working: boards, rounds, a decision, a written scheme).

## Hand-Off

Not a command of a lane. The operator opens a Claude Code session in a new worktree and gives it this spec's path:

```text
.plan/orchestrator/ui-improvements-2/plans/PLAN-12-designer-redesign-review.md
```

The orchestrator never emits this plan and never launches it; the row stays `parked` until the operator says it is running, and is transitioned to `shipped` by `analyze` when the pull request is merged and the messages are drained.

## Write-Boundary

The session implementing this spec touches only the files its Expected Surface names. It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` messages — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox
messages. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

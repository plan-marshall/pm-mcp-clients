# PLAN-41: The second full review of the web app, seen in Chrome

epic: ui-improvements-2
workstream: WS-08

> Staged plan spec for `/land-spec`, on the operator's word of 2026-12-25: "plan another full review of the complete current ui regarding quality with all dimensions like consistency,
> completness, correctness, ux, lack of bugs and ambiguity. This is a visual review, no code review. make it full, very thorough quality review of the web ui (in chrome) and CLI. It must be 2
> different plans." This is the first of the two; PLAN-42 is the terminal client. The first web review was PLAN-1 (`doc/claude_review/ux/visual-assessment-2026-12.adoc`, `VA-01` to `VA-56`, at
> `1d1e0295`); more than 200 commits have changed `pm-web-app/src` since. **It produces findings, not code.** Two rules of the lane differ here and are stated in Standing Constraints: where the
> results are written, and which gates apply to a pull request without source. This spec is SELF-SUFFICIENT. Six deliverables, the cap.

## Objective

Look at every screen and every state of the web app as it is now, in Google Chrome, as a person who uses it, and judge its quality in full. Six dimensions, each judged on every screen:

| Dimension | The question asked of each screen |
|---|---|
| Consistency | Does the same thing look, read, sit and behave the same everywhere: in the app, against the design, in both languages and themes? |
| Completeness | Is everything here that the design and the use cases promise, and every state: loading, empty, partial, error, refused, offline, very long, very many? |
| Correctness | Is what the screen says true? Numbers, states, times, names and orders against the served data and against each other; does an act do what its label says? |
| UX | Can a person see what matters first, do the task with few steps, recover from a mistake, and do it by keyboard and on a phone? |
| Lack of bugs | Does anything break: layout, overlap, cut text, dead control, lost focus, lost input, wrong page after Back or reload, console error, stale view? |
| Ambiguity | Can a word, icon, colour, number or control be read in two ways? Is it clear what this is, which state it is in, what can be done, and what will happen then? |

The result is a report in the epic's own directory and a complete, browsable set of screenshots, from which the orchestrator stages the plans that repair what was found.

## Deliverables

1. **The app runs at a pinned commit, and the walk list covers all of it**
   - What: pin the commit (`origin/main` when the worktree is made) and record it. Start the mock and the app on this plan's ports and pair the browser. Then write the walk list, `coverage.md`, from
     four sources, each row naming its source: (a) every route below `pm-web-app/src/routes`; (b) every state of every scenario in `pm-mock-runtime/src/main/resources/scenarios/` (six scenarios, 223
     states when this was staged), each mapped to the row that shows it, or to the reason why it shows nothing of its own; (c) every part that opens over or inside a view: dialogs, menus, the command
     palette, side columns, the object column, tooltips, toasts, notices, the chat, dictation, every tab, every step of the machine's and the project's onboarding, every kind of report, decision, hold and
     refusal; (d) every screen and state that `doc/design/web-app/*.adoc`, `doc/design/shared/*.adoc` and the use cases describe
     (`plan-marshall-documentation`, read at its `origin/main` after a fetch, for example with `git show`; its local checkout may be behind). What (d) promises and the app cannot show is a finding of the dimension completeness, or a
     named limit of the mock: say which.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every route, every scenario state, every overlay part and every described screen has a row, or a named reason for having none; the counts of the four sources are stated and add up against the files they come from (evidence order: `none`).
2. **The full set of screenshots**
   - What: capture every row of the walk list with the installed **Google Chrome** (Playwright from `pm-web-e2e/node_modules` with `channel: 'chrome'`; no new dependency), at 1440, 1024, 768 and 390 px, in `en`
     and `de`, light and dark: 16 pictures a row, full page, and for a view with its own scrolling area also the scrolled parts. Beside the resting state capture, for every kind of control, hover, visible
     focus, pressed, disabled, open, and invalid input, in both themes. Wait for the state the page produces, never for a fixed time. Save to `/Users/oliver/git/pm-mcp-clients/.plan/temp/02_second_ui_review` as
     `{row}__{width}__{language}__{theme}[__{state}].png`, and with them: `manifest.csv` (file, row, route, scenario, state, width, language, theme, commit, size); `index.html`, a local viewer that filters by row, width,
     language and theme, zooms, and puts any two pictures beside each other (the operator could not read tall single pictures); the capture scripts; and per picture the measurements: sideways
     overflow, elements past the edge, clipped text, and the axe rules the first review used. Interactive pictures of Deliverable 4 go to the subfolder `walk/`.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every walk-list row has its 16 pictures or a named reason for each missing one; the manifest and the folder agree in both directions, checked by a script; a sample of 30 pictures was opened and shows the intended state in the intended width, language and theme; `index.html` opens from disk without a server (evidence order: `none`).
3. **Every screen judged in the six dimensions**
   - What: look at the pictures, not at the code. Per row, open at full size at least 1440 light `en`, 390 dark `de` and one middle width; look at all others on contact sheets and open each one that differs or that a
     measurement flags. `coverage.md` states per row what was opened at full size and what only on a sheet. Judge against the design (quoted, with file and line) and against plain reading, and
     say which. For **consistency** also compare across views: the same object (plan, epic, project, decision, report, worker), state, number, time, act, icon, button order, heading, empty text and error text, each
     in a table of its occurrences. For **correctness** compare the figures and states on screen with what the mock serves (`GET /mock/state`, the scenario file) and with every other view that shows the same fact. For
     **ambiguity** answer the four questions of the table above for each screen, and list every word that stands for two things and every thing with two words, in `en` and in `de`. Score each screen in each dimension from 0
     (unusable) to 4 (exemplary) with one line of evidence; no score without one.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-dev-frontend:css
   - Done when: every row has six scores with evidence, and `ok` or its findings by id; the cross-view tables exist for every object, state and act named above; no finding is without a row (evidence order: `none`).
4. **The app used by hand in Chrome**
   - What: with **Claude in Chrome** (skill `claude-in-chrome`; narrow widths through `.claude/skills/ui-audit/scripts/viewport-frame.js`, because the window cannot be made that small), do what a still picture cannot
     show. (a) **Tasks**, start to end, counted in steps, decisions and dead ends: see what waits; see what runs; answer a question; take a decision in parts; clear a hold; read a report and mark it; start a plan and an epic
     from each kind of source; pause, resume and cancel; follow a plan down to a task and its activity; chat with the planning role; dictate; find something; enrol a project; onboard the machine through every step;
     change a value at the machine, the project and the plan; clean up; pair and revoke a device; use the designer. (b) **Keyboard only**, the same tasks as far as they go: order, visible focus, `Escape`, focus after
     closing, every key the help lists. (c) **Change under the eye**: pushed events (`/mock/broadcast`, `/mock/inject`), connection lost and restored (`/mock/stream/drop`, `/mock/stream/restore`), a refused act, a slow answer, two tabs, Back, Forward, reload in the
     middle of a form, a double click on an act, switching language and theme in the middle of a task. (d) **Hard content**: very long names, many rows, none, one, unbroken strings, 200 % zoom, reduced motion. Read the console and the
     failed requests during all of it. For each act compare what the label promises with what the mock received (`GET /mock/acts`).
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: each task has its path with the counts and its result, by mouse, by keyboard and at 390 px; each item of (c) and (d) has a result; every console error and failed request is explained or is a finding; the pictures that prove a finding are in `walk/` (evidence order: `none`).
5. **Nothing old is lost, and every serious finding is true**
   - What: (a) **Reconcile**: every id `VA-01` to `VA-56`, every `DE-01` to `DE-33` that concerns the running app, and the open web items of `epic.md` § Open Defects (read-only) get one verdict from what is on screen now: `fixed`,
     `still open`, `partly`, `came back`, `overtaken by a decision`, each with a picture. A `still open`, `partly` or `came back` is a finding that names the old id. (b) **Second look**: every blocker and major is reproduced a second time by a
     fresh sub-agent that gets the claim, the route and the picture and not the reviewer's reasoning; what it cannot reproduce is dropped or lowered, and the number is stated. (c) **What moved**: list what reached `main` in the
     web app since the pinned commit (PLAN-27, PLAN-39 and others are under way); look again, at the new `main`, at the views those changes touch, and mark the findings they settle.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every old id has one verdict with a picture; every blocker and major carries `reproduced twice`; the changes since the pinned commit are listed with the views looked at again (evidence order: `none`).
6. **The report in the epic's directory, and the pull request**
   - What: write into `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/` (the only place in the tree this plan writes): `README.md` (what was looked at, when, at which commit, how; the
     verdict in ten sentences a person can act on; the scorecard; the counts by severity, dimension and view; what was **not** looked at and why; how to open the screenshots); `findings.md` (id `WR2-001` onward, never renumbered:
     dimension, severity, route and state, width, language and theme, what a person sees, why it is wrong with its basis, picture, the proposed change in a sentence, old id); `coverage.md`; `consistency.md` (the cross-view and word tables);
     `tasks.md` (Deliverable 4); `reconciliation.md`; and `clusters.md`: the findings grouped into proposed plans of at most six deliverables each, by what a person would repair together, every finding in exactly one
     cluster or in the list "not worth a plan" with its reason, and a list **Questions for the operator** with a recommendation each. Severities: `blocker` unusable or unreadable; `major` a person is misled, or cannot do the task; `minor` rough;
     `polish` a detail. Then open the pull request and land it by the lane.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-documentation
   - Done when: the seven files exist, every finding has all its fields and an existing picture, the counts in `README.md` equal a count of `findings.md`, every id is in one cluster or in the list without a plan (all four checked by a script that is kept in the screenshot folder), and the pull request is merged with exactly these files (evidence order: `none`).

## Standing Constraints

- **Looking, not fixing, and no code review.** No file of any module, test, design or specification changes. A finding is never drawn from reading source: source is opened only to start the app, to list routes and scenarios, and to learn how a state is reached. A finding names no file of the code and no code cause.
- **The write-boundary exception.** The operator asked that the results "land in a special directory within you orchestrator directory". So this plan may create files below `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/`, in its own worktree and through its own pull request, and nowhere else in that tree; its inbox message goes through the inbox verb as always. The lane's sentence "Never edit … anything under `.plan/orchestrator/`" yields for this one directory only. Never write into the shared ledger worktree `_orchestrator`.
- **The screenshots stay on this machine.** The folder `/Users/oliver/git/pm-mcp-clients/.plan/temp/02_second_ui_review` lies in the main checkout and is ignored by git; writing there is part of this plan. Nothing in it is committed, uploaded, published or turned into an artifact. If the folder exists with content this run did not write, stop and ask. It is never cleaned up at the end of the run, and it does not lie in the worktree, whose removal would take it along.
- **Gates for a pull request without source.** One `./mvnw verify -Ppre-commit` that rewrites nothing is the local build; no `verify`, e2e, coverage or native build is needed. Label the pull request `skip-bot-review`: it holds only files of the ledger tree, and Deliverable 5(b) is its review, so the gate that waits for a bot does not apply. All checks of the pull request are green. `sonar_open_new_issues` is measured as always.
- **Skills to load before looking.** As the measure of what good is: `frontend-design:frontend-design` (hierarchy, density, rhythm, restraint), `modern-web-guidance` (what the platform offers for dialogs, focus, forms, motion), `svelte-core-bestpractices` (only for how a view should behave when its data changes), `dataviz` (every bar, step line, tree, meter and table of figures), `a11y-enforcer:a11y-check` and `a11y-enforcer:contrast`, and the project skills `theme-readability` (run its suite, `npm run test:theme` in `pm-web-e2e`, and use the result as evidence) and `ui-audit` (only its browser pass and its list of settled questions, never its static code audit). As tools: `claude-in-chrome`. These are standing constraints and not `Skills:` lines because most of them have no bundle the lane resolves. The report says for each skill what it added and what it did not cover.
- **If Claude in Chrome is not connected**, do Deliverables 1 to 3 and then ask the operator to connect it. Never replace the hand walk silently with a script.
- **What is settled is not raised again.** Before a finding becomes a question, read `epic.md` § Decisions, `.plan/archived-orchestrators/ui-improvements/epic.md` (`DQ-`), and `#operator-decisions` of the design. A screen that breaks a settled decision is a finding; a decision one would take otherwise is not. A taste is never a finding: a finding names what a person cannot do, cannot tell, or has to guess.
- **Honest coverage.** What was not seen is written as not seen. No verdict covers a picture that was neither opened nor looked at on a sheet. `Seen` and `concluded` are kept apart.
- **Ports:** mock web `20410`, app `20411` (`AGENTS.md`). Stop only the processes this run started. Never touch `5173` or `7420`.
- **Language:** the report is English and plain; German text is quoted as it stands on screen.
- Commits and the pull request carry no attribution line beyond what `CLAUDE.md` and the session's own instructions ask for.

## Claim Labels

- OBSERVED: the app has 27 pages below `pm-web-app/src/routes`; the mock has six scenarios with 9, 18, 97, 30, 20 and 49 states (`designer`, `fully-onboarded`, `onboarding`, `projects-and-start`, `reports-and-system`, `running-work`) — counted at `86656972`
- OBSERVED: the first review walked 46 rows at three widths and did not walk every onboarding step nor every scenario state; its landing record names gaps this spec closes (rows without a verdict, findings without a picture) — `landings/PLAN-1.md`
- OBSERVED: Google Chrome is installed on the operator's machine, and `@playwright/test` and `@axe-core/playwright` are dependencies of `pm-web-e2e` — read at `86656972`
- OBSERVED: `.plan/temp/1_review/` holds the first review's 610 pictures and its capture scripts (`capture.mjs`, `lists.mjs`), which can be reused and compared with — listed 2026-12-25
- OBSERVED: a pull request of its own that adds files below `.plan/orchestrator/` reaches `main` beside the ledger branch without a conflict (#928, #932) — `git log`
- HYPOTHESIS: the mock can show every state the design describes — confirm in Deliverable 1 (verify-at-outline); a missing one is a stated limit, never a guess
- HYPOTHESIS: dictation can be tried without a real microphone — confirm in Deliverable 4 (verify-at-outline); otherwise name it as not seen

## Expected Surface

- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/README.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/findings.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/coverage.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/consistency.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/tasks.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/reconciliation.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/clusters.md` (new)

## Dependencies and Sequencing

- Depends on: none
- It shares no file with a running plan. PLAN-27 and PLAN-39 change what is looked at while it runs: that is why the commit is pinned and Deliverable 5(c) looks again.
- PLAN-42, the terminal client, follows and compares its words, states and tasks with this report.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-41-second-web-ui-review.md
```

## Write-Boundary

The plan implementing this spec writes the seven files its Expected Surface names, through its own pull request, and the untracked screenshot folder. Under `.plan/orchestrator/` it writes nothing else except its own `inbox/{sender}-{seq}` message through the inbox verb: no ledger file, no spec, no queue row. The orchestrator reads the report at the landing and stages the plans that follow; this plan stages nothing. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

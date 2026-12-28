# PLAN-UI3-1: Two project skills: the audit of both clients, and the design of the web app

epic: ui-improvements-3
workstream: WS-01

> Staged plan spec for `/land-spec`, on the operator's word of 2026-12-26: "The review for the ui / cli: Make it each a skill. For the web version make it be callable in a faster variant: 'full' (like now, with creating screenshots and content in all variants / languages / screens / sizes) and a 'normal' one for running in english only and with a sub-set of variants. BTW: I just saw, we have this already .claude/skills/ui-audit: Did we cover all aspects from this? rework this accordingly to have the variant: web, cli and normal and full. Modularize the skill accordingly."
> And: "Create a skill for the design work of the web-ui as well. … a board based mechanism, using the installed frontend plugin as well, in order to iterate over variants. The skills should be usable in different ways (parameterized) like optimize (as we did just now), add views / features and rethink, saying to drastically re-design the ui. Here it is very important to use all installed plugins as part of the skill. I do not want to replicate."
> And, the same day: "we should add for ui-audit a code variant that focuses on the correct codes, especially svelte for web and picocli for cli … it is an explicit or, saying either visual review or code review, never both at once."
> This spec is SELF-SUFFICIENT. Five deliverables.

## Objective

Three runs have shown how to look at the clients and how to design with the operator: PLAN-41 (web review), PLAN-42 (terminal review) and PLAN-43 (design with boards). Each was a long spec that nobody can call again, and their scripts lie in `.plan/temp`. This plan turns them into two skills:

| Call | What it does |
|---|---|
| `/ui-audit web visual [normal]` | The quick look at the web app: English, a named subset of screens, widths and themes |
| `/ui-audit web visual full` | Everything PLAN-41 did, and forced colours, print and reduced motion |
| `/ui-audit web code [normal\|full]` | The code of the web app, Svelte first; no browser, no picture |
| `/ui-audit cli visual [normal]` | The quick look at the terminal client: English, a named subset |
| `/ui-audit cli visual full` | Everything PLAN-42 did |
| `/ui-audit cli code [normal\|full]` | The code of the terminal client, picocli first; no capture |
| `/ui-design optimize <subject>` | Improve what exists, inside the agreed design |
| `/ui-design add <subject>` | Design a view or a feature that does not exist yet |
| `/ui-design rethink <subject>` | Question the design itself, drastically |

## Deliverables

1. **One table of every aspect, before anything is written**
   - What: list every aspect of (a) today's `.claude/skills/ui-audit/SKILL.md` and its five scripts, (b) PLAN-41, (c) PLAN-42, (d) what the three reports say they did not look at, and for the design skill (e) PLAN-12, PLAN-17 and PLAN-43 with their boards. For each: the skill and mode that covers it, or dropped with its reason. Known before the start: the two reviews left out, on purpose, the code audit in seven areas with its three lenses and `legacy-scan`; the terminal client has never had a code audit of this kind; the web review did not see forced colours, print and the pages for another device; today's skill lacks the six dimensions with scores, the check of figures against the served data, the tasks by hand, by keyboard and on the phone, change under the eye, hard content, the word tables, the reconciliation of old ids, the second look at serious findings, the picture viewer, and the whole terminal client. The table goes into the pull request's body, not into a file of the tree.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-plugin-development:plugin-architecture
   - Done when: every section of the sources has a row; no row is without a place or a reason (evidence order: `none`).
2. **`ui-audit` reworked: web or cli, visual or code, normal or full**
   - What: a short `SKILL.md` (arguments, choice of the parts to load, order of the steps, what never happens) and reference files loaded only when the call needs them: what both clients share (the six dimensions, severities, report form, old ids, second look, settled questions, honest coverage), and one for each of the four pairs: web visual, web code, cli visual, cli code. Arguments: client `web|cli` and kind `visual|code`, both required and without a default, so the skill asks for a missing one; mode `normal` (default) or `full`; and as `key=value`: `epic=` (whose inbox takes the message; default: the one active epic, and with several the skill asks), `baseline=`, `scope=` (views, verbs, files or `changed`). `browser=off` goes: `code` is what it stood for.
     **Visual or code, never both in one run.** A call that names both is refused with the two calls to make instead. A visual run draws no finding from source and names no file of the code; a code run starts no app, takes no picture and claims nothing about how a screen looks. What one kind suspects about the other's field goes into the list "for the other kind", not into the findings. Each kind has its own id series, its own baseline and its own report.
     **Web visual normal:** English; every route in its resting state at 1440 light and 390 dark; the overlays and states of the views changed since the baseline; six dimensions; five named tasks by mouse and one by keyboard. **Web visual full:** the 16 pictures a row, both languages, both themes, all control states, all tasks, and also forced colours, print and reduced motion. **Cli visual normal:** English at 80×24 and 120×40; every verb's help and good call, every view's resting state, what changed since the baseline, five tasks. **Cli visual full:** as PLAN-42.
     **Web code:** today's audit in seven areas, with Svelte as its centre: `svelte-core-bestpractices` (derived state, effects, props, `$state.raw`, keyed lists, cleanup, snippets, attachments), then the platform features rebuilt by hand (`modern-web-guidance`, `legacy-scan`), the tokens and styles, and the rules for text sinks. What is settled stays settled: `svelte/store` remains the state model. **Cli code:** picocli as its centre, against the documentation of the version the build uses (read there, not from memory): commands and their hierarchy, options and positional parameters, repeated groups that should be a mixin or an argument group, required, default and negatable values, converters and candidate values against checks written by hand, `@Spec` and `ParameterException`, the handlers for refusals and exit codes, help and usage texts from the catalogue, completion, scoped values, the factory, and what the native image needs; then JLine (terminal and reader life cycle, signals, resize, restoring the screen) and the full-screen views (one way of drawing, keys in one registry, width of characters), and the Java rules of `CLAUDE.md`. `doc/specification/cli-and-security` and `doc/design/terminal-client` win over general advice. For both: `full` reads every production file of the client and says so in a count; `normal` reads the files changed since the last code report and what calls them, and asks for `full` when there is none.
     Both modes of a kind write the same report form with the same id series, so that a normal run can be the baseline of the next; `normal` says in its first lines what it did not look at. The report and pictures stay under `.plan/temp/ui-audit/<date>-<client>-<kind>-<mode>/`; the inbox message carries the verdict, the counts, the clusters and the report's path, and the orchestrator copies the report into the ledger when it drains the message. The proposed clusters follow the size rule of the epic: as few plans as possible, at most ten a client, each at most 90 changed files in its estimate.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-plugin-development:plugin-architecture, pm-documents:ref-documentation
   - Done when: each of the four pairs loads only its own part and the common one; a call with both kinds, or with none, starts no audit; every row of Deliverable 1 for the audit is found in the skill; `SKILL.md` stays below 200 lines; the hard-coded epic, dates and paths of today's skill are gone (evidence order: `none`).
3. **The tools of the audit, taken from the three runs**
   - What: rewrite the lasting part of the run scripts as few, general, committed ones; do not copy the one-off probes. Web: start, pair, capture by a row list, held states, measurements and axe, manifest, contact sheets, the local viewer, the check of the report. Terminal: capture sets and key walks, drawing a capture on the character grid, comparing picture and raw capture. The row lists are data files with a check that compares them with the routes, scenarios and verbs of the tree and names what has no row, so that a new view cannot be forgotten. Sources, read only: `.plan/temp/02_second_ui_review/scripts`, `.plan/temp/02_second_cli_review/scripts`. What the terminal harness needs beyond `ScreenCaptureIT` goes into that test class, not into a second one that no build compiles. Keep `prepare.sh`, `finish.sh`, `session-file.sh`, `legacy-scan.sh`, `viewport-frame.js` where they still fit, with their rules: own worktree, free ports, stop only own processes. No new dependency: Playwright and axe come from `pm-web-e2e/node_modules`.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-java:junit-core
   - Done when: a capture of ten rows runs in each client from a fresh worktree with the committed scripts alone; the row check fails when a route, a scenario or a verb is taken out of the list (seen red once each); the viewer opens from disk without a server (evidence order: test first for the row check, else `none`).
4. **`ui-design`: one skill, three ways, boards in the middle**
   - What: a short `SKILL.md`, one reference file per way and one for the boards. All three share the way of working: understand (the newest `ui-audit` report, the use cases, the agreed design, the real screens), diverge, draw boards with the app's real styles and real data, criticize, **stop and ask the operator** with a recommendation for each open choice, draw the next round, and only after "decided" write `doc/design/` and propose plans. Rounds are kept.
     **optimize:** the structure and the look stay; input is findings or a question; two or three real alternatives for each open choice, before and after side by side, measured by steps and by what can be read. **add:** begins with the use case, who needs it and when, its place among the existing destinations, its data (what the runtime serves today, what must be asked of its owner), all states and both widths; at least three alternatives, one of which adds no new page. **rethink:** the agreed design is not a limit but a candidate; first a list of what stays in any case (WCAG 2.2 AA, both languages, truth of figures, the acts and use cases, the operator's decisions they confirm at the start), all else is open; at least three directions made by separate sub-agents that do not see each other, different in idea and not in colour, first as one screen each, then the chosen ones through five key screens at both widths and themes; each with what it gains, what it costs, what it breaks, and a way there in plans; nothing of `doc/design/` changes before the choice, and "keep what we have" is always one of the candidates.
     The board kit comes from `.plan/temp/03_design_review/kit` (viewer, one state at a time, text size, two boards side by side, language, theme, notes), made general, with `.plan/temp/1_plans_epics` and `.plan/temp/designer-redesign` as the earlier forms. The kit takes the app's CSS from the tree when it runs; no copy of it is committed. Boards stay on the machine under `.plan/temp/ui-design/<date>-<subject>/`.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-plugin-development:plugin-architecture, pm-dev-frontend:css
   - Done when: each way names its input, its rounds, its questions and its results; an empty board page can be made from the kit in one command and shows a real screen of the app in both themes; the stop before `doc/design/` is changed is in the skill as a rule for all three ways (evidence order: `none`).
5. **Tried, measured, and the old references follow**
   - What: (a) With `skill-creator`, which made both skills (Standing Constraints), write their test calls, run them and improve the skills by the results: at least the four pairs of the audit, a call that names both kinds and one that names none, the three design ways, and three requests that must **not** start either skill. (b) Run for real, each as a run of its own: `web visual normal`, `cli visual normal`, `web code full` and `cli code full` on today's `main` to the end. The two visual reports are not filed; the two code reports are, because no code audit is in the results of the reviews, and the orchestrator plans from them. Then and each design way on one small subject up to its first round of boards; correct what did not work. The two `visual full` calls are run on ten rows each, the two `code normal` calls on a small `scope=`. (c) `/skill-doctor`: run `claude -p "/skill-doctor"` before and after. It reports usage and context cost and neither creates nor checks a skill, so its two outputs show only that the skills are loaded and what their listing costs; put both rows in the landing. (d) `CLAUDE.md`, `AGENTS.md`, `theme-readability` and the design documents name the new calls where they name the old skill (at `1545b9b91` none of the first three does).
   - Persona: plan-marshall:persona-integration-tester
   - Skills: pm-documents:ref-documentation
   - Done when: every test call has its result, and every one that failed was repaired and run again; the four real runs have a complete report with their duration stated; `/skill-doctor` lists both skills; a search of the tree finds no reference to an argument or path that is gone (evidence order: `none`).

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing.
- **Installed skills are called, never copied.** A skill file says when to load which skill and what to take from it, in one or two lines, and repeats none of its content. By purpose: `frontend-design:frontend-design` (direction, critique; in `rethink` its two passes in full, in `optimize` only within the agreed design), `modern-web-guidance` (with `DISABLE_TELEMETRY=1`, search and retrieve only), `svelte-core-bestpractices`, `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-java:java-core` and `pm-dev-java:java-null-safety` (cli code; no installed skill covers picocli or JLine, so their own documentation is the measure), `dataviz` (before the first line of any bar, tree or table of figures), `a11y-enforcer:a11y-check`, `a11y-enforcer:contrast`, `a11y-enforcer:a11y-enforcer`, `mattpocock-skills:prototype` (several variants side by side), `mattpocock-skills:grilling` (the opening questions of `add` and `rethink`), `claude-in-chrome`, the project's `theme-readability`, and `ui-audit` from `ui-design` and not the other way round. At the start each skill checks that what it needs is there; one that is missing is named to the operator and never replaced by its content from memory.
- **`skill-creator` makes both skills** (the operator, 2026-12-26: "yes, use skill-creator"). Load `anthropic-skills:skill-creator` before Deliverable 2 and follow its way for the rework of `ui-audit`, for the new `ui-design`, for the test calls and for the wording of the two descriptions; where its form and this spec differ, this spec counts, and the landing says where. If it is not available in the session, ask; do not go on without it.
- **No new skill, plugin or dependency is installed.** The landing says which gap was felt; the operator decides.
- **The run may be long; it asks only at real choices.** No question of the design trials in Deliverable 5 is put to the operator: they end at the first round and are thrown away.
- **Nothing leaves the machine:** no artifact, no upload; pictures and boards are never committed.
- **The operator gate** of `pm-operator` stays closed: drive it only through the project's capture harness.
- **Read only:** `.plan/temp/02_second_ui_review`, `.plan/temp/02_second_cli_review`, `.plan/temp/03_design_review`, `.plan/temp/1_plans_epics`, `.plan/temp/designer-redesign`, `.plan/temp/terminal-redesign`.
- **At most 90 changed files** in the pull request; the estimate is 40.
- **Ports:** mock web `21010`, app `21011`, for the trials of this run; the skills themselves keep choosing a free block of the audit range. Never touch `5173` or `7420`.
- **Text:** the skills are written for a capable model: outcomes, limits and reasons, not click by click.
- Commits and the pull request carry no attribution line beyond what `CLAUDE.md` and the session's own instructions ask for.

## Claim Labels

- OBSERVED: `ui-audit` has 219 lines and five scripts, is web only, and names the epic `ui-improvements-2` in its text and its inbox call — read 2026-12-26 at `origin/main`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: 219 lines, five scripts, SKILL.md:48,201,211
- OBSERVED: PLAN-41 used of `ui-audit` "its browser pass and its list of settled questions" and left out its audit of the code on purpose; it did not look at printing and forced colours — its `README.md`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: reviews/02-second-ui-review/README.md:84,100
- OBSERVED: `claude -p "/skill-doctor"` prints a table of the skills loaded in the session with source, context cost, uses and last use; it takes no skill as input — run 2026-12-26
- OBSERVED: the board kit of PLAN-43 is 24 files and a picture folder in `kit/`, of which `app.css` (16804 lines) is a copy of the app's styles — counted 2026-12-26
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: counts corrected to 24 files and 16804 lines
- OBSERVED: `ScreenCaptureIT` is at `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`; PLAN-42 used a class of its own, `SecondReviewIT.java` (463 lines), kept outside the tree
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: path holds, count corrected to 463 lines
- OBSERVED: `pm-operator/src/main` imports picocli in 36 files and has 105 `@Command`, 259 `@Option`, 69 `@Parameters`, 103 `@Spec`, 5 `@Mixin` and no `@ArgGroup`; JLine is 4.7.1 — counted 2026-12-26 on `main`
  - verdict: corroborated | checked_at: 1545b9b91 | by: ui-improvements-3/cleanup | rescoped: n/a | evidence: counted again, @Option corrected to 259
- HYPOTHESIS: what `SecondReviewIT` adds fits into `ScreenCaptureIT` without making its present sets slower — confirm in Deliverable 3 (verify-at-outline)
- HYPOTHESIS: the kit can read the app's built CSS at run time — confirm in Deliverable 4 (verify-at-outline)

## Expected Surface

- OBSERVED: `.claude/skills/ui-audit/SKILL.md`
- OBSERVED: `.claude/skills/ui-audit/scripts/prepare.sh`
- OBSERVED: `.claude/skills/ui-audit/scripts/finish.sh`
- OBSERVED: `.claude/skills/ui-audit/scripts/session-file.sh`
- OBSERVED: `.claude/skills/ui-audit/scripts/legacy-scan.sh`
- OBSERVED: `.claude/skills/ui-audit/scripts/viewport-frame.js`
- OBSERVED: `.claude/skills/ui-audit/references/common.md` (new)
- OBSERVED: `.claude/skills/ui-audit/references/web-visual.md` (new)
- OBSERVED: `.claude/skills/ui-audit/references/web-code.md` (new)
- OBSERVED: `.claude/skills/ui-audit/references/cli-visual.md` (new)
- OBSERVED: `.claude/skills/ui-audit/references/cli-code.md` (new)
- OBSERVED: `.claude/skills/ui-design/SKILL.md` (new)
- OBSERVED: `.claude/skills/ui-design/references/optimize.md` (new)
- OBSERVED: `.claude/skills/ui-design/references/add.md` (new)
- OBSERVED: `.claude/skills/ui-design/references/rethink.md` (new)
- OBSERVED: `.claude/skills/ui-design/references/boards.md` (new)
- OBSERVED: `.claude/skills/theme-readability/SKILL.md`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/transcript/ScreenCaptureIT.java`
- OBSERVED: `doc/design/terminal-client/27-tui-testing.adoc`
- OBSERVED: `CLAUDE.md`
- OBSERVED: `AGENTS.md`

## Dependencies and Sequencing

- Depends on: none
- It reads the scripts, boards and reports of PLAN-41, PLAN-42 and PLAN-43 of the epic `ui-improvements-2`. All three have landed (2026-12-27, the last as #995), and so has PLAN-27, which changed `27-tui-testing.adoc` and `ScreenCaptureIT.java` and added `ScreenCaptureKeysIT.java` (#979): keep both classes. Read `ui-improvements-2/landings/PLAN-43.md` too. The scripts `docs/run.py`, `docs/run_paths.py` and `shift.py` in `.plan/temp/03_design_review/scripts` wrote into a worktree that is gone: never run them.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-1-ui-audit-and-ui-design-skills.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

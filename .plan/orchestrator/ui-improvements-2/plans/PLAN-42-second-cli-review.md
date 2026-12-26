# PLAN-42: The second full review of the terminal client

epic: ui-improvements-2
workstream: WS-08

> Staged plan spec for `/land-spec`, on the operator's word of 2026-12-25: "plan another full review of the complete current ui regarding quality with all dimensions like consistency,
> completness, correctness, ux, lack of bugs and ambiguity. This is a visual review, no code review. make it full, very thorough quality review of the web ui (in chrome) and CLI. It must be 2
> different plans." This is the second of the two; PLAN-41 is the web app. The first terminal review was PLAN-17 (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, `TE-01` to `TE-293`, at
> `65b6a045`); it also decided a re-design, and about 150 commits have changed `pm-operator/src/main` since. **It produces findings, not code, and it designs nothing anew.** Two rules of the lane differ here and are stated in
> Standing Constraints: where the results are written, and which gates apply to a pull request without source. This spec is SELF-SUFFICIENT. Six deliverables, the cap.

## Objective

Look at everything `pm-operator` shows and prints as it is now, as a person who works with it in a terminal, and judge its quality in full: the console, the full-screen views, the dialogues, the printed verbs, the help and the refusals. Six dimensions, each judged on every screen:

| Dimension | The question asked of each screen |
|---|---|
| Consistency | Does the same thing look, read and behave the same everywhere: between verbs and views, against the decided design, in both languages, and with the web app where both show it? |
| Completeness | Is everything here that the design and the use cases promise, and every state: waiting, empty, partial, error, refused, runtime lost, very long, very many, very narrow? |
| Correctness | Is what the screen says true? Numbers, states, times, names and orders against the served data and against each other; does a key or verb do what the footer, the help or the prompt says? |
| UX | Does the first screenful answer the person's question; how many keys does a task take; can a mistake be undone; are help and completion there when they are needed? |
| Lack of bugs | Does anything break: a torn or shifted row, a cut without a mark, a leftover after leaving, a dead key, lost input, a wrong exit code, a crash, a frozen view after a resize? |
| Ambiguity | Can a word, glyph, colour, number or key be read in two ways? Is it clear what this is, which state it is in, what can be done, and what will happen then? |

The result is a report in the epic's own directory and a complete, browsable set of screenshots, from which the orchestrator stages the plans that repair what was found.

## Deliverables

1. **The client runs at a pinned commit, and the walk list covers all of it**
   - What: pin the commit (`origin/main` when the worktree is made) and record it; build through Maven only. Write the walk list, `coverage.md`, from five sources, each row naming its source: (a) every verb and sub-verb as the client's own `--help` lists
     them, each with its help text, a good call, a wrong call and, where it has them, `--json`, `--print` and `--no-input`; (b) every view, level, dialogue, menu, overlay, prompt, notice and completion list, every step of the machine's and the
     project's onboarding, every kind of decision, hold, report and refusal; (c) every state of every scenario of the mock (223 states in six scenarios when this was staged), each mapped to the row that shows it, or to the reason why the terminal shows
     nothing of its own; (d) every screen and state of `doc/design/terminal-client/*.adoc`, `doc/design/shared/*.adoc` and the use cases (`plan-marshall-documentation`, read at its `origin/main` after a fetch; its local checkout may be behind); (e) the walk
     states `S01` to `S59` of the first review. What (d) promises and the client cannot show is a finding of the dimension completeness, or a named limit of the mock: say which.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every verb, part, scenario state, described screen and earlier walk state has a row, or a named reason for having none; the counts of the five sources are stated and add up against what they come from (evidence order: `none`).
2. **The full set of screenshots**
   - What: capture every row with the project's own `ScreenCaptureIT` (`doc/design/terminal-client/27-tui-testing.adoc`, _Screen Captures for Review_), with capture sets of this run kept outside the source tree and put on the test class path, as the first review did. Sizes 80×24, 120×40 and
     200×50 in `en` and `de`; and at 80×24 also `NO_COLOR=1`, `LANG=C` and `TERM=dumb`; and 60×20, below the supported width. Capture the state before and after keys, and sequences of screens for whatever moves. **Then draw every capture as a picture**: a PNG on an exact character grid from
     the captured text and cell attributes, in the client's own colours, on a dark and on a light terminal background, rendered with the Playwright copy of `pm-web-e2e/node_modules` (no new dependency; `.plan/temp/terminal-redesign/build-baseline.py` shows how the first
     review drew captures). A picture shows only what was captured and never corrects it. Save to `/Users/oliver/git/pm-mcp-clients/.plan/temp/02_second_cli_review` as `{row}__{columns}x{rows}__{language}__{background}[__{mode}][__{state}].png` with the raw captures in `raw/`, and with
     them `manifest.csv` (file, row, command, keys, scenario, state, size, language, mode, commit), `index.html`, a local viewer that filters, zooms and puts any two pictures beside each other (the operator could not read tall single pictures), and the scripts.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every walk-list row has all its pictures or a named reason for each missing one; the manifest and the folder agree in both directions, checked by a script; 30 pictures were compared cell by cell with their raw capture by a script and agree; `index.html` opens from disk without a server (evidence order: `none`).
3. **Every screen judged in the six dimensions**
   - What: look at the pictures, not at the code. Per row, open at full size at least 80×24 `en` dark, 80×24 `de` light and one wide size; look at all others on contact sheets and open each one that differs. `coverage.md` states per row what was opened at full size and
     what only on a sheet. Judge against the decided design (quoted, with file and line, _The Agreed Design_ of the first review included) and against plain reading, and say which. For **consistency** also compare across screens: the same object, state, number, time, act, key,
     glyph, colour role, heading, footer, empty text and refusal, each in a table of its occurrences; and between the printed and the full-screen form of the same thing. For **correctness** compare the figures and states with what the mock serves (`GET /mock/state`, the scenario
     file) and with every other screen that shows the same fact. For **ambiguity** answer the four questions of the table above for each screen, and list every word that stands for two things and every thing with two words, in `en` and in `de`. Compute the contrast of every colour
     used on both backgrounds, with the palette named. Score each screen in each dimension from 0 (unusable) to 4 (exemplary) with one line of evidence; no score without one.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every row has six scores with evidence, and `ok` or its findings by id; the comparison tables exist for every item named above; every colour has its ratio on both backgrounds; no finding is without a row (evidence order: `none`).
4. **The client used, not only looked at**
   - What: drive it through the project's pseudo-terminal harness. (a) **Tasks**, start to end, counted in keys, decisions, lines read and dead ends, beside the count of the first review and of PLAN-41 for the same task: see what waits; see what runs; answer a question; take a decision in parts; clear a
     hold; read a report and mark it; start a plan and an epic from each kind of source; pause, resume and cancel; follow a plan down to a worker's activity; chat with the planning role; find something; enrol a project; onboard the machine through every step; change a value at the
     machine, the project and the plan; clean up; pair and revoke a device; check the system and restart the runtime. (b) **Keys**: every key at every level: what it does, where it is shown, whether the same key means the same thing; every key the footer or the help names is
     pressed, and every key they do not name but that acts is a finding. (c) **Completion and history**: verbs, options, values and ids, in each context, a mistyped verb included. (d) **Change under the eye**: pushed notices at the prompt, in a dialogue and in a view; the runtime lost and
     back; a resize while a view is open; `Ctrl+C` and `Ctrl+D` in every kind of state; a refused act; a slow answer. (e) **Hard content**: very long names, many rows, none, one, wide characters, pasted text. (f) **As a tool in a script**: exit codes against the documents, output to a pipe, errors on the
     right stream, valid `--json`, `--no-input` that never waits. (g) The native binary, where GraalVM 25 is installed: that it starts, and that a sample of 20 rows looks the same as on the JVM (`TE-01`, the first review's blocker, was here).
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: each task has its path with the counts and its result; the key table is complete for every level; each item of (c) to (g) has a result or the reason it could not be tried; every finding has its capture in the folder (evidence order: `none`).
5. **Nothing old is lost, and every serious finding is true**
   - What: (a) **Reconcile**: every id `TE-01` to `TE-293`, every rule of _The Agreed Design_, and the open terminal items of `epic.md` § Open Defects (read-only) get one verdict from what is on screen now: `fixed` or `built`, `still open`, `partly`, `came back`, `overtaken by a decision`, or `not
     visible` for one that is about code or tests only, each visible one with a picture. A `still open`, `partly` or `came back` is a finding that names the old id. (b) **Second look**: every blocker and major is reproduced a second time by a fresh sub-agent that gets the claim, the
     keys and the picture and not the reviewer's reasoning; what it cannot reproduce is dropped or lowered, and the number is stated. (c) **What moved**: list what reached `main` in the terminal client since the pinned commit; look again, at the new `main`, at the screens those
     changes touch, and mark the findings they settle. (d) **The two clients side by side**: for every object, state, act and task both clients have, the words, the order, the figures and the offered acts, against PLAN-41's `consistency.md` and `tasks.md`; a difference the design does not ask for is a finding.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: every old id and every rule has one verdict; every blocker and major carries `reproduced twice`; the changes since the pinned commit are listed with the screens looked at again; the comparison of the two clients has a row for every shared object, state, act and task (evidence order: `none`).
6. **The report in the epic's directory, and the pull request**
   - What: write into `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/` (the only place in the tree this plan writes): `README.md` (what was looked at, when, at which commit, how; the verdict in ten sentences a person can act on; the scorecard; the counts by severity,
     dimension and area; what was **not** looked at and why; how to open the screenshots); `findings.md` (id `CR2-001` onward, never renumbered: dimension, severity, screen and state, how to reach it, size, language and mode, what a person sees, why it is wrong with its basis, picture, the proposed change
     in a sentence, old id); `coverage.md`; `consistency.md` (the comparison and word tables, the key table and the two clients side by side); `tasks.md` (Deliverable 4); `reconciliation.md`; and `clusters.md`: the findings grouped into proposed plans of at most six deliverables each, by what a person would repair
     together, every finding in exactly one cluster or in the list "not worth a plan" with its reason, those that concern both clients marked with the ids of PLAN-41, and a list **Questions for the operator** with a recommendation each. Severities: `blocker` unusable or unreadable; `major` a
     person is misled, or cannot do the task; `minor` rough; `polish` a detail. Then open the pull request and land it by the lane.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-documentation
   - Done when: the seven files exist, every finding has all its fields and an existing picture, the counts in `README.md` equal a count of `findings.md`, every id is in one cluster or in the list without a plan (all four checked by a script that is kept in the screenshot folder), and the pull request is merged with exactly these files (evidence order: `none`).

## Standing Constraints

- **Looking, not fixing, and no code review.** No file of any module, test, design or specification changes. A finding is never drawn from reading source: source is opened only to build and start the client, to list scenarios, and to learn how a state is reached. A finding names no file of the code and no code cause.
- **The write-boundary exception.** The operator asked that the results "land in a special directory within you orchestrator directory". So this plan may create files below `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/`, in its own worktree and through its own pull request, and nowhere else in that tree; its inbox message goes through the inbox verb as always. The lane's sentence "Never edit … anything under `.plan/orchestrator/`" yields for this one directory only. Never write into the shared ledger worktree `_orchestrator`.
- **The screenshots stay on this machine.** The folder `/Users/oliver/git/pm-mcp-clients/.plan/temp/02_second_cli_review` lies in the main checkout and is ignored by git; writing there is part of this plan. Nothing in it is committed, uploaded, published or turned into an artifact. If the folder exists with content this run did not write, stop and ask. It is never cleaned up at the end of the run, and it does not lie in the worktree, whose removal would take it along.
- **The operator gate stays closed.** The client refuses a coding agent by design. It is driven only through the project's capture and pseudo-terminal harness, which is made for this; never strip the environment by hand, and never drive a terminal application to get past the gate. How a real terminal application draws glyphs and fonts is therefore not seen: the report says so and lists the ten screens the operator could look at themselves.
- **Gates for a pull request without source.** One `./mvnw verify -Ppre-commit` that rewrites nothing is the local build; no further `verify`, e2e or coverage build is needed beyond the capture runs. Label the pull request `skip-bot-review`: it holds only files of the ledger tree, and Deliverable 5(b) is its review, so the gate that waits for a bot does not apply. All checks of the pull request are green. `sonar_open_new_issues` is measured as always.
- **Skills to load before looking.** `frontend-design:frontend-design` (hierarchy, density, rhythm, restraint, each rule carried over to a character grid), `dataviz` (every bar, tree, spark line and table), `a11y-enforcer:contrast` (every colour pair) and `a11y-enforcer:a11y-check` (reading order, colour never the only carrier, what a screen reader gets from a redraw). The project skills `ui-audit` and `theme-readability` are web tools: only the list of settled questions of the first applies. No design skill for terminals is installed; the measure is the design in `doc/design/terminal-client/` and what a person knows from `less`, `git`, `htop`, `k9s` and `lazygit`, named from knowledge. These are standing constraints and not `Skills:` lines because most of them have no bundle the lane resolves. The report says for each skill what it added and what it did not cover.
- **What is settled is not raised again.** Before a finding becomes a question, read `epic.md` § Decisions, `.plan/archived-orchestrators/ui-improvements/epic.md` (`DQ-`), the decisions in the first review, and `#operator-decisions` of the design. A screen that breaks a settled decision is a finding; a decision one would take otherwise is not. A taste is never a finding: a finding names what a person cannot do, cannot tell, or has to guess.
- **Honest coverage.** What was not seen is written as not seen. No verdict covers a picture that was neither opened nor looked at on a sheet. `Seen` and `concluded` are kept apart.
- **Ports:** mock web `20420`, `20421` reserved (`AGENTS.md`); the capture harness takes free ports of its own. Stop only the processes this run started. Never touch `5173` or `7420`.
- **Language:** the report is English and plain; German text is quoted as it stands on screen.
- Commits and the pull request carry no attribution line beyond what `CLAUDE.md` and the session's own instructions ask for.

## Claim Labels

- OBSERVED: the first review registered 95 commands, walked 55 states in ten variants and filed 293 findings; its landing record names gaps this spec closes (walk states missing from its list, no design document per command) — `terminal-assessment-2026-12.adoc`, `landings/PLAN-17.md`
- OBSERVED: `ScreenCaptureIT` writes the screen, the cell attributes (bold, dim, reverse, foreground colour), the raw output and the screen after keys; it takes a named set and an absolute output directory — `doc/design/terminal-client/27-tui-testing.adoc` at `86656972`
- OBSERVED: the captures, boards and scripts of the first review are in `.plan/temp/terminal-review/` and `.plan/temp/terminal-redesign/` — listed 2026-12-25
- OBSERVED: a pull request of its own that adds files below `.plan/orchestrator/` reaches `main` beside the ledger branch without a conflict (#928, #932) — `git log`
- HYPOTHESIS: text and cell attributes are enough to draw a true picture; a background colour or an underline would not be in them — confirm in Deliverable 2 against the raw output (verify-at-outline)
- HYPOTHESIS: a resize can be sent through the harness — confirm in Deliverable 4 (verify-at-outline); otherwise name it as not tried

## Expected Surface

- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/README.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/findings.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/coverage.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/consistency.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/tasks.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/reconciliation.md` (new)
- OBSERVED: `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/clusters.md` (new)

## Dependencies and Sequencing

- Depends on: none
- The operator, 2026-12-25: run it now, beside PLAN-41. It compares the two clients against PLAN-41's report (Deliverables 4 and 5): look for that report on `origin/main` when those deliverables begin and again before the clusters are written. While it is not there, compare against PLAN-41's pictures in `.plan/temp/02_second_ui_review` (read only) and the design, and list what could not be compared, by name, for the orchestrator; never wait for it and never invent an id of it. Review one commit of `main`, taken at the start and named in the report, although PLAN-27 and PLAN-39 change the terminal client meanwhile. It shares no file with any other plan. PLAN-27 changes the terminal client: it is better, but not required, that both its parts have landed first.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-42-second-cli-review.md
```

## Write-Boundary

The plan implementing this spec writes the seven files its Expected Surface names, through its own pull request, and the untracked screenshot folder. Under `.plan/orchestrator/` it writes nothing else except its own `inbox/{sender}-{seq}` message through the inbox verb: no ledger file, no spec, no queue row. The orchestrator reads the report at the landing and stages the plans that follow; this plan stages nothing. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

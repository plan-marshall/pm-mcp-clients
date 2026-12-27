envelope_version=1
sender_type=plan
sender_id=rb-43-design-review-time-complex-runs-first-call
epic=ui-improvements-2
kind=landing
created=2026-12-27T17:36:12Z

```landing-facts
schema=landing-facts/1
plan_id=rb-43-design-review-time-complex-runs-first-call
epic=ui-improvements-2
pr=#995
merge_state=merged
cleanup_owed=false
deliverables_total=7
deliverables_done=7
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=18
review_body_findings_handled=18
sonar_open_new_issues=0
```

## Deliverables

One pull request, #995, merged on 2026-12-27 at 18:03 as 1d9cec723 with 74 files. The evidence for each "Done when" stands in its body.

1. The scenario `typical-run`: 14 states of one epic with a plan of 45 tasks, ten rounds of the landing and 31 h 54 min, written by a generator in `pm-mock-runtime/scripts/typical-run/`. It serves the decided form of `T-1` and `N-1`.
2. Both clients seen with it: 1,132 pictures of the web app, 221 captures of the terminal client, 42 findings.
3. The time: `doc/design/shared/time.adoc`, `shared/time-places.adoc`, `shared/time-texts.adoc`.
4. A large process: `shared/plan-route.adoc`, `shared/plan-route-texts.adoc`; the designer and the drawing of one unit follow.
5. One place for each control and the first call: `web-app/navigation-ways-in.adoc`, `entry.adoc`, the setup of a machine, the rail.
6. The bear: `web-app/brand-mark-mascot-texts.adoc`, 146 places, eight poses (37 places with a bear, 109 without; all 41 uses of `ErrorState` are among them).
7. Boards, answers, documents: the local page `.plan/temp/03_design_review/index.html` (kept, it is not committed), 8 new and 43 changed documents and one drawing.

Keep the folder `.plan/temp/03_design_review`: PLAN-UI3-2 reads `bear-texts.txt` there, and the plans below point to its boards, pictures and scripts. The scripts read the main checkout now, since the worktree is gone; `docs/run.py`, `docs/run_paths.py` and `shift.py` wrote into the worktree, have done their work and must not be run again.

## The operator's answers

To each of the ten choices the answer is the recommended side, in the operator's words of 2026-12-26: "Plan-43: I like it, agreed to all proposals / teh updated design. The plan itself did not ask me" (message `-002`), and in the session: "I agree to the recommended option of all ten choices on the boards, and to the proposed plans A to G. … Don't ask them again; write them into doc/design/ and finish."

1 the words for the parts of the time · 2 the state with its own time first, the whole duration second · 3 an epic: how many plans wait and since when, its own duration, in how much of it a plan waited for you · 4 the report: one bar with its figures, then the longest single waits, the phases one step deeper · 5 the route · 6 no rail on a page that leads nowhere yet · 7 the models' language in the first step of the machine's setup · 8 _Design a unit_ leaves the Settings · 9 eight poses, on whole pages only · 10 the rail fades out below its last destination, with the bear, and the control that folds it stands in its head.

The tenth came from the operator's own message during the run: "One more aspect: With thre removal of the preferences the rail must not be that long. Consider some design adjustement here, eventually a fade out".

Changed after the operator looked (13:36), and to be known:

- **What a round is.** A round is one attempt to land: from the start of a run of the landing, or from the end of a repair made in the branch, to the start of the next attempt. The corrected test data brought it: a repair of an analysis finding is made in the branch and does not go back to `execute`, so ten rounds lie in seven runs of `finalize`.
- **Rows of lists show less.** The decided short form carries the first open wait and since when the state holds. So the expected time, the round and what runs beside stand on the plan's own page only.
- **A paused or a held plan also lists the checks that are still open.** The drawings of 13:36 showed the pause or the hold alone in the process and its details. The test data had served four open checks beside it all along, and the design says elsewhere that each wait has its own line; CodeRabbit found the contradiction. The pause or the hold stands first, CI, the analysis and the reviewers follow, each with its time (be52da410; the pictures of the boards `head`, `process` and `printed` are new, those of 13:36 are kept in `boards-agreed-2026-12-26`).
- **Three small things in the report.** Its printed head names the plan by its title, no longer by its id. An answer says `you, the console` or `you, the web app (laptop)`, no longer `you, cli`. Of the calls the plan made on its own, shortcuts stand first, as the runtime gives them (0e4389200; the pictures of the board `report` are new).

## Hypotheses

- 1, "a scenario of this size needs no change of the mock's Java code beyond its registration": refuted. The completion report and the epic are answered from decoded records of `pm-api`, which have no member `time` (`MockRuntimeEngine.handleGetPlanCompletion`, `handleGetEpicResource`). The mock now serves the scenario's `time` beside them.
- 2, "the clients ignore the unknown member `time`": holds for both.
- Corrected figures of the spec: `ErrorState` is used 41 times, not 42; the archived run counts nine Sonar firings, not eight; 29 tasks came from the rounds, not 30, and one from a red build.

## What the engine and the contract answered while the plan ran

- `PLAN-CL-111` (message `-001`): each instant counts once, in a fixed order; unrecorded time is unmeasured. The boards show the ordinary case, a report whose largest unnamed part is not measured. One difference between the sources is left: the message says `runtime` is only what a row records (`git`, `server_retry`), the plan says it is the rest that is left when every wait has its record. The design and the data follow the plan's text.
- `T-1` and `N-1` (documentation #294, clients #992, message `-003`): `unmeasured` beside `split[]`, three decimals, `queued_seconds`, the short form of a row, the epic's `plans[]`, the `title` of a decision. Data, tests, mock, documents, boards and the plans F and G follow; F and G no longer wait.
- The event `plan.wait_changed` is not in the test data: the mock refuses an event whose name `pm-api` does not know. It belongs to plan F, or to PLAN-40 if that still runs.
- `PLAN-CL-85`, part 1 (core #1273): the report of an ended plan now has a balance per fix (class, number, commit, findings cleared and introduced, size). It answers a part of gap 5 below, not its cause, way or instants.
- Seen in the engine's code, for the core epic: a pruned `STEP` has no node, although the contract has `not_in_plan` with its reason; the votes of a quorum are written as `model_job`; the cap of a re-offer is not stored with the plan, so the design's `attempt 2 of 3` cannot be served today; the tombstone of a cleaned plan keeps its outcome and its end, the contract's answer names only the date of the deletion.
- The timeline: the contract says "as one list in the order it happened", the engine sorts by the instant a thing began (`PlanTimeline.numbered`, `anchorAt`) while `at` of an ended job is the instant it ended, so the shown instants can go back. CodeRabbit read it as an error of the test data. No client, not `pm-api` and not the daemon serves or reads the timeline yet, so it can still be settled either way.
- Questions to the core epic: builds inside a composite job have no row of their own today (10,140 of the 12,840 build seconds of the archived run), does `build` count them? How does the writer close a check that ended while the plan was paused? Which open wait is "the first" when several are open (gap 12; the test data serve the one whose part counts the present second)?

## Proposed plans, input to `ui-improvements-3`

Agreed by the operator, nothing staged. Each has at most six deliverables; the finding ids (`DR-…`) are those of `.plan/temp/03_design_review/findings.md`.

### A. One place for each control, and the first call

Web app, one sentence in the terminal. Can start. Three sentences of the specification still say that the machine's language of the interface also holds for the web app; they change with it, because a browser keeps its own language.

1. The rail ends as decided: as long as its destinations, in view while the page scrolls, with the control that folds it in its head. A page that leads nowhere yet has no rail; the name stands in the top bar. (DR-40)
2. A browser that was never asked is asked once, right after pairing: theme and language. System and the browser's own language are chosen; where there is no text for that language, English is chosen and the page says so.
3. The first step of the machine's setup asks for the language of the models, the same as plan-marshall by default. A second browser is shown it and not asked.
4. In the Settings, “This browser” and “Languages” each say what the other is for. At the end of the setup the way to the machine's settings is a link.
5. The ways to a page follow the rule of the design: the button in the head of the Settings and “Design a unit” go, and five links lead where their words say. (DR-42)
6. The terminal's first step keeps both languages and says that the web app asks each browser itself.

### C. A plan in the web app: its state and its process

Web app. Can start.

1. Every step can be selected, has an address, and is reached by “Jump to now”. The slash in the engine's step ids is read correctly. (DR-01, DR-30)
2. The process opens where the plan is, an ended one at its end. What is done is folded and says its state, runs, time and tasks. All steps are one button away. (DR-19, DR-21, DR-31)
3. The head stays, the process and the details each scroll on their own; on the phone the details open in place. Head and row say whose time they show, and no longer join the state with the whole duration. (DR-20, DR-03, DR-08)
4. The words of a step: no prefix, the icon of its phase, “not reached” and “not needed” instead of “planned”, left-out parts by their reason, one count of tasks. (DR-25, DR-26, DR-28, DR-29)
5. What a step waits for is shown with the step, each thing on a line of its own. Another plan is named. (DR-05)
6. A unit of more than twelve steps is a list, in a plan and in the rail of the process designer; its steps stand in the order of the template.

### D. A plan in the terminal: its state and its process

Terminal. Can start.

1. The head of a plan stays above its route and says that it is held, paused or waiting, and since when where that is served. (DR-09, DR-12)
2. The route folds what is done, has one row for each phase, leads to all steps, and opens an ended plan at its end. (DR-22, DR-31)
3. Several waits stand on a line each. An age is never cut; the title gives way. (DR-07, DR-10)
4. The same words as in the web app, from the same catalogue entries. (DR-25, DR-26)
5. `plan --print` writes the folded route, `--all` every step, and neither writes a wire word. (DR-32)
6. The time of a report has its dates and stands once. Each decision and each own call starts a line of its own and wraps between words. The printed report also has the line of the change. (DR-15, DR-38)

### B. The marshal bear in eight poses

Web app. Waits for the pictures, which PLAN-UI3-2 of the same epic makes and checks; and the page for what does not exist, which the second UI review proposes (its plan 3).

1. The pictures of the eight poses are put into use, whole figure and bust; the ones of today go. If the animal has changed, the words of the app follow its name.
2. One place of the app chooses the pose by the error's code.
3. The 37 places of the table show their pose; the other 109 stay without.
4. The page of components and the pictures of the test suite show all eight.

### E. Rounds and their causes

Both clients. Waits for three answers of the engine: each repair of the landing with its cause and its way, the origin of a task, and where the outcomes of a step lead.

1. The new members are read in the shared contract and served by the mock.
2. The web app shows the rounds with cause, time and tasks; a past round opens. (DR-23)
3. The terminal shows the same. (DR-23)
4. Tasks are listed by title, grouped by where they came from, also in the report. (DR-27)
5. Beside the number of a run stands the time of that run, never the sum of all. (DR-24)
6. The diagram draws the ways of a unit, and the list folds what only another outcome leads to, in the process designer and in a plan.

### F. The time of a running plan

Both clients. Can start. It is built against the mock, which serves the decided form. The engine's side is still to be built (PLAN-CL-111 of pm-mcp-core); until then a real plan shows a part that is “not measured”.

1. The time is read in the shared contract, with the short form of a row and the event that a wait began or ended. Words, order and signs of its parts, “not measured” among them, stand in one place for both clients.
2. Web app: running work, what waits, the project's page and the notices. A paused plan with a question open says both. (DR-02, DR-04, DR-06, DR-08, DR-41)
3. Web app: the head of a plan and the step it stands in: each open wait with the time it may take and its last change; the parts of the time one step deeper. (DR-03, DR-04, DR-13)
4. The epic in both clients: what waits for you, its own duration, in how much of it a plan waited for you, a time in each plan's row; “at least” once a plan was deleted. (DR-17)
5. Terminal: overview, `needs`, `status`, the console and the header. (DR-04, DR-06, DR-08, DR-11)
6. Terminal: the same for the head of a plan and its route, the key `w`, `plan --time`, and `plan --time --json`, which prints the plan's time as it is served. (DR-06, DR-13, DR-18)

### G. Why it took so long

Both clients. Can start. It is built against the mock, as the plan before. Until the runtime records the waits for CI, reviewers, the merge queue and other plans, they stand as “not measured” in a real report.

1. Web app: the section “Time” of the report, instead of “paused by you”. (DR-14)
2. Web app: the ended plan and the list of ended work.
3. Terminal: the report and ended work. (DR-15)
4. Web app: the timeline, opened at a moment from the longest waits, with a line for each day and short steps folded. (DR-16)
5. Terminal: the same timeline. (DR-16)
6. The parts of each phase, one step deeper, in both clients.

**Findings that need no plan of their own:** none is "not worth a plan". Six are filed by PLAN-41 already and are named by its ids: DR-33 = WR2-121, DR-34 = WR2-071, DR-35 = WR2-083, DR-36 = WR2-075, DR-37 = WR2-003, DR-39 = WR2-039. Seen as well and filed there: the head link of an ended plan (WR2-085), an epic without plans that says "Nothing matches the filter" (WR2-095), Search on the page of an ended pairing (WR2-296), the red panel of a failed load of System (WR2-373); by PLAN-42: the first line of `status` cut at 80 columns (CR2-335) and the unit that changes inside the token split (CR2-387).

**Proposals of PLAN-41 this design replaces:** whoever builds one must not build the other.

- WR2-040, Theme and language after the message, on the phone: Both leave these pages.
- WR2-049, Icons for the themes in the collapsed rail: The rail has no theme.
- WR2-067, Both times in a row, in the words of today's design: The state's own time first, the whole duration second.
- WR2-228, “paused 10 min by you” in the report: The section “Time” with all parts.
- WR2-090, The waiting part selected first: Contained: the process opens where the plan is.

**Findings of PLAN-42 (#994, plans 2, 3 and 4 of its `clusters.md`) that this design answers.** The plans D, F and G meet them; the epic must cut the two sets into one:

- CR2-007, a held plan: its head is a sentence with the cause below it (`Held, waits for you  33 min`), not `held · holds: <kind> since <time>`.
- CR2-063, CR2-070, CR2-302, the row of what waits: the question leads and gives way at its end, the time is never cut. An age keeps two units after ten days as well.
- CR2-046, `status`: the state of each plan with its time.
- CR2-050, CR2-079, CR2-090, the printed plan: the route takes the place of the tree in the view and in print; `--all` prints every step. No wire word in either.
- CR2-009, an ended plan: outcome and time lead its head, `c` opens its report.
- CR2-056, CR2-149, CR2-150, the epic: how many plans wait for you and since when, its own duration, a time in each row.
- CR2-337: `Paused by you  31 min`. CR2-386: the Tokens line has no time, the dates stand in the line `Ran`.
- CR2-112, when the earlier runs of a step began and ended: stays as designed, in the details of a step.
- CR2-298, printed lines torn at the edge: the rule is wider than the sixth deliverable of plan D; build it once, for all printed output.
- CR2-387: the rule is the same here; the drawings in `25-system.adoc` that broke it are corrected.
- **Left open:** CR2-101, the plain signs of running (`|`) and paused (`||`). The two pages it names now say the same, but the sign is still a part of the other. And the German words: the documents say "gemergt" and "angehalten" (the word of `state.plan.paused`); if CR2-091, CR2-160 or CR2-277 settle other words, `shared/time.adoc` and `shared/time-texts.adoc` follow.

## What the contract lacks

Sixteen points, with what a client shows until they are served, in `doc/design/shared/time-places.adoc#served`:

1. **Six waits have no record**: CI, reviewers, the merge queue, the turn to merge, a plan that must end first, the limit of a provider. The engine counts them once the runtime writes them down. A hold that is not about changed files leaves none either.
2. **The cause of a hold**: What a hold in What waits is about: the files that were changed, the step that did not move. A decision has its `title`.
3. **The part of an open hold**: Which `group` and `reason` `now.waits[]` has for a hold that is not about changed files.
4. **The name of what is awaited**: A wait has a `subject` with its kind and its address. The kinds are listed nowhere, and a reviewer has no name.
5. **The rounds**: Every repair of the landing: what was found, with the names of the checks, the number of comments or findings; whether it was repaired in the branch or went back to execute; which repair of its kind it was and how many the plan may take; when it began and ended; its parts; its phases and their steps; its tasks. The report of an ended plan has a balance of its fixes: the kind and the number of each, its commit, the findings it cleared and introduced, its size. The cause, the way, the instants and the tasks are not in it, and a running plan serves none of it.
6. **A task's origin**: Its title, its deliverable, and whether it came from the plan or from which round.
7. **The ways out of a step**: Which outcome of a step leads to which step, and which of them goes on when nothing is found.
8. **The time of a step over all its runs**: Served are how often it ran and when it was first and last entered and left. That gives the time of its last run and not the sum.
9. **The longest single waits**: Reason, start, end, what it waited for, the node. A wait the night cut in two is one wait, without the sleep.
10. **Ended work**: `total_seconds` of an ended item.
11. **The row of a plan in its epic**: Whether it has `state_entered_at` and `wait`, as the row in the answer of the project has.
12. **The event of a wait**: `plan.wait_changed`, which carries the short form of a row when a wait opens or closes. It is specified, and nobody sends it yet.
13. **Which open wait is the first**: A row names one open wait. Where several are open, it has to be the one whose part counts now, and not the one that began first: a question and not the build that still runs beside it.
14. **Where an expected time comes from**: Learned from earlier runs, the budget, or a built-in value.
15. **The first page of the timeline**: Which end of the timeline it holds, whether a wait that is still open has an entry, and a number of an entry that a browser can read: 63 bits are too many for it.
16. **The votes of several models**: Whether the time in which models vote on a question counts as their work or as waiting for you: the specification says the one, the code of the engine the other.

## Decisions taken without asking

- The marker of a row says what its state does not say: a plan that waits for you carries no second mark for it.
- In a list the title gives way, never the state or its time; a sentence is never broken off. In the narrow list column of the app the time takes a second line.
- A row says "waits for a build": the short form does not say whether the build runs or waits for its slot; the plan's own page does.
- The question of a decision leads its row in What waits, the plan stands in the second line. This turns one sentence round that #992 had set in `shared/needs-and-find.adoc`: there the title stood in the second line.
- A page of the app that could not be loaded while the machine is out of reach shows the bear as `searching`; an address that is not one of the app's has a page of its own, with `questioning` (`web-app/entry.adoc#unknown-address`; WR2-034 proposes the same page).
- On load the web app selects the question or the hold, else the phase whose task runs, else the running step; _Jump to now_ shows the same and opens no task; an ended plan has no jump.
- In a narrow column the details of a row open below it, inside the row.
- Main line of a unit: the steps a run goes when nothing is found; a side step is what only another outcome leads to. A diagram up to twelve steps, a list above.
- Left-out steps are shown with their reason; a side step no run entered is "not reached", never "planned".
- `planned` and `not_taken` read "not reached" and "not needed".
- `typical-run` is a primary scenario, as the others are, so `StandardScenariosTest` lists seven names instead of six; every other scenario test is unchanged.
- Test data: the epic starts nothing on its own; the timeline holds its newest 60 entries and says that it has one page, because the mock answers with the same entries for every page; one neighbour plan runs between whole seconds, so that figures have decimals; a row serves its start as `created_at` and as `running_since`, the name the web app reads today; the generator is Python, beside the mock.
- The step list of the engine is kept with its transitions, not with names alone, because names alone let a wrong order pass.
- An ended plan opens at the last row of its route with every round folded: its last round, or the line that says how it ended where it had none. `round=` in an address opens that round ahead of the default order, and the Process tab brings the remembered `node=` and `round=` back.
- What a plan waits for is a list: the wait that speaks for the plan stands first, every other open one follows on a line of its own. A build or a pause beside a question or a hold stands in the head instead.
- A browser keeps its own language, asked at its first call, and it goes before the machine's there; `language.interface` is the terminal client's and the runtime's own texts'. A later run of the language step proposes what the machine has recorded.
- A browser that left the first call before _Save_ gets it again before whatever address it opens. The page's own two links, _Rename_ and the one to the languages of the settings, keep both choices as _Save_ does and then open their page. _Rename_ after the pairing stands only on a machine that is set up, because the settings open only then.
- The printed report has the project, the epic, the plan's id and the line of the change, and below each decision its answer with who gave it.
- The report of a closed decision: one of a plan or an epic opens that plan or epic, whose history holds it. One of a project, a start or the machine opens the decision itself in the web app, pinned above the open ones, labelled _resolved_, to read and not to answer; with its question and its answer if the runtime still serves them, else with its id alone. The terminal client has no view of a closed decision and refuses it, the report stays unread. #996 had written "to the decisions" into `shared/reports.adoc` and had sent one of a project to its project, where nothing shows it. Plan A builds it.
- A wait for another plan that is over reads `waited for “…”`, because that plan can also have ended without a merge. The limit of a provider has its words as a state and as a wait; before, only the unrecorded one had them.
- The button of the language step says `Use Deutsch in the terminal, English for models`: "here" would have meant the browser.
- The addresses of decisions: #998 moved them below their scope while this plan waited for its answer. The scenario follows (`/api/v1/plans/<plan>/decisions/<id>`); its own check that every address is answered had found the old ones.
- One red run for data and mock together: the data alone cannot make the epic's time green, so its failing tests show the mock's part.

- **Reviews.** CodeRabbit reviewed four times: at `0a812fe1c` (asked for while the pull request was a draft) 19 threads and 10 findings in the review's body, at `f00f34870` 4 and 6, at `49dc56c0b` 2 and none, at `0f301d446` 1 and 2; the last three started on their own. All are answered, no thread is open. `review-gate` counts the same 18 findings in the bodies as I do. `typical-run.json` was too large for CodeRabbit to read whole, as its third review says. Sourcery refused the size (more than 2,500 changed lines). **No outside reviewer saw the last three commits:** 0e4389200 (the answers to the fourth review), which a fresh agent read; 958d4e86d, which follows that agent's findings; and 379655294, the indentation of three lines. CodeRabbit was asked once more at 17:33 and refused, its hourly limit was used up.
- **What the last review found in the test data.** Its two smallest findings led to two real faults: answers given in the terminal carried a device, which the runtime records for the web app only, and a design call stood before the shortcut. A check of its own now holds both for every state; it was red first (4 of 240 tests). It found the same fault in the report of a neighbouring plan. A second reading of the correction by a fresh agent found a third one: why tasks have no tokens stood there as a sentence, not as the word of the wire (`not_reported_by_harness`), so the web app showed English text in German. The check now knows the words the engine knows, for the reason, the kinds of the own calls and the ways to decide; a planted fault proves each.

## Questions to the contract and the engine that came up last

- Does `GET` of a decision below its scope answer for a decision that is closed? The contract does not say it; the mock answers 404. The report of a decision of a project, a start or the machine needs it (plan A): a start and the machine have no decision log, and no design shows a project's.
- The address of a decision in the web app (`<scope id>/<question id>`, #998) does not say the kind of its scope, so a plan and an epic of one id share it and it opens neither. CodeRabbit named it in the review of this pull request; the sentence is on `main` since #998 and was not changed here.

- The runtime names no detail for five kinds of report (`ReportKind`: `plan.hold_released`, `project.onboarded`, `project.released`, `source.flagged`, `decision.closed_elsewhere`), so a client can offer _Mark read_ alone for them (`shared/reports.adoc`). Is that meant to stay?

## What the specification has to follow

Three sentences still say that the machine's interface language governs the web app too; plan A changes them: `module-structure.adoc:713` and `requirements/01-architecture.adoc:183` in the documentation, `cli-and-security/03-web-app.adoc:17` here.

## Questions asked

- 2026-12-26, about 16:30: whether I may write the drawings of the web app's process into my local files and take pictures of them, after a call was refused. Answer: "Yes, draw it (Recommended)".
- 2026-12-27: whether I may add `typical-run` to the test helper `scenarioMockFetch.ts` of `pm-web-app`, which the spec leaves unchanged. A test there wants every scenario of the mock in that list, so neither the local gate nor the checks could turn green without it. Answer: "Yes, add the three lines (Recommended)". It is the one change outside the surface of the spec (8043c1b01); the app that ships does not change.
- The ten choices of Deliverable 7 were put on the page and answered without a question.
- 2026-12-27, about 16:15: whether #995 may merge without the four voice tests of the browser suite, because the Mac's sound service was stuck. Answer: "I fix the sound first". The merge waited for it.

## Residue

**The runs on `main`.** Of the five runs of the merge commit four are green. Its `Maven Build` (52142009263) failed in Java 25 with the two unstable tests of `AnswerLosesNothingTest`, so its snapshot was not deployed. The merge queue's build of the same content was green, and #1008, on `main` since 18:21, removes the cause. It was not started again, because an older snapshot could then replace a newer one. The snapshot that holds this plan was deployed at 18:36 by the green build of the next commit, b167f28e3 (run 52143753916). Nothing is left to do.

**What the runbook missed or got wrong,** each point with what it cost:

- A spec that forbids changing a module has to be checked against the tests of that module which watch others. A new scenario of the mock needs three lines in a test helper of `pm-web-app`, and a test there reads a design document word for word. Found late, it cost a red pull request, a question and a night of waiting. Remedy: run the tests of the whole tree once as soon as the first deliverable stands.
- A question written as text stayed unanswered from 01:16 to 09:45; the same question in the dialog was answered. Meanwhile `main` moved and every gate had to be passed again.
- `main` moved five more times on 2026-12-27 between two gates, each time a full round of about an hour: once for two lines of `.plan/marshal.json`, once for the runbook itself. The rule for moves of the ledger alone (gate 6) could cover `.plan/` and `.claude/` as a whole.
- The browser suite depends on the sound service of the machine. A check of a few seconds before its 14 minutes would have saved one run; the merge then waited an hour and a quarter for the repair.
- For a plan of documents, one fresh agent that compares each document with its sources (contract, engine, texts, test data) found 25 points after four outside reviews, and more in the commit that corrected them. It belongs before the first push, beside the review of the diff in gate 2.
- A test of 23 seconds waited half an hour in the build queue behind heavy builds. A lane of its own for runs with `-Dtest` would help.

- Refused calls, eight in all; none deleted anything. (1) The drawings of the web app, allowed later by the operator's answer. (2 to 5) A shell helper named `at`, and three commands the safety check could not read; written again in plain syntax. (6) A read-only loop with a zsh-only expansion; written again. (7) A needless `rm -rf` of a scratch folder that did not exist; left out. (8) A look at the machine's load that contained `sysctl`; left out.
- **For the plans C and F, before their first web test:** the test helper `scenarioMockFetch.ts` of `pm-web-app` serves the routes of a scenario's top level only, not those a state has of its own. `typical-run` has 278 of these in its 14 states, `running-work` has 40 in 26 of 49. So `scenarioFetch('typical-run')` answers 404 for a plan's process until the helper looks at the state's own routes first. CodeRabbit rated it major; the operator had allowed the three lines that register the scenario and nothing more, and the reviewer accepted that it goes to the plans.
- **For the plans A and D, seen in the code of both clients:** the report of a closed decision. `viewOfDetail` of the web app (`reportDetail.ts`) knows `/projects/<id>/decisions/<question>`, an address the contract does not have; the contract's runs through `/projects/<id>/workspace/`, so the report of a project's decision offers no detail, nor does one of the machine; one of a start opens the list. `reports open` of the terminal client refuses the report of a plan's and an epic's decision too (`ReportsCommand.detailArgs` reads paths of four and five parts only), although the design has sent it to the plan or the epic since #996.
- **For plan G, the report.** A fresh agent compared its three documents with the contract, the engine, the texts and the test data and found 25 points; what this pull request had written or touched is corrected in it (0e4389200). These stood on `main` before and are left:
  - The contract serves waivers, accepted failures of the baseline, follow-up plans and a balance of the fixes; the report shows none of them, and a waiver is sent to _Re-planning_.
  - No way leads from a plan's report to its epic's record of the landing.
  - The change map: the contract says `complete`, the text key `ok`; no rule for a map too large for the page.
  - `not done` and `dropped` of a deliverable have no text; the texts know not started, deferred, removed and failed.
  - How an answer was taken (chosen, interpreted from the operator's words, an option of their own) has neither a text nor a member of the contract.
  - The examples of the lists of reports (`24-reports.adoc`, `reports.adoc`) are wider than 80 columns and differ from the catalogue in words, order and counts; so does the example of `--tokens` in its labels and widths.
  - The time of a re-planning has no day, although a plan can run for several.
- **For plan G, seen in the code:** both clients print the word of the wire (`you, cli`; `PlanCommandTest:632`, `CompletionReportView.test.ts:176`). `reports open` marks a report without a detail as read (`ReportsCommand.openDetail`), while the design and the full-screen view leave it unread. The terminal client prints why tasks have no tokens as the word of the wire (`PlanCommand:1640`), the web app translates it. The older scenario `reports-and-system` has `cli` answers with a device, own calls of the kind `dependency`, which the engine does not know, and sentences where the wire has a word for that reason.
- **A defect of the terminal client, not of this plan:** the title of the window can land inside a control sequence of the prompt, and the operator then sees `h=pm !18 >`. `PmConsole.updateWindowTitle` (line 2091) is called from the refresh threads (lines 615 and 1623) and writes with `TerminalTitle.set`, without a lock shared with the line reader. It turned the required check `integration-tests` red once (`TuiCapabilityIT.langCRendersAsciiRunningWorkAndSystem`, 1 of 206, run 52101474655); started again once.
- **Unstable tests of `pm-operator` cost this pull request and others whole rounds of the checks.** Another session fixes them with the operator's word: #1006 (the terminal tests) and #1008, both on `main` since 18:21. #1008 removes the cause of the first entry below: a client that connects while the test server `FakeRuntimeServer` closes could be lost and then waited forever. Seen on 2026-12-27, one or two of 5,306 each time, none in a file of this pull request:
  - `AnswerLosesNothingTest.stoppedRuntimeStaysStopped` and `.eventsNotAnswered` (this pull request, run 52108668345, first try, Java 25; the same two again in the local gate at 0e4389200, 15:32 to 15:47, while GitHub was green at that commit, and in the build of the merge commit on `main`): the log shows the continuation prompt `> ` after `9` and Enter, and `is not offered here` never comes; the second test looks for a thread by its name in the whole JVM and most likely fails because the first one left it. The other session did not see the two tests fail themselves, but the race in the test server: 15 lost clients in 300 rounds before its fix, none in 4,000 after.
  - `PlanViewFullScreenTest.shouldOpenPlanDirectly` (the same run, second try): it reads the screen as soon as the tree is drawn and then expects the keys of the footer, which is drawn last.
  - `OverviewFullScreenAppTest.movesTheHighlightToTheNearestEntry` (push to `main` at f75cb215f, run 52099066365).
  - `ActionsFullScreenTest.shouldReturnTheInterruptStatusFromThePlanViewVerb` ("Terminal has been closed", merge queue of #1003, run 52100237089).
  - `ConsoleNoticeIT.decisionOpenedNotice` (branch of PLAN-39, run 52049001759) and `TuiCapabilityIT.langCRendersAsciiRunningWorkAndSystem` (above).
- **The sound service of the operator's Mac was stuck on 2026-12-27 from about 15:30 to 17:30**, and four tests of the browser suite need it (`voice.spec.js:183, 220, 247, 282`: a simulated microphone never opens). Found by the session of PLAN-UI3-2, confirmed here in an empty page of the same browser. The first run of the suite at the final commit failed in these four alone (357 passed). The operator repaired the sound, and the second run at the same commit was green (361 passed, 75 skipped, 0 failed).
- One web test has a limit of 20 s and ran past it in the local gate, `dev/components/+page.test.ts` ("draws the three link looks …, in de"), at a machine load of 127 with builds of three sessions; green in the runs before and after.
- A comment in `pm-api` (`StateWordsCompletenessTest.java:45`) speaks of "the six primary mock scenarios"; there are seven now. The plan may not change `pm-api`, and the test itself does not count them.
- The app still has seven steps in the setup of a machine, the design has eight since #981; the drawings show the app's seven.
- For PLAN-UI3-2 (the pictures of the bear): the part WHERE IT IS SHOWN of `searching` and `confused` in `bear-texts.txt` changed on 2026-12-27, after the operator's look; the parts that describe the poses did not. `searching` is needed as a bust too.
- The mock serves the setup of a project at `/setup`, the web app reads `/onboarding`, so no way of the mock leads to the last page of that setup (beside WR2-030).
- Two design documents of more than 500 lines grew: `terminal-client/19-actions.adoc` (536 to 546) and `web-app/components.adoc` (582 to 590). The four others of the changed ones that were over the limit before did not.
- German words that differ in the message packs of `main`: a staged plan is "vorgesehen" in the overview and "vorgemerkt" in the chat and the review; "Merge-Queue" in one text of the projects, "Merge Queue" in the word list of the design.
- The build server's daemon reports itself as stale: it runs an older copy of its script. Another session restarts it once the queue is empty.
- At the start the executor was 0.1.2304 and the lane 0.1.2312, a distance of 8 in the last number; both are 0.1.2351 now. The spec names another model for this run; it ran on `claude-opus-5-6`. No commit trailer: the instructions of the session ask for none.

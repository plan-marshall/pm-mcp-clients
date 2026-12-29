# PLAN-43: Design review: where the time goes, a real plan run, and the first call

epic: ui-improvements-2
workstream: WS-09

> Staged plan spec for `/land-spec`, on the operator's word of 2026-12-25, after using the app. The operator asked for four things and to "wrap this in one design review plan to be executed separately. As input / delta the analysis snapshots can be used":
> (1) why the process designer is a button in the Settings, "why duplicate?"; (2) language and theme leave the rail on every page, are asked at the first call and changed later in the settings; (3) timing: how long a plan runs in its current state, how long it is blocked, and in the
> report the whole duration with the time that waited for the operator, for builds, and for external systems; "after remodelling consider where to place that info in the UI / TUI"; (4) "the workflow / diagram examples are way too simplistic … model a typical plan-marshall run in the test data and revisit the UI"; (5), added the same day: the marshal bear on errors and questions, with descriptions "that I can pass to the AI model".
> **It delivers design documents, boards and test data, no client code.** The operator chooses on the boards before the pull request merges. This spec is SELF-SUFFICIENT. Seven deliverables: six, and the bear, which the operator added to this plan on the same day.

## Objective

Both clients were designed and tested with plans of about eight nodes and with two times, "since when it runs" and "since when in this phase". A real run has hundreds of nodes, repeats its phases, and spends most of its time waiting. This plan puts a real run into the test data, looks at both clients with it, and decides four things:

| Question of the operator | What is decided here |
|---|---|
| Is it stuck, on what, for how long, and is it my turn? | The time of a running plan, in every place that shows a plan |
| Why did it take so long? | The time section of the completion report and of an ended plan |
| Where in this large process is it, how did it get there, what is left? | How the flow rail, the outline and the terminal's tree show nesting, repetition and many steps |
| Why do I see this control here, and twice? | One place for the designer, the theme and the languages; a first call that asks for the last two |

## Deliverables

1. **A typical run in the test data**
   - What: a new scenario `typical-run` of the mock, beside the existing ones and without changing them. One epic with plans side by side, and in it one large plan whose process has the **real units and state names** of the engine's catalogue (`pm-mcp-core`, `doc/specification/state-catalogue/`, read at `origin/main`): the phases with their states; the
     calls of `git.commit_and_push`, `replan`, `adjudicate.decisions`, `sanity-check` and the `remediation-*` units at their real depth; the pruned lanes and steps with their reasons; 8 deliverables and about 45 tasks, about 30 of them made by loop-backs; `finalize` run many times over (CI red, review comments, analysis findings, a merge-queue exit), and
     `execute` entered again from it. The measure is a real run: about 30 hours, 48 tasks, ten review rounds, eight Sonar rounds (Claim Labels). Names and texts are invented; nothing is copied from the archive. States of the scenario, at least: early in `execute`; a local build running; `finalize.concurrent-wait` with CI, analysis and review bots open at once; waiting for a decision for hours
     while a build still runs; held; paused; the machine slept; the third loop-back; waiting for the merge mutex behind another plan; ended after success; ended as handed back; a time figure with an unmeasured part. Each state serves the process, the timeline, the bounds, the needs-operator items and the `time` object of `T-1` (Standing Constraints) with figures that agree with each other.
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
   - Done when: every state named above is served; a test proves for every state that the parts of `split[]` add up to `total_seconds`, that a phase's parts add up to the phase, that every open wait has a node in the process and an entry in the timeline, and that every state name exists in the catalogue list the test carries; each check was seen red once; the existing scenario tests stay green unchanged (evidence order: test first).
2. **Both clients seen with that run**
   - What: walk the web app (Playwright and Chrome, 1440/1024/390, `en`/`de`, light/dark) and the terminal (`ScreenCaptureIT`, 80×24, 120×40, 200×50) with every state of Deliverable 1, and put each picture beside the picture of the same view with the small example from the snapshots of PLAN-41 (`.plan/temp/02_second_ui_review`, read only) and the terminal captures there are. Record what
     breaks, what cannot be found, how many clicks, keys and screens it takes to answer the four questions of the Objective, and which served fact is not shown. Known before the start: **the timeline and the figures "against its bound" are designed (`plan-view.adoc` `#timeline`, `#bounds`) and neither client nor the mock has them**; say for each such part whether its design still holds with a real run.
     Where a client refuses the new data, name it as a finding and go on; change no client.
   - Persona: plan-marshall:persona-integration-tester
   - Skills: none
   - Done when: each state has its pictures in both clients or a named reason; a list of findings with picture and step count exists; findings PLAN-41 has already filed are named by its id, not filed twice (evidence order: `none`).
3. **The design of the time**
   - What: from the data model to its places. (a) The groups and their words in `en` and `de`: one sentence each that no one can misread ("waited for you", "builds on this machine", "CI and reviews", "waited for another plan", "models worked", "paused by you", "the machine slept"), one colour role and one glyph each, readable without colour; "blocked" means only time that waits for the operator. (b) **A running plan**: which figure
     comes first in each place, because a row cannot carry four: the row of running work, What waits, the plan's head, the node in the rail and outline, a hold, the epic's row and head, the notices, the terminal's footer, `status`, `plan`, `--json`. The proposal to test: the row shows the state with its own time ("waits for you · 3 h 20 min", "CI · 32 min · expected 15 min"), the whole duration second; the phase's time moves into the
     plan's view. (c) **The report**: the whole duration, one bar of the parts with the figures as text beside it, the longest single waits with a link into the timeline, the parts per phase one step deeper; the same in the terminal without colour. (d) **The epic**: its plans run side by side, so nothing is added up; what is shown instead. (e) Rules: an open wait counts; an unmeasured part is named, never `0`; overlapping reasons are never added; when a figure moves by itself and how often;
     what a screen reader hears. (f) What replaces "paused {paused} by you", which today also counts a sleeping laptop.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: every place that shows a plan, an epic or a report has a row saying which time it shows, in which order and what gives way when it is narrow; every group has word, glyph and role in both languages; each figure names the member of `T-1` it comes from, and what `T-1` lacks is listed for the orchestrator (evidence order: `none`).
4. **The design of a large process**
   - What: how the flow rail, the outline, the diagram of a unit, the task list and the terminal's tree show the run of Deliverable 1. At least: what is open at first and what is folded, with what summary on a folded node (state, runs, time, tasks); loop-backs, so that run 4 of `finalize` is not lost and runs 1 to 3 are findable, with why each happened; parallel waits inside one step; a sub-workflow called from five places; many
     planned, not-taken and left-out steps; where am I, jump to now, path at every depth; tasks that came from a loop-back beside those of the plan; the size at which the diagram is not the right form; the same for the process designer, whose rail draws the same units. Two or three real alternatives for the rail and for the tree, not variants of one; each judged by the step counts of Deliverable 2.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: each alternative is drawn with the real run in at least the early, the concurrent-wait, the third-loop-back and the ended state, at 1440 and 390 and at 80×24 and 120×40; one is recommended with its reason and what it costs (evidence order: `none`).
5. **One place for each control, and the first call**
   - What: (a) **The designer.** It has six entries: the rail; a button in the head of the Settings on every tab (from #457, before the rail had its entry; no design names it); _Design a unit_ and a link per unit in the Settings' _Workflow units of this machine_; the project's page; the plan's head. Rule to write down: a destination of the rail is not offered again as a plain button on a page; a link is right only where it carries something
     along (this unit, this project). By this rule the head button goes, and _Design a unit_ of the Settings is decided on the board. Apply the rule to every other destination and list what else breaks it. (b) **Language and theme** leave the rail foot on every page, by the operator's word; only the collapse control stays. (c) **The first call** asks, before anything else: theme, default _System_; interface language, default the browser's language (`Accept-Language`)
     where the app has it, else English; model language, the same default. Decide by drawing: which of the three stand on the pairing page and which on the first step of the onboarding, given that theme and interface language of a browser are kept in the browser, while the machine's interface language and the model language are values of the machine and need a paired device. Cover: a new machine; a second browser or a phone on a machine that is set up (its model language is
     shown, not asked again); a browser that was asked before; a revoked device; a browser language without a pack; the page of the closed listener. (d) **Later**: both in the settings where they are today, and how a person finds them there; whether the tab _This browser_ and ① Language of _Setup_ can be told apart. (e) The terminal's counterpart: it takes the language from the system; say what is asked there and that nothing contradicts the web app.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: a table lists every entry to every rail destination with keep or remove and its reason; every case of (c) has its screen drawn and its defaults stated; no page but the first call and the settings carries theme or language (evidence order: `none`).
6. **The marshal bear: which poses, where, and the texts to draw them from**
   - What: the operator draws the pictures with an AI image tool; this deliverable gives the texts. (a) **The poses.** Two are the operator's: **`confused`**, "for situations the system does not know how to continue, like an error that is not 404", and **`questioning`**, "for situations like 404 or when there is a question". The six of `brand-mark-mascot.adoc` have briefs and no picture yet (`welcome`, `done`, `all-clear`, `start-here`, `searching`, `access-ended`): keep, merge or drop each. Propose further ones from the states of the
     app and of Deliverable 1, each tied to a real screen; no pose without a screen. (b) **Their places.** For every use of `ErrorState` and every not-found, missing and empty state: which pose, or none with its reason. The proposal to test: a bear only where the state is the whole page or the whole main column, never in a list row, a compact notice, a form error, a toast or beside data; the error's code decides between the two, in one place. "When there is a question" needs its own answer, since a decision
     with its evidence is data. (c) **The rules that change.** The design in force closes the set at six, keeps errors on a UI icon and forbids a lost look; the operator's word changes this. Keep what still holds: one bear per screen, the text says everything, never at the operator's expense. (d) **The texts.** One per pose, complete in itself, so that the operator pastes it into the tool **together with the reference picture** and needs nothing else. The bear is that of `planmarshall.png`: orange fur, cream muzzle, dark brown cowboy hat with
     the gold star `MARSHALL`, brown vest over a beige shirt, belt with holster, blue trousers, bare paws. Each text has the fixed part (character, line, palette, light; one bear, whole figure with room around it, transparent background, no glow, no ground shadow, no text but the star's and the clipboard's, portrait, at least 1402 px tall) and the pose's part (body, paws, face, view direction, object, what it must not look like), and names its file, its screens and its size, because a bust is cut from the same picture. (e) The terminal has no pictures; name its counterpart or say there is none.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when: a table covers every `ErrorState` use and every not-found, missing and empty state; every pose has its screens and its text; the texts stand on the boards with a button that copies each, and in one text file beside them; no text needs another one to be understood (evidence order: `none`).
7. **The operator chooses, the documents say it, the plans are proposed**
   - What: boards for Deliverables 3 to 6 in one local page with a viewer (choose a board, zoom, text size, any two side by side; before and after for each), at `/Users/oliver/git/pm-mcp-clients/.plan/temp/03_design_review/index.html`; real screens and real data, not sketches, both clients. Then **stop and ask the operator**: per open choice a question with a recommendation, at most ten in all. After the answers write them into `doc/design/` (status `AGREED`), take out what they replace, and
     propose in the landing report the implementation plans, at most six deliverables each, every one saying whether it needs an answer to `T-1` from the engine or the daemon first. The parts that need none (the designer's button, the rail, the first call, the large process) form plans of their own, so that they do not wait.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when: the page opens from disk without a server; every choice has the operator's answer, quoted; the design documents and the boards say the same; every finding of Deliverable 2 is in a proposed plan or in a list "not worth a plan" with its reason; the pull request is merged (evidence order: `none`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it.
- **One stop.** The run asks the operator at Deliverable 7 and does not merge before the answers. Deliverables 1 to 6 need no question; open the pull request as a draft when the boards are ready. Without an answer the run ends there and says so.
- **No client code.** `pm-web-app`, `pm-operator` and `pm-api` are not changed. The new scenario is read by the clients as they are. If a client cannot start with it, serve the part it cannot read only in the states that need it, and report it.
- **The time object** is entry `T-1` of `doc/input_from_clients.adoc` in `plan-marshall-documentation` (merged as #289, `8c65949`): `started_at`, `ended_at`, `as_of`, `total_seconds`, `now`, `split[]`, `reasons[]`, `phases[]`. It is the clients' proposal and not yet answered. Read the entry and the inbox reply of core at the start; where an answer exists, it counts. The clients never derive the split from the timeline.
- **The bear:** the reference is `/Users/oliver/git/plan-marshall/doc/resources/planmarshall.png`, read only. The run writes texts, makes no picture and waits for none; pictures are imported by a later plan, and until then each screen keeps what it has. A picture with a yellow neckerchief and a pencil behind the ear is not this bear: the operator took it back.
- **What is decided is not asked again:** language and theme leave the rail; they are asked at the first call with the defaults above; they are changed in the settings. Tokens, never money. No forecast of an end time: nobody measures one. Nothing counts by the second (`plan-overview.adoc`).
- **PLAN-41 runs or has landed.** Its folder is read only, and never cleaned. If its `findings.md` is on `main`, read it before Deliverable 2 and use its ids; if not, look again before Deliverable 7.
- **Nothing leaves the machine**: boards, pictures and the archived run stay local; no artifact, no upload. If `.plan/temp/03_design_review` exists with content this run did not write, stop and ask.
- **Skills to load:** `frontend-design:frontend-design`, `dataviz` (the bar of the parts, before its first line), `a11y-enforcer:contrast`, `a11y-enforcer:a11y-check`, `svelte-core-bestpractices` and `modern-web-guidance` (what the rail can do), `pm-documents:ref-asciidoc`. No design skill for terminals exists; measure against `doc/design/terminal-client/` and `less`, `git`, `htop`, `k9s`.
- **The operator gate** of `pm-operator` stays closed: drive it only through the project's capture harness.
- **Ports:** mock web `20430`, app `20431`, handed over as properties of the build. Stop only the processes this run started. Never touch `5173` or `7420`.
- Commits and the pull request carry no attribution line beyond what `CLAUDE.md` and the session's own instructions ask for.

## Claim Labels

- OBSERVED: `fix-relay`, the large example of `running-work.json`, has 8 process nodes, 3 levels deep, and no node below five of its six phases — counted 2026-12-25 at `0403999c8`
- OBSERVED: the engine's catalogue has 66 states in `finalize`, 22 in `git`, 16 in `execute`, 10 in `sanity`, 11 in `replan` and 40 in the seven remediation units — `[[state-…]]` anchors at core `6a308f0be`
- OBSERVED: a real run, `pm-mcp-core/.plan/local/archived-plans/2026-10-12-plan-11-enrolment-store` (local, not in git): 2026-10-11 07:53 to 2026-10-12 13:42, 8 deliverables, 48 tasks of which 12 come from the plan and 29 from the pull request and Sonar, 10 firings of the review step, 8 of Sonar, 7 to 8 of each verification; its phases add up to 48 hours because `execute` and `finalize` overlap, so phase times are not added either
- OBSERVED: the engine specifies 13 wait reasons and typed wait rows; the completion report reads only `paused`; an open wait has no row; the daemon does not wire the writers yet — core `6a308f0be`, `WaitReason.java`, `PlanCompletionReport.java:227`, `doc/plans/owed-outside.adoc`
- OBSERVED: only message keys of the timeline exist in `pm-api`; no route of the mock and no source of a client names it — `git grep` at `0403999c8`
- OBSERVED: `open-designer-btn` came with #457, `machine-design-unit` with #888; `process-designer.adoc` `#entry` lists the machine's units and _Design a unit_, not the head button — `git log -S`
- OBSERVED: theme and language stand in `NavRail.svelte`'s foot, and on a phone on the pairing, revoked, onboarding and closed-listener pages; the settings' tab _This browser_ has both; `README.adoc`, `entry.adoc`, `onboarding.adoc`, `onboarding-step-1.adoc`, `theme-readability.adoc`, `components-fields.adoc` and `machine-settings.adoc` describe them
- OBSERVED: `brand-mark-mascot.adoc` has six pose briefs and "none accepted yet"; every surface draws the source figure; `ErrorState` is used 42 times, also in columns and as a notice — `origin/main` of 2026-12-25
- HYPOTHESIS: a scenario of this size needs no change of the mock's Java code beyond its registration — confirm in Deliverable 1 (verify-at-outline)
- HYPOTHESIS: the clients ignore the unknown member `time` — confirm in Deliverable 2 (verify-at-outline)

## Expected Surface

- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/typical-run.json` (new)
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/primary.txt`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/StandardScenarios.java`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/TypicalRunScenarioTest.java` (new)
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/StandardScenariosTest.java`
- OBSERVED: `pm-mock-runtime/README.adoc`
- OBSERVED: `doc/design/web-app/brand-mark-mascot.adoc`
- OBSERVED: `doc/design/web-app/components.adoc`
- OBSERVED: `doc/design/shared/plan-view.adoc`
- OBSERVED: `doc/design/shared/plan-overview.adoc`
- OBSERVED: `doc/design/shared/completion-report.adoc`
- OBSERVED: `doc/design/shared/epic-view.adoc`
- OBSERVED: `doc/design/shared/needs-and-find.adoc`
- OBSERVED: `doc/design/web-app/README.adoc`
- OBSERVED: `doc/design/web-app/entry.adoc`
- OBSERVED: `doc/design/web-app/onboarding.adoc`
- OBSERVED: `doc/design/web-app/onboarding-step-1.adoc`
- OBSERVED: `doc/design/web-app/machine-settings.adoc`
- OBSERVED: `doc/design/web-app/process-designer.adoc`
- OBSERVED: `doc/design/web-app/plan-view-interaction.adoc`
- OBSERVED: `doc/design/web-app/theme-readability.adoc`
- OBSERVED: `doc/design/web-app/components-fields.adoc`
- OBSERVED: `doc/design/terminal-client/15-overview.adoc`
- OBSERVED: `doc/design/terminal-client/16-plan-view.adoc`
- OBSERVED: `doc/design/terminal-client/24-reports.adoc`

## Dependencies and Sequencing

- Depends on: none
- PLAN-41 gives the pictures of today; its folder is filled already, its report is used when it is there. The scenario is a file of its own, so PLAN-39 and PLAN-40, which change the existing scenarios, are not in the way. With the running PLAN-39 it shares two design documents, `machine-settings.adoc` and `terminal-client/24-reports.adoc`; rebase and keep both texts.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-43-design-review-time-complex-runs-first-call.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

# Epic: UI improvements, third iteration: build what the second reviews and the design review found

slug: ui-improvements-3

> Hand-written narrative for one epic under `.plan/orchestrator/ui-improvements-3/`. The layout and
> authority contract live in the central standard — see
> `persona-plan-orchestrator/standards/orchestration-model.md`. The ledger JSON files
> (`status.json`, the `queue/{PLAN-ID}.json` rows) and `resume_anchor.md` are the machine
> authority; any statement here that conflicts with them is stale prose.
>
> START HERE and the Ordered Queue are not in this file. They live in the generated,
> git-tracked `queue-view.md` next to it. `queue-view.md` is never hand-edited. A merge conflict
> in it is never merged by hand: merge the source files, run
> `python3 .plan/execute-script.py plan-marshall:plan-orchestrator:orchestrator regenerate-view --slug ui-improvements-3`
> on the merged tree, and `git add` the result.

## Vision

This epic follows `ui-improvements-2`. Three plans of that epic look at both clients as they are now and decide what comes next: PLAN-41 (second review of the web
app), PLAN-42 (second review of the terminal client) and PLAN-43 (design review: where the time goes, a large process, one place for each control, the first call,
the marshal bear). Their results are read **together**, once all three have landed, and become at most ten plans for the web app and at most ten for the terminal client.
Beside them the way of working itself becomes two skills, `ui-audit` and `ui-design` (WS-01).

Done means: every finding of the two reviews and every decision of the design review is built, handed to its owner, or listed as not worth a plan with its reason; and both skills are in use.

## How plans are cut in this epic

The operator, 2026-12-26: "For each, web and CLI create a maximum of 5-10 plans: rationale: We currently use large models and they are capable of handling many deliverables in one plan. The only limit is the number of files for CodeRabbit (100) that must always be undercut (max 90?) in order not to split up PRs."

1. At most ten plans for the web app and ten for the terminal client, five to ten each; a plan for both clients counts for each. The plans PLAN-43 proposes are inside these numbers, not beside them.
2. At most **six deliverables** in a plan, a soft cap (the operator, 2026-12-30, for the runbook lane); a plan above it records why. More plans than ten for a client are fine for that reason. Until then there was no cap; plans that ran already keep their cut.
3. At most **90 changed files** in a pull request, tests, documents and catalogues included. A spec is staged with an estimate of at most 75, so that what is found on the way still fits.
4. Findings are joined by the files they change, not by their dimension, so that plans of one client run side by side with little overlap. What touches many files (words, lines and measures) runs alone or last.
5. Findings that need an answer of another owner are not mixed with those that do not.
6. Plans are named `PLAN-UI3-N` and counted from 1 (the operator, 2026-12-26). Ports: `21000 + 10 × N` and the one after it. `PLAN-44` and `PLAN-45`, the first names of `PLAN-UI3-1` and `PLAN-UI3-2`, were never emitted; older decisions and the log may still show them.
7. A web plan that changes a part `cui-workflow` has copied names it in its landing with the finding or decision behind it: `Icon`, `Button`, `StatusLabel`, `CountBadge`, `SegmentedControl`, `TextArea`, `Field`, `FieldError`, `FlowRail`, `OutlineTree`, `WorkflowValidationResults`, `WorkflowIcon`, the tokens. PLAN-UI3-3 is made from these lists.

## Input, and where it went

The input of the epic is planned. Every point below was looked up in the staged specs on 2026-12-28; the full lists are in `history.md`.

| Source | Now in | Full text |
|---|---|---|
| The two reviews of 2026-12-26 (747 open findings) and the design review PLAN-43 | PLAN-UI3-4 to -22, table below; evidence in `.plan/archived-orchestrators/ui-improvements-2/reviews/` and `ui-improvements-2/landings/PLAN-41.md` to `PLAN-43.md`; the boards in `.plan/temp/03_design_review/` (keep the folder) | history.md:38-50 |
| Wire forms that are answered | I-1: 11; K-1: 35; N-1, A-1 and T-1: 4, shown by 7, 8, 16 and 17 | history.md:52-62 |
| Document review: the verb `harness` | 21 | history.md:64-71 |
| Document review: missing and different texts | with their screens in 7, 8, 9, 11, 12, 14, 19 and 22; `overview.needs.bundle_drift` with the design of the harness bundles, `kit.*` and `common.consent.kind.scan_toolchains` with `kit` | the same |
| Document review: the planning role in an epic's review | 29 (deliverable 2) | the same |
| Document review: five missing designs, and the timeline | no plan: see the Watch | the same |
| Left by PLAN-27 | 16, 18, 20, 22 | history.md:73-82 |
| Left by PLAN-39 | 4, 9, 14, 22; its four questions to the contract's owner are not filed, see the Watch | history.md:84-92 |
| The two code audits of 2026-12-27 (web 291, terminal 205 findings) | 494, each in exactly one deliverable, checked by script: PLAN-UI3-5, -10 to -12, -14, -15, -19 to -23, and since 2026-12-30 -28 (from 7), -30 (8, 9), -32 (16), -33 (17) and -34 (18); WC-009 and WC-290 were repaired by PLAN-UI3-6 | `reviews/2026-12-27-web-code/`, `reviews/2026-12-27-cli-code/` |
| The comparison with T3 Code: seven follow-ups the operator decided on 2026-12-28 (documents #1028) | a silent stream: 29 (web app, mock) and 33 (console); what blocks is announced, and a selection kept while dictating: 29; `disk_short` and _Mark read_ taken back: 12 (contract, mock, web app) and 33; changes by commit and the usage limit: 4 (contract, mock), 28 and 32 | `doc/plans/live-view-and-changes.adoc`, `doc/plans/voice-local-limit.adoc` |
| What `ui-improvements-2` left open when it closes after PLAN-3, and what PLAN-40 left (three messages, 2026-12-28 and 2026-12-29) | 4, 9, 11, 12, 13, 15, 16, 17, 20, 21, 22, the new PLAN-UI3-24, and the Watches | `inbox/archive/`, sender `ui-improvements-2-orchestrator` |
| The document changes of 2026-12-28 and 2026-12-29 (#1023, #1036, #1041; documentation #299 to #304; core), revisited on the operator's word in the session of `ui-improvements-2` | 7, 8, 9, 11, 12, 13, 16, 17, 19, 21; T-2 to the running 4 through its mailbox; `kit` and two verbs without a design stay in the Watch | `inbox/archive/`, sender `ui-improvements-2-orchestrator`, 004 |
| Consents to updates (#1044, core #1343, documentation #308), staged on the operator's word of 2026-12-29 | 12 (contract, mock, web app), 33 and 18 (terminal), 13 (walk of UC-SYS-1); the kit's part stays in the Watch | `inbox/archive/`, sender `ui-improvements-2-orchestrator`, 006, and `agent-supply-chain-ingestion-2026-12-29`, 001 (#1045), staged as one change |
| A refused catalogue file, and a plan that waits for something nobody recorded (documentation #309, the operator's decisions of 2026-12-29), staged on the operator's "drain" | the file: 35 (contract, mock, both clients); the time: the running 4 through its mailbox (contract, mock, sentence), else 8, and the screens in 8 and 17 | inbox, sender `doc-review-2026-12-29`, 001 (#1047) |
| What PLAN-3 of `ui-improvements-2` left (#1040, landed 2026-12-29) | 7, 8, 9, 11, 25 | `inbox/archive/`, sender `ui-improvements-2-orchestrator`, 008 |
| The document review of 2026-12-30 (#1062, documentation #314, core #1363): the answers to our ten questions, the closed reasons of an act that is not offered (D1), the catalogues in the web app (D2), no port on the web verbs | 29 (deliverable 1), 12, 17, 35 (deliverables 3 and 4), 36; `unmeasured` in `plan.wait_changed` was already with the running 4 | `inbox/archive/`, sender `doc-review-2026-12-30`, 001 (#1063) |
| The recording limit of the local speech model, tasks 1 and 2 of its package (staged on the operator's word, 2026-12-28) | 29 (contract, mock, web app) and 34 | `doc/plans/voice-local-limit.adoc` |

### From the landing of PLAN-43

The seven plans A to G are agreed in content. What `decompose` adds to each, evidence in `.plan/archived-orchestrators/ui-improvements-2/landings/PLAN-43.md`:

| Plan | Add or settle first |
|---|---|
| A, controls and first call | the way from _What waits_ to a credential and a bundle of the machine; a browser that keeps only one of its two values; the leftovers of the old controls (minor 9); the report of a closed decision in both clients; the web address of a decision does not say whether its scope is a plan or an epic (#998), so one id for both opens neither |
| B, the bear | after PLAN-UI3-2; the bust follows the texts ("below the chest"); three places missing in the table |
| C and D, a plan's state and process | several waits side by side come from the mock only (L3-1): build for one and for many; the designer's link: head or acts; left-out parts selectable or not; the short words of a node; the width of the German state |
| E, rounds | waits for the engine, unchanged |
| F, the time of a running plan | the row of a held plan (L3-3); the epic's row (minor 4); `plan.wait_changed` gets its name, record and mock event in PLAN-40, so F follows PLAN-40 |
| G, why it took so long | words for time of builds and holds without a record (L3-2); deliverables 4 and 5, the timeline, need a design first (L3-4) and leave G until then |

- The first plan that changes the mock limits the fall-through of `handleCompletionRoute` to the routes of the state (L3-5) and fills the epic's token figures of `typical-run`, in the generator.
- The first web test with this run: `scenarioMockFetch.ts` serves no route of a state (278 in `typical-run`); C or F extends it first.
- Replaced by the design, so not built from the reviews: WR2-040, 049, 067, 090, 228. Answered by it: the CR2 ids listed in the message.
- Seen in the code: the title of the terminal's window is written without the line reader's lock (`PmConsole.updateWindowTitle`); `reports open` marks a report without a detail as read; both clients print the word `cli` of the wire.
- For the report: waivers, accepted failures, follow-up plans and the balance of the fixes are served and shown nowhere; the message has the list.

### The collected questions, answered

By the operator on 2026-12-27, through the dialog; every answer is the recommended side.

| Question | Answer | Follows in |
|---|---|---|
| German button labels | the du form everywhere ("Speichere", "Starte den Plan"); the short words for leaving stay ("Abbrechen", "Zurück", "Schließen", "Später") | the plans on texts; `texts-and-languages.adoc:93,99,100` follows, "Erneut versuchen" too |
| Words with two meanings | "hold" only for a condition that stops a plan, the operator's own act is "pause"; "Unblock" for lifting a hold, "Release" only for a project; the terminal's key reads `! what needs you` / `! was dich braucht` | both clients and `doc/design/shared/`; replaces two word choices of the first terminal review and `! what waits` in the documents of PLAN-43 |
| Who writes the words the runtime serves | the clients: the runtime serves a key with its values | clients and mock here; what core and the daemon must serve is listed by the plan that takes it and filed on the operator's word |
| The log of decisions | web app: a part of Intent | the design (d) below |
| The diagram of changes | not now; the use cases say so | a sentence in `plan-marshall-documentation` |
| Terminal verbs never built | build `kit` and the export of the log of decisions; `waive`, `decline`, `unwaive` and `waivers` go from the list, `answer` does their work | a terminal plan. `01-cli-and-installer.adoc` lists them again since #1009: read it first |
| The page of an ended pairing | the reason, a field for a new code, the command to copy | the web plan with `entry.adoc` and `paired-devices.adoc` |
| The delete button of the cleanup page | on the page, plain; red only in the confirmation | the web plan with cleanup; `view-layouts.adoc:95` follows |
| A window that gets too small | the open view stays and shows one line with the size it needs | a terminal plan (CR2-345) |
| The German word for a paused plan | "pausiert" in both clients; "aufgehalten" stays for a hold | PLAN-UI3-4 for the words of the time, PLAN-UI3-22 for the rest |
| The terminal's action menus | the du form too | PLAN-UI3-22, with the shared texts of PLAN-UI3-13 |
| Missing designs | first, with `/ui-design` once PLAN-UI3-1 has landed: the timeline (f), the decisions of a plan (d), the harness bundles (a), the escalation of a role (b); then (c) and (e) | design runs, each accepted by the operator before it is built |

### How the plans were cut, 2026-12-27

On the operator's word ("yes"). Nine read-only sub-agents located 776 findings in the code at `a279b859f` (`located/`): 742 open, 5 unclear, 18 replaced by a decision or the agreed design, 11 already repaired. The other 16 the reviews had listed as not worth a plan. Each of the 747 stands in exactly one deliverable, checked by script. Ten plans for each client, PLAN-UI3-4 counted for both.

| Plan | What | Files (estimate) | After |
|---|---|---|---|
| 4 | The foundation: the time of a plan on the wire, its words, and a mock that tells the truth | 75 | PLAN-40 |
| 5 | The frame, the first call, and the pages without a target | 65 | – |
| 6 | Narrow windows and the controls every page uses | 70 | – |
| 7 | The page of a plan: its state, its process, its holds and its acts | 75 | 4, 6 |
| 8 | Where the time went: running work, epics, ended work and the report | 75 | 7, 9, 12, 28 |
| 9 | Decisions, reviews and what waits | 55 | 4, 6, 29 |
| 10 | Setting up the machine, and its settings | 80 | 5 |
| 11 | Projects, starting work, and the decomposition of an epic | 70 | 6 |
| 12 | System, cleanup, the list of reports, and the process designer | 75 | 6 |
| 13 | The bear in its places, the German acts, and the last pass over the web app | 85 | 2, 5, 7 to 12, 24 to 28, 30, 31 |
| 14 | What is done is what the person chose: acts, answers, reviews and the chat | 70 | – |
| 15 | Printed output holds together, and a refusal says what to do | 80 | 14 |
| 16 | The overview, and the page of a plan: its state and its process | 65 | 4, 15 |
| 17 | Where the time went: epics, reports, system and cleanup in the terminal | 75 | 12, 16, 32 |
| 18 | Setting up the machine and a project, and changing the settings | 70 | 12, 15 |
| 19 | Projects, and starting a plan or an epic | 60 | 18, 34 |
| 20 | The console: Tab, history, notices and help | 65 | 17 |
| 21 | The verb `harness`, and five names | 55 | 10, 18, 34 |
| 22 | One word for one thing, and the help in both languages | 160, in two pull requests | 13 to 21, 32 to 35 |
| 24 | The designer shows what leads where (the operator, 2026-12-29) | 45 | 7, 12, 28 |
| 23 | One syntax, one set of tokens, and an audit that sees every state (the operator, 2026-12-28; beyond the ten) | 170, in three pull requests | 13 |
| 26 | What PLAN-UI3-11 left: nothing typed is lost, and the start says what it sends (2026-12-30; beyond the ten) | 50 | 11 |
| 27 | What PLAN-UI3-10 left: the machine's setup and settings do what they say (2026-12-30; beyond the ten) | 65 | 10, 26 |
| 25 | Each client follows the right streams | 95, in two pull requests | 4, 10, 15, 36 |
| 28 | The page of a plan: what the code audit found, its changes by commit, and what an activity dropped (out of 7) | 75 | 4, 7 |
| 29 | What the contract answered, a stream that falls silent, and the voice (out of 9) | 80 | 4, 6 |
| 30 | The chat, and what the code audit found in lists, reports and decisions (out of 8 and 9) | 110, in two pull requests | 8, 9, 29 |
| 31 | Back and Forward ask, what was typed stays, and a later run of the setup can be left (out of 13; from 27) | 85, in two pull requests | 26, 27 |
| 32 | A full-screen view that lives, the code audit, and changes by commit (out of 16 and 20) | 65 | 4, 16 |
| 33 | Disk, `reports unread`, updates and a silent stream in the terminal (out of 17 and 20) | 50 | 12, 17, 20, 29 |
| 34 | The entry, the status block, and the code audit of setup and settings (out of 18) | 45 | 18, 29 |
| 35 | The catalogues on their routes, in both clients, and the web listeners without a port (out of 21) | 60 | 10, 21, 27 |
| 36 | The records of decisions, epics and the start in the contract's form, and a mock that refuses every incomplete event (out of 25) | 60 | 4, 10, 15 |

- [2026-12-30] Plans 28 to 36 came out of the older ones when the cap of six came back; every finding stands in exactly one deliverable still, checked by script (470 of the ten divided specs before and after). The table shows the new numbers. The two notes below describe the cut before it.
- [2026-12-28] The files in the table are those of the cut. With the findings of the code audits 5, 7, 8, 9, 10, 11, 12, 15 and 16 come to about 90 to 115 and 22 to about 160: there the audit's deliverable is a pull request of its own. Each spec states its number.
- [2026-12-28] The follow-ups of the T3 Code comparison add about 10 files to 4, 12 to 9, 15 to 12, 6 to 16 and 5 to 17, and one each to 7 and 20; the recording limit adds about 13 more to 9 and 2 to 18. In 9, 12, 16 and 17 they go with the audit's pull request.
- Correction: C and D do not start at once, as noted before. No client reads the list of open waits, so PLAN-UI3-4 comes first.
- [2026-12-28] PLAN-UI3-13 counted again after PLAN-UI3-2: the pictures are in place, the views of the 37 places were missing in its surface.
- PLAN-UI3-10, -15 and -22 are estimated above 75 (rule 3). Each names what becomes its second part above 90.
- **Not in any plan, and beyond the ten:** the timeline (plan G 4 and 5), the decisions of a plan with their log, the harness bundles, the escalation of a role (each needs its design first); `kit` (the design is complete, the bodies of its routes are specified nowhere); the export of the log of decisions (no transcript, no route for its audit found); plan E (waits for the engine). The web app's catalogue settings left this list on 2026-12-30: PLAN-UI3-35, deliverable 3. The operator, 2026-12-27: they come on top of the ten, each as a plan of its own or joined to one not started yet, below 90 files.
- `located/` is a lead, written without running anything.

## Queue annotations

- PLAN-UI3-1, -2, -4, -5, -6, -10, -11, -14, -26 and -27 have shipped: `landings/`. Their annotations and the note on the message of PLAN-UI3-2 are in `history.md:200-207`.
- PLAN-UI3-3 (parked, 2026-12-27, on the operator's word) — WS-03, five deliverables, about 60 files, in `cuioss/cui-workflow`: what this epic repairs and designs anew is carried over to the copied controls and the viewer. It waits for the web plans of this epic, is then completed from their landings and handed to the orchestrator there. It depends on PLAN-UI3-5 to -13, on -23 and on -24.
- PLAN-UI3-7 runs beside PLAN-UI3-12 on the operator's decision of 2026-12-30.
- [2026-12-31] Landed in parts, analyzed with their plan when it is whole: PLAN-UI3-15 in parts 1 to 7 of 9 (the last #1082), PLAN-UI3-12 in parts 1 to 3 of 4 (#1075, #1080, #1083). What the parts leave to staged plans is in PLAN-UI3-16, -18 and -33.
- [2026-12-31] PLAN-UI3-31 beside the running ones, measured in their branches at `556f0a2a7`: three code files with -7 (the mock engine, `stores/runtime.ts` and its test), three with -12, one with -15.
- [2026-12-30] PLAN-UI3-24 keeps seven deliverables: they are small, about 45 files in one view, and each builds on the first.
- [2026-12-30] Emitted through the runbook lane: every plan staged from now on, except PLAN-UI3-3, which runs in `cui-workflow`. The running ones finish in `/land-spec`.

## Decisions

- 2026-12-26 — The operator: the three results are read together and get an epic of their own; five to ten plans for each client; the only limit is 90 files in a pull request.
- 2026-12-26 — The operator: the reviews become one skill, `ui-audit`, with web, cli, normal and full, and an explicit choice between visual and code, never both in one run (code: Svelte for the web, picocli for the terminal); the design work becomes a skill with the ways optimize, add and rethink; installed skills are used and not copied; "yes, use skill-creator". `/skill-doctor` reports use and context cost only (tried on 2026-12-26), so it measures and does not make or check a skill.
- 2026-12-26 — Taken over from `ui-improvements-2`: four plans at a time, profile `default` (`consolidating` would leave every minor finding unplanned), `/land-spec` without an effort argument, zero open Sonar findings at landing.
- 2026-12-26 — The operator agreed to all proposals of PLAN-43: "I like it, agreed to all proposals / teh updated design". Its plans A to G are agreed in content; `decompose` may join them with the findings of PLAN-41 and PLAN-42 by files changed. B waits for PLAN-UI3-2, which makes the pictures, E for the engine, F and G for the form of the time on the wire (T-1), which was answered the same day: F and G are free.
- 2026-12-26 — The operator asked for the bear as a Blender model that can be posed and later moved, "I explicitly do not want a 3d look", or another app if better. Analysed and agreed: Blender 5.3.1 is installed, and a trial of the head, built by a script, looks drawn from the front, turned and tilted (`.plan/temp/04_bear_prototype/sheet.png`). No other app: puppets of flat parts need a new drawing for every angle. PLAN-UI3-2.
- 2026-12-26 — The operator: "why the numbering?. Use a new prefix and start with one". The two staged plans are renamed; the row PLAN-44, already on `main`, is closed as superseded by `PLAN-UI3-1`.
- 2026-12-26 — The operator on PLAN-UI3-2: "There must be an interaction with me proposing differente aspect s / versions, some kind of genetic approach"; and "do both. My instinct is to be very close, but eventually you suprise me. Making it less a bear and more a guniea pig would come closer to my initial idea." The first generation has three lines: close, guinea pig, surprise.
- 2026-12-27 — The operator: parts of the user interface are being extracted to `cui-workflow`; when the new design and the fixes are done here, the same is done for the extracted parts, as a separate plan: PLAN-UI3-3. The order that follows: web plans here, PLAN-UI3-3, then the web app on the shared packages (`PM-2`).
- 2026-12-27 — The operator: the order stays: the web plans here, then PLAN-UI3-3, then the web app on the shared viewer (`PM-2`).
- 2026-12-27 — The operator answered the collected questions of both reviews; the table is in _The collected questions, answered_.

- 2026-12-27 — The operator: "yes" to cutting and staging the web and terminal plans: PLAN-UI3-4 to PLAN-UI3-22, three new workstreams (WS-04 to WS-06).
- 2026-12-27 — The operator: land, then PLAN-UI3-6 first; what waits for a design or a contract comes on top of the ten plans; "pausiert"; the du form also in the terminal's menus.
- 2026-12-28 — The operator: "analyze, cleanup, condense, land": PLAN-UI3-2 landed, the later specs corrected, the settled input moved to `history.md`.

- 2026-12-28 — The operator, through the dialog: `plan cancel` and `plan abandon` without an option for the pull request ask; starting an epic's next plan over a full scope leaves the scope as it is ("Limit stays"), so `pm-api`, both clients and the runtime follow the design; the older Svelte syntax gets a plan of its own (PLAN-UI3-23).
- 2026-12-28 — The other 17 questions of the two code audits are decided from the design, the specification or an earlier answer; each stands under _Settle first_ of the spec it touches (5, 9, 10, 11, 12, 15, 16, 18, 20, 21, 22, 23). The second spellings of wire fields in `client.ts` (question 7 of the web audit) go with PLAN-UI3-4, where only the mock or a test writes them. Running work on the shared columns (question 2) was built by PLAN-UI3-6.

- 2026-12-29 — The operator, in the session of `ui-improvements-2`: what is open there becomes "a residual plan" or goes to "the existing plans in the next epic"; PLAN-3 removes `ChatPanel`. Here: one new plan, PLAN-UI3-24, the rest in staged plans; PLAN-UI3-9 gives up WC-220.
- 2026-12-29 — The operator: "analyze, cleanup, condense, land and emit": PLAN-UI3-5 landed.
- 2026-12-29 — The operator: "analyze, cleanup, condense, handle-open, land and emit": PLAN-UI3-14 landed.
- 2026-12-29 — Decided by the orchestrator (`handle-open`, threshold 69), each read again in the sources:
  - `StartScriptTest` (95): closed. The cause was the background process that still ran when the temporary folder was deleted; #915 waits for its end. The run was of 2026-12-21.
  - ADR 003 (80): closed without an edit. The documentation tracks all three questions (`open-questions.adoc#relay-socket-under-sandbox`, `roadmap.adoc:926`); that the ADR calls them open is true.
  - An id that equals a subcommand (80): ids stay free, `find` prints `project -- <id>`. PLAN-UI3-15.
  - The epic's _Plans at once_ in the web app (88): the note is wrong and the design has an editable field, so it is built. PLAN-UI3-7.
  - The streams (85): a defect of the clients and the mock, not a question. A plan of its own, on the operator's word to stage it.
  - "Limit stays" and the rest of an epic's routes (85): nothing is asked of core; the daemon owes the routes.
  - The offered `/ui-design` run for the timeline (75): not started. It stays in the Watch on work without a plan.
- 2026-12-29 — The operator: "yes" and "1" to staging the consents to updates (#1044): PLAN-UI3-12, -13, -17, -18.
- 2026-12-29 — The operator: "1" to a plan of its own for the wrong streams: PLAN-UI3-25, in WS-04. It follows PLAN-UI3-4, -10 and -15, and PLAN-UI3-13 follows it.
- 2026-12-29 — Decided by the orchestrator (second `handle-open` of the day, threshold 69), each read again at `origin/main` (core `3343202a4`, documentation `303abd8`, clients `d2980a7fd`):
  - Our three own defects against the contract (85): they belong to PLAN-UI3-36 (_Two members in the contract's form_). A reason is a message key with arguments (core, `01-representation-and-link-forms.adoc:281`), `ActionAvailability` reads a text; the answer types are `one`, `several`, `value` (core, `06-envelopes-questions-deadlines.adoc:138`), `AnswerType` has `one_option` and `several_options`; `06-event-catalogue.adoc:26` names no members for the revoking device and the moment. Written into the spec on 2026-12-30 on the operator's word ("yes").
  - The planning role at work in an epic's review, `review-proposals` (75): no plan of its own; one more deliverable of PLAN-UI3-9 (now PLAN-UI3-29, deliverable 2), for the web app, the terminal and the mock, because its deliverable 4 changes the same review in the web app. To settle there first: how a client learns that the role is still at work (`GET …/registers/{register}` names no such member). Written into the spec on 2026-12-30 on the operator's word ("yes").
- 2026-12-30 — The operator: "analyze, cleanup, condense, handle-open, land and emit": PLAN-UI3-11 landed. Its seven majors and the minors beside them are one new plan, PLAN-UI3-26, on the standing rule for leftovers: the staged plans that change these files are full.
- 2026-12-30 — Decided by the orchestrator (`handle-open`, threshold 69), the questions of the landing of PLAN-UI3-11:
  - Built in PLAN-UI3-26: own words for the question of _Decompose again_ (85); Escape over typed words of the instruct dialog asks (80); text typed back to an older value stays (80); a skipped step without a reason is listed with its name and `skipped` (80); _Continue_ before the enrolment goes, and the address of a run that is gone says so (75); the sentence for `tool_set_advisory`, a code core has (90); the guard in `work-actions.adoc` (90).
  - Built in PLAN-UI3-19: the terminal prints the line after `decomposition.committed`, as the design shows (85).
  - Stays as built or designed: no _Up_ and no kind mark for the decomposition, which is no lens (80); the chat of a start opens once every source is screened, not only once a flagged one is accepted (75); "copy or move" has no _Not now_ (70); the count of an automatic epic after the commit (75); _Decompose again_ cannot be left while its instruction is sent, like every running act of a dialog (78); nothing under "From the sources" until the points are served (90); no read-back after _Decompose again_ from the epic's page (70); the ids of links the catalogue does not name, until the contract names them (75); the refusal of an unenrolment comes from the runtime, not from the list's counts (85); the filter of the projects is remembered like the sort (75); no guard of its own for accepting a source (80); the body of _choose_ (75); a title proposed from a pull request (85); the German words of the decomposition's states (72), which PLAN-UI3-13 reads once more.
- 2026-12-30 — The operator: "1": the web app asks at the browser's Back and Forward too before typed text is lost. PLAN-UI3-31, deliverable 1; the design follows there.
- 2026-12-30 — Decided by the orchestrator, the message of #1052 (tools and sandboxes), read at `origin/main` of core `256b12047`: no plan here.
  - The two checks of the launcher (90) belong to the work package `exec-hardening` (`doc/plans/exec-hardening.adoc`, open, after `exec-listed-read-set`), which builds the mechanism they check. The message says they need the engine for the result keys only; that is too weak: the engine refuses a line with an unknown check (`SelfCheckResult.checks`), so it has to know the key **before** the launcher sends it, or no self-check result can be read.
  - The write sets of the profiles (85) wait for `headless.helpers` and `headless.cache_home` of the engine, and the display of the kit's intake (90) for `kit`: Watches.
- 2026-12-30 — The operator: "there are more spec changes landed. analyze and incorporate". Each point of the review's message was read again in the code (`f838cb295`) and in the documents (documentation `b011b1f`):
  - Our ten questions (A-2, C-4 to C-6, D-2, E-2, R-2, R-3, S-2, U-1) are answered, all as the clients proposed. Seven are one deliverable of PLAN-UI3-9, because they change the same records of the review, the decision and the chat; A-2 and E-2 are in PLAN-UI3-25, U-1 in PLAN-UI3-12 and -17.
  - The catalogues in the web app join PLAN-UI3-21, which brings their contract and mock, and not a plan of their own. PLAN-UI3-13 does not wait for it.
  - The message asks to attach the points once the engine has its part. Not followed: they are built against the mock now, like everything of this epic.
  - Nothing staged for `scan_toolchains` (goes with `kit`), `bundle_drift` (needs the design of the bundles; CC-105 in PLAN-UI3-21), `harness_id` in the profiles (its package `harness-decision-log-hold-names`, PLAN-UI3-21), the flags of `project add` and the launcher (`exec-hardening`), Mermaid through `pele` (`diagrams`, blocked).
- 2026-12-30 — The operator: "analyze, cleanup, condense, handle-open, land and emit" (second of the day): PLAN-UI3-10 landed. Ten of its twelve majors and the minors beside them are one new plan, PLAN-UI3-27, on the standing rule for leftovers; two belong to the decision view and are deliverable 6 of PLAN-UI3-9.
- 2026-12-30 — Decided by the orchestrator (`handle-open`, threshold 69), the eleven questions of the landing of PLAN-UI3-10:
  - Built in PLAN-UI3-27: `github.consent`, and with it `github.check` and `sonar.key`, go, because the engine's catalogue has the `providers.*` states only (85); _Open the machine settings_ goes where _Continue_ leads to the same place (85); the automatic run moves the step bar, as `onboarding-steps-4-7.adoc` (_The Run_) says (75); the mock's review marks both departures (85); a store kind gets words on a later run without a list, and the act that keeps the value stays (75).
  - Settled by the documents: the badge reads `setup 1/8` before the first step is done (`05-transcripts-entry.adoc:220`) (95); the first look shows no origin and no "Why?" (WR2-184), as designed (90); _List every action_ opens in place and waits for a state that serves the list (90); when a changed form is discarded while the question stands, it closes as _Leave_, as documented (80).
  - Asks to core, not filed: a way to remember one of the two consents of `catalogue.consent`, which "each answered on its own" already asks for (80); the time so far and a link to leave `catalogue.advise` and `roles.propose`, both drawn in _Model at Work_ (85).
- 2026-12-30 — The operator: "analyze, cleanup, condense, handle-open, land and emit" (third of the day): PLAN-UI3-26 landed. Seven of its eight majors and the minors beside them went to PLAN-UI3-13, which changes the same views and the same guard (now PLAN-UI3-31, deliverable 2); the terminal's is in PLAN-UI3-19. No third plan for the same files.
- 2026-12-30 — Decided by the orchestrator (`handle-open`, threshold 69), the questions of the landing of PLAN-UI3-26:
  - Built in PLAN-UI3-13: a free id that is shown is sent, in both clients (80); _Back_ at ② keeps what was typed (80); the read-back stays until its check has answered (80); _Instruct again_ goes back to the words, as designed, on the epic's page too (85); the field of a conflict is held still while the card stands (85); before the enrolment the page says that the setup goes on in the terminal (75).
  - Stays as built: one general question over text that was not added, without _Add_ and _Discard_ (75); _Agree_ refuses a later revision on the page even with the same plans, because the person has not read it (80); the release names counts and no plans, as designed (85).
  - Ask to core, not filed: the state of a dependency in the cut, so that the line after `committed` can name a plan whose dependency has shipped (75).
- 2026-12-30 — Core's closure epic answered our request (`REQ-12`, read at `6e1fbab64`): points 1 to 4 are staged there as PLAN-CL-126. Taken over here (90): the body of an answer and the `offset` of a piece in PLAN-UI3-25, the blocks of a line in PLAN-UI3-21. Point 5, the address of the vendor's tracker, is with the operator in core's epic; the terminal keeps its constant until then (`LessonSourceCommand.java:54`).
- 2026-12-30 — The operator: "from now on, emit runbook-lanes again". Every staged plan of this repository goes out as `/plan-marshall:runbook-lane plan=<spec>`; rows and specs follow. The lane's text knows neither several pull requests nor the ports of the browser suite, so each spec says both.
- 2026-12-30 — The operator: "for the runbook, consider deccomposing the plans again ,saying at most 6 deliverables (sof-cap). If necessary create additional plan". Ten specs divided, nine plans added (PLAN-UI3-28 to -36). Deliverables moved whole; what other plans wait for went into plans of their own that run early (-29, -36), the code audit's findings into plans that follow the one that changes the same views.
- 2026-12-30 — From the landing of PLAN-UI3-4, decided by the orchestrator (all above 69): what gave way is counted over every missing position, on one line (90, the contract); an item without a `disposition` is open in both clients (80, Java and core's record); a recorded wait that is open speaks before an unrecorded one, as built, and `time.adoc` gets the exception (80); an unknown prune reason stays as each client shows it (75). The findings are in PLAN-UI3-8, -28, -29, -32 and -36; no plan was added.
- 2026-12-30 — From the document review #1072: the id of an added harness is `harness_id` in form and state, with PLAN-UI3-21 (90). The device of an answer stood in PLAN-UI3-29 already.
- 2026-12-31 — The operator: "For the next plans: use the opencode form (- instead of :)". Every plan emitted from now on goes out as `/plan-marshall-runbook-lane plan=<spec>`; the staged specs follow. PLAN-UI3-7 was emitted in the older form just before.
- 2026-12-31 — The operator: "yes" to drafting the asks to core and to the daemon as one request each. Both are shown before anything is sent.
- 2026-12-31 — Checked by the orchestrator before drafting (documentation `eea975a`, core `a3253eb32`, daemon `96abd43`): of some 80 collected asks 20 are left, eight for core and twelve for the contract. Shown to the operator in the session. The rest is answered by the contract, can be had from what is served, or is a mistake of our mock.
- 2026-12-31 — Setup states the clients and the mock have and core's catalogue does not (`harness.reconfigure`, `providers.verified`, `sonar.key` and others; a comparison of names over both repositories): no new plan (85). PLAN-UI3-27 already has to bring the mock's states in line with the catalogue or name each exception with its reason, in its part 2. Checked at its landing.
- 2026-12-31 — The operator: "yes" to filing both requests. Core: eight points, message `ui-improvements-3-orchestrator-002` in the inbox of `pm-mcp-core-closure` (core #1384). Contract: twelve entries, S-3 to S-5, P-1 to P-4, R-4, T-3 and M-1 to M-3, in `doc/input_from_clients.adoc` (documentation #318). Read once more before filing, at core `ed954d85c` and documentation `4b297ca`: none was answered meanwhile.
- 2026-12-31 — The operator: "yes" to analyzing PLAN-UI3-27, landing the ledger and emitting the next plan. Decided by the orchestrator from the landing (all above 69): both clients and the mock follow the engine's `step_out` in a later run (90, core's documents); each form of the settings compares its own values (80); a harness without a known name is shown by its id (80); no act revokes others over a list that was not read (90). The findings are deliverables 3 and 4 of PLAN-UI3-31, on the rule for leftovers; no plan was added.

## Open Defects

- None beyond what the staged specs carry. Minors without a plan stand in the landing records.

## Watches

> ↪ Archived to history.md § "Settled entries moved 2026-12-29, after the landing of PLAN-UI3-5" — PLAN-40 has landed in all three parts

- What the daemon must still serve of an epic: `next` with `over_scope`, the title, the acts of an epic's hold. All three are specified and the engine has the first, so nothing is asked of core (read at `origin/main` of core and the documentation, 2026-12-29). Beside them the version probe of a harness (specified, planned by the daemon). Trigger: the daemon serves the epic's routes.
  [keep: owed_outside — the daemon is not here]

- What the agreed work still has no plan for: the timeline, the decisions of a plan, the harness bundles, the escalation of a role, `kit`, the export of the log of decisions, plan E. Trigger: a design accepted, or a contract answered.
  Read on 2026-12-29: the timeline has a drawing and its route, its place in the web app is open; the review of an epic's proposals (`review-proposals`) is in PLAN-UI3-29, deliverable 2; the decisions of a plan, the harness bundles and the escalation of a role have no design; the bodies of `kit` (its missing view is rated major since #1041) and a route for the export of the log are still specified nowhere, and the verbs `workflows validate|catalogue` and `epic-worktree` have no design. No trace of a `/ui-design` run for the timeline was found.
  Added on 2026-12-29 by #1044 for the plan of `kit`: the choice _Don't ask again for …_ in the update dialogue (`kit.adoc#update-remember`), what was raised below a row, _Look for releases daily_, and the place the report `kit.updated` leads to.
  Added on 2026-12-30 by #1052 for the same plan: the confirmation of a remote server shows its host and, for each tool, the names of the parameters a call sends; the licence of an item is shown with what it was read from (core, `kits/02-intake.adoc#kit-call-sends`, `#kit-licence`).
  Added on 2026-12-30 by #1062: `release_asset`, `read_from` and `confirmed[]` of the kit's intake (`kit.adoc`), and the consent `scan_toolchains` for the same plan; `project add` with `--container-engine`, `--build-network`, `--egress-host` and `--build-credential-file` (`01-commands.adoc`), after `exec-hardening` and core's confinement.
  Added on 2026-12-30 by #1072: the work package `operator-open-verbs` asks the operator, verb by verb, whether an open verb of the specification is designed or dropped (`waive`, `decline`, `unwaive` and `waivers` are not built by the decision of 2026-12-27; open are `grant-access`, `decision-log export`, `discharge-owed`, `drop-capture`, `quality-report`, `audit verify`, `profile`, `epic-worktree` and `kit`).
  [keep: open_item — each becomes a plan on the operator's word]

- `PM-2`, the web app on the shared viewer of `cui-workflow`, is staged nowhere in this repository. Its message arrived on 2026-12-28 (#1022, `inbox/archive/`, sender `workflow-implementation`) and keeps the order: the web plans, PLAN-UI3-3, then `PM-2`. It needs the operator's approval of a new dependency (`de.cuioss:cui-workflow-ui`, classifier `packages`, today a snapshot). Their PLAN-UI-4 and PLAN-UI-5 wait for it. Trigger: PLAN-UI3-3 is handed over; then `PM-2` is put to the operator.
  [keep: open_item — needs the operator's word]

> ↪ Archived to history.md § "Settled entries moved 2026-12-29, with the staging of PLAN-UI3-25" — both clients follow the wrong streams

> ↪ Archived to history.md § "Settled entries moved 2026-12-30, after the landing of PLAN-UI3-4" — the questions to the contract's owner: answered and staged

- Core's PLAN-CL-126 (staged there, read at `a3253eb32`, 2026-12-30) brings the list of what a drain waits for (`job`, `task` or `server`, with id and scope, cut at 50 with the full count, marked when incomplete), to be held against what PLAN-UI3-12 builds from the mock. The address of the vendor's tracker is with the operator in core's epic. Trigger: PLAN-CL-126 has landed.
  [keep: owed_outside — core's PLAN-CL-126]

- Asks to the real runtime from PLAN-UI3-5: no replay of `stream.closed` after a reconnect is the contract since documentation #314 (E-2). Our event catalogue names `channel`, `device` and `revoked_at` since #1072, their form follows with PLAN-UI3-36; the daemon has no code for revocations yet (read at `96abd43`). Trigger: the daemon builds them.
  [keep: owed_outside — the runtime is not here]

- Handed over by `ui-improvements-2`, waiting for the daemon or core: an epic's count of running plans (the terminal counts those inside the epic only, `OverviewFormatting.java:212`, the web app also those beside it); `landing_failed` of a short landing, which nothing writes yet; a chat about ended work against a real runtime. Trigger: the daemon serves them.
  [keep: owed_outside — handed over 2026-12-29]

- From #1052, for this repository but not for this epic's plans: the shipped profiles `opencode.json` and `claude.json` let a worker write where the harness keeps its programs (`~/.cache/opencode`, `~/.local/share/claude`); two more checks of the launcher go to `exec-hardening`, after the engine knows their key. Trigger: the engine's schema has `headless.helpers` and `headless.cache_home`; then the two resources change with the plan that reads them.
  Core staged the two members as PLAN-CL-123 (its closure epic, still staged at `a3253eb32`, 2026-12-30); the profiles follow after it has landed.
  [keep: owed_outside — the engine's members come first]

- Asks to core and to the contract, checked on 2026-12-31 and cut from some 80 to 20. Core: the kinds and the address of a wait's subject; a revision of a decomposition's draft; `create` without an id after `plan_id_taken`; the `disposition` of a register's item; deliverables and order in a decomposition's row; `onboard_run` in a state; one of two consents answered and remembered; the start of a model's task in the setup, and leaving it. Contract: a refused identity mark at `create`; `can_continue`; an absent `title`; a project's later setup run; the landing in `release_landing_pending`; a project's activity figures; an unsupported package manager; `usage_limit` of a role; tokens for each plan of an epic; the settings record; `consent_id`; a check of one provider. New from PLAN-UI3-27, not filed (its message, _Asks_): a state catalogue a build can read; 13 setup states only the mock has, each with its reason in `SetupStatesCatalogueTest`; `enrolled` and `used_by_roles` of a harness, the checks and findings of its probe and verification; a grant route for `check_updates`; figures instead of a sentence in `auto.result`; the list of ids for "Revoke all others". New from #1076, to be read at the landing of PLAN-UI3-15: `upgrade_step` and `upgrade_withdrawable` in the runtime's status, and the members of the answer to `PUT /api/v1/web`. The twenty are filed since 2026-12-31 (core #1384, documentation #318), the ones from PLAN-UI3-27 and #1076 are not; none holds a plan back. Trigger: core's epic answers the message, or an entry leaves `doc/input_from_clients.adoc`.
  [keep: owed_outside — the owners answer]

- From `ui-improvements-2` (archived 2026-12-29), owned by plan-marshall and not checked again: `executor-skew` answers `could_not_check` in a runbook lane on opencode; token counts and the version are missing on opencode. The Sonar credential cannot change the state of an issue (HTTP 400), so findings are repaired in the code. Trigger: a plan meets one of them.
  [keep: owed_outside — plan-marshall's]

- Checks only a person can do, at the end of the web and the terminal plans (the operator, 2026-12-15): VD-V-10 and the tasks T1 to T5 with a person who has not seen the app; CLI-VD-V-07, CLI-UX-V-07, CLI-CC-V-07 and CLI-CC-V-03; UX-V-08 and CC-V-04; one look at the rail, the palette, the plan tree and the designer at 1440, 1024 and 390 px in both languages and themes, with the speed of the designer's editor in a long text. Trigger: PLAN-UI3-13 and PLAN-UI3-22 have landed.
  [keep: open_item — needs a person]

> ↪ Archived to history.md § "Settled entries moved 2026-12-29, after the landing of PLAN-UI3-14" — `StartScriptTest` and ADR 003, decided on 2026-12-29

<!-- condensed: history.md -->

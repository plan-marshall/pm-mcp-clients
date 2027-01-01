<!-- condense-generation: 1 --> History of the epic ui-improvements-3: the verbatim record of its narrative, kept append-only and cited by history.md:START-END. The live narrative is epic.md.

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
2. No cap on deliverables. This replaces the cap of six for this epic.
3. At most **90 changed files** in a pull request, tests, documents and catalogues included. A spec is staged with an estimate of at most 75, so that what is found on the way still fits.
4. Findings are joined by the files they change, not by their dimension, so that plans of one client run side by side with little overlap. What touches many files (words, lines and measures) runs alone or last.
5. Findings that need an answer of another owner are not mixed with those that do not.
6. Plans are named `PLAN-UI3-N` and counted from 1 (the operator, 2026-12-26). Ports: `21000 + 10 × N` and the one after it. `PLAN-44` and `PLAN-45`, the first names of `PLAN-UI3-1` and `PLAN-UI3-2`, were never emitted; older decisions and the log may still show them.
7. A web plan that changes a part `cui-workflow` has copied names it in its landing with the finding or decision behind it: `Icon`, `Button`, `StatusLabel`, `CountBadge`, `SegmentedControl`, `TextArea`, `Field`, `FieldError`, `FlowRail`, `OutlineTree`, `WorkflowValidationResults`, `WorkflowIcon`, the tokens. PLAN-UI3-3 is made from these lists.

## Input, and what each still lacks

| Source | State on 2026-12-26 | Where |
|---|---|---|
| PLAN-41, web review | landed 2026-12-26 (#988): 389 findings (1 blocker, 34 major), 13 proposed clusters; what to correct while planning, and which of its 7 questions are still open, is in `ui-improvements-2/landings/PLAN-41.md` | `ui-improvements-2/reviews/02-second-ui-review/` |
| PLAN-42, terminal review | landed 2026-12-27 (#994): 403 findings (42 major, 39 still open), 11 proposed clusters; corrections and the state of its 8 questions in `ui-improvements-2/landings/PLAN-42.md` | `ui-improvements-2/reviews/02-second-cli-review/` |
| PLAN-43, design review | landed 2026-12-27 (#995): 42 findings, ten answers, 7 agreed plans (A to G); five majors and what each plan has to settle first in `ui-improvements-2/landings/PLAN-43.md`, summary below | `doc/design/`; the plans in the archived message `rb-43-…-001` in `ui-improvements-2/inbox/archive/`; boards and findings in `.plan/temp/03_design_review/` (keep the folder) |
| Four defects the operator saw, 2026-12-25 | WR2-181, WR2-018, WR2-179, and WR2-039 in part: the overlapping titles need the general repair, 20 rules in 15 files | `ui-improvements-2/epic.md`, Open Defects |
| PLAN-27 and PLAN-39, what they left | landed 2026-12-26 and 2026-12-27; lists below | _From the landing of PLAN-27_, _From the landing of PLAN-39_ |
| Answered wire questions, 2026-12-26 | free to be planned; list below | _Wire forms that are answered_ |
| Document review, 2026-12-25 | drained 2026-12-26; list below | _From the document review_ |

The reviews looked at screens only. The code audit of the old `ui-audit` (three lenses, seven areas, `legacy-scan`) was last run on 2026-11-29 and is in none of the three results; PLAN-UI3-1 brings it back as `/ui-audit web code`, adds `/ui-audit cli code`, and files a full run of each; those two reports arrive after the plans are first cut and are joined to plans not yet emitted.

### Wire forms that are answered

Decided by the operator on 2026-12-26 (`clients-input-2026-12-26-001`). The text is `02-local-api-resources.adoc` of `plan-marshall-documentation` (moved there from `01-processes-and-transport.adoc` with #296, 2026-12-27; the routes and the error codes stay in `01`); clients and mock change together. Not here: the events and P-1 (PLAN-40), R-1 (PLAN-39).

| Entry | What the clients build | Client |
|---|---|---|
| I-1 `#identity-marks` | setting a mark is the action `set_identity_mark`; the start of an epic sends the mark with it, no second act | both |
| K-1 `#catalogue-bodies` | `pm-operator catalogue` and the mock on the specified routes and bodies; a finding of the configuration check has a `code`; the web app's catalogue settings need a design first | terminal, then web |
| N-1 `#needs-operator` | the title of a decision in the list of what waits and in the name of its act | both |
| A-1 `#task-activity` | a task's activity page by page, the stream opened at the same cursor; `gap_count` goes | both |
| T-1 `#plan-time` | the time of a plan, an epic and a report: the proposed plans F and G of PLAN-43 are free, against the mock; the engine's side is core PLAN-CL-111 | both |

### From the document review

From `doc-review-2026-12-25-001` to `-003`, read again at `cf39cd35b`.

1. **The verb `harness`.** The command is registered as `client` (`ClientCommand.java:35`) and has to be `harness`; the work package `doc/plans/harness-decision-log-hold-names.adoc` describes this and four more renamings in six modules. After it, `install` and `update` take `--scope user|project` and `--yes`, `remove` takes `--scope` only (`01-cli-and-installer.adoc#harness-installer`, D8). One plan can hold both, in this order; it runs alone, because it renames in many files.
2. **Texts.** Missing in the packs: `control.hold.awaits*`, `control.hold.before`, `control.hold.overdue.changed`, `control.hold.rebaseline.*`, `control.hold.give_up_landing.explain`, `kit.*`, `overview.needs.bundle_drift`, `common.consent.kind.scan_toolchains`, `start.decomposition.claims`, `web.voice.recording_limit`. The message also names `control.hold.act.*`: thirteen of these keys exist, so compare them one by one. Different from the design: `project.adding.abandon`, `system.cleanup.residue.step`, `overview.epic.waits.held`, "Cancel the epic" for "End the epic"; two more come with item 1. `overview.epic.waits.unreadable` goes. A key is added with the screen that shows it, not alone.
3. **An epic's review shows the planning role at work on its proposals** (`work-actions.adoc#review`): waits for the engine's kind `review-proposals`.
4. **Five designs are missing** that the use cases ask for. Each is accepted by the operator before it is built; the order is the operator's, and `/ui-design add` (PLAN-UI3-1) is made for it: (a) the harness bundles in the first run of a machine, with their change plan (UC-ONB-4); (b) the escalation of a role and how well each role qualifies (UC-ONB-6); (c) a project's module without an ecosystem, a harness profile for one project, and five lines the terminal's project onboarding lacks (UC-PRJ-1); (d) the decisions of a plan in the plan's view (UC-PLN-1); (e) what each credential store protects against (UC-ONB-7; the sample says the same empty sentence for both). (a) and (b) are the largest. PLAN-43 designed the plan's view without (d), so (d) stays; (f) the timeline comes with it (its landing, L3-4).

### From the landing of PLAN-27

For the plans of the terminal client; evidence in `ui-improvements-2/landings/PLAN-27.md`.

1. **Major: the overview can start a runtime the operator stopped.** The repeated reading after a lost connection reads an epic with start on demand (`WorkActionsClient.epic`, `runtime(true)`); it has to read without starting, with a test that fails today. This goes into the first plan that changes the terminal's overview.
2. The same recovery: a malformed time ends it for good; a read that never answers is not repeated.
3. `SecretReader` clears its buffer on two kinds of failure only.
4. False or incomplete sentences: the exit codes of `q` (`01-commands.adoc:297`), the credential verbs (`02-operator-channel.adoc:16`), `web` alone (`01-cli-and-installer.adoc:61`), the Javadoc of `killedDuringStart`, the evidence of PM-DIST-1.
5. `web qr` still counts as an operator act (`OperatorActs.java:86`).
6. The new capture sets hold 80x24 nearly alone; 120x40 and 200x50 are asked for.

### From the landing of PLAN-39

Evidence in `ui-improvements-2/landings/PLAN-39.md`.

1. **Major, both clients and the mock: a review's item has `disposition`, not `state`** (L3-1). Against a runtime that keeps to the contract the web app shows no open item.
2. **Major, both: a drafted plan can be staged under another item** (L3-2). The contract's draft names no item; ask its owner, and keep the act off where the client does not know the item.
3. **Major, terminal: the line after a broken connection names a question without its scope** (L3-3), and **`answer <id> <option>` sends without the confirmation the design has** (L3-4). Both belong to the plan that takes cluster 1 of the terminal review, "what is done is what the person chose".
4. Minor: L3-5 to L3-8, L3-10, L3-11, and seven false sentences in the design.
5. Four questions to the contract's owner (the draft's item, `commit_refused`, the chat of a turn, the kind of a scope), not filed yet.

### From the landing of PLAN-43

The seven plans A to G are agreed in content. What `decompose` adds to each, evidence in `ui-improvements-2/landings/PLAN-43.md`:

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
| 4 | The foundation: the time of a plan on the wire, its words, and a mock that tells the truth | 65 | PLAN-40 |
| 5 | The frame, the first call, and the pages without a target | 65 | – |
| 6 | Narrow windows and the controls every page uses | 70 | – |
| 7 | The page of a plan: its state, its process, its holds and its acts | 75 | 4, 6 |
| 8 | Where the time went: running work, epics, ended work and the report | 75 | 7, 9, 12 |
| 9 | Decisions, reviews and the chat | 65 | 4, 6 |
| 10 | Setting up the machine, and its settings | 80 | 5 |
| 11 | Projects, starting work, and the decomposition of an epic | 70 | 6 |
| 12 | System, cleanup, the list of reports, and the process designer | 75 | 6 |
| 13 | The bear in its places, the German acts, and the last pass over the web app | 100, in two pull requests | 2, 5, 7, 8, 9, 10, 11, 12 |
| 14 | What is done is what the person chose: acts, answers, reviews and the chat | 70 | – |
| 15 | Printed output holds together, and a refusal says what to do | 80 | 14 |
| 16 | The overview, and the page of a plan: its state and its process | 75 | 4, 15 |
| 17 | Where the time went: epics, reports, system and cleanup in the terminal | 75 | 16 |
| 18 | Setting up the machine and a project, and changing the settings | 75 | 15 |
| 19 | Projects, and starting a plan or an epic | 60 | 18 |
| 20 | The console: Tab, history, notices and help | 55 | 17 |
| 21 | The verb `harness`, five names, and the catalogues on their specified routes | 70 | 10, 18 |
| 22 | One word for one thing, and the help in both languages | 85 | 13, 14, 15, 16, 17, 18, 19, 20, 21 |

- Correction: C and D do not start at once, as noted before. No client reads the list of open waits, so PLAN-UI3-4 comes first.
- [2026-12-28] PLAN-UI3-13 counted again after PLAN-UI3-2: the pictures are in place, the views of the 37 places were missing in its surface.
- PLAN-UI3-10, -15 and -22 are estimated above 75 (rule 3). Each names what becomes its second part above 90.
- **Not in any plan, and beyond the ten:** the timeline (plan G 4 and 5), the decisions of a plan with their log, the harness bundles, the escalation of a role (each needs its design first); `kit` (the design is complete, the bodies of its routes are specified nowhere); the export of the log of decisions (no transcript, no route for its audit found); plan E (waits for the engine); the web app's catalogue settings. The operator, 2026-12-27: they come on top of the ten, each as a plan of its own or joined to one not started yet, below 90 files.
- `located/` is a lead, written without running anything.

## Queue annotations

- PLAN-UI3-1 (staged 2026-12-26 on the operator's word) — WS-01, ports 21010/21011, five deliverables, about 40 files: `ui-audit` reworked (web or cli, visual or code, normal or full) and the new `ui-design` (optimize, add, rethink), both made with `skill-creator`. It reads the scripts and boards of PLAN-41, PLAN-42 and PLAN-43 and shares `ScreenCaptureIT.java` and `27-tui-testing.adoc` with PLAN-27. All four have landed (2026-12-27): free to emit.
- PLAN-UI3-2 has shipped (#1007, #1011, 2026-12-27), no blocker, no major: `landings/PLAN-UI3-2.md`. The app draws one marshal everywhere; the poses get their places with PLAN-UI3-13.
- PLAN-UI3-3 (parked, 2026-12-27, on the operator's word) — WS-03, five deliverables, about 60 files, in `cuioss/cui-workflow`: what this epic repairs and designs anew is carried over to the copied controls and the viewer. It waits for the web plans of this epic, is then completed from their landings and handed to the orchestrator there.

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

## Open Defects

- PLAN-UI3-2's landing message is `complete: false`: the fact `runbook_lane` is missing (found 2026-12-28).
  [keep: owed_outside — the message is written by plan-marshall's runbook lane]

## Watches

- What the agreed work still has no plan for: the timeline, the decisions of a plan, the harness bundles, the escalation of a role, `kit`, the export of the log of decisions, plan E, the web app's catalogue settings. Trigger: a design accepted, or a contract answered.
  [keep: open_item — each becomes a plan on the operator's word]

- `PM-2`, the web app on the shared viewer of `cui-workflow`, is staged nowhere in this repository. The ledger there says that a message about it was queued in the inbox of `ui-improvements-2` on 2026-12-25; no such message is in this ledger or its history. Their PLAN-UI-4 and PLAN-UI-5 wait for it. Trigger: PLAN-UI3-3 is handed over; then `PM-2` is put to the operator.
  [keep: open_item — found 2026-12-27, needs the operator's word]
<!-- end-condense-generation: 1 -->

## Settled entries moved 2026-12-28, after the landings of PLAN-UI3-1 and PLAN-UI3-6

- PLAN-UI3-1 (staged 2026-12-26 on the operator's word) — WS-01, ports 21010/21011, five deliverables, about 40 files: `ui-audit` reworked (web or cli, visual or code, normal or full) and the new `ui-design` (optimize, add, rethink), both made with `skill-creator`. It runs since 2026-12-27.
- PLAN-UI3-2 has shipped (#1007, #1011, 2026-12-27), no blocker, no major: `landings/PLAN-UI3-2.md`. The app draws one marshal everywhere; the poses get their places with PLAN-UI3-13.
- PLAN-UI3-6 runs since 2026-12-27, on the operator's word the first of the cut.
- PLAN-UI3-3 depends on PLAN-UI3-5 to -13 since the cut.
- PLAN-UI3-2's landing message is `complete: false`: the fact `runbook_lane` is missing (found 2026-12-28).
  [keep: owed_outside — the message is written by plan-marshall's runbook lane]

## Settled entries moved 2026-12-29, after the landing of PLAN-UI3-5

- PLAN-40 lands in three parts, the first without the web app (#1024). Until its part 2 is on `main`, the browser suite does not match the mock there: PLAN-UI3-5 merges `main` and runs that suite. Trigger: part 2 merged; then PLAN-UI3-4, -11 and -12 become free.
  [keep: open_item — sequence between two running plans]

## Settled entries moved 2026-12-29, after the landing of PLAN-UI3-14

- The runtime must follow "Limit stays" (`over_scope` instead of `raise_scope`) and serve the title of an epic, a key for the reason of a refused act, the acts of an epic's hold, the subject of a chat's reference and the probe of a harness's version. Trigger: the landing of PLAN-UI3-14; the request to core needs the operator's word.
  [keep: owed_outside — the runtime is core's]

- `StartScriptTest` failed once in CI on 2026-12-24 (run 50788048752) without a cause. Trigger: it fails again; read the log before repeating the run.
  [keep: open_item — no cause known]

- ADR 003 still lists three questions as open that the documentation has taken over. A pointer in the ADR is the operator's call.
  [keep: open_item — needs the operator's word]

## Settled entries moved 2026-12-29, with the staging of PLAN-UI3-25

- **Both clients follow the wrong streams** (major, read on 2026-12-29). The event catalogue sends decisions, reports, progress, tokens and states on the streams of a plan, an epic, an entry or the reports only; both clients listen for them on `/api/v1/events` (web: 12 kinds of event, among them all of a decision; terminal: up to 11). Against a real daemon no decision and no report would be announced and no open page would follow its plan. The mock hides it: it sends every event on the runtime-wide stream (`MockRuntimeEngine.broadcastEvent`). Two members `pm-api` has in a form of its own belong with it: the dependency of a decision's part (a text, CC-123) and the title of an epic. No staged plan has it. Decided: this is client work and no question; it needs a plan of its own. Trigger: the operator's word to stage it.
  [keep: open_item — the staging needs the operator's word]

## Settled entries moved 2026-12-30, after the landing of PLAN-UI3-4

The questions to the contract's owner. The documentation answered its points in #314 (staged in PLAN-UI3-29 and others), core placed its own as PLAN-CL-126; our own three defects are in PLAN-UI3-36.

- Questions to the contract's owner, FILED on 2026-12-29 as `requests/REQ-11-…` (documentation #311, nine points) and `requests/REQ-12-…` (core #1349, five points), both merged on 2026-12-30. A point of the list below that stands in neither request was not filed. Ours, found by the check, now in PLAN-UI3-36, with `commit_refused` as the fourth: `reason` of an act is a message key with arguments, `ActionAvailability` reads a text; the answer types are `one` and `several`, the clients read `one_option` and `several_options`; our event catalogue names neither the members nor the format of the revoking device and the moment (`stream.closed`). Trigger: an answer, or the next plan that changes these files. The list as it was: of the ten two are answered: the streams (PLAN-UI3-25) and the kind of a scope (it is in every envelope and route). Open: the item of a drafted plan; `commit_refused` as a member of the entry; the chat of a turn; how a client learns that an item of a drain ended; the members the designs show and the catalogue lacks (cause of a hold, subject of a report, answering device); the wire keys `pm-api` chose itself; the mapping of a tool call inside a message (PLAN-UI3-21); how a project's setup names its question (PLAN-UI3-11). New from PLAN-UI3-14: the body for an answer with several options; whether a role may propose a revision now; the tracker's address after a lesson's release; a position in `chat.turn.delta`; the subject of a reference to a task or file; a key for the reason why an act is not offered. PLAN-UI3-4 and -9 keep the affected act off until the first is answered.
  Read again on 2026-12-30: **the documentation has answered every point of #311 and #313** (#314), and they are staged. Read once more the same evening: **core has placed its five** (_Decisions_, 2026-12-30). Still to follow here once PLAN-CL-126 has landed: the list of what a drain waits for (`job`, `task` or `server`, with id and scope, cut at 50 with the full count, marked when incomplete), against what PLAN-UI3-12 builds from the mock. Open are the address of the tracker (the operator, in core's epic) and what neither request holds.
  [keep: owed_outside — core's PLAN-CL-126; read again at `6e1fbab64` 2026-12-30]

- Annotation: PLAN-UI3-12 ran beside PLAN-UI3-4 with six shared code files (the mock engine, `client.ts`, their tests), on the operator's decision of 2026-12-30.

## Settled entries moved 2026-12-31, after the landing of PLAN-UI3-12 and PLAN-UI3-15

Annotations on plans that ran side by side.

- PLAN-UI3-7 runs beside PLAN-UI3-12 on the operator's decision of 2026-12-30.
- [2026-12-31] Landed in parts, analyzed with their plan when it is whole: PLAN-UI3-15 in parts 1 to 7 of 9 (the last #1082), PLAN-UI3-12 in parts 1 to 3 of 4 (#1075, #1080, #1083). What the parts leave to staged plans is in PLAN-UI3-16, -18 and -33.
- [2026-12-31] PLAN-UI3-31 beside the running ones, measured in their branches at `556f0a2a7`: three code files with -7 (the mock engine, `stores/runtime.ts` and its test), three with -12, one with -15.

## Settled entries moved 2026-12-31, the decisions of plans that have shipped

- 2026-12-26 — The operator asked for the bear as a Blender model that can be posed and later moved, "I explicitly do not want a 3d look", or another app if better. Analysed and agreed: Blender 5.3.1 is installed, and a trial of the head, built by a script, looks drawn from the front, turned and tilted (`.plan/temp/04_bear_prototype/sheet.png`). No other app: puppets of flat parts need a new drawing for every angle. PLAN-UI3-2.
- 2026-12-26 — The operator: "why the numbering?. Use a new prefix and start with one". The two staged plans are renamed; the row PLAN-44, already on `main`, is closed as superseded by `PLAN-UI3-1`.
- 2026-12-26 — The operator on PLAN-UI3-2: "There must be an interaction with me proposing differente aspect s / versions, some kind of genetic approach"; and "do both. My instinct is to be very close, but eventually you suprise me. Making it less a bear and more a guniea pig would come closer to my initial idea." The first generation has three lines: close, guinea pig, surprise.
- 2026-12-27 — The operator: land, then PLAN-UI3-6 first; what waits for a design or a contract comes on top of the ten plans; "pausiert"; the du form also in the terminal's menus.
- 2026-12-28 — The operator: "analyze, cleanup, condense, land": PLAN-UI3-2 landed, the later specs corrected, the settled input moved to `history.md`.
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
- 2026-12-30 — Decided by the orchestrator (`handle-open`, threshold 69), the eleven questions of the landing of PLAN-UI3-10:
  - Built in PLAN-UI3-27: `github.consent`, and with it `github.check` and `sonar.key`, go, because the engine's catalogue has the `providers.*` states only (85); _Open the machine settings_ goes where _Continue_ leads to the same place (85); the automatic run moves the step bar, as `onboarding-steps-4-7.adoc` (_The Run_) says (75); the mock's review marks both departures (85); a store kind gets words on a later run without a list, and the act that keeps the value stays (75).
  - Settled by the documents: the badge reads `setup 1/8` before the first step is done (`05-transcripts-entry.adoc:220`) (95); the first look shows no origin and no "Why?" (WR2-184), as designed (90); _List every action_ opens in place and waits for a state that serves the list (90); when a changed form is discarded while the question stands, it closes as _Leave_, as documented (80).
  - Asks to core, not filed: a way to remember one of the two consents of `catalogue.consent`, which "each answered on its own" already asks for (80); the time so far and a link to leave `catalogue.advise` and `roles.propose`, both drawn in _Model at Work_ (85).
- 2026-12-31 — The operator: "yes" to drafting the asks to core and to the daemon as one request each. Both are shown before anything is sent.
- 2026-12-31 — Checked by the orchestrator before drafting (documentation `eea975a`, core `a3253eb32`, daemon `96abd43`): of some 80 collected asks 20 are left, eight for core and twelve for the contract. Shown to the operator in the session. The rest is answered by the contract, can be had from what is served, or is a mistake of our mock.
- 2026-12-31 — Setup states the clients and the mock have and core's catalogue does not (`harness.reconfigure`, `providers.verified`, `sonar.key` and others; a comparison of names over both repositories): no new plan (85). PLAN-UI3-27 already has to bring the mock's states in line with the catalogue or name each exception with its reason, in its part 2. Checked at its landing.


## Settled entries moved 2027-01-01, the requests to core and the contract

- 2026-12-31 — The operator: "yes" to filing both requests. Core: eight points, message `ui-improvements-3-orchestrator-002` in the inbox of `pm-mcp-core-closure` (core #1384). Contract: twelve entries, S-3 to S-5, P-1 to P-4, R-4, T-3 and M-1 to M-3, in `doc/input_from_clients.adoc` (documentation #318). Read once more before filing, at core `ed954d85c` and documentation `4b297ca`: none was answered meanwhile.
- 2026-12-31 — Core answered our eight points (`ui-improvements-3-orchestrator-002`, engine read at `1716a14e9`; the operator pasted the answer). Placed by the orchestrator: 1 the contract stands and our records have it already, nothing to do; 2, 4 and 5 in PLAN-UI3-29, deliverable 1 (90); 3 confirms our form, and PLAN-UI3-31 sends the id that is shown whatever the runtime does without one; 6 to 8 in PLAN-UI3-35, a fifth deliverable (85). Core builds 1 with PLAN-CL-121 and the rest with PLAN-CL-128, which was not found in its repository that evening.
  - Its facts on the twelve entries of `doc/input_from_clients.adoc`, engine only, the wire form is the documentation's: S-3 the reason `identity_mark_in_use` with at most three free pairs, back in the ready state; S-4 a refusal with a reason (a source missing, unscreened, suspicious) and the source's id; S-5 absent, never `null`; P-1 `setup_run` (`first_run`, `reconcile`, `aspect`); P-2 the refusal carries the landing (its id, project, kind, state, pull request, start); P-3 `last_at` and `days` (acts per UTC day); P-4 no settled member (their PLAN-AR-41); R-4 the hold gets reset time and the harness's text (PLAN-CL-121); T-3 time per plan, no tokens; M-1 not the engine's; M-2 a consent has no id, its key is kind and project; M-3 a check runs over all chosen providers or those of one credential. Nothing is staged from them before the documentation states the wire form.
- 2026-12-31 — The operator: "yes" to core's facts in the twelve entries: documentation #321, merged as `96f3fec`. Every entry stays open; the wire form is decided there. M-2 names the conflict: the route withdraws a consent by an id the engine does not have.
- 2026-12-31 — The changed specifications read (documentation #317, #319; core #1376, #1379, #1380, #1382; none in the daemon). Taken over: the conflict of an unset names members and no value (PLAN-UI3-35), a released project before an ended plan or epic (PLAN-UI3-36). Nothing for us in #317, #319 and #1382. #1376 builds the check for another package manager and the proposals for a project's command names; how the setup serves them is open (P-4).

## Settled entries moved 2027-01-01, the decisions of 2026-12-30 and 2026-12-31

- 2026-12-30 — The operator: "analyze, cleanup, condense, handle-open, land and emit": PLAN-UI3-11 landed. Its seven majors and the minors beside them are one new plan, PLAN-UI3-26, on the standing rule for leftovers: the staged plans that change these files are full.
- 2026-12-30 — Decided by the orchestrator (`handle-open`, threshold 69), the questions of the landing of PLAN-UI3-11:
  - Built in PLAN-UI3-26: own words for the question of _Decompose again_ (85); Escape over typed words of the instruct dialog asks (80); text typed back to an older value stays (80); a skipped step without a reason is listed with its name and `skipped` (80); _Continue_ before the enrolment goes, and the address of a run that is gone says so (75); the sentence for `tool_set_advisory`, a code core has (90); the guard in `work-actions.adoc` (90).
  - Built in PLAN-UI3-19: the terminal prints the line after `decomposition.committed`, as the design shows (85).
  - Stays as built or designed: no _Up_ and no kind mark for the decomposition, which is no lens (80); the chat of a start opens once every source is screened, not only once a flagged one is accepted (75); "copy or move" has no _Not now_ (70); the count of an automatic epic after the commit (75); _Decompose again_ cannot be left while its instruction is sent, like every running act of a dialog (78); nothing under "From the sources" until the points are served (90); no read-back after _Decompose again_ from the epic's page (70); the ids of links the catalogue does not name, until the contract names them (75); the refusal of an unenrolment comes from the runtime, not from the list's counts (85); the filter of the projects is remembered like the sort (75); no guard of its own for accepting a source (80); the body of _choose_ (75); a title proposed from a pull request (85); the German words of the decomposition's states (72), which PLAN-UI3-13 reads once more.
- 2026-12-30 — The operator: "1": the web app asks at the browser's Back and Forward too before typed text is lost. PLAN-UI3-31, deliverable 1; the design follows there.
- 2026-12-30 — The operator: "there are more spec changes landed. analyze and incorporate". Each point of the review's message was read again in the code (`f838cb295`) and in the documents (documentation `b011b1f`):
  - Our ten questions (A-2, C-4 to C-6, D-2, E-2, R-2, R-3, S-2, U-1) are answered, all as the clients proposed. Seven are one deliverable of PLAN-UI3-9, because they change the same records of the review, the decision and the chat; A-2 and E-2 are in PLAN-UI3-25, U-1 in PLAN-UI3-12 and -17.
  - The catalogues in the web app join PLAN-UI3-21, which brings their contract and mock, and not a plan of their own. PLAN-UI3-13 does not wait for it.
  - The message asks to attach the points once the engine has its part. Not followed: they are built against the mock now, like everything of this epic.
  - Nothing staged for `scan_toolchains` (goes with `kit`), `bundle_drift` (needs the design of the bundles; CC-105 in PLAN-UI3-21), `harness_id` in the profiles (its package `harness-decision-log-hold-names`, PLAN-UI3-21), the flags of `project add` and the launcher (`exec-hardening`), Mermaid through `pele` (`diagrams`, blocked).
- 2026-12-30 — The operator: "analyze, cleanup, condense, handle-open, land and emit" (second of the day): PLAN-UI3-10 landed. Ten of its twelve majors and the minors beside them are one new plan, PLAN-UI3-27, on the standing rule for leftovers; two belong to the decision view and are deliverable 6 of PLAN-UI3-9.
- 2026-12-30 — The operator: "analyze, cleanup, condense, handle-open, land and emit" (third of the day): PLAN-UI3-26 landed. Seven of its eight majors and the minors beside them went to PLAN-UI3-13, which changes the same views and the same guard (now PLAN-UI3-31, deliverable 2); the terminal's is in PLAN-UI3-19. No third plan for the same files.
- 2026-12-30 — Decided by the orchestrator (`handle-open`, threshold 69), the questions of the landing of PLAN-UI3-26:
  - Built in PLAN-UI3-13: a free id that is shown is sent, in both clients (80); _Back_ at ② keeps what was typed (80); the read-back stays until its check has answered (80); _Instruct again_ goes back to the words, as designed, on the epic's page too (85); the field of a conflict is held still while the card stands (85); before the enrolment the page says that the setup goes on in the terminal (75).
  - Stays as built: one general question over text that was not added, without _Add_ and _Discard_ (75); _Agree_ refuses a later revision on the page even with the same plans, because the person has not read it (80); the release names counts and no plans, as designed (85).
  - Ask to core, not filed: the state of a dependency in the cut, so that the line after `committed` can name a plan whose dependency has shipped (75).
- 2026-12-30 — Core's closure epic answered our request (`REQ-12`, read at `6e1fbab64`): points 1 to 4 are staged there as PLAN-CL-126. Taken over here (90): the body of an answer and the `offset` of a piece in PLAN-UI3-25, the blocks of a line in PLAN-UI3-21. Point 5, the address of the vendor's tracker, is with the operator in core's epic; the terminal keeps its constant until then (`LessonSourceCommand.java:54`).
- 2026-12-30 — The operator: "from now on, emit runbook-lanes again". Every staged plan of this repository goes out as `/plan-marshall:runbook-lane plan=<spec>`; rows and specs follow. The lane's text knows neither several pull requests nor the ports of the browser suite, so each spec says both.
- 2026-12-30 — From the landing of PLAN-UI3-4, decided by the orchestrator (all above 69): what gave way is counted over every missing position, on one line (90, the contract); an item without a `disposition` is open in both clients (80, Java and core's record); a recorded wait that is open speaks before an unrecorded one, as built, and `time.adoc` gets the exception (80); an unknown prune reason stays as each client shows it (75). The findings are in PLAN-UI3-8, -28, -29, -32 and -36; no plan was added.
- 2026-12-30 — From the document review #1072: the id of an added harness is `harness_id` in form and state, with PLAN-UI3-21 (90). The device of an answer stood in PLAN-UI3-29 already.
- 2026-12-31 — The operator: "For the next plans: use the opencode form (- instead of :)". Every plan emitted from now on goes out as `/plan-marshall-runbook-lane plan=<spec>`; the staged specs follow. PLAN-UI3-7 was emitted in the older form just before.
- 2026-12-31 — The operator: "yes" to analyzing PLAN-UI3-27, landing the ledger and emitting the next plan. Decided by the orchestrator from the landing (all above 69): both clients and the mock follow the engine's `step_out` in a later run (90, core's documents); each form of the settings compares its own values (80); a harness without a known name is shown by its id (80); no act revokes others over a list that was not read (90). The findings are deliverables 3 and 4 of PLAN-UI3-31, on the rule for leftovers; no plan was added.
- 2026-12-31 — The operator: "analyze, cleanup, condense, handle-open, land and emit": PLAN-UI3-12 and PLAN-UI3-15 landed whole and are analyzed. One plan added, PLAN-UI3-37, because no staged plan changes the designer, the cleanup and the stop early enough; the terminal's findings are deliverables 4 to 6 of PLAN-UI3-34. Decided by the orchestrator (all above 69): the web app and the mock take the contract's stop, frontmatter and cleanup (90), as the terminal's stop does although today's daemon serves the older route; `status --watch` prints on news only (85); the printed lists show ids that differ from the name (80); the open questions of the message of PLAN-UI3-15 as `landings/PLAN-UI3-15.md` lists them.
- 2027-01-01 — The operator: "the next 2 plans: emit as land-spec. After that, runnbook lane again": PLAN-UI3-16 and PLAN-UI3-38 go out as `/land-spec <spec>`; every later plan through the runbook lane, in the opencode form.
- [2026-12-30] Emitted through the runbook lane: every plan staged from now on, except PLAN-UI3-3, which runs in `cui-workflow`. The running ones finish in `/land-spec`.

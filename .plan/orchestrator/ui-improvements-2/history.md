<!-- condense-generation: 1 --> History of the epic ui-improvements-2: the verbatim record of its narrative, kept append-only and cited by history.md:START-END. The live narrative is epic.md.

slug: ui-improvements-2

> Hand-written narrative for one epic under `.plan/orchestrator/ui-improvements-2/`. The layout and
> authority contract live in the central standard — see
> `persona-plan-orchestrator/standards/orchestration-model.md`. The ledger JSON files
> (`status.json`, the `queue/{PLAN-ID}.json` rows) and `resume_anchor.md` are the machine
> authority; any statement here that conflicts with them is stale prose.
>
> START HERE and the Ordered Queue are not in this file. They live in the generated,
> git-tracked `queue-view.md` next to it (see the Persist / Stop-Resume Contract in that
> standard). `queue-view.md` is never hand-edited. A merge conflict in it is never merged by
> hand: merge the source files, run
> `python3 .plan/execute-script.py plan-marshall:plan-orchestrator:orchestrator regenerate-view --slug ui-improvements-2`
> on the merged tree, and `git add` the result.

## Vision

This epic continues `ui-improvements` (2026-10-25 to 2026-12-12, closed; its tree and its `history.md` are the audit record and stay readable
at `.plan/orchestrator/ui-improvements/`). That epic ran about 260 plans and ended in a cleanup: what the clients' review and verification
found is built, and what is small and local was closed by its last plan. What it could not close is carried here, in two parts.

First, the chat's held places (WS-01, PLAN-3, formerly PLAN-193): the project setup run, the decomposition and review chats and the follow-up of ended work
still have no shared chat, or no contract to build one against. Three questions to the engine are filed in core; the answers, not this
epic, unblock them. Second, the carried open issues (WS-02): decisions that are the operator's, product work, checks a mock cannot show,
deferred audit plans, and leads owned outside this repository. They are a register below, not a backlog: a group becomes a plan only on the
operator's word, one plan per request, re-read at HEAD first.

"Done" for this epic is: the four places of PLAN-3 draw the shared `Chat` and `ChatPanel` is gone, and every register item is closed, staged
or handed to its owner with a recorded reason.

## Queue annotations

- PLAN-3 (was PLAN-193; renumbered 2026-12-13) — transferred 2026-12-12 from `ui-improvements`, parked per deliverable and unparked only on the operator's word. D1 (no chat subject
  for the setup run), D2 (no wire address for the draft and review chats) and D3's entry result (the accepted follow-up returns no entry) wait
  for answers from core and the daemon; D4 waits for the operator's design decision (the overview row-menu chat and the compact plan chat).
  D3's client half is PLAN-260 of the earlier epic (running at the transfer): re-ground D3 against its merge before unparking it. The three
  questions are core's inbox item `ui-improvements-orchestrator-001` (landed in core 2026-12-12, #874); the daemon's owner
  (`plan-marshall-mcp`, with `plan-marshall-documentation`) has not been written to yet. **Dependency admission:** the spec's `Depends on:`
  names PLAN-135, 136, 137, 192 and 194, all shipped in the old epic and archived there; this epic's queue has no such rows, so
  `corpus dependencies` reads `indeterminate` (a declared dependency with no row fails closed). Rewrite the declaration to "none, all landed in
  `ui-improvements`" when the first deliverable is unparked; it is not a block today because the plan is parked.

- PLAN-1 — Claude Code only (decision 2026-12-13): the row's `lane` is not meaningful. It was `parked` so `next` would not pick it; **unparked and
  emitted the same day on the operator's word** ("emit the command for plan-01 (unpark therefore)"): the row was `launched`, and is `running` since the operator's confirmation the same day. Worktree `.plan/local/worktrees/1-ui-visual-assessment`, branch `feature/1-ui-visual-assessment` from `origin/main`
  `1d1e0295`, with `.plan/execute-script.py` copied in. **Shipped 2026-12-13**: PR #829 merged as `7741bacd`, landing record `landings/PLAN-1.md`, pair archived.
- PLAN-2, PLAN-4, PLAN-5 — staged 2026-12-13, lane `runbook`. PLAN-2 holds four operator decisions as defaults (see its spec) and is not to be
  emitted before the operator has seen them. PLAN-2 and PLAN-4 both edit `doc/design/web-app/README.adoc`; PLAN-2 and PLAN-5 both touch
  `DecisionView.svelte` and `SettingsView.svelte`; PLAN-5 and parked PLAN-3 share five view files (`EpicView`, `EpicDecompositionView`,
  `DecompositionReviewView`, `StartView`, `DecisionView`).
- PLAN-6 — staged 2026-12-13, lane `runbook`, WS-03: the identity marks of projects and epics, on the operator's word after two rounds of
  design boards. Six deliverables, D1 first: it files the mark's store-schema ask to core's `pm-mcp-core-closure` inbox and lands core's ledger
  itself (an operator-granted write outside this tree, stated in its Write-Boundary). Shares five code files with PLAN-5 (`WorkListColumn`,
  `EpicView`, `InboxView`, `ProjectExplorerView`, `ReportsView`), so the two never run together; five with parked PLAN-3; three with PLAN-4;
  one with PLAN-2.
- PLAN-7 — staged 2026-12-13, lane `runbook`, WS-02: the epic's ONE shared leftover plan (standing rule of 2026-12-13). Five deliverables from the
  PLAN-261 landing analysis of the closed epic (counting rule decided and stated once, one row source and an allowlist, the terminal agrees, the
  fixture test and the `matchMedia` restore, the scroll key, the row layout's keep path and the text guard). Deliverable 1 holds an operator decision,
  asked at its outline. It may grow to 8 while it is staged. Overlaps with PLAN-5, PLAN-6 and the area plans on `OverviewView`, `ProjectExplorerView`,
  `EpicView` and `WorkListColumn`.
- PLAN-8, PLAN-9, PLAN-10, PLAN-11 — staged 2026-12-13, lane `runbook`, WS-03: the findings of PLAN-1's visual assessment, "merge by area, keep everything"
  (the operator's pick of three offered shapes): PLAN-8 the shell and the missing, empty and stopped places (clusters CL-1 and CL-2), PLAN-9 plan, report and list
  columns at every width and the phone (CL-3 and CL-4), PLAN-10 row anatomy and composition (CL-5 and CL-6), PLAN-11 colour and German (CL-7 and CL-8). Six deliverables
  each, the cap. Clusters CL-9 and CL-10 were folded into the staged PLAN-2 and PLAN-5 (no new deliverable; their Done-whens, surface and a Provenance line extended).
  Measured in-epic overlap (code files shared, 2026-12-13): nearly every pair of the WS-03 view plans shares three to eleven, PLAN-5 x PLAN-10 eleven and PLAN-5 x PLAN-9
  nine, so they run one at a time. Suggested order: PLAN-4, PLAN-5, then PLAN-8, PLAN-9, PLAN-10, PLAN-11, with PLAN-7, PLAN-6 and PLAN-2 where the operator wants them;
  PLAN-8 follows PLAN-4 (`TopBar`), PLAN-9 follows PLAN-5 D4, PLAN-10 follows PLAN-5 D3 (`RowLink`). The order is a suggestion; the operator owns every emit.
- PLAN-12 — Claude Code only (decision 2026-12-13, the operator: "another review plan, similar to plan 1, Claude code, no plan-marshall"): the process designer analysed
  thoroughly with the installed design skills (`ui-audit`, `theme-readability`, `a11y-enforcer`, `frontend-design`, `dataviz`) and a re-design prepared as boards in
  rounds like the identity marks (`.plan/temp/1_plans_epics`), decided with the operator. Row `parked`, WS-03, lane not meaningful (the vocabulary has no value for it);
  `next` never emits it and the operator starts it in its own worktree (`12-designer-redesign-review`) and says when it is running. Changes no source; its surface is one
  new document and a README row, so it overlaps with nothing and runs beside any emitted plan. Six deliverables: the walk plan, the analysis, the alternatives as boards,
  the rounds with the operator, the document with the Agreed Design, the messages that stage the building plans and the pull request. Boards stay local (nothing leaves the machine).
  **Direction added the same day (the operator):** the text representation may stay; the focus is the graphical interaction, possibly two views of one unit with a switch; the
  flow of a unit or of a selected plan must be drawn if it is not, and navigable. Checked against the code: it is not drawn anywhere. The designer's structure is a list of
  buttons, one per state (`ProcessDesigner.svelte:1469-1496`), the plan view's process an indented tree with toggles (`PlanView.svelte:1854-1882`), and the structure the runtime
  returns carries outcome words but no target state (`WorkflowStructureState`, `client.ts:1540`), so a drawn graph with edges needs a field from core: the spec records it as a
  HYPOTHESIS to verify and as the operator's decision to price; an alternative without edges (the call hierarchy, the order of the states) is the one that can be built first.
  **Finished 2026-12-13 (the operator's rounds held in the session):** PR #836 (`doc/claude_review/ux/designer-redesign-2026-12.adoc` and a README row, two files, checks green),
  33 findings DE-01..DE-33 (14 major, 19 minor), decisions OP-1..OP-7b, five inbox messages. Branch `docs/designer-redesign-review`. The inbox messages were drained the same day (see Decisions).
  **Landed 2026-12-13:** PR #836 merged as `f98fb91f` (the operator's word), reconciled by `analyze` the same day: row `shipped`, landing record `landings/PLAN-12.md`, then archived. The pull request review
  caused a correction of the document and a sixth message (`claude-designer-redesign-006`, the first-line lookup needs no field of core, the links to a target state and to an entry's bound state
  do), drained into PLAN-13 D2 and D3 and `requests/REQ-1-core-flow-fields.md`. Only minors and one hypothesis came out of the landing read (see Decisions). The session worktree
  `12-designer-redesign-review` and the remote branch `docs/designer-redesign-review` were removed by the operator the same day; PLAN-12 is completely landed.
- PLAN-13, PLAN-14, PLAN-15 — staged 2026-12-13, lane `runbook`, WS-03, from PLAN-12's clusters DR-1, DR-2 and DR-3 (the operator decided the design in the session; the two
  new components, the flow rail and the outline tree, and two new icons are approved). PLAN-13 the flow rail and the outline in the designer and the plan view; PLAN-14 the ways
  in, the left panel and the head (`Depends on: PLAN-9`, which makes the units one line each before PLAN-14 moves the acts into a menu); PLAN-15 the text, the validation, placing
  and the phone. Six deliverables each. They share `ProcessDesigner.svelte`, its test and the designer's message files (seven code files between 13 and 14, five between 13 and 15 and
  between 14 and 15), so they run one at a time, in the order 13, 14, 15 unless the operator says otherwise. Measured against the other staged plans: PLAN-13 x PLAN-11 five code
  files, PLAN-14 x PLAN-8 seven, x PLAN-5 five, x PLAN-9 five, x PLAN-11 five. A plan for cluster DR-4 (arcs, following a transition, opening a call one step down, the plan view's edges)
  is NOT staged: it needs two fields from `pm-mcp-core` (`requests/REQ-1-core-flow-fields.md`, drafted, not filed). The verification of the messages (a read-only sub-agent plus the
  orchestrator's re-reads at `9635b8dd`) corrected the specs in these places: the design's one-second pause for the structure is not built (`ProcessDesigner.svelte` has no timer), but
  the result already carries an "outdated" mark; the left navigation rail has a `designer` entry the review did not name; the review's list of changed design sections omits `#what`
  and `#input`, which the units menu contradicts (PLAN-14 changes them); DR-2's "below `45rem` text and flow as two tabs" and DR-3's four phone tabs disagree and the specs give the
  phone to PLAN-15 (OP-6); four Done-whens named a ring, a bar, a wrap or a breakpoint that a component test cannot read, and the specs ask for the source read of `<style>` or the
  browser check instead.
- Folds from PLAN-12's message `claude-designer-redesign-005` (2026-12-13): PLAN-8 +1 (DE-17, the empty building-block catalogue; now seven deliverables), PLAN-9 +1 (DE-30, the plan
  head at the phone width; seven), PLAN-11 +1 (DE-21 and DE-32, the restored-draft tone and the running node's token; seven; whichever of PLAN-11 and PLAN-13 lands first carries the
  running-node rule), PLAN-7 +1 (DE-33, the designer mock reaches its states with `goto`; six). The verification found DE-33 wider than the message: `reset` also reseeds from the start
  state, never from the goto target. The deliverable was appended after the browser check in each spec; the plan orders its work.

- PLAN-16 — staged 2026-12-14, lane `runbook`, WS-03, on the operator's word in the second grilling of the staged specs (Q9, Q14 to Q17): _Epic settings…_, the epic's
  settings dialog beside _Plan settings…_, designed from the style guide in the session (no design round). Four deliverables: the design section in `work-actions.adoc`, the
  approved new component `EpicSettingsDialog`, the act in the epic's act row, the e2e step and browser check. It holds the epic's existing values (_Automatic_, _Common files
  allowed_ editable through their existing acts; the scope shown with its origin, it has no request of its own) and no new runtime request; web only. PLAN-6 `Depends on: PLAN-16`
  (its Deliverable 5 adds the mark to the dialog), so `corpus dependencies` reads PLAN-6 `blocked` until PLAN-16 ships, by design.

- PLAN-17 — staged 2026-12-14, row `parked`, WS-04 (new), **CLAUDE CODE ONLY** (a direct session in its own worktree, never emitted as a lane, the precedent of PLAN-1 and PLAN-12), on the
  operator's word: a rigorous assessment of `pm-operator` (the console, the picocli verbs and the full-screen views) and a re-design modelled as boards. Six deliverables: the running client,
  the inventory and the walk list; the implementation status (28 design documents and the specification against code, behaviour and tests, plus the walk); the quality assessment as one
  scorecard (twelve tasks counted, the key matrix, the completion matrix, the relevance and the structure of each screen, craft and degradation with the contrast ratios); the alternatives as
  boards on a character grid; show, discuss, decide; the document, the cluster messages and the pull request. Ports `20170`/`20171` (reserved). It changes no source; no listed surface beyond
  the document and its README row, so it overlaps nothing and can run beside any emitted plan. It reads the terminal as PLAN-6 (`[CL]` letters) and PLAN-7 (the running count) will change it:
  the operator decides whether it runs before or after them. **Shipped 2026-12-14 (PR #847), archived; see `landings/PLAN-17.md`.**

- PLAN-18 to PLAN-27 — staged 2026-12-14, lane `runbook`, WS-04, one plan per finding cluster of PLAN-17's terminal assessment (messages `claude-terminal-review-001..010`), 4 to 6 deliverables each,
  every deliverable test-first and proved by `ScreenCaptureIT` capture lines. PLAN-18 (TC-1) the native binary runs again and CI builds and runs it (the operator's decision 10: first and alone, so every
  other plan `Depends on: PLAN-18`; the dependency is the operator's to lift); PLAN-19 (TC-2) the state dialogue takes values; PLAN-20 (TC-3) settings, consents, credentials and devices (after PLAN-19);
  PLAN-26 (TC-9) colour, degradation and the German texts (before PLAN-21 and PLAN-25, which depend on it); PLAN-21 (TC-4) the overview and the plan view; PLAN-22 (TC-5) keys, footers and help and
  PLAN-23 (TC-6) the console, both with or after PLAN-21; PLAN-24 (TC-7) decisions, holds, start and chat (after PLAN-21); PLAN-25 (TC-8) reports, system and cleanup (after PLAN-26); PLAN-27 (TC-10)
  tests, captures and traceability (any time). Most of them share the message catalogues (`operator.en/de.properties`) and several share `TuiLayout`, `TuiKeyRegistry`, `EntryFlow`, `StateDialogue`: the
  overlap gate decides what runs at once, and the plan that runs second re-reads the other's merge. PLAN-21 is **held** (not emitted) until the operator decides how a band longer than the screen
  is shown (Open Defects A). PLAN-6 (the `[CL]` letters) and PLAN-7 D3 (the running count) change lines these plans' captures show; the plans re-read the head before each deliverable.

## Decisions

- 2026-12-12 — The epic `ui-improvements` is finalized, not continued. On the operator's word: one more cleanup plan there (PLAN-261, small
  and local residues only), then close; a new epic for the next iteration holds PLAN-193 and the open issues no plan covers. Alternatives
  weighed: keep one epic (its `epic.md` is 330 KB and its open-defect section 135 entries at the last condense, so every start of a session
  reads history first), or archive without a cleanup plan (loses the small residues, which would then sit in the register for no reason).
  Scope and plan profile are carried over unchanged: `parallelization_scope` 4 and `plan_profile` `default`, as in the old epic.
- 2026-12-12 — PLAN-193 keeps its id in this epic, so its landing record, the cleanup verdicts stamped on its claims and the references in
  the old epic's history still resolve. The old row is `transferred` (a terminal status), its spec archived there. New plans here take
  ids from PLAN-262 on, because the old epic's ids run to 261.

- 2026-12-13 — **A third workstream, WS-03 (the visual polish), and new plan ids from PLAN-1.** On the operator's word the epic is no longer only
  a register: it carries the visual work on `pm-web-app`. The ids restart at 1 in this epic, which overrides "ids from PLAN-262 on" above (that
  rule existed to avoid colliding with the old epic's ids; the old epic is closed and its ids stay in its own tree). PLAN-193 became
  PLAN-3 the same day (the operator: "rename / renumber it starting from 3"; "PLAN-193 keeps its id" of 2026-12-12 above is overridden). The queue verb
  has no rename form and a row id is the file name of its row, so the operator allowed ONE hand rename of the row file (the only hand edit of a
  queue row; asked and answered 2026-12-13): `git mv` of `queue/PLAN-193.json`, `plans/PLAN-193-web-chat-held-places.md` and
  `landings/PLAN-193.md` to `PLAN-3`, the row's `id` and `landing` set, the references of this tree rewritten (the briefs and text filed outside
  this tree keep the old name; the spec's header says so).
- 2026-12-13 — **PLAN-1 is a Claude-Code-only plan.** The operator: "neither plan-marshall nor runbook". It is staged `parked`, so `next` never emits
  it; the queue's `lane` vocabulary has no value for the form and its `lane` field (`plan-marshall`, the default) carries no meaning for this row.
  The operator opens a Claude Code session in its own worktree on the spec's path and says when it is running. Its outputs are one document and
  one `finding` message per cluster of findings in this epic's inbox; `analyze` drains those and stages the plans. The three aspects the operator
  named before the assessment were staged at once: PLAN-4 (the badge), PLAN-5 (the list types, the Audit Notary web app as the reference) and
  PLAN-2 (the keyboard).
- 2026-12-13 — **Inbox drain: `audit-notary-plan-12-keyboard-shortcuts-001` (finding, sender `audit-notary-plan-12-keyboard-shortcuts`) → STAGED as
  PLAN-2** (`web-keyboard-shortcuts`), on the operator's word ("drain first and create a corresponding plan (#2)"). The message is a report of another
  project's plan that had not landed; this app's own state was read first (no registry, no `aria-keyshortcuts`, about a dozen private handlers)
  and the spec binds on that, not on the report. Six deliverables. The four decisions of the report (help key, the key-hint switch, go-to-lens,
  closing the help) are adopted as defaults and listed in the spec for the operator to change at emit.
- 2026-12-13 — **STANDING RULE for leftovers (operator).** It replaces the earlier leftover rule and the cap-5 part of the plan-size rule for
  leftover additions. A leftover is a major, a false claim or a cannot-fail test that a landing analysis, an issue gather or a review leaves
  without an owner. Where it goes, at every `analyze` and every "gather the open issues" request:
  1. Into an existing STAGED plan that works on a similar location (same files, package or concern; check the declared surfaces with
     `corpus surfaces`). For such an addition the receiving plan may grow to 8 deliverables. A plan staged from scratch keeps the normal cap (5).
  2. If no staged plan fits: ONE specialised leftover plan that takes later incoming issues too, and is kept filling. No new plan per finding,
     and no spreading of one set of issues over several fresh plans.
  Why: the hard limit is the review bot's, which is the number of plans (pull requests) per hour, not the size of a plan; fewer, fuller plans.
  How: search the staged plans first, extend the best fit with `corpus append-deliverable` (it computes the surface union and the overlap in
  the same call), add the Provenance line, log it, tell the operator where each item went, never ask who owns it; re-run `corpus cross-check`
  afterwards, because a wider surface can start to collide with a running plan. Only a STAGED plan can be extended; a launched or running plan
  keeps its size, so use the next fitting staged plan or the shared leftover plan. Still valid: only majors, false claims and cannot-fail
  tests become deliverables; minors and infos stay in the landing record; a design decision is asked at the plan's outline, with the item
  already placed in the plan. Do not write the dependency-declaration words in spec prose outside the `- Depends on:` bullet: the parser reads
  them as a stray declaration and marks the spec unreadable. Today's candidates: PLAN-2, PLAN-4 and PLAN-5 are staged (PLAN-1 is running, PLAN-3
  is parked, and a parked row is not staged, so it takes no addition); the findings PLAN-1 files go through this rule at the `analyze` that drains them.

- 2026-12-13 — **Identity marks for projects and epics → STAGED as PLAN-6** (`identity-marks`, WS-03), on the operator's word ("create a plan
  … add task for schema changes at core as well (pull, inbox of pm-mcp-core-closure, land). Add as well a task for updating the style guides").
  The scheme was decided the same day over two rounds of boards (round 1: letters always present and unique among the active ones, a glyph only by
  explicit choice and then in place of the letters, stacked tiles for epics; round 2: an epic's colour defaults to a tone of its project's
  colour — the operator's lean V2 — and may be changed at setup, and the six open points "all as proposed"). Alternatives weighed for the epic
  colour: the project's colour only (V1, cannot tell many epics apart), an own colour with the project's behind (V3) or beside (V4), a joined
  lockup (V5), the view deciding (V6). The spec writes the scheme out in full, because the boards are local, git-ignored files of the operator's
  machine and are never published. Core's part is asked, not built here: D1 writes `ui-improvements-orchestrator-NNN` to core's inbox and lands it.
- 2026-12-13 — **Inbox drain: 14 messages → PLAN-2, PLAN-5 extended; PLAN-7 to PLAN-11 staged.** The operator: "the command landed", PLAN-1 delivered its
  assessment (PR #829, `doc/claude_review/ux/visual-assessment-2026-12.adoc`, VA-01 to VA-56; the PR is still open, so PLAN-1's row stays `running` until its merge and
  the landing analysis). Ten `claude-ui-visual-assessment` messages: CL-9 (keyboard, VA-48 to VA-51) folded into PLAN-2 (`/` moved fixed in D3, the skip link and the
  focus after a palette navigation in D1, D5 and D6, three surface files added); CL-10 (VA-52, VA-53) folded into PLAN-5 (D1 seed, D2 contrast basis and structure, D4 eight
  more views, eight surface files added). PLAN-5's Deliverable 2 cited "the contrast the document requires for a divider" and `theme-readability.adoc` sets none for
  `--color-border`: the false claim is corrected in the spec. CL-1 to CL-8 became four area plans after an operator choice among three shapes ("merge by area, keep
  everything"; the others were majors only and one plan per cluster): the proposed deliverables of each pair are combined to the cap of six, and every finding is kept. The
  four `ui-improvements-orchestrator` messages of the closing epic: 001 and 002 (a false claim, a rule not decided, three tests that cannot fail) → PLAN-7, the one shared
  leftover plan, since no staged plan works on those files' concern; 003 and 004 (minors and infos, leads) → register section E, none a deliverable under the standing rule.
  Per-finding VA numbers are not repeated in the specs where the sentence-to-number map was not read; the assessment document holds it. PLAN-6 was staged by the
  operator's other session during this time (it was in the working tree uncommitted; the epic's annotations and workstream charters of that session are committed with this change).
- 2026-12-13 — **PLAN-1 shipped (PR #829, `7741bacd`); landing record `landings/PLAN-1.md`.** The operator: "plan 01 landed. verify, archive the plan and emit". One
  read-only leaf read the merged document on three layers (by reading; the orchestrator re-read the key points at their lines): 56 ids contiguous and unique, severities
  0/18/33/5 and the cluster map hold, all 24 design citations are verbatim, 610 screenshots exist, the diff is the two named files. Leftover rule applied, and each item's place:
  the false proposed fix of VA-24 (`fixed` is already passed in the three lists) and the test it would produce (passes today) → **PLAN-10 Deliverable 1** (rewritten: find the
  cause by measuring, a test that fails first; no surface added); VA-08 and the second half of VA-11 (not settled by reading) → PLAN-8 Claim Labels as HYPOTHESIS; VA-49's
  stretched design basis → PLAN-2 Claim Labels. Six minors of the walk list's bookkeeping and the infos stay in the landing record. No blocker, no new plan.

- 2026-12-13 — PLAN-12's five messages drained (`claude-designer-redesign-001` to `-005`). Verified before staging: a read-only sub-agent checked the design document
  (PR #836, read from `origin/docs/designer-redesign-review`) against `main` `9635b8dd` in three layers, and the orchestrator re-read the load-bearing points (the structure
  type without a target, no timer in `ProcessDesigner.svelte`, no tree roles in `PlanView.svelte`, the route's query, the running node's brand colour, where the mock seeds). Layer 1: DE-01..33 contiguous, counts 14/19
  agree, every id is in one cluster, the clusters partition the 33; the decisions OP-1..7b are as the document words them. Layer 2: every claim about code holds; three nuances
  (DE-03, the left rail's entry, DE-33's width). Layer 3: four Done-whens could not fail as named (an icon test that is only self-consistent, a toggle's `aria-expanded` that is asserted today, CSS-bound
  assertions in a test environment without CSS), corrected in the specs; the design contradicts `process-designer.adoc` `#what` and `#input` without announcing it. Not shown by reading: the walk's
  measurements and screenshots, the Tab counts, the keys `F6` and `Alt`+`←` in a browser. Dispositions: 001 to PLAN-13, 002 to PLAN-14, 003 to PLAN-15 (three plans because each is six deliverables, the cap, and
  the three share `ProcessDesigner.svelte`); 004 held: a request to core (drafted, the channel is the operator's) and no plan until core serves a field; 005 folded into PLAN-8, 9, 11 and 7.
  Told to the operator where each item went.

- 2026-12-13 — PLAN-12 landed (PR #836, merge `f98fb91f`) and was reconciled; message `claude-designer-redesign-006` drained. Verified: a second read-only leaf read the merge commit's
  delta against `main` (anchors, tables, whitespace, the code claims) and the orchestrator re-read the first-line lookup (`ProcessDesigner.svelte:221-237`), the first-line-only
  marking (`:328-331`, `:1474-1476`) and the name-only entries. Result: every code claim holds; four minors in the document (no walk verdict column, no files column, `#agreed-keys`
  in no cluster row, the range-marking sentence not labelled as the target) stay in `landings/PLAN-12.md` under the standing rule, none a major, a false claim or a cannot-fail test.
  Disposition of 006: **fold** into PLAN-13 D2 (outcomes as words and entries by name, no link; `Enter` on a call's link only) and D3 (the first-line lookup kept, range marking
  labelled as this deliverable's change), plus a HYPOTHESIS in PLAN-13's Claim Labels (the real runtime's outcome string may carry the target, the mock's does not); `REQ-1` item 1 gains
  the entry's bound state and binding line. Same-act check: no new surface (`corpus surfaces` PLAN-13 stays at 25 entries, unresolved 0). The core request is still drafted, not filed.

- 2026-12-14 — **Grilling session over the twelve staged specs and the parked PLAN-3; the operator: "all as proposed", then "all agreed".**
  Twenty-one decisions, written into the specs the same day: (Q1) PLAN-5 leaves the designer (`ProcessDesigner`, `BlockPalette`) and the plan's
  process tree to PLAN-13/14, which apply its list rule; (Q2) VA-20 (the designer's units) moves from PLAN-9 D4 into PLAN-14 D3 and PLAN-14 depends on
  nothing; (Q3) the running node's colour (DE-32) is PLAN-13 D4's alone, PLAN-11 D7 keeps DE-21 and the undefined `badge*` classes; (Q4) a list
  separator needs no contrast figure, the separation is structural, and only if the browser check still reads it weak a list-only `--color-divider`
  token; (Q5–Q7) PLAN-2's four decisions as proposed (`?`, `g`+rail digit, one setting, Escape one press, the advisory only on `:focus-visible`);
  (Q8) an Alt-only binding never fires in a text field (macOS Option composes `@`, `[`, `{`); (Q9) the designer binds no `Alt`+`←` (browser Back) and
  `F6` only if the browser delivers it; (Q10) the designer plans bind through PLAN-2's registry when it has landed, on the element otherwise;
  (Q11) PLAN-6's request to core is the orchestrator's, not a lane deliverable, and PLAN-6 has five deliverables; (Q12) the mark is machine-local;
  (Q13) PLAN-7: an epic's head counts `running` strictly, the other active states named beside it; (Q14) PLAN-4's offline notice as proposed, at the
  top of the content area; (Q15) PLAN-14's route `level` includes a read-only `compiled`; (Q16) PLAN-3 D4: the overview row menu's and the compact
  plan card's chat open the plan page with `chat=open`; (Q17) the appended deliverables of PLAN-7, 8, 9, 11 rewritten into the standard shape;
  (Q18) order — three chains: designer 13 → 14 → 15; keyboard 4 → 2; views 5 → 8 → 9 → 10 → 6 → 11; PLAN-7 beside PLAN-5; first wave PLAN-4, 5,
  7, 13; (Q19) PLAN-4, 5, 7 re-emitted with PLAN-13; (Q20) one ledger land; (Q21) the core request filed after the land — HELD at filing time
  because core's ledger worktree carried another session's in-flight land (PR #913) and three uncommitted paths of another epic.

- 2026-12-14 — **The grilling session's result verified** (the session's own land was PR #838, `d943f1b9`, merged before this check). A read-only leaf read the 21 decisions against the
  diff of the twelve specs and against the code on `main`; the orchestrator re-read the load-bearing points (`PlanView.svelte:2122` is the activity log's `tool-failed` marker, a tool-call
  row, not a task row; the Escape and modifier wording of PLAN-2) and ran the corpus reads: `lint-done-whens` 0 findings, `surfaces` unresolved 0 (no entry added or removed), `dependencies` 12
  admitted and PLAN-3 indeterminate (its old PLAN-135..194 declaration, parked), `enumerate` 13 rows and 13 specs, PLAN-6 five deliverables. Every Q1 to Q17 is realised in the diff and none
  contradicts its decision; no code claim is false; no major finding is left without an owner. **Corrected in the specs the same day (wording of Done-whens and stale text, no decision changed):**
  PLAN-2 D6 (the Escape check could only describe today; it now asserts one press after the fix, Q7) and D5 (an Alt-only binding never fires in a text field, the old "without a modifier" test
  was vacuous, Q8); PLAN-13 D3 (`Alt`+`O` fires from the rail and the outline and not in the text editor) and D4 (`Escape` goes back one step, the list rule of the plan's process tree, Q1) and
  Keys (no `F6` binding is built, the D6 browser check records it); PLAN-13/14/15 Keys (a global key through the registry, a widget key stays on the element, PLAN-2 D3's rule); PLAN-14 D1
  (`compiled` read-only is asserted), D4 (the block palette takes the list rule, it had no owner after PLAN-5 left the designer), the order sentence; PLAN-11 D7 (the scope of the undefined
  badge classes, the tone asserted by class or `role`); PLAN-9 D7 (the fold asserted by markup and the `<style>` source, not by 450 px in jsdom); PLAN-7 D1 (the other active states named).
  **Kept as findings, not changed:** PLAN-3 D4 still carries its old text under the header note that binds over it (parked, rewritten when unparked); PLAN-5's Deliverable 5 decides the list-only
  `--color-divider` token that Deliverable 2 documents (Q4: only if the browser check reads the separation weak); DE-32 is split between PLAN-11 (badge half) and PLAN-13 (running node) by
  wording; the chains of Q18 are enforced by the surface overlap only where files are shared (13, 14, 15 and the pairs 5 with 8, 9, 10, 11 do; 4 to 2, 8 to 9, 9 to 10 and 6 to 11 share
  under five code files and rest on the operator's launch order); Q8's macOS `Option` composition and the browsers' `F6` and `Alt`+`←` behaviour are not shown by reading.

- 2026-12-14 — **PLAN-6's request to core filed and landed** (the operator: "land the core-request, pull / rebase first if necessary"). Written as `ui-improvements-orchestrator-002` into core's
  `pm-mcp-core-closure` inbox (the precedent of `-001`; payload: the mark of a project and of an epic, letters, ten hue names, glyph name, machine-local, proposed and refused-with-alternatives by the
  runtime, the places it is set, the questions core's plan states; the field names are the clients' proposal and core owns the words, core's store schemas were not read). Core's ledger worktree
  was level with `origin/main` but its remote ledger branch carried four commits of another session and an open land PR (#914, green, not queued): the one commit was rebased onto that branch
  (no overlapping path, no force), pushed with `land snapshot --extend`, the PR's title and body updated to 15 paths over three epics (the closure epic's four commits, the architecture epic's
  `PLAN-AR-02` running record, the providers epic's standing rules s3, and this message), checks green, merged through the queue as `a62ec371` (#914), the worktree resynced. PLAN-6's verify-first clause
  now reads core's reply at its outline. `REQ-1` (the flow fields, DR-4) is still drafted, not filed.

- 2026-12-14 — **Second grilling session over the thirteen live specs (PLAN-2 to PLAN-15, PLAN-3 parked); the operator: "all as proposed, but" Q9, then "do as proposed".**
  Two read-only leaves read the facts at `main` `4c126e10`. Seventeen decisions, written into the specs the same day (not committed; the orchestrator lands them):
  (Q1) every plan its own port pair by `AGENTS.md`'s rule `20000 + 10 × NN` (the specs had twelve plans on `21930`/`21931`, and the first wave's four would have stopped each
  other: `global-setup.js:47-52` refuses a taken assigned port); (Q2) layout evidence: jsdom loads no component CSS and lays nothing out, so a MAJOR finding's geometry is asserted
  first-failing in Playwright (VA-17 in PLAN-9 D2, VA-25 in PLAN-10 D1, VA-29 in PLAN-10 D3), every other geometry claim by markup plus the `<style>` source through `stylesheetOf`
  and the browser check (a Standing Constraint in PLAN-5, 8, 9, 10; their Done-whens reworded); (Q3) PLAN-6: no client derives a mark the wire does not send (the rule is relative,
  a client mark would shift); the kind icon and no brackets meanwhile, the mock alone proposes and refuses; (Q4) PLAN-15 D1: the last validate request wins (sequence number), no
  quiet request for an unchanged text; (Q5) PLAN-13's _Open_ on a call switches state, PLAN-14 D1 makes it write `unit=` and `level=`; (Q6) PLAN-2's sweep moves only the designer's
  global keys, its skip link stands in `AppShell.svelte`; PLAN-7 D4 gains the Java skills; (Q7) PLAN-4's offline notice is `ErrorState` in `AppShell`'s notices slot, the kept keys
  renamed `web.stream.offline`/`.retry`; (Q8) PLAN-7 D3: the terminal derives the epic's running count from `epic.plans()`, no lead branch; (Q9, superseded by Q14-Q17) PLAN-6's
  ② Ready is `StartView`'s `start.ready`, the project's mark fields go into the project settings section; (Q10) PLAN-14 drops the plan node's _Open in the designer_: `ProcessNode`
  names no unit or level, asked as item 3 of `requests/REQ-1-core-flow-fields.md` (still drafted, not filed); (Q11) the designer's phone is the existing viewport switch
  (`max-width: 767px`), the three columns start at a `64rem` container, the drawer between; (Q12) PLAN-13 D4 rebuilds the process tree's leaf tasks (outline rows with
  `StatusLabel`, a count on the rail node) and takes their undefined badge classes, PLAN-11 D7 keeps `NodeNarrative` and `tool-failed`; (Q13) PLAN-3 stays parked with a
  re-grounding note (PLAN-260 shipped as #824, D3 is the entry result alone, `ChatPanel` has two users left); (Q14-Q17) **PLAN-16 staged**, _Epic settings…_ (see Queue
  annotations), approved component `EpicSettingsDialog`, web only (a terminal listing is register item E 7), the missing use case a lead at its landing. Corpus after the edits:
  `enumerate` 14 rows and 14 specs, `lint-done-whens` 0, `surfaces` unresolved 0, `dependencies` 12 admitted, PLAN-6 blocked on PLAN-16 (by design), PLAN-3 indeterminate (parked).
  The first wave stays PLAN-4, PLAN-5, PLAN-7, PLAN-13; PLAN-16 may run beside the view plans (one or two shared code files) and must ship before PLAN-6.

- 2026-12-14 — **The second grilling's result verified, corrected and landed.** A read-only leaf read the seventeen decisions and PLAN-16 against the diff and the code at `main` `4c126e10`;
  the orchestrator re-read the load-bearing points (`ErrorState.svelte:19-55`, `AppShell.svelte:72-78` and `routes/+layout.svelte:315`, `actions/byState.ts:733-751`, `EpicResource.java:50-68`,
  `AGENTS.md:15-17`, `global-setup.js:47-52`) and ran the corpus reads: `enumerate` 14 rows and 14 specs, `lint-done-whens` 0, `surfaces` unresolved 0, `dependencies` 12 admitted, PLAN-6 blocked
  on PLAN-16 by design and PLAN-3 indeterminate (parked), `spec-skills` emit_allowed for PLAN-16 and PLAN-7. Q1 (the ports) holds: fourteen plans, fourteen distinct pairs at `20000 + 10 x NN`,
  and a taken assigned port stops the suite. Q2, Q3, Q4, Q6, Q8, Q10 to Q13 are realised and their code claims hold. **Four majors the diff carried, corrected in the specs (premises made true,
  no decision overruled):** PLAN-16 D2/D3: the epic resource serves NO origin (so the dialog shows none today, an origin is a wire change and the operator's call), and the act row is built by
  `byState.ts`, where `actsFor` drops a table act the runtime does not offer (so an epic `settings` act needs the runtime or the mock to list it, or a client-only act: the plan stops and reports it at
  its outline; `byState.ts` and its test joined the surface; the act ids are `auto` and `common_files`); PLAN-4 D2 (Q7): `ErrorState` has no sentence prop, it draws title, fix and cause from an
  error code, and the notices slot is filled in `+layout.svelte` (the notice now passes the existing `network_offline` code or a new `common.error.stream_offline`, and the weight of the block is read
  in the browser check); PLAN-10 D5: a width and an aligned act row cannot be asserted in jsdom (now the `<style>` source and the browser check). **Minors fixed:** PLAN-13 D4's badge assertion scoped to
  the tree and the outline; PLAN-6's web fallback test moved from the Java-only D3 to D4, and a hypothesis added that the proposal has no wire field before a record exists; PLAN-2's surface
  names the designer files its sweep moves (overlap with PLAN-13, 14 and 15 stays at 2 to 3 code files); PLAN-14 D1's title says two ways in; the WS-03 charter rows of PLAN-6, 14 and 16.
  **Kept as findings:** Q9 is labelled "superseded" but its two facts (`start.ready`, the project's settings section) still stand in PLAN-6 D5; PLAN-13's side of Q5 (_Open_ on a call switches
  state) is not in the diff; PLAN-14 D1's level for a called unit is unspecified; line numbers `ProcessDesigner.svelte:278` (is 279-280) and `StatusCommand.java:623` in PLAN-7; the plan node's _Open in
  the designer_ now has REQ-1 item 3 as its only owner; PLAN-9 D3 and D4 and PLAN-8's top-bar height rest on the browser check alone. Not shown by reading: jsdom ignoring component CSS, `ErrorState`
  in a notice slot visually, the `64rem` drawer at 768 to 1023 px.

- 2026-12-14 — **`REQ-1` filed with core.** On the operator's word ("File the REQ-1 changes and land the pr") the request (the three asks: the transitions and entry bindings in the validate structure, the plan layout request of PLAN-V2-292, a plan node's unit and level) went to core's `pm-mcp-core-closure` inbox as `ui-improvements-orchestrator-003`, and landed in core as PR #922 (`412c3b39`). The land also carried core's pending architecture paths (the land verb's design). Core owns the wire names; the clients stage the follow-up plan (DR-4, and the plan node's _Open in the designer_) when core answers, and PLAN-13 draws the rail without edges until then.

- 2026-12-14 — **A fourth workstream, WS-04 (the terminal client's quality), and PLAN-17 staged.** On the operator's word ("create a new Claude Code only plan, similar like the already
  archived analysis ... a full assessment for pm-operator regarding implementation status (terminal, TUI), usability, shortcuts, autocomplete, how relevant the information being displayed is,
  whether the structure of information is correct / optimal ... a rigorous quality assessment ... the plan must walk me through the similar structured boards ... we must use the corresponding
  design skills"). Read before staging: the module is 136 main classes and 54,365 lines with 221 test files on JLine 4.5.0 and picocli; 28 design documents (status `AGREED`); the design states
  that `Tab` completes verbs, options, aspects, and ids of questions, projects and plans (`04-console.adoc:267`); the test layers include `ScreenCaptureIT` and `PtySession`, which the plan reuses
  to see the screens. **Choices made in the spec, not the operator's earlier words:** (1) a new workstream, because WS-03's charter puts the terminal out of scope; (2) the rigour is made
  concrete as one scorecard, screen by dimension, 0 to 4 with an evidence line in every cell, and twelve named tasks counted in keystrokes against the web's count where the web does the same
  task; (3) the boards are drawn on a character grid with a column and row ruler at 80, 120 and 200 and 24, 40 and 50, with the client's real palette and glyphs, in a dark and a light terminal,
  with a `NO_COLOR` and an ASCII variant, and the baseline drawn from real captures, so a board cannot cheat a width; (4) no design skill for a terminal is installed, so the plan uses
  `frontend-design`, `dataviz` and `a11y-enforcer:contrast` and `a11y-check` transposed to a grid, reads `theme-readability` and `ui-audit` (web tools) for what transposes, and states the gap in
  the document; (5) the terminal's Tab completion and the shell completion script of the non-console CLI are separate questions (the script is a hypothesis to confirm). The web registry's
  consistency with the terminal's keys goes to PLAN-2 as a fold. Not shown by reading: whether `ScreenCaptureIT` and the mock scenarios reach every state of the walk list, and whether a
  native binary can be built in the session (no `GRAALVM_HOME` known).

- 2026-12-14 — **PLAN-17 prepared and emitted.** On the operator's word ("prepare PLAN-17 and emit the claude code command"): the worktree `.plan/local/worktrees/17-terminal-quality-review` (branch
  `feature/17-terminal-quality-review`, from `origin/main` `65b6a045`, which carries the landed spec), `.plan/execute-script.py` copied in, `npm ci` in its `pm-web-e2e` for the boards' Playwright;
  ports `20170` and `20171` checked free. The row went `parked` to `launched` (the emit of a parked row is its unpark, as for PLAN-1 and PLAN-12) and is `running` only on the operator's word.
  It touches no source, so it overlaps nothing in flight.

- 2026-12-14 — **PLAN-17 landed (PR #847, `5d42fb7c`), analysed, and its twelve messages drained.** On the operator's word ("analyze landed (plan-17)"). The merge is the assessment
  `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (245 sections, 293 findings TE-01..TE-293: 1 blocker, 62 major, 184 minor, 46 polish; five alternatives; the operator's 16 decisions;
  the agreed design) and a README row. One read-only leaf read it on three layers against the code at `65b6a045`; the orchestrator re-read the points that change an action (the code side of the
  blocker, TE-16, TE-02, `NeedsOperatorKind`, `NeedsCommand`, the scorecard means, the TE-74/75 cite). Verdicts: layer 1 sound; layer 2 four minor gaps (boards and decisions not shown by reading);
  layer 3 nine minor defects, none of them in a finding a plan builds on without a correction. **The blocker is plausible by reading and not shown**: the mechanism is in the code
  (`bindSpec` hands picocli a `ListResourceBundle` subclass on every run, the `native` profile registers no bundle, no workflow builds the binary), the exit 1 itself is the session's own native run;
  so PLAN-18's first deliverable is a native test that must fail at the head. **Dispositions** (each with its decision line): messages 001..010 staged as PLAN-18..PLAN-27 (one plan per cluster,
  the cap of six respected, hard dependencies as the clusters' own order and the operator's decision 10); 011 folded into PLAN-2 Deliverable 1 (the terminal column of the keyboard table, the two
  intended differences), no surface added; 012 folded into PLAN-21 and PLAN-24 (13 need kinds, `Enter` runs `needsItemCommand`, `?r` named for an irreversible decision), no surface added. **Leftover rule:**
  the false clauses that touch a plan were folded into it (TE-16 into PLAN-20, TE-02 into PLAN-18, "18 kinds", the missing `needs --all` and the `⏸` width rule into PLAN-21); the scorecard
  means, the TE-74 cite and the "12 of 54" count stay in `landings/PLAN-17.md` (the PLAN-12 precedent: a December review is not edited by a plan). The row went `launched` to `shipped` (the operator
  never said `running`; the merge is the trace), `pr` 847 and the landing stamped, the pair archived. **A slip, recorded:** a status line of the decision log began with `emit-record:` and made
  `emit-state` read PLAN-18 and PLAN-21 as emitted; the log is append-only, so a retraction line follows it; PLAN-21 stays unemitted, and it shows as an outstanding emit until its row leaves `staged`.
- 2026-12-14 — **The third grill-run on the plans, verified and landed.** The operator's run edited 23 specs and added **PLAN-28** (`identity-marks-wire-and-choice`, WS-03): PLAN-6 was split, so PLAN-6 keeps
  the style guides, the two mark components, the tokens and the glyph set (three deliverables) and PLAN-28 takes the wire, the mock, the terminal, the places and the operator's choice (three deliverables, after
  PLAN-6, PLAN-16, PLAN-8 and PLAN-10, emitted only on core's answer to `ui-improvements-orchestrator-002`). PLAN-28's queue row was staged by the orchestrator (lane `runbook`). **The web chain is now hard-declared:**
  PLAN-5 → PLAN-8 → PLAN-9 → PLAN-10 → PLAN-6 → PLAN-11, with PLAN-13 and PLAN-14 after PLAN-5 (its list rule), PLAN-14 after PLAN-13, PLAN-15 after PLAN-13 and PLAN-14, PLAN-2 after PLAN-4 and the three
  designer plans. **Consequence for the first wave:** PLAN-13 was emitted beside PLAN-5 and now waits for PLAN-5 (`Depends on: PLAN-5`); PLAN-2 now waits for the designer plans. PLAN-8 states the list column's bound once
  in `navigation.adoc` for PLAN-9 to reuse; the two former last deliverables of PLAN-8 and PLAN-9 (DE-17, DE-30) were folded into PLAN-8 D4 and PLAN-9 D1 (both six now); PLAN-11 folded its D7 into D1 and D3.
  PLAN-18: the CI job is settled in the spec (see Open Defects A). PLAN-20: the consent withdrawal stays `consent:<kind>` and says it is machine-wide; a project-scoped form waits for a request to core that the orchestrator
  has not filed yet. PLAN-21 and PLAN-22 gained `Space` for folding, PLAN-22 and PLAN-23 the dependency on PLAN-21 and PLAN-26, and PLAN-23 the ownership of the hold-notice contract that PLAN-24 consumes. **Fixed by the orchestrator:** three `Depends on` declarations the
  corpus reader could not parse (PLAN-6 and PLAN-28 carried the words "depends on" in prose, PLAN-13 a parenthesis on the line) were reworded without changing their meaning, so PLAN-6, 13 and 28 read `blocked`, not `indeterminate`.
  `enumerate` 25 rows and 25 specs, `lint-done-whens` 0, `dependencies` 5 admitted (PLAN-4, 5, 7, 16, 18), 19 blocked, PLAN-3 indeterminate (parked), `surfaces` 25 declarative, one unresolved entry in PLAN-18 (a bare file name in prose, no effect).
  **Open for the operator:** the PLAN-21 band answer (Open Defects A); core's answer to `ui-improvements-orchestrator-002`, which PLAN-28 waits on; and whether the orchestrator files the consent request to core that PLAN-20 names.
  **Superseded in part by the fourth grill-run (next entry):** the PLAN-21 band answer is now stated in its Objective, and PLAN-20 no longer asks core (it files a leftover).
- 2026-12-15 — **The fourth grill-run on the plans, verified and landed.** The operator's run edited 22 specs (no spec added or removed). **First wave is now PLAN-4, PLAN-5 and PLAN-16, with PLAN-18 on the terminal side**
  (four plans, `N` = 4); it replaces "PLAN-4, 5, 7, 13" of 2026-12-14. PLAN-7 now has `Depends on: PLAN-5` and is the first of the serial web chain after the first wave (7, 8, 9, 10, 6, 11); PLAN-13 follows PLAN-5 and
  PLAN-11 follows PLAN-6, PLAN-10 and PLAN-13; PLAN-6 now also waits for PLAN-9. The earlier emit commands for PLAN-7 and PLAN-13 were never launched (the operator held every emit), so nothing has to be taken back.
  **Content changes read and accepted:** PLAN-4 gains a stream-only hook in the mock (`MockRuntimeEngine`) so the offline state can be checked without stopping the whole mock (which shows `UnreachableView`);
  PLAN-5 sets the separation by structure only, with no new token `--color-divider` and one stop number (90 files); PLAN-16's _Epic settings…_ is a client-only act (verified against the mock's epic acts and `EpicResource`)
  and adds nothing about the mark; PLAN-6 no longer writes the shared onboarding and starting-work documents (PLAN-28 owns the uniqueness and machine-local rules of the mark there) and names the 24 glyphs (`shell`,
  `lantern`, `kite` are the three that were "and three more"); PLAN-18's native job goes into a NEW workflow file `native-image.yml` (verified: all six existing workflows are plain callers of
  `cuioss/cuioss-organization` reusable workflows), a plain caller of `reusable-maven-integration-tests.yml` if that accepts a native profile, otherwise its own SHA-pinned steps, and the deliverables run in the order
  job, failing native IT, fix, guard; PLAN-20 builds the machine-wide consent text only and the project-scoped listing is a leftover (no request to core); PLAN-21 states the band answer as decided in its Objective and
  owns the text form of the scrollback needs list (TE-227, moved from PLAN-26); PLAN-27 waits for every terminal plan; every terminal plan carries a landing-report TE table; an either/or left to the lane takes the
  stated default and is filed by the orchestrator as a leftover (the lane does not stop for it).
  **Fixes by the orchestrator (wording only):** PLAN-7 (a parenthesis on the `Depends on` line), PLAN-13, PLAN-23 (two places) and PLAN-28 carried "depends on" in prose, so the corpus reader read them as
  unparseable and `corpus dependencies` would have refused to admit any of them; reworded without changing their meaning. PLAN-6 said the three glyph names were "added by the orchestrator"; the orchestrator did not add them, so it now says the fourth grill-run did.
  **Checks:** `enumerate` 25 rows and 25 specs, 0 orphans; `lint-done-whens` 0; `dependencies` 21 parsed, 4 none, 0 unreadable, 4 admitted (PLAN-4, 5, 16, 18), 20 blocked, PLAN-3 indeterminate (parked);
  `surfaces` 25 declarative, 0 indeterminate; four bare file names in prose do not resolve (PLAN-18 `integration-tests.yml`; PLAN-6 `brand-mark.svg`, `starting-work.adoc`, `starting-work-texts.adoc`), no effect on admission;
  ports `20020` to `20281` unique.
  **Decided by the operator, 2026-12-15:** the standing leftover rule (2026-12-13) holds: only a major, a false claim or a cannot-fail test becomes a leftover deliverable; minors stay in the landing record. The
  spec lines of PLAN-18, 21 and the other terminal plans that say "the orchestrator files it as a leftover" for an either/or item are therefore read as: the lane takes the stated default and records the choice in
  the landing report; the orchestrator files a leftover only if the item is a major, a false claim or a cannot-fail test. A new grill-round follows; the spec lines are left to it.
  **Open:** core's answer to `ui-improvements-orchestrator-002` (PLAN-28 waits) and to `-003` (REQ-1, the client plan of cluster DR-4).
- 2026-12-15 — **The fifth grill-run on the plans (several sessions), verified and landed.** 24 specs edited and one added. **PLAN-29** (`terminal-overview-rows-minors`, WS-04, five deliverables, lane `runbook`) was split
  off PLAN-21 (TE-61, TE-72, TE-73, TE-74, TE-76); the grill-run named it `PLAN-21b`, which is not a plan id of the grammar (a letter after the digits), so the orchestrator assigned **PLAN-29** (ports `20290`/`20291` by
  the `20000 + 10 × NN` rule, as the spec itself asked), renamed the file and every citation, and staged its queue row. **The declared edges are now hard and longer:** PLAN-8 after 4, 5, 7; PLAN-9 after 5, 8; PLAN-10 after
  5, 9; PLAN-13 after 5, 9; PLAN-14 after 5, 8, 9, 13; PLAN-15 after 9, 13, 14; PLAN-2 after 4, 8, 13, 14, 15; PLAN-6 after 5, 8, 9, 10; PLAN-11 after 6, 10, 13; PLAN-28 also after PLAN-21 (the terminal overview it prints
  into); PLAN-21 after 18, 19, 20, 26; PLAN-26 after 18, 19, 20 **and the web plan PLAN-11**; PLAN-27 after every terminal plan including PLAN-29. **Consequence:** PLAN-26 waits for PLAN-11, PLAN-11 for PLAN-6, and PLAN-21,
  22, 23, 24, 25, 27 and 29 wait for PLAN-26, so the terminal chain from PLAN-21 on sits behind the whole web chain (the spec of PLAN-26 notes it: PLAN-6's merge waits for the operator's release). Only PLAN-18, 19 and 20
  are free of the web chain. The first wave is unchanged: PLAN-4, 5, 16 and PLAN-18 are admitted, nothing else. **Leftover rule:** the "files it as a leftover" lines are gone from the specs, so the standing rule holds.
  **Fixes by the orchestrator (wording only):** five `Depends on` lines with a parenthesis (PLAN-2, 14, 15, 28, 29) moved the parenthesis to a following bullet; "depends on" in prose (PLAN-5, 7, 8, 11, 14, 18, 20, 21, 23, 26,
  27, 28) was reworded to "follows" and the backticked label ("`Depends on` edge") to "dependency edge", because the corpus reader read 15 specs as unparseable and `corpus dependencies` would have admitted none of them.
  **Checks:** `enumerate` 26 rows and 26 specs, 0 orphans; `lint-done-whens` 0; `dependencies` 22 parsed, 4 none, 0 unreadable, 4 admitted (PLAN-4, 5, 16, 18), 21 blocked, PLAN-3 indeterminate (parked); `surfaces` 26
  declarative, 0 indeterminate, 37 bare file names in prose that do not resolve (no effect on admission); `compact` both invariants ok; ports unique and equal to the rule. PLAN-5 names a conditional **PLAN-5b** (staged
  only if Deliverable 4 stops short of the views at 90 files): it gets the next free number when it is staged, not the letter.
  **Open for the operator:** the terminal chain behind the web chain (above): lift the edge PLAN-26 → PLAN-11 if the terminal should not wait for the web release; two drafts the grill-run left unsent in `.plan/temp/`
  (`draft-core-correction-ui-improvements-orchestrator-002.md`, `draft-web-hold-kind-rename.md`): nothing goes off the machine without the operator's word.

## Open Defects

> **Carried from `ui-improvements`, 2026-12-12.** The source is the Open Defects and Watches of that epic as they stood at its close, in
> full at `.plan/orchestrator/ui-improvements/history.md` (the section "Close 2026-12-12"); the numbers below are that epic's Open Defect
> numbers. The register was classified by reading, not re-read at HEAD item by item: **re-ground an item before staging it**. Items closed
> by PLAN-261, the last plan of the old epic, are not listed (see its landing record `landings/PLAN-261.md` there).

**A. The operator's decisions (a design or a convention to choose; no plan can start before it).**

- **PLAN-21 (2026-12-14, from message `claude-terminal-review-004` and its addendum `-012`): a band longer than the screen.** The agreed overview has four bands; what happens when one holds more rows than
  the screen (twenty running plans at 80×24): the row limit per band, a `N more` row, the heading and count kept visible, and how the rest is reached. Not decided by the operator in PLAN-17's rounds.
  PLAN-21 is held, not emitted, until it is answered; the answer is written into PLAN-21's Objective.
  **Update (the third grill-run, 2026-12-14):** PLAN-21 Deliverable 1 builds the answer (a row budget of at least 3 rows per band, one `N more` row, `Enter` on it opens the band as a full-screen list level,
  `Esc` returns), but its text then said "as decided in the Objective" and the Objective did not state it.
  **Closed (the fourth grill-run, 2026-12-15):** the Objective now carries "A band longer than the screen (decided)" with that answer and the arithmetic at 80×24. PLAN-21 is no longer held for it.
- **PLAN-18's CI job and GraalVM (2026-12-14):** the job is the operator's decision of 2026-12-14; its shape depends on whether `.github/workflows/integration-tests.yml` is a call of the organisation's
  reusable workflow (then a parameter of `.github/project.yml` or a job of this repository), and a GraalVM 25 installation must exist on the machine of the run (`GRAALVM_HOME` was empty in the orchestrator's shell).
  Both are checked by the lane at outline and reported if they fail; neither is decided here.
  **Settled in the spec (the third grill-run, 2026-12-14):** the job is a job of this repository's own workflow that sets up GraalVM 25 with a full-SHA-pinned `graalvm/setup-graalvm` and runs
  `./mvnw verify -Pnative,integration-tests`; the spec records that the operator authorised it; the plan no longer stops for a missing local GraalVM. Still a lane check at outline: the workflow's shape and the runner's limits.
  **Settled further (the fourth grill-run, 2026-12-15):** the job is a NEW file `.github/workflows/native-image.yml` (`integration-tests.yml` is not edited); the lane reads the inputs of the reusable workflow at its pinned SHA and uses it if it takes a native profile, else the file carries its own SHA-pinned steps, recorded as an exception.

- F5a (the activity link event) and F5d (title or id) of the terminal client's verification, OD 26.
- The page-header convention of the design AsciiDoc (68 validator errors in 17 of 26 files under `doc/design/web-app`; the finding's reason that the
  documents "do not carry them by their own convention" is wrong either way), OD 38.
- The three terminal client record items that wait for a person (`CLI-VD-V-07`, `CLI-UX-V-07`, `CLI-CC-V-07`), `CLI-CC-V-03` (a same-age run),
  the three stale capture sets (row 69 unproven), OD 28 and 31.
- The priority and the split of L3-12: about 380 literals whose German subcommand option texts are English, OD 30.
- The held-place design of the terminal client's `StartChatDative` (PLAN-140 L3-6) and the mock chat whose proposal is an `answer`
  (PLAN-140 L3-4, a mock change), OD 22.
- `VD-V-07`, `VD-V-10`, `T1-T5` (a second person and a `visual.spec.js` spec exception), OD 39.
- PLAN-24 D4 and D5: the sibling checkouts' lane runs from `briefs/PLAN-24-d4-plan-marshall-documentation.md` and
  `briefs/PLAN-24-d5-pm-mcp-core.md` of the old epic, and the ADR 003 sources still unnamed (Codex narrower-entry reopen, deny-read glob
  snapshot, legacy `sandbox_mode`, seccomp/MXC and protected paths, the manifest's `workspace-write` clause), OD 21.
- Filing the request for the lane's skill-load probe to plan-marshall (the operator's act), OD 2.
- **The ended chat's placement (PLAN-260, landed 2026-12-12, `9bdd56e9`, #824).** The ended work's chat is mounted inline in the object's panel
  (`WorkControlPanel.svelte`), while `doc/design/web-app/chat.adoc:38-41` says a chat is a side column and "never a panel above or inside" the object.
  Decide: amend the design to allow the ended chat inside the panel, or move it into the column. PLAN-3 D4 (the two new places and the end of
  `ChatPanel`) is held by the same decision.

**B. Product work in the web app (a plan after the operator picks it).**

- `UX-P-06` (a digit shortcut in `DecisionView`), `UX-P-08` (`project_not_found` for a project in the address), `UX-P-03` (`OverviewView` and
  `OnboardingView` import no template), OD 38; `UX-V-08` and `UC-V-06`, OD 20.
- The two majors of PLAN-226 (a false "only exception path" claim; a z-index allowlist that leaves tests unable to fail): no owner, the wait
  for PLAN-74 is over, OD 9.
- PLAN-243's D6: the browser clause is not met (the `running-work` fixture has no scroll, the column is `display: none` at 390 px) and the guards
  are thin; PLAN-239's L3-1 and the residue of PLAN-249 (X1, Settings `max-width`; D3 and D4 browser clauses unevidenced), OD 16, 18, 23.
- `CC-V-02` (six phases drawn in `PhaseLabel.svelte:7-14`, the design names seven with `phase.name.sanity-check`) and `CC-V-04` (tab titles
  show plan and epic ids, `routes.ts:280-288`), OD 19.
- The terminal client: `RowLayout.cut` pinned by explorer tests only (if PLAN-261 did not take it), PLAN-233 L3-1 (`CleanupCommand.java:1098-1105`
  pads and wraps nothing), PLAN-101 two LOW defects, PLAN-191 one German word, OD 12 and 24.
- **PLAN-259 residue (landed 2026-12-12, `eeff0250`, #823; record `landings/PLAN-259.md` of the old epic, in `history.md` after its close).**
  Seven converted elements with no test that fails when the conversion is mutated, and the evidence the spec named and the lane did not produce:
  `NavRail.svelte:175` language toggle `onclick`, `:186` rail theme choice and `ThemeChoice` `legendHidden`, `:190` rail toggle `onclick`,
  `ProcessDesigner.svelte:1307` gutter line (`tabindex=-1`, click, classes), `:1394` `data-dsl-token` on the icon field,
  `ProjectExplorerView.svelte:1433` ended-row click, `SettingsView.svelte:1278` rename `aria-label`; plus the `TextArea` `onkeyup` prop with no test.
  Design record: `components.adoc` omits the operator's RadioGroup-row decision for the rail theme choice, `TextArea` `onkeyup`, `Link` `class`
  pass-through and `ThemeChoice` `legendHidden`. Two props leak to existing callers: the `RadioGroup` label focus ring (`RadioGroup.svelte:251`)
  and the `Button` boxed class merge (`Button.svelte:53`). Layer-3 minors L3-1 to L3-9 of that record (duplicate brand rule, `Link` rest-prop order,
  `TextField` dropped class, bare `Button` ignoring `icon`, unscoped `:global` field rules, `look="bare"` satisfying the lint nominally, the
  `OverviewFullScreenTest` 15 s deadline and the `AnswerChatTest` silent 10 s latch timeout).
- **PLAN-260 residue (landed 2026-12-12, `9bdd56e9`, #824; record `landings/PLAN-260.md` of the old epic).** Two tests that cannot fail for the change:
  `WorkControlPanel.test.ts:1527` (the base's `getEndedChat` issued the same GET) and `EpicView.test.ts:1784,1830` (the live chat already carries
  `testid="chat"`); the accept test has no "card gone" assertion. Dead: the `chatNoticeIsInfo` branch (`WorkControlPanel.svelte:121,1270-1273`);
  `getEndedChat`, `acceptFollowUp`, `endedChatPath`, `normaliseFollowUp` in `api/client.ts` until PLAN-3 D4. Design record and wording:
  `components-chat.adoc:58` omits `acceptLabel`, `rejectLabel`, `followUpProject` of `ProposalCard`/`ChatTranscript`; the discard of a follow-up is worded
  `start.decomposition.discard` against the design's _Reject_ (`chat.adoc:148`) and now POSTs `proposal/reject`; focus does not return after a chat opened by
  `?chat=open` (`Chat.svelte:484`); the stale "follow-up card" comments at `PlanView.svelte:206,349`; `Chat.test.ts:298` (one collapsed line), the doubled
  `archive` JSDoc (`store.ts:47,310`); the redundant `proposalAcceptLabel` prop. Spec lessons: D3's literal "`acceptFollowUp` was called" cannot hold under D2,
  and D1's "name the option for what it means" contradicts its own red-at-base Done-when.

**C. Checks a mock cannot show (a mock or corpus decision first).**

- `UX-P-04`, `UX-P-07`, `UX-P-10` (open because a check is `not verified` against the mock), OD 38.
- The running-work mock has no `GET /system` (PLAN-26 follow-up), `StandardScenariosTest` pins six scenarios (the mock corpus is the operator's
  decision), OD 23 and the watches.
- The paused-plan line of the terminal client against the real daemon: PLAN-258 removed the client's override on the runtime's specification;
  the mock now models the claim, so this repository's tests cannot detect a divergence. Closes when `pm-e2e` in `plan-marshall-mcp` shows the
  line or when core's PLAN-CL-77 lands (Watch of 2026-12-12).
- PLAN-259's rendered checks (none was produced by the lane): the rail, the bottom bar, the palette, the strip, the plan tree, the explorer's ended
  list and setting field, the device rename and the designer at 320, 768 and 1280 px, `en` and `de`, light and dark; the collapsed 64 px rail with
  three labelled theme rows; the rail toggle glyph (16 px to 20 px); the place dialog's card grid; the designer gutter's cost with several hundred
  `Button` instances per keystroke.
- PLAN-260: whether the real runtime takes a turn on an ended subject's chat and opens `POST …/chat` for it (the lane read the mock only), and whether
  a chat in state `ended` plus a send opens a second chat (`store.ts:814,929`). Closes with a `pm-e2e` check or the engine's answer (core inbox item
  `ui-improvements-orchestrator-001`, item 1).

**D. Deferred audit plans (named, never staged).** N10 chat residue (with PLAN-194's mock chat minors), N12 accessible names, N14 conformance,
`web-dialog-native`, the Svelte 5 migration, the dates plan, OD 11. Raw `<button>`, `<input>` residue after PLAN-259 is read by the
`VD-V-06` rewording if that was not done by PLAN-261.

**E. Small items with no owner, left as they are until a plan touches them (re-read at the next cleanup of this epic).** OD 12 (PLAN-227 mixed
`style` attribute false negative; PLAN-136 L3-3/L3-9, L3-5/L3-6, L3-7/L3-10; PLAN-200 C7; `chrome.spec.js:31` and a valid `-Pe2e` run on fresh
state; `EpicViewFullScreenTest` flakes on `main` CI), OD 13, OD 5 (PLAN-225, 220, 133, 134, 138, 219 residues), the "held live" lists of
both sections, and the nine retire proposals and 22 text corrections the cleanup of 2026-12-12 left to the next cleanup (its decision log
line and § Decisions 2026-12-12 in the old epic). From PLAN-259: `vocabularyLint.test.ts:677` ratchets over the real tree against an empty
baseline and so no longer proves the scanner saw files, and `npm run lint` runs the vocabulary lint without `--error` (`package.json:25`), so only the
vitest ratchet fails on a raw element; deliverable 2 of PLAN-259 named e2e specs `shell`, `theme` and `command-palette` that do not exist (the
drivers are in `chrome.spec.js`).
From the closing epic's last landing and its handle-open (2026-12-13, inbox messages `ui-improvements-orchestrator-003` and `-004`, leads, not re-read here;
none is a major, a false claim or a cannot-fail test, so none is a deliverable): (1) `doc/claude_review/cross-cutting/plan.adoc:17-20,53-55` still names
`text-guard-baseline.json`, a file that does not exist — fold into the next documentation plan that touches `doc/claude_review/cross-cutting/`; (2) the
plan level's footer is defined twice, `TuiKeyRegistry.java:660-669` and `PlanViewLevel.java:221`, documented in `15-overview.adoc:363-375` — fold into
the next plan that changes the terminal's footer; (3) `pm-api` branch coverage is recorded below the gate (0.72 to 0.73 against 0.80, old OD 4 (c),
PLAN-159), in THIS repository and not owed to the engine, not re-measured: re-measure with `./mvnw verify -Pcoverage -pl pm-api -am` before staging, and it belongs with the
held `pm-api-test-residue` family; (4) the `|Key |English |German` tables are still in 34 files under `doc/design` (ADR 002 bounds the conversion),
`needs-and-find` is not converted, and `VoiceInput` is documented in `doc/design/web-app` but built nowhere in `pm-web-app/src` (old OD 25, PLAN-63; documents
only); (5) `pm-web-e2e/tests/brand-s12-screenshots.spec.js` is skipped unless `PM_E2E_BRAND_SHOTS=1` and fails 16 of 17 cases with it per
`verify-web-design-system.adoc:168,276-281` (old OD 27 R-1, PLAN-253): repair or delete, not run at HEAD; (6) `Toast.svelte` has no caller in the app, only its test
and `routes/dev/components/+page.svelte` (info, checked). (7) A terminal listing of an epic's settings: PLAN-16 builds the web's _Epic settings…_ only, the terminal keeps setting the same values through its epic commands (the operator, 2026-12-14, grilling Q16). Stale in section B: "`RowLayout.cut` pinned by explorer tests only" — PLAN-261 D4 took the
`index == 0` path; the `index > 0` keep path is Deliverable 5 of PLAN-7. `CC-V-04` (tab titles show ids) may be out of date, `namedTitle` in `routes.ts:215-275` uses names:
re-ground it before staging; PLAN-8 Deliverable 1 cross-references it.

**F. Owned outside this repository (leads, never staged here).** OD 1 (the harness gap: `total_tokens` and `plugin_version` unknown on opencode and
antigravity; recurred on PLAN-258), OD 3 (plan-marshall's runbook lane, review gate and lessons), OD 4 (the engine, the documentation and the
daemon: `pm-mcpd` items 1 to 7, the chat contract gaps of brief Part A and Part B, the epic resource's running count), OD 10 (PLAN-71, a gate
that blocks emission on a corroborated HOLD), the build-server hang in the `pm-mock-runtime` surefire fork (PLAN-75).

## Watches

- The inbox message of the Audit Notary plan `plan-12-keyboard-shortcuts` reported a plan that had not landed: when its landing reaches that
  project's epic (`ui-extensibility`), re-read PLAN-2's four defaults against what shipped there. Trigger: any message from that sender, or the
  operator's word.
- The `pm-mcpd` answer to the three chat questions of WS-01 — trigger: core's inbox drain of `ui-improvements-orchestrator-001`, or a message from
  the daemon's owner. Re-check at every `analyze`.
- Core's chat engine plans (`pm-mcp-core-closure` PLAN-CL-75 to CL-79: engine, subjects and transcripts, plan revision, reply stream, context)
  — trigger: any landing of them; CL-76 deliverable 5 owns the `follow_up` outcome of `start.open`.
- The watches carried from the old epic stay in its record (`history.md`, "Close 2026-12-12"): `executor-skew` answers `could_not_check` on
  opencode, the build-server bare-`mvn` note, the Sonar credential that cannot transition an issue, `PM_OPERATOR_DEV_ALLOW_AGENT` and the
  proof-of-presence parts (owner PLAN-24), the opencode token and version gap. All are owned outside this repository.
<!-- end-condense-generation: 1 -->

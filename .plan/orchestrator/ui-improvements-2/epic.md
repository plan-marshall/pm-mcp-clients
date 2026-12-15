# Epic: UI improvements, second iteration: the held chat places and the carried open issues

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

- PLAN-1 (Claude Code only): unparked and emitted 2026-12-13 on the operator's word, shipped 2026-12-13 as PR #829 (`7741bacd`), landing record `landings/PLAN-1.md`, pair archived. history.md:45-47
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
- PLAN-12 (Claude Code only designer re-design review, no plan-marshall): shipped 2026-12-13 as PR #836 (`f98fb91f`, `doc/claude_review/ux/designer-redesign-2026-12.adoc`; 33 findings DE-01..DE-33, decisions OP-1..OP-7b); its six inbox messages were drained into PLAN-13 D2/D3 and `requests/REQ-1-core-flow-fields.md`; the session worktree and branch were removed; completely landed, `landings/PLAN-12.md`, pair archived. history.md:69-85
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

- PLAN-17 (Claude Code only assessment of `pm-operator` with boards, no source changed): shipped 2026-12-14 as PR #847, `landings/PLAN-17.md`, pair archived; its findings are staged as PLAN-18..27 (live, below). history.md:109-115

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
  **Decided 2026-12-15 (the operator, at `handle-open`): the edge PLAN-26 → PLAN-11 is lifted** (see the entry of that run). Open: the terminal chain behind the web chain (above): lift the edge PLAN-26 → PLAN-11 if the terminal should not wait for the web release; two drafts the grill-run left unsent in `.plan/temp/`
  (`draft-core-correction-ui-improvements-orchestrator-002.md`, `draft-web-hold-kind-rename.md`): nothing goes off the machine without the operator's word.
  **Decided 2026-12-15 (the operator, at `handle-open`): the core correction is sent** (core inbox message `ui-improvements-orchestrator-004`, merged in core as PR 956, `4b207866`); the web hold-kind rename draft stays unsent.
- 2026-12-15 — **`handle-open` run (the operator's word: cleanup, condense, handle-open, land).** Threshold 69 (the knob), nothing passed per run. Inventory of 28 items: 21 Open Defect entries, 4 Watches, 3 open questions of `## Decisions`; the two closed digests written by the condense are not items. One read-only analysis leaf proposed; the orchestrator re-read every load-bearing claim of the items below. **Decided (4, none is a plan staging):** CC-V-04 closed by #794 (`d33b9f17`), confidence 88; the two majors of PLAN-226 qualify as a leftover deliverable, follow-up named PLAN-7, confidence 85; `UX-P-06` owned by PLAN-2, confidence 85; the `RowLayout.cut` part owned by PLAN-7 Deliverable 5, confidence 85. The question of the fourth grill-run was already marked superseded in part (its PLAN-21 and PLAN-20 parts); nothing new was written for it. **Left to the operator (23, put one per turn):** the leaf's leads that could not be settled by reading (F5a and F5d are findable in no document; the page-header convention is a real choice between 17 files and the validator; the held-place design; the ended chat's placement; the two checks that need a person; the mock's `/system`; the browser checks; the three chat questions; the unsent drafts to core) and the one question the operator owns (the edge PLAN-26 → PLAN-11). **Leads to keep, not decided:** the Audit Notary plan of Watch 1 has landed (`ab45d158`, #150, an ancestor of that repository's main), so the watch's trigger fired and PLAN-2's two lines saying it "had NOT landed" are stale (a follow-up of PLAN-2's outline, not read here); `WorkControlPanel.svelte:121` assigns `chatNoticeIsInfo` only `false`, so the info branch at `:1270-1273` is dead (PLAN-3 Deliverable 4 owns the client helpers). **Restart:** the readiness verdict stays `not_ready` for two reasons, the uncommitted ledger paths (this landing) and one queued inbox message of the data-contracts analysis (`pm-operator config check`, a code follow-up the register of WS-02 carries until the operator makes it a plan; the drain is `analyze`'s).
- 2026-12-15 — **The operator lifts the edge PLAN-26 → PLAN-11 (item 1 of the `handle-open` turns).** "lift it", after the orchestrator recommended it at confidence 60. PLAN-26 now declares PLAN-18, PLAN-19 and PLAN-20 only; its German section states the rule set in full (du-imperative, Task = Aufgabe, Finding = Befund, Role = Rolle, runtime text labelled as the runtime's) and the lane reads PLAN-11's text only if it has landed; PLAN-11's order line and the WS-04 row follow. **Consequence:** the terminal chain (PLAN-21, 22, 23, 24, 25, 27, 29) no longer waits for the web chain or for PLAN-6's release; the first terminal wave after PLAN-18 is PLAN-19 and PLAN-20, then PLAN-26. PLAN-26 and PLAN-11 share six message catalogues, so the overlap gate decides whether they run at once. The lift needs no landing of its own: it rides with the next ledger landing. No plan was staged or emitted.
- 2026-12-15 — **`handle-open`, second pass: the operator chose to have the capped items re-read** ("2", after the orchestrator named why most items stay open: a claim not re-read caps the confidence at the threshold). Re-read by the orchestrator at HEAD: F5a and F5d (source found in the old epic's records, still the operator's design lines), the seven converted elements (three have no test, a leftover-class item for PLAN-7's eighth slot), the PLAN-260 dead code (confirmed, a minor, stays in the record), the Audit Notary watch (trigger fired, `ab45d158`). **Not decidable by reading:** the browser clauses of PLAN-243, the rendered checks of PLAN-259 and PLAN-260 (they need a running app), the two cannot-fail tests of PLAN-260 (they need a run at the base), the `CleanupCommand` L3-1 (the item line is still `String.format`-padded, but the wrapping of the cleanup screens that landed with #714 was not shown to cover it). **Count:** of the 28 items, 6 decided or marked superseded in the first pass and by the lifted edge, 3 more decided in part now, 19 left to the operator (F5a and F5d among them, re-grounded but still a design choice; the unsent correction to core is another).
- 2026-12-15 — **The operator sends the correction to core (item 2 of the `handle-open` turns).** "1" (send now), after the orchestrator recommended it at confidence 55. Filed as `ui-improvements-orchestrator-004` in the `pm-mcp-core-closure` inbox of core (kind `finding`, the same envelope as -002 and -003; the draft's `kind=info` is not in the validator's vocabulary and its `re=` header moved into the first body line). It corrects three statements of `-002`: the plan that builds against core's reply is PLAN-28 Deliverable 1, not PLAN-6 (PLAN-6 is not held); the terminal only prints the mark and choosing it is web-only; a restore of a taken pair uses the item-7 refusal. Filed from a clean worktree of core's `main` (core's shared ledger worktree held another session's uncommitted changes), one file, PR 956 with `skip-bot-review`, checks green, merged through the queue as `4b207866`; the temporary worktree and branch were removed. Core's answers to `-002` and `-003` are still awaited, and PLAN-28 Deliverable 1 still waits for the `-002` answer.

- 2026-12-15 — **The operator decides F5a and F5d as one rule (item 3 of the `handle-open` turns).** "11", read by the orchestrator as a doubled "1" and confirmed with "1", after the recommendation of option 1 at confidence 45 (the old design conflict of F5d could not be re-shown at HEAD). The rule: a plan is shown by its title, the id in brackets only where two entries share a title; a link event prints what the link does and the target's title. **Consequence:** one deliverable, not yet staged; PLAN-21 and PLAN-22 are full (six), PLAN-29 has a sixth slot, or a new plan, chosen on staging. Nothing was edited in any spec.

- 2026-12-15 — **The operator decides the page-header convention (item 4 of the `handle-open` turns).** "2": the 17 files under `doc/design/web-app` are fixed to the validator, not the validator to the files (the orchestrator had recommended the opposite at confidence 50, on the fact that all 26 files carry one identical header; the operator's decision stands). The rule that produces the 68 errors was not read; the orchestrator also wrote in the question that PLAN-6, PLAN-11 and PLAN-13 touch these documents, and a re-read of the specs shows ten plans name them by path (PLAN-2, 4, 5, 6, 8, 9, 13, 14, 15, 28), PLAN-11 not among them. **Consequence:** one follow-up, not staged: read the rule, then a trivial documentation PR with `skip-bot-review` if the fix is mechanical, else one deliverable; the landing stays the operator's.

- 2026-12-15 — **The operator decides the ended chat's placement (item 5 of the `handle-open` turns).** "1": the code follows the design. The ended work's chat leaves the inline mount in `WorkControlPanel.svelte` (`:1235-1250`) and goes into the side column; `chat.adoc` § Placement stays. Re-read before the question: both places were as the old record says, and PLAN-3's own decision of 2026-12-14 already holds that the plan page has no inline chat. **Consequence:** one deliverable on PLAN-3, not yet written into its spec (it is parked; the spec is edited when the operator unparks it or on a word); its D4 no longer waits for this question.

- 2026-12-15 — **The operator keeps the three terminal checks as acceptance checks (item 6 of the `handle-open` turns).** "1": `CLI-VD-V-07` (the customer-fit review of the overview and the plan view), `CLI-UX-V-07` (the first-time walk) and `CLI-CC-V-07` (the `q` line and two `start.sh` runs) stay open in the register, listed in the report when the terminal chain has landed; the operator gate (`PM-SEC-3`) keeps an agent from running them. No plan, no spec edit. `CLI-CC-V-03` and the three stale capture sets stay open.

- 2026-12-15 — **The operator splits L3-12 into its own plan (item 7 of the `handle-open` turns).** "1": the German `--help` option texts (about 380 literals by the old record, not recounted) become one terminal plan after PLAN-26 at low priority; PLAN-26 deliverable 4 keeps only the English placeholder descriptions. Not staged; one plan per request, so it is staged on the operator's word.

- 2026-12-15 — **The operator decides L3-6; L3-4's mock part found stale (item 8 of the `handle-open` turns).** "1": the held prompt of the terminal's start chat is printed again when a reply ends. The orchestrator read the mock itself: a decision's chat already proposes an `answer`, so the old need for a mock change falls. **Consequence:** one deliverable (the rule in `28-chat.adoc` and its test) not yet staged; PLAN-29 has the room; no spec edited.

- 2026-12-15 — **The operator sequences the three web checks (item 9 of the `handle-open` turns).** "1": `VD-V-10` and T1-T5 stay the operator's acceptance checks at the end of the web chain, listed in the report then; the `VD-V-07` visual-regression spec is one deliverable after the web chain, so that its baselines are the final screens. Nothing staged, no spec edited.

- 2026-12-15 — **The operator authorizes the two sibling documentation edits (item 10 of the `handle-open` turns).** "2" (have the orchestrator make them), then, after the orchestrator named that its rule is never to implement, "you are authorized to do the changes". The orchestrator took that as a one-off exception for these two specification edits and for nothing else; it opened PR 254 in `plan-marshall-documentation` and PR 961 in `pm-mcp-core` from clean worktrees of their `origin/main`, ran the repository's link check (0 broken links), removed its scratch worktrees and branches, and merged nothing at that time (both were merged later the same day on the operator's word "land all your changes": PR 961 as `b3e1e298`, PR 254 as `74af9083`; the documentation repository's CI helper is not configured, so PR 254 and PR 255 were merged with `gh pr merge`). A stray worktree it created by mistake inside `plan-marshall-documentation` (a command without a path) was removed at once; the repository was clean afterwards. **Consequence:** the old epic's D4 and D5 briefs are done and merged; the five ADR 003 sources stay unnamed.

- 2026-12-15 — **The skill-load probe request is filed (item 11 of the `handle-open` turns).** "3" (the orchestrator files it); the orchestrator drafted it and asked before posting, because the first channel it found was a public issue tracker; the operator redirected it to the `lessons-routing` inbox of plan-marshall, to be pulled first and landed. Filed as `ui-improvements-orchestrator-001` (a candidate lesson: a lane probes `Skills:` lines only and gives no evidence that standing-constraint skills were loaded; asks for a lane-start probe or a `landing-check` key), merged as PR 2134 (`1fa0247a`) from a clean worktree of `origin/main`, removed afterwards. Nothing else was sent.

- 2026-12-15 — **The operator keeps the design's seven phases (item 13 of the `handle-open` turns).** "1": `CC-V-02` and `UC-V-06` are one question; the mock gets a scenario with `sanity-check`, and the web app and the terminal get the display key `phase.name.sanity-check`. **Consequence:** deliverables recorded, none staged. Three terminal candidates (F5a with F5d, L3-6, this key) compete for PLAN-29's one free slot: a new small terminal plan is the likely home, staged only on the operator's word (one plan per request).

- 2026-12-15 — **The operator moves only the onboarding onto a page template (item 14 of the `handle-open` turns).** "1": `UX-P-03`. `OnboardingView` goes onto the wizard template; `OverviewView` (Running work) stays a plain view by design and the proposal is amended once to name it as the one exception. **Consequence:** one web deliverable and one documentation line, recorded only, no plan chosen (PLAN-8 is full at six; PLAN-10 touches `OverviewView`).

- 2026-12-15 — **The operator lets the staged browser checks carry the old browser clauses (item 15 of the `handle-open` turns).** "1": the running work at 390 px is PLAN-9 Deliverable 4, the Settings tabs PLAN-9 Deliverable 5, the rest PLAN-10 Deliverable 6; the Layout-evidence rule of 2026-12-14 stands (Playwright only for a MAJOR finding). **Consequence:** nothing staged, no spec edited; X1 and the D3 and D4 clauses of the old epic stay one open note, to be re-grounded at PLAN-10's browser check (decided in part).

- 2026-12-15 — **The operator closes the small terminal leftovers (item 16 of the `handle-open` turns).** "1": PLAN-101's two LOW defects and PLAN-191's German word are closed (the code is gone, the clients agree); the `CleanupCommand` item-line wrap (L3-1) becomes one named finding of PLAN-25 Deliverable 4. **Consequence:** recorded only, no spec edited, nothing staged.

- 2026-12-15 — **The operator settles the three checks "not verified against the mock" (item 17 of the `handle-open` turns).** "1": `UX-P-10` is closed (its mock gap is stale, the designer's jump to a finding's line is tested); `UX-P-04` gets one web deliverable (a guard that a destructive act is never red at rest); the Back at step 2 of the start wizard (`UX-P-07`) is an acceptance check of the operator at the end of the web chain, and whether the runtime contract should offer a `back` link is a question for the next request to core. **Consequence:** recorded only, nothing staged, nothing sent.

- 2026-12-15 — **The operator closes the running-work mock's missing `GET /system` as by design (item 18 of the `handle-open` turns).** "1": the System screens have their own scenario, no failing consumer is shown, the pin of six scenarios stays. **Consequence:** nothing built or staged; a later plan adds the endpoint only when it names a consumer.

- 2026-12-15 — **The operator makes PLAN-259's rendered checks one acceptance sweep (item 19 of the `handle-open` turns).** "1": one sweep of the operator at the end of the web chain, beside `VD-V-10` and T1-T5, at the widths the staged checks use; the gutter's cost is one measurement in it. **Consequence:** recorded only, nothing staged. The orchestrator settled PLAN-260's two runtime questions itself (confidence 72): they stay a watch on core's answer.

- 2026-12-15 — **The operator has the chat questions filed, and the start wizard's `back` question with them (item 20 of the `handle-open` turns, the last of the original eight).** "1": prepare the questions; then the operator's rule: where there is an orchestrator use its inbox, where there is none add the request to the doc directory like the other requests. The three chat questions were already filed that way (`plan-marshall-mcp` #135, `plan-marshall-documentation` #239). **Consequence:** the new `back` question is core's inbox message `ui-improvements-orchestrator-005` (core PR 965) and an entry S-1 in `plan-marshall-documentation`'s `doc/input_from_clients.adoc` (landed as PR 255, `e3c46a1e`); the web hold-kind rename draft stays unsent (a change of this repository, not a request).

- 2026-12-15 — **The integrity hold is renamed in code; the hold-kind precondition is met in part, and answers to the clients' requests arrived.** On the operator's word ("1": one change across the shared contract) the orchestrator made the rename as a one-off exception, from a clean worktree: pull request #860, merged as `144405f9` (52 files; `HoldKind`, `NeedsOperatorKind` and `EventKind` read `integrity_pause` as `integrity_hold` and write only the new name; catalogue keys and texts, operator, mock runtime, web app and end-to-end test follow; pre-commit gate green, Playwright 326 passed, Sonar 0 new issues). It is task 7 of the work package `harness-decision-log-hold-names`, which the design settles: `waiver` and `waits_for_you` keep their names (`needs-and-find.adoc#reasons`; `pm-api` normalises the specification's two spellings), so the earlier plan texts that also renamed those two in the web app (PLAN-21, PLAN-23 D6) differ from the design. `overdue` and `bundle_drift` were not added. **Open question of the operator:** whether `waiver` and `waits_for_you` should follow the specification's `waiver_request` and `operator_wait` after all (the design says no); PLAN-23 D6 still adds `overdue`; `bundle_drift` has no owner. The four precondition lines (PLAN-21, 23, 24, 29) carry the status. **Arrived while landing:** the inbox message `doc-review-2026-12-15-002` (kind `finding`, from the documentation orchestrator; `pm-mcp-clients` main `9e195d7b`, #862) answers the four requests: C-1 (the applied follow-up names its `entry_id`; PLAN-3 D3 and PLAN-24), C-2 (the setup has no chat of its own, it is the workspace decision's chat; PLAN-3 D1), C-3 (the chat addresses of the draft, the register and the item; PLAN-3 D2 and D4), S-1 (`start.sources` offers `back` to `start.choose`, no plan owns the web start wizard's steps). It is queued and not drained: draining is `analyze`'s job and waits for the operator's word; its answers live in specifications that the message says are in the merge queue (pm-mcp-core#973, pm-mcp-clients#861, plan-marshall-documentation#257) and are to be re-read once they show merged.

## Open Defects

> **Carried from `ui-improvements`, 2026-12-12.** The source is the Open Defects and Watches of that epic as they stood at its close, in
> full at `.plan/orchestrator/ui-improvements/history.md` (the section "Close 2026-12-12"); the numbers below are that epic's Open Defect
> numbers. The register was classified by reading, not re-read at HEAD item by item: **re-ground an item before staging it**. Items closed
> by PLAN-261, the last plan of the old epic, are not listed (see its landing record `landings/PLAN-261.md` there).
> [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]

**A. The operator's decisions (a design or a convention to choose; no plan can start before it).**

- **PLAN-21, a band longer than the screen: decided.** A row budget of at least 3 per band, one `N more` row, `Enter` on it opens the band as a full-screen list level, `Esc` returns; stated in PLAN-21's Objective (the fourth grill-run, 2026-12-15); PLAN-21 is no longer held for it. history.md:382-387
- **PLAN-18's CI job and GraalVM: settled in the spec.** A NEW `.github/workflows/native-image.yml` (`integration-tests.yml` is not edited), GraalVM 25 through a full-SHA-pinned `graalvm/setup-graalvm`, `./mvnw verify -Pnative,integration-tests`; the plan no longer stops for a missing local GraalVM. The cleanup of 2026-12-15 re-read the reusable `reusable-maven-integration-tests.yml` at its pinned SHA `62f33838` (v0.47.0): it has no GraalVM setup input, so the job carries its own SHA-pinned steps, which is the spec's documented exception. Still a lane check at outline: the runner's limits. history.md:388-393

- F5a (the activity link event) and F5d (title or id) of the terminal client's verification, OD 26.
  [re-grounded 2026-12-15 (handle-open, the orchestrator, confidence 85 over the threshold 69): F5a is the activity link `submit:TASK-003` and F5d the title or id rule, both findings of the old epic's terminal verification and left out of its fix plan on purpose as design lines for the operator (the old epic's landing records, `.plan/archived-orchestrators/ui-improvements/landings/`, lines 46 and 50 of the two files that name them); **decided 2026-12-15 (the operator, at `handle-open`, "1" after the orchestrator recommended it at confidence 45): one rule for both.** A plan is shown by its title, and the id is added in brackets only where two entries share a title; a link event prints what the link does and the target's title, not the relation word and the id. Plan consequence: one deliverable on the terminal surface (the activity screen `WorkerActivityLevel.java` and the plan lines of the views); PLAN-21 and PLAN-22 are at the cap of six, PLAN-29 holds five, so the sixth slot of PLAN-29 or a new plan takes it, chosen when it is staged; recorded only, no spec edited and nothing staged. The conflict between the old design lines was not re-shown at HEAD (`texts-and-languages.adoc` is gone), so the outline of the owning plan re-reads `04-console.adoc` and `16-plan-view.adoc` and fixes the wording to the rule]
  [keep: open_item — decided 2026-12-15, the one deliverable it leaves is not staged yet]
- The page-header convention of the design AsciiDoc (68 validator errors in 17 of 26 files under `doc/design/web-app`; the finding's reason that the
  documents "do not carry them by their own convention" is wrong either way), OD 38.
  [decided 2026-12-15 (the operator, at `handle-open`, "2", against the orchestrator's recommendation of option 1 at confidence 50): the 17 files are fixed to satisfy the validator; the validator rule stays. The rule behind the 68 errors was not read yet: the first step is a read-only read of it, then either a trivial documentation PR with `skip-bot-review` (if the fix is mechanical) or one deliverable. Ten staged plans name documents under `doc/design/web-app` (PLAN-2, 4, 5, 6, 8, 9, 13, 14, 15, 28), so the fix is sequenced or merged with care, and doc-only overlap never blocks. Nothing staged, no spec edited]
  [keep: open_item — decided 2026-12-15, the fix is not made yet]
- The three terminal client record items that wait for a person (`CLI-VD-V-07`, `CLI-UX-V-07`, `CLI-CC-V-07`), `CLI-CC-V-03` (a same-age run),
  the three stale capture sets (row 69 unproven), OD 28 and 31.
  [decided in part 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 60): the three record items stay open as the operator's acceptance checks at the end of the terminal chain, and the report lists them once that wave has landed; no plan is staged, because a walk is a person's act. `CLI-CC-V-03` and the three stale capture sets are not part of this decision and stay open]
  [keep: open_item — decided in part 2026-12-15, the three checks wait for a person]
- The priority and the split of L3-12: about 380 literals whose German subcommand option texts are English, OD 30.
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 50): its own plan after PLAN-26, low priority; PLAN-26 keeps the English placeholder `--help` descriptions of TE-265 and does not take the German option texts. The count of about 380 is the old record's and was not recounted. Plan consequence: one terminal plan, named here and not staged; it gets its number when the operator says to stage it]
  [keep: open_item — decided 2026-12-15, the plan it leaves is not staged yet]
- The held-place design of the terminal client's `StartChatDative` (PLAN-140 L3-6) and the mock chat whose proposal is an `answer`
  (PLAN-140 L3-4, a mock change), OD 22.
  [decided in part 2026-12-15 (handle-open): **L3-4's mock part is stale**: `ChatScripts.java:163-176` already makes `ProposalKind.ANSWER` ("Answer with option B.") in a decision's chat, so no mock change is needed (the orchestrator re-read it, confidence 80); what the terminal does with that proposal was not shown. **L3-6 decided by the operator ("1", the orchestrator's recommendation at confidence 55): the held prompt is printed again once a reply ends**, as after `?` and after a refusal in `03-dialogues.adoc`; plan consequence: one deliverable, the rule in `28-chat.adoc` plus its test, on a terminal plan with room (PLAN-29 holds five of six; PLAN-22 is full); recorded only, no spec edited, nothing staged]
  [keep: open_item — decided in part 2026-12-15, the one deliverable it leaves is not staged yet]
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
- `VD-V-07`, `VD-V-10`, `T1-T5` (a second person and a `visual.spec.js` spec exception), OD 39.
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 55): `VD-V-10` (the review by eye with a person who has not seen the app) and the UX targets T1-T5 (the task test with a person) stay open as the operator's acceptance checks at the end of the web chain, and the report lists them then. `VD-V-07` (the `pm-web-e2e/tests/visual.spec.js` regression spec, which does not exist) becomes one deliverable after the web chain has landed, so that its baselines show the final screens; named here, not staged, no spec edited. The orchestrator did not find a visual spec in `pm-web-e2e/tests`]
  [keep: open_item — decided 2026-12-15, the checks wait for a person and the spec for the end of the web chain]
- PLAN-24 D4 and D5: the sibling checkouts' lane runs from `briefs/PLAN-24-d4-plan-marshall-documentation.md` and
  `briefs/PLAN-24-d5-pm-mcp-core.md` of the old epic, and the ADR 003 sources still unnamed (Codex narrower-entry reopen, deny-read glob
  snapshot, legacy `sandbox_mode`, seccomp/MXC and protected paths, the manifest's `workspace-write` clause), OD 21.
  [decided in part 2026-12-15 (the operator, at `handle-open`, "2" then "you are authorized to do the changes"): **the two documentation edits are made by the orchestrator as a one-off exception** to its rule of never implementing; the exception covers these two specification edits only. Both targets were re-read at `origin/main` and were not done. **D4:** `plan-marshall-documentation` PR 254 (`L-1` reduced to device roles with its anchor kept, `PM-SEC-3` and its requirement lines, the risk row, the roadmap line, the runtime-model and web-server lines; link check `BROKEN LINKS 0`). **D5:** `pm-mcp-core` PR 961 (the confinement page's read-set paragraph names the boundary and links the decision record; link check `BROKEN LINKS 0`). Both merged on the operator's word (PR 961 as `b3e1e298`, PR 254 as `74af9083`). **Still open:** the five ADR 003 sources that are still unnamed were not touched]
  [keep: open_item — decided in part 2026-12-15, the two pull requests wait for the operator's merge and the ADR 003 sources stay unnamed]
- Filing the request for the lane's skill-load probe to plan-marshall (the operator's act), OD 2.
  [decided 2026-12-15 (the operator, at `handle-open`, "3" and then "no issue at the tracker but at the lessons-routing inbox: pull first and land"): **filed**, as the candidate lesson `ui-improvements-orchestrator-001` in the `lessons-routing` inbox of plan-marshall (envelope `kind=candidate-lesson`, no epic or project names in the text because the repository is public), merged as PR 2134 (`1fa0247a`, skip-bot-review, checks green, merge queue). The owner is the runbook lane; its answer, if any, comes through the lessons routing]
  [keep: open_item — filed 2026-12-15, plan-marshall's answer is awaited]
- **The ended chat's placement (PLAN-260, landed 2026-12-12, `9bdd56e9`, #824).** The ended work's chat is mounted inline in the object's panel
  (`WorkControlPanel.svelte`), while `doc/design/web-app/chat.adoc:38-41` says a chat is a side column and "never a panel above or inside" the object.
  Decide: amend the design to allow the ended chat inside the panel, or move it into the column. PLAN-3 D4 (the two new places and the end of
  `ChatPanel`) is held by the same decision.
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 55): the code follows the design; the ended work's chat moves into the side column like every other chat, and `chat.adoc` stays as it is. This is consistent with the operator's decision of 2026-12-14 recorded in PLAN-3 (no inline chat). Plan consequence: one deliverable on PLAN-3 (4 deliverables, parked, so it has room), which also frees the part of its D4 that this question held; recorded only, PLAN-3's spec is not edited and nothing is staged]
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]

**B. Product work in the web app (a plan after the operator picks it).**

- `UX-P-06` (a digit shortcut in `DecisionView`), `UX-P-08` (`project_not_found` for a project in the address), `UX-P-03` (`OverviewView` and
  `OnboardingView` import no template), OD 38; `UX-V-08` and `UC-V-06`, OD 20.
  [decided 2026-12-15 (handle-open, the orchestrator, confidence 85 over the threshold 69): `UX-P-06` is owned by PLAN-2 (its Objective names it as still open and the registry builds the digit shortcut); `UX-P-03`, `UX-P-08`, `UX-V-08` and `UC-V-06` stay with the operator]
  [decided in part 2026-12-15 (handle-open, the orchestrator, second look, confidence 80, re-read in the code): **`UX-P-08` is met**: `ProjectExplorerView.svelte:1264` draws `ErrorState` with `code="project_not_found"` for an address the loaded list does not hold, and `ProjectExplorerView.test.ts:631-641` pins the heading "There is no such project" with the code only under Details; closed. **`UX-V-08` follows PLAN-2**: its failure is the digit keys `1` and `2` that decide nothing, which is the shortcut PLAN-2 builds (the same cause as `UX-P-06`); re-verify the check when PLAN-2 has landed. `UX-P-03` and `UC-V-06` stay with the operator (the second together with `CC-V-02`: six phases in the mock scenarios, the design names seven)]
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 55), for `UX-P-03`: `OnboardingView` moves onto the wizard template (`WizardPage`), as the proposal's own table says for the machine onboarding; `OverviewView` (Running work) stays on no template by design, because the proposal names no template for it, and `doc/claude_review/ux/proposals.adoc` is amended once to name that one exception and why. Plan consequence, recorded only and not staged: one web deliverable (the move) and one documentation line (the amendment) on a web plan with room; PLAN-8 is full at six, PLAN-10 touches `OverviewView` for the row work, so the plan is chosen when it is staged]
  [keep: open_item — the web part is a deliverable recorded only, not yet on a plan; the plan is chosen when it is staged (handle-open 2026-12-15)]
- The two majors of PLAN-226 (a false "only exception path" claim; a z-index allowlist that leaves tests unable to fail): no owner, the wait
  for PLAN-74 is over, OD 9.
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
  [decided 2026-12-15 (handle-open, the orchestrator, confidence 85 over the threshold 69): both parts are still true at HEAD (`stylelint.config.js:7-9` calls the disable path "the only exception path" while `ignoreFiles` at `:40` is a second; `tokens.test.ts:51` is an empty allowlist, so the loop at `:842-850` and the per-entry body at `:919-934` cannot fail) and both are the kind the leftover rule admits; follow-up named: one deliverable of PLAN-7 (6 of 8 used), on the operator's word; no spec was edited]
- PLAN-243's D6: the browser clause is not met (the `running-work` fixture has no scroll, the column is `display: none` at 390 px) and the guards
  are thin; PLAN-239's L3-1 and the residue of PLAN-249 (X1, Settings `max-width`; D3 and D4 browser clauses unevidenced), OD 16, 18, 23.
  [decided in part 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 60), for the browser clauses: the staged browser checks carry them. The D6 clause (running work at 390 px) lives in PLAN-9 Deliverable 4 (the list of `OverviewView` itself, not the hidden column), the Settings tabs at 390 px in PLAN-9 Deliverable 5, and the other places in PLAN-10 Deliverable 6 (six row views, Settings and the plan settings dialog at 1440, 1024 and 390 px, `en` and `de`, light and dark); the standing rule of 2026-12-14 (Layout evidence) applies, so geometry is asserted in Playwright only for a MAJOR finding. Nothing is staged and no spec is edited. **Stays open as one note:** X1 and the D3 and D4 clauses (findable in no document, not read); re-ground them at PLAN-10's browser check. The `CleanupCommand` L3-1 of this entry is a separate item of the terminal client and is not decided here]
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
- `CC-V-02` (six phases drawn in `PhaseLabel.svelte:7-14`, the design names seven with `phase.name.sanity-check`) and `CC-V-04` (tab titles
  show plan and epic ids, `routes.ts:280-288`), OD 19.
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 65), for `CC-V-02` and `UC-V-06` together: the design stands with seven phases, since core's specification names `sanity-check` as a phase of the lifecycle (read in part: the hypermedia format, the optional `sanity-check.pmwf`). The mock gets a scenario that carries the seventh phase, and both clients get the display key `phase.name.sanity-check` in English and German (the web client names it by its raw title today, `processNode.test.ts:115-116,224-230`; `PhaseLabel.svelte:7-14` draws six; the terminal side was not read). Plan consequence, recorded only and not staged: one web deliverable and one mock deliverable on plans with room (PLAN-8 is full at six), and one terminal deliverable; the terminal ones fit a new small terminal plan together with the two other terminal deliverables decided today (F5a with F5d, and the held prompt of L3-6), because PLAN-29 has one free slot for three candidates]
  [decided 2026-12-15 (handle-open, the orchestrator, confidence 88 over the threshold 69): CC-V-04 is closed, the tab titles name the plan and the epic by title (`routes.ts:257-276`, `planTitle`, `epicTitle`; #794, `d33b9f17`, an ancestor of HEAD); CC-V-02 stays open (`PhaseLabel.svelte:7-14` draws six phases, `texts-and-languages.adoc:150` names seven)]
- The terminal client: `RowLayout.cut` pinned by explorer tests only (if PLAN-261 did not take it), PLAN-233 L3-1 (`CleanupCommand.java:1098-1105`
  pads and wraps nothing), PLAN-101 two LOW defects, PLAN-191 one German word, OD 12 and 24.
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
  [decided 2026-12-15 (handle-open, the orchestrator, confidence 85 over the threshold 69): the `RowLayout.cut` part is owned by PLAN-7 Deliverable 5 (the `index > 0` keep path, `RowLayout.java:535-542`; the `index == 0` path landed with #827); the `CleanupCommand` L3-1 part and the PLAN-101 and PLAN-191 parts stay open]
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 60), for the three remaining parts: **PLAN-101's two LOW defects are closed**, the named code is gone at HEAD (`chatBusyId` is found nowhere in `pm-web-app/src`, nor are the focus selector's omitted patterns; the replacing code was not read). **PLAN-191's German word is closed**: the two clients agree, `overview.epic.waits.held` reads "wartet: aufgehalten" and "zurückgehalten" is found in no source; the short forms of `held` ("angehalten", "gehalten") stay for PLAN-11's German sweep. **L3-1 becomes one named finding of PLAN-25 Deliverable 4**: the cleanup item line (`CleanupCommand.java:1097-1105`, fixed `String.format` columns) wraps at the 80-column width, proved by a capture test; PLAN-25's own rule (re-read each finding at the head) applies. Plan consequence, recorded only: one line item in the existing list of D4, no new deliverable, no spec edited]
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
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
  [decided in part 2026-12-15 (handle-open, the orchestrator, confidence 78 over the threshold 69): re-read at HEAD, three of the seven converted elements have no test at all: the rail's language toggle and rail toggle (`NavRail.test.ts` never clicks them, its `onToggle` is a no-op) and `data-dsl-token` (no hit in `ProcessDesigner.test.ts`); that is the kind the leftover rule admits; follow-up named: PLAN-7, the eighth and last slot (the PLAN-226 majors take the seventh), on the operator's word, the lane re-reads the other four elements at its outline; the design-record omissions and the layer-3 minors stay in the record]
- **PLAN-260 residue (landed 2026-12-12, `9bdd56e9`, #824; record `landings/PLAN-260.md` of the old epic).** Two tests that cannot fail for the change:
  `WorkControlPanel.test.ts:1527` (the base's `getEndedChat` issued the same GET) and `EpicView.test.ts:1784,1830` (the live chat already carries
  `testid="chat"`); the accept test has no "card gone" assertion. Dead: the `chatNoticeIsInfo` branch (`WorkControlPanel.svelte:121,1270-1273`);
  `getEndedChat`, `acceptFollowUp`, `endedChatPath`, `normaliseFollowUp` in `api/client.ts` until PLAN-3 D4. Design record and wording:
  `components-chat.adoc:58` omits `acceptLabel`, `rejectLabel`, `followUpProject` of `ProposalCard`/`ChatTranscript`; the discard of a follow-up is worded
  `start.decomposition.discard` against the design's _Reject_ (`chat.adoc:148`) and now POSTs `proposal/reject`; focus does not return after a chat opened by
  `?chat=open` (`Chat.svelte:484`); the stale "follow-up card" comments at `PlanView.svelte:206,349`; `Chat.test.ts:298` (one collapsed line), the doubled
  `archive` JSDoc (`store.ts:47,310`); the redundant `proposalAcceptLabel` prop. Spec lessons: D3's literal "`acceptFollowUp` was called" cannot hold under D2,
  and D1's "name the option for what it means" contradicts its own red-at-base Done-when.
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
  [decided in part 2026-12-15 (handle-open, the orchestrator, confidence 85 over the threshold 69): the dead parts are confirmed at HEAD (`chatNoticeIsInfo` is only ever assigned `false`, `WorkControlPanel.svelte:121,778-853`, so the branch at `:1270-1273` never runs; `getEndedChat`, `acceptFollowUp`, `endedChatPath` and `normaliseFollowUp` have no caller outside `client.ts`), a minor under the leftover rule, so it stays in the record and PLAN-3 Deliverable 4 owns the helpers; the two cannot-fail tests need a run at the base and stay open]

**C. Checks a mock cannot show (a mock or corpus decision first).**

- `UX-P-04`, `UX-P-07`, `UX-P-10` (open because a check is `not verified` against the mock), OD 38.
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 60), read in the code: **`UX-P-10` is closed**, its mock gap is stale (`DesignerRegistry.validate` returns findings with line numbers, and `designer.spec.js:176` tests the jump to a finding's line). **`UX-P-04`: one web deliverable**, recorded only: an assertion that a destructive act is never red at rest (the danger-at-rest clause of `UX-V-05`; `theme-readability.spec.js` carries none), a missing guard and not a mock limit; the plan is chosen when it is staged, on the operator's word. **`UX-P-07`: the Back at step 2 of the start wizard becomes an acceptance check of the operator at the end of the web chain** (with `VD-V-10` and T1-T5), because the recipe choice and the sources step offer no `back` link (`start.spec.js:89-92`); whether the runtime contract should offer one is a question for core, to go into the next request to core, not sent]
  [keep: open_item — the danger-at-rest guard is a deliverable recorded only, not yet on a plan, and the question about the Back link is not yet sent to core (handle-open 2026-12-15)]
- The running-work mock has no `GET /system` (PLAN-26 follow-up), `StandardScenariosTest` pins six scenarios (the mock corpus is the operator's
  decision), OD 23 and the watches.
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 55): closed as by design. `running-work.json` holds no `GET /api/v1/system`, but the System screens have their own scenario (`reports-and-system.json`, 20 system entries, among them `GET /api/v1/system` and `/system/cleanup`), no failing consumer is shown, and the pin of six scenarios (`StandardScenariosTest:71-74`) stays untouched. A later plan adds the endpoint to `running-work` only when it names a consumer that needs it. Nothing is built or staged]
- The paused-plan line of the terminal client against the real daemon: PLAN-258 removed the client's override on the runtime's specification;
  the mock now models the claim, so this repository's tests cannot detect a divergence. Closes when `pm-e2e` in `plan-marshall-mcp` shows the
  line or when core's PLAN-CL-77 lands (Watch of 2026-12-12).
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
  [decided 2026-12-15 (handle-open, the orchestrator, confidence 75 over the threshold 69; not put to the operator, nothing to decide): the item stays a watch with its own trigger. Core's PLAN-CL-77 (`chat-plan-revision`) is still `staged` in core's `pm-mcp-core-closure` queue at `origin/main` (read 2026-12-15) and its spec builds the pause and resumption of a plan while a proposal window is open, the state the terminal's paused-plan line shows; the item closes when that plan lands or when `pm-e2e` shows the line. Re-read core's landing then. Nothing is sent or staged]
- PLAN-259's rendered checks (none was produced by the lane): the rail, the bottom bar, the palette, the strip, the plan tree, the explorer's ended
  list and setting field, the device rename and the designer at 320, 768 and 1280 px, `en` and `de`, light and dark; the collapsed 64 px rail with
  three labelled theme rows; the rail toggle glyph (16 px to 20 px); the place dialog's card grid; the designer gutter's cost with several hundred
  `Button` instances per keystroke.
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 60): one acceptance sweep of the operator at the end of the web chain, listed beside `VD-V-10` and T1-T5. It covers the places of this entry at the widths the staged checks use (1440, 1024 and 390 px, `en` and `de`, light and dark); the designer's places are read from the browser checks of PLAN-13, PLAN-14 and PLAN-15 as they land, the top bar from PLAN-4, the shell from PLAN-8, the row views and Settings from PLAN-10; the gutter's cost with several hundred `Button` instances per keystroke is one measurement in the sweep. Nothing is staged and no spec is edited]
- PLAN-260: whether the real runtime takes a turn on an ended subject's chat and opens `POST …/chat` for it (the lane read the mock only), and whether
  a chat in state `ended` plus a send opens a second chat (`store.ts:814,929`). Closes with a `pm-e2e` check or the engine's answer (core inbox item
  `ui-improvements-orchestrator-001`, item 1).
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
  [decided 2026-12-15 (handle-open, the orchestrator, confidence 72 over the threshold 69; not put to the operator, nothing to decide): the item stays a watch on core's answer. The question was filed in core's message `ui-improvements-orchestrator-001`, which core has drained and archived (read at core's `origin/main`, 2026-12-15); the answer comes with core's chat-engine plans (PLAN-CL-75 running, 76 to 79 staged) or with a `pm-e2e` check. Nothing is sent or staged]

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
  [decided in part 2026-12-15 (handle-open, the orchestrator, confidence 85 over the threshold 69): the trigger has fired, the Audit Notary plan landed as `ab45d158` (#150, 2026-12-13, an ancestor of that repository's main; its landing record is `.plan/orchestrator/ui-extensibility/landings/PLAN-12.md` there); the watch stays open until PLAN-2's four defaults are re-read against it, which is named in PLAN-2's Objective note (corrected the same day)]
- The `pm-mcpd` answer to the three chat questions of WS-01 — trigger: core's inbox drain of `ui-improvements-orchestrator-001`, or a message from
  the daemon's owner. Re-check at every `analyze`.
  [decided 2026-12-15 (the operator, at `handle-open`, "1", the orchestrator's recommendation at confidence 55; corrected the same day after the operator's word "if there is an orchestrator, use an inbox, if not, add it directly to the doc directory, like the other requests"): the trigger half-fired (core drained and archived `ui-improvements-orchestrator-001`, no reply reached this ledger) and core's specification at `origin/main` (`d12a504cb`) answers neither of the two questions that belong to the daemon's owner (the setup run's chat subject; the wire address of the draft's and the review's chats). **They are already filed**, as C-1 to C-3 of `doc/input_from_clients.adoc` in `plan-marshall-mcp` (#135) and in `plan-marshall-documentation` (#239), the two repositories without an orchestrator; the orchestrator's first finding that no channel existed looked for a ledger only and was wrong, and the draft `draft-daemon-owner-chat-routes.md` is redundant. **The new question, the `back` act of the start steps, is filed**: as core's inbox message `ui-improvements-orchestrator-005` (core PR 965, merged as `b3acf43e`, `skip-bot-review`; core has an orchestrator) and, as entry S-1 of `doc/input_from_clients.adoc` in `plan-marshall-documentation` (no orchestrator there; first left uncommitted by the operator's word, then landed on the operator's word as PR 255, `e3c46a1e`). The watch now awaits the answers of the daemon owner (C-2, C-3) and core (`-001`, `-005`). **Answered the same day** by the inbox message `doc-review-2026-12-15-002` (C-1, C-2, C-3, S-1; queued, not yet analysed): the watch closes with its analysis]
  [keep: open_item — the daemon owner's answer is awaited and the two drafts are unsent; the watch stays until an answer arrives (handle-open 2026-12-15)]
- Core's chat engine plans (`pm-mcp-core-closure` PLAN-CL-75 to CL-79: engine, subjects and transcripts, plan revision, reply stream, context)
  — trigger: any landing of them; CL-76 deliverable 5 owns the `follow_up` outcome of `start.open`.
  [keep: open_item — carried from the old epic `ui-improvements`: its plan ids belong to that epic and have no row in this ledger, and the item is still open; re-ground it before staging (cleanup 2026-12-15)]
- The watches carried from the old epic stay in its record (`history.md`, "Close 2026-12-12"): `executor-skew` answers `could_not_check` on
  opencode, the build-server bare-`mvn` note, the Sonar credential that cannot transition an issue, `PM_OPERATOR_DEV_ALLOW_AGENT` and the
  proof-of-presence parts (owner PLAN-24), the opencode token and version gap. All are owned outside this repository.
<!-- condensed: history.md -->

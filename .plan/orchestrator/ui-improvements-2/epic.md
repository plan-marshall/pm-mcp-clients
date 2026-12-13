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

- PLAN-1 — Claude Code only (decision 2026-12-13): the row's `lane` is not meaningful. It was `parked` so `next` would not pick it; **unparked and
  emitted the same day on the operator's word** ("emit the command for plan-01 (unpark therefore)"): the row was `launched`, and is `running` since the operator's confirmation the same day. Worktree `.plan/local/worktrees/1-ui-visual-assessment`, branch `feature/1-ui-visual-assessment` from `origin/main`
  `1d1e0295`, with `.plan/execute-script.py` copied in. Transition to `shipped` through `analyze` when its landing message arrives.
- PLAN-2, PLAN-4, PLAN-5 — staged 2026-12-13, lane `runbook`. PLAN-2 holds four operator decisions as defaults (see its spec) and is not to be
  emitted before the operator has seen them. PLAN-2 and PLAN-4 both edit `doc/design/web-app/README.adoc`; PLAN-2 and PLAN-5 both touch
  `DecisionView.svelte` and `SettingsView.svelte`; PLAN-5 and parked PLAN-3 share five view files (`EpicView`, `EpicDecompositionView`,
  `DecompositionReviewView`, `StartView`, `DecisionView`).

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

## Open Defects

> **Carried from `ui-improvements`, 2026-12-12.** The source is the Open Defects and Watches of that epic as they stood at its close, in
> full at `.plan/orchestrator/ui-improvements/history.md` (the section "Close 2026-12-12"); the numbers below are that epic's Open Defect
> numbers. The register was classified by reading, not re-read at HEAD item by item: **re-ground an item before staging it**. Items closed
> by PLAN-261, the last plan of the old epic, are not listed (see its landing record `landings/PLAN-261.md` there).

**A. The operator's decisions (a design or a convention to choose; no plan can start before it).**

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

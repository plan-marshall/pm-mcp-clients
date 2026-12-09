# PLAN-65: Verify the Web Work Views

epic: ui-improvements
workstream: WS-03

> Staged VERIFICATION plan — it runs checks and records results; it fixes nothing.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE, stays `parked`; unpark after the running PLAN-192, 204, 213 and 216 have merged (and ideally after 207 and 209, which change the rail and bar). The PLAN-62 gate is gone (shipped #610); PLAN-85 is needed only for the browser tab.
> - Check texts that are stale against the reworked views: UX-V-09 ("columns align at 1440 px") contradicts the running PLAN-216, which DROPS the column alignment: reword or it fails by design; UX-V-11 ("project overflow", "epic waits since"), UC-V-08 ("epic waits since") and UX-V-01 against `shared/project-explorer.adoc`, `epic-view.adoc`, `navigation.adoc`. UC-V-06: six phases against seven (expect a `fail`). UC-V-08's read-only chat clause: `Chat` is mounted in no view today (PLAN-192 mounts it on the plan and epic pages; ended work waits for PLAN-193): `not verified`. UX-V-12 browser tab: `not verified` until PLAN-85.
> - Keep as one plan (docs only, 18 verdicts reviewable in one document). Hand-off to the runbook lane; validators in place of `doc-review`; the `-Pe2e` clauses read `npm run test:theme`.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped. Stays `parked` until PLAN-204 and PLAN-209 land (the cleanup note's "192, 204, 213, 216" reduces to those two; 192 #700, 213 #699, 216 #695 shipped). Check texts to reword before unparking:
>
> - UX-V-07 "the Settings tab replaces the modal" is contradicted: plan tabs are `process`, `intent`, `changes` (`routes.ts:115`) and plan settings stay a dialogue (`WorkControlPanel.svelte:1218`, `PlanSettingsModal`). UX-V-09 "columns align at 1440 px": PLAN-216 dropped the plan-row column alignment. UX-V-11: release and unenrol live in the project's Setup tab (`project-explorer.adoc:108,112-115`); "epic waits show since" is now rendered (`EpicView.svelte:1205-1210`).
> - UX-V-05 / VD-V-06 analogue: the e2e guard "no danger background at rest" does not exist in `theme-readability.spec.js`; record `not verified`, do not write one. UC-V-08: `Chat` is mounted through `ChatPanel` on plan, epic, decision and start; an ended epic still docks the LIVE chat until PLAN-239 lands. UX-V-12's browser tab is now runnable (PLAN-85 #729).
> - The theme-readability workflow is red on `main` since #729 (see PLAN-41's note); UX-V-08 re-read against #720.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). The gate of the 2026-12-06 note is half met: PLAN-204 landed (#692), PLAN-209 has not, so the restatement at emit must name PLAN-209 alone. Several check texts no longer match the reworked views (UX-V-07 'Settings tab', UX-V-09 column alignment, UX-V-11 and UC-V-08 'since', UC-V-06 six phases against seven, UC-V-08 the read-only chat). The Expected Surface block is duplicated after the Write-Boundary; the first is binding.

> **Emit refresh 2026-12-09 (orchestrator, `unpark` on the operator's word "Stage / unpark the other plans", then `next`; binds over the body and every earlier note where they differ).** The gate is met: PLAN-204 (#692) and PLAN-209 are shipped, and PLAN-85 is shipped (#729). The row is `staged`; the dependency list names no plan that is still open. Rules for the lane, because the check texts were written before the views were reworked:
>
> - The theme-readability workflow is **GREEN on `main`** (runs at `0ccce1ba`, `5545f4bb`, `f3b767be` succeeded); the notes of 2026-12-06 and 2026-12-07 that call it red are STALE. Record every `-Pe2e` or theme clause by the live `npm run test:theme` result at the head the run starts from, never from a note.
> - Reword before running, and say so in the record: UX-V-07 ("the Settings tab replaces the modal") is contradicted (plan tabs are `process`, `intent`, `changes`; plan settings stay a dialogue, `WorkControlPanel.svelte`, `PlanSettingsModal`); UX-V-09 ("columns align at 1440 px") is contradicted by PLAN-216, which dropped the plan-row column alignment; UX-V-11 (release and unenrol live in the project's Setup tab, `project-explorer.adoc:108,112-115`; "epic waits since" is rendered, `EpicView.svelte`); UC-V-08 "since" and its read-only chat clause (the chat is mounted through `ChatPanel` on plan, epic, decision and start; an ended epic still docks the LIVE chat until the running PLAN-239 lands, so read the head: record what is there, `fail` where the clause contradicts it); UC-V-06 six phases against seven (expect `fail`); UX-V-05 / VD-V-06 analogue "no danger background at rest" has no guard in `theme-readability.spec.js`: `not verified`, do not write one; UX-V-12 browser tab is runnable now.
> - Re-read every line anchor of the body at the head: it is stale (PLAN-192, 204, 209, 213, 216 and 85 all changed `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel`, `ChatPanel`, `AppShell`, `routes.ts`).
> - Surface: documents only (`doc/claude_review/`, 4 files). It shares `ux/`, `use-cases/` and `cross-cutting/analysis.adoc` with PLAN-74 and `cross-cutting/analysis.adoc` with the running PLAN-41 (documents only, never a block); PLAN-74 is held behind this plan and PLAN-41 by its own timing rule.

## Objective

Run the checks of the inbox, running work, start, epic, projects, reports, designer and settings. Every check below comes from the verification documents of the review (`doc/claude_review/`); each one is run as written there, against the mock runtime (`pm-mock-runtime/start.sh --scenario <name> --web-port 20650`, `POST /mock/goto/<state>`), in Chrome for the web app (both locales, both themes, 1440 px and 390 px), and for the terminal client through the screen capture harness `ScreenCaptureIT` of `cli-pty-dialogue-harness` (`en_US.UTF-8` and `de_DE.UTF-8`, 120 × 30 and 80 × 24) — never by running `pm-operator` in the agent's own shell, which the operator gate refuses by design (`PM-SEC-3`); a check that needs a person at a real terminal asks the operator. Plus the Maven test runs the check names.

## Deliverables

1. **Run the checks**
   - What: run each check and record its verdict (`pass`, `fail`, `not verified` with the reason) and its evidence (command and output, screenshot path, or test report).
   - Persona: plan-marshall:persona-auditor
   - Done when:
     - `UX-V-02` of `doc/claude_review/ux/verification.adoc` (inbox lists the five items, blocking first; acts open their place) has a verdict with evidence (evidence order: `none`)
     - `UX-V-09` of `doc/claude_review/ux/verification.adoc` (running work across projects; aligned columns; ended table) has a verdict with evidence (evidence order: `none`)
     - `UX-V-10` of `doc/claude_review/ux/verification.adoc` (start steps with one primary; Back; no empty entry) has a verdict with evidence (evidence order: `none`)
     - `UX-V-11` of `doc/claude_review/ux/verification.adoc` (epic since; project overflow; unread reports; designer results) has a verdict with evidence (evidence order: `none`)
     - `UX-V-12` of `doc/claude_review/ux/verification.adoc` (settings redirect; one save; plain names) has a verdict with evidence (evidence order: `none`)
     - `UC-V-08` of `doc/claude_review/use-cases/verification.adoc` (overview groupings agree; epic counts; read-only chat; Intent) has a verdict with evidence (evidence order: `none`)
     - `UC-V-10` of `doc/claude_review/use-cases/verification.adoc` (identity fields; terminal step; start gate; lazy entry) has a verdict with evidence (evidence order: `none`)
     - `CC-V-08` of `doc/claude_review/cross-cutting/verification.adoc` (every number pair of CC-F-09 agrees or says showing n of m) has a verdict with evidence (evidence order: `none`)
     - `UX-V-01` of `doc/claude_review/ux/verification.adoc` (rail groups and counts; phone bottom bar; live indicator) has a verdict with evidence (from the former `PLAN-61`, superseded) (evidence order: `none`)
     - `UX-V-03` of `doc/claude_review/ux/verification.adoc` (palette finds relay and PR 214, through the runtime's search of `PLAN-82`) has a verdict with evidence (from the former `PLAN-61`) (evidence order: `none`)
     - `UX-V-04` of `doc/claude_review/ux/verification.adoc` (no view sets its own page width; the views on their templates) has a verdict with evidence (from the former `PLAN-61`) (evidence order: `none`)
     - `UX-V-05` of `doc/claude_review/ux/verification.adoc` (at most one primary act per state; no red at rest) has a verdict with evidence (from the former `PLAN-61`) (evidence order: `none`)
     - `UX-V-06` of `doc/claude_review/ux/verification.adoc` (error pattern within 15 s; plan_not_found/project_not_found) has a verdict with evidence (from the former `PLAN-61`) (evidence order: `none`)
     - `UC-V-04` of `doc/claude_review/use-cases/verification.adoc` (no completion report while running; draining acts) has a verdict with evidence (from the former `PLAN-61`) (evidence order: `none`)
     - `UX-V-07` of `doc/claude_review/ux/verification.adoc` (plan head, attention strip, Settings tab, no empty LINK row) has a verdict with evidence (from the former `PLAN-67`, superseded) (evidence order: `none`)
     - `UX-V-08` of `doc/claude_review/ux/verification.adoc` (decisions ordered; keys decide; next selected; toast; one notification for a burst, none after a reconnect) has a verdict with evidence (from the former `PLAN-67`) (evidence order: `none`)
     - `UC-V-06` of `doc/claude_review/use-cases/verification.adoc` (phase workflows, expanders, Intent, Not in this plan) has a verdict with evidence (from the former `PLAN-67`) (evidence order: `none`)
     - `UC-V-07` of `doc/claude_review/use-cases/verification.adoc` (recommendation by name; evidence fields; own answer; elsewhere) has a verdict with evidence (from the former `PLAN-67`) (evidence order: `none`)
2. **Record the result**
   - What: write `doc/claude_review/verification-results/verify-web-work-views.adoc`: one row per check with verdict and evidence, the commit verified, the date, and the environment. Move the verdicts of the analysis matrices named in the Expected Surface where the checks prove a change (for example a use case from `partial` to `conforms`).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when:
     - The result file exists, lists every check of deliverable 1, and passes `doc-review` (evidence order: `none`)
3. **Route what failed**
   - What: every check with verdict `fail` becomes one `finding` message to the epic inbox (`orchestrator inbox write --kind finding`), naming the check, the evidence, and the plan whose deliverable it concerns. Nothing is fixed here.
   - Persona: plan-marshall:persona-auditor
   - Done when:
     - The number of findings filed equals the number of `fail` verdicts (evidence order: `none`)

## Standing Constraints

- Ports of this plan: mock web port `20650`, app port `20651` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- Verification only: no change to production code, tests, or design documents. A defect is reported, never fixed in this plan; a check that cannot run is `not verified` with its reason, never `pass`.
- Run every check of deliverable 1; a check is never dropped or narrowed. Mock limits (`doc/claude_review/README.adoc#limits`) are named where they decide a verdict.
- A check that asks for the operator or for a second person records their answer, or `not verified` when they were not available.

## Claim Labels

- OBSERVED: the checks are stated in the verification documents of the review — read at `doc/claude_review/ux/verification.adoc`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ux/verification.adoc UX-V-01..13; use-cases UC-V-04..10; CC-V-08 (the check texts are stale as the spec says)
- Verify-first clause: before running, confirm that every plan named under Depends on has landed on `main`; a dependency that has not landed makes its checks `not verified`.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface


- OBSERVED: `doc/claude_review/verification-results/verify-web-work-views.adoc` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `doc/claude_review/ux/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/use-cases/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc` — present at HEAD 1cc0e10e

## Dependencies and Sequencing

- Depends on: PLAN-49, PLAN-52, PLAN-53, PLAN-58, PLAN-59, PLAN-54, PLAN-88, PLAN-60, PLAN-76, PLAN-39, PLAN-43, PLAN-45, PLAN-47, PLAN-46, PLAN-55, PLAN-62, PLAN-51, PLAN-85
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-49` (`web-attention-inbox`), `PLAN-52` (`web-running-work`), `PLAN-53` (`web-start-wizard`), `PLAN-58` (`web-epic-page`), `PLAN-59` (`web-projects-and-onboarding`), `PLAN-54` (`web-reports-and-designer`, reports only now), `PLAN-88` (`web-designer-panes`), `PLAN-60` (`web-settings-one-place`), `PLAN-76` (`shared-port-assignment`, shipped), and, from the former `PLAN-61` and `PLAN-67` (superseded), `PLAN-39` (shipped), `PLAN-43`, `PLAN-45`, `PLAN-47`, `PLAN-46`, `PLAN-55`, `PLAN-62`, `PLAN-51`, `PLAN-83`, `PLAN-85`
- Overlaps with: other verification plans may update the same analysis matrix (one shared file)
- Adjacent to: the plans verified; their code stays untouched

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions (messages 003, 007, 009). **Gate: D1 and
D2 merged, and the held PLAN-52, PLAN-58 and PLAN-59 landed**; its chat check waits for the D4 web chat package. Queue
status: `parked`; the orchestrator re-grounds this spec when it is restarted. The Expected Surface above is NOT widened now
(a parked row is not in the disjointness gate population). When restarted:

- Its `doc/claude_review` checks (e.g. UX-V-01 bottom bar, UX-V-09 ended table, UX-V-12 settings redirect) are **re-grounded
  against `navigation.adoc` and the D1 `components.adoc` before it runs**.
- It then checks hover, focus and the danger dialog (007) and the read-only chat (009).


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; PLAN-49/53/58/59/60 shipped.
- UX-V-11 and UC-V-08 name shapes the reworked views no longer have (project cards with an overflow; "epic waits since"): re-word against `shared/project-explorer.adoc:43,96-106` and `shared/epic-view.adoc:34,76`; the `stale`/`unreadable` wait text is pending (PLAN-191).
- UC-V-06: a plan tree has seven phases in the design (`shared/plan-view.adoc:44`); the mock and `PhaseLabel` draw six: emit after the seven-phase package or record the missing phase as a finding.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:**
  - It waits on PLAN-62 (running) for `UC-V-06`, and on PLAN-85 (staged) for the browser tab of `UX-V-12`.
  - For the read-only chat of `UC-V-08` it waits on the chat-placement plans PLAN-137 and PLAN-192 (parked).
- **Already on `main`:** the wait text the 2026-11-25 section called pending exists, `epic.views.wait.unreadable` (`epic_view.en.properties:58`, PLAN-191 #582). Drop that note.
- `UC-V-06`: `plan-view.adoc:44` names seven phases, but `PhaseLabel.svelte:8-13` draws six.
  - No pack carries `phase.name.sanity-check`, though `texts-and-languages.adoc:156` names it.
  - Record a `fail` finding. Its owner is the owed seven-phases staging (doc-review-2026-11-24-001 § 2).
- The use-case ids moved after #606: `UC-V-04 :50`, `06 :62`, `07 :68`, `08 :74`, `10 :86`.

## Hand-Off Command

Lane: `plan-marshall` (verification plans run in the plan lifecycle, separate from the implementation runs).

```text
/plan-marshall task="implement .plan/orchestrator/ui-improvements/plans/PLAN-65-verify-web-work-views.md"
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

- OBSERVED: `doc/claude_review/verification-results/verify-web-work-views.adoc` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `doc/claude_review/ux/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/use-cases/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc` — present at HEAD 1cc0e10e

# PLAN-75: Verify the Web App as a Product

epic: ui-improvements
workstream: WS-03

> Staged VERIFICATION plan — it runs checks and records results; it fixes nothing.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE, stays `parked`: the last of the chain (after 72, 226, 73 and 74, none shipped).
> - Dependency corrections: VD-V-09 needs stylelint, which is PLAN-226 (after PLAN-72), not PLAN-72; UX-V-13 needs PLAN-74 D2; CC-V-01 failing mode needs PLAN-73. VD-V-07 needs `visual.spec.js` (absent): state the exception to "no change to tests" explicitly or reduce VD-V-07 to "by eye". VD-V-10 (an eye review) and the T1-T5 task test with a second person cannot be run by an agent: record them `not verified (operator)` unless the operator answers. Reword the `-Pe2e` clauses to `npm run test:theme`; hand-off to the runbook lane; validators in place of `doc-review`.
> - Shares `pm-web-e2e/tests/mobile.spec.js` with the running PLAN-216 (1 file).

> **Landing note 2026-12-05:** PLAN-232 (#721) landed: re-check line 97 ("The suite is red on `main`", CC-V-01) and line 12 against the green theme-readability workflow (a `-Pe2e` redness is a different claim from the workflow's).

> **Handle-open note 2026-12-05** (handle-open, orchestrator, threshold 70 set by the operator: "handle-open. auto-decide at 70%+ confidence"; see `epic.md` Decisions 2026-12-05): stays `parked` (the last of the chain 72, 226, 73, 74). Line 99 ("The suite is red on `main`: route the red tests as findings") is STALE: the theme-readability workflow is green on `main` since #721; re-measure `-Pe2e` at the re-ground and route only a red that is still there. VD-V-10 and T1-T5 are recorded `not verified (operator)` at emit, as the cleanup note says.

> **Operator decision 2026-12-05** (the operator, on the walk of the open items: "2: But the plan guide me through the screens"; binds over the body and the earlier note that records VD-V-10 and T1-T5 as `not verified (operator)`): the operator runs VD-V-10 (the eye review) and T1-T5 (the task test, with a second person) IN the plan, and the plan GUIDES them through the screens: for each check the lane prepares a screen-by-screen script (the route and the state to open in the mock, what to look at, the exact question to answer, the expected result from the design document, one screen at a time) and waits for the operator's answer before the next one; it records each answer as the check's result (pass, fail with the operator's words, or skipped by the operator). The mock is started by the lane, never by hand. The plan is therefore emitted only when the operator names a time for it (it holds a slot while it waits), after 72, 226, 73 and 74 have landed; it still fixes nothing. Add the guided script to the Done-whens as the first deliverable of the operator-run part.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped. Stays `parked` until PLAN-72, 226, 73 and 74 have landed and the operator names a time. Facts that bind over the body:
>
> - The dependency list omits PLAN-226 (VD-V-09 needs stylelint) and PLAN-74 D2 (UX-V-13); CC-V-01's failing mode needs PLAN-73. Order 72, 226, 73, 74, 75 is right.
> - "A verification plan changes no tests" conflicts with `visual.spec.js` (new) and VD-V-08 "mobile.spec.js extended" (`mobile.spec.js:13` has only 320x568 and 375x667; the check wants 320/390/768/1280/1920): an explicit exception, or reduce VD-V-07 to "by eye". VD-V-06's "e2e guard over all declared views" does not exist.
> - "Suite red on main: route red tests as findings" (lines 97, 99): the red now is the `DECLARED_VIEWS` guard (see PLAN-73), not the old designer/chrome failures. The operator decision of 2026-12-05 (guide the operator through VD-V-10 and T1-T5 screen by screen) supersedes the cleanup's `not verified (operator)`. The hand-off names the runbook lane; `doc-review` becomes validators.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). The plan must create `pm-web-e2e/tests/visual.spec.js` (absent) and extend `mobile.spec.js`, which sits against 'no change to tests': the outline settles which wins. Its checks need work not yet landed: CC-V-01 'baseline empty' needs PLAN-73 (the baseline holds 21 entries), VD-V-09 needs PLAN-226, UX-V-13 needs PLAN-74 D2. The Expected Surface block is duplicated; the first is binding.

## Objective

Run the closing checks of the web review: the guard in failing mode, the visual checks over all views, the design documents, and the key tasks with a person who has not seen the app. Every check below comes from the verification documents of the review (`doc/claude_review/`); each one is run as written there, against the mock runtime (`pm-mock-runtime/start.sh --scenario <name> --web-port 20750`, `POST /mock/goto/<state>`), in Chrome for the web app (both locales, both themes, 1440 px and 390 px), and for the terminal client through the screen capture harness `ScreenCaptureIT` of `cli-pty-dialogue-harness` (`en_US.UTF-8` and `de_DE.UTF-8`, 120 × 30 and 80 × 24) — never by running `pm-operator` in the agent's own shell, which the operator gate refuses by design (`PM-SEC-3`); a check that needs a person at a real terminal asks the operator. Plus the Maven test runs the check names.

## Deliverables

1. **Run the checks**
   - What: run each check and record its verdict (`pass`, `fail`, `not verified` with the reason) and its evidence (command and output, screenshot path, or test report).
   - Persona: plan-marshall:persona-auditor
   - Done when:
     - `CC-V-01 (failing mode)` of `doc/claude_review/cross-cutting/verification.adoc` (baseline empty; suite passes) has a verdict with evidence (evidence order: `none`)
     - `VD-V-06` of `doc/claude_review/visual-design/verification.adoc` (no danger at rest; Button classes; no uppercase; one primary) has a verdict with evidence (evidence order: `none`)
     - `VD-V-07` of `doc/claude_review/visual-design/verification.adoc` (visual regression per view, theme, 1440 and 390 px) has a verdict with evidence (evidence order: `none`)
     - `VD-V-08` of `doc/claude_review/visual-design/verification.adoc` (no horizontal scroll at 320 to 1920 px) has a verdict with evidence (evidence order: `none`)
     - `VD-V-09` of `doc/claude_review/visual-design/verification.adoc` (the lint rule fails on raw hex or an old token) has a verdict with evidence (evidence order: `none`)
     - `VD-V-10` of `doc/claude_review/visual-design/verification.adoc` (review by eye: "Would you pay for this tool?") has a verdict with evidence (evidence order: `none`)
     - `UX-V-13` of `doc/claude_review/ux/verification.adoc` (designs pass doc-review; every proposal done or dropped) has a verdict with evidence (evidence order: `none`)
     - `UX targets T1-T5` of `doc/claude_review/ux/verification.adoc#targets` (a second person does T1 to T5 after two minutes) has a verdict with evidence (evidence order: `none`)
2. **Record the result**
   - What: write `doc/claude_review/verification-results/verify-web-final.adoc`: one row per check with verdict and evidence, the commit verified, the date, and the environment. Move the verdicts of the analysis matrices named in the Expected Surface where the checks prove a change (for example a use case from `partial` to `conforms`).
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

- Ports of this plan: mock web port `20750`, app port `20751` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- Verification only: no change to production code, tests, or design documents. A defect is reported, never fixed in this plan; a check that cannot run is `not verified` with its reason, never `pass`.
- Run every check of deliverable 1; a check is never dropped or narrowed. Mock limits (`doc/claude_review/README.adoc#limits`) are named where they decide a verdict.
- A check that asks for the operator or for a second person records their answer, or `not verified` when they were not available.

## Claim Labels

- OBSERVED: the checks are stated in the verification documents of the review — read at `doc/claude_review/cross-cutting/verification.adoc`
  - verdict: corroborated | checked_at: bb87b4e0edb73c9489ec3285a4b0b07cb2454c0f | by: ui-improvements/cleanup | rescoped: n/a | evidence: cross-cutting/verification.adoc:12 CC-V-01; visual-design/verification.adoc:41,47,53,58,63 VD-V-06..10; ux/verification.adoc:131 UX-V-13
- Re-grounded note at HEAD 94bbefe1 (cleanup 2026-11-02): mobile.spec.js changed (PLAN-90 green e2e baseline); verify-web-final.adoc and visual.spec.js still absent (created by this plan, correct). Dependencies PLAN-72/73/74 not landed.
  - verdict: contradicted | checked_at: bb87b4e0edb73c9489ec3285a4b0b07cb2454c0f | by: ui-improvements/cleanup | rescoped: yes | evidence: PLAN-72 #759, PLAN-73 #757 and PLAN-226 #764 have landed since 616e64c6; still true: visual.spec.js absent, verification-results holds 3 records, PLAN-74 not landed, mobile.spec.js has 320x568 and 375x667
- Verify-first clause: before running, confirm that every plan named under Depends on has landed on `main`; a dependency that has not landed makes its checks `not verified`.
  - verdict: unverifiable | checked_at: bb87b4e0edb73c9489ec3285a4b0b07cb2454c0f | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface


- OBSERVED: `doc/claude_review/verification-results/verify-web-final.adoc` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `doc/claude_review/README.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `pm-web-e2e/tests/visual.spec.js` — absent at HEAD 1cc0e10e; created by this plan if the outline keeps it
- OBSERVED: `pm-web-e2e/tests/mobile.spec.js` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/visual-design/analysis.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/claude_review/ux/analysis.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-73, PLAN-72, PLAN-74, PLAN-76, PLAN-226
- Dependency notes (cleanup 2026-12-08): PLAN-72 (#759), PLAN-73 (#757) and PLAN-226 (#764) have landed; PLAN-226 joins the declaration because VD-V-09 needs its stylelint gate; PLAN-74 is the one dependency still open (parked).
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-73` (`web-text-guard-failing`), `PLAN-72` (`web-token-cleanup-lint`), `PLAN-74` (`web-design-docs-closure`), `PLAN-76` (`shared-port-assignment`)
- Overlaps with: other verification plans may update the same analysis matrix (one shared file)
- Adjacent to: the plans verified; their code stays untouched

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions. **Hold.** It is re-grounded after D1–D4
(its checks are rewritten against the AGREED documents of the design review and the shipped packages). Queue status:
`parked`; the Expected Surface above is NOT widened now (a parked row is not in the disjointness gate population).


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; blocked on PLAN-72/73/74. The text-guard baseline is non-empty (ProcessDesigner, ProjectExplorerView), the token lint is absent, `visual.spec.js` does not exist: expect fail / not verified for those rows.
- The verdicts move into the matrices `doc/claude_review/{visual-design,cross-cutting,ux}/analysis.adoc`: added to the surface.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:** it waits on PLAN-72, 73 and 74.
- `CC-V-01`: run with `-Pe2e`, not the stale `-Pintegration-tests` of `:16`. The suite is red on `main`: route the red tests as findings.
- `UX-V-13`: `doc-review` can be replaced by the validators only on the operator's word (the PLAN-71 precedent).
- The new `visual.spec.js` must read no documentation (ADR 002).
- `VD-V-09` is this plan's; PLAN-41 drops it.

## Hand-Off Command

Lane: `plan-marshall` (verification plans run in the plan lifecycle, separate from the implementation runs).

```text
/plan-marshall task="implement .plan/orchestrator/ui-improvements/plans/PLAN-75-verify-web-final.md"
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

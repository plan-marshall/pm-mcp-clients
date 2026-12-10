# PLAN-63: Verify the Terminal Presentation and Key Tasks

epic: ui-improvements
workstream: WS-05

> Staged VERIFICATION plan — it runs checks and records results; it fixes nothing.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP: a separate verification plan, run last (after 44, 48 and 50); never merged with them (docs only, persona-auditor, against merged code).
> - Re-scope list: hand-off to the runbook lane at emit (`/plan-marshall-runbook-lane plan=...`); read PLAN-224 for PLAN-42; drop PLAN-24 from "must have landed" and record CLI-CC-V-08 as `not verified` while PLAN-24 is parked; CLI-UX-V-05 asserts the epic full screen the design denies (amended by PLAN-224's modes); the running-work scenario has six phases against a staged seven-phase package; replace "passes `doc-review`" by `docs review` + `validate` + `verify-links`.
> - Open for the operator: whether it may split into a "now" part (checks whose plans landed: CC-V-01..05,07, UX-V-01..05) and a later part (the spec forbids narrowing a check, so a split needs the operator's word).

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (claim 0 all 21 check ids exist; claim 1 unverifiable). **Not emit-ready until PLAN-48 and PLAN-50 land**, unless the operator allows the split of the "now" part (CC-V-01..05,07 and UX-V-01..05 against landed plans). Facts that bind over the body:
>
> - PLAN-240 shipped (#745): its landing says CLI-VD-V-03 (reports, system and explorer views plain), CLI-VD-V-04 (console `--json`, `›` prompts, `printAbove` unconverted) fail or pass only in part, CLI-VD-V-05 waits on PLAN-50, CLI-VD-V-06 shipped. CLI-CC-V-08 stays `not verified` while PLAN-24 is parked.
> - CLI-UX-V-05 asserts "`epic <id>` opens full screen; `epic <id> --print` prints"; the design says `epic` prints and `--print` is only on `plan` and `find` (`01-commands.adoc:119-125,132,161`): amend the check or record the amendment before running.
> - CLI-CC-V-03 overlaps `verify-shared-foundation.adoc:136-154,190`: cite or re-run, do not duplicate. CLI-CC-V-06 is covered by `verify-cli-acts.adoc:268,340`. The hand-off command is the runbook lane, not `/plan-marshall task=`; `doc-review` becomes `docs review` + `validate` + `verify-links`. "Six phases against seven": `sanity-check` is in no pm-api or mock-runtime source at `89d3df45`; count the scenario's phases at emit.

> **Decision note 2026-12-09 (the operator: "sandbox first, no local proof of presence"; binds over the body and the earlier notes where they differ):** PLAN-24 is no longer parked: it records ADR 003 and updates the documents, and its pull requests in `pm-mcp-clients`, `plan-marshall-documentation` and `pm-mcp-core` are what `CLI-CC-V-08` reads (the check now asks that ADR 003 exists, records the decision, and `PM-SEC-3` and `L-1` state it). Until PLAN-24 has landed, `CLI-CC-V-08` stays `not verified`; the dependency on PLAN-24 stands. A rewrite of the check row is part of PLAN-24's deliverable 3, so this plan reads the new text.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). NOT emit-ready: PLAN-48, PLAN-50 and PLAN-241 have not landed and PLAN-24 is parked, so most checks would read 'not verified' unless the operator allows a 'now' part. The hand-off still names the plan-marshall lane (runbook is the lane in use), and CLI-UX-V-05 asserts a full-screen epic the design denies.

> **Landing note 2026-12-07 (PLAN-50 landed, #763 `2a139b34`; `landings/PLAN-50.md`):** the column grid shipped with six majors the verification must look at: the worker row of the system view draws state first (`RowLayout.java:177`), the need cell is 12 wide including `! ` and cuts German and two-word needs, the printed tree's plain text gained `· success`, the ended-work rows and `EpicViewLevel` are off the grid, `noRowRepeatsAFact` cannot fail on its first assertion, and the need cell cuts long kind words (the 12-cell width and the no-grid-below-100 rule are the operator's decisions of 2026-12-03, not defects). **Correction and update 2026-12-08:** the repair plan is staged as PLAN-246 `cli-column-grid-repair` (five deliverables: the worker row order, the printed tree text, the private grids, the tests, the design text); this verification follows it and declares it. PLAN-48 (D1 landed alone, #760; D4 and D5 open) and PLAN-24 still gate this plan.

## Objective

Run the presentation checks and the key-task walk of the terminal client against the merged code. Every check below comes from the verification documents of the review (`doc/claude_review/`); each one is run as written there, against the mock runtime (`pm-mock-runtime/start.sh --scenario <name> --web-port 20630`, `POST /mock/goto/<state>`), in Chrome for the web app (both locales, both themes, 1440 px and 390 px), and for the terminal client through the screen capture harness `ScreenCaptureIT` of `cli-pty-dialogue-harness` (`en_US.UTF-8` and `de_DE.UTF-8`, 120 × 30 and 80 × 24) — never by running `pm-operator` in the agent's own shell, which the operator gate refuses by design (`PM-SEC-3`); a check that needs a person at a real terminal asks the operator. Plus the Maven test runs the check names.

## Deliverables

1. **Run the checks**
   - What: run each check and record its verdict (`pass`, `fail`, `not verified` with the reason) and its evidence (command and output, screenshot path, or test report).
   - Persona: plan-marshall:persona-auditor
   - Done when:
     - `CLI-VD-V-01` of `doc/claude_review/cli/visual-design/verification.adoc` (design documents state roles, ASCII, grid, brand) has a verdict with evidence (evidence order: `none`)
     - `CLI-VD-V-02` of `doc/claude_review/cli/visual-design/verification.adoc` (no raw ESC[ or glyph literal outside Style and Glyphs) has a verdict with evidence (evidence order: `none`)
     - `CLI-VD-V-03` of `doc/claude_review/cli/visual-design/verification.adoc` (role colours; NO_COLOR; TERM=dumb) has a verdict with evidence (evidence order: `none`)
     - `CLI-VD-V-04` of `doc/claude_review/cli/visual-design/verification.adoc` (LANG=C writes ASCII only) has a verdict with evidence (evidence order: `none`)
     - `CLI-VD-V-05` of `doc/claude_review/cli/visual-design/verification.adoc` (one state column; no repeats) has a verdict with evidence (evidence order: `none`)
     - `CLI-VD-V-06` of `doc/claude_review/cli/visual-design/verification.adoc` (brand line in headers and greeting) has a verdict with evidence (evidence order: `none`)
     - `CLI-VD-V-07` of `doc/claude_review/cli/visual-design/verification.adoc` (screenshots match the roles sheet; operator agrees) has a verdict with evidence (evidence order: `none`)
     - `CLI-UX-V-07` of `doc/claude_review/cli/ux/verification.adoc` (the five key-task targets met by a new person) has a verdict with evidence (evidence order: `none`)
     - `CLI-CC-V-01` of `doc/claude_review/cli/cross-cutting/verification.adoc` (literal guard; no English in de runs) has a verdict with evidence (from the former `PLAN-40`, superseded) (evidence order: `none`)
     - `CLI-CC-V-02` of `doc/claude_review/cli/cross-cutting/verification.adoc` (no raw ids, link names, ISO times; one title per plan) has a verdict with evidence (from the former `PLAN-40`) (evidence order: `none`)
     - `CLI-CC-V-03` of `doc/claude_review/cli/cross-cutting/verification.adoc` (Display table tests; same age in overview and plan view) has a verdict with evidence (from the former `PLAN-40`) (evidence order: `none`)
     - `CLI-CC-V-04` of `doc/claude_review/cli/cross-cutting/verification.adoc` (every error code has a refusal text and a fix; the texts are `PLAN-86`'s) has a verdict with evidence (from the former `PLAN-40`) (evidence order: `none`)
     - `CLI-CC-V-05` of `doc/claude_review/cli/cross-cutting/verification.adoc` (gate on acts only; exit 4) has a verdict with evidence (from the former `PLAN-40`) (evidence order: `none`)
     - `CLI-CC-V-07` of `doc/claude_review/cli/cross-cutting/verification.adoc` (summary line after q; two start.sh runs) has a verdict with evidence (from the former `PLAN-40`) (evidence order: `none`)
     - `CLI-CC-V-08` of `doc/claude_review/cli/cross-cutting/verification.adoc` (the operator-channel decision exists: ADR 003 records "sandbox first, no local proof of presence", and `PM-SEC-3` and `L-1` state it; PLAN-24 of 2026-12-09 rewrote the check) has a verdict with evidence (from the former `PLAN-40`) (evidence order: `none`)
     - `CLI-UX-V-01` of `doc/claude_review/cli/ux/verification.adoc` (no residue after any level change) has a verdict with evidence (from the former `PLAN-56`, superseded) (evidence order: `none`)
     - `CLI-UX-V-02` of `doc/claude_review/cli/ux/verification.adoc` (help overlay; footer by priority) has a verdict with evidence (from the former `PLAN-56`) (evidence order: `none`)
     - `CLI-UX-V-03` of `doc/claude_review/cli/ux/verification.adoc` (three-line errors; exit codes 1, 1, 2, 1) has a verdict with evidence (from the former `PLAN-56`) (evidence order: `none`)
     - `CLI-UX-V-04` of `doc/claude_review/cli/ux/verification.adoc` (needs lists everything; counts agree; ! opens; `find` over running and ended work, from `PLAN-84`) has a verdict with evidence (from the former `PLAN-56`) (evidence order: `none`)
     - `CLI-UX-V-05` of `doc/claude_review/cli/ux/verification.adoc` (help lists all verbs; verb modes) has a verdict with evidence (from the former `PLAN-56`) (evidence order: `none`)
     - `CLI-UX-V-06` of `doc/claude_review/cli/ux/verification.adoc` (plans --json schema; --json on every listing verb) has a verdict with evidence (from the former `PLAN-56`) (evidence order: `none`)
2. **Record the result**
   - What: write `doc/claude_review/verification-results/verify-cli-presentation.adoc`: one row per check with verdict and evidence, the commit verified, the date, and the environment. Move the verdicts of the analysis matrices named in the Expected Surface where the checks prove a change (for example a use case from `partial` to `conforms`).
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

- Ports of this plan: mock web port `20630`, app port `20631` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- Verification only: no change to production code, tests, or design documents. A defect is reported, never fixed in this plan; a check that cannot run is `not verified` with its reason, never `pass`.
- Run every check of deliverable 1; a check is never dropped or narrowed. Mock limits (`doc/claude_review/README.adoc#limits`) are named where they decide a verdict.
- A check that asks for the operator or for a second person records their answer, or `not verified` when they were not available.

## Claim Labels

- OBSERVED: the checks are stated in the verification documents of the review — read at `doc/claude_review/cli/visual-design/verification.adoc`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: all 21 check ids exist in doc/claude_review/cli/*/verification.adoc
- Verify-first clause: before running, confirm that every plan named under Depends on has landed on `main`; a dependency that has not landed makes its checks `not verified`.
  - verdict: unverifiable | checked_at: a92c6772a34584ce20507cffb133703dcbee0a90 | by: ui-improvements/emit | rescoped: n/a | evidence: procedural clause; its premise (PLAN-48, 50, 24 not landed) no longer holds: PLAN-48 and PLAN-24 landed, PLAN-24 shipped 3 of 6 (Open Defect 21); the lane settles the dependency states itself

## Expected Surface

- OBSERVED: `doc/claude_review/verification-results/verify-cli-presentation.adoc` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `doc/claude_review/cli/visual-design/analysis.adoc` — present at HEAD c4dc9bb4
- OBSERVED: `doc/claude_review/cli/cross-cutting/analysis.adoc` — present at HEAD c4dc9bb4 (matrix of the former `PLAN-40` checks)
- OBSERVED: `doc/claude_review/cli/ux/analysis.adoc` — present at HEAD c4dc9bb4 (matrix of the former `PLAN-56` checks)
- OBSERVED: `doc/claude_review/cli/README.adoc` — present at HEAD c4dc9bb4
- OBSERVED: `doc/claude_review/README.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-07, PLAN-44, PLAN-240, PLAN-50, PLAN-14, PLAN-30, PLAN-34, PLAN-05, PLAN-24, PLAN-15, PLAN-36, PLAN-48, PLAN-84, PLAN-86, PLAN-76, PLAN-246
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-07` (`cli-terminal-design-docs`), `PLAN-44` (`cli-colour-roles-and-brand`, with the style and glyph classes of the former `PLAN-38`), `PLAN-50` (`cli-column-grid`), and, from the former `PLAN-40` and `PLAN-56` (superseded), `PLAN-14` (shipped), `PLAN-30`, `PLAN-34`, `PLAN-05` (shipped), `PLAN-24`, `PLAN-15` (shipped), `PLAN-36`, `PLAN-42`, `PLAN-48`, `PLAN-84`, `PLAN-86`, `PLAN-76` (`shared-port-assignment`)
- Overlaps with: other verification plans may update the same analysis matrix (one shared file)
- Adjacent to: the plans verified; their code stays untouched

## Re-grounding 2026-11-07 (cleanup)

Checked at `aa3a9be3`. Keep HELD until PLAN-34, 44, 48, 50, 84 and 36 have landed (the checks would be `not verified`). CLI-UX-V-04 (`needs`, `NeedsCommandTest`) and V-06 (`--json` on every listing verb) assume verbs that do not exist yet (`needs`, `find`); the text of CLI-UX-V-05 ("help lists every verb") predates PLAN-97's 22-verb tree: re-read it against the tree. `doc/claude_review/verification-results/verify-cli-presentation.adoc` is created by this plan.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; it verifies PLAN-42/44/48/50, none landed, and PLAN-24 is held: CLI-CC-V-08 ends "not verified". CLI-UX-V-05 asserts the epic full screen the design still denies: amend it after the PLAN-42 decision. The running-work scenario has six phases; the seven-phase package changes it.
- The spec's hand-off names the `plan-marshall` lane; the standing emit form is runbook only (2026-11-21): change at emit.

## Amendment 2026-11-30 (PLAN-42 superseded)

- Wherever this spec names `PLAN-42` (`cli-verb-modes-and-help`) as a dependency, read **PLAN-224** (`cli-verb-modes-42a`), its successor (the operator's Q-24, 2026-11-29; staged 2026-11-30).
- CLI-UX-V-05 verifies help and the verb modes as the design states them (help console-only, `help <verb>` prints the verb's usage, `epic <epic_id>` prints), not PLAN-42's former D1/D2.

## Note 2026-12-09: PLAN-24 shipped partly (`landings/PLAN-24.md`)

PLAN-24 (#791, `0f39fc63`) shipped deliverables 1, 3 and 6; deliverable 4 (`plan-marshall-documentation`, where `PM-SEC-3` and `L-1` live) and deliverable 5 (`pm-mcp-core`) are NOT done. The check `CLI-CC-V-08` ("ADR 003 exists, records the operator's decision, and `PM-SEC-3` and `L-1` state it") therefore FAILS today on its `PM-SEC-3` and `L-1` clauses, and that fail is expected, not a defect of this plan's subject: record it as `fail` with the reason "deliverable 4 of PLAN-24 not landed" and route it to Open Defect 21 of the epic; it is re-run when deliverable 4 lands. The claims of this spec are stale since `09d0fa49` (documents under `doc/claude_review/cli/cross-cutting/` changed) and are re-stamped at emit.

## Hand-Off Command

Lane: `plan-marshall` (verification plans run in the plan lifecycle, separate from the implementation runs).

```text
/plan-marshall task="implement .plan/orchestrator/ui-improvements/plans/PLAN-63-verify-cli-presentation.md"
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

## Merge Rule (Amendment 2026-11-12)

Added by the orchestrator after PLAN-32 (#415) merged without an operator question because its spec had no merge clause. It supersedes
any text here that differs.

- The pull request is merged only after at least one CodeRabbit review of some head with its findings handled. A lane's "standing review
  authorization" does not replace it. If CodeRabbit refuses on quota, stop and ask the operator.
- The run merges only when every review thread has a reply and is resolved, and every review body item (outside-diff,
  nitpick, "additional comments") has a reply on the PR, not only a fix.
- The pull request body states the thread count, the resolved count and the review-body items with their count
  (`unresolved_review_threads=`, `review_body_findings_total=`, `review_body_findings_handled=`), read through `ci pr comments`.
- The run merges the pull request itself once these gates hold, without a further word of the operator (`CLAUDE.md`, Git Workflow, #423). Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`. The pull
  request body carries no generator footer.

## Note 2026-12-09 (PLAN-250 and PLAN-140 shipped)

The terminal client changed under this plan's checks: PLAN-250 (#796, `a92c6772`) keeps the explorer row's need words against a long id, names the enrolment refusal's missing member only, answers `{"running":false}` when the runtime drops between two reads, gives every `--json` verb an `operator.json.option.<verb>` text, and PLAN-140 (#793, `e0f487bf`) opened the decision's chat and the menus' chat key. The checks read the code at the head they run on, so nothing here is re-pinned. Two reads are worth doing while running: the root `pm-operator --json --help` under a German non-UTF-8 locale (does it print umlauts unconverted? `landings/PLAN-250.md` D-2, record `CLI-VD-V-04` as it is found) and the row layout of the grid with a suffix wider than the room (`RowLayout.cut`, D-4). The premise of the verify-first clause above (PLAN-48, 50 and 24 not landed) no longer holds: PLAN-48 and PLAN-24 landed; PLAN-24 shipped 3 of 6, its documents are owed in the sibling repositories (Open Defect 21), so `CLI-CC-V-08` stays an expected fail until they land.

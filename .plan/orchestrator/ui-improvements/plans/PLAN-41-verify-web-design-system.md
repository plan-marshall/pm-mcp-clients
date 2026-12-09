# PLAN-41: Verify the Web Design System v2

epic: ui-improvements
workstream: WS-02

> Staged VERIFICATION plan — it runs checks and records results; it fixes nothing.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - **PLAN-29 is merged into this plan** (weak merge, labelled so: it may split back at outline). PLAN-29 (`verify-web-texts`) is superseded by this row; its spec is archived unchanged and appended verbatim below under "Absorbed plan PLAN-29". The merged plan owns both result files: `verify-web-design-system.adoc` and `verify-web-texts.adoc` (the surface below lists both), 3 deliverables, 12 checks; CC-V-04 and VD-V-03 are the same reload check and are run and recorded once.
> - Gates cleared: PLAN-62 (#610), PLAN-136 (#618), D1-D3 (PLAN-112, 113, 114, 122) are shipped. PLAN-85 is needed only for the "This browser" clause of VD-V-03 / CC-V-04: record that clause `not verified (PLAN-85 not built)` and run the rest now. The plan is emit-ready; it moves to `staged`.
> - Changes to the checks: add VD-V-05b to the Done-when (expect `fail`: `vocabulary-baseline.json` holds 54 findings in 13 files per `landings/PLAN-227.md`); drop VD-V-09 (stylelint: PLAN-226 / PLAN-75); VoiceInput has no owner: `not verified`; the guard now lives in the theme project: reword "`-Pe2e` passes" in CC-V-01, CC-V-07 and VD-V-02 to `npm run test:theme` (the theme-readability workflow is red on `main` since PLAN-229; a check that cannot run is `not verified`, never `pass`); `overview.needs.integrity_hold` is not built (record as not built, not `fail`); the phase enum has six values and the design seven (expect a `fail` finding; the seven-phase package waits for the design session).
> - Hand-off: the runbook lane (`/plan-marshall-runbook-lane plan=...`), not `/plan-marshall`. Replace "passes `doc-review`" by `docs review` + `validate` + `verify-links` (PLAN-71, the operator's word of 2026-11-26); template `verify-web-onboarding.adoc` (#599).
> - Timing (orchestrator's default): after the UI-audit wave PLAN-207, 209 and 211, because Escape / focus-return / no-horizontal-scroll / token results age with them. Docs only: no file shared with a running plan.

> **Landing note 2026-12-04:** PLAN-207 (#710), PLAN-209 is not landed, PLAN-211 (#708) landed: two of its three predecessors are met; its results age with them.

> **Landing note 2026-12-05:** PLAN-232 (#721) landed: the theme-readability audit is green on `main` and can be cited from the workflow (line 13 says "red on `main` since PLAN-229; a check that cannot run is `not verified`"): revisit the rewording of CC-V-01, CC-V-07 and VD-V-02 to `npm run test:theme` at emit.

> **Handle-open note 2026-12-05** (handle-open, orchestrator, threshold 70 set by the operator: "handle-open. auto-decide at 70%+ confidence"; see `epic.md` Decisions 2026-12-05): lines 13 and 240 ("red on `main` since PLAN-229", "The e2e suite is red on `main` at `designer.spec.js:264/272` and `chrome.spec.js:31`, with no owner") are STALE: the workflow is green on `main` since #721 and the audit can be cited from it; keep CC-V-01, CC-V-07 and VD-V-02 on `npm run test:theme` only where a local run is meant. Its gate (after 207, 209, 211): 209 has not landed, so it stays `staged`, not emitted.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped. Content is emit-ready after a text refresh; it stays `staged` only on the orchestrator's own timing rule (after PLAN-209). Facts that bind over the body:
>
> - **PLAN-85 is shipped (#729, `27b85c2b`).** "PLAN-85 not built, record the clause `not verified`" is stale: run the "This browser" clause of VD-V-03 / CC-V-04 against `chrome.spec.js:94-129` and `BrowserSettingsView` (`?tab=browser`, `routes.ts:775`).
> - **The theme-readability workflow is RED on `main` since #729 (18 consecutive failures), not green.** One failing test, `theme-readability.spec.js:1234-1242`: `BrowserSettingsView` is a view file but not in `DECLARED_VIEWS` (`:31`). CC-V-01, CC-V-07 and VD-V-02 on `npm run test:theme` will show that failing guard: record it as a `fail` finding, never `pass`.
> - Vocabulary baseline is 34 findings in 11 files (not 54/13). VD-V-05: `PENDING_LIST` is `{VoiceInput}` only (`vocabulary.test.ts:77`). Six phase values (`PhaseLabel.svelte:7-14`) against seven in the design (`plan-view.adoc:45`): expect `fail`. axe is at `pm-web-e2e/package.json:27`. The hand-off names the runbook lane, not `plan-marshall`.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). The theme-readability workflow is RED on `main` since #729 (`BrowserSettingsView` undeclared in `DECLARED_VIEWS`, `theme-readability.spec.js:31`; the last deliverable of the running PLAN-73 fixes it), so the notes that say 'green' are stale and the emit text must follow the red reading. PLAN-85 is shipped (#729); the body's 'PLAN-85 not built' is stale. The first Dependencies heading carries the declaration; the list under the later heading is its text.

> **Emit refresh 2026-12-08 (orchestrator, `next`; binds over the body and every earlier note where they differ).** The gate of the 2026-12-05 note is met: PLAN-207, 209, 211 and 73 are shipped. The theme-readability workflow is **GREEN on `main`** (the runs at `0ccce1ba`, `5545f4bb` and `f3b767be` all succeeded), so the 2026-12-06 and 2026-12-07 notes that call it RED are STALE: record CC-V-01, CC-V-07 and VD-V-02 by the live result of `npm run test:theme` at the head the run starts from, never from a note. The other facts of the 2026-12-06 note (PLAN-85 shipped; baseline 34 findings in 11 files; `PENDING_LIST` holds VoiceInput only; six phase values against seven in the design, expect `fail`) were not re-read here: read them live as well. The surface is documents only (`doc/claude_review/`, 4 files) and shares no file with the running PLAN-239, 243 and 248.

## Objective

Run the design-system checks against the merged code and record the result. Every check below comes from the verification documents of the review (`doc/claude_review/`); each one is run as written there, against the mock runtime (`pm-mock-runtime/start.sh --scenario <name> --web-port 20410`, `POST /mock/goto/<state>`), in Chrome for the web app (both locales, both themes, 1440 px and 390 px), and for the terminal client through the screen capture harness `ScreenCaptureIT` of `cli-pty-dialogue-harness` (`en_US.UTF-8` and `de_DE.UTF-8`, 120 × 30 and 80 × 24) — never by running `pm-operator` in the agent's own shell, which the operator gate refuses by design (`PM-SEC-3`); a check that needs a person at a real terminal asks the operator. Plus the Maven test runs the check names.

## Deliverables

1. **Run the checks**
   - What: run each check and record its verdict (`pass`, `fail`, `not verified` with the reason) and its evidence (command and output, screenshot path, or test report).
   - Persona: plan-marshall:persona-auditor
   - Done when:
     - `VD-V-01` of `doc/claude_review/visual-design/verification.adoc` (the VD-S-00 decisions are recorded with their date) has a verdict with evidence (evidence order: `none`)
     - `VD-V-02` of `doc/claude_review/visual-design/verification.adoc` (WCAG 2.1 AA in both themes; allowlist empty or reasoned) has a verdict with evidence (evidence order: `none`)
     - `VD-V-03` of `doc/claude_review/visual-design/verification.adoc` (theme survives reload; system follows the OS) has a verdict with evidence (evidence order: `none`)
     - `VD-V-04` of `doc/claude_review/visual-design/verification.adoc` (no emoji anywhere; monograms for harnesses) has a verdict with evidence (evidence order: `none`)
     - `VD-V-05` of `doc/claude_review/visual-design/verification.adoc` (each component tested and shown on /dev/components) has a verdict with evidence (evidence order: `none`)
     - `CC-V-06` of `doc/claude_review/cross-cutting/verification.adoc` (Escape, focus return, disabled reasons; T2 by keyboard) has a verdict with evidence (evidence order: `none`)
     - `CC-V-07` of `doc/claude_review/cross-cutting/verification.adoc` (axe-core audit finds no serious issue) has a verdict with evidence (evidence order: `none`)
2. **Record the result**
   - What: write `doc/claude_review/verification-results/verify-web-design-system.adoc`: one row per check with verdict and evidence, the commit verified, the date, and the environment. Move the verdicts of the analysis matrices named in the Expected Surface where the checks prove a change (for example a use case from `partial` to `conforms`).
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

- Ports of this plan: mock web port `20410`, app port `20411` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- Verification only: no change to production code, tests, or design documents. A defect is reported, never fixed in this plan; a check that cannot run is `not verified` with its reason, never `pass`.
- Run every check of deliverable 1; a check is never dropped or narrowed. Mock limits (`doc/claude_review/README.adoc#limits`) are named where they decide a verdict.
- A check that asks for the operator or for a second person records their answer, or `not verified` when they were not available.

## Claim Labels

- OBSERVED: the checks are stated in the verification documents of the review — read at `doc/claude_review/visual-design/verification.adoc`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: visual-design/verification.adoc VD-V-01..10; cross-cutting CC-V-06,07
- Verify-first clause: before running, confirm that every plan named under Depends on has landed on `main`; a dependency that has not landed makes its checks `not verified`.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause
- HYPOTHESIS: the vocabulary lint runs in the build and can be read as a count per view — confirm/refute at `pm-web-app/eslint.config.js` § `vocabulary` (verify-at-outline)
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: package.json:25; pom.xml:91-98; vocabulary-lint.mjs:31-32,616; baseline 34 findings in 11 files

## Expected Surface


- OBSERVED: `doc/claude_review/verification-results/verify-web-design-system.adoc` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `doc/claude_review/visual-design/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/claude_review/verification-results/verify-web-texts.adoc` — absent at 52683fc1; created by this plan (absorbed from PLAN-29, cleanup 2026-12-03)

## Dependencies and Sequencing

- Depends on: PLAN-01, PLAN-04, PLAN-09, PLAN-16, PLAN-76, PLAN-85
- Earlier dependency list (superseded by the list under the later heading, cleanup 2026-12-07): PLAN-12, PLAN-19, PLAN-25, PLAN-31, PLAN-35, PLAN-27, PLAN-37, PLAN-76
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-12` (`web-design-tokens-v2`), `PLAN-19` (`web-ui-icon-set`), `PLAN-25` (`web-core-components-controls`), `PLAN-31` (`web-core-components-containers`), `PLAN-35` (`web-data-components`), `PLAN-27` (`web-brand`), `PLAN-37` (`web-accessibility-baseline`), `PLAN-76` (`shared-port-assignment`)
- Overlaps with: other verification plans may update the same analysis matrix (one shared file)
- Adjacent to: the plans verified; their code stays untouched

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions. **Hold.** This plan would verify the
component set that design session D1 replaces; it is re-grounded after D1–D3 (the verification checks are rewritten against
the AGREED `components.adoc`, tag family, interaction set and field system). Queue status: `parked` — not emitted until D1,
D2 and D3 have merged; the Expected Surface above is NOT widened now (a parked row is not in the disjointness gate
population).

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Claim 2 contradicted: pm-web-app/eslint.config.js has no vocabulary rule or per-view count (only recommended rules, security, console); vocabulary lint is PLAN-151 not landed
- The 2026-11-10 re-grounding says new claim bullets were added; none exist. The vocabulary lint (claim 2) is PLAN-151's, not landed.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; the vocabulary lint is `scripts/vocabulary-lint.mjs` (warning mode, baseline non-empty), not eslint.
- VD-V-05b is defined in the amendment but missing from the Done-when: add it (it fails while the baseline is non-empty). VD-V-09's raw-hex/old-token lint does not exist (no stylelint): record "not verified" until PLAN-72 lands. Add `doc/claude_review/cross-cutting/analysis.adoc` (CC-V-06, CC-V-07) to the surface.

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:** it waits on PLAN-62 (running), and on PLAN-136 for `VD-V-05`.
- `VD-V-05`: `vocabulary.test.ts` holds its own literal copy of the vocabulary (`:18`) and reads no document (ADR 002). Compare the table in `components.adoc` with that literal by reading.
  - `PENDING_LIST` (`vocabulary.test.ts:76`) still holds ProposalCard, ChatStatusCard and VoiceInput.
  - PLAN-136 builds the first two. VoiceInput has no landed owner: record it `not verified`.
- `VD-V-05b`: expect `fail`. The vocabulary-lint baseline holds 67 findings in 14 files.
- **Drop `VD-V-09` from this spec:** PLAN-75 owns it.
- axe-core is present (`pm-web-e2e/package.json:25`) for `CC-V-07`.

## Hand-Off Command

Lane: `plan-marshall` (verification plans run in the plan lifecycle, separate from the implementation runs).

```text
/plan-marshall task="implement .plan/orchestrator/ui-improvements/plans/PLAN-41-verify-web-design-system.md"
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

## Re-grounding 2026-11-10 against the agreed D1–D5 designs (Amendment)

Source: re-grounding of 2026-11-10 at HEAD 1cc0e10e. D1–D3 are `AGREED` and merged; the checks are rewritten against them. The three deliverables and their ids stay; the Done-when clauses name these checks:

- `VD-V-01`: the decisions of 2026-10-25 stand in `doc/design/web-app/README.adoc` § Decisions of the Operator (passes by reading).
- `VD-V-02`: every text and state colour pair of `doc/design/web-app/theme-readability.adoc` passes in both themes; the audit allowlist is empty or reasoned.
- `VD-V-03`: the theme choice survives a reload; where it is offered is the placement of `PLAN-85` (see the placement note of `PLAN-29`).
- `VD-V-04`: no emoji in any rendered text; a harness without an icon shows a monogram (`doc/design/web-app/harness-icons.adoc`); a mascot figure appears only on the calm surfaces of `doc/design/web-app/brand-mark-mascot.adoc#surfaces` and never beside the waiting mark.
- `VD-V-05`: every component of the closed vocabulary of `doc/design/web-app/components.adoc#vocabulary` (tags, interaction, fields, containers, data, supporting, chat, templates) has a unit test and a fixture on `/dev/components` in both themes.
- `VD-V-05b` (defined here, recorded as its own row): the vocabulary lint of `doc/design/web-app/components.adoc#rules` reports nothing (no raw `<button>`, `<a>`, `<input>`, `<textarea>`, `<select>`, no `outline: none` outside `lib/components`) on every view.
- `CC-V-06`: Escape, focus return and disabled reasons as before, plus the column keys of `doc/design/web-app/navigation.adoc#keys` (`Ctrl+←/→`, `[` `]`, focus to the heading after a window shift, the live-region announcement); T2 by keyboard.
- `CC-V-07`: the axe-core audit (baseline of `PLAN-37`) finds no serious issue on every view, the new ones included.

Dependencies (all landed before it is emitted): the D1 foundation package, the D2 navigation engine, the D3 brand assets package, the views package, and the web plans `PLAN-49`, `51`, `52`, `53`, `55`, `58`, `59`, `60`, `62` (so that the lint is clean).

New claim bullets:

New claims of this re-grounding are in `## Claim Labels`.

## Absorbed plan PLAN-29 (verbatim, merged 2026-12-03)

> PLAN-29 (`verify-web-texts`) is superseded by this plan; the text below is its spec unchanged (headings demoted one level). The cleanup note at the top of this spec binds over it where they differ. Its own Expected Surface entry is listed in this plan's Expected Surface above.

### Objective

Run the cross-cutting checks of the web texts plans against the merged code and record the result. Every check below comes from the verification documents of the review (`doc/claude_review/`); each one is run as written there, against the mock runtime (`pm-mock-runtime/start.sh --scenario <name> --web-port 20290`, `POST /mock/goto/<state>`), in Chrome for the web app (both locales, both themes, 1440 px and 390 px), and for the terminal client through the screen capture harness `ScreenCaptureIT` of `cli-pty-dialogue-harness` (`en_US.UTF-8` and `de_DE.UTF-8`, 120 × 30 and 80 × 24) — never by running `pm-operator` in the agent's own shell, which the operator gate refuses by design (`PM-SEC-3`); a check that needs a person at a real terminal asks the operator. Plus the Maven test runs the check names.

### Deliverables

1. **Run the checks**
   - What: run each check and record its verdict (`pass`, `fail`, `not verified` with the reason) and its evidence (command and output, screenshot path, or test report).
   - Persona: plan-marshall:persona-auditor
   - Done when:
     - `CC-V-01 (report mode)` of `doc/claude_review/cross-cutting/verification.adoc` (guard runs in de and en and lists CC-F-01 to CC-F-05) has a verdict with evidence (evidence order: `none`)
     - `CC-V-02` of `doc/claude_review/cross-cutting/verification.adoc` (plain state words in system, cleanup, plan defaults; every enum has keys) has a verdict with evidence (evidence order: `none`)
     - `CC-V-03` of `doc/claude_review/cross-cutting/verification.adoc` (every string of CC-F-05 reads as expected) has a verdict with evidence (evidence order: `none`)
     - `CC-V-04` of `doc/claude_review/cross-cutting/verification.adoc` (tab titles filled; theme survives reload; no flash) has a verdict with evidence (evidence order: `none`)
     - `CC-V-05` of `doc/claude_review/cross-cutting/verification.adoc` (no ISO time; relative with hover; locale switch clean; recorded language applied) has a verdict with evidence (evidence order: `none`)
2. **Record the result**
   - What: write `doc/claude_review/verification-results/verify-web-texts.adoc`: one row per check with verdict and evidence, the commit verified, the date, and the environment. Move the verdicts of the analysis matrices named in the Expected Surface where the checks prove a change (for example a use case from `partial` to `conforms`).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc
   - Done when:
     - The result file exists, lists every check of deliverable 1, and passes `doc-review` (evidence order: `none`)
3. **Route what failed**
   - What: every check with verdict `fail` becomes one `finding` message to the epic inbox (`orchestrator inbox write --kind finding`), naming the check, the evidence, and the plan whose deliverable it concerns. Nothing is fixed here.
   - Persona: plan-marshall:persona-auditor
   - Done when:
     - The number of findings filed equals the number of `fail` verdicts (evidence order: `none`)

### Standing Constraints

- Ports of this plan: mock web port `20290`, app port `20291` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- Verification only: no change to production code, tests, or design documents. A defect is reported, never fixed in this plan; a check that cannot run is `not verified` with its reason, never `pass`.
- Run every check of deliverable 1; a check is never dropped or narrowed. Mock limits (`doc/claude_review/README.adoc#limits`) are named where they decide a verdict.
- A check that asks for the operator or for a second person records their answer, or `not verified` when they were not available.

### Claim Labels

- OBSERVED: the checks are stated in the verification documents of the review — read at `doc/claude_review/cross-cutting/verification.adoc`
  - verdict: corroborated | checked_at: 33aed8021b373d593a70dee99527ee0dd382dfe4 | by: ui-improvements/cleanup | rescoped: n/a | evidence: cross-cutting/verification.adoc CC-V-01 :12 to CC-V-05 :35; no commit since 3dea04b2 (33aed802)
- Verify-first clause: before running, confirm that every plan named under Depends on has landed on `main`; a dependency that has not landed makes its checks `not verified`.
  - verdict: unverifiable | checked_at: 33aed8021b373d593a70dee99527ee0dd382dfe4 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural; every dependency landed except PLAN-85 (staged) and PLAN-62 (running) (33aed802)
- HYPOTHESIS: the text guard declares a view list that can be extended without changing the guard's rules — confirm/refute at `pm-web-e2e/tests/text-guard.spec.js` § `declared views` (verify-at-outline)
  - verdict: corroborated | checked_at: 33aed8021b373d593a70dee99527ee0dd382dfe4 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DECLARED_VIEWS theme-readability.spec.js:31 (23 views); inventory guard :1241-1254, journey/baseline guard :1066-1078; file unchanged (33aed802)

### Expected Surface


- OBSERVED: `doc/claude_review/verification-results/verify-web-texts.adoc` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc` — present at HEAD 1cc0e10e

### Dependencies and Sequencing

- Current dependency list (cleanup 2026-12-07; the declaration at the first heading carries its plan ids, this is its text): `PLAN-01` (`web-text-guard-report`), `PLAN-04` (`web-theme-and-titles`), `PLAN-09` (`web-display-layer`), `PLAN-16` (`web-time-format-and-locale`), `PLAN-76` (`shared-port-assignment`), `PLAN-85` (`web-theme-in-browser-settings`: the theme and the language are chosen on the pairing page and in "This browser", and remembered; checked here beside the titles and the time format)
- Overlaps with: other verification plans may update the same analysis matrix (one shared file)
- Adjacent to: the plans verified; their code stays untouched

### Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions (merged from messages 001–009). **Gate:
waits with PLAN-85** (the verification checks the texts, theme and language placement that PLAN-85 and the design sessions
change). Queue status: `parked` — not emitted until its gate is met; the orchestrator re-grounds this spec against the
AGREED documents when it is restarted. The Expected Surface above is deliberately NOT widened now: the files and component
names are the design sessions' output, and a parked row is not in the disjointness gate population.

### Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- The 2026-11-10 re-grounding says new claim bullets were added to Claim Labels; none exist. View list now `DECLARED_VIEWS` (23) at `theme-readability.spec.js:31`.


### Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; the text guard's view list moved to `DECLARED_VIEWS` in `pm-web-e2e/tests/theme-readability.spec.js:31` (guarded `:1241-1254`).
- CC-V-01: the check's "How" uses `-Pintegration-tests`, which does not start Playwright: run `./mvnw verify -Pe2e -pl pm-web-e2e -am` and record the How as stale.
- CC-V-04 (and PLAN-41 VD-V-03): delete the placement caveat; `README.adoc:426,487` name the rail foot and "This browser": check both places.
- CC-V-02/V-03: enum coverage moves when `OffTrackSignal`, `EpicWaitReason` and the phase set change (`doc-review-2026-11-24-001` § 1, § 2): emit after those packages, or record the enum findings as transient.

### Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:** it waits on PLAN-85 (staged) and PLAN-62 (running). Every other dependency has landed.
- `CC-V-01`: the How still says `-Pintegration-tests` (`cross-cutting/verification.adoc:16`). Run with `-Pe2e`.
  - The e2e suite is red on `main` at `designer.spec.js:264/272` and `chrome.spec.js:31`, with no owner. Record those as findings.
- `CC-V-02`/`CC-V-03`: the expected words are the catalogue packs' (ADR 002).
  - Where `needs-and-find.adoc:107+` still restates rows, the pack wins.
  - `overview.needs.integrity_hold` is in "Texts to add" (`plan-overview.adoc:183`). Record it as not built, not as `fail`.
- `CC-V-04` names the rail foot, the More sheet and "This browser" (`web-app/README.adoc:426`), and `?tab=browser` (`:487`). That part is `not verified` until PLAN-85 lands.
- **D2:** `verify-web-onboarding.adoc` is the template. Replacing `doc-review` by the AsciiDoc validators needs the operator's word again (the PLAN-71 precedent).
- **Duplication:** `CC-V-04` checks the same reload as PLAN-41 `VD-V-03`. It is one check, recorded once and cited by the other.

### Hand-Off Command

Lane: `plan-marshall` (verification plans run in the plan lifecycle, separate from the implementation runs).

```text
/plan-marshall task="implement .plan/orchestrator/ui-improvements/plans/PLAN-29-verify-web-texts.md"
```

### Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

### Re-grounding 2026-11-10 against the agreed D1–D5 designs (Amendment)

Source: re-grounding of 2026-11-10 at HEAD 1cc0e10e. The three deliverables stand unchanged. A verification plan runs after the code it checks; its gate is the web wave, no longer only the design sessions (D1–D5 are `AGREED` and merged).

What each check must find is read against the agreed documents; the check ids and their "How" stay:

- `CC-V-01`: in failing mode `pm-web-e2e/tests/text-guard-baseline.json` is empty (it holds entries today, for example `EpicView` `de` `paused`). The declared views include every view this wave adds or moves (the What waits list, the project page, the Intent tab views).
- `CC-V-02`: the plain words are the agreed catalogue's: the reasons `overview.needs.*` (`doc/design/shared/needs-and-find.adoc#waits`), the kinds `common.kind.*` (`doc/design/web-app/components-tags.adoc#kind-mark`), the states `state.*`.
- `CC-V-04`: the tab titles come from `ROUTE_TITLES` of `pm-web-app/src/lib/routes.ts`, including the title of What waits that carries the total (`web.inbox.title`, `doc/design/web-app/needs-and-find.adoc#route`). The theme survives a reload (`pm_theme`, `doc/design/web-app/README.adoc#themes`); where the choice is offered is the placement `PLAN-85` builds ("This browser" and the pairing page), **not** the rail foot that `README.adoc#themes` still names (design inconsistency, to be corrected in the design first).
- `CC-V-05`: times follow `doc/design/shared/texts-and-languages.adoc#time`.

Dependencies (all must have landed before it is emitted): `PLAN-85`; the D1 foundation package (catalogue clean-up moves keys); the D2 navigation engine (routes and titles); the views package (System, Cleanup, CompletionReport, Reports strings); the web plans `PLAN-49`, `51`, `52`, `53`, `55`, `58`, `59`, `60`, `62`.

New claim bullets:

New claims of this re-grounding are in `## Claim Labels`.

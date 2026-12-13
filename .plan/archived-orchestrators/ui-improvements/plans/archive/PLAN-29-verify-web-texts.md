# PLAN-29: Verify the Web Texts, Titles, Theme, and Time

epic: ui-improvements
workstream: WS-02

> Staged VERIFICATION plan — it runs checks and records results; it fixes nothing.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **SUPERSEDED 2026-12-03 by PLAN-41** (cleanup, weak merge): this spec is carried verbatim as the "Absorbed plan PLAN-29" section of `PLAN-41-verify-web-design-system.md`, whose cleanup note binds over it. Why: the gates that kept it parked are gone (PLAN-62 #610 and PLAN-136 #618 shipped; PLAN-85 is needed only for the "This browser" clause, recorded `not verified`), so both verification plans run now, CC-V-04 and VD-V-03 are one reload check, and one plan with 12 checks and two result files is reviewable. This file is kept as the audit record and is not deleted.

## Objective

Run the cross-cutting checks of the web texts plans against the merged code and record the result. Every check below comes from the verification documents of the review (`doc/claude_review/`); each one is run as written there, against the mock runtime (`pm-mock-runtime/start.sh --scenario <name> --web-port 20290`, `POST /mock/goto/<state>`), in Chrome for the web app (both locales, both themes, 1440 px and 390 px), and for the terminal client through the screen capture harness `ScreenCaptureIT` of `cli-pty-dialogue-harness` (`en_US.UTF-8` and `de_DE.UTF-8`, 120 × 30 and 80 × 24) — never by running `pm-operator` in the agent's own shell, which the operator gate refuses by design (`PM-SEC-3`); a check that needs a person at a real terminal asks the operator. Plus the Maven test runs the check names.

## Deliverables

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

## Standing Constraints

- Ports of this plan: mock web port `20290`, app port `20291` (`AGENTS.md` § Ports, made passable by `shared-port-assignment`, PLAN-76). Pass them to every mock, app and e2e start; other plans may run at the same time, so never stop or reuse a process this worktree did not start, and an assigned port that is in use is a blocker, never a reason to take another port.
- Verification only: no change to production code, tests, or design documents. A defect is reported, never fixed in this plan; a check that cannot run is `not verified` with its reason, never `pass`.
- Run every check of deliverable 1; a check is never dropped or narrowed. Mock limits (`doc/claude_review/README.adoc#limits`) are named where they decide a verdict.
- A check that asks for the operator or for a second person records their answer, or `not verified` when they were not available.

## Claim Labels

- OBSERVED: the checks are stated in the verification documents of the review — read at `doc/claude_review/cross-cutting/verification.adoc`
  - verdict: corroborated | checked_at: 33aed8021b373d593a70dee99527ee0dd382dfe4 | by: ui-improvements/cleanup | rescoped: n/a | evidence: cross-cutting/verification.adoc CC-V-01 :12 to CC-V-05 :35; no commit since 3dea04b2 (33aed802)
- Verify-first clause: before running, confirm that every plan named under Depends on has landed on `main`; a dependency that has not landed makes its checks `not verified`.
  - verdict: unverifiable | checked_at: 33aed8021b373d593a70dee99527ee0dd382dfe4 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural; every dependency landed except PLAN-85 (staged) and PLAN-62 (running) (33aed802)
- HYPOTHESIS: the text guard declares a view list that can be extended without changing the guard's rules — confirm/refute at `pm-web-e2e/tests/text-guard.spec.js` § `declared views` (verify-at-outline)
  - verdict: corroborated | checked_at: 33aed8021b373d593a70dee99527ee0dd382dfe4 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DECLARED_VIEWS theme-readability.spec.js:31 (23 views); inventory guard :1241-1254, journey/baseline guard :1066-1078; file unchanged (33aed802)

## Expected Surface


- OBSERVED: `doc/claude_review/verification-results/verify-web-texts.adoc` — absent at HEAD 1cc0e10e; created by this plan
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc` — present at HEAD 1cc0e10e

## Dependencies and Sequencing

- Depends on: `PLAN-01` (`web-text-guard-report`), `PLAN-04` (`web-theme-and-titles`), `PLAN-09` (`web-display-layer`), `PLAN-16` (`web-time-format-and-locale`), `PLAN-76` (`shared-port-assignment`), `PLAN-85` (`web-theme-in-browser-settings`: the theme and the language are chosen on the pairing page and in "This browser", and remembered; checked here beside the titles and the time format)
- Overlaps with: other verification plans may update the same analysis matrix (one shared file)
- Adjacent to: the plans verified; their code stays untouched

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions (merged from messages 001–009). **Gate:
waits with PLAN-85** (the verification checks the texts, theme and language placement that PLAN-85 and the design sessions
change). Queue status: `parked` — not emitted until its gate is met; the orchestrator re-grounds this spec against the
AGREED documents when it is restarted. The Expected Surface above is deliberately NOT widened now: the files and component
names are the design sessions' output, and a parked row is not in the disjointness gate population.

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- The 2026-11-10 re-grounding says new claim bullets were added to Claim Labels; none exist. View list now `DECLARED_VIEWS` (23) at `theme-readability.spec.js:31`.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; the text guard's view list moved to `DECLARED_VIEWS` in `pm-web-e2e/tests/theme-readability.spec.js:31` (guarded `:1241-1254`).
- CC-V-01: the check's "How" uses `-Pintegration-tests`, which does not start Playwright: run `./mvnw verify -Pe2e -pl pm-web-e2e -am` and record the How as stale.
- CC-V-04 (and PLAN-41 VD-V-03): delete the placement caveat; `README.adoc:426,487` name the rail foot and "This browser": check both places.
- CC-V-02/V-03: enum coverage moves when `OffTrackSignal`, `EpicWaitReason` and the phase set change (`doc-review-2026-11-24-001` § 1, § 2): emit after those packages, or record the enum findings as transient.

## Re-Grounding 2026-11-28 (at `33aed802`)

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

## Hand-Off Command

Lane: `plan-marshall` (verification plans run in the plan lifecycle, separate from the implementation runs).

```text
/plan-marshall task="implement .plan/orchestrator/ui-improvements/plans/PLAN-29-verify-web-texts.md"
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

## Re-grounding 2026-11-10 against the agreed D1–D5 designs (Amendment)

Source: re-grounding of 2026-11-10 at HEAD 1cc0e10e. The three deliverables stand unchanged. A verification plan runs after the code it checks; its gate is the web wave, no longer only the design sessions (D1–D5 are `AGREED` and merged).

What each check must find is read against the agreed documents; the check ids and their "How" stay:

- `CC-V-01`: in failing mode `pm-web-e2e/tests/text-guard-baseline.json` is empty (it holds entries today, for example `EpicView` `de` `paused`). The declared views include every view this wave adds or moves (the What waits list, the project page, the Intent tab views).
- `CC-V-02`: the plain words are the agreed catalogue's: the reasons `overview.needs.*` (`doc/design/shared/needs-and-find.adoc#waits`), the kinds `common.kind.*` (`doc/design/web-app/components-tags.adoc#kind-mark`), the states `state.*`.
- `CC-V-04`: the tab titles come from `ROUTE_TITLES` of `pm-web-app/src/lib/routes.ts`, including the title of What waits that carries the total (`web.inbox.title`, `doc/design/web-app/needs-and-find.adoc#route`). The theme survives a reload (`pm_theme`, `doc/design/web-app/README.adoc#themes`); where the choice is offered is the placement `PLAN-85` builds ("This browser" and the pairing page), **not** the rail foot that `README.adoc#themes` still names (design inconsistency, to be corrected in the design first).
- `CC-V-05`: times follow `doc/design/shared/texts-and-languages.adoc#time`.

Dependencies (all must have landed before it is emitted): `PLAN-85`; the D1 foundation package (catalogue clean-up moves keys); the D2 navigation engine (routes and titles); the views package (System, Cleanup, CompletionReport, Reports strings); the web plans `PLAN-49`, `51`, `52`, `53`, `55`, `58`, `59`, `60`, `62`.

New claim bullets:

New claims of this re-grounding are in `## Claim Labels`.

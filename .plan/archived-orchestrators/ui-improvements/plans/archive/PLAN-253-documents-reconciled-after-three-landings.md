# PLAN-253: The review's records, the web design documents, the terminal design documents and ADR 003 agree with each other and with the code

epic: ui-improvements
workstream: WS-05

> Staged plan spec, runbook lane. Documents only, one repository. It carries the DOCUMENTS residue of five landings of 2026-12-09 and 2026-12-10: PLAN-74 (#797, `landings/PLAN-74.md`, Open Defect 25), PLAN-251 (#800, `landings/PLAN-251.md`, Open Defect 27), PLAN-140 (#793, Open Defect 22 items L3-1 and L3-2), PLAN-250 (#796, Open Defect 24 item D-3), the findings of the verification PLAN-63 (Open Defect 26 items F1 and F7) and the unsourced additions of ADR 003 (Open Defect 21). Staged 2026-12-10 on the operator's word ("Open defects: make it one or two plans"; this is the documents plan, `PLAN-254` is the code plan). Five deliverables. The decision of ADR 003 (sandbox first, no local proof of presence) is NOT reopened.
> **Left out on purpose, each waits for the operator and is NOT built here:** the rule that a plan is shown by title in one view and by id in another (finding F5d of PLAN-63: `texts-and-languages.adoc:193-197` says title first, `04-console.adoc:45`, `16-plan-view.adoc:29,178` draw ids: a design conflict the operator decides), the design line for what an activity link event shows (F5a), the `|Key |English |German` tables of about thirty design documents (ADR 002 bounds the conversion), the seventh phase `sanity-check` (UC-V-06), and `PM-SEC-3`/`L-1` of `plan-marshall-documentation` (the two briefs `briefs/PLAN-24-d4-plan-marshall-documentation.md`, `briefs/PLAN-24-d5-pm-mcp-core.md`).
> **Read before the first edit:** `landings/PLAN-74.md`, `landings/PLAN-251.md`, `landings/PLAN-140.md`, `landings/PLAN-250.md` and the findings of PLAN-63 as `epic.md` Open Defect 26 records them. Every anchor below was read at `main` `ca4666c3` by read-only leaves on 2026-12-10; the plan re-reads each one at its own head before the first edit, confirms or refutes it, drops one that no longer holds, and records each in its progress record. A pasted claim or a landing message is a lead and is verified; a correction is made from the code or the page read at the head, never from the landing record alone.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

Two documents-only plans merged on 2026-12-10 (PLAN-74 closed the web design documents, PLAN-251 corrected the verification records) and each left statements the other contradicts: the proposal `Status::` lines say `UC-V-08` fails while the record says it passes, a FINAL web document describes a role nothing implements, a design page links an anchor that does not exist. The terminal design documents still say the console has no decision chat, and one check of the CLI review is worded stricter than the guard that proves it. This plan makes the records agree with each other and with the code, so that the later verification plans (`verify-cli-presentation` is running, `verify-web-final` waits) read true documents.

## Deliverables

Specification: `doc/claude_review/{ux,visual-design,cross-cutting,use-cases}/proposals.adoc`; `doc/claude_review/verification-results/verify-web-design-system.adoc`, `verify-web-work-views.adoc`; `doc/claude_review/use-cases/analysis.adoc`; `doc/design/README.adoc`; `doc/design/web-app/`; `doc/design/shared/decisions.adoc`; `doc/design/terminal-client/04-console.adoc`, `14-transcripts-decisions.adoc`; `doc/claude_review/cli/visual-design/verification.adoc`; `doc/adr/003-operator-channel-sandbox-first.adoc`; `doc/specification/harness-integration/02-bundle-manifest.adoc`.

1. **The proposal status lines and the verification records agree (Open Defect 25 items 5, Open Defect 27 D-1 to D-6)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What: PLAN-74 set the `Status::` lines of the 43 proposals from the records as they stood; PLAN-251 then corrected the records. Reconcile the lines with the CORRECTED records (read each record, not the landing messages).
   - `use-cases/proposals.adoc:142` (UC-P-06) says `UC-V-08` `fail`; the record (`verify-web-work-views.adoc`) now says `pass`: correct the line and its failing-check text.
   - `cross-cutting/proposals.adoc`: `CC-V-02` (`fail`, seven phases: the record says `pass`, the six scenarios' enum values are keyed and the design's seventh phase `sanity-check` is recorded under `UC-V-06`), `CC-V-08` ("four pairs disagree, including epic counts": the record keeps two pairs), `CC-V-04` (still `open`: the record says PLAN-249 fixed the tab title).
   - `visual-design/proposals.adoc`: `VD-V-04` and `VD-V-02` say `pass`; the record now says `not verified` for both (a clause each). A proposal's `Status::` of `done` rests on a check that passed: where the check is now `not verified` the line says `open`, and names the clause.
   - `ux/proposals.adoc` and `verify-web-work-views.adoc`: `UX-V-04` stays `fail` with a routed finding, but the three `max-width` rules the finding named are gone at head (PLAN-249; the tab-title fix of the same record already carries such a note). Read the three views at head, add the note, and set the `Status::` of `UX-P-03` and `VD-P-04` to what the code and the guard (`pageWidth.test.ts`) say; do not re-run the check.
   - `verify-web-design-system.adoc:301` still says "18 conforms / 10 partial": the final matrix is 19 conforms and 9 partial.
   - **One counting rule, stated once in each record and applied to every row (Open Defect 27 D-4):** a check is `pass` only when every clause it names is verified; a check with a clause `not verified` and no `fail` clause is `not verified` and lists which clauses were verified; one `fail` clause makes it `fail`. The design-system record already uses it. Apply it to `verify-web-work-views.adoc` (`UC-V-10`, `UX-V-10`, `UX-V-11`, `UC-V-08` carry clauses `not verified` yet say `pass`) and to the matrix rows of `use-cases/analysis.adoc` (`UC-PLN-4`, `UC-PLN-2`, `UC-PRJ-1` are `conforms` on evidence that leaves named clauses unmeasured, while `UC-CTL-1` and `UC-CTL-3` were held at `partial` for the same reason): re-decide each row from its own evidence; a row is `conforms` only when the evidence covers every clause. Recount the tallies and the totals line after the change.
   - `CC-V-08` keeps a `fail` the PLAN-251 spec said to drop (the "numbers disagree" clause). Re-read the clause: the fixture is consistent (`FixtureConsistencyTest`), the 12-versus-3 cleanup clause rests on a screenshot only. Record it `fail` only if a measurement shows it, otherwise `not verified` with the reason; the "mock-fixture oddity" of `UC-V-08` (the overview counts the paused `relay-metrics` as running) is either shown by reading the fixture and the code or struck.
   - Small corrections of the same records: the cited `common.*.properties:427-432` are the lines 430-435 at head; "six arms" in the design-system record lists ×8/×4/×4 arms: say what was run; the 16 failing cases of `brand-s12-screenshots.spec.js` (`brand-mark-attention.svg` expected where `brand-mark.svg` was drawn, `nav-rail--bear` absent at 1280 px, one timeout) stay in `VD-V-04` but are listed there by case with the reason, so the later verification reads them.
 - Done when:
   - `grep -n "UC-V-08" doc/claude_review/use-cases/proposals.adoc` shows no `fail` for it; `grep -n "18 conforms" doc/claude_review/verification-results/verify-web-design-system.adoc` finds nothing (evidence order: `none`).
   - For each of the five proposal checks named above, the `Status::` of its proposal agrees with the verdict in the record it cites (read, one line per proposal in the progress record) (evidence order: `none`).
   - Each record states the counting rule once, its lead tally equals a count of its table (`grep -c` of the verdict cells, stated in the result), and `use-cases/analysis.adoc`'s totals line equals its row count (evidence order: `none`).
   - Every file named in this deliverable passes `asciidoc validate` and `verify-links` as the project provides them (evidence order: `none`).

2. **The web design documents say only what is built (Open Defect 25 D-1, D-2, D-3 and the stale sentences)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What:
   - `web-app/README.adoc` closure section and the PLAN-74 PR text say "Eighteen more keep AGREED"; the list names nineteen (11 shared, 8 web-app): write "Nineteen" and recount the 26 `AGREED` and 25 `FINAL` against the `Status:` lines of the 52 documents.
   - Three `FINAL` documents describe the speech role, which nothing implements (no `roles.speech` key in `pm-api/src/main/resources/messages/onboarding.en.properties`): `web-app/onboarding-steps-4-7.adoc:80-107` (`transcribe_browser` consent kinds), `onboarding-texts.adoc:80-83` ("the D4 voice package adds them to the pack"), `machine-settings.adoc:73-77` (speech consent withdrawal, linking `consents.adoc#speech`, which is `AGREED`). Set the three back to `AGREED` and name the open part in the README closure section, as the others are named.
   - `web-app/README.adoc:507` links `../README.adoc#conventions`; `doc/design/README.adoc:14` is `== Conventions` with no explicit anchor, so the id is `_conventions`: add `[#conventions]` to the heading (other documents link `#conventions`; grep them first) or change the link, whichever leaves every other link intact.
   - `components.adoc:161` says IconButton shows its label "from 768 px up (and that goes)" while `IconButton.svelte` has no such label; `:194` says `RowMenu` "today skips a disabled entry" while it delegates to `ActMenu`, which has `disabled` and `disabledReason`: rewrite both to what the code does, read at head.
   - Where one of these changes a `Status::` line of a proposal, deliverable 1 owns that line; do not edit it twice.
 - Done when:
   - `grep -n "Eighteen" doc/design/web-app/README.adoc` finds nothing; a count of `Status:: FINAL` and `Status:: AGREED` over `doc/design/shared` and `doc/design/web-app` equals the figures the README states (evidence order: `none`).
   - `grep -n "transcribe_browser" doc/design/web-app/*.adoc` finds it only in documents whose `Status:` is `AGREED` (evidence order: `none`).
   - `asciidoc verify-links` over `doc/design/` reports no broken anchor for `#conventions` (evidence order: `none`).
   - Every file named in this deliverable passes `asciidoc validate` (evidence order: `none`).

3. **The web design documents carry no plan ids (Open Defect 25 D-4)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What: `doc/design/README.adoc` states that the design carries no plan ids. PLAN-74 removed the two on the `/settings` row only. Eight design files and one terminal-client transcript still carry `PLAN-nn`: `navigation.adoc` (a table of them at `:393-411`), `components-chat.adoc`, `chat.adoc`, `machine-settings.adoc`, `interaction-affordances.adoc`, `needs-and-find.adoc`, `plan-view-interaction.adoc`, `brand-mark-mascot.adoc`, and one transcript (`grep -rn "PLAN-[0-9]" doc/design/` finds it). For each hit, remove the id and keep the statement it supports: state what is built, what is open, or point to the document that holds the decision; where a table's only content is the id (`navigation.adoc:393-411`), turn it into a statement of what the route does today or delete the row; never invent a statement the code does not support. A hit inside a quoted source or a historical record that must name the plan is kept and listed in the progress record with the reason.
 - Done when:
   - `grep -rn "PLAN-[0-9]" doc/design/ | grep -v "^doc/design/.*:.*\(quoted\|history\)"` lists only the hits recorded as kept, each with its reason (evidence order: `none`).
   - The `Status:` of a document whose open part moved is still true (read), and every changed file passes `asciidoc validate` and `verify-links` (evidence order: `none`).

4. **The terminal design documents and one check say what the code does (Open Defect 22 L3-1, L3-2; Open Defect 24 D-3; Open Defect 26 F1, F7)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What:
   - `terminal-client/14-transcripts-decisions.adoc:17,253`: the notes say "while the console has no decision chat ... the key is not advertised"; the terminal has a decision chat since PLAN-140 (`AnswerCommand`, `AnswerChatTest`); remove or rewrite both notes to what the key does now (read `AnswerCommand` and the transcript at `:258`).
   - `shared/decisions.adoc:130` still shows "answered in the web app (iPad); the chat has ended"; the terminal prints `decision.chat.answered` (`14-transcripts-decisions.adoc:258`), which names no channel: make the shared document say what both clients show without naming a channel the terminal does not.
   - `terminal-client/04-console.adoc:182` ties the console's reconnect to the verbs' on-demand start; `PmConsole.java:399-401,737` reads the refresh and the event stream with `runtime(false)` and the comment "Never starts the runtime". Say what the console does.
   - `terminal-client/04-console.adoc:27` has `xref:15-overview.adoc#overview[The Overview]`; `15-overview.adoc` has no `[#overview]` anchor (its anchors include `overview-ways`, `full-screen`, `full-screen-layout`, `full-screen-brand`, `full-screen-grid`). The sentence is about `/` staying the list filter inside the overview: point it at `#full-screen`. Grep every other `#overview` xref in `doc/` and fix each broken one.
   - `claude_review/cli/visual-design/verification.adoc:30` (`CLI-VD-V-02`) says "No raw `ESC[` and no glyph literal outside `Style` and `Glyphs`". `RawEscapeGuardTest` exempts two input-key constants (`INPUT_KEY_CSI`, the page-up and page-down keys at `TuiKeyRegistry.java:124-125`, which are keys and not styling) and its Javadoc gives that reason. Word the check as the guard proves it: no raw `ESC[` styling sequence outside `Style`, no glyph literal outside `Glyphs`, with the two input-key constants named as the exemption. Add a dated note to the check; if `verify-cli-presentation.adoc` (the running PLAN-63's record) has recorded the check as `fail` at the old wording, leave that record untouched: it records what was read.
 - Done when:
   - `grep -n "has no decision chat\|no decision chat" doc/design/terminal-client/14-transcripts-decisions.adoc` finds nothing; `grep -n "iPad" doc/design/shared/decisions.adoc` finds no sentence that names a channel for the terminal's answered-elsewhere text (evidence order: `none`).
   - `grep -n "#overview\b" doc/design/terminal-client/*.adoc` finds no xref to a missing anchor, and `asciidoc verify-links` over `doc/design/terminal-client/` reports 0 broken (evidence order: `none`).
   - `grep -n "outside" doc/claude_review/cli/visual-design/verification.adoc` shows the `CLI-VD-V-02` wording with the exemption named (evidence order: `none`).
   - Every file named in this deliverable passes `asciidoc validate` (evidence order: `none`).

5. **ADR 003 and the bundle manifest cite what they claim (Open Defect 21)**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: documenter
 - What: PLAN-251 corrected ADR 003 but left claims no page named in the ADR supports. For each, read the vendor page named, at head, and either cite it (the URL and what the page says) or mark the statement `not read`; never keep a claim on the landing record's word. The statements: the Codex permission profile "a narrower entry reopens a denied subtree", "a deny-read glob is snapshotted per process", "a legacy `sandbox_mode` overrides profiles", and the Codex seccomp, MXC and protected paths (`.git`, `.agents`, `.codex`, `.aws`) the ADR now says were read; the step-up posts (WorkOS, MojoAuth) said to be "re-read on 2026-12-09" while PLAN-24 recorded them as not re-read (state the date the page was really read); the manifest `02-bundle-manifest.adoc:337` clause "workspace-write restricts writes and permits reads" (the ADR says the `workspace-write` path list is "not on either page"); the Gemini-to-Antigravity mapping in `02-bundle-manifest.adoc:339` (`01-harness-detection.adoc` gives none: say it is an inference, or cite the page). A harness that cannot fetch a page records that page `not read` and keeps the claim out of the normative text.
 - Done when:
   - Each statement above has, in ADR 003 or the manifest, either a URL with the date it was read or the words `not read`; the progress record lists the pages read (URL, date) one per line (evidence order: `none`).
   - `grep -n "re-read on 2026-12-09" doc/adr/003-operator-channel-sandbox-first.adoc` finds nothing unless the page was really read that day (evidence order: `none`).
   - Both files pass `asciidoc validate` and `verify-links` (evidence order: `none`).
   - **Sonar:** every change of this plan is under `doc/`; CI skips `build` and `sonar-build`, so say in the landing message that the Sonar read is `unknown` (an `undecidable`, never `0`).

## Standing Constraints

- **Documents only.** No change to source, tests, the catalogue, the mock or any configuration; if a statement is wrong because the CODE is wrong, report the code defect in the landing message and correct the document to what the code does today.
- **Read the code, the page and the record at the head** before changing a statement; the line numbers of this spec were read at `main` `ca4666c3` and drift.
- **Validators.** The AsciiDoc validator and the link check as the project provides them (`pm-documents:ref-asciidoc`); the four proposals files and the design documents carry pre-existing `missing_header` errors (PLAN-74 residue): do not count them as new, and list the count before and after.
- **No check is re-run** unless a deliverable says so; a record is corrected from the evidence it already holds, and a verdict the evidence does not hold becomes `not verified` with the reason.
- **Ports of this plan:** mock web port `22530`, app port `22531` (`AGENTS.md` § Ports); the plan starts neither.
- **Order of evidence.** All deliverables are documents: `none`.
- **ZERO Sonar findings is not measurable here** (documents only): state `sonar_open_new_issues=unknown`, never `0`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green; the Sonar condition is `unknown` for a documents-only change, which the operator accepted twice for the same kind of pull request, and the plan states it. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Other plans:** the running PLAN-63 reads these documents and writes its own result document (`verify-cli-presentation.adoc`) and the CLI matrices; the code plan PLAN-254 may edit `doc/design/terminal-client/15-overview.adoc` and `shared/needs-and-find.adoc`. Whichever merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, per proposal line of deliverable 1 its old and new `Status::`, the plan-id hits kept with their reasons, the vendor pages read with their dates, the validator counts before and after, and every unmet Done-when. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: the proposal `Status::` lines contradict the PLAN-251 verdicts at `use-cases/proposals.adoc:142` (UC-P-06 `UC-V-08` fail), `cross-cutting/proposals.adoc` (CC-V-02 fail, CC-V-08, CC-V-04 open) and `visual-design/proposals.adoc` (VD-V-04, VD-V-02 pass) — read at `doc/claude_review/{use-cases,cross-cutting,visual-design}/proposals.adoc`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: `verify-web-design-system.adoc:301` says "18 conforms / 10 partial" — read at `doc/claude_review/verification-results/verify-web-design-system.adoc:301`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: three `FINAL` web documents describe the unbuilt speech role — read at `doc/design/web-app/onboarding-steps-4-7.adoc:80-107`, `doc/design/web-app/onboarding-texts.adoc:80-83`, `doc/design/web-app/machine-settings.adoc:73-77`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: `web-app/README.adoc:507` links `../README.adoc#conventions` and `doc/design/README.adoc:14` is `== Conventions` without an explicit anchor — read at `doc/design/web-app/README.adoc:507`, `doc/design/README.adoc:14`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: `components.adoc:161` and `:194` describe IconButton's label and RowMenu's disabled entry as they were before the code changed — read at `doc/design/web-app/components.adoc:161,194`, `pm-web-app/src/lib/components/IconButton.svelte`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: eight design files and one transcript still carry `PLAN-nn` — read at `doc/design/web-app/navigation.adoc:393-411` and the grep of `doc/design/`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: `14-transcripts-decisions.adoc:17,253` say the console has no decision chat; `shared/decisions.adoc:130` shows "answered in the web app (iPad)" — read at `doc/design/terminal-client/14-transcripts-decisions.adoc:17,253`, `doc/design/shared/decisions.adoc:130`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: `04-console.adoc:27` links `15-overview.adoc#overview`, an anchor that does not exist; `04-console.adoc:182` ties the console's reconnect to an on-demand start while `PmConsole.java` reads with `runtime(false)` — read at `doc/design/terminal-client/04-console.adoc:27,182`, `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:399-401,737`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: `RawEscapeGuardTest` exempts `INPUT_KEY_CSI` for the two page-key constants of `TuiKeyRegistry.java:124-125`, while `CLI-VD-V-02` says "outside `Style` and `Glyphs`" without an exemption — read at `pm-operator/src/test/java/de/planmarshall/operator/tui/RawEscapeGuardTest.java`, `doc/claude_review/cli/visual-design/verification.adoc:30`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- OBSERVED: ADR 003 carries Codex and step-up statements with no per-claim source — read at `doc/adr/003-operator-channel-sandbox-first.adoc:72-100`, `doc/specification/harness-integration/02-bundle-manifest.adoc:337,339`
  - verdict: corroborated | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: read at ca4666c3 / cd7cb489 by read-only leaves on 2026-12-10 (landings/PLAN-74.md, landings/PLAN-251.md, the PLAN-63 findings verification)
- HYPOTHESIS: the matrix rows `UC-PLN-4`, `UC-PLN-2` and `UC-PRJ-1` say `conforms` on evidence that leaves a named clause unmeasured — confirm/refute against `doc/claude_review/use-cases/analysis.adoc` and the record's own clauses (verify-at-outline)
- Verify-first clause: the line numbers were read at `ca4666c3`; PLAN-63 (running) and PLAN-254 may have changed neighbouring documents. Re-read every anchor at the head before scoping; a claim that no longer holds is dropped and recorded, never fixed on a belief.
  - verdict: unverifiable | checked_at: ca4666c3 | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/claude_review/use-cases/proposals.adoc`
- OBSERVED: `doc/claude_review/cross-cutting/proposals.adoc`
- OBSERVED: `doc/claude_review/visual-design/proposals.adoc`
- OBSERVED: `doc/claude_review/ux/proposals.adoc`
- OBSERVED: `doc/claude_review/verification-results/verify-web-design-system.adoc`
- OBSERVED: `doc/claude_review/verification-results/verify-web-work-views.adoc`
- OBSERVED: `doc/claude_review/use-cases/analysis.adoc`
- OBSERVED: `doc/design/README.adoc`
- OBSERVED: `doc/design/web-app/README.adoc`
- OBSERVED: `doc/design/web-app/onboarding-steps-4-7.adoc`
- OBSERVED: `doc/design/web-app/onboarding-texts.adoc`
- OBSERVED: `doc/design/web-app/machine-settings.adoc`
- OBSERVED: `doc/design/web-app/components.adoc`
- OBSERVED: `doc/design/web-app/navigation.adoc`
- OBSERVED: `doc/design/web-app/components-chat.adoc`
- OBSERVED: `doc/design/web-app/chat.adoc`
- OBSERVED: `doc/design/web-app/interaction-affordances.adoc`
- OBSERVED: `doc/design/web-app/needs-and-find.adoc`
- OBSERVED: `doc/design/web-app/plan-view-interaction.adoc`
- OBSERVED: `doc/design/web-app/brand-mark-mascot.adoc`
- OBSERVED: `doc/design/shared/decisions.adoc`
- OBSERVED: `doc/design/terminal-client/04-console.adoc`
- OBSERVED: `doc/design/terminal-client/14-transcripts-decisions.adoc`
- OBSERVED: `doc/claude_review/cli/visual-design/verification.adoc`
- OBSERVED: `doc/adr/003-operator-channel-sandbox-first.adoc`
- OBSERVED: `doc/specification/harness-integration/02-bundle-manifest.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): the running PLAN-63 reads these documents and writes `verify-cli-presentation.adoc` and the CLI matrices (documents only, never a block); the code plan PLAN-254 may touch `15-overview.adoc` and `needs-and-find.adoc` (documents, never a block); every other hit is an archived plan.
- Adjacent to: the running PLAN-252 (web code; no shared file), the web final verification PLAN-75 (reads the web records and design documents after this plan; it should run after this plan has merged)

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-253-documents-reconciled-after-three-landings.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

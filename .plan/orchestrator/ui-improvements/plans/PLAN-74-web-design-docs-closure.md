# PLAN-74: Web: Design Documents Closed

epic: ui-improvements
workstream: WS-03

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict RE-SCOPE, stays `parked`. D1 (README structure) is moot (dropped by the 2026-11-06 amendment); D3 and D4 are done on `main` (PLAN-108 #362, `ddcab793`; `components.adoc` holds no plan number). The only open deliverable is D2: mark each of the 43 proposals (ux 12, visual-design 9, cross-cutting 9, use-cases 13; `[#...-P-nn]` anchors) done or dropped in the four `claude_review/*/proposals.adoc` (the design README has a no-plan-ids rule), and set `FINAL` per document only when its package is done and it has no "Texts to add" row (today only `shared/plan-overview.adoc:183`, `overview.needs.integrity_hold`, whose key is not built). Today every design document is `AGREED`.
> - Drop PLAN-72 and PLAN-73 as hard gates (it still needs the packages it marks done). The routed item "mock states for the three not-verified UC-V-05 clauses" is not in the spec: add it or drop it (the operator's word). Validators (`docs review`, `validate`, `verify-links`) in place of `doc-review`. Docs only: overlap with PLAN-192's `navigation.adoc` / `components.adoc` never blocks.
> - Open for the operator: close the docs after the UI-audit wave, or now with `FINAL` only where nothing is outstanding. Not merged into PLAN-75 (a closure plan would verify itself).

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): it runs after the UI-audit wave (the running four and the web emits of the ready list), not now.

> **Landing note 2026-12-03 (PLAN-192 landed, #700 `44afd776`; `landings/PLAN-192.md`):** the plan and epic pages host the chat in `ObjectPage`'s side column (`chat=open` reader and per-subject store in `chat/registry.ts` are done), PLAN-192 is no longer running: drop it from any overlap or gate line, and re-read every anchor in `PlanView`, `EpicView`, `ObjectPage`, `WorkControlPanel` (chat block moved from `:1166-1200`), `ChatPanel` and `AppShell` at emit. PLAN-192 left `ChatPanel`'s CSS alone (its `max-width: 768px` site is still there).

> **Landing note 2026-12-04:** PLAN-210 (#711) landed: `process-designer-texts.adoc` carries 5 more rows and `process-designer.adoc#layout` one sentence; re-read before the closure.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped. Stays `parked` (the operator's timing: after the UI-audit wave). D3 and D4 done (PLAN-108 #362), D1 dropped, D2 open. Facts that bind over the body:
>
> - "Texts to add" has TWO tables, not one: `plan-overview.adoc:183` (row `overview.needs.integrity_hold`, `:188`) and `web-app/chat.adoc:325` (`web.voice.browser_choice`; VoiceInput is unbuilt and unowned). Neither document can be set `FINAL`. 24 documents carry a `|Key |English |German` header (not nine); ADR 002 limits the conversion, so name them as residue.
> - Setting `FINAL` edits the `Status:` line of up to about 50 design files (`doc/design/shared/*.adoc`, `doc/design/web-app/*.adoc`, all AGREED today); the surface lists only `web-app/` and `shared/intent-and-outline.adoc`: add `doc/design/shared/` or drop the `FINAL` part. `README.adoc:493` carries plan ids (`PLAN-60`, `PLAN-85`), against the no-plan-ids rule the spec cites.
> - The Depends-on declaration (PLAN-72, PLAN-73) conflicts with the cleanup note that drops them as hard gates: reconcile at emit.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). D1 is moot; D3 and D4 are done by `ddcab793` (PLAN-108, #362: no PLAN-100 remains in `doc/design`). D2 is open: none of the four `proposals.adoc` carries a done or dropped mark, and no design file reads FINAL (59 carry AGREED). Two cautions bind the outline: no design file can become FINAL while two 'Texts to add' tables exist (`shared/plan-overview.adoc:183`, `web-app/chat.adoc:325`), and `web-app/README.adoc:493` names PLAN-60 and PLAN-85 against the no-plan-ids rule. The FINAL edit reaches up to 59 design files, beyond the declared surface: the outline lists them. The Expected Surface block is duplicated; the first is binding.

## Objective

Close the design documents of the web review: rewrite "Visual Language", update view density and interaction affordances, add `components.adoc`, add the next-action rule to the principles, and mark every proposal done or dropped with a reason (UX-S-13, VD-S-09).

Source of this plan (read before scoping):

- `doc/claude_review/ux/plan.adoc (UX-S-13)`
- `doc/claude_review/visual-design/plan.adoc#VD-S-09`
- `doc/claude_review/visual-design/proposals.adoc#VD-P-09`

## Deliverables

1. **Web-app design**
   - What: `doc/design/web-app/README.adoc`: structure, principles with the next-action rule, Visual Language v2. (The other design documents are written by the plans that do the work, as the repository rule says: `view-density-and-filtering.adoc` by `PLAN-43` (templates replace layout modes), `interaction-affordances.adoc` by `PLAN-47` (overflow menu, keyboard), `components.adoc` by `PLAN-35`; this plan only checks that they exist and are linked from the README.)
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The documents pass `doc-review` (under the runbook lane its checker `trace.py` does not run, so `pm-documents:ref-documentation` `docs review` and `pm-documents:ref-asciidoc` `validate` and `verify-links` stand in for it, clean, as PLAN-06 and PLAN-07 ran them), and `components.adoc`, `view-density-and-filtering.adoc` and `interaction-affordances.adoc` are linked from the README and state what the shipped views do (evidence order: `none`)
2. **Proposal status**
   - What: Every proposal of `doc/claude_review/{ux,visual-design,cross-cutting,use-cases}/proposals.adoc` is listed as done (with its plan) or dropped (with a reason) in `doc/design/web-app/README.adoc`.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - No proposal is unaccounted for (evidence order: `none`)
3. **Design leftovers of the reports landing (from PLAN-102)**
   - What: (a) `doc/design/web-app/components.adoc` ~59 names `PLAN-100` in lasting design text: state the reason without a plan number. (b) `RowMenu` skips disabled entries on the arrow keys while `components.adoc` ~80 says the ActionBar's arrow keys reach disabled entries with their reason: name the divergence or remove it. (c) `doc/resources/diagrams/web-component-row-menu.svg` draws "Copy link" and "Archive", which the product menu does not have, and its annotation labels (x=290 in a 360-wide viewBox) probably clip: redraw from the shipped menu. (e) From the landing of PLAN-105 (`landings/PLAN-105.md` defect 14): the product `RowMenu` popup is `position:absolute; z-index:10` with no collision handling while `BottomBar` is sticky at `z-index:20` at ≤767 px, so a row near the bottom of the viewport can open its menu under the bar (L: the landing's "refuted" rests on a fixture CSS change only): decide in `components.adoc` and fix with a measured test at 390 px. (d) The reports token filter (`queryTokens`, a token with a letter or digit) is local to `ReportsView`; state the shared filter rule once in the design and in `utils/filterText.ts`, so other filterable views treat "..." the same way (`landings/PLAN-102.md` defects 14 and 16).
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation, pm-documents:ref-svg-diagrams
   - Done when:
     - The documents pass the checks of deliverable 1 and the diagram matches the shipped menu (evidence order: `none`)
4. **Shared designs write times in the form of the rule (from the verification of PLAN-18)**
   - What: `doc/design/shared/texts-and-languages.adoc#time` (lines ~127-194) specifies an age in a list as `9 d ago` / `vor 9 T` with the units `s`, `min`, `h`, `d` and no unit for weeks, but the shared wireframes write other forms (`inbox/plan-18-verify-shared-foundation-001.md`, verified by the orchestrator at `origin/main` 2026-11-06): `work-actions.adoc:332` ("2 days ago"), `paired-devices.adoc:24` ("last used 5 weeks ago"), `project-explorer.adoc:31` ("5 weeks ago"). The rule for ages is decided by PLAN-34 deliverable 4 (it lands first: this plan waits on a long chain); if it has not landed, decide it here. The rule is silent beyond 30 days and on `yesterday` and `just now`, while the web `format.ts` renders months through `Intl.RelativeTimeFormat` and `ProjectsCommand` prints `yesterday`, `N weeks ago`, `N months ago`, `just now` (`landings/PLAN-18.md` defect 4): either add rows for months, `yesterday` and `just now` (and weeks if wanted), in the German pack too, binding `format.ts` and `ProjectsCommand`, or rewrite everything to `N d ago`; state the choice in the pull request and in the operator's Open Defects entry. Then rewrite the shared wireframes in that form, including `project-explorer.adoc:26, 71` (a second statement of the rule) and `plan-overview.adoc:141`. The client designs (`terminal-client/08`, `15`, `17`, `18`, `19`) are PLAN-34's deliverable 4.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - `git grep -nE "(weeks?|months?|years?) ago|[ (]yesterday[ )]?$" -- doc/design/shared` names no form the decided rule does not have (a retention setting in days is not one) (evidence order: `none`)
## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- No new dependency or plugin unless this spec names it as approved by the operator.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks, with one exception. CI skips `build`, `quarkus-alignment` and `sonar-build` when every changed file of the pull request matches the organisation's docs-only ignore list (`**/*.adoc`, `**/*.md`, `doc/**`, `.plan/**` and the further globs of `build-paths-filter-spec`), because such files change nothing a build or an analysis produces. When the pull request's changed files all match that list, `build / conclusion` passed and `build / sonar-build` is skipped, the `undecidable` read is the expected outcome: record it as `undecidable (docs-only skip)` and it does not block. A changed file outside the list runs the full build, and the rule above applies unchanged.

## Claim Labels

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/ux/plan.adoc (UX-S-13)`, `doc/claude_review/visual-design/plan.adoc#VD-S-09` — read at `doc/claude_review/ux/plan.adoc`
  - verdict: corroborated | checked_at: 9299b03e2ddcb7514e04bdb784264991ee8f0f70 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ux/plan.adoc:86,100 UX-S-13; visual-design/plan.adoc:69,79 VD-S-09; visual-design/proposals.adoc:217 VD-P-09; re-read at 9299b03e (#784/#786 touched only claude_review analysis and result files)
- Re-grounded note at HEAD 94bbefe1 (cleanup 2026-11-02): doc/design/web-app/components.adoc now exists (added by PLAN-35, 5650c41e), so the 'add components.adoc' part of the deliverables is already partly done and must be reworked as 'update'; README.adoc, brand-mark.adoc and theme-readability.adoc exist and changed since the anchor.
  - verdict: corroborated | checked_at: 9299b03e2ddcb7514e04bdb784264991ee8f0f70 | by: ui-improvements/cleanup | rescoped: n/a | evidence: web-app/components.adoc:15 and web-app/README.adoc:12 Status AGREED at 9299b03e; git diff db8b2383..HEAD -- doc/design is empty
- RESCOPE at outline (design audit 2026-11-02): no done/dropped list with PLAN ids in web-app/README (Z2); the web-app design status FINAL becomes AGREED (R7-3/R7-4), and the same rule covers the new web-app/components.adoc:15 FINAL.
  - verdict: corroborated | checked_at: 9299b03e2ddcb7514e04bdb784264991ee8f0f70 | by: ui-improvements/cleanup | rescoped: n/a | evidence: 59->60 design files carry AGREED, none FINAL, no PLAN-100 in doc/design at 9299b03e; the tension with the 2026-12-03..07 notes (D2 sets FINAL) stands
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 9299b03e2ddcb7514e04bdb784264991ee8f0f70 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface


- OBSERVED: `doc/design/web-app/` — present at HEAD 1cc0e10e
- OBSERVED: `doc/design/shared/intent-and-outline.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/ux/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/visual-design/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/cross-cutting/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/use-cases/analysis.adoc` — present at HEAD 1cc0e10e
- OBSERVED: `doc/claude_review/ux/proposals.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/claude_review/visual-design/proposals.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/claude_review/cross-cutting/proposals.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/claude_review/use-cases/proposals.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)
- OBSERVED: `doc/design/shared/plan-overview.adoc` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `doc/design/web-app/chat.adoc` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)
- OBSERVED: `doc/design/web-app/README.adoc` — present at `bb87b4e0` (cleanup 2026-12-08, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-72, PLAN-73
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-72` (`web-token-cleanup-lint`), `PLAN-73` (`web-text-guard-failing`)
- Overlaps with: none known at staging
- Adjacent to: none

## Design Review 2026-11-06 (Amendment)

Source: `inbox/archive/design-review/design-review-010.md` § Per-plan instructions (PLAN-74). **Scope change:**

- **Deliverable 1 is dropped** (writing the `web-app/README.adoc` structure, principles and visual language): D1 and D2 write
  the README.
- **Deliverables 3 and 4 move out** to the new runbook `PLAN-108` (`web-design-docs-residue`), which has no dependency on
  `PLAN-72` / `PLAN-73` and runs before D1; not in parallel with `PLAN-107` (both touch `RowMenu.test.ts`).
- **It keeps deliverable 2** (the proposal-status list) **and setting `FINAL`**, after D1–D4 and their implementations: it
  closes the docs; it does not write them. The Dependencies line above is replaced by: D1–D4 merged and their implementation
  packages landed, then `PLAN-72`, `PLAN-73`.

Queue status: `parked`; the orchestrator re-grounds this spec (deliverables, Expected Surface) when it is restarted.

## Re-Grounding 2026-11-14 (cleanup)

Verdicts persisted per claim at `dc811fb3` (`corpus set-verdict`, by `ui-improvements/cleanup`). Read before the outline:

- Already done: D3 and D4 (ddcab793, PLAN-108 #362); README and `components.adoc` already read AGREED. Re-scope at outline to what is left.

## Re-Grounding 2026-11-22 (cleanup, at `7b60cec0`)

Verdicts persisted per claim by `ui-improvements/cleanup` (`corpus set-verdict`, origin/main `7b60cec0`; sibling repos read at their local refs only). Contradicted claims are stamped `rescoped: yes` with the corrections below; read before the outline:

- Stale body: D3 and D4 are DONE (`ddcab793`, PLAN-108 #362: `age` rule decided, wireframes rewritten; `components.adoc` holds no PLAN-100), D1 is dropped by the amendment. Only D2 (the proposal-status list) and setting the final status remain. Parked.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted. D1, D3 and D4 are done (`README.adoc:20-22` links; PLAN-108 #362); stays parked.
- **D2** conflicts with the no-plan-ids rule of the design README: put the per-proposal status in `doc/claude_review/{ux,visual-design,cross-cutting,use-cases}/proposals.adoc` and set FINAL per document only when its package is done (`doc/design/README.adoc:20`).

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Gate:** it waits on PLAN-72 and PLAN-73, and on the D4 chat implementations.
- **Do not absorb the PLAN-71 findings.** #606 (`e87b1735`) fixed `UC-V-02`/`UC-V-03` and `UC-P-03` directly.
- **Do not set FINAL** on a document whose "Texts to add" table still has a row. Today that is only `shared/plan-overview.adoc:183`.
- Nine web-app documents still restate `|Key |English |German` rows: chat, entry, machine-settings, navigation, needs-and-find, onboarding-texts, plan-view-interaction, process-designer-texts and view-density-and-filtering.
  - ADR 002 limited its conversion to 10 documents, so converting these is not this plan's work.
  - Name them as residue in the closure record.
- Still open: `analysis.adoc` UC-ONB-4 is unmoved after #606. The move needs a `UC-V-05` re-run, which no plan owns.

## Cleanup Re-Grounding 2026-12-09 (`ui-improvements/cleanup` at `db8b2383`; NOT an emit)

Claims 0 to 2 corroborated again, claim 3 procedural. Two things the emit must settle, neither a code contradiction: (1) claim 2 says FINAL becomes AGREED (59 design files already carry AGREED, none FINAL; `README.adoc:12` and `components.adoc:15` read AGREED), while the 2026-12-03 to 12-07 notes say D2 sets FINAL; the outline must pick one wording. (2) Two "Texts to add" tables are still open, `shared/plan-overview.adoc:183` and `web-app/chat.adoc:325`: `overview.needs.integrity_hold` and `web.voice.browser_choice` are in no pack, so no document can be FINAL until they are added or dropped. Of the four `proposals.adoc` files only the use-cases one carries a `Status::` field (DRAFT, :189, :221); no proposal is marked done or dropped.

## Re-Grounding 2026-12-09 (after PLAN-41 #784, PLAN-65 #786 and the ledger land #789; read-only, at `main` `9299b03e`; NOT an emit; binds over the body and the earlier notes where they differ)

The claim verdicts are re-stamped `corroborated` at `9299b03e`: `doc/design/` is unchanged since `db8b2383` (`git diff db8b2383..HEAD -- doc/design` is empty), `components.adoc:15` and `README.adoc:12` read AGREED, 60 design files carry AGREED and none FINAL. The four stale marks came only from the declared surface: #784 added `verification-results/verify-web-design-system.adoc` and `verify-web-texts.adoc`, #786 added `verify-web-work-views.adoc` and rewrote passages of `use-cases/analysis.adoc`.

What the two verification landings change for this plan (`landings/PLAN-41.md`, `landings/PLAN-65.md`; Open Defects 19 and 20):

- `doc/claude_review/use-cases/analysis.adoc` matrix rows moved by PLAN-65 (`UC-SYS-1`, `UC-CTL-1`, `UC-CTL-3`, `UC-PLN-4`, `UC-PLN-5`, totals 39) rest partly on evidence the PLAN-65 record contradicts (PLAN-65 landing L3-3, L3-2): read the landing before this plan touches those rows, and do not copy a `conforms` into the design text.
- The seven-phase gap (`PhaseLabel.svelte:7-14` six keys against `doc/design/shared/plan-view.adoc:45` seven) is filed three times (PLAN-41 `CC-V-02`, PLAN-65 `UC-V-06`); this plan owns no code, so deliverable 1 and 2 may only name it, never mark a proposal done on it.
- Four web checks fail with no owner (`VD-V-05b`, `CC-V-04`, `UX-V-04`, `UX-V-06`, `UX-V-08`): a proposal whose check fails is not "done" in the proposal-status list of deliverable 2.
- The two result documents carry known defects (PLAN-41 `VD-V-04` cites a skipped mascot spec as green; PLAN-65's `UC-V-08` finding was never filed): this plan does not repair them; they are a follow-up candidate the operator words.
- PLAN-65's 11 `pass` rows do not close any design proposal by themselves.

The running-plan overlap that held this plan behind PLAN-65 is gone: PLAN-65 shipped; no plan is running.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-74-web-design-docs-closure.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests (and, where a deliverable says so,
the sibling repository `plan-marshall-documentation`). It creates and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

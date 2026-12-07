# PLAN-24: Terminal: Decision Record for a Proof of Presence

epic: ui-improvements
workstream: WS-05

> Staged plan spec — one shippable unit of work, ready for hand-off on the `runbook` lane.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP, stays `parked`: the operator's hold of 2026-11-16 and 2026-11-18 stands. In the documentation repository `later-improvements.adoc` still lists L-1 as deferred and no roadmap item schedules it. Re-ground only when the operator plans an L-1 milestone or records a decision on L-1.
> - Still all open: D1 the ADR (clients `doc/adr/` holds 001 and 002, so this is 003), D2 the requirement edit (cross-repository), D3 `doc/plans/proof-of-presence.adoc` (absent). The spec's three options differ from L-1's own list in the documentation (operator passphrase with PBKDF2, OS presence, device roles / step-up): the ADR needs one reconciled option set.
> - PLAN-63's check CLI-CC-V-08 ("the decision exists") stays `not verified` while this is parked. No overlap with a running plan.

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): the hold stands (decided 2026-11-18); nothing changes.

> **Re-grounding 2026-12-06 (cleanup, read-only, at `main` `89d3df45`; NOT an emit).** Verdicts stamped (`by: ui-improvements/cleanup`). The HOLD stands; no deliverable is done (`doc/adr/` holds 001, 002 only). Facts that bind over the body if it is ever emitted:
>
> - The ADR is `doc/adr/003-*.adoc` in THIS repository (binding notes of 2026-11-25 and 2026-11-28), not in the documentation repository; the body and the Standing Constraints still say the latter. Add the `doc/adr/README.adoc` row to the surface.
> - The option set must be reconciled with L-1 (`later-improvements.adoc:24-26`: operator passphrase PBKDF2, OS presence, device roles / step-up); the spec names paired-device, OS presence and keychain token. D2 also edits `02-operator-channel.adoc:140`.
> - The "HEAD c4dc9bb4" and "HEAD 3dea04b2" stamps are stale. No landed plan touches this spec.

> **Re-grounding 2026-12-07** (cleanup, read-only, at `main` `616e64c6`; NOT an emit; binds over the body and the earlier notes where they differ; the claim verdicts are stamped `by ui-improvements/cleanup`). HELD by the operator: L-1 stays deferred, no milestone is scheduled. The ADR location is contradictory: the body and the Standing Constraints say `plan-marshall-documentation`, the notes of 2026-11-25 and 2026-11-28 say `doc/adr/003-*.adoc` in THIS repository (the notes bind). The option set must be reconciled with L-1's three open bullets (`later-improvements.adoc:21-26`, read at the sibling repository's local ref, 2026-11-30).

## Objective

Write the decision record for replacing the operator gate with a proof of presence a model cannot produce (three options, cheapest first), let the operator decide, change `PM-SEC-3` and `L-1`, and plan the runtime and client work as a work package (CLI-CC-S-06; CLI-CC-P-05 "later").

Source of this plan (read before scoping):

- `doc/claude_review/cli/cross-cutting/plan.adoc#CLI-CC-S-06`
- `doc/claude_review/cli/cross-cutting/proposals.adoc#CLI-CC-P-05`

## Deliverables

1. **Decision record**
   - What: An ADR in `plan-marshall-documentation` with the options paired-device confirmation, OS user-presence check, operator-only keychain token; the runtime verifies the proof per act.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The ADR exists and the pull request records the operator's decision (evidence order: `none`)
2. **Requirement change**
   - What: `PM-SEC-3` and `L-1` state the decided proof.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The requirement documents pass `doc-review` (evidence order: `none`)
3. **Work package**
   - What: A work package file in `doc/plans/` and its row in `doc/plans/README.adoc`.
   - Persona: plan-marshall:persona-documenter
   - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
   - Done when:
     - The package is listed `open` with its dependencies (evidence order: `none`)

## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); every open issue is fixed in a commit of THIS pull request, and a dismissal is made only on the operator's selection. State `sonar_open_new_issues=N` in the landing message. This is a merge gate, not a deliverable's Done-when.
- No new dependency or plugin unless this spec names it as approved by the operator.
- The ADR and the requirement change land in `plan-marshall-documentation` through its own pull request.
- This project analyses its pull requests with SonarCloud (project `plan-marshall_pm-mcp-clients`, `.github/project.yml`; provider `plan-marshall:workflow-integration-sonar` and step `default:sonar-roundtrip` in `.plan/marshal.json`) — treat it as `sonar: configured` even where `runbook_lane resolve` reports `not_configured` (its `credentials_config` block is missing; see the epic's Watches). An open Sonar issue is fixed in a pushed commit, or dismissed with a stated reason recorded as `{issue-key}: {reason}` in the run's progress record and transmitted through the plan-less transition verb, `plan-marshall:workflow-integration-sonar:sonar_rest transition --issue-key {key} --transition {falsepositive|wontfix}`. A dismissal the run cannot transmit is a blocker, never a silent pass. The merge gate reads the open-issue count at the head — `0` confirmed, or every remaining issue dismissed — and an `undecidable` read blocks, with one exception. CI skips `build`, `quarkus-alignment` and `sonar-build` when every changed file of the pull request matches the organisation's docs-only ignore list (`**/*.adoc`, `**/*.md`, `doc/**`, `.plan/**` and the further globs of `build-paths-filter-spec`), because such files change nothing a build or an analysis produces. When the pull request's changed files all match that list, `build / conclusion` passed and `build / sonar-build` is skipped, the `undecidable` read is the expected outcome: record it as `undecidable (docs-only skip)` and it does not block. A changed file outside the list runs the full build, and the rule above applies unchanged.

## Claim Labels

- OBSERVED: the review of 2026-10-25 states this work in `doc/claude_review/cli/cross-cutting/plan.adoc#CLI-CC-S-06`, `doc/claude_review/cli/cross-cutting/proposals.adoc#CLI-CC-P-05` — read at `doc/claude_review/cli/cross-cutting/plan.adoc`
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: cross-cutting/plan.adoc:58-59 CLI-CC-S-06; proposals.adoc:97-98; verification.adoc:58-62
- HOLD (design audit 2026-11-02, inbox design-audit-001): the plan turns L-1 into PM-SEC-3 text, a package and an ADR while its milestone is unplanned. Do not emit; either rescope it to an operator decision recorded on L-1, or keep it held until the milestone is planned.
  - verdict: corroborated | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: later-improvements.adoc:17-26 (sibling repo local ref 6661b0d); 02-operator-channel.adoc:140
- Verify-first clause: the review was written against HEAD `c4dc9bb4` and read code only to confirm causes. Before each deliverable, re-read the named files at the current HEAD and confirm or refute every HYPOTHESIS above; a refuted cause re-scopes the deliverable and is reported, never silently worked around.
  - verdict: unverifiable | checked_at: 616e64c6 | by: ui-improvements/cleanup | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/plans/README.adoc` — present at HEAD c4dc9bb4
- OBSERVED: `doc/plans/proof-of-presence.adoc` — absent at HEAD c4dc9bb4; created by this plan
- OBSERVED: `doc/specification/cli-and-security/02-operator-channel.adoc` — present at HEAD 3dea04b2 (cleanup 2026-11-25, declared surface understated)

## Dependencies and Sequencing

- Depends on: PLAN-14
- Dependency notes (moved out of the declaration by the cleanup of 2026-12-05, which holds plan ids only so that `corpus dependencies` can read it; the text is unchanged): `PLAN-14` (`cli-gate-scope`)
- Overlaps with: none known at staging
- Adjacent to: none

## Re-grounding 2026-11-07 (cleanup)

Checked at `aa3a9be3`. Still HELD (design audit 2026-11-02, milestone unplanned): the sibling repository `plan-marshall-documentation` has no ADR or option text for L-1 (it appears only in `doc/later-improvements.adoc` and `doc/requirements/08-security.adoc`); `doc/plans/proof-of-presence.adoc` is absent. The deliverables put the ADR and the requirement change in that sibling repository (`doc/Requirements.adoc`, `doc/requirements/08-security.adoc`, `doc/later-improvements.adoc`, the ADR file): they are not in this repository's Expected Surface by design. Emit only on an operator decision recorded on L-1.

## Re-grounding 2026-11-10 (cleanup, at `cc0d62af`)

This section supersedes the spec text and earlier notes where they differ.

- Claims 0 and 1 corroborated: the HOLD stands — L-1 stays deferred with no milestone (plan-marshall-documentation
  `doc/later-improvements.adoc:17-25`, `requirements/08-security.adoc:56,59`). PLAN-14 landed (#277).
- Gap if ever emitted: the ADR has no home (the documentation repository has no ADR directory for the product's own
  decisions); name the path or record the decision in the L-1 entry.
- Disposition: stays HELD (the operator's), re-ground again when the L-1 milestone is planned.


## Re-Grounding 2026-11-25

Re-grounded by the cleanup of 2026-11-25 (read-only sub-agent, contradictions spot-checked by the orchestrator) at `3dea04b2`, against the code and the design and specification changes since 2026-11-15: #570 (`20f971fe`: `over_size`, `epic.overlap_found`, `stale`→`unreadable`, the phase `sanity-check`), pm-mcp-core #607/#614 and plan-marshall-documentation #201/#202 ("observe facts instead of predicting them", two rounds), clients #578 (protected project configuration waits for the operator's decision) and the inbox messages `doc-review-2026-11-17-001` and `doc-review-2026-11-24-001`. **This section binds over the body where they differ.**

- No claim contradicted; stays held (L-1 deferred, no milestone).
- If ever emitted: the ADR goes to `pm-mcp-clients` `doc/adr/` (ADR 001; plan-marshall-documentation has no ADR directory), and D2 also changes `doc/specification/cli-and-security/02-operator-channel.adoc:140` item 3 (the client specifications moved here on 2026-11-18).

## Re-Grounding 2026-11-28 (at `33aed802`)

Re-grounded by the cleanup of 2026-11-28: a read-only leaf, with the verdicts stamped by the orchestrator. It covers #576 through #612, among them PLAN-55, PLAN-135 (web chat core), PLAN-199 (predictions and `over_size` removed), PLAN-198 (ADR 002: tests read no documentation, and design text sections are link-only) and PLAN-138 (terminal chat). **This section binds over the body and the earlier sections where they differ.**

- **Held, unchanged.** L-1 is still deferred, with no milestone (documentation `later-improvements.adoc:17-25`; the roadmap names no L-1).
- If it is ever emitted, its ADR is number **003**: `doc/adr/002-tests-read-no-documentation.adoc` exists (#611).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-24-cli-proof-of-presence-decision.md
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

# PLAN-255: The terminal presentation record grades every check by the strict rule and says what it read

epic: ui-improvements
workstream: WS-05
 
> Staged plan spec, runbook lane. Documents only, one repository. It carries the defects of the result document of the verification PLAN-63 (`doc/claude_review/verification-results/verify-cli-presentation.adoc`, PR #805, `c9ddfcf6`), found by a read-only analysis of 2026-12-10 (`landings/PLAN-63.md` Layer 3, `epic.md` Open Defect 28). Staged 2026-12-10 on the standing rule "emit after a landing". Four deliverables. It re-grades two checks and corrects the record; it re-runs no check and changes no code.
> **Left out on purpose:** the stale capture sets (`PLAN-33` `config-show`, `22-…` `onboard-dialogue`, `15-cli-footer-and-help-overlay` row 69; test fixtures, no owner), the rule for plans by title or by id (F5d) and the activity link design line (F5a), which wait for the operator; the findings the running PLAN-253 and PLAN-254 own (VD-01, VD-02, VD-05, UX-02, CC-01, CC-02 surfaces); `CLI-VD-V-07`, `CLI-UX-V-07`, `CLI-CC-V-07` (they need a person) and `CLI-CC-V-03` (needs a run).
> **Read before the first edit:** `landings/PLAN-63.md` (Layer 3, D-1 to D-9) and the result document itself. Every anchor below was read at `main` `e325288e` by a read-only leaf on 2026-12-10; the plan re-reads each one at its own head, confirms or refutes it, drops one that no longer holds and records each in its progress record. A pasted claim is a lead: a grade is changed from the evidence the record already holds, never from the landing record alone.
> This spec is SELF-SUFFICIENT: the emitted command is a one-line pointer and carries no brief.

## Objective

The verification PLAN-63 graded 21 terminal checks. Its own text shows that two `pass` verdicts rest on a clause nothing proved, one section contradicts another, and one finding carries wrong citations. This plan makes the record say only what it measured, by the one counting rule the epic adopted on 2026-12-10 (a check is `pass` only when every clause it names is verified; a clause `not verified` and none `fail` makes the check `not verified` and lists the verified clauses; one `fail` clause makes it `fail`), so that the later verification plans and the owners of the findings read a true record.

## Deliverables

Specification: `doc/claude_review/verification-results/verify-cli-presentation.adoc`; `doc/claude_review/cli/ux/verification.adoc`.

1. **`CLI-UX-V-03` and `CLI-UX-V-05` are graded by the strict rule**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: auditor
 - What:
   - `CLI-UX-V-03` (`verify-cli-presentation.adoc:201-212`): the check asks the three-line refusal pattern for four commands. `bogus` prints one line (`ExitCodesTest.unknownVerbExitsTwo` asserts exit `2` and `operator.cli.unknown_verb` only), the four own-line rows do not prove the pattern (the record says so), and the record cites `PLAN-168.txt:8-24` for "the four commands' expected exits" while that range holds `plan nope`, `epic nope`, `config cleanup`, `answer Q-999 1` (`bogus` is `PLAN-30.txt:14-17`, `config show` `PLAN-33.txt:43-46`). Re-read the check, the tests and the captures; grade the check from them: `not verified` (listing the verified clauses) where a clause has no proof, `fail` where a measurement shows a clause broken; correct the citations.
   - `CLI-UX-V-05` (`:226-237`): the `plan --help` clause has no cited evidence and no test runs `plan --help` (`grep -rn "plan --help" pm-operator/src/test` finds none). Find the proof or grade the check `not verified` with the clause named. `doc/claude_review/cli/ux/verification.adoc:75-76` (the `CLI-UX-S-05` row) still says "`plan --help` show the plan verbs; `epic <id>` opens full screen in a terminal; `epic <id> --print` prints", which the record's own amendment contradicts (`doc/design/terminal-client/01-commands.adoc:119-125,132,161`): amend the row with a dated note, as the record states the check was run, without deleting the original text.
   - Recount the lead tally and the totals line of the result document after the change (it states 10 `pass`, 7 `fail`, 4 `not verified`), and say in the document which checks changed grade and why.
 - Done when:
   - Each of the two checks carries a grade that follows from its clauses, with every clause named as `verified`, `not verified` or `fail` (read) (evidence order: `none`).
   - `grep -c` of the verdict cells equals the stated tallies, and `grep -n "PLAN-168.txt:8-24" doc/claude_review/verification-results/verify-cli-presentation.adoc` shows a range that holds the commands it is cited for (evidence order: `none`).
   - `doc/claude_review/cli/ux/verification.adoc` carries a dated note at the `CLI-UX-S-05` row (evidence order: `none`).
   - The two files pass `asciidoc validate` and `verify-links` as the project provides them (evidence order: `none`).

2. **The record agrees with itself and with the code**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: auditor
 - What:
   - `CLI-VD-V-03` (`:108-120`) says the system view's dim details line is read in `running-work`; the residue (`:450-459`) says the system view FAILS in `running-work` (no `GET /api/v1/system` route) and is shown only under `reports-and-system`; `TuiCapabilityIT.java:579-593` asserts the dim-details arm there. Make the grade and the two sections say the same thing; apply the strict rule to the check (the `failed` red comes from the printed `status` verb, not from the system view).
   - `CLI-VD-V-05` (`:146-148`, `:370-372`) and the Residue section list `new findi… … · epic findings re…` as a repeated fact. The orchestrator's read refuted it (`epic.md` Open Defect 26: the subject is the place title). Read `OverviewFormatting.formatNeedsItemSubject` (`:485-499`) and the capture row, strike or confirm the claim, and keep the verdict on the credential and cleanup rows only if the rest holds.
   - `:398-401` says the finding `-007` is "queued": it is archived (the inbox archive holds `rb-63-verify-cli-presentation-001` … `-007`); say so.
   - Finding `-005` carries two wrong citations (an ISO instant at `questions-120-en.txt:3`, the title row at `:3`); the record has the corrected ones (`PLAN-84 console-find:3`, `:6`). Say in the record that `-005` is archived, names the wrong ones and is superseded by the record's table.
   - `CLI-VD-V-01`'s finding names `PLAN-07` as owner and that plan has landed: name the plan that owns the fix now (PLAN-253 D4) so the routing the record states is current.
 - Done when:
   - The `CLI-VD-V-03` row and the Residue section no longer contradict each other (read) (evidence order: `none`).
   - `grep -n "queued" doc/claude_review/verification-results/verify-cli-presentation.adoc` finds no statement about `-007` (evidence order: `none`).
   - The `CLI-VD-V-05` row names only the rows the code shows repeating a fact (evidence order: `none`).
   - The file passes `asciidoc validate` and `verify-links` (evidence order: `none`).

3. **The record states what its evidence is**
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Persona: auditor
 - What: the captures under `pm-operator/target/screens/`, the validator reports under `.plan/temp/` and the job logs are uncommitted and cannot be reproduced from the pull request; the record says so only for `target/`. Add to its method section one paragraph that names each kind of evidence, where it lives, whether it is in the repository, and how to regenerate it (the capture sets, `-Dpm.screens`, the integration-tests profile as `CLAUDE.md` states them). State the three analysis matrices' verdict-column state as read at the head. Link the result document from the index that lists the other results (`doc/claude_review/verification-results/` has no index file: if none exists, say that in the progress record and do not create one).
 - Done when:
   - The method section names each evidence kind with its location and whether it is committed (read) (evidence order: `none`).
   - The file passes `asciidoc validate` and `verify-links` (evidence order: `none`).
   - **Sonar:** every change of this plan is under `doc/`; CI skips `build` and `sonar-build`: say in the landing message that the Sonar read is `unknown` (an `undecidable`, never `0`).

## Standing Constraints

- **Documents only.** No source, test, catalogue, mock or configuration change; if a statement is wrong because the CODE is wrong, report it in the landing message and correct the document to what the code does today.
- **No check is re-run.** A grade is changed from the evidence the record already holds and from reading the tests and captures named; a verdict the evidence does not hold becomes `not verified` with the reason.
- **Read at the head.** The line numbers were read at `main` `e325288e` and drift; PLAN-253 (running) edits `doc/design/terminal-client/04-console.adoc`, `14-transcripts-decisions.adoc` and `doc/claude_review/cli/visual-design/verification.adoc`; PLAN-254 edits code and `15-overview.adoc`. Do not edit those files; whichever plan merges second merges `main` and keeps both changes; never touch another plan's branch.
- **Validators:** as the project provides them (`pm-documents:ref-asciidoc`); a pre-existing `missing_header` error is not counted as new: list the counts before and after.
- **Ports of this plan:** mock web port `22550`, app port `22551` (`AGENTS.md` § Ports); the plan starts neither.
- **Order of evidence.** All deliverables are documents: `none`.
- **ZERO Sonar findings is not measurable here** (documents only): state `sonar_open_new_issues=unknown`, never `0`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the reviews are handled (every thread replied to and resolved, one CodeRabbit review on some head) and the build and the gate are green; the Sonar condition is `unknown` for a documents-only change, which the operator accepted before for the same kind of pull request, and the plan states it. If CodeRabbit refuses on quota, wait out the window and trigger it once more.
- **Commits end with** `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- **Landing message complete:** the final inbox message states `total_tokens`, `plugin_version`, the skills applied per deliverable, `sonar_open_new_issues`, per check of deliverable 1 its old and new grade with the clauses, the validator counts before and after, and every unmet Done-when. It is written into the LEDGER worktree's inbox, not the main checkout's.

## Claim Labels

- OBSERVED: the record grades `CLI-UX-V-03` `pass` while stating that four rows do not prove the three-line pattern, and cites `PLAN-168.txt:8-24` for commands that range does not hold — read at `doc/claude_review/verification-results/verify-cli-presentation.adoc:201-212`, `pm-operator/src/test/java/de/planmarshall/operator/ExitCodesTest.java:791`
  - verdict: corroborated | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: the record's own text read by the orchestrator at e325288e and by a read-only leaf (landings/PLAN-63.md D-1)
- OBSERVED: `CLI-UX-V-05` has no cited proof for `plan --help`, and `doc/claude_review/cli/ux/verification.adoc:75-76` still carries the contradicted wording — read at `verify-cli-presentation.adoc:226-237`, `doc/claude_review/cli/ux/verification.adoc:75-76`
  - verdict: corroborated | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: the record and the check row read by the orchestrator at e325288e; `grep -rn "plan --help" pm-operator/src/test` finds nothing
- OBSERVED: the `CLI-VD-V-03` row and the Residue section contradict each other on the system view in `running-work`; `-007` is called "queued" while archived — read at `verify-cli-presentation.adoc:108-120,396-402,450-459`
  - verdict: corroborated | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: read by the orchestrator at e325288e
- HYPOTHESIS: the `CLI-VD-V-05` row's claim of a repeated fact in the findings row is refuted by the code (the subject is the place title) — confirm against `OverviewFormatting.formatNeedsItemSubject` and the capture row (verify-at-outline)
- Verify-first clause: the line numbers were read at `e325288e`; PLAN-253 and PLAN-254 run beside this plan. Re-read every anchor at the head before scoping; a claim that no longer holds is dropped and recorded.
  - verdict: unverifiable | checked_at: e325288e | by: ui-improvements/staging | rescoped: n/a | evidence: procedural verify-first clause

## Expected Surface

- OBSERVED: `doc/claude_review/verification-results/verify-cli-presentation.adoc`
- OBSERVED: `doc/claude_review/cli/ux/verification.adoc`

## Dependencies and Sequencing

- Depends on: none
- Overlaps with (`corpus cross-check` at emit): the running PLAN-253 and PLAN-254 touch neighbouring documents (never these two files; documents only, never a block).
- Adjacent to: the web final verification PLAN-75 (reads the web records, not this one).

## Hand-Off Command

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-255-cli-verification-record-corrected.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and documents. It creates and edits NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports its outcome through its PR and its inbox message.

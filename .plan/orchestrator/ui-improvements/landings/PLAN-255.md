# Landing Analysis: PLAN-255 — cli-verification-record-corrected (SHIPPED 3 of 3, PR #809 merged `89c88fd2`; documents only)

epic: ui-improvements
workstream: WS-05
pr: #809 (merged 2026-12-10, `89c88fd2bbd285cdb0f4268cb6190bf1f5850b61`; 2 files, +129/-45: `doc/claude_review/verification-results/verify-cli-presentation.adoc`, `doc/claude_review/cli/ux/verification.adoc`)

> Landing record of `rb-255-cli-verification-record-corrected` (message `-001`, created 2026-12-10T13:04:30Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Facts: `deliverables_done=3`, self-review three rounds (8, 1, 0), CodeRabbit one review at `cdc5c90d` with four minors fixed, Sourcery nothing, `unresolved_review_threads=0`, `sonar_open_new_issues=unknown` (documents only: CI skips `build` and `sonar-build`; the ledger keeps `unknown`, never `0`). One read-only leaf read the merge diff and the code at `89c88fd2`. The message's validator counts and test counts (6119 / 6139) are NOT verified: no validator or build was run by the analysis.

## Layer 1 — Specified

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 `CLI-UX-V-03` and `CLI-UX-V-05` graded by the strict rule | met | `CLI-UX-V-03` `fail`, `CLI-UX-V-05` `not verified`, every clause named; tallies equal the verdict cells; cites fixed; dated note at the `CLI-UX-S-05` row, original text kept |
| D2 the record agrees with itself | met | `CLI-VD-V-03` row and Residue agree (dim-details arm in `reports-and-system`); no `queued` for `-007` (grep 0); `-005` marked archived and superseded; `CLI-VD-V-01` names PLAN-253 D4 |
| D3 the record states its evidence | met | method section names five evidence kinds with location and commit state; no index file exists in `verification-results/` (confirmed), none created |

## Layer 2 — Implemented

Only the two `.adoc` files changed. Verdict cells: 7 `pass` (VD-04, VD-06, UX-01, UX-04, UX-06, CC-04, CC-05), 8 `fail` (VD-01, VD-02, VD-05, UX-02, UX-03, CC-01, CC-02, CC-08), 6 `not verified` (VD-03, VD-07, UX-05, UX-07, CC-03, CC-07): 21, the stated tallies. From 10/7/4 THREE grades changed: `CLI-UX-V-03` pass to fail, `CLI-UX-V-05` pass to not verified, `CLI-VD-V-03` pass to not verified. The record explains all three (lines 41-48 and the VD-03 row); the landing message names only the first two in D1 (the third appears there only as a contradiction in D2).

## Layer 3 — Correct (confirmed against code and captures)

Confirmed: `ExitCodesTest.unknownVerbExitsTwo` (`:785-793`) asserts exit 2 and the one `operator.cli.unknown_verb` line; `PLAN-30.txt:14-17` are the `bogus` rows; `PLAN-33.txt:43-46` `config show`; `PLAN-168.txt:8-24` holds `plan nope`, `epic nope`, `config cleanup`, `answer Q-999 1`; no test or capture runs `plan --help` (`PLAN-224` rows are `help` and `help plan`); `formatNeedsItemSubject` `:488-498` returns the place title and `""` for credential and cleanup; the capture sets are committed (58 files), `target/` and `.plan/*` are ignored. No central claim is refuted.

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | minor | `verify-cli-presentation.adoc:216-225` (`CLI-UX-V-01` `pass`) | names the transitions `E`, `R`, `S`, `a`; the row's own caveat says the `S` capture shows the refusal, not the view (`running-work` serves no system route). Same class as `CLI-VD-V-03`, which was re-graded; by the strict rule `not verified` (tally 6/8/7). `CLI-UX-V-04` (`:270-280`) names "with its command" and cites no test or capture for the clause |
| D-2 | minor | `:169-175` (`CLI-VD-V-04` `pass`) | the 2026-12-09 note read (`--json --help` under a German non-UTF-8 locale) "was not run"; the pass is kept because the check is about `LANG=C`: handled by exclusion, mixed signal under the "every clause" rule |
| D-3 | minor | `:258-260` | the `answer Q-999 1` three-line clause is `not verified` while the row cites `PLAN-168-answer-nope-*` captures as walk arms; the record does not say whether they were read (run outputs are uncommitted) |
| D-4 | nit | `:253-255`, `:261` | `PLAN-168.txt:8-12` cited for `plan nope`; 11-12 are `epic nope`; rows 17-21 are console rows with no exit code |
| D-5 | nit | `:187` | `needsItemCommand` cited `:573-580`, which reaches FINDINGS (`:580`) but not `credentials` (`:582`) and `cleanup` (`:583`) |
| D-6 | nit | VD-05 row `:177-195` | after PLAN-254 the `fail` rests on the act side only; the record states it openly, the strength is lower than the old subject-side repeat |
| D-7 | nit | `:21-35` | "only the capture sets themselves are in the repository" omits the committed `PLAN-50/plan-view-80x24-en.txt` and `.attrs.txt` (cited at `:235`) |
| D-8 | nit | message only | names the four `missing_header` attributes as `:toclevels:`, `:toc-title:`, `:sectnums:`, `:source-highlighter:`; the ux header already has `:toclevels: 2`; the count (4 before and after, header untouched) is consistent |

## Routing

D-1 to D-3: no owner, no plan staged (a record about a record); they fold into the next verification plan of the terminal client (Open Defect 31). D-4 to D-8: nits, left. `CLI-VD-V-07`, `CLI-UX-V-07`, `CLI-CC-V-07` need a person; `CLI-CC-V-03` needs a same-age run; the three stale capture sets (Open Defect 28 D-8) wait for the operator. Hand-off from PLAN-63: Open Defect 28 D-1 to D-7 are closed.

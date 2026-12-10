envelope_version=1
sender_type=plan
sender_id=rb-255-cli-verification-record-corrected
epic=ui-improvements
kind=landing
created=2026-12-10T13:04:30Z

```landing-facts
schema=landing-facts/1
plan_id=rb-255-cli-verification-record-corrected
epic=ui-improvements
pr=#809
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
step.sonar-roundtrip.quality_gate_status=unknown
```

guard: none on this harness (unenforced)

# PLAN-255 landing: the terminal presentation record graded by the strict rule

Documents only, two AsciiDoc files, one repository. PR #809, merge commit `89c88fd2bbd285cdb0f4268cb6190bf1f5850b61`, branch `chore/255-cli-verification-record-corrected` removed with its remote ref. The plan re-graded two checks and corrected the record; no check was re-run and no code changed.

## 1. Deliverables

Every Done-when carries evidence order `none` (documents only), so no failing run exists for any of them. The PR body's **Test evidence** section carries the same lines for a later reader.

**D1 — `CLI-UX-V-03` and `CLI-UX-V-05` graded by the strict rule**

- Each of the two checks carries a grade that follows from its clauses, every clause named — met (read), order `none`. Commit `e50ec0ca`, corrected by `49bee943`.
  - `CLI-UX-V-03`, `pass` → `fail`: `plan nope` three lines — verified (`refusalRendersThreeLines`, `PLAN-168.txt:8-12`); no HTTP status, no JSON — verified; exits `1`,`1`,`2`,`1` — verified for `plan nope` (`PLAN-168.txt:8-12`), `answer Q-999 1` (`PLAN-168.txt:23-24`) and `bogus` (`PLAN-30.txt:14-17`, exit `2`); `config show` — conditional, not triggered (`PLAN-33.txt:43-46`); `bogus` prints the three-line pattern — **fails**, the measured stderr is one line with exit `2` (`ExitCodesTest.unknownVerbExitsTwo`); `answer Q-999 1` prints the three-line pattern — not verified, the measured arm is the own-line `operator.decision.parts_unreadable` refusal.
  - `CLI-UX-V-05`, `pass` → `not verified`: `help` in groups — verified (`PmConsoleTest`, `PLAN-224/help-console-120-en.after.txt`); `help plan` — verified; `epic <epic_epic>`/`epic <epic_id>` prints, as the Amendment of 2026-11-30 states — verified (`EpicCommandTest`, `01-commands.adoc:125`), the check's original `epic <id>` full-screen and `--print` clauses contradicted by the design (`:161`, `:125`); `plan --help` — not verified, no capture and no test. The check is `not verified` and not `fail` because the contradicted clauses are the ones the amendment replaced.
- `grep -c` of the verdict cells equals the stated tallies, and `PLAN-168.txt:8-24` holds the commands it is cited for — met, order `none`. 21 cells: 7 `pass`, 8 `fail`, 6 `not verified`; the range holds `plan nope` (8-9), `epic nope` (11-12), `config cleanup --remind never --yes` (14-15) and `answer Q-999 1` (23-24), each exit `1`.
- `doc/claude_review/cli/ux/verification.adoc` carries a dated note at the `CLI-UX-S-05` row — met, order `none` (note of 2026-12-10, original text kept; a matching note now sits on the `CLI-UX-V-03` row for the grade this record gives it).
- The two files pass `asciidoc validate` and `verify-links` — met, order `none` (counts below).

**D2 — the record agrees with itself and with the code**

- The `CLI-VD-V-03` row and the Residue section no longer contradict — met, order `none`. Both place the dim details arm in `reports-and-system`; `running-work` serves no `GET /api/v1/system` route.
- `grep -n "queued"` finds no statement about `-007` — met, order `none`. No match in the file; all seven findings are recorded as archived, with `-005`'s two wrong cites named and the record's table marked as superseding it.
- The `CLI-VD-V-05` row names only the rows the code shows repeating a fact — met, order `none`, after the self-review's first round restored the findings row. At the measured head (`d0823513`) the credential and cleanup subjects repeated the kind and every act did; PLAN-254 has since blanked those subjects, so at the merged head the repeat stands in the acts (`credentials`, `cleanup`, `epic findings <epic_id>`) — committed `b512501f`.
- The file passes `asciidoc validate` and `verify-links` — met, order `none`.

**D3 — the record states what its evidence is**

- The method section names each evidence kind with its location and whether it is committed — met, order `none`. Five kinds: capture sets (committed, `-Dpm.screens` regenerates), their outputs (`target/screens`, not committed), test reports (`target/*reports`, not committed), validator reports (`.plan/temp`, not committed), job logs (`.plan/local/marshalld/job-logs`, not committed).
- The file passes `asciidoc validate` and `verify-links` — met, order `none`.
- Sonar: the landing states the read is `unknown` — met by this message (`sonar_open_new_issues=unknown`, never `0`).

`deliverables_done=3`: no Done-when is unmet, none not evidenced, none carries an order other than `none`.

### Validator counts, before and after

- `doc/claude_review/verification-results/verify-cli-presentation.adoc`: `asciidoc validate` 1 file, 0 errors, 0 warnings before and after; `verify-links` **19** links at PLAN-63's head → **21** at this plan's head, 0 broken both times; `docs review` 1 file, 0 issues before and after.
- `doc/claude_review/cli/ux/verification.adoc`: `asciidoc validate` **4** `missing_header` errors before and after (`:toclevels:`, `:toc-title:`, `:sectnums:`, `:source-highlighter:` — pre-existing, headers untouched); `verify-links` 3 links, 0 broken before and after; `docs review` 0 issues.

### Per-head test runs

- `quality-gate` (`verify`) at `db6486e1`: success, 6119 tests; `module-tests` (`package`) at `cdc5c90d`: success, 6119 tests; `quality-gate` at `49bee943`: success, 6119 tests; `quality-gate` at the merge head `b512501f`: success, **6139** tests (PLAN-254's new tests included). CI green on `cdc5c90d`, `49bee943` and `b512501f`.

## 2. Personas and skills

- Per deliverable, persona `auditor` (the spec's `Persona:` line) for all three; `persona-code-reviewer` for the three self-review rounds and for triaging every PR comment.
- Skills applied per deliverable: D1 — `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`; D2 — the same two; D3 — the same two. `skills added: none, reason: no module outside the Expected Surface was touched`.

## 3. Hypotheses

- OBSERVED `CLI-UX-V-03` passes while saying four rows prove nothing and cites a range that does not hold them — **corroborated** at `verify-cli-presentation.adoc:236-262` (pre-change) and `pm-operator/src/test/resources/screen-captures/PLAN-168.txt:8-24`.
- OBSERVED `CLI-UX-V-05` has no proof for `plan --help` and `cli/ux/verification.adoc:75-76` carries the contradicted wording — **corroborated**; no capture row drives it and `grep -rn "plan --help" pm-operator/src/test` finds none.
- OBSERVED the `CLI-VD-V-03` row and the Residue contradict; `-007` called "queued" while archived — **corroborated**; the inbox archive holds `-001` … `-008`.
- HYPOTHESIS the `CLI-VD-V-05` findings row repeats no fact because its subject is the place title — **refuted**: `OverviewFormatting.formatNeedsItemSubject` (`pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java:488-498`) does return the place title, but `needsItemCommand` (`:580`) returns `epic findings <epic_id>` and `ProjectsOverviewLevel.addNeedsYouRows` (`:232-236`, `:245-247`) puts that act in the row, so the kind's word stands twice on the row. The row stays in the repeat list; PLAN-254 has since blanked the credential/cleanup subjects (`:493-496`, `NeedColumnsTest.machineRowNamesTheKindOnce`), not the acts.
- Verify-first clause (line numbers read at `e325288e`) — the cites were re-read at the merged head; `formatNeedsItemSubject`, `needsItemCommand` and the `TuiCapabilityIT` arms had moved and were corrected in `b512501f`.

## 4. Findings

- Self-review round 1: 8 findings (3 medium, 5 low), all fixed in `628e4652` — the findings row's strike (restored with its true mechanism), the "record's Amendment" re-attribution (restored to "the spec's"), the Review section's stale 19-link count (21 at the head), the `./mvnw package` attribution, the ux note's design path (`../../../design/…`), the design range that pointed at `find`, "four kinds" over five, and the validator artifacts.
- Self-review round 2: all eight verified fixed; one new low — "stands twice" contradicted the row quoted beside it — fixed in `cdc5c90d`.
- Self-review round 3: `nothing open`.
- CodeRabbit, head `cdc5c90d`, 4 Minor inline findings: the regeneration command missing `-am`; `assertDimDetails`' reach overstated; the `bogus` check not corrected where it is defined; the original `epic <id> --print` clause graded "verified". All four fixed in `49bee943`, each thread replied to with the commit and resolved.
- Sourcery, heads `cdc5c90d` and `49bee943`: no findings.

## 5. Reviewers

| Reviewer | Requirement | Result | Head | History |
|---|---|---|---|---|
| coderabbit | required | reviewed | `cdc5c90d` | trigger posted 2026-12-10 12:14; 4 Minor inline findings, all handled; no quota refusal occurred (its own note: included reviews spent after that review); the later heads carry no re-trigger because the resolve row marks `review_complete_after_handling` and the qualifying review exists (marker `final_review_risk_coverage`, `kind=reviewed`, `coveredCommitId cdc5c90d`) |
| sourcery | optional | reviewed | `cdc5c90d`, `49bee943` | trigger posted 12:14; no findings; re-reviews itself on push |

`review-gate` at the merge head `b512501f`: `merge_allowed: true` (`all_handled`), `unresolved_review_threads=0`, `review_body_findings_total=0`, `review_body_findings_handled=0`; `--required-reviewer coderabbit` passed.

## 6. Operator questions

None asked. No rule needed to bend; free text: none.

## 7. Rule check

- `guard: none on this harness (unenforced)` — the resolve result reports `guard: none`, so nothing was enforced and nothing is claimed. No guard-log line exists for this run because no guard runs here.
- Spec read: `spec_source=ledger_worktree`, no `spec_differ` marker (the main checkout holds no copy of this spec).
- `executor-skew`: `match` — executor `0.1.2266`, lane `0.1.2266`.
- No shell file operation: files were read and searched with the file tools; `git` was used for status, log, fetch, merge, add by name, commit, push and `worktree remove`, never stash, restore, rebase, force-push or `git grep`. Every script ran through `python3 .plan/execute-script.py …`; every build through the resolved `build` map; every CI action through `plan-marshall:tools-integration-ci:ci`.
- One restart boundary: the run began in an earlier session that reached `db6486e1`; this session resumed from the progress file, re-read the lane text, and continued at the build gate. Nothing was redone.

## 8. Build server

- Setup preflight: `ready`.
- Builds, all `daemon_longpoll`, none degraded, none retried, none killed: `quality-gate` at `db6486e1` (6119 tests), `module-tests` at `cdc5c90d` (6119), `quality-gate` at `49bee943` (6119), `quality-gate` at `b512501f` (6139). Four submitted, zero in-process fallbacks.
- No `runtime_stamp_reason` was carried; `plugin_version` is `unknown` because the resolve result reports it so.

## 9. Residue

- **The Sonar read is `unknown`, and the merge rests on the spec's Standing Constraint.** The read at `b512501f` answers `undecidable` with `analysis_revision_unavailable`: CI skips `build` and `sonar-build` for a documents-only head, so no pull-request analysis exists and no retry can produce one. The spec states the condition as `unknown` for this kind of change, accepted by the operator before for the same kind of pull request; `sonar-gate` therefore answers `merge_allowed: false`, and the plan merges on that stated condition. `sonar_open_new_issues=unknown`, never `0`.
- **PLAN-254 landed beside this plan and changed the needs rows.** Its `formatNeedsItemSubject` returns no subject for a placeless credential or cleanup item, so the subject-side repeat the record measures is gone at the merged head; the act-side repeat (`credentials`, `cleanup`, `epic findings <id>`) stands, `CLI-VD-V-05` stays `fail`, and its finding stays routed to PLAN-246. The record says exactly that (`b512501f`).
- **No index file exists** in `doc/claude_review/verification-results/` (seven result documents, no README) and `doc/claude_review/cli/README.adoc` links none of them; the spec says to say so and not to create one, so none was created.
- The record's validator report paths under `.plan/temp/` are PLAN-63's runs; the record now says so and that a new run with the same `--report` path rewrites them.
- The four pre-existing `missing_header` errors in `doc/claude_review/cli/ux/verification.adoc` are untouched (4 before, 4 after); fixing them is outside this plan and its Expected Surface's intent.

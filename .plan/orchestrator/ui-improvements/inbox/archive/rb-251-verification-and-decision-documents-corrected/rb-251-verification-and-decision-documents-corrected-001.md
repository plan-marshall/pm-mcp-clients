envelope_version=1
sender_type=plan
sender_id=rb-251-verification-and-decision-documents-corrected
epic=ui-improvements
kind=landing
created=2026-12-10T06:33:10Z

```landing-facts
schema=landing-facts/1
plan_id=rb-251-verification-and-decision-documents-corrected
epic=ui-improvements
pr=#800
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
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
```

guard: none on this harness (unenforced).

# Landing — PLAN-251 verification and decision documents

PR #800 merged into `main` as `cd7cb4894aac32ff11d87314dde1168acc485143` (merge-queue run 48487814883, success).
Documents only: ten `.adoc` paths, no source, test, catalogue or configuration change. Worktree removed, branch pruned
local and remote, `main` switched and pulled to the merge commit.

## 1. Deliverables, per Done-when (order `none` throughout, as the spec gives it)

**D1 — ADR 003 states what the vendors' pages show** (`doc/adr/003-operator-channel-sandbox-first.adoc`; commits
`b8da443a`, refined in `682a6fb6`)
- No `human-answered`/`a human answers`; `excludedCommands` and `bypassPermissions` present — met (`:50-53,57-59`).
- No `no Codex setting`/`no setting that denies reads`; the Codex statement names the permission profile, `"deny"` and
  the page — met (`:72-91`), later qualified with the narrower-entry reopen, the per-process glob snapshot and the
  legacy `sandbox_mode` override.
- The `idle` consequence sentence — met (`:147-149`).
- Every link and anchor resolves — met: `verify-links` 23 links, 0 broken (`valid_links` 6; 17 external URLs reported
  unchecked by design).

**D2 — bundle manifest and operator-channel specification** (`78ad1d53`, `682a6fb6`)
- `Antigravity` per-harness note, `SEATBELT_PROFILE` Gemini caveat, no `unread`/`not read` in the operator-channel
  normative text — met.
- The manifest example still holds only the three `permission_rule` entries and no sandbox element kind — met.

**D3 — idle lock and review analysis** (`ff393a20`)
- The idle point is outside the open-points list and attributed to ADR 003 — met (`terminal-client/README.adoc:79-86`).
- No `real control` — met (`cli/cross-cutting/analysis.adoc:48`).

**D4 — the web verification records and the matrices** (`126ab720`, `0f331033`, `29a761bd`, `8e3b2be4`, `682a6fb6`,
`5c8602b2`, `892a31d3`)
- No `green in the runs above`; `VD-V-04` cites the `PM_E2E_BRAND_SHOTS=1` run and records the mascot clause
  `not verified` — met (the run: 374 passed / 17 failed / 0 skipped on ports 22510/22511).
- Each lead tally equals a count of its table — met: design-system 4 pass / 3 not verified / 1 fail over 8 rows;
  work-views 12 / 1 / 5 over 18 rows; texts 3 pass / 2 fail over 5 rows.
- No `UC-V-08` fail and no sentence naming `-005` as its finding; no `until PLAN-239 lands` — met.
- Every `conforms` row cites evidence that is not a fail, and the totals equal the rows — met: 19 `conforms`, 9
  `partial`, 1 `missing`, 10 `not verified` over 39 use cases in 32 rows.
- The five named files pass `asciidoc validate` (0 errors, 0 warnings) and `verify-links` (18/9/29/39/9 links, 0 broken)
  — met; evidence in `.plan/temp/rb-251-verification-and-decision-documents-corrected/validators/` (`validate-summary.md`,
  five `links-*.md`, five `docs-review-*.txt`).
- **Sonar** — `unknown`: read at each head after each push, `undecidable` (`analysis_revision_unavailable`) because a
  documents-only PR skips `sonar-build`; the operator selected "merge with the Sonar condition unknown" for both heads
  after the main merges.

Per-head tests: the quality gate (`verify`) is green on `126ab720`, `0f331033`, `29a761bd`, `8e3b2be4`, `682a6fb6`,
`f4f5e996`, `5c8602b2`, `438c4886` and `892a31d3` (6119 tests); `module-tests` and `test-compile` were run separately
after the first post-merge `verify` hit the daemon's 1800 s bound, and both were green. The PR body carries the same
per-Done-when lines.

## 2. Personas and skills

Persona `documenter` for all four deliverables (the spec's `Persona:` line). Domain skills per deliverable:
`pm-documents:ref-asciidoc` and `pm-documents:ref-documentation`, loaded as standards. Surface additions (the review
index `doc/claude_review/README.adoc`, `cross-cutting/analysis.adoc` and `cross-cutting/findings.adoc`) used the same
two skills; no skill was added.

## 3. Hypotheses and re-read anchors

The spec carries no `HYPOTHESIS` label; its `OBSERVED` claims were re-read at the head. Three did not hold as stated and
were corrected rather than carried:
- **Refuted:** "an open plan's tab shows the id" — PLAN-249 (#794) is on `main`; `routes.ts:257-261,272-276` take the
  title and keep the loading text otherwise. Recorded as `pass` with the fix.
- **Refuted:** the draining banner "lists one blocker of two" — the banner renders the latest `runtime.draining` event
  (`reports-and-system.json:2780-2813`; `runtime.ts:1417-1437`), which carries one remaining item at 1800 ms. `UC-SYS-1`
  stays `conforms`; the draining clause is withdrawn from `CC-V-08`.
- **Refuted as a check failure:** "`CC-V-02` fails on six vs seven" — the check asks about the six scenarios' enum
  values, all of which are keyed; the design's seventh phase `sanity-check` is recorded under `UC-V-06`, and the
  landing's `-002` message is withdrawn.

## 4. Findings and dispositions

Self-review: round 1 — one blocker (the `CC-V-02` scenario claim was false), three majors (the design-system findings
section still counted both records; the matrix `Before` column hid the `conforms→partial` reversal; "one row stays open"
against three more), a neighbour major (the review README), and minors; fixed in `0f331033`. Round 2 — two majors (the
validator citations pointed at the landing's artifacts; "are not kept" was false) and minors; fixed in `29a761bd`.
Round 3 — one major (a false "the analysis file did not change"), two minors (a stale pointer, a missing anchor), a
timestamp nit; fixed in `8e3b2be4`. Round 4 (operator-authorised) — one nit (two docs-review artifacts predated their
documents), closed by re-running both (0 issues each).

Review: CodeRabbit raised ten findings on `8e3b2be4` (deny precedence, the glob snapshot, the `UC-SYS-1` blocker count,
the `WaitingMark` catalogue exception, the missing ports in the command, `CC-V-02`'s scope, the `UC-V-08` rollup rule,
the draining banner, the legacy `sandbox_mode`, the historical theme cause) and one on `438c4886` (the freed-size pair
belonged in the finding), plus one on `892a31d3`'s content (the matrix summary named only one pair). All were accepted
and fixed in `682a6fb6`, `5c8602b2` and `892a31d3`; every thread was answered with the commit and resolved. Sourcery
approved.

## 5. Reviewers

- **coderabbit** (required, `quota_limited`, `review_complete_after_handling`): reviewed `8e3b2be4` (ten findings) and
  `438c4886` (one finding); its last completed review covers the final head's content, and the one finding it raised
  after that was fixed and answered. Its check on the `892a31d3` push was rate-limited ("next included review in 50
  minutes"), which the resolve exemption covers: a qualifying review is on record and every finding is handled.
- **sourcery** (optional): reviewed and approved `8e3b2be4`/`f4f5e996`; its check passed on every head.
- `review-gate` at `892a31d3`: `merge_allowed: true`, `all_handled`, 0 unresolved threads, 0 body findings.

## 6. Operator questions

1. "The self-review reached the three-round limit; round 3 found five items fixed in `8e3b2be4` but unverified — how
   should the run continue?" — options: run a fourth round / proceed as is / stop; selected **"Run a fourth review
   round"**.
2. "The merge gate's only open condition is Sonar... at the current head `682a6fb6`... how should the run proceed?" —
   options: merge with the Sonar condition unknown / hold and stop / try to obtain an analysis; selected **"Merge with
   the Sonar condition unknown"**.
3. The same question for head `5c8602b2` after `origin/main` was merged (CLI, mock-runtime and web-app source changes
   the earlier selection did not cover) — selected **"Merge with the Sonar condition unknown"**.
No free-text operator messages were used.

## 7. Rule check

- `guard: none on this harness (unenforced)`. No guard log exists for the run.
- The run's own rule breaks, by its account: one `rg -l` shell search at the start (before switching to the Grep tool);
  a `tail -40` on a build log; two `ps … | grep` calls (pipes); a `mkdir -p` to create the validator artifact directory.
  All were read-only or harmless; none touched `.plan/orchestrator/`, the spec, or another plan's files. No workaround
  followed a refusal.
- Four self-review rounds in one sub-agent session; two `origin/main` merges; one build retry after a flaky
  `ConsoleDialogueTranscriptTest` failure (module untouched); one split-form run after the daemon's timeout.
- Spec read: `spec_source: ledger_worktree`, no `spec_differ` reported. `executor-skew`: `match` (executor 0.1.2266,
  lane 0.1.2266); `not_applicable` was not the verdict.

## 8. Build server

Setup preflight `ready`. Every build ran under `mechanism=daemon_longpoll`; `fallbacks: none`. Two exceptions recorded:
one `verify` at the first post-merge head hit the daemon's 1800 s bound (`timeout_used_seconds: 1800`,
`timeout_source: explicit`) and the split form's parts (`quality-gate`, `test-compile`, `module-tests`) were run instead,
all green; and one `verify` failed on the flaky `ConsoleDialogueTranscriptTest` (an extra blank line after the prompt, a
module this branch does not touch) and passed on the immediate retry. No killed jobs.

## 9. Residue

- The merged PR body was updated by `pr edit` to the final figures (19 `conforms` / 9 `partial`; the freed-size pair in
  the finding).
- The design documents that came in with `main` from PLAN-74 are not this plan's changes.
- The `ConsoleDialogueTranscriptTest` flake is a pre-existing, environment/timing-sensitive test in `pm-operator`.
- The review index and the two cross-cutting analysis files are surface additions beyond the spec's Expected Surface,
  disclosed here and in the PR body.
- Sonar never analysed this documents-only PR; `sonar_open_new_issues=unknown` is the answered state, not `0`.

envelope_version=1
sender_type=plan
sender_id=rb-63-verify-cli-presentation
epic=ui-improvements
kind=landing
created=2026-12-10T08:43:49Z

```landing-facts
schema=landing-facts/1
plan_id=rb-63-verify-cli-presentation
epic=ui-improvements
pr=#805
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

# Landing: PLAN-63 — verify the terminal presentation and key tasks

PR #805 merged as `c9ddfcf665fb9ad1f494ea4791404b71b33d4a06`. Verification only: one new document,
`doc/claude_review/verification-results/verify-cli-presentation.adoc`, plus seven `finding` messages to this inbox.

## 1. Deliverables

| Deliverable | Done-when | Order | Evidence | Commit |
|---|---|---|---|---|
| D1 Run the checks | Met: all 21 checks carry a verdict with evidence | `none` (the spec asks for a verdict and evidence, not for a red test) | Unit and integration tests green (`mvn package -pl pm-operator -am`: 6009 tests, job `daca4bafa08540e4848f4ba01da0748a`; `mvn verify -Pintegration-tests -pl pm-operator -am`: failsafe 157 completed / 0 failures / 7 skipped, job `6d9dc6b5127d410a802c24339d580fb6`) and thirteen `ScreenCaptureIT` sets under `pm-operator/target/screens/`; each check's row names its test or capture | `e637030a` |
| D2 Record the result | Met: the result file exists, lists all 21 checks, and passes the `doc-review` replacement | `none` | `verify-cli-presentation.adoc` with 21 rows; `asciidoc validate` 0 errors / 0 warnings, `verify-links` 19 links / 0 broken (report `.plan/temp/verify-links-63-verify-cli-presentation.json`), `docs review` 0 issues (report `.plan/temp/docs-review-63-verify-cli-presentation.json`) | `e637030a` … `ea650694` |
| D3 Route what failed | Met: 7 findings = 7 `fail` verdicts | `none` | `rb-63-verify-cli-presentation-001` … `-007`, one per fail: VD-01, VD-05, UX-02, CC-01, CC-02, CC-08, and VD-02 (`-007`, amended to revision 1 routing it to PLAN-44) | `e637030a` / `0b2fd655` |

Verdicts: 10 `pass` (VD-03, VD-04, VD-06; UX-01, UX-03, UX-04, UX-05, UX-06; CC-04, CC-05), 7 `fail` (VD-01, VD-02,
VD-05, UX-02, CC-01, CC-02, CC-08), 4 `not verified` (VD-07, UX-07, CC-03, CC-07). Every Done-when is met as written;
none of them carries a "fails at `{sha}`" clause, so no `none` order turns one into a not-met.

Test runs at the heads pushed: the module-tests run and the integration run at `e637030a` (code identical to the merge
head); `mvn verify -Ppre-commit` green at `e637030a` (job `1790a2e365504f8bbc217a33a67d4e81`), `0b2fd655` (job
`9513052dc410414d905963f273aa9d1f`), `ea650694` (job `8dae3ac8feee411eb783c6bf5d6fd967`) and the merged head
`bfca3e53` (job `14f197cd303b443e9a71e4c9efe26bd0`). CI green on `ea650694`, `78bfbb20` and `bfca3e53`.

## 2. Personas and skills

- D1 and D3: `plan-marshall:persona-auditor` (applied as a standard; the spec names it). Domain skills: none named.
- D2: `plan-marshall:persona-documenter` and the declared skill `pm-documents:ref-asciidoc` (applied as standards;
  `asciidoc`/`docs` were the validators).
- No surface drift: the diff touches the review corpus and the plan's own document only, no module the Expected Surface
  did not name.

## 3. Hypotheses

- OBSERVED claim "all 21 check ids exist in `doc/claude_review/cli/*/verification.adoc`": **confirmed** — VD-01…07 in
  `cli/visual-design/verification.adoc`, UX-01…07 in `cli/ux/verification.adoc`, CC-01…05, 07, 08 in
  `cli/cross-cutting/verification.adoc`.
- Verify-first clause ("every plan named under Depends on has landed"): **the premise no longer holds**, as the spec's
  Note of 2026-12-09 says — all 16 named dependencies have a landing record in the epic ledger; PLAN-24 shipped 3 of 6
  and its deliverable 4 is the expected CC-V-08 fail. The lane settled the dependency state itself.

## 4. Findings

- Self-review (four rounds: 13, 8, 4, 0 findings): all fixed across `ea541d23`, `0b2fd655`, `ea650694`; round 4
  reported CLEAR. The substantive ones: the capture mode was unstated (the runs were JVM, not native); `CLI-VD-V-02`
  graded `pass` against the check's wording and was regraded `fail`; the VD-02 finding first named the superseded
  PLAN-38 and was amended to PLAN-44; `ExitCodesTest`'s own-line refusal rows were overclaimed; the 15-set's capture
  count was wrong; two citations and one row range were wrong.
- CodeRabbit (required): one review at `ea650694`, three minor inline findings (JVM mode, `ExitCodesTest` exceptions,
  capture count and partial output). All fixed in `78bfbb20`, each thread replied with the commit and resolved.
- Sourcery (optional): reviewed `ea650694` and `bfca3e53`, raised nothing.
- Filed findings: seven, `rb-63-verify-cli-presentation-001` … `-007` (see D3). `-005`'s two line citations were wrong
  (an ISO instant attributed to `questions-120-en.txt:3`, the title row at `:3` instead of `:6`); the message is
  archived and `inbox amend` refused as `not_live`, so the correction lives in the result document.

## 5. Reviewers

- `coderabbit` (required, `quota_limited`, `review_complete_after_handling`): reviewed `ea650694` with a
  marker-bearing summary whose `final_review_risk_coverage` names `ea650694` (`kind=reviewed`). Findings handled; no
  re-trigger after the later heads (the docs-only changes after the review are covered by the standing authorization).
  No quota refusal occurred.
- `sourcery` (optional): reviewed `ea650694` and, after re-trigger, `bfca3e53`; no findings, no quota refusal.
- `review-gate` on the merge head: `merge_allowed: true`, `all_handled`, 0 unresolved threads, 0 review-body findings.

## 6. Operator questions

1. "CLI-VD-V-07 asks that a screenshot … matches the roles sheet, and that you agree it is fit to show to customers …"
   — options `Record not verified (not available)` / `I agree: fit to show to customers` / `I do not agree: not fit`;
   selected **Record not verified (not available)**.
2. "CLI-UX-V-07 asks that the five key tasks … are met in a walk by a person who has not used the client before …" —
   options `Record not verified (not available)` / `A new person walked it and met all five` / `A new person walked it
   and missed targets`; selected **Record not verified (not available)**.
3. "The self-review has used its three rounds … How should the run continue?" — options `Continue with round 4` /
   `Proceed without round 4`; selected **Continue with round 4**.
4. "PR #805 is ready except for Sonar … How should the run continue?" — options `Merge #805 with Sonar unknown` /
   `Stop: leave the PR open`; selected **Merge #805 with Sonar unknown**.
5. "The base branch moved … the head is now bfca3e53 … the merge added six ledger JSONs … this needs a fresh
   decision" — options `Merge #805 at bfca3e53` / `Stop: leave the PR open`; selected **Merge #805 at bfca3e53**.

No free-text operator message was given. Every action was taken on a selected option.

## 7. Rule check

`guard: none on this harness (unenforced)` — the resolve result reported `guard: none`, so there is no guard log to
read; this section counts the run's own actions.

- **Breaches by the run itself:** shell file reads instead of the file tools, in the evidence-gathering steps —
  `grep`, `tail`, `head`, `cat`, `ls`, `wc`, `sed`, `awk`, `find`-style listings over `pm-operator/target/screens/`,
  `pm-operator/src/`, the capture sets and the runs' logs (roughly sixty calls). The harness enforced nothing, so none
  was refused; the rule was nevertheless not kept. All repository edits, staging and commits went through the Edit/Write
  tools and `git -C {worktree} …`.
- No `git grep`, no `git stash/restore/checkout --/rebase`, no forced push, no direct build-wrapper or test-binary call:
  every build went through `plan-marshall:build-maven:maven`, every CI action through `plan-marshall:tools-integration-ci:ci`,
  every script through the executor.
- Spec read: `spec_source=ledger_worktree`; `spec_differ` was not reported (the copies agreed).
- `executor-skew`: `match` (executor 0.1.2266, lane 0.1.2266) — recorded, not asked.
- Sub-agents: one self-review session, dispatched for rounds 1-4; no kill, no restart of the run. The session
  re-read the lane text once after a long idle gap and recorded it.
- `deliverables_done=3` counts only fully met deliverables, and every evidence claim has an artifact (test report, job
  log, capture file or validator report).

## 8. Build server

Setup preflight: `ready` (`registered: true`). Every build of the run was routed to the daemon: **22 builds, all
`mechanism=daemon_longpoll`** (3 integration-test runs, 1 `package` module-tests run, 14 capture runs, 4 quality
gates), no `in_process_fallback`, no launch-fault retry, no killed job. One routed capture run hit the
daemon's supervisory bound (`timeout_used_seconds: 1800`, `timeout_source: explicit`) and was re-run with `--timeout
3600`, which completed; two capture runs failed on stale capture-set rows (`PLAN-33` `config-show`, `22`
`onboard-dialogue`) and one integration run failed two interrupt ITs on their exit-code assertion and passed on the
immediate re-run (job `6d9dc6b5…`). Queue waits are recorded per job (up to 294 s on the 15-set run). No
`runtime_stamp_reason` was carried: the stamp is `opencode`, `deepseek-v4.1-flash/high`, effort `high`, plugin
`unknown`, executor `0.1.2266`.

## 9. Residue

- One broken internal anchor in the design corpus (`04-console.adoc:27` → `15-overview.adoc#overview`), filed as
  `-001` (PLAN-07).
- Two raw `ESC[` page-key literals outside `Style`/`Glyphs`, filed as `-007` (PLAN-44; PLAN-38 is superseded).
- The overview's needs rows repeat a fact (`credential credential`, `cleanup d… cleanup`, `new findi… … · epic
  findings re…`), filed as `-002` (PLAN-246).
- The plan view's 80-column footer cuts `q leave`, filed as `-003` (PLAN-15).
- English text in the German `pm-operator -h`, filed as `-004` (PLAN-30 with PLAN-224).
- The raw `submit:TASK-003` link name, the console's raw ISO instant, the raw URI as a needs row's ended-work scope, and
  the title/id mix, filed as `-005` (PLAN-34 with PLAN-13 and PLAN-104).
- CC-V-08 stays an expected fail until PLAN-24's deliverable 4 lands, filed as `-006` (PLAN-24, Open Defect 21).
- `CLI-CC-V-03`'s same-age clause and `CLI-CC-V-07`'s two-terminal clause have no run; `CLI-VD-V-07` and `CLI-UX-V-07`
  need a person and the operator was unavailable. The result document records each reason.
- The German non-UTF-8 `--json --help` read the spec's Note asks for was not run (no capture set drives it; the lane may
  not start `pm-operator` in its own shell); it stands open.
- Three capture sets are stale or partly broken: `PLAN-33` at `config-show` (expects exit 1, gets 0), `22` at
  `onboard-dialogue` (the verb was removed), and `15-cli-footer-and-help-overlay` at `project-by-plan-80-en` (row 69
  does not settle; rows 70-71 do not run).
- One integration run failed two interrupt ITs on their exit-code assertion and was green on the immediate re-run
  (`InterruptDialogueIT.reviewInterrupt`, `.projectSetupInterrupt`).
- Sonar on this PR is `unknown`, never `0`: the docs-only change set makes CI skip `sonar-build`, the plan-less read
  answers `undecidable` / `analysis_revision_unavailable`, the quality-gate read is an HTTP 404 (`unknown`), and the
  operator selected the merge on that record. Nothing in the result document claims Sonar passed.
- The three analysis matrices the spec's Expected Surface names carry no verdict column at this head; nothing was moved
  into them, and the result document says so.

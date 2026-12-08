envelope_version=1
sender_type=plan
sender_id=rb-48-cli-json-output
epic=ui-improvements
kind=landing
created=2026-12-07T20:16:36Z

```landing-facts
schema=landing-facts/1
plan_id=rb-48-cli-json-output
epic=ui-improvements
pr=#760
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=1
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

## Deliverables

Runbook-lane run of PLAN-48 on `fix/48-cli-json-output`; PR #760 merged as `6ae191608f01a993af273072da7664d582579af6`. Scope: **deliverable 1 alone first**, the binding operator decision of 2026-12-03 ("D1 ships ALONE first") carried through 2026-12-06 ("D1 still ships alone first") and the re-grounding of 2026-12-06 ("D1 alone is emit-ready"). D2/D3 wait on Q-26; D4 runs after PLAN-241 (now landed).

- **D1 `plans --json` — Done-when 1 "A schema test of `plans --json`": met**, order `test-first`. Test `PlansJsonSchemaTest` (5 tests); written and seen failing at `c638aad2` against the unfixed code (the output was the status document, not the four collections), failing run identifier `8ee85718ae7f42d4abc2ac7b31525af0` (surefire report on `PlansJsonSchemaTest.documentCarriesTheFourCollections:78`); green at `7b68c5e7`. Commits: red test `c638aad2`, fix `7b68c5e7`, gate indentation `1203d6cf`, Sonar refactor `d3fdec25`.
- **D1 — Done-when 2 "Terminal check (screen capture) … before and after captures recorded": met**, order `none`. 16 captures at `.plan/temp/terminal/PLAN-48/before/` and `.../after/` (120×30 and 80×24, en_US.UTF-8 and de_DE.UTF-8): `plans --json` before = the status body, after = `{"projects":…,"plans":…,"epics":…,"needs":…}`; `status --json` and `needs --json` unchanged; a refused `--json` request exits 2 with its refusal on the merged PTY stream. The stdout/stderr split of a refused `plans --json` is proved at process level by `PmOperatorProcessIT.plansJsonRefusalSplitStreams` (the plan's own cleanup note: a PTY merges the streams, use process-level ITs). Attribute files are all-plain (no styling); the Standing Constraint's "no raw id / link / ISO time" clause governs rendered text, and a machine-readable document carries those values by contract.
- **D2 `--json` on listing verbs — not met**: held on the operator's Q-26 (wire pass-through or client envelope), still unrecorded (DS-6 absent). Not started.
- **D3 Schemas documented — not met**: held on the same Q-26 decision; the schema text belongs with D2.
- **D4 console `--json` never glyph-substituted — not met**: runs after PLAN-241, which has landed since the re-grounding; the D1-alone order keeps it out of this run. It remains open and is the next shippable unit (the console still wraps the writer in `AsciiOutput` before `PmOperator.execute`, `PmConsole.java:160`).
- Per-head test runs: the full suite (`verify -Ppre-commit`, 5988 tests) green at `ac4d9fb9` and at the merged head `2abbbd28`; the module build the spec's Standing Constraints name (`verify -Pintegration-tests -pl pm-operator`, 147 tests) green at `ac4d9fb9` and `d3fdec25`; CI (build 25/27, gate, integration-tests, SonarCloud) green at `2abbbd28`; the merge-group run green.

## Personas and skills

- Production code: `plan-marshall:persona-implementer`, with domain skills `pm-dev-java:java-core`, `java-lombok`, `javadoc`, `java-null-safety`, `junit-core`, `pm-dev-java-cui:cui-testing`, `cui-logging` — all loaded as standards.
- Tests: `junit-core` + `pm-dev-java-cui:cui-testing` (no `Generators` needed: the fixture data is the mock scenario and the expected values are the document's contract literals; `@EnableGeneratorController` not applicable to a fixture-driven schema test).
- Self-review rounds 1–3: `plan-marshall:persona-code-reviewer` (sub-agent, report-only).
- Skills added for surface drift: none — the change stays inside the declared surface.
- D2/D3/D4 personas and skills were not loaded: they were not worked on.

## Hypotheses

- `plans --json` delegates to the status, while `15-overview.adoc:20` promises projects, plans, epics and needs — **confirmed** at `PlansCommand.java:94` (`if (json && !ended)`) before the fix and `PlansCommand.java:144` (`statusCmd.json = this.json` in `delegateToStatus`), and by the "before" capture `plans-json-120x30-en.stdout.txt` (a status document).
- "Claim 1 contradicted" (needs/status/system/plans already carry `--json`) — confirmed by reading `NeedsCommand.java:46`, `StatusCommand.java:78`, `SystemCommand`, `PlansCommand.java:44`; it is why D1 is a repair, not an addition.

## Findings

- Self-review round 1: F1 `plans --json --ended` still delegates to `status --ended --json` — accepted as the ended-work selection's own document, stated in the PR body; F2 `{"running":false}` reuses the `status --json` precedent (a Q-26 sub-answer, kept, stated in the PR body); F3 needs without a project are dropped under `--project` (intended, documented in code); F4/F5 duplication nitpicks — refuted (existing module patterns); F6 capture-file header under-documented the refused line — fixed; DW2's stderr item — process-level IT added.
- Self-review round 2: N1 the process test needed a content assertion — fixed (`stderr` starts with `Glyphs.CROSS`, the renderer's mark, not the generic handler's); N2 no green IT run at the round-2 head — fixed.
- Self-review round 3: DW1/DW2 met on the evidence read; no new defect; one nitpick (exact-prefix vs `contains`) kept as strictly stronger. `self-review: clear`.
- PR review bots: CodeRabbit marker-bearing summary review of `ac4d9fb9` — "No actionable comments were generated"; zero findings, so nothing to dispose. Sourcery refused on its monthly quota ("Reviews resume on 21 December 2026") — optional, does not gate. SonarCloud: three new-code issues at `ac4d9fb9` (S3776, S1192, S1130) — fixed in `d3fdec25` (`runPrinted` extraction, a `VERB` constant, the test's unneeded `throws`), re-read confirmed 0.
- CI: all green on `2abbbd28`; the two transient local gate bound expiries were the daemon s bound under load, not a red build.

## Reviewers

- `coderabbit` (required): qualifying marker review at `ac4d9fb9` (`final_review_risk_coverage` `kind=reviewed`, `sourceCommitId=coveredCommitId=ac4d9fb9`), zero findings; `review_complete_after_handling` — the currency demand does not apply, no re-trigger for `2abbbd28`, and the bot itself skipped the later head (NEUTRAL, review allowance spent). Triggered once at 18:10Z.
- `sourcery` (optional): refused on quota at 18:09Z and 18:10Z; recorded, does not gate.
- The review gate on `2abbbd28`: `merge_allowed: true` (`all_handled`), unresolved threads 0, body findings 0, handled 0.

## Operator questions

None asked. No question tool was needed: the scope was the spec's binding operator decision, the gates held, and no rule had to bend. No free-text operator messages.

## Rule check

- `guard: none on this harness (unenforced)` — the resolve result reported `guard: none`, so the landing states the guard state as prose and does not claim "all kept" from a log.
- Deviations this run made: one `python3 -c "print(1)"` at the start of the investigation (forbidden inline Python; harmless, no effect), and one `git push --force-with-lease` where the push was a fast-forward (the lease resolved it; a plain push would have sufficed). Both are reported here, not hidden.
- Bound expiries: the pre-commit gate hit the daemon s bound twice (1680 s at `1203d6cf`, 2400 s on the `d3fdec25` working tree); the bound was raised (3600) and the gate then completed green (254 s), and the split parts (`test-compile` 27 s, `module-tests` 5988 tests 124 s) were also green. No build was submitted with the same bound after an expiry.
- `spec_source: ledger_worktree`, `spec_differ: true` at setup — the ledger worktree's spec copy was read; the main checkout's copy differed (the merge later brought main's ledger state in). The read was not silent.
- `executor-skew: match` (executor and lane both 0.1.2248) at run start; the executor was regenerated with the worktree and stayed `present`.
- Sub-agent use: three self-review rounds (report-only); no restart, no killed sub-agent, no re-dispatch beyond those rounds.
- Shell-file-operation check: the run used file tools for file reads and searches; the shell calls were executor invocations, git reads/writes and the build client. The `.plan/` writes are the progress file, the landing, the capture copies and the PR body slot (the provenance path a `prepare-*` verb returned).

## Build server

- Setup preflight: `ready` (registered). Every build was routed (`mechanism=daemon_longpoll`, `resolved=routed`); no in-process fallback and no `--execution-mode` override.
- Counts: daemon_longpoll builds: 21 (2 capture sets, 2 red test runs, 6 green unit/IT runs, 6 gate runs, 2 split parts, 1 indeterminate selection, 2 compile failures). Fallbacks/retries: one indeterminate selection refusal (`test_selector_matched_nothing` with `-am`) re-run without `-am`; two compile failures in the new test (a `byte[]` vs `String` `length` mix-up) fixed and re-run; two gate bound expiries as above.
- `runtime_stamp_reason`: none reported; `plugin_version: unknown` (the resolve result carries no version for this flat install).

## Residue

- D2 and D3 remain held on the operator's Q-26 (wire pass-through or client envelope; `find --json`; `--watch` with `--json`; the JSON when the runtime is not running). D1 keeps `{"running":false}`, the `status --json` precedent, and the schema test pins it; that is a Q-26 sub-answer, recorded in the PR body.
- D4 (console `--json` glyph substitution) remains open: PLAN-241 landed, so its ordering gate is gone; the console still wraps the writer at `PmConsole.java:160`.
- `plans --json --ended` prints the ended-work document (`status --ended --json`), not the four-collection one; stated in the PR body, since `15-overview.adoc:20` carries no exception for it.
- `15-overview.adoc:20` still says `status --json` and `plans --json` give the same picture; `status --json` keeps the status body, so the sentence is half-true until D2/D3 amend the design text.
- The mailbox reported `no_mailbox` / `never_delivered` at all three reads (setup, before self-review, before the enqueue): it could not look, which is not an empty mailbox.

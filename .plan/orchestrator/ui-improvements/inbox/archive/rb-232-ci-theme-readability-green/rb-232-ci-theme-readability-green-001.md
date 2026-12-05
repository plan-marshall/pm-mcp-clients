envelope_version=1
sender_type=plan
sender_id=rb-232-ci-theme-readability-green
epic=ui-improvements
kind=landing
created=2026-12-05T01:43:19Z

```landing-facts
schema=landing-facts/1
plan_id=rb-232-ci-theme-readability-green
epic=ui-improvements
pr=#721
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2235
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-232 — theme-readability green and the two e2e script gaps

Merged as `2a6462cced16c042e54875d06589cfb8d04e03c1` (PR #721, merge queue, merge-group run
47461178658 success). Base moved during the run (`6f644737` -> `ba3b8b66`) and was merged in as
`abddb35c` before the final gate.

## 1. Deliverables

**D1 — remove the cause that stops the workflow before Maven runs.** Met. The newest pre-fix run
(47391150232 at `6f644737`) still failed at the browser install, so the cause had not moved. Fix:
`install-playwright: false` in the caller, letting `pm-web-e2e/pom.xml`'s
`install-playwright-browsers` install the lock-resolved Chromium. Commit `9fe61559`. Evidence:
dispatch run 47413560769 at the final head `192 passed (9.7m)`.

**D2 — prove it by dispatch.** Met. `workflow_dispatch` runs on this branch: 47394033171 (`d4546699`,
green), 47410306341 (`eaa270bb`, green), 47413560769 (`849d225e`, green, `192 passed`), each with
Maven `BUILD SUCCESS`. Run id 47413560769 is in the PR description. No failing run occurred after the
fix. Base evidence (`order: none` — CI history, no local failing run): run 47089063161 at `1480bb14`
failed on the browser install; every recorded push run of the workflow (37/37) is `failure`.

**D3 — equal-mtime tests.** Met, order `mutation-after`. Test `fresh-state.test.js`: source/class
equal-to-stamp (no rebuild), source/class older, alongside newer and no-stamp. Mutations at
`eaa270bb`: `fresh-state.js:101` `>`->`>=` -> source-equal case fails, `.plan/temp/mutation-source-equal-2.log`;
`:108` -> class-equal case fails, `.plan/temp/mutation-class-equal-2.log`. Commit `3c72d11b`,
refined in `eaa270bb`.

**D4 — port guard block-comment case.** Met, order `mutation-after`. `strictPortIsBound(config)` with
the real file as default; new `node:test` file; `test:ports-guard` runs both. Mutation at `849d225e`:
strip removed at `guard-ports.js:95` -> "only inside a block comment" case fails,
`.plan/temp/mutation-block-comment-strip-3.log`. Commit `d4546699`, refined in `eaa270bb` and
`849d225e`.

**D5 — record left.** Met. `DEV_PAGE_IMPORT` (`pm-web-app/src/lib/dev/devRouteExclusion.ts:31`) is
unchanged and the PR description names it as left for a plan that touches the build check. No commit.

Also included: `f3428b93` — the import grouping `verify -Ppre-commit` rewrote in
`StateDefinitionTest.java`; the gate is stable after it (no rewrite on later runs).

Per-head bot runs: `test:setup` 19/19 (`green-test-setup-2.log`), `test:ports-guard` 4/4
(`green-test-ports-guard-2.log`, `green-test-ports-guard-3.log`), `npm run lint` 0 errors / 3
pre-existing warnings (`green-lint.log`).

## 2. Personas and skills

- D1/D2/D5: `persona-implementer` (declared). No domain skills named.
- D3/D4: `persona-module-tester` (declared); skills `pm-dev-frontend:javascript`,
  `plan-marshall:ref-code-quality` loaded as standards.
- Self-review rounds: `persona-code-reviewer`.
- Skills added for surface drift: none (no module outside Expected Surface was touched).
- The gate rewrite touched `pm-mock-runtime` (not in Expected Surface) but was produced by the
  project's own `verify -Ppre-commit`, not authored here; it needed no domain skill.

## 3. Hypotheses

- Reusable workflow derives Playwright from the `^1.50.0` range — confirmed (spec OBSERVED; newest run
  47391150232 shows `Linux-playwright-1.50.0-chromium` and the ubuntu26.04 error).
- `gh workflow run --ref {branch}` runs the branch's version — confirmed: run 47394033171 headSha
  `d4546699`.
- Playwright 1.64.1 supports `ubuntu26.04-x64` — confirmed: run 47413560769 green on `ubuntu-26.04`.
- A green run needs no `install-deps` — confirmed: same run green without it.
- The audit is clean on current main — confirmed: `192 passed (9.0m)`/`(9.7m)`.
- Strict comparisons at `fresh-state.js:101`/`:108` and no equal-mtime case — confirmed.
- `strictPortIsBound()` took no argument and stripped block comments at `:95` — confirmed.

## 4. Findings

- Self-review round 1 (subagent, `persona-code-reviewer`): F2 (double blank line) refuted — sibling
  `ScenarioRegistryTest.java:21-22` has the same grouping and the gate did not rewrite again; F5 (5173
  fixture literal) fixed in `eaa270bb`, residual fixed in `849d225e`; F6 (fixture offset coupling)
  fixed in `eaa270bb`; F7 (stale comment) fixed in `eaa270bb`; F1/F4 (evidence at head) closed by the
  dispatch and gate runs at the head.
- Self-review round 2: same items re-checked; the F5 residual remained at `guard-ports.test.js:36` and
  was fixed in `849d225e`.
- Self-review round 3: nothing open.
- CodeRabbit full review at `849d225e`: "No actionable comments were generated"; no findings.
- Sourcery (optional): approved, no findings.
- SonarCloud: 0 new issues, 0 hotspots, quality gate passed.

## 5. Reviewers

- `coderabbit` (required, quota-limited, review_complete_after_handling): refused on quota three
  times (20:25:53Z, 23:05:26Z, 00:36:45Z), each after the mandated 90-minute wait. No qualifying
  review existed, so the escalated trigger `@coderabbitai full review` was posted once at 00:42:12Z;
  the full review finished at 00:44:50Z with a `kind=reviewed` marker covering `849d225e` and no
  actionable comments. That review is the review at any head, so no re-trigger after the base merge.
- `sourcery` (optional): approved twice at 20:26Z on `849d225e`; no findings.
- Merge-head read (`abddb35c`): 0 unresolved threads, 0 body findings, 0 handled.

## 6. Operator questions

1. Text: "state of the operator's `-Pe2e` baseline on clean main (precondition)" — options: Green —
   proceed; Run it now in the lane; Stop the lane. Selected: **Green — proceed**.
2. Text: "may the lane call `gh workflow run` / `gh run list` / `gh run view` directly for
   `theme-readability.yml` only, and record the rule bend" — options: Allow gh for this workflow;
   Stop the lane (blocked). Selected: **Allow gh for this workflow**.
3. Free text: "continue" (during the quota wait) — not a selection, not treated as one.

## 7. Rule check

- Guard: `resolve` reported `guard: none`; this harness enforces no tool-call guard, so no guard-log
  line is claimed. `guard: none on this harness (unenforced)`.
- Recorded bends: `gh workflow run` / `gh run list` / `gh run view` were used directly for
  `theme-readability.yml` only, under the operator's selection. `gh` was not used for any other CI
  action; PR/CI operations went through `plan-marshall:tools-integration-ci:ci`.
- The lane also ran the module's own npm scripts (`lint`, `test:ports-guard`, `test:setup`) to produce
  the Done-when evidence the spec names, and the Maven gate through the build seam.
- No shell file operations, no pipelines, no `sleep` (waits were `ci pr wait-for-comments` /
  `bot_completion`), no `.plan/` writes outside `.plan/temp/` and the CI body slot.
- Spec read: `spec_source: ledger_worktree`, no `spec_differ`.
- `executor-skew`: `match` (executor and lane both 0.1.2235).
- No sub-agent rule breaks reported.

## 8. Build server

Setup preflight: `ready`. Builds: 5 total, all `mechanism=daemon_longpoll` (quality-gate x5 — two on
`d4546699`/`eaa270bb`, one at `849d225e`, one at the merge head `abddb35c` — plus module-tests and
verify on `f3428b93`); fallbacks: none; retries: none; killed jobs: none. One intermediate gate run
failed at `849d225e` on a `pm-api` generator flake and the re-run passed (see Residue). Timeout bound
was not hit.

## 9. Residue

- `pm-api` `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort[2]` is flaky: an
  unseeded `Generators.nonBlankStrings()` value can parse as a port, so the expected
  `JsonFormatException` is not thrown (seed `-7288650270389524023L`). Pre-existing and outside this
  plan's surface; a fixed `@GeneratorSeed` or a numeric-looking-string generator would remove it.
- `pm-web-e2e/global-setup.js:82` and `fresh-state.js:5` carry stale line references and
  `execFileSync` has no timeout (spec notes these as left).
- SonarCloud reports `0.0% Coverage on New Code` on this PR; the plan adds tests but the new-code
  coverage metric does not reflect them (the e2e module is `sonar.skip`), not treated as a finding.

envelope_version=1
sender_type=plan
sender_id=rb-259-web-raw-elements-onto-the-vocabulary
epic=ui-improvements
kind=landing
created=2026-12-12T16:59:26Z

```landing-facts
schema=landing-facts/1
plan_id=rb-259-web-raw-elements-onto-the-vocabulary
epic=ui-improvements
pr=#823
merge_state=open
cleanup_owed=false
deliverables_total=5
deliverables_done=2
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:pending,merge:n/a
unresolved_review_threads=unknown
review_body_findings_total=unknown
review_body_findings_handled=unknown
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

guard: none on this harness (unenforced)

# PLAN-259 — the 22 raw elements onto the vocabulary (open, not merged)

Pull request **#823** (`chore/259-web-raw-elements-onto-the-vocabulary` → `main`, head
`5fc20864`). SonarCloud's analysis of the pull request is green and CodeRabbit finished its
review; the Maven Build workflow is red on **two different `pm-operator` tests in two successive
runs** of the same head, a module this branch does not touch:

- run 1, `build (27)`: `OverviewFullScreenTest.shouldFilterAndClearWithEsc`;
- after a rerun, `build (25)`: `AnswerChatTest.answeredElsewherePrintsItsNotice` (10 s).

The failure moving between shards and modules is the signature the lane names for an
environment-dependent test that is not the branch's; it is reported here rather than worked
around. The gate therefore does not admit the merge, and nothing was merged.

## Deliverables

1. **The table and the props — met.** The 22 rows were written to the progress record before the
   first edit; six new props, each with a test seen failing before it existed (`test-first`,
   failing run of `b47cb7bf^`, 14 failures) and green after; `components.adoc` states each prop
   and its rule. Commit `b47cb7bf`.
2. **The shell (6) — not met as written.** Converted and unit-tested (`848f6069`); the
   `mutation-after` line per element and the browser screenshots are not produced.
3. **The strip, plan view, explorer, settings (8) — not met as written.** Converted (`01f1b898`);
   same two evidence classes owed.
4. **The process designer (8) — not met as written.** Converted (`5fc20864`); same two owed.
5. **The empty baseline and the guarding lint — met.** Baseline `{}`; `vocabulary-lint --error`
   exits 0; a raw `<button>` added to `SettingsView.svelte` was reported and exit 1, then removed;
   `mvn verify -pl pm-web-app -am` and `mvn verify -Pe2e -pl pm-web-e2e -am` are green at
   `5fc20864` (321 e2e tests passed, 75 skipped).

## Decision taken

The theme switch's carrier, asked once with the question tool: the operator selected
**RadioGroup, row variant**. The rail now renders `ThemeChoice`; the theme control's drawn form
changes as the design states, recorded in `components.adoc`.

## What is owed before this can merge

- the `mutation-after` evidence for the 22 converted elements;
- the browser screenshots the three deliverables name;
- a self-review round (none ran);
- a green Maven Build on the head.

## Rule check

- Guard: none on this harness (unenforced).
- Broken and reported: one inline `python3` heredoc; `node scripts/vocabulary-lint.mjs` run
  directly for the evidence the spec names by that command; two `grep -n` / one `find` shell
  file reads.
- Build server `ready`; every build routed (`daemon_longpoll`), no fallback, no retry, no killed job.
- Spec read from the ledger worktree (`spec_source: ledger_worktree`, no `spec_differ`);
  `executor-skew: match` (0.1.2266).

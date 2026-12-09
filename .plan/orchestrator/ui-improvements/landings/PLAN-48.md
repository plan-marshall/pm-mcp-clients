# Landing Analysis: PLAN-48 — cli-json-output (D2 and D3, the closing run; shipped)

epic: ui-improvements
workstream: WS-05
pr: #775 (merged 2026-12-08T21:53:54Z, merge commit `f3b767be`)

> Landing record of the 2026-12-08 lane run `rb-48-cli-json-output` (message
> `rb-48-cli-json-output-003.md`, created 2026-12-08T21:55:37Z). The run was bound by the landing note of
> 2026-12-08 to D2 and D3; D1, D4 and D5 shipped earlier (#760, #768; `landings/PLAN-48-D1.md`). With this
> landing all five deliverables of PLAN-48 are shipped. Earlier landing reports stay as the record.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 `plans --json` | shipped earlier | #760; `landings/PLAN-48-D1.md` |
| D2 `--json` on the listing verbs | done, 5 of 5 Done-whens | `ListingJsonSchemaTest` (8 verbs), `AsciiOutputPromptsTest.consoleRefusedJsonPrintsTheErrorBodyUnconvertedUnderLangC` and `.jsonUsageErrorIsConvertedUnderLangC`, `MachineReadableRulesTest`, `PlansJsonSchemaTest`; Done-when 5 captures are outside the diff (`.plan/temp/terminal/PLAN-48/`), not re-read |
| D3 Schemas documented | done, 2 of 2 | `01-commands.adoc#machine-readable` (`:168-221`), `15-overview.adoc:20` corrected; doc-review artifacts outside the diff, not re-read |
| D4 console never glyph-substitutes | shipped earlier | #768 |
| D5 `plans --json` repair | shipped earlier | #768 |

Landing facts: `pr=#775`, `merge_state=merged`, `deliverables_done=2` of 2 carried, `cleanup_owed=false`.
The completeness check read `complete: false` (`total_tokens` and `plugin_version` are `unknown`): the
runbook lane measured neither; recorded as unobserved, not as a lost fact.

Re-read of the review numbers (2026-12-08, `review-gate --pr-number 775`): `unresolved_review_threads=0`,
`review_body_findings_total=0`, `merge_allowed: true`, `all_handled`; Sonar was NOT independently re-read: the Sonar MCP does not carry the project (a bogus project key returns the same "No issues were found", corrected 2026-12-09), and the repository provider answers `undecidable` for a merged PR whose head branch is gone (`head_revision_unavailable`). The only witnesses are the lane's own `sonar_open_new_issues=0` and a green `SonarCloud Code Analysis` check on the PR; the other review numbers equal the landing's. `review_body_findings_handled` is not
re-verified (the progress file is the only record).

## Three-Layer Analysis

Dispatch: one read-only leaf (general-purpose, sonnet) over `git diff f3b767be^1 f3b767be` and the spec;
the orchestrator re-read the two claims it recorded below. Reading only: no build, no test run, no write.

### Layer 1 — Specified

| Finding | Claim | Verdict | Evidence |
|---------|-------|---------|----------|
| L1-1 | D2 Done-when 3 says `test-first` | stale: the conversion pre-exists at base, so only `mutation-after` is possible; the operator accepted it in the run | spec line 68; `PmOperator.java:305` |
| L1-2 | D2 Done-when 4: "the four empty collections with `running: false`" for the stopped runtime | broader than the code: only `plans --json` prints the four collections; `status`, `system` and `plans --json --ended` print `{"running":false}` | `PlansCommand.java:75` |
| L1-3 | the spec is silent on a stopped runtime for `questions`, `reports`, `projects`, `epic`, `plan` | they use `context.runtime(true)`: the runtime is started on demand, not reported as stopped; the docs table says nothing about it | leaf read; not asserted by any Done-when |
| L1-4 | the spec names `projects --list` | `projects --json` works without `--list` | `ProjectsCommand.java:75-77` |

No conflict between D2 and D3; `15-overview.adoc:20` is corrected and `03-dialogues.adoc` is covered by the
2026-12-03 cleanup note.

### Layer 2 — Implemented

- D2 and D3 trace to code and to a test that can fail; the mutation evidence is the lane's, in `.plan/temp/`,
  and was not re-run here.
- **Claim of the landing that the diff does not bear out:** "`MachineReadableRulesTest` (9 rules)". The class has
  **11** `@Test` methods (re-counted at `f3b767be`). `ListingJsonSchemaTest` has 14 tests, 8 of them per verb.
- **Files of the diff that no deliverable explains** (formatter churn of `-Ppre-commit`, harmless):
  `InstallationLayout.java`, `NullableContractTest`, `ScenarioNullContractTest`, `ProjectOpenEntryNullKindTest`,
  `PlanCommandTest`. The landing message does not name them.
- **Test rule departure:** `RefusalJsonDocumentTest` (9 tests) carries no `@EnableGeneratorController` and takes
  literal input (re-counted: 0 hits). CLAUDE.md requires the controller and generated input for a class that
  takes input data.

### Layer 3 — Correct

No major defect. The production code has no generic `Exception` catch or throw, no new `System.out` or
`System.err`, no new INFO log.

| ID | Severity | Where | Defect | Effect |
|----|----------|-------|--------|--------|
| L3-1 | minor | `PlanCommand.refuseOrThrow` json branch `:183-188` | unreachable: with `--json`, `--changes` and `--file` are refused first at `:200-205`, and the two conditions of the branch need them | dead code |
| L3-2 | minor | `StatusCommand.printStatusJson` | no longer catches `IOException`: a runtime that drops between the status read and the `--project` detail read ends as `internal_fault`, not the old fallback | a rare edge, a changed error code |
| L3-3 | minor, unverified by running | `status --json --help` under `LANG=C` | the picocli usage goes to the unwrapped stdout (machine-readable skips ASCII conversion), so localised help with umlauts reaches stdout unconverted | help text only, no JSON |
| L3-4 | minor | `plan.option.json` | key naming differs from the new `operator.json.option.*` keys | naming |

## Routing

PR #775 merged by the lane on the process's own gates (review handled, build and Sonar green). Nothing to
route to another repository.

## Reconciliation actions

- PLAN-48 `running → shipped`; `pr`, `landing` stamped; the pair archived after the message.
- The `15-overview.adoc` file shared with PLAN-248 (D3 of PLAN-248, the stale wireframes `:111-133`) is now on
  `main` as PLAN-48 left it; PLAN-248's lane sees the merge when it rebases. No ledger action.
- PLAN-63 `verify-cli-presentation` waits "after PLAN-48 in full": that condition is now met (see the anchor).

## Follow-ups

None staged (the operator words every staging). Residue to fold into the next CLI residue plan or into
PLAN-63: the dead branch (L3-1), generator input for `RefusalJsonDocumentTest`, the stopped-runtime wording
and the on-demand start of five verbs (L1-2, L1-3) in `01-commands.adoc`, the `--json --help` read (L3-3).

# Landing Analysis: PLAN-48 (part 1 of 4: D1 `plans --json`)

epic: ui-improvements
workstream: WS-05
pr: #760 (merge commit `6ae191608f01a993af273072da7664d582579af6`, merged 2026-12-07T20:15:04Z, branch `fix/48-cli-json-output`)

> Landing record for ONE deliverable of a plan that stays open: the runbook lane shipped D1 alone, as the operator's binding order of 2026-12-03 and 2026-12-06 says ("D1 ships ALONE first"). The row of PLAN-48 is therefore NOT `shipped`: it goes back to `staged` for the rest (see Reconciliation Actions), and this record carries no `pr` or `landing` stamp on the row. Runbook lane (sender `rb-48-cli-json-output`, message `-001.md`, created 2026-12-07T20:16:36Z, drained in the same round as the PLAN-245 staging). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged tree through `git show 6ae19160:`. The lane's facts are leads: its progress file, `guard.log`, build logs and capture files were not opened. 6 files, +473 −4: `PlansCommand.java` +177, `StatusCommand.java` +5 −2, `PlansJsonSchemaTest.java` +241 (new), `PmOperatorProcessIT.java` +16, `TuiCapabilityIT.java` +3 −1, `screen-captures/PLAN-48.txt` +33.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 `plans --json` prints projects, plans, epics and needs | shipped as specified, with two weaknesses (L2-1, L2-2) | `printOverviewJson` (`PlansCommand.java:163-198`) builds one `LinkedHashMap` of exactly `projects`, `plans`, `epics`, `needs` and prints it, never reaching `StatusCommand` for `json && !ended`; `fetchNeeds` reads every page, `--project` filters through `keeps`; a missing runtime prints `{"running":false}` (exit 0), a refused read prints nothing on stdout (the document is built before the print), the refusal on stderr, exit 1 |
| D1 Done-when 1: a schema test (test-first) | met by reading, "seen failing" not shown | `PlansJsonSchemaTest` has 5 tests; `documentCarriesTheFourCollections` compares `keySet()` with `assertEquals`, so an added or a missing key fails, and it rejects `workers_count`; `TuiCapabilityIT:360-366` is updated to the four keys. The PR is one squashed commit, so the red-then-green order (`c638aad2` then `7b68c5e7`) is the lane's evidence only |
| D1 Done-when 2: before/after captures incl. a refused request | partly met | the capture sets are not in the tree (only the 33-line command list `PLAN-48.txt`); its "refused" lines run `plans --json --no-such-option`, a picocli USAGE error (exit 2), not a refused runtime read (exit 1): the lane's sentence "a refused `--json` request exits 2" mixes the two. The real refusal is proved by `PmOperatorProcessIT.plansJsonRefusalSplitStreams` (`:303-316`: exit 1, zero stdout bytes, stderr starts with the renderer's `Glyphs.CROSS`) |
| D2, D3 | not started | held on the operator's Q-26 (DS-6 unrecorded) |
| D4 console `--json` never glyph-substituted | not started | its ordering gate (PLAN-241) is met; `PmConsole.java:160` still wraps the writer |
| Constraints | met except the test-input rule | no dependency, streaming JSON writer (`JsonTree.write`), no styling in machine output, `@NullMarked`, no new operator text; `PlansJsonSchemaTest` has no `@EnableGeneratorController` (L2-2) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (6 files, one command with a paging loop and a filter); the orchestrator re-read the load-bearing points at `6ae19160`: `printOverviewJson` and its `plans.addAll(detail.plans())` loop (`PlansCommand.java:163-198`), the absence of any project field in `ActivePlanSummary`, the absence of `@EnableGeneratorController` in the test, and `15-overview.adoc:20`.
- **Verdict:** layer 1 sound with one stale document line; layer 2 confirmed with **two majors** (the plan and epic entries lose their project; the test class breaks the input-data rule) and four minors; layer 3 one question that belongs to Q-26. The code is safe on `main`; the four-key document is correct, only less useful than the status it replaces for a multi-project consumer.

### Layer 1 — Specified

- The premise holds: before #760 `plans --json` delegated to `StatusCommand` (`delegateToStatus`) while `15-overview.adoc:20` promised one document of projects, plans, epics and needs.
- **L1-1 (info):** `15-overview.adoc:20` still says "`status --json` (and `plans --json`) gives a script the same picture". After #760 it is true for `plans --json` alone; `status --json` still prints the runtime status document (`StatusCommand.java:124-154`). This is the D2/D3 question (Q-26), not a lane error; D3 or D2 corrects the sentence. Other stale lines, untouched: `doc/claude_review/cli/ux/findings.adoc:174` (F-09), `plan.adoc:61`, `verification.adoc:81`.

### Layer 2 — Implemented

- **L2-1 (major, re-read by the orchestrator):** the `plans` and `epics` collections are the concatenation of every project's detail (`plans.addAll(detail.plans())`, `epics.addAll(detail.epics())`, `PlansCommand.java:175-179`), and neither `ActivePlanSummary` nor `ActiveEpicSummary` carries a project id. A consumer of `plans --json` cannot say which project a plan or epic belongs to, and one `plan_id` in two projects is ambiguous. The schema test pins `plan_id`, `title` and the other fields but never a project (`PlansJsonSchemaTest:84-89`). The status document the verb replaced nests them under the project.
- **L2-2 (major, re-read by the orchestrator):** `PlansJsonSchemaTest` carries no `@EnableGeneratorController` and draws nothing from `Generators`, while its project ids, page counts and scenario names (`:163-179`) are input data, not contract values. `CLAUDE.md` and the spec's Standing Constraints require both. The lane's landing does not mention it (it claims "no `Generators` needed: the fixture data is the mock scenario").
- **L2-3 (minor):** the document is a typed re-serialisation (`fromJson` then `toMap`), not a pass-through like `needs --json` and `status --json` (raw `bodyText()`): unknown wire fields are dropped, a `blocks` value outside the closed set becomes `"other"`, `since` is re-formatted. It is the client-envelope side of Q-26, taken for D1 only.
- **L2-4 (minor):** needs paging stops after page 1 when the runtime omits `total_pages` (`NeedsOperatorPage:100` defaults to 1) even if `has_older` is true; a huge `total_pages` bounds the loop only by that number.
- **L2-5 (minor):** a failed project detail (404 after the project vanished) aborts the whole document with exit 1 (fail-closed; the status tree tolerates it, `StatusCommand:420-426`); the read is N+1 sequential requests, not a snapshot.
- **L2-6 (minor):** `--project <unknown>` prints four empty arrays with exit 0 (no refusal; `status --json --project unknown` falls back to the status document). No test of an unknown project, an empty project list, `plans --json --ended`, or a `RuntimeUnavailableException` mid-read. `--by`, `--by-epic` and `--project .` are accepted and the grouping ignored.
- **L2-7 (minor):** duplication inside `PlansCommand`: the fetch / check-200 / parse pattern three times (`:210-266`), `ALL_PROJECTS = "."` re-declares `StatusCommand`'s literal, the paging reimplements `NeedsCommand.pagePath`. The `--json` help text says "overview" but `--json --ended` prints the ended-work document; the class Javadoc (`:45-52`) omits that exception.
- `StatusCommand` +5 −2 is a pure refactor (`NOT_RUNNING_JSON` extracted, `projectPath` made package-private): no behaviour change.
- Not shown by reading: the red run at `c638aad2`, the green runs (5988 tests, 147 ITs), the 16 captures, the three self-review rounds, the Sonar read at `ac4d9fb9` (three issues fixed in `d3fdec25`).

### Layer 3 — Correct

- **L3-1 (a question for Q-26, not a defect to fix inline):** `{"running":false}` has none of the four keys, so a script doing `.projects[]` fails on a stopped runtime. It is the `status --json` precedent, kept by the lane as a Q-26 sub-answer and pinned by the schema test; the operator decides whether the stopped case carries the four empty collections instead. Reported to the operator in the closing message of this round.
- `plans --json`.needs is a flat list across all pages while `needs --json` is a page envelope; same item fields, with the L2-3 normalisation.
- No consumer of the old status-shaped `plans --json` in `pm-operator` or `pm-web-e2e`; the only code expectation was `TuiCapabilityIT`, updated.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| Java 25, records, no generic `Exception`, JUnit 5 only, no Mockito | conforms | by reading |
| tests draw input from `Generators` with `@EnableGeneratorController` | **does not conform** | L2-2 |
| `@NullMarked`; JSON through the streaming API; no styling in machine output | conforms | `JsonTree.write`, the `project` field `@Nullable` and guarded |
| new operator text through `MessageCatalogue`, en + de | n/a | only a picocli option description changed |
| ZERO Sonar | PR-level confirmed by the lane (0 open new-code issues, gate `OK`), not shown by reading; see Anomalies for `main` | |

## Minors kept here (no deliverable)

L2-3 to L2-7 and L1-1's other stale documents. L2-1 and L2-2 are majors and become a deliverable (D5 of the PLAN-48 spec, folded in by the orchestrator, see Follow-Ups).

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`, `plugin_version=unknown`, `model=deepseek-v4.1-flash/high`, `effort=high`, `harness=opencode`): `inbox landing-check` reports `complete: false` with the two missing keys `total_tokens` and `plugin_version` (the harness gap of decision 8, 2026-11-23); `surface_delta` is `unmeasured` (neither declared nor realized surface supplied).
- The lane's own deviations (stated in its message): one inline `python3 -c "print(1)"` and one `--force-with-lease` fast-forward push; `guard: none` on this harness; two daemon bound expiries of the pre-commit gate (1680 s and 2400 s), the bound raised to 3600 and the gate then green.
- **The Sonar gate of `main` is still red** (`Maven Build` failure at `6ae19160`, run 47909176809; the Open Defect of the PLAN-72 landing). It routes to PLAN-245 (staged this round on the operator's word).

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `ac4d9fb9` with no actionable comments; later heads unreviewed (the bot skipped them, allowance spent); Sourcery refused on quota (optional, resumes 21 Dec 2026). `runbook_lane review-gate --pr-number 760` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`.
- CI at the merge commit: `Integration Tests`, `Theme Readability Audit`, `Scorecard` success; `Maven Build` failure (the `main` Sonar gate, above).

## Reconciliation Actions

- [x] row `status` → `staged` (D1 shipped; D2/D3 held on Q-26; D4 and D5 next) — not `shipped`, no `pr` or `landing` stamp on the row
- [x] spec `plans/PLAN-48-cli-json-output.md`: landing note, deliverable 5 (the D1 repair), expected surface
- [x] epic.md narrative reconciled
- [x] resume anchor updated
- [x] `queue-view.md` regenerated
- [x] inbox message archived

## Follow-Ups

- **D5 (folded into PLAN-48, orchestrator decision, confidence 78):** the project of each plan and epic entry (L2-1), the test class on `Generators` with `@EnableGeneratorController` (L2-2), a capture or process-level proof of a REAL refusal in place of the usage-error lines (Done-when 2), and a pin for `plans --json --ended`. The top-level keys stay exactly four.
- L2-3 to L2-7 stay in this record (rule R22: minors).
- L1-1: `15-overview.adoc:20` is corrected by D2/D3 once Q-26 is answered.
- **Q-26 sub-question (L3-1):** should `{"running":false}` carry the four empty collections? The operator's word; nothing staged.

# Landing Analysis: PLAN-219 — documents written by others at the start (D1–D3)

epic: ui-improvements
workstream: WS-04
pr: #735 (merged to `main` as `9d82103ad38c0fd070aae7e3de9061cd39f17099`, merge-group run 47615317274, success)

> Landing record for one shipped plan. Runbook lane (sender `rb-219-start-documents-by-others-mark`, message `rb-219-start-documents-by-others-mark-001.md`, drained 2026-12-06). Written by the `analyze` verb after verifying claims against ground truth (the PR through `ci pr queue-state`, the merge diff and the merged code through `git`, the provider's review numbers through `runbook_lane review-gate`).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 contract and mock carry the mark | shipped as specified; `StartPlanRequest.byOthers` is codec-only | `SourceTrust.THIRD_PARTY` (between `TRUSTED` and `UNTRUSTED`), `StartPlanRequest.java:43`, `StartStateResource.LINK_PICK` (`:124`, used at `:441`), the mock reads `paths` and `by_others` (`StartRegistry.java:623-626`, `888-936`), five en and de catalogue keys; `StartContractTest` and `StartRegistryTest` cover the round trip, marked/unmarked and the scripted outcome |
| D2 terminal offers and shows the mark | shipped as specified | `--by-others` on `PlanCommand:893`, `EpicCommand:435`, `RecipeCommand:84` mapped to `StartAnswers.byOthers`; refusal `StartDialogue.java:132-135`; prompt `:378-396`; renderer `StartRenderer.java:127-131` (ready row) and `:300-303` (source line); `PLAN-219.txt` captures en and de |
| D3 web offers the check and shows the mark | shipped as specified | `ConfinedFilePicker.svelte:209-214` (`CheckField` under the file group), `StartView.svelte:581-583` posts `by_others`, `client.ts` `SourceTrust` gains `third_party`, `SourceList.svelte:130-134` badge; three new `StartView.test.ts` cases |

The lane reports 3 of 3. By reading, every Done-when is met; what only a run shows (red-before-green order, the mutation artifacts, the 16 browser shots, Sonar 0, the reviewer events) is `not shown by reading`.

## Three-Layer Analysis

One read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`); the orchestrator re-read the points recorded below. By reading: no build, no test run, no write.

- **Re-read by the orchestrator at `84ba771e`:** every `byOthers` / `by_others` consumer under `pm-api`, `pm-operator` and `pm-mock-runtime` main (`StartPlanRequest` is referenced by `MockRuntimeEngine` only, and `byOthers` has no consumer outside the codec: the finding F2), and the merge diff size (85 files, 56 of them under `pm-operator/src/main`).
- **Verdict:** no layer-1 contradiction, no major or blocker; layer-2 findings minor; layer-3 findings minor and info.

### Layer 1 — Specified

The spec's "the outline settles the carrier" wording was superseded by the operator's decision of 2026-12-03 (the engine's `pick` link carries the mark); the lane followed the decision. The OBSERVED engine anchor (`3315b8a7`) cannot be re-read here: the local `pm-mcp-core` `state-catalogue/09-bootstrap-and-lessons.adoc:183` knows no `by_others`. Info; the spec itself says the clients are built against the spec and the mock.

### Layer 2 — Implemented

- **L2-1 (minor):** `StartPlanRequest.byOthers` has no production consumer. The operator never builds a `StartPlanRequest`; `MockRuntimeEngine` only uses `parsed.documents()` for a title. The Done-when "a request with and without `by_others` writes and reads it" is met at codec level only. `StartPlanRequest.java:43,81,113`.
- **L2-2 (minor):** the picker's "off by default on every open" reset has no test that can fail (no reopen test). `ConfinedFilePicker.svelte:37-43`, `StartView.test.ts:1065-1163`.
- **L2-3 (minor):** the PLAN-219 run touched about 50 `pm-operator` main files by the mandatory `-Ppre-commit` import-order rewrite (the `Glyphs` import moved; `RawEscapeGuardTest` `IOException` to `Exception` on two signatures). Behaviour-neutral by diff reading, outside the Expected Surface, and NOT in the landing's residue.

### Layer 3 — Correct

- **L3-1 (minor):** the pick wire contract is three independent string literals. The terminal spells `"pick"` (`StartDialogue.java:540`) although `StartStateResource.LINK_PICK` is public; the body keys `paths` and `by_others` are literals in the mock, the terminal and the web.
- **L3-2 (info):** mock simplifications: several picked paths become ONE source whose reference is the paths joined by `, `; a blank `paths` falls back to `DEFAULT_DOCUMENT`; a non-boolean `by_others` means unmarked (`StartRegistry.java:888-936`).
- **L3-3 (info):** every interactive document pick now asks an extra Enter-or-`o` prompt (`StartDialogue.java:378-396`); the prompt loop has no test for an unoffered answer or `leave`. Scripted `--document` runs are unaffected.
- **L3-4 (info):** wire asymmetry: the web always sends `by_others` (false when off), the terminal only when true. Both satisfy "false when absent".

**Layer verdicts:** layer 1 info only; layer 2 minor (3); layer 3 minor and info (4). No defect that needs the operator at once.

## Conformance to the Project's Own Rules

Catalogue keys exist in en and de (`start.documents.by_others_option`, `start.documents.by_others_requires_documents`, the three web keys); texts go through `{$t(...)}` sinks, no `{@html}`; new Java tests take input from `Generators` (wire names stay literal as the standard allows). The design corpus `doc/design/terminal-client/21-texts-starting.adoc` still lacks the two terminal keys (confirmed): outside the Expected Surface, reported by the lane.

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L2-1 `byOthers` codec-only | minor | `StartPlanRequest.java:43` |
| L2-2 reset on reopen untested | minor | `ConfinedFilePicker.svelte:37-43` |
| L2-3 unreported pre-commit churn (about 50 `pm-operator` files) | minor | the merge diff |
| L3-1 untyped pick literals; `LINK_PICK` unused in the terminal | minor | `StartDialogue.java:540` |
| the terminal design corpus lacks the two catalogue keys | minor | `doc/design/terminal-client/21-texts-starting.adoc` |
| `--by-others` option description mirrors the `--document` literal, not the catalogue | info | `PlanCommand.java:893`, `EpicCommand.java:435`, `RecipeCommand.java:84` |
| the lane's `ConfinedFilePicker` anchor `:196-201` is `:209-214` | info | landing text |

## Metrics and Anomalies

- Tokens: `unknown`. Model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2241`, plugin version `unknown`.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check` (`missing_keys`: `total_tokens`, `plugin_version`; the fifth landing in a row; recorded with the existing Open Defect). The lane DISCLOSED two rule breaks: the first CodeRabbit re-trigger 32 minutes after a refusal (the floor is 90), and shell file operations for read-only discovery.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `57d6954b` and `47949197`; every finding handled. Re-read at analysis time: `runbook_lane review-gate --pr-number 735 --required-reviewer coderabbit` gives `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, equal to the landing. Sourcery (optional) refused on its monthly quota (resumes 21 December 2026).
- CI/merge: `ci pr queue-state` reports `pr_state: merged`, `merge_commit_sha 9d82103a…`, merge-group run `47615317274` `completed` with `success`.
- Sonar: the landing reports `sonar_open_new_issues: 0`, gate `ok`. Not re-measured here; the figure is the lane's claim.
- Collisions: none observed with PLAN-204, 237, 238.

## Reconciliation Actions

- [x] row `status` → `shipped`; `pr` 735; `landing` `landings/PLAN-219.md`; `plan_marshall_plan_id` `rb-219-start-documents-by-others-mark`
- [x] epic.md narrative reconciled (STATE, Open Defects)
- [x] inbox message archived, then `archive-plan --plan-id PLAN-219`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile: no layer-3 or major defect; minors and infos stay in this record. Nothing is staged. If the operator wants them: the two terminal catalogue keys in the design corpus, and the typed `LINK_PICK` use, fit one small doc-and-code plan, or fold into PLAN-48 / PLAN-240 (both touch the same `pm-operator` command files).

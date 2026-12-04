# Landing Analysis: PLAN-214 — The Changes List Says When It Was Cut

epic: ui-improvements
workstream: WS-03
pr: #715 (merge commit `bbbe0b4f`)

> Landing record for PLAN-214 `changes-list-truncated`, a runbook-lane plan (sender `rb-214-changes-list-truncated`, message `…-001.md`, `deliverables_done=3` of 4, harness `opencode`, model `deepseek-v4.1-flash/high`). Written after the message was checked against git, the PR commit list and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; no build was run.
> **The headline: 3 of 4 deliverables are met, as the lane graded itself. The fourth, D3, lacks one browser observation ("a whole plan shows no notice"), which the lane said the mock cannot show; the mock README documents `POST /mock/broadcast` with a `plan.change_captured` carrying a whole `capture`, so it could have been shown. By rule R22 that is an evidence gap, not a deliverable. No blocker, no major, no test that cannot fail; nothing is staged.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — `pm-api`: the list carries `truncated` and the files left out | met | test-first, proven: red `234f3c77` (test only) before `eeae7959` | `PlanChanges` and `PlanChangesCaptured` carry `truncated` and `filesOmitted`; `requireCoherentCut` (`PlanChanges.java:68-77`) is called by both records; `files_omitted` is written only when cut (`:125-128`); an absent `truncated` reads as whole (`:196`); the Javadocs of `PlanChanges`, `totals()`, `totalsOf`, `PlanChangesCaptured.totals()` are corrected; `PlanChangesContractTest` (`@EnableGeneratorController`, count from `Generators`, wire names literal): `cutListRoundTrip` (`:138`), `wholeListNamesNoCount` (`:149`), `absentTruncatedReadsWhole` (`:159`), `cutListWithoutACount` (`:315`), `countWithoutTruncation` (`:321`), `negativeCount` (`:336`) |
| D2 — the mock serves a cut list and keeps the plan's size whole | met | test-first, proven: `30720bd7` before `29ca51e9`; the bound test is mutation-after (added on review) | `fix-relay` in `running-work.json` serves `truncated: true`, `files_omitted: 4` (`:3609-3610`), 12 listed rows summing 340/27/2, declared 16 (12 + 4); the size sites go through `sizeOf` and `agreesWith` (`MockRuntimeEngine.java:9234`, `:9247`; `ScenarioLoader.java:416`, `:429`); the loader refuses a mismatch naming the plan and a list over 1000 rows (`ScenarioLoader.java:744-762`); `statesTheCutOfTheList` (`PlanChangesScenarioTest.java:286`) fails if the helper reverts to `captured.totals()`; the README states the simplification (`pm-mock-runtime/README.adoc:140`) |
| D3 — the web app says the list was cut | partly | test-first, proven: `07575887` before `f69cac8b` (only the notice test is red there; the head and whole-list tests are regression guards); the browser clause is mutation-after | the `captured` arm gains `truncated?` and `files_omitted?` (`client.ts:543-556`); the notice is a sibling `<p data-testid="changes-list-truncated" class="… text-muted">` after the `<ol>` (`PlanChanges.svelte:~401-405`), the head keeps `changeText(change)`; en and de keys at line 64 of both packs, ICU plural forms as specified, key-set parity in `MessageCatalogueTest`; three unit tests plus the whole-list negative; 16 before/after screenshots (en/de, light/dark, 1440 and 390) show "4 more files not shown" and "4 weitere Dateien nicht gezeigt" below the last row with the head at 16 files. Unmet: "a whole plan shows no notice" in the browser |
| D4 — the design line | met | none (as specified) | `doc/design/shared/plan-view.adoc:190` states the whole size in the head, the cut ending with `plan.changes.list_truncated` and the count, the Runtime Model cross-reference and the terminal half as open; the anchor `#plan-changes` exists (`01-processes-and-transport.adoc:355` of the sibling documentation checkout); the PR body names both engine points |

## Three-Layer Analysis

### Layer 1 — Specified
3 of 4, the lane's own grade, and accurate. Nothing else is unmet. The not-captured and unavailable plans show no list at all, so they do not stand in for the whole-list observation.

### Layer 2 — Implemented
- Surface: every file of the Expected Surface is touched. Extras, justified by the size change: `pm-mock-runtime/README.adoc` (the spec's own hypothesis), `RunningWorkScenarioTest.java`, `PlanCommandTest.java:1021` (12→16 files), `pm-web-e2e/tests/plan-changes.spec.js:41` (12→16), a comment in `PlanView.svelte`. Unrequested behaviour from the review rounds: `declaredChangeOf` rewritten as a recursive tree walk (`MockRuntimeEngine.java:9155`), the loader refuses "more than one size of change", the 1000-file bound also applies to whole lists, `totalsOf` accumulates in `long` and throws on overflow (`PlanChanges.java:100`).
- Nothing weakened: `totalsAgreeWithThePlan` was rewritten with equal-strength per-figure assertions; `"insertions": 341` became `339` in the contradiction test (a cut list allows listed ≤ declared); no `@Disabled`.
- Rules: no Mockito or Hamcrest, `@EnableGeneratorController` on both Java classes, no jackson-databind (the codec uses `JsonTree`), no generic `Exception`, no `innerHTML`, `{@html}` or timer waits. The squash commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (after the author's line); no generator footer.
- Evidence order: the four review-round commits (`f55030ab`, `8155a139`, `e1b2fadf`, `21ea86cd`) each commit test and fix together, against the standing constraint "commit each red test before its fix, review fixes included"; `f55030ab` also carries the first bound test with the loader code it exercises.

### Layer 3 — Correct
- L3-1 (evidence gap, not a deliverable under R22): D3's browser clause "a whole plan shows no notice" was not demonstrated, though a whole `capture` can be broadcast (`POST /mock/broadcast`, `plan.change_captured`, documented in the mock README); `running-work.json` is the only scenario with `plan_changes`.
- L3-2 (the lane's misstatement, stated once; not a repository file): the PR body's test-evidence table names `refusesACutListOverTheBound` with the order `test-first`, but that test was added in `f55030ab` together with its fix and renamed `refusesAListOverTheBound` in `8155a139` (`PlanChangesScenarioTest.java:955`); the landing message says `mutation-after`. The PR body also marks the D3 browser row "met" where the message says "not fully met".
- L3-3 (minor): `PlanChanges.svelte:~404` renders `answer.files_omitted ?? 0`: a cut list with no count, or a numeric `truncated`, shows "0 more files not shown", which is false; on the same input `PlanChanges.fromMap` refuses the whole answer (`truncated` must be a boolean, `PlanChanges.java:196-203`), so the terminal fails hard where the web degrades wrongly. The old-daemon case (absent fields) is fine: the cast is unvalidated and `answer.truncated` is falsy.
- L3-4 (minor): `PlanViewCatalogueTest.java:57-82` ("seven texts verbatim") and its `requiredKeys` were not extended for `plan.changes.list_truncated`; the text is pinned only by `PlanChanges.test.ts`; key parity is covered generically. L3-5 (minor): the new overflow branch in `totalsOf` (`PlanChanges.java:100`) has no test.
- L3-6 (minor): `declaredChangeOf` takes the first `change` of any object with a matching `plan_id` across all scenario routes (the loader's "more than one size" check mitigates only at load time); `sizeOf` silently falls back to the listed totals when no declaration exists (`MockRuntimeEngine.java:9234`); `sizeOf` and `agreesWith` are duplicated verbatim in the engine and the loader.
- L3-7 (minor/nit): the four omitted files carry zero lines in the fixture, so the head's insertions and deletions equal the listed sums and only the file count shows the cut. L3-8 (minor/nit): nothing in e2e asserts `changes-list-truncated`, although `plan-changes.spec.js` already runs `fix-relay`'s cut list. L3-9 (nit): `JsonTree.integralNumber` accepts a string such as `"4"` for `files_omitted` (`JsonTree.java:386`, existing behaviour).
- Checked and fine: writer and reader symmetry (files, truncated, files_omitted; a whole list always writes `truncated:false`); the mock arithmetic; the notice is a plain `<p>` outside the `<ol>` in the muted `text-xs` style of the per-file notice (not a live region, acceptable for static content); en and de plural forms.
- Info: the terminal half is open by design (`ChangesLevel` marks only a cut file; `PlanCommand --changes` shows the plan's whole size but not the list's cut). The orchestrator still owes the two engine points in `briefs/engine-contract-questions.md` (the wire name `files_omitted`, and whether `truncated` is a boolean beside a count or the count itself).

### Conformance to the Project's Own Rules
- No rule break found in the diff; the standing constraint on commit order for review fixes was not followed (above). The Sonar zero "rendered by omitting `--rules`" cannot be verified by reading.

## Declaration Currency

- Line shifts of this landing: `client.ts` +10 after `:553`; `MockRuntimeEngine.java` +1 after about `:1580` and about +3 after `:9044`; `PlanChanges.svelte` about +19 after `:400`; `running-work.json` +2 after `:3608`.
- Edit candidates, non-running: PLAN-72 (`:153`, `:177`, `:222`, `:236`: `PlanChanges.svelte:569` is `:588`); PLAN-140 (`:431-432`: "PLAN-163 D0 (staged) corrects the `fix-relay` fixture" is stale, and `fix-relay`'s `change` is now 16/340/27/2, a cut list of 12 plus 4; any fixture naming a `change` for it must match or the load is refused); PLAN-215 (`MockRuntimeEngine.java:5055`→`:5056`; `client.ts:2001-2005,3460-3572`→`:2011-2015,3470-3582`); PLAN-236 (`:39`: `MockRuntimeEngine.java:6100-6104`→`:6101-6105`); PLAN-219 (`client.ts:1623/1624`→`:1633/1634`); PLAN-221 (`client.ts:2773`→`:2783`); PLAN-85 (`client.ts:5200-5235`, `:3121-3130` +10); PLAN-209 (`client.ts:5315-5316`→`:5325-5326`). PLAN-234, 44, 48, 50, 63, 226, 232: none.
- Running, not edited: PLAN-204 (`client.ts:558-568`, `:724-742`, `:4285` +10; `MockRuntimeEngine.java:4991-5005`, `:6896` +1) and PLAN-217 (`client.ts:1195-1196` +10).

## Metrics and Anomalies

- `total_tokens` unknown; CI and Sonar green per the message.

## Routing and Merge Behavior

Merged through the queue as #715 at `bbbe0b4f`.

## Reconciliation Actions

- [x] queue `PLAN-214` → shipped, row stamped (`pr` 715, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: one entry (L3-1 to L3-9), no plan staged (R22)
- [x] inbox message archived, then `archive-plan`
- [x] the engine-brief line named by D4 (checked, see the epic entry)

## Follow-Ups

None staged (R22: the evidence gap and the lane's misstatement are not deliverables; the rest are minors). Operator's word, optional: the whole-list browser observation via `POST /mock/broadcast`; an e2e assertion for `changes-list-truncated` (L3-8); the guard against the false "0 more files" text (L3-3).

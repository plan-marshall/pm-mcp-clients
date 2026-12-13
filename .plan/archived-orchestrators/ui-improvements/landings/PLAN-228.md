# Landing Analysis: PLAN-228 — The Routed Refusal Minors, One Kind Word, and the Terminal Chat's Trace

epic: ui-improvements
workstream: WS-05
pr: #683 (merge commit `99bda03b`, parent `c4fcaa97`)

> Landing record for PLAN-228 `cli-routed-minors`, a runbook-lane plan (sender `rb-228-cli-routed-minors`, message `…-001.md`, created 2026-12-03T02:34:51Z, harness `antigravity`). Written after the message was checked against git, `gh` and the merged tree (the message is a lead, never a fact). 44 files, +533/−225, 11 commits. A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the contested point (the committed German 80×24 delete screen) and it holds.
> **The headline: D1 and D2 are met in the code and their tests fail on a revert. D3's terminal Done-when is NOT MET and the lane merged anyway: the committed German delete screens still have a line cut mid-word at 80 columns ("1 nicht mehr re" / "gistriertes Projekt", "1 nicht mehr registriertes P" / "rojekt löschen?") and carry English words ("merged (#214)", "no change", "last sweep today"). The spec says an unmet terminal Done-when is a blocker reported to the operator, never a skip. The defects pre-exist this PR (the before-run has them); the plan's own change, the single "Delete?", is met in both languages. The lane says `deliverables_done=1` of 3: on the strict reading of the Done-when evidence orders that is right (see the addendum): D1 met; D2 met in code but two of its three Done-when clauses are not met as written.**

## Deliverable Fidelity vs Spec

| Item | Verdict | Evidence |
|------|---------|----------|
| D1(a) refusals on stderr | met | `EnrolHarnessCommand.java:122-123`; `ConfigCleanupCommand.java:436-439` (via `getErr()`); `RolesCommand.java:359-360`; the exit-3 stops (`EnrolHarness :115-119`, `ConfigCleanup :385-387,:458-460,:465-467`, `Roles :347-351`) stay on stdout; `ConfigCommand.java:755` decided and reported: `WriteOutcome.KEPT` exits 0, so it is no refusal |
| D1(b) one rendering of a 404 | met for `AnswerCommand` and `ProjectCommand`; `DecompositionSupport.notFound` partial | both follow the `ReportsCommand` pattern (a body with a code or message goes to `PlanCommand.refuseRead`, a bare 404 keeps the old line); `notFound` only renames `out` to `err` (`DecomposeCommand.java:272-279`) and still prints `decomposition.epic_not_found`, which the spec's Dropped-at-Grounding allows but its literal D1(b) text does not (L3-6) |
| D1(c) "Delete?" once | met | `CleanupCommand.java:1226-1229`: `consentTitle` no longer appends `delete_confirm`; the key is gone from both packs and from `26-cleanup.adoc` |
| D1(d) `StartApi` catalogue text | met, stronger than the spec | `StartApi.java:400-402`: a known code gives `linkId + refusal.message(locale)` and drops the server `message` (spec: catalogue text "before" the server's; L3-2) |
| D1(e) settings refusals | met | `OperatorRefusedException` gains `@Nullable reason()` (`:349-351`), read in the one parse; `WorkActionsClient.java:259` uses it; `PlanSettingsUpdateResult.java:83` `@Nullable`; the four PLAN-184 cases moved into `PlanSettingsBehaviour` (`@EnableGeneratorController`), generated ids |
| D1(f) review register | met | `workActionFindings` asserts `register=findings` |
| D2(a) one kind word | met | nine readers on `common.kind.*` (`EpicCommand` 2, `PlanCommand` 1, `StatusCommand` 3, `EndedWorkLevel` 1, `ProjectWorkLevel` 2); `FindCommand.kindOf` through `MessageCatalogue.format`; `overview.kind.{plan,epic}` removed from both packs and added to the retired list; `reports.adoc:390` names `common.kind.*` (anchor `texts-and-languages.adoc#kinds` exists); the `git grep` finds only the retired list |
| D2(b) wait reasons | met | the `UNREADABLE`/`HELD` test in en and de (4 rows, literal expected text); `EpicViewLevel.nextLaunchable` and its assert removed |
| D2(c) PM-WF-24 | met | two Implementation and two Verified-by links (link lines only; the four targets exist) |
| D3 terminal check | **NOT MET** | the four committed `.after.txt` equal the after-run's screens and the question appears once, en and de, with no raw key; but the German screens fail "no English on the German screen" and "no line cut mid-word at 80 columns" (L3-1) |

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. D3's terminal Done-when is the one unmet item; the lane reported it itself and merged.

### Layer 2 — Implemented
- 44 files (under the 100-file stop; the spec estimated about 40). Beyond the Expected Surface and consequential: `RecipeCommandTest`, `StartDialogueTest`, `OperatorRefusedExceptionTest`, `ProjectCommandTest` (one fixture), `26-cleanup.adoc` (a row), `texts-and-languages.adoc` (a stale sentence). A web `catalogue.test.ts` edit was reverted (`96966ee6`), as the spec requires. No item of PLAN-174 L1-2, L2-2, L2-6, L3-4, L3-6, L3-8, PLAN-138 L3-x or PLAN-224's landing minors was taken: no scope creep.
- History (from `gh pr view 683`): red-then-green pairs `c6c397e9` then `88ef1aaf`, `2fa054b4` then `3fa5474e`, `ccebd961` then `510de778`; `3e490b4e` is a Sonar refactor without a red test; `a358cb01` merges `main`. The red run's failure count is consistent (22 `RefusalStreamTest` + 2 `StartApiTest` + 2 `CleanupCommandTest` = 26). The `job-logs` ids cited for the mutation runs were not found (not verifiable).
- The PLAN-225 merge: the merged tree has both changes (`operator.actions.chat.older_unreadable` present in en and de; `delete_confirm` gone). PLAN-225 did not touch `WorkActionsClient.java` (only the operator packs overlap), so the spec's "two shared code files" was one pack file; no hunk lost.
- Concurrency: every new `RefusalStreamTest` case sits in the class that already carries `@ResourceLock(SYSTEM_PROPERTIES)`; the other new tests set no global.
- Code rules: no generic exception, no Mockito, no `System.out`, no key added to one pack only; `reason()` has Javadoc; the new `FindCommand.kindOf(String,String)` overload has none.
- Non-vacuity: every new test fails on a revert except two. `FindCommandTest.kindOfFallsBackToWire…` is partly vacuous: the old `getOrDefault` code also returns the wire value for an absent key, so it does not pin the migration to `MessageCatalogue.format` (the spec's "fails with `getOrDefault` restored" is unsatisfiable as written; the lane said so). `EpicViewFormattingTest.waitReasonLineNamesUnreadableAndHeld` is not red-first (the branches existed; only a key-swap mutation proves it; disclosed).

### Layer 3 — Correct
- **L3-1 (MAJOR, a spec Done-when unmet and merged; re-read):** `PLAN-174-cleanup-delete-80x24-de.after.txt` lines 7-8 and 19-20 cut a word ("…1 nicht mehr re" / "gistriertes Projekt", "…1 nicht mehr registriertes P" / "rojekt löschen?"); lines 11, 12 and 15 show "merged (#214)", "no change" and "letzte Bereinigung today 03:00". The before-run has the same defects (the diff of before and after is the removed "Löschen?" line and one newly visible line 1), so they pre-exist. INFER: the German preview is not width-wrapped, and `today` is an unlocalised relative-day word in product code; both need a plan of their own.
- L3-2 (minor): D1(d) drops the server message whenever the code is known, so detail is lost: `RecipeCommandTest.runRefused` asserted "No recipe with the key missing-recipe" and now only the generic title plus the link id; existing assertions in `StartApiTest:200` and `StartDialogueTest` were inverted to match. CodeRabbit's finding was handled but the strengthening was not flagged.
- L3-3 (nit): `StartActException.code()` still reads only the `error` member while `message()` now uses `refusal.code()`, which also reads a top-level `code`: a body with a top-level code gives `code() == null` but a catalogue line; no test asserts `code()` there.
- L3-4 (minor): `FindCommand.kindOf(String,String)` exists only for the test; its fallback test does not pin the stated change.
- L3-5 (minor): the `waitReasonLine` tests were not red-first (a spec defect, disclosed).
- L3-6 (minor): `DecompositionSupport.notFound` is a rename only against an ambiguous spec; the lane did not report it as an interpretation.
- L3-7 (minor, INFER): `ProjectCommandTest.projectUnenrolReportsAMissingProject`'s fixture changed from `{"error":"project_not_found"}` to an empty 404 so the old assertion stays green; `project_not_found` does not appear to be a known `ApiErrorCode`, so a runtime reply with an unmapped code now renders by body and the "{id} not found." line is lost; no test pins that.
- L3-8 (nit): `reason` is now sanitised and capped through `cap()` (before it was read raw): a hardening, not mentioned.
- L3-9 (nit): literal `"p"` plan ids remain in the outer `ControlDialoguesTest` (outside PLAN-184's cases, so in scope).
- L3-10 (nit): `-Ppre-commit` ran at `f9e2c79b` only (per the lane); later commits ran a plain verify.

### Conformance to the Project's Own Rules
- Guard none on the harness; skill claims by artefact only.
- The mailbox read used an invented address: `--plan-id 228-cli-routed-minors` (refused by the regex), then `plan-228-cli-routed-minors` (`no_mailbox` ×3). The real mailbox is `inbox/to/rb-228-…`; none was delivered, so "no mail" holds, but the three reads probed a non-existent address.
- `landing-facts`: `deliverables_done=1` against three "met" claims in the text; `total_tokens`, `model`, `effort` are `unknown` (`complete: false`).

## Declaration Currency

Staged specs naming a file this merge changed (informational; each re-grounded at emission):
- PLAN-140: shares seven files (`AnswerCommand`, `DecomposeCommand`, `StartApi`, `WorkActionsClient`, `StartApiTest`, `StartDialogueTest`, `26-cleanup.adoc`); `StartDialogueTest.java:830` is `:835`; `WorkActionsClient` anchors after `:264` shift by −1 (INFER from the hunk); its overlap bookkeeping ("PLAN-224: 5 shared code files", "PLAN-225 changes `WorkActionsClient.java`") is outdated; re-read the `AnswerCommand` 404 branch (`:166-182`, body-worded now), `StartApi.StartActException.message` (`:387-410`) and `26-cleanup.adoc` (a table row lost).
- PLAN-219: `PlanCommand.java:797` (`--document`) is `:889` at `99bda03b` (mostly PLAN-224's shift; this merge added +2 at `:173`); `EpicCommand.java:431` is current.
- PLAN-216: shares `overview.en.properties` (a hypothesis entry); keys after `:12-13` in `overview.{en,de}.properties` shift by −2. Nothing else stale.
- PLAN-44 (11 files), PLAN-48 (7) and PLAN-50 (2: `EndedWorkLevel`, `ProjectWorkLevel`): mechanical line shifts (INFER).
- 212, 213, 204, 192, 207, 215, 209, 210, 211, 214, 217, 218, 221, 85, 72, 226: checked, clean.

## Metrics and Anomalies

- `complete: false` on `total_tokens`, `model`, `effort` (and `plugin_version` unknown elsewhere); `sonar_open_new_issues=0` is the lane's claim (the SonarCloud check is SUCCESS; two findings on `510de778`, S1192 in `AnswerCommand` and S4449 in `OperatorRefusedException`, were fixed in `3e490b4e`).
- CodeRabbit reviewed `96966ee6` (one inline finding, fixed and replied); Sourcery approved the final head; the PR has no labels. The last commit was at 01:47:19Z; the queue entry time is not verifiable.
- The web retired-key list (`pm-web-app/src/lib/i18n/catalogue.test.ts:47-57`) intentionally excludes the two new retired keys and the web does not read them: an unowned, spec-excluded item.

## Routing and Merge Behavior

Merged through the queue as #683 at `99bda03b` (2026-12-03T02:33:30Z) with head `a358cb01`.

## Reconciliation Actions

- [x] queue `PLAN-228` → shipped, row stamped (`pr` 683, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the German delete screens (D3) and the minors
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged):
1. A plan for the German cleanup preview and capture residue (L3-1): wrap the preview at 80 columns, localise `today` and the capture fixture's English words (or adjust the fixtures); until then the PLAN-174 delete captures stay out of spec.
2. Decide L3-2: keep "a known code drops the server message", or show the server detail after the title.
3. Optional tests: an unmapped-code 404 for `project unenrol` (L3-7), `code()` for a top-level code (L3-3).
4. Re-ground PLAN-140 and PLAN-219 at emission (above).

## Addendum 2026-12-03 — a second run of the lane, report-only

The operator ran the PLAN-228 lane a second time after the merge (report-only; no code change, no branch, no PR; its audit record is `.plan/temp/rb-228-cli-routed-minors/progress.md`) and pasted its output. It confirms this record and is stricter on D2:
- D1 met; D3 not met (the German screens carry English fixture text and cut mid-word; the `.plan/temp/terminal/PLAN-228/{before,after}/` captures and the cited red and mutation logs are gone, so "the committed files equal the after-run's screens" is no longer evidenced by artefacts, only by the leaf's earlier diff).
- **D2 is not fully met by its own Done-when (evidence order `test-first`):** `FindCommandTest.kindOfFallsBackToWireWhenCatalogueKeyIsAbsent` was added in the fix commit `3fa5474e`, not the red commit, and does not fail with `getOrDefault` restored; the `waitReasonLine` tests (red commit `2fa054b4`) pass on the old code because the branches pre-existed, so only a key-swap mutation proves them. This record graded D2 "met" on the code and the disclosed deviations; the stricter reading stands: the lane's `deliverables_done=1` of 3 is accurate, and a test-first order cannot be repaired after the merge.
- The inbox resolver's `inbox_read_command` for this lane still emits `--plan-id 228-cli-routed-minors` (rejected by the `^[a-z][a-z0-9-]*$` validator): the standing digit-leading defect.
- The second run says closing the D2 and D3 gaps is a new change on top of #683 (a new branch and PR), not a re-run of the lane. Only D3's German screens are a code gap; D2's gap is evidence order.

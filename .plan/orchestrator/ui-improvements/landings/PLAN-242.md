# Landing Analysis: PLAN-242 — the documentation-read guard knows every read form, the exception-marker guard has no blind spot

epic: ui-improvements
workstream: WS-01
pr: #751 (merge commit `411b979586907fedda10aa95f64a70b0b2e59d82`, merged 2026-12-07T00:28:01Z, branch `fix/242-test-guard-residue`)

> Landing record for one shipped plan. Runbook lane (sender `rb-242-test-guard-residue`, message `rb-242-test-guard-residue-001.md`, created 2026-12-07T00:30:05Z, drained in the round "analyze, land and emit"). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged code through `git show 411b9795:`. The lane's facts are leads: the progress file, `guard.log` and the transcript were not opened.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 documentation-read forms | shipped as specified | `TestSourceRulesTest.java:585-590` (the call pattern holds `Path.of`, `Paths.get`, `Files.(read*\|lines\|newBufferedReader\|newInputStream\|walk\|list)`, `new File\|FileReader\|Scanner`, `getPath`, `getResource(AsStream)` and `.resolve`); seven positive fixtures with seven `@Test` methods (count equal, as the Done-when requires), each asserting one violation naming its form; `namesDocumentation` unchanged |
| D2 `Throwable`/`Error` and every main source root | shipped as specified | `ExceptionMarkerGuardTest.java:81` `BROAD_TYPE` with `Throwable\|Error`; `MAIN_SOURCE_ROOTS` (`:57`, one root, `src/main/java`) proven equal to `discoveredMainSourceRoots()` (`:94-115, :206`); `catch-throwable.txt` and `catch-error.txt` trip at line 5; no main-source hit existed, so no marker or narrowing was needed |
| D3 reason is any letter or digit | shipped as specified | `REASON_TEXT = [\p{L}\p{N}]` (`:85, :294`); `marker-non-ascii-reason.txt` silent, `marker-punctuation-reason.txt` trips `marker-without-reason`; `marker-without-reason.txt` and `marker-empty-block-reason.txt` are not in the diff, so their lines stay 5 and 7 |
| Constraint: test-only | met | 21 files, +413 −26, none under `src/main` (re-counted: 0 `src/main` paths); `StartContractTest.java:329-353` is the one test file outside the two guards, forced by tightening `.resolve(` |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf per landing (`execution-context-level-3`, by reading only); the orchestrator re-read the load-bearing points above and the seven `StartContractTest` edits at `411b9795`.
- **Verdict:** layer 1 sound; layer 2 confirmed; layer 3 no defect. No blocker; the code is safe on `main`.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (minor) | "every main source root" is left to convention: the lane discovers roots as the direct children of `src/main` holding `.java` files; a root added by a POM build helper outside `src/main` would not be seen | checked | confirms | `ExceptionMarkerGuardTest.java:206-226` |
| L1-2 (info) | the "negative fixture per added form" controls stay silent whether or not the form is in the pattern; they prove the `javadoc/` segment match only, the positive fixtures prove the form | checked | confirms | `TestSourceRulesTest.java:294-319` |

The spec's claim labels match the pre-change code (re-read at `411b9795^`); the hypothesis of a second source root is refuted for `pm-mock-runtime`. No layer-1 verdict is persisted: no finding names a corpus claim.

### Layer 2 — Implemented

| Deliverable | Test that can fail | Verdict |
|-------------|--------------------|---------|
| D1 | each positive test reads its own fixture and asserts the form's name in the detail; for `Files.walk`/`list`/`newInputStream` and `Scanner` the fixture also holds `.resolve(`, but the outer form is the leftmost match, so the assertion fails if the form is dropped from the pattern | checked |
| D2 | `scanReachesTheSources` asserts the roots equal `discoveredMainSourceRoots()`: an empty discovery, a dropped root and an added conventional root each fail it | checked |
| D3 | `marker-non-ascii-reason.txt` was the red case (the punctuation case already passed before the fix, matching the lane's "1 failure") | checked |

- **L2-1 (minor):** the class Javadoc and the PR body say the scan reads each main root "excluding `target/`"; no code excludes it (`ExceptionMarkerGuardTest.java:45`), the roots are simply limited to `src/main/*`: a vacuous sentence.
- **L2-2 (minor):** seven near-identical `@Test` methods where CLAUDE.md asks for `@ParameterizedTest` at three or more variants; the spec prescribes the equal count and the file's style is the same. A Sonar duplication risk reading cannot settle.
- **L2-3 (info):** the negatives are discovered by a glob over `doc-read-*-javadoc.txt` (eight cases with the older fixture); the discovery fails only on an empty set, so one deleted negative goes unnoticed.
- **L2-4 (info, claim b):** the seven `StartContractTest` edits swap path literals only (`doc` → `workspace`, `.adoc` → `.md`), no assertion changes; `ConfinedPath.resolve` has no `doc` handling, and the escape depth is unchanged. The leaf swept all 672 test files with a superset regex and found no `doc` literal left under the added call forms.
- Test-first order read from the branch commits: red `63f9b8b0`, `48365336`, `11d2d85a` before fixes `1b9ae6b4`, `e5c603b7`, `9354072d`; red and green log results are not shown by reading.

### Layer 3 — Correct

No defect by reading. Residual false positive: a non-Path `.resolve("doc")` (a URI or other resolver) would trip; none exists in the tree. Residual blind spots outside the spec: `new FileInputStream(String)`, `new RandomAccessFile`, `Files.newByteChannel`, and `Files.find`/`walkFileTree`/`newDirectoryStream` with a doc literal outside an inner `Path.of` or `.resolve` (L3-1, minor, not asked for). **Not shown by reading:** the zero-violation run of `treeIsClean`, the failing-at-base runs, Sonar.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| test-only, no `src/main` change | conforms | 21 files under `src/test` |
| JUnit 5 only, no Mockito or Hamcrest, no generic exception, no new dependency | conforms | imports are JUnit 5 and the JDK; the only throw is `IllegalStateException` |
| `@ParameterizedTest` for three or more variants | deviates (minor) | L2-2 |
| ZERO Sonar, `@NullMarked`, `Generators` | not shown by reading | Sonar needs a run; no new package; the guard tests take contract fixtures, as the existing ones |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 root discovery is by convention | minor | `ExceptionMarkerGuardTest.java:206-226` |
| L2-1 Javadoc names an exclusion no code makes | minor | `ExceptionMarkerGuardTest.java:45` |
| L2-2 seven near-duplicate methods | minor | `TestSourceRulesTest.java:226-292` |
| L3-1 further read forms the rule does not know | minor | `TestSourceRulesTest.java:585-590` |

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`), `model=unknown`, `effort=unknown`, `harness=antigravity`: an unobserved fact. Landing message INCOMPLETE under `inbox landing-check`: `missing_keys` `total_tokens`, `model`, `effort`; `plugin_version=0.1.0` is stated. The known harness gap (decision 8, 2026-11-23): one pointer line.
- Anomalies: one whole-reactor `verify` timed out at 1340 s and was run split (`quality-gate`, `test-compile`, `module-tests`, all green); two unrelated `pm-operator` flakes (`ActionsFullScreenTest.shouldOfferEndedChatAlone`, `TuiScreenDriverTest.compactAt80Columns`); six unrelated `pm-operator` format edits from `-Ppre-commit` were reverted to keep the scope test-only; the lane's tests counts (5,923 and 5,924) are its own.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed `bb7325ee` with one inline thread (derive the negative fixtures through a `@MethodSource`), fixed in `0eba656c`, replied and resolved; Sourcery refused on quota. `runbook_lane review-gate --pr-number 751` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`: identical to the landing. `review_body_findings_handled` not re-verified (progress file not opened).
- CI/merge: merge queue, `411b9795`, CI green at `a4e641a2`; no collision reported.
- Sonar: the lane reports `sonar_open_new_issues=0`, gate `ok`; the orchestrator's re-read returned no figure, so the `0` is neither verified nor contradicted.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 751
- [x] row `landing` stamped `landings/PLAN-242.md`
- [x] row `plan_marshall_plan_id` stamped `rb-242-test-guard-residue`
- [x] epic.md narrative reconciled
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

None required. The L3-1 blind spots (`FileInputStream`, `RandomAccessFile`, `newByteChannel`, `Files.find`) are the same class of hole this plan closed; a future guard-residue plan may take them on the operator's word; nothing is staged.

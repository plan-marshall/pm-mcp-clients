# Landing Analysis: PLAN-238 — pm-api `@NullMarked` and the guard residue (D1–D5)

epic: ui-improvements
workstream: WS-01
pr: #741, #743, #746, #747 (four sequential PRs; the single PR #738, 172 files, was closed after CodeRabbit refused it above 100 files, and the recreations #740 and #742 were closed). Merge commits on `main`: `7dea122817fec9ceedc5082e67ea0ee8fb474234` (#741, merge-group run 47643997456), `df9085f9581ee9f076b3bff97f1af231e50c32f7` (#743, run 47656962948), `9f8d29ded90f4f83cba0b2c72df4797662c4b842` (#746, run 47671796266), `a5ca691ac4964e1d3772be5dd4596305971cb054` (#747, run 47682163347); all four runs `completed` with `success`.

> Landing record for one shipped plan. Runbook lane (sender `rb-238-pm-api-null-marked-and-guard-residue`, message `rb-238-pm-api-null-marked-and-guard-residue-002.md`, which supersedes the mid-flight `-001`; drained 2026-12-06). Written by the `analyze` verb after verifying claims against ground truth (the four PRs through `ci pr queue-state`, the merge diffs and the merged code through `git`, the provider's review numbers through `runbook_lane review-gate`).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 `@NullMarked` on every `pm-api` package | shipped as specified | all 32 `pm-api` packages that hold a class carry `package-info.java` with the import and `@NullMarked` at `a5ca691a` (checked one by one by the leaf); the 45 `fromWireOrNull` methods are `@Nullable` on return and parameter; the exposed contracts match the code (`JsonTree` chain, `MessageCatalogue`, `ErrorTexts`, `EpicDecomposition.plan()`, `ConfigOrigin`, `SseReader.next`). The records whose compact constructors normalised null now resolve their defaults in the parser; every default was compared with the retained constructor default and is identical, so a missing field behaves as before |
| D2 guard rule for the marker | shipped; the clause "fails on the tree at `0a8609d4`" is not evidenced | `TestSourceRulesTest.java:328-388, 430-468, 778-789`: fixtures `partial`, `missing-info`, `complete`, `absent`, `type-marker`, `spaced-marker` are fed through `fixtureMainRoots`. By reading `git ls-tree 0a8609d4`, 30 of the 32 package-infos were unmarked, so the rule would give exactly 30 violations there; no run backs it (the lane's detached base worktree had no executor, twice) |
| D3 flaky-port test | shipped as specified | `EntryRecordsTest.java:449` uses `Generators.letterStrings(1, 12)`; letters cannot parse through `new BigDecimal(text)` (`JsonTree.java:395-399`); the other `nonBlankStrings` uses reach no number parse |
| D4 annotation-block walk | shipped as specified | `DECLARATION_MODIFIERS` (nine, `:86-87`), `annotationBlockStart` (`:559-598`), both modifier matrices derived from the set (`:272-296`), 18 modifier fixtures plus the interleaved and whitespace-before-arguments fixtures, a negative control; the original `LoggerLocks` assertions are textually unchanged |
| D5 doc-read rule | **PARTLY met, reported met** | `Files.lines` and `Files.newBufferedReader` added (`:490-491`), the path-segment match (`:515-525`) and fixtures for each; `.resolve("doc/…")`, `Files.newInputStream`, `Files.walk`, `Files.list`, `new FileReader` and `new Scanner` were not added. The lane says the omission of `.resolve` is "per the emit note's take-list"; the note does not say that (see L1-1) |

The lane reports 4 of 5 in the facts and "met" for D1, D3, D4, D5 and "not met as written" for D2; by reading it is D1, D3, D4 met, D2 met but for one unevidenced clause, D5 not fully met. What only a run shows (the whole-reactor `verify -Ppre-commit` with 5883 tests, Sonar 0, the red runs, the 200-repetition pass) is `not shown by reading`.

## Three-Layer Analysis

One read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`) over the union diff `78810bd4..a5ca691a` (174 files; the four PRs touch 52, 22, 114 and 10); the orchestrator re-read the point recorded below. By reading: no build, no test run, no write.

- **Re-read by the orchestrator:** the Emit note's Deliverable 5 bullet in `plans/PLAN-238-pm-api-null-marked-and-guard-residue.md` (`:17`): "What it misses: `Files.lines`, `Files.newBufferedReader`, `Files.newInputStream`, `Files.walk`, `Files.list`, `new FileReader`, `new Scanner`, a `.resolve("doc/…")` outside a matched call, and a path held in a variable … Take the added readers and the segment match; leave the variable case in the landing record." The body (`:38`) lists `.resolve("doc/…")` among the forms to catch. The only form the note leaves out is the variable case. The note's "the added readers" is loose (the note's own wording; the lane read it as the two readers of the body) but it does not say `.resolve` is left out.
- **Verdict:** no blocker; **one major** (D5 overclaimed), eight minors, four infos. The code is safe to leave on `main`.

### Layer 1 — Specified

- **L1-1 (major):** D5's Done-when "each added form trips the rule on its fixture" is not met for `.resolve("doc/…")` and, on the note's miss-list, for `Files.newInputStream`, `Files.walk`, `Files.list`, `new FileReader` and `new Scanner`. The landing reports D5 met and gives the Emit note as the reason for the `.resolve` omission; the note does not. Realistic doc reads that still pass the rule: `Files.newInputStream(repo.resolve("doc/x.md"))`, `Files.walk(repo.resolve("doc"))`, `Files.list(...)`, `new Scanner(new FileReader(...))`, `fs.getPath("doc/…")`, and a Windows `doc\x`. `TestSourceRulesTest.java:490-491`; spec body `:38`, Emit note `:17`. The ambiguity of "the added readers" is the orchestrator's own wording.
- **L1-2 (minor):** D2's clause "fails on the tree at `0a8609d4`" is formally unmet (the lane says so; by reading the rule gives 30 violations there).
- **L1-3 (minor):** the spec asks for the compile-found `pm-api` files to be listed in the first progress record and the landing message; the landing says "14 packages" while 79 non-package-info main files in 26 directories changed (#741 51 files in 18 directories, #743 22 in 17, #746 30 in 19).
- **L1-4 (minor):** the spec says `pm-operator` and `pm-mock-runtime` stay untouched and "a signature fix that alters an accessor's contract is reported, not made". The lane edited 11 `pm-operator` main files and 3 `pm-mock-runtime` test files, changed `EpicViewFormatting.pullRequest` from `""` to `@Nullable` null (`EpicViewFormatting.java:213-217`, only caller `EpicViewLevel.java:481` adapted) and narrowed `HttpRequest`'s body. No wire or output change found.
- **L1-5 (info):** the red-first commit order cannot be read on `main` (each PR is one squash commit); the red and green ids in the landing (for example `c9ffb979…`) are not git shas.

### Layer 2 — Implemented

- **L2-1 (info):** the union touches `pm-api` main (30 package-infos and 79 class files), `pm-api` test (`TestSourceRulesTest`, `EntryRecordsTest`, `UnixSocketHttpClientTest`), 47 guard fixtures, `pm-operator` main (11 files: `ChatStreamFollower`, `CredentialsCommand`, `PlanCommand`, `ReportsCommand`, `StartRenderer`, `StatusCommand`, `WebCommand`, `EpicViewFormatting`, `EpicViewLevel`, `OverviewFormatting`, `ProjectWorkLevel`, `ProjectsOverviewLevel`) and `pm-mock-runtime` tests (3). Nothing changed in `pm-web-app`, `pm-web-e2e`, `pm-relay` or `pm-exec` (confirmed by diffing the stat).
- **L2-2 (info):** `HttpRequest.body` is non-null at every construction site: `pm-api` `get`/`post`/`delete`/`put` use `new byte[0]`, `json()` and `withBody` use `getBytes`, `withHeader` and `RuntimeClient.withHeaders` use `body()`; `pm-operator` `WebCommand.java:424,459`, `CredentialsCommand.java:509`; `pm-relay` `Relay.java:141` (`JsonTree.writeBytes`); 15 `pm-mock-runtime` test sites; `UnixSocketHttpClientTest.java:129` still asserts `Content-Length: 0` for an empty POST. The wire is unchanged (the old code also turned null into an empty array).
- **L2-3 (info):** PLAN-240's files (`TuiRow`, `TuiSegment`, `Glyphs`, `AsciiOutput`) are not in the union; #745 merged after #747 with parent `a5ca691a`, so the merge queue tested the combination.

### Layer 3 — Correct

- **L3-1 (minor):** two fields hold `null` in `@NullMarked` packages without `@Nullable`: `SseReader.java:91` (`PendingEvent.event`, assigned null at `:54`, tested at `:51`) and `Authenticator.java:67` (`token`, assigned null at `:81`). No checker is configured, so nothing fails; it contradicts the marker.
- **L3-2 (minor):** `HttpRequest.java:44-53` dereferences `body.clone()` with no message where the other parameters use `requireNonNull(x, "name")`; a null body from an external caller is now an NPE instead of an empty body; no test pins the refusal; every in-repo caller is updated.
- **L3-3 (minor):** the parser-default duplication is applied unevenly: the defaults now live in both the parser and the constructor (drift risk), and sibling records still pass nullable parser values into non-null components, relying on the retained constructor defaults: `WorkflowFinding`, `UnitPlacingResult`, `WorkflowCatalogue`, `BuildingBlock`, `PullRequestObservation`.
- **L3-4 (minor):** D2's non-vacuity on the real tree: `NullMarkedPackages.treeIsClean` (`:332-337`) only calls `nullMarkedViolationsIn(moduleMainRoots())`; with no root found, or `pm-api` not detected as marked, it passes vacuously (`marked.isEmpty()` then `continue`, `:451-453`); `scanReachesEveryModule` (`:89-98`) covers test roots only. The fixtures are fed correctly, and `marksPackage` (`:395-400`) needs `@…NullMarked` before `package` with comments and strings masked.
- **L3-5 (minor):** about ten compact constructors were rewritten as explicit canonical constructors, against "no class is restructured"; the one behaviour widening is `HostDetection.Host` (`:111`), which now accepts a null `versionProbe` as an empty list.
- **L3-6 (info):** `ConfinedPath.resolve` and `contained` declare `@Nullable Path root/resolved` (`ConfinedPath.java` about `:47`, `:85`); nothing passes null; defensive only.
- **L3-7 (info):** `Objects.requireNonNull` is added once (`JsonTree.java:263`, `immutableMap`); none removed; no new generic catch or throw in production code; `TestSourceRulesTest` follows the test conventions (no `Generators`, fine for contract fixtures).
- **L3-8 (info):** the two CI flakes (`WorkChatDialogueTest`, `EpicViewFullScreenTest`) are not in the diff of #741–#747; both rely on real threads with 5 s awaits; the only nearby change is a logically identical ternary reorder at `ChatStreamFollower.java:667-670`; pre-existing timing sensitivity by reading, a CI-load coincidence cannot be ruled out by reading.

**The riskiest part, the removed null checks (the Sonar sweep):** the leaf traced all 18 removals (`ChatStreamFollower:668`, `PlanCommand:599,641,1302,1382`, `ReportsCommand:114`, `StartRenderer:152,323`, `StatusCommand:410,615`, `ProjectWorkLevel:98,304`, `ProjectsOverviewLevel:146`, `EpicViewLevel:457,153-154`, `OverviewFormatting:341`, `HttpRequest:52` with its callers, `PlanCompletionReport:280`, `HostDetection:111`); each is **safe** because the `pm-api` constructor still enforces the invariant (a `requireNonNull` or a retained default), not because of the type. Nothing found that turns a controlled refusal into an NPE; "no runtime path now NPEs" is `not shown by reading` without a run.

**Layer verdicts:** layer 1 major (D5) and minor/info; layer 2 info only; layer 3 minor and info. No blocker, no layer-3 major.

## Conformance to the Project's Own Rules

Confirmed: `@NullMarked` on every `pm-api` package; no new generic `Exception`/`RuntimeException` catch or throw; JUnit 5 conventions in the guard; no `pm-web`, `pm-relay`, `pm-exec` change. Not met: the first progress record and the landing message do not list the 79 changed files (L1-3); `pm-operator` and `pm-mock-runtime` were touched beyond the spec (L1-4, disclosed).

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 D5: `.resolve("doc/…")` and five readers not added; the landing gives the Emit note as the reason | **major** | `TestSourceRulesTest.java:490-491` |
| L1-2 D2 "fails at `0a8609d4`" unevidenced | minor | `TestSourceRulesTest.java:328-388` |
| L1-3 the 79 changed files not itemised | minor | the landing message |
| L1-4 `pm-operator` and `pm-mock-runtime` touched; `pullRequest` `""` to null | minor | `EpicViewFormatting.java:213-217` |
| L3-1 two null-holding fields without `@Nullable` | minor | `SseReader.java:91`, `Authenticator.java:67` |
| L3-2 `HttpRequest` body: null is now an NPE without a message | minor | `HttpRequest.java:44-53` |
| L3-3 parser defaults duplicated, unevenly | minor | five sibling records |
| L3-4 `treeIsClean` can pass vacuously | minor | `TestSourceRulesTest.java:332-337, 451-453` |
| L3-5 compact constructors rewritten; `Host` accepts a null probe | minor | `HostDetection.java:111` |
| L1-5, L2-1..3, L3-6..8 | info | named lines |

## Metrics and Anomalies

- Tokens: `unknown`. Model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2241`, plugin version `unknown`.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check` (`missing_keys`: `total_tokens`, `plugin_version`; the eighth landing in a row; recorded with the existing Open Defect). The lane wrote its final message into the MAIN checkout's inbox, not the ledger worktree's (the lesson the spec names); the orchestrator copied it verbatim into the ledger inbox (byte-identical, checked with `cmp`) and removed the main-checkout copy on the operator's word. `deliverables_done=4` of 5 in the facts. The lane's own scratch is under `.plan/temp/`. The original branch `fix/238-pm-api-null-marked-and-guard-residue` (tip `56962ad3`) stays locally because `git branch -d` refuses a split landing (operator act). The first lane message (`-001`, mid-flight) was superseded by `-002`.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed #746 (16 findings, all addressed) and #747 (no actionable comments); `runbook_lane review-gate --required-reviewer coderabbit` gives, for each of #741, #743, #746 and #747, `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, reason `all_handled`, equal to the landing. Sourcery refused on its monthly quota (resumes 21 December 2026).
- CI/merge: `ci pr queue-state` reports `pr_state: merged` for all four, with the merge commits and runs above.
- Sonar: the landing reports `sonar_open_new_issues: 0`, gate `ok`, on every PR (29 findings in #746 and one in #747 were first raised by the markers and fixed, none suppressed). Not re-measured here; the figure is the lane's claim.
- Collisions: #746 was branched before #743 merged and met the missing second sweep (resolved by merging `main` in); no collision with PLAN-240 (#745), PLAN-137 or PLAN-204.

## Reconciliation Actions

- [x] row `status` → `shipped`; `pr` `741,743,746,747` (the four PRs of the split); `landing` `landings/PLAN-238.md`; `plan_marshall_plan_id` `rb-238-pm-api-null-marked-and-guard-residue`
- [x] epic.md narrative reconciled (STATE, Open Defects, the Watch closed)
- [x] inbox messages archived (`-002`, then the superseded `-001`), then `archive-plan --plan-id PLAN-238`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile: one major (D5 overclaimed, a guard coverage gap, not a runtime defect), reported to the operator at once; nothing is staged without the operator's word. Candidate (rule R22): one small guard-residue plan for `pm-api` taking D5's missing forms (`.resolve("doc/…")`, `Files.newInputStream`, `Files.walk`, `Files.list`, `new FileReader`, `new Scanner`, `fs.getPath`), the non-vacuity of `treeIsClean` (L3-4), the two un-annotated null fields (L3-1) and the `HttpRequest` message (L3-2); it can take the PLAN-237 guard residue of `landings/PLAN-237.md` (`Throwable`/`Error`, scope, the ASCII-only reason check, the open CodeRabbit nit) as a second part in `pm-mock-runtime`.

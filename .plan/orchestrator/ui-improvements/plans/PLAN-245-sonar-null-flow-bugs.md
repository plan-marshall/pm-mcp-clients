# PLAN-245: Java: clear the 34 null-flow bugs that turned the Sonar gate of `main` red

epic: ui-improvements
workstream: WS-05

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-12-07 on the operator's word: asked how to route the Open Defect "Sonar quality gate of `main` is red since 2026-12-07", the operator chose proposal 1, "Stage one plan for the Java null-flow findings". The cause of the red gate is NOT verified (see Claim Labels); the plan fixes the findings, which is right whatever the cause.
> - The plan belongs to WS-05 only because that workstream owns `pm-operator` and `pm-api`; it is not a UI plan and it serves no UI deliverable. It is the epic's one cross-module hygiene plan.
> - Grounded at `origin/main` `6ae19160` (PR #760); the Sonar read is of 2026-12-07 and covers the analysis of `main` after #759 (`bea1a3db`). Line numbers come from that Sonar read and are leads: re-read each site at outline.
> This spec is SELF-SUFFICIENT.

## Objective

The Sonar quality gate of `main` fails on `new_reliability_rating` (actual 3, threshold 1; the other five conditions are OK). It carries 34 open BUG issues: 27 of `java:S2583` ("condition always true/false"), 6 of `java:S2637` ("@NullMarked but null is returned or assigned") and 1 of `javabugs:S2259` ("access that will throw a NullPointerException"). They sit in `pm-api` (27), `pm-operator` (6) and `pm-mock-runtime` (1), in code none of the recent plans touched, and they break the project's zero-finding rule. The plan clears all 34 with no change of behaviour that a caller or a test can see, so that the gate of `main` turns green. A pull request's own Sonar check stays green meanwhile, because it only sees the diff.

## Deliverables

1. **`pm-api`: the 27 findings**
   - What: 21 × `java:S2583`, 5 × `java:S2637`, 1 × `javabugs:S2259` in the files of the Expected Surface under `pm-api/`. Decide each site by what is true, not by what silences the rule:
     - a parameter or value the method really accepts as null (a documented `null → false`/empty answer, `PairingCode.isValid`, `ProjectDetailResponse.readObjects`, `HttpLines.readLine` returning null at end of stream) is declared `@Nullable` in the signature, and its Javadoc already says so or is made to;
     - a check on a value the `@NullMarked` contract makes non-null and that no caller can violate is removed;
     - a check that is the validation of a contract for callers outside the module (a public record constructor, a public static factory) stays a check and is written as `Objects.requireNonNull` or the existing exception, so the thrown type does not change;
     - `RoleSummaryResource` (`javabugs:S2259`, no line in the Sonar read): find the access and fix the null path, with a test that drives it.
   - Done when:
     - Every one of the 27 issue keys of the Claim Labels is closed by a code change, none by `@SuppressWarnings`, `NOSONAR`, or an exclusion (the open-finding read at the head, below).
     - Every site whose parameter or return type becomes `@Nullable`, and every check that is removed, has a test that fails when the null case is handled the other way (a test that cannot fail is no test); the existing tests of the touched classes stay green at the head.
   - Persona: plan-marshall:persona-implementer
   - Skills: plan-marshall:ref-code-quality, pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
2. **`pm-operator` and `pm-mock-runtime`: the 7 findings**
   - What: 6 × `java:S2583` (`StatusCommand` ×2, `PlanCommand` ×2, `ProjectWorkLevel`, `StartRenderer`; the Sonar read gives line 0, so locate each by reading the method the rule flags) and 1 × `java:S2637` (`ChatRegistry.java:1352` in `pm-mock-runtime`). Same decision rule as deliverable 1. The picocli option fields that hold their default (`String project = null`-style) are the likely cause of the always-true/false conditions: read the field's declaration and the method before deciding.
   - Done when:
     - Every one of the 7 issue keys of the Claim Labels is closed by a code change, none by `@SuppressWarnings`, `NOSONAR` or an exclusion.
     - The tests of the touched commands stay green at the head, and a test fails when a removed or re-typed check goes the other way.
   - Persona: plan-marshall:persona-implementer
   - Skills: plan-marshall:ref-code-quality, pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing

## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); state `sonar_open_new_issues=N` in the landing message. Plus, specific to this plan, the read at the head also lists whether any of the 34 keys is still open on the branch.
- No behaviour change that a caller sees: a public method keeps its result for every input it had a result for, and keeps the exception type for the inputs it threw on. Where a `@Nullable` is added to a public signature of `pm-api` (the client contract), say so in the pull request body, once per site.
- No `@SuppressWarnings`, no `NOSONAR`, no exclusion in the Sonar properties. A dismissal is made only on the operator's selection (key by key, through `sonar_rest transition`); the lane never dismisses.
- Build and test through Maven only (CLAUDE.md). Beside the lane's build gate, these module builds pass at the head: `./mvnw verify -pl pm-api -am`, `./mvnw verify -pl pm-operator -am`, `./mvnw verify -pl pm-mock-runtime -am`.
- No new dependency or plugin. `@Nullable` is `org.jspecify.annotations.Nullable`, the project's own; `@NullMarked` stays on every package.
- CUI standards (`CLAUDE.md`): a test that takes input data draws it from `Generators` with `@EnableGeneratorController` (the expected value stays literal); no Mockito; JUnit 5 only; no generic `Exception`/`RuntimeException` in production code.
- Fix-forward in small commits (one per module is enough); the pull request is one, because the findings are one defect class. If the pull request would pass 100 files or 20k lines the lane splits it; the estimate is about 30 files.
- Other plans run in `pm-operator` at the emit (see Dependencies and Sequencing): merge `main` before the push and keep both sides of a conflict.

## Claim Labels

- OBSERVED: the gate of `main` is `ERROR` on `new_reliability_rating` (actual 3, threshold 1); security 1, maintainability 1, coverage 90.4, duplication 0.1 and hotspots 100 % reviewed are OK — read with `sonar_rest gate-status` on 2026-12-07.
- OBSERVED: 34 open issues of type BUG on the project, 28 MAJOR and 6 MINOR — read with `sonar_rest search --types BUG` on 2026-12-07. The keys, by file:
  - `java:S2583` (27): `pm-api/.../overview/ProjectDetailResponse.java:117`, `intent/OutlineResource.java:81`, `start/RecipePlanId.java:49`, `control/ChatState.java:75`, `control/RegisterSummary.java:53`, `control/TokenFigure.java:81`, `entry/PairingCode.java:72` and `:85`, `interaction/OperatorItem.java:127`, `interaction/OperatorLink.java:228`, `interaction/OperatorStateResource.java:327` and `:346`, `layout/InstallationLayout.java:266`, `decomposition/CheckSeverity.java:52`, `decomposition/DecompositionState.java:71`, `decomposition/DecompositionValidator.java:39`, `decomposition/InstructAction.java:52`, `source/git/ScreeningOutcome.java:59`, `source/git/SourceLane.java:49`, `report/ReportItem.java:246`, `http/HttpLines.java:66`; `pm-operator/.../StatusCommand.java` (×2, line 0), `PlanCommand.java` (×2, line 0), `overview/ProjectWorkLevel.java` (line 0), `StartRenderer.java` (line 0).
  - `java:S2637` (6): `pm-api/.../resource/RoleDetailResource.java:302`, `start/StartStateResource.java:191`, `host/ProfileDocumentReader.java:382`, `http/HttpLines.java:42`, `runtime/Authenticator.java:81` (a field set to null); `pm-mock-runtime/.../ChatRegistry.java:1352`.
  - `javabugs:S2259` (1): `pm-api/.../resource/RoleSummaryResource.java` (line 0).
  - The issue keys (`Aa…`) are not repeated here; `sonar_rest search --project plan-marshall_pm-mcp-clients --types BUG` lists them with file and line, and that listing is the checklist of both deliverables.
- OBSERVED: the sites read for this spec are what the rule says. `ProjectDetailResponse.readObjects(List<Object> list, …)` tests `list == null` (`:117`) with a `@NullMarked` parameter; `PairingCode.isValid(String raw)` tests `raw == null` and returns false (`:72`), documented as input "with or without the dash and in any case"; `RoleDetailResource.normalize(@Nullable Object value)` has `case null -> null` in a method whose return type is `@NullMarked` (`:302`); `Authenticator.renew()` sets `token = null` (`:81`); `HttpLines.readLine(InputStream)` returns null at end of stream (`:42`). Read at `origin/main` `6ae19160`.
- OBSERVED: the gate was green at `6823b821` and red at `4450c870` (PLAN-73, web-only), `4ef04193` (PLAN-241) and `bea1a3db` (PLAN-72); none of the three touched the flagged Java files — `landings/PLAN-72.md` § Metrics and Anomalies.
- HYPOTHESIS: the cause is a Sonar rule or analyzer update of 2026-12-07 that reads `@NullMarked` (nullness-aware `S2583`/`S2637`) and so counts old code as new on `main`; the 34 issues' creation date is the same day. Confirm or refute by reading the creation date of the issues (`api/issues/search` with `createdAfter`) and the analyzer version of the last green and the first red analysis (`ce-status`, the analysis list) — verify-at-outline. A refutation does not change the deliverables; it changes the landing note (a real regression is then the reason, and its introducing commit is named).
- HYPOTHESIS: the six `pm-operator` always-true/false conditions are picocli option fields initialised to a constant and tested later — confirm or refute at `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java` § the option fields and the methods that test them (verify-at-outline). The Sonar read gives no line for them (line 0).
- HYPOTHESIS: every `@Nullable` the plan adds is already tested for the null input by an existing test; confirm or refute per site by searching the test directory of the module for the null argument (verify-at-outline). Where none exists, the deliverable's second Done-when clause adds it.
- Verify-first clause: before each deliverable, re-read each flagged site at the current HEAD (the lines are the Sonar read's, `main` has moved by the plans that merged since), and re-run `sonar_rest search --types BUG` to learn which of the 34 are still open; an issue that has closed by itself (a re-analysis) is reported and dropped, never fixed again; a new BUG on a file that is not listed is added to the deliverable of its module and reported.

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/ProjectDetailResponse.java`, `pm-api/src/main/java/de/planmarshall/api/intent/OutlineResource.java`, `pm-api/src/main/java/de/planmarshall/api/start/RecipePlanId.java`, `pm-api/src/main/java/de/planmarshall/api/start/StartStateResource.java`, `pm-api/src/main/java/de/planmarshall/api/control/ChatState.java`, `pm-api/src/main/java/de/planmarshall/api/control/RegisterSummary.java`, `pm-api/src/main/java/de/planmarshall/api/control/TokenFigure.java` — present at `6ae19160`, flagged by Sonar
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/entry/PairingCode.java`, `pm-api/src/main/java/de/planmarshall/api/interaction/OperatorItem.java`, `pm-api/src/main/java/de/planmarshall/api/interaction/OperatorLink.java`, `pm-api/src/main/java/de/planmarshall/api/interaction/OperatorStateResource.java`, `pm-api/src/main/java/de/planmarshall/api/layout/InstallationLayout.java`, `pm-api/src/main/java/de/planmarshall/api/host/ProfileDocumentReader.java` — present at `6ae19160`, flagged by Sonar
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decomposition/CheckSeverity.java`, `pm-api/src/main/java/de/planmarshall/api/decomposition/DecompositionState.java`, `pm-api/src/main/java/de/planmarshall/api/decomposition/DecompositionValidator.java`, `pm-api/src/main/java/de/planmarshall/api/decomposition/InstructAction.java`, `pm-api/src/main/java/de/planmarshall/api/source/git/ScreeningOutcome.java`, `pm-api/src/main/java/de/planmarshall/api/source/git/SourceLane.java`, `pm-api/src/main/java/de/planmarshall/api/report/ReportItem.java` — present at `6ae19160`, flagged by Sonar
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/http/HttpLines.java`, `pm-api/src/main/java/de/planmarshall/api/runtime/Authenticator.java`, `pm-api/src/main/java/de/planmarshall/api/resource/RoleDetailResource.java`, `pm-api/src/main/java/de/planmarshall/api/resource/RoleSummaryResource.java` — present at `6ae19160`, flagged by Sonar
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`, `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java` — present at `6ae19160`, flagged by Sonar
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/ChatRegistry.java` — present at `6ae19160`, flagged by Sonar (`:1352`)
- HYPOTHESIS: the tests of the touched classes change or are added beside them in `src/test/java` of the three modules (the same package as the class); not listed one by one, because the set depends on the sites decided at outline — sweep and list them in the progress record (verify-at-outline)

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: PLAN-50 (running; `PlanCommand.java`, one file) and PLAN-48 (landed D1; its D4 is next; `StatusCommand.java`, one file), PLAN-244 (running; possibly `StartRenderer.java`, to be read at emit); each below the five-code-file bar. Whichever merges second merges `main` and keeps both sides.
- Adjacent to: the `pm-operator` option fields of the other commands (`PmConsole.java`, `PmOperator.java`) stay untouched unless a flagged condition lives there; `pm-web-app` is out of scope (no Sonar bug there).

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-245-sonar-null-flow-bugs.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates
and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

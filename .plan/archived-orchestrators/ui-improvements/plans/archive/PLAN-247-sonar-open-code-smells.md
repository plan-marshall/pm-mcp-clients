# PLAN-247: Clear every open Sonar issue of `main` (124 code smells, no bug)

epic: ui-improvements
workstream: WS-05

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-12-08 on the operator's word ("make another sonar fix plan to fix all sonar issues"), after the operator had set the cap of 6 deliverables per spec the same day. It follows PLAN-245 (the 34 null-flow bugs, shipped as #767).
> - The plan belongs to WS-05 only because that workstream owns `pm-operator` and `pm-api`; it is the epic's second cross-module hygiene plan and serves no UI deliverable.
> - Grounded at `origin/main` `abafe0b7` (ledger land #771; the code is that of PR #768, `98181a65`). The counts are the project measures of 2026-12-08; **the list of the 124 keys was NOT readable by the orchestrator** (see Claim Labels), so every per-module count below is a lead: the lane reads the live list first.
> This spec is SELF-SUFFICIENT.

## Objective

The project `plan-marshall_pm-mcp-clients` on `main` reports 124 open issues, all of type code smell (0 bugs, 0 vulnerabilities, 0 hotspots), and a green quality gate. The project rule is zero open findings, and the gate sees only new code, so the debt stays unless a plan clears it. The plan closes every open issue of `main` by a code change, module by module, with no behaviour change that a caller or a test can see, and with the tests that keep each change from being undone. When it lands, `main` reads `violations 0`.

## Deliverables

1. **Read the open set, then `pm-api`**
   - What: first, read the live list of open issues of the project on `main` and write it to the progress record grouped by module, rule and file (the `search` verb of `sonar_rest` also returns resolved issues, so read the unresolved ones: the web API with `resolved=false`, or the open-issue read of the Sonar skill; the total must equal the project measure `violations`, 124 on 2026-12-08, minus whatever a later analysis closed). Then clear every open issue whose file is under `pm-api/`. Fix each site by the rule's meaning, never by silencing it: a repeated string literal (`java:S1192`) becomes a named constant or, where the literal is a wire name, the existing constant of that vocabulary; a lambda that is a method reference (`java:S1612`) becomes the reference; a missing `@Nullable` on a parameter or return (`java:S4449`) is added where the method really accepts or returns null and Javadoc says so, and the check is removed where the `@NullMarked` contract makes it dead; a method above the cognitive-complexity limit (`java:S3776`) is split along its real steps, with the existing tests unchanged.
   - Done when:
     - Every open issue under `pm-api/` of the list read at the start is closed by a code change, none by `@SuppressWarnings`, `NOSONAR`, an exclusion or a dismissal.
     - Every extracted method, constant or re-typed signature stays covered by the existing tests, and each site whose `@Nullable` or removed check changes what a caller can pass has a test that fails when the null case is handled the other way.
   - Persona: plan-marshall:persona-implementer
   - Skills: plan-marshall:ref-code-quality, pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
2. **`pm-mock-runtime`**
   - What: every open issue whose file is under `pm-mock-runtime/`, by the same rule of meaning as deliverable 1. The engine class `MockRuntimeEngine` is large; a split for complexity moves code inside the package and keeps every scenario answer byte-identical.
   - Done when:
     - Every open issue under `pm-mock-runtime/` of the list read in deliverable 1 is closed by a code change (same exclusions as deliverable 1).
     - The scenario tests of the module stay green at the head and no scenario file changes.
   - Persona: plan-marshall:persona-implementer
   - Skills: plan-marshall:ref-code-quality, pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
3. **`pm-operator`, and the wide suppressions of PLAN-245**
   - What: every open issue whose file is under `pm-operator/`, by the same rule of meaning. Besides: PLAN-245 closed six line-less `java:S2583` keys with four class-level `@SuppressWarnings("java:S2583")` on `StatusCommand`, `PlanCommand`, `ProjectWorkLevel` and `StartRenderer` (the operator's word in that lane's session), wider than the six keys. Read each class again: where the condition can now be found and fixed, replace the class-level suppression by the code change; where it cannot, narrow it to the smallest scope that carries the key and name that key in its Javadoc.
   - Done when:
     - Every open issue under `pm-operator/` of the list read in deliverable 1 is closed by a code change (same exclusions as deliverable 1, except the narrowed S2583 suppressions this deliverable names).
     - No class-level `@SuppressWarnings("java:S2583")` is left on those four classes, or the landing message says per class why the narrow one stays.
     - The picocli command tests stay green at the head, and a test fails when a removed or re-typed check goes the other way.
   - Persona: plan-marshall:persona-implementer
   - Skills: plan-marshall:ref-code-quality, pm-dev-java:java-core, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
4. **`pm-web-app` (TypeScript and Svelte)**
   - What: every open issue whose file is under `pm-web-app/` (the rules seen so far are `typescript:S3358`, nested ternaries, and `typescript:S3776`, cognitive complexity). A nested ternary becomes an `if` chain or a lookup; a long function is split along its real steps. No change of what the page renders or of a test's expectation.
   - Done when:
     - Every open issue under `pm-web-app/` of the list read in deliverable 1 is closed by a code change (same exclusions as deliverable 1).
     - `npm run quality` and the unit tests of the module pass at the head; a browser check is NOT a clause here because no rendered output is meant to change (a diff that changes rendered output is out of scope and reported).
   - Persona: plan-marshall:persona-implementer
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, plan-marshall:ref-code-quality

## Standing Constraints

- ZERO Sonar findings (the operator, 2026-11-05): the pull request merges with 0 open new-code issues (SonarCloud project `plan-marshall_pm-mcp-clients`), read at the pull request head after the push (`unknown` for a failed read, never `0`); state `sonar_open_new_issues=N` in the landing message. A pull request's Sonar check sees only new code, so the closure of the 124 is NOT provable at the head: the lane states the keys and rules it closed, and the orchestrator reads `violations` of `main` after the merge and the analysis.
- No behaviour change that a caller or a test can see: a public method keeps its result for every input it had a result for and keeps the exception type for the inputs it threw on. A `@Nullable` added to a public signature of `pm-api` (the client contract) is named in the pull request body, once per site.
- No `@SuppressWarnings`, no `NOSONAR`, no exclusion in the Sonar properties, except the narrowed S2583 suppressions named in deliverable 3. A dismissal is made only on the operator's selection (key by key, through `sonar_rest transition`); the lane never dismisses.
- A refactor for complexity or duplication changes no test expectation. A test that has to change its expectation is a sign of a behaviour change: stop and report it.
- Build and test through Maven only (CLAUDE.md), no new dependency or plugin. Beside the lane's build gate, these module builds pass at the head: `./mvnw verify -pl pm-api -am`, `./mvnw verify -pl pm-mock-runtime -am`, `./mvnw verify -pl pm-operator -am`, and for `pm-web-app` its `npm run quality` and unit tests.
- Web (deliverable 4): load `svelte-core-bestpractices` and `modern-web-guidance` for every `.svelte` or Svelte-module file the plan changes.
- CUI standards (`CLAUDE.md`): a test that takes input data draws it from `Generators` with `@EnableGeneratorController` (the expected value stays literal); no Mockito; JUnit 5 only; no generic `Exception`/`RuntimeException` in production code.
- No bot review (the operator, 2026-12-08: "use skip-bot-review as pr label"): the pull request carries the label `skip-bot-review`, set when it is created, so CodeRabbit and Sourcery do not review it. The merge rule "at least one CodeRabbit review of some head" is waived for this plan on that word; the gates that stay are the build, the Sonar read at the head (0 open new-code issues) and the lane's own self-review (`persona-code-reviewer`, handled before the merge). State in the landing message that the label was set and no bot reviewed.
- Size: the work is estimated at about 70 to 110 files. Because no bot reviews it, the 100-file and 20k-line limit of the bot does not bind; keep it one pull request unless the lane judges one unreviewable, and then ship by module (deliverable order) and report the remainder as `## Left for a second plan` in the landing message with the open keys by module. Do not stage that second plan; report it.
- Parallel run (the operator, 2026-12-08: "we run it in parallel to the other"): the plan starts beside the four plans already running, in the same modules. Merge `main` before the push and again before the merge, and keep both sides of a conflict. A rename or extraction that moves a flagged method out of a file another running plan edits is reported, not forced; prefer the smaller change in a file a running plan is known to edit (read the running plans' specs under `.plan/orchestrator/ui-improvements/plans/`: PLAN-209, 215, 246, 48).

## Claim Labels

- OBSERVED: the project measures on `main`, read with the Sonar MCP `get_component_measures` on 2026-12-08: `violations` 124, `code_smells` 124, `bugs` 0, `vulnerabilities` 0, `security_hotspots` 0, `software_quality_maintainability_issues` 123, `software_quality_reliability_issues` 0. `sonar_rest gate-status` reads `OK` on all six conditions the same day (reliability 1, security 1, maintainability 1, coverage 89.6, duplication 0.1, hotspots 100).
- OBSERVED: the `search` verb of `sonar_rest` passes no `resolved` filter (`sonar_rest.py` `cmd_search`: `projects` and `ps=500` only) and so lists resolved issues too. Read on 2026-12-08 it returned 500 issues (the page cap), 29 of them BUG, while the measures say 0 bugs. Its list is therefore NOT the open set; it also still carried the 34 old BUG keys of PLAN-245 after the analyses, which is why those never read as closed. The Sonar MCP `search_sonar_issues_in_projects` returned "No issues were found" for the project the same day, so it is no source either. The orchestrator could not load the credentials of the REST client outside its own verb, so the unresolved list was not read.
- HYPOTHESIS (a lead from that unfiltered list, an upper bound that includes resolved issues): by rule `java:S1192` (duplicated literal) 132, `java:S4449` (missing `@Nullable`) 127, `java:S1612` (lambda to method reference) 38, `java:S2589` 34, `java:S3776` (cognitive complexity) 26, `java:S2583` 24 (the six suppressed keys of PLAN-245 among them), `java:S1130` 18, `java:S3358` 11 (nested ternary), `java:S5778` 10, `java:S3415` 10, `java:S6213` 7, then a tail of one to five each; by module `pm-api` 188, `pm-mock-runtime` 163, `pm-operator` 140, `pm-web-app` 9; 394 of the 500 at line 0 (the line-less kind, to be located by reading the file); 77 in test code. The true split of the 124 is unknown. Verify-first: the first step of deliverable 1 replaces this paragraph with the real list.
- HYPOTHESIS: 124 issues fit the cap of 6 deliverables and one pull request under 100 files (178 distinct files stand in the unfiltered list, which overstates it). Confirm at the first step; the size constraint above carries the stop-rule if not.
- OBSERVED: PLAN-245 landed four class-level `@SuppressWarnings("java:S2583")` on `StatusCommand`, `PlanCommand`, `ProjectWorkLevel` and `StartRenderer`, each Javadoc naming its keys (`landings/PLAN-245.md` D2). Their removal waited for a Sonar location; deliverable 3 takes it.
- Verify-first clause: before each deliverable, re-read each flagged site at the current HEAD (`main` moves by the plans that merge meanwhile) and re-read the unresolved list; an issue that closed by itself (a re-analysis, a deleted file) is reported and dropped, never fixed again; a new open issue in a file not listed is added to the deliverable of its module and reported.

## Expected Surface

- HYPOTHESIS: the main sources and tests of the files that carry an open issue, under `pm-api/src/`, `pm-mock-runtime/src/` and `pm-operator/src/` (Java) and `pm-web-app/src/` (TypeScript and Svelte); the set is the list of deliverable 1, not known to the orchestrator at staging (verify-at-outline). The four classes of deliverable 3 are named: `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`, `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`, `pm-operator/src/main/java/de/planmarshall/operator/StartRenderer.java`, `pm-operator/src/main/java/de/planmarshall/operator/overview/ProjectWorkLevel.java`.
- OBSERVED: no design document and no catalogue text changes; a change in either is a sign of a behaviour change and is reported.

## Dependencies and Sequencing

- Depends on: none
- Overlaps with: every running plan that edits the same modules (PLAN-209 and 215 in `pm-web-app`; PLAN-246 and PLAN-48 in `pm-operator`). The surface is unknown until the list is read, so the disjointness gate cannot decide; the operator ordered the parallel run on 2026-12-08, as a fifth plan beside the four running (above N=4), and the merge-conflict risk is the operator's accepted cost. The first plan to merge wins; this one merges `main` and keeps both sides.
- Adjacent to: the Java plans that follow (PLAN-140 and others): a refactor of the same file before they start saves their merge conflicts.

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-247-sonar-open-code-smells.md
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests. It creates
and edits NO file under `.plan/orchestrator/` other than its own
`inbox/{sender}-{seq}` message — the orchestrator owns every other ledger write — and reports
its outcome through its PR and its inbox message. The inbox exception's qualifiers and the
sole sanctioned write mechanism are stated in
`persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

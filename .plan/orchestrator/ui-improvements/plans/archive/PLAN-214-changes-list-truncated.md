# PLAN-214: The Change List Says When It Was Cut

epic: ui-improvements
workstream: WS-01

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's decision of the handle-open run ("1"), recorded in epic.md at the Open Defect "PLAN-164 landed (2026-11-18, #477 `744755b5`)" (`→ DECIDED 2026-11-29`: "a small runbook contract plan `changes-list-truncated` (`pm-api` record, mock, the `PlanChanges` notice, a design line) … its grounding re-reads the engine passage first"). Its source is `landings/PLAN-164.md` L3-12 and the stack-wide contract gap (`:67`, `:111`). Grounded at `pm-mcp-clients` `origin/main` `0dad9a66`, `pm-mcp-core` `origin/main` `3315b8a7` and `plan-marshall-documentation` `origin/main` `3ab308b`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at those commits.

> **Cleanup 2026-12-03 at `52683fc1`** (full corpus cleanup: a read-only review of this spec against `origin/main`; binds over the body and the earlier sections where they differ; line anchors in the body are stale unless this note gives a new one: re-ground them at emit).
>
> - Verdict KEEP; all four deliverables open, no dependency; ready (the free-slot gate was the only wait). Overlaps with the running PLAN-212 (`MockRuntimeEngine.java`: 212 edits the control routes `:6302-6511`, this plan the changes sites `:1588,:1780,:9021-9175`) and PLAN-213 (`client.ts`: 213 `:118,:1200,:3946`, this plan `:544`) are different hunks: merge main, do not wait.
> - Re-ground the anchors: `MockRuntimeEngine` `:9021/:9080/:9175`, `client.ts` `PlanChangesAnswer :544`, `ChangesLevel` `TRUNCATED_ROW_ID :51`, rows `:501,:518`; `ScenarioLoader.validateOnePlansChanges :714-745`. Delete the PLAN-179, 203 and 205 overlap lines (all merged).
> - State in D1 that the wire name `files_omitted` is the CLIENT'S choice: the engine (`timeouts/02-runtime-leases-operator-web.adoc:385,389`) says "either answer carries `truncated` with the count left out" and names no member; no engine implementation exists. `briefs/engine-contract-questions.md:62` still lists it. Open for the operator: is the client-chosen name acceptable until the engine names one? Does the terminal half (`ChangesLevel`) get its own plan (it is reported open today)?

> **Operator decision 2026-12-03** (handle-open, the operator: "do it all as proposed"; binds over the body and the cleanup note above): the client-chosen name `files_omitted` is accepted (pre-1.0, no shim); a different engine name is a rename then.

> **Landing note 2026-12-03 (PLAN-213 landed, #699 `1be53b58`; `landings/PLAN-213.md`):** an absent `blocks` reads as unknown in both clients (`NeedsOperatorItem`/`DecisionEnvelope.blocksOf`, `blockWordText`, `AnswerCommand`, `NeedsCommand`); PLAN-213 is no longer running, so its overlap and "run after 213" lines are closed (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`, `AnswerCommand`, `QuestionsCommand`, `ConsoleNotice` are on `main`): re-read the anchors at emit. Its deliverable 5 (the mock's `ChatRegistry.blocksOf`) was NOT taken and `ChatRegistry.java` is untouched.

> **Emit note 2026-12-04** (the operator: "analyze, land and emit"; gates at emit: surface declarative, 0 files shared with the running PLAN-204, at most the one `MockRuntimeEngine.java` file shared with the two other plans emitted in this round, spec-skills `emit_allowed`, 0 done-when findings, no blocking verdict row): grounded at `0dad9a66`; PLAN-212 (#696) shifted `MockRuntimeEngine.java` after `:2824` by +8 to +40 lines (the changes sites `:1588`, `:1780`, `:9021-9175` move; 212 edited only the control routes), PLAN-213 (#699) edited `client.ts` (`:119`, `:1202`) and PLAN-211 (#708) `PlanChanges.svelte` (`@media` 767 and transitions): their overlaps are closed, merge main and re-read. Shares `MockRuntimeEngine.java` with PLAN-233 and PLAN-235 (one file, no prompt).

## Objective

**The engine states the bound** (re-read first, as the decision asks):
- pm-mcp-core's Timeouts & Budgets specification, § Plan Changes Bounds, sets `1000` files per list answer (`plan_changes_files`). "A longer list [answers] its files in path order up to the bound; either answer carries `truncated` with the count left out (lines of the file, files of the list)" (`doc/specification/timeouts/02-runtime-leases-operator-web.adoc:384-390`).
- The Runtime Model says the same for the list route: "A list over its compiled bound … answers the files up to it and `truncated` with the count of files left out" (`plan-marshall-documentation` `runtime-model/01-processes-and-transport.adoc:361`).

**The clients carry only the file half:**
- `pm-api` has the per-file `PlanChangeFile.truncated`/`lines_omitted` (`PlanChangeFile.java:40-52`) and nothing on the list (`PlanChanges.java:33`, `PlanChangesCaptured.java:31-35`).
- `PlanChanges`' Javadoc even claims that the list's totals and the plan's size "can only ever be the same measurement" (`:28-30`), which is false for a cut list.
- The mock derives the plan's served size from the listed files in ten places (`MockRuntimeEngine.java:1588,1780,8975,9034,9129`; `ScenarioLoader.java:395,434,495,734,1144`).
- The web type (`client.ts:543-545`), the view (`PlanChanges.svelte:366-400`) and the design (`shared/plan-view.adoc:190`) know no cut list.

A plan over 1000 files therefore shows as a complete list. The result: the list says when it was cut and by how many files, in `pm-api`, the mock and the web app. The head keeps the plan's own size, and one design line states it.

The engine names no wire member for the count. `pm-api` spells the file's count `lines_omitted`; this plan spells the list's count `files_omitted` beside it and reports the name for the engine.

## Deliverables

1. **`pm-api`: the list carries `truncated` and the files left out**
 - What:
 - `PlanChanges` and `PlanChangesCaptured` gain `truncated` and `filesOmitted` (wire `truncated`, `files_omitted`), with the coherence of `PlanChangeFile` (`:54-70`): a cut list names a count above `0`, and a list cut by nothing names no count.
 - The codec writes `files_omitted` only when cut, as the file does (`:84-86`).
 - An absent `truncated` on the list reads as a whole list: the Runtime Model names the member only for a cut list (`:361`).
 - The Javadocs of `PlanChanges` (`:23-31`), `totals()`/`totalsOf` (`:44-70`) and `PlanChangesCaptured.totals()` (`:50-55`) state that a cut list's totals cover the listed files only, and that the plan's size is the process `change`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `PlanChangesContractTest` (nested `TheList` and `CoherenceOnDecode`; the class gains `@EnableGeneratorController`, the count comes from `Generators`, wire names stay literal):
   - a cut list round-trips with `truncated: true` and `files_omitted`;
   - a whole list writes `truncated: false` and no count;
   - an absent `truncated` reads as whole;
   - a cut list without a count, a count without `truncated`, and a negative count are refused.
   - Each fails on a revert (evidence order: `test-first`).
2. **The mock serves a cut list, and keeps the plan's size whole**
 - What:
 - A captured `plan_changes` fixture entry may carry `truncated: true` and `files_omitted` (the wire members of D1), served as written. The mock computes no diff (`MockRuntimeEngine.java:1751-1756`), so the fixture lists fewer than 1000 rows. This mock simplification is stated in the scenario's notes or the README's plan-changes line.
 - For a cut capture, the ten size sites stop deriving the plan's size from the listed files and use the plan's declared size: one helper per class, not ten edits. The sites are `MockRuntimeEngine.java:1588,1780,8975,9034,9129` and `ScenarioLoader.java:395,434,495,734,1144`.
 - `ScenarioLoader.validateOnePlansChanges` (`:714-745`) requires, for a cut list:
   - listed files plus `files_omitted` equal the declared `files`;
   - no listed figure exceeds the declared one.
 - It refuses a cut list with more than 1000 rows.
 - One plan of `running-work.json` (or one state of it; name which in the PR) serves a cut list.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `PlanChangesScenarioTest` (beside `totalsAgreeWithThePlan`, `:263`):
   - the cut plan's list answers `truncated: true` with its `files_omitted`;
   - the plan's process `change.files` equals the listed files plus `files_omitted`.
   - It fails with the size helper reverted to `captured.totals()` (evidence order: `test-first`).
 - A loader test (`PlanChangesScenarioTest` or the loader's own): a cut fixture whose listed plus omitted files differ from the declared size is refused, naming the plan. It fails on a revert (evidence order: `test-first`).
3. **The web app says the list was cut**
 - What:
 - The `captured` arm of `PlanChangesAnswer` (`client.ts:543-545`) gains `truncated?: boolean` and `files_omitted?: number`.
 - `PlanChanges.svelte` ends the list (`:366-400`) with a muted notice, `plan.changes.list_truncated` with the count, beside the file's `plan.changes.truncated` (`:437-441`). It uses the same muted style and a `data-testid` of its own.
 - The head (`:361-363`) keeps the plan's size (`change`), never the listed totals.
 - New keys in `plan_view.en.properties` and `plan_view.de.properties` beside `plan.changes.truncated` (`:63`), ICU plural:
   - en: `{files, plural, one {# more file not shown} other {# more files not shown}}`;
   - de: `{files, plural, one {# weitere Datei nicht gezeigt} other {# weitere Dateien nicht gezeigt}}`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing
 - Done when:
 - `PlanChanges.test.ts` (beside `:175-195`):
   - a cut list shows the notice with its count, in en and de;
   - a whole list shows none;
   - the head shows the plan's size, not the listed sum.
   - It fails on a revert (evidence order: `test-first`).
 - The catalogue parity checks stay green with the new key in both packs (evidence order: `none`).
 - Browser check (Playwright MCP) on the mock's cut plan:
   - the notice stands below the last row, and the head shows the plan's full size;
   - a whole plan shows no notice.
   - `de` and `en`, dark and light, 1440 × 900 and 390 × 844 (evidence order: `mutation-after`).
4. **The design line, and what is left for the engine and the terminal**
 - What:
 - `doc/design/shared/plan-view.adoc` § The Changes, list bullet (`:190`), gains:
   - a list the runtime cut ends with `plan.changes.list_truncated` and the count of files left out;
   - the head keeps the size line's figures, which are the plan's whole size.
   - The cross-reference points to the Runtime Model passage (`:361`).
   - The terminal does not show it yet (`ChangesLevel.java:412-413` marks only a cut file). Until it does, the line names the web app, and the PR and the landing message report the terminal half as open.
 - The PR body and the landing message name for the engine brief:
   - the wire name `files_omitted`, chosen by the client to mirror `lines_omitted`;
   - that the engine text "carries `truncated` with the count" does not say whether `truncated` is a boolean beside a count or the count itself.
 - Persona: plan-marshall:persona-documenter
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Done when:
 - The line passes `pm-documents:ref-asciidoc` `validate` and `verify-links`. Under the runbook lane, `pm-documents:ref-documentation` `docs review` runs clean in place of `trace.py` (evidence order: `none`).
 - The PR body names both engine points and the terminal half (evidence order: `none`).

## Standing Constraints

- **Verify first.** Before D1, re-read pm-mcp-core `doc/specification/timeouts/02-runtime-leases-operator-web.adoc` § Plan Changes Bounds and the Runtime Model § The Plan's Changes at their then-current `origin/main`. If either no longer states a list-level `truncated` with a count, stop and report to the operator before any change.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-api,pm-mock-runtime,pm-web-app verify -am`;
- `PM_MOCK_WEB_PORT=22140 PM_WEB_PORT=22141 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- `./mvnw -pl pm-api,pm-mock-runtime verify -Pcoverage -am` (minimum 80 %);
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22140`, app port `22141` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **Browser check** of the rendered output with the Playwright MCP server of `opencode.json`, following `AGENTS.md` § Browser checks:
1. Start the mock (`./pm-mock-runtime/start.sh --scenario <scenario> --web-port 22140`), then the app (`PM_MOCK_WEB_PORT=22140 ./pm-web-app/start.sh -p 22141`).
2. Pair afresh each session (`POST http://127.0.0.1:22140/mock/pairing`, then `<app>/pair#code=<CODE>`).
3. Take snapshots before and after, plus one screenshot per target, named `{plan}-{target}-{before|after}`, under `.plan/temp/playwright-mcp/`.
4. Stop the app and the mock afterwards.

Without the MCP server, the browser Done-when is NOT met: a blocker, never replaced by a unit test.
- **No new dependency or plugin.** Code standards of `CLAUDE.md` (Java 25, no generic `Exception`, JUnit 5 only, no Mockito, input from `Generators` with `@EnableGeneratorController`, wire names and catalogue text literal). Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
- The list-level cut only.
- The terminal half (`ChangesLevel`, `PlanCommand --changes`) is reported, not built.
- The other PLAN-164 minors went to PLAN-205's D0 and are not touched here.
- Stay out of the focus-ring rule of `PlanChanges.svelte:523-526`, which PLAN-205 owns.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: the engine bounds a list answer at `1000` files, and a cut list "carries `truncated` with the count left out" — read at pm-mcp-core `doc/specification/timeouts/02-runtime-leases-operator-web.adoc:384-390` (anchor `plan-changes-bounds`), `origin/main` `3315b8a7`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-mcp-core origin/main (now 3fbf2389) 02-runtime-leases-operator-web.adoc:385 gives 1000 files per list (plan_changes_files); :389 says either answer carries truncated with the count left out. Anchor at :384-390 holds.
- OBSERVED: the Runtime Model states the same for `GET /api/v1/plans/{plan_id}/changes` — read at `plan-marshall-documentation` `doc/specification/runtime-model/01-processes-and-transport.adoc:361` (the file half at `:362`), `origin/main` `3ab308b`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: plan-marshall-documentation origin/main (now 6661b0d) 01-processes-and-transport.adoc:361 states the list cut and truncated with the count of files left out; :362 is the file half. Lines exact.
- OBSERVED: the engine names no wire member for the count — `git grep -E 'lines_omitted|files_omitted|plan_changes_files'` over pm-mcp-core `origin/main` finds only the bound line `:385`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git grep for lines_omitted|files_omitted|plan_changes_files over pm-mcp-core origin/main finds only 02-runtime-leases-operator-web.adoc:385. No list-count wire member is named.
- OBSERVED: `pm-api` carries the per-file cut only — read at `pm-api/src/main/java/de/planmarshall/api/changes/PlanChangeFile.java:40-52`; the list has no member — `PlanChanges.java:33`, `PlanChangesCaptured.java:31-35`; the Javadoc claims list and size "can only ever be the same measurement" — `PlanChanges.java:28-30`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: PlanChangeFile.java:40-52 carries truncated and linesOmitted per file. PlanChanges.java:33 is (head, baseRef, files) with no cut member; PlanChangesCaptured.java:31-35 the same; PlanChanges.java:28-30 Javadoc says list and size are the same measurement.
- OBSERVED: the mock derives the plan's served size from the listed files — read at `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java:1584-1590` (`applyServedChange`), `:1780`, `:8975`, `:9034`, `:9129`; `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioLoader.java:395,434,495,734,1144`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Ten size sites exist. Engine lines have drifted to MockRuntimeEngine.java:1588 (applyServedChange at :1584), :1780, :9021, :9080, :9175. ScenarioLoader.java:395,434,495,734,1144 are exact. All derive size from captured.totals() of the listed files.
- OBSERVED: the web type and view know no cut list — read at `pm-web-app/src/lib/api/client.ts:543-545`, `pm-web-app/src/lib/components/PlanChanges.svelte:366-400`; the per-file notice at `:437-441`; the head uses the plan's `change` — `:361-363`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:543-545 PlanChangesAnswer captured has no cut member. PlanChanges.svelte:366-400 list, no notice; per-file truncated notice at :437-441; head uses changeText(change) at :361-363.
- OBSERVED: the per-file key exists in en and de — read at `pm-api/src/main/resources/messages/plan_view.en.properties:63`, `plan_view.de.properties:63`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: plan_view.en.properties:63 and plan_view.de.properties:63 both define plan.changes.truncated (lines).
- OBSERVED: the design's list bullet names no cut — read at `doc/design/shared/plan-view.adoc:190-191`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: doc/design/shared/plan-view.adoc:190 (list bullet) names no cut; :191 (file bullet) is the one that shows plan.changes.truncated.
- OBSERVED: the terminal marks only a cut file — read at `pm-operator/src/main/java/de/planmarshall/operator/planview/ChangesLevel.java:49,412-413`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ChangesLevel.java:49 defines TRUNCATED_ROW_ID; :412-413 add the truncated row only when file.truncated() is true. No list cut marker.
- HYPOTHESIS: a cut list needs no 1000-row fixture, because the mock serves its fixture as written — confirm the loader and size rules of D2 hold without one; if the operator wants the bound enforced exactly, D2 generates the rows instead, and the PR says so
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Hypothesis about D2 loader and size rules. ScenarioLoader.java:434 and :1144 require captured.totals() to equal the announced size, so the answer depends on how D2 relaxes that check; it needs a design decision and a run.
- HYPOTHESIS: one helper per class covers all ten size sites — confirm at D2's start by reading each; a site that needs the listed sum (the announcement check) keeps it, stated in the PR
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: Procedural: confirm at D2 start by reading each site. The ten sites do exist (see claim 4), but one helper per class is a D2 design call.

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/changes/PlanChanges.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/changes/PlanChangesCaptured.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/changes/PlanChangesContractTest.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.en.properties` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/resources/messages/plan_view.de.properties` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/main/java/de/planmarshall/mock/scenario/ScenarioLoader.java` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/running-work.json` — present at `0dad9a66`
- OBSERVED: `pm-mock-runtime/src/test/java/de/planmarshall/mock/PlanChangesScenarioTest.java` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/api/client.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/PlanChanges.svelte` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/components/PlanChanges.test.ts` — present at `0dad9a66`
- OBSERVED: `doc/design/shared/plan-view.adoc` — present at `0dad9a66`
- HYPOTHESIS: `pm-mock-runtime/README.adoc` — the mock-simplification line, if the scenario's own notes do not carry it

## Dependencies and Sequencing

- **Depends on:** nothing that must land first.
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-179 (running, #644): 3, `MockRuntimeEngine.java`, `running-work.json` and `client.ts`.
- PLAN-140 (staged): 3, `MockRuntimeEngine.java`, `ScenarioLoader.java` and `running-work.json`.
- PLAN-204 (staged): 3, `MockRuntimeEngine.java`, `running-work.json` and `client.ts`.
- PLAN-205 (staged): 2, `PlanChanges.svelte` and `PlanChanges.test.ts` (its focus-ring rule and its D0(c) spinner test).
- PLAN-203 (staged): 2, `MockRuntimeEngine.java` and `client.ts`.
- PLAN-206 (staged): 1, `MockRuntimeEngine.java`.
- PLAN-212 (staged with this one): 1, `MockRuntimeEngine.java`, in another region.
- PLAN-213 (staged with this one): 1, `client.ts`.
- **Adjacent to:** `briefs/engine-contract-questions.md` § "Related, decided in the clients" (the list-level `truncated`). D4's two engine points are added there by the orchestrator after the landing.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **Re-read against `788039b6`:** #644 changed `MockRuntimeEngine.java`, `running-work.json` and `client.ts`.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-214-changes-list-truncated.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

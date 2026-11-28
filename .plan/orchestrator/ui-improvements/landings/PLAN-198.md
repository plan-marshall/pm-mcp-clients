# PLAN-198 landing record

epic: ui-improvements

**Plan:** `rb-198-tests-read-no-documentation`, on the runbook lane.
- Harness `opencode`, model `deepseek-v4.1-flash/high`.
- `plugin_version=unknown` (not the antigravity placeholder); executor 0.1.2183.

**PR:** #611, squash `aefa4b87` (25 files, +515/−2779) on `33317afd`, which already holds #609. Merged 2026-11-28T17:24:56Z.
- Head `e8d5d3b7`; the squash tree equals the head tree.
- 11 commits: D1 to D4 (`db8fdc41`, `e8608590`, `ca3e205f`, `bb9b4630`), four review fixes, two merges of main, and fix `b9bde857`.

**Analysed:** 2026-11-28, by a sub-agent in three layers, by reading only (no build). The orchestrator re-checked the pre-commit claim: job journal `18383e9c…` executes `./mvnw … verify` (5554 tests), and no licence, OpenRewrite or import-order plugin ran.

Message `rb-198-tests-read-no-documentation-001` (2026-11-28T17:26:54Z): `sonar_open_new_issues=0`.

**Sonar.**
- PR 611: gate OK, coverage on new code 100 %, no issues.
- Default branch, read 2026-11-28 after the `main` task `AaIjQEB-rEcOj1c1ythX` (17:42:23Z, after this merge and #612): gate OK, coverage on new code 90.0 %, `count_status: confirmed`, **3 open**. They are the three PLAN-181 keys.

**CodeRabbit:** one finished review, on `a587b60f` (12:10Z, 3 actionable findings, all 3 threads resolved). A further comment followed on `b9bde857`. Sourcery refused on its quota.

**CI at `e8d5d3b7`:** green. Main CI at `36764765`, after #612: green.

## The operator's rule at HEAD

**"Tests never read documentation" is true at `36764765`.**
- About 170 grep hits for `.adoc`, `doc/design` and `SpecificationTables` in test files are all comments, `@DisplayName` strings or fixture values.
- No test opens a file that CI's docs-only filter ignores.
- `SpecificationTables` is deleted.
- #612 adds no document reader.

**PLAN-199's table:** the `plan.signal.*` table is gone. `plan-view.adoc:270-282` links the packs, and `signalKeysReflectClosedSetOfFive` is kept (`PlanViewCatalogueTest.java:206`).

## Layer 1: specified (the Amendment of 2026-11-27 binds)

| Done-when | Verdict |
|---|---|
| D1.1 ADR 002 exists and is listed; it names the 8 readers and 3 decisions; validators 0/0 | partly, under the operator's ruling that accepts the 20 pre-existing `missing_header` errors. The ADR is at `002-…adoc`, listed at `README.adoc:27-30`, and ADR 001 points to it (`:196-198`) |
| D2.1 ICU argument parity over every area; fails on `{head}` dropped from German | met (`MessageCatalogueTest.java:79-207`, 24 areas; reds `f8ac5b4c…`, `607a59ef…`). One whole-key exemption (L3-2) |
| D2.2 intent en/de key sets equal and non-empty | met (`IntentCatalogueTest.java:29-63`; red `53d53a5b…`) |
| D2.3 the 7 `plan.changes.*` texts as literals | met (`PlanViewCatalogueTest.java:57-84`; red `68991ef2…`) |
| D2.4 `SpecificationTables` deleted; the grep opens no file | met |
| D3.1 the 24 registered verbs as a literal | met (`PmOperatorTest.java:198-214`; red `25d00439…`) |
| D3.2 the icon maps resolve through their resolvers | met (`workflowIcons.test.ts:42-57`; red `maven-2026-11-27-235446.log`) |
| D3.3 the literal vocabulary has source, test and fixture | met (`vocabulary.test.ts:18-65,177`; red `maven-2026-11-27-235735.log`) |
| D3.4 the operator/web grep opens no file | met |
| D4.1 no restated key rows; each text section links its packs; unbuilt keys go to "Texts to add" | met. Every key of the 7 old tables is in the packs except `overview.needs.integrity_hold`, which is in "Texts to add" (`plan-overview.adoc:183-194`) |
| D4.2 validators 0/0; the new links resolve | partly (operator ruling); the links resolve |
| D4.3 the landing lists the "Texts to add" keys | met |

**True count:** 4 of 4 deliverables. 11 of 13 Done-whens met; 2 partly, both validator clauses under the operator's ruling. All 7 named mutation reds exist and fail in the named test.

## Layer 2: implemented

- 24 of 26 surface files were touched. Untouched: `PmOperator.java` (an optional Javadoc fix) and `01-commands.adoc` (unchanged by design).
- One file is outside the surface: `OperatorVerbs.java` (Javadoc), explained.
- No catalogue file changed: the `reports.de.properties` edit was reverted in `b9bde857`.

**Stale or false claims:**
1. **"`quality-gate` (`verify -Ppre-commit`) 769 s" is false.** All six `quality-gate` jobs ran plain `verify`, so pre-commit never ran on any head. The cause looks systemic (L3-1).
2. The squash message on `main` still describes things that are not in the tree: a German text fix, a `reports.adoc` correction, the gate head `301dae8a`, and the operator's choice "Fix the German text". The real outcome is only in PR comment `issuecomment-7241895829`.
3. `-Pe2e` never ran, although `pm-web-app` changed. The risk is low: only tests, `export` keywords and a comment changed.

## Layer 3: correct (reported to the operator; no fix plan staged)

| # | Severity | Finding | Where |
|---|---|---|---|
| L3-1 | **major (systemic)** | The build server's `quality-gate` canonical runs `./mvnw verify`, not `verify -Ppre-commit`. `.plan/marshal.json:62` `default:verify:quality-gate` is `{}`. Every lane that relies on the canonical has a false "pre-commit passed" claim. PLAN-138 (#612) ran `verify -Ppre-commit -pl pm-api,pm-mock-runtime,pm-operator` explicitly (job `23cf1681…`), so it is not affected. Licence-header, OpenRewrite or import-order drift can sit on `main` unseen until the next real pre-commit run rewrites it. This plan's 12 code files never went through pre-commit | journal `18383e9c…`; `.plan/marshal.json:62` |
| L3-2 | minor | The ICU parity exemption covers the whole key `report.subject.epic_launchable`, so dropping `{plans}` or `{epic}` from its German text goes unseen. Only the argument `count` should be exempt | `MessageCatalogueTest.java:79-80,91-93` |
| L3-3 | minor | The stale squash message on `main` (see Layer 2) | `git log -1 aefa4b87` |
| L3-4 | minor | ADR 002 § Source contradicts itself: it "follows" core ADR 015, "which this decision does not adopt". It also claims ADR 001 names that pair, but ADR 001 names core 007, 016 and 027 | `002-…adoc:100-103`; `001-…adoc:190-194` |
| L3-5 | minor | The area list says `overview` covers the epic view's texts, but those live in the `epic_view` pack (`epic.*`). `epic-view.adoc:85` says the same | `texts-and-languages.adoc`; `epic_view.en.properties` |
| L3-6 | minor | "Two values above are fragments" now refers to nothing, because the table it referred to was removed | `15-overview.adoc:606` |
| L3-7 | minor | The `PmOperator` Javadoc still says the subcommands are "the verbs of the design's command tree … and nothing else"; nothing enforces that now | `PmOperator.java:36-38` |
| L3-8 | info (accepted by ADR 002) | Coverage lost by design: a key deleted from both packs of `control`, `overview`, `decisions` or `intent` fails no catalogue test. The `PENDING_RENAME` warning is gone. The design tables in `workflow-visual-language` and `components#vocabulary` can drift without a red | ADR 002 `:63-67,91-92` |
| L3-9 | minor | Nothing guards the rule: a future test reading `.adoc`, `.md` or `doc/**` silently reopens the latent red of docs-only builds. A `BuildGuardsIT` or enforcer check would hold it | `build_paths_filter_spec.py:40-53` |
| L3-10 | info | The rule in `texts-and-languages.adoc:112` reads as general, while 33 other documents keep their tables by the operator's scope | `texts-and-languages.adoc:112` |

## Residue

**Shared code files:**
- PLAN-136 (running): `vocabulary.test.ts` (1).
  - Its `PENDING_LIST` cite `:23` is now `:76`.
  - `ProposalCard` and `ChatStatusCard` are already in the `VOCABULARY` literal (`:60`).
  - Its new `control.chat.*` keys get no design rows, because `work-actions-chat-texts.adoc` is link-only now.
- PLAN-62 (running): 0 code files. It shares documents:
  - `plan-view.adoc` `#texts`, which is link-only: a new key goes to "Texts to add", never a key row;
  - `workflow-visual-language.adoc`.
- PLAN-200 (running): none.

**Followers:**
- PLAN-42 (parked): it shares 2 code files, `PmOperatorTest.java` and `OperatorVerbs.java`.
  - `helpListsEveryRegisteredVerb` (`:229`) overlaps its D1.
  - A verb change must update `CONTRACT_VERBS`.
  - Its D3 table in `01-commands.adoc` must not become test input.
  - It needs a re-ground at its unpark.
- Every spec staged from now on: design text sections are link-only, and new words go to a "Texts to add" table.

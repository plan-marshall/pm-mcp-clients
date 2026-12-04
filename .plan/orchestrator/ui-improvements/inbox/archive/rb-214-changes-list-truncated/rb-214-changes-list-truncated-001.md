envelope_version=1
sender_type=plan
sender_id=rb-214-changes-list-truncated
epic=ui-improvements
kind=landing
created=2026-12-04T16:42:57Z

```landing-facts
schema=landing-facts/1
plan_id=rb-214-changes-list-truncated
epic=ui-improvements
pr=#715
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2235
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced).

## 1. Deliverables

**D1 — `pm-api`: the list carries `truncated` and the files left out — met.**
- cut list round-trips `truncated: true` + `files_omitted`: `PlanChangesContractTest.TheList.cutListRoundTrip`; order `test-first`; failing `234f3c77` (`af13b8d981924a2b91d0d922aa2ebd7b.log`, 7 failures); commit `eeae7959`.
- whole list writes `truncated: false`, no count: `wholeListNamesNoCount`, same run/order.
- absent `truncated` reads whole: `absentTruncatedReadsWhole`, same.
- cut without count, count without `truncated`, negative count refused: `CoherenceOnDecode.cutListWithoutACount` / `countWithoutTruncation` / `negativeCount`, same.
- whole-list/size Javadocs corrected and a full-list comparison restored in D2's test.

**D2 — the mock serves a cut list, keeps the plan's size whole — met.**
- cut plan answers `truncated: true` with `files_omitted`; process `change.files` = listed + omitted: `PlanChangesScenarioTest.statesTheCutOfTheList`; order `test-first`; failing `30720bd7` (`maven-2026-12-04-065850.log`, "files 12/16"); commit `29ca51e9`.
- loader refuses listed+omitted ≠ declared, naming the plan; and refuses over-bound/conflicting declarations: `refusesACutListThatDoesNotAddUp`, `refusesAListOverTheBound`, `refusesConflictingDeclarations`; order `test-first` (the first two) / `mutation-after` (the bound test, added on review).
- `fix-relay` of the `running-work` base state serves the cut list (12 listed, 4 omitted, declared 16); README states the mock simplification.

**D3 — the web app says the list was cut — not fully met as written.**
- cut list shows the notice with its count, en and de: `PlanChanges.test.ts` `names the files a cut list left out, in en and de`; order `test-first`; failing `07575887` (`maven-2026-12-04-071302.log`, 1 failure); commit `f69cac8b`.
- whole list shows none: `shows no cut notice for a whole list` (met, negative guard).
- head shows the plan's size: `shows the plan's whole size in the head, not the listed sum` (met).
- catalogue parity green in both packs: `PlanViewCatalogueTest` (`maven-2026-12-04-082409.log`); order `none`.
- browser (Playwright MCP, 22140/22141), `mutation-after`: notice below the last row and full head size met across en/de × light/dark × 1440×900/390×844; artifacts `.plan/temp/playwright-mcp/214-changes-list-truncated-{lang}-{theme}-{w}x{h}-{after|before}.png`. **A whole plan shows no notice: not demonstrated in the browser** — the `running-work` mock has no whole captured list (only `fix-relay`'s cut capture); the whole-list absence is covered by the unit test. This one browser clause is therefore not met as written, so D3 is not fully met.

**D4 — the design line — met.**
- the line passes `validate` / `verify-links`; `docs review` clean: order `none`; `validate` reports 3 pre-existing `missing_header` errors + 2 `deprecated_xref` warnings identical on the unmodified main copy, and the added line adds none; `verify-links` 85/86 valid, the one broken link the pre-existing line-10 `#overdue-waits`, the new `#plan-changes` link valid; `docs review` 0 issues; commit `6bb4b3b6`.
- the PR body names both engine points and the terminal half: this body, section "Engine brief (open items)".

## 2. Personas and skills

- D1/D2 persona `plan-marshall:persona-implementer`; skills `pm-dev-java:java-core`, `javadoc`, `java-null-safety`, `junit-core`, `pm-dev-java-cui:cui-testing` (D2: `java-core`, `junit-core`, `cui-testing`).
- D3 persona `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `css`, `jest-testing`. Skills added per the operator standing rule 2026-11-29: `svelte-core-bestpractices`, `modern-web-guidance`, reason: the first `.svelte`/client-side change. Guides applied: `accessibility` (GoogleChrome modern-web-guidance) — the notice is a sibling `<p>` of the list, never an extra list item ("Don't use lists for non-list content").
- D4 persona `plan-marshall:persona-documenter`; skills `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`.
- Self-review and PR triage persona: `plan-marshall:persona-code-reviewer`.

## 3. Hypotheses

- "A cut list needs no 1000-row fixture": **confirmed** — `running-work.json` lists 12 rows with `files_omitted: 4`; the loader/size rules hold without generating rows.
- "One helper per class covers the ten size sites; the announcement check keeps the listed sum": **confirmed with that caveat** — `sizeOf` covers the derivation sites, `agreesWith` keeps the listed sum for the announcement checks.

## 4. Findings

- Self-review round 1: HIGH e2e `plan-changes.spec.js` still expected 12 files → fixed (`f55030ab`) and `-Pe2e` green; MEDIUM weakened size assertion → strengthened; LOW no over-bound test → added; LOW stale one-measurement comments → corrected; LOW browser whole-plan gap → left open (reported above); NIT `files_omitted ?? 0` unreachable and `text-muted` pre-existing, both left.
- CodeRabbit review 1 (eadd97b1): 5 minor findings (whole-size resolution, head-only size, retained size, whole-list bound, bound test) → all fixed (`8155a139`); threads replied and resolved.
- Sourcery review (8155a139): 5 findings — override-before-static, head-only exact size, unplanned bound, long arithmetic → fixed (`e1b2fadf`); announcement ordering → not fixed, replied with the reason (the mock has no ordering token; arrival order is its model); threads replied and resolved.
- Sonar: 2 S3776 on the first refactor and 1 S1481 → fixed (`eadd97b1`, `b1cfe994`); final read 0.
- CodeRabbit review 2 (b1cfe994): conflicting whole-size declarations → fixed (`21ea86cd`), thread replied and resolved.
- No unresolved review thread remains (`review-gate` 0, merge_allowed true).

## 5. Reviewers

- `coderabbit` (required, quota_limited, review_complete_after_handling): refused on quota 09:26Z and 11:00Z; reviewed at 12:40Z on `eadd97b1` (COMMENTED, marker `kind=reviewed`), then auto-reviewed `b1cfe994` (12:54Z) and `b1cfe994`→`ded466ec`; every finding handled. No re-trigger was posted for later heads: the `review_complete_after_handling` review is the review.
- `sourcery` (optional, quota_limited): refused on quota at 09:25Z; reviewed `8155a139` automatically (5 findings handled); later checks green.
- CodeRabbit check on the merge head: NEUTRAL/skipping; SonarCloud Code Analysis and all build/integration checks SUCCESS.

## 6. Operator questions

none asked (no question-tool call). One operator decision is the plan's own `Operator decision 2026-12-03` ("do it all as proposed") accepted at emit, not a question of this run. Free-text operator messages: none beyond the invocation.

## 7. Rule check

- `guard: none on this harness (unenforced)` — the guard log gives no enforcement to report.
- spec read: `spec_source=ledger_worktree`, no `spec_differ` marker.
- `executor-skew`: `match` (executor 0.1.2235, lane 0.1.2235).
- Deviations to record: (a) per the spec's "Verify first" standing constraint I re-read the two engine passages in the sibling checkouts `../pm-mcp-core` and `../plan-marshall-documentation` — a read outside the repository root, disclosure required, no secrets involved; (b) `sonar-facts --rules none` is refused as `confirmed_zero_with_rules`, so the zero was rendered by omitting `--rules`; (c) the pre-commit gate hit its bound twice on the merge head in the OpenRewrite phase while foreign orphaned surefire JVMs from other plans' worktrees loaded the machine (not mine to stop); the merge head's tests all passed (5734, 0 failures) and CI was green.
- No spec, plan or orchestrator file was written; only the one inbox landing (this message).

## 8. Build server

- setup preflight: `ready`; builds routed as `daemon_longpoll` for the module/verify/coverage runs; `in_process_fallback` for the e2e run (ports 22140/22141) and the later pre-commit/merge-head runs.
- fallbacks: one launch fault (`execution_failed`, 0 s) on the first `-Ppre-commit`, retried once in-process (green, 5727 tests); merge-head pre-commit/verify bound expiries (`timeout_used_seconds` 1100/1500) after the tests passed, not re-submitted at the same bound.
- counts: daemon_longpoll ≈ 10 (D1, D2, D2-fix, D3-web, full verify ×3, coverage, module-tests ×4); in_process_fallback ≈ 7 (e2e, pre-commit ×3, merge-head verify ×2, merge-head pre-commit). No `killed` job.

## 9. Residue

- D3's browser clause "a whole plan shows no notice" is not demonstrated (no whole captured plan in the mock); the unit test covers the whole list. This is why `deliverables_done=3`.
- The terminal half is open by design: `ChangesLevel` marks only a cut file; `PlanCommand --changes` shows the plan's whole size but not the list's cut.
- D4's `validate`/`verify-links` carry the file's pre-existing issues (3 header-attribute errors, 2 deprecated xrefs, 1 broken `#overdue-waits` anchor), unchanged by this run.

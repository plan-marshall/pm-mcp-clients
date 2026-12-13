envelope_version=1
sender_type=plan
sender_id=rb-238-pm-api-null-marked-and-guard-residue
epic=ui-improvements
kind=landing
created=2026-12-06T18:05:00Z
supersedes=rb-238-pm-api-null-marked-and-guard-residue-001

```landing-facts
schema=landing-facts/1
plan_id=rb-238-pm-api-null-marked-and-guard-residue
epic=ui-improvements
pr=#741,#743,#746,#747
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2241
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:clear,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

## Outcome

The plan is landed on `main` as four pull requests, one after another, after the operator chose **Split the PR first** for the 172-file #738:

| PR | Branch | Merge commit | Scope |
| :-- | :-- | :-- | :-- |
| #741 | `fix/238a-pm-api-null-contracts` | `7dea1228` | first `pm-api` `@Nullable` sweep + D3 |
| #743 | `fix/238c-null-contracts-rest` | `df9085f9` | second `@Nullable` sweep (records whose constructors normalise null) |
| #746 | `fix/238b-null-marked-guard-v2` | `9f8d29de` | the 30 package markers, D2/D4/D5 guard rules, the contracts the markers expose, and `HttpRequest.body` non-null |
| #747 | `fix/238d-operator-null-contracts` | `a5ca691a` | the `pm-operator` guards the contracts make unreachable |

`main` is at `a5ca691a`. The superseded single PR #738 and its intermediate recreations #740 and #742 are closed. SonarCloud's quality gate passed on every PR with 0 new issues; the final heads are `cd44b42d` (#746) and `8c7f971a` (#747).

## Deliverables

1. **D1 — met.** All 32 `pm-api` packages carry `@NullMarked` (30 were unmarked; `chat`/`changes` already were). The null contracts the marker exposes are declared across 14 packages, and where a record's compact constructor normalises a null the parser resolves the default before construction so no nullable value enters a non-null parameter. `HttpRequest.body` is non-null end to end. Evidence: red at `668e2abf` (30 unmarked packages), green at `81a3963f`; final whole-reactor `verify -Ppre-commit` green (5883 tests) at `cd44b42d`.
2. **D2 — not met as written.** The rule trips on `jspecify-partial`/`jspecify-missing-info`, passes on `jspecify-complete`/`jspecify-absent`, and is green on the real tree; `jspecify-type-marker` and `jspecify-spaced-marker` pin the edge cases. The clause "fails on the tree at `0a8609d4`" remains **not evidenced** (the detached base worktree reported `executor_in_worktree: absent` twice and was removed). The red run at `668e2abf` lists the 30 unmarked packages but is not the base sha.
3. **D3 — met.** `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort` takes `Generators.letterStrings(1, 12)`; red at `c9ffb97935ab4dfea9f576b84f548118`, green at `40e04f26`. Landed in #741.
4. **D4 — met.** The annotation-block walk steps over the nine declaration modifiers, over interleaved annotations, and over whitespace before an annotation's arguments; both modifier matrices now derive from `DECLARATION_MODIFIERS`; 18 modifier fixtures plus the interleaved and spaced-lock cases, the last with a negative control (`modifier-locked-whitespace-wrong.txt`). Red at `c75732907fde40eaac6c4f1019f706f2`, green at `c20042a5`.
5. **D5 — met under the emit note's binding take-list.** `Files.lines`/`Files.newBufferedReader` added; the literal test is a path-segment match on `doc` or an `.adoc` suffix. `doc-read-pathof-split.txt` reaches `Path.of` without an enclosing file call. `.resolve("doc/…")` stays deliberately omitted. Red at `729a0a391edc40fbba820db6035f6cc0`, green at `86e60093`.

## Findings

- The split had to be re-ordered once #743 was in: marking packages before the second `@Nullable` sweep exposes a wave of contract findings, so the sweep went first and the markers second.
- #746's first head (`bc93f8d5`) was branched from `7dea1228`, before #743 merged, so it was missing the second sweep; merging `main` in (`df9085f9`) resolved most of CodeRabbit's 16 findings. The rest were genuine unannotated contracts, now declared.
- Marking the packages made Sonar flag 29 now-unreachable null checks (S2583/S2589/S4449) in #746 and one in #747. Fixed by annotating the genuinely-null parameters, resolving constructor defaults at the call site, and making `HttpRequest.body` non-null, which moved the `HttpRequest` call sites into #746.
- CodeRabbit reviewed #746 (16 findings, all addressed) and #747 (no actionable comments). Sourcery remains out of monthly quota until 21 December.
- The `pm-operator` full-screen/dialogue flakes (`WorkChatDialogueTest`, `EpicViewFullScreenTest`) hit CI and the merge queue repeatedly; each was rerun to green, never bypassed.

## Residue

- **D2's base-sha evidence** is unattained; the done-when is reported not fully met.
- **D5's `.resolve("doc/…")`** is omitted by the emit note's take-list.
- The four PRs exist only as branches; the local worktree `238-pm-api-null-marked-and-guard-residue` is removed and the four merged branch refs are deleted. The original `fix/238-pm-api-null-marked-and-guard-residue` (tip `56962ad3`) stays, because its content landed split and `git branch -d` refuses it; force-deleting is not the lane's way.

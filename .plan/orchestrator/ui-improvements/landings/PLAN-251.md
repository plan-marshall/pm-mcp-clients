# Landing Analysis: PLAN-251 — verification-and-decision-documents-corrected (shipped, 4 of 4 Done-when sets pass; D1-D3 met, D4 met on its clauses but leaves stale and contradictory statements; 1 high, 3 medium)

epic: ui-improvements
workstream: WS-05
pr: #800 (merged 2026-12-10, merge commit `cd7cb489`)

> Landing record of the lane run `rb-251-verification-and-decision-documents-corrected` (message `rb-251-verification-and-decision-documents-corrected-001.md`, created 2026-12-10T06:33:10Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). Facts: `deliverables_done=4` of 4, `self-review:clear` after four rounds (round 4 operator-authorised), CodeRabbit eleven findings plus one, all handled; Sourcery approved; `unresolved_review_threads=0`; `sonar_open_new_issues=unknown` (documents only, `sonar-build` skipped; the operator selected "merge with the Sonar condition unknown" twice). Ten `.adoc` paths. One read-only leaf read the merge diff and the files on main (no build); the landing report is a lead and was re-read.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|---|---|---|
| D1 ADR 003 | met, with caveats | the greps hold (`human-answered`, `no Codex setting` gone; `excludedCommands`, `bypassPermissions` at `:50-59`; the Codex permission profile with `"deny"` at `:72-79`; the idle consequence at `:152-154`; the worker-shell scope sentence at `:14-18`; the `:141-143` sibling claim now a follow-up at `:172-174`; step-up posts with URLs at `:97-100`; the source anchors exist). Caveats: the Codex paragraph adds claims with no per-claim source (a narrower entry reopens a denied subtree, a deny-read glob is snapshotted per process, a legacy `sandbox_mode` overrides profiles, seccomp, MXC and the protected paths `.git/.agents/.codex/.aws`); the spec said to mark them not read unless the run read them, the ADR says read, and the landing does not list the vendor pages read, which the spec required; the step-up posts are "re-read on 2026-12-09" while the run was 2026-12-10 and PLAN-24 recorded them not re-read; the manifest Codex row (`:337`) still states "workspace-write restricts writes and permits reads" unsourced |
| D2 bundle manifest and operator-channel spec | met | Antigravity at manifest `:339`, `SEATBELT_PROFILE` Gemini caveat at `:336`, OpenCode hedge and the Codex profile row present, the manifest example untouched with three `permission_rule` entries; `02-operator-channel.adoc` has no "unread"/"not read" (the `:100` rewording is a grep-driven edit of a domain term); the Gemini-to-Antigravity mapping is the lane's inference |
| D3 idle lock note | met | `terminal-client/README.adoc:79-86` (`[#closed-idle-lock]`, "follows from ADR 003"), `cli/cross-cutting/analysis.adoc:48` has no "real control" |
| D4 verification records and matrices | met on its clauses; leaves contradictions | tallies equal their tables (design-system 4/3/1 over 8, work-views 12/1/5 over 18, texts 3/2 over 5; matrix 19 conforms, 9 partial, 1 missing, 10 not verified over 39 use cases in 32 rows); UC-V-08 `pass`; no `-005` named, no "until PLAN-239 lands", no "green in the runs above"; the brand run (374 passed, 17 failed, 0 skipped) has in-document evidence (`verify-web-design-system.adoc:166-175,275`). The three refutations hold: the tab title never shows the id (`routes.ts:257-276`), the draining banner follows the latest event (`reports-and-system.json:2780-2813`, `runtime.ts:1417-1437`), `CC-V-02`'s six scenarios are all keyed and `sanity-check` appears nowhere |

PLAN-24's D4 (`PM-SEC-3`, `L-1`) and D5 are not claimed and not fixed; `CLI-CC-V-08` (`cli/cross-cutting/verification.adoc:60`) is untouched and PLAN-63 records it as unmet (Open Defect 21).

## Layer 3 — Correct

| id | severity | anchor | consequence |
|---|---|---|---|
| D-1 | medium | `verify-web-design-system.adoc:301` | still says "18 conforms / 10 partial"; the final matrix is 19/9 |
| D-2 | high | the four `proposals.adoc` of PLAN-74 (merged first) | its `Status::` lines contradict PLAN-251's verdicts and none was reconciled: `use-cases/proposals.adoc:142` UC-P-06 says `UC-V-08` `fail` (now pass); `cross-cutting/proposals.adoc` `CC-V-02` `fail` (seven phases; now pass), `CC-V-08` "four pairs disagree, including epic counts" (the record keeps two pairs), `CC-V-04` "open" (the record says PLAN-249 fixed it); `visual-design/proposals.adoc` `VD-V-04 pass` and `VD-V-02 pass` (the record now says not verified for both); PLAN-63 reads these |
| D-3 | medium | `verify-web-work-views.adoc` | UX-V-04 stays `fail` with a routed finding, no note that the three `max-width` rules are gone at head (PLAN-249; `ux/proposals.adoc` says done); the tab-title fix got a note, this did not |
| D-4 | medium | the records | the counting rules differ: design-system makes any not-verified clause a not-verified check; work-views keeps a check `pass` with several not-verified clauses (UC-V-10, UX-V-10, UX-V-11, UC-V-08); matrix rows UC-PLN-4, UC-PLN-2, UC-PRJ-1 became `conforms` despite named unmeasured or unfed clauses while UC-CTL-1 and UC-CTL-3 were held at `partial` for the same reason |
| D-5 | low-medium | `CC-V-08` | stays `fail`, but the spec said to drop the "numbers disagree" fail; the retained cleanup 12-vs-3 clause rests on a screenshot (the fixture is consistent, `FixtureConsistencyTest`); the "mock-fixture oddity" for UC-V-08 is half-evidenced (the overview counts the paused `relay-metrics` as running) |
| D-6 | low | misc | `common.*.properties:427-432` cited, the lines are 430-435; the design-system document says "six arms" and lists ×8/×4/×4; the lane's "withdrawn" CC-V-02 message `-002` is a ledger action it could not take |

Residue: R-1 the 16 failing `brand-s12-screenshots.spec.js` cases (`brand-mark-attention.svg` expected where `brand-mark.svg` was drawn, `nav-rail--bear` absent at 1280 px, a 30 s timeout) are recorded only inside VD-V-04, not routed (the spec is skipped by default); R-3 the unsourced ADR additions and the manifest `workspace-write` clause go to Open Defect 21. The `ConsoleDialogueTranscriptTest` flake is pre-existing.

Process: the operator answered three questions through the tool (a fourth review round, merge with Sonar unknown twice); shell use (`rg -l`, `tail`, `ps | grep`, `mkdir -p`) is admitted; a `verify` hit the daemon's 1800 s bound and the split form ran green.

## Routing

- D-1, D-2, D-3, D-5 and D-6: one small documents-only fix (reconcile the PLAN-74 `Status::` lines with the records). D-4: a rule for how a not-verified clause counts, decided once. R-1: route the brand spec's failures (PLAN-75 or a fix). The CC-V-02 message `-002`: the finding is withdrawn as a check failure in the records; the seventh phase stays tracked under UC-V-06 (left out, waiting for the operator).
- **PLAN-63 impact:** it reads these documents; D-2 makes some of its reads contradict the PLAN-74 status lines; `CLI-CC-V-08` still fails until PLAN-24 D4.

## Reconciliation actions

- Queue row PLAN-251 `shipped` (#800), landing set, pair and message archived. `epic.md`: Decisions entry; Open Defect 27 (PLAN-251 residue, no owner); Open Defect 21 keep-line extended with R-3.

## Follow-Ups

None staged (the operator words every staging). Candidate: ONE documents-only plan carrying Open Defect 25 (PLAN-74) and Open Defect 27 (PLAN-251), since both are reconciliations of the same four `proposals.adoc` and the same verification records.

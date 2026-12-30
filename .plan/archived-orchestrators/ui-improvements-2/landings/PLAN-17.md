# Landing Analysis: PLAN-17 — The terminal client, assessed rigorously, and a re-design modelled and decided with the operator

epic: ui-improvements-2
workstream: WS-04
pr: #847 (merge commit `5d42fb7cef193b1ba30340557f5910e3da4f655a`, merged 2026-12-14 19:57:22Z)

> Landing record for one shipped plan. Claude-Code-only plan: no plan directory, no runbook lane, no landing message. The evidence set is the pull request, the merge commit, the two files it
> added or changed (`doc/claude_review/ux/terminal-assessment-2026-12.adoc`, 1813 lines; `doc/claude_review/ux/README.adoc`, +7), the local boards, captures and native build log on the operator's
> machine (`.plan/temp/terminal-review/`, git-ignored, not read) and the twelve inbox messages the session filed (`claude-terminal-review-001..012`; 001..010 the clusters TC-1..TC-10, 011 the fold into PLAN-2,
> 012 the addendum the pull request review caused). The pull request body and the messages are the session's own report and are data, not fact.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. Running client, inventory, walk list | shipped-modified | walk list S01-S55 (`#walk`), the 95-row command table matches `PmOperator` (24 top-level verbs, console completer 27 words); the table has no design-document column per row (the spec asked for one); findings cite walk states S56-S59 that the list does not hold; "twelve tasks" in the spec became 15 task paths |
| 2. Implementation status of the 28 design documents | shipped-as-specified | 245 sections, 71 built / 104 partial / 31 deviate / 11 missing / 28 n/a; the heading count of every one of the 28 documents plus the README matches the table rows (leaf recount); traceability (7 wrong rows) and watch reconciled; "three test layers" became seven |
| 3. The scorecard | shipped-modified | 15 screens × 6 dimensions, task paths (steps sum to 90), key matrix, completion matrix, relevance, contrast of 33 pairs on six palettes; the key hazards the spec named (`Esc` delay, `Ctrl+S`, multiplexers, ssh) and resize handling have no finding; three scorecard means are wrong (below) |
| 4. Boards on a character grid | not shown by reading | boards and viewer stay local by design; the document records five alternatives in words (`#alternatives`) |
| 5. Show, discuss, decide | not shown by reading | 16 operator decisions of 2026-12-14 are recorded (`#decisions`) and are consistent with the agreed design by reading; the rounds themselves are not visible |
| 6. Document, README row, cluster messages, pull request | shipped-modified | document and README row merged (link target exists, row text matches); 10 clusters + 1 fold + 1 addendum in the inbox (the pull request body says 001..011: the addendum 012 came after); `sonar_open_new_issues=n/a` and `pre-commit exit 0` are consistent with a documentation-only diff and not shown by reading |

## Three-Layer Analysis

One read-only leaf (`execution-context-level-3`, `orchestrator.analyze`, `plan-marshall:plan-orchestrator/standards/three-layer-analysis.md`) read the merge against the spec and the code at `65b6a045`
(the commit the session walked); one leaf for this landing, because reading the merged document against the code is the depth the dispatch rule exists for. The orchestrator re-read the points marked
"re-read"; every other point below is the leaf's reading and stays an unverified lead.

- **Verdict:** layer 1 sound (two spec premises wrong, silently corrected by the document); layer 2 findings (the spec's per-row design-document column and the key hazards are missing; boards and decisions not shown by reading); layer 3 findings (1 false finding clause, 1 overstatement, 4 figure errors; the blocker's mechanism plausible but not shown by a run).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 | Hypothesis (b): no shell completion exists and picocli's `AutoComplete` is nowhere used | checked (leaf) | confirms | `git grep -i AutoComplete` over the client modules: no hit; `PmConsole.java:138-139` a flat `StringsCompleter` |
| L1-2 | The spec's "twelve tasks" and "three test layers" | checked (leaf) | refutes | the document has 15 task paths (steps sum to 90) and 7 test layers; the document corrected them without saying so |
| L1-3 | Hypotheses (a) captures reach every state, (c) pseudo-terminal fidelity, (d) no GraalVM | not shown by reading | none | the walk of 55 states × 10 variants is not verifiable here |

**Layer 1 verdict:** sound; two premises corrected silently by the document.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|-----------|--------------------|----------------------------------|---------|
| D1 | `#verbs` rows against `PmOperator.java:44-69` | none (document) | no design-document column per row; walk states S56-S59 cited by TE-14, TE-266 and the relevance table are not in the walk list | checked (leaf), refutes |
| D3 | `#key-matrix` | none | `Esc` delay, `Ctrl+S`, multiplexers, ssh and resize handling are not treated | checked (leaf), refutes |
| D2 | `#status` (245 rows) | none | the "undocumented" behaviours are not a list of their own (the word appears in scorecard cells) | checked (leaf), refutes |
| D6 | the pull request | none | the body says 001..011; the inbox holds 001..012 | checked (inbox list, re-read) |

**Layer 2 verdict:** findings — 4 (all minor; the document is complete as to its findings and decisions, incomplete as to two spec asks).

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 TE-16 | `terminal-assessment-2026-12.adoc:700` against `CredentialsCommand.java:213-224,348-363` (re-read) | an end of input at the `credentials rotate\|set` confirmation | the finding says it stores; it does not: `EndOfFileException` gives `NO_INPUT`, `store_stopped`, `EXIT_MISSING_INPUT`. `n`, `q`, `?`, an empty answer and a `null` line do store, so the finding stands without that clause | minor (a false clause in a major finding) |
| L3-2 TE-02 | `:686` against `NativeMeasurementsIT.java:77,98-108` (re-read) | reading "asserts nothing about the product" | `:103-105` assert the console prompt within 3 s; the test is skipped without an image, so the point that CI never sees the crash holds | minor (overstated) |
| L3-3 TE-72, TE-227 | `:756` against `NeedsOperatorKind.java:21-39` (re-read) | "5 of 18 kinds" | the enum has 13 values; 18 is the number of need rows in the capture | minor |
| L3-4 scorecard means | `:1034-1062` (recomputed by the orchestrator from the 15 rows) | the means stated in the lead paragraph | (c) completion: 18 over 12 numeric cells = 1.50 (document 1.46); (d) information: 30/15 = 2.00 (document 2.07); overall 174/87 = 2.00 (document 1.99); (a) 2.27, (b) 1.93, (e) 1.93, (f) 2.27 are right | minor |
| L3-5 TE-74 / TE-75 | `:1318` against `:758-759` (re-read) | the dataviz row cites TE-74 for "durations not in a column" | that is TE-75; TE-74 is the double `▶ ▶` glyph | minor |
| L3-6 agreed `needs --all` | agreed design `:1552`, `:1702` against `NeedsCommand.java:46,50` (re-read) | the text `{n} more: needs --all …` | `NeedsCommand` has `--json` and `--page` only; the option is new and the document's "What Is New" omits it | minor (carried into PLAN-21 D5) |
| L3-7 "12 of 54 went to minor" | `:26-28` | the verification summary | the cells name 11 (to minor) and 2 (blocker to major) and two raised: 13 severities changed (leaf) | minor, unverified lead |
| L3-8 TE-44, TE-124 | `:728`, `:808` against `SecretReader.java:92`, `PmConsole.java:278` | the `*` echo; "every later Ctrl+D leaves without one" | the `*` echo is deliberate and the design says "echo off" (a design/code disagreement, not only a defect); the Ctrl+D clause is vacuous (leaf) | minor, unverified lead |
| L3-9 agreed glyph `⏸` | agreed glyphs `:1622` against TE-81 | the paused glyph | the design adopts `⏸` and TE-81 files it as width-ambiguous; the document does not say how widths are measured (leaf; `OverviewFormatting.java:298` mapping re-read by the leaf only) | minor, unverified lead (carried into PLAN-21 D1) |

Confirmed by reading (leaf; the points marked "re-read" were also read by the orchestrator): the blocker's code side — #426 is `98cea294` (2026-11-13), `CatalogueBundle extends ListResourceBundle` at `EpicCommand.java:685-699` and the `bindSpec` call at `:641-645` (re-read), `EpicCommand` a static subcommand of `PmOperator` (leaf), the `native` profile only passes `-H:IncludeResources=messages/.*` (`pm-operator/pom.xml`, re-read) and nothing under `.github` names `native` or `graal` (re-read); the counts (245 sections, 293 findings in contiguous rows, the severity tally 1/62/184/46, the cluster-to-area mapping); all 33 contrast ratios recomputed to two decimals; the 24 top-level verbs; the key facts TE-100, TE-102, TE-107, TE-230, TE-231, TE-239 and TE-240 (leaf); all 18 `<<…>>` targets have an anchor and the `|===` and `----` delimiters are balanced (leaf).

**Layer 3 not shown by reading:** the native binary's exit 1, its 0.02 s and the exact exception (a native run; the session's own build log is on the operator's machine) — which is why PLAN-18's first deliverable is a failing test; the roughly 131 observed findings (601 screens, 255 after-key screens), the 54 second-reader verifications, the boards; `fg` after `Ctrl+Z` (TE-105) and `Alt+j` (TE-117), OSC 9 and OSC 52 in a real terminal, contrast on real palettes; the test count (203 classes / 2,641 methods against the spec's 221 files); the traceability rows (7 wrong) and the watch reconciliation; the pre-commit, asciidoctor and Sonar claims. About 25 of 293 findings and about 20 of 245 section verdicts were read against the code; about 22 of the 25 held.

**Layer 3 verdict:** findings — 9 (all minor; one is a false clause inside a finding that stands); not shown by reading — the blocker's run and the observed findings.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `CLAUDE.md` § Dependencies | no dependency or plugin added | conforms | two `.adoc` files |
| `CLAUDE.md` § Dependency Rules | no model-facing content in a module | conforms | both files under `doc/claude_review/ux/` |
| `CLAUDE.md` § Git Workflow | the merge was the operator's word | conforms | the pull request body ends "The merge needs the operator's word"; merged 19:57 |
| spec Standing Constraints | looking and drawing, not building: no source, design document or test changed | conforms | the pull request's two files |
| spec Standing Constraints | nothing off the machine: boards and captures stay local | conforms | the document names local paths; no upload in the pull request |
| `doc-review`, `pm-documents:ref-asciidoc` | well-formed tables, unique anchors, resolving cross-references | conforms | leaf count (60 `\|===`, 4 `----`, 18 targets with anchors); the asciidoctor run is not shown by reading |
| `doc-review` | figures match their sources | deviates | the three scorecard means, the "18 kinds", the TE-74 cite |

## Minors kept here (no deliverable)

Per the standing rule for leftovers (`epic.md` § Decisions, 2026-12-13): minors and infos stay in this record; a December 2026 review is not edited in place by a plan (the PLAN-12 precedent). The corrections that
touch a plan's own work were folded into that plan (see Follow-Ups); the rest stay here:

| Finding | Severity | File:line |
|---------|----------|-----------|
| L3-4 scorecard means (c) 1.50, (d) 2.00, overall 2.00 | minor | `terminal-assessment-2026-12.adoc:1034-1040` |
| L3-5 TE-74 cited for TE-75 | minor | `:1318` |
| L3-7 "12 of 54" is 13 | minor, unverified lead | `:26-28` |
| L3-8 TE-44 deliberate `*` echo vs design "echo off"; TE-124 vacuous clause | minor, unverified lead | `:728`, `:808` |
| L2 walk states S56-S59 cited and not listed; no design-document column; key hazards and resize not treated; "undocumented" list | minor | `:193-258`, `:89-191`, `:1091-1122` |
| L2 pull request body counts 11 messages, the inbox holds 12 | minor | pull request #847 |
| TE-104 explorer `r` conflict not resolved in the agreed levels; decision 14 `Esc` or `←` against the key table `Esc ← h` | minor, unverified lead | `:1521`, `:1380` |

## Metrics and Anomalies

- Tokens: `unknown` (a direct Claude Code session; the harness measured none and none is guessed)
- Duration: not recorded (a direct session)
- Anomalies: the session built its own worktree's captures at `65b6a045` (before PLAN-6 and PLAN-7); the pull request review caused the addendum `-012` (TC-4 need groups to 13 kinds, `?r`); the worktree, the local branch and the remote branch `feature/17-terminal-quality-review` were removed by the operator after the merge (checked 2026-12-14: no worktree, no local or remote branch).

## Routing and Merge Behavior

- Review: documentation only; the checks of the pull request were green (`build / gate`, `integration-tests / conclusion`, `dependency-review`, Sourcery); CodeRabbit neutral. Review-gate numbers were not re-read.
- CI/merge: merged through the queue into `main` as `5d42fb7c`; Sonar `n/a` (no code).
- Surface collisions: none. The plan changed no source.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-17 --status shipped` (from `launched`: the operator never said `running`; the merge is the trace)
- [x] row `pr` stamped — `orchestrator queue --set-row PLAN-17 --field pr --value 847`
- [x] row `landing` stamped — `orchestrator queue --set-row PLAN-17 --field landing --value landings/PLAN-17.md`
- [x] row `plan_marshall_plan_id` — not stamped: a Claude-Code-only plan has none
- [x] messages `001..012` drained: 10 clusters staged as PLAN-18..PLAN-27, 011 folded into PLAN-2, 012 folded into PLAN-21 and PLAN-24
- [x] epic.md narrative reconciled against the queue rows
- [x] the leftover rule applied (see Follow-Ups)
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing applied: the epic's plan profile is `default`; the standing rule for leftovers of 2026-12-13 decides.

- **The ten clusters** → **PLAN-18..PLAN-27** (WS-04, runbook lane, one plan per cluster, 4 to 6 deliverables each, the cap): TC-1 native binary → PLAN-18; TC-2 state dialogue → PLAN-19; TC-3 settings, consents, credentials → PLAN-20; TC-4 overview and plan view → PLAN-21; TC-5 keys, footers, help → PLAN-22; TC-6 console → PLAN-23; TC-7 decisions, holds, start, chat → PLAN-24; TC-8 reports, system, cleanup → PLAN-25; TC-9 colour, degradation, German → PLAN-26; TC-10 tests, captures, traceability → PLAN-27. Every plan is `staged` with its spec on the filed deliverables and surface, ports `20000 + 10 × NN`.
- **Hard dependencies (the operator's decision 10 and the clusters' own order):** every plan after PLAN-18 depends on PLAN-18 (first and alone); PLAN-20 on PLAN-19; PLAN-21 and PLAN-25 on PLAN-26 (the colour rule); PLAN-24 on PLAN-21 (a Decide row opens the dialogue). PLAN-22 and PLAN-23 run with or after PLAN-21 (the overlap gate decides).
- **Message 011 (the key vocabulary of both clients)** → **folded into PLAN-2 Deliverable 1** (the keyboard assessment `doc/design/web-app/keyboard.adoc`): one column "terminal" beside each act, the two intended differences (`g`, a digit), a line that a change of a shared key is made in both clients' design documents. Expected surface: unchanged (the file is declared already).
- **Message 012 (the review's corrections)** → **PLAN-21 Objective** (13 kinds, `completion_review` and `overdue` out, `Enter` runs `needsItemCommand`, the open question) and **PLAN-24 Objective** (the hidden recommendation after `?r`).
- **The false and the overstated claims** → **TE-16** into PLAN-20 Deliverable 3 (the end-of-input case pinned as already right); **TE-02** into PLAN-18's Claim Labels; **"18 kinds" and the missing `needs --all`** into PLAN-21 (Claim Labels and Deliverable 5); **the `⏸` width rule** into PLAN-21 Deliverable 1. The scorecard means, the TE-74 cite and the "12 of 54" count do not touch any plan: kept above.
- **Open, for the operator:** PLAN-21's band longer than the screen (row limit, `N more` row, how the rest is reached) — the plan is not emitted until it is answered.
- Layer-1 to layer-3 minors and infos: kept above, no plan.

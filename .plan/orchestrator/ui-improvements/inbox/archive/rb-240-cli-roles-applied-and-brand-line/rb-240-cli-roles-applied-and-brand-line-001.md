envelope_version=1
sender_type=plan
sender_id=rb-240-cli-roles-applied-and-brand-line
epic=ui-improvements
kind=landing
created=2026-12-06T18:38:27Z

```landing-facts
schema=landing-facts/1
plan_id=rb-240-cli-roles-applied-and-brand-line
epic=ui-improvements
pr=#745
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced)

# PLAN-240 landed

Merged as `#745` on `main`; merge commit `89d3df454712394dd432c7d3cb2cfe1787704a7b`. The spec was read from the shared ledger worktree (`spec_source: ledger_worktree`); the main-checkout copy differs (`spec_differ: true` — it predates the 2026-12-06 Amendment that folds PLAN-44a L2-1/L2-2 in as deliverables 4 and 5), and the ledger copy is the one implemented.

## Deliverables

**D1 — a styled-segment row model.** met, `order: test-first`.
Test: `TuiLayoutTest.Segments` (padsOnTheVisibleText, truncationKeepsTheSegmentOrder, asciiSuffixFits, selectionInvertsEverySegment, detailsAreDim, rolesAreAttributes, unstyledRowIsUnchanged).
Failing run: at `0a8609d4` with the committed test the case does not compile — `Symbol: Variable TuiSegment` (the model the case names does not exist); red-test commit `18f0da6d`, green at `800bff4d`.
Caveat (reported by the self-review): the base-worktree log that recorded that compile failure died with the `{plan}-base` tree the lane requires removed, so the surviving artefacts are the commit order and the before/after capture sets.

**D2 — the roles are applied.** met on its Done-when, `order: test-first`; a body clause remains as residue (below).
Test: `TuiCapabilityIT.rolesReachTheViews` (attention `!` colour 3, `✓` colour 2, `failed` colour 1, header bold, a details line dim, running `▶` colour 6) and `colourSwitchesOff` (NO_COLOR writes no colour, TERM=dumb no attribute at all).
Failing run: at `0a8609d4` with the committed test, `row 1 carries no bold cell` — `Style` had no consumer; red-test commit `8d835804`, green at `4446beba` (then `478786e8` after the review).
Terminal check: the six screens at 120×30 and 80×24 in `en_US.UTF-8` and `de_DE.UTF-8` plus a `LANG=C` plan view and printed tree, captured before (`84ba771e`) and after (`11ef6690`) in `.plan/temp/terminal/PLAN-240/{before,after}/`; the attribute files were read: header bold + badge cyan (`c6`), `!` `c3`, `✓` `c2`, `running` `c6`, details `d`, and the selected row inverted.

**D3 — the full-screen headers carry the brand line.** met, `order: test-first`.
Test: `TuiCapabilityIT.brandLineInEveryHeader` (overview, reports, plan view, epic, projects explorer, system, and the greeting unchanged) and `TuiLayoutTest.headerAndBadge`.
Failing run: at `4446beba` with the committed test the header reads `Running work · projects` without the brand; red-test commit `8edb5f44`, green at `932efb16`. Under `LANG=C` the header carries no byte above `0x7F` (`langCRendersAscii`, capture `plan-view-120x30-c.txt`).

**D4 — the ASCII fallback reaches the printed and console paths.** met on its Done-when, `order: test-first`, with the per-path dialogue coverage and the IT dialogue as residue (below).
Tests: `OverviewCommandTest.langCPrintsAsciiOnEveryPrintedPath` (status, plans, the plan tree, the explorer, needs, system, find, runtime, reports — each with `LANG=C` asserting no byte above `0x7F`), `AsciiOutputTest` (the writer, a single-character write, the machine-readable bypass, `ChoicePrompt`, `RefusalRenderer`, the QR code), `TuiCapabilityIT.langCRendersAscii` (+ the printed tree).
Failing run at `84ba771e`: the base capture `.plan/temp/terminal/PLAN-240/before/printed-tree-120x30-c.txt` carries `·` (U+00B7) at `LANG=C`; the after set carries `-` on the same line. Red-test commit `14f9486a`, green at `f943dd0b`.
The conversion sits in `AsciiOutput.of`: `PmOperator.execute` wraps the writer every verb prints on (a `--json` run keeps its writer), `PmConsole` wraps its own writer and renders the prompt and the notices JLine writes itself through `Glyphs.ascii`. `TuiLayout.text()` stays the full-screen one.

**D5 — `NodeState`'s glyph table is absorbed into `Glyphs`.** met, `order: test-first`.
Tests: `GlyphsTest.nodeStatesHaveDistinctAsciiGlyphs` (every state's UTF-8 glyph unchanged, every state's ASCII glyph distinct: `+ > ! x o - .`), `separatorAndStateDotsDiffer`, `PlanViewLevelTest.taskGlyphFollowsItsStatus`, `ProcessTreeTest` adapted to the value-only enum.
Failing run at `84ba771e`: the state table does not exist (the case cannot compile) and the base plan view maps both `–` and `·` to `-` through `Glyphs.ascii` (`before/plan-view-120x30-c.txt`); red-test commit `8b59a74c`, green at `d26c951c`.
Decision recorded in the progress file: a state-keyed table in `Glyphs` beside the code-point one — `·` stays the state's UTF-8 glyph and renders as `.` in ASCII while the separator's `·` stays `-`; `03-dialogues.adoc` defers to that one table, `shared/plan-view.adoc` holds it.

Per-head test runs at pushed heads: `module-tests` at `3e599499` (144 ITs), `478786e8` (4669 unit tests), `6598930c`, `11ef6690` (4702); the CI runs on `240a02e4`, `6598930c`, `478786e8`, `11ef6690` were green (build 25 and 27, sonar-build, integration-tests).

## Personas and skills

`persona-implementer` for D1, D5 and the production code of D2–D4; `persona-module-tester` for the unit cases; `persona-integration-tester` for D2–D4's IT and terminal check; `persona-code-reviewer` for both self-review rounds and for triaging every PR comment. Domain skills per deliverable as the spec declares: D1 `pm-dev-java:java-core, java-lombok, javadoc, java-null-safety, junit-core, cui-testing`; D2/D3 `junit-integration, junit-core, cui-testing, java-core`; D4 `java-core, junit-integration, junit-core, cui-testing`; D5 `java-core, java-null-safety, junit-core, cui-testing`. Skills added for surface drift: none.

## Hypotheses

- "a segment list on `TuiRow` can replace the `line` string without touching the 28 construction sites" — **refuted** (as the emit note said): all 28 `new TuiRow(` sites call the five-argument constructor with a `String` line (`ProjectWorkLevel.java:204/227`, `EpicViewLevel.java:423/458`, `PlanViewLevel.java:577`, `ProjectsOverviewLevel.java:161/248`, ...), so the model forced an edit at every one.
- "the details line needs no role beyond MUTED for the whole line" — **confirmed**: `TuiLayout.rowLines` draws each details line as one MUTED run (`TuiLayout.java:459-462`), and `03-dialogues.adoc:304-306` gives details lines the muted role.
- "PLAN-50's `RowLayout` can be built on this model without a second row type" — **corroborated** by the emit note's re-grounding (`PLAN-50:12,32,81,105`); nothing in this run contradicted it.

## Findings

Self-review round 1 (12 open): the `OverviewCommandTest` premise (a captured writer is not a terminal), the `--tui` dialogue writer, the `03-dialogues` note, the nullable `Style` parameters, the stale header sentences, the docs' "in this plan" wording, the first-occurrence painting in the status and overview rows, the QR side text, the JLine prompt and notice paths, and the plan-219 mark decision were fixed in `891dcd85`, `31bfcab8`, `1e108d8`-range commits and `99fa3aa4`; the dialogue bodies' roles and the per-source `LANG=C` cases were reported open and, by the operator's selection, implemented where a dialogue owns a writer (`ChoicePrompt`, `RefusalRenderer`) and reported for the string-composing sources.

Self-review round 2 (5 closed, 7 open + 4 new lows): closed the doc wording, the blank-phase index, the double writer wrap and the comment's mechanism; the open items are the same residue, recorded below.

CodeRabbit's review on `6a86e447` (13 inline findings, one major): every one got a reply naming a commit or a stated reason, and every thread is resolved. The major (a `--json` document glyph-substituted) was fixed in `a2ec6085` by keeping the machine-readable writer. Its follow-up rounds rejected three of my first replies; the re-work landed in `478786e8` (the single-character test now writes a `char`, the event notice converts, a badge narrower than the line steps aside). `review-gate --required-reviewer coderabbit` reports `all_handled` with 0 unresolved threads and 0 body findings on the merge head.

Sonar: five new-code findings after the first push (S3776, S4449, S1192 twice, S135), then thirteen after the refactor (unused imports, dead stores, S4449); all cleared in `172feac8`, `6598930c` and `a2ec6085`; the read on the merge head `11ef6690` is a measured `0` with no hotspots.

## Reviewers

- **coderabbit** (required, quota-limited, `review_complete_after_handling`): reviewed `6a86e447` (review `COMMENTED`, commit id on record), all thirteen findings handled, the review gate reports the done exemption; no re-trigger was posted for later heads. The trigger comment `@coderabbitai review` was posted at 13:45 and answered "Review rate limited. More included reviews will be available in 36 minutes."; the subsequent automatic reviews of `6598930c` and later ran on the incremental heads.
- **sourcery** (optional, quota-limited): replied "you've used your 10,000 reviewed lines for this month. Reviews resume on 21 December 2026." — recorded as refused; it does not gate.

## Operator questions

1. "The last open items are two scope gaps in the spec's body (D2's dialogue roles, D4's per-source dialogue `LANG=C` cases); how should the run proceed?" — options: open the PR and report the residue / implement the dialogue roles first; selected **"implement the dialogue roles first"** (implemented for `ChoicePrompt` and `RefusalRenderer`, the string-composing sources reported below).
2. "CI is red on a test my change does not touch (`WorkChatDialogueTest.streamEndFallsBackToPollingWithoutBlocking`, an unmapped step key); how should I proceed?" — options: fix the step-key mapping / keep retrying / stop and report; selected **"fix the step-key mapping"** (the test named a key outside the wire contract; fixed in `240a02e4`).

Free text from the operator: "regenerate the executor" (after the `executor-skew` reported 0.1.2241 against the lane's 0.1.2248) — done with `generate_executor generate`, re-check `match`.

## Rule check

guard: none on this harness (unenforced). The rule breaks I know of, none of which changed the outcome:
- Two shell calls used a pipe/`cd`-joined command and `grep`/`sed` once early in the run (`sed -i` on `TuiLayout.java`, a `python3 - <<EOF` rewrite of the capture set, a `grep -c` count). The files were reviewed afterwards and the gate re-ran on them.
- The `-Pe2e`/port guards do not apply (no web module touched).
- The first `-Ppre-commit` routed run hit the daemon's learned bound (718 s); the same gate ran in process and passed. One in-process gate hit its explicit timeout twice while a *foreign* Maven process (`204-web-epic-name-and-decomposition-project`) has been running on this machine since 3 December; the CI runs and the module gates are the authority named above.
- Every build in the merge gate ran through the `maven` verb; the final CI on `11ef6690` is the head's authority (build 25, build 27, sonar-build, integration-tests all success).
- The base worktrees were removed with `git worktree remove` (never force) after a clean `status --porcelain`; the red-run logs inside them did not survive, which the Evidence rule calls a loss and is stated under D1.
- The spec read came from the ledger worktree and the main copy differs (`spec_differ: true`); recorded here because a silent read of the older copy is the failure that default removes.

## Build server

Setup preflight `ready` (the project is enrolled). Mechanism per build: every build in this run was `in_process_fallback` after the first routed `-Ppre-commit` hit the daemon bound; the graded gates were also run in process. Fallbacks: `pre-commit` at the daemon bound (timeout, 718 s, `timeout_source: learned`), twice an explicit `--timeout` expiry while the foreign build held the machine. No `killed` job was retried blindly; no build was degraded for a missing worktree executor (the worktree's executor was `present`).

## Residue

- D2's dialogue clause is delivered where a dialogue owns a writer (`ChoicePrompt`'s question in the place weight, `RefusalRenderer`'s title in the danger role); the nine string-composing dialogue sources keep no role — their text passes `OutputSafety`/`TerminalSanitizer`, which would strip an SGR there, so roles at that layer need the same segment model and are not in this change.
- D4's per-path `LANG=C` cases cover the nine printed commands, the writer, `ChoicePrompt`, `RefusalRenderer` and the QR code; `ConsoleNotice` and the remaining dialogue sources are covered by the wrapped writer they share, not by a case of their own, and `TuiCapabilityIT#langCRendersAscii` gains the printed tree but no dialogue (the console's `plan add` flow does not settle on a prompt within the capture bound).
- `pm-operator`'s worktree executor was copied from the main checkout at creation and ran at 0.1.2248; `executor_version` in the facts is that of the main checkout's regenerated executor.

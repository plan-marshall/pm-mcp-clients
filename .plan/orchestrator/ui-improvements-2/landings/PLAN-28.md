# Landing Analysis: PLAN-28 — The mark of a project and an epic on the wire, in the mock and in the terminal

epic: ui-improvements-2
workstream: WS-03
pr: #924 (merge commit `cec6bcba`, 113 files, +3524 −471), merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-23 at `resume` (Step 4: a plan that shipped while no session was watching), from the inbox message `rb-28-identity-marks-wire-and-choice-001` (kind `landing`; a lead, checked below against git, CI and the merged code) and one read-only three-layer leaf. Points marked CHECKED were re-read by the orchestrator at `cec6bcba` (core at its `origin/main` `f8fabe0de`, not fetched); everything else is leaf-only.

## Deliverable Fidelity vs Spec

The lane counts 4 of 4 deliverables met. The reading agrees, with the reservations of Layer 3 for D1.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — the mark on the wire, in the mock and in the terminal | shipped, two defects in the mock | `IdentityMark` (CHECKED), `MockIdentityMarks`, `IdentityLettersRule` (CHECKED), `IdentityLettersRuleTest` with the six literal examples and CI for the second `pm-mcp-cli` (CHECKED); taken pair refused, archived pair accepted, `[CL]` and no brackets without a mark (leaf) |
| D2 — the launcher reports an outcome the runtime reads | shipped-as-specified | `Launcher.java` returns `CONTROL_FAILED` in both unestablished cases; `LauncherTest.outsideNotWritable` pins the whole literal line (both CHECKED); the closed set at `SelfCheckResult.java:114` (leaf) |
| D3 — three tests that prove what they claim | shipped-as-specified, by the alternative branch for TE-225 and TE-220 | `StartScriptTest.backgroundRunWritesPidFile` asserts `PmOperator` in the command line before it destroys and waits for the exit; `ShortNeedKindTest` pins one literal cell per kind and language (both CHECKED); for TE-225 and TE-220 the closing commits are named and the assertions unchanged, which the Done-when allows (not shown by reading that those commits closed them) |
| D4 — the accepted follow-up names its entry | shipped-as-specified | `ChatProposal` carries a nullable, known `entry_id`, refused on anything but an applied follow-up; `StartRegistry.openFollowUp` returns the id or `null` (both CHECKED); tests with literal ids (leaf) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf for this landing (`execution-context-level-3`) — reason: 113 files across four modules, and a comparison with core's rule and closed sets.
- **Verdict:** layer 1 findings (2); layer 2 findings (1, a test that cannot fail for the layer-3 defect); layer 3 findings (2 defects in the mock runtime, none in shipped client code, no blocker).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (major) | The spec's "conflicts with the agreed scheme: none found" is wrong for the glyphs: 13 of 24 names match (`wave mountain flame drop key compass anchor moon cloud rocket leaf tree bolt`). Core alone has `star sun snowflake heart diamond circle square triangle hexagon shield bell`; the clients alone have `feather cup bridge gem fish sprout spark planet shell lantern kite`. The design excludes `star` and `bell` on purpose | checked | refutes | CHECKED in part: `MockIdentityMarks.java:50`, `components-identity.adoc` § Glyph Set, core `IdentityGlyph.java:25` ff. (read up to `anchor`; core's last names are the leaf's). The operator selected the clients' design set in the run (question 4) |
| L1-2 (major) | Core's mark events carry the subject id and the OLD and NEW LETTERS, not the whole mark; the clients' event catalogue and the mock send the mark object. The spec compared only the event names | checked | refutes | CHECKED: core `IdentityMarkAnnouncer.announce(event, subjectId, oldLetters, newLetters)`; `MockRuntimeEngine.java:5509-5516`; `06-event-catalogue.adoc:61,99` |
| L1-3 (info) | The hues and their order, the tones, the member names, the refusal code and its sentence agree with core | checked | confirms | hues CHECKED on the mock's side only; rest leaf |

**Layer 1 verdict:** findings — 2

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `IdentityMark`, `MockIdentityMarks`, `IdentityLettersRule`, `MockRuntimeEngine`, the terminal's overview, projects and epic lines | yes, but `takenChain` uses `clients`, where core's order and the mock's agree, so it cannot fail for L3-1 (CHECKED) | the merge text says `pm-api` has the mark "and its closed sets"; it has none, colour and glyph are free strings by design of the reader (CHECKED) | checked |
| D2, D3, D4 | see above | yes | `PlanViewScenarioTest` and `WorkChatDialogueTest` are outside the spec, named by the lane and fixed on the operator's selection | checked |

Declared surface against the merge: 28 declared, 113 realized, 86 added, 5 not touched. Most of the 86 are call sites of records that gained a component (the operator chose to remove the short constructors in this pull request).

**Layer 2 verdict:** findings — 1

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 The fallback letters of a one-word name start one position after the FIRST letter; core starts after the SECOND chosen letter (CHECKED on both sides) | `IdentityLettersRule.addOneWord` (`:107-117`); core `IdentityLetters.singleWordCandidates` | project word `core` while CR is taken | the mock proposes CO, core CE; the free pairs of a refusal differ too. Mock only: no shipped client derives letters | major for the web built on it |
| L3-2 The proposal read of an epic never excludes the epic being edited: `otherActiveEpics(projectId, null)` (CHECKED) | `MockRuntimeEngine.handleIdentityMarkProposal` (about `:5417`) | epic _Relay Hardening_ holds RH and `tone:1`; its settings clear the letters and ask for the proposal | another pair and another tone come back, so "clearing the field restores the proposal" cannot work in _Epic settings…_. The candidate route has no parameter for the epic | major |
| L3-3 Fixture epics are held and named by their id, not their title (CHECKED, `:5493`, `:5543`) | `MockRuntimeEngine` | a refusal against a fixture epic | "relay-hardening uses RH" where core names the title | minor |

**Layer 3 not shown by reading:** the red runs and mutation jobs the lane names; the width of a full projects row (below).

**Layer 3 verdict:** findings — 3

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | dependency rules, no new dependency; no generic exceptions; package-info, Javadoc; no Mockito or Hamcrest; no timer waits; contract values literal; no `NOSONAR` | conforms | leaf |
| CLAUDE.md | input test data from `Generators` | deviates | hand-written input in `IdentityMarkScenarioTest`, `IdentityLettersRuleTest` (leaf); in the rule test the literals are the scheme's own examples, so only part of it counts |
| CLAUDE.md | commits end with the `Co-Authored-By: plan-marshall` trailer | deviates | the lane says a session instruction forbade attribution lines |
| spec | split above 100 files | deviates | 113 files, on the operator's selection |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L3-3, the fixture epics' names | minor | `MockRuntimeEngine.java:5493,5543` |
| A full row of the projects listing (mark, favourite, needs, plans, epics, age) comes to about 81 cells by arithmetic; no width test for this view | minor | `ProjectsCommand.printProjectRow` |
| `BeingAddedProject.mark` is never set by the mock | minor | `BeingAddedProject.java:40` |
| Unmarked rows of the project selector are not padded, so ids misalign beside marked ones | info | `ProjectSelector.java:644` |
| Epic mark events are sent outside the lock, so two changes at once could be announced in reverse order | info | `MockRuntimeEngine.java:5514` |
| `components-identity.adoc` still names PLAN-28 as the owner of the places, the fields and the favicon (part CHECKED); its correction is in PLAN-32's spec | info | `:13,23,24,34,76,108` |
| Lane residue: keys typed between a reply appearing and its reader stopping are swallowed in the operator CLI (shown by the lane's experiment); `WorkChatDialogueTest.oWithAWordThatNamesNoTargetIsAMessage` failed once in teardown; no restore act in the mock | info | the landing message § 9 |

## Metrics and Anomalies

- Tokens: `unknown`. The landing facts are formally incomplete (`total_tokens`, `model`, `effort` unknown; the session states `claude-sonnet-5-6` at `high`). A recurrence of Open Defects F, OD 1.
- Duration: not measured.
- Anomalies: the merge queue dropped the pull request once on `WorkChatDialogueTest.heldLineOfferedAsNextFirstLine`, which the lane then fixed; `native-image` failed twice on a refused Maven download.

## Routing and Merge Behavior

- Review: CodeRabbit reviewed `eb03bfb7`; later heads carry the fixes of its findings unreviewed, which the merge rule allows. Re-read 2026-12-23: 0 unresolved threads. `review-gate` reports 0 review-body findings although the lane handled 8: its parser does not read the "· N" titles (the lane's finding, not re-read). Handled count not re-verified.
- CI/merge: main's five workflows green at `cec6bcba` and at `a48da11e` (re-read).
- Halt-answer provenance: not examined; the lane lists 13 operator questions in its § 6.
- Sonar: gate OK at `e50955a3`, 92.7 % coverage and 0.0 % duplication on new code (re-read). The open-issue count is `undecidable` for the tool (the head branch is gone), so the lane's 0 is lane-reported.

## Reconciliation Actions

- [x] row `status` → `shipped`; `pr`, `landing`, `plan_marshall_plan_id` stamped
- [x] epic.md: queue annotation, G18 closed, G20 opened, the flaky-test watch annotated
- [x] PLAN-32 corrected (below); message and pair archived; view regenerated; anchor updated

## Follow-Ups

Routed by the `default` profile and the operator's leftover rule (majors and tests that cannot fail extend a fitting staged plan):

- L3-1 with its test, and L3-2: folded into **PLAN-32 Deliverable 2**, which prefills and restores the proposal and cannot be met without them. No new deliverable (PLAN-32 stays at eight).
- The premises of PLAN-32 the merge made wrong or incomplete (the glyph conflict, "web only", the two events no web store follows, the third mark the mock does not seed, the mapping from the wire to the components): corrected in its spec.
- L1-1 goes to core as `requests/REQ-6-glyph-names-of-the-identity-mark.md`, filed 2026-12-23 on the operator's word as `ui-improvements-orchestrator-006`, core PR #1191 (Open Defects G20).
- L1-2 is no question to core (corrected 2026-12-23 after reading core's ADR `workflow-setup/004`): core announces EVERY accepted change, colour and glyph included, and expects the clients to read the subject again. What the daemon puts on the wire is REQ-5 item 3.
- The reformat pull request #934 is the lane's own and still open.

# Landing Analysis: PLAN-12 — The process designer, analysed in full, and a re-design modelled as boards and decided with the operator

epic: ui-improvements-2
workstream: WS-03
pr: #836 (merge commit `f98fb91f9f6e438c0b1fa08cf7d0a581f210a442`, merged 2026-12-13 22:04:42Z)

> Landing record for one shipped plan. Claude-Code-only plan: no plan directory, no runbook lane, no landing message. The evidence set is the pull request, the merge commit, the
> two files it added or changed, the local boards and screenshots in the main checkout's `.plan/temp/` (`designer-review/`, `designer-redesign/boards/`, git-ignored) and the six inbox messages the
> session filed (`claude-designer-redesign-001..006`; 001 to 005 drained on 2026-12-13 into PLAN-13, PLAN-14, PLAN-15, a held request and four folds; 006 drained at this landing).
> Claims were corroborated against git, the CI abstraction and the code; the pull request body and the messages are the session's own report and are data, not fact.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| 1. Designer running, walk planned | shipped-as-specified | `#walk` (document line 28), a walk list with a "Reached by" column |
| 2. Full analysis (a to e: walk, flow today, findings, tasks, reading, skills) | shipped-modified | `#flow-today` 76, `#findings` 100, `#tasks` 154, `#reading` 177, `#skills` 209; 33 findings DE-01..33 (14 major, 19 minor); the walk table carries no per-state verdict column, so W06 to W08 are covered only through DE-07 and W17, W22 and P07 carry neither a finding nor an "ok" |
| 3. Alternatives as boards, rated | shipped-as-specified | `#alternatives` 225: four alternatives A to D, rated; the boards stay local by design |
| 4. Decisions with the operator | shipped-as-specified | `#decisions` 251: OP-1..OP-7b, dated |
| 5. The agreed design, document changes, what was not looked at | shipped-modified | `#agreed` 273, `#doc-changes` 516, `#not-looked-at` 554; the findings table has no "files it would touch" column that the What clause lists (the Done-when asks for ids only) |
| 6. Findings to the orchestrator, pull request | shipped-modified | six messages (001..005 filed before the merge, 006 the addendum the pull request review caused); clusters DR-1..DR-4 at `#clusters` 531; `#agreed-keys` (keyboard, pointer, touch) is in no cluster row; the pull request changes two files only, no `pm-web-app`, `pm-api` or `pm-web-e2e` file |

## Three-Layer Analysis

Read by two read-only leaves (`execution-context-level-3`, `orchestrator.analyze`): the first on 2026-12-13 against the pull request head `96569870` at staging time of PLAN-13 to PLAN-15 (33 ids, counts, clusters, decisions and every code claim), the second at this landing against the merge commit, restricted to the 17-insertion, 9-deletion delta the pull request review caused plus the spec's deliverables. Reason for the dispatch: reading a 561-line document against the code and the AST it describes is the depth the dispatch rule exists for. The orchestrator re-read the load-bearing points at their `file:line` (marked "re-read").

- **Verdict:** layer 1 consistent (no premise contradicted); layer 2 findings (4 minor); layer 3 findings (1 minor wording, 2 points not shown by reading).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 | The spec's data premises hold on main: the structure gives no target and no line, entries are names, so an edge-drawing alternative needs core | checked | confirms | `client.ts:1540-1545` (re-read), `WorkflowValidationResult.java` `Structure` / `StructureState` |
| L1-2 | The spec names PLAN-8 to PLAN-11 as owners of PLAN-1's findings; the document sends DE-33 to PLAN-7 | checked | confirms | the spec's verify-first clause allows it; no contradiction |
| L1-3 | The mock's designer scenario serves `done (success)` while the Javadoc example of the real answer is `done → finalize.review`: the document does not say the two differ | checked | none | recorded as a HYPOTHESIS in PLAN-13's Claim Labels |

**Layer 1 verdict:** consistent; 1 point carried as a hypothesis.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|-----------|--------------------|----------------------------------|---------|
| D2 | document `#walk`, `#findings` | none (document) | the walk table has no verdict column; W17, W22, P07 carry neither finding nor "ok"; W04 is "not reachable" | checked, refutes |
| D5 | document `#findings` | none | the findings table has no "files it would touch" column | checked, refutes |
| D6 | document `#clusters` 543-547 | none | `#agreed-keys` (362-381) is in no cluster row; DR-1 names "the keys of agreed-texts" (the text keys), not the keyboard model; `#agreed-new` only as "the two icons" and the route | checked, refutes |
| D6 | document 346-349 | none | the closing sentence "A finding is marked on the state whose range holds its line" states the target next to today's first-line behaviour without a "target" label (today a finding marks a state on its FIRST line only, `ProcessDesigner.svelte:328-331` and `1474-1476`, re-read) | checked, refutes |

Mechanical checks that hold (read by the leaf, bytes of the merge commit): the delta is internally consistent (`#agreed-flow` 338-349, `#agreed-outline` 383-393 and the DR-1 and DR-4 cells 543-546 agree, no section still says the old split); every `<<anchor>>` resolves (26 `[#id]` anchors, none duplicated); all 12 tables open and close with a consistent column count; `git diff --check` on both files is silent (no trailing space, no CR, no tab at the start of a line); the README row points at a file that exists; "18 keys" is conditioned on a state at most three states from the cursor and the document says so.

**Layer 2 verdict:** findings — 4 (all minor; the document is complete as to its findings and decisions, incomplete as to bookkeeping)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `designer-redesign-2026-12.adoc:346-349` against lines 118, 195, 334 | a reader takes the closing sentence as existing behaviour | wording only: the document elsewhere (DE-09, the PDA row) states first-line-only as today | minor |
| L3-2 | `ProcessDesigner.svelte:226-229` | a state declared with another keyword than `state`, or an id that is a prefix of an earlier line's id (`a` and `a.b`, `\b` matches before `.`) | the first-line lookup would find no range or the wrong one; the document lists no test for it | minor, `not_shown_by_reading` (the DSL grammar was not read) |

Confirmed by reading (re-read by the orchestrator where marked): the first-line lookup reads only the id from the structure and no outcome or binding from the text (`ProcessDesigner.svelte:221-237`, re-read); the structure's `entries` are names only and `StructureState` carries `id, kind, outcomes, calls` with no target and no line; core's AST holds `entryBindings` and `SourceLocation` (`pm-workflow/.../WorkflowDefinition.java:67`, `SourceLocation.java:20`, in the `pm-mcp-core` checkout; the merged document does not claim it).

**Layer 3 not shown by reading:** the cursor-to-node lookup (`activeStateId`, `selectState`); whether the real daemon's outcome string carries the target; the keystroke counts (18, 24, 45) and the 12-act figure; the boards, the screenshots and the contrast table; Asciidoctor's treatment of the literal `{unit}`, `{from}`, `{state}` placeholders; whether DE-09's range marking, the follow keys, `F6` and `Alt`+`O` work as written (specified, not built).

**Layer 3 verdict:** findings — 2 (minor); not shown by reading — 6

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `CLAUDE.md` § Git Workflow | commits end with the plan-marshall trailer | conforms | merge commit message |
| spec Standing Constraints | looking and drawing, not building: no `pm-web-app`, `pm-api` or `pm-web-e2e` file changed | conforms | the pull request's two files |
| spec Standing Constraints | nothing off the machine: boards and screenshots stay local | conforms | the document names local paths; no upload in the pull request |
| `pm-documents:ref-asciidoc` | well-formed tables and anchors, trailing whitespace | conforms | the checks above; the checker run itself is not shown by reading (the pull request body states 0 warnings and the four header-attribute errors the folder shares) |

## Minors kept here (no deliverable)

Per the standing rule for leftovers (`epic.md` § Decisions, 2026-12-13): minors and infos stay in this record; the document is a December 2026 review and is not edited in place by a plan.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L2 walk table has no verdict column; three rows without finding or "ok" | minor | `designer-redesign-2026-12.adoc:28-74` |
| L2 no "files it would touch" column | minor | `designer-redesign-2026-12.adoc:106-143` |
| L2 `#agreed-keys` is in no cluster row (the keyboard model is carried by PLAN-13 to PLAN-15 through their own Done-whens, not through a cluster message) | minor | `designer-redesign-2026-12.adoc:362-381`, `543-547` |
| L3-1 range marking not labelled as the target | minor | `designer-redesign-2026-12.adoc:346-349` |
| L3-2 first-line regex edge | minor, not settled | `ProcessDesigner.svelte:226-229` |
| `DR-4),` sits alone on a short source line | info | `designer-redesign-2026-12.adoc:340` |

## Metrics and Anomalies

- Tokens: `unknown` (a direct Claude Code session; the harness measured none and none is guessed)
- Duration: not recorded (a direct session)
- Anomalies: the pull request review found two gaps in the split between the first step and the whole rail (the lookup of a state's first line needs no field of core; the links to a target state and to an entry's bound state do) and the session corrected the document and filed message 006; the first fault was a cut in the original DR-1 and DR-4 messages, not a wrong claim.

## Routing and Merge Behavior

- Review: the pull request carried the operator's word to merge ("Merge only on the operator's word"); the operator reported it landed. The review-gate numbers were not re-read (documentation only).
- CI/merge: merged through the queue into `main` as `f98fb91f`; checks were green; the remote head branch `docs/designer-redesign-review` and the session worktree `12-designer-redesign-review` were removed by the operator after the merge (checked 2026-12-13: no such remote branch, no such worktree); the local branch `feature/12-designer-redesign-review` (the worktree's own branch) is still present.
- Sonar: `sonar_open_new_issues=n/a` (no code).
- Surface collisions: none. The plan changed no source.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-12 --status shipped`
- [x] row `pr` stamped — `orchestrator queue --set-row PLAN-12 --field pr --value 836`
- [x] row `landing` stamped — `orchestrator queue --set-row PLAN-12 --field landing --value landings/PLAN-12.md`
- [x] row `plan_marshall_plan_id` — not stamped: a Claude-Code-only plan has none
- [x] message `006` drained: corrections carried into PLAN-13 (outline links, first-line lookup, target label, hypothesis) and into `requests/REQ-1-core-flow-fields.md` (entries' bound state and line)
- [x] epic.md narrative reconciled against the queue rows
- [x] the leftover rule applied (see Follow-Ups)
- [x] resume anchor updated in `resume_anchor.md`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing applied: the epic's plan profile is `default`; the standing rule for leftovers of 2026-12-13 decides. No finding is a major, a false claim or a cannot-fail test, so none becomes a deliverable.

- **Message 006 (the review's correction)** → **PLAN-13 Deliverables 2 and 3** (staged, same surface): outcomes as words and entries by name without a link, `Enter` on a call's link only; the first-line lookup kept; range marking labelled as this plan's change; the Done-when of D2 now asserts that an outcome and an entry carry no link. **REQ-1** item 1 gains the entry's bound state and its binding line. No new deliverable, no new surface (`corpus surfaces` re-run).
- **L1-3, the mock's outcome string against the real one** → a HYPOTHESIS with verify-at-outline in PLAN-13's Claim Labels; the outline test must pass with both shapes.
- **L3-2, the first-line regex edge** → not settled by reading; PLAN-13's lookup is the unchanged one, so the edge is not this plan's change. Kept here.
- Layer-1 to layer-3 minors and infos: kept above, no plan.

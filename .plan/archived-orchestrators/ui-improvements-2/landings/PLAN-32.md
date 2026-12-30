# Landing Analysis: PLAN-32 — The identity marks in the web app

epic: ui-improvements-2
workstream: WS-03
pr: #944 (merge commit `13ac091b`, 98 files, +10068 −192), merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-23 (the operator: "analyze, land and emit"), from the inbox message `rb-32-identity-marks-in-the-web-001` (kind `landing`; a lead, checked against git, CI and the merged code) and one read-only three-layer leaf. Points marked CHECKED were re-read by the orchestrator at `13ac091b`; everything else is leaf-only.

## Deliverable Fidelity vs Spec

The lane counts 6 of 8 deliverables done and names the two clauses that are not met; the reading agrees with both the count and the reasons.

| Deliverable (spec) | Verdict | Evidence (leaf) |
|--------------------|---------|----------|
| D1 — the marks where projects and epics are named | shipped-as-specified | `SubjectMark` in the named places; in decisions, reports and cleanup it stands in the group head |
| D2 — the operator chooses | shipped-partial | all but "sees both marks in the overview": the mock's overview lists no epic started in the run (`startedEpics` feeds the mark check and Find only, CHECKED by `git grep`), and the spec forbade the change |
| D3 — the wait's text, the compact row, the bound of the list | shipped-as-specified | the tests read the CSS source; only a browser shows the layout |
| D4 — the rows of a decision, the act words | shipped-partial | the served title is not built: the needs-operator item carries none (owner question) |
| D5 — closed lists, decorative form, ring | shipped-as-specified | `EpicMark.test.ts`, `ProjectMark.test.ts` |
| D6 — project names, the store title, the quiet focus | shipped-as-specified | unit tests; the ring end-to-end only |
| D7 — the designer's untested code, the unit code's ellipsis | shipped-as-specified | five unit tests, one end-to-end |
| D8 — the follow-up names its entry | shipped-as-specified | store, notice and card tests with literals |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf for this landing — reason: 98 files and eight deliverables.
- **Verdict:** layer 1 two clauses that could not be met under the spec's own bounds; layer 2 one false test title; layer 3 minors only. No blocker, no major in the change; one major across repositories that was already filed (the glyph names).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 | D2's end-to-end clause cannot be met while the spec forbids the mock change it needs | checked | unsatisfiable clause | the orchestrator's authoring error |
| L1-2 | D4 asks for a row with a served title and forbids inventing the field | checked | unsatisfiable clause | the same |
| L1-3 (info) | the epic's start goes through the entry's `create` link, which has no `mark`, so the web writes twice | leaf | contract gap | REQ-7 |

**Layer 1 verdict:** findings — 2

### Layer 2 — Implemented

- L2-1 (CHECKED, false claim): `pm-web-e2e/tests/identity-marks.spec.js:128` says "draws both marks in the overview"; its body reads the epic in Find.
- L2-2 (the message is incomplete): the web offers 24 glyphs, core refuses 11 of them; choosing one ends in "The mark could not be saved." without a reason. Already REQ-6 (core #1191), a gate before real use.
- The PR body says 61 texts, the message and the test say 62; 62 is right.

**Layer 2 verdict:** findings — 2

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 The hint of an epic's colour is false from the seventh epic on (CHECKED) | `common.en.properties:577`, `de` alike | six active epics | "the first tone no active epic of the project uses", all six are used | minor, false claim |
| L3-2 The mock lets a checkout that is being added overwrite an enrolled project's mark | `MockRuntimeEngine.java:5533`, called at `:5804` | a checkout whose folder has the name of an enrolled project | the mock hides a client error | minor |
| L3-3 The setup step is sent although the view was left while the proposal was pending (CHECKED: the guard compares the project only) | `ProjectOnboardingView.svelte:280-310` | Next, then away before the proposal answers | the step is posted | minor |
| L3-4 A pinned project's ended work is not read again (CHECKED: the other branch reads it) | `OverviewView.svelte:556-590` | a mark event with Ended work open | old marks there | minor |
| L3-5 Reads of the explorer without an order; the proposal not read again when a neighbour takes the pair; a silent failure of the proposal on a held mark; no retry of a failed context read | `ProjectExplorerView.svelte:242-254`, `IdentityMarkChoice.svelte:206-257`, `IdentityMarkField.svelte` | as named | an old mark, a refused save, no tones | minor |

**Layer 3 not shown by reading:** the compact rows, the bound of the list, the ring, the tab icon after a change of theme, the races.

**Layer 3 verdict:** findings — 5

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | `svelte/store` kept, no dependency, no raw HTML sink, no timer wait | conforms | leaf, in the parts read |
| CLAUDE.md | `Co-Authored-By` trailer | deviates | the lane says a session instruction forbade it |

## Minors kept here (no deliverable)

L3-3 to L3-5; `UpLink.svelte` and four other places still draw the kind's icon beside a trail that shows the mark; the tab icon always draws letters although the scheme says a glyph replaces them everywhere; `BeingAddedProject.mark` is typed and never read; the "started" step can show late (HYPOTHESIS); the mock has no handler for `/api/v1/projects/{id}/onboarding/step`; the mock proposes a tone for an unmarked project.

## Metrics and Anomalies

- Tokens: `unknown` (Open Defects F, OD 1). Model `claude-fable-5-2`, effort `high`.

## Routing and Merge Behavior

- Review: 27 of 27 review threads resolved (re-read); the last CodeRabbit review is of `97e9f888`.
- CI/merge: main's five workflows green at `13ac091b` (re-read).
- Sonar: `undecidable` for the tool (the head branch is gone); the lane's 0 is lane-reported.

## Follow-Ups

- D2's open clause, L2-1, L3-1, L3-2: PLAN-35 Deliverable 4.
- D4's title, the `create` link's mark, a version on mark writes: `requests/REQ-7-contract-points-of-the-december-landings.md` (filed 2026-12-24, the version was answered by core's ADR and is not asked).
- PLAN-3's anchors moved (noted in its spec).

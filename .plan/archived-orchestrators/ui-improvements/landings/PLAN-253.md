# Landing Analysis: PLAN-253 — documents reconciled after three landings

epic: ui-improvements
workstream: WS-05
pr: #807 (merge commit `69824b160e6ad07a9b42d17f418f8122e2aa6e0b`, on `main`)

> Landing record for one shipped plan. Written by the `analyze` verb from the lane's inbox message
> `rb-253-documents-reconciled-after-three-landings-001.md` (a lead, not a fact), corroborated against git, the
> pull request read through the CI abstraction, and a read-only three-layer leaf. Read 2026-12-10 ~18:00 UTC.
> No build, no test run, no validator run: what only a run could show is `not shown by reading`.

## Deliverable Fidelity vs Spec

Documents only, 5 deliverables, evidence order `none` throughout. `git show --stat 69824b16` lists **30 files, all under
`doc/`, 337 insertions, 227 deletions** (the message and the PR body say 29). The facts block says
`deliverables_done=4` of 5, and that is consistent with section 1 of the message: the unmet one is D1.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 proposal status lines and records agree | shipped-modified, one Done-when unmet and reported | The lead tallies recount: work-views 8 pass / 5 not verified / 5 fail over 18 verdict cells, design-system 4/3/1 over 8, onboarding 13/7/1/18 over 39 use cases, `use-cases/analysis.adoc:227` totals 13/7/1/18 over 32 rows. No `18 conforms`. `CC-P-03` and `VD-P-04` read `done` while the cited records still grade `fail` at `b818009e`; both lines say so (`visual-design/proposals.adoc:104`) — the spec's What asks for exactly that, its Done-when (a proposal agrees with the record) cannot. Reported by the lane as not met as written; honest. Surface widened to four files the spec does not name (below). |
| D2 web design documents say only what is built | shipped-as-specified | No `Eighteen`; 29 `AGREED` + 22 `FINAL` over 52 documents (recount); `transcribe_browser` only in `AGREED` documents; `[#conventions]` at `doc/design/README.adoc:14`; `IconButton` and `RowMenu` sentences match `IconButton.svelte` and `ActMenu`. |
| D3 no plan ids in the web design documents | shipped-as-specified | `git grep PLAN-[0-9] doc/design` at `69824b16` is empty and the diff adds none. The premise (the README states the rule) is refuted — see layer 1. |
| D4 terminal design documents and one check | shipped-as-specified | `04-console.adoc:182` matches `PmConsole.java:400-401,737`; `#full-screen` xref resolves; `14-transcripts-decisions.adoc` and `shared/decisions.adoc` match `WorkChatDialogue`/`AnswerCommand` and the properties keys; `CLI-VD-V-02` wording matches `RawEscapeGuardTest` and `TuiKeyRegistry.java:124-125`. |
| D5 ADR 003 and bundle manifest cite what they claim | shipped-as-specified | Every Codex, WorkOS and MojoAuth statement carries a URL with `read 2026-12-10` or `not read`; no `re-read on 2026-12-09`. The Gemini-to-Antigravity premise had already drifted (the line says `primary page not read`), so no edit was owed. Whether the pages were fetched that day and say what is attributed is `not shown by reading`. |

## Three-Layer Analysis

Read by one read-only leaf (`execution-context-level-3`, resolved on the `orchestrator.analyze` surface, 26 findings,
7 conformance rows). The orchestrator re-read the `checked` points at their `file:line` at `69824b16`: the
README conventions list (`doc/design/README.adoc:14-24`), `verify-web-onboarding.adoc:14,191,289,297,330`,
`OverviewView.svelte:1065-1076`, `chat.adoc:359`, `interaction-affordances.adoc:126`, `needs-and-find.adoc:17,88-92`,
`components.adoc:194`, `StartView.svelte:1559-1566`, `FixtureConsistencyTest.java:294-322`, `02-bundle-manifest.adoc:333-337`
and the 30-file count, plus a grep of which views import the chat (`DecisionView`, `EpicView`, `PlanView`, `StartView`)
and the `ConfirmDialog` of the unenrol (`ProjectExplorerView.svelte:1686-1698`, no `typedName`). Every one held. Not re-read
by the orchestrator, therefore kept as the leaf's reading: the `running-work.json` plan and epic counts, the
`ProjectWorkLevel.java:194` read and the `Chat.svelte:348-363` fallback.

- **Dispatch:** one read-only leaf per landing — reason: every full ship is read on three layers by its own leaf, so one
  landing's read shares no context with another's.
- **Verdict:** layer 1 findings — 4 minor, none persisted; layer 2 findings — 1 major, 4 minor; layer 3 findings — 6 minor
  (none major, none blocker).

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | D3 premise "the README states the design carries no plan ids" | checked | refutes | `doc/design/README.adoc:14-24` (the conventions list has no such rule; `git log -S` finds no commit) |
| L1-2 | D1 premise "the fixture is consistent" | checked | refutes | `FixtureConsistencyTest.java:294-322` (`assertCleanupAgrees` sums `plans_count` and the other counts and never compares the listed items; the summary says 12 plans over 3 items) |
| L1-3 | D1 Done-when "a proposal's `Status::` agrees with the verdict in the record it cites" can be met | checked | refutes | spec D1: its What sets `CC-P-03` and `VD-P-04` from the code while the records keep `fail`; also "five proposal checks" names seven |
| L1-4 | D3 Done-when `grep -v "...quoted\|history"` is sound | checked | refutes | spec D3: the filter drops any hit on a line containing `history` (e.g. `history.state`), so a plan id could hide; the lane used a plain grep, no harm |
| L1-5 | D5 premise of an unsupported Gemini-to-Antigravity mapping at `:339` | checked | refutes | `02-bundle-manifest.adoc:335` already says `primary page not read` |
| L1-6 | D2 premises hold (19 names under `Eighteen`, 26 + 25 Status lines) | checked | confirms | `doc/design/web-app/README.adoc:507` |

L1-1 and L1-2 are the two refutations the lane recorded; the leaf and the re-read agree. No finding names a labelled claim of
the spec's `## Claim Labels` section (all nine `OBSERVED` claims already carry `corroborated` and are not contradicted;
the `HYPOTHESIS` carries no verdict and the leaf returned no layer-1 finding on it), so **no verdict is persisted** by
`corpus set-verdict`. The spec leaves the live queue with this landing, so no spec text is corrected.

**Layer 1 verdict:** findings — 4 (all minor, all authoring faults of the spec, none changes what was built)

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | the records and proposals listed above | a recount of the verdict cells; `grep "18 conforms"` | four changed files outside the 26-path Expected Surface (below); "29 files" is 30; the narrative omits the per-line old and new `Status::` the spec's landing-message rule requires (only the two unmet lines are named); `total_tokens` and `plugin_version` unknown | checked |
| D2 | `doc/design/web-app/README.adoc:507`, `components.adoc` | recount of `Status:` lines | none | checked |
| D3 | `git grep` at `69824b16` | grep | none | checked |
| D4 | `04-console.adoc`, `14-transcripts-decisions.adoc`, `shared/decisions.adoc` | xref and anchor resolution | none | checked |
| D5 | `doc/adr/003-…`, `02-bundle-manifest.adoc` | grep for the dated reads | none | not_shown_by_reading (the fetches) |

- **L2-1 (major)** `verify-web-onboarding.adoc:289` still says "Two rows stay `partial`, and the rule that separates them …"
  while the same file grades `harness.none` `pass` (`:191`), `UC-ONB-4` `not verified` (`:297`) and the matrix carries no
  `partial` `UC-ONB` row; the lane extended the counting rule into this record and left the text it retracted. A later
  verification would trust a defect this plan removed. Re-read: the line, `:191` and `:297` say what the leaf reports.
- **L2-2 (minor)** `verify-web-onboarding.adoc:330` keeps "the messages are `rb-71-…-001` and `-002`" although only one check
  (`UC-V-02`) now fails and `:14` routes `-001` only; the "same message records them" for `UC-V-05` has no message.
- **L2-3 (minor)** four changed files sit outside the declared Expected Surface: `doc/claude_review/README.adoc` (tally
  19/9/1/10 to 13/7/1/18, implied by "recount the tallies" but unnamed), `verify-web-onboarding.adoc` (the rule extended
  past the two records the spec names), `verify-web-texts.adoc` (only the `:430-435` cite) and
  `visual-design/verification.adoc` (see L2-4). The spec under-declared its surface; no collision followed (no plan was in
  flight on those files).
- **L2-4 (minor)** `visual-design/verification.adoc` `VD-V-04` was widened after the verdict so that the record's `not
  verified` fits (a mascot clause with a dated note, sitting inside the `Where` cell). The spec said no check is re-run and no
  Done-when asks for it; the lane named it in the PR comment disposition, not in the message's deliverable section.
- **L2-5 (minor)** the narrative's "29 files" and the `Status::` omission above.

**Layer 2 verdict:** findings — 5 (1 major, 4 minor)

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `verify-web-work-views.adoc:181` | the epic head count is cited at `OverviewView.svelte:1065-1070` and the label at `:1584` | the cites are off: the count is `getEpicRunningCount` at `:1071-1076` (it returns every plan drawn for the epic), the label is drawn at `:1589-1592`; the design cite is a workstream header, not the epic head | minor |
| L3-2 | `doc/design/web-app/components.adoc:194` | "`StartView.svelte` disables _Abandon_ while a Sources request is pending" | `StartView.svelte:1561-1565` uses `disabled: busy`, and `busy` is set during every act, create and decomposition (`:623,878,939,977`): the sentence is narrower than the code | minor |
| L3-3 | `doc/design/web-app/interaction-affordances.adoc:126` | "unenrolling a project takes it on when the project rows are rebuilt" | the rows are built and `ProjectExplorerView.svelte:1686-1698` passes no `typedName`; the plan id was cut and the future claim left, unsupported | minor |
| L3-4 | `doc/design/web-app/chat.adoc:359` | the plan ids were replaced by a view list "decisions, running work, the start, the plan, the epic, the projects and the reports" | only `DecisionView`, `EpicView`, `PlanView` and `StartView` import the chat; the list is invented | minor |
| L3-5 | `doc/design/web-app/needs-and-find.adoc:17,90` | "that assumption stands confirmed here" and the heading `What the Staged Plans Rely On` | the antecedent was cut with the plan id; the heading names staged plans over a table now headed `View`; `navigation.adoc:385` keeps "re-scoped before it is built" | minor |
| L3-6 | `doc/specification/…`, ADR 003 | the Codex `Auto` preset, the WorkOS and MojoAuth statements | the URLs and the date are stated; that the pages were fetched that day and say it is `not shown by reading` | info |

**Layer 3 not shown by reading:**
- L3-7: `CC-V-08`'s `fail` on the freed size rests on how the page renders the fixture pair (the fixture is 12 plans over 3
  items of two projects; `projects_count` 1 over 2 project items — read at `FixtureConsistencyTest.java` and the fixture), which
  only a run of the page can show; the spec said `fail` only on a measurement.
- The validator counts before and after (the lane's claim) and every statement about a vendor page.

The code-defect claim of the lane that "the overview counts a paused plan as running" **holds**: `getEpicRunningCount`
(`OverviewView.svelte:1071-1076`) returns every plan drawn for the epic; `running-work.json` carries `relay-metrics` paused
under `relay-hardening` with `running_plans_count` 1, so the web app shows 2 and the terminal (`ProjectWorkLevel.java:194`) 1.
That is a code defect a document records, not fixed here (documents only), and it stays open (Open Defect 32).

**Layer 3 verdict:** findings — 6 minor (none blocker, none major); not shown by reading — 2

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| spec Standing Constraints | documents only; nothing outside `doc/` | conforms | all 30 changed paths start with `doc/` |
| spec Expected Surface | changed files are the 26 listed paths | deviates | four extra files (L2-3) |
| spec D3 / lane rule | `doc/design` carries no plan ids | conforms | `git grep PLAN-[0-9] doc/design` at `69824b16` is empty; the README never stated the rule (L1-1) |
| CLAUDE.md doc rules | documents state what the code does; no statement the code does not support | deviates | L3-3, L3-4, L3-5 and L2-1 |
| spec D1 counting rule | rule stated once per record; tallies equal a recount | conforms | the recounts above; the rule is restated in the work-views matrix section and in the onboarding record, so "once" is loose |
| spec D4 | every xref and anchor added or changed resolves | conforms | `#conventions`, `#full-screen`, `t-decision-chat/waiver/setup` exist; the validator counts before = after are the lane's claim, not shown by reading |
| CLAUDE.md Git Workflow | commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>` | conforms | the squash message of `69824b16` carries it |

## Minors kept here (no deliverable)

Which severities stay in this record is the epic's profile's decision: the `default` plan profile
(`standards/plan-profiles/default.md`, Handling leftovers) keeps minors and infos in the landing record and chases none
separately.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 .. L1-4 (spec authoring faults) | minor | spec only; the spec is archived with the plan |
| L2-2 stale message names | minor | `verify-web-onboarding.adoc:330` |
| L2-3, L2-4, L2-5 surface, widened check, "29 files" | minor | see layer 2 |
| L3-1 off cites | minor | `verify-web-work-views.adoc:181` |
| L3-2 narrow sentence | minor | `components.adoc:194` |
| L3-3 unsupported future claim | minor | `interaction-affordances.adoc:126` |
| L3-4 invented view list | minor | `chat.adoc:359` |
| L3-5 dangling reference | minor | `needs-and-find.adoc:17,90` |
| L3-6 vendor pages | info | ADR 003 |

## Metrics and Anomalies

- Tokens: `unknown` (the harness measured none; recorded as unobserved, not as 0). `plugin_version` `unknown`; harness
  `opencode`, model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2266`.
- Duration: not stated by the message.
- Anomalies: `self-review:budget-exhausted` after four rounds (the fourth on the operator's word; its three items closed
  after the round and checked by the lane's own re-read); a full `verify` hit two explicit bounds (900 s, 1800 s) under load
  and was green at 3600 s in 153 s; `OverviewFullScreenTest.shouldFilterAndClearWithEsc` failed once on the merged head and
  passed in isolation and on `origin/main` (recorded, not explained, and not this plan's: documents only); `build-classify`
  answered `buildable` because the CI delegates its footprint rule, so the gate ran for a documents-only change. Gate runs
  on six heads, 142-311 s, 6119 then 6139 tests.

## Routing and Merge Behavior

- Review: CodeRabbit required, `quota_limited`; refused twice on quota, re-triggered after each 90-minute window, one
  `@coderabbitai full review`; reviewed `ab168eac`, `801469a1`, `1387cc31`; Sourcery approved four times with no finding.
  Twelve plus four plus two findings and one body finding.
  **Re-read at 2026-12-10T18:02Z** with `runbook_lane review-gate --pr-number 807`:
  `unresolved_review_threads` 0 (the landing says 0: the same), `review_body_findings_total` 1 (the landing says 1: the same).
  `review_body_findings_handled` — the landing says 1; the gate reports 0 `undisposed` (`coderabbit/additional-1`). The number
  counts dispositions that live in the run's progress file, and `.plan/temp/rb-253-…/progress.md` carries no `finding:` line
  (it is readable but holds none), so the figure is **not re-verified**, not a difference. The declined body finding (derive
  the status list at build time, `web-app/README.adoc:507`) is described in the message with a reason; no record of the
  disposition is on the provider.
- CI/merge: squash merge through the merge queue as `69824b16`; every gate green on the merge head; the GitHub CLI answered
  `Not authenticated` once during the merge and the operator re-authenticated (message section 6). `cleanup_owed=false`
  holds: no remote branch `chore/253-*`, no local branch, no worktree.
- Sonar: `sonar_open_new_issues` `unknown` — documents only, CI skips `build` and `sonar-build`; the spec said so and
  `unknown` is the answer, never `0`. Not re-read.
- Collisions: none observed; PLAN-63 and PLAN-254 touched neighbouring documents and merged first.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-253 --status shipped`
- [x] row `pr` stamped — `#807`
- [x] row `landing` stamped — `landings/PLAN-253.md`
- [x] row `plan_marshall_plan_id` already stamped — `rb-253-documents-reconciled-after-three-landings`
- [x] epic.md narrative reconciled: the decision entry, Open Defects 21, 22, 24, 25, 26, 27 re-pointed to what landed, the new Open Defect 32 for this landing (layer 2 major, layer 3 minors, the code defect, the incomplete landing facts)
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

Routed by the `default` plan profile (`standards/plan-profiles/default.md`, Handling leftovers and Creating plans):
nothing becomes a plan without the operator's word.

- **L2-1 (major, `verify-web-onboarding.adoc:289` and its twin `:330`)** — recorded as Open Defect 32 and reported to the
  operator in the same turn. It is small and local to one record; options for the operator: fold into the next documents
  plan, or stage a one-deliverable plan. Not staged.
- **The code defect** (the overview counts a paused plan as running: web 2, terminal 1) — Open Defect 32, no owner.
- **L3-2 to L3-5** — minors, stay here; the four documents are small enough to be corrected with L2-1 if a plan is staged.
- **The incomplete landing** — `total_tokens`, `plugin_version` and `sonar_open_new_issues` are `unknown` (`complete: false`
  by the completeness check); recorded in Open Defect 32. `sonar_open_new_issues=unknown` is the spec's own answer for a
  documents-only change and is not a defect of the lane.
- **Spec authoring faults L1-3, L1-4** — the "five proposal checks" count and the `grep -v` filter: nothing to correct, the
  spec leaves the live corpus with this plan; the next documents plan's author should not copy them.

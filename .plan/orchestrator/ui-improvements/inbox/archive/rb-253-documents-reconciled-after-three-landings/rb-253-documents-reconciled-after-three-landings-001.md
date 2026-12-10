envelope_version=1
sender_type=plan
sender_id=rb-253-documents-reconciled-after-three-landings
epic=ui-improvements
kind=landing
created=2026-12-10T17:49:25Z

```landing-facts
schema=landing-facts/1
plan_id=rb-253-documents-reconciled-after-three-landings
epic=ui-improvements
pr=#807
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

guard: none on this harness (unenforced)

# Landing: PLAN-253 — documents reconciled after three landings

Merged as PR #807, merge commit `69824b16`. Branch `chore/253-documents-reconciled-after-three-landings`,
29 files, all under `doc/`. The spec was read from the ledger worktree (`spec_source=ledger_worktree`), no
`spec_differ` marker.

## 1. Deliverables

Every Done-when carries `order: none` — the spec's Standing Constraint ("Order of evidence. All deliverables
are documents: `none`") — so no failing run exists or is claimed anywhere in this plan.

**D1 — the proposal status lines and the verification records agree.**
- *No `fail` for `UC-V-08` in `use-cases/proposals.adoc`; no "18 conforms" in the design-system record* — met.
  Grep: one `not verified` line; the design-system record reads 13 `conforms` / 7 `partial` / 1 `missing` / 18
  `not verified`.
- *Each of the five proposal checks agrees with the record it cites* — **not met as written**, for two lines.
  Twelve of fourteen agree. `CC-P-03` and `VD-P-04` read `done` where `verify-web-texts.adoc` and
  `verify-web-work-views.adoc` still carry `fail` in the verdict cell at `b818009e`; both lines, and both
  records' notes, say the fail is a fact of that commit that the head no longer shows. That is the reading the
  spec's own What asks for, but it is not the letter of the Done-when, so it is reported as written.
- *Counting rule once per record, tally equals table, matrix totals equal the population* — met. Work-views
  8 `pass` / 5 `not verified` / 5 `fail` over its 18 verdict cells; design-system 4 / 3 / 1 over 8; onboarding
  13 / 7 / 1 / 18 over the same 39 use cases, with its own tables tallied (3 checks: 1 pass / 1 fail / 1 not
  verified; 11 screens: 8 pass / 3 not verified); matrix 13 / 7 / 1 / 18 over 39 use cases in 32 rows.
- *Every named file passes `asciidoc validate` and `verify-links`* — met under the spec's own exception: the
  four proposal files keep their pre-existing `missing_header` errors (4 each) and the design documents their
  own; before = after on every changed file, and no intra-repository link or anchor is broken.

**D2 — the web design documents say only what is built.** All four Done-whens met. No "Eighteen"; 29 `AGREED` +
22 `FINAL` over the 52 documents, the figures the closure section states; `transcribe_browser` only in `AGREED`
documents; `#conventions` resolves; `doc/design` 82 files / 164 errors / 12 warnings before and after.

**D3 — the web design documents carry no plan ids.** Both met: `grep -rn "PLAN-[0-9]" doc/design` returns
nothing, and no document's open part moved.

**D4 — the terminal design documents and one check say what the code does.** All four met. No "no decision
chat" and no `iPad` sentence naming a channel for the terminal; the only `#overview` xref now points at
`#full-screen` and every intra-repository link and anchor resolves; `CLI-VD-V-02` reads with its exemptions
named and dated; no new error or warning.

**D5 — ADR 003 and the bundle manifest cite what they claim.** All met. A URL with its read date per page
(2026-12-10 for the Codex pages and the two step-up posts), `not read` for Cursor and Antigravity; no
"re-read on 2026-12-09"; ADR 5 errors / 19 warnings before and after, manifest 0/0.

**Per-head tests.** Documents only, so no `module-tests` or `test-compile` ran for a head: the gate canonical
is the project's `verify -Ppre-commit`, and it ran on `9f20dd1f`, `686e8a95`, `2914fbb0`, `801469a1`,
`1387cc31` and `8136e445`. The Test evidence section of the PR body carries the same per-Done-when table.

## 2. Personas and skills

`persona-documenter` for all five deliverables, with `pm-documents:ref-asciidoc` and
`pm-documents:ref-documentation` as the declared domain skills — the spec declares them per deliverable, and
`resolve` confirmed they exist. `persona-code-reviewer` was applied to every self-review round and to every
PR comment. No skill was added for surface drift.

## 3. Hypotheses

- *The matrix rows `UC-PLN-4`, `UC-PLN-2` and `UC-PRJ-1` say `conforms` on evidence that leaves a named clause
  unmeasured* — **confirmed**: `verify-web-work-views.adoc` leaves the ended-work chat `not verified`
  (`UC-V-08`), the own-words answer unexercised (`UC-V-07`), and the terminal step and 20 s gate `not verified`
  (`UC-V-10`). The same reading held for `UC-CTL-1`, `UC-CTL-3`, `UC-ONB-5`, `UC-ONB-9` and `UC-ONB-10`.
- *`doc/design/README.adoc` states that the design carries no plan ids* (D3's premise) — **refuted**: the
  Conventions list has no such rule and `git log -S "no plan ids"` on that file finds no commit. The ids are
  removed all the same, because the spec asks for it; recorded here as the refutation the spec requires.
- *The fixture is consistent for the cleanup's counts* (D1's premise) — **refuted**: `reports-and-system.json`
  declares 12 plans over three plan items of two projects (one project declares 10 plans with one item) and
  `FixtureConsistencyTest.assertCleanupAgrees` compares the summary with the sum of `plans_count` only, never
  with the items. The 12-versus-3 clause therefore stays `fail`.

## 4. Findings

**Self-review, four rounds** (the fourth on the operator's word), each with `persona-code-reviewer`'s
adversarial lenses; every finding and its disposition is in the progress record.

- Round 1, 15 items: the cleanup 12-vs-3 clause restored to `fail` on the fixture read; the epic-head count
  reframed as a code defect and reported, not as agreement; the onboarding tally and its own tables; "six rows";
  `web-app/README.adoc:505`; the matrix columns dated; `common.*.properties:430-435`; "It must hold"; a typo.
  Closed in `13fac96c`.
- Round 2, 6 items: two pairs not one, "not a defect" and the filing reason, the two design references
  re-pointed, the count defect propagated to `UC-P-06` and `UC-PLN-4`; the landing message accepted as a
  post-merge obligation. Closed in `13fac96c`.
- Round 3, 3 items: `UC-PLN-4` back to `partial` where its count is contradicted (with the 13/8/1/17 tally),
  the UC-V-08 clause scoping, "this plan" named. Closed in `16527e50`.
- Round 4, 3 items: `store.choose` passing on its own clause with `AspectChoice.test.ts` cited, the two rows
  the record keeps open, the rule's qualifier. Closed in `ab168eac`.
- State: `budget-exhausted` — the round-4 items were closed after the last round and checked by the run's own
  re-read, not by a further reviewer round.

**PR comments** (CodeRabbit; Sourcery approved each time and raised nothing): twelve findings on `ab168eac`,
four on `801469a1`, two on `1387cc31`, one unverified body finding. Dispositions, each with its thread replied
to and resolved:

- *Auto preset for the approval prompt* (`doc/adr/003…:85`) — fixed, `686e8a95`.
- *Closing source list* (`:203`) — fixed, `686e8a95`.
- *Limit the guard claim* (`cli/visual-design/verification.adoc`) — fixed twice: per literal (`686e8a95`), then
  the spellings and exemptions named exactly (`8136e445`).
- *Project-title clause* (`cross-cutting/proposals.adoc:43`) — fixed by revising the clause to the lens's own
  name, with `routes.ts:312-314` and the design rule cited, `686e8a95`.
- *Template proposal open* (`ux/proposals.adoc:147`) — fixed: `UX-P-03` is `open`; `OverviewView.svelte` and
  `OnboardingView.svelte` import no template, `686e8a95`.
- *VD-V-04 clauses* (`verify-web-design-system.adoc:181`) — fixed by amending the check to carry the mascot
  clause it was graded against, with a dated note, `686e8a95`.
- *Supplied protection values* (`verify-web-onboarding.adoc`) — fixed: `AspectChoice.test.ts` cited,
  `686e8a95`.
- *`harness.none`* (`verify-web-onboarding.adoc`) — fixed: the screen passes against its row, but the check's
  three unmeasured clauses make `UC-V-05` and `UC-ONB-4` `not verified` and the tally 13/7/1/18, `2914fbb0`.
- *Device unknown in the notices* (`shared/decisions.adoc:130`) — fixed: the `_no_device` and `_plain` keys
  named, and the web app's channel-absent fallback added, `686e8a95` and `2914fbb0`.
- *Disabled entries without a reason* (`components.adoc:194`) — fixed: the rule stated and `StartView.svelte`'s
  pending-Abandon gap named as open, `686e8a95`.
- *Task address on close* (`navigation.adoc:285`) — fixed: the replaced address is restored, `686e8a95`.
- *Read permission of the legacy `workspace-write`* (`02-bundle-manifest.adoc:333`) — fixed, `686e8a95`.
- *Derive the status list at build time* (`web-app/README.adoc:507`, unverified) — declined with a reason: the
  closure section is hand-written prose by design, a generator for a 52-document index does not exist, and the
  counts are re-counted by this plan's own grep.

## 5. Reviewers

| Reviewer | Required | Result | Head | History |
|---|---|---|---|---|
| coderabbit | yes | reviewed | `ab168eac`, `801469a1`, `1387cc31` | quota-refused twice (14:29 and 12:34 UTC notices), re-triggered after each 90-minute window, escalated to `@coderabbitai full review` once; every finding fixed or declined with a reason and every thread replied to and resolved |
| sourcery | no | approved | `686e8a95`, `801469a1`, `1387cc31` | reviewed each time, "your changes look great" / "Approved", no findings |

**Standing review authorization.** CodeRabbit is `quota_limited` and `review_complete_after_handling`; its
review on `ab168eac` carries the marker (`sourceCommitId` = `coveredCommitId` = `ab168eac`, `kind=reviewed`), and
its later reviews on `801469a1` and `1387cc31` cover those heads. Every finding of every review is handled, and
`review-gate` reports `merge_allowed: true` / `all_handled` on the merge head `8136e445` with 0 unresolved
threads and the one body finding disposed.

## 6. Operator questions

1. *"The self-review has run its three permitted rounds…"* — options: run a fourth round on `16527e50` / open
   the PR now. Selected: **run a fourth round**.
2. *"Every merge condition holds on head `2914fbb0` except Sonar…"* — options: merge with the Sonar condition
   unknown / stop and leave the PR open. Selected: **merge with the Sonar condition unknown**.
3. *"Every gate is green on head `ca8ee1a4`… but the GitHub CLI now answers `Not authenticated`…"* — options:
   re-authenticate and continue the merge / stop the run. Selected: **re-authenticate; continue the merge**.

Free text: none.

## 7. Rule check

- **Guard:** none on this harness (unenforced). No guard log exists for this run, so nothing is reported as
  "all kept" on the strength of a log.
- **The run's own actions:** every script through the executor, every build through the `build` map, every CI
  action through `ci`. No shell file operation was issued for reading or searching — the file tools did that —
  and no `python3 -c`, no `sleep`, no direct `gh`, no direct `mvnw`. Temp files stayed under `.plan/temp/`.
- **Restarts and re-dispatches:** none. The self-review sub-agent was dispatched once and continued across four
  rounds in the same session.
- **The spec read:** `spec_source=ledger_worktree`, no `spec_differ` marker.
- **`executor-skew`:** `match` (executor 0.1.2266, lane 0.1.2266).
- **A flake, recorded:** the first full `verify` on the merged head failed `OverviewFullScreenTest.shouldFilterAndClearWithEsc`
  once; the test passes in isolation on that head and on `origin/main`, and the next two full runs were green.
  It is not this plan's (documents only) and is recorded rather than explained away.
- **A bound expiry, recorded:** two full `verify` runs hit explicit bounds (900 s, then 1800 s) while the
  machine was loaded; the third, at 3600 s, was green in 153 s.
- **`build-classify`** answered `buildable` — the CI delegates its footprint rule to reusable workflows this
  checkout does not hold — so the gate ran although every path is a document.

## 8. Build server

- Setup preflight: `ready` (registered, version 1).
- Builds, by mechanism: `daemon_longpoll` for every gate run — `9f20dd1f` 311 s (6119 tests), `686e8a95` 144 s,
  `2914fbb0` 142 s, `801469a1` 210 s, `1387cc31` 146 s (6139 tests), `8136e445` 153 s (6139 tests); plus the
  base-evidence runs on the detached tree (`OverviewFullScreenTest`, 16 tests, green on `origin/main` and on the
  merged head).
- Fallbacks: none by degradation. Two bound expiries (900 s and 1800 s) on the merged head under load, both
  re-run green with a higher bound; one launch-fault retry was not needed.
- No `killed` job. `runtime_stamp_reason`: none — `plugin_version` is `unknown` because the platform-runtime
  seam reports it as unknown, not because a fact was lost.

## 9. Residue

- **Code defects reported, not fixed** (documents only): the overview counts a paused plan as running
  (`OverviewView.svelte:1065-1070` against the epic resource and the terminal); a mock project item declares 10
  plans with one item and the summary `projects_count` is 1 over two project items.
- **`verify-cli-presentation.adoc`** (PLAN-63's record) landed after this plan's head was cut and still grades
  `CLI-VD-V-02` at the old wording. The spec says to leave it; re-grading it belongs to the plan that owns it.
- **`UX-P-03`** is `open`: `OverviewView.svelte` and `OnboardingView.svelte` import no template. `UX-P-04`,
  `UX-P-07`, `UX-P-10`, `VD-P-02` and `VD-P-06` are `open` because their checks are `not verified`.
- **A guard for prohibited mascot placements** is a test, not a document; it is not added here.
- **`CC-V-08`** keeps its `fail` on the freed size and the cleanup's counts; `UC-PLN-4` stays `partial`.

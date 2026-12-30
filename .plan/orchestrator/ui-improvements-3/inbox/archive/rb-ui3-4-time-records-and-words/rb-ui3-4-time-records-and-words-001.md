envelope_version=1
sender_type=plan
sender_id=rb-ui3-4-time-records-and-words
epic=ui-improvements-3
kind=landing
created=2026-12-30T22:01:45Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-4-time-records-and-words
epic=ui-improvements-3
pr=#1070
merge_state=merged
cleanup_owed=false
deliverables_total=7
deliverables_done=7
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2369
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=2
review_body_findings_handled=2
sonar_open_new_issues=0
```

# Landing: PLAN-UI3-4, time records and words

All seven deliverables are on `main`, in three pull requests, because the whole change passed the limit of 90 files twice.
The executor and the lane were at 0.1.2351 at the start and at 0.1.2369 at the end, equal each time.

## Deliverables

| Pull request | Merge commit | Holds |
|---|---|---|
| #1046, part 1 | `5ca9a2e22` | D1 the records of the time, D2 the words and the sentence of the state, D3 the prune reasons |
| #1065, part 2 | `154afbec9` | D4 title and disposition, D5 the activity page by page, D6 the mock's truth, D7 usage limit and changes by commit |
| #1070, part 3 | `556863a07` | mailbox 002 (a plan that waits for something nobody recorded), the mock step of mailbox 001, the keys `plan.changes.commit.*` of D7 |

- The workflow runs on `main` of all three merge commits are green (Maven Build, Integration Tests, Native Image, Theme
  Readability Audit, Scorecard), so the snapshots are deployed.
- No pull request in the documentation repository: the contract (`#plan-time`, `#plan-commits`, `#task-activity`) was
  there already, and the specifications this plan changes live in this repository.

## Hypotheses

- **False premise of the spec**: the branch coverage of `pm-api` was 0.8248 at the start (`clean verify -Pcoverage`), not
  0.72 to 0.73. It was above the gate already.
- Confirmed by reading: no record and no web type read `time`, `state_entered_at` or a row's `wait` before this plan; the
  mock served `/api/v1/roles` nowhere; the mock answered a completion report from another state's routes.
- The scenario's wait subject was `{kind, link}`, not `{kind, address, label?}` as the contract says; the generator
  follows the contract now.

## Findings

- **Formatter**: a second constructor of a record with a wrapped parameter list (`NeedsOperatorItem`) made
  `verify -Ppre-commit` reindent about 250 files of `pm-api`. One parameter per line with `) {` on a line of its own
  avoids it. Found by bisecting; it cost about three hours and five builds.
- **Unstable browser tests under load** (none touches code of this plan): `designer.spec.js:128` and `:512`,
  `mobile.spec.js:226`, `reports.spec.js:32`, `:47`, `:345`. Each failed by a timeout while other sessions' builds
  loaded the machine (load 13 to over 100), most often in the 5 s wait for the pairing of a test's setup. Part 3 alone
  needed three gate runs at one head for one green one.
- A slip of mine: a relative `--working-dir` of the npm call resolved against the main checkout, so `npm ci` and two
  vitest runs ran there. `git status` stayed clean.

## Asks to core and daemon (only the mock serves these; nothing is filed)

- The wire member of a role at its limit: `usage_limit {harness, resets_at, text}` on a role's summary.
- `commits[]` in a plan's changes and the read `?commit=<sha>`; a commit that is not the plan's answers 404
  `target_not_found`.
- The activity page: `cursor`, `limit`, `next_cursor`, `has_more`; 400 `invalid_arguments` for a bad cursor or limit.
- `tokens.plans[]` in an epic's tokens.
- The mapping of the eleven subject kinds of a wait to their addresses.
- `resets_at` of a usage limit as an ISO instant, like every instant of `time`.

## Decisions taken without asking

- No commit trailer: the instructions of the session forbid attribution lines.
- Three pull requests instead of one (limit of 90 files).
- The sentence `common.time.state.unrecorded` replaces only "plan-marshall works"; paused, waiting for the operator,
  held and an open wait speak first.
- The mock says `unmeasured: true` only where the wait that counts the present second has no record, and names no
  awaited subject for such a wait.
- `PruneReason.fromValue` answers null for an unknown value; `lane_choice` became `other_lane`.
- The gap in an activity is derived from `seq`; `gap_count` is gone.
- Second spellings: the contract's names stay, the view names read from the wire went. `state` and `lifecycle_state`
  both stay, because a runtime may send both.
- `overview.ended.col.ended` keeps its text until the column shows the duration. "angehalten" stays in the keys the
  spec does not name (rest: PLAN-UI3-22).
- The wording of `common.time.unrecorded.build` ("builds") and `.hold` ("a hold" / "ein Hemmnis") is mine.
- Sonar's `java:S1845` on the constants of `unmeasured` was fixed by renaming them `FIELD_UNMEASURED`.
- **Commits no reviewer saw.** #1065: `4fcb7559c`, `c0c18df02`, `435bbc8d0`, the `changesOf` refactor and the merges up
  to `b8992bcea` (CodeRabbit reviewed `a3188ea1f`; `review_complete_after_handling`). #1070: `ed55bd58c`, which
  CodeRabbit verified in its answers but did not review as a whole, and the merge `13852f873`. #1046: the merges after
  its last review.
- Heads not fully gate-built locally: the last head of #1065 (only `verify -Ppre-commit -pl pm-mock-runtime -am` after
  the `changesOf` refactor and a merge of skill documents). #1046 and #1070 were enqueued with `main` moved by ledger or
  instruction files only.
- Sourcery refused all three pull requests by size or quota; it is optional.

## Questions asked

1. The text of the new key `common.time.state.unrecorded`: answered "waits, not recorded for what" / "wartet, worauf ist
   nicht aufgezeichnet". The dialog waited 8 h 38 min.
2. The texts of `plan.changes.commit.all`, `.row` and `.gone`: answered with proposal A ("All changes" / "Alle
   Änderungen"; `{title} · {deliverable} · {size}`; "The commit {sha} is no longer in the plan's changes; showing all
   changes" and its German form).

## Answers to the mailbox

- **001 (T-2)**: the records, the eleven subject kinds, the hold reasons and `waits[0]` match the contract; a test keeps
  the order served. The stale sentences in `time.adoc` and `time-places.adoc` are corrected. The mock's vocabulary knows
  `condition_hold` and `stalled` as waits of the group `operator`. Left: no state of a scenario serves a condition hold.
- **002 (`unmeasured`)**: built in part 3: `TimeNow.unmeasured`, `Unmeasured.nodes`, the row, `plan.wait_changed`, the
  sentence in both clients over one table, the specification rows, and two plans of the mock's typical run.
- **003**: needed nothing.

## Residue

- **Screens are not wired.** The web row has no `wait`, `state_entered_at` or `unmeasured` in `client.ts`, and nothing
  handles `plan.wait_changed`: PLAN-UI3-8. The terminal has to pass `summary.unmeasured()` and `TimeNow.unmeasured()`:
  PLAN-UI3-17. The commit screens belong to PLAN-UI3-7 and PLAN-UI3-16. No production code calls `StateSentence.of`
  yet.
- No scenario serves `unmeasured.nodes[]` or a condition hold; the records are proved by contract tests only.
- `StateSentence.of` stands at a cognitive complexity of 15, the limit of `java:S3776`; one more branch needs a method
  of its own.
- The shared table `state-sentence-cases.json` lacks some combinations with `unmeasured` (a hold wait, an unknown
  group, a known decision). Both clients read them alike by reading.
- Hand-written literals in a few new tests (`PlanTimeContractTest`, two mock tests).
- The red state of `PlanViewCatalogueTest.shouldSayTheChangesByCommit` was not observed before the keys were added. Of
  part 1 and 2: `ActivityPagesTest` and the prune tests of the operator were red at compile level only, and the mock's
  paging tests hung instead of failing at an assertion.
- The full-screen terminal app opens nothing and says nothing when a further activity page is refused (as for a refused
  first page); the notice belongs to PLAN-UI3-16. It reconnects the activity stream at the first read's position, which
  costs traffic only.
- A head-only announcement of changes leaves a capture's commits in place.
- The mock's registry of event readers is kept by hand; `pm-api` has no list from event name to record. Chat events,
  `plan.change_captured`, `ActivityEvent` and `SystemMetricsEvent` are left out on purpose.
- `time-places.adoc:281` still says "waiting on runtime emission".
- The key `common.time.unrecorded.hold` says "a hold" although only a stall stays unrecorded.
- **What this runbook missed**: it names no way to tell a formatter that reindents a whole module from a real rewrite;
  it has no rule for a browser suite that fails in a different test on each run under load; and its split rule counts
  files only at the start, while two review rounds and a mailbox message pushed this plan over 90 files twice.

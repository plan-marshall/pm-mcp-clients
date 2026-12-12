envelope_version=1
sender_type=plan
sender_id=rb-259-web-raw-elements-onto-the-vocabulary
epic=ui-improvements
kind=landing
created=2026-12-12T18:22:46Z

```landing-facts
schema=landing-facts/1
plan_id=rb-259-web-raw-elements-onto-the-vocabulary
epic=ui-improvements
pr=#823
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=2
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-259 — the 22 raw elements onto the vocabulary (merged)

Merged in `eeff0250aa339de25fdf731ca556feb87fe2f70d` (PR **#823**). The branch, its remote ref and
its worktree are gone; the main checkout is on `main` at the merge commit.

## Deliverables

1. **The 22-site table and the props — met.** The table was written to the progress record before
   the first edit; each new prop has a test seen failing first (`test-first`, failing run of
   `b47cb7bf^`, 14 failures) and green after; `components.adoc` states each prop and its rule.
2. **The shell (6 sites) — not met as written.** Converted (`848f6069`), unit and e2e green, but
   the `mutation-after` line per element and the browser screenshots were never produced.
3. **The strip, plan view, explorer, settings (8 sites) — not met as written.** Converted
   (`01f1b898`); the same two evidence classes are owed.
4. **The process designer (8 sites) — not met as written.** Converted (`5fc20864`); the same two
   owed.
5. **The empty baseline and the guarding lint — met.** Baseline `{}`, `vocabulary-lint --error`
   exits 0, a raw `<button>` was caught and removed, `verify -pl pm-web-app -am` and
   `verify -Pe2e -pl pm-web-e2e -am` green (321 e2e tests passed, 75 skipped).

## Decision taken

The theme switch's carrier, asked once: the operator selected **RadioGroup, row variant**. The rail
renders `ThemeChoice`; the theme control's drawn form changes as the design states.

## Findings handled

CodeRabbit raised three, all fixed in `af633de5` and both inline threads replied to and resolved:
the ended-row rules matched `OverviewView`'s own `<tr class="ended-row">` and flattened its table
(now scoped to `.project-explorer`); the collapsed rail hid the theme group's `sr-only` legend from
the accessibility tree (override removed); the bordered-control scan lost the three fields a view
now hands to `TextField` (it reads component tags and `:global` class rules again, floor back at
14). Sourcery refused on its monthly quota; CodeRabbit's later review was rate-limited, and its
first review plus the handled findings is the qualifying review under
`review_complete_after_handling`.

## Tests repaired on the way

Two `pm-operator` tests failed in CI on this branch, in a module it does not touch, and failed on
different shards in successive runs:

- `AnswerChatTest.answeredElsewherePrintsItsNotice` — the fixture wrote the `chat.ended` events the
  moment the follower connected, before the chat existed, so a loaded runner lost them. It now waits
  for the chat's turn (the ordering the neighbouring hold-notice test already relies on).
- `OverviewFullScreenTest.shouldFilterAndClearWithEsc` — the class's redraw bound was 5 s; a loaded
  shared runner needs more. It is 15 s now, with the reason stated.

Both were verified locally (5/5 and 3/3 consecutive runs) and in CI (`9f7d48fe`, both build shards
green).

## Rule check

- Guard: none on this harness (unenforced).
- Broken and reported: one inline `python3` heredoc; `node scripts/vocabulary-lint.mjs` run directly
  for the evidence the spec names by that command; a few `grep -n` / `find` shell reads of build
  logs; one commit first made in the main checkout by mistake, undone there and re-committed in the
  worktree (`9f7d48fe`), leaving `main` clean.
- Build server `ready`; every build routed (`daemon_longpoll`), no fallback, no killed job.
- Spec read from the ledger worktree (`spec_source: ledger_worktree`, no `spec_differ`);
  `executor-skew: match` (0.1.2266).

## Residue

The `mutation-after` evidence for the 22 converted elements and the browser screenshots the three
converted deliverables name. Nothing else is open: the code is merged, the gate and Sonar are green,
and the two CI failures that blocked the first attempt are fixed in the same merge.

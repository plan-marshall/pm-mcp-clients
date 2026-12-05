envelope_version=1
sender_type=plan
sender_id=rb-217-web-decisions-residue
epic=ui-improvements
kind=landing
created=2026-12-05T04:14:26Z

```landing-facts
schema=landing-facts/1
plan_id=rb-217-web-decisions-residue
epic=ui-improvements
pr=#720
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2235
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

# PLAN-217: The Decisions Page's Residue — landing

PR #720 merged as `a2547b104bcebe9e239978e6e090106006cbaa0b`. Spec read from the shared ledger worktree (`spec_source: ledger_worktree`, no `spec_differ` marker). Executor skew: `match` (executor 0.1.2235, lane 0.1.2235).

## Deliverables

Every Done-when is met as written. The failing runs are cited by their log file; the head at merge was `35a73720`.

- **D1 — `Enter` on the chosen option decides (L3-1)**
  - "Enter on the chosen radio `rebase` posts the answer once; Enter in the own-words text area posts nothing" — met; test `DecisionView.test.ts` "decides on Enter fired on the chosen radio option", "posts nothing on Enter inside the own-words text area"; order `test-first`; failing run: fix b0a0fd23 reverted, `pm-web-app/maven-2026-12-04-132700.log` (`expected "answerDecision" to be called 1 times, but got 0 times`); commits e635486f, b0a0fd23.
  - "`decisions.spec.js`: click "Rebase onto main", `Enter` on that option names the answer and selects the next" — met; order `test-first`; failing run `pm-web-e2e/maven-2026-12-04-121421.log` (before b0a0fd23, failure at `:143`, `Received string: ""`); green at the merge head `pm-web-e2e/maven-2026-12-05-...` (303+ e2e tests); commit e635486f.
  - Also `onDetailKeydown` gains the IME-safe `isComposing` guard (guide `ime-safe-enter-submit`).
- **D2 — the busy marker of one decision survives the other's turn (L3-2)** — met; test "keeps the busy marker of the first decision when the second turn finishes first"; order `mutation-after`; mutation `chatBusy` replaced by one token slot, `pm-web-app/maven-2026-12-04-132845.log` (1 failed); no production change; commit 84e69a11.
- **D3 — the answer is named whatever arrives first (L3-4)** — both done-whens met; tests "names the answer and moves on when the reload drops the decision before any event" and "keeps the own answer's line when a late event for the dropped decision arrives"; order `test-first`; failing run `pm-web-app/maven-2026-12-04-133229.log` (2 failed); commit 1fa41ad0. The review round added "names every label of a several-options answer the reload drops", "names the answer that was sent when the choice changes while it is pending", "selects the displayed successor when groups interleave projects", "names the answer when its event arrives before the request resolves", "shows no answer line when the reload drops the decision and the request is rejected".
- **D4 — the recommendation is preselected where the design says so**
  - Unit — met; five tests under "the preselection of a reversible recommendation"; order `test-first`; failing run `pm-web-app/maven-2026-12-04-134409.log` (3 failed); commits aade2b18, fd395a1e. Review-added: several-options payload, the reopened dependent part (empty answer, unchecked, Decide disabled), the own-words toggle, the three-part chain, the hidden prerequisite.
  - Browser (Playwright MCP, scenario `running-work`, ports 22170/22171) — met; order `mutation-after`; Q-007 opens checked and Enter decides (`…-q007-enter-decides-after.png`), the split decision opens with none checked in all 8 combinations (de/en × dark/light × 1440×900/390×844); the mutation (revert of fd395a1e's preselection line) leaves Q-007 unchecked and Enter deciding nothing (`…-q007-before-*.png`, `…-q007-enter-decides-before.png`); named snapshots `…-q007-after.yml` (`[checked]`) and `…-q007-before.yml` (no `[checked]`, Decide `[disabled]`); all under `.plan/temp/playwright-mcp/`.
  - The e2e test "waits for part 1 before it offers part 2" was overtaken by the preselection and is now "preselects part 1, so the dependent part is offered with what it depends on", with the reopened part unchecked and Decide disabled (commit e3edfefc, extended in the review fixes).
- **D5 — the in-place decision stays open when its envelope names no plan (PLAN-196 L3-1)** — met; tests "stays open when its envelope names no plan", "closes when its envelope names another plan"; order `test-first`; failing run `pm-web-app/maven-2026-12-04-134824.log` (1 failed); commits 8e2bbade, 4c172ad4.

Per-head test runs: module tests green at e3edfefc (4035), e9b4ebcd (4040), f03451a6 (4041), 6d83ecd6/merged trees, and at the merge head 35a73720 (4068, `pm-web-app/maven-2026-12-05-024335.log`); full `verify`, `verify -Ppre-commit` and `-Pe2e` green at every head from e9b4ebcd on, including the final merge head (e2e log `pm-web-e2e/maven-2026-12-04-...` 308 tests on the merged main and 303+ later).

## Personas and skills

- D1, D3, D4, D5: `plan-marshall:persona-implementer`; D2: `plan-marshall:persona-module-tester`; every self-review round: `plan-marshall:persona-code-reviewer`.
- Domain skills named by the spec and loaded: `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing` (D2: jest-testing).
- skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule 2026-11-29 (the spec's Standing Constraints). `modern-web-guidance` guide applied: `ime-safe-enter-submit` — the `Enter` handler returns on `event.isComposing`, so an IME's confirming key never submits.

## Hypotheses

- "a recommendation without a quorum is an option whose `quorum_support` is absent" — confirmed at `pm-api/src/main/java/de/planmarshall/api/decision/DecisionOption.java:27,35` (nullable) and `:62-64` (omitted when null); the preselection uses that absence literally, per the operator decision of 2026-12-03.
- "deliverable 2 needs no production change" — confirmed by the mutation run: the per-decision `chatBusy` map already holds the marker (`DecisionView.svelte:1053-1061`); the new test distinguishes it from one token slot.

## Findings

Self-review, five rounds (rounds 4 and 5 operator-authorized):

1. Round 1 (9): reopened dependent parts kept their recommendation (fixed 71a011f3); the `several_options` branch lost its consumer (restored test 0c43efe6); a false `removeDecision` docblock (fixed); the D1 e2e red run was uncited (cited); nitpicks (ownRequests cleanup, an already-dropped marker, the `onDetailKeydown` docblock) fixed; the browser mutation and snapshots named.
2. Round 2 (2): stale gate evidence (gates re-run); a first answer showed the "opened again" line (fixed e9b4ebcd, red 4e7d389f).
3. Round 3 (1, the limit): the own-words toggle left a stale dependent answer (operator: continue; red 552a0faf, fix f03451a6).
4. Round 4 (1): the reopened line showed while the part waited (operator: continue; red fd4df010, fix 19d97f63).
5. Round 5: clear.

PR comments (all handled; threads replied to and resolved unless declined):

- Sourcery (optional): 13 inline findings and 2 bodies. Fixed: stale re-opened recommendations, stale descendants, several-options/own-words labels, the live-state race, the wrong successor, the two test gaps. Declined with reasons: one outcome line by design (multiple dropped answers); waiver outcomes outside D3's `decision.answered` scope.
- CodeRabbit (required): three reviews of actionable findings. Fixed: recommendation restored after reopening, three-part chain, option labels, answer captured before the request, the displayed successor, the event-first answer, a rejected answer reported as answered, a failed confirmation erasing a newer one, the multipart own-words placeholder, a hidden prerequisite opening a chain (outside-diff, fixed 4676c91b). Declined with a reason: no decision selected when another client closes the decision while the answer is in flight (the answer is unsettled; the operator picks from the list).

## Reviewers

- `coderabbit` (required, `review_complete_after_handling`, quota-limited): reviewed at 19d97f63, a6bb118c, 9ab21fa7 and 35a73720; every finding handled; one limit notice after the 19d97f63 review did not stop the later reviews. The standing exemption applies: its review on record covers the PR, and `review-gate` confirmed a qualifying review with `merge_allowed: true`.
- `sourcery` (optional, quota-limited): reviewed at 20:01 and 20:03, marked its findings ✅ Addressed after the fixes; re-review check skipped for the later heads.

## Operator questions

1. "The third self-review round (the lane's limit) reports one open should-fix finding: the own-words toggle clears a part's answer without reopening its dependent parts… Continue with a fourth round, or proceed with the finding reported open?" — options "Continue: fix it and re-review (Recommended)", "Proceed with it open"; selected "Continue: fix it and re-review".
2. "The authorized fourth review round reports one remaining nitpick: … the dependent part shows 'Part 2 was opened again' while it is still waiting for part 1. Fix it with a short fifth round, or proceed with it open?" — options "Fix it and re-review (Recommended)", "Proceed with it open"; selected "Fix it and re-review".

No free-text operator messages.

## Rule check

- guard: none on this harness (unenforced).
- Shell file operations the run issued: one `rm -rf` of the mock runtime's own temporary base (outside the repository, its documented reset action); one `ps -Ao` and one `pgrep -fl` process check; every repository read/search used the file tools; no temp-directory writes outside `.plan/temp/`.
- Routed builds: every build ran through the Maven seam, all `daemon_longpoll`; one bound expiry — the scoped module-tests hit the daemon's 300 s floor (`timeout_used_seconds: 300`, `timeout_source: floor`, job ae01c21e) and was re-submitted with `--timeout 900` (no same-bound retry).
- Restarts: none. Killed sub-agents: none. Re-dispatches: the same reviewer session ran five rounds, each re-reading the new head.
- Spec read: `spec_source: ledger_worktree`, no `spec_differ`. executor-skew: `match` (0.1.2235).
- Deviations: the `-Ppre-commit` recipe added one import-layout blank line to the merged `StateDefinitionTest.java`; the rewrite was committed as `a6bb118c` (a gate artifact brought by the merge, not a plan edit).
- CI: one `quarkus-alignment` failure was a Maven Central HTTP 429; the workflow was rerun and passed. One commit (`4676c91b`) was pushed with an uncommitted test-error fix and failed CI; the fix was committed as `35a73720` and the gates and CI re-ran green.

## Build server

Setup preflight `ready` (registered). Builds: `daemon_longpoll` for every build (module tests, web-app verify, full verify, `-Ppre-commit`, e2e); no `in_process` fallback. One degraded entry: the module-tests bound expiry above. No `killed` job. `runtime_stamp_reason` was not reported.

## Residue

- The declined in-flight-settlement race: a reload that drops a decision while this client's answer is still in flight leaves the list without an outcome line; the operator picks the next decision.
- Sourcery's review check was skipped on the final heads (optional reviewer).
- The two CI infrastructure events (429; the uncommitted-test push) are recorded above.

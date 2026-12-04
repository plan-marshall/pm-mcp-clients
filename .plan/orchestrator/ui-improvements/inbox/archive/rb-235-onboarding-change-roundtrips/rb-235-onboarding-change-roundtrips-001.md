envelope_version=1
sender_type=plan
sender_id=rb-235-onboarding-change-roundtrips
epic=ui-improvements
kind=landing
created=2026-12-04T17:20:38Z

```landing-facts
schema=landing-facts/1
plan_id=rb-235-onboarding-change-roundtrips
epic=ui-improvements
pr=#716
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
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

# Landing: PLAN-235 — Onboarding Change round trips and one heading order

Merged as #716, merge commit `79effc722079ef4b064b884544798e570044ad41`. Branch base was `6e2039b7`; the spec's
`1480bb14` grounding is 19 commits behind main as fetched at setup.

## 1. Deliverables

- **D1, one heading rule — met.**
  - Done-when 1 (blocked/confirm "Dieser Schritt", probe "Details" become the summary as heading): `met`. Order
    `mutation-after`: reverting the committed rule (dropping the summary step) failed 5 heading assertions at
    `55eb972b`+mutation — artifact `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-04-065949.log`;
    green at `55eb972b` (`…/maven-2026-12-04-065228.log`, 4026 passed). Tests:
    `one heading order for both clients (D2) > shows the heading of harness.blocked|harness.confirm|harness.probe …`,
    `… prints the untitled line when neither the title nor the summary is usable`, `OnboardingView.test.ts > renders the
    progress of a probe …`.
  - The spec's "fails at `1480bb14`" clause has no base-tree run: `worktree-create --detach` reported
    `executor_in_worktree: absent` (`generation exited 0 but wrote nothing`), the tree was removed with
    `git worktree remove`, and the clause is evidenced by the mutation instead (recorded, not hidden).
- **D2, web unit round trips — met.** Done-when 2's web leg: cases (a)–(f) exist and fail on a scenario mutation.
  Order `mutation-after`: one edit (`auto.result` `change:harness` → `harness.reconfigure`, `change:store` →
  `settings.choose`) failed 5 of 6 cases — artifact `…/pm-web-app/maven-2026-12-04-092603.log`; green at `d7853034`
  (4032 passed). Later green at `b5ac1161` (4033).
- **D3, e2e and scenario test — met.** Same mutation failed 5 e2e cases
  (`…/pm-web-e2e/maven-2026-12-04-092936.log`) and 5 Java cases (`job-logs/6d2f2aab…log`); an engine-rule mutation
  (`onboardingTarget` always follows the scenario) failed 5 Java cases (`job-logs/e4ff1cf5…log`). Green: Java 2558 at
  `b5ac1161` (`job-logs/811f86ba…log`); onboarding Playwright 23/23 at `2142acea` on 22350/22351
  (`…/pm-web-e2e/maven-2026-12-04-163229.log`).
- **D4, PLAN-206 minors — met as written** (each fixed or recorded-left with reason).
  - L3-2 decline: order `test-first` — the new `[remember, yes]` case failed before the fix
    (`…/pm-web-app/maven-2026-12-04-074913.log`); green at `5b7b3631`.
  - L3-6 focus tests: order `mutation-after` — removing the focus effect failed 5 cases incl. both strengthened tests
    (`…/pm-web-app/maven-2026-12-04-082254.log`).
  - L3-3 left: `runtime.ts:2072-2101` already drops an older read (`applyOnboardingState`'s sequence guard; test at
    `OnboardingView.scenarios.test.ts:1258`).
  - L3-4 left: the table + phone list are the designed pair (`display:none` keeps one out of the accessibility tree);
    PLAN-211 already moved the breakpoint to 767.
- Done-when 3 (importers in the PR): `met`, with the spec's "15" corrected to 18 `StateHeading` importers (17 at base +
  `HarnessNoneScreen`), both `OnboardingView` importers, `ConsentScreen`/`AutoResultScreen` via `screens.ts`, and no
  dev-fixture importer.
- Done-when 4 (green): `met` — full `verify` gate at `2142acea` (5729 tests, compile+lint+test,
  `job-logs/93bdd698…log`) after the base merge; scoped runs at `210989f4` (web 4033, mock 2558); onboarding
  Playwright 23/23 on the assigned block.
- Done-when 5 (Sonar): `met` — `read_open_issues` at `2142acea`: 0 confirmed issues + 0 hotspots; quality gate OK.

`deliverables_done=4`.

## 2. Personas and skills

- D1: `persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`,
  `pm-documents:ref-asciidoc`; standing `svelte-core-bestpractices`, `modern-web-guidance`.
- D2: `persona-module-tester`; `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`.
- D3: `persona-module-tester`; `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`, `pm-dev-java:java-core`,
  `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- D4: `persona-implementer`; `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`.
- Skills added for surface drift: none new (all drift stayed inside the already-loaded web and mock-runtime domains);
  drift files: `HarnessChooseScreen.svelte`, `LanguageScreen.svelte`, `ConsentBox.svelte`, `HarnessNoneScreen.svelte`,
  `StateDefinition.java`, `StateDefinitionTest.java`, `OnboardingView.test.ts`, the two catalogues, the scenario and
  the e2e spec. Reason: the round trips needed a submit-able harness state, a reachable Back, and a deterministic
  link order; each is load-bearing.

## 3. Hypotheses

- `fallbackKey` used only by `StateHeading:26` and `ConsentScreen:40` — **confirmed**; the prop threaded through 15
  screens, removed everywhere, `onboard.state.details` deleted (en/de).
- `PROJECT_COMPLETED` has a web counterpart — **confirmed**; `CompletedScreen.svelte:15` and
  `ProjectOnboardingView.svelte:702` hardcode their titles and never call `headingTextsOf`.
- The rule was written at `onboarding.adoc:211` and the terminal state frame; `onboarding.adoc:44` is the focus rule —
  **confirmed**; the general order existed nowhere, now stated once in the web Frame and linked from the terminal.
- `store.reconfigure` + `set` from the result returns `auto.result` although the scenario names
  `settings.store-credential` — **confirmed** (`shouldRunAStoreChangeThroughItsSet`); reported as a finding.
- The mock has summaries worth being a heading for blocked/confirm/probe/probe-consent — **confirmed**; the
  verify-first list is in the progress file.
- Verify-first: eight states with an unusable title list in the progress file (probe-consent, probe, blocked, confirm,
  enrol, add-consent, verify-profile, store.consent).

## 4. Findings

- Self-review round 1 (persona-code-reviewer subagent): 15 findings; fixed 12 (e2e red artifacts, state-level Back
  assertions, back label, `add` surplus, `HarnessNone` one-rule, false comments, `it.each` name, importer facts),
  left 3 with reason (Back lands on the fallback — pre-existing; harness primary label — pre-existing catalogue
  decision; raw `{…}` summary under a title — latent pre-existing).
- Self-review round 2: 3 findings — verify-phase gate missing (fixed by the full gate), engine/scenario disagreement
  only in a comment (now in the PR), `HarnessChoice` drops chosen/default (pre-existing, reported). It also verified
  all red/green artifacts and the `Map.copyOf` salt mechanism.
- Extra defect found while exercising the round trips: `StateDefinition` used `Map.copyOf`, whose per-JVM salt
  randomised link order; the app reads the last link as primary, so the set/back round trips flaked. Fixed in
  `210989f4` (order-preserving map + `StateDefinitionTest`).
- CodeRabbit review (one review at `210989f4`, findings handled):
  - `coderabbit inline 1` (decline test does not check the `no` link) — fixed in `b5ac1161`.
  - `coderabbit inline 2` (`mockState` read races the click) — fixed in `b5ac1161` with `expect.poll`.
  - nitpick (`.reconfigure` suffix couples label to a naming convention) — answered, not changed: the runtime
    publishes no link-level hint and `.reconfigure` is the state vocabulary's own later-run marker; the scenarios
    follow it.
  - Both threads replied with the commit and resolved.
- Sonar at the PR head: 0 open new-code issues and 0 hotspots; quality gate OK.

## 5. Reviewers

- `coderabbit` (required, quota-limited, review_complete_after_handling): initial trigger refused on quota (10:41),
  re-triggered after 90 min (12:39) refused again, escalated `@coderabbitai full review` after a second 90-min wait
  (15:10); review submitted 15:21 on `210989f4`, two findings fixed, threads resolved. Later heads `b5ac1161` and
  `2142acea` carry only those test fixes and main's merge; the qualified review stands.
- `sourcery` (optional, quota-limited): refused on the 250 000-character budget; its check later passed (31 s) but it
  posted no review. Optional, so it does not gate.

## 6. Operator questions

none asked.

## 7. Rule check

- Guard: `none on this harness (unenforced)`; no guard log line exists for the run.
- Spec read: `spec_source=ledger_worktree`, no `spec_differ`; executor-skew verdict `match` (executor and lane
  0.1.2235).
- Shell file operations the run issued outside the file tools: `wc -l` on two build logs (read-class), one `find` of
  the catalogue fixture (read-class), and two `lsof` port checks before the e2e runs. All read-only; recorded as
  deviations.
- Executor call form: the two e2e runs on the assigned port block were invoked with `PM_MOCK_WEB_PORT=… PM_WEB_PORT=…
  python3 .plan/execute-script.py …` because the daemon does not carry the port environment; the routed runs used the
  exact form. Recorded as a deviation required by the spec's port constraint.
- Base tree: `worktree-create --detach` at `1480bb14` reported `executor_in_worktree: absent`; removed with
  `git worktree remove`, not used as evidence, and the Done-when is evidenced by mutation-after.
- Builds: all through the resolved commands. One daemon bound expiry (843 s) on a scoped Java run; re-run with a raised
  bound (`--timeout 1500`, completed in 1030 s). Queue waits up to 1208 s on machine-global slots.
- No `git stash`, restore, checkout, rebase or forced push; no stray repository file outside the worktree.

## 8. Build server

- Setup preflight: `ready`; registered.
- Mechanisms: `daemon_longpoll` for every build except the three `-Pe2e` runs: the first routed (default port 7420,
  not the assigned block — discarded as evidence), then two forced `in_process` on 22350/22351 so the assigned port
  environment reaches the mock and Vite. Fallbacks: `in_process` ×2 (assigned port block), reason: the daemon does not
  carry `PM_MOCK_WEB_PORT`/`PM_WEB_PORT`; one `launch fault` class: none; killed jobs: none.
- Builds: ~20 submits; queue waits up to 1208 s; one bound expiry (recorded above).

## 9. Residue

- Reported, not fixed: engine/scenario disagreement on `store.reconfigure` `set`; `HarnessChoice` dropping
  chosen/default; `harness.reconfigure` primary label; latent `{…}` summary under a usable title.
- The e2e suite's 320×568 pairing flake in `mobile.spec.js:48` (one occurrence, in `pair()` before onboarding); the
  onboarding spec was green in every run.
- `cleanup_owed=false`: the branch worktree and ref were removed, main fast-forwarded to the merge commit.

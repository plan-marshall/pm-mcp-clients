envelope_version=1
sender_type=plan
sender_id=rb-204-web-epic-name-and-decomposition-project
epic=ui-improvements
kind=landing
created=2026-12-07T05:52:08Z

```landing-facts
schema=landing-facts/1
plan_id=rb-204-web-epic-name-and-decomposition-project
epic=ui-improvements
pr=#692
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

PLAN-204 landed as PR #692, merge commit `49dbac1af02dc95c92e3633bc84f57729c385338`.

## 1. Deliverables

Three deliverables: D0 (the PLAN-179 / PLAN-191 web minors, as amended), D1 (UA-037), D2 (UA-038). All fully met.

### D0 — the minors
- **met** — unknown wait reason echoed: `EpicView.test.ts` › "names an unreadable wait, a held wait, and echoes an unknown reason". order `test-first`; failing run `1e38d22a`, `maven-2026-12-03-081248.log` (`wait-relay-odd-docs` absent); fix `01a4bde4`.
- **met** — a switched epic no longer shows the previous epic's error: `EpicView.test.ts` › "clears a failed read's error when the route switches to another epic". order `test-first`; failing run `1e38d22a`, same log (`epic-loading` absent); fix `01a4bde4`.
- **met** — the refresh test reaches the `refreshing` branch: `EpicIntentPanel.test.ts` › "reads again for a plan revision while a refresh is pending". order `mutation-after`; the guard removed makes it fail (1 failed / 3910), `maven-2026-12-03-082431.log`; test rewrite `1e38d22a`.
- **met as dropped** — PLAN-191 L3-2 (German "held"): not taken, per the spec's 2026-12-03 re-grounding that sends it to the design session. order `none`.

### D1 — the epic's title (UA-037)
- **met** — the epic route reads "Running work › pm-mcp-clients › Relay Hardening"; without a title the epic id, never the project name: `chain.test.ts` (two cases). order `test-first`; failing run `615d5c25`, `maven-2026-12-03-083039.log` (6 failed / 3909); fix `460215c9`.
- **met** — the top bar's last segment reads the store's epic title: `TopBar.test.ts` › "shows the epic's own title on the epic route, never the project name". order `test-first`; `615d5c25`, same log; `460215c9`.
- **met** — the store holds the title after load, clears it on a switch and on destroy (the destroy case also proves a pending read cannot write it back): `EpicView.test.ts` (two cases). order `test-first`; first red `615d5c25`; the strengthened destroy case red at `533e2973`, `maven-2026-12-03-102514.log`; fixes `460215c9` and `d5a2ab1b`.
- **met** — the cleanup notice names the title, else the id, never `display_name`: `runtime.test.ts` (two cases). order `test-first`; `615d5c25`, `maven-2026-12-03-083039.log`; `460215c9`.
- **met** — browser check: `running-work`, en/de × light/dark × 1440×900 / 390×844. order `mutation-after`; reverting the chain title renders "Running work / pm-mcp-clients / pm-mcp-clients" (`204-d1-epic-breadcrumb-before-en-light-1440.png`), the fix renders "… / Relay Hardening" (`204-d1-epic-breadcrumb-after-*.png`, 8). No horizontal scroll (1425 ≤ 1440; 375 ≤ 390).

### D2 — the decomposition's project (UA-038)
- **met** — the project comes from the epic, never the selection: `EpicDecompositionView.test.ts` › "takes the decomposition's project from the epic, never from the selection" and "… when the selection names none". order `test-first`; failing run `a3bca002`, `maven-2026-12-03-084836.log` (3 failed / 3915); fix `54ce5e6b`.
- **met** — a failed epic read shows the error pattern and sends no decomposition request: `EpicDecompositionView.test.ts` › "shows the error pattern and sends no decomposition request when the epic cannot be read". order `test-first`; `a3bca002`, same log; `54ce5e6b`.
- **met** — the query-free address shows the cut: `decomposition.spec.js` (`-Pe2e`), 292 passed / 75 skipped at `54ce5e6b`. order `test-first` as the spec assigns; the spec itself states it does not fail on a revert (the literal names that epic's project), so it is a pin of the address the app writes, not a failing-first proof.
- **met** — browser check: `/epics/platform-setup/decomposition` (direct and reloaded) requests `GET /api/v1/projects/plan-marshall/epics/platform-setup/decomposition` and no `pm-mcp-clients` request; the view shows that answer's 404 state; `/epics/relay-hardening/decomposition` shows the cut across the matrix. order `mutation-after`; restoring the literal requests `pm-mcp-clients` (`204-d2-platform-setup-before-en-light-1440.png`).

Review-driven additions (not Done-when clauses): a generation guard and two further tests keep a late read from storing the wrong project or stranding the skeleton (`d5a2ab1b`, `fc8320a0`, `8feb62a9`); an event-reload test proves `load(false)` reuses the epic's project.

Per-head test runs: pm-web-app tests green on `1e38d22a`, `615d5c25`, `a3bca002`, `533e2973`, `8feb62a9` (3922 tests at the end); `-Pe2e` green at `54ce5e6b`.

## 2. Personas and skills

- Persona `plan-marshall:persona-implementer` for D0, D1, D2 (per each deliverable's `Persona:` line).
- Domain skills per deliverable: `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`. None other named.
- skills added: `svelte-core-bestpractices`, `modern-web-guidance` — reason: the operator's standing rule of 2026-11-29, before the first `.svelte` change.

## 3. Hypotheses

- platform-setup's resource names `project_id: plan-marshall` — **confirmed**, `pm-mock-runtime/src/main/resources/scenarios/running-work.json:2318-2320`, and served in the browser request path.
- the epic resource is served for an epic whose cut is a draft — **confirmed** (`relay-hardening` resource beside its draft cut fixture; `getEpicResource` serves any control epic).
- `lib/test/runtimeState.ts` needs the new field — **refuted**; the field is optional.

## 4. Findings

- CodeRabbit inline `EpicDecompositionView.svelte:84` (major, stale resource read stores the wrong project) — fixed `d5a2ab1b`; thread replied and resolved.
- CodeRabbit inline `EpicView.svelte:342` (minor, a late read after unmount restores the title) — fixed `d5a2ab1b`; thread replied and resolved.
- Self-review: stale comment — fixed `d5a2ab1b`; vacuous destroy assertion — split and strengthened `533e2973`; missing event-reload test — added.
- Self-review round 2: a same-epic reload overtaking the first read stranded the skeleton — fixed `8feb62a9` (red test `fc8320a0`).
- Noted, no action: the project crumb can still pair `selectedProjectId` with the epic's `display_name` on a cross-project deep link — the spec documents this at line 227 and asks nothing of it.
- Noted: the `EpicIntentPanel` rewrite drops the first-read-pending coverage, a trade-off the spec's rewrite asks for.
- Refuted: "no screenshots" and "no e2e/verify evidence" — 19 captures exist at `.plan/temp/playwright-mcp/204-*`, and the build logs are under `.plan/local/plans/NO_PLAN/build-results/`.
- Sourcery refused on its quota (250,000 diff characters; optional bot) — no review obtained.

## 5. Reviewers

- `coderabbit` — reviewed `54ce5e6b` (COMMENTED; a second review at 10:52:22). `quota_limited`, `review_complete_after_handling`: both findings fixed and threads resolved, so that review stands for later heads and no re-trigger was posted. `review-gate` at the merge head `46d91b9e`: `merge_allowed: true`, 0 unresolved threads, 0 body findings.
- `sourcery` — refused on quota (optional, non-gating).

## 6. Operator questions

1. "Merge queue dequeued" — options: "Re-enqueue the same head (Recommended)", "Stop and hand over" — selected **"Re-enqueue the same head (Recommended)"**. The dequeue was merge-group run 47754479897 failing in `pm-operator`'s `WorkChatDialogueTest.streamEndFallsBackToPollingWithoutBlocking` (generated-data flake, seed printed) with `pm-web-app` skipped; the same head had passed the full local verify. The re-enqueue landed.

No free-text operator messages were sent during the run besides the status request.

## 7. Rule check

- `guard: none on this harness (unenforced)` — no guard log was read as evidence.
- Executor-skew: `match` (executor 0.1.2232, lane 0.1.2232 at start; the executor now reports 0.1.2248).
- Spec read: `spec_source: ledger_worktree`; no `spec_differ` marker (both copies identical at setup).
- Deviations recorded: (i) the plan's Standing Constraints explicitly require `./mvnw -pl pm-web-e2e verify -Pe2e`, `./mvnw verify` and `./mvnw verify -Ppre-commit` run as written, so those ran directly rather than through the build seam; (ii) a `-Ppre-commit` run froze when the machine slept and was killed (exit 143) and re-run green; (iii) the Playwright screenshots were written under the main checkout's `.plan/temp/playwright-mcp/` (the MCP workspace root), not the worktree's `.plan/temp`; both are under `.plan/temp`.
- No force-push, no rebase, no `git checkout --`, no `git stash`; the worktree was removed with `git worktree remove`, not `--force`.

## 8. Build server

Setup preflight: `ready` (registered). Routed `test -pl pm-web-app` builds ran `daemon_longpoll`; the spec's direct `./mvnw` runs ran in-process. No build fell back (`degraded`) and none needed a launch-fault retry. One queue wait was long (the daemon slot was busy); the builds completed. No `killed` build job.

## 9. Residue

- PLAN-191 L3-2 (the German "held" word) is deferred to the design session by the spec's 2026-12-03 re-grounding.
- Sourcery's optional review was not obtained (quota).
- The project-crumb pairing limitation at spec line 227 remains by the spec's own decision.
- The theme-readability audit is a push-to-main workflow, not part of this run.

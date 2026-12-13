envelope_version=1
sender_type=plan
sender_id=rb-218-start-documents-by-others
epic=ui-improvements
kind=landing
created=2026-12-04T02:36:19Z

```landing-facts
schema=landing-facts/1
plan_id=rb-218-start-documents-by-others
epic=ui-improvements
pr=#709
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

# PLAN-218 — StartView sources-step residue

PR #709 merged as `0e07b7b3` (queue run `47250401704`, success). The branch also merged `origin/main` (`e94c4e11`) before the PR.

## 1. Deliverables

### D1 — the sources step's fields are forms — met

- `Enter` in the issue field adds the issue — met, order `test-first`. Test `adds the issue by Enter in the issue field`. Failing run: commit `1bd460b6`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-03-201331.log` (0 calls on the unfixed code).
- `Ctrl+Enter` adds the description and `Enter` adds none — met, order `test-first`. Test `adds the description by Ctrl+Enter, and not by Enter`. Failing run: `1bd460b6`, same log.
- A _Move_ click posts nothing until _Add documents_ (or `Enter`) posts `documents_mode:move`; _Always_ posts `move_always` — met, order `test-first`. Tests `posts no documents mode until Add documents or Enter, then posts the chosen mode`, `posts move_always from Add documents when Always is checked`. Failing run: `1bd460b6`, same log (the radio click posted twice on the old code).
- It fails on a revert — met, order `test-first`. Same four tests and log.

Commit: `ec83f3b9` (+ `0e9b0dc6` formatting, `2dffa1f6` e2e field error, `5d434935`/`66d54bd7` self-review tests).

### D2 — the step marks follow the steps — met

- For an epic at the decomposition the ✓ mark is done and ③ is active; at ① neither — met, order `test-first`. Tests `shows the check done and the third step active at the decomposition (D2)` and `carries neither --done nor --active on the check mark at the sources step`. Failing run: commit `afad184f`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-03-202032.log` (received `--active`, expected `--done`).
- It fails on a revert — met, order `test-first`. Same log.

Commit: `01026681`.

### D3 — the project's own repository is never asked for — met

- With the project's read pending and the remote `plan-marshall/pm-mcp-clients-code`, submitting `#212` raises no grant and adds the issue once the read answers; fails on a revert — met, order `test-first`. Test `adds an issue of the own repository without a grant while the read is pending`. Failing run: commit `df617982`, `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-03-202452.log` (`add_issue` not called).
- `isOwnRepository` no longer guesses from the project id (the What clause) — met, order `mutation-after`. Test `asks for the grant when the project names no remote, even for its own repository name`; with the old fallback restored it fails: `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-03-225300.log` (grant modal missing).

Commits: `8e4497e7`, `099b7378`, `cbb75dc7`; tests `df617982`, `5d434935`, `66d54bd7`, `f9524549`.

### D4 — formatting, touch, browser check — met

- `npx prettier --check` for every changed file, the run cited — met, order `none`. `npm-2026-12-04-002646.log` (pm-web-app: `StartView.svelte`, `StartView.test.ts`, `StartView.scenarios.test.ts`), `npm-2026-12-04-002641.log` (pm-web-e2e: `start.spec.js`, `grant-modal.spec.js`).
- If `ActMenu` changed: `ActMenu.test.ts` shows the reason after a pointer activation — not applicable, order `none`. `ActMenu` is unchanged; the browser refuted the hypothesis.
- Browser check (scenario `projects-and-start`), de/en × dark/light × 1440×900 / 390×844 — met, order `mutation-after`. Screenshots/snapshots under `.plan/temp/playwright-mcp/218-*` (description, issue, documents before/after; `218-decomposition-after.png`; `218-touch-reason-before|after.png`; 8 matrix screenshots). The failing run came from mutating the committed fix at `0e9b0dc6`: `.plan/temp/playwright-mcp/218-mutation-after.json` shows `ctrlEnterAdded:false`, `issueAdded:false`, `issuePanelStillOpen:true`, `documents_mode` posted on a _Move_ click alone, and the ✓ mark `active`/not `done` with ③ inactive at the decomposition. The tree was restored and `git status` was clean.

## 2. Personas and skills

- Persona: `plan-marshall:persona-implementer` for D1–D4.
- Domain skills per deliverable: `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing` (no surface drift).
- Skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule 2026-11-29.
- Self-review rounds applied `plan-marshall:persona-code-reviewer`.

## 3. Hypotheses

- PLAN-53 residue confirmed: no `<form>`, raw `textarea`/`input`/radios, radios act on click (`StartView.svelte` at the base).
- `TextArea`/`TextField`/`RadioGroup`/`CheckField` do not forward `data-testid`; the spec's Claim 8 is contradicted (options selected by role and name) — confirmed.
- Step numbering: `stepNumber` returned 3 for both Started and decomposition — confirmed before the fix.
- The unawaited repository read and the project-id fallback — confirmed before the fix.
- A tap on a disabled add-menu entry shows no reason on touch — **refuted** at 390 × 844 with touch emulation: the tap focuses the entry and its reason becomes `display:block` (`218-touch-reason-after.png`). `ActMenu` is unchanged.

## 4. Findings

- Self-review round 1: F2 (the no-remote clause untested), F3 (duplicate submit), F4 (weaker selectors), F8 (Started mark unpinned) — fixed; F5/F6 (out-of-surface files, browser artifacts in the main checkout) reported here.
- Self-review round 2: N1 (guard untested, fixed with a discriminating test), N5 (field-anchored hint), N6 (the hint tracked `projectRemote`), N7/N8/N9 preferences — N7/N8 accepted, N9 noted.
- CodeRabbit: 2 findings, both fixed in `cbb75dc7`: the issue could post to an entry the view left during the read, and an edited reference could be posted. Two tests were proved discriminating against the unfixed code (`pm-web-app/maven-2026-12-04-010016.log`, 2 failures); both threads were replied to naming the commit and resolved.
- No finding remains open.

## 5. Reviewers

- **coderabbit** (required): reviewed `1a958b79` (marker `final_review_risk_coverage` source/covered `1a958b79`, `kind=reviewed`); 2 findings handled in `cbb75dc7`; threads resolved; check SUCCESS on the first head, NEUTRAL on the later heads, and the resolve marks it `review_complete_after_handling`, so no re-trigger was posted for the later heads.
- **sourcery** (optional): triggered twice, both times refused on quota ("request another review in 11 hours and 20 minutes"); SKIPPED.
- `review-gate --required-reviewer coderabbit` at `cbb75dc7`: `merge_allowed: true`, `all_handled`, 0 unresolved threads, 0 body findings.

## 6. Operator questions

None asked. No free-text operator messages during the run.

## 7. Rule check

- `guard: none on this harness (unenforced)`; the section-1 check is the run's own read.
- Spec read: `resolve` read the ledger worktree copy (`spec_source: ledger_worktree`); no `spec_differ` marker.
- `executor-skew`: `match` (executor `0.1.2235` = lane `0.1.2235`).
- Rule kept: every script call ran through `python3 .plan/execute-script.py …`; every build through the resolved Maven/NPM seams; every CI action through `plan-marshall:tools-integration-ci:ci`; no CI CLI, no `python3 -c`, no `sleep`, no shell file reads.
- Rule bent (reported): the first `npx prettier --write tests/start.spec.js` ran through the npm build seam with a relative `--working-dir` and wrote the **main checkout's** `pm-web-e2e/tests/start.spec.js` (repository files are only to be edited inside the worktree). I detected it immediately, restored the file from the untouched worktree copy with the file tools, verified `git status` in the main checkout was clean, and re-ran the formatter with an absolute worktree `--working-dir` (the worktree then carried the one-line quote-style change).
- Rule bent (reported): self-review round 1's sub-agent ran `./mvnw -pl pm-web-app verify` directly instead of the resolved build seam. The result corroborated the lane's own module run; it is the reviewer's own action and counts as a break of the executor rule.
- Environment calls outside the executor: `curl` to the mock's `/mock/pairing` (HTTP, not a repository file), and the Playwright MCP's own `browser_run_code_unsafe`/screenshot tools for the browser check.
- No session budget was used to skip a step. All restarts/re-dispatches: the two self-review sub-agents ran once each and reported; both were read in full.
- Shell `PM_MOCK_WEB_PORT=… PM_WEB_PORT=…` prefixes on the in-process Maven e2e runs (the resolved Maven seam has no env flag); the executor path form was kept.

## 8. Build server

- Setup preflight: `ready`.
- Mechanisms: `daemon_longpoll` for the routed module-tests, web-app `verify` and full `verify` runs; `in_process_fallback` for the npm `prettier` checks (`env_or_working_dir_set`), the e2e runs (`env_or_working_dir_set`), and the `-Ppre-commit` runs (the first fell back after the daemon's bound).
- Fallbacks: the routed `verify -Ppre-commit` hit `timeout` at the daemon's 1075 s bound (`timeout_source: explicit`) and was re-run in-process (green, 1769 s at the first head, 843 s at the final head); no launch-fault retries; no `killed` job.
- Gates at the final head `cbb75dc7`: `./mvnw verify` (583 s), `./mvnw verify -Ppre-commit` (843 s, 5718 tests, log `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-04-011413.log`, no rewrites), `PM_MOCK_WEB_PORT=22180 PM_WEB_PORT=22181 ./mvnw verify -Pe2e -pl pm-web-e2e -am` (476 s, log `pm-web-e2e/maven-2026-12-04-012824.log`). CI green at `cbb75dc7` after one rerun of a cancelled Maven Build run (`build / config` CANCELLED, not failed).

## 9. Residue

- The PR body's "Gates" section names the earlier head `1a958b79`; the later CodeRabbit fix (`cbb75dc7`) carried its own green gates, recorded here and in the progress file.
- Browser artifacts live in the main checkout's `.plan/temp/playwright-mcp/` (the MCP server's workspace), not the removed worktree's.
- The spec's Expected Surface omits `scripts/vocabulary-baseline.json` and `pm-web-e2e/tests/grant-modal.spec.js`, both forced by D1; a later plan should list them.
- Sourcery remains quota-limited for about 11 hours.

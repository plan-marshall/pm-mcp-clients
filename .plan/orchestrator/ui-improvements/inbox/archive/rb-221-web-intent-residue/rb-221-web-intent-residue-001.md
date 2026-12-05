envelope_version=1
sender_type=plan
sender_id=rb-221-web-intent-residue
epic=ui-improvements
kind=landing
created=2026-12-05T00:34:23Z

```landing-facts
schema=landing-facts/1
plan_id=rb-221-web-intent-residue
epic=ui-improvements
pr=#722
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=2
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
merged: #722 at `ba3b8b6617da25bd159a4f710185b15a9bec492b`

## 1. Deliverables

Spec read from `ledger_worktree` (no `spec_differ` marker).

**D1 — one reader, one notice: fully met.**

- One notice and one retry when both reads fail, both records stay, the retry reads each once — met; `test-first`; `PlanView.test.ts` "draws one failed-read notice and one retry when both reads fail on a live event"; red `69406313` (`maven-2026-12-04-180756.log`, job `feaca2f9c4fc409f98d693322612226b`); green `0f9fda1e`.
- One phase change costs one intent read and one outline read — met; `test-first`; "reads each record once for one phase change of the plan"; red `69406313` (same log); green `0f9fda1e`.
- The outline's first-read failure draws the `ErrorState`, not "not written yet" — met; `test-first`; "draws the outline's error state when its first read fails and the intent answered"; red `69406313`; green `0f9fda1e` (the case now also pins the error's place, `0b95c879`).
- A new revision says "the record changed" once, at the tab — met; `test-first`; "says the record changed once at the tab when a refresh answers new revisions"; red `69406313`; green `0f9fda1e`.
- Two refreshes answer out of order and the newer record stands — met; `mutation-after`; "keeps the newer records when the older read answers after a newer one"; the `request !== intentRequest` guards disabled at `0f9fda1e`, failing `maven-2026-12-04-195551.log:1302` (job `63013fd2109242d6b6018733da5c4c18`); green `29efc2b4`.
- The panels render the given record, read and subscribe never, and an expanded reason stays open — met; `test-first`; the two panel tests' record cases; red `69406313`; green `0f9fda1e`.

**D2 — names and states: not fully met (one Done-when not met as written, the operator's ruling).**

- The reason toggle is named by verdict and criterion — met; `test-first`; `PlanIntentPanel.test.ts` "names the reason toggle with its verdict and its criterion"; red at `a8c71bee`'s parent (`maven-2026-12-04-182625.log`, job `0207dd5d22df407e999e470659c4aab5`); green `4e614f90`.
- A record without a builder check draws no section — **not met as written**; the clause annotates `test-first`, but the guard shipped in `0f9fda1e`, so the only failing run is its revert (`mutation-after`): `PlanView.test.ts` "draws no builder-check section for a record that carries none"; `maven-2026-12-04-195934.log:1405` (job `5bd93391269f4fc5b90197f7d54130fa`), `AssertionError: expected <section …> to be null`; green `4e614f90`.
- A pending check with no question says so, with one keeps "questions wait" — met; `test-first`; `BuilderCheckList.test.ts`; red at `a8c71bee`'s parent; green `4e614f90`.
- The epic heads all-pending checks "Done when" and a decided one "Completion review" — met; `test-first`; `EpicIntentPanel.test.ts`; red at `a8c71bee`'s parent; green `4e614f90`.

**D3 — dead tests and fixture ids: not fully met (one Done-when not met as written, the operator's ruling).**

- No `/vote/i` and no `.status-label*` absence assertions — met; `none` (state verified in the diff; the reason for the removed `/vote/i` case is in `a15849e0`'s message and the panel test's header).
- The fixture keeps every panel id unique and each link inside its own theme — met; `test-first`; `+page.test.ts` "keeps every panel id unique across the themes, and each link inside its own theme"; red at `6a62dd6f`'s parent (`maven-2026-12-04-183523.log:1068`, job `260e3d06d4d5446ea9ceb87cc445371d`); green `4fe1ceac`.
- `idPrefix` names the `aria-controls` target — **not met as written**; the clause annotates `test-first`, but the prefix shipped in `0f9fda1e`, so the only failing run is its revert (`mutation-after`): `PlanIntentPanel.test.ts` "prefixes the ids it names when a page draws it more than once"; `maven-2026-12-04-183853.log:1114` (job `127f6b9b2cba4c9a84d5bca225054120`); green `4fe1ceac`.

**D4 — e2e and browser check: fully met.**

- The live-refresh case fails on the reverted plan filter, the one-notice case on the restored panel notices, the `relay-auth-v2` case on the unconditional builder list — met; `mutation-after`; mutant run `maven-2026-12-04-185413.log:523/526/531` (job `a8b0a74d6bd84a0ca4826a23951a7940`); green `44a0f74f`, `0b95c879` (`maven-2026-12-04-205749.log`) and the merge head.
- Browser check — met; `mutation-after`; 32 before and 32 after screenshots plus 16 snapshots under `.plan/temp/playwright-mcp/` (`221-web-intent-residue-{target}-{before|after}-{lang}-{theme}-{viewport}.*`), at 1440×900 and 390×844 in en/de and light/dark: the reason toggle is named `not met: the reason for AC-004` (en) and `nicht erfüllt: der Grund zu AC-004` (de), `relay-auth-v2` draws no builder section (before: it did), `/dev/components` has 14 panel ids with 0 duplicates and 20 links with 0 stray (before: 7 duplicate ids), and `relay-hardening` shows decided checks under "Completion review".

Per-head module-test runs recorded at `69406313`, `0f9fda1e`, `4e614f90`, `4fe1ceac`, `44a0f74f`, `a15849e0`, `0b95c879`, `29efc2b4`; full `verify`/`-Ppre-commit`/e2e at `c0c50f7c`, `0b95c879` and `29efc2b4` (the last is the comment-only head).

## 2. Personas and skills

Persona `plan-marshall:persona-implementer` applied for the production work; `plan-marshall:persona-module-tester` for the unit tests; `plan-marshall:persona-code-reviewer` for the self-review and every PR comment. Domain skills per deliverable as the spec declared: D1 and D2 `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`, `pm-documents:ref-asciidoc`; D3 the two frontend skills; D4 `pm-dev-frontend:javascript`. The global standing-constraint skills were loaded beside them: `svelte-core-bestpractices` and `modern-web-guidance` (`skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`).

Modern Web Guidance applied: `accessibility` — the reason toggle had only its repeated verdict word as its name, so a distinguishable accessible name was added (the guide's "Every interactive element … needs an accessible name"); `single-line-overflow` — the child task id is one token, so `white-space: nowrap` keeps it on one line (the guide's single-line rule).

## 3. Hypotheses

- The panels keep `expanded` across a record-prop change — confirmed: `PlanView.svelte` mounts them without `{#key}`, `PlanIntentPanel` keeps `expanded` as local `$state`, and the new case proves it.
- `page.route` 503 after the first answer makes the tab's refresh fail without a mock change — confirmed by the new e2e case.
- PLAN-211 has not landed — refuted: PLAN-211 (#708) landed; the plan panels' spinners carried labels before D1 removed their wait states.

## 4. Findings

- Self-review round 1 (B1–B4, should-fix 1–4, nits): fixed in `a15849e0` (e2e barrier, unprefixed `aria-controls` guard, the `/vote/i` reason, fused JSDoc, stale `intentEvents` comments) and `72f1e088` (the PLAN-208 Prettier drift); B3/B4 were the evidence-order defects, resolved by the operator's ruling (below); the D1 commit carrying D2/D3 code stays in history and is recorded here.
- PR review (27 threads, Sourcery + CodeRabbit; then 1 more on the second push): fixed in `0b95c879` — the intent catch continues to the outline read; the fixture guards superseded reads and keeps its records on failure; the epic draws no empty done-when section; a new outline-only notice case; the outline error's place asserted. Declined with reasons: a retry on the outline's first-read `ErrorState` (as specified, `announce={false}`), an outline without intent (out of scope), the pending-outline point (the tab's `intentSettled` gate keeps the panels off), two outages/two notices, `idPrefix`/`criterionHref` pairing, task-id clipping (the operator's fold is nowrap only), and the cross-link case (covered by the D3 case). The last thread's real defect (a false comment in the fixture) is fixed in `29efc2b4`.
- Every thread replied to and resolved; the review gate read `0` unresolved at the merge head.

## 5. Reviewers

- `coderabbit` (required, quota-limited, `review_complete_after_handling`): reviewed `c0c50f7c` (9 findings) and `0b95c879` (1 finding); its marker-bearing summary names `coveredCommitId=0b95c879…` with `kind=reviewed`; every finding handled. Its included allowance was spent, so the later head shows `CodeRabbit NEUTRAL (skipping)`; the done rule and `review-gate --required-reviewer coderabbit` admit the review on record.
- `sourcery` (optional): reviewed `c0c50f7c` twice (9 findings each) and the later pushes; every finding triaged above.

## 6. Operator questions

One question: "How should I grade these four Done-whens?" with options "grade as met, order mutation-after" and "grade as not met as written"; the operator selected **"Grade as not met as written"**. The question listed four clauses; two of them (D1's out-of-order case and D3's fixture unique-id case) turned out to be mischaracterised in my framing — D1's clause is annotated `mutation-after` by the spec and its mutation run exists, and the fixture case did have a `test-first` red run. The ruling is therefore applied to the two clauses whose annotation is `test-first` and whose only failing run is a revert: D2's no-builder-check clause and D3's `idPrefix` clause; D2 and D3 are consequently not fully met, and `deliverables_done` is 2 of 4. No free-text message was acted on.

## 7. Rule check

- `guard: none on this harness (unenforced)`.
- `executor-skew` verdict: `match` (executor 0.1.2235, lane 0.1.2235). `spec_source: ledger_worktree`, no `spec_differ`.
- Rule breaks this run, by its own actions: one `&&`/`||` chain in the first progress-file check; shell file listings and searches (`ls`, `grep -rl`) and shell reads of logs/guides (`tail`, `sed -n`, one `grep -E` in a pipeline) where the rule asks for the file tools; `npm run format:check` and `npx prettier --write` run directly because the build map has no format canonical; `curl` against the mock's pairing endpoint; the mock/app `start.sh`/`stop.sh` (the spec's browser procedure). Reads outside the repository: the installed lane text and its script, the build-server client skill and the two Modern Web Guidance files (the guides were copied into `.plan/temp/mwg/` before reading). No `sleep`, no `git stash`/`restore`/`checkout --`/`rebase`/force-push, no stash, no clone, no base worktree.
- The first full `verify` at `0b95c879` failed once on `pm-operator`'s `WorkChatDialogueTest.tearDown` (`DirectoryNotEmpty /tmp/pm.../b`), a module this plan does not touch; the immediate re-run was green (job `b368124221494e03b21c9d24f8232f87`), and CI's integration tests at the same head are green.
- No restart, killed sub-agent or re-dispatch occurred; the self-review sub-agent ran once and returned a report.

## 8. Build server

- Setup preflight on the worktree: `ready`.
- Every build requested the default routing and resolved `routed` (`mechanism=daemon_longpoll`), `serialization=daemon-scheduled`; no degradation and no launch-fault retry. Counts: module-tests 12, full verify 3, `-Ppre-commit` 4, e2e 3, mutated e2e 1, plus the mutated module-tests runs 4.
- One job (`d87c5a62480742e1aab8a5513a909db0`) was interrupted by a compile error in my own edit and re-submitted; another (`5069851afda443d282f5b4b46a26219d`) failed on the `pm-operator` temp-dir flake and was re-run green. No `killed` job.
- The e2e runs supplied the plan's ports as `-Dpm.mock.webPort=22210 -Dpm.web.port=22211` through the build executor (the daemon does not receive the client's environment), which sets the same variables for Playwright.

## 9. Residue

- `npm run format:check` still reports many files across `pm-web-app`; only `PlanView.svelte`/`PlanView.test.ts` (the operator's folded target) are Prettier-clean now. The repository has no CI gate for it.
- The D1 fix commit `0f9fda1e` also carried D2's builder-check guard and D3's `idPrefix`; history was not rewritten, which is why two clauses could not be `test-first`.
- The `pm-operator` `WorkChatDialogueTest` teardown flake above is a local-environment observation, not reproduced on CI.

# Landing Analysis: PLAN-222 — The Fresh Mock and Lock-Matched Dependencies Before the Browser Suite

epic: ui-improvements
workstream: WS-02
pr: #660 (merge commit `166fadae`, parent `3cd2db64`)

> Landing record for PLAN-222 `e2e-fresh-mock-and-deps`, a runbook-lane plan (sender `rb-222-e2e-fresh-mock-and-deps`,
> message `…-001.md`, created 2026-12-01T20:16:00Z). Written after the message was checked against git and the merged
> tree (the message is a lead, never a fact). 9 files, +536/−30. A level-3 read-only leaf read the diff in three layers;
> the orchestrator re-read the contested point (`fresh-state.test.js:60-75`, `fresh-state.js:100-117`, `start.sh:51-66`)
> and it holds.
> **The headline: all three deliverables are met in the merged tree and the lane's `deliverables_done=3` is right. No code
> defect. One test gap (the stamp-equals-mtime tie is untested, so the lane's own `>` to `>=` mutation survives at the
> head), and one ledger-honesty gap: the lane's §1 calls the `-Pe2e` runs "green" while §9 admits the full suite was red
> in a different set on four runs and never shown red on `main`.**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 — the mock is rebuilt when stale; a browser-free test runs in the default build | met | `fresh-state.js:92-117` mirrors `start.sh:51-66` (same inputs, same stamp; the JS compares in ms, `start.sh` in whole seconds, so a file `start.sh` calls stale is stale in JS too); `global-setup.js:63-105` discards both class directories, runs `./mvnw compile dependency:build-classpath … -pl pm-mock-runtime -am`, writes the stamp; the default build runs the test through `package.json:14` (`test:setup`) and `pom.xml:86-95` (execution `npm-setup-test`, an added execution of the existing frontend plugin, no new plugin); 15 tests |
| D2 — the suite stops when `pm-web-app/node_modules` does not match its lock | met | `appDependencyMismatches` (`fresh-state.js:123-153`); `playwright.config.js:11-16` throws before `defineConfig` |
| D3 — `CLAUDE.md` and `AGENTS.md` say what the suite guarantees | met | `CLAUDE.md:44-52`, `:120-121`, `AGENTS.md:27-31` match `global-setup.js:47-58`, `:63-105` and the config check; no claim the code fails to deliver |

Deviation: the spec names `scenarios/web-pairing.json`, which is not a file (an alias of `onboarding#web.pair` in `onboarding.json`); the touched file is `onboarding.json` and the rebuild line names it. Legitimate. Test-first order is plausible from the branch history (`7c5052a2` tests and a classes-only stub before `a433a759`; `a9125e31` tests and a `return []` stub before `e879c834`); the cited log files are not in this repository, so the red counts are the lane's word.

## Three-Layer Analysis

### Layer 1 — Specified
As in the table: nothing unmet.

### Layer 2 — Implemented
- Files: exactly the spec's Expected Surface; `start.sh` carries three comment lines only.
- No dependency or plugin added (`package.json` scripts only; `pom.xml` one new execution of the existing plugin); no test deleted or relaxed.
- Drift: the `AGENTS.md` addition is five lines, not "one line", and adds the reuse and assigned-port rules (accurate).

### Layer 3 — Correct
- **L3-1 (minor, test gap, re-read):** `28f218c0` set the stamp to `STAMP+10` while every input stays at `STAMP` (`fresh-state.test.js:60-75`), so no test has an mtime equal to the stamp. The lane's D1.2 mutation (`>` to `>=`, `fresh-state.js:107`, `:114`) therefore survives at the head. `start.sh` uses a strict `-gt`, so equal means fresh. A tie case is missing.
- L3-2 (minor): no default-build test covers the wiring in `playwright.config.js:11-16` or the build branch of `global-setup.js`; only the lane's manual `-Pe2e` mutation did. Only `pm-api/target/classes` is tested for "class newer"; `pm-mock-runtime/target/classes` and the two module POMs are not.
- L3-3 (minor, check limits): the dependency check reads npm metadata, not `node_modules` contents; an absent `optional: true` entry is tolerated even when it should exist on the platform (a missing rollup or esbuild binary is not caught); `npm install foo` (an extraneous package) stops the run. `CLAUDE.md` says "lock metadata".
- L3-4 (minor, conservative over-firing, INFER): any normal Maven build of `pm-api` or `pm-mock-runtime`, or a stray `.DS_Store` under `src/main`, makes the next `-Pe2e` rebuild once (about 12-30 s). Parity with `start.sh`; not a defect.
- Nits: stale line references made by the PR itself (`global-setup.js:82` says `start.sh:73`, now `:76`; `fresh-state.js:5` cites `start.sh:33-77`; the reason `class newer than the last build` names no path); `execFileSync` has no timeout (a hung Maven blocks `globalSetup`, as in `start.sh`); `JSON.parse` of the lock or hidden lockfile gives a raw error, not the friendly message. After a failed build the classes are already discarded and the stamp is old, so the next run rebuilds (good).
- No injection: `execFileSync('./mvnw', [array], {cwd})` has no shell.
- The `playwright.config.js` change runs at config load; it does not touch `lint` or `test:ports-guard`.

### The residue claim (reds on the lane's machine)
The lane's four `-Pe2e` runs gave 7, 2, 3 and 1 reds, a different set each time, in specs this PR does not touch. The diff touches no spec, no `pm-web-app` and no helper; the setup change only governs which classes and classpath the mock starts from, and the single-use pairing code already consumed points at test-state coupling, not staleness. Probably pre-existing (INFER); **no baseline run on `main` exists**, and the Standing Constraint asked for "full suite green at the head, or every red recorded and shown to be present on main". The reds are recorded, not shown on main. A ledger-honesty gap, not a code one. Consequence for PLAN-229 D5: a "valid `-Pe2e` run" for timing is still not a given on this machine.

### Conformance to the Project's Own Rules
- Skills: the declared domain skills (`pm-dev-frontend:javascript`, `:jest-testing`, `pm-dev-frontend-cui:cui-javascript-project`) are claimed loaded "as standards"; unverified.
- Read-class shell file operations (about 60 `grep`/`sed`/`tail`/`cat`/`ls` calls) against the rule that says file tools only; the lane says so. `touch`, `mv` and `rm` were used where the spec prescribes a file-state change.
- The mailbox read command `resolve` emits (`--plan-id 222-e2e-fresh-mock-and-deps`) is refused as `invalid_target_plan` (the plan-id pattern forbids a leading digit); the lane read it under `plan-222-…`. Same defect a previous lane hit.
- Builds ran through the daemon (24 `daemon_longpoll`, 0 in-process); two bound expiries (1593 s, 2400 s) recorded.

## Declaration Currency

Staged specs naming a file changed by `166fadae` (informational; each re-grounded at emission):
- PLAN-229 (RUNNING; stale in these places): Expected Surface names `playwright.config.js`, `pm-web-e2e/package.json`, `CLAUDE.md`; Overlaps still calls PLAN-222 "running"; D5's interim `npm ci` and `./mvnw -q compile` and its "blocked if PLAN-222 not landed" clause are moot; the `playwright.config.js:7-31` reference is now `:30-35` for `webServer` in a 42-line file; D6's "add the sentence to CLAUDE.md" now extends a nine-line Playwright block (`CLAUDE.md:44-52`); `test:ci-strict` is now `ports-guard && test:setup`, and `test:theme` is added beside it. The lane reads the files itself.
- PLAN-223 (RUNNING): Re-Grounding still has the interim `npm ci` and `compile` steps "until PLAN-222 lands"; unnecessary now, harmless.
- The other staged plans (PLAN-221 to 228) were not swept by the leaf; `corpus cross-check` lists PLAN-226 (`doc/design/web-app/theme-readability.adoc`) against PLAN-229 only.

## Metrics and Anomalies

`complete: false` on `total_tokens` and `plugin_version` (`opencode`, `deepseek-v4.1-flash/high`, a harness fact). `sonar_open_new_issues=0`. CodeRabbit refused on quota four times, then reviewed three heads; every finding handled and every thread resolved; Sourcery refused, later approved (optional). The PR was dequeued once by a generator-seeded `pm-api` flake (`EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort`, a module the PR does not touch) and re-enqueued on the operator's answer.

## Routing and Merge Behavior

Merged through the queue as #660 at `166fadae` (first merge-group run failed on the flake above).

## Reconciliation Actions

- [x] queue `PLAN-222` → shipped, row stamped (`pr` 660, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: the tie-case gap and the `-Pe2e` suite's unproven baseline
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

1. The `-Pe2e` suite's four different red sets on the lane's machine are not shown on `main`; PLAN-229 D5 will meet the same suite. The operator's word whether a plan should establish the baseline (a run on a clean `main` checkout) or whether D5 alone proves it.
2. A tie case and the config and class-dir cases for `fresh-state.test.js` (L3-1, L3-2), with the stale references; tests and comments only. Fold into a later `pm-web-e2e` plan; nothing staged.
3. Open question 11 is closed by this landing (the fix landed); the valid-run path is the one `CLAUDE.md:44-52` documents.

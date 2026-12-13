# PLAN-222: The e2e Suite Runs on a Fresh Mock and Stops on Stale Web Dependencies

epic: ui-improvements
workstream: WS-02

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-30 on the operator's decision of 2026-11-30, open item 2 ("a small plan e2e-fresh-mock-and-deps (WS-02): the e2e global setup recompiles a stale mock and stops on node_modules out of step with package-lock; CLAUDE.md/AGENTS.md lines follow"), and named among the owed stagings in open item 8. Its source is the epic.md Open Defect "The local `-Pe2e` run uses stale state (recorded 2026-11-30)", together with open question 11 and PLAN-179's hypothesis about `chrome.spec.js:31` (`landings/PLAN-179.md`). Grounded at `origin/main` `ae80c281`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `ae80c281`. It is held behind PLAN-220, like every other plan of the epic (the operator, 2026-11-30).

## Objective

`./mvnw verify -Pe2e -pl pm-web-e2e -am` (`CLAUDE.md:44-45`) builds only the root and `pm-web-e2e`. `pm-web-e2e` depends on no module (`pm-web-e2e/pom.xml`, no `<dependencies>`), so the run tests whatever `pm-mock-runtime`, `pm-api` and `pm-web-app/node_modules` happen to be on disk:
- **The mock is compiled only when its classes are missing.** `global-setup.js:60-69` compiles only when `pm-mock-runtime/target/classes` is absent. It uses a bare `mvn`, not `./mvnw`, and it never checks `pm-api/target/classes`, which the mock's classpath puts first (`:88-92`). A scenario, a record or a catalogue text changed since the last compile is served stale. The classpath is resolved through a second bare `mvn … exec:exec` on every run (`:71-86`).
- **Nothing checks `pm-web-app/node_modules`.** Vite is started with `npm run dev --prefix ../pm-web-app` (`playwright.config.js:18-22`). That directory is installed only by a Maven build of `pm-web-app` (`pm-web-app/pom.xml:53-67`, `npm ci`), and this command does not build `pm-web-app`.
- **What this cost on 2026-11-30.** The operator's run used a `node_modules` from 11-19 that lacked `marked` (a dependency since #598 `bdaf6f26`, `pm-web-app/package.json:56-57`), which gave 15 Vite import failures. It also used mock classes from 11-26 that lacked what #644 `788039b6` added (in `pm-api` main and in `pm-mock-runtime`, including `scenarios/running-work.json`). Result: 21 of 556 failed, which decides nothing.

The rule (the operator, 2026-11-30):
- Before the suite starts, the setup recompiles the mock whenever its sources, its scenarios or its POMs are newer than its last build.
- It stops with "run `npm ci` in `pm-web-app`" when `pm-web-app/node_modules` does not match `pm-web-app/package-lock.json`.
- A test that needs no browser proves each check, and it runs in the default Maven build.
- `CLAUDE.md` and `AGENTS.md` say what the setup now guarantees.

**Decisions of this spec (on the operator's "measure and decide in the plan"):**
- **Mock: recompile only when stale, by the rule the repository already has.** `pm-mock-runtime/start.sh:33-77` already rebuilds:
  - when `target/classes`, `target/classpath.txt` or `target/.build-stamp` is missing;
  - when a file under `pm-mock-runtime/src/main`, `pm-api/src/main` or one of the three POMs is newer than the stamp;
  - when a class under either `target/classes` is newer than the stamp (an IDE compile; it discards the classes because of the Lombok `super()` defect).
  - It rebuilds with `./mvnw compile dependency:build-classpath -Dmdep.outputFile=<tmp> -pl pm-mock-runtime -am` and then touches the stamp.
  - The suite takes the same rule, the same command and the same stamp files. Both ways of starting the mock then agree on what "fresh" means, and the fresh path needs no Maven start at all: the classpath is read from `target/classpath.txt`, which removes today's `exec:exec` Maven start.
  - "Always" was rejected. It is at least one Maven start per run, and under `start.sh`'s discard rule it is a full recompile of `pm-api` and the mock every time.
  - The lane measures the cost and reports it (D1). The decision does not hinge on the number.
- **Dependencies: compare npm's hidden lockfile with the lock.** `npm ci` writes `node_modules/.package-lock.json`, which lists every installed package. The check passes only when:
  - every `packages` entry of `pm-web-app/package-lock.json` other than the root `""` is in the hidden lockfile with the same `version`;
  - an entry marked `optional: true` (a binary for another platform) may be absent;
  - the hidden lockfile has no entry that the lock lacks;
  - an absent hidden lockfile (or an absent `node_modules`) counts as a mismatch.
  - Why not `npm ls`: it checks against `package.json` ranges, not the lock, so a tree with other versions in range passes. It also needs a child process and `npm` on the path. The comparison needs neither, reads two JSON files and takes milliseconds.
  - Measured read-only on the main checkout while drafting: the comparison names exactly `node_modules/marked` as absent, finds 0 version differences and 0 extra entries, and tolerates 24 absent optional entries. It catches the operator's case and nothing else.
- **Where the dependency check runs: before Vite starts.** Playwright `1.64.1` (`pm-web-e2e/package-lock.json:1055-1056`) runs plugin setup, which includes the `webServer`, before the global setup (`createGlobalSetupTasks`, `node_modules/playwright/lib/runner/index.js:6509-6516` of the installed 1.64.1). With `node_modules` absent, as in a fresh lane worktree, Vite's start fails before any global setup runs. The check is therefore called at the top of `playwright.config.js`, which is loaded before the web server starts. The mock check stays in `global-setup.js`.

## Deliverables

1. **The mock is rebuilt when stale, by `start.sh`'s rule, and a browser-free test runs in the default build**
 - What:
   - A module `pm-web-e2e/scripts/fresh-state.js` (name free) exports `mockBuildNeeded(rootDir)`. It returns the reason (`classes missing`, `classpath missing`, `stamp missing`, `<path> newer than the last build`, `class newer than the last build`) or `null`. The rule is `start.sh:48-63`:
     - the sources are `pm-mock-runtime/src/main/**` (scenarios included), `pm-api/src/main/**` (catalogue included), `pm-mock-runtime/pom.xml`, `pm-api/pom.xml` and the root `pom.xml`;
     - the classes are `pm-mock-runtime/target/classes` and `pm-api/target/classes`;
     - the stamp is `pm-mock-runtime/target/.build-stamp`;
     - the doc comment names `start.sh` as the other copy of the rule.
   - `global-setup.js`, after the reuse branch (`:46-58`, unchanged), replaces `:60-86`. When a rebuild is needed it logs the reason, discards both `target/classes` directories, runs `./mvnw compile dependency:build-classpath -Dmdep.outputFile=<tmp> -pl pm-mock-runtime -am` from the root, moves the file to `pm-mock-runtime/target/classpath.txt` and touches the stamp, just as `start.sh:65-77` does. When none is needed it logs that the mock classes are current.
   - The classpath is `pm-mock-runtime/target/classes`, then `pm-api/target/classes`, then the contents of `classpath.txt`. The module classes stay first (`:88-92`), so an installed `pm-api` snapshot never shadows them. No bare `mvn` remains in `pm-web-e2e`. The descriptor (`:137-153`) still records the classpath that `tests/helpers/mockRuntime.js` restarts with.
   - A failed Maven run stops the setup with its exit status. It never falls back to old classes.
   - Test home: `pm-web-e2e/scripts/fresh-state.test.js` on Node's built-in `node:test` and `node:assert` (no dependency).
     - It sits outside `tests/`, so Playwright never collects it (`playwright.config.js:7`).
     - A script `test:setup` (`node --test scripts/fresh-state.test.js`) runs it.
     - `test:ci-strict` (`package.json:17`) runs `test:ports-guard` and `test:setup`, and its `//test:ci-strict` note (`:16`) says so.
     - A new execution `npm-setup-test` of the existing `frontend-maven-plugin` at phase `test`, beside `npm-ports-guard` (`pom.xml:76-85`), runs it in the default build. This is a new execution, not a new plugin.
   - The lane measures and reports in the PR body and in the landing message:
     - the wall time of the fresh path (the check alone);
     - the stale path (discard plus compile);
     - for the record, a no-op `./mvnw -q compile -pl pm-mock-runtime -am`, the "always" alternative.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend-cui:cui-javascript-project
 - Done when:
   - `fresh-state.test.js` builds a fake root under `os.tmpdir()` and sets every mtime with `fs.utimesSync`, never by waiting. It asserts a rebuild for: missing classes; missing `classpath.txt`; missing stamp; a scenario JSON under `pm-mock-runtime/src/main/resources/scenarios` newer than the stamp; a catalogue file under `pm-api/src/main/resources/messages` newer than the stamp; a POM newer than the stamp; a class newer than the stamp; and no rebuild when everything is older than the stamp. The scenario, catalogue and class cases fail against the old rule (classes directory missing only) put in its place (evidence order: `test-first`).
   - The default `./mvnw -pl pm-web-e2e verify -am` log shows `npm-setup-test` running the test with its count. With one assertion of the rule broken in `fresh-state.js`, that build fails (evidence order: `mutation-after`, the mutation named).
   - Two `-Pe2e` runs on this plan's ports in the lane's worktree, both logs cited: after `touch pm-mock-runtime/src/main/resources/scenarios/web-pairing.json`, the log shows the rebuild line with that path and the `./mvnw` compile; the run right after it shows "current" and no Maven start. With the old `:60-69` restored, the first run shows no rebuild (evidence order: `mutation-after`).
2. **The suite stops when `pm-web-app/node_modules` does not match its lock**
 - What:
   - `fresh-state.js` exports `appDependencyMismatches(appDir)`, which implements the comparison of the Objective and returns the differing entries (`<key>: absent`, `<key>: <installed> ≠ <locked>`, `<key>: not in the lock`, or `node_modules/.package-lock.json: absent`). It also exports a message builder that names `pm-web-app/node_modules` and `pm-web-app/package-lock.json`, the first five entries and the remedy "run `npm ci` in `pm-web-app`".
   - `playwright.config.js` calls it at the top, before `defineConfig`, on `../pm-web-app`, and throws an `Error` with that message when the list is not empty.
   - The setup never installs, never runs `npm install` and never touches `pm-web-app/node_modules`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend-cui:cui-javascript-project
 - Done when:
   - `fresh-state.test.js`, on fixture lock files written to a temp dir, asserts: identical gives no mismatch; an entry absent from the hidden lockfile (`node_modules/marked`) is named; a version difference is named; an extra installed entry is named; an absent hidden lockfile is named; an absent `optional: true` entry is no mismatch; the message contains `npm ci` and `pm-web-app`. Each case fails with the check replaced by `return []` (evidence order: `test-first`).
   - A `-Pe2e` run in the lane's worktree with `pm-web-app/node_modules` absent (before its first full build, or moved aside and put back) stops before any test with the message, log cited. With the call in `playwright.config.js` removed, the same run fails at the `webServer` start instead (evidence order: `mutation-after`).
3. **`CLAUDE.md` and `AGENTS.md` say what the suite now guarantees**
 - What:
   - `CLAUDE.md:44-45` (Build, Playwright suite) keeps the command. It adds that before the suite starts: the run stops with "run `npm ci` in `pm-web-app`" when `pm-web-app/node_modules` does not match its `package-lock.json` (it never installs); the global setup rebuilds `pm-api` and `pm-mock-runtime` when their sources, scenarios or POMs are newer than the last mock build (the rule of `pm-mock-runtime/start.sh`). "the default build runs lint and the ports guard … only" becomes "lint, the ports guard and the setup-check tests".
   - `CLAUDE.md:112-114` (Web Standards) names `test:ports-guard` and `test:setup` as the browser-free tests of `pm-web-e2e`.
   - `AGENTS.md` has no e2e line today (`AGENTS.md:1-75`). It gains one line in § Ports (after `:25`): a `-Pe2e` run (`CLAUDE.md`, Build) rebuilds a stale mock itself and stops on a `pm-web-app/node_modules` out of step with its lock; run `npm ci` in `pm-web-app` when told, and never take another port for it.
 - Persona: plan-marshall:persona-documenter
 - Skills: pm-documents:ref-documentation
 - Done when: under the runbook lane, `pm-documents:ref-documentation` `docs review` of the two files runs clean, and each changed line names only behaviour that D1 and D2 have built, re-read at the head (evidence order: `none`).

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-web-e2e verify -am`;
- the full `./mvnw verify`. It also installs `pm-web-app/node_modules` in the worktree, so run it before the green `-Pe2e` run;
- `PM_MOCK_WEB_PORT=22220 PM_WEB_PORT=22221 ./mvnw -pl pm-web-e2e verify -Pe2e -am`. The full suite is green at the head, or every red is recorded with its log and shown to be present on `main` too;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- No Java changes, so there is no coverage run.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22220`, app port `22221` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** This plan changes test tooling, not the app. The `-Pe2e` logs of D1 and D2 are the evidence. The plan touches no `pm-web-app` client code, so the two web-skill rules do not apply.
- **No new dependency or plugin.** Use `node:test`, `node:assert`, `node:fs` and `node:child_process` only. Add an execution to the existing `frontend-maven-plugin` and no plugin.
- **Web standards of `CLAUDE.md`:** ES modules; the flat ESLint config (the new files pass `npm run lint`); no timer wait in a test (mtimes are set with `fs.utimesSync`; the existing ready poll of the setup, `global-setup.js:118-126`, is setup code, not a test, and is not this plan's); the scripts `lint`, `format`, `test`, `test:ci-strict` and `quality` stay.
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` or `.md` file.
- **Keep the change minimal:**
- Only the freshness of the mock and of the web dependencies.
- The reuse of a mock already running on the default port (`global-setup.js:46-58`) stays as it is: the setup cannot rebuild a process it did not start.
- `start.sh` keeps its rule. At most it gains a comment naming the JS copy.
- `chrome.spec.js:31` is not claimed fixed: whether it was a stale-mock effect is still a hypothesis. Record what the head's run shows.
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). `pm-web-e2e` sets `sonar.skip` (`pom.xml:24`), so say which files were analysed.
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved; a bot reply that says it is not marking a finding as addressed keeps that finding open until it is answered;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **No commit after the pull request enters the merge queue** (lesson `2026-11-29-22-003`).
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree, and the three measured costs of D1; it is written into the ledger worktree's inbox, never the main checkout's.

## Claim Labels

- OBSERVED: the setup compiles the mock only when `pm-mock-runtime/target/classes` is missing, with a bare `mvn -pl pm-api,pm-mock-runtime compile -DskipTests`; it resolves the classpath through a second bare `mvn -q … exec:exec` with a fallback, and puts both module class directories first — read at `pm-web-e2e/global-setup.js:60-69`, `:71-86`, `:88-92`; the reuse branch returns before any compile (`:46-58`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-web-e2e/global-setup.js: reuse branch returns at :46-58; compile only if target/classes missing, bare mvn at :63-69; bare mvn -q exec:exec with fallback :71-86; both class dirs first :88-92.
- OBSERVED: Vite is the `webServer` (`npm run dev --prefix ../pm-web-app`), and the global setup is `./global-setup.js` — read at `pm-web-e2e/playwright.config.js:17-22`; Playwright collects only `./tests` (`:7`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: playwright.config.js: webServer npm run dev --prefix ../pm-web-app at :18-23 (one line later than cited), globalSetup ./global-setup.js :17, testDir ./tests :7.
- OBSERVED: `pm-web-e2e` declares no dependency; its default build runs `npm ci` (own module), `lint` and `test:ports-guard`, and Playwright runs only under `-Pe2e` — read at `pm-web-e2e/pom.xml:45-85`, `:111-135`, `:175-180`; the reactor order puts `pm-mock-runtime` and `pm-web-app` before `pm-web-e2e` (root `pom.xml:30-36`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-web-e2e/pom.xml has no dependencies block; npm ci :60-62, npm-lint :66-75, ports-guard :76-85; playwright exec :111-135, -Pe2e profile :175-180; root pom.xml modules put mock-runtime, web-app, web-e2e last (:33-35).
- OBSERVED: `pm-web-app/node_modules` is installed only by a build of `pm-web-app` (`pm-web-app/pom.xml:53-67`, `npm ci`); `marked` is a runtime dependency (`pm-web-app/package.json:56-57`; lock `package-lock.json:2822-2823`), added by #598 `bdaf6f26`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-web-app/pom.xml npm ci :51-67; package.json:56-57 dependencies marked ^18.3.0; lock :2822-2823 marked 18.3.0; bdaf6f26 (#598) diff adds marked ^18.3.0.
- OBSERVED: `pm-mock-runtime/start.sh` holds a staleness rule and a rebuild: stamp, sources and class checks at `:33-63`; discard, then `./mvnw compile dependency:build-classpath -Dmdep.outputFile=… -pl pm-mock-runtime -am`, then the stamp, at `:65-77`; classpath from `target/classpath.txt` at `:291`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-mock-runtime/start.sh: stamp/source/class checks :33-63; rm -rf classes then ./mvnw compile dependency:build-classpath -pl pm-mock-runtime -am then touch stamp :65-77; CP from target/classpath.txt :291.
- OBSERVED: #644 `788039b6` changed `pm-api` main (`IntentJson.java`, `PlanIntentResource.java`, four catalogue files) and `pm-mock-runtime` main (`MockRuntimeEngine.java`, `scenarios/running-work.json`) — `git show --stat 788039b6`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: git show --stat 788039b6 lists IntentJson.java, PlanIntentResource.java, common/intent .de/.en properties, MockRuntimeEngine.java and scenarios/running-work.json (pm-api and pm-mock-runtime main).
- OBSERVED: the web scripts `test:ports-guard` and `test:ci-strict` and the latter's note — read at `pm-web-e2e/package.json:13`, `:16-17`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-web-e2e/package.json:13 test:ports-guard, :16 the //test:ci-strict note, :17 test:ci-strict delegates to the ports guard.
- OBSERVED: `CLAUDE.md:44-45` and `:112-114` name only lint and the ports guard as the default checks of `pm-web-e2e`; `AGENTS.md` names no e2e command (`AGENTS.md:1-75`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: CLAUDE.md:44-45 and :111-114 name only lint and the ports guard as default pm-web-e2e checks; AGENTS.md (75 lines) has no e2e command, only Playwright MCP notes at :27-75.
- OBSERVED (Playwright, not `origin/main`): the pinned Playwright is `1.64.1` (`pm-web-e2e/package-lock.json:1055-1056`); in the installed 1.64.1, plugin setup (`webServer`) runs before `globalSetups` (`node_modules/playwright/lib/runner/index.js:6509-6516`)
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-web-e2e/package-lock.json:1055-1056 playwright 1.64.1; installed node_modules/playwright/lib/runner/index.js:6509-6516 createGlobalSetupTasks puts createPluginSetupTasks before the globalSetups tasks.
- OBSERVED (local, the main checkout, 2026-11-30; not on `origin/main`): `pm-web-app/node_modules/.package-lock.json` dated 11-19, `node_modules/marked` absent; the D2 comparison gives exactly one mismatch, 0 version differences, 0 extra entries, 24 absent optional entries; `pm-mock-runtime/target/.build-stamp` dated 11-26, older than #644
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: pm-web-app/node_modules/.package-lock.json dated Nov 19, node_modules/marked absent; recomputed vs package-lock: 25 absent = marked + 24 optional, 0 version diffs, 0 extra; .build-stamp Nov 26 vs #644 788039b6 dated 2026-11-30.
- HYPOTHESIS: the no-op `./mvnw -q compile -pl pm-mock-runtime -am` costs several seconds to tens of seconds, and the fresh-path check costs milliseconds — confirm by D1's measurement; the decision does not change on the number
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: HYPOTHESIS about the cost of a no-op mvn compile and the fresh-path check; needs D1's timing measurement, no source reading settles it.
- HYPOTHESIS: `chrome.spec.js:31` (PLAN-199, PLAN-179) was a stale-mock effect — not to be claimed; record what the head's `-Pe2e` shows
  - verdict: unverifiable | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: HYPOTHESIS whether chrome.spec.js:31 was a stale-mock effect; confirm/refute needs a -Pe2e browser run at head.

## Expected Surface

- OBSERVED: `pm-web-e2e/global-setup.js` — present at `ae80c281`
- OBSERVED: `pm-web-e2e/playwright.config.js` — present at `ae80c281`
- OBSERVED: `pm-web-e2e/package.json` — present at `ae80c281`
- OBSERVED: `pm-web-e2e/pom.xml` — present at `ae80c281`
- OBSERVED: `CLAUDE.md` — present at `ae80c281`
- OBSERVED: `AGENTS.md` — present at `ae80c281`
- HYPOTHESIS: `pm-web-e2e/scripts/fresh-state.js` — new (name free)
- HYPOTHESIS: `pm-web-e2e/scripts/fresh-state.test.js` — new
- HYPOTHESIS: `pm-mock-runtime/start.sh` — only a comment naming the JS copy of its rule, if any

## Dependencies and Sequencing

- **Depends on:** nothing in code. Held behind PLAN-220 with every other plan (the operator, 2026-11-30).
- **Emit early after the hold:** every staged web plan runs `-Pe2e` as evidence; landing this first makes those runs test the tree they are on, and turns open question 11 (a valid `-Pe2e` run on `main`) into the plain documented command.
- **Overlaps:** 0 code files with PLAN-202 to PLAN-219 and with PLAN-220; open PRs #646 and #498 touch none of these files.
- **Closes on landing:** the Open Defect "The local `-Pe2e` run uses stale state". The `chrome.spec.js:31` question stays where it is.
- **Design question for later (not this plan):** `start.sh --build-only` as the single implementation of the staleness rule, instead of a bash and a JS copy.

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-222-e2e-fresh-mock-and-deps.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

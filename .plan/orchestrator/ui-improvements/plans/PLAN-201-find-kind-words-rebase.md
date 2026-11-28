# PLAN-201: Bring PR #405 (find: the kind word, the project sentence, `Esc`) onto `main`

epic: ui-improvements
workstream: WS-05

> Staged plan spec, one shippable unit of work, for the `runbook` lane.
> - Staged 2026-11-28 on the operator's word: "Stage a runbook lane to rebase #405. It must be the next plan".
> - Grounded by the orchestrator at `origin/main` `b059e152`, with the code as of `33aed802`. Line numbers are at that commit.
>
> This spec is SELF-SUFFICIENT. **It adds no dependency.**

## Objective

PR #405 (`fix(find): name a match's kind from the catalogue, and say what a project match opens`) has been open since 2026-11-11.
- It is on branch `fix/84-find-kind-words`, one commit `33a396b3` on base `1b938f37`. It carries the self-review fixes of PLAN-84 (#397).
- It never merged:
  - it is 211 commits behind `main`;
  - it conflicts in `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java` and `doc/design/terminal-client/01-commands.adoc` (`git merge-tree`);
  - CodeRabbit never reviewed it (two `@coderabbitai review` calls, no review, 0 threads).

All three of its fixes are still missing on `main`:
- `FindCommand.printMatch` prints the wire value `match.kind().value()` (`FindCommand.java:203`), so a German row says `decision`, not `Entscheidung`.
- `01-commands.adoc:162` still says the explorer "opens filtered to it", but `projects --filter <id>` lists.
- `Esc` at the console's `/` field still draws a second newline (`PmConsole.java:469-473`).

This plan brings the change onto `main` and merges it, and does nothing else.

## Deliverables

1. **The three fixes on today's `main`**
 - What:
   - **Branch:**
     - Rebase `fix/84-find-kind-words` onto `origin/main` and force-push it with `--force-with-lease`, so PR #405 carries the result.
     - If the lane cannot adopt that branch, do this instead:
       - create `fix/201-find-kind-words` from `origin/main` and apply `33a396b3` there, with the conflicts resolved;
       - open a new pull request that names #405;
       - close #405 with a comment pointing to it.
   - **The kind word:**
     - #468 (`e9aef9a6`, "one key per concept in the catalogue") replaced `overview.find.kind.*` with `common.kind.*` (`common.en.properties:410-416`: `project`, `epic`, `plan`, `side_job`, `decision`, `report`, `machine`; German at `common.de.properties:410-416`). The branch's `overview.find.kind.*` lookup therefore finds no key on `main`.
     - Render the kind from `common.kind.{kind}`, falling back to the wire value only where the pack has no word.
     - Keep the branch's wider column (`%-12s`, so `Entscheidung` keeps the columns aligned), and fold `DETAIL_LINE` into `TITLE_LINE` as the branch does.
     - Keep `main`'s `titleOfMatch(match, locale)` (`FindCommand.java:203`). It is newer than the branch and replaces the branch's `TerminalSanitizer.sanitizeLine(match.title())`.
     - Re-check `pm-web-app/src/lib/i18n/catalogue.test.ts:50-54`. It still lists `overview.find.kind.*`; say in the PR whether that list is stale. That web file is not part of this plan.
   - **The project sentence:** apply the branch's correction to `main`'s text of `01-commands.adoc:162`:
     - a project match prints `projects --filter <id>`;
     - no verb opens one project: that command lists the project filtered, and the explorer (`projects`) is its one view.
     - Change the same sentence in the class Javadoc of `FindCommand`.
   - **`Esc`:** drop the extra `out.println()` and `out.flush()` at `PmConsole.java:469-473`. The field's own line ends the read.
   - **Tests:**
     - Carry the branch's `FindCommandTest$Catalogue` cases (`namesEveryKindInBothLanguages`, `rendersEveryKeyInBothLanguages`, `carriesEveryKeyInBothLanguages`) and the rewritten `FindCommandTest$Choice.opensTheSelectedMatch`.
     - Adapt them to `common.kind.*`.
     - Expected words stay literals: `Entscheidung` and `Bericht` (`common.de.properties`). Input comes from `Generators`.
     - No test reads a `.adoc` file (ADR 002, `doc/adr/002-tests-read-no-documentation.adoc`).
   - **Captures:** re-run the PLAN-84 screen captures. `find-relay-120x30-de.txt` reads `Epic`, `Plan`, `Entscheidung`, `Bericht`.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
   - `FindCommandTest` asserts the German kind words for every `FindKind` and fails on a revert to `match.kind().value()` (evidence order: `test-first`, the red run cited at the rebased head before the fix).
   - `01-commands.adoc:162` and the `FindCommand` Javadoc state the listing sentence (evidence order: `none`).
   - The `Esc` change is covered by a console test that fails on a revert, or the PR says why no test can see it (evidence order: `test-first`).
2. **Gates and the merge**
 - What:
   - Run these at the head:
     - `./mvnw verify`;
     - `./mvnw verify -Ppre-commit`, run explicitly: the build server's `quality-gate` canonical runs plain `verify` (PLAN-198 L3-1). Review and commit every rewrite;
     - `./mvnw -pl pm-operator verify -Pintegration-tests -Dit.test=FindIT`;
     - the PLAN-84 captures, `-Dit.test=ScreenCaptureIT -Dpm.screens=PLAN-84`.
   - Update the PR body to today's change: the `common.kind.*` keys, the head, and the job ids. Remove what no longer holds.
 - Persona: plan-marshall:persona-integration-tester
 - Skills: pm-dev-java:junit-integration
 - Done when:
   - Every gate of the merge rule holds. The PR is merged by this run, and the landing message states each run's job id (evidence order: `none`).

## Standing Constraints

- **Build and test through Maven only** (`CLAUDE.md`).
  - Ports of this plan: mock web `22010`, app `22011` (`AGENTS.md` § Ports).
  - An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java standards of `CLAUDE.md`: no generic `Exception`, JUnit 5 only, `Generators` with `@EnableGeneratorController`, `@NullMarked`.
- **Keep the change minimal:** the four files of #405 plus their tests and the captures. No other fix rides along. Name residue in the PR:
  - `projects --filter <id>` still lists rather than opening the explorer (`OverviewFullScreenApp.InitialSelection`, `17-projects.adoc`);
  - the possibly stale web catalogue list.
- **ZERO Sonar findings** on the new code of the pull request, read at the head after the push.
  - State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
  - No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the run merges its pull request once:
  - every review thread has a reply and is resolved;
  - every review-body item is answered;
  - one CodeRabbit review has happened on some head;
  - the build and Sonar are green.
  - The PR body states thread count, resolved count and review-body items from `ci pr comments`.
  - Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
  - If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Other plans:** PLAN-62, 136, 200 and 139 are running.
  - This plan shares at most one code file with them: PLAN-139 may touch `PmConsole.java` if its notices need it (its spec, Re-Grounding 2026-11-27). Its region (`printAbove`) is not this plan's `/` field. Re-check at the outline.
  - Whichever merges second merges `main` and keeps both changes. Never touch another plan's branch; the parked PLAN-42's `feature/42-cli-verb-modes-and-help` also touches `FindCommand.java` (`--print`).
- **The landing message** states every claim against the merged tree.

## Claim Labels

- OBSERVED: `printMatch` prints the wire value of the kind — read at `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java:202-204` (33aed802)
- OBSERVED: the kind words live in `common.kind.*` since #468; no `overview.find.kind.*` key exists in a pack — read by `git grep -n 'find.kind\.' origin/main -- pm-api/src/main/resources/messages` (empty) and `common.en.properties:410-416` (33aed802)
- OBSERVED: `01-commands.adoc:162` says the explorer "opens filtered to it" — read at `doc/design/terminal-client/01-commands.adoc:162` (33aed802)
- OBSERVED: the console's `/` field prints a newline after `Esc` — read at `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java:469-473` (33aed802)
- OBSERVED: #405 conflicts with `main` in `FindCommand.java` and `01-commands.adoc`, is 211 commits behind, and has no CodeRabbit review — read by `git merge-tree --write-tree origin/main origin/fix/84-find-kind-words` and `gh pr view 405` (2026-11-28)
- HYPOTHESIS: the runbook lane can adopt the existing head branch `fix/84-find-kind-words` — confirm at the start; if not, take the fallback of deliverable 1 (verify-at-outline)

## Expected Surface

- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/FindCommand.java` — present at `33aed802`
- OBSERVED: `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java` — present at `33aed802`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/FindCommandTest.java` — present at `33aed802`
- OBSERVED: `doc/design/terminal-client/01-commands.adoc` — present at `33aed802`
- OBSERVED: `pm-operator/src/test/resources/screen-captures/PLAN-84.txt` — present at `33aed802` (read only: the capture definitions)

## Dependencies and Sequencing

- Depends on: PLAN-84 (shipped, #397).
- **Order: the NEXT plan to emit** (the operator, 2026-11-28), ahead of PLAN-179 and PLAN-192.
- Overlaps: at most `PmConsole.java` with PLAN-139 (running), a different region. The parked PLAN-42 shares `FindCommand.java`, and its unpark rebases onto this plan.

## Hand-Off Command

Lane: `runbook`.

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-201-find-kind-words-rebase.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

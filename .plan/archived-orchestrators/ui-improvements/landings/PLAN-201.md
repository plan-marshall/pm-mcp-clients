# PLAN-201 landing analysis: `find-kind-words-rebase` (PR #636, merge `c5cbdb09`)

Analysed 2026-11-29 by a read-only sub-agent in three layers (by reading, never building), from the landing message `rb-201-find-kind-words-rebase-001`, the spec, the merged diff and PR #636. Harness `opencode`, `deepseek-v4.1-flash/high`.

**Verdict:** both deliverables are met by reading (2 of 2). No blocker, no major. 3 minors, 3 nits.

- **Files:** the merged tree changes exactly the four files of #405: `01-commands.adoc` +1/-1, `FindCommand.java` +26/-8, `PmConsole.java` +1/-3, `FindCommandTest.java` +87/-1.
- **Review:** 0 review threads (GraphQL). CodeRabbit reviewed `7cb54e2` with no actionable comments.
- **Checks:** every check at head `e8c01e25` is green.
- **Sonar:** 0 new issues and 0 hotspots on the PR. `main` after the merge reads the same 3 known keys (the PLAN-181 keys), so the merge added nothing.

## Layer 1: specified

| # | Finding |
|---|---|
| S1 | MINOR (spec): D1 prescribed a rebase with `--force-with-lease`, which the runbook lane forbids; the fallback (a new branch, #629 then #636) was correctly taken. |
| S2 | The kind word comes from `common.kind.*` with the wire value as fallback, as `shared/needs-and-find.adoc:168` and `web-app/components-tags.adoc:203` say. |
| S3 | The suspected stale `catalogue.test.ts:50-54` is refuted: it is `RETIRED_KIND_AND_FILTER_KEYS`, asserted absent at `:472-479`. |
| S5 | INFO: the English words equal the wire values, so only the German half of the test can fail on a revert. |

## Layer 2: implemented (at `c5cbdb09`)

| Item | Met | Evidence |
|---|---|---|
| D1 kind word | yes | `FindCommand.java:208`, `:220-223`; `DETAIL_LINE` folded into `TITLE_LINE` (`:209`) |
| D1 project sentence | yes | `01-commands.adoc:162`; Javadoc `FindCommand.java:57-58` |
| D1 `Esc` | yes | `PmConsole.java:469-472`; the field's `endField` prints the one newline (`FindCommand.java:542-545`) |
| D1 tests | yes | `FindCommandTest.java:564-589`, `:643-661`, `:741-751`, `:804-817`; `@EnableGeneratorController` at `:62`, generator input at `:601` |
| Done-whens fail on a revert | yes | Shown by the lane's red run: 2 failures, the German words and the doubled newline |
| Evidence order `test-first` | partly | It rests on the recorded red run (job `e202e2eb…`), not on commit order: test and fix share `19ca1c54` |
| D2 gates | yes | `-Ppre-commit` explicit (jobs `7c618b8e…`, `22d5f798…`), `FindIT`, the PLAN-84 captures; CI green |
| Landing facts | true | `deliverables_done=2`, threads 0, Sonar 0 |
| Outside the Expected Surface | none in the squash | The pre-commit rewrites of `MessageCatalogueTest`/`PmOperatorTest` arrived identically via #619 |

## Layer 3: correct

| ID | Sev | Where | Finding |
|---|---|---|---|
| L3-1 | MINOR | PR #405's closing comment | It points to #629, which was closed unmerged and does not point to #636. The landing's "closed with a pointer to #636" is false. |
| L3-2 | MINOR | `FindCommand.java:220-223` | `kindOf` returns the raw template (`getOrDefault`), not `MessageCatalogue.format`, so a future word with ICU quoting would print unformatted. It was reshaped in `7cb54e2a` to lift coverage instead of testing the fallback. |
| L3-3 | MINOR | PR #636 body | It gives no thread or review-body counts, although spec:91 asks for them. |
| L3-4 | NIT | `FindCommand.java:111-114` | `KIND_KEY_PREFIX` duplicates `KIND_AREA + ".kind."`. |
| L3-5 | NIT | `FindCommandTest.java:794-817` | `escDrawsNoSecondNewline` repeats `escLeavesTheField`'s arrangement; `"\n\n"` hard-codes LF. |
| L3-6 | NIT | PR body, landing §2 | They describe rewrites that are not in the merged diff. |
| L3-8 | INFO | jobs `ce71fdee…`, `5c0b32af…` | FindIT and the captures ran before `7cb54e2a` and were not re-run at the final head. Low risk. |
| L3-9 | INFO | `FindCommand.java:220-223` | The fallback to the wire value is untested and differs from the catalogue's English fallback, as the spec said. |
| L3-10 | INFO | `shared/needs-and-find.adoc:80` | It still says selecting a match opens "the project". |

No CLAUDE.md breach in the merged diff: no generic catch, no `System.out`, generators used, no `.adoc` read in tests, no dependency, no `NOSONAR`.

## Overlap

- **Staged and running plans:** none of PLAN-190, 179, 202-207, 192 or 140 names the four files.
- **After the merge:** `origin/main` after `e414d16b` (PLAN-139) leaves the four files unchanged.
- **Parked PLAN-42:** its branch touches `01-commands.adoc`, but not the `find` sentence.

## Closes

- The Open Defect "PR #405 still open, 17 days after its merge was decided": #405 is closed and its content is on `main` via #636.
- Not closed: the other Java readers of `overview.kind.*` remain:
  - `EpicCommand.java:275,310`
  - `PlanCommand.java:564`
  - `StatusCommand.java:329,490,550`
  - `EndedWorkLevel.java:170`
  - `ProjectWorkLevel.java:182,210`

  Only `find` moved to `common.kind.*`.

## Residue (no fix plan; owners proposed)

- **L3-2, the formatting of `kindOf`, and L3-9, its untested fallback:** to PLAN-42a's D0, the next CLI plan touching these files. If 42a's surface does not reach `FindCommand`, they go to the next plan that touches `FindCommand`.
- **L3-10, `needs-and-find.adoc:80`:** a trivial doc change, to go with the next trivial doc PR.
- **The other `overview.kind.*` readers:** to PLAN-42a's D0, as one vocabulary across the CLI.
- **L3-1:** a one-line correction comment on #405, pointing to #636, on the operator's word. It is outward-facing.

## Lesson candidates

1. A spec for a lane must not prescribe a step the lane forbids, such as a rebase with a force-push. Make the fallback the primary path.
2. A coverage gate should be met by a test of the branch, not by reshaping the code around it (`7cb54e2a`).
3. A superseding chain of PRs needs a pointer at every hop.
4. A revert-proof assertion on catalogue words is only as strong as the languages whose words differ from the wire values.
5. The inbox validator refuses the digit-led plan id again. This is the known `invalid_target_plan` framework defect.

## Unchecked

- The self-review sub-agent's findings.
- A plain local `./mvnw verify`; CI stands in for it.
- The capture file, which is in a removed worktree.
- SonarCloud directly for the PR. The PR's own check passed, and `main` was read by the orchestrator.

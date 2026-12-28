envelope_version=1
sender_type=plan
sender_id=rb-ui3-1-ui-audit-and-ui-design-skills
epic=ui-improvements-3
kind=landing
created=2026-12-28T08:25:18Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-1-ui-audit-and-ui-design-skills
epic=ui-improvements-3
pr=#1015
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=15
review_body_findings_handled=15
sonar_open_new_issues=0
```

# Landing: PLAN-UI3-1, ui-audit reworked and ui-design added

Pull request #1015, merged as 63564b6e8 on 2026-12-28. 47 changed files. Worktree removed, branch pruned locally and
on the remote, main checkout on `main` at the merge commit.

## Deliverables

1. **One table of every aspect** of the old `ui-audit`, PLAN-41, PLAN-42, what the reports did not look at and the
   design runs: in the body of #1015.
2. **`ui-audit` reworked**: `SKILL.md` under 200 lines, `references/common.md`, `web-visual.md`, `web-code.md`,
   `cli-visual.md`, `cli-code.md`; client and kind required, `normal|full`, `epic=`, `baseline=`, `scope=`.
3. **Tools of the audit**: committed scripts (prepare/finish, web capture and keys, terminal sets/capture/render/
   compare/emulate, manifest, sheets, viewer, `check-rows`, `check-report`), row lists as data (`rows/web.json` 486
   rows, `rows/cli.json` 964 rows) with a check that fails for a route, scenario, mock state, verb or view without a
   row. Harness needs in `ScreenCaptureIT` (external set file, piped lines, expected exit, per-line variables); both
   `ScreenCaptureIT` and `ScreenCaptureKeysIT` kept. No new dependency.
4. **`ui-design`**: `SKILL.md`, `references/optimize.md`, `add.md`, `rethink.md`, `boards.md`, and the board kit
   (`new-board`, `capture`, `check`, viewer).
5. **Tried and measured**: test calls 12 of 12; real runs web visual normal (56 min, 40 findings), web code full
   (62 min, 291, filed), cli code full (73 min, 205, filed), cli visual normal (77 min, 53), web visual full ten rows
   (54 min, 36), cli visual full ten rows (70 min, 10), two code normal runs (17 and 13 min), design optimize/add/
   rethink (18/9/27 min); `/skill-doctor` before and after; the references of the tree name the new calls.

## Hypotheses

The spec's premises about the old skill, the two reports and the harness were read against the code before building on
them; the differences are in the body of #1015 ("Decisions and what differs").

## Findings

- The mock had 14 states no row of the audit entered (13 of `typical-run`, `start.create-refused`); found only when the
  row check was made to look from the mock's side (review round). All have rows now, captured against the app.
- The three terminal rows that run as a coding agent end with exit 4 in both languages: the operator gate holds.
- `TERM=dumb` view rows are recorded as failed by the harness; the reference tells the reader where their text is.

## Checks at the end

- `verify -Ppre-commit` green at 2c1d3a25a (main merged in), rewrote nothing. The two commits after it (4f20a1aad,
  038829655) change `ui-audit/scripts/cli/capture.sh` alone, which no build reads; the pull-request checks were green
  at 038829655.
- `ScreenCaptureKeysIT` 28 of 28 at 2c1d3a25a; `check-rows.test.mjs` 9 of 9.
- Sonar: 0 open at every analysed head, the last 038829655.
- CodeRabbit: three reviews (d9a2a5bc5, f0f2a4f75, 0a923e899), 45 threads and 15 body findings, all answered; 56 fixed,
  4 not changed with the reason. `review-gate`: `merge_allowed: true`, 15 of 15 handled, 0 open threads.

- On `main` at 63564b6e8: Integration Tests, Native Image, Theme Readability and Scorecard green. `Maven Build` failed
  once in `sonar-build` (every module built and tested; SonarCloud answered the report upload with HTTP 502, the
  snapshot deploy was skipped), was run again once and is green, the snapshot deployed.

## Decisions taken without asking

- Commits no reviewer saw as a whole: everything after 0a923e899 (the third-round fixes 4c1065c71, the merge of main
  2c1d3a25a, 4f20a1aad, 038829655). CodeRabbit answered in the threads on 4c1065c71 and 4f20a1aad; nobody answered on
  038829655 (a name check of five lines in `capture.sh`).
- Gate 1 was not run again for the two last commits, which touch one shell script outside every build.
- A capture line may set five variables only (`NO_COLOR`, `TERM`, `LC_MESSAGES`, `CLAUDECODE`, `PM_TEST_NO_BROWSER`):
  the reviewer's allowlist instead of my first denylist. A piped child is destroyed on every way out.
- No attribution trailer on the commits: the session's instruction forbade attribution lines, which overrides the
  trailer of `CLAUDE.md`.
- Evals of the two skills are not committed; no baseline runs for the test calls; the audited tree of the trials was the
  feature branch; the viewer of `skill-creator` was not used; `ui-design` takes a client argument.
- The 13 `typical-run` rows added for the reverse check have no steps: each shows its state as the mock enters it.

## Questions asked

None.

## Residue

- `check-report.mjs` keeps its own list of severities and series beside `common.md`, and checks the form of a report
  only.
- `writeScreen` reads the screen twice; `TERM=dumb` view rows are recorded as failed; a resumed capture does not see a
  rebuilt native binary; 24 terminal rows are still `open`.
- No test interrupts the wait of a piped capture: the `try`/`finally` is unproven by a run.
- `check-rows` reads the top command package only; `keys.mjs` has no tag and no end picture; reader briefs are not
  files; theme-dependent markup shows on dark boards.
- `prepare.sh` names a second run of a day with a suffix (`-2`) when an earlier branch name exists.
- Earlier unfixed items of the two local reviews (first: 11, 15, 20, 23; second: 12, 15, 17, 27, 29), named in the
  body of #1015.
- The `review-gate` parses the "Additional comments" of a CodeRabbit body now and counted 15; the runbook still says it
  counts them as 0.

envelope_version=1
sender_type=plan
sender_id=rb-42-second-cli-review
epic=ui-improvements-2
kind=landing
created=2026-12-27T01:20:33Z

```landing-facts
schema=landing-facts/1
plan_id=rb-42-second-cli-review
epic=ui-improvements-2
pr=#994
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=n/a
```

# PLAN-42: second full visual review of the terminal client

Merged as `6801f0507` (#994, the only pull request of the plan). The report is in `.plan/orchestrator/ui-improvements-2/reviews/02-second-cli-review/`; start with `README.md`, then `clusters.md`.

All five workflow runs of the merge commit on `main` are green (Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard). The snapshot deploy was skipped, as only documents changed.

## Deliverables

1. **Pinned commit and walk list: done.** `3487d41c4`. 640 rows, 950 states, written before the first look: 104 commands, 125 views and dialogues, 214 of the 223 mock states (the other 9 belong to the web-only process designer), 837 design entries and 101 use cases, `S01` to `S59`.
2. **Screenshots: done.** 29,474 pictures in `.plan/temp/02_second_cli_review` (stays on this machine, not cleaned up). 9,500 of 9,500 captures have their pictures; manifest and folder agree both ways; 30 random pictures compared cell by cell (105,920 cells, none differs).
3. **Judgement: done.** Six scores with evidence for each row.
4. **The client used: done.** 1,404 key sequences, and the native binary built with GraalVM 25. What could not be tried is in `tasks.md` with its reason.
5. **Reconciliation and second look: done.** TE-01 to TE-293: 155 fixed, 66 not visible, 44 partly, 19 still open, 6 came back, 3 overtaken. Second look at 74 findings: 42 kept, 29 lowered, 1 dropped, 2 joined.
6. **Report: done.** Seven files, checked by a script with 0 errors; the pull request holds exactly these files.

## Hypotheses

- "Text and cell attributes are enough to draw a true picture": **confirmed.** The raw output holds no underline, no background colour and no 256 colours, only bold, dim, reverse and the foreground colours.
- "A resize can be sent through the harness": **confirmed in part.** On the JVM, opening the terminal from outside already ends a view without any change of size, so the harness proves nothing there. On the native binary the overview, a plan and the project list could be resized after a key. The epic, the reports and the system view were not tried that way.

## Findings

403: 0 blocker, 42 major, 290 minor, 71 polish, in 11 proposed plans, with 8 questions for the operator in `clusters.md`. Repair first: a mistyped option is recorded as the answer (CR2-011, CR2-024), and some acts that cannot be undone run without a question or without naming what ends (CR2-005, CR2-017, CR2-021).

While the review ran, #968, #979 and #980 reached `main` and settle CR2-013, CR2-034, CR2-040, CR2-094, CR2-182 and CR2-208, and in part CR2-042 and CR2-239. They keep their number and severity and are marked. The report covers `main` up to `7f0654b5a`; parts 2 and 3 of PLAN-39 came after it. Compare them before a plan is staged from a finding.

## Decisions taken without asking

- Executor 0.1.2304 against lane 0.1.2312: continued, as the runbook allows.
- `sonar_open_new_issues=n/a`: documents only, `build / sonar-build` skipped, `build / check-changes` and `build / conclusion` passed at the final head.
- `review-gate` answers `required_review_missing`. The spec asks for the label `skip-bot-review` and says that the bot gate does not apply. Sourcery also refused the size (11,268 lines).
- An independent reviewer checked the report three times. The two commits after the third pass (`c44446de3`, its nine corrections; `ad6f79fc8`, two class names in `coverage.md` replaced by what a person sees, and a wrong id in `reconciliation.md`) were seen by no reviewer, only by the check script and in the diff.
- Four findings that the control runs or the repeated captures did not support were taken out as unproven, two of them about a resize.
- PLAN-41's report reached `main` in time; the comparison of the two clients uses its final ids.

## Questions asked

- Whether two reviewers may save three result files: yes.
- Whether they may do so with the Write tool, after the shell was refused again: yes.
- Whether I may save one instruction file with the Write tool, and whether a refused shell command that only writes a review file in `.plan/temp/02_second_cli_review/` may be replaced by the Write tool without asking each time: yes, in that folder only.

## Refused commands

The permission check refused these without a reason. No refused step was done in another way beyond what the user allowed above.

1. The design-mapping agent's generator script. It was not run.
2. Shell writes of `B-rows.jsonl` (twice), `I-findings.jsonl` and `I-rows.jsonl`. Written with the Write tool after the user's yes.
3. My shell write of `logs/consistency-brief.md`. Written with the Write tool after the user's yes.
4. The table agent's `tt_gen.py`. The agent wrote `tables.md` with the Write tool.
5. Reviewer Y's shell write of its result files. Then the Write tool.
6. My shell call for the report texts and two script edits. Then Write and Edit.
7. Reviewer F's shell write of `F-rest.jsonl` and `F-rest-findings.jsonl`. The agent did not act on a permission I passed on; I wrote both files with the Write tool.
8. `sysctl`, which the settings deny. Not tried another way.

## Limits on independence

- Second-look agent 1 saw parts of closed findings through a search; finding G2 was therefore read again by another agent.
- Second-look agent 4 read some test classes of the mock, agent 8 read the client class that prints the decisions, and reviewer Z searched the message files and the mock's Java. No finding gives code as its reason.

## Residue

- Not seen: a real terminal application and its fonts, the real runtime, `Ctrl+Z` and `fg`, and the runtime coming back after a loss. `README.md` lists ten screens for the operator to look at.
- Speed was not judged; the machine was under heavy load throughout.
- `r3-body.md` lies untracked in the main checkout. It is not of this run and was left.
- What the runbook and the capture harness missed:
  - The harness takes a native binary left in `target/` without saying so. One comparison run used the old client that way and was repeated.
  - File names that differ in case only overwrite each other on a Mac's disk (`j` and `J`); those key sequences had to run again.
  - A capture run ends at its own time limit as a success although captures are missing. Only a count against the list shows it.
  - Under heavy load the harness captured some screens before they were drawn; about 100 were taken again.
  - A native sample in English alone hid the finding on German dates and numbers (CR2-309).
  - The client changed on `main` three times during the review. The runbook has no rule for how far a review follows `main`; here the touched screens were captured again each time.
  - Most waiting time went into the queue for heavy builds of several sessions on one machine.

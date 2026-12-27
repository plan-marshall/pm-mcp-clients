envelope_version=1
sender_type=plan
sender_id=rb-41-second-web-ui-review
epic=ui-improvements-2
kind=landing
created=2026-12-26T20:55:10Z

```landing-facts
schema=landing-facts/1
plan_id=rb-41-second-web-ui-review
epic=ui-improvements-2
pr=#988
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

# PLAN-41: the second full visual review of the web app has landed

Pull request #988, merge commit `cb0ce7ce8`, 2026-12-26. Reviewed commit: `0403999c8`. The report is in `.plan/orchestrator/ui-improvements-2/reviews/02-second-ui-review/`; start with `README.md`.

389 findings: 1 blocker, 34 major, 253 minor, 101 polish, in 13 proposed plans. Every id is in exactly one plan or in the list "not worth a plan".

## For the orchestrator to act on

1. The blocker, WR2-001: at 1024 px, as the page opens, a task stands in a column about 230 px wide beside two lists and cannot be read.
2. `clusters.md` holds the 13 proposed plans, none with more than six deliverables, and **seven questions for the operator**. Question 1 (which form German acts take) and question 2 (who writes the words the runtime serves) decide the plan on language.
3. The findings cite the design at `0403999c8`. #981 and #992 changed the design since. The table in `reconciliation.md` names the findings this touches; none falls.
4. #980 (PLAN-39) was open at the merge and changes screens this review judged: the speech methods in the roles step, their consent and the start of work. Look at the findings there again before a plan is made of them (WR2-202 is one).

## Deliverables

1. **Pinned commit and walk list**: done. `coverage.md` has 525 rows from four sources (27 routes, 216 states, 192 parts that open, 90 described screens). 807 described screens: 406 shown, 239 a finding, 126 a mock limit, 31 not pictured with a reason, 5 seen by hand.
2. **Screenshots**: done. 8,519 pictures in `.plan/temp/02_second_ui_review/` of the main checkout, manifest and folder equal in both directions, 30 of 30 sampled pictures as named. They stay on the machine.
3. **Judgement in six dimensions**: done. 441 rows scored; the other 84 show the same first picture as a scored row.
4. **Hand walk**: done. `tasks.md` gives each task by mouse, by keyboard and at 390 px. Some runs were scripted and are marked so.
5. **Reconciliation and second look**: done. VA-01 to VA-56: 25 fixed, 29 partly, 1 still open, 1 overtaken by a decision. DE-01 to DE-33: 26 fixed, 4 partly, 2 not judged, 1 not visible in the app. 41 findings went to a second reviewer: 35 reproduced, 6 lowered.
6. **Report and pull request**: done. #988 holds exactly the seven files.

## Hypotheses

- "The mock can show every state the design describes": **refuted**. 126 described screens are a named mock limit, among them steps 3 to 10 of a project's setup.
- "Dictation can be tried without a real microphone": **refuted**. The mock offers no method in a chat. The setup of the methods was seen, a recording was not.

## Findings of the reviews

- An independent check against "Done when" named 13 problems; all are corrected. It led to three more findings, among them WR2-387 (major): an answer that cannot be undone is sent on the first press.
- No bot reviewed the pull request (label `skip-bot-review`, as the spec says). CodeRabbit skipped it; Sourcery refused its size (6,921 lines).

## Decisions taken without asking

- The executor was 0.1.2304 and the lane 0.1.2312. The distance of 8 is within the allowed 10.
- `verify -Ppre-commit` ran three times and was green each time without a rewrite (8,356, 8,356 and 8,446 tests): `main` moved by documents during and after the first two.
- The design changes of #981 and #992 were compared by a script with every cited line and quoted sentence. What #981 newly describes was not looked for in the app, and the use cases that changed on 2026-12-26 (`#291` of the documentation) were not compared again. Both are stated in the report.
- Commits and pull request carry no attribution line, as the instructions of the session ask.

## Questions asked

1. May the report be corrected and generated again after the independent check? Yes.
2. May #988 merge without a Sonar result? CI skips Sonar for a change of documents only, so `read_open_issues` answers `undecidable`, and the runbook lets that block the merge. Yes, recorded as `n/a`.

## Residue

- `main` is green at the merge commit: Maven Build, Integration Tests, Native Image, Theme Readability Audit and Scorecard.
- Not seen: the real runtime, a browser on another device, Safari and Firefox, a real phone, screen readers, printing and forced colours. `README.md` gives the reasons.
- The browser tab of the hand walk could not be closed by the run: the Chrome extension was no longer connected. The page it showed is gone with the server.
- What the runbook lacks:
  - A rule for a pull request without code, for which CI never runs Sonar. PLAN-1, PLAN-12 and PLAN-17 had `n/a` in their specs, this one had "measured as always".
  - A limit for gate 6 where `main` moved by documents only and the pull request holds ledger files only. Two of the three full builds had no other reason.
  - An order for builds of several sessions. It was agreed by message, one by one.

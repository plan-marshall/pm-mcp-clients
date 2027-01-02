envelope_version=1
sender_type=plan
sender_id=rb-ui3-40-no-way-out-loses-typed-text
epic=ui-improvements-3
kind=landing
created=2027-01-02T07:17:45Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-40-no-way-out-loses-typed-text
epic=ui-improvements-3
pr=#1101
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2371
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
```

# Landing of PLAN-UI3-40: no way out loses typed text

## Deliverables

One pull request, #1101, merged as 65bc43d16, 65 files.

1. Every way out asks. Done.
2. The identity of a project's setup is the run's until the person types. Done.
3. A later run of the setup goes where the act says. Done.

Each "Done when" stands with its test in the body of #1101. New tests were seen failing on the code before their fix.

The five workflow runs of 65bc43d16 on `main` are green (Maven Build with the snapshot deploy, Integration Tests, Native Image, Theme Readability Audit, Scorecard).

## Hypotheses

- The minors, read by sub-agents only: each was looked up at its place before it was changed. None was found already repaired.
- "The pull request stays at about 40 files": refuted, it has 65.
- The question PLAN-UI3-31 left open, whether a runtime that creates work without an id takes the one it proposed: yes. `start.ready` shows the `plan_id` proposed from the sources and whether it is free; `create` creates the plan under it and checks again that it is free; without a `plan_slug` the server derives the id from the sources, and a taken one leads back to `start.ready` (pm-mcp-core, `doc/specification/phase-workflows/01-planning-phases-1-2.adoc:272,313,315` at 1716a14e9).
- Tests that proved less than they said are repaired with their part. `StepBar.test.ts` has a list that is not empty. "As Reassign does" is held by a test of the rendered view. `shouldKeepAnUnchangedProviderVerifiedWithoutACheck` is joined by `shouldKeepTheVerificationOfEachProvider`.

## Findings

- CodeRabbit found a major gap that the first version of this change had (its own words: "can still discard a changed form that was opened by a plain link"). SvelteKit's router could swap the page before the restore ran. A probe with the restore delayed by 20 ms lost the text. Now a held step never reaches the router, and a browser test holds it.
- A lost answer when the network listener is turned off no longer shows a failure beside "Network listener: off". Found by this run's own reviewer.
- Unstable tests outside this change, each green when run again:
  - `mobile.spec.js:226` (pm-web-e2e), the 30 seconds of a whole test, once, at a load of 11 to 14; then 48 of 48 green.
  - `UnixSocketHttpClientTest.waitsWithoutALimit` (pm-api) in `sonar-build` on fdeb0ad47, expected 1 but was 0. Its cause was not looked for.
- The session of #1100 reports `OperatorDialogueAndCommandRolesTest.needsCommandCarriesRoles`: it prints ages by the real clock three times and fails when a full hour passes in between. Not seen in this run.

## Decisions taken without asking

- A blank reason of `step_out` is accepted by the mock: the grammar `text[1..2000]` states a length only.
- A step to an entry of the browser whose `#fragment` was typed by hand may ask once more than needed.
- The terminal follows two parts of the mock: the speech walk of a later run offers the way back to the settings, and a model with `recommended: false` stays on offer without a mark (`StateDialogue.java`, outside the expected surface).
- The speech walk is classified by the registry; its test rule in another package is held to it by `SpeechWalkStatesTest`, so that nothing becomes public for a test.
- No part that `cui-workflow` copied (rule 7 of the epic) changed.
- Commits carry no attribution line, as the session was told.
- Commits no full review of CodeRabbit saw: those after fdeb0ad47, that is 8b5e8d427, c9fe32680, 09b2be719 (merge of #1100), 98b77ec5a and 97e718ada. CodeRabbit confirmed its own 13 threads and the finding in the body. A fresh agent of this run read 8b5e8d427; c9fe32680 repairs what it found, 98b77ec5a adds a test and 97e718ada one null check.
- Sourcery, an optional reviewer, refused the size.

## Questions asked

None.

## Residue

Asks to the core, because only the mock of this repository serves these members:

- `used_by_roles` in `harness.choose`.
- `step_out` in the speech states that were opened from a later run of the roles.
- Verification kept for each provider and variant.
- The lines of a run that is still running, which the step bar ticks by.
- `recommended` and `allow` on `catalogue.select` of a later run, so that it proposes what was recorded.
- After the enrolment no way leads back to the identity, so a typed one can then only be read and dropped.

Left as it is:

- `SpeechRegistry.openedFromLaterRun` of the mock stays set after a walk has ended. Only a jump of a test to a state sees it.
- An enrolment by another client shows the card beside the recorded identity only where the id of the entry is the id of the project.
- `OfferedValues.assignments` of the terminal sends `""` for a `--set` without an effort.
- A role set to exactly its default shows `origin: changed`.

For the runbook:

- A browser suite or a loop of Playwright tests beside a Maven run in the same worktree rebuilds `pm-api` under it: 22 tests of `OperatorGateScopeTest` failed on a missing `META-INF/pm-api/profiles.index`. The gates of one worktree run one after the other.
- A cancelled browser suite leaves its app server on the plan's port (`vite --port 21401`). Its worktree and start time tell that it is one's own.

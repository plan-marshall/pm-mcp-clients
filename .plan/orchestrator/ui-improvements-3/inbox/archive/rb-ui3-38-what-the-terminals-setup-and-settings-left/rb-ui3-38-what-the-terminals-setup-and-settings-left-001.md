envelope_version=1
sender_type=plan
sender_id=rb-ui3-38-what-the-terminals-setup-and-settings-left
epic=ui-improvements-3
kind=landing
created=2027-01-02T02:51:20Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-38-what-the-terminals-setup-and-settings-left
epic=ui-improvements-3
pr=#1099
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=claude
model=claude-opus-5-6
effort=not-named
plugin_version=0.1.2371
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=6
review_body_findings_handled=6
sonar_open_new_issues=0
```

# Landing of PLAN-UI3-38: what the terminal's setup and settings left

## Deliverables

Two pull requests, because the whole change touched 92 files and the limit of the spec is 90.

1. Deliverable 1, credentials and the move of the tokens: #1096, merged as 2e06a516f.
2. Deliverables 2 to 5, what a state shows, choices with keys and help, the step line and a project's setup, and the settings: #1099, merged as ee7c99d5c.

The five workflow runs of ee7c99d5c on `main` are green (Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard).

Each "Done when" is listed with its test in the pull request that meets it.

## Hypotheses

- "The other points were read by sub-agents only": every point was looked up at its place before it was changed. None was refuted as a whole. The tests that also pass over the old code are named in the body of #1099.
- "About 70 files": refuted. Both parts together touch 115 files.
- Files of the expected surface that needed no change: `EntryFlow.java`, `ProjectOnboardingSource.java`, `common.{en,de}.properties`, `states-onboarding.txt`.

## Findings

- On a terminal the start query leaves a reader thread behind, and an untimed read then runs beside it, so the characters of a typed token could change their order. `SecretReader` reads with a time limit now. Found by the native integration test of #1096.
- `credentials rotate` and `verify` ended with "verified" under a provider that was not ready. Found while a review finding was fixed.
- `ChatStreamFollowerTest.ctrlCStillInterrupts` failed once on Java 27 in the checks of #1099 (head fefd2d332). The chat had not ended five seconds after Ctrl+C. The change does not reach that code, and the test was green on the head before and in the rerun.

## Decisions taken without asking

- `project release` and `project unenrol` stay verbs of their own; a project's setup does not offer them.
- The default harness is a second numbered choice; its separate key is gone.
- The way out of a later run beside a way back has the settings' letter (`s`, German `e`).
- What `--reset`, `--reset-all` and `--defaults` ask and the answer of the overview cannot carry is named as set aside.
- `config set` refuses a key the runtime does not list, although CodeRabbit asked for the opposite (Major). The spec asks for it (CR2-024), and by the contract the runtime lists every effective value, defaults included.
- CodeRabbit accepted that, and two more points kept in #1099: the mock's scripted `ready` of a provider holds for every variant, and a list number has at most nine digits.
- Ctrl+D does not end a working wait on a dumb terminal; the next prompt is left. CodeRabbit accepted it.
- Commits carry no attribution line, as the session was told.
- Commits no reviewer saw: of #1099 the commits after fcf65c8eb (c77ce3c26 and fefd2d332) had no full review, only CodeRabbit's check of its own findings; of #1096 1cac5998e, the fix of the last findings. A fresh agent of this run read the fixes of #1099 before they were pushed; fefd2d332 came after it and holds only a method taken out, a bounded pattern and the gate's rewrites.

## Questions asked

One: whether the documents 06, 07 and 08 of the terminal design may be edited with the edit tool. The answer was yes.

## Residue

Asks to the core, because only the mock of this repository serves these members:

- `store.confirm-move` and `store.move`: `from`, `to`, `count`. The result of `verify_providers`: `key`.
- `harness.none`: `looks_for`, `in`. `harness.verify-profile`: `name`.
- `roles.review`: `departures[]` with `departure` and `roles[]` in the accepting link, and the parameters of `harness.choose`, `defaults.review` and `providers.select`.
- A consent: `scripts[]` with `command` and `sha256`. `catalogue.consent`: the link `no_advice` and `remember`.
- A provider check: `checks[]`, `verification{at,ready}`, `expires_in_days`.
- The setup's operator states: link ids, and the parameter `name` of `rename`.
- The token kinds a provider accepts for a key without an entry. Only GitHub's are refused now, since no answer names the others.

Left for a follow-up:

- With its input closed, a `--yes` run stops in a working state with "Needs a choice: a choice" and exit 3, although the runtime goes on (`StateDialogue.awaitWorking`, older than this plan).
- Four single-key reads are still untimed: `ConsoleCompleter:525`, `FindCommand:530`, `EntryFlow:492`, `InterruptKey:85`.
- The mock ignores a model language without a language pack (`es-419`), and serves `roles.speech` and `roles.speech-consent` of a later run without `step_out`.
- The states `project.kit` and `project.models` of the core have no explanation of their own.
- `ChatStreamFollowerTest.ctrlCStillInterrupts` is unstable, see Findings.

Sourcery reviewed neither part: its allowance was used up for #1096, and #1099 is above its limit of 2,500 lines.

What the runbook missed: the profile `integration-tests` skips the unit tests of every module but the mock, which the skill and `references/builds.md` do not say. After part 1 is merged as a squash, merging `main` into part 2 gives conflicts that are none.

envelope_version=1
sender_type=plan
sender_id=rb-36-speech-role-contract-and-roles-step
epic=ui-improvements-2
kind=landing
created=2026-12-24T23:48:17Z

# Landing: PLAN-36, the speech role: contract, mock, and the roles step of both clients

```landing-facts
schema=landing-facts/1
plan_id=rb-36-speech-role-contract-and-roles-step
epic=ui-improvements-2
pr=#953
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=high
plugin_version=0.1.2304
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=19
review_body_findings_handled=19
sonar_open_new_issues=0
```

## Deliverables

One pull request, #953, merged as 6926ab3c. All four deliverables are met; the evidence for each "Done when" is in its body.

1. Contract in `pm-api`: package `speech`, `ConsentAnswer`, the three consent kinds, the route and its error codes, texts in `en` and `de`.
2. The mock plays the speech role: the four states, the transcription route, `POST /mock/inject`.
3. The web app's roles step and machine settings.
4. The terminal's roles step.

Gates at the last head 1cc713ad (with `main` at 7ec0b4e5): `verify -Ppre-commit` green, nothing rewritten; Playwright 354 passed, 75 skipped, 0 failed; Sonar 0 open, gate OK, new-code coverage 91.8 %.

The workflow runs of 6926ab3c on `main` are all green: Maven Build, Integration Tests, Native Image, Theme Readability Audit, Scorecard.

## Hypotheses

- H1, the mock's web listener hands a binary body on unchanged: confirmed. The body is read with `readNBytes` and kept as bytes; a test sends every byte value.
- H2, `ConfigCommand` lists and withdraws consents generically: confirmed. `consentStep` still named the wrong step for the three new kinds and was fixed.

## Findings

- Sonar: 18 on the first analysis, then 1 (`java:S1192`) and 1 (`java:S2589`); all fixed, none dismissed.
- CodeRabbit: three reviews (c2bf2e82, 98096ced, 42f485d6), 17 inline threads, all resolved. Body findings by my own count: 11, 3 and 5. The review gate counted 0 for each.
- Three first fixes were incomplete: CodeRabbit reopened the points about provider labels and about late reads of the role. Its proposed guard for `methods` still let `null` through. All were fixed after a failing test.
- Two of the 19 body findings were answered without a change:
  - The web keeps its own list of methods. A test compares it with `SpeechMethod.java`.
  - A transcription is held to a project's limits only when the caller names the project. See Residue.
- A fresh reviewer after the merge of `main` found three low points, all fixed: an overtaken step still recorded the language or the harness, the German roles prompt was wider than 80 columns, and the design's key table lacked the dictation key.

## Decisions taken without asking

- Wire names the specification leaves open are this plan's choice and are listed in the pull request body. Among them: an answer to `roles.speech-consent` carries its `kind`; a remembered consent is announced as `machine.settings_changed` with the key `consent:<kind>`; the link id is `dictation`.
- One consent frame per kind, in turn. A provider without a token can be chosen and is then reported as "token missing".
- The overview lists the methods in use and where the audio goes. `fully-onboarded` starts with no method allowed. The request log drops recordings.
- New catalogue keys: `common.consent.field.sends` and the titles of the two working states. The German title reads "Diktieren · die Sprach-Rolle", because the glossary test forbids "Role". The retention sentence was completed.
- The design documents keep the status AGREED. The terminal transcript is the later run (`config roles`).
- State prompts of the terminal now wrap between their keys, with `PromptWrap` of PLAN-24. This applies to every state prompt, not only to that of the roles.
- Commits and the pull request carry no `Co-Authored-By` trailer: an instruction of the session overrode `CLAUDE.md`.
- The branch was rebased and force-pushed once, on the user's word.
- Executor 0.1.2304 against lane 0.1.2312: within the allowed distance.
- Effort was `high` in the call; the user set `medium` and changed the model during the run.
- Commits no reviewer bot saw as a review of the head: 15d3df58 and e14ba5c0 (CodeRabbit read the fixes only in its replies to threads), the merge 297cffce and 1cc713ad. The fresh agent read all but 1cc713ad. Sourcery refused the size.

## Questions asked

None. The run paused once because api.adoptium.net was offline and the required Java 27 build could not run. The user took Java 27 out on `main` (#956).

## Residue

- **For the daemon:** decide whether the project of a transcription is bound to trusted request context. With the optional parameter alone, a caller that leaves it out is not held to the project's limits.
- Nothing is proven against the daemon or the engine; the route exists in the mock only.
- Not tested: the first run's overview prompt as a transcript, two clients taking one step at the same moment, and axe on the consent and working states of `scan_speech_model`.
- The deliverables' first tests were written together with the code, not before it. Later fixes had a failing test first, except the three after the merge of `main`: the mock's order has no test of its own, the other two have.
- `GET /api/v1/machine` answers `speech` in every scenario. The fixture members `allowed`, `model_path` and `provider_id`, and the key `onboard.roles.speech.limit`, have no reader yet.
- `mobile.spec.js:179` failed once in an early run and passed in every later one.
- Java 27 goes back into `.github/project.yml` once api.adoptium.net answers.

## Modern Web Guidance

- `forms`: the methods are sent by the button "Allow n methods", never by a change of a checkbox ("**DON'T** auto-submit a form when a user changes `<select>`, radio buttons, or checkbox without an explicit submit action.").

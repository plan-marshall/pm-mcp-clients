envelope_version=1
sender_type=plan
sender_id=rb-ui3-10-machine-setup-and-settings
epic=ui-improvements-3
kind=landing
created=2026-12-30T14:29:37Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-10-machine-setup-and-settings
epic=ui-improvements-3
pr=#1059
merge_state=merged
cleanup_owed=false
deliverables_total=10
deliverables_done=10
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
```

# Landing: PLAN-UI3-10, setting up the machine, and its settings

The call named `…/PLAN-UI3-10-machine-setup-and-settings.mdv`. No such file exists; the run took the only match,
`PLAN-UI3-10-machine-setup-and-settings.md`, read from the ledger worktree (`spec_source: ledger_worktree`). No effort
was named. Executor and lane are both 0.1.2351.

## Deliverables

The plan landed in three pull requests, each under 90 files:

| Pull request | Part | Merge commit | Files |
| --- | --- | --- | --- |
| #1049 | 1: the frame and the eight steps, Change of one aspect (D1, parts of D8 and D10) | `873dcbe66` | 85 |
| #1054 | 2: the screens of the setup — language, harnesses, roles, consents, providers, waiting (D2–D7, parts of D10) | `89d3c86d9` | 88 |
| #1059 | 3: the machine settings, devices, retention, consents, unsaved changes (D8, D9, rest of D10) | `0210c599f` | 68 |

- Every pull request: `verify -Ppre-commit` green with nothing rewritten at the head it was built on, the Playwright
  suite on ports 21100 and 21101, the integration tests of `pm-operator`, the theme audit, all checks green, Sonar 0
  open, `review-gate` `merge_allowed: true`.
- #1059 at its last code head `3a975e74f`: Playwright 445 passed, 75 skipped; integration tests 236 run, 0 failures,
  10 skipped; web suite 267 files, 7465 tests. Theme audit at `2a7ad47d8`: 222 passed and the first test timed out at
  pairing while the dev server started under load; run again on its own it passed.
- The design documents of `doc/design/` say what the client shows (`onboarding*.adoc`, `machine-settings.adoc`,
  `components-fields.adoc`, `consents.adoc`, `paired-devices.adoc`, terminal `03-dialogues.adoc`). No document outside
  this repository was changed, so there is no documentation pull request.
- Workflow runs on `main`: `873dcbe66` and `89d3c86d9` all success (Maven Build, Integration Tests, Native Image,
  Theme Readability Audit, Scorecard). `0210c599f`: Integration Tests, Native Image, Theme Readability Audit and Scorecard success; Maven Build failed in its first attempt on Java 27 in `ActVerbsTest.reasonArrivesAsTyped` (a test of `d0d991e57`, outside this plan) and was green on both Java versions in the one rerun; the snapshot is deployed.
- Cleanup: both worktrees removed, the four branches of the plan pruned (the lane branch on the remote by
  `git push --delete`, since the prune verb left it), main checkout on `main` at `0210c599f`.

## Hypotheses

- "The cause and the files of each finding": confirmed or refuted per finding by reading; the section Findings names
  each one that is not true.
- "The pull request stays at about 80 files": refuted. The three pull requests changed 85, 88 and 68 files.
  The first pull request announced four parts; three were enough.

## Decisions taken without asking

- No attribution trailer on commits and no footer in pull request bodies: the session's instructions forbid them.
- Sub-agents (Opus; Fable sub-agents were not available until 2027-01-03) implemented lanes of findings and reviewed;
  the orchestrating session held the ledger, the gates and the merges.
- **One guard of unsaved changes.** While this plan built its own guard in `navigation/history.ts`, PLAN-UI3-11 landed
  another one on `main` (`registerLeaveGuard`, `passesLeaveGuards` in `forms/index.ts`). This plan adopted `main`'s and
  removed its own. Consequence: the browser's Back and Forward are never asked (WR2-022's proposal is given up), and
  `machine-settings.adoc` and `components-fields.adoc` say so.
- A leave question closes by itself when its form is no longer changed (saved, or its text dropped); the held change is
  then made again as a new one, so another changed form is asked.
- On Leave, the settings view gives up what its documents and retention forms held (a form whose save runs is left to
  it); a field changed while the step opens is asked about before the route opens.
- A plan's settings dialogue stays open until its Save has settled (Close disabled, Escape ignored); every field of one
  Save is sent from the values it was pressed with.
- The start view is `main`'s, with two parts of WR2-033 re-applied: Continue asks before it goes on without a typed
  description, and the description that holds text stays open when the first source arrives beside it.
- WC-188 is left to `main`'s `createFormKeyboard`, which was kept; `DecomposeAgainDialog` (a component of `main`) now
  says the leave question in the words of a dialogue.
- The steward's advice consent names both steps that ask for it (new text `web.settings.consents.where.steps`).
- Retention fields stay those of `CLEANUP_CATEGORY_ORDER`; the design sentence was corrected to say so (a category the
  record gains keeps its value and gets no field until it has a label).
- Served call settings only for the proposed harness; `github.consent` kept; the terminal badge reads `setup 1/8`;
  `sonar.key` leads to `providers.verify-consent`, and `providers: list<text>` in the mock.
- After the merge of `main` at `f838cb295` (17 `.adoc` files, one conflict in `machine-settings.adoc`, both sides
  kept) the local builds were not run again: they stand at `3a975e74f`, whose code is the same; the checks and the
  merge queue built the merged head.
- Another session (PLAN-UI3-4) asked to hold merges for 50 minutes; agreed, at no cost to this plan.
- **Commits no reviewer saw.** CodeRabbit is `review_complete_after_handling`. #1049: `214cf4f09`. #1054: everything
  after `fc595efb9` (`ac903ca1c`, `74aaa9ce2`, `e5ea98b1e`). #1059: `3a975e74f` and the merge `2a7ad47d8`; CodeRabbit
  reviewed `86f218fb2`, `0758467c8` and `19c7c2001`.
- Review of #1059: 14 inline comments of CodeRabbit, all minor, no finding in a review body (the gate's count of 0
  agrees). 13 fixed with tests seen failing first; the request to derive retention fields from the wire record was
  answered and withdrawn by the reviewer; the request to derive the consent's steps from the wire is an ask to the
  runtime. A fresh reviewer read the first fixes and found six minor points, all fixed.
- Sourcery refused #1059 for its size (over 2,500 changed lines); it is optional.

## Questions asked

None was put to the operator during the run. The open questions that block nothing are listed below under Questions
for the operator.

## Residue

- **The progress file of this run was truncated by the run's own command** (a one-line Python rewrite that opened the
  file for writing before reading it), about five hours before the end. It was rebuilt from the session's transcript
  as `progress-recovered.md`; the evidence files were not touched. Cost: none for the code, about ten minutes for the
  landing.
- Two fixes of the review have no test of their own: a settings form whose save runs is not reset on Leave, and a
  resent withdrawal takes the consent as the record names it at that time.
- Unstable tests of other plans met on the way: `StartDialogueTest.fieldPromptWrapsBetweenItsKeys` on Java 27 (it
  dropped #1054 from the merge queue once; green locally with the same seed);
  `PmConsoleBehaviourTest.aLockedRefreshGivesUpWithinTheBound` (a 5-second wait, failed one local gate run with five
  builds on the machine); `ChatProposalsTest` and `AnswerLosesNothingTest.closureCheckNotAnswered` under load.
- `ActVerbsTest.reasonArrivesAsTyped` (PLAN-UI3-1x, `d0d991e57`) appends a generated word to `fix C:\temp\`; with the
  word `EXZgsJqFsrAebbWRbgMRmA` the backslash before it was lost (`C:\\tempEXZ…` in the request) and the `main`
  build of this plan's merge failed once on Java 27. Either the line parser eats `\E`, which is a defect of the
  terminal client, or the test's input is too wide; not read further here.
- The first test of the theme audit times out at pairing when the dev server starts under load.
- `DecomposeAgainDialog` keeps its own copy of the leave question beside the guard; the guard has duplicate tests from
  both plans; `test/leaveGuard.ts` `mountDirtyForm` (from `main`) has no importer.
- WR2-212 is not repaired (the wire carries no link); the providers' Check list of WR2-020 is not built; WR2-285 has a
  stylesheet test only; a refusal is shown twice on the token screen; "Steward"/"steward" in German.
- The RolesReview comment of #1054 about a stale hand edit was declined (thread answered; the reviewer noted that it
  stays unaddressed).
- StartView: when a source arrives from another client while another kind's form is open and description text is
  typed, two forms stand open. `DecisionView` keeps one small counter per ended decision until it is unmounted.
- What this runbook missed is in the last message to the operator.

## Findings, one line each

The notes record a failing run before the repair for the test named on each "repaired" line. Test files are in `pm-web-app/src/lib/`. A line that says "stylesheet test" or "source test" names a test that reads the rule or the source, not the layout.

### D1 The steps and the frame

- WR2-181: repaired — the step bar marks one step, the one the state belongs to; test `StepBar.test.ts` ("marks one step only, the one the state belongs to (WR2-181)").
- WR2-274: repaired — finished steps are ticked and open a summary as soon as the run has passed them; test `StepBar.test.ts` ("ticks a step and lets it be opened as soon as the run has passed it (WR2-274)").
- WR2-273: repaired in part — the setup says "Answered elsewhere." when another client answered; test `OnboardingView.test.ts` ("says that a state was answered elsewhere, and invents no answer (WR2-273)"). Left: what was answered and where, because the wire does not carry it.
- WR2-176: repaired — the mascot stands beside the list of steps and is hidden on a phone; test `OnboardingView.test.ts` ("sets the mascot beside the list of steps, and hides it on a phone (WR2-176)").
- WR2-177: repaired — the start has its own sentence with the number of steps and where a visit continues; test `OnboardingView.test.ts` ("says how many steps there are and where the next visit continues (WR2-177)").
- WR2-350: repaired — the way back and the act of a later run share one row; test `OnboardingView.scenarios.test.ts` ("sets the way back and the act of … on one row (WR2-350)").

### D2 Language and the first look

- WR2-184: not true — since PLAN-UI3-5 the design has neither the origin of the proposal nor "Why?"; the step was brought to that design and asks for the language of the models; test `OnboardingView.firstlook.test.ts` ("step 1 asks for the language of the models (WR2-184)").
- WR2-182: repaired in part — the act reads "Finish", each reason stands in words, and the line says that no model was asked; test `OnboardingView.firstlook.test.ts` ("ends with Finish, says each reason in words, and says that no model was asked"). Left: the design's "gh logged in" for the providers, because the state does not report what was detected.
- WR2-183: repaired — each row of the result is stacked on a phone and no label breaks inside a word; stylesheet test `OnboardingView.firstlook.test.ts` ("stacks each row of the result on a phone, and breaks no word of a label (WR2-183)").
- WR2-349: repaired — the state of the local model is indented with the text of its row; stylesheet test `OnboardingView.firstlook.test.ts` ("indents the state of the local model with the text of its row (WR2-349)").
- WR2-346: repaired — the list of steps has the same inner space on all four sides; stylesheet test `OnboardingView.firstlook.test.ts` ("gives the list of steps the same inner space on all four sides of its box (WR2-346)").
- WR2-196: repaired — the model groups carry the harness names, the default is marked, and Back is offered (members served by the mock only); test `OnboardingView.firstlook.test.ts` ("names the groups as the harness list does, marks the default, and offers Back").

### D3 Harnesses

- WR2-014: repaired — the first run offers Look again and, under Advanced, a harness that is not listed; test `OnboardingView.harness.test.ts` ("opens the way to a harness that is not listed in place, below the list (WR2-014, WC-036)").
- WR2-015: repaired — an unsupported version is named with the range that is needed; test `OnboardingView.harness.test.ts` ("says that a version is not supported and which one is needed (WR2-015)").
- WR2-016: repaired in part — the page is a form with executable, name, id, "Start from" and the call settings; test `OnboardingView.harness.test.ts` ("draws the form of the design with what the state serves (WR2-016, WC-037)"). Left: the groups environment, tools, commands and limits, and filling in the settings of the profile chosen under "Start from"; no state serves them.
- WR2-017: repaired — the verification lists each stage as passed, failed, running or not run, and leads to the field; test `OnboardingView.harness.test.ts` ("draws one line per served stage with its result, never the working ring (WR2-017)").
- WR2-185: repaired in part — one column "default" has one round button per ticked row; test `OnboardingView.harness.test.ts` ("has one column "default" with one round button per ticked row, and no second word in the row"). Left: the signs `CX` and `AG` of the design, which follow from no rule and need a monogram in the profile.
- WR2-188: repaired — the title reads "No harness passed its check"; test `OnboardingView.harness.test.ts` ("heads harness.probe-failed with what happened and keeps no stale sentence (WR2-188)").
- WR2-189: repaired — "Check again" is the filled act where no harness was found (preselection served by the mock only); test `OnboardingView.harness.test.ts` ("fills Check again where no harness was found (WR2-189)").
- WR2-192: repaired — the page shows what is installed with the verified profile; test `OnboardingView.harness.test.ts` ("shows what is installed with the profile of a verified harness (WR2-192)").
- WR2-193: repaired — the page says that plan-marshall does not know the harness, names it, and leads back; test `OnboardingView.harness.test.ts` ("says that plan-marshall does not know the harness, leads back, and names it on the act (WR2-193)").
- WR2-190: repaired — the confirmation lists each harness with path, version, digest and tokens, and the act names the number; test `OnboardingView.harness.test.ts` ("lists the chosen harnesses by name with what is served, never by the wire id (WR2-190, WC-189)").
- WR2-186: repaired — a repairing command has Copy and says that it runs in a terminal; test `OnboardingView.harness.test.ts` ("gives the command of harness.probe-failed Copy and says where it runs (WR2-186)").
- WR2-201: repaired — only the box and the name of a greyed row are dimmed, the reason keeps the secondary text colour; stylesheet test `OnboardingView.harness.test.ts` ("keeps the reason of a greyed row in the secondary text colour, and greys only the box and the name (WR2-201)").

### D4 Roles and proposals

- WR2-195: repaired in part — the wait shows one line per enrolled harness with what its probe found; test `OnboardingView.roles.test.ts` ("the models are listed and the steward advises (WR2-195)"). Left: the elapsed time and "Continue without the advice", which no state serves, and a separate heading, which the design does not draw.
- WR2-197: repaired — the sentence counts the roles that are on the default, proposed, accepted, changed and open; test `OnboardingView.roles.test.ts` ("counts what is applied, proposed and open, never "all" while it is not").
- WR2-199: repaired — the page shows the steward at work without an act, and the departures are decided in the roles list; test `OnboardingView.roles.test.ts` ("the steward proposes (WR2-199)").

### D5 Consents

- WR2-180: repaired in part — a consent with one answer shows no lone button, and the automatic run lists what it installs and fetches; test `OnboardingView.consents.test.ts` ("a consent with one answer (WR2-180)"). Left: "List every action", because no state serves the list.
- WR2-194: repaired in part — both consents stand with their own tokens, and the filled act names both; test `OnboardingView.consents.test.ts` ("the consent for the models and the advice (WR2-194)"). Left: "don't ask again" for each of the two, because the state offers one `yes`.
- WR2-198: repaired — the consent names the role, the harness and the model that run; test `OnboardingView.consents.test.ts` ("names the role, the harness and the model in the line of what runs").
- WR2-202: repaired — the question asks for the one method shown, and "Sends" labels where the audio goes; test `OnboardingView.consents.test.ts` ("asks for the one method the frame shows"). The label "Sends" was already there before this plan.
- WR2-209: repaired — the later run shows what is looked for, where, what never happens and the tokens (members served by the mock only); test `OnboardingView.consents.test.ts` ("the consent of a later run of the harnesses (WR2-209)").
- WR2-279: repaired — "Not now" is answered with "Nothing was done." under the title; test `OnboardingView.consents.test.ts` ("keeps the screen of a needed consent and says under the title that nothing was done").

### D6 Providers and tokens

- WR2-018: repaired — the page has a masked token field and the one act "Store and check it"; test `OnboardingView.providers.test.ts` ("shows the masked field with the one act Store and check it (WR2-018)").
- WR2-203: repaired in part — the page says that the choice holds and that a later change moves the tokens; test `AspectChoice.test.ts` ("says that the choice holds and that a later change moves the tokens (WR2-203)"). Left: what each store protects against, which waits for its design (Settle first); the generic lines stay.
- WR2-204: repaired — a missing token is said, the variant can be chosen, and the sentence on the projects stands; test `AspectChoice.test.ts` ("says that a token is missing where the runtime serves it, and nothing where it serves neither (WR2-204)").
- WR2-205: repaired — the act is named after the question of its state; `sonar.consent` is gone from the mock (Settle first); test `OnboardingView.providers.test.ts` ("names the act after the question of its state, not after the kind (WR2-205)").
- WR2-206: repaired — "Enter the token again" is the filled act, and going on without is the quiet one; test `OnboardingView.providers.test.ts` ("fills Enter the token again and leaves going on without as the quiet act (WR2-206)").
- WR2-208: repaired — the end of the check shows the result of each provider and the plans that go on; test `OnboardingView.providers.test.ts` ("shows the result per provider and the plan that goes on (WR2-208)").

### D7 Waiting and the summary

- WR2-178: repaired — a check lists each provider with its own mark, and a German sentence says that the page can be left; test `OnboardingView.waits.test.ts` ("draws one line per provider with its own mark, a spinner until it is ready or not").
- WR2-187: repaired — a state in which the server works shows no act; test `OnboardingView.waits.test.ts` ("draws no act in a working state, whatever link it lists").
- WR2-191: repaired — a recorded report shows a tick and its sentence, and no ring (member `recorded` served by the mock only); test `OnboardingView.waits.test.ts` ("a state that reports a finished record shows it as finished (WR2-191)").
- WR2-295: repaired — a long wait shows the waiting mark in place of the ring; test `OnboardingView.waits.test.ts` ("shows the waiting mark at 20 px beside the line that says what runs, and no ring").
- WR2-179: repaired — headings carry no runtime sentence, and the values of the settings are built from served figures; tests `OnboardingView.waits.test.ts` ("no sentence of the runtime stands under a heading of the catalogue (WR2-179)") and `SettingsView.test.ts` ("writes the value of each aspect from the served figures, in the chosen language (WR2-179)"). Harnesses, Models, Roles, Credentials and Providers take their figures from `values`, which only the mock serves; without it the runtime's sentence stands. The step summaries of the summary and completed screens are still the runtime's English.
- WR2-351: repaired — a later run says that the present values are filled in; test `OnboardingView.waits.test.ts` ("a later run says what to do, in the client’s words (WR2-351)").

### D8 Settings: each aspect can be seen and changed

- WR2-019: repaired — the later run of the store shows both stores with the present one chosen (list served by the mock only); test `OnboardingView.providers.test.ts` ("shows both stores of a later run as in the first run, the present one chosen (WR2-019, …)").
- WR2-207: repaired — Change runs that aspect alone, with one step in the bar and the head "Settings"; test `StepBar.test.ts` ("shows one step alone for a later run of it (WR2-207)").
- WR2-212: not repaired — the wire carries no link for it: no runtime serves `reconfigure:steward`. The web app draws "Ask the steward…" only where the settings record offers it, which only the mock does.
- WR2-220: repaired — a Change that cannot open says so and offers to try again; test `OnboardingView.test.ts` ("says that the step could not be opened, and tries again (WR2-220)").
- WR2-221: repaired — a later run without recorded values says so and offers only the way back; test `OnboardingView.providers.test.ts` ("says that the recorded values of … could not be read, and offers only the way back (WR2-019, WR2-221)").
- WR2-020: repaired in part — the store and the providers on the Credentials tab have Change; test `SettingsView.test.ts` ("offers Change on the store and on the providers of the credentials tab, and sends their link (WR2-020)"). Left: the providers' list with Check and Check all, because no runtime serves a result, its time or a link.
- WR2-214: repaired — a token that has expired or expires within 14 days has a mark and the attention colour; test `SettingsView.test.ts` ("marks a token that has expired or expires within 14 days, and no other (WR2-214)").
- WR2-218: repaired — the field stands without the terminal sentence on this machine; the command replaces it on the network; test `SettingsView.test.ts` ("shows the field and no terminal sentence in the token dialog on this machine (WR2-218)").
- WR2-046: repaired — the network listener has one name in both languages, and an act opens its dialog; test `SettingsView.test.ts` ("calls the network listener by one name and opens its dialog with an act (WR2-046)").
- WR2-211: repaired — Copy, Move and Ask are explained, and the network reason stands only where Move is disabled; test `SettingsView.test.ts` ("says what Copy, Move and Ask mean, and nothing about the network on this machine (WR2-211)").
- WR2-272: repaired — the model of a role is chosen from the models allowed for its harness (list served by the mock only); test `OnboardingView.roles.test.ts` ("offers the models allowed for the harness of the row, not a field for any text").
- WR2-372: repaired — the list holds only units with a copy on this machine; test `SettingsView.test.ts` ("lists the machine’s own copies only, never a unit that is compiled only (WR2-372)").
- WR2-210: repaired — the last aspect is called "Plans", in German "Pläne"; test `SettingsView.test.ts` ("calls the last aspect Plans, in German Pläne (WR2-210)").
- WR2-213: repaired — the value of an aspect stands without "From the runtime:"; test `SettingsView.test.ts` ("shows the value of an aspect alone, without a word about where it comes from (WR2-213)").
- WR2-219: repaired — the kind stands once, Replace has a select with translated words, and the store is named; test `SettingsView.test.ts` ("names the kind once in the dialog of a rotated token and says where it is kept (WR2-219)").
- WR2-021: repaired — a failed read of the settings says so and offers Try again; test `SettingsView.test.ts` ("says that the read of the settings failed, with Try again, on every tab that reads them (WR2-021)").

### D9 Settings: devices, retention, consents, unsaved changes

- WR2-002: repaired — on a phone the devices table keeps every column and scrolls in its own area (decision of Settle first); test `SettingsView.test.ts` ("keeps every column of the devices on the phone, in a scroll area of its own (WR2-002, WC-163)").
- WR2-045: repaired — the other acts of a row are hidden while its name is edited; test `SettingsView.test.ts` ("hides the other acts of a row while its name is edited, on one line (WR2-045)").
- WR2-285: repaired — the act and the row menu stay on one line; stylesheet test only, `SettingsView.test.ts` ("keeps the act and the row menu of a device on one line (WR2-285)").
- WR2-047: repaired — the dialog speaks in the plural, names the devices, and the act gives their number; test `SettingsView.test.ts` ("speaks of several devices in the plural and names them before revoking all others (WR2-047)"). The project dialogs among the finding's rows were not touched.
- WR2-055: repaired — a number out of range is marked at its field and holds Save with the reason; test `SettingsView.forms.test.ts` ("marks the field, says the minimum under it and holds Save back with the reason").
- WR2-216: repaired — Retention shows a figure for each of the five kinds and the reminder; test `SettingsView.forms.test.ts` ("shows a figure for each kind of ended work, and the reminder").
- WR2-217: repaired — Withdraw asks in place with "Keep it" and says where the consent is asked again; test `SettingsView.forms.test.ts` ("asks in place, names the consent and where it is asked again, and withdraws nothing yet").
- WR2-022: repaired in part — leaving a changed form by the app's navigation or a reload asks first; test `SettingsView.forms.test.ts` ("asks before a destination of the rail is opened, and stays with the value"). Left: the browser's Back and Forward, given up because the guard mechanism of `main` was adopted, which never asks there.
- WR2-033: repaired — a typed description, a decision's note and changed plan settings are not dropped without a question; tests `StartView.test.ts` ("a description that was typed and not added (WR2-033)"), `DecisionView.test.ts` ("asks before the app leaves a decision whose note is typed and not sent (WR2-033)") and `PlanSettingsModal.test.ts` ("closing with a value that is not saved (WR2-033)"). The start view is the version of `main` with two repairs applied again.
- WR2-290: repaired — "Saved" stands once, in the form, in the success colour; test `SettingsView.forms.test.ts` ("says Saved once, in the form, in the success tone"). The row `hold-retried` of the finding is not in the settings and was not touched.
- WR2-353: repaired — "Design a unit" is as wide as its text; test `SettingsView.forms.test.ts` ("Design a unit (WR2-353)").
- WR2-354: repaired — the line stands above the buttons where the row is too narrow; stylesheet test `SettingsView.forms.test.ts` ("puts the line above the buttons where the row is too narrow for both").

Two later review fixes of the settings page have no test of their own: a form whose save runs is not reset on Leave, and a withdrawal that is sent again takes the consent as the record names it then.

### D10 What the code audit found in these files

- WC-022: repaired — the dialog says that the state is unknown while it is read or could not be read; test `LanListenerModal.test.ts` ("a state that is not read (WC-022)").
- WC-026: repaired — same repair as WR2-021; test `SettingsView.test.ts` ("says that the read of the settings failed, with Try again, on every tab that reads them (WR2-021)").
- WC-027: repaired — same repair as WR2-217; test `SettingsView.forms.test.ts` ("withdrawing a remembered consent (WR2-217, WC-027)").
- WC-033: repaired — the button of a done step is named by the label it shows; test `StepBar.test.ts` ("names a done step by the label it shows, and says what the button does (WC-033)").
- WC-036: repaired — same repair as WR2-014; test `OnboardingView.harness.test.ts` ("opens the way to a harness that is not listed in place, below the list (WR2-014, WC-036)").
- WC-037: repaired — executable, name, id, "Start from" and the call settings can be entered; test `OnboardingView.harness.test.ts` ("draws the form of the design with what the state serves (WR2-016, WC-037)").
- WC-145: repaired — the focused field shows its ring, and the success line is a status in the success colour; test `CredentialEntry.test.ts` ("says that the secret is stored as a status in a region the page already holds (WC-145)").
- WC-146: repaired — the turn-off act is a secondary button; test `LanListenerModal.test.ts` ("draws the turn-off act as a secondary button (WC-146) and asks for confirmation in a non-loopback session").
- WC-147: repaired — a failed turn-off says the sentence of the error; test `LanListenerModal.test.ts` ("says the sentence of the error, not the act’s own words, when turning off fails (WC-147)").
- WC-156: not true — already repaired before this plan: the runtime's record of the revocation wins over the page's own; test `SettingsView.test.ts` ("says who revoked this browser and when, until the runtime reports it itself").
- WC-157: repaired — results of acts are announced through status regions that already stand; test `SettingsView.behaviour.test.ts` ("status messages (WC-157)").
- WC-158: repaired — a message stands with its form and goes when the tab changes; test `SettingsView.behaviour.test.ts` ("a message and its part (WC-158)").
- WC-159: repaired — renaming takes the focus, saves on Enter, cancels on Escape and returns the focus; test `SettingsView.behaviour.test.ts` ("renaming a device by the keyboard (WC-159)").
- WC-160: repaired — the five lists are keyed by what they show; test `SettingsView.behaviour.test.ts` ("lists keyed by what they show (WC-160)").
- WC-161: repaired — the section act and its count follow the language and the list; test `SettingsView.behaviour.test.ts` ("labels and counts that follow (WC-161)").
- WC-162: repaired — save, withdraw and turn-off are sent once and show that they run; test `SettingsView.forms.test.ts` ("an act that is running (WC-162)").
- WC-163: repaired — every column stays in a scroll area, by the decision of Settle first in place of labelled pairs; test `SettingsView.test.ts` ("keeps every column of the devices on the phone, in a scroll area of its own (WR2-002, WC-163)").
- WC-172: repaired — only a ticked harness has a default button, and a line names the new default; test `OnboardingView.harness.test.ts` ("makes the first ticked row the default when the default is unticked, and says so").
- WC-173: repaired — Add and Record give their reason while they are disabled; test `ModelsChoice.test.ts` ("disables Add and the record with their reason, and keeps both in the tab order (WC-173)").
- WC-174: repaired — the bar has the eight steps of the design; ② Ecosystems has no screen and opens nothing; test `StepBar.test.ts` ("renders the eight steps of the design in their order, and Done").
- WC-175: repaired — the buttons of the bar are at least 2.75rem on a phone; stylesheet test `StepBar.test.ts` ("gives the buttons of the bar the size of a finger on a phone (WC-175)").
- WC-180: repaired — Allow is held with the empty fields named, and a field is checked on leaving it; test `SpeechScreen.test.ts` ("what the form says before the click (WC-180)").
- WC-181: repaired — the primary act is the link the runtime preselects, never the last one; test `OnboardingView.test.ts` ("the primary act is the link the runtime preselects (WC-181)").
- WC-182: repaired — the focus after Change is found through the row; test `OnboardingView.roles.test.ts` ("moves the focus into the opened row of a role whose id is no selector (WC-182)").
- WC-183: repaired — Change and Advisory say by `aria-expanded` whether they are open; test `OnboardingView.roles.test.ts` ("says whether Change and Advisory are open, each by aria-expanded (WC-183)").
- WC-184: repaired — decisions and edits are derived, and no effect writes them; source test `OnboardingView.roles.test.ts` ("reconciles no state inside an effect (WC-184)"). No behaviour test can tell the two forms apart.
- WC-185: repaired — every list of these screens is keyed by its row; source tests `OnboardingView.tidy.test.ts` ("every list of a screen is keyed (WC-185)") and `OnboardingView.harness.test.ts` ("keys every list of … by the id of its row, never by its index (WC-185)").
- WC-186: repaired in part — `handleInlineEditKeyDown`, `FormStatusResult`, `getErrors`, `isSubmitDisabled` and the other unused members are removed, and forms of the app use the module; no test of its own, because it is a removal. Left: `createFormKeyboard` stays for the start view, and `resetRoleEditSession` is still exported for tests only.
- WC-187: repaired — the control is looked for in the form that was submitted; test `forms.test.ts` ("focuses the control of the form that was submitted when another form holds the same key (WC-187)").
- WC-188: not repaired — left to the keyboard helper `createFormKeyboard` of `main`, which the start view uses and which was kept.
- WC-189: repaired — the confirmation prints the default harness by its name; test `OnboardingView.harness.test.ts` ("names the default by its name where the state lists no harness (WC-189)").
- WC-190: repaired — an aspect without a catalogue text is printed as reported, and no role is invented; test `OnboardingView.tidy.test.ts` ("prints an aspect the catalogue does not know as the runtime reports it").
- WC-191: repaired — weights and the badge size come from the tokens; stylesheet tests `OnboardingView.tidy.test.ts` ("the screens take their weights and sizes from the tokens (WC-191)") and `AspectChoice.test.ts` ("takes every weight from the scale (WC-191)").
- WC-192: repaired — the unload listener stands on `<svelte:window>`; source test `UnsavedChangesGuard.test.ts` ("listens for the unload through the window element of the component, not in an effect").
- WC-274: repaired — the rule of the rename field is bound to the view's own element; stylesheet test `SettingsView.behaviour.test.ts` ("binds the rule of the rename field to the view’s own element (WC-274)").
- WC-277: repaired — the heading is found inside the page's own element and the height follows the frame; test `OnboardingView.test.ts` ("takes its height from the frame and finds the heading without a test id (WC-277)"). The `PairingView` part was already repaired.
- WC-278: repaired — lists without bullets keep the list role by one shared rule; test `OnboardingView.tidy.test.ts` ("a list without markers keeps its role by one rule (WC-278)").
- WC-279: repaired in part — the dead rule, the old property value and the stale comment are gone; tests `OnboardingView.tidy.test.ts` ("does not say that the mode screen draws the summary") and `OnboardingView.harness.test.ts` ("wraps an install hint anywhere and sets the name in the semibold of the scale (WC-279, WC-191)"). Left: the unused `legendId` in `SpeechScreen.svelte`.
- WR2-347: repaired — the rest left by PLAN-UI3-6: `ProvidersFailedScreen` draws one line between the list and the acts; test `OnboardingView.providers.test.ts` ("draws one line between the list and the acts where no token can be entered (WR2-347)").

## Asks to core or the daemon

Unless a line says otherwise, the mock runtime serves the member and the notes name no real runtime that does.

The setup as a whole:

- The step members carry the design's step number (1 to 8, the ecosystems 2), and a count of done steps is the number of the last step done: `onboard.step` and `onboard.steps` of the runtime status, `completed_steps` and the keys of `step_summaries` of an onboarding state, `done` and `of` of `progress.changed`, `aspects[].step` of the settings record (WC-174).
- `completed_steps`, `step_summaries` and `onboard.step` of the provider checks (`github.*`, `sonar.*`) count the steps before the providers, which is 6 (WC-174).
- A state that replaced an answered one, or its event, says what was answered, on which channel and by which device; not in the mock (WR2-273).
- Every state of a set-up machine that waits for the operator offers the link `settings`, not preselected. The mock offers it on `settings.store-credential`, `settings.verify-providers`, `providers.verified`, `settings.withdraw` and `harness.reconfigure-consent`; not on `roles.speech-consent`, nor on the working states `roles.speech-write`, `roles.speech-check` and `settings.record` (WR2-207).
- The settings record and the links of `settings.choose` use one name for an aspect (`harness`/`harnesses`, `catalogue`/`models`, `store`/`credentials`, `defaults`/`plan-defaults`), or the record carries the id of its link; not in the mock (WR2-207).
- The summaries of the steps (`step_summaries`, `aspects[].summary`) come with their figures; not in the mock (WR2-179).
- The states whose title needs a figure serve it: `count` on `harness.probe-consent` and `harness.probe`, `name` on `harness.blocked`, `harness.add-consent` and `harness.verify-profile`, `store` on `store.consent`; not in the mock (WR2-179).
- A state that reports a finished record says so with its figures (`recorded`), or has a kind of its own: `harness.enrol`, `harness.install-profile`, `catalogue.record`, `roles.validate`, `store.record`, `providers.record`, `defaults.record` (WR2-191).
- A state of kind `working` offers no link, and the outcomes of a job (`submitted`, `infeasible`, `lost`) are no links of the operator; the mock's `roles.propose` still lists `submitted` (WR2-187).
- A check reports each item while it runs (`ready` absent), not only the finished list; not in the mock (WR2-178).
- The result of the automatic run reports what was detected where the reason is `detected`; not in the mock (WR2-182).

Harnesses:

- `harness.choose` and `harness.reconfigure`: the link `recheck` (WR2-014).
- A harness row: `supported_versions` where `supported` is false (WR2-015).
- `harness.add`: `profiles[]`, `call`, the link `back`, and `params` on the link `submit` (WR2-016).
- `harness.add`: the settings of the profile chosen under "Start from" and the groups environment, tools, commands and limits; not in the mock (WR2-016).
- `harness.verify-profile`: `verification.findings[]` (`stage`, `finding`, `field`, `fix`) and `preselected` on `edit` (WR2-017).
- `harness.probe-failed` and `harness.verify-profile`: the kind while they show a result with an act; the mock says `operator_wait` (WR2-187).
- `harness.none`: `preselected` on `recheck` (WR2-189, WC-181).
- `harness.none`: what was looked for as a field, not only inside `summary`; not in the mock (WR2-179).
- `harness.blocked` and a check of `harness.probe-failed`: `command` beside `fix` (WR2-186).
- `harness.confirm`: `harnesses[]` with `harness_id`, `name`, `path`, `version`, `digest`, `token_usage`, `default` (WR2-190).
- `harness.add-confirm`: `name`, `client_id`, `profile_path` (WR2-192).
- `harness.unknown`: the link `back` (WR2-193).
- A harness profile carries a monogram; not in the mock (WR2-185).
- `harness.reconfigure-consent`: the members of `harness.consent` (`looks_for`, `in`, `runs`, `never`, `tokens`) (WR2-209).

Models and roles:

- `catalogue.select`: `harnesses[]` (`harness_id`, `name`), `default` and the link `back` (WR2-196).
- `catalogue.consent`: `consents[]`, one entry per consent (`kind`, `runs`, `tokens`; for `model_advice` also `role`, `harness`, `model`) (WR2-194).
- `catalogue.consent`: the names of the enrolled harnesses, and a way to remember one of the two kinds; not in the mock (WR2-194).
- `catalogue.models` and `catalogue.advise`: `harnesses` and the probed `models`, or a result per harness (WR2-195).
- A model at work: when it started, and a link by which the operator leaves it; not in the mock (WR2-195).
- `catalogue.reconfigure`: `models`, `harnesses`, `default` and the recorded models (WR2-221).
- `roles.propose`: `role`, `harness`, `model`, `tokens` of the task at work (WR2-199).
- `roles.review` and `roles.reconfigure`: `models`, the models the catalogue allows (WR2-272).
- `roles.speech-consent`: no link `yes` for the two kinds that are only remembered (`transcribe_browser`, `transcribe_provider`); the mock still offers it (WR2-180).
- `aspects[].acts` of the settings record with `steward`, the link `reconfigure:steward` of `settings.choose`, and the states `roles.reconfigure-consent` and `roles.proposed.reconfigure`; the names are the contract owner's to confirm (WR2-212).

Consents:

- `auto.consent`: `installs` and `fetches` (WR2-180).
- `auto.consent`: the list behind "List every action", each scan and probe with its command and whether it is remembered; not in the mock (WR2-180).
- A remembered consent names the state that asks it (for example `asked_in`); not in the mock (WR2-217).

Credentials and providers:

- `store.reconfigure`: `stores` beside `current` (WR2-019).
- `providers.select`: `variants` per row, and `set` takes the chosen list `providers` and skips the token state where no chosen provider lacks its token (WR2-204, WR2-018).
- `providers.credentials` and `sonar.key`: `provider_id`, `store`, and the name of the text parameter of `set` (WR2-018).
- `providers.credentials`: `set:<key>` leads to the consent of the check, and there is no `continue` while the token is missing (WR2-018).
- `providers.credentials` and `sonar.key`: the link `back` to `providers.select` (WR2-018, WR2-205).
- `providers.credentials`: the state leaves by itself once the token is stored elsewhere (WR2-018).
- `providers.failed`: the link `fix_credential`, marked `preselected` (WR2-206, WC-181).
- `providers.verified`: `providers` with `provider`, `name`, `ready`, `cause` (WR2-208).
- `providers.reconfigure`: `providers` (the rows of the first run), `use` filled with the ids in use, and what `set` takes (WR2-221).
- The settings record: per provider the result and the time of its last verification; `settings.choose`: links to check one provider and all; not in the mock (WR2-020).
- The settings record, each entry of `credentials`: `accepted_kinds` (WR2-219).
- The settings record, each entry of `aspects`: `values` with the figures and names of its sentence (`harnesses`, `model_count`, `harness_count`, `role_count`, `store_name`, `providers`) (WR2-179).

## Questions for the operator

- `github.consent` stands in no design document. Is it kept and designed, or removed like `sonar.consent`?
- Does a machine on which nothing is done show the badge `setup 0/8` or `setup 1/8`? Built: `setup 1/8`, the step the run stopped at.
- The automatic run marks no step in the bar, because it goes through all of them. Is that wanted?
- `providers.verified` shows "Open the machine settings" beside the primary "Continue", and both lead to the same place. Is the second button wanted?
- Should the first look say where its proposal comes from ("from your system") and offer "Why?"? The design has neither (WR2-184).
- What does the state serve for "List every action", and is the list drawn in place below the fields or as a disclosure (WR2-180)?
- How does the remembered answer of one of the two consents for models and advice travel: a link per kind, or a member of the body (WR2-194)?
- Should a model at work show the elapsed time, from which member of the state, and may the operator leave `catalogue.advise` and `roles.propose` by a link, with which id and to where (WR2-195)?
- In the mock, `roles.propose` names two departures (`qgate`, `refine`) and `roles.review` marks one. Which is meant?
- What does a later run show when the runtime serves the recorded value but no list to choose from? Built: the value as rows, one sentence, the way back and one act that keeps it. Is the keeping act wanted, and does a store kind such as `os` get a name?
- When a changed form is discarded while the question of unsaved changes stands, the question closes as "Leave". Is that wanted?

Counts: repaired 96, repaired in part 12, repaired without test 0, not repaired 2, not true 2, no note 0, total 112

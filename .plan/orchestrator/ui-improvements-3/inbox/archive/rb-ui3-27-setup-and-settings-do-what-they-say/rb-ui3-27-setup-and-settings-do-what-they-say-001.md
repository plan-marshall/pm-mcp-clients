envelope_version=1
sender_type=plan
sender_id=rb-ui3-27-setup-and-settings-do-what-they-say
epic=ui-improvements-3
kind=landing
created=2026-12-31T15:27:21Z

```landing-facts
schema=landing-facts/1
plan_id=rb-ui3-27-setup-and-settings-do-what-they-say
epic=ui-improvements-3
pr=#1081
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2,claude-opus-5-6
effort=not-named
plugin_version=0.1.2369
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=1
review_body_findings_handled=1
sonar_open_new_issues=0
```

## Deliverables

Two pull requests: #1077 (part 1, 90 files, merge commit `457ac60f9`) and #1081 (part 2, 65 files, `888f12378`).

- **D1, a later run follows the contract's states: met.** The mock serves a later run in the first run's states
  (scenario keys `<id>@later`). Tests: `runtime.test.ts` (Change opens each of the seven aspects, answers stubbed),
  `machineSteps.test.ts`, `OnboardingScenarioTest`, `LaterRunRecordsScenarioTest`, `AspectRunSourceTest`,
  `HarnessChoice.test.ts`; `onboarding.spec.js` walks a later run of the harnesses and takes a provider out. No single
  test walks all seven aspects against the mock.
- **D2, what is sent is what was typed and shown: met.** `OnboardingView.providers.test.ts`, `CredentialEntry.test.ts`,
  `OnboardingView.roles.test.ts`, `ConsentScreen.test.ts`, `OnboardingView.consents.test.ts`.
- **D3, the settings name what an act touches: met.** A consent is withdrawn by its id
  (`DELETE /api/v1/machine/consents/{consent_id}`) in both clients and the mock: `SettingsView.acts.test.ts`,
  `ConsentWithdrawTest`, `ConsentWithdrawalRouteTest`, `onboarding.spec.js`.
- **D4, the harness screens say which harness and why: met but for one minor.** The value column of `auto.result` still
  shows the runtime's English sentence. The operator decided on 2026-12-30 to leave it and list it as an ask, so this
  deliverable is not counted as fully met. The body of #1081 says that every "Done when" is met and names this point
  beside it; the count here is the exact one. Tests: `OnboardingView.harness.test.ts`, `StepBar.test.ts`.
- **D5, the questions of the landing, decided: met.** `SetupStatesCatalogueTest` holds the mock's setup states against
  the engine's catalogue; the 13 it does not have are asks (below). `github.consent`, `github.check` and `sonar.key`
  have no reader left in code, texts, design documents or the `ui-audit` rows; an old report below `doc/claude_review/`
  still cites them.

Final head `a5d1e2fd1`: `verify -Ppre-commit` green with nothing rewritten (Java 2539, 115, 2127, 22, 6187; 0 failures);
Playwright 466 passed, 75 skipped; all checks of the pull request green. The integration tests of `pm-operator` (79 and
2) ran locally at `ee194d980`, one commit earlier, and the theme audit (223) at `418f97a99`. Sonar: 0 open, coverage of
new code 93.2 % (part 1: 90.0 %).

## Hypotheses

- "Core does not serve the run in a representation": confirmed at core `8bb222261`; `MachineOnboarding.java:87` reads
  `onboard_run` from the retained values only.
- "The minors hold at their lines": most did. Not true: that a token typed in the _Credentials_ tab is held with a
  question on leaving (`SettingsView.svelte:839` had no guard; pinned by a test); that Cancel and Escape keep the secret
  of the rotate dialogue. The role-count sentence was no longer wrong after the states were renamed.
- "About 65 files": refuted, 137 files. Hence two pull requests.

## Findings

- CodeRabbit #1077: 16 findings (15 threads, 1 in a review body), all fixed. #1081: 6 threads, 5 fixed.
- **One finding of #1081 stays open by the operator's decision:** `SetupStatesCatalogueTest` keeps the engine's state ids
  by hand and does not notice when the engine changes them. CodeRabbit accepted the trade-off and advised against
  blocking, but would not withdraw it.
- `review-gate` answered `merge_allowed: true` for that thread only because it does not recognise "I will not withdraw
  the finding or mark it as addressed". It was not taken as a pass; the operator was asked.
- Sourcery refused the size of #1077 (6,968 changed lines, limit 2,500) and skipped #1081.
- Sonar: 12 findings on #1077, all fixed. None on #1081.
- Reviews by agents of their own: whole change, security (twice), the fixes, the merge with #1075, part 2. Two majors found
  and fixed: the providers in the settings did not follow the record, and a review fix let the mock's `PUT` grant any
  consent. A third, a design question, was kept on purpose: see the harnesses without `enrolled` below.

## Decisions taken without asking

- The split is by leaf files, not "D3 and D5 on their own" as the spec says: that cut left part 1 above 90 files,
  because those deliverables share the mock engine, the store, the texts and `SettingsView.svelte` with the rest.
- A later run is known by: the machine is set up and the state belongs to a step; else the served `aspect`; else, in
  the running client, the link that opened it. Titles have keys `onboard.<state>.title_later`.
- **Withdrawal by id replaces the withdrawal by kind that #1075 (PLAN-UI3-12) brought**, also for unknown kinds.
  `MachineSettingsUpdateRequest.withdrawConsent` is gone. The mock's `PUT` grants `check_updates` only.
- A later run of the harnesses in which no row carries `enrolled` says that it cannot be read, and offers no choice.
- `config consents --withdraw <kind>` with several entries asks which; `--yes` does not choose; under `--no-input` it
  stops with exit code 3. With one entry left it does not name the project.
- A provider in use that is not available stays listed; an unavailable OS store is not offered later; a missing default
  harness stays ticked and locked; an entry's disabled act says "secret" (`entry.credentials.empty`).
- Rename keeps the typed name when the device is gone; the rotate dialogue stays open when a save fails.
- Commits no bot reviewed as a whole: `3abd3f51a`, `757cb1947` and `dc411a57d` of #1077 (rate limit; the threads were
  confirmed against `757cb1947`).
- Commits carry no attribution trailer, by the instruction of the session.
- The merges of #1078, #1080 and #1081 were put in order with the sessions of PLAN-UI3-15 and PLAN-UI3-12.

## Questions asked

- Value column of `auto.result`: leave it, list it as an ask.
- German: "das Token"; "Steward" with a capital.
- Merge #1081 with CodeRabbit's finding on the state list open: yes, list it as an ask.

## Asks to core and the daemon (nothing filed)

- A machine-readable state catalogue that a client's build can read.
- 13 setup states only the mock has: `auto.scan`, `harness.not-logged-in`, `harness.all-failed`, `harness.probe-failed`,
  `harness.unknown`, `harness.tokens-complete`, `harness.tokens-partial`, `harness.tokens-not-reported`,
  `onboard.summary`, `providers.verified`, `settings.conflict`, `settings.plan-defaults`, `settings.reduced-aspects`.
  The reason of each stands at `KNOWN_ASKS` in `SetupStatesCatalogueTest`.
- Later run: serve `aspect` (or `onboard_run`) in the state.
- Consents: `consent_id` per record; the `DELETE` route with its answer, 404, revision and event; a grant route for
  `check_updates`; the enrolled harnesses on `catalogue.consent`.
- Harnesses: `enrolled` and `used_by_roles` per row; `harnesses[].checks[]` of `harness.probe`; the finding's members on
  `harness.add`; `executable` in the body of `known`; `name` on `harness.blocked`.
- Automatic run: figures and names instead of a finished sentence in `auto.result`; the lines of the running state.
- Roles and providers: an id of the proposal on `roles.review`; one shape for an entry of `providers`; the provider in
  the token's link id or body.
- Devices: "Revoke all others" with the list of ids the operator saw.

## Residue

- `main`: every workflow run of `457ac60f9` and of `888f12378` is green.
- `ui-audit/scripts/check-rows.mjs` still reports two rows missing: `/[...path]` and `system.updates`. PLAN-UI3-12 part 3
  adds the second.
- The page stays on "Deciding everything" against the mock, which announces no end of `auto.scan`.
- The English words `a choice` in German sentences of the terminal (`AspectRunSource`, `StateDialogue`, from #1069).
- `RuntimeCommand.rememberConsent` sends revision 0 when the settings cannot be read. The mock moves the revision without
  `settings.changed` when the interface language is recorded, and for an ignored consent `PUT`.
- Withdrawing two entries and granting one anew removes both withdrawn rows from the page.
- Other id paths of `client.ts` still resolve `.` and `..`; the payload of `device.revoked` is untyped.
- `harness.probe` shows neither version range nor fix; the later run of the harnesses has no confirmation texts of its
  own; `harness.blocked` has its plain title after a reload.
- Documents: `?5 lists them` in the consents transcript; `common.conflict.*` named where the page reads
  `web.settings.conflict.*`.
- No test for two 409 texts that name a served state (they need a race).
- Unstable under load: `epic-view.spec.js:256` and `mobile.spec.js:226` failed once each beside another session's suite
  and passed alone and in the next full run.
- Runbook: the lessons told to the user at the end of the run.

# PLAN-UI3-10: Setting up the machine, and its settings

epic: ui-improvements-3
workstream: WS-05

> Staged plan spec for `/land-spec`, cut on 2026-12-27 on the operator's word ("yes" to cutting and staging the web and terminal plans).
> Sources: the two reviews in `.plan/archived-orchestrators/ui-improvements-2/reviews/`, the agreed design in `doc/design/`, the decisions in `.plan/orchestrator/ui-improvements-3/epic.md`. Where each finding sits in the code: `.plan/orchestrator/ui-improvements-3/located/`.

## Objective

Six screens ask for something they give no field for, or run through a check without showing its result. The first step asks for the language of the models (plan A, 3 of the design review). The settings run through the same screens: two aspects have no _Change_, and a change looks like a new setup.

## Deliverables

1. **The steps and the frame**
   - What: The step is derived from the state for every state, a second operator's change is said, the main act of a page is the one the runtime preselects, not the last link.
   - Findings:
     - WR2-181 (minor): step bar: The bar fills "1 Language" on screens of other steps: the automatic run, the GitHub and SonarCloud screens of step 6, and the summary after all steps.
     - WR2-274 (minor): Finished steps of the machine setup are not ticked and cannot be opened: After step 1 the bar still shows a plain "1 Language", and so for every finished step up to the summary; none can …
     - WR2-273 (minor): A setup step answered elsewhere changes without a word: The step is answered in one tab; the other moves on to the next question.
     - WR2-176 (minor): start screen of the onboarding: The list of the seven steps stands alone.
     - WR2-177 (minor): start screen, sentence under the promise: "Enter at the prompt, or the web app, continues where you stopped." / "Enter am Prompt oder die Web-App setzt dort fort" stands in the browser, w…
     - WR2-350 (polish): later runs, place of "Back to the settings": On Language, Harnesses, Models and Providers the way back has a line and a row of its own below the act; on Roles, Credentials and Plans it st…
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
2. **Language and the first look**
   - What: The first step asks for the language of the models, by default that of plan-marshall; a second browser is shown it and not asked. What was found automatically says why.
   - Findings:
     - WR2-184 (minor): choice of the languages: "Why?" and the hint where the proposal comes from are missing.
     - WR2-182 (minor): result of the automatic run: The act that ends the run is "Continue"/"Weiter".
     - WR2-183 (minor): result of the automatic run, table head: Words break inside: "Wer / t", "Waru / m", "Valu / e".
     - WR2-349 (polish): dictation, local model: "not looked for yet"/"noch nicht gesucht" starts at the left edge, below and left of the text it belongs to.
     - WR2-346 (polish): start screen, list of steps: The list touches the left edge of its grey box; the other three sides have room.
     - WR2-196 (minor): choice of the models: The groups are called "Claude" and "Opencode", elsewhere "Claude Code" and "OpenCode".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
3. **Harnesses**
   - What: Look again, add one that is not listed with its form, the unsupported version and what is needed, the stages of the check, a way back.
   - Findings:
     - WR2-014 (major): choice of the harnesses, first and later run: The runtime serves the act to add a harness that is not listed, and the first run does not show it.
     - WR2-015 (major): harness list after all checks failed: OpenCode 0.9.2 reads "supported"/"unterstützt", but its box cannot be ticked and no reason is given.
     - WR2-016 (major): Add a harness that is not listed: The page has no field.
     - WR2-017 (major): verification of an unknown harness: A ring, the sentence "You can leave this page; …" and "Edit these settings", which leads to a page without fields.
     - WR2-185 (minor): harness rows, right side: Both rows carry the word "Default"/"Vorgabe".
     - WR2-188 (minor): harness check failed: "The harnesses could not be checked" though both were checked and failed.
     - WR2-189 (minor): no harness found: The text says "Install one of them, then check again", but the filled act is "Add a harness that is not listed".
     - WR2-192 (minor): Install the harness profile: A heading and two buttons.
     - WR2-193 (minor): unknown harness: "A harness the binary does not know": which binary is meant is not said.
     - WR2-190 (minor): confirmation of the harnesses: Only "Default: claude" and the button "Enrol them"/"Sie einschreiben".
     - WR2-186 (minor): command that repairs a harness: "opencode auth login" and "claude login" stand without Copy and without a word that they belong in another terminal.
     - WR2-201 (minor): greyed harness rows: The grey 12 px text that holds the reason has a contrast of 2.76:1.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
4. **Roles and proposals**
   - What: The steward's proposals can be read, accepted and rejected; departures are counted.
   - Findings:
     - WR2-195 (minor): listing of the models and the steward's advice: While models are listed the page says "Choose the models plans may use", and nothing can be chosen.
     - WR2-197 (minor): overview of the roles: "The default assignment is applied to all 4 roles." while one role is open and one departs from the default.
     - WR2-199 (minor): proposal of the steward: "The steward proposes 2 departures", then a ring as if work were still running, and one button "Submitted"/"Übermittelt".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
5. **Consents**
   - What: A real choice or a plain act, one block for each harness, every action listed, and a decline that is confirmed in words.
   - Findings:
     - WR2-180 (minor): consents that cannot be remembered: One lone round button, already chosen ("Yes", for dictation "Yes, and don't ask again"), with nothing to choose beside it.
     - WR2-194 (minor): consent for models and advice: The question also asks to have a model advise, and "No, without advice" stands beside the filled act.
     - WR2-198 (minor): consent to ask the steward: Neither harness nor model is named though both are served, and the question is asked twice.
     - WR2-202 (minor): consent for a dictation method: Where the audio goes is labelled "Runs"/"Führt aus".
     - WR2-209 (minor): later run of the harnesses, consent: Question, answers and act, but no line on what is looked for, where, what never happens and the tokens.
     - WR2-279 (minor): "Not now" gets no answer: The page looks the same as before the press, for the harnesses and for the models.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
6. **Providers and tokens**
   - What: A field for what is asked, the result for each provider, the variant can be chosen, retry is the main act after a failure.
   - Findings:
     - WR2-018 (major): SonarCloud needs a token: The page asks for a token and has no field.
     - WR2-203 (minor): choice of the credential store: Twice per store: "Protects a secret against: not reported for this store" and "Does not protect against: not reported…". **(cause unclear, settle first)**
     - WR2-204 (minor): choice of the providers: SonarCloud reads "available" only, though the runtime serves that its token is missing.
     - WR2-205 (minor): consents for one provider: The act reads "Check the providers" under "Check the GitHub CLI?" and under "Enter the SonarCloud token?". **(cause unclear, settle first)**
     - WR2-206 (minor): provider check failed: After a refused token the filled act is "Continue without"/"Ohne fortfahren"; "Enter the token again" is outlined and stands apart.
     - WR2-208 (minor): end of the provider check: "The provider check is done" and one act.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
7. **Waiting and the summary**
   - What: The running checks are listed, a recorded step shows its tick, no act is offered that cannot be done; the client writes the sentences.
   - Findings:
     - WR2-178 (minor): every state in which the machine works: A ring in an otherwise empty grey box and a general sentence.
     - WR2-187 (minor): scan, verification of a profile, proposal of the steward: While the machine works a filled act stands below: "Continue", "Edit these settings", "Submitted".
     - WR2-191 (minor): states that report something recorded: A finished sentence ("2 harnesses enrolled", "31 roles assigned", "Plan defaults recorded") stands beside a turning ring and "the work continues".
     - WR2-295 (polish): onboarding, "The steward is advising": A long wait on a model shows the plain spinning ring, not the clipboard whose lines are ticked.
     - WR2-179 (minor): sentence under the heading of nearly every step; values of the settings: Under "Wähle deine Sprachen" stands "Choose your languages"; also "Checking 2 harnesses", "Tokens are kept in the …
     - WR2-351 (polish): later runs, sentence under the heading: "How plans run runs again with the recorded values as the proposal" and the like: a sentence one reads twice.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
8. **Settings: each aspect can be seen and changed**
   - What: The web app sends `reconfigure:<aspect>` when _Change_ is chosen; today only the address changes. This is the precondition of 019, 020, 212 and 221. The step bar of a later run shows that run alone. The two buttons `navigation-ways-in.adoc` removes from the settings go, and the five other links lead where their words say.
   - Findings:
     - WR2-019 (major): later run of the credential store: "The credential store runs again with the recorded values as the proposal", then "Record this choice" and "Back to the settings".
     - WR2-207 (minor): a change from the settings, step bar and page head: Change on one aspect opens "Set up this machine for plan-marshall" with all seven steps and "Done".
     - WR2-212 (minor): Settings, Setup, Roles: The row has only Change.
     - WR2-220 (minor): Change in the settings, scenario running-work: Every Change ends at "This screen is not available in the web app.
     - WR2-221 (minor): later run of Models and of Providers with an empty proposal: The page promises "the recorded values as the proposal" and shows none.
     - WR2-020 (major): Settings, Credentials, store and providers: Credentials and Providers have no Change, while all five aspects on the Setup tab have one.
     - WR2-214 (minor): Settings, Credentials, token that expires soon: "token expires in 9 days" stands in the same grey text as "no expiry known".
     - WR2-218 (minor): dialog for a new token: Under the working field stands "On the network listener the token is entered in a terminal of the machine: pm-operator credentials rotate github".
     - WR2-046 (minor): Settings, Access, the line of the network listener: "Network listener: on.", then "Network access" as bare text, then "Turn the network listener off".
     - WR2-211 (minor): Settings, Setup, documents: "Move is not offered on the network: it deletes your files." stands on a browser of the machine itself, where Move can be chosen.
     - WR2-272 (minor): A role takes any text as its model: The models were chosen one step before, yet "Model" is an empty text field.
     - WR2-372 (polish): /settings, Setup, "Workflow units of this machine": The list also holds "epic", which has no copy on this machine; the designer calls it "compiled only", "read only".
     - WR2-210 (minor): Settings, Setup, last aspect: The row is called "Defaults", in German too.
     - WR2-213 (minor): Settings, values of the aspects: Every value begins with "From the runtime:"/"Von der Runtime:".
     - WR2-219 (minor): dialog for a new token, words: The kind stands twice ("Fine-grained", "now Fine-grained").
     - WR2-021 (major): Settings, Setup, when the settings cannot be loaded: The server answers with a failure and the page says "No aspect is recorded yet." / "Noch kein Aspekt aufgezeichnet.".
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).
9. **Settings: devices, retention, consents, unsaved changes**
   - What: All five kinds of retention, an error at its field, labelled rows for devices on the phone, a consent whose withdrawal can be taken back, and one guard for unsaved changes that sees the app's own navigation.
   - Findings:
     - WR2-002 (major): Settings, Access, paired devices: On the phone the list shows only the name and the acts.
     - WR2-045 (minor): Settings, Access, a device being renamed: While the name is edited, "Rename" and "⋯" of the same row stay beside "Save" and "Cancel".
     - WR2-285 (polish): Settings, Access, column "Action": "⋯" falls under "Rename", so every row is twice as high.
     - WR2-047 (minor): Settings, Access, revoke all other devices: The title says "Revoke 3 devices other than this one (Mock Browser)?", the text "It is signed out at once; its open pages close", the buttons "…
     - WR2-055 (minor): Settings, Retention, a number out of range: With "-5" in "Keep finished work for" the message "At least 7 days, or never." stands at the top of the page, above the heading.
     - WR2-216 (minor): Settings, Retention: "Keep finished work for 30 days" and the reminder.
     - WR2-217 (minor): Settings, Consents, Withdraw: One click withdraws at once.
     - WR2-022 (major): Settings, Retention, leaving with a change that is not saved: "Keep finished work for" was changed to 45 and not saved.
     - WR2-033 (major): What was typed is lost without a question: The description of new work is gone after another view and Back, and after a reload.
     - WR2-290 (polish): Settings, Access, the line after the act; the same on Retention ("Saved"): The done line stands in violet, like a link.
     - WR2-353 (polish): Settings, Setup, "Design a unit": The outlined button runs over the whole page and ends 16 px before the lines above it.
     - WR2-354 (polish): Settings, Retention, line beside the acts: "Noch nichts geändert." is squeezed onto three lines beside the two wide buttons, in English onto two.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each finding above has a test that fails before its repair and passes after it, or one line in the landing that says why none can or that the finding is not true; the documents of the design say what the client shows (evidence order: `test-first`).

10. **What the code audit found in these files**
   - What: findings of `/ui-audit web code full` (2026-12-27, read at `fbf90c2ef`), given to this plan because it changes these files anyway. Each one in full, with lines, reason and expected behaviour: `.plan/orchestrator/ui-improvements-3/reviews/2026-12-27-web-code/findings.md`. Blockers and majors passed a second look; minor and polish were read once.
   - Findings:
     - WC-022 (major): The network listener modal says "closed" when the state was not read
     - WC-026 (major): A failed read of the machine settings is shown as "No aspect is recorded yet", with no retry
     - WC-027 (major): Withdrawing a remembered consent runs on one click, without the agreed "Keep it / Withdraw" step
     - WC-033 (major): A done step's button is named "Show step 2" while it shows "Harnesses"
     - WC-036 (major): `harness.choose` offers `add` and the screen does not draw it: the design's *Advanced* is missing
     - WC-037 (major): `harness.add` is drawn read-only: no field of the designed form exists
     - WC-145 (minor): `CredentialEntry` removes the focus ring from the field it focuses, announces no success, and colours its notice with the brand
     - WC-146 (minor): A filled danger button stands in a plain Dialog
     - WC-147 (minor): The error after a failed turn-off is the label of the act
     - WC-156 (minor): Revoking this browser writes its own revocation record, without the moment, so the page can show the unknown-reason line
     - WC-157 (minor): Results of acts in the settings are inserted as plain paragraphs, not as status messages
     - WC-158 (minor): The page's error and notice line outlives a change of tab
     - WC-159 (minor): Renaming a device has no Enter, no Escape, takes no focus and gives none back
     - WC-160 (minor): Five lists of the settings are not keyed
     - WC-161 (minor): The section act of the devices keeps the language it was first drawn in
     - WC-162 (minor): Save, withdraw and "turn the listener off" can be sent twice
     - WC-163 (minor): On the phone the devices table hides two columns instead of becoming rows of labelled pairs
     - WC-172 (minor): "Default" on an unticked harness is a button that does nothing, and the line that names the new default is missing
     - WC-173 (minor): Add and Record are disabled without their reason
     - WC-174 (minor): The step bar has seven steps; the design has eight, with ② Ecosystems
     - WC-175 (minor): Touch targets of the step bar below 2.75rem on the phone
     - WC-180 (minor): The speech form names an empty required field only after the click, and checks while typing after it
     - WC-181 (minor): A primary act falls back to "the last link", whatever that link is
     - WC-182 (minor): Focus after *Change* is found through a selector built from the role's id and a test id
     - WC-183 (minor): The two disclosures of a role row carry no or the wrong state
     - WC-184 (minor): State is reconciled inside an effect that writes what it reads
     - WC-185 (minor): Lists without a key, and one keyed by index
     - WC-186 (minor): The form module, the guard and one handler have no caller outside the dev fixtures
     - WC-187 (minor): `controlForKey` searches the whole document for the first element with the key
     - WC-188 (minor): Enter-to-submit is rebuilt beside the form's own implicit submission
     - WC-189 (minor): The confirm screen prints the default harness as its wire id
     - WC-190 (minor): An English word and a raw catalogue key can reach the screen
     - WC-191 (minor): Weights outside the scale and raw values beside the tokens
     - WC-192 (minor): The `beforeunload` listener is attached in an effect
     - WC-274 (polish): A global, unscoped rule for the rename field inside a view
     - WC-277 (polish): Onboarding reaches into the DOM by selector, and takes `100vh` inside the frame
     - WC-278 (polish): The list role is restored in one list of the area only
     - WC-279 (polish): Dead rule, an old property value, a stale comment, an unused id
   - Left by PLAN-UI3-6, `.plan/orchestrator/ui-improvements-3/landings/PLAN-UI3-6.md`:
     - `ProvidersFailedScreen`: without a key for the token an empty part stays between the list and the foot, so two lines follow each other (rest of WR2-347).
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css
   - Persona: plan-marshall:persona-implementer
   - Done when: each blocker, major and minor finding with a visible or reachable effect has a test that fails before its repair and passes after it; one of pure form is repaired where the plan changes the file; each one not repaired stands in the landing with its reason (evidence order: `test-first`).

### Settle first

- The design has eight steps, the app and the mock have seven. The design counts; `StepBar`, `runtime.ts` and the mock follow, before anything else here.
- `sonar.consent` stands in no design (WR2-205): the state goes from the mock.
- What each credential store protects against (WR2-203) waits for its design; the generic line stays.
- For WR2-279, look at the running app first.
- **A table on the phone is a scroll area** (`components.adoc:489`); the line `README.adoc:273` goes, and the devices table hides no column (WC-163).
- **Forms that hold typed text** guard their leaving with `createForm` and `UnsavedChangesGuard` (`components-fields.adoc:115`); both exist and no real form uses them.
- **Since PLAN-UI3-5** a browser is asked once for theme and language, before the setup (`lib/firstCall.ts`, `FirstCallView.svelte`); `OnboardingView` lost its phone header with both choices, and the language step no longer adopts a language. `/onboarding?step=N` is written and read in `routes.ts` and taken once by `OnboardingView.svelte:49-54`; a step that is no whole number opens none. `AppRouter` shows the pairing page for an ended pairing.

## Standing Constraints

- **Runner:** `/land-spec`; `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, reviews, merge and landing.
- **At most 90 changed files** in a pull request; the estimate is 80, and about 90 with deliverable 10: then deliverable 10 is a pull request of its own. Count at the setup and again before the pull request; above 90, split by deliverable so that each part builds alone.
- **The located lines are leads.** They were read at `a279b859f`, before other plans of this epic landed: read each place again, and look at the screen in both languages before repairing what was only read. A finding that is already repaired is named in the landing with the line that proves it.
- **A decision wins over a finding's proposal:** _The collected questions, answered_ and _From the landing of PLAN-43_ in `epic.md`. What the design does not say is a question to the operator, not a choice of the run.
- **The client writes the words,** the runtime serves a key with its values. Where only the mock was changed because a real runtime does not serve it yet, the landing lists the member as an ask to core or the daemon; nothing is filed there without the operator's word.
- **Texts belong to both clients:** a changed key is searched in `pm-web-app` and `pm-operator`, and the tests of both follow. German acts in the du form; words for leaving stay.
- **Ports:** mock web `21100`, app `21101`. Never stop or reuse a process this worktree did not start.
- **No new dependency or plugin.** Java 25, no generic exception caught or thrown, JUnit 5 only, input from `Generators`; no timer wait in a test; `svelte/store` stays the state model; no shim and no second spelling.
- **The theme audit runs on `main` only,** so no check of a pull request sees it break (#1017 did, #1019 repaired it). Run `npm run test:theme` in `pm-web-e2e` before each pull request that changes a view's layout, its first screen or its colours, and correct its steps in the same pull request.
- **Zero open Sonar findings** on the new code; `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). A dismissal only on the operator's selection.
- **Web skills (the operator, 2026-11-29):** load `svelte-core-bestpractices` before the first change to a Svelte file and `modern-web-guidance` before the first change to HTML, CSS or client code (only `search` and `retrieve`, with `DISABLE_TELEMETRY=1`). Where they disagree with this repository, the repository wins.
- **Parts copied by `cui-workflow`** (rule 7 of the epic) that change here are named in the landing, each with its finding or decision.
- The main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time.

## Claim Labels

- OBSERVED: each finding was seen on a screen by the review of 2026-12-26 — read in `findings.md` of the review
- HYPOTHESIS: the cause and the files of each finding — read by sub-agents at `a279b859f`, not run; confirm at the lines in `located/` (verify-at-outline)
- HYPOTHESIS: the pull request stays at about 80 files — confirm by counting at the setup (verify-at-outline)

## Expected Surface

The unit test beside each named part belongs to it. New files are named in the deliverables.

- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/OnboardingView.scenarios.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/StepBar.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/StepBar.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/MascotFigure.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/MascotFigure.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/HarnessChooseScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/HarnessAddScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/HarnessNoneScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/HarnessConfirmScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/HarnessBlockedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ProbeFailedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ConsentScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ConsentScreen.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/WorkingScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/AutoResultScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/LanguageScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ModeScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/StatusScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ProvidersFailedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ModelsScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/StoreScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/MissingScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/CompletedScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ProvidersScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/SettingsView.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/forms/UnsavedChangesGuard.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/forms/UnsavedChangesGuard.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanListenerModal.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.ts`
- HYPOTHESIS: `pm-web-app/src/lib/navigation/history.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.ts`
- HYPOTHESIS: `pm-web-app/src/lib/api/client.test.ts`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json`
- HYPOTHESIS: `pm-web-e2e/tests/devices.spec.js`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/SpeechScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/SpeechScreen.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/ScreenActs.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/SpeechLine.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/RolesReview.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/screens.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/screens.css`
- HYPOTHESIS: `pm-web-app/src/lib/components/HarnessChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/HarnessChoice.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/LanguageChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ConsentBox.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/AspectChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/AspectChoice.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/ModelsChoice.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/ModelsChoice.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/components/CredentialEntry.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/components/CredentialEntry.test.ts`
- HYPOTHESIS: `pm-web-app/src/lib/templates/WizardFooter.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.ts`
- HYPOTHESIS: `pm-web-app/src/lib/stores/runtime.test.ts`
- HYPOTHESIS: `pm-web-app/src/styles/choice-screen.css`
- HYPOTHESIS: `pm-mock-runtime/src/main/resources/scenarios/onboarding.json`
- HYPOTHESIS: `pm-mock-runtime/src/main/java/de/planmarshall/mock/runtime/MockRuntimeEngine.java`
- HYPOTHESIS: `pm-mock-runtime/src/test/java/de/planmarshall/mock/OnboardingScenarioTest.java`
- HYPOTHESIS: `pm-api/src/test/java/de/planmarshall/api/message/OnboardingCatalogueTest.java`
- HYPOTHESIS: `pm-web-e2e/tests/onboarding.spec.js`
- HYPOTHESIS: `pm-web-e2e/tests/speech-role.spec.js`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/onboarding.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/common.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/settings.de.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/devices.en.properties`
- HYPOTHESIS: `pm-api/src/main/resources/messages/devices.de.properties`
- HYPOTHESIS: `doc/design/web-app/machine-settings.adoc`
- HYPOTHESIS: `doc/design/web-app/onboarding.adoc`
- HYPOTHESIS: `doc/design/web-app/onboarding-steps-4-7.adoc`
- HYPOTHESIS: `doc/design/web-app/onboarding-texts.adoc`
- HYPOTHESIS: `doc/design/shared/consents.adoc`
- HYPOTHESIS: `pm-web-app/src/lib/forms/index.ts`
- HYPOTHESIS: `pm-web-app/src/lib/views/AppRouter.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/PairingView.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/DefaultsScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/SummaryScreen.svelte`
- HYPOTHESIS: `pm-web-app/src/lib/views/onboarding/TokensScreen.svelte`

## Dependencies and Sequencing

- Depends on: PLAN-UI3-5
- PLAN-UI3-5 changes the frame of the setup and the language of a browser first.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-3/plans/PLAN-UI3-10-machine-setup-and-settings.md
```

## Write-Boundary

The plan implementing this spec edits repository source and ITS OWN plan directory only. It never creates, edits, or deletes any file under `.plan/orchestrator/`, with the one exception of its own `inbox/{sender}-{seq}` message through the inbox verb; the exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

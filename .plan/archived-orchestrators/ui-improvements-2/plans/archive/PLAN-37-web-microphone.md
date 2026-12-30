# PLAN-37: The microphone of the web app

epic: ui-improvements-2
workstream: WS-07

> Staged plan spec, one shippable unit. Staged 2026-12-24 on the operator's word ("take the voice input"). Second of the two plans that build the work package `doc/plans/web-voice-input.adoc` (Milestone 11): its tasks 3 to 5. PLAN-36 brings the contract, the mock and the roles step this plan records for.
>
> What is NOT here, and why: the end of a local recording at the model's measured speed (`web.voice.recording_limit`, "0:12 of 0:48"), which is the package `voice-local-limit`; until then every recording ends at two minutes. A project's screen for narrowing the methods is not designed yet, and no answer of the runtime names a narrowing (asked with `requests/REQ-8-review-routes-and-speech-narrowing.md`); a field whose project does not allow the method shows the refusal `transcription_not_allowed` and keeps the recording.
>
> Corrected 2026-12-25 after PLAN-36 landed (#953, `6926ab3c`), read at `fce67e32`; Deliverable 6 added the same day (decided by the operator 2026-12-15, it waited for PLAN-36).

## Objective

The operator presses a microphone in a field of the web app, speaks, presses _Stop and insert_, and the text stands at the cursor, never sent by itself. It works with the method this browser uses among those the machine allows, in the language the operator dictates in. A dead microphone, a recording without speech and a failed provider each say what happened, and no recording outlives its text.

## Deliverables

1. **The recorder**
   - What: A module without any user interface that opens the microphone on `start`, delivers level and elapsed time, and on `stop` answers a WAV of 16 kHz, one channel, 16 bit, whatever the device delivers (44.1 or 48 kHz, more than one channel); on `cancel` it answers nothing. It ends by itself at 120 seconds. Every way out (stop, cancel, an error, the field leaving the page) closes the track, so the browser's sign of an open microphone goes. The samples come from an audio worklet whose file the app serves itself; a `blob:` or `data:` address is refused by the policy of the web listeners (`script-src 'self'`), and the end-to-end servers do not send that policy, so a test holds it as `csp.test.ts` holds the other rules. Resampling filters before it drops samples, so a tone above 8 kHz does not come back as a lower one.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing, pm-dev-frontend:javascript-security
   - Persona: plan-marshall:persona-implementer
   - Done when: tests with a fake source at 44.1 and 48 kHz and with two channels find the fed tone in the WAV at its frequency and level, its header right and its length within one buffer; a tone of 10 kHz is gone; a test per way out shows the track closed; a recording ends at 120 seconds with a fake clock (evidence order: `test-first`).
2. **The microphone in the composer and in every prose field**
   - What: One control, after `doc/design/web-app/chat.adoc#microphone`: the button `web.voice.start`; while it records, the level, the time, _Stop and insert_ and _Cancel_ (`Escape` too); then _Turning it into text…_; then the text at the cursor, or in place of a selection, as ordinary text that can be undone and is never sent. A failure keeps the recording in memory with its reason, _Try again_ and _Discard the recording_. A refused permission says how to allow it. Only one field records at a time. The control stands in `Compose` through its `tools` snippet (the chat, the findings review, the decomposition review, the epic decomposition) and in `TextArea` where the caller names the field as prose: the waiver's reason, own words and the note of a decision, the reason of a release, the description at the start. It does NOT stand in the designer's paste field, its editor and the two bare description cells of its table; the design's sentence "every prose text area" says so after this plan. It is shown only where a method is allowed for the machine, available (`available`, which `methodsInUse` of `views/onboarding/speech.ts` does not check), and chosen for this browser; each field names its project in the request. The role stands in the store as `runtimeStore.machineSpeech`, but `loadMachineSpeech` (`stores/runtime.ts:2442`) runs after a read of the machine's settings only, so a page that never reads them does not have it: it is read once for every page that has such a field, and again when a consent or a method changes on another device. The three fields of `DecisionView` and the reason of a release pass their value one way and take changes from the field's `input` event, so inserted text raises that event.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: component tests cover start, stop, cancel by button and by `Escape`, a refused permission, a failure with a second try and a discard, and the text at a cursor in the middle of text and over a selection; `Escape` while recording cancels the recording and does not close the panel around the field; a test shows that a text arriving does not send; a test per field named above finds the button, and one per excluded field finds none; the level and the time are not read out by a screen reader at every change; axe finds nothing in any of the states (evidence order: `test-first`).
3. **The method and the language of this browser**
   - What: _This browser_ (`BrowserSettingsView`) gets _Dictation in this browser_ (`web.voice.browser_choice`), the allowed and available methods and _Off_, and _Language you dictate in_ (`web.voice.language`), _Detected_ or one language by its own name, the interface languages first; both are kept in this browser's storage like the theme. The local and the provider method send the recording with the chosen language, and without one where it is detected. `client.ts` has no call for it: `request()` sends JSON and gives up after 15 seconds (`:3299`), while the engine works on a transcription for up to 60, so the call sends the bytes as `audio/wav` (`TranscriptionRequest.MEDIA_TYPE`) and has a limit of its own above 60 seconds. The `reason` of a `502` is a key of the catalogue and is resolved before it is shown. The browser's own recognition is offered only where the machine allows it and the browser has it; it gets the chosen language, else the app's, and the line below says so. With a local model that knows English only, every other choice, _Detected_ too, starts no recording and says to choose English, in the settings and at the button. A method that is withdrawn is off at once in every open field, and the choice does not jump to another method by itself.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: tests read the sent request with a chosen language and without one; the browser's recognition is given the chosen and the app's language; an English-only model starts for English and for nothing else; a method withdrawn while the page is open takes the button away; a browser without its own recognition does not offer it (evidence order: `test-first`).
4. **What a dead microphone, silence and a failed provider do**
   - What: After `03-web-app.adoc#web-voice-no-audio`: two seconds without a sample show `web.voice.no_audio`, samples that come again clear it, ten more seconds end the recording as _Stop_ would, and an empty one is dropped with the same message. The rule counts samples and never looks at their level. An empty text inserts nothing and says `web.voice.nothing_heard` until the next key or press. After a failed provider, _Try again on this machine_ (`web.voice.retry_local`) stands beside the other two acts where the local method is allowed, available for the field and knows the language; never by itself, and never a provider after the local model.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
   - Persona: plan-marshall:persona-implementer
   - Done when: the four tests of `PM-WATCH-CLI-34` stand with a fake source and a fake clock, with its matched control (two minutes of samples of level zero show no message and end at the limit); a late sample of an ended recording changes nothing; a failed provider offers the local model only in the cases above, and a failed local model never offers the provider (evidence order: `test-first`).
5. **The proof against the mock, and the package is closed**
   - What: An end-to-end test uses the browser's fake microphone, allows the local method, dictates into the chat and into a decision's own words, and finds the scripted text in the field and nothing sent; a second one covers a failed provider and the way to the local model. The texts of `doc/design/web-app/chat.adoc#texts` are in the catalogue, except `web.voice.recording_limit`: the eight marked _Texts to add_, whose table then says so, and the seven of the first table that are missing too (`web.voice.start`, `.recording`, `.stop`, `.transcribing`, `.failed`, `.discard`, `.denied`). `common.transcribe.method_short` has no word for `off`. The mock's speech role exists in the scenarios `onboarding` and `fully-onboarded`, both with no method allowed, and a change of the scenario forgets it: the test walks the roles step first, or a scenario starts with a method allowed. `POST /mock/inject` with `transcription` `text`, `empty` or `failed` scripts one answer. The mock checks neither the 120 seconds nor the media type, so this plan's own tests do. `doc/Traceability.adoc`, the specification's state and `PM-WATCH-CLI-34` name the tests. The package file `doc/plans/web-voice-input.adoc` is handled as `project-setup.adoc` (_Planning the Work_) says for a completed package, and `voice-local-limit` no longer waits for it in the index.
   - Skills: pm-dev-frontend:javascript, pm-documents:ref-asciidoc, pm-requirements:traceability
   - Persona: plan-marshall:persona-implementer
   - Done when: `pm-web-e2e/tests/voice.spec.js` passes in the suite without a timer wait; the catalogue tests hold each key in `en` and `de`; no document links to a removed package file (evidence order: `test-first`).
6. **The machine onboarding stands on the wizard template**
   - What: Not part of the microphone; it is here because this plan has room (the operator, 2026-12-15, `UX-P-03`). `OnboardingView.svelte` moves onto `templates/WizardPage.svelte`, as `StartView` already has: the step bar, the card and the footer come from the template, the screens of `views/onboarding/` fill them and keep their acts, their focus and their texts. Running work (`OverviewView`) stays without a template by design; `doc/claude_review/ux/proposals.adoc#UX-P-03` names that one exception with its reason, and its status says what is true then. Nothing of what a screen shows or sends changes.
   - Skills: pm-dev-frontend:javascript, pm-dev-frontend:css, pm-dev-frontend:jest-testing, pm-documents:ref-asciidoc
   - Persona: plan-marshall:persona-implementer
   - Done when: a component test finds the onboarding's screens inside the template, and fails at fce67e32; the tests of the onboarding and `onboarding.spec.js` pass with their assertions unchanged; the page has no horizontal scroll at 390 px; axe finds nothing new (evidence order: `test-first`).

## Standing Constraints

- **Runner (the operator, 2026-12-22): `/land-spec` on Fable.** `.claude/skills/land-spec/SKILL.md` governs setup, builds, gates, merge and landing; this spec adds only what is particular to it. "The landing report" is that run's landing file.
- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module, load the skill `svelte-core-bestpractices` and apply it beside `pm-dev-frontend`. It is a global skill without a bundle, deliberately NOT on the `Skills:` lines. A harness that cannot load it is a blocker reported to the operator. Where it and this repository disagree, the repository wins (`svelte/store` stays).
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`pm-web-app/doc/developer/modern-web-guidance.adoc`); use only its `search` and `retrieve`, with `DISABLE_TELEMETRY=1`. Never let a guide add a dependency. Name the guides applied in the landing report.
- **A recording is never kept.** Memory only, until the text is there or the operator discards it: no storage of the browser, no log, no test artefact with a person's voice; test recordings are generated tones. It goes to the app's own origin and to no other address. The security headers are the daemon's and stay unchanged.
- **The microphone opens on the operator's press and on nothing else**: not on opening a page, not to fill a list of devices, not to keep a stream warm.
- The text a method returns is the operator's own text: inserted as text, never as markup.
- No contract is invented: what PLAN-36 did not bring is reported, not added on this side only. The daemon serves no transcription yet, so nothing here is proven against it, and the report says so. The engine refuses its local method today (`local_transcription_unavailable`), so the way to the local model is proven against the mock only.
- Order: 1, then 2, then 3 and 4, then 5; Deliverable 6 is independent.
- Build goals, run as the land-spec skill says (_Builds_, never `./mvnw`): the module builds, `verify -Pe2e -pl pm-web-e2e -am -Dpm.mock.webPort=20370 -Dpm.web.port=20371`, `verify -Ppre-commit` and then `verify` at the head. Ports: mock web `20370`, app `20371` (`AGENTS.md`: `20000 + 10 × NN`). A server on the default ports is no reason to pause; a taken assigned port is.
- **No new dependency or plugin**, no audio library among them. No timer wait in a test; fake clocks and awaited events. Contract values and texts stay literal in the tests. Pre-1.0: no shim.
- ZERO Sonar findings on the new code of the pull request; state `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`). No `NOSONAR`; a dismissal only on the operator's selection.
- Reviews and merge follow the land-spec skill. Above 100 files or 20 000 lines, split it (_Setup_ 1).
- Write-set discipline: the main checkouts are never edited; work only in the session's own worktree and branch. Other plans run at the same time: never stop or reuse a process this worktree did not start.

## Claim Labels

- OBSERVED: the app has the hint `web.voice.os_hint` under the chat's composer (`Chat.svelte:774`) and no other part of voice input: no recorder, no worklet, no `web.voice.*` key besides — read at `e1dd326d`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: web.voice.os_hint is the only web.voice key; Chat.svelte:774
- OBSERVED: `Compose` has a `tools` snippet meant for a microphone (`Compose.svelte:60`, `:221`) and four callers in the product; `TextArea` has none (`TextArea.svelte:134`) — read at `e1dd326d`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: Compose.svelte:60 and its tools snippet, unchanged; TextArea.svelte unchanged
- OBSERVED: the web listeners' policy is `script-src 'self'` and `Permissions-Policy: microphone=(self)` (`plan-marshall-documentation`, `03-web-server.adoc#web-security-headers`); the build inlines no asset (`vite.config.ts:124`) and `csp.test.ts` holds that — read at `e1dd326d`
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: 03-web-server.adoc:66 and :70 at d4b5bc9; vite.config.ts and csp.test.ts unchanged
- OBSERVED: a recording is at most 120 seconds and 8 MB (`pm-mcp-core`, `02-runtime-leases-operator-web.adoc#transcription-bounds`) — read at `origin/main` of 2026-12-24
  - verdict: corroborated | checked_at: ca14f249667fbfcc9858949f3d3f95fd961cb273 | by: ui-improvements-2/cleanup | rescoped: n/a | evidence: transcription bounds: 120 s, 8 MB, 60 s for the answer, at core c3b01d7a0
- HYPOTHESIS: the worklet's file is served under the policy without a trusted-types rule of its own — not tried; Deliverable 1 settles it in a real browser under that header before the control is built
- HYPOTHESIS: Chromium's fake microphone reaches the recorder in the end-to-end suite, also at the phone width — not tried

## Expected Surface

- OBSERVED: `pm-web-app/src/lib/voice/` (new: the recorder, its worklet, the methods, the choice, their tests)
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.svelte` (new)
- OBSERVED: `pm-web-app/src/lib/components/VoiceInput.test.ts` (new)
- OBSERVED: `pm-web-app/src/lib/components/Compose.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Compose.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/TextArea.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Chat.svelte`
- OBSERVED: `pm-web-app/src/lib/components/Chat.test.ts`
- OBSERVED: `pm-web-app/src/lib/components/FindingsReviewModal.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecompositionReviewView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/StartView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/BrowserSettingsView.svelte`
- OBSERVED: `pm-web-app/src/lib/views/BrowserSettingsView.test.ts`
- OBSERVED: `pm-web-app/src/lib/shell/preferences.ts`
- OBSERVED: `pm-web-app/src/lib/api/client.ts`
- OBSERVED: `pm-web-app/src/lib/stores/runtime.ts` (the role read on every page that has such a field)
- OBSERVED: `pm-web-app/src/lib/views/onboarding/speech.ts`
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.svelte` (Deliverable 6)
- OBSERVED: `pm-web-app/src/lib/views/OnboardingView.test.ts` (Deliverable 6)
- OBSERVED: `pm-mock-runtime/src/main/resources/scenarios/fully-onboarded.json` (only if the test needs a method allowed from the start)
- OBSERVED: `doc/claude_review/ux/proposals.adoc` (Deliverable 6)
- OBSERVED: `pm-web-app/src/lib/csp.test.ts`
- OBSERVED: `pm-web-app/src/routes/dev/components/+page.svelte`
- OBSERVED: `pm-api/src/main/resources/messages/common.en.properties`
- OBSERVED: `pm-api/src/main/resources/messages/common.de.properties`
- OBSERVED: `pm-web-e2e/tests/voice.spec.js` (new)
- OBSERVED: `doc/design/web-app/chat.adoc`
- OBSERVED: `doc/implementation-watch/cli-and-security.adoc`
- OBSERVED: `doc/Traceability.adoc`
- OBSERVED: `doc/plans/README.adoc`
- OBSERVED: `doc/plans/web-voice-input.adoc`
- OBSERVED: `doc/plans/voice-local-limit.adoc`

## Dependencies and Sequencing

- Depends on: PLAN-36
- PLAN-39 changes `client.ts`, `StartView.svelte`, `DecisionView.svelte` and `FindingsReviewModal.svelte` in other places, and the route a decision is answered at; whichever merges second re-reads the other's merge.
- PLAN-3 (parked) changes the chat components and four of these views; if it is taken up again, the two are compared before either starts.

## Hand-Off Command

```text
/land-spec .plan/orchestrator/ui-improvements-2/plans/PLAN-37-web-microphone.md effort=high
```

## Write-Boundary

The plan implementing this spec touches only its own repository source and tests; it writes nothing in `pm-mcp-core`, `plan-marshall-mcp` or `plan-marshall-documentation`. It creates and edits NO file under this repository's `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message, and reports its outcome through its pull request and that message. The inbox exception's qualifiers and the sole sanctioned write mechanism are stated in `persona-plan-orchestrator/standards/orchestration-model.md` § Ledger Write-Boundary.

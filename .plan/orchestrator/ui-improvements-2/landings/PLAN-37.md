# Landing Analysis: PLAN-37 — The microphone of the web app

epic: ui-improvements-2
workstream: WS-07
pr: #965 (merge commit `c6e7e5933`, 100 files, +4878 −467), merged through the merge queue 2026-12-25

> Landing record for one shipped plan, analysed 2026-12-25 (the operator: "analyze, land and emit"), from the pull request, git, CI, SonarCloud, the inbox message `rb-37-web-microphone-001` (kind `landing`) and two read-only three-layer leaves with disjoint halves of the diff. Points marked CHECKED were re-read by the orchestrator; everything else is leaf-only or lane-reported.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — the recorder | shipped-as-specified | `voice/recorder.ts`, `samples.ts`, `microphone.ts`: every way out closes the track, nothing is stored or logged (leaf) |
| D2 — the microphone in the composer and the prose fields | shipped-as-specified; `Escape` has one gap (L3-1) | `VoiceInput.svelte`, a test per field (leaf) |
| D3 — the method and the language of this browser | shipped-as-specified; a project's narrowing is not read (known, PLAN-39 7(b)) | `voice/methods.ts` (CHECKED), `client.ts` `transcribe` with 75 s of its own (leaf) |
| D4 — dead microphone, silence, failed provider | shipped-as-specified | the four tests of `PM-WATCH-CLI-34` with their matched control (leaf) |
| D5 — the proof and the closed package | shipped; one half of "nothing sent" is not proven (L2-1) | `voice.spec.js`, 17 texts equal in `en` and `de` (leaf) |
| D6 — the onboarding on the wizard template | shipped-as-specified | `OnboardingView.template.test.ts`; the existing assertions are untouched (leaf) |

## Three-Layer Analysis

- **Dispatch:** two read-only leaves on disjoint halves (Deliverables 1 to 4; 5 and 6 with the documents) — reason: 100 files, a microphone, and a new way a recording leaves the browser.
- **Verdict:** no blocker, no major. Layer 1 one false premise, known before the merge; layer 2 one test that cannot fail for its claim and four false sentences; layer 3 two minors.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (info) | "no answer of the runtime names a narrowing" | checked | refutes | corrected during the run by the message `ui-improvements-2-001`; PLAN-39 7(b) |
| L1-2 (minor) | D5 asks to name the tests in `PM-WATCH-CLI-34`, the lifecycle of the watch deletes a guarded item | checked | refutes | leaf; the lane followed the spec and said so. PLAN-40 D7 |

**Layer 1 verdict:** findings — 2

### Layer 2 — Implemented

| Finding | File:line | Effect |
|---------|-----------|--------|
| L2-1 "Nothing sent" is not proven for a decision's own words (CHECKED) | `voice.spec.js:199,213` | the collected requests are asserted before the decision part; the last line passes before an answer could arrive |
| L2-2 A wait that cannot fail (CHECKED) | `VoiceInput.test.ts:301` | it looks for `Turning into text`, the app says `Turning it into text…` |
| L2-3 The level meter and _No sound arrives_ are stated for every method (CHECKED) | `chat.adoc:222,223`, `components-chat.adoc:93` | the browser's recognition has neither (`dictation.ts:183`) |
| L2-4 "Tests beside each file of `voice/`" (CHECKED) | `components-chat.adoc:100` | five files have none beside them |
| L2-5 "The views of the table below sit on them" (CHECKED) | `proposals.adoc:147` | the findings review is a dialog without a template |
| L2-6 The retry on the local model is offered without its limit (CHECKED) | `VoiceInput.svelte:76-80` against `03-web-app.adoc#web-voice-local-retry` | a recording longer than the local model manages in time is offered to it; `voice-local-limit` does not name the retry |
| L2-7 The narrowing gap is named in `chat.adoc:221` only (CHECKED) | `03-web-app.adoc#web-voice`, `Traceability.adoc` (`PM-WF-24`) | the specification reads as built; true again with PLAN-39 7(b) |

Two repairs outside the deliverables, both disclosed and tested: the pairing code redeemed twice (`stores/runtime.ts`), a wait that ended while a refusal's body arrived (`client.ts`). One claim of the lane is too wide: a dictation into a waiver's reason survives a revision of the decision, as typed text does.

**Layer 2 verdict:** findings — 7

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 `Escape` goes to the recording and not to the dialog on top (CHECKED in the code) | `VoiceInput.svelte:168` | record in the composer, open the command palette, press `Escape` | the recording is dropped, the palette stays open | minor |
| L3-2 The reason says "nothing of the recording was kept" while the field keeps it (CHECKED) | `error.en.properties:202`, `error.de.properties:203` | a failed provider or local model | the sentence stands beside _Try again_ | minor, visible |

**Layer 3 not shown by reading:** the browser suite, the real sign of an open microphone, the worklet outside Chromium, the browser's recognition when a second field starts.

**Layer 3 verdict:** findings — 2

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | `{@html}`, timer waits, `svelte/store`, dependencies, `NOSONAR` | conforms | both leaves |
| ImplementationWatch lifecycle | a guarded item is deleted | deviates | as the spec asked (L1-2) |

## Minors kept here (no deliverable)

The recorder's fake feeds two equal channels, so a test would not notice that only one is read; an abort of a request and a withdrawal while transcribing have no test at the dictation's level; `/dev/components` leaves the method `local` in the browser's storage when it is reloaded; the page holds the role it read last while its stream is away, so a method withdrawn elsewhere is noticed by the runtime's refusal; no recording is made at 390 px in the suite (the lane says so from a separate try); Back moved to the start of the onboarding's footer with the template; the suite's 5-second limits fail on a cold development server under load.

## Metrics and Anomalies

- Tokens: `unknown` (`landing-check`: `complete: false`, `missing_keys: total_tokens`; a recurrence of F OD 1). Model `claude-opus-5-6`.
- The mailbox message is quoted in the landing and was never marked as consumed.

## Routing and Merge Behavior

- Review: CodeRabbit reviewed `9d0461125` and `73eb8a13f`; the last commit, the fixes of the second review, was seen by no reviewer. 14 threads, 0 open (CHECKED). Ten body findings lane-reported; `review-gate` counts 0 of them (the known fault).
- CI: every workflow of `c6e7e5933` is green (CHECKED). Sonar: 0 open new issues (CHECKED).
- One pull request of exactly 100 files.

## Follow-Ups

- L1-2, L2-1 to L2-6, L3-1, L3-2: PLAN-40 Deliverable 7. L1-1, L2-7: PLAN-39 Deliverable 7(b), sharpened.
- The lane's three dead links to `doc/plans/web-voice-input.adoc` in `plan-marshall-documentation` are already corrected at its `origin/main` (they lead to the index of the packages; read 2026-12-25). The first reading here was of an outdated checkout. `doc/roadmap.adoc:782` still counts the web app's microphone among what remains.

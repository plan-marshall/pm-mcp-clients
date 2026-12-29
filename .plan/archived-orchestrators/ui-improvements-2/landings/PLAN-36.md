# Landing Analysis: PLAN-36 — The speech role: contract, mock, and the roles step of both clients

epic: ui-improvements-2
workstream: WS-07
pr: #953 (merge commit `6926ab3c`, 72 files, +6986 −300), merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-25 (the operator: "analyze, cleanup, condense, land and emit"), from the pull request, git, CI, the state catalogue of `pm-mcp-core` at `37d5984c`, the inbox message `rb-36-speech-role-contract-and-roles-step-001` (kind `landing`) and one read-only three-layer leaf. Points marked CHECKED were re-read by the orchestrator; everything else is leaf-only or lane-reported.

## Deliverable Fidelity vs Spec

The lane counts 4 of 4 deliverables met. The reading agrees for the spec's clauses; where the spec said nothing, the lane chose names that `pm-mcp-core` had already specified differently (layer 1).

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — the contract in `pm-api` | shipped-as-specified | package `speech`, `ConsentKind`, `ApiErrorCode`; `SpeechContractTest` (leaf) |
| D2 — the mock plays the role | shipped-as-specified; the walk after a failed check differs from the catalogue (L1-2) | `SpeechRegistry.java`, `SpeechRoleScenarioTest` (leaf) |
| D3 — the web app's roles step and settings | shipped-as-specified | `SpeechScreen.svelte`, `ConsentScreen.svelte`, the end-to-end test (leaf) |
| D4 — the terminal's roles step | shipped-as-specified | `SpeechDialogue.java` (leaf) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf — reason: a contract, two clients and consent for sending a voice away.
- **Verdict:** layer 1 three majors, latent; layer 2 clean; layer 3 one false sentence in three documents and minors. Consent, withdrawal and "nothing is kept" are clean.

### Layer 1 — Specified

PLAN-36's spec named the state ids and not the catalogue's link, exits and fields. The lane lists its names as "left open by the specification"; for these three that is not so. No daemon serves the role yet, so nothing is broken today.

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (major, latent) | the link of `roles.review` is `speech`; the lane renamed it `dictation` | checked | refutes | `state-catalogue/19-onboarding-aspects-models-providers.adoc`, `roles.review` (CHECKED); before the plan `onboarding.json:1710` had `speech` (CHECKED) |
| L1-2 (major, latent) | `not_found`, `check_failed` and `cancelled` go back to `roles.speech` with the reason, only `found` goes on; the mock goes on to the overview always, and the terminal looks for the reason where the specified walk does not put it | checked | refutes | the same file, `roles.speech-check` (CHECKED); `SpeechDialogue.java:278` (leaf) |
| L1-3 (major, latent) | `allow` carries the provider's base URL, model id and credential key; the clients send an id chosen from a list the lane invented | checked | refutes | the same file, `roles.speech` (CHECKED); `TranscribeConfiguration.SpeechProvider` in core (CHECKED) |
| L1-4 (minor) | the engine refuses the local method today with a reason the clients do not know (`local_transcription_unavailable`) | not_shown_by_reading | none | leaf |

**Layer 1 verdict:** findings — 4

### Layer 2 — Implemented

Two web tests claim more than they check (`SpeechScreen.test.ts`: the refused consent, the method named once allowed); the mock's test proves the behaviour. The lane says that its first tests were not written first.

**Layer 2 verdict:** clean

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 Three documents say the engine does not carry the role `transcribe` (CHECKED) | `machine-settings.adoc:12`, `onboarding-steps-4-7.adoc:12`, `onboarding-texts.adoc:12` | reading | false since core #1032 of 2026-12-17; true of the daemon | false claim |
| L3-2 The web consent labels the place the voice goes to "Runs" (CHECKED) | `ConsentScreen.svelte:102`, `ConsentBox.svelte:59` | every speech consent in the web app | the value is right, the label is not; the terminal says "Sends" | minor, visible |
| L3-3 The web offers a speech provider where none is listed | `SpeechScreen.svelte:154` | no provider enrolled | sending always stops at "required" | minor |
| L3-4 Neither client says what a consent sends when the fact `method` is missing | `SpeechDialogue.java:237`, `ConsentScreen.svelte` | a runtime that sends only `kind`, as specified | the terminal prints no "Sends" line, the web names the provider for a browser consent | minor, latent |
| L3-5 `onboarding-steps-4-7.adoc:105` says a provider is recorded with its base URL and model | the same | reading | no client does it; becomes true with L1-3 | false claim |

**Layer 3 not shown by reading:** nothing was run by the orchestrator; layout, contrast, real wrapping.

**Layer 3 verdict:** findings — 5

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | dependencies, generic catch, `{@html}`, timer waits, Generators, `package-info` | conforms | leaf |
| CLAUDE.md | `Co-Authored-By` trailer | deviates | the lane says a session instruction replaced it |

## Minors kept here (no deliverable)

The mock checks neither the 120 seconds nor the content type; it answers its scripted text for a silent recording; an open roles overview keeps a method that another device withdrew; the terminal's toggle prompt is about 125 columns wide and does not wrap; after _Allow_ its prompts offer no way back; the scan consents have English facts under German labels; the specification does not say what a call without `project` is held to (the lane's question to the daemon).

## Metrics and Anomalies

- Tokens: `unknown`. Models `claude-fable-5-2`, `claude-opus-5-6`, effort `high`, then `medium`.
- The run waited for the Java 27 outage (#956).
- The review gate counted 0 review-body findings where there were 19 (the known fault).

## Routing and Merge Behavior

- Review: three CodeRabbit reviews, 17 threads and 19 body findings, all handled; three of the 19 answered without a change (the lane says two). The last commits were read by the lane's own fresh agent, except `1cc713ad`.
- CI: green on `main` (lane-reported at `6926ab3c`; CHECKED at `fce67e32`).
- Sonar: 0 open new issues, 91.8 % new coverage (lane-reported and in the bot's comment).

## Follow-Ups

- L1-1 to L1-3, L3-1 to L3-5: PLAN-39.
- PLAN-37's premises are corrected in its spec: how a project's narrowing shows, the binary call and its time limit, loading the role on ordinary pages, the scenarios, the seven texts its Deliverable 5 did not name.

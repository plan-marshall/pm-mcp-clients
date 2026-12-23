envelope_version=1
sender_type=orchestrator
sender_id=freefall-ingestion-2026-12-22
epic=ui-improvements-2
kind=finding
created=2026-12-22T15:39:01Z

# Voice input in the web app: a package of its own (code follow-ups)

From the ingestion of the open-source project Freefall for its handling of audio (analysis
`doc/articles/openai-skydive-freefall-repository.adoc` of plan-marshall-documentation), on the operator's decisions. The
specifications landed in pm-mcp-core #1175 (`c3b1897ac`), pm-mcp-clients #927 (`30dc3197`) and plan-marshall-documentation
#275 (`0fddda3`). No code was touched. Everything below is the new package `web-voice-input` (`doc/plans/web-voice-input.adoc`,
Milestone 11, `open`), on which `voice-local-limit` now depends. Built today is read at `1a9226ec`.

## 1. The speech role, the microphone and the choice of method

The agreed design of voice input had no package. It now has one: the speech role in the contract, the mock runtime and
both clients' roles step, and the web app's microphone in every prose field.

- Design: `doc/design/web-app/chat.adoc#voice`, `#microphone`, `#methods`, `#contract`;
  `doc/design/web-app/onboarding-steps-4-7.adoc#speech`; `doc/design/terminal-client/07-transcripts-steps-4-7.adoc#t-roles-speech`.
- Built today: the hint at the system's dictation (`web.voice.os_hint`,
  `pm-api/src/main/resources/messages/common.en.properties:522`) and single onboarding texts. No `VoiceInput`, no
  microphone and no transcription route are in the code; `epic.md` records `VoiceInput` as documented and built nowhere.

## 2. The language dictated in

A choice of the browser, detected by default. The browser's own recognition detects none and takes the app's language
while none is chosen. A local model that knows English only serves English alone: with any other choice no recording
starts, and the app says to choose English.

- Specification: `doc/specification/cli-and-security/03-web-app.adoc#web-voice-language`.
- Built today: nothing.

## 3. A microphone that delivers nothing, and nothing heard

No sample for 2 s shows a message, 10 s more end the recording; a quiet room delivers samples and is no such case. An
empty text inserts nothing, and the field says so.

- Specification: `03-web-app.adoc#web-voice-no-audio`, `#web-voice-nothing-heard`. Watch: `PM-WATCH-CLI-34`.
- Built today: nothing.

## 4. The local model offered after a failed provider

Offered, never automatic, only where the local model may take the recording, and never a provider after the local model.

- Specification: `03-web-app.adoc#web-voice-local-retry`.
- Built today: nothing.

## Recommended actions

1. Decide with the operator whether this epic takes the package: its _Done_ names the chat's held places and the register,
   and a group becomes a plan only on the operator's word. Voice input is the register's entry on `VoiceInput`.
2. If it does, cut the package at least in two: the speech role in the contract, the mock runtime and the roles step
   first, the microphone after it. `voice-local-limit` waits for both.
3. The plan that builds the microphone carries `PM-WATCH-CLI-34`, and tests the recording with input at 44.1 and 48 kHz
   and with more than one channel.
4. Sent elsewhere: the engine's side to the epic `pm-mcp-core-closure` of pm-mcp-core (package
   `transcribe-real-program`). The route belongs to plan-marshall-mcp, which has no epic; it is listed in
   `doc/discussions/open-questions.adoc#plan-marshall-mcp-epic` of the documentation. The clients build against the mock
   runtime and wait for neither.

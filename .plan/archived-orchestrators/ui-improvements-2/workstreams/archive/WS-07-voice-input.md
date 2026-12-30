# WS-07: Voice input

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-07-voice-input.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

Opened 2026-12-24 on the operator's word ("take the voice input"). It builds the work package `doc/plans/web-voice-input.adoc` (Milestone 11, requirement PM-WF-24): the operator dictates into a field of the web app, with a method the machine allows. The design (`doc/design/web-app/chat.adoc#voice`) and the specification (`doc/specification/cli-and-security/03-web-app.adoc#web-voice`) are agreed; the clients build against the mock and wait for neither the engine nor the daemon.

## Scope

- In scope: the speech role in `pm-api`, the mock and the roles step of both clients; the web app's microphone, this browser's method and language, and what happens without sound, without speech and after a failed provider.
- Out of scope: the package `voice-local-limit` (not asked for; it waits for this one), a screen for a project's narrowing (not designed), the engine's and the daemon's part.

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-36-speech-role-contract-and-roles-step | shipped (#953) | Tasks 1 and 2 of the package: four deliverables |
| PLAN-37-web-microphone | shipped (#965) | Tasks 3 to 5 of the package, and the machine onboarding on the wizard template: six deliverables |

## Sequencing and Surface Notes

- PLAN-36 first: PLAN-37 records for the route and the methods it brings.
- Shared surface with other workstreams: the terminal's dialogue classes and the mock with PLAN-24 (WS-04); the chat components and four views with PLAN-3 (WS-01, parked).

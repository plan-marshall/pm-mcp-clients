# WS-04: The quality of the terminal client

epic: ui-improvements-2

> Charter document for one workstream — a coherent slice of the epic with its own goal
> and surface. Lives at `workstreams/WS-04-terminal-quality.md` and is tracked in the
> `workstreams[]` field of the epic header, `status.json`. See
> `persona-plan-orchestrator/standards/orchestration-model.md` for the tier contract.

## Charter

Opened 2026-12-14 on the operator's word. The terminal client (`pm-operator`: the console, the picocli verbs and the full-screen views) is looked at as a person who runs work from it
sees it, with the same discipline the web app got in WS-03: one rigorous assessment (PLAN-17, a direct Claude Code session, no lane) of its implementation status against the 28 design
documents and the specification, its usability, keys, completion, the relevance and the structure of what it shows, and its craft and degradation in a monospaced grid; then a re-design
modelled as boards in rounds and decided with the operator; then the plans that build what was decided, which the assessment's inbox messages make the orchestrator stage here.

## Scope

- In scope: what a person sees and does in `pm-operator` — screens, keys, completion, texts, density, colour, degradation, exit codes; the design documents under
  `doc/design/terminal-client/` (and the shared ones a screen of the terminal uses) that state it; the tests of the three layers of `27-tui-testing.adoc` that guard it.
- Out of scope: the web app (WS-03), the engine and the daemon (their owners answer through the inbox), the chat's held places (WS-01), and the identity marks' letters in the terminal's lines
  (PLAN-6, which this workstream reads but does not change).

## Plans

| Plan | Status | Notes |
|------|--------|-------|
| PLAN-17 | shipped (PR #847, `5d42fb7c`, 2026-12-14; archived) | The terminal client assessed in full with the design skills, and a re-design modelled as boards in rounds and decided with the operator. Claude Code only: a direct session, never emitted as a lane. Six deliverables. Landing: `landings/PLAN-17.md`. |
| PLAN-18 | shipped (869) | TC-1: the native binary runs again, and CI builds and runs it. First and alone (decision 10). Four deliverables. |
| PLAN-19 | shipped (876) | TC-2: the state dialogue takes values (onboarding, project setup, the aspects). Six deliverables. After PLAN-18. |
| PLAN-20 | shipped (885) | TC-3: settings, consents, credentials and devices. Six deliverables. After PLAN-18 and PLAN-19. |
| PLAN-21 | shipped (897) | TC-4: the overview as agreed and the plan view's information. Six deliverables. After PLAN-18, 19, 20 and 26. The band answer (a row budget of at least 3, an `N more` row, a full-screen list level) is stated as decided in its Objective. Its five minor findings (TE-61, 72, 73, 74, 76) moved to PLAN-29. |
| PLAN-29 | shipped (905) | TC-4, the overview's rows: refusals in view, short kinds, German columns, the selection marker, scroll directions (TE-61, TE-72, TE-73, TE-74, TE-76). Five deliverables. Split off PLAN-21 in the fifth grill-run (working name PLAN-21b; the id PLAN-29 assigned by the orchestrator, 2026-12-15); after PLAN-21. Lane `runbook`. |
| PLAN-22 | shipped (902) | TC-5: keys, footers and the help overlay. Six deliverables. After PLAN-18, 21 and 26. |
| PLAN-23 | shipped (903) | TC-6: the console: prompt, numbered needs, completion, refusal texts. Six deliverables. After PLAN-18, 21 and 26; its Deliverable 6 (the hold-notice contract) did not ship and is PLAN-33. |
| PLAN-24 | shipped (#952,#958,#959) | TC-7: decisions, holds, reviews, start and chat. Six deliverables. After PLAN-18, 21, 23, 26 and 33. |
| PLAN-25 | shipped (910) | TC-8: reports, system, cleanup and the runtime's acts. Four deliverables. After PLAN-18, 21, 23 and 26. |
| PLAN-26 | shipped (893,894) | TC-9: colour, degradation and the German texts. Five deliverables. After PLAN-18, 19 and 20; before PLAN-21 and PLAN-25. The edge to the web plan PLAN-11 was lifted on 2026-12-15 (the German rule set is stated in the spec), so the terminal chain no longer waits for the web chain. |
| PLAN-27 | launched | TC-10: tests, captures and traceability. Five deliverables. After PLAN-18 to PLAN-26 and PLAN-29 and PLAN-33 (all of them). |
| PLAN-33 | shipped (940) | TC-6, the rest: console notices, the overdue hold and the web verbs (the Deliverable 6 that PLAN-23 did not ship). Six deliverables. After PLAN-23 and PLAN-26; owns the hold contract PLAN-24 consumes. |

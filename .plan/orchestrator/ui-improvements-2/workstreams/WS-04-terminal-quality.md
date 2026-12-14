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
| PLAN-17 | launched (emitted 2026-12-14; running only on the operator's word) | The terminal client assessed in full with the design skills, and a re-design modelled as boards in rounds and decided with the operator. Claude Code only: a direct session, never emitted as a lane. Six deliverables. |

# Brief: three chat questions for the daemon's owner (plan-marshall-mcp, with plan-marshall-documentation)

Written 2026-12-13 on the operator's word ("yes", to writing the same three chat questions to the daemon's owner). It is the daemon-side twin of the core inbox item `ui-improvements-orchestrator-001` (landed in `pm-mcp-core` as #874, filed 2026-12-12), which asks the engine's plan (`pm-mcp-core-closure` PLAN-CL-75 and PLAN-CL-76) to state the answers. Read at `pm-mcp-clients` `main` `9bdd56e9` and at the engine facts the core item cites (`pm-mcp-core` `aa3e404c`, 2026-12-12).

**How this reaches its owner.** Neither `plan-marshall-mcp` nor `plan-marshall-documentation` carries an orchestrator epic, so there is no inbox to append to, and this orchestrator writes into no sibling repository. **Handed over 2026-12-13, on the operator's word:** the three questions are filed as `doc/input_from_clients.adoc` in `plan-marshall-mcp` (#135, merge `6ad101cf`, the daemon's routes) and in `plan-marshall-documentation` (#239, merge `abcfa6ee`, where the specification states them). That document is the standing place for the clients' asks to each repository; the entries are removed there when answered. The text below stays the clients' own record. The plan before it was filed: the brief is handed over by the operator: into the daemon's own lane or work package, or a session in `plan-marshall-mcp`, the way the PLAN-24 briefs of the old epic are run by the sibling checkouts. The daemon's routes are owed by `pm-mcp-core-closure` PLAN-CL-75; the answer of the engine decides the daemon's, so the owner may read the core item first (`.plan/orchestrator/pm-mcp-core-closure/inbox/archive/ui-improvements-orchestrator/ui-improvements-orchestrator-001.md` in `pm-mcp-core`).

**What is asked.** Nothing is asked to change before the owning plan is outlined. Each item asks that the plan, the route table or the specification states the answer, so the web client (epic `ui-improvements-2`, PLAN-193, parked) can build against it. The clients' half that needs none of this (ended work's chat as the shared Chat, a working composer, the follow-up accepted as today) shipped as PLAN-260 (#824, `9bdd56e9`) and does not wait.

## Questions

1. **What does the accepted follow-up of ended work return?** (engine: PLAN-CL-76 deliverable 5, the `follow_up` outcome of `start.open`; daemon: the route that carries it.)
   - Clients today: the mock answers the accept with a boolean (`StartRegistry.openFollowUp`); the specification defines no richer result (`state-catalogue.adoc:138`, `state-catalogue/09-bootstrap-and-lessons.adoc:32,46`). The web app can only tell the operator that a plan is being started in the project.
   - Asked: the new entry's id, the event the entry announces itself with, and the listing a client reads to find it, as the response of the daemon's route.
   - Unblocks: PLAN-193 D3.

2. **The project setup run has no chat subject.**
   - The setup question is a decision of the project's workspace (`state-catalogue.adoc:91`), but the setup run's state names no question id and carries no chat link; a run before its enrolment has an onboarding id and no project id. The machine scope's decision offers no chat: `POST .../chat` there is refused `act_not_available`.
   - Asked: is the setup chat the decision chat of the setup question (then the run's state names the question id and the subject it belongs to, before and after the enrolment), or does the run carry a `chat` link the client follows (the smaller change for the clients)? What are its scope and role, and what does `chat_disabled_reason` say while no subject exists? The setup state machine (`domain-extensions/04-setup-state-machine.adoc:139`) is where the question is raised.
   - Unblocks: PLAN-193 D1.

3. **The draft's and the review's chats have no wire address.**
   - `decomposition.chat` and `review.chat` are called states (`state-catalogue/17-epic-decomposition-and-review.adoc:69,192`). The runtime model names the `.../chat` routes of a plan, an epic, an entry, a decision and ended work only (`runtime-model/01-processes-and-transport.adoc:179,289-300`).
   - Asked: do the two chats have an address of their own (below the epic, with the item or the register as the scope) or are they the epic's `.../chat` with the draft or the review as the subject's scope? The clients' route builders (`ChatRoutes`) and the daemon's routes must agree.
   - Unblocks: PLAN-193 D2.

## Where it is read

- The clients' brief: `briefs/engine-chat-contract-work-package.md` (Parts A, B and D) in this epic, written 2026-11-23 and extended 2026-12-09; its Part B (the proposal states `refused`/`reject`, the line keys for the conflict and lapse notices) is not repeated here.
- The other contract questions of the clients: `briefs/engine-contract-questions.md` (for the engine; not part of this ask).
- The daemon's runtime model and state catalogue are in `plan-marshall-documentation`; the routes are `plan-marshall-mcp`'s.

## The answer comes back as

A message or a line in the daemon's work package that names the plan carrying each answer. The orchestrator of `ui-improvements-2` re-checks the Watch "the `pm-mcp-core` and daemon answer to the three chat questions" at every `analyze`, and rewrites the three PLAN-193 blocks (D1, D2, D3) from the answers.

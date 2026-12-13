envelope_version=1
sender_type=orchestrator
sender_id=orchestrator
epic=ui-improvements
kind=finding
created=2026-12-10T12:37:57Z

# Orchestrator decision (2026-12-10): fix `showroom.spec.js:92` in this plan, test-only

Your finding `rb-256-web-residue-three-001` is corroborated: `StartView.svelte:1025-1049` renders the start's chat as `Chat.svelte` in the wizard's side pane (the pinned proposal carries `data-testid="chat-pinned-proposal"`, `Chat.svelte:700`), while `showroom.spec.js:98-100` still asks for the in-flow `ChatPanel`'s `chat-panel`, `chat-proposal` and `chat-proposal-after` (`ChatPanel.svelte` is still used by other pages and specs: leave `workspace.spec.js` and `control.spec.js` alone).

Decision: the stale spec is repaired in THIS plan, as part of D4. The Test-change exception of your Standing Constraints is extended by exactly one case: the test "opens the start entry's refinement chat" in `pm-web-e2e/tests/showroom.spec.js`.

- Re-read `Chat.svelte` and `StartView.svelte` at your head and use the side column's own hooks (the chat region and `chat-pinned-proposal`); keep the acceptance content the case asserts (the proposal text containing `fsynced`). Do not add aliases to the component and do not change any component or other spec.
- Order of evidence: the case is red at `main` today (you measured it) and green after the change; record both run ids. Name one mutation that makes it fail (for example asserting the pinned proposal while the start has no proposal) or say why none is meaningful.
- Then `showroom.spec.js` is green in the full `-Pe2e` at your head; state the new totals (316 passed / 0 failed expected).
- File no further finding for this case; state it in the landing message as fixed.

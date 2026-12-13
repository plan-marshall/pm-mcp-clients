envelope_version=1
sender_type=plan
sender_id=rb-256-web-residue-three
epic=ui-improvements
kind=finding
created=2026-12-10T12:12:41Z

# Finding: `showroom.spec.js:92` asks for the in-flow chat panel's testids, which the side column does not render

epic: ui-improvements
from: rb-256-web-residue-three (PLAN-256 D4)
observed_at: 45435bac7cb810bfd22d5038ef75917a420b3d0c (`origin/main` at the time of the run)

## Fact

The full browser suite at `main` (`./mvnw verify -Pe2e -pl pm-web-e2e -am`, mock web port `22560`,
app port `22561`): **316 passed, 1 failed**. The only failure is
`showroom.spec.js:92` "opens the start entry's refinement chat".

The failure is `getByTestId('chat-panel')` not found at `showroom.spec.js:98`. The click on
`source-chat` at `:97` succeeds; the chat itself opens.

## Cause, as read in the rendered page

The start's chat has been the wizard's side column since PLAN-161/PLAN-252, rendered by
`Chat.svelte` under `WizardPage` (`StartView.svelte`'s `sidePane`, with `data-testid="chat"` and
`data-testid="chat-pinned-proposal"`). The spec still asks for the in-flow `ChatPanel.svelte`'s
hooks: `chat-panel`, `chat-proposal` and `chat-proposal-after`.

The Playwright error context of the run shows the side column open and complete: "Hide the chat",
the subject region, "New chat", the transcript, the refinement turn, and the proposal
("Change to the description", "+ The cursor is written before acknowledging and fsynced; each
transport has a test.", Accept/Reject). So the feature works and the acceptance content the spec
asserts (`fsynced`) is on screen — under different test hooks.

## Why this plan did not fix it

PLAN-256's Standing Constraints carry a Test-change exception: `work-list.spec.js` and the unit
tests named in D1–D3 change; "no other e2e spec changes unless a deliverable says so". D4 allows a
fix only for a web defect with a clear fix, test-first, and a filed finding otherwise. The cause is
a stale spec (or a deliberate component change that left the old hooks behind), not a web defect in
the chat: nothing in `SourceList.svelte`, `StartView.svelte` or `Chat.svelte` fails to show the
chat or its proposal.

## Suggested repair (not done here)

Either update `showroom.spec.js:92` to the side column's hooks (`chat`, `chat-pinned-proposal`, and
the proposal body's own text), or give the side column the old hooks as aliases if a consumer
really depends on them. The first is the cheaper, and keeps one set of testids per component.

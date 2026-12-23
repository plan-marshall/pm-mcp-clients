# REQ-2: Request to `pm-mcp-core` — a secret marker in the link grammar's free-parameter descriptor

epic: ui-improvements-2
status: FILED 2026-12-23 on the operator's word ("merge, file, cleanup"), as `ui-improvements-orchestrator-007` (kind finding) in core's epic `pm-mcp-core-closure`, landed in core as PR #1193 (`84c20734e`). Re-read first at core `2ef7b2a7c`: the grammar still has no marker.
earlier status: DRAFTED 2026-12-19, NOT FILED. Decided in `handle-open` item 6 (the operator, "1", proposal 1, recommended at 62): the ask goes to core. Filing (a message in core's epic inbox, landed there by a pull request, as REQ-1 was) waits for the operator's word; nothing has left this machine.
origin: PLAN-19's landing analysis (`landings/PLAN-19.md`, L1-1 major, L3-1 major), decision of 2026-12-17 "the missing secret marker is core's, to be put to core".

## What the clients cannot do alone

A client that prompts for a parameter must know whether the value is a secret: the terminal client must not echo it and must keep it out of the line history; the web client must draw a masked field. The link grammar cannot say so.

- `pm-mcp-core/doc/specification/hypermedia-format/02-link-grammar.adoc`, "Free Parameter Descriptor Grammar": `scalar_type` is `text`, `int`, `enum[…]` or `schema[…]`, and `list<…>` of those, each optionally `?`. There is no secret or sensitive marker (read 2026-12-19).
- OBSERVED at `ff771d6c`: the terminal client therefore guesses from the parameter NAME: `StateDialogue.isSecret` (`pm-operator/.../dialogue/StateDialogue.java:764-772`) matches `token`, `secret`, `password`, `passphrase`, `credential`, `api_key`, `apikey` and `pat` (also `_pat`, `pat_`). PLAN-20 D7 widened it from `token`, `secret`, `password`.
- A secret under any other name (`key`, `bearer`, `auth`, a name core adds later) is echoed and can reach the history: the failure is open, and the list is a convention nobody at core owns.
- HYPOTHESIS (not read): the web client decides on its own which fields are masked (`CredentialEntry.svelte` exists); how it reaches that decision is not confirmed.

## The request

Add a way to mark a free parameter as secret in the descriptor grammar, for example a `secret` scalar type or a trailing flag on `param_decl`; the wire name and the grammar form are core's to choose. Say in the specification what a client must do with a marked parameter: no echo, no history, no log, no persistence in a draft. Name which parameters of the current state catalogue carry the marker (the credential and token parameters of the onboarding and settings states).

## What waits on it

Nothing blocks. The terminal client keeps its name heuristic until the marker exists; once it does, a client deliverable replaces the heuristic by the marker (terminal `StateDialogue.isSecret`, the web form's masking) and removes the name list. No plan of this epic carries that deliverable yet; it is staged when core has answered.

## Open

- The operator's word to file it (core's inbox, kind `finding`, as REQ-1 was `ui-improvements-orchestrator-003`).
- Core's answer: the grammar form, the wire name, and which parameters it marks.

## Outcome 2026-12-23

- The hypothesis above is settled: the web app does not read the descriptor to decide on masking. It masks in dedicated components (`CredentialEntry.svelte:82`, `SecretField.svelte`, used by `SettingsView.svelte` and `ProvidersFailedScreen.svelte`).
- The name heuristic of the terminal client now stands at `StateDialogue.java:769` (read at `074448ca`).
- Waiting for core: the grammar form and the marked parameters. A client deliverable then replaces the heuristic; none is staged.

# REQ-12: Contract points for core

epic: ui-improvements-3
status: FILED 2026-12-29 on the operator's word ("yes"), pm-mcp-core #1349, merged 2026-12-30 on the operator's word (`f9f19e006`): `ui-improvements-3-orchestrator-001` with the same five numbers. The filed text is the authority; this is its index.
goes to: the inbox of `pm-mcp-core-closure` in pm-mcp-core, by pull request (as REQ-7 before it).
read at: core `6a96ec270`, documentation `cfcf636`, clients `6906df1db`. By reading only; nothing was run.

## Holds something back now

### 1. Tool calls inside a message are not recognised

- Stated today: `harness-profiles/01-profile-schema.adoc` says that `claude` maps the `tool_use` blocks of an `assistant` line and the `tool_result` blocks of a `user` line. The schema has one `kind_pointer` for the whole line, and `ActivityEventMapper.event` gives at most one kind per line.
- The clients' side: the mappings in our shipped profiles for `claude` and `opencode` match no recorded line with a tool call, so the activity shows no tool rows.
- Asked: how does a profile select a block inside a line, and how does one line give several entries (a text and two calls; for OpenCode 2.x the call and its result in one `tool_use`)? We propose an optional pointer to an array of blocks, with the kind read per block, and more than one kind per line.
- Waits for it: PLAN-UI3-21. The profiles are ours and follow the answer.

### 2. The body of an answer

- Stated today: `question-answer` has, per part, the chosen `branch_key` values or the `value`, own words and a note. We found no names for the members of the JSON body.
- Asked: what are the members called, and is the choice always a list, also for a part of the type `one`? We propose `parts[]` with `part_key`, `branch_keys[]` or `value`, `own_words` and `note`.
- Waits for it: the answer to a part with several options, PLAN-UI3-9. The terminal cannot send one today.

## Open, holds nothing back yet

### 3. What a drain still waits for

- Stated today: the status names who asked, whether it can be withdrawn, what follows and when the timeout ends. `runtime.draining` is announced once.
- The clients' side: the design shows what still runs, as a list that gets shorter. Only the mock runtime serves such a list (`drain_remaining_items`).
- Asked: does the status name the work a drain still waits for, and which event tells a client to read it again? We propose the list in the status, and `runtime.draining` sent again when it changes. If neither is wanted, the clients drop the list from their design.

### 4. The place of a piece of a reply

- Stated today: our event catalogue: `chat.turn.delta` carries the next piece of the text; a turn being written is read with its text so far.
- The clients' side: a client opens the stream before it reads the chat, so a piece can be in both. The web app appends it, the terminal guesses by the overlap. The whole text at the end corrects it.
- Asked: can the runtime supply an `offset`, the length of the text before the piece, and in which unit? The catalogue is ours; we add the member once core can supply it.

### 5. The address of the vendor's tracker

- Stated today: the operator files a released lesson on the vendor's tracker; no address is named.
- The clients' side: a constant in the terminal.
- Asked: where is the address stated, or does the answer of a release carry it?

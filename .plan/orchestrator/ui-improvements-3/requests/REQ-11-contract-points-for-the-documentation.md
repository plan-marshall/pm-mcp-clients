# REQ-11: Contract points for the documentation (and through it the daemon)

epic: ui-improvements-3
status: FILED 2026-12-29 on the operator's word ("yes"), plan-marshall-documentation #311, merged 2026-12-30 on the operator's word (`ab548228a`). The filed text is the authority; this is its index: 1 = R-2, 2 = S-2, 3 = U-1, 4 = C-4, 5 = C-5, 6 = C-6, 7 = D-2, 8 = A-2, 9 = E-2.
goes to: `doc/input_from_clients.adoc` of plan-marshall-documentation, by pull request (that file is the place for asks to the documentation and to the daemon, which has no inbox).
read at: documentation `cfcf636`, core `6a96ec270`, daemon `96abd43`, clients `6906df1db`. By reading only; nothing was run.

"Local API" below is `doc/specification/runtime-model/02-local-api-resources.adoc`.

## Holds something back now

### 1. Which item a drafted plan belongs to

- Stated today: Local API, registers: per item `proposal`, `disposition` and `version`; `stage` and `back` for a drafted plan and `discard` for a read-back are acts of one item. Neither the draft nor the read-back is described in the reading.
- The clients' side: `pm-api` reads one drafted plan for the whole review. The terminal offers to promote only a draft made in the same dialogue; the web app shows a draft only on the item it worked on itself.
- Asked: does the reading of a register carry the drafted plan and the read-back, and does each name its `item_id`? We propose that it does.
- Waits for it: PLAN-UI3-9, which leaves the act off until then.

### 2. The question a project's setup waits on

- Stated today: Local API, chat routes: the setup's chat is that of the workspace decision it waits on, "found by its address in `decision.opened` and in the project's `needs_operator`".
- The clients' side: the state of the setup names no question. The operator decided on 2026-12-09 that the client does not pick the question from the list of decisions. If the workspace has several open decisions, the list also does not say which one is the setup's.
- Asked: the state of the setup names the decision it waits on (`question_id`), and is empty when it waits on none.
- Waits for it: PLAN-UI3-11, the chat of the setup.

### 3. The parameters of two reports, and `remember` on an upgrade

- Stated today: Local API, reports: `kit.updated` names "the item and the release, or else the pin", `system.upgraded` "the version it runs now or the reason it failed". The names of the arguments are not stated. Core's lifecycle specification lets the request of an upgrade carry `remember: true`; the route table does not name it.
- Asked: are the arguments `item` and `release`, and `result`, `version` and `reason`? Does a pin travel in `release`? Please name `remember` in the row of the upgrade route.
- Waits for it: PLAN-UI3-12 and PLAN-UI3-17.

## Open, holds nothing back yet

### 4. A message that reaches the wrong chat

- Stated today: `POST …/chat/turns` takes `text` and `client_turn_id`; each address holds one chat at a time.
- Asked: if another device ends the chat and opens a new one while a message is on its way, is the message refused? We propose an optional `chat_id`, answered `409` `conflict` when that chat is no longer the open one.

### 5. Whether the role may propose a revision now

- Stated today: core's rule is clear (only in Phase 5, or in finalize before the merge). We found no member that serves it.
- The clients' side: the terminal derives it from the phase and cannot tell finalize before the merge from finalize after it.
- Asked: does the chat say whether a revision can be proposed now? We propose a boolean in the chat's reading.

### 6. The plan a task or file in a chat belongs to

- Stated today: a reference is a kind with an id; a task is its id, a file is `path:line`. Only an act has a `subject`.
- Asked: in the chat of an epic, which plan does `TASK-9` or a path belong to? We propose `subject` on `task` and `file` wherever the chat's own subject is not the plan. The clients' event catalogue would follow.

### 7. Who answered a decision

- Stated today: the runtime records the channel, and for the web the `device_id`. The event names the channel only.
- Asked: does the reading of an answered decision name its channel and the device's label? If so, the clients add the device to their event `decision.answered`.

### 8. The reasons why an act is not offered

- Stated today: `{action, available, reason}`, and a reason is a message key with arguments. We found a closed list of keys for the chat only.
- Asked: where is the list for the other acts, or will there be one? Without it a client cannot have the words ready in both languages.

### 9. `stream.closed` after a reconnect

- Stated today: after a reconnect a stream sends every held event after `Last-Event-ID`, without an exception.
- Asked: is `stream.closed` left out? It speaks of one connection, not of the scope; sent again, it would end the new connection at once. We propose that it is never held.

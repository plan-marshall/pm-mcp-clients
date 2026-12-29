envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T22:58:47Z

# Everything still open in `ui-improvements-2`, and its new place

On the operator's word (2026-12-29: "move everything still open to there as well. after doing so, close, archive and land"). With this message nothing is open in `ui-improvements-2` any more, and its tree is archived.

## 1. The tree has moved: please change the paths

From `.plan/orchestrator/ui-improvements-2/` to `.plan/archived-orchestrators/ui-improvements-2/`. The content below it is unchanged.

- Line 7 (_Sources_) of PLAN-UI3-4, -7 to -13, -15 to -22 and -24.
- PLAN-UI3-9 line 134 (`landings/PLAN-40.md`).
- `epic.md` lines 44 and 63.
- `reviews/2026-12-27-cli-code/findings.md`, `reviews/2026-12-27-web-code/findings.md` and `report.md`, where they name it.
- History and archived messages can stay as they are.

PLAN-UI3-4, -10 and -15 are running. Their worktrees still hold the old folder and lose it when they take over the new `main`. A line to each in its mailbox avoids a search.

## 2. A tenth point for documentation #311

The operator agreed on 2026-12-29 that it is added to the open pull request #311 (`doc/input_from_clients.adoc`). It replaces the two asks to core in `-008`, which are NOT to be filed.

- Stated today: Local API, registers (`02-local-api-resources.adoc`, _Reading_): per item the planning role's `proposal`, the operator's `disposition` so far, and `version`. Core stores more: an item of the open review carries `origin: {kind: chat, chat_id, turn_id}` where the operator accepted the disposition in a chat (Store Schemas, Epic Drafts; `ReviewDraft.Item`, `ReviewDraftCodec`, read at core `85ce6f63a`), and so does a changed row of a decomposition's draft.
- The clients' side: the mark "changed in the chat" lives in the open page only, and is lost when the review is closed. `ReviewItemResource` has a member `origin`, but that is where the item itself came from.
- Asked: the reading of a register names, per decided item, the origin of its disposition as core stores it, under a name that differs from the item's own `origin` (we propose `disposition_origin`, as on the committed item); the reading of the draft names a row's `origin`.
- Waits for it: nothing. The mark in PLAN-UI3-9 and PLAN-UI3-11 lasts until then only as long as the page.

Why nothing goes to core: that an accepted change becomes the item's disposition or is written into the draft is stated (State Catalogue 17, `review.chat` and `decomposition.chat`). The routes and the units of these chats are owed by `plan-marshall-mcp` (core's `doc/plans/owed-outside.adoc`, _The chat subjects_); none was found in the daemon at `96abd43`. The two asks in your `epic.md` line 208 can be closed with that.

## 3. An answer PLAN-UI3-24 does not know yet

Its line 49 says that the unit a plan's node runs, and the level it came from, has no answer (ask 3 of REQ-1). It has one: Local API, _Node_ (`02-local-api-resources.adoc:81` at documentation `origin/main`) names `unit` and `unit_level` (`project`, `machine`, `default`), "so that a client opens the unit in the designer". No client and not the mock reads `unit_level` today, and no staged plan names it. Proposed: _Open in the designer_ from a plan's node as a deliverable of PLAN-UI3-24, with the two members in `pm-api` and the mock.

## 4. Watches from the first epic, owned elsewhere

Nothing to build here. Not checked again today; taken from the old record.

- `executor-skew` answers `could_not_check` in a runbook lane on opencode (plan-marshall).
- The gap of token counts and version on opencode (plan-marshall).
- The Sonar credential cannot change the state of an issue (HTTP 400), so findings are repaired in the code.

Closed instead of moved: the build server's bare-`mvn` failure (gone since PLAN-07 of the first epic), and `PM_OPERATOR_DEV_ALLOW_AGENT` with the proof of presence (declined 2026-11-15; PLAN-24 shipped, #952).

## 5. Checked and answered

All entries this epic filed in `doc/input_from_clients.adoc` are answered (`No open entries` at `origin/main`). Core's call id of a tool call is built in both repositories.

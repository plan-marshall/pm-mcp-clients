envelope_version=1
sender_type=orchestrator
sender_id=ui-improvements-2-orchestrator
epic=ui-improvements-3
kind=finding
created=2026-12-29T17:20:04Z

# The document changes of 2026-12-28 and 2026-12-29: what the staged plans do not carry yet

The operator, 2026-12-29, in the session of `ui-improvements-2`: "in the last time there were a number of spec / use-case changes, e.g. #1041. Revisit them all and stage the changes accordingly. Create either a new plan or adapt an existing one (preferred)".

Read word by word: `pm-mcp-clients` #1023, #1036, #1041; `plan-marshall-documentation` #299, #300, #303, #304; the specification changes of `pm-mcp-core` #1325, #1328, #1335, #1337, #1339. Code read at `6380b3b32`. **No new plan is needed:** every point fits a staged plan. The plan named is a proposal; this epic stages.

Already staged and right, nothing to do: `kit_refused` (12, 17), `disk_short` (12, 17), `reports/unread` (12, 17), the machine settings' routes (21), `credentials_file_invalid` (21), changes by commit and the usage limit of a task (4, 7, 16), the browser's own language (#1021).

## Two questions are answered: the plans still say "without an answer"

1. **D-1, a closed decision can be read** (documentation #303, `01-processes-and-transport.adoc`, route table of `GET /api/v1/decisions`). `GET` of a decision goes on answering `200`, read only: `status` `open`, `answered`, `withdrawn` or `cancelled`, its parts, options, closure reason and closing `answer`, without the `answer` link. It lasts for a plan or epic until cleanup deletes the archive, for a project workspace until the sweep (`target_not_found` after it), for an entry while it is pending (`scope_not_found` after it; a promoted decision lives below its new scope).
   - **PLAN-UI3-9**, deliverable with "The report of a closed decision opens that decision": the _Settle first_ line "is asked as D-1 … until then the page shows the question and the answer it still knows, else the id" is replaced by the rule above. The page shows question, answer, who answered and when; the id alone only after `target_not_found` or `scope_not_found`. The mock serves closed decisions; when D-1 was asked it answered `404` (not read again).
   - **The machine has no decision any more.** `/machine` left the route. Same plan: `/api/v1/machine/decisions` goes from `MockRuntimeEngine.java:3288`, and the cases in `client.test.ts:452` and `attention.test.ts:144` go with the code they hold. "the addresses of a project's, a start's and the machine's decision" in that deliverable loses the machine. `POST …/chat` below `/machine` stays refused with `act_not_available` (`ChatRegistry.java:144`).
   - Documents of the same change, still naming the machine: `doc/design/shared/reports.adoc:202`, `doc/design/terminal-client/04-console.adoc:167`.
2. **T-2, which wait is first and what a hold is** (documentation #303, `02-local-api-resources.adoc#plan-time`; the wait reasons are in core's code since #1337). Goes to **PLAN-UI3-4**, which is running; the same text is in its mailbox. Its _Settle first_ entries L3-3 and, for holds, L3-2 are settled. If it has landed without this, it goes to PLAN-UI3-8 (web) and PLAN-UI3-17 (terminal), the contract and the mock with the first of them.

## Changes to staged plans

3. **PLAN-UI3-21, `detection.reaches`** (#1036, `01-harness-detection.adoc`). `antigravity` and `codex` reach `["command"]` only; `pm-api/src/main/resources/profiles/antigravity.json:84`, `codex.json:88` and `HarnessIntegrationTableTest.java:45,47` still say `["command", "serve"]`. Core's golden table has the new value. `claude` and `opencode` keep both.
4. **PLAN-UI3-21, `unset` of a catalogue record** (#1036, `02-operator-channel.adoc:174`; documentation #303). Unsetting a member that decides about a host, at the project level, sends `expected_overrides` (each such member with the lower value the person was shown, or `null`), and `409 conflict` on a mismatch shows the new value and asks again. No code has it. Belongs to deliverable 3, contract, mock and terminal together.
5. **PLAN-UI3-21, the keys an aspect owns** (#1023, `01-commands.adoc:187`: `harnesses.*`). `AspectOwnedKeys.java:41` holds `harness.`, but the key is `harnesses.default` (core, `harness-profiles/01-profile-schema.adoc:264`): the client does not recognise it as owned by an aspect. A defect of the code, the document is right.
6. **PLAN-UI3-21, CC-004.** #1036 puts `epic-worktree`, `kit`, `harness` and `workflows validate|catalogue` on the design's list of open verbs. The finding keeps only what stands outside that list now.
7. **PLAN-UI3-12 (web) and PLAN-UI3-17 (terminal), workers at a usage limit** (documentation #303, UC-SYS-2). The system view lists workers as busy, idle **or waiting on a harness's usage limit, with its reset time**. `system.adoc#workers` knows only the first two, so the design gets the line in the same change; the words are those of `common.time.state.usage_limit`. Record and mock come from PLAN-UI3-4, deliverable 7. No plan names it for this view.
8. **PLAN-UI3-7 and PLAN-UI3-16, changes by commit** (documentation #304). A commit that is none of the plan's is refused with `target_not_found`, no longer `not_found`. That is how a client notices that a rebase replaced the chosen commit.
9. **PLAN-UI3-11 (web) and PLAN-UI3-19 (terminal), a package manager that is not supported** (core #1328, `07-catalogues.adoc#other-package-managers`). The project's onboarding says which package manager it found (pnpm, Yarn, Bun) and that it is not supported, instead of proposing commands. Neither design nor client has a word for it. _Settle first:_ read which member of the setup's state carries it; if none does, it is one more question to the contract's owner and only the text is designed.
10. **PLAN-UI3-13, the last pass.** The review's matrix (#1041) has UC-ONB-11, UC-PLN-7 and UC-PLN-8 as `not verified`: agreed, built, never walked in Chrome. Deliverable 4 looks at every view anyway: it walks these three against their use cases and writes the verdict into `doc/claude_review/use-cases/analysis.adoc`.

## Stale sentences in our own design, for the plan that holds the file

11. #1036 changed `time.adoc:35` and left the opposite standing: `time.adoc:293` ("Any other hold … once it is over nothing records it, so its time stands in 'not measured'") and `:286` ("nor of a hold that is not about changed files"). `time-places.adoc:281,292` say "waiting on runtime emission": the engine records condition holds now, a stall only where the daemon wires it (core's `owed-outside.adoc`, _The writers and the reading of the waits of a condition hold and a stall_). With point 2.

## Watches, no plan

12. **`kit`** (UC-PRJ-4, UC-PRJ-1, UC-ONB-11). #1041 raises the missing view from `minor` to `major` and #304 adds a step `kit` to the project's own flow. Use case and design are `AGREED`, the routes are named, their bodies are still specified nowhere. It stays the largest agreed piece without a plan, and it is what `kit_refused` leads to. Trigger unchanged: the bodies.
13. **`workflows validate|catalogue` and `epic-worktree`** in the terminal have no design (`doc/plans/cli-unit-validate.adoc` asks for the operator's acceptance first).

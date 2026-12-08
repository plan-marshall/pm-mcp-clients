envelope_version=1
sender_type=plan
sender_id=rb-244-cli-start-chat-dialogue
epic=ui-improvements
kind=landing
created=2026-12-07T22:43:10Z

```landing-facts
schema=landing-facts/1
plan_id=rb-244-cli-start-chat-dialogue
epic=ui-improvements
pr=#762
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## 1. Deliverables

Evidence order for each Done-when is also recorded in the **Test evidence** section of PR [#762](https://github.com/plan-marshall/pm-mcp-clients/pull/762) so it survives squash merge.

- **D1 — The start's chat runs in the shared dialogue** (`persona-implementer`, merged `c7616d31aabc9b2494cdcbac5815a2ab183c3443`):
  - **D1.1** (`met`, `order: test-first`): `StartDialogueTest` (`chatOfferingRule`, `untrustedSourceAndReplyMarkedUntrusted`, `chatAcceptsTheProposal`, `chatEmptyFirstLineLeavesAndKeepsIt`, `chatOpensAndReads`, `epicStartChatUsesSharedDialogue`) — failed at red commit `635f9996` (`.plan/local/worktrees/244-cli-start-chat-dialogue/.plan/local/marshalld/job-logs/da3d160be5bf4002b7533cb36e45c44e.log`, 8 failures), passed at `d221b234` (`.plan/local/worktrees/244-cli-start-chat-dialogue/.plan/local/marshalld/job-logs/d94df535022e400da0af2a40eb592a7c.log`, 174 tests) and `verify -Ppre-commit` on `29ee895d` (`.plan/local/worktrees/244-cli-start-chat-dialogue/.plan/local/marshalld/job-logs/75195df192be4539bfd31b515a2714a0.log`).
  - **D1.2** (`met`, `order: test-first`): `StartApiTest.entryChatTurnStopsOnInterruptWithoutNextRead` — failed at `635f9996` (`da3d160be5bf4002b7533cb36e45c44e.log`), passed at `d221b234` (`d94df535022e400da0af2a40eb592a7c.log`, 174 tests) and `29ee895d` (`75195df192be4539bfd31b515a2714a0.log`).
  - **D1.3** (`met`, `order: test-first`): `WorkActionsClientTest.reachesEntryChatRoutes` — failed at `635f9996` (`da3d160be5bf4002b7533cb36e45c44e.log`), passed at `d221b234` (`d94df535022e400da0af2a40eb592a7c.log`, 174 tests) and `29ee895d` (`75195df192be4539bfd31b515a2714a0.log`).
- **D2 — The old start-chat types and texts leave** (`persona-implementer`, merged `c7616d31aabc9b2494cdcbac5815a2ab183c3443`):
  - **D2.1** (`met`, `order: none`): `ChatDialogue.java` deleted, 0 remaining references in `pm-operator` / `pm-api`; verified at `7c4581da` (`1d030f409e7d49188e233e7dd1f0a29f.log`, 5844 tests) and `29ee895d` (`75195df192be4539bfd31b515a2714a0.log`).
  - **D2.2** (`met`, `order: none`): 7 `pm-api` chat types deleted, 0 remaining references outside kept types; verified by `-Pcoverage` at `910586b8` (`f0594d5b36264559b7b79d2bbafb4368.log`, 5844 tests, coverage met) and `verify -Ppre-commit` at `29ee895d` (`75195df192be4539bfd31b515a2714a0.log`).
  - **D2.3** (`met`, `order: none`): `StartCatalogueTest` asserts all kept `start.chat.*` keys across `en` and `de`; verified at `7c4581da`, `910586b8`, `9741c203` (`maven-2026-12-07-193942.log`, 5954 tests), and `29ee895d` (`75195df192be4539bfd31b515a2714a0.log`).
- **D3 — Evidence and documents** (`persona-module-tester`, merged `c7616d31aabc9b2494cdcbac5815a2ab183c3443`):
  - **D3.1** (`met`, `order: mutation-after`): `ChatDialogueIT.startChatInEnglishAndGerman` + `ScreenCaptureIT` (`-Dpm.screens=PLAN-244`) — failed against `origin/main` base `a02a68fe` (`.plan/local/plans/NO_PLAN/build-results/pm-operator/maven-2026-12-07-193821.log`, 1 failure at `assertStartChat:284`); passed `-Pintegration-tests` at `910586b8` (`5eccc93c40d1469fa7b1c68d9d2ab8fd.log`, 1250 tests), `ScreenCaptureIT` (`9658c1f7ae4844afa07bbc4c28040eb9.log`), `ChatDialogueIT,TuiCapabilityIT` (`1e21ef5d421b409485e1d2feef2cce1c.log`, 35 tests after `OperatorContext` UTF-8 fix `76b69282`), `verify -Ppre-commit` at `29ee895d` (`75195df192be4539bfd31b515a2714a0.log`), and remote `Integration Tests` (`629s` on `29ee895d`, merge-group run `47934694514`).
  - **D3.2** (`met`, `order: none`): `doc/design/terminal-client/18-starting.adoc` and `doc/design/web-app/chat.adoc` validated with `asciidoc validate` and `verify-links` (0 errors, 0 broken links, 0 deleted types/keys).
- **Per-head build runs**: `d221b234` (`174` tests, `d94df535022e400da0af2a40eb592a7c.log`), `7c4581da` (`5844` tests, `1d030f409e7d49188e233e7dd1f0a29f.log`), `910586b8` (`1250` ITs `5eccc93c40d1469fa7b1c68d9d2ab8fd.log`, `5844` coverage `f0594d5b36264559b7b79d2bbafb4368.log`, `5954` verify `maven-2026-12-07-182307.log`, `5954` pre-commit `maven-2026-12-07-185353.log`), `9741c203` (`5954` tests, `maven-2026-12-07-193942.log`), `bec25496` (`5954` tests, `f48bc700efd74a8197ed1a731c6df4f8.log`), `ef232c87` (`fca54b7ddce344318469aaff860763d0.log`, `7` ITs `006cdcc6d4e84171aed6997f80b1b233.log`), `76b69282` (`5954` tests `1ae33b67dbfc4f1f9844c5f3f8b11fe8.log`, `35` ITs `1e21ef5d421b409485e1d2feef2cce1c.log`), `ba83258a` (`224745fefb4348e8afd37407ae14be3b.log`), `29ee895d` (`75195df192be4539bfd31b515a2714a0.log`).

## 2. Personas and skills

- `setup`, `pr`, `reviews`, `merge`, `landing`: `plan-marshall:runbook-lane` discipline
- `self-review` (rounds 1–2) & PR comment triage: `plan-marshall:persona-code-reviewer`
- **D1**: `plan-marshall:persona-implementer`; skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing` (no skills added)
- **D2**: `plan-marshall:persona-implementer`; skills `pm-dev-java:java-core`, `pm-dev-java:junit-core` (no skills added)
- **D3**: `plan-marshall:persona-module-tester`; skills `pm-dev-java:junit-core`, `pm-dev-java:junit-integration`, `pm-dev-java-cui:cui-testing`, `pm-documents:ref-asciidoc` (no skills added)

## 3. Hypotheses

- `WorkActionsClient.chatRoutes` reaches entry chat with no further change to `WorkChatDialogue` — **refuted**: `WorkActionsClient.java:638,780` (`prefix` also needed `"entry"`) and `WorkChatDialogue.java:1005,1149,1221,1255,1338` (needed `ChatScopeKind.ENTRY`, `displaySubject`, `ProposalKind.DESCRIPTION`, `"plan".equals(kind)` version guard, `StartPrompt` overload).
- No web consumer reads `StartStateResource.chat` / `LINK_CHAT` — **confirmed**: `pm-web-app/src/lib/api/client.ts:1888-1894` (`StartState` has `entry`, `ready`, `refusal`, `adoption_failure`, `recipes` only).
- German `start.chat.*` keys mirror English one to one — **confirmed**: `pm-api/src/main/resources/messages/start.de.properties:243-256`.

## 4. Findings

- **Self-review round 1** (`6fb2b86e`): #1 D3 test-first/post-format log evidence (resolved via base `a02a68fe` fail run -> `mutation-after`); #2 Javadoc drift in `WorkActionsClient` & `WorkChatDialogue` (fixed in `9741c203`); #3 German `bei ein neuer Plan` (declined — constrained by D2 deleting `start.chat.kept` and retaining `start.chat.subject`). Round 2 (`9741c203`): `open: none`.
- **Sonar**: `bec25496` had 2 `java:S1192` findings (`AaJSFnW1FRUGlp_D2yiB` on `"entry"`, `AaJSFnbNFRUGlp_D2yiC` on `"scope"`) — fixed in `ef232c87`; `76b69282`, `fea2b43e`, and `29ee895d` all read `0` open issues, `0` hotspots, `gate_status: OK`.
- **CI**: `bec25496` and `ef232c87` failed Linux `integration-tests / test` at `ChatDialogueIT.startChatInEnglishAndGerman:284` (`du  ?` instead of `du  ›` because JLine `TerminalBuilder` in `OperatorContext.defaultTerminal` fell back to non-UTF-8 when German OS locale data was absent) — fixed in `OperatorContext.java` (`StandardCharsets.UTF_8` on `encoding`/`stdinEncoding`/`stdoutEncoding`/`stderrEncoding`) + restored `DialogueHarness` `LANG=locale` in `76b69282`; green on `76b69282`, `fea2b43e`, `29ee895d`, and merge group `47934694514`.
- **CodeRabbit PR #762**:
  - `coderabbit inline PRRT_kwDOVBOtss7A4QXO` (`WorkChatDialogue.java:321` German dative `bei ein neuer Plan`) — declined (D2 deletes `start.chat.kept` and keeps shared `start.chat.subject`; `operator.{en,de}.properties` / `control.de.properties` out of scope); replied and resolved.
  - `coderabbit outside-diff 1f750db081093fed0f1214f0` (`WorkChatDialogue.java:923` `ENTRY_CLOSED` `outcome=other`) — declined (pre-existing outside diff, matches `pm-web-app/src/lib/components/Chat.svelte:365-366` and `WorkChatDialogueTest.java:3032`, `ChatEndedEvent` carries no outcome field); replied on PR.

## 5. Reviewers

- `coderabbit` (required): **reviewed** at `76b69282` (`PRR_kwDOVBOtss8AAAABc1byjw`, `2026-12-07T21:36:15Z`, Merge Risk Low, `review_complete_after_handling: true`). Refused on quota at `19:48:23Z` (and push auto-summary at `20:40:13Z`); waited past 90m+ cooldown until `21:22:47Z`, re-triggered once, completed at `21:36:15Z`. Both findings handled; not re-triggered after subsequent `origin/main` merges (`fea2b43e`, `29ee895d`) per `review_complete_after_handling: true`.
- `sourcery` (optional): **refused** on monthly quota (10,000 lines exhausted at `2026-12-07T21:20:39Z`) after trigger at `19:48:31Z`.

## 6. Operator questions

- Question-tool call: `"marshalld has held verify -Ppre-commit (job ec077c7803b848cb8fe429deb2a11bcf) in queue for 967s with in_flight: 2 (max_slots: 2, binary_diverges: true, stale running binary). How should I proceed?"` — options: `{Run verify -Ppre-commit in_process, Wait another 300s on queued marshalld job, Upgrade/restart marshalld}` — selected: `"Wait another 300s on queued marshalld job ec077c7803b848cb8fe429deb2a11bcf"`.
- Free-text operator messages: `continue` (resume trigger).

## 7. Rule check

- `guard: none on this harness (unenforced)`.
- Compliance check over run actions:
  - Commit `9741c203` accidentally omitted the `Co-Authored-By: plan-marshall <noreply@cuioss.de>` trailer (kept without history rewrite; all other commits carry the trailer).
  - One pipe + `sed` inspection (`git show ... | sed -n '120,140p'`) and `javap ... | rg` pipes were run during Linux CI failure triage instead of dedicated file tools.
  - Otherwise kept all §1 rules: no `git grep`, no `git rebase`/`amend`/force-push, no `sleep`, clean worktree removal + `prune-local-and-remote-ref` + `switch-and-pull` before landing (`cleanup_owed=false`).
- `spec_source: ledger_worktree` (no `spec_differ` marker).
- `executor-skew`: `executor_in_worktree: absent` (`executor_reason: worktree_not_created` after worktree removal at landing; `executor_version: 0.1.2248`).

## 8. Build server

- Setup preflight: `build_server: ready`.
- Routed builds executed via `daemon_longpoll` (`marshalld`); 0 `in_process_fallback` builds used. One queued job (`ec077c7803b848cb8fe429deb2a11bcf`, queued `967s`+ at `in_flight: 2` / `max_slots: 2`) completed cleanly after operator chose wait.

## 9. Residue

- None in PLAN-244. Optional out-of-scope follow-ups noted on PR #762: German dative form after `bei` in shared `control.de.properties` / `operator.de.properties` retention messages (`PRRT_kwDOVBOtss7A4QXO`), and adding an explicit outcome field to `ChatEndedEvent` for `ENTRY_CLOSED` (`1f750db081093fed0f1214f0`).

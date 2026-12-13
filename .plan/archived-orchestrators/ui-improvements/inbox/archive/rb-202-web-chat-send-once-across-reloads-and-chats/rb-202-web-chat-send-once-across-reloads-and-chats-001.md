envelope_version=1
sender_type=plan
sender_id=rb-202-web-chat-send-once-across-reloads-and-chats
epic=ui-improvements
kind=landing
created=2026-12-01T09:12:15Z

```landing-facts
schema=landing-facts/1
plan_id=rb-202-web-chat-send-once-across-reloads-and-chats
epic=ui-improvements
pr=#658
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=2
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2210
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=5
review_body_findings_handled=5
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
```

guard: none on this harness (unenforced)

# PLAN-202 — landing

Spec read from the ledger worktree (`spec_source: ledger_worktree`, no `spec_differ`). The spec's `## Deliverables` lists two; the `## Amendment 2026-11-29` adds Deliverable 3, so three deliverables were implemented (`deliverables_total=3`). The amendment supersedes the Objective's line that the L3-1 banner stays with PLAN-192.

Follow-up: PR #662 (merged as `76782551`) carries the one fix from self-review round 2 (the `sending`-turn id guard) on top of the plan's PR #658 (`f1a08d42`).

## 1. Deliverables

### D1 — Try again on a lost reply asks again; the id is reused only for a Not-sent turn

| Done-when | Order | Verdict | Test / evidence | Commit |
|---|---|---|---|---|
| Lost reply posts the text under a new id and adds one operator turn | test-first | met | `Chat.test.ts` — asks again under a new id when Try again retries a lost reply whose operator turn holds one; red at `160f08a3` (job `9285a06b`, log `maven-2026-11-30-205702.log`) | `63642db2` |
| `retryTurn` on an accepted turn posts nothing and leaves it unchanged | test-first | met | `store.test.ts` — posts nothing and leaves the turn unchanged when Try again names an accepted turn; same red run | `63642db2` |
| Try again on a Not-sent turn during another send posts nothing; `sending` stays true | test-first | met | `store.test.ts` — starts no second POST while a send is in flight and keeps sending true until it ends; same red run | `63642db2` |
| `chat.adoc:102` states what Try again does | none | met | `chat.adoc:102` | `63642db2` (`4dc66a97` refines the wording) |

### D2 — A Not-sent turn survives a reload and a chat change

| Done-when | Order | Verdict | Test / evidence | Commit |
|---|---|---|---|---|
| Reload restores the Not-sent turn; unchanged Send posts the first id | test-first | met | `store.test.ts` — restores a Not-sent turn and its id after a reload so the unchanged draft sends once; red at `160f08a3` | `63642db2` |
| A reset to another chat keeps the turn, its text and id, and the draft | test-first | met | `store.test.ts` — keeps a Not-sent turn and the draft when a reset brings a snapshot of another chat; id assertion added red-first at `118831c1` (log `maven-2026-11-30-213059.log`) | `63642db2` |
| A POST failing after a reset ends as one Not-sent turn, draft restored | test-first | met | `store.test.ts` — ends a send that fails after a reset to another chat as one Not-sent turn and restores the draft; id assertion added at `118831c1` | `63642db2` |
| Browser check (de/en × dark/light × 1440×900/390×844) | mutation-after | **NOT MET** | blocker, §9 | — |

### D3 — Every failed act says what failed (amendment)

| Done-when | Order | Verdict | Test / evidence | Commit |
|---|---|---|---|---|
| Failed accept shows the act line and not the older-turns error (`hasOlder` false and true) | test-first | met | `Chat.test.ts` — shows the failed act line after an accept refusal and not the older-turns error (both cases); red at `160f08a3` | `63642db2` |
| A 409 without a finding key leaves a failure naming the act | test-first | met | `store.test.ts` — records the act on a 409 accept refusal that carries no finding key; red at `160f08a3` | `63642db2` |
| `chat.adoc` names the failure line and its keys | none | met | `chat.adoc:112`; `control.chat.failed.*` in `control.{en,de}.properties` | `63642db2` |

Review-fix red runs (not Done-whens): `118831c1` (2 failed, stale act line, log `maven-2026-11-30-213059.log`), `4dbe1ac7` (5 failed, CodeRabbit findings, log `maven-2026-12-01-005145.log`), `4ddb454c` (2 failed, CodeRabbit follow-ups, log `maven-2026-12-01-020003.log`). Every pushed head carried a test run (whole-tree `package` or `verify -pl pm-web-app`).

## 2. Personas and skills

- Implementation: `persona-implementer` for D1, D2, D3. Self-review: `persona-code-reviewer`.
- Per deliverable, the declared domain skills: `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`.
- skills added: `svelte-core-bestpractices`, `modern-web-guidance`, reason: operator standing rule 2026-11-29.
- Modern Web Guidance: `accessible-error-announcement` — applied; the act-failure line is one `role="status"` polite region above the turns rather than a live region per message. `forms` was checked and not applied (no form changed).

## 3. Hypotheses

- `retryLostReply` re-posted an accepted id and otherwise sent the text — confirmed at `Chat.svelte:376-391` before the fix.
- `retryByClientTurnId` checked no delivery — confirmed at `store.ts` (pre-fix) and fixed; the guard is now `targetTurn?.delivery !== 'not_sent'`.
- `send` reused an id only for an in-memory Not-sent turn — confirmed (pre-fix `store.ts` send).
- the stored draft was `{chatId,text}` — confirmed; it now also carries `clientTurnId`.
- a snapshot of another chat merged `[]` and cleared the draft — confirmed; now `pendingOperatorTurns` is merged and an owned draft is kept.
- the failure path restored the draft only when `draftOwner === draftVersion` — confirmed; the restore now also stores the turn id.
- HYPOTHESIS: the mock offers a send failure on demand — **confirmed**: `POST /mock/inject` arms it (`ChatRegistry.java:751-773`) and the next chat request answers the error (`ChatRegistry.java:788-793`); the body names `failure`, `status`, `code` (`StateDefinition.java:80-116`).

## 4. Findings

- Self-review round 1 (code-reviewer subagent): (5-1) the act line went stale when an already-queued refusal cleared — fixed red-first at `118831c1`/`1fcaf369`; (5-2) `setDraft` dropped the stored turn id — fixed at `4dc66a97`; (5-3) the restored turn's `at` is the reload time — accepted (the spec stores only the id); (5-4) the "new identifier" wording was not absolute — doc/comment refined at `1fcaf369`; D2.2/D2.3 now assert the id survives.
- CodeRabbit: 5 findings on the first review (4 inline + 1 outside-diff) and 2 follow-ups on the fix commit — all fixed: restored-turn chat binding, cross-chat accepted turn, snapshot-vs-failure clock, clearance scoped to its Accept, id persisted when the draft returns, `failureSeq` on the clearance revision, early-edit id persisted. Commits `4dc66a97`, `824dd849`, `127df452`.
- Sourcery: refused on quota (optional reviewer).
- Self-review round 2 (at the merged tree): found one new, low-severity defect — `storedIdForDraftText` matched a `sending` turn, so an in-flight text edited back to itself could be persisted with its id and return as "Not sent" after a reload beside the delivered turn. Fixed in the follow-up PR #662 (`2d8a397b`, red test `21ddafe7`); merged as `76782551`. No other open item, and no round-1 finding regressed.

## 5. Reviewers

- `coderabbit` (required): reviewed at `1fcaf369` (COMMENTED) and at `4dc66a97` with the `final_review_risk_coverage` marker naming `4dc66a97` as covered. `review_complete_after_handling` + `quota_limited`; the done exemption applies once its findings are handled, which they are. No re-trigger was needed; all threads are resolved and all five body findings carry a disposition (`all_handled`).
- `sourcery` (optional): refused on quota at 23:45Z (250k diff chars over 7 days; next request in 2 days 13 hours). No review; optional, so it does not gate.

## 6. Operator questions

1. "The build daemon accepted job 362409f1… but has held it in `queued` for ~42 minutes (`waiting_on` empty, no job log)… How should I proceed?" — options {Run builds in-process, Keep waiting on the daemon, Stop; I inspect the daemon}; selected **"Keep waiting on the daemon"**. The job later ran (4060 s queued) and failed on the intended red tests.
2. "D2's browser Done-when cannot be exercised as written… How should I proceed?" — options {Report it and continue, Stop before the PR, Wire Chat.svelte in (rule bend)}; selected **"Report it and continue"**.
3. "Self-review round 2 … found N-1 … How should I proceed?" — options {Open a follow-up PR now, Report it as residue}; selected **option 1 with free text "use skip-bot-review as pr label"**. The follow-up PR #662 carries that label; CodeRabbit and Sourcery were skipped by it.

No other operator messages. The only free text was the label instruction in answer 3 ("use skip-bot-review as pr label").

## 7. Rule check

- guard: none on this harness (unenforced).
- My own action against the shell rule: one `rg` search through the shell (`rg -n "export (function|const) t" pm-web-app/src/lib/i18n`) before switching to the Grep tool. Reported as a rule break.
- I read the `modern-web-guidance retrieve` output at a `/var/folders/…` path because the tool wrote it there and the skill instructed reading it; it holds no credentials or configuration.
- `lsof` (port checks) and `date` were used; no `cat`, `ls`, `find`, `head`, `sed`, no `python3 -c`, no `sleep`, no redirects; repository edits only in the worktree; temp files only under `.plan/temp/`.
- `pm-mock-runtime/start.sh` and `pm-web-app/start.sh` invoke `./mvnw`/npm internally; I did not call the wrapper directly. Every build I ran went through the build skill.
- executor-skew: `match` (executor 0.1.2210, lane 0.1.2210).
- No restarts, killed sub-agents or re-dispatches other than the two self-review rounds.

## 8. Build server

- Setup preflight: `ready`.
- Every build was routed (`mechanism: daemon_longpoll`): 19 green, 7 red on intended test failures, 1 `indeterminate` (a scoped `package -pl pm-web-app` that passed but carries no Surefire summary), 1 bound expiry.
- Follow-up PR #662: 1 red (the new test at `21ddafe7`), then green `verify -pl pm-web-app` at `2d8a397b`, full `verify` at `2d8a397b` and `verify -pl pm-web-app` at the merged `f234cca9`; all routed.
- One CI rerun: `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort` in `pm-api` (untouched by the branch; generator seed `656667277686041766L`) failed once on the `d3b2cc2a` head and passed on the rerun.
- Bound expiry: job `eba05e8b` (whole-tree `package`) was killed at 1535 s (`timeout_source: learned`); re-run with `--timeout 2400` → success in 953 s.
- Queue wait: job `362409f1` waited 4060 s before it ran, per the operator's decision.
- Fallbacks: none (`degraded`/launch-fault retries: none).
- One `runtime_stamp_reason`: none (`plugin_version` is `unknown`, the resolve result's own value).

## 9. Residue

- **D2's browser Done-when is not met.** `Chat.svelte` is not hosted by the running app: plan and epic chat render `ChatPanel.svelte` via `WorkControlPanel`, and `Chat.svelte` appears only in `src/lib/dev/ChatFixture.svelte` with an inert store. The spec's Dependencies say PLAN-192 (staged, not landed) hosts `Chat`. The mock and app were started on 22020/22021, the MCP browser paired, and both were stopped; no screenshot matrix was produced. The operator chose to report and continue.
- Local branch `test/202-web-chat-red-evidence` (at `160f08a3`) remains: the merge queue squashed the PR, so it is not an ancestor of `main` and `git branch -d` refuses; `-D` is forbidden. It is a local-only ref.
- Follow-up PR #662 (merged as `76782551`) fixes the round-2 defect. It carries the operator-selected `skip-bot-review` label, so no review bot saw it; the operator instructed that label.
- The spec's `## Deliverables`/resolve count (2) and the amendment's Deliverable 3 (3) disagree; D3 was implemented and is reported as the third deliverable.

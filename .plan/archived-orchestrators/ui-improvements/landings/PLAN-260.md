# Landing Analysis: PLAN-260 — The chat about ended work is the shared Chat, with a working composer and its follow-up

epic: ui-improvements
workstream: WS-07
pr: #824 (merge commit `9bdd56e99956e2927082af8a61d7cfb1a2a32297`, merged 2026-12-12T20:32:35Z)

> Landing record for PLAN-260, a runbook-lane plan (`rb-260-ended-work-chat-composer-works`). One landing message was drained (`-001`, written after the merge). The lane reports `deliverables_done=3` of 4. Written after the claims below were checked against git, the PR and Sonar.

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1. The store separates reading the record from acting in the chat | shipped-as-specified | The `archive` guards are removed from retry, send, edit, stop, accept, reject and end in `pm-web-app/src/lib/chat/store.ts`; only `openNew` keeps its refusal (`:1269`). `store.test.ts:2299-2470` has a case per act that fails if its guard is restored. The test "posts every act to the chat routes" filters to POST, so it does not show the spec's "no request to a path other than the chat routes": accept first reads `GET /api/v1/plans/{id}/process` (`store.ts:1451`, re-read). No write leaves the chat routes. |
| D2. The ended panel draws the shared Chat | shipped, two of its tests are vacuous | `WorkControlPanel.svelte` mounts `Chat` for an ended plan and an ended epic; `WorkControlPanel.test.ts:1323` (transcript, send, streamed reply) and `PlanView.test.ts:4994,5043` fail at the base. `WorkControlPanel.test.ts:1527` ("reads the chat of an ended epic by the epic") asserts only the GET path the base's `getEndedChat` issued as well; `EpicView.test.ts:1784` and `:1830` wait on `testid="chat"`, which the live chat the epic docks while running already carries, so those two lines stay green with the ended Chat removed. |
| D3. The follow-up opens the start and the chat goes on | shipped-modified | The accept test asserts the turn id, the folded notice, `onChanged` once, the transcript kept, an enabled composer; it is red at base. It does not assert that the card is gone, and the composer check holds whenever nothing is sending. The Done-when's literal "`acceptFollowUp` was called with the turn id" cannot be met by any implementation of D2 (the shared store posts through the chat route and never calls `apiClient.acceptFollowUp`). The lane names a different clause as the unmet one; its count of 3 is right. |
| D4. The place is checked in the browser and in the mock | shipped, run evidence not shown | `pm-web-e2e/tests/chat.spec.js` adds two cases through one helper (the spec said one) with auto-waiting expects, no timer wait. The mock scenario `fully-onboarded.json` gains an ended epic (`relay-legacy-epic`) and changes `docs-typo`'s process; at the base the scenario had no ended epic, so this is more than the spec's "one additive state" and not on its Expected Surface. The e2e run, the 24 screenshots and the 323 passed are not shown by reading. |

## Three-Layer Analysis

One read-only leaf (`execution-context-level-3`) read the landing by reading only (no build, no test run, no write). The orchestrator re-read the points named below.

- **Dispatch:** one read-only leaf per landing. Reason: the merge is a 14-file, +960/-245 change across a store, three views and a mock scenario.
- **Verdict:** layer 1 findings (1 major, 4 minors); layer 2 findings (1 major, 8 minors); layer 3 findings (1 major, 9 minors), no blocker; not shown by reading: the real runtime's acceptance of a turn on ended routes, the e2e and the screenshots.
- **Re-read by the orchestrator at file:line:** `chat.adoc:38-41` (the placement rule), `WorkControlPanel.svelte:121,778,797,815,853,1270-1273` (`chatNoticeIsInfo` is only ever assigned `false`), `store.ts:1449-1453`, `WorkControlPanel.test.ts:1527`, `EpicView.test.ts:1780-1786,1828-1832`, `Chat.svelte:26,52,484` (`opener` defaults to `null`, and `opener?.focus()` is the only use), `components-chat.adoc:32` (the `Chat` props are named). **Unverified leads (not re-read):** that the live chat is mounted before `scope.ended` is delivered in the two EpicView tests (the comment at `EpicView.test.ts:1780` says the ended chat "replaces the live one", which supports it), who sets `opener` for the `?chat=open` path, the `ProposalCard` reject wording against `chat.adoc:148`, the `ensureChatOpen` second-chat path, the mock JSON's consistency, and the leaf's other `checked` points.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | The spec's account of the base holds (ended branch drew `ChatPanel` with `turns={[]}`, `getEndedChat`, `acceptFollowUp`) | checked | confirms | `WorkControlPanel.svelte:1240` at `eeff0250` |
| L1-2 | D1 says to name the option for what it means, but its own Done-when needs the store tests red at `8db5a475`, which only the old key `archive` achieves; the two clauses cannot both hold | checked | refutes | `store.ts:310` |
| L1-3 | D3's literal "`acceptFollowUp` was called with the turn id" cannot hold while D2 removes the old read | checked | refutes | `WorkControlPanel.svelte:1240` |
| L1-4 | D4 assumed an ended epic in `fully-onboarded`; none existed, and `docs-typo`'s process said running while its actions said ended | checked | refutes | `fully-onboarded.json:2267` |
| L1-5 | The spec places the ended card in `EpicView.svelte:158-161,229-235`, but `WorkControlPanel` drew it; the `EpicView.svelte` diff is comment rewording only | checked | refutes | `EpicView.svelte:158` |
| L1-6 | The Standing Constraints are respected (`PlanView.svelte`, `api/client.ts`, `ChatPanel*`, `DecisionView*`, `StartView*` untouched); the constraint left two stale comments at `PlanView.svelte:206,349` | checked | confirms | `PlanView.svelte:206,349` |
| L1-7 | The hypothesis "the real runtime accepts a turn on an ended route" was confirmed from mock files only | not_shown_by_reading | none | `doc/design/web-app/chat.adoc:34` |

**Layer 1 verdict:** findings — 1 major (L1-4), 4 minors; not shown by reading — 1. No claim label of the spec is contradicted, so no `corpus set-verdict` call.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | `store.ts:1008,1362,1443,1462` | `store.test.ts:2299-2470` | two existing tests rewritten (`:1548-1554`, `:1961-1964`: five archive-refusal assertions lost) but not named as changed; the path rule is not shown (above) | checked |
| D2 | `WorkControlPanel.svelte`, `Chat.svelte` | `WorkControlPanel.test.ts:1323`, `EpicView.test.ts:1524`, `PlanView.test.ts:4994,5043` | `:1527`, `EpicView.test.ts:1784,1830` cannot fail for the change | checked |
| D3 | `Chat.svelte`, `ProposalCard.svelte` | `WorkControlPanel.test.ts:1382,1493` (the mutation `failureText` → `''` turns the refusal test red) | the "card gone" assertion of the old test was dropped; `proposalAcceptLabel` is redundant (`ProposalCard` already uses `control.chat.follow_up.start`; the two texts are identical in en and de) | checked |
| D4 | `chat.spec.js:31`, `fully-onboarded.json:591,2267` | the e2e (run not shown) | `ChatTranscript.svelte` and `ProposalCard.svelte` are on no deliverable's surface; `PlanView.test.ts` is outside the named test files | checked |

**Layer 2 verdict:** findings — 1 major (the two EpicView assertions that cannot fail), 8 minors.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `WorkControlPanel.svelte:1240` against `chat.adoc:38-41` | the ended chat is mounted inline in the object's panel | the design says a chat is a side column "never a panel above or inside" the object; the code now disagrees. The lane names it too. It is an operator decision (amend the design, or move the ended chat into the column) | major |
| L3-2 | `WorkControlPanel.svelte:121,1270-1273` | any follow-up notice | `chatNoticeIsInfo` is only assigned `false`, so the `work-control__notice` class and the `role="status"` branch are dead | minor |
| L3-3 | `api/client.ts:3435` | none (no production caller) | `getEndedChat`, `acceptFollowUp`, `endedChatPath`, `normaliseFollowUp` are exercised only by their own tests; deliberate under the constraint not to touch `api/client.ts`, dead until PLAN-193 D4 | minor |
| L3-4 | `Chat.svelte:484` | the chat is opened by `?chat=open`, not by an act | `opener` stays `null`, so Escape or Hide focuses nothing and focus lands on the body; the focus-return test (`WorkControlPanel.test.ts:1433`) covers the act-opened path only | minor |
| L3-5 | `ProposalCard.svelte:85` | the ended mount's discard of a follow-up | the design names _Reject_ (`chat.adoc:148`), the mount passes `start.decomposition.discard` (German "Verwirf die Änderung"); the discard now POSTs `proposal/reject`, where the old card's reject only closed the panel | minor |
| L3-6 | `components-chat.adoc:58` | the design page | `ProposalCard`'s and `ChatTranscript`'s props still omit `acceptLabel`, `rejectLabel`, `followUpProject` | minor |
| L3-7 | `Chat.svelte:669` | a refused accept | announced as `role="status"` where the old card used `role="alert"`; follows the shared failure line; the lane states it | minor |
| L3-8 | `Chat.test.ts:298` | `format:check` | the `it(` body is on one line; `Chat.svelte` also writes `followUpProject={followUpProject}` and `opener={opener}` where the shorthand is the norm; the JSDoc of the `archive` option is written twice with different endings (`store.ts:47,310`) | minor |
| L3-9 | `store.ts:814,929` | a chat in state `ended` plus a send; an ended subject with no chat | `ensureChatOpen` could open a second chat on an ended subject; `connect()` now POSTs `…/chat` when the read is a 404: neither is shown against the real runtime | minor (not shown by reading) |

**Layer 3 not shown by reading:** L3-9; that the real runtime opens a chat for ended work; the rendered result at 1440/1024/390, `en`/`de`, light/dark; the 323-passed e2e; the build and test runs.

**Layer 3 verdict:** findings — 9 (1 major, 8 minor), no blocker; not shown by reading — 1.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Web Standards | no `innerHTML` / `{@html}` with untrusted text | conforms | the transcript and the notice render through `{expression}` |
| CLAUDE.md Web Standards | no arbitrary timer wait in a test | conforms | unit tests use `findBy*`, `waitFor` and a captured emitter; the e2e uses auto-waiting expects |
| CLAUDE.md Web Standards | ES modules, flat ESLint, npm scripts stay | conforms | no config or `package.json` change |
| CLAUDE.md Dependencies | no dependency, no `pm-api` edit | conforms | 14 files, none a POM or `pm-api` |
| Spec Standing Constraints | files not to touch | conforms | none of them in `git show --stat 9bdd56e9` |
| Spec Standing Constraints | no contract invented | conforms | accept uses the existing `POST …/chat/proposal/accept` with `{ turn_id }` |
| jest-testing review rules | a test must be able to fail for the defect it is named for | deviates | `WorkControlPanel.test.ts:1527`; `EpicView.test.ts:1784,1830` |
| ref-code-quality review rules | a user-facing statement must not drift from its governing document | deviates | the placement against `chat.adoc:40`; `components-chat.adoc:58`; the reject wording; the dead `chatNoticeIsInfo` branch |

## Minors kept here (no deliverable)

Under the `default` plan profile the minors and infos stay in this record: L1-2 to L1-6, L2 minors, L3-2 to L3-9. They are carried, not chased.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L3-2 dead `chatNoticeIsInfo` branch | minor | `WorkControlPanel.svelte:121,1270-1273` |
| L3-3 dead `getEndedChat` / `acceptFollowUp` | minor | `api/client.ts:3435` |
| L3-4 focus does not return when opened by `?chat=open` | minor | `Chat.svelte:484` |
| L3-5 reject wording and an added request | minor | `ProposalCard.svelte:85` |
| L3-6 design page omits three props | minor | `components-chat.adoc:58` |
| L3-8 collapsed `it(` line, shorthand, doubled JSDoc | minor | `Chat.test.ts:298`, `store.ts:47,310` |
| L1-6 stale "follow-up card" comments | minor | `PlanView.svelte:206,349` |
| L2 two tests rewritten without being named | minor | `store.test.ts:1548-1554,1961-1964` |

## Metrics and Anomalies

- Tokens: `unknown` (not measured on this harness; an unobserved fact, not a zero). `plugin_version` is `unknown` too.
- Duration: PR created 2026-12-12T17:18:37Z, merged 20:32:35Z, landing message 20:39:06Z.
- Anomalies: the final message is `complete: false` (missing `total_tokens`, `plugin_version`); a self-review round ran out of budget (`self-review:budget-exhausted`); three self-review rounds ran; CodeRabbit refused on quota at 17:18 and the lane waited 90 minutes before the re-trigger; three declared domain skills were not loaded as standards; 21 builds, all routed through the build server.

## Routing and Merge Behavior

- Review: CodeRabbit reviewed `c776cef1` with two inline findings and one outside the diff; two were fixed in `41e959cc`, one inline was not applied with a stated reason; both threads replied to and resolved. Sourcery refused (monthly cap). Re-read: `review-gate --pr-number 824` returns `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, matching the landing. The review gate's parser did not count the one outside-diff block (the lane says so; the finding was fixed regardless). `review_body_findings_handled: 0` is **not re-verified**.
- CI/merge: merged through the queue at `9bdd56e9`; the first e2e run caught a seed gap that was fixed before the merge.
- Sonar: landing says `sonar_open_new_issues=0`, gate `ok`. Re-read through the Sonar tools: the quality gate of pull request 824 is OK (ratings 1, coverage 80.0, duplication 0.0, hotspots reviewed 100 %) and the issue search returns no issue. **Zero open new-code issues.**
- Surface collision: none. The plan edited `WorkControlPanel`, `EpicView` and `chat/store.ts`, which PLAN-193 also draws (declared by the spec); PLAN-193 stays parked in `ui-improvements-2` and must re-read these three at its own head.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped (`824`)
- [x] row `landing` stamped
- [x] row `plan_marshall_plan_id` stamped from the sender `rb-260-ended-work-chat-composer-works`
- [x] epic.md narrative reconciled; the residue goes to the register of `ui-improvements-2`
- [x] the incomplete landing message recorded: `complete: false` (`total_tokens`, `plugin_version`)
- [x] the landing message archived, then the pair archived with `archive-plan`
- [x] resume anchor updated, `queue-view.md` regenerated, ledger committed

## Follow-Ups

Routed under the `default` plan profile: nothing is staged, nothing is added to a staged spec without the operator's word.

1. **The ended chat's placement against the design** (L3-1): an operator decision in group A of the register of `ui-improvements-2` (amend `chat.adoc` to allow the ended chat inside the panel, or move it to the side column). PLAN-193 D4 (the two new places and the end of `ChatPanel`) depends on the same decision.
2. **Small residue that fits the shape of PLAN-261** (dead `chatNoticeIsInfo` branch, the two vacuous assertions at `WorkControlPanel.test.ts:1527` and `EpicView.test.ts:1784,1830`, `Chat.test.ts:298`, the doubled JSDoc, `components-chat.adoc:58`, the stale comments at `PlanView.svelte:206,349`): recorded in the register (group B and E). Folding it into PLAN-261 would be a sixth deliverable or a widening of its D3; it is put to the operator, not decided here.
3. **Dead until PLAN-193 D4**: `getEndedChat` and `acceptFollowUp` in `api/client.ts` (L3-3): carried in the register with PLAN-193.
4. **Not shown against the real runtime**: that an ended subject's chat takes a turn and opens through `POST …/chat`, and a second chat on an ended subject (L3-9): group C, closes with a `pm-e2e` check or the engine's answer to the follow-up question of the core inbox item.
5. **Design record and wording**: `components-chat.adoc:58`, the reject label against `chat.adoc:148`, the focus return of `?chat=open`: group B.

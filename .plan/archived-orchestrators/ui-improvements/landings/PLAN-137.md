# Landing Analysis: PLAN-137 — the start's and the decision's chat in their side columns (D1-start, D3)

epic: ui-improvements
workstream: WS-07
pr: #744 (merge commit `2e3451d08abd180e5b7bfe907817cb3dad28b0c4`, merged 2026-12-06T22:39:49Z, branch `feature/137-web-chat-places`)

> Landing record for one shipped plan. Runbook lane (sender `rb-137-web-chat-places`, message `rb-137-web-chat-places-001.md`, created 2026-12-06T22:42:01Z, drained 2026-12-06 in the round "analyze, land and emit"). Written by the `analyze` verb after verifying claims against ground truth (the PR through `ci pr view`, the review numbers through `runbook_lane review-gate`, the merged code through `git show 2e3451d0:`). The lane's own facts are leads, not facts: the progress file, `guard.log` and the transcript under `.plan/temp/` were NOT opened (the leaf is barred from `.plan/` and the orchestrator did not need them for the points below).

## Deliverable Fidelity vs Spec

The binding spec is the Emit note of 2026-12-06 in `plans/PLAN-137-web-chat-places.md`: two live deliverables, D1-start and D3; D1's project-setup half, D2, D4 and D5 are PLAN-193's and were not to be done.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1-start: the start's chat in `WizardPage`'s side column | shipped as specified | `StartView.svelte` docks `Chat` in the wizard's `side` from `chat=open` (`:206-224`, latch and offering rule `:215-229`), hides by replacing the address; `StartView.scenarios.test.ts` asserts the side column, the hide, the offering rule, a recipe without chat, an untrusted source marked apart from one written by others, and the stored description. Of the test claims, the role routing ("refine"/"decompose") asserts the stub's own text and the untrusted-source test passes at base (L2-4, L2-5) |
| D3: the decision chat in `TriagePage`'s side column | shipped; one defect in the own-answer path (L3-1) | `DecisionView.svelte` hosts `Chat` for plan and workspace decisions, the hold derives from `chatHold`/`answersHeld` (`:1184`); `DecisionView.test.ts` asserts answers enabled while idle, held with the line while a reply is written and while a proposal waits, and enabled after; the waiver, epic and machine decisions show no chat. "Answering ends the chat" is satisfied by the event path only (L2-1) |
| Out of scope (PLAN-193): project-setup half of D1, D2, D4, D5, deletion of `ChatPanel` and the old chat client | not done, as the Emit note requires | `ChatPanel.svelte`, `client.ts` and `pm-web-e2e/tests/chat.spec.js` are not in the diff stat of `2e3451d0` (6 files, +1397 −842) |

The lane reports `deliverables_done=2` of 2 live; by reading both are met against their stated Done-when, with one defect (L3-1) and several coverage gaps (L2). What only a run shows (the 5905 tests, the failing-at-base runs, Sonar 0) is `not shown by reading`.

## Three-Layer Analysis

One read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`, dispatched for the reason the rule gives: reading 1.4k changed lines of merged Svelte is the depth the Dispatch Decision Rule exists for; one leaf per landing) over `2e3451d0^..2e3451d0`; the orchestrator re-read every `checked` point recorded below at its `file:line` at `2e3451d0`: `DecisionView.svelte:884-926` (the answered handler computes `own` and then calls `endChatOf` on `chatTarget?.id === id`, not gated on `own`), `:733-741` (`endChatOf` tests `ownsChatOf` only), `:1172-1174` (`ownsChatOf`), `:1326-1336` (`submitDecision` hides the chat and keeps the store), `:1388` (`hideDecisionChat` is `setChatOpen(false)`), `:255-276` (`chatTarget` derives from the envelope, not from `chat=open`), `:1630-1648` (`selectDecision` carries `turn` to a sibling), `StartView.svelte:205-240` (the latch and the reset), `:845-882` (`endLiveChat`, `create`, `abandon`), `DecisionView.test.ts:1913-1952` (the own-answer test), and by `grep` of both StartView test files that no test asserts the chat-end request on create or abandon. A point the orchestrator could not re-read stays `not_shown_by_reading`. By reading: no build, no test run, no write.

- **Dispatch:** one read-only leaf per landing — reason: the landing is a 6-file, 1.4k-line web diff whose defects live in event ordering and test strength, which only a read of the merged code shows.
- **Verdict:** layer 1 findings (minor); layer 2 findings (eight minors); layer 3 findings (**one defect, L3-1**, and two minors); no blocker. The code is safe to leave on `main`.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (minor) | The Expected Surface lists `client.test.ts` and `chat.spec.js` while the old-client deletion is PLAN-193's D5, so the surface asks for tests of methods the plan may not remove; the lane touched neither and the PR does not say which reading it took | checked | confirms | `plans/PLAN-137-web-chat-places.md` Emit note, surface paragraph |
| L1-2 (info) | "workspace scope (envelope `project`)" hides that the key is `scope=setup` together with `project`; the code needs both (`DecisionView.svelte:1466`) | checked | confirms | spec D3 What |
| L1-3 (info) | "NOT for a recipe" has two readings (the entry kind, the wizard step); the code reads the runtime's `chat_available` on the entry (`StartView.svelte:215-216`) | checked | confirms | spec D1 What |

**Layer 1 verdict:** findings — 3 (one minor, two info); none blocks. No layer-1 verdict is persisted: the findings name no claim of a staged spec in this epic's corpus.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1-start | `StartView.svelte:206-232,353-388` | the side-column, offering, recipe and stored-description tests of `StartView.scenarios.test.ts` | none; `SourceList.svelte` gains only the hidden-reply `CountBadge` | checked |
| D3 | `DecisionView.svelte:278-376,1184,2249-2285` | the hold tests (idle, writing, proposal waiting, after reject), the waiver/epic/machine no-chat test | none | checked |

- **L2-1 (minor):** `DecisionView.test.ts:1913` "ends the chat when the decision is answered" cannot fail on the local-answer path: it emits `decision.answered` with no `request_id` right after the click, so the answered-elsewhere path (`DecisionView.svelte:923-926`) closes the chat; removing `if (ownsChatOf(dec.id)) hideDecisionChat()` at `:1333` leaves it green, and it never asserts that no "answered elsewhere" line appears for the operator's own answer — which is how L3-1 went unseen.
- **L2-2 (minor):** the answered-elsewhere coverage fell from three plus three table rows to one plus one: the `web` channel, the no-channel form (`decision.chat.answered`) and the closed-answered outcome have no test left although `answeredElsewhereNotice` (`:712-725`) branches on them.
- **L2-3 (minor):** the revision guard in `takeProposedAnswer` (`openedRevision`, `:1488`) is practically unreachable (a revision already retires the chat, `applyRevision`), and the old test "applies nothing of a proposed answer that belongs to an earlier revision" was removed; the PR sentence "An answer to an earlier revision applies nothing" rests on the retire path.
- **L2-4 (minor):** the "refine for a plan / decompose for an epic" tests assert the role text the stub chat resource serves; role routing is the runtime's, so they cannot fail on any client behaviour.
- **L2-5 (info):** "keeps an untrusted source marked apart from one written by others" passes at base (`SourceList.svelte` is untouched for trust): a characterisation, not a failing-at-base test. It does hold the Done-when clause that `third_party` stays apart from `untrusted`.
- **L2-6 (minor):** `endLiveChat` (`StartView.svelte:845-858`) is new logic — `create()` and `abandon()` end the live chat before they act and `create()` gains a busy guard — and no test in `StartView.scenarios.test.ts` or `StartView.test.ts` asserts the end request on either (the abandon tests assert the `abandon` act only).
- **L2-7 (minor):** the decomposition `onChat` is kept as `setChatOpen(true)` and the PR says so, as the spec allows; no test covers it, and where the runtime reports `chat_available=false` it docks nothing — the button that does nothing the PR says it avoids (`StartView.svelte:1267`, `:215-216`).
- **L2-8 (minor):** no browser test of the start or decision chat exists (`pm-web-e2e/tests/chat.spec.js` untouched); the PR discloses it ("belongs to D5"), and the Done-whens are unit-level.
- Info: the lane's claim (b) holds (`chatGeneration`/`refreshChat` are gone and `StartView.test.ts:472` asserts `getEntry` is not called on `chat.ended`); the PR body and the lane message give different test counts (5850 and 5905), not reconciled; the failing-at-base runs, the self-review budget, the unused guide and the force-with-lease are process facts not readable from the code.

**Layer 2 verdict:** findings — 8 (seven minors, one info).

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `DecisionView.svelte:923-926` (handler), `:733-741` (`endChatOf`), `:1326-1336` (own answer) | the operator answers a decision from the web with its chat docked and idle (the answers are now enabled in that state; before PLAN-137 they were disabled while a chat was open): `submitDecision` hides the chat but keeps the store, so `ownsChatOf` stays true; when the `decision.answered` event carrying this client's `request_id` arrives, the handler computes `own` but calls `endChatOf` on `chatTarget?.id === id` without it | the decision column prepends a notice in the answered-elsewhere wording ("dec-101 was answered in the web app (device); the chat has ended" or `decision.chat.answered`) for the operator's own answer. The chat is already hidden; the line is misleading text, no data loss. The event can race the reload that retires the store, so the notice is not certain on every run | major by the leaf's grading, low harm (text only) |
| L3-2 | `StartView.svelte:215-229` | a chat opened on the sources step stays docked on the recipe and parameters steps, where the runtime withholds the offering (`chatKeptDocked` docks regardless of `chat_available`) | contradicts "NOT for a recipe" if that means the wizard step; matches the PR and a test ("keeps a chat that is open docked when the wizard moves past the sources step") | minor |
| L3-3 | `DecisionView.svelte:1630-1648` | `selectDecision` moves to a sibling decision while `chat=open` | the previous decision's `turn` anchor is carried to the sibling's address (`chatTurn`) and passed to `connect({turnId})` for a chat it does not belong to | minor |

**Layer 3 not shown by reading:** (a) `takeProposedAnswer` always answers part 0 (`DecisionView.svelte:1478-1501`; the old code picked the part from `applies`): right only if the wire names no part, which is not readable here; (b) the `$effect` that subscribes reads and writes the same `$state` inside the synchronous store callback (`:301-355`), converging by guards, `untrack` being the safe form — convergence is read, not run; (c) a reply whose stream dies leaves a turn at `streaming` and holds the answers until a completed event, which depends on `ChatStore`, not traced; (d) `startFreshChat` after a hide and a second open waits for the next store emission, a `ChatStore` detail not read; (e) the CodeRabbit follow-up on the thread at `StartView.svelte:238` (2026-12-06T22:12:00Z, review of `72488e86`: "I'm not marking the finding as addressed yet" — the latch statement may run before the reset when an available entry loads with `chat=open`) is an unverified lead from third-party text: the thread shows `resolved: true`, the latch (`:215-217`) and the reset (`:225-228`) both assign `chatKeptDocked`, and the legacy-mode statement order is Svelte's, not read or run here. It is recorded for the plan that next touches the latch.

**Layer 3 verdict:** findings — 3 (L3-1 major by effect-light, two minors); not shown by reading — 5.

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| `CLAUDE.md` § Web Standards | ES modules only | conforms | only `import`/`export` in the six files |
| `CLAUDE.md` § Web Standards | no `innerHTML`/`{@html}` with model-written text | conforms | none added; transcript and notices render through text sinks (`DecisionView.svelte:2306-2320`) |
| `CLAUDE.md` § Web Standards | no arbitrary timer wait in a test | conforms | the three test diffs hold no `waitForTimeout` and no `setTimeout`; they wait on `findBy*`/`waitFor`/events |
| `CLAUDE.md` § Dependencies | no new dependency or plugin | conforms | no `package.json` or POM in the diff |
| `CLAUDE.md` § Web Standards | every new web text through the catalogue in en and de | not shown by reading | the diff adds no literal UI string and every key it uses existed on main; en and de presence is the runtime catalogue's and is not readable here |
| `CLAUDE.md` § Web Standards | tests fed with what the engine sends | conforms | no `page.route` in the diff; the match of hand-built chat resources to the mock wire was not checked |
| `svelte-core-bestpractices` (operator standing rule) | runes, no legacy syntax in new lines | deviates (minor, bounded) | `DecisionView` is runes and conforms; `StartView` adds `$:` statements (`:208-234`) and `SourceList` `export let chatCount`: both are legacy-mode components, so runes cannot be mixed in without migrating them |
| `svelte-core-bestpractices` | `$effect` not for state `$derived` does | conforms | `chatTarget`, `chatOpen`, `chatDocked`, `chatSubject` and `chatUnavailable` are `$derived` (`:255-276`); the four `$effect`s are side effects |
| `modern-web-guidance` (operator standing rule) | guide applied or the skipped search named | conforms as disclosed | the lane loaded the skill and applied no guide, recording that as a deviation (message § 2); no HTML/CSS primitive is invented |

## Minors kept here (no deliverable)

Routing per the `default` plan profile: the one layer-3 defect (L3-1) is reported to the operator at once and is never fixed inline; the minors stay in this record unless the operator names an owner.

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-1 surface lists tests of the PLAN-193 deletion | minor | `plans/PLAN-137-web-chat-places.md` Emit note |
| L2-2 answered-elsewhere table rows cut | minor | `DecisionView.test.ts` (answered-elsewhere block) |
| L2-3 revision guard unreachable and untested | minor | `DecisionView.svelte:1478-1501` |
| L2-4 role routing asserts the stub | minor | `StartView.scenarios.test.ts` (role tests) |
| L2-6 `endLiveChat` untested | minor | `StartView.svelte:845-882` |
| L2-7 decomposition `onChat` untested and inert on `chat_available=false` | minor | `StartView.svelte:1267` |
| L2-8 no e2e of the start or decision chat | minor | `pm-web-e2e/tests/chat.spec.js` |
| L3-2 latch keeps the chat docked on the recipe step | minor | `StartView.svelte:215-229` |
| L3-3 `chatTurn` carried to a sibling decision | minor | `DecisionView.svelte:1630-1648` |
| residue named by the lane: `decision.answer.chat`, `decision.chat.unavailable`, `start.chat.subject` looked up nowhere (not searched in `.svelte` files by the leaf); `decision.chat.no_role` text is setup-specific for epic and machine scopes | info | lane message § 9 |

## Metrics and Anomalies

- Tokens: `unknown` — the `opencode` harness measured none (`total_tokens=unknown`); an unobserved fact, not a zero.
- Duration: the lane ran from the first CodeRabbit refusal at 12:31Z to the merge at 22:39Z (nine hours, most of it waiting out the reviewer's quota); no build time is stated.
- Anomalies: `self-review` ended `budget-exhausted` with three low items open (round 3), not clear; one routed `verify` hit the daemon's supervisory bound (`timeout_used_seconds=1948`) and the gate canonical was re-run in process and green in 164 s; one `git push --force-with-lease` of an unpushed amended commit (an uncontended lease); read-class shell commands used instead of the file tools (`guard: none on this harness (unenforced)`, so the rule check is the lane's own account); executor skew `0.1.2241` against `0.1.2248` regenerated on the operator's word and verified `match`; the PR body (5850) and the lane message (5905) give different test counts. The landing message is INCOMPLETE under `inbox landing-check`: `missing_keys` `total_tokens` and `plugin_version` — the ninth landing of the `opencode` harness gap; see the master entry (decision 8, 2026-11-23), nothing new to do here.

## Routing and Merge Behavior

- Review: CodeRabbit (required, quota-limited): refused on quota four times (12:31Z, 14:57Z, 16:29Z, 18:16Z), accepted at 20:29Z and reviewed `c8b935b9` (two major, eight minor inline; all replied to with `bf54daf4` and resolved), then reviewed `72488e86` (three major, five minor, one outside-diff; all fixed in `49ad5c5`). Sourcery (optional) refused on quota. The re-read at analysis time: `runbook_lane review-gate --pr-number 744` reports `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true`, `reason: all_handled` — identical to the landing's numbers, so no difference to classify. `review_body_findings_handled` is not re-verified (the progress file was not opened). One CodeRabbit reply on a resolved thread (2026-12-06T22:12:00Z, `StartView.svelte:238`) says the finding is not marked addressed: recorded under layer 3 as an unverified lead (e).
- CI/merge: merge queue, PR `state: merged` at `2e3451d0`; the lane reports CI green at `49ad5c54` after one rerun of an unrelated flaky `pm-operator` terminal test. No rebase conflict and no collision with PLAN-204 (`client.ts` shared in other hunks, as the Emit note said) is reported.
- Sonar: the lane reports `sonar_open_new_issues=0`, `quality_gate_status=ok`, `open_issue_rules=none`. The re-read at analysis time (`sonar read_open_issues --pr 744`) is `undecidable` (`head_revision_unavailable`; the analysed revision is `49ad5c54`, the lane's last head): the `0` is not re-verified and not contradicted.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-137 --status shipped`
- [x] row `pr` stamped — `orchestrator queue --set-row PLAN-137 --field pr --value 744`
- [x] row `landing` stamped — `orchestrator queue --set-row PLAN-137 --field landing --value landings/PLAN-137.md`
- [x] row `plan_marshall_plan_id` stamped — `orchestrator queue --set-row PLAN-137 --field plan_marshall_plan_id --value rb-137-web-chat-places`
- [x] epic.md narrative reconciled (STATE line, a landing entry with the proposed owner of L3-1, the incomplete-landing pointer)
- [x] resume anchor updated in `resume_anchor.md` — `manage-status update-field --field resume_anchor --store orchestrator`
- [x] `queue-view.md` regenerated and committed with the row change — `orchestrator regenerate-view`

## Follow-Ups

- **L3-1 (the own-answer "answered elsewhere" notice) is the operator's decision; nothing is staged.** The plan profile's routing (rule R22): fold into a staged spec when one fits, else one small plan. PLAN-243 `web-landing-residue` (staged 2026-12-06, runbook lane, WS-03) fits: it already takes the user-visible web residue of seven landings, touches `DecisionView.svelte` and `StartView.svelte`, and would take L3-1 with a test that asserts no answered-elsewhere line for the operator's own answer (the missing L2-1 assertion), L2-2, L2-6 and L3-3 as a fourth deliverable. PLAN-193 (parked, `web-chat-held-places`) holds the rest of the chat places and is the other candidate.
- The residue the lane names (`decision.answer.chat`, `decision.chat.unavailable`, `start.chat.subject`) stays on PLAN-193's D5 cleanup list; the CodeRabbit latch lead rides with the plan that next touches `StartView.svelte:215-229`.

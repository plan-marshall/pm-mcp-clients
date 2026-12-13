# Landing Analysis: PLAN-217 — The Decisions Page's Residue

epic: ui-improvements
workstream: WS-03
pr: #720 (merge commit `a2547b10`)

> Landing record for PLAN-217 `web-decisions-residue`, a runbook-lane plan (sender `rb-217-web-decisions-residue`, message `…-001.md`, `deliverables_done=5` of 5, harness `opencode`, model `deepseek-v4.1-flash/high`). Written after the message was checked against git, the PR commit list and the merged tree (the message is a lead, never a fact). A level-3 read-only leaf read the diff in three layers; no build was run.
> **The headline: 5 of 5 deliverables are met in the merged tree, and the test-first order is in the git history for four of them (D2 is mutation-after by design). No blocker, major, false claim or test that cannot fail; by rule R22 nothing becomes a deliverable. Minors: undeclared behaviour in the multipart submit and one stale test pair. The Emit note's "keep PLAN-213's reading in `isBlocking`" was vacuous: `isBlocking` was never fixed (PLAN-236 D4 still owns it).**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — decide on Enter on a chosen radio | met | test-first, in history: `e635486f` (test and the e2e edit) before `b0a0fd23` | `onDetailKeydown` (`DecisionView.svelte:1538-1558`) lets an option radio through (`control.type==='radio'` and `closest('[data-testid^="options-"]')`); button, a, textarea, select and summary still return; `DecisionView.test.ts:865` "decides on Enter fired on the chosen radio option" asserts one call, `:879` "posts nothing on Enter inside the own-words text area"; `decisions.spec.js:129-142` clicks the option, asserts the radio is focused, then presses Enter (no longer focuses `.decision-title`) |
| D2 — the busy marker of the first decision | met | mutation-after, as specified: `84e69a11` is test-only, no fix follows; the mutation log is cited only | "keeps the busy marker of the first decision when the second turn finishes first" (`DecisionView.test.ts:1853`) releases turn 2 first, switches back and asserts the send button is still disabled; `chatBusy` untouched, no production change |
| D3 — name every answer | met | test-first, in history: `0e66889a` before `1fa41ad0` | `pendingOwnAnswers`, `announcedOwnAnswers`, `inFlightAnswers` (`:135-152`), `announceDroppedOwnAnswers` (`:660-670`) called from `loadDecisions` (`:846-849`) and the event handler (`:732-768`); tests at `~:912` (the reload drops the decision before any event) and `:991` (a late event keeps the own answer's line) assert "Decided: Rebase onto main", never the key, and the pathname advancing to `WR-001`; no timer. "By a replace" is pinned by no assertion (it holds because `removeDecision` still calls `selectDecision(…, 'replace')`) |
| D4 — preselect the recommendation | met | test-first, in history: `aade2b18` before `fd395a1e`; the browser mutation is mutation-after, backed by `before`/`after` yml and png | `preselectedOptionOf` (`~:865-880`) preselects only for `reversibility==='reversible'` with the recommended option present, and when `quorum_support` is absent or the band is `unanimous` or `clear_majority`; `answerOf` (`:890`) falls back to it; it is derived at read time, never written to `partAnswers`; the operator's own choice, including an explicit `''`, wins through `??`; the describe at `DecisionView.test.ts:1476-1530` holds five tests (clear_majority plus Decide, no quorum, split, irreversible, own choice kept across a reload); 8 browser files `217-web-decisions-residue-q007-{before,after}-…` and `-split-after-…` |
| D5 — the plan-filter effect | met | test-first, in history: `8e2bbade` before `4c172ad4` | the effect at `:438-450` reads `!dec.plan || dec.plan === inPlace.planId`; "stays open when its envelope names no plan" and "closes when its envelope names another plan" |

## Three-Layer Analysis

### Layer 1 — Specified
5 of 5, the lane's own grade. The red-run logs are not in the repository, so "the test is red there" is proven by commit order only.

### Layer 2 — Implemented
- Surface: three files as expected, `DecisionView.svelte` (+326), `DecisionView.test.ts` (+727), `decisions.spec.js`; nothing else changed (no `.properties`, `.adoc`, `client.ts`, `ChatPanel`, `PlanView`).
- Nothing weakened: no `.skip`, `.only`, `eslint-disable`, `NOSONAR`, `innerHTML`, `{@html}`, `waitForTimeout` or `setTimeout`; the deleted test lines are the legend-based Enter test (rewritten onto `multipartDecision`) and the old e2e title-focus lines; the fixture fix `answer_type 'single_choice'`→`'one_option'` is honest ('single_choice' is no wire value and fell into the CheckGroup branch; a `several_options` test now covers it); the e2e "waits for part 1" was rewritten as "preselects part 1, so the dependent part is offered …" (`e3edfefc`), a legitimate adaptation that adds an assertion that the reopened part is unchecked and Decide disabled.
- Rules: no new dependency, no `.adoc` read by a test, no new key or text change (en and de parity, vocabulary baseline untouched), `Dialog` never used by `DecisionView`, the 767 breakpoint intact (`:2487`). The squash commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>`; no generator footer (the body keeps the author's line and a CodeRabbit release-notes block).
- Evidence order: the e2e was red between `fd395a1e` and `e3edfefc` on the branch (harmless, the merge was gated at the head).

### Layer 3 — Correct
- L3-1 (minor): no double submit within one keydown (no `<form>`, `preventDefault()`, `isSubmittingDecision` set synchronously before the await, a disabled option cannot take focus, chatting and a waiver return early), but `event.repeat` is not guarded: a held Enter can fire again after the request settles and before the reload or event removes the decision (`:1538-1558`), giving an answer-failed line; the same hole already existed for Enter on the title.
- L3-2 (minor): `closest('[data-testid^="options-"]')` (`:1550`) makes production behaviour depend on a test id.
- L3-3 (minor, undeclared behaviour): the multipart submit now sends the typed text instead of the `own_words` sentinel (`~:1134-1139`, a CodeRabbit finding); `reopenDependants` and `clearDependants` were rewritten (they write `''` instead of deleting the key, `reopened` only for answered dependants); `partAvailable` recurses with a cycle guard; the part-reopened line is gated on `partAvailable`. None is in the spec ("no `pm-api` contract change", "keep the change minimal"); the `part_answers` value contract was not verified by reading (only `DecisionAnswerRequest.java:133` parses it); tests cover it (`:2066-2232`).
- L3-4 (minor, stale tests): "decides on Enter when an option is chosen" (`:831`) and "takes Enter a control of its own gives it" (`:854`) still click `rebase`, which is preselected now, so the click is a no-op and neither proves "chosen" any more (their stated assertions still hold; the new D1 test fails on a revert); there is no "click a different option, then Enter" case and the e2e also clicks the preselected option on Q-007.
- L3-5 (minor): only `split` is tested of the bands (not `no_consensus`), only `irreversible` of the reversibilities (not `costly`); the code is correct (`!== 'reversible'`, band check). L3-6 (minor, the lane's declined residue): a reload that drops a decision while the answer is in flight gets no outcome line and no advance; partly mitigated (`rememberOwnAnswer` runs after the request resolves, `seenIds` keeps the id, and the post-answer `loadDecisions(true)` announces). L3-7 (info): `announcedOwnAnswers` leaks an id if the late event never comes (a session-scoped set).
- The PLAN-213 reading: `isBlocking` (`:275-277`) is untouched and still counts `undefined` as blocking (`undefined !== ''`); the display of the unknown word is preserved (test `:531`). The Emit note of this plan ("keep PLAN-213's reading in `isBlocking`") was vacuous: that reading was never in `isBlocking` (the orchestrator's note, stated once). PLAN-236 D4 is the open fix; not a regression.
- Preselection semantics are as the operator decided (the literal reading of `decisions.adoc:84-86`): shown but never recorded, nothing auto-submits, an irreversible or split decision or one whose recommended option is missing is not preselected, a reload does not overwrite the operator's choice, the own-words toggle writes an explicit `''` that suppresses it; an unavailable dependant never counts as answered (`allPartsAnswered` calls `partAvailable`). No `aria-label` was added; "name every answer" is the outcome-line text, and the radio names come from the `RadioGroup` label text (en and de).

### Conformance to the Project's Own Rules
- No rule break found in the diff.

## Declaration Currency

- PLAN-236: lines 38 and 96, the anchor `DecisionView.svelte:257-259` (`isBlocking`) is now `:275-277` (+18); line 70, D4's tests go into `DecisionView.test.ts` (+727 lines, the fixture `answer_type` is now `one_option`): re-read; lines 122-123, the shared files with PLAN-217 are now closed. PLAN-137: line 15 "217 and 218 first, or merge main" is closed; lines 84, 103, 169, 172 anchor `DecisionView.test.ts` and `decisions.spec.js` (e2e now `:129-142`, `:205+`): every line moved. PLAN-193 (line 110): the `decisions.spec.js` line numbers moved. PLAN-72, 73, 74, 85, 41, 226, 209, 215, 219, 140, 44, 48, 50, 63, 234: nothing stale (no CSS, key, `.adoc`, `client.ts` change; PLAN-73's "DecisionView empty in the baseline" holds). PLAN-204 (running): not touched here. `decisions.adoc`: nothing to change.

## Metrics and Anomalies

- `sonar_open_new_issues=0`, `unresolved_review_threads=0`; `total_tokens` unknown.

## Routing and Merge Behavior

Merged through the queue as #720 at `a2547b10`.

## Reconciliation Actions

- [x] queue `PLAN-217` → shipped, row stamped (`pr` 720, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: one entry (L3-1 to L3-7), no plan staged (R22)
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

None staged (R22: only minors and infos). Operator's word, optional: guard `event.repeat` on the Enter-decide path; a "click another option, then Enter" test (L3-4).

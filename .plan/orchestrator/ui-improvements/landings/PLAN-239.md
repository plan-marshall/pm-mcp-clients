# Landing Analysis: PLAN-239 — web-entry-controls-tests-and-ended-epic-chat (shipped, 3 of 3)

epic: ui-improvements
workstream: WS-05
pr: #782 (merged 2026-12-09 by the queue, merge commit `8be9927f`)

> Landing record of the lane run `rb-239-web-entry-controls-tests-and-ended-epic-chat` (message
> `rb-239-web-entry-controls-tests-and-ended-epic-chat-001.md`, created 2026-12-09T08:11:29Z). The lane ran on
> opencode with `deepseek-v4.1-flash/high`. `self-review:budget-exhausted`: three rounds, then a fourth the
> operator approved past the limit, which reported nothing blocking. Two CodeRabbit inline comments were fixed
> and resolved; Sourcery refused on quota (optional).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 the entry pages' choices are tested | done, `mutation-after` as the spec asks | `ListenerOffView.test.ts:79-114`; `OnboardingView.test.ts` two cases (machine branch, project branch), each restoring language, store and document theme in `finally`; the mutation itself was not re-run (the landing's log is the only witness) |
| D2 the listener-off choices leave the alert | done | `ListenerOffView.svelte:52` inner `role="alert"` around title, reason and wait; preferences and Reconnect outside; `ListenerOffView.test.ts:~117` asserts no radio, button or preferences group inside the alert, and fails on the base form |
| D3 an ended epic opens the ended card | done | `EpicView.svelte:240` `chatShown = chatOpen && !listColumn && !ended`; the `epic === null` gate at `:102`; the release block at `:156-164`; six new `EpicView.test.ts` cases (five plus the not-ended control); `WorkControlPanel.svelte` comment-only |

Landing facts: `pr=#782`, `merge_state=merged`, `deliverables_done=3` of 3, `self-review:budget-exhausted`,
`cleanup_owed=false`. The completeness check read `complete: false` (`total_tokens`, `plugin_version`
`unknown`, unobserved by the lane).

Re-read of the review numbers (2026-12-09, `review-gate --pr-number 782 --required-reviewer coderabbit`):
`unresolved_review_threads=0`, `review_body_findings_total=0`, `merge_allowed: true`, `all_handled`; Sonar was NOT independently re-read: the Sonar MCP does not carry the project (a bogus project key returns the same "No issues were found", corrected 2026-12-09), and the repository provider answers `undecidable` for a merged PR whose head branch is gone (`head_revision_unavailable`). The only witnesses are the lane's own `sonar_open_new_issues=0` and a green `SonarCloud Code Analysis` check on the PR; the other review numbers equal the landing's. The
merge commit is on `origin/main` (`8be9927f`, 11 paths).

## Three-Layer Analysis

Dispatch: one read-only leaf (general-purpose) over `git show 8be9927f` and the spec; the orchestrator
re-read the merge diff's path list and the `EpicView.svelte` gate and release lines. Reading only, no build,
no test run, no write.

### Layer 1 — Specified

| Finding | Claim | Verdict | Evidence |
|---------|-------|---------|----------|
| L1-1 | spec: "No `pm-api` change" and "only files of the Expected Surface change" | the merge touches five Java test files outside the surface, one in `pm-api` (`HarnessRolesResourcesTest`, test tree); the operator chose to commit them | `git show --stat 8be9927f` |
| L1-2 | PR body: one rewrite "touches `pm-api/src/main/java` (`InstallationLayout.java`, whitespace only)" | contradicted: no `InstallationLayout.java` is in the merge diff and no `pm-api/src/main` file changed; the deviation the lane recorded is smaller than it says (a `pm-api` test file) | merge path list (re-read) |
| L1-3 | spec: `WorkControlPanel.svelte` only "if the ended card cannot serve an epic unchanged" | the card served an epic unchanged (the ended path is generic over the subject kind); the file changed by two comments only, which no deliverable needs | `WorkControlPanel.svelte` diff (re-read) |
| L1-4 | spec re-grounding: e2e and theme-audit queries naming the outer alert are re-pointed | nothing to re-point: `theme-readability.spec.js:472-475` queries `listener-off-view` and the title, not the alert | the leaf's grep |

### Layer 2 — Implemented

- The six `EpicView` cases each fail on a revert of a named line (`!ended` in `chatShown`; the
  `epic === null` gate; the `resourceErrorCode === null` guard for a stale resource; the release block). The
  not-ended case is a control that passes both ways, as the spec asks. None is vacuous.
- Weakness: the switch case's `waitFor(() => expect(pathEvents).not.toHaveBeenCalled())` passes at its first
  check; its strength is the preceding `findByTestId('chat-panel')`. It does not assert that the first epic's
  store was released.
- The release block is proven only through the unsubscribe spy; a store created but never connected would not
  be caught (only `subscribePathEvents` is spied).
- The old test at `EpicView.test.ts:1410` now waits for `chat` instead of `side-column`: the chat mounts one
  effect flush after the column.
- The page is stricter than the plan page: `PlanView.svelte` has neither the `epic === null` gate nor a
  release-on-end (it only calls `setVisible(false)`), so an ended plan may keep a live stream, and an ended
  plan opened by address alone may open one before its read answers (the leaf's reading, not verified here).
- The five Java files are formatting, with one test-code change, `locale.equals("de")` to
  `"de".equals(locale)` in `RowLayoutRolesTest`; no deliverable explains them.

### Layer 3 — Correct

No major defect.

| ID | Severity | Where | Defect | Effect |
|----|----------|-------|--------|--------|
| L3-1 | minor | `EpicView.svelte:51` and `:99` | the `epic === null` gate works for a switch only because the switch effect is declared before the chat effect | reordering them opens a stream for the ended epic again; the switch test catches it |
| L3-2 | minor | `EpicView.svelte:159-160` | `chatStore.disconnect()` then `releaseChatStoreByKey`, which disconnects again | a redundant second disconnect; looks idempotent |
| L3-3 | minor | `EpicView.svelte:971` | the panel's `ended` prop is now the page `ended`, falling back to `epic.state` | a failed resource read on an ended process now disables the panel's acts; matches the intent |
| L3-4 | minor, unverified | `EpicView.svelte:~880` | with chat open the side column can open before the store exists (`{#if chatStore}`) | a one-flush empty column, probably not painted |
| L3-5 | minor, unverified | the live panel to the ended card | focus when a running epic ends while its chat is open | not checked |
| L3-6 | note | the release effect | a running epic that ends while its chat is hidden loses its store and its hidden-reply count | not read as a defect |
| L3-7 | test gap | `EpicView.test.ts` | a running-to-running epic switch with `?chat=open` is unpinned, and so is the first epic's store release on that switch | works by reading; a change of the gate to `shownEpicProcess` or an effect reorder would go unseen |

`ListenerOffView`: the inner alert holds static text only, preferences and Reconnect sit outside it, no CSS
selector depends on the old direct-child structure, and there are no new catalogue keys (the keys used exist
in `en` and `de`).

## Routing

PR #782 merged by the lane's own gates. Process misses the lane records: the D1 `test-first not possible`
marker was written late; two build-server submissions stalled for about 650 s each after a duplicate
re-submit while a live job ran; the first e2e run's log was not retained; one server restart mid-run. The
D1 mutation log predates the final D1 test edits (the mutated lines are unchanged).

## Reconciliation actions

- PLAN-239 `running → shipped`; `pr`, `landing`, `plan_marshall_plan_id` stamped; the pair archived after the
  message.
- Open Defect 18 in `epic.md` carries the residue.
- PLAN-41's four findings (`rb-41-verify-web-design-system-001` to `-004`) stay queued: they are mid-flight
  observations and are reconciled at PLAN-41's landing.

## Follow-ups

None staged (the operator words every staging). Residue for a web residue plan together with Open Defect 16:
the L3-7 test, the `PlanView` release-on-end and early-stream window (if the reading holds), and the
`e2e` flake notes the lane lists (`showroom.spec.js:92`, already Open Defect (c)).

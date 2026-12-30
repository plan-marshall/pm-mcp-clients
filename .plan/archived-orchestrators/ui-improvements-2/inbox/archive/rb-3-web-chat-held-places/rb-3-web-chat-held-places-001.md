envelope_version=1
sender_type=plan
sender_id=rb-3-web-chat-held-places
epic=ui-improvements-2
kind=landing
created=2026-12-29T21:40:19Z

```landing-facts
schema=landing-facts/1
plan_id=rb-3-web-chat-held-places
epic=ui-improvements-2
pr=#1040
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=4
total_tokens=unknown
harness=claude
model=claude-fable-5-2
effort=not-named
plugin_version=0.1.2351
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=26
review_body_findings_handled=26
sonar_open_new_issues=0
```

# Landing: PLAN-3 web-chat-held-places

Pull request #1040, merged as `f1ad6ba00` on 2026-12-29 through the merge queue. 51 files against `main`
(limit 90). Final head `8776fea91`.

## Deliverables

1. **The chat of a review** — done. `FindingsReviewModal` shows the shared `Chat` in a `SideColumn` inside the
   dialog, about the shown item or the whole register; no `chat=open`; `Escape` hides the chat and leaves the review;
   an accepted item proposal shows the new disposition with `control.chat.changed_in_chat`. Browser test at 1440 and
   390 px.
2. **The chat of the decomposition** — done. `/api/v1/epics/{epic_id}/decomposition/chat` in `StartView` and
   `EpicDecompositionView` (on `WizardPage`, side column, `chat=open`); an accepted change reads the draft and its
   checks again; unsent text survives hide and show.
3. **The chat of ended work** — done. Side column of the plan's and the epic's page with `chat=open`; the two
   cannot-fail tests were shown to fail with the guarded line out.
4. **`ChatPanel` goes** — done. `git grep -n ChatPanel -- pm-web-app pm-web-e2e` finds nothing. Texts removed in both
   languages: `start.chat.field`, `start.chat.start_follow_up`, `decision.chat.closed`.

Checks at the final head: `verify -Ppre-commit` green (5573 Java tests, nothing rewritten); `verify -Pe2e` on ports
20030/20031: 439 passed, 75 skipped, 0 failed; web unit tests 6412 passed; Sonar 0 open findings on new code, gate
OK; theme audit 223 passed (run at `701fe2f82`, no style changed after it). No documentation pull request: the
design documents changed are in this repository.

## Hypotheses

- H2 (an accepted proposal changes the item or the draft in the mock): DRAFT confirmed
  (`MockRuntimeEngine.applyChatProposal` → `applyEpicDecompositionChange`); ITEM refuted, the mock only set a flag.
  The mock now applies an item proposal to the review's disposition.

## Findings

- Only the mock answers the register, item and decomposition chats. **Ask to core/daemon (nothing filed):** does a
  real runtime serve `/registers/{register}/chat`, `/items/{item_id}/chat` and `/decomposition/chat`, and does it
  apply an ITEM proposal to the item's disposition?
- The wire shape of a review item has no member for "changed in the chat"; the mark is the client's own for the open
  review. **Ask to core/daemon:** a member for it, if the mark is to survive a reload.
- `3e072b759` predates the StartView draft fixture; the fail-at-base evidence of the StartView tests was shown at
  `fea1e09e3`.
- `doc/claude_review/*` still name `ChatPanel` (historical reports, not touched).

## Decisions taken without asking

- No commit trailer (the session's instructions forbid attribution lines).
- `ChatTarget` kinds `decomposition`, `register`, `item`; the review chat is not ended when hidden; the dialog is
  `wide` while the chat is shown.
- After four reviews of patches for "tell the page about an applied proposal while its chat is hidden", the design
  changed: the review dialog and `EpicDecompositionView` hold the chat's store themselves and watch it
  (`chat/appliedWatch.ts`), as `PlanView` and `EpicView` do. `Chat` lost `onapplied`; `chat/applied.ts` is gone.
- A review keeps one open stream (the chat shown last); other held chats keep store and watch only.
- A cut is installed by revision (`display/cutFreshness.ts`), equal revisions by the read that started last.
- The mock applies the resource change before the event, and its item chat proposes `watch` and takes dispositions
  only. No Java test for the mock's event order.
- An accept that is answered after the review dialog closed tells nobody; the epic's page reloads by its own events.
- The chat-store registry has no reference count; no reachable path lets two holders of one key meet.
- Heads were pushed before the local gate finished, so the checks ran beside the builds; the merge waited for both
  at the same head.
- Commits no reviewer saw: `c56895481` (fixes of the fifth review; the reviewer confirmed them in the threads but
  posted no review of that head) and the merge of `main` `8776fea91`.
- Sourcery refused the size (optional reviewer).
- CodeRabbit offered to open an issue for the leftover below; none was opened.

## Questions asked

None.

## Residue

- Draft rows carry no "changed in the chat" mark, and the draft's chat acts show no count of replies that arrived
  while hidden (PLAN-UI3-11).
- `proposalAcceptLabel` and `proposalRejectLabel` of `Chat` have no caller left.
- `StartView`: the error of a draft read that an instruction of the same entry overtook is still shown beside the
  newer draft (CodeRabbit, low value; answered, not fixed).
- The project setup keeps its own chat dialog (out of plan, PLAN-UI3-9).
- Runbook: five CodeRabbit rounds, each on a new race in code written for the round before; each cost a full gate
  round of 60 to 90 minutes on a machine with builds queued up to 45 minutes. One pre-commit build timed out at
  1800 s under a load of 47. `main` moved four times during the run.

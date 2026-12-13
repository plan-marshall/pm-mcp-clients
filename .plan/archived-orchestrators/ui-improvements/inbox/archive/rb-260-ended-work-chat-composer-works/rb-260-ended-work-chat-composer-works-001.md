envelope_version=1
sender_type=plan
sender_id=rb-260-ended-work-chat-composer-works
epic=ui-improvements
kind=landing
created=2026-12-12T20:39:06Z

```landing-facts
schema=landing-facts/1
plan_id=rb-260-ended-work-chat-composer-works
epic=ui-improvements
pr=#824
merge_state=merged
cleanup_owed=false
deliverables_total=4
deliverables_done=3
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:budget-exhausted,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

Guard: `none` on this harness (unenforced).

# PLAN-260 — landing

PR #824, merged as `9bdd56e99956e2927082af8a61d7cfb1a2a32297` (merge commit `2ad8da82`, branch
`feature/260-ended-work-chat-composer-works`, base `main`). Branch pruned, worktree removed,
`main` switched and pulled to the merge commit.

The chat about ended work is the shared `Chat` now: the transcript of its archived record, a composer
that works, and the one proposal a follow-up plan. Accepting it opens the start of a new plan in the
project and the chat goes on. The record is read-only; the chat is not. New chat stays withheld
(an ended subject has one chat).

## 1. Deliverables

Commits: D1 `c3de9171`; D2/D3 `36487677`; D4 `001a5d16`; then `4a9489d9` (review fixes),
`c776cef1` (docs/comments), `41e959cc` (CodeRabbit fixes), `2ad8da82` (merge of `main`).

D1 — the store separates reading the record from acting in the chat
- which acts the ended routes accept, read at `ChatRegistry` and the routes — order `none` — met.
  Progress record "D1 read": `ChatRegistry.java:477-509` (a turn is refused only when the chat's own
  state is ended), `ChatScripts.java:166-170` (archive scope → follow-up proposal),
  `ChatRegistry.java:1833-1870` + `MockRuntimeEngine.java:1085-1086` (accept opens the start).
- a store test per act red at `8db5a475` and green after; existing store tests hold at `8db5a475` —
  order `test-first` — met. Tests `store.test.ts > an ended work's chat > sends|stops|accepts|rejects|ends …`;
  failing run at base `…/pm-web-app/maven-2026-12-12-154714.log` (8 failed, 4277 passed); existing
  store tests at base `…-154448.log` (4277 passed, BUILD SUCCESS); green after `…-153701.log`
  (4285 passed) at `c3de9171`.
- no act posts outside the subject's chat routes — order `test-first` — met; test `posts every act
  to the chat routes of the ended subject, and nowhere else`; same failing run.

D2 — the ended panel draws the shared Chat
- a WorkControlPanel test with an ended plan shows the transcript, sends and sees the reply, red at
  `8db5a475` — order `test-first` — met. Test `draws the shared chat of ended work, and answers a
  message in it`; failing run against the base tree `…/pm-web-app/maven-2026-12-12-164310.log`
  (8 failed, 4270 passed — fails on `[data-testid="chat"]`, the shared Chat is absent at base); green
  after `…-164800.log`.
- the same for an ended epic in `EpicView` — order `test-first` — met; test `answers a message in an
  ended epic's chat and shows the reply`; same failing run.
- the existing ended-work tests changed to the store's reads, each named — order `mutation-after` —
  met. Mutation run `…-162341.log` at `36487677`: `Chat.svelte`'s `failureText` set to `''` turns
  "shows a refused follow-up and keeps the proposal open" red; removing `onfollowupopened={onChanged}`
  turns "accepts the follow-up, names the project and keeps the chat going" red. Both restored.
  Changed assertions, named: `getEndedChat`/`chat-notice`/`chat-proposal-after`/`chat-accept`
  → the store's request paths, `proposal-card`/`proposal-folded`, `chat-act-failure`; EpicView's
  "ended card" read and "no live store" claims → the shared Chat read of
  `GET /api/v1/epics/relay-hardening/chat` and the ended store's one subscription; PlanView's
  ended advice → the shared Chat in the panel and `Hide the chat`.

D3 — the follow-up opens the start and the chat goes on
- a test accepts the proposal and asserts the turn id, the notice, the cleared card, `onChanged`,
  the composer enabled and the transcript kept — order `test-first` — **not met as written**. The
  test `accepts the follow-up, names the project and keeps the chat going` is red at `8db5a475`
  (`…-164310.log`) and green after (`…-164800.log`), and carries every one of those assertions
  (`WorkControlPanel.test.ts:1418-1430`, `onChanged` `toHaveBeenCalledTimes(1)`), but the named
  "composer enabled after accept" assertion cannot be observed red at base: at `8db5a475` the ended
  panel draws `ChatPanel` with `turns={[]}` and `onSend={() => {}}`, so there is no composer — the
  test fails three assertions earlier. The same Done-when's "`acceptFollowUp` was called with the
  turn id" holds by route equivalence: the shared store posts `POST …/chat/proposal/accept` with
  `{ turn_id }`, the route `acceptFollowUp` spelled, which D2's "the old read and the local state go"
  forces. So D3 is not fully met as written; `deliverables_done` counts 3.
- a refused accept shows the refusal and keeps the proposal — order `mutation-after` — met; the same
  mutation run `…-162341.log` (`failureText` → `''`), restored.

D4 — the place is checked in the browser and in the mock
- the e2e case passes with `-Pe2e` on this plan's ports — order `none` — met. Both cases green in
  `…/pm-web-e2e/maven-2026-12-12-165044.log` (323 passed, BUILD SUCCESS), after the seed fix; the
  earlier run was job `ce124492f6d84857b4af6fbef598b9e7` (same 323).
- the screenshots exist for each place and width — order `none` — met. 24 files in `.plan/temp/`:
  `ended-plan-{en,de}-{light,dark}-{1440,1024,390}.png` and `ended-epic-…`; the ended plan shows
  `init/execute/land/land.push done` and no running node after the seed fix.
- the mock changed and its test passes — order `none` — met; the change is
  `pm-mock-runtime/…/fully-onboarded.json` (the ended epic `relay-legacy-epic` with its control entry,
  ended resource, `ended_work` entry and archive chat C-0007; `docs-typo`'s now-consistent ended
  process), and `package -pl pm-mock-runtime -am` at the final seed ran 2698 tests, build job
  `18e8c7843f644a58b8519ef38a177333`. (The reviewer notes that job is build-server-only; the e2e at
  `165044.log` rebuilt the same mock and passed.)

Per-head test runs: `c3de9171` `…-153701.log` (4285); `36487677` `…-160033.log` (4286); `001a5d16`
quality gate `…/default/maven-2026-12-12-163420.log` (6091 Java + 4286 web, BUILD SUCCESS); `4a9489d9`
`…/default/maven-2026-12-12-171036.log` (4287 web + Java, BUILD SUCCESS); `41e959cc` `verify` job
`ad87b93f68294bf982b6e0674d574c63` (6175 Java tests, green) and CI green; `2ad8da82` `verify` job
`7e0cbabefacb46bba19a1580ca643ae0` (6175, green) and CI green.

## 2. Personas and skills

- Personas applied: `persona-implementer` (D1–D3, loaded), `persona-integration-tester` (D4),
  `persona-code-reviewer` (three self-review rounds, and triage of CodeRabbit's findings).
- Skills loaded as standards: `svelte-core-bestpractices` (before the first `.svelte` edit),
  `pm-dev-frontend:jest-testing` (with its test-fundamentals and dom-component-testing standards).
- **Declared but not loaded as standards** (reported, not hidden): `pm-dev-frontend:javascript`,
  `pm-dev-frontend:css`, `plan-marshall:ref-code-quality`. No CSS file was edited, so
  `modern-web-guidance` (the standing rule) was not required and not run.
- `skills added`: none beyond the spec's list; the surface drift (ChatTranscript.svelte,
  ProposalCard.svelte, PlanView.test.ts, the scenario JSON) needed no other domain skill.

## 3. Hypotheses

- "the mock serves a turn, a reply, a follow-up proposal and an end for an ended subject" —
  **confirmed**, `ChatRegistry.java:477-509`, `ChatScripts.java:166-170`,
  `ChatRegistry.java:1833-1870` with `MockRuntimeEngine.java:1085-1086`, `ChatRegistry.java:2184+`.
- "the ended routes accept a turn (read-only means the record)" — **confirmed**,
  `ChatRegistry.java:486` (only a chat whose STATE is ended refuses) and the archive-scope chat C-0003
  seeded in state `chat.turn` (`fully-onboarded.json`).

## 4. Findings

- Self-review round 1 (persona-code-reviewer): vacuous EpicView assertion → replaced by a real
  subscription count; formatting damage → split; mount-time `onfollowupopened` → seeded guard;
  ended seed with running nodes → consistent; plan-side stream coverage → added;
  `archive` naming → kept (the D1 Done-when's red-at-base evidence is only possible with the option
  key the base refuses; the JSDoc now states the meaning).
- Round 2: the same class of formatting in WorkControlPanel.test.ts → split; "told once" coverage →
  `toHaveBeenCalledTimes(1)` plus an already-applied test; stale "card" comments → reworded
  (PlanView.svelte left alone: the Standing Constraints forbid editing it beyond the ended mount).
- Round 3: one open low item — `Chat.test.ts:298` carries a collapsed body on the `it(` line
  (`prettier` would split it; the Maven build runs lint and tests, not `format:check`, so CI is
  green). Reported as residue rather than fixed after the merge.
- CI: green on every pushed head after the first attempt (the e2e caught a seed gap — the ended plan
  was not reachable as ended — fixed in `001a5d16`'s line of work).
- PR comments: `finding: coderabbit inline inline-1 — not applied, reason stated` (the ended card is
  the chat's place; hiding closes it and releases its store as the views do; a hidden-reply badge
  belongs to the design's side-column placement, PLAN-193 D4's follow-up);
  `finding: coderabbit inline inline-2 — 41e959cc` (opener: Escape/Hide returns the focus to the chat
  act, with a test); `finding: coderabbit outside-diff outside-diff-1 — 41e959cc` (the archive chat
  now shows the stream retry). Both threads replied to and resolved, in that order.
  The `review-gate` reports `review_body_findings_total: 0` — its parser did not count the one
  outside-diff block; that finding was fixed regardless.

## 5. Reviewers

- coderabbit (required, quota-limited, review_complete_after_handling): refused on quota at
  2026-12-12T17:18:45Z on `c776cef1`; waited the policy's 90 minutes (no re-trigger sooner), triggered
  again at 19:07, reviewed `c776cef1` at 19:33 with 2 inline findings and 1 outside the diff (merge
  risk Low, `kind=reviewed` on `c776cef1`). No re-trigger on the later heads: its review plus the
  handled findings are the review at any head of this PR.
- sourcery (optional): refused, monthly line cap (resumes 21 December 2026); no gate.

## 6. Operator questions

None asked. Free text from the operator during the run: none.

## 7. Rule check

- `guard: none on this harness (unenforced)` — nothing was enforced; the run reports its own actions.
- Own rule breaks, named: shell `grep`/`tail`/`sed`/`head`/`cat` reads of build logs and of the
  scenario, `sleep` while waiting on background builds, one pipe (`ls | awk`), and the three declared
  domain skills not loaded as standards (§2). Everything else went through the executor, the build
  seam and `ci`.
- `spec_source: ledger_worktree` (the ledger worktree's copy), no `spec_differ` marker.
- `executor-skew`: `match` (executor 0.1.2266, lane 0.1.2266).
- Mailbox: `no_mailbox` / `never_delivered` at all three reads — nothing was ever delivered; not an
  empty mailbox, stated as such.

## 8. Build server

Setup preflight on the worktree: `ready`. Every build was routed (`mechanism=daemon_longpoll`), no
in-process fallback and no launch-fault retry; 21 builds in all. The base-tree evidence ran against
the detached `{plan}-base` tree (owner marker written, torn down, `git worktree remove` without
force). One attempt failed at 0s because the base tree's executor was not yet in place when the build
was submitted; it was re-submitted after the creation answered `executor_in_worktree: present`.

## 9. Residue

- D3's Done-when 1 is not met as written (§1); `deliverables_done` is 3.
- `Chat.test.ts:298` one collapsed line (style only; `format:check` would rewrite it).
- The ended chat is drawn inside the object's panel, as the spec's D2 states, while
  `chat.adoc#placement` says a chat is a side column and never a panel; the design doc and the code
  now disagree — an operator decision (amend the design or move the ended chat to the column).
- Stale "ended follow-up card" comments remain at `PlanView.svelte:206, 349` — left untouched because
  the Standing Constraints reserve that file for PLAN-259.
- A refused accept is announced as `role="status"` (the shared chat's failure line) where the old
  ended card used `role="alert"`, as D3 asks.
- The hidden-reply badge for a hidden ended chat (CodeRabbit inline-1) is a follow-up for the design's
  side-column placement / PLAN-193 D4.

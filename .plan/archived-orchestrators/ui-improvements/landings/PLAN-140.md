# Landing Analysis: PLAN-140 — cli-chat-places (shipped, 4 of 4 live deliverables met in substance; D2 parked, D3 moved; tests and evidence thinner than the spec)

epic: ui-improvements
workstream: WS-07
pr: #793 (merged 2026-12-09, merge commit `e0f487bf`)

> Landing record of the lane run `rb-140-cli-chat-places` (message `rb-140-cli-chat-places-001.md`, created 2026-12-09T17:45:02Z, harness opencode, `deepseek-v4.1-flash/high`, executor 0.1.2266). The run read the ledger copy of the spec (`spec_source=ledger_worktree`, so the Re-Scope 2026-12-09 bound). Facts: `deliverables_done=4` of 6 (D2 parked by the re-scope, D3 moved to PLAN-244), `unresolved_review_threads=0`, `sonar_open_new_issues=0` (quality gate `ok`, 81.8% new coverage after two failed gates were fixed), `steps=...self-review:budget-exhausted...`, `total_tokens` and `plugin_version` `unknown`. **The self-review step was NOT run**: reported as `budget-exhausted`, a failure state, never a clearance. The run also used shell `grep`, `sed -i` and `perl -pi` on files (its own rule break list).
> Dispatch: one read-only general-purpose leaf over `git show e0f487bf`, the diff to its first parent, the PR and the design documents; no build, no test. The orchestrator re-read L3-1, L3-2 and the test-class standard of L3-5 at `e0f487bf` (all three hold); the green counts and the Sonar figure are the lane's and not checkable by reading.

## Deliverable Fidelity vs Spec

| Deliverable (re-scoped spec) | Verdict | Evidence |
|---|---|---|
| D1 the decision's chat | met | `AnswerChatTest` (8 cases): key in en and de (`keyOfferedInBothLanguages`), the refusal `decision.chat.no_role` for a rule-raised setup question, a proposed answer reaching `interpret` and ending the chat (`proposedAnswerReachesInterpret`), the held prompt with `h`, `l`, `?` (`operator.decision.chat_wait`). The waiver clause is weak (L3-3) |
| D2 review's and decomposition's chat | parked, not built | by the Re-Scope; `ReviewDialogue` and `ChatRoutes` untouched; nothing of the parked part leaked |
| D3 the start's chat | not built | moved to PLAN-244 (landed #762) |
| D4 `h) chat` in menus and ended views | partly | `ActionMenusTest` unchanged (key tests pre-existed); added `ActionSupportTest.chatOpensTheRowsSubject` (plan chat only) and three queued-revision cases each in `PlanViewLevelTest` and `ProjectWorkLevelTest` (origin, start-again, unscheduled); "paused" and "removal on refusal or lapse" have no new test (L3-7) |
| D5 evidence and documents | partly | `DecisionChatIT` (en and de, head and held prompt, `awaitText`), `screen-captures/PLAN-140.txt` four captures (outputs not committed); `26-cleanup.adoc:50` `frees 1.9 GB` is right (1997956704 rounds to 1.9); the answered-elsewhere example prints `decision.chat.answered`. MISSING: the chat with a proposed answer (the mock's Q-007 chat carries a `revision` proposal, not an `answer`); the IT pins role `replan` where the design says Q-007 goes to `implement` (L3-4) |
| D6 start chat residue | met | `StartChatDativeTest` (literal German, six carrier messages, plan and epic), `ChatDialogueIT:271` dative, the dead entry-chat surface gone (grep empty at the merge), `chat.wait_ended` gone, `WorkActionsClientTest.awaitReplyStopsOnInterrupt` |

## Three-Layer Analysis

### Layer 1 — Specified
D1, D4, D5, D6 as above. D2 and D3 are not part of this landing by the Re-Scope.

### Layer 2 — Implemented
The behaviour is in the code and the non-vacuous assertions are the key, the refusal, the answer-to-`interpret`-and-end and the held prompt. Not covered by any test: answered elsewhere (`decisionClosed`), `r) reject`, the hold's release, Ctrl+C in the chat, an epic or entry decision, a multipart decision. Extra changes beyond the spec, all consistent: the decision routes in `chatRoutes`/`openEvents` (needed by D1), `StartPrompt.sharing`, the `PROJECTS` constant, `1.8 → 1.9 GB` in four more documents.

### Layer 3 — Correct (defects and residue)

| id | severity | anchor | consequence |
|---|---|---|---|
| L3-1 | minor | `doc/design/terminal-client/14-transcripts-decisions.adoc:17,253` (re-read) | notes say "while the console has no decision chat ... the key is not advertised": now false; the re-grounding asked for their removal |
| L3-2 | minor | `doc/design/shared/decisions.adoc:130` (re-read) | still shows "answered in the web app (iPad); the chat has ended", contradicting the terminal's `decision.chat.answered` text (`14:258`, which names no channel) |
| L3-3 | minor | `AnswerChatTest` | answered-elsewhere, reject, hold release, interrupt, epic/entry untested; removing `decisionClosed`, `answeredElsewhere` or the reject branch fails nothing; the waiver test guards prompt text only (the `chatTarget` waiver guard is unreachable from it) |
| L3-4 | minor | `DecisionChatIT`, `PLAN-140.txt` | no "decision chat with a proposed answer" screen (spec D5), role pinned `replan` against the design's `implement` |
| L3-5 | minor | `StartChatDativeTest` (class has no `@EnableGeneratorController`, re-read: none; inputs hand-written) | tests pack strings only; nothing proves `WorkChatDialogue` feeds the dative to five of the six messages; against the `CLAUDE.md` input-data rule |
| L3-6 | minor | `AnswerCommand.askHeld` | the held prompt blocks on `readLine`; the design says it is "drawn again once the reply has finished": no auto-redraw, the operator presses Enter; an unknown input is silently re-asked. Decide first whether the design requires the redraw |
| L3-7 | minor | D4 tests | "paused" and "removal on refusal or lapse" untested; the landing message's "removal" is the pre-existing `queuedRevisionRow` |
| L3-8 | nit | `AnswerCommand.endChatIfPresent` | a GET (maybe a POST) after every answer, also where no chat ever existed; IOException swallowed; the runtime ends chats on an answer already; `x) none fits` never calls it |
| L3-9 | nit | `chatRoutes`, `eventSubjectPath` | epic and entry decision branches unreachable from `AnswerCommand` (`chatTarget` returns null, Q1 decided plan and workspace only) |
| L3-10 | nit | `AnswerCommand`, `WorkChatDialogue` | `"reply"` literal beside `REASON_PROPOSAL`, duplicated chat handling in `askPartOnce` and `askHeld`, the `Outcome` record's format, en `start.chat.subject.dative` equals the nominative |
| L3-11 | nit | `AnswerCommand` | a multipart answer after a chat prints `operator.decision.answered_parts`; `submitPartAnswers` ignores `answeredAfterChat`; the design shows the after-chat line for a single part only: a nit, not a catalogue gap |

**The declined CodeRabbit finding** (a state-based hold at the dialogue's start): the reasoning holds for the terminal (`14:257` defines the hold as a consequence of leaving the chat; `AnswerDialogueIT` answers the fixture's Q-007 whose chat is in read-back with an open proposal, which a start-state hold would block). The citation of `shared/decisions.adoc:126` is weaker (it reads "held only while the role writes a reply or a proposal waits", for both clients): a design ambiguity, minor, medium confidence.

## Routing

- **PLAN-250** (running, cli-landing-residue): no overlap with any defect (none of `AnswerCommand`, `WorkChatDialogue`, `14-transcripts-decisions.adoc`, `shared/decisions.adoc`).
- L3-1 and L3-2: design text, two small edits (candidate: a deliverable of a later documents plan, or a trivial direct PR).
- L3-3, L3-4, L3-5, L3-7 (and the nits L3-8 to L3-11): one follow-up plan "decision-chat test hardening" (needs a mock chat with an `answer` proposal); L3-6 needs a design decision first.
- D2 stays parked behind the engine chat contract (Open Defect 14, Part D of the brief).
- Process: the skipped self-review and the shell file edits are rule breaks of the run, recorded; no clearance is claimed.

## Reconciliation actions

- Queue row PLAN-140 `shipped`, `pr` #793, `landing` set; the pair archived; message `rb-140-cli-chat-places-001.md` archived.
- `epic.md`: a Decisions entry; Open Defect 22 carries L3-1 to L3-11 with no owner (the operator words the staging); Open Defect 14 and the D2 park unchanged.

## Follow-Ups

None staged (the operator words every staging). Candidates: a documents fix for L3-1 and L3-2; "decision-chat test hardening" for L3-3, L3-4, L3-5, L3-7 and the nits.

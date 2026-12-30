# Landing Analysis: PLAN-24 — Decisions, holds, reviews, start and chat

epic: ui-improvements-2
workstream: WS-04
pr: #952 (`7ec0b4e5`, 56 files, +3805 −389), #958 (`f3ac21cb`, 92 files, +4457 −566), #959 (`fce67e32`, 9 files, +15 −15), all merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-25 (the operator: "analyze, cleanup, condense, land and emit"), from the pull requests, git, CI, the specifications of `pm-mcp-core` (`37d5984c`) and `plan-marshall-documentation` at their `origin/main`, the inbox message `rb-24-terminal-decisions-holds-start-chat-001` (kind `landing`) and two read-only three-layer leaves: one for #952, one for #958 with #959. Points marked CHECKED were re-read by the orchestrator at `fce67e32`; everything else is leaf-only or lane-reported.

## Deliverable Fidelity vs Spec

The lane counts 8 of 8 deliverables met. The reading finds 6 met and 2 met in part.

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 — the decision prompt | shipped-as-specified; TE-157 and TE-189 in part (`b` from the confirmation, the held prompt) | `AnswerDecisionPromptTest`, `PromptWrapTest` (leaf) |
| D2 — the origin line | shipped-as-specified | `OverviewKeysTest.enterOnADecideRowNamesWhereItWasOpenedFrom` (leaf) |
| D3 — the hold frames | shipped-as-specified for plans; an epic's overdue hold has no frame | `HoldFrameTest` (leaf) |
| D4 — the findings review | shipped-modified: _accept the remaining_ keeps every item instead of taking its proposal (L3-1) | `ReviewDialogue.java:563-585` (CHECKED) |
| D5 — the start's sources | shipped-modified: TE-182 is recorded as "no longer holds" and still holds (L3-2) | `StartDialogue.java:822-848` (CHECKED) |
| D6 — the minor and polish findings, D9 | shipped-as-specified; TE-195 against the mock only and on another route than the specified one (L1-2) | `AnswerTranscriptTest` read in full by the leaf |
| D7 — unique keys of the onboarding | shipped-as-specified | `OnboardingKeySetTest` (leaf) |
| D8 — chat and entry leftovers | shipped-as-specified | `WorkChatDialogueTest`, `StartDialogueContractTest` (leaf) |

## Three-Layer Analysis

- **Dispatch:** two read-only leaves, split at the pull requests — reason: 50 findings in about 8 000 changed lines.
- **Verdict:** layer 1 three contract findings; layer 2 one false "no longer holds"; layer 3 no blocker, two majors, the rest minor. No key of the decision prompt was found that sends another answer than its label names, and no typed text that goes to another decision or goes twice.

### Layer 1 — Specified

The spec asked for no contract, and the lane built against the mock. Read against the specifications, the clients differ from them in four places. All are older than this plan except L1-2.

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (major, latent) | an answer names the `revision` it answers, and an older one is refused `conflict`; the client sends none, so the runtime cannot tell a stale answer | checked | refutes | `DecisionAnswerRequest` has no such member (CHECKED); `pm-mcp-core`, `hypermedia-format/02-link-grammar.adoc:191` (CHECKED) |
| L1-2 (minor, new) | `lesson release` uses `POST …/sources/lessons/{l}/release`; specified is the project act `lesson_release` | checked | refutes | documentation, `01-processes-and-transport.adoc:177` (leaf, line CHECKED) |
| L1-3 (minor, latent) | a single decision is read and answered below its scope only; the short form uses `/api/v1/decisions/{id}`, and machine and entry scopes go to `/plans/` | checked | refutes | the same file, `:209` (CHECKED); `DecisionAddress.java`, `scopePathOf` (CHECKED) |
| L1-4 (major, open) | the terminal and the web app use different routes for keep, drop and commit of the findings review | checked | none | no specification names a route; the state catalogue names the states only, `17-epic-decomposition-and-review.adoc:110-125` (CHECKED) |

**Layer 1 verdict:** findings — 4

### Layer 2 — Implemented

`acceptRemainingIsSent` uses an item proposed for a plan and asserts that it is kept, so it pins L3-1. TE-182's record is wrong for the finding. The pull request body of #958 still shows its opening state. Otherwise every test the leaves read can fail for its claim.

**Layer 2 verdict:** findings — 2

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 _Accept the remaining_ keeps everything (CHECKED; older, both clients) | `ReviewDialogue.java:563-585`, `EpicView.svelte` `acceptRemaining` | `r`, then `y`, with an item proposed for a plan | the question says "Take the proposal for these N items?", the item is kept; the list does not show the proposals, though `19-actions.adoc:416` says so | major |
| L3-2 A refused creation is announced as started (CHECKED; older, both clients) | `StartDialogue.java:822-848`, `StartView.svelte:985-998` | the runtime refuses `create`, for example because the edited id is taken | by specification the entry returns to `start.ready` with `commit_refused`; both clients print "has started". The mock cannot show it: it answers a success with `start.ready` too | major, latent |
| L3-3 The held prompt drops what it does not know and is not drawn again (CHECKED; older) | `AnswerCommand.java:1532-1553` | `Enter`, `q` or `1` while the chat holds the answers; a reply that ends meanwhile | nothing is said; the decision of 2026-12-15 (print it again when the reply ends) is not built; `l` says "stays open" also for a decision closed meanwhile | minor |
| L3-4 A waiver refused `conflict` is asked again without being printed again (new) | `AnswerCommand.java:938-965` | the request changed meanwhile | the operator answers a text he has not seen; the reason is typed again | minor |
| L3-5 A refused `interpret` ends the dialogue (older) | `AnswerCommand.java:1241` | own words, and the role fails | the typed words are lost | minor |
| L3-6 The band `no consensus` is not printed (new) | `AnswerCommand.java:2133-2140` | a vote without consensus and without a majority | "Votes: split." | minor |
| L3-7 The review ends at a refused act (older) | `ReviewDialogue.java` | a refused keep or drop | the dialogue ends, a drop reason is lost, _accept the remaining_ can stop halfway | minor |

**Layer 3 not shown by reading:** no test was run by the orchestrator; the lane's captures were taken before the review fixes of #958 and not repeated.

**Layer 3 verdict:** findings — 7 and the list below

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | dependencies, generic catch, Generators, timer waits | conforms | leaves, in the parts read |
| CLAUDE.md | `Co-Authored-By` trailer | deviates in #958 and #959 | the lane says a session instruction replaced it |

## Minors kept here (no deliverable)

`b` at the confirmation takes the later answers away; `?r` prints nothing without a rationale; `q` and `b` become a note at the note prompt; a missing size prints "0 bytes"; accepting a changed file does not print "cannot be undone" at the question; line breaks in untrusted hold texts are kept; after `b` on a draft, promoting another item stages the waiting one; `n` at _finish_ leaves; hold times carry no date; a broken connection prints "Error reading interactive input" before the true cause; the text after a release says the lesson "waits for its release"; `22-texts-actions-keys.adoc:14` names `c` where the catalogue has `i`; `18-starting.adoc:264-265` and `shared/starting-work.adoc:116` describe creation naming files changed since the preview, which no contract carries; the dissent line breaks inside a word at 80 columns; the web app titles every overdue hold "a wait is overdue".

## Metrics and Anomalies

- Tokens: `unknown`. Models `claude-fable-5-2`, `claude-opus-5-6`.
- #959 exists because a reviewer's wish moved an agreed text (TE-197) and the lane followed it without reading the finding. The leaf looked for more such cases and found none.
- The review gate counted 0 review-body findings where there were 28 (the known fault, reported to plan-marshall).

## Routing and Merge Behavior

- Review: one CodeRabbit review of #952 (10 threads, 15 body findings), one of #958 (10 and 13), one thread on #959; all answered. The commits after those reviews were seen by no bot. Sourcery refused the size, then its quota was used up.
- CI: all five workflows of `main` green at `7ec0b4e5`'s successors `f3ac21cb` and `fce67e32` (CHECKED).
- Sonar: 0 open new issues, new coverage 90.6 % and 91.9 % (lane-reported).

## Follow-Ups

- L1-1 to L1-3, L3-1 to L3-7: PLAN-39. L1-4: a question to the hub, `owner-register.md`.

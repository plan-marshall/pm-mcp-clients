# Landing Analysis: PLAN-244 — the start's chat in the shared dialogue, the old start-chat types gone

epic: ui-improvements
workstream: WS-07
pr: #762 (merge commit `c7616d31aabc9b2494cdcbac5815a2ab183c3443`, merged 2026-12-07, branch `feature/244-cli-start-chat-dialogue`)

> Landing record for one shipped plan (Part A of PLAN-140). Runbook lane (sender `rb-244-cli-start-chat-dialogue`, message `-001.md`, created 2026-12-07T22:43:10Z, drained in the round "analyze, land and emit" of 2026-12-08). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged tree through `git show c7616d31:`. The lane's facts are leads: its progress file, `guard.log`, build logs and capture files were not opened. 43 files, +569 −1901 against the true base `2a139b34` (`a02a68fe` is not the merge base: #760 and #763 landed in between).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 the start's chat in the shared dialogue | shipped as specified, with an under-scoped spec (H1) | `StartDialogue.java:897-906` runs `WorkChatDialogue.run(context, prompt, "entry", entryId, displaySubject, false)`; `h` is guarded by `entry.recipe()==null` (`:312`); an empty first line throws `StartLeftException` (`WorkChatDialogue.java:559-561`), prints the "left" line and exits 0 (`:318-321`), nothing posts `/chat/end`; DESCRIPTION proposals go through `start.chat.proposed` and `start.chat.stored` |
| D1 `chatRoutes` entry case | shipped | `WorkActionsClient.java:639-645`, `prefix` at `:785-791`; the mock serves `/api/v1/entries/{id}/events` |
| D1 the poll stops on an interrupt | **Done-when met on dead code only** (L2-1) | the fix at `StartApi.java:156-163` and the test (`StartApiTest.java:300-345`) guard `entryChatTurn`, which no production code calls any more; the poll the start chat runs is `WorkActionsClient.awaitReply` (`:577-606`), interrupt-aware before this plan, with no entry-chat test |
| D1 tests | present, all can fail | `chatOfferingRule`, `untrustedSourceAndReplyMarkedUntrusted`, `chatAcceptsTheProposal`, `chatEmptyFirstLineLeavesAndKeepsIt`, `chatOpensAndReads`, `epicStartChatUsesSharedDialogue`, `WorkActionsClientTest.reachesEntryChatRoutes` (without the entry case `chatRoutes("entry")` falls to `default -> plan`); no negative control for an unscreened outside source (L2-7) |
| D2 the old types and texts leave | shipped as specified, with two leftovers (L2-1, L2-4) | `git grep -w` for `ChatDialogue` and the seven types finds nothing in `pm-api`, `pm-operator`, `pm-mock-runtime`, `pm-web-app`, `pm-web-e2e` or `doc`; exactly the 14 listed `start.chat.*` keys are gone in en and de; the 8 kept keys stand in both packs; `CHAT_ROLE_UNQUALIFIED` stays |
| D3 evidence and documents | shipped | `ChatDialogueIT.startChatInEnglishAndGerman` asserts head, proposal, "stored", the "left" line, the accept POST and no `/chat/end` in en and de; `PLAN-244.txt` is the 4-line command list (captures are not committed, as for most sets); `18-starting.adoc` § `#chat` says "shared chat" and "an empty first line … leaves the chat … without ending it"; no deleted type or key remains in a document |
| Constraints | met except L2-2's wording and L2-5 | no new dependency, `@EnableGeneratorController` on `StartDialogueTest`, `StartApiTest`, `WorkActionsClientTest`, `ChatDialogueIT`; `@NullMarked` on both packages; no new production catch or throw of a generic exception; no new catalogue key |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (43 files, 9 deletions); the orchestrator re-read the load-bearing points at `c7616d31`: no production caller of `StartApi`'s chat methods (`git grep` at the merge commit: only `new StartApi(context)` at `StartDialogue.java:106` and `WorkActionDialogue.java:470`), the nominative `start.chat.subject` (`start.de.properties:43`) and the leave line (`operator.de.properties:377`), the IT expectation that pins it (`ChatDialogueIT.java:271`), the orphan `control.chat.wait_ended` (`control.en/de.properties:267`, no main-code user).
- **Verdict:** layer 1 sound; layer 2 confirmed with **two majors** and a vacuous-test minor that the rule treats as a deliverable; layer 3 one **user-visible German regression**. No blocker. The code is safe on `main`; the English texts read right.

### Layer 1 — Specified

- **L1-1 (info, H1 refuted as written):** the spec said the shared dialogue reaches the entry's chat "with no further change to `WorkChatDialogue`". The lane needed `ChatScopeKind.ENTRY` (`WorkChatDialogue.java:1386-1390`), `displaySubject` (`:170,:215`), `ProposalKind.DESCRIPTION` (`:1181,:1290`), the `"plan".equals(kind)` version guard (`:1300`, replacing `!"epic"`, which would have asked `planVersion` for an entry id) and a `StartPrompt` overload (`:279`). H2 (no web consumer reads the start chat link) and H3 (de keys mirror en) confirmed.
- **L1-2 (the spec contradicts itself):** D1 orders the poll of `StartApi` fixed, D2 orders `ChatDialogue` deleted; with `ChatDialogue` gone the poll has no caller (L2-1).

### Layer 2 — Implemented

- **L2-1 (major, re-read):** dead code. `StartApi.java:132 openEntryChat`, `:148 entryChatTurn`, `:176 entryChatPage`, `:185 isWriting`, `:200 answerEntryChatProposal`, `:214 endEntryChat`, `:56 REPLY_WAIT`, `:72` the two-argument constructor, `:336 ReplyWait` have no production caller. The interrupt fix and `StartApiTest:185-345` guard code the operator cannot reach. Failure scenario: a thread interrupt during a start-chat reply goes through `WorkActionsClient.awaitReply`, which has no test for kind `entry`, while the green interrupt test points at dead code.
- **L2-2 (major, layer 3 below):** the lane declined a CodeRabbit finding that is a real defect (see L3-1).
- **L2-3 (minor, a test that cannot fail, a deliverable by rule R22):** `StartStateResource` cannot emit a `chat` link any more, so `assertNull(state.link("chat"))` is vacuous at `pm-mock-runtime/src/test/java/de/planmarshall/mock/StartContractTest.java:217,227` and `StartScenarioTest.java:818,863,878`.
- **L2-4 (minor, a false text):** `control.chat.wait_ended` (`control.{en,de}.properties:267`) has no user left (it served the deleted `ChatDialogue`) and says "an empty line ends the chat and stops the reply", which is false now. D2 named `start.chat.*` only, which is why it survived.
- **L2-5 (minor):** `WorkChatDialogue.java:923` hard-codes `outcome=other` for `ENTRY_CLOSED`, so the user reads "The request was abandoned" even when the entry was started on another device. Pre-existing line, newly reachable by the start chat; `ChatEndedEvent` carries no outcome, so the lane is right that the event cannot decide it.
- **L2-6 (minor, an undecided behaviour change):** Ctrl+C inside the start chat is now swallowed (`WorkChatDialogue.java:314-317`, `return new Outcome(0, …)`) and the user lands back at `start.sources`; before, the interrupt propagated to `StartDialogue:143-144` and the verb ended with `EXIT_INTERRUPTED`. It follows the shared dialogue's convention (`04-console.adoc#console-dialogue-handoff`: q and Ctrl+C both leave it back to the view); no spec line or test names it.
- **L2-7 (minor):** `chatOfferingRule` has positive controls only for the stored-source and outside-source cases; the "each outside source screened" half has no negative control although the mock has a fixture (`start.unscreened`, `projects-and-start.json:3478`). The handler guards a recipe (`entry.recipe()==null`, `:312`), the renderer shows `h` by `chatAvailable` alone (`StartRenderer.java:102`, `StartDialogue.java:337`): a recipe entry reporting `chatAvailable=true` would show "Chat" and then answer "h is not offered here".
- **L2-8 (minor, outside the surface):** `OperatorContext.java:424-427` forces UTF-8 on all four JLine terminal encodings for every CLI command; sound for UTF-8 locales, `Glyphs.asciiMode` still reads the environment, but in a non-UTF-8 terminal input and output are now decoded as UTF-8; no test covers the private default. Whether the fix was needed (a PTY without an installed locale made JLine fall back to ASCII, the lane says) is not shown by reading.
- **L2-9 (info):** the entry branch of `WorkActionsClient.prefix` is exercised only through `openEvents`; `readActions` (`:85`) and `act` (`:166`) for `entry` are not. The entry chat reuses plan-worded messages (`control.chat.lapsed`, `changed_since` with `{plan}` = the display subject; `resolveVersion` returns `?` for an entry): reachable only if the server lapses or conflicts a description proposal, not shown.
- Not shown by reading: every unit test, the ITs (`ChatDialogueIT` en/de, `ScreenCaptureIT -Dpm.screens=PLAN-244`), `-Pcoverage`, `RawEscapeGuardTest`, `LiteralTextGuardTest`, `TestSourceRulesTest`, the Sonar read, the real daemon (`pm-mcpd`) still sending a `start.chat` member (`StartStateResource.fromJson` is strict, `requireOnlyKnown`, now without `chat`).

### Layer 3 — Correct

- **L3-1 (major, re-read):** the German leave line is ungrammatical on every empty-first-line leave. `start.chat.subject` (`start.de.properties:43`) is the nominative "`{kind, select, plan {ein neuer Plan} other {ein neues Epic}} in {project}`"; it is passed as `{subject}` into prepositional German messages. The worst: `operator.actions.chat.left` (`operator.de.properties:377`) "Chat verlassen; er bleibt bei {subject}." prints "Chat verlassen; er bleibt bei **ein neuer Plan** in X." Other carriers: `control.chat.ended` (`control.de.properties:257`), `new_confirm.body` (`:306`), `ended_elsewhere` (`:307`), `carried` (`:309`), `operator.de.properties:541` (`lines_folded`, named by the leaf, not re-read). It is a regression: the deleted `start.chat.kept` read "bei einem neuen Plan". `ChatDialogueIT.java:271` expects "bei ein neuer Plan in pm-mcp-clients", so the IT pins the defect. The lane's reason for declining ("constrained by D2 deleting `start.chat.kept` and retaining `start.chat.subject`") does not hold: D2 fixes which keys stay, not the wording of the carrier messages; a dative select argument or a rewording is allowed. English reads right.
- The empty first line leaves and **keeps** the chat (no `/chat/end`), as D1 asks. The offering rule, the untrusted marking and the stored description follow the spec by reading.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| tests draw input from `Generators` with `@EnableGeneratorController` | conforms | four classes carry it; `StartCatalogueTest` takes no input (its key list is the expectation); scenario ids and key scripts are fixtures |
| no generic `Exception` in production code | conforms | the one new catch is `OperatorRefusedException` (`StartDialogue:903`) |
| catalogue text in en and de | conforms as to presence, **not as to grammar** | no new key; the carried de wording is L3-1 |
| `@NullMarked` | conforms | `operator/package-info.java:15`, `actions/package-info.java:22` |
| no timer wait in a test | conforms | Awaitility; `StartApiTest:307` uses a 10 s pause, so a regression stalls up to 10 s |
| ZERO Sonar | PR-level confirmed by the lane (0 open new-code issues, gate `OK`, two `java:S1192` fixed in `ef232c87`), not shown by reading; see Anomalies for `main` | |
| the co-author trailer on every commit | one commit (`9741c203`) omitted it (the lane says so); the squash merge carries the PR's own message | not a code matter |

## Minors kept here (no deliverable)

L2-5, L2-6, L2-7, L2-8, L2-9. L2-1, L3-1 (and L2-2), L2-3 and L2-4 are a blocker-free but false-claim or cannot-fail set and become deliverable 6 of PLAN-140 (folded by the orchestrator, see Follow-Ups).

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`, `model=unknown`, `effort=unknown`, `harness=antigravity`): `inbox landing-check` reports `complete: false` with three missing keys (`total_tokens`, `model`, `effort`), the harness gap of decision 8 (2026-11-23) in another harness. `plugin_version=0.1.0`, `executor_version=0.1.2248`. `surface_delta` is `unmeasured` (neither declared nor realized surface supplied).
- The lane's own deviations: `guard: none on this harness (unenforced)`; one pipe with `sed` and `javap … | rg` pipes instead of file tools; commit `9741c203` without the trailer; one operator question about a queued marshalld job (answer: wait 300 s).
- Two Linux CI failures at `bec25496` and `ef232c87` (`ChatDialogueIT.startChatInEnglishAndGerman:284`, `du  ?` for `du  ›`: JLine fell back to non-UTF-8), fixed in `76b69282` through the `OperatorContext` change (L2-8).
- **The Sonar gate of `main` is still red** (`new_reliability_rating` 3 at `5edb8e99`, `Maven Build` failure at `c7616d31` and `5edb8e99`); the Open Defect of the PLAN-72 landing, routed to PLAN-245 (running).

## Routing and Merge Behavior

- Review: CodeRabbit (required) refused on quota twice, re-triggered once after the cooldown and reviewed `76b69282` (merge risk Low; two findings, both declined with reasons: the German dative, which L3-1 shows is a real defect, and `ENTRY_CLOSED`, L2-5); Sourcery refused on quota (optional). `runbook_lane review-gate --pr-number 762` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`: identical to the landing.
- CI at the merge commit: `Integration Tests`, `Theme Readability Audit`, `Scorecard` success; `Maven Build` failure (the `main` Sonar gate).

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 762
- [x] row `landing` stamped `landings/PLAN-244.md`
- [x] row `plan_marshall_plan_id` stamped `rb-244-cli-start-chat-dialogue`
- [x] spec `plans/PLAN-140-cli-chat-places.md`: landing note and deliverable 6 (the residue)
- [x] epic.md narrative reconciled
- [x] resume anchor updated
- [x] `queue-view.md` regenerated
- [x] inbox message archived

## Follow-Ups

- **D6 of PLAN-140 (folded, orchestrator decision, confidence 74):** the German dative for the six carrier messages with the `ChatDialogueIT` expectation moved; the dead `StartApi` chat surface deleted and the interrupt guarantee tested on `WorkActionsClient.awaitReply` for `entry`; `control.chat.wait_ended` deleted; the vacuous `link("chat")` assertions removed.
- L2-5 to L2-9 stay in this record (rule R22: minors). L2-6 (Ctrl+C) is decided as accepted: it follows `04-console.adoc#console-dialogue-handoff`; no change.
- The German dative of the shared retention messages, and an outcome field on `ChatEndedEvent`, are the two follow-ups the lane named on the PR; the first is D6, the second is upstream (`ChatEndedEvent` lives in `pm-api`'s wire contract with the daemon) and is raised only on the operator's word.

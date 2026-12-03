# PLAN-213: An Absent blocks Reads as Unknown in Both Clients

epic: ui-improvements
workstream: WS-01

> Staged plan spec, one shippable unit of work, for the `runbook` lane. Staged 2026-11-29 on the operator's decision of the handle-open run ("1"), recorded in epic.md at the Open Defect "PLAN-197 landed (2026-11-27, #591 `86f31c88`)" (`→ DECIDED 2026-11-29`: "a small runbook plan `blocks-absent-one-rule`"). Its sources are `landings/PLAN-197.md` L3-1 to L3-4, and the routing of PLAN-195 L3-2 to this plan (entry "PLAN-195 landed", `→ ROUTED 2026-11-29`). The engine question it leaves open is `briefs/engine-contract-questions.md` question 1. Grounded at `origin/main` `0dad9a66`.
> This spec is SELF-SUFFICIENT. **It adds no dependency.** Line numbers are at `0dad9a66`.
> **Re-grounded 2026-12-03 at `origin/main` `99bda03b`.** Behaviour claims hold; only anchors moved. **The orchestrator's decisions at emission (2026-12-03, defaults; the operator may overrule): D5 is NOT taken (its own stop rule fires, see below); `ConsoleNotice` keeps its summary/title fallback.**
> - Java anchors that hold: `DecisionEnvelope :180/:82/:36`; `NeedsOperatorItem` `blocksOf :137-143`, `BLOCKS_OTHER :63`, `:69`, Javadoc `:37-39/:129-135`; `DecisionBlockWords` `keyOf :41-47`, `text :54-56`; `QuestionsCommand :138`; `ConsoleNotice :584`; `OverviewFormatting :402`.
> - Moved: `AnswerCommand :234` -> `:240` (#683); `WorkChatDialogue :1271` -> `:1451` (#677, `showDecisionStatus`); `OverviewFullScreenApp :580` -> `:583`; `common.unknown :409` -> `:412` (en and de).
> - Web moved: `client.ts :117` -> `:118`, `:1199` -> `:1200`, `getDecisions :3926` -> `:3946`; `attention.ts` `?? ''` `:143` -> `:156`. Held: `decisionBlocks.ts :31-33`; `DecisionView :302/335/1573`; `InboxView :127`; `needs-and-find.adoc :55-61`.
> - D1 also changes the existing pin `DecisionRecordsTest.shouldDefaultAbsentMembers` (`:57-69`, "plan" at `:69`): rewrite it with the new test.
> - REFUTED (D2): `QuestionsCommand` reads the raw map and already maps null to the unknown word, so an absent-`blocks` case there passes at the base: use `mutation-after` for it, not `test-first`.
> - REFUTED (D2): `ConsoleNotice.summaryOf` (`:581-587`) reads the raw event map and falls back to summary or title when `blocks` is absent; D1 does not reach it. Decision: keep the fallback, test the `nothing` case only, and state in the PR that the notice reader is raw-map and outside D1's reach.
> - **D5 (Amendment 2026-11-30) blocked by its own stop rule:** `control.chat.line.decision_opened` (`control.{en,de}.properties:319`) ends in `other {}`, so no value renders `common.unknown` without a catalogue change, which the Amendment forbids; `ChatRegistryBlocksTest.fallsBackToNothing :29-31` is the pin D5 would replace. Decision: D5 is out of this plan (the mock keeps its `nothing` fallback); report it in the landing as open for the operator.
> - Nine test files assert the plan wording (`ChatTextsCatalogueTest`, `AnswerDirectFormTest`, `ConsoleNoticeTest`, `NeedsItemCommandsTest`, `PmConsoleBehaviourTest`, `QuestionsCommandTest`, `WorkChatDialogueTest`, `OverviewFormattingTest`, `ConsoleNoticeIT`); the ones read carry an explicit `"blocks": "plan"`; the build shows any fixture that relied on the default: check at the red step.
> - JUnit (PLAN-229): none of the touched test classes shares state; no `@ResourceLock` needed (a German case runs through the `LANG` environment map; through `PmOperator.run` follow `PicocliLanguageTest`). The mock orders by `!"nothing".equals(blocks)` (`MockRuntimeEngine:7980-7981`): "other" counts as blocking there, harmless.
> - Web: `blockWordText` is imported by `DecisionView.svelte` and `InboxView.svelte`, both mounted; `decisionBlocks.test.ts` does not exist (new, as stated). No `.svelte` file is edited, so the vocabulary lint (PLAN-227) is not touched.
> - Overlaps: PLAN-179 and 203 merged; PLAN-204 (`client.ts`) staged. The engine question stays open.

## Objective

A decision or a needs item without `blocks` is handled three different ways today:
- **The web crashes:** `blockWordText` calls `.trim()` on its argument unguarded (`display/decisionBlocks.ts:31-32`). It has four callers: `DecisionView.svelte:302,335,1573` and `InboxView.svelte:127`. A decision without `blocks` therefore throws and breaks the list (L3-2).
- **The terminal defaults to "plan":** it reads an absent value as `"plan"` (`DecisionEnvelope.java:180`), so `answer` prints "blocks the plan" while `questions` prints the unknown word (L3-1).
- **The terminal refuses the page:** it refuses a whole needs page for one item without `blocks` (`NeedsOperatorItem.java:137-141`, L3-3). The web shows that row with the unknown word (`stores/attention.ts:143`).

The rule (the operator, 2026-11-29): an absent `blocks` shows the unknown word (`common.unknown`) everywhere. No crash, no default, no refused page. One design line states it, and absent-value tests fill L3-4.

Whether pm-mcp-core ever omits `blocks` is `briefs/engine-contract-questions.md` question 1. The rule holds either way; an engine guarantee would reduce it to a guard.

This reverses one Done-when of PLAN-197: D1(a), "a missing `blocks` fails". The pin is `NeedsAndFindContractTest.java:151-158`. The operator's decision of 2026-11-29 supersedes it.

## Deliverables

1. **`pm-api` reads an absent `blocks` as unknown (L3-1, L3-3)**
 - What:
 - `NeedsOperatorItem.blocksOf` (`:137-144`) reads an absent or blank `blocks` as `BLOCKS_OTHER` (`:63`), the arm a value outside the vocabulary already takes, instead of throwing.
 - `DecisionEnvelope.fromMap` (`:180`) drops the `"plan"` default and reads an absent or blank value the same way.
 - One spelling for both records: `NeedsOperatorItem.BLOCKS_OTHER`. The records stay non-null (`DecisionEnvelope.java:82`, `NeedsOperatorItem.java:69`).
 - If D1's read shows that a wire writer re-serializes such a record (HYPOTHESIS below), use a nullable `blocks` omitted on write instead, for both records, and say why in the PR.
 - The Javadocs (`NeedsOperatorItem.java:37-39,129-135`; `DecisionEnvelope.java:36`) state the rule.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:javadoc, pm-dev-java:java-null-safety, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `NeedsAndFindContractTest`: `blocksIsRequired` (`:151-158`) is replaced by a test that an item without `blocks`, and one with a blank `blocks`, reads as `other`. Item fields come from `Generators` and the class gains `@EnableGeneratorController`. It fails on a revert (evidence order: `test-first`).
 - `DecisionRecordsTest`: a decision without `blocks` reads as `other`, never `plan`. It fails with the `"plan"` default restored (evidence order: `test-first`).
2. **The terminal shows the unknown word for an absent `blocks` (L3-1, L3-3, the terminal half of L3-4)**
 - What:
 - With D1, `DecisionBlockWords` (`:38-56`, it already maps `null` and unknown to `common.unknown`) reaches every terminal reader with the unknown word: `AnswerCommand.java:234`, `QuestionsCommand.java:138`, `ConsoleNotice.java:584`, `WorkChatDialogue.java:1271`, `OverviewFormatting.java:402`.
 - Add no second mapping.
 - A needs page that holds one item without `blocks` is shown, that row with the unknown word.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing
 - Done when:
 - `AnswerDirectFormTest` (beside `:318-331`): `answer` on a decision without `blocks` prints `unknown` (en) and `unbekannt` (de), and never "blocks the plan". It fails with D1's `DecisionEnvelope` change reverted (evidence order: `test-first`).
 - `QuestionsCommandTest`: an absent-`blocks` case that fails at the base. The existing unknown assertion passed at the base (L3-4) (evidence order: `test-first`).
 - `ConsoleNoticeTest` gains a `nothing` case and an absent case (evidence order: `mutation-after`, the failing mutation named).
 - A terminal test of the needs list (where the overview reads it; HYPOTHESIS below): a page with one item without `blocks` is shown, not refused. It fails with D1's `NeedsOperatorItem` change reverted (evidence order: `test-first`).
3. **The web shows the unknown word for an absent `blocks` (L3-2, the web half of L3-4)**
 - What:
 - `blockWordText` (`display/decisionBlocks.ts:31-34`) accepts `string | null | undefined` and returns `common.unknown` for an absent or blank value.
 - The four callers stay as they are.
 - The `blocks` member of `DecisionEnvelope` and `NeedsOperatorItem` in `api/client.ts` (`:1199`, `:117`) says the wire may omit it (`blocks?: string | null`), so the type no longer promises what `getDecisions` (`:3926`) does not check.
 - `stores/attention.ts:143`'s `?? ''` may then go; it may also stay.
 - Persona: plan-marshall:persona-implementer
 - Skills: pm-dev-frontend:javascript, pm-dev-frontend:jest-testing
 - Done when:
 - `display/decisionBlocks.test.ts` (new):
   - each vocabulary value has its word, and `nothing` reads `decision.blocks.none`;
   - an unknown value, `''`, `undefined` and `null` give `common.unknown`;
   - nothing throws.
   - It fails with the guard reverted (evidence order: `test-first`).
 - `DecisionView.test.ts`: a decision without `blocks` renders in the list and in the detail with the unknown word, and the list still renders its other rows. It fails on a revert (evidence order: `test-first`).
 - `InboxView.test.ts`: an item without `blocks` shows the unknown word (evidence order: `mutation-after`; `attention.ts:143` already guards it).
4. **One design line, and the engine question named**
 - What:
 - `doc/design/shared/needs-and-find.adoc` § What It Blocks (`:55-61`) gains one bullet: `blocks` absent: the unknown word (`common.unknown`) in both clients, for a decision and for an item; never a default, never a refused list.
 - The PR body and the landing message name `briefs/engine-contract-questions.md` question 1 ("Is `blocks` ever omitted?") as still open, and say the rule stands either way.
 - Persona: plan-marshall:persona-documenter
 - Skills: pm-documents:ref-asciidoc, pm-documents:ref-documentation
 - Done when:
 - The line passes `pm-documents:ref-asciidoc` `validate` and `verify-links`. Under the runbook lane, `pm-documents:ref-documentation` `docs review` runs clean in place of `trace.py` (evidence order: `none`).

## Standing Constraints

- **Svelte standards (the operator, 2026-11-29).** Before the first change to a `.svelte` file or a Svelte module (`*.svelte.ts`, a store, a rune-based module), load the skill `svelte-core-bestpractices` and apply it as a standard beside `pm-dev-frontend`. It is a global skill without a bundle (`~/.agents/skills/svelte-core-bestpractices`, linked from `~/.claude/skills/`), so it is deliberately NOT on the `Skills:` lines: the lane probes those as `bundle:skill` in its own install and would stop with `named_skill_not_found`. A harness that cannot load it is a blocker reported to the operator, never a silent skip. Where it and this repository disagree, the repository wins (`CLAUDE.md` Web Standards, the design of `doc/design/`, no new dependency). The landing report states `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- **Modern Web Guidance (the operator, 2026-11-29).** Before the first change to HTML, CSS or client-side code of `pm-web-app`, also load the global skill `modern-web-guidance` (`~/.agents/skills/modern-web-guidance`, installed with `npx skills add GoogleChrome/modern-web-guidance -g` at the vetted commit `2b4aa13`; `pm-web-app/doc/developer/modern-web-guidance.adoc`). For the same reason, it is not on the `Skills:` lines.
- Use only its `search` and `retrieve`, and run every call with the telemetry off: `DISABLE_TELEMETRY=1 npx -y modern-web-guidance@latest search "<query>" …`.
- Never run `legacy-scan`, `set-allow-volatile-features` or `set-allow-origin-trials`, and never commit a `.mwgrc`.
- A guide is a pattern for plain HTML: adapt it to Svelte, never paste it. It never adds a dependency or overrules `CLAUDE.md`, the design of `doc/design/` or the web app's objective checks.
- Name the guides applied in the landing report, with the id and one line each.
- A harness that cannot load the skill or run its search is a blocker reported to the operator, never a silent skip.
- **Build and test through Maven only** (`CLAUDE.md`). At the head:
- `./mvnw -pl pm-api,pm-operator,pm-web-app verify -am`;
- `PM_MOCK_WEB_PORT=22130 PM_WEB_PORT=22131 ./mvnw -pl pm-web-e2e verify -Pe2e -am`;
- `./mvnw -pl pm-api,pm-operator verify -Pcoverage -am` (minimum 80 %);
- the full `./mvnw verify`;
- `./mvnw verify -Ppre-commit`, with every rewrite reviewed and committed.
- Run that command yourself, as written. The build server's `quality-gate` canonical runs plain `./mvnw verify` without `-Ppre-commit` (Open Defect PLAN-198 L3-1), so a green `quality-gate` job is not this gate; name the job or log of the `-Ppre-commit` run in the landing report.
- **Ports of this plan:** mock web port `22130`, app port `22131` (`AGENTS.md` § Ports). An assigned port in use is a blocker. Never stop or reuse a process this worktree did not start.
- **No browser check.** No scenario may serve a decision or an item without `blocks` (`ScenarioBlocksVocabularyTest`, the PLAN-197 rule), so the absent case cannot be shown on the mock; the unit tests above are the evidence. Do not add such a fixture.
- **No new dependency or plugin.** Code standards of `CLAUDE.md` (Java 25, no generic `Exception`, JUnit 5 only, no Mockito, input from `Generators` with `@EnableGeneratorController`, the expected catalogue text literal). Web standards of `CLAUDE.md`: no timer wait in a test; text only through text-treating sinks; no `{@html}`. Pre-1.0: no compatibility shim. No new catalogue key: `common.unknown` exists (`common.{en,de}.properties:409`).
- **Tests never read documentation** (ADR 002): no test reads a `.adoc` file.
- **Keep the change minimal:**
- The readers of `blocks` only.
- The other PLAN-197 minors stay open: L3-5 (hand-written input in its tests, beyond the classes this plan touches) and L3-6 (the e2e gate).
- The mock's own fallback `ChatRegistry.blocksOf` → `nothing` (`ChatRegistry.java:1378-1385`) is the server side and is not changed here (see Notes of the drafting).
- **ZERO Sonar findings** on the new code of the pull request (SonarCloud `plan-marshall_pm-mcp-clients`), read at the head after the push:
- State `sonar_open_new_issues=N` in the landing message (`unknown` for a failed read, never `0`).
- No `NOSONAR`.
- **The merge rule** (`CLAUDE.md`, Git Workflow): the plan merges its own pull request once the gates hold:
- every review thread replied to and resolved;
- one CodeRabbit review on some head;
- build and Sonar green.
- Commits end with `Co-Authored-By: plan-marshall <noreply@cuioss.de>`; no generator footer.
- If CodeRabbit refuses on quota, wait out the window and trigger it once more. Ask the operator only if it still refuses.
- **Commit each red test before its fix**, review fixes included, so the test-first order shows in the history and not only in a local log.
- **Other plans:** whichever merges second merges `main` and keeps both changes. Never touch another plan's branch.
- **The landing message** states every claim with line numbers re-read at the merged tree.

## Claim Labels

- OBSERVED: `blockWordText` trims its argument unguarded — read at `pm-web-app/src/lib/display/decisionBlocks.ts:31-32`; its callers at `pm-web-app/src/lib/views/DecisionView.svelte:302,335,1573` and `pm-web-app/src/lib/views/InboxView.svelte:127`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: decisionBlocks.ts:31-32 blockWordText(blocks: string) does blocks.trim() unguarded; callers DecisionView.svelte:302,335,1573 and InboxView.svelte:127.
- OBSERVED: the web types declare `blocks: string` required — read at `pm-web-app/src/lib/api/client.ts:117` (`NeedsOperatorItem`) and `:1199` (`DecisionEnvelope`); the needs store guards with `?? ''` — read at `pm-web-app/src/lib/stores/attention.ts:143`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: client.ts:117 blocks: string (NeedsOperatorItem, doc 'Never absent') and :1199 blocks: string (DecisionEnvelope); attention.ts:143 blocks: item.blocks ?? ''.
- OBSERVED: `DecisionEnvelope.fromMap` defaults an absent `blocks` to `"plan"`, and the constructor requires a non-null value — read at `pm-api/src/main/java/de/planmarshall/api/decision/DecisionEnvelope.java:180`, `:82`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DecisionEnvelope.java:180 requireNonNullElse(string(map, BLOCKS_KEY), 'plan'); constructor requireNonNull(blocks) at :82.
- OBSERVED: `NeedsOperatorItem.blocksOf` throws on an absent or blank `blocks` and maps an unknown value to `other` — read at `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorItem.java:137-144`, `BLOCKS_OTHER` `:63`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NeedsOperatorItem.java:137-144 blocksOf throws JsonFormatException on null or blank blocks, maps unknown to BLOCKS_OTHER (declared :63).
- OBSERVED: `DecisionBlockWords` already maps `null` and unknown values to `common.unknown`, and the five terminal readers call it — read at `pm-operator/src/main/java/de/planmarshall/operator/DecisionBlockWords.java:38-56`; `AnswerCommand.java:234`, `QuestionsCommand.java:138`, `ConsoleNotice.java:584`, `WorkChatDialogue.java:1271`, `overview/OverviewFormatting.java:402`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: DecisionBlockWords.java:41-56 maps null and unknown to common.unknown; callers AnswerCommand:234, QuestionsCommand:138, ConsoleNotice:584, WorkChatDialogue:1271, OverviewFormatting:402.
- OBSERVED: a test pins the refusal — read at `pm-api/src/test/java/de/planmarshall/api/overview/NeedsAndFindContractTest.java:151-158`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NeedsAndFindContractTest.java:151-158 blocksIsRequired asserts JsonFormatException for an item without blocks.
- OBSERVED: `common.unknown` exists in en and de — read at `pm-api/src/main/resources/messages/common.en.properties:409`, `common.de.properties:409`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: common.unknown exists at common.en.properties:412 (unknown) and common.de.properties:412 (unbekannt); drifted from 409.
- OBSERVED: the design names `nothing` and every other value, but not an absent one — read at `doc/design/shared/needs-and-find.adoc:55-61`
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: needs-and-find.adoc:55-61 names nothing (decision.blocks.none) and the other five values; says nothing about an absent value.
- OBSERVED: the engine question is open — read at `.plan/orchestrator/ui-improvements/briefs/engine-contract-questions.md`, question 1
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: engine-contract-questions.md:12-17 question 1 'Is blocks ever omitted...' is listed with no answer recorded.
- HYPOTHESIS: no wire writer re-serializes a `DecisionEnvelope` or `NeedsOperatorItem` read from an absent value (every scenario carries `blocks`, `ScenarioBlocksVocabularyTest`) — confirm by reading the mock's decision and needs routes at D1; if refuted, take the nullable-and-omitted variant
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: ScenarioBlocksVocabularyTest.java:59-104 fails when any decision or needs item of any shipped scenario lacks blocks; the mock re-serializes via fromMap/toMap (MockRuntimeEngine.java:4477,7976) but never sees an absent value.
- HYPOTHESIS: the terminal reads the needs list through `NeedsOperatorItem.fromMap`, so D1 alone lifts the refused page — confirm with D2's needs-list test, and name the test's home in the PR
  - verdict: corroborated | checked_at: 46c6977d4198de45485a475802c8b811acadcc50 | by: ui-improvements/cleanup | rescoped: n/a | evidence: NeedsCommand.java:75 and OverviewFullScreenApp.java:580 parse via NeedsOperatorPage.fromJson, which calls NeedsOperatorItem.fromMap (NeedsOperatorPage.java:91), the refusal site; only the planned D2 test is not yet present.

## Expected Surface

- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/overview/NeedsOperatorItem.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/main/java/de/planmarshall/api/decision/DecisionEnvelope.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/overview/NeedsAndFindContractTest.java` — present at `0dad9a66`
- OBSERVED: `pm-api/src/test/java/de/planmarshall/api/decision/DecisionRecordsTest.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/AnswerDirectFormTest.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/QuestionsCommandTest.java` — present at `0dad9a66`
- OBSERVED: `pm-operator/src/test/java/de/planmarshall/operator/ConsoleNoticeTest.java` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/display/decisionBlocks.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/api/client.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/DecisionView.test.ts` — present at `0dad9a66`
- OBSERVED: `pm-web-app/src/lib/views/InboxView.test.ts` — present at `0dad9a66`
- OBSERVED: `doc/design/shared/needs-and-find.adoc` — present at `0dad9a66`
- HYPOTHESIS: `pm-web-app/src/lib/display/decisionBlocks.test.ts` — new
- HYPOTHESIS: `pm-operator/src/test/java/de/planmarshall/operator/overview/OverviewFormattingTest.java` (or the needs reader's test) — the home of D2's needs-page test
- HYPOTHESIS: `pm-web-app/src/lib/stores/attention.ts` — only if the `?? ''` goes

## Dropped at Grounding

- **PLAN-195 L3-2** (the `decision.blocks` branch of `ChatRegistry.blocksOf` untested): already covered on `origin/main`. `ChatRegistryBlocksTest.readsTheNestedDecision` (`pm-mock-runtime/src/test/java/de/planmarshall/mock/runtime/ChatRegistryBlocksTest.java:41-44`) asserts `blocksOf(Map.of("decision", Map.of("blocks", "epic")))` is `epic`. `git log -S` shows it came with #591 (`86f31c88`, PLAN-197), after the PLAN-195 analysis.

## Dependencies and Sequencing

- **Depends on:** nothing that must land first.
- **Reverses** PLAN-197 D1(a)'s refusal of a missing `blocks` on the operator's decision of 2026-11-29. The PR body says so.
- **Overlaps** (code files shared; none reaches 5, so none blocks):
- PLAN-179 (running, #644): 1, `client.ts`.
- PLAN-203 and PLAN-204 (staged): 1 each, `client.ts`.
- PLAN-140 (staged): 0. It edits `AnswerCommand.java`, which this plan does not change; only `AnswerDirectFormTest` is touched.
- The routed `web-decisions-residue` (not staged): `DecisionView.svelte`. This plan does not edit it.
- **Adjacent to:** `briefs/engine-contract-questions.md` question 1. An answer from pm-mcp-core changes no code here.

## Amendment 2026-11-30 (the operator's answers to the open questions)

On the operator's answers of 2026-11-30 (epic.md, Decisions 2026-11-30 "OPEN QUESTIONS 1 TO 10 ANSWERED"). **This section binds over the body where they differ.**
- **Deliverable 5 (question 5): the mock follows the rule.** `ChatRegistry.blocksOf` (`pm-mock-runtime/.../ChatRegistry.java:1378-1385`) no longer reads an absent or blank `blocks` as `nothing`. It answers the value outside the vocabulary that the clients render as the unknown word (as deliverable 1 reads it), so the mock's narrative line names the unknown word instead of dropping the blocker. Its Javadoc (`:1370-1377`) states the rule. Read first which value the narrative line's catalogue select renders as `common.unknown`; if none does without a new key, stop and report (no new catalogue key). The Standing Constraint "The mock's own fallback … is not changed here" is superseded.
  - Persona: plan-marshall:persona-implementer. Skills: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing.
  - Done when: `ChatRegistryBlocksTest` has an absent and a blank case that read as the unknown value, never `nothing`, and each fails with the `nothing` fallback restored (evidence order: `test-first`). No scenario serves an absent `blocks` (`ScenarioBlocksVocabularyTest` stays).

## Hand-Off Command

Lane: `runbook` (run with opencode).

```text
/plan-marshall-runbook-lane plan=.plan/orchestrator/ui-improvements/plans/PLAN-213-blocks-absent-one-rule.md
```

## Write-Boundary

The session touches only its own repository source and tests. It creates NO file under `.plan/orchestrator/` other than its own `inbox/{sender}-{seq}` message; the orchestrator owns every other ledger write.

# Landing Analysis: PLAN-213 — An Absent `blocks` Reads as Unknown in Both Clients

epic: ui-improvements
workstream: WS-01
pr: #699 (merge commit `1be53b58`)

> Landing record for PLAN-213 `blocks-absent-one-rule`, a runbook-lane plan (sender `rb-213-blocks-absent-one-rule`, message `…-001.md`, created 2026-12-03T18:47:11Z, harness `opencode`, model `deepseek-v4.1-flash/high`, executor `0.1.2235`). Written after the message was checked against git and the merged tree (the message is a lead, never a fact). 15 files, all inside the Expected Surface or explicitly allowed by it. A level-3 read-only leaf read the diff in three layers.
> **The headline: the behaviour of all four deliverables is delivered; the lane's 3 of 4 is an over-literal self-grade of D4 (the Done-when says the design line "passes validate and verify-links", and the tools judge the whole file, which failed both before the change: `validate` gives the same 3 `missing_header` errors before and after, the new line adds no error and no link). The real gaps are two readers that still break the rule the new design line states ("never a default"), both declined on the plan's own recorded decision.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — pm-api | met | test-first (red log at `d953f9fd`) | `NeedsOperatorItem.blocksOf` returns `BLOCKS_OTHER` for absent or blank (`:138`); `DecisionEnvelope.blocksOf` (`:196-200`) uses the same constant (`:181`); `DecisionRecordsTest.shouldDefaultAbsentMembers` rewritten to "other"; `blocksIsRequired` replaced by `absentBlocksIsOther` (Generators, `@EnableGeneratorController`) |
| D2 — terminal | met | `AnswerDirectFormTest` and `NeedsCommandTest` test-first; `QuestionsCommandTest` and `ConsoleNoticeTest` mutation-after (both readers are raw-map and pass at the base) | `printsUnknownForAbsentBlocks` (en `unknown`, de `unbekannt`), `needsShowsAnItemWithoutBlocks`, `questionWithoutBlocks`, `absentBlocksKeepsTheSummary`; no second mapping added |
| D3 — web | met | `decisionBlocks` and `DecisionView` test-first; `InboxView` mutation-after (the spec allows it) | `blockWordText` takes `string \| null \| undefined` (`decisionBlocks.ts:34-37`), `client.ts:119` and `:1202` `blocks?: string \| null`, `attention.ts` drops `?? ''`; new `decisionBlocks.test.ts` (6 vocabulary rows, 6 unworded values) |
| D4 — design line | line met, the tool criterion not | order `none` as specified | `needs-and-find.adoc:62` carries the bullet as specified; `docs review` is clean; `verify-links` 11 broken links from the worktree and 1 from the main checkout, none from the line |

Evidence-order notes: the spec contradicts itself (D2's `QuestionsCommandTest` Done-when says test-first, its own re-grounding says mutation-after); the lane followed the re-grounding. The `AnswerDirectFormTest` red run aborts at the English assertion, so the German branch is seen green only (the lane says so).

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. 4 of 4 in behaviour; the lane's 3 of 4 stays as its own record.

### Layer 2 — Implemented
- Nothing weakened or deleted; no regex widened, no allowlist or baseline grown. `blocksIsRequired` was inverted on purpose (the spec reverses PLAN-197 D1(a)). No `.svelte` file edited. Web rules (no `innerHTML`, `{@html}`, timer waits) and Java rules (no Mockito, no generic `Exception`, `blocksOf` drops its `throws`) hold.
- Nit: `QuestionsCommandTest`, `ConsoleNoticeTest` and `AnswerDirectFormTest` use hand-written ids and JSON (the PLAN-197 L3-5 residue the spec keeps open); `NeedsCommandTest`, `NeedsAndFindContractTest` and `DecisionRecordsTest` use Generators.
- The merge commit ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (plus the author, from GitHub); no generator footer.

### Layer 3 — Correct
- L3-1 (MAJOR, declaration against behaviour): the new design line (`needs-and-find.adoc:62`) says "absent or blank: the unknown word in both clients ... never a default", and two readers break it. `ConsoleNotice.summaryOf` (`:582-584`) reads the raw map, so an absent `blocks` shows the summary or title, not the unknown word. `DecisionView.svelte:258` `isBlocking` (`!== '' && !== 'nothing' && !== 'task'`) treats `undefined` as blocking, so an absent decision sorts first as a blocker (out-of-vocabulary values already did). The lane declined both CodeRabbit findings on the plan's recorded decision and lists both as residue: not a delivery defect, but the line needs a carve-out or the readers a follow-up.
- L3-2 (minor): the two pm-api records disagree on a value outside the vocabulary: `NeedsOperatorItem` normalizes to "other", `DecisionEnvelope` keeps the wire spelling (its Javadoc says so) and normalizes only absent or blank. Both render as `common.unknown` everywhere checked.
- L3-3 (minor): an absent `blocks` on a decision now reserializes through `DecisionEnvelope.toMap` (`:103`) as `"blocks":"other"`. Safe today (`ScenarioBlocksVocabularyTest` bars such fixtures); if the engine ever omits `blocks` (engine question 1), the mock round-trip would write "other".
- L3-4 (minor): D5 of the Amendment is NOT delivered: the mock's `ChatRegistry.blocksOf` (absent to `nothing`) is unchanged, so the chat narrative still says "blocks nothing" for an absent blocker; the stop rule holds (`control.chat.line.decision_opened` ends `other {}`, which renders nothing). Recorded in the spec and the report; needs the operator's call on a catalogue change.
- Checked and fine: `common.unknown` is `unbekannt` (`common.de.properties:412`); wire key `blocks`, catalogue key `decision.blocks.none` behind wire value `nothing`, `BLOCKS_OTHER` is never a catalogue value, no new key; every other reader goes through `DecisionBlockWords` or `formatNeedsItemBlocks` (`AnswerCommand:240`, `WorkChatDialogue:1451`, `OverviewFormatting:402`, `NeedsCommand:133`, `ProjectsOverviewLevel:236`); `PlanView.svelte:273` and `AnswerCommand:1762` are safe.

### Conformance to the Project's Own Rules
- `guard: none` on this harness; skills by artefact only. The landing-time `runbook_lane resolve` failure is the stale agent worktree of this session (removed since).

## Declaration Currency

- PLAN-44 `:16` and PLAN-48 `:16` ("run after 213"): the sequencing is closed; 44b and 48 can rebase.
- PLAN-137 `:15`, PLAN-193 `:16`, PLAN-214 `:11` and `:202`, PLAN-217 `:11`, PLAN-234 `:78`, PLAN-192 `:28`: "shared with the running PLAN-213" (`client.ts`, `DecisionView.test.ts`, `DecisionRecordsTest`, `NeedsAndFindContractTest`): merged now; re-ground against `1be53b58` at emit.
- PLAN-140 `:323`: the `ChatRegistry.java` overlap with 213 is stale (D5 was not taken, the file is untouched).
- `epic.md` `:190`, `:208` and the 2026-11-30 DECIDED entry: "PLAN-213 deliverable 5, `ChatRegistry.blocksOf`" is still open (status line owed). `landings/PLAN-197.md` D1(a) and `PLAN-225.md:61`: "a missing `blocks` fails" is superseded by this plan. `briefs/engine-contract-questions.md` question 1 stays open; PLAN-213 landed, so the rule is a guard either way.

## Metrics and Anomalies

- `sonar_open_new_issues=0`, quality gate ok; `total_tokens` `unknown`, `plugin_version` `unknown`.

## Routing and Merge Behavior

Merged through the queue as #699 at `1be53b58`.

## Reconciliation Actions

- [x] queue `PLAN-213` → shipped, row stamped (`pr` 699, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 to L3-4, D5 status
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): decide the two residues (`ConsoleNotice.summaryOf` for an absent `blocks`, `DecisionView.isBlocking` counting absent as a blocker) or add the carve-out to the design line; decide D5 (the mock's `ChatRegistry.blocksOf` plus the `decision_opened` catalogue arm); optionally one spelling for out-of-vocabulary values in the two records; the hand-written test input (PLAN-197 L3-5); engine question 1.

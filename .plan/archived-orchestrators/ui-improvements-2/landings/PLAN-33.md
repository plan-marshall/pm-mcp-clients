# Landing Analysis: PLAN-33 — Console notices, the overdue hold and the web verbs

epic: ui-improvements-2
workstream: WS-04
pr: #940 (merge commit `caf3db48`, 100 files, +5680 −534), merged through the merge queue

> Landing record for one shipped plan, analysed 2026-12-23 (the operator: "analyze, land and emit"), from the inbox message `rb-33-console-notices-and-web-verbs-001` (kind `landing`; a lead, checked against git, CI and the merged code) and one read-only three-layer leaf. Points marked CHECKED were re-read by the orchestrator at `13ac091b`; everything else is leaf-only.

## Deliverable Fidelity vs Spec

The lane counts 6 of 6 deliverables met; the reading agrees.

| Deliverable (spec) | Verdict | Evidence (leaf) |
|--------------------|---------|----------|
| D1 — the overdue hold, `since` and `awaited` | shipped-as-specified | `HoldKind.java:24`, `NeedsOperatorKind.java:25`, `EventKind.java:83`, `ConsoleNotice.java:301,698-703`; `ConsoleNeedsNoticeTest`, `ControlScenarioTest` (six cases) |
| D2 — the terminal's desktop notification | shipped-as-specified | `TerminalNotifier.java` (CHECKED); three rows of `TerminalNotifierTest` already held at the base (disclosed) |
| D3 — notices held during a dialogue | shipped-as-specified | `ConsoleNoticeHold.java:103-180`, `PmConsole.java:1019-1040`; `ConsoleDialogueHoldTest` applies events from the test thread, not the stream's |
| D4 — one `Ctrl+C`, one effect | shipped-as-specified | `InterruptKey.java:60,71`; `InterruptOnceIT`, `InterruptKeyTest` |
| D5 — `web qr`, `web copy`, `web pair` in the console | shipped-as-specified | `ConsoleWebVerbs.java:62-195`; `ConsoleWebVerbsTest`, `PairingValidityTest` |
| D6 — the question of `web enable --lan` | shipped-as-specified | `LanListenerOpening.java:93-147`; `WebEnableLanTest` |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf for this landing — reason: 100 files over the console, the contract and the mock.
- **Verdict:** layer 1 one conflict between two clauses; layer 2 one false claim in the message; layer 3 one major that is a gap in the contract, five minors, no blocker.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 | "pm-web-app is not changed" is false: two guard tests of the web compare the kind lists, so the web had to learn `overdue` | checked | false premise | the message, disclosed |
| L1-2 | D6's TE-145 clause (only `paired_by: open` is this machine's browser) works against D5's "no open code replaced by surprise" while no request names the issuing verb | checked | cause of L3-1 | see L3-1 |

**Layer 1 verdict:** findings — 2

### Layer 2 — Implemented

False claim in the message (line 42) and in the squash body: "iTerm2, WezTerm, kitty". The code says `iTerm.app`, `WezTerm`, `ghostty` (CHECKED, `TerminalNotifier.java:37`), and so do the test and `04-console.adoc`. Code is right, the text is not; it stays in the commit. Files no deliverable names, all explained: the Awaitility switch in the process tests, `QrCodeRenderer`, `decisions.adoc`, the removed plan file.

**Layer 2 verdict:** clean but for the commit text

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 Nothing tells the runtime that a code was issued for this machine's browser (CHECKED in client, core and specification) | `EntryFlow.java` `findPairedBrowser` (counts only `paired_by: open`), `pairingRequest` (sends a label only) | every desktop start of `pm-operator` while no device is recorded as `open` | a new code replaces the open one and a browser tab opens at every start. The clients' specification (`01-cli-and-installer.adoc:284`) records the desktop entry as `open`; core's `web-devices.schema.json:19` says the entry issues codes "as `pair` does", so `open` would never come from the entry. The daemon has no device code yet (`plan-marshall-mcp` `9a9086c`), so nobody meets it today | major, contract, owed by the owners |
| L3-2 `--tui` typed at the prompt on a terminal too small for the view starts a second console inside the dialogue of the first; its notices wait until it is left | `PmOperator.java:123`, `PmConsole.java:1029` | as named | late notices, no history or completion | minor |
| L3-3 The title of an overdue hold always says "its CI wait is overdue" (CHECKED) | `control.en.properties:176` | a hold whose `awaited.kind` is not a CI wait | a false reason | minor, false claim, PLAN-24 D3 |
| L3-4 `held_more` points to `needs` but counts reports and answered notices, which `needs` does not list | `PmConsole.java:1490` | more than five held notices | a wrong pointer | minor |
| L3-5 A legacy `paired` or `fresh_code` event is held as an ordinary notice and can fall behind the five | `ConsoleNoticeHold.java` | an old runtime | against the class Javadoc | minor |

**Layer 3 not shown by reading:** `InterruptOnceIT` under load, the stream's thread against the prompt, the notification in the three terminals.

**Layer 3 verdict:** findings — 5

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md | no `System.out`, generic catch, suppression, Mockito or new dependency; texts in `en` and `de`; Traceability rows | conforms | leaf, in the parts read |
| CLAUDE.md | `Co-Authored-By` trailer | deviates | the lane says a session instruction forbade it |

## Minors kept here (no deliverable)

L3-2, L3-4, L3-5; an epic's hold notice names `plan <epic id>`; `Ctrl+C` under `TERM=dumb` ends the console with 130 against the key table of `04-console.adoc`; after `web enable --lan` the console's `web qr` still shows the loopback URL; `web enable --yes` without `--lan` is ignored silently; an `awaited` without `id` or `since` makes the whole hold unreadable; `pm-web-e2e/.audited-views.json` is ignored by nothing.

## Metrics and Anomalies

- Tokens: `unknown` (Open Defects F, OD 1). Model `claude-fable-5-2`, effort `high`.
- `WorkChatDialogueTest.oWithAWordThatNamesNoTargetIsAMessage` and a thread weakness of `TuiInputTest` are in the flaky-test watch.

## Routing and Merge Behavior

- Review: 10 of 10 review threads resolved (re-read); the last CodeRabbit review is of `11d8fe1f`.
- CI/merge: main's workflows green at `caf3db48` (re-read).
- Sonar: `undecidable` for the tool (the head branch is gone); the lane's 0 is lane-reported.

## Follow-Ups

- L3-1: a question to the owners (`requests/REQ-7-contract-points-of-the-december-landings.md`, filed 2026-12-24 as P-1). No client change before the answer.
- L3-3 and the acts of the overdue hold: PLAN-24 Deliverable 3, whose surface gains `WorkActionDialogue.java`.
- PLAN-27: the allowlist holds one entry (`decision-80x24-en`, CHECKED); `console-notices.txt` covers part of its Deliverable 3.

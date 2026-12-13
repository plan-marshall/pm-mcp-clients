# Landing Analysis: PLAN-48 D4 and D5 — the console keeps `--json` raw, `plans --json` names every project

epic: ui-improvements
workstream: WS-05
pr: #768 (merge commit `98181a654abc214f983e1c39ce632473734f07d8`, merged 2026-12-08T13:13:03Z, 13 files, +517 −69)

> Landing record for the second part of PLAN-48 (D1 shipped alone as #760, `landings/PLAN-48-D1.md`). Runbook lane (sender `rb-48-cli-json-output`, message `-002.md`, created 2026-12-08T13:15:11Z, drained in the round "analyze, land and emit" of 2026-12-08). Verified against the PR through `gh pr view`, the review gate through `runbook_lane review-gate` (`merge_allowed: true`, `all_handled`, 0 threads), the merged tree through `git show 98181a65:`, and the Sonar REST client on `main`. One read-only leaf read the diff; the orchestrator re-read `PmOperator.java:170-222`, the file list, `03-dialogues.adoc:322` and the design documents for `project_id`. The lane's logs, progress file and red-run build logs were not opened. The row stays open: D2 and D3 are not shipped and the row is NOT `shipped`.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D4 the console never glyph-substitutes machine-readable output | shipped, **Done-when 2 not met as written** (the lane says so itself) | `PmOperator.execute` computes `machineReadable(args)` once and gives both `stdout` and `stderr` through `AsciiOutput.of(…, machineReadable)` (`PmOperator.java:178-181`), which unwraps a converting writer; `PmConsole.java:160` wraps once, `:539`/`:560` pass the same writer for both streams; `machineReadable` reads `--json`, `--json=true|TRUE|false` and stops at a lone `--` (`:203-217`); the four `--json` options (`NeedsCommand`, `PlansCommand`, `StatusCommand`, `SystemCommand`) all go through `execute`; the non-JSON path still converts; `03-dialogues.adoc:322` states the exemption ("every machine-readable `--json` document with its error stream, in the standalone CLI and in the console, where both streams are one writer"). Done-when 1 and 3 met by tests that fail on the old code (leaf). Done-when 2 names a **JSON error body**, which is D2's; the lane tested "the error stream of a `--json` run is unconverted" instead |
| D5 `plans --json` repair | shipped as specified | `PlansCommand` adds `project_id` to every plan, every epic and the plans nested in an epic (additive, last key; `projects`, `plans`, `epics`, `needs` unchanged; no key renamed or removed); `plans --json --ended` prints the runtime's ended document and no longer falls back to the human `PlanCommand` view when the overview route is absent; `PlansJsonSchemaTest.everyPlanAndEpicNamesItsProject` fails on the old code (two generated projects share a plan id and an epic id; `@EnableGeneratorController`, ids and counts from `Generators`); `screen-captures/PLAN-48.txt` renames the rows `usage-error-json-*` and points at `PmOperatorProcessIT.plansJsonRefusalSplitStreams` (`:303-316`) for the refused read |
| D2, D3 | not in this run | released by the operator's decision of 2026-12-08 (Q-26 "as proposed", recorded as a note in the spec); carried by no lane |
| Constraints | met | no Mockito or Hamcrest; no new generic catch; no `@SuppressWarnings`/`NOSONAR` added; no catalogue key added (so no en/de gap); no production file outside `pm-operator` (leaf) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (13 files); the orchestrator re-read the load-bearing points listed above.
- **Verdict:** layer 1 sound; layer 2 **no blocker, no major**, seven minors that the rule keeps here; layer 3 sound by reading. CI on `main` at `98181a65` is green (Maven Build run `48067740505`), the gate of `main` stays `OK`.

### Layer 1 — Specified

- **L1-1 (info, a Done-when the spec cannot satisfy in this run):** D4 Done-when 2 asks that the console asserts the **JSON error body** of a refused `--json` request unconverted. The body is deliverable 2's (`{"error": "<code>", "message": …}` on stderr) and D2 had not shipped. The lane asked the property the clause is about (the whole error stream of a `--json` run is unconverted) and reported the clause as not met. It becomes a Done-when of D2 (see Residue).
- **L1-2 (info):** `15-overview.adoc:20` still says "`status --json` (and `plans --json`) gives a script the same picture: the projects, plans, epics, and what needs the operator as one JSON document". It is half-true: `status --json` prints the runtime's status document. It says nothing of `project_id` or `--ended`. D3 owns it.

### Layer 2 — Implemented

- **L2-1 (minor, documentation gap):** `project_id` of the plan and epic entries is documented nowhere (`git grep project_id 98181a65` finds no description of the `plans --json` schema in `doc/design`); the class Javadoc of `PlansCommand` does not name it; the only trace is a code constant. D3 (the schemas in `01-commands.adoc`) is where it belongs.
- **L2-2 (minor, schema inconsistency):** the `needs` entries name their project as a nested `project.id` while plans and epics use the flat `project_id`. The decision of 2026-12-08 keeps `needs` a pass-through, so the difference stays; D3 must state it.
- **L2-3 (minor, a gap in the tests):** the new conversion of a usage error under `LANG=C` with `--json` (`PmOperator.handleParameterException` through `AsciiOutput.text`) is pinned by no test; a mutation that drops it probably survives.
- **L2-4 (minor, a test that cannot fail on the old code):** `PlansJsonSchemaTest.jsonTrueSpellingIsMachineReadable` is ASCII-only and runs standalone; picocli already accepted `--json=true`, so it passes on the old code. `PmOperatorTest.machineReadableSpellings` claims "the last spelling wins", which picocli rejects as a duplicate option unless overwriting is allowed; harmless.
- **L2-5 (minor):** `consoleRefusedJsonKeepsTheErrorUnconvertedUnderLangC` has no exit-code assertion and no non-JSON control in the same test (other `AsciiOutputPromptsTest` cases cover the human path).
- **L2-6 (minor, a design residue):** the exemption is keyed on argv, not on what is printed: human text of a `--json` run (a `ProjectSelector` line, an `OperatorSecurityException` line, the not-running text, `--json --help`) also leaves unconverted in a non-UTF-8 terminal. It is the stated design of `03-dialogues.adoc:322` (the error stream is exempt because the console has one writer); only usage errors are re-converted.
- **L2-7 (minor, tidiness):** `PlansCommand.call()` still enters `runPrinted` for `--json --ended`, which creates the terminal first, against its own comment that a machine-readable run never opens one; the unreachable `else named.add(entry)` in `namesEpic`. `HttpLinesTest` and `OperatorStateResourceTest` of `pm-api` changed `throws IOException` to `throws Exception` (recipe churn from the pre-commit gate, unrelated to the plan; note that `HttpLinesTest` is the file whose Generators gap is in `landings/PLAN-245.md` L2-3).
- Not shown by reading: every unit test and IT, the red run `92ce02ea…`, `-Pcoverage`.

### Layer 3 — Correct

- A `--json` run in the console, in every spelling the helper reads, reaches the terminal writer unwrapped on both streams; the human path still converts. A non-UTF-8 terminal now receives raw glyphs and umlauts on the error stream of a `--json` run, in the standalone CLI too, where stderr used to be converted. That is the stated design, recorded as a trade-off and not a defect.
- The `plans --json` document is additive: a script that read the old keys still reads them.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| ZERO Sonar | PR-level confirmed by the lane (0 open new-code issues, gate `ok`); gate of `main` `OK` after the analysis of 2026-12-08T13:22Z | the project issue search still lists the same 34 BUG keys at line 0, including the key of the deleted `ChatState.java`: it is not a closure test; the gate is the verdict |
| tests draw input from `Generators` | conforms | `PlansJsonSchemaTest` and `AsciiOutputPromptsTest` carry `@EnableGeneratorController`; ids and counts from `Generators` |
| catalogue text in en and de | n/a | no key added |
| persona and domain skills loaded | **the lane did not load them through the skill tool** (reported by the lane itself); the standards were applied from `CLAUDE.md`/`AGENTS.md`; no skill was contradicted | landing message § 2 |

## Metrics and Anomalies

- Lane: harness `opencode`, model `deepseek-v4.1-flash/high`, effort high, executor 0.1.2248 (match), `total_tokens` and `plugin_version` unknown. `deliverables_done=1` of 2 in the landing facts counts D5 as the only fully met one (D4 not fully met).
- Self-review: four rounds (the fourth on the operator's selection), final state `budget-exhausted`: the last fix (a token after a lone `--`, `5aac788e`) was never re-reviewed; every earlier finding is fixed. CodeRabbit refused on quota at 10:00Z, re-triggered at 11:33Z and escalated at 12:04Z, then reviewed head `5aac788e` with 0 findings (`kind=reviewed`); no re-trigger for the merge head (`review_complete_after_handling`). Sourcery refused on quota until 2026-12-21 (optional).
- The lane reports `spec_differ: true` at landing time (the copy of the main checkout differs from the ledger copy it read): the ledger copy it read predates the operator's Q-26 decision of 2026-12-08, so its "D2/D3 wait on Q-26" is out of date (the decision is recorded in the spec).
- A self-review sub-agent ran `./mvnw -pl pm-operator test …` directly once (the lane's own builds all went through the build server): a break of the Executor-only rule, reported by the lane, no consequence for the diff. One build waited 523 s behind another plan's job.

## Residue (carried)

- **Folded into the PLAN-48 spec** (the spec carries D2 and D3, which are still to do): (a) D2 gets the Done-when D4 could not meet: the console asserts the JSON error body of a refused `--json` request unconverted, and a test pins the ASCII conversion of a `--json` usage error under `LANG=C` (L2-3); (b) D3 documents `project_id` of plan and epic entries, the flat-vs-nested difference to `needs` (L2-1, L2-2), `plans --json --ended`, the stopped-runtime document of Q-26, and corrects `15-overview.adoc:20` (L1-2).
- Minors L2-4 to L2-7 stay in this record (rule R22).

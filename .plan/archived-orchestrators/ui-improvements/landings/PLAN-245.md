# Landing Analysis: PLAN-245 — the 34 null-flow bugs behind the red Sonar gate of `main`

epic: ui-improvements
workstream: WS-05
pr: #767 (merge commit `84d7953ab82922e0b39535101f69dbc68f0792f4`, merged 2026-12-08T11:02:26Z, branch of the runbook lane `rb-245-sonar-null-flow-bugs`)

> Landing record for one shipped plan. Runbook lane (sender `rb-245-sonar-null-flow-bugs`, message `-001.md`, created 2026-12-08T11:03:58Z, drained in the round "analyze, land and emit" of 2026-12-08). Verified against the PR through `gh pr view` (39 files, +290 −50, MERGED), the Sonar REST client on `main`, and the merged tree through `git show 84d7953a`. One read-only leaf read the diff; the orchestrator re-read the load-bearing points (below). The lane's logs, progress file and mutation-run logs were not opened: the mutation evidence is the lane's word.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 `pm-api`, the 27 findings | shipped as specified, one key closed by an earlier PR | 22 production files of the Expected Surface changed; the `ChatState` key (`ChatState.java`) is closed by #762, which deleted the file (`ls` finds no `ChatState.java` at `84d7953a`); no `@SuppressWarnings`, `NOSONAR` or exclusion in `pm-api` (leaf, grep of the diff) |
| D1 test Done-when ("a test fails when the null case is handled the other way") | met by the lane's mutation runs, **not shown by reading** | the new tests pass on the pre-change code (the production change is annotation-only, see L2-1), so they can fail only under a mutation that removes a guard; the lane cites mutation runs (`mutation-after`); the orchestrator did not open their logs |
| D2 `pm-operator` and `pm-mock-runtime`, the 7 findings | shipped, **a recorded bend of the spec** | `ChatRegistry.activityOf` is a code change (`ChatRegistry.java:1352-1353`, an explicit null check replaces `Objects.requireNonNullElse`; same result for every input); the six line-less `pm-operator` keys are closed by four class-level `@SuppressWarnings("java:S2583")` on `StatusCommand`, `PlanCommand`, `ProjectWorkLevel`, `StartRenderer`, each Javadoc naming its keys, on the operator's word given in the lane's session (the lane quotes it: "Either fix or suppress using the correct notation … before suppressing: double check") |
| Constraints | met except L2-3 and the bend above | no new dependency; no Mockito or Hamcrest; `@NullMarked` stays; no generic `Exception` added; no production file outside the Expected Surface (leaf, 39 files = 22 `pm-api` main, 11 tests, `ChatRegistry`, `ChatNarrativeCompletenessTest`, 4 `pm-operator` classes) |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (39 files); the orchestrator re-read `InstallationLayout.java:120-140, 179-186, 262-285, 343-358`, `ChatRegistry.java:26` (the `Objects` import stays in use), `HttpLinesTest.java:1-40`, the Sonar gate, the compute-engine task and the issue listing of `main`.
- **Verdict:** layers 1 and 3 sound; layer 2 has **no blocker and no major**, four minors that the rule keeps in this record. The gate of `main` is green.

### Layer 1 — Specified

- **L1-1 (info):** the spec Done-when says every key is closed "by a code change, none by `@SuppressWarnings`". It could not hold for the six line-less keys of `pm-operator`: the lane searched each class, found no provable constant condition, asked the operator, and suppressed on the answer. The spec's HYPOTHESIS that the six conditions were picocli option fields initialised to a constant is **refuted** (every option field that can hold no value is `@Nullable`), per the lane. Recorded, not a defect.
- **L1-2 (info):** the spec's HYPOTHESIS that a Sonar analyzer update of 2026-12-07 created the findings is **not verified** (the provider exposes no analyzer version). Unchanged lead.

### Layer 2 — Implemented

- **L2-1 (minor, a PR text that overclaims):** the PR body says guards were removed and that the guarding tests failed. The diff **removes no guard**: every `== null` check stays at HEAD (`HttpLines.java:67`, `PairingCode`, the `fromWire` family); the change is `@Nullable` on parameters and returns plus Javadoc. So no caller sees a different result or exception type (the PR's "no behaviour change" is true), and the tests pass on the old code; they guard a future removal. The claim "the guarding tests failed" is true only of the lane's mutation runs. Nothing to repair; the record corrects the sentence.
- **L2-2 (minor, `RoleSummaryResource`, key `javabugs:S2259`):** the old expression `JsonTree.string(JsonTree.asObject(nested), "state")` could not throw (`JsonTree.java:219, :310`, both null-safe); the new `nested.get("state") instanceof String text` returns the same for every input. The change is a simplification; whether it closes the key is not shown (the lane says the same).
- **L2-3 (minor, a test class against the convention):** `HttpLinesTest` (new) takes input from hand-written literals (`"hello\r\n"`, `"hel"`) and carries no `@EnableGeneratorController` (`HttpLinesTest.java:1-40`). The project rule is that a test that takes input data draws it from `Generators`. The two tests also pass on the old code.
- **L2-4 (minor, dead branch):** `InstallationLayout.upgradabilityRefusal()` gained `if (installRoot == null) return … "does not exist"` (`:353-355`) with no test. It cannot be reached: with `resolvedFromBinary` true the layout is built by `resolve(...)` at `:129-135`, and a `home` that is the filesystem root (the only case with a null parent) is refused by `layout(...)` (`:181-184`); with `resolvedFromBinary` false the method returns at `:346`. Harmless, untested, unreachable.
- Not shown by reading: every unit test, the two `verify` runs, `-Pcoverage`, the mutation runs.

### Layer 3 — Correct

- The gate of `main` is **OK** after the analysis of `84d7953a` (compute-engine task `AaJVWx-iXNp7lR7p7R4Z`, `main`, 2026-12-08T11:12, SUCCESS): `new_reliability_rating` 1 (was 3), security 1, maintainability 1, coverage 89.6, duplication 0.1, hotspots 100.0.
- The red gate of 2026-12-07 is therefore closed. **The 34 keys still list as open** in the project issue search on `main`, every one at line 0, including the key of the deleted `ChatState.java`. That listing cannot be a closure test: the file is gone. It is read as index lag after the task or as issues that moved out of new code; the next read decides (see Residue).

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| Maven only, no new dependency | conforms | none added |
| ZERO Sonar findings | PR-level confirmed by the lane (`sonar_open_new_issues=0`, gate `OK`); gate of `main` OK; the 34 keys' closure not confirmed | see Layer 3 |
| tests draw input from `Generators` | one violation (L2-3); the other changed classes carry `@EnableGeneratorController`; a few literal inputs that are wire values (minor) | leaf |
| no `@SuppressWarnings` in the spec | bent on the operator's word, four class-level, `pm-operator` only | see D2 |
| catalogue text, `@NullMarked`, co-author trailer | not touched / conform | |

## Metrics and Anomalies

- Lane: harness `opencode`, model `deepseek-v4.1-flash/high`, effort high, executor 0.1.2248 (match), `total_tokens` and `plugin_version` unknown. `deliverables_done=1` of 2 in the landing facts: D2's six keys are closed by suppression, which the lane did not count as done.
- CodeRabbit reviewed `ad61ddd5` (Merge Risk Low, one nitpick: remove the suppressions; answered by the lane with the project read that still listed all six keys). Sourcery refused on quota until 2026-12-21 (optional). Two `build (27)` TUI/screen tests were red on the first run and green on a re-run (`EpicViewFullScreenTest.shouldJumpToProject`, `TuiScreenDriverTest.resizeRedraws`): not this plan's defect, recorded as a flake lead. Two `verify` runs hit their daemon bounds after the last `pm-mock-runtime` class with no failing test (a JVM-shutdown hang under load).
- `sonar fetch_findings --plan-id NO_PLAN` wrote its store under `.plan/local/plans/NO_PLAN/artifacts/findings/`, at the operator's instruction.

## Residue (carried, no deliverable)

- The 34 keys on `main`: re-read after the analysis has settled; if any key outlives its file or its fix, say so to the operator (a `sonar_rest transition` is the operator's word only).
- The four class-level suppressions are wider than the six keys. Removing them is a follow-up once Sonar reports a location; no owner and no plan, because nothing in the repository needs it today.
- L2-3 and L2-4 are minors; they stay here (rule R22).

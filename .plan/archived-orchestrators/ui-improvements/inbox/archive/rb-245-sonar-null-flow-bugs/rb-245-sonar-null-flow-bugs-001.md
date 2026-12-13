envelope_version=1
sender_type=plan
sender_id=rb-245-sonar-null-flow-bugs
epic=ui-improvements
kind=landing
created=2026-12-08T11:03:58Z

```landing-facts
schema=landing-facts/1
plan_id=rb-245-sonar-null-flow-bugs
epic=ui-improvements
pr=#767
merge_state=merged
cleanup_owed=false
deliverables_total=2
deliverables_done=1
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2248
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced).

# PLAN-245 landing — the 34 null-flow bugs of the `main` gate

PR #767 merged as `84d7953ab82922e0b39535101f69dbc68f0792f4` (merge-group run 48044227339, success).

## 1. Deliverables

### D1 — `pm-api`: the 27 findings

| Done-when | Verdict | Evidence |
|---|---|---|
| Every one of the 27 keys closed by a code change, none by `@SuppressWarnings`/`NOSONAR`/exclusion (the open-finding read at the head) | **not fully met as written** | 26 keys are closed by this branch's code (`f9829895`, `1a8f04af`, no suppression in `pm-api`). The 27th, `ChatState.java:75`, is closed by upstream `#762` (`c7616d31`), which deleted `ChatState`; the merge at `8e897335` accepted the deletion — a code change on the branch, but not this plan's. The `javabugs:S2259` key's closure cannot be shown: it carries no line, and the old expression could not throw, so the repair is a defensive simplification (below, Test evidence). The PR-scoped read at `bb383ebc` is a confirmed 0; whether the 27 keys close on `main` is measurable only after Sonar analyses the merge commit. One key short, therefore the deliverable is one Done-when short. |
| Every site whose parameter or return type became `@Nullable`, and every check that is removed, has a test that fails when the null case is handled the other way; the touched classes' tests stay green at the head | met | order `mutation-after`. Guards removed/retyped in 17 files at `f9829895`; the guarding tests failed (logs `580881b5`, `ad83f554`, `7e1b15d3`, `087953b8`, `97a55d1d`, `be440bb4`, `41d923ce`, `86db715a`, `d534c89b`, `972858d2`, `27e9bef3`, `d789f671`, `463932e0`, `ad2261a0`, `61d18168`), and the repaired nested-qualification test failed on its own mutation (`959c7e99`); the `Authenticator` field's cycle failed `RuntimeClientTest.rereadsOnce`/`startsOnDemand`/`liveness` under mutation (`86adc83c`). Green at the head: `verify` 5991 tests at `bb383ebc`. |

### D2 — `pm-operator` and `pm-mock-runtime`: the 7 findings

| Done-when | Verdict | Evidence |
|---|---|---|
| Every one of the 7 keys closed by a code change, none by `@SuppressWarnings`/`NOSONAR`/exclusion | met under the operator's explicit authorization (a recorded bend of that clause) | `ChatRegistry` is a code change (`1afffb4e`). The six `pm-operator` keys carry no line and Sonar drops them; each was searched in its class without a provable constant condition, and the operator authorized suppressing them — `@SuppressWarnings("java:S2583")` class-level on `StatusCommand` (2 keys), `PlanCommand` (2), `ProjectWorkLevel` (1), `StartRenderer` (1), each Javadoc naming its keys (`23ca0590`, reworded `ad61ddd5`). |
| The tests of the touched commands stay green at the head, and a test fails when a removed or re-typed check goes the other way | met | order `mutation-after`: `activityOf` returning the nullable value fails `ChatNarrativeCompletenessTest.activityChangedWithoutActivity` (`cbbd99e1`); green at the head (`verify` 5991, `verify -pl pm-operator -am` 5881). The suppression-only classes change no check. |

## 2. Personas and skills

| Step | Persona |
|---|---|
| D1, D2 production code | `plan-marshall:persona-implementer` (declared) |
| tests | `plan-marshall:persona-module-tester` (in the implementer's judgement; the spec declares no tester persona) |
| self-review rounds 1 and 2 | `plan-marshall:persona-code-reviewer` |

Domain skills per deliverable, as the spec declares them: `plan-marshall:ref-code-quality`,
`pm-dev-java:java-core`, `pm-dev-java:java-null-safety`, `pm-dev-java:junit-core`,
`pm-dev-java-cui:cui-testing` — loaded for both deliverables. No skill was added for surface drift
(the diff stays in the Expected Surface); no named skill was dropped.

## 3. Hypotheses

- `HYPOTHESIS: a Sonar rule or analyzer update of 2026-12-07 causes the findings` — **not conclusively
  verified**. The provider exposes no analyzer version, and the six line-less keys are dropped by its
  `fetch_findings`; the findings' shape (nullness checks on code PLAN-238 had already cleaned) and their
  arrival in one analysis batch support the lead, but no check-run version pair was read. The
  deliverables do not depend on it; the landing note stays a lead.
- `HYPOTHESIS: the six pm-operator conditions are picocli option fields initialised to a constant` —
  **refuted**. Every option field of the four classes that can hold no value is `@Nullable`; no flagged
  condition sits on `--` option state, and the classes' remaining checks are accessors the contracts
  declare nullable.
- `HYPOTHESIS: every @Nullable the plan adds is already tested for the null input` — **partly confirmed**:
  most sites were covered (`PairingCode.isValid(null)` and the enum `fromWire(null)` rejections
  excepted); the missing ones were added (`HttpLinesTest`, `ControlResourcesTest`,
  `OperatorStateResourceTest.absentListsReadEmpty`, `ReportRecordsTest.shouldReadAnAbsentFrom`,
  `StartContractTest`, `OverviewRecordsTest.projectDetailWithoutLists`, `IntentContractTest`,
  `InstallationLayoutTest`, `HarnessRolesResourcesTest`).

## 4. Findings

- **Self-review round 1** (`persona-code-reviewer`, diff `origin/main...HEAD`): blocker — the
  `RoleSummaryResource` change is behaviour-neutral and its test could not fail; major — the
  `ChatRegistry` test passes pre-fix and had no mutation run; major — no head verification yet; major —
  the class-level suppression is wider than the six keys; minors — `Authenticator` untested,
  `InstallationLayout`'s helper test, the PR-body `@Nullable` list, three Javadoc wordings, the
  `ChatState` claim. All dispositioned: the test drives both arms, the mutation runs were added, the
  head was verified, the Javadocs name their keys and the breadth is in the PR body, the wordings fixed,
  `ChatState` reported here as closed upstream. Open preference: `InstallationLayoutTest` drives the
  package-private helper rather than the public layout path.
- **Self-review round 2**: every round-1 finding closed; no new defect; minors — `PlanCommand`'s
  suppression may not reach a line-0 finding inside a nested class (the head read shows none), the six
  keys exist only in the Javadocs (recorded in the progress file), and the repaired test needed its
  mutation run (done, `959c7e99`).
- **PR Sonar, first head (`ad61ddd5`)**: two self-introduced issues — `java:S1066`
  (`RoleSummaryResource:253`) and `java:S4449` (`InstallationLayout:135`) — fixed in `1a8f04af`; the
  next read at `bb383ebc` is a confirmed 0, quality gate OK.
- **CI, first run (`ad61ddd5`)**: `build (27)` red on `EpicViewFullScreenTest.shouldJumpToProject` and
  `TuiScreenDriverTest.resizeRedraws` (TUI/screen tests; the operator change in this PR is Javadoc only).
  Re-ran the run once; both jobs green. Not this plan's defect.
- **CodeRabbit (review body, nitpick)**: "Remove the suppressions for the already-fixed findings".
  Answered with the project read that still lists all six keys OPEN on 2026-12-08 and with the fact that
  a PR-scoped read cannot distinguish closed from suppressed; the suppressions stay, per the operator.
- **Sourcery (optional)**: refused on quota ("10,000 reviewed lines this month; resume 21 December
  2026"). Optional, does not gate.

## 5. Reviewers

| Reviewer | Row | Outcome |
|---|---|---|
| `coderabbit` (required, quota-limited, review-complete-after-handling) | reviewed | Reviewed `ad61ddd5` — formal review, `final_review_risk_coverage` marker `kind=reviewed`, `sourceCommitId=coveredCommitId=ad61ddd5`, Merge Risk Low, one nitpick. The nitpick is answered; the `review_complete_after_handling` exemption applies, so no re-trigger for `1a8f04af`/`bb383ebc` (a rate-limit notice followed the later heads). `review-gate --required-reviewer coderabbit` on `bb383ebc`: `merge_allowed: true`, `all_handled`. |
| `sourcery` (optional, quota-limited) | refused | Quota exhausted until 2026-12-21. Optional; the merge does not gate on it. |

## 6. Operator questions

1. Question-tool call: "How should I proceed with the six unlocated pm-operator S2583 keys?" — options
   {paste the six locations; best-effort sweep and report D2 partly; stop the run}. Answer: **free text**
   "Use the API from plan-marsahll (sonar) to access the issues" — acted on with `sonar fetch_findings`
   and `sonar_rest search`.
2. Free-text message: "and fix all open sonar issues. Either fix or supress using the correct notation
   (Usually SupressWarnings annotation. before Supressing: Double check whether you are sure" — the
   authority for the four class-level suppressions and a recorded bend of the spec's no-suppression
   constraint.

No other question was asked; no question-tool call was cancelled.

## 7. Rule check

- guard: none on this harness (unenforced) — no pre-tool-use hook exists, so the run claims nothing from
  a guard log.
- `executor-skew`: **match** — executor 0.1.2248 = lane 0.1.2248.
- spec read: `spec_source: ledger_worktree`; no `spec_differ` marker; `resolve` re-run at landing time.
- Deliberate deviations, reported rather than hidden:
  - The four class-level `@SuppressWarnings("java:S2583")` annotations bend the spec's "no
    `@SuppressWarnings`" constraint on the operator's explicit word (question above). Their breadth is
    on record in the PR body.
  - `sonar fetch_findings --plan-id NO_PLAN` (the operator's direction) wrote its store under
    `.plan/local/plans/NO_PLAN/artifacts/findings/` — outside the lane's usual `.plan/temp/` allowance,
    at the operator's instruction.
  - Two `verify` runs hit their daemon bounds (3600 s and 1800 s) after the last `pm-mock-runtime` test
    class — a JVM-shutdown hang under the machine's load (other plans kept it near 19). Neither run had a
    failing test; the same suite passed as `package` in 20 s and the full `verify` later passed in 254 s.
- Shell/file discipline: every file read and edit went through the file tools; no `cat`/`ls`/`grep`/
  `find`/`head`/`sed`, no redirects, no `python3 -c`, no `sleep`; one command per call.
- The run's `.plan/` writes: its progress file, its `.plan/temp/` notes and logs references, one
  `ci` body slot per `prepare-*` call, and its one inbox message. The merge of `origin/main` brought
  `.plan/orchestrator/` ledger content from upstream (not an edit by this run).

## 8. Build server

- Setup preflight: `ready` (registered). Every build ran through the daemon, mechanism
  `daemon_longpoll`, no `in_process_fallback`, no launch-fault retry.
- Green at the heads: `package -pl pm-mock-runtime -am` (2678), `verify -pl pm-api -am` (1580),
  `verify -pl pm-operator -am` (5881), full `verify` at `23ca0590` (5991) and at `bb383ebc` (5991),
  plus the per-site mutation runs. Two bound expiries, both after the last `pm-mock-runtime` class, both
  with no failing test (see § 7).
- No `killed` job. `runtime_stamp_reason` was not reported; `plugin_version` is `unknown` from the
  runtime-info seam.

## 9. Residue

- **The 27 keys' closure on `main`** is measurable only after Sonar analyses `84d7953a`; the PR read is a
  confirmed 0. Until then the keys are not reported as closed.
- **`javabugs:S2259`** carries no line; the repair is defensive and its mapping to the key is unverified.
- **The four class-level suppressions** are wider than the six keys, by necessity (a line-less key admits
  no narrower notation). Removing them is the follow-up once Sonar reports a location for the keys.
- **`InstallationLayoutTest.absentDirectoryIsNotWritableByOthers`** drives the package-private helper
  (widened from `private` for it) rather than the public layout path — a recorded preference.
- **`PlanCommand`'s suppression** may or may not reach a line-0 finding inside its nested command
  classes; the PR read shows none, and the project read after the merge's analysis settles it.
- The mailbox could not look at any of its three reads (`mailbox_state: no_mailbox`,
  `delivery_state: never_delivered`) — reported as "could not look", never as "no mail".

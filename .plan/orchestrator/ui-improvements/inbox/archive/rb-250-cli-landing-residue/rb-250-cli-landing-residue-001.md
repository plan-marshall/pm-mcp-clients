envelope_version=1
sender_type=plan
sender_id=rb-250-cli-landing-residue
epic=ui-improvements
kind=landing
created=2026-12-09T19:53:54Z

```landing-facts
schema=landing-facts/1
plan_id=rb-250-cli-landing-residue
epic=ui-improvements
pr=#796
merge_state=merged
cleanup_owed=false
deliverables_total=5
deliverables_done=5
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2266
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

# Landing: PLAN-250 — the terminal client closes the residue of its two machine-readable and grid landings

PR #796 merged by the queue into `main` at `a92c6772a34584ce20507cffb133703dcbee0a90` (merge-group run `48388584476`, success). The worktree, branch and remote ref are removed; the main checkout is at the merge commit.

## 1. Deliverables

- **D1.1 met** — `ProjectsExplorerLevelTest.longIdKeepsTheNeedWords` (generated id of 70–90, `needsOperatorCount = 2`, `compose(80,false)`/`compose(60,false)` carry `needs you: 2` and `braucht dich: 2`), order `test-first`; failing run `0914ab24` (the test-only commit) with module-tests log `9323373b43884ba3a76d032ba21a1b05.log`, both locales failing at 80 columns; passed at `0fc172fe`. Strengthened for the review by `theReservedFactsKeepTheRowWithinItsColumns` (ids of 62–66 characters, both cut suffixes, both widths: the drawn line stays within the columns and keeps the need words).
- **D1.2 met** — `RowLayoutRolesTest.Explorer.needNamedInWords` replaced: `ATTENTION` on `needs you: 2` alone, `DONE` on the readiness, `MUTED` on the counts and the age; order `test-first`, failing in the same `0914ab24` run (the whole-facts ATTENTION no longer held); green at `0fc172fe`.
- **D1.3 met** — `grep -n "attention role on the facts" RowLayout.java` shows the corrected sentence at `RowLayout.java:34-37`; order `none`.
- **D2.1 met, with the order the spec cannot have** — `ReportRolesTest.endedRoleFromTheSubjectAlone` (`@ParameterizedTest`, `@EnableGeneratorController`, empty params) expects `DONE` for `ended: merged (#214)`, `DANGER` for `ist beendet: abgebrochen`, no role for `ended: no change` and none for `failed: timeout`. The spec writes `test-first`; `ReportRoles` is unchanged from the base, so no red-first run is possible and the evidence is `mutation-after`: mutated run `d99e0b99` with `endedRole` returning `null`, log `cc2b486964cd45398fda48bc2c643b68.log`, the two positive cases failing, restored. The same situation was accepted for PLAN-48 (`landings/PLAN-48.md`, L1-1).
- **D2.2 met** — `HarnessRolesResourcesTest.harnessEnrolmentRefusesAMissingMember` parameterised over the four members, asserting the omitted member's name and none of the other three; order `test-first`, failing at `d99e0b99` (log `fd7196648825461dbdb812516531d2de.log`, all four parameters); green at `669f787a` (log `f20e31f7a37944bfa42c9fe66ded2f27.log`).
- **D2.3 met** — `24-reports.adoc:53` names the whole subject cell; order `none`.
- **D3.1 met** — `MachineReadableRulesTest.runtimeDroppingBetweenTheTwoReadsIsNotAnInternalFault`: the fixture answers `/api/v1/status` (after closing its listener) and the run prints exactly `{"running":false}` with exit 0; order `test-first`, failing at `6aff0451` with `internal_fault` (log `bb722a824e8a429881c70f17cba82544.log`); green at `024f7ae3`.
- **D3.2 met** — `grep -n refuseOrThrow PlanCommand.java` finds nothing and `changesWithJsonIsRefused` passes; order `none`. (The spec's What claimed both callers unreachable with `json == true`; the run found the claim wrong in the other direction — the conflict is only reachable through `--changes`/`--file`, which the json guard refuses first — so the dead json branch was dropped in review round 1 and both sites now return the printed refusal.)
- **D3.3 met** — `MachineReadableOptionTextTest.everyJsonOptionDeclaresACatalogueKey` walks `PmOperator.rootCommandLine` and asserts `operator.json.option.<verb>` resolves in en and de; order `test-first`, failing at `6aff0451` for `status`, `system`, `needs`, `plans` and `plan`; green at `024f7ae3`.
- **D3.4 met** — the literals are gone from `RefusalJsonDocumentTest` and `@EnableGeneratorController` is at `:40`; order `none`.
- **D3.5 met** — the `--help` case is recorded `not reproduced`: `status` declares no `--help` (a usage error whose text is already converted), and the root's `--json --help` stays ASCII under `LANG=C`; order `none`.
- **D4.1–D4.4 met** — the four design greps and the two snapshot greps are clean; order `none`. `Being added`/`Favourites`/`Recent` sit in the wireframe and the prose together; `01-commands.adoc:218` names `--ended` and the on-demand verbs.
- **D4 terminal check met** — `pm-operator/src/test/resources/screen-captures/PLAN-250.txt` through `ScreenCaptureIT` in en and de: the explorer at 120x30, 80x24 and 60x24 with the 64-character id, the printed reports, the printed cleanup job, the console's own `reports` listing and the By-epic screen. Artifacts in `.plan/temp/terminal/250/after/`; at 60 columns the id is cut with `…` and `needs you: 2` stays whole.
- **D5.1 met** — `ReportsView.test.ts` "names two reports of the same outcome by their origin..." dispatches two `plan.ended` reports with `ended: merged` and different `from.plan`, asserting the row-menu and body-toggle names differ and each carries its origin; order `test-first`, failing at `0e4d564c` (web verify log `.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-09-151309.log`, 4 failures); green at `c2a2b20d`.
- **D5.2 met** — the three stale fixtures read `ended: merged` and the suite passes at `c2a2b20d`; order `none`.
- **D5.3 met** — the Playwright check (mock on 22500 with `reports-and-system`, app on 22501): before = the main checkout at `0f39fc63`, after = this branch; screenshots `.plan/temp/playwright-mcp/250-reports-menu-before.png` and `250-reports-menu-after.png`; before `Report actions: ended: merged (#214)` / `Report actions: ended: no change`, after `Report actions: fix-relay: ended: merged (#214)` / `Report actions: docs-typo: ended: no change`. Sonar: `sonar_open_new_issues=0`, rules `none`, gate `ok`.

Per-head test runs: the whole `pm-api,pm-mock-runtime,pm-operator` suite green at `2fe2af83` (4899 tests, log `2e2b7f97174746ca9b4e2870bd5cf57a.log`) and the quality gate green at `88a7ff27` (log `71505e3bf2fa4545bbab000a320993ee.log`) and at `8a7966d3` (the `main` merge, log `e57bc98a9b0049d1b592767250e05a5e.log`); `pm-web-app verify` green at `c2a2b20d`.

## 2. Personas and skills

- D1, D2, D3: `persona-implementer` with `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`, `plan-marshall:ref-code-quality`.
- D4: `persona-documenter` with `pm-documents:ref-asciidoc`, `pm-documents:ref-documentation`.
- D5: `persona-implementer` with `pm-dev-frontend:javascript`, `plan-marshall:ref-code-quality`, plus the two standing-constraint skills read before the first Svelte change: `svelte-core-bestpractices` and `modern-web-guidance` (searches/retrieves only, telemetry off; no guide added a pattern beyond the skill's own, because the change is two accessible-name strings).
- Self-review rounds and PR-comment triage: `persona-code-reviewer`.
- `skills added: pm-dev-java:java-core, pm-dev-java:junit-core, pm-dev-java-cui:cui-testing, reason: the long-id terminal capture needed a scenario state in pm-mock-runtime (running-work.json) and the scenario contracts beside it, a module the spec's Expected Surface did not name`.

## 3. Hypotheses

- The only HYPOTHESIS in the spec (`status --json --help` under `LANG=C` writes non-ASCII usage text) is **refuted**: `status` declares no `--help`, so the run is a usage error whose text the operator already converts, and the root's `pm-operator --json --help` stays ASCII. `AsciiOutputPromptsTest.jsonHelpIsAsciiUnderLangC` pins the case; the landing records `not reproduced`.
- The OBSERVED claims were confirmed at the head before the first edit, except the `refuseOrThrow` reachability claim, which is recorded above: the branch was dead, and the run's first reading of it (that `--tokens`/`--components` reached it) was wrong and was corrected in review round 1.

## 4. Findings

- Self-review round 1: 1 major (the inline json branch in `PlanCommand` was dead code with a false comment) and 5 minor (the `24-reports` sentence named the plan's name, `15-overview:149` carried a stale phase time, the `reports-printed.txt` indents, the `PLAN-250.txt` character count said 66 for 64, and the pm-mock-runtime surface drift) — all fixed in `2fe2af83` except the drift, which is reported in section 2. Round 2: all six verified resolved, nothing open.
- Sonar, first read at `2fe2af83`: 3 new code smells (`java:S6885` on the clamp, `java:S4449` on the two constructor calls) — fixed in `f2e54a47`/`d9aa9afe`; a second read found one `java:S2184` — fixed in `25692300`; a third found one `java:S1905` — the final shape is a `titleRoom` helper in long arithmetic (`35f6ad85`), and the read at the merge head is 0 issues, 0 hotspots.
- CodeRabbit (review of `35f6ad85`): three minor findings — a cut suffix wider than the room left could overflow the row, the fake runtime's status answer could be followed by a 500 on the detail read, and the capture set did not hold the console's `reports` listing. All three fixed in `88a7ff27`: `RowLayout.cut` drops a suffix that cannot fit, the test closes the listener before flushing, and the capture set splits the printed cleanup job from a console `reports` capture. Each thread replied to with the commit and resolved.
- Sourcery: out of quota for the month (optional bot; no gate).
- CI flakes seen and not ours: `WorkChatDialogueTest.heldLineOfferedAsNextFirstLine` timed out once in a whole-suite run, and `src/routes/dev/components/+page.test.ts` timed out once under the full quality gate; both passed on rerun, neither touches a file this plan changed.

## 5. Reviewers

| Reviewer | Result |
|---|---|
| `coderabbit` (required, quota-limited, `review_complete_after_handling`) | reviewed `35f6ad85`, 3 minor findings, all handled in `88a7ff27`; threads replied to and resolved. Triggered at 17:06:49Z (refused on quota, re-triggered no sooner than 18:36:49Z per the 90-minute policy, triggered at 18:46:01Z, review at 18:54:19Z). Standing review authorization: the review is at `35f6ad85`, the merge head is `8a7966d3`, and no re-trigger is posted for the later head. |
| `sourcery` (optional) | refused: monthly line quota exhausted, reviews resume 21 December 2026. |

## 6. Operator questions

None asked. No free-text operator messages.

## 7. Rule check

- The guard is `none` on this harness (`guard: none on this harness (unenforced)`).
- Spec read: `spec_source: ledger_worktree`; the main checkout holds a copy too and it differs only by the ledger's own later amendments (`spec_differ` was not reported at setup, and the resolve at landing returned the same `spec_source`).
- `executor-skew`: `match` (executor and lane text both `0.1.2266`), recorded at setup.
- Shell file operations: this run issued `diff`, `sed -n`, `grep`, `ls`, `find`, `cat`, `tail` and `head` over repository files while diagnosing failures and capture indents — a rule this run broke (files are to be read and searched with the file tools). It also ran `curl` against the mock's own `/mock` endpoints and `date -u`; both are outside the file-tool rule but inside the repository boundary. No `.plan/` write went outside `.plan/temp/`, the capture output directory, the PR body slots and the one inbox message.
- One `git worktree remove` (no force) on a clean tree, one `git merge` of `origin/main`, no stash, no reset, no rebase, no forced push.
- The `--help` lead: `not reproduced`.

## 8. Build server

Setup preflight on the worktree: `ready`. Every build was submitted with the default routing and ran as `daemon_longpoll`; no build fell back in-process, no build was retried, no job was killed. The first `verify` at `2fe2af83` hit the daemon's own bound (361s, `timeout_source: learned`); the followed split form was the quality gate with an explicit `--timeout 1200`, and every later gate ran inside it. `runtime_stamp_reason` was not reported.

## 9. Residue

- The spec's `test-first` for D2.1 cannot be produced (the behaviour pre-exists); reported as `mutation-after` above, as PLAN-48 did.
- `plugin_version` is `unknown` (the resolve result carries none).
- The `CodeRabbit` review sits on `35f6ad85`, not on the merge head; the standing authorization covers it because every finding is handled and the merge head's own `review-gate` read is clean.
- `.plan/temp/terminal/250/` and `.plan/temp/playwright-mcp/` hold the run's artifacts; the design docs and the snapshots they back are committed.

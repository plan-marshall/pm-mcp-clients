envelope_version=1
sender_type=plan
sender_id=rb-238-pm-api-null-marked-and-guard-residue
epic=ui-improvements
kind=landing
created=2026-12-06T08:16:26Z

```landing-facts
schema=landing-facts/1
plan_id=rb-238-pm-api-null-marked-and-guard-residue
epic=ui-improvements
pr=#738
merge_state=open
cleanup_owed=false
deliverables_total=5
deliverables_done=4
total_tokens=unknown
harness=opencode
model=deepseek-v4.1-flash/high
effort=high
plugin_version=unknown
executor_version=0.1.2241
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:blocked,merge:n/a
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

## Outcome

The plan is implemented and green on head `91fa7741`, but the run stopped before the merge on the operator's selection: the required reviewer CodeRabbit refuses this PR deterministically (172 files, 72 over its 100-file limit; its organisation subscription is cancelled), Sourcery is out of monthly quota until 21 December, and the operator chose **Split the PR first**. PR #738 stays open, unmerged.

## Deliverables

1. **D1 — met.** All 32 `pm-api` packages carry `@NullMarked` (30 were unmarked; `chat`/`changes` already were). The null-returning lookups the marker makes false are annotated `@Nullable`: 45 `fromWireOrNull` declarations (return and parameter), `EpicDecomposition.plan()`, and the `JsonTree` parse/read/write/accessor chain, plus the nullable parameters the Sonar analysis surfaced across `MessageCatalogue`, `ErrorTexts`, `HttpRequest`, `SseReader`, `ConfigOrigin`, `SourceKind` and the report/overview helpers. No checker exists in the POM chain, so the marker is declarative for javac; Sonar is the checker in CI and it drove the completion. Evidence order: `test-first` via D2's rule (the plan states D1 has no red test of its own) — red at `668e2abf` (30 unmarked packages), green at `81a3963f` (`maven-2026-12-05-221750.log`).
2. **D2 — not met as written.** The rule trips on `jspecify-partial` and `jspecify-missing-info`, passes on `jspecify-complete`/`jspecify-absent`, and is green on the real tree. The clause "fails on the tree at `0a8609d4`" is **not evidenced**: the detached base worktree reported `executor_in_worktree: absent` twice ("generation exited 0 but wrote nothing new; copy-from-main is disabled for this caller"), was removed both times per section 1, and no run used it. Order `test-first`; the red run at `668e2abf` lists the 30 unmarked packages but is not the base sha. This done-when is therefore not fully met.
3. **D3 — met.** `EntryRecordsTest.runtimeEntryResourceRefusesAMalformedLegacyPort` takes `Generators.letterStrings(1, 12)`; a full-file sweep found only `:449` feeding a `nonBlankStrings()` value into a number parse. Order `test-first`: red with the digit-string fixture `text = "7420"` on the `81a3963f` tree (log `c9ffb97935ab4dfea9f576b84f548118`, 2 failures), 200 unseeded repetitions green (log `c5bf9c06c8614b34a0a9f30e1b3e9003`, 200 tests), green at `40e04f26`.
4. **D4 — met.** `annotationBlockStart` steps over the nine declaration modifiers and over annotations interleaved between them; two `@ParameterizedTest`s over the modifier set, 18 fixtures, one interleaved fixture, and every pre-existing `LoggerLocks` verdict preserved. Order `test-first`: red at `40e04f26` (log `c75732907fde40eaac6c4f1019f706f2`, 9 failures), green at `c20042a5` (log `e23b5d62d13a493582608e2d6c68adfb`, 37 tests).
5. **D5 — met under the emit note's binding take-list.** The call matcher adds `Files.lines` and `Files.newBufferedReader`; the literal test is a path-segment match on `doc` or a `.adoc` suffix, so `javadoc/`/`adoc/` no longer trip. `.resolve("doc/…")` is deliberately **not** added: it would flag `StartContractTest`'s `ConfinedPath` path-building assertions (`root.resolve("doc/…")`) and break "the real tree stays clean"; the emit note binds "the added readers and the segment match". Under the body's literal text the `.resolve` clause is not met. Order `test-first`: red at `c20042a5` (log `729a0a391edc40fbba820db6035f6cc0`), green at `86e60093` (log `3e7f3c56ab21472da6aa924c63764911`, 42 tests).

## Personas and skills

- D1: `persona-implementer`; skills `pm-dev-java:java-core`, `pm-dev-java:java-null-safety`.
- D2–D5: `persona-module-tester`; skills `pm-dev-java:java-core`, `pm-dev-java:junit-core`, `pm-dev-java-cui:cui-testing`.
- Self-review: `persona-code-reviewer` (three rounds).
- Surface drift: the pre-commit rewrite and the Sonar sweep touched `pm-operator`, `pm-mock-runtime` and `pm-api` test trees beyond the spec's Expected Surface; no domain skill was added because the work is mechanical annotation/formatting in the already-loaded Java modules. Recorded here as required.

## Hypotheses

- jspecify on the `pm-api` compile classpath without a `pm-api` declaration — **confirmed**: `pm-api/pom.xml` declares none, `chat/package-info.java:27` imports it, the root POM admits `org.jspecify:*`.
- Marking compiles unchanged (no checker) — **confirmed for javac**, **refuted for CI**: Sonar enforces JSpecify and reported 128 new-code findings on the first analysis; they are now zero.
- `Generators.letterStrings(1, 12)` is the right replacement — **confirmed** (`NeedsOneCountTest:203`, widespread use).
- No guard fixture names `public`/`final` and the real users are package-private — **confirmed**.

## Findings

- Self-review round 1: 10 findings. Fixed in `a6abb7b2`: 32 `fromWireOrNull` lookups lacked `@Nullable`; the null-marked marker was read from raw text; the walk stopped at an annotation between modifiers; the class Javadoc overstated line reporting; the message dropped the module. Recorded, not code: the D5 `.resolve` omission and the pre-commit rewrite scope. Later recorded: the D3–D5 red tests share a commit with their fixes (red runs exist as logs; history cannot be rewritten, force-push forbidden).
- Self-review round 2: one Javadoc nit, closed in `67524bff`. Round 3: clear.
- Sonar: first analysis reported 128 new-code findings (reliability/maintainability, 3 vs 1). On the operator's "Keep rewrite, fix all 128" the lane annotated the underlying null contracts and removed now-dead checks across `pm-api`/`pm-operator`; the count went 128 → 24 → 11 → 1 → **0** (gate passed, 87.5% new-code coverage). The rewrite introduced no TODOs; the only "TODO-like" strings are the `XXXX-XXXX` pairing-code format.
- CI: one run failed `WorkChatDialogueTest.heldLinesAreKeptInOrder` on a generator seed (untouched module, pre-existing flake); the next run passed. All later heads are green.

## Reviewers

- **coderabbit (required): refused.** "Review skipped — too many files: this PR contains 172 files, 72 over the limit of 100"; the organisation subscription is cancelled. Re-trigger after every push was posted; the refusal is deterministic and cannot be changed by waiting. `review-gate` answers `required_review_missing`; 0 unresolved threads, 0 body findings.
- **sourcery (optional): refused on quota.** "10,000 reviewed lines for this month; reviews resume 21 December 2026."
- No formal review exists on any head.

## Operator questions

1. Sonar gate conflict (128 findings, 100+ pre-existing) — options: revert the rewrite / keep and fix all / keep and dismiss; selected **"Keep rewrite, fix all 128"**, with the note to fix any TODOs introduced by the rewrite (none existed).
2. Required reviewer unavailable (CodeRabbit 100-file limit + cancelled subscription; Sourcery quota) — options: merge with the gap / stop open / split; selected **"Split the PR first"**. The lane stopped; PR #738 is open.

## Rule check

- `executor-skew`: `match` (executor 0.1.2241, lane 0.1.2241). Spec read from `ledger_worktree`, no `spec_differ`.
- Base-sha evidence: the detached `238-pm-api-null-marked-and-guard-residue-base` tree reported `executor_in_worktree: absent` on both creations and was removed each time with `git worktree remove`; no clone, raw worktree, hand-run generator or harness edit was used.
- Violation recorded: early in D2 an `ls -la` on the fixture directory was issued as a shell file-listing (the lane requires the file tools); no other shell file operation was used for reading/searching.
- No forced push, no `git stash`/`restore`/`checkout --`/`rebase`; no `git branch -D`.
- Guard: `none` on this harness (unenforced) — no audit log exists; the run reports this as unenforced, not as "all kept".

## Build server

Setup preflight `ready`. Every build was routed with `mechanism: daemon_longpoll`; no `in_process_fallback`, no launch-fault retry, no killed job. One wrapper bound expiry (`verify -Ppre-commit`, `timeout_used_seconds: 622`, `timeout_source: learned`) was recorded and the same gate re-run with `--timeout 1500`; it was green. Green gates at `2aa58f64`, `a6abb7b2`, `67524bff`, `fb08249c`, `2aa1bc24`, `4dd94944` and `91fa7741`; the final head's `verify -Ppre-commit` is the CI `build (25)/(27)` and `integration-tests` runs, all green.

## Residue

- **D2's base-sha evidence** is unattained (executor absent from the detached tree) and its done-when is reported not fully met.
- **D5's `.resolve("doc/…")`** is omitted by the emit note's take-list; naming it here so the omission is not silent.
- **The PR is 172 files** (30 package-info, 42 guard fixtures, the tests, the pre-commit rewrite of 56 incidental files, and the Sonar annotation sweep). CodeRabbit's 100-file ceiling is why the operator chose to split.
- **The pre-commit rewrites** touch `pm-operator`/`pm-mock-runtime` beyond the plan's surface, including `RawEscapeGuardTest`'s `throws IOException` → `throws Exception`; they are the mandatory quality-gate output, kept on the operator's word.
- A split must keep the guard fixtures and the annotation sweep together with the packages they describe; the pre-commit rewrite of untouched modules can be dropped from the split to reduce file count.

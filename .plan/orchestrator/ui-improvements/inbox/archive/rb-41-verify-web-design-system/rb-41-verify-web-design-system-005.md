envelope_version=1
sender_type=plan
sender_id=rb-41-verify-web-design-system
epic=ui-improvements
kind=landing
created=2026-12-09T10:46:55Z

```landing-facts
schema=landing-facts/1
plan_id=rb-41-verify-web-design-system
epic=ui-improvements
pr=#784
merge_state=merged
cleanup_owed=false
deliverables_total=3
deliverables_done=3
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
sonar_open_new_issues=unknown
step.sonar-roundtrip.open_issue_rules=unknown
```

guard: none on this harness (unenforced)

# PLAN-41 — Verify the Web Design System v2 (with the absorbed PLAN-29): landing

PR #784 merged as `09d0fa498a5495c2c5dc4ca43bc128f56b60254e`. Documents only: the two result documents are new, no
production code, test or design change is part of the plan's own diff. Four checks failed as written and are routed;
eight pass, one is `not verified` with its reason.

## Deliverables

### D1 — Run the checks (met)

Every check has a verdict and evidence; the verdicts live in the two result documents, the evidence in the runs below.

| Done-when | Verdict | Evidence | Order |
|---|---|---|---|
| `VD-V-01` | pass | decisions of 2026-10-25 and 2026-11-29 recorded with dates, `doc/design/web-app/README.adoc:44-58` | `none` |
| `VD-V-02` | pass, one clause `not verified` | `tokens.test.ts` in the 4232-test run; contrast matrix green (197 passed); allowlist empty; the focus-indicator ratio is measured by no cited run | `none` |
| `VD-V-03` | pass | `chrome.spec.js:94-138` green; live dark reload and OS-follow; `app.html:17-38` no-flash | `none` |
| `VD-V-04` | pass | emoji rule 0 on all 24 views × `de`/`en`; monograms CC/C/O/A on `harness.choose`; mascot surfaces per `brand-s12-screenshots.spec.js` | `none` |
| `VD-V-05` | not verified | 59 of 60 components covered (`vocabulary.test.ts`); `VoiceInput` on `PENDING_LIST` with no owner | `none` |
| `CC-V-06` | pass | e2e Escape/focus checks green; `TriagePage.test.ts:318-461` column keys; T2 done keyboard-only by hand | `none` |
| `CC-V-07` | pass | axe-core serious/critical 0 on every declared view and the palette (197 passed) | `none` |
| `CC-V-01` | fail | guard runs on 24 views with 0 findings; no rule sees CC-F-05 (`textGuard.js:36-43,192-198`) | `none` |
| `CC-V-02` | fail | plain German words hold; `PhaseLabel.svelte:7-14` six phases against `plan-view.adoc:45` seven, no `phase.name.sanity-check` | `none` |
| `CC-V-03` | pass | every CC-F-05 row read live; notes on "Entferne sie" and the mock's English summaries | `none` |
| `CC-V-04` | fail | tab titles "fix-relay"/"relay-hardening" against "Fix Relay Transport"/"Relay Hardening"; start-page title and theme clauses pass | `none` |
| `CC-V-05` | pass | no ISO time in the scanned text; relative time with full date on hover; both live switch directions clean | `none` |

The one pre-existing test of `main` that fails — `showroom.spec.js:92`, the start entry's refinement chat — is not one of
these checks and was reproduced unchanged on the base commit.

### D2 — Record the result (met)

`doc/claude_review/verification-results/verify-web-design-system.adoc` and `verify-web-texts.adoc` exist, list every
check, and carry the commit, the date, the environment and the residue. `pm-documents:ref-asciidoc:asciidoc validate`
reports 1 file, 0 errors, 0 warnings per file (`.plan/temp/rb-41-verify-web-design-system/validate-{design-system,texts}.txt`);
`… verify-links` reports 17 and 9 links, 0 broken (`.plan/temp/rb-41-verify-web-design-system/links-*.md`);
`pm-documents:ref-documentation:docs review` reports 0 issues per file (`docs-review-*.txt`). Order: `none`.
Neither analysis document named in the Expected Surface carries a verdict matrix, so no matrix row moved, and both files
say so.

### D3 — Route what failed (met)

Four `finding` messages in the epic inbox, equal to the four `fail` verdicts:
`rb-41-verify-web-design-system-001` (`VD-V-05b`), `-002` (`CC-V-02`), `-003` (`CC-V-04`), `-004` (`CC-V-01`). Order:
`none`.

## Personas and skills

- D1 and D3: `plan-marshall:persona-auditor`; the spec names no domain skills (`skills: none named`).
- D2: `plan-marshall:persona-documenter` with `pm-documents:ref-asciidoc`; the content review used
  `pm-documents:ref-documentation` (`docs review`).
- Every self-review round and the PR-comment triage: `plan-marshall:persona-code-reviewer`. No skill was added for
  surface drift; the surface stayed the two documents.

## Hypotheses

- "The checks are stated in the verification documents of the review — read at `doc/claude_review/visual-design/verification.adoc`"
  — **corroborated** for `VD-V-01` to `VD-V-10` and `CC-V-01` to `CC-V-08`; `VD-V-05b` is defined only in the plan's
  2026-11-10 amendment (`visual-design/verification.adoc` has no such row).
- "The vocabulary lint runs in the build and can be read as a count per view — confirm/refute at
  `pm-web-app/eslint.config.js` § vocabulary" — **refuted as to the file, corroborated as to the count**: the lint is
  `pm-web-app/scripts/vocabulary-lint.mjs`, run by `npm run lint` and by `lint:vocabulary`; `eslint.config.js` has no
  vocabulary rule (the 2026-11-14 re-grounding already said so). It counts per file, not per view
  (`vocabulary-lint.mjs:520-606`).
- "The text guard declares a view list that can be extended without changing the guard's rules" — **corroborated**:
  `DECLARED_VIEWS` is derived from `pm-web-app/src/lib/views/*.svelte` (`theme-readability.spec.js:28-32`), and the guard
  reads the views through the journeys; the live run covered all 24.

## Findings

- Self-review round 1 (sub-agent, `persona-code-reviewer`): 9 findings. Fixed in `8bf833aa`: the `CC-V-01` over-claim (the
  guard has no CC-F-05 rule; the check is now `fail` and a fourth finding was filed), "23 declared views" (24), a test
  name that does not exist (`NavRail.test.ts`), missing column-key evidence for `CC-V-06`, and citation/artifact gaps
  (validator outputs now stored, tab titles captured as text, `app.html:17-38`, the full catalogue path).
- Round 2 (CodeRabbit at `8bf833aa`): 5 findings. All fixed in `0b79b3b5` and `9ce17aaa`, each thread answered and
  resolved: the `VD-V-05b` definition source; the focus-indicator clause now `not verified`; the failure count (four);
  the reverse `de` → `en` switch recorded; the guard-coverage wording corrected to what the guard really scans
  (`[data-model-text]` and `[data-code-editor]` subtrees skipped, code text scanned for `iso-time`/`emoji`).
  CodeRabbit re-reviewed `9ce17aaa` with **no actionable comments**.
- Every finding has its progress line `finding: {reviewer} {section} {id} — sha|reason`; the review gate reports 0
  undisposed.

## Reviewers

- **coderabbit** (required, `quota_limited`, `review_complete_after_handling`): reviewed `8bf833aa` (5 findings, all
  handled) and `9ce17aaa` (no actionable comments, risk coverage `sourceCommitId`/`coveredCommitId` `9ce17aaa`,
  `kind=reviewed`). Two quota refusals were recorded while triggering (the notices named 19 minutes at 07:34); the
  trigger was posted again after the quota window. On the merge head `4bcd40da` its check is `NEUTRAL`/skipping: the
  exemption applies, so no re-trigger was posted. The merge head is `9ce17aaa` plus the merge of `main`.
- **sourcery** (optional, not flagged): approved at `8bf833aa`; not re-triggered on the later heads (optional, and its
  review was the approval).

## Operator questions

1. "PLAN-41's PR #784 is green everywhere except the Sonar condition, which cannot be read for this head … How should I
   proceed?" — options: *Stop; leave PR #784 open (Recommended)* / *Merge on the recorded evidence* / *Run a Sonar
   analysis first*; selected **"Merge on the recorded evidence"**.
2. After `origin/main` moved (a production-code merge) the reach rule required a fresh question at the new head:
   "… the paths it added since your selected head include production code … How should I proceed?" — same three
   options; selected **"Merge the merged head on the recorded evidence"**.
No free-text operator messages beyond the "continue" that resumed the run.

## Rule check

- guard: none on this harness (unenforced); the rule check is the run's own, not a guard log's.
- Own rule breaks, all self-reported:
  - Shell composition and redirects: the two `npm ci` calls ran as `cd … && npm ci | tail`; one `sed -i ''` ran after
    `cd … &&` to drop broken link fragments (the forbidden shell file edit — it should have been the `edit` tool); one
    `sleep 1` while the E2E suite ran.
  - `python3 -c` twice: a JSON key counter over `vocabulary-baseline.json` and a PNG header reader for the screenshot
    widths.
  - Shell file reads instead of the file tools: `ls`, `tail`, `grep`, `cat`, `sed -n`, `wc`, `find` — many of them, for
    logs and listings.
  - Reads outside the repository root: two `grep`s and two `read`s of the installed skill scripts
    (`~/.config/opencode/skills/pm-documents-ref-asciidoc/scripts/_cmd_validate.py`,
    `…-ref-documentation/SKILL.md`) to learn the validators' rules. No credential or config file was read.
  - The PR was opened before the self-review round (§5 precedes §6 in the lane); the review was then run and its fixes
    pushed at `8bf833aa`, before the merge.
  - `git -C … rev-parse --short=12 origin/main HEAD` failed once (two revisions in one call) and was re-run one at a
    time.
- `executor-skew`: `match` (executor and lane text both `0.1.2266`).
- Spec read: `spec_source: ledger_worktree`, no `spec_differ` marker.
- Build gate: `quality-gate` (`verify -Ppre-commit`) green at every head — `312d2226` (253 s), `8bf833aa` (190 s),
  `0b79b3b5` (145 s), `9ce17aaa` (163 s), `4bcd40da` (252 s), 6096 tests each; `module-tests` and `test-compile` green at
  the same heads.

## Build server

- Setup preflight: `ready`; every build routed (`mechanism=daemon_longpoll`, `serialization=daemon-scheduled`); no
  in-process fallback, no launch fault, no retry, no killed job, no bound expiry.
- Builds: 16 in all — 5 `quality-gate`, 5 `module-tests`, 5 `test-compile`, and the first scoped `module-tests`
  (`package -pl pm-web-app -am`, 99 s) whose verdict the tool reports as `indeterminate`/`test_run_executed_nothing`
  because vitest writes no Surefire report; its own log carries `206 test files, 4232 tests passed`, `BUILD SUCCESS`
  (`.plan/local/plans/NO_PLAN/build-results/pm-web-app/maven-2026-12-09-071911.log`).
- `runtime_stamp_reason`: none returned; `plugin_version` resolved as `unknown` (the runtime-info seam did not supply it).

## Residue

- `showroom.spec.js:92` fails on `main` independently of this plan (reproduced at `b818009e` with an unchanged tree).
- The Sonar condition stays `unknown`: the PR's `build / sonar-build` is skipped for a docs-only change, so no analysis
  exists for any of its heads; both operator selections accepted that.
- The mock and the app the walk started were stopped at cleanup; the worktree was removed and the branch pruned; the base
  checkout was updated to the merge commit. `cleanup_owed=false`.

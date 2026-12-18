envelope_version=1
sender_type=plan
sender_id=rb-6-identity-marks
epic=ui-improvements-2
kind=landing
created=2026-12-18T22:20:05Z

```landing-facts
schema=landing-facts/1
plan_id=rb-6-identity-marks
epic=ui-improvements-2
pr=#886
merge_state=merged
cleanup_owed=false
deliverables_total=4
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
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## Deliverables

- **D1 — the style guides state the scheme — met.**
  - Done-when: `asciidoc validate` and `verify-links` over `doc/design` report no new finding against base; `git grep -n "kind-project" -- doc/design` shows no sentence saying the project kind icon stands first; `doc-review` passes on changed documents. Order `none` (no failing run captured). Evidence: validate 84 files, 163 errors, 12 warnings, 51 non-compliant (base 83 files, 163/12/51 unchanged); verify-links 3254 links, 746 broken (base 3248/746; same broken count), 0 format violations, 0 unreadable; docs review 0 issues on changed documents; grep 5 hits, none claiming first placement. Artifacts: `.plan/temp/rb-6-identity-marks/links-final.md`, progress file; commits `3ba80e1e`, `f16c5cc4`, `69307a01`. PR body Test evidence carries the same line.
- **D2 — the two marks are components, with tokens and the glyph set — met.**
  - Done-when tests/evidence order `test-first`: red test commit `91f06213` (job `354928feb4e141de8ad7b78467ba64d8`, log `.plan/local/plans/NO_PLAN/build-results/default/maven-2026-12-18-063514.log`; identity token tests failed 12 and the missing modules ProjectMark/EpicMark/identityIcons could not resolve); implementation commit `e95ffafe`; scoped `verify -pl pm-web-app` green at `2c074085` (216 files, 4591 tests, log `pm-web-app/maven-2026-12-18-101518.log`); review fixes `463ad59a`, `4bfbb04c`, `70b1c58f`. Tests cover contrast ≥4.71 fills and ≥5.66 tones from tokens in both themes with below-figure mutation checks, OKLCH/gamut-bisection tone derivation within one 8-bit step, refusal of empty/non-two-grapheme marks, accessible names with/without glyph, exact 24 glyph names/excluded names/drawable shapes/asset URLs, token parity across all four theme blocks, and the vocabulary carries 64 names. PR body Test evidence names the red and green runs.
- **D3 — browser check — met.**
  - Done-when: landing report names states checked and what was seen, with captures; lane stops before merge for operator release. Order `none` (no failing run captured). Captures: `.plan/temp/rb-6-identity-marks/components-light-1440.png`, `components-dark-1440.png`, `components-light-forced-colors-1440.png`, `components-dark-forced-colors-1440.png`. Seen: `/dev/components` has both light and dark theme fixtures; 80 marks per theme (10 fills + 60 epic tones), 79 letters marks + 1 glyph (feather), sizes 20/24/32/48, 16 px favicon loaded (naturalWidth 16) beside `[CL]`; forced colours active with transparent tiles, 1px solid outline and outlined epic front; 390 px fixture width 277 px, no own overflow (pre-existing DataTable overflow unrelated). Theme audit green at `70b1c58f` (199 passed, job `8a2ff522eac34a84bf8b429faa7166d3`, log `pm-web-e2e/maven-2026-12-18-192413.log`); full e2e chromium green at `70b1c58f` (334 passed, job `fe43b8a2789b49b699ef8476352a6995`, log `pm-web-e2e/maven-2026-12-18-193706.log`). PR body Test evidence carries the captures and states.
- **D4 — open row menu above following rows — not met as a built deliverable; recorded not built under the spec's provenance clause.**
  - The spec's provenance says to re-read the point at this plan's head before building and record a point that no longer holds, not build it. At head, `RowLink.svelte` has `position: relative` and `container-type: inline-size`, but in Chromium 129+ (and current CSS container queries) `container-type: inline-size` no longer establishes layout containment or a stacking context; computed `contain` is `none`. The full e2e chromium run with the lift removed passed all 335 tests including the first-row menu `elementFromPoint`/click case (job `7976d67be7d04a4db51264258be5579e`, log `.plan/local/plans/NO_PLAN/build-results/pm-web-e2e/maven-2026-12-18-112704.log`). Recorded in commit `b57019ee`; `RowLink.svelte`, `RowLink.test.ts` and `work-list.spec.js` match `origin/main`. Not counted in `deliverables_done`; no failing test is claimed because no fix was kept.

Per-head test runs: branch head `70b1c58f` full `verify` green 6209 tests (log `default/maven-2026-12-18-182223.log`), `verify -Ppre-commit` green 6209 tests (log `default/maven-2026-12-18-183003.log`), `package -DskipTests` green, theme audit green 199, e2e green 334. Merge head `41f56a63` (origin/main merged) full `verify` green 6316 tests (log `default/maven-2026-12-18-211510.log`), `verify -Ppre-commit` green 6316 tests (log `default/maven-2026-12-18-212405.log`), `package -DskipTests` green; CI green at merge head; Sonar confirmed 0 at merge head. `package` module-tests attempts on branch head hit pre-existing load-sensitive timeouts (web-app `+page.test.ts` Compose 20s and pm-operator virtual-screen tests) while full `verify` at the same head was green.

## Personas and skills

- D1: `plan-marshall:persona-documenter`; skills `pm-documents:ref-asciidoc`, `pm-documents:ref-svg-diagrams`, `pm-documents:ref-documentation`.
- D2: `plan-marshall:persona-implementer`; skills `pm-dev-frontend:javascript`, `pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`.
- D3: `plan-marshall:persona-integration-tester`; skills `pm-dev-frontend:javascript`.
- D4: `plan-marshall:persona-implementer`; skills `pm-dev-frontend:css`, `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`.
- Self-review: `plan-marshall:persona-code-reviewer` (three rounds; round 3 `nothing open`).
- Added for the operator's standing rule 2026-11-29: `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`.
- Surface drift: `doc/design/web-app/components.adoc` and `pm-web-app/src/lib/vocabulary.test.ts` (identity part and closed vocabulary entries required by components-identity being a new part); `pm-web-app/src/styles/identityTokens.test.ts` is the surface's permitted new test in `src/styles/`.

## Hypotheses

- The spec carries no `HYPOTHESIS` claim labels (two `OBSERVED` Claim Labels only); no hypothesis to confirm or refute.
- D4 source-line hypothesis confirmed from source (`RowLink.svelte` has `position: relative` and `container-type: inline-size`; `ActMenu.svelte` absolute with `--layer-menu`), but the claimed stacking-context consequence was refuted by measurement/e2e at head (see D4).

## Findings

Self-review round 1 (sub-agent code-reviewer): 18 findings; fixed in `f16c5cc4`, `2c074085` (token value parity across root/mediaDark blocks; document corrections including `[MC]`, `[OB]`/`[AS]`/`[LP]` terminal examples, print table columns, heading references; `components.adoc` five parts and vocabulary test 64 names); D4 was questioned then; measured Chromium 129+ behavior and e2e log confirmed the provenance point no longer holds, so D4 recorded not built. Round 2: must-fix docs (print `--color-mascot-outline` exception documented in `theme-readability.adoc`/`README.adoc`; `static/identity-mark-favicon.svg` added to audit allowlist narrative), minor letter regex note not adopted (spec fallback allows letter+digit), D4 report note kept; fixed `69307a01`. Round 3: `nothing open`.

PR review comments: CodeRabbit required reviewed `495eea01` and `4bfbb04c` (merge risk Low). Inline print-color-adjust/CanvasText fixed in `4bfbb04c`; grapheme counting fixed in `70b1c58f`; rounding concern answered with reason (spec table literal ochre `#926e10` raw 4.708 rounds to stated 2-decimal figure 4.71, changing hex contradicts authoritative table); review-body additional ("derive coverage lists") answered with reason (contract lists are literal and test-independent; deriving them from production constants would be tautological). Optional Sourcery reviewed `31d16883`: 17 inline threads fixed or covered by D4 removal; all threads replied and resolved. All 21 review threads resolved; review-gate facts on merge head: unresolved 0, review_body_findings_total 0, review_body_findings_handled 0, `merge_allowed: true`.
SonarCloud: 0 new issues at `70b1c58f` and confirmed 0 (+0 hotspots) at merge head `41f56a63` (analysis revision = head); quality gate OK.

## Reviewers

- **coderabbit** (required; `quota_limited=true`, `review_complete_after_handling=true`): trigger `@coderabbitai review` posted at `11:14Z` on `31d16883` was rate-limited; re-triggered at `12:43Z` on `f2cdbabe` refused; re-triggered after the 90-minute policy wait at `14:14Z` returned "Already reviewed the last commit" after its review landed on `495eea01` at `13:35:56Z`; it then reviewed `4bfbb04c` at `14:33Z`. All findings handled and all threads resolved. Qualifying review on record names `495eea01`/`4bfbb04c`; per `review_complete_after_handling=true` no re-trigger was owed on later heads, and `review-gate --required-reviewer coderabbit` returned `merge_allowed: true`.
- **sourcery** (optional; `quota_limited=true`): triggered `@sourcery-ai review` at `11:14Z`; reviewed `31d16883`; 17 inline findings and 3 review-body summaries; all threads fixed/resolved; optional, not gating.

## Operator questions

1. "PLAN-6 has reached the Deliverable 3 stop before merge… captures … gates on head 70b1c58f … Do you release the merge?" Options: "Release the merge once" / "Hold and do not merge". Selected: **Release the merge once**.
2. "Your release was selected at head 70b1c58f, but origin/main had moved and its merge brought production code into merge head 41f56a63 (pm-operator Config/Credentials/StateDialogue/ProjectSelector and pm-web-app onboarding ConsentBox/ConsentScreen/views/screens changes), so that selection does not cover the new head… gates on head 41f56a63 … Do you release the merge for head 41f56a63?" Options: "Release the merge once" / "Hold and do not merge". Selected: **Release the merge once**.

No other operator messages.

## Rule check

- guard: none on this harness (unenforced); no guard-log line exists for the run.
- Spec read: `spec_source: ledger_worktree`; `spec_differ` not reported. `executor-skew`: `match` (executor 0.1.2266 = lane 0.1.2266). Build routing: `auto`, `executor_in_worktree: present` at setup.
- Shell rule exceptions (own actions): used `ls`, `grep`, `tail`, `wc`, `head`, `stat`, `pgrep`, `ps`, `date`, `rm -f pm-web-e2e/.audited-views.json`, `curl` against the local dev server, and shell pipes (`ls … | head`, `grep … | tail`, `pgrep … | head`, `grep -E`, `curl … | head`, `ps … | grep`) to inspect build logs, list result files and check the local server. Source edits were made in the worktree only with file tools; builds, tests and CI actions used the Maven build commands / `ci` verbs (theme and e2e through Maven with `-Dpm.mock.webPort=20060 -Dpm.web.port=20061`), except the local manual Vite start/stop via `pm-web-app/start.sh`/`stop.sh` for the browser check. One `rm -f` removed a generated test artifact; no source file was touched by shell.
- Sub-agents: self-review rounds 1-3, one section-extraction sub-agent; no sub-agent edits. One background `build_server wait`/`wait-for-comments` moved to background by shell timeout; no job killed. No `git clone`, no raw `git worktree add`, no hand-run executor, no rebase/force-push/stash.
- `.plan/` state: only `.plan/temp/`, the `ci` body slots and the one inbox message; never edited the spec or `.plan/orchestrator/`.

## Build server

- Setup preflight: `ready`; worktree executor present. All builds routed `daemon_longpoll` (mechanism), no fallback.
- Failures/timeouts recorded: full `verify` bound 873s at `58ddcd7e`; attempts at `495eea01`/`4bfbb04c`/`70b1c58f`/`41f56a63` hit pre-existing load-sensitive Vitest/surefire timeouts and daemon bounds (logs under `.plan/local/plans/NO_PLAN/build-results/`); final merge-head `verify` green 6316 tests job `bd024052bcc4417986b7a71f65fb56a7` (516s, log `default/maven-2026-12-18-211510.log`), `verify -Ppre-commit` green 6316 tests job `bb361c5ab6f54ca68366b09f1e571335` (613s, log `default/maven-2026-12-18-212405.log`), `package -DskipTests` green job `3635bf96310d4c7cbe9ac30ef8f33f4d`. No `killed` job; no launch-fault retry. `runtime_stamp_reason` absent; `plugin_version` reported `unknown`.

## Residue

- **D4** is recorded not built (provenance point refuted at head in Chromium 129+); it is not counted in `deliverables_done`. Its e2e evidence log is `pm-web-e2e/maven-2026-12-18-112704.log`.
- **Module-tests** `package` attempts at `70b1c58f` timed out on pre-existing load-sensitive tests (web-app `+page.test.ts` Compose 20s and pm-operator virtual-screen tests); full `verify` and `verify -Ppre-commit` green at the same head and at merge head cover the tests. Theme audit/e2e were green at branch head `70b1c58f`; after merging origin/main at merge head `41f56a63`, full verify/pre-commit and CI were green (theme/e2e not re-run on the merge head).
- D1 validation baseline retains pre-existing findings: 163 validate errors/12 warnings/51 non-compliant and 746 broken links over `doc/design` (unchanged against base); docs review 0 on changed documents.
- `plugin_version` is `unknown` per resolve; `total_tokens` is `unknown`.
- PR #886 merged at `c3848ec5577f14b4c29402cba1b3052d5255192f`; worktree removed, branch and remote ref pruned, main switched and pulled to the merge commit.

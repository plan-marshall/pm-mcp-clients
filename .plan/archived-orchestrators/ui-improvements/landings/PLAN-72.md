# Landing Analysis: PLAN-72 — old tokens out, the attention colour as text takes the text token

epic: ui-improvements
workstream: WS-03
pr: #759 (merge commit `bea1a3db49cb0beadbdcd57e7d20dddfeaf84d5a`, merged 2026-12-07T17:34:39Z, branch `chore/72-web-token-cleanup-lint`, head `85e71d7f`)

> Landing record for one shipped plan. Runbook lane (sender `rb-72-web-token-cleanup-lint`, message `-001.md`, created 2026-12-07T18:23:28Z, drained in the round "analyze, land and emit"). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged tree through `git show bea1a3db:`. The lane's facts are leads: its progress file, `guard.log` and build logs were not opened. 49 files, +296 −255 (2 docs, `tokens.css`, `tokens.test.ts`, 45 style files). The plan was emitted on 2026-12-07 and merged the same day.

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 the aliases out, the files on v2 names | shipped as specified | the diff of `tokens.css` removes only the 26-alias block and the sentence at the old `:6`, no token value moves; the `OLD_TOKEN_NAMES` literal (`tokens.test.ts:163-190`, 26 names) equals the old `ALIASES` keys, same names and order; `ALIASES`, the `!(name in ALIASES)` clause and the alias test are gone; every replaced line of all 44 files maps to the v2 name the old `ALIASES` table gave (read in full, not sampled); zero hits of the 26 names at `bea1a3db` outside the literal and one string at `PlanView.test.ts:3957`; base count 179 lines in 44 files (the spec's 195 was a per-token count, `LessonSourceModal.svelte` is deleted) |
| D2 the attention colour as text (UA-084) | shipped as specified | the ten text sites on `--color-attention-text`: `CredentialEntry.svelte:157`, `PlanChanges.svelte:588`, `ListenerOffView.svelte:125`, `ProjectExplorerView.svelte:2002`, `ProjectOnboardingView.svelte:1147,1295,1385`, `SettingsView.svelte:1993,2008`, `choice-screen.css:147`; the borders stay on `--color-attention` (`FindingsReviewModal:574`, `PlanSettingsModal:376,387`, `PlanView:2858,3091`, `ProjectOnboardingView:1365`); the dot-token set is derived from the source (`tokens.test.ts:970-972`), then pinned to `['--color-attention','--color-neutral']`; the pair `--color-attention-text` on `--color-bg-surface` stands at `:241`, the subtle pair stays at `:227` |
| D3 the design text follows | shipped as specified | the section "Old Token Names as Aliases" is gone from `theme-readability.adoc`; the alias clause is dropped; the theme-test line names `--color-text-primary` on `--color-bg-surface`; `README.adoc:391` is one sentence; no sentence in `doc/design/web-app/` says the v1 names are declared |
| D4 the browser check | not shown by reading | the computed colours follow from the token values (`#8a5200` / `#f6c46b` / `#b86e00`, `tokens.css:96-98,148-150`); the 20 + 20 captures are the lane's |
| Constraints | met | no token value changed; no dependency (no `package.json` or POM in the diff); no `{@html}`, `innerHTML` or timer wait added; no test reads an `.adoc`; stylelint, vocabulary lint and the z-index allowlist untouched |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (49 files, a mechanical sweep whose defects live in a mapping); the orchestrator re-read the load-bearing points at `bea1a3db`: the two new scans (`tokens.test.ts:938-1018`), the vacuous assertion (`PlanView.test.ts:3957`), the attention token values (`tokens.css:94-100`), and the absence of old names outside the tests.
- **Verdict:** layer 1 sound; layer 2 confirmed with three weak spots; layer 3 no defect found. The code is safe on `main`.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (info) | the spec's 195 uses in 45 files is a per-token count; the lines are 179 in 44 files | checked | confirms | the leaf summed `git grep -c` at the base; `LessonSourceModal.svelte` deleted (#710) |
| L1-2 (info) | `doc/claude_review/visual-design/proposals.adoc:66` still says old tokens stay as aliases during the migration | checked | confirms | a historical proposal outside `doc/design/web-app/`; out of scope |

No layer-1 verdict is persisted: no finding names a corpus claim of a staged spec.

### Layer 2 — Implemented

- The `OLD_TOKEN_NAMES` test (`tokens.test.ts:938-966`) walks `src/` recursively for `.svelte` and `.css` (routes and styles included), blanks comments, matches `--[a-zA-Z0-9_-]+` greedily (so `--color-primary` never matches inside `--color-primary-hover`), guards the literal with `size === 26`, and can fail in both directions. Sound.
- The dot-token scan (`:968-1018`) matches `color:` but not `background-color:` or `border-color:` (the character before `color` is `-`), covers multi-line values and `var(--x, fallback)`, scans `<style>` blocks of `.svelte` files with correct line offsets, and fails at the base on `PlanChanges.svelte:588`. Sound.
- **L2-1 (minor):** the spec's mutation (light `--color-attention-text` to `#b86e00`) also breaks the pre-existing pair on `--color-attention-subtle` (`:227`), so it does not isolate the new pair (`:241`). The lane's mutation run is a lead.
- **L2-2 (minor):** the dot-token scan has no positive control: the two `.test()` guards (`:980-981`) prove `background-color` and `border-color` do not match, but nothing proves a plain `color: var(--color-attention)` does. A regex edit that stops matching `color:` would pass green on the real tree.
- **L2-3 (minor):** `PlanView.test.ts:3957` `not.toContain('--color-bg-subtle-hover')` is vacuous now: no file declares or uses the name any more, so the assertion cannot fail.
- Info: the inline `style="color: …"` attribute, the `style:color=` directive and properties other than `color` (`fill`, `stroke`, `text-decoration-color`) are outside the scan by spec; no dot token appears in any of them at the base or the head.
- Not shown by reading: the red run at `78e1c83d` (205 violations), the green runs (4121/4121 scoped, 5983/5983 full and `-Ppre-commit`), the mutation run, the browser captures, `-Pe2e` (314 passed, 75 skipped, 1 failure the lane says is old).

### Layer 3 — Correct

- No look change at a non-UA-084 site: every v1 name resolves to the same v2 name as the old table; the only value change is the ten intended text sites (light `#b86e00` → `#8a5200`, dark `#f2a93b` → `#f6c46b` as text colour).
- Contrast of the moved sites (the leaf's hand estimate, not run): about 6.4:1 on white and 5.9:1 on `#fff4e0`; above 5:1 on the other light grounds; far above 4.5:1 in dark. Only the surface and attention-subtle grounds are in `TEXT_PAIRS`.
- No dot-token text use remains: every `color:` hit of `--color-attention|--color-warning|--color-neutral` at the head is a `background-color` or `border-color` line (`AttentionStrip:45`, `StatusLabel:34,61,69`, `LiveIndicator:100,105,110`, `choice-screen:148`). No mixed shorthand.
- **Not shown by reading:** the lane's e2e run reports one failure on `main` at `pm-web-e2e/tests/showroom.spec.js:88` (`data-testid="chat-panel"` replaced by #744); not re-run.

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| no new dependency | conforms | no `package.json`, POM or lockfile in the diff |
| ES modules, no `innerHTML`/`{@html}`, no timer wait in a test | conforms | none added |
| ADR 002: tests read no documentation | conforms | the new tests read `.svelte` and `.css` only |
| keep-minimal list | conforms | no token value, fallback, font weight, focus rule or transition changed |
| commit each red test before its fix | conforms | `78e1c83d` (red) → `61efeafe` (fix) → `85e71d7f` (docs) |
| ZERO Sonar, tests green, browser checks | PR-level confirmed by the gate, run results not shown by reading | PR gate `OK`, 0 new issues, 0 hotspots; see Anomalies for `main` |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L2-1 the mutation does not isolate the new pair | minor | `tokens.test.ts:241`, `:227` |
| L2-2 the dot-token scan has no positive control | minor | `tokens.test.ts:970-981` |
| L2-3 vacuous negative assertion | minor | `PlanView.test.ts:3957` |
| L1-2 historical proposal text | info | `proposals.adoc:66` |

## Metrics and Anomalies

- Tokens: `unknown` (`total_tokens=unknown`, `model=unknown`, `effort=unknown`): the landing message is INCOMPLETE under `inbox landing-check` (three missing keys), the `antigravity` harness gap (the `opencode` gap of decision 8, 2026-11-23, in another harness). `plugin_version=0.1.0`, `executor_version=0.1.2248`.
- Duration: emitted and merged on 2026-12-07 (about 10 hours between the running record and the merge).
- **Anomaly — the Sonar quality gate of `main` is red** (not caused by this plan). `Maven Build` on `main` fails in `build / sonar-build` ("QUALITY GATE STATUS: FAILED", run 47880433474 for `bea1a3db`), and did so at `4ef04193` and `4450c870` too; it was green at `6823b821`. The gate condition is `new_reliability_rating` (actual 3, threshold 1); security, maintainability, coverage (90.4), duplication and hotspots are OK. `sonar_rest search --types BUG` on the project shows 34 open bugs: `java:S2583` "condition always true/false" (about 26, in `pm-api` and `pm-operator`), `java:S2637` "@NullMarked but null returned" (6) and `javabugs:S2259` (1, `RoleSummaryResource.java`). They sit in code none of the last three plans touched (the first red run is the web-only PLAN-73). Lead, not verified: a Sonar rule or analyzer change on 2026-12-07 makes old code count as new on `main`. The PR-level gates stay green because they only see the diff.
- The lane's own note: the theme-readability workflow is green on `bea1a3db`.

## Routing and Merge Behavior

- Review: CodeRabbit (required) reviewed the final head `85e71d7f`, no actionable comments, 0 threads; Sourcery refused twice on quota (optional, resumes 21 Dec 2026). `runbook_lane review-gate --pr-number 759` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`: identical to the landing.
- CI: all required jobs success or skipped on the PR head; merge commit `bea1a3db` (`Theme Readability Audit` and `Integration Tests` success; `Maven Build` failure, above).
- Sonar at the PR head: the lane reports `sonar_open_new_issues=0`, the Quality Gate `OK` (`step.sonar-roundtrip.quality_gate_status=ok`); the PR check agrees.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 759
- [x] row `landing` stamped `landings/PLAN-72.md`
- [x] row `plan_marshall_plan_id` stamped `rb-72-web-token-cleanup-lint`
- [x] epic.md narrative reconciled
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

- **The Sonar gate of `main` (above)** is an Open Defect of the epic: it breaks the project's zero-finding rule, though no plan of the epic caused it. Routing needs the operator's word (a plan, or a Sonar-side fix); nothing is staged.
- L2-1, L2-2 and L2-3 stay in this record (rule R22: minors). L2-2 and L2-3 sit in files PLAN-226 edits (`tokens.test.ts`) and PLAN-243 (`PlanView.test.ts`); the operator's word decides whether either picks them up.
- D3's doc drift noted in `landings/PLAN-73.md` (`SKILL.md:50`, `theme-readability.adoc:213` "23 views") is still routed to PLAN-74's un-parking.
- The `showroom.spec.js:88` failure (`chat-panel`) is the lane's residue: a stale selector after #744; no owner yet.

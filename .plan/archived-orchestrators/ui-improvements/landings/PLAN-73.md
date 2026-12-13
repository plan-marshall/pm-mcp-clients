# Landing Analysis: PLAN-73 — the text guard fails on any violation, BrowserSettingsView is audited

epic: ui-improvements
workstream: WS-03
pr: #757 (merge commit `4450c870cab9a17cb98c887af2527c9f705d2240`, merged 2026-12-07T09:58:40Z, branch `fix/73-web-text-guard-failing`)

> Landing record for one shipped plan. Runbook lane (sender `rb-73-web-text-guard-failing`, message `rb-73-web-text-guard-failing-001.md`, created 2026-12-07T09:59:46Z, drained in the round "can you emit another plan beside the running 2?"). Verified against the PR through `gh pr view`, the review numbers through `runbook_lane review-gate`, and the merged code through `git show 4450c870:`. The lane's facts are leads: the progress file, `guard.log` and the transcript were not opened. The plan was staged for a month (spec of 2026-10-25, re-grounded five times) and ran on a trace; PLAN-73's D3 is the repair of the red theme-readability workflow (Open Defect of 2026-12-06).

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 remaining violations fixed | shipped with two spec clauses unmet | the baseline holds no entry (the file is deleted); `textGuard.js` now scans `aria-label` and `title`, flushes inline runs (`scanContainerInlineRuns`, `:249-280`), narrows `state-id` structurally (`isHostOrCoordinateToken`, `:125-141`); `data-model-text` marks on `PlanView`, `CompletionReportView`, `ChatTurn`, `ChatMarkdown`; readiness anchors on the seven bare-container journeys; three catalogue keys (`unit.git.stage-and-commit`, `unit.landing.open`, `unit.axis.landing`) in `common.{en,de}`; D1(b) (a rule for CC-F-05, or the record that the guard cannot see it) is NOT met, the header comment (`textGuard.js:29`) calls `ThemeChoice` / "CC-F-05" resolved, which is the theme-glyph point of D1(a), not CC-F-05 ("Broken and repeated strings"); D1(d) (the browser clause reworded) is not met: the diff touches no doc and `verification.adoc` CC-V-01 still reads "In report mode it lists ... In failing mode the baseline is empty" |
| D2 failing mode | shipped as specified, run evidence not shown by reading | `text-guard-baseline.json` deleted (185 lines), the baseline comparison and the bootstrap code removed, `Text Guard` fails on any violation; the lane reports the mutation probe (`mutation_probe_enum`, 2 failures, reverted) and `-Pe2e` green: both need a run |
| D3 BrowserSettingsView audited | shipped, the spec's literal wording overtaken | the audit visits `?tab=browser` (journey `:279, :295`; contrast matrix `:809-821`); `DECLARED_VIEWS` is now discovered from `views/*.svelte` (`:28`) instead of listed, and D2 deleted the baseline, so "listed in DECLARED_VIEWS" and "has an entry in text-guard-baseline.json" are overtaken by the same change (the spec contradicts itself between D2 and D3; the reconciliation is sound: the view must show zero violations). "Both locales": met for the text-guard journey, NOT for the contrast matrix (no locale loop, `:809`) nor the axe journey (`de` only) |
| Constraint set | met by reading | no `innerHTML`, `outerHTML`, `insertAdjacentHTML`, `{@html}`, `waitForTimeout` or `setTimeout` in the added lines; no `eslint-disable`, `test.skip`, `fixme`; no `TEXT_GUARD_BOOTSTRAP` use; no dependency |

## Three-Layer Analysis

- **Dispatch:** one read-only leaf (`execution-context-level-3`, by reading only) for the merged guard code and the marks on 8 Svelte files; the orchestrator re-read the load-bearing points at `4450c870`: `textGuard.js:29, :125-141, :206, :249-280`, `theme-readability.spec.js:28, :279, :295, :809-821, :1010-1012, :1166-1178`, `ProcessDesigner.svelte:97-99, :2246`, `.claude/skills/theme-readability/SKILL.md:8, :50`, `doc/design/web-app/theme-readability.adoc:213`, `doc/claude_review/cross-cutting/verification.adoc` CC-V-01.
- **Verdict:** layer 1 sound with two unmet spec clauses; layer 2 confirmed with doc drift; layer 3 no blocker or major, the failing mode is slightly weaker than stated. The code is safe on `main`.

### Layer 1 — Specified

| Finding | Claim | Verdict | Polarity | Evidence |
|---------|-------|---------|----------|----------|
| L1-1 (minor) | D3 asks for a baseline entry and a `DECLARED_VIEWS` listing, D2 deletes the baseline: the spec contradicts itself; the lane reconciled it by having no baseline | checked | confirms | `theme-readability.spec.js:28` |
| L1-2 (minor) | D1(b): CC-F-05 has neither a rule nor a "cannot see it" record; the header note mislabels it | checked | refutes | `textGuard.js:29`; CC-F-05 is "Broken and repeated strings" in `findings.adoc` |
| L1-3 (minor) | D1(a) premise "the guard does not scan chips" was half true: chips were scanned for placeholder, iso-time, emoji, foreign-word; only raw-enum and state-id skip chips; `aria-label` and `title` were the real gap | checked | confirms | `textGuard.js:1-30` |
| L1-4 (minor) | D1(d): the browser clause of CC-V-01 is not reworded; no doc is in the diff | checked | refutes | `verification.adoc` CC-V-01 |

No layer-1 verdict is persisted: the findings name no corpus claim of a staged spec (PLAN-73's own claims are shipped).

### Layer 2 — Implemented

- Fifteen files, every one traced to a deliverable except the `ProcessDesigner` container threshold and the skill file's stale content.
- **L2-1 (minor):** `ProcessDesigner.svelte:2246` moves the two-pane container query from `calc(40rem + 1px)` to `45rem` ("text pane at least ~25rem"). No deliverable names a layout change; the operator decided the raise on 2026-12-05 (the "Raise the threshold" answer of the designer band, Decisions), so it is spec-adjacent, not unexplained; `ProcessDesigner.test.ts` repeats the literal and does not check behaviour.
- **L2-2 (minor):** `.claude/skills/theme-readability/SKILL.md:50` still cites `theme-readability.spec.js:589` and `:642` (the allowlist guard now sits at `:517` and `:570`) and `:8` says "24 declared views" though the list is discovered; `doc/design/web-app/theme-readability.adoc:213` says "all 23 `DECLARED_VIEWS`" with a manual list that omits BrowserSettingsView.
- **L2-3 (minor):** the `state-id` unit tests (`text-guard.spec.js:115`) can fail, except the leading-`/path` branch of `isHostOrCoordinateToken` (the only slash fixture is `https://github.com/...`, already exempt by `://`) and the `@` branch (shadowed by `:org` in `git@git.internal:org/repo`): deleting either keeps the suite green.
- **L2-4 (minor):** the contrast matrix test of BrowserSettingsView has no locale dimension; the "both locales" of D3 holds for the text guard only.
- Dynamic discovery is NOT vacuous: `every declared view is reached by exactly one journey` (`:1010-1012`) and `every discovered view was audited` (`:1166-1178`) still fail for a view added without coverage; what is gone is the manual-list-equals-directory check, true now by construction. The audited-views cache `.audited-views.json` can satisfy the second guard from an earlier run (an older behaviour).
- Not shown by reading: the pre-fix red run, the mutation probe, `-Pe2e` and `test:theme` results, the browser checks, CI, Sonar.

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 | `textGuard.js:251` | `<p>waiting<span>_for_you</span></p>`: a token split between the container's own text and exactly one inline element | `inlineParts >= 2` never flushes, `waiting_for_you` is missed; the header claims split tokens are caught | minor |
| L3-2 | `textGuard.js:125-141` | a raw id followed by `/` or `:[a-z0-9_-]`, e.g. `plan.running/plan.done`, `plan.running:3`, or a leading `@` | the first id is exempted as a host or coordinate; a join artefact also forms `file.txt` from adjacent spans | minor |
| L3-3 | `BlockPalette.svelte:101, :156`, `ProcessDesigner` `unit-remove-*`, `frontmatter-icon` | `data-dsl-token` on a Button | the button's own visible catalogue label is exempt from raw-enum and state-id, so a missing-key fallback (`designer.blocks.insert`) passes the failing guard | minor |
| L3-4 | `CompletionReportView.svelte:478, :486, :511` | `data-model-text` on whole translated sentences (`own_call_limit`, `own_call_ends`, `change_map_cause`) | the catalogue frame around the model fields is skipped as well, a raw key or foreign word in it passes; the file's comments acknowledge it | minor |
| L3-5 | `ProcessDesigner.svelte:97-99` | a unit id with capitals whose lowercase form is in the catalogue | `hasUnitIn` lowercases, `displayUnit` does not: the label branch is taken and the unknown word shows beside the id | minor (unit ids are lowercase by convention) |

Regex backtracking and empty input are safe (anchored `\b`, no nested quantifiers, `buf.trim()` gate); the scan skips `svg` and does not read `alt` or `aria-description` (info). **Not shown by reading:** whether a key-parity test passes for the three new keys (matching `de`/`en` values, no duplicate).

### Conformance to the Project's Own Rules

| Rule | Verdict | Evidence |
|------|---------|----------|
| no HTML sink with model text; text-treating sinks only | conforms | no sink in the added lines; `{expression}` in the four components |
| no arbitrary timer wait in a test | conforms | only `toBeVisible`, `not.toHaveValue`, `toPass`, `waitForFunction` |
| ES modules, flat ESLint config, scripts stay | conforms | no `.eslintrc*` or `package.json` change; lint and format not shown by reading |
| JUnit 5 only, no generic exception | conforms | no Java source changed |
| `svelte-core-bestpractices` | conforms | runes mode and snippets kept; the `$messagesStore` read is the store `$t` already uses |
| display design: the id never stands alone as the label | conforms with an exception | the id-only `<code>` branch for a unit without a catalogue key (L3-5) |
| JSDoc on helpers | deviates (cosmetic) | `isHostOrCoordinateToken` and `scanContainerInlineRuns` carry none |
| ZERO Sonar, CI green, `Generators` | not shown by reading | run results; the `Generators` rule is Java-side |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-2 CC-F-05 has no rule and no record | minor | `textGuard.js:29` |
| L1-4 CC-V-01 browser clause unchanged | minor | `verification.adoc` CC-V-01 |
| L2-1 the 45rem threshold only repeats a literal in its test | minor | `ProcessDesigner.svelte:2246` |
| L2-2 stale references: SKILL.md `:589/:642`, "24 declared views", `theme-readability.adoc:213` "23" | minor | `SKILL.md:8, :50`, `theme-readability.adoc:213` |
| L2-3 the `/path` and `@` branches of `isHostOrCoordinateToken` have no isolating test | minor | `text-guard.spec.js:115` |
| L2-4 contrast matrix and axe run in one locale | minor | `theme-readability.spec.js:809` |
| L3-1 one-element split tokens missed | minor | `textGuard.js:251` |
| L3-2 `state-id` false negatives for `/` and `:` suffixes | minor | `textGuard.js:125-141` |
| L3-3 `data-dsl-token` exempts the button's own label | minor | `BlockPalette.svelte:101, :156` |
| L3-4 `data-model-text` on whole translated sentences | minor | `CompletionReportView.svelte:478, :486, :511` |
| L3-5 `hasUnitIn` lowercases, `displayUnit` does not | minor | `ProcessDesigner.svelte:97-99` |

## Metrics and Anomalies

- Tokens: `unknown`: the landing message is INCOMPLETE under `inbox landing-check` (`complete: false`, `missing_keys` `schema`, `plan_id`, `pr`, `merge_state`, `cleanup_owed`, `deliverables_total`, `deliverables_done`, `total_tokens`, `harness`, `model`, `effort`, `plugin_version`, and five more): the message carries a prose summary and three Sonar facts but no `landing-facts` block, the known harness gap (decision 8, 2026-11-23): one pointer line, recorded as an Open Defect under the existing entry.
- Duration: staged 2026-10-25, merged 2026-12-07T09:58Z (the lane's own work ran on 2026-12-07, six commits, `d694ba5f` to `8806d233`).
- Anomalies: Sourcery skipped (monthly line quota, optional); the lane ran on the ports 20730/20731 as the spec states.

## Routing and Merge Behavior

- Review: CodeRabbit (required) with seven threads, resolved in `cec0348d` and `8806d233` per the lane; `runbook_lane review-gate --pr-number 757` at analysis time: `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `merge_allowed: true`, `reason: all_handled`: consistent with the landing; `review_body_findings_handled` (0) not re-verified (progress file not opened).
- CI/merge: merge queue, merge-group run `47793906765`, merge commit `4450c870`, 15 files, +472 −445 (re-counted through `gh pr view`).
- Sonar: the lane reports `sonar_open_new_issues=0`, gate `ok`; the orchestrator's re-read was not made in this round, so the `0` is neither verified nor contradicted.

## Reconciliation Actions

- [x] row `status` → `shipped`
- [x] row `pr` stamped 757
- [x] row `landing` stamped `landings/PLAN-73.md`
- [x] row `plan_marshall_plan_id` stamped `rb-73-web-text-guard-failing`
- [x] epic.md narrative reconciled (the red theme-readability workflow, the PLAN-73 decisions)
- [x] resume anchor updated
- [x] `queue-view.md` regenerated

## Follow-Ups

- No deliverable: no blocker, major, false claim or test that cannot fail by R22 (L2-3 is a test branch the suite does not isolate, the behaviour it guards is covered by a sibling branch: a minor).
- The stale references of L2-2 belong to **PLAN-74** (`web-design-docs-closure`, parked, depends on PLAN-72 and PLAN-73): its spec should read `SKILL.md`, `theme-readability.adoc:213` and CC-V-01 when it is un-parked; nothing is edited now.
- L3-1 to L3-4 are guard-strength residue in the files PLAN-72 and PLAN-226 do not touch; a future guard-residue plan (as PLAN-242 for the test guards) may take them on the operator's word; nothing is staged.
- The workflow `theme-readability.yml` on the merge commit: its run is `not shown by reading`; the Open Defect "RED on `main` since #729" is closed only on a green run (read below).

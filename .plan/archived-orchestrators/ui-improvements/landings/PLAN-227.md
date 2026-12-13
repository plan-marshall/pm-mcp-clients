# Landing Analysis: PLAN-227 — The Web Vocabulary Lint's Three Gaps

epic: ui-improvements
workstream: WS-01
pr: #682 (merge commit `c4fcaa97`, parent `a2651439`)

> Landing record for PLAN-227 `web-vocabulary-lint-gaps`, a runbook-lane plan (sender `rb-227-web-vocabulary-lint-gaps`, message `…-001.md`, created 2026-12-03T00:40:19Z). Written after the message was checked against git, `gh` and the merged tree (the message is a lead, never a fact). Two files (`pm-web-app/scripts/vocabulary-lint.mjs` +237/−13, `pm-web-app/src/lib/vocabularyLint.test.ts` +128). A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the contested point (L3-1, `staticTextOfValue`) and it holds.
> **The headline: the lane's own grade is right: `deliverables_done=4` of 4. The three gaps are closed and every new test fails when its fix is reverted (the red-then-green commit pairs are in the PR history). The baseline is untouched (54 findings in 13 files, 0 added, 0 removed), so D4's "fails with any recorded addition taken out" clause is vacuous, as the lane says itself. One real false negative beyond the Done-when: a `style` attribute that mixes static and dynamic parts is not scanned at all (L3-1).**

## Deliverable Fidelity vs Spec

| Deliverable | Verdict | Evidence |
|-------------|---------|----------|
| D1 — `<svelte:element>` | met | `SvelteElement` branch `vocabulary-lint.mjs:374-382`, `literalTagNames` `:116`; the test asserts rules `[button, a, a, textarea]` at lines `[1,2,3,4]` and none under `src/lib/components/`; a revert gives `[]`. Commits `dffbab87` (test) then `db32eb2f` (fix) |
| D2 — outline forms (`0px`, `0 none`, `outline-style:none`, `outline-width:0`) in `<style>` and `.css` | met | `isOutlineNone` and `ZERO_LENGTH` (`:81`, `:92-107`); lines `[3,4,5,6,7]` in the style block and `[2,3,4,5]` in the `.css` source; `2px solid transparent` and `0.5px solid` are none. `d476aff9` then `3c90ff69`, extended in `d35dc7de` |
| D3 — inline `style` attribute and `style:` directive | met for the Done-when; a gap beyond it (L3-1) | `hasInlineOutlineRemoval` (`:255`), `walkTemplate` (`:384-391`); five findings and three negatives; two review-fix tests were each red first (`452466b2` then `b19961df`, `d850089a` then `b79df06b`) |
| D4 — baseline ratchet | met, the addition clause vacuous | `vocabulary-baseline.json` not in the diff; the ratchet `it()` (`vocabularyLint.test.ts:676-686`) and the two `--write-baseline refuses` tests (`:448`, `:485`) are unchanged; CI green means no count grew |

## Three-Layer Analysis

### Layer 1 — Specified
As in the table. The lane's 4/4 is correct. The spec's baseline figure (61 in 14 files) is stale at HEAD: 54 in 13, moved by other plans (205, 208, 223, UA-002), not by this merge.

### Layer 2 — Implemented
- Files match the Expected Surface (the baseline entry was a HYPOTHESIS and stayed untouched). +5 `it(`, none removed or changed. Fixtures are inline strings (no `.adoc` read, ADR 002).
- Wiring: `package.json` `lint` is `eslint . && node scripts/vocabulary-lint.mjs` (warning mode, exit 0 unless `--error`), so the gate is the vitest ratchet in `test:ci`, which Maven runs; the new detections enter it through `scanProject`. No `RULES` key added, so baseline keys are unchanged.
- No rule weakened: no regex widened to hide hits, no allowlist grown; `isOutlineNone` is strictly broader. The scope exclusion `src/lib/components/` is unchanged.

### Layer 3 — Correct
- L3-1 (borderline MAJOR, a false negative; re-read): `staticTextOfValue` (`vocabulary-lint.mjs:163-181`) returns `null` for the whole attribute when any part is a non-static `ExpressionTag`. So `<div style="outline: none; width: {w}px">` and `style="outline:0; color: {c}"` are not findings, although the spec's text is "a `style` attribute whose static text holds an outline removal" and excludes only `style={expr}`. The common Svelte idiom of static declarations beside one dynamic value hides an outline removal. No test covers a mixed attribute. Blast radius today: none (the ratchet is green and the spec's own grep found no inline outline). Fix: scan the static declarations, treat a declaration that holds an expression as unknown.
- L3-2 (minor): removal needs every part to be `none` or a zero length, so `outline: 0 solid red`, `outline: 2px none`, `outline: red none` and `outline: calc(0px)` still remove the outline but are not flagged. The spec's grammar says "every part", so conformant; a semantic hole.
- L3-3 (minor): `hasInlineOutlineRemoval` returns one boolean per element (one finding however many removals); the CSS side counts per declaration. A second removal on an already-baselined element would not grow the count.
- L3-4 (minor): `literalTagNames` handles `Literal`, expression-free `TemplateLiteral` and `ConditionalExpression` only; it misses `this={x ?? 'button'}`, `cond && 'a'`, `'a' as const`, and does not trim (`this=" a "`). The spec lists the three forms: conformant.
- Test gaps (nits): the alternate arm of a conditional is untested (a mutant that drops it survives); `none 0` and `!important` on `outline-style`, `outline-width` and inline attributes are untested; the "inside `src/lib/components/` is none" assertions are guards, not proof of the fix.
- Nits: the directive check `attribute.name.startsWith('outline')` is case-sensitive while `isOutlineNone` lowercases; `{-0}` is dynamic; `<Component style="outline:none">` is also a finding (the header says "element or component", the spec says "element": a reasonable undeclared widening).
- Performance: one extra pass per node; no false positive found for unrelated PRs. Residual no form reaches: JS `el.style.outline = …` and `style.setProperty` (outside the spec).

### Conformance to the Project's Own Rules
- Skills claimed by artefact only (harness `opencode`, guard none): `modern-web-guidance` searched (`focus outline visible`, "no guide shaped the code, none claimed applied"), `svelte-core-bestpractices` named; whether each was loaded is not verifiable.
- Shell habits self-reported: 2 `ls`, 3 shell `grep` on build logs, 1 `tail`, 1 `cp`, 2 pipelines (rule breaks; no verdict affected).
- The mailbox read was refused (`invalid_target_plan`, digit-leading id): the lane reports it (the standing defect, now five lanes). One of the three scheduled reads was skipped and reported.
- The merge commit carries the `plan-marshall` co-author trailer; no generator footer.

## Declaration Currency

- PLAN-72 (parked): its Amendment 2026-11-29 and Re-Grounding 2026-11-30 on the vocabulary lint are stale: the three gaps are closed here; "the baseline count changes once" is refuted (it did not change); the lines `vocabulary-lint.mjs:165-178`, `:77-82`, `RULES :28-36` moved (`RULES` is `:35-43`); "61 findings in 14 files" is now 54 in 13; "Moved Out → To PLAN-227" is done. Re-ground before it unparks.
- PLAN-226 (staged): its "adjacent to PLAN-227" note holds; its `vocabularyLint.test.ts` precedent cites moved by about +128 lines (the growth tests are at `:448` and `:485`); overlap with PLAN-227 stays 0.
- PLAN-41 (parked, verify) and PLAN-208 (landed) mention the lint; nothing carried.
- The `--error` flip watch (epic.md) reads 54 findings in 13 files.

## Metrics and Anomalies

- `complete: false` on `total_tokens` and `plugin_version` (`unknown`; harness `opencode`).
- `sonar_open_new_issues=0` (the lane's claim; SonarCloud check SUCCESS at the head). CodeRabbit reviewed `d35dc7de` and `1e5a2607` (four threads, all resolved); the CodeRabbit check shows NEUTRAL on the head, the lane says SUCCESS (a rollup mapping; not gating). Sourcery was dismissed, not "approved".
- The lane's "Outside the plan's surface" note (a formatter rewrite of `OverviewChangesKeysTest.java`) is stale: the merge changed two files only.
- The lane's flaky `/dev/components` 20 s timeout under full-reactor load: not verified (a recurring fact).
- The Theme Readability Audit workflow is red on `main` at this merge and before it (PLAN-229's Open Defect): not caused here.

## Routing and Merge Behavior

Merged through the queue as #682 at `c4fcaa97` after 13 commits; the test-before-fix order holds for all five red/green pairs.

## Reconciliation Actions

- [x] queue `PLAN-227` → shipped, row stamped (`pr` 682, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 and the minors
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged):
1. A small plan for L3-1 (scan the static declarations of a mixed `style` attribute, with its test), optionally L3-2 and L3-3, and the cheap test additions (conditional alternate arm, `none 0`, inline `!important`); or fold into PLAN-72 when it unparks.
2. PLAN-72 re-grounds before it unparks (above).

# Landing Analysis: PLAN-211 — Motion and Breakpoints

epic: ui-improvements
workstream: WS-02
pr: #708 (merge commit `e94c4e11`)

> Landing record for PLAN-211 `web-motion-and-breakpoints`, a runbook-lane plan (sender `rb-211-web-motion-and-breakpoints`, message `…-001.md`, created 2026-12-03T23:14:23Z, `deliverables_done=6` of 6). Written after the message was checked against git, the PR commit list and the merged tree (the message is a lead, never a fact). 37 files for 6 deliverables (the cap holds). A level-3 read-only leaf read the diff in three layers; the orchestrator re-read the contested point (the StartView spinner, L3-1) in the merged tree and it holds.
> **The headline: behaviour 6 of 6 is in the code, and the test-first order is real for D1 to D4 and D6 (each red commit precedes its fix in the PR history: `1d699104`→`9a11c8ab`, `b7c6afa3`→`dd9b4491`/`527ffe6d`, `8f842a25`→`da86ee9b`, `82277f6a`→`24fad74b`, `664cc35f`→`976e10ac`). The lane's "met" for D5, the browser check, overstates it: several named observations have no artifact. One sister-site defect (the StartView spinner shows its text twice under reduced motion) and a weak guard floor remain.**

## Deliverable Fidelity vs Spec

| Deliverable | Behaviour | Evidence order | Evidence |
|-------------|-----------|----------------|----------|
| D1 — Spinner | met | test-first | `Spinner.svelte` uses `$props()` with a required `label`, no `Loading…` literal; `[data-size='1.5rem']` defined; the animation only in `no-preference`; the `reduce` block makes the label static, unclipped and visible; `PairingView` and `WorkingScreen` pass catalogue keys; `web.onboard.working` added in en/de and the texts table. The Done-when "other nine sites checked for room" has no PR-listed result and no browser evidence |
| D2 — transitions | met | test-first | `Toggle` on `--duration-fast`/`--ease-standard`; `transition: all` gone from Button, CheckGroup, RadioGroup; a grep of the merged tree finds none outside the guard test |
| D3 — 767px | met | test-first | 10 `@media` sites moved, plus `AutoResultScreen` (the 11th, from the cleanup note); `FindingsReviewModal` is `@container (max-width: 30rem)` on `.review-modal__host`; no `max-width: 768px` and no `min-width: 767px` in the tree; `DataTable` and `BottomBar` use `min-width: 768px`, the correct complement; the two pinned tests updated |
| D4 — theme | met | test-first | `app.html` accepts only `light` and `dark` and sets `style.colorScheme`; `theme.ts applyTheme` sets it too; `theme.test.ts` executes the script, the "no list" assertion is inverted as the spec asked; `csp.test.ts` untouched |
| D5 — browser check | behaviour n/a; evidence PARTLY | mutation-after only partly shown (2 before-shots: onboarding-768 and the spinner) | 13 screenshots under `.plan/temp/playwright-mcp/`; no artifact for the cold load (`pm_theme=dark` at `domcontentloaded` plus `colorScheme`), the Toggle/Button `transitionDuration 0s`, the Intent, Changes, token-detail and frame-init spinners under reduce, and Overview, Settings, System, pairing and choice-screen at 768 against 767; the de/en and light/dark matrix is thin |
| D6 — focus and forced colours | met | test-first, including the `@container` red commit | `WorkflowIcon` `forced-color-adjust: none` in `forced-colors`; `ActMenu` dimming moved to `.act-menu__label` and `:global(.count-badge)`; `REMOVED_OUTLINE` catches `!important`; `collectStyleRules` recurses into `@container` |

## Three-Layer Analysis

### Layer 1 — Specified
Behaviour 6 of 6; evidence order complete for five, D5 partly. The lane's 6/6 stays as its own record.

### Layer 2 — Implemented
- 37 files; the extras are all justified by the spec's amendments (`AutoResultScreen`, `OnboardingView.scenarios.test.ts`, `ActMenu`, `WorkflowIcon`, `tokens.test.ts`, `fieldContract.ts`, `theme.ts`, `OverviewView` flex-wrap from CodeRabbit, `PairingView` reduce hide).
- Nothing weakened: no test deleted; only the 768→767 pins and the mandated inverted assertion changed; `REMOVED_OUTLINE` widened; no baseline or allowlist grew.
- Web rules: no `innerHTML`, `outerHTML`, `{@html}`, `waitForTimeout` or time-passing `setTimeout`; `style.colorScheme` is a CSSOM write.
- The new 768 guard works (it covers `@media` in style blocks and `matchMedia(` in src; no site remains). Limits: it reads only the first `<style>` block per file and does not catch range syntax (`width <= 768px`), `48rem` or template-built queries.
- The squash ends `Co-authored-by: plan-marshall <noreply@cuioss.de>` (plus the author); no generator footer. The final head `f8ef936b` did not re-run `-Ppre-commit` or `-Pe2e` locally (disclosed; one ternary changed; 20 CI checks and Sonar passed).

### Layer 3 — Correct
- L3-1 (minor, arguably major for DQ-08; re-read): `StartView.svelte` renders `<Spinner label={$t('start.gate.checking')} />` beside `<p class="start-view__status">{$t('start.gate.checking')}</p>` (`:1039-1041` at `origin/main`): under `prefers-reduced-motion: reduce` the Spinner shows its label, so the identical text shows twice. The same defect CodeRabbit flagged at `PairingView` was fixed only there; the spec listed StartView among the nine sites to check; no browser evidence covers it.
- L3-2 (minor): the guard floors are `>=80` style entries and `>=80` source files (`>=40` components in `tokens.test.ts`) against about 184 `.svelte`/`.css` and 249 source files in the tree; the spec says "floor of today's file count": a scan that silently read half would pass.
- L3-3 (minor): sites passing a noun label (`intent.tab.title` "Intent" at the Epic and Plan panels and at `PlanView`, `intent.outline.title`) now show that bare noun under reduce; nothing checks it reads as a wait (a copy and room question D5 should have covered).
- L3-4 (nit): the `ActMenu` contrast test blends with an opacity that is always 1 after the fix; the first assertion carries the guard. L3-5 (nit): Button's danger hover (`filter: brightness`) and the disabled opacity in CheckGroup and RadioGroup now snap instead of easing (intended by dropping `all`, undocumented). L3-6 (nit): the `FindingsReviewModal` wrapper markup is not re-indented; the 30rem threshold against the 560px dialog stacks on a phone and stays two-column at 768. L3-7 (nit): the PR body does not list each site's choice or the nine-site room check, as the spec asked.
- Checked and fine: the CSP claim holds (`StaticWebApp.extractScriptHash` in the sibling repo hashes each inline script of the served `index.html` at startup; no hash is pinned in this repo, so editing the inline script needs no renewal and the `colorScheme` write is not blocked); the Spinner ring is static under `reduce`; Toggle follows the motion tokens (0ms under reduce, `tokens.css:290-293`); the e2e `setTheme` helper writes `pm_theme` first and navigates after.

### Conformance to the Project's Own Rules
- No rule break found in the diff; process self-reported.

## Declaration Currency

- PLAN-85 says the `app.html` inline script storage is "not changed by this plan; a test that finds it changed fails": #708 changed the script; reword. PLAN-226: the dependency on PLAN-211 and `Toggle.svelte:92-94` is satisfied; its "duplicated guard" note names `motion-and-breakpoints.test.ts`; `SegmentedControl` is still its own. PLAN-72: the gate "after PLAN-211, 12 shared files" is met. PLAN-221: the hypothesis "PLAN-211 has not landed" is false; the intent-panel spinners carry labels (`EpicIntentPanel`, `PlanIntentPanel`, `PlanView`) and the wait states moving into the tab must carry them. PLAN-235: the overlap on `OnboardingView.scenarios.test.ts` and `AutoResultScreen:180` is done, the "land after PLAN-211" ordering is moot. PLAN-236: "`ChatPanel`'s own site is PLAN-211's" is done and the guard bans 768. PLAN-210 (landed): its line "the guard expects the designer's 900 and 639 gone or excludes them" is wrong, the guard ignores 900 and 639.

## Metrics and Anomalies

- `sonar_open_new_issues=0`; 20 CI checks green; `total_tokens` unknown.

## Routing and Merge Behavior

Merged through the queue as #708 at `e94c4e11`.

## Reconciliation Actions

- [x] queue `PLAN-211` → shipped, row stamped (`pr` 708, `landing`, `plan_marshall_plan_id`)
- [x] Open Defects in `epic.md`: L3-1 to L3-7 and the D5 evidence gap
- [x] inbox message archived, then `archive-plan`

## Follow-Ups

Operator's word needed (nothing staged): the StartView spinner (apply the PairingView reduce rule or drop the sibling `<p>`, with a test; fits PLAN-236's web deliverables); raise the guard floors to today's counts and optionally extend the guard to range syntax, rem and every `<style>` block; capture the missing D5 observations; record the ten site choices and the nine-site room check.

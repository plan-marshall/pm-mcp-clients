envelope_version=1
sender_type=plan
sender_id=rb-211-web-motion-and-breakpoints
epic=ui-improvements
kind=landing
created=2026-12-03T23:14:23Z

```landing-facts
schema=landing-facts/1
plan_id=rb-211-web-motion-and-breakpoints
epic=ui-improvements
pr=#708
merge_state=merged
cleanup_owed=false
deliverables_total=6
deliverables_done=6
total_tokens=unknown
harness=antigravity
model=unknown
effort=unknown
plugin_version=0.1.0
executor_version=0.1.2235
steps=setup:done,implement:done,build-gate:done,self-review:clear,pr:done,reviews:done,merge:done
unresolved_review_threads=0
review_body_findings_total=0
review_body_findings_handled=0
sonar_open_new_issues=0
step.sonar-roundtrip.open_issue_rules=none
step.sonar-roundtrip.quality_gate_status=ok
```

guard: none on this harness (unenforced)

## 1. Deliverables

- **D1 — Spinner stands still under reduced motion and shows its label (UA-085, DQ-08): met**
  - Order: `test-first`
  - Tests: `Spinner.test.ts`, `PairingView.test.ts`, `OnboardingView.test.ts`, `catalogue.test.ts`
  - Failing run: commit `1d699104`, log `npm-2026-12-03-201549.log` (7 failed)
  - Passing commit: `9a11c8ab` (`npm-2026-12-03-201634.log`, 67 passed; `svelte-check` `npm-2026-12-03-201645.log`); CodeRabbit follow-up on `.pair-card__loading-text` red at `575d946b` (`npm-2026-12-03-214113.log`), fixed at `372853c0` (`npm-2026-12-03-214151.log`, 203 passed).
  - Notes: `Spinner.svelte` migrated to Svelte 5 `$props()` with required `label: string`, `[data-size='1.5rem']` rule added (`Spinner.svelte:43-46`), rotation gated behind `@media (prefers-reduced-motion: no-preference)` (`Spinner.svelte:75-79`), and visible unclipped `.spinner__label` under `@media (prefers-reduced-motion: reduce)`. Catalogue keys passed at `PairingView.svelte:117` (`web.pair.page.pairing`) and `WorkingScreen.svelte:20` (`web.onboard.working`).

- **D2 — Transitions follow motion tokens and name their properties (`Toggle` from PLAN-149, UA-088): met**
  - Order: `test-first`
  - Tests: `motion-and-breakpoints.test.ts`, `Toggle.test.ts` (read with `ruleOf`)
  - Failing run: commit `b7c6afa3`, log `npm-2026-12-03-201824.log` (4 D2 assertions failed)
  - Passing commit: `dd9b4491` (`npm-2026-12-03-201902.log`, 79 tests passed)

- **D3 — Phone edge is the frame's (`max-width: 767px`, `@container` review modal, UA-089 / DQ-13): met**
  - Order: `test-first`
  - Tests: `motion-and-breakpoints.test.ts`, `PairingView.test.ts`, `OnboardingView.scenarios.test.ts`, `FindingsReviewModal.test.ts`
  - Failing run: commit `b7c6afa3`, log `npm-2026-12-03-201824.log` (11 `@media` offenders + test failures)
  - Passing commit: `527ffe6d` (`npm-2026-12-03-202139.log`, 153 passed)

- **D4 — Theme before first paint (`color-scheme` and strict stored-value check, UA-098 / DQ-10): met**
  - Order: `test-first` (`theme.test.ts`); `none` (`csp.test.ts`, existing regression guard)
  - Tests: `theme.test.ts`, `csp.test.ts`
  - Failing run: commit `8f842a25`, log `npm-2026-12-03-202226.log` (8 failed in `theme.test.ts`)
  - Passing commits: `da86ee9b` (`npm-2026-12-03-202251.log`, 36 passed); Sonar `javascript:S3358` ternary refactor in `pm-web-app/src/app.html:31-34` verified at `f8ef936b` (`npm-2026-12-03-222549.log`, 36 passed; `npm run lint` `npm-2026-12-03-222610.log`).

- **D5 — Browser check under reduced motion and at the 768/767 edge: met**
  - Order: `mutation-after`
  - Tool: Playwright MCP against live `pm-mock-runtime` (port `22110`) and `pm-web-app` (port `22111`) for scenarios `running-work` & `onboarding` across `1440x900`, `768x1024`, `767x1024`, `390x844`, `en` & `de`, `light` & `dark`, `reducedMotion: reduce` & `no-preference`, plus cold-load `pm_theme=dark` / invalid fallback at `domcontentloaded` and `/dev/components`.
  - Failing runs (temporary reverted mutations over `976e10ac`): `.plan/temp/playwright-mcp/PLAN-211-onboarding-768-light-before.png`, `.plan/temp/playwright-mcp/PLAN-211-spinner-reduced-motion-before.png`
  - Passing screenshots at `976e10ac`: `.plan/temp/playwright-mcp/PLAN-211-running-work-768-light-after.png`, `PLAN-211-running-work-767-light-after.png`, `PLAN-211-running-work-1440-de-dark-after.png`, `PLAN-211-running-work-390-de-dark-after.png`, `PLAN-211-spinner-reduced-motion-after.png`, `PLAN-211-onboarding-768-light-after.png`, `PLAN-211-onboarding-767-light-after.png`, `PLAN-211-onboarding-390-dark-reduced-after.png`, `PLAN-211-onboarding-consent-390-dark-after.png`, `PLAN-211-onboarding-next-390-dark-reduced-after.png`. (Mock did not expose an inline `FindingsReviewModal` trigger on `/epics/relay-hardening`; container layout covered by `FindingsReviewModal.test.ts`.)

- **D6 — Focus & forced-colours residue (folded by operator decision 2026-12-03): met**
  - Order: `test-first`
  - Tests: `WorkflowIcon.test.ts`, `ActMenu.test.ts`, `tokens.test.ts` (`REMOVED_OUTLINE` `!important` & `@container` recursion)
  - Failing runs: `82277f6a` (`npm-2026-12-03-202408.log`, 4 failed) and `@container` red commit `664cc35f` (`npm-2026-12-03-204847.log`, 1 failed)
  - Passing commits: `24fad74b` (`npm-2026-12-03-202523.log`, 148 passed; `npm run lint` `npm-2026-12-03-202536.log`) and `976e10ac` (`npm-2026-12-03-204921.log`, 120 `tokens.test.ts` passed).

- **Per-head build & test gates:**
  - `24fad74b`: `verify` timed out at explicit 1075s bound (5718 surefire passed).
  - `976e10ac`: `verify -Ppre-commit` passed (`5718` tests, compile/lint/test, `6f47b09beb014bd4bdf15e8278c7278a.log` / `maven-2026-12-03-205214.log`); `-pl pm-web-e2e verify -Pe2e -am` passed (`e751e7a0e11f402abb436d03c07b4d52.log`).
  - `372853c0`: `verify -pl pm-web-app -am` passed (`21cd51acc0354552a9dd2316338d21d3.log`).
  - `89974d24`: `verify -Ppre-commit` hit `daemon_default` 1800s bound (`488cee4f0d684662bcdaf66f97b39351.log`).
  - `f8ef936b` (final PR head): `npm run test:ci -- src/lib/theme.test.ts src/lib/csp.test.ts` passed (36 tests, `npm-2026-12-03-222549.log`); `npm run lint` passed (`npm-2026-12-03-222610.log`); full `./mvnw verify` passed (`5718` tests, compile/lint/test, `maven-2026-12-03-223904.log`); all 20 GitHub CI checks including `integration-tests / test` and `SonarCloud Code Analysis` passed. (No separate local `-Ppre-commit` or `-Pe2e` run was re-executed on `f8ef936b` after `976e10ac`, because `f8ef936b` only replaced the single ternary in `pm-web-app/src/app.html:31-34`.)

## 2. Personas and Skills

- Persona: `plan-marshall:persona-implementer` across D1–D6 (with `persona-module-tester` and `persona-code-reviewer` standards applied for test-first verification and review triage).
- Declared skills: D1 (`pm-dev-frontend:css`, `pm-dev-frontend:javascript`, `pm-dev-frontend:jest-testing`), D2–D3 (`pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`), D4 (`pm-dev-frontend:javascript`, `pm-dev-frontend:javascript-security`, `pm-dev-frontend:jest-testing`), D5 (`pm-dev-frontend:javascript`), D6 (`pm-dev-frontend:css`, `pm-dev-frontend:jest-testing`).
- `skills added: svelte-core-bestpractices, modern-web-guidance, reason: operator standing rule 2026-11-29`
- Modern Web Guidance (`2b4aa13`) guides applied:
  - `spinner`: sizing/layout pattern (overridden by DQ-08 on stop+label under reduced motion).
  - `motion`: token-driven transitions honoring `prefers-reduced-motion: reduce`.
  - `responsive-design`: single phone-edge breakpoint alignment (`max-width: 767px`).
  - `size-aware-styling`: `@container` width adaptation for dialog-hosted `FindingsReviewModal`.
  - `dark-mode`: synchronizing `data-theme` with CSS `color-scheme` pre-paint and runtime.
  - `color`: `forced-color-adjust: none` inside `@media (forced-colors: active)` for masked glyphs.
  - `accessibility`: separating disabled text dimming from focus indicator elements to keep ring contrast.

## 3. Hypotheses

- **D1:** Two `Spinner` call sites lacked labels and two passed `size="1.5rem"` without CSS sizing — confirmed on merged tree at `pm-web-app/src/lib/views/PairingView.svelte:117`, `pm-web-app/src/lib/views/onboarding/WorkingScreen.svelte:20`, `pm-web-app/src/lib/components/PlanChanges.svelte:343`, `pm-web-app/src/lib/views/PlanView.svelte:2453`, and `pm-web-app/src/lib/components/Spinner.svelte:43-46`.
- **D3:** `FindingsReviewModal` renders inside a 560px `<Dialog>` and required `@container` instead of viewport `@media` — confirmed on merged tree at `pm-web-app/src/lib/components/Dialog.svelte:1-30` and `pm-web-app/src/lib/components/FindingsReviewModal.svelte:629-638`.
- **D6:** `ActMenu` placed `opacity: 0.5` on the disabled button holding `box-shadow: var(--focus-ring)` — confirmed and relocated onto `.act-menu__item--disabled .act-menu__label` and `:global(.count-badge)` at `pm-web-app/src/lib/components/ActMenu.svelte:313-326`; forced-colours fix verified at `pm-web-app/src/lib/components/WorkflowIcon.svelte:46-50`.

## 4. Findings

- Self-review round 1: found 2 gaps (`tokens.test.ts` `collectStyleRules` skipped `@container`, fixed test-first `664cc35f` -> `976e10ac`; D5 lacked `mutation-after` before-evidence, captured via temporary reverted mutations on `976e10ac`).
- Self-review round 2: CLEAR (`0` open findings).
- CodeRabbit (head `976e10ac`): 4 inline threads, 0 body findings:
  - `PRRT_kwDOVBOtss6_Zh2D`: declined with reason (replied & resolved).
  - `PRRT_kwDOVBOtss6_Zh2I`: declined with reason (replied & resolved; spec mandates `767px`).
  - `PRRT_kwDOVBOtss6_Zh2M`: fixed (`OverviewView.svelte` `.project-header__actions { flex-wrap: wrap; }`) at `372853c0`, replied & resolved.
  - `PRRT_kwDOVBOtss6_Zh2P`: fixed (`PairingView.svelte` hiding `.pair-card__loading-text` under reduced motion to avoid duplicate text with `Spinner`) at `372853c0`, replied & resolved.
- SonarCloud:
  - Read at `89974d24`: 1 open finding (`AaI97NiJUqr2qD0cqCt3`, `javascript:S3358`, `pm-web-app/src/app.html:31` nested ternary) — fixed in `f8ef936b`.
  - Read at `f8ef936b`: `open_issue_count=0` (`count_status=confirmed`, `gate_status=OK`, `hotspots=0`), `sonar-gate` `merge_allowed=true`.

## 5. Reviewers

- **coderabbit** (required, `quota_limited=true`, `review_complete_after_handling=true`): triggered at `2026-12-03T22:16:42+01:00` on `976e10ac`; posted qualifying formal review on `976e10ac`; all 4 findings handled (`372853c0` / declined with reason); exempt from re-trigger on later heads under `review_complete_after_handling`; `review-gate` on `f8ef936b` returned `merge_allowed=true` (`reason=all_handled`, `unresolved_review_threads=0`, `review_body_findings_total=0`).
- **sourcery** (optional, `quota_limited=true`, `review_complete_after_handling=false`): triggered at `2026-12-03T22:17:16+01:00` on `976e10ac`; refused on weekly quota; skipped as optional.

## 6. Operator Questions

1. Setup `resolve` failed closed due to a locked foreign worktree -> options `Stop the run as blocked`, `Retry runbook_lane resolve after I clean up or unlock .claude/worktrees/agent-a7f8e4e5be7eb0339`; selected `retry`.
2. Handle-open walk (`2026-12-03`): operator decision folded focus & forced-colours residue in as D6 (`PLAN-211` spec amendment).
3. Daemon queue wait (`3a28b26` queued `982s+` on `89974d24`, `fc8ccaed` queued `475s+` on `f8ef936b` with `waiting_on=""`) -> options `(Recommended) Inspect or restart marshalld (daemon pid 50691), then tell me to re-submit verify on f8ef936b`, `Keep waiting on queued job fc8ccaedaa364b21b85ed1ed82c276c5 (other builds are running on the daemon)`, `Allow running the f8ef936b build gates with --execution-mode in_process`, `Stop the run as blocked`; selected `(Recommended) Inspect or restart marshalld (daemon pid 50691), then tell me to re-submit verify on f8ef936b` (queued job cleared and ran cleanly afterwards).

## 7. Rule Check

- `guard: none on this harness (unenforced)`
- `spec_source: ledger_worktree` (no `spec_differ` reported)
- `executor-skew: match` (`executor_version: 0.1.2235`, `lane_version: 0.1.2235`)
- Two context compactions occurred during execution; the runbook skill was re-read in full and logged in `progress.md` after each compaction (`2026-12-03T21:13:15+01:00`, `2026-12-03T23:25:23+01:00`). Self-review subagents `09ca4403-fec3-49ee-a089-98dfcb398515` and `7aafdc7e-e0ca-4c64-b86e-598cdb7d248a` completed cleanly.

## 8. Build Server

- Preflight: `ready`
- Counts by mechanism:
  - `daemon_longpoll: 7` (`24fad74b` `verify` timeout 1076s; `976e10ac` `verify -Ppre-commit` success 1086s; `976e10ac` `-Pe2e` success 773s; `372853c0` `-pl pm-web-app -am` success 236s; `89974d24` `verify -Ppre-commit` timeout 1801s `daemon_default`; `89974d24` `package -DskipTests` `3a28b26` queued behind timeout then cleared; `f8ef936b` `verify` `fc8ccaed` success 902s after 641s queued).
  - `in_process_fallback: 17` scoped `build-npm:npm` invocations (`reason: env_or_working_dir_set`, including one missing script `test:unit` in `npm-2026-12-03-222540.log`).
- Fallbacks / retries: `none` for Maven builds; npm commands fell back to `in_process` with `reason=env_or_working_dir_set`.
- Killed jobs: `none`.

## 9. Residue

- None (`cleanup_owed=false`; worktree `.plan/local/worktrees/211-web-motion-and-breakpoints` removed, branch `fix/211-web-motion-and-breakpoints` pruned locally and remotely, main checkout fast-forwarded to merge commit `e94c4e11201df30c9946f065793ed63c69024f0a`; PR `#708` merged cleanly via merge queue run `47222331174`). Local Playwright verification screenshots remain under gitignored `.plan/temp/playwright-mcp/`.

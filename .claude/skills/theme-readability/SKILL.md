---
name: theme-readability
description: Investigate and fix failures of the pm-web-e2e theme-readability Playwright audit (contrast, axe-core accessibility, text guard and declared-view coverage). Use when the Theme Readability Audit badge on main is red or after changing a web view or design token.
---

# Theme Readability Audit (`pm-web-e2e`)

The Playwright matrix in `pm-web-e2e/tests/theme-readability.spec.js` audits every declared view (each of `pm-web-app/src/lib/views/` except the router) in `light` and `dark` themes, three viewports (`desktop`, `mobile`, `narrow`), both locales (`de`, `en`), and axe-core checks (including the command palette). Because it takes longer than 120 s, `.github/workflows/theme-readability.yml` runs it on every push to `main` and on `workflow_dispatch` (non-blocking) rather than on pull requests or the merge queue.

Design authority: `doc/design/web-app/theme-readability.adoc`. Repo rules (`AGENTS.md`: _Web Standards_, _Ports_) always apply.

## 0. When to use this skill

- The Theme Readability Audit badge in `README.md` is red on `main`, or a manual `workflow_dispatch` run failed.
- A change touches `pm-web-app/src/styles/tokens.css`, `pm-web-app/src/styles/base.css`, theme switching, text catalogues, or any view in `pm-web-app/src/lib/views/` and needs local verification before or after merge.

## 1. Read the failing CI run

1. Open the failing run linked from the `README.md` badge (`.github/workflows/theme-readability.yml`).
2. Download the workflow artifact (`theme-readability-*`), which collects `pm-web-e2e/playwright-report` and `pm-web-e2e/test-results` (failure context and screenshots).
3. Read each failed test title in the job log or report: the title encodes the check kind and coordinates — **view**, **locale** (`de` / `en`), **theme** (`light` / `dark`), and **viewport** (`desktop` 1280x800, `mobile` 375x667, `narrow` 320x568, or palette width `1440px` / `390px`).

## 2. Reproduce one case locally

Follow `AGENTS.md` (Ports) and `pm-web-app/README.md` (and inspect `pm-web-e2e/package.json`, `pm-web-e2e/playwright.config.js`).

1. Ensure web dependencies match their lockfile if stale (`pm-web-e2e/global-setup.js` rebuilds `pm-api` and `pm-mock-runtime` automatically when needed):
   ```bash
   (cd pm-web-app && npm ci)
   ```
2. Run a single matching test from `pm-web-e2e` using an unassigned port pair (leave `7420`/`5173` alone if already in use):
   ```bash
   (cd pm-web-e2e && PM_MOCK_WEB_PORT=29900 PM_WEB_PORT=29901 npm run test:theme -- -g "<view or test title substring>")
   ```
   Playwright's `pm-web-e2e/global-setup.js` starts `pm-mock-runtime` and the `pm-web-app` dev server automatically when those ports are free.
3. To run the complete `theme-readability` audit locally:
   ```bash
   (cd pm-web-e2e && npm run test:theme)
   ```
   Or via Maven with an explicit project override from the repository root (stop any self-started mock on the default port with `./pm-mock-runtime/stop.sh` first so `-Pe2e` does not reuse a stale mock):
   ```bash
   ./mvnw verify -Pe2e -pl pm-web-e2e -am -Dplaywright.project=theme-readability
   ```

## 3. What a valid fix is

- Fix the underlying token, CSS rule, markup contrast, or ARIA label in the design system (`pm-web-app/src/styles/tokens.css`, `pm-web-app/src/styles/base.css`) or component, guided by `doc/design/web-app/theme-readability.adoc`.
- Also verify token parity and contrast invariants in `pm-web-app/src/styles/tokens.test.ts` (`npm run test:ci` inside `pm-web-app`).
- Never silence a red check by deleting/skipping tests or adding an unreasoned exception:
  - Every `CONTRAST_ALLOWLIST` entry in `pm-web-e2e/tests/theme-readability.spec.js` must name both `selector` and `reason` (enforced by the guard test "every contrast allowlist entry carries its selector and its reason" in the same file).
  - The text guard runs in failing mode with no baseline file; fix any reported violations at their source rather than suppressing them.
- Re-run both the targeted `-g` reproduction and the full `npm run test:theme` in `pm-web-e2e` before committing.

## 4. Reference documentation

- `doc/design/web-app/theme-readability.adoc` — colour token contract, luminance/alpha-compositing contrast thresholds, and verification tiers.
- `.github/workflows/theme-readability.yml` — `main`-only workflow configuration and artifact upload.
- `pm-web-e2e/playwright.config.js` — `chromium` vs `theme-readability` project split (`npm run test:theme`).
- `/ui-audit web visual` (`.claude/skills/ui-audit/SKILL.md`) — what a person sees on every view, beyond the contrast and axe checks of this audit; it reads the last result of this audit on `main` and names a red check as a finding; it does not run this skill, and this skill never runs it.

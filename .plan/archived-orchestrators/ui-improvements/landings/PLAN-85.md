# Landing Analysis: PLAN-85 — Theme and language on the entry pages and in "This browser"

epic: ui-improvements
workstream: WS-03
pr: #729 (merged to `main` as `27b85c2b301119af2742fd53b66fef14fc04999d`, merge-group run success)

> Landing record for one shipped plan. Runbook lane (sender `rb-85-web-theme-in-browser-settings`, message
> `rb-85-web-theme-in-browser-settings-001.md`, drained 2026-12-05). Written by the `analyze` verb after
> verifying claims against ground truth (the PR through `ci pr queue-state`, the merged code through `git`,
> the provider's review numbers through `runbook_lane review-gate`).

## Deliverable Fidelity vs Spec

| Deliverable (spec) | Verdict | Evidence |
|--------------------|---------|----------|
| D1 theme and language controls on the four entry pages, off the phone bar (operator decision 2026-12-03: all four pages) | shipped-with-gap | controls present in `PairingView`, `RevokedView`, `ListenerOffView` (`:41-47`) and `OnboardingView` (both branches, `:338-347`, `:360-365`); tests exist only for Pairing and Revoked; no test names the controls of `ListenerOffView` or `OnboardingView` (see Layer 2) |
| D2 "This browser" in Settings | shipped-as-specified | `BrowserSettingsView.svelte`, tab `browser` in `SettingsView`, `/settings/browser` in `routes.ts:99-106,769-776` (`routes.test.ts` asserts it); the four `web.settings.*` keys exist in EN and DE and are all read |
| D3 entry pages show what the wire sends | shipped-as-specified | `RevokedView.svelte:27-66` resolves only `device_revoked` / `device_expired`; the invented keys, the `as unknown` casts and `days: 30` are gone; `layout.test.ts:105-130` fails without the `shellGone` guard; `SettingsView.scenarios` 36 → 31 roles |

The lane counts `deliverables_done=1 of 3`; the count is conservative (D1 and D2 are merged and functional; their browser-check baselines were never captured and their new-test order is `none`) and consistent with the evidence. 40 files changed; every file belongs to a deliverable or to a direct consequence (`tokens.test.ts` floor 25 → 24 and the removed BottomBar forced-colours row follow the deleted sheet rules; `vocabulary-baseline.json`; `LiteralTextGuardTest`).

## Three-Layer Analysis

The landing was read on three layers — the spec, the deliverable trace, and the merged code — by one read-only leaf (`execution-context-level-3`, `standards/three-layer-analysis.md`), and the orchestrator re-read the points recorded below as re-read. The reading is **by reading, no build, no test run, no write**: what only a run could show is tagged `not shown by reading`.

- **Dispatch:** one read-only leaf for this landing, reason: every full ship gets its own leaf.
- **Re-read by the orchestrator at `27b85c2b`:** `ListenerOffView.svelte:34-50`; `PairingView.svelte:112-122`; `RevokedView.svelte:12-34`; `pairing.spec.js:30-56`; the absence of any `ListenerOffView` / `OnboardingView` control assertion (`git grep` for `preferences|ThemeChoice|LocaleSwitch|theme` over `ListenerOffView.test.ts`, the onboarding tests and the e2e specs: no hit); the four dead `web.revoked.reason.*` keys (0 readers in `pm-web-app/src`, 2 hits each in the catalogue). Not re-read, taken from the leaf as unverified leads: `LocaleSwitch.svelte` `$effect`, the `RevokedView` terminal matching, the contrast-audit coverage, the `entry.adoc` table.
- **Verdict:** layer 1 findings (minor); layer 2 findings (one major, two minor); layer 3 findings (minor only).

### Layer 1 — Specified

The spec's Claim Labels already carry verdicts from the 2026-11-30 re-grounding (claims 2, 4, 6 `contradicted`). The merged code confirms them; nothing is re-stamped.

| Finding | Claim | Verdict | Polarity | Evidence (file:line) |
|---------|-------|---------|----------|----------------------|
| L1-1 | index 2: `MachineSettingsView` exists | checked | confirms the stored `contradicted` | `SettingsView.svelte:46-60,1501-1511` is the tab host; `SETTINGS_TABS` had 5 tabs, now 6 |
| L1-2 | index 4: entry views render without the frame | checked | confirms the stored `contradicted` | `+layout.svelte:311-315`: they render inside `AppShell`; the page controls hide at ≥ 768 px to match the rail's `max-width: 767` break |
| L1-3 | index 6: `setTheme` / storage broken | checked | confirms the stored `contradicted` | `helpers/contrast.js`, `theme.ts`, `i18n/index.ts`, `app.html`, `NavRail.svelte` are absent from the 40-file diff |
| L1-4 | index 8 (invented revoked keys) and 9 (`shellGone`) | checked | confirms the stored `corroborated` and shows both fixed | `RevokedView.svelte:27-66`; `layout.test.ts:105-130` |
| L1-5 | Done-when "contrast audit passes in both themes with the same tests or more" | checked | none | cannot fail for the new surface: the audit visits `/settings` (setup tab) only, never `?tab=browser` and never the phone entry-page controls (`theme-readability.spec.js:166,381,869`) |
| L1-6 | browser-check Done-whens demand baseline plus after snapshots | checked | none | "not a gate before the push": a missing baseline cannot be repaired after the merge; and the "rail has no theme control" / "no doc says rail foot" clauses are refuted by binding notes 4a / option A (`README.adoc:432`, `theme-readability.adoc:20` legitimately say "rail foot") |

**Layer 1 verdict:** findings — 2 minor (vacuous contrast-audit Done-when, unrepairable baseline Done-when); no claim newly refuted.

### Layer 2 — Implemented

| Deliverable | Code trace | Test that can fail | Unexplained file / unborne claim | Verdict |
|-------------|------------|--------------------|---------------------------------|---------|
| D1 | the four pages, `ThemeChoice`, `LocaleSwitch`, `preferences.ts`, `BottomBar`, `AppShell` | `PairingView.test.ts`, `RevokedView.test.ts`, `BottomBar.test.ts`, `pairing.spec.js`, `chrome.spec.js` | **MAJOR: `ListenerOffView` and `OnboardingView` carry the controls, but no test names them** (`ListenerOffView.test.ts` and `OnboardingView.test.ts` were not changed in the diff; no e2e touches `listener-off-preferences`). The operator's decision of 2026-12-03 made all four pages part of D1. | partial |
| D1 e2e | `pairing.spec.js:33-53` | "keeps both through pairing and a reload" | minor: it never asserts a paired state; it checks the URL has no `#code=`, then `data-theme` and `lang` after the reload, which pass from `localStorage` alone, so the pairing half of the Done-when is not evidenced | partial |
| D2 | `BrowserSettingsView.svelte`, `routes.ts`, `SettingsView.svelte` | `BrowserSettingsView.test.ts` (4 + 1), `routes.test.ts`, `chrome.spec.js` | none | checked |
| D3 | `RevokedView.svelte`, `runtime.ts:379-381`, `+layout.svelte` | the `device`-key revert fails 4 tests, the guard removal fails `layout.test.ts` (the lane's mutation runs are not re-readable) | minor: "read at outline and fix where small" fixed only `createReconnectLoop.start` idempotence; the unbounded held-figure retry, the exact-8 `CodeField` check and the webp scan are neither changed nor named in the Residue | checked |

**Layer 2 not shown by reading:** the `85-*-after.png` screenshots (no PNG is in the diff; the spec keeps them outside the repository) and the baseline-missing claim.

**Layer 2 verdict:** findings — 1 major, 2 minor

### Layer 3 — Correct

| Defect | File:line | Triggering input | Effect | Severity |
|--------|-----------|------------------|--------|----------|
| L3-1 dead catalogue keys and a stale design table | `common.{en,de}.properties` (`web.revoked.reason.device/.others/.self/.idle`, 0 readers, re-read); `doc/design/web-app/entry.adoc:194-212` | the keys stay; the table lists them and the old "… at {time}" text, the catalogue now says "… terminal {time}" | design table and catalogue disagree; four unused keys per language | minor |
| L3-2 raw wire enum in the pairing banner | `PairingView.svelte:117-119` (re-read) | `onRevoked` sets `revokedReason` to `device_revoked` / `device_expired` | the banner prints the enum verbatim; reachability unclear (`RevokedView.handlePair` clears `isRevoked`) | minor |
| L3-3 controls inside `role="alert"` | `ListenerOffView.svelte:38-47` (re-read) | the radios and the button are new children of the alert root | the subtree is announced on insert and a locale switch re-announces it; the controls belong outside the alert region | minor |
| L3-4 legacy Svelte 4 syntax in rewritten files | `RevokedView.svelte:12-20,74` (re-read: `$:`), `PairingView`, `ListenerOffView`, `Button` | `$:` and `on:click` in a rewritten file | against the standing `svelte-core-bestpractices` rule (runes); partly pre-existing | minor |
| L3-5 `$effect` that syncs state from state | `LocaleSwitch.svelte` ~`:37-39` | `$effect(() => { chosen = $currentLocale })` | works; a `$derived` or a binding is the pattern | minor |
| L3-6 terminal actor matched by an exact label set | `RevokedView.svelte:28-30` | a device literally named `terminal`; `the terminal client` matched on a mock string (`MockRuntimeEngine.java:3684`) | the substring bug is fixed; the residue is inherent to one actor field | info |
| L3-7 `revoked_at` shown verbatim | `RevokedView.svelte:17-20` (re-read) | the real daemon sends an ISO instant | the page prints an ISO time; `ListenerOffView` formats its time with `formatTime`; mock and tests use display-ready strings only | info, not shown by reading |
| L3-8 duplicate accessible names | `BrowserSettingsView.svelte:15-29`, `ThemeChoice` default legend | heading "Theme" plus the legend "Theme" | a screen reader reads each name twice; the `ThemeChoice` doc still says the rail uses the same control (it has its own fieldset) | info |

**Layer 3 not shown by reading:** layout of the 100%-wide `RadioGroup` plus legend in the phone headers, light / dark / forced-colours rendering of the new controls, e2e and theme-readability results, Sonar, the timing of the `shellGone` test (a fixed `tick()` after the catalogue load) and whether the mutation claims reproduce.

**Layer 3 verdict:** findings — 8 (no production defect by reading; none above minor)

### Conformance to the Project's Own Rules

| Rule source | Rule | Verdict | Evidence |
|-------------|------|---------|----------|
| CLAUDE.md Web Standards | no `innerHTML` / `{@html}` | conforms | none in the changed `.svelte` files |
| CLAUDE.md Web Standards | no arbitrary timer wait in a test | conforms | `waitFor`, fake timers (`runtime.test.ts:1058-1073`) and `tick` |
| CLAUDE.md Web Standards | ES modules, flat eslint | not_shown_by_reading | no eslint or `package.json` change; the lint result is a run output |
| `svelte-core-bestpractices` | runes only, no `$effect` for derived state | deviates (minor) | L3-4, L3-5 |
| spec standing constraint | every new text through the catalogue, EN and DE | conforms | four new keys in `settings.{en,de}.properties`; the controls reuse `web.frame.theme.*` and `web.frame.toggle_language`; no literal text in the new `.svelte` files |
| spec standing constraint | no new dependency; storage unchanged | conforms | no POM or `package.json` in the diff; `app.html`, `theme.ts`, `i18n/index.ts` untouched |
| CLAUDE.md Code Standards | Java test conventions | conforms | `LiteralTextGuardTest`: one sample literal swapped (`browser` → `quokka`, because `web.settings.tab.browser` made it a catalogue leaf) plus a comment |

## Minors kept here (no deliverable)

| Finding | Severity | File:line |
|---------|----------|-----------|
| L1-5, L1-6 vacuous and unrepairable Done-whens | minor | spec Done-whens |
| D1 e2e does not assert a paired state | minor | `pm-web-e2e/tests/pairing.spec.js:33-53` |
| D3 held-figure retry, `CodeField`, webp scan unreported | minor | `heldFigure.ts`, the lane's Residue |
| L3-1 … L3-5 | minor | see Layer 3 |
| L3-6 … L3-8 | info | see Layer 3 |

## Metrics and Anomalies

- Tokens: `unknown`; harness `opencode`, model `deepseek-v4.1-flash/high`, effort `high`, executor `0.1.2241`, plugin version `unknown`. Duration not recorded.
- Anomalies: the landing is INCOMPLETE under `inbox landing-check`: `missing_keys` `total_tokens`, `plugin_version` (both `unknown`); recorded as an Open Defect in `epic.md` (the same two keys as PLAN-234). One transient `npm run build` abort (exit 134) on the first merge-head run (retry green); one daemon bound expiry (856 s) on the full verify, re-run at 1500 s green; the `-Pe2e` run ran `in_process_fallback` for the plan's ports 20850/20851. The browser-check baselines were never captured.

## Routing and Merge Behavior

- Review: CodeRabbit (required, `quota_limited`) reviewed `4dbfe8fd` and re-reviewed `b89c587c`; Sourcery (optional) reviewed `4dbfe8fd`, six findings handled. 12 threads handled (9 fixed, 3 with stated reasons). Re-read at analysis time: `runbook_lane review-gate --pr-number 729` gives `unresolved_review_threads: 0`, `review_body_findings_total: 0`, `review_body_findings_handled: 0`, `merge_allowed: true`, equal to the landing's numbers. No difference to classify.
- CI/merge: `ci pr queue-state` reports `pr_state: merged`, `merge_commit_sha 27b85c2b…`, merge-group run `completed` / `success`.
- Sonar: the landing reports `sonar_open_new_issues: 0`; not re-measured here, so the figure is the lane's claim.
- Collisions: none observed; the diff touched the spec's Expected Surface plus the direct consequences named above.

## Reconciliation Actions

- [x] row `status` → `shipped` — `orchestrator queue --transition PLAN-85 --status shipped`
- [x] row `pr` (729), `landing` (`landings/PLAN-85.md`) and `plan_marshall_plan_id` (`rb-85-web-theme-in-browser-settings`) stamped
- [x] epic.md narrative reconciled: Open Defect for the layer-2 test gap, Open Defect for the incomplete landing; the Queue annotation STATE line updated
- [x] layer-1 verdicts: the stored verdicts stand (code confirms them); nothing re-stamped
- [x] inbox message archived, then `archive-plan --plan-id PLAN-85`
- [x] `queue-view.md` regenerated

## Follow-Ups

Routing per the `default` plan profile (`standards/plan-profiles/default.md` § Handling leftovers): a layer-3 defect is reported to the operator at once and never fixed inline; a layer-1 or layer-2 finding names the part to correct; every follow-up lands in one of three forms; no follow-up becomes a spec without the operator's word; minors and infos stay here.

- **L2-1 (major): the controls on `ListenerOffView` and `OnboardingView` have no test.** Recorded as an Open Defect in `epic.md`. Proposed form: fold into an existing staged WS-03 web spec (R22), or stage one small test plan; needs the operator's word. It is a test gap, not a runtime defect (no production defect was found by reading).
- L1-5 / L1-6: a future spec that carries a contrast-audit Done-when names the surface it must visit; the browser-check baseline is captured before the first edit. No action on this spec.
- L3-1 (dead keys, stale `entry.adoc` table), L3-2 (raw enum in the pairing banner) and L3-3 (controls inside `role="alert"`) are small web or doc fixes that fit the same fold as L2-1; they stay in this record until the operator names the form.

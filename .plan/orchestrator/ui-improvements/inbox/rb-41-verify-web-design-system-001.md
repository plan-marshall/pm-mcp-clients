envelope_version=1
sender_type=plan
sender_id=rb-41-verify-web-design-system
epic=ui-improvements
kind=finding
created=2026-12-09T07:33:31Z

# Finding: VD-V-05b — the vocabulary lint reports 31 findings

- Check: `VD-V-05b` of `doc/claude_review/visual-design/verification.adoc` (PLAN-41, deliverable 1)
- Verified at: `b818009e0beb`, 2026-12-09
- Verdict: `fail`

## Evidence

`npm run lint:vocabulary` in `pm-web-app` reports **31 findings in 11 files**: 15 raw `button`, 3 `a`, 10 `input`,
1 `textarea`, 2 `select`; no `outline: none` and no unparseable file. Log:
`.plan/temp/rb-41-verify-web-design-system/vocabulary-lint.log`.

Per file: `views/ProcessDesigner.svelte` 8, `views/PlanView.svelte` 5, `shell/NavRail.svelte` 4,
`views/ProjectExplorerView.svelte` 4, `templates/GapStrip.svelte` 2, `views/EpicView.svelte` 2,
`views/SettingsView.svelte` 2, `shell/BottomBar.svelte` 1, `shell/CommandPalette.svelte` 1,
`views/DecisionView.svelte` 1, `views/ProjectOnboardingView.svelte` 1.

The check asks that the lint report nothing on every view. It reports 31 findings, so it fails as written. The
2026-12-06 note of the spec expected `fail` with 34 findings in 11 files; the live count at `b818009e0beb` is 31 in the
same 11 files.

The full record is in `doc/claude_review/verification-results/verify-web-design-system.adoc` § The Checks (`VD-V-05b`).

## Plans concerned

The lint side: PLAN-151 and its follow-ups PLAN-170 (`vocabulary-lint-hardening`) and PLAN-227
(`web-vocabulary-lint-gaps`). The findings belong to the views that still draw the raw elements; their packages are the
design-system wave's view packages, which the epic names.

Nothing was fixed here.

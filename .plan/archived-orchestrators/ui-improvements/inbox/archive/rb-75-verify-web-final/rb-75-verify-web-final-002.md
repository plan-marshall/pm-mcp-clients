envelope_version=1
sender_type=plan
sender_id=rb-75-verify-web-final
epic=ui-improvements
kind=finding
created=2026-12-11T12:19:49Z
revision=2
amended=2026-12-11T13:28:39Z

# Finding: VD-V-06 — the design-system clauses fail on the measured views

- Check: `VD-V-06` of `doc/claude_review/visual-design/verification.adoc` (PLAN-75, deliverable 1)
- Verified at: `d22ce1524e1eb580ba1bcf3d18d473efd265f80e`, 2026-12-11
- Verdict: `fail`

## Evidence

The walk reached 13 of the 24 declared views in `en`, light theme, 1440 × 900, against the mock in the
`running-work` scenario: `/?lens=waits`, `/overview`, `/plans/fix-relay`, `/epics/relay-hardening`, `/projects`,
`/decisions`, `/reports`, `/designer`, `/system`, `/system/cleanup`, `/settings`, `/settings?tab=browser`,
`/projects/onboarding`.

Clause by clause:

- *No element with the danger background at rest*: held on all 13 views. No element's computed background equals
  `--color-danger`, and no interactive element inside a bar carries it as text.
- *At most one primary button visible*: contradicted on `/system`, which draws two visible `.btn--primary`.
  Screenshot `.plan/temp/screens/verified/vd-v-06-system-en-light-1440.png`.
- *No element styled uppercase by `text-transform`*: contradicted on the plan and the epic page, where
  `h2.work-list-column__title` is styled uppercase. Screenshot
  `.plan/temp/screens/verified/vd-v-07-plan-en-light-1440.png`.
- *No `button` without the `Button` or `IconButton` class*: contradicted on every measured view by the shell's own
  controls (`button.nav-rail__brand`, `button.nav-rail__foot-control`, `button.bottom-bar__item`), and on several views
  by view-local raw buttons: `button.segmented-control__option` (overview, designer, system), `button.chip` and
  `button.tabs__tab` (plan, epic, cleanup, settings), `button.node-info` and `button.toggle-btn` (plan),
  `button.toggle` (projects), `button.designer__unit-open`, `button.palette__name`, `button.gutter-line` (designer).
  Screenshot `.plan/temp/screens/verified/vd-v-07-inbox-en-light-1440.png` for the shell controls.

The check's `How` column names an "e2e guard over all declared views"; no such guard exists — `theme-readability.spec.js`
carries the text guard, the contrast matrix and the axe audit, but no assertion for this check's four clauses (the
`expectNothingRedAtRest` helper in `pm-web-e2e/tests/helpers/acts.js` is called by view tests, not by a declared-view
sweep). The clause that the walk could contradict makes the check `fail` whatever the other views would add.

The full record is in `doc/claude_review/verification-results/verify-web-final.adoc` § The Checks (`VD-V-06`).

## Plans concerned

- The shell's raw buttons: PLAN-39 (`web-app-shell`) and PLAN-209 (the shell's rail and bar).
- A view's own raw buttons and the uppercase title: the shared control language (PLAN-25, PLAN-31) and the work-list
  column (`WorkListColumn.svelte`, last touched by PLAN-256); the uppercase clause is CC-P-07's, whose plan is
  PLAN-37 (`web-accessibility-baseline`).
- The two visible primaries on the system view: the one-primary-act rule, PLAN-47 (`web-actions-by-state`).

Nothing was fixed here.

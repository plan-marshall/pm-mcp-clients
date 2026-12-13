envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:34Z

# Fold into PLAN-5 (web list separation)

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` § Question (b) (every route at
1440/1024/390 px, both themes; 118 lists per theme measured; at `1d1e0295`).

**Findings:** VA-52 (major), VA-53 (minor). PLAN-5 owns the separation itself (named, not refiled).

**What a person sees.**
- VA-52: lists PLAN-5 Deliverable 4 does not name are separated by space alone or not at all: the running work rows and
  side jobs (`OverviewView`; three plans read as one block at 1024 px), the child tasks and plan tree (`PlanView`,
  `NodeNarrative`), the designer's units and block palette (`ProcessDesigner`, alternating tint only), the dialogs
  (`PlanSettingsModal`, the findings and hold dialogs), the step bars, the palette's results and the chat transcript.
- VA-53: D2 asks for a separator "at the contrast the document requires for a divider", but `theme-readability.adoc`
  sets none for `--color-border` (`:42`; only `--control-border` at 3:1, `:72`). Measured: 1.2:1 light on the app
  ground, 1.29:1 on the surface, 1.45:1 and 1.33:1 dark; a card's tint 1.07:1 to 1.12:1. The Audit Notary reference rule
  is 1.38:1 (rgb 43,53,80 on rgb 22,29,46) and still separates — by structure: a rule under every element including the
  last, one title at a common left edge, the same two-line rhythm (title, then an act row), no hover tint.

**Proposed folds into the spec.**
- D4: add `OverviewView`, `PlanView`, `NodeNarrative`, `ProcessDesigner`, `PlanSettingsModal`, `StepBar`,
  `CommandPalette` and the chat transcript to the views, as the inventory confirms; the landing report names each as
  changed or left with its reason.
- D2: state the separation as structure (rule under every element including the last; common left edge; fixed row
  rhythm) and either set a divider contrast in `theme-readability.adoc` or say that none is required; do not cite a figure
  the design does not hold. Done when: the section names its contrast basis explicitly (none).
- D1: the measured inventory of this assessment (`lists-dark.json`, `lists-light.json` in the PLAN-1 worktree's
  `.plan/temp/ui-visual-assessment/`) can seed the walk; the reference observation above is already made.

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/views/OverviewView.svelte`
- `pm-web-app/src/lib/views/PlanView.svelte`
- `pm-web-app/src/lib/components/NodeNarrative.svelte`
- `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- `pm-web-app/src/lib/components/StepBar.svelte`
- `pm-web-app/src/lib/shell/CommandPalette.svelte`
- `doc/design/web-app/components.adoc`
- `doc/design/web-app/theme-readability.adoc`

**Evidence:** `overview__1024__en__light.png`, `plan__1440__en__dark.png`, `designer__1440__en__light.png`,
`ref-audit-notary__list__1024__de__dark.jpg`, `ref-audit-notary__list-end__1024__de__dark.jpg`.

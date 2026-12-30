envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:11Z

# Finding cluster CL-6: Composition — cards, steps, heads and act rows

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-29 (major, leads), VA-30, VA-31, VA-32, VA-33, VA-34, VA-36, VA-37 (minor), VA-35 (polish).

**What a person sees.** Project onboarding's ten-step bar runs off the right edge even at 1440 px with no scroll cue,
every step says "waiting", and title, bar and card start at three left edges. Plan start, onboarding run and reports put a
card in a card; the onboarding run has two act rows. The start's step bar names only its first step, a lone "⋯" floats
outside the card, and "Chat" is a bare word. System and Cleanup stack overline, title and subtitle without space; the
Runtime card mixes two key-value layouts. Setup numbers its aspects 1–4, 7 (5–6 on Credentials). The plan settings dialog
has three select widths. The projects hint is set at heading size and "All projects(by name)" lacks a space. Retention's
buttons stand at different edges; "This browser" repeats each heading in its legend.

**Proposed deliverables (one plan, six deliverables).**
1. The onboarding step bar and edges — Done when: a `StepBar`/view test asserts the bar fits or wraps, each step's state
   once, and one left edge (test-first).
2. No card in a card; one act row — Done when: tests assert a divider instead of a nested surface in start and the
   onboarding run, and one act row per step (`components.adoc:402`) (test-first). The reports part stays with PLAN-5 D4.
3. The start and entry step bar and overflow — Done when: every step is named, the overflow stays in its act row, "Chat"
   is a button (test-first).
4. Page heads of System and Cleanup — Done when: one head with its spacing, one key-value layout per card, the Models
   table at card width (test-first).
5. Settings and dialog alignment — Done when: aspect numbering per tab or none, one field width per dialog column,
   aligned act rows, no heading repeated in a legend, the projects hint in hint style with its space (test-first).
6. Browser check — Done when: each place at 1440/1024/390, `en`/`de`, light/dark is named in the landing report (none).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/views/ProjectOnboardingView.svelte`
- `pm-web-app/src/lib/components/StepBar.svelte`
- `pm-web-app/src/lib/views/StartView.svelte`
- `pm-web-app/src/lib/views/SystemView.svelte`
- `pm-web-app/src/lib/views/CleanupView.svelte`
- `pm-web-app/src/lib/views/SettingsView.svelte`
- `pm-web-app/src/lib/components/PlanSettingsModal.svelte`
- `pm-web-app/src/lib/views/ProjectExplorerView.svelte`

**Evidence:** `project-onboarding__1440__en__dark.png`, `project-start__1440__en__dark.png`,
`project-onboarding-run__1440__en__dark.png`, `entry-showroom__1440__en__dark.png`, `system__1440__en__dark.png`,
`cleanup__1440__en__dark.png`, `settings__1440__en__light.png`, `kb-plan-settings-dialog__1024__en__dark.jpg`,
`projects__1440__en__dark.png`, `settings-retention__1440__en__dark.png`, `settings-browser__1440__en__dark.png`.

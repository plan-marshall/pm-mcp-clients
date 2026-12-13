envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:10Z

# Finding cluster CL-4: Squeezed list columns and the phone

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-15, VA-18, VA-20 (major, lead), VA-21, VA-23, VA-56 (minor).

**What a person sees.** On a project page the projects list is squeezed to ~320 px, its rows grow to five lines and the
page to 1500 px. At 390 px the running work list cuts its third project row mid-row and a side job is cut at the right
edge ("lande CI-Fehler · fehlgeschlage"). In the designer the units column is ~300 px: "this machine's copy" wraps to three
lines, "Remove…" is cut at the column edge, and "Remove…"/"Insert" read as text. Epic rows repeat the title as an id chip
and stack to four lines at 390 px (page 3110 px). Settings at 390 px wraps its tabs to two rows and puts each credential's
act somewhere else. The pairing page on a phone opens with theme and language controls; the task starts ~300 px down.

**Proposed deliverables (one plan, six deliverables).**
1. The explorer's list column on a project page — Done when: the column is bounded (`navigation.adoc:113`) and its rows
   keep one line at 1440 px; a component test asserts the bound (test-first).
2. Running work at 390 px — Done when: the bounded list ends at a row edge and a side job's line wraps; component test
   (test-first). Read register B PLAN-243 D6 first.
3. The designer's units — Done when: one line per unit with its state and the acts in an overflow; a `ProcessDesigner`
   test asserts the acts are buttons (test-first).
4. Epic rows — Done when: the id chip shows only where it differs from the title and a row keeps two lines at 390 px
   (test-first).
5. Settings tabs and pairing at 390 px — Done when: the tab strip scrolls on one line, the credential act has one place,
   and the pairing task comes before the theme and language controls (test-first).
6. Browser check — Done when: the five places at 1440/1024/390, `en`/`de`, light/dark are named in the landing report
   (none).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/views/ProjectExplorerView.svelte`
- `pm-web-app/src/lib/views/OverviewView.svelte`
- `pm-web-app/src/lib/views/ProcessDesigner.svelte`
- `pm-web-app/src/lib/views/EpicView.svelte`
- `pm-web-app/src/lib/views/SettingsView.svelte`
- `pm-web-app/src/lib/components/CredentialEntry.svelte`
- `pm-web-app/src/lib/views/PairingView.svelte`

**Register.** PLAN-243 D6 (column `display: none` at 390 px) sits next to VA-18; PLAN-259's rendered checks (register C)
named the designer and the explorer.

**Evidence:** `project__1440__en__light.png`, `overview__390__de__dark.png`, `designer__1440__en__light.png`,
`epic__390__de__dark.png`, `settings-credentials__390__de__dark.png`, `st-pair__390__de__dark.png`.

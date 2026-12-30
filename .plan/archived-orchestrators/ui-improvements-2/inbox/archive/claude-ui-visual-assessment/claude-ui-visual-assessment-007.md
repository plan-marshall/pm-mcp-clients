envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:12Z

# Finding cluster CL-7: Colour and face at rest

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-38, VA-39, VA-40, VA-55 (minor), VA-41, VA-42, VA-43 (polish).

**What a person sees.** A failed check on the epic decomposition paints the whole card edge red and the sentence in the
danger colour. Paths and ids in five places are set in Courier (generic `monospace`) instead of the app's mono face. The
brand colour marks a count ("4 unread reports"), a marker ("this one" as a brand pill), and on a draining System the
Cleanup banner and the Update box beside the bar's brand primary. The focus ring is drawn on load on the report title and
the secret field. An untrusted PR's paths are listed in the attention colour. "in my own words" on a decision is centred
ghost text and its labels mix cases.

**Proposed deliverables (one plan, four deliverables).**
1. Danger and attention colour on the icon — Done when: tests assert the decomposition's failed check colours only its
   icon and the untrusted paths are in the text colour (test-first; `README.adoc:396`).
2. The mono face — Done when: `git grep -n "font-family: monospace" -- pm-web-app/src` is empty and the five places use
   `var(--font-mono)` (`README.adoc:340`) (none).
3. Brand only for the primary, focus and selection — Done when: tests assert the reports count, the access marker and the
   system banners carry no brand colour (`components.adoc:28`, `components-tags.adoc:66,131`) (test-first).
4. Focus ring and the decision's own-words act — Done when: the ring shows for keyboard focus only (`:focus-visible`), "In
   my own words" is an option or a button, labels in sentence case (test-first).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-web-app/src/lib/views/EpicDecompositionView.svelte`
- `pm-web-app/src/lib/views/PlanView.svelte`
- `pm-web-app/src/lib/components/NodeNarrative.svelte`
- `pm-web-app/src/lib/components/LocalChangesDiffPreview.svelte`
- `pm-web-app/src/lib/views/ReportsView.svelte`
- `pm-web-app/src/lib/views/SettingsView.svelte`
- `pm-web-app/src/lib/views/SystemView.svelte`
- `pm-web-app/src/lib/views/CompletionReportView.svelte`
- `pm-web-app/src/lib/components/CredentialEntry.svelte`
- `pm-web-app/src/lib/components/SourceList.svelte`
- `pm-web-app/src/lib/views/DecisionView.svelte`

**Note.** The act menu's "Cancel" in the danger text colour is by design (`components.adoc:172`) and is not a finding.

**Evidence:** `epic-decomposition__1440__en__dark.png`, `reports__1440__en__dark.png`, `settings-access__1024__en__dark.png`,
`st-system-draining__1024__en__light.png`, `report-completion__1024__en__dark.png`, `settings-credentials__390__de__dark.png`,
`entry-showroom__1440__en__dark.png`, `decision__1440__en__dark.png`.

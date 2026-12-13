envelope_version=1
sender_type=plan
sender_id=claude-ui-visual-assessment
epic=ui-improvements-2
kind=finding
created=2026-12-13T11:46:12Z

# Finding cluster CL-8: German and wording

Source: PLAN-1 visual assessment, `doc/claude_review/ux/visual-assessment-2026-12.adoc` (run at `1d1e0295`, before PLAN-2/4/5).

**Findings:** VA-44 (major, leads), VA-45, VA-46 (minor), VA-47 (polish).

**What a person sees.** English in the German interface: the report heading "Deliverables" (`reports.de.properties:57`),
"Schritt 2 von 10: Identity", "4 von 4 Tasks" (`overview.de.properties:69`; the German kind word is "Aufgabe",
`components-tags.adoc:208`), "Prüfe die Findings" on the epic (source not traced), and the runtime's setup summaries
("English, models English", "4 models on 2 harnesses") shown verbatim by `SettingsView.svelte:1157`. Acts that are not the
_du_ imperative ("Speichern", `common.de.properties:274`; "Geheimnis speichern", `entry.de.properties`) and two words for
retry ("Erneut versuchen" at `common.de.properties:85,273,303` beside "Versuche es erneut" at
`projects.de.properties:87`, `system.de.properties:137`, `start.de.properties:38`; `texts-and-languages.adoc:98-99`).
Headings written as questions (`README.adoc:342`). Rough words: the bottom bar hyphenates "Entscheidun-gen", the heading
"alongside" is lowercase, "last used since 12:13".

**Proposed deliverables (one plan, four deliverables).**
1. Catalogue German — Done when: the catalogue test passes and no `de` value named above is English; "Tasks" reads
   "Aufgaben" (test-first).
2. Runtime summaries — Done when: Settings builds each aspect's summary from the catalogue by aspect, or the runtime's
   text is named as such; a test asserts the German summary (test-first). Check with the engine whether the summary is
   localised there (lead for `pm-mcp-core`, not filed here).
3. Acts and headings — Done when: every `de` act is a _du_ imperative, retry is "Versuche es erneut" everywhere, and the
   listed headings are statements; catalogue test (test-first).
4. Bottom bar and casing — Done when: no hyphenation in the bar's labels (`hyphens: none`), sentence case, "last used at";
   component test (test-first).

**Expected surface** (swept against the tree at `1d1e0295`):
- `pm-api/src/main/resources/messages/reports.de.properties`
- `pm-api/src/main/resources/messages/overview.de.properties`
- `pm-api/src/main/resources/messages/overview.en.properties`
- `pm-api/src/main/resources/messages/common.de.properties`
- `pm-api/src/main/resources/messages/entry.de.properties`
- `pm-api/src/main/resources/messages/projects.en.properties`
- `pm-api/src/main/resources/messages/projects.de.properties`
- `pm-api/src/main/resources/messages/settings.en.properties`
- `pm-api/src/main/resources/messages/settings.de.properties`
- `pm-api/src/main/resources/messages/start.en.properties`
- `pm-api/src/main/resources/messages/start.de.properties`
- `pm-api/src/main/resources/messages/system.de.properties`
- `pm-web-app/src/lib/views/SettingsView.svelte`
- `pm-web-app/src/lib/shell/BottomBar.svelte`

**Register.** Register A OD 30 (L3-12, German texts of the terminal client) is a different client; not merged.

**Evidence:** `report-completion__1440__de__light.png`, `settings__1440__de__light.png`, `epic__390__de__dark.png`,
`settings-credentials__390__de__dark.png`, `err-plan__1440__de__light.png`, `settings-retention__1440__en__dark.png`,
`st-projects-empty__390__de__dark.png`.

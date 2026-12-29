envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:57Z

# Finding cluster TC-9: Colour, degradation and the German texts

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (41):** TE-227 (major), TE-228 (major), TE-229 (major); minor and polish: TE-230, TE-231, TE-232, TE-233, TE-234, TE-235, TE-236, TE-237, TE-238, TE-239, TE-240, TE-241, TE-242, TE-243, TE-244, TE-245, TE-246, TE-247, TE-248, TE-249, TE-250, TE-251, TE-252, TE-253, TE-254, TE-255, TE-256, TE-257, TE-258, TE-259, TE-260, TE-261, TE-262, TE-263, TE-264, TE-265, TE-266, TE-267.

**What a person sees.** Yellow and cyan text measure 1.70:1 and 1.98:1 on xterm light; a selected row turns white text onto a role colour; faint text fails 4.5:1 on five of six assumed palettes. On `TERM=dumb` the scrollback tree names 2 of 18 needs, and the console still writes OSC titles, bells and colour in `--help`. Off UTF-8 every umlaut prints as `?`; the ASCII fallback merges `▶`, `▸` and `›`. German texts keep wire words and English summaries.

**The agreed design.** The agreed design, sections _Colours and Faint_, _Glyphs and Their Fallbacks_ and _Degradation_ (decisions 5 and 16): colour only on a one- or two-cell glyph; every text run in the default foreground at full strength; no faint text but the rule `─`; the selection plain reverse video; the dumb and piped forms without OSC or SGR and with every need.

**Proposed deliverables (one plan, 6 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. Colour on the glyph only, no faint text. Done when: a test reads every capture's attribute lines and fails on a text cell with a role colour or faint (TE-228, TE-229, TE-236, TE-226).
2. The dumb terminal and the pipe. Done when: no OSC title, bell, OSC 9 or SGR (TE-231 to TE-235, TE-237), capture lines with `TERM=dumb` and `> file`.
3. The text form names every need. Done when: the scrollback tree lists every need with its command (TE-227).
4. ASCII and the locale. Done when: distinct fallbacks for `▶`, `▸`, `›`; transliterated umlauts; one-cell `←` fallback column-safe (TE-230, TE-239, TE-241).
5. German texts. Done when: catalogue words for wire words and summaries (shared roots R7, R8, R11 and area 10); the English placeholder `--help` descriptions of TE-265 (the German option texts of OD 30 are held there).
6. The stale Javadoc. Done when: TE-240 and the area's polish.

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `doc/design/terminal-client/03-dialogues.adoc`
- `doc/design/terminal-client/04-console.adoc`
- `doc/design/terminal-client/22-texts-actions.adoc`
- `doc/design/terminal-client/23-texts-settings.adoc`
- `doc/design/terminal-client/25-system.adoc`
- `doc/design/terminal-client/README.adoc`
- `pm-api/src/main/java/de/planmarshall/api/report/ReportItem.java`
- `pm-api/src/main/resources/messages/common.de.properties`
- `pm-api/src/main/resources/messages/control.de.properties`
- `pm-api/src/main/resources/messages/decisions.de.properties`
- `pm-api/src/main/resources/messages/onboarding.de.properties`
- `pm-api/src/main/resources/messages/onboarding.en.properties`
- `pm-api/src/main/resources/messages/operator.de.properties`
- `pm-api/src/main/resources/messages/operator.en.properties`
- `pm-api/src/main/resources/messages/overview.de.properties`
- `pm-api/src/main/resources/messages/overview.en.properties`
- `pm-api/src/main/resources/messages/plan_view.de.properties`
- `pm-api/src/main/resources/messages/plan_view.en.properties`
- `pm-api/src/main/resources/messages/start.de.properties`
- `pm-api/src/main/resources/messages/start.en.properties`
- `pm-api/src/main/resources/messages/system.de.properties`
- `pm-api/src/main/resources/messages/system.en.properties`
- `pm-operator/src/main/java/de/planmarshall/operator/AnswerCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- `pm-operator/src/main/java/de/planmarshall/operator/OperatorStyle.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PlanCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PlansCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PmConsole.java`
- `pm-operator/src/main/java/de/planmarshall/operator/PmOperator.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ReportsCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/RuntimeActDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/RuntimeCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/TerminalTitle.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/epicview/EpicViewFormatting.java`
- `pm-operator/src/main/java/de/planmarshall/operator/overview/OverviewFormatting.java`
- `pm-operator/src/main/java/de/planmarshall/operator/planview/PlanViewFormatting.java`
- `pm-operator/src/main/java/de/planmarshall/operator/reports/ReportsLevel.java`
- `pm-operator/src/main/java/de/planmarshall/operator/system/SystemFormatting.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/Glyphs.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/RowLayout.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/Style.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiLayout.java`
- `pm-operator/src/main/java/de/planmarshall/operator/tui/TuiScreenDriver.java`

**Order.** Before TC-4, TC-5 and TC-6, or inside each: the same code draws the colour and faint rule (`TuiLayout`, `OperatorStyle`, `Style`).

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.

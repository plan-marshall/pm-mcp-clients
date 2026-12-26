# Reconciliation with the first review

The first review of the web app (`PLAN-1`, 2026-12-13) left the findings VA-01 to VA-56, the assessment of the designer left DE-01 to DE-33, and `epic.md` names some open points of the web app. Each of them was looked at again on the pictures of this review; the keyboard ones by hand or with real key presses.

Verdicts: `fixed`; `still open`; `partly` when a part of it is left; `came back`; `overtaken by a decision` when the operator decided otherwise since; `not visible in the app` for a point about code, a document or the runtime, which this review does not judge; `not judged` when neither a picture nor a key press can answer it.

A verdict says what the app shows at the pinned commit with the data of the mock. It does not say how the change was made.

## What reached `main` since the pinned commit

Between `0403999c8` and `1cdf12a30` (looked at on 2026-12-26) two changes touched the web app: `#973` and `#978` raise two libraries for security (`domutils`, `jsdom`). Both are used by the tests, and the other changed files are two test files and the package lists. `#974` to `#977` and `#982` to `#987` and `#989` to `#992` are documents, workflows, one setting of the build and the ledger. `#968` and `#979` change the terminal client and its tests; `#979` also removes 88 texts that no part of the web app uses. `#949` raises a library the tests use. No view, text, colour or state of the mock changed, so there was no view to look at again, and every finding stands for the new `main` too.

`#981` aligned the design documents with the use cases and the engine, and `#992` changed two sentences in them. The findings cite the documents as they were at `0403999c8`: file names and line numbers are those of that commit. Every cited line and every quoted sentence was compared with the new documents by a script, and those that differ were read. No finding falls. Most differences are tables of texts that the design no longer repeats and links in the app's own texts instead. These changes matter to a finding:

| Changed in the design | Findings | What it means |
|---|---|---|
| The setup of the machine has eight steps: "Ecosystems" comes second, so Credentials and Providers are ⑥ and ⑦, Plans is ⑧ | WR2-020, WR2-176, WR2-181, WR2-182, WR2-207, WR2-210, WR2-274 | They stand with the new numbers. The app shows seven steps; the new one belongs to the kit (WR2-383). |
| A project's kit is part of its own settings, an epic's kit an optional side step of "Ready" | WR2-383 | It stands; the places it names for a project and an epic are now these. |
| In "What waits" the title of a decision leads the second line of its row (`#992`) | WR2-036 | It stands, and the design now names the repair for rows that read the same. |
| A decision of the machine has no chat | WR2-112 | For an epic's decision the reason is still missing. For the machine's, the grey button has nothing to offer any more. |
| With all places of an epic taken, "Next plan" offers to start one plan anyway instead of raising the number; a held plan names its cause | WR2-094, WR2-134 | They stand: with nothing to start, the button still has to say why. |
| The enrolment of a project also lists the hosts its build reached and the credential files found | WR2-155 | It stands: the build environment belongs to that step. |

What `#981` newly describes was not looked for in the app, since the walk list was made before it: the item for an outdated harness bundle, the diagram format, the holds for changed git metadata and for a protected path, and the message about ledger changes left in the checkout. The use cases changed on 2026-12-26 as well (`#291` of `plan-marshall-documentation`); this review did not compare them again.

## The old findings

| Old id | Verdict | What the picture shows | Picture | Finding |
|---|---|---|---|---|
| VA-01 | partly | The trail names lens, project, epic and plan by title. Left: What waits, Projects, Decisions and Reports start with the group instead of the lens. | `plan__1440__en__dark.png` | WR2-292 |
| VA-02 | partly | The top bar is one line, 68 px high. The trail in it is cut in mid letter with no sign. | `plan__390__en__dark.png` | WR2-038 |
| VA-03 | fixed | The long trail wraps to two lines; search and machine chip keep the right edge. | `plan__1024__en__dark.png` | - |
| VA-04 | fixed | By keyboard: the chip takes the focus with a visible ring, Enter copies the name and the app says "Copied". | `walk/chip-focus__1440__en__light.png` | - |
| VA-05 | fixed | The list column's ground runs to the end of the page. | `plan__1440__en__dark.png` | - |
| VA-06 | partly | Every match has its kind mark and no epic comes twice. "relay-docs-epic" still stands by its id, and the headings repeat. | `palette-results__1440__en__light.png` | WR2-051 |
| VA-07 | fixed | "No epic selected" with a sentence and the act "Open the epics". | `decomposition-lens__1440__en__light.png` | - |
| VA-08 | fixed | An unknown id now shows "There is no such decision" with a way back. A decision that was answered gets the same words, which is new. | `missing-decision__1440__en__light.png` | WR2-119 |
| VA-09 | partly | A missing plan offers "Back to the plans list". A missing epic and its decomposition still offer only "Try again". | `epic-legacy-ended__1440__en__light.png` | WR2-037 |
| VA-10 | fixed | Neutral card without red mark or Details; "Choose a project" stands inside the card. Only the wording is off (WR2-156). | `sources-git__1440__en__light.png` | - |
| VA-11 | partly | The project now says "No active work in this project." and its starts are grey. The same filter sentence without a filter stands on an epic without plans. | `epic-platform-setup__1440__en__light.png` | WR2-095 |
| VA-12 | fixed | One filled "Add a project"; no filter and no sort over the empty list. | `projects-empty__390__de__dark.png` | - |
| VA-13 | partly | Figures keep their unit and nothing is cut at 390. The three rows still break at three different places. | `plan-running__1440__en__light.png` | WR2-075 |
| VA-14 | partly | Chips are one line high and the acts stand in one row. The state sentence beside them is cut. | `plan-running__390__de__dark.png` | WR2-071 |
| VA-15 | partly | Rows have three lines instead of five, the page is shorter. The list is still about 320 px wide and the row falls apart. | `project__1440__en__light.png` | WR2-149 |
| VA-16 | fixed | The completion report opens beside the list as the design has it. | `report-0142__1440__en__light.png` | - |
| VA-17 | partly | The tables stand one below the other now, but words and figures still break inside the cells. | `report-0142__390__de__dark.png` | WR2-025 |
| VA-18 | fixed | Every project row is whole and the side job wraps instead of being cut. | `overview__390__de__dark.png` | - |
| VA-19 | partly | Part names no longer break. The phases now start far below the head of the column. | `task-running__1024__en__dark.png` | WR2-087 |
| VA-20 | partly | One line per unit and the acts in a menu now; the code is still cut. | `designer-ready__1440__en__light.png` | WR2-368 |
| VA-21 | partly | The id shows only where it differs from the title. On the phone state and reason still take lines of their own. | `epic__390__de__dark.png` | WR2-094 |
| VA-22 | still open | The path of a report still wraps in parts with wide gaps on the phone. | `reports__390__de__dark.png` | WR2-223 |
| VA-23 | partly | The tabs stand on one row now, but run out of the picture (WR2-048). The acts of the rows still stand at different places. | `settings-credentials__390__de__dark.png` | WR2-215 |
| VA-24 | fixed | The state dots stand one under the other in Running work and in the workstreams of the epic. | `overview__1440__en__light.png` | - |
| VA-25 | fixed | The menu is the last element at the right of every row. Rows still take two to four lines. | `overview__1024__en__light.png` | - |
| VA-26 | partly | The right slot names the act, no longer the title. Three rows "Drop the legacy endpoints" still look nearly alike. | `waits-running-work__1440__en__light.png` | WR2-036 |
| VA-27 | partly | The facts wrap now. Beside an opened decision the title is still cut at 1024. | `decision-q-007__1024__de__light.png` | WR2-106 |
| VA-28 | fixed | The report of a due cleanup leads to the job. | `report-0145__1440__en__light.png` | - |
| VA-29 | partly | Fits by wrapping, no "waiting", one left edge. Left over: wrapped lines with single underlines. | `project-setup-done__1440__en__light.png` | WR2-336 |
| VA-30 | partly | The onboarding run and the plan start have one card now. Adopting an epic still draws boxes inside the card. | `start-epic-adopt__1440__en__light.png` | WR2-341 |
| VA-31 | partly | One row of acts now. What "Continue" does beside "Record the identity" is still not clear. | `project-onboarding-run__1440__en__light.png` | WR2-154 |
| VA-32 | partly | All steps are named and Chat is a button. In the choice between sources and a recipe a lone "⋯" is all the foot holds. | `start-project__1440__en__light.png` | WR2-337 |
| VA-33 | partly | The page has a title now; the lines of its head still touch each other. | `cleanup-idle__390__de__dark.png` | WR2-231 |
| VA-34 | fixed | No aspect carries a number any more, on Setup and on Credentials. | `settings-setup__1440__en__light.png` | - |
| VA-35 | fixed | Both acts share one row and end at the page's edge; on This browser each word stands once (settings-browser__1440__en__light.png). | `settings-retention__1440__en__light.png` | - |
| VA-36 | fixed | The three selects have one width, the origins stand in one column. | `plan-settings__1440__en__light.png` | - |
| VA-37 | fixed | The hint is small and grey; "All projects (by name)" has its space. | `projects__1440__en__light.png` | - |
| VA-38 | fixed | Only icon and dot are red; card and sentence are neutral. | `decomposition__1440__en__light.png` | - |
| VA-39 | fixed | The paths after "Surface" and "Depends on" stand in the app's mono face, the same as the machine chip. The other places were not looked at. | `decomposition__1440__en__light.png` | - |
| VA-40 | partly | The count of unread reports is neutral. The done lines on Access and Retention are violet; no picture shows the marker "this one". | `missing-report__1440__en__light.png` | WR2-290 |
| VA-41 | partly | No frame on load in Credentials and in the dialog for a new token. The title of a report still has one. | `report-0142__1440__en__light.png` | WR2-385 |
| VA-42 | fixed | File paths have the normal text colour; only the tag is amber. | `start-showroom__1440__en__light.png` | - |
| VA-43 | fixed | "In my own words" is an outlined button, all labels are in sentence case. | `decision-q-007__1440__en__light.png` | - |
| VA-44 | partly | The client's own words are German; the runtime's sentences are still English, now with "Von der Runtime:" before them in the settings. | `settings-setup__390__de__dark.png` | WR2-179 |
| VA-45 | partly | Both forms still stand side by side. README.adoc:337 asks for the du imperative, texts-and-languages.adoc:91 and 97 for the infinitive. | `onb-roles-reconfigure__390__de__dark.png` | WR2-200 |
| VA-46 | partly | Retention has a statement as heading now; "How should documents be taken into a plan?" is still a question. | `settings-setup__1440__en__light.png` | WR2-352 |
| VA-47 | fixed | "Entscheidungen" stands whole in the bottom bar; other pictures show "Alongside" and "last used 2 months ago". | `waits__390__de__dark.png` | - |
| VA-48 | fixed | `/` puts the focus in the filter of Running work, Projects, Decisions and Reports, and opens the search where there is no filter. | `walk/focus-lost-plan-opened__1440__en__light.png` | - |
| VA-49 | fixed | After Enter on a match the focus is on the heading of the opened plan. Opening from a list still loses it. | `walk/find-focus__1440__en__light.png` | WR2-265 |
| VA-50 | fixed | The first Tab shows "Skip to main content"; Enter moves on into the page. | `walk/skip-link__1440__en__light.png` | - |
| VA-51 | partly | Single keys can be switched off in the settings of this browser. The keys for the columns work in Reports only. | `settings-browser__1440__en__light.png` | WR2-268 |
| VA-52 | fixed | Rows of running work, side jobs, tasks and outline have rules between them. | `overview__1024__en__light.png` | - |
| VA-53 | overtaken by a decision | The operator settled that lists are separated by structure; the rules are there and thin. | `overview__1440__en__light.png` | - |
| VA-54 | partly | A page of its own with the command and a copy button; the state is still drawn as a filled button, who and when are missing. | `system-stopped__1440__en__light.png` | WR2-241 |
| VA-55 | partly | The banners are quiet now; what is left still stands twice in the line. | `system-draining__1440__en__light.png` | WR2-238 |
| VA-56 | partly | The pairing page has the task first and the choices after it. The pages before onboarding and of an ended pairing still start with the choices. | `pair__390__de__dark.png` | WR2-040 |
| DE-01 | partly | Entry, node and a call with "Open" are drawn. The transitions are not: the page says that they come once the runtime sends them, so nothing is left for the app. No finding, because the page gives the reason itself. | `designer-validated__1440__en__light.png` | - |
| DE-02 | not judged | Phases stand as linked boxes with Flow and Outline, a repeated one reads "×2". The mock serves no process with a branch, so its lines could not be seen. | `plan-loopback__1440__en__light.png` | - |
| DE-03 | partly | "—" until Validate is pressed, still; a text that does not parse is said now. | `designer-outline__1440__en__light.png` | WR2-245 |
| DE-04 | fixed | Process section in the project, list in the machine settings and link in the head of a plan are there. | `project-setup__1440__en__light__part2.png` | - |
| DE-05 | partly | The six phases are shown as a plan shows them; the project is not named and cannot be chosen. | `designer-composed__1440__en__light.png` | WR2-257 |
| DE-06 | fixed | At 390 px the result stands under the tabs, above the text and clear of the bottom bar. | `walk/designer-validated-phone__390__en__light.png` | - |
| DE-07 | fixed | Four tabs: Eingabe, Text, Ablauf, Details. | `designer-ready__390__de__dark.png` | - |
| DE-08 | fixed | Lines do not wrap; every number stands beside its line. | `designer-ready__390__de__dark.png` | - |
| DE-09 | not judged | The faulty line has a mark. A fault inside a drawn state could not be shown: the mock called a text with an unknown target valid. | `walk/designer-fault-in-state__1440__en__light.png` | - |
| DE-10 | fixed | Tried: the line "Valid: the runtime would load it." is marked as a status, so that a screen reader can announce it. None was used. | `designer-validated__1440__en__light.png` | - |
| DE-11 | fixed | Tried: after "Close" the focus is on "Details" again, which says whether it is open. | `walk/designer-composed-open__1440__en__light.png` | - |
| DE-12 | fixed | Tried: "Insert" puts the block where the cursor stands in the text. | - | - |
| DE-13 | fixed | Tried: "Compare" validates the unit again before it shows the difference. | - | - |
| DE-14 | fixed | Tried: the dialog names the unit of the text and says "not as landing.pull-request". | `walk/designer-other-name__1440__en__light.png` | - |
| DE-15 | fixed | Groups axis variants, recipes, compiled only, each with a count, and "A new recipe". | `designer-ready__1440__en__light.png` | - |
| DE-16 | fixed | The group is titled "links" and a search stands above the list. | `walk/block-chosen__1440__en__light.png` | - |
| DE-17 | fixed | "No building blocks are installed." and no search field. | `designer-blocks-empty__1440__en__light.png` | - |
| DE-18 | fixed | Tried: a chosen state is marked as the current one, and the focus stays on it. | - | - |
| DE-19 | fixed | Tried: the text is the 8th stop, counted from the choice of the projects. The first assessment counted 25 stops before it. | - | - |
| DE-20 | fixed | The header fields have the tab About; the structure is on the first screen. | `designer-about__1440__en__light.png` | - |
| DE-21 | fixed | Tried: "Your draft from today 01:31 is back." stands in grey, no longer in red. | `walk/designer-draft-restored__1440__en__light.png` | - |
| DE-22 | fixed | "composed against this machine's projects". | `designer-validated__1440__en__light.png` | - |
| DE-23 | partly | The reason "Validate first." is in the text of the page but not to be seen beside the grey button. | `designer-ready__1440__en__light.png` | WR2-111 |
| DE-24 | fixed | No Place, Remove or Add on the phone; Validate stays. | `designer-ready__390__de__dark.png` | - |
| DE-25 | fixed | Each entry has its description line now. A field with an error of its own was not seen. | `designer-about__1440__en__light.png` | - |
| DE-26 | fixed | Epic has its own icon in the list. | `designer-ready__1440__en__light.png` | - |
| DE-27 | fixed | The choice reads "this machine's projects", the head names "this machine's copy". | `designer-ready__1440__en__light.png` | - |
| DE-28 | fixed | Tried: the regions are named "Units, building blocks and about", "Text" and "Structure". | - | - |
| DE-29 | fixed | One closed line with Details. | `designer-validated__1440__en__light.png` | - |
| DE-30 | fixed | Tokens and change are folded; the tabs and the start of Process stand on the first screen at about 470 px. | `plan__390__en__light.png` | - |
| DE-31 | fixed | A nested part opens one step down, with "Back to Fix Relay Transport" above it. | `walk/seen-jump-to-now__1440__en__light.png` | - |
| DE-32 | fixed | The running node has a blue edge, the selected one the violet frame. | `plan-nested-3-deep__1440__en__light.png` | - |
| DE-33 | not visible in the app | A matter of the mock. Its states now show what they are for: designer-blocks-empty, designer-place-no-project. | - | - |
| G8 (390 px) | partly | Project and start pages stay inside the window at 390 German. Only long file paths run over the card and are cut. | `source-local-panel__390__de__dark.png` | WR2-160 |
| G8 (names of the project list) | fixed | Names in the list beside a project stand in full on their own line; "Alle Projekte (nach Name)" has its space. | `project__1440__de__dark.png` | - |
| G8 item: unit code cut at 1024 | partly | Ends in "…" instead of a hard cut, at 1440 too; the full code stands nowhere in the list. | `designer-ready__1440__en__light.png` | WR2-368 |
| OD 16/18/23 | still open | The Settings tabs run out of the picture at 390 with no sign that two more follow. | `settings-access__390__de__light.png` | WR2-048 |
| PLAN-243 D6 | partly | The project list is shown on the phone now, but stacked above the opened project in one page. | `overview__390__de__dark.png` | WR2-077 |
| PLAN-259 (the explorer's ended list) | partly | Seen at four widths, both languages and themes: readable, but on the phone the columns break inside a word. | `project-ended__390__de__dark.png` | WR2-342 |
| PLAN-259 rendered checks (plan tree) | still open | The tree is readable at 1440. On the phone mark, word and name of one row fall on different lines. | `plan-phase-execute__390__de__dark.png` | WR2-083 |
| PLAN-259 rendered checks (rail) | still open | The collapsed 64 px rail cuts the labels of the three theme rows: "Syste", "Dunk". | `rail-collapsed__768__de__dark.png` | WR2-049 |
| PLAN-260 ended chat | partly | No longer inside the panel, but it takes the place of the ended plan instead of standing beside it. | `chat-ended__1440__en__light.png` | WR2-001, WR2-135 |
| UX-P-03 | overtaken by a decision | The operator settled that Running work stays without the shared template; nothing to see on a picture. | - | - |
| UX-P-08 | fixed | "There is no such project" with a sentence and "All projects" stands beside the list. | `missing-project__1440__en__light.png` | - |
| VD-V-10, T1-T5 | not judged | They wait for a person who has not seen the app; pictures cannot answer them. | - | - |
| epic UX-P-03 (the onboarding on the wizard template) | still open | A person sees its effects: two steps marked at once, two lines above the acts, a tall head on the phone. | `change-roles__1024__de__light.png` | WR2-181 |
| epic: VoiceInput built nowhere (old OD 25) | overtaken by a decision | Dictation landed with #965; the hint of the system is there, the button needs an allowed method and is not pictured. | `chat-new__1440__en__light.png` | - |

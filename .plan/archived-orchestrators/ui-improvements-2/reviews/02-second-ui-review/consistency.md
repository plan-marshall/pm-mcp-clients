# Consistency across the views

The same thing compared at every place it occurs. The words, acts, states, headings and times of 379 rows were collected by a script at 1440 px in English and German (`scripts/consist.mjs`, `metrics/consist.json`) and compared by machine and by eye. A line with a finding id differs in a way that costs a person something; a line without one was looked at and is alike, or differs for a reason that is named.

## Objects

### Plan

| View | Named by | Beside the name | Finding |
|---|---|---|---|
| Running work, by plan | icon, word "plan", title | what is off track, phase, tasks, one time, pull request, state, "in {epic}" | WR2-067, WR2-079 |
| Running work, by epic | the same without the epic | the same | |
| List column beside an object | icon, title | state, tasks as "2/3" | WR2-069, WR2-086 |
| Head of the plan | icon, word, title, id as a chip | pull request, phase, state sentence, acts | WR2-071, WR2-008 |
| What waits | icon, title | reason, path, since when, what it blocks, act | WR2-035, WR2-036 |
| Epic, by workstream | title, id | state, reason | WR2-093, WR2-094 |
| Project | icon, word, title | reason, state | WR2-151 |
| Ended work | icon, word, id as title | outcome, pull request, date, report | WR2-003, WR2-064 |
| Reports | outcome first, the plan at the end of the path | read or unread, date | WR2-222 |
| Cleanup | id as title | outcome, end, size | WR2-233 |

Ended plans carry their id where running ones carry a title. The mock serves the id as the title for most of them, so this is a remark and no finding.

### Epic

| View | Named by | Beside the name | Finding |
|---|---|---|---|
| Running work, by epic | icon, word "epic", title | "1 running · 3 staged" | WR2-066 |
| List column | icon, title | nothing | WR2-080 |
| Head of the epic | icon, word, title, id | state, "Automatic", how many at once, next plan | WR2-308, WR2-309 |
| What waits | icon, title | reason, project, since when | WR2-036 |
| Decomposition | id instead of the title | "draft", checks | WR2-098 |
| Project | icon, word, title | "1 plan" | |

### Project

| View | Named by | Beside the name | Finding |
|---|---|---|---|
| Running work | icon, short name | reason, counts, time | WR2-004 |
| Projects | icon, full name with the owner | counts, time, reason, state, address | WR2-147, WR2-149 |
| What waits, decisions, reports | short name, as part of the path | | WR2-106 |
| Designer, target of a unit | full name with the owner, all alike | | WR2-249 |

"pm-mcp-clients" and "plan-marshall/pm-mcp-clients" are the same project. The long form stands where projects are chosen, the short one where work is shown.

### Decision

| View | Named by | Beside the name | Finding |
|---|---|---|---|
| Decisions, list | title of the question | subject, phase, role, path, what it blocks, since when | WR2-106, WR2-320 |
| Decision, opened | title of the question | votes, evidence, options | WR2-108, WR2-109 |
| What waits | title of the plan, or the word "decision" | reason only for a waiver | WR2-036 |
| Chat | "Q-007", twice | | WR2-325 |
| Completion report | "Q-011" with the question | who, where; the answer is missing | WR2-024 |
| Reports | "Q-009 was answered on the iPad" | leads to the plain list | WR2-226 |
| Search | title, without the project's tile | | WR2-301 |

### Report

| View | Named by | Beside the name | Finding |
|---|---|---|---|
| Reports | subject | read or unread, date, path | WR2-023, WR2-222 |
| Ended work | "Completion report" | | |
| Head of an ended plan | "Show the details" | | WR2-085 |
| Completion report, opened | title of the plan in a box | outcome | WR2-362 |

### Worker

| View | Named by | Beside the name | Finding |
|---|---|---|---|
| Process of a plan | "implement · claude sonnet · attempt 1" | state, time | WR2-379, WR2-083 |
| Task | "implement" | "claude sonnet", attempt, time, tokens | |
| System | "implementer" | harness, model and state in columns, current item | WR2-027 |
| Completion report | "implementer" | "claude:sonnet-5.5 · medium", tokens | WR2-379, WR2-025 |

## States

| State | Where and how | Finding |
|---|---|---|
| waiting for you | amber in lists, in heads and on the epic; grey in the list column; blue on the project page | WR2-069, WR2-151 |
| paused | amber in the list column, grey in Running work and in heads, blue on the project page | WR2-069, WR2-151 |
| running | blue in every view | |
| pausing | is shown as "running" | WR2-008 |
| held | "waits: held" on the epic, "waits: overlap" there too, "! held" in What waits; nothing in the head of the plan | WR2-121 |
| off track | amber dot beside the dot of the state | WR2-078 |
| failed, landing failed | red in every view | |
| cancelled, abandoned | red like a failure | WR2-064 |
| ended | grey; red for a failed plan, with the same word | WR2-229 |
| staged | grey; in German two words | WR2-092 |
| ready, setup open, released (project) | green, amber, grey in every view | |
| done, planned, not taken (part of a plan) | full, empty, empty circle | WR2-101 |

## Numbers

| Number | Where and how | Finding |
|---|---|---|
| Tokens | "≥ 412 k", "≥ 3.86 M" with in and out behind it; alike on plan, epic, System and report | WR2-360 |
| Sizes | "84 MB", "1.9 GB"; in German with a point, tokens with a comma | WR2-263 |
| Tasks | "2 of 3 tasks" in rows, "2/3" in the list column, "task 3 of 3" in the head | |
| What waits | 18 in the rail and in the title of the browser tab | |
| Jobs and locks | the count beside "Jobs" is the count of locks | WR2-240 |
| Raw parts of a phase | "NaN M" | WR2-224 |

"2 of 3 tasks" counts what is done and "task 3 of 3" what runs: both are right, and nothing says which is which.

## Time

| Form | Where | Finding |
|---|---|---|
| "2 months ago" | projects, ended work, reports, devices | WR2-359 |
| "16 Oct, 16:02" | decisions, What waits, consents | |
| "12 Sep" and "20 Sept" | cleanup and settings; the first is served as text by the mock | |
| "2 min", "2 h 10 min", "70 d 6 h" | parts, heads, rows of Running work | WR2-067 |
| "16:02:11", "as of 12:00:00" | activity of a task; what the planning role knows | WR2-328 |
| "2026-10-16T16:30:00Z" | page of an ended pairing | WR2-056 |
| "today 03:00", "tomorrow 03:00" | cleanup, in German too; served as text by the mock | WR2-230 |

## Acts and the order of buttons

| Act | Where and how | Finding |
|---|---|---|
| Main act of a head | filled, one per head; on the phone the first act is filled even when it is not the main one | WR2-070, WR2-070 |
| Pause, Chat | "Pause", "Chat" on a running plan, the other way round on a waiting one | WR2-377 |
| Way out of a confirmation | first in all 15 confirmations looked at, but with four names: "Keep it", "Keep it running", "Cancel", "Back" | WR2-167, WR2-244 |
| Close | first in settings and reviews, last in the dialogs of a hold | WR2-378 |
| End of a plan | "Cancel" in the menus, "End the plan…" and "Abort the plan…" in a hold | WR2-082, WR2-125 |
| Acts that ask first | with "…" for most; without it "Abandon", "Cancel run", "Delete 3 plans" | WR2-150, WR2-141, WR2-232 |
| Setup | button and tab on one page | WR2-334 |

## Icons

| Thing | Where and how | Finding |
|---|---|---|
| Plan, epic, project | one icon each in lists, heads, trail and search | |
| Plan and epic in ended work on the phone | no icon | WR2-342 |
| Decision | a diamond; in What waits the icon of the plan instead | WR2-036 |
| Attention | "!" with a word in every list | |
| Failure of a read | red cross; missing on System in dark | WR2-374 |
| Kinds of what cleanup deletes | plan and epic have an icon, logs, reports and projects have none | WR2-233 |

## Headings

| Heading | Where | Finding |
|---|---|---|
| Title of a page | 28 px on most pages; 18 px on What waits and in the designer; 22 px on decisions and in the decomposition; 26 px when work is started; weight 600 and 700 | WR2-291 |
| Title above the page's own name | "System" above "Cleanup" | WR2-231 |
| The page's own title is missing | start of a plan or an epic, where it stands in the top bar only; Running work shows the project's name instead | WR2-157 |
| Title in the browser tab | the name of the page or the object, with the count of what waits before it when something waits | |

## Empty texts

| Where | Text | Finding |
|---|---|---|
| What waits | "Nothing waits for you." | |
| Decisions | "No open decisions. Running plans will ask when a decision is needed." The only one that says what belongs there | |
| Running work of a project | "Nothing runs in this project right now." and "No active work in this project." | WR2-068 |
| Ended work | "Nothing in plan-marshall has ended yet." | WR2-068 |
| Projects | "No project is enrolled yet. + add a project starts one." | WR2-333 |
| Reports | "Nothing new" | |
| Cleanup | "Nothing is due. The next check is tomorrow 03:00.", "Nothing is kept for good." | WR2-234 |
| A filter without a match | "Nothing matches the filter.", "No matches", "No projects match 'zzzz'." | WR2-095 |
| Activity | "No activity entries yet.", "No activity recorded" | WR2-315 |
| Structure in the designer | "—" | WR2-245 |

## Error texts

| Case | Text | Finding |
|---|---|---|
| The server fails | "The runtime refused the request", "Update the client and try again" on every list and object | WR2-062 |
| The settings cannot be read | "No aspect is recorded yet." | WR2-021 |
| Search fails | only "Try again" | WR2-061 |
| The runtime does not answer | "plan-marshall is not reachable on this machine" with the command | WR2-042 |
| The stream is cut | "The event stream is offline" | WR2-063 |
| The object does not exist | four texts for plan, epic, project, decision; a fifth for a report | WR2-037, WR2-044 |
| The address does not exist | "404", "Not Found" | WR2-034 |

## One word for two things

| English | Stands for | Finding |
|---|---|---|
| Cancel | closing a dialog, and ending a plan or an epic for good | WR2-082 |
| Keep it running | closing the question, although a stop that was already asked for goes on | WR2-244 |
| Start | starting a plan, and resuming a paused one | WR2-008 |
| Continue | going on to the next step, and resuming a setup that was left | WR2-154 |
| Setup | the setup of a project, the first tab of Settings, a reason in What waits | WR2-334 |
| Default | the default harness, a value nobody chose, the name of an aspect | WR2-185, WR2-210 |
| Details | the technical words behind an error, a part of cleanup, the result of a validation | WR2-085 |
| held | a plan that must wait, a lock in use | WR2-123 |
| Edit | changing a finding, and asking for a change of a plan | WR2-009 |

| German | Stands for | Finding |
|---|---|---|
| Abbrechen | closing a dialog, and in the title abandoning the entry | WR2-012 |
| Starte den Plan | "Start the plan" and "Start" of a paused plan | WR2-008 |
| Aufräumen | the page, the act and the reason | WR2-282 |
| Details | "Details" and "About" | |
| angehalten | paused by a person, and held up by something else in the same list as "aufgehalten" | WR2-092, WR2-123 |

## Controls under the pointer and the keys

The kinds of control were pictured at rest, under the pointer, with the focus, pressed and, where it exists, disabled (`control-*`, 430 pictures), and looked at on two sheets at 1440 px in light and dark.

| State | What is seen |
|---|---|
| Pointer | Buttons, tabs, rows, entries of the rail and boxes to tick change their ground or their text. A list to choose from and a chosen switch do not change. |
| Focus | A violet frame on every kind, in both themes. A row and the link in it are framed both at once. |
| Pressed | Mostly the same as under the pointer; boxes and round marks change their colour once more. |
| Disabled | Grey. Where the reason is missing beside it, it is a finding (WR2-111, WR2-112). |

## Two words for one thing

| Thing | English words | Finding |
|---|---|---|
| the search | "Search", "find", "command palette" | WR2-052 |
| the place where units are made | "Process Designer", "Process designer", "Design process", "Design a unit" | WR2-286, WR2-072 |
| setting up a project | "setup", "onboarding" | WR2-344 |
| the reviews of an epic | "Triage", "Findings review", "Review" | |
| the last aspect of the machine | "Defaults", "Plans" | WR2-210 |
| the harnesses | "Claude", "Claude Code"; "Opencode", "OpenCode" | WR2-196 |
| the completion report | "Completion report", "Show the details" | WR2-085 |
| a role | "implement", "implementer" | WR2-379 |
| the terminal client | "terminal", "console", "terminal client" | |

| Thing | German words | Finding |
|---|---|---|
| Accept | "Nimm sie an", "Annehmen" | WR2-312 |
| Reject | "Lehne sie ab", "Ablehnen" | WR2-312 |
| Change | "Ändere", "Ändern" | WR2-200 |
| Continue | "Setze fort", "Weiter" | WR2-312 |
| Decide | "Entscheide", "Entscheiden" | WR2-312 |
| Close | "Schließen", "Schließe die Einstellungen" | WR2-312 |
| Verify this harness | "Prüfe diesen Harness", "Diesen Harness prüfen" | WR2-200 |
| staged | "vorgemerkt", "vorgesehen" | WR2-092 |
| provider | "Provider", "Anbieter" | WR2-200 |
| a project no longer enrolled | "ausgetragen", "nicht mehr registriert" | WR2-167 |
| hold | "Sperre", "Hemmnis", "aufgehalten" | WR2-123 |

The German pairs were found by comparing the same button in both languages: 10 of 436 English acts have more than one German form. Which form is right is a question for the operator (`clusters.md`), because two design documents contradict each other.

# Tasks, keys, change and hard content

## How the walk was done

By hand with Claude in Chrome at the pinned commit, in English and the light theme, on the mock runtime. The Chrome window could not be made wider than 500 px, so the app ran in a frame of 1440 × 900 (or 390 × 740) that was scaled to fit; clicks and keys went to that frame. Every act was compared with what the runtime received (`GET /mock/acts`).

Some checks were scripted with a second Chrome (Playwright, real key presses and clicks) and not done by hand. They are marked **(script)**: the counting of tab stops, all keyboard runs but the answer to a question, most tasks at 390 px, the kinds of source, two tabs, leaving forms, Back in fourteen places, failures and slow answers, and the hard content. The scripts lie in the screenshot folder under `scripts/`.

A step is one click, tap or key that a person has to choose. Typing a text counts as one step. The keyboard numbers count every key from the top of the page to the end of the task, Tab included, so most of them are the way to the act and not the act. "Dead end" means a place without a way on.

## The tasks

| Task | Mouse, 1440 px | Keyboard, 1440 px | 390 px | Result |
|---|---|---|---|---|
| See what waits | 0 steps: it is the first page. | 0 | 0 | Works. Each row leads to its place. |
| See what runs | 1 step: Running work | `g` `2`, 2 keys | 1 tap | Works. |
| Answer a question | 3 steps, 1 decision: Decisions, the row, Decide | 4 keys from the row: Enter, Tab, Tab, Enter; the next question opens with the focus on its heading | 3 taps and 1 swipe | Works. A double click sends one answer. A choice that cannot be undone has nothing chosen beforehand, but it is sent without a question (WR2-387). |
| Take a decision in parts | 5 steps, 3 decisions: a choice in each of three parts, part 1 changed, Decide | 42 keys **(script)** | 2 taps and 3 swipes | Works. Changing part 1 opens part 2 again and "Decide" waits. The choices survive a change of language. |
| Clear a hold | 2 steps: Unblock, Retry now | 24 keys; the dialog takes the focus **(script)** | 2 taps | Works. "fix-relay goes on" is said beside the acts, which jump (WR2-277). |
| Read a report and mark it | 2 steps: Reports, Show the details; opening it marks it as read | 24 keys, the focus lands on the heading **(script)** | 4 taps through "More" | Works. "Mark all shown read" with a filter marks only what is shown. Back skips the list (WR2-267). |
| Start a plan | 6 steps, 2 decisions: Add a plan, Start from sources, text, Add, Continue, Start the plan | 38 keys **(script)** | 6 taps | Works. A double click on "Start the plan" creates one plan. The focus is lost after every step (WR2-265). |
| Start an epic | 7 steps, 2 decisions: Add an epic, Add a source, Issue, its number, Continue, Start the epic, Decomposition | 77 keys **(script)** | 6 taps **(script)** | Works. The page after it shows an error for the new epic, because the mock has no decomposition for it. |
| Pause | 2 steps, 1 decision (when): Pause, Pause the plan | 29 keys, 2 of them presses **(script)** | 2 taps **(script)** | Works. The page goes on saying "running" (WR2-008). |
| Resume | 1 step: Start | 25 keys; the focus is lost at the end (WR2-265) **(script)** | 1 tap **(script)** | Works, without a message. |
| End a plan | 4 steps, 1 decision and a reason: More, Cancel, the reason, Cancel the plan | 9 keys from "More"; arrows move, Escape returns to "More" **(script)** | 4 steps **(script)** | The runtime ends the plan. The page does not say so (WR2-266). |
| Follow a plan to a task and its activity | 2 steps: the plan, the task | 48 keys; the focus is lost twice (WR2-265) **(script)** | 2 taps **(script)** | Works. New lines arrive while one looks. |
| Chat with the planning role | 4 steps: Chat, text, Enter, Accept | 28 keys; Escape hides the chat, the focus returns **(script)** | 4 steps **(script)** | The reply stands below the window at both sizes (WR2-032). The proposal is accepted with one act. |
| Dictate | the hint "Dictate with your system: Fn Fn" | - | - | **Mock limit:** the mock offers no speech method in a chat, and a recording needs a microphone. The setup of the methods is pictured. |
| Find something | 2 steps: Search, text, first match | 3 keys: ⌘K, text, Enter | 2 taps and a text **(script)** | Works. The focus lands on the heading. |
| Enrol a project | 3 steps to step 2 of 10: Add a project, the path, Start the setup | 20 keys; Enter in the path does nothing (WR2-380) **(script)** | 3 taps **(script)** | Stops: "Continue" on step 2 returns the page to step 1 (WR2-030). **Mock limit:** the mock serves no step 3 to 10. |
| Onboard the machine, every step | 16 acts, 1 typed value: one or two a step, from Begin to Continue | about 350 keys in all, 8 to 18 a step; each new heading takes the focus **(script)** | 15 acts, 13 steps with one tap each **(script)** | Works to the end page. The steps that work by themselves were moved on by the mock's own switch. |
| Change a value of the machine | 3 steps: Settings, Retention, value and Save | 26 keys; ⌘Enter saves **(script)** | 3 steps **(script)** | Works, "Saved" is told twice (WR2-290). |
| Change a value of a plan | 4 steps: More, Plan settings, the value, Save | 40 keys; the dialog takes the focus **(script)** | 4 steps **(script)** | Works. Escape closes the changed form without a question (WR2-033). |
| Change a value of a project | 3 steps: Projects, the project, the tab "Setup" | 65 stops lie before the tab (WR2-268) **(script)** | 1 tap to the tab "Setup" **(script)** | **Mock limit:** the settings of a project are refused by the mock. The page says so twice (WR2-152). |
| Clean up | 4 steps, 1 decision: System, Review, Delete, the confirmation | 33 keys **(script)**; the focus is lost at the end (WR2-265) | 2 taps from the page **(script)** | Works. The sum follows the boxes; it asks before it deletes. |
| Pair a device | 2 steps: the code, Enter | the same 2 steps | 2 steps **(script)** | Works. A wrong code is refused with the reason and a way on. |
| Revoke a device | 5 steps, 1 decision: Settings, Access, More, Revoke, Revoke it | 32 keys; Escape leaves the question, the focus returns to "More" **(script)** | 4 taps to the question **(script)** | Works. The mock then signs out this browser too, which is the mock's doing. |
| Use the designer | 6 steps, 2 decisions: edit, Validate, Place, where, Compare, Place | 44 keys to Validate; Tab leaves the text to "Flow" **(script)** | opens; the acts for placing are not offered on the phone, as designed | Works. The result names the file, the person and the check value. |

No task has a dead end with the mouse but enrolling a project (WR2-030).

### Each kind of source (script)

| Source | Plan | Epic | Result |
|---|---|---|---|
| Description | yes | yes | Added, can be removed. The typed text disappears from the page when another source is added before it (WR2-033). |
| Issue | yes | yes | Fetched and shown with its title. An empty field gets a wrong reason (WR2-269). |
| Documents | yes | yes | Its own list of the files in the checkout or the home directory. |
| Lesson | yes | not offered | List to choose from. |
| Local changes | yes | not offered | Shows the changed files. |
| Pull request | yes | not offered | Shows "untrusted" and the changed files before "Continue". Its number is sent as an issue (WR2-271). |
| Recipe | yes, as a choice of its own | not offered | Greyed out with its reason where a project has none. |

## The keyboard

| Check | Result |
|---|---|
| Order | Fourteen views at 1440 and 390 px **(script)**: no jump upwards. The list comes before the detail, so a project's first tab is the 66th stop. |
| Visible focus | 538 stops compared with and without focus, in light and dark **(script)**: every one can be seen, but for those behind the bottom bar at 390 px (WR2-270). |
| Skip link | The first Tab shows "Skip to main content"; it works. |
| Escape | Closes dialogs, menus, find, help and the chat; the focus returns to the act that opened them. |
| Focus after opening | Decisions, report details, the machine setup and find put it on the heading. Plans, tasks, projects, the start of work and `g` with a number do not (WR2-265). |
| Keys the help lists | `g` `1` to `g` `8`, `/`, `?`, ⌘K, `c` on Projects, Alt+O on a plan and the arrows in tabs and menus work at 1440, 1024 and 390 px. `[`, `]` and Ctrl with the arrows work in Reports only (WR2-268). |

## Change under the eye

| What | Result |
|---|---|
| An event arrives (`/mock/broadcast`) | Work that ended and a changed decision make the lists read again; activity and a task off its track make the plan read again; a new report brings its line above the view. Nothing jumps and no text is lost. |
| A refused act | A red line beside the acts, with a next step. The acts move when it appears (WR2-277). |
| The server fails (503) | Told as a refusal, with "Update the client and try again" (WR2-062). |
| The connection is cut during an act | A page of its own: "plan-marshall is not reachable on this machine", with the command to start it. It returns on its own. |
| A chat message is not sent (`/mock/inject` `http_error`) | "Not sent", with "Try again" and "Edit the message". The text stays. |
| A reply is lost (`lost`) | "The reply was lost: {reason}": the name of a field instead of the reason (WR2-136). |
| A reply is too long (`too_long`) | Said, with the size; the text so far stays. |
| The live connection drops (`/mock/stream/drop`) | Nothing for 18 seconds, as designed, then "The event stream is offline". |
| It returns (`/mock/stream/restore`) | The app does not notice within 35 seconds; "Try again" works at once (WR2-276). |
| A slow answer (4 seconds) | The act is grey, and nothing says that it is on its way (WR2-381). |
| Two tabs | Decisions, reports, the machine setup and a stop of the runtime follow in the other tab. An answered decision says by whom; the setup does not (WR2-273). |
| Back and Forward | Right in Decisions, Running work, What waits and Projects. Opening a report leaves no step (WR2-267). |
| Reload in the middle of a form | The chat and the designer keep their text. The description of new work, a note and a changed setting are lost (WR2-033, WR2-022). |
| Double click on an act | One request each for Decide, Start the plan and Pause. |
| Language and theme in the middle of a task | The choices of a decision stay. |

## Hard content

| What | Result |
|---|---|
| Very long names | A description of one word of 204 letters breaks inside its card at 1440 px. The id takes all 204 letters without a word about it. At 390 px this was not measured. |
| Many rows | 20 running plans, a long list of work and 25 items in the cleanup: no view gets wider than the window. |
| None and one | Every list has a sentence for "none"; the rows are in coverage.md. |
| Zoom 200 % (720 × 450) | Fourteen views: nothing is cut at the side, 381 of 450 px stay for the content. |
| Zoom 400 % (320 × 256) | System is 27 px wider than the window, and words of the trail are cut in the middle (WR2-038). The bars leave 187 of 256 px for the content. |
| Reduced motion | No animation runs on a plan, in Running work and in the machine setup. |

## Console and failed requests

No page threw an error in any run of the walk. The failed requests were these:

| Request | Explanation |
|---|---|
| 404 for `/projects`, `/decisions`, `/plans/{id}/process` and `/epics/{id}/decomposition` | The scenario in use does not serve them. Mock limit. |
| 503 for `/events` | The dropped connection of the test above. |
| 409 and 503 for acts | The refusals of the tests above. |

# Tasks, keys, change and hard content

## How the walk was done

Every task was typed key by key into the client at the pinned commit, through the project's own terminal harness, against the mock runtime, at 80 × 24 in English. A walk is one start of the client and a list of keys; the screen was kept after each key. 1,404 walks were made; [coverage.md](coverage.md) counts them by group. No terminal application was driven and nothing of the environment was removed by hand.

- **Step**: one single key, or one typed line with its Enter.
- **Keys**: every key press of the task, letters of a typed command included. A command completed with Tab needs fewer.
- **Decisions**: choices between ways that lead to different results. "Continue" is none.
- **Lines read**: the lines that were new on the screen from the first key to the last.
- **First review**: steps / decisions / lines of its Task Paths. It counted Enter behind a typed command sometimes apart and sometimes not, so a difference of one step is no change.
- **Web app**: steps with the mouse and keys with the keyboard, from the second review of the web app (`WR2`), which counts every Tab on the way.

## The tasks

| Task | The way | Steps | Keys | Decisions | Lines read | First review | Web app | Result |
|---|---|---|---|---|---|---|---|---|
| See what waits | `needs` | 1 | 6 | 0 | 21 | 2 / 0 / 18 | 0 steps, 0 keys | Works. The list ends with "answer <n> acts on line n", and `answer 4` is refused: line 4 is a hold CR2-293. |
| See what runs | `plans`, Tab | 2 | 7 | 0 | 17 | 20, or 2 with `status` | 1 step, 2 keys | Works. The running work has a band of its own now, and Tab reaches it. |
| Answer a question | `answer Q-007`, `2` | 2 | 15 | 1 | 15 | 3 / 1 / 11 | 3 steps, 4 keys | Works. |
| The same from the overview | `1`, Enter, `j`, Enter, `2` | 5 | 6 | 1 | 24 | not counted | - | Works, and comes back to the overview. |
| Take a decision in parts | `answer Q-012`, `1`, `1`, `1`, Enter | 5 | 20 | 3 | about 40 | 6 / 4 / 20 | 5 steps, 42 keys | Works. The walk also went back with `b` and changed part 1 (7 steps, 24 keys). |
| Clear a hold | `needs`, `plan resolve relay-cursor-order H-0001 --act retry` | 2 | 57 | 1 | 25 | not counted | 2 steps, 24 keys | The longest command of all tasks. The ids stand in no list a person would look at first CR2-107. The answer was "Still held", because the file had changed, so the hold itself was not cleared. From the overview the same hold is reached with `j`, `j`, `j`, Enter. |
| Read a report and mark it as read | `reports`, `reports open rep-0142` | 2 | 30 | 0 | 42 | 5 / 0 / 7 | 2 steps, 24 keys | Works. Opening it marks it. |
| The same from the overview | `R`, Enter | 2 | 2 | 0 | 13 | - | - | Works at 80 columns and more, not in a narrow window CR2-280. |
| Start a plan from a description | `plan add --project …`, `d`, the text, Enter, Enter, Enter | 6 | 53 | 2 | 20 | 7 / 2 / 12 | 6 steps, 38 keys | Works. |
| Start an epic from a description | `epic add --project …`, `d`, the text, Enter, Enter, Enter | 6 | 56 | 2 | 22 | not counted | 7 steps, 77 keys | Works. |
| Pause | `plan pause fix-relay`, Enter | 2 | 22 | 1 | 8 | 3 / 1 / 4 | 2 steps, 29 keys | Works. |
| Pause from the plan's view | `a`, Enter, Enter | 3 | 3 | 1 | 12 | - | - | Works. In this menu `j` does not move, though it moves in every list. |
| Resume | `plan start relay-metrics` | 1 | 25 | 0 | 2 | 3 / 1 / 4 | 1 step, 25 keys | Works. From the view `a`, Enter: 2 keys. |
| End a plan | `plan cancel fix-relay`, the reason, `y` | 3 | 33 | 1 | 8 | 3 / 1 / 4 | 4 steps, 9 keys from "More" | Works. |
| Follow a plan to a worker's activity | in the overview: Tab, Enter, Enter | 3 | 3 | 0 | 33 | 3 / 0 / 15 | 2 steps, 48 keys | Works. `←` and Esc lead back one level at a time; in the first review they left the client. |
| Chat with the planning role | `plan chat fix-relay`, `r`, the question, Enter, Enter | 5 | 44 | 2 | 29 | 5 / 1 / 8 | 4 steps, 28 keys | Works. A question typed while a proposal waits is refused without the reason CR2-131, and an empty line accepts the proposal CR2-015. |
| Find something | `/relay`, `3` | 2 | 9 | 1 | 24 | 3 / 1 / 6 | 2 steps, 3 keys | Works. |
| Enrol a project | `project add /git/new-service`, Enter | 2 | 30 | 0 | 8 | not counted | 3 steps, 20 keys, then it stops | Works as far as the mock goes. **Mock limit**: it answers step 2 of 10 with "Done", so steps 3 to 9 were seen as single screens only. |
| Onboard the machine, everything decided | `h`, `a`, `y`, Enter, `n` | 5 | 9 | 2 | 58 | not counted | - | Works to "This machine is ready". |
| Onboard the machine, every step | `h`, then the offered key at every step, the token of SonarCloud left for later (`2`) | 20 | 29 | 15 | 130 | 19 / 0 / 120 | 16 acts, about 350 keys | Works to "This machine is ready" with the list of what was recorded. Some steps do not say how to choose CR2-219 or what Enter does next CR2-232. |
| Change a value of the machine | `config plan-defaults --landing main` | 1 | 36 | 1 | 10 | 2 / 1 / 10 | 3 steps, 26 keys | The value is recorded, but the result shows it twice with two different values CR2-036. The interactive way is in the next row. |
| The same interactively | `config`, `7`, then "Record this choice? [Enter]" | 3 | 11 | 1 | 33 | impossible | - | Runs through and records the values as they are. **Mock limit**: the mock offers no list of values to choose from in this aspect. |
| Change a value of a plan | `config plan-defaults --plan fix-relay`, `1`, `2` | 3 | 42 | 2 | 14 | 2 / 1 / 10 | 4 steps, 40 keys | The values and their origin are shown and can be chosen; the mock refuses the change. |
| Change a value of a project | `config plan-defaults --project pm-mcp-clients` | 1 | 46 | - | 5 | 2 / 1 / 10 | refused by the mock too | **Mock limit**: "the runtime offers no settings link". |
| Clean up | `cleanup`, `d`, `y` | 3 | 12 | 1 | 24 | 4 / 1 / 10 | 4 steps, 33 keys | Works. It says that it cannot be undone and what stays; of what is deleted, the printed job names the plans only CR2-038. |
| Pair a device | `web pair` | 1 | 9 | 0 | 18 | 2 and the scan / 0 / 30 | 2 steps | The code appears, but at 80 columns its address tears it CR2-039. |
| Revoke a device | `web devices`, `web devices revoke 2` | 2 | 33 | 1 | about 15 | not counted | 5 steps, 32 keys | The list ends with "act on one: web devices revoke <n>"; the question behind it is row D053 of the walk list. |
| Check the system | `system` | 1 | 7 | 0 | 23 | 6 / 1 / 25 with the restart | no count | Works. |
| Restart the runtime | `runtime restart`, Enter | 2 | 17 | 1 | 17 | see above | no count | Works: it says what runs, what each choice means, and then what it still waits for. |

No task that the mock can serve has a dead end. In the first review eight of fifteen had one.

### Each kind of source

| Source | Plan | Epic | Result |
|---|---|---|---|
| Description | 53 keys | 56 keys | Works. Of a pasted text of several lines only the first is shown as stored CR2-204. |
| Issue | 42 keys | 43 keys | Works; the number is asked and the title shown. |
| Pull request | 42 keys | not offered | Works. |
| Document | 65 keys | 65 keys | Works; it asks whether to copy or to move the file. |
| Lesson | 40 keys | not offered | Works, from a numbered list. |
| Local changes | 39 keys | not offered | Works. |
| Chat | refused | refused | "Chat is not available yet: available once a source is stored …". The line of keys does not offer it before that. |

## The keys

Each of 50 keys was pressed once in each of 15 places, always from a fresh start (80x24, English, dark; the second column at 120x40). Further sessions pressed several keys in a row. A cell says what happened. **Bold** = not what the key line, the help box or the design says. "Nothing" in plain type = no key line, help box or design promises anything there, or there was nothing left to do.

| Key | Overview, 80 wide | Overview, 120 wide | Act list of a project (1) | Project list | Plans of a project | Act list of a plan | Plan | Activity of a task | Changes | Epic | Ended work | Reports | System | Help box over the overview | Filter being typed |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Up | **goes down to row 1** | **goes down to row 1** | nothing (first act) | nothing (first row) | nothing (first row) | nothing (first act) | row above | row above | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | **moves the covered list** | **nothing** |
| Down | row 1 | row 1 | next act | next row | next row | next act | next row | nothing (last row) | next row | next row | next row | next row | next figure | **moves the covered list** | **nothing** |
| k | **goes down to row 1** | **goes down to row 1** | nothing | nothing (first row) | nothing (first row) | nothing | row above | row above | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | **moves the covered list** | types k |
| j | row 1 | row 1 | nothing | next row | next row | nothing | next row | stays on the last row (2) | next row | next row | next row | next row | next figure | **moves the covered list** | types j |
| PgUp | **goes down to row 1** | **goes down to row 1** | **closes the list** | nothing (first row) | nothing (first row) | **closes the list** | first row | first row | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | **moves the covered list** | nothing |
| PgDn | last row | last row | **closes the list** | last row | last row | **closes the list** | last row | nothing (last row) | last row | a page down | **last row, then one more appears** | last row | a page down | **moves the covered list** | nothing |
| g | **goes down to row 1** | **goes down to row 1** | nothing | nothing (first row) | nothing (first row) | nothing | first row | first row | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | nothing (first row) | **moves the covered list** | types g |
| G | last row | last row | nothing | last row | last row | nothing | last row | nothing (last row) | last row | last row | **last row, then one more appears** | last row | last figure | **moves the covered list** | types G |
| Home, End (3) | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing |
| Enter | opens all needs (4) | opens all needs (4) | **closes; refusal not seen** | opens the act list | opens the plan | asks where to pause | opens the activity | **repeats the row below it** | nothing (binary file) | **nothing** | refused (5) | **opens the epic, not the plan** | opens the act list | **opens the list behind** | keeps the filter, no sign |
| l | opens all needs (4) | opens all needs (4) | nothing | opens the act list | opens the plan | nothing | opens the activity | **repeats the row below it** | nothing (binary file) | **nothing** | refused (5) | **opens the epic, not the plan** | opens the act list | **opens the list behind** | types l |
| Right | opens all needs (4) | opens all needs (4) | nothing | opens the act list | opens the plan | nothing | opens the activity | **repeats the row below it** | nothing (binary file) | **nothing** | refused (5) | **opens the epic, not the plan** | opens the act list | **opens the list behind** | nothing |
| Esc | nothing | nothing | closes the list | **nothing** | back | closes the list | **nothing** | back | back | back | back | back | back | closes the box | clears the filter |
| Left | nothing | nothing | nothing | **nothing** | back | nothing | **nothing** | back | back | back | back | back | back | closes the box | nothing |
| h | nothing | nothing | nothing | **nothing** | back | leaves for the chat | **nothing** | back | back | back | back | back | back | closes the box | types h |
| Space | **nothing (heading)** | **nothing (heading)** | nothing | nothing | nothing | nothing | nothing (task) | nothing | nothing | nothing (first line) | nothing | nothing | nothing | nothing | no sign |
| Tab | first running row | first running row | nothing | nothing | groups by epic, and back | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | **moves the covered list** | nothing |
| 1 | selects group 1 | **runs out of sight, selects row 1** | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | **moves the covered list** | types 1 |
| 9 | **nothing** | leaves for the act of row 9 | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types 9 |
| ! | **selects a need** | **selects a need** | nothing | nothing | opens the decision | nothing | opens the decision | nothing | nothing | **selects Findings** | nothing | nothing | nothing | **moves the covered list** | types ! |
| o | **nothing (heading)** | **nothing (heading)** | nothing | nothing | nothing | leaves for the settings | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types o |
| a | nothing (heading) (6) | nothing (heading) (6) | closes the list | nothing | opens the act list | closes the list | opens the act list | opens the act list | opens the act list | opens the act list | opens the act list | nothing | opens the act list | nothing | types a |
| e | nothing | nothing | **closes; refusal not seen** | **refusal not seen** | **nothing (the plan has no epic)** | nothing | opens the epic | nothing | nothing | nothing | nothing | opens the epic | nothing | nothing | types e |
| p | nothing | nothing | **closes; refusal not seen** | **refusal not seen** | nothing (is there) | asks where to pause | opens the project | nothing | nothing | opens the project | nothing | opens the project | a line: no project with running work | nothing | types p |
| b | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | models by role | nothing | types b |
| c | nothing | nothing | nothing | **nothing** | nothing | nothing | **nothing** | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types c |
| u | nothing | nothing | leaves for the setup | leaves for the setup | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types u |
| w | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | next time window | nothing | types w |
| s | nothing | nothing | nothing | sorts by most used | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types s |
| m | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | marks one read | nothing | nothing | types m |
| M | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing (2) | nothing | nothing | nothing | marks all shown read | nothing | nothing | types M |
| n | nothing | nothing | nothing | **nothing** | nothing | nothing | nothing, no word (7) | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types n |
| d | nothing | nothing | nothing | nothing | nothing | nothing | opens the changes | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types d |
| t | nothing | nothing | nothing | nothing | nothing | nothing | shows the tokens | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types t |
| * | nothing | nothing | closes, no star (7) | nothing, no star (7) | nothing | nothing | nothing (task) | nothing | nothing | opens all branches | nothing | nothing | nothing | nothing | types * |
| . (full stop) | nothing | nothing | nothing | nothing | nothing | nothing | nothing (already there) | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types . |
| J, K | nothing | nothing | nothing | **nothing** | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types J, K |
| + | nothing | nothing | nothing | leaves to add a project | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types + |
| r | no sign (reads again) | no sign (reads again) | opens running work | opens running work | no sign (reads again) | nothing | no sign (reads again) | no sign (reads again) | no sign (reads again) | no sign (reads again) | no sign (reads again) | no sign (reads again) | no sign (reads again) | no sign (reads again) | types r |
| / | opens the filter | opens the filter | nothing | opens the filter | opens the filter | nothing | opens the filter | opens the filter | opens the filter | opens the filter | opens the filter | opens the filter | opens the filter | **nothing** | **types /** |
| ? | opens the help | opens the help | nothing | opens the help | opens the help | nothing | opens the help | opens the help | opens the help | opens the help | opens the help | opens the help | opens the help | closes the box | **types ?** |
| E | opens ended work | opens ended work | nothing | **nothing** | opens ended work of the project | nothing | opens ended work | opens ended work | opens ended work | opens ended work | nothing (is there) | opens ended work | **nothing** | **opens ended work** | **types E** |
| R | opens the reports | opens the reports | nothing | opens the reports | opens the reports | nothing | opens the reports | opens the reports | opens the reports | opens the reports | opens the reports | nothing (is there) | opens the reports | **opens the reports** | **types R** |
| S | opens the system view (5) | opens the system view (5) | nothing | opens the system view (5) | opens the system view (5) | nothing | opens the system view (5) | opens the system view (5) | opens the system view (5) | opens the system view | opens the system view (5) | opens the system view (5) | nothing (is there) | **opens the system view (5)** | types S |
| x (bound to nothing in most views) | nothing | nothing | nothing | **nothing** | nothing | asks to end the plan | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | types x |
| q | leaves, exit 0 | leaves, exit 0 | nothing | leaves, exit 0 | leaves, exit 0 | nothing | leaves, exit 0 | leaves, exit 0 | leaves, exit 0 | leaves, exit 0 | leaves, exit 0 | leaves, exit 0 | leaves, exit 0 | leaves, exit 0 | **types q** |
| Ctrl+C | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 | leaves, exit 130 |
| Ctrl+D | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing | nothing |

Notes to the table

1. Enter on a project opens this list. The plans of a project are another place: `p` from a plan or `r` from the project list leads there.
2. A new entry arrived in the same moment and the selection followed it; the key itself did nothing.
3. Nobody promises Home and End. Sent the way some terminals send them they do act: see CR2-093.
4. The view starts on the heading "Needs you 18", so Enter opens the whole list of needs CR2-062. On a group row Enter unfolds the group, as promised; on a need it runs the act.
5. The mock does not serve this plan, or this system view; the refusal itself is not the client's fault CR2-083 CR2-271.
6. The first row is a heading. In another session `a` was pressed on a running plan of the overview and did nothing either, against the design CR2-081.
7. Nothing on the screen says whether the key worked. It cannot be told whether there was nothing to show, or whether the mock did not keep the change.

### Up, Down, Space, Home, End, Tab in short

- **Up and Down at the edges** behave as expected in every list: Up on the first row and Down on the last do nothing, and nothing wraps round. The one exception is the overview. It starts on the heading "Needs you", which can never be selected again; whichever move comes first, Up, PgUp, `k` and `g` included, goes down to row 1. From then on Up stops at row 1. So it is the start position, not the key CR2-062.
- **In the plan** Up from the first task lands on lines that open nothing ("2 of 3 tasks done", the tokens) CR2-352.
- **Space** folds and unfolds a group of the overview and a branch of the epic, both ways, as promised. In the plan it folds and unfolds the open phase; on a finished phase, which holds nothing, and on a task it does nothing.
- **Home and End** do nothing in the two common forms. In the third form (`ESC [1~`, `ESC [4~`) the overview takes them as the keys 1 and 4; at 120 columns End opened the decision of row 4 CR2-093. `g` and `G` do the job everywhere but in the act lists.
- **Tab** goes to the first running row of the overview, as promised. The next presses go to the first paused row, to the first need and round again. In the plans of a project it groups by epic and back.

### Where a key and its promise part

- Enter or the number on a need without an id: the list of questions is printed behind the view and covered at once CR2-004 CR2-069
- Home and End, in the form some terminals send: act as the keys 1 and 4 on the overview CR2-093
- PgUp and PgDn in an act list: close it, although only the arrows, Enter, the letters, `a` and Esc should act CR2-356
- Esc, Left and `h` in a plan opened by name and in the project list: offered as "back", do nothing CR2-121
- `!`: called "what waits" everywhere, selects a row in the overview and in the epic instead of opening it CR2-068
- `E` in the project list and in the system view: listed as "ended work", does nothing and says nothing CR2-203
- `c`, `x`, `n`, `J`, `K` in the project list: listed for every project, do nothing on this one CR2-355
- `e` on a plan without an epic, in the plans of a project: "e epic" stands in the key line, nothing happens CR2-355
- `c` in a running plan: listed as "completion report", does nothing CR2-355
- The help box says only "Esc close", but moves act on the covered list, Enter and the capitals open other views; `/`, which the box lists, does nothing CR2-401
- Enter, Right and `l` on the first line of an epic and on the head lines of a plan: "Enter open" is offered and nothing opens CR2-352
- `e` and `p` in the project list and Enter in its act list: the refusal is printed where nobody sees it CR2-026
- `a` on a running plan of the overview: no act list, no word CR2-081
- `1` to `9` at 80 columns: the box says "act on row", 1 selects a group and 9 does nothing CR2-092
- `o` in the box stands beside Enter as if both were the same: Enter runs the act of a need, `o` opens its plan CR2-092
- Up, `k`, `g`, PgUp, Space and `o` at the start of the overview: the selection stands on a heading CR2-062
- `G` and PgDn in ended work: go to the last row, then an older row appears below it CR2-052
- Enter in the activity: repeats the entry as if it were a second one CR2-113
- Enter on a report about a plan: opens its epic CR2-267
- `p` in the system view: "per project" in the key line, "switch project" in the box. It answered "No project with running work" on a screen that says "3 projects with running work" CR2-279
- `m` in the reports: the heading still says 5 unread after one was read CR2-390
- While a filter is typed the key line stays the old one: the arrows it offers do nothing, and `?`, `q`, `E`, `R` and `/` are typed into the filter CR2-059

Kept everywhere: Ctrl+C leaves with exit 130 and `q` with exit 0 (in an act list `q` waits until the list is closed, in a filter it is a letter; both are decided); `R` and `S` open the same view from every list; `x` does nothing where no one offers it.

### Keys whose meaning changes from place to place

Most of these are decided in the design; they are listed because a person has to learn them.

- **Enter**: runs an act (a need), unfolds (a group), opens an act list (a project, the runtime), opens a view (a plan, a report, a task)
- **`!`**: selects the next need (overview), selects Findings (epic), opens the decision (plan, plans of a project) CR2-068
- **1 to 9**: select a group below 120 columns, run an act at 120 CR2-092
- **`p`**: add a plan (project list), go to the project (plan, epic, reports), per project (system), pause (act list of a plan)
- **`e`**: add an epic (project list), go to the epic (plan, reports)
- **`r`**: read again (most views), running work (project list), restart (act list of the runtime)
- **`h`**: back (every view), chat (act lists of plan and epic) CR2-120
- **`o`**: open the plan, epic or project (overview), plan settings (act list of a plan)
- **`c`**: continue (project list), completion report (ended plan)
- **`n`**: enrol again (project list), show what is not in this plan (plan), next plan (act list of an epic)
- **`x`**: abandon (project list), end the plan (its act list), cancel the epic (its act list)
- **`*`**: favourite (project list), open all (plan, epic)
- **`s`**: sort (project list), stop (act list of the runtime)
- **`u`**: setup (project list), upgrade (act list of the runtime), automatic on or off (act list of an epic)
- **`d`**: changes (plan), decompose again (act list of an epic)
- **`m`**: mark read (reports), common files allowed (act list of an epic)
- **`w`**: time window (system), watches review (act list of an epic)
- **Tab**: next band (overview), plans or epics (plans of a project, from its key line), nothing elsewhere

## The keys in the dialogues

225 walks, 80x24 en, group `k-dialogues`. A letter or a number was typed with Enter behind it. "line" = one line says that the dialogue was left; the number is the exit code. "nothing" = nothing changed on the screen until the capture ended.

| dialogue | Enter | Esc | Ctrl+C | Ctrl+D | q | l | h | ? | b | 1 | 9 | zzz | Tab | Up | Ctrl+R |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| decision `answer Q-007` | sent: the recommended option | nothing | left, line, 130 | left, line, 0 | left, line, 0 | later, line, 0 | chat opened | evidence, asked again | refused, asked again | sent: option 1 | refused, asked again | refused, asked again | nothing | nothing | nothing |
| decision in parts `answer Q-012` | part 1 taken, part 2 asked | nothing | left, line, 130 | left, line, 0 | left, line, 0 | later, line, 0 | chat opened | evidence, asked again | refused (offered from part 2 on) | part 1 taken, part 2 asked | refused, asked again | refused, asked again | nothing | nothing | nothing |
| waiver `answer WR-2` | refused with "Type y, d or l." | nothing | left, line, 130 | left, line, 0 | left, line, 0 | later, line, 0 | refused, "Type y, d or l." | evidence, asked again | refused, "Type..." | refused, "Type..." | refused, "Type..." | refused, "Type..." | nothing | nothing | nothing |
| start `plan add` | refused with "Enter does nothing here" | nothing | left, line, 130 | left, line, 0 | left, line, 0 | lessons listed | refused with "Chat is not available yet" | explained, asked again | refused, asked again | refused, asked again | refused, asked again | refused, asked again | nothing | nothing | nothing |
| `plan settings fix-relay` | no dialogue: prints and ends (0) | - | - | - | - | - | - | - | - | - | - | - | - | - | - |
| settings `config` | left without a word, 0 | nothing | left without a word, 130 | **error**, 1 | left without a word, 0 | refused, asked again | refused, asked again | "Nothing more is explained here" | refused, asked again | step 1, the languages, opened | token of sonar opened | refused, asked again | nothing | nothing | nothing |
| chat `plan chat` (at a proposal) | sent: proposal accepted | nothing | left without a word, **0** | left, line, 0 | left, line, 0 | refused, asked again | refused, asked again | "Nothing more is explained here" | refused, asked again | refused, asked again | refused, asked again | refused, asked again | nothing | nothing | nothing |
| `cleanup` | no dialogue as a shell command: prints and ends (0) | - | - | - | - | - | - | - | - | - | - | - | - | - | - |
| `runtime stop` | sent: stop when done | nothing | left, line, 130 | left, line, 3 | left, line, 3 | refused, asked again | refused, asked again | "Nothing more is explained here" | refused, asked again | sent: stop when done | refused, asked again | refused, asked again | nothing | nothing | nothing |
| `plan cancel` (at the reason) | command ends: "The reason is required.", 1 | nothing | left, line, 130 | left without a word, 0 | left, line, 0 | taken as the reason | taken as the reason | **taken as the reason** | taken as the reason | taken as the reason | taken as the reason | taken as the reason | nothing | nothing | nothing |
| `plan pause` | sent: after the current task | nothing | left, line, 130 | left, line, 0 | left, line, 0 | refused, asked again | refused, asked again | explained, asked again | refused, asked again | sent: now | refused, asked again | refused, asked again | nothing | nothing | nothing |
| `plan findings` | not tried: the mock has no route | - | - | - | - | - | - | - | - | - | - | - | - | - | - |
| `project add` | sent: step recorded | nothing | left, line, 130 | left, line, 3 | left, line, 3 | refused, asked again | refused, asked again | title repeated, asked again | refused, asked again | sent: as Enter | refused, asked again | refused, asked again | nothing | nothing | nothing |
| `find relay` | refused, the key not named | nothing | left without a word, 130 | left without a word, 3 | left without a word, 3 | refused, asked again | refused, asked again | **refused** | refused, asked again | match 1 printed, 0 | match 9 opened: not served by the mock, 1 | refused, asked again | nothing | nothing | nothing |
| console prompt | project setup opened | nothing | hint how to leave | says 8 questions stay open; again leaves | refused: not a verb | refused: not a verb | refused: not a verb | refused: not a verb | refused: not a verb | refused: not a command | refused: not a command | refused: not a verb | a question in English instead of a list | nothing (empty history) | search line opened |

### The same key, different meanings

- **Enter**: sends the proposal (decision, chat, runtime stop, pause, project add); is refused (waiver, start, find); leaves without a word (settings); ends the command with an error (cancel); opens a project setup nobody named (console prompt, CR2-308). In the chat the head says "an empty line leaves it" and the same Enter accepts (CR2-015).
- **l**: "later" in a decision and a waiver, "Lesson" in the start. Both are drawn in the design (14-transcripts-decisions.adoc:36, 18-starting.adoc:69): no finding.
- **h**: chat in a decision; "not available yet" in the start; refused elsewhere (a waiver has none, 14-transcripts-decisions.adoc:260).
- **1**: the gentle choice at `runtime stop` ("Stop when done"), the hard one at `plan pause` ("now"). Both are sent at once, without a second question. The design draws both orders (19-actions.adoc:110, 25-system.adoc): no finding, but the one place where a habit does harm.
- **q**: leaves everywhere except the console prompt ("q is not a verb"), with exit 0 in seven dialogues and 3 in three (CR2-331), and without a word in settings and find (CR2-259).
- **Ctrl+D**: leaves with 0 (decision, waiver, start, chat, cancel, pause) or 3 (runtime stop, project add, find); is an error with 1 in the settings (CR2-258).
- **Ctrl+C**: 130 everywhere, 0 in the chat (CR2-331); without a word in settings, chat and find (CR2-259).
- **?**: shows the evidence (decision, waiver), explains (start, pause), says that there is nothing to explain (settings, chat, runtime stop; as CR2-307), repeats the title (project add, CR2-251), is refused (find, console prompt; CR2-402), is taken as the reason (cancel; CR2-123).
- **A wrong key**: the list of what is offered is complete in decision and start only; in waiver, settings, chat, runtime stop, pause and project add keys that work are missing (CR2-326).

### Keys the prompt names that do nothing

- `?` in the settings and in the chat: "Nothing more is explained here; choose one of the keys."
- `?` in `project add`: "The project's name    Keys: 1, q, ?", nothing new (CR2-251).
- "an empty line leaves it" in the head of the chat: at the proposal it accepts (CR2-015).

### Keys that act and are not named

- `q` in decision, waiver, start, chat, cancel, pause and runtime stop: leaves; the prompt does not show it (CR2-137).
- Enter in the settings: leaves. The prompt says only "Open: 1-13   q) leave   ?" (CR2-137).
- `1` in `project add`: records the step like Enter; no line of the step has a number (CR2-137).
- `?` in pause and runtime stop: answers; the prompt is a bare `›` (CR2-137).
- `h` in the start: answers about a chat the prompt does not offer (CR2-137).
- `k` at runtime stop is named and was not among the keys of these walks.

### Not seen

- find `9`: the match opens "No plan called fix-relay-v1", because the mock does not serve that ended plan.
- `plan settings` and `cleanup` ask nothing as shell commands; `plan findings` has no route in the mock.

## Completion and history

The console's `Tab` at the states of the walks: 80x24, scenario running-work, state decisions.open (TERM=dumb and the match list: the scenario's start). "2nd" is the second `Tab`, named only where it adds something. Keys in brackets are findings. German: "descriptions English" means all but `--help` (CR2-255).

| Typed | What Tab shows, en / de | What should complete | Verdict | Walk |
|---|---|---|---|---|
| empty line | the question "JLine terminal: do you wish to see all 30 possibilities (31 lines)?"; 2nd: 23 verbs, `accept-edit` to `reports` / de: the same question in English, verbs described in German | the 30 verbs ("lists the verbs", 04-console.adoc:274) | incomplete: seven verbs missing without a sign (CR2-313, CR2-315) | c-empty, c-empty-de |
| `pl` | line completed to `plan`; `plan`, `plans` under " … what to do" / de: " … was zu tun ist" | `plan`, `plans` | ok; heading without a verb (CR2-312) | c-pl, c-pl-de |
| `plan ` | the question with 28 (30 lines); 2nd: five plans with title and state, twelve options, `abandon add cancel chat findings` / de: question English, descriptions German | live plan ids, sub-verbs, options | incomplete: `pause report resolve settings start watches` missing without a sign (CR2-313, CR2-315); no state glyph (CR2-311) | c-plan, c-plan-de |
| `plan pause ` | line becomes `plan pause --`; five options; 2nd: `--after-phase` / de: descriptions English | the ids of the plans, then the options | ids missing (CR2-317) | c-plan-pause, c-plan-pause-de |
| `plan pause f` | `--after-phase`, `--after-task`; 2nd replaces the `f` with `--after-phase` / de: descriptions English | `fix-relay` | wrong candidates (CR2-317) | c-plan-pause-f, c-plan-pause-f-de |
| `plan fix-relay --` | twelve options, each described / de: all German | the options of `plan` | ok | c-plan-opt, c-plan-opt-de |
| `answer ` | `Q-009 Q-012 Q-015 Q-016 Q-031 WR-3`, `drop-legacy-api`, `fix-relay`, nine options; 2nd: `answer --action`, options first / de: descriptions English | the ids of the open questions and waiver requests with their titles, then the options | partly: plan ids among them (CR2-135), three without a title (CR2-311), order lost (CR2-319) | c-answer, c-answer-de |
| `answer Q-` | line becomes `answer Q-0`; `Q-009 Q-012 Q-015 Q-016 Q-031`; 2nd: `Q-009` / de: the same | these and `Q-007` | partly: `Q-007` missing (CR2-135, perhaps the mock), titles missing (CR2-311) | c-answer-q, c-answer-q-de |
| `answer Q-007 ` | line becomes `answer Q-007 -`; nine options; 2nd: `--action` / de: descriptions English | the question's options 1-3 (not promised), the verb's options | ok for the verb's options; the dash is typed unasked (CR2-317) | c-answer-opt, c-answer-opt-de |
| `config ` | ten aspects, `check set show unset`, `--help`; 2nd: `config --help` / de: descriptions English but for `check` | aspects and sub-verbs | ok on the first Tab; the second takes `--help` (CR2-319) | c-config, c-config-de |
| `config roles --` | seven options; 2nd: `--defaults` / de: descriptions English | the options of `config roles` | ok; heading names `config` only (CR2-312) | c-config-roles, c-config-roles-de |
| `config set ` | line becomes `config set --`; five options / de: descriptions English | the configuration keys (not promised), then the options | keys missing (CR2-317) | c-config-set, c-config-set-de |
| `project ` | `add favourite release setup unenrol --help`; 2nd: `project --help` / de: descriptions English | the sub-verbs | ok on the first Tab; the second takes `--help` (CR2-319) | c-project, c-project-de |
| `project add ` | line becomes `project add --`; `--help --no-input --pilot` / de: descriptions English | the options (a folder is not promised) | ok | c-project-add, c-project-add-de |
| `plans --project ` | `. ? plan-marshall pm-mcp-clients pm-mcp-core`; 2nd: `.` / de: `.` and `?` described in German | the projects, `.`, `?` | ok; the id repeated as title, no state (CR2-311) | c-plans-project, c-plans-project-de |
| `epic ` | `platform-setup relay-hardening`, four options, eleven sub-verbs; 2nd: `epic --all`, ids mixed into the alphabet / de: descriptions mostly English | epic ids with their state, sub-verbs, options | ok on the first Tab; no state (CR2-311), order lost (CR2-319) | c-epic, c-epic-de |
| `epic next ` | line becomes `epic next --`; four options, two texts cut / de: all German, three cut | the epic ids, then the options | ids missing (CR2-317) | c-epic-next, c-epic-next-de |
| `reports open ` | `rep-0131 rep-0139 rep-0142 rep-0143 rep-0144` with titles, `--help`; 2nd: `--help` / de: German headings | the ids of the unread reports | ok for the first page, 5 of 7 (CR2-283); the second Tab takes `--help` (CR2-319) | c-reports-open, c-reports-open-de |
| `system --by ` | `epic`, `plan`; 2nd: `epic` / de: the same, described in German | `model`, `role` (25-system.adoc:23) | wrong candidates (CR2-318) | c-system-by, c-system-by-de |
| `web ` | `devices disable enable open pair qr --help`; 2nd: `web --help` / de: descriptions English | the sub-verbs | ok on the first Tab; the second takes `--help` (CR2-319) | c-web, c-web-de |
| `web devices revoke ` | line becomes `web devices revoke -`; five options; 2nd: `--all` / de: descriptions English | the paired devices (not promised), then the options | devices missing (CR2-317) | c-devices, c-devices-de |
| `credentials set ` | line becomes `credentials set -`; six options; 2nd: `--help` / de: descriptions English | the names of the credentials (not promised), then the options | names missing (CR2-317) | c-credentials-set, c-credentials-set-de |
| `help ` | the question with 30; 2nd: 23 verbs / de: question in English | the 30 verbs | incomplete: seven missing without a sign (CR2-313, CR2-315) | c-help, c-help-de |
| `plsn` | `plan`, `plans` under " … what to do"; 2nd: `plan` / de: " … was zu tun ist" | `plan`, `plans` under "did you mean" / "meintest du" | ok; wrong heading (CR2-312) | c-typo, c-typo-de |
| `/rel` | nothing / nothing | nothing is promised | ok | c-slash, c-slash-de |
| `runtime ` | `install restart start stop uninstall upgrade --help`; 2nd: `runtime --help` / de: descriptions English | the sub-verbs | ok on the first Tab; the second takes `--help` (CR2-319) | c-runtime, c-runtime-de |
| `lesson check ` | line becomes `lesson check --`; `--help --project` / de: `--project` described in English | the lessons (not promised), then the options | lessons missing (CR2-317) | c-lesson, c-lesson-de |
| `plan ` on TERM=dumb | nothing / not captured | the candidates, or a line that Tab does not work here | nothing offered, nothing said (CR2-316, TE-234) | c-dumb |
| Tab in the decision Q-007 | nothing / not captured | nothing: Tab has no meaning in a dialogue (04-console.adoc:275) | ok (TE-123 fixed) | c-tab-in-dialogue |
| Tab at "Open a match" | nothing / not captured | nothing | ok (TE-123 fixed) | c-tab-in-find |

### History, a mistyped verb and editing

| Tried | Result | Verdict |
|---|---|---|
| "plsn", Tab twice | plan and plans, the typo itself is not offered; the second Tab replaces it with "plan". The heading is " … what to do", not "did you mean". | finding: CR2-312 |
| status, needs, then Up, Up, Down, Ctrl+C, Ctrl+R "sta", Enter | Up brings needs, then status, Down needs again; Ctrl+C clears the line. Ctrl+R shows only "reverse search: sta". More exact than CR2-041: Enter puts "status" onto the prompt and does not run it, so no unseen command is run; the found command is seen only after Enter. | finding: CR2-041 |
| status, Ctrl+R "sta", Ctrl+C, German | "Rückwärtssuche: sta", the found command is not shown; Ctrl+C ends the search with "exit oder Strg+D verlässt die Konsole". | finding: CR2-041 |
| a typing slip corrected with the arrow key, then Enter, q | "plan fix-rely" becomes "plan fix-relay" and the plan opens; q returns to the prompt with "While … was open: nothing arrived." | works |
| a decision with ?1 and l, a find with 3; Up after each | Up brings "answer Q-007" and "find relay", never ?1, l or 3. | works |
| help exit, help tui | "exit leaves the console (as Ctrl+D)", "tui is the alias of plans and opens the same overview" | works |

## Change under the eye

The size of the window was changed with the one call a terminal window makes. A first round used the system's `stty` for it. That tool touches the terminal in a second way and made the client leave its view even when the size stayed the same, so its results were thrown away and the changes of size were made again.

| Tried | Result | Verdict |
|---|---|---|
| A decision and an overdue hold arrive at the empty prompt, then Enter | "! Decide Q-042 …  →  answer Q-042" and "! Check  fix-relay · no answer from the model for 42 minutes  →  plan fix-relay" stand above the prompt. Enter then opens "[2/10] Identity" of cui-parent, not what just arrived (CR2-308) | works: CR2-308 |
| A decision arrives while a command is half typed | The notice is printed above; "plan paus" stays and can be finished to "plan pause fix-relay" | works |
| A decision arrives while another one is open from the shell | Nothing is printed into the dialogue (decided, 04-console.adoc A Question During a Dialogue); ? and l work, "Q-007 stays open; the plan waits for it." | works: CR2-127 |
| The open decision is answered in the web app, then answered here | No word when it is answered; "2" gives "✗ This entry does not exist" | finding: CR2-138, CR2-159 |
| A hold arrives while a decision is open in the console | Held during the dialogue, printed after l above the prompt, as decided | works |
| A decision and a hold arrive while the overview is open, then q | The screen stays as it is (the data of the mock did not change); on leaving "1 decision arrived, 1 item waits." without id or plan | finding: CR2-096 |
| A hold arrives while the plan view is open, then q | "1 item waits." without saying what | finding: CR2-096 |
| All work ends while the overview is open, then r | The mock sends no event, so the old rows stay; r reads again and shows "Nothing needs you and nothing runs. …" (cut) | works: CR2-082, CR2-075 |
| The runtime goes away at the prompt; Enter, status, plans | "Lost the connection to the runtime (unknown). Reconnecting …", then "pm ✗ reconnecting ›". status: "runtime   not running". plans: "The runtime refused the request … Update the client". That it comes back was not tried. The last step (exit) went to the open view as letters and did nothing visible | finding: CR2-042, CR2-328, CR2-272 |
| The runtime goes away while the overview is open; j, Enter, r, q | Within a second "✗ reconnecting" stands in place of the counts; moving and opening a group still work; r replaces everything by "The runtime refused the request"; q says "nothing arrived" | finding: CR2-042, CR2-095 |
| The runtime goes away while the plan view is open; j, r, q | "✗ reconnecting", the last picture stays, r does nothing and says nothing; q says "nothing arrived" | finding: CR2-095, CR2-042 |
| The runtime goes away while a decision is open, then 2 | No word for 5 s. "2" ends the program: "Error reading interactive input: The running executable …/java is not one of the binaries of an installation", exit 1 | could not be tried. The client tried to start a runtime and was stopped by the harness (it runs under java, not as the installed binary); the text a person would see is not reached. Seen: the dialogue says nothing of the loss until an answer is given |
| The runtime goes away in the start dialogue, then a description is entered | No word while typing; the empty line ends the program with "add: The running executable …/java is not one of the binaries of an installation", exit 1; the typed text is gone | could not be tried. Same limit of the harness as u-lose-dialogue |
| Only the event stream is lost and restored while the overview is open | Nothing on the screen changes, neither at the loss nor after it is back | finding: CR2-094 |
| Ctrl+Z in the overview | The view is drawn again and looks as before | could not be tried. The harness has no shell with job control, so suspending and fg cannot be seen |
| Ctrl+C with typed text, then again | The line is cleared and stays visible above, nothing runs; the second prints "exit or Ctrl+D leaves the console" (decided, 04-console.adoc:257-259) | works |
| Ctrl+D with typed text, twice | The text stays, nothing is sent; at the end of the line it lists the completions like Tab | works |
| Ctrl+C with help open | The view is left, exit 130, "nothing arrived" (decided, 03-dialogues.adoc:46-48) | works |
| Ctrl+D with help open, twice | Nothing happens; help stays | works |
| Ctrl+C with the actions menu open | The view is left, exit 130; no act was sent, though no line says so | works |
| Ctrl+D with the actions menu open, twice | Nothing happens; the menu stays, Pause… is not run | works: CR2-114 |
| Ctrl+C while a filter is typed | The view is left, exit 130 | works |
| Ctrl+D while a filter is typed, twice | Nothing happens; "/ fi" stays | works |
| Ctrl+C at the entry question of the setup, then again | The question is left for the prompt without a word; then "exit or Ctrl+D leaves the console" | finding: CR2-259, CR2-250 |
| Ctrl+D at the entry question, then again | Left for the prompt without a word; the second ends the console, exit 0 | finding: CR2-259, CR2-250 |
| Ctrl+C in step 1 of the setup, then again | "Left [1/7] Language. Nothing was sent. Enter continues the setup." | works: CR2-250 |
| Ctrl+D in step 1 of the setup, then again | The same line; the second leaves the console, exit 0 | works: CR2-250 |
| Ctrl+C at "End the plan?" after a reason | "Left the cancellation. Nothing was sent.", exit 130 | works: CR2-103 |
| Ctrl+D at "End the plan?" after a reason | "Left the cancellation. Nothing was sent.", exit 0 | works: CR2-103 |
| Ctrl+C in status --watch | The key was never sent: status --watch had printed once and ended, exit 0 | finding: CR2-097 |
| Ctrl+D in status --watch | The key was never sent: the program had already ended, exit 0 | finding: CR2-097 |
| plan pause of an unknown plan, then plan resolve with an unknown act | "Where does nope hold?" is asked for a plan that does not exist. The second command was taken as an answer and refused, so an unknown --act was not tried | finding: CR2-104 |
| Words typed while a proposed change waits, then Enter alone, then l | "Which one is safer? is not offered here: r, q, ?" (not sent, the reason not given). The next Enter alone, by the head "an empty line leaves it", ACCEPTS: "accepted: applies after the current task / Revision from the chat queued". l is then the first line of a message, not "later". Belongs to CR2-015: the person who writes a question and closes it with an empty line, as every other message is sent, changes a running plan | finding: CR2-015, CR2-131, CR2-016 |
| A new version of the plan arrives while its view is open, then r | No visible change | could not be tried. The new version of the mock has the same steps and states as the old one; nothing could change on the screen |
| A plan ends while the overview is open, then r | No visible change | could not be tried. The plan that ends (drop-legacy-api) is in no band of the overview before either (CR2-215), so its end cannot be seen here |
| plan resolve with plan and hold id, without the act | "Missing required option: '--act=<act>'", exit 2: the acts are neither asked nor listed. Belongs to CR2-107: also with the right id there is no way on | finding: CR2-107, CR2-303 |
| The menu of an epic with a hold | epic relay-hardening printed its tree and ended; the menu was not reached | could not be tried: CR2-148. From the shell the epic is only printed; reach the menu from plans (open the plan, e, then a) |
| The same in German | Printed and ended; the command is cut "epic findings relay-harden…" | could not be tried: CR2-148. As in English |
| Alt+j in the plan view | Read as one unknown key: nothing moves and the level is not left, as decided (03-dialogues.adoc:49-50) | works |
| A plan open at 120x40, the window made 80x24, then `j` twice | Drawn anew at the new size, key line included; `j` moves on | works |
| The help box open, 80x24 to 120x40, then `?` | The box is drawn anew at the new width, and `?` closes it | works |
| The overview, `j`, 80x24 to 50x15 and back | The view goes on below the smallest size, without the counts; back at 80x24 they are there again. In the Java run the key line was drawn only in part, on the native binary it is whole | finding: CR2-345 |
| A command half typed at the prompt, 80x24 to 120x40, then to 60x20 | The typed text stays and can be finished; what is printed next folds at the new width | works |
| A decision open in the console, 80x24 to 120x40, then `?` and `l` | The decision stays, `?` and `l` answer | works |
| A resize of a view after `j`: 80x24 to 120x40, 120x40 to 80x24, and as a control the terminal opened from outside without any change of size | The view ends with exit code 0 in every one of them, in the control runs too: the harness ends it, not the size. On the native binary the view stays every time (tasks.md, _The native binary_) | could not be tried. The harness has no other way to change the size. |
| A question in the chat, and a runtime that answers after 9 seconds | The question stands there, and below it the mark for one more line, unchanged until the reply comes | finding: CR2-139 |
| The same, and Ctrl+C while it waits | "^C", exit code 130; whether the question was sent is not said | finding: CR2-139 |
| A question typed while a proposal waits for an answer | Refused: "Is the cursor safe? is not offered here: r, q, ?" | finding: CR2-131 |
| `r`, a question and the empty line sent at once, faster than the prompts appear | Taken in the right order; the new proposal waits | works |
| A decision opened from the overview, answered with 1 and Enter, 120x40 | The first line says where it came from and that the answer returns to the overview. The overview returns with the bar on the same row; "Q-009 answered: Delete them now." stands behind it | finding: CR2-004, CR2-013 |
| The plans of a project: Tab, down, up, help, filter, open, back | Tab groups by epic and back; the selection stays on the plan; Enter opens the plan and Esc comes back | works |
| Tab four times on the overview | First running row, first paused row, first need, and round again | works |
| Up to the open phase of a plan, Space twice | The phase folds and unfolds; the path above follows the selection | works |
| End and Home in the form ESC [4~ and ESC [1~ at 120x40 | End opens the decision of row 4; Home then does nothing | finding: CR2-093 |

## Hard content

| Tried | Result | Verdict |
|---|---|---|
| Overview, de_DE.ISO8859-1 | ASCII only, umlauts written out; the columns shift by one per umlaut (output identical in both locales) | finding: CR2-334, CR2-070 |
| Overview, LANG=C with German messages | ASCII only, umlauts written out; the columns shift by one per umlaut (output identical in both locales) | finding: CR2-334, CR2-070 |
| status, de_DE.ISO8859-1 | ASCII only, umlauts written out, columns straight (output identical in both locales) | works: CR2-070, CR2-063, CR2-118 |
| status, LANG=C with German messages | ASCII only, umlauts written out, columns straight (output identical in both locales) | works: CR2-070, CR2-063, CR2-118 |
| Plan view, de_DE.ISO8859-1 | ASCII only, readable, the running row marked "> \|" (output identical in both locales) | works: CR2-007, CR2-074 |
| Plan view, LANG=C with German messages | ASCII only, readable, the running row marked "> \|" (output identical in both locales) | works: CR2-007, CR2-074 |
| A decision, de_DE.ISO8859-1 | ASCII only, readable; "rueckg" / "aengig" torn at the edge (output identical in both locales) | works: CR2-298 |
| A decision, LANG=C with German messages | ASCII only, readable; "rueckg" / "aengig" torn at the edge (output identical in both locales) | works: CR2-298 |
| --help, de_DE.ISO8859-1 | ASCII only; "ignoriere" / "n" torn, sweep in English (output identical in both locales) | works: CR2-298, CR2-255 |
| --help, LANG=C with German messages | ASCII only; "ignoriere" / "n" torn, sweep in English (output identical in both locales) | works: CR2-298, CR2-255 |
| The prompt, de_DE.ISO8859-1 | ASCII only, "! 18 brauchen dich   \| 2 laufen   \|\| 2 pausiert" (output identical in both locales) | works |
| The prompt, LANG=C with German messages | ASCII only, "! 18 brauchen dich   \| 2 laufen   \|\| 2 pausiert" (output identical in both locales) | works |
| A project with a 64-character name, 80 columns | Its state, plans and epics are cut off without a mark | finding: CR2-172, CR2-078 |
| An epic with 25 running plans | Overview "▶1": the plans inside the epic are missing. G, g, ? and q work | finding: CR2-073, CR2-092 |
| 21 running plans | 5 rows and "16 more" above six free rows; G, g, ? and q work; "16 more" was not opened | works: CR2-061 |
| No work and no project | One cut line; ? shows it whole; keys do no harm | finding: CR2-082, CR2-075 |
| status without work | "Nothing runs. Start a plan in a project, or enrol one."; the first line is cut by one word | works: CR2-335 |
| The same at 120 | Everything is there; the row leaves the columns of the others | works: CR2-172 |
| The same at 120 | The same, "▶1", "9 more" above free rows | finding: CR2-073, CR2-061 |
| The same at 120 | 11 rows and "10 more" above eight free rows | works: CR2-061 |
| The same at 120 | "… projects lists the 0 enrolled projects." | finding: CR2-082, CR2-075 |
| The same at 120 | The first line is cut at 80 although 120 are there | finding: CR2-335 |
| Japanese, an emoji and umlauts while a proposed change waits | Shown right and refused without the reason; q leaves with "Left the chat; it stays with fix-relay." | works: CR2-131, CR2-015 |
| A long description with Japanese and an emoji | Taken, but the line is torn while typing: "t, d" and a lone "d" | finding: CR2-373 |
| A Japanese filter | Shown right; no match gives an empty screen without a word | works: CR2-060, CR2-059 |
| Three lines pasted as a description | Not sent early; first line garbled "first lineline"; stored line shows only the first | finding: CR2-363, CR2-204 |
| Two commands pasted at the prompt, then Ctrl+C | Neither runs; both stand marked as one input; Ctrl+C clears them | works |
| A command longer than three rows, then Ctrl+C | Folds over the rows and is cleared | works |
| Exactly one: a filter that leaves one project, a plan with one task, one epic, one model | "1 epic" and "1 model" are in the singular; the one match is selected. "0 of 1 tasks done" counts out of one and reads well enough | works |

## Old findings that no row of the walk list shows

| Tried | Result | Verdict |
|---|---|---|
| accept a file changed outside, ask ? at the question | The dialogue names "file    references.json" with both sizes. ? closes the question and shows the plan again without a word. | finding: CR2-122, CR2-137 |
| abort the held plan, Ctrl+C at the question | Cause and file are named. The question is "Abort the plan…?", with the dots of the menu entry, without the plan's name and without what follows (19-actions.adoc:338 decides "Abort fix-relay?"); adds this place to B13. Ctrl+C: "Left the hold of relay-cursor-order. Nothing was sent." | finding: CR2-103, CR2-137 |
| waive WR-2, q at the reason | "Left WR-2. Nothing was sent." | works |
| waive WR-2, b at the reason | Back at "Waive the gate or decline the request?"; nothing sent. | works |
| answer fix-relay/Q-007 | Opens "Question Q-007 · plan fix-relay". An id that fits two decisions cannot be reached with the mock. | works |
| drop a finding with an empty reason | "The reason is required." and the question again. | works |
| open the chat of Q-007, leave with q | "Left the chat; it stays with Q-007.", the whole decision is printed again, then "Answer once the proposal is accepted or rejected." | works |
| answer Q-007 in own words | "I understood: Rebase onto main", then "✓ Q-007 answered: Rebase onto main." (as 14-transcripts-decisions.adoc:127). The words were read as option 2, so an answer that fits no option was not reached. | works |
| reject the chat's proposal, leave the chat, answer with Enter | "✓ Q-007 answered: Rebase onto main. The plan goes on." | works |
| leave the chat, add a note, take option 1 | "✓ Q-007 answered: Merge main into the branch (with your note)." | works |
| answer the irreversible Q-009 with 1, then Enter | The confirmation reads only "Your decision · Q-009 · ⚠ cannot be undone" and "Decide? [Enter]". Belongs to CR2-013: "Delete them now" and "Follows: Breaking change for existing v1 consumers" are printed after Enter, together with the result, so they come too late. The result has no "The plan goes on." | finding: CR2-013 |
| project release --yes without a reason | Asks "Reason  ›"; Ctrl+C: "Left the release. Nothing was sent." That running plans end is still not said (CR2-021). | works: CR2-021 |
| system --watch while the runtime begins to stop | Printed once, nothing new in six seconds; Ctrl+C ends it. | finding: CR2-281, CR2-298 |
| reports read on a report already read | "rep-0142 was already read." | works |
| status while the runtime stops | "runtime   running", "pid   none", "started   none"; the console's greeting says "stopping" in the same state. | finding: CR2-282 |
| client status with a stopped runtime | "No client bundles installed." | could not be tried. The state system.stopped changes only the mock's answers; the mock still answers, so the walk does not show what the verb prints without a runtime. It needs a walk that loses the runtime before the command. |
| status in German under ISO 8859-1 | "laeuft", "Plaene", "die Einrichtung braucht dich"; no "?" in place of a letter. | works |
| runtime stop in German under ISO 8859-1 | "Laeuft gerade", "zurueckgezogen", "naechsten"; no "?" in place of a letter. The command is torn: "pm" / "-operator runtime start." (CR2-298). | works: CR2-298 |
| answer Q-007 in German under ISO 8859-1 | "Notiz hinzufuegen", "spaeter", arrow "<-"; no "?" in place of a letter. A word is torn: "rueckg" / "aengig" (CR2-298). | works: CR2-298 |

## The client in a script

Every command ran with its output in a file and nothing on its input. In all rows no escape code was written, nothing waited for an input, refusals went to the error output, and every `--json` answer was a valid document. A command that acts is refused with exit code 4 before anything else is looked at, as decided, with and without `--no-input`; the exceptions in the table are `plan cancel fix-relay --yes`, which ends with 2, and `sweep`, which ends with 1. A command that only reads takes `--no-input` and ends with 0; `config` does not know the option and ends with 2 (CR2-218).

| Command | Exit code | Verdict |
|---|---|---|
| `status` | 0 | finding CR2-070, CR2-046, CR2-063: age, subject and the off-track reason are cut also in the pipe, where no ? can show them (03-dialogues.adoc:308); new to CR2-046: the first line loses its last word, "1 of 2 build slots in …" |
| `status` (de) | 0 | finding CR2-070, CR2-046, CR2-063: age, subject and the off-track reason are cut also in the pipe, where no ? can show them (03-dialogues.adoc:308) |
| `status --json` | 0 | works |
| `plans` | 0 | finding CR2-070, CR2-046, CR2-063: age, subject and the off-track reason are cut also in the pipe, where no ? can show them (03-dialogues.adoc:308); new to CR2-046: the first line loses its last word, "1 of 2 build slots in …" |
| `plans --json` | 0 | works |
| `plans --ended --json` | 0 | finding CR2-051: valid JSON, but the body is the runtime status, field for field that of `status --json`, without any ended work; 01-commands.adoc:241 promises the ended-work document. New to CR2-051: a script cannot tell |
| `plans --ended --json` (de) | 0 | finding CR2-051: valid JSON, but the body is the runtime status, field for field that of `status --json`, without any ended work; 01-commands.adoc:241 promises the ended-work document. New to CR2-051: a script cannot tell |
| `needs` | 0 | finding CR2-070, CR2-063: age and subject are cut also in the pipe |
| `needs --json` | 0 | works |
| `needs --all` | 0 | finding CR2-070, CR2-063: age and subject are cut also in the pipe |
| `questions` | 0 | finding CR2-087, CR2-089: names no command to answer |
| `questions` (de) | 0 | finding CR2-087, CR2-089: names no command to answer; "setup of" stays English |
| `questions --json` | 0 | works |
| `plan fix-relay` | 0 | finding CR2-353: no reason line on stderr, which `plans` and `projects` print |
| `plan fix-relay --json` | 0 | works |
| `plan nope` | 1 | works |
| `plan nope` (de) | 1 | works |
| `plan nope --json` | 1 | works |
| `epic relay-hardening` | 0 | finding CR2-148, CR2-070: subjects and ages cut |
| `epic relay-hardening --json` | 0 | works |
| `find relay` | 0 | finding CR2-098: decisions, reports and epics lack their place |
| `find relay` (de) | 0 | finding CR2-098: decisions, reports and epics lack their place |
| `find relay --print` | 0 | finding CR2-098: decisions, reports and epics lack their place |
| `projects` | 0 | works |
| `projects --json` | 0 | works |
| `project pm-mcp-clients` | 0 | finding CR2-022: "Work: 0 plans · 0 epics" while `projects` prints "needs you: 2   3 plans · 1 epic" |
| `project pm-mcp-clients` (de) | 0 | finding CR2-022: "Work: 0 plans · 0 epics" while `projects` prints "needs you: 2   3 plans · 1 epic" |
| `reports` | 0 | finding CR2-285, CR2-048: subjects cut in the pipe |
| `reports --json` | 0 | works |
| `reports open rep-0142` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: open"), not what it acts on |
| `system` | 0 | works |
| `system` (de) | 0 | works |
| `system --json` | 0 | works |
| `config show` | 0 | works |
| `config check /tmp --json` | 1 | works |
| `config` | 0 | works |
| `config` (de) | 0 | works |
| `config --no-input` | 2 | finding CR2-218: the option is refused although the command model lists it as common |
| `credentials status github` | 0 | finding CR2-032: "entry  GitHub", no status |
| `roles list` | 1 | could not be tried: the mock has no route; the refusal itself is on stderr with exit 1 |
| `client status` | 0 | works |
| `client status` (de) | 0 | works |
| `web` | 0 | finding CR2-299: one line of 312 characters with sub-commands |
| `web qr` | 1 | works |
| `web pair` | 4 | works |
| `answer Q-007 2` | 4 | works |
| `answer Q-007 2` (de) | 4 | works |
| `answer Q-007` | 4 | works |
| `answer Q-007 --no-input` | 4 | works |
| `answer Q-012 --no-input` | 4 | works |
| `answer Q-999 1` | 4 | works |
| `answer Q-999 1` (de) | 4 | works |
| `plan pause fix-relay` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: pause"), not what it acts on |
| `plan pause fix-relay --no-input` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: pause"), not what it acts on |
| `plan cancel fix-relay --no-input` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: cancel"), not what it acts on |
| `plan cancel fix-relay --yes` | 2 | works |
| `plan cancel fix-relay --yes` (de) | 2 | works |
| `plan add --project pm-mcp-clients --no-input` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: add"), not what it acts on |
| `plan add --project pm-mcp-clients` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: add"), not what it acts on |
| `project add /git/new-service --no-input` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: add"), not what it acts on |
| `runtime stop --no-input` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: stop"), not what it acts on |
| `runtime stop --no-input` (de) | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: stop"), not what it acts on |
| `cleanup --no-input` | 4 | works |
| `cleanup` | 4 | works |
| `sweep` | 1 | could not be tried: the mock has no route; the refusal itself is on stderr with exit 1 |
| `plan settings fix-relay` | 0 | finding CR2-242: four equal lines "Change a value:" |
| `plan settings fix-relay` (de) | 0 | finding CR2-242: four equal lines "Change a value:" |
| `plan settings fix-relay --no-input` | 0 | finding CR2-242: four equal lines "Change a value:" |
| `config models --no-input` | 2 | finding CR2-218: the option is refused although the command model lists it as common |
| `credentials set github --no-input` | 4 | finding CR2-397: the refusal is right and complete, but names the last word only ("refused here: set"), not what it acts on |
| `bogus` | 2 | works |
| `bogus` (de) | 2 | works |
| `(none)` | 0 | finding CR2-306: nothing at all is printed |
| `--version` | 0 | works |
| `--help` | 0 | works |

## The native binary

The binary was built from the reviewed commit with GraalVM 25 on macOS (arm64, 30 MB). It starts, and it ran every command, dialogue and full-screen view that was given to it.

A sample of 27 rows was captured from it at 80x24 in English with the same harness, and compared with the captures of the Java run, text and attributes, step by step: `V-ROOT` (help and a wrong command), `V-cleanup`, `V-client`, `V-config`, `V-credentials`, `V-epic`, `V-epic-findings`, `V-find`, `V-needs`, `V-plan`, `V-plan-report`, `V-plans`, `V-projects`, `V-questions`, `V-reports`, `V-status`, `V-system`, `S11`, `S20`, `N20`, `U021`, `D051`, `D088`, `D104`, `D116`, `M-onboarding-auto.scan`, `M-projects-and-start-start.pull-request`. Times, ages and the port of the mock were left out of the comparison. **All 27 look the same**; the only cells that differ are the seconds of one time in `N20`, which the mock writes. Tab completion and the hidden entry of a token, with and without `TERM=dumb`, are the same as well.

**In German it does not look the same.** 26 rows were captured in German as well: 20 are equal to the Java run, 6 differ, all in the same two ways. The native binary writes months in English (`15. Oct` for `15. Okt.`) and a point for the decimal comma (`3.86 Mio.` for `3,86 Mio.`) (CR2-309). Every other German picture of this review comes from the Java run, so it shows the right form.

Five recordings change the window size after a key was pressed: three of the overview (`rs-grow`, `rs-shrink`, `rs-small`), one of a plan (`rs-plan`) and one of the project list (`rs-explorer`). A sixth (`rs-same`) sets the same size again, as a control. Under Java nearly all of these views end there, already at an unchanged size, which is a limit of the harness. On the native binary the view stays every time and draws itself anew, whole and without leftovers: the overview and the plan larger and smaller, the project list larger. This was read from the screens replayed from the recorded output (`raw/fixed/native`); the harness's own screen files in `raw/native` do not follow a resize. In the plan and in the project list the selection stays where it was. In the overview it moves to another entry between 120 and 80 columns (CR2-327), and below 60 columns the counts go without a word (CR2-345).

The pictures of the German rows and of these recordings carry `native` in their name; the captures of the 27 English rows lie in `raw/native`.

## What could not be tried

| What | Why |
|---|---|
| `Ctrl+Z` and coming back with `fg` | The harness has no shell with job control. |
| The runtime comes back after a loss | The harness can stop the mock runtime and not start it again under the same address. The loss itself, and the return of the event stream alone, were tried. |
| A runtime lost while a decision or a start is open | The client then tries to start a runtime and refuses, because the harness runs it under Java and not as an installed program. |
| A plan that gets a new version, and a plan that ends, while its view is open | The mock's new version equals the old one, and the plan that ends stands in no band of the overview. |
| A resize after a key was pressed, in the epic, the reports and the system view | The harness changes the size by opening the terminal from outside. Under Java that opening alone, at an unchanged size, ended the view in four control runs, so its end after a resize says nothing about the client. On the native binary the overview, a plan and the project list were resized (see above), these views were not. |
| A slow answer outside the chat | The mock can delay the answers of a chat only. |
| Steps 3 to 9 of enrolling a project in one go | The mock ends after step 2. |
| `sweep`, `client install`, `client update`, `client remove`, archiving an epic, deleting a credential, `plan findings` with a finding, watches of a plan | The mock has no route for them. Their help and their refusals were looked at. |
| The memory of consents in every aspect | The mock serves it for two aspects. |

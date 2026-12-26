# Coverage

What was looked at, row by row, and how it was judged. The list was written before the first screen was opened, from five sources. A row that several sources name stands once, under the first of them.

How the counts of the sources add up:

| Source | Holds | In the list |
|---|---|---|
| a. The client's own `--help` | 103 verbs and sub-verbs, read from the help of the program and of every group, and the program itself | each has a row (104). `plan timeline`, which the design names and the help does not, has a row that shows the refusal. Other names that the design or older documents use (`tui`, `onboard`, `sweep list`, `catalogue set` and more) were asked for their help; each is answered with the help of its group or of the program |
| b. Views, dialogues, menus, overlays, prompts, notices, lists of candidates | 125 | each has a row |
| c. The scenarios of the mock | 223 states in six scenarios | 214 have a row; the 9 states of `designer` belong to the process designer, which only the web app has (01-commands.adoc, _No designer_) |
| d. The design and the use cases | 837 entries read out of `doc/design/terminal-client/` and `doc/design/shared/`, and 101 use cases of the product documentation, read at its `origin/main` | each entry is listed at the end of this file with its row, or with the reason why no screen shows it |
| e. The first review | `S01` to `S59` | each has a row |

| Source | Rows |
|---|---|
| a. Verbs and sub-verbs of the client, with every option that changes the screen | 104 |
| b. Full-screen views, overlays and dialogues | 125 |
| c. States of the six scenarios of the mock (223) | 214 |
| d. Screens, states and messages the design and the use cases promise | 197 |
| e. The walk list of the first review, `S01`–`S59` | 0 |
| **All** | **640** |

## The walk list

640 rows with 950 states: a row has more than one state when the screen after a key, a wrong call or an option is a picture of its own (`V-plan-cancel~reason` is the state `reason` of the row `V-plan-cancel`). Every state was captured at 80×24, 120×40 and 200×50 in English and German, at 80×24 in English with `NO_COLOR=1`, `LANG=C` and `TERM=dumb`, and at 60×20, each drawn on a dark and on a light background.

- **Names of the rows:** `V-` and a verb is a command (source a), `S` a screen of the first review (e), `N` a view, overlay, menu or notice (b), `D` and `U` a state or a message of the design and of the use cases (d), `M-` a scenario and one of its states (c). After `~` stands the state of the row.
- **Pictures** counts the pictures of the row in all sizes, languages and modes. None is missing: each state has its picture in each variant, also where the variant shows only a refusal, as `TERM=dumb` does for a full-screen view.
- **Opened at full size** names what was opened as a picture of its own. Everything else of the row was looked at on contact sheets, where a capture that differed from the others was opened as well. What a sheet cannot show, a single wrong character for example, may have been missed there.
- **Scores** are, in this order, consistency, completeness, correctness, UX, lack of bugs, ambiguity: 0 unusable, 1 poor, 2 rough, 3 good, 4 exemplary. `-` means that the dimension says nothing about the row. The evidence for each score is in the second half of this file. The scores judge the row alone; a finding that came from a comparison between screens, from the first review or from a sequence of keys stands in the verdict and does not change them.
- **Verdict** is `ok`, or the findings of the row.

### Overview, needs, running work

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-status | a | verb status | `status --help`; `status`; `status --by epic`; `status --ended`; `status --json`; `status --project pm-mcp-clients`; `status --watch`; `status --no-such-option` | running-work | 194 | 80 en, 80 de, 120 en of 8 states; rest sheet of all 8 states | 2 2 3 2 2 2 | CR2-044, CR2-046, CR2-053, CR2-063, CR2-069, CR2-070, CR2-097, CR2-211, CR2-255, CR2-265, CR2-298, CR2-303, CR2-335, CR2-336, CR2-341, CR2-348, CR2-366 |
| V-plans | a | verb plans | `plans --help`; `plans`; `plans --by epic`; `plans --ended`; `plans --json`; `plans --project pm-mcp-clients`; `plans --project nope` | running-work | 146 | 80 en, 80 de, 120 en of 7 states; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 1 2 2 2 | CR2-044, CR2-049, CR2-052, CR2-053, CR2-054, CR2-061, CR2-062, CR2-069, CR2-070, CR2-072, CR2-076, CR2-077, CR2-078, CR2-084, CR2-091, CR2-099, CR2-100, CR2-211, CR2-255, CR2-265, CR2-298, CR2-337, CR2-338, CR2-341, CR2-342, CR2-346, CR2-348, CR2-393, CR2-394 |
| V-needs | a | verb needs | `needs --help`; `needs`; `needs --all`; `needs --json`; `needs --page 2`; `needs --page 99` | running-work; running-work overview.empty | 142 | 80 en, 80 de, 120 en of 7 states; rest sheet of all 7 states | 3 3 3 3 3 2 | CR2-044, CR2-063, CR2-064, CR2-069, CR2-070, CR2-211, CR2-255, CR2-298, CR2-303 |
| V-find | a | verb find | `find --help`; `find relay`; `find relay --print`; `find 214`; `find nothing-here`; `find` | running-work | 122 | 80 en, 80 de, 120 en of 6 states; rest sheet of all 6 states | 3 2 4 3 3 3 | CR2-045, CR2-098, CR2-211, CR2-255, CR2-298, CR2-303, CR2-372 |
| V-questions | a | verb questions | `questions --help`; `questions`; `questions --json`; `questions --plan fix-relay`; `questions --plan nope` | running-work; running-work decisions.open; running-work overview.empty | 122 | 80 en, 80 de, 120 en of 6 states; rest sheet of all 6 states | 2 3 1 2 3 1 | CR2-071, CR2-087, CR2-089, CR2-211, CR2-255, CR2-344 |
| S13 | b,e | the overview | `plans` | running-work | 26 | 80 en, 80 de, 120 en; rest sheet of main | 3 3 3 3 3 3 | CR2-044, CR2-061, CR2-062, CR2-064, CR2-069, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-298, CR2-337, CR2-346 |
| S14 | b,e | its help overlay | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 2 2 3 2 | CR2-062, CR2-092, CR2-101, CR2-298, CR2-355, CR2-367 |
| S15 | b,e | what waits on a row (!) | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; LANG=C opened alone | 2 3 3 3 3 3 | CR2-044, CR2-067, CR2-069, CR2-070, CR2-101, CR2-336 |
| S16 | b,e | ended work | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 3 3 2 2 | CR2-043, CR2-044, CR2-052, CR2-053, CR2-054, CR2-077, CR2-078, CR2-091, CR2-099, CR2-101, CR2-298, CR2-341, CR2-393, CR2-394 |
| S19 | b,e | the empty overview | `plans` | running-work overview.empty | 20 | 80 en, 80 de, 120 en; rest sheet of main | 2 2 2 1 3 2 | CR2-075, CR2-082, CR2-099, CR2-298, CR2-352 |
| S49 | b,e | status | `status` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 2 2 3 2 2 2 | CR2-043, CR2-044, CR2-046, CR2-063, CR2-069, CR2-070, CR2-298, CR2-335, CR2-336, CR2-342, CR2-348, CR2-366, CR2-371 |
| S50 | b,e | needs | `needs` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet of main | 3 3 3 3 2 2 | CR2-044, CR2-063, CR2-064, CR2-069, CR2-070, CR2-298 |
| S51 | b,e | a plan printed | `plan fix-relay --print` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 2 3 3 3 3 3 | CR2-043, CR2-055, CR2-118, CR2-298, CR2-393 |
| S52 | b,e | find | `find relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 2 4 3 3 3 | CR2-098, CR2-298 |
| S53 | b,e | the shell help | `--help` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet of main | 2 3 3 3 3 3 | CR2-211, CR2-255, CR2-265, CR2-298 |
| S54 | b,e | the system printed | `system` | reports-and-system system.running | 24 | 80 en, 80 de, 120 en; rest sheet of main | 2 4 3 2 3 2 | CR2-047, CR2-118, CR2-298, CR2-387, CR2-389 |
| S55 | b,e | the reports printed | `reports` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 2 3 3 2 2 3 | CR2-048, CR2-118, CR2-264 |
| S58 | b,e | q leaves the overview | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 4 4 4 4 4 | CR2-044, CR2-078, CR2-336 |
| S59 | b,e | the left arrow in the overview | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 3 3 3 | CR2-044, CR2-061, CR2-062, CR2-069, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-101, CR2-336, CR2-337, CR2-346 |
| N01 | b,d | a need group unfolded | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; 60x20 opened alone; captured text read for some of them | 2 2 2 2 4 2 | CR2-044, CR2-046, CR2-061, CR2-063, CR2-065, CR2-066, CR2-069, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-101, CR2-264, CR2-298, CR2-337, CR2-346, CR2-347 |
| N02 | b,d | the second band selected with Tab | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 3 3 4 3 2 3 | CR2-044, CR2-046, CR2-061, CR2-063, CR2-069, CR2-070, CR2-072, CR2-078, CR2-080, CR2-099, CR2-100, CR2-101, CR2-264, CR2-298, CR2-337, CR2-346, CR2-347 |
| N03 | b,d | the filter being typed | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 1 2 3 1 | CR2-003, CR2-044, CR2-046, CR2-059, CR2-063, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-101, CR2-298, CR2-347 |
| N04 | b,d | the filter applied | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 1 2 3 2 | CR2-003, CR2-044, CR2-046, CR2-059, CR2-063, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-101, CR2-264, CR2-298, CR2-347 |
| N05 | b,d | a filter with no match | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 2 1 3 1 3 2 | CR2-046, CR2-059, CR2-060, CR2-063, CR2-099, CR2-101, CR2-271, CR2-298, CR2-347 |
| N06 | b,d | the actions menu on a need | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 3 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-063, CR2-069, CR2-070, CR2-072, CR2-078, CR2-080, CR2-081, CR2-099, CR2-100, CR2-101, CR2-264, CR2-298, CR2-337, CR2-346, CR2-347 |
| N07 | b,d | the actions menu on a running plan | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-063, CR2-069, CR2-070, CR2-072, CR2-078, CR2-080, CR2-081, CR2-099, CR2-100, CR2-101, CR2-264, CR2-298, CR2-337, CR2-346, CR2-347 |
| N08 | b,d | the event stream lost | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 3 4 3 3 4 | CR2-044, CR2-046, CR2-061, CR2-062, CR2-063, CR2-069, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-101, CR2-264, CR2-298, CR2-337, CR2-346, CR2-347 |
| N09 | b,d | grouped by epic | `plans --by epic` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 2 1 2 2 3 2 | CR2-044, CR2-049, CR2-061, CR2-062, CR2-069, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-298, CR2-337, CR2-346 |
| N10 | b,d | one project | `plans --project pm-mcp-clients` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 3 4 3 3 3 | CR2-076, CR2-078, CR2-099, CR2-298, CR2-338, CR2-342, CR2-348, CR2-393, CR2-394 |
| N11 | b,d | the last page of a long list | `plans` | running-work work.long-list | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 3 2 3 | CR2-044, CR2-046, CR2-061, CR2-063, CR2-069, CR2-070, CR2-073, CR2-078, CR2-080, CR2-099, CR2-100, CR2-101, CR2-264, CR2-298, CR2-337, CR2-346, CR2-347 |
| N12 | b,d | twenty running plans | `plans` | running-work work.twenty-running | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 2 4 3 3 3 | CR2-044, CR2-061, CR2-062, CR2-069, CR2-070, CR2-078, CR2-099, CR2-100, CR2-298, CR2-337, CR2-346 |
| N32 | b,d | ended work, one plan opened | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 1 3 2 2 2 | CR2-044, CR2-052, CR2-053, CR2-054, CR2-077, CR2-078, CR2-083, CR2-091, CR2-099, CR2-101, CR2-298, CR2-336, CR2-341, CR2-393, CR2-394 |
| N63 | b,d | the narrow row menu: open (o) on a need | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 3 2 2 2 | CR2-004, CR2-007, CR2-055, CR2-074, CR2-078, CR2-079, CR2-099, CR2-101, CR2-333, CR2-336, CR2-342, CR2-354 |
| D003 | d | status followed as JSON lines | `status --watch --json` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 4 4 4 3 4 | CR2-298, CR2-340 |
| D060 | d | a pausing plan in the overview | `plans` | running-work control.pause | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 1 2 3 2 2 | CR2-044, CR2-046, CR2-061, CR2-069, CR2-070, CR2-072, CR2-078, CR2-080, CR2-099, CR2-100, CR2-101, CR2-108, CR2-336, CR2-337, CR2-346, CR2-347 |
| D062 | d | the view opens where it was left | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 4 4 4 3 | CR2-046, CR2-076, CR2-078, CR2-099, CR2-298, CR2-308, CR2-336, CR2-342, CR2-348, CR2-394 |
| D063 | d | ended work: the older pages | `plans --ended` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; LANG=C opened alone | 2 3 4 3 3 2 | CR2-044, CR2-053, CR2-054, CR2-077, CR2-078, CR2-091, CR2-099, CR2-101, CR2-298, CR2-341, CR2-347, CR2-393, CR2-394 |
| D064 | d | no ended work | `plans --ended` | running-work overview.empty | 20 | 80 en, 80 de, 120 en; rest sheet of main | 2 1 1 1 3 2 | CR2-051, CR2-075, CR2-082, CR2-099, CR2-298, CR2-339, CR2-352 |
| D140 | d | an ended plan found by its name | `find codeberg` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 3 4 4 4 3 | CR2-053, CR2-098, CR2-298 |
| M-running-work-running_work.active | c | state running_work.active of running-work | `plans` | running-work running_work.active | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-062, CR2-063, CR2-064, CR2-069, CR2-070, CR2-072, CR2-078, CR2-101, CR2-298, CR2-335, CR2-336, CR2-337 |
| M-running-work-overview.running | c | state overview.running of running-work | `plans` | running-work overview.running | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-062, CR2-063, CR2-064, CR2-069, CR2-070, CR2-072, CR2-078, CR2-101, CR2-298, CR2-335, CR2-336, CR2-337 |
| M-running-work-overview.empty | c | state overview.empty of running-work | `plans` | running-work overview.empty | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 1 1 2 1 | CR2-075, CR2-082, CR2-298, CR2-335 |
| M-running-work-overview.setup-only | c | state overview.setup-only of running-work | `questions` | running-work overview.setup-only | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 3 4 3 1 2 | CR2-044, CR2-061, CR2-062, CR2-070, CR2-071, CR2-087, CR2-089, CR2-298, CR2-344 |
| M-running-work-overview.plan-ending | c | state overview.plan-ending of running-work | `plan drop-legacy-api` | running-work overview.plan-ending | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 2 3 2 2 1 | CR2-007, CR2-044, CR2-061, CR2-062, CR2-070, CR2-078, CR2-079, CR2-090, CR2-298 |
| M-running-work-overview.needs-changed | c | state overview.needs-changed of running-work | `plans` | running-work overview.needs-changed | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-062, CR2-063, CR2-064, CR2-067, CR2-069, CR2-070, CR2-072, CR2-078, CR2-101, CR2-298, CR2-335, CR2-336, CR2-337 |
| M-running-work-overview.needs-resolved | c | state overview.needs-resolved of running-work | `plans` | running-work overview.needs-resolved | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-062, CR2-063, CR2-064, CR2-067, CR2-069, CR2-070, CR2-072, CR2-078, CR2-101, CR2-298, CR2-335, CR2-336, CR2-337 |
| M-running-work-overview.plan-started | c | state overview.plan-started of running-work | `plans` | running-work overview.plan-started | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-062, CR2-063, CR2-064, CR2-069, CR2-070, CR2-072, CR2-078, CR2-101, CR2-298, CR2-335, CR2-336, CR2-337 |
| M-running-work-process.running | c | state process.running of running-work | `plan fix-relay` | running-work process.running | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 2 2 2 1 | CR2-007, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-298, CR2-333 |
| M-running-work-process.phase.init | c | state process.phase.init of running-work | `plan fix-relay` | running-work process.phase.init | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 1 | CR2-007, CR2-057, CR2-078, CR2-079, CR2-101, CR2-298 |
| M-running-work-process.phase.refine | c | state process.phase.refine of running-work | `plan fix-relay` | running-work process.phase.refine | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 1 | CR2-007, CR2-057, CR2-078, CR2-079, CR2-101, CR2-298 |
| M-running-work-process.phase.outline | c | state process.phase.outline of running-work | `plan fix-relay` | running-work process.phase.outline | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 1 | CR2-007, CR2-057, CR2-078, CR2-079, CR2-101, CR2-102, CR2-298 |
| M-running-work-process.phase.plan | c | state process.phase.plan of running-work | `plan fix-relay` | running-work process.phase.plan | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 1 | CR2-007, CR2-057, CR2-078, CR2-079, CR2-101, CR2-298 |
| M-running-work-process.phase.execute | c | state process.phase.execute of running-work | `plan fix-relay` | running-work process.phase.execute | 20 | 80 en, 80 de, 120 en; rest sheet | 1 2 3 2 2 1 | CR2-007, CR2-057, CR2-078, CR2-079, CR2-090, CR2-101, CR2-298, CR2-333, CR2-343 |
| M-running-work-process.phase.sanity-check | c | state process.phase.sanity-check of running-work | `plan fix-relay` | running-work process.phase.sanity-check | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 1 | CR2-007, CR2-057, CR2-078, CR2-079, CR2-101, CR2-298 |
| M-running-work-process.phase.finalize | c | state process.phase.finalize of running-work | `plan fix-relay` | running-work process.phase.finalize | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 1 | CR2-007, CR2-057, CR2-078, CR2-079, CR2-101, CR2-298 |
| M-running-work-process.loopback | c | state process.loopback of running-work | `plan fix-relay` | running-work process.loopback | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 2 2 1 | CR2-007, CR2-045, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-112, CR2-298, CR2-333 |
| M-running-work-process.nested-3-deep | c | state process.nested-3-deep of running-work | `plan fix-relay` | running-work process.nested-3-deep | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 2 3 1 | CR2-007, CR2-050, CR2-057, CR2-078, CR2-079, CR2-101, CR2-298, CR2-333 |
| M-running-work-process.pruned-lane | c | state process.pruned-lane of running-work | `plan docs-typo` | running-work process.pruned-lane | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 3 3 2 | CR2-078, CR2-079, CR2-101, CR2-298, CR2-333 |
| M-running-work-process.new-version | c | state process.new-version of running-work | `plan fix-relay` | running-work process.new-version | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 2 2 2 1 | CR2-007, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-298, CR2-333 |
| M-running-work-process.failed-tool | c | state process.failed-tool of running-work | `plan fix-relay --activity TASK-003` | running-work process.failed-tool | 20 | 80 en, 80 de, 120 en; rest sheet | 3 3 4 3 4 3 | CR2-110, CR2-298 |
| M-running-work-process.off-track | c | state process.off-track of running-work | `plan fix-relay --activity TASK-003` | running-work process.off-track | 20 | 80 en, 80 de, 120 en; rest sheet | 3 3 4 3 4 3 | CR2-110, CR2-298 |
| M-running-work-process.ended-task | c | state process.ended-task of running-work | `plan fix-relay --activity TASK-001` | running-work process.ended-task | 20 | 80 en, 80 de, 120 en; rest sheet | 3 3 4 3 4 3 | CR2-110, CR2-298 |
| M-running-work-process.tokens-complete | c | state process.tokens-complete of running-work | `plan fix-relay --tokens` | running-work process.tokens-complete | 20 | 80 en, 80 de, 120 en; rest sheet | 1 1 3 2 1 2 | CR2-001, CR2-088, CR2-101, CR2-118, CR2-298 |
| M-running-work-process.tokens-partial | c | state process.tokens-partial of running-work | `plan fix-relay --tokens` | running-work process.tokens-partial | 20 | 80 en, 80 de, 120 en; rest sheet | 1 1 3 2 1 1 | CR2-001, CR2-057, CR2-088, CR2-101, CR2-118, CR2-298 |
| M-running-work-process.tokens-none | c | state process.tokens-none of running-work | `plan fix-relay --tokens` | running-work process.tokens-none | 20 | 80 en, 80 de, 120 en; rest sheet | 1 1 3 2 1 2 | CR2-001, CR2-088, CR2-101, CR2-118, CR2-298 |
| M-running-work-process.tokens-not-measured | c | state process.tokens-not-measured of running-work | `plan fix-relay --tokens` | running-work process.tokens-not-measured | 20 | 80 en, 80 de, 120 en; rest sheet | 1 1 0 2 1 0 | CR2-001, CR2-002, CR2-088, CR2-101, CR2-118, CR2-298 |
| M-running-work-intent.ready | c | state intent.ready of running-work | `plan fix-relay` | running-work intent.ready | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 2 2 2 1 | CR2-007, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-102, CR2-298, CR2-333 |
| M-running-work-decisions.open | c | state decisions.open of running-work | `questions` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 1 2 | CR2-071, CR2-087, CR2-089, CR2-298, CR2-344 |
| M-running-work-process.ended-plan | c | state process.ended-plan of running-work | `plan session-log-merged` | running-work process.ended-plan | 20 | 80 en, 80 de, 120 en; rest sheet | 2 1 2 2 3 1 | CR2-009, CR2-078, CR2-298 |
| M-running-work-decisions.answered-elsewhere | c | state decisions.answered-elsewhere of running-work | `questions` | running-work decisions.answered-elsewhere | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 1 2 | CR2-071, CR2-087, CR2-089, CR2-298, CR2-344 |
| M-running-work-decisions.withdrawn | c | state decisions.withdrawn of running-work | `questions` | running-work decisions.withdrawn | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 1 2 | CR2-071, CR2-087, CR2-089, CR2-298, CR2-344 |
| M-running-work-control.ready | c | state control.ready of running-work | `plan drop-legacy-api` | running-work control.ready | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 2 2 1 | CR2-007, CR2-090, CR2-101, CR2-114, CR2-298, CR2-347 |
| M-running-work-control.pause | c | state control.pause of running-work | `plan fix-relay` | running-work control.pause | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 1 2 2 1 | CR2-007, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-108, CR2-114, CR2-298, CR2-333, CR2-347 |
| M-running-work-control.pause-withdrawn | c | state control.pause-withdrawn of running-work | `plan fix-relay` | running-work control.pause-withdrawn | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 2 1 | CR2-007, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-114, CR2-298, CR2-333, CR2-347 |
| M-running-work-control.holds | c | state control.holds of running-work | `plan relay-cursor-order` | running-work control.holds | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 3 2 2 | CR2-007, CR2-086, CR2-090, CR2-101, CR2-114, CR2-298, CR2-347 |
| M-running-work-control.overdue | c | state control.overdue of running-work | `needs` | running-work control.overdue | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 2 3 2 2 2 | CR2-007, CR2-044, CR2-057, CR2-063, CR2-069, CR2-070, CR2-078, CR2-298 |
| M-running-work-control.overdue-clears | c | state control.overdue-clears of running-work | `plan relay-cursor-order` | running-work control.overdue-clears | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 3 2 2 | CR2-007, CR2-057, CR2-078, CR2-086, CR2-090, CR2-101, CR2-114, CR2-298, CR2-347 |
| M-running-work-control.settings | c | state control.settings of running-work | `plan settings fix-relay` | running-work control.settings | 20 | 80 en, 80 de, 120 en; rest sheet | 4 4 4 4 4 3 | CR2-298, CR2-376 |
| M-running-work-control.epic | c | state control.epic of running-work | `epic relay-hardening` | running-work control.epic | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 2 | CR2-018, CR2-056, CR2-057, CR2-063, CR2-069, CR2-070, CR2-148, CR2-150, CR2-256, CR2-298 |
| M-running-work-control.decomposition | c | state control.decomposition of running-work | `epic review relay-hardening` | running-work control.decomposition | 20 | 80 en, 80 de, 120 en; rest sheet | 1 1 2 1 1 1 | CR2-019, CR2-118, CR2-153, CR2-298 |
| M-running-work-control.chat | c | state control.chat of running-work | `plan chat fix-relay` | running-work control.chat | 24 | 80 en, 80 de, 120 en; rest sheet | 4 3 4 3 4 3 | CR2-015, CR2-016, CR2-256, CR2-298 |
| M-running-work-control.review | c | state control.review of running-work | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 4 2 1 3 | CR2-044, CR2-256, CR2-298 |
| M-running-work-control.tokens | c | state control.tokens of running-work | `epic relay-hardening --tokens` | running-work control.tokens | 20 | 80 en, 80 de, 120 en; rest sheet | 2 1 2 2 2 1 | CR2-018, CR2-056, CR2-057, CR2-058, CR2-063, CR2-069, CR2-070, CR2-148, CR2-150, CR2-152, CR2-256, CR2-298 |
| M-running-work-control.archive | c | state control.archive of running-work | `epic archive relay-hardening` | running-work control.archive | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 3 1 3 1 | CR2-159, CR2-216, CR2-272, CR2-298 |
| M-running-work-explorer.long-id | c | state explorer.long-id of running-work | `projects` | running-work explorer.long-id | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 4 3 3 3 | CR2-044, CR2-168, CR2-172, CR2-298 |
| M-running-work-work.long-list | c | state work.long-list of running-work | `plans --project pm-mcp-clients` | running-work work.long-list | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 1 0 2 1 | CR2-044, CR2-061, CR2-062, CR2-063, CR2-069, CR2-070, CR2-078, CR2-085, CR2-298, CR2-335 |
| M-running-work-work.twenty-running | c | state work.twenty-running of running-work | `plans` | running-work work.twenty-running | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 4 2 2 2 | CR2-044, CR2-046, CR2-061, CR2-062, CR2-063, CR2-064, CR2-069, CR2-070, CR2-072, CR2-078, CR2-101, CR2-298, CR2-335, CR2-336, CR2-337 |
| M-running-work-identity.marks-chosen | c | state identity.marks-chosen of running-work | `projects` | running-work identity.marks-chosen | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 1 3 4 2 | CR2-044, CR2-168, CR2-169, CR2-173, CR2-298 |

### Plan, activity, holds

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-plan | a | verb plan | `plan --help`; `plan fix-relay`; `plan fix-relay --print`; `plan fix-relay --all --print`; `plan fix-relay --depth 1 --print`; `plan fix-relay --tokens`; `plan fix-relay --tokens --components`; `plan fix-relay --activity TASK-003`; `plan fix-relay --changes`; `plan fix-relay --changes --file nope.java`; `plan fix-relay --json`; `plan`; `plan nope` | running-work | 266 | 80 en, 80 de, 120 en of 13 states; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 1 1 2 2 2 | CR2-001, CR2-007, CR2-010, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-110, CR2-118, CR2-211, CR2-256, CR2-298, CR2-303, CR2-349, CR2-350, CR2-358, CR2-398 |
| V-plan-add | a | verb plan add | `plan add --help`; `plan add --project pm-mcp-clients`; `plan add --project pm-mcp-clients --description fix`; `plan add`; `plan add --project pm-mcp-clients --no-input`; `plan add --project nope` | projects-and-start | 144 | 80 en, 80 de, 120 en of 6 states; rest sheets of all states | 2 3 3 2 2 2 | CR2-116, CR2-117, CR2-118, CR2-137, CR2-202, CR2-211, CR2-298, CR2-350 |
| V-plan-pause | a | verb plan pause | `plan pause --help`; `plan pause fix-relay`; `plan pause fix-relay --after-task`; `plan pause fix-relay --no-input`; `plan pause nope` | running-work | 100 | 80 en, 80 de, 120 en of 5 states; rest sheets of all states | 2 3 2 3 3 2 | CR2-104, CR2-116, CR2-118, CR2-137, CR2-211, CR2-256, CR2-298, CR2-359 |
| V-plan-start | a | verb plan start | `plan start --help`; `plan start relay-metrics`; `plan start fix-relay`; `plan start nope` | running-work | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 2 3 2 3 2 | CR2-117, CR2-118, CR2-211, CR2-359 |
| V-plan-findings | a | verb plan findings | `plan findings --help`; `plan findings fix-relay`; `plan findings nope` | running-work; running-work control.review | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states; full sheets again | 2 2 3 2 2 2 | CR2-118, CR2-211, CR2-272, CR2-298 |
| V-plan-watches | a | verb plan watches | `plan watches --help`; `plan watches fix-relay`; `plan watches nope` | running-work | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states; full sheets again | 2 2 3 2 2 2 | CR2-118, CR2-211, CR2-272, CR2-298 |
| V-plan-cancel | a | verb plan cancel | `plan cancel --help`; `plan cancel fix-relay`; `plan cancel fix-relay --reason obsolete --keep-pr`; `plan cancel fix-relay --no-input`; `plan cancel nope` | running-work | 100 | 80 en, 80 de, 120 en of 5 states; rest sheets of all states | 2 1 2 1 3 1 | CR2-005, CR2-103, CR2-104, CR2-118, CR2-119, CR2-137, CR2-211, CR2-298, CR2-303, CR2-350, CR2-359 |
| V-plan-abandon | a | verb plan abandon | `plan abandon --help`; `plan abandon relay-metrics`; `plan abandon fix-relay`; `plan abandon nope` | running-work | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 1 2 1 3 1 | CR2-103, CR2-104, CR2-118, CR2-137, CR2-211, CR2-298, CR2-350 |
| V-plan-resolve | a | verb plan resolve | `plan resolve --help`; `plan resolve relay-cursor-order H-0001 --act retry`; `plan resolve fix-relay` | running-work; running-work control.holds | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 1 1 2 1 2 1 | CR2-107, CR2-118, CR2-161, CR2-211, CR2-265, CR2-298, CR2-303, CR2-350 |
| V-plan-settings | a | verb plan settings | `plan settings --help`; `plan settings fix-relay`; `plan settings fix-relay --set posture=full`; `plan settings fix-relay --remove posture`; `plan settings fix-relay --set nope=1` | running-work | 100 | 80 en, 80 de, 120 en of 5 states; rest sheets of all states | 3 2 2 2 3 2 | CR2-105, CR2-118, CR2-211, CR2-242, CR2-298, CR2-350, CR2-359, CR2-376 |
| V-plan-chat | a | verb plan chat | `plan chat --help`; `plan chat fix-relay`; `plan chat fix-relay --no-input`; `plan chat nope` | running-work | 96 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 3 2 2 2 1 | CR2-015, CR2-104, CR2-118, CR2-137, CR2-211, CR2-298, CR2-303 |
| V-plan-report | a | verb plan report | `plan report --help`; `plan report fix-relay`; `plan report fix-relay --tokens`; `plan report session-log`; `plan report nope` | reports-and-system; running-work | 102 | 80 en, 80 de, 120 en of 5 states; rest sheets of all states | 2 3 2 2 1 2 | CR2-044, CR2-111, CR2-117, CR2-118, CR2-211, CR2-270, CR2-286, CR2-298, CR2-386 |
| V-plan-timeline | d | plan timeline, promised by 01-commands | `plan timeline fix-relay`; `plan timeline --help` | running-work | 40 | 80 en, 80 de, 120 en of 2 states; rest sheets of all states | 1 0 1 1 2 1 | CR2-115, CR2-119, CR2-211, CR2-298, CR2-350 |
| S20 | b,e | the plan view | `plan fix-relay` | running-work | 22 | 80 en, 80 de, 120 en; rest sheets of all states | 3 2 2 3 3 2 | CR2-007, CR2-043, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-099, CR2-112, CR2-256, CR2-298 |
| S21 | b,e | Enter on the running task: the activity | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 3 3 3 2 | CR2-101, CR2-106, CR2-110, CR2-112, CR2-298, CR2-358 |
| S22 | b,e | down to a leaf | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 2 2 2 | CR2-101, CR2-106, CR2-110, CR2-113, CR2-298, CR2-358 |
| S23 | b,e | the actions menu | `plan drop-legacy-api` | running-work control.ready | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 3 3 1 | CR2-007, CR2-055, CR2-078, CR2-079, CR2-090, CR2-114, CR2-298, CR2-342 |
| S33 | b,e | a hold, its acts | `plan relay-cursor-order` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 1 1 3 1 | CR2-007, CR2-078, CR2-079, CR2-114, CR2-298 |
| N13 | b,d | its help overlay | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 2 2 2 2 | CR2-044, CR2-101, CR2-298, CR2-347, CR2-354, CR2-355 |
| N14 | b,d | folded with Space | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 2 2 2 2 | CR2-007, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-298, CR2-333, CR2-347, CR2-351, CR2-354 |
| N15 | b,d | where it is (.) | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 2 3 3 2 | CR2-007, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-298, CR2-333, CR2-347 |
| N16 | b,d | the actions menu of a running plan | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 3 3 2 | CR2-007, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-114, CR2-119, CR2-298, CR2-333, CR2-347, CR2-354 |
| N17 | b,d | the changes | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 1 3 2 2 2 2 | CR2-106, CR2-110, CR2-298, CR2-347, CR2-349 |
| N18 | b,d | one changed file | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 1 3 3 2 2 2 | CR2-045, CR2-110, CR2-298, CR2-347, CR2-349 |
| N19 | b,d | the project of the plan (p) | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 3 3 3 | CR2-072, CR2-078, CR2-101, CR2-298, CR2-348, CR2-393 |
| N20 | b,d | help on the activity level | `plan fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 3 3 3 2 | CR2-101, CR2-106, CR2-110, CR2-298, CR2-355, CR2-358, CR2-367 |
| N59 | b,d | cancel: the reason, then the confirmation | `plan cancel fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 2 3 1 | CR2-103 |
| N60 | b,d | pause confirmed | `plan pause fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 3 3 2 | CR2-137, CR2-256, CR2-298 |
| U005 | d | an ended plan: its completion report (c) | `plan session-log-merged` | running-work process.ended-plan | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 1 2 2 | CR2-009, CR2-118, CR2-298 |
| U006 | d | a plan followed with --watch | `plan fix-relay --watch` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 2 2 2 | CR2-007, CR2-057, CR2-118, CR2-298, CR2-357 |
| U029 | d | the actions of a pausing plan | `plan fix-relay` | running-work control.pause | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 3 2 | CR2-007, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-108, CR2-114, CR2-298, CR2-333 |
| U032 | d | the common files of an epic changed | `epic auto relay-hardening --common-files 2` | running-work control.epic | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 2 3 3 4 3 | CR2-359 |
| U033 | d | the archive of an epic that is not through | `epic archive relay-docs-epic` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states; full sheets again | 3 2 3 2 2 2 | CR2-272, CR2-298 |
| U039 | d | the changed file accepted as it is | `plan resolve relay-cursor-order H-0001 --act accept` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 1 2 2 2 4 2 | CR2-005, CR2-359 |
| U040 | d | the acts of an overdue wait | `plan fix-relay` | running-work control.overdue | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 2 3 2 | CR2-007, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-114, CR2-298 |
| U041 | d | the acts of a stalled plan | `plan fix-relay` | running-work control.holds | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 2 3 1 | CR2-007, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-114, CR2-298 |
| D065 | d | a light plan with the phases it skips | `plan docs-typo` | running-work process.pruned-lane | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 3 4 3 3 | CR2-044, CR2-078, CR2-079, CR2-298, CR2-354 |
| D066 | d | a failed tool call | `plan fix-relay` | running-work process.failed-tool | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; 60x20 opened alone | 2 3 3 3 3 2 | CR2-101, CR2-106, CR2-110, CR2-298, CR2-347, CR2-358 |
| D067 | d | a worker off track | `plan fix-relay` | running-work process.off-track | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 3 3 3 2 | CR2-101, CR2-106, CR2-110, CR2-298, CR2-347, CR2-358 |
| D068 | d | the activity of an ended task | `plan fix-relay --activity TASK-001` | running-work process.ended-task | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 3 4 3 | CR2-110, CR2-298 |
| D069 | d | the activity of a task followed | `plan fix-relay --activity TASK-003 --watch` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 3 2 3 2 | CR2-110, CR2-298, CR2-357, CR2-358 |
| D070 | d | changes that are not captured yet | `plan drop-legacy-api` | running-work control.ready | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 2 3 3 | CR2-090, CR2-101, CR2-110, CR2-298, CR2-347, CR2-352 |
| D071 | d | changes whose commit is gone | `plan docs-typo` | running-work process.pruned-lane | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 2 3 3 | CR2-101, CR2-110, CR2-298, CR2-347, CR2-352 |
| D072 | d | an ended plan | `plan session-log-merged` | running-work process.ended-plan | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 2 2 3 2 | CR2-009, CR2-078, CR2-118, CR2-298, CR2-354 |
| D073 | d | the acts of an ended plan | `plan session-log-merged` | running-work process.ended-plan | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 1 1 3 1 | CR2-009, CR2-078, CR2-109, CR2-114, CR2-118, CR2-119, CR2-298, CR2-347, CR2-354 |
| D097 | d | the menu of a paused plan | `plan relay-metrics` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 3 3 2 | CR2-007, CR2-055, CR2-078, CR2-090, CR2-101, CR2-114, CR2-118, CR2-298, CR2-347, CR2-354 |
| D098 | d | a pause withdrawn: plan start while pausing | `plan start fix-relay` | running-work control.pause | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 2 4 2 | CR2-359 |
| D099 | d | cancel: the pull request, then the last question | `plan cancel fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 1 3 3 3 2 | CR2-103, CR2-119 |
| D100 | d | the next plan: raised by one and started | `epic next relay-hardening` | running-work control.epic | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 3 4 3 | CR2-359 |
| D101 | d | an epic ended: its running plans | `epic cancel relay-hardening` | running-work control.epic | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 1 0 1 0 3 1 | CR2-017, CR2-359 |
| D102 | d | automatic off | `epic auto relay-hardening off` | running-work control.epic | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 3 4 2 | CR2-118, CR2-359 |
| D103 | d | the plan aborted on an integrity hold | `plan resolve relay-cursor-order H-0001 --act abort` | running-work control.holds | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 1 1 0 1 4 0 | CR2-005, CR2-006, CR2-359 |
| D104 | d | the acts of a held plan | `plan relay-docs` | running-work control.holds | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 2 3 1 | CR2-007, CR2-090, CR2-114, CR2-118, CR2-119, CR2-298, CR2-347, CR2-354 |
| D143 | d | a revision from the chat, in the head | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 2 3 3 2 | CR2-007, CR2-015, CR2-044, CR2-055, CR2-057, CR2-074, CR2-078, CR2-079, CR2-101, CR2-120, CR2-298 |

### Decisions and chat

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-answer | a | verb answer | `answer --help`; `answer Q-007`; `answer Q-007 2`; `answer Q-007 --words rebase`; `answer WR-2 --action waive --reason flaky`; `answer Q-012 --no-input`; `answer Q-007 9`; `answer Q-999 1` | running-work; running-work decisions.open | 192 | 80 en, 80 de, 120 en of 8 states; rest sheet of all 8 states | 2 2 1 2 2 2 | CR2-011, CR2-012, CR2-014, CR2-125, CR2-137, CR2-211, CR2-255, CR2-265, CR2-298, CR2-303, CR2-360 |
| S28 | b,e | a decision, one part | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 2 4 3 3 3 | CR2-014, CR2-137, CR2-298, CR2-360 |
| S29 | b,e | a decision in parts | `answer Q-012` | running-work decisions.open | 24 | 80 en, 80 de, 120 en; rest sheet of main | 3 2 4 3 3 3 | CR2-014, CR2-137, CR2-298 |
| S30 | b,e | a decision that cannot be undone | `answer Q-009` | running-work decisions.open | 24 | 80 en, 80 de, 120 en; rest sheet of main | 4 2 4 3 3 3 | CR2-014, CR2-137, CR2-298 |
| S31 | b,e | a waiver request | `answer WR-2` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 3 4 4 3 3 | CR2-298 |
| S32 | b,e | the chat before a decision | `answer Q-007` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; LANG=C opened alone | 3 3 3 3 3 3 | CR2-015, CR2-126, CR2-137, CR2-256, CR2-298, CR2-360 |
| S41 | b,e | the chat with the planning role | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; sheet; 200 de, LANG=C, dumb and 60x20 text read | 3 3 4 3 4 2 | CR2-015, CR2-298 |
| N47 | b,d | the evidence (?) | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 1 3 2 3 2 | CR2-014, CR2-127, CR2-137, CR2-298, CR2-360, CR2-380 |
| N48 | b,d | the hidden recommendation shown (?r) | `answer Q-009` | running-work decisions.open | 24 | 80 en, 80 de, 120 en; rest sheet of main | 4 2 4 4 3 3 | CR2-014, CR2-137, CR2-298 |
| N49 | b,d | the second part | `answer Q-012` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 4 3 3 4 | CR2-014, CR2-137, CR2-298 |
| N50 | b,d | own words, read back | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 3 3 4 3 3 | CR2-137, CR2-298, CR2-360 |
| N51 | b,d | a key that is not offered | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet of main | 4 4 4 3 3 3 | CR2-137, CR2-298, CR2-360 |
| N52 | b,d | the answer given | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 3 4 4 3 4 | CR2-137, CR2-298, CR2-360 |
| N53 | b,d | the waiver granted: the reason asked | `answer WR-2` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 3 4 3 | CR2-298 |
| N54 | b,d | left for later | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 4 4 4 3 4 | CR2-137, CR2-298, CR2-360 |
| N55 | b,d | a machine decision | `answer Q-016` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 2 2 2 3 3 2 | CR2-014, CR2-118, CR2-128, CR2-130, CR2-137, CR2-298 |
| N56 | b,d | an epic decision | `answer Q-015` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 4 2 4 3 3 3 | CR2-014, CR2-137, CR2-298 |
| N57 | b,d | a project decision | `answer Q-031` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet of main | 3 2 4 3 3 3 | CR2-014, CR2-130, CR2-137, CR2-298 |
| N58 | b,d | a question and its reply | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 2 3 2 | CR2-015, CR2-016, CR2-132, CR2-136, CR2-298 |
| U007 | d | none of the options fits | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 3 4 3 3 4 | CR2-137, CR2-298, CR2-360 |
| U008 | d | a note added, then the option | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 3 4 3 3 4 | CR2-137, CR2-298, CR2-360 |
| U009 | d | the waiver declined: the reason asked | `answer WR-3` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 4 4 4 3 4 | CR2-298 |
| U030 | d | the chat about an ended plan | `plan chat docs-typo` | running-work | 24 | 80 en, 80 de, 120 en | 3 3 4 3 2 3 | CR2-118, CR2-256, CR2-298 |
| U031 | d | an act asked in the chat | `plan chat fix-relay` | running-work control.chat | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 2 3 2 | CR2-015, CR2-016, CR2-132, CR2-136, CR2-298 |
| D055 | d | one option explained (?2) | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 4 2 4 3 3 3 | CR2-014, CR2-137, CR2-298, CR2-360, CR2-385 |
| D056 | d | not reversible: the confirmation | `answer Q-009` | running-work decisions.open | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 1 1 3 1 | CR2-013, CR2-014, CR2-221, CR2-298, CR2-381, CR2-385 |
| D058 | d | none fits: the reason sent | `answer Q-007` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 3 2 4 | CR2-137, CR2-221, CR2-298, CR2-359, CR2-360 |
| D059 | d | a waiver granted and recorded | `answer WR-2` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 4 4 3 | CR2-298 |
| D108 | d | a proposed change rejected | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 4 3 2 2 | CR2-015, CR2-132, CR2-256, CR2-298, CR2-303 |
| D109 | d | a reply still being written, stopped | `plan chat relay-docs` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 2 2 2 2 | CR2-016, CR2-133 |
| D110 | d | ended work: a follow-up plan proposed | `plan chat docs-typo` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 2 2 2 | CR2-016, CR2-118, CR2-131, CR2-136, CR2-256, CR2-298 |
| D128 | d | an empty chat with its starters | `plan chat relay-auth-v2` | running-work | 24 | 80 en, 80 de, 120 en | 3 4 4 3 2 4 | CR2-298 |
| D129 | d | a starter taken by its number | `plan chat relay-auth-v2` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 4 4 3 2 4 | CR2-016, CR2-298 |
| D130 | d | the older turns | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 4 3 3 3 | CR2-015, CR2-132, CR2-256, CR2-298, CR2-303 |
| D131 | d | a new chat | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 4 3 2 2 | CR2-015, CR2-132, CR2-256, CR2-298, CR2-303, CR2-362 |
| D132 | d | an object of a reply opened (o) | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 2 2 2 | CR2-015, CR2-016, CR2-131, CR2-132, CR2-136, CR2-256, CR2-298, CR2-303 |
| D133 | d | a reply with text from outside | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 3 2 2 2 | CR2-015, CR2-016, CR2-131, CR2-132, CR2-136, CR2-298, CR2-303, CR2-359 |
| D134 | d | what happened since the last turn | `plan chat storage-v2` | running-work | 24 | 80 en, 80 de, 120 en | 4 4 4 4 3 4 | CR2-091, CR2-298, CR2-341 |
| D135 | d | the changes the notice names | `plan chat storage-v2` | running-work | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 3 2 2 2 | CR2-091, CR2-134, CR2-298, CR2-341 |
| D136 | d | a proposal overtaken by a new version | `plan chat fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; sheet; raw text read | 2 3 3 2 1 2 | CR2-015, CR2-136, CR2-298 |

### Epic, decomposition, reviews

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-epic | a | verb epic | `epic --help`; `epic relay-hardening`; `epic relay-hardening --tokens`; `epic relay-hardening --all`; `epic relay-hardening --json`; `epic`; `epic nope` | running-work; fully-onboarded | 146 | 80 en, 80 de, 120 en of 7 states | 2 2 2 2 2 2 | CR2-010, CR2-018, CR2-058, CR2-069, CR2-070, CR2-102, CR2-147, CR2-148, CR2-149, CR2-150, CR2-151, CR2-152, CR2-159, CR2-160, CR2-211, CR2-255, CR2-256, CR2-298, CR2-309, CR2-387 |
| V-epic-add | a | verb epic add | `epic add --help`; `epic add --project pm-mcp-clients`; `epic add --project nope` | projects-and-start; projects-and-start start.epic; projects-and-start start.epic-adopt | 96 | 80 en, 80 de, 120 en of 4 states | 3 3 3 3 2 3 | CR2-137, CR2-159, CR2-196, CR2-202, CR2-211, CR2-255, CR2-298 |
| V-epic-next | a | verb epic next | `epic next --help`; `epic next relay-hardening`; `epic next relay-hardening --no-raise`; `epic next nope` | running-work; running-work control.epic | 80 | 80 en, 80 de, 120 en of 4 states; sheet; full sheet opened again | 3 3 3 3 2 3 | CR2-159, CR2-161, CR2-211, CR2-255, CR2-298, CR2-359 |
| V-epic-auto | a | verb epic auto | `epic auto --help`; `epic auto relay-hardening on`; `epic auto relay-hardening`; `epic auto relay-hardening maybe` | running-work; running-work control.epic | 80 | 80 en, 80 de, 120 en of 4 states | 2 1 1 1 2 1 | CR2-024, CR2-144, CR2-211, CR2-255, CR2-298, CR2-303 |
| V-epic-decompose | a | verb epic decompose | `epic decompose --help`; `epic decompose relay-hardening`; `epic decompose nope` | running-work; running-work control.decomposition | 60 | 80 en, 80 de, 120 en of 3 states | 2 1 2 1 2 2 | CR2-019, CR2-118, CR2-153, CR2-211, CR2-255, CR2-298, CR2-303 |
| V-epic-review | a | verb epic review | `epic review --help`; `epic review relay-hardening`; `epic review nope` | running-work; running-work control.decomposition | 60 | 80 en, 80 de, 120 en of 3 states | 2 1 2 1 2 2 | CR2-019, CR2-118, CR2-153, CR2-161, CR2-211, CR2-255, CR2-298, CR2-303 |
| V-epic-instruct | a | verb epic instruct | `epic instruct --help`; `epic instruct relay-hardening --plan relay-cursor-order --instruction split`; `epic instruct relay-hardening` | running-work; running-work control.decomposition | 60 | 80 en, 80 de, 120 en of 3 states; sheet; full sheet opened again | 2 2 3 2 3 1 | CR2-145, CR2-159, CR2-211, CR2-255, CR2-298, CR2-303 |
| V-epic-archive | a | verb epic archive | `epic archive --help`; `epic archive relay-legacy-epic`; `epic archive relay-hardening`; `epic archive nope` | running-work; running-work control.archive | 80 | 80 en, 80 de, 120 en of 4 states; sheet; full sheet opened again | 2 2 2 2 2 2 | CR2-142, CR2-211, CR2-255, CR2-272, CR2-298 |
| V-epic-findings | a | verb epic findings | `epic findings --help`; `epic findings relay-hardening`; `epic findings nope` | running-work; running-work control.review | 62 | 80 en, 80 de, 120 en of 3 states | 3 3 3 2 2 3 | CR2-044, CR2-159, CR2-211, CR2-255, CR2-256, CR2-298 |
| V-epic-watches | a | verb epic watches | `epic watches --help`; `epic watches relay-hardening`; `epic watches nope` | running-work | 60 | 80 en, 80 de, 120 en of 3 states | 2 1 1 1 2 1 | CR2-020, CR2-154, CR2-159, CR2-211, CR2-255 |
| V-epic-chat | a | verb epic chat | `epic chat --help`; `epic chat relay-hardening`; `epic chat nope` | running-work; running-work control.chat | 72 | 80 en, 80 de, 120 en of 3 states | 3 3 3 3 2 3 | CR2-211, CR2-255, CR2-298 |
| V-epic-cancel | a | verb epic cancel | `epic cancel --help`; `epic cancel relay-hardening`; `epic cancel nope` | running-work; running-work control.epic | 60 | 80 en, 80 de, 120 en of 3 states | 2 1 1 1 3 1 | CR2-017, CR2-159, CR2-211, CR2-255, CR2-298 |
| V-recipe | a | verb recipe | `recipe --help`; `recipe`; `recipe --no-such-option` | projects-and-start; projects-and-start start.recipe | 64 | 80 en, 80 de, 120 en of 3 states | 3 3 2 3 3 2 | CR2-211, CR2-255, CR2-298, CR2-303 |
| V-recipe-run | a | verb recipe run | `recipe run --help`; `recipe run --project pm-mcp-clients`; `recipe run audit --project pm-mcp-clients`; `recipe run nope --project pm-mcp-clients` | projects-and-start; projects-and-start start.recipe | 96 | 80 en, 80 de, 120 en of 4 states | 2 2 2 2 2 2 | CR2-137, CR2-158, CR2-196, CR2-211, CR2-255, CR2-298, CR2-364 |
| V-lesson | a | verb lesson | `lesson --help`; `lesson`; `lesson --no-such-option` | projects-and-start | 60 | 80 en, 80 de, 120 en of 3 states | 3 3 3 3 3 3 | CR2-211, CR2-255, CR2-298, CR2-303 |
| V-lesson-check | a | verb lesson check | `lesson check --help`; `lesson check les-0007 --project pm-mcp-clients`; `lesson check --project nope` | projects-and-start; projects-and-start sources.lessons | 72 | 80 en, 80 de, 120 en of 3 states; sheet; full sheet opened again | 2 3 3 3 2 3 | CR2-159, CR2-211, CR2-255, CR2-298, CR2-303, CR2-359 |
| V-lesson-release | a | verb lesson release | `lesson release --help`; `lesson release --lesson les-0007 --project pm-mcp-clients`; `lesson release` | projects-and-start; projects-and-start sources.lessons | 76 | 80 en, 80 de, 120 en of 3 states; sheet; full sheet opened again | 2 2 3 2 2 2 | CR2-146, CR2-159, CR2-211, CR2-255, CR2-298, CR2-303 |
| S24 | b,e | the epic view, full screen | `plan fix-relay` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 2 3 2 3 | CR2-043, CR2-044, CR2-078, CR2-099, CR2-101, CR2-147, CR2-149, CR2-160, CR2-256, CR2-298, CR2-366, CR2-393, CR2-394, CR2-396 |
| S34 | b,e | the findings review | `epic findings relay-hardening` | fully-onboarded | 20 | 80 en, 80 de, 120 en | 3 3 3 3 2 3 | CR2-044, CR2-256, CR2-298 |
| N21 | b,d | its help overlay | `plan fix-relay` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 4 3 3 3 3 | CR2-101, CR2-256, CR2-298, CR2-355, CR2-366, CR2-367 |
| N22 | b,d | the actions menu | `plan fix-relay` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 2 3 3 2 | CR2-044, CR2-101, CR2-114, CR2-140, CR2-160, CR2-256, CR2-298, CR2-366 |
| U010 | d | an epic that is landing | `epic relay-docs-epic` | running-work | 20 | 80 en, 80 de, 120 en | 3 3 3 3 3 3 | CR2-044, CR2-150, CR2-256, CR2-298, CR2-342 |
| U024 | d | one plan of the cut, edited, read back | `epic review relay-hardening` | running-work control.decomposition | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 1 2 2 | CR2-019, CR2-118, CR2-153, CR2-298 |
| U025 | d | a plan added in own words | `epic review relay-hardening` | running-work control.decomposition | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 1 2 2 | CR2-019, CR2-118, CR2-153, CR2-298 |
| U034 | d | a finding dropped: the reason | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 2 1 2 2 | CR2-044, CR2-141, CR2-272, CR2-298, CR2-365 |
| U035 | d | a finding promoted: the drafted plan | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 2 3 2 3 | CR2-044, CR2-298, CR2-303, CR2-365 |
| U036 | d | a finding edited: the read-back | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 2 3 2 3 | CR2-044, CR2-298, CR2-303, CR2-365 |
| U037 | d | the remaining proposals accepted | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 3 3 2 2 | CR2-044, CR2-154, CR2-155, CR2-298 |
| U038 | d | the watches reviewed | `epic watches relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en | 2 1 1 1 2 1 | CR2-020, CR2-154 |
| D093 | d | agreed although a check fails | `epic review relay-hardening` | running-work control.decomposition | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 1 2 2 | CR2-019, CR2-118, CR2-153, CR2-298 |
| D094 | d | a cut whose plans wait for each other | `epic add --project pm-mcp-clients --id storage-migration` | running-work control.decomposition | 24 | 80 en, 80 de, 120 en; sheet; full sheet opened again | 3 2 3 3 3 3 | CR2-137, CR2-298, CR2-303 |
| D105 | d | a finding kept: as a finding or a watch | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 3 2 2 2 | CR2-044, CR2-154, CR2-156, CR2-256, CR2-298 |
| D106 | d | the review finished | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 2 2 2 | CR2-044, CR2-143, CR2-154, CR2-298 |
| D107 | d | a chat about one finding | `epic findings relay-hardening` | running-work control.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 3 3 2 2 | CR2-044, CR2-157, CR2-256, CR2-298 |

### Projects and starting work

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-projects | a | verb projects | `projects --help`; `projects`; `projects --list`; `projects --list --filter core`; `projects --json`; `projects --list --filter zzz` | running-work | 122 | 80 en, 80 de, 120 en of 6 states; rest sheets of all states | 2 2 2 2 2 2 | CR2-078, CR2-168, CR2-169, CR2-173, CR2-255, CR2-271, CR2-298, CR2-303, CR2-372 |
| V-project | a | verb project | `project --help`; `project pm-mcp-clients`; `project nope` | running-work | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 1 1 1 2 2 2 | CR2-022, CR2-255, CR2-371 |
| V-project-add | a | verb project add | `project add --help`; `project add /git/new-service`; `project add /git/new-service --pilot`; `project add /git/new-service --no-input`; `project add /no/such/dir` | projects-and-start | 100 | 80 en, 80 de, 120 en of 5 states; rest sheets of all states | 2 1 1 1 1 1 | CR2-162, CR2-219, CR2-253, CR2-255, CR2-298, CR2-303 |
| V-project-setup | a | verb project setup | `project setup --help`; `project setup cui-parent`; `project setup nope` | projects-and-start; projects-and-start projects.being-added | 72 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 2 1 1 2 2 | CR2-219, CR2-255, CR2-298, CR2-371 |
| V-project-favourite | a | verb project favourite | `project favourite --help`; `project favourite pm-mcp-core`; `project favourite pm-mcp-clients --off`; `project favourite nope` | running-work | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 3 3 3 3 3 | CR2-202, CR2-255, CR2-298 |
| V-project-release | a | verb project release | `project release --help`; `project release pm-mcp-clients`; `project release nope` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 1 1 1 2 2 | CR2-021, CR2-164, CR2-255, CR2-298 |
| V-project-unenrol | a | verb project unenrol | `project unenrol --help`; `project unenrol pm-mcp-clients`; `project unenrol nope` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 2 2 2 3 2 | CR2-165, CR2-202, CR2-255, CR2-298 |
| V-accept-edit | a | verb accept-edit | `accept-edit --help`; `accept-edit`; `accept-edit --no-such-option` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 3 3 3 2 3 | CR2-170, CR2-255, CR2-298 |
| V-accept-edit-plan | a | verb accept-edit plan | `accept-edit plan --help`; `accept-edit plan fix-relay references.json --project pm-mcp-clients`; `accept-edit plan nope x.json --project pm-mcp-clients` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 1 2 1 1 1 2 | CR2-163, CR2-166, CR2-167, CR2-255, CR2-298 |
| V-accept-edit-epic | a | verb accept-edit epic | `accept-edit epic --help`; `accept-edit epic relay-hardening epic.json --project pm-mcp-clients`; `accept-edit epic nope x.json --project pm-mcp-clients` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 1 2 1 1 1 2 | CR2-163, CR2-166, CR2-167, CR2-255, CR2-298 |
| V-accept-edit-workspace | a | verb accept-edit workspace | `accept-edit workspace --help`; `accept-edit workspace workspace.json --project pm-mcp-clients`; `accept-edit workspace nope --project pm-mcp-clients` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 1 2 1 1 1 2 | CR2-163, CR2-166, CR2-167, CR2-255, CR2-298 |
| V-accept-edit-lesson | a | verb accept-edit lesson | `accept-edit lesson --help`; `accept-edit lesson L-0042 --project pm-mcp-clients`; `accept-edit lesson nope --project pm-mcp-clients` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 1 2 1 1 1 2 | CR2-163, CR2-166, CR2-167, CR2-255, CR2-298 |
| V-accept-edit-enrolment | a | verb accept-edit enrolment | `accept-edit enrolment --help`; `accept-edit enrolment pm-mcp-clients`; `accept-edit enrolment nope` | fully-onboarded; projects-and-start enrol.enrolment-tampered | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 1 2 1 1 1 2 | CR2-163, CR2-166, CR2-255, CR2-298, CR2-303 |
| S25 | b,e | the projects explorer | `projects` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 1 2 2 2 | CR2-078, CR2-099, CR2-168, CR2-169, CR2-173, CR2-271, CR2-298 |
| S26 | b,e | no project | `projects` | projects-and-start projects.empty | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 2 3 2 3 2 | CR2-168, CR2-176, CR2-202, CR2-271, CR2-298 |
| S35 | b,e | start a plan: the sources | `plan add --project pm-mcp-clients` | projects-and-start | 24 | 80 en, 80 de, 120 en | 3 3 3 3 3 3 | CR2-137, CR2-189, CR2-298 |
| N23 | b,d | its help overlay | `projects` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 3 3 3 2 | CR2-168, CR2-173, CR2-298, CR2-355, CR2-367 |
| N24 | b,d | the actions menu of a project | `projects` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 2 2 | CR2-078, CR2-114, CR2-168, CR2-173, CR2-298 |
| N25 | b,d | a project opened | `projects` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 1 2 3 3 | CR2-078, CR2-114, CR2-168, CR2-173, CR2-298 |
| N26 | b,d | the filter being typed | `projects` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 2 2 3 2 | CR2-078, CR2-168, CR2-271, CR2-298 |
| N61 | b,d | a description added | `plan add --project pm-mcp-clients` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 3 3 3 | CR2-137, CR2-189, CR2-298 |
| N62 | b,d | the title and the start | `plan add --project pm-mcp-clients --description fix` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 3 3 2 3 | CR2-137, CR2-196, CR2-298 |
| U014 | d | a favourite moved down, then up | `projects` | projects-and-start | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 2 2 | CR2-078, CR2-080, CR2-168, CR2-174, CR2-177, CR2-298 |
| U015 | d | add a project from the explorer (+) | `projects` | projects-and-start | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 2 1 2 2 | CR2-177, CR2-219, CR2-298 |
| U016 | d | a released project: enrol again | `projects` | projects-and-start projects.unenrolled | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 1 1 2 1 | CR2-025, CR2-168, CR2-177, CR2-298 |
| U017 | d | the chat over the sources of a start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.chat | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 3 2 2 | CR2-015, CR2-298 |
| U018 | d | a source removed | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.follow-up | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 2 3 2 | CR2-137, CR2-190, CR2-298 |
| U019 | d | an epic adopted by its id | `epic add --project pm-mcp-clients --adopt relay-hardening` | projects-and-start start.epic-adopt | 24 | 80 en, 80 de, 120 en | 2 3 3 3 3 3 | CR2-221 |
| U020 | d | a document brought in: copy or move | `plan add --project pm-mcp-clients --document doc/concepts/forgejo.adoc` | projects-and-start start.documents | 24 | 80 en, 80 de, 120 en | 2 3 3 2 2 2 | CR2-137, CR2-298 |
| U021 | d | documents picked in the dialogue (f) | `plan add --project pm-mcp-clients` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 2 3 2 | CR2-137, CR2-189, CR2-298 |
| U022 | d | an issue of another repository | `plan add --project pm-mcp-clients --issue https://codeberg.org/forgejo/forgejo/issues/4711` | projects-and-start | 24 | 80 en, 80 de, 120 en | 3 2 2 2 2 2 | CR2-137, CR2-191, CR2-192, CR2-197, CR2-298 |
| U023 | d | the parameters of a recipe | `recipe run code-review --project pm-mcp-clients` | projects-and-start start.recipe | 24 | 80 en, 80 de, 120 en | 2 3 3 2 2 2 | CR2-137, CR2-196 |
| U026 | d | a pull request brought in (p) | `plan add --project pm-mcp-clients` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 2 3 2 2 | CR2-137, CR2-191, CR2-197, CR2-298 |
| U027 | d | a lesson chosen from the list | `plan add --project pm-mcp-clients` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 3 2 2 | CR2-137, CR2-192, CR2-197, CR2-270, CR2-298 |
| U028 | d | the local changes: the preview, then added | `plan add --project pm-mcp-clients` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 2 3 2 2 | CR2-118, CR2-137, CR2-197, CR2-198, CR2-298 |
| D074 | d | the acts of a setup that is not finished | `projects` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 2 2 | CR2-078, CR2-114, CR2-168, CR2-174, CR2-177, CR2-298, CR2-347, CR2-371 |
| D075 | d | the acts of a project that is not ready | `projects` | projects-and-start projects.attention | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 2 2 | CR2-078, CR2-114, CR2-168, CR2-174, CR2-175, CR2-177, CR2-298, CR2-347, CR2-371 |
| D079 | d | the setup of a ready project: what to change | `project setup pm-mcp-clients` | projects-and-start | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 2 1 2 2 | CR2-178, CR2-399 |
| D080 | d | a project released | `project release pm-mcp-clients` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 2 2 2 | CR2-021, CR2-202, CR2-298, CR2-384 |
| D081 | d | a project without work: unenrol it? | `project unenrol legacy-portal` | projects-and-start | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 3 3 3 2 | CR2-202, CR2-298, CR2-371, CR2-384 |
| D082 | d | a start in a project that is not ready | `plan add --project plan-marshall` | projects-and-start | 24 | 80 en, 80 de, 120 en | 3 1 1 1 3 1 | CR2-023, CR2-398 |
| D083 | d | title and id edited | `plan add --project pm-mcp-clients --description fix` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 3 2 2 1 | CR2-137, CR2-179, CR2-196, CR2-298, CR2-385 |
| D084 | d | an unscreened source accepted: the reason | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.unscreened | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 2 2 2 2 | CR2-137, CR2-191, CR2-197, CR2-298, CR2-342 |
| D085 | d | a flagged pull request | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.pull-request-flagged | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; LANG=C opened alone | 2 3 3 3 2 3 | CR2-045, CR2-137, CR2-191, CR2-221, CR2-298 |
| D086 | d | a pull request the plan starts from | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.pull-request | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 2 3 2 2 | CR2-137, CR2-191, CR2-197, CR2-298, CR2-342 |
| D087 | d | a pull request that is not open | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.pull-request-not-open | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 3 3 2 2 | CR2-137, CR2-221, CR2-298 |
| D088 | d | the local changes captured at the start | `plan add --project pm-mcp-clients` | projects-and-start start.local-changes-captured | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 3 2 2 | CR2-118, CR2-137, CR2-180, CR2-196, CR2-197, CR2-198, CR2-264, CR2-298, CR2-359 |
| D089 | d | the chat of a start: the addition accepted | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.chat | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 3 2 2 | CR2-015, CR2-137, CR2-298 |
| D090 | d | started without a question | `plan add --project pm-mcp-clients --description fix --no-input` | projects-and-start | 24 | 80 en, 80 de, 120 en | 3 3 3 3 3 3 | CR2-298, CR2-359, CR2-370 |
| D091 | d | an epic ready to start | `epic add --project pm-mcp-clients` | projects-and-start | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 3 2 3 | CR2-137, CR2-196, CR2-298 |
| D092 | d | an epic that cannot be adopted | `epic add --project pm-mcp-clients --adopt storage-migration` | projects-and-start start.epic-adopt | 24 | 80 en, 80 de, 120 en; sheet; full sheet opened again | 2 3 3 3 3 3 | CR2-221 |
| D095 | d | a recipe whose parameter has no options | `recipe run no-modules --project pm-mcp-clients` | projects-and-start start.recipe | 24 | 80 en, 80 de, 120 en | 2 2 2 2 2 2 | CR2-137, CR2-181, CR2-196 |
| D096 | d | the plan of a recipe ready to start | `recipe run lesson-cleanup --project pm-mcp-clients` | projects-and-start start.recipe | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 2 2 2 2 | CR2-180, CR2-196, CR2-221, CR2-298, CR2-359 |
| D147 | d | an id that is not allowed | `plan add --project pm-mcp-clients --description fix --id Not_An_Id --no-input` | projects-and-start | 24 | 80 en, 80 de, 120 en | 2 2 1 2 3 2 | CR2-182, CR2-298, CR2-359, CR2-370 |
| M-projects-and-start-running_work.active | c | state running_work.active of projects-and-start | `plans` | projects-and-start running_work.active | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 2 1 2 2 | CR2-082, CR2-298, CR2-335, CR2-336, CR2-368, CR2-369 |
| M-projects-and-start-projects.explorer | c | state projects.explorer of projects-and-start | `projects` | projects-and-start projects.explorer | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 2 2 2 1 | CR2-044, CR2-078, CR2-168, CR2-171, CR2-173, CR2-174, CR2-177, CR2-298 |
| M-projects-and-start-projects.ready | c | state projects.ready of projects-and-start | `projects` | projects-and-start projects.ready | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 2 2 3 2 2 2 | CR2-044, CR2-078, CR2-114, CR2-168, CR2-171, CR2-174, CR2-177, CR2-298, CR2-347 |
| M-projects-and-start-projects.empty | c | state projects.empty of projects-and-start | `projects` | projects-and-start projects.empty | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 4 2 4 2 | CR2-176, CR2-202, CR2-271, CR2-298, CR2-352 |
| M-projects-and-start-projects.attention | c | state projects.attention of projects-and-start | `projects` | projects-and-start projects.attention | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 2 2 2 1 | CR2-044, CR2-078, CR2-168, CR2-171, CR2-174, CR2-177, CR2-298 |
| M-projects-and-start-projects.being-added | c | state projects.being-added of projects-and-start | `projects` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 2 2 2 1 | CR2-044, CR2-078, CR2-168, CR2-171, CR2-173, CR2-174, CR2-177, CR2-298 |
| M-projects-and-start-projects.unenrolled | c | state projects.unenrolled of projects-and-start | `projects` | projects-and-start projects.unenrolled | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 2 2 2 1 | CR2-044, CR2-078, CR2-168, CR2-171, CR2-173, CR2-174, CR2-177, CR2-298 |
| M-projects-and-start-enrol.scan | c | state enrol.scan of projects-and-start | `project add /git/new-service` | projects-and-start enrol.scan | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 3 3 2 | CR2-219, CR2-246, CR2-253 |
| M-projects-and-start-enrol.digest-mismatch | c | state enrol.digest-mismatch of projects-and-start | `project add /git/new-service` | projects-and-start enrol.digest-mismatch | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 3 3 3 2 | CR2-219, CR2-246, CR2-253 |
| M-projects-and-start-enrol.enrolment-tampered | c | state enrol.enrolment-tampered of projects-and-start | `accept-edit enrolment pm-mcp-clients` | projects-and-start enrol.enrolment-tampered | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 3 1 1 2 | CR2-044, CR2-163, CR2-166, CR2-174, CR2-298 |
| M-projects-and-start-sources.git | c | state sources.git of projects-and-start | `plan add --project pm-mcp-clients` | projects-and-start sources.git | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 4 2 4 2 | CR2-137, CR2-189, CR2-298 |
| M-projects-and-start-sources.lessons | c | state sources.lessons of projects-and-start | `plan add --project pm-mcp-clients` | projects-and-start sources.lessons | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 4 2 4 3 | CR2-137, CR2-189, CR2-298 |
| M-projects-and-start-start.sources | c | state start.sources of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.sources | 24 | 80 en, 80 de, 120 en; rest sheet | 4 3 4 3 4 3 | CR2-137, CR2-189, CR2-298 |
| M-projects-and-start-start.chat | c | state start.chat of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.chat | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 2 2 2 1 | CR2-015, CR2-016, CR2-189, CR2-190, CR2-298 |
| M-projects-and-start-start.documents | c | state start.documents of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.documents | 24 | 80 en, 80 de, 120 en; rest sheet | 2 1 3 1 3 2 | CR2-137, CR2-195 |
| M-projects-and-start-start.entry-continue | c | state start.entry-continue of projects-and-start | `plan add --project pm-mcp-clients` | projects-and-start start.entry-continue | 24 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 3 2 3 2 | CR2-137, CR2-189, CR2-298 |
| M-projects-and-start-start.epic | c | state start.epic of projects-and-start | `epic add --project pm-mcp-clients` | projects-and-start start.epic | 24 | 80 en, 80 de, 120 en; rest sheet | 4 4 4 3 4 3 | CR2-137, CR2-298 |
| M-projects-and-start-start.epic-adopt | c | state start.epic-adopt of projects-and-start | `epic add --project pm-mcp-clients` | projects-and-start start.epic-adopt | 24 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 1 2 | CR2-184, CR2-193, CR2-298 |
| M-projects-and-start-start.follow-up | c | state start.follow-up of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.follow-up | 24 | 80 en, 80 de, 120 en; rest sheet | 4 1 4 3 2 3 | CR2-189, CR2-190, CR2-199, CR2-298 |
| M-projects-and-start-start.issue-failed | c | state start.issue-failed of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.issue-failed | 24 | 80 en, 80 de, 120 en; rest sheet | 2 1 3 1 1 2 | CR2-137, CR2-195, CR2-298 |
| M-projects-and-start-start.lesson | c | state start.lesson of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.lesson | 24 | 80 en, 80 de, 120 en; rest sheet | 2 1 3 1 3 1 | CR2-137, CR2-185, CR2-188, CR2-195 |
| M-projects-and-start-start.local-changes | c | state start.local-changes of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.local-changes | 24 | 80 en, 80 de, 120 en; rest sheet | 3 3 4 3 1 2 | CR2-200, CR2-298 |
| M-projects-and-start-start.pull-request | c | state start.pull-request of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.pull-request | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 2 2 2 1 | CR2-189, CR2-190, CR2-191, CR2-197, CR2-201, CR2-298 |
| M-projects-and-start-start.pull-request-not-open | c | state start.pull-request-not-open of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.pull-request-not-open | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 3 2 2 2 | CR2-137, CR2-189, CR2-298 |
| M-projects-and-start-start.pull-request-flagged | c | state start.pull-request-flagged of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.pull-request-flagged | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 3 2 2 | CR2-045, CR2-137, CR2-189, CR2-191, CR2-194, CR2-298 |
| M-projects-and-start-start.local-changes-captured | c | state start.local-changes-captured of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.local-changes-captured | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 1 2 2 1 | CR2-189, CR2-190, CR2-197, CR2-198, CR2-264, CR2-298 |
| M-projects-and-start-start.rate-limited | c | state start.rate-limited of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.rate-limited | 24 | 80 en, 80 de, 120 en; rest sheet | 1 1 3 1 1 1 | CR2-137, CR2-186, CR2-195, CR2-298 |
| M-projects-and-start-start.recipe | c | state start.recipe of projects-and-start | `recipe run --project pm-mcp-clients` | projects-and-start start.recipe | 24 | 80 en, 80 de, 120 en; rest sheet | 1 2 3 2 1 1 | CR2-183, CR2-193, CR2-298, CR2-364 |
| M-projects-and-start-start.refused | c | state start.refused of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.refused | 24 | 80 en, 80 de, 120 en; rest sheet | 3 2 4 2 4 2 | CR2-174, CR2-187, CR2-371 |
| M-projects-and-start-start.unscreened | c | state start.unscreened of projects-and-start | `plan add --project pm-mcp-clients --entry ent-3f9a2c41` | projects-and-start start.unscreened | 24 | 80 en, 80 de, 120 en; rest sheet | 2 3 2 2 1 1 | CR2-190, CR2-191, CR2-194, CR2-201, CR2-298 |

### Machine setup and settings

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-config | a | verb config | `config --help`; `config`; `config nope` | fully-onboarded | 66 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 3 3 3 3 2 3 | CR2-118, CR2-211, CR2-221, CR2-255, CR2-260, CR2-298, CR2-303, CR2-374, CR2-383 |
| V-config-show | a | verb config show | `config show --help`; `config show`; `config show roles`; `config show nope` | fully-onboarded | 96 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 2 2 2 2 2 | CR2-211, CR2-212, CR2-241, CR2-255, CR2-265, CR2-298, CR2-303, CR2-377, CR2-383 |
| V-config-check | a | verb config check | `config check --help`; `config check /tmp`; `config check /tmp --json`; `config check /no/such/dir` | fully-onboarded | 96 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 3 3 2 2 1 | CR2-044, CR2-211, CR2-213, CR2-255, CR2-298, CR2-303, CR2-383 |
| V-config-set | a | verb config set | `config set --help`; `config set console.notify false`; `config set console.notify false --project pm-mcp-clients`; `config set no.such.key 1` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 2 1 2 2 2 | CR2-024, CR2-037, CR2-211, CR2-241, CR2-255, CR2-265, CR2-298, CR2-377, CR2-383 |
| V-config-unset | a | verb config unset | `config unset --help`; `config unset console.notify`; `config unset no.such.key` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; full and rest sheets of all states | 2 2 3 2 3 2 | CR2-211, CR2-255, CR2-265, CR2-298, CR2-303, CR2-383 |
| V-config-language | a | verb config language | `config language --help`; `config language`; `config language --interface de`; `config language --interface xx` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 2 1 2 2 1 | CR2-024, CR2-036, CR2-044, CR2-211, CR2-219, CR2-221, CR2-241, CR2-255, CR2-265, CR2-298, CR2-383 |
| V-config-harnesses | a | verb config harnesses | `config harnesses --help`; `config harnesses`; `config harnesses --default claude`; `config harnesses --default nope` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; full and rest sheets of all states | 2 1 2 2 2 2 | CR2-024, CR2-211, CR2-237, CR2-245, CR2-255, CR2-265, CR2-298, CR2-380, CR2-383 |
| V-config-models | a | verb config models | `config models --help`; `config models`; `config models --allow claude:sonnet`; `config models --allow nope` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 1 1 1 3 1 | CR2-024, CR2-209, CR2-211, CR2-219, CR2-255, CR2-265, CR2-298, CR2-383 |
| V-config-roles | a | verb config roles | `config roles --help`; `config roles`; `config roles --set implement=claude:sonnet`; `config roles --set nope=1` | fully-onboarded | 84 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 1 1 1 3 1 | CR2-024, CR2-161, CR2-209, CR2-211, CR2-219, CR2-255, CR2-298, CR2-383 |
| V-config-credentials | a | verb config credentials | `config credentials --help`; `config credentials`; `config credentials --store file`; `config credentials --store nope` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 2 1 1 3 1 | CR2-024, CR2-206, CR2-211, CR2-219, CR2-245, CR2-255, CR2-265, CR2-298, CR2-380, CR2-383 |
| V-config-providers | a | verb config providers | `config providers --help`; `config providers`; `config providers --verify`; `config providers --use nope` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 1 1 1 3 1 | CR2-024, CR2-209, CR2-211, CR2-219, CR2-225, CR2-255, CR2-265, CR2-298, CR2-383 |
| V-config-plan-defaults | a | verb config plan-defaults | `config plan-defaults --help`; `config plan-defaults`; `config plan-defaults --posture full`; `config plan-defaults --posture nope` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 2 1 2 2 1 | CR2-024, CR2-036, CR2-044, CR2-211, CR2-219, CR2-221, CR2-255, CR2-298, CR2-376, CR2-383 |
| V-config-documents | a | verb config documents | `config documents --help`; `config documents`; `config documents --mode copy`; `config documents --mode nope` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 3 2 3 2 2 | CR2-024, CR2-044, CR2-211, CR2-221, CR2-240, CR2-241, CR2-255, CR2-298, CR2-383 |
| V-config-cleanup | a | verb config cleanup | `config cleanup --help`; `config cleanup`; `config cleanup --plans 60`; `config cleanup --plans soon` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 2 3 2 2 1 | CR2-035, CR2-044, CR2-211, CR2-241, CR2-255, CR2-298, CR2-303, CR2-383, CR2-388 |
| V-config-consents | a | verb config consents | `config consents --help`; `config consents`; `config consents --withdraw scan_harnesses`; `config consents --withdraw nope` | onboarding; onboarding settings.choose | 98 | 80 en, 80 de, 120 en of 4 states; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 1 1 1 2 | CR2-034, CR2-211, CR2-221, CR2-238, CR2-239, CR2-241, CR2-255, CR2-257, CR2-265, CR2-298, CR2-383 |
| V-credentials | a | verb credentials | `credentials --help`; `credentials`; `credentials --no-such-option` | fully-onboarded | 74 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 1 2 1 2 2 | CR2-031, CR2-255, CR2-298 |
| V-credentials-status | a | verb credentials status | `credentials status --help`; `credentials status github`; `credentials status nope` | onboarding; onboarding settings.choose | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 1 2 2 2 2 | CR2-032, CR2-255, CR2-303 |
| V-credentials-rotate | a | verb credentials rotate | `credentials rotate --help`; `credentials rotate github`; `credentials rotate nope` | onboarding; onboarding settings.choose | 72 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 2 3 2 1 2 | CR2-137, CR2-255, CR2-298, CR2-303, CR2-384 |
| V-credentials-set | a | verb credentials set | `credentials set --help`; `credentials set github`; `credentials set github --kind nope` | onboarding; onboarding settings.choose | 72 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 2 1 2 1 2 | CR2-024, CR2-137, CR2-255, CR2-298 |
| V-credentials-remove | a | verb credentials remove | `credentials remove --help`; `credentials remove github`; `credentials remove nope` | onboarding; onboarding settings.choose | 72 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states; full sheets are the unchanged ones of the first pass (10:58), still the mock's missing route | 1 1 1 1 1 2 | CR2-208, CR2-255, CR2-298, CR2-303 |
| V-credentials-verify | a | verb credentials verify | `credentials verify --help`; `credentials verify github`; `credentials verify nope` | onboarding; onboarding settings.choose | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 1 1 1 2 1 | CR2-207, CR2-255, CR2-298, CR2-303 |
| V-credentials-migrate | a | verb credentials migrate | `credentials migrate --help`; `credentials migrate file`; `credentials migrate --no-such-option` | onboarding; onboarding settings.choose | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states; new full sheet of good | 1 1 1 1 2 1 | CR2-207, CR2-234, CR2-255, CR2-303 |
| V-enrol-harness | a | verb enrol-harness | `enrol-harness --help`; `enrol-harness claude`; `enrol-harness nope` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; full and rest sheets of all states | 2 2 3 2 3 3 | CR2-211, CR2-241, CR2-255, CR2-265, CR2-298, CR2-303, CR2-383 |
| V-roles | a | verb roles | `roles --help`; `roles`; `roles --no-such-option` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 3 3 3 2 3 | CR2-211, CR2-255, CR2-298, CR2-383 |
| V-roles-list | a | verb roles list | `roles list --help`; `roles list`; `roles list --project nope` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; full and rest sheets of all states | 2 1 2 1 2 1 | CR2-211, CR2-216, CR2-255, CR2-298, CR2-383 |
| V-roles-show | a | verb roles show | `roles show --help`; `roles show implement`; `roles show nope` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; full and rest sheets of all states | 2 1 1 1 3 2 | CR2-211, CR2-217, CR2-255, CR2-298, CR2-303, CR2-383 |
| V-roles-qualify | a | verb roles qualify | `roles qualify --help`; `roles qualify implement`; `roles qualify nope` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; full and rest sheets of all states | 2 1 1 1 3 2 | CR2-211, CR2-217, CR2-255, CR2-265, CR2-298, CR2-303, CR2-383 |
| V-catalogue | a | verb catalogue | `catalogue --help`; `catalogue domains show`; `catalogue domains disable java`; `catalogue nope show` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 2 3 3 2 3 2 | CR2-118, CR2-211, CR2-214, CR2-216, CR2-241, CR2-255, CR2-265, CR2-298, CR2-383 |
| S36 | b,e | a plan's settings | `plan settings fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 3 3 2 2 | CR2-221, CR2-242, CR2-298, CR2-376, CR2-377 |
| S38 | b,e | the mode | `(prompt)` | onboarding | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 3 3 1 3 | CR2-260, CR2-298 |
| S39 | b,e | the language | `(prompt)` | onboarding | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 1 2 2 | CR2-219, CR2-298, CR2-384 |
| S40 | b,e | a project's setup | `project setup cui-parent` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 1 2 2 | CR2-219, CR2-384 |
| S42 | b,e | the machine settings | `config` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 3 3 2 3 | CR2-118, CR2-221, CR2-298, CR2-374, CR2-377 |
| S43 | b,e | the roles | `config roles` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 2 1 3 1 | CR2-219, CR2-245, CR2-380 |
| S56 | b,e | the providers verified | `config providers --verify` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 2 1 3 1 | CR2-225, CR2-241 |
| S57 | b,e | a plan default changed by option | `config plan-defaults --landing main --yes` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 1 2 2 2 2 1 | CR2-036, CR2-044, CR2-241, CR2-298, CR2-376 |
| N64 | b,d | a project settings view from the explorer | `projects` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 2 2 1 3 | CR2-026, CR2-078, CR2-298 |
| U001 | d | the diagram format set as a key | `config set diagrams.format mermaid` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 2 3 3 4 3 | CR2-241, CR2-377 |
| U004 | d | one paired device chosen from the list | `web devices -i` | onboarding entry.device-lifecycle | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 3 2 2 2 | CR2-298, CR2-303 |
| U012 | d | the checkout proposed: project add without a path | `project add` | projects-and-start | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 1 2 2 | CR2-219 |
| U013 | d | an onboarding continued before the enrolment | `project setup ent-cui --entry` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 3 1 2 2 | CR2-219 |
| U042 | d | the roles of one plan | `config roles --plan fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 3 3 4 3 | CR2-044, CR2-221, CR2-241 |
| D006 | d | which project: the list | `config roles --project ?` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 3 3 4 4 4 | ok |
| D007 | d | which plan: the list | `config roles --plan ?` | running-work | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 3 4 2 3 | CR2-254, CR2-298 |
| D008 | d | the values of a project with their origin | `config show plan-defaults --project pm-mcp-clients` | fully-onboarded | 24 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 2 3 2 | CR2-037, CR2-212, CR2-377 |
| D009 | d | the values of a plan with their origin | `config show plan-defaults --plan fix-relay` | running-work | 24 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 2 3 2 | CR2-037, CR2-212, CR2-377 |
| D010 | d | the explanation of one line (?1) | `config` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 2 2 4 3 | CR2-118, CR2-231, CR2-298, CR2-374, CR2-377 |
| D011 | d | Enter on a consent | `(prompt)` | onboarding harness.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 3 2 3 | CR2-298, CR2-375, CR2-381 |
| D012 | d | a consent declined | `(prompt)` | onboarding harness.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 3 2 3 | CR2-298, CR2-375, CR2-381 |
| D013 | d | a step left with q, continued with Enter | `(prompt)` | onboarding | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 2 2 2 2 | CR2-219, CR2-250, CR2-298, CR2-379, CR2-385 |
| D014 | d | config harnesses stopped by --no-input | `config harnesses --add codex --no-input` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 2 3 2 | CR2-230 |
| D015 | d | an empty secret | `credentials set github` | onboarding settings.choose | 22 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 1 2 | CR2-137, CR2-298, CR2-303, CR2-384 |
| D030 | d | a setup addressed by its entry: the team step | `project setup --entry -- ent-new` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 1 2 2 | CR2-219, CR2-384, CR2-385 |
| D040 | d | the automatic run declined | `(prompt)` | onboarding auto.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 2 1 2 | CR2-223, CR2-298, CR2-379 |
| D041 | d | the actions of the automatic run (?) | `(prompt)` | onboarding auto.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 2 1 2 | CR2-223, CR2-251, CR2-298 |
| D042 | d | the automatic run by one command | `(prompt)` | onboarding auto.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 2 3 2 3 | CR2-223, CR2-249, CR2-298, CR2-379 |
| D043 | d | the default harness chosen (d) | `(prompt)` | onboarding harness.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 1 1 2 | CR2-202, CR2-219, CR2-224, CR2-298, CR2-375 |
| D044 | d | one model toggled | `(prompt)` | onboarding catalogue.select | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 2 2 1 1 2 | CR2-219, CR2-298, CR2-375 |
| D045 | d | the roles adjusted: the table | `(prompt)` | onboarding roles.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 1 1 1 1 | CR2-027, CR2-224, CR2-298, CR2-375 |
| D046 | d | one role adjusted: harness, model, effort | `config roles` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 1 1 1 1 | CR2-205, CR2-209, CR2-219, CR2-298 |
| D047 | d | a token typed: store and check it? | `(prompt)` | onboarding providers.credentials | 22 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 1 1 1 1 | CR2-235, CR2-298, CR2-375 |
| D048 | d | a harness in use toggled off | `config harnesses` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 1 1 1 1 | CR2-205, CR2-219, CR2-237, CR2-298 |
| D049 | d | the model language of one project | `config language --project pm-mcp-clients` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 2 1 4 1 | CR2-037, CR2-219, CR2-221, CR2-380, CR2-381, CR2-385 |
| D050 | d | the roles of one project | `config roles --project pm-mcp-clients` | fully-onboarded | 24 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 2 1 4 1 | CR2-037, CR2-219, CR2-221, CR2-381 |
| D051 | d | a consent chosen: withdraw it? | `config consents` | onboarding settings.withdraw | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 3 2 1 2 | CR2-034, CR2-221, CR2-239, CR2-257, CR2-298 |
| D052 | d | a token rotated and checked | `credentials rotate github` | onboarding settings.store-credential | 22 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; TERM=dumb opened alone | 2 2 2 1 1 2 | CR2-033, CR2-137, CR2-216, CR2-221, CR2-227, CR2-298, CR2-378 |
| D076 | d | the team settings of a project, explained | `project setup --entry -- ent-new` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 1 2 1 2 2 | CR2-219, CR2-251 |
| D077 | d | a project setup after its first Enter | `project setup cui-parent` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 3 2 3 2 | CR2-219, CR2-253, CR2-399 |
| D078 | d | a project setup left, then continued | `(prompt)` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 2 2 2 | CR2-219, CR2-252, CR2-298, CR2-399 |
| D144 | d | a later run at the team step | `project setup pm-mcp-clients team` | projects-and-start | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 1 1 2 1 | CR2-025 |
| M-onboarding-onboard.mode | c | state onboard.mode of onboarding | `(prompt)` | onboarding onboard.mode | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 3 4 4 4 4 | CR2-298 |
| M-onboarding-auto.consent | c | state auto.consent of onboarding | `(prompt)` | onboarding auto.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 4 3 3 2 3 | CR2-223, CR2-298, CR2-380 |
| M-onboarding-auto.scan | c | state auto.scan of onboarding | `(prompt)` | onboarding auto.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 3 3 4 3 3 3 | CR2-196, CR2-249, CR2-298, CR2-380 |
| M-onboarding-auto.result | c | state auto.result of onboarding | `(prompt)` | onboarding auto.result | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 3 4 4 3 | CR2-298, CR2-380 |
| M-onboarding-language.choose | c | state language.choose of onboarding | `(prompt)` | onboarding language.choose | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 3 1 4 1 | CR2-219, CR2-298 |
| M-onboarding-harness.consent | c | state harness.consent of onboarding | `(prompt)` | onboarding harness.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 4 4 4 3 4 | CR2-298, CR2-375 |
| M-onboarding-harness.choose | c | state harness.choose of onboarding | `(prompt)` | onboarding harness.choose | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 1 3 1 | CR2-219, CR2-220, CR2-256, CR2-298, CR2-375 |
| M-onboarding-harness.not-logged-in | c | state harness.not-logged-in of onboarding | `(prompt)` | onboarding harness.not-logged-in | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 2 3 2 | CR2-220, CR2-298, CR2-375 |
| M-onboarding-harness.tokens-complete | c | state harness.tokens-complete of onboarding | `(prompt)` | onboarding harness.tokens-complete | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 4 3 3 2 | CR2-220, CR2-298, CR2-375 |
| M-onboarding-harness.tokens-partial | c | state harness.tokens-partial of onboarding | `(prompt)` | onboarding harness.tokens-partial | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 4 2 3 2 | CR2-220, CR2-228, CR2-298, CR2-375 |
| M-onboarding-harness.tokens-not-reported | c | state harness.tokens-not-reported of onboarding | `(prompt)` | onboarding harness.tokens-not-reported | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 4 3 3 2 | CR2-220, CR2-298, CR2-375 |
| M-onboarding-harness.probe-consent | c | state harness.probe-consent of onboarding | `(prompt)` | onboarding harness.probe-consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 4 3 4 | CR2-118, CR2-298, CR2-375 |
| M-onboarding-harness.probe | c | state harness.probe of onboarding | `(prompt)` | onboarding harness.probe-consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 4 3 3 2 | CR2-196, CR2-249, CR2-298, CR2-375 |
| M-onboarding-harness.blocked | c | state harness.blocked of onboarding | `(prompt)` | onboarding harness.blocked | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 4 3 4 3 | CR2-118, CR2-221, CR2-298, CR2-375 |
| M-onboarding-harness.all-failed | c | state harness.all-failed of onboarding | `(prompt)` | onboarding harness.all-failed | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 2 3 2 | CR2-220, CR2-298, CR2-375 |
| M-onboarding-harness.probe-failed | c | state harness.probe-failed of onboarding | `(prompt)` | onboarding harness.probe-failed | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 2 4 2 | CR2-228, CR2-298, CR2-375 |
| M-onboarding-harness.scan | c | state harness.scan of onboarding | `(prompt)` | onboarding harness.scan | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 2 3 2 4 2 | CR2-298, CR2-375 |
| M-onboarding-harness.none | c | state harness.none of onboarding | `(prompt)` | onboarding harness.none | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 4 1 4 2 | CR2-029, CR2-221, CR2-298, CR2-375 |
| M-onboarding-harness.confirm | c | state harness.confirm of onboarding | `(prompt)` | onboarding harness.confirm | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 2 4 2 | CR2-118, CR2-229, CR2-256, CR2-298, CR2-375 |
| M-onboarding-harness.enrol | c | state harness.enrol of onboarding | `(prompt)` | onboarding harness.confirm | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 4 4 4 2 2 | CR2-196, CR2-249, CR2-298, CR2-375 |
| M-onboarding-harness.unknown | c | state harness.unknown of onboarding | `(prompt)` | onboarding harness.unknown | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 4 3 4 3 | CR2-256, CR2-298, CR2-375 |
| M-onboarding-harness.add | c | state harness.add of onboarding | `(prompt)` | onboarding harness.add | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 4 3 4 3 | CR2-221, CR2-298, CR2-375 |
| M-onboarding-harness.add-consent | c | state harness.add-consent of onboarding | `(prompt)` | onboarding harness.add-consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 4 3 4 | CR2-118, CR2-298, CR2-375 |
| M-onboarding-harness.verify-profile | c | state harness.verify-profile of onboarding | `(prompt)` | onboarding harness.verify-profile | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 0 2 1 4 1 | CR2-030, CR2-118, CR2-298, CR2-375 |
| M-onboarding-harness.add-confirm | c | state harness.add-confirm of onboarding | `(prompt)` | onboarding harness.add-confirm | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 4 2 4 2 | CR2-118, CR2-229, CR2-298, CR2-375 |
| M-onboarding-harness.install-profile | c | state harness.install-profile of onboarding | `(prompt)` | onboarding harness.add-confirm | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 3 3 2 | CR2-249, CR2-298, CR2-375 |
| M-onboarding-catalogue.consent | c | state catalogue.consent of onboarding | `(prompt)` | onboarding catalogue.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 1 2 2 2 3 2 | CR2-222, CR2-298, CR2-375 |
| M-onboarding-catalogue.models | c | state catalogue.models of onboarding | `(prompt)` | onboarding catalogue.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 3 3 2 2 | CR2-196, CR2-249, CR2-298, CR2-375 |
| M-onboarding-catalogue.advise | c | state catalogue.advise of onboarding | `(prompt)` | onboarding catalogue.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 1 3 2 2 2 | CR2-196, CR2-249, CR2-298, CR2-375 |
| M-onboarding-catalogue.select | c | state catalogue.select of onboarding | `(prompt)` | onboarding catalogue.select | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 1 4 1 | CR2-219, CR2-298, CR2-375 |
| M-onboarding-catalogue.record | c | state catalogue.record of onboarding | `(prompt)` | onboarding catalogue.select | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 2 2 3 1 3 1 | CR2-219, CR2-298, CR2-375 |
| M-onboarding-roles.review | c | state roles.review of onboarding | `(prompt)` | onboarding roles.review | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 1 1 1 | CR2-027, CR2-224, CR2-256, CR2-298, CR2-375 |
| M-onboarding-roles.consent | c | state roles.consent of onboarding | `(prompt)` | onboarding roles.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 3 4 4 4 3 | CR2-256, CR2-298, CR2-375 |
| M-onboarding-roles.speech | c | state roles.speech of onboarding | `(prompt)` | onboarding roles.speech | 24 | 80 en, 80 de, 120 en; rest sheets of all states | 4 4 4 3 3 3 | CR2-298, CR2-375 |
| M-onboarding-roles.propose | c | state roles.propose of onboarding | `(prompt)` | onboarding roles.propose | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 1 3 1 | CR2-028, CR2-298, CR2-375 |
| M-onboarding-roles.speech-consent | c | state roles.speech-consent of onboarding | `(prompt)` | onboarding roles.speech-consent | 24 | 80 en, 80 de, 120 en; rest sheets of all states | 4 4 4 4 3 4 | CR2-298, CR2-375 |
| M-onboarding-roles.speech-check | c | state roles.speech-check of onboarding | `(prompt)` | onboarding roles.speech-consent | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 3 3 3 2 | CR2-027, CR2-196, CR2-224, CR2-244, CR2-249, CR2-298, CR2-375 |
| M-onboarding-roles.speech-write | c | state roles.speech-write of onboarding | `(prompt)` | onboarding roles.speech-consent | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 3 3 3 2 | CR2-027, CR2-196, CR2-224, CR2-244, CR2-249, CR2-298, CR2-375 |
| M-onboarding-roles.validate | c | state roles.validate of onboarding | `(prompt)` | onboarding roles.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 4 4 3 2 | CR2-027, CR2-224, CR2-249, CR2-298, CR2-375 |
| M-onboarding-store.choose | c | state store.choose of onboarding | `(prompt)` | onboarding store.choose | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 3 3 2 | CR2-220, CR2-221, CR2-298, CR2-375 |
| M-onboarding-store.consent | c | state store.consent of onboarding | `(prompt)` | onboarding store.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 4 3 3 | CR2-118, CR2-298, CR2-375 |
| M-onboarding-store.check | c | state store.check of onboarding | `(prompt)` | onboarding store.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 4 3 2 2 | CR2-196, CR2-233, CR2-249, CR2-298, CR2-375 |
| M-onboarding-store.record | c | state store.record of onboarding | `(prompt)` | onboarding store.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 4 3 2 2 | CR2-196, CR2-233, CR2-249, CR2-298, CR2-375 |
| M-onboarding-providers.consent | c | state providers.consent of onboarding | `(prompt)` | onboarding providers.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 3 4 4 4 2 | CR2-233, CR2-298, CR2-375 |
| M-onboarding-providers.select | c | state providers.select of onboarding | `(prompt)` | onboarding providers.select | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 2 4 2 | CR2-219, CR2-221, CR2-298, CR2-375 |
| M-onboarding-github.consent | c | state github.consent of onboarding | `(prompt)` | onboarding github.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 4 2 4 4 3 | CR2-233, CR2-246, CR2-298 |
| M-onboarding-github.check | c | state github.check of onboarding | `(prompt)` | onboarding github.consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 1 2 1 3 3 2 | CR2-196, CR2-233, CR2-246, CR2-249, CR2-298 |
| M-onboarding-sonar.consent | c | state sonar.consent of onboarding | `(prompt)` | onboarding sonar.consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 2 3 4 1 | CR2-233, CR2-246, CR2-298 |
| M-onboarding-sonar.key | c | state sonar.key of onboarding | `(prompt)` | onboarding sonar.key | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 1 2 2 4 1 | CR2-232, CR2-246, CR2-256, CR2-298 |
| M-onboarding-providers.credentials | c | state providers.credentials of onboarding | `(prompt)` | onboarding providers.credentials | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 2 4 2 | CR2-221, CR2-232, CR2-256, CR2-298, CR2-375 |
| M-onboarding-providers.verify-consent | c | state providers.verify-consent of onboarding | `(prompt)` | onboarding providers.verify-consent | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 4 4 4 4 3 | CR2-233, CR2-298, CR2-375 |
| M-onboarding-providers.verify | c | state providers.verify of onboarding | `(prompt)` | onboarding providers.verify-consent | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 3 3 3 2 | CR2-233, CR2-249, CR2-298, CR2-375, CR2-376 |
| M-onboarding-providers.failed | c | state providers.failed of onboarding | `(prompt)` | onboarding providers.failed | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 4 1 4 3 | CR2-221, CR2-226, CR2-298, CR2-375 |
| M-onboarding-providers.record | c | state providers.record of onboarding | `(prompt)` | onboarding providers.failed | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 4 3 2 | CR2-249, CR2-298, CR2-375, CR2-376 |
| M-onboarding-defaults.review | c | state defaults.review of onboarding | `(prompt)` | onboarding defaults.review | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 3 1 4 2 | CR2-219, CR2-256, CR2-298, CR2-375, CR2-376 |
| M-onboarding-defaults.validate | c | state defaults.validate of onboarding | `(prompt)` | onboarding defaults.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 4 4 2 2 | CR2-196, CR2-249, CR2-298, CR2-375, CR2-376 |
| M-onboarding-defaults.record | c | state defaults.record of onboarding | `(prompt)` | onboarding defaults.review | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 4 4 2 2 | CR2-196, CR2-249, CR2-298, CR2-375, CR2-376 |
| M-onboarding-onboard.summary | c | state onboard.summary of onboarding | `(prompt)` | onboarding onboard.summary | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 2 3 4 3 | CR2-246, CR2-298, CR2-375 |
| M-onboarding-onboard.completed | c | state onboard.completed of onboarding | `(prompt)` | onboarding onboard.summary | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 3 4 4 3 4 4 | CR2-044, CR2-137, CR2-298, CR2-359, CR2-375, CR2-378 |
| M-onboarding-settings.choose | c | state settings.choose of onboarding | `config` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 4 3 4 | CR2-118, CR2-256, CR2-298 |
| M-onboarding-language.reconfigure | c | state language.reconfigure of onboarding | `config language` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 2 4 1 4 1 | CR2-219, CR2-298 |
| M-onboarding-harness.reconfigure-consent | c | state harness.reconfigure-consent of onboarding | `config harnesses` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 1 4 4 4 2 | CR2-237, CR2-298 |
| M-onboarding-harness.reconfigure | c | state harness.reconfigure of onboarding | `config harnesses` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 2 2 4 1 4 1 | CR2-219, CR2-220, CR2-243, CR2-298 |
| M-onboarding-catalogue.reconfigure | c | state catalogue.reconfigure of onboarding | `config models` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 0 3 1 4 1 | CR2-219, CR2-298 |
| M-onboarding-roles.reconfigure | c | state roles.reconfigure of onboarding | `config roles` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 2 3 1 4 1 | CR2-219, CR2-298 |
| M-onboarding-store.reconfigure | c | state store.reconfigure of onboarding | `config credentials` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 2 1 3 1 4 1 | CR2-219, CR2-243, CR2-298 |
| M-onboarding-settings.store-credential | c | state settings.store-credential of onboarding | `credentials set github` | onboarding settings.choose | 22 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 4 3 4 2 3 | CR2-137, CR2-236, CR2-298 |
| M-onboarding-settings.verify-providers | c | state settings.verify-providers of onboarding | `config providers --verify` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 2 1 3 2 4 1 | CR2-212, CR2-225, CR2-298 |
| M-onboarding-providers.verified | c | state providers.verified of onboarding | `config providers --verify` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 2 4 1 | CR2-212, CR2-225, CR2-298 |
| M-onboarding-providers.reconfigure | c | state providers.reconfigure of onboarding | `config providers` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 0 3 1 4 1 | CR2-219, CR2-298 |
| M-onboarding-defaults.reconfigure | c | state defaults.reconfigure of onboarding | `config plan-defaults` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 3 4 1 4 2 | CR2-219, CR2-298, CR2-376 |
| M-onboarding-settings.conflict | c | state settings.conflict of onboarding | `config documents` | onboarding settings.conflict | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 4 3 2 3 | CR2-044, CR2-137, CR2-298, CR2-359 |
| M-onboarding-settings.withdraw | c | state settings.withdraw of onboarding | `config consents` | onboarding settings.withdraw | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 0 2 0 1 0 | CR2-034, CR2-239, CR2-256, CR2-257 |
| M-onboarding-settings.documents-mode | c | state settings.documents-mode of onboarding | `config documents` | onboarding settings.documents-mode | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 3 4 3 2 3 | CR2-044, CR2-137, CR2-298 |
| M-onboarding-settings.plan-defaults | c | state settings.plan-defaults of onboarding | `config plan-defaults` | onboarding settings.choose | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 3 4 1 4 2 | CR2-219, CR2-298, CR2-376 |
| M-onboarding-settings.cleanup-durations | c | state settings.cleanup-durations of onboarding | `config cleanup` | onboarding settings.cleanup-durations | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 4 3 4 | CR2-137, CR2-298, CR2-388 |
| M-onboarding-settings.record | c | state settings.record of onboarding | `config documents` | onboarding settings.documents-mode | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 4 4 3 2 4 | CR2-044, CR2-137, CR2-298, CR2-359 |
| M-onboarding-entry.ready | c | state entry.ready of onboarding | `(prompt)` | onboarding entry.ready | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 3 2 4 | CR2-137, CR2-248, CR2-298 |
| M-onboarding-entry.paired | c | state entry.paired of onboarding | `(prompt)` | onboarding entry.paired | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 4 4 3 2 4 | CR2-137, CR2-248, CR2-298 |
| M-onboarding-entry.lan-open | c | state entry.lan-open of onboarding | `web enable --lan -y` | onboarding entry.lan-open | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 3 4 4 2 1 4 | CR2-039, CR2-210, CR2-298, CR2-359, CR2-382 |
| M-onboarding-entry.unonboarded | c | state entry.unonboarded of onboarding | `(prompt)` | onboarding entry.unonboarded | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 3 2 4 | CR2-137, CR2-248, CR2-298 |
| M-onboarding-entry.onboarding | c | state entry.onboarding of onboarding | `(prompt)` | onboarding entry.onboarding | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 3 4 3 2 4 | CR2-137, CR2-248, CR2-298, CR2-375 |
| M-onboarding-entry.web-app | c | state entry.web-app of onboarding | `(prompt)` | onboarding entry.onboarding | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 3 4 4 3 2 3 | CR2-118, CR2-137, CR2-248, CR2-298, CR2-375 |
| M-onboarding-entry.paired-browser | c | state entry.paired-browser of onboarding | `(prompt)` | onboarding entry.paired-browser | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 4 4 4 3 4 | CR2-298 |
| M-onboarding-entry.ssh-session | c | state entry.ssh-session of onboarding | `(prompt)` | onboarding entry.ssh-session | 20 | 80 en, 80 de, 120 en; full sheet again; rest sheet | 4 4 4 4 2 4 | CR2-118, CR2-298, CR2-382 |
| M-onboarding-entry.fresh-code | c | state entry.fresh-code of onboarding | `web pair` | onboarding entry.fresh-code | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 4 4 2 1 4 | CR2-039, CR2-210, CR2-300 |
| M-onboarding-entry.lan-conflict | c | state entry.lan-conflict of onboarding | `web enable --lan -y` | onboarding entry.lan-conflict | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 4 4 4 4 3 4 | CR2-298 |
| M-onboarding-entry.lan-credentials | c | state entry.lan-credentials of onboarding | `web enable --lan -y` | onboarding entry.lan-credentials | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 4 2 1 4 | CR2-039, CR2-210, CR2-382 |
| M-onboarding-entry.device-lifecycle | c | state entry.device-lifecycle of onboarding | `web devices` | onboarding entry.device-lifecycle | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 4 4 3 2 3 | CR2-298 |
| M-onboarding-entry.stream-close | c | state entry.stream-close of onboarding | `web devices` | onboarding entry.stream-close | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 4 4 3 2 3 | CR2-298 |
| M-onboarding-web.pair | c | state web.pair of onboarding | `web pair` | onboarding web.pair | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 4 4 2 1 4 | CR2-039, CR2-210, CR2-300 |
| M-onboarding-web.paired | c | state web.paired of onboarding | `web devices` | onboarding web.paired | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 4 4 3 2 3 | CR2-298 |
| M-onboarding-status.only | c | state status.only of onboarding | `(prompt)` | onboarding status.only | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 4 1 4 3 2 | CR2-247, CR2-298 |
| M-onboarding-wait.choose | c | state wait.choose of onboarding | `(prompt)` | onboarding wait.choose | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 1 2 3 1 | CR2-196, CR2-246, CR2-298, CR2-375 |
| M-onboarding-wait.check | c | state wait.check of onboarding | `(prompt)` | onboarding wait.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 2 2 3 1 | CR2-196, CR2-221, CR2-246, CR2-298, CR2-375 |
| M-onboarding-wait.moved | c | state wait.moved of onboarding | `(prompt)` | onboarding wait.moved | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 2 2 1 3 3 2 | CR2-196, CR2-221, CR2-246, CR2-298, CR2-375 |
| M-onboarding-wait.cancelled | c | state wait.cancelled of onboarding | `(prompt)` | onboarding wait.cancelled | 20 | 80 en, 80 de, 120 en; rest sheets of all states | 3 2 1 3 3 2 | CR2-196, CR2-246, CR2-247, CR2-250, CR2-298, CR2-375 |
| M-fully-onboarded-showroom.active | c | state showroom.active of fully-onboarded | `plans` | fully-onboarded showroom.active | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 2 2 3 2 | CR2-046, CR2-062, CR2-072, CR2-078, CR2-101, CR2-215, CR2-298, CR2-335, CR2-336, CR2-337 |
| M-fully-onboarded-settings.choose | c | state settings.choose of fully-onboarded | `config` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet | 3 4 4 3 4 2 | CR2-118, CR2-298, CR2-374, CR2-377 |
| M-fully-onboarded-language.reconfigure | c | state language.reconfigure of fully-onboarded | `config language` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 2 4 1 4 2 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-harness.reconfigure-consent | c | state harness.reconfigure-consent of fully-onboarded | `config harnesses` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 4 3 4 2 | CR2-221, CR2-227, CR2-237, CR2-298 |
| M-fully-onboarded-harness.reconfigure | c | state harness.reconfigure of fully-onboarded | `config harnesses` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 2 1 3 1 4 2 | CR2-219, CR2-221, CR2-227, CR2-229, CR2-237, CR2-298 |
| M-fully-onboarded-catalogue.reconfigure | c | state catalogue.reconfigure of fully-onboarded | `config models` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 0 4 1 4 1 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-roles.reconfigure | c | state roles.reconfigure of fully-onboarded | `config roles` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 3 1 4 2 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-roles.speech | c | state roles.speech of fully-onboarded | `config roles` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet; captured text read for some of them | 2 3 3 1 3 1 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-roles.speech-consent | c | state roles.speech-consent of fully-onboarded | `config roles` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 1 3 1 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-roles.speech-check | c | state roles.speech-check of fully-onboarded | `config roles` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 1 3 1 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-roles.speech-write | c | state roles.speech-write of fully-onboarded | `config roles` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 1 3 1 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-store.reconfigure | c | state store.reconfigure of fully-onboarded | `config credentials` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 2 1 4 1 | CR2-219, CR2-227, CR2-243, CR2-298 |
| M-fully-onboarded-settings.store-credential | c | state settings.store-credential of fully-onboarded | `credentials set github` | fully-onboarded settings.choose | 22 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 2 2 2 1 | CR2-232, CR2-236, CR2-298 |
| M-fully-onboarded-settings.verify-providers | c | state settings.verify-providers of fully-onboarded | `config providers --verify` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 1 3 2 4 1 | CR2-118, CR2-209, CR2-225, CR2-227, CR2-298 |
| M-fully-onboarded-providers.verified | c | state providers.verified of fully-onboarded | `config providers --verify` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 1 3 2 4 1 | CR2-118, CR2-209, CR2-225, CR2-227, CR2-298 |
| M-fully-onboarded-providers.reconfigure | c | state providers.reconfigure of fully-onboarded | `config providers` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 0 4 1 4 1 | CR2-219, CR2-227, CR2-298 |
| M-fully-onboarded-defaults.reconfigure | c | state defaults.reconfigure of fully-onboarded | `config plan-defaults` | fully-onboarded settings.choose | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet | 2 2 3 1 4 2 | CR2-219, CR2-227, CR2-298, CR2-376 |
| M-fully-onboarded-settings.reduced-aspects | c | state settings.reduced-aspects of fully-onboarded | `config` | fully-onboarded settings.reduced-aspects | 20 | 80 en, 80 de, 120 en; rest sheet | 3 4 4 3 4 2 | CR2-118, CR2-298, CR2-374 |

### Reports, system, cleanup

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-reports | a | verb reports | `reports --help`; `reports`; `reports --older`; `reports --json`; `reports --project pm-mcp-clients`; `reports --project nope` | reports-and-system; reports-and-system reports.unread | 122 | 80 en, 80 de, 120 en of 6 states; rest sheets of all 6 states; one single picture | 2 3 1 1 2 1 | CR2-048, CR2-211, CR2-255, CR2-264, CR2-265, CR2-284, CR2-285, CR2-298 |
| V-reports-read | a | verb reports read | `reports read --help`; `reports read rep-0143`; `reports read --all`; `reports read rep-9999` | reports-and-system; reports-and-system reports.unread | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all 4 states | 2 3 3 2 3 3 | CR2-159, CR2-211, CR2-255, CR2-265, CR2-298, CR2-303, CR2-359 |
| V-reports-open | a | verb reports open | `reports open --help`; `reports open rep-0142`; `reports open rep-9999` | reports-and-system; reports-and-system reports.unread | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all 3 states; full sheet again | 2 3 3 2 2 2 | CR2-057, CR2-078, CR2-118, CR2-159, CR2-211, CR2-255, CR2-264, CR2-265, CR2-270, CR2-286, CR2-298, CR2-386 |
| V-system | a | verb system | `system --help`; `system`; `system --json`; `system --by role`; `system --window 7d`; `system --window year` | reports-and-system; reports-and-system system.running | 122 | 80 en, 80 de, 120 en of 6 states; rest sheets of all 6 states | 2 3 2 2 1 2 | CR2-024, CR2-044, CR2-047, CR2-118, CR2-202, CR2-211, CR2-255, CR2-265, CR2-277, CR2-298, CR2-309, CR2-387, CR2-389 |
| V-runtime | a | verb runtime | `runtime --help`; `runtime`; `runtime --no-such-option` | reports-and-system | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all 3 states | 3 3 4 3 3 2 | CR2-211, CR2-255, CR2-265, CR2-298 |
| V-runtime-start | a | verb runtime start | `runtime start --help`; `runtime start`; `runtime start --no-such-option` | reports-and-system; reports-and-system system.running | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all 3 states | 2 2 3 2 3 1 | CR2-211, CR2-255, CR2-261, CR2-265, CR2-298, CR2-303 |
| V-runtime-stop | a | verb runtime stop | `runtime stop --help`; `runtime stop`; `runtime stop --now`; `runtime stop --no-input`; `runtime stop --withdraw`; `runtime stop --no-such-option` | reports-and-system; reports-and-system system.running; reports-and-system system.draining | 120 | 80 en, 80 de, 120 en of 6 states; rest sheets of all 6 states | 2 2 3 2 2 2 | CR2-137, CR2-211, CR2-255, CR2-261, CR2-262, CR2-264, CR2-265, CR2-273, CR2-277, CR2-298, CR2-303, CR2-359, CR2-392 |
| V-runtime-restart | a | verb runtime restart | `runtime restart --help`; `runtime restart`; `runtime restart --no-such-option` | reports-and-system; reports-and-system system.running | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all 3 states | 2 3 3 3 3 2 | CR2-137, CR2-211, CR2-255, CR2-265, CR2-298, CR2-392 |
| V-runtime-upgrade | a | verb runtime upgrade | `runtime upgrade --help`; `runtime upgrade`; `runtime upgrade --check`; `runtime upgrade --notes`; `runtime upgrade --withdraw`; `runtime upgrade --no-such-option` | reports-and-system; reports-and-system system.running; reports-and-system system.restarting | 120 | 80 en, 80 de, 120 en of 6 states; rest sheets of all 6 states | 2 1 3 2 3 1 | CR2-137, CR2-211, CR2-255, CR2-261, CR2-265, CR2-274, CR2-298, CR2-381, CR2-392 |
| V-runtime-install | a | verb runtime install | `runtime install --help`; `runtime install --no-such-option` | reports-and-system | 48 | 80 en, 80 de, 120 en of 2 states; rest sheets of all 2 states | 3 2 3 3 3 2 | CR2-211, CR2-255, CR2-265, CR2-298 |
| V-runtime-uninstall | a | verb runtime uninstall | `runtime uninstall --help`; `runtime uninstall --no-such-option` | reports-and-system | 48 | 80 en, 80 de, 120 en of 2 states; rest sheets of all 2 states | 3 2 3 3 3 2 | CR2-211, CR2-255, CR2-264, CR2-265, CR2-298 |
| V-drain | a | verb drain | `drain --help`; `drain --no-such-option` | reports-and-system | 40 | 80 en, 80 de, 120 en of 2 states; rest sheets of all 2 states | 3 2 3 3 4 2 | CR2-211, CR2-265 |
| V-cleanup | a | verb cleanup | `cleanup --help`; `cleanup`; `cleanup --kept`; `cleanup --delete`; `cleanup --no-input`; `cleanup --exclude nope` | reports-and-system; reports-and-system cleanup.preview; reports-and-system cleanup.kept-items; reports-and-system cleanup.idle | 142 | 80 en, 80 de, 120 en of 7 states; rest sheets of all 7 states; text of single variants | 2 1 3 1 2 1 | CR2-038, CR2-078, CR2-118, CR2-202, CR2-211, CR2-255, CR2-264, CR2-265, CR2-275, CR2-287, CR2-298, CR2-303, CR2-388, CR2-392, CR2-393 |
| V-sweep | a | verb sweep | `sweep --help`; `sweep`; `sweep --machine`; `sweep --apply`; `sweep --no-such-option` | reports-and-system; reports-and-system cleanup.residues | 112 | 80 en, 80 de, 120 en of 5 states; rest sheets of all 5 states; full sheet again; text of single variants | 3 1 3 2 3 1 | CR2-211, CR2-255, CR2-265, CR2-272, CR2-298 |
| V-client | a | verb client | `client --help`; `client`; `client --no-such-option` | fully-onboarded | 74 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 3 3 3 2 3 | CR2-255, CR2-298 |
| V-client-status | a | verb client status | `client status --help`; `client status`; `client status --no-such-option` | fully-onboarded | 72 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states | 2 2 2 3 3 2 | CR2-255, CR2-292, CR2-298 |
| V-client-install | a | verb client install | `client install --help`; `client install claude`; `client install nope` | fully-onboarded | 72 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states; full sheets are the unchanged ones of the first pass (10:58), still the mock's missing route | 1 2 2 2 1 2 | CR2-255, CR2-292, CR2-298, CR2-303 |
| V-client-update | a | verb client update | `client update --help`; `client update claude`; `client update nope` | fully-onboarded | 72 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states; full sheets are the unchanged ones of the first pass (10:58), still the mock's missing route | 1 2 2 2 1 2 | CR2-255, CR2-292, CR2-298, CR2-303 |
| V-client-remove | a | verb client remove | `client remove --help`; `client remove claude`; `client remove nope` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheets of all states; full sheets are the unchanged ones of the first pass (10:58), still the mock's missing route | 1 2 2 2 1 2 | CR2-255, CR2-292, CR2-298, CR2-303 |
| S17 | b,e | the reports view | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 2 1 2 2 | CR2-072, CR2-099, CR2-100, CR2-101, CR2-118, CR2-280, CR2-283, CR2-285, CR2-336, CR2-337, CR2-371, CR2-393, CR2-394 |
| S18 | b,e | the system view | `plans` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 4 3 2 2 | CR2-044, CR2-078, CR2-118, CR2-202, CR2-277, CR2-298, CR2-387, CR2-389 |
| S27 | b,e | no report | `plans` | reports-and-system reports.empty | 24 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 4 2 3 3 | CR2-271, CR2-272, CR2-280, CR2-298 |
| S37 | b,e | the stop of the runtime | `runtime stop` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 3 2 2 | CR2-137, CR2-298, CR2-380, CR2-392 |
| S44 | b,e | the cleanup at the console | `(prompt)` | reports-and-system cleanup.preview | 20 | 80 en, 80 de, 120 en; rest sheet; text of single variants | 2 1 3 2 2 1 | CR2-038, CR2-118, CR2-202, CR2-287, CR2-298, CR2-393, CR2-394 |
| N27 | b,d | its help overlay | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 3 2 3 3 | CR2-101, CR2-280, CR2-283, CR2-285, CR2-336, CR2-355, CR2-367, CR2-393 |
| N28 | b,d | a report opened | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 2 2 3 1 | CR2-101, CR2-267, CR2-277, CR2-280, CR2-336, CR2-366, CR2-387, CR2-393, CR2-394 |
| N29 | b,d | its help overlay | `plans` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 3 2 2 2 | CR2-078, CR2-118, CR2-279, CR2-298, CR2-355, CR2-367 |
| N30 | b,d | the acts of the system view | `plans` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 3 3 2 2 | CR2-044, CR2-114, CR2-118, CR2-202, CR2-277, CR2-298, CR2-387, CR2-389 |
| N31 | b,d | the system view by role / window keys | `plans` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 3 1 3 1 1 | CR2-044, CR2-118, CR2-202, CR2-277, CR2-290, CR2-298, CR2-387, CR2-389 |
| N66 | b,d | a report read with its key | `plans` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 1 2 2 2 | CR2-072, CR2-091, CR2-100, CR2-101, CR2-118, CR2-280, CR2-283, CR2-285, CR2-336, CR2-337, CR2-371, CR2-390, CR2-393 |
| U043 | d | the system followed with --watch | `system --watch` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet | 3 3 4 2 2 3 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-298, CR2-387, CR2-389 |
| U044 | d | reminded later | `cleanup --remind` | reports-and-system cleanup.preview | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 4 4 3 | CR2-359 |
| U045 | d | everything kept for good | `cleanup --ignore` | reports-and-system cleanup.preview | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 1 3 2 2 | CR2-288, CR2-298, CR2-359 |
| U046 | d | kept items given back | `cleanup --release --all` | reports-and-system cleanup.kept-items | 20 | 80 en, 80 de, 120 en; rest sheet | 3 3 3 3 4 3 | ok |
| D111 | d | the detail of a plan-started report | `reports open rep-0142` | reports-and-system reports.unread | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet again | 2 3 3 2 2 2 | CR2-057, CR2-078, CR2-118, CR2-264, CR2-270, CR2-286, CR2-298, CR2-386 |
| D113 | d | seven unread reports in the view | `plans` | reports-and-system reports.unread | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 2 2 2 2 | CR2-272, CR2-280, CR2-283, CR2-285, CR2-298, CR2-347, CR2-371, CR2-393 |
| D114 | d | the raw parts of the tokens | `plan report fix-relay --tokens --components` | reports-and-system | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 1 2 1 1 | CR2-002, CR2-057, CR2-078, CR2-111, CR2-118, CR2-268, CR2-269, CR2-270, CR2-298 |
| D115 | d | the report of a plan with no change | `plan report docs-typo` | reports-and-system reports.completion-nothing | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 2 3 2 2 | CR2-078, CR2-118, CR2-266, CR2-270, CR2-276, CR2-298 |
| D116 | d | the report of an aborted plan | `plan report relay-aborted` | reports-and-system reports.completion-aborted | 22 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 3 2 2 | CR2-078, CR2-118, CR2-270, CR2-276, CR2-286, CR2-298, CR2-309, CR2-386 |
| D117 | d | a completion report that failed | `plan report relay-failed` | reports-and-system reports.completion-failed | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 3 2 2 | CR2-057, CR2-078, CR2-118, CR2-264, CR2-270, CR2-286, CR2-298, CR2-386 |
| D118 | d | the system view while it stops | `system` | reports-and-system system.draining | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 3 2 2 2 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-278, CR2-291, CR2-298, CR2-387, CR2-389 |
| D119 | d | stopping when done, at the console | `(prompt)` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 4 3 3 2 3 | CR2-137, CR2-277, CR2-278, CR2-298, CR2-392 |
| D120 | d | a stop asked by a signal: not withdrawn | `runtime stop --withdraw` | reports-and-system system.draining-signal | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 4 3 2 3 | CR2-278, CR2-298, CR2-303 |
| D121 | d | the check for a newer version: its result | `runtime upgrade --check` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 1 4 3 3 1 | CR2-274, CR2-298, CR2-359, CR2-381 |
| D122 | d | the upgrade while it runs | `(prompt)` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 3 2 3 2 | CR2-137, CR2-263, CR2-298, CR2-392 |
| D123 | d | runtime stop while nothing runs | `runtime stop` | reports-and-system system.stopped | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet again | 3 2 2 2 2 2 | CR2-137, CR2-298, CR2-392 |
| D124 | d | the job of one project | `cleanup --project pm-mcp-clients` | reports-and-system cleanup.items-25 | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 3 3 2 | CR2-038, CR2-078, CR2-118, CR2-202, CR2-287, CR2-391, CR2-393 |
| D125 | d | deleted without a question | `cleanup --delete --yes` | reports-and-system cleanup.preview | 20 | 80 en, 80 de, 120 en; rest sheet | 2 4 4 4 3 4 | CR2-202, CR2-298, CR2-359 |
| D126 | d | one kept item given back | `cleanup --release token-usage` | reports-and-system cleanup.kept-items | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 3 2 3 | CR2-298, CR2-359, CR2-388 |
| D127 | d | the durations of one project | `config cleanup --project pm-mcp-clients` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 3 3 2 2 | CR2-289, CR2-298, CR2-388 |
| D146 | d | read all, with nothing unread | `reports read --all` | reports-and-system reports.all-read | 20 | 80 en, 80 de, 120 en; rest sheet | 2 1 2 1 4 1 | CR2-117, CR2-303 |
| D149 | d | stopped now while it drains | `runtime stop --now` | reports-and-system system.draining | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 3 1 | CR2-261, CR2-262, CR2-273, CR2-277 |
| M-reports-and-system-reports.unread | c | state reports.unread of reports-and-system | `reports` | reports-and-system reports.unread | 20 | 80 en, 80 de, 120 en; rest sheet | 3 3 3 1 2 3 | CR2-048, CR2-264, CR2-285, CR2-298 |
| M-reports-and-system-reports.all-read | c | state reports.all-read of reports-and-system | `reports` | reports-and-system reports.all-read | 20 | 80 en, 80 de, 120 en; rest sheet | 3 3 3 2 2 2 | CR2-048, CR2-264, CR2-285, CR2-298 |
| M-reports-and-system-reports.empty | c | state reports.empty of reports-and-system | `reports` | reports-and-system reports.empty | 20 | 80 en, 80 de, 120 en; rest sheet | 4 4 4 4 4 4 | ok |
| M-reports-and-system-reports.completion-landed | c | state reports.completion-landed of reports-and-system | `plan report fix-relay` | reports-and-system reports.completion-landed | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 2 2 2 | CR2-057, CR2-078, CR2-118, CR2-264, CR2-270, CR2-286, CR2-298, CR2-386 |
| M-reports-and-system-reports.completion-nothing | c | state reports.completion-nothing of reports-and-system | `plan report docs-typo` | reports-and-system reports.completion-nothing | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 2 3 2 2 | CR2-078, CR2-118, CR2-266, CR2-270, CR2-276, CR2-298 |
| M-reports-and-system-reports.completion-aborted | c | state reports.completion-aborted of reports-and-system | `plan report relay-aborted` | reports-and-system reports.completion-aborted | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 3 2 2 | CR2-078, CR2-118, CR2-270, CR2-276, CR2-286, CR2-298, CR2-386 |
| M-reports-and-system-reports.completion-failed | c | state reports.completion-failed of reports-and-system | `plan report relay-failed` | reports-and-system reports.completion-failed | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 3 3 2 2 | CR2-057, CR2-078, CR2-118, CR2-264, CR2-270, CR2-286, CR2-298, CR2-386 |
| M-reports-and-system-system.running | c | state system.running of reports-and-system | `system` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; rest sheet | 3 4 4 2 2 3 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-298, CR2-387, CR2-389 |
| M-reports-and-system-system.draining | c | state system.draining of reports-and-system | `system` | reports-and-system system.draining | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 3 2 2 2 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-278, CR2-291, CR2-298, CR2-387, CR2-389 |
| M-reports-and-system-system.draining-signal | c | state system.draining-signal of reports-and-system | `system` | reports-and-system system.draining-signal | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 3 2 2 2 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-278, CR2-291, CR2-298, CR2-387, CR2-389 |
| M-reports-and-system-system.stopped | c | state system.stopped of reports-and-system | `system` | reports-and-system system.stopped | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 2 2 2 2 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-291, CR2-298, CR2-387, CR2-389 |
| M-reports-and-system-system.restarting | c | state system.restarting of reports-and-system | `system` | reports-and-system system.restarting | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 3 2 2 2 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-291, CR2-298, CR2-387, CR2-389 |
| M-reports-and-system-system.force-stop | c | state system.force-stop of reports-and-system | `system` | reports-and-system system.force-stop | 20 | 80 en, 80 de, 120 en; rest sheet | 3 2 3 2 2 2 | CR2-044, CR2-047, CR2-118, CR2-202, CR2-277, CR2-278, CR2-291, CR2-298, CR2-387, CR2-389 |
| M-reports-and-system-cleanup.idle | c | state cleanup.idle of reports-and-system | `cleanup` | reports-and-system cleanup.idle | 20 | 80 en, 80 de, 120 en; rest sheet | 2 3 4 3 1 2 | CR2-118, CR2-275, CR2-298, CR2-388 |
| M-reports-and-system-cleanup.preview | c | state cleanup.preview of reports-and-system | `cleanup` | reports-and-system cleanup.preview | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 2 2 1 | CR2-038, CR2-078, CR2-118, CR2-202, CR2-287, CR2-298, CR2-393 |
| M-reports-and-system-cleanup.running | c | state cleanup.running of reports-and-system | `cleanup` | reports-and-system cleanup.running | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet again | 2 1 2 2 1 1 | CR2-118, CR2-275, CR2-298, CR2-388 |
| M-reports-and-system-cleanup.completed | c | state cleanup.completed of reports-and-system | `cleanup` | reports-and-system cleanup.completed | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet again | 2 2 3 3 1 2 | CR2-118, CR2-275, CR2-298, CR2-388 |
| M-reports-and-system-cleanup.kept-items | c | state cleanup.kept-items of reports-and-system | `cleanup --kept` | reports-and-system cleanup.kept-items | 20 | 80 en, 80 de, 120 en; rest sheet; one single picture | 3 3 3 3 2 3 | CR2-118, CR2-264, CR2-298, CR2-393 |
| M-reports-and-system-cleanup.residues | c | state cleanup.residues of reports-and-system | `sweep` | reports-and-system cleanup.residues | 20 | 80 en, 80 de, 120 en; rest sheet; full sheet again | 3 1 3 1 3 1 | CR2-272, CR2-298 |
| M-reports-and-system-cleanup.items-25 | c | state cleanup.items-25 of reports-and-system | `cleanup` | reports-and-system cleanup.items-25 | 20 | 80 en, 80 de, 120 en; rest sheet | 2 2 3 3 3 2 | CR2-038, CR2-078, CR2-118, CR2-202, CR2-287, CR2-393 |

### Console, help, web access, refusals

| Row | Source | What it is | Command | Scenario, state | Pictures | Opened at full size | Scores | Verdict |
|---|---|---|---|---|---|---|---|---|
| V-ROOT | a,e:S53 | the program: help, version, an unknown verb, --tui | `--help`; `--version`; `bogus`; `--tui`; `plsn` | running-work | 104 | 80 en, 80 de, 120 en of 5 states; rest sheet of all 5 states | 2 3 3 3 3 3 | CR2-044, CR2-061, CR2-062, CR2-069, CR2-070, CR2-072, CR2-078, CR2-099, CR2-100, CR2-211, CR2-255, CR2-265, CR2-298, CR2-303, CR2-305, CR2-332, CR2-337, CR2-346 |
| V-web | a | verb web | `web --help`; `web`; `web --no-such-option` | fully-onboarded | 62 | 80 en, 80 de, 120 en of 3 states; sheets of all states | 2 2 3 1 2 2 | CR2-211, CR2-255, CR2-298, CR2-299, CR2-303 |
| V-web-enable | a | verb web enable | `web enable --help`; `web enable`; `web enable --lan`; `web enable --port 99999` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; sheets of all states | 2 2 2 2 3 2 | CR2-211, CR2-255, CR2-297, CR2-298 |
| V-web-disable | a | verb web disable | `web disable --help`; `web disable`; `web disable --no-such-option` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; sheets of all states | 2 2 1 1 3 1 | CR2-211, CR2-255, CR2-297, CR2-298, CR2-303 |
| V-web-pair | a | verb web pair | `web pair --help`; `web pair --label phone`; `web pair --no-such-option` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 1 1 2 | CR2-039, CR2-210, CR2-211, CR2-255, CR2-298, CR2-300, CR2-303 |
| V-web-open | a | verb web open | `web open --help`; `web open`; `web open --no-such-option` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; sheets of all states; 200 de, LANG=C, dumb and 60x20 text read | 2 2 3 3 3 3 | CR2-118, CR2-211, CR2-255, CR2-298, CR2-303 |
| V-web-qr | a | verb web qr | `web qr --help`; `web qr`; `web qr --no-such-option` | fully-onboarded | 60 | 80 en, 80 de, 120 en of 3 states; sheets of all states; 200 de, LANG=C, dumb and 60x20 text read | 3 4 4 3 3 4 | CR2-211, CR2-255, CR2-298, CR2-303 |
| V-web-devices | a | verb web devices | `web devices --help`; `web devices`; `web devices rename 2 tablet`; `web devices revoke 2`; `web devices revoke --others`; `web devices listener-off`; `web devices revoke 99` | onboarding; onboarding entry.lan-open | 140 | 80 en, 80 de, 120 en of 7 states; sheets of all states; 200 de, LANG=C, dumb and 60x20 text read | 2 2 3 2 2 2 | CR2-044, CR2-211, CR2-221, CR2-255, CR2-296, CR2-298, CR2-303, CR2-304, CR2-359 |
| V-completion | a | verb completion | `completion --help`; `completion bash`; `completion zsh`; `completion fish` | fully-onboarded | 80 | 80 en, 80 de, 120 en of 4 states; rest sheets of all states | 3 4 3 3 2 2 | CR2-211, CR2-216, CR2-298, CR2-378, CR2-383 |
| S01 | b,e | greeting, prompt, status block | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 4 3 3 2 3 3 | CR2-298, CR2-325, CR2-346, CR2-396 |
| S02 | b,e | pushed notice of a decision | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 3 4 3 3 2 4 | CR2-298, CR2-325 |
| S03 | b,e | Tab on an empty line | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; sheet; NO_COLOR, dumb and 60x20 text read | 2 2 3 1 2 1 | CR2-118, CR2-211, CR2-298, CR2-312, CR2-313, CR2-316, CR2-325, CR2-396, CR2-399 |
| S04 | b,e | Tab after plan | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; sheet; NO_COLOR, dumb and 60x20 text read | 2 2 2 1 2 2 | CR2-119, CR2-211, CR2-298, CR2-311, CR2-313, CR2-316, CR2-325, CR2-350, CR2-399 |
| S05 | b,e | Tab after config | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; sheet; NO_COLOR, dumb and 60x20 text read | 2 3 4 3 3 3 | CR2-211, CR2-255, CR2-298, CR2-314, CR2-316, CR2-325 |
| S06 | b,e | Tab on a question id | `(prompt)` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; sheet; NO_COLOR, dumb and 60x20 text read | 3 2 3 2 3 1 | CR2-211, CR2-298, CR2-311, CR2-314, CR2-316, CR2-325 |
| S07 | b,e | Tab in an option value | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; sheet; NO_COLOR, dumb and 60x20 text read | 2 2 3 3 3 3 | CR2-211, CR2-298, CR2-311, CR2-314, CR2-316, CR2-325 |
| S08 | b,e | Tab on a mistyped verb | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; sheet; NO_COLOR, dumb and 60x20 text read | 2 3 3 3 3 2 | CR2-211, CR2-298, CR2-312, CR2-314, CR2-316, CR2-325 |
| S09 | b,e | help at the console | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 2 2 2 3 4 3 | CR2-298, CR2-323, CR2-325, CR2-399 |
| S10 | b,e | an unknown verb at the console | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 3 3 4 4 4 4 | CR2-298, CR2-303, CR2-325 |
| S11 | b,e | Ctrl+R history search | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 1 2 1 1 1 | CR2-041, CR2-063, CR2-298, CR2-325, CR2-342, CR2-348, CR2-366, CR2-371 |
| S12 | b,e | the runtime lost at the console | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 3 2 3 2 | CR2-101, CR2-298, CR2-325, CR2-328 |
| S45 | b,e | an unknown plan | `plan nope` | running-work | 20 | 80 en, 80 de, 120 en; sheet; 200 de, LANG=C, dumb and 60x20 text read | 3 3 4 3 4 4 | CR2-303, CR2-304, CR2-398 |
| S46 | b,e | an unknown question | `answer Q-999 1` | running-work | 20 | 80 en, 80 de, 120 en; sheet; 200 de, LANG=C, dumb and 60x20 text read | 2 2 4 1 3 2 | CR2-159, CR2-298, CR2-303 |
| S48 | b,e | a usage error | `plans --no-such-option` | running-work | 20 | 80 en, 80 de, 120 en; sheet; 200 de, LANG=C, dumb and 60x20 text read | 3 3 4 3 3 4 | CR2-298, CR2-303 |
| S47 | b,e | the operator gate refuses an act (a coding agent's marker is set) | `plan pause fix-relay` | running-work | 20 | 80 en, 80 de, 120 en; sheet; 200 de, LANG=C, dumb and 60x20 text read | 4 4 4 4 4 3 | CR2-303, CR2-397 |
| N33 | b,d | the empty prompt and Enter: the status block | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en; sheet; full sheet; raw text read | 2 1 3 1 3 1 | CR2-298, CR2-308, CR2-325 |
| N34 | b,d | Ctrl+C at the empty prompt | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; sheet; TERM=dumb opened, its text read | 4 3 4 2 1 4 | CR2-298, CR2-325, CR2-329 |
| N35 | b,d | exit with questions open | `(prompt)` | running-work decisions.open | 20 | 80 en, 80 de, 120 en | 2 4 2 3 3 3 | CR2-298, CR2-324, CR2-325 |
| N36 | b,d | ! at the prompt | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; sheet; raw text read | 3 3 3 2 2 2 | CR2-063, CR2-298, CR2-302, CR2-325 |
| N37 | b,d | needs, then answer by number | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 1 1 1 1 1 1 | CR2-063, CR2-070, CR2-293, CR2-298, CR2-302, CR2-303, CR2-325 |
| N38 | b,d | a number without a list | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 2 2 2 2 1 1 | CR2-063, CR2-294, CR2-298, CR2-302, CR2-303, CR2-325, CR2-399 |
| N39 | b,d | the find field | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 3 2 4 2 4 3 | CR2-298, CR2-301, CR2-325 |
| N40 | b,d | the find field with a text | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 2 3 4 3 2 3 | CR2-091, CR2-298, CR2-301, CR2-325 |
| N41 | b,d | help of one verb | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 3 3 4 2 3 3 | CR2-119, CR2-211, CR2-298, CR2-325, CR2-350, CR2-399 |
| N42 | b,d | a bare number | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 2 3 4 3 4 3 | CR2-298, CR2-303, CR2-325 |
| N43 | b,d | several notices coalesced | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 3 4 3 3 2 4 | CR2-298, CR2-325, CR2-346, CR2-396 |
| N44 | b,d | answered elsewhere | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en | 4 4 4 3 3 4 | CR2-298, CR2-325 |
| N45 | b,d | the web pairing code with its QR | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 1 1 2 | CR2-039, CR2-210, CR2-298, CR2-300, CR2-325 |
| N46 | b,d | web: the ways in | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en | 1 1 3 1 2 2 | CR2-298, CR2-299, CR2-325 |
| N65 | b,d | a very long line pasted at the prompt | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en | 4 4 4 3 3 4 | CR2-298, CR2-325 |
| U002 | d | the entry over SSH: the ways in | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en | 4 4 4 4 4 4 | CR2-298, CR2-325, CR2-382 |
| U003 | d | web copy and web copy ssh: a way in copied | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 4 3 2 1 3 | CR2-039, CR2-210, CR2-298, CR2-300, CR2-325 |
| U011 | d | the notice of a new report | `(prompt)` | reports-and-system reports.unread | 24 | 80 en, 80 de, 120 en | 2 1 2 1 2 1 | CR2-298, CR2-321, CR2-325 |
| D001 | d | config set on a key owned by an aspect | `config set language.interface de` | fully-onboarded | 20 | 80 en, 80 de, 120 en | 4 4 4 4 4 4 | CR2-303, CR2-398 |
| D002 | d | a start before the machine is onboarded | `plan add --project pm-mcp-clients` | onboarding entry.unonboarded | 24 | 80 en, 80 de, 120 en; sheet; full sheet; raw text read | 3 3 3 3 3 3 | CR2-137, CR2-189, CR2-298 |
| D004 | d | the runtime not running, as JSON | `system --json` | reports-and-system system.stopped | 20 | 80 en, 80 de, 120 en; sheet; full sheet; raw text read | 4 4 3 3 4 3 | ok |
| D005 | d | an aspect that a project cannot set | `config harnesses --project pm-mcp-clients` | fully-onboarded | 20 | 80 en, 80 de, 120 en | 2 1 4 2 3 2 | CR2-298, CR2-303 |
| D016 | d | the prompt while the runtime stops | `(prompt)` | reports-and-system system.draining | 20 | 80 en, 80 de, 120 en | 3 4 3 3 3 3 | CR2-278, CR2-298, CR2-325 |
| D017 | d | the prompt while an upgrade runs | `(prompt)` | reports-and-system system.restarting | 20 | 80 en, 80 de, 120 en | 3 3 2 3 3 2 | CR2-298, CR2-310, CR2-325 |
| D018 | d | the greeting with nothing to do | `(prompt)` | running-work overview.empty | 20 | 80 en, 80 de, 120 en | 4 4 3 3 3 3 | CR2-298, CR2-325 |
| D019 | d | notice: a held plan | `(prompt)` | fully-onboarded | 26 | 80 en, 80 de, 120 en | 3 3 1 2 3 2 | CR2-040, CR2-298, CR2-309, CR2-325, CR2-395 |
| D020 | d | notice: a stalled plan | `(prompt)` | fully-onboarded | 26 | 80 en, 80 de, 120 en | 3 4 3 3 2 4 | CR2-298, CR2-309, CR2-325 |
| D021 | d | notice: a failed landing | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 3 3 1 2 3 3 | CR2-040, CR2-298, CR2-325 |
| D022 | d | notice: an integrity hold | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 3 4 3 3 2 3 | CR2-298, CR2-325 |
| D023 | d | notice: a condition that needs a fix | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 4 4 4 4 3 4 | CR2-298, CR2-325 |
| D024 | d | notice: new findings of an epic | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 4 4 4 4 3 4 | CR2-256, CR2-298, CR2-325 |
| D025 | d | notice: a project setup needs a credential | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 4 4 4 4 3 4 | CR2-298, CR2-325 |
| D026 | d | notice: a plan waits for the operator | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 4 4 3 4 3 4 | CR2-298, CR2-325 |
| D028 | d | notice: a waiver request | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 3 4 3 3 2 3 | CR2-298, CR2-325 |
| D029 | d | notice: a browser was paired | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 3 4 4 3 3 4 | CR2-298, CR2-325, CR2-359 |
| D031 | d | Enter at the prompt with an open project setup | `(prompt)` | projects-and-start projects.being-added | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 2 2 3 2 3 1 | CR2-298, CR2-308, CR2-325, CR2-399 |
| D032 | d | the find field left empty | `(prompt)` | running-work | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 4 3 3 3 | CR2-298, CR2-301, CR2-325, CR2-399 |
| D033 | d | notice: a decision with control sequences | `(prompt)` | fully-onboarded | 24 | 80 en, 80 de, 120 en | 4 4 4 4 4 4 | CR2-298, CR2-325 |
| D034 | d | web qr after web pair | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 1 1 2 | CR2-039, CR2-210, CR2-298, CR2-300 |
| D035 | d | open to the network: declined with Enter | `web enable --lan` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 4 4 4 4 4 4 | CR2-298 |
| D036 | d | open to the network: opened | `web enable --lan` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 3 3 1 1 3 | CR2-039, CR2-297, CR2-298 |
| D037 | d | the setup in the web app chosen | `(prompt)` | onboarding entry.unonboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 3 3 3 2 3 | CR2-118, CR2-298, CR2-325, CR2-379 |
| D038 | d | the entry question explained | `(prompt)` | onboarding entry.unonboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 2 3 2 2 2 | CR2-298, CR2-307, CR2-379 |
| D039 | d | exit twice with questions open | `(prompt)` | running-work decisions.open | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 3 4 2 4 3 3 | CR2-298, CR2-324, CR2-325 |
| D053 | d | a device revoked | `web devices revoke 2` | onboarding | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; NO_COLOR, LANG=C, TERM=dumb and 60x20 on the sheet | 2 3 3 3 3 3 | CR2-221, CR2-298, CR2-359, CR2-381 |
| D054 | d | every device revoked: the question | `web devices revoke --all` | onboarding | 20 | 80 en, 80 de, 120 en | 3 3 4 3 3 3 | CR2-221, CR2-298 |
| D057 | d | a direct answer to a decision in parts | `answer Q-012 1` | running-work decisions.open | 24 | 80 en, 80 de, 120 en | 2 2 4 2 3 2 | CR2-303 |
| D061 | d | full screen switched off, then plans | `(prompt)` | fully-onboarded | 20 | 80 en, 80 de, 120 en; rest sheet looked at twice; the retaken pictures on a sheet of their own | 3 2 3 2 3 3 | CR2-046, CR2-062, CR2-072, CR2-078, CR2-298, CR2-335, CR2-336, CR2-337 |
| D112 | d | unread reports in the greeting | `(prompt)` | reports-and-system reports.unread | 20 | 80 en, 80 de, 120 en | 4 4 3 3 3 3 | CR2-298, CR2-325 |
| D137 | d | the cleanup refused for a coding agent | `cleanup --delete --yes` | reports-and-system cleanup.preview | 20 | 80 en, 80 de, 120 en | 4 4 4 4 4 3 | CR2-303, CR2-397, CR2-398 |
| D138 | d | an answer to a decision already answered | `answer Q-007 2` | running-work decisions.answered-elsewhere | 20 | 80 en, 80 de, 120 en; sheet; full sheet | 2 2 3 2 3 2 | CR2-159, CR2-298, CR2-303, CR2-398, CR2-399 |
| D139 | d | an answer to a withdrawn decision | `answer Q-007 2` | running-work decisions.withdrawn | 20 | 80 en, 80 de, 120 en; sheet; full sheet | 2 2 3 2 3 2 | CR2-159, CR2-298, CR2-303, CR2-398, CR2-399 |
| D141 | d | the paired devices of an onboarded machine | `web devices` | fully-onboarded | 20 | 80 en, 80 de, 120 en | 2 3 4 3 2 2 | CR2-044, CR2-298, CR2-304 |
| D142 | d | the browser of this machine: revoke it? | `web devices revoke 1` | onboarding | 20 | 80 en, 80 de, 120 en | 3 2 3 3 3 3 | CR2-221, CR2-295, CR2-298 |
| D145 | d | notice: several reports at once | `(prompt)` | reports-and-system reports.unread | 26 | 80 en, 80 de, 120 en | 2 2 2 2 2 1 | CR2-256, CR2-298, CR2-309, CR2-322, CR2-325 |
| D148 | d | a stop refused for a coding agent | `runtime stop --now` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en | 4 4 4 4 4 3 | CR2-303, CR2-397, CR2-398 |
| D150 | d | notice: a stop asked in another client | `(prompt)` | reports-and-system system.running | 20 | 80 en, 80 de, 120 en; sheet; full sheet | 3 3 3 3 3 3 | CR2-298, CR2-325 |
| D151 | d | an act on a hold that is gone | `plan resolve fix-relay H-1001 --act retry` | running-work control.overdue-clears | 20 | 80 en, 80 de, 120 en | 2 2 3 2 3 1 | CR2-159, CR2-303 |

## The evidence of the scores

### Overview, needs, running work

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-status` | status and status --ended use other words and columns than the overview | Times of plans are left out; `off track:…` is cut also at 120 | Counts agree; in --by epic Relay metrics is missing because the mock epic list omits it (`mock`, running-work.json overview, epic plans) | Needs scroll off the first screen at 80 | Addresses are torn (`pull/2\|14`) in --ended | --watch looks like a finished status |
| `V-plans` | --by epic gives the same screen as no option | Ended work does not announce older pages; json is complete | `--project nope` is answered as an empty project | 9 of 18 needs hidden above empty rows | German at 120 and 200: `zusammengef…`; at 120 `vom Weg ab: wiederholend · …` loses #214 | `landing landing CI failure`; two states in one row |
| `V-needs` | Rows and commands agree with the overview, the numbering does not | All 18 needs with act, id, scope, age and command | Page past the end is said with the number that waits | The command stands on every row | `die e\|rste` torn at 80 in German; ages cut | Three equal rows `Drop the legac…` |
| `V-find` | Same rows with and without --print | No place on decisions, reports and epics; #214 not shown | Commands and matches are right; no match is said plainly | Choice by number after the list works | `relay-\|cursor-order-v1` torn at 80 | `find` alone answers with a bare sentence |
| `V-questions` | List names no command as needs and find do; columns uneven | Question, blocking and recommendation are there | `--plan nope` answers `No open questions.` | The way to answer has to be known | No torn rows except long German first lines | `waiting since 16:02` for an entry of October |
| `S13` | Header, bands and footer follow the decided form; Runs and Waits run together at 80 | 9 of 18 needs are behind `9 more` at 120 | Counts in header and bands agree | Selection starts on the heading, so the first Enter runs no act | Age cut to `70 d …` | Scope and age jump from row to row at 120 |
| `S14` | `actions` holds numbers that only select at 80 | All keys of the level but a are listed | `1 2 3 4 5 6 7 8 9 act on row` is not true at 80 | The selected row shown is only the heading | `/` is torn from `filter` at 80 | `Enter → l o open` merges two different keys |
| `S15` | Row 9 has other columns than rows 1 to 8 | All needs are reachable, `4 more below` says the rest | Acts and commands fit the needs | Numbers and commands stand in reach | Ages cut; `Clean up  cleanup` without age and scope | Commands tell the act clearly |
| `S16` | Outcome words differ from status --ended | Reasons missing at 80, older pages not announced | Order and dates are right | Short and readable, Esc and filter offered | German outcome cut to `zusammengef…` at 120 and 200 beside an empty row | German `abgebrochen` for two outcomes |
| `S19` | Drawn as a selected row, unlike a message | Enrolling a project is not named | Offers a plan in a project although 0 are enrolled | The next step is cut off at 80 | Enter does nothing though offered | `projects lists the 0 enrolled projects.` |
| `S49` | Attention marks carry three different treatments | No time on any plan; `off track:…` cut at 120 as well | Counts agree with the overview | 18 needs push the tree below the first screen at 80 | At 60 every tree row is torn: `execut\|e · paused`; at 200 lines are cut at 80 | `! 2  pm-mcp-clients` does not say what is counted |
| `S50` | Same command words as the overview, other numbers | All 18 needs in one list | Numbers count in the console only, which is not said | Command on every row | At 60 the commands are torn: `answer Q-\|009`, `credentia\|ls` | Three equal rows `Session log an…` |
| `S51` | State words stay English in German | Phases, tasks, tokens and pull request are there | Task counts agree | Indented tree reads well | Address runs over the edge at 80 | Only the id, no title of the plan |
| `S52` | Same form as find in the shell | Place missing on decisions, reports and epics | All ten matches fit the text | Open by number | `relay-\|cursor-order-v1` torn at 80 | Kinds are named in words |
| `S53` | One verb stays English in German | All verbs and options listed | Descriptions fit the verbs | Long list without groups | At 60 texts are torn: `residu\|e sweep.`, and the rest starts in column 0 | `Recipe-Aktionen.` says nothing |
| `S54` | Figures stand in ragged columns | Runtime, work, workers, jobs, models and clean-up are there | Sums agree; `today 08:14` in German is mock content (reports-and-system.json) | Dense, models cannot be compared downwards | Long lines torn at 80 | Last line is a bare list of commands |
| `S55` | Age and command stand in other places per report | Subject, age and command are there | Unread count and rows agree | Three lines per report | LANG=C: the subject ends in `.` and `..` on the next line; 60 tears `r\|eports open` | Command names the report |
| `S58` | Leaves with the sentence the design draws | The sentence says what arrived | `nothing arrived` is right for this run | One key and no question | The overview is gone, only the sentence stays | One plain sentence in both languages |
| `S59` | Does nothing at the root, as decided | Same content as S13 | State unchanged | No harm from the key | Ages cut as in S13 | The footer does not offer the key |
| `N01` | At 80 the group row and the need rows below it both carry numbers | At 80 the other three groups vanish when one is opened | `7 more` stands for 4 needs and 3 groups; 14 of 18 needs are hidden | Empty rows below, yet the groups are pushed out | No stray cell and nothing torn | `1` stands on two rows at 80 |
| `N02` | Tab goes to the first row of the next band as designed | Same content as S13 | Right row selected | Quick way between bands | Reversed cell left on the heading line | Two reversed places on one screen |
| `N03` | 80 and 120 give different matches | `Release Fix Relay Transport` missing at 120 | Only drawn rows are searched | No key for leaving or clearing is named | Nothing torn | No cursor shows that typing goes into the field |
| `N04` | 80 and 120 give different matches | Hidden needs are left out | Only drawn rows are searched | Esc is not named | Nothing torn | Same screen as while typing; the running plan has lost its heading |
| `N05` | Other empty lists say a sentence | No message at all | Nothing matches, which is right | No way back is named | Nothing torn | An empty screen can also be a failure |
| `N06` | The overview does not offer a in its key line at any width | No menu and no word on a selected need | The keys that are offered fit the row | A key that works one level deeper is dead here | A reversed cell stays beside the heading `Needs you` | Nobody learns that acts on a need start elsewhere |
| `N07` | The project level offers a on the same plan | No menu on a running plan | 15-overview.adoc:378 binds a to plan rows | Pause needs a detour through the plan | Reversed cell left on the heading line | No line says why nothing happens |
| `N08` | `✗ reconnecting` takes the place of the counts as decided | The rows stay readable | The state is shown at once | No question and no jump | Ages cut as in S13 | The word says what happens |
| `N09` | Same screen as without the option | No epic is shown | The option asked for is not applied | No hint that a project is needed | Ages cut as in S13 | The person cannot tell that the option was dropped |
| `N10` | 120 equals the drawing of the view by plan | Details line left out at 80, as designed | States, tasks and pull request agree | Actions, epic and grouping are offered | German details line at 120 ends in `· …` and loses #214 | `landing landing CI failure` at 80 |
| `N11` | Same layout as S13 | Last row reached and drawn | G goes to the last row | One key | Reversed cell left on the first line | Clear which row is selected |
| `N12` | Bands keep their share as designed | `16 more` above six empty rows at 80, `10 more` above ten at 120 | Count 21 agrees in header and band | The rest is one Enter away | Ages cut as in S13 | Rows without progress because the mock has none |
| `N32` | The status row is used for a refusal as elsewhere | The ended plan is not shown, only the refusal | The refusal comes from the mock, which has no route for this plan (`mock`) | List and selection stay as they were | Two sentences without a stop, cut at 80 and in German also at 120; `zusammengef…` at 120 and 200 | `This entry does not exist` about a row that is still listed |
| `N63` | State column fixed at 120, moving with the word length at 80 | Phases, tasks and tokens are there | o opens the plan of the need (another plan per width, by the capture) | `waits for held…` and `off t…`: the two reasons to look are cut at 80 | At 80 siblings TASK-001 and TASK-003 stand at different depths | `waits for landing failed · Drop the legacy endpoints` ends a line that begins with that name |
| `D003` | Error document as designed; German says Sie | Error, reason and way on | --watch with --json is refused as designed | One line, usable in a script | Runs over the edge at 80, which is right for a document | Says exactly what to change |
| `D060` | Same layout as the plain overview | No plan is shown as pausing at any width | The overview says running; the scenario sets pausing only in its control list (`mock`) | Same reach as the plain overview | A reversed cell stays beside the heading `Needs you` | A pause that was asked for cannot be seen |
| `D062` | 120 equals the drawing of the view by epic | Epic, plans without epic and work alongside; Relay metrics is missing in the epic list of the mock (`mock`) | Grouping and row are kept as left | The person goes on where they stopped | Nothing broken | `landing landing CI failure` at 80 |
| `D063` | Outcome words differ from status --ended | All seven entries; reasons missing at 80 | Order and dates are right | Older pages load while moving down | German outcome cut to `zusammengef…` twice at 120 and 200 | German `abgebrochen` for two outcomes |
| `D064` | --ended keeps its place only when there is a project | No word about ended work | Answers another question than the one asked | Next step cut off at 80 | Enter does nothing though offered | `nothing runs` says nothing about ended work |
| `D140` | Same form as every search | Report has no place | Outcome cancelled is right | Open by number | Nothing broken | German `abgebrochen` leaves open who stopped it |
| `M-running-work-running_work.active` | at 120 scope and age stand at another column per row; en and de agree | header and bands are there; from 120 nine needs hide behind "9 more" | counts agree with the mock: 8 + 2 + 5 + 3 = 18, runs 2, waits 2 | selection on the heading; at 80 title, phase and time run together | every age ends in "…" | "paused at execute · paused" says one thing twice |
| `M-running-work-overview.running` | at 120 scope and age stand at another column per row; en and de agree | header and bands are there; from 120 nine needs hide behind "9 more" | counts agree with the mock: 8 + 2 + 5 + 3 = 18, runs 2, waits 2 | selection on the heading; at 80 title, phase and time run together | every age ends in "…" | "paused at execute · paused" says one thing twice |
| `M-running-work-overview.empty` | en and de say the same; one sentence instead of the agreed two lines | at 80 the second half with the way to the projects is missing | proposes a plan although "0 enrolled projects" | a cut sentence drawn as a selected row; Enter opens nothing | the sentence ends in "starts a plan;…" | nothing says that a project is missing |
| `M-running-work-overview.setup-only` | title Open Questions is in capitals unlike the other views | the question, its effect and its undo are there; no command to answer it | Q-031 stands as the mock serves it | the recommendation and the wait stand in one plain line | long lines tear at 80 and 60 columns | "recommended: no, with pm-api" does not say what no means for the setup |
| `M-running-work-overview.plan-ending` | the print says waiting_for_you and waiting_for_operator, the view uses words | the failed landing is named without what failed or since when | the plan and its phase match the mock | the failed landing gives no next step on the plan row | printed lines tear at 80 and 60 columns | "waiting for you" and "waits for landing failed" name two different waits |
| `M-running-work-overview.needs-changed` | at 120 scope and age stand at another column per row; en and de agree | header and bands are there; from 120 needs hide behind "N more" | needs, runs and waits as served | selection on the heading; at 80 title, phase and time run together | every age ends in "…" | "paused at execute · paused" says one thing twice |
| `M-running-work-overview.needs-resolved` | at 120 scope and age stand at another column per row; en and de agree | header and bands are there; from 120 needs hide behind "N more" | needs, runs and waits as served | selection on the heading; at 80 title, phase and time run together | every age ends in "…" | "paused at execute · paused" says one thing twice |
| `M-running-work-overview.plan-started` | at 120 scope and age stand at another column per row; en and de agree | header and bands are there; from 120 needs hide behind "N more" | the new plan is there and counted, as served | selection on the heading; at 80 title, phase and time run together | every age ends in "…" | "paused at execute · paused" says one thing twice |
| `M-running-work-process.running` | at 80 siblings are indented by the length of their state word; 120 has columns | tokens without the count of tasks not measured; path, changes and tree are there | state, times and tokens agree with the process served | running leaf selected and path open, as designed | "waits for held…" and "off t…" cut at 80 | "running … waits for held"; "attempt 1 4 min" |
| `M-running-work-process.phase.init` | at 80 siblings are indented by the length of their state word; 120 has columns | tokens without the count of tasks not measured; path and tree are there | phase init runs, as served | running leaf selected and path open, as designed | header line cut at 80 in "waits for held" | "running … waits for held" |
| `M-running-work-process.phase.refine` | at 80 siblings are indented by the length of their state word; 120 has columns | tokens without the count of tasks not measured; path and tree are there | phase refine runs, as served | running leaf selected and path open, as designed | header line cut at 80 in "waits for held" | "running … waits for held" |
| `M-running-work-process.phase.outline` | at 80 siblings are indented by the length of their state word; 120 has columns | tokens without the count of tasks not measured; path and tree are there | phase outline runs, as served | running leaf selected and path open, as designed | header line cut at 80 in "waits for held" | "running … waits for held" |
| `M-running-work-process.phase.plan` | at 80 siblings are indented by the length of their state word; 120 has columns | tokens without the count of tasks not measured; path and tree are there | phase plan runs, as served | running leaf selected and path open, as designed | header line cut at 80 in "waits for held" | "running … waits for held" |
| `M-running-work-process.phase.execute` | "sub-workflow Verify the change" stands in the column of the phases; "0 of 1 tasks done" | tokens without the count of tasks not measured; path and tree are there | phase execute runs, as served | running leaf selected and path open, as designed | header line cut at 80 in "waits for held" | "running … waits for held" |
| `M-running-work-process.phase.sanity-check` | at 80 siblings are indented by the length of their state word; 120 has columns | tokens without the count of tasks not measured; path and tree are there | phase sanity-check runs, as served | running leaf selected and path open, as designed | header line cut at 80 in "waits for held" | "running … waits for held" |
| `M-running-work-process.phase.finalize` | at 80 siblings are indented by the length of their state word; 120 has columns | tokens without the count of tasks not measured; path and tree are there | phase finalize runs, as served | running leaf selected and path open, as designed | header line cut at 80 in "waits for held" | "running … waits for held" |
| `M-running-work-process.loopback` | at 80 siblings are indented by the length of their state word; 120 has columns | the second pass of the phase is shown | second pass and times as served | running leaf selected and path open, as designed | "waits for held…" and "off t…" cut at 80 | "running … waits for held"; "attempt 1 4 min" |
| `M-running-work-process.nested-3-deep` | at 80 siblings are indented by the length of their state word; 120 has columns | all nested levels are open down to the running leaf | times and names as served | running leaf selected and path open, as designed | only the header is cut at 80 | "running … waits for held" |
| `M-running-work-process.pruned-lane` | at 80 the phase is indented by its state word | the phases left out by the lane are named | tokens, time and steps as served | short, running step selected | nothing cut at 80 | title and time run together |
| `M-running-work-process.new-version` | the printed tree and the view order the facts of a node differently | a token floor does not say what is not measured; nothing about the hold | states and times match the mock | the off-track signal is the first thing cut from the task | printed head and second line tear at 80 columns | at 80 columns the depth of the tree cannot be read |
| `M-running-work-process.failed-tool` | same columns in all tasks; German translated | head lacks the phase; entries complete | entries, times and tokens as served | reads top to bottom | nothing torn at 80 | entries say in words what happened |
| `M-running-work-process.off-track` | same columns in all tasks; German translated | head lacks the phase; entries complete | entries, times and tokens as served | reads top to bottom | nothing torn at 80 | entries say in words what happened |
| `M-running-work-process.ended-task` | same columns in all tasks; German translated | head lacks the phase; entries complete | entries, times and tokens as served | reads top to bottom | nothing torn at 80 | entries say in words what happened |
| `M-running-work-process.tokens-complete` | German prints "done", "running", "planned"; full screen says "fertig", "läuft" | no tokens by phase or role although --tokens asks for them | the total agrees with the mock | clear columns; the named next command is the same command | link and --tokens torn at 80 | the person gets the same screen for the named command |
| `M-running-work-process.tokens-partial` | German prints "done", "running", "planned"; full screen says "fertig", "läuft" | no tokens by phase or role although --tokens asks for them | the total agrees with the mock | clear columns; the named next command is the same command | link and --tokens torn at 80 | "≥ 412 k" without a word why it is a floor |
| `M-running-work-process.tokens-none` | German prints "done", "running", "planned"; full screen says "fertig", "läuft" | no tokens by phase or role although --tokens asks for them | "none yet" as served, beside two finished tasks (mock) | clear columns; the named next command is the same command | link and --tokens torn at 80 | the person gets the same screen for the named command |
| `M-running-work-process.tokens-not-measured` | German prints "done", "running", "planned"; full screen says "fertig", "läuft" | no tokens by phase or role although --tokens asks for them | "0 (0 in · 0 out)" although nothing was measured | clear columns; the named next command is the same command | link and --tokens torn at 80 | 0 reads as "cost nothing" |
| `M-running-work-intent.ready` | the printed tree and the view order the facts of a node differently | a token floor does not say what is not measured; nothing about the hold | states and times match the mock | the off-track signal is the first thing cut from the task | printed head and second line tear at 80 columns | at 80 columns the depth of the tree cannot be read |
| `M-running-work-decisions.open` | one or two blanks before the phase; "setup of", "epic", "machine" in German too | id, scope, block and undo; no command to answer | 8 as served | two or three lines per question, no way on | "nicht r\|ückgängig" torn at 80; heading scrolled off in German | "waiting since 16:02" for items of 70 days |
| `M-running-work-process.ended-plan` | German line keeps "ended" | outcome, reason and end time are served and not shown | 1 h 30 min as served; "tokens so far" for an ended plan | the person has to open the report to learn the outcome | nothing cut | cannot tell merged from cancelled except by the title |
| `M-running-work-decisions.answered-elsewhere` | one or two blanks before the phase; "setup of", "epic", "machine" in German too | id, scope, block and undo; no command to answer | 7 after one question left, as served | two or three lines per question, no way on | "nicht r\|ückgängig" torn at 80; heading scrolled off in German | "waiting since 16:02" for items of 70 days |
| `M-running-work-decisions.withdrawn` | one or two blanks before the phase; "setup of", "epic", "machine" in German too | id, scope, block and undo; no command to answer | 7 after one question left, as served | two or three lines per question, no way on | "nicht r\|ückgängig" torn at 80; heading scrolled off in German | "waiting since 16:02" for items of 70 days |
| `M-running-work-control.ready` | the head cuts the hold while the rest of the row stays free | what holds the plan, and since when, is not said | the states shown match the mock | what to do next is not on the plan row | a word of the head is cut at 80 columns | two selection bars stand on the screen while the menu is open |
| `M-running-work-control.pause` | the menu speaks of a paused plan, the head of a running one | the head does not say since when or by whom it is held | head says running while the menu offers Start | the menu opens on the right acts but the state above misleads | the held state is cut at 80 columns | running, held and Start stand together; two selection bars |
| `M-running-work-control.pause-withdrawn` | the head words differ from the words of the menu | what holds the plan is not said | "running" and "waits for held" stand in one head | the menu offers Pause again, but nothing says the pause was withdrawn | the head is cut at 80 columns | "running ... waits for held" can be read both ways |
| `M-running-work-control.holds` | the German act names the hold, the English one does not | nothing says what holds the plan or which change is meant | the acts fit the hold the mock serves | the acts are in reach with one key each | menu and plan draw whole at 80, 120 and 200 | "Accept the change..." does not say which change |
| `M-running-work-control.overdue` | one decision row has no id while the others have one | no row says that something is overdue | the needs match the mock | subjects are cut to 15 cells also at 200 columns | at 60 columns the command tears: "answer Q-\|009" | cut subjects make two needs look the same |
| `M-running-work-control.overdue-clears` | the German act names the hold, the English one does not | nothing says what holds the plan or which change is meant | the acts fit the hold the mock serves | the acts are in reach with one key each | menu and plan draw whole at 80, 120 and 200 | "Accept the change..." does not say which change |
| `M-running-work-control.settings` | aligned columns, same in both languages | value and origin of every setting and the way to change | values and origins as served | read at a glance | nothing cut or torn | a few values are names the screen does not explain |
| `M-running-work-control.epic` | needs cut to 13 cells, plan list with full ids | head lacks needs count and running since | counts and tokens as served | longer than 24 lines, the head is gone | "epic findings relay-harden…" cuts a command | events with a time and no date |
| `M-running-work-control.decomposition` | numbers restart per workstream; German keeps "after" and "surface overlaps" | no acts, no prompt, failing plan not named | plans and order as served; the overlap has two plans, one is shown | a dead end after "1 check fails" | words torn at 80 | which plan fails has to be guessed |
| `M-running-work-control.chat` | same frame in both languages | question, answer and proposed change | as served | clear prompt | nothing torn | acts say what they do |
| `M-running-work-control.review` | fields neither indented nor aligned | statement, rules, proposal and acts | as served | acts clear, text block hard to scan | "co\|nnection", at 120 "cursor wri\|te" | acts say what they do |
| `M-running-work-control.tokens` | needs cut to 13 cells, plan list with full ids | one plan of seven in the breakdown | the rows do not add up to the sum and nothing says why | longer than 24 lines, the head is gone | "epic findings relay-harden…" cuts a command | "Tokens" is line, heading and sum |
| `M-running-work-control.archive` | the shape of the refusal differs from the other refusals | nothing about the plan or whether it was archived | the refusal is true: the mock has no such route | "look at the details" names no place where they are | drawn whole; only the long line wraps in the word | "The refusal carries a code this client does not know." means nothing to an operator |
| `M-running-work-explorer.long-id` | starred and unstarred names start at different columns | need words kept; at 80 the other facts of the long row are left out | as served | long id shortened, need words stay, as designed | no tear; at 120 the long id breaks the column | order and words are clear |
| `M-running-work-work.long-list` | the view shows nothing, the print shows nine needs | neither plans nor epic are shown, although the print says 3 plans and 1 epic | the header counts one running plan, the body shows none | a blank screen gives no sentence and no next step | nothing torn in the view; the print cuts its first line | a blank body can mean empty, loading or broken |
| `M-running-work-work.twenty-running` | at 120 scope and age stand at another column per row; en and de agree | rest of the running plans hides behind "16 more" and "10 more" although lines are free | the count of running plans agrees with the mock | selection on the heading; at 80 title, phase and time run together | every age ends in "…" | "paused at execute · paused" says one thing twice |
| `M-running-work-identity.marks-chosen` | names with and without mark do not line up | [CL] and [CR] shown; plan-marshall has none in the mock | "ready" for a project whose setup is open | marks tell the projects apart | nothing cut | "needs you: 1 · ready" contradicts itself |

### Plan, activity, holds

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-plan` | Tree of the print and of the screen differ in split, state words and path (CR2-057, CR2-118, CR2-110) | --tokens and --components add nothing to the plain tree; the hold is absent (CR2-001, CR2-007) | 'No running plans.' while two run (CR2-010) | The tree opens at the running task and --print, --json, --activity work; columns shift at 80 (CR2-044) | A link, a command and paths are torn at 80 (CR2-298) | 'waits for held · Fix Relay Transport' cannot be understood (CR2-007) |
| `V-plan-add` | The keys line has '?  ›' without leave, the project question has leave without '?' (CR2-137) | All source kinds and the stored description are shown; the option texts are English in the German help (CR2-118) | Projects with their readiness and the stored source are right | Asking for the missing project is good; nothing says how to leave step 1 (CR2-137) | 'interactive / ly' torn, JSON printed at a terminal (CR2-298, CR2-116) | 'start.sources needs a source' is an internal id (CR2-116) |
| `V-plan-pause` | Uncoloured tick where cancel has a green one; Task against Aufgabe (CR2-359, CR2-256) | Three points, each with its meaning; the epic that is told is missing in the result (CR2-359) | A plan that does not exist is asked 'Where does nope hold?' (CR2-104) | The best question of the set: each point says what happens to the work | No fault in the frames | A bare '›' below '←' does not say what Enter does (CR2-137) |
| `V-plan-start` | Tick without colour (CR2-359) | The refusal names neither the state running nor the acts it allows (CR2-117) | The start and both refusals are right in fact | 'Reload the view' helps nobody in a shell (CR2-117) | Nothing torn, exit codes 0 and 1 | 'The current state does not offer it' leaves the state to be guessed (CR2-117) |
| `V-plan-findings` | The help's option names are yellow (CR2-211), the German help stays English (CR2-118) | Only the refusal can be seen: the mock has no route for the findings | The refusal says truthfully that no route matched | It sends to details that the client does not show (CR2-272) | The route is torn at 80 and 60 columns (CR2-298) | `a code this client does not know` names no code (CR2-272) |
| `V-plan-watches` | The help's option names are yellow (CR2-211), the German help stays English (CR2-118) | Only the refusal can be seen: the mock has no route for the watches | The refusal says truthfully that no route matched | It sends to details that the client does not show (CR2-272) | The route is torn at 80 and 60 columns (CR2-298) | A good and an unknown plan give the same text, by the mock's limit |
| `V-plan-cancel` | --no-input names its option here, but as a sentence without mark (CR2-303) | Neither plan, consequence nor pull request is named before the end (CR2-103) | --reason ends the plan at once, without the consent (CR2-005) | A reason is typed for a plan that does not exist (CR2-104) | The frames are clean | 'Reason  ›' says nothing of the act it belongs to (CR2-103) |
| `V-plan-abandon` | Same bare 'Reason  ›' as cancel, so the two acts look identical (CR2-103) | No word of what abandon keeps or loses (CR2-103) | A running plan, which cannot be abandoned, is asked for its reason (CR2-104) | The refusal comes after the typing (CR2-104) | The frames are clean | Abandon and cancel cannot be told apart on the screen (CR2-103) |
| `V-plan-resolve` | No tick, no cross, no arrow in any of its answers (CR2-303) | The acts and the source of the hold id are named nowhere (CR2-107) | 'Still held' with the true cause; the acts are missing (CR2-303) | From a shell the hold cannot be resolved without knowing its id (CR2-107) | German screen with an English error of the option parser (CR2-303) | 'Hold ID' explains '<holdId>' (CR2-350) |
| `V-plan-settings` | The table with value and origin is clear and aligned | Every aspect with its level is shown | A set, a removed and a mistyped setting get the same sentence (CR2-105) | Four commands named 'Change a value' without saying of what (CR2-242) | No fault in the frames | 'the plan's version becomes 8' does not say what was changed (CR2-105) |
| `V-plan-chat` | The prompt differs from the other dialogues and has no leave key (CR2-137) | The proposal shows the old and the new line and when it applies | A chat with the plan 'nope' opens; may be the mock (CR2-104) | The three starters and the proposal are easy to read | 'Why i / s it in this phase?' is torn (CR2-298) | An empty line leaves by the head and accepts by the prompt (CR2-015) |
| `V-plan-report` | Tokens row loses its label with --tokens and value columns move (CR2-111) | Outcome, decisions, own calls, change map and tokens are all there | The sums agree (412 k; 52 k is 13 %); the coverage sentence says the opposite (CR2-111) | A running plan is refused like an unknown one (CR2-117) | '52 k tokens13 %', '(l / eft to the plan)', 'we / bsocket' (CR2-111, CR2-298) | 'retryable 1 · stall 1' is raw vocabulary (CR2-111) |
| `V-plan-timeline` | The verb named by the command list is not there | Nothing of a timeline can be read; known as open in 01-commands.adoc:190 (CR2-115) | The valid id is called not accepted (CR2-115) | A person corrects the id, which is right (CR2-115) | The help of plan is printed for timeline --help (CR2-115) | 'lists them' refers to nothing (CR2-115) |
| `S20` | Frame, path and footer as designed | The hold is not told, nor the 2 of 17 tasks not measured (CR2-007, CR2-057) | 'running' for a plan that is held (CR2-007) | Opens at the running task; '2 of 3 tasks done' helps | 'attempt 1 4 min' runs together, columns shift at 80 (CR2-044) | 'waits for held · Fix Relay Transport' (CR2-007) |
| `S21` | The path uses a raw node id and drops the project and the epic (CR2-110) | Role, model, attempt, time, tokens and every kind of entry are shown | Head and entries agree | Aligned and readable at 80 and 120 | The warning sign has no colour (CR2-358) | 'execute.envelope' is not a name the tree uses (CR2-110) |
| `S22` | Same path fault as the activity (CR2-110) | Nothing more is shown than the row had | The text is right | Opening a row that fits brings nothing (CR2-113) | The row stands twice (CR2-113) | The copy reads like a second entry (CR2-113) |
| `S23` | Menu entries and keys follow the design; two bars (CR2-114) | The decision's id is in the menu, its cause is not on the screen (CR2-007) | 'landing failed' in the head, a decision in the menu (CR2-007) | The needed act stands first | No fault in the frames | Which of the two waits blocks the plan must be guessed (CR2-007) |
| `S33` | Two selection bars (CR2-114) | No held, no cause, no file (CR2-007) | 'execute · running' for a plan on an integrity hold (CR2-007) | Accept or abort must be chosen without knowing what changed (CR2-007) | No fault in the frames | 'Accept the change…' does not say which change (CR2-007) |
| `N13` | The overlay lists the registry's keys | Every key of the view is there | Offers the completion report while the plan runs (CR2-355) | Hard to scan as running text at 80 | Keys torn from their acts at line ends (CR2-355) | '!' at a line end, 'what waits' on the next (CR2-355) |
| `N14` | Same frame as the plan view | `waits for held` without what holds it (CR2-007); the folded state is still not reached | The path names the plan twice when its own line is selected (CR2-351) | Space on phase refine, which has nothing below it, changes nothing and says nothing | A reversed cell stays at the right edge of TASK-003 at every width (CR2-351) | At 80 the depth of the tree cannot be read (CR2-079) |
| `N15` | Same frame as the plan view | Everything is open; same gaps in the head (CR2-007, CR2-057) | Same head as S20 (CR2-007) | Open all works and keeps the selection | Columns shift at 80 (CR2-044) | Same head wording as S20 (CR2-007) |
| `N16` | Two selection bars, only the lower one with the mark (CR2-114) | All acts of a running plan are listed | Same head as S20 (CR2-007) | Each act has its letter | No fault in the frames | Which bar Enter runs must be guessed (CR2-114) |
| `N17` | The path turns into figures at 80 and names the id at 120 (CR2-110) | State letters, figures, renames and unplanned files are shown | 16 files against 12 rows is the mock's contradiction | The unplanned files are marked, the figures are not in columns (CR2-349) | The rename's source is cut with free space beside it (CR2-349) | At 80 nothing says whose changes these are (CR2-110) |
| `N18` | Same path fault as the list (CR2-110) | The hunks with their figures are shown | The lines agree with the row's figures | Long lines are cut with '…' at 80 | An empty first row above the list (CR2-349) | At 80 the plan is not named (CR2-110) |
| `N19` | Same frame as the overview | Plans, epics, needs and ended work of the project | 70 d against 2 h 10 min is the mock's contradiction | Reached with one key from the plan | Clean at 120; at 80 title and phase have one blank between them, as 15-overview.adoc:121 says | The state words are plain |
| `N20` | Same path fault as S21 (CR2-110) | Same content as S21 | Head and entries agree | The way back keeps the selected task | The warning sign has no colour (CR2-358) | 'execute.envelope' in the path (CR2-110) |
| `N59` | y, n, q and ? as in other consents | Plan, pull request and consequence are not named (CR2-103) | Reason first, consent after it, as designed | Two steps, no default on Enter | No fault in the frames | 'End the plan?' without its name (CR2-103) |
| `N60` | Numbered choices like the other line dialogues | Every point with its meaning | The recommended point is marked | Short and readable | No fault in the frames | The mark '←' is not explained, Enter not named (CR2-137) |
| `U005` | Same frame as a running plan | Outcome, end and reason are missing, though served (CR2-009) | 'tokens so far' for a plan that is over (CR2-009) | The key c does nothing and says nothing (CR2-009) | No fault in the frames | 'ended' does not say how (CR2-009) |
| `U006` | Print and screen differ in words and split (CR2-057, CR2-118) | No hold, no count of tasks not measured (CR2-007, CR2-057) | Same tree as --print | Nothing says how to stop (CR2-357) | The link is torn at 80 (CR2-298) | Following or finished cannot be told (CR2-357) |
| `U029` | Two selection bars (CR2-114) | The pause under way is not shown (CR2-108) | 'running' for a pausing plan; the mock says both (CR2-108) | Start stands first, as it should | No fault in the frames | Start beside 'running' puzzles (CR2-108) |
| `U032` | Green tick, result in one line | Does not say which plan the new value started (CR2-359) | Name and value are right | One command, one line | Nothing wrong in the frames | Clear |
| `U033` | Refusal in the common shape | The archive check is not reached: the mock has no route | The refusal says truthfully that no route matched | It sends to details that the client does not show (CR2-272) | The route is torn at 80 columns (CR2-298) | `a code this client does not know` names no code (CR2-272) |
| `U039` | No tick (CR2-359) | Does not say what was accepted | Right for accept, but sent without a consent (CR2-005) | Short; the person was not told what follows (CR2-005) | Nothing wrong in the frames | 'goes on' is also what abort prints (see CR2-006) |
| `U040` | Two selection bars (CR2-114) | What is overdue and since when is missing (CR2-007) | 'running · waits for held' for an overdue wait (CR2-007) | The two acts for the wait stand first | At 80 the head scrolls away as '2 more above' | 'Check again now': what is checked is not said (CR2-007) |
| `U041` | Two selection bars (CR2-114) | 'no progress for twenty minutes' is served and not shown (CR2-007) | Reads as running (CR2-007) | Retry stands first; its object is unknown (CR2-007) | At 80 the head scrolls away as '1 more above' | Three holds stand behind one 'Retry now' (CR2-007) |
| `D065` | Same frame as the plan view | The skipped phases and the reason are named in one line | Figures agree | The small plan fits and opens at its step | Columns shift at 80 (CR2-044) | 'lane choice' is explained by its line |
| `D066` | Same path fault as S21 (CR2-110) | Failed tool, refusal, model change and off track are all in the list | 'failed · 4 KB' stands at the call that failed | Aligned and readable | The warning sign has no colour (CR2-358) | 'execute.envelope' in the path (CR2-110) |
| `D067` | Same path fault as S21 (CR2-110) | Failed tool, refusal, model change and off track are all in the list | 'repeating (5 of 5): shown' agrees with its entry | Aligned and readable | The warning sign has no colour (CR2-358) | 'execute.envelope' in the path (CR2-110) |
| `D068` | Same columns as the running activity; the path is shorter (CR2-110) | Head, entries and the end with its attempt | 'done 4 min', '25 k tokens', 'closed the task' agree | Short and readable | Nothing wrong in the frames | 'link  submits TASK-001' is terse but clear |
| `D069` | The warning stands below here and above in the view, as 16-plan-view.adoc:119 says; no colour (CR2-358) | Same entries as the view | Head and entries agree | Nothing says how to stop (CR2-357) | No fault in the frames | Following or finished cannot be told (CR2-357) |
| `D070` | The path is the bare id of the plan (CR2-110) | 'No changes captured yet' says it; what to do next is not said | Right for the state | A message is selected and 'Enter open' offered (CR2-352) | No fault in the frames | The sentence is plain |
| `D071` | The path is the bare id of the plan (CR2-110) | 'no longer in the repository' says it; what to do next is not said | Right for the state | A message is selected and 'Enter open' offered (CR2-352) | No fault in the frames | The sentence is plain |
| `D072` | Same frame as a running plan | Outcome, end, reason and the report key are missing (CR2-009) | 'tokens so far' for a plan that is over (CR2-009) | The selection stands on the first phase, not where it ended | No fault in the frames | 'ended' does not say how (CR2-009) |
| `D073` | Two selection bars (CR2-114) | The sentence that it has ended is missing (CR2-109) | Pause, End and settings for a plan that is over (CR2-109) | The first act cannot work (CR2-109) | No fault in the frames | 'ended' above 'Pause…' (CR2-109) |
| `D097` | Two selection bars (CR2-114) | Why the chat is not possible stands beside it, in English in German (CR2-118) | 'paused · waits for integrity hold', but no act of that hold (CR2-007) | Start stands first | No fault in the frames | 'waits for integrity hold · Relay metrics' (CR2-007) |
| `D098` | Tick without colour (CR2-359) | Does not say that the pause was withdrawn (CR2-359) | Right for the act | One line | Nothing wrong in the frames | 'started' for a plan that never stopped |
| `D099` | Same dialogue in both languages; `End the plan?` ends in `cancelled` (CR2-119) | No consequence before the consent, nothing on the open pull request #214 (CR2-103); no line that the epic was told, 19-actions.adoc:96 | The result `cancelled and archived` is right | Reason, one question, one result: short, and y ends it | No fault in the frames | `End the plan?` does not name the plan (CR2-103) |
| `D100` | No success mark, other verbs have one (CR2-359) | The question at the limit is still not reached: the plan starts at 2 of 3 | 2 of 3 agrees with the state | One command, one line | No fault in the frames | Clear which plan started and how many run |
| `D101` | Every other end asks a reason and a consent (CR2-017) | The choice for the running plans, the reason and the consent are missing (CR2-017) | The epic is ended without an answer of the person (CR2-017) | One command ends an epic for good (CR2-017) | The process ended before the first key | What became of its plans is not said (CR2-017) |
| `D102` | Same shape as the common files | Does not say that what runs goes on (CR2-359) | Right for the act | One command, one line | Nothing wrong in the frames | 'Automatic for relay-hardening: off', German 'off' too (CR2-118) |
| `D103` | No tick, same line as accept (CR2-359, CR2-006) | The end of the plan is not told (CR2-006) | 'goes on' after an abort (CR2-006) | Sent without a consent (CR2-005) | Nothing wrong in the frames | Says the opposite of the act (CR2-006) |
| `D104` | Two selection bars; 'staged' stays English in German (CR2-114, CR2-118) | The overlap with relay-auth-v2 is served and not shown (CR2-007) | 'staged' in the head, 'waiting' in the tree (CR2-007) | Retry stands first; what is retried is unknown (CR2-007) | No fault in the frames | Why the plan waits must be guessed (CR2-007) |
| `D143` | The line stands below the plan's line, as designed | Revision, when it applies and the key of the chat | Same head as S20 (CR2-007) | The key to the chat is in the line itself | Columns shift at 80 (CR2-044) | Same head wording as S20 (CR2-007) |

### Decisions and chat

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-answer` | Direct answers are confirmed, own words and wrong numbers alike | Trade-offs of the options are missing | `answered: 9.` is confirmed for a question with three options | --no-input prints the whole question and then three equal lines | `others pu\|lled` torn at 80 | `answered: rebase.` does not say how the words were understood |
| `S28` | Head, options and prompt follow the transcript | Trade-offs of the options are missing | Votes, recommendation and dissent fit together | Enter takes the recommendation, other ways are named | `others pu\|lled` torn at 80 | The bare arrow is not explained |
| `S29` | Parts are headed as in the transcript | Trade-offs of the options are missing | Part count and recommendation are right | One part at a time with Enter for the recommended one | German head torn at 80 | Dependency on part 1 is said only at part 2, as drawn |
| `S30` | No preselection and the warning mark as decided | `Breaking change for existing v1 consumers` is carried but not shown | Votes and split are right | Recommendation one step away with its key named | `cannot be\| undone` and `optio\|ns` torn at 80 | What each option breaks is not said |
| `S31` | Head and prompt as in the transcript | Gate, reason and evidence are there | Matches the waiver request | Two acts and later, each named | At 60 `integ\|ration-tests` and `CI run #4\|12` are torn | Evidence is named but not where to read it |
| `S32` | Chat opens below the decision with its own prompt | What the role knows, both sides of the talk and the proposed change are there | The head says an empty line leaves, but at `Accept? [Enter]` it accepts | Reads as a conversation, and the German key t opens it | `versio\|n 1` torn at 80, in German `verlässt i\|hn` | Speakers are clear; German has `Aufgaben` and `Task` in one chat |
| `S41` | chat in the drawing of the design | what the role knows, turns, proposal, when it applies | old and new lines right | proposal easy to compare | nothing broken | "an empty line leaves it" above an Enter that accepts |
| `N47` | Prompt returns after the evidence | Neither version of the method is shown | The place named is right | ? brings nothing new | `others pu\|lled` torn at 80 | `Evidence details` promises more than follows |
| `N48` | Recommendation comes only when asked, as decided | Trade-offs of the options are missing | Recommendation and dissent are named with their roles | One key, then the prompt again | `cannot be\| undone` torn at 80 | `?r` is named twice, clear |
| `N49` | Part heading as drawn, no blank line before part 2 | Trade-offs of the options are missing | The answer of part 1 is carried on | Back is offered from part 2 | `Automated trans\|ition` torn at 80 | `depends on part 1: A file per plan` is clear |
| `N50` | Read-back as in the transcript | Understood option and own words are both shown | Rebase for `keep both and rename` is mock content | Edit or choose instead are one key away | `others pu\|lled` torn at 80 | The marks below the words show what it rests on |
| `N51` | Not-offered line as designed | All keys are listed | Nothing is sent | The prompt returns at once | `others pu\|lled` torn at 80 | q appears here for the first time |
| `N52` | Closing line as in the transcript | Answer and effect are named | The recommended option is recorded | One Enter | `others pu\|lled` torn at 80 | `The plan goes on.` is clear |
| `N53` | The reason is asked on one line as drawn | Reason, back and leave are there in both languages | It says that the reason is required | One line, no form; w works in German | Nothing broken at any width shown | The line does not repeat that the gate is being waived |
| `N54` | Closing line as designed in both languages | Says what waits and where to find it | Nothing is recorded | One key, s in German | `others pu\|lled` and `rückgän\|gig` torn at 80 | `questions lists it.` names the way back |
| `N55` | questions prints settings, the head prints unknown | `A finished plan rings` is carried but not shown | `unknown` stands for a step that is known | Short and quick to answer | Head torn in German at 80 | `unbekannt` reads as an unknown machine |
| `N56` | Same form as a plan decision | Trade-offs of the options are missing | Blocks the epic and costly to undo are right | Note and recommendation offered | `costly to un\|do` torn at 80 | The evidence is only the id of the epic |
| `N57` | Head names the setup of the project | Trade-offs missing; no reason for the recommendation, the decision carries none | Recommendation and prompt agree | Enter takes it | `the project's s\|etup` torn at 80 | `no, with pm-api?` is hard to read as a question |
| `N58` | reply, steps and proposal in the usual chat form | what the role knows, its steps, the reply and the new proposal are there | version, task count and time shown | after r no line; a second bare > line, and nothing says an empty line sends | only the time of the knows line is torn at 80 | head says an empty line leaves, at Accept? it accepts |
| `U007` | Confirmation as designed | Effect is said, back is offered | Nothing sent yet | One Enter | `others pu\|lled` torn at 80 | `the plan thinks again and asks anew` is clear |
| `U008` | `✎ note` and `(with your note)` as designed, in both languages | The note is kept and named | The answer carries the note | The question is printed a second time and fills 24 rows | `others pu\|lled` torn twice at 80 | Clear that the note went along |
| `U009` | Closing line as in the transcript, in both languages | The effect on gate and plan is said | The decline is recorded with its reason | Two short steps | `a comme\|nt` torn at 80, `abgelehn\|te` in German at 120 | Clear what stays failed |
| `U030` | head and transcript as designed | cause, read-only note, what is known | true | short | head broken inside a word at 80 de | wire word "cancelled", two nouns for the archive |
| `U031` | as N58 | as N58; whether the asked pause happens is not said, the mock answers with a proposal | as N58 | as N58 | only the time of the knows line is torn at 80 | as N58 |
| `D055` | Votes as designed | Votes with role, model and reason, but no trade-off of the option | Two votes match `2 of 3` | The prompt returns | `meist\| zu hoch ein` torn in German at 80 | The sentence on own estimates is said twice |
| `D056` | The transcript restates the choice, the screen does not | Option and what follows are missing | The heading stands without its content | One Enter deletes for good | `cannot be\| undone` torn at 80 | `Decide?` does not say what |
| `D058` | Colourless mark among green ones | Confirmation and result are there | A reason is not taken here, as designed | The person may think a reason can be typed | `neit\|her` torn at 80 | Clear what was sent |
| `D059` | Closing line as in the transcript, in both languages | Gate and plan are named | Recorded with its reason | Two short steps, w in German | Nothing broken | Does not say that the plan goes on |
| `D108` | as S41, German now with its own key l | reject leaves no line, in both languages | true | one key rejects | nothing torn, but the rejection is swallowed silently | head and Enter contradict; dropped or not is not said |
| `D109` | ordinary prompt while a reply is being written | half a sentence without a mark, in both languages | the reply is still being written in the scenario | the reply cannot be stopped from here | s lands in a message | finished or not must be guessed |
| `D110` | reply, steps and proposal as N58 | the follow-up and the entry it opened are named | true | words typed at the proposal are refused without saying why; a second bare > line, and nothing says an empty line sends | entry id and German head torn at 80, Quellen at 120 | only the listed keys hint at what is expected |
| `D128` | as designed, starters numbered | knows line, starters | true | a number starts a chat | starters broken inside words at 80 | clear |
| `D129` | as designed | starter put into the line, not sent | true | can be changed before sending | starters broken at 80 | clear |
| `D130` | as S41, German now with its own words | says where the chat begins | true | older works by one word | nothing torn | rejected without a line |
| `D131` | question with a safe default, both languages | the new chat opens with its starters | true | Enter keeps the chat | the line about the earlier chat stands twice; a starter torn at 80 and at 120 de | what becomes of the old chat is said only after y |
| `D132` | as N58 | reply and proposal are there | true | o is refused at the proposal without saying why; a second bare > line, and nothing says an empty line sends | time of the knows line torn at 80 | head says an empty line leaves, at Accept? it accepts |
| `D133` | accepted stands without the check mark the design gives it | queued revision with its way in, outside text marked untrusted | true | the second message is refused at the proposal without saying why | the mark untrusted is torn at 80 | an empty line sends, accepts or leaves by place |
| `D134` | notice lines with time as designed | phase, task, merge | in time order | read in one glance | knows line broken at 80 de | clear |
| `D135` | as D134, German now with its own word | the command answers with nothing in both languages | the three lines stand above | the person repeats the command | silent return; time torn at 80 de | nothing new or not understood must be guessed |
| `D136` | notice on the prompt line, not above it | version, cause, time | true | Accept is still offered | prompt line spoilt, no fresh prompt | looks like typed text |

### Epic, decomposition, reviews

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-epic` | Status words and Findings/Befunde differ from the full screen | Needs are counted but not named in one state; phases and ages missing | 'epic' says none runs while one does | 40 lines at 80x24, the head scrolls off | Texts and a German command cut at 80; --json is one valid line | Needs name the command just typed |
| `V-epic-add` | Same steps as plan add | Adoption offered with both ledger epics | Refusal for an unenrolled project is right | Leave key not named; adopt prompt is only '?' | Prompt '?' printed twice, line torn at 80 | n and the numbers are clear, the bare '?' is not |
| `V-epic-next` | Success line lacks the mark of its siblings | Names the plan and 2 of 3 at once; the three options are now explained | Counts agree with the epic view | One command, one line | Help words torn at 60 columns | Help still speaks of advancing a workstream |
| `V-epic-auto` | Not the decided sentences of the switch | Without a value neither state nor values are told | 'maybe' is confirmed with a green mark | A typing error passes as success | Empty value printed after the colon | On or off cannot be told |
| `V-epic-decompose` | No dialogue as decided for a cut | No act on plans, no agree, no next command | Cut and dependencies match the scenario | Reading only; the way on is not named | Words torn at 80 | Numbers repeat; check names one of two plans |
| `V-epic-review` | Prints the same as decompose | No act on plans, no agree, no next command | Cut and dependencies match the scenario | A review in which nothing can be reviewed | Words torn at 80 | Numbers repeat; check names one of two plans |
| `V-epic-instruct` | Missing option refused without mark, no result mark | Old against new shown, but no result and no next step | Old and new objective are the scenario's | No accept, instruct again or discard as the design has them | Clean at 80, help torn only at 60 | Not said whether the change is stored or only proposed |
| `V-epic-archive` | Refusal in the common three lines | No check and no question seen | Route still missing in the mock, not judged | Advice to update the client leads nowhere | Route and help words torn at the edge | 'the details' do not exist anywhere |
| `V-epic-findings` | Befunde in title, Finding in the keep answer | Statement, rules, origin, proposal, all acts | 2 of 3 decided agrees with the scenario | Every act and the leave key named | Values not in a column, words torn even at 120 | Acts are clear |
| `V-epic-watches` | Not built like the findings review | No watch, no count, no title | Help promises a display of the watches | Nothing to read before yes or no | Prompt mark twice | What is finished is not said |
| `V-epic-chat` | Same head and prompt as the other chats | Says what the role knows and gives questions | Opens for the unknown epic nope | Questions to pick from help the start | Long questions torn at 80 | Scope is in the head |
| `V-epic-cancel` | plan cancel asks, epic cancel does not | No reason, no word on the plans | Reports the end that was ordered | Irreversible act without a question | No layout fault | What became of running plans is open |
| `V-recipe` | Colour on option words | Lists its one verb | Usage is right | Short | Clean at all sizes | 'of the project' does not say what a recipe is |
| `V-recipe-run` | Refusal without mark, other wording | List with descriptions is there | 'domain domain' tells nothing | Go on is printed twice, Enter dropped from the prompt | Columns not aligned | 'choose:nope' is an internal name |
| `V-lesson` | Colour on option words | Both verbs listed | Usage is right | Short and clear | Clean at all sizes | Descriptions say what each does |
| `V-lesson-check` | Result without mark, missing id refused without mark | Says the premise holds and what was checked | Result fits the scenario's lesson | One command, one sentence | A lone full stop on its own line at 80 in German | The result is plain |
| `V-lesson-release` | Missing option stays English in German, no mark | Text is whole, the tracker's address is missing | Says rightly that nothing was sent | Copy by hand without an address or a next command | 'l\|esson' torn at 80 | 'waits for its release' after the release command |
| `S24` | Two words per status on one screen in German | Workstreams, plans, reasons for waiting, sections | Counts agree with the rows | Reasons beside staged plans help at once | Names ragged at 80, fine at 120 | '! 3' unexplained at 80 |
| `S34` | Title and acts match the watches wording | Statement, rules, origin, proposal | 2 of 3 agrees with the scenario | All acts and leave named, prompt wraps between keys | Values not aligned, word torn at 80 and 120 | Clear |
| `N21` | Groups as in the other overlays | All keys with their acts and the row in full | Keys match the footer | Quick to read | Wrapped line hangs wrongly at 80 | Clear |
| `N22` | Befunde here, Findings below | All acts with their present values | Next plan named is the one that can start | Values in the menu save a look | Two reversed rows under each other | Cancel… can be read as closing the menu |
| `U010` | Landing worded as elsewhere | Pull request, sections and event there; no since or age | Counts agree | Short enough for one screen | WS-1 has no summary, else clean | 'handed back' is explained by the event |
| `U024` | No dialogue as decided | Plan cannot be opened or edited | Cut matches the scenario | Keys of the task go nowhere | Words torn at 80 | Numbers repeat; check names one plan |
| `U025` | No dialogue as decided | No way to add a plan | Cut matches the scenario | Keys of the task go nowhere | Words torn at 80 | Numbers repeat; check names one plan |
| `U034` | Drop ends the review, promote and edit do not; 'verwirf' beside 'fallen lassen' | Reason is asked | Refusal is the mock's missing route | Typed reason is lost | Route and words torn | Advice names details that do not exist |
| `U035` | Refusal without mark; planning role named otherwise than in U036 | Drafted plan not seen | Refusal is the mock's missing route | Item is asked again, nothing lost | Words torn at 80 and 120 | Says that the act did not go through |
| `U036` | Refusal without mark; planning role named otherwise than in U035 | Read-back not seen | Refusal is the mock's missing route | Item is asked again | Words torn at 80 and 120 | 'What should change?' is clear |
| `U037` | Question as in the review | Proposal missing beside the item | Item is the open one | One key and one answer | Prompt mark twice, words torn | With several items unclear what is taken |
| `U038` | Not built like the findings review | No watch, no count, no title | Help promises the watches | Nothing to read before yes or no | Prompt mark twice | What is finished is not said |
| `D093` | No dialogue as decided | Agreeing cannot be tried or is refused | Cut matches the scenario | Enter goes nowhere | Words torn at 80 | 1 check fails, but what follows is not said |
| `D094` | As the plan's first step | No way out and no default named; the cut itself not seen | Three kinds of source, as for an epic | One key per source | Clean at 80, head torn only at 60 | Clear what is asked |
| `D105` | 'als Finding' under 'Prüfung der Befunde' in German | Item stands above, not repeated | Both registers offered | No default, no way back | Prompt mark twice, words torn | Question is missing |
| `D106` | As the watches review | Open item not mentioned | State is right | Consequence is not told | Prompt mark twice, words torn | Yes with an open item is unclear |
| `D107` | Same chat as others, scope question missing | What decompose knows is shown | Opens on the whole epic, as its head says | Chat is one key away | Words torn at 80 in both languages | This finding or the epic? |

### Projects and starting work

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-projects` | state and needs stand in another order than in --list; German help is English | header counts, setup open and next step on no match are missing | plan-marshall "ready" with an open setup; "by name" is not by name | names and facts run together at 80; 120 has a column | no torn rows; empty filter answer is plain | "? more" and "? help" for one key |
| `V-project` | a view the design does not have | does not say that 2 things wait | "0 plans · 0 epics" for a project with 3 and 1; `nope` is "ready" | five plain lines, easy to read | id and name printed twice "pm-mcp-clients (pm-mcp-clients)" | clear words, wrong values |
| `V-project-add` | step line as in the machine setup; refusal without ✗ | no edit key, no pilot choice, checkout step not seen | --pilot given and "no" shown | Enter fixes an id for good without a way to change it | done line printed behind the prompt and torn | "no" stands alone on its own line |
| `V-project-setup` | same step form as project add | the step names are not listed in the help | `nope` opens an identity step | no way to change a value is named | nothing torn | the values read as facts, not as a proposal |
| `V-project-favourite` | German says eingetragen where the list says registriert | on, off and refusal all answer | state words match the act | one line, done | clean at both sizes | "name or path" although an id is asked |
| `V-project-release` | same frame as unenrol; --force is not designed | What ends and Afterwards missing before the reason | accepts `nope`; hides 3 ending plans | Reason prompt names no key to leave | nothing torn | the person cannot tell that plans end |
| `V-project-unenrol` | German mixes austragen and Registrierung | the running work is not listed | offers what the design refuses | what stays and afterwards are well told | clean | What ends also lists what stays |
| `V-accept-edit` | German page mixes both languages | the verb entry is missing | the five verbs exist | short and readable | refusal torn at "-/-help" | clear |
| `V-accept-edit-plan` | [y/N] prompt used nowhere else; German help is English | path, size and SHA-256 are there, the consequence is not | German "1,248 Bytes" reads as one byte; the unknown name got an answer from the mock | recorded and current cannot be compared at a glance | table breaks at 80 and at 120 | says the difference twice, not what accepting does |
| `V-accept-edit-epic` | [y/N] prompt used nowhere else; German help is English | path, size and SHA-256 are there, the consequence is not | German "1,248 Bytes" reads as one byte; the unknown name got an answer from the mock | recorded and current cannot be compared at a glance | table breaks at 80 and at 120 | says the difference twice, not what accepting does |
| `V-accept-edit-workspace` | [y/N] prompt used nowhere else; German help is English | path, size and SHA-256 are there, the consequence is not | German "1,248 Bytes" reads as one byte; the unknown name got an answer from the mock | recorded and current cannot be compared at a glance | table breaks at 80 and at 120 | says the difference twice, not what accepting does |
| `V-accept-edit-lesson` | [y/N] prompt used nowhere else; German help is English | path, size and SHA-256 are there, the consequence is not | German "1,248 Bytes" reads as one byte; the unknown name got an answer from the mock | recorded and current cannot be compared at a glance | table breaks at 80 and at 120 | says the difference twice, not what accepting does |
| `V-accept-edit-enrolment` | [y/N] prompt used nowhere else; German help is English | path, size and SHA-256 are there, the consequence is not | unknown project answered as "Store not found" | recorded and current cannot be compared at a glance | table breaks at 80 and at 120 | says the difference twice, not what accepting does |
| `S25` | header without counts, footer words change with the width | setup open is missing | plan-marshall called ready with an open setup | 80 columns has no column for the facts | nothing torn | "needs you: 1" beside "ready" |
| `S26` | same frame as the full list | text names + add, which the footer also offers | right for an empty list | the one act is named | clean | footer offers favourite, sort and actions on nothing |
| `S35` | Same step line as the epic | Counts of lessons and files missing | Kinds offered match the scenario | Keys clear, leave key hidden | Clean | Bare '?' at the end is learnable |
| `N23` | groups as in the other overlays | every key has a word | keys match the design | readable at both sizes | key r and its label part at the line end | acts for released projects listed for every project |
| `N24` | menu opens under its row as in N25 | header counts missing | acts fit the project; its row still says ready | keys and acts are easy to read, names and facts run together at 80 | nothing torn at 80, 120 or 200 | project row and first act are both reversed |
| `N25` | menu in place as designed | Continue the setup is missing for an open setup | offers adding work to a project whose setup is open | keys and words side by side | clean | clear |
| `N26` | frame as in the list | no key that ends the filter | one match, right | typing filters at once | clean | footer offers letters that are typed into the filter |
| `N61` | Same as the plan's other sources, German too | Source, state and next keys shown | Description stored as typed | Two inputs suffice | Clean in both languages | Leave key hidden |
| `N62` | Two prompts for one question | Description, title, id with their origin | Title and id derived rightly | Enter starts at once | Question printed twice | Origins make the fields clear |
| `U014` | groups and stars as designed | header counts missing | K moves the favourite up; rows show the technical setup key | names and facts run together, age cut at 80 | a reversed cell stays at the right edge of the first row | "2…" at the end of a row cannot be read |
| `U015` | step form as S40 | value of each field shown, no hint how to change it | the plus starts the add of the working directory | no way to change a value is named | clean; "no" alone on its line at every width in English | "Record this choice?" does not say that a value can be changed |
| `U016` | frame as designed | no dialogue for enrolling again | a check mark for a step that did not run | the key seems to do nothing | the answer is covered at once by the redrawn explorer | still "released", no word |
| `U017` | Same chat as others | What refine knows, question, proposal | Proposal agrees with the talk | Accept with Enter is fast | Lines torn at 80 in both languages | Empty line leaves in the head, accepts in the prompt |
| `U018` | As the other source questions | No way back named | Source shown is the one stored | Rows without the numbers asked for | Clean | '1-1' for one source |
| `U019` | German leave key q instead of v | Result and next step | Adopted epic named | Enter follows | Clean | Clear |
| `U020` | No step line as in other prompts | Document not named | Copy preselected as decided | Three clear answers | German line torn at 80 | Which document is not said |
| `U021` | As the other sources | No confirmation of the path | Path taken as typed | Not said that Enter goes on | Clean in both languages | 'o) written by others' asks nothing |
| `U022` | Row differs from the decided issue row | No number, address or state; no grant question seen | No second issue or lesson offered | Reasons before the keys distract | Reason lines torn at 80 | Reasons speak of other plans |
| `U023` | Two prompts, only one with Enter | Parameter, proposal and options | Matches the scenario | How to change is not said beyond a number | Clean | 'change: 1-1' |
| `U026` | As the issue row | No number or address | Reason given is about local changes | Two inputs suffice | 'untrusted' torn in German | Why i and l are gone is not said |
| `U027` | Numbered list as elsewhere | Title and age of each lesson | List matches the scenario, newest first | Choosing by number is quick | Reason lines torn at 80 | Reasons speak of other plans |
| `U028` | '2 files changed' stays English beside '2 geänderte Dateien' | Preview with lines, later row without | Own changes marked untrusted | Preview before adding is good | '-0' at the edge, lines torn at 80 | Reasons do not name their keys |
| `D074` | groups as designed, menu under its row | both setups with their step, two acts | technical setup key on the rows | facts run together at 80; acts are easy to read | nothing torn at any width | selected row and first act are both reversed |
| `D075` | frame and menu as in the list | acts that cannot run give their reason; counts missing | same project twice | reason of p is cut at 80 in German | nothing torn, clean at 200 | "credential sonar" is a key; two reversed rows |
| `D079` | step form as the others | the choice of what to change is missing | opens the identity of an enrolled project | release and the other steps are not reachable | clean | looks like a new setup |
| `D080` | same frame as unenrol | What ends is missing, Afterwards comes late | hides three plans and an epic | the reason is asked before the facts | clean at all widths | the result does not say what ended |
| `D081` | German mixes austragen and Registrierung | ends, stays and afterwards are told | fits a released project | short and complete | clean | What ends also lists what stays |
| `D082` | Common three lines | Missing need and setup command absent | Does not state the real reason | No way on; there is no view to reload | Clean | 'act' and 'state' mean nothing here |
| `D083` | Brackets full in one line, empty in the next | Origin of title and id shown | Empty title contradicts 'fix' | Enter on the title is a risk | Question printed twice | Keep or clear cannot be told |
| `D084` | Row differs from the decided rows | Cause and reason given, address missing | Reason sentence is about local changes | Refused key lists q, which the key line lacks, and omits Enter | Reasons torn at 80 and 120 | Many texts in one row |
| `D085` | Remove is r here, x in the source list | Flag, quoted instruction and both ways out shown; address missing | The flagged state is the scenario's | Reason is announced before the choice | Words torn at 80 | The quote makes the flag plain |
| `D086` | As the other sources | No number or address, no way out at the second prompt | 2 files as in the state; reason is about local changes | Two inputs suffice | Words torn at 80 in German | Reason speaks of a plan this is not |
| `D087` | Remove is r here, x in the source list | Address, cause and two ways on; no way out or help | Failure and cause are the scenario's | Try again and remove stand at once | 'f\|ailed' torn at 80 in both languages | 'not open' leaves open whether merged or closed |
| `D088` | '2 files changed' stays English in German; start without mark | Title missing, capture not mentioned | Id 'from the title' without a title | Enter three times to the start | Question twice, lines torn at 80 | Id started-work says nothing |
| `D089` | Same chat as others | Proposal, result and way on | Description stored as agreed | Enter accepts, chat goes on | Lines torn at 80 in both languages | Empty line has two meanings |
| `D090` | Steps as in the dialogue | Sources, title, id, result | fix started as shown | One command | Unanswered question left in the print | Clear |
| `D091` | As a plan's start | Title, id and how its plans start | Values derived rightly | Switch for automatic is named | Question twice, word torn at 80 | Clear |
| `D092` | German leave key q instead of v | Success and next step shown; the failure still not seen | Not judged, the mock reports success | Enter follows | Clean | Clear |
| `D095` | Two prompts that differ | Cause is given | Go on offered though it cannot run | No way back or out named | Mark uncoloured, prompt '?' alone | 'change: 1-1' of nothing |
| `D096` | As a plan's start | Recipe, parameters and title missing | Id has recipe and time | Confirmed blind | Question twice, 'time' torn at 80 | 'starts from' nothing |
| `D147` | Steps as in the dialogue | No word on the form of the id | Shows id fix, starts Not_An_Id | Wrong id passes | Unanswered question left in the print | Two ids for one plan |
| `M-projects-and-start-running_work.active` | en and de say the same; one sentence instead of the agreed two lines | at 80 the second half with the way to the projects is missing | "6 enrolled projects" counts a released one | a cut sentence drawn as a selected row; Enter opens nothing | the sentence ends in "starts a plan;…" | "plan add --project <name>" is clear, the rest is cut |
| `M-projects-and-start-projects.explorer` | "Einrichtung braucht: decision"; names do not line up | groups, needs, counts and age are there | pm-mcp-clients is served ready and shown with a setup need | groups readable, clear column at 120 | age cut to "2…" and "vor …" at 80 | "credential sonar", "decision" are wire words |
| `M-projects-and-start-projects.ready` | columns are ragged against the design | the header has no counts | the menu fits the project being added | at 80 columns names and facts run together | the last activity is cut at 80 columns | the row and the menu entry are both reversed |
| `M-projects-and-start-projects.empty` | German names "+ add", the footer "+ füge hinzu" | says what is missing and names a key | no project is served | keys that have nothing to work on are offered | nothing cut | "+ add a project starts one" is hard to read |
| `M-projects-and-start-projects.attention` | "Einrichtung braucht: decision"; names do not line up | groups, needs, counts and age are there | pm-mcp-clients is served ready and shown with a setup need | groups readable, clear column at 120 | age cut to "2…" and "vor …" at 80 | "credential sonar", "decision" are wire words |
| `M-projects-and-start-projects.being-added` | "Einrichtung braucht: decision"; names do not line up | groups, needs, counts and age are there | pm-mcp-clients is served ready and shown with a setup need | groups readable, clear column at 120 | age cut to "2…" and "vor …" at 80 | "credential sonar", "decision" are wire words |
| `M-projects-and-start-projects.unenrolled` | "Einrichtung braucht: decision"; names do not line up | groups, needs, counts and age are there | pm-mcp-clients is served ready and shown with a setup need | groups readable, clear column at 120 | age cut to "2…" and "vor …" at 80 | "credential sonar", "decision" are wire words |
| `M-projects-and-start-enrol.scan` | the prompt mixes Enter in brackets with q) as elsewhere | no fact of a scan or a mismatch is shown; the mock state serves none | what is recorded is what was shown | the question for running plans is long and its answer stands alone on a line | drawn whole in every mode | step 2 of 10 is followed at once by step 10 of 10 |
| `M-projects-and-start-enrol.digest-mismatch` | the prompt mixes Enter in brackets with q) as elsewhere | no fact of a scan or a mismatch is shown; the mock state serves none | what is recorded is what was shown | the question for running plans is long and its answer stands alone on a line | drawn whole in every mode | step 2 of 10 is followed at once by step 10 of 10 |
| `M-projects-and-start-enrol.enrolment-tampered` | the table does not follow the columns of the other lists | it does not say what accepting does | the edit shown is the one the mock serves | the broken table cannot be compared line by line | the table breaks at 80 and at 120 columns, whole only at 200 | "Confirm edit acceptance?" does not say what is confirmed |
| `M-projects-and-start-sources.git` | a bare prompt, other steps name their keys | no help, no way out, no default | the prompt is the right one for the step | the person must know what to type | drawn whole in every mode seen | "Documents" does not say path, address or name |
| `M-projects-and-start-sources.lessons` | a bare prompt, other steps name their keys | the lessons and their order are there; the keys are not | lessons match the mock | nothing says how to take or leave a lesson | drawn whole in every mode seen | two numbered lessons are clear, the prompt is not |
| `M-projects-and-start-start.sources` | same frame in both languages | step, project and all kinds; no counts | the kinds offered are the served ones | keys in one or two lines | nothing torn | source kinds are plain words |
| `M-projects-and-start-start.chat` | the chat ends differently from the other steps | the proposal and its sources are shown | the head says an empty line leaves, at the proposal it accepts | nothing says that an empty line sends the message | long lines tear at 80 columns | Enter leaves by the head and accepts by the prompt |
| `M-projects-and-start-start.documents` | no step line, no ?, unlike the other source screens | only the first failed source; the others are not mentioned | cause as served | a decision without knowing the rest; no key to leave | fits at 80 | short cause, clear acts |
| `M-projects-and-start-start.entry-continue` | the prompt leaves out its default | no word that an open start exists; the mock reply does not carry one | the step shown is right for a new start | an empty sources step gives little to go on | one line tears at 80 columns | continue or begin new cannot be told |
| `M-projects-and-start-start.epic` | frame of `plan add` | the kinds of source an epic takes | as served | one line of keys | nothing torn | plain words |
| `M-projects-and-start-start.epic-adopt` | head without "Sources" and project | served failure of storage-migration missing | both epics as served | the choice is readable, the prompt is not | "this ma\|chine" torn; "?" stands twice | "?  ›" does not say that a number is expected |
| `M-projects-and-start-start.follow-up` | same frame as the other source screens | does not say that it follows the cancelled codeberg-issues | source as served | the acts are offered below the source | "gespei\|chert" torn at 80 | keys carry plain words |
| `M-projects-and-start-start.issue-failed` | no step line, no ?, unlike the other source screens | only the first failed source; the others are not mentioned | cause as served | a decision without knowing the rest; no key to leave | "fehlge\|schlagen" torn at 80 | short cause, clear acts |
| `M-projects-and-start-start.lesson` | no step line, no ?, unlike the other source screens | only the first failed source; the others are not mentioned | cause as served | a decision without knowing the rest; no key to leave | fits at 80 | "claimed by another plan" without its name |
| `M-projects-and-start-start.local-changes` | frame of the other source screens | reason given, no place to change the setting | landing as served | reason stands with the keys | "landing.f\|iles" torn at 80 | "landing.files" is a wire key |
| `M-projects-and-start-start.pull-request` | a pull request row lacks what an issue row has | number and address are missing | the reason speaks of local changes for a pull request | the way to remove a source asks for a number not shown | long lines tear at 80 columns | the reason for the missing keys speaks of another plan |
| `M-projects-and-start-start.pull-request-not-open` | the prompt leaves out help and default | says not open, not whether merged or closed | not open matches the mock | try again and remove are offered, but not another source | one line tears at 80 columns | "not open" leaves open what happened to it |
| `M-projects-and-start-start.pull-request-flagged` | the prompt leaves out its default | what was flagged is named, the number and address are not | the flag matches the mock | the acts stand beside the flagged source | long lines tear at 80 columns | source and remark are hard to tell apart |
| `M-projects-and-start-start.local-changes-captured` | own changes carry the mark of foreign text | the number of files is there, their names are not | own local changes are called untrusted | removing a source asks for a number not shown | long lines tear at 80 columns | two reasons stand together, one about a pull request |
| `M-projects-and-start-start.rate-limited` | "MESZ" in the English text; no step line | only the first failed source; the others are not mentioned | cause as served | a decision without knowing the rest; no key to leave | "untrust\|ed" torn at 80 | "(resets at 1792507200)" |
| `M-projects-and-start-start.recipe` | no question and no project in the head | does not say which recipe takes a request | recipes as served | numbers clear, prompt empty | "do\|main" torn | "domain domain" |
| `M-projects-and-start-start.refused` | shape of the designed refusal | no command for the way on | as served | says what is missing, not what to type | nothing torn | "credential sonar" is a wire word |
| `M-projects-and-start-start.unscreened` | causes not indented below their source | sources and causes are there | speaks of local changes where a pull request is present | what belongs to which source is hard to see | torn at 80 and at 120 ("h\|and") | source and cause cannot be told apart |

### Machine setup and settings

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-config` | Bold title and numbers as designed; help mixes english into german and draws option names yellow | 13 settings with their values, two tokens with expiry | Values agree with `config show` apart from wording | One number opens one setting; q leaves | At 60 columns `Ope\|nCode`, `avai\|lable`, `expire\|s in 9 days`; the title scrolls off | Rows 10-13 read as tokens; refusal says "lists them" |
| `V-config-show` | Raw keys here, labels in `config` | No line on how to change; `config show roles` gives a count only | `credentials.store os` against `macOS Keychain` | The person has to translate keys into settings | At 60 columns every row ends `machin\|e`, the list doubles and its title scrolls off | `Configuration key nope is not set.` for a key that does not exist |
| `V-config-check` | Two blanks between fields, no columns, no title; English in the German run | File and line of each finding, count per class, JSON form | Count agrees with the lines | No next step | At 60 columns `refus\|e_use` and `withou\|t one` | `refuse_use`, `degrade` are not explained |
| `V-config-set` | Check mark not coloured | The level is not named with --project | `✓ Config no.such.key set to 1` | One line, quick | An unknown key is reported as set | The same line for machine and project |
| `V-config-unset` | `Failed to unset` has no mark | No next step | The refusal comes from the runtime; exit 1 | The person has to guess which keys can be unset | Only the help is torn, at 60 columns | "This target does not exist": target is not explained |
| `V-config-language` | Result in raw keys, dialogue in labels | No numbers and no other language offered | `--interface xx` gives a check mark | Only the option changes the value | `Interface en` and `language.interface Deutsch` together | Two values with a check mark for one setting |
| `V-config-harnesses` | No before yes, no r) as in the consent design | Only the question; nothing on where it looks | `--default nope` is not refused | One key answers | Only the help is torn, at 60 columns | `--default claude` is not acknowledged |
| `V-config-models` | Same prompt as the other aspects | No model on the screen | `--allow nope` gives `✓ models run again` | Nothing can be chosen | Nothing torn | "Record this choice?" without a choice |
| `V-config-roles` | Same prompt as the other aspects | Only the speech role; no role, harness or model | `--set nope=1` gives `✓ roles run again` | Nothing can be adjusted | Nothing torn | `roles.assigned 31` does not say what changed |
| `V-config-credentials` | `Current: os` where `config` says macOS Keychain | No list of stores | `--store nope` is not refused | No way to say no | Nothing torn | Yes to a sentence on GitHub after asking for another store |
| `V-config-providers` | Same prompt as the other aspects | No provider in the dialogue, no check in the result | `--use nope` gives `✓ providers run again` | Nothing can be chosen | Nothing torn | `github (verified)` without what or when |
| `V-config-plan-defaults` | Raw keys and values in the result, labels in the dialogue | Values shown, alternatives not | `plan_defaults.posture nope` with a check mark | Only options change a value; the help lists their values | Raw `landing.pull-request` on the screen | Two values for one setting |
| `V-config-documents` | `b) zurück` here, `z) Zurück` elsewhere | Three modes, each explained | The mark stays on the old mode after --mode copy | Number, then one question | Raw key `onboard.settings.documents.nope`; torn words in German | Mark and question name different modes |
| `V-config-cleanup` | Title not bold, prompt bold | List complete without option, missing with one | The limit of 7 days is enforced | With --plans no way out is named | `deleted w\|ithout` at 80 columns | "Keep these durations?" without durations |
| `V-config-consents` | Four German words for withdraw | Consent, kind, date and place are there | "No consent is remembered." under two consents | The question comes before the list | Wrong order; torn words in German | Raw timestamps; consequence said three times |
| `V-credentials` | usage as every group verb | no entry, state or expiry although a need leads here | verbs are right | the person who came to renew a token is stuck | refusal torn at "-/-help" | set is described as replacing only |
| `V-credentials-status` | bare refusal without ✗ | only the name is printed | not wrong, but no status | a status verb without a status | clean | "entry  GitHub" says nothing about its state |
| `V-credentials-rotate` | plain title, own field layout | kind, expiry and store are told | matches the state | no key to leave at the token | words torn at 80 | clear what is replaced |
| `V-credentials-set` | prompt form of its own | no preselection, no leave, no ? | --kind nope is accepted | Enter answers nothing | words torn at 80 | says "another kind" for the same kind too |
| `V-credentials-remove` | failure without ✗ and → | no confirmation, no users of the entry | deletes at once; result not reachable in the mock | a slip removes a token | torn at 80 | help says retires, verb says remove |
| `V-credentials-verify` | not the consent form of the other steps | does not say what is called | says checking while it asks | a yes is asked without a question | clean at both sizes | "Current: os" and "ready yes" explain nothing |
| `V-credentials-migrate` | the move uses the screen of `credentials verify`, not one of its own | neither the target store nor what happens to the stored tokens is shown | asked to move to file, it says "Checking the providers that use github" (the state is the mock's) | the person has to answer yes without knowing to what | clean at all sizes; unknown option answered as a missing store | "y) Yes" stands without a question |
| `V-enrol-harness` | The mark of the refusal is not coloured | Valid harnesses are not listed | The refusal names the missing program | No next step for a program missing from the PATH | Only the help is torn, at 60 columns | Cause is clear in both refusals |
| `V-roles` | German text is English in part; yellow option names | Lists its three commands | Commands exist | Help is shown when no command is given | At 60 columns `effor\|t` and `v\|erification` | Commands are clear by name |
| `V-roles-list` | Refusal in full shape with mark | No role shown | Exit 1 as designed for a refusal | No useful next step | At 60 columns `/api/v1/role\|s` and `loo\|k` in the refusal | "Update the client" for a route that the mock lacks |
| `V-roles-show` | Refusal without mark, unlike roles list | No role shown | Says not found for a role that plan settings lists | No next step | Only the help is torn, at 60 columns | Blames the role, not the missing answer |
| `V-roles-qualify` | Refusal without mark, unlike roles list | No qualification shown | Says not found for a role that plan settings lists | No next step | Only the help is torn, at 60 columns | Blames the role, not the missing answer |
| `V-catalogue` | Members indented in German, not in English | Value, level and host-deciding as 01-commands.adoc:179 asks | `✓ domains java disabled` names what was done | The refusal lists no valid name | Nothing torn | Columns have no names |
| `S36` | Labels and bold title; hyphen where other lists use the middle dot | Every value with its origin and a command | Origins agree with `config roles --plan` | The commands can be copied | At 60 columns `from the p\|lan`, `from the p\|roject` in seven rows; the title scrolls off | Four equal lines "Change a value:" |
| `S38` | prompt form of the console | all seven steps are named | matches the state | good overview before the first step | six torn lines at 80 | w is the default, h is named |
| `S39` | step line bold only in part | no way to change is named | follows the served proposal | English screen records Deutsch on Enter | torn lines above at 80 | "same as above" is clear |
| `S40` | title bold as a whole, unlike the machine setup | no edit key, no pilot choice | matches the state | Enter fixes the id and runs no plans | clean at both sizes | "never changes" and no way to change it now |
| `S42` | Bold headings and numbers as designed | All 13 settings of the design | Expiry marked with a glyph and words | One number opens one setting | At 60 columns four values are torn (`Ope\|nCode`, `expire\|s in 9 days`); the title scrolls off | Rows 10-13 read as tokens |
| `S43` | Same prompt as the other aspects | No role, harness or model | 31 roles exist, one is shown | Nothing can be adjusted | Nothing torn | "Record this choice?" without a choice |
| `S56` | Raw key in the result | No checks, no last check, no expiry | SonarCloud, not available, is not mentioned | The person has to open `config` again | Nothing torn | `(verified)` without what or when |
| `S57` | Raw keys and raw values, unlike the design | All settings listed, some twice | The new value is there beside the old | The option is repeated behind the value | Raw `landing.pull-request` on the screen | Landing is pull-request and main at once |
| `N64` | Columns at 120 and 200, none at 80 | Needs, state, plans and epics of each project; five acts under it | `Add an epic` is offered for a project where it is refused | After Enter on an act the person is back in the list without an answer | The refusal is printed and covered at once by the redrawn view | Heading names the sort order; each act has its key |
| `U001` | Same line as every `config set` | Level is not named | Key and value repeated as typed | One line, quick | Nothing torn | Clear apart from the level |
| `U004` | Refusal in one line, not the title, cause and fix of other refusals | No choice of a device in a dialogue; the command only lists | `-i` is no option of the command; exit code of a usage error | The way on is the help, not the command that revokes | `th\|em` and in German `s\|ie` torn at 80 columns | "lists them": the sentence names one option, not what is listed |
| `U012` | step form as S40 | the proposed checkout is not shown, only the name | id from the working directory | no way to change the id or name | clean | the person is not told which directory |
| `U013` | same screen as S40 | same gaps as S40 | continues at the right step | no way to change a value | clean | same as S40 |
| `U042` | Whole prompt bold, hyphen for the middle dot, `Close` against `Schließe die Einstellungen` | Each role with harness, model and origin | Agrees with `plan settings fix-relay` | One number per role | Nothing torn | The plan is in the title and the origin in words |
| `D006` | As 02-levels.adoc:69 | All three projects with their state | Same projects as in the explorer | One number answers | Aligned, nothing torn | The question says what is chosen |
| `D007` | Wire words where other lists translate | Project, id and state as 02-levels.adoc:75-80 | Same plans as in the overview | One number answers | At 60 columns three states are torn: `execute r\|unning`, `execute p\|aused` | Each plan can be told apart by project and id |
| `D008` | Raw keys, title only `Configuration` | Origin is there, project and change command are not | Three of the four plan defaults that the change shows | The person has to know the keys | Aligned, nothing torn | Nothing says that this is the project |
| `D009` | Raw keys, title only `Configuration` | Origin is there, plan and change command are not | All three from the machine; `plan settings fix-relay` says project, machine, plan for the same values (may be mock data) | The person has to know the keys | Aligned, nothing torn | Nothing says that this is the plan |
| `D010` | One line and the same prompt, as designed for a wrong key | No explanation of the line | `?1` is designed and refused | The list stays in view | Nothing torn | The refusal names the keys but not `?` |
| `D011` | consent form as designed | all fields present | follows the design: Enter does not consent | says which keys to type | greeting torn at 80 | "set up up to step" |
| `D012` | consent form as designed | says that nothing was done | the step stays, as designed | asks the whole question again | greeting torn at 80 | "set up up to step" |
| `D013` | leave line as designed | step and way back are named | "pm-mcpd unknown running" | Enter continues at the step | torn lines at 80 | same hidden change key as S39 |
| `D014` | Raw step id where the design has the title | The missing option is named | The line on --add is not true for the step that follows | The option can be copied; exit 3 | Nothing torn | Reads as if --add did not exist |
| `D015` | refusal without ✗ and →; plain title | no leave key, no ?, no next step after the refusal | an empty entry is called a failure to read | the kind is chosen by number at once, the empty token is told | "mod/el", "Provi/der" and "errei/cht" torn at 80 | does not say that the old token stays |
| `D030` | step form as the others | no value of the team, only the name (mock) | step and project fit | nothing to decide on | clean | "Record this choice?" without a choice |
| `D040` | consent form as designed | what it does and never does is told | goes back to the mode as asked | long but readable | raw {estimate} in the text | the token line is not a sentence |
| `D041` | keys match the prompt | ? explains nothing | keys are right | the person learns nothing new | raw {estimate} in the text | title repeated as explanation |
| `D042` | the first screen says server, elsewhere it is the runtime | all seven steps with result and reason | "{estimate}" stands unfilled in the consent | 1 to 7 change exactly the step they name | the spinner frame stays above "Everything is decided." | results are clear; "the default" says little as a reason |
| `D043` | other form than the designed list | no toggle, no default key | facts are those served | the default cannot be seen or set | empty fields and an unlabelled yes | "the chosen ones" are not marked |
| `D044` | second prompt has a form of its own | models without their harness | all three marked chosen | 1 toggles nothing, opens another prompt | torn greeting at 80 | no key said for the second prompt |
| `D045` | other form than the designed groups | e) adjust roles is missing | offers to accept with an unfilled role | the person cannot assign the role | raw record {harness_id=…} on the screen | blanks where a model is missing |
| `D046` | Same frame as the other aspects; German prompt takes two lines at every width | No role is shown, only the speech role | `1` is not offered and still saves | Nothing says how to change a role | `e` is refused as not offered, `1` is taken in the same state | `roles.assigned 31` after `1` reads as if role 1 was set |
| `D047` | not the secret prompt of rotate | no word where the token is stored | asks to store a token nobody typed | the person pastes the token at the wrong prompt | the secret is echoed twice | "2) Continue" does not say without a token |
| `D048` | Same frame as the other aspects | After yes only `Default: claude`; no list of harnesses | `1` is not offered and still saves | Nothing to switch on or off, no numbers | A number outside the offered keys is taken as Enter | `Default claude` after `1` reads as if harness 1 was chosen |
| `D049` | Same screen as for the machine | No languages, no origin | The project is not named although it was given | The language cannot be chosen | Nothing torn | Enter for the project or for the machine? |
| `D050` | Same screen as for the machine | No roles, no origin | The project is not named although it was given | No role can be adjusted | Nothing torn | Enter for the project or for the machine? |
| `D051` | `Nimm zurück`, `zurücknehmen`, `Widerruf`, `Entziehen?` | Consent, reach and consequence are there | The chosen consent is the one named | The list comes after the answer; k keeps | Wrong order; torn words in German | Raw timestamps; consequence said three times |
| `D052` | store prompt differs from the other dialogues | tells what stays; the check after storing is missing | ✓ stored, then ✗ settings not reachable: both are said | told to run the command again, which asks for another new token | "i/t stay", "mod/el", "c/ode" torn at 80 | does not say whether the new token is in use |
| `D076` | form as the other steps | ? explains nothing | lists a key 1 the prompt does not offer | the person still does not know the step | clean | "Keys: 1, q, ?" without labels |
| `D077` | step line as designed | no next act after ready | ready follows Enter (steps skipped by the mock) | ends without a way on | clean at both sizes | clear that it is ready |
| `D078` | leave line as in the machine setup | step named, project not | continues at the right step | Enter continues as said | one line torn at 80 in German | two setups open, which one is not said |
| `D144` | no step line, no counter | the step is not shown | "The project's name" for the team step | the person can change nothing | clean, exit 0 | a check mark for nothing; "Schritt team" is a raw key |
| `M-onboarding-onboard.mode` | frame and keys as in the other steps | both ways to begin; the seven steps stand above | matches the seven steps listed above | Enter begins, a decides everything | nothing broken at 80 or 120 | "Begin with step 1? [Enter]" says what Enter does |
| `M-onboarding-auto.consent` | looks for, runs, never as in the other consents | lists what runs and what never happens | cost of about 1,200 tokens is named | long but in fixed fields | "{estimate}" stands unfilled in the text | the cost sentence must be read twice |
| `M-onboarding-auto.scan` | no step line, as the other automatic states | the three areas of work are not named while it runs | leads to the results it announces | one yes, then the results | "Deciding everything" stands twice and keeps its spinner | the spinner line looks as if it still ran above "Everything is decided." |
| `M-onboarding-auto.result` | result list as in the summary | seven steps with result and reason | figures of models are the mock's | 1 to 7 change exactly the step they name | clean wrap between keys | "the default" repeated as a reason says little |
| `M-onboarding-language.choose` | frame agrees; no marked proposal as designed | the other languages are not listed | the proposal is what the runtime serves | no visible way to change a language | nothing broken | title says "Choose", prompt only "Record this choice?" |
| `M-onboarding-harness.consent` | the pattern for every consent | looks for, in, runs, never, tokens | nothing contradicts | y, r, n with the safe answer explicit | words are torn at 60 columns | every line says what happens |
| `M-onboarding-harness.choose` | prompt frame agrees; rows are run-on fields | no path, no reason why Codex cannot be chosen | facts agree with the scenario | no numbers, no toggle, default not changeable (d refused) | empty field "Antigravity ·  ·" | last "yes" has no name; chosen ones not marked |
| `M-onboarding-harness.not-logged-in` | same rows as harness.choose | which harness is not logged in is not said | facts agree with the scenario | Enter checks again, no fix named | empty field for Antigravity | title "Check the harnesses" does not name the problem |
| `M-onboarding-harness.tokens-complete` | same rows as harness.choose | coverage named | OpenCode and Claude Code both complete | prompt has nothing to do with the title | words are torn at 60 columns | last "yes" has no name |
| `M-onboarding-harness.tokens-partial` | same rows as harness.choose | which figures are missing is not said | "partial" agrees with the scenario | prompt has nothing to do with the title | words are torn at 60 columns | "partial" left unexplained |
| `M-onboarding-harness.tokens-not-reported` | same rows as harness.choose | says not reported | agrees with the scenario | prompt has nothing to do with the title | words are torn at 60 columns | last "yes" has no name |
| `M-onboarding-harness.probe-consent` | consent pattern kept; title English in German | the commands are named for each harness | two harnesses, two commands | y, r, n | words are torn at 60 columns | clear what runs |
| `M-onboarding-harness.probe` | step line and spinner as in the other checks | names neither the harnesses nor the single checks | 2 harnesses, as chosen | goes on by itself to the enrolment | title and line say the same, and the spinner stays | no result: the next title is the only sign that the check passed |
| `M-onboarding-harness.blocked` | check again is Enter here, l elsewhere; title English in German | cause and fix given | cause and fix belong together | three ways out, each named | nothing broken | fix is not marked as a command to run |
| `M-onboarding-harness.all-failed` | same rows as harness.choose | OpenCode 0.9.2 unsupported, but no reason or fix | "supported no" agrees with the version | only checking again is offered | words are torn at 60 columns | last "yes" has no name |
| `M-onboarding-harness.probe-failed` | no ✗ and → as the design's check lists have | cause and fix in one row, unlabelled | title says not checked, the rows show they were | Continue does not say where to | wraps between words | "claude login" not marked as a command |
| `M-onboarding-harness.scan` | step line, prompt, q) leave and ? as in the other steps | no progress, nothing searched is named | agrees with a running search | a running step asks "Continue?" | nothing broken | unclear whether Enter waits or skips |
| `M-onboarding-harness.none` | check again is l here, Enter or 1 elsewhere | places searched and install hints missing | no harness found is right | no hint what to install | nothing broken | what was looked for must be guessed |
| `M-onboarding-harness.confirm` | title English in German | neither harnesses nor versions named | default agrees with the choice | Enter, back and leave are there | nothing broken | "claude" is the id, not the name |
| `M-onboarding-harness.enrol` | result printed as step title and again as progress line | both harnesses with version and default | agrees with the choice before | goes on by itself | "OpenCode 1.9.0" torn at 80, text printed twice | "enrolled" stands behind a spinner |
| `M-onboarding-harness.unknown` | frame agrees; German gender wavers | name of the harness given | agrees with the scenario | one act, one leave | nothing broken | "the binary does not know" is technical |
| `M-onboarding-harness.add` | second act has the number 1 instead of a letter | path and name shown | agrees with the scenario | Enter verifies | wraps between keys | the settings that will be verified are not shown |
| `M-onboarding-harness.add-consent` | no r, as decided for this kind; title English in German | runs, never, tokens | agrees with the scenario | y or n | words are torn at 60 columns | cost named as about 12 calls |
| `M-onboarding-harness.verify-profile` | title English in German | no stage is shown although one failed | "Verifying" although the check ended with a failure | editing asked without a reason | nothing broken | nothing says that something failed |
| `M-onboarding-harness.add-confirm` | title English in German | worker and token facts dropped | agrees with the scenario | install, back, leave | nothing broken | what is installed where is not said |
| `M-onboarding-harness.install-profile` | same form as the other server states | name of the harness, not where the profile was written | Aider, as asked | returns to the choice | the spinner stays before a finished act | "installed" behind a spinner; the list after it does not show Aider |
| `M-onboarding-catalogue.consent` | order n, a, y instead of y, r, n | no cost for the advice | "Tokens: none" also covers the model's advice | three answers for two questions | words are torn at 60 columns | what y includes is read only from the title |
| `M-onboarding-catalogue.models` | same form as the other server states | does not say which harness is asked | the title of the next step stands over the asking | goes on by itself to the choice | title three times on one screen, the spinner stays | "Choose the models" with a spinner, before anything can be chosen |
| `M-onboarding-catalogue.advise` | same form as the other server states | no word of the advice, its model or its tokens | the title names the choice, not the advice | the advice cannot be seen or left | title three times on one screen, the spinner stays | nobody can tell that a model is at work |
| `M-onboarding-catalogue.select` | frame agrees; no numbers or marks | harness of each model not shown | models as served | numbers do toggle, but the screen never says so | nothing broken | cannot tell chosen from offered |
| `M-onboarding-catalogue.record` | a second list with numbers and [x] under a list with dashes | the three models, no harness | all three preset as proposed | Enter on "Record this choice?" opens a choice; no word how to change or finish it | nothing broken in the picture | "Models:  1) [x] opus-5.5 …: ›" does not say what a number or Enter does |
| `M-onboarding-roles.review` | other row form than any other step | harness of the roles missing | a role without a model counts as complete | Enter accepts an open role | "{harness_id=claude, ...}" printed raw | empty fields and braces must be decoded |
| `M-onboarding-roles.consent` | consent pattern kept | model and tokens; what it reads is not served | agrees with the scenario | y, r, n | nothing broken | "steward" is not explained |
| `M-onboarding-roles.speech` | frame and back key agree | three methods with where the sound goes | agrees with the design | the methods are numbered | words are torn at 60 columns | "Allow?" does not say which of the three |
| `M-onboarding-roles.propose` | no back key, whole title bold | two departures with reasons | agrees with the scenario | no way to refuse one | words are torn at 60 columns | "Submitted?" does not say what Enter does |
| `M-onboarding-roles.speech-consent` | consent pattern of the speech role, as designed | sends and never are complete | agrees with roles.speech | r and n | words are torn at 60 columns | says what leaves the machine |
| `M-onboarding-roles.speech-check` | same form as the other server states | the check of the speech model is not shown | "Dictation: Off" right after dictation was allowed | goes on by itself to the roles | title and line say the same, the spinner stays | allowed, recorded, and still "Off" without a reason |
| `M-onboarding-roles.speech-write` | same form as the other server states | does not name the methods it records | "Dictation: Off" right after dictation was allowed | goes on by itself to the roles | title and line say the same, the spinner stays | allowed, recorded, and still "Off" without a reason |
| `M-onboarding-roles.validate` | the title of the choice is printed again over the result | 31 roles, as the summary says later | agrees with the summary | goes on by itself to the token store | the spinner stays before a finished act | "31 roles assigned" behind a spinner |
| `M-onboarding-store.choose` | second act has the number 1; no marks | who can read the tokens is not said | recommendation agrees with the prompt | Enter and the alternative named | words are torn at 60 columns | why the keychain is recommended is not said |
| `M-onboarding-store.consent` | consent pattern kept; title English in German | runs, never, tokens | agrees with the choice before | y, r, n | words are torn at 60 columns | "Tokens: none" means model tokens |
| `M-onboarding-store.check` | the title of the choice stands over the check | written, read back and deleted are not shown as checks | macOS Keychain, as chosen | goes on by itself | "Tokens are kept in the macOS Keychain" twice, two spinners stay | no check mark says that the test entry worked |
| `M-onboarding-store.record` | result under two titles | the store by its name | macOS Keychain, as chosen | goes on by itself | the same sentence twice, two spinners stay | "recorded" behind a spinner |
| `M-onboarding-providers.consent` | consent pattern kept | tools and stored tokens; no "never" | agrees with the scenario | y, r, n | nothing broken | "tokens already stored" above "Tokens: none" |
| `M-onboarding-providers.select` | rows without marks, numbers as acts | variant and stored token not shown | agrees with the scenario | no way to leave a provider out | wraps between keys | cannot tell which providers are chosen |
| `M-onboarding-github.consent` | [1/7] here, [6/7] in the other provider steps | runs, never, tokens | "[1/7] Providers" under a list that numbers it 6 | y, r, n | nothing broken | "Tokens: none" means model tokens |
| `M-onboarding-github.check` | "[1/7] Providers" and two lines later "[6/7] Providers" | neither account nor permissions of the CLI | step 1 is the language, not the providers | goes on by itself | title and line say the same, the spinner stays | no result of the check |
| `M-onboarding-sonar.consent` | [1/7] here, [6/7] in the other provider steps | what happens with the token is not said | "[1/7] Providers" is wrong | y, r, n | nothing broken | "Enter the SonarCloud token?" and "Tokens: none" |
| `M-onboarding-sonar.key` | [1/7] here, [6/7] in providers.credentials | where it is stored, that input is hidden: missing | "[1/7] Providers" is wrong | Enter and leave only | nothing broken | "Record this choice?" without a choice |
| `M-onboarding-providers.credentials` | "2) Continue" without a 1 | where it is stored is not said | agrees with the scenario | a way past the token that the design excludes | nothing broken | Continue does not say without a token |
| `M-onboarding-providers.verify-consent` | consent pattern kept | runs and never are complete | agrees with the scenario | y, r, n | nothing broken | "Tokens: none" beside "with its token" |
| `M-onboarding-providers.verify` | lists with dashes as in the other steps | "ready yes" without the single checks and their time | SonarCloud ready, then "Providers recorded: GitHub (gh)", as the scenario serves it | one yes, then the results | "Checking the providers" keeps its spinner under the results | two providers ready, one recorded, no word why |
| `M-onboarding-providers.failed` | check again is 1 here, l in harness.none | provider, cause and fix | cause and fix belong together | the fix named cannot be done here | nothing broken | what "Continue without" records is not said |
| `M-onboarding-providers.record` | same form as the other records | the recorded provider; the one left out is not named | GitHub only, as chosen with w | goes on by itself to the plans | the spinner stays before a finished act | "recorded" behind a spinner |
| `M-onboarding-defaults.review` | no numbers or marks | other values and their meaning missing | agrees with the scenario | no visible way to change a value | nothing broken | what "Test first" means needs ? |
| `M-onboarding-defaults.validate` | the title of the choice is printed again over the result | the values follow in the summary | agrees with the choice | goes on by itself to the summary | "Plan defaults recorded" twice, two spinners stay | "recorded" behind a spinner |
| `M-onboarding-defaults.record` | result under two titles | the values follow in the summary | agrees with the choice | goes on by itself to the summary | "Plan defaults recorded" twice, two spinners stay | "recorded" behind a spinner |
| `M-onboarding-onboard.summary` | step line without a step name | seven aspects with results | "up to step 7 of 7; it stopped at [7/7]" | Enter, back, leave | nothing broken | "Continue?" does not say that it finishes |
| `M-onboarding-onboard.completed` | first check mark green, the seven below uncoloured; values not in a column | all seven areas and the next act with its command | the values of the scenario | "Connect the web app?" has no default and no ?; Enter answers "Type y or n." | nothing broken | "This machine is ready" and what comes next |
| `M-onboarding-settings.choose` | aligned columns; some values English in German | 13 rows with their values | agrees with the scenario | a number opens the row | words are torn at 60 columns | every row has a name |
| `M-onboarding-language.reconfigure` | same form as the setup step | both languages, not what else can be chosen | the values of the scenario | nothing says how to change a language | nothing broken at any size | "Record this choice?" although nothing was chosen |
| `M-onboarding-harness.reconfigure-consent` | same keys as the first consent | not what is looked for, run or never done | the question of the scenario | four named answers and ? | nothing broken; wraps between two answers at 60 | the scope of the yes is not said |
| `M-onboarding-harness.reconfigure` | "Default: claude" beside "Claude Code" | version and abilities, not which are enrolled | the values of the scenario | nothing says how to change the harnesses | nothing broken | "token usage complete · yes": the last yes has no name |
| `M-onboarding-catalogue.reconfigure` | same form as the setup step | no model at all; the scenario serves none | nothing shown that could be wrong | nothing says how to change a model | nothing broken at any size | "Record this choice?" with no choice on the screen |
| `M-onboarding-roles.reconfigure` | same form as the setup step | one role of 31, as the scenario serves it | the values of the scenario | nothing says how to change a role | nothing broken at any size | "class read_only" is a raw value; how to change is open |
| `M-onboarding-store.reconfigure` | "os" here, "macOS Keychain" on every other screen | the other store is not offered | the value of the scenario | nothing says how to change the store | nothing broken at any size | "Current: os" is no name a person knows |
| `M-onboarding-settings.store-credential` | kind question without q and ? | entry, its use, its expiry, the kinds | "Stored in the system keychain" before anything is stored | number, then hidden input | "a model or a log" torn at 80 | says that the token is not shown while you type |
| `M-onboarding-settings.verify-providers` | a raw key where the other settings have names | no single check, no result, no time | "providers run again", as the scenario ended | nothing to do next is named | nothing broken at any size | "providers run again" does not say whether GitHub is ready |
| `M-onboarding-providers.verified` | a raw key where the other settings have names | no single check, no result, no time | "providers run again", as the scenario ended | nothing to do next is named | nothing broken at any size | "providers run again" does not say whether GitHub is ready |
| `M-onboarding-providers.reconfigure` | same form as the setup step | no provider at all; the scenario serves none | nothing shown that could be wrong | nothing says how to change a provider | nothing broken at any size | "Record this choice?" with no choice on the screen |
| `M-onboarding-defaults.reconfigure` | same form as the setup step; German Rückfragen, there Rückfrage | four values, not their alternatives | the values of the scenario | nothing says how to change a value | nothing broken at any size | "Record this choice?" although nothing was chosen |
| `M-onboarding-settings.conflict` | no area name, ragged columns, the result without a check mark | three modes with their meaning; the conflict itself was not provoked | the result names the mode chosen | number, then Enter | "vorgewählt ←" torn at 80 de | the result sentence is clear |
| `M-onboarding-settings.withdraw` | prompt as in config | the list is missing when it is needed | the list comes after the answer | the person chooses blind | list printed too late | 1 and 2 are not explained |
| `M-onboarding-settings.documents-mode` | no area name, ragged columns, no q | three modes with their meaning | Ask each time agrees with the settings list | Enter keeps, numbers change | "synchron\|isiert" cut at 80 de | ← stands far from the choice |
| `M-onboarding-settings.plan-defaults` | same form as the setup step; German Rückfragen, there Rückfrage | four values, not their alternatives | the values of the scenario | nothing says how to change a value | nothing broken at any size | "Record this choice?" although nothing was chosen |
| `M-onboarding-settings.cleanup-durations` | area name kept; q) leave missing | six durations and the rule | 30 and 3 days agree with the settings list | Enter keeps, 1-6 change | "deleted w\|ithout" cut at 80 en | "Nothing is deleted without you" is plain |
| `M-onboarding-settings.record` | no area name, ragged columns, the result without a check mark | modes, question and result | the result names the mode chosen | number, then Enter | "synchronisiert" torn at 80 de | "Documents are copied into a plan; the start no longer asks." |
| `M-onboarding-entry.ready` | no q) leave in the prompt | seven steps with their purpose | not set up yet, seven steps | both ways named, web app preselected without a browser | "te\|rminal", "def\|ault" cut at 80 | says that nothing happens without consent |
| `M-onboarding-entry.paired` | prompt without q | seven steps with their meaning | not set up, as the scenario | Enter and h are named | "default" and "terminal" torn at 80, "geändert" in German | the way on is clear |
| `M-onboarding-entry.lan-open` | one check mark green, others elsewhere plain | address, code, validity, fingerprint | the values of the scenario | the code cannot be scanned at 80 or 60 columns | the address runs through the code at 80 and 60 | says which addresses are open |
| `M-onboarding-entry.unonboarded` | no q) leave in the prompt | seven steps with their purpose | not set up yet, seven steps | both ways named, web app preselected without a browser | "te\|rminal", "def\|ault" cut at 80 | says that nothing happens without consent |
| `M-onboarding-entry.onboarding` | no q) leave in the prompt | where it stopped and how to go on | step 2 done, stopped at [3/7] | both ways named, web app preselected without a browser | "termin\|al" cut at 80 en | the next step is named |
| `M-onboarding-entry.web-app` | prompt without q; reason in English on the German screen | reason, two ways in, code, validity | the values of the scenario | Enter leads to a browser that cannot open here | "pm-operator" and "terminal" torn at 80 | "Headless or non-desktop environment" is a technical reason |
| `M-onboarding-entry.paired-browser` | greeting as in the other entries | web, reports, counts and next command | "web paired" agrees with the first line | the prompt is ready at once | "pm-operat\|or" cut at 80 en | says which program to reopen |
| `M-onboarding-entry.ssh-session` | same block as the other entries | two ways in, code, validity, reports, counts | the values of the scenario | the ssh command and the address stand alone to copy | "pm-operator again" torn at 80 | "SSH session: no browser opened here" |
| `M-onboarding-entry.fresh-code` | URL and code as in the entry | code, URL, QR and validity | the same code in every place | the unbroken URL above still works, the QR does not | the URL cuts the QR code in two at 80 | one code, one time |
| `M-onboarding-entry.lan-conflict` | ✗ and → as elsewhere | port, address and command | port 7421 as on the LAN screen | the command changes the port | "ano\|ther" cut at 80 | cause and remedy are plain |
| `M-onboarding-entry.lan-credentials` | as web pair, with a fingerprint | code, URL, QR, fingerprint | the same code in every place | no unbroken URL to copy at 80 | the URL cuts the QR code in two at 80 | the fingerprint is labelled |
| `M-onboarding-entry.device-lifecycle` | columns not aligned; other lists are | name, id, pairing, last use, listener | three devices, as in the settings list | the command to revoke is given | "3 mo\|nths" cut at 80 | "from loopback" is technical |
| `M-onboarding-entry.stream-close` | columns not aligned; other lists are | name, id, pairing, last use, listener | two devices, as in the scenario | the command to revoke is given | "zuletzt b\|enutzt" cut at 80 de | "from loopback" is technical |
| `M-onboarding-web.pair` | URL and code as in the entry | code, URL, QR and validity | the same code in every place | the unbroken URL above still works, the QR does not | the URL cuts the QR code in two at 80 | one code, one time |
| `M-onboarding-web.paired` | columns not aligned; other lists are | name, id, pairing, last use, listener | three devices, as in the settings list | the command to revoke is given | "3 mo\|nths" cut at 80 | "from loopback" is technical |
| `M-onboarding-status.only` | greeting as in the other entries | web, reports, counts | "paired" and "web off" on one screen | the prompt is ready at once | words are torn at 60 columns | is the web app on or off? |
| `M-onboarding-wait.choose` | step line without a step name | a consent without any field (mock) | "[3/7] Models", then "[1/7]" | y, n, q | title printed twice | Yes to what? (mock text) |
| `M-onboarding-wait.check` | Continue has a number here, Enter elsewhere | not which harness, no single check | step 1 after "stopped at [3/7]" | 1 and q are named | the title stands twice | "1) Continue" while it says "Checking" |
| `M-onboarding-wait.moved` | Continue is 1 here, Enter elsewhere | what moved on is not said (mock) | "[3/7] Models", then "[1/7]" | one act and leave | title printed twice | where Continue leads is not said |
| `M-onboarding-wait.cancelled` | returns to the prompt as elsewhere | what was cancelled is not said (mock) | 0.1.0-SNAPSHOT above, "unknown" below | the prompt is ready at once | title printed twice | no hint how to go on |
| `M-fully-onboarded-showroom.active` | same bands and words as in running-work | off track missing at 80; the waiting plan is in no band | runs 2 as served; drop-legacy-api waits for you (mock has no needs list) | selection on the heading, title and phase run together at 80 | nothing torn | "paused at execute · paused" |
| `M-fully-onboarded-settings.choose` | aligned columns; German values partly English | every aspect, token and setting with its value | values as served | one number opens each line | nothing cut | consents, documents, devices and cleanup under "Tokens" |
| `M-fully-onboarded-language.reconfigure` | the step has other keys than the same step at setup | the languages to choose from are missing | the current languages are right | Enter records what is there; nothing says how to change it | drawn whole in all modes | "Record this choice?" though nothing was chosen |
| `M-fully-onboarded-harness.reconfigure-consent` | keys n) and y) where other consents also have r) | where is looked and what is run is not said | the question is true | one short question with two keys | drawn whole in all modes | "again" does not say what happens to the enrolled ones |
| `M-fully-onboarded-harness.reconfigure` | shows claude where the list says Claude Code | of the harnesses found only the default is shown | the default is right, its name is the wire name | nothing says how to change the default or toggle one | drawn whole in all modes | "Record this choice?" does not say which |
| `M-fully-onboarded-catalogue.reconfigure` | no value line, while the sister steps show one | nothing of the current state and nothing to choose | nothing false is shown | a choice is asked that is not on the screen | drawn whole in all modes | what Enter would record cannot be known |
| `M-fully-onboarded-roles.reconfigure` | only the speech role has a line, the others none | none of the 31 roles is shown | the speech role is off as the mock serves it | the way to change a role other than dictation is not named | drawn whole in all modes | the step reads as if dictation were the only role |
| `M-fully-onboarded-roles.speech` | numbers stand before the ways but the prompt takes none | each way says where the audio goes | the texts follow the design | the numbers look like keys; the choice comes only after Enter | the text ends at 80 cells also at 200 columns | "Allow?" does not say which of the three |
| `M-fully-onboarded-roles.speech-consent` | numbers stand before the ways but the prompt takes none | the screen still shows the choice; the consents one by one is not reached | the texts follow the design | the numbers look like keys; the choice comes only after Enter | the text ends at 80 cells also at 200 columns | "Allow?" does not say which of the three |
| `M-fully-onboarded-roles.speech-check` | numbers stand before the ways but the prompt takes none | the screen still shows the choice; the check of the method is not reached | the texts follow the design | the numbers look like keys; the choice comes only after Enter | the text ends at 80 cells also at 200 columns | "Allow?" does not say which of the three |
| `M-fully-onboarded-roles.speech-write` | numbers stand before the ways but the prompt takes none | the screen still shows the choice; the record of the method is not reached | the texts follow the design | the numbers look like keys; the choice comes only after Enter | the text ends at 80 cells also at 200 columns | "Allow?" does not say which of the three |
| `M-fully-onboarded-store.reconfigure` | the settings list says macOS Keychain, the step says os | the other stores are not shown | os is the wire word, not the name of the store | nothing says how to choose another store | drawn whole in all modes | "Current: os" says nothing to a person |
| `M-fully-onboarded-settings.store-credential` | the kind is fine-grained token in the prompt and fine-grained in the line below | entry, use, expiry and what is replaced are there | "Stored in the system keychain" before anything is stored | the token prompt names no way out | at 80 columns the lines tear inside words: "a mod\|el" | it reads as if the token were stored already |
| `M-fully-onboarded-settings.verify-providers` | the wire names providers.enabled and providers where other results use words | no check of a single provider and no date | verified matches the mock | says it ran, not what came out | drawn whole in all modes | "providers run again" can be read as a restart |
| `M-fully-onboarded-providers.verified` | the wire names providers.enabled and providers where other results use words | no check of a single provider and no date | verified matches the mock | says it ran, not what came out | drawn whole in all modes | "providers run again" can be read as a restart |
| `M-fully-onboarded-providers.reconfigure` | no value line, while the sister steps show one | nothing of the current state and nothing to choose | nothing false is shown | a choice is asked that is not on the screen | drawn whole in all modes | what Enter would record cannot be known |
| `M-fully-onboarded-defaults.reconfigure` | German Prüfhaltung here, Haltung in the plan settings | the four values are there, their choices are not | the values match the mock | nothing says how to change a value | drawn whole in all modes | "Record this choice?" though nothing was chosen |
| `M-fully-onboarded-settings.reduced-aspects` | aligned columns, both languages | only the served aspects are listed | values as served | one number opens each line | nothing cut | consents, documents, devices and cleanup under "Tokens" |

### Reports, system, cleanup

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-reports` | Printed says "7 unread", the full-screen level "5 unread · 2 older"; sent and age in one place | List, older page, project filter, json and help all answer; the older page leaves out where it stands | `--project nope` answers "Nothing new" while 7 are unread | Subject cut at 80 columns even at 120; German needs three lines per report | With LANG=C the ellipsis tears off ("hardening./..") and the command splits, "rep-01/43"; at 60 "r/eports open" | "reports read --all" on the older page marks other reports than those shown |
| `V-reports-read` | Green ✓ here, plain ✓ in cleanup; the refusal has the three-line shape | One, all and an unknown id each get an answer | The counts and the id of the mock are repeated correctly | The unknown id is refused without the id and without naming `reports` | German refusal tears "di/ese" at 80 | What was marked is stated in one sentence; the help says little |
| `V-reports-open` | "71 d ago" here, "2 months ago" in the list the report was opened from | The whole completion report is shown now | Figures equal the mock | At 80 the outcome scrolls off; nothing says that the report is now marked read | "we/bsocket", "in-memo/ry" torn at 80; with LANG=C also "10:40 to 13:/20" | "38 of 41 tasks measured" leaves the other 3 to be worked out |
| `V-system` | Same labels as the full screen; "aufgehalten" and "angehalten" side by side in German | All figures of the design are there; tokens not measured are named with the reason | Figures equal the mock; `--window year` silently shows the last hour | The answer is complete but at 80 the first six lines scroll off | "≥ 5/30 k out", "120 k out/)", "proj/ect" at 80; also "measur/ed" at 120 | Window and grouping are named; an invalid window looks valid |
| `V-runtime` | Same frame as every help | Every sub-command is listed | The commands exist as listed | One line per act, found at once | "li/sts" torn at 80 in the refusal | "Checks, checks out notes, or upgrades runtime version." does not say what checking out notes is |
| `V-runtime-start` | Bare word where the design has a sentence | Version, start time and plans running again are missing | The runtime does run | The person has to ask `status` for the rest | "sta/rt" torn at 80 in the refusal | "runtime   running" does not say whether it was started now or ran already |
| `V-runtime-stop` | Plain question while restart and upgrade ask in bold; ✓ missing after withdraw | Choice, now, withdraw and no-input exist; stop now names nothing that ends | What runs equals the system view | The dialogue explains both choices well | "pm-operator r/untime start" torn at 80 | Enter is not explained; after stop now the client offers stop now and withdraw |
| `V-runtime-restart` | Four bold lines here, none in stop | Question, counts and both choices are there | What runs equals the system view | Both consequences stand beside the choices | Only the refusal tears "r/estart" | Enter is not explained; --drain and --when-done read as two acts |
| `V-runtime-upgrade` | Bold like restart, not like stop | The consent for the check lacks its three facts | Version 0.10.0 and the notes equal the mock | Notes and versions are found; the withdraw answers in two words | Only a lone "." wraps after the notes; "u/pgrade" torn | "Check for a newer version?" does not say who is asked or what is sent |
| `V-runtime-install` | Same frame as every help and refusal | Only help and the wrong call were in the walk | The refusal names the option typed | The way out is named | "i/nstall" torn at 80 | The help does not say what a service unit changes for the person |
| `V-runtime-uninstall` | Same frame as install | Only help and the wrong call were in the walk | The refusal names the option typed | The way out is named | With LANG=C the refusal tears "runtim/e uninstall" | The help does not say whether the runtime stops with it |
| `V-drain` | Same frame as every help | Only help and the wrong call were in the walk | The refusal names the option typed | The way out is named | Nothing broken | The difference to `runtime stop` is not named in the help |
| `V-cleanup` | Headings plain where reports and system are bold; German outcomes stay English | Epics, read reports and the unenrolled project are counted but never listed; durations missing | Counts equal the mock of this state; 779 MB against 1.9 GB in system is the mock | The listing names no next command; the delete is asked over items nobody can see | Raw codes "temporary_files" in the idle form; "consol/e" torn | A person cannot tell which epics and which project the delete removes |
| `V-sweep` | Refusal like the others with an unknown code | Still no good case to judge: the mock has no sweep route | No false figure | "look at the details" leads nowhere | "operat/or" torn in German at 80, "oper/ator" and "loo/k" at 60 | Neither what sweep would remove nor what the refusal means can be told |
| `V-client` | German uses Client-Paket and Client-Bundles | lists its five verbs | refuses the unknown option | plain usage | refusal torn at 80 | fine |
| `V-client-status` | bare sentence | no next step | empty answer fits the state | one line | clean | does not say how to install |
| `V-client-install` | failure without ✗ and → | harness ids and default not named | only the mock's missing route was reached | one line | torn words at 80 | runtime text in English under German |
| `V-client-update` | failure without ✗ and → | harness ids and default not named | only the mock's missing route was reached | one line | torn words at 80 | runtime text in English under German |
| `V-client-remove` | failure without ✗ and → | harness ids and default not named | only the mock's missing route was reached | one line | torn words at 80 | runtime text in English under German |
| `S17` | "5 unread · 2 older" against "7 unread" printed | Five reports, no row for the older two | Rows equal the mock | The subject, the content of the row, is cut with free room at the right | An ellipsis stands after complete text | The footer names every key; whether the older ones are unread is open |
| `S18` | Figure and its sub-lines two cells apart; "aufgehalten" and "angehalten" side by side | All figures of the design at 120 and 200; at 80 the cleanup is below the edge | Figures equal the mock | The view loads; acts, window and grouping are in the footer | A blank first body row at 80; the network name is cut with an ellipsis | At 60 name and figure run together: "Jobs locks  3 held", "Models Last hour" |
| `S27` | Same sentence as the printed form | The empty state speaks | Nothing unread is right | The sentence is a selected row and the footer offers m, M, e and p on nothing | Nothing garbled | The sentence says what is not shown any more |
| `S37` | Question plain, bold in restart | Counts, consequence and both choices | Counts equal the system view | Both consequences stand beside the choices | "r/untime start" torn at 80 | Enter stops the runtime and nothing says so |
| `S44` | German outcomes "merged", "no change" | No epics, reports or unenrolled project in the list | Counts equal the mock | The acts are named in one line below the list | "operat/or" torn in the greeting at 80 | Which epics and which project go cannot be told |
| `N27` | Keys as in the footer | The details repeat the cut subject | Id and keys are right | The overlay groups views and acts | Nothing garbled | Each key has its act |
| `N28` | "1 angehalten" above rows "pausiert" in German | The epic is complete | The report was about a plan, the epic is shown | Esc leads back | Nothing garbled | The plan opened is not in the view and nothing says why |
| `N29` | Overlay says "p switch project", the footer of the same view "p per project" | Keys and the details of the selected figure; the narrow footer says only "? more" | The details equal the view | The keys are grouped by move, open, actions, views, leave | "r reload" wraps under the group names; the network name wraps left of its line | What p does cannot be told from the overlay |
| `N30` | Two reversed rows where one is the rule | The three acts of the runtime are there | Figures equal the mock | Letter and name for each act | A blank first body row at 80 | Two selections: Enter could mean either |
| `N31` | Figure and sub-lines two cells apart; printed form aligned | Window and grouping both shown | codex line of the last hour stays under "Today · per role"; the calls no longer add up to 642 | b and w switch at one key | A stale line is left on the screen | codex reads as a role with an error today |
| `N66` | "5 unread" against 7 printed | No row for the older two | NO_COLOR picture: the head says "4 unread" above five unread rows and still "2 older" though one of them is in the list | m acts at once and the row goes | An ellipsis after complete text | What remains older is not explained |
| `U043` | Same screen as `system` | All figures stay | Figures equal the mock | The end of the output is what stays at 80 | "≥ 5/30 k out" torn at 80 | Nothing says that it follows until Ctrl+C |
| `U044` | Plain ✓, green elsewhere | What happened and when it comes back | The date fits the reminder of 3 days | One sentence, nothing to look up | Nothing broken | "The same items come back 19 Oct." is exact |
| `U045` | Plain ✓, green elsewhere | Outcome and both ways back are named | "3 items" for a job of 20 | The two next commands stand in the sentence | "cle/anup --release" torn at 80 | Which 3 of the items is open |
| `U046` | Question bold, choice in the usual form | The question names how many go back | The count equals the kept list | One key answers | Nothing broken | It says what goes back to the cleanup |
| `D111` | "71 d ago" here, "2 months ago" in the list | All parts of the completion report are there | Figures equal the mock | At 80 the outcome scrolls off | "we/bsocket", "in-memo/ry" torn at 80, "de/m Plan" in German | "38 of 41 tasks measured" leaves the other 3 to be worked out |
| `D113` | "5 unread" against 7 printed | No row for the older two | Rows equal the mock | The subject is cut with room at the right | An ellipsis after complete text | The view is clear, the older ones are not |
| `D114` | Total without its label; "71 d ago" against "2 months ago" | Phases, roles, models and waste are there | "input 0 · cache read 0 …" where the mock serves 310 000 and 62 000 | At 80 the end of 45 lines is what stays | "52 k tokens13 % of measured"; "≥ 1./0 k out" torn at 80 | "38 of 41 tasks measured: their worker was terminated" |
| `D115` | "71 d ago" also in German | Outcome, reason and time are there | "ended in refine" is not in the mock | Six lines, all visible | "keine von dir angehalten" without a pause | "no deliverables yet" for a plan that is over |
| `D116` | "72 d ago" in German; "(you, cli)" | All lines of the design; the words "integrity hold" against "withdrew" come from the mock | Figures equal the mock | Everything on one screen | "keine von dir angehalten"; "11:1/2" torn | "not started the cursor write order" reads as one sentence |
| `D117` | "73 d ago"; channel "web" | All lines are there; the outcome failed is outside the closed list (mock) | Figures equal the mock | Everything on one screen | "retu/rned", "15:0/0" torn at 80 | The head says only "ended"; the failure stands two lines below |
| `D118` | Same labels and order as in every other system screen | All figures of the design are printed | Figures and "1 left" are as served | At 80 only the lower 23 lines stay, without "draining · 1 left" | "≥ 5/30 k out)", "410 k ou/t)", "proj/ect" at 80 | At 80 it looks like the running state |
| `D119` | "Chosen: …" and [stopping] as decided | What is left is named, with both ways on | Four left are named | Nothing to look up | "r/untime start" torn at 80 | Enter is not explained, the result is clear |
| `D120` | A refusal without ✗ | The reason is given | The decided text, word for word | No way on is named | German tears "werd/en" | It says why it cannot be withdrawn |
| `D121` | Bold question, green check mark, decided result line | Who is asked and what is sent are still missing | 0.10.0 and 0.9.1 equal the mock | The command for the notes is named | German tears "upgra/de" at 80 | The person agrees without knowing to what |
| `D122` | Stop names what is left here, upgrade does not | No step, nothing left, no withdraw | The version equals the mock | Only --now is offered | Only the greeting tears "operat/or" | "when done" was chosen, "Upgrading" is shown: is it waiting? |
| `D123` | Same dialogue as stop | The answer for a stopped runtime is still not reached; the mock answers as running | "Running now: 3 plans" for the state stopped; that is the mock | The question is of no use in this state | "r/untime start" torn at 80, five more lines at 60 | No default, no help and no way out are named |
| `D124` | German outcomes "merged" | All 25 plans; the unenrolled project is only counted | 25 plans, 50 logs, 1000 MB as served | Columns are easy to scan | Nothing torn; "40 MB 2 Protokolle" touches | "This acts on the whole job" although nothing acts |
| `D125` | Plain ✓, green elsewhere | Every kind with its count and the space freed | Counts equal the job of this state | One sentence | German tears "registr/iertes" | What is gone is exact |
| `D126` | Plain ✓, green elsewhere | Count and what follows | One item as asked | The item is not named | A lone "." on the second line at 80 | "due at the next check where past its duration" needs a second reading |
| `D127` | Same frame as the other settings lists; "[Enter]" is named | The origin of each value is missing | 30 days as served | Enter keeps, digits change | "w/ithout" and "behalt/en" torn at 80 | What "remove its own values" removes cannot be told |
| `D146` | Three-line refusal, no command as the way out | "0 reports marked read." is not reached | The mock lists 2 unread in this state and refuses | "Reload the view" at a shell | Nothing broken | Neither the act nor the reason is named |
| `D149` | Bare status word; red ◐, yellow for a drain | What is withdrawn is not said | The state is right | No word of how to start again | Nothing torn | Withdraw is offered though it is too late |
| `M-reports-and-system-reports.unread` | Printed groups as in the full screen | Five reports, the older two named with their command | 7 and 5 plus 2 agree | Subject cut and time on a line of its own, also at 120 | With LANG=C the ellipsis tears off ("hardening./..") and the command splits, "rep-01/43"; at 60 "r/eports open" | Each report has its command |
| `M-reports-and-system-reports.all-read` | Same form as the unread list | Two reports with their commands | 2 unread as served | "was flagged: issue…" loses what was flagged | With LANG=C "issue./.." ; at 60 "r/eports open" | The name of the state is the mock's |
| `M-reports-and-system-reports.empty` | Same sentence as full screen | The empty state speaks | Nothing unread as served | One sentence | Nothing broken | It says why read reports are missing |
| `M-reports-and-system-reports.completion-landed` | "71 d ago" against "2 months ago" | All parts of the mock are there; it serves no change figures | Figures equal the mock | At 80 the outcome scrolls off; the map is kept as drawn | "web/socket", "in-memo/ry" torn at 80 | "38 of 41 tasks measured" leaves the other 3 to be worked out |
| `M-reports-and-system-reports.completion-nothing` | "71 d ago" also in German | Outcome, reason and time | "ended in refine" is not in the mock | Six lines | "keine von dir angehalten" | "yet" for a plan that is over |
| `M-reports-and-system-reports.completion-aborted` | "72 d ago"; "(you, cli)" | All lines of the design | Figures equal the mock, which contradicts itself on who ended it | Everything on one screen | "7/2 d ago", "11:1/2" torn in German | "not started the cursor write order" |
| `M-reports-and-system-reports.completion-failed` | "73 d ago"; channel "web" | All lines are there | Figures equal the mock | Everything on one screen | "retu/rned", "15:0/0" torn at 80 | The head says "ended"; "failed a test per transport" reads as one sentence |
| `M-reports-and-system-system.running` | Same labels and order as in every other system screen | All figures of the design are printed | Figures equal the mock | At 80 only the lower 23 lines stay | "≥ 5/30 k out)", "410 k ou/t)", "proj/ect" at 80 | What runs and what waits is plain |
| `M-reports-and-system-system.draining` | Same labels and order as in every other system screen | All figures of the design are printed | Figures as served | At 80 only the lower 23 lines stay, without "draining · 1 left" | "≥ 5/30 k out)", "410 k ou/t)", "proj/ect" at 80 | At 80 it looks like the running state |
| `M-reports-and-system-system.draining-signal` | Same labels and order as in every other system screen | All figures of the design are printed | Figures as served | At 80 only the lower 23 lines stay, without "draining · 1 left" | "≥ 5/30 k out)", "410 k ou/t)", "proj/ect" at 80 | Nothing says that this drain cannot be withdrawn |
| `M-reports-and-system-system.stopped` | Same labels and order as in every other system screen | All figures of the design are printed | "stopped" beside running figures comes from the mock | At 80 only the lower 23 lines stay, without "stopped" | "≥ 5/30 k out)", "410 k ou/t)", "proj/ect" at 80 | "stopped" above "running since today 08:14": the mock keeps its figures |
| `M-reports-and-system-system.restarting` | Same labels and order as in every other system screen | All figures of the design are printed | Figures as served | At 80 only the lower 23 lines stay, without "upgrading" | "≥ 5/30 k out)", "410 k ou/t)", "proj/ect" at 80 | At 80 it looks like the running state; the target version stands only as "0.10.0 available" |
| `M-reports-and-system-system.force-stop` | Same labels and order as in every other system screen | All figures of the design are printed | Figures as served | At 80 only the lower 23 lines stay, without "stopping" | "≥ 5/30 k out)", "410 k ou/t)", "proj/ect" at 80 | At 80 it looks like the running state |
| `M-reports-and-system-cleanup.idle` | Headings plain, bold in reports and system | Next check, kept, durations and residue are there | Figures equal the mock | Short; the residue is out of the way below | Raw codes "temporary_files", "stale_locks" in en and de | "old_workspace_rows" means nothing to a person |
| `M-reports-and-system-cleanup.preview` | German outcomes "merged", "no change" | Epics, reports and the unenrolled project only counted | Counts equal the mock | No next command | At 60 the size is split, "1/20 MB", and stands at the left edge | Which epics and project are due cannot be told |
| `M-reports-and-system-cleanup.running` | Same screen as idle | No progress of the running delete | "Nothing is due" while the state deletes; mock or client stays open | The person learns nothing of the running delete | Raw names "temporary_files"; "remind/er" torn at 60 | Cannot be told from idle |
| `M-reports-and-system-cleanup.completed` | Same screen as idle | What was deleted and freed is not told | "Nothing is due" is right after the delete | Short | Raw names "temporary_files"; "remind/er" torn at 60 | That a cleanup has just ended cannot be told |
| `M-reports-and-system-cleanup.kept-items` | Glyphs of plan, epic and project as elsewhere | Four items with who and when; the project is not served by the mock | Equals the mock | Numbered for --release, which is not named | "the consol/e" torn at 80 | Why each is kept is plain |
| `M-reports-and-system-cleanup.residues` | Refusal like the others with an unknown code | No residue shown: the mock has no sweep route | No false figure | "look at the details" leads nowhere | "operat/or" torn in German at 80, "oper/ator" and "loo/k" at 60 | What sweep would remove is not told |
| `M-reports-and-system-cleanup.items-25` | German outcomes "merged" | 20 of 25 with the command for the rest; the unenrolled project only counted | Counts equal the mock | Columns easy to scan; no next command | Nothing torn; "40 MB 2 Protokolle" touches | Which project goes cannot be told |

### Console, help, web access, refusals

| Row of the list | Consistency | Completeness | Correctness | UX | Lack of bugs | Ambiguity |
|---|---|---|---|---|---|---|
| `V-ROOT` | On TERM=dumb `--tui` opens the prompt, `plans` prints the tree and says why | Every verb has a line; the ways in are named | Texts match the verbs; German sweep line is English | The verb list has no order by use | Help is torn at 60: `technical residu\|e sweep.` | `Recipe-Aktionen.` and `Report-Aktionen.` say nothing |
| `V-web` | help in German mostly English | no URL, no paired browser, no code in the answer to web | sub-commands named are right | a wrapped paragraph to read for one verb | lines break inside words at 80 | "The ways into the web app" yet shows none of them |
| `V-web-enable` | status row without the check mark other verbs print | no URL and no next step after enabling; the lan question is complete | port 99999 taken without a word (mock may accept it) | result has to be decoded from "enabled (loopback), port ..., open" | nothing broken | "enabled" and "open" say one thing twice |
| `V-web-disable` | same row as web enable, no result line | does not say that the access is closed | prints "enabled ... open" after disabling (mock state is static) | the person cannot tell whether it worked | only "-" / "-help" broken in the usage error | success and failure look the same |
| `V-web-pair` | result line with check mark, help in English in German | code, URL, validity and QR all there; label phone not echoed | time and code agree | at 80 columns the QR cannot be used | URL tail torn into the QR | 127.0.0.1 offered for a phone without a word |
| `V-web-open` | same ways in as the entry, German with an English reason | ways in complete, code and validity there | commands right | numbered steps, easy to follow | words broken at 80 de | "browser not supported" needs a guess |
| `V-web-qr` | three-line refusal with check, cause, fix | says why no code can be shown and what to type | exit 1 and the cause agree | two ways on in one long line | "whi" / "ch" broken even at 120 | clear which command shows the code |
| `V-web-devices` | Renamed and Revoked without the check mark, b) for back in German | rename not named in the list; own browser not marked | revoke 99 refused with a text asking for a position | question before revoking says the consequence | rows broken at 80, columns ragged | German "eines wählen" for revoking |
| `V-completion` | Fully German help, but yellow option names | Scripts for bash and zsh | Exit 1 for an unknown shell where 2 is designed | Ready to be sourced | `refusal c\|ode` torn at 80 columns | `Use bash or zsh.` is clear, the two lines below it are not |
| `S01` | greeting, status block and prompt as designed | runtime, web, reports, counts there | advice to open again cannot help at a fresh start | six lines before the prompt, report count twice | "pm-operat" / "or again." at 80 | 18 need you, but "needs" is not named |
| `S02` | notice in the designed form with the act verb in bold | id, title, what it blocks, command | figures agree | command at the end is easy to find in en | at 80 de the command is torn over two lines | clear what to type |
| `S03` | grey descriptions, mixed description style "(leave the console)" | all verbs offered once listed | verbs right | at 80 an English question instead of the list | question in English in the German console | neither y nor n named |
| `S04` | grey text, order unlike the design | no state glyph, waiting plan first but the rest alphabetical | states shown are right | at 80 the same English question | nothing torn once listed | (UC-CTL-4) means nothing to the person |
| `S05` | most descriptions English in German | every aspect with one line | aspects right | grouped and short | nothing broken | names plus descriptions suffice |
| `S06` | cyan prefix against the colour rule | questions offered, no title | ids right | one has to know the ids by heart | nothing broken | four questions all read "(waiting for you)" |
| `S07` | id repeated as description, no heading | three projects, no state | ids right | short list, quick to use | nothing broken | the ids explain themselves |
| `S08` | heading of the verb list above a correction | candidates near the typed word given | suggestions right | one key leads on | nothing broken | "... what to do" does not say "did you mean" |
| `S09` | headings drawn like entries, web listed twice | reports, system, projects without a description | tui called a direct verb though console only | grouped by task, one screen at 120 | nothing broken | mostly plain verbs |
| `S10` | one line instead of three, as decided for typos | names the typed word and the way on | true | short and at once usable | nothing broken | nothing to guess |
| `S11` | label translated, the rest unlike the prompt | the found command is missing | the search runs, its result is unseen | the feature cannot be used | the prompt line loses its content | nothing tells whether anything was found |
| `S12` | loss line and prompt sign as designed (25-system.adoc:194-195) | no command to start the runtime again, neither in the loss line nor under status | status says not running and the prompt agrees after the next key | the person waits for a runtime that nobody starts | nothing torn beyond the greeting at 80 | the reason in the brackets is only unknown |
| `S45` | three lines, red cross, cyan arrow | id, cause, way on; pm-operator missing before the verbs | exit 1 | short, names the lists | nothing broken | the id typed is repeated |
| `S46` | arrow uncoloured, text unlike N37 | neither the id nor questions named | exit 1, true | the person must know which list is meant | one word broken at 80 de | five kinds named, not the one asked for |
| `S48` | one-line form of the usage errors | option, verb and help command | exit 2 | one step to the help | nothing broken | the wrong option is quoted |
| `S47` | designed gate refusal, exit 4 | act, cause, way on | true | tells where to run it | nothing broken | German title is not a German phrase |
| `N33` | step line without the project level | neither greeting nor prompt says that a setup is open | id and step right | Enter on the empty prompt leads into a setup nobody asked for | at 200 columns the pilot line still wraps at 80, with no alone below it | which project, and why now, must be guessed |
| `N34` | hint line as designed | TERM=dumb: the hint line is not printed | true | TERM=dumb: no prompt comes back, the keys that leave are not named | TERM=dumb: after ^C the typed exit is neither shown nor obeyed; still open after 40 s | says exactly which keys leave |
| `N35` | wording like D039 | count, where to answer, how to leave | "8 questions" include 2 waiver requests | two-step exit protects from leaving by accident | "Strg" / "+D" broken at 80 de | clear that a second exit leaves |
| `N36` | same list as needs | act, id, subject, scope, command per row | rows agree with the 18 of the prompt | number and act not bold, 18 rows look alike | age cut "70 d …" in every row | two rows lead to questions without an id |
| `N37` | list rule and refusal contradict each other | the act of line 4 is not reached | a number offered is refused as unknown | the person has to start again with another verb | documented number form fails for non-questions | id or line number stays open |
| `N38` | indented form of the refusal | list printed again, as designed | "out of date" though no list was printed | title scrolls off above the list at 80 | "(unknown)" printed as a value | the person looks for a list that never was |
| `N39` | title not bold, that of the results is | Enter and Esc not named | true | a field with a clear question | nothing broken beyond the greeting | "a part of an id or a title" is clear |
| `N40` | "or q to leave" instead of "q) leave" | ten matches with kind and state | hits all contain relay | numbers open a match at once | "relay-metr" / "ics" broken at 80 | says how many matches there are |
| `N41` | German help fully translated; yellow options | every sub-verb and option described | true | long, codes between the words | nothing broken | (UC-CTL-5), and two options with one description |
| `N42` | no cross, "command" here and "verb" in S10 | does not mention needs, where numbers count | true | short, but does not lead to the list | nothing broken | what 2 could have meant stays open |
| `N43` | two notices in one drawing | act, subject, cause, command each | true | commands stand at the line end | "plan fix-re" / "lay" torn at 80 de | clear what each asks for |
| `N44` | muted line as designed | who, where, what, and that nothing was sent | true | answers the question before it is asked | "f" / "rom here" broken at 80 | nothing to guess |
| `N45` | as V-web-pair | code, URL, validity, QR | they agree | QR unusable at 80 | URL tail inside the QR | not said that only this machine reaches it |
| `N46` | paragraph where every other verb prints rows | no way in shown | sub-commands right | six lines to read for one command | words broken at 80 | "ways in" promised, commands given |
| `N65` | long line stays in the editor | the whole text is kept | true | cursor stays visible | wraps at the cell edge only | clear |
| `U002` | entry over SSH as designed | port, URL, code, validity, order of steps | they agree | numbered steps, copyable lines | only the greeting line broken | nothing to guess |
| `U003` | copy lines as designed | text above, result below | port 7420 beside the pairing port is the mock's | three verbs, long output at 80 | QR torn at 80 | clear what was copied |
| `U011` | order and command unlike the design | no plan name, no "reports open <id>" | "plan" stands where the plan's name belongs (mock subject) | the person has to look the report up | nothing broken | which plan ended is not said |
| `D001` | three lines, colours as S45 | key, owner, command | exit 1 | command with pm-operator, ready to copy | nothing broken | says who owns the key |
| `D002` | same screen as S35, step line with its project | sources offered are the designed ones; lessons and changed files not counted, no key to leave | project name right; the refusal itself is not in the picture | short choice line | project name torn at 60 columns only | keys with their words |
| `D004` | one JSON document in every variant and language | all fields there; the stopped runtime is not in the picture | figures are the mock's | machine output, wraps freely at every width | no colour codes, nothing broken | field names speak |
| `D005` | bare sentence, no cross and no arrow | no way on named | true, exit 2 | two halves that say the same | nothing broken | what to run instead must be guessed |
| `D016` | prompt and block as designed | what is left is named | 0 run beside 1 left (mock) | the third line shows how far it is | greeting line broken at 80 | how to withdraw is not said |
| `D017` | prompt and block agree | no progress of the upgrade | state right in English | short | greeting line broken at 80 | "aktualisiert" reads as done |
| `D018` | as S01 | all counts there | zeros are true | nothing invites a next step but plans | greeting line broken at 80 | clear that nothing waits |
| `D019` | form of a notice | cause "two steps failed three times" dropped for "1 held" | epic command for a plan | the offered command leads nowhere | greeting line broken at 80 | what is held, and why, stays open |
| `D020` | form of a notice | cause and command | true | act verb first | "plan fix-r" / "elay" torn at 80 | clear |
| `D021` | form of a notice | cause with the pull request number | epic command for a plan | the offered command leads nowhere | greeting line broken at 80 | cause is clear |
| `D022` | form of a notice | file and cause | true | act verb first | command torn at 80 | "Accept" what is explained by the cause |
| `D023` | form of a notice | condition and command | true | fits one line at 80 | greeting line only | clear |
| `D024` | form of a notice | count and command | true | fits one line | greeting line only | clear |
| `D025` | form of a notice | project, credential, command | true | fits one line | greeting line only | clear |
| `D026` | form of a notice, "plan fix-relay" once with its kind | subject, detail, command | true | fits one line | greeting line only | clear |
| `D028` | de "Waiver" as the act where en has a verb | reason and command | true | reason readable at once | "answer W" / "R-9" torn at 80 | which plan it blocks is not said |
| `D029` | one check mark green, one not | device, new code, validity, URL | they agree | says that the old code is dead | greeting line only | clear |
| `D031` | as N33 | open setup not announced | values right | a second Enter records | value "no" alone on a line at 120 | the project is only told by its id |
| `D032` | as N39 | empty text answered with the catalogue's line | true | prompt returns at once | greeting line only | says what to type |
| `D033` | form of a notice | text without its control characters | true | nothing jumps or changes colour | sequences removed as designed | "blocks the plan" and command clear |
| `D034` | as N45 | web qr repeats the code with the same time | times agree | unusable at 80 | URL tail inside the QR | this machine only is not said |
| `D035` | question as designed | what is served, certificate, meaning, undo | true, safe default | the consequence stands before the question | nothing broken | "Nothing was opened." leaves no doubt |
| `D036` | as D035, now also in German with j | address, code, validity and fingerprint in all variants | address and code agree | at 80 columns the code for the phone cannot be scanned, at 120 and 200 it is whole | URL tail inside the QR at 80 | says what stays unchanged; the port in the web line is not the one opened |
| `D037` | as U002 | ways in, code, where the web app opens | true | steps numbered | seven lines broken inside words at 80 de | English reason in German |
| `D038` | answer in the drawing of the dialogue | ? explains nothing | intro true | the offered key turns the person away | "geänder" / "t, bevor" broken at 80 de | web app or terminal: the difference is not said |
| `D039` | as N35 | count, place, keys | 8 instead of 6 questions | second exit leaves at once | line broken at 80 | clear |
| `D053` | no check mark, b) zurück in German | device, id, consequence, result | true | asks before it acts | "close wi" / "th" broken at 80 | "(dev-2)" stands after the question mark |
| `D054` | as D053 | count and consequence | 3 agrees with the list | says that the terminal is not affected | "browser" / " is" at 80 | "all" is really all |
| `D057` | bare sentence, no cross, exit 3 | no command named | true | says how, not with what | nothing broken | "the dialogue" is not named as answer Q-012 |
| `D061` | overview in its usual drawing | off track is shown at 120 and 200 and missing at 80; the fallback for full screen switched off is not in the picture | needs left out where the mock lists none | at 80 title and state run together; the selection starts on the group line | nothing torn in any variant | paused at execute, paused says it twice |
| `D112` | arrival line as designed | count, since when, command | 7 in both places | count told twice in three lines | greeting line only | clear |
| `D137` | as S47 | act, cause, way on | exit 4 | nothing was deleted, but it is not said | nothing broken | German title is not a German phrase |
| `D138` | as S46 | neither id nor channel named | does not exist for an answered question (the mock answers not found) | the person looks for a typing error | one word torn at 80 de only | answered, withdrawn or mistyped is open |
| `D139` | as S46 | neither the id nor the reason named | as D138 (mock) | as D138 | one word torn at 80 de only | as D138 |
| `D141` | as V-web-devices | label, id, when, from where, last used | true | short list | rows broken at 80, columns ragged | German "eines wählen" for revoking |
| `D142` | as D053 | not said that it is this machine's browser | true as far as it goes | asks before it acts | words broken at 80 | loses the page one may be working in, unsaid |
| `D145` | quiet line in its place | count and command there, project as raw data | 3 and the name are right | braces to read over | raw structure printed | "{kind=workspace, ...}" is no language |
| `D148` | as S47 | act, cause, way on | exit 4 | clear | nothing broken | "stop" without runtime |
| `D150` | greeting as D018 | the notice of the stop is in no variant | state unchanged | nothing to judge beyond the greeting | greeting line torn at 80 and 60 | clear |
| `D151` | arrow uncoloured, as S46 | neither the hold nor its plan named | exit 1 | "the list" is not named | nothing broken | speaks of devices and credentials for a hold |

## The walks

Every walk of deliverable 4 (see [tasks.md](tasks.md)): one start of the client and a list of keys. Walks with one key each at a level or a dialogue are counted in one line.

| Group | Walks | What they try | Findings |
|---|---|---|---|
| `c-completion` | 62 | Tab, history and editing at the prompt | CR2-135, CR2-259, CR2-315, CR2-316, CR2-317, CR2-318, CR2-319, CR2-400 |
| `k-activity` | 50 | every key once at the level activity | CR2-271 |
| `k-changes` | 50 | every key once at the level changes | CR2-271 |
| `k-dialogues` | 225 | fifteen keys at each of fifteen dialogues | CR2-123, CR2-124, CR2-137, CR2-258, CR2-259, CR2-326, CR2-331, CR2-361, CR2-402 |
| `k-ended` | 50 | every key once at the level ended | CR2-271 |
| `k-epic` | 50 | every key once at the level epic | CR2-068, CR2-352 |
| `k-explorer` | 50 | every key once at the level explorer | CR2-121, CR2-203, CR2-271, CR2-355 |
| `k-filter` | 50 | every key once at the level filter | - |
| `k-help` | 50 | every key once at the level help | CR2-401 |
| `k-menu` | 50 | every key once at the level menu | CR2-356 |
| `k-more` | 86 | the edge of a list, folding, Home and End | CR2-004, CR2-008, CR2-026, CR2-042, CR2-068, CR2-093, CR2-120, CR2-121, CR2-122, CR2-129, CR2-138, CR2-182, CR2-195, CR2-196, CR2-205, CR2-219, CR2-271, CR2-315, CR2-318, CR2-319, CR2-320, CR2-329, CR2-330, CR2-352, CR2-403 |
| `k-overview120` | 50 | every key once at the level overview120 | CR2-004, CR2-067, CR2-068, CR2-081, CR2-271 |
| `k-overview80` | 50 | every key once at the level overview80 | CR2-068, CR2-081, CR2-271 |
| `k-plan` | 50 | every key once at the level plan | CR2-068, CR2-121, CR2-271, CR2-351 |
| `k-project-plans` | 50 | every key once at the level project-plans | CR2-356 |
| `k-reports` | 50 | every key once at the level reports | - |
| `k-size` | 98 | the second round: resizes with their controls, a slow answer, decisions from the overview, the plans of a project key by key, the whole setup | CR2-026, CR2-033, CR2-093, CR2-139, CR2-327, CR2-345, CR2-355 |
| `k-system` | 50 | every key once at the level system | CR2-203 |
| `o-old` | 19 | old findings no other row shows | CR2-122, CR2-281, CR2-282 |
| `p-pipe` | 75 | the output in a pipe | CR2-218, CR2-306, CR2-353 |
| `t-tasks` | 60 | the tasks, start to end | CR2-004, CR2-008, CR2-067, CR2-129, CR2-131, CR2-219, CR2-227 |
| `u-change` | 51 | events, a lost runtime, a resize, Ctrl+C and Ctrl+D | CR2-042, CR2-094, CR2-095, CR2-096, CR2-097, CR2-138, CR2-259, CR2-328, CR2-345 |
| `x-content` | 28 | long, many, none, wide characters, pasted text | CR2-073, CR2-172, CR2-204, CR2-334, CR2-335, CR2-363, CR2-373 |

## What the design and the use cases promise

Every screen, state and message the documents describe, with the row that shows it. `row`: shown, in the rows named. `limit`: the mock or the capture harness cannot bring the client into this state, or the entry describes no screen; the reason says which. `not shown`: the client has no such thing; the finding is named. `web-only`: the document gives it to the web app alone.

### The design of the terminal client

837 entries: 756 `row`, 44 `limit`, 37 `not shown`.

| What the design shows | Where | Verdict | Rows, or the reason |
|---|---|---|---|
| the same verbs at the shell and at the prompt | terminal-client/01-commands.adoc, Command Model | row | S49, S09 |
| every verb, grouped, one line each | terminal-client/01-commands.adoc, The Verbs | row | V-ROOT~help, S53 |
| the help of the console | terminal-client/01-commands.adoc, The Verbs | row | S09 |
| help of one verb with its options | terminal-client/01-commands.adoc, The Verbs | row | N41, V-plan~help |
| an unknown verb, with the nearest ones | terminal-client/01-commands.adoc, The Verbs | row | V-ROOT~wrong, V-ROOT~mistyped, S10 |
| the bare program opens the console | terminal-client/01-commands.adoc, The Verbs | row | S01 |
| one hit opens, several are offered, none is said | terminal-client/01-commands.adoc, The Verbs | row | V-find~number, V-find~good, V-find~none |
| the project configuration checked | terminal-client/01-commands.adoc, The Verbs | row | V-config-check~good |
| a value changed in another client meanwhile | terminal-client/01-commands.adoc, The Verbs | row | M-onboarding-settings.conflict |
| the shell completion script printed | terminal-client/01-commands.adoc, The Verbs | row | V-completion~bash, V-completion~zsh |
| a key owned by an aspect, refused with its command | terminal-client/01-commands.adoc, The Verbs | row | D001 |
| work refused until the machine is set up | terminal-client/01-commands.adoc, The Verbs | row | D002 |
| the timeline of a plan, printed | terminal-client/01-commands.adoc, The Verbs | not shown | CR2-115: the verb tree promises `plan timeline`; it is not registered (V-plan-timeline shows the refusal) |
| the kit of skills and MCP servers | terminal-client/01-commands.adoc, The Verbs | not shown | CR2-332: no verb `kit` in the verb list; the document itself calls it open |
| waive, decline, unwaive, waivers, grant-access and further open verbs | terminal-client/01-commands.adoc, The Verbs | not shown | CR2-332: not registered; the document lists them as open (also decision-log export, discharge-owed, drop-capture, quality-report, audit verify, profile, epic-worktree) |
| the representation as JSON | terminal-client/01-commands.adoc, Machine-Readable Output | row | V-status~json, V-plan~json, p-status-json |
| a refusal as JSON on the error output | terminal-client/01-commands.adoc, Machine-Readable Output | row | p-plan-nope-json |
| JSON lines while following | terminal-client/01-commands.adoc, Machine-Readable Output | row | D003 |
| the runtime not running, as JSON | terminal-client/01-commands.adoc, Machine-Readable Output | row | D004 |
| verbs stay English, texts follow the language | terminal-client/01-commands.adoc, One Surface in Every Language | row | S53, S09 (variant 80-de) |
| a value given as an option, applied directly | terminal-client/01-commands.adoc, A Direct Verb Runs a Sub-Workflow | row | V-config-language~set, V-config-plan-defaults~set |
| what is printed with a non-zero exit code | terminal-client/01-commands.adoc, Exit Codes | row | V-ROOT~wrong, S45, S48 |
| the aspects of the machine, printed | terminal-client/02-levels.adoc, Levels | row | V-config-show~good |
| an aspect that a project cannot set, refused | terminal-client/02-levels.adoc, Machine, Project, Plan | row | D005 |
| one project addressed | terminal-client/02-levels.adoc, Addressing a Level | row | V-config-set~project |
| which project, asked with a list | terminal-client/02-levels.adoc, Addressing a Level | row | D006 |
| which plan, asked with a list | terminal-client/02-levels.adoc, Addressing a Level | row | D007 |
| an unknown project or plan | terminal-client/02-levels.adoc, Addressing a Level | row | V-plans~wrong, S45 |
| each value of a project with its origin | terminal-client/02-levels.adoc, Where a Value Comes From | row | D008 |
| each value of a plan with its origin | terminal-client/02-levels.adoc, Where a Value Comes From | row | D009 |
| the roles of one plan | terminal-client/02-levels.adoc, A Plan's Own Values | row | U042 |
| the settings of a running plan | terminal-client/02-levels.adoc, A Plan's Own Values | row | S36, V-plan-settings~set |
| a dialogue as printed states, one after another | terminal-client/03-dialogues.adoc, Dialogues | row | T1-guided |
| step line, facts, prompt line | terminal-client/03-dialogues.adoc, The Frame of a State | row | S39 |
| a refusal above the repeated prompt line | terminal-client/03-dialogues.adoc, The Frame of a State | row | N51 |
| numbers choose, letters act | terminal-client/03-dialogues.adoc, Links as Keys and Numbers | row | S28, S35 |
| a key which is not offered | terminal-client/03-dialogues.adoc, Links as Keys and Numbers | row | N51, d-decision-unknown |
| b goes back | terminal-client/03-dialogues.adoc, Links as Keys and Numbers | row | d-decision-parts-b |
| q leaves a dialogue | terminal-client/03-dialogues.adoc, Links as Keys and Numbers | row | d-decision-q, d-start-q |
| `!` opens what waits, then returns to the dialogue | terminal-client/03-dialogues.adoc, Links as Keys and Numbers | not shown | open in the design itself: the document (and 04-console#during-dialogue) calls it an open item, not built |
| the preselected answer, marked, taken with Enter | terminal-client/03-dialogues.adoc, Preselection on Enter | row | S28, N52 |
| no preselection: Enter alone is refused | terminal-client/03-dialogues.adoc, Preselection on Enter | row | d-waiver-enter, N55 |
| the explanation of a state | terminal-client/03-dialogues.adoc, The Explanation on ? | row | N47, d-machine-settings-help |
| the explanation of one numbered line | terminal-client/03-dialogues.adoc, The Explanation on ? | row | D010 |
| a consent: what, where, never, tokens | terminal-client/03-dialogues.adoc, Consent | row | M-onboarding-harness.consent |
| Enter on a consent asks for a letter | terminal-client/03-dialogues.adoc, Consent | row | D011 |
| a declined consent: nothing was done | terminal-client/03-dialogues.adoc, Consent | row | D012 |
| a remembered consent, said in one line | terminal-client/03-dialogues.adoc, Consent | row | V-config-harnesses~good, M-fully-onboarded-harness.reconfigure-consent |
| a check list: passed, failed, what to do | terminal-client/03-dialogues.adoc, Check Lists | row | M-onboarding-harness.blocked, M-onboarding-github.check |
| a check that still runs | terminal-client/03-dialogues.adoc, Check Lists | row | M-onboarding-harness.probe |
| a wait with time and tokens | terminal-client/03-dialogues.adoc, Waiting, Progress, and a Model at Work | row | M-onboarding-harness.scan |
| a model at work, may be left | terminal-client/03-dialogues.adoc, Waiting, Progress, and a Model at Work | row | M-onboarding-catalogue.advise, M-onboarding-roles.propose |
| a wait that moved elsewhere or was cancelled | terminal-client/03-dialogues.adoc, Waiting, Progress, and a Model at Work | row | M-onboarding-wait.check, M-onboarding-wait.moved, M-onboarding-wait.cancelled |
| left, nothing sent; Enter continues the setup | terminal-client/03-dialogues.adoc, Interruption and Resume | row | D013 |
| Ctrl+C in a step: left, how to continue | terminal-client/03-dialogues.adoc, Interruption and Resume | row | u-ctrl-c-onboarding-step |
| what, why, what to do | terminal-client/03-dialogues.adoc, Refusals and Errors | row | S45, S46 |
| the runtime lost during a dialogue | terminal-client/03-dialogues.adoc, Refusals and Errors | row | u-lose-dialogue |
| a refusal at the prompt | terminal-client/03-dialogues.adoc, Refusals and Errors | row | u-refused-console |
| an input this release does not know | terminal-client/03-dialogues.adoc, Refusals and Errors | limit | mock: no state serves an unknown input type (scenarios/*.json) |
| stopped at the first choice, the option named | terminal-client/03-dialogues.adoc, Without Prompts | row | D014 |
| an act stopped by --no-input | terminal-client/03-dialogues.adoc, Without Prompts | row | V-plan-pause~no-input, V-answer~no-input |
| a secret typed without an echo | terminal-client/03-dialogues.adoc, The Terminal Itself | row | M-onboarding-providers.credentials, V-credentials-set~good |
| an empty secret refused | terminal-client/03-dialogues.adoc, The Terminal Itself | row | D015 |
| signs and words without colour, in ASCII, dumb | terminal-client/03-dialogues.adoc, The Terminal Itself | row | S28 (variants 80-en-nocolor, 80-en-ascii, 80-en-dumb) |
| the frame at 60 columns | terminal-client/03-dialogues.adoc, The Terminal Itself | row | S28 (variant 60-en), u-resize-dialogue |
| a text of several lines, pasted | terminal-client/03-dialogues.adoc, The Terminal Itself | row | x-paste |
| a way in copied, the text printed first | terminal-client/03-dialogues.adoc, The Terminal Itself | row | U003 |
| the terminal in German | terminal-client/03-dialogues.adoc, Language of the Terminal | row | S39 (variants 80-de, 120-de) |
| the greeting with runtime and web app | terminal-client/04-console.adoc, The Console | row | S01 |
| the prompt with the count of what waits | terminal-client/04-console.adoc, The Prompt | row | S01, N35 |
| the prompt while the runtime is lost | terminal-client/04-console.adoc, The Prompt | row | S12, u-lose-prompt |
| the empty prompt and Enter | terminal-client/04-console.adoc, The Prompt | row | N33 |
| the prompt while the runtime stops | terminal-client/04-console.adoc, The Prompt | row | D016 |
| the prompt while an upgrade runs | terminal-client/04-console.adoc, The Prompt | row | D017 |
| the greeting with nothing to do | terminal-client/04-console.adoc, The Prompt | row | D018 |
| a decision pushed above the prompt | terminal-client/04-console.adoc, What the Runtime Pushes | row | S02 |
| a notice while a line is typed | terminal-client/04-console.adoc, What the Runtime Pushes | row | u-notice-typing |
| several notices at once | terminal-client/04-console.adoc, What the Runtime Pushes | row | N43 |
| the notice of a held plan | terminal-client/04-console.adoc, What the Runtime Pushes | row | D019 |
| the notice of a stalled plan | terminal-client/04-console.adoc, What the Runtime Pushes | row | D020 |
| the notice of a failed landing | terminal-client/04-console.adoc, What the Runtime Pushes | row | D021 |
| the notice of an integrity hold | terminal-client/04-console.adoc, What the Runtime Pushes | row | D022 |
| the notice of a condition that needs a fix | terminal-client/04-console.adoc, What the Runtime Pushes | row | D023 |
| the notice of new findings of an epic | terminal-client/04-console.adoc, What the Runtime Pushes | row | D024 |
| the notice of a setup that needs something | terminal-client/04-console.adoc, What the Runtime Pushes | row | D025 |
| the notice of a plan waiting for the operator | terminal-client/04-console.adoc, What the Runtime Pushes | row | D026 |
| notices: a token to renew, a due cleanup | terminal-client/04-console.adoc, What the Runtime Pushes | row | D027 |
| the notice of a waiver request | terminal-client/04-console.adoc, What the Runtime Pushes | row | D028 |
| the notice of a new report | terminal-client/04-console.adoc, What the Runtime Pushes | row | U011 |
| the notice of a browser that was paired | terminal-client/04-console.adoc, What the Runtime Pushes | row | D029 |
| a setup without a project id, by its entry | terminal-client/04-console.adoc, Addressing a Being-Added Project | row | D030 |
| Enter at the prompt with an open project setup | terminal-client/04-console.adoc, Addressing a Being-Added Project | row | D031 |
| the open questions listed | terminal-client/04-console.adoc, Answering a Question | row | V-questions~good |
| an answer by the number of a list | terminal-client/04-console.adoc, Answering a Question | row | N37, T2-needs |
| a number without a list | terminal-client/04-console.adoc, Answering a Question | row | N38 |
| an answer in one command | terminal-client/04-console.adoc, Answering a Question | row | V-answer~direct |
| a notice held back until the dialogue ends | terminal-client/04-console.adoc, A Question During a Dialogue | row | u-notice-console-dialogue, u-notice-dialogue |
| five notices shown, the rest counted | terminal-client/04-console.adoc, A Question During a Dialogue | row | walk s-many-notices |
| an answer given in the web app | terminal-client/04-console.adoc, Answered Elsewhere | row | N44 |
| the open question answered elsewhere | terminal-client/04-console.adoc, Answered Elsewhere | row | u-answered-in-dialogue |
| connection lost, reconnecting | terminal-client/04-console.adoc, Connection | row | u-lose-prompt, S12 |
| reconnected, with what waits and runs | terminal-client/04-console.adoc, Connection | limit | harness: a runtime that was stopped cannot be started again at the same address; the return of the event stream alone was seen in a view (u-lose-stream) |
| a view from the prompt, then the prompt again | terminal-client/04-console.adoc, The Full-Screen Hand-Off | row | T3-runs |
| a dialogue opened out of the view | terminal-client/04-console.adoc, A Dialogue out of the Full-Screen View | row | T4-from-overview, T7-from-view |
| Ctrl+C at the prompt | terminal-client/04-console.adoc, Keys of the Console | row | N34, u-ctrl-c-prompt-typed |
| Ctrl+D at the prompt | terminal-client/04-console.adoc, Keys of the Console | row | u-ctrl-d-prompt-typed |
| arrow up, Ctrl+R | terminal-client/04-console.adoc, Keys of the Console | row | h-history, S11 |
| completion of verbs, options, ids | terminal-client/04-console.adoc, Keys of the Console | row | S03, S04, S05, S06, S07, S08 |
| the find field and its result | terminal-client/04-console.adoc, Keys of the Console | row | N39, N40 |
| the find field left empty | terminal-client/04-console.adoc, Keys of the Console | row | D032 |
| `!` at the prompt | terminal-client/04-console.adoc, Keys of the Console | row | N36 |
| the prompt again after a dialogue | terminal-client/04-console.adoc, Decision: Terminal Raw-Mode Switch and Reader-Ready Condition | row | T13-cleanup |
| the notification of the terminal and the bell | terminal-client/04-console.adoc, Notifications | limit | picture: an escape sequence (OSC 9, BEL); only the raw stream of S02 holds it |
| control sequences in a path made harmless | terminal-client/04-console.adoc, Output Safety | row | N17 |
| a pushed decision with control sequences | terminal-client/04-console.adoc, Output Safety | row | D033 |
| an act refused for a coding agent | terminal-client/04-console.adoc, The Operator Checks | row | S47 |
| a long line at the prompt | terminal-client/04-console.adoc, Line Editor | row | N65, x-long-line |
| the prompt of a dumb terminal | terminal-client/04-console.adoc, Line Editor | row | c-dumb, S01 (variant 80-en-dumb) |
| a pasted block with several lines | terminal-client/04-console.adoc, Line Editor | row | x-paste-prompt |
| the texts of notices and prompt | terminal-client/04-console.adoc, Texts of the Console | row | S02, N44, S12 |
| the entry and the console | terminal-client/05-transcripts-entry.adoc, Transcripts | row | S01 |
| the entry of an onboarded machine | terminal-client/05-transcripts-entry.adoc, The Entry pm-operator | row | S01, M-onboarding-entry.ready |
| runtime, web access, pairing code | terminal-client/05-transcripts-entry.adoc, Onboarded, on the Desktop | row | N45, M-onboarding-entry.web-app |
| a browser was opened with a code | terminal-client/05-transcripts-entry.adoc, Onboarded, on the Desktop | limit | harness: every capture ran with the opening of a browser switched off |
| a browser is paired | terminal-client/05-transcripts-entry.adoc, Onboarded, on the Desktop | row | M-onboarding-entry.paired, M-onboarding-entry.paired-browser |
| the ways in over SSH | terminal-client/05-transcripts-entry.adoc, Onboarded, over SSH | row | U002, M-onboarding-entry.ssh-session |
| the URL and the ssh command copied | terminal-client/05-transcripts-entry.adoc, Onboarded, over SSH | row | U003 |
| a new code with a label and its QR | terminal-client/05-transcripts-entry.adoc, Onboarded, over SSH | row | V-web-pair~good, N45 |
| the QR code again | terminal-client/05-transcripts-entry.adoc, Onboarded, over SSH | row | D034 |
| a code that expired, said by web qr | terminal-client/05-transcripts-entry.adoc, Onboarded, over SSH | limit | harness: a code lives 10 minutes and the clock cannot be moved |
| open to the network: what it means | terminal-client/05-transcripts-entry.adoc, Another Device | row | V-web-enable~lan |
| Enter keeps it on this machine | terminal-client/05-transcripts-entry.adoc, Another Device | row | D035 |
| network open: URL, QR, code, fingerprint | terminal-client/05-transcripts-entry.adoc, Another Device | row | D036 |
| the port is in use | terminal-client/05-transcripts-entry.adoc, Another Device | row | M-onboarding-entry.lan-conflict |
| not set up yet: here or in the web app | terminal-client/05-transcripts-entry.adoc, Not Fully Onboarded | row | M-onboarding-entry.unonboarded |
| set up in the web app: the ways in | terminal-client/05-transcripts-entry.adoc, Not Fully Onboarded | row | D037 |
| the entry question explained | terminal-client/05-transcripts-entry.adoc, Not Fully Onboarded | row | D038 |
| set up in part: go on at a step | terminal-client/05-transcripts-entry.adoc, Not Fully Onboarded | row | M-onboarding-entry.onboarding |
| the console at work | terminal-client/05-transcripts-entry.adoc, The Console at Work | row | S01 |
| a question while a line is typed | terminal-client/05-transcripts-entry.adoc, A Question While the Operator Types | row | u-notice-typing |
| the held notice after the dialogue | terminal-client/05-transcripts-entry.adoc, A Question During a Dialogue | row | u-notice-console-dialogue |
| waiver, epic question, restart; then the list | terminal-client/05-transcripts-entry.adoc, Other Things That Wait | row | V-questions~good, N43 (single notices: D019 to D028) |
| answered on another device | terminal-client/05-transcripts-entry.adoc, Answered on Another Device | row | u-answered-in-dialogue, N44 |
| the runtime restarts under the console | terminal-client/05-transcripts-entry.adoc, The Runtime Restarts | row | u-lose-prompt, T12-system |
| exit with questions open | terminal-client/05-transcripts-entry.adoc, Leaving with Open Questions | row | N35 |
| the second exit leaves | terminal-client/05-transcripts-entry.adoc, Leaving with Open Questions | row | D039 |
| the onboarding from start to end | terminal-client/05-transcripts-entry.adoc, The Onboarding | row | T1-guided, T1-automatic |
| the one consent of the automatic run | terminal-client/05-transcripts-entry.adoc, Automatic | row | M-onboarding-auto.consent |
| the automatic run declined | terminal-client/05-transcripts-entry.adoc, Automatic | row | D040 |
| `?` lists every action of the consent | terminal-client/05-transcripts-entry.adoc, Automatic | row | D041 |
| the steps ticked off one after another | terminal-client/05-transcripts-entry.adoc, Automatic | row | M-onboarding-auto.scan, T1-automatic |
| the automatic run by one command | terminal-client/05-transcripts-entry.adoc, Automatic | row | D042 |
| everything is decided, each step changeable | terminal-client/05-transcripts-entry.adoc, Automatic | row | M-onboarding-auto.result |
| automatic or step by step | terminal-client/05-transcripts-entry.adoc, Guided | row | S38 |
| the interface and the model language | terminal-client/06-transcripts-steps-1-3.adoc, Language | row | S39, M-onboarding-language.choose |
| step 2, harnesses | terminal-client/06-transcripts-steps-1-3.adoc, Harnesses | row | M-onboarding-harness.choose |
| look for harnesses? | terminal-client/06-transcripts-steps-1-3.adoc, Consent and Scan | row | M-onboarding-harness.consent |
| looking for harnesses | terminal-client/06-transcripts-steps-1-3.adoc, Consent and Scan | row | M-onboarding-harness.scan |
| no harness found | terminal-client/06-transcripts-steps-1-3.adoc, None Found | row | M-onboarding-harness.none |
| fetch the icons of the harnesses? | terminal-client/06-transcripts-steps-1-3.adoc, Icons | limit | mock: no harness.icons-consent and no harness.fetch-icons state (onboarding.json) |
| the harnesses found, chosen by number | terminal-client/06-transcripts-steps-1-3.adoc, Choose | row | M-onboarding-harness.choose |
| a program that is no known harness | terminal-client/06-transcripts-steps-1-3.adoc, Choose | row | M-onboarding-harness.unknown |
| another harness set as the default | terminal-client/06-transcripts-steps-1-3.adoc, Choose | row | D043 |
| a login check that costs tokens | terminal-client/06-transcripts-steps-1-3.adoc, Check | row | M-onboarding-harness.probe-consent |
| the checks of each harness | terminal-client/06-transcripts-steps-1-3.adoc, Check | row | M-onboarding-harness.probe |
| a harness without a login | terminal-client/06-transcripts-steps-1-3.adoc, Check | row | M-onboarding-harness.not-logged-in, M-onboarding-harness.blocked |
| the check failed for one, for all | terminal-client/06-transcripts-steps-1-3.adoc, Check | row | M-onboarding-harness.probe-failed, M-onboarding-harness.all-failed |
| what a harness reports of its tokens | terminal-client/06-transcripts-steps-1-3.adoc, Check | row | M-onboarding-harness.tokens-complete, M-onboarding-harness.tokens-partial, M-onboarding-harness.tokens-not-reported |
| enrol these harnesses? | terminal-client/06-transcripts-steps-1-3.adoc, Confirm and Enrol | row | M-onboarding-harness.confirm |
| the harnesses being enrolled | terminal-client/06-transcripts-steps-1-3.adoc, Confirm and Enrol | row | M-onboarding-harness.enrol |
| a harness that is not listed, described | terminal-client/06-transcripts-steps-1-3.adoc, Add a Harness That Is Not Listed | row | M-onboarding-harness.add |
| the consent to run it | terminal-client/06-transcripts-steps-1-3.adoc, Add a Harness That Is Not Listed | row | M-onboarding-harness.add-consent |
| its profile verified | terminal-client/06-transcripts-steps-1-3.adoc, Add a Harness That Is Not Listed | row | M-onboarding-harness.verify-profile |
| the profile confirmed and installed | terminal-client/06-transcripts-steps-1-3.adoc, Add a Harness That Is Not Listed | row | M-onboarding-harness.add-confirm, M-onboarding-harness.install-profile |
| ask the harnesses for their models? | terminal-client/06-transcripts-steps-1-3.adoc, Models | row | M-onboarding-catalogue.consent |
| the models of each harness | terminal-client/06-transcripts-steps-1-3.adoc, Models | row | M-onboarding-catalogue.models |
| the steward advises | terminal-client/06-transcripts-steps-1-3.adoc, Models | row | M-onboarding-catalogue.advise |
| the models chosen and recorded | terminal-client/06-transcripts-steps-1-3.adoc, Models | row | M-onboarding-catalogue.select, M-onboarding-catalogue.record |
| one model toggled in the list | terminal-client/06-transcripts-steps-1-3.adoc, Models | row | D044 |
| step 4, roles | terminal-client/07-transcripts-steps-4-7.adoc, Roles | row | M-onboarding-roles.review |
| the default assignment by harness and model | terminal-client/07-transcripts-steps-4-7.adoc, The Overview | row | M-onboarding-roles.review, S43 |
| the assignment validated | terminal-client/07-transcripts-steps-4-7.adoc, The Overview | row | M-onboarding-roles.validate |
| the roles in a table, chosen by number | terminal-client/07-transcripts-steps-4-7.adoc, Adjust Roles | row | D045 |
| harness, model and effort of one role | terminal-client/07-transcripts-steps-4-7.adoc, Adjust Roles | row | D046 |
| ask the steward for a proposal? | terminal-client/07-transcripts-steps-4-7.adoc, Ask the Steward | row | M-onboarding-roles.consent |
| the steward proposes | terminal-client/07-transcripts-steps-4-7.adoc, Ask the Steward | row | M-onboarding-roles.propose |
| the speech role | terminal-client/07-transcripts-steps-4-7.adoc, The Speech Role | row | M-onboarding-roles.speech, M-fully-onboarded-roles.speech |
| its consent, its check, written | terminal-client/07-transcripts-steps-4-7.adoc, The Speech Role | row | M-onboarding-roles.speech-consent, M-onboarding-roles.speech-check, M-onboarding-roles.speech-write |
| step 5, credentials | terminal-client/07-transcripts-steps-4-7.adoc, Credentials | row | M-onboarding-store.choose |
| where the tokens are kept | terminal-client/07-transcripts-steps-4-7.adoc, Choose | row | M-onboarding-store.choose |
| the consent and the test entry | terminal-client/07-transcripts-steps-4-7.adoc, Choose | row | M-onboarding-store.consent, M-onboarding-store.check, M-onboarding-store.record |
| the store is not available now | terminal-client/07-transcripts-steps-4-7.adoc, Not Available Now | limit | mock: no store.unavailable state (onboarding.json) |
| the tokens moved to another store | terminal-client/07-transcripts-steps-4-7.adoc, A Later Change Moves the Tokens | limit | mock: no store.confirm-move and no store.move state (onboarding.json, fully-onboarded.json) |
| step 6, providers | terminal-client/07-transcripts-steps-4-7.adoc, Providers | row | M-onboarding-providers.select |
| look for tools and tokens? | terminal-client/07-transcripts-steps-4-7.adoc, Consent, Scan, Select | row | M-onboarding-providers.consent |
| the providers of this machine | terminal-client/07-transcripts-steps-4-7.adoc, Consent, Scan, Select | row | M-onboarding-providers.select |
| a token asked, not shown | terminal-client/07-transcripts-steps-4-7.adoc, A Missing Token | row | M-onboarding-providers.credentials |
| a token typed: store and check it? | terminal-client/07-transcripts-steps-4-7.adoc, A Missing Token | row | D047 |
| the providers checked with their tokens | terminal-client/07-transcripts-steps-4-7.adoc, Check | row | M-onboarding-providers.verify-consent, M-onboarding-providers.verify, M-onboarding-github.check |
| one provider not ready | terminal-client/07-transcripts-steps-4-7.adoc, Check | row | M-onboarding-providers.failed |
| the providers recorded | terminal-client/07-transcripts-steps-4-7.adoc, Check | row | M-onboarding-providers.record |
| landing, method, asking | terminal-client/07-transcripts-steps-4-7.adoc, Plans | row | M-onboarding-defaults.review |
| the plan defaults validated and recorded | terminal-client/07-transcripts-steps-4-7.adoc, Plans | row | M-onboarding-defaults.validate, M-onboarding-defaults.record |
| the summary, then the machine is ready | terminal-client/07-transcripts-steps-4-7.adoc, Done | row | M-onboarding-onboard.summary, M-onboarding-onboard.completed |
| later changes from the machine settings | terminal-client/08-transcripts-later.adoc, Later Changes and Scripts | row | S42 |
| a value given as an option | terminal-client/08-transcripts-later.adoc, Arguments as Answers | row | V-config-plan-defaults~set |
| the first open choice named | terminal-client/08-transcripts-later.adoc, Stopped at a Choice | row | p-config-models-no-input |
| the harnesses again, with what is new | terminal-client/08-transcripts-later.adoc, Harnesses Again | row | V-config-harnesses~good, M-fully-onboarded-harness.reconfigure |
| a harness in use cannot be removed | terminal-client/08-transcripts-later.adoc, Harnesses Again | row | D048 |
| the model language of one project | terminal-client/08-transcripts-later.adoc, On a Project | row | D049 |
| the roles of one project, from the machine | terminal-client/08-transcripts-later.adoc, A Project's Own Roles | row | D050 |
| aspects, tokens, consents, devices, cleanup | terminal-client/08-transcripts-later.adoc, The Machine Settings | row | S42 |
| settings with aspects this machine lacks | terminal-client/08-transcripts-later.adoc, The Machine Settings | row | M-fully-onboarded-settings.reduced-aspects |
| an aspect opened by its number | terminal-client/08-transcripts-later.adoc, The Machine Settings | row | T11-machine |
| the remembered consents | terminal-client/08-transcripts-later.adoc, The Remembered Consents | row | V-config-consents~good, M-onboarding-settings.withdraw |
| one consent chosen: withdraw it? | terminal-client/08-transcripts-later.adoc, The Remembered Consents | row | D051 |
| a consent withdrawn | terminal-client/08-transcripts-later.adoc, The Remembered Consents | row | V-config-consents~withdraw |
| copy, move or ask each time | terminal-client/08-transcripts-later.adoc, The Documents Mode | row | V-config-documents~good, M-onboarding-settings.documents-mode |
| a new token for an entry | terminal-client/08-transcripts-later.adoc, A Token Rotated or Replaced | row | V-credentials-rotate~good |
| the new token stored, its providers checked | terminal-client/08-transcripts-later.adoc, A Token Rotated or Replaced | row | D052 |
| the providers checked again | terminal-client/08-transcripts-later.adoc, Providers Checked Again | row | V-config-providers~set, M-onboarding-settings.verify-providers, M-onboarding-providers.verified |
| the paired devices | terminal-client/08-transcripts-later.adoc, Paired Devices | row | V-web-devices~good |
| one renamed; one to revoke | terminal-client/08-transcripts-later.adoc, Paired Devices | row | V-web-devices~rename, V-web-devices~revoke |
| the revoke confirmed | terminal-client/08-transcripts-later.adoc, Paired Devices | row | D053 |
| all others revoked; the listener off | terminal-client/08-transcripts-later.adoc, Paired Devices | row | V-web-devices~others, V-web-devices~listener-off |
| every device to revoke | terminal-client/08-transcripts-later.adoc, Paired Devices | row | D054 |
| every onboarding state | terminal-client/08-transcripts-later.adoc, Every State and Its Transcript | row | M-onboarding-* (97 rows) |
| the texts shown to the operator | terminal-client/09-texts-common.adoc, Texts | row | T1-guided |
| Enter, back, leave, yes, no | terminal-client/09-texts-common.adoc, common: Shared by Every Flow | row | S28, M-onboarding-harness.consent |
| the texts of the onboarding | terminal-client/09-texts-common.adoc, onboard: The Onboarding | row | T1-guided |
| step line, start, mode, done | terminal-client/09-texts-common.adoc, Frame, Start, Mode, Done | row | S38, M-onboarding-onboard.completed |
| the texts of the automatic run | terminal-client/09-texts-common.adoc, Automatic Run | row | M-onboarding-auto.consent, M-onboarding-auto.result |
| why the full-screen view does not open | terminal-client/09-texts-common.adoc, operator: Full-Screen Availability | row | S13 (variant 80-en-dumb), p-plans |
| the texts of step 1 | terminal-client/10-texts-steps-1-2.adoc, Language | row | S39 |
| the texts of step 2 | terminal-client/10-texts-steps-1-2.adoc, Harnesses | row | M-onboarding-harness.choose, M-onboarding-harness.blocked |
| the texts of step 3 | terminal-client/11-texts-steps-3-5.adoc, Models | row | M-onboarding-catalogue.select |
| the texts of step 4 | terminal-client/11-texts-steps-3-5.adoc, Roles | row | M-onboarding-roles.review |
| the texts of step 5 | terminal-client/11-texts-steps-3-5.adoc, Credentials | row | M-onboarding-store.choose |
| the texts of step 6 | terminal-client/12-texts-steps-6-7.adoc, Providers | row | M-onboarding-providers.failed |
| the texts of step 7 | terminal-client/12-texts-steps-6-7.adoc, Plans | row | M-onboarding-defaults.review |
| texts only the terminal has | terminal-client/13-texts-operator.adoc, operator: Only the Terminal | row | S01 |
| not offered, no explanation, left | terminal-client/13-texts-operator.adoc, The Dialogue | row | N51, d-chat-help, u-ctrl-c-onboarding-step |
| the keys on the prompt line | terminal-client/13-texts-operator.adoc, Keys | row | S28, S35 |
| the texts of the entry | terminal-client/13-texts-operator.adoc, The Entry | row | S01, M-onboarding-entry.unonboarded |
| the decisions that wait | terminal-client/14-transcripts-decisions.adoc, Decisions | row | V-questions~good |
| one question, votes, a recommendation | terminal-client/14-transcripts-decisions.adoc, Reversible, a Clear Majority | row | S28 |
| the evidence on `?` | terminal-client/14-transcripts-decisions.adoc, Reversible, a Clear Majority | row | N47 |
| the reasons for one option (`?2`) | terminal-client/14-transcripts-decisions.adoc, Reversible, a Clear Majority | row | D055 |
| the answer recorded | terminal-client/14-transcripts-decisions.adoc, Reversible, a Clear Majority | row | N52 |
| cannot be undone, the recommendation hidden | terminal-client/14-transcripts-decisions.adoc, Not Reversible | row | S30 |
| the recommendation shown on request | terminal-client/14-transcripts-decisions.adoc, Not Reversible | row | N48 |
| the confirmation before it is sent | terminal-client/14-transcripts-decisions.adoc, Not Reversible | row | D056 |
| part by part | terminal-client/14-transcripts-decisions.adoc, In Parts | row | S29, N49 |
| every part read back, then sent | terminal-client/14-transcripts-decisions.adoc, In Parts | row | T5-parts |
| a direct answer to a decision in parts | terminal-client/14-transcripts-decisions.adoc, In Parts | row | D057 |
| own words, as the runtime understood them | terminal-client/14-transcripts-decisions.adoc, In Own Words | row | N50 |
| the runtime asks back | terminal-client/14-transcripts-decisions.adoc, In Own Words | limit | mock: nothing serves a clarify answer |
| a question without votes | terminal-client/14-transcripts-decisions.adoc, Not Voted On, and a Note | row | N55 |
| a note added to the answer | terminal-client/14-transcripts-decisions.adoc, Not Voted On, and a Note | row | U008 |
| left for later | terminal-client/14-transcripts-decisions.adoc, Later, None Fits, Changed | row | N54 |
| none of the options fits | terminal-client/14-transcripts-decisions.adoc, Later, None Fits, Changed | row | U007 |
| none fits: the reason given and sent | terminal-client/14-transcripts-decisions.adoc, Later, None Fits, Changed | row | D058 |
| the question changed while it was open | terminal-client/14-transcripts-decisions.adoc, Later, None Fits, Changed | row | walk s-withdrawn |
| a chat before the answer | terminal-client/14-transcripts-decisions.adoc, A Chat Before Answering | row | S32 |
| a question of a project setup | terminal-client/14-transcripts-decisions.adoc, A Question of a Project's Setup | row | N57 |
| a waiver request with gate and reason | terminal-client/14-transcripts-decisions.adoc, A Waiver Request | row | S31 |
| the reason for waiving | terminal-client/14-transcripts-decisions.adoc, A Waiver Request | row | N53 |
| Enter alone waives nothing | terminal-client/14-transcripts-decisions.adoc, A Waiver Request | row | d-waiver-enter |
| a waiver declined | terminal-client/14-transcripts-decisions.adoc, A Waiver Request | row | U009 |
| the waiver confirmed and recorded | terminal-client/14-transcripts-decisions.adoc, A Waiver Request | row | D059 |
| the texts of these transcripts | terminal-client/14-transcripts-decisions.adoc, The Texts of These Transcripts | row | S28, S30, S31 |
| the decision texts of the console | terminal-client/14-transcripts-decisions.adoc, Texts: Decisions in the Console | row | V-questions~good, N52 |
| the view, and the tree printed | terminal-client/15-overview.adoc, Two Ways | row | S13, S49 |
| the full-screen overview | terminal-client/15-overview.adoc, The Full-Screen View | row | S13 |
| needs band, running work, brand, footer | terminal-client/15-overview.adoc, Layout | row | S13 |
| a group of what waits, unfolded | terminal-client/15-overview.adoc, Layout | row | N01 |
| the second band selected | terminal-client/15-overview.adoc, Layout | row | N02 |
| nothing runs, nothing waits | terminal-client/15-overview.adoc, Layout | row | S19 |
| only a project setup runs | terminal-client/15-overview.adoc, Layout | row | M-running-work-overview.setup-only |
| a list of several pages | terminal-client/15-overview.adoc, Layout | row | N11, M-running-work-work.long-list |
| place and counters in the brand line | terminal-client/15-overview.adoc, The Brand Line | row | S13, S18 |
| state, mark, title, details in columns | terminal-client/15-overview.adoc, One Column Grid for Rows | row | S13, N12 |
| a pausing plan in the overview | terminal-client/15-overview.adoc, One Column Grid for Rows | limit | mock: the plan that is pausing stands in no band of the overview; D060 shows the paused ones |
| one project, by plan | terminal-client/15-overview.adoc, A Project | row | N25, N10 |
| one project, by epic | terminal-client/15-overview.adoc, A Project | row | k-project-plans-tab |
| landings beside the plans of a project | terminal-client/15-overview.adoc, A Project | row | N25 |
| a plan off track in its details | terminal-client/15-overview.adoc, A Project | row | N25, S13 |
| `!` leaves for the dialogue that waits | terminal-client/15-overview.adoc, A Project | row | k-project-plans-bang, S15 |
| every key of the overview | terminal-client/15-overview.adoc, Keys | row | k-overview80-*, k-overview120-* |
| the filter typed, applied, without a match | terminal-client/15-overview.adoc, Keys | row | N03, N04, N05 |
| the menu of a need and of a plan | terminal-client/15-overview.adoc, Keys | row | N06, N07 |
| the narrow row menu: open | terminal-client/15-overview.adoc, Keys | row | N63 |
| back to where it was opened | terminal-client/15-overview.adoc, Levels, Roots, and Returning | row | T9-leaf, k-project-plans-esc |
| a key without a meaning on this level | terminal-client/15-overview.adoc, The Key Registry | row | k-overview80-x-unbound |
| the keys in the footer | terminal-client/15-overview.adoc, The Footer and the Help Overlay | row | S13 |
| the help overlay and its closing | terminal-client/15-overview.adoc, The Footer and the Help Overlay | row | S14, k-help-esc |
| the overview at 60 columns | terminal-client/15-overview.adoc, Narrow Terminals | row | S13 (variant 60-en) |
| from the prompt into the view and back | terminal-client/15-overview.adoc, The Hand-Off from the Console | row | T3-runs |
| one line why, then the printed tree | terminal-client/15-overview.adoc, Why the View Does Not Open | row | S13 (variant 80-en-dumb), p-plans |
| full screen switched off in the configuration | terminal-client/15-overview.adoc, Why the View Does Not Open | row | D061 |
| refused below 60 columns or 20 rows | terminal-client/15-overview.adoc, Why the View Does Not Open | row | walks s-narrow-plans, s-narrow-59, s-narrow-system, u-resize-too-small |
| the header while the runtime is lost | terminal-client/15-overview.adoc, The Header's Connection State | row | N08, u-lose-view, u-lose-stream |
| a dialogue opened, then the view again | terminal-client/15-overview.adoc, Handing Off to a Dialogue | row | T4-from-overview, T7-from-view |
| rows change while the view is open | terminal-client/15-overview.adoc, Live, and Leaving | row | u-state-view, u-notice-view |
| q leaves to the prompt or the shell | terminal-client/15-overview.adoc, Live, and Leaving | row | S58, k-overview80-q |
| the view after a new size | terminal-client/15-overview.adoc, How It Is Built | row | rs-plan-first, rs-help, rs-small; after a key the overview, a plan and the project list on the native binary (tasks.md, The native binary); the epic, the reports and the system view not tried |
| the view opens where it was left | terminal-client/15-overview.adoc, Where the Operator Left It | row | D062 |
| the running work as a printed tree | terminal-client/15-overview.adoc, The Tree | row | S49, V-status~project |
| the printed tree by epic | terminal-client/15-overview.adoc, The Tree | row | V-status~by-epic |
| the printed tree with nothing running | terminal-client/15-overview.adoc, The Tree | row | x-empty-status-80, x-empty-status-120 |
| the printed tree followed | terminal-client/15-overview.adoc, The Tree | row | V-status~watch |
| ended work by outcome | terminal-client/15-overview.adoc, Ended Work | row | S16, V-status~ended |
| one ended plan opened | terminal-client/15-overview.adoc, Ended Work | row | N32 |
| ended work filtered | terminal-client/15-overview.adoc, Ended Work | row | k-ended-o, k-ended-slash |
| the older pages of ended work | terminal-client/15-overview.adoc, Ended Work | row | D063 |
| no ended work | terminal-client/15-overview.adoc, Ended Work | row | D064 |
| the texts of the view | terminal-client/15-overview.adoc, Texts of the Terminal | row | S13, S14 |
| the plan view, and printed | terminal-client/16-plan-view.adoc, Two Ways | row | S20, S51 |
| the plan as a tree in the view | terminal-client/16-plan-view.adoc, In the Full-Screen View | row | S20 |
| each phase running | terminal-client/16-plan-view.adoc, A Tree to Open and Close | row | M-running-work-process.phase.init, M-running-work-process.phase.execute, M-running-work-process.phase.finalize |
| a phase run again | terminal-client/16-plan-view.adoc, A Tree to Open and Close | row | M-running-work-process.loopback |
| a light plan with the phases it skips | terminal-client/16-plan-view.adoc, A Tree to Open and Close | row | D065 |
| a node folded; everything opened or closed | terminal-client/16-plan-view.adoc, A Tree to Open and Close | row | N14, k-plan-star |
| sub-workflows, three deep | terminal-client/16-plan-view.adoc, Sub-Workflows | row | M-running-work-process.nested-3-deep |
| a leaf with its tasks and runs | terminal-client/16-plan-view.adoc, A Leaf | row | S22, k-plan-down |
| a worker at work: calls, tokens, time | terminal-client/16-plan-view.adoc, A Worker at Work | row | S21 |
| one tool call opened | terminal-client/16-plan-view.adoc, A Worker at Work | row | S22, k-activity-enter |
| a failed tool call | terminal-client/16-plan-view.adoc, A Worker at Work | row | D066 |
| a worker off track, with its signal | terminal-client/16-plan-view.adoc, A Worker at Work | row | D067 |
| the activity of an ended task | terminal-client/16-plan-view.adoc, A Worker at Work | row | D068 |
| the activity of a task printed | terminal-client/16-plan-view.adoc, A Worker at Work | row | V-plan~activity |
| the activity of a task followed | terminal-client/16-plan-view.adoc, A Worker at Work | row | D069 |
| the changed files, truncated | terminal-client/16-plan-view.adoc, The Changes | row | N17 |
| one changed file with its hunks | terminal-client/16-plan-view.adoc, The Changes | row | N18 |
| the changes printed | terminal-client/16-plan-view.adoc, The Changes | row | V-plan~changes |
| changes that are not captured yet | terminal-client/16-plan-view.adoc, The Changes | row | D070 |
| changes whose commit is gone | terminal-client/16-plan-view.adoc, The Changes | row | D071 |
| a file that is not among the changes | terminal-client/16-plan-view.adoc, The Changes | row | V-plan~file |
| every key of the plan view | terminal-client/16-plan-view.adoc, Keys | row | k-plan-*, N13 |
| the way back to where it is | terminal-client/16-plan-view.adoc, Keys | row | N15, k-plan-n |
| tokens on and off | terminal-client/16-plan-view.adoc, Keys | row | k-plan-t |
| the plan changed: a new version | terminal-client/16-plan-view.adoc, Live | row | M-running-work-process.new-version |
| an event while the plan is open | terminal-client/16-plan-view.adoc, Live | row | u-notice-planview |
| an ended plan: outcome, reason, end | terminal-client/16-plan-view.adoc, An Ended Plan | row | D072 |
| its completion report | terminal-client/16-plan-view.adoc, An Ended Plan | row | U005 |
| the acts of an ended plan | terminal-client/16-plan-view.adoc, An Ended Plan | row | D073 |
| the printed tree | terminal-client/16-plan-view.adoc, The Tree | row | S51, V-plan~depth-1, V-plan~all |
| tokens measured, in part, not at all | terminal-client/16-plan-view.adoc, The Tree | row | M-running-work-process.tokens-complete, M-running-work-process.tokens-partial, M-running-work-process.tokens-none, M-running-work-process.tokens-not-measured |
| the printed tree followed | terminal-client/16-plan-view.adoc, The Tree | row | U006 |
| the texts of the plan view | terminal-client/16-plan-view.adoc, Texts of the Terminal | row | S20, N13 |
| the verbs of projects | terminal-client/17-projects.adoc, Commands | row | V-project~help, V-projects~help |
| being added, favourites, recent, all | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | S25, M-projects-and-start-projects.explorer |
| no project yet | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | S26 |
| setups that are not finished | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | M-projects-and-start-projects.being-added |
| a project whose setup needs something | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | M-projects-and-start-projects.attention |
| the acts of a project | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | N24 |
| the acts of a setup not finished | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | D074 |
| the acts of a project not ready | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | D075 |
| a released project: enrol again | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | U016 |
| the filter | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | N26 |
| the order changed | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | k-explorer-s |
| a favourite set, moved | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | k-explorer-star, U014 |
| a project added from the list | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | U015 |
| the running work of a project | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | N25 |
| the settings of a project | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | N64, T11-project |
| its help overlay | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | N23 |
| an enrolment changed outside the runtime | terminal-client/17-projects.adoc, The Explorer, Full Screen | row | M-projects-and-start-enrol.enrolment-tampered |
| which checkout, and look at it? | terminal-client/17-projects.adoc, Onboarding a Project | row | V-project-add~good, U012, M-projects-and-start-enrol.scan |
| a directory that is no checkout | terminal-client/17-projects.adoc, Onboarding a Project | row | V-project-add~wrong |
| id, name and pilot | terminal-client/17-projects.adoc, Onboarding a Project | row | S40 |
| a build wrapper with another digest | terminal-client/17-projects.adoc, Onboarding a Project | row | M-projects-and-start-enrol.digest-mismatch |
| the settings of the team, explained | terminal-client/17-projects.adoc, Onboarding a Project | row | D076 |
| the project is ready, what next | terminal-client/17-projects.adoc, Onboarding a Project | row | D077 |
| script consent, enrolment, own settings, architecture, landing, roles, descriptions, commit | terminal-client/17-projects.adoc, Onboarding a Project | limit | mock: serves only project.identity, project.team and project.completed |
| a setup left, then continued with Enter | terminal-client/17-projects.adoc, Several at Once | row | D078 |
| a later run: steps, release, unenrol | terminal-client/17-projects.adoc, Releasing and Unenrolling | row | D079 |
| what ends, what stays, the reason | terminal-client/17-projects.adoc, Releasing and Unenrolling | row | V-project-release~good |
| released, each ended plan named | terminal-client/17-projects.adoc, Releasing and Unenrolling | row | D080 |
| unenrolling refused while work runs | terminal-client/17-projects.adoc, Releasing and Unenrolling | row | V-project-unenrol~good |
| a project without work: unenrol it? | terminal-client/17-projects.adoc, Releasing and Unenrolling | row | D081 |
| the projects printed | terminal-client/17-projects.adoc, The List | row | V-projects~list |
| no project matches the filter | terminal-client/17-projects.adoc, The List | row | V-projects~wrong |
| the texts of the explorer | terminal-client/17-projects.adoc, Texts of the Terminal | row | S25, N23 |
| the options of a start | terminal-client/18-starting.adoc, Commands | row | V-plan-add~help, V-epic-add~help, V-recipe-run~help |
| the project is not ready | terminal-client/18-starting.adoc, When Work Cannot Start | row | M-projects-and-start-start.refused |
| a start in a project not ready | terminal-client/18-starting.adoc, When Work Cannot Start | row | D082 |
| the sources to choose from | terminal-client/18-starting.adoc, Starting a Plan | row | S35 |
| a description added | terminal-client/18-starting.adoc, Starting a Plan | row | N61 |
| documents, copy or move | terminal-client/18-starting.adoc, Starting a Plan | row | U020, U021, M-projects-and-start-start.documents |
| an issue by its number | terminal-client/18-starting.adoc, Starting a Plan | row | T8-issue, M-projects-and-start-sources.git |
| an issue of another repository | terminal-client/18-starting.adoc, Starting a Plan | row | U022 |
| a source removed | terminal-client/18-starting.adoc, Starting a Plan | row | U018 |
| title and id: start the plan? | terminal-client/18-starting.adoc, Starting a Plan | row | N62 |
| title and id edited | terminal-client/18-starting.adoc, Starting a Plan | row | D083 |
| the plan has started: follow it? | terminal-client/18-starting.adoc, Starting a Plan | row | T8-start |
| a start continued later | terminal-client/18-starting.adoc, Starting a Plan | row | M-projects-and-start-start.entry-continue |
| which project, when none is given | terminal-client/18-starting.adoc, Starting a Plan | row | V-plan-add~no-project |
| the id was taken meanwhile | terminal-client/18-starting.adoc, When the Start Fails | limit | mock: no scenario serves id_taken |
| a source that cannot be read | terminal-client/18-starting.adoc, When the Start Fails | row | M-projects-and-start-start.issue-failed, M-projects-and-start-start.rate-limited |
| a text that could not be screened | terminal-client/18-starting.adoc, A Flagged Issue | row | M-projects-and-start-start.unscreened |
| accepted as untrusted: the reason | terminal-client/18-starting.adoc, A Flagged Issue | row | D084 |
| flagged text: use it anyway? | terminal-client/18-starting.adoc, A Flagged Issue | row | D085 |
| a pull request by its number | terminal-client/18-starting.adoc, A Pull Request | row | U026 |
| a pull request the plan starts from | terminal-client/18-starting.adoc, A Pull Request | row | D086 |
| a pull request that is not open | terminal-client/18-starting.adoc, A Pull Request | row | D087 |
| the unclaimed lessons, one chosen | terminal-client/18-starting.adoc, A Lesson | row | U027, M-projects-and-start-sources.lessons |
| a lesson whose premise no longer holds | terminal-client/18-starting.adoc, A Lesson | row | M-projects-and-start-start.lesson |
| a lesson checked by its verb | terminal-client/18-starting.adoc, A Lesson | row | V-lesson-check~good |
| the local changes before they are added | terminal-client/18-starting.adoc, Local Changes | row | U028 |
| local changes not offered for this landing | terminal-client/18-starting.adoc, Local Changes | row | M-projects-and-start-start.local-changes |
| the changes captured at the start | terminal-client/18-starting.adoc, Local Changes | row | D088 |
| the chat about the request | terminal-client/18-starting.adoc, Chatting About the Request | row | U017, M-projects-and-start-start.chat |
| an addition to the description accepted | terminal-client/18-starting.adoc, Chatting About the Request | row | D089 |
| a start in one shell command | terminal-client/18-starting.adoc, As One Shell Command | row | V-plan-add~described, V-plan-add~no-input |
| started without a question | terminal-client/18-starting.adoc, As One Shell Command | row | D090 |
| the sources of an epic | terminal-client/18-starting.adoc, Starting an Epic | row | V-epic-add~good |
| the epic ready: title, id, start | terminal-client/18-starting.adoc, Starting an Epic | row | D091 |
| an epic of the ledger to adopt | terminal-client/18-starting.adoc, Adopting an Epic from Elsewhere | row | V-epic-add~adopt, U019 |
| an epic that cannot be adopted | terminal-client/18-starting.adoc, Adopting an Epic from Elsewhere | row | D092 |
| workstreams, plans and the failing check | terminal-client/18-starting.adoc, The Decomposition | row | V-epic-review~good |
| one plan opened and rewritten | terminal-client/18-starting.adoc, The Decomposition | row | U024 |
| a plan added | terminal-client/18-starting.adoc, The Decomposition | row | U025 |
| agreed although a check fails | terminal-client/18-starting.adoc, The Decomposition | row | D093 |
| plans that wait for each other | terminal-client/18-starting.adoc, The Decomposition | row | D094 |
| a second draft with an instruction | terminal-client/18-starting.adoc, Decomposing Again | row | V-epic-decompose~good, V-epic-instruct~good |
| which recipe? | terminal-client/18-starting.adoc, Running a Recipe | row | V-recipe-run~good, V-recipe~good |
| the parameters of a recipe | terminal-client/18-starting.adoc, Running a Recipe | row | U023 |
| a recipe that takes a request | terminal-client/18-starting.adoc, Running a Recipe | row | V-recipe-run~key |
| a parameter with nothing to choose | terminal-client/18-starting.adoc, Running a Recipe | row | D095 |
| the plan of a recipe ready to start | terminal-client/18-starting.adoc, Running a Recipe | row | D096 |
| the texts of a start | terminal-client/18-starting.adoc, Texts of the Terminal | row | S35, N62 |
| the verbs of plans and epics | terminal-client/19-actions.adoc, Commands | row | V-plan~help, V-epic~help |
| the menu of a running plan | terminal-client/19-actions.adoc, In the Full-Screen View | row | N16 |
| the menu of a plan that waits | terminal-client/19-actions.adoc, In the Full-Screen View | row | S23 |
| the menu of a paused plan | terminal-client/19-actions.adoc, In the Full-Screen View | row | D097 |
| the menu of a pausing plan | terminal-client/19-actions.adoc, In the Full-Screen View | row | U029 |
| the menu of an epic | terminal-client/19-actions.adoc, In the Full-Screen View | row | N22 |
| where does it hold? | terminal-client/19-actions.adoc, A Plan | row | V-plan-pause~good |
| pausing after the task | terminal-client/19-actions.adoc, A Plan | row | N60 |
| a pause withdrawn | terminal-client/19-actions.adoc, A Plan | row | D098 |
| a paused plan started | terminal-client/19-actions.adoc, A Plan | row | V-plan-start~good |
| the reason for ending it | terminal-client/19-actions.adoc, A Plan | row | V-plan-cancel~good, N59 |
| the pull request, then the last question | terminal-client/19-actions.adoc, A Plan | row | D099 |
| cancelled and archived, the epic told | terminal-client/19-actions.adoc, A Plan | row | T7-pause |
| a plan abandoned | terminal-client/19-actions.adoc, A Plan | row | V-plan-abandon~good |
| the settings of a plan with their origin | terminal-client/19-actions.adoc, A Plan's Settings | row | S36, M-running-work-control.settings |
| one value chosen and applied | terminal-client/19-actions.adoc, A Plan's Settings | row | T11-plan |
| the roles of one plan | terminal-client/19-actions.adoc, A Plan's Settings | row | U042 |
| a value refused, or too late | terminal-client/19-actions.adoc, A Plan's Settings | limit | mock: no state refuses a plan setting (running-work.json) |
| the next plan; raise the number? | terminal-client/19-actions.adoc, An Epic | row | V-epic-next~good |
| raised by one and started | terminal-client/19-actions.adoc, An Epic | row | D100 |
| what the archive check finds | terminal-client/19-actions.adoc, An Epic | row | U033, V-epic-archive~running |
| archive the epic? | terminal-client/19-actions.adoc, An Epic | row | V-epic-archive~good |
| an epic ended: the reason | terminal-client/19-actions.adoc, An Epic | row | V-epic-cancel~good |
| its running plans, then the last question | terminal-client/19-actions.adoc, An Epic | row | D101 |
| automatic on, or already on | terminal-client/19-actions.adoc, Automatic On or Off | row | V-epic-auto~good, V-epic-auto~show |
| automatic off | terminal-client/19-actions.adoc, Automatic On or Off | row | D102 |
| how many files plans may share | terminal-client/19-actions.adoc, Automatic On or Off | row | U032 |
| the epic in the full-screen view | terminal-client/19-actions.adoc, An Epic's View | row | S24, N21 |
| the epic printed | terminal-client/19-actions.adoc, An Epic's View | row | V-epic~good, V-epic~all |
| the tokens of an epic | terminal-client/19-actions.adoc, An Epic's View | row | V-epic~tokens, M-running-work-control.tokens |
| an epic that is landing | terminal-client/19-actions.adoc, An Epic's View | row | U010 |
| an epic ready for the archive | terminal-client/19-actions.adoc, An Epic's View | row | M-running-work-control.archive |
| an integrity hold: cause, file, digests | terminal-client/19-actions.adoc, What Holds a Plan | row | S33, M-running-work-control.holds |
| the changed file accepted | terminal-client/19-actions.adoc, What Holds a Plan | row | U039 |
| the plan aborted on an integrity hold | terminal-client/19-actions.adoc, What Holds a Plan | row | D103 |
| a plan held after failed attempts | terminal-client/19-actions.adoc, What Holds a Plan | row | D104 |
| stalled, a condition, a failed landing | terminal-client/19-actions.adoc, What Holds a Plan | row | U041 |
| an overdue wait, and it cleared | terminal-client/19-actions.adoc, What Holds a Plan | row | U040, M-running-work-control.overdue-clears |
| what happened before a hold | terminal-client/19-actions.adoc, What Holds a Plan | not shown | CR2-115: the text sends the operator to `plan timeline <plan_id>`, which is not registered (V-plan-timeline) |
| a finding with its proposal | terminal-client/19-actions.adoc, A Review | row | S34, V-epic-findings~good |
| a finding kept: finding or watch | terminal-client/19-actions.adoc, A Review | row | D105 |
| a finding dropped with a reason | terminal-client/19-actions.adoc, A Review | row | U034 |
| a finding promoted: the drafted plan | terminal-client/19-actions.adoc, A Review | row | U035 |
| a finding rewritten, read back | terminal-client/19-actions.adoc, A Review | row | U036 |
| the remaining proposals accepted | terminal-client/19-actions.adoc, A Review | row | U037 |
| the review finished: what was decided | terminal-client/19-actions.adoc, A Review | row | D106 |
| a chat about one finding | terminal-client/19-actions.adoc, A Review | row | D107 |
| the watches reviewed | terminal-client/19-actions.adoc, A Review | row | U038, V-epic-watches~good |
| the chat with the planning role | terminal-client/19-actions.adoc, A Chat | row | S41 |
| a question and its reply | terminal-client/19-actions.adoc, A Chat | row | N58, T14-chat |
| a proposed change accepted | terminal-client/19-actions.adoc, A Chat | row | d-chat-enter |
| a proposed change rejected | terminal-client/19-actions.adoc, A Chat | row | D108 |
| a reply still being written, stopped | terminal-client/19-actions.adoc, A Chat | row | D109 |
| the chat of an epic | terminal-client/19-actions.adoc, A Chat | row | V-epic-chat~good |
| an act asked in the chat | terminal-client/19-actions.adoc, What the Chat Knows and Shows | row | U031 |
| the chat about an ended plan | terminal-client/19-actions.adoc, A Chat About Ended Work | row | U030 |
| a follow-up plan proposed | terminal-client/19-actions.adoc, A Chat About Ended Work | row | D110 |
| the texts of the actions | terminal-client/19-actions.adoc, Texts of the Terminal | row | N16, V-plan-cancel~good |
| the texts of the projects | terminal-client/20-texts-projects.adoc, Projects | row | S25, V-project-release~good |
| the letters of the project prompts | terminal-client/20-texts-projects.adoc, Keys of the Prompts | row | N24, S40 |
| the texts of a start | terminal-client/21-texts-starting.adoc, Starting Work | row | S35, N61, N62 |
| the letters of the start prompts | terminal-client/21-texts-starting.adoc, Keys of the Prompts | row | S35, d-start-help |
| the letters of the acts | terminal-client/22-texts-actions-keys.adoc, Keys of the Actions | row | N16, N22, S33, S34 |
| the texts of the acts | terminal-client/22-texts-actions.adoc, Actions on Plans and Epics | row | N59, N60, S33, S34, S41 |
| machine settings and paired devices | terminal-client/23-texts-settings.adoc, Texts: Machine Settings and Paired Devices | row | S42 |
| settings, consents, documents, tokens | terminal-client/23-texts-settings.adoc, onboard.settings: Shared by Both Clients | row | S42, V-config-consents~good, V-config-documents~good |
| the texts of the devices | terminal-client/23-texts-settings.adoc, operator: Only the Terminal | row | V-web-devices~good, U004 |
| the unread reports, grouped | terminal-client/24-reports.adoc, Commands | row | S55, V-reports~good |
| the next page | terminal-client/24-reports.adoc, Commands | row | V-reports~older |
| one report, all reports marked read | terminal-client/24-reports.adoc, Commands | row | V-reports-read~good, V-reports-read~all |
| the detail of a report | terminal-client/24-reports.adoc, Commands | row | V-reports-open~good |
| the detail of a plan-started report | terminal-client/24-reports.adoc, Commands | row | D111 |
| an unknown report | terminal-client/24-reports.adoc, Commands | row | V-reports-open~wrong |
| unread reports in the greeting | terminal-client/24-reports.adoc, On Start | row | D112 |
| a new report while the console is open | terminal-client/24-reports.adoc, While the Console Is Open | row | U011 |
| the reports in the view | terminal-client/24-reports.adoc, In the Full-Screen View | row | S17 |
| unread reports by project and epic | terminal-client/24-reports.adoc, In the Full-Screen View | row | D113 |
| no report | terminal-client/24-reports.adoc, In the Full-Screen View | row | S27 |
| a report opened in the view | terminal-client/24-reports.adoc, In the Full-Screen View | row | N28 |
| read with m, all with M | terminal-client/24-reports.adoc, In the Full-Screen View | row | N66, k-reports-M |
| the report of a merged plan | terminal-client/24-reports.adoc, A Completion Report | row | V-plan-report~good, M-reports-and-system-reports.completion-landed |
| its tokens by phase, role, model | terminal-client/24-reports.adoc, A Completion Report | row | V-plan-report~tokens |
| the raw parts of its tokens | terminal-client/24-reports.adoc, A Completion Report | row | D114 |
| a plan that ended with no change | terminal-client/24-reports.adoc, A Completion Report | row | D115 |
| the report of an aborted plan | terminal-client/24-reports.adoc, A Completion Report | row | D116 |
| a completion report that failed | terminal-client/24-reports.adoc, A Completion Report | row | D117 |
| a report asked for a running plan | terminal-client/24-reports.adoc, A Completion Report | row | V-plan-report~running |
| the texts of the reports | terminal-client/24-reports.adoc, Texts of the Terminal | row | S17, S55 |
| the verbs of the runtime | terminal-client/25-system.adoc, Commands | row | V-runtime~help, V-system~help |
| the system printed | terminal-client/25-system.adoc, The View, Printed | row | S54, V-system~good |
| by role, for a longer window | terminal-client/25-system.adoc, The View, Printed | row | V-system~by-role, V-system~window |
| the system while it stops | terminal-client/25-system.adoc, The View, Printed | row | M-reports-and-system-system.draining |
| the system in the view | terminal-client/25-system.adoc, Full Screen | row | S18, k-system-* |
| the acts of the system view | terminal-client/25-system.adoc, Full Screen | row | N30, k-system-a |
| the system view while it stops | terminal-client/25-system.adoc, Full Screen | row | D118 |
| the printed system followed | terminal-client/25-system.adoc, Full Screen | row | U043 |
| stop when done, or now | terminal-client/25-system.adoc, Stopping | row | S37, V-runtime-stop~good |
| stopping: what is left, how to withdraw | terminal-client/25-system.adoc, Stopping | row | D119 |
| the stop withdrawn | terminal-client/25-system.adoc, Stopping | row | V-runtime-stop~withdraw |
| a stop that a signal asked | terminal-client/25-system.adoc, Stopping | row | D120 |
| stopped now | terminal-client/25-system.adoc, Stopping | row | V-runtime-stop~now, M-reports-and-system-system.force-stop |
| the runtime started again | terminal-client/25-system.adoc, Stopping | row | V-runtime-start~good |
| restart when done, or now | terminal-client/25-system.adoc, Restarting | row | V-runtime-restart~good |
| restarting, then connected again | terminal-client/25-system.adoc, Restarting | row | T12-system, M-reports-and-system-system.restarting |
| the consent to ask the registry | terminal-client/25-system.adoc, Upgrading | row | V-runtime-upgrade~check |
| a newer version is there | terminal-client/25-system.adoc, Upgrading | row | D121 |
| upgrade when done, or now | terminal-client/25-system.adoc, Upgrading | row | V-runtime-upgrade~good |
| fetched, verified, installed, waiting | terminal-client/25-system.adoc, Upgrading | row | D122 |
| the release notes | terminal-client/25-system.adoc, Upgrading | row | V-runtime-upgrade~notes |
| an upgrade withdrawn | terminal-client/25-system.adoc, Upgrading | row | V-runtime-upgrade~withdraw |
| the new version failed, the old restored | terminal-client/25-system.adoc, Upgrading | limit | mock: no failed upgrade; system.restarting ends at upgraded (reports-and-system.json) |
| console and runtime of different releases | terminal-client/25-system.adoc, Upgrading | limit | mock: no state with another release than the console (reports-and-system.json) |
| the runtime is not running | terminal-client/25-system.adoc, Not Running | row | M-reports-and-system-system.stopped |
| nothing to stop | terminal-client/25-system.adoc, Not Running | row | D123 |
| the texts of the system | terminal-client/25-system.adoc, Texts of the Terminal | row | S18, S37 |
| the options of the cleanup | terminal-client/26-cleanup.adoc, Commands | row | V-cleanup~help |
| the job: summary, details, acts | terminal-client/26-cleanup.adoc, The Job, and Deciding It | row | S44, V-cleanup~good |
| a job with more than one page | terminal-client/26-cleanup.adoc, The Job, and Deciding It | row | M-reports-and-system-cleanup.items-25 |
| the job of one project | terminal-client/26-cleanup.adoc, The Job, and Deciding It | row | D124 |
| one item by its number | terminal-client/26-cleanup.adoc, The Job, and Deciding It | row | d-cleanup-one |
| what is deleted: yes or no | terminal-client/26-cleanup.adoc, The Job, and Deciding It | row | T13-cleanup, V-cleanup~delete |
| deleting, then the space it freed | terminal-client/26-cleanup.adoc, The Job, and Deciding It | row | M-reports-and-system-cleanup.running, M-reports-and-system-cleanup.completed, T13-cleanup |
| stopped without prompts | terminal-client/26-cleanup.adoc, As a Shell Command | row | V-cleanup~no-input |
| deleted without a question | terminal-client/26-cleanup.adoc, As a Shell Command | row | D125 |
| an item that the job does not list | terminal-client/26-cleanup.adoc, As a Shell Command | row | V-cleanup~wrong |
| ask me again | terminal-client/26-cleanup.adoc, Ask Me Again, Ignore | row | U044 |
| everything kept for good | terminal-client/26-cleanup.adoc, Ask Me Again, Ignore | row | U045 |
| the items kept for good | terminal-client/26-cleanup.adoc, Kept for Good, Released | row | V-cleanup~kept |
| kept items given back | terminal-client/26-cleanup.adoc, Kept for Good, Released | row | U046 |
| one kept item given back | terminal-client/26-cleanup.adoc, Kept for Good, Released | row | D126 |
| nothing is due | terminal-client/26-cleanup.adoc, Nothing Due, Decided Elsewhere | row | V-cleanup~idle |
| the job was decided in another client | terminal-client/26-cleanup.adoc, Nothing Due, Decided Elsewhere | row | walk s-cleanup-elsewhere |
| the durations of the machine | terminal-client/26-cleanup.adoc, The Durations | row | V-config-cleanup~good, M-onboarding-settings.cleanup-durations |
| the durations of one project | terminal-client/26-cleanup.adoc, The Durations | row | D127 |
| one duration set | terminal-client/26-cleanup.adoc, The Durations | row | V-config-cleanup~set |
| what the next automatic pass removes | terminal-client/26-cleanup.adoc, Technical Residue | row | V-sweep~good, V-sweep~machine |
| the pass run now | terminal-client/26-cleanup.adoc, Technical Residue | row | V-sweep~apply |
| every cleanup state | terminal-client/26-cleanup.adoc, Every State and Its Transcript | row | M-reports-and-system-cleanup.* (7 rows) |
| the texts of the cleanup | terminal-client/26-cleanup.adoc, Texts of the Terminal | row | S44 |
| how the view is tested | terminal-client/27-tui-testing.adoc, The Three Layers | limit | describes no screen |
| what the role knows, the earlier turns | terminal-client/28-chat.adoc, Opening: What the Role Knows, the Starters, Older Turns | row | S41 |
| an empty chat with starters | terminal-client/28-chat.adoc, Opening: What the Role Knows, the Starters, Older Turns | row | D128 |
| a starter taken by its number | terminal-client/28-chat.adoc, Opening: What the Role Knows, the Starters, Older Turns | row | D129 |
| the older turns | terminal-client/28-chat.adoc, Opening: What the Role Knows, the Starters, Older Turns | row | D130 |
| a new chat beside the old one | terminal-client/28-chat.adoc, Opening: What the Role Knows, the Starters, Older Turns | row | D131 |
| an object of a reply opened (o) | terminal-client/28-chat.adoc, Status Lines: the Chat Shows, the View Acts | row | D132 |
| a reply with text from outside | terminal-client/28-chat.adoc, Status Lines: the Chat Shows, the View Acts | row | D133 |
| what happened since the last turn | terminal-client/28-chat.adoc, What Happened Meanwhile | row | D134 |
| the changes that the notice names | terminal-client/28-chat.adoc, What Happened Meanwhile | row | D135 |
| a proposal overtaken by a new version | terminal-client/28-chat.adoc, What Happened Meanwhile | row | D136 |
| the texts of the chat | terminal-client/28-chat.adoc, Texts | row | S41, N58 |
| index, model and open points | terminal-client/README.adoc, Documents | limit | describes no screen |
| the texts of the cleanup | shared/cleanup-texts.adoc, Texts | row | S44 |
| the texts of the job | shared/cleanup-texts.adoc, The Job | row | S44 |
| delete, ask me again, ignore | shared/cleanup-texts.adoc, Delete, Ask Me Again, Ignore | row | T13-cleanup, U044, U045 |
| kept for good, durations, automatic pass | shared/cleanup-texts.adoc, Kept for Good, Durations, Removed by Itself | row | V-cleanup~kept, V-config-cleanup~good, V-sweep~good |
| plans, epics, logs, reports, unenrolled projects | shared/cleanup.adoc, What the Cleanup Covers | row | S44 |
| how long work is kept | shared/cleanup.adoc, How Long Work Is Kept | row | V-config-cleanup~good |
| a due cleanup among what waits | shared/cleanup.adoc, When Something Is Due | row | V-needs~all, S13 |
| the open job | shared/cleanup.adoc, The Cleanup Job | row | V-cleanup~good |
| numbers and freed space | shared/cleanup.adoc, Summary | row | S44 |
| the items by project | shared/cleanup.adoc, Details | row | S44, M-reports-and-system-cleanup.items-25 |
| the confirmation | shared/cleanup.adoc, Delete, Ask Me Again, Ignore | row | T13-cleanup |
| items kept for good | shared/cleanup.adoc, Kept for Good | row | V-cleanup~kept |
| what is removed by itself | shared/cleanup.adoc, Removed by Itself | row | V-sweep~good |
| what was deleted, what stays | shared/cleanup.adoc, What Deleting Does, and What It Leaves | row | M-reports-and-system-cleanup.running, M-reports-and-system-cleanup.completed |
| one job in several clients | shared/cleanup.adoc, Several Clients, One Job | row | walk s-cleanup-elsewhere |
| the cleanup refused for a coding agent | shared/cleanup.adoc, Who May | row | D137 |
| names from outside, made harmless | shared/cleanup.adoc, Untrusted Text | limit | mock: the cleanup items hold no control characters (reports-and-system.json) |
| the requests | shared/cleanup.adoc, The Requests | limit | describes no screen |
| idle, due, deleting, done | shared/cleanup.adoc, The States | row | M-reports-and-system-cleanup.idle, M-reports-and-system-cleanup.preview, M-reports-and-system-cleanup.running, M-reports-and-system-cleanup.completed |
| outcome, times, deliverables, own calls, change map | shared/completion-report.adoc, Layout | row | V-plan-report~good |
| tokens by phase, role, model; waste | shared/completion-report.adoc, Tokens | row | V-plan-report~tokens |
| from its report, from the ended plan | shared/completion-report.adoc, Where It Is Reached | row | N28, U005 |
| the texts of the report | shared/completion-report.adoc, Texts | row | V-plan-report~good |
| one consent with its facts | shared/consents.adoc, The Consent State | row | M-onboarding-harness.consent |
| the consent of the automatic run | shared/consents.adoc, The Automatic Run's One Consent | row | M-onboarding-auto.consent |
| the consents of the onboarding | shared/consents.adoc, The Kinds | row | M-onboarding-harness.probe-consent, M-onboarding-store.consent, M-onboarding-providers.consent, M-onboarding-providers.verify-consent |
| look at a checkout; ask the registry | shared/consents.adoc, The Kinds | row | V-project-add~good, V-runtime-upgrade~check |
| run a checkout's scripts; tokens of a role | shared/consents.adoc, The Kinds | limit | mock: no such steps of a project setup |
| the consents of speech | shared/consents.adoc, The Speech Consents | row | M-onboarding-roles.speech-consent |
| the remembered consents | shared/consents.adoc, The Remembered Consents | row | V-config-consents~good |
| the texts of the consents | shared/consents.adoc, Texts | row | M-onboarding-harness.consent |
| the texts of the decisions | shared/decisions-texts.adoc, Texts | row | S28, S29, S30 |
| where a decision is asked | shared/decisions.adoc, The Channel, Not the Policy | row | S28 |
| subject, question, options, evidence | shared/decisions.adoc, What a Decision Carries | row | S28, N47 |
| question first, then options, then act | shared/decisions.adoc, The Order of a Decision | row | S28 |
| votes, not a probability | shared/decisions.adoc, Support, Not Probability | row | S28 |
| a recommendation shown or hidden | shared/decisions.adoc, Where the Recommendation Stands | row | S28, S30, N48 |
| a decision in parts | shared/decisions.adoc, Decisions in Parts | row | T5-parts |
| own words read back | shared/decisions.adoc, Answers in Own Words | row | N50 |
| a chat before the answer | shared/decisions.adoc, A Chat Before Answering | row | S32 |
| a question of a setup | shared/decisions.adoc, A Project's Setup Asks | row | N57 |
| the notice and the list | shared/decisions.adoc, Announcing a Decision | row | S02, V-questions~good |
| a waiver request | shared/decisions.adoc, A Waiver Request | row | S31 |
| answered elsewhere while it is open | shared/decisions.adoc, When It Ends Elsewhere | row | u-answered-in-dialogue |
| an answer to a decision already answered | shared/decisions.adoc, When It Ends Elsewhere | row | D138 |
| an answer to a withdrawn decision | shared/decisions.adoc, When It Ends Elsewhere | row | D139 |
| text of outside in a decision | shared/decisions.adoc, Untrusted Text | row | D033 |
| the texts of a decision | shared/decisions.adoc, Texts | row | S28 |
| needs, workstreams, sources, landings, reviews, tokens, events | shared/epic-view.adoc, Layout | row | S24, V-epic~all |
| the tabs of an epic | shared/epic-view.adoc, The Tabs of the Web App | limit | web app only by the document |
| what the epic did by itself | shared/epic-view.adoc, What the Epic Does by Itself | row | S24, V-reports~good |
| the texts of the epic view | shared/epic-view.adoc, Texts | row | S24 |
| the headings of intent and outline | shared/intent-and-outline-texts.adoc, Texts | not shown | CR2-102: no option of `plan`/`epic` and no key names intent or outline; check M-running-work-intent.ready |
| met, not met, not judged | shared/intent-and-outline-texts.adoc, Verdicts | not shown | CR2-102: no intent section in the terminal (see shared/intent-and-outline#terminal) |
| records shown as sections | shared/intent-and-outline.adoc, The Records, Not the Rendered Markdown | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| the intent of a plan | shared/intent-and-outline.adoc, The Plan's Intent | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| title, type and origin of the intent | shared/intent-and-outline.adoc, The Head | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| the acceptance criteria | shared/intent-and-outline.adoc, The Criteria | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| the verdict per criterion | shared/intent-and-outline.adoc, The Self-Review's Verdicts | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| what the plan does not do | shared/intent-and-outline.adoc, Non-Goals | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| the choices, grouped by who made them | shared/intent-and-outline.adoc, Choices and Who Made Them | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| open questions and deferred items | shared/intent-and-outline.adoc, Open Questions and Deferred Items | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| the builder check and its findings | shared/intent-and-outline.adoc, The Builder Check | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| the outline of a plan | shared/intent-and-outline.adoc, The Outline Record | not shown | CR2-102: no outline section in the terminal (see #terminal) |
| deliverables with files and criteria | shared/intent-and-outline.adoc, The Deliverables | not shown | CR2-102: no outline section in the terminal (see #terminal) |
| the intent of an epic | shared/intent-and-outline.adoc, The Epic's Intent | not shown | CR2-102: no intent section in the epic view (compare V-epic~all, S24) |
| destination and done-when of an epic | shared/intent-and-outline.adoc, Destination and Done-When | not shown | CR2-102: no intent section in the epic view (compare V-epic~all, S24) |
| non-goals, open parts, each plan's criterion | shared/intent-and-outline.adoc, Non-Goals, the Unspecified, and Each Plan's Criterion | not shown | CR2-102: no intent section in the epic view (compare V-epic~all, S24) |
| the records in both clients | shared/intent-and-outline.adoc, In the Clients | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| sections in the plan view, a deliverable opened | shared/intent-and-outline.adoc, The Terminal | not shown | CR2-102: `plan` offers all, depth, activity, tokens, components, watch, changes, file, print; no key or option for intent; check M-running-work-intent.ready |
| the tab of the web app | shared/intent-and-outline.adoc, The Web App | limit | web app only by the document |
| a section that changed while open | shared/intent-and-outline.adoc, Live and One Step Away | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| what the contract carries | shared/intent-and-outline.adoc, What the Contract Carries | limit | describes no screen |
| the texts of both languages | shared/intent-and-outline.adoc, Texts | not shown | CR2-102: no intent section in the terminal (see #terminal) |
| what the clients do not do | shared/intent-and-outline.adoc, What the Clients Do Not Do | limit | describes no screen |
| decisions about this design | shared/intent-and-outline.adoc, Decisions of the Operator | limit | describes no screen |
| the ecosystems of this machine, chosen | shared/kit.adoc, The Ecosystems | not shown | CR2-260: no such step in onboarding.json and no such aspect of `config` |
| the kit of the machine | shared/kit.adoc, The Machine's Kit | not shown | CR2-332: no verb `kit` in the verb list |
| an item added: the intake | shared/kit.adoc, Adding an Item: the Intake | not shown | CR2-332: no verb `kit` in the verb list |
| the check refuses an item | shared/kit.adoc, The Check Refuses | not shown | CR2-332: no verb `kit` in the verb list |
| a suspicious item | shared/kit.adoc, A Suspicious Verdict | not shown | CR2-332: no verb `kit` in the verb list |
| the labels confirmed | shared/kit.adoc, Confirming the Labels | not shown | CR2-332: no verb `kit` in the verb list |
| a technology added | shared/kit.adoc, Adding a Technology | not shown | CR2-332: no verb `kit` in the verb list |
| the kit of a project | shared/kit.adoc, The Project's Kit | not shown | CR2-332: no `kit --project` in the verb list |
| the selection of an epic | shared/kit.adoc, The Epic's Selection | not shown | CR2-332: no `kit --epic` in the verb list |
| the kit of a task explained | shared/kit.adoc, A Task's Kit | not shown | CR2-332: no `kit explain` in the verb list |
| the texts of the kit | shared/kit.adoc, Texts | not shown | CR2-332: no verb `kit` in the verb list |
| what waits, most urgent first | shared/needs-and-find.adoc, The List of What Waits | row | S50, V-needs~all |
| the next page | shared/needs-and-find.adoc, The List of What Waits | row | V-needs~page-2, V-needs~wrong |
| nothing waits | shared/needs-and-find.adoc, The List of What Waits | row | V-needs~none |
| what each item blocks | shared/needs-and-find.adoc, What It Blocks | row | S50, S13 |
| plans, epics, projects by a name | shared/needs-and-find.adoc, Going to Work by Name | row | S52, V-find~number |
| nothing found | shared/needs-and-find.adoc, Going to Work by Name | row | V-find~none |
| an ended plan found by its name | shared/needs-and-find.adoc, Going to Work by Name | row | D140 |
| the find field at the prompt | shared/needs-and-find.adoc, The Terminal Client | row | N39, N40, T10-find |
| the texts of needs and find | shared/needs-and-find.adoc, Texts | row | S50, S52 |
| the devices with last use | shared/paired-devices.adoc, The List | row | V-web-devices~good |
| the devices of an onboarded machine | shared/paired-devices.adoc, The List | row | D141 |
| revoke one device | shared/paired-devices.adoc, Revoking | row | V-web-devices~revoke |
| the browser used on this machine | shared/paired-devices.adoc, Revoking | row | D142 |
| an unknown device | shared/paired-devices.adoc, Revoking | row | V-web-devices~wrong |
| the network listener turned off | shared/paired-devices.adoc, Turning the Network Listener Off | row | V-web-devices~listener-off |
| the page of a revoked browser | shared/paired-devices.adoc, A Revoked Page | limit | web app only by the document |
| the texts of the devices | shared/paired-devices.adoc, Texts | row | V-web-devices~good, U004 |
| all running work, one project | shared/plan-overview.adoc, Two Levels, Two Views | row | S13, N25 |
| a project with its counts | shared/plan-overview.adoc, A Project | row | S13, S25 |
| plans and epics as rows | shared/plan-overview.adoc, A Plan, an Epic | row | S13, N09 |
| plan and epic told apart | shared/plan-overview.adoc, Telling Them Apart | row | N09, S13 (variant 80-en-ascii) |
| ended work | shared/plan-overview.adoc, Ended Work | row | S16 |
| rows that change | shared/plan-overview.adoc, Live | row | M-running-work-overview.needs-changed, M-running-work-overview.needs-resolved, M-running-work-overview.plan-started, M-running-work-overview.plan-ending |
| where the operator left it | shared/plan-overview.adoc, Where the Operator Left It | row | D062 |
| the texts of the overview | shared/plan-overview.adoc, Texts | row | S13 |
| plan, phase, state, task, call | shared/plan-view.adoc, Levels | row | T9-leaf |
| the tabs of a plan | shared/plan-view.adoc, The Tabs of the Web App | limit | web app only by the document |
| planned, running, done, failed, not taken | shared/plan-view.adoc, The State of a Node | row | M-running-work-process.nested-3-deep, S20 |
| phase, sub-workflow, state told apart | shared/plan-view.adoc, Phase, Sub-Workflow, State | row | M-running-work-process.nested-3-deep |
| the tasks of a leaf | shared/plan-view.adoc, A Leaf | row | S22 |
| the worker at work | shared/plan-view.adoc, A Worker at Work | row | S21 |
| files and lines changed so far | shared/plan-view.adoc, Change So Far | row | S20, N17 |
| the changed files | shared/plan-view.adoc, The Changes | row | N17, N18 |
| the tokens so far | shared/plan-view.adoc, Tokens So Far | row | k-plan-t, M-running-work-process.tokens-partial |
| time and tokens against the bound | shared/plan-view.adoc, Against Its Bound | row | S20, k-plan-t |
| everything that happened to a plan | shared/plan-view.adoc, The Timeline | not shown | CR2-115: `plan timeline <plan_id>` is not registered (V-plan-timeline); no key of the plan view opens it |
| where it is | shared/plan-view.adoc, Where It Is | row | N15 |
| to the project, to the epic | shared/plan-view.adoc, Its Project and Its Epic | row | N19, S24 |
| a new version while it is open | shared/plan-view.adoc, Live | row | M-running-work-process.new-version |
| a revision asked from the chat | shared/plan-view.adoc, A Revision from the Chat | row | D143 |
| an ended plan | shared/plan-view.adoc, An Ended Plan | row | D072 |
| the texts of the plan view | shared/plan-view.adoc, Texts | row | S20 |
| being added, favourites, recent, all | shared/project-explorer.adoc, Favourites, Recent, All | row | S25 |
| setups not finished | shared/project-explorer.adoc, Being Added | row | M-projects-and-start-projects.being-added |
| state, counts, what waits | shared/project-explorer.adoc, A Project | row | S25 |
| the acts of a project | shared/project-explorer.adoc, Actions of a Project | row | N24 |
| the project page | shared/project-explorer.adoc, The Project Page in the Web App | limit | web app only by the document |
| release and unenrol | shared/project-explorer.adoc, Release and Unenrol | row | V-project-release~good, V-project-unenrol~good |
| letters and star of a project | shared/project-explorer.adoc, Favourites, Recent, Most Used | row | S25, M-running-work-identity.marks-chosen |
| the texts of the explorer | shared/project-explorer.adoc, Texts | row | S25 |
| the first steps | shared/project-onboarding.adoc, Steps | row | V-project-add~good, S40 |
| tile, letters and tone chosen | shared/project-onboarding.adoc, The Identity Mark | limit | web app form; the mock serves no mark in a project setup |
| the two consents that cost tokens | shared/project-onboarding.adoc, The Two Consents of Tokens | limit | mock: no roles and no descriptions step |
| the variables a build gets | shared/project-onboarding.adoc, The Build Environment | limit | mock: no enrolment step |
| a later run at the team step | shared/project-onboarding.adoc, A Later Run | row | D144 |
| what is missing until it is ready | shared/project-onboarding.adoc, Not Ready Yet | row | M-projects-and-start-projects.attention, M-projects-and-start-start.refused |
| a project that needs a repair | shared/project-onboarding.adoc, Not Ready Yet | limit | mock: no needs_repair state (projects-and-start.json) |
| the setup asks the operator | shared/project-onboarding.adoc, When the Setup Asks | row | N57 |
| several setups at once | shared/project-onboarding.adoc, Several Onboardings at Once | row | M-projects-and-start-projects.being-added |
| the texts of the setup | shared/project-onboarding.adoc, Texts | row | S40 |
| ended, started, waits, onboarded | shared/reports.adoc, What Reports There Are | row | V-reports~good |
| what, whose, when, how to open | shared/reports.adoc, What a Report Shows | row | S55 |
| the unread, grouped | shared/reports.adoc, The List | row | S17, S55 |
| everything is read; no report yet | shared/reports.adoc, The List | row | M-reports-and-system-reports.all-read, M-reports-and-system-reports.empty |
| the number of unread reports | shared/reports.adoc, On Entering a Client | row | D112 |
| a new report | shared/reports.adoc, While a Client Is Open | row | U011 |
| several reports at once, counted | shared/reports.adoc, While a Client Is Open | row | D145 |
| marked as read | shared/reports.adoc, Reading a Report | row | V-reports-read~good |
| read all, with nothing unread | shared/reports.adoc, Reading a Report | row | D146 |
| one report | shared/reports.adoc, The Detail | row | V-reports-open~good |
| the shape on the wire | shared/reports.adoc, The Wire Shape of a Report's Detail | limit | describes no screen |
| text of outside in a report | shared/reports.adoc, Untrusted Text | limit | mock: no report text with control characters was found (reports-and-system.json) |
| the texts of the reports | shared/reports.adoc, Texts | row | S17 |
| the texts of the sources | shared/starting-work-sources-texts.adoc, Texts | row | S35, M-projects-and-start-start.issue-failed |
| the texts of a start | shared/starting-work-texts.adoc, Texts | row | S35, N62 |
| the texts of the mark | shared/starting-work-texts.adoc, Texts of the Identity Mark | limit | web app only by the document |
| sources, then ready | shared/starting-work.adoc, Steps | row | T8-start |
| the list of sources | shared/starting-work.adoc, The List of Sources | row | S35, M-projects-and-start-start.sources |
| an epic from elsewhere | shared/starting-work.adoc, Adopting an Epic from Elsewhere | row | V-epic-add~adopt |
| a description | shared/starting-work.adoc, A Description | row | N61 |
| documents | shared/starting-work.adoc, Documents | row | U020, U021 |
| an issue: fetched, screened | shared/starting-work.adoc, An Issue | row | T8-issue |
| a lesson | shared/starting-work.adoc, A Lesson | row | U027 |
| local changes | shared/starting-work.adoc, Local Changes | row | U028 |
| a pull request | shared/starting-work.adoc, A Pull Request | row | U026 |
| the chat about the request | shared/starting-work.adoc, Chatting About the Request | row | U017 |
| title and id | shared/starting-work.adoc, Ready | row | N62 |
| an id that is not allowed | shared/starting-work.adoc, Ready | row | D147 |
| the mark of the new work | shared/starting-work.adoc, The Identity Mark | limit | web app only by the document |
| a landing that does not fit | shared/starting-work.adoc, A Landing That Does Not Fit | row | M-projects-and-start-start.local-changes |
| a recipe | shared/starting-work.adoc, A Recipe | row | V-recipe-run~good, U023 |
| the cut of an epic | shared/starting-work.adoc, The Decomposition | row | V-epic-review~good |
| left, then continued | shared/starting-work.adoc, Leaving and Coming Back | row | d-start-q, M-projects-and-start-start.entry-continue |
| the texts of a start | shared/starting-work.adoc, Texts | row | S35 |
| the texts of the system | shared/system-texts.adoc, Texts | row | S18 |
| the texts of the view | shared/system-texts.adoc, The View | row | S18, S54 |
| the texts of stopping and restarting | shared/system-texts.adoc, Acting on the Runtime | row | S37, V-runtime-restart~good |
| the texts of an upgrade | shared/system-texts.adoc, Upgrading | row | V-runtime-upgrade~good, V-runtime-upgrade~check |
| work figures and the steps of an upgrade | shared/system-texts.adoc, Work figures, the upgrade's checks, and the reload | row | S54, M-reports-and-system-system.restarting |
| the system view | shared/system.adoc, The System View | row | S18 |
| version, memory, disk, listeners | shared/system.adoc, The Runtime | row | S54 |
| plans, epics, tasks | shared/system.adoc, The Work | row | S54 |
| the workers | shared/system.adoc, Workers | row | S54 |
| jobs, slots and locks | shared/system.adoc, Jobs and Locks | row | S54 |
| calls and tokens per model | shared/system.adoc, The Models | row | S54, V-system~by-role |
| what is due, the last pass | shared/system.adoc, Cleanup | row | S54 |
| a figure that is not available | shared/system.adoc, A Figure Not Available | limit | mock: no system state marks a figure unavailable (reports-and-system.json) |
| figures that change | shared/system.adoc, Live | row | U043 |
| from a figure to what it counts | shared/system.adoc, One Step to What a Figure Counts | row | k-system-enter |
| window and grouping kept | shared/system.adoc, Where the Operator Left It | row | N31 |
| the state of the runtime in one line | shared/system.adoc, The State of the Runtime | row | M-reports-and-system-system.draining |
| the acts on the runtime | shared/system.adoc, Acting on the Runtime | row | N30 |
| a stop refused for a coding agent | shared/system.adoc, Who May | row | D148 |
| stop when done or now | shared/system.adoc, Stopping | row | S37 |
| what is left | shared/system.adoc, While It Stops | row | M-reports-and-system-system.draining |
| stopped now while it drains | shared/system.adoc, While It Stops | row | D149 |
| stopped, how to start | shared/system.adoc, Stopped, and Starting Again | row | M-reports-and-system-system.stopped |
| the restart | shared/system.adoc, Restarting | row | V-runtime-restart~good |
| the runtime did not come back in time | shared/system.adoc, Restarting | limit | mock: no such state (reports-and-system.json) |
| the upgrade | shared/system.adoc, Upgrading | row | V-runtime-upgrade~good |
| is there a newer version? | shared/system.adoc, Is There a Newer Version? | row | V-runtime-upgrade~check |
| upgrade when done or now | shared/system.adoc, Choosing to Upgrade | row | V-runtime-upgrade~good |
| the steps of the upgrade | shared/system.adoc, While It Upgrades | row | M-reports-and-system-system.restarting |
| an upgrade that failed | shared/system.adoc, When It Fails | limit | mock: no failed upgrade (reports-and-system.json) |
| a client of another release | shared/system.adoc, A Client of Another Release | limit | mock: no state with another release (reports-and-system.json) |
| a stop asked in another client, as a notice | shared/system.adoc, Several Clients, One Runtime | row | D150 |
| names from outside in the system view | shared/system.adoc, Untrusted Text | limit | mock: the system states hold no control characters (reports-and-system.json) |
| the requests | shared/system.adoc, The Requests | limit | describes no screen |
| the open points | shared/system.adoc, Open Points | limit | describes no screen |
| every screen in both languages | shared/texts-and-languages.adoc, Two Languages | row | S13 (variants 80-en, 80-de) |
| words never translated | shared/texts-and-languages.adoc, Glossary: Words That Are Never Translated | row | S13, S20 (variant 80-de) |
| sentences and labels | shared/texts-and-languages.adoc, How Texts Are Written | row | S45, N61 |
| acts and links as keys | shared/texts-and-languages.adoc, Acts and Links | row | N16 |
| hints and errors of a field | shared/texts-and-languages.adoc, Labels, Hints, Placeholders, Errors | row | T8-start, V-project-add~wrong |
| the letters of each language | shared/texts-and-languages.adoc, Keys and Packs | row | S28 (variant 80-de) |
| the names of phases and roles | shared/texts-and-languages.adoc, Phases and Roles | row | S20, S43 |
| the names of the kinds | shared/texts-and-languages.adoc, Kinds | row | S50 |
| title or id | shared/texts-and-languages.adoc, Titles and Ids | row | S13, S49 |
| times and durations | shared/texts-and-languages.adoc, Time and Duration | row | S13, V-plan-report~good |
| numbers of tokens | shared/texts-and-languages.adoc, Numbers: Tokens | row | k-plan-t, V-plan-report~tokens |
| the texts of the chat | shared/work-actions-chat-texts.adoc, Texts | row | S41, N58 |
| the texts of reviews and holds | shared/work-actions-review-texts.adoc, Texts | row | S33, S34 |
| the texts of the acts | shared/work-actions-texts.adoc, Texts | row | N16, N59, N60 |
| changed meanwhile | shared/work-actions-texts.adoc, common: Changed Meanwhile | row | M-onboarding-settings.conflict |
| automatic, common files | shared/work-actions-texts.adoc, An Epic's Settings | row | V-epic-auto~show, U032 |
| the acts by state | shared/work-actions.adoc, A Plan's Actions | row | N16, S23, U029 |
| where it holds | shared/work-actions.adoc, Pausing a Plan | row | V-plan-pause~good |
| ending a plan | shared/work-actions.adoc, Ending a Plan | row | N59 |
| merged, released, cancelled, aborted, abandoned | shared/work-actions.adoc, How a Plan Ends | row | S16 |
| the epic is told | shared/work-actions.adoc, The Epic Is Told | row | T7-pause |
| the settings of a plan | shared/work-actions.adoc, A Plan's Settings | row | S36 |
| plan settings changed in two clients | shared/work-actions.adoc, Changed in Two Clients at Once | limit | mock: only the machine settings have a conflict state (onboarding.json, settings.conflict) |
| the acts of an epic | shared/work-actions.adoc, An Epic's Actions | row | N22 |
| automatic | shared/work-actions.adoc, Automatic: On or Off | row | V-epic-auto~good |
| the settings of an epic | shared/work-actions.adoc, An Epic's Settings | row | U032 |
| is it through? | shared/work-actions.adoc, Archiving: Is It Through? | row | U033, V-epic-archive~good |
| ending an epic | shared/work-actions.adoc, Ending an Epic | row | V-epic-cancel~good |
| what holds a plan | shared/work-actions.adoc, What Holds a Plan | row | S33, U040, U041 |
| an act on a hold that is gone | shared/work-actions.adoc, What Holds a Plan | row | D151 |
| findings and watches | shared/work-actions.adoc, Reviewing Findings or Watches | row | S34, U038 |
| the chat | shared/work-actions.adoc, Chatting with the Planning Role | row | S41 |
| what the chat knows | shared/work-actions.adoc, What the Chat Knows | row | S41 |
| an act is pointed to, not done | shared/work-actions.adoc, Acts Stay in Their Views | row | U031 |
| what happened meanwhile | shared/work-actions.adoc, What Happened Meanwhile | row | D134 |
| the chat at a decision, a start | shared/work-actions.adoc, The Same Chat in Three More Places | row | S32, U017 |
| the chat about ended work | shared/work-actions.adoc, A Chat About Ended Work | row | U030 |
| the texts of the actions | shared/work-actions.adoc, Texts | row | N16 |

### The use cases

101 entries: 85 `row`, 13 `not shown`, 3 `web-only`.

| Use case | Where | Verdict | Rows, or the reason |
|---|---|---|---|
| UC-ONB-1 Onboard a Machine | 01-onboarding.adoc | row | S38, S39, T1-guided, T1-automatic, M-onboarding-onboard.mode, M-onboarding-onboard.summary, M-onboarding-onboard.completed, M-onboarding-entry.onboarding (resumed), M-onboarding-entry.unonboarded, u-ctrl-c-onboarding-step |
| UC-ONB-2 Onboard Automatically | 01-onboarding.adoc | row | T1-automatic, M-onboarding-auto.consent, M-onboarding-auto.scan, M-onboarding-auto.result |
| UC-ONB-3 Choose the Languages | 01-onboarding.adoc | row | S39, M-onboarding-language.choose, V-config-language, M-onboarding-language.reconfigure, M-fully-onboarded-language.reconfigure |
| UC-ONB-4 Enrol the Harnesses | 01-onboarding.adoc | row | M-onboarding-harness.* (consent, choose, probe, blocked, none, confirm, enrol, add, verify-profile, install-profile), V-config-harnesses, V-enrol-harness, V-client-install, V-client-update, V-client-remove, V-client-status (the bundles) |
| UC-ONB-4 Enrol the Harnesses | 01-onboarding.adoc | not shown | limit of the mock: the bundle step inside the enrolment (harness.bundle: change plan, weakened rules marked, applied per harness) is no state of the mock and no option of config harnesses; the client has only client install\|update\|remove |
| UC-ONB-5 Choose the Models for the Work | 01-onboarding.adoc | row | M-onboarding-catalogue.*, M-fully-onboarded-catalogue.reconfigure, V-config-models, V-catalogue |
| UC-ONB-6 Assign Models to the Roles | 01-onboarding.adoc | row | S43, M-onboarding-roles.*, M-fully-onboarded-roles.* (speech included), V-config-roles, V-roles-list, V-roles-show, V-roles-qualify |
| UC-ONB-6 Assign Models to the Roles | 01-onboarding.adoc | not shown | CR2-161: the escalation assignment of a role (nothing in config roles --help) and the quorum calibration (automatic share, constant baseline, corrected share); roles show prints one qualification only |
| UC-ONB-7 Choose Where Credentials Are Kept | 01-onboarding.adoc | row | M-onboarding-store.*, M-onboarding-wait.*, M-fully-onboarded-store.reconfigure, V-config-credentials, V-credentials-migrate |
| UC-ONB-8 Choose the Providers of the Machine | 01-onboarding.adoc | row | S56, M-onboarding-providers.*, M-onboarding-github.*, M-onboarding-sonar.*, V-config-providers, V-credentials-verify |
| UC-ONB-9 Choose How Plans Run by Default | 01-onboarding.adoc | row | S57, M-onboarding-defaults.*, M-fully-onboarded-defaults.reconfigure, V-config-plan-defaults |
| UC-ONB-10 Change the Machine's Settings | 01-onboarding.adoc | row | S42, T11-machine, V-config, V-config-show, V-config-set, V-config-consents, V-config-documents, V-config-cleanup, V-credentials-rotate, V-credentials-set, V-web-devices, M-onboarding-settings.* (conflict, withdraw included) |
| UC-ONB-10 Change the Machine's Settings | 01-onboarding.adoc | row | the diagram format has no verb; the generic key is the only way |
| UC-ONB-10 Change the Machine's Settings | 01-onboarding.adoc | not shown | CR2-260: a row for the diagram format (settings.diagrams-format), for the kit and for the ecosystems in the machine settings; config --help names none of the three |
| UC-ONB-11 Choose the Ecosystems | 01-onboarding.adoc | not shown | CR2-260: the whole step: ecosystems.consent, .scan, .choose; no config ecosystems, no step in the onboarding, no state in the mock, the word is nowhere in the client |
| UC-ENT-1 Enter and Connect | 02-entry.adoc | row | S01, S38, N45, N46, T15-web, V-web, V-web-enable, V-web-pair, V-web-open, V-web-qr, M-onboarding-entry.* (ssh-session, web-app, fresh-code, lan-conflict, lan-credentials), M-onboarding-web.pair, M-onboarding-web.paired |
| UC-ENT-1 Enter and Connect | 02-entry.adoc | row | the ways in printed over SSH, with a real SSH environment |
| UC-ENT-1 Enter and Connect | 02-entry.adoc | row | the ways in, each to copy: web copy exists in the console only |
| UC-ENT-2 Manage Paired Devices | 02-entry.adoc | row | V-web-devices (rename, revoke, others, listener-off), M-onboarding-entry.device-lifecycle, M-onboarding-entry.paired, M-onboarding-entry.stream-close |
| UC-ENT-2 Manage Paired Devices | 02-entry.adoc | row | the dialogue of one device: rename, revoke or back |
| UC-PLN-1 Follow a Plan Down to Its Parts | 03-plans.adoc | row | S20, S21, S22, N13-N20, V-plan, S51, M-running-work-process.*, k-plan-t (tokens), k-plan-n (not in this plan), k-plan-star, u-notice-planview |
| UC-PLN-1 Follow a Plan Down to Its Parts | 03-plans.adoc | row | c is bound in the plan view and missing in the key tour |
| UC-PLN-1 Follow a Plan Down to Its Parts | 03-plans.adoc | row | live, printed |
| UC-PLN-1 Follow a Plan Down to Its Parts | 03-plans.adoc | not shown | CR2-102, CR2-115: timeline (V-plan-timeline shows the missing verb), decision log, intent record with its criteria and verdicts, kit of the plan and its tasks, counters against their bounds, where its time went; neither plan --help nor the keys of the plan view have them. M-running-work-intent.ready therefore shows a plain plan view |
| UC-PLN-2 Decide What a Plan Asks | 03-plans.adoc | row | S28-S32, N47-N57, T4-answer, T4-from-overview, T5-parts, V-questions, V-answer, S02, N43, N44, u-notice-dialogue, u-answered-in-dialogue, M-running-work-decisions.* |
| UC-PLN-2 Decide What a Plan Asks | 03-plans.adoc | row | offered only where a role asked; Q-007 was asked by implement |
| UC-PLN-2 Decide What a Plan Asks | 03-plans.adoc | row | with an optional note; Q-007 allows one |
| UC-PLN-2 Decide What a Plan Asks | 03-plans.adoc | row | the other answer to a waiver request |
| UC-PLN-3 Design a Plan's Process | 03-plans.adoc | web-only | offered by the web app only; the terminal is to validate a unit file and place nothing: at most V-config-check shows that |
| UC-PLN-4 See What Runs, Across Projects | 03-plans.adoc | row | S13-S16, S19, S49, N01-N12, N32, V-plans, V-status, k-project-plans-tab (plans or epics), M-running-work-running_work.active, M-running-work-overview.*, M-running-work-work.* |
| UC-PLN-5 Follow an Epic | 03-plans.adoc | row | S24, N21, N22, V-epic, k-epic-*, M-running-work-control.epic, M-running-work-control.tokens |
| UC-PLN-5 Follow an Epic | 03-plans.adoc | row | another state of an epic: landing |
| UC-PLN-5 Follow an Epic | 03-plans.adoc | not shown | CR2-102: the epic's intent above its workstreams and each plan's done-when; the client never reads the intent |
| UC-PLN-6 Catch Up on What Happened | 03-plans.adoc | row | S17, S27, S55, N27, N28, N66, T6-report, V-reports, V-reports-read, V-reports-open, V-plan-report, k-reports-M (all read), M-reports-and-system-reports.* |
| UC-PLN-6 Catch Up on What Happened | 03-plans.adoc | row | a new report arrives with a quiet notice |
| UC-PLN-7 See What Needs You | 03-plans.adoc | row | V-needs, S15, S50, N01, N06, N36, N37, N63, T2-needs, M-running-work-overview.needs-changed, M-running-work-overview.needs-resolved |
| UC-PLN-8 Go to Work by Name | 03-plans.adoc | row | V-find, S52, N39, N40, T10-find, d-find-* |
| UC-PRJ-1 Onboard a Project | 04-projects.adoc | row | S40, V-project-add, V-project-setup, d-project-add-*, M-projects-and-start-enrol.*, M-projects-and-start-projects.being-added |
| UC-PRJ-1 Onboard a Project | 04-projects.adoc | row | a client started in a checkout proposes that checkout |
| UC-PRJ-1 Onboard a Project | 04-projects.adoc | row | not enrolled yet: continued by its entry id (rows use the folder name cui-parent, the mock knows ent-cui) |
| UC-PRJ-1 Onboard a Project | 04-projects.adoc | not shown | CR2-260: the project's kit (whitelist and tools confirmed), the checkout's own skills adopted, a module of a missing ecosystem named with its choice |
| UC-PRJ-1 Onboard a Project | 04-projects.adoc | web-only | only the identity mark: "accepts or changes the proposed mark in the web app" |
| UC-PRJ-2 Explore Projects | 04-projects.adoc | row | S25, S26, N23-N26, N64, V-projects, V-project, V-project-favourite, k-explorer-star, k-explorer-s (order), M-projects-and-start-projects.*, M-running-work-explorer.long-id, M-running-work-identity.marks-chosen |
| UC-PRJ-2 Explore Projects | 04-projects.adoc | row | orders the favourites; J and K are missing in the key tour |
| UC-PRJ-2 Explore Projects | 04-projects.adoc | row | + is missing in the key tour |
| UC-PRJ-2 Explore Projects | 04-projects.adoc | row | offers to be enrolled again |
| UC-PRJ-3 Release a Project | 04-projects.adoc | row | V-project-release, V-project-unenrol |
| UC-PRJ-4 Manage the Kit of Skills and MCP Servers | 04-projects.adoc | not shown | CR2-332: the whole use case: no kit verb, no kit row in config or project setup; the shared design promises a console command kit, 01-commands lists it as an open verb |
| UC-STA-1 Start a Plan | 05-starting-work.adoc | row | S35, N61, N62, T8-start, V-plan-add, d-start-*, u-lose-start, M-projects-and-start-start.sources, M-projects-and-start-start.entry-continue, M-projects-and-start-start.refused, M-projects-and-start-start.follow-up, M-projects-and-start-start.chat |
| UC-STA-1 Start a Plan | 05-starting-work.adoc | row | the chat over the entry entered |
| UC-STA-1 Start a Plan | 05-starting-work.adoc | row | a source removed again |
| UC-STA-2 Start an Epic | 05-starting-work.adoc | row | V-epic-add, M-projects-and-start-start.epic, M-projects-and-start-start.epic-adopt |
| UC-STA-2 Start an Epic | 05-starting-work.adoc | row | an epic of the ledger adopted |
| UC-STA-2 Start an Epic | 05-starting-work.adoc | not shown | CR2-332: start-epic.kit: the project's items kept or switched off for the epic |
| UC-STA-2 Start an Epic | 05-starting-work.adoc | web-only | only the epic's identity mark: "accepts or changes it in the web app" |
| UC-STA-3 Bring in Documents | 05-starting-work.adoc | row | M-projects-and-start-start.documents, V-config-documents |
| UC-STA-3 Bring in Documents | 05-starting-work.adoc | row | copy or move asked for a named document |
| UC-STA-3 Bring in Documents | 05-starting-work.adoc | row | written by others marked, from the dialogue |
| UC-STA-4 Bring in an Issue | 05-starting-work.adoc | row | T8-issue, M-projects-and-start-start.issue-failed, M-projects-and-start-start.rate-limited, M-projects-and-start-start.unscreened |
| UC-STA-4 Bring in an Issue | 05-starting-work.adoc | row | source-issue.grant: the issue of another repository |
| UC-STA-5 Run a Recipe | 05-starting-work.adoc | row | V-recipe, V-recipe-run, M-projects-and-start-start.recipe |
| UC-STA-5 Run a Recipe | 05-starting-work.adoc | row | a recipe with a parameter and its options |
| UC-STA-6 Decompose an Epic | 05-starting-work.adoc | row | V-epic-decompose, V-epic-review, V-epic-instruct, M-running-work-control.decomposition |
| UC-STA-6 Decompose an Epic | 05-starting-work.adoc | row | one plan of the draft: keep, edit, back |
| UC-STA-6 Decompose an Epic | 05-starting-work.adoc | row | add a plan in the operator's words |
| UC-STA-6 Decompose an Epic | 05-starting-work.adoc | not shown | CR2-161: drop a plan (EpicDecompositionDialogue says the contract has no such act), chat inside the review, the epic's intent and the points of its sources with where each landed |
| UC-STA-7 Adopt a Pull Request | 05-starting-work.adoc | row | M-projects-and-start-start.pull-request, M-projects-and-start-start.pull-request-not-open, M-projects-and-start-start.pull-request-flagged |
| UC-STA-7 Adopt a Pull Request | 05-starting-work.adoc | row | the pull request named in the dialogue |
| UC-STA-8 Bring in a Lesson | 05-starting-work.adoc | row | V-lesson-check, V-lesson-release, M-projects-and-start-start.lesson, M-projects-and-start-sources.lessons |
| UC-STA-8 Bring in a Lesson | 05-starting-work.adoc | row | the unclaimed lessons, chosen in the dialogue (d-start-l shows the list only) |
| UC-STA-9 Capture Local Changes | 05-starting-work.adoc | row | M-projects-and-start-start.local-changes, M-projects-and-start-start.local-changes-captured, M-projects-and-start-sources.git |
| UC-STA-9 Capture Local Changes | 05-starting-work.adoc | row | the preview and the question before they are added |
| UC-CTL-1 Control a Plan | 06-controlling-work.adoc | row | S23, S41, N07, N16, N58-N60, T7-pause, T7-from-view, T14-chat, V-plan-pause, V-plan-start, V-plan-cancel, V-plan-abandon, V-plan-chat, M-running-work-control.ready, M-running-work-control.pause, M-running-work-control.pause-withdrawn, M-running-work-control.chat |
| UC-CTL-1 Control a Plan | 06-controlling-work.adoc | row | pausing: start withdraws the pause |
| UC-CTL-1 Control a Plan | 06-controlling-work.adoc | row | a read-only chat, whose one proposal may be a follow-up plan |
| UC-CTL-1 Control a Plan | 06-controlling-work.adoc | row | an act the role names is never carried out from the chat |
| UC-CTL-2 Control an Epic | 06-controlling-work.adoc | row | V-epic-next, V-epic-auto, V-epic-archive, V-epic-cancel, V-epic-chat, V-epic-decompose, N22, M-running-work-control.epic, M-running-work-control.archive |
| UC-CTL-2 Control an Epic | 06-controlling-work.adoc | row | the most files a plan may share |
| UC-CTL-2 Control an Epic | 06-controlling-work.adoc | row | archive before the ledger has landed |
| UC-CTL-2 Control an Epic | 06-controlling-work.adoc | not shown | CR2-161: plans at once set to any value (only epic next --raise-scope, by one) and the epic's kit |
| UC-CTL-3 Review an Epic's Findings or Watches | 06-controlling-work.adoc | row | S34, V-epic-findings, V-epic-watches, V-plan-findings, V-plan-watches, d-findings-*, M-running-work-control.review |
| UC-CTL-3 Review an Epic's Findings or Watches | 06-controlling-work.adoc | row | an item dropped with a reason |
| UC-CTL-3 Review an Epic's Findings or Watches | 06-controlling-work.adoc | row | an item made a plan |
| UC-CTL-3 Review an Epic's Findings or Watches | 06-controlling-work.adoc | row | an item reshaped, old against new |
| UC-CTL-3 Review an Epic's Findings or Watches | 06-controlling-work.adoc | row | the remaining proposals, one confirmation |
| UC-CTL-3 Review an Epic's Findings or Watches | 06-controlling-work.adoc | row | epic watches is a dialogue in a terminal; V-epic-watches gives it no exit key |
| UC-CTL-4 Resolve What Holds a Plan | 06-controlling-work.adoc | row | S33, V-plan-resolve, M-running-work-control.holds, M-running-work-control.overdue, M-running-work-control.overdue-clears, V-accept-edit-plan |
| UC-CTL-4 Resolve What Holds a Plan | 06-controlling-work.adoc | row | an integrity hold accepted; V-plan-resolve names H-1, which the mock does not have |
| UC-CTL-4 Resolve What Holds a Plan | 06-controlling-work.adoc | row | overdue: observe now, cancel the run |
| UC-CTL-4 Resolve What Holds a Plan | 06-controlling-work.adoc | row | stalled, condition and failed landing held at once |
| UC-CTL-4 Resolve What Holds a Plan | 06-controlling-work.adoc | not shown | CR2-161, CR2-115: rebaseline for changed git metadata (no act of that name in the client) and the timeline beneath a hold (no plan timeline) |
| UC-CTL-5 Change a Plan's Settings | 06-controlling-work.adoc | row | S36, T11-plan, V-plan-settings, d-plan-settings-*, M-running-work-control.settings |
| UC-CTL-5 Change a Plan's Settings | 06-controlling-work.adoc | row | the plan's own roles through the aspect verb |
| UC-SYS-1 Manage the Runtime | 07-system.adoc | row | S37, N30, T12-system, T12-from-view, V-runtime, V-runtime-start, V-runtime-stop, V-runtime-restart, V-runtime-upgrade, V-drain, d-runtime-stop-*, M-reports-and-system-system.* |
| UC-SYS-2 See What the Runtime Is Doing | 07-system.adoc | row | S18, S54, N29, N31, V-system, k-system-p (per project), M-reports-and-system-system.* |
| UC-SYS-2 See What the Runtime Is Doing | 07-system.adoc | row | live, printed |
| UC-SYS-3 Clean Up | 07-system.adoc | row | S44, T13-cleanup, V-cleanup, V-sweep, V-config-cleanup, d-cleanup-*, M-reports-and-system-cleanup.* |
| UC-SYS-3 Clean Up | 07-system.adoc | row | ask me again later |
| UC-SYS-3 Clean Up | 07-system.adoc | row | ignore: kept for good |
| UC-SYS-3 Clean Up | 07-system.adoc | row | a kept item given back |
| UC-SYS-4 Teach the System from My Decisions | 07-system.adoc | not shown | CR2-332: the whole use case, although it is "offered by the terminal client only": no pm-operator decision-log export; 01-commands lists it as an open verb |

# Proposed plans

11 plans of at most six deliverables, put together by what a person would repair in one go, the most harmful first. Every finding stands in exactly one of them, or below under _Not worth a plan_. The last column names the finding of the web app's review (`WR2-…`, `02-second-ui-review`) that is about the same thing: there the two repairs belong together.

Order: as numbered. Plan 1 holds what cannot be taken back. Plan 2 comes before every other plan that touches printed output, since all of it goes through the same wrapping. The questions 1 to 4 below should be answered before any plan writes new sentences; plan 8, which puts the rest of the words in order, can then be done at any time. The small differences of weight, colour and sign stand last, because most of them fall away with the others.

The mock hides or feigns some faults; the finding says so where it does. Look at the same screen with a real runtime before building such a repair.

## Plan 1: What is done is what the person chose

The findings that let a person end, delete or record something without knowing it. They come first: here a wrong key has a consequence that no later screen takes back. (9 major, 28 minor)

**1. A value or an answer that is not offered is refused, and nothing is sent**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-011 | major | An option number that does not exist is recorded as the answer | - |
| CR2-012 | major | Own words given as an option are recorded without a read-back | - |
| CR2-024 | major | Option values that do not exist are taken and most are reported as done | - |
| CR2-162 | minor | `--pilot` was given and the line still says no | - |
| CR2-205 | minor | At "Record this choice?" the key 1 is taken like Enter and records | - |
| CR2-293 | minor | answer <n> refuses a line number of the needs list it offers | - |
| CR2-294 | minor | answer 2 without a list: "out of date" and "(unknown)" | - |

**2. Acts that cannot be undone ask first, by name and with what ends**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-005 | major | Acts that cannot be undone run from options without a consent | - |
| CR2-013 | major | Confirmation of an irreversible decision does not name the chosen option (*settled by #979*) | WR2-387 |
| CR2-017 | major | Cancelling an epic ends it at once without a question | - |
| CR2-021 | major | The release confirmation does not say that running plans end | - |
| CR2-103 | minor | Questions before ending a plan name neither plan nor consequence | WR2-127 |
| CR2-140 | minor | Menu entry Cancel… does not say it ends the epic | WR2-082 |
| CR2-163 | minor | Accept-edit does not say what accepting does | - |
| CR2-206 | minor | `config credentials --store file` asks Yes to a sentence about GitHub | - |
| CR2-207 | minor | `credentials verify` asks for a yes without a question | - |
| CR2-208 | minor | `credentials remove` sends the removal without asking (*settled by #979*) | - |
| CR2-295 | minor | Revoking this machine's browser is not marked as such | - |

**3. What cannot be done is refused before anything is asked**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-104 | minor | Unknown or wrong plans are asked about before they are refused | - |
| CR2-125 | minor | answer --no-input does not say how to answer | - |
| CR2-141 | minor | A refused drop ends the review and loses the reason | - |
| CR2-142 | minor | epic archive shows no check and asks nothing | - |
| CR2-164 | minor | `project release --force` is offered against the design | - |
| CR2-165 | minor | Unenrolling is offered while the project still runs work | WR2-172 |
| CR2-296 | minor | web devices revoke 99 asks for the position it was given | - |

**4. The answer after an act says what changed**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-006 | major | An aborted plan is reported as going on | - |
| CR2-025 | major | A setup step shows a check mark and asks nothing | - |
| CR2-105 | minor | A changed plan setting is not named in its confirmation | - |
| CR2-143 | minor | Finishing a review does not say what happens to open items | - |
| CR2-144 | minor | epic auto on does not say what it does or changed | - |
| CR2-145 | minor | epic instruct does not say whether the change is stored | - |
| CR2-146 | minor | After lesson release the lesson still waits for its release | - |
| CR2-209 | minor | Results of models, roles and providers do not say what was set | WR2-190 |
| CR2-261 | minor | Runtime acts answer with a bare status word | WR2-280 |
| CR2-262 | minor | After stopping now the client offers stop now and withdraw | WR2-244 |
| CR2-263 | minor | Upgrade when done does not say that it waits, or for what | - |
| CR2-297 | minor | web enable and web disable do not say what they did | - |

## Plan 2: Printed output holds together at the edge of the terminal

The client leaves the wrapping to the terminal, which breaks words, figures, commands and the pairing code. (1 major, 26 minor, 9 polish)

**1. The client wraps its own lines: between words, with the indentation of the line**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-298 | minor | Printed lines tear words, figures and commands at the terminal edge | - |

**2. The pairing code and long addresses stay whole and usable**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-039 | major | QR code is torn apart at 80 columns by its own URL | - |
| CR2-043 | minor | Pull request numbers cannot be clicked | - |
| CR2-210 | minor | In LANG=C at 80x24 the pairing QR is taller than the screen | - |
| CR2-299 | minor | web prints a paragraph of commands instead of the ways in | - |
| CR2-300 | minor | Pairing QR shows 127.0.0.1 without saying "this machine only" | - |

**3. Tables keep their columns, or become rows, at every width**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-044 | minor | Columns are ragged where the design aligns them | - |
| CR2-045 | minor | With LANG=C quotation marks and the retry sign become a question mark | - |
| CR2-106 | minor | At 60 columns the unplanned mark of a changed file is cut | - |
| CR2-126 | minor | With LANG=C the chat opened from a decision runs into one paragraph | - |
| CR2-166 | minor | The accept-edit table breaks at 80 and at 120 columns | - |
| CR2-167 | minor | German byte sizes use the English thousands comma | WR2-263 |
| CR2-264 | minor | With LANG=C the longer signs tear lines and shift columns | - |
| CR2-333 | polish | With LANG=C the sign of a sub-workflow has a stray backslash | - |
| CR2-334 | polish | In ASCII the German columns shift by one per umlaut | - |
| CR2-335 | polish | The first line of status is cut at 80 at every width | - |
| CR2-349 | polish | Rows of the changes are not in columns | - |
| CR2-368 | polish | Printed project rows end in a separator with nothing after it | - |

**4. Printed trees and lists hold the facts of the full-screen views**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-046 | minor | The status tree leaves out times and cuts the warning | - |
| CR2-047 | minor | The printed system view ends with a bare list of commands | - |
| CR2-048 | minor | Printed reports need three lines each and print the plan twice | - |
| CR2-049 | minor | plans --by epic shows the same screen as plans | - |
| CR2-050 | minor | The printed plan stops above the running step without saying so | - |
| CR2-168 | minor | The explorer's header lacks the counts | - |
| CR2-169 | minor | The printed list says "by name" and is not | - |
| CR2-336 | polish | The printed tree shows a bare count before each project | - |
| CR2-369 | polish | The count of enrolled projects includes a released one | - |

**5. Every line of help and of a result has a job**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-147 | minor | No screen lists an epic's settings | - |
| CR2-170 | minor | `accept-edit entry` does not exist | - |
| CR2-211 | minor | Help draws option names as yellow text | - |
| CR2-212 | minor | `config show` prints raw keys and values under a bare title | - |
| CR2-213 | minor | `config check` ends in bare class names | - |
| CR2-214 | minor | Catalogue members are not set under their record in English | - |
| CR2-265 | minor | Help names no allowed values and offers levels that do not exist | - |
| CR2-350 | polish | Help shows internal codes and descriptions that repeat the name | - |
| CR2-364 | polish | Recipe list says domain domain | WR2-164 |

## Plan 3: A plan and an epic tell their state

A held, pausing or ended plan looks like a running one; the epic leaves out what waits in it. (9 major, 25 minor, 5 polish)

**1. Held, waiting, pausing and paused are told apart everywhere, with the cause and the way on**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-007 | major | A held plan does not say what holds it, or since when | WR2-121 |
| CR2-008 | major | Enter on a held plan's waiting step answers "No open questions." | - |
| CR2-040 | major | Notice of a held plan or failed landing names an epic command (*settled by #980*) | - |
| CR2-107 | minor | plan resolve asks for a hold id and names no way to find it | - |
| CR2-108 | minor | A pausing plan reads as running | WR2-008 |
| CR2-215 | minor | A plan that waits for you is in no band | - |
| CR2-337 | polish | A paused plan says paused twice, in German with two words | - |
| CR2-395 | polish | A held plan is announced as 1 held | - |

**2. An ended plan shows its outcome, its end and its report, and offers only what still works**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-009 | major | An ended plan hides its outcome, its end and its report | WR2-229, WR2-315 |
| CR2-051 | minor | plans --ended without a project shows the running overview | - |
| CR2-052 | minor | Ended work does not say that older entries exist | - |
| CR2-053 | minor | Aborted and cancelled are both `abgebrochen` in German | - |
| CR2-054 | minor | Ended work at 80 hides why a plan was stopped | - |
| CR2-109 | minor | An ended plan offers Pause and End the plan | - |
| CR2-266 | minor | A finished plan without change says "no deliverables yet" | WR2-227 |

**3. The head of a plan and of an epic: one title, one place, the facts the design puts there**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-055 | minor | Plan and epic heads repeat or replace the title | - |
| CR2-056 | minor | The head of an epic leaves out what the design puts there | - |
| CR2-110 | minor | Activity and changes name their place differently from the plan view | - |
| CR2-267 | minor | Opening a report about a plan lands on its epic | WR2-226 |
| CR2-351 | polish | Selecting the plan's head doubles the path and leaves a stray cell | - |

**4. The printed epic says what the full-screen one says**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-018 | major | Needs in the epic view name the command just typed | - |
| CR2-148 | minor | Printed epic view cuts texts and a command | - |
| CR2-149 | minor | The printed epic head counts three needs and names none | - |
| CR2-150 | minor | Printed epic view leaves decided facts out | WR2-313 |
| CR2-151 | minor | Option --all shows nothing more | - |
| CR2-152 | minor | Token block lists 1.52 M of 3.86 M without a word | WR2-096 |

**5. The decomposition and the reviews can be opened, read and agreed**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-019 | major | The decomposition is only printed: no plan can be opened or agreed, a failed check names no way on | WR2-007 |
| CR2-020 | major | The watches review shows no watch, only a finish question | - |
| CR2-153 | minor | Numbers restart per workstream, so 1) names two plans | - |
| CR2-154 | minor | Prompt mark is printed twice | - |

**6. Tokens: never zero for not measured, one unit, the breakdown that was asked for**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-001 | major | --tokens and --components print the plain tree and no breakdown | - |
| CR2-002 | major | Tokens that were not measured are printed as 0 | WR2-224 |
| CR2-057 | minor | A token floor does not say what is not measured | - |
| CR2-058 | minor | "Tokens" is heading, line and sum at once | - |
| CR2-111 | minor | The token report glues figures and explains the wrong tasks | - |
| CR2-268 | minor | The token total has no label below the change map | - |
| CR2-269 | minor | The parts of a token count are printed as 0 although they are served | - |
| CR2-386 | polish | The Tokens line repeats start, end and pause of Ran | - |
| CR2-387 | polish | The token split changes the unit inside its bracket | WR2-360 |

## Plan 4: The overview: what waits and what runs, readable at 80 columns

The first screen of the client hides needs, cuts ages and says when something waits in a form that cannot be compared. (2 major, 36 minor, 4 polish)

**1. The filter finds everything that waits, and shows that it is on**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-003 | major | At 120 columns the filter leaves out needs behind "9 more" | - |
| CR2-059 | minor | Typing a filter and an applied filter look the same | - |
| CR2-060 | minor | A filter without a match leaves an empty screen without a word | - |
| CR2-301 | minor | Find field names neither Enter nor Esc | - |

**2. Every need can be read, reached and acted on**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-004 | major | What an act prints is covered by the view at once | - |
| CR2-061 | minor | Half the needs are hidden while half the screen is empty | - |
| CR2-062 | minor | The selection starts on a heading instead of the first need | - |
| CR2-063 | minor | Subjects in needs are cut to 15 cells at every width | WR2-079 |
| CR2-064 | minor | The same number names different needs in two lists | - |
| CR2-065 | minor | "7 more" stands for 14 hidden needs when a group is unfolded | - |
| CR2-066 | minor | An unfolded group shows the numbers 1 to 4 twice | - |
| CR2-067 | minor | Clean up and Renew carry their command in the id column | - |
| CR2-068 | minor | Key ! only selects a row instead of opening what waits | - |
| CR2-069 | minor | One decision row has no id and leads to the whole question list | WR2-036 |

**3. How long something waits: one form, never cut**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-070 | minor | The age of every need is cut with an ellipsis | - |
| CR2-071 | minor | Waiting time is a bare clock time for questions weeks old | - |
| CR2-270 | minor | One end, two ages: "71 d ago" and "2 months ago" | WR2-359 |
| CR2-302 | minor | Needs list: age cut, nothing bold to find the number by | - |

**4. The bands hold everything that runs or waits**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-072 | minor | The off-track plan is not marked at 80 columns | WR2-076 |
| CR2-073 | minor | Plans that run inside an epic are missing from Runs now | - |
| CR2-074 | minor | The off-track signal is the first thing cut from a task | WR2-078 |
| CR2-075 | minor | Without any project the overview proposes a plan that cannot start | - |
| CR2-396 | polish | The breakdown of what needs you is missing at 80 columns | - |

**5. Rows and trees at 80 columns: what comes first, where a level begins**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-076 | minor | A landing row names its kind twice at 80 columns | WR2-293 |
| CR2-077 | minor | German outcome merged is cut on wide screens with room | - |
| CR2-078 | minor | At 80 columns names and facts run into each other | - |
| CR2-079 | minor | At 80 columns the depth of the plan tree cannot be read | - |
| CR2-112 | minor | A step never shows when its earlier runs began and ended | - |
| CR2-171 | minor | At 80 columns the last activity of a project is cut away | - |
| CR2-172 | minor | A long project name pushes its state off the row unmarked | - |
| CR2-338 | polish | German details line at 120 loses the pull request | - |

**6. Empty, broken and unchanged views say so**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-080 | minor | A reversed cell stays at the right edge after moving | - |
| CR2-081 | minor | Key a does nothing on a running plan of the overview | - |
| CR2-082 | minor | The empty overview is one cut line drawn as a selected row | WR2-068 |
| CR2-083 | minor | The refusal in the status row runs two sentences together | - |
| CR2-084 | minor | plans --project prints "Nothing runs" and leaves out that it means one project | - |
| CR2-085 | minor | A project view without plans is blank and says nothing | WR2-068 |
| CR2-113 | minor | An opened activity entry is repeated as if it were another | - |
| CR2-114 | minor | Two selection bars stand on the screen while the menu is open | - |
| CR2-271 | minor | A system view that failed to load names no cause and offers keys that do nothing | - |
| CR2-339 | polish | "Nothing in all has ended yet." is no sentence | - |
| CR2-352 | polish | Views with only a message select it and offer Enter | - |

## Plan 5: Decisions, the chat and refusals: what a person is asked and told

A decision does not show what its answers mean, the chat sends and accepts at unexpected keys, and refusals have five shapes. (5 major, 27 minor, 6 polish)

**1. The question of a decision shows what each answer means**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-014 | major | Options hide their trade-off and consequences, also when irreversible | - |
| CR2-086 | minor | Only the German menu says why the plan is aborted | - |
| CR2-127 | minor | Asking for the evidence repeats the line already shown | - |
| CR2-128 | minor | A machine decision is headed `unknown` | - |
| CR2-129 | minor | Changing an earlier part does not say that a later one reopens | - |
| CR2-130 | minor | Setup and machine decisions offer none fits against the rule | - |
| CR2-155 | minor | Accepting the remaining items does not show their proposals | - |
| CR2-156 | minor | Keep asks a bare choice without its item or a default | - |
| CR2-360 | polish | The recommended option's arrow has no colour and no word | - |
| CR2-361 | polish | The waiver prompt refuses a key in other words | - |

**2. The chat: when a line is sent, and when a proposal is accepted**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-015 | major | Chat head says an empty line leaves; at the proposal it accepts | - |
| CR2-016 | major | Nothing says that a chat message is sent by an empty line | - |
| CR2-131 | minor | A message at an open proposal is refused without the reason | - |
| CR2-132 | minor | Rejecting a proposal is not confirmed | - |
| CR2-133 | minor | A reply still being written looks finished and cannot be stopped | - |
| CR2-134 | minor | changes prints nothing and says nothing | - |
| CR2-157 | minor | Chat on a finding opens on the whole epic without asking | - |
| CR2-362 | polish | Starting a new chat prints the line about the earlier one twice | - |

**3. One shape, one mark, one place for the remedy**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-026 | major | An act refused in the project list gives no visible answer | - |
| CR2-272 | minor | An unknown refusal sends the person to details that do not exist | WR2-062 |
| CR2-303 | minor | Refusals have five shapes, most without mark or fix | - |
| CR2-397 | polish | German gate title "Operatorische Aktionen" | - |
| CR2-398 | polish | The arrow before a fix is cyan in some refusals only | - |

**4. The refusal names the object and what is wrong with it**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-010 | major | plan without an id denies the two plans that run | - |
| CR2-115 | minor | plan timeline blames the valid plan id | - |
| CR2-158 | minor | recipe run with a wrong name answers with an internal name | - |
| CR2-159 | minor | Unknown or closed items get a refusal that names nothing | WR2-037 |
| CR2-216 | minor | Refusals explain themselves in words about codes and conditions | WR2-193 |
| CR2-217 | minor | "Role implement not found" where the roles could not be read | - |

**5. The remedy can be typed where the person is: in a shell or in the console**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-087 | minor | The questions list names no command to answer | - |
| CR2-116 | minor | --no-input stops without the option that answers | - |
| CR2-117 | minor | Refusals speak of a view and a list a shell lacks | - |
| CR2-273 | minor | After runtime stop two bare commands stand without a word | - |
| CR2-304 | minor | Fixes in the shell name console verbs without pm-operator | - |

**6. Without a terminal: the reason is said, and no option is missing**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-218 | minor | config and its aspects do not know --no-input | - |
| CR2-305 | minor | --tui on a dumb terminal opens the prompt without a word | - |
| CR2-306 | minor | pm-operator without a terminal ends without a word | - |
| CR2-353 | polish | plan in a pipe does not say why no view opens | - |

## Plan 6: Setting up the machine and changing its settings

The steps ask questions a person cannot read, and the settings do not say for whom they hold. (11 major, 34 minor, 1 polish)

**1. Each choice says how to choose, what is recommended, and what Enter takes**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-027 | major | A role without a model is offered for plain acceptance | - |
| CR2-028 | major | Steward's proposal ends in "Submitted?" with no reject | - |
| CR2-219 | minor | "Record this choice? [Enter]" hides the choice: in some steps Enter opens it, in others it records | - |
| CR2-220 | minor | Yes/no fields in a row hide default and state | - |
| CR2-221 | minor | Same act has different keys from step to step | - |
| CR2-222 | minor | Models consent reverses the answers and joins two questions | - |
| CR2-223 | minor | Consent to run everything shows an unfilled placeholder | - |
| CR2-224 | minor | Role proposal printed as raw program data | - |

**2. A check that fails names what failed, what was looked for and the remedy**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-029 | major | No harness found: neither what was searched nor what to install | - |
| CR2-030 | major | A failed harness check looks as if it were still running | WR2-017 |
| CR2-225 | minor | Checking the providers shows no single check and no date | WR2-020, WR2-208 |
| CR2-226 | minor | Failed provider says enter the token but offers no way | WR2-018 |
| CR2-227 | minor | Settings refusal names neither cause nor a remedy | WR2-062, WR2-152 |
| CR2-228 | minor | Harness problems listed without mark, fix or missing figure | - |
| CR2-229 | minor | Confirming harnesses or a profile shows almost no facts | WR2-190, WR2-192 |

**3. Tokens: never shown, their state said, the next step named**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-031 | major | The need to renew a credential leads to a help page | - |
| CR2-032 | major | `credentials status` shows a name and no status | WR2-020 |
| CR2-033 | major | On TERM=dumb a typed token stands on the screen in clear | - |
| CR2-230 | minor | `--no-input` says --add is unused although the next step takes it | - |
| CR2-231 | minor | `?1` is refused where it should explain the line | - |
| CR2-232 | minor | Token steps do not say what Enter does next | - |
| CR2-233 | minor | "Tokens: none" beside a question about a provider token | - |
| CR2-234 | minor | `credentials migrate` never names the move or the target store | - |
| CR2-235 | minor | A token typed where the token is announced stands on the screen in clear | - |
| CR2-236 | minor | The token screen says "Stored" before anything is stored | - |

**4. Consents: the list before the question, its true content, readable dates**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-034 | major | The withdraw question comes before the list it asks about (*settled by #979*) | - |
| CR2-035 | major | `config cleanup --plans 60` asks to keep durations it does not show | WR2-216 |
| CR2-237 | minor | The harness consent does not say what is looked for or run | WR2-209 |
| CR2-238 | minor | "No consent is remembered." stands under a list of two consents | - |
| CR2-239 | minor | Consent dates are raw timestamps and the consequence is said three times (*partly settled by #968*) | - |
| CR2-274 | minor | The consent for the version check leaves out who is asked and what is sent | - |

**5. The settings say for whom they hold and show one value for each**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-036 | major | The setting just changed is shown twice, with two different values | - |
| CR2-037 | major | Settings of one project look exactly like those of the machine | - |
| CR2-240 | minor | The documents question marks the old mode, not the chosen one | - |
| CR2-241 | minor | Bold and colour differ from one settings screen to the next | - |
| CR2-242 | minor | `plan settings` ends in four equal lines "Change a value:" | - |
| CR2-243 | minor | Changing the store or harnesses again shows ids instead of names | - |
| CR2-244 | minor | Dictation is shown as Off right after it was allowed | - |
| CR2-374 | polish | Documents, devices and cleanup stand under the heading Tokens | - |

**6. The step bar, the status line and the way to the web agree with each other**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-245 | minor | Leaving a setting promises that Enter continues the setup | - |
| CR2-246 | minor | Step counter contradicts the step it names | WR2-181 |
| CR2-247 | minor | Two status lines on one screen contradict each other | - |
| CR2-248 | minor | Web app stays preselected where no browser can open | - |
| CR2-249 | minor | Finished setup work keeps its spinner and never gets a check mark | WR2-191 |
| CR2-250 | minor | The status line calls the running runtime unknown | - |
| CR2-307 | minor | The entry question offers ? and then explains nothing | - |

## Plan 7: Projects, and starting a plan or an epic

The project list calls a project ready that is not, the setup of an enrolled one does not ask what to change, and a start does not say what is about to run or why it may not. (2 major, 34 minor, 2 polish)

**1. The state of a project is one thing on every screen**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-022 | major | `project <id>` reports no work for a busy project | - |
| CR2-173 | minor | A project whose readiness is not served is called ready | - |
| CR2-174 | minor | Project rows show the technical key of a setup need | - |
| CR2-175 | minor | The filter lists the same project twice | - |
| CR2-176 | minor | The empty explorer names a key text that is not there | WR2-333 |
| CR2-177 | minor | The printed project list uses other project names than the view | - |

**2. The setup of a project that is already enrolled asks what to change**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-178 | minor | Setup of an enrolled project does not ask what to change | - |
| CR2-251 | minor | `?` repeats the title and explains nothing | - |
| CR2-252 | minor | Leaving a project setup does not say which project | - |
| CR2-253 | minor | A finished project setup names no next act | - |
| CR2-308 | minor | Enter opens a project setup without naming it as one | - |
| CR2-375 | polish | "set up up to step" doubles a word | - |

**3. The last step before the start shows what the plan gets: id, title, settings, sources**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-179 | minor | Editing the title shows it as empty | WR2-169 |
| CR2-180 | minor | Ready step leaves out what the plan starts from | - |
| CR2-181 | minor | A recipe that cannot run still offers to go on | - |
| CR2-182 | minor | The ready lines show another id than the plan gets (*settled by #980*) | - |
| CR2-183 | minor | A recipe that asks for a request does not say so | - |

**4. A start that is refused says why and names the way on**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-023 | major | `plan add` on a project that is not ready does not say so | - |
| CR2-184 | minor | An epic that could not be adopted is offered without a hint | - |
| CR2-185 | minor | A claimed lesson does not say which plan claims it | - |
| CR2-186 | minor | A rate limit is given as a raw number of seconds | - |
| CR2-187 | minor | A refused start names no command for the way on | - |
| CR2-188 | minor | A lesson claimed meanwhile offers no other lesson | - |
| CR2-254 | minor | The plan choice shows wire words, also in German | - |

**5. Adding a source: a list to choose from, what it holds, more than one**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-189 | minor | Source keys do not count lessons and changed files | - |
| CR2-190 | minor | Removing a source asks for a number the list does not show | - |
| CR2-191 | minor | Issue and pull request rows lack number and address | - |
| CR2-192 | minor | After an issue or a lesson no second one is offered | - |
| CR2-193 | minor | The choice of an epic shows "?" twice and no question | - |
| CR2-194 | minor | Sources of a start are hard to tell from their remarks | - |
| CR2-195 | minor | A failed source hides the other sources and the step | - |

**6. Each source is described as what it is**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-196 | minor | Start prompts are printed twice | - |
| CR2-197 | minor | The reason for missing keys speaks of another plan | - |
| CR2-198 | minor | Own local changes are marked untrusted | - |
| CR2-199 | minor | A follow-up does not say what it follows | - |
| CR2-200 | minor | The landing is named by its wire key | - |
| CR2-201 | minor | A pull request is explained as local changes | - |
| CR2-370 | polish | A start without input still prints the question | - |

## Plan 8: One word for one thing, in English and in German

German screens keep English words, and both languages use two words for one thing. The start is one list of words. (17 minor, 20 polish)

**1. What the client writes itself is German on a German screen**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-088 | minor | German print translates a command that must be typed as it is | - |
| CR2-118 | minor | German screens keep English state words, values and help | WR2-023, WR2-107, WR2-230 |
| CR2-255 | minor | German help is mostly English | - |
| CR2-256 | minor | German has two words, or two genders, for one thing: Finding, Task, Report, Token, Harness | - |
| CR2-275 | minor | Cleanup prints raw step names in both languages | - |
| CR2-276 | minor | German reports say "keine von dir angehalten" for no pause | - |
| CR2-309 | minor | The native binary writes German dates and numbers in the English way | - |

**2. Work: plan, epic, landing, review, end**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-089 | minor | Questions keep wire words and uneven columns | WR2-107, WR2-023 |
| CR2-090 | minor | The printed plan shows wire words for some states | - |
| CR2-091 | minor | A merge has three German words | - |
| CR2-119 | minor | End the plan in the menu, cancel in the shell and result | WR2-082 |
| CR2-160 | minor | One plan status has two words | - |
| CR2-340 | polish | One German refusal says Sie, all others du | - |
| CR2-341 | polish | Done has three German words | - |
| CR2-342 | polish | The landing is Abschluss, and the verb is landet | - |
| CR2-365 | polish | German findings review names the planning role and dropping two ways | - |
| CR2-366 | polish | The kind epic stays lower case on German screens | WR2-317 |

**3. Machine: runtime, settings, setup, enrolment, consent**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-202 | minor | German names the enrolment of a project with four words | WR2-167 |
| CR2-257 | minor | German names withdrawing a consent with three different words | - |
| CR2-277 | minor | German uses "angehalten" for paused and for the runtime stopping | WR2-092, WR2-123 |
| CR2-278 | minor | One stopping runtime is called draining, stopping and Stopping when done | - |
| CR2-371 | polish | The setup of a project is also called its onboarding | WR2-344 |
| CR2-376 | polish | Two plan settings have two German names | - |
| CR2-377 | polish | Settings are also called Configuration and Config | - |
| CR2-378 | polish | German calls this machine Maschine and Rechner | - |
| CR2-379 | polish | The first setup screen calls the runtime a server | - |
| CR2-388 | polish | German calls the cleanup durations Laufzeiten and Fristen | - |
| CR2-389 | polish | German system view: 3 läuft, and two words for queued | - |

**4. Spelling, number and capitals**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-310 | minor | German [aktualisiert] reads as already done | - |
| CR2-343 | polish | One task is counted in the plural | - |
| CR2-344 | polish | Open Questions is the one title in capitals and counts pending | - |
| CR2-354 | polish | German key lines mix two verb forms in one line | WR2-312 |
| CR2-372 | polish | A search without a match quotes the text in two ways | - |
| CR2-380 | polish | The line after leaving names dialogues as noun, sentence or question | - |
| CR2-381 | polish | The same answers are written with a capital or without | - |
| CR2-382 | polish | German writes Web-Zugang and Webzugang for the same line | - |
| CR2-399 | polish | The id is written id, Id and ID; German also says Kennung | - |

## Plan 9: The console: Tab, history, notices, help

The prompt is where a person starts. It gives candidates without order, a history search that does not show what it found, and notices that lead astray. (1 major, 27 minor, 6 polish)

**1. Tab lists what fits here, with its title, and asks in the client's own words**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-135 | minor | answer offers plan ids among the decisions | - |
| CR2-311 | minor | Completion candidates lack title, state or order | - |
| CR2-312 | minor | Headings of the completion do not say what the list is | - |
| CR2-313 | minor | Tab asks a question in English instead of listing | - |
| CR2-314 | minor | With NO_COLOR the list of candidates is still coloured | - |
| CR2-315 | minor | At 80 columns the completion list leaves out its end | - |
| CR2-316 | minor | On TERM=dumb Tab does nothing and says nothing | - |
| CR2-317 | minor | After a sub-verb Tab offers options only and types dashes | - |
| CR2-318 | minor | Tab offers system --by two values it does not have, and it takes them in silence | - |
| CR2-319 | minor | The second Tab picks an option and drops headings and order | - |
| CR2-400 | polish | The typed letters are cyan in the completion list | - |

**2. The history search shows what it found**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-041 | major | History search never shows the command it found | - |
| CR2-320 | minor | The right arrow in the history search leaves "OC" on the prompt | - |

**3. A notice names its object and the command that leads to it**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-136 | minor | A chat notice is printed onto the open prompt line | - |
| CR2-321 | minor | Report notice names neither the plan nor its command | - |
| CR2-322 | minor | Notice of several reports prints a raw data structure | - |

**4. Help and key overlays give each key its act**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-092 | minor | The key overlay merges keys and gives wrong acts at 80 | - |
| CR2-093 | minor | End and Home can act as the keys 4 and 1 | - |
| CR2-120 | minor | The plan's head offers a chat key that means something else | - |
| CR2-121 | minor | Esc is offered as back where there is no way back | - |
| CR2-203 | minor | Key E does nothing in project list and system view | - |
| CR2-279 | minor | System help calls p "switch project", the footer "per project" | - |
| CR2-323 | minor | help lists tui as a shell verb and web twice | - |
| CR2-355 | polish | Help overlay tears keys from acts and lists c on a running plan | - |
| CR2-356 | polish | PgUp and PgDn close an open act list | - |
| CR2-367 | polish | Help overlay continues a wrapped line under the group names | - |
| CR2-401 | polish | Keys act behind the help box, which offers only Esc | - |

**5. The greeting gives advice that helps**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-324 | minor | Exit hint counts waiver requests as questions | - |
| CR2-325 | minor | The greeting's advice cannot help directly after opening | - |

**6. Prompts have one form: default, help and way out**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-122 | minor | ? at the hold's question closes it as if answered no | - |
| CR2-123 | minor | A question mark is taken as the reason for ending a plan | - |
| CR2-137 | minor | Prompts leave out the default, the help or the way out | - |
| CR2-326 | minor | The list of offered keys leaves out keys that work | - |
| CR2-402 | polish | The find prompt refuses ? and names nothing for Enter | - |

## Plan 10: What changes while the person looks

A runtime that is gone reads as a refusal, and leaving a dialogue has four endings. (1 major, 18 minor, 5 polish)

**1. A view keeps its place when the window changes, and says what it needs when that is too small**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-280 | minor | Reports does not open in a narrow window, and the reason is cut off | - |
| CR2-327 | minor | A change of the window size moves the selection to another entry | - |
| CR2-345 | polish | Below the smallest size an open view goes on without its counts | - |

**2. The runtime is gone: say so, keep the last picture, name the way back**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-042 | major | With the runtime gone, views say it refused and advise an update (*partly settled by #979*) | - |
| CR2-094 | minor | A lost event stream is not shown while reads still work (*settled by #979*) | - |
| CR2-328 | minor | Without a runtime the prompt names no way to get it back | - |

**3. What happened in the meantime is named, also in an open dialogue**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-095 | minor | After a lost connection the closing line says nothing arrived | - |
| CR2-096 | minor | The closing line does not say which decision arrived | - |
| CR2-138 | minor | A decision answered or withdrawn elsewhere stays open and then "does not exist" | - |

**4. A watch keeps printing until it is ended**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-097 | minor | status --watch prints once and ends | - |
| CR2-281 | minor | system --watch prints once and never again | - |
| CR2-282 | minor | status says running while the console says stopping | - |
| CR2-357 | polish | The watched plan looks like a finished print | - |

**5. Leaving a dialogue or the prompt: one line, one exit code**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-124 | minor | An empty reason throws the person out of the cancellation | - |
| CR2-258 | minor | Ctrl+D in the settings is reported as a failure | - |
| CR2-259 | minor | Four dialogues are left without a word | - |
| CR2-329 | minor | With TERM=dumb Ctrl+C at the prompt ends the console and drops the typed line | - |
| CR2-330 | minor | Ctrl+C while a command loads ends the whole console | - |
| CR2-331 | minor | Leaving a dialogue ends with 0, 1, 3 or 130 by dialogue | - |
| CR2-403 | polish | After a Tab list one Ctrl+C prints the exit hint twice | - |

**6. Pasted and long text is shown as it was taken, and a sent message as sent**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-139 | minor | After a message is sent nothing says that the reply is on its way | WR2-381 |
| CR2-204 | minor | A pasted description shows only its first line as stored | - |
| CR2-363 | polish | A pasted text leaves a garbled first line | - |
| CR2-373 | polish | A long line with wide characters is torn while typing | - |

## Plan 11: Reports, system and cleanup; one weight, one colour, one sign for one thing

What the figures stand for, and what a cleanup will take away, is not always said. The last two deliverables go over the shared parts of the design, where most of the small differences come from. (1 major, 14 minor, 13 polish)

**1. A report's subject and its decisions can be read, and every report reached**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-283 | minor | Two unread reports are counted but cannot be reached full screen | - |
| CR2-284 | minor | The older page offers "read --all", which marks the first page | - |
| CR2-285 | minor | A report's subject is cut although there is room | - |
| CR2-286 | minor | The completion report names a decision and not its answer | WR2-024 |
| CR2-390 | polish | After marking a report read, head and list count differently | - |

**2. Cleanup shows all it will delete, and its next act**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-038 | major | The cleanup job lists only the plans of all it will delete | WR2-026 |
| CR2-287 | minor | The printed cleanup job names no next act and no durations | WR2-234 |
| CR2-288 | minor | Ignoring the job counts 3 items of 20 | - |
| CR2-289 | minor | A project's cleanup durations do not say which are its own | - |
| CR2-391 | polish | A listing warns "This acts on the whole job" | - |

**3. The system view follows the chosen grouping**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-290 | minor | System view by role keeps a model line of the old grouping | - |
| CR2-291 | minor | The lifecycle state scrolls away before it can be read | - |

**4. Client and find results say where they are and what comes next**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-098 | minor | Find results lack the place and the matched number | - |
| CR2-292 | minor | Client verbs name neither the harnesses nor the next step | - |

**5. Bold: the footer's keys, the heading, the number that is sought**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-099 | minor | Footer keys are not bold | - |
| CR2-100 | minor | Group names of the overview are not bold at 80 columns | - |
| CR2-346 | polish | The sign for what needs you is not bold | - |
| CR2-383 | polish | With NO_COLOR the help loses its bold too | - |
| CR2-384 | polish | Dialogue titles have three weights | - |
| CR2-385 | polish | The act that Enter takes is bold in some dialogues only | - |
| CR2-392 | polish | Stop asks in plain type, restart and upgrade in bold | - |

**6. A sign has one colour and one meaning**

| Finding | Severity | What | In the web app too |
|---|---|---|---|
| CR2-101 | minor | With LANG=C running and paused differ by one stroke | - |
| CR2-347 | polish | With LANG=C the arrow keys read as Ctrl+V or the letter v | - |
| CR2-348 | polish | The sign ! is red for a failed landing and yellow elsewhere | - |
| CR2-358 | polish | The warning sign of an off-track worker has no colour | - |
| CR2-359 | polish | The success mark is green, uncoloured or missing by verb | - |
| CR2-393 | polish | In ASCII the plus sign means plan and done | - |
| CR2-394 | polish | The sign ▸ means a plan here and a closed branch there | - |

## Not worth a plan

| Finding | Severity | What | Reason |
|---|---|---|---|
| CR2-102 | minor | The terminal shows no intent and no outline of a plan or an epic | Not a repair but a feature still to be built, and already in the backlog of this repository (doc/plans/README.adoc, the row on intent, outline and their checks in both clients). |
| CR2-332 | minor | Verbs the design names do not exist: kit, decision-log export and others | A decision for each verb comes first; 01-commands.adoc, The Verbs, names the owner and lists them as open. See question 5. |
| CR2-260 | minor | The machine setup has no ecosystems, no kit and no format for diagrams | Belongs to the kit (see the line above); there is nothing to repair on the screens that exist. |
| CR2-161 | minor | Four acts the use cases promise have no way in the terminal | Each act needs its contract with the runtime first; the use cases are the place to decide whether the terminal gets them. See question 5. |

## Questions for the operator

Each asks for one decision. In the first four, two places of the design contradict each other, or one word of it stands for two things; the review cannot say which place is right. Questions 2 and 3 touch words that the first review decided (terminal-assessment-2026-12.adoc:1481 and :1677); they are asked only because the shared texts and the web app say otherwise since.

1. **What does "hold" mean?** `plan pause` asks "Where does fix-relay hold?" and "then the plan holds", while `held` is the other state, in which a condition stops the plan (19-actions.adoc:109-112 against texts-and-languages.adoc:135). *Recommendation:* "When should fix-relay pause?" and "then the plan pauses"; keep hold and held for the condition alone.
2. **One word or two for "Release"?** The same word lifts a hold on a plan and gives a project up for good. The shared texts give the need the word "Unblock" (needs-and-find.adoc:165), which the web app uses and the terminal does not, and ask for one key per concept in both clients (texts-and-languages.adoc:136). The first review decided "Release / Lösen" for the notice of a hold (terminal-assessment-2026-12.adoc:1481); the question is whether that stays. *Recommendation:* "Unblock" for the hold in both clients, which is also the name of its group in the overview; "Release" for the project only.
3. **What is "waits"?** The band `‖ Waits` holds the paused plans; the key `! what waits` in the same view opens what needs the person, and the state `waiting` reads "waiting for you" (shared/epic-view.adoc:133). So the one word stands for work that waits for the person and for work that the person has paused. The first review decided "Waits / Wartet" for the band (terminal-assessment-2026-12.adoc:1677); the band stays, and the question is about the key. *Recommendation:* `! what needs you` and `! was dich braucht`, the words of the heading it leads to.
4. **"phase init" or "init"?** The glossary forbids the kind in front of the name (texts-and-languages.adoc:166), the plan view draws it (16-plan-view.adoc:32). *Recommendation:* the name alone; each row gains six cells at 80 columns.
5. **Which of the fourteen open verbs does the terminal get?** 01-commands.adoc:190 lists them with "its verb with its options, or its removal, decided per verb" (CR2-332); four acts of the use cases have no way either (CR2-161). *Recommendation:* build `kit`, whose design is agreed, and the export of the decision log, which no other client offers. Take `waive`, `decline`, `unwaive` and `waivers` out, since `answer` does their work. Leave `plan timeline` until the engine records it, as the web app's review recommends too.
6. **What does Enter do at a proposal in the chat?** Two decided rules meet on one screen: an empty line leaves the chat, "also at Accept?", and Enter accepts (19-actions.adoc:463 and :467). Today it accepts, against the head of the same screen (CR2-015). *Recommendation:* Enter accepts, as at every other prompt; the head's sentence about the empty line goes away while a proposal is open, and the prompt names `q) leave`. Beside it, the rule that an empty line sends a message needs a word on the screen (CR2-016).
7. **What does an open view do when the window becomes too small?** The design decides only that a view does not open below 60×20. *Recommendation:* the view stays, and shows one line with the size it needs until the window has grown again (CR2-345).
8. **Who writes the words the runtime serves?** The web app's review asks this as its question 2, and the terminal needs the same answer: many English words on German screens come out of the served record (CR2-118). *Recommendation:* as there: the runtime serves a key with its values, the client writes the sentence.

# Consistency

The same thing compared on every screen that shows it, printed and full screen, in English and in German. The tables were read from the exact text of the captures at 80 columns, the footers and single lines also at 120. "Seen in" names rows of [coverage.md](coverage.md); a row without a state is its main state.

The last column says `ok` when the thing is the same everywhere or the difference has a reason, which it then names. Otherwise it names the finding. Titles, descriptions and options of plans are data of the mock and are not judged.

## 1. Objects: name, id, heading

| Object | Screen | How it is drawn | Seen in | Verdict |
|---|---|---|---|---|
| Plan | overview, project view | title, in the project view after its sign: `▸ plan  Fix Relay Transport` | S13, D062, N10, N19 and 4 more | ok |
| Plan | plan view, full screen | title in path and head: `… › Relay Hardening › Fix Relay Transport › TASK-003` | N14, S20, D143, N16 and 17 more | ok |
| Plan | plan view, full screen, plan served without a title | id: `… › relay-hardening › relay-cursor-order › phase execute` (nothing else to show) | S33, D104 | ok |
| Plan | plan view, printed | id only: `fix-relay · execute · running`, path `pm-mcp-clients › relay-hardening › fix-relay` | S51, U006, V-plan~print, V-plan~tokens and 7 more | CR2-055 |
| Plan | activity and changes | `Fix Relay Transport › execute.envelope › TASK-003`; printed `fix-relay · TASK-003` | S21, D066, D067, D069 and 6 more | CR2-110 |
| Plan | epic view, its plans | ids (`relay-cursor-order`), only the shipped one by title (`Reconnect backoff`); printed all by id | S24, N22, V-epic~good | CR2-160 |
| Plan | head of a question or a waiver | id after its kind: `Question Q-007 · plan fix-relay · execute · …` | D055, D058, D059, N47 and 11 more | ok |
| Plan | needs and status, printed | kind, then the title cut to 15 cells: `plan     Fix Relay Tran…` | S50, S49, N36, N37 and 6 more | CR2-063 |
| Plan | ended work | the served name in both forms: `▸ plan  fix-relay-v1`, `plan  fix-relay-v1` | S16, N32, D063, V-status~ended and 1 more | ok |
| Plan | reports, completion report | id: `▸ relay-docs`, `rep-0144   relay-docs`, `fix-relay · completion report` | S17, S55, D113, D114 and 6 more | ok |
| Plan | find | kind, title, then the command with the id: `opens with plan fix-relay` | S52, N40, V-find~good, V-find~number and 1 more | ok |
| Epic | overview, needs, path of a plan | title: `Relay Hardening` | S13, S15, S50, S20 | ok |
| Epic | epic view, both forms | id in path and head: `relay-hardening · epic` | S24, N22, N28, V-epic~good and 4 more | CR2-055 |
| Epic | project view by epic; reports | `◇ epic  Relay Hardening`; `◇ relay-hardening` | D062, S17, D113, N66 | ok |
| Project | everywhere | id, first in the path; a favourite with `★ pm-mcp-clients` | S25, D074, S51, N28 | ok |
| Project (enrolled) | German refusal, empty list, unenrol question | `Das Projekt ist nicht eingetragen`, `Trage das Projekt zuerst ein` against `Noch ist kein Projekt registriert`, `Hebe die Registrierung des Projekts auf?` | V-epic-add~wrong, V-plan-add~wrong, S26, D081 (de) | CR2-202 |
| Need | overview | number, act, subject: `1 Decide        8 Waive Fix Relay Transport` | S13, N01, N02, D060 | ok |
| Need | needs, full screen | number, act, id, subject, scope, age, command, under group headings | S15 | ok |
| Need | needs and status, printed | number, act, id, scope, subject, age, command, without groups; one running number serves `answer <n>` | S50, S49, N36, N38 | ok |
| Need | Clean up, Renew | the command stands in the column of the id | M-running-work-overview.setup-only | CR2-067 |
| Need | a decision of a plan | listed twice, once with `Q-009`, once without an id and with the command `questions` | S15, S50, N36, N37 | CR2-069 |
| Question | dialogue, list, needs, leaving line | always with its id: `Q-007` | D055, D058, N47, N50 and 7 more | ok |
| Waiver | dialogue, list | `Waiver request WR-2 · plan fix-relay · …`; `waiver request: CI check` | S31, D059, N53, V-questions~good and 4 more | ok |
| Report | full screen against print | full screen the subject only (`Enter` opens it); print with the id its command needs: `rep-0144 … reports open rep-0144` | S17, S55, V-reports~good, V-reports~project | ok |
| Device | `web devices`, revoke | label, then id: `Firefox on mbp-oliver   dev-1`, `Revoke Safari on iPad? (dev-2)` | M-onboarding-web.paired, D053, V-web-devices~good, V-web-devices~revoke and 2 more | ok |
| Credential | settings; `credentials status` | `github   GitHub · fine-grained · ⚠ expires in 9 days`; `entry  GitHub` | D010, V-credentials-status~good | CR2-032 |
| Harness | onboarding, settings | product name: `Claude Code` | D010, D043 | ok |
| Harness | system, reports, plan view | short name: `claude`, `claude:opus-4.5`, `claude sonnet`; drawn so in 25-system.adoc:66 and 24-reports.adoc:182 | S54, D118, D114, S20 and 13 more | ok |
| Role | system, plan view, reports | the role word in lower case: `implementer`, `module-tester` | S54, S51, D114, D143 and 20 more | ok |
| Runtime | greeting, status, system | `pm-mcpd 0.9.1` | S44, S49, S54, N45 | ok |
| Phase | overview, head of a plan, question | the bare word: `execute` | S13, S20, D055, D065 | ok |
| Phase | tree and path of the plan view | with its kind: `phase execute`, `› phase finalize`; German full screen `Phase execute` | S23, S33, D104, D072 and 7 more | question 4 |

## 2. States: sign, word, colour

| State | Screen | How it is drawn (en / de) | Seen in | Verdict |
|---|---|---|---|---|
| running | overview, project view, plan and epic view | `▶` cyan; `Runs now`, `running` / `Läuft jetzt`, `läuft` | S13, N10, S20, S24 | ok |
| running | plan tree, printed, German | `▶ running` against `▶ läuft` on the full screen | S51, U006, V-plan~print, V-plan~tokens and 7 more (de) | CR2-118 |
| running | epic view, printed | the word without a sign | V-epic~good | ok |
| running | greeting, status block, status | `✓ Runtime running`, `pm-mcpd 0.9.1 running`, `running since 08:14` | D011, S44, S49, S54 | ok |
| paused | header, overview, project view, epic view | `‖` yellow; `paused` / `pausiert` | S13, N10, S24, N28 | ok |
| paused | epic view, counts and print | German `‖ pausiert` beside `1 angehalten` and `von dir angehalten`; English `paused` beside `paused by you` | S24, N22, V-epic~good, V-epic~tokens and 4 more | CR2-160, CR2-277 |
| paused | overview, one row | `paused at execute · paused` / `pausiert in execute · angehalten` | S13, D060, D061, N01 and 13 more | CR2-337 |
| pausing | plan view | the head says `running` while the menu offers `s  Start` | U029 | CR2-108 |
| pausing | result of `plan pause` | `✓ fix-relay pausing after the task` | N60, V-plan-pause~after-task | ok |
| waiting for you | overview, project view, head of a plan | `!` yellow; `! decision ! waiting`, `waiting for you` | D062, N10, S23, S49 | ok |
| waiting for you | epic view | full screen `! waiting`; counts and print `waiting for you` | S24, N22, V-epic~good | CR2-160 |
| held | epic view | `waits: held` / `wartet: aufgehalten` | S24, V-epic~good | ok |
| held | head of a plan | `waits for held…` beside the state `running` | S20, N14, N16, D143 and 13 more | CR2-007 |
| held | system, notice | `1 held` / `1 aufgehalten` | S54, D019, D118, V-system~good and 12 more | CR2-395 |
| overdue | menu and notice | the act `Check again now` in the menu; no word at the plan | U040 | CR2-007 |
| off track | plan tree, activity | `⚠ off track` without colour; in the tree a word at the end of the row, cut to `off t…` | S20, D066, D067, D069 and 5 more | CR2-072, CR2-358 |
| done | plan tree | `✓ done` green / `✓ fertig`; the German print keeps `✓ done` | S20, S51, U006, V-plan~print and 8 more | CR2-118 |
| planned | plan tree | `○ planned` / `○ geplant`, no colour | S20, S51, D097, D104 | ok |
| staged, can start | epic view | `○ staged … can start` / `○ vorgesehen … kann starten` | S24, N22, N28 | ok |
| shipped | epic view, German | the row says `✓ geliefert`, the count above it `1 ausgeliefert` | S24, N22, N28 (de) | CR2-160 |
| ended | ended work, reports, completion report | the outcome: `merged`, `aborted`, `cancelled`, `abandoned`, `released` | S16, V-status~ended, S17, D114 | ok |
| ended | view of an ended plan | `finalize · ended`, no outcome | D072, D073, U005, M-running-work-process.ended-plan | CR2-009 |
| ended | ended work, German | `aborted` and `cancelled` are both `abgebrochen` | S16, N32, D063, V-status~ended (de) | CR2-053 |
| failed | failed landing in project view and status | the `!` is red; every other `!` is yellow | N10, N19, D062, S49 and 6 more | CR2-348 |
| ready | explorer, both forms | `ready` / `bereit`; the project whose setup is open says so too | S25, N23, N25, V-projects~list and 2 more | CR2-173 |
| draining, stopping | prompt, system, result of the verb | `[stopping]`, `draining · 1 left`, `◐ runtime   stopping`; German `stoppt` beside `wird angehalten` | D016, D119, D149, V-runtime-stop~now | CR2-261, CR2-277, CR2-278 |
| upgrading | prompt, German | `[aktualisiert]` | D017 (de) | CR2-310 |

## 3. Numbers

| Number | Screen | How it is written (en / de) | Seen in | Verdict |
|---|---|---|---|---|
| Needs, runs, paused | header of the full screen | `!18 ▶2 ‖2`; a count of 0 is left out (15-overview.adoc:50) | S15, N10, N28, D062 and 41 more | ok |
| Needs, runs, paused | header of the explorer | no counts | S25, S26, N23, D074 and 10 more | CR2-168 |
| Needs, runs, paused | status block of the console | `! 18 need you   ▶ 2 run   ‖ 2 paused`; zeros stay, drawn so in 24-reports.adoc:68 | S44, D013, D032, N33 | ok |
| Needs | prompt | `pm !5 ›` | N45, D019, D020, D032 and 36 more | ok |
| Needs | headings | `! Needs you 18` as a band, `Needs you · 18` as a title | S13, S50, S49, N38 | ok |
| Needs of a project | status tree | a bare `! 2` before the name | S49, S11, V-status~good, V-status~by-epic and 2 more | CR2-336 |
| Plans and epics of a project | explorer against its list | full screen `0 plans · 1 epic`, print leaves the zero out; both drawn (17-projects.adoc:54, :367) | S25, N23, V-projects~list | ok |
| Place in a run | explorer, step line, epic | `(2 of 10)`, `[2/7]`, `1 of 3 at once` / `1 von 3 gleichzeitig` | D074, D011, S24, S40 | ok |
| Tasks done | overview, status, plan view, printed plan | `2/3`, `2 of 3 tasks`, `2 of 3 tasks done`, `tasks: 2 of 3 done`: each drawn so (15-overview.adoc:39, shared/plan-overview.adoc:85, 16-plan-view.adoc:38, :86) | S13, S49, S20, S51 | ok |
| Tokens below a million | plan, reports, system | `412 k`, `8.0 k` / `412 Tsd.` | S20, S51, D114, S54 | ok |
| Tokens from a million | system, epic | `3.61 M` / `3,61 Mio.` | S54, N28, D118, V-epic~good | ok |
| Tokens, the split | epic view and system | `3.86 M (≥ 3.52 M in · ≥ 340 k out)`: two units in one bracket; drawn is `0.34 M out` | N28, N63, V-epic~good, S54 and 15 more | CR2-387 |
| Tokens, a floor | plan view against its print | `(≥ 380 k in · ≥ 32 k out)` against `(380 k in · 32 k out)` | S20, N14, S51, U006 and 7 more | CR2-057 |
| Tokens, none or unknown | plan view, system | `none yet`, `not measured`, in one state `0 (0 in · 0 out)` | S23, D097, S54, M-running-work-process.tokens-not-measured | CR2-002 |
| Percent | system, report | `4 %`, `13 %`, in both languages with a blank | S54, D114, D118, V-plan-report~tokens | ok |
| Sizes | system, cleanup, activity | `412 MB`, `2.3 GB`, `2 KB` / `2,3 GB` | S54, S44, D066, D125 | ok |
| Sizes | `accept-edit` | `1,248 bytes`; German `1,248 Bytes` with the English comma | V-accept-edit-epic~good, V-accept-edit-epic~wrong, V-accept-edit-lesson~good, V-accept-edit-lesson~wrong and 4 more | CR2-167 |
| Change | plan view, changes | `16 files · +340 −27 · 2 unplanned` | S20, N14, N17, D143 | ok |
| Votes | question | `2 of 3 votes · 2 models` / `2 von 3 Stimmen · 2 Modelle` | D055, D058, N47, N50 and 7 more | ok |

## 4. Times

| Time | Screen | How it is written (en / de) | Seen in | Verdict |
|---|---|---|---|---|
| Duration of a run | overview | `70 d 12 h` / `70 T 14 h` | S13, D060, D061, N01 | ok |
| Duration of a run or a step | plan view, reports | `2 h 10 min`, `6 min`, `30 s` | S20, S51, D065, D114 | ok |
| Uptime | system | `6 h 12 min` | S54, S18, D118 | ok |
| Age of a need | overview, needs, epic print | `70 d …` / `70 T …`, the second unit cut | S13, S15, S50, V-epic~good and 39 more | CR2-070, CR2-302 |
| Age of a question | questions | a clock time: `waiting since 16:02` | V-questions~good, V-questions~plan, M-running-work-decisions.open, M-running-work-decisions.withdrawn and 1 more | CR2-071 |
| Age of a report, a project, a device | reports, explorer, `web devices` | `2 months ago` / `vor 2 Monaten` | S17, S55, D074, D141 | ok |
| Age of an ended plan | completion report | `71 d ago`, in German too | D114, D115, D116, D117 | CR2-270 |
| Age of a lesson | list of lessons to pick | `72 d 10 h ago` / `vor 72 T 12 h` | U027 | CR2-270 |
| End of a plan | ended work | full screen a moment, `16 Oct, 13:20`; print an age, `2 months ago`; both drawn (15-overview.adoc:727-762) | S16, N32, D063, V-status~ended | ok |
| Moment | greeting, ended work | `13 Oct, 10:00` / `13. Okt., 10:00` | S44, D016, D017, D031 | ok |
| Day | devices | `12 May` / `12. Mai` | M-onboarding-web.paired, V-web-devices~good | ok |
| Moment of a consent | `config consents` | `2026-10-12T09:00:00Z` | D051, V-config-consents~withdraw, V-config-consents~wrong | CR2-239 |
| Start of the runtime | status against system | `running since 08:14`, `running since today 08:14`; both drawn (15-overview.adoc:698, 25-system.adoc:50) | S49, S54 | ok |
| Date of a build, a version | system, version check | `build 2026-10-02`, `0.10.0 available (2026-10-16)`; both drawn (25-system.adoc:50, :240) | S54, D121 | ok |
| Clock time | code, events | `valid until 02:34`, `14:40` | N45, V-epic~good | ok |
| Clock time with seconds | activity | `02:53:21`; entries follow each other within a minute | S21, N20, D066 | ok |
| Period | settings | `30 days`, `9 days` / `30 Tage` | D010, D127, D015 | ok |

## 5. Acts: footer, menu, prompt, confirmation, command

| Act | Place | Name (en / de) | Seen in | Verdict |
|---|---|---|---|---|
| Decide | menu, needs, confirmation | `Decide Q-009…`, `Decide`, `Decide? [Enter]` / `Entscheide Q-009…` | S23, S15, S50, D056 | ok |
| Decide | command | `answer Q-009`; the verb takes a decision and a waiver alike | S15, S50, N36, N37 and 12 more | ok |
| Pause | menu, command, result | `Pause…`, `plan pause`, `✓ fix-relay pausing after the task` | N16, S23, N60, V-plan-pause~after-task | ok |
| Start | menu, result | `Start`, `✓ relay-metrics started` | D097, D098, V-plan-start~good | ok |
| End a running plan | menu, question | `End the plan…`, `End the plan?` / `Beende den Plan…` | N16, S23, D099, D104 | ok |
| End a running plan | command, result | `plan cancel`, `✓ fix-relay cancelled and archived`; the design draws the result so (19-actions.adoc:72-98) | V-plan-cancel~reason, V-plan-cancel~good | CR2-119 |
| End a held plan | menu | `Abort the plan…`, an act of its own (19-actions.adoc:47) | S33 | ok |
| End a paused plan | menu, leaving line | `Abandon…`, `Left the abandonment.` | D097, V-plan-abandon~good, V-plan-abandon~running | ok |
| End an epic | menu | `Cancel…` without its object; German `Brich das Epic ab…` | N22 | CR2-140 |
| Next plan, automatic start | menu of the epic | English the value (`Automatic: on`), German the act (`Automatischer Start: an`) | N22 | ok |
| Review the findings | menu, dialogue | `Findings review (3)`, `findings review` / `Prüfe die Befunde (3)`, `Prüfung der Befunde` | N22, S34, D105, D106 and 5 more | ok |
| Findings, the thing itself | epic view, German | `Findings   3 neue · 4 offene · …` in both forms, against `Befunde` in the menu and the dialogue | S24, N28, V-epic~good, U010 and 4 more (de) | CR2-256 |
| Chat | menus, question | `Chat…`, `h) chat` / `Chat…`, `t) Chat` | N16, N22, D055, D083 | ok |
| Check again | onboarding | `l)`, `1)` and `[Enter]` for one act | M-onboarding-harness.none, M-onboarding-harness.blocked, M-onboarding-providers.failed | CR2-221 |
| Withdraw a consent | prompt, question, line, confirmation | English `Withdraw` throughout; German `Nimm zurück`, `zurücknehmen?`, `Dieser Widerruf`, `Entziehen?` | D051, V-config-consents~withdraw, V-config-consents~good, M-onboarding-settings.withdraw | CR2-257 |
| Revoke a device | question, result | `Revoke? [Enter]`, `Revoked:` / `Widerrufen?`, `Widerrufen:` | D053, D054, D142, V-web-devices~others | ok |
| Release, unenrol a project | question | `Release the project? y) yes   n) no, keep it`, `Unenrol the project? …` | D080, D081, V-project-unenrol~good | ok |
| Record a choice | setup, settings | `Record this choice? [Enter]` / `Diese Auswahl aufnehmen? [Enter]` | D013, D049, N33, V-config-language~good | ok |
| Agree, refuse | consents of the setup against other questions | `y) Yes   r) Yes, and don't ask again   n) Not now` against `y) yes   r) yes, and don't ask again   n) not now` | D011, D012, D121, V-runtime-upgrade~check | CR2-381 |
| Back | prompts | `b) Back` in setup and settings, `b) back` elsewhere | D049, D050, D053, D056 and 27 more | CR2-381 |
| Keep instead of act | prompts | `k) keep it`, `n) no, keep it`, `k) keep it running`: each names what stays | D051, D080, D119, D081 | ok |
| Leave | prompt | `q) leave` / `v) verlassen`, in the settings `v) verlasse` | D010, D011, D051, D013 | CR2-354 |
| Leave | line afterwards | `Left the stop.`, `Left Q-007.`, `Left Change the roles again.`, `Left Everything is decided..`, `Left Look for harnesses on this machine again?.` | S37, N47, S43, M-onboarding-auto.result and 5 more | CR2-380 |
| Give a reason | prompt | `Reason  ›`, `Reason (required):   b) back   q) leave   ›`, `Why do you drop it?` | N59, D059, N53, U034 and 6 more | CR2-137 |
| Help | footer | `? help` where all keys fit, else `? more` (15-overview.adoc:61-63) | S16, D066, S24, S15 | ok |

## 6. Keys: what a key does where

| Key | Level | What it does, and its label (en / de) | Seen in | Verdict |
|---|---|---|---|---|
| `Enter` | lists, menu, reports, explorer | `open`, `run`, `details`, `actions`: the label names the result (15-overview.adoc:419-489) | S16, N16, S17, S25 | ok |
| `Esc` | levels; menu and overlay; root | `back`; `close`; nothing at the root and not in its footer | S16, D062, N16, N20 | ok |
| `q` | full screen | `leave` / `verlasse`, the same letter in both languages | S13, S16, S24, S25 | ok |
| `q` | prompts | `q) leave`; German `v) verlassen` (03-dialogues.adoc:43) | D011, D013, D043, D081 | ok |
| `q` | German question after adopting an epic | `Folgen? [Enter]   q) verlassen` | D092, U019 (de) | CR2-221 |
| `b` or `z` | German prompts | back is `b) zurück` for devices, tokens and documents, `z) zurück` for decisions, starts and the setup | D053, D052, D056, D049 and 23 more (de) | CR2-221 |
| `b` | German prompts | also `b) Beschreibung`, `b) behalten`, `b) Worte bearbeiten`; allowed, no state offers two of them (03-dialogues.adoc:41) | D002, D051, N50 (de) | ok |
| `b` | system view | `b by role`, `b by model`: the label names what the key leads to (25-system.adoc:119) | S18, N31 | ok |
| `a` | full screen; setup prompts | `a actions`; `a) Decide everything for me…`, `a) Add a harness that is not listed` | S16, S24, S39, D043 | ok |
| `r` | full screen; menus | reload; `Running work` in the explorer's menu, `Retry now` at a hold: decided (15-overview.adoc:192-247, :402) | N20, N23, S33, D104 | ok |
| `r` | prompts | `r) reject`, `r) accept the remaining 1`, `r) remove it`, `r) yes, and don't ask again`; never two in one state (03-dialogues.adoc:41) | D089, D105, D121, M-projects-and-start-start.lesson | ok |
| `x` | menus; decision; sources | end, abort, abandon; `none fits`; `remove one`: decided (22-texts-actions-keys.adoc) | N16, S33, D055, D083 | ok |
| `d` | plan view; prompts | `changes`; `d) Description`, `d) drop`, `d) decline` | N13, D002, D105, D059 | ok |
| `h` | full screen; menu; entry question | back; `Chat…`; `h) here, in the terminal` | N20, N16, D011 | ok |
| `*` | explorer; plan view | `favourite`; `open all` | S25, D074, N13 | ok |
| `p` | plan, epic, reports; system | `p project`; `p per project` (120 columns) | S24, S17, S18, N31 | ok |
| `c` | running plan | the overlay lists `c completion report`, which a running plan does not have | N13 | CR2-355 |
| `n` | prompts | `n) Not now`, `n) no`: always the answer that does nothing | D011, D040, D099, D088 | ok |
| numbers | setup prompts | `1) Check again`, `2) Continue` are acts; elsewhere a number picks from a list | D047, M-onboarding-providers.failed, M-onboarding-providers.credentials | CR2-221 |

## 7. Signs

| Sign | Screen | What it says | Seen in | Verdict |
|---|---|---|---|---|
| `!` | header, prompt, overview, menus | something needs you | S13, N45, D062, S23 | ok |
| `▶` | header, overview, trees | it runs | S13, S20, S24, S44 | ok |
| `‖` | header, overview, rows | paused, pausing, held (15-overview.adoc:55) | S13, N10, S24, S44 | ok |
| `✓` | trees, results, greeting | done; it worked; found and running | S20, D098, S44, D011 | CR2-359 |
| `✗` | refusals; decomposition | refused; a check that failed: both "no" | S45, S46, D093, U024 | ok |
| `⚠` | activity; settings; decision | `off track`; `expires in 9 days`; `cannot be undone` | D066, D010, D056, S30 and 13 more | CR2-358 |
| `○` | trees, epic view | not begun: `planned`, `staged` | S20, D097, S24, N22 | ok |
| `◐` | results of acts on the runtime | it goes on (03-dialogues.adoc:428) | D149, D119, D122, S12 | ok |
| `▸` | project view, ended work, reports, cleanup | a plan: `▸ plan  Fix Relay Transport`, `▸ relay-docs` | D062, S16, S17, S44 | CR2-394 |
| `▸` | epic view | a closed branch that `Space` opens: `▸ Sources`, `▸ Landings` | S24, N28 | CR2-394 |
| `▾` | epic and plan view | an open branch | S24, S20, D065, D143 and 15 more | ok |
| `◇` | project view, ended work, reports, cleanup | an epic (shared/plan-overview.adoc:117-131) | D062, S16, S17, N32 | ok |
| `▪` | reports; greeting, notices | the project itself; a line for information; both drawn (24-reports.adoc:66, :105) | S17, D113, S44, N45 | ok |
| `★` | explorer | favourite | S25, D074, N23 | ok |
| `↳` | plan view | a sub-workflow; the print indents it instead, as drawn | N14, S20, D065, D143 | ok |
| `←` | options | recommended; alone, or followed by `recommended by outline` | D055, D058, N47, N50 and 7 more | CR2-360 |
| `←` | ready step of a start | `← from the …`: where a value comes from | D083, D088, D090, D091 and 3 more | ok |
| `→` | refusals | what to do next | S45, S46, S48, D001 | ok |
| `›` | path, prompt, selected row | place, input, selection (03-dialogues.adoc:436) | S24, N45, S13, S20 | ok |
| `…` | labels; cut texts | a dialogue follows; something is cut | N16, S23, S13, S49 | ok |
| `≥` | tokens | at least | S20, S54, N28, D114 | ok |

## 8. Colour roles

Decided in 03-dialogues.adoc:309-347. Read from the attribute captures.

| Role | Screen | What is drawn | Seen in | Verdict |
|---|---|---|---|---|
| attention, yellow | `!` of needs, header counts, status block | yellow | S13, N10, D019, D020 | ok |
| attention, yellow | `!` before `landing` | red | N10, N19, D062, S49 and 6 more | CR2-348 |
| attention, yellow | `!`, weight | plain, decided is bold | S13, N01, N43, S01 | CR2-346 |
| attention, yellow | `⚠ off track` | no colour in the activity | D066, D067, D069, M-running-work-process.off-track and 4 more | CR2-358 |
| attention, yellow | `⚠ expires in 9 days` | yellow | D010, M-fully-onboarded-settings.choose | ok |
| attention, yellow | `‖` | yellow | S13, N10, S44, D013 | ok |
| running, cyan | `▶` | cyan | S13, S20, S44, D013 | ok |
| done, green | `✓` of trees and ended work | green | D065, D072, D073, S24 | ok |
| done, green | `✓` of results, greeting, settings | green, plain or missing, by verb | D029, D011, D016, U044 | CR2-359, CR2-241 |
| danger, red | `✗` of refusals | red | D001, D042, D046, D082 | ok |
| danger, red | `✗` of a decomposition check | no colour | D093, D095, U024, U025 and 5 more | CR2-241 |
| danger, red | `⚠ cannot be undone` | red: the line of an act that cannot be undone | D056, N48, S30 | ok |
| `◐`, no role | results of acts on the runtime | red, yellow and cyan | D149, S12, D119, D122 | CR2-262 |
| `←`, `→` | recommended option; next step of a refusal | `←` without colour; `→` cyan in 11 states and plain in 69 | D055, D001, D111, D138 | CR2-360, CR2-398 |
| place, bold | header of the full screen; band headings | bold | S13, S15, S24, D062 | ok |
| place, bold | group names of the overview at 80 columns | plain | S13, N01, N02, N12 | CR2-100 |
| place, bold | titles of dialogues and prints | bold in some, plain in others | D015, D052, D118, D127 | CR2-384, CR2-392, CR2-241 |
| place, bold | the primary act of a prompt | bold for plans and decisions (`Start the plan? [Enter]`), plain in setup and settings (`Record this choice? [Enter]`) | D083, D055, D049, D013 | CR2-385 |
| place, bold | keys of the footer | plain | S13, S16, S24, S25 | CR2-099 |
| selection, reverse | selected row | reverse over the whole row | S13, S15, S24, D061 | ok |

## 9. Headings

| Heading | Screen | How it is written | Seen in | Verdict |
|---|---|---|---|---|
| Header, root | overview | `plan-marshall  What needs you · what runs` | S13, D060, D061, D064 | ok |
| Header, list | project view, reports, system, explorer | `Running work · pm-mcp-clients · by plan`, `Reports · 5 unread · 2 older`, `System · pm-mcpd 0.9.1`, `Projects` | N10, S17, S18, S25 | ok |
| Header, path | plan, epic, changes | `pm-mcp-clients › Relay metrics › phase execute`; figures as parts of the path in the changes | D097, S24, N17, N18 | CR2-110 |
| Title of a print with a count | needs, reports, kept items | `Needs you · 18`, `Reports · 7 unread`, `Kept for good · 4` | S50, S55, V-cleanup~kept, S49 | ok |
| Title of a print with a count | questions | `Open Questions · 8 pending`; the empty list says `No open questions.` | V-questions~good, V-questions~plan, V-questions~none, M-running-work-decisions.open | CR2-344 |
| Title of a print without a count | system, explorer list, settings | `System`, `Projects` with a rule below, `Settings · How this machine is set up` | S54, V-projects~list, D010 | ok |
| Title of a settings result | settings | `Machine settings`, `Configuration`, `Harnesses · …` | S56, V-config-show~good, V-config-harnesses~good | CR2-241, CR2-212, CR2-377 |
| Step line | setup of the machine, of a project, start | `[2/7] Harnesses · …`, `[2/10] Identity · …`, `[1/2] Sources · …` | D011, D043, S40, U027 | ok |
| Group | project view, print of the status | `Alongside` in both | N10, N19, D062, S49 and 6 more | ok |
| Group | explorer, print of its list | `All projects · by name`, `All projects (by name)`; both drawn (17-projects.adoc:55, :368) | S25, V-projects~list | ok |
| Workstream | epic view | `WS-1  Reconnect` in both forms | S24, N22, V-epic~good | ok |

## 10. Footers

| Level | Footer at 80 columns (en / de) | Seen in | Verdict |
|---|---|---|---|
| Overview | `↑↓ move   Enter open   ? help   q leave   E ended work   R 7 reports   / filter` / `↑↓ bewege   Enter öffne   q verlasse   E beendete Arbeit   ? mehr` | S13, D060, D064, D061 and 29 more | ok |
| Needs | `… Esc back   q leave   E ended work   R 7 reports   ? more` | S15 | ok |
| Project view by plan | `… a actions   q leave   e epic   ? more` | N10, N19, V-plans~project, V-plans~wrong | ok |
| Project view by epic | `… a actions   q leave   ! what waits   ? more` | D062 | ok |
| Ended work | `… a actions   ? help   q leave   / filter` | S16, N32, D063, V-plans~ended | ok |
| Plan with an epic | `… a actions   q leave   e epic   ? more` | S20, N14, D072, D143 and 24 more | ok |
| Plan without an epic; epic | `… a actions   q leave   p project   ? more` | S24, N28, D065, M-running-work-control.ready | ok |
| Activity | `… a actions   ? help   q leave` | S21, D066, D067, D070 and 4 more | ok |
| Reports | `… Enter details   Esc back   q leave   e epic   p project   ? more` | S17, S27, D113, N66 | ok |
| Reports, empty | the same keys, though nothing is listed | S27, V-reports~wrong | CR2-271 |
| System | `… a actions   q leave   w window   b by role   ? more`; the key names what it leads to | S18, N31 | ok |
| Explorer | `… Enter actions   + add   q leave   * favourite   s sort   ? more` | S25, S26, D074, D075 and 16 more | ok |
| Menu | `↑↓ choose   Enter run   Esc close` / `↑↓ wähle   Enter ausführen   Esc schließe` | N16, N22, S23, S33 and 8 more | CR2-354 |
| Key overlay | `Esc close` / `Esc schließen` | N13, N20, N21, N23 and 3 more | ok |
| Any | the keys stand in plain weight, decided is bold | S13, S16, S24, S25 | CR2-099 |

The order of the keys is the same at every level (move, Enter, Esc, a, help, q, then the keys of the level); at 80
columns `?` moves to the end because `? more` replaces `? help`.

## 11. Empty texts

| What is empty | Screen | Text (en / de) | Seen in | Verdict |
|---|---|---|---|---|
| Overview | full screen | `Nothing needs you and nothing runs. …` / `Nichts braucht dich, und nichts läuft. …` | S19, D064, M-running-work-overview.empty, M-projects-and-start-running_work.active | CR2-082 |
| Overview without projects | full screen | proposes a plan that cannot start | M-running-work-overview.empty | CR2-075 |
| Needs | print | `Nothing needs you.` / `Nichts braucht dich.` | V-needs~none | ok |
| Questions | print | `No open questions.` / `Keine offenen Fragen.` | V-questions~none, V-questions~wrong | ok |
| Reports | full screen and print | `Nothing new. Reports you have read are not shown any more.` in both | S27, V-reports~wrong, M-reports-and-system-reports.empty | ok |
| Project view | full screen | `No active work in this project.` | V-plans~wrong | ok |
| Plans, epics without an id | print | `No running plans.`, `No epics running.` | V-plan~no-id, V-epic~no-id | CR2-010 |
| Explorer | full screen | `No project is enrolled yet. + add a project starts one.` | S26, M-projects-and-start-projects.empty | CR2-176 |
| Cleanup | print | `Nothing is due.` / `Nichts ist fällig.` | V-cleanup~idle, M-reports-and-system-cleanup.idle, M-reports-and-system-cleanup.completed, M-reports-and-system-cleanup.running | ok |
| Client bundles | print | `No client bundles installed.` | V-client-status~good | ok |
| Consents | print | `No consent is remembered.` below a list of two | V-config-consents~wrong | CR2-238 |
| Search without a match | find against explorer | `Nothing matches “nothing-here”.` against `No projects match 'zzz'.`; German `„…“` against `'…'` | V-find~none, V-projects~wrong | CR2-372 |
| Filter without a match | overview | nothing at all | N05 | CR2-060 |

A cell that cannot be filled is left out everywhere; only the completion report prints `Reason         —` (D114).

## 12. Refusals and errors

| Case | Form | Text | Seen in | Verdict |
|---|---|---|---|---|
| Unknown plan | `✗` title, cause, `→` fix (03-dialogues.adoc:296) | `✗ No plan called nope` … `→ Check the id, or list the plans with plans or needs.` | S45, V-plan~wrong, D111, V-reports-open~good | ok |
| Unknown entry of any kind | the same form | `✗ This entry does not exist` … `→ Check the id or pick the entry from the list again.` | S46, D138, D139, M-running-work-control.archive and 12 more | CR2-159 |
| Unknown epic | one bare line | `Epic nope not found.` | V-epic-decompose~wrong, V-epic-review~wrong, D094 | CR2-303 |
| Unknown role | one bare line | `Role implement not found.` | V-roles-show~good | CR2-217, CR2-303 |
| Unknown verb, unknown option | one line, title and fix together | `✗ --no-such-option is not an option for plans. → pm-operator plans --help lists them.` | S48, D042, V-ROOT~wrong, V-client~wrong | ok |
| Act not possible now | the three-line form | `✗ This act is not possible now` … `→ Reload the view and choose an act the state offers.` | D082, D146, V-plan-start~running | CR2-117 |
| Act refused outside a terminal of one's own | the three-line form | `✗ Operator acts are refused here: pause` … `→ Run pm-operator in a terminal of your own.` | S47, D137, D148 | ok |
| Failure of a direct act | one line without a sign | `Failed to unset console.`, `Failed to remove github: …` | V-config-unset~good, V-config-unset~wrong, V-credentials-remove~good, V-client-install~good and 6 more | CR2-303 |
| Refusal the client does not know | the three-line form | `The refusal carries a code this client does not know.` | V-sweep~good, U033, V-epic-archive~good, V-epic-archive~running and 4 more | CR2-272 |
| Key or number that is not offered | one line, the prompt again | `1 is not offered here: 1-13, q`; the waiver prompt words it differently | D010, D043, D045, D047 and 3 more | CR2-361 |
| Address of the person | German refusals | one says `Sie`, all others `du` | D003 | CR2-340 |
| Commands in a fix | shell | some name a verb without `pm-operator` | S45, N37 | CR2-304 |
| The `→` of a fix | refusals | cyan for plans and settings, plain for entries and acts | S45, D001, D138, D082 | CR2-398 |

## 13. Printed form against full screen

| Thing | Full screen | Print | Seen in | Verdict |
|---|---|---|---|---|
| Plan, path and head | titles | ids | S20, S51 | CR2-055 |
| Plan, state words in German | `fertig`, `läuft`, `geplant` | `done`, `running`, `planned` | S20, S51, U006, V-plan~print (de) | CR2-118 |
| Plan, pull request | `#214` | `pull request #214 https://…`: a print cannot be opened with a key | S20, S51 | ok |
| Plan, off track | the signal at the task, cut | the signal at the task, whole; the banner stands below the entries in the print (16-plan-view.adoc:117-119) | S20, S51, D069 | CR2-072 |
| Plan, task | `TASK-001 · implement · claude sonnet · attempt 1` | `TASK-001 (implement)`; drawn so (16-plan-view.adoc:86) | S20, S51 | ok |
| Plan, change | `change so far   16 files · +340 −27 · 2 unplanned` | no such line; `plan --changes` prints it | S20, N14, S51 | ok |
| Plan, tokens | floor on each part | floor on the total only | S20, S51 | CR2-057 |
| Epic, status words | `✓ shipped`, `‖ paused`, `! waiting` | `shipped`, `paused by you`, `waiting for you` | S24, V-epic~good | CR2-160 |
| Epic, needs | `! 3` | `needs you: 3` | S24, V-epic~good | CR2-149 |
| Epic, sources, landings, findings | the same words in the same order | the same, with the command that shows more | S24, N28, V-epic~good | ok |
| Overview against `status` | bands by what they ask of you | tree by project; the words of a state are the same | S13, S49, V-status~good | CR2-046 |
| Needs | `Waive`, `Decide`, … in groups | the same words in one numbered list | S15, S50 | CR2-064 |
| Reports | sign, plan, subject, age | id, plan, subject, age, command | S17, S55 | CR2-048 |
| System | the version in the header, facts in the body | the version in the line of the runtime | S18, S54 | ok |
| System, by role | keeps a line of the grouping by model | correct | N31, V-system~by-role | CR2-290 |
| Projects | `needs you: 1 · ready · 0 plans · 1 epic` | `ready   needs you: 1   1 epic`; both drawn (17-projects.adoc:51-57, :363-374) | S25, V-projects~list | ok |
| One project | menu and project view show its running work | `project <id>` says `Work:      0 plans · 0 epics` | N10, V-project~good | CR2-022 |
| Ended work, outcome in German | `abgebrochen` for two outcomes | `wegen einer Integritätssperre abgebrochen` | S16, V-status~ended (de) | CR2-053 |
| Ended work, reason | missing at 80 columns | `reason: the edit was not ours` | S16, D063, V-status~ended | CR2-054 |
| Settings | no full screen; the numbered page `config` | `config show`: raw keys and values under another title | D010, V-config-show~good | CR2-212 |

## 14. One word, two things

### English

| Word | Meaning 1 | Meaning 2 (and more) | Seen in | Verdict |
|---|---|---|---|---|
| Release | lift what holds a plan: `5 Release Fix Relay Transport` | give a project up: `Release pm-mcp-clients?`, `legacy-portal released`; an ended plan: `released ▸ plan arch-overhaul` | D060, N01, N02, N03 and 38 more / D074, D080, U014, U015 and 9 more / D063, V-status~ended | question 2 |
| hold / held | a condition stops the plan: `1 held`, `waits: held` | pause a plan: `Where does fix-relay hold?`, `then the plan holds`; a lock in use: `locks 3 held` | D118, N22, N30, N31 and 14 more / N60, V-plan-pause~good, V-plan-pause~wrong / D118, N30, N31, S54 and 11 more | question 1 |
| waits / waiting | a plan the person paused: band `‖ Waits 2` | what needs the person: key `! what waits`, state `! waiting`; a staged plan waits for another: `waits: overlap with relay-auth-v2` | D060, D061, N01, N02 and 21 more / D062, D097, D104, N10 and 13 more / D113, N22, N28, N40 and 16 more | question 3 |
| Tokens | model tokens: `tokens so far ≥ 412 k` | secrets: `where this machine keeps its tokens`, heading `Tokens` over GitHub and Sonar | D065, D072, D073, D097 and 49 more / D010, D013, D037, D038 and 24 more | CR2-233, CR2-374, CR2-058 |
| shipped | a plan is delivered: `✓ shipped Reconnect backoff #211` | comes with the program: `implementation maven shipped`, `Use its shipped settings` | N22, N28, N63, S24 and 5 more / M-onboarding-harness.add, V-catalogue~good | ok (glyph and place tell them apart; the word in German: CR2-118) |
| Cancel / cancelled | end a plan or an epic for good: `Cancel…`, `✓ relay-hardening cancelled` | stop a CI run: `Cancel the CI run…`; the setup dialogue was left elsewhere: `The interaction was cancelled` | D101, N22, M-onboarding-wait.cancelled, V-epic-cancel~good and 1 more / U040 / M-onboarding-wait.cancelled | CR2-140, CR2-119 |
| Accept | allow a change made outside: `6 Accept`, `Accept the change…` | take a proposal: `Accept? [Enter]`, `Accept these?` | N36, N37, N38, S11 and 14 more / D045, D089, D108, D130 and 18 more | ok (the object stands beside it) |
| Review | a group of needs: `2 Review`, `Review · 2` | its act: `1 Review epic Relay Hardening` | D060, N01, N02, N06 and 21 more / D060, N01, N02, N06 and 36 more | ok (decided, terminal-assessment-2026-12.adoc:1438, 1479) |
| phase plan / plan | a phase: `✓ done phase plan` | the kind: `▸ plan Fix Relay Transport` | D097, D104, D143, N14 and 38 more / D062, D063, N10, N19 and 4 more | ok (glossary; the kind word tells them apart) |
| entry | a thing with an id: `This entry does not exist` | a stored secret: `entry github, used by GitHub`; an open start: `Continue starting an open entry` | D138, D139, N32, S46 and 13 more / D015, D052, M-fully-onboarded-settings.store-credential, M-onboarding-settings.store-credential and 4 more / V-epic-add~help, V-plan-add~help, V-recipe-run~help | ok |
| kept | a finding kept open: `1 kept` | an item the cleanup leaves for good: `4 kept for good` | D118, N22, N28, N30 and 22 more / D118, D124, N30, N31 and 25 more | ok (`for good` tells them apart) |
| change | files of the plan: `change so far 16 files` | an edit from outside: `Accept the change…`; a proposal of the chat: `Proposed change` | D143, N14, N15, N16 and 21 more / S33 / D108, D130, D131, D132 and 8 more | ok |
| unknown | no value known: `pm-mcpd unknown running` | no such thing: `The named device … is unknown`; step without a name: `· unknown · blocks nothing` | D013, M-onboarding-onboard.completed, M-onboarding-wait.cancelled / D151, V-catalogue~wrong, V-lesson-check~good, V-lesson-release~good / N55 | CR2-250, CR2-128 |
| stored | a secret is saved: `Store the SonarCloud token?` | a source is taken into the start: `✓ Description fix stored` | D015, D047, D052, M-fully-onboarded-settings.store-credential and 5 more / D040, D041, D083, D085 and 22 more | CR2-236 |

### German

| Word | Meaning 1 | Meaning 2 (and more) | Seen in | Verdict |
|---|---|---|---|---|
| angehalten | von dir pausiert: `‖ angehalten`, `2 angehalten` | die Runtime stoppt: `runtime wird angehalten`; die Einrichtung hat gestoppt: `hat bei [2/7] Harnesses angehalten` | D118, N10, N19, N22 and 23 more / D149, S12, V-runtime-stop~now / D011, D012, D043, D044 and 58 more | CR2-277, CR2-160, CR2-337 |
| abgebrochen | vom Menschen beendet: `codeberg-issues` (en `cancelled`) | wegen einer Sperre beendet: `relay-cursor-order-v1` (en `aborted`) | D063, N32, S16, V-plans~ended and 1 more / D063, D116, N32, N40 and 7 more | CR2-053 |
| wartet | ein pausierter Plan: Band `‖ Wartet 2` | was dich braucht: `! was wartet`, `! wartet`; ein Plan wartet auf einen anderen: `wartet: Überschneidung` | D060, D061, N01, N02 and 21 more / D062, D097, D104, N10 and 13 more / N22, N28, N63, N66 and 11 more | question 3 |
| Lösen | Gruppe `3 Lösen`, `Lösen · 5` (en `Unblock`) | Tätigkeit `3 Lösen Plan Fix Relay T…` (en `Release`) | D060, N01, N02, N03 and 23 more / N36, N37, N38, S11 and 14 more | ok (decided, terminal-assessment-2026-12.adoc:1681, 1481) |
| übergeben | der Plan wurde zurückgegeben: `übergeben relay-docs #218` (en `handed back`) | als Eingabe mitgeben: `als Argument übergeben` | U010 / V-plan-add~no-input | ok, the work is handed to the person in both languages |
| Abschluss | Landung einer Änderung: `Abschluss fehlgeschlagen`, `Abschlüsse 2` | Ende des Plans: `Abschlussbericht` | N22, N28, N63, S11 and 14 more / D115, D116, D117, M-reports-and-system-reports.completion-aborted and 4 more | CR2-342 |
| frei | Worker ohne Arbeit: `2 frei` | Speicherplatz: `38 GB frei`, `gibt 779 MB frei` | D118, N30, N31, S54 and 11 more / D118, D124, D125, N30 and 19 more | ok |
| läuft | arbeitet: `▶ läuft` | endet bald: `läuft in 9 Tagen ab` | D062, D065, D143, N10 and 33 more / D010, D015, D052, S42 and 10 more | ok (usual German) |
| Tokens | Verbrauch: `Tokens bisher` | Geheimnisse: `wo diese Maschine ihre Tokens aufbewahrt` | D065, D072, D073, D097 and 48 more / D013, D037, D038, D040 and 15 more | CR2-233, CR2-374 |
| Prüfen / Prüfung | Gruppe und Tätigkeit `Prüfen` | Test der CI `CI-Prüfung`; Durchsicht `Prüfung der Befunde`; nächster Lauf `Die nächste Prüfung ist` | D060, N01, N02, N06 and 36 more / D059, N53, S31, M-running-work-decisions.answered-elsewhere and 5 more / D105, D106, D107, S34 and 6 more / M-reports-and-system-cleanup.completed, M-reports-and-system-cleanup.idle, M-reports-and-system-cleanup.running, V-cleanup~idle | ok (the compound names it) |
| gehalten / aufgehalten | Locks in Benutzung: `3 gehalten` | ein Plan ist blockiert: `1 aufgehalten` | D118, N30, N31, S54 and 11 more / D019, D118, N30, N31 and 12 more | ok |
| unbekannt | kein Wert: `pm-mcpd unbekannt läuft` | gibt es nicht: `ist unbekannt`; Schritt ohne Namen: `· unbekannt ·` | D013, M-onboarding-onboard.completed, M-onboarding-wait.cancelled / D151, V-catalogue~wrong, V-lesson-check~good, V-lesson-release~good / N55 | CR2-250, CR2-128 |

## 15. One thing, two words

### English

| Thing, state or act | Words, each with where it was seen | Verdict |
|---|---|---|
| runtime that finishes its work before it stops | `draining · 1 left` (D118, M-reports-and-system-system.draining-signal, M-reports-and-system-system.draining); `stopping`, `pm [stopping]` (D016, D119, D149, S12 and 2 more); `Stopping when what runs is done · 4 left` (D016, D119); `The drain was started by a signal` (D120) | CR2-278 |
| the daemon `pm-mcpd` | `runtime` (D011, D012, D013, D022 and 126 more); `the coding agents the server works with` (D013, D037, D038, D040 and 13 more); `plan-marshall is running` (D011, D012, D013, D037 and 75 more) | CR2-379 |
| making a project ready | `setup needs: decision` (D074, D075, S11, S49 and 12 more); `→ Continue the project's onboarding` (M-projects-and-start-start.refused, V-project-setup~help, V-project~help); `is onboarded` (D081, D113, N66, S17 and 5 more) | CR2-371 |
| ending a plan for good | `x End the plan…` (D073, D099, D104, N16 and 5 more); `Cancels a running plan.` (N41, S04, V-plan-cancel~help, V-plan-timeline~help and 1 more); `cancelled and archived` (V-plan-cancel~reason) | CR2-119 |
| leaving a paused plan for good | `Abandon…` (D097); `abandoned` (D063, N32, S16, V-plans~ended and 1 more) | ok |
| plan stopped by the person for a while | `‖ paused` (N10, N19, N22, N28 and 3 more); `paused by you` (M-running-work-control.epic, M-running-work-control.tokens, V-epic~all, V-epic~good and 1 more); `Where does fix-relay hold?` (N60, V-plan-pause~good, V-plan-pause~wrong) | CR2-160, question 1 |
| a question to the person | `Question Q-007` (D055, D056, D058, N47 and 17 more); `decision` (D062, N10, N19, N40 and 10 more); `Open Questions` (M-running-work-decisions.answered-elsewhere, M-running-work-decisions.open, M-running-work-decisions.withdrawn, V-questions~good and 1 more) | ok (the commands `questions` and `answer` are decided, terminal-client/01-commands.adoc); capitals: CR2-344 |
| name for typing | `id` (D032, D111, D138, D139 and 25 more); `Id (used in commands, …)` (D031, D077, D078, D079 and 12 more); `Plan ID` (N41, S04, V-answer~help, V-cleanup~help and 43 more) | CR2-399 |
| values the person sets | `Settings` (D010, S36, S42, M-fully-onboarded-settings.choose and 6 more); `Machine settings` (S56, S57, V-config-language~set, V-config-language~wrong and 8 more); `Configuration` (D008, D009, V-config-show~aspect, V-config-show~good and 1 more); `✓ Config … set to` (U001, V-config-set~good, V-config-set~project, V-config-set~wrong) | CR2-377 |
| plan delivered to main | `shipped` (N22, N28, N63, S24 and 5 more); `merged` (D063, D113, D114, D124 and 28 more); `landed` (N28, N63, S24, M-running-work-control.epic and 4 more) | ok (`merged` is the provider's act, `shipped` the state in an epic; `landed` is served text) |
| unreachable data | `Failed to load the system view` (N29, S18); `The runtime refused` (U033, U034, U035, U036 and 21 more) | ok |
| trying once more | `Retry` (N36, N37, N38, S11 and 13 more); `Retry now` (D104, S33, U041); `t) try again` (U033, U034, M-projects-and-start-start.documents, M-projects-and-start-start.issue-failed and 15 more); `Check again` (U040, M-onboarding-harness.blocked, M-onboarding-harness.none, M-onboarding-providers.failed) | ok (different acts: a landing, a source, a check) |
| a job waiting for a slot | `1 queued` (D118, N30, N31, S54 and 11 more) | ok |

### German

| Thing, state or act | Words, each with where it was seen | Verdict |
|---|---|---|
| Finding | `Findings`, `als Finding` (D024, D107, N21, N22 and 9 more); `Befunde` (D105, D106, D107, N22 and 13 more) | CR2-256 |
| Task | `nach dem laufenden Task` (D108, D130, D131, D132 and 11 more); `2 von 3 Aufgaben` (D068, D114, D116, D117 and 79 more) | CR2-256 |
| Report | `3 neue Reports`, `Report-Aktionen` (D145, S03, S53, V-ROOT~help and 1 more); `Berichte` (D013, D016, D017, D018 and 156 more) | CR2-256 |
| Merge | `zusammengeführt` (D063, N32, N40, N66 and 16 more); `gemergt` (D134, D135); `merged (#214)` (D124, S44, U011, M-reports-and-system-cleanup.items-25 and 4 more) | CR2-091 |
| ein Projekt eintragen und austragen | `eingetragen` (V-epic-add~wrong, V-plan-add~wrong, V-project-favourite~wrong); `registriert`, `Hebe die Registrierung … auf?` (D080, D081, D118, D124 and 31 more); `austragen?` (D081, V-project-unenrol~good, V-project-unenrol~wrong) | CR2-202 |
| ein Harness eintragen | `zum Eintragen` (D043, M-onboarding-harness.choose, M-onboarding-harness.install-profile); `Sie einschreiben?` (M-onboarding-harness.confirm, M-onboarding-harness.probe) | CR2-256 |
| Name zum Tippen | `Kennung` (D032, D111, D138, D139 and 21 more); `ID` (N41, S03, S04, S09 and 49 more); `Id (in Befehlen verwendet, …)` (D031, D077, D078, D079 and 12 more) | CR2-399 |
| dieser Computer | `diese Maschine` (D010, D011, D012, D013 and 134 more); `auf diesem Rechner` (D046, D048, M-fully-onboarded-catalogue.reconfigure, M-fully-onboarded-defaults.reconfigure and 23 more) | CR2-378 |
| Zugang der Web-App | `Web-Zugang` (S03, S53, U002, M-onboarding-entry.ssh-session and 2 more); `Webzugang` (M-onboarding-entry.lan-credentials) | CR2-382 |
| der Daemon `pm-mcpd` | `Runtime` (D011, D012, D016, D017 and 209 more); `mit denen der Server arbeitet` (D038, S38, S39, M-onboarding-auto.consent and 9 more) | CR2-379 |
| die Runtime beendet ihre Arbeit und stoppt | `leert sich · 1 offen` (D118, M-reports-and-system-system.draining-signal, M-reports-and-system-system.draining); `stoppt`, `pm [stoppt]` (D016, D119, S12, M-reports-and-system-system.force-stop); `Stoppt, wenn fertig ist, was läuft` (D016, D119); `Die Leerung` (D120); `wird angehalten` (D149, S12, V-runtime-stop~now) | CR2-277, CR2-278 |
| pausierter Plan | `pausiert` (D060, D061, N01, N02 and 25 more); `angehalten` (D060, D061, D097, D118 and 53 more); `von dir angehalten` (D114, D115, D116, D117 and 11 more) | CR2-277, CR2-160, CR2-337 |
| ausgelieferter Plan | `✓ geliefert` (N22, N28, N63, S24); `ausgeliefert` (N22, N28, N63, S24 and 5 more) | CR2-160 |
| fertig | `fertig` (D063, D065, D072, D073 and 36 more); `TASK-001 erledigt` (D134, D135); `abgeschlossen` (dasselbe Epic, das `plans --ended` `fertig` nennt) (V-status~ended) | CR2-341 |
| wartende Arbeit im Systembild | `6 in der Warteschlange` (D118, N30, N31, S54 and 11 more); `1 wartend` (D118, N30, N31, S54 and 11 more) | CR2-389 |
| Zeit, die Beendetes behalten wird | `Laufzeiten 30 Tage` (M-reports-and-system-cleanup.completed, M-reports-and-system-cleanup.idle, M-reports-and-system-cleanup.running, V-cleanup~idle); `Fristen` (D126, D127, M-onboarding-settings.cleanup-durations, V-config-cleanup~good and 1 more) | CR2-388 |
| Einstellung posture | `Haltung` (S36, M-running-work-control.settings, V-plan-settings~good); `Prüfhaltung` (S57, V-config-plan-defaults~good, V-config-plan-defaults~set, V-config-plan-defaults~wrong) | CR2-376 |
| Einstellung asking | `Rückfrage:` (M-onboarding-defaults.review, M-onboarding-providers.record, M-onboarding-providers.verify); `Rückfragen` (S36, S57, M-running-work-control.settings, V-config-plan-defaults~good and 3 more) | CR2-376 |
| Werte, die du setzt | `Einstellungen` (D010, S36, S42, M-fully-onboarded-settings.choose and 6 more); `Maschineneinstellungen` (S56, S57, V-config-language~set, V-config-language~wrong and 8 more); `Konfiguration` (D008, D009, V-config-show~aspect, V-config-show~good); `✓ Config … gesetzt` (U001, V-config-set~good, V-config-set~project, V-config-set~wrong) | CR2-377 |
| eine Änderung landet | `Abschluss` (D062, N10, N19, N63 and 19 more); `landet` (D084, D085, D086, D087 and 5 more) | CR2-342 |
| einen Plan beenden | `x Beende den Plan…` (D073, D099, D104, N16 and 5 more); `Bricht einen laufenden Plan ab.` (N41, S04, V-plan-cancel~help, V-plan-timeline~help and 1 more); `abgebrochen und archiviert` (V-plan-cancel~reason) | CR2-119 |
| Einrichtung | `Einrichtung` (D013, D037, D074, D075 and 25 more); `Setup (5 von 10)`, `Setup von pm-mcp-clients` (D001, D074, N57, M-projects-and-start-projects.being-added and 1 more) | ok (served step name; both words stand in the glossary, texts-and-languages.adoc:75) |
| gehen | `v) verlassen` (D006, D007, D011, D012 and 117 more); `v) verlasse`, `q verlasse` (D010, D051, D060, D061 and 122 more) | CR2-256, CR2-354 |
| Geheimnis | `einen Token` (S09, M-onboarding-sonar.key); `ein Token`, `ein neues Token` (D047, D052, M-onboarding-providers.credentials, V-credentials-rotate~good and 3 more) | CR2-256 |

## 16. English words left on German screens

Kinds of the client's own words (served text left out):

| Kind | Lines below | Rows, summed over the lines |
|---|---|---|
| option help | 1 | 94 |
| state word | 6 | 23 |
| heading | 2 | 19 |
| value | 7 | 42 |
| message | 6 | 20 |

| Kind | English on the German screen | Rows (counted) | Seen in | Verdict |
|---|---|---|---|---|
| option help | 275 different help texts, for example `Adopt an existing epic from the ledger`, `Accept confirmation` | 94 | V-ROOT~help, V-accept-edit-enrolment~help, V-accept-edit-epic~help, V-accept-edit-lesson~help and 90 more | CR2-255, CR2-118 |
| state word | `✓ done`, `▶ running`, `○ planned` in the printed plan | 11 | S51, U006, M-running-work-process.tokens-complete, M-running-work-process.tokens-none and 7 more | CR2-118 |
| state word | `execute running`, `finalize waiting_for_you` in the plan choice | 2 | D004, D007 | CR2-254 |
| state word | `Automatisch für relay-hardening: on`, `off` | 2 | D102, V-epic-auto~good | CR2-118, CR2-144 |
| state word | `relay-docs · execute · staged`, `finalize · ended` | 5 | D072, D073, D104, U005 and 1 more | CR2-118 |
| state word | `merged (#214)`, `no change` in the cleanup list | 6 | D124, S44, M-reports-and-system-cleanup.items-25, M-reports-and-system-cleanup.preview and 2 more | ok (served text) |
| state word | `implementation maven shipped` | 1 | V-catalogue~good | CR2-118 |
| state word | `providers.enabled github (verified)` | 2 | S56, V-config-providers~set | CR2-209 |
| heading | `Domain domain` | 2 | M-projects-and-start-start.recipe, V-recipe-run~good | CR2-364 |
| heading | `Harnesses · Enrol 2 harnesses`, `The interaction was cancelled` | 11 | M-onboarding-harness.add-confirm, M-onboarding-harness.add-consent, M-onboarding-harness.blocked, M-onboarding-harness.confirm and 7 more | ok (served text) |
| heading | `relay-docs-epic · epic · landet`, `in epic Relay Hardening` | 17 | N21, N22, N28, N63 and 13 more | CR2-366 |
| value | `after relay-auth-v2` in the decomposition | 7 | D093, U024, U025, M-running-work-control.decomposition and 3 more | CR2-118 |
| value | `today 03:00`, `tomorrow 03:00`, `2 Sep` | 28 | D004, D118, D124, N30 and 24 more | ok (served text; fields named display-ready, texts-and-languages.adoc:257) |
| value | `71 d ago` in the completion report | 8 | D115, D116, D117, M-reports-and-system-reports.completion-aborted and 4 more | CR2-270 |
| value | `2 documents, 1 issue` | 10 | N22, N28, N63, S24 and 6 more | ok (served text) |
| value | `3 of 3 deliverables` | 3 | N66, S17, S55 | CR2-118 |
| value | `Tokens: none`, `Tokens: about 12 short headless calls` | 15 | D011, D012, M-onboarding-catalogue.consent, M-onboarding-github.consent and 11 more | ok (served text); the word: CR2-233 |
| value | `temporary_files`, `stale_locks` | 4 | M-reports-and-system-cleanup.completed, M-reports-and-system-cleanup.idle, M-reports-and-system-cleanup.running, V-cleanup~idle | CR2-275 |
| value | `Einrichtung braucht: decision`, `credential sonar` | 13 | D025, D074, D075, U014 and 9 more | CR2-174 |
| value | `setup of pm-mcp-clients`, `machine mock-machine` | 5 | N55, M-running-work-decisions.answered-elsewhere, M-running-work-decisions.open, M-running-work-decisions.withdrawn and 1 more | CR2-089 |
| value | `ohne Ergebnis 18 Tsd. 2 tasks` | 2 | D114, V-plan-report~tokens | CR2-118 |
| message | `Führt aus: …`, `Niemals: changes anything at the provider` | 17 | D011, D012, D040, D041 and 13 more | ok (served text) |
| message | `Missing required parameter: '<store>'` | 4 | V-credentials-migrate~good, V-credentials-migrate~wrong, V-lesson-release~wrong, V-plan-resolve~wrong | CR2-303 |
| message | `do you wish to see all 30 possibilities` | 2 | S03, S04 | CR2-313 |
| message | `Headless or non-desktop environment: browser not supported` | 3 | D037, M-onboarding-entry.ssh-session, V-web-open~good | CR2-118 |
| message | `(no configuration of replan qualifies yet)` | 1 | D097 | CR2-118 |
| message | `differs from the recorded sidecar` | 9 | V-accept-edit-enrolment~good, V-accept-edit-epic~good, V-accept-edit-epic~wrong, V-accept-edit-lesson~good and 5 more | CR2-163 |
| message | `surface overlaps relay-auth-v2` | 6 | D093, U024, U025, M-running-work-control.decomposition and 2 more | ok (served text) |
| message | `refuse_lifecycle`, `degrade` | 1 | V-config-check~good | CR2-213 |

## 17. Address, case, and decided words

| Rule or decided word | What the screen says | Seen in | Verdict |
|---|---|---|---|
| Address: `du` (texts-and-languages.adoc:91) | `du` in every sentence but one: `rufen Sie das Verb einmal ohne --watch auf` | D003 | CR2-340 |
| Buttons keep the infinitive (:91) | `↑↓ wähle Enter ausführen Esc schließe`; `↑↓ bewege Enter öffne … Space klappen`: two forms in one line | D065, D072, D073, D097 and 39 more | CR2-354 |
| Sentence case (:97) | `Open Questions · 8 pending` | M-running-work-decisions.answered-elsewhere, M-running-work-decisions.open, M-running-work-decisions.withdrawn, V-questions~good and 1 more | CR2-344 |
| Sentence case (:97) | all other titles and labels: `Ended work`, `Running work`, `Machine settings` | D062, D063, N10, N19 and 18 more | ok |
| A phase is never named with its kind (:166) | `phase init`, `Phase init`; beside it `paused at execute` without | D065, D072, D073, D097 and 33 more | question 4 |
| Kind word: German `Epic` (:178) | `relay-hardening · epic · läuft`, `in epic Relay Hardening` | N21, N22, N28, N63 and 13 more | CR2-366 |
| `Finding` is Befund, `Task` is Aufgabe (:41) | `Findings`, `nach dem laufenden Task` | D024, D108, D130, D131 and 23 more | CR2-256 |
| `Merge` is never translated (:49) | `zusammengeführt` | D063, N32, N40, N66 and 16 more | CR2-091 |
| `Runtime` is the daemon (:64) | `the server`, `der Server` | D013, D037, D038, D040 and 13 more | CR2-379 |
| `Token`, das (glossary) | `einen Token`, `Den SonarCloud-Token` | D047, S09, M-onboarding-github.check, M-onboarding-providers.credentials and 3 more | CR2-256 |
| `Harness`, der (glossary) | `Ein Harness`, `Gib jeder Rolle ein Harness` beside `Einen Harness hinzufügen` | D045, D051, M-onboarding-catalogue.record, M-onboarding-harness.add and 7 more | CR2-256 |
| One word per value: held is `aufgehalten` (:135) | `1 aufgehalten`, `wartet: aufgehalten` | D019, D118, N14, N15 and 37 more | ok |
| End the plan…, never Cancel (:100) | `End the plan…` in the menu; `cancelled and archived` as the result | D073, D099, D104, N16 and 6 more | CR2-119 |
| End the epic…, never Cancel (:100) | `x Cancel…`, `x Brich das Epic ab…` | N22 | CR2-140 |
| Title and bands of the overview (assessment:1674-1678) | `What needs you · what runs`, `Needs you`, `Runs now`, `Waits`; `Was dich braucht · was läuft`, `Braucht dich`, `Läuft jetzt`, `Wartet` | D060, D061, D064, N01 and 29 more | ok |
| Groups and verbs of the needs (assessment:1477-1489, 1679-1682) | `Decide`, `Review`, `Unblock`, `This machine`; `Entscheiden`, `Prüfen`, `Lösen`, `Diese Maschine`; the thirteen verbs as decided | D060, N01, N02, N03 and 39 more | ok |
| Lost connection (assessment:1695) | `✗ reconnecting`, `✗ verbinde neu` | N08 | ok |
| Head of `needs` and its hint (assessment:1701) | `answer <n> acts on line n`, `answer <n> handelt auf Zeile n` | N36, N37, N38, S50 and 2 more | ok |
| Stale list (assessment:1703-1705) | `The numbers of the list are out of date`; `Hier ist die Liste erneut: nimm ihre Nummer oder die Kennung (unbekannt).` | N38 | CR2-294 |
| Reason of a pause (assessment:1684): the reason, not the state again | `paused at execute · paused`, `pausiert in execute · angehalten` | D060, D061, N01, N02 and 21 more | CR2-337 |
| Plural (texts-and-languages.adoc:92) | `Pläne 3 läuft` above `Aufgaben 4 laufen` | D118, N30, N31, S54 and 11 more | CR2-389 |

## 18. Can a person tell? (English, 80x24 unless named)

| Screen | What do I look at | In what state is it | What can I do | What will happen | Rows | Verdict |
|---|---|---|---|---|---|---|
| Console greeting | yes: `pm-mcpd 0.9.1 running · web paired` | yes: `! 18 need you ▶ 2 run ‖ 2 paused` | partly: `Type plans or tui to open the full-screen overview.`; nothing says how to see the 18 | no: `Leave it and open pm-operator again` does not help directly after opening | S01 | CR2-325 |
| Overview at 80 | yes: `What needs you · what runs` | partly: a held plan stands under `Runs now`, a paused one under `Waits` with `paused at execute · paused` | partly: `Enter open`, but the first row is a heading | no: nothing says that Enter unfolds a group | S13 | CR2-062, CR2-337, question 3 |
| Overview at 120 | yes: the same title, the act, the id and the kind on each row | yes: `execute 2/3 · 70 d 13 h · off track: repeating` | yes: each need ends with its command `answer Q-009` | partly: rows without an id lead to `questions` | S13 (120) | CR2-062, CR2-069 |
| Plan | yes: `… › Relay Hardening › Fix Relay Transport › TASK-003` | no: `running · 2 h 10 min · #214 · waits for held…` says two states | yes: `a actions`; menu `Pause…`, `End the plan…` | partly: `…` promises a question; the end is then called `cancelled` | S20, N16 | CR2-007, CR2-119 |
| Epic | yes: `relay-hardening · epic` | yes: `running · automatic · 1 of 3 at once`; each plan has glyph and word | partly: `Cancel…` can be read as closing the menu | partly: `Next plan: relay-reconnect-metrics` does not say that it starts | S24, N22 | CR2-140 |
| Project | yes: `Project: pm-mcp-clients` | no: `Work: 0 plans · 0 epics` while the explorer says 3 plans | no: no act is named | no | V-project~good | CR2-022 |
| Explorer | yes: `Projects`, `All projects · by name` | partly: `needs you: 2 · ready` says both | yes: `Enter actions`, `+ add`, `* favourite` | yes: the menu names each act | S25, N25 | CR2-173 |
| Ended work | yes: `Ended work · pm-mcp-clients` | partly: German `abgebrochen` for two outcomes; `released` for a plan and a project | yes: `Enter open`, `/ filter` | yes: opens the ended plan | S16, D063 | CR2-053, question 2 |
| Reports | yes: `Reports · 5 unread · 2 older` | partly: subjects are cut: `relay-docs waits: overlap…` | yes: `Enter details`, `e epic`, `p project` | partly: `e epic` can open the epic of a plan that is not in it | D113 | CR2-285, CR2-267 |
| System | yes: `System · pm-mcpd 0.9.1` | partly: `draining`, `stopping` and `Stopping when what runs is done` for one state | partly: printed, it ends in `plans · cleanup · system --window today` without a word | no for the printed form; yes in the menu `Stop…` | S54, N31, D118 | CR2-047, CR2-278 |
| Needs | yes: `Needs you · 18` | partly: `70 d …`, the age is cut | yes: every line has its command; `answer <n> acts on line n` | partly: `Release` lifts a hold here and gives up a project elsewhere | S50 | CR2-070, CR2-293, question 2 |
| Questions | yes: `Open Questions · 8 pending` | partly: `waiting since 16:02` without a day | no: no command is named | partly: `can be undone`, `blocks the plan` | V-questions~good | CR2-087, CR2-071, CR2-344 |
| A decision | yes: `Question Q-007 · plan fix-relay · execute` | yes: `blocks the plan · can be undone` | yes: `Rebase onto main? [Enter] other: 1-3 … l) later` | partly: the options do not show their consequence | S28, D056 | CR2-014, CR2-013 |
| Start dialogue | yes: `[1/2] Sources · What the plan starts from project pm-mcp-clients` | yes: step 1 of 2; each source `stored` | yes: `d) Description f) Documents i) Issue …` | yes: `[2/2] Ready · The plan starts from` before `Start the plan?` | D002, D083 | ok |
| Settings | yes: `Settings · How this machine is set up` | yes: every aspect with its value | yes: `Open: 1-13` | partly: rows 10 to 13 stand under `Tokens` | S42 | CR2-374 |
| Chat | yes: `Chat · fix-relay · with replan · the whole plan` | partly: a reply being written looks finished | no: nothing says that an empty line sends | no: `an empty line leaves it`, yet at a proposal Enter accepts | D108, D109 | CR2-015, CR2-016, CR2-133 |
| Cleanup | yes: `Cleanup cln-0012 · due since 2 Sep` | partly: the list hides items of the count | yes: `d) delete… r) ask me again in 3 days i) ignore x) leave items out` | yes: `delete…` asks `It cannot be undone.` first | S44, V-cleanup~delete | CR2-038 |

## The keys

Every key was pressed once at every level, each time from a fresh start of that level. The same key means the same thing when the column reads the same.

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

## Colour

The client uses the terminal's own colours: bold, faint, reverse, and red, green, yellow and cyan. It sets no background and no fixed colour value. How they look is therefore the choice of the person's terminal. The ratios below were measured with two common palettes: the defaults of xterm on black, and the profile "Basic" of the macOS terminal on white. WCAG 2.2 asks for 4.5:1 for text and 3:1 for signs.

| Colour | Used for | On black (xterm) | On white (macOS Basic) | Verdict |
|---|---|---|---|---|
| Foreground | all text | 16.67 | 21.00 | ok |
| Bold | headings, the place in the top row, the default of a prompt | 16.67 | 21.00 | ok |
| Red | the sign `✗`, the sign `!` of a failed landing | 3.60 | 8.92 | ok for a sign |
| Green | the sign `✓` | 9.73 | 3.25 | ok for a sign |
| Yellow | the signs `!` and `⚠` | 12.33 | 3.04 | ok for a sign |
| Yellow | the names of the options in every `--help`, which is text | 12.33 | 3.04 | CR2-211 |
| Cyan | the sign `▶`, the arrow before a remedy, key letters in the list of candidates | 10.61 | 2.96 | the letters and the arrow on white are just below 3:1; CR2-398 names the arrow, which is not cyan everywhere |
| Faint | the two thin rules of a full-screen view | 4.43 | 3.95 | ok, it carries no text |
| Reverse | the selected row | 16.67 | 21.00 | ok |
| Bright black | the descriptions in the list of candidates | 5.24 | 5.74 | ok; a person's own theme can put this colour close to the background, which was not measured; the only faint text of the client; the words are repeated by `help` |

No state is told by colour alone: with `NO_COLOR=1`, with `LANG=C` and with `TERM=dumb` every state keeps its word or sign (compared for every row).

## The two clients side by side

The web app was reviewed at the same time by another session (`02-second-ui-review`, findings `WR2-…`). What follows compares its tables with the ones above: 128 rows, 39 `different`, 39 `alike`, 36 `same fault`, 6 `better in the terminal`, 4 `different, decided`, 2 `better in the web app`, 2 `not comparable`. The work on what is marked `same fault` belongs together, since the words and the figures of both clients come from the same record.

### Every thing both clients show

`alike` means that a person who knows one client recognises the thing in the other; `different, decided` that the design, a settled question or the medium (a page beside a list of characters) explains the difference; `different` that a person who uses both would take one thing for two, or two for one; `same fault` that both have the same weakness; `better in …` names the client that does a task better.

#### Objects

| What | Terminal | Web app | Verdict | Findings |
|---|---|---|---|---|
| Plan in a list | `▸ plan  Fix Relay Transport`; in the printed `needs` cut to `Fix Relay Tran…` | icon, "plan", title; cut to "Fix Relay Tr…" while the lines below have room | same fault | CR2-063; WR2-079 |
| Plan in its own head | full screen by title, printed by id: `fix-relay · execute · running` | icon, "plan", title, the id beside it | different | CR2-055 |
| Epic in a list | `◇ epic  Relay Hardening` | icon, "epic", title | alike | - |
| Epic in its own head | by id: `relay-hardening · epic` | title with the id beside it; only the decomposition names the epic by its id | different | CR2-055; WR2-098 |
| Project | `pm-mcp-clients` on the full screen; the printed list also has `plan-marshall/pm-mcp-clients` | "pm-mcp-clients" where work is shown, "plan-marshall/pm-mcp-clients" where projects are chosen | same fault | CR2-177 |
| Decision, opened | headed by its id: `Question Q-007 · plan fix-relay` | headed by the title of the question; its chat is headed "Q-007" | different | WR2-325 |
| Decision in the list of what waits | `Decide   Q-009  plan  Drop the legac…`: the plan's title, not the question | the plan's title and "Decide", not the question | same fault | CR2-069; WR2-036 |
| Options of a decision | `2) Rebase onto main ←   2 of 3 votes · 2 models   clear majority` | cards with "recommended" and votes; "clear majority" stands on the weaker option too | different | WR2-108, WR2-319 |
| Decision in parts | one part after the other: `[part 2 of 3]` | all parts open at once, each with a choice already made | different | WR2-114 |
| Waiver | `Waiver request WR-2 · plan fix-relay` | "plan fix-relay asks for a waiver" | alike | WR2-317 |
| Report in the list | plan first, then the subject: `fix-relay   ended: merged (#214)` | subject first, "ended: merged (#214)"; the plan is the last part of the path below | different | WR2-222 |
| Answers in the completion report | `Q-011 Withdraw the plan? (you, cli)`, without the answer | "Q-011 Withdraw the plan? (you, cli, mbp-oliver)", without the answer | same fault | CR2-286; WR2-024 |
| Worker and its model | `implement · claude sonnet`, `implementer   claude   sonnet-4.5`, `claude:sonnet-5.5 · medium` | the same three ways on the plan, on System and in the report | alike | each form is drawn so (24-reports.adoc:182, 25-system.adoc:66); WR2-379 |
| Finding of an epic | `Statement`, `Rules`, `Origin`, `Proposal` | the same facts beside a list of findings | alike | WR2-329 |
| Sources of an epic | `2 documents, 1 issue`: how many, not which | "2 documents", "1 issue": how many, not which | same fault | CR2-150; WR2-313 |
| Side job of a project | `! landing landing CI failure · failed`: says its kind twice | "landing CI failure · failed" and "failed": says its state twice | same fault | CR2-076; WR2-293 |
| Paired device | `Firefox on mbp-oliver   dev-1   paired 12 May from loopback   last used 2 months ago` | name, when and from where it was paired, last use; on the phone only the name and the acts | alike | WR2-002 |
| Kinds of source for a plan | description, documents, issue, lesson, local changes, pull request | the same, in the same order; a recipe is a choice of its own | alike | - |

#### States

| What | Terminal | Web app | Verdict | Findings |
|---|---|---|---|---|
| Running | `▶ running`, cyan | "running" with a blue dot in every view | alike | - |
| Waiting for you | `! waiting`, `waiting for you`, yellow | "waiting for you", amber; grey in the list column, blue on the project's page | alike | CR2-160; WR2-069, WR2-151 |
| Paused | `‖ paused`; in one row twice: `paused at execute · paused` | "paused"; amber, grey or blue, depending on the view | alike | CR2-337; WR2-069, WR2-151 |
| Pausing | the head goes on saying `running`, while the menu offers `Start` | the head goes on saying "running"; "Pause" became "Start" | same fault | CR2-108; WR2-008 |
| Held plan, in its own head | says `waits for held…`, or nothing | says nothing; only the button "Resolve the hold" tells it | different | CR2-007; WR2-121 |
| Held plan, in its epic | `○ staged   relay-held-docs waits: held` | "waits: held" | alike | - |
| `angehalten` in German | a paused plan, and the runtime that stops: `runtime   wird angehalten` | a paused plan, beside "aufgehalten" for a held one in the same list | same fault | CR2-277; WR2-092, WR2-123 |
| Off track | `⚠ off track`; on the plan cut to `off t…`; not marked in the overview at 80 columns | "off track: repeating" with a second amber dot; the plan's banner does not name the task | same fault | CR2-072, CR2-074; WR2-076, WR2-078 |
| Staged | `○ staged`; says `can start` or what it waits for | "staged", grey, with what it waits for; the plan that can start does not say so | different | WR2-093 |
| Staged in German | `vorgesehen` in rows and counts | "vorgemerkt" in rows, "vorgesehen" in counts | different | WR2-092 |
| Done and planned parts of a plan | `✓ done`, `○ planned` | full and empty circle with the word | alike | WR2-101 |
| Aborted, cancelled, abandoned | a word for each in English; in German the first two are both `abgebrochen` | "cancelled" and "abandoned" carry the red dot of a failure | different | CR2-053; WR2-064 |
| Failed landing | `! landing failed`, the sign in red | red in every view | alike | CR2-348 |
| Failed plan, head of its report | `relay-failed · completion report · ended`; the failure stands in the line below | "ended" with a red dot: the failure is told by colour only | same fault | CR2-009; WR2-229 |
| Ended plan, opened again | `finalize · ended`, without outcome and without a way to the report | "ended"; the report is behind "Show the details" | different | CR2-009; WR2-085 |
| Ready project | `ready`; also said when the setup still needs you | "ready", green | alike | CR2-173 |
| Runtime that stops | `draining · 1 left`, `pm [stopping] ›`, `Stopping when what runs is done` | one line on System that says twice what is left | different | CR2-278; WR2-238 |
| Stop that came by a signal | `The drain was started by a signal; it cannot be withdrawn.` | the same line as for any stop, with "Withdraw the stop", which then fails | different | WR2-028 |
| Finished step of the machine setup | keeps its turning sign: `⠹ 31 roles assigned` | "31 roles assigned" beside a turning ring | same fault | CR2-249; WR2-191 |
| Failed check of a harness | `Verifying Aider`, nothing about what failed | a turning ring, nothing about what failed | same fault | CR2-030; WR2-017 |
| State words and evidence in German | English words stay: `running`, `setup of pm-mcp-clients`, `machine mock-machine` | English words stay: "setup of pm-mcp-clients", "ended: merged (#214)" | same fault | CR2-118, CR2-089; WR2-023, WR2-107 |

#### Numbers and times

| What | Terminal | Web app | Verdict | Findings |
|---|---|---|---|---|
| Count of what waits | `!18` in the header, `Needs you 18` | 18 in the rail and in the title of the browser tab | alike | - |
| Tasks of a plan | `2/3`, `2 of 3 tasks` | "2/3", "2 of 3 tasks"; in the head "task 3 of 3" | alike | - |
| Tokens | `≥ 412 k (≥ 380 k in · ≥ 32 k out)` | "≥ 412 k" with in and out behind it | alike | CR2-387; WR2-360 |
| Tokens that were not measured | `0 (0 in · 0 out)` | "input NaN M · cache read NaN M" | same fault | CR2-002; WR2-224 |
| Tokens of an ended plan | `tokens so far   412 k` | "tokens so far" | same fault | CR2-009; WR2-315 |
| Tokens of an epic, by plan | lists 1.52 M of `3.86 M` without a word | lists 120 k and 1.40 M under "≥ 3.86 M" without a word | same fault | CR2-152; WR2-096 |
| Thousands and decimals in German | a comma for thousands: `1,248 Bytes` | a point as the decimal sign: "1.9 GB" | different | CR2-167; WR2-263 |
| Jobs and locks | `locks  3 held`, `build  1 of 2 slots · 1 queued` | the 3 beside "Jobs" is the count of the locks | different | WR2-240 |
| What runs, before a stop | `3 plans · 1 epic · 4 tasks · 1 job · 5 workers` | "4 tasks · 3 projects" | different | WR2-242 |
| Steps of the machine setup | `[1/7] Providers`, although it is step 6 | the bar marks "1 Language" on screens of other steps | same fault | CR2-246; WR2-181 |
| Running time of a plan in a list | `execute 2/3 · 70 d 11 h`: the plan's or the phase's? | "70 d 4 h": the plan's or the phase's? | alike | the terminal draws one bare time (15-overview.adoc:38); WR2-067 |
| How long something waits | `70 d …`, cut at 80 columns; a clock time in `questions` | "16 Oct, 16:02" on the row of a decision | different | CR2-070, CR2-071 |
| Age of a report | `2 months ago` in the list, `71 d ago` in the report itself | "2 months ago" on every row; one adds "sent 16 Oct, 11:40" | same fault | CR2-270; WR2-359 |
| When a plan ran | `20 min, 10:40 to 11:00`, with the pause | "2 h 30 min", without from, to and pause | different | WR2-228 |
| How long the runtime runs | `running since today 08:14 · 6 h 12 min` | missing | different | WR2-237 |
| Moment of a consent | `2026-10-12T09:00:00Z` | "16 Oct, 16:02" | different | CR2-239 |
| Moment in the activity of a task | `16:02:11` | "16:02:11" | alike | - |
| What the planning role knows | `as of 12:00` | "as of 12:00:00" | different | WR2-328 |
| Next check of the cleanup in German | `Die nächste Prüfung ist tomorrow 03:00.` | "Die nächste Prüfung ist tomorrow 03:00." | same fault | CR2-118; WR2-230 |
| Token that expires soon | `⚠ expires in 9 days`, yellow | "token expires in 9 days", in the same grey as the rest | different | WR2-214 |
| How long finished work is kept | not said where a cleanup is due | not said on the page of the cleanup | same fault | CR2-287; WR2-234 |

#### Acts

| What | Terminal | Web app | Verdict | Findings |
|---|---|---|---|---|
| Lifting a hold | group `Unblock`, act `Release` | "Unblock" on the row, "Resolve the hold" in the plan | different | none: the terminal's word is decided; it is a question to the operator |
| Reviewing the findings of an epic | act `Review`, title `Findings review` | act "Triage" | different | none: neither review reports the word as a fault |
| Ending a plan | menu `End the plan…`, command `plan cancel`, result `cancelled and archived` | menu "Cancel"; in the dialog of a hold "End the plan…" and "Abort the plan…" | different | CR2-119; WR2-082, WR2-125 |
| What ending a plan means | `End the plan?` names neither the plan nor what ends with it | the dialog does not say which jobs and tasks end | same fault | CR2-103; WR2-127 |
| Ending an epic | `Cancel…`; the epic ends at once, without a question | "Cancel"; a dialog asks, and counts one plan where three end | different | CR2-017, CR2-140; WR2-082, WR2-133 |
| Pause and start again | `Pause…`, `Start` | "Pause", "Start"; "Pause" and "Chat" change places from plan to plan | alike | WR2-377 |
| When a pause takes effect | each of the three points with a line of what it means for the work | "Now", "After the current task", "After the current phase" and nothing beside them | different | WR2-126 |
| Starting the next plan of an epic | answers `relay-reconnect-metrics started (2 of 3 at once)` | no line says which plan was started | different | WR2-134 |
| A decision that cannot be undone | asks `Decide? [Enter]` without naming the choice | sends at once, without a question | different | CR2-013; WR2-387 |
| Sending in the chat | an empty line sends | Enter sends | different | CR2-016 |
| Opening a proposed plan of a decomposition | not possible, the list is printed | not possible, the card does not open | same fault | CR2-019; WR2-007 |
| Acts of an overdue wait | `Check again now`, `Cancel the CI run…` | "Observe now", "Cancel run" without "…" | different | WR2-141 |
| Way out of a question | names what stays: `n) no, keep it`, `k) keep it running` | four names: "Keep it", "Keep it running", "Cancel", "Back" | different | WR2-167, WR2-244 |
| After a stop was asked for | offers `stop --now` and `stop --withdraw`; what still happens is not said | "Keep it running" closes the question, and the runtime still stops | same fault | CR2-262; WR2-244 |
| Answer to an act on the runtime | a bare word: `runtime   stopping`, `runtime   upgrade withdrawn` | a withdrawn stop vanishes without a word | same fault | CR2-261; WR2-280 |
| Restarting the runtime | `Restart when done`: "then the runtime stops"; not that it starts again | "When what runs is done": "then the runtime stops"; not that it starts again | alike | the sentence is the decided one (25-system.adoc:171); WR2-375 |
| What a cleanup deletes | epics, reports and a project are counted; the list shows plans only | the button and its question leave out the read reports and the project | same fault | CR2-038; WR2-026 |
| Withdrawing a consent | asks which one before the list is shown, then asks again | one click withdraws; the message does not say which one | different | CR2-034; WR2-217 |
| Unenrolling a project with running work | the question is asked although work runs | the question is asked although work runs | same fault | CR2-165; WR2-172 |
| Confirming the harnesses | `Default: claude`, `Enrol them? [Enter]`: not which ones | "Default: claude", "Enrol them": not which ones | same fault | CR2-229; WR2-190 |
| Checking the providers | neither what was checked nor when a token expires | neither which provider was checked nor whether it passed | same fault | CR2-225; WR2-020, WR2-208 |
| Form of the verbs in German | two forms in one line: `↑↓ wähle   Enter ausführen` | two forms among the buttons: "Starte den Plan", "Entscheidung öffnen" | same fault | CR2-354; WR2-312 |
| `?`, `/` and Escape | help, filter, one step back or close | the same | alike | - |
| `g` and the digits | `g` jumps to the top, a digit acts on a row | `g` with a digit opens a view | different, decided | - |

#### Headings, empty texts and errors

| What | Terminal | Web app | Verdict | Findings |
|---|---|---|---|---|
| The list of what waits | `Needs you`; in the line of keys also `! what waits` | "What waits" | different, decided | - |
| Path above an object | `pm-mcp-clients › relay-hardening` | a trail such as "Projects / …" | alike | WR2-292 |
| Heading of the reports | `Reports · 5 unread · 2 older` | "Reports" with the count of unread ones beside it | alike | WR2-356 |
| Heading of the decisions | `Open Questions · 8 pending` | "Decisions" | different, decided | CR2-344 |
| Setting up a project | `setup needs: decision`, `Continue the project's onboarding` | "Start the setup", "to begin onboarding" | same fault | CR2-371; WR2-344 |
| Nothing waits | `Nothing needs you.` | "Nothing waits for you." | alike | - |
| Nothing runs in a project | `No active work in this project.`, or an empty screen | "No active work in this project.", "Nothing runs in this project right now." | same fault | CR2-085; WR2-068 |
| No open decision | `No open questions.` | "No open decisions. Running plans will ask when a decision is needed." | alike | - |
| No new report | `Nothing new. Reports you have read are not shown any more.` | "Nothing new" | alike | - |
| No project | `No project is enrolled yet. + add a project starts one.`; the key is called `+ add` | the same sentence; the button is called "Add a project" | same fault | CR2-176; WR2-333 |
| No ended work | `Nothing in all has ended yet.` | "Nothing in plan-marshall has ended yet." | different | CR2-339 |
| Nothing to clean up | `Nothing is due. The next check is tomorrow 03:00.` | the same sentence | alike | - |
| Filter without a match | an empty screen | "Nothing matches the filter.", also where an epic has no workstreams and no filter | different | CR2-060; WR2-095 |
| Ended plan without a result | `no deliverables yet: it ended in refine` | "no deliverables yet" | same fault | CR2-266; WR2-227 |
| Failure the client does not know | `The runtime refused the request`, `Update the client and try again`; the details say nothing more | the same words; the details say nothing more | same fault | CR2-272; WR2-062 |
| The runtime does not answer | the same refusal and the advice to update, under `✗ reconnecting` | "plan-marshall is not reachable on this machine", with the command to start it | different | CR2-042 |
| The live connection is lost | the old counts stay, no sign | after 18 seconds "The event stream is offline"; the old rows stay | different | CR2-094; WR2-063, WR2-276 |
| An object that does not exist | `No plan called nope` for a plan; `This entry does not exist` for the rest, naming nothing | five texts, by kind of object | different | CR2-159; WR2-037, WR2-044 |
| Decision answered elsewhere | stays open; the answer is then refused with `This entry does not exist` | vanishes, and another decision stands in its place, ready to be sent | different | CR2-138; WR2-010 |
| Report whose object has moved on | opening the report of `relay-token-store` leads to its epic, which does not list it | "Show the details" of Q-009 leads to a list without Q-009 | same fault | CR2-267; WR2-226 |

#### Tasks

The numbers are those of the two reviews: in the terminal every key press, with the letters of a typed command; in the web app steps of the pointer and keys of the keyboard, where every Tab on the way counts and a typed text counts as one. They are not the same unit, so the verdict rests on the way and its result, not on the smaller number.

| What | Terminal | Web app | Verdict | Findings |
|---|---|---|---|---|
| See what waits | 6 keys, 0 decisions; each line names its command | 0 steps, 0 keys: the first page | alike | CR2-293; WR2-036 |
| See what runs | 7 keys, 0 decisions | 1 step, 2 keys | alike | - |
| Answer a question | 15 keys, 1 decision; 6 keys from the overview | 3 steps, 4 keys from the row, 1 decision | alike | - |
| Take a decision in parts | 20 keys, 3 decisions; one part at a time | 5 steps, 42 keys, 3 decisions; all parts open at once | better in the terminal | CR2-129; WR2-114 |
| Clear a hold | 57 keys, 1 decision; the command needs an id that is hard to find | 2 steps, 24 keys; the act stands on the row | better in the web app | CR2-107; WR2-277 |
| Read a report and mark it as read | 30 keys, 0 decisions; 2 keys from the overview | 2 steps, 24 keys; Back skips the list | alike | CR2-280; WR2-267 |
| Start a plan from a description | 53 keys, 2 decisions | 6 steps, 38 keys, 2 decisions; the focus is lost after every step | alike | WR2-265 |
| Start an epic | 56 keys, 2 decisions from a description; 43 keys from an issue | 7 steps, 77 keys, 2 decisions from an issue; the page is headed "Start a plan" | better in the terminal | WR2-158 |
| Pause a plan | 22 keys, 1 decision; 3 keys from the plan | 2 steps, 29 keys, 1 decision | alike | CR2-108; WR2-008 |
| Resume a plan | 25 keys, 0 decisions; answers `relay-metrics started` | 1 step, 25 keys; no message | alike | WR2-265 |
| End a plan | 33 keys, 1 decision; says that the plan has ended | 4 steps, 9 keys from "More", 1 decision; does not say that the plan has ended | better in the terminal | CR2-119; WR2-266 |
| Follow a plan to a task's activity | 3 keys, 0 decisions | 2 steps, 48 keys; at 1024 px the activity cannot be read | better in the terminal | WR2-001, WR2-265 |
| Chat with the planning role | 44 keys, 2 decisions; an empty line accepts the proposal, although the head says that it leaves | 4 steps, 28 keys; the reply stands below the window | alike | CR2-015, CR2-016; WR2-032 |
| Find something | 9 keys, 1 decision | 2 steps, 3 keys | alike | - |
| Enrol a project | 30 keys, 0 decisions; works as far as the test runtime goes | 3 steps, 20 keys; "Continue" on step 2 returns to step 1 | better in the terminal | WR2-030, WR2-380 |
| Change a value of the machine | 36 keys, 1 decision; the result shows two different values | 3 steps, 26 keys; "Saved" is told twice | better in the web app | CR2-036; WR2-290 |
| Change a value of a plan | 42 keys, 2 decisions; the test runtime refuses the change | 4 steps, 40 keys; Escape drops a change without a question | alike | WR2-033 |
| Change a value of a project | 46 keys; the test runtime refuses, and the refusal names no remedy | 3 steps; the test runtime refuses, and the page says so twice | same fault | CR2-227; WR2-152 |
| Set up the machine, every step | 29 keys, 15 decisions, 20 steps; the choice of a step appears only after Enter | 16 acts, about 350 keys, 1 typed value; every new step takes the focus | better in the terminal | CR2-219 |
| Clean up | 12 keys, 1 decision | 4 steps, 33 keys, 1 decision | alike | CR2-038; WR2-026 |
| Pair a device | 9 keys, 0 decisions: shows the code | 2 steps: takes the code | different, decided | CR2-039 |
| Revoke a device | 33 keys, 1 decision | 5 steps, 32 keys, 1 decision | alike | - |
| Check the system | 7 keys, 0 decisions, 23 lines | no count in its review | not comparable | - |
| Restart the runtime | 17 keys, 1 decision, 17 lines | no count in its review | not comparable | - |

The web app's review counted neither checking the system nor restarting the runtime as a task, so for these two the ways cannot be compared, only the screens in the rows above.

### What could not be compared

- **Screen for screen in pictures.** The web app is one page with a list and an object beside each other; the terminal has one level at a time. The tables compare words, states, acts, figures and order, not places.
- **Dictation, the process designer, the settings of the browser.** The terminal has no such screens.
- **`accept-edit`, `config check`, `sweep`, `lesson`, `catalogue`.** The web app has no such screens.
- **The setup of a project after step 2.** The mock ends it there in the web app.

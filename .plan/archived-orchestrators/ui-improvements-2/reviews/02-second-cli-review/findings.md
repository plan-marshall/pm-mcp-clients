# Findings

403 findings, numbered once and never renumbered. `blocker`: unusable or unreadable. `major`: a person is misled, or cannot do the task. `minor`: rough. `polish`: a detail. The rows are those of [coverage.md](coverage.md); a name that starts with a small letter or with `T` and a number is a walk of [tasks.md](tasks.md). Pictures lie in `.plan/temp/02_second_cli_review/` on the operator's machine and are not part of the repository.

Evidence: `seen` was read on a picture; `concluded` follows from what was seen and says so. `reproduced twice` means that a second reviewer, who knew the claim and the keys but not the reasoning, found the same on fresh captures. Lines of `doc/design/` and `doc/specification/` are those of the reviewed commit `3487d41c4`.

## Major (42)

### CR2-001 — --tokens and --components print the plain tree and no breakdown

- **Dimension:** completeness
- **Severity:** major
- **Area:** Overview, needs, running work
- **Screen and state:** `V-plan`, `M-running-work-process.tokens-complete`, `M-running-work-process.tokens-partial`, `M-running-work-process.tokens-none`, `M-running-work-process.tokens-not-measured`
- **How to reach it:** plan fix-relay --tokens [--components]
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** the same 18 lines as --print; no line by phase, by role or raw, and no word that there is none, although the line itself says "plan fix-relay --tokens"
- **Why it is wrong:** 16-plan-view.adoc:223 (--tokens prints by phase and role after the tree, --components adds the raw figures). Whoever follows the command the screen offers gets the same screen again. Whether the mock serves the breakdown could not be read; the silence is the client's either way.
- **Picture:** `V-plan__80x24__en__dark__tokens.png`
- **Proposed change:** Print the figures by phase and role after the tree, or one line that no breakdown is known yet.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-002 — Tokens that were not measured are printed as 0

- **Dimension:** correctness
- **Severity:** major
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-process.tokens-not-measured`
- **How to reach it:** plan fix-relay --tokens, running-work/process.tokens-not-measured
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "tokens so far   0 (0 in · 0 out)" / "Tokens bisher   0 (0 rein · 0 raus)"
- **Why it is wrong:** The mock serves `not_measured` with 0 of 17 tasks measured; shared/plan-view.adoc:249-250 writes "not measured · 3 of 3 tasks not measured", never 0. The person reads that the plan has cost nothing.
- **Picture:** `M-running-work-process.tokens-not-measured__80x24__en__dark.png`
- **Proposed change:** Print "not measured · 17 of 17 tasks not measured".
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-003 — At 120 columns the filter leaves out needs behind "9 more"

- **Dimension:** correctness
- **Severity:** major
- **Area:** Overview, needs, running work
- **Screen and state:** `N03`, `N04`
- **How to reach it:** plans, then /fix
- **Size, language, mode:** 120 and 200 columns, en and de; at 80 columns both needs are found
- **What a person sees:** / fix / 1 Waive   Fix Relay Transport / Fix Relay Transport   execute 2/3 …
- **Why it is wrong:** Plain reading: The need `Release Fix Relay Transport` is missing because it stood behind `9 more`. A person who filters for a plan concludes that nothing else waits on it. That a folded group at 80 columns is searched by its first item only is likely, but was not seen.
- **Picture:** `N04__120x40__en__dark.png`
- **Proposed change:** Match against every need and plan of the view, also those behind `N more` or in a folded group.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-004 — What an act prints is covered by the view at once

- **Dimension:** lack of bugs
- **Severity:** major
- **Area:** Overview, needs, running work
- **Screen and state:** `k-overview120-one`, `N63`, `C4-from-overview`, `s-decide-120`, `C7-resume-view`, `T7-from-view`
- **How to reach it:** plans at 120 columns, 1 (or 1, Enter); at 80 columns 1, Enter, j, Enter; running-work
- **Size, language, mode:** 120x40 and 80x24 en
- **What a person sees:** Row "1 Waive   Fix Relay Transport … questions": after 1 or Enter the overview stands there as before. In the output between leaving and drawing the view again stands the whole list "Open Questions · 8 pending"; it is on the screen only after q, printed above "While the overview was open: nothing arrived." Key 9 on "9 Review … epic findings relay-hardening" does open its dialogue.
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:54 "Enter on a need runs the command … and returns to the overview when the act ends"; an act that only prints ends at once, so its text is covered. This is the first of the 18 needs: the person presses Enter, sees nothing, takes the key for dead and cannot decide the waiver from here. CR2-069 names the missing id, CR2-026 the same covering for a refusal; that the list is hidden is new. It holds for acts that change something too: "relay-metrics started" and "fix-relay pausing after the task" are on the screen only after `q`, and so is the answer to a decision that cannot be undone ("Q-009 answered: Delete them now."). Nothing is lost: it stands in the normal screen.
- **Picture:** `C4-from-overview__80x24__en__dark__step-07.png`
- **Proposed change:** Keep the printed list on the screen until a key is pressed, or open the one question of that plan.
- **Old id:** AD-33, AD-50, AD-68
- **Evidence:** seen, reproduced twice

### CR2-005 — Acts that cannot be undone run from options without a consent

- **Dimension:** correctness
- **Severity:** major
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-cancel`, `U039`, `D103`
- **How to reach it:** plan cancel fix-relay --reason obsolete --keep-pr; plan resolve relay-cursor-order H-0001 --act accept | abort
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "✓ fix-relay cancelled and archived"; after `--act accept` and `--act abort`: "relay-cursor-order goes on", each at once
- **Why it is wrong:** 19-actions.adoc:106-108 (the consent always comes after the reason, y sends) and :312-345 (accept the change and abort the plan confirm first and name what follows). A command recalled from the shell history ends a running plan.
- **Picture:** `V-plan-cancel__80x24__en__dark__reason.png`
- **Proposed change:** Ask the consent also when the reason or the act came as an option; an option never answers it (19-actions.adoc:123).
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-006 — An aborted plan is reported as going on

- **Dimension:** correctness
- **Severity:** major
- **Area:** Plan, activity, holds
- **Screen and state:** `D103`
- **How to reach it:** plan resolve relay-cursor-order H-0001 --act abort, control.holds
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "relay-cursor-order goes on" / "relay-cursor-order läuft weiter", the same line as for --act accept (U039)
- **Why it is wrong:** Plain reading: abort ends the plan (shared/work-actions.adoc:138, The Epic Is Told: its Abort is a cancel to the epic). The person believes the abort failed or that the plan still runs.
- **Picture:** `D103__80x24__en__dark.png`
- **Proposed change:** Print the outcome of the act that was sent: `✓ relay-cursor-order aborted and archived`.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-007 — A held plan does not say what holds it, or since when

- **Dimension:** completeness
- **Severity:** major
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan`, `S20`, `N14`, `N15`, `N16`, `U029`, `U040`, `U041`, `D143`, `S23`, `S33`, `D097` and 19 more (named in coverage.md)
- **How to reach it:** plan <id> (a), states without key, control.ready, control.overdue, control.holds; fully-onboarded for S33
- **Size, language, mode:** 80 and 120, en and de, full screen and printed
- **What a person sees:** relay-cursor-order: "execute · running" over a menu "Accept the change… / Abort the plan…"; relay-docs: "execute · staged" over "Retry now"; fix-relay: "execute · running · 2 h 10 min · #214 · waits for held" (at 80 "waits for held…", de "wartet auf aufge…"); the printed plan says only "running"
- **Why it is wrong:** 16-plan-view.adoc:53: the state is one of a closed list, and a held plan names its hold with kind and since when (`execute · held · holds: a condition since 14:02`). The person is offered Retry, Accept or Abort in a menu that names neither the cause nor the file; for Accept both are shown only after it is chosen, and since when is shown nowhere. For fix-relay the mock itself serves `running`; for the other two it serves the hold.
- **Picture:** `S33__80x24__en__dark.png`
- **Proposed change:** Show `held · holds: <kind> since <time>` with its cause below the head, in the view and in the print, and never the kind as the object of 'waits for'.
- **Old id:** TE-64, TE-65, TE-99, TE-160
- **Evidence:** seen, reproduced twice

### CR2-008 — Enter on a held plan's waiting step answers "No open questions."

- **Dimension:** correctness
- **Severity:** major
- **Area:** Plan, activity, holds
- **Screen and state:** `s-hold-frame`, `T7-resume`, `C7-resume-view`
- **How to reach it:** plan relay-cursor-order, plan relay-metrics or plan profile-loader, Enter on "! waiting   phase …"; running-work
- **Size, language, mode:** 80x24 en
- **What a person sees:** "Profile loader · finalize · paused · waits for stalled" with the waiting phase selected; Enter closes the view: "No open questions. / While pm-mcp-core › Profile loader › phase finalize was open: nothing arrived."
- **Why it is wrong:** doc/design/terminal-client/16-plan-view.adoc:56: Enter on a node that waits for the operator leads to what waits. Here the step waits for a hold and the client looks only for a decision. The person who presses Enter on the one line marked "!" loses the view and reads that nothing is open, while the plan stays held until they act. The way to the acts exists: the key line names "a actions", and where the mock serves the hold they are offered there.
- **Picture:** `T7-resume__80x24__en__dark__step-05.png`
- **Proposed change:** On a step that waits for a hold, open the hold with its cause and its acts, as a does.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-009 — An ended plan hides its outcome, its end and its report

- **Dimension:** completeness
- **Severity:** major
- **Area:** Plan, activity, holds
- **Screen and state:** `U005`, `D072`, `D073`, `M-running-work-process.ended-plan`
- **How to reach it:** plan session-log-merged, c, process.ended-plan
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Session log, landed · finalize · ended · 1 h 30 min", "tokens so far"; the footer has no `c`, and pressing c changes nothing on the screen The act menu offers "Pause…" and "End the plan…".
- **Why it is wrong:** 16-plan-view.adoc:189 (the header names outcome, reason and when) and :47 (`c completion report` for an ended plan). The mock serves outcome merged, reason 'the change landed' and an end time ('landed' on the screen is only the title). A person cannot tell merged from cancelled and cannot open the report.
- **Picture:** `U005__80x24__en__dark.png`
- **Proposed change:** Show outcome, when and reason in the head, offer `c completion report` in the footer, and open it.
- **Old id:** TE-77
- **Evidence:** seen, reproduced twice

### CR2-010 — plan without an id denies the two plans that run

- **Dimension:** correctness
- **Severity:** major
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan`, `V-epic`
- **How to reach it:** plan, no keys, running-work
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "No running plans." / "Keine laufenden Pläne." while the counts of every full-screen view of the same state read "▶2"
- **Why it is wrong:** 01-commands.adoc:234 (plan without an id lists the running plans); the mock serves fix-relay and session-log as running in GET /api/v1/plans. The person concludes that nothing runs.
- **Picture:** `V-plan__80x24__en__dark__no-id.png`
- **Proposed change:** List the running plans with id, phase and state, and say 'No running plans.' only when there are none.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-011 — An option number that does not exist is recorded as the answer

- **Dimension:** correctness
- **Severity:** major
- **Area:** Decisions and chat
- **Screen and state:** `V-answer`
- **How to reach it:** answer Q-007 9, running-work decisions.open
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** ✓ Q-007 answered: 9.
- **Why it is wrong:** Q-007 has options 1 to 3. A typing slip is confirmed as an answer with exit code 0, and the person believes that the decision is made. The dialogue itself refuses the same input (`9 is not offered here: Enter, 1-3, …`; 03-dialogues.adoc:53). The mock accepts any answer; whether the runtime would refuse the 9 was not seen, but the client neither checks it nor shows the chosen option.
- **Picture:** `V-answer__80x24__en__dark__option-9.png`
- **Proposed change:** Refuse a number outside the offered options with the dialogue's own line and exit 1, and send nothing.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-012 — Own words given as an option are recorded without a read-back

- **Dimension:** correctness
- **Severity:** major
- **Area:** Decisions and chat
- **Screen and state:** `V-answer`
- **How to reach it:** answer Q-007 --words rebase, running-work decisions.open
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** ✓ Q-007 answered: rebase.
- **Why it is wrong:** Own words are interpreted, and `nothing is recorded before Enter` (14-transcripts-decisions.adoc:146; shared/decisions.adoc:113). Here the person never learns how the words were understood, and the line reads as if an option named rebase was chosen instead of `answered in your own words`.
- **Picture:** `V-answer__80x24__en__dark__words.png`
- **Proposed change:** Show the read-back with `Correct? [Enter]` in a terminal, and end with `answered in your own words`.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-013 — Confirmation of an irreversible decision does not name the chosen option

- **Dimension:** correctness
- **Severity:** major
- **Area:** Decisions and chat
- **Screen and state:** `D056`
- **How to reach it:** answer Q-009, then 1; running-work decisions.open
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** Your decision · Q-009 · ⚠ cannot be undone / Decide? [Enter]   b) back   ?   ›
- **Why it is wrong:** The transcript restates the option and `Follows: …` between these two lines (14-transcripts-decisions.adoc:68-75). After a slip (1 instead of 2) nothing on the confirmation says that `Delete them now` is about to be sent, and one Enter deletes for good.
- **Picture:** `D056__80x24__en__dark.png`
- **Proposed change:** Put the chosen option in words, and what follows from it, between the heading and the question.
- **Old id:** none
- **Evidence:** seen, reproduced twice. On `main` since: settled by #979: the confirmation names the option and what follows from it before it asks

### CR2-014 — Options hide their trade-off and consequences, also when irreversible

- **Dimension:** completeness
- **Severity:** major
- **Area:** Decisions and chat
- **Screen and state:** `S28`, `S29`, `S30`, `N47`, `N48`, `N49`, `N55`, `N56`, `N57`, `D055`, `D056`, `V-answer`
- **How to reach it:** answer Q-009, Q-016, Q-012, Q-007; also ? and ?2
- **Size, language, mode:** all sizes and languages
- **What a person sees:** 1) Delete them now   1 of 3 votes · 1 model
- **Why it is wrong:** The decision carries for this option `Breaking change for existing v1 consumers`, for Q-016 `A finished plan rings` / `Silent by default` (visible in `questions --json`). Every option always has its trade-off, and `A client shows an element when the decision carries it` (shared/decisions.adoc:37-43). The person chooses without the one line that explains the option; neither ? nor ?2 shows it.
- **Picture:** `S30__80x24__en__dark.png`
- **Proposed change:** Print each option's trade-off, or its consequence, on an indented line below its label.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-015 — Chat head says an empty line leaves; at the proposal it accepts

- **Dimension:** ambiguity
- **Severity:** major
- **Area:** Decisions and chat
- **Screen and state:** `S41`, `N58`, `U031`, `D108`, `D130`, `D131`, `D132`, `D133`, `D136`, `V-plan-chat`, `U017`, `D089`
- **How to reach it:** plan chat fix-relay with an open proposal
- **Size, language, mode:** all three
- **What a person sees:** Head: "an empty line leaves it" / "eine leere Zeile verlässt ihn"; below it "Accept? [Enter]   r) reject   ?  ›" / "Annehmen? [Enter]   l) lehne ab   ?  ›". q (de v) is not in the prompt.
- **Why it is wrong:** terminal-client/19-actions.adoc:463 names "an empty line as the first line, q or Ctrl+D, also at Accept?" as leaving and 19-actions.adoc:467 "Enter accepts": the two rules contradict each other on one screen. A person who presses Enter to leave accepts a change to a running plan. The words come from the design itself (28-chat.adoc:23), so the design changes first; see the questions in clusters.md.
- **Picture:** `S41__80x24__en__dark.png`
- **Proposed change:** At Accept? name q) leave in the prompt, and drop the head's sentence while a proposal is open.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-016 — Nothing says that a chat message is sent by an empty line

- **Dimension:** UX
- **Severity:** major
- **Area:** Decisions and chat
- **Screen and state:** `D109`, `D110`, `D132`, `D133`
- **How to reach it:** plan chat <plan>, type a text, Enter
- **Size, language, mode:** all three
- **What a person sees:** "you  › What is left?" then only "  › "; the next line "Start a follow-up" becomes part of the same message. The one hint on the screen is "an empty line leaves it".
- **Why it is wrong:** terminal-client/19-actions.adoc:462 "A message is one line or several, sent by an empty line", which no screen says. The person waits for an answer that was never asked for, and the hint makes the very key that sends look like the way out. The rule is decided (19-actions.adoc:462); what is missing, in the design too, is a word on the screen.
- **Picture:** `D110__80x24__en__dark.png`
- **Proposed change:** Say it at the second line, for example "  › (an empty line sends)", and word the head "an empty first line leaves it".
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-017 — Cancelling an epic ends it at once without a question

- **Dimension:** UX
- **Severity:** major
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-cancel`, `D101`
- **How to reach it:** epic cancel relay-hardening, control.epic
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** ✓ relay-hardening cancelled
- **Why it is wrong:** 19-actions.adoc:204: the verb asks first, with what happens to its plans and the reason. A person who types it ends an epic with running plans and never learns what became of them. The walk shows it: six plans, a running and a paused one among them, are cancelled with it; the result line does not say so, only `epic relay-hardening` shows it afterwards.
- **Picture:** `V-epic-cancel__80x24__en__dark__good.png`
- **Proposed change:** Ask before ending the epic, name its plans and the choice for them, and take the reason.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-018 — Needs in the epic view name the command just typed

- **Dimension:** UX
- **Severity:** major
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic`
- **How to reach it:** epic relay-hardening --tokens, control.epic
- **Size, language, mode:** 80 and 120
- **What a person sees:** 2 Retry plan Drop the lega… 70 d … epic relay-hardening / 3 Release plan Fix Relay Tra… 70 d … epic relay-hardening
- **Why it is wrong:** The command leads back to the very same print, which offers no retry and no release (19-actions.adoc:305 has these acts offered on `plan` and `epic`). Rows 5 and 6 only say `questions` without an id. The person runs in a circle.
- **Picture:** `V-epic__120x40__en__dark__tokens.png`
- **Proposed change:** Name on each need the command that performs it, or offer the act in this view.
- **Old id:** TE-66
- **Evidence:** seen, reproduced twice

### CR2-019 — The decomposition is only printed: no plan can be opened or agreed, a failed check names no way on

- **Dimension:** completeness
- **Severity:** major
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-decompose`, `V-epic-review`, `U024`, `U025`, `D093`, `M-running-work-control.decomposition`
- **How to reach it:** epic review relay-hardening, control.decomposition, keys 1, +, Enter
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** The list of the draft with "1)" and "2)" before the plans, numbered anew in each workstream, then "✗ surface overlaps relay-auth-v2 (pm-api/src/cursor)" and "1 check fails". Then the program has ended; there is no prompt.
- **Why it is wrong:** 18-starting.adoc:383-422 and 19-actions.adoc:34 decide a dialogue with numbers, +, chat, draft again and agree, and put the check on the line of the failing plan. The numbers stand there as if they could be typed, yet the verb ends; no act and no other command is named, and the second plan of the overlap is missing. A person cannot edit, add or agree. The commands exist (`epic review --agree`, `epic instruct`, `epic decompose --instruction`), but only `--help` names them.
- **Picture:** `U024__80x24__en__dark.png`
- **Proposed change:** Open the decided dialogue below the list, numbered through, with the check on the failing plan. Without input, name the commands that change and agree it.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-020 — The watches review shows no watch, only a finish question

- **Dimension:** completeness
- **Severity:** major
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-watches`, `U038`
- **How to reach it:** epic watches relay-hardening, control.review
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Finish   y) yes   n) no  ›   › / Schließe die Prüfung ab   j) ja   n) nein  ›   ›
- **Why it is wrong:** Plain reading: The help says the verb displays the watches, and the epic view says `Watches 4 open` and names this command. Here there is no title, no count and no watch, so a person cannot read them and is asked to close something unseen. Every watch the mock serves for this review is already decided; a review with an open one was not captured.
- **Picture:** `U038__80x24__en__dark.png`
- **Proposed change:** Print the title, the count and each watch with its decision before asking to finish, and say what finishing does.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-021 — The release confirmation does not say that running plans end

- **Dimension:** completeness
- **Severity:** major
- **Area:** Projects and starting work
- **Screen and state:** `V-project-release`, `D080`
- **How to reach it:** project release pm-mcp-clients, fully-onboarded (3 plans, 1 epic run)
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Release pm-mcp-clients?", "What stays …", "no plan runs in pm-mcp-clients", then "Reason  ›"; "Afterwards" appears only after the reason is typed; the result is only "✓ pm-mcp-clients released"
- **Why it is wrong:** 17-projects.adoc:309-312 puts "What ends  3 plans, each ended as released and archived; 1 epic …" first, and :320-325 lists what ended. A person confirms without knowing that three plans and an epic end.
- **Picture:** `D080__80x24__en__dark.png`
- **Proposed change:** Print What ends, What stays and Afterwards before the reason is asked, and list what ended afterwards.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-022 — `project <id>` reports no work for a busy project

- **Dimension:** correctness
- **Severity:** major
- **Area:** Projects and starting work
- **Screen and state:** `V-project`
- **How to reach it:** project pm-mcp-clients, fully-onboarded
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Work: 0 plans · 0 epics", "Favourite: no", nothing about needs
- **Why it is wrong:** `projects` in the same state shows "needs you: 2 · ready · 3 plans · 1 epic" for the same project; a person concludes the project is idle. No verb opens one project by design (01-commands.adoc:187).
- **Picture:** `V-project__80x24__en__dark__good.png`
- **Proposed change:** Print the same row facts as `projects`, or drop the view and show the filtered list as 01-commands.adoc:187 decides.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-023 — `plan add` on a project that is not ready does not say so

- **Dimension:** correctness
- **Severity:** major
- **Area:** Projects and starting work
- **Screen and state:** `D082`
- **How to reach it:** plan add --project plan-marshall
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** ✗ This act is not possible now / The current state does not offer it. / → Reload the view and choose an act the state offers.
- **Why it is wrong:** 18-starting.adoc:50-52 decides "✗ plan-marshall is not ready: credential sonar" and "→ project setup plan-marshall". The scenario's project list carries this need, and another state of the mock shows that the client has the words for it (CR2-187). Here there is no view to reload; a person cannot tell what is missing or what to do.
- **Picture:** `D082__80x24__en__dark.png`
- **Proposed change:** Name the project, what is missing and the setup command.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-024 — Option values that do not exist are taken and most are reported as done

- **Dimension:** lack of bugs
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-language`, `V-config-models`, `V-config-roles`, `V-config-providers`, `V-config-plan-defaults`, `V-config-harnesses`, `V-config-credentials`, `V-config-documents`, `V-config-set`, `V-epic-auto`, `V-system`, `V-credentials-set`
- **How to reach it:** fully-onboarded: config language --interface xx; config plan-defaults --posture nope; config models --allow nope; config roles --set nope=1; config providers --use nope; config documents --mode nope; config set no.such.key 1
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `✓ plan_defaults.posture   nope   machine   (--posture nope)`, `✓ language.interface   English   machine   (--interface xx)`, `✓ models run again`, `✓ Config no.such.key set to 1`, `onboard.settings.documents.nope from now on? [Enter]`
- **Why it is wrong:** 01-commands.adoc:265 "An argument the state does not accept ... is not sent: the client shows the state with the refusal in place of the preselection and asks"; 01-commands.adoc:278-295 (exit 2 for an unknown option value). A person with a typing error reads a success line and leaves. The mock accepts every value, but the values of `--posture` and `--mode` are listed in the help of the command itself. Not every value is reported as done: `--store nope` is passed over, `documents --mode nope` asks with a raw key, and `cleanup --plans soon` is refused well ("At least 7 days, or never.").
- **Picture:** `V-config-plan-defaults__80x24__en__dark__wrong.png`
- **Proposed change:** Refuse a value outside the known set, name the option and the allowed values, and never print a check mark or a raw key for it.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-025 — A setup step shows a check mark and asks nothing

- **Dimension:** correctness
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `D144`, `U016`
- **How to reach it:** project setup pm-mcp-clients team; explorer, released project, n Enrol again
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "✓ The project's name (step team)", German "✓ Der Name des Projekts (Schritt team)", then the program ends; from the explorer the same line "✓ The project's name (step identity)" is printed and covered at once by the redrawn explorer, which still says "released"
- **Why it is wrong:** 17-projects.adoc:270 opens the step's dialogue and :80 runs the onboarding again from the identity. The person reads success with the wrong title, or sees that the key did nothing. The hidden line is in raw/pilot/U016~main~80-en.stdout.txt.
- **Picture:** `D144__80x24__en__dark.png`
- **Proposed change:** Open the step as a dialogue; print a check mark only for something that was done, with that step's title.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-026 — An act refused in the project list gives no visible answer

- **Dimension:** lack of bugs
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `N64`, `ks-explorer-e`, `s-refused-list`, `s-refused-list-enter`
- **How to reach it:** fully-onboarded: projects, Enter on plan-marshall, Enter on `e  Add an epic`
- **Size, language, mode:** 80, 120 and 200 columns, English read in the output
- **What a person sees:** The menu closes and the list stands as before. In the output, between leaving and drawing the view again: `✗ This act is not possible now / The current state does not offer it. / → Reload the view and choose an act the state offers.`
- **Why it is wrong:** 15-overview.adoc:58 "a refusal ... is drawn in the frame's status row"; 03-dialogues.adoc:296 prints a refused request with cause and fix. Here it goes to the screen behind the view, which is covered at once. The person sees no reason, and tries again or believes that the epic was added. The words of the refusal are written to the normal screen behind the full-screen view, where nobody sees them before leaving.
- **Picture:** `N64__80x24__en__dark.png`
- **Proposed change:** Draw the refusal of an act in the status row of the project list, or hold the printed text until a key is pressed.
- **Old id:** none
- **Evidence:** concluded, reproduced twice

### CR2-027 — A role without a model is offered for plain acceptance

- **Dimension:** ambiguity
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-roles.review`, `D045`
- **How to reach it:** console, h Enter; state roles.review
- **Size, language, mode:** all
- **What a person sees:** "- screener · class zero_tool ·  ·" with two empty fields, and below it "Accept these? [Enter]   s) Ask the steward to refine   v) Dictation".
- **Why it is wrong:** doc/design/terminal-client/07-transcripts-steps-4-7.adoc:30-36: such a role carries ⚠, Enter is not the primary link while one remains, and the prompt names what to do first. The person accepts an assignment in which one role cannot work and is not told. The mock serves the role without a model and still preselects accept, so the prompt is partly the mock.
- **Picture:** `M-onboarding-roles.review__80x24__en__dark.png`
- **Proposed change:** Mark a role without a model with ⚠ and its reason, and name the open roles in the prompt instead of accepting.
- **Old id:** TE-06
- **Evidence:** seen, reproduced twice

### CR2-028 — Steward's proposal ends in "Submitted?" with no reject

- **Dimension:** ambiguity
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-roles.propose`
- **How to reach it:** console, h Enter; state roles.propose
- **Size, language, mode:** all
- **What a person sees:** "Submitted? [Enter]   q) leave   ?" (German "Übermittelt? [Enter]") under two proposed departures.
- **Why it is wrong:** doc/design/terminal-client/07-transcripts-steps-4-7.adoc:95-104: "Accept both? [Enter]   toggle: 1-2 to reject   b) back". The question does not say that Enter takes both departures, and no key refuses one. That only one link is offered comes from the mock; the wording is the client's. Enter leads on to the list of the roles, which asks "Accept these?" and offers no reject either.
- **Picture:** `M-onboarding-roles.propose__80x24__en__dark.png`
- **Proposed change:** Ask "Accept both? [Enter]" and offer to reject each departure by its number.
- **Old id:** TE-06
- **Evidence:** seen, reproduced twice

### CR2-029 — No harness found: neither what was searched nor what to install

- **Dimension:** completeness
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-harness.none`
- **How to reach it:** console, h Enter; state harness.none
- **Size, language, mode:** all
- **What a person sees:** "[2/7] Harnesses · No harness found" and directly below "l) Check again   a) Add a harness that is not listed   q) leave   ?".
- **Why it is wrong:** doc/design/terminal-client/06-transcripts-steps-1-3.adoc:82-94 names the places searched and an install link for each harness. The mock serves both ("Looked for claude, opencode, codex, agy in your PATH. Nothing was found.", "docs.anthropic.com/en/docs/claude-code/setup") and the screen drops them. The person cannot go on: checking again finds nothing and nothing says what to install.
- **Picture:** `M-onboarding-harness.none__80x24__en__dark.png`
- **Proposed change:** Show the summary and the install hints the runtime sends.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-030 — A failed harness check looks as if it were still running

- **Dimension:** completeness
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-harness.verify-profile`
- **How to reach it:** console, h Enter; state harness.verify-profile
- **Size, language, mode:** all
- **What a person sees:** "[2/7] Harnesses · Verifying Aider" and "e) Edit these settings   q) leave   ?"; nothing in between.
- **Why it is wrong:** doc/design/terminal-client/06-transcripts-steps-1-3.adoc:259-270 lists every stage with ✓ or ✗, the cause and the fix. The mock serves nine stages with usage "failed". The person is asked to edit settings without learning that anything failed or which.
- **Picture:** `M-onboarding-harness.verify-profile__80x24__en__dark.png`
- **Proposed change:** Print the stages with ✓ and ✗ and the failed one's cause and fix.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-031 — The need to renew a credential leads to a help page

- **Dimension:** completeness
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `V-credentials`
- **How to reach it:** credentials, onboarding settings.choose
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Usage: pm-operator credentials [--help] [COMMAND]" and the list of verbs
- **Why it is wrong:** 04-console.adoc:107-109 sends the operator from "! Renew  sonar" to exactly this command. It names no credential, no state and no expiry, so the person cannot see what to renew or which key to type. The row of the need says only "Renew  machine … credentials", without the name of the credential.
- **Picture:** `V-credentials__80x24__en__dark__good.png`
- **Proposed change:** Let `credentials` without a verb list the entries with state, store and expiry and the command that renews each.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-032 — `credentials status` shows a name and no status

- **Dimension:** completeness
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `V-credentials-status`
- **How to reach it:** credentials status github, onboarding settings.choose
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "entry  GitHub"; German "Eintrag  GitHub"
- **Why it is wrong:** doc/specification/cli-and-security/02-operator-channel.adoc (Identity, Kind & Expiry): status reports present, verified, unverified or not_found, the serving store and an expiry that is near. `credentials rotate github` shows "fine-grained, expires in 9 days" in the same state, so the person learns of the expiry only by starting a replacement.
- **Picture:** `V-credentials-status__80x24__en__dark__good.png`
- **Proposed change:** Print state, kind, store and expiry of each entry, or say that the state is not known.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-033 — On TERM=dumb a typed token stands on the screen in clear

- **Dimension:** lack of bugs
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `D052`, `ks-token-dumb`, `ks-token-dumb-console`
- **How to reach it:** credentials rotate github, a token and Enter, with TERM=dumb (onboarding, settings.store-credential)
- **Size, language, mode:** 80x24, TERM=dumb, en
- **What a person sees:** "Token (not shown while you type): › s3cret"; with NO_COLOR, LANG=C and at 60x20 nothing stands after the ›
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:54: a secret "is read with the echo off, which is switched off before the prompt stands"; 04-console.adoc:330 says the same for `credentials set`. The person trusts the words of the prompt, and the token stays readable on the screen and in the scrollback. Seen for `credentials rotate github`, as a command and in the console, and at the new `main` too. That every secret prompt does it is concluded. Few people work with such a terminal; the shells inside some editors are one.
- **Picture:** `D052__80x24__en__dark__term-dumb.png`
- **Proposed change:** Switch the echo off on a dumb terminal too; where that is not possible, refuse to ask for the secret and say why.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-034 — The withdraw question comes before the list it asks about

- **Dimension:** lack of bugs
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-consents`, `D051`, `M-onboarding-settings.withdraw`
- **How to reach it:** config consents; then 1
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** First screen only `Withdraw: 1-2   q) leave   ?   ›`; the list `The consents you said not to ask again` appears after `1` was typed
- **Why it is wrong:** 08-transcripts-later.adoc:190-215 (list, then prompt); 03-dialogues.adoc:21-32 (step line, content, prompt). The person must choose 1 or 2 without seeing what they are; only the question that follows prevents a wrong withdrawal. After the number the list appears, and a second question names the consent. Only with `LANG=C` does the list stand first.
- **Picture:** `V-config-consents__80x24__en__dark__good.png`
- **Proposed change:** Print the list before the prompt.
- **Old id:** none
- **Evidence:** seen, reproduced twice. On `main` since: settled by #979: the list stands above the question

### CR2-035 — `config cleanup --plans 60` asks to keep durations it does not show

- **Dimension:** ambiguity
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-cleanup`
- **How to reach it:** config cleanup --plans 60
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Keep these durations? [Enter]  ›` / `Diese Fristen behalten? [Enter]`, nothing else on the screen
- **Why it is wrong:** 26-cleanup.adoc:188-194 (the list with the changed line `✎`, then `Keep these durations? [Enter]   change: 1-6`). Without the list the question reads as "keep the old ones"; the person who wants 60 days leaves and changes nothing.
- **Picture:** `V-config-cleanup__80x24__en__dark__set.png`
- **Proposed change:** Print the durations with the changed line marked before the question, and name a way out.
- **Old id:** none
- **Evidence:** seen, reproduced twice

### CR2-036 — The setting just changed is shown twice, with two different values

- **Dimension:** ambiguity
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-language`, `V-config-plan-defaults`, `S57`
- **How to reach it:** config language --interface de; config plan-defaults --landing main --yes; --posture full
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `✓ Landing   landing.pull-request` and below `✓ plan_defaults.landing   main   machine   (--landing main)`; `✓ Interface   en` and `✓ language.interface   Deutsch   machine   (--interface de)`; end `✓ plan-defaults run again`
- **Why it is wrong:** 08-transcripts-later.adoc:27-33 shows one line for each setting, `✓ Landing   Branch and Pull Request   (--landing pull-request)`, and `✓ Plan defaults recorded`. For the setting just changed both lines carry a check mark, so the person cannot tell whether the old or the new value holds; the others repeat their value once as a technical key. `run again` does not say that something was saved.
- **Picture:** `S57__80x24__en__dark.png`
- **Proposed change:** Print one line per setting with its label, the new value and the option, then "Plan defaults recorded".
- **Old id:** TE-14
- **Evidence:** seen, reproduced twice

### CR2-037 — Settings of one project look exactly like those of the machine

- **Dimension:** ambiguity
- **Severity:** major
- **Area:** Machine setup and settings
- **Screen and state:** `D049`, `D050`, `D008`, `D009`, `V-config-set`
- **How to reach it:** config language --project pm-mcp-clients; config roles --project pm-mcp-clients; config show plan-defaults --project/--plan; config set console.notify false --project pm-mcp-clients
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Language · Change the languages again` / `Record this choice? [Enter]`; `Configuration`; `✓ Config console.notify set to false` with and without --project; after `config language --project pm-mcp-clients` the result line says "✓ language.interface   English   machine"
- **Why it is wrong:** 02-levels.adoc:71 (every dialogue on a project or plan names it in the step line), 02-levels.adoc:90-98 (`Plan defaults · project pm-mcp-clients`), 08-transcripts-later.adoc:112-118 (`Language · project pm-mcp-clients`, `from machine`). The person cannot tell whether Enter changes this project or the whole machine. `config roles --plan fix-relay` does it right: `Roles · plan fix-relay`.
- **Picture:** `D049__80x24__en__dark.png`
- **Proposed change:** Name the project or the plan in the title and in the result line, and show where each value comes from.
- **Old id:** TE-09 (fixed; named because it is the same place)
- **Evidence:** seen, reproduced twice

### CR2-038 — The cleanup job lists only the plans of all it will delete

- **Dimension:** completeness
- **Severity:** major
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-cleanup`, `S44`, `D124`, `M-reports-and-system-cleanup.preview`, `M-reports-and-system-cleanup.items-25`
- **How to reach it:** cleanup, then d) or cleanup --delete
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Summary "12 plans · 2 epics · 40 logs · 5 read reports · 1 unenrolled project"; the list shows plans only, pm-mcp-clients ends after 2 plans with no "more" line, "… 9 more" counts plans only, the unenrolled project is never named
- **Why it is wrong:** 26-cleanup.adoc:52-62 lists the epics, the read reports and "Unenrolled projects" with their name. The delete "cannot be undone", so the person agrees to delete two epics and one project without a way to learn which, or to leave one out. The mock serves the counts for each project, but no items for these kinds; the question before the delete repeats the counts.
- **Picture:** `V-cleanup__80x24__en__dark__good.png`
- **Proposed change:** List epics, read reports and unenrolled projects as numbered items, or count them in the "more" line of the project.
- **Old id:** TE-220
- **Evidence:** seen, reproduced twice

### CR2-039 — QR code is torn apart at 80 columns by its own URL

- **Dimension:** lack of bugs
- **Severity:** major
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-web-pair`, `N45`, `U003`, `D034`, `D036`, `M-onboarding-entry.fresh-code`, `M-onboarding-web.pair`, `M-onboarding-entry.lan-credentials`
- **How to reach it:** web pair, web qr, web enable --lan (y); fully-onboarded
- **Size, language, mode:** 80x24, en and de (D036: en); 120 columns is whole
- **What a person sees:** The URL right of the code wraps: "http://127.0.0.1:52552/pair#code=KXQB-M" / "RTN" (D036: "https://mbp-oliver.local:7421/pair#" / "code=KXQB-MRTN") and pushes an extra line through the middle of the QR code.
- **Why it is wrong:** terminal-client/05-transcripts-entry.adoc:102 "prints the QR code of the open code with its URL again, for a phone at hand"; with a foreign line in it the code cannot be scanned (that it fails to scan is concluded, the torn picture is seen).
- **Picture:** `D036__80x24__en__dark.png`
- **Proposed change:** Print URL and code below the QR code where they do not fit beside it.
- **Old id:** TE-141 (fixed; named because it is the same place)
- **Evidence:** seen, reproduced twice

### CR2-040 — Notice of a held plan or failed landing names an epic command

- **Dimension:** correctness
- **Severity:** major
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D019`, `D021`
- **How to reach it:** hold.opened kind held or landing_failed with subject_kind plan, fix-relay; fully-onboarded
- **Size, language, mode:** all three
- **What a person sees:** "! Release  fix-relay · 1 held  →  epic fix-relay"; "! Retry  fix-relay · the merge queue refused #214  →  epic fix-relay"; fix-relay is a plan.
- **Why it is wrong:** terminal-client/04-console.adoc:94, table of the notices, rows held and landing_failed: "plan <id> for an item that names a plan and no epic — a plan's id names no epic, so epic <planId> would open nothing". That the command fails is concluded; the wrong command is seen.
- **Picture:** `D019__80x24__en__dark.png`
- **Proposed change:** Name plan <id> when the item's subject is a plan.
- **Old id:** none
- **Evidence:** seen, reproduced twice. On `main` since: settled by #980: the notices of a held plan and of a refused merge name `plan fix-relay`

### CR2-041 — History search never shows the command it found

- **Dimension:** lack of bugs
- **Severity:** major
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S11`
- **How to reach it:** status, Ctrl+R, sta; console, running-work
- **Size, language, mode:** all three
- **What a person sees:** The prompt line is replaced by "reverse search: sta" / "Rückwärtssuche: sta"; the match "status" never appears. When nothing matches, the line looks the same ("reverse search: zzz").
- **Why it is wrong:** Plain reading; terminal-client/04-console.adoc:268 (history of the prompt). The person searches blind: only after Enter, which puts the found command on the prompt, do they see what was found.
- **Picture:** `S11__80x24__en__dark.png`
- **Proposed change:** Show the found command after the search text.
- **Old id:** TE-128 (fixed; named because it is the same place)
- **Evidence:** seen, reproduced twice

### CR2-042 — With the runtime gone, views say it refused and advise an update

- **Dimension:** correctness
- **Severity:** major
- **Area:** Console, help, web access, refusals
- **Screen and state:** `u-lose-prompt`, `u-lose-view`, `s-lost-plans`
- **How to reach it:** lose the runtime, then plans at the prompt, or r in the open overview; running-work
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "The runtime refused the request / The refusal carries a code this client does not know. / Update the client and try again; if the refusal stays, look at the details.", twice, as rows one can select, under "✗ reconnecting". r in the plan view does nothing and says nothing.
- **Why it is wrong:** Nothing refused anything: the runtime is not there. The person updates the client instead of starting the runtime. In the open overview r also throws the last picture away, against doc/design/terminal-client/15-overview.adoc:625-626 "the last snapshot stays on screen and no row is removed for being unreachable". (CR2-272 is the same text for a real refusal.)
- **Picture:** `u-lose-prompt__80x24__en__dark__step-05.png`
- **Proposed change:** Say that the runtime is not reachable and how to start it, once; keep the last snapshot when r cannot read.
- **Old id:** none
- **Evidence:** seen, reproduced twice. On `main` since: partly settled by #979: an open overview keeps its last picture, also after `r`; one that is opened without a runtime still says that the runtime refused, and advises an update

## Minor (290)

### CR2-043 — Pull request numbers cannot be clicked

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S20`, `S16`, `S24`, `S49`, `S51`
- **How to reach it:** plan view, ended work, epic, status
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** Fix Relay Transport · execute · running · 2 h 10 min · #214
- **Why it is wrong:** 19-actions.adoc:79: a plan's own pull request is shown by its number, `a terminal hyperlink (OSC 8) where the terminal shows one`. The output has no such sequence, and the full-screen views show the URL nowhere.
- **Picture:** `S20__80x24__en__dark.png`
- **Proposed change:** Print the number as a terminal hyperlink where the terminal supports it, and plain elsewhere.
- **Old id:** TE-82
- **Evidence:** seen

### CR2-044 — Columns are ragged where the design aligns them

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-config-documents`, `V-config-cleanup`, `V-config-plan-defaults`, `V-config-language`, `V-config-check`, `S57`, `U042`, `S13`, `S15`, `S59`, `N01`, `N02` and 64 more (named in coverage.md)
- **How to reach it:** config documents; config cleanup; config plan-defaults --landing main --yes; config roles --plan fix-relay
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `1) Copy            they stay ...` / `3) Ask each time            the default; ...`; `✓ plan_defaults.asking   Ask at key points   machine` / `✓ plan_defaults.method   Test first   machine`
- **Why it is wrong:** 08-transcripts-later.adoc:228-231 and 26-cleanup.adoc:180-186 show the second column at one position.
- **Picture:** `V-config-documents__80x24__en__dark__good.png`
- **Proposed change:** Set each column to the width of its longest cell.
- **Old id:** TE-49 (fixed; named because it is the same place), TE-69, TE-75, TE-89, TE-98, AD-38
- **Evidence:** seen

### CR2-045 — With LANG=C quotation marks and the retry sign become a question mark

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-find`, `M-running-work-process.loopback`
- **How to reach it:** LANG=C pm-operator find nothing-here; the plan view of a plan whose phase ran twice
- **Size, language, mode:** 80x24 en, LANG=C
- **What a person sees:** "Nothing matches ?nothing-here?." and "+ done   phase refine ?2 - 25 min"
- **Why it is wrong:** terminal-assessment-2026-12.adoc:1647 (agreed): every glyph has a fallback. All other signs have one. "?2" reads as doubt about a figure; it says that the phase ran twice.
- **Picture:** `V-find__80x24__en__dark__lang-c__none.png`
- **Proposed change:** Give the quotation marks and the retry sign an ASCII form.
- **Old id:** AD-156, AD-161, OD-21
- **Evidence:** seen

### CR2-046 — The status tree leaves out times and cuts the warning

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S49`, `V-status`
- **How to reach it:** status
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** in epic Relay Hardening · 2 of 3 tasks · off track:…
- **Why it is wrong:** The tree in 15-overview.adoc:692-725 says since when a plan runs or waits; here no plan carries a time. The one warning loses its reason, also at 120 columns with 40 columns free.
- **Picture:** `V-status__120x40__en__dark__good.png`
- **Proposed change:** Add the time to the state and use the real width before cutting.
- **Old id:** TE-63
- **Evidence:** seen

### CR2-047 — The printed system view ends with a bare list of commands

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S54`
- **How to reach it:** system, reports-and-system system.running
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** plans · cleanup · system --window today · system --by role
- **Why it is wrong:** Plain reading: No word says what these are, and figures above them stand in ragged columns (`42 Aufrufe   Tokens`, `118 Aufrufe   Tokens`), so models cannot be compared downwards.
- **Picture:** `S54__80x24__en__dark.png`
- **Proposed change:** Introduce the line with `→ more:` and right-align the figures.
- **Old id:** TE-216 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-048 — Printed reports need three lines each and print the plan twice

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S55`
- **How to reach it:** reports
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** rep-0143   relay-token-store   relay-token-store started by relay-hardening…
- **Why it is wrong:** Plain reading: The name is repeated at the cost of the subject, which is cut at both widths; age and command stand on lines of their own at the right edge, so 7 reports fill the screen and are not read as rows.
- **Picture:** `S55__80x24__en__dark.png`
- **Proposed change:** Print the subject once and in full, then age and command on one indented line.
- **Old id:** TE-205
- **Evidence:** seen

### CR2-049 — plans --by epic shows the same screen as plans

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-plans`, `N09`
- **How to reach it:** plans --by epic without a project
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** plan-marshall  What needs you · what runs
- **Why it is wrong:** The option is listed in `plans --help` and is taken without a word, yet no epic appears; with a project the grouping works (D062). Plain reading.
- **Picture:** `V-plans__80x24__en__dark__by-epic.png`
- **Proposed change:** Group the running and waiting bands by epic, or say that --by needs --project.
- **Old id:** none
- **Evidence:** seen

### CR2-050 — The printed plan stops above the running step without saying so

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-process.nested-3-deep`
- **How to reach it:** plan fix-relay on TERM=dumb
- **Size, language, mode:** 80x24 en TERM=dumb
- **What a person sees:** "▶ running   sub-workflow remediation       15 min" and then "○ planned   phase finalize"
- **Why it is wrong:** doc/design/terminal-client/16-plan-view.adoc:190-226 has --all for every level, but the print does not say that levels are left out; the view of the same plan leads to remediation.fix.apply.
- **Picture:** `M-running-work-process.nested-3-deep__80x24__en__dark__term-dumb.png`
- **Proposed change:** Print the path to the running step always, or say "more below: plan fix-relay --all".
- **Old id:** none
- **Evidence:** seen

### CR2-051 — plans --ended without a project shows the running overview

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `D064`
- **How to reach it:** plans --ended, running-work overview.empty
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** What needs you · what runs / Nothing needs you and nothing runs.
- **Why it is wrong:** The person asked for ended work and gets an answer about running work, so `is there ended work` stays open. Plain reading.
- **Picture:** `D064__80x24__en__dark.png`
- **Proposed change:** Keep the place `Ended work` and say `Nothing has ended yet.`
- **Old id:** none
- **Evidence:** seen

### CR2-052 — Ended work does not say that older entries exist

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S16`, `V-plans`, `N32`
- **How to reach it:** plans, E; plans --ended
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** 5 rows, the last one `abandoned ▸ plan  docs-cleanup`, then empty screen
- **Why it is wrong:** Two more entries come only after G (D063), and no count or `older` row announces them (plan-overview.adoc:147-152). The person believes the list is complete.
- **Picture:** `S16__80x24__en__dark.png`
- **Proposed change:** Close the list with a row `older entries`, or load them when the screen has room.
- **Old id:** TE-87
- **Evidence:** seen

### CR2-053 — Aborted and cancelled are both `abgebrochen` in German

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S16`, `N32`, `D063`, `V-plans`, `D140`, `V-status`
- **How to reach it:** plans --ended in German
- **Size, language, mode:** 80 de
- **What a person sees:** abgebrochen ▸ Plan  relay-cursor-order-v1 / abgebrochen ▸ Plan  codeberg-issues
- **Why it is wrong:** Plain reading: English tells the safety stop (`aborted`) from the person's own cancel (`cancelled`). `status --ended` keeps the difference with `wegen einer Integritätssperre abgebrochen`, and names the completed epic `abgeschlossen`, not `fertig`.
- **Picture:** `S16__80x24__de__light.png`
- **Proposed change:** Use one German word per outcome in both views.
- **Old id:** TE-252 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-054 — Ended work at 80 hides why a plan was stopped

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S16`, `D063`, `N32`, `V-plans`
- **How to reach it:** plans --ended
- **Size, language, mode:** 80x24 en and de
- **What a person sees:** aborted ▸ plan  relay-cursor-order-v1 15 Oct, 16:00
- **Why it is wrong:** At 120 the reason stands below the row (`the edit was not ours`); at 80 it is dropped without a sign while 14 rows are empty. plan-overview.adoc:151 makes the reason part of the row.
- **Picture:** `S16__80x24__en__dark.png`
- **Proposed change:** Keep the reason line at 80 columns.
- **Old id:** TE-86
- **Evidence:** seen

### CR2-055 — Plan and epic heads repeat or replace the title

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N63`, `S51`
- **How to reach it:** plans, 1, j, o; plan fix-relay --print
- **Size, language, mode:** 120 en (plan), 80 (epic), all (print)
- **What a person sees:** Drop the legacy endpoints · finalize · waiting for you · waits for landing failed · Drop the legacy endpoints
- **Why it is wrong:** Plain reading: The title stands at both ends of one line; the epic view and the printed plan show only `relay-hardening` and `fix-relay`, while the overview from which the person comes says `Relay Hardening` and `Fix Relay Transport`.
- **Picture:** `N63__120x40__en__dark.png`
- **Proposed change:** Head every view with the title once, the id behind it where a command needs it.
- **Old id:** none
- **Evidence:** seen

### CR2-056 — The head of an epic leaves out what the design puts there

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-control.epic`, `M-running-work-control.tokens`
- **How to reach it:** epic relay-hardening
- **Size, language, mode:** 80 (head scrolled away) and 120
- **What a person sees:** "relay-hardening · epic · running · automatic · 1 of 3 at once"
- **Why it is wrong:** doc/design/terminal-client/19-actions.adoc:237 adds "needs you: N" and how long it runs, :248-252 since when a plan waits. At 24 lines the head and the first needs are gone.
- **Picture:** `M-running-work-control.epic__120x40__en__dark.png`
- **Proposed change:** Add need count and since; keep the head last or offer the full screen.
- **Old id:** TE-92
- **Evidence:** seen

### CR2-057 — A token floor does not say what is not measured

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-plan`, `S20`, `N14`, `N15`, `N16`, `U029`, `U040`, `U041`, `D143`, `U006`, `D114`, `D117` and 19 more (named in coverage.md)
- **How to reach it:** plan fix-relay
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "tokens so far   ≥ 412 k (≥ 380 k in · ≥ 32 k out)"; printed "≥ 412 k (380 k in · 32 k out) plan fix-relay --tokens"
- **Why it is wrong:** 16-plan-view.adoc:54 and shared/plan-view.adoc:250 add `2 of 17 tasks not measured` (the mock serves 15 of 17). The printed split drops the ≥ the screen shows, so an incomplete figure reads as exact.
- **Picture:** `V-plan__80x24__en__dark__print.png`
- **Proposed change:** Append the count of tasks not measured and keep ≥ on the split in both forms.
- **Old id:** none
- **Evidence:** seen

### CR2-058 — "Tokens" is heading, line and sum at once

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-control.tokens`
- **How to reach it:** epic relay-hardening --tokens
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Tokens ≥ 3.86 M …", "Tokens" as heading, "Tokens   ≥ 3.86 M" as last row
- **Why it is wrong:** Plain reading: The breakdown lists one plan of seven, its rows do not add up to the sum, and nothing says that the other plans are missing (the mock serves only that one).
- **Picture:** `M-running-work-control.tokens__120x40__en__dark.png`
- **Proposed change:** Call the last row the sum and say which plans have no figure.
- **Old id:** none
- **Evidence:** seen

### CR2-059 — Typing a filter and an applied filter look the same

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N03`, `N04`, `N05`
- **How to reach it:** plans, /fix without and with Enter
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** / fix above ↑↓ move   Enter open   ? help   q leave … / filter
- **Why it is wrong:** Plain reading: No cursor and no changed footer say that keys go into the field, and neither state names Esc; a person who types q to leave writes a q into the filter. The band headings also vanish, so the last row `Fix Relay Transport execute 2/3` no longer says that it runs.
- **Picture:** `N03__80x24__en__dark.png`
- **Proposed change:** Show a cursor and `Enter apply   Esc clear` while typing, and keep the band headings of matching rows.
- **Old id:** none
- **Evidence:** seen

### CR2-060 — A filter without a match leaves an empty screen without a word

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N05`
- **How to reach it:** plans, /zzz, Enter
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** / zzz (nothing below it)
- **Why it is wrong:** Nothing says that nothing matched or how to get back; needs-and-find.adoc:49 asks for `never an empty screen` in the lists beside it.
- **Picture:** `N05__80x24__en__dark.png`
- **Proposed change:** Write `Nothing matches zzz.` with `Esc clears the filter` below the field.
- **Old id:** TE-80
- **Evidence:** seen

### CR2-061 — Half the needs are hidden while half the screen is empty

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S13`, `S59`, `N01`, `N02`, `N06`, `N07`, `N08`, `N09`, `N11`, `N12`, `D060`, `V-ROOT` and 7 more (named in coverage.md)
- **How to reach it:** plans
- **Size, language, mode:** 120x40 en
- **What a person sees:** 9 more above some 17 empty rows
- **Why it is wrong:** `From 120 columns every need is a row under a plain sub-heading per group` (15-overview.adoc:52). The groups Unblock and This machine do not appear at all, not even by name. The band's share (:53) is taken although the other bands do not use theirs. N12 shows the same with `10 more` running plans, and at 80 `16 more` above six empty rows.
- **Picture:** `S13__120x40__en__dark.png`
- **Proposed change:** Give the rows that the other bands leave empty to the bands that are cut, and name the hidden groups in the `N more` row.
- **Old id:** none
- **Evidence:** seen

### CR2-062 — The selection starts on a heading instead of the first need

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S13`, `S14`, `S59`, `N08`, `N09`, `N12`, `V-ROOT`, `V-plans`, `M-running-work-running_work.active`, `M-running-work-overview.running`, `M-running-work-overview.needs-changed`, `M-running-work-overview.needs-resolved` and 3 more (named in coverage.md)
- **How to reach it:** plans
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** › ! Needs you 18
- **Why it is wrong:** The selection starts on the first row of the band (15-overview.adoc:33-34 draws `›` on `1 Decide`). Enter on the heading opens another list, so the first Enter of every visit does not run an act, and ? describes only `! Needs you 18`.
- **Picture:** `S13__80x24__en__dark.png`
- **Proposed change:** Start the selection on the first need row and skip the headings when moving.
- **Old id:** TE-95, AD-49
- **Evidence:** seen

### CR2-063 — Subjects in needs are cut to 15 cells at every width

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S50`, `S49`, `V-needs`, `V-status`, `M-running-work-control.epic`, `M-running-work-control.tokens`
- **How to reach it:** needs
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** Drop the legac… / Session log an…
- **Why it is wrong:** Plain reading: Three rows each begin `Drop the legac…` and `Session log an…`; at 120 columns half the line is free and they are cut all the same, so the rows differ only by act and id.
- **Picture:** `V-needs__120x40__en__dark__good.png`
- **Proposed change:** Give the subject the free width of the line.
- **Old id:** TE-62, AD-105
- **Evidence:** seen

### CR2-064 — The same number names different needs in two lists

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S50`, `V-needs`, `S13`
- **How to reach it:** needs; plans at 120
- **Size, language, mode:** 120x40 en
- **What a person sees:** overview: 1 Waive  Fix Relay Transport; needs: 1 Review  Relay Hardening, 8 Waive
- **Why it is wrong:** The list ends with `answer <n> acts on line n`. A person who has the overview's numbers in mind acts on another need; and typed in a shell the sentence is wrong, because the numbers count in the console only (01-commands.adoc:146).
- **Picture:** `S50__120x40__en__dark.png`
- **Proposed change:** Number both lists in the same order, and print the sentence in the console only.
- **Old id:** none
- **Evidence:** concluded

### CR2-065 — "7 more" stands for 14 hidden needs when a group is unfolded

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N01`
- **How to reach it:** overview at 80, 1, Enter
- **Size, language, mode:** 80, en and de
- **What a person sees:** ! Needs you 18 / 1 Decide 8 Waive Fix Relay Transport / four need rows / 7 more
- **Why it is wrong:** Plain reading: Four of 18 needs are listed, so 14 are hidden. The 7 adds four needs of this group and the three other groups, which disappear from the screen although rows below stay empty. At 120 the same words count needs (`9 more` of 18).
- **Picture:** `N01__80x24__en__dark.png`
- **Proposed change:** Keep the other group rows visible and let the row count needs only.
- **Old id:** none
- **Evidence:** seen

### CR2-066 — An unfolded group shows the numbers 1 to 4 twice

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N01`
- **How to reach it:** overview at 80, 1, Enter
- **Size, language, mode:** 80, en and de
- **What a person sees:** 1 Decide  8 Waive Fix Relay Transport / 1 Waive  Fix Relay Transport / 2 Decide  Drop the legacy endpoints / 3 Decide  Q-009
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:54: below 120 columns 1 to 4 select a group. Who reads `3 Decide Q-009` and presses 3 does not reach that need; that the key goes to a group is concluded from the design, not tried.
- **Picture:** `N01__80x24__en__dark.png`
- **Proposed change:** Leave the numbers off the need rows below 120 columns, or let them act on the need while a group is open.
- **Old id:** none
- **Evidence:** concluded

### CR2-067 — Clean up and Renew carry their command in the id column

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `k-overview120-enter`, `T4-from-overview`
- **How to reach it:** plans at 120 columns, Enter on "9 more"
- **Size, language, mode:** 120, en
- **What a person sees:** "Clean up     cleanup", "Renew        credentials", no scope and no age; "Set up" below them has all
- **Why it is wrong:** The same rows show "71 d …" at 80; doc/design/terminal-client/15-overview.adoc:52 gives every need subject, scope, age and command.
- **Picture:** `k-overview120-enter__120x40__en__dark__step-01.png`
- **Proposed change:** Fill subject, scope, age and command for machine needs too.
- **Old id:** none
- **Evidence:** seen

### CR2-068 — Key ! only selects a row instead of opening what waits

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `k-overview80-bang`, `k-overview120-bang`, `m-overview80-waits`, `k-epic-bang`, `k-plan-bang`
- **How to reach it:** plans, !, Down, !; plan fix-relay, e, !; plan fix-relay, !
- **Size, language, mode:** 80x24 and 120x40 en
- **What a person sees:** Overview: ! moves the selection to group 1, and from group 2 to "3 Unblock". Epic: ! moves it from the head to "▸ Findings   3 new · 4 open · 2 kept". Plan: ! leaves the view. The help box says "! what waits" in all three.
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:182 and :224: "! leaves the view and opens what waits for the operator" in the selected row. One word stands for three results; on a selected group ! even moves away from it. The person expects the question and gets another row.
- **Picture:** `m-overview80-waits__80x24__en__dark__step-03.png`
- **Proposed change:** Open what waits in the selected row everywhere, or call the key "next need" where it only selects.
- **Old id:** none
- **Evidence:** seen

### CR2-069 — One decision row has no id and leads to the whole question list

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S13`, `S15`, `S49`, `S50`, `V-epic`
- **How to reach it:** plans, status, needs
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** 2 Decide    Drop the legacy endpoints … questions / 3 Decide  Q-009  Drop the legacy endpoints … answer Q-009
- **Why it is wrong:** Two rows of one plan look like the same need twice, and the first cannot be answered from its own line. Every other decision shows its id and `answer <id>`. Plain reading. Check first whether the runtime sends an id for this kind.
- **Picture:** `S13__120x40__en__dark.png`
- **Proposed change:** Show the id and `answer <id>` in every decision and waiver row, or say how many questions the row stands for.
- **Old id:** TE-71
- **Evidence:** seen

### CR2-070 — The age of every need is cut with an ellipsis

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S13`, `S59`, `N01`, `N02`, `N06`, `N07`, `N08`, `N09`, `N11`, `N12`, `D060`, `V-ROOT` and 16 more (named in coverage.md)
- **How to reach it:** plans, needs, status
- **Size, language, mode:** all sizes and languages
- **What a person sees:** 70 d … / 70 T …
- **Why it is wrong:** The cut keeps a blank and an ellipsis in place of the hours, so the column always looks broken once something waits more than nine days. The drawing shows `53 d` (15-overview.adoc:35).
- **Picture:** `S13__80x24__en__dark.png`
- **Proposed change:** Print one unit from ten days on: `70 d`.
- **Old id:** TE-62, AD-25, AD-38
- **Evidence:** seen

### CR2-071 — Waiting time is a bare clock time for questions weeks old

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-questions`, `M-running-work-decisions.open`, `M-running-work-decisions.answered-elsewhere`, `M-running-work-decisions.withdrawn`
- **How to reach it:** questions, running-work decisions.open
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** recommended: Rebase onto main   waiting since 16:02
- **Why it is wrong:** The questions are ten weeks old; `16:02` reads as today. `needs` shows the right age (70 d). The design shows a bare clock too, but for a question of the same day (05-transcripts-entry.adoc:271).
- **Picture:** `V-questions__80x24__en__dark__good.png`
- **Proposed change:** Print the age as `needs` does, or the date with the time once the day differs.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person takes an old question for one of today, but it has to be answered either way, and needs shows the right age (70 d).

### CR2-072 — The off-track plan is not marked at 80 columns

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-running_work.active`, `M-running-work-overview.running`, `M-running-work-overview.needs-changed`, `M-running-work-overview.needs-resolved`, `M-running-work-overview.plan-started`, `M-running-work-work.twenty-running`, `M-fully-onboarded-showroom.active`
- **How to reach it:** plans at 80 columns
- **Size, language, mode:** 80, en and de
- **What a person sees:** "Fix Relay Transport execute 2/3 · 70 d 12 h"; at 120 of showroom.active "· off track: repeating"
- **Why it is wrong:** Plain reading: The fact that asks for attention is the one left out, although the row has free cells.
- **Picture:** `M-fully-onboarded-showroom.active__80x24__en__dark.png`
- **Proposed change:** Keep "off track" in the row at 80.
- **Old id:** none
- **Evidence:** seen

### CR2-073 — Plans that run inside an epic are missing from Runs now

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N11`, `x-long-list-80`, `x-long-list-120`
- **How to reach it:** plans, running-work/work.long-list
- **Size, language, mode:** 80 and 120
- **What a person sees:** "▶ Runs now 1" with "Session log and generations" alone, and "!18 ▶1 ‖1" in the head
- **Why it is wrong:** Plain reading: The mock serves the epic Relay Hardening with 30 plans, 25 of them running, and "running_plans_count": 25; the project list "plans" is empty, so the mock is thin here, yet the band counts one plan only.
- **Picture:** `N11__80x24__en__dark.png`
- **Proposed change:** Count and list the plans of epics as well, or show the epic with its count.
- **Old id:** none
- **Evidence:** concluded

### CR2-074 — The off-track signal is the first thing cut from a task

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-process.running`, `M-running-work-process.loopback`, `M-running-work-process.new-version`, `M-running-work-intent.ready`, `M-running-work-control.pause`, `M-running-work-control.pause-withdrawn`
- **How to reach it:** plan fix-relay at 80 columns
- **Size, language, mode:** 80, en and de
- **What a person sees:** "TASK-003 · implement · claude sonnet · attempt 1 6 min · off t…", "vom Weg…"
- **Why it is wrong:** Plain reading: Role and model stay, the reason to look is lost.
- **Picture:** `M-running-work-process.running__80x24__en__dark.png`
- **Proposed change:** Put the signal before role and model.
- **Old id:** none
- **Evidence:** seen

### CR2-075 — Without any project the overview proposes a plan that cannot start

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-overview.empty`
- **How to reach it:** plans, running-work/overview.empty
- **Size, language, mode:** all sizes; the hint on the empty projects from 120 columns
- **What a person sees:** "Nothing needs you and nothing runs. plan add --project <name> starts a plan; projects lists the 0 enrolled projects."; at 80 cut after "starts a plan;…"
- **Why it is wrong:** Plain reading: the state serves no project, so there is no name to put in and the listed command "projects" is empty; only the explorer says that a project must be added first. At 80 the count that would explain it is cut off.
- **Picture:** `M-running-work-overview.empty__120x40__en__dark.png`
- **Proposed change:** With no project say so and name `project add <path>`.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person tries a command that cannot work yet, but its refusal says "Enrol the project first" (raw/pilot/V-plan-add~wrong~80-en), and the explorer says how.

### CR2-076 — A landing row names its kind twice at 80 columns

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N10`, `D062`, `V-plans`
- **How to reach it:** plans --project pm-mcp-clients
- **Size, language, mode:** 80 en and de
- **What a person sees:** ! landing landing CI failure · failed / ! Abschluss Abschluss CI-Fehler · fehlgeschlagen
- **Why it is wrong:** The kind and the title begin with the same word; at 120 the columns separate them, at 80 it reads as a stutter. `! decision ! waiting` marks the same state twice in one row. Plain reading.
- **Picture:** `N10__80x24__de__light.png`
- **Proposed change:** Drop the kind where the title begins with it.
- **Old id:** TE-250 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-077 — German outcome merged is cut on wide screens with room

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S16`, `N32`, `D063`, `V-plans`
- **How to reach it:** plans --project pm-mcp-clients --ended
- **Size, language, mode:** 120 and 200, de
- **What a person sees:** zusammengef… ▸ Plan  fix-relay-v1
- **Why it is wrong:** Plain reading: more than half of the row is empty, and at 80 columns the same word stands in full (`zusammengeführt ▸ Plan  fix-relay-v1`). The outcome is what this list is for.
- **Picture:** `D063__120x40__de__light.png`
- **Proposed change:** Make the outcome cell as wide as the longest outcome word of the language.
- **Old id:** none
- **Evidence:** seen

### CR2-078 — At 80 columns names and facts run into each other

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-projects`, `S25`, `N24`, `N25`, `N26`, `U014`, `D074`, `D075`, `S13`, `N01`, `N02`, `N06` and 44 more (named in coverage.md)
- **How to reach it:** projects at 80 columns
- **Size, language, mode:** 80, en and de
- **What a person sees:** "pm-mcp-core ready · 2 plans · 0 epics"; "… 3 plans · 1 epic · 2…"
- **Why it is wrong:** Plain reading: one blank separates the name from its state while 120 columns has a column, so states cannot be scanned; the age is cut to "2…".
- **Picture:** `U014__80x24__en__dark.png`
- **Proposed change:** Align the facts in one column at 80 as well and shorten the longest facts first.
- **Old id:** TE-236, AD-41, AD-42, AD-44
- **Evidence:** seen

### CR2-079 — At 80 columns the depth of the plan tree cannot be read

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-process.running`, `M-running-work-process.phase.init`, `M-running-work-process.phase.refine`, `M-running-work-process.phase.outline`, `M-running-work-process.phase.plan`, `M-running-work-process.phase.execute`, `M-running-work-process.phase.sanity-check`, `M-running-work-process.phase.finalize`, `M-running-work-process.loopback`, `M-running-work-process.nested-3-deep`, `M-running-work-process.new-version`, `M-running-work-intent.ready` and 3 more (named in coverage.md)
- **How to reach it:** plan fix-relay at 80 columns
- **Size, language, mode:** 80, en and de
- **What a person sees:** "✓ done   phase plan" / "○ planned   phase finalize"; TASK-003 stands right of TASK-001
- **Why it is wrong:** doc/design/terminal-client/16-plan-view.adoc:32-40 draws a fixed column for the state at 77 columns. Here siblings are indented by the length of their state word and "sub-workflow Verify the change" stands in the column of the phases.
- **Picture:** `M-running-work-process.phase.execute__80x24__en__dark.png`
- **Proposed change:** Pad the state word to its column at 80 as well.
- **Old id:** none
- **Evidence:** seen

### CR2-080 — A reversed cell stays at the right edge after moving

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N02`, `N07`, `N11`, `D060`
- **How to reach it:** plans, then Tab, 1 or G
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** a reversed block at the end of `! Needs you 18`; the new selected row ends one cell earlier
- **Why it is wrong:** The old row is redrawn one cell too short, in the bytes sent as well as in the picture, so a stray block marks a row that is not selected. Plain reading.
- **Picture:** `N02__80x24__en__dark.png`
- **Proposed change:** Redraw the full width of a row that loses or gains the selection.
- **Old id:** TE-119 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-081 — Key a does nothing on a running plan of the overview

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N07`, `N06`, `k-overview80-a`, `k-overview120-a`
- **How to reach it:** plans, Tab, a; plans, a
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** with the bar on the running plan `Fix Relay Transport` (N07) the overview stays unchanged; the same with the bar on a heading or on a group of needs
- **Why it is wrong:** `a` is `the actions of the selected plan or epic` (15-overview.adoc:221, :378). On `Fix Relay Transport` no menu opens and no line says why, while the project's own level offers `a actions` for the same plan.
- **Picture:** `N07__80x24__en__dark.png`
- **Proposed change:** Open the actions menu on plan rows of the overview, or answer with a line in the status row.
- **Old id:** AD-74
- **Evidence:** seen

### CR2-082 — The empty overview is one cut line drawn as a selected row

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S19`, `D064`, `M-running-work-overview.empty`, `M-projects-and-start-running_work.active`
- **How to reach it:** plans, running-work overview.empty
- **Size, language, mode:** 80 en and de; 120 en
- **What a person sees:** › Nothing needs you and nothing runs. plan add --project <name> starts a plan;… / projects lists the 0 enrolled projects.
- **Why it is wrong:** Plain reading: The next step is cut off at 80, `Enter open` does nothing, and the line offers a plan in a project although there is none; the decided form has two lines with `→` before the command (terminal assessment, empty overview). No word says how to enrol a project.
- **Picture:** `S19__80x24__en__dark.png`
- **Proposed change:** Print two unselected lines; without a project name the command that enrols one.
- **Old id:** TE-94, TE-95, AD-80, AD-179
- **Evidence:** seen

### CR2-083 — The refusal in the status row runs two sentences together

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `N32`
- **How to reach it:** plans, E, Enter (the scenario has no such plan)
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** This entry does not exist No plan, epic, decision, report or entry carries t…
- **Why it is wrong:** Plain reading: Heading and explanation follow without a stop, the end is cut at 80 columns, and no ✗ marks it; the printed form has three lines. That the plan cannot be opened is `mock`: running-work.json has no route for fix-relay-v1.
- **Picture:** `N32__80x24__en__dark.png`
- **Proposed change:** Write one short sentence with ✗ that fits 76 columns: `✗ fix-relay-v1 cannot be opened.`
- **Old id:** none
- **Evidence:** seen

### CR2-084 — plans --project prints "Nothing runs" and leaves out that it means one project

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-plans`
- **How to reach it:** plans --project nope with TERM=dumb
- **Size, language, mode:** 80x24, TERM=dumb, en
- **What a person sees:** Nothing runs. Start a plan in a project, or enrol one.
- **Why it is wrong:** Plain reading: Two plans run and three projects are enrolled. The full-screen view heads its empty list with the project's name; the printed form does not, so a slip in the name reads as an idle machine. That an unknown project is answered at all is the mock's doing; the runtime may refuse it.
- **Picture:** `V-plans__80x24__en__dark__term-dumb__wrong.png`
- **Proposed change:** Name the project in the sentence, and refuse a project that does not exist.
- **Old id:** none
- **Evidence:** seen

### CR2-085 — A project view without plans is blank and says nothing

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-work.long-list`
- **How to reach it:** plans --project pm-mcp-clients
- **Size, language, mode:** 60, 80, 120 and 200, en and de
- **What a person sees:** the head "Running work · pm-mcp-clients · by plan" and "!18 ▶1 ‖1" over an empty body
- **Why it is wrong:** Plain reading: the screen can be empty, loading or broken. The mock serves an empty list of plans here (mock); the missing sentence is the client. CR2-060 is the same for a filter only.
- **Picture:** `M-running-work-work.long-list__120x40__en__dark.png`
- **Proposed change:** Say "No plan runs in pm-mcp-clients" and name the next step.
- **Old id:** none
- **Evidence:** seen

### CR2-086 — Only the German menu says why the plan is aborted

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-control.holds`, `M-running-work-control.overdue-clears`
- **How to reach it:** the menu of a held plan
- **Size, language, mode:** 80, 120 and 200, en and de
- **What a person sees:** "Abort the plan…" against "Brich den Plan wegen der Integritätssperre ab…"
- **Why it is wrong:** doc/design/shared/work-actions-review-texts.adoc:233-235 holds the two texts with different content; the English operator does not see the reason.
- **Picture:** `M-running-work-control.holds__120x40__en__dark.png`
- **Proposed change:** Name the integrity hold in both languages.
- **Old id:** none
- **Evidence:** seen

### CR2-087 — The questions list names no command to answer

- **Dimension:** UX
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-questions`, `M-running-work-decisions.open`, `M-running-work-decisions.answered-elsewhere`, `M-running-work-decisions.withdrawn`
- **How to reach it:** questions, running-work decisions.open
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** Open Questions · 8 pending
- **Why it is wrong:** Plain reading: `needs` and `find` name the command on every row; here the person has to know `answer <id>`. The first lines also run without columns (`plan fix-relay  execute`, `plan drop-legacy-api finalize`) and the waiver rows are indented one cell less.
- **Picture:** `V-questions__80x24__en__dark__good.png`
- **Proposed change:** Close with `→ answer <id> opens one` and align the columns.
- **Old id:** none
- **Evidence:** seen

### CR2-088 — German print translates a command that must be typed as it is

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-process.tokens-complete`, `M-running-work-process.tokens-partial`, `M-running-work-process.tokens-none`, `M-running-work-process.tokens-not-measured`
- **How to reach it:** plan fix-relay --tokens
- **Size, language, mode:** 80, 120 and 200, de
- **What a person sees:** "status --project pm-mcp-clients · Epic relay-hardening"
- **Why it is wrong:** doc/design/terminal-client/16-plan-view.adoc:190-226: the second line names the command that opens the epic, "epic <epic_id>"; the German line writes it as the noun "Epic".
- **Picture:** `M-running-work-process.tokens-complete__120x40__de__dark.png`
- **Proposed change:** Print "epic relay-hardening" in the command column in both languages.
- **Old id:** none
- **Evidence:** seen

### CR2-089 — Questions keep wire words and uneven columns

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-decisions.open`, `M-running-work-decisions.answered-elsewhere`, `M-running-work-decisions.withdrawn`
- **How to reach it:** questions
- **Size, language, mode:** 80 and 120; words in de
- **What a person sees:** "Q-009  plan drop-legacy-api finalize", "setup of", "epic", "machine", also in German; WR rows indented differently
- **Why it is wrong:** Plain reading: The phase stands one or two blanks behind the id, so it reads as part of it; the scope words stay English in a German answer.
- **Picture:** `M-running-work-decisions.open__80x24__de__light.png`
- **Proposed change:** Translate the scope and put the asking phase behind a "·".
- **Old id:** none
- **Evidence:** seen

### CR2-090 — The printed plan shows wire words for some states

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-overview.plan-ending`, `M-running-work-process.phase.execute`
- **How to reach it:** plan drop-legacy-api; plan fix-relay
- **Size, language, mode:** 80x24 en TERM=dumb
- **What a person sees:** "drop-legacy-api · finalize · waiting_for_you", "! waiting_for_operator phase finalize", "– not_taken sub-workflow CI failure"
- **Why it is wrong:** doc/design/shared/plan-view.adoc:66-130 gives the words "waiting for you" and "not taken"; the view uses them.
- **Picture:** `M-running-work-overview.plan-ending__80x24__en__dark__term-dumb.png`
- **Proposed change:** Print the same words as the view.
- **Old id:** TE-77
- **Evidence:** seen

### CR2-091 — A merge has three German words

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `D063`, `N32`, `N40`, `N66`, `D134`, `D135`
- **How to reach it:** ended work, find, reports, completion report; chat
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `zusammengeführt ▸ Plan fix-relay-v1 #214`; in the chat `#198 gemergt`; the reports say `ist beendet: zusammengeführt (#214)`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:41 and :49: Merge is a word that is never translated
- **Picture:** `D063__80x24__de__dark.png`
- **Proposed change:** Use one form of Merge (`gemergt`) in every view.
- **Old id:** none
- **Evidence:** seen

### CR2-092 — The key overlay merges keys and gives wrong acts at 80

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S14`
- **How to reach it:** plans, ?
- **Size, language, mode:** 80x24 en and de; partly 120
- **What a person sees:** open     Enter → l o open / 1 2 3 4 5 6 7 8 9 act on row / /  … filter
- **Why it is wrong:** `each key named with its act` (15-overview.adoc:242). Below 120 columns the numbers 1 to 4 only select a group (:54), Enter runs the act of a need while `o` opens its object, and `/` stands on one line with its word `filter` on the next. The person expects 1 to act and o to equal Enter.
- **Picture:** `S14__80x24__en__dark.png`
- **Proposed change:** Name the act that applies at this width, separate Enter from o, and keep a key with its word.
- **Old id:** TE-103, AD-77, AD-87, AD-181
- **Evidence:** seen

### CR2-093 — End and Home can act as the keys 4 and 1

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `m-overview80-home-end`, `ks-end-120`
- **How to reach it:** plans, End sent as ESC [4~, then Home sent as ESC [1~; running-work
- **Size, language, mode:** 80x24 en
- **What a person sees:** After ESC [4~ the selection jumps to "4 This machine  3 Clean up", after ESC [1~ to "1 Decide". The other forms (ESC [F, ESC [H, ESC O F, ESC O H) do nothing. G and g go to the last and first row.
- **Why it is wrong:** Plain reading: a key that the client does not know must do nothing, and no one who presses End asks for group 4. Some terminals send this form. Below 120 columns only the selection moves. From 120 columns the digits run the act of the row (doc/design/terminal-client/15-overview.adoc:209), and there End leaves the view and opens the decision Q-012.
- **Picture:** `m-overview80-home-end__80x24__en__dark__step-03.png`
- **Proposed change:** Read the whole key before acting on it, and let Home and End do what g and G do.
- **Old id:** none
- **Evidence:** seen

### CR2-094 — A lost event stream is not shown while reads still work

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `u-lose-stream`
- **How to reach it:** plans, POST /mock/stream/drop, 5 s, j; running-work
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** The header keeps "!18 ▶2 ‖2" for more than 5 s without a stream; nothing changes when it is lost or comes back.
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:624-625: "✗ reconnecting" stands in place of the counts while the event stream is not open. pm-mock-runtime/README.adoc:145: the drop ends every stream and refuses new ones. The person takes a picture that no longer follows for a live one. With the whole runtime gone the header does change within a second (u-lose-view).
- **Picture:** `u-lose-stream__80x24__en__dark__step-03.png`
- **Proposed change:** Show the lost stream in the header as soon as it is lost, also when other reads still answer.
- **Old id:** AD-11, AD-12
- **Evidence:** seen. On `main` since: settled by #979: while the event stream is lost, "✗ reconnecting" stands in place of the counts

### CR2-095 — After a lost connection the closing line says nothing arrived

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `u-lose-view`, `u-lose-plan`
- **How to reach it:** plans or plan fix-relay, lose the runtime, q; running-work
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "While the overview was open: nothing arrived."
- **Why it is wrong:** The view was cut off and cannot know what arrived; doc/design/terminal-client/15-overview.adoc:659 gives the line the meaning "that nothing waits". From the shell no prompt follows that would show "✗ reconnecting", so the loss is not mentioned at all.
- **Picture:** `u-lose-view__80x24__en__dark__step-07.png`
- **Proposed change:** Say in the closing line that the connection was lost and since when.
- **Old id:** none
- **Evidence:** seen

### CR2-096 — The closing line does not say which decision arrived

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `u-notice-view`, `u-notice-planview`
- **How to reach it:** plans, decision.opened and hold.opened arrive, q; running-work decisions.open
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "While the overview was open: 1 decision arrived, 1 item waits."
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:665: "1 decision arrived (Q-014, plan fix-relay), 2 new reports (reports)". Without the id the person has to search 18 needs; "1 item waits" does not say that a plan is held.
- **Picture:** `u-notice-view__80x24__en__dark__step-04.png`
- **Proposed change:** Name id, plan and command of what arrived, as designed.
- **Old id:** none
- **Evidence:** seen

### CR2-097 — status --watch prints once and ends

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `u-ctrl-c-watch`, `u-ctrl-d-watch`, `V-status`
- **How to reach it:** status --watch; running-work
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** The same tree as status, then the program has ended with exit 0 before a key is pressed.
- **Why it is wrong:** doc/design/terminal-client/25-system.adoc:36: --watch "prints it again as figures change, as `status --watch` does". The person who wants to follow the work in the scrollback gets one print and no word that nothing is watched. `system --watch` does stay open.
- **Picture:** `u-ctrl-c-watch__80x24__en__dark__step-00.png`
- **Proposed change:** Keep the watch open and print again on a change, or refuse the option.
- **Old id:** TE-209
- **Evidence:** seen

### CR2-098 — Find results lack the place and the matched number

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `V-find`, `S52`, `D140`
- **How to reach it:** find relay; find 214; find codeberg
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** decision     fix-relay asks for a waiver / opens with answer WR-2
- **Why it is wrong:** A match `shows … where it belongs` (needs-and-find.adoc:82); decisions, reports, epics and ended work show none. `find 214` lists `Fix Relay Transport` without `#214` (:74), so the person cannot see why it matched.
- **Picture:** `V-find__80x24__en__dark__number.png`
- **Proposed change:** Print project and epic on every match, and the number that matched.
- **Old id:** none
- **Evidence:** seen

### CR2-099 — Footer keys are not bold

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S13`, `S16`, `S17`, `S20`, `S24`, `S25`
- **How to reach it:** plans, projects, plan; every full-screen level
- **Size, language, mode:** 80, 120 and 200, en and de
- **What a person sees:** "↑↓ move   Enter open   ? help   q leave   E ended work" in one plain weight
- **Why it is wrong:** doc/claude_review/ux/terminal-assessment-2026-12.adoc:1413 "each key in bold and its act in the default foreground"; with one weight a key and its word run together and the eye finds no key.
- **Picture:** `S13__80x24__en__dark.png`
- **Proposed change:** Draw the key of each footer cell bold and leave its word plain.
- **Old id:** AD-14
- **Evidence:** seen

### CR2-100 — Group names of the overview are not bold at 80 columns

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `S13`, `N01`, `N02`, `N12`
- **How to reach it:** plans; running-work
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** "1 Decide   8 Waive Fix Relay Transport" in one plain weight, while at 120 number, act and id of every need are bold
- **Why it is wrong:** doc/claude_review/ux/terminal-assessment-2026-12.adoc:1428 "the group's name in bold"; at 80 only the band headings are bold, so the four groups do not stand out from what they hold.
- **Picture:** `N01__80x24__en__dark.png`
- **Proposed change:** Draw the group name (and its number) bold as from 120 columns.
- **Old id:** AD-23
- **Evidence:** seen

### CR2-101 — With LANG=C running and paused differ by one stroke

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-running_work.active`, `M-running-work-overview.running`, `M-running-work-overview.needs-changed`, `M-running-work-overview.needs-resolved`, `M-running-work-overview.plan-started`, `M-running-work-work.twenty-running`, `M-running-work-process.phase.init`, `M-running-work-process.phase.refine`, `M-running-work-process.phase.outline`, `M-running-work-process.phase.plan`, `M-running-work-process.phase.sanity-check`, `M-running-work-process.phase.finalize` and 12 more (named in coverage.md)
- **How to reach it:** plans; plan fix-relay
- **Size, language, mode:** 80x24 en LANG=C
- **What a person sees:** "!18 |2 ||2", "| Runs now 2", "|| Waits 2", "| running     TASK-003"
- **Why it is wrong:** doc/design/shared/plan-view.adoc:77-79 gives ">" for running; doc/design/terminal-client/03-dialogues.adoc:350-459 gives "|". The two pages differ, and in the header only the count of strokes tells running from paused.
- **Picture:** `M-running-work-overview.running__80x24__en__dark__lang-c.png`
- **Proposed change:** Choose one ASCII sign for running that is not a part of the paused one, and state it on both pages.
- **Old id:** none
- **Evidence:** seen

### CR2-102 — The terminal shows no intent and no outline of a plan or an epic

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-intent.ready`, `M-running-work-process.phase.outline`, `V-epic`
- **How to reach it:** plan fix-relay in the state intent.ready; epic relay-hardening --all
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** The plan view shows the head, tokens, change and phases, and no section with criteria, non-goals, choices or deliverables; its keys and `plan --help` name none. The epic goes from its needs to its workstreams.
- **Why it is wrong:** shared/intent-and-outline.adoc:26 and :232-235 (status AGREED) put the intent into the plan view, "in the terminal a section of the view", and the outline with its deliverables below it. What the plan is to achieve, and which criteria are met, cannot be read in the terminal.
- **Picture:** `M-running-work-intent.ready__80x24__en__dark.png`
- **Proposed change:** Build the sections as designed; until then name the web app as the place to read them.
- **Old id:** none
- **Evidence:** seen

### CR2-103 — Questions before ending a plan name neither plan nor consequence

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-cancel`, `V-plan-abandon`, `N59`, `D099`
- **How to reach it:** plan cancel|abandon <id>, then a reason
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Reason  ›" and "End the plan?  y) yes   n) no   q) leave   ?   ›" / "Beende den Plan?"
- **Why it is wrong:** 03-dialogues.adoc:31 and 19-actions.adoc:70-89: the consent for ending fix-relay with pull request #214 open says neither which plan, nor that it is archived, nor what becomes of the pull request or its branch.
- **Picture:** `N59__80x24__en__dark.png`
- **Proposed change:** `End fix-relay? It is archived as cancelled; its branch and #214 stay.`
- **Old id:** none
- **Evidence:** seen

### CR2-104 — Unknown or wrong plans are asked about before they are refused

- **Dimension:** UX
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-pause`, `V-plan-cancel`, `V-plan-abandon`, `V-plan-chat`
- **How to reach it:** plan pause|cancel|abandon|chat nope; plan abandon fix-relay (running)
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Where does nope hold?", "Reason  ›", "Chat · nope · with replan · the whole plan … Ask replan about the whole plan."
- **Why it is wrong:** 19-actions.adoc:43: a plan that does not exist or does not allow the act is refused with its state and the allowed actions. The person writes a reason for a plan that is not there. (That the chat with nope is accepted at all may be the mock.)
- **Picture:** `V-plan-pause__80x24__en__dark__wrong.png`
- **Proposed change:** Read the plan first and refuse before the first question.
- **Old id:** none
- **Evidence:** seen

### CR2-105 — A changed plan setting is not named in its confirmation

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-settings`
- **How to reach it:** plan settings fix-relay --set posture=full | --remove posture | --set nope=1
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Applies where fix-relay next reads it; the plan's version becomes 8." in all three cases
- **Why it is wrong:** Plain reading: set, removed and a mistyped key look alike, so the typing error is not noticed. That `nope` is accepted may be the mock; the sentence is the client's.
- **Picture:** `V-plan-settings__80x24__en__dark__set.png`
- **Proposed change:** `✓ Posture of fix-relay: full (was standard) · applies …`
- **Old id:** none
- **Evidence:** seen

### CR2-106 — At 60 columns the unplanned mark of a changed file is cut

- **Dimension:** UX
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `N17`, `D066`, `D067`, `N20`, `S21`, `S22`
- **How to reach it:** control.review: plan fix-relay, then d
- **Size, language, mode:** 60x20, English
- **What a person sees:** `M  pm-mock-runtime/…/scenarios/running-work.json  +2  un…`, `M  pm-web-app/…/lib/plan-changes.ts              +2 −1  …`, and on the longest path `+33…`
- **Why it is wrong:** Plain reading: 60 columns is a size the view accepts. The path says `2 unplanned`, but the rows show `un…` and `…`, so the person cannot see which files these are; the figure `+33…` reads like another number. The file paths keep their width meanwhile.
- **Picture:** `N17__60x20__en__dark.png`
- **Proposed change:** Shorten the path before the figures and the unplanned mark.
- **Old id:** none
- **Evidence:** seen

### CR2-107 — plan resolve asks for a hold id and names no way to find it

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-resolve`
- **How to reach it:** plan resolve --help; plan resolve fix-relay
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "--act=<act>  The act that resolves the hold", "<holdId>  Hold ID"; "Missing required options and parameters: '--act=<act>', '<holdId>'"
- **Why it is wrong:** Neither the help nor the refusal lists the acts or says where the id is found, and no screen of this review prints such an id (H-0001); it stands only where it was typed. 19-actions.adoc:42: an argument answers its state, what is missing is asked. From a shell the hold cannot be resolved.
- **Picture:** `V-plan-resolve__80x24__en__dark__help.png`
- **Proposed change:** Ask for what is missing: show the plan's hold with its cause and its acts, make the id optional when there is one hold, and name the plan view, where the acts need no id.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the verb is of no use to someone who does not know the id from elsewhere, but the task itself can be done in the plan view, so nobody is stopped.

### CR2-108 — A pausing plan reads as running

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `U029`
- **How to reach it:** plan fix-relay, a, control.pause
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "execute · running · 2 h 10 min" while the menu offers "s  Start"
- **Why it is wrong:** 16-plan-view.adoc:53: the state is `pausing after the task`. Who has just paused sees no trace of it and a Start beside 'running'. The mock's process still says running while its actions say pausing, so the live runtime may differ.
- **Picture:** `U029__80x24__en__dark.png`
- **Proposed change:** Show `pausing after the task` as soon as either read says so.
- **Old id:** none
- **Evidence:** concluded

### CR2-109 — An ended plan offers Pause and End the plan

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `D073`
- **How to reach it:** plan session-log-merged, a, process.ended-plan
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "p Pause…  x End the plan…  h Chat…  o Plan settings…" over "Session log, landed · finalize · ended"
- **Why it is wrong:** 16-plan-view.adoc:189 and 19-actions.adoc:62: on an ended plan `a` offers Chat alone, with the words `… has ended: its view, and a chat about it`. The preselected first act pauses a plan that is over.
- **Picture:** `D073__80x24__en__dark.png`
- **Proposed change:** Offer the chat alone for an ended plan, with the designed sentence.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the header says 'ended' directly below, and no capture shows that Pause or End does any harm.

### CR2-110 — Activity and changes name their place differently from the plan view

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `S21`, `S22`, `N20`, `D066`, `D067`, `N17`, `N18`, `D070`, `D071`, `V-plan`, `D068`, `D069` and 3 more (named in coverage.md)
- **How to reach it:** plan fix-relay, Enter or d; plan docs-typo, d
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Fix Relay Transport › execute.envelope › TASK-003"; "fix-relay › changes · at …"; "… › changes › at 9f3c2ab › 16 files › +340 -27 › 2 unplanned" (de "… › bei 9f3c2ab › 16 Dateien"); "drop-legacy-api", "docs-typo"; printed "fix-relay · TASK-003"
- **Why it is wrong:** 16-plan-view.adoc:51 (project › epic › plan by its title › node) and :100. The project and the epic are gone without `… ›` although 40 columns are free; a raw node id stands where the tree says 'Execute the envelope'; at 80 the figures of the change pose as path segments and the plan is not named.
- **Picture:** `N17__80x24__en__dark.png`
- **Proposed change:** Keep the one path of the plan view on every level below it and put the figures of the change in a head line.
- **Old id:** TE-97 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-111 — The token report glues figures and explains the wrong tasks

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-report`, `D114`
- **How to reach it:** plan report fix-relay --tokens, reports-and-system
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Waste        52 k tokens13 % of measured"; "Coverage     38 of 41 tasks measured: their worker was terminated"; "retryable 1 · stall 1", "returned with findings 1"; labels overrun their column in German
- **Why it is wrong:** 24-reports.adoc:174-192 and plain reading: 'their' refers to the measured tasks, so the sentence says the opposite of what it means; the blank before 13 % is missing; the retry reasons are raw words.
- **Picture:** `V-plan-report__80x24__en__dark__tokens.png`
- **Proposed change:** `52 k tokens · 13 % of measured`; `38 of 41 tasks measured; 3 not: their worker was terminated`.
- **Old id:** none
- **Evidence:** seen

### CR2-112 — A step never shows when its earlier runs began and ended

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `S20`, `S21`, `M-running-work-process.loopback`
- **How to reach it:** plan view
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** ✓ done   phase refine ×2 · 25 min / › ▶ running   TASK-003 · implement · claude sonnet · attempt 1 6 min
- **Why it is wrong:** 16-plan-view.adoc:91 draws the history below a node: `entered 14:02 (run 3), 13:31 (run 2, left 13:58), 13:07 (run 1, left 13:29)`. The screen has only the count of the runs.
- **Picture:** `S20__120x40__en__dark.png`
- **Proposed change:** Show the entry times and the run numbers of the selected node, as the design draws them.
- **Old id:** TE-84
- **Evidence:** seen

### CR2-113 — An opened activity entry is repeated as if it were another

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `S22`
- **How to reach it:** plan fix-relay, Enter, j, Enter
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** the row "wrote Analyzing module dependencies..." twice, one below the other; the footer still says "Enter open"
- **Why it is wrong:** 16-plan-view.adoc:122: Enter opens the full text wrapped below the row. With a text that fits, the copy looks like a second entry of the worker.
- **Picture:** `S22__80x24__en__dark.png`
- **Proposed change:** Indent the opened text without time and kind, and open nothing where the row already shows all of it.
- **Old id:** TE-115
- **Evidence:** seen

### CR2-114 — Two selection bars stand on the screen while the menu is open

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `S23`, `S33`, `N16`, `U029`, `U040`, `U041`, `D073`, `D097`, `D104`, `N22`, `N30`
- **How to reach it:** plan <id>, a
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** a reversed row "r  Retry now" and a reversed row "› ▶ running  TASK-003 …"; only the lower one carries `›`
- **Why it is wrong:** 19-actions.adoc:60-64: the menu is modal, so one row is active. Two equal bars, the inactive one with the mark, make a person guess which row Enter runs.
- **Picture:** `U041__80x24__en__dark.png`
- **Proposed change:** Reduce the row of the tree to its `›` while the menu is open.
- **Old id:** TE-120 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-115 — plan timeline blames the valid plan id

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-timeline`
- **How to reach it:** plan timeline fix-relay; plan timeline --help
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "✗ fix-relay is not accepted for plan. → pm-operator plan --help lists them."; timeline --help prints the help of plan
- **Why it is wrong:** The unknown word is `timeline`, not the id: the person corrects a right id. The verb is promised in 01-commands.adoc:67 and 19-actions.adoc (What happened before), and its absence is known (01-commands.adoc:190); the wrong blame hits every mistyped verb under plan. 'them' refers to nothing.
- **Picture:** `V-plan-timeline__80x24__en__dark__good.png`
- **Proposed change:** Name the word that is not known: `✗ plan has no command timeline. → pm-operator plan --help lists the commands.`
- **Old id:** TE-85, TE-135 (fixed; named because it is the same place)
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person checks a correct plan id for a moment, but the help the message points to shows that there is no timeline verb.

### CR2-116 — --no-input stops without the option that answers

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-pause`, `V-plan-add`
- **How to reach it:** plan pause fix-relay --no-input; plan add --project pm-mcp-clients --no-input
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "The pause needs a point; --no-input stops here." (de "--no-input hält hier an"); "start.sources needs a source; pass it as an argument or run the verb interactively" and {"need":"a source","state":"start.sources","entry":"ent-3f9a2c43"}
- **Why it is wrong:** 03-dialogues.adoc:301: one line names the option (`Needs a choice: --landing pull-request|main|files`), as `plan cancel` does ("Cancellation reason required (--reason)"). An internal state id and JSON reach the terminal; German 'hält an' is the word for pausing a plan.
- **Picture:** `V-plan-pause__80x24__en__dark__no-input.png`
- **Proposed change:** `Needs a point: --now|--after-task|--after-phase`, and the same shape for the sources; JSON only with --json.
- **Old id:** none
- **Evidence:** seen

### CR2-117 — Refusals speak of a view and a list a shell lacks

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan-start`, `V-plan-report`, `V-plan-add`, `D146`
- **How to reach it:** plan start fix-relay; plan start|report nope; plan report session-log; plan add --project nope
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "✗ This act is not possible now / The current state does not offer it. / → Reload the view and choose an act the state offers."; "✗ This entry does not exist … → Check the id or pick the entry from the list again."
- **Why it is wrong:** 19-actions.adoc:43 (`fix-relay is paused: start, abandon, chat, settings`), 24-reports.adoc:31 (`fix-relay is running; its completion report follows when it ends`). Neither the id, the state, nor a command is named. `plan nope` shows it right: "No plan called nope … list the plans with plans or needs". That the mock answers not-found for the report of session-log is the mock's limit; the text is judged.
- **Picture:** `V-plan-start__80x24__en__dark__running.png`
- **Proposed change:** Name the id, its state, the acts it allows and the command that lists the entries, in the shape `plan nope` has.
- **Old id:** TE-147
- **Evidence:** seen

### CR2-118 — German screens keep English state words, values and help

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan`, `U006`, `D104`, `D097`, `D102`, `V-plan-report`, `V-plan-resolve`, `V-plan-add`, `V-plan-pause`, `V-plan-start`, `V-plan-findings`, `V-plan-watches` and 44 more (named in coverage.md)
- **How to reach it:** the same commands with the German language
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** printed tree "done", "running", "planned", "phase init" where the full screen says "fertig", "läuft", "geplant", "Phase init"; "relay-docs · execute · staged"; "Chat… (no configuration of replan qualifies yet)"; "Automatisch für relay-hardening: off"; "produced nothing 18 Tsd. 2 tasks"; option texts of the sub-verbs in English, those of plan --help in German; `Die nächste Prüfung ist tomorrow 03:00.`
- **Why it is wrong:** 01-commands.adoc:250: only names stay the same in every language, texts are translated. Two languages on one screen, and the same tree in two vocabularies.
- **Picture:** `V-plan__80x24__de__dark__print.png`
- **Proposed change:** Take the state words of the print from the same catalogue as the screen and translate the option texts.
- **Old id:** TE-51, TE-77
- **Evidence:** seen

### CR2-119 — End the plan in the menu, cancel in the shell and result

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `D073`, `D099`, `D104`, `N16`, `V-plan-cancel`, `N41`, `S04`, `V-plan-timeline`
- **How to reach it:** a, x on a plan; plan cancel
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** menu and question `End the plan…`, `End the plan?`; help `Cancels a running plan.`; result `✓ fix-relay cancelled and archived`. German `Beende den Plan…`, `Bricht einen laufenden Plan ab.`, `abgebrochen und archiviert`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:100: an act carries the same label in every view; the end of a plan is `End the plan…`, Cancel means only to close
- **Picture:** `D099__80x24__en__dark.png`
- **Proposed change:** Say `ended` in the help and the result: `✓ fix-relay ended and archived`.
- **Old id:** none
- **Evidence:** seen

### CR2-120 — The plan's head offers a chat key that means something else

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `D143`, `s-revision-chat`, `s-revision-chat-de`
- **How to reach it:** plan chat fix-relay, accept the change, leave, plan fix-relay
- **Size, language, mode:** 80 and 120 columns, English and German; 200 columns, English
- **What a person sees:** `Revision from the chat queued · applies after TASK-3   h) chat`, German `t) Chat`; the key overlay of the same view (N13) says `← h Esc back` and `t Token`
- **Why it is wrong:** shared/plan-view.adoc, A Revision from the Chat, asks for `h) chat` in this line; 16-plan-view.adoc:145 gives `h` to one level back and the table gives `t` to the tokens. One view promises two things for one key. `h` does nothing here, and in German the offered `t` opens the tokens.
- **Picture:** `D143__120x40__de__dark.png`
- **Proposed change:** Offer the chat in this line by a key that the plan view does not use, or point to `a actions`.
- **Old id:** none
- **Evidence:** concluded

### CR2-121 — Esc is offered as back where there is no way back

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `k-plan-esc`, `k-plan-left`, `k-plan-h`, `m-plan-fold`, `k-explorer-esc`, `k-explorer-left`, `k-explorer-h`, `k-explorer-help`, `s-revision-chat`
- **How to reach it:** plan fix-relay from the shell, Esc; projects, ? and Esc; running-work
- **Size, language, mode:** 80x24 en
- **What a person sees:** Key line of the plan "↑↓ move   Enter open   Esc back   a actions   q leave"; Esc, Left and h change nothing. Help box of the project list "leave    Esc ← h back   q leave"; the same three keys do nothing.
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:317 gives back to "every level but a root", and :334 says the key line never offers a key that does nothing. The overview, also a root, rightly lists only "q leave". The person who opened one plan presses Esc, nothing happens, and has to find q.
- **Picture:** `S20__80x24__en__dark.png`
- **Proposed change:** Leave "Esc back" out where the view was opened directly, as the overview does.
- **Old id:** TE-116 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-122 — ? at the hold's question closes it as if answered no

- **Dimension:** UX
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `o-te154-hold`, `s-hold-frame`
- **How to reach it:** plan relay-cursor-order, a, i, then ?; fully-onboarded
- **Size, language, mode:** 80x24, en
- **What a person sees:** "Accept references.json as it is?   y) yes   n) no  ›", then ? and Enter: the plan view is back, without an explanation and without a word on what happened to the question.
- **Why it is wrong:** doc/design/terminal-client/19-actions.adoc:333 "`?` explains the prompt and asks again; an input that is no key is answered with the keys offered." The person asks for help before an act that cannot be undone and loses the question; whether something was sent is not said.
- **Picture:** `o-te154-hold__80x24__en__dark__step-03.png`
- **Proposed change:** Explain the act and what follows on ?, answer any other input with the keys offered, and ask again.
- **Old id:** TE-202
- **Evidence:** seen

### CR2-123 — A question mark is taken as the reason for ending a plan

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `d-cancel-help`
- **How to reach it:** plan cancel fix-relay, ? and Enter, running-work
- **Size, language, mode:** 80x24 en (all walks of the group are 80 en)
- **What a person sees:** "Reason  › ?" and then "End the plan? / y) yes   n) no   q) leave   ?   ›"
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:42 "`?` prints the explanation of the state" in every dialogue, and q is read as a key at this same prompt (d-cancel-q leaves). A person who asks for help is moved on to the consent and, with y, would record "?" as the reason (the last part concluded).
- **Picture:** `d-cancel-help__80x24__en__dark__step-01.png`
- **Proposed change:** At the reason, let ? explain what the reason is for and ask again.
- **Old id:** TE-159 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-124 — An empty reason throws the person out of the cancellation

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Plan, activity, holds
- **Screen and state:** `d-cancel-enter`
- **How to reach it:** plan cancel fix-relay, Enter, running-work
- **Size, language, mode:** 80x24 en (all walks of the group are 80 en)
- **What a person sees:** "Reason  ›" / "The reason is required." and the command has ended with exit 1
- **Why it is wrong:** doc/design/terminal-client/14-transcripts-decisions.adoc:317 "An empty reason is not sent: the console asks again with `A reason is required.`" is the rule for a waiver; here the same slip ends the command, in other words and without ✗ or a way on. doc/design/terminal-client/03-dialogues.adoc:53 gives "the same prompt" again after an input that is not offered.
- **Picture:** `d-cancel-enter__80x24__en__dark__step-01.png`
- **Proposed change:** Say "A reason is required." and ask again.
- **Old id:** none
- **Evidence:** seen

### CR2-125 — answer --no-input does not say how to answer

- **Dimension:** UX
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `V-answer`
- **How to reach it:** answer Q-012 --no-input
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** Choose: 1-2 / Choose: 1-2 / Choose: 1-2 / Choice or option required (--no-input specified).
- **Why it is wrong:** The rule is one line naming the option that answers (`Needs a choice: --landing pull-request|main|files`, 03-dialogues.adoc:301). Three equal lines without their part follow the whole question, and no command form for a decision in parts is named.
- **Picture:** `V-answer__80x24__en__dark__no-input.png`
- **Proposed change:** Print one line per open part with the exact argument that answers it.
- **Old id:** none
- **Evidence:** seen

### CR2-126 — With LANG=C the chat opened from a decision runs into one paragraph

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `S32`
- **How to reach it:** answer Q-007, then h, fully-onboarded
- **Size, language, mode:** 80x24, en, LANG=C
- **What a person sees:** "Chat - fix-relay - with replan - decision Q-007   an empty line leaves it   replan knows: ... Proposed change   - TASK-003  backoff retry loop   + TASK-003  backoff retry loop capped at 5 attempts   applies after the current task Accept? [Enter]   r) reject   ?  >", all in one run of text, with words torn at the edge ("repl" / "an") and without bold
- **Why it is wrong:** doc/design/terminal-client/28-chat.adoc:23-31 gives the head, what the role knows and the turns a line each; in the other variants of the same row every part has its line. The person has to find the proposed change and the question inside a paragraph, where the - of a removed line looks like the - that separates words.
- **Picture:** `S32__80x24__en__light__lang-c.png`
- **Proposed change:** Keep the line breaks when the text is turned into ASCII.
- **Old id:** none
- **Evidence:** seen

### CR2-127 — Asking for the evidence repeats the line already shown

- **Dimension:** UX
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `N47`
- **How to reach it:** answer Q-007, ?
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** Evidence details: RelayServer.java:42-58 (both versions of the method)
- **Why it is wrong:** Plain reading: The head says `? shows the evidence: RelayServer.java:42-58 (both versions of the method)`; after ? the same words come back and neither version is shown nor a command that opens it. The person judges a conflict without seeing it.
- **Picture:** `N47__80x24__en__dark.png`
- **Proposed change:** Show the lines themselves, or name the command that opens the file.
- **Old id:** none
- **Evidence:** seen

### CR2-128 — A machine decision is headed `unknown`

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `N55`
- **How to reach it:** answer Q-016
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** Question Q-016 · machine mock-machine · unknown · blocks nothing · can be undone
- **Why it is wrong:** The decision carries the step `settings`, and `questions` prints it. Where an element is missing its place is left out, never filled with a guess (shared/decisions.adoc:43). In German `unbekannt` reads as an unknown machine. `?` is offered although there is no evidence line.
- **Picture:** `N55__80x24__en__dark.png`
- **Proposed change:** Print the step the decision carries, or leave the cell out.
- **Old id:** none
- **Evidence:** seen

### CR2-129 — Changing an earlier part does not say that a later one reopens

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `s-part-reopen`, `T5-parts`
- **How to reach it:** answer Q-012, 1, 1, b, b, 2; running-work, decisions.open
- **Size, language, mode:** 80x24 en
- **What a person sees:** After the new answer to part 1: "[part 2 of 3] How is it migrated?   depends on part 1: A file per plan", the old answer marked "✎"; no "Part 2 was opened again, because part 1 changed."
- **Why it is wrong:** doc/design/shared/decisions.adoc:103: changing the earlier answer reopens the later part, "and the client says so"; doc/design/terminal-client/14-transcripts-decisions.adoc:112 has the line. The person is asked the same thing again without a reason. That the line still names the old answer comes from the fixed text of the mock.
- **Picture:** `s-part-reopen__80x24__en__dark__step-05.png`
- **Proposed change:** Print the decided line before the part that was opened again.
- **Old id:** TE-173
- **Evidence:** seen

### CR2-130 — Setup and machine decisions offer none fits against the rule

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `N57`, `N55`
- **How to reach it:** answer Q-031; answer Q-016 (running-work)
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** no, with pm-api? [Enter]   other: 1-2   w) in my own words   m) add a note / h) chat   x) none fits   l) later   ?   ›
- **Why it is wrong:** terminal-client/14-transcripts-decisions.adoc:189 and :277: a decision of the setup with no quorum declared shows no x) and stays open until it is answered. The person is offered a way out that the setup does not have. The mock decision declares no quorum (it does name the role enrich).
- **Picture:** `N57__80x24__en__dark.png`
- **Proposed change:** Offer x) none fits on a setup or machine decision only where it declares a quorum.
- **Old id:** TE-156
- **Evidence:** seen

### CR2-131 — A message at an open proposal is refused without the reason

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `T14-chat`, `D132`, `D133`
- **How to reach it:** plan chat fix-relay, type a question
- **Size, language, mode:** all three; the other language has the same form
- **What a person sees:** "What is left to do? is not offered here: r, q, ?"
- **Why it is wrong:** shared/work-actions.adoc:384-504 "An open proposal is answered with Accept or Reject before the next message": the line does not say this, leaves out Enter, and names q, which the prompt does not show.
- **Picture:** `T14-chat__80x24__en__dark__step-02.png`
- **Proposed change:** Say "Answer the proposal first: Enter accepts, r rejects, q leaves the chat."
- **Old id:** none
- **Evidence:** seen

### CR2-132 — Rejecting a proposal is not confirmed

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `D108`, `D130`, `D131`, `D132`, `D133`
- **How to reach it:** plan chat fix-relay, r
- **Size, language, mode:** 80x24 en, 120x40 en
- **What a person sees:** "Accept? [Enter]   r) reject   ?  › r" and directly "you  ›"
- **Why it is wrong:** plain reading: accepting prints a ✓ line (terminal-client/19-actions.adoc:441), rejecting prints nothing, so the person cannot tell whether the change was dropped.
- **Picture:** `D108__80x24__en__dark.png`
- **Proposed change:** Print "– not applied: rejected" as one line.
- **Old id:** none
- **Evidence:** seen

### CR2-133 — A reply still being written looks finished and cannot be stopped

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `D109`
- **How to reach it:** plan chat relay-docs (its last reply is streaming in the scenario), then s
- **Size, language, mode:** all three
- **What a person sees:** "replan  The overlap holds back the docs of" and then the ordinary "you  ›"; s is taken as the first line of a message.
- **Why it is wrong:** terminal-client/19-actions.adoc:465 "While the role writes, the prompt is s) stop the reply   q) leave: the reply goes on   ›".
- **Picture:** `D109__80x24__en__dark.png`
- **Proposed change:** Open a chat whose reply is being written with the writing prompt.
- **Old id:** none
- **Evidence:** seen

### CR2-134 — changes prints nothing and says nothing

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `D135`
- **How to reach it:** plan chat storage-v2, changes
- **Size, language, mode:** 80x24 en, 120x40 en
- **What a person sees:** "you  › changes" and directly "you  ›"
- **Why it is wrong:** terminal-client/28-chat.adoc:77: changes "prints them"; the three lines stand above unfolded, so there may be nothing more, but the console does not say so.
- **Picture:** `D135__80x24__en__dark.png`
- **Proposed change:** Print the lines again or "no other changes".
- **Old id:** none
- **Evidence:** seen

### CR2-135 — answer offers plan ids among the decisions

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `c-answer`, `c-answer-de`, `c-answer-q`, `c-answer-q-de`
- **How to reach it:** Tab after "answer " and "answer Q-"; running-work decisions.open
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** "answer <id> open an open decision (waiting first)" lists Q-009 to WR-3 and then "drop-legacy-api (Drop the legacy endpoints · waiting for you)" and "fix-relay (Fix Relay Transport · waiting for you)". Q-007 and WR-2, which can be answered, are not offered.
- **Why it is wrong:** A decision is addressed by its id or by scope and id, never by a plan id alone (doc/design/terminal-client/04-console.adoc:152); drop-legacy-api stands beside its own question Q-009 as if it were a second one. `answer fix-relay` is refused with exit code 1. mock: the needs list of running-work links these two needs to the plan only and has no Q-007 (running-work.json, GET /api/v1/machine/needs-operator), so the two missing ids may be the mock's limit; offering the plan id is the client's.
- **Picture:** `c-answer__80x24__en__dark__step-01.png`
- **Proposed change:** Offer only ids that answer takes, from the same list questions prints.
- **Old id:** none
- **Evidence:** seen

### CR2-136 — A chat notice is printed onto the open prompt line

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `D136`, `D132`, `D133`, `N58`, `U031`
- **How to reach it:** plan chat fix-relay; instance.changed version 9 while Accept? waits
- **Size, language, mode:** all three
- **What a person sees:** "Accept? [Enter]   r) reject   ?  ›   – version 9: re-planned · 02:30", and no prompt after it
- **Why it is wrong:** terminal-client/28-chat.adoc:76, What Happened Meanwhile: a notice line is "printed above the prompt". The text looks typed in, and the prompt still offers Accept for a proposal the new version has overtaken.
- **Picture:** `D136__80x24__en__dark.png`
- **Proposed change:** Print the line above the prompt and redraw the prompt.
- **Old id:** TE-130
- **Evidence:** seen

### CR2-137 — Prompts leave out the default, the help or the way out

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `V-plan-pause`, `N60`, `V-plan-add`, `V-plan-cancel`, `V-plan-abandon`, `V-plan-chat`, `V-recipe-run`, `V-epic-add`, `D095`, `U023`, `U021`, `U020` and 54 more (named in coverage.md)
- **How to reach it:** plan pause fix-relay; plan add; plan cancel fix-relay; plan chat fix-relay
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** pause: a bare "  ›" below a row marked "←"; add: "?  ›"; project: "1-6   q) leave   ›" without `?`; cancel: "Reason  ›". Some keys act and no prompt names them: Enter leaves the settings, `1` records the step in `project add`, `h` in the start answers about a chat.
- **Why it is wrong:** 03-dialogues.adoc:31 (primary act with [Enter], the other keys, then `?`), :43 (q leaves), :219 (`← recommended`). Four neighbouring dialogues have four shapes, and none of these says how to leave or what Enter does.
- **Picture:** `V-plan-pause__80x24__en__dark__good.png`
- **Proposed change:** End every prompt with what Enter does, `q) leave` and `?`.
- **Old id:** TE-16 (fixed; named because it is the same place), TE-161, TE-193
- **Evidence:** seen

### CR2-138 — A decision answered or withdrawn elsewhere stays open and then "does not exist"

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `u-answered-in-dialogue`, `s-withdrawn`
- **How to reach it:** answer Q-007, decision.answered from the web app arrives, 2; running-work decisions.open
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** Nothing changes when the event arrives; after "2": "✗ This entry does not exist / No plan, epic, decision, report or entry carries this id."
- **Why it is wrong:** doc/design/shared/decisions.adoc:182: "every client names the channel and ... the device, closes the decision if it is open, and drops what was typed into it". The person answers a settled question and is told that it never was. That the late answer is refused as not found, not as already answered, is the mock (see CR2-159).
- **Picture:** `u-answered-in-dialogue__80x24__en__dark__step-02.png`
- **Proposed change:** Close the open decision with "Q-007 was answered in the web app (iPad): Rebase onto main. Nothing was sent from here."
- **Old id:** TE-166
- **Evidence:** seen

### CR2-139 — After a message is sent nothing says that the reply is on its way

- **Dimension:** UX
- **Severity:** minor
- **Area:** Decisions and chat
- **Screen and state:** `slow-chat`, `slow-chat-ctrl-c`
- **How to reach it:** plan chat fix-relay, r, a question, an empty line, with a runtime that answers after 9 seconds; running-work
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "you  › Is the cursor safe?" and below it "  ›", which is the mark for one more line of the message. It stands unchanged for the whole 9 seconds; then the reply comes. Ctrl+C meanwhile prints "^C" and ends the chat with exit code 130, without a word on whether the message was sent.
- **Why it is wrong:** Plain reading: the prompt looks as if it waited for the person while the person waits for it. Someone types on, or presses Enter again, and that empty line meets the prompt that comes next, where Enter accepts a proposed change (28-chat.adoc:57, `Accept? [Enter]`). That Enter then accepts is concluded, not tried.
- **Picture:** `slow-chat__80x24__en__dark__step-04.png`
- **Proposed change:** Close the message when it is sent and say so in one line, for example "sent; replan is thinking", until the first line of the reply.
- **Old id:** none
- **Evidence:** seen

### CR2-140 — Menu entry Cancel… does not say it ends the epic

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `N22`
- **How to reach it:** plan fix-relay, e, a
- **Size, language, mode:** en
- **What a person sees:** x  Cancel… … Esc close
- **Why it is wrong:** 19-actions.adoc:72 decides 'End the epic…'. In a menu, Cancel is the usual word for closing the menu; German says 'Brich das Epic ab…'. The dots promise a question.
- **Picture:** `N22__80x24__en__dark.png`
- **Proposed change:** Use the decided text.
- **Old id:** none
- **Evidence:** seen

### CR2-141 — A refused drop ends the review and loses the reason

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `U034`
- **How to reach it:** epic findings relay-hardening, d, reason, control.review
- **Size, language, mode:** en, 80 and 120
- **What a person sees:** Why do you drop it?  › no longer true / ✗ The runtime refused: … (the program ends)
- **Why it is wrong:** 19-actions.adoc:411: after a refused act the item is asked again. Promote and edit do so in the same review ('The review act did not go through: …'); the drop throws the person out and the typed reason is gone. The refusal itself is a missing mock route.
- **Picture:** `U034__80x24__en__dark.png`
- **Proposed change:** Treat a refused drop like the other acts: say it, keep the reason, ask the item again.
- **Old id:** none
- **Evidence:** seen

### CR2-142 — epic archive shows no check and asks nothing

- **Dimension:** UX
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-archive`
- **How to reach it:** epic archive relay-legacy-epic, control.archive
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** ✗ The runtime refused: No route matched for POST …/archive
- **Why it is wrong:** 19-actions.adoc:177-198 prints what is checked and asks before archiving. The request was sent at once. Concluded, since the mock has no route and the later screen was not seen.
- **Picture:** `V-epic-archive__80x24__en__dark__good.png`
- **Proposed change:** Print the check and ask before the request goes out.
- **Old id:** none
- **Evidence:** concluded

### CR2-143 — Finishing a review does not say what happens to open items

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `D106`
- **How to reach it:** epic findings relay-hardening, f, control.review
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** 2 of 3 decided … Finish   y) yes   n) no
- **Why it is wrong:** Plain reading: F-0004 is still open. A person cannot tell whether yes leaves it open, takes its proposal or drops it; the text is no question either.
- **Picture:** `D106__80x24__en__dark.png`
- **Proposed change:** Ask 'Finish the review? 1 finding stays open.'
- **Old id:** none
- **Evidence:** seen

### CR2-144 — epic auto on does not say what it does or changed

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-auto`
- **How to reach it:** epic auto relay-hardening on, control.epic
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** ✓ Automatic for relay-hardening: on
- **Why it is wrong:** 19-actions.adoc:215-222 has sentences for what the switch does, what started, and for an epic that already starts its plans by itself, as this one does ('running · automatic'). In German the value stays 'on' while the menu says 'an'.
- **Picture:** `V-epic-auto__80x24__en__dark__good.png`
- **Proposed change:** Print the decided sentences.
- **Old id:** none
- **Evidence:** seen

### CR2-145 — epic instruct does not say whether the change is stored

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-instruct`
- **How to reach it:** epic instruct relay-hardening --plan relay-cursor-order --instruction split
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** relay-cursor-order: old against new / - Objective order the cursors across the nodes / + Objective split
- **Why it is wrong:** The output ends here. 19-actions.adoc:381 and 414 let a person accept, instruct again or discard a read-back. After the verb nobody knows whether the plan has changed, or how to take or refuse the proposal.
- **Picture:** `V-epic-instruct__80x24__en__dark__good.png`
- **Proposed change:** Ask 'Accept? [Enter] i) instruct again x) discard', or say in one line that nothing is stored yet and how to accept it.
- **Old id:** none
- **Evidence:** seen

### CR2-146 — After lesson release the lesson still waits for its release

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-lesson-release`
- **How to reach it:** lesson release --lesson les-0007
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Nothing was sent. File this text yourself on the tracker of plan-marshall; the lesson stays here and waits for its release.
- **Why it is wrong:** Plain reading: the person has just run the release command and reads that the release is still to come. Neither the tracker's address nor the step that ends the waiting is named.
- **Picture:** `V-lesson-release__80x24__en__dark__good.png`
- **Proposed change:** Print the tracker's address and say what ends the waiting, for example the command to run after filing.
- **Old id:** none
- **Evidence:** seen

### CR2-147 — No screen lists an epic's settings

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic`, `S24`
- **How to reach it:** epic --help; epic relay-hardening
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Eleven commands of epic, none of them for its settings
- **Why it is wrong:** Plain reading: The web app has Epic settings…; epic.md:575 records the wish as open and says the terminal only sets the values through its epic commands. A person who wants to know what applies to an epic has to try each command.
- **Picture:** `V-epic__80x24__en__dark__help.png`
- **Proposed change:** Add a list of the settings of an epic with value and origin, as config show does.
- **Old id:** OD-16
- **Evidence:** seen

### CR2-148 — Printed epic view cuts texts and a command

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic`
- **How to reach it:** epic relay-hardening
- **Size, language, mode:** 80, German worst
- **What a person sees:** Relay Hardeni… 70 d … epic findings relay-hardening / 11 plans and the epic's own tas… / epic findings relay-harden… / braucht d…
- **Why it is wrong:** 03-dialogues.adoc:308: nothing is cut that `?` cannot show, and a print has no `?`. The German command cannot be copied, the German count of needs in the head is lost, and a lone '…' stands after the age without meaning.
- **Picture:** `V-epic__80x24__de__light__tokens.png`
- **Proposed change:** Give the commands a line of their own at 80 columns and drop the empty '…'.
- **Old id:** none
- **Evidence:** seen

### CR2-149 — The printed epic head counts three needs and names none

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic`, `S24`
- **How to reach it:** epic relay-hardening; plan fix-relay, e
- **Size, language, mode:** all sizes printed; 80 full screen
- **What a person sees:** needs you: 3 / ! 3
- **Why it is wrong:** 19-actions.adoc:239-240 lists each need with its command. A person must guess that the 3 are the '3 new' findings further down; on the full screen at 80 the bare '! 3' says what it is only from 120 columns or in the help overlay. The other scenario lists 8 needs but has no count in the head.
- **Picture:** `V-epic__80x24__en__dark__good.png`
- **Proposed change:** List the needs below the head in every state and say what the number counts.
- **Old id:** TE-66
- **Evidence:** seen

### CR2-150 — Printed epic view leaves decided facts out

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic`, `U010`
- **How to reach it:** epic relay-hardening
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** running            relay-cursor-order / Landings       2 / relay-reconnect-backoff   #211
- **Why it is wrong:** 19-actions.adoc:229-277: no 'running since', no phase, state or age for a running, paused or waiting plan, no 'Common files allowed', no command beside the waiting plan. Two landings are counted and one is named.
- **Picture:** `V-epic__80x24__en__dark__good.png`
- **Proposed change:** Add the decided facts, or say where the second landing is.
- **Old id:** TE-92
- **Evidence:** seen

### CR2-151 — Option --all shows nothing more

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic`
- **How to reach it:** epic relay-hardening --all
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** --all   Show all details
- **Why it is wrong:** Plain reading: The print equals the one without the option line by line, although it also hides facts such as phase and age. A person expects more and cannot tell whether the option worked.
- **Picture:** `V-epic__80x24__en__dark__all.png`
- **Proposed change:** Let the option add the hidden details or remove it.
- **Old id:** none
- **Evidence:** seen

### CR2-152 — Token block lists 1.52 M of 3.86 M without a word

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic`
- **How to reach it:** epic relay-hardening --tokens, control.epic
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** plan relay-reconnect-backoff 1.40 M / the epic's own tasks 120 k / Tokens ≥ 3.86 M … 7 plans and the epic's own tasks
- **Why it is wrong:** Plain reading: The parts do not make the sum and nothing says that the other six plans are missing. Mock: it serves one plan only; the missing word is the client's. The heading 'Tokens' appears twice and once more as the name of the sum.
- **Picture:** `V-epic__80x24__en__dark__tokens.png`
- **Proposed change:** Name the plans not listed or not measured, and call the last line the sum.
- **Old id:** none
- **Evidence:** seen

### CR2-153 — Numbers restart per workstream, so 1) names two plans

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-decompose`, `V-epic-review`, `U024`, `U025`, `D093`
- **How to reach it:** epic review relay-hardening, control.decomposition
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** 1) relay-reconnect-backoff … 1) relay-auth-v2
- **Why it is wrong:** 18-starting.adoc:386-391 numbers the plans 1 to 4 through all workstreams; here a typed 1 would be ambiguous.
- **Picture:** `U024__80x24__en__dark.png`
- **Proposed change:** Number the plans through.
- **Old id:** none
- **Evidence:** seen

### CR2-154 — Prompt mark is printed twice

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-watches`, `U037`, `U038`, `D105`, `D106`
- **How to reach it:** epic findings relay-hardening, k, r or f
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** y) yes   n) no  ›   ›
- **Why it is wrong:** 03-dialogues.adoc:26 has one mark at the end of the prompt line; every other prompt has one.
- **Picture:** `U037__80x24__en__dark.png`
- **Proposed change:** Print the mark once.
- **Old id:** none
- **Evidence:** seen

### CR2-155 — Accepting the remaining items does not show their proposals

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `U037`
- **How to reach it:** epic findings relay-hardening, r, control.review
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** F-0004  Reconnect loses the last event / Take the proposal for this item?
- **Why it is wrong:** 19-actions.adoc:401 lists each item with its proposal. With one item it still stands above; with several a person would agree to proposals out of sight.
- **Picture:** `U037__80x24__en__dark.png`
- **Proposed change:** Print the proposal beside each item.
- **Old id:** none
- **Evidence:** seen

### CR2-156 — Keep asks a bare choice without its item or a default

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `D105`
- **How to reach it:** epic findings relay-hardening, k (de h), control.review
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** 1) as a finding  2) to the watches  ›   ›
- **Why it is wrong:** 19-actions.adoc:388,412: 'Keep F-0004', the preselected answer marked with ←, and the way back. None is there; the gap between the answers is also narrower than elsewhere.
- **Picture:** `D105__80x24__en__dark.png`
- **Proposed change:** Name the item, mark the default and offer the way back.
- **Old id:** none
- **Evidence:** seen

### CR2-157 — Chat on a finding opens on the whole epic without asking

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `D107`
- **How to reach it:** epic findings relay-hardening, h, control.review
- **Size, language, mode:** en, 80 and 120
- **What a person sees:** Chat · relay-hardening · with decompose · the whole epic
- **Why it is wrong:** 19-actions.adoc:418 asks '1) this item 2) the whole register' first. A person who chats from F-0004 is not told that the role does not start from that finding.
- **Picture:** `D107__80x24__en__dark.png`
- **Proposed change:** Ask for the scope, this item first.
- **Old id:** none
- **Evidence:** seen

### CR2-158 — recipe run with a wrong name answers with an internal name

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-recipe-run`
- **How to reach it:** recipe run nope --project pm-mcp-clients
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** choose:nope: This act is not possible now / choose:nope: Diese Aktion ist gerade nicht möglich
- **Why it is wrong:** Plain reading: 'choose:nope' is no word a person knows, and 'now' suggests trying later. Neither the unknown recipe nor the existing ones are named.
- **Picture:** `V-recipe-run__80x24__en__dark__wrong.png`
- **Proposed change:** Say that the recipe nope does not exist and list the recipes.
- **Old id:** none
- **Evidence:** seen

### CR2-159 — Unknown or closed items get a refusal that names nothing

- **Dimension:** UX
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `S46`, `D138`, `D139`, `D151`, `V-epic`, `V-epic-next`, `V-epic-findings`, `V-epic-watches`, `V-epic-cancel`, `V-epic-add`, `V-reports-read`, `V-reports-open` and 1 more (named in coverage.md)
- **How to reach it:** answer Q-999 1; answer Q-007 2; plan resolve fix-relay H-1001 --act retry
- **Size, language, mode:** all three
- **What a person sees:** "✗ This entry does not exist" / "No plan, epic, decision, report or entry carries this id." / "→ Check the id or pick the entry from the list again."; for a hold: "The named device, credential or other item is unknown."
- **Why it is wrong:** plain reading: neither the id, nor the kind, nor the command of "the list" is named, while N37 has the better text. For a hold only devices and credentials are mentioned. mock: that Q-007 is answered with not-found instead of already_answered (terminal-client/04-console.adoc:157, :180) is the mock's.
- **Picture:** `D151__80x24__en__dark.png`
- **Proposed change:** Name the id, the kind asked for and the listing verb, as N37 does.
- **Old id:** TE-147
- **Evidence:** seen

### CR2-160 — One plan status has two words

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `S24`, `N22`, `V-epic`
- **How to reach it:** plan fix-relay, e; epic relay-hardening
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** ‖ paused / paused by you; ✓ geliefert … 1 ausgeliefert; ‖ pausiert … 1 angehalten
- **Why it is wrong:** shared/epic-view.adoc:133-134 gives one text per status. In German the row and the line above it use different words for the same plan on one screen; the shipped row also carries a title there and an id in the print.
- **Picture:** `S24__80x24__de__light.png`
- **Proposed change:** Use the one decided word for a status in rows, counts and print.
- **Old id:** none
- **Evidence:** seen

### CR2-161 — Four acts the use cases promise have no way in the terminal

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-epic-review`, `V-epic-next`, `V-config-roles`, `V-plan-resolve`
- **How to reach it:** epic review relay-hardening; the help of epic next, config roles and plan resolve
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** No act that drops a plan from a decomposition; `epic next --raise-scope` raises by one, no option sets a number; `config roles` has no escalation; `plan resolve` names no act for changed git metadata.
- **Why it is wrong:** Plain reading: UC-STA-6, UC-CTL-2, UC-ONB-6 and UC-CTL-4 promise them. Read from the screens and the help, not tried otherwise.
- **Picture:** `V-epic-next__80x24__en__dark__help.png`
- **Proposed change:** Name the way for each, or take the act out of the use case for the terminal.
- **Old id:** none
- **Evidence:** seen

### CR2-162 — `--pilot` was given and the line still says no

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-project-add`
- **How to reach it:** project add /git/new-service --pilot
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Run plans in this project (this version runs plans only in pilot projects): no"
- **Why it is wrong:** 01-commands.adoc:260: a choice is answered from the arguments. The step is passed without a question, as it should be, but its line contradicts the option just typed. That the project was added without the pilot mode is not shown.
- **Picture:** `V-project-add__80x24__en__dark__pilot.png`
- **Proposed change:** Show the value the option gave.
- **Old id:** none
- **Evidence:** concluded, reproduced twice; lowered from major at the second look: the line 'no' contradicts the option just typed and makes the person check again, but the captures do not show that the project was added without the pilot mode.

### CR2-163 — Accept-edit does not say what accepting does

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-accept-edit-plan`, `V-accept-edit-epic`, `V-accept-edit-workspace`, `V-accept-edit-lesson`, `V-accept-edit-enrolment`
- **How to reach it:** accept-edit …, fully-onboarded
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "The current file differs from the recorded digest: the current file differs from the recorded sidecar / Confirm edit acceptance? [y/N] ›"
- **Why it is wrong:** One fact is said twice, the second time with the store's own word; nothing says that the held work goes on or that the old content cannot be brought back (02-operator-channel.adoc, Integrity Hold: no diff, no restore). The [y/N] form is used nowhere else; 03-dialogues.adoc:31 names keys and labels.
- **Picture:** `V-accept-edit-plan__80x24__en__dark__good.png`
- **Proposed change:** Say what goes on after accepting and that the earlier content is not kept, and ask with "y) yes   n) no   ?".
- **Old id:** none
- **Evidence:** seen

### CR2-164 — `project release --force` is offered against the design

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-project-release`
- **How to reach it:** project release --help
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "--force  Force release even if short landings are pending"
- **Why it is wrong:** project-explorer.adoc:134 and 17-projects.adoc:330: a release waits for a short landing and is refused when it does not land; nothing overrides that.
- **Picture:** `V-project-release__80x24__en__dark__help.png`
- **Proposed change:** Remove the option, or decide it in the design.
- **Old id:** none
- **Evidence:** seen

### CR2-165 — Unenrolling is offered while the project still runs work

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-project-unenrol`
- **How to reach it:** project unenrol pm-mcp-clients, fully-onboarded (3 plans, 1 epic run)
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Unenrol the project? y) yes   n) no, keep it   ?   ›"
- **Why it is wrong:** 17-projects.adoc:335-339 refuses at once and lists the running plans with the command that ends each. Whether the runtime refuses after `y` was not captured.
- **Picture:** `V-project-unenrol__80x24__en__dark__good.png`
- **Proposed change:** Refuse before the question, with the list of running work and the way out.
- **Old id:** none
- **Evidence:** seen

### CR2-166 — The accept-edit table breaks at 80 and at 120 columns

- **Dimension:** UX
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-accept-edit-plan`, `V-accept-edit-epic`, `V-accept-edit-workspace`, `V-accept-edit-lesson`, `V-accept-edit-enrolment`
- **How to reach it:** accept-edit plan|epic|workspace|lesson|enrolment, fully-onboarded
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** at 80 "Current" stands under "Metric" and "1,512 bytes" under "Size:"; at 120 the second SHA-256 breaks after 40 digits and goes on under the label
- **Why it is wrong:** The screen exists only to compare recorded with current (02-operator-channel.adoc, Accept-Edit), and the table needs about 144 columns; the current values lose their column. 03-dialogues.adoc:308 fits printed output to 80.
- **Picture:** `V-accept-edit-plan__80x24__en__dark__good.png`
- **Proposed change:** Print recorded and current as two labelled lines below each other, for the size and for the SHA-256.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: all values are there and the sentence below says that the file differs; at 80 columns the two digests even stand whole, one near the other.

### CR2-167 — German byte sizes use the English thousands comma

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-accept-edit-plan`, `V-accept-edit-epic`, `V-accept-edit-workspace`, `V-accept-edit-lesson`
- **How to reach it:** accept-edit plan … in German
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** "1,248 Bytes", "1,512 Bytes"
- **Why it is wrong:** Plain reading: in German this is about one byte; the comma is the decimal sign (shared/texts-and-languages.adoc:349).
- **Picture:** `V-accept-edit-plan__80x24__de__light__good.png`
- **Proposed change:** Format the numbers in the interface language ("1.248 Bytes").
- **Old id:** TE-251 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-168 — The explorer's header lacks the counts

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-projects`, `S25`, `S26`, `N23`, `N24`, `N25`, `N26`, `U014`, `U016`, `D074`, `D075`
- **How to reach it:** projects
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "plan-marshall  Projects" and nothing at the right end
- **Why it is wrong:** 17-projects.adoc:48 and 15-overview.adoc:50: the counts "!18 ▶3 ‖2" stand at the right end on every level.
- **Picture:** `S25__80x24__en__dark.png`
- **Proposed change:** Draw the counts in the explorer's header as in the other views.
- **Old id:** AD-06
- **Evidence:** seen

### CR2-169 — The printed list says "by name" and is not

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-projects`
- **How to reach it:** projects --list, running-work
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "All projects (by name)", then pm-mcp-clients, plan-marshall, pm-mcp-core
- **Why it is wrong:** Plain reading; the explorer sorts the same three by name.
- **Picture:** `V-projects__80x24__en__dark__list.png`
- **Proposed change:** Sort the printed list by name.
- **Old id:** TE-93
- **Evidence:** seen

### CR2-170 — `accept-edit entry` does not exist

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-accept-edit`
- **How to reach it:** accept-edit --help
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "plan, epic, workspace, lesson, enrolment"
- **Why it is wrong:** 02-operator-channel.adoc:98 lists `entry <entry_id>` as well. A person whose pending entry was edited finds no verb for it; the way over `workspace pending/<entry_id>/entry.json` is not named in the help.
- **Picture:** `V-accept-edit__80x24__en__dark__help.png`
- **Proposed change:** Add the verb, or name the workspace path in the help.
- **Old id:** none
- **Evidence:** seen

### CR2-171 — At 80 columns the last activity of a project is cut away

- **Dimension:** UX
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-projects.explorer`, `M-projects-and-start-projects.ready`, `M-projects-and-start-projects.attention`, `M-projects-and-start-projects.being-added`, `M-projects-and-start-projects.unenrolled`
- **How to reach it:** projects at 80 columns
- **Size, language, mode:** 80, en and de
- **What a person sees:** "· 2…", "· vor …"
- **Why it is wrong:** Plain reading: A cut figure says nothing; without the technical key the row fits.
- **Picture:** `M-projects-and-start-projects.explorer__80x24__en__dark.png`
- **Proposed change:** Drop the whole fact instead of showing its first cell.
- **Old id:** none
- **Evidence:** seen

### CR2-172 — A long project name pushes its state off the row unmarked

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `x-long-names-80`
- **How to reach it:** projects; running-work explorer.long-id
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "plan-marshall-observability-and-operator-channel-residue-service needs you: 2" and nothing after it
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:541-543: a truncated cell ends in "…". Whether the project is ready, and its plans and epics, is gone without a sign; at 120 the row leaves the columns. (CR2-078 is the missing column for all names.)
- **Picture:** `x-long-names-80__80x24__en__dark__step-00.png`
- **Proposed change:** Shorten the name, not the state, and mark the cut with ….
- **Old id:** none
- **Evidence:** seen

### CR2-173 — A project whose readiness is not served is called ready

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `V-projects`, `S25`, `N23`, `N24`, `N25`, `M-running-work-identity.marks-chosen`
- **How to reach it:** projects, running-work
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "plan-marshall needs you: 1 · ready · 0 plans · 1 epic"
- **Why it is wrong:** The mock serves that the setup needs the operator, and the overview asks "Set up" for the same project; it does not serve the readiness itself. project-explorer.adoc:67 has the word `setup open`. The menu then offers "Add an epic" first and no "Continue the setup" (17-projects.adoc:81). With a complete record the explorer shows the state rightly.
- **Picture:** `N25__80x24__en__dark.png`
- **Proposed change:** Show "setup open" while the setup waits, and lead the menu with Continue the setup.
- **Old id:** TE-67
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the row says that something needs the person, and with complete data the state is right; at worst Add a plan is offered too early.

### CR2-174 — Project rows show the technical key of a setup need

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `U014`, `D074`, `D075`, `M-projects-and-start-projects.explorer`, `M-projects-and-start-projects.ready`, `M-projects-and-start-projects.attention`, `M-projects-and-start-projects.being-added`, `M-projects-and-start-projects.unenrolled`, `M-projects-and-start-start.refused`
- **How to reach it:** projects, projects-and-start
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "setup needs: credential sonar"; German "Einrichtung braucht: decision"
- **Why it is wrong:** 17-projects.adoc:64 and project-explorer.adoc:70: what the setup needs is never a technical key on the row; the reason is "setup". German shows the English key. (The mock calls pm-mcp-clients ready and gives a setup need: mock.)
- **Picture:** `D074__80x24__de__light.png`
- **Proposed change:** Show "setup open" and name the need where the setup opens.
- **Old id:** none
- **Evidence:** seen

### CR2-175 — The filter lists the same project twice

- **Dimension:** UX
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `D075`
- **How to reach it:** projects, /plan-marshall, projects-and-start projects.attention
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** two identical rows "plan-marshall needs you: 1 · setup needs: credential sonar · 2 months ago"
- **Why it is wrong:** 17-projects.adoc:117: with a filter the groups become one list of matches.
- **Picture:** `D075__80x24__en__dark.png`
- **Proposed change:** List each matching project once.
- **Old id:** TE-80
- **Evidence:** seen

### CR2-176 — The empty explorer names a key text that is not there

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-projects.empty`
- **How to reach it:** projects without a project
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Mit + add legst du eines an." above "+ füge hinzu"; "+ add a project starts one"; "Enter actions" and "* favourite" stay
- **Why it is wrong:** Plain reading: The German sentence names a key text the footer does not have; the English one reads as if the plus were part of the sentence; several keys have nothing to work on.
- **Picture:** `M-projects-and-start-projects.empty__80x24__de__light.png`
- **Proposed change:** Write the key as in the footer and offer only keys that work.
- **Old id:** TE-68 (fixed; named because it is the same place), TE-95
- **Evidence:** seen

### CR2-177 — The printed project list uses other project names than the view

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-projects.explorer`, `M-projects-and-start-projects.attention`, `M-projects-and-start-projects.being-added`, `M-projects-and-start-projects.unenrolled`
- **How to reach it:** projects on TERM=dumb
- **Size, language, mode:** 80x24 en TERM=dumb
- **What a person sees:** "★ plan-marshall/pm-mcp-clients" and "de.cuioss:cui-http"; the view says "pm-mcp-clients" and "cui-http"
- **Why it is wrong:** doc/design/shared/project-explorer.adoc:61: the display name, and the id after it where it differs.
- **Picture:** `M-projects-and-start-projects.explorer__80x24__en__dark__term-dumb.png`
- **Proposed change:** Print the display name first, the id after it.
- **Old id:** none
- **Evidence:** seen

### CR2-178 — Setup of an enrolled project does not ask what to change

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `D079`
- **How to reach it:** project setup pm-mcp-clients, projects-and-start
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "[2/10] Identity · The project's name … Record this choice? [Enter]"
- **Why it is wrong:** 17-projects.adoc:304-307: the later run asks "What do you want to change?" with ten choices, release and unenrol among them. The person finds only the identity step. It can be left without a change, and a step can be named (`project setup <id> team`). The mock answers every project with the identity step, so the client may not be the one that leaves the choice out.
- **Picture:** `D079__80x24__en__dark.png`
- **Proposed change:** Open the numbered choice of what to change for an enrolled project.
- **Old id:** none
- **Evidence:** concluded, reproduced twice; lowered from major at the second look: the person starts at the project's name instead of a choice, but can leave without a change, name the step ("project setup <id> team") or use project release.

### CR2-179 — Editing the title shows it as empty

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `D083`
- **How to reach it:** plan add --description fix, Enter, e
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Title  [fix] ← from the description … Title  [] ← from the description  ›
- **Why it is wrong:** Plain reading: Two lines of one screen contradict each other. A person cannot tell whether Enter keeps 'fix' or leaves the plan without a title.
- **Picture:** `D083__80x24__en__dark.png`
- **Proposed change:** Show the current title in the brackets.
- **Old id:** none
- **Evidence:** seen

### CR2-180 — Ready step leaves out what the plan starts from

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `D096`, `D088`
- **How to reach it:** recipe run lesson-cleanup, Enter; plan add, c, Enter, Enter
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** [2/2] Ready · The plan starts from / Id     [recipe-lesson-cleanup-…]
- **Why it is wrong:** 18-starting.adoc:470-472 names the recipe, its parameters and a title. Here nothing follows 'starts from'; with local changes the id is '← from the title' while no title is shown. A person confirms a start without reading what starts.
- **Picture:** `D096__80x24__en__dark.png`
- **Proposed change:** Name the recipe with its parameters, and the title, before asking.
- **Old id:** none
- **Evidence:** seen

### CR2-181 — A recipe that cannot run still offers to go on

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `D095`
- **How to reach it:** recipe run no-modules, start.recipe
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** 1) modules   ✗ none the recipe can work on / Go on? [Enter]   change: 1-1   ?
- **Why it is wrong:** 18-starting.adoc:500: it says 'the recipe cannot run' and leaves only back and leave. Here Enter is offered and a change of a parameter without options.
- **Picture:** `D095__80x24__en__dark.png`
- **Proposed change:** Say that the recipe cannot run and offer only the way back and out.
- **Old id:** none
- **Evidence:** seen

### CR2-182 — The ready lines show another id than the plan gets

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `D147`, `s-c8-ready-id`
- **How to reach it:** plan add --description fix --id Not_An_Id --no-input
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Id     [fix] ← from the title … Not_An_Id has started
- **Why it is wrong:** Plain reading: The same happens when the start asks, and the person confirms a wrong id. Two ids for one plan on one screen: the lines read back an id the person did not give. The id is also not refused although its form is not allowed; that the mock accepts it is a limit of the mock.
- **Picture:** `D147__80x24__en__dark.png`
- **Proposed change:** Show the given id in the ready step and refuse one of a wrong form before the start.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the plan gets the id the person typed and the last line names it; with --no-input nobody decides anything on the wrong line. On `main` since: settled by #980: the ready step shows the id that was typed, `[Not_An_Id]`, without "from the title"; the mock still accepts an id of a wrong form

### CR2-183 — A recipe that asks for a request does not say so

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.recipe`
- **How to reach it:** recipe run
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** the row "audit" without "takes a request"
- **Why it is wrong:** doc/design/terminal-client/18-starting.adoc:455-465 adds "takes a request"; the mock serves it for audit.
- **Picture:** `M-projects-and-start-start.recipe__120x40__en__dark.png`
- **Proposed change:** Add the words to the row.
- **Old id:** none
- **Evidence:** seen

### CR2-184 — An epic that could not be adopted is offered without a hint

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.epic-adopt`
- **How to reach it:** epic add --project pm-mcp-clients
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "adopt storage-migration"
- **Why it is wrong:** Plain reading: The mock serves the failed adoption of storage-migration (ledger not readable, permission denied) with this state; nothing on the screen says so.
- **Picture:** `M-projects-and-start-start.epic-adopt__120x40__en__dark.png`
- **Proposed change:** Mark the entry with its last failure.
- **Old id:** none
- **Evidence:** seen

### CR2-185 — A claimed lesson does not say which plan claims it

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.lesson`
- **How to reach it:** plan add --entry ent-3f9a2c41, start.lesson
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "claimed by another plan"
- **Why it is wrong:** The mock serves the plan cache-rewrite; doc/design/terminal-client/18-starting.adoc:203-234 writes "claimed by plan relay-backoff meanwhile" and offers another lesson.
- **Picture:** `M-projects-and-start-start.lesson__80x24__en__dark.png`
- **Proposed change:** Name the plan and offer another lesson.
- **Old id:** none
- **Evidence:** seen

### CR2-186 — A rate limit is given as a raw number of seconds

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.rate-limited`
- **How to reach it:** plan add --entry ent-3f9a2c41, start.rate-limited
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "(resets at 1792507200)", zone "MESZ" in the English text
- **Why it is wrong:** Plain reading: the same time stands there twice, once unreadable; the English text carries a German zone name.
- **Picture:** `M-projects-and-start-start.rate-limited__80x24__en__dark.png`
- **Proposed change:** Drop the number and write the zone in the language of the screen.
- **Old id:** TE-261
- **Evidence:** seen

### CR2-187 — A refused start names no command for the way on

- **Dimension:** UX
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.refused`
- **How to reach it:** plan add on a project that is not ready
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "→ Continue the project's onboarding"
- **Why it is wrong:** doc/design/terminal-client/18-starting.adoc:47-60 prints "→ project setup plan-marshall".
- **Picture:** `M-projects-and-start-start.refused__80x24__en__dark.png`
- **Proposed change:** Print the command with the project id.
- **Old id:** none
- **Evidence:** seen

### CR2-188 — A lesson claimed meanwhile offers no other lesson

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.lesson`
- **How to reach it:** plan add, l) Lesson, a lesson another plan claimed meanwhile (projects-and-start start.lesson)
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** ✗  Lesson   Wire the cache with an ETag   failed / claimed by another plan / t) try again   r) remove it  ›
- **Why it is wrong:** terminal-client/18-starting.adoc:233: the lesson is not added, and "choose another" is the choice again, with the cause; "back" leaves it. Trying the claimed lesson again cannot help.
- **Picture:** `M-projects-and-start-start.lesson__80x24__en__dark.png`
- **Proposed change:** Show the list of unclaimed lessons again with the cause above it, and name the key that leaves it.
- **Old id:** TE-161
- **Evidence:** seen

### CR2-189 — Source keys do not count lessons and changed files

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `S35`, `N61`, `U021`, `M-projects-and-start-sources.git`, `M-projects-and-start-sources.lessons`, `M-projects-and-start-start.sources`, `M-projects-and-start-start.pull-request`, `M-projects-and-start-start.pull-request-not-open`, `M-projects-and-start-start.pull-request-flagged`, `M-projects-and-start-start.local-changes-captured`, `M-projects-and-start-start.chat`, `M-projects-and-start-start.entry-continue` and 1 more (named in coverage.md)
- **How to reach it:** plan add --project pm-mcp-clients
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** l) Lesson   c) Local changes
- **Why it is wrong:** 18-starting.adoc:69 shows 'Lesson (2)' and 'Local changes (4 files)', so a person knows before choosing whether there is something to add.
- **Picture:** `S35__80x24__en__dark.png`
- **Proposed change:** Add the counts.
- **Old id:** none
- **Evidence:** seen

### CR2-190 — Removing a source asks for a number the list does not show

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `U018`
- **How to reach it:** plan add --entry ent-3f9a2c41, x, start.follow-up
- **Size, language, mode:** en, 80 and 120
- **What a person sees:** ✓  Description   Add the Codeberg issue provider … / Which source? 1-1  ›
- **Why it is wrong:** Plain reading: the rows carry no numbers, so with several sources a person has to count; no way back is named.
- **Picture:** `U018__80x24__en__dark.png`
- **Proposed change:** Number the sources in this question and name the way back.
- **Old id:** none
- **Evidence:** seen

### CR2-191 — Issue and pull request rows lack number and address

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `U022`, `U026`, `D084`, `D085`, `D086`
- **How to reach it:** plan add --issue <url>; p, 214
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** ✓  Issue   Issue comments API   stored / ✓  Pull request   Add the Codeberg provider   stored
- **Why it is wrong:** 18-starting.adoc:92-93,188 shows the address, the title and whether it is open. A person cannot check that the right issue of the right repository was taken; '214' appears nowhere in the row.
- **Picture:** `U022__80x24__en__dark.png`
- **Proposed change:** Show number or address, title and state in the row.
- **Old id:** none
- **Evidence:** seen

### CR2-192 — After an issue or a lesson no second one is offered

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `U022`, `U027`
- **How to reach it:** plan add --issue <url>; l, 1
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** d) Description   f) Documents   h) Chat   Enter) Continue
- **Why it is wrong:** 18-starting.adoc:112: only c and p go away; Issue and Lesson stay. A plan from two issues cannot be started here. The mock may send too few acts.
- **Picture:** `U022__80x24__en__dark.png`
- **Proposed change:** Keep i and l after an issue or a lesson.
- **Old id:** none
- **Evidence:** concluded

### CR2-193 — The choice of an epic shows "?" twice and no question

- **Dimension:** UX
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.epic-adopt`, `M-projects-and-start-start.recipe`
- **How to reach it:** epic add; recipe run
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** a line "?" above "?  ›"; "The recipe" above "?  ›"
- **Why it is wrong:** doc/design/terminal-client/18-starting.adoc:331-376 has one prompt and :455-465 asks "Which recipe?   project pm-mcp-clients"; neither prompt here says that a number is expected or how to leave, and the head lacks the project.
- **Picture:** `M-projects-and-start-start.epic-adopt__120x40__en__dark.png`
- **Proposed change:** Ask one question and name the numbers and the leave key in the prompt.
- **Old id:** none
- **Evidence:** seen

### CR2-194 — Sources of a start are hard to tell from their remarks

- **Dimension:** UX
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.unscreened`
- **How to reach it:** plan add --entry ent-3f9a2c41, start.unscreened
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** source lines and cause lines start at the same edge
- **Why it is wrong:** Which cause belongs to which source has to be worked out; doc/design/terminal-client/18-starting.adoc:139-163 draws the cause beneath its source.
- **Picture:** `M-projects-and-start-start.unscreened__120x40__en__dark.png`
- **Proposed change:** Indent the causes below their source.
- **Old id:** none
- **Evidence:** seen

### CR2-195 — A failed source hides the other sources and the step

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.documents`, `M-projects-and-start-start.issue-failed`, `M-projects-and-start-start.lesson`, `M-projects-and-start-start.rate-limited`, `s-i8-retry`
- **How to reach it:** plan add --project pm-mcp-clients --entry ent-3f9a2c41
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "✗  Documents   doc/secret.key   failed / not readable / t) try again   r) remove it" and nothing else
- **Why it is wrong:** In start.documents the entry holds five sources, two of them failed; in the other three rows further failed, flagged or stored sources are not mentioned either. doc/design/terminal-client/18-starting.adoc:62-106 keeps the step line and the list of sources above the question. The person must decide without knowing which start this is, what else is in it and how many failures follow; there is no `?` and no key to leave. In the walk three questions follow one another, and none says that another one comes.
- **Picture:** `M-projects-and-start-start.documents__80x24__en__dark.png`
- **Proposed change:** Print the step line and all sources, mark the one asked about, and offer ? and leave.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person can still answer the prompt rightly, but does not see that three sources are safe and another failed one follows.

### CR2-196 — Start prompts are printed twice

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `N62`, `D083`, `D088`, `D091`, `D096`, `U023`, `D095`, `V-recipe-run`, `V-epic-add`, `M-onboarding-wait.choose`, `M-onboarding-wait.moved`, `M-onboarding-wait.cancelled` and 1 more (named in coverage.md)
- **How to reach it:** plan add --description fix, Enter; recipe run
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Start the plan? [Enter]   e) edit   ?  /  Start the plan? [Enter]   e) edit   ?  ›
- **Why it is wrong:** 03-dialogues.adoc:26 has one prompt line. The same question stands twice; with recipes the second one drops 'Go on? [Enter]' and keeps only 'change: 1-1'.
- **Picture:** `N62__80x24__en__dark.png`
- **Proposed change:** Print the question once, as the prompt.
- **Old id:** none
- **Evidence:** seen

### CR2-197 — The reason for missing keys speaks of another plan

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `U022`, `U026`, `U027`, `U028`, `D084`, `D086`, `D088`
- **How to reach it:** plan add with an issue, a lesson or a pull request
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** a plan that lands local changes takes only descriptions and documents besides
- **Why it is wrong:** Plain reading: The plan on screen has a pull request (or an issue) and lands no local changes. The sentence does not name the key it explains, and with a pull request the sentence that would explain the missing i and l is absent.
- **Picture:** `U026__80x24__en__dark.png`
- **Proposed change:** Say which kinds are no longer offered and why, about the source that is there.
- **Old id:** none
- **Evidence:** seen

### CR2-198 — Own local changes are marked untrusted

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `U028`, `D088`
- **How to reach it:** plan add, c, Enter
- **Size, language, mode:** en, 80 and 120
- **What a person sees:** ✓  Local changes   2 files changed   stored / 2 changed files · untrusted
- **Why it is wrong:** shared/starting-work.adoc:55: the operator's own sources never show a mark. The count also stands twice, and the lines changed and 'captured when the plan starts' (18-starting.adoc:249) are missing. The mark may come from the mock.
- **Picture:** `U028__80x24__en__dark.png`
- **Proposed change:** Drop the mark for own changes, give files and lines once, and say when they are captured.
- **Old id:** none
- **Evidence:** concluded

### CR2-199 — A follow-up does not say what it follows

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.follow-up`
- **How to reach it:** plan add --entry ent-3f9a2c41, start.follow-up
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** the description as stored source and the usual keys, nothing else
- **Why it is wrong:** Plain reading: The mock serves that the plan follows codeberg-issues, cancelled: replaced by relay-v2; the screen is the same as for any new plan.
- **Picture:** `M-projects-and-start-start.follow-up__80x24__en__dark.png`
- **Proposed change:** Name the ended plan and its outcome in the head.
- **Old id:** none
- **Evidence:** seen

### CR2-200 — The landing is named by its wire key

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.local-changes`
- **How to reach it:** plan add, start.local-changes
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "landing.files"
- **Why it is wrong:** doc/design/terminal-client/18-starting.adoc:273 names the landing in words ("Files only, which commits nothing") with the setting; the person does not learn here which setting to change.
- **Picture:** `M-projects-and-start-start.local-changes__80x24__en__dark.png`
- **Proposed change:** Use the name of the landing and the setting.
- **Old id:** none
- **Evidence:** seen

### CR2-201 — A pull request is explained as local changes

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.unscreened`
- **How to reach it:** plan add --entry ent-3f9a2c41, start.unscreened
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "a plan that lands local changes takes only descriptions and documents besides"
- **Why it is wrong:** The source is a pull request; doc/design/terminal-client/18-starting.adoc:194 has its own sentence, "A plan that adopts a pull request starts from it alone". The person looks for local changes that are not there.
- **Picture:** `M-projects-and-start-start.unscreened__80x24__en__dark.png`
- **Proposed change:** Print the sentence of the source that is present.
- **Old id:** none
- **Evidence:** seen

### CR2-202 — German names the enrolment of a project with four words

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `D081`, `V-project-unenrol`, `V-epic-add`, `V-plan-add`, `V-project-favourite`, `D118`, `D124`, `D125`, `N30`, `D080`, `D043`
- **How to reach it:** project unenrol; plan add; cleanup
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `legacy-portal austragen?`, two lines below `Hebe die Registrierung des Projekts auf?`; elsewhere `Das Projekt ist nicht eingetragen`, `1 nicht mehr registriertes Projekt`
- **Why it is wrong:** plain reading; doc/design/shared/texts-and-languages.adoc:100: an act carries the same label in every view
- **Picture:** `D081__80x24__de__dark.png`
- **Proposed change:** Use eintragen, eingetragen and austragen everywhere, also in the final question.
- **Old id:** none
- **Evidence:** seen

### CR2-203 — Key E does nothing in project list and system view

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `k-explorer-cap-e`, `k-system-cap-e`, `k-explorer-help`, `k-system-help`
- **How to reach it:** projects, E (project plan-marshall selected); plans, S, E
- **Size, language, mode:** 80x24 en
- **What a person sees:** The help box of both says "E ended work". The key changes nothing and no line says why. From the overview, a plan, an epic and the reports the same key opens "Ended work · pm-mcp-clients".
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:297 (E from every level). plan-marshall has no ended work in the mock, so an empty list would be right; the system view has no project selected. In both cases the person cannot tell an empty list from a dead key.
- **Picture:** `N23__80x24__en__dark.png`
- **Proposed change:** Open the level and say that nothing has ended yet; leave E out of the box where no project is known.
- **Old id:** AD-85
- **Evidence:** seen

### CR2-204 — A pasted description shows only its first line as stored

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Projects and starting work
- **Screen and state:** `x-paste`
- **How to reach it:** plan add --project pm-mcp-clients, d, paste three lines, Enter, Enter; projects-and-start
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "✓  Description   first line   stored" for three pasted lines
- **Why it is wrong:** doc/design/terminal-client/18-starting.adoc:97 shows a shortened text in quotes with "…". Here nothing says that there is more, so the person cannot tell whether lines 2 and 3 were taken (whether they were is not visible).
- **Picture:** `x-paste__80x24__en__dark__step-04.png`
- **Proposed change:** Mark the shortened text with … and say how many lines it has.
- **Old id:** none
- **Evidence:** seen

### CR2-205 — At "Record this choice?" the key 1 is taken like Enter and records

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D046`, `D048`, `s-number-roles`
- **How to reach it:** fully-onboarded: config roles, then e, 1; config harnesses, then y, 1
- **Size, language, mode:** all sizes, both languages, NO_COLOR
- **What a person sees:** `e is not offered here: b, v, Enter, q, ?`, then at the same prompt `1` gives `✓ roles.assigned   31   machine` and `✓ roles run again`; in harnesses `Record this choice? [Enter]   b) Back   q) leave   ?  › 1` gives `✓ harness.default   claude   machine`
- **Why it is wrong:** 03-dialogues.adoc:53 "An input the state does not offer is answered with one line ... and the same prompt; nothing is sent." The letter `e` and a `9` follow the rule, `1` does not. The person types 1 to pick the first role or harness and reads two check marks; what was recorded is the choice as it stood.
- **Picture:** `D048__80x24__en__dark.png`
- **Proposed change:** Answer `1` with the line of offered keys where no option carries that number.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: 1 does what Enter does and records the choice the prompt shows; the person saves a moment earlier than meant, but no other value.

### CR2-206 — `config credentials --store file` asks Yes to a sentence about GitHub

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-credentials`
- **How to reach it:** config credentials --store file
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Checking the providers that use github` / `Current: os` / `- GitHub · ready yes` / `y) Yes   q) leave   ?`
- **Why it is wrong:** 07-transcripts-steps-4-7.adoc:245-265 (the move of the store names from, to and what moves). There is no question, the chosen store `file` is not named and there is no No; the person cannot know what Yes does to the stored tokens. The mock chooses this state; that the chosen option is passed over in silence is the client's text. The mock leads to this state itself, so it does not show what a person meets with the runtime.
- **Picture:** `V-config-credentials__80x24__en__dark__set.png`
- **Proposed change:** Name the store that was asked for, say what moves, and ask one question with yes and no.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the screen neither names the file store nor asks a question, but the mock sends the client there, so it does not prove what a person meets with a real runtime.

### CR2-207 — `credentials verify` asks for a yes without a question

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-credentials-verify`
- **How to reach it:** credentials verify github, onboarding settings.choose
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Checking the providers that use github / Current: os / Providers / - GitHub · ready yes / y) Yes   q) leave   ?  ›"; German "Aktuell: os", "bereit ja", "j) Ja"
- **Why it is wrong:** The screen says it is checking and that GitHub is ready, then waits for a yes and never says to what. 03-dialogues.adoc:229: a consent names the action, where, what it runs and what it never does; 08-transcripts-later.adoc:262-268 shows the checks with their results.
- **Picture:** `V-credentials-verify__80x24__en__dark__good.png`
- **Proposed change:** Title the prompt with the question (check the providers with their tokens?) and list what is called; print the checks after it.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person asked for exactly this check, so y does what they want; the screen only reads as if the check were already done.

### CR2-208 — `credentials remove` sends the removal without asking

- **Dimension:** UX
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-credentials-remove`
- **How to reach it:** credentials remove github, onboarding settings.choose
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Failed to remove github: The runtime refused: No route matched for DELETE …" as the first and only output
- **Why it is wrong:** The request was sent with no question and no word that GitHub uses the entry; release, unenrol and rotate all ask first. An expired or missing token holds every plan that needs it (08-transcripts-later.adoc:273). The mock has no such route, so no removal was seen.
- **Picture:** `V-credentials-remove__80x24__en__dark__good.png`
- **Proposed change:** Name the entry and the providers and plans that use it, and ask before the request.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the command names exactly the entry it removes, and a token can be entered again; what is missing is a word on what uses it. On `main` since: settled by #979: the client asks "Remove the token github? This cannot be undone." and removes nothing without `y`

### CR2-209 — Results of models, roles and providers do not say what was set

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-models`, `V-config-roles`, `V-config-providers`
- **How to reach it:** config models --allow ...; config roles --set ...
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `✓ models.allowed   4   machine` / `✓ models run again`; `✓ roles.assigned   31   machine` / `✓ roles run again`
- **Why it is wrong:** 01-commands.adoc:260 (an answered state is printed with its label, value and option); 08-transcripts-later.adoc:126-146 (`✓ 1 role set for ...`). Only a total is shown, which is the same before and after.
- **Picture:** `V-config-roles__80x24__en__dark__set.png`
- **Proposed change:** Name the role or model that changed with its old and new value.
- **Old id:** none
- **Evidence:** seen

### CR2-210 — In LANG=C at 80x24 the pairing QR is taller than the screen

- **Dimension:** UX
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-web-pair`, `N45`, `M-onboarding-web.pair`, `M-onboarding-entry.fresh-code`, `M-onboarding-entry.lan-open`, `M-onboarding-entry.lan-credentials`
- **How to reach it:** web pair, in the shell and in the console, LANG=C
- **Size, language, mode:** 80x24 en, LANG=C
- **What a person sees:** The code is 29 rows of ## plus its margins; its upper part with two of the three corner squares and the result line have scrolled away. URL and code stand below it.
- **Why it is wrong:** A camera cannot read a code whose upper part is off the screen. terminal-client/05-transcripts-entry.adoc:144 fixes two characters to a module; that the drawing then does not fit 24 rows is not said there or on the screen. The URL and the code to type remain.
- **Picture:** `V-web-pair__80x24__en__dark__lang-c__good.png`
- **Proposed change:** Where the drawing is taller than the screen leave it out and say so in one line, with the URL and the code.
- **Old id:** none
- **Evidence:** seen

### CR2-211 — Help draws option names as yellow text

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config`, `V-config-show`, `V-config-check`, `V-config-set`, `V-config-unset`, `V-config-language`, `V-config-harnesses`, `V-config-models`, `V-config-roles`, `V-config-credentials`, `V-config-providers`, `V-config-plan-defaults` and 55 more (named in coverage.md)
- **How to reach it:** any command with --help
- **Size, language, mode:** 80x24 de light worst, both dark sizes
- **What a person sees:** option names and parameters such as `--project=<project>` in yellow
- **Why it is wrong:** Decision 5 of the first assessment (terminal-assessment-2026-12.adoc:1373): "Colour only on a one- or two-cell glyph; every text run in the default foreground". On white the names are hard to read, and they are what the person came for.
- **Picture:** `V-config__80x24__de__light__help.png`
- **Proposed change:** Draw the help in the default foreground, option names bold.
- **Old id:** TE-228, AD-131, AD-135
- **Evidence:** seen

### CR2-212 — `config show` prints raw keys and values under a bare title

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-show`, `D008`, `D009`
- **How to reach it:** config show; config show roles; config show plan-defaults --project pm-mcp-clients; config show nope
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Configuration` / `plan_defaults.asking    Ask at key points   machine`; `credentials.store   os`; `config show roles` gives only `roles.assigned   31`; `Configuration key nope is not set.`
- **Why it is wrong:** 02-levels.adoc:90-98 (title of the aspect, labels Landing, Method, Asking, and the line `Change: ...`). `config` calls the store `macOS Keychain`, this list `os`. "is not set" makes a key that does not exist look like one that may be set.
- **Picture:** `D008__80x24__en__dark.png`
- **Proposed change:** Use the labels and the values of `config`, name the aspect in the title, end with the command that changes it, and say that an unknown key does not exist.
- **Old id:** none
- **Evidence:** seen

### CR2-213 — `config check` ends in bare class names

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-check`
- **How to reach it:** config check on a checkout with three findings
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `team/marshall.yaml:12  unknown lifecycle  refuse_lifecycle` / `1 refuse_lifecycle, 1 refuse_use, 1 degrade`
- **Why it is wrong:** Plain reading, and one line of the design: nothing says what `refuse_use` or `degrade` means for the plans, and nothing is German in the German run. 01-commands.adoc:178 asks for the count per class, not for raw names.
- **Picture:** `V-config-check__80x24__en__dark__good.png`
- **Proposed change:** Write the consequence in words beside each finding and in the count, and translate it.
- **Old id:** none
- **Evidence:** seen

### CR2-214 — Catalogue members are not set under their record in English

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-catalogue`
- **How to reach it:** catalogue domains show
- **Size, language, mode:** 80x24 and 120x40 en; the German run indents them
- **What a person sees:** `implementation  maven  shipped  host-deciding` at the left edge; German: `Katalog domains`, `java  eingeschaltet`, then indented `implementation  maven  shipped  host-entscheidend`
- **Why it is wrong:** The German picture of the same command indents them; plain reading: no column has a name, so `shipped` and `host-deciding` are not explained, and `shipped` stays English.
- **Picture:** `V-catalogue__80x24__en__dark__good.png`
- **Proposed change:** Indent the members in both languages and name the columns.
- **Old id:** OD-17
- **Evidence:** seen

### CR2-215 — A plan that waits for you is in no band

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-fully-onboarded-showroom.active`
- **How to reach it:** plans, fully-onboarded/showroom.active
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "▶ Runs now 2" first, no "Needs you" and no "!" count
- **Why it is wrong:** Plain reading: The mock serves drop-legacy-api as waiting_for_you and counts needs for the projects, but has no list of needs, so it contradicts itself (mock). Still the overview says nothing about a plan it was told waits.
- **Picture:** `M-fully-onboarded-showroom.active__80x24__en__dark.png`
- **Proposed change:** Show such a plan under Waits when the needs list does not hold it.
- **Old id:** none
- **Evidence:** concluded

### CR2-216 — Refusals explain themselves in words about codes and conditions

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-catalogue`, `V-completion`, `V-roles-list`
- **How to reach it:** catalogue nope; completion fish; roles list
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `The condition was found on this machine or in the runtime's answer; no refusal code names it.` / `→ Remove the condition the line above names, then run the command again.`; `The named device, credential or other item is unknown. → ... pick it from the list again.`
- **Why it is wrong:** Plain reading, and 03-dialogues.adoc:296: the fix must be something to do. For `completion fish` the first line already gives the fix, `✗ Unknown shell: fish. Use bash or zsh.`, and the two lines below it only confuse; for the catalogue no list was shown. `completion fish` ends with 1 where 01-commands.adoc:285 gives 2 to an unknown value.
- **Picture:** `V-completion__80x24__en__dark__wrong.png`
- **Proposed change:** Give these refusals their own cause and fix, with the valid names, and leave the general lines out when the first line says it all.
- **Old id:** none
- **Evidence:** seen

### CR2-217 — "Role implement not found" where the roles could not be read

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-roles-show`, `V-roles-qualify`
- **How to reach it:** roles show implement; roles qualify implement
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Role implement not found.`
- **Why it is wrong:** Plain reading: `plan settings fix-relay` lists `Role implement`, and `roles list` fails for the same data. The mock has no route for roles; the client blames the role instead of the missing answer, so the person looks for a typing error.
- **Picture:** `V-roles-show__80x24__en__dark__good.png`
- **Proposed change:** Report that the roles could not be read when the request fails, and keep "not found" for a role missing from a list that was read.
- **Old id:** none
- **Evidence:** concluded

### CR2-218 — config and its aspects do not know --no-input

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `p-config-no-input`, `p-config-models-no-input`
- **How to reach it:** config --no-input; config models --no-input, in a pipe
- **Size, language, mode:** pipe, en
- **What a person sees:** "✗ --no-input is not an option for config models. → pm-operator config models --help lists them." (exit 2)
- **Why it is wrong:** doc/design/terminal-client/01-commands.adoc:125 lists --no-input as common, and :261 lets an aspect stop at the first choice not given with it. A script cannot keep the aspect from asking. The help lists the option for harnesses and cleanup only, not for language, models, roles, credentials, providers, plan-defaults, documents and consents (seen in the help; run only for config and models).
- **Picture:** `p-config-models-no-input__120x40__en__dark__pipe.png`
- **Proposed change:** Take --no-input at every aspect, or say in the command model which aspects have it.
- **Old id:** none
- **Evidence:** seen

### CR2-219 — "Record this choice? [Enter]" hides the choice: in some steps Enter opens it, in others it records

- **Dimension:** UX
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-language.choose`, `M-onboarding-harness.choose`, `M-onboarding-catalogue.select`, `M-onboarding-providers.select`, `M-onboarding-defaults.review`, `V-config-language`, `V-config-models`, `V-config-roles`, `V-config-credentials`, `V-config-providers`, `V-config-plan-defaults`, `S43` and 19 more (named in coverage.md)
- **How to reach it:** onboarding, `h`, Enter: steps 1 and 3; `config language`, `config roles`, project setup step 2
- **Size, language, mode:** all
- **What a person sees:** "[1/7] Language · Choose your languages / Interface language: Deutsch / Model language: same as above / Record this choice? [Enter]   q) leave   ?"; after Enter nothing is recorded, a list comes: "Interface language:  1) de ←  2) en: ›". In "[3/7] Models" Enter opens "Models:  1) [x] opus-5.5  2) [x] sonnet-5.5 ...". In `config language` and in the project's step 2 the same line and the same key record at once.
- **Why it is wrong:** doc/design/terminal-client/06-transcripts-steps-1-3.adoc:20-48, :141-166 and doc/design/terminal-client/07-transcripts-steps-4-7.adoc:286-295 number every choice, and 03-dialogues.adoc:217-219 marks the proposal. One question with one key does two things. A person who wants English sees only Deutsch and a way to accept it, and leaves the setup or accepts; where the list does not come, the value that stands there is recorded. The help does not say it either: it repeats the title and lists the keys without the numbers ("Keys: Enter, q, ?"). That `config language` offers no list is the mock's doing: it serves the choices in the setup only. In the setup the next line corrects a wrong expectation before anything is recorded.
- **Picture:** `M-onboarding-language.choose__80x24__en__dark.png`
- **Proposed change:** Print the numbered choices with their mark (← or [x]) above the prompt at once, name the numbers in it, and let Enter always record what is marked.
- **Old id:** TE-04, TE-05, TE-13
- **Evidence:** seen, reproduced twice; lowered from major at the second look: in the setup a wrong expectation is corrected by the next line before anything is recorded, and in config language Enter only records the values that already hold.

### CR2-220 — Yes/no fields in a row hide default and state

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-harness.choose`, `M-onboarding-harness.not-logged-in`, `M-onboarding-harness.tokens-complete`, `M-onboarding-harness.tokens-partial`, `M-onboarding-harness.tokens-not-reported`, `M-onboarding-harness.all-failed`, `M-onboarding-store.choose`
- **How to reach it:** console, h Enter; states of step 2 and store.choose
- **Size, language, mode:** all
- **What a person sees:** "Claude Code · 2.4.1 · found yes · supported yes · can run workers yes · token usage complete · yes"; "Antigravity ·  · found no · supported no"; "Files in ~/.plan-marshall-mcp/credentials/ · available yes · recommended no".
- **Why it is wrong:** doc/design/terminal-client/06-transcripts-steps-1-3.adoc:141-149 has columns, ✓/✗ and "★ default"; doc/design/terminal-client/07-transcripts-steps-4-7.adoc:174-183 explains who can read each store. The last "yes" has no name (it is the default), an empty field stands where the version is unknown, and why the keychain is recommended is not said.
- **Picture:** `M-onboarding-harness.choose__80x24__en__dark.png`
- **Proposed change:** Use the design's columns, name the default and leave out empty fields.
- **Old id:** none
- **Evidence:** seen

### CR2-221 — Same act has different keys from step to step

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-harness.none`, `M-onboarding-harness.blocked`, `M-onboarding-providers.failed`, `M-onboarding-providers.credentials`, `M-onboarding-harness.add`, `M-onboarding-store.choose`, `M-onboarding-providers.select`, `M-onboarding-wait.moved`, `U019`, `D092`, `V-config-documents`, `V-config-consents` and 17 more (named in coverage.md)
- **How to reach it:** console, h Enter
- **Size, language, mode:** all
- **What a person sees:** Check again is "l) Check again" (harness.none), "Check again? [Enter]" (harness.blocked) and "1) Check again" (providers.failed); Continue is "Continue? [Enter]", "1) Continue" and "2) Continue" where no 1 is offered.
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:41: "within one language a relation has the same key in every state that offers it" and :88-91, where recheck is l in harness.none, harness.blocked and providers.failed; numbers pick from a list (:40).
- **Picture:** `M-onboarding-providers.failed__80x24__en__dark.png`
- **Proposed change:** Give recheck l everywhere and give every other act a letter, never a number.
- **Old id:** TE-07, TE-53 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-222 — Models consent reverses the answers and joins two questions

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-catalogue.consent`
- **How to reach it:** console, h Enter; state catalogue.consent
- **Size, language, mode:** all
- **What a person sees:** "n) Not now   a) No, without advice   y) Yes   q) leave" and "Tokens: none"; every other consent has "y) Yes   r) Yes, and don't ask again   n) Not now".
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:229 sets y, r, n; doc/design/terminal-client/06-transcripts-steps-1-3.adoc:306-316 and :339 ask two questions, each with r, and give the advice a cost of its own ("not known yet: first run"). Here "Tokens: none" also covers the advice a model gives.
- **Picture:** `M-onboarding-catalogue.consent__80x24__en__dark.png`
- **Proposed change:** Ask the two consents one after the other with y, r, n and their own token line.
- **Old id:** none
- **Evidence:** seen

### CR2-223 — Consent to run everything shows an unfilled placeholder

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-auto.consent`, `D040`, `D041`
- **How to reach it:** console, h Enter; state auto.consent
- **Size, language, mode:** all
- **What a person sees:** "The login probe needs {estimate}.: only for a harness that has no login probe: one short headless call, about 1,200 tokens"; German "Die Anmeldeprüfung braucht {estimate}.: ...".
- **Why it is wrong:** Plain reading: a raw variable and ".:" stand in the only line of this consent that names a cost. The figure still follows in the same sentence, so the person can work it out.
- **Picture:** `M-onboarding-auto.consent__80x24__en__dark.png`
- **Proposed change:** Fill the estimate into the sentence and drop the colon.
- **Old id:** TE-244
- **Evidence:** seen

### CR2-224 — Role proposal printed as raw program data

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-roles.review`, `D043`, `D045`
- **How to reach it:** console, h Enter; state roles.review
- **Size, language, mode:** all
- **What a person sees:** "- qgate · class read_only · qwen-coder-32b ·  · {harness_id=claude, model_id=sonnet-5.5, effort=medium}"
- **Why it is wrong:** Plain reading, and doc/design/terminal-client/07-transcripts-steps-4-7.adoc:24-37, which names harness and model in words. It is not said that the braces are a proposal; the harness of the other roles is not shown at all.
- **Picture:** `M-onboarding-roles.review__80x24__en__dark.png`
- **Proposed change:** Write the departure as "proposed: Claude Code · sonnet-5.5 · medium" and show each role's harness.
- **Old id:** none
- **Evidence:** seen

### CR2-225 — Checking the providers shows no single check and no date

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `S56`, `V-config-providers`
- **How to reach it:** config providers --verify
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Machine settings` / `✓ providers.enabled   github (verified)   machine` / `✓ providers run again`
- **Why it is wrong:** 08-transcripts-later.adoc:281-304 (one result per provider, its checks, the last check, the expiry of the token). `config` lists SonarCloud as not available and a GitHub token that expires in 9 days; the check mentions neither, so the person takes everything for good.
- **Picture:** `S56__80x24__en__dark.png`
- **Proposed change:** Print per provider the result, what was checked, and the expiry of its token, including the providers that failed.
- **Old id:** TE-14
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person cannot tell whether the check ran now or what it found, but nothing shown is known to be false and no task is blocked.

### CR2-226 — Failed provider says enter the token but offers no way

- **Dimension:** UX
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-providers.failed`
- **How to reach it:** console, h Enter; state providers.failed
- **Size, language, mode:** all
- **What a person sees:** "Cause: 401 "Invalid token" / Fix: enter the token again" and "1) Check again   w) Continue without   q) leave   ?".
- **Why it is wrong:** doc/design/terminal-client/07-transcripts-steps-4-7.adoc:340: "Enter the token again? [Enter]   l) check again   k) continue without SonarCloud". Checking again with the same token fails again. The mock offers only these two links, so whether the real runtime offers a third is open.
- **Picture:** `M-onboarding-providers.failed__80x24__en__dark.png`
- **Proposed change:** Offer entering the token as the Enter act, or name the command that does it.
- **Old id:** TE-03
- **Evidence:** seen

### CR2-227 — Settings refusal names neither cause nor a remedy

- **Dimension:** UX
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D052`, `C11-project`
- **How to reach it:** `credentials rotate github`, then a new token and `y`; `config plan-defaults --project pm-mcp-clients` in the console
- **Size, language, mode:** all
- **What a person sees:** "✗ The machine settings are not reachable: the runtime offers no settings link. / The condition was found on this machine or in the runtime's answer; no refusal code names it. / → Remove the condition the line above names, then run the command again."
- **Why it is wrong:** Plain reading: the remedy points to a line that names nothing a person can remove. In the first case a green line "✓ Token github stored" stands right above it, so it is not clear what failed. That the link is missing is the state of the mock; only the text is judged.
- **Picture:** `D052__80x24__en__dark.png`
- **Proposed change:** Say what to do, for example check with "pm-operator status" and restart or update the runtime.
- **Old id:** none
- **Evidence:** seen

### CR2-228 — Harness problems listed without mark, fix or missing figure

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-harness.probe-failed`, `M-onboarding-harness.tokens-partial`
- **How to reach it:** console, h Enter
- **Size, language, mode:** all
- **What a person sees:** "The harnesses could not be checked / - Claude Code · not logged in · claude login / Continue? [Enter]"; "How OpenCode reports token usage ... token usage partial / Check the chosen ones? [Enter]".
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:254-264: a failed check has ✗ and its fix after →; doc/design/terminal-client/06-transcripts-steps-1-3.adoc:165: partial names what is missing. "claude login" is not marked as a command to run, Continue does not say where it goes, and which figure is missing is not named.
- **Picture:** `M-onboarding-harness.probe-failed__80x24__en__dark.png`
- **Proposed change:** Print ✗, the cause and "→ claude login", and name the missing figures.
- **Old id:** TE-25
- **Evidence:** seen

### CR2-229 — Confirming harnesses or a profile shows almost no facts

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-harness.confirm`, `M-onboarding-harness.add-confirm`
- **How to reach it:** console, h Enter
- **Size, language, mode:** all
- **What a person sees:** "Enrol 2 harnesses / Default: claude / Enrol them? [Enter]"; "Install the profile of Aider / Install it? [Enter]".
- **Why it is wrong:** doc/design/terminal-client/06-transcripts-steps-1-3.adoc:212-226 and :277-284 name program, version, digest, workers and tokens. For the profile the mock serves worker eligibility and "partial" token usage and the screen drops them; for the enrolment it serves only the default, so there only the id "claude" for "Claude Code" is the client's.
- **Picture:** `M-onboarding-harness.confirm__80x24__en__dark.png`
- **Proposed change:** List each harness with its facts and use its name; show the profile's worker and token facts.
- **Old id:** none
- **Evidence:** seen

### CR2-230 — `--no-input` says --add is unused although the next step takes it

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D014`
- **How to reach it:** config harnesses --add codex --no-input
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `--add was not used: no state of the run asks for it.` / `Stopped at harness.reconfigure-consent` / `Needs a choice: --consent scan_harnesses`
- **Why it is wrong:** 08-transcripts-later.adoc:41-54 prints `Harnesses · Look for harnesses on this machine?` and `Needs a choice: --consent scan_harnesses` only. The run stopped before the list that takes --add; the first line makes the person remove a right option from the script. The step is named by its raw id.
- **Picture:** `D014__80x24__en__dark.png`
- **Proposed change:** Print the title of the step it stopped at and leave out the line on --add, or say that the run did not get that far.
- **Old id:** none
- **Evidence:** seen

### CR2-231 — `?1` is refused where it should explain the line

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D010`
- **How to reach it:** config; ?1
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `?1 is not offered here: 1-13, q`
- **Why it is wrong:** 03-dialogues.adoc:42 "`?<n>` prints the explanation of item `n`". The prompt offers `?`, and the refusal does not list it.
- **Picture:** `D010__80x24__en__dark.png`
- **Proposed change:** Explain line n on `?n`, and name `?` among the keys that are offered.
- **Old id:** none
- **Evidence:** seen

### CR2-232 — Token steps do not say what Enter does next

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-sonar.key`, `M-onboarding-providers.credentials`
- **How to reach it:** console, h Enter
- **Size, language, mode:** all
- **What a person sees:** "SonarCloud needs a token / Provider: SonarCloud / Record this choice? [Enter]"; "Store the SonarCloud token? [Enter]   2) Continue".
- **Why it is wrong:** doc/design/terminal-client/07-transcripts-steps-4-7.adoc:303-320 says where the token is stored, that it is not shown while typed, and that there is no way past a missing token. No choice stands on the first screen, and "2) Continue" does not say that it goes on without a token.
- **Picture:** `M-onboarding-sonar.key__80x24__en__dark.png`
- **Proposed change:** Say where the token goes and that input is hidden, ask "Enter the token?", and name what Continue leaves out.
- **Old id:** TE-03
- **Evidence:** seen

### CR2-233 — "Tokens: none" beside a question about a provider token

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-sonar.consent`, `M-onboarding-providers.consent`, `M-onboarding-providers.verify-consent`, `M-onboarding-github.consent`
- **How to reach it:** console, h Enter
- **Size, language, mode:** all
- **What a person sees:** "Enter the SonarCloud token? / Provider: SonarCloud / Tokens: none"; "Looks for: git, gh, glab and the tokens already stored / Tokens: none".
- **Why it is wrong:** Plain reading: one word means model tokens in one line and an access token in the next, so "Tokens: none" reads as "no token is stored".
- **Picture:** `M-onboarding-sonar.consent__80x24__en__dark.png`
- **Proposed change:** Call the cost "Model tokens" wherever access tokens are the subject.
- **Old id:** none
- **Evidence:** seen

### CR2-234 — `credentials migrate` never names the move or the target store

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-credentials-migrate`
- **How to reach it:** credentials migrate file, onboarding settings.choose
- **Size, language, mode:** all
- **What a person sees:** "Checking the providers that use github / Current: os / Providers / - GitHub · ready yes / y) Yes   q) leave   ?"; German "Prüfe die Provider, die github nutzen / Aktuell: os / … j) Ja   v) verlassen"
- **Why it is wrong:** Plain reading: the person asked to move the tokens to the file store and must say yes on a screen that does not mention `file`, the move, or the tokens. 02-operator-channel.adoc:16 has `credentials migrate os|file` as its own act. The state is the mock's; the missing store is the client's own argument.
- **Picture:** `V-credentials-migrate__80x24__en__dark__good.png`
- **Proposed change:** Head the screen with the move, "Move the tokens from os to file?", and name the store again in the result.
- **Old id:** none
- **Evidence:** seen

### CR2-235 — A token typed where the token is announced stands on the screen in clear

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D047`
- **How to reach it:** console, onboarding providers.credentials, h, then the token
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Store the SonarCloud token? [Enter]   2) Continue   q) leave   ?  › s3cret" and "s3cret is not offered here: Enter, 2, q, ?"
- **Why it is wrong:** 07-transcripts-steps-4-7.adoc:303-307 asks `Token (not shown while you type): ›` directly. Here a menu comes first, `Store the SonarCloud token? [Enter]`: a person who types the token at once sees it twice on the screen. After Enter the token itself is not shown.
- **Picture:** `D047__80x24__en__dark.png`
- **Proposed change:** Ask the token itself first with the echo off, and never repeat rejected input at a credential step.
- **Old id:** TE-03
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the token shows only when it is typed at a prompt that asks for a key; a hurried person may paste it there, and it then stands twice on the screen.

### CR2-236 — The token screen says "Stored" before anything is stored

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-fully-onboarded-settings.store-credential`
- **How to reach it:** credentials set github
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Stored in the system keychain" above "Which kind of token? 1) … 2) …"
- **Why it is wrong:** Plain reading: the token seems to be stored already; the prompt has neither ? nor a key to leave.
- **Picture:** `M-fully-onboarded-settings.store-credential__120x40__en__dark.png`
- **Proposed change:** Write "It will be stored …" and add the leave key.
- **Old id:** none
- **Evidence:** seen

### CR2-237 — The harness consent does not say what is looked for or run

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-harnesses`
- **How to reach it:** config harnesses; config harnesses --default claude
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Harnesses · Look for harnesses on this machine again?` / `n) Not now   y) Yes   q) leave   ?`
- **Why it is wrong:** 03-dialogues.adoc:229-243: a consent shows what it looks for, where, what runs, what never happens, and offers `r) yes, and don't ask again`. The mock sends only the kind of the consent; the option `--default claude` is not acknowledged either.
- **Picture:** `V-config-harnesses__80x24__en__dark__good.png`
- **Proposed change:** Show the facts of the consent, offer `r`, and keep the order yes, remember, not now.
- **Old id:** none
- **Evidence:** seen

### CR2-238 — "No consent is remembered." stands under a list of two consents

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-consents`
- **How to reach it:** config consents --withdraw nope
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** List `1) look for harnesses` and `2) check whether a harness is logged in`, then `No consent is remembered.` / `Es ist keine Zustimmung gemerkt.`
- **Why it is wrong:** 08-transcripts-later.adoc:220 "With no remembered consent the verb prints `No consent is remembered.`"; here two are remembered. The person believes that nothing is kept while both consents stay in force.
- **Picture:** `V-config-consents__80x24__en__dark__wrong.png`
- **Proposed change:** Say that `nope` is no remembered consent and name the two kinds that can be withdrawn.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the message is false, but the list above it shows the two consents and the exit code is 1.

### CR2-239 — Consent dates are raw timestamps and the consequence is said three times

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-consents`, `D051`, `M-onboarding-settings.withdraw`
- **How to reach it:** config consents; 1
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `2026-10-12T09:00:00Z · terminal`; `A withdrawn consent is asked again ...`, `Asked again in [2/7] Harnesses ...`, `The consent is asked again, in the step it belongs to ...`
- **Why it is wrong:** 08-transcripts-later.adoc:190-215 writes `12 May, 10:14 · terminal`; `web devices` writes dates as `12 May`.
- **Picture:** `D051__80x24__en__dark.png`
- **Proposed change:** Write the date as in the paired devices and say the consequence once.
- **Old id:** TE-33 (fixed; named because it is the same place)
- **Evidence:** seen. On `main` since: partly settled by #968: the dates read "12 Oct, 11:00"; what follows from it is still said three times

### CR2-240 — The documents question marks the old mode, not the chosen one

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-documents`
- **How to reach it:** config documents --mode copy
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `3) Ask each time ... ←` stays marked while the prompt asks `Copy from now on? [Enter]   b) back`
- **Why it is wrong:** 08-transcripts-later.adoc:234 (`1) Copy ✎`) and 03-dialogues.adoc:219 (the changed line carries `✎`).
- **Picture:** `V-config-documents__80x24__en__dark__set.png`
- **Proposed change:** Put `✎` on the chosen line.
- **Old id:** none
- **Evidence:** seen

### CR2-241 — Bold and colour differ from one settings screen to the next

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config-documents`, `V-config-cleanup`, `V-config-consents`, `V-config-show`, `V-config-language`, `V-config-set`, `V-enrol-harness`, `S57`, `S56`, `U001`, `U042`, `V-catalogue`
- **How to reach it:** the settings commands
- **Size, language, mode:** dark and light
- **What a person sees:** Titles bold in `config`, `config roles`, `plan settings`, plain in `Machine settings`, `Configuration`, documents, cleanup and consents; `✓` never coloured; `✗` red in some refusals and plain in `✗ Unknown harness client: nope`; in `config roles --plan` the whole prompt is bold
- **Why it is wrong:** 03-dialogues.adoc:323-337 (`✓` green, `✗` red, bold is a header, the primary act in a prompt).
- **Picture:** `U042__80x24__en__dark.png`
- **Proposed change:** Apply the table of roles to every printed settings screen.
- **Old id:** TE-188 (fixed; named because it is the same place), AD-132, AD-142
- **Evidence:** seen

### CR2-242 — `plan settings` ends in four equal lines "Change a value:"

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `S36`, `V-plan-settings`
- **How to reach it:** plan settings fix-relay
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Change a value: config plan-defaults --plan fix-relay` ... `Change a value: plan settings fix-relay --set integration.git=…`
- **Why it is wrong:** 19-actions.adoc:152 "below them the verb that changes each group": the lines do not say which group each one changes; the person has to infer it from the command.
- **Picture:** `S36__80x24__en__dark.png`
- **Proposed change:** Start each line with its group: "Change the plan defaults:", "Change the roles:".
- **Old id:** TE-194
- **Evidence:** seen

### CR2-243 — Changing the store or harnesses again shows ids instead of names

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-store.reconfigure`, `M-onboarding-harness.reconfigure`, `M-fully-onboarded-store.reconfigure`
- **How to reach it:** pm-operator config credentials, pm-operator config harnesses, on a machine that is set up
- **Size, language, mode:** every size, en and de
- **What a person sees:** "Credentials · Change the credential store again" and "Current: os" (German "Aktuell: os"); "Default: claude" above "Claude Code · 2.4.1"
- **Why it is wrong:** doc/design/terminal-client/08-transcripts-later.adoc:165 and 07-transcripts-steps-4-7.adoc:399 call the store "macOS Keychain"; the neighbouring step shows "Ask at key points", not an id. The mock serves the ids. A person must guess what "os" is.
- **Picture:** `M-onboarding-store.reconfigure__80x24__en__dark.png`
- **Proposed change:** Show the store and the default harness by the name every other screen uses.
- **Old id:** none
- **Evidence:** seen

### CR2-244 — Dictation is shown as Off right after it was allowed

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-roles.speech-check`, `M-onboarding-roles.speech-write`
- **How to reach it:** console on a machine that is not set up, h, up to the step Roles, r at the question for dictation
- **Size, language, mode:** 80 and 120 columns, en and de
- **What a person sees:** "r) Yes, and don't ask again", then "Dictation: Off" and "Dictation · the speech role: Off"
- **Why it is wrong:** Plain reading: the person has just switched it on and reads that it is off. The mock serves no value for dictation here; that the client prints a missing value as "Off" is concluded.
- **Picture:** `M-onboarding-roles.speech-check__80x24__en__dark.png`
- **Proposed change:** Say "allowed" or "not known yet" where no value is there, never "Off".
- **Old id:** none
- **Evidence:** seen

### CR2-245 — Leaving a setting promises that Enter continues the setup

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `S43`, `V-config-harnesses`, `V-config-credentials`
- **How to reach it:** config roles, then leave or end of input
- **Size, language, mode:** 80x24 en, whole output of the run (.stdout.txt), not in the picture
- **What a person sees:** `Left Change the roles again. Nothing was sent. Enter continues the setup.`
- **Why it is wrong:** Plain reading: the command has ended and the shell is back, there is no setup, and Enter does nothing.
- **Picture:** `S43__80x24__en__dark.png`
- **Proposed change:** Say only that nothing was changed, and name the command that opens the aspect again.
- **Old id:** none
- **Evidence:** concluded

### CR2-246 — Step counter contradicts the step it names

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-github.consent`, `M-onboarding-sonar.consent`, `M-onboarding-sonar.key`, `M-onboarding-wait.choose`, `M-onboarding-wait.moved`, `M-onboarding-wait.cancelled`, `M-onboarding-onboard.summary`
- **How to reach it:** console, h Enter
- **Size, language, mode:** all
- **What a person sees:** "[1/7] Providers · Check the GitHub CLI?" while the list above says "6  Providers" and the next state prints "[6/7] Providers"; "stopped at [3/7] Models" followed by "[1/7] The interaction moved on"; "set up up to step 7 of 7; it stopped at [7/7] Plans".
- **Why it is wrong:** Two figures on one screen disagree; doc/design/terminal-client/03-dialogues.adoc:29 gives the step line as [n/7] with the step's name. The mock sends no step for these states and the client prints 1 instead of none.
- **Picture:** `M-onboarding-github.consent__80x24__en__dark.png`
- **Proposed change:** Leave the counter out, or take it from the step's name, when the runtime sends no number.
- **Old id:** none
- **Evidence:** seen

### CR2-247 — Two status lines on one screen contradict each other

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-status.only`, `M-onboarding-wait.cancelled`
- **How to reach it:** console; state status.only; wait.cancelled with h Enter
- **Size, language, mode:** all
- **What a person sees:** "✓ Web app: http://127.0.0.1:7420   (paired: Firefox on mbp-oliver)" and two lines below "web off"; "✓ Runtime running (pm-mcpd 0.1.0-SNAPSHOT)" and later "pm-mcpd unknown running" (German "pm-mcpd unbekannt läuft").
- **Why it is wrong:** Plain reading. The mock leaves web and version out in these states; the client turns a missing value into "off" and "unknown" although it printed the value above.
- **Picture:** `M-onboarding-status.only__80x24__en__dark.png`
- **Proposed change:** Leave out a field the runtime did not send.
- **Old id:** none
- **Evidence:** seen

### CR2-248 — Web app stays preselected where no browser can open

- **Dimension:** UX
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-entry.ready`, `M-onboarding-entry.unonboarded`, `M-onboarding-entry.onboarding`, `M-onboarding-entry.web-app`
- **How to reach it:** pm-operator on a machine not set up, no display
- **Size, language, mode:** all
- **What a person sees:** "w) in the web app [Enter]   h) here, in the terminal", while the same environment answers in entry.ssh-session "No browser opened: Headless or non-desktop environment: browser not supported".
- **Why it is wrong:** doc/design/terminal-client/05-transcripts-entry.adoc:201: the web app is preselected "on a desktop, where the browser can open". Concluded: Enter was not pressed in this state.
- **Picture:** `M-onboarding-entry.onboarding__80x24__en__dark.png`
- **Proposed change:** Preselect "here" when the client knows that it cannot open a browser.
- **Old id:** none
- **Evidence:** concluded

### CR2-249 — Finished setup work keeps its spinner and never gets a check mark

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-auto.scan`, `M-onboarding-harness.probe`, `M-onboarding-harness.enrol`, `M-onboarding-harness.install-profile`, `M-onboarding-catalogue.models`, `M-onboarding-catalogue.advise`, `M-onboarding-roles.speech-check`, `M-onboarding-roles.speech-write`, `M-onboarding-roles.validate`, `M-onboarding-store.check`, `M-onboarding-store.record`, `M-onboarding-github.check` and 5 more (named in coverage.md)
- **How to reach it:** console on a machine that is not set up, h, then answer the step
- **Size, language, mode:** 80, 120, 200 columns; en and de
- **What a person sees:** "[7/7] Plans · The plan defaults are recorded" and "⠹ Plan defaults recorded" stay above "[7/7] Review the setup of this machine"; likewise "⠹ 31 roles assigned" and "⠹ 2 harnesses enrolled: Claude Code 2.4.1 (default), OpenCode 1.9.0"
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:254: a check line "starts with a spinner and ends in ✓ or ✗", and it "stays as it ended". In the scrollback finished work looks like work that still runs.
- **Picture:** `M-onboarding-defaults.record__80x24__en__dark.png`
- **Proposed change:** When a server state ends, rewrite its line once with ✓ or ✗ and leave that in the scrollback.
- **Old id:** none
- **Evidence:** seen

### CR2-250 — The status line calls the running runtime unknown

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D013`
- **How to reach it:** console, onboarding, step left with q
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "pm-mcpd unknown running · web paired · 7 unread reports"; German "pm-mcpd unbekannt läuft"
- **Why it is wrong:** Plain reading: The same screen began with "Runtime running (pm-mcpd 0.1.0-SNAPSHOT)".
- **Picture:** `D013__80x24__en__dark.png`
- **Proposed change:** Print the known version, or leave it out.
- **Old id:** none
- **Evidence:** seen

### CR2-251 — `?` repeats the title and explains nothing

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D041`, `D076`
- **How to reach it:** ? at a consent and at the team step
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Decide everything for me?    Keys: y, n, q"; "What the team works with    Keys: 1, q, ?"
- **Why it is wrong:** 03-dialogues.adoc:222-224, The Explanation on `?`: it prints the explanation of the state from the catalogue. Here the person learns nothing, and `1` is listed although no line of the step has a number.
- **Picture:** `D076__80x24__en__dark.png`
- **Proposed change:** Print the explanation of the step and each key with its label.
- **Old id:** TE-30
- **Evidence:** seen

### CR2-252 — Leaving a project setup does not say which project

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D078`
- **How to reach it:** project setup cui-parent, q, in the console, projects.being-added (two setups open)
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Left [2/10] Identity. Nothing was sent. Enter continues the setup."
- **Why it is wrong:** 17-projects.adoc:284: "Left [2/10] Identity of <path>. … Enter continues it." Two projects are being added in this state.
- **Picture:** `D078__80x24__en__dark.png`
- **Proposed change:** Name the checkout in the line.
- **Old id:** none
- **Evidence:** seen

### CR2-253 — A finished project setup names no next act

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D077`, `V-project-add`
- **How to reach it:** project setup cui-parent, Enter; project add … --pilot
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "[10/10] Done · cui-parent is ready" and the program ends; with --pilot the line is printed behind the prompt's › and torn at 80
- **Why it is wrong:** 17-projects.adoc:255-256: "✓ pm-mcp-clients is ready" with "e) Add an epic   p) Add a plan   r) Running work". The jump from 2 to 10 is the mock.
- **Picture:** `D077__80x24__en__dark.png`
- **Proposed change:** Print the next commands under the done line, and start it on its own line.
- **Old id:** none
- **Evidence:** seen

### CR2-254 — The plan choice shows wire words, also in German

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D007`
- **How to reach it:** config roles --plan ?
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `finalize waiting_for_you`; German run: `execute running`, `finalize waiting_for_you`
- **Why it is wrong:** Plain reading: every other list writes "waiting for you"; the project choice beside it is translated (`bereit`).
- **Picture:** `D007__80x24__de__light.png`
- **Proposed change:** Write phase and state with the words of the overview.
- **Old id:** TE-23 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-255 — German help is mostly English

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config`, `V-config-show`, `V-config-check`, `V-config-set`, `V-config-unset`, `V-config-language`, `V-config-harnesses`, `V-config-models`, `V-config-roles`, `V-config-credentials`, `V-config-providers`, `V-config-plan-defaults` and 66 more (named in coverage.md)
- **How to reach it:** any config, roles, catalogue, enrol-harness command with --help
- **Size, language, mode:** 80x24 de light
- **What a person sees:** `show  Shows effective configuration values.` beside `check  Prüft die Team-Konfiguration eines Checkouts.`
- **Why it is wrong:** 01-commands.adoc:250 (command names are the same in every language, only the texts are translated). `completion --help` is fully German.
- **Picture:** `V-config__80x24__de__light__help.png`
- **Proposed change:** Translate every description of the help.
- **Old id:** TE-265, OD-05
- **Evidence:** seen

### CR2-256 — German has two words, or two genders, for one thing: Finding, Task, Report, Token, Harness

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D024`, `N21`, `N22`, `D108`, `D130`, `D131`, `D132`, `D145`, `M-onboarding-harness.unknown`, `M-onboarding-harness.choose`, `M-onboarding-roles.review`, `M-onboarding-roles.consent` and 17 more (named in coverage.md)
- **How to reach it:** epic; epic findings; plan pause; chat; notice of several reports
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** one screen has the title `Prüfung der Befunde` and the choice `1) als Finding`; the epic view counts `Findings 3 neue` and its menu says `Prüfe die Befunde (3)`; `nach dem laufenden Task` beside `2 von 3 Aufgaben fertig`; `3 neue Reports` beside `7 ungelesene Berichte`; `Token` is das in one place and `einen Token` in another, `Harness` is ein and einen, and enrolling one is `eintragen` and `einschreiben`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:41: `Task` is Aufgabe, `Finding` is Befund; :183 the kind report is Bericht; :54 and :56 give the genders, das Token and der Harness
- **Picture:** `N21__80x24__de__dark.png`
- **Proposed change:** Write Befunde, Aufgabe and Berichte everywhere in German, das Token and der Harness, and one verb for enrolling.
- **Old id:** TE-192 (fixed; named because it is the same place), TE-243 (fixed; named because it is the same place), OD-23
- **Evidence:** seen

### CR2-257 — German names withdrawing a consent with three different words

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `D051`, `V-config-consents`, `M-onboarding-settings.withdraw`
- **How to reach it:** config consents, 4 row states
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** on one screen `Nimm zurück: 1-2`, `"nach Harnesses suchen" zurücknehmen?`, `Dieser Widerruf gilt maschinenweit, in jedem Projekt.`, `Entziehen? [Enter]   b) behalten`
- **Why it is wrong:** doc/design/shared/consents.adoc:308 decides `Nimm sie zurück` for the act; shared/texts-and-languages.adoc:97 asks one name per act. `Widerrufen` is the word for signing out a paired device (23-texts-settings.adoc:195), so the last question can be read as another act than the one chosen. English says `Withdraw` in all four places.
- **Picture:** `D051__80x24__de__dark.png`
- **Proposed change:** Say zurücknehmen in the prompt, the question, the line and the confirmation.
- **Old id:** none
- **Evidence:** seen

### CR2-258 — Ctrl+D in the settings is reported as a failure

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `d-machine-settings-ctrl-d`
- **How to reach it:** config, Ctrl+D, fully-onboarded
- **Size, language, mode:** 80x24 en (all walks of the group are 80 en)
- **What a person sees:** ✗ The input ended before a setting was chosen. Nothing was opened. / The condition was found on this machine or in the runtime's answer; no refusal code names it. / → Remove the condition the line above names, then run the command again. (exit 1)
- **Why it is wrong:** Every other dialogue takes Ctrl+D as leaving ("Left Q-007. Nothing was sent."), and in this one q leaves with exit 0. The person left on purpose, reads an error and is told to remove a condition that does not exist. Plain reading; the last two lines are those of CR2-216.
- **Picture:** `d-machine-settings-ctrl-d__80x24__en__dark__step-01.png`
- **Proposed change:** Treat Ctrl+D as q: say that the settings were left and nothing was opened.
- **Old id:** none
- **Evidence:** seen

### CR2-259 — Four dialogues are left without a word

- **Dimension:** UX
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `d-machine-settings-q`, `d-machine-settings-enter`, `d-machine-settings-ctrl-c`, `d-cancel-ctrl-d`, `d-chat-ctrl-c`, `d-find-q`, `d-find-ctrl-c`, `d-find-ctrl-d`, `u-ctrl-c-entry`, `u-ctrl-d-entry`, `c-tab-in-find`
- **How to reach it:** config: q, Enter, Ctrl+C; plan cancel: Ctrl+D; plan chat: Ctrl+C; find: q, Ctrl+C, Ctrl+D
- **Size, language, mode:** 80x24 en (all walks of the group are 80 en)
- **What a person sees:** "Reason  ›" and then nothing; "Open: 1-13   q) leave   ?   › q" and then nothing
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:43 q or Ctrl+C leaves "and says so in one line on both ways (`Left <dialogue>. Nothing was sent.`)". The same cancellation says it on q and Ctrl+C and is silent on Ctrl+D, so there the person cannot tell whether the plan was ended; the chat says that it stays on q and Ctrl+D and is silent on Ctrl+C.
- **Picture:** `d-cancel-ctrl-d__80x24__en__dark__step-01.png`
- **Proposed change:** Print the leaving line on q, Ctrl+C and Ctrl+D in every dialogue.
- **Old id:** TE-190
- **Evidence:** seen

### CR2-260 — The machine setup has no ecosystems, no kit and no format for diagrams

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Machine setup and settings
- **Screen and state:** `V-config`, `S38`
- **How to reach it:** pm-operator config; the seven steps of the onboarding
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Thirteen lines from Language to Cleanup, and seven steps from Language to Plans; none of the three is among them.
- **Why it is wrong:** UC-ONB-10 and UC-ONB-11 (use cases, 01-onboarding.adoc) and shared/kit.adoc:8, The Ecosystems, promise the choice of the ecosystems as a step and all three as settings. Plain reading: a person cannot make these choices here and is not told where.
- **Picture:** `V-config__80x24__en__dark__good.png`
- **Proposed change:** Build the three settings with the kit, or take them out of the use cases for the terminal.
- **Old id:** none
- **Evidence:** seen

### CR2-261 — Runtime acts answer with a bare status word

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-runtime-start`, `V-runtime-stop`, `V-runtime-upgrade`, `D149`
- **How to reach it:** runtime start; runtime stop --now; runtime upgrade --withdraw
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "runtime   running", "◐ runtime   stopping", "runtime   upgrade withdrawn", de "runtime   wird angehalten"
- **Why it is wrong:** 25-system.adoc:175,197,342 decide sentences, for example "✓ Runtime pm-mcpd 0.9.1 running since 14:13. 3 plans running again."; the person cannot tell whether the runtime was started now or ran already
- **Picture:** `V-runtime-start__80x24__en__dark__good.png`
- **Proposed change:** Print the decided sentences.
- **Old id:** TE-208
- **Evidence:** seen

### CR2-262 — After stopping now the client offers stop now and withdraw

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-runtime-stop`, `D149`
- **How to reach it:** runtime stop --now
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "runtime stop --now · runtime stop --withdraw" right below "◐ runtime   stopping" for a stop now; the ◐ is red, yellow for the drain
- **Why it is wrong:** The first is the act just done; the second is refused once the runtime has begun to stop (25-system.adoc:201). The person believes the stop can still be taken back
- **Picture:** `V-runtime-stop__80x24__en__dark__now.png`
- **Proposed change:** Offer neither after a stop now; print how to start again.
- **Old id:** TE-208
- **Evidence:** seen

### CR2-263 — Upgrade when done does not say that it waits, or for what

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D122`
- **How to reach it:** console: runtime upgrade, Enter
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "Chosen: Upgrade when done", "◐ Upgrading to 0.10.0", "runtime upgrade --now"
- **Why it is wrong:** 25-system.adoc:250-252 decides the steps and "◐ waiting for what runs · 1 left: build of fix-relay"; stop names 4 items left at this place and offers the withdraw, upgrade neither, though `runtime upgrade --withdraw` exists
- **Picture:** `D122__80x24__en__dark.png`
- **Proposed change:** Print the waiting line with what is left and offer --now and --withdraw as for stop.
- **Old id:** TE-208
- **Evidence:** seen

### CR2-264 — With LANG=C the longer signs tear lines and shift columns

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-reports`, `M-reports-and-system-reports.unread`, `M-reports-and-system-reports.all-read`, `V-reports-open`, `D111`, `M-reports-and-system-reports.completion-landed`, `M-reports-and-system-reports.completion-failed`, `D117`, `V-runtime-stop`, `V-runtime-uninstall`, `M-reports-and-system-cleanup.kept-items`, `V-cleanup` and 1 more (named in coverage.md)
- **How to reach it:** reports, reports open, cleanup --kept and refusals with LANG=C
- **Size, language, mode:** 80x24, en, LANG=C
- **What a person sees:** "relay-token-store started by relay-hardening." / ".."; "reports open rep-01" / "43"; "10:40 to 13:" / "20"; "runtim" / "e uninstall"; in cleanup --kept the row "2) <> relay-auth" stands one cell to the right of the others
- **Why it is wrong:** Plain reading: The same lines fit in UTF-8. The replacement signs ("...", "->", ">=", "<>") are longer than the signs they replace, so a line that fills 80 columns runs over the edge; a command to copy is split
- **Picture:** `V-reports__80x24__en__dark__lang-c__good.png`
- **Proposed change:** Count the width of the ASCII signs when a line is fitted and a column is padded.
- **Old id:** TE-241 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-265 — Help names no allowed values and offers levels that do not exist

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-config-language`, `V-config-harnesses`, `V-config-credentials`, `V-config-models`, `V-config-providers`, `V-config-consents`, `V-config-show`, `V-config-set`, `V-config-unset`, `V-catalogue`, `V-enrol-harness`, `V-roles-qualify` and 19 more (named in coverage.md)
- **How to reach it:** the --help of the aspects
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `--interface  Interface locale`, `--default  Default harness client ID`, `--consent  Grant consent for operation`; `config harnesses --help` offers `--project  The project whose own level is shown and changed`; --no-input is "Stop at a conflict instead of asking", "Do not prompt if choices needed", "Non-interactive mode"
- **Why it is wrong:** 02-levels.adoc:63 "A dash is not a level of that aspect: `config harnesses --project p` is refused"; plain reading: the person cannot find out which values are possible, while plan-defaults, documents, credentials and enrol-harness name them.
- **Picture:** `V-config-harnesses__80x24__en__dark__help.png`
- **Proposed change:** List the values of each option, drop --project where the aspect has no such level, and use one sentence for --no-input.
- **Old id:** TE-265, OD-05
- **Evidence:** seen

### CR2-266 — A finished plan without change says "no deliverables yet"

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D115`, `M-reports-and-system-reports.completion-nothing`
- **How to reach it:** plan report docs-typo
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "no deliverables yet: it ended in refine" under "no change"
- **Why it is wrong:** The scenario names no phase for this plan; "yet" promises deliverables for a plan that is over, and "refine" is a guess the person takes for a fact. shared/completion-report.adoc:52 keeps this text for a plan that ended before its outline
- **Picture:** `D115__80x24__en__dark.png`
- **Proposed change:** Say only "no deliverables" when the runtime names no phase.
- **Old id:** none
- **Evidence:** concluded

### CR2-267 — Opening a report about a plan lands on its epic

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `N28`
- **How to reach it:** overview, R, Enter on relay-token-store
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Enter on "relay-token-store started by…" opens "relay-hardening · epic", where relay-token-store is not listed
- **Why it is wrong:** Plain reading: The person looks for the plan that started and finds an epic without it and without a word why. The scenario has no such plan (mock), but the silent change of target is the client's
- **Picture:** `N28__120x40__en__dark.png`
- **Proposed change:** Open the plan, or say that it cannot be shown and that this is its epic.
- **Old id:** none
- **Evidence:** concluded

### CR2-268 — The token total has no label below the change map

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D114`
- **How to reach it:** plan report fix-relay --tokens
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** after the map: "≥ 412 k (≥ 380 k in · ≥ 32 k out) · 2 h 40 min, 10:40 to 13:20 · paused 20 min by you" with an empty label cell
- **Why it is wrong:** Every other line of the report has a label, the short report prints "Tokens" there, and 24-reports.adoc:164 has "tokens"; the total reads as part of the change map
- **Picture:** `D114__120x40__en__dark.png`
- **Proposed change:** Print the label Tokens in front of the total.
- **Old id:** none
- **Evidence:** seen

### CR2-269 — The parts of a token count are printed as 0 although they are served

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D114`
- **How to reach it:** plan report fix-relay --tokens --components; reports-and-system
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "execute    ≥ 241 k (≥ 222 k in · ≥ 19 k out)   3 not measured" and below it "input 0 · cache read 0 · cache write 0 · output 0 · reasoning 0"
- **Why it is wrong:** Plain reading: The parts contradict the sum in the line above them, and the mock serves them (310,000 input, 62,000 read from the cache). A person who looks for where the tokens went reads that nothing was counted. The option exists for this line alone.
- **Picture:** `D114__120x40__en__dark.png`
- **Proposed change:** Print the served parts, or say that they were not measured.
- **Old id:** none
- **Evidence:** seen

### CR2-270 — One end, two ages: "71 d ago" and "2 months ago"

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D114`, `D115`, `D116`, `D117`, `M-reports-and-system-reports.completion-landed`, `M-reports-and-system-reports.completion-nothing`, `M-reports-and-system-reports.completion-aborted`, `M-reports-and-system-reports.completion-failed`, `U027`
- **How to reach it:** reports, then plan report
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** report list "ended: merged (#214) … 2 months ago", completion report "merged · #214 · 71 d ago"; German report "71 d ago" too
- **Why it is wrong:** shared/texts-and-languages.adoc:255: from 30 days an age counts months; and German must not print "ago"
- **Picture:** `D115__80x24__de__light.png`
- **Proposed change:** Use the one age text of the catalogue in the head of the completion report.
- **Old id:** TE-253 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-271 — A system view that failed to load names no cause and offers keys that do nothing

- **Dimension:** UX
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `k-overview80-cap-s`, `k-overview120-cap-s`, `k-plan-cap-s`, `k-activity-cap-s`, `k-changes-cap-s`, `k-ended-cap-s`, `k-explorer-cap-s`, `s-sys-work`
- **How to reach it:** plan fix-relay, `S`; running-work, whose runtime serves no system view
- **Size, language, mode:** 80 and 120, en
- **What a person sees:** "› Failed to load the system view; reload with r." as a selected row, and the footer "↑↓ move   Enter open   a actions   q leave   w window   b by role   ? more"
- **Why it is wrong:** The failure names no cause and has no ✗, and the one key it asks for is not in the footer; the footer offers acts on nothing. Plain reading.
- **Picture:** `k-plan-cap-s__80x24__en__dark__step-01.png`
- **Proposed change:** Say why it failed with ✗, and show only the keys that work, r among them.
- **Old id:** TE-68 (fixed; named because it is the same place), TE-88, TE-95
- **Evidence:** seen

### CR2-272 — An unknown refusal sends the person to details that do not exist

- **Dimension:** UX
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-sweep`, `M-reports-and-system-cleanup.residues`, `V-epic-archive`, `U034`
- **How to reach it:** any verb whose refusal code the client does not know
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "The refusal carries a code this client does not know. → Update the client and try again; if the refusal stays, look at the details."
- **Why it is wrong:** Plain reading: Neither the code nor a command for the details is shown, so the advice cannot be followed. The refusal itself is a limit of the mock
- **Picture:** `V-sweep__80x24__en__dark__good.png`
- **Proposed change:** Print the code and name the command or file with the details.
- **Old id:** none
- **Evidence:** seen

### CR2-273 — After runtime stop two bare commands stand without a word

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-runtime-stop`, `D149`
- **How to reach it:** runtime stop --now; fully-onboarded
- **Size, language, mode:** all three
- **What a person sees:** "◐ runtime   stopping" and below it "runtime stop --now · runtime stop --withdraw"; de "◐ runtime   wird angehalten".
- **Why it is wrong:** Plain reading: nothing says what the two do, and the first is the command just run. "angehalten" is also the German word for a paused plan.
- **Picture:** `V-runtime-stop__80x24__en__dark__now.png`
- **Proposed change:** Print "runtime stop --withdraw keeps it running" and use one German word.
- **Old id:** TE-134
- **Evidence:** seen

### CR2-274 — The consent for the version check leaves out who is asked and what is sent

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-runtime-upgrade`, `D121`
- **How to reach it:** runtime upgrade --check
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** only "Check for a newer version?" and "y) yes   r) yes, and don't ask again   n) not now   ›"
- **Why it is wrong:** 25-system.adoc:235-238 decides three lines above the choice ("asks the organisation's registry…", "never sends anything about this machine beyond the request itself", "tokens none"); a person is asked to agree for good to something leaving the machine without being told what
- **Picture:** `V-runtime-upgrade__80x24__en__dark__check.png`
- **Proposed change:** Print the asks, never and tokens lines between the question and the choice.
- **Old id:** TE-204 (fixed; named because it is the same place)
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the question itself says that a newer version is looked for, so the person decides rightly; they only do not learn who is asked, that nothing about the machine is sent and that no tokens are used.

### CR2-275 — Cleanup prints raw step names in both languages

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-cleanup`, `M-reports-and-system-cleanup.idle`, `M-reports-and-system-cleanup.running`, `M-reports-and-system-cleanup.completed`
- **How to reach it:** cleanup with nothing due
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "temporary_files", "worker_directories", "stale_locks", "old_workspace_rows", "retired_lessons"
- **Why it is wrong:** 26-cleanup.adoc:152-156 decides "temporary files", "worker directories of ended jobs", "stale locks, fenced generations"…; the German screen shows the same English codes
- **Picture:** `M-reports-and-system-cleanup.idle__80x24__de__light.png`
- **Proposed change:** Use the catalogue texts for the steps.
- **Old id:** none
- **Evidence:** seen

### CR2-276 — German reports say "keine von dir angehalten" for no pause

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D115`, `D116`, `M-reports-and-system-reports.completion-nothing`, `M-reports-and-system-reports.completion-aborted`
- **How to reach it:** plan report docs-typo
- **Size, language, mode:** 80 de (all German sizes)
- **What a person sees:** "20 min, 10:40 bis 11:00 · keine von dir angehalten"
- **Why it is wrong:** shared/completion-report.adoc:138 decides that nothing is printed without a pause, and English prints nothing; the German words are no sentence
- **Picture:** `D115__80x24__de__light.png`
- **Proposed change:** Leave the pause out in German as in English.
- **Old id:** none
- **Evidence:** seen

### CR2-277 — German uses "angehalten" for paused and for the runtime stopping

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-system`, `V-runtime-stop`, `N28`, `N30`, `N31`, `D149`, `D119`
- **How to reach it:** system; the epic view; runtime stop --now
- **Size, language, mode:** de, all sizes
- **What a person sees:** "2 angehalten" (paused), "1 aufgehalten" (held), "‖ 0 pausiert", "runtime   wird angehalten" (stopping) beside "Stoppt, wenn fertig ist" and "pm [stoppt] ›"
- **Why it is wrong:** shared/texts-and-languages.adoc:135: one word per value; angehalten and aufgehalten differ by one syllable, and a stopping runtime looks merely paused
- **Picture:** `D149__80x24__de__light.png`
- **Proposed change:** Use pausiert for paused and stoppt for the runtime everywhere.
- **Old id:** none
- **Evidence:** seen

### CR2-278 — One stopping runtime is called draining, stopping and Stopping when done

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D118`, `M-reports-and-system-system.draining-signal`, `M-reports-and-system-system.draining`, `D016`, `D119`, `M-reports-and-system-system.force-stop`, `D120`
- **How to reach it:** runtime stop, 1) Stop when done; system; the console
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** system: `draining · 1 left`; console: `pm [stopping] ›` and `Stopping when what runs is done · 4 left`; refusal: `The drain was started by a signal`. German: `leert sich · 1 offen`, `stoppt`, `Stoppt, wenn fertig ist, was läuft`, `Die Leerung`
- **Why it is wrong:** plain reading: the person chose `Stop when done` and never met the word drain; in German nobody reads `leert sich` as stopping. doc/design/shared/system.adoc:184-190 gives draining and stopping two states, the prompt shows stopping for both
- **Picture:** `D118__80x24__en__dark.png`
- **Proposed change:** Say `stopping when done · 1 left` in the system view and in the refusal.
- **Old id:** none
- **Evidence:** seen

### CR2-279 — System help calls p "switch project", the footer "per project"

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `N29`
- **How to reach it:** overview, S, ?
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** overlay "p switch project", de "p wechsle Projekt"; footer of the same view "p per project", de "p pro Projekt"; after p at 80: "No project with running work; the view shows all projects."
- **Why it is wrong:** Two different acts for one key. The design defines p as "all projects or per project" (doc/design/terminal-client/25-system.adoc:140) and yet lists both texts
- **Picture:** `N29__80x24__en__dark.png`
- **Proposed change:** Use the footer's words in the overlay.
- **Old id:** none
- **Evidence:** seen

### CR2-280 — Reports does not open in a narrow window, and the reason is cut off

- **Dimension:** UX
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `S17`, `S27`
- **How to reach it:** pm-operator plans, then R, in a window of 60 columns; in the second case the state reports.empty
- **Size, language, mode:** 60x20 en
- **What a person sees:** "  The full-screen view needs 70 columns, this terminal has…" as the last line above the rule, under an overview that does not change
- **Why it is wrong:** The 70 columns are decided (15-overview.adoc:546). The line loses the one figure that differs from window to window, stands at the far end from where the person looks, and there is no other way to the reports named, though `reports` prints them at any width.
- **Picture:** `S17__60x20__en__dark.png`
- **Proposed change:** Say it in a line that fits 60 columns, and name `reports` as the way that works: "Reports needs 70 columns, here are 60; type reports".
- **Old id:** TE-293 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-281 — system --watch prints once and never again

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `o-te209-watch`
- **How to reach it:** system --watch, then the mock goes to system.draining, 6 seconds, Ctrl+C; reports-and-system
- **Size, language, mode:** 80x24, en
- **What a person sees:** The view of the running runtime stays as it was; no new print and no line that says it watches; Ctrl+C prints a bare "^C".
- **Why it is wrong:** doc/design/terminal-client/25-system.adoc:36 "`--watch` prints it again as figures change". The person watches a stopping runtime and reads old figures. Limit: the scenario schedules system.metrics and runtime.draining events, but the capture does not prove that they reached the client.
- **Picture:** `o-te209-watch__80x24__en__dark__step-02.png`
- **Proposed change:** Print the view again when the state or a figure changes, and say that it is watching and how to end it.
- **Old id:** TE-209
- **Evidence:** seen

### CR2-282 — status says running while the console says stopping

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `o-te215-draining`
- **How to reach it:** status; reports-and-system system.draining
- **Size, language, mode:** 80x24, en
- **What a person sees:** "runtime   running", "pid   none", "listener  unix", "socket    none", "started   none". The console's greeting in the same state (D016): "pm-mcpd 0.9.1 stopping", "Stopping when what runs is done · 1 left".
- **Why it is wrong:** doc/design/terminal-client/25-system.adoc:40: the runtime line of status carries the lifecycle state while there is one and names system for the rest. The person believes the runtime takes new work. "started none" beside "running" reads as a contradiction. mock: GET /api/v1/status keeps lifecycle_state running in this state and carries no pid; the greeting learns the state all the same.
- **Picture:** `o-te215-draining__80x24__en__dark__step-00.png`
- **Proposed change:** Print the lifecycle state in the runtime line, from the source the greeting uses, and leave out what is not known.
- **Old id:** TE-215
- **Evidence:** seen

### CR2-283 — Two unread reports are counted but cannot be reached full screen

- **Dimension:** UX
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `S17`, `N27`, `N66`, `D113`
- **How to reach it:** overview, R
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "Reports · 5 unread · 2 older" with five rows; no row and no key for the older two; printed `reports` and the console say "7 unread"
- **Why it is wrong:** Plain reading: The person cannot tell that the two are unread too, nor how to see them; the printed form names "2 older: reports --older"
- **Picture:** `S17__120x40__en__dark.png`
- **Proposed change:** Head the level with the total and add a last row that opens the older ones.
- **Old id:** TE-206
- **Evidence:** seen

### CR2-284 — The older page offers "read --all", which marks the first page

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-reports`
- **How to reach it:** reports --older
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** the page of 2 older reports ends with "reports read rep-0120 · reports read --all" under "Reports · 7 unread"
- **Why it is wrong:** 24-reports.adoc:28: --all reads the unread list first and marks the ids of that list, so the five newer reports the person is not looking at
- **Picture:** `V-reports__80x24__en__dark__older.png`
- **Proposed change:** Say on this page what --all marks, or offer the ids shown.
- **Old id:** none
- **Evidence:** concluded

### CR2-285 — A report's subject is cut although there is room

- **Dimension:** UX
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-reports`, `S17`, `N27`, `N66`, `D113`, `M-reports-and-system-reports.unread`, `M-reports-and-system-reports.all-read`
- **How to reach it:** reports; R in the overview, then ?
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** full screen at 80: "relay-docs waits: overlap… 2 months ago", de "ist beendet: zusamme…"; printed at 120, using only 80 columns: "relay-docs waits: overlap with relay-auth-v2…"; the `?` overlay repeats the cut text; "ended: merged (#214)     …" has an ellipsis with nothing cut
- **Why it is wrong:** What a plan waits for is the content of the report. The plan's name takes the room twice (its own cell and the subject), and the wide terminal is not used. 24-reports.adoc:41 shows the subject whole. Enter opens the epic, which gives the reason in full, so the person needs one step more.
- **Picture:** `S17__80x24__en__dark.png`
- **Proposed change:** Use the free width, drop the repeated plan name, wrap the subject in the details, and show the ellipsis only when text was cut.
- **Old id:** TE-225 (fixed; named because it is the same place)
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the kind of event stays readable and Enter leads to the epic, which names the plan waited for; the person only needs a step more.

### CR2-286 — The completion report names a decision and not its answer

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D116`, `D117`, `D111`, `V-plan-report`, `V-reports-open`, `M-reports-and-system-reports.completion-aborted`, `M-reports-and-system-reports.completion-failed`, `M-reports-and-system-reports.completion-landed`
- **How to reach it:** plan report relay-aborted; reports open; every completion report with decisions
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "Decisions      1 · Q-011 Withdraw the plan? (you, cli)"
- **Why it is wrong:** shared/completion-report.adoc:55 wants each decision "with its id, the answer, and how it was taken", and the mock serves the answers. For three of the four captured decisions the answer can be guessed from the rest of the report; for "Q-005 Pick transport (left to the plan)" it stands nowhere. The drawings at 24-reports.adoc:155 and completion-report.adoc:32 leave it out too and need the same correction.
- **Picture:** `D116__80x24__en__dark.png`
- **Proposed change:** Print the answer, for example "Q-005 Pick transport: sse (left to the plan)".
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: a person who catches up on an ended plan sees that a question was decided but not how; for three of the four decisions the rest of the report lets them infer it, for Q-005 "Pick transport (left to the plan)", the one they did not take themselves, they can only guess.

### CR2-287 — The printed cleanup job names no next act and no durations

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-cleanup`, `S44`, `D124`, `M-reports-and-system-cleanup.preview`, `M-reports-and-system-cleanup.items-25`
- **How to reach it:** cleanup at the shell
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** last line "Kept for good 4 (cleanup --kept) · last sweep today 03:00"; no --delete, --remind or --ignore
- **Why it is wrong:** 26-cleanup.adoc:63 has "durations 30 days, reminder 3 days" in this line, and the idle screen shows it; reports and system end with their next commands, the one screen that wants a decision does not
- **Picture:** `M-reports-and-system-cleanup.preview__80x24__en__dark.png`
- **Proposed change:** End the shell form with the three commands and add the durations.
- **Old id:** TE-220
- **Evidence:** seen

### CR2-288 — Ignoring the job counts 3 items of 20

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `U045`
- **How to reach it:** cleanup --ignore
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "3 items are kept for good" for a job of 12 plans, 2 epics, 5 read reports and 1 unenrolled project
- **Why it is wrong:** 26-cleanup.adoc:114 and :119 (Ask Me Again, Ignore): "20 items are kept for good" and "--ignore keeps every item of the job"; the person thinks the other 17 come back
- **Picture:** `U045__80x24__en__dark.png`
- **Proposed change:** Count every item of the job, as the summary does.
- **Old id:** none
- **Evidence:** concluded

### CR2-289 — A project's cleanup durations do not say which are its own

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D127`
- **How to reach it:** config cleanup --project pm-mcp-clients
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "1) Archived plans   after 30 days" with "d) remove its own values"
- **Why it is wrong:** 26-cleanup.adoc:198-199 (config cleanup --project) decides "own" or "← from machine" behind each value; without it nobody can tell what d) removes
- **Picture:** `D127__80x24__en__dark.png`
- **Proposed change:** Print the origin behind each duration.
- **Old id:** none
- **Evidence:** seen

### CR2-290 — System view by role keeps a model line of the old grouping

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `N31`
- **How to reach it:** overview, S, then b, then w
- **Size, language, mode:** 120 and 200 columns; at 80 the line stands below the edge
- **What a person sees:** after b and w: "Today · per role · 642 calls", "planner 164 calls", "implementer 478 calls", and still "codex:gpt-5 12 calls tokens not measured: not reported by codex 1 error"
- **Why it is wrong:** 164 + 478 = 642, so the codex line is left over from "Last hour · per model" and is counted twice; the person reads codex as a role with an error today. The printed `system --by role` has no such line. Plain reading
- **Picture:** `N31__120x40__en__dark.png`
- **Proposed change:** Redraw all lines of the Models figure when the grouping or the window changes.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person reads one extra line with 12 calls of the last hour among the roles of today; the totals above it are right.

### CR2-291 — The lifecycle state scrolls away before it can be read

- **Dimension:** UX
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `D118`, `M-reports-and-system-system.draining`, `M-reports-and-system-system.draining-signal`, `M-reports-and-system-system.stopped`, `M-reports-and-system-system.restarting`, `M-reports-and-system-system.force-stop`
- **How to reach it:** system while the runtime stops or upgrades
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** the first printed line "draining · 1 left", "stopped", "upgrading" or "stopping" is above the screen; what stays visible equals the running state
- **Why it is wrong:** The one thing that differs is off the screen, and the last line offers no hint, so at 80x24 five states look the same. 25-system.adoc:76 puts it first; nothing repeats it at the end
- **Picture:** `M-reports-and-system-system.draining__80x24__en__dark.png`
- **Proposed change:** Repeat the lifecycle state in the last line beside the next commands.
- **Old id:** none
- **Evidence:** seen

### CR2-292 — Client verbs name neither the harnesses nor the next step

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-client-status`, `V-client-install`, `V-client-update`, `V-client-remove`
- **How to reach it:** client status; client install --help
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "No client bundles installed."; "[<harnesses>...]" without the ids and without what happens when none is given
- **Why it is wrong:** Plain reading: the person has to guess both the command that installs a bundle and the word to type.
- **Picture:** `V-client-status__80x24__en__dark__good.png`
- **Proposed change:** Add "→ client install claude" to the empty answer and list the ids and the default in the help.
- **Old id:** none
- **Evidence:** seen

### CR2-293 — answer <n> refuses a line number of the needs list it offers

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N37`
- **How to reach it:** needs, then answer 4; running-work
- **Size, language, mode:** all three
- **What a person sees:** The list closes with the rule that answer <n> acts on line n; "answer 4" (line 4 is a Fix) gives "✗ No decision or waiver request called 4" / "No open decision or waiver request carries the id 4." / "→ Check the id, or list the open ones with questions."
- **Why it is wrong:** terminal-client/04-console.adoc:122 "answer <n>, plan <n> and plan resolve <n> take the number of a row in place of its id"; terminal-assessment-2026-12.adoc:1551 "answer <n> acts on line n". The person followed the printed line and is told the thing does not exist.
- **Picture:** `N37__80x24__en__dark.png`
- **Proposed change:** Take the number for every row, or answer with the command that row 4 needs (plan ... or plan resolve ...).
- **Old id:** AD-109
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person follows the printed rule and is refused with a wrong reason (a line number read as an id), but the right command, plan session-log, stands on line 4 itself, so they can go on.

### CR2-294 — answer 2 without a list: "out of date" and "(unknown)"

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N38`
- **How to reach it:** answer 2 at a fresh console; running-work
- **Size, language, mode:** all three
- **What a person sees:** "✗ The numbers of the list are out of date" though none was printed; "Here is the list again: use its number, or the id (unknown)." / "(unbekannt)". At 80 columns the title scrolls off above the reprinted list.
- **Why it is wrong:** terminal-assessment-2026-12.adoc:1554-1559 (the texts of the stale number); "(unknown)" is a placeholder that found no value.
- **Picture:** `N38__80x24__en__dark.png`
- **Proposed change:** Use its own text when no list was printed, drop the parenthesis, and print the refusal below the list.
- **Old id:** none
- **Evidence:** seen

### CR2-295 — Revoking this machine's browser is not marked as such

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D142`
- **How to reach it:** web devices revoke 1; onboarding, dev-1 paired_by open
- **Size, language, mode:** all three
- **What a person sees:** "Revoke Firefox on mbp-oliver? (dev-1) It is signed out at once; its open pages close with the reason."
- **Why it is wrong:** terminal-client/08-transcripts-later.adoc:332 "It is the browser you are using on this machine: its pages close and show the pairing page; a new code pairs it again" and :345 "The browser the console's entry paired or last opened on this machine is named when it is revoked".
- **Picture:** `D142__80x24__en__dark.png`
- **Proposed change:** Print the designed sentence for the browser the entry paired.
- **Old id:** none
- **Evidence:** seen

### CR2-296 — web devices revoke 99 asks for the position it was given

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-web-devices`
- **How to reach it:** web devices revoke 99; onboarding
- **Size, language, mode:** all three
- **What a person sees:** "revoke requires a device id or a list position <n>, --others, or --all"
- **Why it is wrong:** plain reading: 99 is a list position. The person is not told that the list has only three entries.
- **Picture:** `V-web-devices__80x24__en__dark__wrong.png`
- **Proposed change:** Say "No paired device 99; the list has 3. → web devices".
- **Old id:** none
- **Evidence:** seen

### CR2-297 — web enable and web disable do not say what they did

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-web-enable`, `V-web-disable`, `D036`
- **How to reach it:** web enable; web disable; web enable --port 99999
- **Size, language, mode:** all three
- **What a person sees:** "web       enabled (loopback), port 63413, open" for both verbs: no ✓, no URL, "enabled" and "open" side by side. After web disable it still says "enabled ... open", exit 0; port 99999 is taken without a word.
- **Why it is wrong:** plain reading. mock: that the state stays enabled and that port 99999 is accepted is the static answer of the mock; the client prints it without noticing that it contradicts the verb.
- **Picture:** `V-web-disable__80x24__en__dark__good.png`
- **Proposed change:** End with a result line: "✓ Web access on http://..." or "✓ Web access closed", and say it when the runtime still reports it open.
- **Old id:** none
- **Evidence:** seen

### CR2-298 — Printed lines tear words, figures and commands at the terminal edge

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-system`, `U043`, `D118`, `M-reports-and-system-system.running`, `M-reports-and-system-system.draining`, `M-reports-and-system-system.draining-signal`, `M-reports-and-system-system.stopped`, `M-reports-and-system-system.restarting`, `M-reports-and-system-system.force-stop`, `V-reports-read`, `V-reports-open`, `V-runtime` and 223 more (named in coverage.md)
- **How to reach it:** system, runtime stop, plan report, refusals, printed
- **Size, language, mode:** 80x24, en and de; single lines at 120
- **What a person sees:** "≥ 5" / "30 k out)", "410 k ou" / "t)", "≥ 1." / "0 k out)", "11:1" / "2", "pm-operator r" / "untime start.", "cle" / "anup --release", de "trägt di" / "ese"; the rest starts in column 0
- **Why it is wrong:** A figure split inside the number reads as another one ("≥ 5" and "30 k"), and a command split inside a word has to be put together by eye. No character is lost, and what is copied stays whole. Plain reading.
- **Picture:** `V-system__80x24__en__dark__good.png`
- **Proposed change:** Wrap printed lines at blanks to the terminal width and indent the continuation under the value.
- **Old id:** TE-63, TE-187, TE-205, TE-221, AD-99, AD-101
- **Evidence:** seen, reproduced twice; lowered from major at the second look: every character is still there and a copied command stays whole, so it is slow and ugly to read, but nobody is kept from the task.

### CR2-299 — web prints a paragraph of commands instead of the ways in

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-web`, `N46`
- **How to reach it:** web
- **Size, language, mode:** all three
- **What a person sees:** A running paragraph of sub-commands; no URL, no code, no paired browser.
- **Why it is wrong:** terminal-client/01-commands.adoc:168 and :185: web shows the ways in again; the entry (U002) shows them as a numbered list.
- **Picture:** `V-web__80x24__en__dark__good.png`
- **Proposed change:** Print URL, paired browser and code as the entry does, then the sub-commands as a list.
- **Old id:** TE-140
- **Evidence:** seen

### CR2-300 — Pairing QR shows 127.0.0.1 without saying "this machine only"

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-web-pair`, `N45`, `U003`, `D034`
- **How to reach it:** web pair --label phone; web qr
- **Size, language, mode:** all three
- **What a person sees:** QR code with "http://127.0.0.1:52552/pair#code=KXQB-MRTN"; no word that another device cannot reach it; the label "phone" is not repeated.
- **Why it is wrong:** terminal-client/05-transcripts-entry.adoc:143 "the URL the runtime answers a pairing with is the loopback one, which no other device reaches". A person who scans it with a phone gets a dead page and no reason.
- **Picture:** `N45__80x24__en__dark.png`
- **Proposed change:** Add one line: reachable on this machine only; web enable --lan opens it for a phone.
- **Old id:** none
- **Evidence:** concluded

### CR2-301 — Find field names neither Enter nor Esc

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N39`, `N40`, `D032`
- **How to reach it:** / at the prompt
- **Size, language, mode:** all three
- **What a person sees:** "Go to work by name" / "A part of an id or a title, or a pull request number  ›"; the match list asks "Open a match: 1–10, or q to leave."
- **Why it is wrong:** terminal-client/04-console.adoc:34 "Esc leaves the field with nothing sent": the screen does not say it; everywhere else the way out reads "q) leave".
- **Picture:** `N39__80x24__en__dark.png`
- **Proposed change:** Add "Enter searches · Esc leaves" and use the q) leave form in the match list.
- **Old id:** none
- **Evidence:** seen

### CR2-302 — Needs list: age cut, nothing bold to find the number by

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N36`, `N37`, `N38`
- **How to reach it:** ! or needs; running-work
- **Size, language, mode:** all three
- **What a person sees:** Every row ends in "70 d …" / "70 T …"; numbers, acts and ids in plain weight.
- **Why it is wrong:** terminal-assessment-2026-12.adoc:1550 "the number in bold", :1597 (bold for what is typed); terminal-client/03-dialogues.adoc:308 "Nothing is cut that ? cannot show", and a printed list has no ?.
- **Picture:** `N36__80x24__en__dark.png`
- **Proposed change:** Print the number and the act bold and drop the second unit of the age instead of cutting it.
- **Old id:** TE-62, AD-104, AD-105, AD-132
- **Evidence:** seen

### CR2-303 — Refusals have five shapes, most without mark or fix

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-projects`, `V-project-add`, `V-client-install`, `V-client-update`, `V-client-remove`, `V-credentials-status`, `V-credentials-rotate`, `V-credentials-verify`, `V-credentials-remove`, `V-credentials-migrate`, `V-accept-edit-enrolment`, `V-answer` and 59 more (named in coverage.md)
- **How to reach it:** the verbs with a wrong or missing argument
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "Pilot choice required (--pilot)"; "Store not found: nope" for a project; "No entry nope exists; credentials set enters a new token."; "Missing required parameter: '<store>'", in English under German too
- **Why it is wrong:** 03-dialogues.adoc:296: a refusal is a ✗ line with title, cause and the fix after →; :301: "Needs a choice: …". `project favourite nope` shows the right form.
- **Picture:** `V-credentials-migrate__80x24__de__light__good.png`
- **Proposed change:** Print every refusal in the one form, in the interface language, naming what was typed and the command that helps.
- **Old id:** TE-153 (fixed; named because it is the same place), TE-292 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-304 — Fixes in the shell name console verbs without pm-operator

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S45`, `V-web-devices`, `D141`
- **How to reach it:** plan nope; web devices
- **Size, language, mode:** all three
- **What a person sees:** "... plans or needs"; "act on one: web devices revoke <n>"
- **Why it is wrong:** S48 and D001 print "pm-operator plans --help" and "pm-operator config language" for the same situation; typed as shown, "web" and "plans" are no shell commands. (terminal-client/08-transcripts-later.adoc:321 shows the line inside the console.)
- **Picture:** `S45__80x24__en__dark.png`
- **Proposed change:** Prefix pm-operator when the verb was run from the shell.
- **Old id:** TE-135 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-305 — --tui on a dumb terminal opens the prompt without a word

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-ROOT`
- **How to reach it:** pm-operator --tui with TERM=dumb
- **Size, language, mode:** 80x24, TERM=dumb, en
- **What a person sees:** the greeting, then `pm !18 ›`; `plans` in the same terminal prints "This terminal cannot draw the full-screen view (dumb terminal); here is the scrollback instead." and the tree
- **Why it is wrong:** doc/design/terminal-client/01-commands.adoc:24: `--tui` is "the full-screen overview at once, as `plans`". The person asked for the overview, gets a prompt that waits, and is not told why.
- **Picture:** `V-ROOT__80x24__en__dark__term-dumb__tui.png`
- **Proposed change:** Print the same reason and the same tree as plans does, and end.
- **Old id:** none
- **Evidence:** seen

### CR2-306 — pm-operator without a terminal ends without a word

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `p-bare`
- **How to reach it:** pm-operator with stdout, stderr and stdin not a terminal, running-work
- **Size, language, mode:** pipe, en
- **What a person sees:** nothing on stdout, nothing on stderr, exit 0
- **Why it is wrong:** The other verbs that need a terminal say so ("The full-screen view needs an interactive terminal; here is the scrollback instead.", "This process is not attached to an interactive terminal."). Here a job or a remote shell without a terminal looks like a success that did something. Exit 0 is the rule for the console (doc/design/terminal-client/01-commands.adoc:272); the silence is stated nowhere, and doc/claude_review/ux/terminal-assessment-2026-12.adoc:1648 says that the console works without a terminal.
- **Picture:** `p-bare__120x40__en__dark__pipe.png`
- **Proposed change:** Say on stderr that the console needs a terminal and name status and --help.
- **Old id:** none
- **Evidence:** seen

### CR2-307 — The entry question offers ? and then explains nothing

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D038`
- **How to reach it:** ? at "Where do you want to set it up?"; entry.unonboarded
- **Size, language, mode:** all three
- **What a person sees:** "Nothing more is explained here; choose one of the keys."
- **Why it is wrong:** plain reading: the prompt offers "?" as a way to learn the difference between the web app and the terminal, and the answer turns the person away.
- **Picture:** `D038__80x24__en__dark.png`
- **Proposed change:** Say in two lines what each choice does, or leave ? out of this prompt.
- **Old id:** TE-30
- **Evidence:** seen

### CR2-308 — Enter opens a project setup without naming it as one

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N33`, `D031`
- **How to reach it:** Enter at the empty prompt with an open project setup; running-work, projects-and-start
- **Size, language, mode:** all three
- **What a person sees:** "pm ›" then "[2/10] Identity · The project's name", "Id (used in commands, never changes): cui-parent", "Record this choice? [Enter]   q) leave". The greeting before it names no open setup, and the step line does not say what is being set up.
- **Why it is wrong:** terminal-client/03-dialogues.adoc:29 "a run on a project or a plan adds its level (Models · project pm-mcp-clients · …)"; Enter continuing the setup is decided (04-console.adoc:32). A second Enter records a choice.
- **Picture:** `D031__80x24__en__dark.png`
- **Proposed change:** Add the level to the step line ("Setup · project cui-parent · [2/10] ...") and name the open setup in the greeting.
- **Old id:** none
- **Evidence:** seen

### CR2-309 — The native binary writes German dates and numbers in the English way

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D019`, `D020`, `D116`, `D145`, `V-epic`, `V-system`
- **How to reach it:** the native binary under de_DE.UTF-8: system; epic relay-hardening; plan report relay-aborted; the console with unread reports
- **Size, language, mode:** 80x24 de, native binary
- **What a person sees:** "5 ungelesene Berichte seit 15. Oct", "Tokens ≥ 3.86 Mio. (≥ 3.52 Mio. rein", "gibt 1.9 GB frei"; the same client on a JVM writes "15. Okt.", "3,86 Mio.", "1,9 GB"
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:349: a count is written "with the decimal separator of the interface language (`1.24`, `1,24`)", and :272 gives the date as "`16. Okt., 11:25`". The point stands for thousands in German, and "Oct" is no German month. It is the native binary that people get.
- **Picture:** `V-system__80x24__de__dark__native__good.png`
- **Proposed change:** Give the native binary the formats of every interface language, and look at a German date and a German number of the binary in a test.
- **Old id:** none
- **Evidence:** seen

### CR2-310 — German [aktualisiert] reads as already done

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D017`
- **How to reach it:** the prompt while an upgrade runs; system.restarting
- **Size, language, mode:** 80x24 de
- **What a person sees:** "pm-mcpd 0.9.1 aktualisiert" and "pm [aktualisiert] ›"
- **Why it is wrong:** plain reading: "aktualisiert" is both "is upgrading" and "upgraded"; English says "upgrading". (terminal-client/25-system.adoc:299 decides the word; the finding is against it.)
- **Picture:** `D017__80x24__de__light.png`
- **Proposed change:** "wird aktualisiert".
- **Old id:** none
- **Evidence:** seen

### CR2-311 — Completion candidates lack title, state or order

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S04`, `S06`, `S07`
- **How to reach it:** Tab after "plan ", "answer Q-", "plans --project "
- **Size, language, mode:** all three
- **What a person sees:** Q-015, Q-016, Q-031 only "(waiting for you)"; "pm-mcp-clients (pm-mcp-clients)"; plans after the waiting one in alphabetical order, paused between running ones, no state glyph.
- **Why it is wrong:** terminal-assessment-2026-12.adoc:1563-1565 "the id, its title and its state glyph and word, what waits for the person first, then what runs, then the rest"; terminal-client/04-console.adoc:273.
- **Picture:** `S06__80x24__en__dark.png`
- **Proposed change:** Show the title and the state glyph and sort waiting, running, rest.
- **Old id:** TE-121, AD-115, AD-116
- **Evidence:** seen

### CR2-312 — Headings of the completion do not say what the list is

- **Dimension:** ambiguity
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S03`, `S08`
- **How to reach it:** Tab on an empty line; plsn Tab
- **Size, language, mode:** all three
- **What a person sees:** S08: heading " … what to do" above the suggestions for a mistyped verb; S03: a heading that starts with a blank and no verb.
- **Why it is wrong:** terminal-assessment-2026-12.adoc:1708 operator.completion.heading.typo = "did you mean" / "meintest du".
- **Picture:** `S08__80x24__en__dark.png`
- **Proposed change:** Print "did you mean" / "meintest du", and a heading of its own for the empty line.
- **Old id:** TE-125 (fixed; named because it is the same place), AD-117, AD-199
- **Evidence:** seen

### CR2-313 — Tab asks a question in English instead of listing

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S03`, `S04`
- **How to reach it:** Tab on an empty line; Tab after "plan "; running-work
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** "JLine terminal: do you wish to see all 30 possibilities (31 lines)?", in the German console too; no key is named.
- **Why it is wrong:** terminal-assessment-2026-12.adoc:1566-1568 (candidates appear grouped with headings "in the product's language"). The person sees no candidate, must guess y or n, and meets a foreign product name.
- **Picture:** `S03__80x24__de__light.png`
- **Proposed change:** List as many candidates as fit with a line for the rest, or ask in the console's language with its keys.
- **Old id:** TE-121, AD-113, AD-117
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person has to guess that y shows the list, and a German reader meets an English sentence; nothing is lost.

### CR2-314 — With NO_COLOR the list of candidates is still coloured

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S05`, `S06`, `S07`, `S08`
- **How to reach it:** NO_COLOR=1 pm-operator, then Tab after config, answer Q-, plans --project, or a mistyped verb
- **Size, language, mode:** 80x24 en, NO_COLOR=1
- **What a person sees:** The typed letters in cyan and the descriptions in bright black, as without NO_COLOR; everything else on the screen has no colour.
- **Why it is wrong:** terminal-assessment-2026-12.adoc:1646 (agreed): "NO_COLOR. No colour; bold and reverse stay". Bright black is hardly readable on some dark backgrounds, which is why a person sets the variable.
- **Picture:** `S06__80x24__en__dark__no-color.png`
- **Proposed change:** Draw the list without colour when NO_COLOR is set.
- **Old id:** AD-119, AD-144, AD-155
- **Evidence:** seen

### CR2-315 — At 80 columns the completion list leaves out its end

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `c-empty`, `c-empty-de`, `c-plan`, `c-plan-de`, `c-help`, `c-help-de`, `s-tab-third`, `s-tab-120`
- **How to reach it:** Tab, Tab on the empty line, after "plan " and after "help " (the second Tab answers the library's question with yes); running-work decisions.open
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** After "plan " the question promised "all 28 possibilities (30 lines)"; the screen shows 22 and ends at "findings", with the prompt below it. On the empty line 23 of 30 are shown. A third Tab opens a menu that ends with ">....". At 120x40 all 28 stand there.
- **Why it is wrong:** doc/design/terminal-client/04-console.adoc:274: Tab at the empty prompt "lists the verbs". `pause`, `report`, `resolve`, `settings`, `start` and `watches` are never written, so scrolling back does not bring them. The number was named just before and a typed letter goes on, so a person can still find them.
- **Picture:** `c-plan__80x24__en__dark__step-02.png`
- **Proposed change:** Show as many candidates as fit and close with a line such as "6 more: type a letter", or page through the list.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: at 80x24 the person does not see six verbs of plan (start and resolve among them) in the list, but the count was named just before, the alphabet visibly stops at f, and a further Tab or a typed letter goes on.

### CR2-316 — On TERM=dumb Tab does nothing and says nothing

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `c-dumb`
- **How to reach it:** Tab after "plan " with TERM=dumb; running-work
- **Size, language, mode:** 80x24, en, TERM=dumb
- **What a person sees:** "pm !18 › plan" stays as it is; no list, no line.
- **Why it is wrong:** For the history search the design has a line for this terminal (doc/design/terminal-client/04-console.adoc:468 "History search is not available on this terminal; use Up and Down."); for Tab there is none, so the person cannot tell a dead key from "nothing fits". On the same screen the breakdown is printed although it does not fit the line ("3 mac" / "hine"; 04-console.adoc:26 "when something waits and the line fits").
- **Picture:** `c-dumb__80x24__en__dark__term-dumb__step-01.png`
- **Proposed change:** Print one line that Tab does not complete on this terminal and that help lists the verbs.
- **Old id:** TE-234
- **Evidence:** seen

### CR2-317 — After a sub-verb Tab offers options only and types dashes

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `c-plan-pause`, `c-plan-pause-de`, `c-plan-pause-f`, `c-plan-pause-f-de`, `c-epic-next`, `c-epic-next-de`, `c-devices`, `c-devices-de`, `c-credentials-set`, `c-credentials-set-de`, `c-config-set`, `c-config-set-de` and 4 more (named in coverage.md)
- **How to reach it:** Tab after "plan pause ", "plan pause f", "epic next ", "web devices revoke ", "credentials set ", "config set ", "lesson check ", "answer Q-007 "
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** "plan pause " becomes "plan pause --" and lists five options, no plan. "plan pause f" offers "--after-phase" and "--after-task", not fix-relay; the next Tab replaces the f: "plan pause --after-phase".
- **Why it is wrong:** doc/design/terminal-client/04-console.adoc:273: Tab completes the ids of questions, projects, plans, epics and reports; "plan pause" and "epic next" need such an id (01-commands.adoc:61, :72). The person has to delete the dashes and type the id by hand. For a device, a credential, a configuration key and a lesson the design promises nothing (plain reading: the one thing the verb needs is not offered).
- **Picture:** `c-plan-pause-f__80x24__en__dark__step-01.png`
- **Proposed change:** Offer the ids first wherever a verb takes one, match typed letters against the start of a candidate, and add no dash before one is typed.
- **Old id:** TE-121
- **Evidence:** seen

### CR2-318 — Tab offers system --by two values it does not have, and it takes them in silence

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `c-system-by`, `c-system-by-de`, `s-by-epic`
- **How to reach it:** Tab after "system --by "; a second Tab writes "system --by epic"
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** "epic (Group the running work by epic)   plan (Group the running work by plan)"
- **Why it is wrong:** doc/design/terminal-client/25-system.adoc:23 "[--by model|role]", and `system --help` says "Group metrics by model or role". Both offered values are wrong and both right ones are missing. `system --by epic` is not refused: it ends with exit code 0 and prints the grouping per model.
- **Picture:** `c-system-by__80x24__en__dark__step-01.png`
- **Proposed change:** Complete `model` and `role` after `system --by`, and refuse any other value with the two that exist.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: the person picks an offered value and gets the default grouping without being told; the heading "per model" shows it, and nothing is changed or lost.

### CR2-319 — The second Tab picks an option and drops headings and order

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `c-answer`, `c-answer-de`, `c-epic`, `c-epic-de`, `c-reports-open`, `c-reports-open-de`, `c-config`, `c-config-de`, `c-project`, `c-project-de`, `c-web`, `c-web-de` and 4 more (named in coverage.md)
- **How to reach it:** Tab, Tab after "answer ", "epic ", "reports open ", "config ", "project ", "web ", "runtime "
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** First Tab after "answer ": heading "answer <id> open an open decision (waiting first)" with Q-009 on top. Second Tab: the line reads "answer --action", the options stand first, the ids last, both headings are gone. "reports open " gives "reports open --help", "epic " gives "epic --all".
- **Why it is wrong:** doc/design/terminal-client/04-console.adoc:273 and doc/claude_review/ux/terminal-assessment-2026-12.adoc:1564-1567: what waits for the person comes first, under headings. The list changes its order while the person reads it, and the key that should take the first id takes an option.
- **Picture:** `c-answer__80x24__en__dark__step-02.png`
- **Proposed change:** Keep headings and order while choosing, and start with the first id or sub-verb; options last.
- **Old id:** none
- **Evidence:** seen

### CR2-320 — The right arrow in the history search leaves "OC" on the prompt

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `s-g5-search`
- **How to reach it:** console, Ctrl+R, sta, Right
- **Size, language, mode:** 80x24 en
- **What a person sees:** "reverse search: sta"; after Right the prompt reads "OC", the found command is gone.
- **Why it is wrong:** plain reading; doc/design/terminal-client/04-console.adoc:268 (history of the prompt). Right is the usual key to take a match and go on editing; here the match is lost and the rest of the key code becomes the command. The arrow was sent as ESC O C, the form the full-screen views accept.
- **Picture:** `s-g5-search__80x24__en__dark__step-03.png`
- **Proposed change:** Let the arrow keys take the found command to the prompt.
- **Old id:** none
- **Evidence:** seen

### CR2-321 — Report notice names neither the plan nor its command

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `U011`
- **How to reach it:** report.sent rep-0150; reports.unread
- **Size, language, mode:** all three
- **What a person sees:** "▪ plan: ended: merged (#220)"
- **Why it is wrong:** terminal-client/24-reports.adoc:84 "▪ fix-relay: Ended: merged (#214) · reports open rep-0142". The id rep-0150 is in the event. mock: the subject text and the missing plan name come from the event.
- **Picture:** `U011__80x24__en__dark.png`
- **Proposed change:** End the line with "reports open rep-0150" and use the report's own title.
- **Old id:** none
- **Evidence:** seen

### CR2-322 — Notice of several reports prints a raw data structure

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D145`
- **How to reach it:** report.sent with count 3 and a workspace scope
- **Size, language, mode:** all three
- **What a person sees:** "▪ 3 new reports · {kind=workspace, project_id=pm-mcp-clients} · reports"
- **Why it is wrong:** terminal-client/24-reports.adoc:88 "▪ 3 new reports · relay-hardening · reports". The scope has the same shape as in the scenario's own events (reports-and-system.json:1342 ff.); the count field is the capture's.
- **Picture:** `D145__80x24__en__dark.png`
- **Proposed change:** Print the project's name.
- **Old id:** none
- **Evidence:** seen

### CR2-323 — help lists tui as a shell verb and web twice

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S09`
- **How to reach it:** help; running-work
- **Size, language, mode:** all three
- **What a person sees:** tui stands under the verbs "in the console and as direct verbs"; web stands both there and under the console-only ones; group headings are indented like entries.
- **Why it is wrong:** terminal-client/01-commands.adoc:185: web, !, tui, help, exit "exist only inside the console and are not shell verbs".
- **Picture:** `S09__80x24__en__dark.png`
- **Proposed change:** Put tui under console only, web once, and the headings bold at the margin.
- **Old id:** none
- **Evidence:** seen

### CR2-324 — Exit hint counts waiver requests as questions

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N35`, `D039`
- **How to reach it:** exit; running-work decisions.open
- **Size, language, mode:** all three
- **What a person sees:** "8 questions stay open"; the window title in the same moment says "6 questions · 2 waiver requests".
- **Why it is wrong:** two figures for one thing in one console; terminal-client/04-console.adoc:49 ff. keeps question and waiver request apart.
- **Picture:** `N35__80x24__en__dark.png`
- **Proposed change:** Say "6 questions and 2 waiver requests stay open".
- **Old id:** none
- **Evidence:** seen

### CR2-325 — The greeting's advice cannot help directly after opening

- **Dimension:** correctness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S01`, `S02`, `S03`, `S04`, `S05`, `S06`, `S07`, `S08`, `S09`, `S10`, `S11`, `S12` and 39 more (named in coverage.md)
- **How to reach it:** every console with an older client
- **Size, language, mode:** all three
- **What a person sees:** "The runtime runs 0.9.1, this console 0.1.0-SNAPSHOT. Leave it and open pm-operator again."
- **Why it is wrong:** terminal-client/25-system.adoc:255 and :385-386 decide the text for a console left open across an upgrade; at a fresh start the same program starts again with the same version. The version pair is the capture's.
- **Picture:** `S01__80x24__en__dark.png`
- **Proposed change:** At the start say that this pm-operator is older and how it is updated; keep the present text for a running console.
- **Old id:** none
- **Evidence:** seen

### CR2-326 — The list of offered keys leaves out keys that work

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `d-chat-unknown`, `d-chat-b`, `d-machine-settings-unknown`, `d-runtime-stop-unknown`, `d-project-add-unknown`, `d-waiver-unknown`, `d-waiver-h`, `d-pause-unknown`
- **How to reach it:** any key that is not offered, at each dialogue
- **Size, language, mode:** 80x24 en (all walks of the group are 80 en)
- **What a person sees:** chat "zzz is not offered here: r, q, ?" (Enter accepts); settings "1-13, q" (the prompt offers ?); runtime stop "1-2, q, k" (Enter and ? work); project add "1, q, ?" (the prompt says [Enter], 1 stands nowhere); waiver "Type y, d or l." for any key (? and q work, the wrong key is not named); pause "1-3, q, ?" (Enter works); whole only in the decision and the start: "Enter, 1-3, w, m, h, x, l, ?, q"
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:53 the line names what the state offers. In the chat a person who mistyped is told that rejecting or leaving is all there is, though Enter accepts. (CR2-231 has the settings' missing ? for `?1` only, CR2-251 the 1 of the project setup in the text of ?.)
- **Picture:** `d-chat-unknown__80x24__en__dark__step-01.png`
- **Proposed change:** Build the line in every dialogue as the decision does, from the keys the prompt shows, Enter included.
- **Old id:** none
- **Evidence:** seen

### CR2-327 — A change of the window size moves the selection to another entry

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `rs-grow`, `rs-shrink`
- **How to reach it:** plans, j, then make the window narrower than 120 columns (or wider and narrower again)
- **Size, language, mode:** 120x40 to 80x24, en, native binary
- **What a person sees:** at 120x40 the bar stands on "1 Waive … Fix Relay Transport", under "Decide · 8"; at 80x24 it stands on "2 Review        2 Relay Hardening"
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:328 and :683 keep the selection by the id of its row, and :658 keeps it "on the selected item, wherever its row moves". The bar keeps the number of its line instead: a person who only drags the window finds another entry selected, and Enter then opens the reviews and not the decision. Seen in both recordings that pass from 120 to 80 columns. From 80 to 60 columns, where the lines are the same, the bar stays right.
- **Picture:** `rs-shrink__80x24__en__dark__native__step-02.png`
- **Proposed change:** Keep the entry selected, or the group that holds it when the narrow form shows groups only.
- **Old id:** none
- **Evidence:** seen

### CR2-328 — Without a runtime the prompt names no way to get it back

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `u-lose-prompt`
- **How to reach it:** (console), lose the runtime, Enter, status; running-work
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "The setup of ent-cui could not be read.", then "runtime   not running", under "pm ✗ reconnecting ›"
- **Why it is wrong:** doc/design/terminal-client/25-system.adoc:281 has the text for it: "The runtime is not running. pm-operator runtime start starts it." The console waits for a runtime that nobody starts (04-console.adoc, Connection: its own reads never start it), and the first line blames a setup under its internal id.
- **Picture:** `u-lose-prompt__80x24__en__dark__step-04.png`
- **Proposed change:** Add the command that starts the runtime to the line of status and to the line that says the connection is lost.
- **Old id:** TE-134, AD-13
- **Evidence:** seen

### CR2-329 — With TERM=dumb Ctrl+C at the prompt ends the console and drops the typed line

- **Dimension:** lack of bugs
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N34`, `s-dumb-ctrl-c`, `s-dumb-ctrl-c-typed`
- **How to reach it:** (console) with TERM=dumb, Ctrl+C at the empty prompt, or with "plan pau" typed; running-work
- **Size, language, mode:** 80x24 en, TERM=dumb
- **What a person sees:** "pm !18 › ^C" and nothing after it; the client has ended with exit code 130. With typed text the same: "pm !18 › plan pau^C". In a normal terminal the line "exit or Ctrl+D leaves the console" and a new prompt follow, and typed text is only cleared.
- **Why it is wrong:** 04-console.adoc:257-259 wants the hint at the empty prompt and a cleared line with text, and names no exception for such a terminal. The person is back in the shell without a word and has to start again.
- **Picture:** `N34__80x24__en__dark__term-dumb.png`
- **Proposed change:** On a dumb terminal print the hint on its own line and give the prompt back.
- **Old id:** none
- **Evidence:** seen, reproduced twice; lowered from major at the second look: ctrl+C throws the person out of the console to the shell without a word and loses the typed line; they open it again, and nothing in the runtime is lost.

### CR2-330 — Ctrl+C while a command loads ends the whole console

- **Dimension:** UX
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `s-g2-decide`
- **How to reach it:** console, answer 10, Ctrl+C before the decision is drawn
- **Size, language, mode:** 80x24 en
- **What a person sees:** "pm !18 › answer 10 / ^C", and the console is gone with exit 130.
- **Why it is wrong:** doc/design/terminal-client/04-console.adoc:257-259: Ctrl+C clears a typed line, prints the hint at the empty prompt and leaves a dialogue; none of them ends the console. A person who stops a slow command expects the prompt back. Seen once.
- **Picture:** `s-g2-decide__80x24__en__dark__step-03.png`
- **Proposed change:** Stop the command and return to the prompt.
- **Old id:** none
- **Evidence:** seen

### CR2-331 — Leaving a dialogue ends with 0, 1, 3 or 130 by dialogue

- **Dimension:** consistency
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `d-decision-q`, `d-decision-ctrl-d`, `d-decision-parts-q`, `d-waiver-q`, `d-start-q`, `d-machine-settings-q`, `d-machine-settings-ctrl-d`, `d-cancel-q`, `d-cancel-ctrl-d`, `d-pause-q`, `d-pause-ctrl-d`, `d-chat-ctrl-c` and 3 more (named in coverage.md)
- **How to reach it:** answer Q-007 / Q-012 / WR-2, plan add, config, plan cancel, plan pause, plan chat, runtime stop, project add, find; q or Ctrl+D (chat: Ctrl+C)
- **Size, language, mode:** 80x24 en (all walks of the group are 80 en)
- **What a person sees:** q ends decision, waiver, start, settings, cancel and pause with exit 0, and runtime stop, project add and find with exit 3, under the same line "Left the pause. Nothing was sent." / "Left the stop. Nothing was sent."; Ctrl+D does the same, but ends the settings with 1; Ctrl+C ends all with 130, the chat with 0
- **Why it is wrong:** doc/design/terminal-client/01-commands.adoc:288 "not finished: ... the operator left it (`q`) before its done state" is 3, and :294 Ctrl+C "at any prompt the verb asks" is 130. After `plan pause` was left the shell is told that it was done, so a command chained behind it runs.
- **Picture:** `d-pause-q__80x24__en__dark__step-01.png`
- **Proposed change:** Give every dialogue left by q or Ctrl+D exit 3 and every Ctrl+C 130, or write the exceptions into the exit-code table.
- **Old id:** TE-281
- **Evidence:** seen

### CR2-332 — Verbs the design names do not exist: kit, decision-log export and others

- **Dimension:** completeness
- **Severity:** minor
- **Area:** Console, help, web access, refusals
- **Screen and state:** `V-ROOT`
- **How to reach it:** pm-operator --help
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** The list of verbs has no `kit`, `decision-log`, `waivers`, `audit` or `profile`.
- **Why it is wrong:** shared/kit.adoc:17 describes `kit` with four forms and a whole use case (UC-PRJ-4); UC-SYS-4 offers the export of the decision log "by the terminal client only". 01-commands.adoc:190 lists fourteen such verbs as open, each to get its verb or its removal. A person who follows the design finds nothing.
- **Picture:** `V-ROOT__80x24__en__dark__help.png`
- **Proposed change:** Decide for each verb: build it, or take it out of the design.
- **Old id:** none
- **Evidence:** seen

## Polish (71)

### CR2-333 — With LANG=C the sign of a sub-workflow has a stray backslash

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-process.running`, `M-running-work-process.phase.execute`, `M-running-work-process.loopback`, `M-running-work-process.nested-3-deep`, `M-running-work-process.pruned-lane`, `M-running-work-process.new-version`, `M-running-work-intent.ready`
- **How to reach it:** plan fix-relay
- **Size, language, mode:** 80x24 en LANG=C
- **What a person sees:** "o planned     \-> sub-workflow CI failure"
- **Why it is wrong:** doc/design/shared/plan-view.adoc:132 gives the ASCII sign as "->".
- **Picture:** `M-running-work-process.running__80x24__en__dark__lang-c.png`
- **Proposed change:** Print "->".
- **Old id:** none
- **Evidence:** seen

### CR2-334 — In ASCII the German columns shift by one per umlaut

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `x-c-de-overview`, `x-latin-de-overview`
- **How to reach it:** plans with LC_MESSAGES=de_DE.UTF-8 under C, or de_DE.ISO8859-1; running-work
- **Size, language, mode:** 80x24 de, LANG=C and Latin-1
- **What a person sees:** "1 Entscheiden     8 Waiver" above "2 Pruefen          2 Relay" and "3 Loesen           5 Fix"; the ages read "70 ..." and "70...".
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:59: rows follow a single column grid. "ü" becomes "ue" after the columns were measured (concluded), so counts and names stand one cell off.
- **Picture:** `x-c-de-overview__80x24__de__dark__lang-c__step-00.png`
- **Proposed change:** Measure the columns on the text as it is written out.
- **Old id:** TE-241 (fixed; named because it is the same place), AD-156, OD-27
- **Evidence:** seen

### CR2-335 — The first line of status is cut at 80 at every width

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `x-empty-status-120`
- **How to reach it:** status; running-work overview.empty (the same at 120 and 200 with work)
- **Size, language, mode:** 120x40 en dark; raw text also 200
- **What a person sees:** "Runtime pm-mcpd 0.9.1, running since 08:14 · 2 workers · 1 of 2 build slots in …" with 40 free columns behind it
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:698 shows the line whole ("build slots in use"); a print should use the width there is.
- **Picture:** `x-empty-status-120__120x40__en__dark__step-00.png`
- **Proposed change:** Cut this line at the width of the terminal, or fold it at 80.
- **Old id:** none
- **Evidence:** seen

### CR2-336 — The printed tree shows a bare count before each project

- **Dimension:** UX
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `S49`, `V-status`
- **How to reach it:** status
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** ! 2  pm-mcp-clients · 3 plans · 1 epic
- **Why it is wrong:** Nothing says what 2 counts; the explorer writes the same number as `needs you: 2` (S25). Plain reading; the design text draws the bare form too (15-overview.adoc:705), so the rule must change with it.
- **Picture:** `S49__120x40__en__dark.png`
- **Proposed change:** Write `needs you: 2` in the printed tree as the explorer does.
- **Old id:** TE-70
- **Evidence:** seen

### CR2-337 — A paused plan says paused twice, in German with two words

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-running_work.active`, `M-running-work-overview.running`, `M-running-work-overview.needs-changed`, `M-running-work-overview.needs-resolved`, `M-running-work-overview.plan-started`, `M-running-work-work.twenty-running`, `M-fully-onboarded-showroom.active`
- **How to reach it:** plans, band Waits
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "paused at execute · paused", "pausiert in execute · angehalten"
- **Why it is wrong:** The second word should be the reason (doc/design/terminal-client/15-overview.adoc:56 `<reason>`); German suggests two different states.
- **Picture:** `M-running-work-running_work.active__80x24__de__light.png`
- **Proposed change:** Print the reason, or nothing when there is none.
- **Old id:** AD-175
- **Evidence:** seen

### CR2-338 — German details line at 120 loses the pull request

- **Dimension:** completeness
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `N10`, `V-plans`
- **How to reach it:** plans --project pm-mcp-clients
- **Size, language, mode:** 120, de
- **What a person sees:** 70 T 21 h · seit 70 T 19 h in dieser Phase · 2 von 3 Aufgaben · in ◇ Relay Hardening · vom Weg ab: wiederholend · …
- **Why it is wrong:** Plain reading: English shows `· #214` at the end of this line, German needs a few cells more and drops the only link to the pull request.
- **Picture:** `N10__120x40__de__light.png`
- **Proposed change:** Shorten the German time in the phase, or put the number before the long parts.
- **Old id:** none
- **Evidence:** seen

### CR2-339 — "Nothing in all has ended yet." is no sentence

- **Dimension:** correctness
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `D064`
- **How to reach it:** plans --ended without ended work, TERM=dumb
- **Size, language, mode:** 80x24, TERM=dumb, en
- **What a person sees:** Nothing in all has ended yet.
- **Why it is wrong:** Plain reading: the word all stands where the name of a project belongs.
- **Picture:** `D064__80x24__en__dark__term-dumb.png`
- **Proposed change:** Say "Nothing has ended yet." when no project was named.
- **Old id:** none
- **Evidence:** seen

### CR2-340 — One German refusal says Sie, all others du

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `D003`
- **How to reach it:** status --watch --json
- **Size, language, mode:** 80 de
- **What a person sees:** rufen Sie das Verb einmal ohne --watch auf.
- **Why it is wrong:** Plain reading: The rest of the captured German addresses the person with du (`Was dich braucht`, `Gib w, a oder s ein.`).
- **Picture:** `D003__80x24__de__light.png`
- **Proposed change:** Write `ruf das Verb einmal ohne --watch auf`.
- **Old id:** none
- **Evidence:** seen

### CR2-341 — Done has three German words

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `D063`, `N32`, `S16`, `V-plans`, `D134`, `D135`, `V-status`
- **How to reach it:** plans --ended; status --ended; chat
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** the same epic is `fertig ◇ Epic relay-hardening-v1` in ended work and `Epic relay-hardening-v1 abgeschlossen` in `status --ended`; the chat says `TASK-001 erledigt`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:135: a value has one word in each language; English has `completed` in both lists
- **Picture:** `V-status__80x24__de__dark__ended.png`
- **Proposed change:** Use abgeschlossen for an epic in both lists and fertig for a task.
- **Old id:** none
- **Evidence:** seen

### CR2-342 — The landing is Abschluss, and the verb is landet

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `U010`, `N63`, `S11`, `S23`, `S49`, `D084`, `D086`
- **How to reach it:** status; plans --project; plan add with local changes; epic that lands
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `! Abschluss fehlgeschlagen`, `Abschlüsse 1` beside `epic · landet`, `ein Plan, der lokale Änderungen landet`; `Abschlussbericht` is the report of the whole plan
- **Why it is wrong:** plain reading: nobody connects `landet` with `Abschluss`; doc/design/shared/texts-and-languages.adoc:41: a word outside the glossary is translated
- **Picture:** `U010__80x24__de__dark.png`
- **Proposed change:** Use one word family, for example `wird abgeschlossen`, or add Landung to the glossary.
- **Old id:** none
- **Evidence:** seen

### CR2-343 — One task is counted in the plural

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-process.phase.execute`
- **How to reach it:** plan fix-relay, running-work/process.phase.execute
- **Size, language, mode:** 80 and 120, en
- **What a person sees:** "0 of 1 tasks done"
- **Why it is wrong:** Plain reading.
- **Picture:** `M-running-work-process.phase.execute__80x24__en__dark.png`
- **Proposed change:** Use the singular for one.
- **Old id:** none
- **Evidence:** seen

### CR2-344 — Open Questions is the one title in capitals and counts pending

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `M-running-work-decisions.answered-elsewhere`, `M-running-work-decisions.open`, `M-running-work-decisions.withdrawn`, `V-questions`
- **How to reach it:** questions
- **Size, language, mode:** 80 and 120, en
- **What a person sees:** `Open Questions · 8 pending`; other titles read `Ended work`, `Needs you · 18`; German says `Offene Fragen · 8 offen`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:97: sentence case
- **Picture:** `V-questions__80x24__en__dark__good.png`
- **Proposed change:** Write `Open questions · 8`.
- **Old id:** none
- **Evidence:** seen

### CR2-345 — Below the smallest size an open view goes on without its counts

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `rs-small`, `u-resize-too-small`
- **How to reach it:** plans at 80x24, resize to 50x15; running-work
- **Size, language, mode:** 50x15, en dark
- **What a person sees:** At 50x15 the overview goes on. "!18 ▶2 ‖2" is gone, the rest is drawn whole. Nothing says that the window is too small. Back at 80x24 the counts are there again.
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:534 and :538: under 60 columns or 20 rows the view does not open and names the reason. What a view already open does is not decided; at the same size a start is refused and a resize is not.
- **Picture:** `rs-small__50x15__en__dark__native__step-03.png`
- **Proposed change:** Decide what an open view does under the minimum: one line that names the size needed, until the window is larger.
- **Old id:** AD-160
- **Evidence:** seen

### CR2-346 — The sign for what needs you is not bold

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `S13`, `N01`, `N43`, `S01`
- **How to reach it:** plans; the console prompt and a notice
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "!18" and "! Decide Q-042": the ! is yellow in plain weight
- **Why it is wrong:** doc/claude_review/ux/terminal-assessment-2026-12.adoc:1609 and :1629 give "! (bold)"; with NO_COLOR bold is all that sets it apart from an exclamation mark.
- **Picture:** `N43__80x24__en__dark.png`
- **Proposed change:** Draw the ! bold wherever it means a need.
- **Old id:** AD-136
- **Evidence:** seen

### CR2-347 — With LANG=C the arrow keys read as Ctrl+V or the letter v

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `M-projects-and-start-projects.ready`, `M-running-work-control.holds`, `M-running-work-control.overdue-clears`, `M-running-work-control.pause-withdrawn`, `M-running-work-control.pause`, `M-running-work-control.ready`, `N01`, `N02`, `N03`, `N04`, `N05`, `N06` and 9 more (named in coverage.md)
- **How to reach it:** any full-screen view with LANG=C; ? in the plan view
- **Size, language, mode:** 80x24, LANG=C, en
- **What a person sees:** "^v move   Enter open", "^v choose   Enter run"; in the key overlay "move     ^ k v j move"
- **Why it is wrong:** "^v" is the usual way to write Ctrl+V, and in the overlay v stands between the letter keys k and j as if it were one. doc/design/terminal-client/03-dialogues.adoc:350-459 gives ^ and v for the scroll indicators above and below, not for the names of keys.
- **Picture:** `N13__80x24__en__light__lang-c.png`
- **Proposed change:** Write the keys as words in ASCII, for example "Up/Down move".
- **Old id:** none
- **Evidence:** seen

### CR2-348 — The sign ! is red for a failed landing and yellow elsewhere

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Overview, needs, running work
- **Screen and state:** `N10`, `N19`, `D062`, `S11`, `S49`, `V-status`
- **How to reach it:** project view and status tree, 10 row states
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** a yellow `!` in `! decision ! waiting` and, on the same screen, a red `!` in `! landing landing CI failure · failed`
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:315-329: `!` and its kind are yellow; red belongs to `✗`, also for `landing failed`. The row borrows the sign of one role and the colour of the other.
- **Picture:** `N10__80x24__en__dark.png`
- **Proposed change:** Draw this ! yellow, or lead the failed landing with a red ✗.
- **Old id:** none
- **Evidence:** seen

### CR2-349 — Rows of the changes are not in columns

- **Dimension:** UX
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan`, `N17`, `N18`
- **How to reach it:** plan fix-relay --changes; plan fix-relay, d
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "PlanChangeFile.java  +54", "ActivityEntry.java  +11 −1" each starting where its path ends; the source of the rename cut to "/overview/…" at 120 with half the line free; an empty first row in the open file
- **Why it is wrong:** Plain reading: which file changed most cannot be scanned. (16 files in the head against 12 rows is the mock's contradiction: the 12 already add up to +340 −27.)
- **Picture:** `N17__80x24__en__dark.png`
- **Proposed change:** Right-align the two figures and cut paths in the middle.
- **Old id:** none
- **Evidence:** seen

### CR2-350 — Help shows internal codes and descriptions that repeat the name

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `V-plan`, `V-plan-add`, `V-plan-resolve`, `V-plan-settings`, `V-plan-cancel`, `N41`, `S04`
- **How to reach it:** plan --help; plan <verb> --help
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "Resolves what holds a plan (UC-CTL-4).", "(UC-CTL-5)", "Hold ID", "Work item ID", "Title"
- **Why it is wrong:** Plain reading: a use-case number means nothing to the operator, and `<holdId>  Hold ID` explains nothing.
- **Picture:** `V-plan__80x24__en__dark__help.png`
- **Proposed change:** Drop the codes and say what the value is and where it is found.
- **Old id:** none
- **Evidence:** seen

### CR2-351 — Selecting the plan's head doubles the path and leaves a stray cell

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `N14`, `k-plan-g`
- **How to reach it:** plan fix-relay, g
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "… › Fix Relay Transport › Fix Relay Transport"; a reversed cell remains at the right end of the row selected before
- **Why it is wrong:** 16-plan-view.adoc:51: the path ends at the plan when the plan's own line is selected.
- **Picture:** `k-plan-g__80x24__en__dark__step-01.png`
- **Proposed change:** End the path at the plan and clear the whole old row.
- **Old id:** TE-83
- **Evidence:** seen

### CR2-352 — Views with only a message select it and offer Enter

- **Dimension:** UX
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `D070`, `D071`, `k-epic-enter`, `k-epic-right`, `k-epic-l`, `m-plan-fold`
- **How to reach it:** plan drop-legacy-api, d; plan docs-typo, d
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "› No changes captured yet" as a selected row, footer "↑↓ move   Enter open"
- **Why it is wrong:** Plain reading: there is nothing to move to or open.
- **Picture:** `D070__80x24__en__dark.png`
- **Proposed change:** Print the message as text and leave only the keys that work.
- **Old id:** TE-95
- **Evidence:** seen

### CR2-353 — plan in a pipe does not say why no view opens

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `p-plan-fix-relay`
- **How to reach it:** plan fix-relay in a pipe
- **Size, language, mode:** pipe, en
- **What a person sees:** plans and projects print "The full-screen view needs an interactive terminal; here is the scrollback instead." on stderr, plan prints nothing there
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:606 "A requested `plans`, `plan`, `projects`, or `system` prints one catalogue line naming the reason to stderr". (system says nothing either; as a shell command it always prints, 25-system.adoc:36.)
- **Picture:** `p-plan-fix-relay__120x40__en__dark__pipe.png`
- **Proposed change:** Print the same line for plan.
- **Old id:** none
- **Evidence:** seen

### CR2-354 — German key lines mix two verb forms in one line

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `D073`, `D097`, `D104`, `N16`, `D065`, `D072`, `N13`, `N14`
- **How to reach it:** a, the menu of any row; the plan view
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `↑↓ wähle   Enter ausführen   Esc schließe`; `↑↓ bewege   Enter öffne … Space klappen`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:91: a button keeps the infinitive; the agreed overview keys are infinitives (`handeln`, `öffnen`, doc/claude_review/ux/terminal-assessment-2026-12.adoc:1689-1693). terminal-client/15-overview.adoc:473 has the mixed line
- **Picture:** `N16__80x24__de__dark.png`
- **Proposed change:** Use the infinitive on every key: bewegen, öffnen, wählen, schließen, verlassen.
- **Old id:** none
- **Evidence:** seen

### CR2-355 — Help overlay tears keys from acts and lists c on a running plan

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `N13`, `k-explorer-help`, `k-explorer-c`, `k-explorer-x-unbound`, `k-explorer-n`, `k-explorer-cap-j`, `k-explorer-cap-k`, `ks-pp-e`
- **How to reach it:** plan fix-relay, ?
- **Size, language, mode:** 80, en and de
- **What a person sees:** "t" at the end of a line and "tokens" at the start of the next; "!" / "what waits"; "c completion report" while the plan runs
- **Why it is wrong:** 16-plan-view.adoc:47, :175 (c only on an ended plan); plain reading for the torn pairs. The same in the plans of a project: the key line offers "e epic" on a plan that belongs to no epic, and `e` does nothing.
- **Picture:** `N13__80x24__en__dark.png`
- **Proposed change:** Break between pairs only, and list the acts the state offers.
- **Old id:** AD-87
- **Evidence:** seen

### CR2-356 — PgUp and PgDn close an open act list

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `k-menu-pgup`, `k-menu-pgdn`, `k-project-plans-pgup`, `k-project-plans-pgdn`
- **How to reach it:** plan fix-relay, a, PgDn; projects, Enter, PgDn; running-work
- **Size, language, mode:** 80x24 en
- **What a person sees:** The list "p Pause…  x End the plan…  h Chat…  o Plan settings…" is gone and the plan stands there again. (The picture shows the open list, before the key.)
- **Why it is wrong:** doc/design/terminal-client/19-actions.adoc:75 "while it is open, only its mnemonics, ↑ ↓ with Enter, and a or Esc (which close it) act". Other keys (Home, Left, j) are ignored as decided.
- **Picture:** `N16__80x24__en__dark.png`
- **Proposed change:** Ignore PgUp and PgDn in the act list, or go to its first and last act.
- **Old id:** none
- **Evidence:** seen

### CR2-357 — The watched plan looks like a finished print

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `U006`, `D069`
- **How to reach it:** plan fix-relay --watch; plan fix-relay --activity TASK-003 --watch
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** the same text as --print, then nothing
- **Why it is wrong:** 16-plan-view.adoc:97 (follows until `q`): no line says that it follows or that q ends it.
- **Picture:** `U006__80x24__en__dark.png`
- **Proposed change:** End with one line: `following · q ends`.
- **Old id:** none
- **Evidence:** seen

### CR2-358 — The warning sign of an off-track worker has no colour

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `S21`, `D066`, `D067`, `N20`, `V-plan`, `D069`, `S22`
- **How to reach it:** plan fix-relay, Enter
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** a white "⚠ off track  repeating (5 of 5): shown"
- **Why it is wrong:** 03-dialogues.adoc:317-329: ⚠ is yellow; the counts in the top row show ! and ‖ in yellow on the same screen.
- **Picture:** `S21__80x24__en__dark.png`
- **Proposed change:** Colour the sign yellow.
- **Old id:** AD-138
- **Evidence:** seen

### CR2-359 — The success mark is green, uncoloured or missing by verb

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Plan, activity, holds
- **Screen and state:** `V-reports-read`, `V-runtime-stop`, `U044`, `U045`, `D121`, `D125`, `D126`, `D058`, `V-plan-pause`, `V-plan-start`, `D098`, `U039` and 11 more (named in coverage.md)
- **How to reach it:** reports read, cleanup --remind, runtime stop --withdraw
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** green ✓ for reports read and the version check, plain ✓ for cleanup, none before "The runtime keeps running; the stop was withdrawn."
- **Why it is wrong:** 25-system.adoc:187 has the ✓ for the withdrawn stop; the mark is how a person scans for success
- **Picture:** `D126__80x24__en__dark.png`
- **Proposed change:** Put the same green ✓ before every line of success.
- **Old id:** AD-141
- **Evidence:** seen

### CR2-360 — The recommended option's arrow has no colour and no word

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Decisions and chat
- **Screen and state:** `S28`, `S32`, `N47`, `N50`, `N51`, `N52`, `N54`, `U007`, `U008`, `D055`, `D058`, `V-answer`
- **How to reach it:** answer Q-007
- **Size, language, mode:** all sizes and languages
- **What a person sees:** 2) Rebase onto main ←   2 of 3 votes · 2 models   clear majority
- **Why it is wrong:** Decided is `← in cyan followed by recommended in the default foreground` (terminal assessment, line 1585). Q-012 and Q-031 carry `recommended by outline`, Q-007 only the bare arrow, which also stands inside the label column.
- **Picture:** `S28__80x24__en__dark.png`
- **Proposed change:** Draw `← recommended` with a cyan arrow on every recommended option.
- **Old id:** TE-178 (fixed; named because it is the same place), AD-128, AD-140
- **Evidence:** seen

### CR2-361 — The waiver prompt refuses a key in other words

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Decisions and chat
- **Screen and state:** `d-waiver-b`, `d-waiver-help`, `d-waiver-esc`
- **How to reach it:** answer WR-2, a key that is not offered
- **Size, language, mode:** 80, en
- **What a person sees:** "Type y, d or l."
- **Why it is wrong:** Decisions answer "y is not offered here: ..." and list every key; the waiver leaves out `?` and does not repeat what was typed (03-dialogues.adoc:53).
- **Picture:** `d-waiver-b__80x24__en__dark__step-01.png`
- **Proposed change:** Use the one not-offered line in every dialogue.
- **Old id:** none
- **Evidence:** seen

### CR2-362 — Starting a new chat prints the line about the earlier one twice

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Decisions and chat
- **Screen and state:** `D131`
- **How to reach it:** plan chat fix-relay, r, new, y (German l, neu, j); running-work
- **Size, language, mode:** all captured sizes, en and de
- **What a person sees:** "The earlier chat is kept with fix-relay." on two lines, one below the other; de "Der frühere Chat bleibt bei fix-relay gespeichert." twice.
- **Why it is wrong:** terminal-client/19-actions.adoc:464: the empty chat "begins with `The earlier chat is kept with fix-relay.`", once. Twice reads as if two chats had been kept.
- **Picture:** `D131__80x24__en__dark.png`
- **Proposed change:** Print the line once.
- **Old id:** none
- **Evidence:** seen

### CR2-363 — A pasted text leaves a garbled first line

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Decisions and chat
- **Screen and state:** `x-paste`
- **How to reach it:** plan add --project pm-mcp-clients, d, paste three lines, Enter; projects-and-start
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "first lineline", the second "line" reversed, in place of "  › first line"
- **Why it is wrong:** Plain reading: the person cannot tell whether the text was taken as pasted.
- **Picture:** `x-paste__80x24__en__dark__step-04.png`
- **Proposed change:** Redraw the pasted lines behind their prompt marks.
- **Old id:** none
- **Evidence:** seen

### CR2-364 — Recipe list says domain domain

- **Dimension:** completeness
- **Severity:** polish
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `V-recipe-run`, `M-projects-and-start-start.recipe`
- **How to reach it:** recipe run, start.recipe
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** code-review   a structural and quality review of the current footprint   domain domain
- **Why it is wrong:** 18-starting.adoc:458-461 names the domain ('domain java'). The word twice tells nothing; the columns are not aligned either. The mock may lack the name of the domain.
- **Picture:** `V-recipe-run__80x24__en__dark__good.png`
- **Proposed change:** Name the domain or leave it out, and align the columns.
- **Old id:** none
- **Evidence:** concluded

### CR2-365 — German findings review names the planning role and dropping two ways

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `U034`, `U035`, `U036`
- **How to reach it:** epic findings relay-hardening, l, p and i, control.review
- **Size, language, mode:** de, all sizes
- **What a person sees:** die planende Rolle entwirft den Plan / die Planungsrolle schreibt F-0004 neu; l) verwirf / Warum lässt du es fallen?
- **Why it is wrong:** shared/work-actions-review-texts.adoc:63 and :103 uses 'die Planungsrolle' and 'Lass es fallen'. Two words for one role and one act in the same review; the key l fits only 'lass', not 'verwirf'.
- **Picture:** `U034__80x24__de__dark.png`
- **Proposed change:** Use 'die Planungsrolle' and 'l) lass es fallen' throughout the review.
- **Old id:** none
- **Evidence:** seen

### CR2-366 — The kind epic stays lower case on German screens

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `S24`, `N21`, `N22`, `N28`, `S11`, `S49`, `V-status`
- **How to reach it:** epic <id>, full screen and printed; status
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `relay-hardening · epic · läuft`, `in epic Relay Hardening`; beside it `◇ Epic Relay Hardening`, `1 Epic`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:178: the German word is Epic
- **Picture:** `S24__80x24__de__dark.png`
- **Proposed change:** Write Epic.
- **Old id:** none
- **Evidence:** seen

### CR2-367 — Help overlay continues a wrapped line under the group names

- **Dimension:** UX
- **Severity:** polish
- **Area:** Epic, decomposition, reviews
- **Screen and state:** `N21`
- **How to reach it:** plan fix-relay, e, ?
- **Size, language, mode:** 80
- **What a person sees:** ! was / wartet; '    / filter   r reload'
- **Why it is wrong:** Plain reading: the second line hangs at the column of the group names, and in German the key and its act are torn apart.
- **Picture:** `N21__80x24__de__light.png`
- **Proposed change:** Hang the continued line below the keys and break between acts.
- **Old id:** none
- **Evidence:** seen

### CR2-368 — Printed project rows end in a separator with nothing after it

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-running_work.active`
- **How to reach it:** plans on TERM=dumb
- **Size, language, mode:** 80x24 en TERM=dumb
- **What a person sees:** "API-Sheriff ·", "legacy-portal ·", "! 1  plan-marshall ·"
- **Why it is wrong:** Plain reading: the sign announces a fact that does not come.
- **Picture:** `M-projects-and-start-running_work.active__80x24__en__dark__term-dumb.png`
- **Proposed change:** Leave the separator out when no fact follows.
- **Old id:** none
- **Evidence:** seen

### CR2-369 — The count of enrolled projects includes a released one

- **Dimension:** correctness
- **Severity:** polish
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-running_work.active`
- **How to reach it:** plans, projects-and-start/running_work.active
- **Size, language, mode:** 120, en
- **What a person sees:** "projects lists the 6 enrolled projects."
- **Why it is wrong:** Plain reading: One of the six is legacy-portal, which is served as released.
- **Picture:** `M-projects-and-start-running_work.active__120x40__en__dark.png`
- **Proposed change:** Count only enrolled projects.
- **Old id:** none
- **Evidence:** seen

### CR2-370 — A start without input still prints the question

- **Dimension:** UX
- **Severity:** polish
- **Area:** Projects and starting work
- **Screen and state:** `D090`, `D147`
- **How to reach it:** plan add --description fix --no-input
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** Start the plan? [Enter]   e) edit   ? / fix has started
- **Why it is wrong:** 18-starting.adoc:318-328: without input the print is the stored sources and the result. A log shows a question nobody answered.
- **Picture:** `D090__80x24__en__dark.png`
- **Proposed change:** Leave the question out without input.
- **Old id:** none
- **Evidence:** seen

### CR2-371 — The setup of a project is also called its onboarding

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Projects and starting work
- **Screen and state:** `M-projects-and-start-start.refused`, `V-project-setup`, `V-project`, `D074`, `D075`, `S11`, `S49`, `D081`, `D113`, `N66`, `S17`
- **How to reach it:** plan add on a project that is not ready; projects; reports
- **Size, language, mode:** 80 and 120, en (German says Einrichtung in all three)
- **What a person sees:** `→ Continue the project's onboarding`; the explorer says `setup needs: decision`, the command is `project setup`; a report says `is onboarded`
- **Why it is wrong:** plain reading: a person looks for a command `onboard` (D042: `onboard is not a verb`)
- **Picture:** `M-projects-and-start-start.refused__80x24__en__dark.png`
- **Proposed change:** Write `Continue the setup: project setup <id>` and `is set up`.
- **Old id:** none
- **Evidence:** seen

### CR2-372 — A search without a match quotes the text in two ways

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Projects and starting work
- **Screen and state:** `V-find`, `V-projects`
- **How to reach it:** find against projects --filter
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `Nothing matches “nothing-here”.` against `No projects match 'zzz'.` and `Matches for 'core' (1)`; German `„nothing-here“` against `'zzz'`
- **Why it is wrong:** doc/design/shared/needs-and-find.adoc:83 and :206 decide the typographic marks for the text a person typed.
- **Picture:** `V-projects__80x24__en__dark__wrong.png`
- **Proposed change:** Quote the typed text with the language's own marks in both lists.
- **Old id:** none
- **Evidence:** seen

### CR2-373 — A long line with wide characters is torn while typing

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Projects and starting work
- **Screen and state:** `x-wide-desc`
- **How to reach it:** plan add --project pm-mcp-clients, d, a line of 98 characters with Japanese and an emoji; projects-and-start
- **Size, language, mode:** 80x24 en dark
- **What a person sees:** "... sehr langen Tex" / "t, d" with a lone "d" at the right edge / "er über den Rand läuft"
- **Why it is wrong:** Plain reading: words and letters are torn apart. The line is broken after 80 characters, which take 84 cells here (counted); without wide characters it breaks correctly (x-long-line).
- **Picture:** `x-wide-desc__80x24__en__dark__step-02.png`
- **Proposed change:** Count wide characters as two cells in the line editor.
- **Old id:** none
- **Evidence:** seen

### CR2-374 — Documents, devices and cleanup stand under the heading Tokens

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `V-config`, `S42`, `D010`, `M-fully-onboarded-settings.choose`, `M-fully-onboarded-settings.reduced-aspects`
- **How to reach it:** config
- **Size, language, mode:** all three sizes and languages opened
- **What a person sees:** `Tokens` / `8) github` / `9) sonar` / `10) Remembered consents` / ... / `13) Cleanup`
- **Why it is wrong:** Plain reading: the numbers are aligned and nothing ends the group, so rows 10 to 13 read as tokens. The design has the same order but less indentation (08-transcripts-later.adoc:158-176).
- **Picture:** `S42__80x24__en__dark.png`
- **Proposed change:** Give rows 10 to 13 a heading of their own, or a smaller indentation.
- **Old id:** TE-56
- **Evidence:** seen

### CR2-375 — "set up up to step" doubles a word

- **Dimension:** correctness
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `D011`, `D012`, `D043`, `D044`, `D045`, `D047`
- **How to reach it:** console, onboarding stopped at a step
- **Size, language, mode:** 80 and 120, en
- **What a person sees:** "This machine is set up up to step 1 of 7; it stopped at [2/7] Harnesses."
- **Why it is wrong:** Plain reading: it looks like a typing error.
- **Picture:** `D011__80x24__en__dark.png`
- **Proposed change:** Write "Step 1 of 7 is set up; the setup stopped at [2/7] Harnesses."
- **Old id:** none
- **Evidence:** seen

### CR2-376 — Two plan settings have two German names

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `S36`, `M-running-work-control.settings`, `V-plan-settings`, `S57`, `V-config-plan-defaults`, `M-onboarding-defaults.review`, `M-onboarding-providers.record`, `M-onboarding-providers.verify`
- **How to reach it:** plan settings; config plan-defaults; step 7 of the setup
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `Haltung standard` in the plan, `Prüfhaltung: Standard` in the defaults; `Rückfrage:` in the setup, `Rückfragen` elsewhere
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:136: one key per concept; the plan says its value comes `von der Maschine`, where it has another name
- **Picture:** `S36__80x24__de__dark.png`
- **Proposed change:** Use Prüfhaltung and Rückfragen in all three.
- **Old id:** none
- **Evidence:** seen

### CR2-377 — Settings are also called Configuration and Config

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `D010`, `S36`, `S42`, `M-fully-onboarded-settings.choose`, `D008`, `D009`, `V-config-show`, `U001`, `V-config-set`
- **How to reach it:** config; config show; config set
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `Settings · How this machine is set up`, `Configuration`, `✓ Config console.notify set to false`; German `✓ Config console.notify auf false gesetzt`
- **Why it is wrong:** plain reading; the German line keeps an English short form that is not in the glossary
- **Picture:** `U001__80x24__de__dark.png`
- **Proposed change:** Write `✓ console.notify set to false` and `Settings` as the title of `config show`.
- **Old id:** none
- **Evidence:** seen

### CR2-378 — German calls this machine Maschine and Rechner

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `D052`, `V-completion`, `M-onboarding-onboard.completed`
- **How to reach it:** every refusal without a code; config on a runtime without settings
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** "Die Bedingung liegt auf diesem Rechner oder in der Antwort der Runtime" in every refusal of this kind; "Diese Maschine" and "Maschineneinstellungen" everywhere else
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:184: the kind machine is Maschine
- **Picture:** `V-completion__80x24__de__dark__wrong.png`
- **Proposed change:** Write `auf dieser Maschine`.
- **Old id:** none
- **Evidence:** seen

### CR2-379 — The first setup screen calls the runtime a server

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `D013`, `D037`, `D038`, `D040`
- **How to reach it:** pm-operator on a machine that is not set up
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `2 Harnesses the coding agents the server works with` (de `mit denen der Server arbeitet`); two lines above `✓ Runtime running (pm-mcpd …)`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:64: Runtime is the daemon; a new domain word is added to the glossary first (:82). The transcript 05-transcripts-entry.adoc:179 has the same word
- **Picture:** `D013__80x24__en__dark.png`
- **Proposed change:** Write `the coding agents the runtime works with`.
- **Old id:** none
- **Evidence:** seen

### CR2-380 — The line after leaving names dialogues as noun, sentence or question

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `M-onboarding-auto.result`, `M-onboarding-auto.scan`, `M-onboarding-auto.consent`, `V-config-harnesses`, `S43`, `D049`, `V-config-credentials`, `S37`, `N47`
- **How to reach it:** every dialogue that is left without sending
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `Left the stop.`, `Left Q-007.`, `Left Change the roles again.`, `Left Everything is decided.. Nothing was sent.`, `Left Look for harnesses on this machine again?. Nothing was sent.`
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:43: `Left <dialogue>. Nothing was sent.` A name fits the sentence, a title that is itself a sentence or a question does not, and leaves two marks at its end. (CR2-245 is about the words after it.)
- **Picture:** `M-onboarding-auto.result__80x24__en__dark.png`
- **Proposed change:** Give each dialogue a name for this line, as the acts on plans and the runtime have.
- **Old id:** none
- **Evidence:** seen

### CR2-381 — The same answers are written with a capital or without

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `D011`, `D012`, `D049`, `D050`, `D121`, `V-runtime-upgrade`, `D053`, `D056`
- **How to reach it:** setup and settings (y) Yes, b) Back) against all other dialogues (y) yes, b) back)
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `y) Yes   r) Yes, and don't ask again   n) Not now` against `y) yes   r) yes, and don't ask again   n) not now`; `b) Back` against `b) back`; German `j) Ja` against `j) ja`
- **Why it is wrong:** doc/design/shared/consents.adoc:30 and the transcripts (06-transcripts-steps-1-3.adoc:70, 25-system.adoc:239) write the consent in lower case. Within one prompt the setup even mixes `b) Back   q) leave`.
- **Picture:** `D011__80x24__en__dark.png`
- **Proposed change:** Write every answer after its key in lower case.
- **Old id:** none
- **Evidence:** seen

### CR2-382 — German writes Web-Zugang and Webzugang for the same line

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `U002`, `M-onboarding-entry.ssh-session`, `M-onboarding-entry.lan-credentials`
- **How to reach it:** web pair over ssh; web enable --lan
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `✓ Web-Zugang auf http://127.0.0.1:7420` and `✓ Webzugang auf https://mbp-oliver.local:7421`
- **Why it is wrong:** plain reading; the glossary writes Web-App with a hyphen
- **Picture:** `M-onboarding-entry.lan-credentials__80x24__de__dark.png`
- **Proposed change:** Write Web-Zugang in both.
- **Old id:** none
- **Evidence:** seen

### CR2-383 — With NO_COLOR the help loses its bold too

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `V-config`, `V-config-show`, `V-config-check`, `V-config-set`, `V-config-unset`, `V-config-language`, `V-config-harnesses`, `V-config-models`, `V-config-roles`, `V-config-credentials`, `V-config-providers`, `V-config-plan-defaults` and 10 more (named in coverage.md)
- **How to reach it:** NO_COLOR=1, any command with --help
- **Size, language, mode:** 80 columns, English, NO_COLOR
- **What a person sees:** `Usage: pm-operator roles [--help] [COMMAND]` and `list`, `show`, `qualify` all in plain weight; in colour mode the command names are bold
- **Why it is wrong:** 03-dialogues.adoc:348 "`NO_COLOR` drops the colours and keeps bold, reverse and the faint rule". Titles and prompts of the settings keep their bold with NO_COLOR, only the help does not.
- **Picture:** `V-roles__80x24__en__dark__no-color__help.png`
- **Proposed change:** Keep the command names of the help bold when only the colours are switched off.
- **Old id:** none
- **Evidence:** seen

### CR2-384 — Dialogue titles have three weights

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `S39`, `S40`, `D030`, `D081`, `D080`, `D015`, `V-credentials-rotate`
- **How to reach it:** any dialogue
- **Size, language, mode:** 80 and 120, en and de, all backgrounds
- **What a person sees:** "[2/7] Harnesses" bold with a plain title; "[2/10] Identity · The project's name" bold as a whole; "Release pm-mcp-clients?" and "Credentials · …" plain
- **Why it is wrong:** One kind of line, three looks; 03-dialogues.adoc:336 has one bold weight for it.
- **Picture:** `D081__80x24__en__dark.png`
- **Proposed change:** Give every title line the same weight.
- **Old id:** TE-188 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-385 — The act that Enter takes is bold in some dialogues only

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Machine setup and settings
- **Screen and state:** `D049`, `D013`, `D030`, `D055`, `D056`, `D083`
- **How to reach it:** [Enter] stands in bold in 43 row states and in plain weight in 124
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** bold `Start the plan? [Enter]`, `Decide? [Enter]`; plain `Record this choice? [Enter]`, `Begin with step 1? [Enter]`; where a start offers several keys, all of them are bold
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:335-337: the primary act in a prompt is bold. CR2-241, CR2-392 and CR2-384 are about titles and settings; this one is the prompt, across setup, starts and decisions.
- **Picture:** `D049__80x24__en__dark.png`
- **Proposed change:** Set the primary act with its [Enter] bold in every prompt, and nothing else in it.
- **Old id:** none
- **Evidence:** seen

### CR2-386 — The Tokens line repeats start, end and pause of Ran

- **Dimension:** UX
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `D116`, `D117`, `M-reports-and-system-reports.completion-landed`, `M-reports-and-system-reports.completion-aborted`, `M-reports-and-system-reports.completion-failed`
- **How to reach it:** plan report fix-relay
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** "≥ 412 k (≥ 380 k in · ≥ 32 k out) · 2 h 40 min, 10:40 to 13:20 · paused 20 min by you"
- **Why it is wrong:** 24-reports.adoc:164 ends the line with "· 2 h 40 min"; the repeat pushes it over 80 columns, where it tears
- **Picture:** `M-reports-and-system-reports.completion-landed__80x24__en__dark.png`
- **Proposed change:** Print the duration only.
- **Old id:** none
- **Evidence:** seen

### CR2-387 — The token split changes the unit inside its bracket

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `N28`, `V-epic`, `S54`, `S18`, `D118`
- **How to reach it:** epic view (7 row states) and system view (12)
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `≥ 3.86 M (≥ 3.52 M in · ≥ 340 k out)`; `2.02 M (1.90 M in · 120 k out)`; German `3,86 Mio. (≥ 3,52 Mio. rein · ≥ 340 Tsd. raus)`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:311: the split takes the unit of its total, `1.24 M (1.10 M in · 0.14 M out)`; 19-actions.adoc:263 draws this very line with `0.34 M out`. 25-system.adoc:66 draws `120 k out` for the terminal's system view and contradicts the shared rule; the two texts need one answer.
- **Picture:** `N28__80x24__en__dark.png`
- **Proposed change:** Write both parts in the unit of the total, and correct the drawing of the system view.
- **Old id:** none
- **Evidence:** seen

### CR2-388 — German calls the cleanup durations Laufzeiten and Fristen

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `M-reports-and-system-cleanup.completed`, `M-reports-and-system-cleanup.idle`, `M-reports-and-system-cleanup.running`, `V-cleanup`, `D126`, `D127`, `M-onboarding-settings.cleanup-durations`, `V-config-cleanup`
- **How to reach it:** cleanup with nothing due; config cleanup
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `Laufzeiten 30 Tage, Erinnerung 3 Tage`; in the settings `Diese Fristen behalten?`
- **Why it is wrong:** plain reading: Laufzeit is how long something runs; doc/design/shared/cleanup-texts.adoc:234 says Fristen
- **Picture:** `M-reports-and-system-cleanup.completed__80x24__de__dark.png`
- **Proposed change:** Write Fristen.
- **Old id:** none
- **Evidence:** seen

### CR2-389 — German system view: 3 läuft, and two words for queued

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `D118`, `N30`, `N31`, `S54`
- **How to reach it:** system
- **Size, language, mode:** 80 and 120, de
- **What a person sees:** `Pläne 3 läuft · 1 wartet auf dich` above `Aufgaben 4 laufen · 6 in der Warteschlange`; below `build 1 von 2 Slots · 1 wartend`
- **Why it is wrong:** doc/design/shared/texts-and-languages.adoc:92: plural forms; the greeting has `2 laufen`. English has `queued` twice
- **Picture:** `D118__80x24__de__dark.png`
- **Proposed change:** Write `3 laufen` and `1 in der Warteschlange`.
- **Old id:** none
- **Evidence:** seen

### CR2-390 — After marking a report read, head and list count differently

- **Dimension:** correctness
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `N66`
- **How to reach it:** overview, R, m
- **Size, language, mode:** 80x24, en, NO_COLOR; one of seven captures
- **What a person sees:** "Reports · 4 unread · 2 older" above five unread reports, one of them (relay-auth-v2) from the older two; the six other captures say "5 unread · 1 older"
- **Why it is wrong:** Plain reading: The head still counts from before the older report moved up. The picture was taken 0.7 s after the key; whether the head corrects itself later was not seen
- **Picture:** `N66__80x24__en__dark__no-color.png`
- **Proposed change:** Change the head and the list in one step.
- **Old id:** none
- **Evidence:** seen

### CR2-391 — A listing warns "This acts on the whole job"

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `D124`
- **How to reach it:** cleanup --project pm-mcp-clients
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "This acts on the whole job, not only the project shown." below the summary, though nothing acts
- **Why it is wrong:** Plain reading: The person wonders whether listing already changed something; the sentence belongs to --delete, --remind and --ignore
- **Picture:** `D124__120x40__en__dark.png`
- **Proposed change:** Say that --delete, --remind and --ignore act on the whole job.
- **Old id:** none
- **Evidence:** seen

### CR2-392 — Stop asks in plain type, restart and upgrade in bold

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-runtime-stop`, `V-runtime-restart`, `V-runtime-upgrade`, `V-cleanup`, `S37`, `D119`, `D122`
- **How to reach it:** runtime stop, runtime restart
- **Size, language, mode:** all sizes, en and de
- **What a person sees:** "Stop the runtime?" plain; "Restart the runtime?" and three more lines bold, "When" included
- **Why it is wrong:** Three questions of one kind; where everything is bold nothing marks the question. Plain reading
- **Picture:** `V-runtime-restart__80x24__en__dark__good.png`
- **Proposed change:** Set the question alone in bold in every dialogue.
- **Old id:** none
- **Evidence:** seen

### CR2-393 — In ASCII the plus sign means plan and done

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `V-plans`, `N10`, `S16`, `S51`, `V-cleanup`, `S44`, `D124`, `M-reports-and-system-cleanup.preview`, `M-reports-and-system-cleanup.items-25`, `M-reports-and-system-cleanup.kept-items`, `S17`
- **How to reach it:** plans --project pm-mcp-clients [--ended], plan fix-relay, with LANG=C
- **Size, language, mode:** 80, LANG=C, en
- **What a person sees:** aborted + plan  relay-cursor-order-v1; | running + plan  Fix Relay Transport; + done  phase init
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:350-462 gives + to the done mark and to the closed node, so the client follows its table. Still an aborted plan carries the sign that the plan view uses for done; the word beside it helps.
- **Picture:** `V-plans__80x24__en__light__lang-c__ended.png`
- **Proposed change:** Give the plan sign an ASCII form of its own in the table.
- **Old id:** TE-239 (fixed; named because it is the same place)
- **Evidence:** seen

### CR2-394 — The sign ▸ means a plan here and a closed branch there

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Reports, system, cleanup
- **Screen and state:** `D062`, `S16`, `S17`, `S44`, `S24`, `N28`
- **How to reach it:** project view, ended work, reports and cleanup against the epic and plan views
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `▸ plan  Fix Relay Transport`, `▸ relay-docs` for a plan; `▸ Sources   2 documents, 1 issue`, `▸ Landings   2` for a branch that Space opens
- **Why it is wrong:** doc/design/shared/plan-overview.adoc:117-118 gives `▸` to a plan, doc/design/terminal-client/03-dialogues.adoc:356-358 and 16-plan-view.adoc:49 give it to a closed node. In a list of plans the sign looks as if something could be unfolded, and Space does nothing there.
- **Picture:** `S17__80x24__en__dark.png`
- **Proposed change:** Decide one meaning, and give the plan another mark or none, since its name or the word plan stands beside it.
- **Old id:** none
- **Evidence:** seen

### CR2-395 — A held plan is announced as 1 held

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D019`
- **How to reach it:** the console, notice of a hold
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** "! Release  fix-relay · 1 held"
- **Why it is wrong:** Plain reading: The number belongs to an epic with several held plans; for one plan it reads like a count of something unnamed, and the reason of the hold is missing.
- **Picture:** `D019__80x24__en__dark.png`
- **Proposed change:** Say held and the reason for a single plan; use the number only for several.
- **Old id:** OD-22
- **Evidence:** seen

### CR2-396 — The breakdown of what needs you is missing at 80 columns

- **Dimension:** completeness
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S01`, `N43`, `S03`
- **How to reach it:** the greeting; running-work
- **Size, language, mode:** 80x24, en
- **What a person sees:** "! 18 need you   ▶ 2 run   ‖ 2 paused" and half a line free
- **Why it is wrong:** doc/claude_review/ux/terminal-assessment-2026-12.adoc:1539-1543 draws the short form on the 80-column line and shows it when it fits whole; it would end at column 76. The client knows only the long form of doc/design/terminal-client/04-console.adoc:29.
- **Picture:** `S01__80x24__en__dark.png`
- **Proposed change:** Print the short form without dots when the long one does not fit.
- **Old id:** AD-91
- **Evidence:** seen

### CR2-397 — German gate title "Operatorische Aktionen"

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `S47`, `D137`, `D148`
- **How to reach it:** plan pause, cleanup, runtime stop with CLAUDECODE set
- **Size, language, mode:** 80x24 de
- **What a person sees:** "✗ Operatorische Aktionen werden hier abgelehnt: pause"
- **Why it is wrong:** plain reading: not a German phrase; "stop" and "cleanup" name the sub-verb only, not "runtime stop".
- **Picture:** `S47__80x24__de__light.png`
- **Proposed change:** "Hier werden keine Bedienhandlungen angenommen: runtime stop".
- **Old id:** TE-148
- **Evidence:** seen

### CR2-398 — The arrow before a fix is cyan in some refusals only

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `D001`, `D137`, `D148`, `S45`, `D138`, `D139`, `D082`
- **How to reach it:** 11 row states cyan, 69 plain
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** cyan `→ Check the id, or list the plans with plans or needs.`; plain `→ Check the id or pick the entry from the list again.`
- **Why it is wrong:** The same line of the same kind of message has two looks. doc/design/terminal-client/03-dialogues.adoc:309-337 gives `→` no colour role.
- **Picture:** `D138__80x24__en__dark.png`
- **Proposed change:** Draw the arrow in one way in every refusal.
- **Old id:** none
- **Evidence:** seen

### CR2-399 — The id is written id, Id and ID; German also says Kennung

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `N38`, `D032`, `D138`, `D139`, `N41`, `S03`, `S04`, `S09`, `D031`, `D077`, `D078`, `D079`
- **How to reach it:** help; refusals; project setup; plan add
- **Size, language, mode:** 80 and 120, en and de
- **What a person sees:** `Prüfe die Kennung`, `Teil einer ID oder eines Titels`, `Id (in Befehlen verwendet, ändert sich nie)`; English `Plan ID`, `Lesson id required.`, `Id [fix]`
- **Why it is wrong:** plain reading; decided texts use `id` / `Kennung` (doc/claude_review/ux/terminal-assessment-2026-12.adoc:1705)
- **Picture:** `N38__80x24__de__dark.png`
- **Proposed change:** Use id in English and Kennung in German, in the help as well.
- **Old id:** none
- **Evidence:** seen

### CR2-400 — The typed letters are cyan in the completion list

- **Dimension:** consistency
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `c-pl`, `c-pl-de`, `c-plan-pause`, `c-plan-pause-de`, `c-plan-opt`, `c-plan-opt-de`, `c-answer-q`, `c-answer-q-de`, `c-answer-opt`, `c-answer-opt-de`, `c-config-roles`, `c-config-roles-de` and 12 more (named in coverage.md)
- **How to reach it:** Tab after "pl", "plan pause ", "answer Q-"
- **Size, language, mode:** 80x24, en and de
- **What a person sees:** "plan" in cyan and the rest of the word white; "Q-0" and the dashes of the options in cyan
- **Why it is wrong:** doc/claude_review/ux/terminal-assessment-2026-12.adoc:1568 "the menu draws no colour but the state glyphs"; the state glyphs, which would carry the colour, are missing (CR2-311).
- **Picture:** `c-answer-q__80x24__en__dark__step-01.png`
- **Proposed change:** Draw the common beginning in the plain colour.
- **Old id:** AD-119
- **Evidence:** seen

### CR2-401 — Keys act behind the help box, which offers only Esc

- **Dimension:** ambiguity
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `k-help-down`, `k-help-up`, `k-help-cap-g`, `k-help-tab`, `k-help-one`, `k-help-bang`, `k-help-enter`, `k-help-l`, `k-help-cap-r`, `k-help-cap-s`, `k-help-cap-e`, `k-help-slash`
- **How to reach it:** plans, ?, then Down, G, Tab, 1, !, Enter, R, S, E, /; running-work
- **Size, language, mode:** 80x24 en
- **What a person sees:** Key line "Esc close". Down changes the detail in the box from "! Needs you 18" to "1 Decide  8 Waive Fix Relay Transport"; Enter closes the box and opens the list of needs; R, S and E open their views; / does nothing although the box lists it.
- **Why it is wrong:** doc/design/terminal-client/15-overview.adoc:497: the first Esc "closes the box and leaves the level where it was". A person who presses Down to read on, or Enter to close, finds the view changed afterwards.
- **Picture:** `S14__80x24__en__dark.png`
- **Proposed change:** Let only the closing keys act while the box is open, or say in its key line what else does.
- **Old id:** none
- **Evidence:** seen

### CR2-402 — The find prompt refuses ? and names nothing for Enter

- **Dimension:** UX
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `d-find-help`, `d-find-enter`
- **How to reach it:** find relay, ? or Enter, running-work
- **Size, language, mode:** 80x24 en (all walks of the group are 80 en)
- **What a person sees:** "? is not offered here: 1-10, q" and, on Enter, " is not offered here: 1-10, q" with an empty place where the key belongs
- **Why it is wrong:** doc/design/terminal-client/03-dialogues.adoc:42 gives ? to every dialogue; the start says it well: "Enter does nothing here; type one of the keys."
- **Picture:** `d-find-enter__80x24__en__dark__step-01.png`
- **Proposed change:** Answer ? with how to open a match, and name Enter in the refusal.
- **Old id:** none
- **Evidence:** seen

### CR2-403 — After a Tab list one Ctrl+C prints the exit hint twice

- **Dimension:** lack of bugs
- **Severity:** polish
- **Area:** Console, help, web access, refusals
- **Screen and state:** `s-g6-yes`
- **How to reach it:** console, Tab, y, Ctrl+C
- **Size, language, mode:** 80x24 en
- **What a person sees:** "exit or Ctrl+D leaves the console" stands twice after one Ctrl+C.
- **Why it is wrong:** doc/design/terminal-client/04-console.adoc:279: "at the empty prompt the hint is printed once".
- **Picture:** `s-g6-yes__80x24__en__dark__step-03.png`
- **Proposed change:** Print the hint once.
- **Old id:** none
- **Evidence:** seen

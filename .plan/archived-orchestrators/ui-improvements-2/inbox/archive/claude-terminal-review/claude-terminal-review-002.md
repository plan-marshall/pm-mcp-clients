envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:53Z

# Finding cluster TC-2: The state dialogue takes values: onboarding, project setup, the aspects

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (21):** TE-03 (major), TE-04 (major), TE-05 (major), TE-06 (major), TE-07 (major), TE-08 (major), TE-11 (major), TE-12 (major); minor and polish: TE-21, TE-22, TE-24, TE-25, TE-26, TE-27, TE-28, TE-29, TE-30, TE-31, TE-54, TE-55, TE-57.

**What a person sees.** No choice of the guided onboarding, the project setup or an interactive `config <aspect>` can be made: every state is a numbered list that sends only the link id (`Record this choice`, `Accept`), so a value, a toggle or a secret cannot be entered (shared root R1). `Enter` grants every consent at once, the automatic run's paid headless calls included (R2). A token a provider needs is never asked for. The automatic run's result offers seven links called `Change`; a working state shows no progress and gives up after 60 s.

**The agreed design.** No part of the agreed design; the onboarding transcripts (`05`–`08`) are the yardstick. The decision dialogue's wrapping rule (decision 4: between keys, never inside one) applies to every state prompt.

**Proposed deliverables (one plan, 6 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. Values, toggles and secrets in a state. Done when: `StateDialogueTest` drives a state with a value field, a toggle and a secret through a scripted terminal and asserts the request carries the typed value (secret echo off, no length shown); TE-03 to TE-05 pass as transcripts.
2. Consents one by one. Done when: a test asserts that `Enter` on a consent state grants nothing it does not name, that each paid or networked consent is asked on its own with `y`/`n`/`r` (TE-08, TE-24, TE-27).
3. Links named by their step, a progress line. Done when: the automatic run's result names each link's step (TE-11); a working state rewrites one progress line in place and waits past 60 s until the runtime ends it (TE-12, TE-25).
4. The frame's texts. Done when: the primary link asked as `{action}? [Enter]`, the keep key from the catalogue (`b`), `?` answered, the language switched at once, no double intro, no `Chosen:` echo, no `[1/1]` (TE-21, TE-22, TE-26, TE-29 to TE-31, TE-54, TE-55, TE-57), each a transcript test.
5. The speech role and the steward's proposal. Done when: both states render and send their values (TE-06), transcript tests.
6. The web app after the onboarding. Done when: a test asserts the entry connects the web app and prints its line after the last step (TE-28).

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `pm-api/src/main/resources/messages/onboarding.de.properties`
- `pm-api/src/main/resources/messages/onboarding.en.properties`
- `pm-api/src/main/resources/messages/operator.de.properties`
- `pm-api/src/main/resources/messages/operator.en.properties`
- `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- `pm-operator/src/main/java/de/planmarshall/operator/EntryFlow.java`
- `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/ChoicePrompt.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/OnboardingSource.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`

**Order.** Independent of the other clusters; before TC-3, which reuses the dialogue for `config <aspect>`.

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.

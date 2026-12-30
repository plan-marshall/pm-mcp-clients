envelope_version=1
sender_type=plan
sender_id=claude-terminal-review
epic=ui-improvements-2
kind=finding
created=2026-12-14T19:34:54Z

# Finding cluster TC-3: Settings, consents, credentials and devices

Source: PLAN-17, `doc/claude_review/ux/terminal-assessment-2026-12.adoc` (walked at `65b6a045`, before PLAN-6 and PLAN-7 landed; written on `5391324c`). The findings table there holds every TE with its state, size, colour mode, language, capture file, design line and evidence; the captures stay on the operator's machine (`.plan/temp/terminal-review/caps/` of the PLAN-17 worktree, moved to the main checkout's `.plan/temp/`).

**Findings (34):** TE-09 (major), TE-10 (major), TE-13 (major), TE-14 (major), TE-15 (major), TE-16 (major), TE-17 (major), TE-18 (major), TE-19 (major), TE-20 (major); minor and polish: TE-23, TE-32, TE-33, TE-34, TE-35, TE-36, TE-37, TE-38, TE-39, TE-40, TE-41, TE-42, TE-43, TE-44, TE-45, TE-46, TE-47, TE-48, TE-49, TE-50, TE-51, TE-52, TE-53, TE-56.

**What a person sees.** No `config <aspect>` takes `--project`; `--project .` means every project for `status`, `system`, `reports` and `cleanup`, the opposite of the design. `config plan-defaults`, `roles` and `providers` show no current value. At the `credentials rotate|set` confirmation every answer but `b` stores the token; `credentials remove` says `stored`. A consent withdrawal asks the opposite question and loses the project; `web devices revoke 3` sends `3` as the id.

**The agreed design.** No part of the agreed design. The refusal texts follow the three-text rule of TC-6.

**Proposed deliverables (one plan, 6 deliverables).** Every deliverable is test-first: the named test fails at the head the plan starts from and passes with the change; screens are proved by `ScreenCaptureIT` capture lines at 80×24, 120×40 and 200×50 in `en` and `de` (and 80×24 `NO_COLOR`, ASCII, `TERM=dumb` where the cluster touches degradation), read in the landing report.
1. `--project` on the aspects, `.` as this project. Done when: option tests on every aspect and on `status`, `system`, `reports`, `cleanup` (TE-09, TE-10, TE-23).
2. Current values and the non-interactive runs. Done when: each aspect prints its effective values and their source; `--no-input` and `--yes` runs print what changed (TE-13 to TE-15, TE-39).
3. Credentials. Done when: the confirmation stores only on yes; `remove` says removed; the header framed; no length echo; the kind asked (TE-16, TE-20, TE-43 to TE-46, TE-50).
4. Consents. Done when: the withdrawal asks what it does, names the project, sends `consent:<kind>:<project>` (TE-17, TE-18, TE-33, TE-42).
5. Web devices. Done when: the list shows each device's id; revoke names the device and the consequence (TE-19, TE-34, TE-35, TE-47 to TE-49).
6. The `config` screens and texts. Done when: confirmation steps, catalogue words, the return to the list (TE-32, TE-36 to TE-38, TE-40, TE-41, TE-51 to TE-53, TE-56), transcript tests.

**Expected surface** (from the register, swept against the tree at `5391324c`; new files marked):
- `pm-api/src/main/java/de/planmarshall/api/onboarding/MachineSettingsUpdateRequest.java`
- `pm-api/src/main/resources/messages/onboarding.de.properties`
- `pm-api/src/main/resources/messages/onboarding.en.properties`
- `pm-api/src/main/resources/messages/operator.de.properties`
- `pm-api/src/main/resources/messages/operator.en.properties`
- `pm-operator/src/main/java/de/planmarshall/operator/ActionSupport.java`
- `pm-operator/src/main/java/de/planmarshall/operator/CleanupCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ConfigAspectRun.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ConfigCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/CredentialsCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/OperatorUrlUtil.java`
- `pm-operator/src/main/java/de/planmarshall/operator/ProjectSelector.java`
- `pm-operator/src/main/java/de/planmarshall/operator/SecretReader.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StartDialogue.java`
- `pm-operator/src/main/java/de/planmarshall/operator/StatusCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/SystemCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/WebCommand.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/AspectRunSource.java`
- `pm-operator/src/main/java/de/planmarshall/operator/dialogue/StateDialogue.java`

**Order.** After TC-2 (it reuses the state dialogue for the aspects).

**Not in this cluster.** Findings held elsewhere are cross-referenced in the document's section "Findings and Parts to Clusters" and not filed again.
